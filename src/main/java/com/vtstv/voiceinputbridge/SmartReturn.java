// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.Context;
import android.database.ContentObserver;
import android.provider.Settings;
import android.os.*;
import android.util.Log;
import android.view.accessibility.*;
import android.widget.Toast;

public final class SmartReturn extends AccessibilityService {
  static final String PREF = "smartReturn";
  private static final String FILM = "com.filmix.tv",
      ALEXA = "com.amazon.vizzini",
      AMAZON = "com.amazon.tv.launcher",
      SEARCH = AMAZON + ".deeplink.activity.DirectiveSearchResultsActivityDI";
  private static SmartReturn service;
  private final AmazonInput remote = new AmazonInput(this);
  private boolean remoteRequest;
  private QuickSearch quick;

  static boolean beginQuick(Listen owner) {
    SmartReturn s = service;
    if (s == null || s.active || s.retry || s.quick != null || !owner.hasWindowFocus()
        || !owner.quickEnabled() || !QuickSearch.allowedDevice(s)) return false;
    s.remote.pauseForQuick();
    s.quick = new QuickSearch(s, owner);
    return true;
  }

  static boolean mayUploadQuick(Listen owner) {
    SmartReturn s = service;
    return s != null && s.quick != null && s.quick.owner == owner && s.quick.mayUpload();
  }

  static void completeQuick(Listen owner, String text) {
    SmartReturn s = service;
    if (s != null && s.quick != null && s.quick.owner == owner) s.quick.complete(text);
    else if (!owner.closed) owner.finish();
  }

  static void endQuick(Listen owner) {
    SmartReturn s = service;
    if (s != null && s.quick != null && s.quick.owner == owner) {
      s.quick.stop();
      s.quick = null;
    }
  }

  private void cancelQuick() {
    if (quick != null) quick.cancel();
  }
  private ContentObserver keyboardObserver;

  private boolean persistentRequested() {
    return getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean(AmazonInput.PREF_ALWAYS, false);
  }

  private void syncAlways() {
    boolean selected = AmazonInput.selected(this);
    boolean permission = checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == 0;
    if (RemoteMode.shouldMonitor(selected, permission, persistentRequested())) {
      if (!remote.permanent()) remote.start(true);
    } else if (!selected || !permission || remote.permanent()) {
      remote.stop();
    }
  }

  static void syncRemote() {
    if (service != null) service.syncAlways();
  }

  static void returnToHome() {
    if (service == null) return;
    service.cancelQuick();
    service.remote.stop();
    service.syncAlways();
  }

  static boolean startRemote() {
    if (service == null || service.active) return false;
    service.reset();
    return service.remote.start(false);
  }

  static void stopRemote() {
    if (service != null) service.remote.stop();
  }

  int remoteField(AccessibilityNodeInfo root, String app, int expectedWindow, boolean capture) {
    if (quick != null || active || retry || !FieldPolicy.remoteSupported(app) || root == null) return -1;
    if (!app.contentEquals(root.getPackageName())) return -1;
    origin = app;
    AccessibilityNodeInfo f = field(root);
    if (f == null) return -1;
    try {
      // The focused node belongs to the field's own window. An active root can be a
      // virtual accessibility host, so compare the focused node, not its parent root.
      int id = f.getWindowId();
      if (!FieldPolicy.remoteField(f.isFocused(), value(f).isEmpty(), id, expectedWindow)) return -1;
      if (capture) {
        anchor = AccessibilityNodeInfo.obtain(f);
        original = "";
        active = remoteRequest = true;
        timer.postDelayed(expireCapture, MicTiming.SESSION_MS);
      }
      return id;
    } finally {
      if (f != root) f.recycle();
    }
  }

  boolean remoteField(String app, int window) {
    AccessibilityNodeInfo root = getRootInActiveWindow();
    if (root == null) return false;
    try { return remoteField(root, app, window, true) >= 0; }
    finally { root.recycle(); }
  }

  boolean remoteSearchActive() { return remoteRequest && search; }

  void endRemoteRequest(String text) {
    if (!remoteRequest) return;
    if (text == null || text.trim().isEmpty()) reset();
    else complete(text);
  }

  private static Runnable connectionListener;

  static void observeConnection(Runnable listener) {
    connectionListener = listener;
  }
  private final Handler timer = new Handler(Looper.getMainLooper());
  private final Runnable expireCapture = this::reset;
  private boolean active, search, back;

