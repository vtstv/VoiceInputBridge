# © Murr · https://github.com/vtstv
"""Device setup over an explicitly selected, authorized ADB connection."""
import hashlib
import ipaddress
import re
import socket
import subprocess
import time
import zipfile
from pathlib import Path
from translations import tr

APP = "com.vtstv.voiceinputbridge"
KB = "org.liskovsoft.androidtv.rukeyboard"
IME = KB + "/com.liskovsoft.leankeyboard.ime.LeanbackImeService"
AMAZON_KEYBOARDS = ("com.amazon.tv.ime/.FireTVIME", "com.amazon.tv.ime/com.amazon.tv.ime.FireTVIME")
SMART = APP + "/.SmartReturn"
SERVICE = APP + "/.Dictation"
ACCESS = "enabled_accessibility_services"
VOICE = "voice_recognition_service"


class SetupError(Exception):
    pass


def destination(address):
    try:
        ip = ipaddress.IPv4Address(address.strip())
    except ValueError:
        raise SetupError(tr("Enter the Fire TV IPv4 address without a port.")) from None
    if not ip.is_private or ip.is_loopback or ip.is_reserved or ip.is_link_local:
        raise SetupError(tr("Use the Fire TV address on your private network."))
    return f"{ip}:5555"


def validate_apk(path, package):
    try:
        with zipfile.ZipFile(path) as apk:
            if apk.getinfo("AndroidManifest.xml").file_size > 4_000_000:
                raise SetupError(tr("Unexpected APK manifest size."))
            data = apk.read("AndroidManifest.xml")
            if not any(package.encode(enc) in data for enc in ("utf8", "utf-16le")):
                raise SetupError(tr("Check the selected APK. Expected ") + package)
        checksum = Path(str(path) + ".sha256")
        if checksum.is_file():
            digest = hashlib.sha256(Path(path).read_bytes()).hexdigest()
            if checksum.read_text().split()[0].lower() != digest:
                raise SetupError(tr("APK checksum mismatch. Download the release again."))
    except (OSError, KeyError, IndexError, zipfile.BadZipFile):
        raise SetupError(tr("Select a valid APK file.")) from None


def read_exact(sock, size):
    data = bytearray()
    while len(data) < size:
        block = sock.recv(size - len(data))
        if not block:
            raise EOFError
        data.extend(block)
    return bytes(data)


def receive_public_key(sock):
    size = int.from_bytes(read_exact(sock, 2), "big")
    if not 256 <= size <= 1024:
        raise SetupError(tr("Invalid pairing response."))
    data = read_exact(sock, size)
    digest = hashlib.sha256(data).hexdigest()[:8].upper()
    return data, digest[:4] + "-" + digest[4:]


def encrypt(data, provider, key):
    from cryptography.hazmat.primitives import hashes, serialization
    from cryptography.hazmat.primitives.asymmetric import padding, rsa

    public = serialization.load_der_public_key(data)
    if not isinstance(public, rsa.RSAPublicKey) or public.key_size != 3072:
        raise SetupError(tr("Unexpected pairing key."))
    payload = ("1" if provider == "Gemini" else "0") + key
    return public.encrypt(payload.encode("ascii"), padding.OAEP(
        mgf=padding.MGF1(hashes.SHA256()), algorithm=hashes.SHA256(), label=None))


