#!/usr/bin/env bash
# Independent Screenshots fixture; only disposable emulator images.
set -euo pipefail
[[ "${CI:-}" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || { echo 'CI emulator required' >&2; exit 1; }
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
mkdir -p build/tools-final-evidence/screenshot-fixture
pkg=com.clenova.app
fixture=/sdcard/Pictures/Screenshots/ClenovaScreenshotQA
control_dir=/sdcard/Pictures/ClenovaScreenshotQAControl
tmp=$(mktemp -d)
cleanup(){ rm -rf "$tmp"; adb shell am force-stop "$pkg" || true; adb shell rm -rf "$fixture" "$control_dir" || true; }
trap cleanup EXIT
adb shell am force-stop "$pkg"
adb shell pm grant "$pkg" android.permission.READ_MEDIA_IMAGES
# Distinct real PNGs; the screenshot-looking filename outside the screenshot folder is a negative control.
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
    # Distinct valid PNG sizes: a partial inventory deliberately excludes unresolved equal-size buckets.
    # An ancillary tEXt chunk preserves image pixels and the intended similar-photo pair.
    (p/name).write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',128,128,8,2,0,0,0))+chunk(b'tEXt',b'Fixture\x00'+b'x'*(shift+1))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b''))
make('clenova-screenshot-qa-a.png',0)
make('clenova-screenshot-qa-b.png',4)
make('clenova-screenshot-qa-control.png',19,True)
assert len({f.stat().st_size for f in p.glob('*.png')})==3
PY
adb shell mkdir -p "$fixture" "$control_dir"
for name in clenova-screenshot-qa-a.png clenova-screenshot-qa-b.png clenova-screenshot-qa-control.png; do
  dest="$fixture"; [[ "$name" != *control* ]] || dest="$control_dir"
  adb push "$tmp/$name" "$dest/$name" >/dev/null
  adb shell touch -t 202001010000 "$dest/$name"
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file://$dest/$name" >/dev/null
done
for attempt in $(seq 1 30); do
  rows=$(adb shell content query --uri content://media/external/images/media --projection _display_name:date_modified)
  if grep -q clenova-screenshot-qa-a.png <<<"$rows" && grep -q clenova-screenshot-qa-b.png <<<"$rows" && grep -q clenova-screenshot-qa-control.png <<<"$rows"; then break; fi
  sleep 1
done
grep -q clenova-screenshot-qa-a.png <<<"$rows"; grep -q clenova-screenshot-qa-b.png <<<"$rows"
grep -q clenova-screenshot-qa-control.png <<<"$rows"
onboarding_start manual-screenshot
dump(){
  qa_dump /sdcard/manual-screenshot-qa.xml "build/tools-final-evidence/screenshot-fixture/$1.xml"
  adb exec-out screencap -p > "build/tools-final-evidence/screenshot-fixture/$1.png"
}
tap(){
  local xy
  xy=$(python3 - "build/tools-final-evidence/screenshot-fixture/$1.xml" "$2" <<'PY'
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
    if grep -Fq "$2" "build/tools-final-evidence/screenshot-fixture/$1.xml"; then return; fi
    # Expanded gallery may still scroll; UIAutomator omits off-screen nodes.
    # Search only for the exact disposable fixture, never a substitute image.
    if [[ "$1" =~ ^shot_(gallery|cancelled)$ && "$2" == clenova-screenshot-qa-* && "$attempt" -gt 3 && "$attempt" -le 17 ]]; then
      xy=$(python3 - "build/tools-final-evidence/screenshot-fixture/$1.xml" "$attempt" <<'PY'
import sys,re,xml.etree.ElementTree as E
for n in E.parse(sys.argv[1]).iter('node'):
    if n.get('class')!='android.widget.ScrollView' or n.get('scrollable')!='true': continue
    a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
    if c-a<40 or d-b<120: continue
    x=(a+c)//2; top=b+(d-b)//4; bottom=b+(d-b)*3//4
    print(x, bottom if int(sys.argv[2])<=10 else top, x, top if int(sys.argv[2])<=10 else bottom);break
PY
)
      if [[ -n "$xy" ]]; then adb shell input swipe $xy 350; fi
    fi
    sleep 1
  done
  echo "Missing $2 in $1" >&2
  # Retain the actual hierarchy and indexed fixture metadata for diagnosis;
  # do not treat a missing or protected candidate as a passing test.
  python3 - "build/tools-final-evidence/screenshot-fixture/$1.xml" <<'PY'
import sys,xml.etree.ElementTree as E
for n in E.parse(sys.argv[1]).iter('node'):
    if n.get('text') or n.get('content-desc'):
        print(n.get('text',''), n.get('content-desc',''), n.get('enabled',''), n.get('bounds',''))
PY
  adb shell content query --uri content://media/external/images/media --projection _display_name:relative_path:_size:date_modified:generation_modified:generation_added | grep -F 'clenova-screenshot-qa-' || true
  return 1
}
wait_label home_after_cancel 'content-desc="Tools"'
tap home_after_cancel Tools
wait_label tools 'Screenshots'
tap tools Screenshots
wait_label shot_gallery 'Expand sheet'
tap shot_gallery 'Expand sheet'
wait_label shot_gallery 'Collapse sheet'
wait_label shot_gallery 'clenova-screenshot-qa-a.png, Not selected'
wait_label shot_gallery 'clenova-screenshot-qa-b.png, Not selected'
if grep -Fq 'clenova-screenshot-qa-control.png' build/tools-final-evidence/screenshot-fixture/shot_gallery.xml; then echo 'Outside-folder image listed' >&2; exit 1; fi
keep=clenova-screenshot-qa-a.png
remove=clenova-screenshot-qa-b.png
wait_label shot_gallery "$keep, Screenshot preview"
tap shot_gallery "$keep, Screenshot preview"
wait_label shot_preview 'Screenshot preview'
wait_label shot_preview 'Keep'
tap shot_preview Keep
wait_label shot_preview 'Remove keep mark'
adb shell input keyevent 4
wait_label shot_gallery "$keep, Protected"
# Unlike a photo preview, the gallery returns to the last adjustable detent.
grep -Fq 'content-desc="Collapse sheet"' build/tools-final-evidence/screenshot-fixture/shot_gallery.xml
wait_label shot_gallery "$remove, Not selected"
tap shot_gallery "$remove, Not selected"
wait_label shot_selected '1 selected'
tap shot_selected Clean
wait_label shot_review 'Review screenshots'
grep -Fq "$remove" build/tools-final-evidence/screenshot-fixture/shot_review.xml
if grep -Fq "$keep" build/tools-final-evidence/screenshot-fixture/shot_review.xml; then echo 'Kept screenshot leaked into review' >&2; exit 1; fi
adb shell test -f "$fixture/$remove"
tap shot_review 'Move to Trash'
# Confirm only an Android system MediaProvider consent button, never an in-app lookalike.
consent=""
for attempt in $(seq 1 25); do
  dump shot_android_consent
  consent=$(python3 - build/tools-final-evidence/screenshot-fixture/shot_android_consent.xml <<'PY'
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
[[ -n "$consent" ]] || { echo 'Native Trash consent button not found; no deletion authorized' >&2; cat build/tools-final-evidence/screenshot-fixture/shot_android_consent.xml >&2; exit 1; }
# Cancel once, verify both originals, then repeat the exact reviewed operation.
qa_deny_native_trash "build/tools-final-evidence/screenshot-fixture/shot_android_consent.xml"
# Cancellation retains the reviewed selection with full access, like Duplicates.
# It never authorizes removal: both originals must still exist and a new
# explicit Clean / review / Android consent cycle is required.
wait_label shot_cancelled "$remove, Selected"
adb shell test -f "$fixture/$keep"
adb shell test -f "$fixture/$remove"
wait_label shot_cancelled '1 selected'
tap shot_cancelled Clean
wait_label shot_review 'Review screenshots'
tap shot_review 'Move to Trash'
consent=""
for attempt in $(seq 1 25); do
  dump shot_android_consent
  consent=$(python3 - build/tools-final-evidence/screenshot-fixture/shot_android_consent.xml <<'PY'
import sys,re,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
for n in nodes:
    pkg=n.get('package','')
    if pkg not in ('com.android.providers.media','com.android.providers.media.module','com.google.android.providers.media','com.google.android.providers.media.module','com.android.permissioncontroller','com.google.android.permissioncontroller'): continue
    label=n.get('text','').strip().lower()
    if label not in ('move to trash','trash','move to bin','move','allow') or n.get('clickable')!='true' or n.get('enabled')!='true': continue
    if label=='allow' and not (n.get('resource-id','').endswith(':id/button1') and any(('trash' in x.get('text','').lower() or 'bin' in x.get('text','').lower()) and x.get('package')==pkg for x in nodes)): continue
    a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
    if c>a and d>b: print((a+c)//2,(b+d)//2); break
PY
)
  [[ -n "$consent" ]] && break
  sleep 1
done
[[ -n "$consent" ]] || { echo 'Second native approval absent' >&2; exit 1; }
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
adb shell test -f "$control_dir/clenova-screenshot-qa-control.png"
wait_label shot_after_trash 'Screenshots'
echo 'Screenshot folder classification, Keep and native Trash fixture verified'
