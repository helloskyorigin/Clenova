#!/usr/bin/env bash
set -euo pipefail
# This suite deliberately exercises a denied-access proposal; preserve the real
# Autopilot history but revoke media grants only on the disposable emulator.
[[ "${CI:-}" == true && "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || { echo 'CI emulator required' >&2; exit 1; }
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
mkdir -p build/agent-evidence
adb shell am force-stop com.clenova.app
for permission in READ_MEDIA_IMAGES READ_MEDIA_VIDEO READ_MEDIA_VISUAL_USER_SELECTED; do
  adb shell pm revoke com.clenova.app "android.permission.$permission"
done
onboarding_start agent-1
dump() {
  qa_dump /sdcard/agent-qa.xml "build/agent-evidence/$1.xml"
  adb exec-out screencap -p > "build/agent-evidence/$1.png"
}
tap() {
  local xy
  xy="$(python3 - "$1" "$2" <<'PY'
import sys,xml.etree.ElementTree as ET,re
nodes=[n for n in ET.parse(sys.argv[1]).iter('node') if n.get('text')==sys.argv[2] or n.get('content-desc')==sys.argv[2]]
if not nodes: raise SystemExit('Missing UI element: '+sys.argv[2])
a,b,c,d=map(int,re.findall(r'\d+',nodes[-1].get('bounds')))
print((a+c)//2,(b+d)//2)
PY
)"
  adb shell input tap $xy
  sleep 1
}
dump home
tap build/agent-evidence/home.xml Agent
dump welcome
grep -F 'How can I help your phone?' build/agent-evidence/welcome.xml
for label in 'Ready for you' 'Check my storage' 'Free up storage' 'Organize my photos' 'Find unused apps' 'Tell me what your phone needs...'; do
  grep -F "$label" build/agent-evidence/welcome.xml >/dev/null
done
tap build/agent-evidence/welcome.xml 'Organize my photos'
dump access_prompt
grep -F 'Media access needed' build/agent-evidence/access_prompt.xml
adb shell input keyevent 4
sleep 1
dump chat
grep -F 'Review similar photos' build/agent-evidence/chat.xml
grep -F 'Tell me what your phone needs...' build/agent-evidence/chat.xml
grep -F 'content-desc="Tools"' build/agent-evidence/chat.xml
grep -F 'Current request' build/agent-evidence/chat.xml
tap build/agent-evidence/chat.xml 'Agent menu'
dump drawer
grep -F 'Control center' build/agent-evidence/drawer.xml
grep -F 'Current task' build/agent-evidence/drawer.xml
grep -F 'New task' build/agent-evidence/drawer.xml
drawer_find() {
  local name="$1" label="$2"
  for attempt in $(seq 1 6); do
    dump "$name"
    if python3 - "build/agent-evidence/$name.xml" "$label" <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
assert any(n.get('content-desc')==sys.argv[2] and n.get('clickable')=='true' and n.get('enabled')=='true' for n in nodes)
PY
    then return 0; fi
    adb shell input swipe 300 1800 300 780 350
  done
  echo "Missing drawer control: $label" >&2; return 1
}
drawer_find drawer 'Pending decisions'
tap build/agent-evidence/drawer.xml 'Pending decisions'
dump decisions
grep -F 'Suggested action' build/agent-evidence/decisions.xml
grep -F 'Review similar photos' build/agent-evidence/decisions.xml
tap build/agent-evidence/decisions.xml 'Return to task'
dump returned_task
grep -F 'Current request' build/agent-evidence/returned_task.xml
tap build/agent-evidence/returned_task.xml 'Agent menu'
drawer_find drawer Autopilot
tap build/agent-evidence/drawer.xml Autopilot
dump drawer_autopilot
grep -F 'Back to Agent' build/agent-evidence/drawer_autopilot.xml
tap build/agent-evidence/drawer_autopilot.xml 'Back to Agent'
dump restored
grep -F 'Review similar photos' build/agent-evidence/restored.xml
tap build/agent-evidence/restored.xml 'Agent menu'
drawer_find drawer_history_entry 'Activity history'
tap build/agent-evidence/drawer_history_entry.xml 'Activity history'
dump drawer_history
grep -F 'Back to Agent' build/agent-evidence/drawer_history.xml
for label in 'Your phone, better managed.' 'Items moved to Trash' 'Activities' 'All' 'Agent' 'Cleaning' 'Tools'; do
  grep -F "$label" build/agent-evidence/drawer_history.xml >/dev/null
done
tap build/agent-evidence/drawer_history.xml 'Agent'
dump history_agent_filter
# Autopilot smoke precedes Agent smoke and writes a real history event.
python3 - build/agent-evidence/history_agent_filter.xml <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
assert any(n.get('content-desc')=='Agent' and n.get('selected')=='true' for n in nodes),'Agent filter not selected'
assert any(n.get('text')=='Autopilot check' for n in nodes),'Missing real background check entry'
PY
tap build/agent-evidence/history_agent_filter.xml 'Autopilot check'
dump history_details
grep -F 'Activity details' build/agent-evidence/history_details.xml
grep -F 'Media items examined' build/agent-evidence/history_details.xml
adb shell input keyevent 4
sleep 1
dump history_back
tap build/agent-evidence/history_back.xml 'Cleaning'
dump history_cleaning_filter
if grep -F 'text="Autopilot check"' build/agent-evidence/history_cleaning_filter.xml; then exit 1; fi
tap build/agent-evidence/history_cleaning_filter.xml 'Tools'
dump history_tools_filter
if grep -F 'text="Autopilot check"' build/agent-evidence/history_tools_filter.xml; then exit 1; fi
adb shell input keyevent 4
sleep 1
dump history_return
tap build/agent-evidence/history_return.xml 'Agent menu'
drawer_find drawer_settings_entry 'Agent settings'
tap build/agent-evidence/drawer_settings_entry.xml 'Agent settings'
dump drawer_settings
grep -F 'Back to Agent' build/agent-evidence/drawer_settings.xml
python3 - build/agent-evidence/drawer_settings.xml <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
labels={n.get('text') for n in nodes}
for label in ('Agent settings','Your Agent','Intelligence with control.','PREFERENCES','Agent language','Notifications','SAFETY & ACCESS','Cleanup protection','Agent permissions','Conversation privacy'):
    assert label in labels,'Missing Agent Settings surface: '+label
for label in ('Appearance','Autopilot','Activity history','Connect AI (private test)','Disconnect AI','About Clenova'):
    assert label not in labels,'Unexpected general/developer setting: '+label
PY
tap build/agent-evidence/drawer_settings.xml 'Agent language'
dump language_sheet
grep -F 'Choose how your Agent communicates.' build/agent-evidence/language_sheet.xml
tap build/agent-evidence/language_sheet.xml 'Expand sheet'
dump language_expanded
grep -F 'Collapse sheet' build/agent-evidence/language_expanded.xml
tap build/agent-evidence/language_expanded.xml 'हिन्दी'
dump language_selected
adb shell run-as com.clenova.app cat shared_prefs/clenova_preferences.xml | grep -F 'name="agent_response_language">hi<'
tap build/agent-evidence/language_selected.xml 'English'
dump language_restored
adb shell run-as com.clenova.app cat shared_prefs/clenova_preferences.xml | grep -F 'name="agent_response_language">en<'
tap build/agent-evidence/language_restored.xml 'Collapse sheet'
dump language_collapsed
grep -F 'Expand sheet' build/agent-evidence/language_collapsed.xml
tap build/agent-evidence/language_collapsed.xml 'Close sheet'
dump sheets_home
tap build/agent-evidence/sheets_home.xml Notifications
dump notification_sheet
grep -F 'Agent updates' build/agent-evidence/notification_sheet.xml
tap build/agent-evidence/notification_sheet.xml 'Close sheet'
dump protection_entry
tap build/agent-evidence/protection_entry.xml 'Cleanup protection'
dump protection_sheet
grep -F 'Smart protection' build/agent-evidence/protection_sheet.xml
grep -F 'Favorite photos' build/agent-evidence/protection_sheet.xml
tap build/agent-evidence/protection_sheet.xml 'Close sheet'
dump permission_entry
tap build/agent-evidence/permission_entry.xml 'Agent permissions'
dump permissions_sheet
grep -F 'Photos &amp; videos' build/agent-evidence/permissions_sheet.xml
tap build/agent-evidence/permissions_sheet.xml 'Close sheet'
dump privacy_entry
tap build/agent-evidence/privacy_entry.xml 'Conversation privacy'
dump privacy_sheet
grep -F 'Temporary conversation' build/agent-evidence/privacy_sheet.xml
tap build/agent-evidence/privacy_sheet.xml 'Close sheet'
dump sheets_done
grep -F 'Back to Agent' build/agent-evidence/sheets_done.xml
adb shell input keyevent 4
sleep 1
dump settings_return
tap build/agent-evidence/settings_return.xml 'Agent menu'
drawer_find drawer_clear_entry 'Clear conversation'
tap build/agent-evidence/drawer_clear_entry.xml 'Clear conversation'
dump clear_confirm
grep -F 'Clear conversation?' build/agent-evidence/clear_confirm.xml
# Native dialog labels may be capitalized by the current theme.
adb shell input keyevent 4
sleep 1
dump restored
grep -F 'Review similar photos' build/agent-evidence/restored.xml
adb shell am force-stop com.clenova.app
onboarding_start agent-2
dump relaunched
tap build/agent-evidence/relaunched.xml Agent
dump resumed
grep -F 'Review similar photos' build/agent-evidence/resumed.xml
tap build/agent-evidence/resumed.xml 'New conversation'
dump new
grep -F 'How can I help your phone?' build/agent-evidence/new.xml
adb shell am force-stop com.clenova.app
onboarding_start agent-3
dump cleared_home
tap build/agent-evidence/cleared_home.xml Agent
dump cleared
grep -F 'How can I help your phone?' build/agent-evidence/cleared.xml
if grep -F 'Review similar photos' build/agent-evidence/cleared.xml; then exit 1; fi
tap build/agent-evidence/cleared.xml 'Organize my photos'
dump clear_access_prompt
grep -F 'Media access needed' build/agent-evidence/clear_access_prompt.xml
adb shell input keyevent 4
sleep 1
dump clear_chat
tap build/agent-evidence/clear_chat.xml 'Agent menu'
drawer_find clear_drawer 'Clear conversation'
tap build/agent-evidence/clear_drawer.xml 'Clear conversation'
dump clear_dialog
xy="$(python3 - build/agent-evidence/clear_dialog.xml <<'PY'
import sys,re,xml.etree.ElementTree as E
for n in E.parse(sys.argv[1]).iter('node'):
    if n.get('text','').lower()=='clear' and n.get('clickable')=='true' and n.get('enabled')=='true':
        a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds')));print((a+c)//2,(b+d)//2);break
else: raise SystemExit('Clear confirmation missing')
PY
)"
adb shell input tap $xy
sleep 1
dump clear_done
grep -F 'How can I help your phone?' build/agent-evidence/clear_done.xml
if grep -F 'Review similar photos' build/agent-evidence/clear_done.xml; then exit 1; fi
adb shell am force-stop com.clenova.app
onboarding_start agent-4
dump clear_restart_home
tap build/agent-evidence/clear_restart_home.xml Agent
dump clear_restart
grep -F 'How can I help your phone?' build/agent-evidence/clear_restart.xml
if grep -F 'Review similar photos' build/agent-evidence/clear_restart.xml; then exit 1; fi
adb logcat -d -s AndroidRuntime:E > build/agent-evidence/runtime.log
if grep -F 'FATAL EXCEPTION' build/agent-evidence/runtime.log; then exit 1; fi
