# © Murr · https://github.com/vtstv
"""Local installation records and conservative, retryable removal."""
import hashlib
import json
import os
from pathlib import Path
from translations import tr
import local_state
import re
import tempfile

from bridge import ACCESS, AMAZON_KEYBOARDS, APP, IME, KB, SERVICE, SMART, VOICE, SetupError

DEFAULT = "default_input_method"
ENABLED = "accessibility_enabled"
PERMISSIONS = ("RECORD_AUDIO", "READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE")
SMART_NAMES = (SMART, APP + "/" + APP + ".SmartReturn")
VOICE_NAMES = (SERVICE, APP + "/" + APP + ".Dictation")


def record_path(tv):
    user = tv.shell("am", "get-current-user")
    if user != "0":
        raise SetupError(tr("Switch to the primary Fire TV user before managing installation."))
    identity = tv.setting("android_id")
    if not re.fullmatch(r"[a-fA-F0-9]{8,32}", identity):
        raise SetupError(tr("Cannot identify this TV safely. Check ADB authorization."))
    digest = hashlib.sha256((APP + ":" + identity).encode()).hexdigest()
    return local_state.DATA / "recovery" / (digest + ".json")


def installation(tv, package):
    if not tv.installed(package):
        return None
    info = tv.shell("dumpsys", "package", package)
    match = re.search(r"firstInstallTime=([^\r\n]+)", info)
    if not match:
        raise SetupError(tr("Cannot verify the app installation on this TV."))
    return hashlib.sha256(match[1].strip().encode()).hexdigest()


def read_record(path):
    if not path.exists():
        return {}
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
        if data.get("schema") != 1 or not isinstance(data["changes"], dict):
            raise ValueError()
        for name, value in data["changes"].items():
            if name not in (DEFAULT, ENABLED, ACCESS, VOICE) or not re.fullmatch(
                    r"[a-zA-Z0-9._/:$-]*", value):
                raise ValueError()
        if not isinstance(data["grants"], list) or not all(
                perm in PERMISSIONS for perm in data["grants"]):
            raise ValueError()
        return data
    except (OSError, ValueError, TypeError, KeyError, AttributeError):
        raise SetupError(tr("Recovery file unreadable. Check the local backup before continuing.")) from None


class Record:
    def __init__(self, path, data):
        self.path = path
        self.data = data

    def save(self):
        self.path.parent.mkdir(parents=True, mode=0o700, exist_ok=True)
        with tempfile.NamedTemporaryFile(mode="w", encoding="utf-8", delete=False,
                                         dir=self.path.parent) as tmp:
            json.dump(self.data, tmp)
        os.replace(tmp.name, self.path)

    @classmethod
    def begin(cls, tv):
        path = record_path(tv)
        data = read_record(path)
        app_id = installation(tv, APP)
        keyboard_id = installation(tv, KB)
        if data and data.get("app") != app_id:
            raise SetupError(tr("Installation changed. Review the recovery file before a new setup."))
        if data and data.get("keyboard") != keyboard_id:
            raise SetupError(tr("LeanKey changed. Review the recovery file before a new setup."))
        if not data:
            data = dict(schema=1, app=app_id, keyboard=keyboard_id, installed_keyboard=False,
                        changes={}, grants=[], enabled_keyboard=False,
                        original_ime=tv.setting(DEFAULT),
                        ime_enabled=IME in tv.shell("ime", "list", "-s").splitlines())
        record = cls(path, data)
        record.save()
        return record

    def installed(self, tv, package):
        stamp = installation(tv, package)
        if not stamp:
            raise SetupError(tr("Could not verify installation."))
        if package == APP:
            self.data["app"] = stamp
        elif package == KB:
            self.data.update(keyboard=stamp, installed_keyboard=True)
            if tv.setting(DEFAULT) == IME and self.data["original_ime"] != IME:
                self.change(DEFAULT, self.data["original_ime"])
        self.save()

    def change(self, name, previous):
        if name == ACCESS and previous not in ("", "null"):
            previous = "occupied"
        self.data["changes"].setdefault(name, previous)
        self.save()

    def grant(self, permission):
        name = permission.removeprefix("android.permission.")
        if name in PERMISSIONS and name not in self.data["grants"]:
            self.data["grants"].append(name)
            self.save()

    def enabled(self):
        if not self.data["ime_enabled"]:
            self.data["enabled_keyboard"] = True
            self.save()


def check_permissions(tv, model, confirm):
    if tv.shell("am", "get-current-user") != "0":
        raise SetupError(tr("Switch to the primary Fire TV user before managing installation."))
    amazon = tv.setting(DEFAULT) in AMAZON_KEYBOARDS
    if not tv.installed(APP):
        raise SetupError(tr("Install VoiceInputBridge first."))
    if not amazon and not tv.installed(KB):
        raise SetupError(tr("Install both VoiceInputBridge and LeanKey first."))
    packages = (APP,) if amazon else (APP, KB)
    status = tv.permission_status(include_lean=not amazon)
    names = dict(RECORD_AUDIO=tr("Microphone"), READ_EXTERNAL_STORAGE=tr("Read shared storage"),
                 WRITE_EXTERNAL_STORAGE=tr("Write shared storage"))

    def report(values):
        lines = [model]
        for (package, perm), granted in values.items():
            app = "LeanKey" if package == KB else "VoiceInputBridge"
            state = tr("Granted") if granted else tr("Missing")
            lines.append(f"{app} · {names[perm.split('.')[-1]]} — {state}")
        return "\n".join(lines)

    summary = report(status)
    if all(status.values()):
        return summary
    identity = record_path(tv)
    stamps = [installation(tv, p) for p in packages]
    if not confirm(summary + "\n\n" + tr("Grant only the missing permissions on this TV?")):
        return summary + "\n" + tr("Cancelled. No changes were made.")
    if (identity != record_path(tv) or not all(stamps)
            or stamps != [installation(tv, p) for p in packages]
            or amazon != (tv.setting(DEFAULT) in AMAZON_KEYBOARDS)
            or status != tv.permission_status(include_lean=not amazon)):
        raise SetupError(tr("Device or permissions changed. Run the check again."))
    tv.record = Record.begin(tv)
    tv.grant_missing(status)
    final = tv.permission_status(include_lean=not amazon)
    if final.keys() != status.keys() or not all(final.values()):
        raise SetupError(tr("Device or permissions changed. Run the check again."))
    return report(final)


