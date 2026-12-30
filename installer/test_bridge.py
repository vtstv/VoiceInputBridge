# © Murr · https://github.com/vtstv
"""Run with python -m unittest discover -s installer."""
import secrets
import unittest
from unittest.mock import patch

from bridge import ACCESS, AMAZON_KEYBOARDS, APP, IME, KB, SERVICE, SMART, VOICE, Device, SetupError


class FakeDevice(Device):
    def __init__(self):
        self.undo = []
        self.state = {
            "default_input_method": "previous/.Ime",
            ACCESS: "other/.Service",
            "accessibility_enabled": "1",
            VOICE: "null",
        }
        self.grants = []

    def shell(self, *args):
        if args[:2] == ("ime", "list"):
            return IME
        if args[:2] == ("ime", "enable"):
            return ""
        if args[:2] == ("ime", "set"):
            self.state["default_input_method"] = args[2].strip("'")
            return ""
        if args[:2] == ("dumpsys", "package"):
            return "\n".join(
                p + ": granted=" + str((args[2], p) in self.grants).lower()
                for p in ("android.permission." + n for n in
                          ["RECORD_AUDIO", "READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE"]))
        if args[:2] == ("pm", "grant"):
            self.grants.append(args[2:])
            return ""
        if args[0] == "settings":
            if args[1] == "get":
                return self.state[args[3]]
            self.state[args[3]] = "null" if args[1] == "delete" else args[4].strip("'")
            return ""
        raise AssertionError(args)


class SetupTests(unittest.TestCase):
    def test_select_and_restore(self):
        for initial in ("", "null", "other/.Service", "other/.Service:" + SMART):
            with self.subTest(initial=initial):
                tv = FakeDevice()
                tv.state[ACCESS] = initial
                saved = tv.state.copy()
                tv.configure(True)
                tv.configure(True)
                self.assertEqual(tv.state[VOICE], SERVICE)
                self.assertEqual(tv.state[ACCESS].split(":").count(SMART), 1)
                if "other" in initial:
                    self.assertTrue(tv.state[ACCESS].startswith("other/.Service:"))
                self.assertEqual(len(tv.grants), 4)
                self.assertEqual(sum(package == APP for package, _ in tv.grants), 1)
                tv.restore()
                self.assertEqual(saved, tv.state)

    def test_amazon_setup_preserves_keyboard_and_recognizer(self):
        tv = FakeDevice()
        tv.state["default_input_method"] = AMAZON_KEYBOARDS[0]
        tv.state[VOICE] = "original/.Recognizer"
        saved = tv.state.copy()
        tv.configure_amazon()
        self.assertEqual(tv.state["default_input_method"], saved["default_input_method"])
        self.assertEqual(tv.state[VOICE], saved[VOICE])
        self.assertEqual(tv.grants, [(APP, "android.permission.RECORD_AUDIO")])
        self.assertEqual(tv.state[ACCESS], "other/.Service:" + SMART)
        tv.restore()
        self.assertEqual(tv.state, saved)
        with self.assertRaises(SetupError):
            FakeDevice().configure_amazon()

    def test_concurrent_change(self):
        tv = FakeDevice()
        tv.configure(False)
        self.assertEqual(tv.state[ACCESS], "other/.Service")
        tv.state[VOICE] = "third/.Recognition"
        with self.assertRaises(SetupError):
            tv.restore()
        self.assertEqual(tv.state[VOICE], "third/.Recognition")

    def test_reject_unexpected_settings(self):
        tv = FakeDevice()
        tv.state[ACCESS] = "error reading settings"
        with self.assertRaises(SetupError):
            tv.setting(ACCESS)

    @patch("bridge.time.sleep")
    @patch("bridge.socket.create_connection")
    def test_mismatch_sends_nothing(self, connect, sleep):
        tv = FakeDevice()
        token = secrets.token_urlsafe(24)
        with patch.object(tv, "run", return_value="4567") as run, \
             patch.object(tv, "shell") as shell, \
             patch("bridge.receive_public_key", return_value=(b"", "code")):
            with self.assertRaises(SetupError):
                tv.pair("Gemini", token, lambda _: False, lambda _: None)
            connect.return_value.__enter__.return_value.sendall.assert_not_called()
            self.assertNotIn(token, repr([run.call_args_list, shell.call_args_list]))
            run.assert_called_with("forward", "--remove", "tcp:4567")


if __name__ == "__main__":
    unittest.main()
