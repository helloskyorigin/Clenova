#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
mkdir -p build/home-evidence
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell wm size 1080x2400
adb shell wm density 420
adb shell am force-stop com.clenova.app
onboarding_start home-1 agent
qa_dump /sdcard/agent-start.xml build/home-evidence/agent-start.xml
python3 - <<'PY'
import xml.etree.ElementTree as E
nodes=list(E.parse('build/home-evidence/agent-start.xml').iter('node'))
assert any(n.get('content-desc')=='Agent, selected' and n.get('selected')=='true' for n in nodes)
assert any(n.get('content-desc')=='Tools' and n.get('clickable')=='true' for n in nodes)
assert not any(n.get('content-desc') in ('Home','Home, selected') and n.get('clickable')=='true' for n in nodes)
PY
qa_phone_overview home-1
qa_dump /sdcard/home.xml build/home-evidence/home.xml
adb exec-out screencap -p > build/home-evidence/home.png
grep -F 'Autopilot' build/home-evidence/home.xml
grep -F 'Reclaim your space.' build/home-evidence/home.xml
grep -F 'Clenova' build/home-evidence/home.xml
grep -F 'Device storage' build/home-evidence/home.xml
grep -F 'Agent' build/home-evidence/home.xml
grep -F 'Tools' build/home-evidence/home.xml
# Phase 38: navigate from Home to the Tools landing; check scope and return paths.
tools_dump() {
  qa_dump /sdcard/tools-qa.xml "build/home-evidence/$1.xml"
  adb exec-out screencap -p > "build/home-evidence/$1.png"
}
tools_tap() {
  local xy
  xy="$(python3 - "$1" "$2" <<'PY'
import sys, xml.etree.ElementTree as ET, re
nodes=[n for n in ET.parse(sys.argv[1]).iter('node') if n.get('content-desc')==sys.argv[2] and n.get('clickable')=='true']
if not nodes: nodes=[n for n in ET.parse(sys.argv[1]).iter('node') if n.get('text')==sys.argv[2] or n.get('content-desc')==sys.argv[2]]
if not nodes: raise SystemExit('Missing UI element: '+sys.argv[2])
a,b,c,d=map(int,re.findall(r'\d+',nodes[-1].get('bounds')))
print((a+c)//2,(b+d)//2)
PY
)"
  adb shell input tap $xy
  sleep 1
}
# Tools has a fixed navigation bar and a scrollable dashboard.
tools_scroll_find() {
  local file="$1" label="$2" direction
  for direction in down up; do
    for attempt in $(seq 1 7); do
      tools_dump "$file"
      if python3 - "build/home-evidence/$file.xml" "$label" <<'PY'
import sys,re,xml.etree.ElementTree as E
for n in E.parse(sys.argv[1]).iter('node'):
    if n.get('content-desc')==sys.argv[2] and n.get('clickable')=='true':
        a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')))
        if c>a and d>b: sys.exit(0)
sys.exit(1)
PY
      then return 0; fi
      local xy
      xy=$(python3 - "build/home-evidence/$file.xml" "$direction" <<'PY'
import sys,re,xml.etree.ElementTree as E
nodes=[n for n in E.parse(sys.argv[1]).iter('node') if n.get('class')=='android.widget.ScrollView']
assert nodes, 'Missing scrollable Tools body'
a,b,c,d=map(int,re.findall(r'\d+',nodes[0].get('bounds')))
x=(a+c)//2;y1=b+(d-b)*3//4;y2=b+(d-b)//4
if sys.argv[2]=='up': y1,y2=y2,y1
print(x,y1,x,y2)
PY
)
      adb shell input swipe $xy 350
      sleep 1
    done
  done
  echo "Missing Tools action: $label" >&2; return 1
}
verify_home_primary() {
  python3 - "$1" <<'PY'
import sys, re, xml.etree.ElementTree as ET
nodes=list(ET.parse(sys.argv[1]).iter('node'))
for label in ('Storage details','Autopilot settings'):
    matches=[n for n in nodes if (n.get('text')==label or n.get('content-desc')==label) and n.get('clickable')=='true' and n.get('enabled')=='true']
    assert matches, 'Missing accessible Home action: '+label
    assert any((lambda a,b,c,d:c>a and d>b)(*map(int,re.findall(r'\d+',n.get('bounds')))) for n in matches), 'Hidden Home action: '+label
assert not any(n.get('content-desc') in ('Home','Home, selected') and n.get('clickable')=='true' for n in nodes), 'Removed Home tab visible'
assert not any(n.get('text') in ('Quick actions','Smart Scan') for n in nodes), 'Legacy Home shortcut visible'
PY
}
verify_home_primary build/home-evidence/home.xml
tools_tap build/home-evidence/home.xml 'Storage details'
tools_dump home_storage_half
grep -F 'Device storage' build/home-evidence/home_storage_half.xml
tools_tap build/home-evidence/home_storage_half.xml 'Expand sheet'
tools_dump home_storage_details
for label in 'Device storage' 'Storage breakdown' 'Available space' 'Photos' 'Videos' 'Apps &amp; other' 'Refresh storage' 'Collapse sheet'; do
  grep -F "$label" build/home-evidence/home_storage_details.xml
