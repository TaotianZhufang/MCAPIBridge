package org.taskchou.mcapibridge.protocol;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.StringJoiner;
import java.util.concurrent.*;
import java.util.function.Function;

/** One listener per Minecraft server. No game objects are accessed on its I/O threads. */
public final class BridgeSocket implements AutoCloseable {
    private static final java.util.logging.Logger LOG = java.util.logging.Logger.getLogger("MCAPIBridge");
    private final Set<Session> sessions = ConcurrentHashMap.newKeySet();
    private final Executor game;
    private final Semaphore queuedBytes = new Semaphore(4 * Request.MAX_IMAGE);
    private final Function<Request, String> handler;
    private final ServerSocket listener;
    private final Thread acceptor;

    /** Used by all loaders, including the original Yarn builds. */
    public static BridgeSocket open(Executor game, Function<Request, String> handler) throws IOException {
        return new BridgeSocket(new InetSocketAddress(4711), game, handler);
    }

    public BridgeSocket(InetSocketAddress address, Executor game, Function<Request, String> handler) throws IOException {
        this.game = game;
        this.handler = handler;
        listener = new ServerSocket();
        try {
            listener.setReuseAddress(true);
            listener.bind(address);
        } catch (IOException ex) {
            listener.close();
            throw ex;
        }
        acceptor = daemon("MCAPIBridge listener", this::accept);
        acceptor.start();
    }

    public InetSocketAddress address() { return (InetSocketAddress) listener.getLocalSocketAddress(); }
    public int port() { return listener.getLocalPort(); }

    private static Thread daemon(String name, Runnable action) {
        Thread thread = new Thread(action, name);
        thread.setDaemon(true);
        return thread;
    }

    private void accept() {
        while (!listener.isClosed()) {
            try {
                Socket socket = listener.accept();
                Session session = new Session(socket);
                sessions.add(session);
                if (listener.isClosed()) {
                    session.close();
                    sessions.remove(session);
                } else session.reader.start();
            } catch (IOException ex) {
                if (!listener.isClosed()) LOG.log(java.util.logging.Level.WARNING, "Bridge accept failed", ex);
            }
        }
    }

    public void broadcast(String message, boolean chat) {
        for (Session client : sessions) {
            offer(chat ? client.chat : client.events, message);
            // Keep the old mixed event stream for existing scripts. IO has its own cursor too.
            if (!chat && message.startsWith("io.update,")) offer(client.io, message);
        }
    }

    private static void offer(BlockingQueue<String> queue, String message) {
        if (!queue.offer(message)) {
            queue.poll();
            queue.offer(message);
        }
    }

    @Override
    public void close() {
        try { listener.close(); } catch (IOException ignored) {}
        for (Session session : sessions) session.close();
        sessions.clear();
    }

    private final class Session implements AutoCloseable {
        private final Socket socket;
        private final BlockingQueue<String> io = new ArrayBlockingQueue<>(2048);
        private final Thread reader;
        private final BlockingQueue<String> chat = new ArrayBlockingQueue<>(2048);
        private final BlockingQueue<String> events = new ArrayBlockingQueue<>(4096);
        // Allow scripts to batch block changes without accumulating an unlimited game-thread backlog.
        private final Semaphore pending = new Semaphore(256);
        private final Semaphore video = new Semaphore(3);
        private final Semaphore mediaBytes = new Semaphore(2 * Request.MAX_IMAGE);

        Session(Socket socket) {
            this.socket = socket;
            reader = daemon("MCAPIBridge client", this::run);
        }

        private void run() {
            try (socket;
                 var out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))) {
                socket.setTcpNoDelay(true);
                var in = new CommandInput(socket.getInputStream());
                Request request;
                while ((request = in.next()) != null) dispatch(request, out);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } catch (IOException | RejectedExecutionException | ExecutionException | TimeoutException ex) {
                if (!listener.isClosed()) LOG.log(java.util.logging.Level.FINE, "Bridge client closed", ex);
            } finally {
                sessions.remove(this);
            }
        }

        private void dispatch(Request request, Writer out) throws InterruptedException, ExecutionException, IOException, TimeoutException {
            boolean query = request.isQuery();
            int length = request.queuedBytes();
            boolean frame = request.method().equals("screen.update");
            if (frame) video.acquire();
            pending.acquire();
            mediaBytes.acquire(length);
            queuedBytes.acquire(length);
            CompletableFuture<String> result;
            try {
                result = CompletableFuture.supplyAsync(() -> runOnServer(request), game);
            } catch (RuntimeException ex) {
                release(frame, length);
                throw ex;
            }
            result.whenComplete((value, failure) -> release(frame, length));
            if (query) {
                String value = result.get(30, TimeUnit.SECONDS);
                if (value != null) out.write(value.replace('\r', ' ').replace('\n', ' '));
                out.write('\n');
                out.flush();
            }
        }

        private void release(boolean frame, int length) {
            queuedBytes.release(length);
            if (frame) video.release();
            pending.release();
            mediaBytes.release(length);
        }

        private String runOnServer(Request request) {
            try {
                if (listener.isClosed()) return "";
                switch (request.method()) {
                    case "bridge.features": return "MCAPIBridge/2 screen.frame events.io.updates";
                    case "events.block.hits": return drain(events);
                    case "events.io.updates": return drain(io);
                    case "events.chat.posts": return drain(chat);
                    default: break;
                }
                return handler.apply(request);
            } catch (RuntimeException ex) {
                LOG.log(java.util.logging.Level.FINE, "Invalid " + request.method(), ex);
                return "Error: Invalid arguments";
            }
        }

        private String drain(BlockingQueue<String> queue) {
            StringJoiner result = new StringJoiner("|");
            String entry;
            while ((entry = queue.poll()) != null) result.add(entry);
            return result.toString();
        }

        @Override
        public void close() {
            try { socket.close(); } catch (IOException ignored) {}
            reader.interrupt();
        }
    }
}
