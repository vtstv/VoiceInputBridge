# © Murr · https://github.com/vtstv
"""Package the Tk wizard with a verified release APK on the target OS."""
import hashlib
from pathlib import Path
import subprocess
import sys

from bridge import APP, validate_apk


def main():
    if len(sys.argv) != 2 or sys.platform not in ("win32", "linux"):
        raise SystemExit("Usage on Linux or Windows: python installer/package_installer.py FILE.apk")
    apk = Path(sys.argv[1]).resolve()
    if not Path(str(apk) + ".sha256").is_file():
        raise SystemExit("Missing APK checksum file.")
    validate_apk(apk, APP)
    platform = "Windows" if sys.platform == "win32" else "Linux"
    name = "VoiceInputBridge-Setup-" + platform
    root = Path(__file__).resolve().parents[1]
    work = root / "build" / name
    work.mkdir(parents=True, exist_ok=True)
    (work / "VoiceInputBridge.apk").write_bytes(apk.read_bytes())
    subprocess.run([
        sys.executable, "-m", "PyInstaller", "--clean", "--noconfirm", "--onefile",
        "--windowed", "--name", name, "--specpath", str(work), "--workpath", str(work),
        "--distpath", str(apk.parent), "--add-data", str(work / "VoiceInputBridge.apk") + ":.",
        str(root / "installer" / "setup.pyw")
    ], check=True, cwd=root)
    output = apk.parent / (name + (".exe" if platform == "Windows" else ""))
    digest = hashlib.sha256(output.read_bytes()).hexdigest()
    Path(str(output) + ".sha256").write_text(f"{digest}  {output.name}\n", encoding="ascii")


if __name__ == "__main__":
    main()
