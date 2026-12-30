# Setup and recovery

## Navigate with the remote

Use Up and Down to move through settings on the left. Press Select to open a list and Back to cancel. Right moves to the voice test and LeanKey field.

1. Choose **Provider**, then open **API key** to save or replace a key. Press Back to close the keyboard before choosing **Save key**.
2. Open **Model** to select a model or choose **Refresh models**. Set **Dictation language** and **Insertion**.
3. Choose **Test voice** to review a transcript. To test automatic insertion, select the **LeanKey** field and use the keyboard microphone.

## Connect

Use [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools) on a trusted local network. In Fire TV settings, open **My Fire TV → Developer Options** and enable **ADB Debugging**. If hidden, open **About** and press Select on the device name seven times. Find the IP under **About → Network**.

Replace `TV_IP` with that address. Approve the connection prompt on the TV.

```sh
adb connect TV_IP:5555
adb devices
```

The commands in this guide assume one connected device. With several, use `adb -s TV_IP:5555` before each device command. [Install VoiceInputBridge](manual.md#install) before selecting its service.

## Amazon keyboard (beta)

This is the alternative to the LeanKey microphone workflow. Select the stock Amazon keyboard, enable VoiceInputBridge Smart Return and grant microphone access. Open VoiceInputBridge and confirm a ten-minute session or enable **Always ready** (1.15.0+). The settings window closes after confirmation; this is intentional. Focus an empty search field in Filmix or SmartTube Beta and wait for the **Ready** indicator before holding Alexa. Reopening VoiceInputBridge ends a temporary session. Always ready stores the preference across restarts until turned off, pauses when LeanKey is selected, and only arms inside supported fields. Fire OS may disable the accessibility service if you force-stop VoiceInputBridge. In that case, re-enable Smart Return; the saved Always ready setting is retained. Alexa can still insert a result first; the beta mode will not overwrite a changed field. If there is no Ready indicator or the field is incompatible, return to LeanKey.

[Privacy and data flow](privacy.md) describes the recording trigger and limitations.

## SmartTube native microphone

In SmartTube Beta, open **Settings > Search > Voice search engine** and choose **External 1**. SmartTube requires its own microphone permission to be disabled for this mode. This is separate from the VoiceInputBridge microphone permission, which must remain enabled.

Select SmartTube's microphone icon next to the search field. It should open VoiceInputBridge. Select **Start**, wait for **Mic ready**, hold Alexa while speaking, then release. If Alexa opens Amazon search, press Back once to return to the recognition dialog. Then select **Use text** to return the transcript to SmartTube. This complete flow was verified on Fire TV with SmartTube Beta 33.07 and VoiceInputBridge 1.15.0. If the unsupported-device message returns, check that **External 1** is still selected. To undo the change, select **System (preferred)** in SmartTube.

In 1.16.0+, the first native SmartTube microphone request offers **Enable quick search**. Confirm once to use the quick flow by default: select the icon, wait for **Mic ready**, hold Alexa, then release. VoiceInputBridge returns the transcript to the original search request and can close a detected Amazon voice-search results window once. The manual flow remains available through the SmartTube toggle on VoiceInputBridge's home screen. Quick search requires Smart Return, microphone permission and a configured provider; when these are unavailable, the dialog remains manual. Quick search does not enable recording for other apps or ordinary keyboard fields. The automatic return and one-shot Back were verified on Fire TV with SmartTube Beta 33.07.

## LeanKey permissions

These steps apply to LeanKey 6.1.23, package `org.liskovsoft.androidtv.rukeyboard`. Check the active keyboard and its current grants. Save the output for rollback.

```sh
adb shell settings get secure default_input_method
adb shell "dumpsys package org.liskovsoft.androidtv.rukeyboard | grep -E 'versionName|RECORD_AUDIO|EXTERNAL_STORAGE'"
```

This version checks microphone and shared storage permissions before starting dictation. If you trust the keyboard, grant only the missing permissions below. Storage access applies to LeanKey and is subject to Fire OS restrictions. VoiceInputBridge uses microphone, internet and foreground service permissions.

```sh
adb shell pm grant org.liskovsoft.androidtv.rukeyboard android.permission.RECORD_AUDIO
adb shell pm grant org.liskovsoft.androidtv.rukeyboard android.permission.READ_EXTERNAL_STORAGE
adb shell pm grant org.liskovsoft.androidtv.rukeyboard android.permission.WRITE_EXTERNAL_STORAGE
```

Run the check again. Look for `granted=true` on all three lines. If Fire OS refuses a grant, check the installed version and package name before continuing.

## Dictation language

Open **VoiceInputBridge → Dictation language**. Use Up or Down to move one row, Left or Right to jump five rows, and Select to save. Back cancels. Language names follow the interface language. Russian is the default for dictation. The interface starts in English. Select **Interface language** at the bottom left to change the menus, prompts and notifications without changing recognition.

- Choose a specific language for short searches. **Auto-detect** lets the provider identify the language for each recording.
- Both providers offer Czech, Dutch, English, French, German, Greek, Hungarian, Italian, Polish, Portuguese, Romanian, Russian, Spanish, Swedish, Turkish and Ukrainian.
- A saved language outside this list falls back to **Auto-detect**.
- The setting controls transcription. It does not translate speech, switch keyboard layouts or change Alexa.

## Verify automatic insertion

After [selecting the service](manual.md#install), check the setting.

```sh
adb shell settings get secure voice_recognition_service
```

Expected value: `com.vtstv.voiceinputbridge/.Dictation`. Open the test field and dictate through LeanKey. If Alexa hides the keyboard, try Two-step insertion. LeanKey may also trigger the field's default action, such as Search.

## Smart Return

Universal Smart Return works when LeanKey starts recognition and Android exposes a focused, editable field. Alexa can still process the button press and show Amazon search briefly.

1. Enable **VoiceInputBridge Smart Return** under Accessibility. If Fire OS has no service picker, use the ADB steps below.
2. In VoiceInputBridge, choose **Insertion → Universal Smart Return**.
3. Focus the field, select the LeanKey microphone and wait for **Mic ready**. Hold Alexa while speaking, then release. Wait for insertion without navigating.

| Field tested on Fire TV | Result |
| --- | --- |
| Filmix search | Replaced the previous query after returning from Amazon. |
| SmartTube Beta main search | Inserted the query. The channel filter did not start recognition in testing. |
| VoiceInputBridge test field | Inserted the transcript. |

With Smart Return connected, **Mic ready** shows the seconds left to start speaking. The indicator turns amber for the last 10 seconds and disappears when audio arrives. Without accessibility access, a brief message signals readiness. If the 60-second wait expires, select the keyboard microphone again. Recordings are limited to 12 seconds.

After transcription the service can request Back once, either when Alexa still has focus after two seconds or at least 550 ms after detecting Amazon search. It waits up to 40 seconds for the original field. The microphone is already released during this wait. Filmix uses its dedicated search field ID. Elsewhere the original app, window, focused node, class, ID and text must match. Text is inserted at the original cursor or replaces a selection. The receiving app controls search submission.

If the field rejects direct editing or its selection is unavailable, a prompt offers one retry. Press the LeanKey microphone in the same unchanged field within 45 seconds without pressing Alexa. A different field or an expired retry discards the phrase. When the original field cannot be verified, automatic insertion stops. Choose Two-step manually for incompatible fields.

Password fields, known non-text inputs and some sensitive labels are excluded. Custom editors may omit metadata or recreate their nodes. A successful session uses the same five-minute foreground timer as Two-step.

### Accessibility with ADB

Save both original values. Accessibility grants broad screen access. Review [privacy](privacy.md) before enabling it.

```sh
adb shell settings get secure enabled_accessibility_services
adb shell settings get secure accessibility_enabled
```

If the first value is empty or `null`, set it to `com.vtstv.voiceinputbridge/.SmartReturn`. Otherwise replace `EXISTING_LIST` below with the complete original value. Keep every other service in the list. Skip the first command if Smart Return is already listed.

```sh
adb shell settings put secure enabled_accessibility_services EXISTING_LIST:com.vtstv.voiceinputbridge/.SmartReturn
adb shell settings put secure accessibility_enabled 1
adb shell settings get secure enabled_accessibility_services
```

To turn off automation, choose **Automatic**. To revoke access, disable the service in Accessibility or read the current list again and remove only the Smart Return entry and its separator. Write the remaining list with `adb shell settings put secure enabled_accessibility_services REMAINING_LIST`. If no entries remain, restore the original empty value with `adb shell "settings put secure enabled_accessibility_services ''"` or use `adb shell settings delete secure enabled_accessibility_services` for an original `null`. Restore `accessibility_enabled` to 0 only if it was previously 0 and no other service needs it.

## Two-step insertion

Use this mode when Alexa opens Amazon search and the original app loses keyboard focus.

1. Open VoiceInputBridge and choose **Insertion → Two-step**. The setting applies to all LeanKey fields.
2. Select the LeanKey microphone and dictate with Alexa as usual. The first request holds the transcript instead of inserting it.
3. Return to the app and focus the intended field. Press only the LeanKey microphone within 45 seconds. The next request receives the held text once, without recording or sending audio again.

During Two-step dictation the app requests a foreground notification. After successful recognition the service stays ready for up to five minutes. This timer does not extend the 45-second insertion window. The microphone is released before upload. A new dictation starts a new timer. Switching to Automatic stops foreground mode. There is no boot receiver.

The app cannot identify the original field. Check the destination before pressing the microphone again. LeanKey may submit the search automatically. If the time expires or Android closes VoiceInputBridge, the next tap starts a new recording. Switch back to **Automatic** to clear the pending phrase and restore direct insertion. Test voice stays manual.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| Missing launcher tile | Look under **TV Apps** or run `adb shell am start -n com.vtstv.voiceinputbridge/.Home`. |
| LeanKey opens a separate voice dialog after an update | Open VoiceInputBridge once, return to the search field and select the LeanKey microphone again. With Smart Return enabled, the countdown should appear above the keyboard. |
| Black screen after selecting the microphone | Use **Check permissions** in the installer or check microphone access for both apps and both LeanKey storage grants. Its permissions screen crashed on the tested build when access was missing. |
| Only Alexa opens | Select the keyboard microphone first. The remote button alone still invokes Alexa. |
| Test voice works but the field stays empty | Verify the service setting and the active keyboard. A separate recognition window lost the original field on the tested device. |
| Another app cannot dictate | Its own speech client may be incompatible. Restore the previous service below. |
| No audio | Check VoiceInputBridge microphone access. Hold Alexa for at least one second while speaking. |
| Recognizer error 9 | Check microphone permission for both apps. Fire OS may also reject a background request after the five-minute window. Open VoiceInputBridge and return to the search field before retrying. |
| HTTP 401 or 403 | Check the selected provider, key and account access. |
| HTTP 429 | Check the provider's rate and quota limits before retrying. |
| Update signature mismatch | Use an APK signed with the original key. Uninstalling clears saved keys. |

For a local diagnostic log, run `adb logcat -s VoiceInputBridge:I`. A successful service request shows `LeanKey service ready`, `HTTP 200` and `Service delivered result` in Automatic mode. For Smart Return, look for `Smart Return set text accepted`. In Two-step mode, look for `Two-step result ready` after dictation and `Two-step result returned` after the second press. Confirm the text in the field as well.

## Restore or uninstall

If you enabled Smart Return, [revoke its accessibility access](#accessibility-with-adb) first.

Restore the value saved before setup. Choose **one** command.

| Original output | Command |
| --- | --- |
| Empty line | `adb shell "settings put secure voice_recognition_service ''"` |
| Literal `null` | `adb shell settings delete secure voice_recognition_service` |
| A component name | `adb shell settings put secure voice_recognition_service ORIGINAL_COMPONENT` |

Replace `ORIGINAL_COMPONENT` with the saved name. Verify the setting again. If you granted permissions solely for this setup, you can reverse those specific grant commands by replacing `pm grant` with `pm revoke`. This may interrupt the keyboard.

To remove the app and its saved keys, run `adb uninstall com.vtstv.voiceinputbridge`. Disconnect with `adb disconnect TV_IP:5555` and turn off ADB debugging if you enabled it just for setup.
