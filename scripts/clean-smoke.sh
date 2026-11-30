#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
mkdir -p build/clean-evidence
adb shell am force-stop com.clenova.app
onboarding_start clean-1
dump() {
  adb shell uiautomator dump /sdcard/clenova-qa.xml >/dev/null
  adb pull /sdcard/clenova-qa.xml "build/clean-evidence/$1.xml" >/dev/null
  adb exec-out screencap -p > "build/clean-evidence/$1.png"
}
tap_text() {
  local xy
  xy="$(python3 - "$1" "$2" <<'PY'
import sys,xml.etree.ElementTree as ET,re
root=ET.parse(sys.argv[1])
nodes=[n for n in root.iter('node') if n.get('text')==sys.argv[2] or n.get('content-desc')==sys.argv[2]]
if not nodes: raise SystemExit('Missing UI element: '+sys.argv[2])
a,b,c,d=map(int,re.findall(r'\d+',nodes[-1].get('bounds')))
print((a+c)//2,(b+d)//2)
PY
)"
  adb shell input tap $xy
  sleep 1
}
dump home
tap_text build/clean-evidence/home.xml Tools
dump tools
for attempt in $(seq 1 7); do
  if grep -Fq 'content-desc="Manage files"' build/clean-evidence/tools.xml; then break; fi
  read -r width height < <(adb shell wm size | tr -d '\r' | tail -1 | sed -E 's/.* ([0-9]+)x([0-9]+)$/\1 \2/')
  adb shell input swipe "$((width/2))" "$((height*3/4))" "$((width/2))" "$((height/3))" 350
  sleep 1
  dump tools
done
tap_text build/clean-evidence/tools.xml 'Manage files'
dump manage-files
grep -F 'Manage Files' build/clean-evidence/manage-files.xml
grep -F 'Search files' build/clean-evidence/manage-files.xml
grep -F 'Browse files +' build/clean-evidence/manage-files.xml
grep -F 'Delete selected' build/clean-evidence/manage-files.xml
if grep -F 'Tools, selected' build/clean-evidence/manage-files.xml; then exit 1; fi
tap_text build/clean-evidence/manage-files.xml 'Browse files +'
sleep 2
adb shell input keyevent 4
sleep 1
dump manage-return
grep -F 'Manage Files' build/clean-evidence/manage-return.xml
adb shell input keyevent 4
sleep 1
dump tools-return
grep -F 'Tools, selected' build/clean-evidence/tools-return.xml
adb logcat -d -s AndroidRuntime:E > build/clean-evidence/runtime.log
if grep -F 'FATAL EXCEPTION' build/clean-evidence/runtime.log; then exit 1; fi
