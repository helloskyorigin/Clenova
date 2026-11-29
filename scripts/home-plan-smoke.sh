#!/usr/bin/env bash
# Disposable emulator media only; no destructive consent is issued.
set -euo pipefail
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
adb shell am start -W -n "$pkg/.MainActivity" >/dev/null
dump(){
  adb shell uiautomator dump /sdcard/home-plan-qa.xml >/dev/null
  adb pull /sdcard/home-plan-qa.xml "build/home-plan-evidence/$1.xml" >/dev/null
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
    sleep 1
  done
  echo "Missing $2" >&2; return 1
}
wait_label home 'Review plan'
tap home 'Review plan'
wait_label plan 'Duplicate photos'
tap plan 'Duplicate photos'
wait_label duplicates 'Save selection'
grep -F 'Select recommended' build/home-plan-evidence/duplicates.xml
tap duplicates 'Select recommended'
wait_label selected '1 selected'
tap selected 'Save selection'
wait_label saved 'Review &amp; approve'
grep -F '1 selected' build/home-plan-evidence/saved.xml
tap saved 'Review & approve'
wait_label approval 'Ready to clean?'
grep -F '1 files selected' build/home-plan-evidence/approval.xml
tap approval 'Cancel'
wait_label cancelled 'Review &amp; approve'
grep -F '1 selected' build/home-plan-evidence/cancelled.xml
# Read-only safety check: both fixtures still exist.
adb shell test -f "$fixture/clenova-qa-a.png"
adb shell test -f "$fixture/clenova-qa-b.png"
echo 'Real duplicate scan, selection, summary and cancellation passed'
