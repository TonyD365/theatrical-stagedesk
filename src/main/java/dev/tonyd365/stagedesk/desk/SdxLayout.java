package dev.tonyd365.stagedesk.desk;

import dev.tonyd365.stagedesk.desk.DeskLayout.Hit;
import dev.tonyd365.stagedesk.desk.DeskLayout.Key;
import java.util.ArrayList;
import java.util.List;

/**
 * The SD-X surface: a flagship-class desk eight blocks wide, driving the same engine and displays as
 * the SD-1. Panel coordinates as DeskLayout (u across from the left, depth from the front, h up; 1/16 block),
 * measured off a top view of the real class of desk (deck about 128 by 31).
 *
 * <p>Left to right: a column of ten target keys; two playback modules of five motorised faders, each with
 * a lit scroll wheel, a fader display, a key above and two below every fader; the main playback column
 * (eight small keys, load display, the main fader pair, Back / Go); a second target column; the keypad
 * with its softkey touchscreen and level wheel; a third target column; eight mini encoders; the portrait
 * encoder screen with six large encoders. Behind it all, one wide articulating panel with the two
 * touchscreens and a fourth target column at its right edge.
 */
public final class SdxLayout {

    private SdxLayout() {
    }

    public static final int COLS = 8, ROWS = 6, BLOCKS = COLS + 2;
    /** The deck's own frame is WIDTH x 32; it is scaled by DSCALE (width and depth) to fill the BLOCKS-wide footprint under the panel. */
    public static final double WIDTH = COLS * 16, DSCALE = BLOCKS * 16 / WIDTH, REAL_W = BLOCKS * 16, DECK = DeskLayout.DECK, PALM_D = 4.0;

    // ---- the display panel: the SD-1 monitors scaled up and moved onto one arm ----
    public static final double SCR_K = 1.27, SCR_DD = -12.7 + DeskLayout.MON_D * (1 - SCR_K), SCR_DH = 1.3;
    /** The panel is centred over the footprint. */
    public static final double SCR_DU = REAL_W / 2 - SCR_K * (DeskLayout.S1_U0 + (DeskLayout.S2_U1 + 1.2 + 3.6)) / 2;
    /** The panel's fourth target column, in the SD-1 screen frame (before scaling). */
    public static final double STRIP_U0 = DeskLayout.S2_U1 + 1.2, STRIP_U1 = STRIP_U0 + 3.6, STRIP_S0 = 2.0, STRIP_S1 = 25.6;

    /** A panel point or direction in the unscaled SD-1 screen frame. */
    public static double[] toScreen(double u, double d, double h) {
        return new double[] {(u - SCR_DU) / SCR_K, (d - SCR_DD) / SCR_K, (h - SCR_DH) / SCR_K};
    }

    // ---- target columns: ten keys between an up and a down arrow ----
    public static final double TK_D0 = 11.3, TK_D1 = 26.0;
    public static final double[] TK_U0 = {1.8, 54.0, 92.6};
    public static final double TK_W = 2.6;
    /** Twelve cells top to bottom: up arrow, ten keys, down arrow. */
    public static final int TK_CELLS = 12;

    public static double tkCell() {
        return (TK_D1 - TK_D0) / TK_CELLS;
    }

    // ---- playback modules: five faders each ----
    public static final int FADERS = 10;
    public static final double[] MOD_U0 = {10.2, 25.1};
    public static final double MOD_W = 14.1, F_DU = 2.7;
    public static final double WHEEL_D0 = 27.4, WHEEL_D1 = 30.0, FD_D0 = 20.2, FD_D1 = 25.9, SEL_D0 = 17.9, SEL_D1 = 19.6;
    public static final double TRACK_D0 = 11.3, TRACK_LEN = 5.4, BUMP_D0 = 8.7, BUMP_D1 = 10.1, OFF_D0 = 7.1, OFF_D1 = 8.4, BTN_W = 1.05;

    public static double faderU(int i) {
        return MOD_U0[i / 5] + 1.6 + (i % 5) * F_DU;
    }

