package org.taskchou.mcapibridge;

import org.taskchou.mcapibridge.protocol.Request;

import java.nio.ByteBuffer;
import java.util.function.BiConsumer;

/** Keep the original small-frame format. A negative stamp denotes a bounded fragment. */
public final class LegacyFrames {
    private static final int CHUNK = 512 * 1024;
    public static final int MAX_PACKET = CHUNK + 8;
    private int id, received;
    private long sequence;
    private byte[] pending;

    public static void send(byte[] encoded, long timestamp, BiConsumer<Long, byte[]> sink) {
        if (encoded.length == 0 || encoded.length > Request.MAX_IMAGE) return;
        if (encoded.length <= CHUNK) {
            sink.accept(timestamp, encoded);
            return;
        }
        for (int offset = 0; offset < encoded.length; offset += CHUNK) {
            int size = Math.min(encoded.length - offset, CHUNK);
            sink.accept(-timestamp, ByteBuffer.allocate(size + 8).putInt(encoded.length)
                    .putInt(offset).put(encoded, offset, size).array());
        }
    }

    public byte[] accept(int screenId, long stamp, byte[] packet) {
        if (stamp >= 0) {
            clear();
            return packet.length > 0 && packet.length <= Request.MAX_IMAGE ? packet : null;
        }
        if (packet.length < 9 || packet.length > MAX_PACKET) return null;
        var buffer = ByteBuffer.wrap(packet);
        int length = buffer.getInt(), offset = buffer.getInt();
        if (length <= CHUNK || length > Request.MAX_IMAGE || offset < 0 || offset >= length
                || offset % CHUNK != 0 || buffer.remaining() != Math.min(CHUNK, length - offset)) {
            clear();
            return null;
        }
        if (offset == 0) {
            sequence = stamp;
            id = screenId;
            received = 0;
            pending = new byte[length];
        }
        if (pending == null || pending.length != length || sequence != stamp || screenId != id || received != offset) {
            clear();
            return null;
        }
        int size = buffer.remaining();
        buffer.get(pending, offset, size);
        received += size;
        if (received != length) return null;
        byte[] complete = pending;
        clear();
        return complete;
    }

    public void clear() {
        pending = null;
        received = 0;
    }
}
