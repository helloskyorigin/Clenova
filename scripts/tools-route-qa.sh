#!/usr/bin/env bash
# Isolated CI emulator only. Navigation, permission and empty-state checks; no deletion.
set -euo pipefail
[[ "${CI:-}" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || { echo 'CI emulator required' >&2; exit 1; }
pkg=com.clenova.app
dir=build/tools-final-evidence
mkdir -p "$dir"
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
dump(){
  qa_dump /sdcard/tools-final.xml "$dir/$1.xml"
  adb exec-out screencap -p > "$dir/$1.png"
}
has(){
  python3 - "$dir/$1.xml" "$2" <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
assert any(sys.argv[2] in (n.get('text'),n.get('content-desc')) for n in nodes)
PY
}
wait_for(){
  for i in $(seq 1 20); do
    dump "$1"
    if has "$1" "$2" 2>/dev/null; then return 0; fi
    sleep 1
  done
  echo "Missing exact element: $2" >&2
  cat "$dir/$1.xml" >&2
  return 1
}
tap(){
  local xy
  xy=$(python3 - "$dir/$1.xml" "$2" <<'PY'
import sys,re,xml.etree.ElementTree as E
for n in E.parse(sys.argv[1]).iter('node'):
    if sys.argv[2] not in (n.get('text'),n.get('content-desc')) or n.get('enabled')!='true' or n.get('clickable')!='true': continue
    a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
    if c>a and d>b:
        print((a+c)//2,(b+d)//2);break
else: raise SystemExit('No visible clickable '+sys.argv[2])
PY
)
  adb shell input tap $xy
}
check_inner(){
  python3 - "$dir/$1.xml" "$2" <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
assert not any(n.get('content-desc')=='Tools, selected' for n in nodes), 'Main bottom navigation leaked into inner tool'
label=sys.argv[2]
if label:
    matches=[n for n in nodes if label in (n.get('text'),n.get('content-desc')) and n.get('clickable')=='true']
    assert matches and all(n.get('enabled')=='false' for n in matches), 'Empty destructive selection must be disabled'
PY
}
start_tools(){
  adb shell am force-stop "$pkg"
  onboarding_start "$1" agent
  # Verify all manual tools directly from the real Agent-first entry.
  wait_for "$1-home" Tools
  tap "$1-home" Tools
  wait_for "$1-tools" 'Tools, selected'
}
# A visible label or a one-pixel accessibility node is not a usable touch target.
usable_tile(){
  local density
  density=$(adb shell wm density | tr -d '\r' | tail -1 | sed -E 's/.* ([0-9]+)$/\1/')
  [[ "$density" =~ ^[0-9]+$ ]] || return 1
  python3 - "$dir/$1.xml" "$2" "$density" <<'PY'
import sys,re,xml.etree.ElementTree as E
label=sys.argv[2]; minimum=48*int(sys.argv[3])/160
for n in E.parse(sys.argv[1]).iter('node'):
    if label not in (n.get('text'),n.get('content-desc')) or n.get('clickable')!='true' or n.get('enabled')!='true': continue
    a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
    if c-a>=minimum and d-b>=minimum: break
else: raise SystemExit('No visible 48dp touch target for '+label)
PY
}
find_tile(){
  local file="$1" label="$2" width height
  read -r width height < <(adb shell wm size | tr -d '\r' | tail -1 | sed -E 's/.* ([0-9]+)x([0-9]+)$/\1 \2/')
  for direction in down up; do
    for i in $(seq 1 7); do
      dump "$file"
      if usable_tile "$file" "$label" 2>/dev/null; then return 0; fi
      if [[ "$direction" == down ]]; then
        adb shell input swipe "$((width/2))" "$((height*3/4))" "$((width/2))" "$((height/3))" 350
      else
        adb shell input swipe "$((width/2))" "$((height/3))" "$((width/2))" "$((height*3/4))" 350
      fi
    done
  done
  echo "Tool tile unavailable: $label" >&2; return 1
}
route(){
  local key="$1" tile="$2" heading="$3" action="$4" disabled="$5"
  find_tile "$key-entry" "$tile"
  tap "$key-entry" "$tile"
  wait_for "$key-screen" "$action"
  has "$key-screen" "$heading"
  check_inner "$key-screen" "$disabled"
  if [[ "$key" =~ ^(duplicates|similar|videos|screenshots|large-files|unused|unused-allowed)$ ]]; then
    has "$key-screen" Back
    has "$key-screen" 'Expand sheet'
    tap "$key-screen" 'Expand sheet'
    wait_for "$key-expanded" 'Collapse sheet'
    has "$key-expanded" "$heading"
    tap "$key-expanded" 'Collapse sheet'
    wait_for "$key-collapsed" 'Expand sheet'
  fi
  if [[ "$key" == duplicates ]]; then
    tap "$key-collapsed" 'Expand sheet'
    wait_for "$key-before-background" 'Collapse sheet'
    adb shell input keyevent KEYCODE_HOME
    adb shell am start -W -n "$pkg/.MainActivity" >/dev/null
    wait_for "$key-resumed" 'Collapse sheet'
    wait_for "$key-resumed-list" "$action"
    has "$key-resumed-list" "$heading"
    check_inner "$key-resumed-list" "$disabled"
  fi
  adb shell input keyevent 4
  wait_for "$key-return" 'Tools, selected'
  echo "PASS navigation and safe initial state: $tile" | tee -a "$dir/results.txt"
}
adb shell pm grant "$pkg" android.permission.READ_MEDIA_IMAGES
adb shell pm grant "$pkg" android.permission.READ_MEDIA_VIDEO
adb shell appops set "$pkg" GET_USAGE_STATS ignore
start_tools all
route duplicates 'Duplicates' 'Duplicates' 'Clean' 'Clean'
route similar 'Similar photos' 'Similar photos' 'Clean' 'Clean'
route videos 'Large videos' 'Large videos' 'Clean' 'Clean'
route screenshots 'Screenshots' 'Screenshots' 'Clean' 'Clean'
route large-files 'Large files' 'Large files' 'Choose files' 'Clean'
route unused 'Unused apps' 'Unused apps' 'Usage access required' ''
# Check the real Usage Access path without uninstalling any packages.
adb shell appops set "$pkg" GET_USAGE_STATS allow
route unused-allowed 'Unused apps' 'Unused apps' 'Clean' 'Clean'
adb shell appops set "$pkg" GET_USAGE_STATS ignore
route swipe 'Swipe photos' 'Swipe Photos' 'No photos available' ''
route photo 'Photo compressor' 'Photo Compressor' 'Choose photos' 'Continue →'
route video 'Video compressor' 'Video Compressor' 'Browse files' ''
route manage 'Manage files' 'Manage Files' 'Search files' ''
# Exercise the actual Android document picker and cancel without granting files.
picker_cancel(){
  local key="$1" tile="$2" action="$3"
  find_tile "$key-entry" "$tile"
  tap "$key-entry" "$tile"
  wait_for "$key-inner" "$action"
  tap "$key-inner" "$action"
  local seen=false
  for i in $(seq 1 15); do
    dump "$key-native"
    if python3 - "$dir/$key-native.xml" <<'PY'
import sys,xml.etree.ElementTree as E
assert any(n.get('package') in ('com.android.documentsui','com.google.android.documentsui') for n in E.parse(sys.argv[1]).iter('node'))
PY
    then seen=true; break; fi
    sleep 1
  done
  [[ "$seen" == true ]] || { echo 'Native document picker missing' >&2; return 1; }
  adb shell input keyevent 4
  wait_for "$key-cancelled" "$action"
  adb shell input keyevent 4
  wait_for "$key-return" 'Tools, selected'
  echo "PASS actual document picker cancellation: $tile" | tee -a "$dir/results.txt"
}
picker_cancel large-file-picker 'Large files' 'Choose files'
picker_cancel manager-picker 'Manage files' 'Browse files +'
route gallery 'Smart gallery' 'Smart gallery' 'Search filename' ''
# Actual MediaStore search and read-only preview, using one disposable PNG.
gallery_fixture=/sdcard/Pictures/ClenovaGalleryQA
gallery_tmp=$(mktemp -d)
gallery_cleanup(){ rm -rf "$gallery_tmp"; adb shell rm -rf "$gallery_fixture" || true; }
trap gallery_cleanup EXIT
python3 - "$gallery_tmp" <<'PY'
import struct,zlib,pathlib,sys
def chunk(t,d): return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
raw=(b'\x00'+bytes([31,112,209])*32)*32
pathlib.Path(sys.argv[1],'clenova-gallery-qa.png').write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',32,32,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(raw))+chunk(b'IEND',b''))
PY
adb shell mkdir -p "$gallery_fixture"
adb push "$gallery_tmp/clenova-gallery-qa.png" "$gallery_fixture/clenova-gallery-qa.png" >/dev/null
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file://$gallery_fixture/clenova-gallery-qa.png" >/dev/null
for attempt in $(seq 1 20); do
  rows=$(adb shell content query --uri content://media/external/images/media --projection _display_name)
  if grep -Fq 'clenova-gallery-qa.png' <<<"$rows"; then break; fi
  sleep 1
done
grep -Fq 'clenova-gallery-qa.png' <<<"$rows"
find_tile gallery-fixture-entry 'Smart gallery'
tap gallery-fixture-entry 'Smart gallery'
wait_for gallery-fixture 'Search filename'
tap gallery-fixture 'Photos'
wait_for gallery-query 'Search filename'
# Use the real editable field, not a hardcoded screen coordinate.
xy=$(python3 - "$dir/gallery-query.xml" <<'PY'
import sys,re,xml.etree.ElementTree as E
for n in E.parse(sys.argv[1]).iter('node'):
    if n.get('class')=='android.widget.EditText' and n.get('enabled')=='true':
        a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
        if c>a and d>b: print((a+c)//2,(b+d)//2); break
else: raise SystemExit('Gallery search field missing')
PY
)
adb shell input tap $xy
adb shell input text clenova-gallery-qa
wait_for gallery-typed 'Search'
tap gallery-typed Search
wait_for gallery-match 'clenova-gallery-qa.png'
tap gallery-match 'clenova-gallery-qa.png'
wait_for gallery-preview 'Read-only preview'
tap gallery-preview Close
wait_for gallery-return 'Videos'
tap gallery-return Videos
wait_for gallery-no-match 'No matching media'
if has gallery-no-match 'clenova-gallery-qa.png' 2>/dev/null; then echo 'Photo leaked into video results' >&2; exit 1; fi
adb shell test -f "$gallery_fixture/clenova-gallery-qa.png"
adb shell input keyevent 4
wait_for gallery-tools-return 'Tools, selected'
gallery_cleanup
trap - EXIT
echo 'PASS actual gallery search, preview, scope filter and original retained' | tee -a "$dir/results.txt"

# Denial path: no scan should begin; cancel returns to Tools.
adb shell am force-stop "$pkg"
adb shell pm revoke "$pkg" android.permission.READ_MEDIA_IMAGES
adb shell pm revoke "$pkg" android.permission.READ_MEDIA_VIDEO
adb shell pm revoke "$pkg" android.permission.READ_MEDIA_VISUAL_USER_SELECTED || true
start_tools denied
find_tile denied-entry Duplicates
tap denied-entry Duplicates
wait_for denied-dialog 'Media access needed'
adb shell input keyevent 4
wait_for denied-return 'Tools, selected'
adb shell pm grant "$pkg" android.permission.READ_MEDIA_IMAGES
adb shell pm grant "$pkg" android.permission.READ_MEDIA_VIDEO
echo 'PASS media permission cancellation' | tee -a "$dir/results.txt"
