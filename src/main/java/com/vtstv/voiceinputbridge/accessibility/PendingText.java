// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.accessibility;

// Accessed on the main thread. No clipboard or persistent storage.
public final class PendingText {
  public static final long TTL_MS = 45000;
  private String text;
  private long deadline;

  public void save(String value, long now) {
    text = value;
    deadline = now + TTL_MS;
  }

  public String take(long now) {
    String value = now < deadline ? text : null;
    clear();
    return value;
  }

  public void clear() {
    text = null;
    deadline = 0;
  }
}
