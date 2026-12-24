package org.taskchou.mcapibridge.protocol;

import org.taskchou.mcapibridge.protocol.AudioMixer.Point;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Exercise server audio routing without Minecraft, OpenAL, a device or a clock delay. */
final class AudioMixerTest implements AudioMixer.Host<String> {
    private static final String WORLD = "minecraft:overworld", NETHER = "minecraft:the_nether";
    private static final String FIRST = "Alex", SECOND = "Steve";
    private final Map<String, Point> players = new LinkedHashMap<>();
    private final List<Point> screens = new ArrayList<>();
    private final List<Event> events = new ArrayList<>();
    private final AudioMixer<String> mixer = new AudioMixer<>(this, 4);
    private static final class Event {
        final String player, action, id;
        final int rate;
        final byte[] data;
        Event(String player, String action, String id, int rate, byte[] data) {
            this.player = player;
            this.action = action;
            this.id = id;
            this.rate = rate;
            this.data = data;
        }
        @Override public String toString() { return player + " " + action + " " + id; }
        ByteBuffer bytes() { return ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN); }
    }

    @Override public Iterable<String> targets(String name) {
        if ("@a".equals(name)) return players.keySet();
        return players.containsKey(name) ? Collections.singleton(name) : Collections.emptyList();
    }
    @Override public UUID id(String name) { return UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)); }
    @Override public Point position(String name) { return players.get(name); }
    @Override public String dimension(String selector) { return selector.isEmpty() ? WORLD : selector; }
    @Override public Iterable<Point> screens(int id) { return id == 3 ? screens : Collections.emptyList(); }
    @Override public void send(String player, String action, String id, int rate, byte[] data) {
        events.add(new Event(player, action, id, rate, data));
    }

    private void cmd(String text) { mixer.command(Request.parse("audio." + text)); }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private Event expect(String player, String action, String id) {
        check(!events.isEmpty(), "missing " + action + " for " + player + " " + id);
        var e = events.remove(0);
        check(e.player.equals(player) && e.action.equals(action) && e.id.equals(id),
                "expected " + player + " " + action + " " + id + ", received " + e);
        return e;
    }

    private void drained() { check(events.isEmpty(), "unexpected audio packet " + events); }

    private void uploads() {
        players.put(FIRST, new Point(0, 0, 0, WORLD));
        cmd("load(@a,music,8000,AQIDBA==)");
        cmd("stream(@a,music,8000,BQYHCAkK)");
        drained();
        cmd("finishLoad(@a,music)");
        var start = expect(FIRST, "loadStart", "music");
        var middle = expect(FIRST, "loadContinue", "music");
        var end = expect(FIRST, "loadEnd", "music");
        check(start.rate == 8000 && middle.rate == 8000 && end.rate == 8000, "PCM rate");
        check(Arrays.equals(start.data, new byte[]{1, 2, 3, 4})
                && Arrays.equals(middle.data, new byte[]{5, 6, 7, 8})
                && Arrays.equals(end.data, new byte[]{9, 10}), "PCM byte order");
        cmd("load(@a,music,8000,AQ==)");
        cmd("finishLoad(@a,music)"); // Truncated replacement must not invalidate the old clip.
        cmd("load(@a,other,8000,AQI=)");
        cmd("stream(@a,other,44100,AQI=)");
        cmd("finishLoad(@a,other)");
        cmd("load(Alex,other,8000,AQI=)");
        cmd("finishLoad(@a,other)");
        cmd("load(@a,other,0,AQI=)");
        cmd("finishLoad(@a,other)");
        cmd("play(@a,other,1,true)");
        drained();

        cmd("play(@a,music,0.25,true)");
        var play = expect(FIRST, "play", "music");
        check(play.data.length == 9 && play.bytes().getFloat() == 0.25f && play.data[4] == 1, "2D play data");
        cmd("pause(@a,music)");
        expect(FIRST, "pause", "music");
        mixer.tick();
        drained();
        cmd("play(@a,music,0.75,true)");
        check(expect(FIRST, "play", "music").bytes().getFloat() == 0.75f, "resume volume");
        cmd("volume(@a,music,0.125)");
        check(expect(FIRST, "volume", "music").bytes().getFloat() == 0.125f, "volume packet");
        cmd("stop(@a,music)");
        expect(FIRST, "stop", "music");
        mixer.tick();
        drained();
    }

    private void copies() {
        cmd("clone(@a,music,copy)");
        var root = expect(FIRST, "clone", "copy");
        check("music".equals(new String(root.data, StandardCharsets.UTF_8)), "clone source");
        cmd("clone(@a,copy,copy)");
        cmd("clone(@a,copy,music)");
        drained();
        cmd("unload(@a,music)");
        expect(FIRST, "unload", "music");
        cmd("play(@a,music,1,true)");
        drained();
        cmd("play(@a,copy,1,true)");
        // The first client retains the PCM by reference even after the original handle is gone.
        expect(FIRST, "play", "copy");
        players.put(SECOND, new Point(1, 0, 0, NETHER));
        mixer.tick();
        expect(SECOND, "loadStart", "music");
        expect(SECOND, "loadContinue", "music");
        expect(SECOND, "loadEnd", "music");
        expect(SECOND, "clone", "copy");
        expect(SECOND, "play", "copy");
        cmd("stop(Steve,copy)");
        expect(SECOND, "stop", "copy");
        mixer.tick();
        drained();
        cmd("unload(@a,copy)");
        for (String player : players.keySet()) expect(player, "unload", "music");
        for (String player : players.keySet()) expect(player, "unload", "copy");
        cmd("play(@a,copy,1,true)");
        drained();
    }

    private void spatial() {
        cmd("load(@a,short,1,AQI=)");
        cmd("finishLoad(@a,short)");
        for (String player : players.keySet()) expect(player, "load", "short");
        screens.add(new Point(8, 0, 0, WORLD));
        screens.add(new Point(2, 0, 0, WORLD));
        cmd("playScreen(@a,short,3,0.5,true)");
        var packet = expect(FIRST, "play3d", "short");
        check(packet.bytes().getFloat(8) == 2 && packet.data[24] == 1, "nearest screen");
        check(WORLD.equals(new String(packet.data, 25, packet.data.length - 25, StandardCharsets.UTF_8)),
                "dimension suffix");
        mixer.tick();
        drained();
        screens.remove(1);
        mixer.tick();
        check(expect(FIRST, "position", "short").bytes().getFloat() == 8, "screen change");
        players.put(FIRST, new Point(0, 0, 0, NETHER));
        mixer.tick();
        expect(FIRST, "stop", "short");
        drained();
        players.put(FIRST, new Point(0, 0, 0, WORLD));
        mixer.forget(FIRST);
        mixer.tick();
        expect(FIRST, "load", "short");
        expect(FIRST, "play3d", "short");
        cmd("reset(Steve)");
        expect(SECOND, "reset", "all");
        mixer.tick();
        drained();
        cmd("reset(@a)");
        for (String player : players.keySet()) expect(player, "reset", "all");
        cmd("play(@a,short,1,true)");
        mixer.tick();
        drained();
    }

    private void paced() {
        // Tiny budgets exercise multi-tick transfers without allocating large arrays.
        var audio = new AudioMixer<>(this, 4, 4, 4);
        players.put(FIRST, new Point(0, 0, 0, WORLD));
        players.put(SECOND, new Point(0, 0, 0, WORLD));
        audio.command(Request.parse("audio.load(@a,long,1,AQIDBAUGBwg=)"));
        audio.command(Request.parse("audio.finishLoad(@a,long)"));
        audio.command(Request.parse("audio.clone(@a,long,b)"));
        audio.command(Request.parse("audio.play(@a,b,1,true)"));
        expect(FIRST, "loadStart", "long");
        drained();
        audio.tick();
        expect(FIRST, "loadEnd", "long");
        expect(FIRST, "clone", "b");
        expect(FIRST, "play", "b");
        drained();
        audio.tick();
        expect(SECOND, "loadStart", "long");
        drained();
        audio.forget(SECOND);
        players.remove(SECOND);
        audio.tick();
        drained();
        audio.command(Request.parse("audio.load(@a,abort,1,AQIDBAUGBwg=)"));
        audio.command(Request.parse("audio.finishLoad(@a,abort)"));
        expect(FIRST, "loadStart", "abort");
        audio.command(Request.parse("audio.unload(@a,abort)"));
        expect(FIRST, "unload", "abort");
        audio.tick();
        drained();
    }

    static void run() {
        var test = new AudioMixerTest();
        test.uploads();
        test.copies();
        test.spatial();
        test.paced();
        System.out.println("MCAPIBridge audio checks passed.");
    }
}
