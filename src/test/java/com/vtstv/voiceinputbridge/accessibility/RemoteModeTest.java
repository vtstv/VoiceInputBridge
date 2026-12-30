// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.accessibility;

public final class RemoteModeTest {
  private static void must(boolean condition) { if (!condition) throw new AssertionError(); }
  public static void main(String[] args) {
    long time = 1000;
    long temp = RemoteMode.deadline(time, false);
    must(RemoteMode.active(temp, time) && !RemoteMode.active(temp, time + 600000));
    must(RemoteMode.active(RemoteMode.deadline(time, true), time + 86400000));
    must(!RemoteMode.active(0, time));
    must(RemoteMode.shouldMonitor(true, true, true));
    must(!RemoteMode.shouldMonitor(true, true, false));
    must(!RemoteMode.shouldMonitor(false, true, true));
    must(!RemoteMode.shouldMonitor(true, false, true));
    must(RemoteMode.mayArm(true, true, true, true, true, true));
    must(!RemoteMode.mayArm(true, false, true, true, true, true));
    must(!RemoteMode.mayArm(true, true, false, true, true, true));
    must(!RemoteMode.mayArm(true, true, true, false, true, true));
    must(!RemoteMode.mayArm(true, true, true, true, false, true));
    must(!RemoteMode.mayArm(true, true, true, true, true, false));
    must(!RemoteMode.mayArm(false, true, true, true, true, true));
    must(RemoteMode.captureContext("com.filmix.tv", "com.amazon.vizzini", true));
    must(!RemoteMode.captureContext("com.filmix.tv", "org.smarttube.beta", true));
    must(!RemoteMode.captureContext("com.filmix.tv", null, true));
    must(!RemoteMode.captureContext("com.filmix.tv", "com.vtstv.voiceinputbridge", true));
    System.out.println("Remote opt-in, expiry, context and readiness checks passed.");
  }
}
