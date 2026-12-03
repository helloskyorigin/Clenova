#!/usr/bin/env bash
# Independent manual Clean fixture test: only exact, disposable emulator media.
set -euo pipefail
[[ "${CI:-}" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || { echo 'CI emulator required' >&2; exit 1; }
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
mkdir -p build/tools-final-evidence/manual-fixture
pkg=com.clenova.app
fixture=/sdcard/Pictures/ClenovaManualQA
tmp=$(mktemp -d)
cleanup(){ rm -rf "$tmp"; adb shell am force-stop "$pkg" || true; adb shell rm -rf "$fixture" || true; }
trap cleanup EXIT
adb shell am force-stop "$pkg"
adb shell pm grant "$pkg" android.permission.READ_MEDIA_IMAGES
# Exact duplicate valid PNGs with unique content; old mtime avoids recent-file protection.
python3 - "$tmp" <<'PY'
import sys, struct, zlib, pathlib
p=pathlib.Path(sys.argv[1])
def chunk(t,d): return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
raw=b'\x00'+bytes([41,109,207])*16
png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',16,16,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(raw*16))+chunk(b'IEND',b'')
(p/'clenova-manual-qa-a.png').write_bytes(png);(p/'clenova-manual-qa-b.png').write_bytes(png)
PY
adb shell mkdir -p "$fixture"
for name in clenova-manual-qa-a.png clenova-manual-qa-b.png; do
  adb push "$tmp/$name" "$fixture/$name" >/dev/null
  adb shell touch -t 202001010000 "$fixture/$name"
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file://$fixture/$name" >/dev/null
done
for attempt in $(seq 1 30); do
  rows=$(adb shell content query --uri content://media/external/images/media --projection _display_name:date_modified)
  if grep -q clenova-manual-qa-a.png <<<"$rows" && grep -q clenova-manual-qa-b.png <<<"$rows"; then break; fi
  sleep 1
done
grep -q clenova-manual-qa-a.png <<<"$rows"; grep -q clenova-manual-qa-b.png <<<"$rows"
onboarding_start manual-clean
dump(){
  qa_dump /sdcard/manual-clean-qa.xml "build/tools-final-evidence/manual-fixture/$1.xml"
  adb exec-out screencap -p > "build/tools-final-evidence/manual-fixture/$1.png"
}
tap(){
  local xy
  xy=$(python3 - "build/tools-final-evidence/manual-fixture/$1.xml" "$2" <<'PY'
import sys,re,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
matches=[n for n in nodes if n.get('enabled')=='true' and n.get('clickable')=='true' and sys.argv[2] in (n.get('text'),n.get('content-desc'))]
assert matches, 'Missing clickable '+sys.argv[2]
a,b,c,d=map(int,re.findall(r'\d+',matches[-1].get('bounds')))
assert c>a and d>b
print((a+c)//2,(b+d)//2)
PY
)
  adb shell input tap $xy
  sleep 1
}
wait_label(){
  for attempt in $(seq 1 30); do
    dump "$1"
    if grep -Fq "$2" "build/tools-final-evidence/manual-fixture/$1.xml"; then return; fi
    sleep 1
  done
  echo "Missing $2" >&2; return 1
}
wait_label home_after_cancel 'content-desc="Tools"'
tap home_after_cancel Tools
wait_label tools 'Duplicates'
tap tools 'Duplicates'
wait_label manual_duplicates 'Expand sheet'
tap manual_duplicates 'Expand sheet'
wait_label manual_duplicates 'Collapse sheet'
wait_label manual_duplicates 'clenova-manual-qa-b.png'
# Read the exact locked and selectable fixture identities, regardless of MediaStore ordering.
mapfile -t fixture_roles < <(python3 - build/tools-final-evidence/manual-fixture/manual_duplicates.xml <<'PY'
import sys, xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
roles={}
for name in ('clenova-manual-qa-a.png','clenova-manual-qa-b.png'):
    for n in nodes:
        label=n.get('content-desc','')
        if label==name+', Protected':
            roles['keep']=name
        elif label==name+', Not selected' and n.get('clickable')=='true':
            roles['remove']=name
assert len(roles)==2 and roles['keep']!=roles['remove'], 'Fixture retained-copy protection missing'
print(roles['keep'])
print(roles['remove'])
PY
)
[[ "${#fixture_roles[@]}" -eq 2 ]]
keep="${fixture_roles[0]}"
remove="${fixture_roles[1]}"
[[ "$keep" =~ ^clenova-manual-qa-[ab]\.png$ && "$remove" =~ ^clenova-manual-qa-[ab]\.png$ && "$keep" != "$remove" ]]
adb shell test -f "$fixture/$keep"
adb shell test -f "$fixture/$remove"
# Bulk selection must refresh both visible marks and the sticky footer; the retained copy stays protected.
tap manual_duplicates 'Select recommended'
wait_label bulk_selected "$remove, Selected"
grep -Fq "$keep, Protected" build/tools-final-evidence/manual-fixture/bulk_selected.xml
grep -Fq '1 selected' build/tools-final-evidence/manual-fixture/bulk_selected.xml
tap bulk_selected 'Deselect all'
wait_label manual_duplicates "$remove, Not selected"
grep -Fq "$keep, Protected" build/tools-final-evidence/manual-fixture/manual_duplicates.xml
grep -Fq '0 selected' build/tools-final-evidence/manual-fixture/manual_duplicates.xml
tap manual_duplicates "$remove"
wait_label manual_photo_preview "Photo preview"
if grep -Eq 'content-desc="(Expand|Collapse) sheet"' build/tools-final-evidence/manual-fixture/manual_photo_preview.xml; then exit 1; fi
wait_label manual_photo_preview 'Keep photo'
tap manual_photo_preview 'Keep photo'
wait_label manual_photo_preview 'Remove keep mark'
tap manual_photo_preview Done
wait_label manual_duplicates "$remove, Keep"
grep -Fq '0 removable duplicates' build/tools-final-evidence/manual-fixture/manual_duplicates.xml
adb shell test -f "$fixture/$keep"
adb shell test -f "$fixture/$remove"
tap manual_duplicates "$remove"
wait_label manual_photo_preview 'Remove keep mark'
tap manual_photo_preview 'Remove keep mark'
wait_label manual_photo_preview 'Keep photo'
tap manual_photo_preview Done
wait_label manual_duplicates "$remove, Not selected"
tap manual_duplicates "$remove, Not selected"
wait_label manual_selected '1 selected'
tap manual_selected Clean
# Cancel only after genuine Android system consent is displayed.
for attempt in $(seq 1 25); do
  dump manual_cancel_consent
  if python3 - build/tools-final-evidence/manual-fixture/manual_cancel_consent.xml <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
allowed=('com.android.providers.media','com.android.providers.media.module','com.google.android.providers.media','com.google.android.providers.media.module','com.android.permissioncontroller','com.google.android.permissioncontroller')
assert any(n.get('package') in allowed and any(word in n.get('text','').lower() for word in ('trash','bin')) for n in nodes)
PY
  then break; fi
  sleep 1
done
python3 - build/tools-final-evidence/manual-fixture/manual_cancel_consent.xml <<'PY'
import sys,xml.etree.ElementTree as E
assert any(('providers.media' in n.get('package','') or 'permissioncontroller' in n.get('package','')) and ('trash' in n.get('text','').lower() or 'bin' in n.get('text','').lower()) for n in E.parse(sys.argv[1]).iter('node'))
PY
qa_deny_native_trash "build/tools-final-evidence/manual-fixture/manual_cancel_consent.xml"
wait_label manual_cancelled '1 selected'
adb shell test -f "$fixture/$keep"
adb shell test -f "$fixture/$remove"
wait_label manual_selected '1 selected'
tap manual_selected Clean
# Confirm only an Android system MediaProvider consent button, never an in-app lookalike.
consent=""
for attempt in $(seq 1 25); do
  dump manual_android_consent
  consent=$(python3 - build/tools-final-evidence/manual-fixture/manual_android_consent.xml <<'PY'
import sys,re,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
for n in nodes:
    pkg=n.get('package','')
    label=n.get('text','').strip().lower()
    if pkg not in ('com.android.providers.media','com.android.providers.media.module','com.google.android.providers.media','com.google.android.providers.media.module','com.android.permissioncontroller','com.google.android.permissioncontroller'):
        continue
    if label not in ('move to trash','trash','move to bin','move','allow') or n.get('clickable')!='true' or n.get('enabled')!='true':
        continue
    if label=='allow' and not (n.get('resource-id','').endswith(':id/button1') and any(('trash' in x.get('text','').lower() or 'bin' in x.get('text','').lower()) and x.get('package')==pkg for x in nodes)):
        continue
    a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
    if c>a and d>b:
        print((a+c)//2,(b+d)//2)
        break
PY
)
  [[ -n "$consent" ]] && break
  sleep 1
done
[[ -n "$consent" ]] || { echo 'Native Trash consent button not found; no deletion authorized' >&2; cat build/tools-final-evidence/manual-fixture/manual_android_consent.xml >&2; exit 1; }
adb shell input tap $consent
# The retained fixture must remain present; the selected original must disappear
# from its original location and be represented by a real Android Trash file.
for attempt in $(seq 1 25); do
  adb shell test -f "$fixture/$keep"
  if ! adb shell test -f "$fixture/$remove"; then break; fi
  sleep 1
done
adb shell test -f "$fixture/$keep"
if adb shell test -f "$fixture/$remove"; then echo 'Selected fixture still present' >&2; exit 1; fi
adb shell ls -a "$fixture" | grep -F ".trashed-" | grep -F "$remove"
wait_label manual_after_trash 'No removable duplicates found'
grep -F 'Duplicates' build/tools-final-evidence/manual-fixture/manual_after_trash.xml
if grep -Fq 'Back to Tools' build/tools-final-evidence/manual-fixture/manual_after_trash.xml; then echo 'Unexpected completion page' >&2; exit 1; fi
adb shell input keyevent 4
wait_label manual_return_tools 'Tools, selected'
echo 'Manual duplicate native Trash and retained fixture verified'
