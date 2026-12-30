// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.cloud;

public final class ModelsTest {
  public static void main(String[] args) {
    for (boolean google : new boolean[] {false, true}) {
      if (!Models.suitable(google, Models.fallback(google))) throw new AssertionError();
      if (Models.suitable(google, Models.fallback(!google))) throw new AssertionError();
    }
    for (String id : new String[] {"gemini-2.5-flash", "gemini-3.1-pro-preview", "gemini-3-flash-preview"}) {
      if (!Models.suitable(true, id)) throw new AssertionError(id);
    }
    for (String id : new String[] {"gemini-2.5-flash-preview-tts", "gemini-3-pro-image",
        "gemini-live", "gemini-embedding-001", "../models", "gemini-3-pro?key=x", "whisper-en"}) {
      if (Models.suitable(true, id) || Models.suitable(false, id)) throw new AssertionError(id);
    }
    if (!Models.suitable(false, "whisper-large-v3") || Models.fresh(100, 0)
        || Models.fresh(10, 11) || Models.fresh(Models.TTL + 1, 1)
        || !Models.fresh(Models.TTL, 1)) throw new AssertionError();
    System.out.println("Model filters and cache lifetime passed.");
  }
}
