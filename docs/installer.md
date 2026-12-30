# Desktop setup

The packaged wizard runs on Linux x86-64 or Windows x64. ADB is a separate dependency. Download [Platform Tools](https://developer.android.com/tools/releases/platform-tools) for your system and extract the entire folder. The installer detects ADB on `PATH` or in a neighboring `platform-tools` directory.

## Language

Use the menu at the top right to switch between English, Russian and German. The Fire TV app has its own language selector.

## Discovery and local settings

**Find Fire TV** sends local SSDP and mDNS requests on IPv4 interfaces. A single Fire TV match fills the address. If multicast is blocked, enter the IP from **About → Network**.

Both Linux and Windows store wizard data in `VoiceInputBridge.local/` next to the executable:

- `settings.json` remembers the last private IP, task, provider, Smart Return choice and valid file paths.
- `language` stores the interface language code.
- `recovery/` contains device-specific rollback records.

API keys are never stored in `VoiceInputBridge.local/`.

## Check permissions

1. Enable ADB debugging on Fire TV and select **Check permissions** under **Task**.
2. Select the TV and click **Check permissions** to verify microphone access.
3. Confirm only if you want the installer to grant missing permissions.

## Update API key

Select **Update API key**, choose GroqCloud or Gemini, enter the new key, and confirm the matching code on the TV.

## Run from source

Use Python 3.10+ with Tk and `cryptography`:

```sh
python installer/setup.pyw
```

## Build a standalone installer

```sh
python -m unittest discover -s installer
python installer/package_installer.py release/VERSION/VoiceInputBridge-VERSION.apk
```

## Uninstall and recovery

Select **Uninstall** in the installer to remove VoiceInputBridge (including its local keys and preferences) and detach its active accessibility entry. Unrelated accessibility services and system defaults are preserved.

## Troubleshooting

- **Connection failed:** check ADB Debugging, the IP address, and any pending prompt on the TV.
- **Codes differ:** cancel on both devices and verify the TV address before retrying.
- **Key not confirmed:** check the TV screen and retry with **Update API key**.
