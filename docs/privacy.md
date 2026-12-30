# Privacy and data flow

**Local recovery** stores prior service selections and hashed installation markers in `VoiceInputBridge.local/recovery/`. It contains no API keys, raw TV identifiers, network addresses, transcripts, or recordings.

**Desktop setup** communicates over ADB on your local network. Optional API key transfer generates a short-lived in-memory RSA-3072 key pair on the TV, verified via matching code on both screens, and encrypted with RSA-OAEP (SHA-256) over a temporary ADB forward.

**Always ready and Smart Return** use optional accessibility access. Smart Return checks for a visible, empty, safe focused text field and an interactive, unlocked screen. Password, PIN, OTP, card, email, API key, system, launcher, and Alexa windows are excluded. Recorder metadata is monitored only while `VIB · Ready` can be shown. Alexa may independently process audio from the remote button press.

**No history is kept.** Audio stays in memory during the request, is sent directly over HTTPS to your chosen provider, and buffers are zeroed afterward. No recordings or transcripts are written to disk.

**Manual updates** contact the public GitHub Releases API only when you select **Check for updates**. Downloaded APKs are verified by size, SHA-256 digest, package name, version, and signing certificate before being handed to the system installer.

| Provider | Default model | Destination |
| --- | --- | --- |
| GroqCloud | `whisper-large-v3-turbo` | `api.groq.com` |
| Gemini | `gemini-3.1-flash-lite` | `generativelanguage.googleapis.com` |

Review [Groq data controls](https://console.groq.com/docs/your-data) and [Gemini API terms](https://ai.google.dev/gemini-api/terms) before use.
