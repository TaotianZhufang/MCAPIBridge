package org.taskchou.mcapibridge.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/** Opt-in client counters. A tiled wall counts once per newly drawn texture, regardless of tile count. */
final class VideoStats {
    static final boolean ENABLED = Boolean.getBoolean("mcapibridge.videoStats");
    private static final Logger LOG = LoggerFactory.getLogger("MCAPIBridge");
    private static final ConcurrentHashMap<String, VideoStats> screens = new ConcurrentHashMap<>();
    private long start, previous;
    private int uploads, draws;
    private volatile long current, drawn;

    static void uploaded(String name, long sequence, int width, int height) {
        screens.computeIfAbsent(name, key -> new VideoStats()).update(name, sequence, width, height);
    }

    private synchronized void update(String name, long sequence, int width, int height) {
        long now = System.nanoTime();
        if (previous == 0 || now - previous > 1_000_000_000L) {
            uploads = draws = 0;
            start = now;
        } else if (now - start >= 5_000_000_000L) {
            double seconds = (now - start) * 1e-9;
            LOG.info(String.format(Locale.ROOT,
                    "[video] %s %dx%d %.1f uploads/s %.1f unique draws/s (%.2fs)",
                    name, width, height, uploads / seconds, draws / seconds, seconds));
            uploads = draws = 0;
            start = now;
        }
        uploads++;
        previous = now;
        current = sequence;
    }

    static void draw(String name) {
        VideoStats stats = screens.get(name);
        if (stats == null || stats.current == stats.drawn) return;
        synchronized (stats) {
            if (stats.current != stats.drawn) {
                stats.drawn = stats.current;
                stats.draws++;
            }
        }
    }

    static void release(String name) { screens.remove(name); }
}
