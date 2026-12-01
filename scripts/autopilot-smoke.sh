#!/usr/bin/env bash
# CI emulator only: run a real read-only job, then revoke media access.
set -euo pipefail
pkg=com.clenova.app
job=4410453
mkdir -p build/autopilot-evidence
source "$(dirname "${BASH_SOURCE[0]}")/onboarding-smoke-helper.sh"
adb shell am force-stop "$pkg"
adb shell pm grant "$pkg" android.permission.READ_MEDIA_IMAGES
adb shell pm grant "$pkg" android.permission.READ_MEDIA_VIDEO
onboarding_start autopilot
# Exercise the approved controls before the real scan so the final receipt is fresh.
dump_auto(){
  adb shell uiautomator dump /sdcard/autopilot-qa.xml >/dev/null
  adb pull /sdcard/autopilot-qa.xml "build/autopilot-evidence/$1.xml" >/dev/null
  adb exec-out screencap -p > "build/autopilot-evidence/$1.png"
}
tap_auto(){
  local xy
  xy="$(python3 - "build/autopilot-evidence/$1.xml" "$2" <<'PY'
import sys,re,xml.etree.ElementTree as E
nodes=[n for n in E.parse(sys.argv[1]).iter('node') if (n.get('text')==sys.argv[2] or n.get('content-desc')==sys.argv[2]) and n.get('clickable')=='true' and n.get('enabled')=='true']
if not nodes: raise SystemExit('Missing Autopilot action: '+sys.argv[2])
a,b,c,d=map(int,re.findall(r'\d+',nodes[-1].get('bounds')))
assert c>a and d>b,'Invisible action'
print((a+c)//2,(b+d)//2)
PY
)"
  adb shell input tap $xy
  sleep 1
}
pref_auto(){ adb shell run-as "$pkg" cat shared_prefs/clenova_preferences.xml; }
sleep 2
dump_auto controls_home
tap_auto controls_home 'Autopilot settings'
dump_auto controls_half
tap_auto controls_half 'Expand sheet'
dump_auto controls_active
grep -F 'Always one step ahead.' build/autopilot-evidence/controls_active.xml
# Permission-only onboarding leaves Autopilot off by default. Enable via the real UI.
if ! pref_auto | grep -Fq 'name="agent_autopilot" value="true"'; then
  tap_auto controls_active Autopilot
  dump_auto controls_active
fi
pref_auto | grep -F 'name="agent_autopilot" value="true"'
tap_auto controls_active Autopilot
dump_auto controls_paused
pref_auto | grep -F 'name="agent_autopilot" value="false"'
grep -F 'Paused' build/autopilot-evidence/controls_paused.xml
adb shell cmd jobscheduler get-job-state "$pkg" "$job" > build/autopilot-evidence/paused-job.txt 2>&1 || true
grep -Ei 'unknown|no such|not found' build/autopilot-evidence/paused-job.txt
tap_auto controls_paused Autopilot
dump_auto controls_enabled
pref_auto | grep -F 'name="agent_autopilot" value="true"'
tap_auto controls_enabled 'Check frequency, Daily'
dump_auto frequency_choices
tap_auto frequency_choices 'Every 3 days'
dump_auto frequency_changed
pref_auto | grep -F 'name="agent_scan_days" value="3"'
tap_auto frequency_changed 'Check frequency, Every 3 days'
dump_auto frequency_restore_choices
tap_auto frequency_restore_choices Daily
dump_auto frequency_restored
pref_auto | grep -F 'name="agent_scan_days" value="1"'
tap_auto frequency_restored 'Duplicate photos'
dump_auto discovery_disabled
pref_auto | grep -F 'name="discover_duplicates" value="false"'
tap_auto discovery_disabled 'Duplicate photos'
dump_auto discovery_enabled
pref_auto | grep -F 'name="discover_duplicates" value="true"'
tap_auto discovery_enabled 'Close sheet'
sleep 1
adb shell cmd jobscheduler get-job-state "$pkg" "$job" | tee build/autopilot-evidence/scheduled.txt
adb shell cmd jobscheduler run -f "$pkg" "$job"
# Real MediaStore scan; no fabricated results and no file deletion.
for i in $(seq 1 60); do
  adb shell run-as "$pkg" cat shared_prefs/clenova_autopilot.xml > build/autopilot-evidence/summary.xml 2>/dev/null || true
  if grep -Fq 'name="checked"' build/autopilot-evidence/summary.xml; then break; fi
  sleep 2
done
grep -F 'name="checked"' build/autopilot-evidence/summary.xml
grep -F 'name="eligible" value="7"' build/autopilot-evidence/summary.xml
grep -F 'name="count"' build/autopilot-evidence/summary.xml
python3 - build/autopilot-evidence/summary.xml <<'PY'
import sys, xml.etree.ElementTree as E
m={n.get('name'):n.get('value') for n in E.parse(sys.argv[1]).getroot()}
assert int(m['evidence_version'])==1
assert int(m['scheduled_categories'])==7
counts=[int(m[k]) for k in ('duplicates','similar','videos')]
sizes=[int(m[k]) for k in ('duplicate_bytes','similar_bytes','video_bytes')]
assert all(n>=0 and b>=0 and (n==0)==(b==0) for n,b in zip(counts,sizes))
assert sum(counts)==int(m['count'])
PY
# Verify the persisted journal created by the actual job, not a seeded UI fixture.
for i in $(seq 1 15); do
  adb shell run-as "$pkg" cat shared_prefs/clenova_activity_history.xml > build/autopilot-evidence/journal.xml 2>/dev/null || true
  if grep -Fq 'Autopilot check' build/autopilot-evidence/journal.xml; then break; fi
  sleep 1
done
python3 - build/autopilot-evidence/journal.xml <<'PY'
import json,sys,xml.etree.ElementTree as E
raw=E.parse(sys.argv[1]).find("./string[@name='events']")
assert raw is not None,'Missing real history journal'
events=json.loads(raw.text)
assert any(e['category']=='autopilot' and not e['preview'] and e['count']>=0 and e['timestamp']>0 for e in events),'Real Autopilot history absent'
PY
# Revoke only the test grants. Relaunch to reconcile and invalidate the old summary.
adb shell pm revoke "$pkg" android.permission.READ_MEDIA_IMAGES
adb shell pm revoke "$pkg" android.permission.READ_MEDIA_VIDEO
adb shell am start -W -n "$pkg/.MainActivity"
adb shell run-as "$pkg" cat shared_prefs/clenova_autopilot.xml > build/autopilot-evidence/revoked.xml
if grep -Fq 'name="checked"' build/autopilot-evidence/revoked.xml; then
  echo "Stale aggregate survived permission revocation" >&2
  exit 1
fi
adb shell cmd jobscheduler get-job-state "$pkg" "$job" > build/autopilot-evidence/revoked-job.txt 2>&1 || true
grep -Ei 'unknown|no such|not found' build/autopilot-evidence/revoked-job.txt
echo "Autopilot OS job, real local aggregate and permission revocation verified"
