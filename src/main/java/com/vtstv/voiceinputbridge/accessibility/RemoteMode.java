// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.accessibility;

public final class RemoteMode {
  public static final long TEMP_MS = 600_000L;
  public static final long ALWAYS = Long.MAX_VALUE;
  public static long deadline(long now, boolean permanent) { return permanent ? ALWAYS : now + TEMP_MS; }
  public static boolean active(long deadline, long now) { return deadline != 0 && now < deadline; }
  public static boolean shouldMonitor(boolean amazon, boolean permission, boolean optedIn) {
    return amazon && permission && optedIn;
  }
  public static boolean mayArm(boolean active, boolean visible, boolean interactive,
                        boolean keyboard, boolean field, boolean quiet) {
    return active && visible && interactive && keyboard && field && quiet;
  }
  public static boolean captureContext(String origin, String top, boolean allowTransition) {
    if (origin == null || top == null || !FieldPolicy.remoteSupported(origin)) return false;
    return origin.equals(top) || (allowTransition && ("com.amazon.vizzini".equals(top)
        || "com.amazon.tv.launcher".equals(top) || "com.amazon.tv.ime".equals(top)
        || "org.liskovsoft.androidtv.rukeyboard".equals(top)));
  }
}