  static android.view.WindowManager indicatorWindow() {
    return service == null ? null : service.getSystemService(android.view.WindowManager.class);
  }
  private long deadline, started, backAfter;
  private String transcript, original;
  private int budget;
  private String origin;
  private AccessibilityNodeInfo anchor;
  private boolean retry;
  private long retryUntil;

  static String takeRetry() {
    SmartReturn s = service;
    if (s == null || !s.retry) return null;
    String result = null;
    AccessibilityNodeInfo root = s.getRootInActiveWindow();
    try {
      if (root != null
          && s.origin.contentEquals(root.getPackageName())
          && SystemClock.elapsedRealtime() < s.retryUntil) {
        AccessibilityNodeInfo f = s.field(root);
        if (f != null)
          try {
            if (f.isFocused() && s.matches(f) && s.original.equals(value(f))) result = s.transcript;
          } finally {
            f.recycle();
          }
      }
    } finally {
      if (root != null) root.recycle();
      s.reset();
    }
    return result;
  }

  private boolean matches(AccessibilityNodeInfo f) {
    return (!remoteRequest && FILM.equals(origin))
        || (anchor.equals(f)
            && anchor.getWindowId() == f.getWindowId()
            && java.util.Objects.equals(anchor.getViewIdResourceName(), f.getViewIdResourceName())
            && android.text.TextUtils.equals(anchor.getClassName(), f.getClassName()));
  }

  static boolean connected() {
    return service != null;
  }

