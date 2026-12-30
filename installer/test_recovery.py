# © Murr · https://github.com/vtstv
"""No device required. Exercise recovery across separate wizard sessions."""
from pathlib import Path
import tempfile
from pathlib import Path
import unittest
from unittest.mock import patch

from bridge import ACCESS, AMAZON_KEYBOARDS, APP, IME, KB, SERVICE, SMART, VOICE, SetupError
from recovery import DEFAULT, ENABLED, Record, check_permissions, record_path, uninstall
from test_bridge import FakeDevice


class TV(FakeDevice):
    def __init__(self):
        super().__init__()
        self.packages = {}
        self.enabled = [self.state[DEFAULT]]
        self.state["android_id"] = "0" * 16
        self.fail_remove = False

    def installed(self, package):
        return package in self.packages

    def shell(self, *args):
        if args == ("am", "get-current-user"):
            return "0"
        if args == ("ime", "list", "-s"):
            return "\n".join(self.enabled)
        if args[:2] == ("ime", "enable"):
            if IME not in self.enabled:
                self.enabled.append(IME)
            return ""
        if args[:2] == ("ime", "disable"):
            self.enabled.remove(IME)
            return ""
        if args[:2] == ("pm", "revoke"):
            self.grants.remove(args[2:])
            return ""
        if args[:4] == ("pm", "uninstall", "--user", "0"):
            if self.fail_remove:
                raise SetupError("Simulated interruption")
            del self.packages[args[4]]
            self.grants = [item for item in self.grants if item[0] != args[4]]
            if args[4] == KB and IME in self.enabled:
                self.enabled.remove(IME)
            return "Success"
        if args[:2] == ("dumpsys", "package"):
            return "firstInstallTime=" + self.packages[args[2]] + "\n" + super().shell(*args)
        return super().shell(*args)

    def setup(self):
        self.record = Record.begin(self)
        self.packages.setdefault(APP, "first")
        self.record.installed(self, APP)
        if KB not in self.packages:
            self.packages[KB] = "first"
            self.record.installed(self, KB)
        self.configure(True)
        self.record = None
        self.undo = []


