// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.cloud;

import android.content.SharedPreferences;
import java.io.*;
import java.net.*;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

public final class Models {
  public static final long TTL = 86400000L;

  public static String prefix(boolean google) {
    return google ? "models.gemini." : "models.groq.";
  }

  public static String fallback(boolean google) {
    return google ? "gemini-3.1-flash-lite" : "whisper-large-v3-turbo";
  }

  public static boolean suitable(boolean google, String id) {
    if (!google) return id.matches("whisper-large-v[3-9][0-9]*(?:-turbo)?");
    // ListModels advertises methods but does not guarantee input modalities.
    return id.matches("gemini-(?:2\\.5|[3-9](?:\\.[0-9]+)?)-(?:flash(?:-lite)?|pro)(?:-preview)?(?:-[0-9]{2,4}){0,3}");
  }

  public static boolean fresh(long now, long saved) {
    return saved > 0 && now >= saved && now - saved < TTL;
  }

  public static List<String> options(SharedPreferences prefs, boolean google) {
    List<String> ids = new ArrayList<>();
    for (String id : prefs.getString(prefix(google) + "list", "").split(",")) {
      if (suitable(google, id)) ids.add(id);
    }
    if (ids.isEmpty()) ids.add(fallback(google));
    return ids;
  }

  public static String selected(SharedPreferences prefs, boolean google) {
    String preferred = prefs.getString(prefix(google) + "selected", fallback(google));
    List<String> ids = options(prefs, google);
    return ids.contains(preferred) ? preferred : ids.get(0);
  }

  public static SharedPreferences.Editor clear(SharedPreferences.Editor editor, boolean google) {
    return editor.remove(prefix(google) + "list").remove(prefix(google) + "time")
        .remove(prefix(google) + "selected");
  }

  private static boolean generates(JSONArray methods) {
    if (methods == null) return false;
    for (int i = 0; i < methods.length(); i++) {
      if ("generateContent".equals(methods.optString(i))) return true;
    }
    return false;
  }

  public static List<String> fetch(boolean google, String key) throws Exception {
    if (key.isEmpty()) throw new IOException();
    String base = google
        ? "https://generativelanguage.googleapis.com/v1beta/models?pageSize=100"
        : "https://api.groq.com/openai/v1/models";
    Set<String> ids = new TreeSet<>();
    String token = "";
    int pages = 0;
    do {
      if (++pages > 10 || Thread.interrupted()) throw new InterruptedIOException();
      String url = base + (token.isEmpty() ? "" : "&pageToken=" + URLEncoder.encode(token, "UTF-8"));
      HttpsURLConnection c = (HttpsURLConnection) new URL(url).openConnection();
      try {
        c.setConnectTimeout(8000);
        c.setReadTimeout(10000);
        c.setInstanceFollowRedirects(false);
        c.setUseCaches(false);
        c.setRequestProperty(google ? "x-goog-api-key" : "Authorization", google ? key : "Bearer " + key);
        int code = c.getResponseCode();
        if (code != 200) throw new IOException("HTTP " + code);
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        try (InputStream in = c.getInputStream()) {
          byte[] buf = new byte[4096];
          int n;
          while ((n = in.read(buf)) != -1) {
            if (body.size() + n > 1048576) throw new IOException();
            body.write(buf, 0, n);
          }
        }
        JSONObject page = new JSONObject(body.toString("UTF-8"));
        JSONArray rows = page.getJSONArray(google ? "models" : "data");
        for (int i = 0; i < rows.length(); i++) {
          JSONObject row = rows.getJSONObject(i);
          String id = row.optString(google ? "name" : "id", "");
          if (google) {
            if (!id.startsWith("models/") || !generates(row.optJSONArray("supportedGenerationMethods"))) continue;
            id = id.substring(7);
          } else if (!row.optBoolean("active", true)) continue;
          if (suitable(google, id)) ids.add(id);
        }
        token = google ? page.optString("nextPageToken", "") : "";
      } finally {
        c.disconnect();
      }
    } while (!token.isEmpty());
    if (ids.isEmpty()) throw new IOException();
    List<String> result = new ArrayList<>(ids);
    if (result.remove(fallback(google))) result.add(0, fallback(google));
    return result;
  }
}