  protected void onServiceConnected() {
    service = this;
    if (keyboardObserver == null) {
      keyboardObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
        @Override public void onChange(boolean selfChange) { syncAlways(); }
      };
      getContentResolver().registerContentObserver(
          Settings.Secure.getUriFor(Settings.Secure.DEFAULT_INPUT_METHOD), false, keyboardObserver);
    }
    syncAlways();
    if (connectionListener != null) connectionListener.run();
    log("connected");
  }

  public boolean onUnbind(Intent i) {
    if (keyboardObserver != null) {
      getContentResolver().unregisterContentObserver(keyboardObserver);
      keyboardObserver = null;
    }
    cancelQuick();
    remote.stop();
    reset();
    if (service == this) {
      service = null;
      if (connectionListener != null) connectionListener.run();
    }
    return super.onUnbind(i);
  }

  public void onInterrupt() {
    cancelQuick();
    remote.stop();
    reset();
  }

  @Override public void onDestroy() {
    if (keyboardObserver != null) {
      getContentResolver().unregisterContentObserver(keyboardObserver);
      keyboardObserver = null;
    }
    cancelQuick();
    remote.stop();
    reset();
    if (service == this) service = null;
    super.onDestroy();
  }

  private static void log(String s) {
    Log.i("VoiceInputBridge", "Smart Return " + s);
  }

  private void reset() {
    timer.removeCallbacksAndMessages(null);
    remoteRequest = active = search = back = false;
    transcript = original = origin = null;
    retry = false;
    if (anchor != null) {
      anchor.recycle();
      anchor = null;
    }
  }

  static void abort() {
    if (service != null) service.reset();
  }

  private boolean target(AccessibilityNodeInfo n) {
    return n != null
        && origin.contentEquals(n.getPackageName())
        && (!FILM.equals(origin)
            || ("search-text-input".equals(n.getViewIdResourceName())
                && "android.widget.EditText".contentEquals(n.getClassName())))
        && FieldPolicy.safe(
            n.getInputType(), n.isPassword(), n.getViewIdResourceName(), n.getHintText())
        && n.isEditable()
        && n.isEnabled()
        && n.isVisibleToUser();
  }

  private AccessibilityNodeInfo find(AccessibilityNodeInfo n, int d) {
    if (n == null || d > 40 || --budget < 0) return null;
    if (target(n)) return n;
    for (int i = 0; i < n.getChildCount() && budget > 0; i++) {
      AccessibilityNodeInfo child = n.getChild(i);
      if (child == null) continue;
      AccessibilityNodeInfo result = find(child, d + 1);
      if (child != result) child.recycle();
      if (result != null) return result;
    }
    return null;
  }

  private AccessibilityNodeInfo field(AccessibilityNodeInfo root) {
    AccessibilityNodeInfo f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
    if (target(f)) return f;
    if (f != null) f.recycle();
    if (!FILM.equals(origin)) return null;
    budget = 180;
    return find(root, 0);
  }

  private static String value(AccessibilityNodeInfo f) {
    return f.isShowingHintText() || f.getText() == null ? "" : f.getText().toString();
  }

  static boolean arm() {
    if (service != null && service.quick != null) return false;
    abort();
    return service != null && service.begin();
  }

  private boolean begin() {
    AccessibilityNodeInfo root = getRootInActiveWindow();
    if (root == null) {
      log("no active window");
      return false;
    }
    try {
      origin = String.valueOf(root.getPackageName());
      if (!FieldPolicy.allowed(origin)) {
        log("unsupported window");
        return false;
      }
      AccessibilityNodeInfo f = field(root);
      if (f == null) {
        log("field unavailable");
        return false;
      }
      try {
        if (!f.isFocused()) {
          log("field unfocused");
          return false;
        }
        original = value(f);
        if (original.length() > 2048) {
          reset();
          return false;
        }
        anchor = AccessibilityNodeInfo.obtain(f);
      } finally {
        f.recycle();
      }
      active = true;
      timer.postDelayed(expireCapture, MicTiming.SESSION_MS);
      log("armed");
      return true;
    } finally {
      root.recycle();
    }
  }

  public void onAccessibilityEvent(AccessibilityEvent e) {
    if (quick != null) quick.event(e);
    if (!active || !AMAZON.contentEquals(e.getPackageName())) return;
    if (SEARCH.contentEquals(e.getClassName())) {
      if (!search) backAfter = SystemClock.elapsedRealtime() + 550L;
      search = true;
      log("search detected");
    } else if (String.valueOf(e.getClassName()).startsWith(AMAZON + ".")) {
      search = false;
      log("other launcher window");
    }
  }

  static void complete(String text) {
    SmartReturn s = service;
    if (s == null || !s.active) return;
    s.timer.removeCallbacks(s.expireCapture);
    s.transcript = text;
    s.started = SystemClock.elapsedRealtime();
    s.deadline = s.started + (s.remoteRequest ? 10000 : 40000);
    s.timer.postDelayed(s::attempt, 300);
  }

  private void fail() {
    reset();
    log("stopped");
    Toast.makeText(this, Ui.localized(this).getString(R.string.stopped), Toast.LENGTH_LONG)
        .show();
  }

  private void offerRetry() {
    if (remoteRequest) { fail(); return; }
    active = false;
    retry = true;
    timer.removeCallbacksAndMessages(null);
    retryUntil = SystemClock.elapsedRealtime() + PendingText.TTL_MS;
    timer.postDelayed(this::reset, PendingText.TTL_MS);
    Toast.makeText(
            this, Ui.localized(this).getString(R.string.same_field), Toast.LENGTH_LONG)
        .show();
  }

  private void attempt() {
    long now = SystemClock.elapsedRealtime();
    if (now >= deadline) {
      fail();
      return;
    }
    AccessibilityNodeInfo root = getRootInActiveWindow();
    if (root != null)
      try {
        String pkg = String.valueOf(root.getPackageName());
        // Alexa may stay in the foreground on a network timeout after capture ends.
        boolean stalledAlexa = ALEXA.equals(pkg) && !search && now - started >= 2000;
        boolean results = AMAZON.equals(pkg) && search && now >= backAfter;
        if (!back && (results || stalledAlexa)) {
          back = true;
          log(stalledAlexa ? "closing Alexa" : "requesting Back");
          if (!performGlobalAction(GLOBAL_ACTION_BACK)) {
            fail();
            return;
          }
        } else if (origin.equals(pkg) && (back || now - started >= (remoteRequest ? 2000 : 3000))) {
          AccessibilityNodeInfo f = field(root);
          if (f != null)
            try {
              if ((remoteRequest && !f.isFocused()) || !matches(f) || !original.equals(value(f))) {
                log("field changed");
                fail();
                return;
              }
              Bundle args = new Bundle();
              String replacement =
                  FieldPolicy.replace(
                      original,
                      transcript,
                      anchor.getTextSelectionStart(),
                      anchor.getTextSelectionEnd(),
                      FILM.equals(origin));
              if (replacement == null) {
                offerRetry();
                return;
              }
              args.putCharSequence(
                  AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, replacement);
              if (f.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
                log("set text accepted");
                reset();
                return;
              }
              log("set text rejected");
              offerRetry();
              return;
            } finally {
              f.recycle();
            }
        } else if (!origin.equals(pkg)
            && !AMAZON.equals(pkg)
            && !ALEXA.equals(pkg)
            && !"org.liskovsoft.androidtv.rukeyboard".equals(pkg)) {
          fail();
          return;
        }
      } finally {
        root.recycle();
      }
    timer.postDelayed(this::attempt, 350);
  }
}
