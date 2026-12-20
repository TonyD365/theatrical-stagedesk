package dev.tonyd365.stagedesk.client;

import dev.tonyd365.stagedesk.desk.SdxLayout;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.tonyd365.stagedesk.desk.DeskBlock;
import dev.tonyd365.stagedesk.desk.DeskBlockEntity;
import dev.tonyd365.stagedesk.desk.DeskEngine;
import dev.tonyd365.stagedesk.desk.DeskLayout;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;

import static dev.tonyd365.stagedesk.desk.DeskLayout.*;

/** Draws the whole SD-1 (all twelve blocks) from its front-left block. */
public class DeskRenderer implements BlockEntityRenderer<DeskBlockEntity> {

    private static final int FRAME = 0x2B2D31, PALM = 0x222427, PLATE = 0x8E9BAD, KEY = 0x2A2C30, KEY_NUM = 0x34373C;
    private static final int GLASS = 0x000000, FB = PanelDraw.FULL_BRIGHT;
    private static final int TXT = 0xFFE8ECF2, DIM = 0xFF7A808A, CYAN = 0xFF6FD3FF;

    @Override
    public boolean shouldRenderOffScreen(DeskBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    private static double cw(String s, double size, double u0, double u1) {
        return (u0 + u1) / 2 - PanelDraw.width(s, size) / 2;
    }

    @Override
    public void render(DeskBlockEntity be, float partial, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        // the deck and, tilted behind it, the displays
        if (!Culling.visible(be.getBlockPos(), (be.sdx() ? SdxLayout.REAL_W : REAL_W) / 16 + 5)) {
            return;
        }
        var cam = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double dist = cam.distanceTo(be.getBlockPos().getCenter());
        int tier = dist < 16 ? 0 : dist < 32 ? 1 : 2;
        long minute = be.getLevel() == null ? 0 : be.getLevel().getDayTime() / 17;
        java.util.List<Object> key = java.util.List.of(be.version, light, tier, minute, CommandTyping.word(be), be.engine.anySubHoming() ? System.currentTimeMillis() / 500 % 2 : 2);
        long t0 = System.nanoTime();
        if (!Baked.direct()) {
            Baked.draw(be, key, pose, buf, (p, out) -> part(be, p, out, light, tier, 1));
            if (tier < 2) {
                // the displays are drawn again at most ten times a second
                Shown s = SHOWN.computeIfAbsent(be, b -> new Shown());
                boolean typing = s.key != null && !key.get(4).equals(((java.util.List<?>) s.key).get(4));
                if (s.key == null || !key.equals(s.key) && (typing || System.currentTimeMillis() - s.at >= 100)) {
                    s.key = key;
                    s.at = System.currentTimeMillis();
                }
                Baked.draw(java.util.List.of(be, "displays"), s.key, pose, buf, (p, out) -> part(be, p, out, light, tier, 2));
            }
            RENDER_NS += System.nanoTime() - t0;
            RENDERS++;
            return;
        }
        MeshCache cache = CACHES.computeIfAbsent(be, b -> new MeshCache());
        if (!key.equals(cache.key)) {
            cache.clear();
            draw(be, new PoseStack(), cache, light, tier);
            cache.key = key;
        }
        cache.replay(pose, buf);
        RENDER_NS += System.nanoTime() - t0;
        RENDERS++;
    }

    /** Which part of the desk is being drawn: 0 all, 1 without what the displays show, 2 only that. */
    static int part;

    private void part(DeskBlockEntity be, PoseStack pose, MultiBufferSource buf, int light, int tier, int which) {
        part = which;
        PanelDraw.muted = which == 2;
        try {
            draw(be, pose, buf, light, tier);
        } finally {
            part = 0;
            PanelDraw.muted = false;
        }
    }

    private static final class Shown {
        Object key;
        long at;
    }

    private static final java.util.Map<DeskBlockEntity, Shown> SHOWN = new java.util.WeakHashMap<>();

    /** Time spent drawing desks (for the self-test's performance line). */
    static long RENDER_NS, RENDERS;

    /** Kept drawings per desk (dropped with the desk). */
    private static final java.util.Map<DeskBlockEntity, MeshCache> CACHES = new java.util.WeakHashMap<>();

    private void draw(DeskBlockEntity be, PoseStack pose, MultiBufferSource buf, int light, int tier) {
        draw(be, PanelDraw.begin(pose, buf, be.getBlockState().getValue(DeskBlock.FACING)), light, tier);
    }

    /** The desk's deck seen from above as shapes, for the web mirror (without the monitors). */
    /** Drawing the deck for the web mirror (it shows where a mismatched fader's level is, next to the cap). */
    private static boolean webDeck;

    static String record(DeskBlockEntity be) {
        PanelDraw.Rec rec = new PanelDraw.Rec(false, 0);
        webDeck = true;
        try {
            new DeskRenderer().draw(be, PanelDraw.recording(rec), FB, 2);
        } finally {
            webDeck = false;
        }
        return rec.json();
    }

    private void draw(DeskBlockEntity be, PanelDraw p, int light, int tier) {
        DeskEngine e = be.engine;
        if (be.sdx()) {
            SdxRenderer.draw(p, be, light, tier);
            p.end();
            return;
        }
        p.scale(DSCALE); // the deck is drawn in its own frame and scaled up to the full footprint
        // body: dark frame and palm rest, blue-grey top plate
        p.box(0, WIDTH, 0, 32, 0, DECK - 0.3, FRAME, light);
        p.box(0, WIDTH, 0, PALM_D, 0, DECK + 0.3, PALM, light);
        p.box(1.2, WIDTH - 1.2, PALM_D, 31, DECK - 0.3, DECK, PLATE, light);
        p.box(0, WIDTH, 31, 32, DECK - 0.3, DECK + 0.4, FRAME, light);
        p.box(0, 1.2, PALM_D, 32, DECK - 0.3, DECK + 0.4, FRAME, light);
        p.box(WIDTH - 1.2, WIDTH, PALM_D, 32, DECK - 0.3, DECK + 0.4, FRAME, light);
        p.topText("StageDesk SD-1", 70, 29.6, DECK, 1.7, 0xFF3A3F47);

        // 40 faders: track, cap, select button and bump button (with its LED) under each
        for (int i = 0; i < DeskEngine.FADERS; i++) {
            double c = faderU(i);
            int fch = e.faderChannel(i);
            // not motorised: the cap is where the hand left it, whatever the page or the level (a bump does not move it either)
            fader(p, c, trackD0(i), trackD0(i) + TRACK_LEN, e.faderPhys[i], 0x3A3D42, light);
            if (webDeck && e.faderMismatch(i) != 0) {
                // the web mirror only: a thin orange mark beside the track at the level the fader has to reach to pick up
                double d = trackD0(i) + TRACK_LEN * e.faderTarget(i) / 100.0;
                p.box(c + 0.25, c + 0.85, d - 0.12, d + 0.12, DECK, DECK + 0.2, 0xF07830, FB);
            }
            boolean loaded = false;
            for (byte b : e.subContent[Math.max(0, e.faderSub(i))]) {
                loaded |= b != 0;
            }
            p.box(c - BTN_W, c + BTN_W, selD0(i), selD0(i) + SEL_LEN, DECK, DECK + 0.4, KEY, light);
            p.box(c - BTN_W, c + BTN_W, bumpD0(i), bumpD0(i) + BUMP_LEN, DECK, DECK + 0.4, KEY, light);
            boolean homing = e.faderSub(i) >= 0 && e.subNeedsHoming(e.faderSub(i)) && System.currentTimeMillis() / 500 % 2 == 0;
            int led = (e.faderSub(i) >= 0 ? e.subBump[e.faderSub(i)] : fch >= 0 && e.chanFlash[fch]) || homing ? 0xFFF04A : loaded ? 0x9AA82A : 0x2A2C20;
            p.box(c - 0.2, c + 0.2, bumpD0(i) + BUMP_LEN - 0.7, bumpD0(i) + BUMP_LEN - 0.3, DECK + 0.4, DECK + 0.5, led, (e.faderSub(i) >= 0 ? e.subBump[e.faderSub(i)] : fch >= 0 && e.chanFlash[fch]) || homing || loaded ? FB : light);
        }

        // centre column: paging knob, Master button, fader pair, Stop, Go
        double cu = (C_U0 + C_U1) / 2;
        // fader selection wheel: four banks and their LEDs (1-40, 41-80, 81-120, Subs)
        p.box(cu - 0.9, cu + 0.9, KNOB_D - 0.9, KNOB_D + 0.9, DECK, DECK + 0.6, 0x1A1B1E, light);
        double lever = KNOB_D - 0.8 + (4 - e.faderMode) * 0.4;
        p.box(cu - 0.3, cu + 0.3, lever - 0.25, lever + 0.25, DECK + 0.6, DECK + 1.6, 0x3A3D42, light);
        for (int k = 0; k < 5; k++) {
            boolean on = 4 - k == e.faderMode;
            p.box(C_U1 - 0.6, C_U1 - 0.2, KNOB_D - 1.5 + k * 0.7, KNOB_D - 1.25 + k * 0.7, DECK, DECK + 0.1, on ? 0x40FF60 : 0x2A3A2A, on ? FB : light);
        }
        p.box(C_U0, C_U1, MASTER_D0, MASTER_D1, DECK, DECK + 0.45, KEY, light);
        p.topText("Load", cw("Load", 0.5, C_U0, C_U1), MASTER_D1 - 0.45, DECK + 0.45, 0.5, TXT);
        fader(p, A_U, MT_D0, MT_D1, e.master, 0x3A3D42, light);
        fader(p, B_U, MT_D0, MT_D1, e.masterB, 0x3A3D42, light);
        p.box(C_U0, C_U1, STOP_D0, STOP_D1, DECK, DECK + 0.45, KEY, light);
        p.box(cu - 0.35, cu + 0.35, STOP_D0 + 0.4, STOP_D1 - 0.4, DECK + 0.45, DECK + 0.5, 0xE8ECF2, light);
        p.box(C_U0, C_U1, GO_D0, GO_D1, DECK, DECK + 0.45, KEY, light);
        p.topText(">", cw(">", 0.9, C_U0, C_U1), GO_D1 - 0.3, DECK + 0.45, 0.9, e.fading() ? 0xFF6CFF8E : TXT);

        // keys (two-line names; short keys carry their name on the plate above)
        for (DeskLayout.Key k : KEYS) {
            boolean num = Character.isDigit(k.key().charAt(0)) || k.key().equals(".");
            boolean shortKey = SHORT.contains(k.key());
            p.box(k.u0(), k.u1(), k.d0(), k.d1(), DECK, DECK + (shortKey ? 0.3 : 0.45), num ? KEY_NUM : KEY, light);
            String[] lines = keyLabel(k.key()).split("\n");
            int stg = k.key().equals("STAGE") ? e.g4.stageLed() : 0;
            boolean on = k.key().equals("HILITE") && e.highlight || stg == 1 || stg == 2 && System.currentTimeMillis() / 500 % 2 == 0; // [Stage]: lit in Staging Mode, blinking with a buffer
            int color = on ? 0xFFFFD54A : TXT;
            if (shortKey) {
                p.topText(lines[0], cw(lines[0], 0.55, k.u0(), k.u1()), k.d1() + 0.85, DECK, 0.55, 0xFF20242A);
                continue;
            }
            int longest = 0;
            for (String l : lines) {
                longest = Math.max(longest, l.length());
            }
            double sz = longest > 7 ? 0.3 : longest > 5 ? 0.34 : longest > 3 ? 0.4 : longest > 1 ? 0.5 : 0.7;
            double mid = (k.d0() + k.d1()) / 2, lh = sz * 1.15;
            for (int i = 0; i < lines.length; i++) {
                double top = mid + lines.length * lh / 2 - i * lh;
                p.topText(lines[i], cw(lines[i], sz, k.u0(), k.u1()), top, DECK + 0.45, sz, color);
            }
        }

        // level wheel: a drum in a recessed well, its ribs follow the wheel
        p.box(WELL_U0, WELL_U1, WELL_D0, WELL_D1, DECK - 0.3, DECK + 0.32, 0x141518, light);
        p.box(WH_U0, WH_U1, WH_D0, WH_D1, DECK, DECK + 2.2, 0x26282C, light);
        double off = Math.floorMod(e.wheelPos, 4) * 0.3;
        for (double d = WH_D0 + 0.3 + off; d < WH_D1 - 0.3; d += 1.2) {
            p.box(WH_U0 - 0.05, WH_U1 + 0.05, d, d + 0.25, DECK + 2.2, DECK + 2.3, 0x4A4D52, light);
        }

        // DMX network dropdown, bottom right; its list opens upward over the deck
        p.box(NET_U0, NET_U1, NET_D0, NET_D1, DECK + 0.3, DECK + 0.6, 0x101114, light);
        String nn = "DMX: " + (be.netName.isEmpty() ? "none" : be.netName);
        p.topText(nn, NET_U0 + 0.5, NET_D1 - 1.0, DECK + 0.6, 0.8, 0xFFFFB070);
        p.topText(be.netOpen ? "^" : "v", NET_U1 - 1.4, NET_D1 - 1.0, DECK + 0.6, 0.8, TXT);
        if (be.netOpen) {
            for (int i = 0; i < be.netNames.size(); i++) {
                double d0 = netRowD0(i);
                p.box(NET_U0, NET_U1, d0, d0 + NET_ROW - 0.1, DECK + 1.6, DECK + 1.8, 0x1E2A3A, FB);
                p.topText(be.netNames.get(i), NET_U0 + 0.5, d0 + NET_ROW - 0.5, DECK + 1.8, 0.8, TXT);
            }
        }

        p.unscale();
        // monitors on stands behind the desk
        for (double[] m : new double[][] {{S1_U0, S1_U1}, {S2_U0, S2_U1}}) {
            double mu = (m[0] + m[1]) / 2;
            p.box(mu - 7, mu + 7, 37 + MON_D, 44 + MON_D, 0, 0.6, 0x111214, light);
            p.box(mu - 1.2, mu + 1.2, 40 + MON_D, 41.4 + MON_D, 0.6, 14, 0x111214, light);
        }
        // the two displays, tilted back toward the operator
        p.tilt(SCR_D0, SCR_H0, TILT_DEG);
        for (double[] s : new double[][] {{S1_U0, S1_U1}, {S2_U0, S2_U1}}) {
            p.box(s[0] - 0.6, s[1] + 0.6, 0, 1.0, GLASS_S0 - 0.8, SCR_LEN, 0x111214, light);
            p.box(s[0], s[1], -0.05, 0, GLASS_S0, GLASS_S1, GLASS, FB);
        }
        // what is on the monitors is only drawn near the desk, and its text only closer still
        if (tier < 2) {
            boolean muted = PanelDraw.muted;
            PanelDraw.muted = DeskRenderer.part == 1;
            PanelDraw.drawText = tier == 0;
            DisplayRenderer.draw(p, be, 0);
            DisplayRenderer.draw(p, be, 1);
            PanelDraw.drawText = true;
            PanelDraw.muted = muted;
        }
        p.untilt();
        p.end();
    }

    static void fader(PanelDraw p, double c, double t0, double t1, int level, int cap, int light) {
        p.box(c - 0.15, c + 0.15, t0, t1, DECK, DECK + 0.05, 0x101114, light);
        double d = t0 + (t1 - t0) * level / 100.0;
        p.box(c - 0.55, c + 0.55, d - 0.5, d + 0.5, DECK, DECK + 1.4, cap, light);
    }
}
