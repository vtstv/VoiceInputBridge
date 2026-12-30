# VoiceInputBridge

Voice dictation in Russian, English, German and other languages using the Alexa Voice Remote on Fire TV.

[Download for Windows](https://github.com/vtstv/VoiceInputBridge/releases/latest/download/VoiceInputBridge-Setup-Windows.exe) · [Download for Linux](https://github.com/vtstv/VoiceInputBridge/releases/latest/download/VoiceInputBridge-Setup-Linux) · [APK and releases](https://github.com/vtstv/VoiceInputBridge/releases)

> The current public installers (1.13.0) use LeanKey. Amazon mode requires a newer build.

![VoiceInputBridge on Fire TV](docs/images/fire-tv.png)

## Install

Requirements: Fire TV with Android-based Fire OS (Android 11/API 30 or later, not Vega OS), an Alexa Voice Remote, a computer on the same network and a free or paid [GroqCloud](https://console.groq.com/keys) or [Gemini](https://aistudio.google.com/apikey) API key.

1. On Fire TV, open **Settings → My Fire TV → Developer Options** and enable **ADB Debugging**. If the menu is missing, open **About** and press Select on the device name seven times.
2. Run the Windows or Linux installer. On Linux, allow execution of the downloaded file. Choose **Get Platform Tools** if ADB is missing, extract the download and select the adb executable.
3. Choose **Find Fire TV** or enter the IP from **About → Network**. Select **Install and configure**. If LeanKey is missing, choose **Get LeanKey** and select its APK. In 1.14.1+, **Use Amazon keyboard (beta)** skips LeanKey.
4. Choose GroqCloud or Gemini, optionally enter your API key, then select **Continue**. Confirm the connection and, if transferring a key, the matching code on the TV.
5. Open VoiceInputBridge on the TV. Select your dictation language and enter an API key if you skipped it.

## Dictate

| Keyboard | How to use |
| --- | --- |
| LeanKey | Open a text field, select its microphone, wait for **Mic ready**, then hold Alexa, speak and release. |
| Amazon (beta) | Open VoiceInputBridge and enable **Always ready** or **Start auto mode · 10 min**. Open an empty Filmix or SmartTube Beta search field, wait for **Ready**, then hold Alexa, speak and release. |

**Always ready** requires 1.15.0+ and is off by default. Amazon mode is limited to tested search fields. Audio goes to your chosen provider; Alexa may also process it. [Privacy](docs/privacy.md)

SmartTube Beta's native microphone can also use [quick search](docs/setup.md#smarttube-native-microphone) (1.16.0+), after a one-time confirmation.

After setup, turn off ADB Debugging. The computer is no longer needed.

## Update

On Fire TV, select **Check for updates**. Or download the new installer and choose **Update only** to keep your keys and settings.

[Setup and troubleshooting](docs/setup.md) · [Desktop installer and removal](docs/installer.md) · [Manual ADB setup](docs/manual.md) · [Build from source](docs/build.md)

© Murr · [GitHub](https://github.com/vtstv)
