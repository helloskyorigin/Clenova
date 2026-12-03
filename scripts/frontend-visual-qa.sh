#!/usr/bin/env bash
# Disposable emulator only. Verify settled layout with real animation enabled.
# Screenshots and frame statistics are evidence, not a physical-device smoothness certification.
set -euo pipefail
[[ "${CI:-}" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || { echo 'CI emulator required' >&2; exit 1; }
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
pkg=com.clenova.app
dir=build/frontend-evidence
mkdir -p "$dir"
restore(){
  adb shell am force-stop "$pkg" || true
  adb shell wm size 1080x2400 || true
  adb shell wm density 420 || true
  adb shell settings put system font_scale 1.0 || true
  adb shell cmd uimode night no || true
  for key in animator_duration_scale transition_animation_scale window_animation_scale; do adb shell settings put global "$key" 0 || true; done
}
trap restore EXIT
capture(){
  qa_dump /sdcard/frontend-qa.xml "$dir/$1.xml"
  adb exec-out screencap -p > "$dir/$1.png"
}
node(){
  python3 - "$dir/$1.xml" "$2" <<'PY'
import sys,re,xml.etree.ElementTree as E
for n in E.parse(sys.argv[1]).iter('node'):
    if sys.argv[2] not in (n.get('text'),n.get('content-desc')) or n.get('clickable')!='true' or n.get('enabled')!='true': continue
    a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds','')))
    if c>a and d>b:
        print((a+c)//2,(b+d)//2); break
else: raise SystemExit('Missing visible action: '+sys.argv[2])
PY
}
wait_action(){
  for i in $(seq 1 15); do
    capture "$1"
    if node "$1" "$2" >/dev/null 2>&1; then return 0; fi
    sleep 1
  done
  echo "Missing action $2" >&2; return 1
}
tap(){ local xy; xy=$(node "$1" "$2"); adb shell input tap $xy; sleep 1; }
check_detent(){
  python3 - "$dir/$1.xml" "$2" <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
labels={n.get('content-desc') for n in nodes if n.get('clickable')=='true'}
assert sys.argv[2] in labels, 'Wrong settled detent'
assert not ({'Expand sheet','Collapse sheet'}-{sys.argv[2]}) & labels, 'Conflicting detent'
PY
}
adb shell am force-stop "$pkg"
adb shell pm clear "$pkg" | grep -q Success
adb shell wm size 1080x2400
adb shell wm density 420
adb shell settings put system font_scale 1.0
adb shell cmd uimode night no
onboarding_start frontend-setup
for profile in standard-light compact-dark; do
  adb shell am force-stop "$pkg"
  if [[ "$profile" == standard-light ]]; then
    adb shell wm size 1080x2400
    adb shell wm density 420
    adb shell settings put system font_scale 1.0
    adb shell cmd uimode night no
  else
    adb shell wm size 720x1600
    adb shell wm density 360
    adb shell settings put system font_scale 1.3
    adb shell cmd uimode night yes
  fi
  for key in animator_duration_scale transition_animation_scale window_animation_scale; do adb shell settings put global "$key" 1; done
  adb logcat -c
  adb shell am start -W -n "$pkg/.MainActivity"
  qa_phone_overview "$profile"
  adb shell dumpsys gfxinfo "$pkg" reset > /dev/null
  wait_action "$profile-home" 'Storage details'
  tap "$profile-home" 'Storage details'
  wait_action "$profile-half" 'Expand sheet'
  check_detent "$profile-half" 'Expand sheet'
  read -r x y < <(node "$profile-half" 'Expand sheet')
  adb shell input swipe "$x" "$y" "$x" "$((y-180))" 280
  wait_action "$profile-expanded" 'Collapse sheet'
  check_detent "$profile-expanded" 'Collapse sheet'
  tap "$profile-expanded" 'Collapse sheet'
  wait_action "$profile-collapsed" 'Expand sheet'
  check_detent "$profile-collapsed" 'Expand sheet'
  tap "$profile-collapsed" 'Close sheet'
  wait_action "$profile-return" 'Storage details'
  tap "$profile-return" Settings
  wait_action "$profile-settings" 'Back to Home'
  grep -F 'Appearance' "$dir/$profile-settings.xml"
  adb shell input keyevent 4
  wait_action "$profile-settings-return" Agent
  tap "$profile-settings-return" Agent
  wait_action "$profile-agent" 'Agent menu'
  # Actual manual tool motion, with the same compact and standard screen profiles.
  adb shell pm grant "$pkg" android.permission.READ_MEDIA_IMAGES
  wait_action "$profile-tools-entry" Tools
  tap "$profile-tools-entry" Tools
  wait_action "$profile-tools" Duplicates
  tap "$profile-tools" Duplicates
  wait_action "$profile-tool-half" 'Expand sheet'
  check_detent "$profile-tool-half" 'Expand sheet'
  tap "$profile-tool-half" 'Expand sheet'
  wait_action "$profile-tool-full" 'Collapse sheet'
  check_detent "$profile-tool-full" 'Collapse sheet'
  tap "$profile-tool-full" 'Collapse sheet'
  wait_action "$profile-tool-return-half" 'Expand sheet'
  check_detent "$profile-tool-return-half" 'Expand sheet'
  adb shell input keyevent 4
  wait_action "$profile-tool-return" Duplicates
  adb shell dumpsys gfxinfo "$pkg" framestats > "$dir/$profile-framestats.txt"
  adb logcat -d -s AndroidRuntime:E > "$dir/$profile-runtime.log"
  if grep -q 'FATAL EXCEPTION' "$dir/$profile-runtime.log"; then exit 1; fi
done
echo 'Frontend visual navigation checks passed (emulator only).'
