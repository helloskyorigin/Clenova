#!/usr/bin/env python3
"""Fail closed on missing/duplicate/failed suite results and unsafe manifest defaults."""
import argparse
import pathlib
import xml.etree.ElementTree as ET

EXPECTED = frozenset("""
home-smoke tools-route-qa manual-clean-fixture-qa similar-photo-fixture-qa
large-video-fixture-qa screenshot-fixture-qa unused-app-access-qa
optimize-swipe-fixture-qa file-operations-fixture-qa compression-qa agent-device-qa autopilot-smoke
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

def validate_runtime_logs(directory):
    for name in sorted(EXPECTED):
        path = directory / (name + "-runtime.log")
        if not path.is_file():
            raise ValueError("Missing runtime log: " + name)
        if "FATAL EXCEPTION" in path.read_text(errors="replace"):
            raise ValueError("Fatal runtime exception: " + name)

PRIVACY_DOMAINS = frozenset("root file database sharedpref external device_root device_file device_database device_sharedpref".split())

def validate_extraction_rules(raw):
    root = ET.fromstring(raw)
    if root.tag != "data-extraction-rules" or sorted(child.tag for child in root) != ["cloud-backup", "device-transfer"]:
        raise ValueError("Both backup and migration rules are required")
    for section in root:
        exclusions = set()
        for rule in section:
            if rule.tag != "exclude" or rule.attrib != {"domain": rule.get("domain"), "path": "."}:
                raise ValueError("Unexpected extraction rule in " + section.tag)
            domain = rule.get("domain")
            if domain not in PRIVACY_DOMAINS or domain in exclusions:
                raise ValueError("Unknown or duplicate privacy domain: " + str(domain))
            exclusions.add(domain)
        if exclusions != PRIVACY_DOMAINS:
            raise ValueError("Incomplete extraction exclusions in " + section.tag)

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
    if app.get(ANDROID + "fullBackupContent") != "false" or app.get(ANDROID + "dataExtractionRules") != "@xml/privacy_data_extraction_rules":
        raise ValueError("Missing backup or device migration privacy policy")
    allowed = {"android.permission." + name for name in """
        INTERNET RECEIVE_BOOT_COMPLETED ACCESS_NETWORK_STATE READ_CONTACTS WRITE_CONTACTS
        POST_NOTIFICATIONS READ_EXTERNAL_STORAGE READ_MEDIA_IMAGES READ_MEDIA_VIDEO
        READ_MEDIA_VISUAL_USER_SELECTED PACKAGE_USAGE_STATS REQUEST_DELETE_PACKAGES
        """.split()}
    for node in root:
        if node.tag.startswith("uses-permission"):
            name = node.get(ANDROID + "name")
            if name not in allowed:
                raise ValueError("Unexpected permission: " + str(name))
            if name == "android.permission.READ_EXTERNAL_STORAGE" and node.get(ANDROID + "maxSdkVersion") != "32":
                raise ValueError("Legacy storage permission must be limited to API 32")
    if app.get(ANDROID + "networkSecurityConfig") is not None:
        raise ValueError("Network security override requires explicit review")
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
    parser.add_argument("--runtime-logs", type=pathlib.Path)
    args = parser.parse_args()
    if bool(args.results) != bool(args.runtime_logs):
        parser.error("--results and --runtime-logs must be supplied together")
    validate_manifest(args.manifest.read_text())
    validate_extraction_rules((args.manifest.parent / "res/xml/privacy_data_extraction_rules.xml").read_text())
    if args.results:
        validate_results(args.results.read_text())
        validate_runtime_logs(args.runtime_logs)
    print("Release gate checks passed")
