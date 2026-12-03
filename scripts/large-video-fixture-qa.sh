#!/usr/bin/env bash
# Independent manual Clean fixture test: only disposable emulator videos.
set -euo pipefail
[[ "${CI:-}" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || { echo 'CI emulator required' >&2; exit 1; }
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
mkdir -p build/tools-final-evidence/video-fixture
pkg=com.clenova.app
fixture=/sdcard/Movies/ClenovaVideoQA
tmp=$(mktemp -d)
cleanup(){ rm -rf "$tmp"; adb shell am force-stop "$pkg" || true; adb shell rm -rf "$fixture" || true; }
trap cleanup EXIT
adb shell am force-stop "$pkg"
adb shell pm grant "$pkg" android.permission.READ_MEDIA_VIDEO
# Make a real playable MP4 above the 100 MiB threshold by adding a valid free atom.
# A small copy is the negative control; no fake media extension or metadata.
python3 - "$tmp" <<'PY'
import pathlib,shutil,struct,sys,subprocess
root=pathlib.Path(sys.argv[1])
source=pathlib.Path('app/src/androidTest/assets/compression_fixture.mp4')
assert source.is_file() and source.stat().st_size<100*1024*1024
small=root/'clenova-video-qa-small.mp4'
large=root/'clenova-video-qa-large.mp4'
subprocess.run(['ffmpeg','-hide_banner','-loglevel','error','-y','-stream_loop','59','-i',str(source),'-c','copy',str(small)],check=True)
shutil.copyfile(small,large)
target=101*1024*1024
padding=target-large.stat().st_size
assert padding>=8
with large.open('r+b') as out:
    out.seek(0,2);out.write(struct.pack('>I4s',padding,b'free'))
    out.truncate(target)
assert large.stat().st_size==target
PY
adb shell mkdir -p "$fixture"
for name in clenova-video-qa-large.mp4 clenova-video-qa-small.mp4; do
  adb push "$tmp/$name" "$fixture/$name" >/dev/null
  adb shell touch -t 202001010000 "$fixture/$name"
  adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file://$fixture/$name" >/dev/null
done
for attempt in $(seq 1 30); do
  rows=$(adb shell content query --uri content://media/external/video/media --projection _display_name:_size)
  if grep -q clenova-video-qa-large.mp4 <<<"$rows" && grep -q clenova-video-qa-small.mp4 <<<"$rows"; then break; fi
  sleep 1
done
grep -q clenova-video-qa-large.mp4 <<<"$rows"; grep -q clenova-video-qa-small.mp4 <<<"$rows"
onboarding_start large-video
dump(){
  qa_dump /sdcard/large-video-qa.xml "build/tools-final-evidence/video-fixture/$1.xml"
  adb exec-out screencap -p > "build/tools-final-evidence/video-fixture/$1.png"
}
tap(){
  local xy
  xy=$(python3 - "build/tools-final-evidence/video-fixture/$1.xml" "$2" <<'PY'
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
    if ! dump "$1"; then continue; fi
    if grep -Fq "$2" "build/tools-final-evidence/video-fixture/$1.xml"; then return; fi
    sleep 1
  done
  echo "Missing $2" >&2; return 1
}
wait_label home_after_cancel 'content-desc="Tools"'
tap home_after_cancel Tools
wait_label tools 'Large videos'
tap tools 'Large videos'
wait_label video_list 'Expand sheet'
tap video_list 'Expand sheet'
wait_label video_list 'Collapse sheet'
wait_label video_list 'clenova-video-qa-large.mp4, Not selected'
if grep -Fq 'clenova-video-qa-small.mp4' build/tools-final-evidence/video-fixture/video_list.xml; then echo 'Below-threshold video listed' >&2; exit 1; fi
tap video_list 'Preview video, clenova-video-qa-large.mp4'
wait_label video_preview 'Video preview'
if grep -Eq 'content-desc="(Expand|Collapse) sheet"' build/tools-final-evidence/video-fixture/video_preview.xml; then exit 1; fi
wait_label video_preview 'Resolution'
# Require a prepared native player, not merely the presence of a Play label.
for attempt in $(seq 1 20); do
  dump video_preview
  if python3 - build/tools-final-evidence/video-fixture/video_preview.xml <<'PY'
import sys,xml.etree.ElementTree as E
assert any(n.get('text')=='Play' and n.get('enabled')=='true' and n.get('clickable')=='true' for n in E.parse(sys.argv[1]).iter('node'))
PY
  then break; fi
  sleep 1
done
tap video_preview Play
wait_label playing 'Pause'
tap playing Pause
wait_label paused 'Play'
tap paused Keep
wait_label kept 'Remove keep mark'
adb shell input keyevent 4
wait_label video_kept 'clenova-video-qa-large.mp4, Keep'
adb shell test -f "$fixture/clenova-video-qa-large.mp4"
tap video_kept 'Preview video, clenova-video-qa-large.mp4'
wait_label preview_again 'Remove keep mark'
tap preview_again 'Remove keep mark'
adb shell input keyevent 4
wait_label video_list 'clenova-video-qa-large.mp4, Not selected'
tap video_list 'clenova-video-qa-large.mp4, Not selected'
wait_label video_selected '1 videos selected'
tap video_selected Clean
wait_label video_review 'Review large videos'
grep -Fq 'clenova-video-qa-large.mp4' build/tools-final-evidence/video-fixture/video_review.xml
if grep -Fq 'clenova-video-qa-small.mp4' build/tools-final-evidence/video-fixture/video_review.xml; then exit 1; fi
adb shell test -f "$fixture/clenova-video-qa-large.mp4"
tap video_review 'Move to Trash'
# Confirm only an Android system MediaProvider consent button, never an in-app lookalike.
consent=""
for attempt in $(seq 1 25); do
  dump video_android_consent
  consent=$(python3 - build/tools-final-evidence/video-fixture/video_android_consent.xml <<'PY'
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
[[ -n "$consent" ]] || { echo 'Native Trash consent button not found; no deletion authorized' >&2; cat build/tools-final-evidence/video-fixture/video_android_consent.xml >&2; exit 1; }
adb shell input tap $consent
for attempt in $(seq 1 25); do
  adb shell test -f "$fixture/clenova-video-qa-small.mp4"
  if ! adb shell test -f "$fixture/clenova-video-qa-large.mp4"; then break; fi
  sleep 1
done
adb shell test -f "$fixture/clenova-video-qa-small.mp4"
if adb shell test -f "$fixture/clenova-video-qa-large.mp4"; then echo 'Large video not moved to Trash' >&2; exit 1; fi
adb shell ls -a "$fixture" | grep -F ".trashed-" | grep -F "clenova-video-qa-large.mp4"
wait_label video_after_trash 'Large videos'
echo 'Large video threshold, playback, Keep and real native Trash fixture verified'
