// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.audio;

public final class MicTiming {
  public static final long WAIT_MS = 60_000L;
  public static final int RECORD_SECONDS = 12;
  // Allow for startup, recording, and the provider connection and response.
  public static final long SESSION_MS = WAIT_MS + RECORD_SECONDS * 1000L + 38_000L;

  public static int secondsLeft(long elapsed) {
    return (int) ((Math.max(0, WAIT_MS - elapsed) + 999) / 1000);
  }

  public static boolean finished(long elapsed, long sinceSample, boolean received) {
    if (!received) return elapsed >= WAIT_MS;
    return sinceSample >= 700 || elapsed >= WAIT_MS + RECORD_SECONDS * 1000L + 1000;
  }
}
