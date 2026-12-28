// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge;

import android.app.AlertDialog;
import android.content.*;
import android.os.*;
import android.speech.RecognizerIntent;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.List;

public class Home extends Page {
  private KeyImport pairing;
  TextView status;
  Button languageButton, modeButton, modelButton, reload;
  private Thread loading;
  private String attempted;
  EditText entry, search;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    status = text("", 25, WHITE);
    LinearLayout providers = row();
    button(providers, "GroqCloud", v -> choose(false));
    button(providers, "Gemini", v -> choose(true));
    LinearLayout models = row();
    modelButton = button(models, "", v -> pickModel());
    reload = button(models, "Refresh models", v -> loadModels(true));
    LinearLayout options = row();
    languageButton = button(options, "", v -> pickLanguage());
    modeButton =
        button(
            options,
            "",
            v -> {
              boolean smart = prefs.getBoolean(SmartReturn.PREF, false);
              boolean nextSmart = prefs.getBoolean(Dictation.TWO_STEP, false);
              Dictation.clearPending();
              prefs
                  .edit()
                  .putBoolean(Dictation.TWO_STEP, !smart && !nextSmart)
                  .putBoolean(SmartReturn.PREF, nextSmart)
                  .apply();
              refresh();
              toast(
                  nextSmart
                      ? (SmartReturn.connected()
                          ? "Universal Smart Return is ready."
                          : "Enable VoiceInputBridge Smart Return in Accessibility first.")
                      : smart
                          ? "Automatic insertion enabled."
                          : "Tap the LeanKey mic again within 45 seconds to insert.");
            });
    entry = field("Enter API key", true);
    LinearLayout actions = row();
    button(actions, "Save key", v -> save());
    button(
        actions,
        "Remove key",
        v -> {
          entry.setText("");
          Dictation.clearPending();
          Models.clear(prefs.edit(), google).remove("mur." + provider()).apply();
          refresh();
        });
    Button test =
        button(
            actions,
            "Test voice",
            v -> {
              if (entry.length() > 0 && !save()) return;
              if (!prefs.contains("mur." + provider())) {
                toast("Save your API key first.");
                return;
              }
              startActivityForResult(
                  new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).setPackage(getPackageName()),
                  1);
            });
    search = field("Try the microphone on your keyboard here", false);
    text(
        "Only the selected provider receives audio. Alexa may also process remote input.",
        14,
        GREY);
    footer();
    refresh();
    test.requestFocus();
    if (b == null) startPairing(getIntent());
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    startPairing(intent);
  }

  private void startPairing(Intent intent) {
    if (pairing != null) pairing.close();
    if ((getPackageName() + ".PAIR").equals(intent.getAction())) {
      pairing = new KeyImport(this);
      pairing.start();
    }
  }

  @Override
  protected void onPause() {
    if (pairing != null) pairing.close();
    super.onPause();
  }

  EditText field(String hint, boolean secret) {
    EditText e = new EditText(this);
    e.setSingleLine();
    e.setTextSize(16);
    e.setHint(hint);
    e.setHintTextColor(GREY);
    e.setInputType(
        InputType.TYPE_CLASS_TEXT
            | (secret
                ? InputType.TYPE_TEXT_VARIATION_PASSWORD | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                : 0));
    e.setSaveEnabled(false);
    e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
    e.setImeOptions(
        android.view.inputmethod.EditorInfo.IME_ACTION_DONE
            | android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
    e.setTextColor(WHITE);
    e.setOnFocusChangeListener(
        (v, f) ->
            e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(f ? MINT : GREY)));
    root.addView(e, -1, dp(52));
    return e;
  }

  void pickLanguage() {
    List<String> codes = Language.options();
    String[] labels = new String[codes.size()];
    for (int i = 0; i < codes.size(); i++) {
      String code = codes.get(i);
      labels[i] = Language.label(code) + (i == 0 ? "" : "   ·   " + code);
    }
    int current = codes.indexOf(language());
    AlertDialog dialog =
        new AlertDialog.Builder(this)
            .setTitle("Dictation language")
            .setSingleChoiceItems(
                labels,
                current,
                (d, i) -> {
                  Dictation.clearPending();
                  prefs.edit().putString(Language.PREF, codes.get(i)).apply();
                  refresh();
                  d.dismiss();
                  languageButton.requestFocus();
                })
            .create();
    dialog.setOnKeyListener(
        (d, key, event) -> {
          if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
          if (event.getAction() == KeyEvent.ACTION_DOWN) {
            ListView list = dialog.getListView();
            int next =
                list.getSelectedItemPosition() + (key == KeyEvent.KEYCODE_DPAD_LEFT ? -5 : 5);
            list.setSelection(Math.max(0, Math.min(next, codes.size() - 1)));
          }
          return true;
        });
    dialog.show();
    dialog.getListView().requestFocus();
    dialog.getListView().setSelection(current);
  }

  private void pickModel() {
    boolean g = google;
    List<String> ids = Models.options(prefs, g);
    int current = ids.indexOf(Models.selected(prefs, g));
    AlertDialog dialog = new AlertDialog.Builder(this)
        .setTitle(provider() + " dictation model")
        .setSingleChoiceItems(ids.toArray(new String[0]), current, (d, i) -> {
          d.dismiss();
          if (google != g || !Models.options(prefs, g).contains(ids.get(i))) {
            toast("Model list changed. Select again.");
            return;
          }
          Dictation.clearPending();
          prefs.edit().putString(Models.prefix(g) + "selected", ids.get(i)).apply();
          refresh();
          modelButton.requestFocus();
        }).create();
    dialog.show();
    dialog.getListView().requestFocus();
    dialog.getListView().setSelection(current);
  }

  private void loadModels(boolean manual) {
    boolean g = google;
    String name = provider();
    String credential = prefs.getString("mur." + name, "");
    String prefix = Models.prefix(g);
    if (!credential.equals(attempted)) {
      if (loading != null) loading.interrupt();
      loading = null;
      attempted = null;
      reload.setText("Refresh models");
    }
    if (credential.isEmpty()) {
      if (manual) toast("Save your API key first.");
      return;
    }
    if (loading != null) return;
    if (!manual && (credential.equals(attempted)
        || Models.fresh(System.currentTimeMillis(), prefs.getLong(prefix + "time", 0)))) return;
    attempted = credential;
    reload.setText("Loading models…");
    loading = new Thread(() -> {
      Thread job = Thread.currentThread();
      List<String> found = null;
      try {
        found = Models.fetch(g, Page.vault(prefs, name, null));
      } catch (Exception ignored) {
        // Keep the last complete catalog on network, account or parsing errors.
      }
      List<String> ids = found;
      runOnUiThread(() -> {
        if (loading != job || isDestroyed() || isFinishing()) return;
        loading = null;
        reload.setText("Refresh models");
        if (g != google || !credential.equals(prefs.getString("mur." + name, ""))) return;
        if (ids == null) {
          toast("Could not refresh models. Check your key or connection.");
          return;
        }
        String previous = Models.selected(prefs, g);
        String selected = ids.contains(previous) ? previous : ids.get(0);
        prefs.edit().putString(prefix + "list", TextUtils.join(",", ids))
            .putLong(prefix + "time", System.currentTimeMillis())
            .putString(prefix + "selected", selected).apply();
        android.util.Log.i("VoiceInputBridge", name + " models loaded: " + ids.size());
        if (!selected.equals(previous)) toast("Model unavailable. Selected " + selected);
        else if (manual) toast("Models updated.");
        refresh();
      });
    });
    loading.start();
  }

  @Override
  protected void onDestroy() {
    if (loading != null) loading.interrupt();
    loading = null;
    super.onDestroy();
  }

  void refresh() {
    modelButton.setText("Model   /   " + Models.selected(prefs, google));
    loadModels(false);
    modeButton.setText(
        "Insertion   /   "
            + (prefs.getBoolean(SmartReturn.PREF, false)
                ? "Universal Smart Return"
                : prefs.getBoolean(Dictation.TWO_STEP, false) ? "Two-step" : "Automatic"));
    languageButton.setText("Dictation language   /   " + Language.label(language()));
    boolean saved = prefs.contains("mur." + provider());
    status.setText(provider() + (saved ? "   ·   Key saved" : "   ·   API key required"));
    entry.setHint((saved ? "Replace " : "Enter ") + provider() + " API key");
  }

  void choose(boolean g) {
    if (google != g) Dictation.clearPending();
    if (google != g) entry.setText("");
    google = g;
    prefs.edit().putBoolean("gemini", g).apply();
    refresh();
  }

  boolean save() {
    String k = entry.getText().toString().trim();
    if (!k.matches("[!-~]{12,256}") || google == k.startsWith("gsk_")) {
      toast("Check the key and selected provider.");
      return false;
    }
    try {
      vault(k);
      Dictation.clearPending();
      entry.setText("");
      refresh();
      return true;
    } catch (Exception e) {
      toast("Secure key storage unavailable.");
      return false;
    }
  }

  protected void onActivityResult(int code, int result, Intent data) {
    super.onActivityResult(code, result, data);
    if (result == RESULT_OK && data != null) {
      search.setText(data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS).get(0));
      android.util.Log.i("VoiceInputBridge", "Test field received result");
    }
  }
}
