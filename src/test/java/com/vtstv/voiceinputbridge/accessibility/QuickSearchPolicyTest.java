package com.vtstv.voiceinputbridge.accessibility;

public final class QuickSearchPolicyTest {
  private static void must(boolean condition) { if (!condition) throw new AssertionError(); }
  public static void main(String[] args) {
    String action = "android.speech.action.RECOGNIZE_SPEECH";
    must(QuickSearchPolicy.caller(action, QuickSearchPolicy.SMARTTUBE, QuickSearchPolicy.CALLER));
    must(!QuickSearchPolicy.caller(action, "other.app", QuickSearchPolicy.CALLER));
    must(!QuickSearchPolicy.caller(action, QuickSearchPolicy.SMARTTUBE, "OtherActivity"));
    must(!QuickSearchPolicy.caller("other.action", QuickSearchPolicy.SMARTTUBE, QuickSearchPolicy.CALLER));
    must(!QuickSearchPolicy.caller(action, null, null));
    QuickSearchPolicy.Context dialog = QuickSearchPolicy.context(true, null, false);
    QuickSearchPolicy.Context alexa = QuickSearchPolicy.context(false, QuickSearchPolicy.ALEXA, false);
    QuickSearchPolicy.Context result = QuickSearchPolicy.context(false, QuickSearchPolicy.AMAZON, true);
    QuickSearchPolicy.Context home = QuickSearchPolicy.context(false, QuickSearchPolicy.AMAZON, false);
    QuickSearchPolicy.Context other = QuickSearchPolicy.context(false, "other.app", true);
    QuickSearchPolicy.Context bridge = QuickSearchPolicy.context(false, QuickSearchPolicy.BRIDGE, false);
    must(QuickSearchPolicy.mayUpload(dialog) && QuickSearchPolicy.mayUpload(alexa));
    must(QuickSearchPolicy.mayUpload(result) && !QuickSearchPolicy.mayUpload(home));
    must(!QuickSearchPolicy.mayUpload(other) && !QuickSearchPolicy.mayUpload(bridge));
    must(!QuickSearchPolicy.mayBack(result, false, 1549, 1000));
    must(QuickSearchPolicy.mayBack(result, false, 1550, 1000));
    must(!QuickSearchPolicy.mayBack(result, true, 2000, 1000));
    must(!QuickSearchPolicy.mayBack(home, false, 2000, 1000));
    must(!QuickSearchPolicy.mayReturn(alexa, true, 2000, 1000));
    must(!QuickSearchPolicy.mayReturn(dialog, false, 2999, 1000));
    must(QuickSearchPolicy.mayReturn(dialog, false, 3000, 1000));
    must(QuickSearchPolicy.mayReturn(dialog, true, 1500, 1000));
    System.out.println("Quick search caller, upload, return and one-shot Back checks passed.");
  }
}