done
tools_tap build/home-evidence/home_storage_details.xml 'Refresh storage'
tools_dump home_storage_refreshed
grep -F 'Device storage' build/home-evidence/home_storage_refreshed.xml
tools_tap build/home-evidence/home_storage_refreshed.xml 'Collapse sheet'
tools_dump home_storage_collapsed
tools_tap build/home-evidence/home_storage_collapsed.xml 'Close sheet'
sleep 1
tools_dump home_after_storage
verify_home_primary build/home-evidence/home_after_storage.xml
# Real empty review plan is non-destructive. Back returns to Home.
tools_scroll_find home_after_storage "Review plan"
tools_tap build/home-evidence/home_after_storage.xml "Review plan"
tools_dump home_review_plan
grep -F 'content-desc="Expand sheet"' build/home-evidence/home_review_plan.xml
tools_tap build/home-evidence/home_review_plan.xml "Expand sheet"
tools_dump home_review_plan
grep -F 'content-desc="Collapse sheet"' build/home-evidence/home_review_plan.xml
python3 - <<'PY'
import xml.etree.ElementTree as ET
nodes=list(ET.parse('build/home-evidence/home_review_plan.xml').iter('node'))
texts={n.get('text') for n in nodes}
for label in ('Cleanup plan','Agent discovery','Quick scan','Duplicate photos','Similar photos','Large videos','Review & approve'):
    assert label in texts, 'Missing plan face content: '+label
assert any(n.get('text')=='Review & approve' and n.get('enabled')=='false' for n in nodes), 'Unchecked plan must not authorize cleanup'
assert '4.2 GB' not in texts and '86 files' not in texts, 'Synthetic plan data leaked'
assert not any(n.get('content-desc') in ('Home, selected','Tools','Agent') and n.get('clickable')=='true' for n in nodes), 'Unexpected bottom navigation'
PY
tools_tap build/home-evidence/home_review_plan.xml "Quick scan"
tools_dump home_quick_permission
grep -F "Media access needed" build/home-evidence/home_quick_permission.xml
adb shell input keyevent 4
sleep 1
tools_dump home_review_plan
tools_tap build/home-evidence/home_review_plan.xml "Duplicate photos"
tools_dump home_duplicate_permission
grep -F "Media access needed" build/home-evidence/home_duplicate_permission.xml
adb shell input keyevent 4
sleep 1
tools_dump home_review_plan
tools_tap build/home-evidence/home_review_plan.xml "Similar photos"
tools_dump home_similar_permission
grep -F "Media access needed" build/home-evidence/home_similar_permission.xml
adb shell input keyevent 4
sleep 1
tools_dump home_review_plan
tools_tap build/home-evidence/home_review_plan.xml "Large videos"
tools_dump home_video_permission
grep -F "Media access needed" build/home-evidence/home_video_permission.xml
adb shell input keyevent 4
sleep 1
tools_dump home_review_plan
tools_tap build/home-evidence/home_review_plan.xml "Back"
tools_dump home_after_storage
verify_home_primary build/home-evidence/home_after_storage.xml
# Verify both entry points into Agent preferences and Settings.
tools_tap build/home-evidence/home_after_storage.xml "Autopilot settings"
tools_dump home_autopilot_half
tools_tap build/home-evidence/home_autopilot_half.xml "Expand sheet"
tools_dump home_autopilot
for label in 'Autopilot' 'Always one step ahead.' 'Last check' 'Next check' 'Check frequency' 'Duplicate photos' 'Similar photos' 'Large videos'; do
  grep -F "$label" build/home-evidence/home_autopilot.xml
