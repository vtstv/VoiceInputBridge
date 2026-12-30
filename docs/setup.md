# Setup and troubleshooting

1. On Fire TV, open **Settings → My Fire TV → Developer Options** and enable **ADB Debugging**. If Developer Options is hidden, open **About** and press Select on the device name seven times.
2. Run the Windows or Linux installer from [Releases](https://github.com/vtstv/VoiceInputBridge/releases/latest).
3. Click **Find Fire TV** (or enter the IP from **About → Network**), select **Install and configure**, optionally enter your GroqCloud or Gemini API key, and press **Continue**.
4. Confirm the connection prompt and pairing code on the TV.
5. Open **VoiceInputBridge** on Fire TV, choose your dictation language, and turn off **ADB Debugging**.

## Usage

Open any safe empty text field (passwords, PIN, OTP, cards, API keys, system windows, and Alexa remain excluded). When **`VIB · Ready`** appears, hold the **Alexa** button on the remote, speak, and release.

**Always ready** is enabled by default and can be toggled on the main screen of **VoiceInputBridge**.

## Accessibility with ADB

To check whether Smart Return is bound:

```sh
adb shell dumpsys accessibility
```

Look for `com.vtstv.voiceinputbridge/.SmartReturn` under **Enabled services** and `VoiceInputBridge` under **Bound services**.

## Common issues

- **No `VIB · Ready` chip:** check that **Always ready** is `On`, **Smart Return** is enabled in Accessibility, and the focused field is empty and not a password/OTP/card field.
- **No speech detected:** wait for the ready indicator before speaking, and hold the Alexa button while talking.
- **HTTP 401 / 403 / 429:** verify the API key, provider choice, and quota.
- **App did not update from GitHub:** enable **Install unknown apps** for VoiceInputBridge when prompted, or run the desktop installer with **Update only**.

## Restore or uninstall

Run the desktop installer and select **Uninstall**, or remove the app on Fire TV under **Settings → Applications → Manage Installed Applications → VoiceInputBridge**.
