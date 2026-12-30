package com.vtstv.voiceinputbridge.accessibility;

import com.vtstv.voiceinputbridge.Listen;
import com.vtstv.voiceinputbridge.SmartReturn;
import com.vtstv.voiceinputbridge.audio.MicTiming;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.os.*;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

/** One transient request, tied to the exact Listen activity and its Android result channel. */
public final class QuickSearch {
  private final SmartReturn service;
  public final Listen owner;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private final long deadline = SystemClock.elapsedRealtime() + MicTiming.SESSION_MS;
  private long searchAt, readyAt, unknownAt = -1;
  private boolean search, back, stopped;
  private String phrase;

  public QuickSearch(SmartReturn service, Listen owner) {
    this.service = service;
    this.owner = owner;
    ui.postDelayed(watch, 150);
  }

  public void event(AccessibilityEvent e) {
    if (e.getPackageName() == null || !QuickSearchPolicy.AMAZON.contentEquals(e.getPackageName())) return;
    if (e.getClassName() != null && QuickSearchPolicy.SEARCH.contentEquals(e.getClassName())) {
      if (!search) searchAt = SystemClock.elapsedRealtime();
      search = true;
    } else if (String.valueOf(e.getClassName()).startsWith(QuickSearchPolicy.AMAZON + ".")) {
      search = false;
    }
  }

  public static boolean allowedDevice(SmartReturn service) {
    PowerManager power = service.getSystemService(PowerManager.class);
    KeyguardManager keyguard = service.getSystemService(KeyguardManager.class);
    return service.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == 0
        && power != null && power.isInteractive() && (keyguard == null || !keyguard.isKeyguardLocked());
  }

  private boolean valid() {
    return !stopped && !owner.isClosed() && !owner.isFinishing() && owner.quickEnabled()
        && allowedDevice(service);
  }

  private QuickSearchPolicy.Context context() {
    if (owner.hasWindowFocus()) return QuickSearchPolicy.Context.DIALOG;
    AccessibilityNodeInfo root = service.getRootInActiveWindow();
    try {
      return QuickSearchPolicy.context(false,
          root == null ? null : String.valueOf(root.getPackageName()), search);
    } finally { if (root != null) root.recycle(); }
  }

  public boolean mayUpload() {
    return valid() && QuickSearchPolicy.mayUpload(context())
        && SystemClock.elapsedRealtime() < deadline;
  }

  public void complete(String text) {
    if (!valid()) { cancel(); return; }
    phrase = text;
    readyAt = SystemClock.elapsedRealtime();
  }

  private final Runnable watch = new Runnable() {
    @Override public void run() {
      try { tick(); }
      catch (RuntimeException unavailable) { cancel(); }
    }

    private void tick() {
      if (!valid()) { cancel(); return; }
      long now = SystemClock.elapsedRealtime();
      QuickSearchPolicy.Context current = context();
      if (current == QuickSearchPolicy.Context.OTHER) { cancel(); return; }
      if (current == QuickSearchPolicy.Context.TRANSITION) {
        if (unknownAt < 0) unknownAt = now;
        if (now - unknownAt >= 1800) { cancel(); return; }
      } else unknownAt = -1;
      if (phrase != null) {
        if (QuickSearchPolicy.mayReturn(current, back, now, readyAt)) {
          String text = phrase;
          service.endQuick(owner);
          android.util.Log.i("VoiceInputBridge", "Quick search returning result");
          owner.returnText(text);
          return;
        }
        if (QuickSearchPolicy.mayBack(current, back, now, searchAt)) {
          back = true;
          android.util.Log.i("VoiceInputBridge", "Quick search closing Amazon results");
          if (!service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)) {
            fallback();
            return;
          }
        }
        if (now - readyAt >= 12000) {
          fallback();
          return;
        }
      }
      if (now >= deadline) { cancel(); return; }
      ui.postDelayed(this, 200);
    }
  };

  private void fallback() {
    String text = phrase;
    service.endQuick(owner);
    owner.quickFallback(text);
  }

  public void cancel() {
    service.endQuick(owner);
    if (!owner.isClosed()) owner.finish();
  }

  public void stop() {
    stopped = true;
    ui.removeCallbacksAndMessages(null);
    phrase = null;
  }
}
