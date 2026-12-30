// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.*;
import android.graphics.PixelFormat;
import android.media.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.accessibility.*;
import android.widget.TextView;

/** One explicit, time-limited Fire TV session. Recorder metadata is not proof of an Alexa press. */
final class AmazonInput extends AudioManager.AudioRecordingCallback {
  private final SmartReturn service;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private long expires;
  private boolean quiet;
  private int window = -1;
  private String app;
  private TextView chip;
  private Capture mic;
  private Cloud cloud;
  private volatile int generation;
  private String[] previousPackages;
  private int previousFlags;
  private String waitingReason = "";

  AmazonInput(SmartReturn service) { this.service = service; }

  static boolean supported(String pkg) {
    return FieldPolicy.remoteSupported(pkg);
  }

  static boolean selected(Context c) {
    String ime = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
    return "com.amazon.tv.ime/.FireTVIME".equals(ime)
        || "com.amazon.tv.ime/com.amazon.tv.ime.FireTVIME".equals(ime);
  }

  private void windows(boolean enable) {
    AccessibilityServiceInfo info = service.getServiceInfo();
    if (info == null) return;
    int flag = AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
    if (enable) {
      previousFlags = info.flags;
      previousPackages = info.packageNames == null ? null : info.packageNames.clone();
      info.flags |= flag;
      // Match the explicit lab session's IME and app event scope, while preserving
      // the normal LeanKey Smart Return subscriptions.
      info.packageNames = new String[] {
          "com.amazon.tv.launcher", "com.amazon.vizzini", "com.amazon.tv.ime",
          "com.filmix.tv", "org.smarttube.beta"
      };
    } else {
      info.flags = previousFlags;
      info.packageNames = previousPackages;
    }
    service.setServiceInfo(info);
  }

  boolean start() {
    if (!selected(service) || expires != 0
        || service.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != 0) return false;
    expires = SystemClock.elapsedRealtime() + 600000;
    waitingReason = "";
    try {
      windows(true);
      AudioManager audio = service.getSystemService(AudioManager.class);
      quiet = audio.getActiveRecordingConfigurations().isEmpty();
      audio.registerAudioRecordingCallback(this, ui);
      android.util.Log.i("VoiceInputBridge", "Amazon session started");
      ui.post(watch);
      ui.postDelayed(this::stop, 600000);
      return true;
    } catch (RuntimeException unavailable) {
      stop();
      return false;
    }
  }

  void stop() {
    if (expires == 0) return;
    android.util.Log.i("VoiceInputBridge", "Amazon session ended");
    expires = 0;
    generation++;
    ui.removeCallbacksAndMessages(null);
    if (mic != null) mic.closed = true;
    if (cloud != null) cloud.cancel();
    mic = null;
    cloud = null;
    hide();
    service.endRemoteRequest(null);
    try {
      service.getSystemService(AudioManager.class).unregisterAudioRecordingCallback(this);
      windows(false);
    } catch (RuntimeException disconnected) {
      // The service can be unbound during a session.
    }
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
          found |= n.getPackageName() != null
              && "com.amazon.tv.ime".contentEquals(n.getPackageName());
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
    if (!quiet) return waiting("audio-busy");
    if (!keyboard()) return waiting("keyboard-unavailable");
    AccessibilityNodeInfo root = service.getRootInActiveWindow();
    if (root == null) return waiting("active-window-unavailable");
    try {
      String pkg = String.valueOf(root.getPackageName());
      if (!supported(pkg)) return waiting("unsupported-window");
      int id = service.remoteField(root, pkg, -1, false);
      if (id < 0) return waiting("empty-focused-field-unavailable");
      if (window != id || !pkg.equals(app)) {
        if (!show(R.string.remote_ready)) return waiting("overlay-unavailable");
        waitingReason = "";
        android.util.Log.i("VoiceInputBridge", "Amazon input ready");
        window = id;
        app = pkg;
      }
      return true;
    } finally { root.recycle(); }
  }

  private final Runnable watch = new Runnable() {
    public void run() {
      if (SystemClock.elapsedRealtime() >= expires || !selected(service)) {
        stop();
        return;
      }
      try {
        if (mic == null && !ready()) hide();
      } catch (RuntimeException unavailable) {
        stop();
        return;
      }
      ui.postDelayed(this, 450);
    }
  };

  @Override public void onRecordingConfigChanged(java.util.List<AudioRecordingConfiguration> configs) {
    boolean edge = quiet;
    quiet = configs.isEmpty();
    if (!edge || mic != null || window < 0 || configs.size() != 1
        || SystemClock.elapsedRealtime() >= expires) return;
    AudioRecordingConfiguration config = configs.get(0);
    if (config.getClientAudioSource() != MediaRecorder.AudioSource.VOICE_RECOGNITION
        || config.getFormat().getSampleRate() != 16000 || !selected(service) || !keyboard()
        || !service.remoteField(app, window)) return;
    window = -1;
    app = null;
    show(R.string.listening);
    final Capture session = mic = new Capture();
    final Cloud provider = cloud = new Cloud();
    final int id = ++generation;
    final long deadline = expires;
    new Thread(() -> run(id, deadline, session, provider)).start();
  }

  private void run(int id, long deadline, Capture session, Cloud provider) {
    String result = null;
    try {
      byte[] wav = session.read(t -> {}, () -> {}, 2000);
      if (wav == null || generation != id || SystemClock.elapsedRealtime() >= deadline) return;
      SharedPreferences prefs = service.getSharedPreferences("settings", Context.MODE_PRIVATE);
      boolean google = prefs.getBoolean("gemini", false);
      String key = Page.vault(prefs, google ? "Gemini" : "GroqCloud", null);
      if (key.isEmpty() || generation != id || !selected(service)) return;
      ui.post(() -> { if (id == generation) show(R.string.remote_processing); });
      result = provider.transcribe(google, key, wav,
          Language.resolve(prefs.getString(Language.PREF, Language.DEFAULT)), Models.selected(prefs, google));
    } catch (Exception failed) {
      // Do not log provider responses or transcripts.
    } finally {
      final String text = result;
      ui.post(() -> {
        if (generation != id) return;
        mic = null;
        cloud = null;
        hide();
        service.endRemoteRequest(SystemClock.elapsedRealtime() < deadline ? text : null);
      });
    }
  }
}
