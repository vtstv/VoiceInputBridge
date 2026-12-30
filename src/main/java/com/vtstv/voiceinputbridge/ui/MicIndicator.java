// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.ui;

import com.vtstv.voiceinputbridge.R;
import com.vtstv.voiceinputbridge.SmartReturn;
import com.vtstv.voiceinputbridge.audio.MicTiming;

import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;

// Main thread only. The optional accessibility window never takes input or focus.
public final class MicIndicator {
  private final Handler ui = new Handler(Looper.getMainLooper());
  private WindowManager window;
  private TextView label;
  private Toast toast;
  private long start;
  private final Runnable tick = this::refresh;

  public void show(Context base, long started, TextView inline) {
    hide();
    start = started;
    Context context = Ui.localized(base);
    if (inline != null) {
      label = inline;
    } else {
      window = SmartReturn.indicatorWindow();
      if (window != null) {
        try {
          float scale = context.getResources().getDisplayMetrics().density;
          label = new TextView(context);
          label.setTextSize(17);
          label.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
          label.setGravity(Gravity.CENTER);
          label.setPadding((int) (18 * scale), (int) (10 * scale),
              (int) (18 * scale), (int) (10 * scale));
          label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
          WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
              -2, -2, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
              WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                  | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
              PixelFormat.TRANSLUCENT);
          lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
          lp.y = (int) (135 * scale);
          window.addView(label, lp);
        } catch (RuntimeException unavailable) {
          hide();
        }
      }
      if (label == null) {
        toast = Toast.makeText(context, context.getString(R.string.mic_ready, MicTiming.secondsLeft(0)),
            Toast.LENGTH_LONG);
        toast.show();
        return;
      }
    }
    refresh();
  }

  private void refresh() {
    long elapsed = SystemClock.elapsedRealtime() - start;
    int seconds = MicTiming.secondsLeft(elapsed);
    if (seconds == 0) {
      hide();
      return;
    }
    if (window != null) {
      GradientDrawable background = new GradientDrawable();
      background.setColor(seconds <= 10 ? 0xffffce89 : Page.MINT);
      background.setCornerRadius(28 * label.getResources().getDisplayMetrics().density);
      label.setBackground(background);
      label.setTextColor(Page.BG);
    }
    label.setText(label.getContext().getString(R.string.mic_ready, seconds));
    ui.postDelayed(tick, 1000 - elapsed % 1000);
  }

  public void hide() {
    ui.removeCallbacks(tick);
    if (toast != null) toast.cancel();
    if (window != null && label != null) {
      try {
        window.removeViewImmediate(label);
      } catch (IllegalArgumentException alreadyRemoved) {
        // Fire OS detached the accessibility service.
      }
    }
    toast = null;
    window = null;
    label = null;
  }
}
