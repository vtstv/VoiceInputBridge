# VoiceInputBridge for FireTV

Dictate into LeanKey on Fire TV with the Alexa Voice Remote. Universal Smart Return can close Amazon search and insert the transcript in the original field.

[Desktop installer](#desktop-installer) · [Uninstall](#uninstall) · [Linux](#linux) · [Windows](#windows) · [Manual setup](#install) · [Update](#update) · [Troubleshooting](docs/setup.md#troubleshooting)

## Interface language

Both apps start in English. Choose **English**, **Русский** or **Deutsch** in **Language** at the top right of the desktop installer or **Interface language** at the bottom right on Fire TV. Each device remembers its own choice. Set **Dictation language** separately for speech recognition.

## Desktop installer

No terminal required. Use the Linux or Windows installer from the release files. It includes the signed VoiceInputBridge APK. Use the [manual steps](#before-you-start) if you prefer ADB commands.

1. Connect the computer and Fire TV to the same trusted network. On Fire TV, enable **My Fire TV → Developer Options → ADB Debugging**.
2. Open **VoiceInputBridge-Setup-Linux** on Linux or **VoiceInputBridge-Setup-Windows.exe** on Windows. On Linux, allow execution in the file properties first. If ADB is missing, click **Get Platform Tools**, extract the archive and browse to `adb` or `adb.exe`.
3. Click **Find Fire TV** and select your device. If discovery fails, enter the address from **About → Network**. If LeanKey is missing, click **Get LeanKey** and select its APK. Use **Install and configure** for initial setup. Select **Smart Return** only if you want to grant screen and navigation access.
4. Choose [GroqCloud](https://console.groq.com/keys) or [Gemini](https://aistudio.google.com/apikey). Enter the key in the masked field or leave it blank to set it on TV later. Click **Continue**. Approve debugging on the TV and confirm the device on your computer.
5. For key transfer, compare the pairing codes. Only accept matching codes, then select **Save key** on Fire TV. Cancel to leave the existing key unchanged. No API key belongs in a command, issue or log.
6. On the TV, choose **Model** and **Dictation language**. If you enabled Smart Return, choose **Insertion → Universal Smart Return**. [Test dictation](#test-and-disconnect) and turn off ADB Debugging.

Use **Update only** to keep the current service settings or **Update API key** to change credentials. **Restore settings** restores the last keyboard, recognition and accessibility selections during the current session. Installed apps, permissions and saved keys remain. [Installer details](docs/installer.md)

### Update an API key

Choose **Task → Update API key**. Check the saved address or click **Find Fire TV**. Select the provider, enter the new key and click **Update API key**. Check the model, address and matching codes. Select **Save key** on Fire TV to confirm or **Cancel** to keep the current key. This action requires no APK and leaves permissions and services unchanged.

Keep the installer in a writable folder. Its private `VoiceInputBridge.local/` folder holds the last IP address, wizard preferences and recovery records. Keep it when updating the installer. Never share it. The wizard does not save API keys.

## Dictation models

Choose **Provider**, then **API key → Save key**. Open **Model** to choose a model for both **Test voice** and LeanKey. The app remembers each provider separately.

- **GroqCloud** lists active multilingual Whisper Large models. Start with Turbo for speed.
- **Gemini** lists Flash, Flash Lite and Pro models with `generateContent`. Compatibility is estimated from model names and methods. Check access with **Test voice**. Provider quotas and pricing vary.

Opening settings or selecting a provider loads its catalog when missing or older than 24 hours. **Model → Refresh models** checks immediately. A failed refresh keeps the last list or the built-in default. If a successful refresh drops your model, the app selects the default when available, otherwise the first match. Replacing or removing a key resets that provider’s list and choice.

## Uninstall

1. Open the installer beside its original `VoiceInputBridge.local/` folder. Enable ADB Debugging on Fire TV and check the saved address or click **Find Fire TV**. No APK or API key is required.
2. Select **Uninstall → Review removal**. Check the TV model and the recovery information. Cancel to leave the device unchanged.
3. Confirm removal of VoiceInputBridge and its local keys. If the wizard installed LeanKey, it asks separately before deleting that keyboard and its data. Choose **No** to keep it.
4. Check the active keyboard and services on TV. Turn off ADB Debugging if it was enabled only for setup.

The wizard restores recorded defaults that still point to VoiceInputBridge or LeanKey, removes its Smart Return entry and reverses the LeanKey grants it added. Other accessibility services are preserved. Removing the app does not revoke keys at the provider.

**Without a matching record**, including installations made before recovery tracking or on a different computer, the wizard removes only VoiceInputBridge and its own service references. It cannot infer prior defaults. [Recovery details](docs/installer.md#uninstall-and-recovery)

## Before you start

- Connect your computer and Fire TV to the same trusted network. VoiceInputBridge requires Android API level 30 or higher. No root required.
- On Fire TV, enable **Settings → My Fire TV → Developer Options → ADB Debugging**. Find the IP address under **About → Network**. [Missing Developer Options?](docs/setup.md#connect)
- Download the signed VoiceInputBridge APK and rename it to `VoiceInputBridge.apk`. For a new installation, download [LeanKey](https://github.com/yuliskov/LeanKeyboard/releases) as `LeanKey.apk` if needed. Keep both files in the same folder.
- For first-time setup, get a [GroqCloud](https://console.groq.com/keys) or [Gemini](https://aistudio.google.com/apikey) API key. For manual setup, enter it in the TV app. GroqCloud has been tested on Fire TV. Gemini has not been tested with a live key.

## Connect

Choose **one** block below. Run the remaining commands in the same terminal. Stop on errors.

### Linux

Open Bash in the APK folder. On Debian or Ubuntu, install ADB with `sudo apt install adb` if needed. On other distributions, install [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools) and add the extracted directory to `PATH`.

```bash
adb version
read -rp 'Fire TV IP address: ' ip
tv="$ip:5555"
app=com.vtstv.voiceinputbridge
kb=org.liskovsoft.androidtv.rukeyboard
ime="$kb/com.liskovsoft.leankeyboard.ime.LeanbackImeService"
adb connect "$tv"
```

### Windows

Extract [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools) and add the folder containing `adb.exe` to `Path`. Open PowerShell in the APK folder.

```powershell
adb version
$tv = (Read-Host 'Fire TV IP address') + ':5555'
$app = 'com.vtstv.voiceinputbridge'
$kb = 'org.liskovsoft.androidtv.rukeyboard'
$ime = "$kb/com.liskovsoft.leankeyboard.ime.LeanbackImeService"
adb connect "$tv"
```

### Confirm the connection

Approve the prompt on Fire TV. **The following commands work in both Bash and PowerShell** unless marked otherwise.

```sh
adb -s "$tv" get-state
adb -s "$tv" shell getprop ro.build.version.sdk
```

Continue when you see `device` and an API level of at least 30. Already installed? Skip to [Update](#update).

## Install

**1. Save the original settings** for [rollback](#restore-previous-settings). Keep blank lines and `null` values.

```sh
adb -s "$tv" shell settings get secure default_input_method
adb -s "$tv" shell ime list -s
adb -s "$tv" shell settings get secure voice_recognition_service
adb -s "$tv" shell settings get secure enabled_accessibility_services
adb -s "$tv" shell settings get secure accessibility_enabled
```

**2. Install both apps.** Skip the first line if LeanKey is already installed. Check that the keyboard list includes `org.liskovsoft.androidtv.rukeyboard/com.liskovsoft.leankeyboard.ime.LeanbackImeService`.

```sh
adb -s "$tv" install -r LeanKey.apk
adb -s "$tv" install -r VoiceInputBridge.apk
adb -s "$tv" shell ime list -a -s
```

**3. Select LeanKey and grant microphone access.** Only enable a trusted keyboard. Leave the original keyboard enabled. Check the [existing grants](docs/setup.md#leankey-permissions) before changing them.

```sh
adb -s "$tv" shell ime enable "$ime"
adb -s "$tv" shell ime set "$ime"
adb -s "$tv" shell pm grant "$kb" android.permission.RECORD_AUDIO
adb -s "$tv" shell pm grant "$app" android.permission.RECORD_AUDIO
```

The tested LeanKey build also checks shared storage access. Grant the following only if your keyboard requires them. VoiceInputBridge does not need storage access.

```sh
adb -s "$tv" shell pm grant "$kb" android.permission.READ_EXTERNAL_STORAGE
adb -s "$tv" shell pm grant "$kb" android.permission.WRITE_EXTERNAL_STORAGE
```

**4. Test the provider.** Open VoiceInputBridge.

```sh
adb -s "$tv" shell am start -n "$app/.Home"
```

On the TV, select **Provider**, open **API key**, enter your key, select **Save key** and choose **Dictation language**. Select **Test voice → Start**, hold Alexa, speak, release and select **Use text**. Check the transcript. The provider receives audio and Alexa may also process it. [Privacy](docs/privacy.md)

**5. Enable dictation.** This changes the default Android recognition service. Other speech clients may stop working because VoiceInputBridge accepts only LeanKey.

```sh
adb -s "$tv" shell settings put secure voice_recognition_service "$app/.Dictation"
adb -s "$tv" shell settings get secure voice_recognition_service
```

Expected output is `com.vtstv.voiceinputbridge/.Dictation`. Continue to [Smart Return](#smart-return) or [test dictation](#test-and-disconnect).

## Smart Return

Optional. If Amazon search takes focus, enable **Settings → Accessibility → VoiceInputBridge Smart Return** on the TV. This grants access to screen content and navigation. If the setting is unavailable, run only the block for your system. Both preserve existing services such as Projectivy.

**Linux · Bash**

```bash
service="$app/.SmartReturn"
current=$(adb -s "$tv" shell settings get secure enabled_accessibility_services) && (
    set -e
    current=${current%$'\r'}
    case ":$current:" in
        *":$service:"*) ;;
        ::|:null:) adb -s "$tv" shell settings put secure enabled_accessibility_services "$service" ;;
        *) adb -s "$tv" shell settings put secure enabled_accessibility_services "$current:$service" ;;
    esac
    adb -s "$tv" shell settings put secure accessibility_enabled 1
)
```

**Windows · PowerShell**

```powershell
$service = "$app/.SmartReturn"
$current = adb -s "$tv" shell settings get secure enabled_accessibility_services
if ($LASTEXITCODE) { throw 'Cannot read accessibility settings' }
$list = @($current -split ':' | Where-Object { $_ -and $_ -ne 'null' })
if ($service -notin $list) {
    adb -s "$tv" shell settings put secure enabled_accessibility_services (($list + $service) -join ':')
    if ($LASTEXITCODE) { throw 'Cannot enable Smart Return' }
}
adb -s "$tv" shell settings put secure accessibility_enabled 1
```

**Both systems.** Verify that the list includes the original services and `com.vtstv.voiceinputbridge/.SmartReturn`. The second command should print `1`.

```sh
adb -s "$tv" shell settings get secure enabled_accessibility_services
adb -s "$tv" shell settings get secure accessibility_enabled
```

In VoiceInputBridge, choose **Insertion → Universal Smart Return**.

## Test and disconnect

Focus a field in VoiceInputBridge, Filmix or SmartTube main search. Select the **LeanKey microphone**, hold **Alexa** while speaking, then release. Verify that the text appears in the original field.

| Mode | How it works |
| --- | --- |
| Automatic | LeanKey inserts the transcript if the field keeps focus. |
| Universal Smart Return | Returns from Amazon search to a supported field. |
| Two-step | Return manually and press only the LeanKey microphone within 45 seconds. |

```sh
adb disconnect "$tv"
```

Turn off ADB Debugging if enabled only for setup. Dictation works without the computer.

## Update

Download the new signed APK as `VoiceInputBridge.apk` and [connect from Linux or Windows](#connect). In the same terminal, run only the following update commands. The `-r` flag keeps your API keys and settings.

```sh
adb -s "$tv" install -r VoiceInputBridge.apk
adb -s "$tv" shell "dumpsys package $app | grep versionName"
```

Check for `Success` and the expected release number. If the signature differs, stop and obtain an APK signed with the original key. Uninstalling clears saved keys and settings.

[Check dictation and disconnect](#test-and-disconnect) after the update.

## Restore previous settings

Reconnect if needed. Use the values saved in step 1 of [Install](#install). For the commands below, use one connected device or replace the leading `adb` with `adb -s "$tv"`.

1. Choose **Automatic** and [remove only Smart Return from accessibility](docs/setup.md#accessibility-with-adb). Preserve other services.
2. [Restore the original recognition service](docs/setup.md#restore-or-uninstall) using the command for a component, blank line or `null`.
3. If you switched keyboards, replace `ORIGINAL_IME` in `adb shell ime set ORIGINAL_IME` with the original component. Verify it with `adb shell settings get secure default_input_method` before disabling or removing LeanKey.
4. To undo new grants, change `pm grant` to `pm revoke` only for permissions added in step 3. Removing microphone or storage access can stop dictation.
5. Optional removal with `adb uninstall com.vtstv.voiceinputbridge` deletes local keys and preferences. [Disconnect](#test-and-disconnect) when finished.

[Setup and recovery](docs/setup.md) · [Privacy](docs/privacy.md) · [Build and test](docs/build.md)

© Murr · [https://github.com/vtstv](https://github.com/vtstv)
