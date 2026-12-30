# Manual Fire TV setup

Choose [Linux](#linux) or [Windows](#windows) below. The installation commands are shared unless marked otherwise.

### Before you start

- Connect your computer and Fire TV to the same trusted network. VoiceInputBridge requires Android API level 30 or higher. No root required.
- On Fire TV, enable **Settings → My Fire TV → Developer Options → ADB Debugging**. Find the IP address under **About → Network**. [Missing Developer Options?](setup.md#connect)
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

**3. Select LeanKey and grant microphone access.** Only enable a trusted keyboard. Leave the original keyboard enabled. Check the [existing grants](setup.md#leankey-permissions) before changing them.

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

On the TV, select **Provider**, open **API key**, enter your key, select **Save key** and choose **Dictation language**. Select **Test voice → Start**, hold Alexa, speak, release and select **Use text**. Check the transcript. The provider receives audio and Alexa may also process it. [Privacy](privacy.md)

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

1. Choose **Automatic** and [remove only Smart Return from accessibility](setup.md#accessibility-with-adb). Preserve other services.
2. [Restore the original recognition service](setup.md#restore-or-uninstall) using the command for a component, blank line or `null`.
3. If you switched keyboards, replace `ORIGINAL_IME` in `adb shell ime set ORIGINAL_IME` with the original component. Verify it with `adb shell settings get secure default_input_method` before disabling or removing LeanKey.
4. To undo new grants, change `pm grant` to `pm revoke` only for permissions added in step 3. Removing microphone or storage access can stop dictation.
5. Optional removal with `adb uninstall com.vtstv.voiceinputbridge` deletes local keys and preferences. [Disconnect](#test-and-disconnect) when finished.

[Desktop installer](installer.md) · [Setup and recovery](setup.md) · [Privacy](privacy.md) · [Build and test](build.md)

© Murr · [https://github.com/vtstv](https://github.com/vtstv)
