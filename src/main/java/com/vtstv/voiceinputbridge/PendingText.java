// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge;

// Accessed on the main thread. No clipboard or persistent storage.
final class PendingText {
  static final long TTL_MS = 45000;
  private String text;
  private long deadline;

  void save(String value, long now) {
    text = value;
    deadline = now + TTL_MS;
  }

  String take(long now) {
    String value = now < deadline ? text : null;
    clear();
    return value;
  }

  void clear() {
    text = null;
    deadline = 0;
  }
}
