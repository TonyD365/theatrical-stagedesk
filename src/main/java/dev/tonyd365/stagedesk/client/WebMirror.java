package dev.tonyd365.stagedesk.client;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.tonyd365.stagedesk.StageDesk;
import dev.tonyd365.stagedesk.desk.DeskBlock;
import dev.tonyd365.stagedesk.desk.DeskBlockEntity;
import dev.tonyd365.stagedesk.desk.DeskLayout;
import dev.tonyd365.stagedesk.desk.SdxLayout;
import dev.tonyd365.stagedesk.ui.Box;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * The web mirror: a small web server of this client, on 127.0.0.1 only, that shows the bound desk's two monitors and its
 * deck live in a browser and takes clicks, drags, the wheel and typing back. The page is drawn from shapes recorded by the same
 * renderers that draw the desk in game ({@link PanelDraw.Rec}), and a click is hit-tested with the same box trees and
 * layout ({@link DeskBlock#webHit}) before it goes to the server as a {@link StageDesk#WEB_HIT} packet.
 *
 * <p>Binding: a normal click on a desk in game (reach and sight as always) binds the page to it; the server tells this client
 * ({@link StageDesk#WEB_BIND}). Once bound, no distance applies. Every request carries a random per-session token.
 */
public final class WebMirror {

    private WebMirror() {
    }

    private static final int DEFAULT_PORT = 7711;
    private static HttpServer server;
    private static int port;
    private static String token;
    private static byte[] page;
    private static volatile BlockPos bound;
    private static final List<OutputStream> CLIENTS = new CopyOnWriteArrayList<>();
    private static final Map<String, String> LAST = new ConcurrentHashMap<>();
    private static final ExecutorService PUSH = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "StageDesk web push");
        t.setDaemon(true);
        return t;
    });
    private static final Set<String> HELD = Set.of("fader", "master", "rate", "wheel", "enc", "gm", "fscroll");

    // frame loop (client thread)
    private static List<Object> lastKey;
    private static long lastAt;
    private static boolean force;
    /** When the page last sent a click or drag step: for the next half second the frames follow without the 50 ms wait. */
    private static volatile long hitAt;
    private static int clientsSeen, pings;

    /** The page's address, with the session token ("" while the server is not running). */
    public static String url() {
        return server == null ? "" : "http://127.0.0.1:" + port + "/?t=" + token;
    }

    public static boolean running() {
        return server != null;
    }

    /** Start-up: the server (the port from config/stagedesk-web.properties, the next free one when taken) and the hooks. */
    public static void start() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, StageDesk.WEB_BIND, (buf, ctx) -> {
            BlockPos pos = buf.readBlockPos();
            ctx.queue(() -> bind(pos));
        });
        ClientPlayerEvent.CLIENT_PLAYER_JOIN.register(p -> {
            if (server != null) {
                Component link = Component.literal(url()).withStyle(s -> s.withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url())));
                Minecraft.getInstance().gui.getChat().addMessage(Component.literal("StageDesk web mirror (click a desk to bind it): ").append(link));
            }
        });
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(p -> bound = null);
    }

    private static boolean tried;

    /** The web server itself, started on the first client tick (on the game's own thread, not a loader's start-up worker). */
    private static void serve() {
        tried = true;
        int want = DEFAULT_PORT;
        try {
            Path cfg = Platform.getConfigFolder().resolve("stagedesk-web.properties");
            Properties pr = new Properties();
            if (Files.exists(cfg)) {
                try (InputStream in = Files.newInputStream(cfg)) {
                    pr.load(in);
                }
                want = Integer.parseInt(pr.getProperty("port", Integer.toString(DEFAULT_PORT)).trim());
            } else {
                Files.writeString(cfg, "# StageDesk web mirror: the port of the page on this computer (127.0.0.1 only)\nport=" + DEFAULT_PORT + "\n");
            }
            try (InputStream in = WebMirror.class.getResourceAsStream("/assets/stagedesk/web/mirror.html")) {
                page = in == null ? "missing page".getBytes(StandardCharsets.UTF_8)
                        : new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("/*SHORTCUTS*/{}", dev.tonyd365.stagedesk.desk.Shortcuts.json()).getBytes(StandardCharsets.UTF_8);
            }
            byte[] rnd = new byte[12];
            new SecureRandom().nextBytes(rnd);
            StringBuilder sb = new StringBuilder();
            for (byte b : rnd) {
                sb.append(String.format("%02x", b));
            }
            token = sb.toString();
            for (int p = want; p < want + 30 && server == null; p++) {
                try {
                    server = HttpServer.create(new InetSocketAddress(InetAddress.getByAddress(new byte[] {127, 0, 0, 1}), p), 16);
                    port = p;
                } catch (IOException busy) {
                    server = null;
                }
            }
            if (server == null) {
                StageDesk.LOGGER.warn("StageDesk web mirror: no free port from {}", want);
                return;
            }
            server.createContext("/", WebMirror::handle);
            server.setExecutor(Executors.newCachedThreadPool(r -> {
                Thread t = new Thread(r, "StageDesk web");
                t.setDaemon(true);
                return t;
            }));
            server.start();
            StageDesk.LOGGER.info("StageDesk web mirror on http://127.0.0.1:{}/ (the full link with its key is in chat)", port);
        } catch (Exception ex) {
            StageDesk.LOGGER.warn("StageDesk web mirror did not start", ex);
            server = null;
            return;
        }
    }

    /** The server bound the page to the desk at {@code pos}. */
    public static void bind(BlockPos pos) {
        if (!pos.equals(bound)) {
            CommandTyping.stop();
        }
        bound = pos;
        force = true;
    }

    public static BlockPos bound() {
        return bound;
    }

    private static DeskBlockEntity desk() {
        Minecraft mc = Minecraft.getInstance();
        BlockPos b = bound;
        if (b != null && mc.level != null && mc.level.getBlockEntity(b) instanceof DeskBlockEntity be && !be.isRemoved()) {
            return be;
        }
        return null;
    }

    // ---- frames (client thread) ----

    /** Every client tick: records the bound desk again when it changed (at most 20 times a second) and pushes what differs. */
    public static void tick(Minecraft mc) {
        if (server == null) {
            if (!tried) {
                serve();
            }
            return;
        }
        if (++pings % 300 == 0) {
            push(": ping\n\n");
        }
        if (CLIENTS.isEmpty()) {
            clientsSeen = 0;
            lastKey = null;
            return;
        }
        if (CLIENTS.size() != clientsSeen) {
            if (CLIENTS.size() > clientsSeen) {
                force = true; // a page opened: it gets everything again
                LAST.clear();
            }
            clientsSeen = CLIENTS.size();
        }
        DeskBlockEntity be = desk();
        String info = "{\"k\":\"info\",\"bound\":" + (bound != null) + ",\"here\":" + (be != null) + ",\"pos\":\""
                + (bound == null ? "" : bound.getX() + " " + bound.getY() + " " + bound.getZ()) + "\",\"sdx\":" + (be != null && be.sdx())
                + ",\"w\":" + (be != null && be.sdx() ? (int) SdxLayout.WIDTH : (int) DeskLayout.WIDTH) + ",\"typing\":" + (be != null && CommandTyping.active(be)) + "}";
        publish("info", info);
        if (be == null) {
            return;
        }
        long now = System.currentTimeMillis();
        List<Object> key = List.of(System.identityHashCode(be), be.version, CommandTyping.word(be), be.getLevel() == null ? 0 : be.getLevel().getDayTime() / 17);
        if (!force && (key.equals(lastKey) || now - lastAt < (now - hitAt < 500 ? 10 : 50))) {
            return;
        }
        force = false;
        lastKey = key;
        lastAt = now;
        for (int m = 0; m < 2; m++) {
            publish("m" + m, "{\"k\":\"m" + m + "\",\"d\":" + DisplayRenderer.record(be, m) + "}");
        }
        publish("deck", "{\"k\":\"deck\",\"d\":" + DeskRenderer.record(be) + "}");
    }

    private static void publish(String part, String json) {
        if (!json.equals(LAST.put(part, json))) {
            push("data: " + json + "\n\n");
        }
    }

    private static void push(String msg) {
        byte[] bytes = msg.getBytes(StandardCharsets.UTF_8);
        PUSH.execute(() -> {
            for (OutputStream o : CLIENTS) {
                try {
                    o.write(bytes);
                    o.flush();
                } catch (IOException gone) {
                    CLIENTS.remove(o);
                }
            }
        });
    }

    // ---- requests (server threads) ----

    private static void handle(HttpExchange x) throws IOException {
        try {
            String host = x.getRequestHeaders().getFirst("Host");
            Map<String, String> q = form(x.getRequestURI().getRawQuery());
            if (host == null || !(host.equals("127.0.0.1:" + port) || host.equals("localhost:" + port)) || !token.equals(q.get("t"))) {
                reply(x, 403, "text/plain", "forbidden".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String path = x.getRequestURI().getPath();
            if (x.getRequestMethod().equals("GET")) {
                if (path.equals("/events")) {
                    x.getResponseHeaders().add("Content-Type", "text/event-stream");
                    x.getResponseHeaders().add("Cache-Control", "no-cache");
                    x.sendResponseHeaders(200, 0);
                    OutputStream out = x.getResponseBody();
                    out.write("retry: 1000\n\n".getBytes(StandardCharsets.UTF_8));
                    out.flush();
                    CLIENTS.add(out);
                    return; // stays open; frames are written by the push thread
                }
                if (path.equals("/snapshot")) {
                    // everything now on the page in one answer (for a still picture: no event stream)
                    reply(x, 200, "application/json", ("[" + String.join(",", LAST.values()) + "]").getBytes(StandardCharsets.UTF_8));
                    return;
                }
                if (path.equals("/") || path.equals("/surface") || path.matches("/monitor/[12]")) {
                    reply(x, 200, "text/html; charset=utf-8", page);
                    return;
                }
                reply(x, 404, "text/plain", "not found".getBytes(StandardCharsets.UTF_8));
                return;
            }
            Map<String, String> f = form(new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String out = path.equals("/hit") ? onMain(() -> hit(f)) : path.equals("/type") ? onMain(() -> type(f)) : null;
            if (out == null) {
                reply(x, 404, "text/plain", "not found".getBytes(StandardCharsets.UTF_8));
            } else {
                reply(x, 200, "application/json", out.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ex) {
            reply(x, 500, "text/plain", "error".getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void reply(HttpExchange x, int code, String type, byte[] body) throws IOException {
        x.getResponseHeaders().add("Content-Type", type);
        x.getResponseHeaders().add("Cache-Control", "no-store");
        x.sendResponseHeaders(code, body.length);
        try (OutputStream o = x.getResponseBody()) {
            o.write(body);
        }
    }

    private static String onMain(java.util.function.Supplier<String> job) throws Exception {
        CompletableFuture<String> f = new CompletableFuture<>();
        Minecraft.getInstance().execute(() -> {
            try {
                f.complete(job.get());
            } catch (Throwable t) {
                f.completeExceptionally(t);
            }
        });
        return f.get(2, TimeUnit.SECONDS);
    }

    private static Map<String, String> form(String s) {
        Map<String, String> m = new HashMap<>();
        if (s != null) {
            for (String kv : s.split("&")) {
                int i = kv.indexOf('=');
                if (i > 0) {
                    m.put(kv.substring(0, i), java.net.URLDecoder.decode(kv.substring(i + 1), StandardCharsets.UTF_8));
                }
            }
        }
        return m;
    }

    /** A click (a 0 left, 1 right) or wheel notch (a 2 up, 3 down) at a point of a part: tested here with the same layout, sent as a packet. */
    static String hit(Map<String, String> f) {
        DeskBlockEntity be = desk();
        if (be == null) {
            return "{\"ok\":false}";
        }
        hitAt = System.currentTimeMillis();
        int part = Integer.parseInt(f.get("p")), action = Integer.parseInt(f.get("a"));
        double x = Double.parseDouble(f.get("x")), y = Double.parseDouble(f.get("y"));
        DeskLayout.Hit h = DeskBlock.webHit(be, part, x, y);
        String kind = h == null ? "" : h.kind();
        String held = f.get("drag");
        if (held != null && !held.equals(kind)) {
            return "{\"ok\":true,\"kind\":\"" + kind + "\",\"drag\":false}";
        }
        if (action == 0 && kind.equals("cmdline")) {
            CommandTyping.start(be); // as in game: a left click on the command line starts typing there
            return "{\"ok\":true,\"kind\":\"cmdline\",\"drag\":false}";
        }
        if (action < 2) {
            CommandTyping.stop();
        }
        FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buf.writeBlockPos(be.getBlockPos());
        buf.writeByte(part);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeByte(action);
        NetworkManager.sendToServer(StageDesk.WEB_HIT, buf);
        boolean drag = h != null && ((h.flags() & Box.DRAG) != 0 || HELD.contains(kind));
        return "{\"ok\":true,\"kind\":\"" + kind.replaceAll("[^a-z0-9_]", "") + "\",\"drag\":" + drag + "}";
    }

    /** Keyboard typing of the page, through the same path as typing in game. */
    static String type(Map<String, String> f) {
        DeskBlockEntity be = desk();
        if (f.get("w") != null && be != null) {
            // an Eos keyboard shortcut of the page (Shortcuts): the desk key's word goes to the desk as typed
            CommandTyping.sendWordTo(be, f.get("w"));
            return "{\"ok\":true}";
        }
        if (be == null || !CommandTyping.active(be)) {
            return "{\"ok\":false}";
        }
        String c = f.get("c"), k = f.get("k");
        if (c != null && !c.isEmpty()) {
            CommandTyping.charTyped(c.charAt(0));
        } else if (k != null) {
            CommandTyping.keyPressed(switch (k) {
                case "Enter" -> GLFW.GLFW_KEY_ENTER;
                case "Backspace" -> GLFW.GLFW_KEY_BACKSPACE;
                case "Escape" -> GLFW.GLFW_KEY_ESCAPE;
                case "Delete" -> GLFW.GLFW_KEY_DELETE;
                case "ArrowLeft" -> GLFW.GLFW_KEY_LEFT;
                case "ArrowRight" -> GLFW.GLFW_KEY_RIGHT;
                case "Home" -> GLFW.GLFW_KEY_HOME;
                case "End" -> GLFW.GLFW_KEY_END;
                default -> -1;
            });
        }
        return "{\"ok\":true}";
    }
}
