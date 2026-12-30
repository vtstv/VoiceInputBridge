// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.ui;

import com.vtstv.voiceinputbridge.R;
import com.vtstv.voiceinputbridge.cloud.Cloud;
import com.vtstv.voiceinputbridge.cloud.Language;
import com.vtstv.voiceinputbridge.cloud.Models;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.security.keystore.*;
import android.util.Base64;
import android.view.*;
import android.widget.*;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

public abstract class Page extends Activity {
  public static final int MINT = 0xff62e5bf,
      WHITE = 0xfff0f5ff,
      GREY = 0xffadbed1,
      BG = 0xff0a1422,
      PANEL = 0xff1a2c41;
  protected LinearLayout root;
  protected SharedPreferences prefs;
  protected boolean google;

  @Override
  protected void attachBaseContext(Context base) {
    super.attachBaseContext(Ui.localized(base));
  }

  protected int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    prefs = getSharedPreferences("settings", MODE_PRIVATE);
    google = prefs.getBoolean("gemini", false);
    ScrollView scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    scroll.setBackgroundColor(BG);
    root = new LinearLayout(this);
    root.setOrientation(1);
    root.setGravity(Gravity.CENTER_VERTICAL);
    root.setPadding(dp(64), dp(22), dp(64), dp(22));
    scroll.addView(root);
    setContentView(scroll);

  }

  protected void addCredits(LinearLayout footer) {
    final String url = "https://github.com/vtstv";
    footer.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
    footer.addView(new Space(this), new LinearLayout.LayoutParams(0, 1, 1));
    TextView credit = new TextView(this);
    credit.setText("© Murr    ·    ");
    credit.setTextSize(13);
    credit.setTextColor(GREY);
    footer.addView(credit);
    TextView t = new TextView(this);
    t.setText(url);
    t.setTextSize(13);
    t.setTextColor(GREY);
    t.setPadding(0, dp(6), 0, dp(6));
    t.setPaintFlags(t.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
    footer.addView(t);
    t.setFocusable(true);
    t.setOnFocusChangeListener((v, f) -> t.setTextColor(f ? MINT : GREY));
    t.setOnClickListener(
        v -> {
          try {
            startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
          } catch (Exception e) {
            toast(getString(R.string.browser, url));
          }
        });
  }

  public void toast(String msg) {
    Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
  }

  protected TextView text(String s, int size, int color) {
    TextView v = new TextView(this);
    v.setTextSize(size);
    v.setTextColor(color);
    v.setText(s);
    v.setPadding(0, dp(6), 0, dp(6));
    root.addView(v);
    return v;
  }

  protected LinearLayout row() {
    LinearLayout r = new LinearLayout(this);
    root.addView(r);
    return r;
  }

  protected void paint(TextView v, boolean focus) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(focus ? MINT : PANEL);
    d.setCornerRadius(dp(10));
    v.setBackground(d);
    v.setTextColor(focus ? BG : WHITE);
    v.setPadding(dp(16), dp(8), dp(16), dp(8));
  }

  protected Button button(LinearLayout r, String s, View.OnClickListener action) {
    Button v = new Button(this);
    v.setText(s);
    v.setTextSize(17);
    v.setAllCaps(false);
    v.setOnClickListener(action);
    v.setOnFocusChangeListener((a, f) -> paint(v, f));
    paint(v, false);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(50), 1);
    lp.setMargins(0, dp(5), dp(10), dp(5));
    r.addView(v, lp);
    return v;
  }

  protected String language() {
    return Language.resolve(prefs.getString(Language.PREF, Language.DEFAULT));
  }

  protected String provider() {
    return google ? "Gemini" : "GroqCloud";
  }

  protected String vault(String input) throws Exception {
    return vault(prefs, provider(), input);
  }

  public static String vault(SharedPreferences prefs, String provider, String input) throws Exception {
    String alias = "mur." + provider;
    KeyStore store = KeyStore.getInstance("AndroidKeyStore");
    store.load(null);
    if (input == null && !prefs.contains(alias)) return "";
    if (!store.containsAlias(alias)) {
      KeyGenerator g = KeyGenerator.getInstance("AES", "AndroidKeyStore");
      g.init(
          new KeyGenParameterSpec.Builder(
                  alias, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
              .setBlockModes("GCM")
              .setEncryptionPaddings("NoPadding")
              .build());
      g.generateKey();
    }
    java.security.Key key = store.getKey(alias, null);
    Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
    if (input != null) {
      cipher.init(Cipher.ENCRYPT_MODE, key);
      byte[] encrypted = cipher.doFinal(Cloud.utf(input));
      if (!Models.clear(prefs.edit(), provider.equals("Gemini"))
          .putString(
              alias,
              Base64.encodeToString(cipher.getIV(), 2) + "." + Base64.encodeToString(encrypted, 2))
          .commit()) throw new java.io.IOException();
      return "";
    }
    String[] fields = prefs.getString(alias, "").split("\\.");
    cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, Base64.decode(fields[0], 2)));
    return new String(cipher.doFinal(Base64.decode(fields[1], 2)), "UTF-8");
  }
}
