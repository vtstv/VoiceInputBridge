// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge;

import com.vtstv.voiceinputbridge.accessibility.PendingText;
import com.vtstv.voiceinputbridge.audio.Capture;
import com.vtstv.voiceinputbridge.audio.MicTiming;
import com.vtstv.voiceinputbridge.cloud.Cloud;
import com.vtstv.voiceinputbridge.cloud.Language;
import com.vtstv.voiceinputbridge.cloud.Models;
import com.vtstv.voiceinputbridge.ui.MicIndicator;
import com.vtstv.voiceinputbridge.ui.Page;
import com.vtstv.voiceinputbridge.ui.Ui;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.*;
import android.os.*;
import android.speech.*;
import android.util.Log;
import android.widget.Toast;
import java.util.*;

public class Dictation extends RecognitionService {
  static final String TWO_STEP = "twoStep";
  private static final PendingText pending = new PendingText();
  private static final Handler timer = new Handler(Looper.getMainLooper());
  private static Dictation owner;
  private static final Runnable expire = pending::clear;
  private static final long KEEP_READY_MS = 5 * 60 * 1000L;
  private static int generation;

  public static void clearPending() {
    generation++;
    SmartReturn.abort();
    timer.removeCallbacks(expire);
    pending.clear();
    if (owner != null) {
      owner.cancel();
      owner.endWindow();
    }
  }

  private final Runnable timeout = this::endWindow;

  private void endWindow() {
    timer.removeCallbacks(timeout);
    if (owner == this) {
      stopForeground(STOP_FOREGROUND_REMOVE);
      Log.i("VoiceInputBridge", "Foreground window ended");
      owner = null;
    }
  }

  private void window(String message, long duration) {
    String id = "two_step";
    getSystemService(NotificationManager.class)
        .createNotificationChannel(
            new NotificationChannel(id, Ui.localized(this).getString(R.string.dictation), NotificationManager.IMPORTANCE_LOW));
    startForeground(
        14,
        new Notification.Builder(this, id)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("VoiceInputBridge")
            .setContentText(message)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build());
    owner = this;
    timer.removeCallbacks(timeout);
    timer.postDelayed(timeout, duration);
  }

  private final Handler ui = new Handler(Looper.getMainLooper());
  private Session current;
  private static final String LEAN = "org.liskovsoft.androidtv.rukeyboard";

  private static final class Session {
    final MicIndicator indicator = new MicIndicator();
    final Capture mic = new Capture();
    final Cloud cloud = new Cloud();
    final Callback client;
    boolean smart;
    final boolean staged;
    final int revision = generation;

    Session(Callback c, boolean staged) {
      client = c;
      this.staged = staged;
    }
  }

  private void cancel() {
    if (current != null) {
      SmartReturn.abort();
      current.indicator.hide();
      current.mic.closed = true;
      current.cloud.cancel();
      current = null;
      endWindow();
    }
  }

  private boolean sameCaller(Callback c) {
    try {
      return current != null && (c == null || c.getCallingUid() == current.client.getCallingUid());
    } catch (Exception e) {
      return false;
    }
  }

  protected void onCancel(Callback c) {
    if (sameCaller(c)) {
      cancel();
      SmartReturn.syncRemote();
    }
  }

  protected void onStopListening(Callback c) {
    if (sameCaller(c)) {
      current.indicator.hide();
      current.mic.finishAudio = true;
    }
  }

  public void onDestroy() {
    cancel();
    endWindow();
    super.onDestroy();
  }

  protected void onStartListening(Intent intent, Callback c) {
    try {
      if (c.getCallingUid() != getPackageManager().getPackageUid(LEAN, 0)) {
        c.error(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS);
        return;
      }
      SharedPreferences prefs = getSharedPreferences("settings", MODE_PRIVATE);
      boolean google = prefs.getBoolean("gemini", false);
      String provider = google ? "Gemini" : "GroqCloud";
      String key = Page.vault(prefs, provider, null);
      if (key.isEmpty()) {
        Toast.makeText(this, Ui.localized(this).getString(R.string.first, provider), Toast.LENGTH_LONG)
            .show();
        c.error(SpeechRecognizer.ERROR_CLIENT);
        return;
      }
      SmartReturn.stopRemote();
      cancel();
      boolean staged = prefs.getBoolean(TWO_STEP, false);
      boolean universal = prefs.getBoolean(SmartReturn.PREF, true);
      String retry = universal ? SmartReturn.takeRetry() : null;
      if (retry != null) {
        c.readyForSpeech(new Bundle());
        deliver(new Session(c, false), retry);
        return;
      }
      boolean smart = universal && SmartReturn.arm();
      if (universal && !smart) {
        Toast.makeText(
                this,
                Ui.localized(this).getString(R.string.unsupported),
                Toast.LENGTH_LONG)
            .show();
        c.error(SpeechRecognizer.ERROR_CLIENT);
        return;
      }
      Session s = new Session(c, staged || smart);
      s.smart = smart;
      current = s;
      if (smart) window(Ui.localized(this).getString(R.string.waiting_voice), MicTiming.SESSION_MS);
      else if (staged) {
        String saved = pending.take(SystemClock.elapsedRealtime());
        timer.removeCallbacks(expire);
        if (saved != null) {
          c.readyForSpeech(new Bundle());
          deliver(s, saved);
          Log.i("VoiceInputBridge", "Two-step result returned");
          return;
        }
        window(Ui.localized(this).getString(R.string.waiting_remote), MicTiming.SESSION_MS);
      }
      String language = Language.resolve(prefs.getString(Language.PREF, Language.DEFAULT));
      String model = Models.selected(prefs, google);
      new Thread(() -> listen(s, google, key, language, model)).start();
    } catch (Exception e) {
      cancel();
      try {
        c.error(SpeechRecognizer.ERROR_CLIENT);
      } catch (RemoteException ignored) {
      }
    }
  }

