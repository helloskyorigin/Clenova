#!/usr/bin/env bash
# SAF integration, isolated CI emulator only. Never authorize any non-fixture file.
set -euo pipefail
[[ "${CI:-}" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || { echo 'CI emulator required' >&2; exit 1; }
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
pkg=com.clenova.app
dir=build/tools-final-evidence/file-operations
mkdir -p "$dir"
tmp=$(mktemp -d)
root=/sdcard/Documents
large=clenova-file-qa-large.zip
small=clenova-file-qa-manager.zip
control=clenova-file-qa-keep.txt
cleanup(){
  adb shell am force-stop "$pkg" || true
  adb shell rm -f "$root/$large" "$root/$small" "$root/$control" || true
  rm -rf "$tmp"
}
trap cleanup EXIT
# Real ZIP archives, one exceeding the product's 100 MiB threshold.
python3 - "$tmp" <<'PY'
import pathlib,sys,zipfile
p=pathlib.Path(sys.argv[1])
with (p/'payload.bin').open('wb') as f: f.truncate(101*1024*1024)
with zipfile.ZipFile(p/'clenova-file-qa-large.zip','w',compression=zipfile.ZIP_STORED) as z: z.write(p/'payload.bin','fixture.bin')
with zipfile.ZipFile(p/'clenova-file-qa-manager.zip','w') as z: z.writestr('fixture.txt','Disposable file manager fixture')
(p/'clenova-file-qa-keep.txt').write_text('Do not delete this control fixture')
PY
adb shell mkdir -p "$root"
for name in "$large" "$small" "$control"; do
  adb push "$tmp/$name" "$root/$name" >/dev/null
  adb shell touch -t 202001010000 "$root/$name"
done
hash_file(){ adb shell sha256sum "$root/$1" | tr -d '\r' | awk '{print $1}'; }
large_hash=$(hash_file "$large")
small_hash=$(hash_file "$small")
control_hash=$(hash_file "$control")
[[ "$large_hash" =~ ^[0-9a-f]{64}$ && "$small_hash" =~ ^[0-9a-f]{64}$ && "$control_hash" =~ ^[0-9a-f]{64}$ ]]
assert_original(){ [[ "$(hash_file "$1")" == "$2" ]]; }
dump(){
  qa_dump /sdcard/file-operations.xml "$dir/$1.xml"
  adb exec-out screencap -p > "$dir/$1.png"
}
# Match only visible nodes from the intended package; resolve a native filename's
# clickable ancestor if DocumentsUI exposes the title in a non-clickable child.
locate(){
  python3 - "$dir/$1.xml" "$2" "$3" "$4" <<'PY'
import sys,re,xml.etree.ElementTree as E
root=E.parse(sys.argv[1]).getroot()
label,mode,action=sys.argv[2:]
nodes=list(root.iter('node'))
parents={c:p for p in root.iter() for c in p}
packages=('com.android.documentsui','com.google.android.documentsui') if mode=='native' else ('com.clenova.app',)
for n in nodes:
    if n.get('package') not in packages or label not in (n.get('text'),n.get('content-desc')): continue
    if action=='present':
        sys.exit(0)
    target=n
    while target is not None and target.get('package') in packages:
        if target.get('enabled')=='true' and target.get('clickable')=='true':
            if action=='confirm' and not target.get('resource-id','').endswith(':id/button1'): break
            a,b,c,d=map(int,re.findall(r'\d+',target.get('bounds','')))
            if c>a and d>b:
                print((a+c)//2,(b+d)//2);sys.exit(0)
        target=parents.get(target)
sys.exit(1)
PY
}
wait_label(){
  local key="$1" label="$2" mode="${3:-app}"
  for i in $(seq 1 25); do
    dump "$key"
    if locate "$key" "$label" "$mode" present; then return 0; fi
    sleep 1
  done
  echo "Missing $mode label: $label ($key)" >&2
  cat "$dir/$key.xml" >&2
  return 1
}
tap(){
  local key="$1" label="$2" mode="${3:-app}" action="${4:-tap}" xy
  for i in $(seq 1 18); do
    dump "$key"
    if xy=$(locate "$key" "$label" "$mode" "$action"); then
      adb shell input tap $xy
      return 0
    fi
    sleep 1
  done
  echo "Missing clickable $mode label: $label ($key)" >&2
  cat "$dir/$key.xml" >&2
  return 1
}
choose_fixture(){
  local key="$1" name="$2"
  # The app requests local Documents as the initial URI. The system picker
  # must actually expose the exact fixture; never select an approximate match.
  tap "$key-native" "$name" native
}
assert_removed(){
  local name="$1"
  for i in $(seq 1 20); do
    if ! adb shell test -f "$root/$name"; then return 0; fi
    sleep 1
  done
  echo "Approved fixture still exists: $name" >&2; return 1
}
onboarding_start file-ops agent
tap tools Tools
tap large-entry 'Large files'
tap large-expand 'Expand sheet'
wait_label large-expanded 'Collapse sheet'
tap large-picker 'Choose files'
choose_fixture large "$large"
wait_label large-loaded "$large, Not selected"
tap large-select "$large, Not selected"
wait_label large-selected '1 files selected'
tap large-clean Clean
wait_label large-review 'Review large files'
wait_label large-reviewed "$large"
tap large-confirm 'Remove permanently'
wait_label large-dialog 'Permanently remove files?'
tap large-cancel Cancel
wait_label large-cancelled 'Review large files'
assert_original "$large" "$large_hash"
assert_original "$small" "$small_hash"
assert_original "$control" "$control_hash"
tap large-reconfirm 'Remove permanently'
wait_label large-dialog-again 'Permanently remove files?'
tap large-authorize 'Remove permanently' app confirm
assert_removed "$large"
assert_original "$small" "$small_hash"
assert_original "$control" "$control_hash"
wait_label large-done 'Large files'
# Wait for the removal result to unlock the workspace before Back.
wait_label large-empty '0 files selected'
adb shell input keyevent 4
wait_label return-tools 'Tools, selected'
echo 'PASS Large Files: actual SAF grant, exact review, cancellation, confirmed fixture removal, control retained'
# Independent direct document grant for Manage Files.
# Scroll the dashboard if the Manage group is below the viewport.
for i in $(seq 1 5); do
  dump manager-entry
  if locate manager-entry 'Manage files' app present; then break; fi
  adb shell input swipe 500 1750 500 750 350
done
tap manager-entry 'Manage files'
tap manager-picker 'Browse files +'
choose_fixture manager "$small"
wait_label manager-loaded "$small"
tap manager-details "File details, $small"
wait_label manager-sheet 'File details'
tap manager-delete Delete
wait_label manager-dialog 'Delete selected files?'
tap manager-cancel Cancel
wait_label manager-cancelled 'File details'
assert_original "$small" "$small_hash"
assert_original "$control" "$control_hash"
tap manager-delete-again Delete
wait_label manager-dialog-again 'Delete selected files?'
tap manager-authorize Delete app confirm
assert_removed "$small"
assert_original "$control" "$control_hash"
wait_label manager-done 'Browse files +'
adb shell input keyevent 4
wait_label final-tools 'Tools, selected'
echo 'PASS Manage Files: actual SAF grant, file details, explicit cancel and removal, control retained'
