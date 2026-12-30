// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.update;

import java.net.URL;

public final class UpdatePolicy {
  public static final String REPO = "vtstv/VoiceInputBridge";
  public static final String LATEST = "https://api.github.com/repos/" + REPO + "/releases/latest";
  public static final int MAX_APK = 16 * 1024 * 1024;

  public static boolean canResume(long started, long now, int boot, int currentBoot, int task, int currentTask) {
    return started >= 0 && now >= started && now - started < 10 * 60 * 1000L
        && boot >= 0 && boot == currentBoot && task >= 0 && task == currentTask;
  }

  public static boolean valid(String version) {
    return version.matches("(0|[1-9][0-9]{0,8})(\\.(0|[1-9][0-9]{0,8})){2}");
  }

  public static boolean newer(String version, String current) {
    if (!valid(version) || !valid(current)) throw new IllegalArgumentException();
    String[] a = version.split("\\."), b = current.split("\\.");
    for (int i = 0; i < 3; i++) {
      int diff = Integer.compare(Integer.parseInt(a[i]), Integer.parseInt(b[i]));
      if (diff != 0) return diff > 0;
    }
    return false;
  }

  public static String asset(String version) {
    if (!valid(version)) throw new IllegalArgumentException();
    return "VoiceInputBridge-" + version + ".apk";
  }

  public static String download(String version) {
    return "https://github.com/" + REPO + "/releases/download/v" + version + "/" + asset(version);
  }

  public static boolean allowed(URL url) {
    String host = url.getHost();
    return "https".equals(url.getProtocol()) && url.getUserInfo() == null
        && (url.getPort() == -1 || url.getPort() == 443)
        && ("github.com".equals(host) || "api.github.com".equals(host)
            || "release-assets.githubusercontent.com".equals(host)
            || "objects.githubusercontent.com".equals(host));
  }

  public static boolean matches(String digest, long size, long bytes, String hash) {
    return size > 0 && size <= MAX_APK && bytes == size
        && digest.matches("sha256:[0-9a-f]{64}") && digest.equals("sha256:" + hash);
  }
}
