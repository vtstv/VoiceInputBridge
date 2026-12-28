// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge;

import android.content.*;
import android.content.pm.PackageManager;
import android.media.*;
import android.os.*;
import android.speech.RecognizerIntent;
import android.view.*;
import android.widget.*;
import java.util.*;

public class Listen extends Page {
  TextView title, detail;
  Button main;
  final Cloud cloud = new Cloud();
  volatile boolean closed;
  Capture capture = new Capture();
  boolean busy, automatic, autoStartPending;
  String key = "", result;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    ComponentName caller = getCallingActivity();
    automatic =
        RecognizerIntent.ACTION_RECOGNIZE_SPEECH.equals(getIntent().getAction())
            && caller != null
            && "org.liskovsoft.androidtv.rukeyboard".equals(caller.getPackageName())
            && "com.liskovsoft.leankeyboard.addons.voice.RecognizerIntentActivity"
                .equals(caller.getClassName());
    if (automatic) getWindow().addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
    getWindow()
        .setLayout(
            (int) (getResources().getDisplayMetrics().widthPixels * 0.8),
            WindowManager.LayoutParams.WRAP_CONTENT);
    setFinishOnTouchOutside(false);
    text("VoiceInputBridge", 14, MINT);
    title = text("Voice input   /   " + Language.label(language()), 28, WHITE);
    detail =
        text(
            "Start, then hold the Alexa button and speak. Release to send up to 12 seconds to "
                + provider()
                + ". Alexa may also process your voice.",
            18,
            GREY);
    LinearLayout actions = row();
    main = button(actions, "Start with " + provider(), v -> go());
    button(actions, "Cancel", v -> finish());
    footer();
    main.requestFocus();
    try {
      key = vault(null);
    } catch (Exception e) {
      key = "";
    }
    if (key.isEmpty()) {
      detail.setText("Open VoiceInputBridge and save a " + provider() + " API key first.");
      main.setText("Open settings");
    } else if (automatic && b == null) autoStartPending = true;
  }

  protected void onResume() {
    super.onResume();
    if (autoStartPending && !closed) {
      autoStartPending = false;
      android.util.Log.i("VoiceInputBridge", "LeanKey auto-start");
      go();
    }
  }

  void returnText(String text) {
    setResult(
        RESULT_OK,
        new Intent()
            .putStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS, new ArrayList<>(Collections.singletonList(text)))
            .putExtra(RecognizerIntent.EXTRA_CONFIDENCE_SCORES, new float[] {-1f}));
    if (automatic) android.util.Log.i("VoiceInputBridge", "Returning transcript to LeanKey");
    finish();
  }

  void go() {
    if (closed || isFinishing()) return;
    if (busy) {
      capture.finishAudio = true;
      return;
    }
    if (key.isEmpty()) {
      startActivity(new Intent(this, Home.class));
      finish();
      return;
    }
    if (result != null) {
      returnText(result);
      return;
    }
    if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
        != PackageManager.PERMISSION_GRANTED) {
      requestPermissions(new String[] {android.Manifest.permission.RECORD_AUDIO}, 10);
      return;
    }
    busy = true;
    capture.finishAudio = false;
    title.setText("Hold Alexa and speak");
    detail.setText("Waiting for remote audio… Release the button to send to " + provider() + ".");
    main.setText("Finish and send");
    if (automatic)
      detail.setText(
          "Release Alexa to send up to 12 seconds to "
              + provider()
              + " and insert text automatically. Alexa may also process audio.");
    new Thread(this::runTest).start();
  }

  public void onRequestPermissionsResult(int r, String[] p, int[] a) {
    if (a.length > 0 && a[0] == 0) go();
    else detail.setText("Microphone permission is required.");
  }

  void post(Runnable action) {
    runOnUiThread(
        () -> {
          if (!closed) action.run();
        });
  }

  void fail(String s) {
    post(
        () -> {
          busy = false;
          title.setText("Try again");
          detail.setText(s);
          main.setText("Start with " + provider());
        });
  }

  void runTest() {
    if (closed) return;
    byte[] audio;
    try {
      audio = capture.read(() -> post(() -> title.setText("Listening…")));
    } catch (IllegalStateException e) {
      fail(e.getMessage());
      return;
    }
    if (audio == null || closed) return;
    android.util.Log.i("VoiceInputBridge", "Audio captured. Sending to " + provider());
    post(
        () -> {
          title.setText("Transcribing…");
          detail.setText(provider() + "   /   " + Language.label(language()));
          main.setText("Please wait");
        });
    try {
      String phrase = cloud.transcribe(google, key, audio, language(), Models.selected(prefs, google));
      if (phrase.isEmpty()) {
        fail("No speech detected.");
        return;
      }
      post(
          () -> {
            busy = false;
            if (automatic) {
              main.setEnabled(false);
              returnText(phrase);
              return;
            }
            result = phrase;
            title.setText("Check your text");
            detail.setText(phrase);
            main.setText("Use text");
            main.requestFocus();
          });
    } catch (Exception e) {
      String msg = e.getMessage();
      String status =
          msg != null && msg.matches("HTTP [0-9]{3}") ? msg : "Connection or response error";
      fail(provider() + "   /   " + status + ". Check your network, API key and quota.");
    } finally {
      Arrays.fill(audio, (byte) 0);
    }
  }

  void close() {
    if (!closed) {
      closed = true;
      capture.closed = true;
      cloud.cancel();
    }
  }

  public void finish() {
    close();
    super.finish();
  }

  protected void onDestroy() {
    close();
    super.onDestroy();
  }
}
