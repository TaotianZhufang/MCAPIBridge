package org.taskchou.mcapibridge.protocol;

import org.taskchou.mcapibridge.LegacyFrames;

import java.util.Arrays;
import java.util.Random;

public final class LegacyTest {
    public static void main(String[] args) {
        var decoder = new LegacyFrames();
        for (int size : new int[]{1, 524288, 524289, 2_097_152, 3_451_000, Request.MAX_IMAGE}) {
            var bytes = new byte[size];
            new Random(size).nextBytes(bytes);
            int[] received = new int[1];
            LegacyFrames.send(bytes, 10, (stamp, chunk) -> {
                if (chunk.length > LegacyFrames.MAX_PACKET) throw new AssertionError("fragment too large");
                var result = decoder.accept(-2, stamp, chunk);
                if (result != null) {
                    if (!Arrays.equals(bytes, result)) throw new AssertionError("legacy frame differs");
                    received[0]++;
                }
            });
            if (received[0] != 1) throw new AssertionError("fragment count");
        }
        LegacyFrames.send(new byte[2_097_153], 42, (stamp, chunk) -> {
            decoder.clear();
            if (decoder.accept(4, stamp, chunk) != null) throw new AssertionError("partial frame after disconnect");
        });
        System.out.println("Original screen packet checks passed.");
    }
}
