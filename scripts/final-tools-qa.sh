#!/usr/bin/env bash
# Disposable emulator only. Reset app state between independent suites; the Agent history
# suite deliberately follows the actual Autopilot job, never a synthetic journal.
set -uo pipefail
[[ "${CI:-}" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || { echo 'CI emulator required' >&2; exit 1; }
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
mkdir -p build/tools-final-evidence
: > build/tools-final-evidence/suites.txt
pkg=com.clenova.app
adb install -r app/build/outputs/apk/debug/app-debug.apk || exit 1
adb shell wm size 1080x2400
adb shell wm density 420
failed=0
for suite in home-smoke tools-route-qa manual-clean-fixture-qa similar-photo-fixture-qa large-video-fixture-qa screenshot-fixture-qa unused-app-access-qa optimize-swipe-fixture-qa compression-qa agent-device-qa autopilot-smoke agent-smoke clean-smoke home-plan-smoke permissions-live-data-qa; do
  echo "::group::$suite"
  adb shell am force-stop "$pkg" || true
  adb shell input keyevent 3 || true
  ready=true
  if [[ "$suite" != agent-smoke ]]; then
    adb shell pm clear "$pkg" | grep -q Success || ready=false
    adb shell appops set "$pkg" GET_USAGE_STATS default || ready=false
  fi
  adb shell settings put global animator_duration_scale 0
  adb shell settings put global transition_animation_scale 0
  adb shell settings put global window_animation_scale 0
  adb logcat -c || ready=false
  passed=false
  if [[ "$ready" == true ]] && timeout --kill-after=15s 8m bash "scripts/$suite.sh"; then
    passed=true
  fi
  log="build/tools-final-evidence/$suite-runtime.log"
  if ! adb logcat -d -s AndroidRuntime:E > "$log"; then
    echo "Unable to collect runtime log: $suite" >&2
    passed=false
  elif grep -q 'FATAL EXCEPTION' "$log"; then
    echo "Fatal Android runtime exception: $suite" >&2
    passed=false
  fi
  if [[ "$passed" == true ]]; then
    echo "$suite: PASS" | tee -a build/tools-final-evidence/suites.txt
  else
    echo "$suite: FAIL" | tee -a build/tools-final-evidence/suites.txt
    failed=1
  fi
  echo "::endgroup::"
done
exit "$failed"
