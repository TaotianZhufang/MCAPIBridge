package org.taskchou.mcapibridge;

import net.minecraft.core.BlockPos;

/** Before 1.18 the client needs an explicit device update in addition to chunk data. */
public final class DeviceStateTest {
    public static void main(String[] args) {
        PacketTest.main(args);
        BlockPos pos = new BlockPos(-7, 200, 125);
        for (int channel : new int[]{Integer.MIN_VALUE, 0, 41, Integer.MAX_VALUE}) {
            verify(new Wire.State(pos, true, channel, 0, 8, 4, 6, 3));
            for (int power : new int[]{0, 11, 15}) {
                verify(new Wire.State(pos, false, channel, power, 1, 1, 0, 0));
            }
        }
        System.out.println("Device state packet tests passed.");
    }

    private static void verify(Wire.State expected) {
        if (!expected.equals(PacketTest.roundTrip(expected))) throw new AssertionError("device state");
    }
}
