# Desktop setup

The packaged wizard runs on Linux x86-64 or Windows x64. The Linux build targets Ubuntu 24.04 and compatible systems. ADB is a separate dependency. Download [Platform Tools](https://developer.android.com/tools/releases/platform-tools) for your system and extract the entire folder. The installer detects ADB on PATH or in a neighboring `platform-tools` directory. Only select a trusted ADB executable and APK files.

## Run from source

Use Python 3.10 or later with Tk and the [cryptography](https://cryptography.io/) package. On Ubuntu, install `python3-tk` and `python3-cryptography`. On Windows, install Python with Tcl/Tk and run `py -m pip install cryptography`. Open `installer/setup.pyw` with Python and browse to the signed APK.

## Build a standalone installer

Build on each target OS. Install PyInstaller and cryptography in an isolated Python environment. Run the command below from the project root using a verified release APK. Replace the filename with your own. The installer bundles that APK. Keep signing keys outside the build inputs.

```sh
python -m unittest discover -s installer
python installer/package_installer.py release/VERSION/VoiceInputBridge-VERSION.apk
```

The packaged installers are separate desktop binaries. The APK signature covers only the Android application. Verify checksums against a trusted release before running installers.

## Recovery

- **Connection failed** — check ADB Debugging, the IP address and any pending TV prompt. Close other pending setup windows.
- **Codes differ** — cancel on both devices. Verify the TV and network before retrying.
- **Key not confirmed** — check the provider status on TV. Choose **Send API key only** to retry with a compatible APK.
- **Unexpected service** — use **Restore settings** before closing the wizard. Changes to selections are recorded in memory. Apps, runtime permissions and keys are retained. The installer refuses to overwrite a setting another app changed after setup.
- **Permission denied** — verify the installed LeanKey package and [permission requirements](setup.md#leankey-permissions). Use [manual recovery](setup.md#restore-or-uninstall) after closing the wizard.
