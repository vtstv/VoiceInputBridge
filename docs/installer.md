# Desktop setup

The packaged wizard runs on Linux x86-64 or Windows x64. The Linux build targets Ubuntu 24.04 and compatible systems. ADB is a separate dependency. Download [Platform Tools](https://developer.android.com/tools/releases/platform-tools) for your system and extract the entire folder. The installer detects ADB on PATH or in a neighboring `platform-tools` directory. Only select a trusted ADB executable and APK files.

## Language

Use the menu at the top right to switch between English, Russian and German. The wizard remembers only the language code in `$XDG_CONFIG_HOME/VoiceInputBridge/language` (default `~/.config/VoiceInputBridge/language`) on Linux or `%LOCALAPPDATA%\VoiceInputBridge\language` on Windows. The Fire TV app has its own language selector. System file dialogs may follow the operating system language.

## Run from source

Use Python 3.10 or later with Tk and the [cryptography](https://cryptography.io/) package. On Ubuntu, install `python3-tk` and `python3-cryptography`. On Windows, install Python with Tcl/Tk and run `py -m pip install cryptography`. Open `installer/setup.pyw` with Python and browse to the signed APK.

## Build a standalone installer

Build on each target OS. Install PyInstaller and cryptography in an isolated Python environment. Run the command below from the project root using a verified release APK. Replace the filename with your own. The installer bundles that APK. Keep signing keys outside the build inputs.

```sh
python -m unittest discover -s installer
python installer/package_installer.py release/VERSION/VoiceInputBridge-VERSION.apk
```

The packaged installers are separate desktop binaries. The APK signature covers only the Android application. Verify checksums against a trusted release before running installers.

## Uninstall and recovery

**Install and configure** saves a local record for the primary TV profile. Repeating setup on the same installation retains the original selections. **Update only** and **Send API key only** leave the record alone.

| System | Recovery directory |
| --- | --- |
| Linux | `$XDG_STATE_HOME/VoiceInputBridge/recovery` or `~/.local/state/VoiceInputBridge/recovery` |
| Windows | `%LOCALAPPDATA%\VoiceInputBridge\recovery` |

**Restore settings** is a quick, current-session undo for service and keyboard selection. **Uninstall** works after restarting the installer. It deletes VoiceInputBridge for the primary user, including preferences and stored API keys. The operation does not downgrade an older copy or recover overwritten credentials. Previously installed keyboards are kept. Deleting a wizard-installed LeanKey requires a separate confirmation.

The wizard checks the device and installation before using the record. It restores the prior input method only if LeanKey is still selected, and refuses to remove the active keyboard without an alternative. It preserves unrelated accessibility entries, including ones added later. It does not touch another active recognizer. An unrecognized installation falls back to removing VoiceInputBridge and clearing only its active service references.

If removal is interrupted, reconnect and retry. A matching recovery record is deleted after successful removal. Manually enabled ADB Debugging and computer authorizations stay under your control in Fire TV settings.

## Troubleshooting

- **Connection failed** — check ADB Debugging, the IP address and any pending TV prompt. Close other pending setup windows.
- **Codes differ** — cancel on both devices. Verify the TV and network before retrying.
- **Key not confirmed** — check the provider status on TV. Choose **Send API key only** to retry with a compatible APK.
- **Unexpected service** — use **Restore settings** before closing the wizard. Changes to selections are recorded in memory. Apps, runtime permissions and keys are retained. The installer refuses to overwrite a setting another app changed after setup.
- **Permission denied** — verify the installed LeanKey package and [permission requirements](setup.md#leankey-permissions). Use [manual recovery](setup.md#restore-or-uninstall) after closing the wizard.
