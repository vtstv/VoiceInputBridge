// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.accessibility;

import com.vtstv.voiceinputbridge.Listen;
import com.vtstv.voiceinputbridge.MicAccess;
import com.vtstv.voiceinputbridge.R;
import com.vtstv.voiceinputbridge.SmartReturn;
import com.vtstv.voiceinputbridge.audio.Capture;
import com.vtstv.voiceinputbridge.cloud.Cloud;
import com.vtstv.voiceinputbridge.cloud.Language;
import com.vtstv.voiceinputbridge.cloud.Models;
import com.vtstv.voiceinputbridge.ui.Page;
import com.vtstv.voiceinputbridge.ui.Ui;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.*;
import android.graphics.PixelFormat;
import android.media.*;
import android.os.*;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.*;
import android.view.accessibility.*;
import android.widget.TextView;
import java.util.Arrays;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/** Explicit opt-in; observe recorder metadata only while showing Ready in a supported field. */
public final class AmazonInput {
  public static final String PREF_ALWAYS = "amazonAutoAlways";
  private final SmartReturn service;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private long expires;
  private boolean quiet;
  private boolean scopeSet;
  private AudioManager.AudioRecordingCallback recordingCallback;
  private String captureApp;
  private int window = -1;
  private String app;
  private TextView chip;
  private Capture mic;
  private Cloud cloud;
  private volatile FutureTask<Boolean> pendingApproval;
  private volatile int generation;
  private String[] previousPackages;
  private int previousFlags;
  private int previousEventTypes;
  private boolean screenReceiverRegistered;
  private boolean missingPermission;
  private String waitingReason = "";

