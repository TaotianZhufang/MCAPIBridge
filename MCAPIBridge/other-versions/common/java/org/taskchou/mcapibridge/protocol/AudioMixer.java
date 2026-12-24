package org.taskchou.mcapibridge.protocol;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** All mutable playback state belongs to one server. No polling or transfer threads outlive it. */
public final class AudioMixer<P> {
    public record Point(double x, double y, double z, String dimension) {
        double distanceSquared(Point other) {
            double dx = x - other.x, dy = y - other.y, dz = z - other.z;
            return dx * dx + dy * dy + dz * dz;
        }
    }

    /** Minecraft and loader classes stay outside the playback state machine. */
    public interface Host<P> {
        Iterable<P> targets(String selector);
        UUID id(P player);
        Point position(P player);
        String dimension(String selector);
        Iterable<Point> screens(int id);
        void send(P player, String action, String id, int rate, byte[] bytes);
    }
    public static final int MAX_SOURCES = 128;
    public static final int MAX_TOTAL = 256 * 1024 * 1024;
    public static final int MAX_UPLOADS = 8;
    public static final int MAX_CLIP = 128 * 1024 * 1024;
    private static final Point GLOBAL = new Point(0, 0, 0, "");
    private static final byte[] EMPTY = new byte[0];
    private static final class Upload {
        final int rate;
        final String target;
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        long touched = System.nanoTime();
        Upload(int rate, String target) { this.rate = rate; this.target = target; }
    }
    private record Clip(int rate, byte[] bytes) {
        double duration() { return bytes.length / (rate * 2.0); }
    }

    private static final class Voice {
        final String id, root, target;
        final Map<UUID, Point> listeners = new HashMap<>();
        final Set<UUID> stopped = new HashSet<>();
        long start = System.nanoTime(), pause;
        Integer screen;
        Point point = GLOBAL;
        float volume = 1, rolloff = 1, radius = 100;
        boolean loop;
        Voice(String id, String root, String target) { this.id = id; this.root = root; this.target = target; }
        double elapsed() { return ((pause != 0 ? pause : System.nanoTime()) - start) * 1e-9; }
    }

    private final Host<P> host;
    private static final class Delivery {
        int offset;
        final Set<String> copies = new LinkedHashSet<>();
    }
    private final int chunkSize, playerLimit, serverLimit;
    private int sent;
    private final Map<UUID, Integer> traffic = new HashMap<>();
    private final Map<UUID, LinkedHashMap<String, Delivery>> deliveries = new LinkedHashMap<>();
    private final Set<String> retired = new HashSet<>();
    private final Map<String, Upload> uploads = new HashMap<>();
    private final Map<String, Clip> clips = new HashMap<>();
    private final Map<String, String> clones = new HashMap<>();
    private final Map<String, Voice> playing = new HashMap<>();
    private final Map<UUID, Set<String>> loaded = new HashMap<>();

    public AudioMixer(Host<P> host, int chunkSize) {
        this(host, chunkSize, 2 * 1024 * 1024, 8 * 1024 * 1024);
    }

    AudioMixer(Host<P> host, int chunkSize, int playerLimit, int serverLimit) {
        if (chunkSize < 2 || chunkSize > 240 * 1024 || chunkSize % 2 != 0
                || playerLimit < chunkSize || serverLimit < playerLimit) {
            throw new IllegalArgumentException("Invalid audio transfer size");
        }
        this.host = host;
        this.chunkSize = chunkSize;
        this.playerLimit = playerLimit;
        this.serverLimit = serverLimit;
    }

    public void forget(P player) {
        var uuid = host.id(player);
        loaded.remove(uuid);
        deliveries.remove(uuid);
        traffic.remove(uuid);
        for (Voice voice : playing.values()) {
            voice.listeners.remove(uuid);
            voice.stopped.remove(uuid);
        }
    }

    private void send(P player, String action, String id, int rate, byte[] bytes) {
        host.send(player, action, id, rate, bytes);
    }

    private void broadcast(String target, String action, String id, byte[] data) {
        for (var player : host.targets(target)) send(player, action, id, 0, data);
    }

