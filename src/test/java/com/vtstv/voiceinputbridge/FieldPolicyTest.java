// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge;

public final class FieldPolicyTest {
  public static void main(String[] args) {
    for (int i : new int[] {129, 145, 225, 18, 33})
      if (FieldPolicy.safe(i, false, null, null)) throw new AssertionError();
    if (FieldPolicy.allowed("com.amazon.tv.launcher")
        || FieldPolicy.safe(0, true, null, null)
        || FieldPolicy.safe(1, false, null, "Enter API key")
        || !FieldPolicy.safe(0, false, "search-text-input", null)) throw new AssertionError();
    if (!"abc".equals(FieldPolicy.replace("axc", "b", 1, 2, false))
        || FieldPolicy.replace("x", "y", -1, -1, false) != null
        || !"y".equals(FieldPolicy.replace("x", "y", -1, -1, true))) throw new AssertionError();
    System.out.println("Field checks and selection handling passed.");
  }
}
