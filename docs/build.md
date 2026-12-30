# Build and test

Use Windows PowerShell 5.1 or PowerShell 7, JDK 17 and Android SDK Command-line Tools. Set `JAVA_HOME` to the JDK directory and `ANDROID_HOME` to the SDK directory.

```powershell
sdkmanager.bat "platforms;android-34" "build-tools;34.0.0"
./build.ps1
```

The script compiles Java, runs WAV, language selection, single-use transcript, field safety and manual update checks, generates the TV banner from the application label, packages the app, verifies the signature and checks ZIP alignment. It writes `build/VoiceInputBridge.apk` and `build/VoiceInputBridge.apk.sha256`. No provider key is needed to build. The minimum runtime is Android 11 (API 30).

## Signing

### Maintainer release

Double-click **release.cmd** or run `.\build.ps1 -Release` from PowerShell. The script runs tests, builds, aligns and signs the APK, checks the certificate and writes the APK and SHA-256 file to `release/<version>/`. Increase both manifest version fields for each update. Keep the matching source ZIP alongside the signed APK. Git ignores the entire release directory.

After a successful signed APK build, the script keeps the three highest numeric versions under `release/`, including their installers and source archives. Debug builds and failed signing checks leave existing releases untouched. Move any historical builds you want to keep outside `release/` before building. Cleanup skips links and folders with unexpected contents. Rebuilding a version outside the top three skips pruning to preserve the new output.

By default, the local release key lives in `../.secrets/VoiceInputBridge/release.p12` under alias `voiceinputbridge`. The adjacent `password.dpapi` is encrypted for the Windows user on the original machine. Keep both files outside Git. To use an existing private directory for a build, pass `-ReleaseKeyDirectory PATH` with `-Release`. This does not change the backup script location. Release mode stops on missing credentials or an unexpected signer. The public certificate SHA-256 is `667e96c2e15e69674f06acef44c16c208f9048341535cabe3a09b4c0b51fd523`.

### Offline backup

Before reinstalling Windows or moving computers, make a portable backup. Use a secure removable drive and a new filename. Choose a long unique password at the prompt and keep it in a separate password manager. Compare the displayed certificate fingerprint with the one above, ignoring case and colons.

```powershell
.\backup-key.ps1 -Destination E:\VoiceInputBridge-backup.p12
```

To restore on another Windows machine, create a private `..\.secrets\VoiceInputBridge` folder accessible only to your account. Copy the backup there as `release.p12` without overwriting an existing key. Run the following in the repository and confirm the signer check passes.

```powershell
Read-Host 'Backup password' -AsSecureString | ConvertFrom-SecureString | Set-Content ..\.secrets\VoiceInputBridge\password.dpapi -Encoding ascii
.\build.ps1 -Release
```

### Development and independent builds

Local builds use a generated debug key in `build/debug.p12`. The random password is protected by Windows DPAPI. A clean checkout generates a different key. Use debug builds only for local testing. Switching from a debug build to a differently signed release with the same package ID requires removing the test installation and setting it up again. For distribution, use a private signing key outside the repository. The signer prompts for its password.

```powershell
./build.ps1 -KeyStore C:\private\release.jks -KeyAlias release
```

Keep the signing key for future updates. Android rejects in-place updates signed with a different key. Before publishing, verify that the signed APK installs over the previous release, then attach the APK and checksum to the matching GitHub release. Never publish a keystore.

## Device checks

1. Follow [setup](setup.md). Choose a language and test a short phrase using **Test voice** and confirm the transcript.
2. Select the LeanKey microphone in a text field. Hold Alexa, speak and release. Confirm automatic insertion without opening a second window.
3. Try another field in a separate app. Verify the provider and language after relaunch. Repeat with Auto-detect.
4. Check the no-audio timeout and an invalid key. Neither should insert text.
5. Select Two-step, dictate and press the keyboard microphone again. Check insertion and repeat after 45 seconds to verify expiry.
6. On a test device, restore the previous service and verify its value.

The [Windows workflow](../.github/workflows/build.yml) runs the local build checks. Voice capture, provider responses and keyboard insertion require hardware and a valid key.