  private void listen(Session s, boolean google, String key, String language, String model) {
    try {
      byte[] wav =
          s.mic.read(
              start -> {
                try {
                  s.client.readyForSpeech(new Bundle());
                  ui.post(() -> {
                    if (current == s && !s.mic.closed && !s.mic.finishAudio) {
                      s.indicator.show(this, start, null);
                      Log.i("VoiceInputBridge", "LeanKey service ready");
                    }
                  });
                } catch (RemoteException e) {
                  s.mic.closed = true;
                  error(s, SpeechRecognizer.ERROR_CLIENT);
                }
              },
              () -> {
                ui.post(s.indicator::hide);
                try {
                  s.client.beginningOfSpeech();
                } catch (RemoteException e) {
                  s.mic.closed = true;
                  error(s, SpeechRecognizer.ERROR_CLIENT);
                }
              });
      if (wav == null || s.mic.closed) return;
      if (s.revision != generation) {
        Arrays.fill(wav, (byte) 0);
        error(s, SpeechRecognizer.ERROR_CLIENT);
        return;
      }
      s.client.endOfSpeech();
      if (s.smart) SmartReturn.dismissAlexa();
      String text;
      try {
        text = s.cloud.transcribe(google, key, wav, language, model);
      } finally {
        Arrays.fill(wav, (byte) 0);
      }
      if (text.isEmpty()) {
        error(s, SpeechRecognizer.ERROR_NO_MATCH);
        return;
      }
      ui.post(
          () -> {
            if (current != s) return;
            if (s.revision != generation) {
              error(s, SpeechRecognizer.ERROR_CLIENT);
              return;
            }
            if (s.smart) {
              current = null;
              window(Ui.localized(this).getString(R.string.ready), KEEP_READY_MS);
              try {
                s.client.results(new Bundle());
              } catch (RemoteException ignored) {
              }
              SmartReturn.complete(text);
              return;
            }
            if (s.staged) {
              current = null;
              window(Ui.localized(this).getString(R.string.two_ready), KEEP_READY_MS);
              pending.save(text, SystemClock.elapsedRealtime());
              timer.removeCallbacks(expire);
              timer.postDelayed(expire, PendingText.TTL_MS);
              Log.i("VoiceInputBridge", "Two-step result ready");
              Toast.makeText(
                      this,
                      Ui.localized(this).getString(R.string.return_field),
                      Toast.LENGTH_LONG)
                  .show();
              // LeanKey closes voice mode when no recognition list is present.
              try {
                s.client.results(new Bundle());
              } catch (RemoteException ignored) {
              }
              return;
            }
            try {
              deliver(s, text);
              Log.i("VoiceInputBridge", "Service delivered result");
            } catch (RemoteException ignored) {
            }
          });
    } catch (Capture.TimedOut e) {
      error(s, SpeechRecognizer.ERROR_SPEECH_TIMEOUT);
    } catch (Capture.Cancelled e) {
      error(s, SpeechRecognizer.ERROR_NO_MATCH);
    } catch (IllegalStateException e) {
      error(s, SpeechRecognizer.ERROR_AUDIO);
    } catch (Exception e) {
      error(s, SpeechRecognizer.ERROR_NETWORK);
    }
  }

  private void deliver(Session s, String text) throws RemoteException {
    current = null;
    Bundle b = new Bundle();
    b.putStringArrayList(
        SpeechRecognizer.RESULTS_RECOGNITION, new ArrayList<>(Collections.singletonList(text)));
    b.putFloatArray(SpeechRecognizer.CONFIDENCE_SCORES, new float[] {-1f});
    s.client.results(b);
    SmartReturn.syncRemote();
  }

  private void error(Session s, int code) {
    ui.post(
        () -> {
          if (current != s) return;
          s.indicator.hide();
          current = null;
          endWindow();
          SmartReturn.abort();
          Log.i("VoiceInputBridge", "Service error " + code);
          try {
            s.client.error(code);
          } catch (RemoteException ignored) {
          }
          SmartReturn.syncRemote();
        });
  }
}