done
if grep -F 'Unnecessary files' build/home-evidence/home_autopilot.xml; then exit 1; fi
tools_tap build/home-evidence/home_autopilot.xml "Close sheet"
tools_dump home_after_autopilot
verify_home_primary build/home-evidence/home_after_autopilot.xml
tools_tap build/home-evidence/home_after_autopilot.xml Settings
tools_dump settings_main
tools_tap build/home-evidence/settings_main.xml "Agent preferences"
tools_dump settings_autopilot
tools_tap build/home-evidence/settings_autopilot.xml "Back to Settings"
tools_dump settings_return
tools_tap build/home-evidence/settings_return.xml "Back to Home"
tools_dump home_after_storage
verify_home_primary build/home-evidence/home_after_storage.xml
# Exercise the centered Agent + Tools navigation without invoking scans or deletion.
verify_nav() {
  python3 - "$1" "$2" <<'PY'
import sys, re, xml.etree.ElementTree as ET
nodes=list(ET.parse(sys.argv[1]).iter('node'))
tabs=('Agent','Tools')
assert not any(n.get('content-desc') in ('Clean','Clean, selected','Home','Home, selected') and n.get('clickable')=='true' for n in nodes), 'Legacy Clean tab visible'
for tab in tabs:
    expected=tab+(', selected' if tab==sys.argv[2] else '')
    matches=[n for n in nodes if n.get('content-desc')==expected and n.get('clickable')=='true']
    assert len(matches)==1, 'Missing or duplicate navigation item: '+expected
    node=matches[0]
    assert node.get('selected')==str(tab==sys.argv[2]).lower(), 'Wrong selected state: '+tab
    a,b,c,d=map(int,re.findall(r'\d+',node.get('bounds')))
    assert c>a and d>b, 'Invisible navigation item: '+tab
PY
}
verify_nav build/home-evidence/home_after_storage.xml Overview
tools_tap build/home-evidence/home_after_storage.xml Agent
tools_dump nav_agent
verify_nav build/home-evidence/nav_agent.xml Agent
tools_tap build/home-evidence/nav_agent.xml Tools
tools_dump tools
verify_nav build/home-evidence/tools.xml Tools
python3 - <<'PY2'
import xml.etree.ElementTree as ET
nodes=list(ET.parse('build/home-evidence/tools.xml').iter('node'))
labels=('Duplicates','Similar photos','Large videos','Screenshots','Large files','Unused apps')
for label in labels:
    assert any(n.get('content-desc')==label and n.get('clickable')=='true' for n in nodes), 'Missing tile '+label
