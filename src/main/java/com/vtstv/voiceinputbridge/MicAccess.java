// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge;

import com.vtstv.voiceinputbridge.ui.Page;

import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Guides Fire TV users to re-enable microphone access after OS revocation. */
public class MicAccess extends Page {
  public static final String PREF_COOLDOWN = "micPromptAt";
  public static final long COOLDOWN_MS = 6L * 60L * 60L * 1000L;
  private boolean openedSettings;

  public static boolean mayPrompt(Context context) {
    SharedPreferences prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
    long last = prefs.getLong(PREF_COOLDOWN, 0);
    long now = System.currentTimeMillis();
    return last <= 0 || now < last || now - last >= COOLDOWN_MS;
  }

  public static void markPrompted(Context context) {
    context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        .edit()
        .putLong(PREF_COOLDOWN, System.currentTimeMillis())
        .apply();
  }

  public static void clearCooldown(Context context) {
    context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        .edit()
        .remove(PREF_COOLDOWN)
        .apply();
  }

  private boolean permitted() {
    return checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
        == PackageManager.PERMISSION_GRANTED;
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    if (permitted()) {
      finishRestored();
      return;
    }
    getWindow().setLayout(
        (int) (getResources().getDisplayMetrics().widthPixels * 0.72),
        WindowManager.LayoutParams.WRAP_CONTENT);
    setFinishOnTouchOutside(false);
    text("VoiceInputBridge", 14, 0xffffce89);
    TextView title = text(getString(R.string.mic_lost_title), 26, WHITE);
    title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", 0));
    text(getString(R.string.mic_lost_body), 17, GREY).setPadding(0, dp(8), 0, dp(16));
    LinearLayout actions = row();
    Button open = button(actions, getString(R.string.settings), v -> openSettings());
    Button later = button(actions, getString(R.string.later), v -> {
      markPrompted(this);
      finish();
    });
    ((LinearLayout.LayoutParams) later.getLayoutParams()).rightMargin = 0;
    open.requestFocus();
  }

  private void openSettings() {
    openedSettings = true;
    try {
      startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
          Uri.fromParts("package", getPackageName(), null)));
    } catch (ActivityNotFoundException | SecurityException e) {
      toast(getString(R.string.desktop_check));
    }
  }

  private void finishRestored() {
    clearCooldown(this);
    SmartReturn.syncRemote();
    toast(getString(R.string.mic_restored));
    finish();
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (permitted()) {
      finishRestored();
    } else if (openedSettings) {
      // Allow immediate re-prompt if user backed out without toggling Microphone.
      openedSettings = false;
    }
  }
}
