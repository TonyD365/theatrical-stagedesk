package dev.tonyd365.stagedesk.client;

import dev.tonyd365.stagedesk.StageDesk;
import dev.tonyd365.stagedesk.desk.DeskBlock;
import dev.tonyd365.stagedesk.desk.DeskBlockEntity;
import dev.tonyd365.stagedesk.desk.DeskEngine;
import dev.tonyd365.stagedesk.desk.DeskLayout;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/** The readout of the desk control under the crosshair, and the mouse wheel on it. */
public final class DeskHud {

    private DeskHud() {
    }

    private record Target(DeskBlockEntity be, DeskLayout.Hit hit) {
    }

    /**
     * The desk control under the crosshair. Walks the look ray itself (up to {@link DeskBlock#REACH}),
     * so the monitors behind the desk work beyond vanilla block reach, in any game mode.
     */
    @Nullable
    private static Target target() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.screen != null) {
            return null;
        }
        DeskBlockEntity be = deskInView(mc);
        if (be == null) {
            return null;
        }
        DeskLayout.Hit h = DeskBlock.hitFor(be, mc.player);
        return h == null || h.kind().equals("none") ? null : new Target(be, h);
    }

    @Nullable
    private static DeskBlockEntity deskInView(Minecraft mc) {
        var eye = mc.player.getEyePosition();
        var dir = mc.player.getViewVector(1F);
        // the first block on the look ray must be a desk (no reaching through walls), as the server checks
        BlockHitResult r = mc.level.clip(new net.minecraft.world.level.ClipContext(eye, eye.add(dir.scale(DeskBlock.REACH)),
                net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
        if (r.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        var state = mc.level.getBlockState(r.getBlockPos());
        if (!(state.getBlock() instanceof DeskBlock)) {
            return null;
        }
        return mc.level.getBlockEntity(DeskBlock.mainPos(state, r.getBlockPos())) instanceof DeskBlockEntity be ? be : null;
    }

    /** Right-click on a desk control (any distance up to the desk reach): sent to the server. */
    public static boolean use() {
        Target t = target();
        if (t == null) {
            return false;
        }
        Minecraft mc0 = Minecraft.getInstance();
        if (mc0.player.isShiftKeyDown() && onMonitor(t.be(), mc0)) {
            // Shift + right-click on a monitor: the screen view, with a free mouse pointer
            MonitorView.enter(t.be());
            return true;
        }
        FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buf.writeBlockPos(t.be().getBlockPos());
        // the view at the moment of the click (the server may not have the latest rotation yet)
        buf.writeFloat(Minecraft.getInstance().player.getYRot());
        buf.writeFloat(Minecraft.getInstance().player.getXRot());
        buf.writeByte(1);
        NetworkManager.sendToServer(StageDesk.CLICK, buf);
        Minecraft.getInstance().player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        return true;
    }

    /** Left click on a monitor, whatever is in the hand: a click on the screen (as a mouse's left button on Eos), never
     * breaking the block. True when it went to the desk. */
    public static boolean attack() {
        Target t = target();
        Minecraft mc = Minecraft.getInstance();
        if (t == null || !onMonitor(t.be(), mc)) {
            return false;
        }
        if (t.hit().kind().equals("cmdline")) {
            // a click on the command line box: type on it with the keyboard
            CommandTyping.start(t.be());
            mc.setScreen(new TypeScreen());
            return true;
        }
        FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buf.writeBlockPos(t.be().getBlockPos());
        buf.writeFloat(mc.player.getYRot());
        buf.writeFloat(mc.player.getXRot());
        buf.writeByte(0);
        NetworkManager.sendToServer(StageDesk.CLICK, buf);
        mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        return true;
    }

    /** Holding left on a monitor neither mines nor repeats. */
    public static boolean onMonitorNow() {
        Target t = target();
        return t != null && onMonitor(t.be(), Minecraft.getInstance());
    }

    /** Breaking the desk: only from the deck, and only after a second left click within a second of the first. */
    private static long breakArmedAt = -1;
    private static boolean breaking;

    /** Left click on the desk's deck: the first click only warns; true when this click may start breaking. */
    public static boolean mayBreak() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || deskInView(mc) == null) {
            return true;
        }
        long now = System.currentTimeMillis();
        if (breakArmedAt >= 0 && now - breakArmedAt <= 1000) {
            breakArmedAt = -1;
            breaking = true;
            return true;
        }
        breakArmedAt = now;
        breaking = false;
        mc.player.displayClientMessage(net.minecraft.network.chat.Component.translatable("stagedesk.break_confirm"), true);
        return false;
    }

    /** Holding left on the deck mines only after the confirming second click (and until the button is let go). */
    public static boolean holdMayBreak(boolean down) {
        Minecraft mc = Minecraft.getInstance();
        if (!down) {
            breaking = false;
            return true;
        }
        return mc.player == null || mc.level == null || deskInView(mc) == null || breaking;
    }

    /** Whether the crosshair is on the monitors' glass (not the deck). */
    private static boolean onMonitor(DeskBlockEntity be, Minecraft mc) {
        var f = be.getBlockState().getValue(DeskBlock.FACING);
        var main = be.getBlockPos();
        var eye = mc.player.getEyePosition().subtract(main.getX(), main.getY(), main.getZ());
        double[] o = DeskBlock.panelOf(f, eye, true), v = DeskBlock.panelOf(f, mc.player.getViewVector(1F), false);
        return DeskLayout.onGlass(o[0], o[1], o[2], v[0], v[1], v[2]);
    }

    /** Hits the mouse wheel turns. */
    public static boolean scrollable(DeskLayout.Hit h) {
        if ((h.flags() & dev.tonyd365.stagedesk.ui.Box.WHEEL) != 0) {
            return true; // a migrated tab says so in its box tree
        }
        return switch (h.kind()) {
            case "fader", "master", "rate", "wheel", "enc", "drow", "dlist", "dopen", "fswitch", "lmove", "xpage" -> true;
            // the Patch type picker and every ML Controls area scroll as well
            case "tpick", "tpscroll", "tpclose", "mlwheel", "mlrail", "mlhome", "mlbtn", "mlset", "mlslide", "mltool", "mlall", "mlfold", "mlact", "fcpage", "fcfg", "vfpage", "vfbank", "ciafile", "ciatree" -> true;
            case "grid" -> h.key() != null;
            default -> false;
        };
    }

    /** Middle mouse held on the desk (deck or monitors): the view zooms in; it eases back when released. */
    private static boolean zoomHeld;
    private static float zoom = 1F, prevZoom = 1F;

    private static int heldTicks;

    /** A held use / attack button on a control flagged DRAG (pads, sliders, encoders, faders): each tick a sample goes to the
     * server at the point now under the crosshair, so the value follows the crosshair instead of waiting for the next click. */
    public static boolean holdSample(boolean use) {
        Target t = target();
        if (t == null || (t.hit().flags() & dev.tonyd365.stagedesk.ui.Box.DRAG) == 0) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buf.writeBlockPos(t.be().getBlockPos());
        buf.writeFloat(mc.player.getYRot());
        buf.writeFloat(mc.player.getXRot());
        buf.writeByte(use ? 1 : 0);
        NetworkManager.sendToServer(StageDesk.CLICK, buf);
        return true;
    }

    private static float panPitch;

    /** A held button on a list or other area the wheel scrolls: moving the crosshair up or down drags it, one notch per 1.5 degrees. */
    private static void dragScroll(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        float d = mc.player.getXRot() - panPitch;
        while (Math.abs(d) >= 1.5F) {
            int dir = d > 0 ? 1 : -1;
            panPitch += dir * 1.5F;
            d -= dir * 1.5F;
            if (!scroll(mc.getWindow().getWindow(), dir)) {
                return;
            }
        }
    }

    public static void tick(Minecraft mc) {
        boolean useHeld = mc.options.keyUse.isDown(), atkHeld = mc.options.keyAttack.isDown();
        if ((useHeld || atkHeld) && mc.screen == null) {
            if (++heldTicks >= 2) { // the first tick is the click itself
                if (!holdSample(useHeld)) {
                    dragScroll(mc);
                }
            } else {
                panPitch = mc.player == null ? 0 : mc.player.getXRot();
            }
        } else {
            heldTicks = 0;
        }
        if (!mc.options.keyPickItem.isDown()) {
            zoomHeld = false;
        } else if (!zoomHeld && lookingAtMonitor(mc)) {
            zoomHeld = true;
        }
        prevZoom = zoom;
        zoom += ((zoomHeld ? 0.28F : 1F) - zoom) * 0.5F;
    }

    /** Field of view factor (1 = normal). */
    public static float zoomFactor(float partial) {
        return prevZoom + (zoom - prevZoom) * partial;
    }

    /** Middle click on a monitor zooms instead of picking the block. */
    public static boolean zooming() {
        return zoomHeld || lookingAtMonitor(Minecraft.getInstance());
    }

    private static boolean lookingAtMonitor(Minecraft mc) {
        return mc.screen == null && mc.player != null && mc.level != null && deskInView(mc) != null;
    }

    /** One wheel notch: sent to the server if a scrollable control is under the crosshair. */
    public static boolean scroll(long window, int dir) {
        Minecraft mc = Minecraft.getInstance();
        if (window != mc.getWindow().getWindow()) {
            return false;
        }
        Target t = target();
        if (t == null || !scrollable(t.hit())) {
            return false;
        }
        FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buf.writeBlockPos(t.be().getBlockPos());
        buf.writeByte(dir);
        NetworkManager.sendToServer(StageDesk.SCROLL, buf);
        if (t.hit().kind().equals("drow") || t.hit().kind().equals("dlist") || t.hit().kind().equals("dopen")) {
            // move the list on this screen at once; the server's copy follows and agrees
            dev.tonyd365.stagedesk.desk.DeskBlock.scroll(t.be(), t.hit(), dir);
            t.be().version++;
        }
        return true;
    }

    public static void render(GuiGraphics g, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) {
            return;
        }
        Target t = target();
        String text = t == null ? null : describe(t.be(), t.hit());
        if (text == null) {
            return;
        }
        int w = mc.font.width(text);
        int x = g.guiWidth() / 2 - w / 2, y = g.guiHeight() / 2 + 12;
        g.fill(x - 4, y - 3, x + w + 4, y + 11, 0xA0000000);
        g.drawString(mc.font, text, x, y, 0xFFE8B84A, false);
    }

    /** "Fader 3: 75%", "Level wheel: Chan 1-10 @ 50", "Key: Record"… */
    @Nullable
    public static String describe(DeskBlockEntity be, DeskLayout.Hit h) {
        DeskEngine e = be.engine;
        return switch (h.kind()) {
            case "fader" -> (e.faderChannel(h.index()) >= 0
                    ? "Fader " + (h.index() + 1) + " (Chan " + (e.faderChannel(h.index()) + 1) + "): " + e.chanFader[e.faderChannel(h.index())] + "%"
                    : "Fader " + (e.faderSub(h.index()) + 1) + ": " + e.subLevel[e.faderSub(h.index())] + "%")
                    + (e.faderMismatch(h.index()) == 0 ? "" : "  (fader at " + e.faderPhys[h.index()] + "%: "
                    + (e.faderMismatch(h.index()) > 0 ? "raise" : "lower") + " it to match)");
            case "fswitch" -> "Fader selection wheel: " + DeskEngine.FADER_MODES[e.faderMode];
            case "bump" -> e.faderSub(h.index()) >= 0 ? "Fader " + (e.faderSub(h.index()) + 1) + " bump" + (e.subBump[e.faderSub(h.index())] ? ": on" : "")
                    : "Chan " + (e.faderChannel(h.index()) + 1) + " flash";
            case "select" -> "Fader " + (h.index() + 1) + " select";
            case "master" -> "Master A (up): " + e.master + "%" + (e.manual ? "  manual" : "");
            case "rate" -> "Master B (down): " + e.masterB + "%" + (e.manual ? "  manual" : "");
            case "wheel" -> "Level wheel: " + selection(e);
            case "key" -> switch (h.key()) {
                case "GO" -> "Go";
                case "BACK" -> "Stop/Back";
                case "MASTERBTN" -> "Load";
                case "GM-", "GM+" -> "Grand Master: " + e.grandMaster + "%";
                case "BO" -> "Blackout: " + (e.blackout ? "on" : "off");
                default -> "Key: " + DeskLayout.keyLabel(h.key());
            };
            case "grid" -> h.index() < DeskEngine.CHANNELS ? "Chan " + (h.index() + 1) + ": " + Math.round(e.output(h.index())) : null;
            case "cue" -> "Cue " + DeskEngine.cueName(h.index());
            case "soft" -> "Softkey: " + DeskLayout.keyLabel(h.key());
            case "net" -> "DMX network: " + (be.netName.isEmpty() ? "none" : be.netName);
            case "dtab" -> "Tab: " + dev.tonyd365.stagedesk.desk.Displays.tabName(e.displays.tabs.get(h.index() / 32).get(h.index() % 32));
            case "dclose" -> "Close tab";
            case "encpage" -> "Encoder page: " + DeskEngine.ENC_PAGES[h.index()];
            case "enc" -> {
                int[] ps = e.encParams();
                if (h.index() >= ps.length) {
                    yield null;
                }
                int q = ps[h.index()];
                String v = e.selection.length == 0 ? "no channels selected"
                        : q == DeskEngine.INT ? Math.round(e.base(e.selection[0])) + "%" : Math.round(e.paramOut(e.selection[0], q)) + "%";
                yield (q == DeskEngine.INT ? "Intensity" : DeskEngine.PARAMS[q]) + ": " + v;
            }
            case "dplus" -> "Home: Workspace Layout Menu";
            case "qa" -> switch (h.index() % 10) {
                case 0 -> "Quick Access: pop-up Magic Sheet";
                case 1 -> "Quick Access: pop-up ML Controls";
                default -> "Quick Access: pop-up Snapshots";
            };
            case "dopen" -> dev.tonyd365.stagedesk.desk.Displays.def(h.index() % 1000).name() + " [Tab " + h.index() % 1000 + "]";
            case "dlist", "drow" -> "List (scroll to move)";
            case "netpick" -> h.index() < be.netNames.size() ? "Use network: " + be.netNames.get(h.index()) : null;
            default -> null;
        };
    }

    private static String selection(DeskEngine e) {
        int[] s = e.selection;
        if (s.length == 0) {
            return "no channels selected";
        }
        boolean run = s[s.length - 1] - s[0] == s.length - 1;
        String chans = s.length == 1 ? "Chan " + (s[0] + 1) : run ? "Chan " + (s[0] + 1) + "-" + (s[s.length - 1] + 1) : s.length + " chans";
        return chans + " @ " + Math.round(e.base(s[0]));
    }
}
