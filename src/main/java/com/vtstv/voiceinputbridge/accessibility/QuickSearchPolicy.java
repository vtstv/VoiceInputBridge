package com.vtstv.voiceinputbridge.accessibility;

/** Small, explicit allowlist for the native SmartTube recognition activity. */
public final class QuickSearchPolicy {
  public static final String PREF = "smartTubeQuick";
  public static final String SMARTTUBE = "org.smarttube.beta";
  public static final String CALLER = "com.liskovsoft.smartyoutubetv2.tv.ui.search.tags.SearchTagsActivity";
  public static final String BRIDGE = "com.vtstv.voiceinputbridge";
  public static final String ALEXA = "com.amazon.vizzini";
  public static final String AMAZON = "com.amazon.tv.launcher";
  public static final String SEARCH = AMAZON + ".deeplink.activity.DirectiveSearchResultsActivityDI";

  public enum Context { DIALOG, ALEXA, RESULTS, TRANSITION, OTHER }

  public static boolean caller(String action, String pkg, String cls) {
    return "android.speech.action.RECOGNIZE_SPEECH".equals(action)
        && SMARTTUBE.equals(pkg) && CALLER.equals(cls);
  }

  public static Context context(boolean ownFocus, String pkg, boolean results) {
    if (ownFocus) return Context.DIALOG;
    if (ALEXA.equals(pkg)) return Context.ALEXA;
    if (AMAZON.equals(pkg)) return results ? Context.RESULTS : Context.TRANSITION;
    if (pkg == null || BRIDGE.equals(pkg)) return Context.TRANSITION;
    return Context.OTHER;
  }

  public static boolean mayUpload(Context context) {
    return context == Context.DIALOG || context == Context.ALEXA || context == Context.RESULTS;
  }

  public static boolean mayBack(Context context, boolean alreadyBack, long now, long searchAt) {
    return context == Context.RESULTS && !alreadyBack && now - searchAt >= 550;
  }

  public static boolean mayReturn(Context context, boolean back, long now, long readyAt) {
    return context == Context.DIALOG && (back || now - readyAt >= 2000);
  }
}