class RemovalTests(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        env = patch("local_state.DATA", Path(tmp.name))
        env.start()
        self.addCleanup(env.stop)
        self.tv = TV()

    def test_check_only_and_repair(self):
        tv = self.tv
        tv.packages.update({APP: "first", KB: "first"})
        initial = tv.state.copy()
        existing = (KB, "android.permission.READ_EXTERNAL_STORAGE")
        tv.grants.append(existing)
        summary = check_permissions(tv, "TV", lambda _: False)
        self.assertIn("Missing", summary)
        self.assertFalse(record_path(tv).exists())
        self.assertEqual(tv.grants, [existing])
        self.assertEqual(check_permissions(tv, "TV", lambda _: True).count("Granted"), 4)
        self.assertEqual(len(tv.grants), 4)
        self.assertEqual(tv.state, initial)
        check_permissions(tv, "TV", lambda _: self.fail("Nothing to grant"))
        self.assertEqual(len(tv.grants), 4)
        self.remove(True)
        self.assertEqual(tv.grants, [existing])

    def test_amazon_check_without_leankey(self):
        tv = self.tv
        tv.packages[APP] = "first"
        tv.state[DEFAULT] = AMAZON_KEYBOARDS[0]
        initial = tv.state.copy()
        self.assertIn("Missing", check_permissions(tv, "TV", lambda _: False))
        self.assertFalse(tv.grants)
        self.assertEqual(check_permissions(tv, "TV", lambda _: True).count("Granted"), 1)
        self.assertEqual(tv.grants, [(APP, "android.permission.RECORD_AUDIO")])
        self.assertEqual(tv.state, initial)

    def test_check_refuses_changed_installation(self):
        tv = self.tv
        tv.packages.update({APP: "first", KB: "first"})

        def replace_keyboard(_):
            tv.packages[KB] = "second"
            return True

        with self.assertRaises(SetupError):
            check_permissions(tv, "TV", replace_keyboard)
        self.assertFalse(tv.grants)

    def test_no_grants_when_app_missing(self):
        with self.assertRaises(SetupError):
            check_permissions(self.tv, "TV", lambda _: True)
        self.assertFalse(self.tv.grants)

    def test_check_does_not_use_other_profile(self):
        info = ("    android.permission.RECORD_AUDIO\n  User 0: installed=true\n"
                "    runtime permissions:\n  User 10: installed=true\n"
                "    android.permission.RECORD_AUDIO: granted=true")
        with patch.object(self.tv, "shell", return_value=info):
            status = self.tv.permission_status()
        self.assertEqual(len(status), 2)
        self.assertFalse(any(status.values()))

    def test_check_verifies_failed_grant(self):
        tv = self.tv
        tv.packages.update({APP: "first", KB: "first"})
        shell = tv.shell
        with patch.object(tv, "shell", side_effect=lambda *a: "" if a[:2] == ("pm", "grant") else shell(*a)):
            with self.assertRaises(SetupError):
                check_permissions(tv, "TV", lambda _: True)
        self.assertFalse(tv.grants)

    def remove(self, *answers):
        choices = iter(answers)
        return uninstall(self.tv, "TV", lambda _: next(choices))

    def test_roundtrip(self):
        t = self.tv
        t.state.update({VOICE: "", ENABLED: "0", ACCESS: "null"})
        saved = t.state.copy()
        t.setup()
        t.setup()
        self.assertNotIn(saved["android_id"], record_path(t).read_text())
        self.remove(True, True)
        self.assertEqual(t.state, saved)
        self.assertFalse(t.packages)
        self.assertFalse(t.grants)
        self.assertFalse(record_path(t).exists())

    def test_keep_existing_keyboard_and_other_services(self):
        t = self.tv
        t.packages[KB] = "preexisting"
        t.grants.append((KB, "android.permission.RECORD_AUDIO"))
        t.state[VOICE] = "prior/.Dictation"
        t.setup()
        t.state[ACCESS] += ":later/.Service"
        self.remove(True)
        self.assertEqual(t.state[ACCESS], "other/.Service:later/.Service")
        self.assertEqual(t.state[VOICE], "prior/.Dictation")
        self.assertEqual(t.grants, [(KB, "android.permission.RECORD_AUDIO")])
        self.assertIn(KB, t.packages)
        self.assertNotIn(IME, t.enabled)

    def test_cancel(self):
        t = self.tv
        t.setup()
        saved = t.state.copy()
        self.remove(False)
        self.assertEqual(t.state, saved)
        self.assertTrue(record_path(t).exists())
        self.assertIn(APP, t.packages)

    def test_keep_new_keyboard_and_later_recognizer(self):
        t = self.tv
        t.setup()
        t.state[VOICE] = "later/.Service"
        self.remove(True, False)
        self.assertIn(KB, t.packages)
        self.assertEqual(t.state[VOICE], "later/.Service")
        self.assertFalse(t.grants)

    def test_no_record_preserves_keyboard(self):
        t = self.tv
        t.setup()
        record_path(t).unlink()
        self.remove(True)
        self.assertIn(KB, t.packages)
        self.assertEqual(t.state[DEFAULT], IME)
        self.assertEqual(t.state[VOICE], "null")
        self.assertEqual(t.state[ACCESS], "other/.Service")
        self.assertEqual(len(t.grants), 3)

    def test_changed_installation_is_not_owned(self):
        t = self.tv
        t.setup()
        t.packages[KB] = "replacement"
        self.remove(True)
        self.assertIn(KB, t.packages)
        self.assertEqual(t.state[DEFAULT], IME)

    def test_missing_previous_keyboard_stops_removal(self):
        t = self.tv
        t.setup()
        t.enabled = [IME]
        with self.assertRaises(SetupError):
            self.remove(True, True)
        self.assertIn(KB, t.packages)
        self.assertIn(APP, t.packages)

    def test_failure_and_retry(self):
        t = self.tv
        t.setup()
        t.fail_remove = True
        with self.assertRaises(SetupError):
            self.remove(True, False)
        self.assertTrue(record_path(t).exists())
        t.fail_remove = False
        self.remove(True, False)
        self.assertFalse(record_path(t).exists())
        self.assertNotIn(APP, t.packages)


if __name__ == "__main__":
    unittest.main()