assert not any(n.get('text') in ('Contacts Cleaner','App Manager','Speaker Cleaner','Internet Speed Test','Storage cleanup') for n in nodes), 'Unexpected legacy tool on face'
PY2
tools_scroll_find tools 'Duplicates'
tools_tap build/home-evidence/tools.xml 'Duplicates'
tools_dump manual_duplicates_permission
grep -F 'Media access needed' build/home-evidence/manual_duplicates_permission.xml
adb shell input keyevent 4
sleep 1
tools_dump tools_after_duplicate_cancel
verify_nav build/home-evidence/tools_after_duplicate_cancel.xml Tools
tools_scroll_find tools_after_duplicate_cancel 'Similar photos'
tools_tap build/home-evidence/tools_after_duplicate_cancel.xml 'Similar photos'
tools_dump manual_similar_permission
grep -F 'Media access needed' build/home-evidence/manual_similar_permission.xml
adb shell input keyevent 4
sleep 1
tools_dump tools_after_similar_cancel
verify_nav build/home-evidence/tools_after_similar_cancel.xml Tools
tools_scroll_find tools_after_similar_cancel 'Large videos'
tools_tap build/home-evidence/tools_after_similar_cancel.xml 'Large videos'
tools_dump manual_videos_permission
grep -F 'Media access needed' build/home-evidence/manual_videos_permission.xml
adb shell input keyevent 4
sleep 1
tools_dump tools_after_video_cancel
verify_nav build/home-evidence/tools_after_video_cancel.xml Tools
tools_scroll_find tools_after_video_cancel 'Screenshots'
tools_tap build/home-evidence/tools_after_video_cancel.xml 'Screenshots'
tools_dump manual_shots_permission
grep -F 'Media access needed' build/home-evidence/manual_shots_permission.xml
adb shell input keyevent 4
sleep 1
tools_dump tools_after_shots_cancel
verify_nav build/home-evidence/tools_after_shots_cancel.xml Tools
tools_scroll_find tools_after_shots_cancel 'Large files'
tools_tap build/home-evidence/tools_after_shots_cancel.xml 'Large files'
tools_dump manual_large_files
grep -F 'Choose files' build/home-evidence/manual_large_files.xml
grep -F 'Delete may permanently remove selected files.' build/home-evidence/manual_large_files.xml
adb shell input keyevent 4
sleep 1
tools_dump tools_after_large_cancel
verify_nav build/home-evidence/tools_after_large_cancel.xml Tools
tools_scroll_find tools_after_large_cancel 'Unused apps'
tools_tap build/home-evidence/tools_after_large_cancel.xml 'Unused apps'
tools_dump manual_unused_permission
grep -F 'Usage access required' build/home-evidence/manual_unused_permission.xml
adb shell input keyevent 4
sleep 1
tools_dump tools_after_unused_cancel
verify_nav build/home-evidence/tools_after_unused_cancel.xml Tools
tools_scroll_find tools_after_unused_cancel 'Swipe photos'
tools_tap build/home-evidence/tools_after_unused_cancel.xml 'Swipe photos'
tools_dump swipe_entry
grep -F 'Swipe Photos' build/home-evidence/swipe_entry.xml
adb shell input keyevent 4
sleep 1
tools_dump tools_after_swipe
verify_nav build/home-evidence/tools_after_swipe.xml Tools
tools_scroll_find tools_after_swipe 'Video compressor'
tools_tap build/home-evidence/tools_after_swipe.xml 'Video compressor'
tools_dump video_compressor
grep -F 'Video Compressor' build/home-evidence/video_compressor.xml
grep -F 'Browse files' build/home-evidence/video_compressor.xml
adb shell input keyevent 4
sleep 1
tools_dump tools_after_video
verify_nav build/home-evidence/tools_after_video.xml Tools
tools_scroll_find tools_after_video 'Photo compressor'
tools_tap build/home-evidence/tools_after_video.xml 'Photo compressor'
tools_dump photo_compressor
grep -F 'Photo Compressor' build/home-evidence/photo_compressor.xml
adb shell input keyevent 4
sleep 1
tools_dump tools_restored
verify_nav build/home-evidence/tools_restored.xml Tools
tools_scroll_find tools_optimize_bottom 'Manage files'
verify_nav build/home-evidence/tools_optimize_bottom.xml Tools
tools_tap build/home-evidence/tools_restored.xml Settings
tools_dump tools_settings
tools_tap build/home-evidence/tools_settings.xml 'Back to Tools'
tools_dump tools_returned
grep -F 'Tools, selected' build/home-evidence/tools_returned.xml
adb shell input keyevent 4
sleep 1
tools_dump tools_back_home
verify_nav build/home-evidence/tools_back_home.xml Agent
adb shell wm size 720x1280
adb shell wm density 320
adb shell am force-stop com.clenova.app
onboarding_start home-2
qa_dump /sdcard/home-compact.xml build/home-evidence/home-compact.xml
adb exec-out screencap -p > build/home-evidence/home-compact.png
grep -F 'Agent' build/home-evidence/home-compact.xml
grep -F 'Tools' build/home-evidence/home-compact.xml
verify_home_primary build/home-evidence/home-compact.xml
verify_nav build/home-evidence/home-compact.xml Overview
adb shell wm size reset
adb shell wm density reset
