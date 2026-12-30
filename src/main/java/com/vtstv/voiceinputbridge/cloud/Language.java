// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.cloud;

import java.util.*;

public final class Language {
  public static final String PREF = "speechLanguage";
  public static final String DEFAULT = "ru";
  public static final String AUTO = "auto";
  private static final List<String> OPTIONS =
      Collections.unmodifiableList(
          Arrays.asList(
              AUTO, "cs", "nl", "en", "fr", "de", "el", "hu", "it", "pl", "pt", "ro", "ru", "es",
              "sv", "tr", "uk"));

  public static List<String> options() {
    return OPTIONS;
  }

  public static String resolve(String saved) {
    return OPTIONS.contains(saved) ? saved : AUTO;
  }

  public static String label(String code) {
    return AUTO.equals(code) ? "Auto-detect" : new Locale(code).getDisplayLanguage(Locale.ENGLISH);
  }

  public static String groqField(String prefix, String code) {
    String safe = resolve(code);
    return AUTO.equals(safe) ? "" : prefix + "language\"\r\n\r\n" + safe + "\r\n";
  }

  public static String prompt(String code) {
    String safe = resolve(code);
    return (AUTO.equals(safe)
            ? "Detect the spoken language."
            : "The spoken language is " + label(safe) + " (" + safe + ").")
        + " Transcribe the audio literally in the original language. Do not translate.";
  }
}
