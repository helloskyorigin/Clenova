#!/usr/bin/env bash
# Disposable CI emulator only. No user-device data is modified.
set -euo pipefail
[[ "$CI" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || exit 1
pkg=com.clenova.app
dir=build/tools-final-evidence/permissions-live
fixture=/sdcard/Pictures/ClenovaPermissionQA
tmp=$(mktemp -d)
mkdir -p "$dir"
cleanup(){ adb shell am force-stop "$pkg" || true; adb shell rm -rf "$fixture" || true; rm -rf "$tmp"; }
trap cleanup EXIT
adb shell pm clear "$pkg" >/dev/null
python3 - "$tmp" <<'PY'
import sys,pathlib,struct,zlib
def chunk(t,d): return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
p=pathlib.Path(sys.argv[1]);raw=(b'\x00'+bytes([13,141,227])*64)*64
png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',64,64,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b'')
for name in ('clenova-permissions-a.png','clenova-permissions-b.png'): (p/name).write_bytes(png)
PY
adb shell mkdir -p "$fixture"
for name in clenova-permissions-a.png clenova-permissions-b.png; do
  adb push "$tmp/$name" "$fixture/$name" >/dev/null
  adb shell touch -t 202001010000 "$fixture/$name"
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file://$fixture/$name" >/dev/null
done
for i in $(seq 1 25); do
  rows=$(adb shell content query --uri content://media/external/images/media --projection _display_name)
  if grep -Fq 'clenova-permissions-a.png' <<<"$rows" && grep -Fq 'clenova-permissions-b.png' <<<"$rows"; then break; fi
  sleep 1
done
grep -Fq 'clenova-permissions-a.png' <<<"$rows"; grep -Fq 'clenova-permissions-b.png' <<<"$rows"
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
dump(){ qa_dump /sdcard/permissions-live.xml "$dir/$1.xml"; adb exec-out screencap -p > "$dir/$1.png"; }
wait_label(){ for i in $(seq 1 25); do dump "$1"; if grep -Fq "$2" "$dir/$1.xml"; then return; fi; sleep 1; done; echo "Missing $2" >&2; return 1; }
tap(){
  local xy
  xy=$(python3 - "$dir/$1.xml" "$2" <<'PY'
import sys,re,xml.etree.ElementTree as E
for n in E.parse(sys.argv[1]).iter('node'):
    if sys.argv[2] not in (n.get('text'),n.get('content-desc')) or n.get('enabled')!='true' or n.get('clickable')!='true': continue
    a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
    if c>a and d>b:
        print((a+c)//2,(b+d)//2);break
else: raise SystemExit('Missing clickable '+sys.argv[2])
PY
)
  adb shell input tap $xy
}
adb shell am start -W -n "$pkg/.MainActivity" >/dev/null
wait_label permissions 'Device permissions'
grep -Fq 'Not now' "$dir/permissions.xml"
if grep -Eq 'text="(File access|App usage|Notifications)"' "$dir/permissions.xml"; then exit 1; fi
if grep -Eq 'Meet your personal|One Agent\.|Activate Agent|ACCESS REVIEW COMPLETE' "$dir/permissions.xml"; then exit 1; fi
tap permissions 'Allow Photos & videos'
native=""
for i in $(seq 1 20); do
  dump system_consent
  native=$(python3 - "$dir/system_consent.xml" <<'PY'
import sys,re,xml.etree.ElementTree as E
for n in E.parse(sys.argv[1]).iter('node'):
    if n.get('package') not in ('com.android.permissioncontroller','com.google.android.permissioncontroller') or n.get('enabled')!='true' or n.get('clickable')!='true': continue
    if n.get('resource-id','').endswith('/permission_allow_all_button') or n.get('text','').strip().lower() in ('allow all','allow','allow all photos and videos'):
        a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
        if c>a and d>b: print((a+c)//2,(b+d)//2);break
PY
)
  [[ -n "$native" ]] && break
  sleep 1
done
[[ -n "$native" ]] || { echo 'Native media consent missing' >&2; exit 1; }
adb shell input tap $native
wait_label granted 'Allowed Photos &amp; videos'
tap granted 'Continue to CLENOVA'
wait_label agent 'Agent, selected'
qa_phone_overview permissions-granted
wait_label home 'Reclaim your space.'
duplicate_count_present(){
  python3 - "$dir/inventory.xml" <<'PY_CHECK'
import re, sys, xml.etree.ElementTree as E
root=E.parse(sys.argv[1]).getroot()
parents={child: parent for parent in root.iter() for child in parent}
labels=('Duplicates','Similar photos','Large videos')
for node in root.iter('node'):
    if 'Duplicates' not in (node.get('text',''),node.get('content-desc','')):
        continue
    for subtree in (node, parents.get(node)):
        if subtree is None:
            continue
        texts=[n.get('text','') for n in subtree.iter('node')]
        # Inspect just the accessible row/label group, never adjacent categories.
        if any(label in texts for label in labels[1:]):
            continue
        if any(re.fullmatch(r'[1-9][0-9]* photos?', t.strip()) for t in texts):
            raise SystemExit(0)
raise SystemExit('Real duplicate count not rendered in the Duplicates row')
PY_CHECK
}
for i in $(seq 1 35); do
  dump inventory
  if duplicate_count_present 2>/dev/null; then break; fi
  sleep 1
done
duplicate_count_present
adb shell test -f "$fixture/clenova-permissions-a.png"
adb shell test -f "$fixture/clenova-permissions-b.png"
adb shell am force-stop "$pkg"
adb shell pm revoke "$pkg" android.permission.READ_MEDIA_IMAGES
adb shell pm revoke "$pkg" android.permission.READ_MEDIA_VIDEO
adb shell pm revoke "$pkg" android.permission.READ_MEDIA_VISUAL_USER_SELECTED || true
adb shell am start -W -n "$pkg/.MainActivity" >/dev/null
qa_phone_overview permissions-revoked
wait_label revoked 'Media access needed'
adb shell test -f "$fixture/clenova-permissions-a.png"
adb shell test -f "$fixture/clenova-permissions-b.png"
echo 'Permission-only startup, real Home candidates, original safety and revoked access verified'
