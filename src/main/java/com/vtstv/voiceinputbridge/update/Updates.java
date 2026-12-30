// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.update;

import com.vtstv.voiceinputbridge.Home;
import com.vtstv.voiceinputbridge.R;
import com.vtstv.voiceinputbridge.UpdateFile;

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

public final class Updates {
  public static final int SETTINGS = 81;
  private final Home home;
  private Thread job;
  private AlertDialog progress;

  public Updates(Home home) { this.home = home; }

  private static final class Release {
    final String version, digest;
    final long size;

    Release(String version, JSONObject asset) throws JSONException, IOException {
      this(version, asset.getString("digest"), asset.getLong("size"));
      if (!UpdatePolicy.download(version).equals(asset.getString("browser_download_url")))
        throw new IOException();
    }

    Release(String version, String digest, long size) throws IOException {
      this.version = version;
      this.digest = digest;
      this.size = size;
      if (!UpdatePolicy.valid(version) || !digest.matches("sha256:[0-9a-f]{64}") || size <= 0 || size > UpdatePolicy.MAX_APK)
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
      try (OutputStream out = new FileOutputStream(tmp)) {
        fetch(UpdatePolicy.download(release.version), out, release.size);
      }
      verify(tmp, release);
      File target = cached(release);
      if (!tmp.renameTo(target)) throw new IOException();
      return target;
    } finally {
      tmp.delete();
    }
  }

  private File cached(Release release) {
    return new File(home.getCacheDir(), "update-" + release.digest.substring(7) + ".apk");
  }

  private void verify(File file, Release release) throws Exception {
    if (!file.isFile() || file.length() != release.size) throw new IOException();
    MessageDigest digest = MessageDigest.getInstance("SHA-256");
    try (InputStream in = new FileInputStream(file)) {
      byte[] buffer = new byte[16384];
      int n;
      while ((n = in.read(buffer)) != -1) {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
        digest.update(buffer, 0, n);
      }
    }
    String hash = String.format(java.util.Locale.ROOT, "%064x", new java.math.BigInteger(1, digest.digest()));
    if (!UpdatePolicy.matches(release.digest, release.size, file.length(), hash))
      throw new SecurityException();
    PackageInfo current = installed();
    PackageInfo apk = home.getPackageManager().getPackageArchiveInfo(
        file.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
    if (!UpdatePolicy.newer(release.version, current.versionName)
        || apk == null || !current.packageName.equals(apk.packageName)
        || !release.version.equals(apk.versionName)
        || apk.getLongVersionCode() <= current.getLongVersionCode()
        || apk.applicationInfo.minSdkVersion > android.os.Build.VERSION.SDK_INT
        || !signer(current).equals(signer(apk))) throw new SecurityException();
  }

  private AlertDialog.Builder dialog(String message) {
    return new AlertDialog.Builder(home).setTitle(R.string.check_updates).setMessage(message);
  }

  private void message(String text) {
    dialog(text).setPositiveButton(android.R.string.ok, null).show();
  }

  public void check() { run(null, false); }

  private void run(Release selected, boolean resume) {
    if (job != null) return;
    progress = dialog(home.getString(resume ? R.string.verifying_update
        : selected == null ? R.string.checking : R.string.downloading))
        .setNegativeButton(R.string.cancel, (d, i) -> cancelWork())
        .setOnCancelListener(d -> cancelWork()).show();
    job = new Thread(() -> {
      Thread worker = Thread.currentThread();
      Runnable next;
      try {
        if (resume) {
          File apk = cached(selected);
          verify(apk, selected);
          next = () -> install(apk, selected, false);
        } else if (selected == null) {
          String current = installed().versionName;
          Release found = latest(current);
          next = () -> offer(current, found);
        } else {
          File apk = download(selected);
          next = () -> install(apk, selected, true);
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
        .setPositiveButton(R.string.download_update, (d, i) -> run(release, false)).show();
  }

  private void install(File apk, Release release, boolean prompt) {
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
                // Fire OS can kill this process as soon as the user grants access.
                if (!pending().edit().clear()
                    .putString("version", release.version).putString("digest", release.digest)
                    .putLong("size", release.size).putInt("task", home.getTaskId())
                    .putInt("boot", boot()).putLong("time", android.os.SystemClock.elapsedRealtime())
                    .commit()) throw new IllegalStateException();
                home.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + home.getPackageName())), SETTINGS);
              } catch (RuntimeException e) {
                pending().edit().clear().commit();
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

  private SharedPreferences pending() {
    return home.getSharedPreferences("pending_update", Context.MODE_PRIVATE);
  }

  private int boot() {
    return Settings.Global.getInt(home.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
  }

  public void resumeIfPending() {
    SharedPreferences state = pending();
    if (!state.contains("time")) return;
    // Consume once before opening another screen. A denial or cancellation must not loop.
    java.util.Map<String, ?> saved = state.getAll();
    if (!state.edit().clear().commit()) return;
    try {
      if (!UpdatePolicy.canResume((Long) saved.get("time"), android.os.SystemClock.elapsedRealtime(),
          (Integer) saved.get("boot"), boot(), (Integer) saved.get("task"), home.getTaskId())) return;
      if (!home.getPackageManager().canRequestPackageInstalls()) return;
      Release release = new Release((String) saved.get("version"), (String) saved.get("digest"),
          (Long) saved.get("size"));
      run(release, true);
    } catch (IOException | RuntimeException e) {
      message(home.getString(R.string.download_failed));
    }
  }

  public void cancelWork() {
    if (job != null) job.interrupt();
    job = null;
    if (progress != null) progress.dismiss();
    progress = null;
  }

}
