package org.taskchou.mcapibridge.protocol;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;

/** Wire format used by the Python, C# and Dart bridges. Only queries write a line back. */
public record Request(String method, String[] arguments, byte[] data) {
    public static final int MAX_IMAGE = 16 * 1024 * 1024;
    static final int MAX_TEXT = 65536;
    static final int MAX_AUDIO_LINE = ((1024 * 1024 + 2) / 3) * 4 + 4096;
    public static final int MAX_LINE = ((MAX_IMAGE + 2) / 3) * 4 + 4096;
    private static final Set<String> QUERIES = new java.util.HashSet<>(java.util.Arrays.asList(
            "bridge.features", "events.io.updates", "world.getPlayers", "world.spawnEntity", "world.getBlock", "world.getEntities",
            "player.getPos", "player.getInfo", "player.getDetails", "player.getInventory",
            "events.block.hits", "events.chat.posts", "screen.getPos", "io.read"));

    public boolean isQuery() {
        return QUERIES.contains(method);
    }

    int queuedBytes() {
        int size = 128 + method.length() * 2;
        for (String field : arguments) size += 2 * field.length();
        return size + (data == null ? 0 : data.length);
    }

    public static Request parse(String line) {
        int start = line.indexOf('(');
        if (start < 1 || start > 64 || !line.endsWith(")") || line.indexOf('\r') >= 0 || line.indexOf('\n') >= 0) throw new IllegalArgumentException("Malformed command");
        String method = line.substring(0, start);
        if (line.length() > MAX_TEXT && !method.equals("screen.update") && !method.equals("audio.load")
                && !method.equals("audio.stream")) throw new IllegalArgumentException("Command too long");
        String body = line.substring(start + 1, line.length() - 1);
        return switch (method) {
            case "player.clear" -> {
                if (body.trim().isEmpty() || body.indexOf(',') != body.lastIndexOf(',')) {
                    throw new IllegalArgumentException("Expected an inventory target and an optional item");
                }
                yield new Request(method, body.split(",", 3), null);
            }
            case "server.runCommand", "chat.post" -> new Request(method, new String[]{body}, null);
            case "screen.update" -> decode(method, body, 2, MAX_IMAGE);
            case "audio.load", "audio.stream" -> decode(method, body, 3, 1024 * 1024);
            case "world.setBlock", "entity.setNbt", "block.setNbt" -> new Request(method, split(body), null);
            default -> new Request(method, body.split(",", 32), null);
        };
    }

    private static Request decode(String method, String body, int fields, int limit) {
        String[] args = body.split(",", fields + 1);
        if (args.length != fields + 1 || args[fields].length() > ((limit + 2) / 3) * 4) {
            throw new IllegalArgumentException("Invalid media packet");
        }
        for (int i = 0; i < fields; i++) {
            if (args[i].length() > 256) throw new IllegalArgumentException("Media field too long");
        }
        byte[] bytes = Base64.getDecoder().decode(args[fields]);
        if (bytes.length == 0 || bytes.length > limit) throw new IllegalArgumentException("Media packet too large");
        args[fields] = ""; // Do not retain the base64 representation on the game thread.
        return new Request(method, args, bytes);
    }

    // SNBT strings and block[properties] may themselves contain commas.
    private static String[] split(String body) {
        List<String> parts = new ArrayList<>();
        int begin = 0, depth = 0;
        char quote = 0;
        char[] closers = new char[64];
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            if (quote != 0) {
                if (c == '\\') i++;
                else if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') quote = c;
            else if (c == '[' || c == '{') {
                if (depth == closers.length) throw new IllegalArgumentException("Excessive nesting");
                closers[depth++] = c == '[' ? ']' : '}';
            } else if (c == ']' || c == '}') {
                if (depth == 0 || closers[--depth] != c) throw new IllegalArgumentException("Mismatched bracket");
            } else if (c == ',' && depth == 0) {
                if (parts.size() >= 32) throw new IllegalArgumentException("Too many arguments");
                parts.add(body.substring(begin, i));
                begin = i + 1;
            }
        }
        if (quote != 0 || depth != 0) throw new IllegalArgumentException("Incomplete argument");
        parts.add(body.substring(begin));
        return parts.toArray(new String[0]);
    }

    public String text(int i) { return i < arguments.length ? arguments[i] : ""; }
    public String arg(int i) { return text(i).trim(); }
    public double radius() {
        double radius = number(3);
        if (radius < 0) throw new IllegalArgumentException("Entity radius out of range");
        return radius;
    }
    public int particleCount() {
        int count = integer(4, 10);
        if (count < 0) throw new IllegalArgumentException("Particle count out of range");
        return count;
    }
    public int count() {
        int count = integer(2, 1);
        if (count < 1) throw new IllegalArgumentException("Item count out of range");
        return count;
    }
    public int ticks() {
        int seconds = integer(2, 30);
        if (seconds < 0 || seconds > Integer.MAX_VALUE / 20) throw new IllegalArgumentException("Duration out of range");
        return seconds * 20;
    }
    public String arg(int i, String fallback) { return arg(i).isEmpty() ? fallback : arg(i); }
    public int integer(int i) { return Integer.parseInt(arg(i)); }
    public int integer(int i, int fallback) { return arg(i).isEmpty() ? fallback : integer(i); }
    public boolean flag(int i) {
        String value = arg(i);
        if ("true".equalsIgnoreCase(value) || "1".equals(value)) return true;
        if (value.isEmpty() || "false".equalsIgnoreCase(value) || "0".equals(value)) return false;
        throw new IllegalArgumentException("Invalid boolean");
    }
    public double number(int i) {
        double n = Double.parseDouble(arg(i));
        if (!Double.isFinite(n)) throw new IllegalArgumentException("Non-finite value");
        return n;
    }
    public float decimal(int i, float fallback) {
        if (arg(i).isEmpty()) return fallback;
        float n = Float.parseFloat(arg(i));
        if (!Float.isFinite(n)) throw new IllegalArgumentException("Non-finite value");
        return n;
    }
}
