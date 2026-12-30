// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.cloud;

import com.vtstv.voiceinputbridge.Dictation;
import com.vtstv.voiceinputbridge.Home;
import com.vtstv.voiceinputbridge.R;
import com.vtstv.voiceinputbridge.ui.Page;

import android.app.AlertDialog;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.spec.MGF1ParameterSpec;
import java.util.Arrays;
import java.util.Locale;
import javax.crypto.Cipher;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;

/** One foreground pairing session. Only the ADB shell may open the local socket. */
public final class KeyImport {
  private final Home home;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private volatile LocalServerSocket server;
  private volatile LocalSocket peer;
  private volatile boolean closed;
  private AlertDialog dialog;
  private final Runnable timeout = this::close;

  public KeyImport(Home home) {
    this.home = home;
  }

  public void start() {
    show(home.getString(R.string.computer), home.getString(R.string.preparing), null);
    ui.postDelayed(timeout, 120000);
    new Thread(this::receive, "KeyImport").start();
  }

  private void show(String title, String message, Runnable save) {
    if (closed) return;
    if (dialog != null) dialog.dismiss();
    AlertDialog.Builder builder = new AlertDialog.Builder(home)
        .setTitle(title).setMessage(message)
        .setOnCancelListener(d -> close())
        .setNegativeButton(home.getString(R.string.cancel), (d, i) -> close());
    if (save != null) builder.setPositiveButton(home.getString(R.string.save), (d, i) -> save.run());
    dialog = builder.create();
    dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    dialog.show();
    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus();
  }

  private void receive() {
    try {
      KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
      generator.initialize(3072);
      KeyPair pair = generator.generateKeyPair();
      byte[] pub = pair.getPublic().getEncoded();
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(pub);
      String code = String.format(Locale.ROOT, "%02X%02X-%02X%02X",
          digest[0], digest[1], digest[2], digest[3]);
      if (closed) return;
      server = new LocalServerSocket(home.getPackageName() + ".setup");
      if (closed) { server.close(); return; }
      ui.post(() -> show(home.getString(R.string.pair), home.getString(R.string.code, code), null));
      peer = server.accept();
      if (closed || peer.getPeerCredentials().getUid() != 2000) throw new IOException();
      peer.setSoTimeout(100000);
      DataOutputStream out = new DataOutputStream(peer.getOutputStream());
      out.writeShort(pub.length);
      out.write(pub);
      out.flush();
      byte[] ciphertext = new byte[384];
      new DataInputStream(peer.getInputStream()).readFully(ciphertext);
      Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPPadding");
      cipher.init(Cipher.DECRYPT_MODE, pair.getPrivate(), new OAEPParameterSpec(
          "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT));
      byte[] clear = cipher.doFinal(ciphertext);
      String payload = new String(clear, StandardCharsets.US_ASCII);
      Arrays.fill(clear, (byte) 0);
      if (!payload.matches("[01][!-~]{12,256}")) throw new IOException();
      boolean google = payload.charAt(0) == '1';
      String key = payload.substring(1);
      if (!Cloud.validKey(google, key)) throw new IOException();
      ui.post(() -> confirm(google, key, code));
    } catch (Exception e) {
      ui.post(() -> {
        if (!closed) home.toast(home.getString(R.string.ended));
        close();
      });
    } finally {
      try { if (server != null) server.close(); } catch (IOException ignored) {}
    }
  }

  private void confirm(boolean google, String key, String code) {
    if (closed) return;
    String provider = google ? "Gemini" : "GroqCloud";
    boolean exists = home.preferences().contains("mur." + provider);
    show(home.getString(R.string.confirm_key, provider), home.getString(R.string.computer_code, code) + "\n"
        + (exists ? home.getString(R.string.replace) : home.getString(R.string.save_new)), () -> {
      try {
        Page.vault(home.preferences(), provider, key);
        Dictation.clearPending();
        home.choose(google);
        home.toast(home.getString(R.string.saved));
        final LocalSocket socket = peer;
        peer = null;
        if (socket != null) {
          new Thread(() -> {
            try { socket.getOutputStream().write(1); } catch (IOException ignored) {}
            try { socket.close(); } catch (IOException ignored) {}
          }, "KeyImportAck").start();
        }
      } catch (Exception e) {
        home.toast(home.getString(R.string.storage));
      } finally {
        close();
      }
    });
  }

  public void close() {
    closed = true;
    ui.removeCallbacks(timeout);
    if (dialog != null) dialog.dismiss();
    dialog = null;
    final LocalSocket p = peer;
    final LocalServerSocket s = server;
    peer = null;
    server = null;
    if (p != null || s != null) {
      new Thread(() -> {
        try { if (p != null) p.close(); } catch (IOException ignored) {}
        try { if (s != null) s.close(); } catch (IOException ignored) {}
      }, "KeyImportClose").start();
    }
  }
}
