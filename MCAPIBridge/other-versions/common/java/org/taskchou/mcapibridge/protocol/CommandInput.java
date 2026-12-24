package org.taskchou.mcapibridge.protocol;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** A single byte buffer for command lines and length-prefixed screen frames.
 * A character reader could consume some of the image following the newline. */
final class CommandInput {
    private final InputStream stream;
    private final byte[] buffer = new byte[65536];
    private int position, limit;

    CommandInput(InputStream stream) { this.stream = stream; }

    Request next() throws IOException {
        while (true) {
            String line = readLine();
            if (line == null) return null;
            if (line.startsWith("screen.frame")) {
                if (!line.startsWith("screen.frame(")) throw new IOException("Invalid frame header");
                return binaryFrame(line);
            }
            try {
                return Request.parse(line);
            } catch (IllegalArgumentException ignored) {
                // A malformed text command is confined to its line.
            }
        }
    }

    private String readLine() throws IOException {
        int maximum = Request.MAX_LINE;
        ByteArrayOutputStream parts = null;
        boolean classified = false;
        while (true) {
            if (position == limit) {
                limit = stream.read(buffer);
                position = 0;
                if (limit < 0) return null;
            }
            int start = position;
            while (position < limit && buffer[position] != '\n') position++;
            int length = position - start;
            if (length + (parts == null ? 0 : parts.size()) > maximum) {
                throw new IOException("Bridge line too long");
            }
            if (position < limit) {
                position++;
                if (parts == null) return new String(buffer, start, length, StandardCharsets.UTF_8).trim();
                parts.write(buffer, start, length);
                return parts.toString(StandardCharsets.UTF_8.name()).trim();
            }
            if (parts == null) {
                // Ordinary commands never need a multi-megabyte line. Check the prefix
                // even when the first read ends in the middle of the method name.
                parts = new ByteArrayOutputStream(buffer.length);
            }
            parts.write(buffer, start, length);
            if (parts.size() >= 16 && !classified) {
                String prefix = new String(parts.toByteArray(), 0, 16, StandardCharsets.US_ASCII);
                if (prefix.startsWith("audio.load(") || prefix.startsWith("audio.stream(")) {
                    maximum = Request.MAX_AUDIO_LINE;
                } else if (!prefix.startsWith("screen.update(")) maximum = Request.MAX_TEXT;
                classified = true;
            }
        }
    }

    private Request binaryFrame(String line) throws IOException {
        // Do not attempt to resynchronize after a bad header. Image bytes are never commands.
        try {
            Request header = Request.parse(line);
            if (header.arguments().length != 3 || header.arg(0).length() > 64) {
                throw new IOException("Invalid frame header");
            }
            int id = header.integer(1), length = header.integer(2);
            if (length < 1 || length > Request.MAX_IMAGE) throw new IOException("Invalid frame length");
            byte[] data = new byte[length];
            int copied = Math.min(limit - position, length);
            System.arraycopy(buffer, position, data, 0, copied);
            position += copied;
            while (copied < length) {
                int read = stream.read(data, copied, length - copied);
                if (read < 0) throw new EOFException("Incomplete frame");
                copied += read;
            }
            return new Request("screen.update", new String[]{header.arg(0), Integer.toString(id)}, data);
        } catch (IllegalArgumentException ex) {
            throw new IOException("Invalid frame header", ex);
        }
    }
}
