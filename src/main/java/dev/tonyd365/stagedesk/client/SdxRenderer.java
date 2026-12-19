package dev.tonyd365.stagedesk.client;

import dev.tonyd365.stagedesk.desk.DeskBlockEntity;
import dev.tonyd365.stagedesk.desk.DeskEngine;
import dev.tonyd365.stagedesk.desk.DeskLayout;
import dev.tonyd365.stagedesk.desk.SdxLayout;
import java.util.List;

import static dev.tonyd365.stagedesk.desk.SdxLayout.*;

/** Draws the SD-X: matte black body, target columns, playback modules, main column, keypad, encoders, display panel. */
final class SdxRenderer {

    private SdxRenderer() {
    }

    private static final int BODY = 0x141517, DECKC = 0x1B1C1F, LIP = 0x101113, KEY = 0x0F1012, KEY_NUM = 0x17181B, SCREEN = 0x05070A, WELL = 0x0B0C0E;
    private static final int RED = 0x8A1A1E, BLUE = 0x24508C, PURPLE = 0x4A2C8A;
    private static final int FB = PanelDraw.FULL_BRIGHT, TXT = 0xFFE8ECF2, DIM = 0xFF6A707A, CYAN = 0xFF6FD3FF, AMBER = 0xFFFFB070;
    private static final int[] WHEEL_GLOW = {0xFF8A4A, 0x6CFF9A};
    private static final int[] MINI_RING = {0x3A8AFF, 0x3AD0FF, 0x3AFFC0, 0x6AFF5A, 0xFFE04A, 0xFF8A3A, 0xFF4A6A, 0xC04AFF};

    private static double cw(String s, double size, double u0, double u1) {
        return (u0 + u1) / 2 - PanelDraw.width(s, size) / 2;
    }

    private static void label(PanelDraw p, String s, double u0, double u1, double d, double h, double size, int c) {
        p.topText(s, cw(s, size, u0, u1), d, h, size, c);
    }

    /** A key with up to two lines of legend. */
    private static void key(PanelDraw p, String text, double u0, double u1, double d0, double d1, int color, int light, boolean lit) {
        double dk = DECK;
        p.box(u0, u1, d0, d1, dk, dk + 0.45, color, lit ? FB : light);
        String[] lines = text.split("\n");
        int longest = 0;
        for (String l : lines) {
            longest = Math.max(longest, l.length());
        }
        double w = u1 - u0;
        double sz = Math.min(0.7, Math.min(w / Math.max(1, longest) / 0.62, (d1 - d0) / lines.length / 1.3)) * 0.9;
        double mid = (d0 + d1) / 2, lh = sz * 1.15;
        for (int i = 0; i < lines.length; i++) {
            p.topText(lines[i], cw(lines[i], sz, u0, u1), mid + lines.length * lh / 2 - i * lh, dk + 0.46, sz, TXT);
        }
    }

