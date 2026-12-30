// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.audio;

public final class MicTimingTest {
  private static void check(boolean value) {
    if (!value) throw new AssertionError();
  }

  public static void main(String[] args) {
    check(MicTiming.secondsLeft(0) == 60);
    check(MicTiming.secondsLeft(20000) == 40);
    check(MicTiming.secondsLeft(50000) == 10);
    check(MicTiming.secondsLeft(59999) == 1);
    check(MicTiming.secondsLeft(60000) == 0);
    check(!MicTiming.finished(59999, 59999, false));
    check(MicTiming.finished(60000, 60000, false));
    check(!MicTiming.finished(71999, 699, true));
    check(MicTiming.finished(71999, 700, true));
    check(MicTiming.finished(73000, 0, true));
    check(MicTiming.SESSION_MS > 60000 + 12000 + 30000);
    System.out.println("60-second wait, late speech and audio gap checks passed.");
  }
}
