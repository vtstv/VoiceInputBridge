package com.vtstv.voiceinputbridge;

/** Small, explicit allowlist for the native SmartTube recognition activity. */
final class QuickSearchPolicy {
  static final String PREF = "smartTubeQuick";
  static final String SMARTTUBE = "org.smarttube.beta";
  static final String CALLER = "com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.SearchTagsActivity";
  static final String BRIDGE = "com.vtstv.voiceinputbridge";
  static final String ALEXA = "com.amazon.vizzini";
  static final String AMAZON = "com.amazon.tv.launcher";
  static final String SEARCH = AMAZON + ".deeplink.activity.DirectiveSearchResultsActivityDI";

  enum Context { DIALOG, ALEXA, RESULTS, TRANSITION, OTHER }

  static boolean caller(String action, String pkg, String cls) {
    return "android.speech.action.RECOGNIZE_SPEECH".equals(action)
        && SMARTTUBE.equals(pkg) && CALLER.equals(cls);
  }

  static Context context(boolean ownFocus, String pkg, boolean results) {
    if (ownFocus) return Context.DIALOG;
    if (ALEXA.equals(pkg)) return Context.ALEXA;
    if (AMAZON.equals(pkg)) return results ? Context.RESULTS : Context.TRANSITION;
    if (pkg == null || BRIDGE.equals(pkg)) return Context.TRANSITION;
    return Context.OTHER;
  }

  static boolean mayUpload(Context context) {
    return context == Context.DIALOG || context == Context.ALEXA || context == Context.RESULTS;
  }

  static boolean mayBack(Context context, boolean alreadyBack, long now, long searchAt) {
    return context == Context.RESULTS && !alreadyBack && now - searchAt >= 550;
  }

  static boolean mayReturn(Context context, boolean back, long now, long readyAt) {
    return context == Context.DIALOG && (back || now - readyAt >= 2000);
  }
}
