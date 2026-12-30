// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.accessibility;

public final class PendingTextTest {
  public static void main(String[] args) {
    PendingText slot = new PendingText();
    if (slot.take(0) != null) throw new AssertionError();
    slot.save("one", 100);
    if (!"one".equals(slot.take(45099)) || slot.take(45099) != null) throw new AssertionError();
    slot.save("expired", 50000);
    if (slot.take(95000) != null) throw new AssertionError();
    slot.save("cleared", 96000);
    slot.clear();
    if (slot.take(96001) != null) throw new AssertionError();
    System.out.println("One-shot insertion, expiry and reset passed.");
  }
}