class Device:
    record = None

    def __init__(self, adb, ip):
        self.adb = str(adb)
        self.serial = destination(ip)
        self.undo = []
        self.owned = False

    def run(self, *args, host=False, timeout=20):
        cmd = [self.adb] + ([] if host else ["-s", self.serial]) + list(args)
        try:
            proc = subprocess.run(cmd, capture_output=True, timeout=timeout,
                                  creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
        except (OSError, subprocess.TimeoutExpired):
            raise SetupError(tr("ADB unavailable or timed out. Check Platform Tools and the TV.")) from None
        text = proc.stdout.decode(errors="replace").strip()
        if (proc.returncode or text.startswith(("Error:", "Failure", "Security exception"))
                or b"SecurityException" in proc.stderr):
            raise SetupError(tr("ADB could not finish this step. Check TV authorization, free space and APK signature."))
        return text

    def shell(self, *args):
        return self.run("shell", *args)

    def connect(self):
        devices = self.run("devices", host=True)
        self.owned = not any(line.startswith(self.serial + "\t") for line in devices.splitlines())
        self.run("connect", self.serial, host=True)
        for _ in range(30):
            devices = self.run("devices", host=True)
            if self.serial + "\tdevice" in devices:
                break
            time.sleep(1)
        else:
            raise SetupError(tr("Check the address and approve ADB debugging on the TV."))
        api = self.shell("getprop", "ro.build.version.sdk")
        if not api.isdigit() or int(api) < 30:
            raise SetupError(tr("Android API level 30 or higher is required."))
        return self.shell("getprop", "ro.product.model")

    def disconnect(self):
        if self.owned:
            self.run("disconnect", self.serial, host=True)
            self.owned = False

    def installed(self, package):
        return "package:" + package in self.shell("pm", "list", "packages", package).splitlines()

    def install(self, path, package):
        validate_apk(path, package)
        result = self.run("install", "-r", str(Path(path).resolve()), timeout=120)
        if "Success" not in result or not self.installed(package):
            raise SetupError(tr("Installation failed. Check the APK and available space."))

    def setting(self, name):
        value = self.shell("settings", "get", "secure", name)
        if not re.fullmatch(r"[a-zA-Z0-9._/:$-]*", value):
            raise SetupError(tr("Unexpected Android setting. No replacement was made."))
        return value

    def write(self, name, value):
        if not re.fullmatch(r"[a-zA-Z0-9._/:$-]*", value):
            raise SetupError(tr("Unexpected Android setting. No replacement was made."))
        if value == "null":
            self.shell("settings", "delete", "secure", name)
        else:
            self.shell("settings", "put", "secure", name, "'" + value + "'")
        if self.setting(name) != value:
            raise SetupError(tr("The TV rejected a settings change."))

    def change(self, name, value):
        before = self.setting(name)
        if before != value:
            if self.record:
                self.record.change(name, before)
            self.undo.append((name, before, value))
            self.write(name, value)

    def restore(self, checkpoint=0):
        while len(self.undo) > checkpoint:
            name, before, applied = self.undo[-1]
            current = self.setting(name)
            if current == applied:
                if name == "default_input_method":
                    self.shell("ime", "set", "'" + before + "'")
                    if self.setting(name) != before:
                        raise SetupError(tr("Restore the previous keyboard on the TV."))
                else:
                    self.write(name, before)
            elif current != before:
                raise SetupError(tr("Settings changed on the TV. Restore them manually."))
            self.undo.pop()

    def permission_status(self, include_lean=True):
        status = {}
        for package in ((APP, KB) if include_lean else (APP,)):
            info = self.shell("dumpsys", "package", package)
            # Other profiles may have different runtime grants.
            blocks = re.split(r"(?m)^\s*User (\d+):[^\n]*", info)
            primary = info if len(blocks) == 1 else ""
            for user, body in zip(blocks[1::2], blocks[2::2]):
                if user == "0":
                    primary = body
                    break
            for name in ("RECORD_AUDIO", "READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE"):
                perm = "android.permission." + name
                if name != "RECORD_AUDIO" and (package != KB or perm not in info):
                    continue
                if not primary or perm not in info:
                    raise SetupError(tr("Cannot verify permissions. Check both apps on the TV."))
                status[package, perm] = bool(re.search(
                    rf"(?m)^\s*{re.escape(perm)}: granted=true(?:\s|$|,)", primary))
        return status

    def grant_missing(self, status):
        for (package, perm), granted in status.items():
            if granted:
                continue
            self.shell("pm", "grant", package, perm)
            if not self.permission_status(include_lean=any(p == KB for p, _ in status)).get((package, perm)):
                raise SetupError(tr("Could not grant ") + perm.split(".")[-1])
            if self.record and package == KB:
                self.record.grant(perm)

    def configure(self, smart):
        if IME not in self.shell("ime", "list", "-a", "-s").splitlines():
            raise SetupError(tr("The required LeanKey keyboard is missing."))
        before = self.setting("default_input_method")
        if "/" not in before:
            raise SetupError(tr("Choose a default keyboard on the TV first."))
        self.grant_missing(self.permission_status())
        if before != IME:
            if self.record:
                self.record.change("default_input_method", before)
            self.shell("ime", "enable", IME)
            if self.record:
                self.record.enabled()
            self.undo.append(("default_input_method", before, IME))
            self.shell("ime", "set", IME)
            if self.setting("default_input_method") != IME:
                raise SetupError(tr("LeanKey could not be selected."))
        self.change(VOICE, SERVICE)
        if smart:
            self.enable_smart_return()

    def configure_amazon(self):
        # Keep the chosen system keyboard and existing recognition service intact.
        # Amazon mode uses only explicit, time-limited sessions, not the recognizer.
        if self.setting("default_input_method") not in AMAZON_KEYBOARDS:
            raise SetupError(tr("Select the Amazon keyboard on Fire TV before using this setup option."))
        self.grant_missing(self.permission_status(include_lean=False))
        self.enable_smart_return()

    def enable_smart_return(self):
        initial = self.setting(ACCESS)
        if self.record and self.setting("accessibility_enabled") != "1":
            self.record.change("accessibility_enabled", self.setting("accessibility_enabled"))
        entries = [] if initial in ("", "null") else initial.split(":")
        if self.setting(ACCESS) != initial:
            raise SetupError(tr("Accessibility settings changed. Retry setup."))
        if SMART not in entries and APP + "/" + APP + ".SmartReturn" not in entries:
            self.change(ACCESS, ":".join(entries + [SMART]))
        self.change("accessibility_enabled", "1")

    def pair(self, provider, key, verify, status):
        port = self.run("forward", "tcp:0", "localabstract:" + APP + ".setup")
        if not port.isdecimal():
            raise SetupError(tr("Cannot create the temporary ADB connection."))
        try:
            self.shell("am", "start", "-a", APP + ".PAIR", "-n", APP + "/.Home")
            sent = False
            for _ in range(60):
                time.sleep(0.35)
                try:
                    sock = socket.create_connection(("localhost", int(port)), timeout=3)
                    with sock:
                        data, code = receive_public_key(sock)
                        if not verify(code):
                            raise SetupError(tr("Pairing cancelled. No key sent."))
                        sock.settimeout(110)
                        sent = True
                        sock.sendall(encrypt(data, provider, key))
                        status(tr("Choose Save key on Fire TV to confirm, or Cancel to keep the current key."))
                        if sock.recv(1) != bytes([1]):
                            raise SetupError(tr("Key not confirmed. Check the TV before retrying."))
                        return
                except (EOFError, ConnectionRefusedError, ConnectionResetError):
                    if sent:
                        raise SetupError(tr("Key not confirmed. Check the TV.")) from None
            raise SetupError(tr("Pairing unavailable. Update VoiceInputBridge and try again."))
        finally:
            try:
                self.run("forward", "--remove", "tcp:" + port)
            except SetupError:
                pass
