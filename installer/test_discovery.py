# © Murr · https://github.com/vtstv
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import discovery
import local_state
import translations


class DiscoveryTests(unittest.TestCase):
    def test_only_candidates(self):
        message = b"HTTP/1.1 200 OK\r\nST: urn:dial-multiscreen-org:service:dial:1\r\n"
        self.assertEqual(discovery.classify(message, 1900), "DIAL")
        self.assertEqual(discovery.classify(message + b"SERVER: Fire TV", 1900), "Fire TV")
        self.assertIsNone(discovery.classify(b"HTTP/1.1 200 OK\r\n", 1900))
        self.assertIsNone(discovery.classify(b"FireTV", 5353))
        self.assertEqual(discovery.classify(b"\0\0\x84" + bytes(10) + b"FireTv", 5353), "Fire TV")
        for value in ("localhost", "0.0.0.0", "127.0.0.1", "224.0.0.251", "8.8.8.8"):
            self.assertFalse(local_state.private_ip(value))

    def test_portable_preferences(self):
        with tempfile.TemporaryDirectory() as tmp, patch.object(local_state, "DATA", Path(tmp)):
            ip = ".".join(map(str, (10, 0, 0, 9)))
            saved = dict(ip=ip, task="Update API key", smart=True, provider="Gemini")
            local_state.save(dict(saved, key="dummy", api_key="dummy"))
            self.assertEqual(local_state.read(), saved)
            self.assertNotIn("dummy", (Path(tmp) / "settings.json").read_text())
            self.assertEqual(translations.preference_path().parent, Path(tmp))
            (Path(tmp) / "settings.json").write_text("{")
            self.assertEqual(local_state.read(), {})
