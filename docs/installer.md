# Desktop setup

The packaged wizard runs on Linux x86-64 or Windows x64. The Linux build targets Ubuntu 24.04 and compatible systems. ADB is a separate dependency. Download [Platform Tools](https://developer.android.com/tools/releases/platform-tools) for your system and extract the entire folder. The installer detects ADB on PATH or in a neighboring `platform-tools` directory. Only select a trusted ADB executable and APK files.

## Language

Use the menu at the top right to switch between English, Russian and German. The Fire TV app has its own language selector. System file dialogs may follow the operating system language.

## Discovery and local settings

**Find Fire TV** sends local SSDP and mDNS requests on IPv4 interfaces. A single Fire TV match fills the address. Choose from the list for multiple replies or generic DIAL devices. Other TVs can also advertise DIAL. Always check the model, address and pairing code. Discovery does not open ADB connections. If multicast is blocked, enter the address from **About → Network**.

Use a trusted, writable directory. Both Linux and Windows store wizard data in `VoiceInputBridge.local/` next to the executable or source launcher. The working directory does not affect the location.

- `settings.json` remembers the last private IP, task, provider, Smart Return choice and valid file paths. Check the ADB path before continuing.
- `language` stores the interface language code.
- `recovery/` contains device-specific rollback records. Keep this directory private and preserve it when replacing the installer.

Delete `settings.json` and `language` to reset preferences while retaining recovery. API keys are never stored in this folder. ADB manages its own computer authorization separately.

## Keyboard mode

For the established LeanKey workflow, leave **Use Amazon keyboard (beta)** unchecked. For Amazon, select the stock keyboard on the TV first, then check this option. Setup leaves the current keyboard and recognizer untouched and grants only VoiceInputBridge microphone and Smart Return access. LeanKey is not installed or required. Start the explicit temporary or Always ready session on the TV; the desktop installer does not start voice capture or enable permanent readiness.

## Check permissions

1. Enable ADB debugging and switch to the primary Fire TV profile. Select **Check permissions** under **Task**.
2. Select the TV with **Find Fire TV** or enter its address. Locate ADB and click **Check permissions**.
3. Review the device and each permission. Choose **No** to keep the report without changing the TV. If all permissions are granted, there is no prompt.
4. Choose **Yes** only if you trust the apps being checked. If the stock Amazon keyboard is selected, the installer checks VoiceInputBridge microphone access only. Otherwise it checks both apps and grants missing LeanKey storage access if requested.
5. Check the final report. If interrupted, run the check again. Test the selected keyboard workflow and turn off ADB debugging when finished.

This task leaves APKs, keys, keyboard selection and services unchanged. It records added LeanKey grants for uninstall. Keep the local recovery folder. The report checks Android runtime permissions only. It cannot certify audio routing, cloud access or recognition.

## Update API key

Select **Update API key**, choose GroqCloud or Gemini, enter the replacement and confirm matching codes. Select **Save key** on Fire TV. The app activates the provider and refreshes its model list. Check the result using **Test voice**. Saving on the TV does not revoke the previous key at the provider.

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

**Install and configure** saves a local record for the primary TV profile. Repeating setup on the same installation retains the original selections. **Update only** and **Update API key** leave the record alone.

**Restore settings** is a quick, current-session undo for service and keyboard selection. **Uninstall** works after restarting the installer. It deletes VoiceInputBridge for the primary user, including preferences and stored API keys. The operation does not downgrade an older copy or recover overwritten credentials. Previously installed keyboards are kept. Deleting a wizard-installed LeanKey requires a separate confirmation.

The wizard checks the device and installation before using the record. It restores the prior input method only if LeanKey is still selected, and refuses to remove the active keyboard without an alternative. It preserves unrelated accessibility entries, including ones added later. It does not touch another active recognizer. An unrecognized installation falls back to removing VoiceInputBridge and clearing only its active service references.

If removal is interrupted, reconnect and retry. A matching recovery record is deleted after successful removal. Manually enabled ADB Debugging and computer authorizations stay under your control in Fire TV settings.

## Troubleshooting

- **Connection failed** — check ADB Debugging, the IP address and any pending TV prompt. Close other pending setup windows.
- **Codes differ** — cancel on both devices. Verify the TV and network before retrying.
- **Key not confirmed** — check the provider status on TV. Choose **Update API key** to retry with a compatible APK.
- **Unexpected service** — use **Restore settings** before closing the wizard. Changes to selections are recorded in memory. Apps, runtime permissions and keys are retained. The installer refuses to overwrite a setting another app changed after setup.
- **Permission denied** — verify the installed LeanKey package and [permission requirements](setup.md#leankey-permissions). Use [manual recovery](setup.md#restore-or-uninstall) after closing the wizard.
