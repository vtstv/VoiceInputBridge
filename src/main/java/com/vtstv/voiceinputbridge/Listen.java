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
  final MicIndicator indicator = new MicIndicator();
  Capture capture = new Capture();
  boolean busy, automatic, autoStartPending, quickPending, quickActive;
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
    title = text(getString(R.string.voice_input) + "   /   " + Ui.language(this, language()), 28, WHITE);
    detail =
        text(
            getString(R.string.start_info, provider()),
            18,
            GREY);
    LinearLayout actions = row();
    main = button(actions, getString(R.string.start, provider()), v -> go());
    button(actions, getString(R.string.cancel), v -> finish());
    addCredits(row());
    main.requestFocus();
    try {
      key = vault(null);
    } catch (Exception e) {
      key = "";
    }
    if (key.isEmpty()) {
      detail.setText(getString(R.string.first, provider()));
      main.setText(getString(R.string.settings));
    } else if (automatic && b == null) autoStartPending = true;
    else if (b == null && quickCaller()) quickPending = true;
  }

  protected void onResume() {
    super.onResume();
    if (autoStartPending && !closed) {
      autoStartPending = false;
      android.util.Log.i("VoiceInputBridge", "LeanKey auto-start");
      go();
    }
  }

  private boolean quickCaller() {
    ComponentName caller = getCallingActivity();
    return caller != null && QuickSearchPolicy.caller(
        getIntent().getAction(), caller.getPackageName(), caller.getClassName());
  }

  boolean quickEnabled() {
    return quickCaller() && prefs.getBoolean(QuickSearchPolicy.PREF, false);
  }

  @Override public void onWindowFocusChanged(boolean focused) {
    super.onWindowFocusChanged(focused);
    if (focused && root != null) root.post(this::maybeQuick);
  }

  private void maybeQuick() {
    if (!quickPending || closed || busy || !hasWindowFocus() || isFinishing()) return;
    quickPending = false;
    if (!quickCaller() || key.isEmpty()
        || checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
        || !SmartReturn.connected()) return;
    if (!prefs.contains(QuickSearchPolicy.PREF)) {
      new android.app.AlertDialog.Builder(this).setTitle(R.string.quick_title)
          .setMessage(getString(R.string.quick_warning, provider()))
          .setNegativeButton(R.string.quick_manual, (d, i) ->
              prefs.edit().putBoolean(QuickSearchPolicy.PREF, false).apply())
          .setPositiveButton(R.string.quick_enable, (d, i) -> {
            prefs.edit().putBoolean(QuickSearchPolicy.PREF, true).apply();
            quickPending = true;
            root.post(this::maybeQuick);
          }).show();
      return;
    }
    if (!quickEnabled()) return;
    if (!SmartReturn.beginQuick(this)) return;
    quickActive = true;
    android.util.Log.i("VoiceInputBridge", "Quick search auto-start");
    go();
  }

  void quickFallback(String phrase) {
    quickActive = false;
    if (phrase == null || closed) return;
    busy = false;
    main.setEnabled(true);
    result = phrase;
    title.setText(getString(R.string.check_text));
    detail.setText(phrase);
    main.setText(getString(R.string.use));
    main.requestFocus();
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
      indicator.hide();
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
    title.setText(getString(R.string.mic_starting));
    detail.setText(getString(R.string.waiting, provider()));
    main.setText(getString(R.string.finish_send));
    if (automatic || quickActive)
      detail.setText(
          getString(R.string.release_audio, provider()));
    final boolean quick = quickActive;
    new Thread(() -> runTest(quick)).start();
  }

  public void onRequestPermissionsResult(int r, String[] p, int[] a) {
    if (a.length > 0 && a[0] == 0) go();
    else detail.setText(getString(R.string.permission));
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
          SmartReturn.endQuick(this);
          quickActive = false;
          title.setText(getString(R.string.retry));
          detail.setText(s);
          main.setText(getString(R.string.start, provider()));
        });
  }

  void runTest(boolean quick) {
    if (closed) return;
    byte[] audio;
    try {
      audio = capture.read(
          start -> post(() -> {
            if (!capture.finishAudio) indicator.show(this, start, title);
          }),
          () -> post(() -> {
            indicator.hide();
            title.setText(getString(R.string.listening));
          }));
    } catch (IllegalStateException e) {
      post(indicator::hide);
      fail(getString(e instanceof Capture.TimedOut ? R.string.mic_timeout
          : e instanceof Capture.Unclear ? R.string.unclear : R.string.mic));
      return;
    }
    if (audio == null) return;
    if (closed) { Arrays.fill(audio, (byte) 0); return; }
    if (quick) {
      java.util.concurrent.FutureTask<Boolean> allowed = new java.util.concurrent.FutureTask<>(
          () -> SmartReturn.mayUploadQuick(this));
      try {
        runOnUiThread(allowed);
        if (!allowed.get(2, java.util.concurrent.TimeUnit.SECONDS) || closed) {
          Arrays.fill(audio, (byte) 0);
          post(this::finish);
          return;
        }
      } catch (Exception unavailable) {
        Arrays.fill(audio, (byte) 0);
        post(this::finish);
        return;
      }
    }
    android.util.Log.i("VoiceInputBridge", "Audio captured. Sending to " + provider());
    post(
        () -> {
          title.setText(getString(R.string.transcribing));
          detail.setText(provider() + "   /   " + Ui.language(this, language()));
          main.setText(getString(R.string.wait));
        });
    try {
      String phrase = cloud.transcribe(google, key, audio, language(), Models.selected(prefs, google));
      if (phrase.isEmpty()) {
        fail(getString(R.string.silent));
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
            if (quick) {
              busy = true;
              main.setEnabled(false);
              SmartReturn.completeQuick(this, phrase);
              return;
            }
            result = phrase;
            title.setText(getString(R.string.check_text));
            detail.setText(phrase);
            main.setText(getString(R.string.use));
            main.requestFocus();
          });
    } catch (Exception e) {
      String msg = e.getMessage();
      String status =
          msg != null && msg.matches("HTTP [0-9]{3}") ? msg : getString(R.string.network);
      fail(provider() + "   /   " + status + ". " + getString(R.string.quota));
    } finally {
      Arrays.fill(audio, (byte) 0);
    }
  }

  void close() {
    if (!closed) {
      indicator.hide();
      closed = true;
      SmartReturn.endQuick(this);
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