    // ---- main playback column ----
    public static final double MC_U0 = 43.6, MC_U1 = 51.5, MK_D0 = 20.8, MK_D1 = 26.8, LOAD_D0 = 17.9, LOAD_D1 = 19.6;
    public static final double A_U = 45.7, B_U = 49.2, MT_D0 = 11.3, MT_D1 = 16.7, PB_D0 = 7.2, PB_D1 = 10.0;
    /** The eight small keys above the main pair, two across, top to bottom. */
    public static final String[] MAIN_KEYS = {"XPAGEUP", "XPAGEDN", "FMODE", "MASTERBTN", "SNEAK", "HILITE", "BLOCK", "ASSERT"};
    public static final String[] PB_KEYS = {"BACK", "GO"};

    // ---- keypad ----
    public static final double KX = -4.6, KD = 2.8;
    public static final double KT_U0 = 65.4, KT_U1 = 82.4, KT_D0 = 27.0, KT_D1 = 30.6;
    public static final double WH_U0 = DeskLayout.WH_U0 + KX, WH_U1 = DeskLayout.WH_U1 + KX, WH_D0 = DeskLayout.WH_D0 + KD, WH_D1 = DeskLayout.WH_D1 + KD;
    public static final double WELL_U0 = DeskLayout.WELL_U0 + KX, WELL_U1 = DeskLayout.WELL_U1 + KX, WELL_D0 = DeskLayout.WELL_D0 + KD, WELL_D1 = DeskLayout.WELL_D1 + KD;
    public static final double REST_U0 = 58.5, REST_U1 = 90.0, REST_D1 = 7.6;

    /** The SD-1 keypad (without its softkeys, which are on the touchscreen), set into the middle of the deck. */
    public static final List<Key> KEYS = new ArrayList<>();

    static {
        for (Key k : DeskLayout.KEYS) {
            if (!k.key().startsWith("SK") && !k.key().equals("MORESK")) {
                KEYS.add(new Key(k.key(), k.u0() + KX, k.u1() + KX, k.d0() + KD, k.d1() + KD));
            }
        }
    }

    // ---- encoders ----
    public static final double MINI_U = 97.6, MINI_R = 1.05, MINI_D0 = 25.0, MINI_DD = 1.72, NAV_D = 10.4;
    public static final double ES_U0 = 100.4, ES_U1 = 116.4, ES_D0 = 10.6, ES_D1 = 26.8, ENC_R = 1.95;
    public static final double EK_U0 = 101.6, EK_DU = 2.6, EK_D0 = 28.2, EK_D1 = 29.8;
    public static final String[] ENC_KEYS = {"HOME", "CENTER", "WHITE", "FLIP"};
    public static final double[][] ENC_POS = {{119.4, 24.4}, {119.4, 20.0}, {119.4, 15.6}, {119.4, 11.2}, {104.6, 8.0}, {110.0, 8.0}};

    public static double miniD(int i) {
        return MINI_D0 - i * MINI_DD;
    }

    // ---- DMX network dropdown, front left on the palm rest ----
    public static final double NET_U0 = 6, NET_U1 = 28, NET_D0 = 0.4, NET_D1 = 3.6;

    /** Wing fader i on page p, as an engine fader (0-39). */
    public static int engineFader(int page, int i) {
        return page * FADERS + i;
    }

    private static double level(double d, double d0, double d1) {
        return Math.max(0, Math.min(100, (d - d0) / (d1 - d0) * 100));
    }

    /** Which target cell a depth falls in (0 up arrow, 1-10 keys, 11 down arrow), or -1. */
    static int tkCellAt(double d) {
        if (d < TK_D0 || d >= TK_D1) {
            return -1;
        }
        return (int) ((TK_D1 - d) / tkCell());
    }

    /** A target column cell as a hit: arrows page the column, keys run its Direct Selects item. */
    static Hit target(int col, int cell) {
        if (cell == 0 || cell == TK_CELLS - 1) {
            return new Hit("tkpage", col, null, cell == 0 ? -1 : 1);
        }
        return new Hit("target", col, null, cell - 1);
    }

