package dev.tonyd365.stagedesk.client;

import dev.imabad.theatrical.blockentities.light.BaseDMXConsumerLightBlockEntity;
import dev.tonyd365.stagedesk.StageDesk;
import dev.tonyd365.stagedesk.desk.DeskBlock;
import dev.tonyd365.stagedesk.desk.DeskBlockEntity;
import dev.tonyd365.stagedesk.desk.DeskLayout;
import java.util.ArrayList;
import java.util.List;
import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
//? if >=1.20
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
//? if >=1.20
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * {@code -Pselftest=true}: makes a flat world, places an SD-1 and a Theatrical LED fresnel, types
 * commands on the desk, records and plays cues, logs the fixture's DMX intensity, takes a
 * screenshot and quits. Every line starts with "selftest:"; the last says PASS or FAIL.
 */
public final class SelfTest {

    private static int tick, stage;
    private static int y;
    private static final BlockPos DESK = new BlockPos(0, 0, 0);
    private static final List<String> FAILS = new ArrayList<>();

    private SelfTest() {
    }

    public static void register() {
        if (Boolean.getBoolean("stagedesk.selftest")) {
            ClientTickEvent.CLIENT_POST.register(SelfTest::tick);
        }
    }

    private static void log(String s, Object... a) {
        // a constant format: what the self-test logs never becomes the format itself
        StageDesk.LOGGER.info("selftest: {}", org.slf4j.helpers.MessageFormatter.arrayFormat(s, a).getMessage());
    }

