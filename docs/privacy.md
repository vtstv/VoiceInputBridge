# Privacy and data flow

**Local recovery** stores the prior keyboard and service selections, change flags, names of newly granted LeanKey permissions and hashed installation markers. A hash of the Android identifier selects the file for each TV. The record contains no API keys, raw TV identifier, network address, transcripts or recordings. Keep the [recovery directory](installer.md#uninstall-and-recovery) private. It stays on the computer after setup so the wizard can undo changes after a restart.

**Desktop preferences** include the last TV IP, selected task, provider, Smart Return choice, valid file paths and language. These stay in [VoiceInputBridge.local](installer.md#discovery-and-local-settings) beside the installer. Do not distribute this folder. Discovery uses local multicast and keeps its candidate list in memory.

**Desktop setup** sends commands through ADB to the TV you select. Use a trusted computer and network. The optional key transfer uses a short-lived, in-memory RSA key pair on the TV. Compare the public key fingerprint shown on both devices before sending. The installer uses RSA-OAEP with SHA-256 over a temporary ADB forward. It does not write the provider key to disk, logs, the clipboard or command arguments. If you pasted a key, clear your own clipboard. The app asks before saving or replacing a key in its encrypted vault. Leaving the pairing screen cancels the session. Pairing expires after two minutes.

**Universal Smart Return** uses optional accessibility access. The service stays connected independently of the five-minute dictation timer. Window events are filtered to Amazon Launcher, Alexa and Filmix. On a LeanKey request it can inspect the active field in other apps too. The original field, selection and text are held in memory during the operation and any offered 45-second retry. The service can send Back once and edit the matching field. Screen contents are not uploaded or logged. Password and sensitive-field detection depends on app metadata. Avoid private information. [Disable access](setup.md#accessibility-with-adb) when no longer needed.

**Automatic dictation** starts when LeanKey calls the selected recognition service. The service checks the caller UID against the installed LeanKey package. A valid recording goes to one provider without a review step.

**Amazon keyboard (beta)** requires explicit consent: a temporary ten-minute session or **Always ready**. The latter is saved locally, off by default, and resumes when the accessibility service reconnects and the Amazon keyboard is selected. If Fire OS disables the accessibility service after a force-stop, the mode cannot run until Smart Return is re-enabled. Smart Return checks for a visible, empty, supported search field and an interactive, unlocked screen. Recorder metadata is monitored only while the Ready indicator can be shown. It is not proof of an Alexa button press; another matching recording can trigger capture. The selected provider receives audio after an eligible trigger if the original app or verified Amazon voice transition is still active. Alexa may independently process speech. No recording or transcript history is saved; changed fields are not overwritten. Reopening VoiceInputBridge stops temporary sessions; **Always ready · On (turn off)** stops the permanent mode and in-flight work. Switching to LeanKey suspends permanent readiness. Do not speak private information while Ready is visible. Outside this mode additional window monitoring is disabled.

**SmartTube quick search (1.16.0+)** is offered once, then saved only after confirmation. It accepts the Android recognition intent from the exact SmartTube Beta search activity. Selecting its microphone prepares the recording and displays Mic ready. The session checks the active dialog or known Alexa/Amazon voice-search transition before uploading. It ends on cancellation, screen lock, unrelated app, or timeout. When recognition succeeds, Smart Return may close a verified Amazon search result once; Android returns the transcript only to the original caller. Other recognition callers keep their existing behavior. Disable the option in VoiceInputBridge at any time. Alexa may independently process audio.

**Two-step** keeps one transcript in app memory for up to 45 seconds for the next LeanKey request. It is never copied to the clipboard. The next request may be from a different field or app. Changing insertion mode clears the pending text.

**Test voice** sends audio after you select Start and finish speaking. **Use text** confirms the transcript after upload. Cancelling after upload cannot recall the request.

**Manual updates** contact the public GitHub Releases API only when you select **Check for updates**. GitHub receives ordinary connection information including the public IP address. No API keys, transcripts, device identifiers or recordings are sent with the request. The app downloads the APK only after confirmation, checks its size, SHA-256 digest, package name, version and signing certificate, then offers it to the system installer using a temporary read grant. The APK stays in private cache until Android clears it or a later manual check removes files older than a day.

**Resuming an update.** Opening the installation permission screen saves a one-time record in private preferences with the version, size, digest, task ID, boot count and elapsed time. Returning to the same task within 10 minutes resumes verification locally, without another request to GitHub. Returning without permission discards the request. Permission to install apps is optional for dictation.

**Model discovery** sends an authenticated HTTPS request to the selected provider when its catalog is missing, expires or is refreshed manually. It sends no recording or transcript. The app stores model IDs, the selected ID and the last successful refresh time in private preferences. Catalog discovery does not test inference or check billing.

| Provider | Default model | Destination |
| --- | --- | --- |
| GroqCloud | `whisper-large-v3-turbo` | `api.groq.com` |
| Gemini | `gemini-3.1-flash-lite` | `generativelanguage.googleapis.com` |

- Capture waits up to 60 seconds for input and accepts up to 12 seconds of 16 kHz mono audio. A 700 ms gap in incoming samples ends capture.
- VoiceInputBridge keeps audio in memory, sends it over HTTPS and does not save audio files or a transcript history. The receiving app and keyboard control inserted text.
- The selected provider receives the audio and the selected language hint or an automatic detection request. There is no automatic failover. Alexa may process the same button press independently.
- Keys are encrypted with Android Keystore and stored in app-private preferences. Select a provider and confirm **API key → Remove key** to forget its local key. Revoke exposed keys with the provider.
- App logs contain status events and HTTP codes. Do not share full device logs, API keys or personal recordings in issues.

Review [Groq data controls](https://console.groq.com/docs/your-data) and [Gemini API terms](https://ai.google.dev/gemini-api/terms) before use.
