package org.taskchou.mcapibridge.protocol;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/** Runs on a plain JVM. No game, personal save, network service or credentials needed. */
public final class ProtocolTest {
    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    private static final class Client implements AutoCloseable {
        private final Socket socket;
        private final BufferedReader in;
        private final OutputStream out;

        Client(int port) throws IOException {
            socket = new Socket("127.0.0.1", port);
            socket.setSoTimeout(3000);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = socket.getOutputStream();
        }
        void write(String text) throws IOException { out.write(text.getBytes(StandardCharsets.UTF_8)); }
        String ask(String text) throws IOException { write(text + "\n"); return in.readLine(); }
        @Override public void close() throws IOException { socket.close(); }
    }

    private static void readAcrossBoundaries() throws IOException {
        // Simulate arbitrary TCP segmentation, including a command split inside a UTF-8 character.
        var out = new ByteArrayOutputStream();
        byte[] first = {'\n', '\r', 0, 1};
        byte[] second = new byte[65_537];
        new Random(5).nextBytes(second);
        out.write("chat.post(你好，屏幕)\nscreen.frame(@a,1,4)\n".getBytes(StandardCharsets.UTF_8));
        out.write(first);
        out.write(("screen.frame(@a,2," + second.length + ")\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(second);
        out.write("screen.getPos(2)\n".getBytes(StandardCharsets.UTF_8));
        for (int size : Arrays.asList(1, 7, 255, 65_535, 65_536)) {
            // Force short reads even while more bytes remain in the underlying stream.
            var input = new CommandInput(new InputStream() {
                private final ByteArrayInputStream bytes = new ByteArrayInputStream(out.toByteArray());
                @Override public int read() { return bytes.read(); }
                @Override public int read(byte[] buffer, int offset, int length) {
                    return bytes.read(buffer, offset, Math.min(size, length));
                }
            });
            check(input.next().arg(0).equals("你好，屏幕"), "split UTF-8");
            check(Arrays.equals(first, input.next().data()), "short binary frame");
            check(Arrays.equals(second, input.next().data()), "back-to-back frames");
            check(input.next().method().equals("screen.getPos") && input.next() == null, "binary stream alignment");
        }
    }

    private static void validation() {
        for (String line : Arrays.asList("player.clear()", "player.clear(,,)", "player.clear(  )", "world.setBlock(1,2,3,stone[)", "block.setNbt(1,2,3,{x:1])",
                "chat.post(one\rtwo)", "chat.post(one\ntwo)", "audio.load(@a,s,44100,)",
                "block.setNbt(1,2,3,{name:'x})", "chat.post(" + new String(new char[Request.MAX_TEXT]) + ")")) {
            try {
                Request.parse(line);
                throw new AssertionError("invalid input accepted");
            } catch (IllegalArgumentException expected) {}
        }
    }

    public static void main(String[] args) throws Exception {
        AudioMixerTest.run();
        readAcrossBoundaries();
        validation();
        check(Request.parse("world.setBlock(1,2,3,oak_stairs[facing=north,half=top],the_nether)").arg(4)
                .equals("the_nether"), "block state");
        String nbt = "{Items:[{id:'minecraft:fish',count:2}],Name:\"hello, \\\"world\\\"\"}";
        check(Request.parse("block.setNbt(0,2,3," + nbt + ",the_end)").arg(3).equals(nbt), "nested SNBT");
        check(Request.parse("chat.post(abc,def())").arg(0).equals("abc,def()"), "raw text");
        check(Request.parse("player.clear(name,)").arg(1).isEmpty(), "empty item");
        check(Request.parse("audio.load(@a,s,44100,AQID)").data()[2] == 3, "PCM decode");
        check(!Request.parse("io.config(1,2,3,1,false,)").isQuery(), "config must not reply");
        byte[] binary = new byte[416_313];
        new Random(42).nextBytes(binary);
        var combined = new ByteArrayOutputStream();
        combined.write(("screen.frame(@a,-15," + binary.length + ")\r\n").getBytes(StandardCharsets.UTF_8));
        combined.write(binary);
        combined.write("io.read(3)\n".getBytes(StandardCharsets.UTF_8));
        CommandInput mixed = new CommandInput(new ByteArrayInputStream(combined.toByteArray()));
        Request frame = mixed.next();
        check(frame.method().equals("screen.update") && frame.integer(1) == -15
                && Arrays.equals(frame.data(), binary), "exact binary data");
        check(mixed.next().method().equals("io.read") && mixed.next() == null, "line after binary data");
        for (String bad : Arrays.asList("screen.frame(@a,1,-1)\n", "screen.frame(@a,1,16777217)\n",
                "screen.frame(@a,1,100)\ntruncated", "screen.frame(@a,1,2,3)\n")) {
            try {
                new CommandInput(new ByteArrayInputStream(bad.getBytes(StandardCharsets.UTF_8))).next();
                throw new AssertionError("invalid frame accepted");
            } catch (IOException expected) {}
        }
        InetSocketAddress local = new InetSocketAddress("127.0.0.1", 0);
        ExecutorService game = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Test game");
            t.setDaemon(true);
            return t;
        });
        List<String> calls = new ArrayList<>();
        int port;
        try (BridgeSocket bridge = new BridgeSocket(local, game, request -> {
            check(Thread.currentThread().getName().equals("Test game"), "wrong thread");
            calls.add(request.method());
            return request.method().equals("world.getPlayers") ? "小明,1" : "42";
        })) {
            port = bridge.port();
            try (Client a = new Client(port); Client b = new Client(port)) {
                a.write("bad\nscreen.update(@a,1,***)\r\nworld.setBlock(0,0,0,stone)\r\nworld.get");
                check("小明,1".equals(a.ask("Players()")), "UTF-8 and split input");
                check("42".equals(b.ask("io.read(1)")), "second client connected");
                check(calls.equals(Arrays.asList("world.setBlock", "world.getPlayers", "io.read")), "FIFO");
                bridge.broadcast("Alex,Hello", true);
                bridge.broadcast("io.update,1,15", false);
                for (Client c : Arrays.asList(a,b)) {
                    check("io.update,1,15".equals(c.ask("events.block.hits()")), "event fan-out");
                    check("io.update,1,15".equals(c.ask("events.io.updates()")), "independent IO cursor");
                    check("".equals(c.ask("events.io.updates()")), "IO consumed once");
                    check("Alex,Hello".equals(c.ask("events.chat.posts()")), "chat fan-out");
                    check("".equals(c.ask("events.chat.posts()")), "consume once");
                }
                String image = Base64.getEncoder().encodeToString(new byte[1_300_000]);
                a.write("screen.update(@a,123," + image + ")\n");
                check("42".equals(a.ask("io.read(3)")) && calls.contains("screen.update"), "long frame");
                check("MCAPIBridge/2 screen.frame events.io.updates".equals(a.ask("bridge.features()")), "feature probe");
                a.write("screen.frame(@a,4,");
                a.write("4)\n\nA\rBworld.getPlayers()\n");
                check("小明,1".equals(a.in.readLine()), "frame with embedded newline and adjacent query");
                // An invalid length must terminate only its own session. Never accept the body as text.
                try (Client bad = new Client(port)) {
                    bad.write("screen.frame(@a,5,0)\nworld.getPlayers()\n");
                    check(bad.in.readLine() == null, "invalid frame length closes connection");
                }
                check("42".equals(b.ask("io.read(9)")), "another connection survives a malformed packet");
                bridge.close();
                check(a.in.readLine() == null && b.in.readLine() == null, "shutdown closes all sessions");
            }
            try (var rebound = new BridgeSocket(new InetSocketAddress("127.0.0.1", port), game, r -> "ok");
                 Client c = new Client(rebound.port())) {
                check("ok".equals(c.ask("world.getPlayers()")), "world restart");
            }
        } finally {
            game.shutdownNow();
        }
        System.out.println("MCAPIBridge protocol checks passed.");
    }
}
