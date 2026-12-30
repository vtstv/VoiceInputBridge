// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.cloud;

import java.util.*;

public final class LanguageTest {
  private static void check(boolean value) {
    if (!value) throw new AssertionError();
  }

  public static void main(String[] args) {
    Locale.setDefault(Locale.forLanguageTag("tr"));
    List<String> options = Language.options();
    check(
        options.equals(
            Arrays.asList("auto cs nl en fr de el hu it pl pt ro ru es sv tr uk".split(" "))));
    for (String code : options) {
      check(!Language.label(code).isEmpty());
      check(Language.resolve(code).equals(code));
      if (code.equals("auto")) continue;
      check(Language.prompt(code).contains("(" + code + ")"));
      check(Language.groqField("prefix", code).equals("prefixlanguage\"\r\n\r\n" + code + "\r\n"));
    }
    for (String code : Arrays.asList("auto", "ja", "bad\r\n")) {
      check(Language.groqField("prefix", code).isEmpty());
      check(Language.prompt(code).contains("Detect"));
    }
    check(Language.prompt("de").contains("German"));
    check(Language.DEFAULT.equals("ru"));
    System.out.println("Both providers: 16 languages and automatic detection verified.");
  }
}
