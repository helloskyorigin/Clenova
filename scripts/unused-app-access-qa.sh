#!/usr/bin/env bash
# Independent native usage-access QA; never uninstalls any package or fabricates historical use.
set -euo pipefail
[[ "${CI:-}" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || { echo 'CI emulator required' >&2; exit 1; }
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
pkg=com.clenova.app
dir=build/tools-final-evidence/unused-app-access
mkdir -p "$dir"
original=$(adb shell appops get "$pkg" GET_USAGE_STATS | tr -d '\r' | sed -nE 's/.*GET_USAGE_STATS: (allow|ignore|deny|default|foreground).*/\1/p' | head -1)
cleanup(){ adb shell appops set "$pkg" GET_USAGE_STATS "${original:-default}" >/dev/null || true; adb shell am force-stop "$pkg" || true; }
trap cleanup EXIT
dump(){
  adb shell uiautomator dump /sdcard/unused-app-qa.xml >/dev/null
  adb pull /sdcard/unused-app-qa.xml "$dir/$1.xml" >/dev/null
  adb exec-out screencap -p > "$dir/$1.png"
}
has(){
  python3 - "$dir/$1.xml" "$2" <<'PY'
import sys,xml.etree.ElementTree as E
assert any(sys.argv[2] in (n.get('text'),n.get('content-desc')) for n in E.parse(sys.argv[1]).iter('node'))
PY
}
wait_label(){
  for attempt in $(seq 1 25); do
    if dump "$1" && has "$1" "$2" 2>/dev/null; then return 0; fi
    sleep 1
  done
  echo "Missing $2" >&2; return 1
}
tap(){
  local xy
  xy=$(python3 - "$dir/$1.xml" "$2" <<'PY'
import sys,re,xml.etree.ElementTree as E
for n in E.parse(sys.argv[1]).iter('node'):
    if sys.argv[2] not in (n.get('text'),n.get('content-desc')) or n.get('enabled')!='true' or n.get('clickable')!='true': continue
    a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
    if c>a and d>b: print((a+c)//2,(b+d)//2);break
else: raise SystemExit('Missing clickable '+sys.argv[2])
PY
)
  adb shell input tap $xy
}
adb shell am force-stop "$pkg"
adb shell appops set "$pkg" GET_USAGE_STATS ignore
onboarding_start unused-app-access
wait_label home Tools
tap home Tools
wait_label tools 'Tools, selected'
read -r width height < <(adb shell wm size | tr -d '\r' | tail -1 | sed -E 's/.* ([0-9]+)x([0-9]+)$/\1 \2/')
for attempt in $(seq 1 7); do
  dump tools
  if has tools 'Unused apps' 2>/dev/null; then break; fi
  adb shell input swipe "$((width/2))" "$((height*3/4))" "$((width/2))" "$((height/3))" 350
done
has tools 'Unused apps'
tap tools 'Unused apps'
wait_label denied 'Usage access required'
tap denied 'Expand sheet'
wait_label denied 'Open Usage Access settings'
# Grant only via emulator AppOps; real device access still requires user consent.
adb shell appops set "$pkg" GET_USAGE_STATS allow
wait_label denied 'Check again'
tap denied 'Check again'
wait_label allowed Clean
python3 - "$dir/allowed.xml" <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
clean=[n for n in nodes if 'Clean' in (n.get('text'),n.get('content-desc')) and n.get('clickable')=='true']
assert clean and all(n.get('enabled')=='false' for n in clean),'Clean enabled without explicit app selection'
assert not any(n.get('content-desc','') in ('Clenova, Not selected','Clenova, Selected') for n in nodes),'Own package exposed as candidate'
PY
adb shell input keyevent 3
adb shell appops set "$pkg" GET_USAGE_STATS ignore
adb shell am start -W -n "$pkg/.MainActivity" >/dev/null
wait_label revoked 'Usage access required'
echo 'PASS unused-app access deny, grant, no preselection and foreground revocation'