    public static Hit deck(double u, double d, int netRows) {
        if (u >= NET_U0 && u <= NET_U1) {
            for (int i = 0; i < netRows; i++) {
                if (d >= DeskLayout.netRowD0(i) && d < DeskLayout.netRowD0(i) + DeskLayout.NET_ROW) {
                    return new Hit("netpick", i, null, 0);
                }
            }
            if (d >= NET_D0 && d <= NET_D1) {
                return new Hit("net", 0, null, 0);
            }
        }
        for (int c = 0; c < TK_U0.length; c++) {
            if (u >= TK_U0[c] && u <= TK_U0[c] + TK_W && tkCellAt(d) >= 0) {
                return target(c, tkCellAt(d));
            }
        }
        for (int i = 0; i < FADERS; i++) {
            double c = faderU(i);
            if (Math.abs(u - c) <= BTN_W + 0.1) {
                if (d >= WHEEL_D0 && d <= WHEEL_D1) {
                    return new Hit("fscroll", i, null, d > (WHEEL_D0 + WHEEL_D1) / 2 ? 5 : -5);
                }
                if (d >= SEL_D0 && d <= SEL_D1) {
                    return new Hit("select", i, null, 0);
                }
                if (d >= TRACK_D0 - 0.5 && d <= TRACK_D0 + TRACK_LEN + 0.5) {
                    return new Hit("fader", i, null, level(d, TRACK_D0, TRACK_D0 + TRACK_LEN));
                }
                if (d >= BUMP_D0 && d <= BUMP_D1) {
                    return new Hit("bump", i, null, 0);
                }
                if (d >= OFF_D0 && d <= OFF_D1) {
                    return new Hit("fader", i, null, 0);
                }
            }
        }
        if (u >= MC_U0 && u <= MC_U1) {
            if (d >= MK_D0 && d <= MK_D1) {
                int row = (int) ((MK_D1 - d) / ((MK_D1 - MK_D0) / 4)), col = u < (MC_U0 + MC_U1) / 2 ? 0 : 1;
                return mainKey(MAIN_KEYS[Math.min(3, row) * 2 + col]);
            }
            if (d >= PB_D0 && d <= PB_D1) {
                return new Hit("key", 0, PB_KEYS[u < (MC_U0 + MC_U1) / 2 ? 0 : 1], 0);
            }
        }
        if (d >= MT_D0 - 0.6 && d <= MT_D1 + 0.6) {
            if (Math.abs(u - A_U) <= 1.2) {
                return new Hit("master", 0, null, level(d, MT_D0, MT_D1));
            }
            if (Math.abs(u - B_U) <= 1.2) {
                return new Hit("rate", 0, null, level(d, MT_D0, MT_D1));
            }
        }
        for (int i = 0; i < 8; i++) {
            if (Math.abs(u - MINI_U) <= MINI_R && Math.abs(d - miniD(i)) <= MINI_R) {
                // mini encoders 1-6 fine-tune the six large encoders; 7 and 8 step the encoder page
                return i < 6 ? new Hit("enc", i, null, u > MINI_U ? 1 : -1) : new Hit("encstep", 0, null, i == 6 ? -1 : 1);
            }
        }
        if (Math.abs(u - MINI_U) <= MINI_R && Math.abs(d - NAV_D) <= MINI_R) {
            return new Hit("wheel", 0, null, u > MINI_U ? 1 : -1);
        }
        for (int i = 0; i < ENC_POS.length; i++) {
            if (Math.abs(u - ENC_POS[i][0]) <= ENC_R && Math.abs(d - ENC_POS[i][1]) <= ENC_R) {
                return new Hit("enc", i, null, d > ENC_POS[i][1] || u > ENC_POS[i][0] + 0.8 ? 2 : -2);
            }
        }
        for (int i = 0; i < ENC_KEYS.length; i++) {
            double u0 = EK_U0 + i * EK_DU * 1.5;
            if (u >= u0 && u <= u0 + EK_DU && d >= EK_D0 && d <= EK_D1) {
                return new Hit("mlact", i, null, 0);
            }
        }
        if (u >= WH_U0 && u <= WH_U1 && d >= WH_D0 && d <= WH_D1) {
            double c = (WH_D0 + WH_D1) / 2;
            int step = (int) Math.ceil(Math.abs(d - c) / 1.2);
            return new Hit("wheel", 0, null, d > c ? step : -step);
        }
        for (Key k : KEYS) {
            if (u >= k.u0() && u <= k.u1() && d >= k.d0() && d <= k.d1()) {
                return new Hit("key", 0, k.key(), 0);
            }
        }
        return null;
    }