  private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
    @Override public void onReceive(Context context, Intent intent) {
      if (!monitoring()) return;
      if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
        ui.removeCallbacks(watch);
        if (mic == null) {
          disarmRecorder();
          hide();
        } else {
          cancelCapture();
        }
      } else if (Intent.ACTION_SCREEN_ON.equals(intent.getAction())) {
        ui.removeCallbacks(watch);
        ui.post(watch);
      }
    }
  };

  public AmazonInput(SmartReturn service) { this.service = service; }

  public static boolean supported(String pkg) {
    return FieldPolicy.remoteSupported(pkg);
  }

  public static boolean selected(Context c) {
    String ime = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
    return "com.amazon.tv.ime/.FireTVIME".equals(ime)
        || "com.amazon.tv.ime/com.amazon.tv.ime.FireTVIME".equals(ime);
  }

  public static boolean supportedIme(Context c) {
    return true;
  }

  private void windows(boolean enable) {
    AccessibilityServiceInfo info = service.getServiceInfo();
    if (info == null) {
      if (enable) throw new IllegalStateException("Accessibility unavailable");
      return;
    }
    int flag = AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
    if (enable) {
      if (scopeSet) return;
      previousFlags = info.flags;
      previousEventTypes = info.eventTypes;
      previousPackages = info.packageNames == null ? null : info.packageNames.clone();
      info.flags |= flag;
      info.eventTypes |= AccessibilityEvent.TYPE_WINDOWS_CHANGED
          | AccessibilityEvent.TYPE_VIEW_FOCUSED;
      // Observe window and focus transitions across apps so Always ready works in any
      // safe input field (passwords, OTP, cards and system windows remain excluded).
      info.packageNames = null;
    } else {
      if (!scopeSet) return;
      info.flags = previousFlags;
      info.eventTypes = previousEventTypes;
      info.packageNames = previousPackages;
    }
    service.setServiceInfo(info);
    scopeSet = enable;
  }

  private boolean permitted() {
    return service.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == 0;
  }
  private boolean interactive() {
    PowerManager power = service.getSystemService(PowerManager.class);
    android.app.KeyguardManager keys = service.getSystemService(android.app.KeyguardManager.class);
    return power != null && power.isInteractive() && (keys == null || !keys.isKeyguardLocked());
  }
  public boolean permanent() { return expires == RemoteMode.ALWAYS; }
  public boolean active() { return RemoteMode.active(expires, SystemClock.elapsedRealtime()); }
  public boolean awaitingPermission() { return missingPermission; }
  private boolean monitoring() { return active() || missingPermission; }

  public void watchMissingPermission() {
    if (missingPermission) return;
    stop();
    missingPermission = true;
    waitingReason = "";
    try {
      windows(true);
      if (!screenReceiverRegistered) {
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        service.registerReceiver(screenReceiver, filter);
        screenReceiverRegistered = true;
      }
      android.util.Log.i("VoiceInputBridge", "Microphone permission missing; watching input fields");
      if (interactive()) ui.post(watch);
    } catch (RuntimeException unavailable) {
      stop();
    }
  }

  public boolean start(boolean always) {
    if (!(always ? supportedIme(service) : selected(service)) || !permitted()) return false;
    if (active() && permanent() == always) return true;
    stop();
    expires = RemoteMode.deadline(SystemClock.elapsedRealtime(), always);
    waitingReason = "";
    try {
      windows(true);
      if (!screenReceiverRegistered) {
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        service.registerReceiver(screenReceiver, filter);
        screenReceiverRegistered = true;
      }
      android.util.Log.i("VoiceInputBridge", always ? "Amazon always mode started" : "Amazon session started");
      if (interactive()) ui.post(watch);
      if (!always) ui.postDelayed(this::stop, RemoteMode.TEMP_MS);
      return true;
    } catch (RuntimeException unavailable) {
      stop();
      return false;
    }
  }

  private boolean armRecorder() {
    if (recordingCallback != null) return quiet;
    AudioManager audio = service.getSystemService(AudioManager.class);
    if (audio == null || !audio.getActiveRecordingConfigurations().isEmpty()) return false;
    quiet = true;
    AudioManager.AudioRecordingCallback next = new AudioManager.AudioRecordingCallback() {
      @Override public void onRecordingConfigChanged(java.util.List<AudioRecordingConfiguration> configs) {
        if (recordingCallback != this) return;
        try { recordingChanged(configs); }
        catch (RuntimeException unavailable) {
          stop(); // Never keep a microphone session after an unexpected callback failure.
        }
      }
    };
    recordingCallback = next;
    try {
      audio.registerAudioRecordingCallback(next, ui);
      // Do not arm a recording that began before the indicator could be shown.
      if (!audio.getActiveRecordingConfigurations().isEmpty()) {
        disarmRecorder();
        return false;
      }
      return true;
    } catch (RuntimeException unavailable) {
      disarmRecorder();
      return false;
    }
  }

  public void pauseForQuick() {
    disarmRecorder();
    hide();
  }

  private void disarmRecorder() {
    AudioManager.AudioRecordingCallback old = recordingCallback;
    recordingCallback = null;
    quiet = false;
    if (old != null) {
      try { service.getSystemService(AudioManager.class).unregisterAudioRecordingCallback(old); }
      catch (RuntimeException unavailable) { /* Stale callbacks are ignored by identity. */ }
    }
  }

  public void onEvent(AccessibilityEvent e) {
    if (!monitoring() || !interactive()) return;
    int type = e.getEventType();
    if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        || type == AccessibilityEvent.TYPE_WINDOWS_CHANGED
        || type == AccessibilityEvent.TYPE_VIEW_FOCUSED) {
      ui.removeCallbacks(watch);
      ui.postDelayed(watch, 80);
    }
  }

  private void cancelCapture() {
    generation++;
    FutureTask<Boolean> approval = pendingApproval;
    pendingApproval = null;
    if (approval != null) approval.cancel(true);
    if (mic != null) mic.closed = true;
    if (cloud != null) cloud.cancel();
    mic = null;
    cloud = null;
    captureApp = null;
    hide();
    service.endRemoteRequest(null);
  }

  public void stop() {
    if (expires == 0 && !missingPermission) return;
    android.util.Log.i("VoiceInputBridge", "Amazon session ended");
    expires = 0;
    missingPermission = false;
    ui.removeCallbacksAndMessages(null);
    if (screenReceiverRegistered) {
      screenReceiverRegistered = false;
      try { service.unregisterReceiver(screenReceiver); }
      catch (IllegalArgumentException ignored) {}
    }
    disarmRecorder();
    cancelCapture();
    try { windows(false); }
    catch (RuntimeException disconnected) { /* Unbound service; never keep recording. */ }
  }

  private void hide() {
    window = -1;
    app = null;
    if (chip != null) {
      try { service.getSystemService(WindowManager.class).removeViewImmediate(chip); }
      catch (IllegalArgumentException detached) { /* Fire OS already removed the overlay. */ }
      chip = null;
    }
  }

  private boolean show(int message) {
    Context c = Ui.localized(service);
    if (chip == null) {
      TextView v = new TextView(c);
      v.setTextSize(15);
      v.setTextColor(Page.BG);
      v.setPadding(26,12,26,12);
      v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-2,-2,
          WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
          WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
          PixelFormat.TRANSLUCENT);
      lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
      lp.y = (int) (18 * c.getResources().getDisplayMetrics().density);
      try { service.getSystemService(WindowManager.class).addView(v, lp); }
      catch (RuntimeException unavailable) { return false; }
      chip = v;
    }
    chip.setBackgroundColor(message == R.string.remote_ready ? Page.MINT : 0xffffce89);
    chip.setText("VIB  ·  " + c.getString(message));
    return true;
  }

  private boolean keyboard() {
    boolean found = false;
    for (AccessibilityWindowInfo w : service.getWindows()) {
      if (w.getType() == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
        AccessibilityNodeInfo n = w.getRoot();
        if (n != null) {
          CharSequence pkg = n.getPackageName();
          found |= TextUtils.equals("com.amazon.tv.ime", pkg)
              || TextUtils.equals("org.liskovsoft.androidtv.rukeyboard", pkg);
          n.recycle();
        }
      }
      w.recycle();
    }
    return found;
  }

  // Log state transitions only; never log field content, package names, audio or credentials.
  private boolean waiting(String reason) {
    if (!reason.equals(waitingReason)) {
      waitingReason = reason;
      android.util.Log.i("VoiceInputBridge", "Amazon input waiting: " + reason);
    }
    return false;
  }

  private boolean ready() {
    if (!interactive()) return waiting("screen-inactive");
    if (!permanent() && !keyboard()) return waiting("keyboard-unavailable");
    AccessibilityNodeInfo root = service.getRootInActiveWindow();
    if (root == null) return waiting("active-window-unavailable");
    try {
      String pkg = String.valueOf(root.getPackageName());
      if (!supported(pkg)) return waiting("unsupported-window");
      int id = service.remoteField(root, pkg, -1, false);
      if (id < 0) return waiting("empty-focused-field-unavailable");
      boolean idle = armRecorder();
      if (!RemoteMode.mayArm(active(), true, interactive(), true, true, idle))
        return waiting("audio-busy");
      if (window != id || !pkg.equals(app) || chip == null) {
        if (!show(R.string.remote_ready)) return waiting("overlay-unavailable");
        waitingReason = "";
        android.util.Log.i("VoiceInputBridge", "Amazon input ready");
        window = id;
        app = pkg;
      }
      return true;
    } finally { root.recycle(); }
  }

  private boolean readyMissing() {
    if (!interactive()) return false;
    if (Listen.isForeground()) return false;
    AccessibilityNodeInfo root = service.getRootInActiveWindow();
    if (root == null) return false;
    try {
      String pkg = String.valueOf(root.getPackageName());
      if ("com.amazon.tv.settings.v2".equals(pkg) || !supported(pkg)) return false;
      int id = service.remoteField(root, pkg, -1, false);
      if (id < 0) return false;
      if (window != id || !pkg.equals(app) || chip == null) {
        if (!show(R.string.mic_missing_chip)) return false;
        window = id;
        app = pkg;
        if (MicAccess.mayPrompt(service)) {
          MicAccess.markPrompted(service);
          try {
            service.startActivity(new Intent(service, MicAccess.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
          } catch (RuntimeException ignored) {
            // Keep the amber overlay chip visible if launching the prompt is blocked.
          }
        }
      }
      return true;
    } finally {
      root.recycle();
    }
  }

  private final Runnable watch = new Runnable() {
    public void run() {
      if (missingPermission) {
        if (permitted()) {
          MicAccess.clearCooldown(service);
          start(true);
          return;
        }
        if (!interactive()) {
          hide();
          return;
        }
        try {
          if (!readyMissing()) hide();
        } catch (RuntimeException unavailable) {
          stop();
          return;
        }
        ui.postDelayed(this, 1500);
        return;
      }
      if (!active() || !(permanent() ? supportedIme(service) : selected(service)) || !permitted()) {
        stop();
        return;
      }
      if (!interactive()) {
        if (mic == null) { disarmRecorder(); hide(); }
        else cancelCapture();
        return;
      }
      try {
        if (mic == null) {
          if (!ready()) { disarmRecorder(); hide(); }
        } else if (leftCaptureContext()) {
          cancelCapture();
        }
      } catch (RuntimeException unavailable) {
        stop();
        return;
      }
      ui.postDelayed(this, 1500);
    }
  };

  private String activePackage() {
    AccessibilityNodeInfo root = service.getRootInActiveWindow();
    if (root == null) return null;
    try { return String.valueOf(root.getPackageName()); }
    finally { root.recycle(); }
  }

  private boolean inCaptureContext(String current) {
    // The launcher is permitted only for an observed Alexa search transition,
    // never for an ordinary home-screen visit.
    boolean transientAmazon = !"com.amazon.tv.launcher".equals(current) || service.remoteSearchActive();
    return RemoteMode.captureContext(captureApp, current, transientAmazon);
  }

  private boolean leftCaptureContext() {
    String current = activePackage();
    return current != null && !inCaptureContext(current);
  }

  private void recordingChanged(java.util.List<AudioRecordingConfiguration> configs) {
    boolean edge = quiet;
    quiet = configs.isEmpty();
    if (Listen.isForeground()) return;
    if (!edge || mic != null || window < 0 || chip == null || configs.size() != 1
        || !active() || !(permanent() ? supportedIme(service) : selected(service))
        || !permitted() || !interactive()) return;
    AudioRecordingConfiguration config = configs.get(0);
    int src = config.getClientAudioSource();
    int rate = config.getFormat().getSampleRate();
    if (src != MediaRecorder.AudioSource.VOICE_RECOGNITION || rate != 16000) {
      android.util.Log.i("VoiceInputBridge", "Amazon input ignored recorder: src=" + src + " rate=" + rate);
      return;
    }
    if ((!permanent() && !keyboard()) || !service.remoteField(app, window)) {
      android.util.Log.i("VoiceInputBridge", "Amazon input ignored: field-or-keyboard-lost");
      return;
    }
    captureApp = app;
    window = -1;
    app = null;
    disarmRecorder();
    if (!show(R.string.listening)) {
      cancelCapture();
      return;
    }
    final Capture session = mic = new Capture();
    final Cloud provider = cloud = new Cloud();
    final int id = ++generation;
    final long deadline = expires;
    new Thread(() -> run(id, deadline, session, provider)).start();
  }

  private void run(int id, long deadline, Capture session, Cloud provider) {
    String result = null;
    byte[] wav = null;
    try {
      wav = session.read(t -> {}, () -> {}, 2000);
      if (wav == null || generation != id || SystemClock.elapsedRealtime() >= deadline) return;
      SharedPreferences prefs = service.getSharedPreferences("settings", Context.MODE_PRIVATE);
      boolean google = prefs.getBoolean("gemini", false);
      String key = Page.vault(prefs, google ? "Gemini" : "GroqCloud", null);
      if (key.isEmpty() || generation != id
          || !(permanent() ? supportedIme(service) : selected(service)) || !permitted()) return;
      // The UI thread verifies the captured session still belongs to the original
      // app or the known Amazon transition before speech can leave the device.
      FutureTask<Boolean> allowed = new FutureTask<>(() ->
          generation == id && active()
              && (permanent() ? supportedIme(service) : selected(service))
              && permitted() && interactive()
              && inCaptureContext(activePackage())
              && show(R.string.remote_processing));
      pendingApproval = allowed;
      if (!ui.post(allowed) || !allowed.get(2, TimeUnit.SECONDS)
          || generation != id) return;
      pendingApproval = null;
      SmartReturn.dismissAlexa();
      result = provider.transcribe(google, key, wav,
          Language.resolve(prefs.getString(Language.PREF, Language.DEFAULT)), Models.selected(prefs, google));
    } catch (Exception failed) {
      // Do not log provider responses or transcripts.
    } finally {
      pendingApproval = null;
      if (wav != null) Arrays.fill(wav, (byte) 0);
      final String text = result;
      ui.post(() -> {
        if (generation != id) return;
        mic = null;
        cloud = null;
        captureApp = null;
        hide();
        service.endRemoteRequest(
            SystemClock.elapsedRealtime() < deadline
                && (permanent() ? supportedIme(service) : selected(service)) ? text : null);
      });
    }
  }
}
