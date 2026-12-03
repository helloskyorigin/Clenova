import importlib.util
import pathlib
import unittest
import tempfile

spec = importlib.util.spec_from_file_location("release_gate", pathlib.Path(__file__).resolve().parents[1] / "scripts/release-gate.py")
gate = importlib.util.module_from_spec(spec)
spec.loader.exec_module(gate)

class ReleaseGateTest(unittest.TestCase):
    def setUp(self):
        self.passing = "\n".join(name + ": PASS" for name in sorted(gate.EXPECTED))
        self.manifest = (pathlib.Path(__file__).resolve().parents[1] / "app/src/main/AndroidManifest.xml").read_text()
    def test_pass(self):
        gate.validate_results(self.passing)
        gate.validate_manifest(self.manifest)
    def test_extraction_rules(self):
        rules = (pathlib.Path(__file__).resolve().parents[1] / "app/src/main/res/xml/privacy_data_extraction_rules.xml").read_text()
        gate.validate_extraction_rules(rules)
        for changed in (
            rules.replace('<exclude domain="sharedpref" path="." />', '', 1),
            rules.replace('<exclude domain="root" path="." />', '<include domain="root" path="." />', 1),
            rules.replace('<exclude domain="file" path="." />', '<exclude domain="root" path="." />', 1),
            rules.replace('<device-transfer>', '<cloud-backup>').replace('</device-transfer>', '</cloud-backup>'),
            rules.replace('path="."', 'path="only-one-file"', 1),
        ):
            self.assertNotEqual(changed, rules)
            with self.assertRaises(ValueError):
                gate.validate_extraction_rules(changed)

    def test_backup_manifest_links(self):
        for changed in (
            self.manifest.replace('android:fullBackupContent="false"', 'android:fullBackupContent="true"'),
            self.manifest.replace('android:dataExtractionRules="@xml/privacy_data_extraction_rules"', ''),
        ):
            self.assertNotEqual(changed, self.manifest)
            with self.assertRaises(ValueError):
                gate.validate_manifest(changed)

    def test_missing_suite(self):
        with self.assertRaises(ValueError):
            gate.validate_results("\n".join(self.passing.splitlines()[1:]))
    def test_failed_suite(self):
        with self.assertRaises(ValueError):
            gate.validate_results(self.passing.replace(": PASS", ": FAIL", 1))
    def test_duplicate_and_unknown_suite(self):
        for extra in (self.passing.splitlines()[0], "unexpected: PASS"):
            with self.assertRaises(ValueError):
                gate.validate_results(self.passing + "\n" + extra)
    def test_runtime_logs(self):
        with tempfile.TemporaryDirectory() as tmp:
            directory = pathlib.Path(tmp)
            for name in gate.EXPECTED:
                (directory / (name + "-runtime.log")).write_text("")
            gate.validate_runtime_logs(directory)
            crash = directory / "agent-smoke-runtime.log"
            crash.write_text("FATAL EXCEPTION: main")
            with self.assertRaises(ValueError):
                gate.validate_runtime_logs(directory)
            crash.unlink()
            with self.assertRaises(ValueError):
                gate.validate_runtime_logs(directory)

    def test_permission_allowlist(self):
        for changed in (
            self.manifest.replace('android:maxSdkVersion="32"', 'android:maxSdkVersion="35"'),
            self.manifest.replace('<queries>', '<uses-permission android:name="android.permission.CAMERA"/><queries>'),
            self.manifest.replace('android:allowBackup="false"', 'android:allowBackup="false" android:networkSecurityConfig="@xml/network"'),
        ):
            with self.assertRaises(ValueError):
                gate.validate_manifest(changed)

    def test_unsafe_manifest(self):
        for changed in (self.manifest.replace('android:allowBackup="false"', 'android:allowBackup="true"'),
                        self.manifest.replace('android:usesCleartextTraffic="false"', 'android:usesCleartextTraffic="true"'),
                        self.manifest.replace('android:name=".ManageFilesActivity" android:exported="false"', 'android:name=".ManageFilesActivity" android:exported="true"'),
                        self.manifest.replace('android.permission.BIND_JOB_SERVICE', 'android.permission.INTERNET'),
                        self.manifest.replace("<queries>", '<uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE"/><queries>')):
            with self.assertRaises(ValueError):
                gate.validate_manifest(changed)

if __name__ == "__main__":
    unittest.main()
