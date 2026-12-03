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
failed=0
for suite in home-smoke tools-route-qa manual-clean-fixture-qa similar-photo-fixture-qa large-video-fixture-qa screenshot-fixture-qa unused-app-access-qa optimize-swipe-fixture-qa file-operations-fixture-qa compression-qa agent-device-qa autopilot-smoke agent-smoke clean-smoke home-plan-smoke permissions-live-data-qa; do
  echo "::group::$suite"
  adb shell am force-stop "$pkg" || true
  adb shell input keyevent 3 || true
  ready=true
  # Home and visual suites deliberately use other display profiles. Never let a
  # suite inherit the previous test's display settings.
  adb shell wm size 1080x2400 || ready=false
  adb shell wm density 420 || ready=false
  adb shell settings put system font_scale 1.0 || ready=false
  adb shell cmd uimode night no || ready=false
  if [[ "$suite" != agent-smoke ]]; then
    adb shell pm clear "$pkg" | grep -q Success || ready=false
    adb shell appops set "$pkg" GET_USAGE_STATS default || ready=false
  fi
  adb shell settings put global animator_duration_scale 0
  adb shell settings put global transition_animation_scale 0
  adb shell settings put global window_animation_scale 0
  adb logcat -c || ready=false
  passed=false
  suite_log="build/tools-final-evidence/$suite-output.log"
  if [[ "$ready" == true ]]; then
    if timeout --kill-after=15s 8m bash "scripts/$suite.sh" 2>&1 | tee "$suite_log"; then
      passed=true
    else
      printf 'Suite command failed (%d): %s\n' "$?" "$suite" | tee -a "$suite_log"
    fi
  else
    printf 'Emulator preparation failed: %s\n' "$suite" | tee "$suite_log"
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
# This is supplemental evidence. Keep the original release-gate suite manifest
# strict, but run the visual check even if any earlier fixture failed.
visual_result=
if [[ "${1:-}" == --with-visual ]]; then
  echo '::group::frontend-visual-qa'
  mkdir -p build/frontend-evidence
  if timeout --kill-after=15s 8m bash scripts/frontend-visual-qa.sh 2>&1 | tee build/frontend-evidence/suite-output.log; then
    visual_result='frontend-visual-qa: PASS'
  else
    visual_result='frontend-visual-qa: FAIL'
    failed=1
  fi
  printf '%s\n' "$visual_result" | tee build/frontend-evidence/suite-status.txt
  echo '::endgroup::'
fi
if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
  {
    printf '## CLENOVA emulator QA\n\n```text\n'
    cat build/tools-final-evidence/suites.txt
    [[ -z "$visual_result" ]] || printf '%s\n' "$visual_result"
    printf '```\n'
  } >> "$GITHUB_STEP_SUMMARY"
fi
exit "$failed"
