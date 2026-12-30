# © Murr · https://github.com/vtstv
"""Portable wizard state. Only explicit non-secret fields are serialized."""
import ipaddress
import json
import os
from pathlib import Path
import sys
import tempfile

HERE = Path(sys.executable if getattr(sys, "frozen", False) else __file__).resolve().parent
DATA = HERE / "VoiceInputBridge.local"
TASKS = ("Install and configure", "Update only", "Update API key", "Check permissions", "Uninstall")


def private_ip(value):
    try:
        addr = ipaddress.IPv4Address(value)
    except ValueError:
        return False
    return addr.is_private and not (addr.is_loopback or addr.is_reserved or addr.is_link_local
                                    or addr.is_unspecified or addr.is_multicast)


def clean(data):
    if not isinstance(data, dict):
        return {}
    result = {}
    if isinstance(data.get("ip"), str) and private_ip(data["ip"]):
        result["ip"] = data["ip"]
    for field in ("adb", "app", "lean"):
        value = data.get(field)
        if (isinstance(value, str) and value and len(value) < 4096 and "\0" not in value
                and Path(value).is_file()):
            result[field] = value
    if data.get("provider") in ("GroqCloud", "Gemini"):
        result["provider"] = data["provider"]
    if data.get("task") in TASKS:
        result["task"] = data["task"]
    result["smart"] = data.get("smart", True) is not False
    return result


def read():
    try:
        return clean(json.loads((DATA / "settings.json").read_text(encoding="utf-8")))
    except (OSError, ValueError):
        return {}


def save(data):
    DATA.mkdir(mode=0o700, exist_ok=True)
    with tempfile.NamedTemporaryFile(mode="w", encoding="utf-8", dir=DATA, delete=False) as tmp:
        json.dump(clean(data), tmp, indent=2)
    try:
        os.replace(tmp.name, DATA / "settings.json")
    finally:
        Path(tmp.name).unlink(missing_ok=True)
