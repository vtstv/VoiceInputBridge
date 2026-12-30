# © Murr · https://github.com/vtstv
import ast
from pathlib import Path
import re
import tempfile
import unittest
from unittest.mock import patch
import xml.etree.ElementTree as ET

import translations as ui


class TranslationTests(unittest.TestCase):
    def tearDown(self):
        ui.choose("en")

    def test_preference(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "language"
            with patch.object(ui, "preference_path", return_value=path):
                self.assertEqual(ui.load_language(), "en")
                for code in ui.LANGUAGES.values():
                    ui.choose(code, persist=True)
                    self.assertEqual(ui.load_language(), code)
                    self.assertEqual(path.read_text(), code)
                path.write_text("invalid")
                self.assertEqual(ui.load_language(), "en")

    def test_installer_catalog(self):
        for name in ("bridge.py", "recovery.py", "setup.pyw"):
            tree = ast.parse(Path(__file__).with_name(name).read_text(encoding="utf-8"))
            for node in ast.walk(tree):
                if (isinstance(node, ast.Call) and getattr(node.func, "id", "") == "tr"
                        and isinstance(node.args[0], ast.Constant)):
                    self.assertIn(node.args[0].value.strip(), ui.MESSAGES)
        for key, pair in ui.MESSAGES.items():
            for code, text in zip(("ru", "de"), pair):
                self.assertTrue(text)
                self.assertEqual(sorted(re.findall(r"{\w+}", key)), sorted(re.findall(r"{\w+}", text)))
                ui.choose(code)
                self.assertEqual(ui.tr(" " + key + "\n"), " " + text + "\n")

    def test_android_catalog(self):
        main = Path(__file__).resolve().parents[1] / "src" / "main"
        def strings(suffix):
            root = ET.parse(main / "res" / ("values" + suffix) / "strings.xml")
            return {item.attrib["name"]: sorted(re.findall(r"%\d+\$s", item.text))
                    for item in root.findall("string")}
        default = strings("")
        self.assertEqual(default, strings("-ru"))
        self.assertEqual(default, strings("-de"))
        refs = set()
        for file in (main / "java").rglob("*.java"):
            refs.update(re.findall(r"(?<!android\.)R\.string\.(\w+)", file.read_text(encoding="utf-8")))
        self.assertEqual(set(default), refs)
