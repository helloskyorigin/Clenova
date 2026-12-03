#!/usr/bin/env bash
# Only disposable CI emulator photos. Review and Undo must never delete a file.
set -euo pipefail
[[ "${CI:-}" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || exit 1
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
dir=build/tools-final-evidence/optimize-swipe
mkdir -p "$dir"
pkg=com.clenova.app
fixture=/sdcard/Pictures/ClenovaOptimizeQA
tmp=$(mktemp -d)
cleanup(){ adb shell am force-stop "$pkg" || true; adb shell rm -rf "$fixture" || true; rm -rf "$tmp"; }
trap cleanup EXIT
adb shell am force-stop "$pkg"
adb shell pm grant "$pkg" android.permission.READ_MEDIA_IMAGES
python3 - "$tmp" <<'PY'
import sys, pathlib, struct, zlib
def chunk(t,d): return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
raw=b'\x00'+bytes([193,75,132])*24
png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',24,24,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(raw*24))+chunk(b'IEND',b'')
(pathlib.Path(sys.argv[1])/'clenova-optimize-qa.png').write_bytes(png)
PY
adb shell mkdir -p "$fixture"
adb push "$tmp/clenova-optimize-qa.png" "$fixture/clenova-optimize-qa.png" >/dev/null
adb shell touch -t 202001010000 "$fixture/clenova-optimize-qa.png"
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file://$fixture/clenova-optimize-qa.png" >/dev/null
for attempt in $(seq 1 25); do
 rows=$(adb shell content query --uri content://media/external/images/media --projection _display_name)
 if grep -Fq 'clenova-optimize-qa.png' <<<"$rows"; then break; fi
 sleep 1
done
grep -Fq 'clenova-optimize-qa.png' <<<"$rows"
onboarding_start optimize-swipe
dump(){ qa_dump /sdcard/optimize-swipe.xml "$dir/$1.xml"; adb exec-out screencap -p > "$dir/$1.png"; }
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
 sleep 1
}
wait_label home 'content-desc="Tools"'
tap home Tools
read -r width height < <(adb shell wm size | tr -d '\r' | tail -1 | sed -E 's/.* ([0-9]+)x([0-9]+)$/\1 \2/')
for i in $(seq 1 8); do
 dump tools
 if grep -Fq 'content-desc="Swipe photos"' "$dir/tools.xml"; then break; fi
 adb shell input swipe "$((width/2))" "$((height*3/4))" "$((width/2))" "$((height/3))" 350
done
tap tools 'Swipe photos'
wait_label workspace 'Swipe Photos'
# Never select an arbitrary item. Keep other photos in the session until the exact fixture is shown.
for i in $(seq 1 25); do
 dump workspace
 if grep -Fq 'Current photo, clenova-optimize-qa.png' "$dir/workspace.xml"; then break; fi
 if python3 - "$dir/workspace.xml" <<'PY_KEEP'
import sys,xml.etree.ElementTree as E
assert any(n.get('content-desc')=='Keep' and n.get('clickable')=='true' and n.get('enabled')=='true' for n in E.parse(sys.argv[1]).iter('node'))
PY_KEEP
 then tap workspace Keep; else sleep 1; fi
done
grep -Fq 'Current photo, clenova-optimize-qa.png' "$dir/workspace.xml"
for i in $(seq 1 15); do
 dump workspace
 if python3 - "$dir/workspace.xml" <<'PY'
import sys,xml.etree.ElementTree as E
assert any(n.get('content-desc')=='Review' and n.get('enabled')=='true' for n in E.parse(sys.argv[1]).iter('node'))
PY
 then break; fi
 sleep 1
done
tap workspace Review
wait_label queued '1 photos to review'
adb shell test -f "$fixture/clenova-optimize-qa.png"
# Review and cancel a genuine Android Trash request before testing Undo.
tap queued 'Review photos'
wait_label review 'Move to Trash'
grep -Fq 'clenova-optimize-qa.png' "$dir/review.xml"
tap review 'Move to Trash'
consent_seen=false
for attempt in $(seq 1 25); do
  dump consent
  if python3 - "$dir/consent.xml" <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
assert any(n.get('package','') in ('com.android.providers.media','com.android.providers.media.module','com.google.android.providers.media','com.google.android.providers.media.module','com.android.permissioncontroller','com.google.android.permissioncontroller') and ('trash' in n.get('text','').lower() or 'bin' in n.get('text','').lower()) for n in nodes)
PY
  then consent_seen=true; break; fi
  sleep 1
done
[[ "$consent_seen" == true ]] || { echo 'Native Trash approval not observed' >&2; exit 1; }
qa_deny_native_trash "$dir/consent.xml"
wait_label cancelled 'Continue reviewing'
adb shell test -f "$fixture/clenova-optimize-qa.png"
tap cancelled 'Continue reviewing'
wait_label queued '1 photos to review'
tap queued Undo
wait_label undone 'Current photo, clenova-optimize-qa.png'
adb shell test -f "$fixture/clenova-optimize-qa.png"
echo 'Swipe queue, native Trash cancellation and Undo verified without deleting fixture'
