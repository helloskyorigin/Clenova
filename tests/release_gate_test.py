import importlib.util
import pathlib
import unittest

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
