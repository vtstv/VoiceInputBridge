// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class Updates {
  static final int SETTINGS = 81;
  private final Home home;
  private Thread job;
  private AlertDialog progress;
  private File pending;

  Updates(Home home) { this.home = home; }

  private static final class Release {
    final String version, digest;
    final long size;

    Release(String version, JSONObject asset) throws JSONException, IOException {
      this.version = version;
      digest = asset.getString("digest");
      size = asset.getLong("size");
      if (!UpdatePolicy.download(version).equals(asset.getString("browser_download_url"))
          || !digest.matches("sha256:[0-9a-f]{64}") || size <= 0 || size > UpdatePolicy.MAX_APK)
        throw new IOException();
    }
  }

  private static void fetch(String address, OutputStream out, long limit) throws IOException {
    URL url = new URL(address);
    for (int hop = 0; hop < 4 && UpdatePolicy.allowed(url); hop++) {
      if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
      HttpsURLConnection c = (HttpsURLConnection) url.openConnection();
      try {
        c.setRequestProperty("User-Agent", "VoiceInputBridge");
        c.setRequestProperty("Accept-Encoding", "identity");
        c.setInstanceFollowRedirects(false);
        c.setUseCaches(false);
        c.setConnectTimeout(10000);
        c.setReadTimeout(15000);
        int code = c.getResponseCode();
        if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
          url = new URL(url, c.getHeaderField("Location"));
          continue;
        }
        if (code != 200 || c.getContentLengthLong() > limit) throw new IOException();
        try (InputStream in = c.getInputStream()) {
          byte[] buffer = new byte[16384];
          int n;
          while ((n = in.read(buffer)) != -1) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
            if ((limit -= n) < 0) throw new IOException();
            out.write(buffer, 0, n);
          }
        }
        return;
      } finally {
        c.disconnect();
      }
    }
    throw new IOException();
  }

  private PackageInfo installed() throws PackageManager.NameNotFoundException {
    return home.getPackageManager().getPackageInfo(home.getPackageName(),
        PackageManager.GET_SIGNING_CERTIFICATES);
  }

  private Release latest(String current) throws Exception {
    // Clear stale cache entries only during an explicit check.
    File[] files = home.getCacheDir().listFiles();
    if (files != null) {
      long cutoff = System.currentTimeMillis() - 86400000L;
      for (File file : files) {
        if (file.getName().matches("(update-[0-9a-f]{64}|download-[0-9]+)[.]apk")
            && file.lastModified() < cutoff) file.delete();
      }
    }
    ByteArrayOutputStream data = new ByteArrayOutputStream();
    fetch(UpdatePolicy.LATEST, data, 1024 * 1024);
    JSONObject result = new JSONObject(data.toString("UTF-8"));
    String tag = result.getString("tag_name");
    if (result.getBoolean("draft") || result.getBoolean("prerelease") || !tag.startsWith("v"))
      throw new IOException();
    String version = tag.substring(1);
    if (!UpdatePolicy.newer(version, current)) return null;
    JSONArray assets = result.getJSONArray("assets");
    for (int i = 0; i < assets.length(); i++) {
      JSONObject asset = assets.getJSONObject(i);
      if (UpdatePolicy.asset(version).equals(asset.getString("name")))
        return new Release(version, asset);
    }
    throw new IOException();
  }

  private static Signature signer(PackageInfo info) {
    Signature[] signatures = info.signingInfo.getApkContentsSigners();
    if (signatures.length != 1) throw new SecurityException();
    return signatures[0];
  }

  private File download(Release release) throws Exception {
    File tmp = File.createTempFile("download-", ".apk", home.getCacheDir());
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      try (OutputStream out = new java.security.DigestOutputStream(new FileOutputStream(tmp), digest)) {
        fetch(UpdatePolicy.download(release.version), out, release.size);
      }
      String hash = String.format(java.util.Locale.ROOT, "%064x", new java.math.BigInteger(1, digest.digest()));
      if (!UpdatePolicy.matches(release.digest, release.size, tmp.length(), hash))
        throw new SecurityException();
      PackageInfo current = installed();
      PackageInfo apk = home.getPackageManager().getPackageArchiveInfo(
          tmp.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
      if (apk == null || !current.packageName.equals(apk.packageName)
          || !release.version.equals(apk.versionName)
          || apk.getLongVersionCode() <= current.getLongVersionCode()
          || apk.applicationInfo.minSdkVersion > android.os.Build.VERSION.SDK_INT
          || !signer(current).equals(signer(apk))) throw new SecurityException();
      File target = new File(home.getCacheDir(), "update-" + hash + ".apk");
      if (!tmp.renameTo(target)) throw new IOException();
      return target;
    } finally {
      tmp.delete();
    }
  }

  private AlertDialog.Builder dialog(String message) {
    return new AlertDialog.Builder(home).setTitle(R.string.check_updates).setMessage(message);
  }

  private void message(String text) {
    dialog(text).setPositiveButton(android.R.string.ok, null).show();
  }

  void check() { run(null); }

  private void run(Release selected) {
    if (job != null) return;
    progress = dialog(home.getString(selected == null ? R.string.checking : R.string.downloading))
        .setNegativeButton(R.string.cancel, (d, i) -> close())
        .setOnCancelListener(d -> close()).show();
    job = new Thread(() -> {
      Thread worker = Thread.currentThread();
      Runnable next;
      try {
        if (selected == null) {
          String current = installed().versionName;
          Release found = latest(current);
          next = () -> offer(current, found);
        } else {
          File apk = download(selected);
          next = () -> install(apk, true);
        }
      } catch (Exception e) {
        next = () -> message(home.getString(selected == null ? R.string.check_failed : R.string.download_failed));
      }
      Runnable result = next;
      home.runOnUiThread(() -> {
        if (worker != job || home.isFinishing() || home.isDestroyed()) return;
        job = null;
        progress.dismiss();
        progress = null;
        result.run();
      });
    });
    job.start();
  }

  private void offer(String current, Release release) {
    if (release == null) {
      message(home.getString(R.string.up_to_date, current));
      return;
    }
    dialog(home.getString(R.string.available, current, release.version))
        .setNegativeButton(R.string.cancel, null)
        .setPositiveButton(R.string.download_update, (d, i) -> run(release)).show();
  }

  private void install(File apk, boolean prompt) {
    try {
      PackageManager pm = home.getPackageManager();
      if (!pm.canRequestPackageInstalls()) {
        if (!prompt) {
          message(home.getString(R.string.install_help));
          return;
        }
        dialog(home.getString(R.string.install_help)).setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.settings, (d, i) -> {
              try {
                pending = apk;
                home.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + home.getPackageName())), SETTINGS);
              } catch (RuntimeException e) {
                pending = null;
                message(home.getString(R.string.install_failed));
              }
            }).show();
        return;
      }
      Intent intent = new Intent(Intent.ACTION_VIEW)
          .setDataAndType(UpdateFile.uri(home, apk), UpdateFile.MIME)
          .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      ResolveInfo handler = pm.resolveActivity(intent, PackageManager.MATCH_SYSTEM_ONLY
          | PackageManager.MATCH_DEFAULT_ONLY);
      if (handler == null || !apk.isFile()) throw new ActivityNotFoundException();
      intent.setClassName(handler.activityInfo.packageName, handler.activityInfo.name);
      home.startActivity(intent);
    } catch (RuntimeException e) {
      message(home.getString(R.string.install_failed));
    }
  }

  void returned() {
    File apk = pending;
    pending = null;
    if (apk != null) install(apk, false);
  }

  void cancelWork() {
    if (job != null) job.interrupt();
    job = null;
    if (progress != null) progress.dismiss();
    progress = null;
  }

  void close() {
    cancelWork();
    pending = null;
  }
}
