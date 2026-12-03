#!/usr/bin/env bash
# Native permission-only startup. No app-only setup bypass and no automatic consent.
onboarding_start() {
  local previous
  previous="$(adb shell settings get global animator_duration_scale | tr -d '\r')"
  (
    restore_motion() {
      if [[ "$previous" == "null" || -z "$previous" ]]; then
        adb shell settings delete global animator_duration_scale >/dev/null
      else
        adb shell settings put global animator_duration_scale "$previous" >/dev/null
      fi
    }
    trap restore_motion EXIT
    adb shell settings put global animator_duration_scale 0
    adb shell am start -W -n com.clenova.app/.MainActivity
    onboarding_access "$1" "${2:-overview}"
  )
}
onboarding_access() {
  local name="$1" destination="${2:-overview}" iteration action
  mkdir -p build/onboarding-evidence
  local xml="build/onboarding-evidence/$name-access.xml"
  for iteration in $(seq 1 25); do
    qa_dump /sdcard/onboarding-access.xml "$xml" || continue
    adb exec-out screencap -p > "build/onboarding-evidence/$name-access-$iteration.png"
    action="$(python3 - "$xml" <<'PY'
import sys,re,xml.etree.ElementTree as ET
nodes=list(ET.parse(sys.argv[1]).iter('node'))
texts=[n.get('text','') for n in nodes]
if any(n.get('content-desc')=='Agent, selected' and n.get('selected')=='true' for n in nodes):
    print('DONE'); raise SystemExit
for text in ('Meet your personal','One Agent.','On autopilot.','Activate Agent','Ready to activate','ACCESS REVIEW COMPLETE'):
    assert not any(text in t for t in texts),'Obsolete onboarding stage: '+text
if 'Device permissions' in texts:
    assert any(t=='Photos & videos' for t in texts),'Media access option missing'
    assert any(t in ('Not now','Continue to CLENOVA') for t in texts),'Skip or continue option missing'
    assert not any(t in ('File access','App usage','Notifications') for t in texts),'Deferred permission shown at startup'
for n in nodes:
    if n.get('enabled')!='true' or n.get('clickable')!='true': continue
    if n.get('text') in ('Not now','Continue to CLENOVA') or (n.get('package','').endswith('permissioncontroller') and n.get('text','').lower() in ("don't allow","deny")):
        a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds','')))
        if c>a and d>b: print((a+c)//2,(b+d)//2); raise SystemExit
if any(n.get('package')=='com.android.settings' for n in nodes): print('BACK'); raise SystemExit
print('WAIT')
PY
)"
    case "$action" in DONE) if [[ "$destination" == overview ]]; then qa_phone_overview "$name"; else return 0; fi; return $?;; BACK) adb shell input keyevent 4;; WAIT) :;; *) adb shell input tap $action;; esac
    sleep 1
  done
  echo "Permission-only setup did not reach Agent" >&2; return 1
}
# Legacy overview is intentionally reached through the visible Agent menu, not a third tab.
qa_phone_overview(){
  local name="$1" xml="build/onboarding-evidence/$1-overview.xml" action attempt
  mkdir -p build/onboarding-evidence
  for attempt in $(seq 1 20); do
    qa_dump /sdcard/onboarding-overview.xml "$xml" || continue
    action=$(python3 - "$xml" <<'PY'
import sys,re,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).iter('node'))
if any(n.get('text')=='Reclaim your space.' for n in nodes):
    print('DONE'); raise SystemExit
for label in ('Phone overview','Agent menu'):
    for n in nodes:
        if n.get('content-desc')!=label or n.get('clickable')!='true' or n.get('enabled')!='true': continue
        a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds','')))
        if c-a>10 and d-b>10:
            print((a+c)//2,(b+d)//2); raise SystemExit
if any(n.get('text')=='Control center' for n in nodes):
    for n in nodes:
        if n.get('class')=='android.widget.ScrollView':
            a,b,c,d=map(int,re.findall(r'\d+',n.get('bounds','')))
            print('SCROLL',(a+c)//2,b+(d-b)*3//4,b+(d-b)//4); raise SystemExit
print('WAIT')
PY
)
    case "$action" in
      DONE) return 0;;
      WAIT) :;;
      SCROLL*) read -r _ x y1 y2 <<<"$action"; adb shell input swipe "$x" "$y1" "$x" "$y2" 350;;
      *) adb shell input tap $action;;
    esac
    sleep 1
  done
  echo "Phone overview unavailable: $name" >&2; return 1
}

# Retained for older standalone scripts; do not replay removed introductions.
onboarding_continue() { onboarding_access "$1"; }

# Never consume a previous hierarchy after a failed uiautomator dump.
qa_dump(){
  local remote="$1" localfile="$2" attempt
  for attempt in $(seq 1 5); do
    rm -f "$localfile"
    adb shell rm -f "$remote" >/dev/null 2>&1 || continue
    if adb shell uiautomator dump "$remote" >/dev/null 2>&1 && adb pull "$remote" "$localfile" >/dev/null 2>&1 && python3 - "$localfile" <<'PY'
import sys,xml.etree.ElementTree as E
root=E.parse(sys.argv[1]).getroot()
assert root.tag=='hierarchy' and len(list(root.iter('node')))>0
PY
    then return 0; fi
    sleep 1
  done
  echo "Could not capture fresh hierarchy: $localfile" >&2; return 1
}

# Trash permission activities are not necessarily Back-cancelable. Target only
# Android's verified negative button, never a similarly labeled app action.
qa_deny_native_trash(){
  local xy
  xy=$(python3 - "$1" <<'PY'
import re, sys, xml.etree.ElementTree as E
native=('com.android.providers.media','com.android.providers.media.module',
        'com.google.android.providers.media','com.google.android.providers.media.module',
        'com.android.permissioncontroller','com.google.android.permissioncontroller')
nodes=list(E.parse(sys.argv[1]).iter('node'))
if not any(n.get('package') in native and any(s in n.get('text','').casefold()
           for s in ('trash','bin')) for n in nodes):
    raise SystemExit('Native Trash dialog not found; no input sent')
for n in nodes:
    if n.get('package') not in native or n.get('clickable')!='true' or n.get('enabled')!='true':
        continue
    if n.get('resource-id')!='android:id/button2' or n.get('text','').strip().casefold() not in ('deny','cancel',"don't allow"):
        continue
    x1,y1,x2,y2=map(int,re.findall(r'\d+',n.get('bounds','')))
    if x2>x1 and y2>y1:
        print((x1+x2)//2,(y1+y2)//2)
        break
else:
    raise SystemExit('Native negative Trash button not found; no input sent')
PY
) || return 1
  adb shell input tap $xy
}