    // Send large audio in bounded bursts. Partial transfers hold only an offset and identifiers,
    // never a copy of the whole clip or a reference to a disconnected player.
    private boolean ensureLoaded(P player, String id, String root) {
        UUID uuid = host.id(player);
        Set<String> ids = loaded.computeIfAbsent(uuid, key -> new HashSet<>());
        if (ids.contains(id)) return true;
        if (!ids.contains(root)) {
            var queue = deliveries.computeIfAbsent(uuid, key -> new LinkedHashMap<>());
            var transfer = queue.computeIfAbsent(root, key -> new Delivery());
            if (!id.equals(root)) transfer.copies.add(id);
            deliver(player, uuid, queue);
            if (queue.isEmpty()) deliveries.remove(uuid);
        }
        if (!ids.contains(root)) return false;
        if (!root.equals(id) && ids.add(id)) send(player, "clone", id, 0, root.getBytes(StandardCharsets.UTF_8));
        return true;
    }

    private void deliver(P player, UUID uuid, LinkedHashMap<String, Delivery> queue) {
        int used = traffic.getOrDefault(uuid, 0);
        var iterator = queue.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            String root = entry.getKey();
            Clip clip = clips.get(root);
            if (clip == null) {
                iterator.remove();
                continue;
            }
            Delivery transfer = entry.getValue();
            int length = clip.bytes.length;
            while (transfer.offset < length) {
                int offset = transfer.offset, end = Math.min(offset + chunkSize, length);
                int count = end - offset;
                if (count > playerLimit - used || count > serverLimit - sent) return;
                String action = length <= chunkSize ? "load" : offset == 0 ? "loadStart"
                        : end == length ? "loadEnd" : "loadContinue";
                send(player, action, root, clip.rate, length <= chunkSize ? clip.bytes
                        : Arrays.copyOfRange(clip.bytes, offset, end));
                sent += count;
                used += count;
                traffic.put(uuid, used);
                transfer.offset = end;
            }
            Set<String> ids = loaded.get(uuid);
            ids.add(root);
            for (String copy : transfer.copies) {
                if (root.equals(clones.get(copy)) && ids.add(copy)) {
                    send(player, "clone", copy, 0, root.getBytes(StandardCharsets.UTF_8));
                }
            }
            iterator.remove();
        }
    }

    private void advanceTransfers() {
        sent = 0;
        traffic.clear();
        if (deliveries.isEmpty()) return;
        var online = new HashMap<UUID, P>();
        for (P player : host.targets("@a")) online.put(host.id(player), player);
        // Put unfinished players at the end, giving the next players a turn first.
        for (UUID uuid : new ArrayList<>(deliveries.keySet())) {
            if (serverLimit - sent < chunkSize) break;
            var queue = deliveries.remove(uuid);
            P player = online.get(uuid);
            if (player == null) {
                loaded.remove(uuid);
                continue;
            }
            deliver(player, uuid, queue);
            if (!queue.isEmpty()) deliveries.put(uuid, queue);
        }
    }

    private void cancel(UUID uuid, String id) {
        var queue = deliveries.get(uuid);
        if (queue != null) {
            queue.remove(id);
            for (Delivery delivery : queue.values()) delivery.copies.remove(id);
            if (queue.isEmpty()) deliveries.remove(uuid);
        }
        var ids = loaded.get(uuid);
        if (ids != null) ids.remove(id);
    }

    private void invalidate(String id) {
        for (UUID uuid : loaded.keySet()) cancel(uuid, id);
        Voice voice = playing.get(id);
        if (voice != null) voice.listeners.clear();
    }

    private int pendingBytes() {
        int total = 0;
        for (Upload upload : uploads.values()) total += upload.bytes.size();
        return total;
    }

    private boolean fits(String id, int length) {
        if (clips.size() + clones.size() >= MAX_SOURCES && !clips.containsKey(id) && !clones.containsKey(id)) return false;
        long total = length;
        for (var entry : clips.entrySet()) if (!entry.getKey().equals(id)) total += entry.getValue().bytes.length;
        return total <= MAX_TOTAL;
    }

    private void detach(String id) {
        String root = clones.remove(id);
        if (root != null && retired.contains(root) && !clones.containsValue(root)) {
            clips.remove(root);
            retired.remove(root);
            invalidate(root);
            broadcast("@a", "unload", root, EMPTY);
        }
    }

    private void stopPrevious(String id) {
        Voice old = playing.remove(id);
        if (old != null) broadcast(old.target, "stop", id, EMPTY);
        invalidate(id);
    }

    public void command(Request r) {
        String target = r.arg(0), id = r.arg(1);
        if (r.method().equals("audio.playAt")) {
            id = r.arg(0);
            target = "@a";
        }
        if (id.length() > 256 || target.length() > 256 || id.isEmpty() && !r.method().equals("audio.reset")) return;
        Voice voice = playing.get(id);
        switch (r.method()) {
            case "audio.load", "audio.stream" -> {
                if (r.method().equals("audio.load")) {
                    uploads.remove(id);
                    int rate = r.integer(2);
                    if (rate < 1 || rate > 384000 || uploads.size() >= MAX_UPLOADS) return;
                    uploads.put(id, new Upload(rate, target));
                }
                Upload upload = uploads.get(id);
                if (upload == null) return;
                if (!target.equals(upload.target) || r.integer(2) != upload.rate
                        || r.data() == null || r.data().length > MAX_CLIP - pendingBytes()) {
                    uploads.remove(id);
                    return;
                }
                upload.bytes.write(r.data(), 0, r.data().length);
                upload.touched = System.nanoTime();
            }
            case "audio.finishLoad" -> {
                Upload upload = uploads.remove(id);
                if (upload == null || !target.equals(upload.target) || upload.bytes.size() == 0
                        || upload.bytes.size() % 2 != 0 || !fits(id, upload.bytes.size())) return;
                Clip clip = new Clip(upload.rate, upload.bytes.toByteArray());
                stopPrevious(id);
                detach(id);
                retired.remove(id);
                clips.put(id, clip);
                for (var clone : clones.entrySet()) {
                    if (clone.getValue().equals(id)) {
                        stopPrevious(clone.getKey());
                        broadcast("@a", "unload", clone.getKey(), EMPTY);
                    }
                }
                for (var p : host.targets(target)) ensureLoaded(p, id, id);
            }
            case "audio.clone" -> {
                String copy = r.arg(2), root = clones.getOrDefault(id, id);
                if (copy.isEmpty() || copy.length() > 256 || id.equals(copy) || retired.contains(id)
                        || clips.containsKey(copy) || !clips.containsKey(root) || !fits(copy, 0)) return;
                stopPrevious(copy);
                detach(copy);
                clones.put(copy, root);
                for (var p : host.targets(target)) ensureLoaded(p, copy, root);
            }
            case "audio.play", "audio.play3d", "audio.playAt", "audio.playScreen" -> {
                String root = clones.getOrDefault(id, id);
                if (retired.contains(id) || !clips.containsKey(root)) return;
                if (voice != null && voice.pause != 0 && voice.target.equals(target)
                        && r.method().equals("audio.play") && voice.root.equals(root)) {
                    float volume = r.decimal(2, voice.volume);
                    boolean loop = r.flag(3);
                    voice.start += System.nanoTime() - voice.pause;
                    voice.pause = 0;
                    voice.volume = volume;
                    voice.loop = loop;
                    voice.listeners.clear();
                } else {
                    Voice previous = voice;
                    voice = new Voice(id, root, target);
                    switch (r.method()) {
                        case "audio.playScreen" -> {
                            voice.screen = r.integer(2);
                            voice.volume = r.decimal(3, 1);
                            voice.loop = r.flag(4);
                        }
                        case "audio.play3d" -> {
                            voice.point = point(r, 2, host.dimension(r.arg(8)));
                            voice.volume = r.decimal(5, 1);
                            voice.rolloff = r.decimal(6, 1);
                            voice.loop = r.flag(7);
                            voice.start -= (long)(r.decimal(9, 0) * 1e9);
                        }
                        case "audio.playAt" -> {
                            voice.point = point(r, 1, host.dimension(""));
                            voice.radius = r.decimal(4, 32);
                            voice.volume = r.decimal(5, 1);
                        }
                        default -> {
                            voice.volume = r.decimal(2, 1);
                            voice.loop = r.flag(3);
                        }
                    }
                    if (previous != null) broadcast(previous.target, "stop", id, EMPTY);
                    playing.put(id, voice);
                }
                update(voice, clips.get(root));
            }
            case "audio.pause" -> {
                if (voice != null && voice.pause == 0) {
                    if (target.equals("@a") || target.equals(voice.target)) voice.pause = System.nanoTime();
                    else for (P player : host.targets(target)) voice.stopped.add(host.id(player));
                }
                broadcast(target, "pause", id, EMPTY);
            }
            case "audio.stop", "audio.unload" -> {
                boolean unload = r.method().equals("audio.unload");
                if (target.equals("@a")) {
                    playing.remove(id);
                    if (unload) {
                        uploads.remove(id);
                        detach(id);
                        if (clones.containsValue(id)) retired.add(id);
                        else {
                            clips.remove(id);
                            retired.remove(id);
                        }
                    }
                }
                for (var p : host.targets(target)) {
                    if (voice != null) {
                        voice.listeners.remove(host.id(p));
                        voice.stopped.add(host.id(p));
                    }
                    if (unload) cancel(host.id(p), id);
                    send(p, unload ? "unload" : "stop", id, 0, EMPTY);
                }
            }
            case "audio.volume" -> {
                float volume = r.decimal(2, 1);
                if (voice != null && (target.equals("@a") || target.equals(voice.target))) voice.volume = volume;
                broadcast(target, "volume", id, buffer(4).putFloat(volume).array());
            }
            case "audio.position" -> {
                if (voice != null && (target.equals("@a") || target.equals(voice.target))) {
                    voice.point = point(r, 2, voice.point == GLOBAL ? host.dimension("") : voice.point.dimension());
                    voice.screen = null;
                    update(voice, clips.get(voice.root));
                } else if (voice != null) {
                    broadcast(target, "position", id, buffer(12).putFloat((float)r.number(2))
                            .putFloat((float)r.number(3)).putFloat((float)r.number(4)).array());
                }
            }
            case "audio.syncProgress" -> {
                if (voice != null) {
                    long now = voice.pause == 0 ? System.nanoTime() : voice.pause;
                    voice.start = now - (long)(r.decimal(2, 0) * 1e9);
                }
            }
            case "audio.reset" -> {
                if (!target.equals("@a")) {
                    for (P p : host.targets(target)) {
                        forget(p);
                        for (Voice active : playing.values()) active.stopped.add(host.id(p));
                    }
                    broadcast(target, "reset", "all", EMPTY);
                    return;
                }
                playing.clear(); uploads.clear(); clips.clear(); clones.clear(); loaded.clear(); retired.clear();
                deliveries.clear();
                broadcast(target, "reset", "all", EMPTY);
            }
        }
    }

    private static Point point(Request r, int i, String dimension) {
        return new Point(r.number(i), r.number(i + 1), r.number(i + 2), dimension);
    }

    private static ByteBuffer buffer(int size) { return ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN); }

    public void tick() {
        advanceTransfers();
        long now = System.nanoTime();
        uploads.values().removeIf(upload -> now - upload.touched > 60_000_000_000L);
        var iterator = playing.values().iterator();
        while (iterator.hasNext()) {
            Voice voice = iterator.next();
            var clip = clips.get(voice.root);
            if (clip == null || voice.pause == 0 && !voice.loop && voice.elapsed() >= clip.duration()) {
                iterator.remove();
            } else if (voice.pause == 0) update(voice, clip);
        }
    }

    private Point nearest(Voice voice, P player) {
        if (voice.screen == null && voice.point == GLOBAL) return GLOBAL;
        Point listener = host.position(player);
        var points = voice.screen == null ? java.util.Collections.singleton(voice.point) : host.screens(voice.screen);
        Point best = null;
        double min = voice.radius * voice.radius;
        for (Point p : points) {
            if (!p.dimension().equals(listener.dimension())) continue;
            double dist = p.distanceSquared(listener);
            if (dist < min) { best = p; min = dist; }
        }
        return best;
    }

    private void update(Voice voice, Clip clip) {
        if (clip == null || voice.pause != 0) return;
        for (var player : host.targets(voice.target)) {
            UUID uuid = host.id(player);
            if (voice.stopped.contains(uuid)) continue;
            Point point = nearest(voice, player);
            Point previous = voice.listeners.get(uuid);
            if (Objects.equals(point, previous)) continue;
            if (point == null) {
                send(player, "stop", voice.id, 0, EMPTY);
                voice.listeners.remove(uuid);
                continue;
            }
            if (!ensureLoaded(player, voice.id, voice.root)) continue;
            voice.listeners.put(uuid, point);
            if (previous != null && previous != GLOBAL && point != GLOBAL) {
                send(player, "position", voice.id, 0, buffer(12).putFloat((float)point.x())
                        .putFloat((float)point.y()).putFloat((float)point.z()).array());
                continue;
            }
            double elapsed = Math.max(0, voice.elapsed());
            if (voice.loop) elapsed %= clip.duration();
            if (elapsed >= clip.duration()) continue;
            byte loop = (byte)(voice.loop ? 1 : 0);
            if (point == GLOBAL) {
                send(player, "play", voice.id, 0, buffer(9).putFloat(voice.volume)
                        .put(loop).putFloat((float)elapsed).array());
            } else {
                byte[] dimension = point.dimension().getBytes(StandardCharsets.UTF_8);
                send(player, "play3d", voice.id, 0, buffer(25 + dimension.length)
                        .putFloat(voice.volume).putFloat(voice.rolloff)
                        .putFloat((float)point.x()).putFloat((float)point.y()).putFloat((float)point.z())
                        .putFloat((float)elapsed).put(loop).put(dimension).array());
            }
        }
    }
}
