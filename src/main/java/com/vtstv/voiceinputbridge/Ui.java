// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge;

import android.content.Context;
import android.content.res.Configuration;
import java.util.Locale;

final class Ui {
  static final String PREF = "interfaceLanguage";
  static final String[] CODES = {"en", "ru", "de"};
  static final String[] NAMES = {"English", "Русский", "Deutsch"};

  static int index(Context context) {
    String saved = context.getSharedPreferences("settings", Context.MODE_PRIVATE).getString(PREF, "en");
    for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(saved)) return i;
    return 0;
  }

  static Context localized(Context base) {
    Configuration config = new Configuration(base.getResources().getConfiguration());
    config.setLocale(new Locale(CODES[index(base)]));
    return base.createConfigurationContext(config);
  }

  static String language(Context context, String code) {
    if (Language.AUTO.equals(code)) return context.getString(R.string.auto_detect);
    Locale locale = context.getResources().getConfiguration().getLocales().get(0);
    String label = new Locale(code).getDisplayLanguage(locale);
    return label.substring(0, 1).toUpperCase(locale) + label.substring(1);
  }
}
