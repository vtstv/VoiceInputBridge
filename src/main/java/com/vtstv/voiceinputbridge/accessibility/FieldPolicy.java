// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.accessibility;

import java.util.Locale;

public final class FieldPolicy {
  public static boolean allowed(String pkg) {
    return pkg != null
        && !pkg.isEmpty()
        && !pkg.equals("null")
        && !pkg.equals("android")
        && !pkg.equals("com.android.systemui")
        && !pkg.equals("com.amazon.tv.launcher")
        && !pkg.equals("com.amazon.vizzini")
        && !pkg.equals("com.amazon.tv.ime")
        && !pkg.equals("com.vtstv.voiceinputbridge")
        && !pkg.equals("org.liskovsoft.androidtv.rukeyboard");
  }

  // Allow Always ready in any non-system app with a safe, focused, empty input field.
  public static boolean remoteSupported(String pkg) {
    return allowed(pkg);
  }

  public static boolean remoteField(boolean focused, boolean empty, int candidateWindow, int expectedWindow) {
    return focused && empty && candidateWindow >= 0
        && (expectedWindow < 0 || candidateWindow == expectedWindow);
  }

  public static boolean safe(int type, boolean password, String id, CharSequence hint) {
    int variant = type & 0xff0;
    // Unknown type is common in WebView. Reject known non-text and private input types.
    if (password
        || (type != 0 && (type & 15) != 1)
        || variant == 0x80
        || variant == 0x90
        || variant == 0xe0
        || variant == 0x20
        || variant == 0xd0) return false;
    String label = (id + " " + hint).toLowerCase(Locale.ROOT);
    for (String term :
        new String[] {
          "password",
          "passcode",
          "passwd",
          "pin",
          "otp",
          "cvv",
          "cvc",
          "card_number",
          "creditcard",
          "api key",
          "api_key",
          "secret",
          "verification",
          "пароль",
          "код подтверждения"
        }) if (label.contains(term)) return false;
    return true;
  }

  public static String replace(String old, String phrase, int start, int end, boolean filmix) {
    if (filmix || old.isEmpty()) return phrase;
    if (start < 0 || end < start || end > old.length()) return null;
    return old.substring(0, start) + phrase + old.substring(end);
  }

  public static String cleanSearch(String text) {
    if (text == null) return "";
    String s = text.trim();
    while (s.length() >= 2) {
      char first = s.charAt(0), last = s.charAt(s.length() - 1);
      boolean paired = (first == '"' && last == '"')
          || (first == '\'' && last == '\'')
          || (first == '\u00ab' && last == '\u00bb')
          || (first == '\u201c' && last == '\u201d');
      if (!paired) break;
      s = s.substring(1, s.length() - 1).trim();
    }
    int end = s.length();
    while (end > 0) {
      char ch = s.charAt(end - 1);
      if (ch == '.' || ch == ',' || ch == ';' || ch == ':' || ch == '\u2026' || ch == '\u3002') {
        end--;
      } else {
        break;
      }
    }
    return s.substring(0, end).trim();
  }
}