    private static Hit mainKey(String k) {
        return switch (k) {
            case "XPAGEUP" -> new Hit("xpage", 0, null, 1);
            case "XPAGEDN" -> new Hit("xpage", 0, null, -1);
            case "FMODE" -> new Hit("fswitch", 0, null, 0);
            default -> new Hit("key", 0, k, 0);
        };
    }

    public static String mainKeyLabel(String k) {
        return switch (k) {
            case "XPAGEUP" -> "Page\nUp";
            case "XPAGEDN" -> "Page\nDown";
            case "FMODE" -> "Fader\nMode";
            default -> DeskLayout.keyLabel(k);
        };
    }

    /** Keypad touchscreen: the six softkeys and More SK. */
    public static Hit keypadScreen(double u, double d, DeskEngine e) {
        if (u < KT_U0 || u > KT_U1 || d < KT_D0 || d > KT_D1) {
            return null;
        }
        String[] sk = DeskLayout.softkeys(e);
        int i = (int) ((u - KT_U0) / ((KT_U1 - KT_U0) / (sk.length + 1)));
        return i >= sk.length ? new Hit("key", 0, "MORESK", 0) : new Hit("soft", i, sk[i], 0);
    }

    /** The panel's target column (fourth bank), from a ray in the unscaled screen frame. */
    private static Hit strip(double[] o, double vu, double vd, double vh) {
        double nd = DeskLayout.SCR_DH, nh = -DeskLayout.SCR_DD, den = vd * nd + vh * nh;
        if (Math.abs(den) < 1e-6) {
            return null;
        }
        double t = ((DeskLayout.SCR_D0 - o[1]) * nd + (DeskLayout.SCR_H0 - o[2]) * nh) / den;
        if (t <= 0) {
            return null;
        }
        double pu = o[0] + vu * t, s = (o[1] + vd * t - DeskLayout.SCR_D0) * DeskLayout.SCR_DD + (o[2] + vh * t - DeskLayout.SCR_H0) * DeskLayout.SCR_DH;
        if (pu < STRIP_U0 || pu > STRIP_U1 || s < STRIP_S0 || s > STRIP_S1) {
            return null;
        }
        int cell = Math.min(TK_CELLS - 1, (int) ((STRIP_S1 - s) / ((STRIP_S1 - STRIP_S0) / TK_CELLS)));
        return target(3, cell);
    }

    /** A click: the display panel (screens, then its target column), else the deck and its touchscreen. */
    public static Hit ray(double ou, double od, double oh, double vu, double vd, double vh, DeskEngine e, int netRows) {
        double[] o = toScreen(ou, od, oh);
        Hit h = DeskLayout.rayScreens(o[0], o[1], o[2], vu, vd, vh, e);
        if (h == null) {
            h = strip(o, vu, vd, vh);
        }
        if (h != null) {
            return h;
        }
        if (vh < 0) {
            double t = (DECK - oh) / vh, u = (ou + vu * t) / DSCALE, d = (od + vd * t) / DSCALE;
            Hit k = keypadScreen(u, d, e);
            return k != null ? k : deck(u, d, netRows);
        }
        return null;
    }

    public static boolean onGlass(double ou, double od, double oh, double vu, double vd, double vh) {
        double[] o = toScreen(ou, od, oh);
        return DeskLayout.onGlass(o[0], o[1], o[2], vu, vd, vh);
    }
}