    private static void tick(Minecraft mc) {
        tick++;
        mc.options.pauseOnLostFocus = false;
        if (stage == 0 && mc.screen instanceof TitleScreen && tick > 40) {
            stage = 1;
            //? if >=1.20 {
            LevelSettings settings = new LevelSettings("stagedesk-selftest", GameType.CREATIVE, false, Difficulty.PEACEFUL,
                    true, new GameRules(), WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("stagedesk-selftest-" + System.currentTimeMillis(), settings,
                    new WorldOptions(1L, false, false),
                    reg -> reg.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
            //?} else {
            /*LevelSettings settings = new LevelSettings("stagedesk-selftest", GameType.CREATIVE, false, Difficulty.PEACEFUL,
                    true, new GameRules(), net.minecraft.world.level.DataPackConfig.DEFAULT);
            var reg = net.minecraft.core.RegistryAccess.builtinCopy().freeze();
            mc.createWorldOpenFlows().createFreshLevel("stagedesk-selftest-" + System.currentTimeMillis(), settings, reg,
                    reg.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldGenSettings(1L, false, false));
            *///?}
            return;
        }
        if (stage == 0 || mc.getSingleplayerServer() == null || mc.player == null) {
            return;
        }
        var server = mc.getSingleplayerServer();
        if (stage == 1) {
            stage = 2;
            tick = 0;
            server.execute(() -> { build(server.overworld()); extraLights(server.overworld()); });
        } else if (stage == 2 && tick == 20) {
            server.execute(() -> step1(server.overworld()));
        } else if (stage == 2 && tick == 30) {
            server.execute(() -> step2(server.overworld()));
        } else if (stage == 2 && tick == 55) {
            server.execute(() -> step3(server.overworld()));
        } else if (stage == 2 && tick == 85) {
            server.execute(() -> step4(server.overworld()));
            mc.options.hideGui = true;
        } else if (stage == 2 && tick == 90) {
            server.execute(() -> {
                var cd = desk(server.overworld());
                cd.engine.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.COLOR);
                chartAt0 = chartRect(cd.engine, 0);
                cd.changed();
                // the chart is out of reach (8 blocks) from where the earlier steps left the player: stand closer
                server.getPlayerList().getPlayers().get(0).teleportTo(server.overworld(), -0.45, y + 1.3, -0.2, 0F, 12F);
            });
        } else if (stage == 2 && tick == 100 && chartAt0 == null) {
            tick--; // the server is still busy with the earlier steps (slower with docshots): wait for the chart position
        } else if (stage == 2 && tick == 100) {
            // a real client right-click: aim the client player at the green part of the chart and use
            var cp = dev.tonyd365.stagedesk.desk.ColorPicker.class;
            double px = 0.2, py = 0.7;
            double[] ch0 = chartAt0;
            double gu = DeskLayout.gx(0, ch0[0] + px / dev.tonyd365.stagedesk.desk.ColorPicker.XMAX * (ch0[1] - ch0[0]));
            double gsv = ch0[2] + py / dev.tonyd365.stagedesk.desk.ColorPicker.YMAX * (ch0[3] - ch0[2]);
            double dd = DeskLayout.SCR_D0 + DeskLayout.SCR_DD * gsv, hh = DeskLayout.SCR_H0 + DeskLayout.SCR_DH * gsv;
            // stand where the server put the player (its teleport may not have reached the client yet), then aim
            mc.player.setPos(mc.getSingleplayerServer().getPlayerList().getPlayers().get(0).position());
            mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new net.minecraft.world.phys.Vec3(1 - gu / 16, y + hh / 16, dd / 16));
            log("client click sent: {}", DeskHud.use());
        } else if (stage == 2 && tick >= 101 && tick <= 108) {
            // a held button: each tick the crosshair is on another point of the chart and a sample is sent
            double[] xs = {0.12, 0.30, 0.45, 0.60, 0.70, 0.55, 0.35, 0.2};
            double px = xs[tick - 101], py = tick == 108 ? 0.7 : 0.3 + 0.05 * (tick - 101);
            double[] ch0 = chartAt0;
            double gu = DeskLayout.gx(0, ch0[0] + px / dev.tonyd365.stagedesk.desk.ColorPicker.XMAX * (ch0[1] - ch0[0]));
            double gsv = ch0[2] + py / dev.tonyd365.stagedesk.desk.ColorPicker.YMAX * (ch0[3] - ch0[2]);
            double dd = DeskLayout.SCR_D0 + DeskLayout.SCR_DD * gsv, hh = DeskLayout.SCR_H0 + DeskLayout.SCR_DH * gsv;
            mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new net.minecraft.world.phys.Vec3(1 - gu / 16, y + hh / 16, dd / 16));
            boolean sent = DeskHud.holdSample(true);
            if (tick == 101) {
                heldSent = 0;
                heldSeen.clear();
            }
            heldSent += sent ? 1 : 0;
            server.execute(() -> {
                var pe = desk(server.overworld()).engine;
                heldSeen.add(Math.round(pe.progP[0][dev.tonyd365.stagedesk.desk.DeskEngine.RED]) * 1000 + Math.round(pe.progP[0][dev.tonyd365.stagedesk.desk.DeskEngine.GREEN]));
            });
        } else if (stage == 2 && tick == 109) {
            server.execute(() -> expect("Held button on a drag-flagged chart: samples sent every tick and the value follows the crosshair",
                    heldSent >= 6 && new java.util.HashSet<>(heldSeen).size() > 2));
        } else if (stage == 2 && tick == 110) {
            server.execute(() -> {
                var e = desk(server.overworld()).engine;
                e.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.BROWSER);
                expect("Client right-click on the chart turns chan 1 green", e.progP[0][dev.tonyd365.stagedesk.desk.DeskEngine.GREEN] == 100
                        && e.progP[0][dev.tonyd365.stagedesk.desk.DeskEngine.RED] < 60);
            });
        } else if (stage == 2 && tick == 140) {
            log("desk render: {} ms per frame over {} frames (fps {})", String.format("%.2f", DeskRenderer.RENDER_NS / 1e6 / Math.max(1, DeskRenderer.RENDERS)), DeskRenderer.RENDERS,
                    //? if >=1.20 {
                    mc.getFps());
                    //?} else
                    /*mc.fpsString);*/
            Screenshot.grab(mc.gameDirectory, "stagedesk-sd1.png", mc.getMainRenderTarget(), m -> log("{}", m.getString()));
        } else if (stage == 2 && tick == 145) {
            server.execute(() -> server.getPlayerList().getPlayers().get(0).teleportTo(server.overworld(), -0.45, y + 1.3, -0.2, 0F, 12F));
        } else if (stage == 2 && tick == 175) {
            Screenshot.grab(mc.gameDirectory, "stagedesk-monitor.png", mc.getMainRenderTarget(), m -> log("{}", m.getString()));
        } else if (stage == 2 && tick == 178) {
            server.execute(() -> sdxTest(server.overworld()));
        } else if (stage == 2 && tick == 200) {
            Screenshot.grab(mc.gameDirectory, "stagedesk-sdx.png", mc.getMainRenderTarget(), m -> log("{}", m.getString()));
        } else if (stage == 2 && tick == 204) {
            // screen view: the camera in front of both monitors; the pointer's ray reaches each monitor
            if (mc.level.getBlockEntity(DESK.atY(y)) instanceof DeskBlockEntity cbe) {
                MonitorView.enter(cbe);
                var left = DeskBlock.hitFor(cbe, MonitorView.eye(), MonitorView.ray(-0.5, 0.3));
                var right = DeskBlock.hitFor(cbe, MonitorView.eye(), MonitorView.ray(0.5, 0.3));
                var dl = cbe.getBlockPos();
                var ev = MonitorView.eye().subtract(dl.getX(), dl.getY(), dl.getZ());
                double[] gl = DeskBlock.panelOf(cbe.getBlockState().getValue(DeskBlock.FACING), ev, true);
                double[] lv = DeskBlock.panelOf(cbe.getBlockState().getValue(DeskBlock.FACING), MonitorView.ray(-0.5, 0.3), false);
                double[] rv = DeskBlock.panelOf(cbe.getBlockState().getValue(DeskBlock.FACING), MonitorView.ray(0.5, 0.3), false);
                double[] pl = DeskLayout.glassPoint(gl[0], gl[1], gl[2], lv[0], lv[1], lv[2]);
                double[] pr = DeskLayout.glassPoint(gl[0], gl[1], gl[2], rv[0], rv[1], rv[2]);
                log("screen view: eye {} left {} right {}", MonitorView.eye(), left == null ? "null" : left.kind(), right == null ? "null" : right.kind());
                expect("Screen view: the pointer reaches monitor 1 on the left and monitor 2 on the right",
                        MonitorView.active() && pl != null && pl[0] == 0 && pr != null && pr[0] == 1);
                mc.setScreen(null);
                expect("Esc (closing the screen) leaves the screen view", !MonitorView.active());
            }
        } else if (stage == 2 && tick == 205) {
            // a normal in-game click binds the web page; done here as the server does it on a click
            server.execute(() -> DeskBlock.bindWeb(server.getPlayerList().getPlayers().get(0), desk(server.overworld())));
        } else if (stage == 2 && tick == 206) {
            // the web page is used with the game window in the background, where the game pauses: the test runs the same way
            server.execute(() -> {
                var sd = desk(server.overworld());
                var se = sd.engine;
                int spot = dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY.stream().map(dev.tonyd365.stagedesk.desk.DeskEngine.FixtureType::name).toList().indexOf("Spot 14ch");
                webKeepType = se.type[99];
                se.type[99] = spot;
                se.selection = new int[] {99};
                se.setParam(dev.tonyd365.stagedesk.desk.DeskEngine.PAN, 50);
                se.setParam(dev.tonyd365.stagedesk.desk.DeskEngine.TILT, 50);
                se.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.MLCTRL);
                se.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.MLCTRL);
                sd.changed();
            });
        } else if (stage == 2 && tick == 208) {
            mc.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
            webTest(server);
        } else if (stage == 2 && tick == 210 && !webDone) {
            tick--; // wait for the web page test (it runs on its own thread: its requests need this one)
            if (++webWait > 400) {
                expect("Web mirror test finished", false);
                webDone = true;
            }
        } else if (stage == 2 && tick == 210) {
            log("desk render (with SD-X): {} ms per frame", String.format("%.2f", DeskRenderer.RENDER_NS / 1e6 / Math.max(1, DeskRenderer.RENDERS)));
            fadeModelTests();
            EngineTests2b.run();
            EngineTests3.run();
            EngineTests4.run();
            EngineTests5.run();
            EngineTests6.run();
            EngineTests7.run();
            EngineTests8.run();
            EngineTests9.run();
            EngineTests10.run();
            EngineTests11.run();
            EngineTests12.run();
            EngineTests13.run();
            EngineTests14.run();
            EngineTests15.run();
            log(FAILS.isEmpty() ? "PASS" : "FAIL {}", FAILS);
            if (Boolean.getBoolean("stagedesk.docshots")) {
                stage = 3;
                tick = 0;
            } else {
                mc.stop();
            }
        } else if (stage == 3) {
            docShots(mc, server);
        }
    }

    private static volatile boolean webDone;
    private static int webKeepType;
    private static int webWait;

    /**
     * The web mirror: fetches the page (and is refused without the token), reads the live frames of the bound desk over
     * the event stream, posts a key press as the page does and checks the engine and the frames reacted.
     */
    private static void webTest(net.minecraft.server.MinecraftServer server) {
        var be = (DeskBlockEntity) Minecraft.getInstance().level.getBlockEntity(DESK.atY(y)); // the client's copy: the change has to come back
        var key = DeskLayout.KEYS.stream().filter(k -> k.key().equals("1")).findFirst().orElseThrow();
        String before = be.engine.commandLine();
        expect("Web mirror runs and the page is bound to the desk after a click", WebMirror.running() && WebMirror.bound() != null);
        String base = WebMirror.url();
        if (base.isEmpty()) {
            webDone = true;
            return;
        }
        Thread t = new Thread(() -> {
            try {
                var http = java.net.http.HttpClient.newHttpClient();
                java.util.function.Function<String, java.net.http.HttpRequest.Builder> req = u -> java.net.http.HttpRequest.newBuilder(java.net.URI.create(u));
                var page = http.send(req.apply(base).GET().build(), java.net.http.HttpResponse.BodyHandlers.ofString());
                expect("Web mirror serves the page", page.statusCode() == 200 && page.body().contains("<canvas"));
                var denied = http.send(req.apply(base.substring(0, base.indexOf("?t="))).GET().build(), java.net.http.HttpResponse.BodyHandlers.ofString());
                expect("Web mirror refuses a request without the token", denied.statusCode() == 403);
                String root = base.substring(0, base.indexOf("/?t="));
                String tk = base.substring(base.indexOf("?t="));
                var events = http.send(req.apply(root + "/events" + tk).GET().build(), java.net.http.HttpResponse.BodyHandlers.ofInputStream());
                var in = new java.io.BufferedReader(new java.io.InputStreamReader(events.body(), java.nio.charset.StandardCharsets.UTF_8));
                var got = new java.util.concurrent.ConcurrentHashMap<String, String>();
                var reader = new Thread(() -> {
                    try {
                        String line;
                        while ((line = in.readLine()) != null) {
                            if (line.startsWith("data: ")) {
                                String k = line.substring(12, line.indexOf('"', 12));
                                got.put(k, line);
                            }
                        }
                    } catch (java.io.IOException done) {
                        // closed
                    }
                });
                reader.setDaemon(true);
                reader.start();
                for (int i = 0; i < 100 && !(got.containsKey("m0") && got.containsKey("m1") && got.containsKey("deck") && got.containsKey("info")); i++) {
                    Thread.sleep(100);
                }
                log("web frames: {}", got.keySet());
                expect("Web mirror state frame: info says bound", got.getOrDefault("info", "").contains("\"bound\":true") && got.getOrDefault("info", "").contains("\"here\":true"));
                expect("Web mirror state frame: both monitors and the deck are drawn", got.getOrDefault("m0", "").length() > 500 && got.getOrDefault("m1", "").length() > 500
                        && got.getOrDefault("deck", "").contains("[3,\"") && got.getOrDefault("deck", "").contains("[2,"));
                String m0Before = got.getOrDefault("m0", "");
                got.remove("m0");
                double u = (key.u0() + key.u1()) / 2, d = (key.d0() + key.d1()) / 2;
                var post = http.send(req.apply(root + "/hit" + tk).header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(java.net.http.HttpRequest.BodyPublishers.ofString("p=2&a=0&x=" + u + "&y=" + d)).build(), java.net.http.HttpResponse.BodyHandlers.ofString());
                log("web hit answer: {}", post.body());
                expect("Web mirror hit-test finds the key", post.body().contains("\"kind\":\"key\""));
                String after = before;
                for (int i = 0; i < 50 && after.equals(before); i++) {
                    Thread.sleep(100);
                    after = be.engine.commandLine();
                }
                log("web key press: command line '{}' -> '{}'", before, after);
                expect("Web mirror key press reached the engine", !after.equals(before));
                for (int i = 0; i < 50 && !got.containsKey("m0"); i++) {
                    Thread.sleep(100);
                }
                expect("Web mirror monitor frame follows the change live", got.containsKey("m0") && !got.get("m0").equals(m0Before));
                // real clicks of the page on both monitors and the surface, with the game paused (its window is in the background)
                var ce = be.engine;
                int PAN = dev.tonyd365.stagedesk.desk.DeskEngine.PAN, TILT = dev.tonyd365.stagedesk.desk.DeskEngine.TILT;
                expect("Web test: the game is paused while the page is used", Minecraft.getInstance().isPaused());
                expect("Web test: ML Controls with the Spot selected reached the client copy", await(() -> ce.selection.length == 1
                        && ce.displays.current(0) == dev.tonyd365.stagedesk.desk.Displays.MLCTRL && ce.displays.current(1) == dev.tonyd365.stagedesk.desk.Displays.MLCTRL));
                java.util.function.BiFunction<Integer, double[], String> web = (part, xy) -> {
                    try {
                        return http.send(req.apply(root + "/hit" + tk).header("Content-Type", "application/x-www-form-urlencoded")
                                .POST(java.net.http.HttpRequest.BodyPublishers.ofString("p=" + part + "&a=0&x=" + (part < 2 ? xy[0] * DeskLayout.KX : xy[0]) + "&y=" + xy[1])).build(),
                                java.net.http.HttpResponse.BodyHandlers.ofString()).body();
                    } catch (Exception ex) {
                        return "error " + ex;
                    }
                };
                for (int mm = 0; mm < 2; mm++) {
                    String mn = "monitor " + (mm + 1);
                    var tool = DeskLayout.mlCells(ce, mm).stream().filter(c -> c.kind().equals("tool") && c.page() == 1).findFirst().orElseThrow();
                    double tb0 = tool.s0() + 0.2 + DeskLayout.ML_BTN, tb1 = tool.s1() - DeskLayout.ML_TITLE, tw = tool.x1() - tool.x0() - 0.4;
                    String ans = web.apply(mm, new double[] {tool.x0() + 0.2 + 0.1 * tw, tb0 + 0.9 * (tb1 - tb0)});
                    log("web click {} Pan/Tilt pad: {}", mn, ans);
                    expect("Web click on the Pan/Tilt pad of " + mn + " moves Pan and Tilt", await(() -> Math.abs(ce.paramOut(99, PAN) - 10) <= 3 && Math.abs(ce.paramOut(99, TILT) - 90) <= 3));
                    web.apply(mm, new double[] {tool.x0() + 0.2 + 0.8 * tw, tb0 + 0.2 * (tb1 - tb0)});
                    expect("A second web click on the same pad (game still paused) moves it again", await(() -> Math.abs(ce.paramOut(99, PAN) - 80) <= 3 && Math.abs(ce.paramOut(99, TILT) - 20) <= 3));
                    for (int q : new int[] {PAN, TILT}) {
                        String pn = dev.tonyd365.stagedesk.desk.DeskEngine.PARAMS[q];
                        var strip = DeskLayout.mlCells(ce, mm).stream().filter(c -> c.kind().equals("strip") && c.page() == 1 && c.q() == q).findFirst().orElseThrow();
                        double[] z = DeskLayout.stripZones(strip);
                        double sx = (strip.x0() + strip.x1()) / 2;
                        web.apply(mm, new double[] {sx, z[4] + 0.25 * (z[3] - z[4])});
                        expect("Web click on the " + pn + " slider of " + mn, await(() -> Math.abs(ce.paramOut(99, q) - 25) <= 3));
                        web.apply(mm, new double[] {sx, (z[1] + z[2]) / 2});
                        expect("Web click on the " + pn + " Max button of " + mn, await(() -> Math.round(ce.paramOut(99, q)) == 100));
                        web.apply(mm, new double[] {sx, strip.s0() + 0.45});
                        expect("Web click on the " + pn + " Min button of " + mn, await(() -> Math.round(ce.paramOut(99, q)) == 0));
                    }
                }
                {
                    // monitor 2's lower band starts as Eos's Browser: its Intens key brings the encoders
                    web.apply(1, new double[] {DeskLayout.CIA_GX0 + DeskLayout.CIA_GPITCH + DeskLayout.CIA_GW / 2,
                        DeskLayout.CIA_S1 - 0.05 - 5 * DeskLayout.CIA_GROW - DeskLayout.CIA_GH / 2});
                    expect("Web click on the Browser's Intens key shows the encoders", await(() -> ce.ciaEnc));
                    // monitor 2's encoders: the Focus page (a category key), then [+] of the first encoder
                    var cats = dev.tonyd365.stagedesk.ui.Tabs.layoutChrome(dev.tonyd365.stagedesk.ui.Tabs.chrome(ce, 1));
                    var cat = dev.tonyd365.stagedesk.ui.Tabs.find(cats, "ciaCat");
                    web.apply(1, new double[] {(cat.x0 + cat.x1) / 2, (cat.s0 + cat.s1) / 2});
                    expect("Web click on a category key of the encoder band", await(() -> ce.encPage == 0));
                    var cat1 = cats.kids.stream().flatMap(c -> c.kids.stream()).flatMap(c -> c.kids.stream()).filter(c -> "ciaCat".equals(c.paint) && Integer.valueOf(1).equals(c.data)).findFirst().orElseThrow();
                    web.apply(1, new double[] {(cat1.x0 + cat1.x1) / 2, (cat1.s0 + cat1.s1) / 2});
                    expect("Web click on the Focus category key", await(() -> ce.encPage == 1));
                    int enc0 = Math.round(ce.paramOut(99, ce.encParams()[0]));
                    web.apply(1, new double[] {DeskLayout.CIA_ENC_X0 + (46 - DeskLayout.CIA_ENC_X0) / 4 * 0.75, DeskLayout.CIA_S0 + 1.4});
                    expect("Web click on the + half of the first encoder", await(() -> Math.round(ce.paramOut(99, ce.encParams()[0])) == enc0 + 5));
                    var sk = dev.tonyd365.stagedesk.ui.Tabs.find(cats, "softKey");
                    String sa = web.apply(1, new double[] {(sk.x0 + sk.x1) / 2, (sk.s0 + sk.s1) / 2});
                    expect("Web click on the first softkey of monitor 2 is a softkey", sa.contains("\"kind\":\"soft\""));
                }
                {
                    // the surface: the same key twice in a row (the second must not be taken for a double tap) and another key
                    var k1 = DeskLayout.KEYS.stream().filter(k -> k.key().equals("1")).findFirst().orElseThrow();
                    var k2 = DeskLayout.KEYS.stream().filter(k -> k.key().equals("2")).findFirst().orElseThrow();
                    String c0 = ce.commandLine();
                    web.apply(2, new double[] {(k1.u0() + k1.u1()) / 2, (k1.d0() + k1.d1()) / 2});
                    expect("Web click on a key of the surface (again)", await(() -> !ce.commandLine().equals(c0)));
                    String c1 = ce.commandLine();
                    web.apply(2, new double[] {(k2.u0() + k2.u1()) / 2, (k2.d0() + k2.d1()) / 2});
                    expect("Web click on another key of the surface", await(() -> !ce.commandLine().equals(c1)));
                }
                {
                    // a tab of monitor 1
                    var bar = dev.tonyd365.stagedesk.ui.Tabs.layoutChrome(dev.tonyd365.stagedesk.ui.Tabs.chrome(ce, 0));
                    var tab0 = dev.tonyd365.stagedesk.ui.Tabs.find(bar, "tabBar").kids.stream().filter(c -> "tab".equals(c.paint) && Integer.valueOf(0).equals(c.data)).findFirst().orElseThrow();
                    web.apply(0, new double[] {tab0.x0 + 0.5, (tab0.s0 + tab0.s1) / 2});
                    expect("Web click on a tab of monitor 1 brings it to the front", await(() -> ce.displays.current(0) != dev.tonyd365.stagedesk.desk.Displays.MLCTRL));
                }
                Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(null));
                events.body().close();
                String shot = System.getenv("STAGEDESK_WEBSHOT");
                if (shot != null && !shot.isEmpty()) {
                    // a picture of the page in headless Chrome (only when asked for: STAGEDESK_WEBSHOT=<png path>)
                    var pr = new ProcessBuilder("/Applications/Google Chrome.app/Contents/MacOS/Google Chrome", "--headless=new", "--disable-gpu",
                            "--window-size=1500,1150", "--virtual-time-budget=4000", "--screenshot=" + shot, base + "&shot=1")
                            .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
                    if (!pr.waitFor(40, java.util.concurrent.TimeUnit.SECONDS)) {
                        pr.destroyForcibly();
                    }
                    log("web screenshot taken: {}", new java.io.File(shot).length() > 0);
                }
            } catch (Throwable ex) {
                log("web test error: {} cause {} (server {})", ex.toString(), ex.getCause(), base);
                StageDesk.LOGGER.warn("web test", ex);
                expect("Web mirror test ran without error", false);
            } finally {
                Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(null));
                server.execute(() -> {
                    var sd = desk(server.overworld());
                    sd.engine.type[99] = webKeepType;
                    sd.engine.selection = new int[0];
                    sd.engine.displays.close(0, sd.engine.displays.active[0]);
                    sd.engine.displays.close(1, sd.engine.displays.active[1]);
                    sd.changed();
                });
                webDone = true;
            }
        }, "selftest web");
        t.setDaemon(true);
        t.start();
    }

    /** Deck views for the wiki: name, x, height above the desk, z, yaw, pitch. */
    private static final Object[][] DECK_SHOTS = {
        {"deck-faders-left", -1.2, 1.5, -0.6, 0F, 50F}, {"deck-faders-right", -2.9, 1.5, -0.6, 0F, 50F},
        {"deck-playback", -3.45, 1.3, -0.4, 0F, 55F}, {"deck-keypad", -4.6, 1.5, -0.6, 0F, 55F},
        {"deck-wheel", -5.65, 1.3, -0.4, 0F, 55F}, {"deck-whole", -3.0, 3.6, -3.4, 0F, 40F},
        {"sdx-whole", 26.0, 4.2, -4.6, 0F, 40F},
        {"front-sd1", -3.0, 2.2, -6.5, 0F, 10F}, {"front-sdx", 26.0, 2.2, -7.5, 0F, 10F}};

    /** {@code -Pdocshots=true}: after the self-test, one screenshot per deck area and per display (doc-*.png). */
    private static void docShots(Minecraft mc, net.minecraft.server.MinecraftServer server) {
        int n = tick / 15, at = tick % 15;
        var defs = dev.tonyd365.stagedesk.desk.Displays.ALL;
        if (n < DECK_SHOTS.length) {
            Object[] s = DECK_SHOTS[n];
            if (at == 0) {
                server.execute(() -> server.getPlayerList().getPlayers().get(0).teleportTo(server.overworld(), (double) s[1], y + (double) s[2], (double) s[3], (float) s[4], (float) s[5]));
            } else if (at == 12) {
                Screenshot.grab(mc.gameDirectory, "doc-" + s[0] + ".png", mc.getMainRenderTarget(), m -> { });
            }
            return;
        }
        int i = n - DECK_SHOTS.length;
        String[] mlShots = {"spot", "spot-form", "none", "dimmer", "allnps", "led", "spot-m2"};
        if (i >= defs.size() && i < defs.size() + mlShots.length) {
            String shot = mlShots[i - defs.size()];
            if (at == 0) {
                server.execute(() -> {
                    if (shot.equals("spot-m2")) {
                        faceMonitor2(server);
                    } else {
                        faceMonitor(server);
                    }
                    var e = desk(server.overworld()).engine;
                    var lib = dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY.stream().map(dev.tonyd365.stagedesk.desk.DeskEngine.FixtureType::name).toList();
                    for (int c = 100; c < 104; c++) {
                        e.type[c] = lib.indexOf("Spot 14ch");
                    }
                    e.type[110] = 0;
                    e.type[111] = lib.indexOf("LED Fresnel");
                    e.selection = new int[] {100, 101, 102, 103};
                    e.setParam(dev.tonyd365.stagedesk.desk.DeskEngine.INT, 80);
                    e.mlTool(1, 0.35, 0.6);
                    e.mlTool(2, 0.6, 0.7);
                    e.mlTool(4, 0.6, 0.9);
                    e.setParam(dev.tonyd365.stagedesk.desk.DeskEngine.FOCUS, 40);
                    e.setParam(dev.tonyd365.stagedesk.desk.DeskEngine.IRIS, 70);
                    e.mlStart = shot.equals("spot-form") ? 5 : 0;
                    e.mlAllNps = shot.equals("allnps");
                    e.selection = switch (shot) {
                        case "none", "allnps" -> new int[0];
                        case "dimmer" -> new int[] {110};
                        case "led" -> new int[] {111};
                        default -> e.selection;
                    };
                    e.displays.open(shot.equals("spot-m2") ? 1 : 0, dev.tonyd365.stagedesk.desk.Displays.MLCTRL);
                    e.syncMode();
                    desk(server.overworld()).changed();
                });
            } else if (at == 12) {
                Screenshot.grab(mc.gameDirectory, "doc-ml-" + shot + ".png", mc.getMainRenderTarget(), m -> { });
            }
            return;
        }
        int j = i - defs.size() - mlShots.length;
        // Channel list: record a group, then Group n + Shift Flexi shows only those channels in Live
        String[][] clShots = {
            {"cl-live", "1", "SNEAK 0 ENTER CHAN 2 1 THRU 2 6 AT 5 0 ENTER CHAN 4 1 PLUS 4 3 PLUS 4 5 AT FULL ENTER"},
            {"cl-record", "1", "CHAN 2 1 THRU 2 6 PLUS 4 1 PLUS 4 3 PLUS 4 5 REC GROUP 2 0"},
            {"cl-groups", String.valueOf(dev.tonyd365.stagedesk.desk.Displays.GROUPS), "ENTER", "keys first"},
            {"gl-new", String.valueOf(dev.tonyd365.stagedesk.desk.Displays.GROUPS), "GROUP 3 0 ENTER 3 1 THRU 3 4"},
            {"gl-filled", String.valueOf(dev.tonyd365.stagedesk.desk.Displays.GROUPS), "PLUS 5 1 ENTER"},
            {"gl-insert", String.valueOf(dev.tonyd365.stagedesk.desk.Displays.GROUPS), "5 1 INSBEFORE 3 1 ENTER"},
            {"gl-numeric", String.valueOf(dev.tonyd365.stagedesk.desk.Displays.GROUPS), "FORMAT"},
            {"cl-select", "1", "GROUP 2 0 ENTER"},
            {"cl-view", "1", "SHIFT FLEXI"},
            {"cl-view-cmd", "1", "CHAN 4 1 AT 3 0"},
            {"tv-table", "1", "ESC FORMAT"},
            {"tv-table-scroll", "1", "1 0 1 THRU 1 0 2 AT FULL ENTER"},
            {"fsb-faders", "2", "SNEAK 0 ENTER"},
            {"fsb-match", "2", "CLR"},
            {"fsb-match-deck", "2", "CLR"},
            {"fsb-channels", "2", "CLR"},
            {"menu-live", "1", "CLR"},
            {"menu-tab", "1", "CLR"},
            {"psd-eos", "2", "CLR"},
            {"psd-eos-live", "1", "CLR"},
            {"blind-cue", "1", "BLIND CUE 2 ENTER"},
            {"blind-sheet", "1", "FORMAT FORMAT"},
            {"about-ch", "2", "LIVE CHAN 7 1 ABOUT"},
            {"magic-sheet", "1", "CLR"},
            {"magic-sheet-bg", "1", "CLR"},
            {"frames-split", "1", "CLR"},
            {"pal-opts", "1", "CLR"},
            {"ds-gold", "1", "CLR"},
            {"ds-chooser", "1", "CLR"},
            {"fx-editor", "1", "CLR"},
            {"m2-cia", "1", "CLR"},
            {"m2-cia-enc", "1", "CLR"},
            {"about-target", "2", "CLR"},
            {"file-browser", "2", "CLR"},
            {"file-unsaved", "2", "CLR"},
            {"file-parts", "2", "CLR"},
            {"patch-chan", "1", "CLR"},
            {"patch-addr", "1", "CLR"},
            {"output-eos", "1", "CLR"},
            {"park-eos", "1", "CLR"},
            {"file-clear", "2", "CLR"},
            {"clear-confirm", "2", "CLR"},
            {"help-key", "2", "CLR"},
            {"setup", "2", "CLR"},
            {"tab-inst", "1", "CLR"},
            {"m2-psd", "2", "CLR"},
            {"m2-faders", "2", "CLR"},
            {"m2-browser", "2", "CLR"},
            {"m2-color", "2", "CLR"},
            {"m2-ml", "2", "CLR"},
            {"m2-sheet", "2", "CLR"},
            {"m2-output", "2", "CLR"},
            {"m2-custom", "2", "CLR"},
            {"m2-about", "2", "CLR"},
            {"m2-channels", "2", "CLR"},
            {"typing", "2", "CLR"},
            {"type-error", "2", "CLR"},
            {"label-typing", "2", "CLR"},
            {"macro-edit", "2", "CLR"},
            {"list-props", "2", "CLR"},
            {"home-layout", "0", "CLR"},
            {"home-snaps", "0", "CLR"},
            {"home-workspaces", "0", "CLR"},
            {"psd-split", "2", "CLR"},
            {"psd-faders", "2", "CLR"},
            {"quick-access", "1", "CLR"},
            {"about-sections", "2", "CLR"},
            {"history-redo", "2", "CLR"},
            {"color-spaces", "2", "CLR"},
            {"ml-fold", "2", "CLR"},
            {"output-side", "2", "CLR"}, {"gel-picker", "2", "CLR"}, {"cue-partition", "2", "CLR"},
            {"a3d", "1", "CLR"}, {"ms-edit", "1", "CLR"}};
        if (j >= 0 && j < clShots.length) {
            String[] c = clShots[j];
            if (at == 0) {
                server.execute(() -> {
                    faceMonitor(server);
                    var d = desk(server.overworld());
                    if (j == 0) {
                        d.engine.selection = new int[0];
                        d.engine.tokens.clear();
                    }
                    if (c[0].startsWith("tv")) {
                        var lib = dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY.stream().map(dev.tonyd365.stagedesk.desk.DeskEngine.FixtureType::name).toList();
                        d.engine.flexi = 0;
                        d.engine.groupNumeric = false;
                        for (int ch = 100; ch < 104; ch++) {
                            d.engine.type[ch] = lib.indexOf("Spot 14ch");
                        }
                        d.engine.type[104] = lib.indexOf("LED Fresnel");
                        d.engine.type[105] = lib.indexOf("LED Fresnel");
                    }
                    if (c.length > 3) {
                        keys(d, c[2]);
                    }
                    d.engine.displays.open(0, Integer.parseInt(c[1]));
                    d.engine.syncMode();
                    if (c.length <= 3) {
                        keys(d, c[2]);
                    }
                    if (c[0].startsWith("tv")) {
                        d.engine.displays.scroll[0] = c[0].equals("tv-table-scroll") ? 5 : 0;
                    }
                    if (c[0].startsWith("file-")) {
                        // the File browser on monitor 2 with two shows, one of them with older versions
                        d.engine.aboutCh = -1;
                        d.engine.displays.openCia();
                        if (c[0].equals("file-browser")) {
                            d.saveShow("Romeo and Juliet");
                            d.saveShow("Romeo and Juliet");
                            d.saveShow("Spring Concert");
                            d.saveShow("Romeo and Juliet");
                            d.fileExpand = "Romeo and Juliet";
                            d.fileSel = 4;
                            d.engine.editCount++;
                        } else if (c[0].equals("file-unsaved")) {
                            d.fileTap(d.fileRows().size() - 1, 5);
                        } else {
                            d.fileDialog = "";
                            d.fileTap(4, 20);
                            d.fileDialog = "parts";
                            d.dialogFor = "open";
                            d.dialogShow = "Romeo and Juliet";
                            java.util.Arrays.fill(d.parts, true);
                            d.parts[9] = false;
                        }
                        faceMonitor2(server);
                    }
                    if (c[0].startsWith("blind") || c[0].equals("about-ch")) {
                        d.engine.useList(7);
                        d.engine.tableView = false;
                        if (c[0].equals("about-ch")) {
                            faceMonitor2(server);
                        } else {
                            faceMonitor(server);
                        }
                    }
                    if (c[0].startsWith("psd-eos")) {
                        // cue list 7 from the self-test, with Eos attributes, the current cue fading, another selected
                        var en = d.engine;
                        en.menuMon = -1;
                        en.useList(7);
                        if (c[0].equals("psd-eos")) {
                            keys(d, "CUE 2 LABEL ENTER");
                            for (String k : "Warm wash".split("")) {
                                en.labelKey(k.equals(" ") ? " " : k);
                            }
                            en.labelKey("ENTER");
                            keys(d, "CUE 1 FOLLOW 2 ENTER");
                            keys(d, "CUE 4 ALLFADE MARK ENTER");
                            keys(d, "CUE 3 BLOCK ENTER");
                            // as the Eos photo: discrete focus / color / beam times, a channel block ("b"), a label at the end
                            var ks = new java.util.ArrayList<>(en.cues.keySet());
                            for (int q = 0; q < ks.size(); q++) {
                                var cq = en.cues.get(ks.get(q));
                                if (q == 1 || q == 3) {
                                    cq.ftime = cq.ctime = cq.btime = 50;
                                    cq.execMacro = q == 3 ? 5 : cq.execMacro;
                                }
                                if (q == 1) {
                                    cq.blockedCh[0] = true;
                                    cq.hang = -1; // the self test gave cue 2 a negative hang (-1 s); the shot shows none
                                    cq.scene = "Act 1";
                                }
                                if (q == ks.size() - 1 && ks.size() > 4) {
                                    cq.label = "House Up";
                                    cq.up = cq.down = 60;
                                }
                            }
                            keys(d, "GOTOCUE 2 TIME 8 ENTER");
                            en.tick();
                            keys(d, "CUE 4 ENTER");
                        }
                        faceMonitor(server);
                    }
                    if (c[0].equals("magic-sheet")) {
                        // a user-built Magic Sheet: group, palette, macro, cue, sub and effect buttons and text by the last channels
                        var en = d.engine;
                        en.aboutCh = -1;
                        int base = dev.tonyd365.stagedesk.desk.DeskLayout.LAYOUT_CELLS + 15 * 1;
                        en.msObj.put(base - 15 + 3, "TEXT Front of house");
                        en.msObj.put(base + 2, "TEXT Washes");
                        en.msObj.put(base + 15, "GROUP 1");
                        en.msObj.put(base + 16, "GROUP 2");
                        en.msObj.put(base + 17, "CP 1");
                        en.msObj.put(base + 18, "CP 2");
                        en.msObj.put(base + 19, "FP 1");
                        en.msObj.put(base + 20, "MACRO 1");
                        en.msObj.put(base + 21, "CUE 1");
                        en.msObj.put(base + 22, "SUB 1");
                        en.msObj.put(base + 23, "EFFECT 1");
                        en.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.SHEET);
                        en.displays.scroll[0] = 31;
                        keys(d, "GROUP 1 ENTER");
                        faceMonitor(server);
                    }
                    if (c[0].equals("magic-sheet-bg")) {
                        // a floor plan picture (full colour, fine lines) as the sheet's background
                        var en = d.engine;
                        en.aboutCh = -1;
                        try {
                            java.nio.file.Path dir = dev.tonyd365.stagedesk.desk.SheetFree.picDir();
                            java.nio.file.Files.createDirectories(dir);
                            int w = 1200, h = 700;
                            try (var img = new com.mojang.blaze3d.platform.NativeImage(w, h, false)) {
                                for (int y = 0; y < h; y++) {
                                    for (int x = 0; x < w; x++) {
                                        int r = 40 + x * 180 / w, g = 70 + y * 120 / h, b = 200 - x * 120 / w;
                                        boolean line = x % 100 < 3 || y % 100 < 3 || Math.abs(x - y * 1200 / 700) < 3;
                                        boolean stage = x > 350 && x < 850 && y > 60 && y < 220;
                                        if (stage) {
                                            r = 220;
                                            g = 160;
                                            b = 40;
                                        }
                                        if (line) {
                                            r = g = b = 250;
                                        }
                                        img.setPixelRGBA(x, y, 0xFF000000 | b << 16 | g << 8 | r);
                                    }
                                }
                                img.writeToFile(dir.resolve("plan.png"));
                            }
                        } catch (java.io.IOException x) {
                            log("docshot plan picture: {}", x.toString());
                        }
                        int base = dev.tonyd365.stagedesk.desk.DeskLayout.LAYOUT_CELLS + 15;
                        en.msObj.put(base + 16, "GROUP 1");
                        en.msObj.put(base + 18, "CP 1");
                        en.msObj.put(base + 22, "TEXT Front of house");
                        en.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.SHEET);
                        en.displays.scroll[0] = 0;
                        keys(d, "MSBG 1 ENTER");
                        faceMonitor(server);
                    }
                    if (c[0].equals("frames-split")) {
                        var en = d.engine;
                        en.aboutCh = -1;
                        var ds = en.displays;
                        ds.setLayout(0, 3);
                        ds.focusFrame(0, 1);
                        ds.open(0, dev.tonyd365.stagedesk.desk.Displays.SHEET);
                        ds.focusFrame(0, 2);
                        ds.open(0, dev.tonyd365.stagedesk.desk.Displays.GROUPS);
                        ds.focusFrame(0, 3);
                        ds.open(0, dev.tonyd365.stagedesk.desk.Displays.PATCH);
                        ds.focusFrame(0, 0);
                        faceMonitor(server);
                    }
                    if (c[0].startsWith("patch-")) {
                        var en = d.engine;
                        en.chParts.computeIfAbsent(0, x -> new java.util.TreeMap<>()).put(2, new int[] {0, 5});
                        d.fileDialog = "";
                        en.labels.put("CHAN 1", "FOH L");
                        en.labels.put("CHAN 2", "FOH R");
                        en.labels.put("CHAN 3", "Spot");
                        en.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.PATCH);
                        en.syncMode();
                        en.patchByAddress = c[0].equals("patch-addr");
                        faceMonitor(server);
                    }
                    if (c[0].equals("output-eos")) {
                        var en = d.engine;
                        en.patchByAddress = false;
                        en.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.OUTPUT);
                        en.syncMode();
                        keys(d, "CHAN 1 THRU 6 AT FULL ENTER");
                        keys(d, "CHAN 7 THRU 1 2 AT 4 0 ENTER");
                        keys(d, "CHAN 5 THRU 6 ENTER");
                        faceMonitor(server);
                    }
                    if (c[0].equals("park-eos")) {
                        keys(d, "CHAN 3 AT 7 0 PARK ENTER");
                        keys(d, "CHAN 9 AT SLASH 5 0 PARK ENTER");
                        keys(d, "ADDRESS 4 0 0 AT FULL PARK ENTER");
                        keys(d, "ADDRESS 4 0 1 AT 2 5 PARK ENTER");
                        d.engine.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.PARK);
                        faceMonitor(server);
                    }
                    if (c[0].equals("file-clear") || c[0].equals("clear-confirm")) {
                        d.engine.displays.openCia();
                        d.fileOpen = false;
                        d.fileClear = true;
                        d.fileDialog = c[0].equals("clear-confirm") ? "confirm" : "";
                        d.dialogFor = "clrpatch";
                        faceMonitor2(server);
                    }
                    if (c[0].equals("setup")) {
                        d.engine.displays.openCia();
                        d.fileClear = false;
                        d.fileSetup = true;
                        d.fileSel = -1;
                        faceMonitor2(server);
                    }
                    if (c[0].equals("tab-inst")) {
                        d.fileSetup = false;
                        d.engine.tokens.clear();
                        d.engine.displays.focus = 0;
                        keys(d, "TAB 1 . 2 ENTER");
                        faceMonitor(server);
                    }
                    if (c[0].startsWith("m2-")) {
                        d.engine.displays.open(1, switch (c[0]) {
                            case "m2-psd" -> dev.tonyd365.stagedesk.desk.Displays.PSD;
                            case "m2-browser" -> dev.tonyd365.stagedesk.desk.Displays.BROWSER;
                            case "m2-color" -> dev.tonyd365.stagedesk.desk.Displays.COLOR;
                            case "m2-ml" -> 5;
                            case "m2-sheet" -> dev.tonyd365.stagedesk.desk.Displays.SHEET;
                            case "m2-output" -> dev.tonyd365.stagedesk.desk.Displays.OUTPUT;
                            case "m2-custom" -> dev.tonyd365.stagedesk.desk.Displays.CUSTOMDS;
                            case "m2-about" -> dev.tonyd365.stagedesk.desk.Displays.ABOUT;
                            case "m2-channels" -> dev.tonyd365.stagedesk.desk.Displays.CHANNELS;
                            default -> dev.tonyd365.stagedesk.desk.Displays.FADERS;
                        });
                        if (c[0].equals("m2-browser")) {
                            d.engine.displays.scroll[1] = 6;
                        }
                        keys(d, "CHAN 1 THRU 4 ENTER");
                        faceMonitor2(server);
                    }
                    if (c[0].equals("typing") || c[0].equals("type-error")) {
                        var en = d.engine;
                        en.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.PSD);
                        en.tokens.clear();
                        en.typeWord("chan");
                        en.typeWord("12");
                        if (c[0].equals("type-error")) {
                            en.typeWord("thruu");
                        }
                        var pos = d.getBlockPos();
                        net.minecraft.client.Minecraft.getInstance().execute(() -> {
                            var mcc = net.minecraft.client.Minecraft.getInstance();
                            if (mcc.level != null && mcc.level.getBlockEntity(pos) instanceof DeskBlockEntity cb) {
                                CommandTyping.start(cb);
                                if (c[0].equals("typing")) {
                                    for (char ch : "Thru".toCharArray()) {
                                        CommandTyping.charTyped(ch);
                                    }
                                }
                            }
                        });
                        faceMonitor2(server);
                    }
                    if (c[0].equals("label-typing")) {
                        // Sub 1 Label Front Wash typed with the keyboard: the label text is on the command line
                        var en = d.engine;
                        en.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.SUBS);
                        en.tokens.clear();
                        en.message = "";
                        en.typeWord("sub");
                        en.typeWord("1");
                        var pos = d.getBlockPos();
                        net.minecraft.client.Minecraft.getInstance().execute(() -> {
                            var mcc = net.minecraft.client.Minecraft.getInstance();
                            if (mcc.level != null && mcc.level.getBlockEntity(pos) instanceof DeskBlockEntity cb) {
                                CommandTyping.start(cb);
                                for (char ch : "label Front Wsh".toCharArray()) {
                                    CommandTyping.charTyped(ch);
                                }
                                expect("Label typing: words and spaces go into the text " + CommandTyping.word(cb), CommandTyping.labelMode()
                                        && CommandTyping.word(cb).equals("Front Wsh"));
                                CommandTyping.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT);
                                CommandTyping.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT);
                                CommandTyping.charTyped('a');
                                expect("Label typing: Left and insert " + CommandTyping.word(cb), CommandTyping.word(cb).equals("Front Wa|sh"));
                                CommandTyping.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_HOME);
                                CommandTyping.charTyped('x');
                                CommandTyping.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE);
                                CommandTyping.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE);
                                CommandTyping.charTyped('F');
                                CommandTyping.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT);
                                CommandTyping.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_END);
                                expect("Label typing: Home, Backspace, Delete, Right, End " + CommandTyping.word(cb), CommandTyping.word(cb).equals("Front Wash"));
                            }
                        });
                        faceMonitor2(server);
                    }
                    if (c[0].equals("macro-edit")) {
                        net.minecraft.client.Minecraft.getInstance().execute(CommandTyping::stop);
                        d.engine.macros.put(5, new java.util.ArrayList<>(java.util.List.of("CHAN", "1", "THRU", "1", "0", "AT", "FULL", "ENTER", "GO")));
                        d.engine.macroEdit = 5;
                        d.engine.macroCursor = 6;
                        d.engine.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.MACROS);
                        faceMonitor2(server);
                    }
                    if (j >= 0 && c[0].matches("home-.*|psd-split|psd-faders|quick-access|about-sections|history-redo|color-spaces|ml-fold|output-side|gel-picker|cue-partition")) {
                        d.engine.tokens.clear();
                        d.engine.message = "";
                    }
                    if (c[0].startsWith("home-")) {
                        var ds = d.engine.displays;
                        ds.open(0, dev.tonyd365.stagedesk.desk.Displays.BROWSER);
                        ds.home = c[0].equals("home-layout") ? 1 : c[0].equals("home-snaps") ? 2 : 3;
                        if (c[0].equals("home-snaps")) {
                            ds.monSnaps.clear();
                            ds.recordMonSnap(0);
                            ds.recordMonSnap(1);
                        }
                        if (c[0].equals("home-workspaces")) {
                            ds.switchWorkspace(1);
                            ds.open(0, dev.tonyd365.stagedesk.desk.Displays.GROUPS);
                            ds.switchWorkspace(0);
                            ds.open(0, dev.tonyd365.stagedesk.desk.Displays.BROWSER);
                        }
                        ds.home = c[0].equals("home-layout") ? 1 : c[0].equals("home-snaps") ? 2 : 3;
                        faceMonitor(server);
                    }
                    if (c[0].startsWith("psd-split") || c[0].equals("psd-faders")) {
                        var en = d.engine;
                        en.menuMon = -1;
                        en.useList(7);
                        en.psdFormat = c[0].equals("psd-split") ? 1 : 2;
                        en.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.PSD);
                        en.subLevel[0] = 75;
                        en.subLevel[1] = 40;
                        faceMonitor2(server);
                    }
                    if (c[0].equals("quick-access")) {
                        var en = d.engine;
                        en.psdFormat = 0;
                        en.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.CHANNELS);
                        en.displays.togglePop(0, 0);
                        faceMonitor(server);
                    }
                    if (c[0].equals("about-sections")) {
                        var en = d.engine;
                        en.displays.pop[0] = 0;
                        en.type[100] = dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY.stream().map(dev.tonyd365.stagedesk.desk.DeskEngine.FixtureType::name).toList().indexOf("Spot 14ch");
                        en.selection = new int[] {100};
                        en.aboutCh = 100;
                        en.aboutSection = 3;
                        en.aboutLink = true;
                        en.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.ABOUT);
                        faceMonitor2(server);
                    }
                    if (c[0].equals("history-redo")) {
                        var en = d.engine;
                        en.aboutCh = -1;
                        en.aboutSection = 0;
                        en.aboutLink = false;
                        keys(d, "CHAN 1 AT 5 0 ENTER CHAN 2 AT 6 0 ENTER CHAN 3 AT 7 0 ENTER");
                        keys(d, "UNDO UNDO ENTER ENTER");
                        en.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.HISTORY);
                        faceMonitor2(server);
                    }
                    if (c[0].equals("gel-picker")) {
                        var en = d.engine;
                        en.selection = new int[] {111};
                        en.gelWin = true;
                        en.gelLib = 0;
                        en.gelFind = "";
                        en.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.COLOR);
                        faceMonitor2(server);
                    }
                    if (c[0].equals("cue-partition")) {
                        var en = d.engine;
                        en.gelWin = false;
                        keys(d, "CHAN 1 THRU 3 AT 5 0 ENTER REC CUE 1 ENTER CHAN 4 AT 6 0 ENTER REC CUE 2 ENTER");
                        keys(d, "CHAN 1 THRU 3 REC PARTITION 1 ENTER CUE 1 SLASH PARTITION 1 ENTER CUE 1 SLASH LISTSOLO ENTER");
                        en.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.CUES);
                        faceMonitor2(server);
                    }
                    if (c[0].equals("color-spaces")) {
                        var en = d.engine;
                        en.selection = new int[] {111};
                        en.cpSpace = 2;
                        en.pickHS(200, 0.7);
                        en.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.COLOR);
                        faceMonitor2(server);
                    }
                    if (c[0].equals("ml-fold")) {
                        var en = d.engine;
                        en.cpSpace = 0;
                        en.selection = new int[] {100};
                        en.mlFold = 1 << 2;
                        en.mlStart = 0;
                        en.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.MLCTRL);
                        faceMonitor2(server);
                    }
                    if (c[0].equals("a3d")) {
                        // Augment3d: a front truss of spots and LEDs aimed at two places of the floor, one place staged
                        var en = d.engine;
                        var lib = dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY.stream().map(dev.tonyd365.stagedesk.desk.DeskEngine.FixtureType::name).toList();
                        en.selection = new int[0];
                        for (int k = 0; k < 8; k++) {
                            int ch = 100 + k;
                            en.type[ch] = lib.indexOf(k < 5 ? "Spot 14ch" : "LED Fresnel");
                            en.g5b.setWorld(ch, -7 + k * 2, 6, -6 + (k % 2) * 2, 0);
                        }
                        en.selection = new int[] {100, 101, 102, 103, 104, 105, 106, 107};
                        en.setParam(dev.tonyd365.stagedesk.desk.DeskEngine.INT, 80);
                        en.selection = new int[] {100, 101, 102};
                        en.g5b.aimFloor(-3, 4);
                        en.selection = new int[] {103, 104};
                        en.g5b.aimFloor(5, 6);
                        en.selection = new int[] {102, 103};
                        en.g5b.camera(1);
                        en.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.VIEW3D);
                        faceMonitor(server);
                    }
                    if (c[0].equals("ms-edit")) {
                        // the Magic Sheet in edit mode: a box with targets inside it, a line, text and channels, the line picked up
                        var en = d.engine;
                        en.aboutCh = -1;
                        en.msObj.clear();
                        en.msStyle.clear();
                        int base = dev.tonyd365.stagedesk.desk.DeskLayout.LAYOUT_CELLS + 15 * 1;
                        en.msObj.put(base - 15 + 3, "TEXT Front of house");
                        en.msObj.put(base + 15, "BOX 1");
                        en.msStyle.put(base + 15, new int[] {6, 3, 0, 2, 0});
                        en.msObj.put(base + 16, "GROUP 1");
                        en.msObj.put(base + 17, "GROUP 2");
                        en.msObj.put(base + 18, "CP 1");
                        en.msObj.put(base + 31, "MACRO 1");
                        en.msObj.put(base + 32, "CUE 1");
                        en.msObj.put(base + 60, "LINE 1");
                        en.msStyle.put(base + 60, new int[] {8, 1, 0, 2, 4});
                        en.msObj.put(base + 75, "TEXT Washes");
                        for (int k = 0; k < 6; k++) {
                            en.sheetCell[100 + k] = base + 77 + k;
                        }
                        en.layoutEdit = true;
                        try {
                            // a picture behind the sheet, and an object at a free place
                            java.nio.file.Path pics = java.nio.file.Files.createTempDirectory("sdpics");
                            java.awt.image.BufferedImage bi = new java.awt.image.BufferedImage(120, 330, java.awt.image.BufferedImage.TYPE_INT_RGB);
                            for (int py = 0; py < 330; py++) {
                                for (int px = 0; px < 120; px++) {
                                    bi.setRGB(px, py, ((px * 2) << 16) | (((py * 3 / 4) % 120 + 40) << 8) | (180 - px));
                                }
                            }
                            javax.imageio.ImageIO.write(bi, "png", pics.resolve("plan.png").toFile());
                            dev.tonyd365.stagedesk.desk.SheetFree.setPicDir(pics);
                            for (String k : new String[] {"MSBG", "1", "ENTER"}) {
                                en.key(k);
                            }
                            en.msPick = base + 18;
                            en.key("MSPOS");
                            for (char ch : "10.5".toCharArray()) {
                                en.key(String.valueOf(ch));
                            }
                            en.key("SLASH");
                            for (char ch : ((base / 15 + 2) + ".5").toCharArray()) {
                                en.key(String.valueOf(ch));
                            }
                            en.key("ENTER");
                        } catch (java.io.IOException | RuntimeException x) {
                            log("ms-edit picture: " + x);
                        }
                        en.msPick = base + 60;
                        en.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.SHEET);
                        en.displays.scroll[0] = 31;
                        faceMonitor(server);
                    }
                    if (c[0].equals("output-side")) {
                        var en = d.engine;
                        en.mlFold = 0;
                        en.selection = new int[] {4};
                        en.outputPick(5);
                        en.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.OUTPUT);
                        faceMonitor2(server);
                    }
                    if (c[0].equals("list-props")) {
                        d.engine.macroEdit = -1;
                        d.engine.listProps.put(7, dev.tonyd365.stagedesk.desk.DeskEngine.L_ASSERT | dev.tonyd365.stagedesk.desk.DeskEngine.L_WRAP);
                        d.engine.listProps.put(1, dev.tonyd365.stagedesk.desk.DeskEngine.L_HTP);
                        d.engine.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.CUES);
                        faceMonitor2(server);
                    }
                    if (c[0].equals("help-key")) {
                        d.fileDialog = "";
                        keys(d, "HELP PARK");
                        faceMonitor2(server);
                    }
                    if (c[0].equals("pal-opts")) {
                        // a colour palette list with the Absolute / Locked / By Type options set
                        var en = d.engine;
                        en.msObj.clear();
                        keys(d, "CHAN 1 THRU 4 ENTER");
                        keys(d, "REC CP 1 0 ENTER ENTER");
                        keys(d, "REC CP 1 1 ENTER ENTER");
                        keys(d, "REC CP 1 2 ENTER ENTER");
                        keys(d, "CP 1 0 ABSOLUTE ENTER");
                        keys(d, "CP 1 1 LOCKED ENTER");
                        keys(d, "CP 1 2 BYTYPE ENTER");
                        keys(d, "CP 1 2 ABSOLUTE ENTER");
                        en.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.CP);
                        faceMonitor(server);
                    }
                    if (c[0].startsWith("m2-cia")) {
                        // Eos lower band on monitor 2: the Browser, then the encoders after a category
                        d.engine.ciaEnc = c[0].equals("m2-cia-enc");
                        d.engine.ciaScroll = 0;
                        faceMonitor2(server);
                    } else {
                        d.engine.ciaEnc = false;
                    }
                    if (c[0].equals("fx-editor")) {
                        // Eos 052 (lower half): the editor of the first effect
                        var fxs = d.engine.fx.effects.keySet().stream().filter(fxn -> !dev.tonyd365.stagedesk.desk.Effects.isTrack(fxn)).findFirst();
                        d.engine.fxEdit = fxs.orElse(-1);
                        d.engine.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.EFFECTS);
                        faceMonitor(server);
                    }
                    if (!c[0].equals("fx-editor")) {
                        d.engine.fxEdit = -1;
                    }
                    if (c[0].equals("ds-chooser")) {
                        // Eos 073: the bank's category chooser
                        d.engine.dsChoose = 0;
                        d.engine.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.DIRECT);
                        faceMonitor(server);
                    }
                    if (c[0].equals("ds-gold")) {
                        d.engine.dsChoose = -1;
                        // Group 1 selected: its direct select is gold; palettes without data for it grey
                        keys(d, "GROUP 1 ENTER");
                        d.engine.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.DIRECT);
                        faceMonitor(server);
                    }
                    if (c[0].equals("about-target")) {
                        keys(d, "CP 1 0 ABOUT");
                        faceMonitor2(server);
                    }
                    if (c[0].startsWith("menu")) {
                        // the tab tools menu of the Live tab, with its Live configuration submenu
                        d.engine.menuMon = 0;
                        d.engine.menuTab = d.engine.displays.active[0];
                        d.engine.menuSub = c[0].equals("menu-live");
                        faceMonitor(server);
                    }
                    if (c[0].startsWith("fsb")) {
                        // the fader status bar along the bottom of monitor 2
                        var en = d.engine;
                        String[] names = {"Front", "Side L", "Side R", "Back", "Cyc", "Spec", "", "", "Movers", "House"};
                        for (int sb = 0; sb < names.length; sb++) {
                            if (!names[sb].isEmpty()) {
                                en.subContent[sb][sb * 4] = 100;
                                en.labels.put("SUB " + (sb + 1), names[sb]);
                            }
                        }
                        en.subLevel[0] = 75;
                        en.subLevel[1] = 40;
                        en.subLevel[4] = 100;
                        en.subInhibit[9] = true;
                        en.subLevel[9] = 60;
                        en.faderMode = c[0].equals("fsb-faders") ? 3 : 1;
                        if (en.faderMode == 1) {
                            en.chanFader[42] = 80;
                            en.chanFader[45] = 30;
                        }
                        if (c[0].equals("fsb-faders")) {
                            en.faderPhysFromLevels();
                        }
                        if (c[0].startsWith("fsb-match")) {
                            // SD-1 faders are not motorised: after a page change faders 2 and 10 are away from their levels
                            en.faderMode = 3;
                            en.faderPhysFromLevels();
                            en.faderPhys[1] = 10;
                            en.faderPhys[9] = 90;
                        }
                        faceMonitor2(server);
                        if (c[0].endsWith("-deck")) {
                            Object[] v = DECK_SHOTS[0];
                            server.getPlayerList().getPlayers().get(0).teleportTo(server.overworld(), (double) v[1], y + (double) v[2], (double) v[3], (float) v[4], (float) v[5]);
                        }
                    }
                    d.changed();
                });
            } else if (at == 12) {
                Screenshot.grab(mc.gameDirectory, "doc-" + c[0] + ".png", mc.getMainRenderTarget(), m -> { });
            }
            return;
        }
        if (i >= defs.size()) {
            log("docshots done");
            mc.stop();
            return;
        }
        int tab = defs.get(i).tab();
        if (at == 0) {
            server.execute(() -> {
                faceMonitor(server);
                var d = desk(server.overworld());
                d.engine.displays.open(0, tab);
                d.engine.syncMode();
                d.changed();
            });
        } else if (at == 12) {
            Screenshot.grab(mc.gameDirectory, "doc-tab" + tab + ".png", mc.getMainRenderTarget(), m -> { });
        }
    }

    /** Spectator camera square on monitor 1, close enough that the page fills the frame. */
    private static void faceMonitor(net.minecraft.server.MinecraftServer server) {
        ServerPlayer pl = server.getPlayerList().getPlayers().get(0);
        pl.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        double s = (DeskLayout.GLASS_S0 + DeskLayout.GLASS_S1) / 2, dist = 28.1; // the whole (taller) monitor in frame
        double u = (DeskLayout.S1_U0 + DeskLayout.S1_U1) / 2;
        double d = DeskLayout.SCR_D0 + DeskLayout.SCR_DD * s - DeskLayout.SCR_DH * dist;
        double h = DeskLayout.SCR_H0 + DeskLayout.SCR_DH * s + DeskLayout.SCR_DD * dist;
        pl.teleportTo(server.overworld(), 1 - u / 16, y + h / 16 - pl.getEyeHeight(), d / 16, 0F, (float) DeskLayout.TILT_DEG);
    }

    /** As {@link #faceMonitor}, on monitor 2. */
    private static void faceMonitor2(net.minecraft.server.MinecraftServer server) {
        ServerPlayer pl = server.getPlayerList().getPlayers().get(0);
        pl.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        double s = (DeskLayout.GLASS_S0 + DeskLayout.GLASS_S1) / 2, dist = 28.1; // the whole (taller) monitor in frame
        double u = (DeskLayout.S2_U0 + DeskLayout.S2_U1) / 2;
        double d = DeskLayout.SCR_D0 + DeskLayout.SCR_DD * s - DeskLayout.SCR_DH * dist;
        double h = DeskLayout.SCR_H0 + DeskLayout.SCR_DH * s + DeskLayout.SCR_DD * dist;
        pl.teleportTo(server.overworld(), 1 - u / 16, y + h / 16 - pl.getEyeHeight(), d / 16, 0F, (float) DeskLayout.TILT_DEG);
    }

    private static DeskBlockEntity desk(ServerLevel level) {
        return (DeskBlockEntity) level.getBlockEntity(DESK.atY(y));
    }

    private static BaseDMXConsumerLightBlockEntity fixture(ServerLevel level) {
        return (BaseDMXConsumerLightBlockEntity) level.getBlockEntity(new BlockPos(-1, y + 4, 6));
    }

    private static void keys(DeskBlockEntity d, String seq) {
        for (String k : seq.split(" ")) {
            d.engine.key(k);
        }
        d.changed();
        log("typed [{}] -> {}", seq, d.engine.message);
    }

    /** A real click of the first player (crosshair ray from in front of the desk) on point (x, s) of monitor {@code mm}. */
    private static void mlClick(ServerLevel level, DeskBlockEntity d, ServerPlayer pl, int mm, double x, double sv) {
        double u = DeskLayout.gx(mm, x);
        double dd = DeskLayout.SCR_D0 + DeskLayout.SCR_DD * sv, hh = DeskLayout.SCR_H0 + DeskLayout.SCR_DH * sv;
        var target = new net.minecraft.world.phys.Vec3(1 - u / 16, y + hh / 16, dd / 16);
        pl.teleportTo(level, target.x, y, -1.5, 0F, 0F);
        pl.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target);
        var h = DeskBlock.hitFor(d, pl);
        log("ML aim m{} ({}, {}): hit {} {} {}", mm, String.format("%.2f", x), String.format("%.2f", sv), h == null ? "null" : h.kind(), h == null ? 0 : h.index(), h == null ? "" : h.key());
        DeskBlock.click(d, pl);
    }

    /** Waits (up to 6 s) for a condition on state that arrives from the server. */
    private static boolean await(java.util.function.BooleanSupplier c) {
        try {
            for (int i = 0; i < 60 && !c.getAsBoolean(); i++) {
                Thread.sleep(100);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        return c.getAsBoolean();
    }

    private static int dmx(DeskBlockEntity d) {
        return d.lastDmx() == null ? -1 : Byte.toUnsignedInt(d.lastDmx()[0]);
    }

    /** The chart of the Color Picker on monitor {@code m} as {x0, x1, s0, s1}, from the box tree the renderer draws. */
    static double[] chartRect(dev.tonyd365.stagedesk.desk.DeskEngine en, int m) {
        var b = dev.tonyd365.stagedesk.ui.Tabs.find(dev.tonyd365.stagedesk.ui.Tabs.root(en, m, dev.tonyd365.stagedesk.desk.Displays.COLOR), "cpChart");
        return new double[] {b.x0, b.x1, b.s0, b.s1};
    }

    private static double[] chartAt0;
    private static int heldSent;
    private static final List<Integer> heldSeen = new ArrayList<>();

    static void expect(String what, boolean ok) {
        log("{}: {}", what, ok ? "ok" : "WRONG");
        if (!ok) {
            FAILS.add(what);
        }
    }

    private static boolean contains(int[] a, int v) {
        for (int x : a) {
            if (x == v) {
                return true;
            }
        }
        return false;
    }

    private static void check(String what, ServerLevel level, int want, int tolerance) {
        DeskBlockEntity d = desk(level);
        d.serverTick();
        int intensity = Math.round(fixture(level).getIntensity());
        log("{}: desk DMX addr 1 = {}, fixture intensity = {} (want {})", what, dmx(d), intensity, want);
        if (Math.abs(intensity - want) > tolerance) {
            FAILS.add(what);
        }
    }

    /** The SD-X: placed, its parts, the fader wing pages, target keys, keypad, and clicks on the deck and monitors. */
    private static void sdxTest(ServerLevel level) {
        BlockPos at = new BlockPos(30, y, 0);
        var state = StageDesk.SDX.defaultBlockState().setValue(DeskBlock.FACING, Direction.NORTH);
        level.setBlock(at, state, 3);
        DeskBlock.place(level, at, state);
        expect("SD-X places ten blocks across, four deep", level.getBlockState(at.west(9)).is(StageDesk.SDX) && level.getBlockState(at.west(9).south(3).above()).is(StageDesk.SDX));
        DeskBlockEntity x = level.getBlockEntity(at) instanceof DeskBlockEntity b ? b : null;
        expect("SD-X has the desk block entity and is an SD-X", x != null && x.sdx() && !desk(level).sdx());
        if (x == null) {
            return;
        }
        var e = x.engine;
        e.faderMode = 3;
        // clicks from an eye in the world, straight down onto a control or ahead onto the panel
        java.util.function.BiFunction<double[], double[], DeskLayout.Hit> ray = (eye, v) -> DeskBlock.hitFor(x,
                new net.minecraft.world.phys.Vec3(at.getX() + 1 - eye[0] / 16, at.getY() + eye[2] / 16, at.getZ() + eye[1] / 16),
                new net.minecraft.world.phys.Vec3(-v[0], v[2], v[1]));
        java.util.function.BiFunction<Double, Double, DeskLayout.Hit> down = (u, dd) -> ray.apply(new double[] {u * dev.tonyd365.stagedesk.desk.SdxLayout.DSCALE, dd * dev.tonyd365.stagedesk.desk.SdxLayout.DSCALE, 30}, new double[] {0, 0, -1});
        DeskLayout.Hit h = down.apply(dev.tonyd365.stagedesk.desk.SdxLayout.TK_U0[0] + 1, dev.tonyd365.stagedesk.desk.SdxLayout.TK_D1 - 1.9);
        expect("SD-X left target column, first key", h != null && h.kind().equals("target") && h.index() == 0 && h.value() == 0);
        h = down.apply(dev.tonyd365.stagedesk.desk.SdxLayout.MC_U0 + 1, dev.tonyd365.stagedesk.desk.SdxLayout.MK_D1 - 0.5);
        DeskBlock.apply(x, h);
        expect("SD-X Page Up key shows faders 11-20", h != null && h.kind().equals("xpage") && x.xPage == 1);
        h = down.apply(dev.tonyd365.stagedesk.desk.SdxLayout.faderU(0), dev.tonyd365.stagedesk.desk.SdxLayout.TRACK_D0 + dev.tonyd365.stagedesk.desk.SdxLayout.TRACK_LEN);
        expect("SD-X wing fader 1 on page 2 is fader 11", h != null && h.kind().equals("fader") && h.index() == 10);
        DeskBlock.apply(x, h);
        expect("SD-X fader drives submaster 11", e.subLevel[10] == 100);
        DeskBlock.scroll(x, down.apply(dev.tonyd365.stagedesk.desk.SdxLayout.faderU(0), dev.tonyd365.stagedesk.desk.SdxLayout.WHEEL_D0 + 0.4), -1);
        expect("SD-X lit scroll wheel lowers the fader", e.subLevel[10] == 95);
        h = down.apply(dev.tonyd365.stagedesk.desk.SdxLayout.B_U + 1, (dev.tonyd365.stagedesk.desk.SdxLayout.PB_D0 + dev.tonyd365.stagedesk.desk.SdxLayout.PB_D1) / 2);
        expect("SD-X GO key", h != null && "GO".equals(h.key()));
        var k = dev.tonyd365.stagedesk.desk.SdxLayout.KEYS.stream().filter(q -> q.key().equals("ENTER")).findFirst().orElseThrow();
        h = down.apply((k.u0() + k.u1()) / 2, (k.d0() + k.d1()) / 2);
        expect("SD-X keypad Enter", h != null && "ENTER".equals(h.key()));
        h = down.apply(dev.tonyd365.stagedesk.desk.SdxLayout.KT_U0 + 1, 29.0);
        expect("SD-X keypad touchscreen softkey", h != null && h.kind().equals("soft"));
        double[] en = dev.tonyd365.stagedesk.desk.SdxLayout.ENC_POS[0];
        h = down.apply(en[0], en[1] + 1);
        expect("SD-X large encoder 1", h != null && h.kind().equals("enc") && h.index() == 0);
        h = ray.apply(new double[] {30, 10, 24}, new double[] {0, 1, 0.1});
        expect("SD-X click ahead hits monitor 1", h != null && !h.kind().equals("fader") && !h.kind().equals("key") && !h.kind().equals("target"));
        h = ray.apply(new double[] {dev.tonyd365.stagedesk.desk.SdxLayout.SCR_DU + dev.tonyd365.stagedesk.desk.SdxLayout.SCR_K * (dev.tonyd365.stagedesk.desk.SdxLayout.STRIP_U0 + dev.tonyd365.stagedesk.desk.SdxLayout.STRIP_U1) / 2, 10, 22}, new double[] {0, 1, 0.1});
        expect("SD-X panel target column", h != null && (h.kind().equals("target") || h.kind().equals("tkpage")) && h.index() == 3);
        expect("SD-X top row of parts placed", level.getBlockState(at.west(9).south(3).above(2)).is(StageDesk.SDX));
        // look at it for the screenshot
        level.getServer().getPlayerList().getPlayers().get(0).teleportTo(level, at.getX() - 4.0, y + 4.4, at.getZ() - 6.6, 0F, 34F);
    }

    private static void build(ServerLevel level) {
        level.setDayTime(6000);
        y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
        // the desk faces north: the operator stands north of it (-z), the light hangs behind it
        var state = StageDesk.DESK.defaultBlockState().setValue(DeskBlock.FACING, Direction.NORTH);
        level.setBlock(DESK.atY(y), state, 3);
        DeskBlock.place(level, DESK.atY(y), state);
        // Theatrical for 1.19.2 has the moving light only (dimmer on its first channel, like the fresnel)
        //? if >=1.20 {
        Block fresnel = BuiltInRegistries.BLOCK.get(new ResourceLocation("theatrical", "led_fresnel"));
        //?} else
        /*Block fresnel = BuiltInRegistries.BLOCK.get(new ResourceLocation("theatrical", "moving_light"));*/
        BlockPos fx = new BlockPos(-1, y + 4, 6);
        level.setBlock(fx.above(), BuiltInRegistries.BLOCK.get(new ResourceLocation("theatrical", "pipe")).defaultBlockState(), 3);
        level.setBlock(fx, fresnel.defaultBlockState(), 3);
        ServerPlayer sp = level.getServer().getPlayerList().getPlayers().get(0);
        java.util.UUID net = dev.tonyd365.stagedesk.compat.Dmx.defaultFor(level, sp);
        DeskBlockEntity d = desk(level);
        d.setNetworkId(net);
        BaseDMXConsumerLightBlockEntity f = fixture(level);
        //? if >=1.20 {
        f.setNetworkId(net);
        f.setUniverse(0);
        //?}
        f.setChannelStartPoint(dev.tonyd365.stagedesk.compat.Dmx.startFor(1));
        log("placed SD-1 at {} and {} at {} on one DMX network", DESK.atY(y), BuiltInRegistries.BLOCK.getKey(fresnel), fx);
        check("before", level, 0, 0);
        // a second desk on a universe with no fixtures must tick without trouble
        BlockPos lone = new BlockPos(20, y, 0);
        level.setBlock(lone, state, 3);
        DeskBlock.place(level, lone, state);
        DeskBlockEntity empty = (DeskBlockEntity) level.getBlockEntity(lone);
        empty.setNetworkId(net);
        empty.engine.universe = 7;
        for (int i = 0; i < dev.tonyd365.stagedesk.desk.DeskEngine.CHANNELS; i++) {
            empty.engine.patch[i] += 7 * 512; // what an older show on universe 8 becomes when it loads
        }
        empty.engine.key("CHAN");
        empty.engine.key("1");
        empty.engine.key("AT");
        empty.engine.key("FULL");
        empty.engine.key("ENTER");
        empty.serverTick();
        log("desk with no fixtures on its universe ticked: ok");
        keys(d, "CHAN 1 AT FULL ENTER");
    }

    /**
     * With Theatrical: Extra Lights loaded (-Pextralights=true): a real Iris 700 in its 29ch mode, fed the desk's DMX of the
     * pack's profile, must light. Skipped without the mod.
     */
    private static void extraLights(ServerLevel level) {
        var id = new ResourceLocation("theatricalextralights", "iris_700_gobo");
        java.nio.file.Path dir = java.nio.file.Path.of("../../fixture-packs/theatrical-extra-lights");
        if (!BuiltInRegistries.BLOCK.containsKey(id) || !java.nio.file.Files.isDirectory(dir)) {
            log("selftest: Extra Lights block test skipped (mod not loaded)");
            return;
        }
        var saved = dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY;
        BlockPos at = new BlockPos(-4, 80, 6);
        try {
            var found = new dev.tonyd365.stagedesk.desk.FixtureProfiles.Found();
            dev.tonyd365.stagedesk.desk.FixtureProfiles.addPack(dir, found);
            var ft = dev.tonyd365.stagedesk.desk.FixtureProfiles.build(found.sources).profiles().stream()
                    .filter(p -> p.model().equals("Iris 700 Spot (Gobos)") && p.mode().startsWith("29ch")).findFirst().orElseThrow();
            dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY = java.util.List.of(dev.tonyd365.stagedesk.desk.DeskEngine.BUILTIN.get(0), ft);
            level.setBlock(at, BuiltInRegistries.BLOCK.get(id).defaultBlockState(), 3);
            var be = (BaseDMXConsumerLightBlockEntity) level.getBlockEntity(at);
            be.getClass().getMethod("setActivePersonality", int.class).invoke(be, 2);
            be.setChannelStartPoint(dev.tonyd365.stagedesk.compat.Dmx.startFor(1));
            var e = new dev.tonyd365.stagedesk.desk.DeskEngine();
            e.type[0] = 1;
            e.patch[0] = 1;
            for (String k : new String[] {"1", "AT", "6", "4", "ENTER"}) {
                e.key(k);
            }
            e.selection = new int[] {0};
            e.setParam(dev.tonyd365.stagedesk.desk.DeskEngine.RED, 100);
            e.tick();
            byte[] d = e.dmxAll();
            var light = be.getClass().getMethod("getIntensity");
            be.consume(d);
            float open = ((Number) light.invoke(be)).floatValue();
            expect("XL1 Iris 700 29ch lights at Intens 64 % with Strobe home: " + open + " (shutter " + (d[0] & 255) + ")", open > 100);
            byte[] shut = d.clone();
            shut[0] = 0;
            be.consume(shut);
            expect("XL2 the same with shutter DMX 0 is dark (what was sent before)", ((Number) light.invoke(be)).floatValue() == 0);
            e.setParam(dev.tonyd365.stagedesk.desk.DeskEngine.STROBE, 50);
            e.tick();
            int v = e.dmxAll()[0] & 255;
            expect("XL3 Strobe 50 is a strobe value for the mod: " + v, v > 0 && v < 255);
        } catch (ReflectiveOperationException x) {
            expect("XL0 the Extra Lights block takes the test: " + x, false);
        } finally {
            dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY = saved;
            level.removeBlock(at, false);
        }
    }

    private static void step1(ServerLevel level) {
        check("Chan 1 @ Full Enter", level, 255, 0);
        DeskBlockEntity d = desk(level);
        keys(d, "CHAN 2 THRU 4 AT FULL ENTER");
        keys(d, "REC CUE 1 ENTER");
        keys(d, "CHAN 1 AT 5 0 ENTER");
        keys(d, "REC CUE 2 TIME 1 ENTER");
    }

    private static void step2(ServerLevel level) {
        check("Cue 2 recorded (Chan 1 @ 50)", level, 128, 1);
        keys(desk(level), "BACK");
    }

    private static void step3(ServerLevel level) {
        for (int k = 0; k < 200 && desk(level).engine.fading(); k++) {
            desk(level).engine.tick();
        }
        check("Back to Cue 1", level, 255, 0);
        keys(desk(level), "GO");
    }

    private static void step4(ServerLevel level) {
        for (int k = 0; k < 200 && desk(level).engine.fading(); k++) {
            desk(level).engine.tick();
        }
        check("Go Cue 2 (1s fade)", level, 128, 1);
        DeskBlockEntity d = desk(level);
        var e = d.engine;
        keys(d, "CHAN 1 THRU 4 REC GROUP 1 ENTER");
        keys(d, "GROUP 1 AT 2 0 ENTER");
        expect("Group 1 @ 20", e.prog[3] == 20);
        keys(d, "CHAN 1 COPY 6 ENTER");
        expect("Chan 1 Copy To 6", e.prog[5] == 20);
        keys(d, "UNDO");
        expect("Undo asks first", e.undoPending && e.prog[5] == 20);
        keys(d, "ENTER");
        expect("Undo", e.prog[5] == -1 && e.prog[0] == 20);
        keys(d, "CUE 2 MOVE 5 ENTER");
        expect("Cue 2 Move To 5", e.cues.containsKey(5000) && !e.cues.containsKey(2000));
        keys(d, "SNEAK 0 ENTER");
        expect("Sneak", e.prog[0] == -1);
        keys(d, "CHAN 9 ENTER");
        keys(d, "HILITE ENTER");
        expect("Highlight", e.output(8) == 100 && e.highlight);
        keys(d, "HILITE ENTER");
        expect("Highlight Enter again leaves Highlight", !e.highlight);
        keys(d, "CHAN 2 AT 2 0 ENTER");
        DeskBlock.apply(d, new DeskLayout.Hit("wheel", 0, null, 5));
        expect("Level wheel +5", e.prog[1] == 25);
        DeskBlock.apply(d, new DeskLayout.Hit("gm", 0, null, 50));
        expect("Grand Master 50%", Byte.toUnsignedInt(e.dmx()[1]) == Math.round(25 * 0.5F * 255 / 100F));
        DeskBlock.apply(d, new DeskLayout.Hit("key", 0, "BO", 0));
        expect("Blackout", e.dmx()[1] == 0);
        DeskBlock.apply(d, new DeskLayout.Hit("key", 0, "BO", 0));
        DeskBlock.apply(d, new DeskLayout.Hit("gm", 0, null, 100));
        // a click on the tilted display: eye in front of the desk, aimed at the middle of the third tile
        double tu = DeskLayout.gx(0, DeskLayout.colX(e, 0, 2) + DeskLayout.tileW(e, 0) / 2), ts = DeskLayout.GRID_TOP - 0.5;
        double td = DeskLayout.SCR_D0 + DeskLayout.SCR_DD * ts, th = DeskLayout.SCR_H0 + DeskLayout.SCR_DH * ts;
        DeskLayout.Hit hit = DeskLayout.ray(20, -12, 26, tu - 20, td + 12, th - 26, e, 0);
        expect("Monitor hit -> channel 3", hit != null && hit.kind().equals("grid") && hit.index() == 2);
        // and a look at the Go button on the deck
        DeskLayout.Hit go = DeskLayout.ray(55 * DeskLayout.DSCALE, -12, 26, 55.25 * DeskLayout.DSCALE - 55 * DeskLayout.DSCALE, 10.35 * DeskLayout.DSCALE + 12, DeskLayout.DECK - 26, e, 0);
        expect("Deck hit -> Go", go != null && "GO".equals(go.key()));
        DeskBlock.apply(d, new DeskLayout.Hit("select", 0, null, 0));
        expect("Fader 1 select", e.tokens.equals(List.of("SUB", "1")));
        keys(d, "CLR CLR");
        // displays: browser, opening Patch (patch mode), patching, the Faders display, closing
        DeskBlock.apply(d, new DeskLayout.Hit("dplus", 1, null, 0));
        expect("Displays browser open", e.displays.current(1) == dev.tonyd365.stagedesk.desk.Displays.BROWSER);
        DeskBlock.apply(d, new DeskLayout.Hit("dopen", 1000 + dev.tonyd365.stagedesk.desk.Displays.PATCH, null, 0));
        expect("Patch tab -> patch mode", e.patchMode && e.displays.current(1) == dev.tonyd365.stagedesk.desk.Displays.PATCH);
        e.patch[46] = 0;
        keys(d, "CHAN 4 7 AT 1 0 1 ENTER");
        expect("Patch Chan 47 @ 101", e.patch[46] == 101);
        e.patch[46] = 47;
        DeskBlock.apply(d, new DeskLayout.Hit("dclose", 32 + e.displays.active[1], null, 0));
        expect("Close Patch tab -> live", !e.patchMode && e.displays.current(1) == dev.tonyd365.stagedesk.desk.Displays.PSD);
        // Eos fader cards: ten a bank (the third bank holds faders 21-30), the track's middle is 50 %
        double fb = dev.tonyd365.stagedesk.ui.Tabs.area(1)[2] + 0.2, ft = DeskLayout.CONTENT_S1 - 0.2;
        double fs = fb + 1.2 + (ft - fb - 1.2 - dev.tonyd365.stagedesk.ui.Tabs.FD_HEAD) / 2, fx = DeskLayout.gx(1, 7.2 + 4.5 * 2.72);
        DeskLayout.Hit fh = DeskLayout.screen(fx, fs, e);
        expect("Faders display hidden until opened", fh != null && !fh.kind().equals("fader"));
        e.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.FADERS);
        DeskBlock.apply(d, new DeskLayout.Hit("vfbank", 2, null, 0));
        fh = DeskLayout.screen(fx, fs, e);
        expect("Faders display: fader 25 at 50%", fh != null && fh.kind().equals("fader") && fh.index() == 24 && Math.round(fh.value()) == 50);
        e.displays.close(1, e.displays.active[1]);
        expect("History recorded", e.history.stream().anyMatch(l -> l.contains("Chan 47 @ 101")));
        // milestone 3: fixture types, encoders, Home
        d.engine.patch[0] = 1;
        d.engine.patch[1] = 0;
        d.engine.patch[2] = 0;
        d.engine.patch[3] = 0;
        d.engine.type[0] = dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY.stream().map(dev.tonyd365.stagedesk.desk.DeskEngine.FixtureType::name).toList().indexOf("LED Fresnel");
        expect("Chan 1 is an LED Fresnel at 1", "LED Fresnel".equals(e.fixture(0).name()) && e.patch[0] == 1 && e.patch[1] == 0);
        keys(d, "CHAN 1 AT FULL ENTER");
        e.encPage = 2;
        e.encoder(1, -100);
        d.serverTick();
        expect("Color encoder: green 0 -> fixture green 0, red 255", fixture(level).getGreen() == 0 && fixture(level).getRed() == 255);
        keys(d, "REC CUE 9 ENTER");
        expect("Cue 9 keeps the colour", e.cues.get(9000).params[dev.tonyd365.stagedesk.desk.DeskEngine.GREEN] == 0);
        keys(d, "CHAN 1 ENTER");
        keys(d, "HOME ENTER");
        d.serverTick();
        expect("Home: green back to full", fixture(level).getGreen() == 255);
        keys(d, "DEL CUE 9 ENTER ENTER");
        // the keypad follows the reference facepanel
        expect("Keypad: Enter is double width", DeskLayout.KEYS.stream().anyMatch(k -> k.key().equals("ENTER") && k.u1() - k.u0() > 3.5));
        DeskLayout.Hit kh = DeskLayout.deck(DeskLayout.KEYS.stream().filter(k -> k.key().equals("THRU")).findFirst().get().u0() + 0.5,
                DeskLayout.KEYS.stream().filter(k -> k.key().equals("THRU")).findFirst().get().d0() + 0.5, 0);
        expect("Deck hit -> Thru key", kh != null && "THRU".equals(kh.key()));
        keys(d, "1 THRU 3 AT 2 0 CLR 5 ENTER");
        expect("Clear backspaces: 1 Thru 3 @ 25", e.prog[2] == 25);
        keys(d, "SELMAN");
        expect("Select Manual", e.selection.length >= 3);
        keys(d, "TAB 1 2 ENTER");
        expect("Tab 12 opens Patch", e.patchMode);
        keys(d, "LIVE");
        expect("Live leaves Patch", !e.patchMode);
        keys(d, "SNEAK 0 ENTER");
        // channel tiles select at once; the fader position switch
        e.tokens.clear();
        e.tapChannel(9);
        expect("Tapping a channel selects it", e.selection.length == 1 && e.selection[0] == 9);
        e.tokens.clear();
        e.faderMode = 4;
        DeskBlock.apply(d, new DeskLayout.Hit("fswitch", 0, null, 0));
        expect("Fader wheel wraps to channels 1-40", e.faderMode == 0);
        DeskBlock.apply(d, new DeskLayout.Hit("fswitch", 0, null, 0));
        DeskBlock.apply(d, new DeskLayout.Hit("fader", 4, null, 60));
        expect("Channels 41-80: fader 5 -> chan 45 at 60", e.chanFader[44] == 60 && Math.round(e.output(44)) == 60);
        DeskBlock.apply(d, new DeskLayout.Hit("fader", 4, null, 0));
        DeskBlock.apply(d, new DeskLayout.Hit("fswitch", 0, null, 0));
        DeskBlock.apply(d, new DeskLayout.Hit("fswitch", 0, null, 0));
        expect("Fader wheel -> faders 1-40", e.faderMode == 3);
        DeskBlock.apply(d, new DeskLayout.Hit("fswitch", 0, null, 0));
        DeskBlock.apply(d, new DeskLayout.Hit("fader", 1, null, 30));
        expect("Faders 41-80: fader 42 at 30", e.faderMode == 4 && e.subLevel[41] == 30);
        DeskBlock.apply(d, new DeskLayout.Hit("fader", 1, null, 0));
        e.faderMode = 3;
        // milestone 4: palettes and presets
        keys(d, "CHAN 1 ENTER");
        keys(d, "HOME ENTER");
        e.encPage = 2;
        e.encoder(0, -100);
        keys(d, "CHAN 1 REC CP 1 ENTER");
        keys(d, "CHAN 1 ENTER");
        keys(d, "HOME ENTER");
        keys(d, "CHAN 1 AT CP 1 ENTER");
        d.serverTick();
        expect("Color Palette 1 recalled: red 0", fixture(level).getRed() == 0 && fixture(level).getGreen() == 255);
        keys(d, "CHAN 1 AT 4 0 ENTER");
        keys(d, "CHAN 1 REC PRESET 2 ENTER");
        keys(d, "SNEAK 0 ENTER");
        keys(d, "CHAN 1 ENTER PRESET 2 ENTER");
        expect("Preset 2 recalled on its channels", e.prog[0] == 40 && e.progP[0][dev.tonyd365.stagedesk.desk.DeskEngine.RED] == 0);
        keys(d, "CP 1 COPY 3 ENTER");
        keys(d, "DEL CP 1 ENTER ENTER");
        expect("Copy/Delete palette", e.palettes.get("CP").containsKey(3) && !e.palettes.get("CP").containsKey(1));
        keys(d, "SNEAK 0 ENTER");
        keys(d, "SNEAK 0 ENTER");
        expect("Looking at the monitor glass", DeskLayout.onGlass(20, -12, 26, tu - 20, td + 12, th - 26) && !DeskLayout.onGlass(55 * DeskLayout.DSCALE, -12, 26, 0.25 * DeskLayout.DSCALE, 22.35 * DeskLayout.DSCALE, DeskLayout.DECK - 26));
        // milestone 5: tracking, update, cue only, times, follow, mark, lists, cue out (in list 3)
        keys(d, "SNEAK 0 ENTER");
        keys(d, "CHAN 5 AT 5 0 ENTER");
        keys(d, "REC CUE 3 SLASH 1 ENTER");
        keys(d, "CHAN 6 AT 8 0 ENTER");
        keys(d, "REC CUE 3 SLASH 2 ENTER");
        expect("Record Cue 3/n leaves the master on its list", e.list != 3 && e.lists.get(3).size() == 2);
        e.useList(3);
        expect("Tracking: cue 3/2 does not move chan 5 but it tracks at 50", e.list == 3 && !e.cues.get(2000).expl[4] && e.trackedLevel(e.cues, 2000, 4) == 50 && e.cues.get(2000).expl[5]);
        keys(d, "GOTOCUE 3 SLASH 1 TIME ENTER");
        keys(d, "CHAN 5 AT 3 0 ENTER");
        keys(d, "UPDATE ENTER");
        expect("Update tracks forward: 3/2 chan 5 at 30", e.trackedLevel(e.cues, 1000, 4) == 30 && e.trackedLevel(e.cues, 2000, 4) == 30);
        keys(d, "CHAN 5 AT 9 0 ENTER");
        keys(d, "UPDATE QONLY ENTER");
        expect("Cue only: 3/1 at 90, 3/2 stays 30", e.trackedLevel(e.cues, 1000, 4) == 90 && e.trackedLevel(e.cues, 2000, 4) == 30);
        keys(d, "CUE 3 SLASH 2 TIME 4 SLASH 2 DELAY 1 ENTER");
        var c2 = e.cues.get(2000);
        expect("Split times: up 4 down 2 delay 1", c2.up == 40 && c2.down == 20 && c2.delay == 10);
        keys(d, "CUE 3 SLASH 2 MARK ENTER");
        expect("Mark on cue 3/2", e.cues.get(2000).mark);
        keys(d, "CUE 3 SLASH 1 FOLLOW 0 ENTER");
        keys(d, "GOTOCUE 3 SLASH 1 TIME ENTER");
        for (int k = 0; k < 3; k++) {
            e.tick();
        }
        expect("Follow 0: cue 3/1 goes on to 3/2", e.current == 2000);
        keys(d, "GOTOCUE OUT ENTER");
        for (int k = 0; k < 110; k++) {
            e.tick();
        }
        expect("Go To Cue Out", e.current == -1 && Math.round(e.play[4]) == 0);
        // milestone 6: manual crossfade on the master pair (list 4), inhibitive submaster
        keys(d, "SNEAK 0 ENTER");
        keys(d, "CHAN 7 AT FULL ENTER");
        keys(d, "REC CUE 4 SLASH 1 TIME 0 ENTER");
        keys(d, "CHAN 7 AT OUT ENTER");
        keys(d, "CHAN 8 AT FULL ENTER");
        keys(d, "REC CUE 4 SLASH 2 ENTER");
        keys(d, "CUE 4 SLASH MASTERBTN");
        keys(d, "GOTOCUE 1 TIME ENTER");
        e.tick();
        // Eos: with the master pair at 0 before Go, Go holds the fade back and the sliders run it
        e.setMaster(0, 0);
        e.setMaster(1, 0);
        e.go();
        expect("Go with the sliders at 0 holds the fade (Man)", e.manual && e.message.contains("Man") && e.current == 1000);
        e.setMaster(0, 0);
        e.setMaster(0, 50);
        expect("Master A at 50: chan 8 halfway up, chan 7 still up", e.manual && Math.round(e.play[7]) == 50 && Math.round(e.play[6]) == 100);
        e.setMaster(1, 0);
        e.setMaster(1, 50);
        expect("Master B at 50: chan 7 halfway down", Math.round(e.play[6]) == 50);
        e.setMaster(0, 100);
        e.setMaster(1, 100);
        expect("Both handles up: cue 4/2 complete", !e.manual && e.current == 2000 && Math.round(e.play[6]) == 0 && Math.round(e.play[7]) == 100);
        keys(d, "CHAN 8 AT FULL ENTER");
        keys(d, "REC SUB 3 ENTER");
        e.subInhibit[2] = true;
        e.setSub(2, 40);
        expect("Inhibitive sub 3 at 40 limits chan 8", Math.round(e.output(7)) == 40);
        e.subInhibit[2] = false;
        e.setSub(2, 0);
        keys(d, "DEL SUB 3 ENTER ENTER");
        // milestone 7: effects
        keys(d, "SNEAK 0 ENTER");
        keys(d, "CHAN 2 1 THRU 2 4 EFFECT 3 ENTER");
        int lit = 0;
        for (int c = 20; c < 24; c++) {
            lit += Math.round(e.output(c)) == 100 ? 1 : 0;
        }
        expect("Step effect: one of four at full", lit == 1);
        for (int k = 0; k < 10; k++) {
            e.tick();
        }
        int litAfter = -1;
        for (int c = 20; c < 24; c++) {
            if (Math.round(e.output(c)) == 100) {
                litAfter = c;
            }
        }
        expect("Step effect moves on", litAfter > 20);
        keys(d, "CHAN 2 1 THRU 2 4 EFFECT 3 OUT ENTER");
        expect("Effect out", !e.fx.active() && Math.round(e.output(21)) == 0);
        keys(d, "CHAN 2 5 AT 5 0 ENTER");
        keys(d, "CHAN 2 5 EFFECT 1 ENTER");
        float lo = 100, hi = 0;
        for (int k = 0; k < 40; k++) {
            e.tick();
            lo = Math.min(lo, e.output(24));
            hi = Math.max(hi, e.output(24));
        }
        expect("Relative sine around 50", lo < 30 && hi > 70);
        keys(d, "STOPFX");
        keys(d, "SNEAK 0 ENTER");
        // milestone 8: blind, park, macros, snapshots, spreadsheet, show file
        keys(d, "SNEAK 0 ENTER");
        e.useList(4);
        keys(d, "GOTOCUE 4 SLASH 1 TIME ENTER");
        for (int k = 0; k < 5; k++) {
            e.tick();
        }
        keys(d, "BLIND");
        expect("Blind opens the selected (active) cue 4/1", e.blind && e.blindKind.equals("CUE") && e.blindKey == 1000);
        keys(d, "NEXT");
        expect("Next in Blind (empty line) steps to cue 4/2", e.blindKey == 2000);
        keys(d, "CHAN 9 AT 6 0 ENTER");
        expect("Blind edits cue 4/2, stage unchanged", e.blind && e.blindKey == 2000 && e.trackedLevel(e.cues, 2000, 8) == 60 && Math.round(e.output(8)) == 0);
        keys(d, "CHAN 9 AT ENTER");
        expect("At Enter in Blind removes the move", !e.cues.get(2000).expl[8]);
        e.palettes.get("CP").put(4, new int[dev.tonyd365.stagedesk.desk.DeskEngine.CHANNELS * (dev.tonyd365.stagedesk.desk.DeskEngine.NP + 1)]);
        java.util.Arrays.fill(e.palettes.get("CP").get(4), -1);
        keys(d, "CP 4 ENTER");
        expect("Color Palette 4 opens in Blind", e.blindKind.equals("CP") && e.blindKey == 4);
        keys(d, "CHAN 1 ENTER");
        int keepRed = Math.round(e.paramOut(0, dev.tonyd365.stagedesk.desk.DeskEngine.RED));
        e.setParam(dev.tonyd365.stagedesk.desk.DeskEngine.RED, 20);
        expect("Blind: the palette changes, the stage does not", e.blindValue(0, dev.tonyd365.stagedesk.desk.DeskEngine.RED) == 20
                && Math.round(e.paramOut(0, dev.tonyd365.stagedesk.desk.DeskEngine.RED)) == keepRed);
        e.palettes.get("CP").remove(4);
        keys(d, "LIVE");
        keys(d, "DATA");
        expect("Data once: shown until the next key", e.dataShown() && !e.dataLatched);
        keys(d, "DATA");
        expect("Data twice latches", e.dataLatched);
        keys(d, "DATA");
        keys(d, "CHAN 1 ENTER");
        keys(d, "ABOUT");
        expect("About with chan 1 selected: About Channel 1", e.aboutCh == 0 && e.displays.current(1) == dev.tonyd365.stagedesk.desk.Displays.ABOUT);
        e.displays.close(1, e.displays.active[1]);
        keys(d, "CHAN 1 1 AT 7 0 PARK ENTER");
        expect("Park chan 11 at 70", Math.round(e.output(10)) == 70);
        keys(d, "CHAN 1 1 PARK ENTER");
        expect("Unpark", e.parked[10] == -1);
        keys(d, "LEARN MACRO 5 ENTER");
        keys(d, "CHAN 1 2 AT 3 3 ENTER");
        keys(d, "LEARN");
        keys(d, "SNEAK 0 ENTER");
        keys(d, "MACRO 5 ENTER");
        expect("Macro 5 replays Chan 12 @ 33", e.prog[11] == 33);
        e.snapshots.clear();
        e.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.SNAPSHOTS);
        DeskBlock.apply(d, new DeskLayout.Hit("drow", 1000, null, 1));
        expect("Snapshot recorded", e.snapshots.size() == 1);
        e.displays.close(1, e.displays.active[1]);
        e.displays.focus = 0;
        keys(d, "FORMAT");
        expect("Format in Live: Table view", e.tableView && !e.format);
        {
            int ty = e.type[100];
            e.type[100] = dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY.stream().map(dev.tonyd365.stagedesk.desk.DeskEngine.FixtureType::name).toList().indexOf("Spot 14ch");
            var row = DeskLayout.tableAll(e).stream().filter(t -> t.kind().equals("row") && t.ch() == 100).findFirst();
            expect("Table view: the spot is a table row under its fixture-type title", row.isPresent()
                    && DeskLayout.tableAll(e).stream().anyMatch(t -> t.kind().equals("title") && t.type() == e.type[100]));
            expect("Table view: dimmers stay tiles", DeskLayout.tableAll(e).stream().anyMatch(t -> t.kind().equals("tile") && !DeskLayout.tall(e, t.ch())));
            e.type[100] = ty;
        }
        keys(d, "FORMAT");
        expect("Format again: Summary", !e.tableView && !e.format);
        keys(d, "BLIND");
        keys(d, "FORMAT FORMAT");
        expect("Blind: Format steps to Spreadsheet", e.format);
        keys(d, "FORMAT");
        keys(d, "LIVE");
        expect("Back to Live Summary", !e.format && !e.tableView && !e.blind);
        // show files (Eos Browser > File, the world's Show File Archive)
        int cuesBefore = e.lists.get(4).size();
        d.saveShow("Selftest Show");
        expect("Save: the show is in the archive, no unsaved changes", d.archive.containsKey("Selftest Show") && !d.dirty()
                && d.showName.equals("Selftest Show"));
        keys(d, "DEL CUE 4 SLASH 2 ENTER ENTER");
        expect("A change leaves unsaved changes (*)", d.dirty());
        int versBefore = d.archive.get("Selftest Show").size();
        d.saveShow("Selftest Show");
        expect("Every save adds a version", d.archive.get("Selftest Show").size() == versBefore + 1);
        java.util.Arrays.fill(d.parts, true);
        d.takeShow("Selftest Show", 1, false);
        expect("Open the older version: the deleted cue is back", e.lists.get(4).size() == cuesBefore && !d.dirty());
        java.util.Arrays.fill(d.parts, false);
        d.parts[1] = true;
        int groupsBefore = e.groups.size();
        e.groups.clear();
        d.takeShow("Selftest Show", 0, true);
        expect("Merge only Groups: groups back, cues kept", e.groups.size() == groupsBefore && e.lists.get(4).size() == cuesBefore);
        e.displays.openCia();
        int newRow = 0;
        while (!d.fileRows().get(newRow).kind().equals("new")) {
            newRow++;
        }
        d.fileTap(newRow, 5);
        expect("New with unsaved changes: the save warning first", d.fileDialog.equals("unsaved"));
        d.fileTap(6, 30);
        expect("Cancel closes it", d.fileDialog.isEmpty());
        e.displays.cia = false;
        keys(d, "SNEAK 0 ENTER");
        // milestone 9: Color Picker
        keys(d, "CHAN 1 ENTER");
        e.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.COLOR);
        {
            // a player standing at the desk aims at the middle of the chart: the crosshair must reach it
            ServerPlayer pl = level.getServer().getPlayerList().getPlayers().get(0);
            pl.teleportTo(level, -1.5, y, -1.0, 0F, 0F);
            var cp = dev.tonyd365.stagedesk.desk.ColorPicker.class;
            double[] chm = chartRect(e, 0);
            double gu = DeskLayout.gx(0, (chm[0] + chm[1]) / 2);
            double gsv = (chm[2] + chm[3]) / 2;
            double dd = DeskLayout.SCR_D0 + DeskLayout.SCR_DD * gsv, hh = DeskLayout.SCR_H0 + DeskLayout.SCR_DH * gsv;
            // desk faces north at x 0..-5: panel u -> world x = 1 - u/16, depth -> z = d/16
            var target = new net.minecraft.world.phys.Vec3(1 - gu / 16, y + hh / 16, dd / 16);
            pl.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target);
            var pick = pl.pick(pl.isCreative() ? 5 : 4.5, 1F, false);
            boolean onDesk = pick instanceof net.minecraft.world.phys.BlockHitResult bh && level.getBlockState(bh.getBlockPos()).getBlock() instanceof DeskBlock;
            DeskLayout.Hit ph = DeskBlock.hitFor(d, pl);
            log("player aim: eye {} target {} pick {} hit {}", pl.getEyePosition(), target, pick.getLocation(), ph == null ? "null" : ph.kind());
            expect("Crosshair reaches the Color Picker chart", onDesk && ph != null && ph.kind().equals("cpick"));
            // and from further back in adventure mode (beyond vanilla reach): the desk click still finds the chart
            pl.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
            pl.teleportTo(level, -1.5, y, -3.5, 0F, 0F);
            pl.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target);
            int before = e.progP[0][dev.tonyd365.stagedesk.desk.DeskEngine.RED];
            var farHit = DeskBlock.hitFor(d, pl);
            log("far aim: eye {} look {} hit {} {}", pl.getEyePosition(), pl.getViewVector(1F), farHit == null ? "null" : farHit.kind(), farHit == null ? 0 : farHit.index());
            DeskBlock.click(d, pl);
            expect("Far click in adventure mode reaches the chart", DeskBlock.hitFor(d, pl).kind().equals("cpick") && pl.getEyePosition().distanceTo(target) > 4.5);
            // a wall between the player and the monitor: the click must not reach the desk
            var wall = net.minecraft.core.BlockPos.containing(pl.getEyePosition().add(target.subtract(pl.getEyePosition()).scale(0.5)));
            level.setBlock(wall, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
            expect("No clicking through a wall", !DeskBlock.inSight(d, level, pl.getEyePosition(), pl.getViewVector(1F), pl));
            level.setBlock(wall, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            expect("In sight again without the wall", DeskBlock.inSight(d, level, pl.getEyePosition(), pl.getViewVector(1F), pl));
            pl.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        }
        double[] chr = chartRect(e, 0);
        double gx = chr[0] + 0.64 / dev.tonyd365.stagedesk.desk.ColorPicker.XMAX * (chr[1] - chr[0]);
        double gs = chr[2] + 0.33 / dev.tonyd365.stagedesk.desk.ColorPicker.YMAX * (chr[3] - chr[2]);
        DeskLayout.Hit ch = DeskLayout.screen(DeskLayout.gx(0, gx), gs, e);
        expect("Color Picker chart hit", ch != null && ch.kind().equals("cpick"));
        DeskBlock.apply(d, ch);
        expect("Picking red on the chart", e.progP[0][dev.tonyd365.stagedesk.desk.DeskEngine.RED] == 100 && e.progP[0][dev.tonyd365.stagedesk.desk.DeskEngine.GREEN] < 15);
        DeskBlock.apply(d, new DeskLayout.Hit("clib", 7, null, 0));
        DeskBlock.apply(d, new DeskLayout.Hit("cgel", 5, null, 0));
        expect("Standard gel Green", e.progP[0][dev.tonyd365.stagedesk.desk.DeskEngine.GREEN] == 100 && e.progP[0][dev.tonyd365.stagedesk.desk.DeskEngine.RED] < 20);
        e.displays.close(0, e.displays.active[0]);
        keys(d, "SNEAK 0 ENTER");
        keys(d, "CHAN 3 0 AT 5 0 ENTER");
        e.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.CURVES);
        DeskBlock.apply(d, new DeskLayout.Hit("drow", 1000 + 1, null, 2));
        expect("Square curve: 50% -> DMX 64", Byte.toUnsignedInt(e.dmx()[29]) == Math.round(25 * 255 / 100F));
        e.curve[29] = 0;
        e.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.SHEET);
        DeskLayout.Hit sh = DeskLayout.screen(DeskLayout.gx(1, 1 + 4.5 * DeskLayout.SHEET_W), DeskLayout.SHEET_TOP - 1, e);
        expect("Layout sheet hit -> chan 5", sh != null && sh.kind().equals("grid") && sh.index() == 4);
        e.displays.close(1, e.displays.active[1]);
        e.displays.close(1, e.displays.active[1]);
        keys(d, "SNEAK 0 ENTER");
        // milestone 10: parts, category times, query, recall from, block, assert, fan, path, label, rem dim, trace,
        // capture, shift / redo, softkey pages, palette references, fixture encoders, odd / even / reverse / offset
        e.useList(5);
        keys(d, "SNEAK 0 ENTER");
        keys(d, "CHAN 3 1 THRU 3 4 AT FULL ENTER");
        keys(d, "REC CUE 5 SLASH 1 TIME 2 ENTER");
        keys(d, "CHAN 3 1 THRU 3 2 AT OUT ENTER");
        keys(d, "CHAN 3 1 THRU 3 2 REC CUE 5 SLASH 2 PART 1 TIME 8 ENTER");
        var p52 = e.cues.get(2000);
        expect("Part 1 of cue 5/2: chans 31-32, time 8", p52.part[30] == 1 && p52.part[32] == 0 && p52.parts.get(1)[0] == 80);
        keys(d, "CUE 5 SLASH 2 CP TIME 6 ENTER");
        expect("Color time 6 on cue 5/2", e.cues.get(2000).ctime == 60);
        keys(d, "QUERY FULL ENTER");
        expect("Query Full finds chans 33-34", e.selection.length >= 2 && contains(e.selection, 32) && contains(e.selection, 33));
        keys(d, "CHAN 3 1 RECALL CUE 5 SLASH 1 ENTER");
        expect("Recall From cue 5/1: chan 31 at full", e.prog[30] == 100);
        keys(d, "SNEAK 0 ENTER");
        keys(d, "CHAN 4 1 THRU 4 5 AT 0 THRU 1 0 0 ENTER");
        expect("Fan 0 thru 100 over 41-45", e.prog[40] == 0 && e.prog[42] == 50 && e.prog[44] == 100);
        keys(d, "CHAN 4 1 THRU 4 8 ODD ENTER");
        expect("Odd: 41 43 45 47", e.selection.length == 4 && e.selection[1] == 42);
        keys(d, "CHAN 4 1 THRU 4 4 REVERSE ENTER");
        expect("Reverse order", e.selection[0] == 43);
        keys(d, "CHAN 4 2 ENTER");
        keys(d, "REMDIM ENTER");
        expect("Rem Dim: 43 goes to 0, 42 stays", e.prog[42] == 0 && e.prog[41] == 25);
        keys(d, "CHAN 4 1 ENTER");
        keys(d, "CAPTURE");
        keys(d, "CHAN 4 1 AT 6 6 ENTER");
        keys(d, "SNEAK 0 ENTER");
        expect("Captured chan 41 survives Sneak", e.prog[40] == 66);
        keys(d, "CHAN 4 1 ENTER");
        keys(d, "CAPTURE");
        keys(d, "SNEAK 0 ENTER");
        keys(d, "CHAN 5 0 AT 1 0 ENTER");
        keys(d, "UNDO ENTER");
        keys(d, "SHIFT");
        keys(d, "UNDO");
        expect("Shift + Undo redoes", e.prog[49] == 10);
        keys(d, "MORESK");
        expect("More SK: page 2 has Format", "FORMAT".equals(dev.tonyd365.stagedesk.desk.DeskLayout.softkeys(e)[0]));
        keys(d, "MORESK");
        keys(d, "MORESK");
        keys(d, "CUE 5 SLASH 1 LABEL ENTER");
        for (String k : new String[] {"O", "P", "E", "N", "ENTER"}) {
            e.key(k);
        }
        expect("Label typed on the keyboard", "OPEN".equals(e.cues.get(1000).label));
        // palette reference: record chan 1 into a cue from CP 3, change CP 3, the cue follows
        keys(d, "SNEAK 0 ENTER");
        keys(d, "CHAN 1 ENTER");
        keys(d, "HOME ENTER");
        keys(d, "CHAN 1 AT CP 3 ENTER");
        keys(d, "REC CUE 5 SLASH 3 ENTER");
        keys(d, "CHAN 1 ENTER");
        e.encPage = 2;
        e.encoder(1, -100);
        keys(d, "CHAN 1 REC CP 3 ENTER");
        e.useList(5);
        expect("Cue 5/3 follows the edited palette", e.trackedParam(e.cues, 3000, 0, dev.tonyd365.stagedesk.desk.DeskEngine.GREEN) == 0);
        keys(d, "CHAN 2 1 ENTER");
        e.encPage = 1;
        expect("Encoders follow the fixture: a dimmer has no pan", e.encParams().length == 0);
        e.encPage = 0;
        keys(d, "CUE 5 SLASH 2 BLOCK ENTER");
        expect("Block: cue 5/2 moves every channel", e.cues.get(2000).expl[33]);
        keys(d, "SNEAK 0 ENTER");
        // school workflow: a 3-channel RGB light on one channel, level and colour, Record + fader select stores it on the fader
        e.tokens.clear();
        keys(d, "SNEAK 0 ENTER");
        e.patch[89] = 300;
        e.type[89] = dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY.stream().map(dev.tonyd365.stagedesk.desk.DeskEngine.FixtureType::name).toList().indexOf("RGB 3ch");
        keys(d, "CHAN 9 0 AT 5 0 ENTER");
        e.encPage = 2;
        e.encoder(1, -100);
        e.encoder(2, -100);
        keys(d, "REC");
        e.faderMode = 3;
        DeskBlock.apply(d, new DeskLayout.Hit("select", 4, null, 0));
        expect("Record + fader 5 select stores sub 5 with the colour", e.subContent[4][89] == 50 && e.sp(4)[89 * dev.tonyd365.stagedesk.desk.DeskEngine.NP + dev.tonyd365.stagedesk.desk.DeskEngine.GREEN] == 0);
        e.setSub(4, 100);
        byte[] dm = e.dmx();
        expect("Fader 5 up: RGB light red at half (virtual intensity)", Byte.toUnsignedInt(dm[299]) == 128 && dm[300] == 0 && dm[301] == 0);
        e.setSub(4, 0);
        e.subBumpMode[4] = 1;
        e.subBump[4] = true;
        expect("Solo bump keeps only the sub's channels", Math.round(e.output(0)) == 0 || e.output(0) == 0);
        e.subBump[4] = false;
        e.subBumpMode[4] = 0;
        e.dsBanks[0] = 6;
        e.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.DIRECT);
        e.selection = new int[0];
        DeskBlock.apply(d, new DeskLayout.Hit("dsbtn", 2, null, 0));
        expect("Direct Selects bank of channels: tap adds chan 3", e.selection.length == 1 && e.selection[0] == 2);
        e.displays.close(1, e.displays.active[1]);
        e.patch[89] = 90;
        e.type[89] = 0;
        keys(d, "DEL SUB 5 ENTER ENTER");
        keys(d, "SNEAK 0 ENTER");
        // milestone 12: the look of the reference: softkeys under monitor 2's command line, encoders in ML Controls
        DeskLayout.Hit skh = DeskLayout.screen(DeskLayout.gx(1, 46.0 / 6 * 5.5), (DeskLayout.SOFT_S0 + DeskLayout.SOFT_S1) / 2 + DeskLayout.FB_H, e);
        expect("Monitor 2 bottom row: six softkeys across the full width, no More SK cell", skh != null && skh.kind().equals("soft") && skh.index() == 5);
        DeskLayout.Hit skh1 = DeskLayout.screen(DeskLayout.gx(1, 46.0 / 7 * 0.5), (DeskLayout.SOFT_S0 + DeskLayout.SOFT_S1) / 2 + DeskLayout.FB_H, e);
        expect("Monitor 2 bottom row: S1 softkey", skh1 != null && skh1.kind().equals("soft"));
        e.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.MLCTRL);
        var shutterKey = DeskLayout.mlCells(e, 1).stream().filter(c -> c.kind().equals("rail") && c.page() == 3).findFirst().orElseThrow();
        DeskLayout.Hit eh = DeskLayout.screen(DeskLayout.gx(1, (shutterKey.x0() + shutterKey.x1()) / 2), (shutterKey.s0() + shutterKey.s1()) / 2, e);
        expect("ML Controls has Eos's category keys down the left (Shutter last)", eh != null && eh.kind().equals("mlrail") && eh.index() == 3);
        {
            // ML Controls tools, virtual Strobe / Iris, Sub Label, Group view and old-show migration
            int spot = dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY.stream().map(dev.tonyd365.stagedesk.desk.DeskEngine.FixtureType::name).toList().indexOf("Spot 14ch");
            expect("Library has a Spot 14ch with every Eos category", spot >= 0);
            int keepType = e.type[99];
            e.type[99] = spot;
            e.selection = new int[] {99};
            e.mlTool(1, 0.25, 0.75);
            expect("ML Focus tool sets Pan / Tilt", Math.round(e.paramOut(99, dev.tonyd365.stagedesk.desk.DeskEngine.PAN)) == 25
                    && Math.round(e.paramOut(99, dev.tonyd365.stagedesk.desk.DeskEngine.TILT)) == 75);
            e.mlTool(4, 0.9, 0.9);
            expect("ML Image tool picks gobo slot 3", Math.round(e.paramOut(99, dev.tonyd365.stagedesk.desk.DeskEngine.GOBO)) == Math.round(300F / 7));
            e.setParam(dev.tonyd365.stagedesk.desk.DeskEngine.STROBE, 0);
            expect("Strobe 0 keeps the shutter open", e.strobeOpen(99));
            e.setParam(dev.tonyd365.stagedesk.desk.DeskEngine.IRIS, 20);
            e.homePage(5);
            expect("Home on Form opens the iris", Math.round(e.paramOut(99, dev.tonyd365.stagedesk.desk.DeskEngine.IRIS)) == 100);
            var zoomStrip = DeskLayout.mlCells(e, 1).stream().filter(c -> c.kind().equals("strip") && c.q() == dev.tonyd365.stagedesk.desk.DeskEngine.FOCUS).findFirst();
            expect("A Spot shows a Zoom fader strip", zoomStrip.isPresent());
            if (zoomStrip.isPresent()) {
                var c = zoomStrip.get();
                double[] z = DeskLayout.stripZones(c);
                DeskLayout.Hit mx = DeskLayout.screen(DeskLayout.gx(1, (c.x0() + c.x1()) / 2), (z[1] + z[2]) / 2, e);
                expect("Strip Max button", mx != null && mx.kind().equals("mlset") && mx.value() == 100);
            }
            // real clicks (the crosshair ray, as in game) on the ML Controls of both monitors: the Pan / Tilt tool, strips and header buttons
            {
                ServerPlayer pl = level.getServer().getPlayerList().getPlayers().get(0);
                var DE = dev.tonyd365.stagedesk.desk.DeskEngine.class;
                int PAN = dev.tonyd365.stagedesk.desk.DeskEngine.PAN, TILT = dev.tonyd365.stagedesk.desk.DeskEngine.TILT;
                for (int mm = 0; mm < 2; mm++) {
                    String mn = "ML Controls on monitor " + (mm + 1);
                    e.displays.open(mm, dev.tonyd365.stagedesk.desk.Displays.MLCTRL);
                    e.selection = new int[] {99};
                    e.setParam(PAN, 50);
                    e.setParam(TILT, 50);
                    var tool = DeskLayout.mlCells(e, mm).stream().filter(c -> c.kind().equals("tool") && c.page() == 1).findFirst().orElseThrow();
                    double b0 = tool.s0() + 0.2 + DeskLayout.ML_BTN, b1 = tool.s1() - DeskLayout.ML_TITLE;
                    mlClick(level, d, pl, mm, tool.x0() + 0.2 + 0.1 * (tool.x1() - tool.x0() - 0.4), b0 + 0.9 * (b1 - b0));
                    log("ML click m{} Pan/Tilt tool: Pan {} Tilt {}", mm, e.paramOut(99, PAN), e.paramOut(99, TILT));
                    expect("Click on the Pan/Tilt tool of " + mn + " moves Pan and Tilt", Math.abs(e.paramOut(99, PAN) - 10) <= 3 && Math.abs(e.paramOut(99, TILT) - 90) <= 3);
                    for (int q : new int[] {PAN, TILT}) {
                        String pn = dev.tonyd365.stagedesk.desk.DeskEngine.PARAMS[q];
                        var strip = DeskLayout.mlCells(e, mm).stream().filter(c -> c.kind().equals("strip") && c.page() == 1 && c.q() == q).findFirst().orElseThrow();
                        double[] z = DeskLayout.stripZones(strip);
                        double sx = (strip.x0() + strip.x1()) / 2;
                        mlClick(level, d, pl, mm, sx, z[4] + 0.25 * (z[3] - z[4]));
                        expect("Click on the " + pn + " slider of " + mn, Math.abs(e.paramOut(99, q) - 25) <= 3);
                        mlClick(level, d, pl, mm, sx, (z[1] + z[2]) / 2);
                        expect("Click on the " + pn + " Max button of " + mn, Math.round(e.paramOut(99, q)) == 100);
                        mlClick(level, d, pl, mm, sx, strip.s0() + 0.45);
                        expect("Click on the " + pn + " Min button of " + mn, Math.round(e.paramOut(99, q)) == 0);
                        mlClick(level, d, pl, mm, sx, (z[0] + z[1]) / 2);
                        expect("Click on the " + pn + " Home button of " + mn, Math.round(e.paramOut(99, q)) == dev.tonyd365.stagedesk.desk.DeskEngine.HOME[q]);
                    }
                    var head = DeskLayout.mlCells(e, mm).stream().filter(c -> c.kind().equals("head") && c.page() == 1).findFirst().orElseThrow();
                    e.setParam(PAN, 30);
                    mlClick(level, d, pl, mm, (head.x0() + head.x1()) / 2, head.s1() - DeskLayout.ML_TITLE - 1.5 * DeskLayout.ML_BTN);
                    expect("Click on Invert Pan of " + mn, Math.round(e.paramOut(99, PAN)) == 70);
                    // the encoders of the CIA band (monitor 2): the [+] half of the first one
                    if (mm == 1) {
                        e.ciaEnc = true; // the encoders show in the lower band once a category is picked
                        e.encPage = 1;
                        int[] eps = e.encParams();
                        int before = Math.round(e.paramOut(99, eps[0]));
                        mlClick(level, d, pl, mm, DeskLayout.CIA_ENC_X0 + (46 - DeskLayout.CIA_ENC_X0) / 4 * 0.75, DeskLayout.CIA_S0 + 1.4);
                        expect("Click on the + half of the first encoder", Math.round(e.paramOut(99, eps[0])) == before + 5);
                    }
                }
                e.displays.close(0, e.displays.active[0]);
            }
            e.type[99] = 0;
            expect("A dimmer has a virtual Strobe but no Iris", e.hasParam(99, dev.tonyd365.stagedesk.desk.DeskEngine.STROBE) && !e.hasParam(99, dev.tonyd365.stagedesk.desk.DeskEngine.IRIS));
            e.type[99] = keepType;
            e.encPage = 0;
            e.tokens.clear();
            keys(d, "SUB 3 LABEL ENTER");
            for (String c : "Front".split("")) {
                e.labelKey(c);
            }
            e.labelKey("ENTER");
            expect("Sub 3 Label Front", e.subLabel(2).equals("Front"));
            keys(d, "CHAN 7 THRU 9 REC GROUP 9 ENTER");
            e.tokens.clear();
            keys(d, "GROUP 9 ENTER");
            int fl = e.flexi;
            e.flexi = 6;
            keys(d, "SHIFT FLEXI");
            expect("Group 9 then Flexi View Channels shows only it", e.flexi == 7 && e.flexiChans().length == 3 && e.viewGroupName().contains("Group 9"));
            // Eos command line (phase 1)
            e.tokens.clear();
            keys(d, "SNEAK 0 ENTER");
            keys(d, "1 1");
            expect("A number posts Chan", e.commandLine().equals("Chan 11"));
            keys(d, "THRU 1 3 FULL ENTER");
            expect("11 Thru 13 Full Enter (no At)", e.prog[10] == 100 && e.prog[12] == 100);
            keys(d, "1 1 OUT");
            expect("11 Out ends itself", e.prog[10] == 0 && e.tokens.isEmpty());
            keys(d, "1 2 FULL FULL");
            expect("12 Full Full ends itself", e.prog[11] == 100 && e.tokens.isEmpty());
            keys(d, "1 3 LEVEL");
            expect("13 Level = 80", e.prog[12] == dev.tonyd365.stagedesk.desk.DeskEngine.LEVEL_KEY);
            keys(d, "1 4 AT 5 ENTER");
            expect("At 5 is 50 %", e.prog[13] == 50);
            keys(d, "1 4 AT 0 5 ENTER");
            expect("At 05 is 5 %", e.prog[13] == 5);
            keys(d, "1 4 AT PLUS 3 ENTER");
            expect("At + 3 adds 30", e.prog[13] == 35);
            keys(d, "1 4 AT SLASH 2 0 0 ENTER");
            expect("At / 200 doubles", e.prog[13] == 70);
            keys(d, "1 4 AT SLASH SLASH 2 5 5 ENTER");
            expect("At / / 255 is DMX full", e.prog[13] == 100);
            keys(d, "1 4 AT ENTER");
            expect("At Enter removes the move", e.prog[13] == -1);
            e.flexi = 0; // a single Thru follows Flexi: show every channel here
            keys(d, "1 5 THRU 1 1 ENTER");
            expect("Thru keeps the typed order", e.selection.length == 5 && e.selection[0] == 14 && e.selection[4] == 10);
            keys(d, "NEXT");
            expect("Next takes the first of the list", e.selection.length == 1 && e.selection[0] == 14);
            keys(d, "NEXT");
            expect("Next walks the list", e.selection[0] == 13);
            keys(d, "SELLAST");
            expect("Select Last gives the list back", e.selection.length == 5);
            keys(d, "PLUS 2 0 ENTER");
            expect("+ 20 adds to the selection", e.selection.length == 6 && e.selection[5] == 19);
            keys(d, "MINUS 1 5 ENTER");
            expect("- 15 takes it out", e.selection.length == 5);
            int before = e.prog[0];
            keys(d, "CLR");
            expect("Clear on an empty line leaves the stage", e.prog[0] == before && e.prog[10] == 0);
            keys(d, "1 1 THRU 1 3 SNEAK 2 ENTER");
            for (int i = 0; i < 20; i++) {
                e.tick();
            }
            expect("Sneak 2: half way after 1 s", e.prog[11] > 0 && e.prog[11] < 100);
            for (int i = 0; i < 25; i++) {
                e.tick();
            }
            expect("Sneak 2: released after 2 s", e.prog[11] == -1);
            keys(d, "1 6 AT FULL ENTER");
            keys(d, "1 6 AT 4 SNEAK 0 ENTER");
            expect("At 4 Sneak 0: to 40", e.prog[15] == 40);
            if (e.remDim) {
                keys(d, "REMDIM");
            }
            keys(d, "1 7 AT FULL ENTER");
            keys(d, "1 6 REMDIM ENTER");
            expect("Rem Dim dims the rest", e.prog[16] == 0 && e.remDim);
            keys(d, "REMDIM");
            expect("Rem Dim again puts the stage back", e.prog[16] == 100 && !e.remDim);
            keys(d, "1 6 PARK ENTER");
            keys(d, "PARK ENTER ENTER");
            expect("Park Enter unparks all", e.parked[15] == -1);
            keys(d, "1 6 MAKEMAN ENTER");
            expect("Make Manual", e.prog[15] >= 0);
            keys(d, "2 THRU 1 1 EVEN ENTER");
            expect("Even: even-numbered channels", e.selection.length == 5 && e.selection[0] == 1);
            keys(d, "3 0 THRU 3 2 AT 4 ENTER");
            keys(d, "QUERY AT 4 ENTER");
            expect("Query At 40 selects 30-32 (" + java.util.Arrays.toString(e.selection) + ")", java.util.Arrays.stream(e.selection).boxed().toList().containsAll(java.util.List.of(29, 30, 31)));
            keys(d, "3 1 THRU 4 0 QUERY AT 4 ENTER");
            expect("Range-limited Query", e.selection.length == 2);
            keys(d, "QUERY AT 7 7 ENTER");
            expect("Query with no match is an error", e.message.startsWith("Error") && e.selection.length == 2);
            keys(d, "ADDRESS 5 0 0 AT FULL ENTER");
            expect("Address 500 At Full in Live", Byte.toUnsignedInt(e.dmx()[499]) == 255);
            keys(d, "3 0 AT 5 ENTER");
            expect("Address level ends when the command line moves on", e.dmx()[499] == 0 || e.addrLive.isEmpty());
            keys(d, "SHIFT ENTER");
            expect("Shift Enter posts the last command", e.commandLine().equals("Chan 30 @ 5"));
            keys(d, "ESC");
            keys(d, "3 3 CAPTURE");
            expect("Capture on a typed selection", e.captured[32]);
            keys(d, "CAPTURE");
            expect("Capture again releases", !e.captured[32]);
            keys(d, "SNEAK 0 ENTER");
            // phase 1, part 3: Undo history, Make Null, Offset / Fan styles, Copy To, Recall From, Sneak to a palette
            keys(d, "6 1 AT 1 ENTER");
            keys(d, "6 2 AT 2 ENTER");
            keys(d, "UNDO UNDO");
            expect("Undo Undo takes two commands", e.undoPending && e.undoCount == 2 && e.displays.current(1) == dev.tonyd365.stagedesk.desk.Displays.HISTORY);
            keys(d, "ENTER");
            expect("Undoing two commands asks for a second Enter", e.undoPending && e.prog[60] != -1);
            keys(d, "ENTER");
            expect("Enter undoes both", e.prog[60] == -1 && e.prog[61] == -1);
            expect("The history closes again", e.displays.current(1) != dev.tonyd365.stagedesk.desk.Displays.HISTORY);
            keys(d, "6 1 AT 5 ENTER");
            keys(d, "6 1 MAKENULL ENTER");
            keys(d, "REC CUE 8 8 ENTER");
            expect("Make Null: Record ignores the channel", e.cues.containsKey(88000) && !e.cues.get(88000).expl[60]);
            keys(d, "DEL CUE 8 8 ENTER ENTER");
            keys(d, "6 1 MAKENULL ENTER");
            expect("Make Null again removes it", !e.nulled[60]);
            keys(d, "1 THRU 6 OFFSET MIRROROUT ENTER");
            expect("Offset Mirror Out: the middle pair first", e.selection[0] == 2 && e.selection[1] == 3 && e.selection[4] == 0);
            keys(d, "1 THRU 5 AT 1 THRU 3 MIRROR ENTER");
            expect("Fan Mirror: 30 20 10 20 30", e.prog[0] == 30 && e.prog[2] == 10 && e.prog[4] == 30);
            keys(d, "1 COPY 7 THRU 9 ENTER");
            expect("Copy To one to many", e.prog[6] == 30 && e.prog[8] == 30);
            keys(d, "SNEAK 0 ENTER");
            DeskBlock.apply(d, new DeskLayout.Hit("wheel", 0, null, 0));
            keys(d, "SNEAK 0 ENTER");
            // tab tools menu (Eos): Live configuration submenu, Close Tab, tabs 1 and 2 not closable, Zoom, Lock Frame
            e.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.CHANNELS);
            e.menuMon = 0;
            e.menuTab = e.displays.active[0];
            e.menuPick("sub");
            e.menuPick("group5");
            expect("Live config: Group Channels By 5 on, the menu stays open", e.groupBy5 && e.menuMon == 0 && e.menuSub);
            e.menuPick("h1");
            expect("Live config: 100 Channel Display Mode 5x20", e.hundredMode == 1 && DeskLayout.cols(e, 0) == 20);
            e.menuPick("eosdef");
            expect("Live config: Reset to Eos Default", !e.groupBy5 && e.hundredMode == 0 && !e.suppressStatus);
            e.menuPick("zoomin");
            expect("Zoom In: fewer, bigger tiles", DeskLayout.cols(e, 0) == 22);
            e.menuPick("zoomout");
            e.menuPick("close");
            expect("Close Tab does not close Tab 1", e.displays.current(0) == dev.tonyd365.stagedesk.desk.Displays.CHANNELS && e.menuMon == -1);
            e.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.MACROS);
            int nTabs = e.displays.tabs.get(1).size();
            e.menuMon = 1;
            e.menuTab = e.displays.active[1];
            e.menuPick("close");
            expect("Tab menu: Close Tab", e.displays.tabs.get(1).size() == nTabs - 1);
            e.menuMon = 1;
            e.menuPick("lock");
            e.displays.openAuto(1, dev.tonyd365.stagedesk.desk.Displays.MACROS);
            expect("Lock Frame: a new tab opens on the other monitor", !e.displays.tabs.get(1).contains(dev.tonyd365.stagedesk.desk.Displays.MACROS));
            e.displays.locked[1] = false;
            // phase 2: cues and playback as Eos
            e.useList(7);
            keys(d, "SNEAK 0 ENTER");
            keys(d, "7 1 AT FULL ENTER");
            keys(d, "REC CUE 1 TIME 0 ENTER");
            keys(d, "7 2 AT FULL ENTER");
            keys(d, "REC CUE 2 TIME 0 ENTER");
            keys(d, "7 3 AT FULL ENTER");
            keys(d, "REC CUE 3 TIME 0 ENTER");
            keys(d, "SNEAK 0 ENTER");
            keys(d, "REC CUE 2 ENTER");
            expect("Record over a cue asks for a second Enter", e.message.contains("exists"));
            keys(d, "ESC");
            keys(d, "GOTOCUE 1 TIME ENTER");
            e.tick();
            expect("Go To Cue 1 Time: the cue's own time", e.current == 1000);
            keys(d, "CUE 3 ENTER");
            expect("Cue n Enter selects, it does not play", e.selCue == 3000 && e.current == 1000);
            keys(d, "CUE 3");
            e.key("MASTERBTN");
            expect("Cue 3 Load: pending", e.pendingKey == 3000);
            e.go();
            e.tick();
            expect("Go runs the pending cue", e.current == 3000);
            keys(d, "CUE 3 LINK 1 LINK 2 ENTER");
            expect("Link/Loop: cue 3 links to 1, loops 2", e.cues.get(3000).linkKey == 1000 && e.cues.get(3000).loop == 2);
            keys(d, "CUE 2 RATE 5 0 ENTER");
            expect("Cue Rate 50 %", e.cues.get(2000).rate == 50);
            keys(d, "CUE 2 TIME 3 TIME 9 ENTER");
            expect("Time 3 Time 9: up 3, down 9", e.cues.get(2000).up == 30 && e.cues.get(2000).down == 90);
            keys(d, "CUE 2 DELAY SLASH 2 ENTER");
            expect("Delay / 2: down delay", e.cues.get(2000).ddelay == 20);
            keys(d, "CUE 2 HANG MINUS 1 ENTER");
            expect("Negative hang", e.cues.get(2000).hang == -10);
            keys(d, "CUE 3 BLOCK ENTER");
            expect("Block is a flag: B, values held", e.cues.get(3000).blocked && e.cues.get(3000).blockedCh[70]);
            keys(d, "CUE 3 BLOCK ENTER");
            expect("Block again removes it and the held values", !e.cues.get(3000).blocked && !e.cues.get(3000).expl[70]);
            keys(d, "8 1 AT 5 ENTER");
            keys(d, "8 2 AT 5 ENTER");
            keys(d, "8 1 REC CUE 4 ENTER");
            expect("Selective store: only chan 81 goes into cue 4", e.cues.get(4000).expl[80] && !e.cues.get(4000).expl[81]);
            keys(d, "SNEAK 0 ENTER");
            keys(d, "7 1 AT 4 ENTER");
            keys(d, "7 1 TIME 7 ENTER");
            keys(d, "7 2 AT 4 ENTER");
            keys(d, "7 2 ASSERT ENTER");
            expect("Discrete time and channel assert wait (red) for the record", e.progTime[70 * 4] == 70 && e.progAssert[71]);
            keys(d, "7 3 AT 4 ENTER");
            keys(d, "MINUS 7 3 REC CUE 5 ENTER");
            var c5 = e.cues.get(5000);
            expect("Negative store leaves chan 73 out; discrete time and assert go into cue 5",
                    c5 != null && !c5.expl[72] && c5.chTime[70 * 4] == 70 && c5.assertCh[71] && e.progTime[70 * 4] == -1);
            keys(d, "CUE 5 TIME 1 1 5 ENTER");
            expect("Time 115 is 1:15", e.cues.get(5000).up == 750);
            keys(d, "CUE 5 CP DELAY 4 ENTER");
            expect("Color Delay 4", e.cues.get(5000).cdelay == 40);
            keys(d, "CUE 5 SCENE ENTER");
            keys(d, "CUE 5 EXECUTE MACRO 9 ENTER");
            expect("Scene and Execute Macro 9 on cue 5", !e.cues.get(5000).scene.isEmpty() && e.cues.get(5000).execMacro == 9);
            keys(d, "SNEAK 0 ENTER");
            keys(d, "GOTOCUE OUT ENTER");
            e.useList(1);
            // cue list 7 on fader 30 (slot 29): Load, Go, LTP against the master, proportional fader, Stop/Back, release
            e.faderMode = 3;
            int slot = 29, fi = slot % dev.tonyd365.stagedesk.desk.DeskEngine.FADERS;
            e.faderMode = 3 + slot / dev.tonyd365.stagedesk.desk.DeskEngine.FADERS;
            keys(d, "CUE 7 SLASH");
            DeskBlock.apply(d, new DeskLayout.Hit("select", fi, null, 0));
            expect("Cue 7 / then the fader's Load: list 7 on the fader", e.fpb[slot] != null && e.fpb[slot].list == 7);
            DeskBlock.apply(d, new DeskLayout.Hit("bump", fi, null, 0));
            for (int k = 0; k < 5; k++) {
                e.tick();
            }
            expect("Fader Go runs list 7 cue 1: chan 71 full", Math.round(e.output(70)) == 100);
            e.setSub(slot, 50);
            expect("The fader is a proportional master", Math.round(e.output(70)) == 50);
            e.setSub(slot, 100);
            keys(d, "7 1 AT 2 0 ENTER");
            keys(d, "REC CUE 9 9 TIME 0 ENTER");
            keys(d, "SNEAK 0 ENTER");
            e.tick();
            expect("LTP: the master's newer move owns chan 71", Math.round(e.output(70)) == 20);
            DeskBlock.apply(d, new DeskLayout.Hit("bump", fi, null, 0));
            for (int k = 0; k < 5; k++) {
                e.tick();
            }
            expect("LTP: the fader's Go owns chans it moves", e.owner(71) == slot);
            e.shift = true;
            DeskBlock.apply(d, new DeskLayout.Hit("select", fi, null, 0));
            expect("Shift + Load releases the fader", e.fpb[slot] == null);
            keys(d, "DEL CUE 9 9 ENTER ENTER");
            keys(d, "GOTOCUE OUT ENTER");
            e.faderMode = 3;
            // phase 4: record targets as Eos
            keys(d, "SNEAK 0 ENTER");
            keys(d, "9 1 THRU 9 3 AT 5 ENTER");
            keys(d, "REC GROUP 6 1 ENTER");
            expect("Record Group with no channels: every channel not at default", e.groups.get(61) != null && e.groups.get(61).length >= 3
                    && java.util.Arrays.stream(e.groups.get(61)).anyMatch(c -> c == 90));
            keys(d, "REC GROUP 6 1 ENTER");
            expect("Recording over a group asks first", e.message.contains("exists"));
            keys(d, "ESC");
            int g61 = e.groups.get(61).length;
            keys(d, "9 9 UPDATE GROUP 6 1 ENTER");
            expect("[chans] Update Group adds them at the end", e.groups.get(61).length == g61 + 1 && e.groups.get(61)[g61] == 98);
            keys(d, "9 9 DEL GROUP 6 1 ENTER");
            expect("[chans] Delete Group takes them out", e.groups.get(61).length == g61);
            keys(d, "GROUP GROUP");
            expect("Group Group opens the Group List", e.displays.showing(dev.tonyd365.stagedesk.desk.Displays.GROUPS));
            e.displays.close(1, e.displays.active[1]);
            e.syncMode();
            keys(d, "LEARN 4 4 ENTER");
            expect("Learn 44 records macro 44", e.learning == 44);
            keys(d, "LEARN");
            keys(d, "DEL SUB 6 0 ENTER ENTER");
            keys(d, "REC SUB 6 0 ENTER");
            expect("Record Sub: all current values", e.subContent[59][90] == 50);
            keys(d, "SUB 6 0 COPY SUB 6 1 ENTER");
            expect("Sub Copy To Sub", e.subContent[60][90] == 50);
            keys(d, "DEL SUB 6 0 ENTER ENTER");
            keys(d, "DEL SUB 6 1 ENTER ENTER");
            keys(d, "DEL GROUP 6 1 ENTER ENTER");
            expect("Delete Group with a second Enter", !e.groups.containsKey(61));
            keys(d, "SNEAK 0 ENTER");
            // phase 4 part 2: sub bump timing, effect editor properties, effect label, direct select states
            e.subContent[62][95] = 100;
            keys(d, "SUB 6 3 TIME 1 TIME 0 TIME 1 ENTER");
            expect("Sub 63 bump time 1 / 0 / 1", e.subUp[62] == 10 && e.subDown[62] == 10);
            e.bump(62);
            for (int k = 0; k < 10; k++) {
                e.tick();
            }
            expect("Timed bump: half way up after 0.5 s", e.subEff(62) > 30 && e.subEff(62) < 70);
            for (int k = 0; k < 40; k++) {
                e.tick();
            }
            expect("Timed bump: back down after up + down", e.subEff(62) == 0 && !e.subBump[62]);
            e.subContent[62][95] = 0;
            var fx1 = e.fx.effects.get(1);
            int keepExit = fx1.exit;
            fx1.exit = 5;
            fx1.exitTime = 10;
            e.fx.start(1, new int[] {95});
            e.fx.stop(-1, null);
            expect("Stop and Fade: the effect keeps running while it fades out", !e.fx.running.isEmpty());
            for (int k = 0; k < 30; k++) {
                e.tick();
            }
            expect("Stop and Fade: gone after its exit time", e.fx.running.isEmpty());
            fx1.exit = keepExit;
            keys(d, "EFFECT 1 LABEL ENTER");
            for (String k : "Wave".split("")) {
                e.labelKey(k);
            }
            e.labelKey("ENTER");
            expect("Effect 1 Label", "Wave".equals(e.fx.effects.get(1).label));
            keys(d, "9 6 ENTER");
            e.groups.put(70, new int[] {95});
            e.dsBanks[0] = 0;
            int gi = new java.util.ArrayList<>(e.groups.keySet()).indexOf(70);
            expect("Direct select of Group 70 is gold while it is the selection", e.dsState(0, gi) == 1);
            e.groups.remove(70);
            // palette options: Locked refuses record / delete, Absolute recalls plain values, By Type fills the same fixture type
            keys(d, "CHAN 9 0 AT 5 0 ENTER");
            keys(d, "REC IP 4 0 ENTER");
            keys(d, "IP 4 0 LOCKED ENTER");
            expect("IP 40 Locked", e.palFlag(0, 40, dev.tonyd365.stagedesk.desk.DeskEngine.PAL_LOCKED));
            keys(d, "DEL IP 4 0 ENTER ENTER");
            expect("A locked palette cannot be deleted", e.palettes.get("IP").containsKey(40));
            keys(d, "IP 4 0 LOCKED ENTER");
            keys(d, "IP 4 0 ABSOLUTE ENTER");
            keys(d, "SNEAK 0 ENTER");
            keys(d, "CHAN 9 0 ENTER");
            keys(d, "IP 4 0 ENTER");
            expect("Absolute palette: plain value, no reference", e.prog[89] == 50 && e.progRef[89][0] == -1);
            keys(d, "IP 4 0 ABSOLUTE ENTER");
            keys(d, "IP 4 0 BYTYPE ENTER");
            keys(d, "SNEAK 0 ENTER");
            int same = -1;
            for (int cx = 0; cx < 512 && same < 0; cx++) {
                if (cx != 89 && e.fixture(cx) == e.fixture(89)) {
                    same = cx;
                }
            }
            e.selection = new int[] {same};
            keys(d, "IP 4 0 ENTER");
            expect("By Type palette serves another channel of the same type", same >= 0 && e.prog[same] >= 0 && e.palettes.get("IP").get(40)[same * (dev.tonyd365.stagedesk.desk.DeskEngine.NP + 1)] < 0);
            keys(d, "SNEAK 0 ENTER");
            e.palettes.get("IP").remove(40);
            e.palFlags.clear();
            // About on a target
            e.groups.put(72, new int[] {0, 1, 2, 7});
            keys(d, "GROUP 7 2 ABOUT");
            expect("About Group 72 lists its channels", "GROUP 72".equals(e.aboutTarget)
                    && e.aboutTargetLines().stream().anyMatch(x -> x.contains("1 Thru 3 + 8")));
            e.groups.remove(72);
            e.aboutTarget = "";
            keys(d, "SNEAK 0 ENTER");
            // phase 5: one focus, [Tab]&[n] without Enter, [Tab] cycles focus, [Escape] closes the focused tab, [Shift]&[Tab]
            var dsp = e.displays;
            e.tokens.clear();
            keys(d, "TAB 3 0");
            expect("Tab 30 opens without Enter (no longer number starts with 30)", dsp.current(dsp.focus) == 30 && e.tokens.isEmpty());
            int fBefore = dsp.focus;
            keys(d, "TAB ENTER");
            expect("Tab alone moves the focus to another tab", dsp.current(dsp.focus) != 30 || dsp.focus != fBefore);
            dsp.open(0, 30);
            keys(d, "ESC");
            expect("Escape on an empty line closes the focused tab", !dsp.tabs.get(0).contains(30));
            dsp.open(0, dev.tonyd365.stagedesk.desk.Displays.CHANNELS);
            keys(d, "ESC");
            expect("Escape never closes Tab 1", dsp.tabs.get(0).contains(dev.tonyd365.stagedesk.desk.Displays.CHANNELS));
            dsp.open(0, 30);
            dsp.open(0, 21);
            keys(d, "SHIFT TAB");
            expect("Shift Tab leaves only Tab 1 / 2 on the focused monitor", dsp.tabs.get(0).stream().noneMatch(dev.tonyd365.stagedesk.desk.Displays::closable));
            // phase 5: Patch
            dsp.open(0, dev.tonyd365.stagedesk.desk.Displays.PATCH);
            e.syncMode();
            int keepP = e.patch[499];
            e.patch[499] = 0;
            keys(d, "CHAN 5 0 0 AT 1 SLASH 4 0 0 ENTER");
            expect("Patch: 500 At 1/400", e.patch[499] == 400);
            e.patch[499] = 0;
            keys(d, "CHAN 5 0 0 AT 2 SLASH 1 ENTER");
            expect("Patch: another universe is patched (multi-universe)", e.patch[499] == 513 && !e.message.startsWith("Error"));
            e.patch[499] = 400;
            keys(d, "CHAN 5 0 0 AT 1 SLASH 4 0 0 ENTER");
            e.patch[499] = 0;
            keys(d, "CHAN 5 0 0 AT NEXT ENTER");
            expect("Patch: At Next finds a free address", e.patch[499] > 0 && e.channelAt(e.patch[499]) == 499);
            keys(d, "CHAN 5 0 0 AT ENTER");
            expect("Patch: unpatch waits for a confirm", e.patch[499] > 0);
            keys(d, "ENTER");
            expect("Patch: unpatched after Enter", e.patch[499] == 0);
            keys(d, "CHAN 5 0 0 LABEL ENTER");
            for (String k : "Spot".split("")) {
                e.labelKey(k);
            }
            e.labelKey("ENTER");
            expect("Patch: channel label", "Spot".equals(e.chanLabel(499)));
            keys(d, "FORMAT");
            expect("Patch: Format shows by address", e.patchByAddress);
            keys(d, "FORMAT");
            e.patch[499] = keepP;
            e.labels.remove("CHAN 500");
            dsp.close(0, dsp.tabs.get(0).indexOf(dev.tonyd365.stagedesk.desk.Displays.PATCH));
            e.syncMode();
            dsp.focus = 0;
            // phase 5 part 2: address park, scaled park, Park Enter confirm, Park Park, patch Offset, Label Label, Help, Clear
            keys(d, "ADDRESS 4 0 0 AT 1 2 8 PARK ENTER");
            expect("Address 400 parked at 50", Integer.valueOf(50).equals(e.parkedAddr.get(400)) && Byte.toUnsignedInt(e.dmx()[399]) == 128);
            keys(d, "ADDRESS PARK ENTER");
            expect("Address Park Enter unparks the addresses", e.parkedAddr.isEmpty());
            keys(d, "CHAN 2 0 0 AT FULL ENTER");
            keys(d, "CHAN 2 0 0 AT SLASH 5 0 PARK ENTER");
            expect("Scaled park: half the live level", e.parkScale[199] == 50 && Math.round(e.output(199)) == 50);
            keys(d, "PARK ENTER");
            expect("Park Enter waits for a confirm", e.parkScale[199] == 50);
            keys(d, "ENTER");
            expect("Park Enter Enter unparks", e.parkScale[199] == -1);
            keys(d, "CHAN 2 0 0 OUT");
            keys(d, "PARK PARK");
            expect("Park Park opens the Park display", e.displays.showing(dev.tonyd365.stagedesk.desk.Displays.PARK));
            e.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.PATCH);
            e.syncMode();
            int[] keepPatch = e.patch.clone(), keepTyp5 = e.type.clone();
            keys(d, "CHAN 3 0 1 THRU 3 0 3 AT 4 0 1 OFFSET 4 ENTER");
            expect("Patch Offset 4: 401, 405, 409", e.patch[300] == 401 && e.patch[301] == 405 && e.patch[302] == 409);
            System.arraycopy(keepPatch, 0, e.patch, 0, keepPatch.length);
            e.labels.put("CHAN 301", "Spot");
            keys(d, "CHAN 3 0 1 LABEL LABEL");
            expect("Label Label clears the channel label", e.chanLabel(300).isEmpty());
            e.displays.close(0, e.displays.tabs.get(0).indexOf(dev.tonyd365.stagedesk.desk.Displays.PATCH));
            e.syncMode();
            keys(d, "HELP AT");
            expect("Help then At describes At (and does not run it)", "HELP AT".equals(e.aboutTarget) && e.tokens.isEmpty()
                    && e.aboutTargetLines().get(0).startsWith("Sets the level"));
            e.aboutTarget = "";
            d.clearFunction("patch1to1");
            expect("Patch 1 to 1", e.patch[0] == 1 && e.patch[511] == 512 && e.type[0] == 0);
            System.arraycopy(keepPatch, 0, e.patch, 0, keepPatch.length);
            System.arraycopy(keepTyp5, 0, e.type, 0, keepTyp5.length);
            // phase 5 part 3: Setup and tab instances
            e.setupTap("cueTime");
            expect("Setup: Default Cue Time steps 3 s -> 5 s", e.cueTime == 50 && e.setupValue("cueTime").equals("5.0 s"));
            keys(d, "CHAN 3 3 3 AT FULL ENTER");
            keys(d, "REC CUE 8 7 ENTER");
            expect("A new cue takes the Setup cue time", e.cues.get(87000) != null && e.cues.get(87000).up == 50);
            keys(d, "DEL CUE 8 7 ENTER ENTER");
            keys(d, "CHAN 3 3 3 OUT");
            e.cueTime = 30;
            e.displays.openCia();
            d.fileSetup = true;
            expect("Browser > Setup lists the settings", d.fileRows().stream().anyMatch(r -> r.kind().equals("set") && r.text().startsWith("Cue Settings: Back Time")));
            d.fileSetup = false;
            d.fileTargets = true;
            expect("Browser > Record Target Lists lists the target displays", d.fileRows().stream().anyMatch(r -> r.kind().equals("tlist") && r.text().equals("Group List")) || d.fileRows().stream().anyMatch(r -> r.kind().equals("tlist")));
            int tl = 0;
            while (!d.fileRows().get(tl).kind().equals("tlist")) {
                tl++;
            }
            d.fileTap(tl, 5);
            expect("A target list opens on monitor 2 and the browser goes", !e.displays.cia && e.displays.current(1) == dev.tonyd365.stagedesk.desk.Displays.GROUPS);
            d.fileTargets = false;
            e.displays.close(1, e.displays.active[1]);
            e.syncMode();
            e.tokens.clear();
            keys(d, "TAB 1 . 2 ENTER");
            expect("Tab 1.2 opens a second Live tab", e.displays.rawCurrent(e.displays.focus) == 1001 && e.displays.current(e.displays.focus) == 1);
            keys(d, "ESC");
            expect("Escape closes the Tab 1.2 instance", e.displays.tabs.get(e.displays.focus).stream().noneMatch(x -> x == 1001));
            keys(d, "TAB 2 0 . 2 ENTER");
            expect("Tab 20 opens at once, then .2 Enter opens Park 20.2", e.displays.rawCurrent(e.displays.focus) == 1020);
            e.displays.close(e.displays.focus, e.displays.active[e.displays.focus]);
            keys(d, "TAB 1 3 . 2 ENTER");
            expect("Effect List has one instance", e.message.startsWith("Error"));
            e.tokens.clear();
            for (int mm = 0; mm < 2; mm++) {
                e.displays.tabs.get(mm).removeIf(x -> x == 13 || x == 20);
                e.displays.active[mm] = 0;
            }
            e.syncMode();
            // phase 5 part 4: CIA parameter tokens and encoders
            keys(d, "CHAN 1 ENTER");
            e.key("PARAM" + dev.tonyd365.stagedesk.desk.DeskEngine.RED);
            keys(d, "AT 2 5 ENTER");
            expect("CIA parameter: 1 {Red} At 25", e.progP[0][dev.tonyd365.stagedesk.desk.DeskEngine.RED] == 25);
            e.ciaEnc = false;
            DeskLayout.Hit ib = DeskLayout.screen(DeskLayout.gx(1, DeskLayout.CIA_GX0 + DeskLayout.CIA_GPITCH + 0.5), DeskLayout.CIA_S1 - 0.05 - 5 * DeskLayout.CIA_GROW - 0.5, e);
            expect("CIA Browser: the Intens key picks a category", ib != null && ib.kind().equals("ciacat") && ib.index() == 0);
            e.ciaEnc = true;
            DeskLayout.Hit catH = DeskLayout.screen(DeskLayout.gx(1, 2 * ((DeskLayout.CIA_ENC_X0 - 2.6) / 6) + 1), DeskLayout.CIA_S1 - 0.5, e);
            expect("CIA category key: Color", catH != null && catH.kind().equals("encpage") && catH.index() == 2);
            DeskBlock.apply(d, catH);
            DeskLayout.Hit plus = DeskLayout.screen(DeskLayout.gx(1, DeskLayout.CIA_ENC_X0 + (46 - DeskLayout.CIA_ENC_X0) / 4 * 0.75), DeskLayout.CIA_S0 + 1.4, e);
            expect("CIA encoder 1 [+]", plus != null && plus.kind().equals("enc") && plus.index() == 0 && plus.value() > 0);
            DeskBlock.apply(d, plus);
            expect("Encoder + raises Red", e.progP[0][dev.tonyd365.stagedesk.desk.DeskEngine.RED] == 30);
            keys(d, "SNEAK 0 ENTER");
            // leftovers: keyboard words, effects in subs / presets, channel block, list properties, macro editor, preheat
            e.tokens.clear();
            e.typeWord("chan");
            e.typeWord("12");
            e.typeWord("Thru");
            e.typeWord("14");
            e.typeWord("at");
            e.typeWord("5");
            e.key("ENTER");
            expect("Typed words: chan 12 Thru 14 at 5", e.prog[11] == 50 && e.prog[13] == 50);
            expect("A typed word that is no command is an error", !e.typeWord("thruu") && e.message.contains("is not a command") && e.message.contains("Do you mean \"Thru\"?"));
            keys(d, "SNEAK 0 ENTER");
            keys(d, "CHAN 2 1 0 THRU 2 1 2 EFFECT 1 ENTER");
            keys(d, "REC SUB 6 4 ENTER");
            expect("Record Sub keeps the running effect", e.subFx.get(63).size() == 1 && e.fx.running.stream().noneMatch(r -> r.chans()[0] == 209));
            e.subLevel[63] = 100;
            e.tick();
            expect("Sub up: its effect runs", e.fx.running.stream().anyMatch(r -> r.effect() == 1 && r.chans()[0] == 209));
            e.subLevel[63] = 0;
            e.tick();
            expect("Sub down: its effect stops", e.fx.running.stream().noneMatch(r -> r.chans().length > 0 && r.chans()[0] == 209));
            e.subFx.get(63).clear();
            java.util.Arrays.fill(e.subContent[63], (byte) 0);
            keys(d, "CHAN 2 2 0 THRU 2 2 1 EFFECT 2 ENTER");
            e.recFxInPresets = true; // Setup > Record Defaults > Record Effects In Presets
            keys(d, "REC PRESET 7 7 ENTER ENTER");
            e.recFxInPresets = false;
            expect("Record Preset keeps the effect on its channels", e.presetFx.containsKey(77));
            e.fx.stop(-1, null);
            e.fx.running.clear();
            keys(d, "CHAN 2 2 0 THRU 2 2 1 PRESET 7 7 ENTER");
            expect("Recalling the preset starts its effect", e.fx.running.stream().anyMatch(r -> r.effect() == 2));
            e.fx.running.clear();
            e.palettes.get("PRESET").remove(77);
            e.presetFx.remove(77);
            keys(d, "SNEAK 0 ENTER");
            e.useList(1);
            keys(d, "GOTOCUE 1 ENTER");
            for (int k = 0; k < 120; k++) {
                e.tick();
            }
            int cur = e.current;
            keys(d, "CHAN 3 9 0 BLOCK ENTER");
            expect("Channel block in the current cue", e.cues.get(cur).blockedCh[389]);
            keys(d, "CHAN 3 9 0 BLOCK ENTER");
            expect("Again removes it", !e.cues.get(cur).blockedCh[389]);
            e.toggleListProp(1, dev.tonyd365.stagedesk.desk.DeskEngine.L_WRAP);
            e.current = e.cues.lastKey();
            e.pendingKey = -1;
            expect("Wrap: after the last cue the first is pending", e.pending() != null && e.pending().equals(e.cues.firstKey()));
            e.toggleListProp(1, dev.tonyd365.stagedesk.desk.DeskEngine.L_WRAP);
            e.current = cur;
            e.macros.put(41, new java.util.ArrayList<>(java.util.List.of("CHAN", "1", "ENTER")));
            e.macroEdit = 41;
            e.macroCursor = 2;
            e.key("FULL");
            e.key("MEDEL");
            e.key("MEDONE");
            expect("Macro Editor: insert at the cursor, delete the step there", e.macros.get(41).equals(java.util.List.of("CHAN", "1", "FULL")) && e.macroEdit < 0);
            e.macros.remove(41);
            e.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.PATCH);
            e.syncMode();
            keys(d, "CHAN 3 9 1 PREHEAT 1 5 ENTER");
            expect("Patch: Preheat 15", e.preheat[390] == 15);
            e.displays.close(0, e.displays.tabs.get(0).indexOf(dev.tonyd365.stagedesk.desk.Displays.PATCH));
            e.syncMode();
            Integer pk = e.pending();
            if (pk != null) {
                e.cues.get(pk).levels[390] = 80;
                e.cues.get(pk).preheat = true;
                expect("Preheat cue pending: the channel waits at 15", Math.round(e.base(390)) == 15);
                e.cues.get(pk).preheat = false;
                e.cues.get(pk).levels[390] = 0;
            }
            e.preheat[390] = 0;
            // [Data] & category key: collapse a table category
            e.dataLatched = true;
            DeskLayout.Hit fold = DeskLayout.screen(DeskLayout.gx(1, 2 * (DeskLayout.CIA_ENC_X0 / 6) + 1), DeskLayout.CIA_S1 - 0.5, e);
            expect("With Data latched a category key folds", fold != null && fold.kind().equals("catfold"));
            DeskBlock.apply(d, fold);
            expect("Color collapsed: no colour columns", e.collapsedCats == 2
                    && java.util.Arrays.stream(DeskLayout.tableParams(e.fixture(0), e.collapsedCats)).noneMatch(q -> q == dev.tonyd365.stagedesk.desk.DeskEngine.RED));
            e.foldCategory(0);
            e.dataLatched = false;
            // decimal target numbers: Group 1.5, CP 2.3; whole numbers unchanged, lists in number order
            keys(d, "CHAN 4 0 1 THRU 4 0 3 REC GROUP 1 . 5 ENTER");
            expect("Group 1.5 recorded", e.groups.containsKey(dev.tonyd365.stagedesk.desk.DeskEngine.tkey(1.5)) && e.message.contains("1.5"));
            var gk = new java.util.ArrayList<>(e.groups.keySet());
            expect("Group 1.5 sorts after Group 1", gk.indexOf(dev.tonyd365.stagedesk.desk.DeskEngine.tkey(1.5)) == gk.indexOf(1) + 1 || !e.groups.containsKey(1));
            keys(d, "SNEAK 0 ENTER");
            keys(d, "GROUP 1 . 5 ENTER");
            expect("Group 1.5 selects its channels", e.selection.length == 3 && e.selection[0] == 400);
            keys(d, "CHAN 4 0 1 AT 6 0 ENTER");
            keys(d, "REC IP 2 . 3 ENTER");
            keys(d, "SNEAK 0 ENTER");
            keys(d, "CHAN 4 0 1 IP 2 . 3 ENTER");
            int ref = e.progRef[400][0];
            expect("IP 2.3 applies and references", e.prog[400] == 60 && dev.tonyd365.stagedesk.desk.DeskEngine.refNum(ref) == dev.tonyd365.stagedesk.desk.DeskEngine.tkey(2.3)
                    && dev.tonyd365.stagedesk.desk.DeskEngine.refKind(ref) == 0);
            expect("A whole-number reference keeps the old encoding", dev.tonyd365.stagedesk.desk.DeskEngine.refOf(2, 3) == 2003);
            keys(d, "SNEAK 0 ENTER");
            keys(d, "DEL GROUP 1 . 5 ENTER ENTER");
            keys(d, "DEL IP 2 . 3 ENTER ENTER");
            expect("Deleted the decimal targets", !e.groups.containsKey(dev.tonyd365.stagedesk.desk.DeskEngine.tkey(1.5))
                    && !e.palettes.get("IP").containsKey(dev.tonyd365.stagedesk.desk.DeskEngine.tkey(2.3)));
            // patch parts: a second part with its own address outputs the channel's level
            e.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.PATCH);
            e.syncMode();
            keys(d, "CHAN 5 PART 2 AT 4 5 0 ENTER");
            expect("Patch: Chan 5 Part 2 at 450", e.chParts.containsKey(4) && e.chParts.get(4).get(2)[1] == 450 && e.channelAt(450) == 4);
            e.displays.close(0, e.displays.tabs.get(0).indexOf(dev.tonyd365.stagedesk.desk.Displays.PATCH));
            e.syncMode();
            keys(d, "CHAN 5 AT FULL ENTER");
            expect("The part outputs the channel's level", Byte.toUnsignedInt(e.dmx()[449]) == 255);
            keys(d, "SNEAK 0 ENTER");
            e.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.PATCH);
            e.syncMode();
            keys(d, "CHAN 5 PART 2 AT ENTER");
            expect("Part removed", !e.chParts.containsKey(4));
            e.displays.close(0, e.displays.tabs.get(0).indexOf(dev.tonyd365.stagedesk.desk.Displays.PATCH));
            e.syncMode();
            // ---- Eos audit 2, batch 1 ----
            final int xPAN = dev.tonyd365.stagedesk.desk.DeskEngine.PAN, xTILT = dev.tonyd365.stagedesk.desk.DeskEngine.TILT,
                    xRED = dev.tonyd365.stagedesk.desk.DeskEngine.RED, xINT = dev.tonyd365.stagedesk.desk.DeskEngine.INT;
            e.useList(1);
            e.tokens.clear();
            // Copy To: the destination type is the word after Copy To
            keys(d, "CHAN 3 0 1 THRU 3 0 3 AT 4 0 ENTER");
            keys(d, "CHAN 3 0 1 THRU 3 0 3 REC GROUP 8 8 ENTER");
            expect("Record ends with no channel selection", e.selection.length == 0);
            keys(d, "GROUP 8 8 COPY PRESET 6 ENTER");
            expect("Group 88 Copy To Preset 6 stores the channels in the preset, not a group", e.palettes.get("PRESET").containsKey(6)
                    && e.palettes.get("PRESET").get(6)[300 * (dev.tonyd365.stagedesk.desk.DeskEngine.NP + 1)] == 40 && !e.groups.containsKey(6));
            keys(d, "CHAN 3 0 1 THRU 3 0 2 COPY CP 7 ENTER");
            expect("Channels Copy To CP 7 record them there", e.palettes.get("CP").containsKey(7));
            keys(d, "GROUP 8 8 COPY COPY 7 7 ENTER");
            expect("Copy To Copy To is Move To", e.groups.containsKey(77) && !e.groups.containsKey(88));
            keys(d, "CUE 1 COPY GROUP 5 ENTER");
            expect("Cue Copy To Group is an error", e.message.startsWith("Error: can't copy Cue to Group"));
            keys(d, "CP 7 COPY PRESET 5 ENTER");
            expect("Palette Copy To another kind is allowed (Eos)", e.palettes.get("PRESET").containsKey(5));
            // tab bar: every tab and the "+" stay on the monitor; names as Eos
            expect("Six tabs and the + fit the monitor", DeskLayout.TAB_X0 + 6 * DeskLayout.tabW(6) + DeskLayout.PLUS_W <= 46.0
                    && DeskLayout.tabW(2) == DeskLayout.TAB_W);
            e.blind = false;
            boolean keepTable = e.tableView;
            e.tableView = false;
            expect("Tab names as Eos", dev.tonyd365.stagedesk.desk.Displays.tabLabel(e, 1).equals("Live Summary")
                    && dev.tonyd365.stagedesk.desk.Displays.tabLabel(e, 2).equals("Playback Status Display")
                    && dev.tonyd365.stagedesk.desk.Displays.tabLabel(e, 16).equals("Cue List")
                    && dev.tonyd365.stagedesk.desk.Displays.tabLabel(e, 28).equals("Virtual Faders")
                    && dev.tonyd365.stagedesk.desk.Displays.tabLabel(e, 33).equals("Color Path")
                    && dev.tonyd365.stagedesk.desk.Displays.tabLabel(e, 100).equals("User Manual"));
            e.tableView = true;
            expect("Tab 1 follows the table view", dev.tonyd365.stagedesk.desk.Displays.tabLabel(e, 1).equals("Live Table"));
            e.tableView = keepTable;
            // target status bar
            var stc = new dev.tonyd365.stagedesk.desk.DeskEngine.Cue();
            stc.up = 30;
            stc.down = 50;
            stc.delay = 20;
            stc.label = "Hello";
            expect("Status bar: Dur is the total time, Focus / Mv / Label filled", DisplayRenderer.statusValue(e, stc, "Dur").equals("7")
                    && DisplayRenderer.statusValue(e, stc, "Focus").equals("3") && DisplayRenderer.statusValue(e, stc, "Mv").equals("0")
                    && DisplayRenderer.statusValue(e, stc, "Label").equals("Hello"));
            // Clear deselects
            keys(d, "CHAN 3 0 5 ENTER");
            expect("A selection", e.selection.length == 1);
            keys(d, "CLR");
            expect("Clear on a terminated line deselects", e.selection.length == 0);
            // selecting another list does not move the master
            keys(d, "CHAN 3 0 6 AT 5 0 ENTER");
            keys(d, "REC CUE 9 SLASH 1 ENTER");
            int curBefore = e.current;
            expect("Record Cue 9/1: the master keeps list 1", e.list == 1 && e.current == curBefore && e.lists.get(9).containsKey(1000));
            keys(d, "CUE 9 SLASH 1 ENTER");
            expect("Cue 9/1 Enter shows list 9 and selects its cue only", e.list == 1 && e.current == curBefore && e.viewList() == 9 && e.selCue == 1000);
            e.useList(1);
            expect("The view follows the master again", e.viewList() == 1);
            keys(d, "SNEAK 0 ENTER");
            // Back on the first cue fades to Cue Out
            e.useList(11);
            keys(d, "CHAN 3 0 7 AT FULL ENTER");
            keys(d, "REC CUE 1 TIME 0 ENTER");
            keys(d, "SNEAK 0 ENTER");
            keys(d, "GOTOCUE 1 TIME ENTER");
            for (int k = 0; k < 5; k++) {
                e.tick();
            }
            expect("Cue 1 is up", e.current == 1000 && Math.round(e.play[306]) == 100);
            keys(d, "BACK");
            for (int k = 0; k < 40; k++) {
                e.tick();
            }
            expect("Back on the first cue: Cue Out", e.current == -1 && Math.round(e.play[306]) == 0 && e.message.contains("Cue Out"));
            // Intensity Block flag, saved
            keys(d, "CUE 1 IBLOCK ENTER");
            expect("Cue 1 Intensity Block", e.cues.get(1000).iblock);
            var saved = new net.minecraft.nbt.CompoundTag();
            e.save(saved, true);
            var e2 = new dev.tonyd365.stagedesk.desk.DeskEngine();
            e2.load(saved);
            expect("Intensity Block is saved", e2.lists.get(11).get(1000).iblock);
            keys(d, "CUE 1 IBLOCK ENTER");
            expect("Intensity Block again removes it", !e.cues.get(1000).iblock);
            e.useList(1);
            // double presses
            e.tokens.clear();
            keys(d, "REC REC");
            expect("Record Record = Record Only", e.tokens.equals(java.util.List.of("RECONLY")));
            e.tokens.clear();
            keys(d, "COPY COPY");
            expect("Copy To Copy To = Move To", e.tokens.equals(java.util.List.of("MOVE")));
            e.tokens.clear();
            keys(d, "RECALL RECALL");
            expect("Recall From Recall From = Recall From Cue", e.tokens.equals(java.util.List.of("RECALL", "CUE")));
            e.tokens.clear();
            // Shift map
            keys(d, "SHIFT DELAY");
            expect("Shift Delay = Follow", e.tokens.equals(java.util.List.of("FOLLOW")));
            keys(d, "SHIFT DELAY");
            expect("Shift Delay twice = Hang", e.tokens.equals(java.util.List.of("HANG")));
            e.tokens.clear();
            keys(d, "SHIFT BLOCK");
            expect("Shift Block = Intensity Block", e.tokens.equals(java.util.List.of("IBLOCK")));
            e.tokens.clear();
            keys(d, "CHAN 3 0 9 AT 5 0 ENTER");
            keys(d, "SHIFT SNEAK");
            expect("Shift Sneak makes manual data unmanual (value stays)", e.prog[308] == -1 && Math.round(e.play[308]) == 50);
            e.play[308] = 0;
            keys(d, "CHAN 3 1 0 ENTER");
            keys(d, "SHIFT HILITE");
            expect("Shift Highlight: highlight with the selection, no Enter", e.highlight && e.tokens.isEmpty());
            keys(d, "SHIFT HILITE");
            expect("Shift Highlight again leaves it", !e.highlight);
            keys(d, "CHAN 3 1 1 SHIFT FULL");
            expect("Shift Full: full, Flash", e.prog[310] == 100 && e.message.equals("Flash"));
            keys(d, "SNEAK 0 ENTER");
            // +% / -% on typed channels
            keys(d, "CHAN 3 1 2 AT 5 0 ENTER");
            keys(d, "CHAN 3 1 2 PLUSP");
            expect("1 +% selects and raises by the Plus % step", e.prog[311] == 60 && e.tokens.isEmpty());
            e.setupTap("minusPct");
            keys(d, "CHAN 3 1 2 MINUSP");
            expect("Minus % reads Setup (15)", e.prog[311] == 45);
            e.resetSetup();
            // Home is a command
            e.prog[313] = 70;
            e.progP[313][xPAN] = 10;
            e.progP[313][xRED] = 3;
            keys(d, "CHAN 3 1 4 HOME");
            expect("Home waits for Enter", e.progP[313][xPAN] == 10);
            keys(d, "ENTER");
            expect("Chan Home Enter: parameters home, intensity untouched", e.progP[313][xPAN] == dev.tonyd365.stagedesk.desk.DeskEngine.HOME[xPAN] && e.prog[313] == 70);
            e.progP[313][xPAN] = 10;
            keys(d, "CHAN 3 1 4 CP HOME ENTER");
            expect("Chan Color Home homes only the colour", e.progP[313][xRED] == dev.tonyd365.stagedesk.desk.DeskEngine.HOME[xRED] && e.progP[313][xPAN] == 10);
            keys(d, "SNEAK 0 ENTER");
            // Sneak Sneak ends itself
            keys(d, "CHAN 3 1 5 AT 6 0 ENTER");
            keys(d, "SNEAK SNEAK");
            expect("Sneak Sneak is self-terminating", e.tokens.isEmpty() && e.message.contains("Sneak"));
            for (int k = 0; k < 120; k++) {
                e.tick();
            }
            // Address: DMX value 0-255, universe, Full
            keys(d, "ADDRESS 4 5 0 AT 2 3 0 ENTER");
            expect("Address 450 At 230 is a DMX value", e.addrLive.get(450) == 230 && Byte.toUnsignedInt(e.dmx()[449]) == 230);
            keys(d, "ADDRESS 4 5 1 FULL ENTER");
            expect("Address 451 Full = 255", Byte.toUnsignedInt(e.dmx()[450]) == 255);
            keys(d, "ADDRESS 9 SLASH 1 AT 5 ENTER");
            expect("Address in another universe is valid", !e.message.startsWith("Error") && e.addrLive.containsKey(dev.tonyd365.stagedesk.desk.DeskEngine.absAddr(9, 1)));
            keys(d, "ADDRESS 1 SLASH 4 5 2 AT 1 0 0 ENTER");
            expect("Address 1/452 At 100", Byte.toUnsignedInt(e.dmx()[451]) == 100);
            e.addrLive.clear();
            // Release is a Blind function; no Lowlight key
            keys(d, "REL");
            expect("Release in Live waits for a fader's Load", e.message.startsWith("Release: press a fader's Load") && e.loadMod.equals("REL"));
            keys(d, "REL");
            expect("No Release or Lowlight softkey in Live", java.util.Arrays.stream(DeskLayout.pages(e)).flatMap(java.util.Arrays::stream)
                    .noneMatch(k -> k.equals("REL") || k.equals("LOWLT")));
            e.useList(12);
            keys(d, "CHAN 3 1 6 AT FULL ENTER");
            keys(d, "REC CUE 1 ENTER");
            keys(d, "SNEAK 0 ENTER");
            keys(d, "BLIND");
            keys(d, "CHAN 3 1 6 ENTER");
            expect("Blind: the cue holds chan 316", e.blindHas(315, xINT));
            keys(d, "REL");
            expect("Blind {Release} takes the channel's data out of the cue", !e.blindHas(315, xINT));
            keys(d, "LIVE");
            e.useList(1);
            // Highlight level, Lowlight preset
            keys(d, "CHAN 3 1 7 ENTER");
            keys(d, "HILITE AT 5 0 ENTER");
            expect("Highlight At 50: a temporary highlight level", e.highlight && Math.round(e.output(316)) == 50);
            keys(d, "HILITE ENTER");
            expect("Highlight Enter leaves it", !e.highlight && e.hiTemp == -1);
            keys(d, "HILITE ENTER");
            expect("Highlight Enter enters it", e.highlight);
            e.highlightRemDim = 20;
            e.prog[0] = 80;
            expect("Highlight Rem Dim (Setup): a channel not selected drops to it", Math.round(e.output(0)) == 20);
            e.highlightRemDim = -1;
            e.prog[0] = -1;
            keys(d, "HILITE");
            expect("[Highlight] alone leaves Highlight, no Enter (Eos)", !e.highlight);
            keys(d, "CHAN 3 2 0 THRU 3 2 2 ENTER");
            keys(d, "NEXT");
            e.tokens.clear();
            keys(d, "HILITE ENTER");
            expect("Highlight in a Next walk, no Lowlight Preset: the rest of the list is left alone", Math.round(e.output(319)) == 100 && Math.round(e.output(320)) == 0 && e.lowlightLevel == -1);
            e.lowlightLevel = 15;
            e.setupTap("lowlightLevel");
            expect("Lowlight Preset is a Setup value: the list sits at it", Math.round(e.output(320)) == e.lowlightLevel && e.lowlightLevel == 20);
            keys(d, "HILITE ENTER");
            e.resetSetup();
            keys(d, "CLR");
            // Data: once = until the next key
            keys(d, "DATA");
            expect("Data once shows data", e.dataShown());
            keys(d, "CLR");
            expect("The next key ends Data", !e.dataShown());
            // a collapsed category keeps a summary column
            var xft = dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY.stream().filter(f -> f.has(xRED)).findFirst().get();
            int[] xcols = DeskLayout.tableParams(xft, 2);
            expect("Collapsed Color keeps one summary column", java.util.Arrays.stream(xcols).filter(q -> q == DeskLayout.SUM - 1).count() == 1
                    && java.util.Arrays.stream(xcols).noneMatch(q -> q == xRED));
            // Delete Chan, Unpatch
            e.type[324] = 1;
            e.labels.put("CHAN 325", "Spot");
            keys(d, "CHAN 3 2 5 AT 5 0 ENTER");
            keys(d, "CHAN 3 2 5 REC GROUP 9 9 ENTER");
            keys(d, "DEL CHAN 3 2 5 ENTER");
            expect("Delete Chan 325 waits for a second Enter", e.patch[324] == 325);
            keys(d, "ENTER");
            expect("Delete Chan 325: unpatched, type and label reset, out of the group", e.patch[324] == 0 && e.type[324] == 0
                    && !e.labels.containsKey("CHAN 325") && !e.groups.get(99).equals(new int[] {324}) && e.groups.get(99).length == 0);
            e.patch[324] = 325;
            e.patch[325] = 326;
            e.type[325] = 2;
            e.softPage = 0;
            keys(d, "PATCH");
            expect("Patch mode", e.patchMode);
            expect("Patch softkeys: Proportion, Curve, GM Exempt ...", DeskLayout.softkeys(e)[0].equals("PROPORTION"));
            keys(d, "3 2 6 UNPATCH ENTER ENTER");
            expect("Unpatch Enter Enter resets patch and type", e.patch[325] == 0 && e.type[325] == 0);
            // patch attributes
            e.patch[327] = 328;
            e.type[327] = 0;
            keys(d, "3 2 8 PROPORTION 1 2 5 ENTER");
            expect("Proportion 125", e.proportion[327] == 125);
            keys(d, "3 2 8 CURVE 2 ENTER");
            expect("Curve 2", e.curve[327] == 2);
            keys(d, "3 2 8 CURVE ENTER");
            expect("Curve removed", e.curve[327] == 0);
            e.prog[327] = 80;
            expect("Proportion 125 of 80 % is full", Byte.toUnsignedInt(e.dmx()[327]) == 255);
            keys(d, "3 2 8 PROPORTION 5 0 ENTER");
            expect("Proportion 50", Byte.toUnsignedInt(e.dmx()[327]) == 102);
            keys(d, "3 2 8 PROPORTION ENTER");
            e.grandMaster = 50;
            expect("Grand Master halves it", Byte.toUnsignedInt(e.dmx()[327]) == 102);
            keys(d, "3 2 8 GMEXEMPT ENTER");
            expect("GM Exempt ignores the Grand Master", e.gmExempt[327] && Byte.toUnsignedInt(e.dmx()[327]) == 204);
            e.grandMaster = 100;
            keys(d, "3 2 8 GMEXEMPT ENTER");
            keys(d, "3 2 8 LDFLAGS ENTER");
            expect("LD Flags stored", e.ldFlags[327] && e.attrTags(327).contains("LD"));
            keys(d, "3 2 8 LDFLAGS ENTER");
            e.prog[327] = -1;
            int xp = -1;
            for (int i = 0; i < dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY.size(); i++) {
                var f = dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY.get(i);
                if (f.has(xPAN) && f.has(xTILT) && xp < 0) {
                    xp = i;
                }
            }
            int panSlot = 0;
            while (dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY.get(xp).slots()[panSlot] != xPAN) {
                panSlot++;
            }
            int tiltSlot = 0;
            while (dev.tonyd365.stagedesk.desk.DeskEngine.LIBRARY.get(xp).slots()[tiltSlot] != xTILT) {
                tiltSlot++;
            }
            e.type[329] = xp;
            e.patch[329] = 1;
            e.progP[329][xPAN] = 20;
            e.progP[329][xTILT] = 70;
            expect("Pan and tilt as set", Byte.toUnsignedInt(e.dmx()[panSlot]) == Math.round(20 * 255 / 100F));
            keys(d, "3 3 0 INVPAN ENTER");
            expect("Invert Pan", Byte.toUnsignedInt(e.dmx()[panSlot]) == Math.round(80 * 255 / 100F));
            keys(d, "3 3 0 INVPAN ENTER");
            keys(d, "3 3 0 SWAPPT ENTER");
            expect("Swap P/T", Byte.toUnsignedInt(e.dmx()[panSlot]) == Math.round(70 * 255 / 100F) && Byte.toUnsignedInt(e.dmx()[tiltSlot]) == Math.round(20 * 255 / 100F));
            keys(d, "3 3 0 SWAPPT ENTER");
            keys(d, "3 3 0 INVTILT ENTER");
            expect("Invert Tilt", Byte.toUnsignedInt(e.dmx()[tiltSlot]) == Math.round(30 * 255 / 100F));
            keys(d, "3 3 0 INVTILT ENTER");
            e.type[329] = 0;
            e.patch[329] = 330;
            e.progP[329][xPAN] = -1;
            e.progP[329][xTILT] = -1;
            // Delete 3 in Patch deletes the channel
            e.patch[330] = 331;
            keys(d, "DEL 3 3 1 ENTER ENTER");
            expect("Patch: Delete 331 Enter Enter", e.patch[330] == 0);
            e.patch[330] = 331;
            keys(d, "PATCH");
            expect("Patch mode off", !e.patchMode);
            // Delete forms
            e.groups.put(41, new int[] {1});
            e.groups.put(42, new int[] {2});
            keys(d, "DEL GROUP 4 1 PLUS GROUP 4 2 ENTER ENTER");
            expect("Delete Group 41 + Group 42", !e.groups.containsKey(41) && !e.groups.containsKey(42));
            e.groups.put(51, new int[] {1});
            e.groups.put(53, new int[] {2});
            keys(d, "DEL GROUP 5 1 THRU 5 3 ENTER ENTER");
            expect("Delete Group 51 Thru 53", !e.groups.containsKey(51) && !e.groups.containsKey(53));
            for (int n : new int[] {61, 62, 63}) {
                int[] pv = new int[dev.tonyd365.stagedesk.desk.DeskEngine.CHANNELS * (dev.tonyd365.stagedesk.desk.DeskEngine.NP + 1)];
                java.util.Arrays.fill(pv, -1);
                e.palettes.get("CP").put(n, pv);
            }
            keys(d, "DEL CP 6 1 THRU 6 3 ENTER ENTER");
            expect("Delete CP 61 Thru 63", !e.palettes.get("CP").containsKey(61) && !e.palettes.get("CP").containsKey(63));
            e.subContent[69][1] = 50;
            e.sp(69)[5] = 30;
            e.subUp[69] = 5;
            e.labels.put("SUB 70", "Warm");
            keys(d, "DEL SUB 7 0 ENTER ENTER");
            expect("Delete Sub 70 clears contents, params, label and timing", e.subContent[69][1] == 0 && e.sp(69)[5] == -1
                    && e.subUp[69] == 0 && !e.labels.containsKey("SUB 70"));
            e.macros.put(77, new java.util.ArrayList<>(java.util.List.of("1")));
            keys(d, "DEL MACRO 7 7 ENTER ENTER");
            expect("Delete Macro 77", !e.macros.containsKey(77));
            e.fx.effects.put(77, e.fx.effects.firstEntry().getValue());
            keys(d, "DEL EFFECT 7 7 ENTER ENTER");
            expect("Delete Effect 77", !e.fx.effects.containsKey(77));
            e.snapshots.put(77, new net.minecraft.nbt.CompoundTag());
            keys(d, "DEL SNAPSHOT 7 7 ENTER ENTER");
            expect("Delete Snapshot 77", !e.snapshots.containsKey(77));
            // Setup: Level, Delete Confirm, Record Confirm, Reset
            e.setupTap("levelKey");
            keys(d, "CHAN 3 3 2 LEVEL");
            expect("Level reads Setup (90)", e.prog[331] == 90);
            e.deleteConfirm = false;
            e.groups.put(43, new int[] {3});
            keys(d, "DEL GROUP 4 3 ENTER");
            expect("Delete Confirm off: no second Enter", !e.groups.containsKey(43));
            e.recordConfirm = false;
            keys(d, "CHAN 3 3 2 REC GROUP 4 4 ENTER");
            keys(d, "CHAN 3 3 2 REC GROUP 4 4 ENTER");
            expect("Record Confirm off: overwrites at once", e.groups.containsKey(44) && !e.message.contains("exists"));
            e.cueTime = 50;
            e.autoMark = true;
            e.resetSetup();
            expect("Reset System setup values", e.cueTime == 30 && !e.autoMark && e.recordConfirm && e.deleteConfirm && e.levelKey == 80);
            keys(d, "SNEAK 0 ENTER");
            e.groups.remove(44);
            e.groups.remove(77);
            e.groups.remove(99);
            e.palettes.get("PRESET").remove(6);
            e.palettes.get("CP").remove(7);
            // Help text for every key on the deck
            java.util.Set<String> helpKeys = new java.util.TreeSet<>(DeskLayout.WORKING);
            for (DeskLayout.Key hk : DeskLayout.KEYS) {
                helpKeys.add(hk.key());
            }
            java.util.List<String> noHelp = new java.util.ArrayList<>();
            for (String hk : helpKeys) {
                e.tokens.clear();
                e.key("HELP");
                e.key(hk);
                if (e.aboutTargetLines().contains("No help text for this key yet.")) {
                    noHelp.add(hk);
                }
            }
            e.helpNext = false;
            e.aboutTarget = "";
            e.tokens.clear();
            e.displays.close(1, e.displays.active[1]);
            expect("Every key has a help text (" + noHelp + ")", noHelp.isEmpty());
            e.tokens.clear();
            // channel direct selects: additive, a second tap takes it out, a double press keeps only it
            keys(d, "1 THRU 5 ENTER");
            e.directChannel(5);
            expect("Direct select adds chan 6 to 1-5", e.selection.length == 6);
            e.forgetTap();
            e.directChannel(2);
            expect("Direct select on a selected channel takes it out", e.selection.length == 5 && !java.util.Arrays.stream(e.selection).anyMatch(c -> c == 2));
            e.directChannel(7);
            e.directChannel(7);
            expect("Double press: only that channel", e.selection.length == 1 && e.selection[0] == 7);
            e.tokens.clear();
            e.forgetTap();
            e.touchChannel(9);
            expect("Live tile tap adds to the selection", e.selection.length == 2);
            e.forgetTap();
            e.touchChannel(9);
            expect("Live tile tap again takes it out", e.selection.length == 1);
            e.tokens.clear();
            // Group List (Tab 17): create a group and put channels in it there, as on Eos
            e.tokens.clear();
            e.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.GROUPS);
            e.syncMode();
            keys(d, "GROUP 4 4 ENTER");
            keys(d, "7 1 THRU 7 4 ENTER");
            expect("Group List: Group 44 Enter, 71 Thru 74 Enter creates it", java.util.Arrays.equals(e.groups.get(44), new int[] {70, 71, 72, 73}));
            keys(d, "PLUS 3 9 ENTER");
            keys(d, "MINUS 7 2 ENTER");
            expect("Group List: + adds at the end, - removes", java.util.Arrays.equals(e.groups.get(44), new int[] {70, 72, 73, 38}));
            keys(d, "3 9 INSBEFORE 7 1 ENTER");
            expect("Group List: Insert Before", java.util.Arrays.equals(e.groups.get(44), new int[] {38, 70, 72, 73}));
            keys(d, "REORDER ENTER");
            expect("Group List: Reorder sorts", java.util.Arrays.equals(e.groups.get(44), new int[] {38, 70, 72, 73}) && e.selection.length >= 0);
            keys(d, "7 3 DEL ENTER");
            expect("Group List: n Delete takes it out", e.groups.get(44).length == 3);
            e.groups.remove(44);
            e.groupEdit = -1;
            e.displays.close(0, e.displays.active[0]);
            e.syncMode();
            expect("Leaving the Group List ends group editing", !e.groupMode);
            e.flexi = 0;
            keys(d, "FLEXI");
            expect("Flexi steps in Eos order: All then Patched", e.flexi == 1);
            keys(d, "FLEXI");
            expect("then Manual Channels", e.flexi == 2 && dev.tonyd365.stagedesk.desk.DeskEngine.FLEXI[2].equals("Manual Channels"));
            expect("Manual flexi keeps the selected channels in view", java.util.Arrays.stream(e.flexiChans()).anyMatch(x -> x == e.selection[0]));
            e.flexi = fl;
            var old = new net.minecraft.nbt.CompoundTag();
            byte[] p7 = new byte[dev.tonyd365.stagedesk.desk.DeskEngine.CHANNELS * 7];
            java.util.Arrays.fill(p7, (byte) -1);
            p7[7 + 6] = 40;
            old.putByteArray("progP", p7);
            dev.tonyd365.stagedesk.desk.DeskEngine.migrate(old, 7);
            byte[] pn = old.getByteArray("progP");
            int np = dev.tonyd365.stagedesk.desk.DeskEngine.NP;
            expect("Old shows keep their Gobo after the new parameters", pn.length == dev.tonyd365.stagedesk.desk.DeskEngine.CHANNELS * np && pn[np + 6] == 40 && pn[np + 7] == -1);
            e.selection = new int[0];
        }
        e.displays.close(1, e.displays.active[1]);
        // milestone 11: display interaction and the remaining displays
        e.tokens.clear();
        DeskBlock.apply(d, new DeskLayout.Hit("grid", 59, null, 0), level.getServer().getPlayerList().getPlayers().get(0));
        DeskBlock.apply(d, new DeskLayout.Hit("grid", 63, null, 0), level.getServer().getPlayerList().getPlayers().get(0));
        expect("Dragging over tiles selects 60 thru 64", e.selection.length == 5 && e.selection[0] == 59);
        for (var def : dev.tonyd365.stagedesk.desk.Displays.ALL) {
            if (!def.works()) {
                FAILS.add("display not built: " + def.name());
            }
        }
        expect("Every display in the browser works", dev.tonyd365.stagedesk.desk.Displays.ALL.stream().allMatch(dev.tonyd365.stagedesk.desk.Displays.Def::works));
        // remaining displays: per-desk user curve, Effect Channels, Fader Config assignment
        e.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.CURVES);
        DeskBlock.apply(d, new DeskLayout.Hit("drow", 1000 + dev.tonyd365.stagedesk.desk.DeskEngine.CURVES.length - 1, null, 19));
        expect("User curve point is per desk", e.userCurve[0] == 10 && new dev.tonyd365.stagedesk.desk.DeskEngine().userCurve[0] == 0);
        e.userCurve[0] = 0;
        e.tokens.clear();
        keys(d, "CHAN 3 THRU 4 ENTER");
        e.fx.start(1, new int[] {2, 3});
        e.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.FXCHANS);
        expect("Effect Channels lists both channels", e.fx.channelRows().size() == 2);
        DeskBlock.apply(d, new DeskLayout.Hit("drow", 1000, null, 2));
        expect("Effect Channels tap stops it on that channel", e.fx.channelRows().size() == 1 && e.fx.channelRows().get(0)[0] == 3);
        e.fx.stop(-1, null);
        e.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.FADERCFG);
        // the Load row of fader 10's card (Eos fader cards)
        DeskBlock.apply(d, new DeskLayout.Hit("fcfg", 9 * 10 + 3, null, 0));
        expect("Fader Config assigns the selection to fader 10", e.subContent[9][2] == 100 && e.subContent[9][3] == 100 && e.subContent[9][0] == 0);
        e.displays.close(1, e.displays.active[1]);
        e.displays.close(1, e.displays.active[1]);
        e.displays.close(1, e.displays.active[1]);
        expect("Every browser display has a drawn icon", dev.tonyd365.stagedesk.desk.Displays.ALL.stream()
                .allMatch(x -> DisplayRenderer.GLYPHS.containsKey(DisplayRenderer.GLYPH_OF.get(x.tab()))));
        // Layout Sheet edit, Pixel Map edit, user colour path
        e.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.SHEET);
        DeskLayout.Hit lh = DeskLayout.screen(DeskLayout.gx(1, 10), DeskLayout.SHEET_TOP + 1, e);
        expect("Layout Sheet title toggles edit", lh != null && lh.kind().equals("ledit"));
        DeskBlock.apply(d, lh);
        e.tokens.clear();
        keys(d, "CHAN 5 ENTER");
        DeskLayout.Hit mh = DeskLayout.screen(DeskLayout.gx(1, 1 + 0.5 * DeskLayout.SHEET_W), DeskLayout.SHEET_TOP - 0.5, e);
        expect("Edit mode tap is a Magic Sheet edit", mh != null && mh.kind().equals("msedit") && mh.index() == 0);
        DeskBlock.apply(d, mh);
        expect("Chan 5 moved to cell 1, chan 1 swapped out", e.sheetCell[4] == 0 && e.sheetCell[0] == 4);
        // Magic Sheet objects: place a group button and a text in the free rows, move it, use it in Live, delete it
        int free = DeskLayout.LAYOUT_CELLS + 1;
        e.groups.put(71, new int[] {9, 10});
        e.tokens.clear();
        keys(d, "GROUP 7 1");
        e.msEdit(free);
        expect("Magic Sheet: Group 71 placed", "GROUP 71".equals(e.msObj.get(free)));
        keys(d, "LABEL");
        e.msEdit(free + 1);
        for (String k : "FOH".split("")) {
            e.labelKey(k);
        }
        e.labelKey("ENTER");
        expect("Magic Sheet: text object", "TEXT FOH".equals(e.msObj.get(free + 1)));
        e.msEdit(free);
        e.msEdit(free + 2);
        expect("Magic Sheet: object picked up and moved", "GROUP 71".equals(e.msObj.get(free + 2)) && !e.msObj.containsKey(free));
        DeskBlock.apply(d, lh);
        e.tokens.clear();
        e.msTap(free + 2);
        expect("Magic Sheet: tapping Group 71 selects it, and it shows gold", e.selection.length == 2 && e.msState("GROUP 71") == 1);
        e.layoutEdit = true;
        keys(d, "DEL");
        e.msEdit(free + 2);
        expect("Magic Sheet: Delete removes the object", !e.msObj.containsKey(free + 2));
        e.msObj.remove(free + 1);
        e.groups.remove(71);
        e.layoutEdit = false;
        keys(d, "CHAN 5 ENTER");
        DeskLayout.Hit gh = DeskLayout.screen(DeskLayout.gx(1, 1 + 0.5 * DeskLayout.SHEET_W), DeskLayout.SHEET_TOP - 0.5, e);
        expect("Out of edit, cell 1 selects chan 5", gh != null && gh.kind().equals("grid") && gh.index() == 4);
        e.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.PIXPREVIEW);
        e.layoutEdit = true;
        DeskBlock.apply(d, DeskLayout.screen(DeskLayout.gx(1, 1 + 3.5 * DeskLayout.PIX_W), DeskLayout.SHEET_TOP - 0.5, e));
        expect("Pixel Map edit moves chan 5 to cell 4", e.pixCell[4] == 3 && e.pixCell[3] == 4);
        e.layoutEdit = false;
        e.cpPicked = new float[] {0, 100, 0};
        e.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.PATHS);
        DeskBlock.apply(d, new DeskLayout.Hit("drow", 1000 + 2, null, 32));
        expect("Path 2 via colour set from the picker", e.pathVia[0] == 0 && e.pathVia[1] == 100 && e.pathVia[2] == 0);
        for (int i = 0; i < 3; i++) {
            e.displays.close(1, e.displays.active[1]);
        }
        e.tokens.clear();
        keys(d, "CHAN 7 0 ENTER");
        e.displays.open(1, dev.tonyd365.stagedesk.desk.Displays.MLCTRL);
        DeskBlock.apply(d, new DeskLayout.Hit("drow", 1000 + 1, null, 2));
        expect("ML Controls: Center", e.progP[69][dev.tonyd365.stagedesk.desk.DeskEngine.PAN] == 50);
        e.displays.close(1, e.displays.active[1]);
        e.rtc.put(1000, (int) ((level.getDayTime() + 2) % 24000));
        for (int k = 0; k < 4; k++) {
            e.dayTime(level.getDayTime() + k);
        }
        expect("Show control fires cue 1 at its time", e.current == 1000);
        e.rtc.clear();
        keys(d, "SNEAK 0 ENTER");
        e.useList(1);
        expect("Back on list 1", e.list == 1 && e.cues.containsKey(1000));
        // scroll wheel and hover readout
        DeskBlock.scroll(d, new DeskLayout.Hit("fader", 2, null, 0), 1);
        expect("Scroll fader 3 up", e.subLevel[2] == 5);
        expect("Hover readout", "Fader 3: 5%".equals(DeskHud.describe(d, new DeskLayout.Hit("fader", 2, null, 0))));
        DeskBlock.scroll(d, new DeskLayout.Hit("fader", 2, null, 0), -1);
        // network dropdown, then a private network whose only member is offline keeps getting DMX
        ServerPlayer op = level.getServer().getPlayerList().getPlayers().get(0);
        d.toggleNetworks(op);
        expect("Network dropdown lists the player's network", d.netOpen && d.netIds.contains(d.networkId()));
        d.pickNetwork(d.netIds.indexOf(d.networkId()), op);
        expect("Network picked", !d.netOpen && !d.netName.isEmpty());
        // (Theatrical for 1.19.2 has no networks, so no private ones)
        //? if >=1.20 {
        var data = dev.imabad.theatrical.dmx.DMXNetworkData.getInstance(level.getServer().overworld());
        var priv = data.createNetwork("Offline rig", dev.imabad.theatrical.dmx.DMXNetworkMode.PRIVATE);
        priv.addMember(java.util.UUID.randomUUID(), dev.imabad.theatrical.dmx.DMXNetworkMemberRole.ADMIN);
        var oldNet = d.networkId();
        d.setNetworkId(priv.id());
        fixture(level).setNetworkId(priv.id());
        keys(d, "CHAN 1 AT 3 0 ENTER");
        d.serverTick();
        expect("Private network, member offline: fixture at 30%", Math.round(fixture(level).getIntensity()) == Math.round(30 * 255 / 100F));
        d.setNetworkId(oldNet);
        fixture(level).setNetworkId(oldNet);
        //?}
        keys(d, "SNEAK 0 ENTER");
        // a look for the screenshot
        d.engine.setSub(0, 70);
        d.engine.setSub(3, 40);
        d.engine.setSub(25, 55);
        d.engine.selection = new int[] {0};
        d.engine.displays.open(0, dev.tonyd365.stagedesk.desk.Displays.BROWSER);
        keys(d, "CHAN 1 THRU 1 0 AT");
        ServerPlayer sp = level.getServer().getPlayerList().getPlayers().get(0);
        sp.getAbilities().flying = true;
        sp.onUpdateAbilities();
        sp.teleportTo(level, -2.0, y + 1.6, -3.4, 0F, 30F);
    }

    // ---- per-channel fades, assert, effects through cues, mark, fader playbacks (a desk engine of its own) ----

    private static void fk(dev.tonyd365.stagedesk.desk.DeskEngine e, String seq) {
        for (String k : seq.split(" ")) {
            e.key(k);
        }
    }

    private static void ticks(dev.tonyd365.stagedesk.desk.DeskEngine e, int n) {
        for (int i = 0; i < n; i++) {
            e.tick();
        }
    }

    private static dev.tonyd365.stagedesk.desk.DeskEngine.Cue mk(java.util.TreeMap<Integer, dev.tonyd365.stagedesk.desk.DeskEngine.Cue> cs, int key,
            int up) {
        var c = new dev.tonyd365.stagedesk.desk.DeskEngine.Cue();
        c.up = c.down = up;
        c.delay = 0;
        cs.put(key, c);
        return c;
    }

    private static void lvl(dev.tonyd365.stagedesk.desk.DeskEngine.Cue c, int ch, int v) {
        c.levels[ch] = (byte) v;
        c.expl[ch] = true;
    }

    private static void fadeModelTests() {
        int PAN = dev.tonyd365.stagedesk.desk.DeskEngine.PAN;
        // 1. in sequence a Go moves only what the cue moves; the other fades run on in their own time
        var e = new dev.tonyd365.stagedesk.desk.DeskEngine();
        fk(e, "1 AT 5 0 ENTER REC CUE 1 TIME 0 ENTER");
        fk(e, "1 AT 1 0 0 ENTER REC CUE 2 TIME 1 0 ENTER");
        fk(e, "2 AT 1 0 0 ENTER REC CUE 3 TIME 2 ENTER");
        fk(e, "GOTOCUE 1 TIME 0 ENTER");
        e.go();
        ticks(e, 20);
        expect("Fade model: cue 2 (10 s) is a second in", Math.abs(e.play[0] - 55) < 1.5F && e.fading());
        e.go();
        ticks(e, 40);
        expect("Fade model: cue 3 (2 s) is done", Math.round(e.play[1]) == 100);
        expect("Fade model: chan 1 is not restarted by cue 3, it runs on in cue 2's time", Math.abs(e.play[0] - 65) < 1.5F && e.fading());
        ticks(e, 140);
        expect("Fade model: chan 1 arrives at the end of cue 2's own time", Math.round(e.play[0]) == 100 && !e.fading());
        // out of sequence every value that differs fades in the Go To Cue time
        fk(e, "GOTOCUE 1 TIME 4 ENTER");
        ticks(e, 80);
        expect("Fade model: out of sequence both channels go to cue 1's tracked values", Math.round(e.play[0]) == 50 && Math.round(e.play[1]) == 0);
        // a new move on a channel mid-fade redirects from where it is now
        fk(e, "GOTOCUE 2 TIME 0 ENTER");
        e.go(); // cue 3: chan 2 up in 2 s
        ticks(e, 20);
        float mid = e.play[1];
        fk(e, "GOTOCUE 1 TIME 2 ENTER");
        ticks(e, 1);
        log("redirect mid {} now {}", mid, e.play[1]);
        expect("Fade model: a redirect starts from the current value", mid > 40 && mid < 60 && e.play[1] <= mid && e.play[1] > mid - 12);
        ticks(e, 40);

        // 2. Assert: the asserted channels play as moves although their value does not change
        var a = new dev.tonyd365.stagedesk.desk.DeskEngine();
        fk(a, "1 AT 8 0 ENTER REC CUE 1 TIME 0 ENTER");
        fk(a, "2 AT 5 0 ENTER REC CUE 2 TIME 2 ENTER");
        fk(a, "CUE 2 ASSERT ENTER");
        fk(a, "GOTOCUE 1 TIME 0 ENTER");
        a.play[0] = 30; // drifted away from the cue (another source moved it)
        long before = a.masterMoved[0];
        a.go();
        expect("Assert: chan 1 is not in cue 2's moves but is asserted: it takes a new LTP stamp", a.masterMoved[0] > before);
        ticks(a, 45);
        expect("Assert: chan 1 fades back to its tracked value", Math.round(a.play[0]) == 80);
        var n = new dev.tonyd365.stagedesk.desk.DeskEngine();
        fk(n, "1 AT 8 0 ENTER REC CUE 1 TIME 0 ENTER");
        fk(n, "2 AT 5 0 ENTER REC CUE 2 TIME 2 ENTER");
        fk(n, "GOTOCUE 1 TIME 0 ENTER");
        n.play[0] = 30;
        n.go();
        ticks(n, 45);
        expect("No Assert: chan 1 stays where it is", Math.round(n.play[0]) == 30);

        // 3. effects track through cues
        var f = new dev.tonyd365.stagedesk.desk.DeskEngine();
        fk(f, "1 AT 5 0 ENTER 1 EFFECT 2 ENTER REC CUE 1 TIME 0 ENTER");
        expect("Effects: cue 1 stores the effect it records", f.cues.get(1000).fxRuns.size() == 1 && f.cues.get(1000).fxRuns.get(0)[0] == 2);
        fk(f, "2 AT 5 0 ENTER REC CUE 2 TIME 0 ENTER");
        expect("Effects: cue 2 does not store the effect again (it tracks)", f.cues.get(2000).fxRuns.isEmpty());
        fk(f, "3 AT 5 0 ENTER REC CUE 3 TIME 0 ENTER");
        fk(f, "4 AT 5 0 ENTER REC CUE 4 TIME 0 ENTER");
        fk(f, "CUE 3 STOPFX 2 ENTER");
        expect("Effects: Cue 3 Stop FX 2 adds a stop", f.cues.get(3000).stopFx.equals(java.util.List.of(2)) && !f.cues.get(3000).stopAllFx);
        fk(f, "CUE 3 STOPFX 2 ENTER");
        expect("Effects: again removes it", f.cues.get(3000).stopFx.isEmpty());
        fk(f, "CUE 3 STOPFX 2 ENTER CUE 4 STOPFX ENTER");
        expect("Effects: Cue 4 Stop FX stops all", f.cues.get(4000).stopAllFx && f.cues.get(3000).fxText().equals("STOP 2") && f.cues.get(4000).fxText().equals("STOP"));
        f.fx.stop(-1, null);
        f.fx.running.clear();
        f.fx.start(5, new int[] {20}); // a manual effect, never touched by cues
        fk(f, "GOTOCUE 1 TIME 0 ENTER");
        expect("Effects: Go To Cue 1 starts the cue's effect", f.fx.running.stream().anyMatch(r -> r.effect() == 2 && r.src() == 1));
        f.go();
        expect("Effects: Go to cue 2: it keeps running", f.fx.running.stream().anyMatch(r -> r.effect() == 2 && r.src() == 1));
        f.go();
        expect("Effects: cue 3 stops effect 2", f.fx.running.stream().noneMatch(r -> r.effect() == 2));
        fk(f, "GOTOCUE 2 TIME 0 ENTER");
        expect("Effects: Go To Cue 2 (out of sequence) starts it again", f.fx.running.stream().anyMatch(r -> r.effect() == 2));
        fk(f, "BACK");
        ticks(f, 10);
        expect("Effects: Back to cue 1 keeps it", f.current == 1000 && f.fx.running.stream().anyMatch(r -> r.effect() == 2));
        f.go();
        f.go();
        f.go();
        expect("Effects: cue 4 stops all cue effects", f.fx.running.stream().noneMatch(r -> r.src() == 1));
        expect("Effects: the manual effect keeps running", f.fx.running.stream().anyMatch(r -> r.effect() == 5 && r.src() == 0));
        fk(f, "GOTOCUE 1 TIME 0 ENTER");
        fk(f, "GOTOCUE OUT ENTER");
        expect("Effects: Go To Cue Out stops the cue effects", f.fx.running.stream().noneMatch(r -> r.src() == 1));
        fk(f, "GOTOCUE 1 TIME 0 ENTER");
        fk(f, "GOTOCUE 0 ENTER");
        expect("Effects: Go To Cue 0 stops them too", f.fx.running.stream().noneMatch(r -> r.src() == 1));
        fk(f, "GOTOCUE 1 TIME 0 ENTER");
        fk(f, "BACK");
        ticks(f, 60);
        expect("Effects: Back on the first cue is Cue Out and stops them", f.current == -1 && f.fx.running.stream().noneMatch(r -> r.src() == 1));
        // recording after the effect was stopped by hand stores a stop
        fk(f, "GOTOCUE 2 TIME 0 ENTER");
        fk(f, "STOPFX");
        fk(f, "5 AT 5 0 ENTER REC CUE 2 . 5 ENTER");
        expect("Effects: recording after Stop FX stores a stop", f.cues.get(2500).stopAllFx);
        fk(f, "GOTOCUE 1 TIME 0 ENTER");
        f.selection = new int[0];
        fk(f, "EFFECT 2 OUT ENTER");
        fk(f, "6 AT 5 0 ENTER REC CUE 1 . 5 ENTER");
        expect("Effects: recording after Effect 2 Out stores a stop of effect 2", f.cues.get(1500).stopFx.contains(2));
        var f2 = new dev.tonyd365.stagedesk.desk.DeskEngine();
        f2.lists.computeIfAbsent(1, k -> new java.util.TreeMap<>());
        var sv = new net.minecraft.nbt.CompoundTag();
        f.save(sv, true);
        f2.load(sv);
        expect("Effects: stops are saved", f2.cues.get(3000).stopFx.equals(java.util.List.of(2)) && f2.cues.get(4000).stopAllFx);

        // 4. Mark runs as a timed fade after the previous fade; AutoMark; the PSD flags
        var m = new dev.tonyd365.stagedesk.desk.DeskEngine();
        m.type[0] = 3;
        m.markTime = 40;
        var mc = m.cues;
        var c1 = mk(mc, 1000, 0);
        lvl(c1, 1, 100);
        var c2 = mk(mc, 2000, 30);
        lvl(c2, 0, 100);
        c2.explP[0 * dev.tonyd365.stagedesk.desk.DeskEngine.NP + PAN] = true;
        c2.params[0 * dev.tonyd365.stagedesk.desk.DeskEngine.NP + PAN] = 90;
        c2.mark = true;
        m.go();
        ticks(m, 3);
        expect("Mark: the dark channel's pan moves after cue 1, in the Mark Time (not at once)", m.playP[0][PAN] > 50 && m.playP[0][PAN] < 90 && m.play[0] == 0);
        ticks(m, 80);
        expect("Mark: pan has arrived after the Mark Time", Math.round(m.playP[0][PAN]) == 90);
        expect("Mark: cue 2 brings chan 1 up, so its pan move is not a dark move", !m.darkMoves(mc, 20));
        var m2 = new dev.tonyd365.stagedesk.desk.DeskEngine();
        m2.type[0] = 3;
        m2.autoMark = true;
        var d1 = mk(m2.cues, 1000, 0);
        lvl(d1, 1, 100);
        var d2 = mk(m2.cues, 2000, 30);
        lvl(d2, 0, 100);
        d2.explP[PAN] = true;
        d2.params[PAN] = 20;
        expect("AutoMark: cue 2 is auto-marked (comes up from 0 and changes pan)", m2.autoMarked(m2.cues, 2000));
        m2.go();
        ticks(m2, 70);
        expect("AutoMark: pan was pre-moved in cue 1's dark while chan 1 was out, in cue 2's time", m2.play[0] == 0 && Math.round(m2.playP[0][PAN]) == 20);
        var m3 = new dev.tonyd365.stagedesk.desk.DeskEngine();
        m3.type[0] = 3;
        var e1 = mk(m3.cues, 1000, 0);
        lvl(e1, 1, 100);
        var e2 = mk(m3.cues, 2000, 30);
        lvl(e2, 0, 0);
        e2.explP[PAN] = true;
        e2.params[PAN] = 20;
        expect("Dark move flag D: pan moves while chan 1 is at 0", m3.darkMoves(m3.cues, 2000));

        // 5. fader playbacks run cues with the full feature set
        var p = new dev.tonyd365.stagedesk.desk.DeskEngine();
        p.type[0] = 3;
        var pc = p.lists.computeIfAbsent(7, k -> new java.util.TreeMap<>());
        var q1 = mk(pc, 1000, 20);
        lvl(q1, 0, 100);
        q1.follow = 10;
        var q2 = mk(pc, 2000, 20);
        lvl(q2, 1, 100);
        var q3 = mk(pc, 3000, 20);
        lvl(q3, 2, 100);
        q3.linkKey = 3000;
        q3.loop = 2;
        p.loadFader(5, 7);
        var pb = p.fpb[5];
        p.setSub(5, 100);
        p.faderGo(5);
        ticks(p, 12);
        expect("Fader: the first cue runs", pb.current == 1000 && pb.play[0] > 20 && pb.play[0] < 100);
        ticks(p, 12);
        expect("Fader: follow 1 s goes to cue 2 by itself", pb.current == 2000);
        p.faderGo(5);
        expect("Fader: cue 3 loops on itself: pending is cue 3", pb.current == 3000 && pb.pending(p) == 3000);
        p.faderGo(5);
        p.faderGo(5);
        expect("Fader: the loop count runs out (3 passes)", pb.pending(p) == null || pb.pending(p) != 3000 && pb.current == 3000);
        // per-channel fades on a fader
        var r = new dev.tonyd365.stagedesk.desk.DeskEngine();
        var rc = r.lists.computeIfAbsent(7, k -> new java.util.TreeMap<>());
        var r1 = mk(rc, 1000, 0);
        lvl(r1, 2, 50);
        var r2 = mk(rc, 2000, 100);
        lvl(r2, 0, 100);
        var r3 = mk(rc, 3000, 20);
        lvl(r3, 1, 100);
        r3.rate = 200;
        r.loadFader(2, 7);
        var rb = r.fpb[2];
        r.faderGo(2);
        r.faderGo(2);
        ticks(r, 20);
        r.faderGo(2);
        ticks(r, 20);
        expect("Fader: rate 200 % runs cue 3 in half the time", Math.round(rb.play[1]) == 100);
        expect("Fader: cue 2's fade runs on in its own time (not restarted)", Math.abs(rb.play[0] - 20) < 1.5F && rb.fading());
        // back time
        r.backTime = 20;
        r.faderBack(2); // holds the running fade
        r.faderBack(2);
        ticks(r, 40);
        expect("Fader: Back takes the Back time (2 s), not the cue's", Math.round(rb.play[1]) == 0 && rb.current == 2000);
        // category times on a fader
        var t = new dev.tonyd365.stagedesk.desk.DeskEngine();
        t.type[0] = 3;
        var tc = t.lists.computeIfAbsent(7, k -> new java.util.TreeMap<>());
        var t1 = mk(tc, 1000, 10);
        lvl(t1, 0, 100);
        t1.explP[PAN] = true;
        t1.params[PAN] = 100;
        t1.ftime = 80;
        t.loadFader(0, 7);
        t.faderGo(0);
        ticks(t, 30);
        expect("Fader: focus time 8 s is longer than the intensity's", Math.round(t.fpb[0].play[0]) == 100 && t.fpb[0].playP[0][PAN] > 20
                && t.fpb[0].playP[0][PAN] < 100 && t.fpb[0].fading());
        // execute macro, effects, mark and assert on a fader
        var u = new dev.tonyd365.stagedesk.desk.DeskEngine();
        u.type[0] = 3;
        var uc = u.lists.computeIfAbsent(7, k -> new java.util.TreeMap<>());
        var u1 = mk(uc, 1000, 0);
        lvl(u1, 3, 100);
        u1.execMacro = 5;
        u1.fxRuns.add(new int[] {2, 30});
        var u2 = mk(uc, 2000, 20);
        lvl(u2, 0, 100);
        u2.explP[PAN] = true;
        u2.params[PAN] = 80;
        u2.mark = true;
        u2.stopFx.add(2);
        var u3 = mk(uc, 3000, 20);
        lvl(u3, 4, 100);
        u3.asserted = true;
        u.macros.put(5, new java.util.ArrayList<>(java.util.List.of("5", "AT", "4", "0", "ENTER")));
        u.loadFader(1, 7);
        u.faderGo(1);
        ticks(u, 2);
        expect("Fader: Execute macro runs", u.prog[4] == 40);
        expect("Fader: the cue's effect runs with the list as its source", u.fx.running.stream().anyMatch(x -> x.effect() == 2 && x.src() == 7));
        ticks(u, 100);
        expect("Fader: Mark pre-moves the dark channel's pan after cue 1", Math.round(u.fpb[1].playP[0][PAN]) == 80 && u.fpb[1].play[0] == 0);
        u.faderGo(1);
        expect("Fader: cue 2 stops effect 2", u.fx.running.stream().noneMatch(x -> x.effect() == 2));
        ticks(u, 60);
        u.fpb[1].play[3] = 20;
        long was = u.fpb[1].moved[3];
        u.faderGo(1);
        expect("Fader: Assert re-takes channel 4 as a move", u.fpb[1].moved[3] > was);
        ticks(u, 60);
        expect("Fader: Assert fades it back to its tracked value", Math.round(u.fpb[1].play[3]) == 100);
        for (int k = 0; k < 3; k++) {
            u.faderBack(1);
            ticks(u, 80);
        }
        expect("Fader: Back on the first cue is Cue Out", u.fpb[1].current == -1 && Math.round(u.fpb[1].play[3]) == 0);
        // saved mid-fade
        var w = new dev.tonyd365.stagedesk.desk.DeskEngine();
        fk(w, "1 AT 1 0 0 ENTER REC CUE 1 TIME 1 0 ENTER");
        fk(w, "GOTOCUE OUT ENTER");
        ticks(w, 110);
        fk(w, "GOTOCUE 1 ENTER");
        ticks(w, 40);
        var wt = new net.minecraft.nbt.CompoundTag();
        w.save(wt, true);
        var w2 = new dev.tonyd365.stagedesk.desk.DeskEngine();
        w2.load(wt);
        float at = w2.play[0];
        log("saved mid fade: {} -> {} fading {}", w.play[0], at, w2.fading());
        ticks(w2, 20);
        expect("Saving mid-fade keeps the running fades", w2.play[0] > at && w2.fading());
        ticks(w2, 200);
        expect("A loaded fade arrives", Math.round(w2.play[0]) == 100 && !w2.fading());
    }
}
