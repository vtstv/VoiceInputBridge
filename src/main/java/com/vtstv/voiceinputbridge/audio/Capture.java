// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.audio;

import com.vtstv.voiceinputbridge.cloud.Cloud;

import android.media.*;
import android.os.SystemClock;

public final class Capture {
  public static final class Unclear extends IllegalStateException {}

  public static final class TimedOut extends IllegalStateException {}

  public static final class Cancelled extends IllegalStateException {}

  public volatile boolean closed, finishAudio;

  public byte[] read(java.util.function.LongConsumer ready, Runnable started) {
    return read(ready, started, MicTiming.WAIT_MS);
  }

  public byte[] read(java.util.function.LongConsumer ready, Runnable started, long waitMs) {
    byte[] audio = new byte[32000 * MicTiming.RECORD_SECONDS];
    int n = 0, peak = 0;
    try {
      AudioRecord rec =
          new AudioRecord(
              MediaRecorder.AudioSource.VOICE_RECOGNITION,
              16000,
              AudioFormat.CHANNEL_IN_MONO,
              AudioFormat.ENCODING_PCM_16BIT,
              Math.max(16384, AudioRecord.getMinBufferSize(16000, 16, 2)));
      try {
        if (closed) return null;
        rec.startRecording();
        if (rec.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING)
          throw new IllegalStateException();
        long start = SystemClock.elapsedRealtime(), last = start;
        ready.accept(start);
        android.util.Log.i("VoiceInputBridge", "Waiting for remote");
        while (!closed && !finishAudio && n < audio.length) {
          long now = SystemClock.elapsedRealtime();
          if ((n == 0 && now - start >= waitMs) || MicTiming.finished(now - start, now - last, n > 0))
            break;
          int count =
              rec.read(audio, n, Math.min(3200, audio.length - n), AudioRecord.READ_NON_BLOCKING);
          if (count < 0) throw new IllegalStateException();
          if (count > 0) {
            if (n == 0) started.run();
            last = now;
            for (int i = n; i < n + count - 1; i += 2)
              peak =
                  Math.max(peak, Math.abs((int) (short) ((audio[i] & 255) | (audio[i + 1] << 8))));
            n += count;
          }
          SystemClock.sleep(15);
        }
      } finally {
        rec.release();
      }
    } catch (Exception e) {
      throw new IllegalStateException();
    }
    if (closed) return null;
    if (n == 0) throw finishAudio ? new Cancelled() : new TimedOut();
    if (n < 10000 || peak < 45) {
      throw new Unclear();
    }
    return Cloud.wav(audio, n);
  }
}
