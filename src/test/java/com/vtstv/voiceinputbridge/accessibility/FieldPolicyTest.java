// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.accessibility;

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
    if (!FieldPolicy.remoteSupported("com.filmix.tv")
        || !FieldPolicy.remoteSupported("org.smarttube.beta")
        || !FieldPolicy.remoteSupported("org.example.browser")
        || FieldPolicy.remoteSupported("com.amazon.tv.launcher")
        || FieldPolicy.remoteSupported("com.amazon.vizzini")
        || FieldPolicy.remoteSupported("com.amazon.tv.ime")
        || FieldPolicy.remoteSupported("com.vtstv.voiceinputbridge")
        || FieldPolicy.remoteSupported("org.liskovsoft.androidtv.rukeyboard")
        || FieldPolicy.remoteSupported("")
        || FieldPolicy.remoteSupported(null)) throw new AssertionError();
    if (!FieldPolicy.remoteField(true, true, 7, -1)
        || !FieldPolicy.remoteField(true, true, 7, 7)
        || FieldPolicy.remoteField(true, true, 7, 8)
        || FieldPolicy.remoteField(false, true, 7, 7)
        || FieldPolicy.remoteField(true, false, 7, 7)
        || FieldPolicy.remoteField(true, true, -1, -1)) throw new AssertionError();
    if (!"Интерстеллар".equals(FieldPolicy.cleanSearch("  «Интерстеллар.»  "))
        || !"Дюна".equals(FieldPolicy.cleanSearch("\"Дюна...\""))
        || !"Who?".equals(FieldPolicy.cleanSearch("Who?"))
        || !"".equals(FieldPolicy.cleanSearch(null))
        || !"".equals(FieldPolicy.cleanSearch("..."))) throw new AssertionError();
    System.out.println("Field checks and selection handling passed.");
  }
}