    static void draw(PanelDraw p, DeskBlockEntity be, int light, int tier) {
        DeskEngine e = be.engine;
        double dk = DECK;
        p.scale(DSCALE); // the deck is drawn in its own frame and scaled up to the full footprint
        // body: black shell, front lip, deck plate, raised back edge under the panel
        p.box(0, WIDTH, 0, 32, 0, dk - 0.3, BODY, light);
        p.box(0, WIDTH, 0, PALM_D, 0, dk + 0.2, LIP, light);
        p.box(0.8, WIDTH - 0.8, PALM_D, 31.2, dk - 0.3, dk, DECKC, light);
        p.box(0, WIDTH, 31.2, 32, dk - 0.3, dk + 0.8, BODY, light);
        p.box(0, 0.8, 0, 32, dk - 0.3, dk + 0.4, BODY, light);
        p.box(WIDTH - 0.8, WIDTH, 0, 32, dk - 0.3, dk + 0.4, BODY, light);
        // wrist rest in front of the keypad
        p.box(REST_U0, REST_U1, 0.6, REST_D1, dk - 0.3, dk + 0.5, 0x232428, light);
        p.topText("SD-X", 32.2, 29.4, dk, 0.9, 0xFF4A4F57);

        // target columns (three on the deck, one on the panel): arrows and ten lit keys
        int[] colColor = {RED, BLUE, PURPLE};
        for (int c = 0; c < TK_U0.length; c++) {
            targetColumn(p, e, be, c, TK_U0[c], colColor[c], light);
        }

        // two playback modules of five faders
        for (int m = 0; m < 2; m++) {
            double u0 = MOD_U0[m], u1 = u0 + MOD_W;
            p.box(u0, u1, FD_D0, FD_D1, dk, dk + 0.25, SCREEN, FB);
            for (int j = 0; j < 5; j++) {
                int i = m * 5 + j;
                double c = faderU(i);
                int f = engineFader(be.xPage, i), fch = e.faderChannel(f), sub = e.faderSub(f);
                int lvl = fch >= 0 ? (e.chanFlash[fch] ? 100 : e.chanFader[fch]) : sub >= 0 ? (e.subEff(sub)) : 0;
                // lit scroll wheel
                p.box(c - BTN_W, c + BTN_W, WHEEL_D0, WHEEL_D1, dk, dk + 0.8, 0x101010, light);
                p.box(c - BTN_W + 0.2, c + BTN_W - 0.2, WHEEL_D0 + 0.3, WHEEL_D1 - 0.3, dk + 0.8, dk + 0.85, WHEEL_GLOW[m], FB);
                // fader display column: what it holds and its level
                String what = fch >= 0 ? "Ch" + (fch + 1) : sub >= 0 ? "S" + (sub + 1) : "-";
                label(p, what, c - 1.35, c + 1.35, FD_D1 - 0.6, dk + 0.26, 0.42, CYAN);
                label(p, lvl + "%", c - 1.35, c + 1.35, FD_D1 - 1.5, dk + 0.26, 0.42, TXT);
                p.box(c - 0.5, c + 0.5, FD_D0 + 0.4, FD_D0 + 0.4 + 2.6 * lvl / 100.0, dk + 0.25, dk + 0.27, 0x2E6AB0, FB);
                boolean on = sub >= 0 ? e.subBump[sub] : fch >= 0 && e.chanFlash[fch];
                p.box(c - BTN_W, c + BTN_W, SEL_D0, SEL_D1, dk, dk + 0.4, KEY, light);
                DeskRenderer.fader(p, c, TRACK_D0, TRACK_D0 + TRACK_LEN, lvl, 0x2A2C30, light);
                p.box(c - BTN_W, c + BTN_W, BUMP_D0, BUMP_D1, dk, dk + 0.4, on ? 0x6A5A10 : KEY, on ? FB : light);
                p.box(c - BTN_W, c + BTN_W, OFF_D0, OFF_D1, dk, dk + 0.4, KEY, light);
            }
            String head = m == 0 ? "Page " + (be.xPage + 1) : DeskEngine.FADER_MODES[e.faderMode];
            label(p, head, u0, u1, FD_D0 + 0.9, dk + 0.26, 0.42, AMBER);
        }

        // main playback column: eight small keys, load display, main pair, Back / Go
        double half = (MC_U0 + MC_U1) / 2, rowH = (MK_D1 - MK_D0) / 4;
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 2; c++) {
                double u0 = c == 0 ? MC_U0 : half + 0.2, u1 = c == 0 ? half - 0.2 : MC_U1;
                double d1 = MK_D1 - r * rowH;
                key(p, SdxLayout.mainKeyLabel(MAIN_KEYS[r * 2 + c]), u0, u1, d1 - rowH + 0.2, d1, KEY, light, false);
            }
        }
        p.box(MC_U0, MC_U1, LOAD_D0, LOAD_D1, dk, dk + 0.25, SCREEN, FB);
        label(p, "Cue " + (e.current >= 0 ? DeskEngine.cueName(e.current) : "-"), MC_U0, MC_U1, LOAD_D1 - 0.5, dk + 0.26, 0.5, AMBER);
        DeskRenderer.fader(p, A_U, MT_D0, MT_D1, e.master, 0x2A2C30, light);
        DeskRenderer.fader(p, B_U, MT_D0, MT_D1, e.masterB, 0x2A2C30, light);
        key(p, "Back", MC_U0, half - 0.2, PB_D0, PB_D1, KEY, light, false);
        key(p, "Go", half + 0.2, MC_U1, PB_D0, PB_D1, e.fading() ? 0x1E5A2A : 0x15301C, light, e.fading());

        // keypad: softkey touchscreen in its housing, keys, level wheel, wrist rest
        p.box(KT_U0 - 0.5, KT_U1 + 0.5, KT_D0 - 0.5, KT_D1 + 0.4, dk, dk + 0.5, 0x0A0B0C, light);
        p.box(KT_U0, KT_U1, KT_D0, KT_D1, dk + 0.5, dk + 0.55, SCREEN, FB);
        String[] sk = DeskLayout.softkeys(e);
        double kw = (KT_U1 - KT_U0) / (sk.length + 1);
        for (int i = 0; i <= sk.length; i++) {
            double u0 = KT_U0 + i * kw;
            p.box(u0 + 0.15, u0 + kw - 0.15, KT_D0 + 0.4, KT_D1 - 0.4, dk + 0.55, dk + 0.57, 0x1A3E6E, FB);
            String s = i < sk.length ? DeskLayout.keyLabel(sk[i]).replace('\n', ' ') : "More";
            label(p, s.length() > 8 ? s.substring(0, 8) : s, u0, u0 + kw, KT_D0 + 1.6, dk + 0.58, 0.32, TXT);
        }
        for (DeskLayout.Key k : SdxLayout.KEYS) {
            boolean num = Character.isDigit(k.key().charAt(0)) || k.key().equals(".");
            boolean lit = k.key().equals("HILITE") && e.highlight;
            key(p, DeskLayout.keyLabel(k.key()), k.u0(), k.u1(), k.d0(), k.d1(), num ? KEY_NUM : KEY, light, lit);
        }
        p.box(WELL_U0, WELL_U1, WELL_D0, WELL_D1, dk - 0.3, dk + 0.32, WELL, light);
        p.box(WH_U0, WH_U1, WH_D0, WH_D1, dk, dk + 1.8, 0x1E2024, light);
        double off = Math.floorMod(e.wheelPos, 4) * 0.3;
        for (double d = WH_D0 + 0.3 + off; d < WH_D1 - 0.3; d += 1.2) {
            p.box(WH_U0 - 0.05, WH_U1 + 0.05, d, d + 0.25, dk + 1.8, dk + 1.9, 0x3A3D42, light);
        }

        // eight mini encoders with coloured rings, and the navigation encoder
        for (int i = 0; i < 8; i++) {
            double d = miniD(i);
            p.box(MINI_U - MINI_R, MINI_U + MINI_R, d - MINI_R, d + MINI_R, dk, dk + 0.3, MINI_RING[i], FB);
            p.box(MINI_U - MINI_R + 0.25, MINI_U + MINI_R - 0.25, d - MINI_R + 0.25, d + MINI_R - 0.25, dk + 0.3, dk + 1.0, 0x16171A, light);
        }
        p.box(MINI_U - MINI_R, MINI_U + MINI_R, NAV_D - MINI_R, NAV_D + MINI_R, dk, dk + 1.0, 0x2A2C30, light);

        // encoder keys, the portrait encoder screen, six large encoders
        for (int i = 0; i < ENC_KEYS.length; i++) {
            double u0 = EK_U0 + i * EK_DU * 1.5;
            key(p, DeskLayout.keyLabel(ENC_KEYS[i]).split("\n")[0], u0, u0 + EK_DU, EK_D0, EK_D1, KEY, light, false);
        }
        p.box(ES_U0 - 0.4, ES_U1 + 0.4, ES_D0 - 0.4, ES_D1 + 0.4, dk, dk + 0.3, 0x0A0B0C, light);
        p.box(ES_U0, ES_U1, ES_D0, ES_D1, dk + 0.3, dk + 0.35, SCREEN, FB);
        label(p, DeskEngine.ENC_PAGES[Math.max(0, Math.min(DeskEngine.ENC_PAGES.length - 1, e.encPage))], ES_U0, ES_U1, ES_D1 - 0.8, dk + 0.36, 0.7, AMBER);
        int[] ps = e.encParams();
        for (int i = 0; i < ENC_POS.length; i++) {
            double eu = ENC_POS[i][0], ed = ENC_POS[i][1];
            p.box(eu - ENC_R, eu + ENC_R, ed - ENC_R, ed + ENC_R, dk, dk + 1.6, 0x101113, light);
            p.box(eu - ENC_R + 0.35, eu + ENC_R - 0.35, ed - ENC_R + 0.35, ed + ENC_R - 0.35, dk + 1.6, dk + 1.7, 0x2A2C30, light);
            String name = i < ps.length ? (ps[i] == DeskEngine.INT ? "Intensity" : DeskEngine.PARAMS[ps[i]]) : "";
            String val = i < ps.length && e.selection.length > 0
                    ? Math.round(ps[i] == DeskEngine.INT ? e.output(e.selection[0]) : e.paramOut(e.selection[0], ps[i])) + "%" : "";
            // its readout sits on the screen beside it
            double ru0 = i < 4 ? ES_U1 - 7.6 : eu - 2.6, ru1 = i < 4 ? ES_U1 - 0.3 : eu + 2.6, rd = i < 4 ? ed + 0.4 : ES_D0 + 2.2;
            p.box(ru0, ru1, rd - 1.5, rd + 0.6, dk + 0.35, dk + 0.37, 0x14263A, FB);
            label(p, name, ru0, ru1, rd + 0.1, dk + 0.38, 0.42, TXT);
            label(p, val, ru0, ru1, rd - 0.9, dk + 0.38, 0.42, CYAN);
        }

        // DMX network dropdown, front left
        p.box(NET_U0, NET_U1, NET_D0, NET_D1, dk + 0.2, dk + 0.5, 0x0C0D0F, light);
        p.topText("DMX: " + (be.netName.isEmpty() ? "none" : be.netName), NET_U0 + 0.5, NET_D1 - 1.0, dk + 0.5, 0.7, AMBER);
        p.topText(be.netOpen ? "^" : "v", NET_U1 - 1.4, NET_D1 - 1.0, dk + 0.5, 0.7, TXT);
        if (be.netOpen) {
            for (int i = 0; i < be.netNames.size(); i++) {
                double d0 = DeskLayout.netRowD0(i);
                p.box(NET_U0, NET_U1, d0, d0 + DeskLayout.NET_ROW - 0.1, dk + 1.6, dk + 1.8, 0x1E2A3A, FB);
                p.topText(be.netNames.get(i), NET_U0 + 0.5, d0 + DeskLayout.NET_ROW - 0.5, dk + 1.8, 0.8, TXT);
            }
        }

        // the display panel on its arm: the SD-1 monitors scaled up, side by side, with the fourth target column
        p.unscale();
        p.box(8, REAL_W - 8, 33 + DeskLayout.MON_D, 44 + DeskLayout.MON_D, 0, 8, BODY, light);
        p.frame(SCR_DU, SCR_DD, SCR_DH, SCR_K);
        p.tilt(DeskLayout.SCR_D0, DeskLayout.SCR_H0, DeskLayout.TILT_DEG);
        p.box(DeskLayout.S1_U0 - 0.8, STRIP_U1 + 0.6, 0, 1.2, DeskLayout.GLASS_S0 - 1.2, DeskLayout.SCR_LEN + 0.2, 0x0E0F11, light);
        for (double[] s : new double[][] {{DeskLayout.S1_U0, DeskLayout.S1_U1}, {DeskLayout.S2_U0, DeskLayout.S2_U1}}) {
            p.box(s[0], s[1], -0.05, 0, DeskLayout.GLASS_S0, DeskLayout.GLASS_S1, 0x000000, FB);
        }
        panelColumn(p, e, be, light);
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
        p.untilt();
    }

    private static String targetName(DeskEngine e, DeskBlockEntity be, int col, int i) {
        List<String[]> items = e.dsItems(col % 3);
        int n = be.tkPage[col] * 10 + i;
        return n < items.size() ? items.get(n)[0] : "";
    }

    private static void targetColumn(PanelDraw p, DeskEngine e, DeskBlockEntity be, int col, double u0, int color, int light) {
        double cell = tkCell(), u1 = u0 + TK_W;
        for (int k = 0; k < TK_CELLS; k++) {
            double d1 = TK_D1 - k * cell, d0 = d1 - cell + 0.15;
            if (k == 0 || k == TK_CELLS - 1) {
                key(p, k == 0 ? "^" : "v", u0, u1, d0, d1, KEY, light, false);
                continue;
            }
            String name = targetName(e, be, col, k - 1);
            p.box(u0, u1, d0, d1, DECK, DECK + 0.4, name.isEmpty() ? (color >> 2) & 0x3F3F3F : color, name.isEmpty() ? light : FB);
            if (!name.isEmpty()) {
                String sh = name.replace("Group ", "G").replace("Chan ", "C").replace("Macro ", "M").replace("Effect ", "E").replace("Sub ", "S");
                label(p, sh.length() > 5 ? sh.substring(0, 5) : sh, u0, u1, d1 - 0.62, DECK + 0.41, 0.3, TXT);
            }
        }
    }

    /** The fourth target column, standing on the panel's right edge (screen frame: u along, s up). */
    private static void panelColumn(PanelDraw p, DeskEngine e, DeskBlockEntity be, int light) {
        double cell = (STRIP_S1 - STRIP_S0) / TK_CELLS;
        for (int k = 0; k < TK_CELLS; k++) {
            double s1 = STRIP_S1 - k * cell, s0 = s1 - cell + 0.15;
            boolean arrow = k == 0 || k == TK_CELLS - 1;
            String name = arrow ? "" : targetName(e, be, 3, k - 1);
            int c = arrow ? KEY : name.isEmpty() ? 0x2A0A0C : RED;
            p.box(STRIP_U0, STRIP_U1, -0.35, 0, s0, s1, c, !arrow && !name.isEmpty() ? FB : light);
        }
    }
}
