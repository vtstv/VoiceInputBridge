# Manual ADB setup

Requirements: Fire TV with Fire OS (Android 11 / API 30 or later), a computer on the same network with Android Platform Tools (`adb`), and a [GroqCloud](https://console.groq.com/keys) or [Gemini](https://aistudio.google.com/apikey) API key.

On Fire TV, open **Settings → My Fire TV → Developer Options** and enable **ADB Debugging**. Note the IP address from **About → Network**.

## 1. Connect

```sh
adb connect <FIRE_TV_IP>:5555
```

Approve the debugging prompt on the TV.

## 2. Install VoiceInputBridge

```sh
adb -s <FIRE_TV_IP>:5555 install -r VoiceInputBridge-1.18.0.apk
```

## 3. Grant microphone permission

```sh
adb -s <FIRE_TV_IP>:5555 shell pm grant com.vtstv.voiceinputbridge android.permission.RECORD_AUDIO
```

## 4. Enable Smart Return accessibility service

Read the current value first so you do not overwrite other enabled accessibility services:

```sh
adb -s <FIRE_TV_IP>:5555 shell settings get secure enabled_accessibility_services
```

Append `com.vtstv.voiceinputbridge/.SmartReturn` separated by `:` (or set it alone if the output was `null` or empty), then enable accessibility:

```sh
adb -s <FIRE_TV_IP>:5555 shell settings put secure enabled_accessibility_services "<EXISTING>:com.vtstv.voiceinputbridge/.SmartReturn"
adb -s <FIRE_TV_IP>:5555 shell settings put secure accessibility_enabled 1
```

## 5. Configure on the TV

```sh
adb -s <FIRE_TV_IP>:5555 shell am start -n com.vtstv.voiceinputbridge/.Home
```

Choose your provider (**GroqCloud** or **Gemini**), add your API key, and select your dictation language. Turn off **ADB Debugging** when finished.

## Remove

```sh
adb -s <FIRE_TV_IP>:5555 uninstall com.vtstv.voiceinputbridge
```

Then remove `com.vtstv.voiceinputbridge/.SmartReturn` from `enabled_accessibility_services` if needed.
