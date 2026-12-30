// © Murr · https://github.com/vtstv
package com.vtstv.voiceinputbridge.cloud;

import java.nio.*;
import java.util.Arrays;

public final class WavTest {
  public static void main(String[] args) {
    for (int n : new int[] {10000, 32000, 384000}) {
      byte[] pcm = new byte[384000];
      Arrays.fill(pcm, (byte) 7);
      byte[] data = Cloud.wav(pcm, n);
      ByteBuffer b = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
      if (data.length != 44 + n
          || b.getInt(4) != 36 + n
          || b.getShort(20) != 1
          || b.getShort(22) != 1
          || b.getInt(24) != 16000
          || b.getInt(28) != 32000
          || b.getShort(34) != 16
          || b.getInt(40) != n
          || !Arrays.equals(Arrays.copyOfRange(data, 44, 44 + n), Arrays.copyOf(pcm, n)))
        throw new AssertionError();
    }
    System.out.println("WAV checks passed.");
  }
}
