package org.taskchou.mcapibridge;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import org.taskchou.mcapibridge.protocol.Request;

import java.util.Arrays;
import java.util.Random;

/** Check both packet directions against the target game's own buffer implementation. */
public final class PacketTest {
    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    static Wire.Message roundTrip(Wire.Message packet) {
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            new Wire.Output(packet).write(buffer);
            check(buffer.readableBytes() <= Wire.CHUNK + 1024, "oversized network chunk");
            var decoded = Wire.Output.read(buffer);
            check(!buffer.isReadable(), "trailing output bytes");
            return decoded.value();
        } finally {
            buffer.release();
        }
    }

    private static void input(Wire.Input packet) {
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            packet.write(buffer);
            check(Wire.Input.read(buffer).equals(packet), "input values");
            check(!buffer.isReadable(), "trailing input bytes");
        } finally {
            buffer.release();
        }
    }

    private static void image(int length) {
        var data = new byte[length];
        new Random(31L * length).nextBytes(data);
        int next = 0;
        for (int offset = 0; offset < length; offset += Wire.CHUNK) {
            byte[] part = Arrays.copyOfRange(data, offset, Math.min(length, offset + Wire.CHUNK));
            var frame = new Wire.Frame(-7, 1L << 38, offset, length, part);
            var received = (Wire.Frame) roundTrip(frame);
            check(received.screen() == -7 && received.sequence() == 1L << 38, "frame id");
            check(received.total() == length && received.offset() == next, "fragment position");
            check(Arrays.equals(part, received.bytes()), "fragment data");
            next += received.bytes().length;
        }
        check(next == length, "fragment count");
    }

    private static void invalid(int offset, int total, int length) {
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeByte(0);
            buffer.writeInt(4);
            buffer.writeLong(1);
            buffer.writeInt(offset);
            buffer.writeInt(total);
            buffer.writeByteArray(new byte[length]);
            try {
                Wire.Output.read(buffer);
                throw new AssertionError("accepted invalid fragment");
            } catch (IllegalArgumentException expected) {
                // Frame constructor validates the shape after the buffer has been read.
            }
        } finally {
            buffer.release();
        }
    }

    public static void main(String[] args) {
        var point = new BlockPos(-475, 207, 1023);
        for (int action : Arrays.asList(1, 2, 101, 102, 103, 104, 105)) {
            input(new Wire.Input(action, BlockPos.ZERO, 0, false));
        }
        for (int id : Arrays.asList(Integer.MIN_VALUE, 0, Integer.MAX_VALUE)) {
            input(new Wire.Input(Wire.Input.SCREEN, point, id, false));
            input(new Wire.Input(Wire.Input.IO, point, id, true));
            var config = new Wire.Config(point, true, id, false);
            check(config.equals(roundTrip(config)), "configuration");
        }
        var bytes = new byte[Wire.CHUNK];
        new Random(5).nextBytes(bytes);
        var audio = (Wire.Audio) roundTrip(new Wire.Audio("load", "音轨-01", 44100, bytes));
        check(audio.action().equals("load") && audio.id().equals("音轨-01") && audio.rate() == 44100
                && Arrays.equals(audio.bytes(), bytes), "audio");
        for (int size : Arrays.asList(1, Wire.CHUNK - 1, Wire.CHUNK, Wire.CHUNK + 1, 2 * Wire.CHUNK,
                2_098_532, Request.MAX_IMAGE)) image(size);
        invalid(0, 0, 0);
        invalid(-1, 5, 5);
        invalid(0, 4, 3);
        invalid(1, 2, 1);
        invalid(Wire.CHUNK, Wire.CHUNK, 0);
        invalid(0, Request.MAX_IMAGE + 1, Wire.CHUNK);
        System.out.println("Packet tests passed, including " + Request.MAX_IMAGE + " bytes.");
    }
}
