# VoiceInputBridge for Fire TV

Dictate with the Alexa Voice Remote. VoiceInputBridge sends a short recording to GroqCloud or Gemini and returns the transcript to an eligible text field. It supports the established LeanKey workflow and an experimental mode for the built-in Amazon keyboard in Filmix and SmartTube Beta.

[Download the latest release](https://github.com/vtstv/VoiceInputBridge/releases/latest) · [Quick start](#quick-start) · [Manual setup](#manual-setup) · [Recover voice input](#recover-voice-input) · [Update](#update) · [Uninstall](#uninstall) · [Troubleshooting](docs/setup.md#troubleshooting)

![VoiceInputBridge on Fire TV before setup, with three controls at the bottom left and the Murr credit and GitHub link at the bottom right](docs/images/fire-tv.png)

Already installed? Select [Check for updates](#update) at the bottom left. The app checks GitHub only when you press this button.

## Quick start

You need a Fire TV running Android 11 (API 30) or later, an Alexa Voice Remote and a [GroqCloud](https://console.groq.com/keys) or [Gemini](https://aistudio.google.com/apikey) API key. No root required. Provider quotas and charges may apply. The quick start below configures [LeanKey](https://github.com/yuliskov/LeanKeyboard/releases); see [Amazon keyboard (beta)](#amazon-keyboard-beta) for the alternative.

1. **Prepare the TV.** Connect both devices to the same trusted network. Enable **Settings → My Fire TV → Developer Options → ADB Debugging**. [Missing Developer Options?](docs/setup.md#connect)
2. **Open the installer** from a writable folder. On Linux, allow execution of [VoiceInputBridge-Setup-Linux](https://github.com/vtstv/VoiceInputBridge/releases/latest/download/VoiceInputBridge-Setup-Linux) in file properties. On Windows, run [VoiceInputBridge-Setup-Windows.exe](https://github.com/vtstv/VoiceInputBridge/releases/latest/download/VoiceInputBridge-Setup-Windows.exe). Both include the signed app. If ADB is missing, click **Get Platform Tools**, extract the archive and browse to `adb` or `adb.exe`.
3. **Find Fire TV** and select your device. If discovery fails, enter the IP address from **About → Network**. Choose **Install and configure**. If LeanKey is missing, click **Get LeanKey** and select its APK.
4. **Choose a provider.** Enter the API key in the masked field or leave it blank to enter on the TV. For automatic return from Amazon search, enable **Smart Return**. Review [permissions](#permissions-and-privacy) before clicking **Continue**.
5. **Confirm on both devices.** Approve ADB debugging on the TV and check the model and address on the computer. For key transfer, compare the pairing codes. Only if they match, select **Save key** on the TV.
6. **Set up dictation.** Open VoiceInputBridge. If you skipped the key, select **Provider**, then **API key** and save it. Choose **Model** and **Dictation language**. If you granted accessibility access, select **Insertion → Universal Smart Return**.
7. **Try it.** Open a search field, select the **LeanKey microphone first** and wait for **Mic ready**. Hold **Alexa** within 60 seconds, speak and release. Check the text. Turn off ADB Debugging when finished. Dictation works without the computer.

**Mic ready** means the recorder is ready for the remote. With Smart Return connected, a green countdown appears above the keyboard and turns amber for the last 10 seconds. Without it, LeanKey shows a brief notice. If time runs out, select the keyboard microphone again. Each recording is limited to 12 seconds.

Both interfaces start in English. Choose English, Russian or German using **Language** in the installer or **Interface language** on the TV. [Dictation language](docs/setup.md#dictation-language) is independent and defaults to Russian. Choose from 16 languages or auto-detection.

## Compatibility

**LeanKey** uses the Android recognition service and provides the established workflow. **Amazon keyboard (beta)** uses an explicitly enabled, time-limited Smart Return session and only works in eligible, empty search fields in supported apps. Alexa may still recognize the same recording and may win the insertion race; the beta mode never overwrites a field that changed.

### Amazon keyboard (beta)

Available in 1.14.1 and later; older releases use the LeanKey workflow.

Select the stock Amazon keyboard on the TV. In the desktop installer, select **Use Amazon keyboard (beta)** under Install and configure. This keeps the current keyboard and recognition service and grants VoiceInputBridge microphone and Smart Return access without installing LeanKey. Alternatively, install or update the APK and grant these permissions manually. Open the app and choose **Start auto mode · 10 min**; read and confirm the notice. Then open an empty search field in Filmix or SmartTube Beta. When the VIB **Ready** indicator appears, hold Alexa, speak and release. To stop the session, reopen VoiceInputBridge or change keyboards. It stops automatically after ten minutes.

The native Alexa button is not intercepted. Fire OS exposes recording metadata, not proof of which button was pressed. An eligible recording from another source can also trigger recognition within an active session. Use only deliberate, non-sensitive test phrases. This mode is experimental and not a promise of universal support for every app or Fire OS version. [Privacy and data flow](docs/privacy.md).

Tested with a Fire TV Stick 4K (2nd generation), Fire OS 8 and GroqCloud. VoiceInputBridge 1.14.1 inserted Russian queries in Filmix with LeanKey, and in Filmix and SmartTube Beta main search with the Amazon keyboard. SmartTube’s channel filter did not start recognition in earlier LeanKey testing. Gemini and other Amazon keyboard apps have not been verified on a real device.

| Insertion mode | When to use it |
| --- | --- |
| Automatic | LeanKey keeps focus and inserts the transcript directly. |
| Universal Smart Return | Amazon search takes focus. The original field must still be identifiable and editable. |
| Two-step | Return manually to the field and press only the LeanKey microphone again within 45 seconds. |

**Test voice** lets you review the transcript before inserting it. To test the full return path, use the LeanKey microphone inside the destination app.

## Permissions and privacy

For LeanKey setup, the installer selects LeanKey as the keyboard and VoiceInputBridge as the Android recognizer. Other speech clients may stop working. Both apps need microphone access and LeanKey requests [storage permissions](docs/setup.md#leankey-permissions). Amazon keyboard setup leaves the current keyboard and recognition service unchanged, grants VoiceInputBridge microphone access and requires Smart Return. Smart Return uses accessibility access to inspect fields and navigate windows.

The selected provider receives audio. Alexa may process the same button press independently. Avoid sensitive speech. The TV encrypts saved API keys. The installer keeps the last address, preferences and recovery records in `VoiceInputBridge.local/` beside the executable. Keep this folder private and retain it for updates and removal. [Privacy and data flow](docs/privacy.md)

## Update an API key

Choose **Task → Update API key**, verify the TV address, select the provider and enter the new key. Click **Update API key**, compare codes and choose **Save key** on the TV. **Cancel** keeps the existing key. This action needs no APK and leaves permissions and services unchanged.

## Recover voice input

If tapping the LeanKey microphone opens a dark screen, check permissions before reinstalling.

1. **On Fire TV**, open VoiceInputBridge. The app checks access each time you return. Select **Check access** at the bottom of the screen. The button reads **Permissions** when all checks pass.
2. Select **Request microphone** if prompted and approve the system dialog. For missing keyboard permissions, select **LeanKey settings** and review access on the TV. Return to VoiceInputBridge to check again.
3. **If Fire TV hides a control**, enable ADB Debugging and open the [Linux or Windows installer](docs/installer.md#check-permissions). Choose **Task → Check permissions**, select the TV and click **Check permissions**. Review the report. **Yes** grants only missing permissions and checks them again. **No** leaves the TV unchanged.
4. Turn off ADB Debugging and retry the LeanKey microphone in the search field.

The desktop check needs no APK or API key. It leaves the keyboard, recognizer and accessibility settings unchanged.

## Dictation models

**Model** applies to LeanKey, Amazon keyboard mode and Test voice. GroqCloud lists active multilingual Whisper Large models. Gemini lists likely compatible Flash, Flash Lite and Pro models based on names and support for `generateContent`.

The app remembers each provider’s selection. Opening settings or selecting a provider loads the catalog if it is missing or at least 24 hours old. **Model → Refresh models** checks immediately. A failed refresh keeps the last list or built-in default. Replacing a key resets that provider’s list and choice.

## Uninstall

1. Open the installer beside its original `VoiceInputBridge.local/` folder. Enable ADB Debugging on Fire TV and check the saved address or click **Find Fire TV**. No APK or API key is required.
2. Select **Uninstall → Review removal**. Check the TV model and the recovery information. Cancel to leave the device unchanged.
3. Confirm removal of VoiceInputBridge and its local keys. If the wizard installed LeanKey, it asks separately before deleting that keyboard and its data. Choose **No** to keep it.
4. Check the active keyboard and services on TV. Turn off ADB Debugging if it was enabled only for setup.

The wizard restores recorded defaults that still point to VoiceInputBridge or LeanKey, removes its Smart Return entry and reverses the LeanKey grants it added. Other accessibility services are preserved. Removing the app does not revoke keys at the provider.

**Without a matching record**, including installations made before recovery tracking or on a different computer, the wizard removes only VoiceInputBridge and its own service references. It cannot infer prior defaults. [Recovery details](docs/installer.md#uninstall-and-recovery)

## Manual setup

Choose [Linux](#linux) or [Windows](#windows) below. The installation commands are shared unless marked otherwise.

### Before you start

- Connect your computer and Fire TV to the same trusted network. VoiceInputBridge requires Android API level 30 or higher. No root required.
- On Fire TV, enable **Settings → My Fire TV → Developer Options → ADB Debugging**. Find the IP address under **About → Network**. [Missing Developer Options?](docs/setup.md#connect)
- Download the signed VoiceInputBridge APK and rename it to `VoiceInputBridge.apk`. For a new installation, download [LeanKey](https://github.com/yuliskov/LeanKeyboard/releases) as `LeanKey.apk` if needed. Keep both files in the same folder.
- For first-time setup, get a [GroqCloud](https://console.groq.com/keys) or [Gemini](https://aistudio.google.com/apikey) API key. For manual setup, enter it in the TV app. GroqCloud has been tested on Fire TV. Gemini has not been tested with a live key.

### Connect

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

### Install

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

```sh
adb disconnect "$tv"
```

Turn off ADB Debugging if enabled only for setup. Dictation works without the computer.

## Update

After updating, open VoiceInputBridge once before using the LeanKey microphone. If LeanKey opens a separate voice dialog, return to VoiceInputBridge, then reopen the search field and try again.

### On Fire TV

1. Select **Check for updates** at the bottom left of VoiceInputBridge. This is the only time the app checks GitHub for a new stable release.
2. Review the versions and select **Download update** or **Cancel**.
3. If prompted, select **Open settings**. Under **Developer Options → Install unknown apps**, allow VoiceInputBridge. Press **Back** to return within 10 minutes.
4. Confirm the update in the Fire TV installer. Reopen VoiceInputBridge if it closes. You can turn off the installation permission afterwards.

If Fire OS restarts VoiceInputBridge while you grant permission, the app verifies the saved APK again and continues without downloading it twice. If you decline access, reboot the TV or return after 10 minutes, select **Check for updates** again when ready.

This method needs no computer or ADB. Before opening the installer, VoiceInputBridge checks the download size, SHA-256 digest, package ID, version, Android compatibility and signing certificate. Updating in place preserves keys and settings.

### From a computer

If your version has no **Check for updates** button, update once from Linux or Windows. You can also use this method if Fire TV blocks the installer.

**Desktop installer.** Download the latest installer to the same folder. Keep the existing `VoiceInputBridge.local/` directory. Enable ADB Debugging, check the device address and choose **Update only**. Leave the key blank.

**Manual update.** Download the new signed APK as `VoiceInputBridge.apk` and [connect from Linux or Windows](#connect). In the same terminal, run only the following update commands. The `-r` flag keeps your API keys and settings.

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

[Desktop installer](docs/installer.md) · [Setup and recovery](docs/setup.md) · [Privacy](docs/privacy.md) · [Build and test](docs/build.md)

© Murr · [https://github.com/vtstv](https://github.com/vtstv)
