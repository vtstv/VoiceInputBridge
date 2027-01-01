// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge;

import com.vtstv.voiceinputbridge.accessibility.AmazonInput;
import com.vtstv.voiceinputbridge.accessibility.FieldPolicy;
import com.vtstv.voiceinputbridge.accessibility.PendingText;
import com.vtstv.voiceinputbridge.accessibility.QuickSearch;
import com.vtstv.voiceinputbridge.accessibility.RemoteMode;
import com.vtstv.voiceinputbridge.audio.MicTiming;
import com.vtstv.voiceinputbridge.ui.Ui;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.Context;
import android.database.ContentObserver;
import android.provider.Settings;
import android.os.*;
import android.text.TextUtils;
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

  public static void endQuick(Listen owner) {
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
    return getSharedPreferences("settings", Context.MODE_PRIVATE).getBoolean(AmazonInput.PREF_ALWAYS, true);
  }

  private void syncAlways() {
    boolean supported = AmazonInput.supportedIme(this);
    boolean permission = checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == 0;
    boolean requested = persistentRequested();
    if (RemoteMode.shouldMonitor(supported, permission, requested)) {
      MicAccess.clearCooldown(this);
      if (!remote.permanent() || remote.awaitingPermission()) remote.start(true);
    } else if (supported && requested && !permission) {
      if (!remote.awaitingPermission()) remote.watchMissingPermission();
    } else if (!supported || !permission || remote.permanent() || remote.awaitingPermission()) {
      remote.stop();
    }
  }

  static void pauseForListen() {
    if (service != null) service.remote.pauseForQuick();
  }

  static void syncRemote() {
    if (service != null) service.syncAlways();
  }

  static void returnToHome() {
    if (service == null) return;
    service.cancelQuick();
    if (!service.remote.permanent() && !service.remote.awaitingPermission()) service.remote.stop();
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

  public int remoteField(AccessibilityNodeInfo root, String app, int expectedWindow, boolean capture) {
    if (quick != null || active || retry || !FieldPolicy.remoteSupported(app) || root == null) return -1;
    if (!TextUtils.equals(app, root.getPackageName())) return -1;
    AccessibilityNodeInfo f = field(root, app);
    if (f == null) return -1;
    try {
      // The focused node belongs to the field's own window. An active root can be a
      // virtual accessibility host, so compare the focused node, not its parent root.
      int id = f.getWindowId();
      if (!FieldPolicy.remoteField(f.isFocused(), value(f).isEmpty(), id, expectedWindow)) return -1;
      if (capture) {
        origin = app;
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

  public boolean remoteField(String app, int window) {
    AccessibilityNodeInfo root = getRootInActiveWindow();
    if (root == null) return false;
    try { return remoteField(root, app, window, true) >= 0; }
    finally { root.recycle(); }
  }

  public boolean remoteSearchActive() { return remoteRequest && search; }

  public void endRemoteRequest(String text) {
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

  public static android.view.WindowManager indicatorWindow() {
    return service == null ? null : service.getSystemService(android.view.WindowManager.class);
  }
  private long deadline, started, backAfter, lastBackAt;
  private int backAttempts;
  private boolean backOnAlexa;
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
          && TextUtils.equals(s.origin, root.getPackageName())
          && SystemClock.elapsedRealtime() < s.retryUntil) {
        AccessibilityNodeInfo f = s.field(root, s.origin);
        if (f != null)
          try {
            if (f.isFocused() && s.matches(f) && s.original.equals(value(f))) result = s.transcript;
          } finally {
            if (f != root) f.recycle();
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
    backOnAlexa = false;
    backAttempts = 0;
    lastBackAt = 0;
    transcript = original = origin = null;
    retry = false;
    if (anchor != null) {
      anchor.recycle();
      anchor = null;
    }
  }

  public static void dismissAlexa() {
    SmartReturn s = service;
    if (s == null) return;
    s.timer.post(() -> {
      if (service != s) return;
      AccessibilityNodeInfo root = s.getRootInActiveWindow();
      if (root == null) return;
      try {
        if (TextUtils.equals(ALEXA, root.getPackageName())) {
          log("early close Alexa");
          if (s.active) {
            s.backOnAlexa = true;
            s.back = true;
            s.lastBackAt = SystemClock.elapsedRealtime();
          }
          s.performGlobalAction(GLOBAL_ACTION_BACK);
        }
      } finally {
        root.recycle();
      }
    });
  }

  private boolean blockingOverlay() {
    AccessibilityNodeInfo root = getRootInActiveWindow();
    if (root == null) return false;
    try {
      CharSequence pkg = root.getPackageName();
      return TextUtils.equals(ALEXA, pkg) || TextUtils.equals(AMAZON, pkg);
    } finally {
      root.recycle();
    }
  }

  private boolean resultsOnTop() {
    AccessibilityNodeInfo root = getRootInActiveWindow();
    if (root == null) return false;
    try {
      return TextUtils.equals(AMAZON, root.getPackageName());
    } finally {
      root.recycle();
    }
  }

  static void returnWhenClear(Listen owner, String phrase) {
    SmartReturn s = service;
    if (s == null || !s.blockingOverlay()) {
      if (!owner.closed) owner.returnText(phrase);
      return;
    }
    final long deadline = SystemClock.elapsedRealtime() + 4000;
    final int[] backs = {0};
    final long[] lastBack = {0};
    final Handler h = new Handler(Looper.getMainLooper());
    final Runnable step = new Runnable() {
      @Override public void run() {
        if (owner.closed || owner.isFinishing()) return;
        if (service != s || SystemClock.elapsedRealtime() >= deadline || !s.blockingOverlay()) {
          owner.returnText(phrase);
          return;
        }
        long now = SystemClock.elapsedRealtime();
        if (backs[0] < 2 && (backs[0] == 0 || (s.resultsOnTop() && now - lastBack[0] >= 800))) {
          backs[0]++;
          lastBack[0] = now;
          log("closing overlay before LeanKey return");
          s.performGlobalAction(GLOBAL_ACTION_BACK);
        }
        h.postDelayed(this, 150);
      }
    };
    h.post(step);
  }

  static void insertIntoFilmixOrReturn(Listen owner, String phrase) {
    SmartReturn s = service;
    if (s == null) {
      if (!owner.closed) owner.returnText(phrase);
      return;
    }
    final long deadline = SystemClock.elapsedRealtime() + 4000;
    final int[] backs = {0};
    final long[] lastBack = {0};
    final boolean[] finishedListen = {false};
    final Handler h = new Handler(Looper.getMainLooper());
    final Runnable step = new Runnable() {
      @Override public void run() {
        if (service != s) {
          if (!finishedListen[0] && !owner.closed) owner.returnText(phrase);
          return;
        }
        long now = SystemClock.elapsedRealtime();
        AccessibilityNodeInfo root = s.getRootInActiveWindow();
        String pkg = null;
        if (root != null) {
          try {
            pkg = root.getPackageName() == null ? null : root.getPackageName().toString();
          } finally {
            root.recycle();
          }
        }
        if (TextUtils.equals(ALEXA, pkg) || TextUtils.equals(AMAZON, pkg)) {
          if (now < deadline && backs[0] < 2
              && (backs[0] == 0 || (TextUtils.equals(AMAZON, pkg) && now - lastBack[0] >= 800))) {
            backs[0]++;
            lastBack[0] = now;
            log("closing overlay before LeanKey return");
            s.performGlobalAction(GLOBAL_ACTION_BACK);
          }
          if (now < deadline) {
            h.postDelayed(this, 120);
            return;
          }
          if (!finishedListen[0] && !owner.closed) owner.returnText(phrase);
          return;
        }
        if (!finishedListen[0]) {
          // If Filmix was right behind Listen, finish Listen without relying on
          // LeanKey's RecognizerIntentActivity commitText (often dropped by WebView),
          // then write directly into search-text-input once Filmix regains focus.
          if (s.lastSupportedApp != null && FILM.equals(s.lastSupportedApp)
              && now - s.lastSupportedAt < 15000) {
            finishedListen[0] = true;
            if (!owner.closed) owner.finish();
            h.postDelayed(this, 150);
            return;
          }
          if (!owner.closed) owner.returnText(phrase);
          return;
        }
        if (now >= deadline) {
          log("Filmix direct insert timeout");
          return;
        }
        if (FILM.equals(pkg)) {
          AccessibilityNodeInfo r = s.getRootInActiveWindow();
          if (r != null) {
            try {
              AccessibilityNodeInfo f = s.field(r, FILM);
              if (f != null) {
                try {
                  Bundle args = new Bundle();
                  args.putCharSequence(
                      AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                      FieldPolicy.cleanSearch(phrase));
                  if (f.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
                    log("Filmix direct set text accepted");
                    return;
                  }
                } finally {
                  if (f != r) f.recycle();
                }
              }
            } finally {
              r.recycle();
            }
          }
        }
        h.postDelayed(this, 150);
      }
    };
    h.post(step);
  }

  private volatile String lastSupportedApp;
  private volatile long lastSupportedAt;

  static void abort() {
    if (service != null) service.reset();
  }

  private boolean target(AccessibilityNodeInfo n, String pkg) {
    return n != null
        && TextUtils.equals(pkg, n.getPackageName())
        && (!FILM.equals(pkg)
            || ("search-text-input".equals(n.getViewIdResourceName())
                && TextUtils.equals("android.widget.EditText", n.getClassName())))
        && FieldPolicy.safe(
            n.getInputType(), n.isPassword(), n.getViewIdResourceName(), n.getHintText())
        && n.isEditable()
        && n.isEnabled()
        && n.isVisibleToUser();
  }

  private AccessibilityNodeInfo find(AccessibilityNodeInfo n, int d, String pkg) {
    if (n == null || d > 40 || --budget < 0) return null;
    if (target(n, pkg)) return n;
    for (int i = 0; i < n.getChildCount() && budget > 0; i++) {
      AccessibilityNodeInfo child = n.getChild(i);
      if (child == null) continue;
      AccessibilityNodeInfo result = find(child, d + 1, pkg);
      if (child != result) child.recycle();
      if (result != null) return result;
    }
    return null;
  }

  private AccessibilityNodeInfo field(AccessibilityNodeInfo root, String pkg) {
    AccessibilityNodeInfo f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
    if (target(f, pkg)) return f;
    if (f != null) f.recycle();
    if (!FILM.equals(pkg)) return null;
    budget = 180;
    return find(root, 0, pkg);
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
      AccessibilityNodeInfo f = field(root, origin);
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
        if (f != root) f.recycle();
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
    if (e.getPackageName() != null) {
      String epkg = e.getPackageName().toString();
      if (FILM.equals(epkg)) {
        lastSupportedApp = epkg;
        lastSupportedAt = SystemClock.elapsedRealtime();
      }
    }
    if (quick != null) quick.event(e);
    remote.onEvent(e);
    if (!active || !TextUtils.equals(AMAZON, e.getPackageName())) return;
    if (TextUtils.equals(SEARCH, e.getClassName())) {
      if (!search) backAfter = SystemClock.elapsedRealtime() + 100L;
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
    s.transcript = (s.remoteRequest || FILM.equals(s.origin) || "org.smarttube.beta".equals(s.origin))
        ? FieldPolicy.cleanSearch(text) : text;
    if (s.transcript.isEmpty()) {
      s.reset();
      return;
    }
    s.started = SystemClock.elapsedRealtime();
    s.deadline = s.started + (s.remoteRequest ? 10000 : 40000);
    s.timer.postDelayed(s::attempt, 100);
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
        // Close Alexa promptly once our transcript is ready to avoid launching heavy
        // Amazon search results that can trigger low-memory kills of WebView apps (Filmix).
        boolean stalledAlexa = ALEXA.equals(pkg) && !search && !backOnAlexa && now - started >= 350;
        boolean results = AMAZON.equals(pkg) && search && now >= backAfter;
        boolean canBack = (stalledAlexa && !back)
            || (results && (backAttempts == 0 || (backAttempts < 2 && now - lastBackAt >= 900)));
        if (canBack) {
          back = true;
          if (stalledAlexa) backOnAlexa = true;
          else backAttempts++;
          lastBackAt = now;
          log(stalledAlexa ? "closing Alexa" : "requesting Back");
          if (!performGlobalAction(GLOBAL_ACTION_BACK)) {
            fail();
            return;
          }
        } else if (origin.equals(pkg) && (back || now - started >= (remoteRequest ? 2000 : 3000))) {
          AccessibilityNodeInfo f = field(root, origin);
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
              if (f != root) f.recycle();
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
    timer.postDelayed(this::attempt, 150);
  }
}
