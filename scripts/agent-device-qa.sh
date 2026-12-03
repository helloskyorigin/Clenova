#!/usr/bin/env bash
set -euo pipefail
# Only the disposable CI emulator; never revoke a real user's permissions.
[[ "${CI:-}" == "true" && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == "1" ]] || { echo 'CI emulator required'; exit 1; }
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
pkg=com.clenova.app
mkdir -p build/agent-device-evidence
adb shell am force-stop "$pkg"
adb shell pm revoke "$pkg" android.permission.READ_MEDIA_IMAGES || true
adb shell pm revoke "$pkg" android.permission.READ_MEDIA_VIDEO || true
adb shell pm revoke "$pkg" android.permission.READ_MEDIA_VISUAL_USER_SELECTED || true
onboarding_start agent-device agent
dump(){
 qa_dump /sdcard/agent-device-qa.xml "build/agent-device-evidence/$1.xml"
}
tap(){
 local xy
 xy="$(python3 - "build/agent-device-evidence/$1.xml" "$2" <<'PY'
import sys,re,xml.etree.ElementTree as E
for n in E.parse(sys.argv[1]).iter('node'):
    if (n.get('content-desc')==sys.argv[2] or n.get('text')==sys.argv[2] or (sys.argv[2]=='composer' and n.get('class')=='android.widget.EditText')) and n.get('enabled')=='true':
        a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
        if c>a and d>b:
            print((a+c)//2,(b+d)//2);break
else: raise SystemExit('Missing '+sys.argv[2])
PY
)"
 adb shell input tap $xy
 sleep 1
}
ask(){
 dump before
 tap before composer
 adb shell input text "$1"
 dump typed
 tap typed Send
 for i in $(seq 1 15);do
   dump "$2"
   if grep -Fq "$3" "build/agent-device-evidence/$2.xml";then break;fi
   sleep 1
 done
 grep -F "$3" "build/agent-device-evidence/$2.xml"
 adb exec-out screencap -p > "build/agent-device-evidence/$2.png"
}
dump agent
# Clean-start suite begins on the task welcome; no old conversation to reset.
grep -F 'Your Phone Agent' build/agent-device-evidence/agent.xml
# The Send control must not accept an empty instruction.
python3 - build/agent-device-evidence/agent.xml <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
assert any(n.get('content-desc')=='Send' and n.get('enabled')=='false' for n in nodes),'Empty Send enabled'
assert any(n.get('content-desc')=='Agent, selected' for n in nodes),'Agent must be initial tab'
PY
ask 'How%smuch%sstorage%sis%sfree' storage 'Your internal storage right now:'
adb shell df -k /data > build/agent-device-evidence/data-volume.txt
python3 - <<'PY'
import re,xml.etree.ElementTree as E
nodes=E.parse('build/agent-device-evidence/storage.xml').iter('node')
reply=next(n.get('text','') for n in nodes if 'Your internal storage right now:' in n.get('text',''))
match=re.search(r'Total: ([\d.]+) (GB|MB|KB|B)',reply)
assert match,'Missing measured total'
actual=float(match.group(1))*{'GB':1e9,'MB':1e6,'KB':1e3,'B':1}[match.group(2)]
line=open('build/agent-device-evidence/data-volume.txt').read().strip().splitlines()[-1].split()
total=int(line[1])*1024
assert abs(actual-total)<=max(60_000_000,total*.01),(actual,total)
assert 'Available:' in reply and 'Checked:' in reply
PY
ask 'How%smany%sphotos%sdo%sI%shave' denied_media 'Not available with current access.'
ask 'What%sis%smy%smedia%saccess' access 'Current Android access:'
grep -F 'Not allowed' build/agent-device-evidence/access.xml
# A completed local task must expose its request and restore bottom navigation after sending.
python3 - build/agent-device-evidence/access.xml <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
assert any(n.get('text')=='Current request' for n in nodes),'Current task heading missing'
assert any(n.get('text')=='Agent response' for n in nodes),'Living response surface missing'
assert not any(n.get('text') in ('Checking your phone','Analyzing your media','Understanding your request') for n in nodes),'Stale working state remains after result'
assert any(n.get('content-desc')=='Tools' for n in nodes),'Bottom navigation not restored after input'
assert any(n.get('class')=='android.widget.EditText' and n.get('enabled')=='true' for n in nodes),'Composer remained disabled'
assert not any(n.get('text')=='Task complete · Verified' for n in nodes),'Read-only query claimed a verified cleanup'
PY
dump end
tap end 'New conversation'
echo 'Agent local storage measurement and denied-media disclosure verified'
