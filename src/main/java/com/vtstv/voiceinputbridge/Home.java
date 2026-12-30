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
  private final Updates updates = new Updates(this);
  private Setting providerRow, keyRow, modelRow, languageRow, modeRow;
  private TextView notice;
  private Button test, permissions, remote, remoteAlways, quickMode;
  private TextView keyboardTitle;
  private Thread loading;
  private String attempted;
  private EditText search;
  private AlertDialog keyDialog;

  private final class Setting extends LinearLayout {
    final TextView label, value, arrow;

    Setting(LinearLayout parent, String title, Runnable open) {
      super(Home.this);
      setGravity(Gravity.CENTER_VERTICAL);
      setFocusable(true);
      setOnClickListener(v -> open.run());
      setPadding(dp(18), 0, dp(18), 0);
      LinearLayout copy = new LinearLayout(Home.this);
      copy.setOrientation(VERTICAL);
      addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
      label = caption(copy, title, 13, GREY);
      value = caption(copy, "", 18, WHITE);
      value.setSingleLine();
      value.setEllipsize(TextUtils.TruncateAt.END);
      arrow = caption(this, "›", 26, GREY);
      arrow.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
      setOnFocusChangeListener((v, focused) -> highlight(focused));
      highlight(false);
      parent.addView(this, -1, dp(64));
    }

    void highlight(boolean focused) {
      setBackground(focused ? surface(MINT, MINT, 10) : null);
      label.setTextColor(focused ? 0xff154940 : GREY);
      value.setTextColor(focused ? BG : WHITE);
      arrow.setTextColor(focused ? BG : GREY);
    }
  }

  private android.graphics.drawable.GradientDrawable surface(int start, int end, int radius) {
    android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable(
        android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[] {start, end});
    shape.setCornerRadius(dp(radius));
    return shape;
  }

  private TextView caption(LinearLayout parent, String title, int size, int color) {
    TextView t = new TextView(this);
    t.setText(title);
    t.setTextSize(size);
    t.setTextColor(color);
    parent.addView(t);
    return t;
  }

  private LinearLayout panel(LinearLayout parent, float weight, int inset, int start) {
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(dp(inset), dp(inset), dp(inset), dp(inset));
    box.setBackground(surface(start, 0xff132338, 16));
    parent.addView(box, new LinearLayout.LayoutParams(0, -1, weight));
    return box;
  }

  private void waveform(LinearLayout parent, int scale) {
    LinearLayout wave = new LinearLayout(this);
    wave.setGravity(Gravity.CENTER_VERTICAL);
    for (int height : new int[] {5, 12, 21, 10, 16, 7}) {
      View bar = new View(this);
      bar.setBackground(surface(MINT, 0xff48bccc, 3));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(3 * scale), dp(height * scale));
      lp.rightMargin = dp(3 * scale);
      wave.addView(bar, lp);
    }
    parent.addView(wave);
  }

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    root.setPadding(dp(48), dp(20), dp(48), dp(20));
    LinearLayout header = row();
    header.setGravity(Gravity.CENTER_VERTICAL);
    waveform(header, 1);
    TextView brand = caption(header, "VoiceInputBridge", 25, WHITE);
    brand.setPadding(dp(10), 0, 0, 0);
    brand.setTypeface(android.graphics.Typeface.create("sans-serif-medium", 0));
    header.addView(new Space(this), new LinearLayout.LayoutParams(0, 1, 1));
    notice = caption(header, "", 14, MINT);

    LinearLayout body = row();
    body.setBaselineAligned(false);
    LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, dp(348));
    layout.setMargins(0, dp(20), 0, dp(12));
    body.setLayoutParams(layout);
    LinearLayout settings = panel(body, 54, 14, 0xff192e43);
    providerRow = new Setting(settings, getString(R.string.provider), () ->
        select(getString(R.string.provider), new String[] {"GroqCloud", "Gemini"}, google ? 1 : 0,
            i -> choose(i == 1)));
    keyRow = new Setting(settings, getString(R.string.api_key), this::editKey);
    modelRow = new Setting(settings, getString(R.string.model), this::pickModel);
    languageRow = new Setting(settings, getString(R.string.speech_language), this::pickLanguage);
    modeRow = new Setting(settings, getString(R.string.insertion), this::pickMode);

    body.addView(new Space(this), dp(20), 1);
    LinearLayout preview = panel(body, 46, 24, 0xff153e48);
    TextView heading = caption(preview, getString(R.string.voice_test), 24, WHITE);
    heading.setTypeface(brand.getTypeface());
    caption(preview, getString(R.string.instructions), 15, 0xffc4d6e0)
        .setPadding(0, dp(6), 0, dp(12));
    LinearLayout action = new LinearLayout(this);
    preview.addView(action);
    test = button(action, getString(R.string.test), v -> {
      if (!prefs.contains("mur." + provider())) {
        editKey();
        return;
      }
      startActivityForResult(
          new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).setPackage(getPackageName()), 1);
    });
    quickMode = button(action, getString(R.string.quick_off), v -> toggleQuick());
    quickMode.setSingleLine();
    quickMode.setAutoSizeTextTypeUniformWithConfiguration(11, 16, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    ((LinearLayout.LayoutParams) quickMode.getLayoutParams()).rightMargin = 0;
    preview.addView(new Space(this), new LinearLayout.LayoutParams(-1, 0, 1));
    keyboardTitle = caption(preview, "LeanKey", 15, MINT);
    search = field(getString(R.string.keyboard), false);
    preview.addView(search, -1, dp(48));
    LinearLayout remoteRow = new LinearLayout(this);
    preview.addView(remoteRow);
    remote = button(remoteRow, getString(R.string.remote_start), v -> startRemote());
    remote.setSingleLine();
    remote.setAutoSizeTextTypeUniformWithConfiguration(11, 16, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    remoteAlways = button(remoteRow, getString(R.string.remote_always_off), v -> toggleAlways());
    remoteAlways.setSingleLine();
    remoteAlways.setAutoSizeTextTypeUniformWithConfiguration(11, 16, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    ((LinearLayout.LayoutParams) remoteAlways.getLayoutParams()).rightMargin = 0;
    caption(preview, getString(R.string.privacy), 13, GREY)
        .setPadding(0, dp(10), 0, 0);
    LinearLayout bottom = row();
    LinearLayout updateRow = new LinearLayout(this);
    bottom.addView(updateRow, dp(198), -2);
    Button update = button(updateRow, getString(R.string.check_updates), v -> updates.check());
    update.setTextSize(14);
    update.setSingleLine();
    update.setAutoSizeTextTypeUniformWithConfiguration(11, 14, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    LinearLayout checks = new LinearLayout(this);
    bottom.addView(checks, dp(176), -2);
    permissions = button(checks, getString(R.string.permissions), v -> showPermissions());
    permissions.setTextSize(14);
    permissions.setSingleLine();
    LinearLayout languages = new LinearLayout(this);
    bottom.addView(languages, dp(232), -2);
    addCredits(bottom);
    Button uiLanguage = button(languages, getString(R.string.ui_language) + "  ·  "
        + Ui.NAMES[Ui.index(this)], v -> select(getString(R.string.ui_language),
            Ui.NAMES, Ui.index(this), i -> {
              if (i == Ui.index(this)) return;
              prefs.edit().putString(Ui.PREF, Ui.CODES[i]).apply();
              recreate();
            }));
    uiLanguage.setTextSize(14);
    uiLanguage.setSingleLine();
    ((LinearLayout.LayoutParams) uiLanguage.getLayoutParams()).rightMargin = 0;
    refresh();
    (hasKey() ? test : providerRow).requestFocus();
    if (b == null) startPairing(getIntent());
  }

  private boolean hasKey() {
    return prefs.contains("mur." + provider());
  }

  private void select(String title, String[] choices, int current, java.util.function.IntConsumer pick) {
    AlertDialog dialog = new AlertDialog.Builder(this).setTitle(title)
        .setSingleChoiceItems(choices, current, (d, i) -> {
          d.dismiss();
          pick.accept(i);
        }).create();
    dialog.show();
    dialog.getListView().requestFocus();
    dialog.getListView().setSelection(current);
  }

  private String[] modes() {
    return new String[] {getString(R.string.automatic), getString(R.string.two_step), getString(R.string.smart)};
  }

  private int mode() {
    return prefs.getBoolean(SmartReturn.PREF, true) ? 2
        : prefs.getBoolean(Dictation.TWO_STEP, false) ? 1 : 0;
  }

  private void startRemote() {
    if (!hasKey()) { editKey(); return; }
    if (!granted(getPackageName(), AUDIO)) { showPermissions(); return; }
    if (!SmartReturn.connected()) { toast(getString(R.string.enable)); return; }
    new AlertDialog.Builder(this).setTitle(R.string.remote_title)
        .setMessage(getString(R.string.remote_warning, provider()))
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(R.string.remote_start, (d, i) -> {
          if (SmartReturn.startRemote()) finish();
          else toast(getString(R.string.enable));
        }).show();
  }

  private void toggleAlways() {
    if (prefs.getBoolean(AmazonInput.PREF_ALWAYS, true)) {
      prefs.edit().putBoolean(AmazonInput.PREF_ALWAYS, false).apply();
      SmartReturn.stopRemote();
      keyboardMode();
      return;
    }
    if (!AmazonInput.supportedIme(this)) return;
    if (!hasKey()) { editKey(); return; }
    if (!granted(getPackageName(), AUDIO)) { showPermissions(); return; }
    if (!SmartReturn.connected()) { toast(getString(R.string.enable)); return; }
    new AlertDialog.Builder(this).setTitle(R.string.remote_always_title)
        .setMessage(getString(R.string.remote_always_warning, provider()))
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(R.string.remote_always_enable, (d, i) -> {
          prefs.edit().putBoolean(AmazonInput.PREF_ALWAYS, true).apply();
          SmartReturn.syncRemote();
          keyboardMode();
          finish();
        }).show();
  }

  private void toggleQuick() {
    if (prefs.getBoolean(QuickSearchPolicy.PREF, true)) {
      prefs.edit().putBoolean(QuickSearchPolicy.PREF, false).apply();
      keyboardMode();
      return;
    }
    new AlertDialog.Builder(this).setTitle(R.string.quick_title)
        .setMessage(getString(R.string.quick_warning, provider()))
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(R.string.quick_enable, (d, i) -> {
          prefs.edit().putBoolean(QuickSearchPolicy.PREF, true).apply();
          keyboardMode();
        }).show();
  }

  private void keyboardMode() {
    quickMode.setText(getString(prefs.getBoolean(QuickSearchPolicy.PREF, true)
        ? R.string.quick_on : R.string.quick_off));
    boolean amazon = AmazonInput.selected(this);
    boolean always = prefs.getBoolean(AmazonInput.PREF_ALWAYS, true);
    keyboardTitle.setText(amazon ? getString(R.string.remote_title) : "LeanKey");
    search.setVisibility(amazon ? View.GONE : View.VISIBLE);
    ((View)remote.getParent()).setVisibility(amazon || always ? View.VISIBLE : View.GONE);
    remote.setVisibility(amazon && !always ? View.VISIBLE : View.GONE);
    remoteAlways.setVisibility(amazon || always ? View.VISIBLE : View.GONE);
    remoteAlways.setText(getString(always ? R.string.remote_always_on : R.string.remote_always_off));
    modeRow.label.setText(amazon ? getString(R.string.remote_title) : getString(R.string.insertion));
    modeRow.value.setText(amazon ? getString(R.string.smart) : modes()[mode()]);
    modeRow.setFocusable(!amazon);
    modeRow.setClickable(!amazon);
    modeRow.arrow.setVisibility(amazon ? View.INVISIBLE : View.VISIBLE);
  }

  private void pickMode() {
    if (AmazonInput.selected(this)) { toggleAlways(); return; }
    select(getString(R.string.insertion), modes(), mode(), i -> {
      Dictation.clearPending();
      prefs.edit().putBoolean(Dictation.TWO_STEP, i == 1)
          .putBoolean(SmartReturn.PREF, i == 2).apply();
      refresh();
      if (i == 2 && !SmartReturn.connected()) toast(getString(R.string.enable));
      if (i == 1) toast(getString(R.string.repeat));
    });
  }

  private void editKey() {
    EditText entry = field(getString(hasKey() ? R.string.replace_key : R.string.enter_key, provider()), true);
    FrameLayout container = new FrameLayout(this);
    container.setPadding(dp(24), dp(12), dp(24), dp(12));
    container.addView(entry, -1, dp(52));
    AlertDialog.Builder builder = new AlertDialog.Builder(this)
        .setTitle(getString(R.string.key_title, provider()))
        .setView(container)
        .setNegativeButton(getString(R.string.cancel), null)
        .setPositiveButton(getString(R.string.save), null);
    if (hasKey()) builder.setNeutralButton(getString(R.string.remove), (d, i) -> confirmRemoval());
    AlertDialog dialog = builder.create();
    keyDialog = dialog;
    dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    dialog.setOnDismissListener(d -> {
      entry.setText("");
      keyDialog = null;
    });
    dialog.show();
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
      if (save(entry)) {
        dialog.dismiss();
        toast(getString(R.string.saved));
      }
    });
    entry.requestFocus();
  }

  private void confirmRemoval() {
    String name = provider();
    AlertDialog dialog = new AlertDialog.Builder(this)
        .setTitle(getString(R.string.remove_title, name))
        .setMessage(getString(R.string.clear))
        .setNegativeButton(getString(R.string.cancel), null)
        .setPositiveButton(getString(R.string.remove), (d, i) -> {
          if (!name.equals(provider())) return;
          Dictation.clearPending();
          Models.clear(prefs.edit(), google).remove("mur." + name).apply();
          refresh();
        }).show();
    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus();
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    if (keyDialog != null) keyDialog.dismiss();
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
    SmartReturn.observeConnection(null);
    updates.cancelWork();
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
    return e;
  }

  void pickLanguage() {
    List<String> codes = Language.options();
    String[] labels = new String[codes.size()];
    for (int i = 0; i < codes.size(); i++) {
      String code = codes.get(i);
      labels[i] = Ui.language(this, code) + (i == 0 ? "" : "   ·   " + code);
    }
    int current = codes.indexOf(language());
    AlertDialog dialog =
        new AlertDialog.Builder(this)
            .setTitle(getString(R.string.speech_language))
            .setSingleChoiceItems(
                labels,
                current,
                (d, i) -> {
                  Dictation.clearPending();
                  prefs.edit().putString(Language.PREF, codes.get(i)).apply();
                  refresh();
                  d.dismiss();
                  languageRow.requestFocus();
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
        .setTitle(getString(R.string.model_title, provider()))
        .setPositiveButton(getString(R.string.refresh), (d, i) -> loadModels(true))
        .setSingleChoiceItems(ids.toArray(new String[0]), current, (d, i) -> {
          d.dismiss();
          if (google != g || !Models.options(prefs, g).contains(ids.get(i))) {
            toast(getString(R.string.changed));
            return;
          }
          Dictation.clearPending();
          prefs.edit().putString(Models.prefix(g) + "selected", ids.get(i)).apply();
          refresh();
          modelRow.requestFocus();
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
      updateNotice();
    }
    if (credential.isEmpty()) {
      if (manual) toast(getString(R.string.save_first));
      return;
    }
    if (loading != null) return;
    if (!manual && (credential.equals(attempted)
        || Models.fresh(System.currentTimeMillis(), prefs.getLong(prefix + "time", 0)))) return;
    attempted = credential;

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
        updateNotice();
        if (g != google || !credential.equals(prefs.getString("mur." + name, ""))) return;
        if (ids == null) {
          toast(getString(R.string.refresh_failed));
          return;
        }
        String previous = Models.selected(prefs, g);
        String selected = ids.contains(previous) ? previous : ids.get(0);
        prefs.edit().putString(prefix + "list", TextUtils.join(",", ids))
            .putLong(prefix + "time", System.currentTimeMillis())
            .putString(prefix + "selected", selected).apply();
        android.util.Log.i("VoiceInputBridge", name + " models loaded: " + ids.size());
        if (!selected.equals(previous)) toast(getString(R.string.fallback, selected));
        else if (manual) toast(getString(R.string.updated));
        refresh();
      });
    });
    updateNotice();
    loading.start();
  }

  @Override
  protected void onDestroy() {
    if (loading != null) loading.interrupt();
    loading = null;
    updates.cancelWork();
    super.onDestroy();
  }

  private static final String KEYBOARD = "org.liskovsoft.androidtv.rukeyboard";
  private static final String AUDIO = android.Manifest.permission.RECORD_AUDIO;
  private static final int REQUEST_MIC = 12;

  private void openPermissions(String pkg) {
    try {
      startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
          android.net.Uri.fromParts("package", pkg, null)));
    } catch (ActivityNotFoundException | SecurityException e) {
      toast(getString(R.string.desktop_check));
    }
  }

  private boolean granted(String pkg, String permission) {
    return getPackageManager().checkPermission(permission, pkg)
        == android.content.pm.PackageManager.PERMISSION_GRANTED;
  }

  private String permissionLine(String app, int label, boolean allowed) {
    return app + " · " + getString(label) + " — "
        + getString(allowed ? R.string.allowed : R.string.denied);
  }

  private final class PermissionReport {
    final boolean own = granted(getPackageName(), AUDIO);
    boolean keyboardMissing;
    boolean absent;
    final StringBuilder report = new StringBuilder(permissionLine("VoiceInputBridge", R.string.microphone, own));

    PermissionReport() {
      if (AmazonInput.selected(Home.this)) return;
      try {
        String[] requested = getPackageManager().getPackageInfo(KEYBOARD,
            android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions;
        String[] names = {AUDIO, android.Manifest.permission.READ_EXTERNAL_STORAGE,
            android.Manifest.permission.WRITE_EXTERNAL_STORAGE};
        int[] labels = {R.string.microphone, R.string.read_files, R.string.write_files};
        for (int i = 0; i < names.length; i++) {
          if (i > 0 && (requested == null || !java.util.Arrays.asList(requested).contains(names[i]))) continue;
          boolean allowed = granted(KEYBOARD, names[i]);
          keyboardMissing |= !allowed;
          report.append("\n").append(permissionLine("LeanKey", labels[i], allowed));
        }
      } catch (android.content.pm.PackageManager.NameNotFoundException e) {
        absent = true;
        report.append("\n").append(getString(R.string.no_keyboard));
      }
    }
  }

  private void showPermissions() {
    PermissionReport state = new PermissionReport();
    boolean own = state.own;
    boolean keyboardMissing = state.keyboardMissing;
    StringBuilder report = state.report;
    if (keyboardMissing || !own) report.append("\n\n").append(getString(R.string.desktop_check));
    AlertDialog.Builder dialog = new AlertDialog.Builder(this).setTitle(R.string.permissions)
        .setMessage(report).setNegativeButton(android.R.string.cancel, null);
    if (!own) {
      dialog.setPositiveButton(R.string.ask_mic, (d, i) -> requestPermissions(new String[] {AUDIO}, REQUEST_MIC));
      dialog.setNeutralButton(R.string.settings, (d, i) -> openPermissions(getPackageName()));
    } else if (keyboardMissing) {
      dialog.setPositiveButton(R.string.keyboard_settings, (d, i) -> openPermissions(KEYBOARD));
    }
    dialog.show();
  }

  @Override
  public void onRequestPermissionsResult(int code, String[] names, int[] results) {
    super.onRequestPermissionsResult(code, names, results);
    if (code == REQUEST_MIC && !isFinishing() && !isDestroyed()) {
      updateNotice();
      showPermissions();
    }
  }

  private void updateNotice() {
    if (permissions != null) {
      PermissionReport state = new PermissionReport();
      boolean missing = !state.own || state.keyboardMissing || state.absent;
      permissions.setText(getString(missing ? R.string.check_access : R.string.permissions));
      if (missing) {
        notice.setTextColor(0xffffce89);
        notice.setText(R.string.check_access);
        return;
      }
    }
    boolean needsAccess = (AmazonInput.selected(this) || mode() == 2) && !SmartReturn.connected();
    notice.setTextColor(!hasKey() || needsAccess ? 0xffffce89 : MINT);
    notice.setText(!hasKey() ? getString(R.string.required) : loading != null ? getString(R.string.loading)
        : needsAccess ? getString(R.string.access) : getString(R.string.status, provider()));
  }

  @Override
  protected void onResume() {
    super.onResume();
    SmartReturn.returnToHome();
    keyboardMode();
    SmartReturn.observeConnection(this::updateNotice);
    updates.resumeIfPending();
    updateNotice();
  }

  void refresh() {
    providerRow.value.setText(provider());
    keyRow.value.setText(hasKey() ? getString(R.string.manage) : getString(R.string.add));
    modelRow.value.setText(Models.selected(prefs, google));
    languageRow.value.setText(Ui.language(this, language()));
    keyboardMode();
    test.setText(hasKey() ? getString(R.string.test) : getString(R.string.add_api));
    loadModels(false);
    updateNotice();
  }

  void choose(boolean g) {
    if (google != g) Dictation.clearPending();
    google = g;
    prefs.edit().putBoolean("gemini", g).apply();
    refresh();
  }

  boolean save(EditText entry) {
    String k = entry.getText().toString().trim();
    if (!Cloud.validKey(google, k)) {
      toast(getString(R.string.check_key));
      return false;
    }
    try {
      vault(k);
      Dictation.clearPending();
      entry.setText("");
      refresh();
      return true;
    } catch (Exception e) {
      toast(getString(R.string.storage));
      return false;
    }
  }

  protected void onActivityResult(int code, int result, Intent data) {
    super.onActivityResult(code, result, data);
    if (code == 1 && result == RESULT_OK && data != null) {
      java.util.ArrayList<String> matches = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
      if (matches != null && !matches.isEmpty()) {
        search.setText(matches.get(0));
        android.util.Log.i("VoiceInputBridge", "Test field received result");
      }
    }
  }
}
