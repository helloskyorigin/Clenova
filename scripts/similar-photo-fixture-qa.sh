#!/usr/bin/env bash
# Independent Similar Photos fixture; only exact disposable emulator test photos.
set -euo pipefail
[[ "${CI:-}" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || { echo 'CI emulator required' >&2; exit 1; }
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
mkdir -p build/tools-final-evidence/similar-fixture
pkg=com.clenova.app
fixture=/sdcard/Pictures/ClenovaSimilarQA
tmp=$(mktemp -d)
cleanup(){ rm -rf "$tmp"; adb shell am force-stop "$pkg" || true; adb shell rm -rf "$fixture" || true; }
trap cleanup EXIT
adb shell am force-stop "$pkg"
adb shell pm grant "$pkg" android.permission.READ_MEDIA_IMAGES
# Different valid PNG photos with the same composition, plus an unrelated control.
python3 - "$tmp" <<'PY'
import sys,struct,zlib,pathlib
p=pathlib.Path(sys.argv[1])
def chunk(t,d): return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
def make(name,shift,reverse=False):
    raw=bytearray()
    for y in range(128):
        raw.append(0)
        for x in range(128):
            # Strong non-flat structure and a small exposure change between the similar pair.
            v=48 if ((x//16+y//16)%2==0) else 184
            if reverse: v=232-v
            raw.extend((max(0,min(255,v+shift)),max(0,min(255,v+shift+8)),max(0,min(255,v+shift+16))))
    (p/name).write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',128,128,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b''))
make('clenova-similar-qa-a.png',0)
make('clenova-similar-qa-b.png',4)
make('clenova-similar-qa-control.png',0,True)
PY
adb shell mkdir -p "$fixture"
for name in clenova-similar-qa-a.png clenova-similar-qa-b.png clenova-similar-qa-control.png; do
  adb push "$tmp/$name" "$fixture/$name" >/dev/null
  adb shell touch -t 202001010000 "$fixture/$name"
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file://$fixture/$name" >/dev/null
done
for attempt in $(seq 1 30); do
  rows=$(adb shell content query --uri content://media/external/images/media --projection _display_name:date_modified)
  if grep -q clenova-similar-qa-a.png <<<"$rows" && grep -q clenova-similar-qa-b.png <<<"$rows" && grep -q clenova-similar-qa-control.png <<<"$rows"; then break; fi
  sleep 1
done
grep -q clenova-similar-qa-a.png <<<"$rows"; grep -q clenova-similar-qa-b.png <<<"$rows"
grep -q clenova-similar-qa-control.png <<<"$rows"
onboarding_start manual-similar
dump(){
  adb shell uiautomator dump /sdcard/manual-similar-qa.xml >/dev/null
  adb pull /sdcard/manual-similar-qa.xml "build/tools-final-evidence/similar-fixture/$1.xml" >/dev/null
  adb exec-out screencap -p > "build/tools-final-evidence/similar-fixture/$1.png"
}
tap(){
  local xy
  xy=$(python3 - "build/tools-final-evidence/similar-fixture/$1.xml" "$2" <<'PY'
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
    if grep -Fq "$2" "build/tools-final-evidence/similar-fixture/$1.xml"; then return; fi
    sleep 1
  done
  echo "Missing $2" >&2; return 1
}
wait_label home_after_cancel 'content-desc="Tools"'
tap home_after_cancel Tools
wait_label tools 'Similar photos'
tap tools 'Similar photos'
wait_label similar_gallery 'Expand sheet'
tap similar_gallery 'Expand sheet'
wait_label similar_gallery 'clenova-similar-qa-b.png'
# Both different test photos must form a group; unrelated control must stay out.
mapfile -t fixture_roles < <(python3 - build/tools-final-evidence/similar-fixture/similar_gallery.xml <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
roles={}
for name in ('clenova-similar-qa-a.png','clenova-similar-qa-b.png'):
    for n in nodes:
        label=n.get('content-desc','')
        if label in (name+', Keep',name+', Protected') and n.get('enabled')=='false':
            roles['keep']=name
        elif label==name+', Not selected' and n.get('enabled')=='true':
            roles['remove']=name
assert len(roles)==2 and roles['keep']!=roles['remove'], 'Similar pair or retained recommendation missing'
assert not any('clenova-similar-qa-control.png' in n.get('content-desc','') for n in nodes), 'Unrelated photo grouped'
print(roles['keep']);print(roles['remove'])
PY
)
[[ "${#fixture_roles[@]}" -eq 2 ]]
keep="${fixture_roles[0]}"
remove="${fixture_roles[1]}"
[[ "$keep" =~ ^clenova-similar-qa-[ab]\.png$ && "$remove" =~ ^clenova-similar-qa-[ab]\.png$ && "$keep" != "$remove" ]]
adb shell test -f "$fixture/$keep"
adb shell test -f "$fixture/$remove"
tap similar_gallery "$remove, Not selected"
wait_label similar_selected '1 selected'
tap similar_selected Clean
wait_label similar_review 'Review similar photos'
grep -Fq "$remove" build/tools-final-evidence/similar-fixture/similar_review.xml
if grep -Fq "$keep" build/tools-final-evidence/similar-fixture/similar_review.xml; then echo 'Protected photo leaked into review'; exit 1; fi
adb shell test -f "$fixture/$remove"
tap similar_review 'Move to Trash'
# Confirm only an Android system MediaProvider consent button, never an in-app lookalike.
consent=""
for attempt in $(seq 1 25); do
  dump similar_android_consent
  consent=$(python3 - build/tools-final-evidence/similar-fixture/similar_android_consent.xml <<'PY'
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
[[ -n "$consent" ]] || { echo 'Native Trash consent button not found; no deletion authorized' >&2; cat build/tools-final-evidence/similar-fixture/similar_android_consent.xml >&2; exit 1; }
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
adb shell test -f "$fixture/clenova-similar-qa-control.png"
wait_label similar_after_trash 'Similar photos'
echo 'Similar pair grouped, unrelated control excluded, native Trash and retained photo verified'
