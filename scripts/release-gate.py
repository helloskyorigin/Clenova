#!/usr/bin/env python3
"""Fail closed on missing/duplicate/failed suite results and unsafe manifest defaults."""
import argparse
import pathlib
import xml.etree.ElementTree as ET

EXPECTED = frozenset("""
home-smoke tools-route-qa manual-clean-fixture-qa similar-photo-fixture-qa
large-video-fixture-qa screenshot-fixture-qa unused-app-access-qa
optimize-swipe-fixture-qa compression-qa agent-device-qa autopilot-smoke
agent-smoke clean-smoke home-plan-smoke permissions-live-data-qa
""".split())
ANDROID = "{http://schemas.android.com/apk/res/android}"

def validate_results(raw):
    seen = {}
    for line in raw.splitlines():
        if not line.strip():
            continue
        name, sep, result = line.strip().partition(": ")
        if not sep or name not in EXPECTED or name in seen or result not in ("PASS", "FAIL"):
            raise ValueError("Unexpected or repeated suite result: " + line)
        seen[name] = result
    if set(seen) != EXPECTED:
        raise ValueError("Missing suites: " + ", ".join(sorted(EXPECTED - set(seen))))
    failed = sorted(name for name, result in seen.items() if result != "PASS")
    if failed:
        raise ValueError("Failed suites: " + ", ".join(failed))

def validate_manifest(raw):
    root = ET.fromstring(raw)
    app = root.find("application")
    if app is None:
        raise ValueError("Missing application")
    for attr in ("allowBackup", "usesCleartextTraffic", "debuggable", "testOnly"):
        value = app.get(ANDROID + attr)
        if attr in ("allowBackup", "usesCleartextTraffic") and value != "false":
            raise ValueError("Unsafe application default: " + attr)
        if attr in ("debuggable", "testOnly") and value not in (None, "false"):
            raise ValueError("Unsafe release flag: " + attr)
    denied = {"android.permission.MANAGE_EXTERNAL_STORAGE", "android.permission.QUERY_ALL_PACKAGES",
              "android.permission.REQUEST_INSTALL_PACKAGES", "android.permission.RECORD_AUDIO"}
    for node in root:
        if node.tag.startswith("uses-permission") and node.get(ANDROID + "name") in denied:
            raise ValueError("Unexpected broad permission: " + node.get(ANDROID + "name"))
    launchers = 0
    for node in app:
        if node.tag not in ("activity", "activity-alias", "service", "receiver", "provider"):
            continue
        name = node.get(ANDROID + "name", "")
        exported = node.get(ANDROID + "exported")
        if exported == "false":
            continue
        if node.tag == "activity" and name in (".MainActivity", "com.clenova.app.MainActivity") and exported == "true":
            launchers += 1
            continue
        if node.tag == "service" and name in (".AutopilotJobService", "com.clenova.app.AutopilotJobService") and exported == "true" and node.get(ANDROID + "permission") == "android.permission.BIND_JOB_SERVICE":
            continue
        raise ValueError("Unexpected or implicit component export: " + name)
    if launchers != 1:
        raise ValueError("Expected one exported launcher")

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--manifest", required=True, type=pathlib.Path)
    parser.add_argument("--results", type=pathlib.Path)
    args = parser.parse_args()
    validate_manifest(args.manifest.read_text())
    if args.results:
        validate_results(args.results.read_text())
    print("Release gate checks passed")
