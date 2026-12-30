// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.update;

import java.net.URL;

public class UpdatePolicyTest {
  private static void require(boolean passed) {
    if (!passed) throw new AssertionError();
  }

  public static void main(String[] args) throws Exception {
    require(UpdatePolicy.canResume(100, 600099, 5, 5, 1, 1));
    require(!UpdatePolicy.canResume(100, 600100, 5, 5, 1, 1));
    require(!UpdatePolicy.canResume(100, 90, 5, 5, 1, 1));
    require(!UpdatePolicy.canResume(100, 101, 5, 6, 1, 1));
    require(!UpdatePolicy.canResume(100, 101, -1, -1, 1, 1));
    require(!UpdatePolicy.canResume(100, 101, 5, 5, 1, 2));
    require(UpdatePolicy.newer("1.10.0", "1.9.9"));
    require(UpdatePolicy.newer("2.0.0", "1.99.99"));
    require(UpdatePolicy.newer("1.11.1", "1.11.0"));
    require(!UpdatePolicy.newer("1.11.0", "1.11.0"));
    require(!UpdatePolicy.newer("1.11.0", "1.12.0"));
    for (String bad : new String[] {"", "1.2", "1.02.0", "1.2.3-beta", "../", "9999999999.1.1"})
      require(!UpdatePolicy.valid(bad));
    require(UpdatePolicy.allowed(new URL(UpdatePolicy.LATEST)));
    require(UpdatePolicy.allowed(new URL(UpdatePolicy.download("1.11.0"))));
    require(UpdatePolicy.allowed(new URL("https://release-assets.githubusercontent.com/file")));
    for (String bad : new String[] {"http://github.com", "https://github.com.example.org",
        "https://github.com:1234", "https://example.org@github.com"})
      require(!UpdatePolicy.allowed(new URL(bad)));
    String hash = new String(new char[64]).replace((char) 0, 'a');
    require(UpdatePolicy.matches("sha256:" + hash, 10, 10, hash));
    require(!UpdatePolicy.matches("sha256:" + hash, 10, 9, hash));
    require(!UpdatePolicy.matches("sha256:" + hash, 10, 10, hash.replace('a', 'b')));
    require(!UpdatePolicy.matches("sha256:" + hash, 0, 0, hash));
    require(!UpdatePolicy.matches("sha256:" + hash, Long.MAX_VALUE, Long.MAX_VALUE, hash));
    System.out.println("Update version, download origin, size and digest checks passed.");
  }
}