def remove_package(tv, package):
    if not tv.installed(package):
        return
    result = tv.shell("pm", "uninstall", "--user", "0", package)
    if "Success" not in result or tv.installed(package):
        raise SetupError(tr("Removal incomplete. Reconnect and retry Uninstall."))


def detach(tv, changes):
    if tv.setting(VOICE) in VOICE_NAMES:
        previous = changes.get(VOICE, "null")
        tv.write(VOICE, previous if previous not in VOICE_NAMES else "null")
    current = tv.setting(ACCESS)
    entries = current.split(":")
    remaining = [entry for entry in entries if entry and entry not in SMART_NAMES]
    if any(entry in SMART_NAMES for entry in entries):
        original = changes.get(ACCESS, "null")
        empty = "" if original == "" else "null"
        tv.write(ACCESS, ":".join(remaining) if remaining else empty)
    if tv.setting(ACCESS) in ("", "null") and tv.setting(ENABLED) == "1":
        if changes.get(ENABLED) in ("0", "null", ""):
            tv.write(ENABLED, changes[ENABLED])


def restore_keyboard(tv, data, remove):
    previous = data["changes"].get(DEFAULT)
    if tv.setting(DEFAULT) == IME and previous and previous != IME:
        if previous not in tv.shell("ime", "list", "-s").splitlines():
            raise SetupError(tr("The previous keyboard is unavailable. Select another one on TV first."))
        tv.shell("ime", "set", "'" + previous + "'")
        if tv.setting(DEFAULT) != previous:
            raise SetupError(tr("Choose another keyboard on the TV before continuing."))
    if remove:
        if tv.setting(DEFAULT) == IME:
            raise SetupError(tr("Select another keyboard on the TV before removing LeanKey."))
        remove_package(tv, KB)
        return
    if data.get("enabled_keyboard") and tv.setting(DEFAULT) != IME:
        if IME in tv.shell("ime", "list", "-s").splitlines():
            tv.shell("ime", "disable", IME)
            if IME in tv.shell("ime", "list", "-s").splitlines():
                raise SetupError(tr("LeanKey is still enabled. Review keyboards on the TV."))
    for name in data["grants"]:
        permission = "android.permission." + name
        marker = permission + ": granted=true"
        if marker in tv.shell("dumpsys", "package", KB):
            tv.shell("pm", "revoke", KB, permission)
            if marker in tv.shell("dumpsys", "package", KB):
                raise SetupError(tr("Check LeanKey permissions on the TV and retry."))


def uninstall(tv, model, confirm):
    path = record_path(tv)
    data = read_record(path)
    app_id = installation(tv, APP)
    if not app_id and not data:
        if tv.setting(VOICE) not in VOICE_NAMES and not any(
                name in tv.setting(ACCESS).split(":") for name in SMART_NAMES):
            return tr("VoiceInputBridge is already absent.")
    matched = bool(data and data.get("app") == app_id)
    keyboard_id = installation(tv, KB) if matched else None
    known_kb = bool(keyboard_id and keyboard_id == data.get("keyboard"))
    prompt = (tr("Uninstall VoiceInputBridge from {model}?").format(model=model) + "\n\n" +
              tr("This deletes its local API keys, preferences and data. "
              "Cloud accounts and provider keys are not revoked.\n\n"))
    if matched:
        prompt += tr("Restore recorded selections where they are still active.")
        if known_kb:
            prompt += tr(" Undo LeanKey permissions and enablement added by setup.")
        else:
            prompt += tr(" LeanKey has changed or is absent. Its settings will be left alone.")
    else:
        prompt += (tr("No matching setup record. Only VoiceInputBridge and its active service "
                   "entries will be removed. Previous defaults cannot be recovered. "
                   "LeanKey and other accessibility services will be kept."))
    if not confirm(prompt):
        return tr("Uninstall cancelled. No changes were made.")
    remove_kb = bool(known_kb and data.get("installed_keyboard") is True and confirm(
        tr("Setup also installed LeanKey. Delete LeanKey and its data too?\n\n"
        "Choose No to keep the keyboard.")))
    if record_path(tv) != path or installation(tv, APP) != app_id:
        raise SetupError(tr("Device or installation changed. Reconnect to the intended TV."))
    if known_kb and installation(tv, KB) != keyboard_id:
        raise SetupError(tr("LeanKey changed during confirmation. Retry Uninstall."))
    if known_kb:
        restore_keyboard(tv, data, remove_kb)
    detach(tv, data["changes"] if matched else {})
    remove_package(tv, APP)
    if matched:
        path.unlink(missing_ok=True)
    return (tr("VoiceInputBridge removed. ") +
            (tr("LeanKey removed. ") if remove_kb else tr("LeanKey was not removed. ")) +
            (tr("Recorded changes processed.") if matched else tr("No previous defaults were available.")))
