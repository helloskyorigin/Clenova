#!/usr/bin/env bash
# Disposable emulator media only; no destructive consent is issued.
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
mkdir -p build/home-plan-evidence
pkg=com.clenova.app
fixture=/sdcard/Pictures/ClenovaPlanQA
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
raw=b'\x00'+bytes([13,74,193])*16
png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',16,16,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(raw*16))+chunk(b'IEND',b'')
(p/'clenova-qa-a.png').write_bytes(png);(p/'clenova-qa-b.png').write_bytes(png)
PY
adb shell mkdir -p "$fixture"
for name in clenova-qa-a.png clenova-qa-b.png; do
  adb push "$tmp/$name" "$fixture/$name" >/dev/null
  adb shell touch -t 202001010000 "$fixture/$name"
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file://$fixture/$name" >/dev/null
done
for attempt in $(seq 1 30); do
  rows=$(adb shell content query --uri content://media/external/images/media --projection _display_name:date_modified)
  if grep -q clenova-qa-a.png <<<"$rows" && grep -q clenova-qa-b.png <<<"$rows"; then break; fi
  sleep 1
done
grep -q clenova-qa-a.png <<<"$rows"; grep -q clenova-qa-b.png <<<"$rows"
onboarding_start home-plan
dump(){
  qa_dump /sdcard/home-plan-qa.xml "build/home-plan-evidence/$1.xml"
  adb exec-out screencap -p > "build/home-plan-evidence/$1.png"
}
tap(){
  local xy
  xy=$(python3 - "build/home-plan-evidence/$1.xml" "$2" <<'PY'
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
    if grep -Fq "$2" "build/home-plan-evidence/$1.xml"; then return; fi
    if [[ "$2" == "Review plan" && "$attempt" -le 5 ]]; then
      local width height
      read -r width height < <(adb shell wm size | tr -d '\r' | tail -1 | sed -E 's/.* ([0-9]+)x([0-9]+)$/\1 \2/')
      adb shell input swipe "$((width/2))" "$((height*3/4))" "$((width/2))" "$((height/3))" 350
    fi
    sleep 1
  done
  echo "Missing $2 in $1" >&2; cat "build/home-plan-evidence/$1.xml" >&2; return 1
}
wait_label home 'Review plan'
tap home 'Review plan'
wait_label plan 'Duplicate photos'
tap plan 'Quick scan'
wait_label quick_scan_result 'Discovered by Agent'
tap quick_scan_result 'Duplicate photos'
wait_label duplicates 'Save selection'
grep -F 'Select recommended' build/home-plan-evidence/duplicates.xml
tap duplicates 'Select recommended'
wait_label selected '1 selected'
python3 - build/home-plan-evidence/selected.xml <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
assert any(n.get('text')=='1 selected' for n in nodes), 'Expected exactly one selected duplicate'
PY
tap selected 'Save selection'
wait_label saved 'Review &amp; approve'
grep -F '1 files selected' build/home-plan-evidence/saved.xml
tap saved 'Review & approve'
wait_label approval 'Final review'
grep -F '1 files selected' build/home-plan-evidence/approval.xml
tap approval 'Open Duplicate photos'
wait_label edit_duplicates 'Save selection'
tap edit_duplicates 'Deselect all'
wait_label deselected '0 selected'
tap deselected 'Save selection'
wait_label empty_approval 'Final review'
python3 - build/home-plan-evidence/empty_approval.xml <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
assert any(n.get('content-desc')=='Approve cleanup' and n.get('enabled')=='false' for n in nodes), 'Empty final review must not approve'
PY
tap empty_approval 'Open Duplicate photos'
wait_label edit_again 'Save selection'
tap edit_again 'Select recommended'
wait_label reselected '1 selected'
tap reselected 'Save selection'
wait_label edited_approval 'Final review'
grep -F '1 files selected' build/home-plan-evidence/edited_approval.xml
# Exercise real recheck and cancel the native consent (no deletion).
tap edited_approval 'Approve cleanup'
consent_seen=false
for attempt in $(seq 1 30); do
  dump plan_native_consent
  if python3 - build/home-plan-evidence/plan_native_consent.xml <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
pkgs=('com.android.providers.media','com.android.providers.media.module','com.google.android.providers.media','com.google.android.providers.media.module','com.android.permissioncontroller','com.google.android.permissioncontroller')
assert any(n.get('package') in pkgs and ('trash' in n.get('text','').lower() or 'bin' in n.get('text','').lower()) for n in nodes)
PY
  then consent_seen=true; break; fi
  sleep 1
done
[[ "$consent_seen" == true ]] || { echo 'Real native Trash consent not observed'; exit 1; }
qa_deny_native_trash "build/home-plan-evidence/plan_native_consent.xml"
wait_label returned_approval 'Final review'
tap returned_approval 'Back to cleanup plan'
wait_label cancelled 'Review &amp; approve'
grep -F '1 files selected' build/home-plan-evidence/cancelled.xml
# Read-only safety check: both fixtures still exist.
adb shell test -f "$fixture/clenova-qa-a.png"
adb shell test -f "$fixture/clenova-qa-b.png"
echo 'Real duplicate scan, selection, summary and cancellation passed'
# Destructive verification is restricted to CI's emulator and the two disposable fixtures.
# Never select all: select only the exact fixture identified as removable by the app.
if [[ "${CI:-}" != true || "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" != 1 ]]; then
  echo 'Skipping destructive fixture check outside CI emulator'
  exit 0
fi
adb shell input keyevent 4
wait_label home_after_cancel 'Review plan'
tap home_after_cancel Tools
wait_label tools 'Duplicates'
tap tools 'Duplicates'
wait_label manual_duplicates 'clenova-qa-b.png'
# Read the exact locked and selectable fixture identities, regardless of MediaStore ordering.
mapfile -t fixture_roles < <(python3 - build/home-plan-evidence/manual_duplicates.xml <<'PY'
import sys, xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
roles={}
for name in ('clenova-qa-a.png','clenova-qa-b.png'):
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
[[ "$keep" =~ ^clenova-qa-[ab]\.png$ && "$remove" =~ ^clenova-qa-[ab]\.png$ && "$keep" != "$remove" ]]
adb shell test -f "$fixture/$keep"
adb shell test -f "$fixture/$remove"
tap manual_duplicates "$remove"
wait_label manual_photo_preview "Photo preview"
grep -F "Resolution" build/home-plan-evidence/manual_photo_preview.xml
tap manual_photo_preview Done
wait_label manual_duplicates "$remove, Not selected"
tap manual_duplicates "$remove, Not selected"
wait_label manual_selected '1 selected'
tap manual_selected Clean
# Confirm only an Android system MediaProvider consent button, never an in-app lookalike.
consent=""
for attempt in $(seq 1 25); do
  dump manual_android_consent
  consent=$(python3 - build/home-plan-evidence/manual_android_consent.xml <<'PY'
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
[[ -n "$consent" ]] || { echo 'Native Trash consent button not found; no deletion authorized' >&2; cat build/home-plan-evidence/manual_android_consent.xml >&2; exit 1; }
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
grep -F 'Duplicates' build/home-plan-evidence/manual_after_trash.xml
if grep -Fq 'Back to Tools' build/home-plan-evidence/manual_after_trash.xml; then echo 'Unexpected completion page' >&2; exit 1; fi
adb shell input keyevent 4
wait_label manual_return_tools 'Tools, selected'
echo 'Manual duplicate native Trash and retained fixture verified'


# Combined Home plan completion: use a fresh, uniquely colored fixture pair.
adb shell am force-stop "$pkg"
python3 - "$tmp" <<'PY'
import sys,struct,zlib,pathlib
p=pathlib.Path(sys.argv[1])
def chunk(t,d): return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
raw=b'\x00'+bytes([29,193,74])*16
png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',16,16,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(raw*16))+chunk(b'IEND',b'')
(p/'clenova-plan-c.png').write_bytes(png);(p/'clenova-plan-d.png').write_bytes(png)
PY
for name in clenova-plan-c.png clenova-plan-d.png; do
  adb push "$tmp/$name" "$fixture/$name" >/dev/null
  adb shell touch -t 202001010000 "$fixture/$name"
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file://$fixture/$name" >/dev/null
done
for attempt in $(seq 1 30); do
  rows=$(adb shell content query --uri content://media/external/images/media --projection _display_name)
  if grep -q clenova-plan-c.png <<<"$rows" && grep -q clenova-plan-d.png <<<"$rows"; then break; fi
  sleep 1
done
grep -q clenova-plan-c.png <<<"$rows"; grep -q clenova-plan-d.png <<<"$rows"
adb shell am start -W -n "$pkg/.MainActivity" >/dev/null
qa_phone_overview combined-plan
wait_label combined_home 'Review plan'
tap combined_home 'Review plan'
wait_label combined_plan 'Duplicate photos'
tap combined_plan 'Duplicate photos'
wait_label combined_gallery 'Save selection'
mapfile -t combined_roles < <(python3 - build/home-plan-evidence/combined_gallery.xml <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
roles={}
for name in ('clenova-plan-c.png','clenova-plan-d.png'):
    for n in nodes:
        label=n.get('content-desc','')
        if label==name+', Keep':
            roles['keep']=name
        elif label==name+', Not selected' and n.get('clickable')=='true' and n.get('enabled')=='true':
            roles['remove']=name
assert len(roles)==2 and roles['keep']!=roles['remove'], 'Combined plan retained-copy protection missing'
print(roles['keep']);print(roles['remove'])
PY
)
[[ "${#combined_roles[@]}" -eq 2 ]]
keep="${combined_roles[0]}"; remove="${combined_roles[1]}"
[[ "$keep" =~ ^clenova-plan-[cd]\.png$ && "$remove" =~ ^clenova-plan-[cd]\.png$ && "$keep" != "$remove" ]]
adb shell test -f "$fixture/$keep"
adb shell test -f "$fixture/$remove"
tap combined_gallery "$remove, Not selected"
wait_label combined_selected '1 selected'
tap combined_selected 'Save selection'
wait_label combined_saved 'Review &amp; approve'
tap combined_saved 'Review & approve'
wait_label combined_final 'Final review'
grep -F '1 files selected' build/home-plan-evidence/combined_final.xml
tap combined_final 'Approve cleanup'
# Confirm only an Android system MediaProvider consent button, never an in-app lookalike.
consent=""
for attempt in $(seq 1 25); do
  dump combined_android_consent
  consent=$(python3 - build/home-plan-evidence/combined_android_consent.xml <<'PY'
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
[[ -n "$consent" ]] || { echo 'Native Trash consent button not found; no deletion authorized' >&2; cat build/home-plan-evidence/combined_android_consent.xml >&2; exit 1; }
adb shell input tap $consent
wait_label combined_completion 'Cleanup complete'
grep -F '1 / 1 files confirmed in Android Trash' build/home-plan-evidence/combined_completion.xml
adb shell test -f "$fixture/$keep"
if adb shell test -f "$fixture/$remove"; then echo 'Combined selected fixture still present' >&2; exit 1; fi
adb shell ls -a "$fixture" | grep -F ".trashed-" | grep -F "$remove"
tap combined_completion 'Back to Home'
wait_label combined_return_home 'Review plan'
echo 'Combined Home cleanup receipt, protected original and completion verified'
