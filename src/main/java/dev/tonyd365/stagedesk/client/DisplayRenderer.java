package dev.tonyd365.stagedesk.client;

import dev.tonyd365.stagedesk.desk.ColorPicker;
import dev.tonyd365.stagedesk.desk.DeskBlockEntity;
import dev.tonyd365.stagedesk.desk.DeskEngine;
import dev.tonyd365.stagedesk.desk.DeskLayout;
import dev.tonyd365.stagedesk.desk.Displays;
import dev.tonyd365.stagedesk.ui.Box;
import dev.tonyd365.stagedesk.ui.Tabs;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;

import static dev.tonyd365.stagedesk.desk.DeskLayout.*;

/**
 * Draws one monitor in the tilted glass frame (u across, s up the glass): the top bar, the active
 * display, the tab bar with "+", and the orange command line. Black background, grey tiles,
 * orange accents.
 */
final class DisplayRenderer {

    private DisplayRenderer() {
    }

    private static final int FB = PanelDraw.FULL_BRIGHT;
    /** Control tabs (Eos: magenta names): pickers, keyboards, controls. */
    static final java.util.Set<Integer> CONTROL_TABS = java.util.Set.of(Displays.VKEY, Displays.MLCTRL, Displays.FADERS, Displays.COLOR,
            Displays.DIRECT, Displays.LAMP, Displays.FADERCFG, Displays.CUSTOMDS, Displays.SHOWCTRL, Displays.ENCMAPS);
    static final int ORANGE = 0xFFC78B07, TXT = 0xFFFFFFFF, DIM = 0xFF7D7382, GREY = 0xFFA59BAA;
    /** Eos colours, measured from Eos 3.3 screenshots: amber, panels, edges, labels, the manual red and the user green. */
    static final int EOS_AMBER = 0xC78B07, EOS_PANEL = 0x141414, EOS_EDGE = 0x5E586B, EOS_EDGE_DIM = 0x3A3642, EOS_LABEL = 0xA59BAA,
            EOS_DIM = 0x7D7382, EOS_RED = 0xC80000, EOS_GREEN = 0x24C177;
    private static final int TILE = EOS_PANEL, TILE_EDGE = EOS_EDGE, BAR = 0x141414;
    private static final double Z = -0.06, TZ = -0.08;

    private static PanelDraw p;
    private static DeskBlockEntity curBe;
    private static int curM;
    private static Tabs.Table curTable;
    private static double u0;
    /** The glass is wider than the layout (x runs 0-46 in layout units, KX real units each): text keeps its size, so a string is
     * {@code tw} wide in layout units, and every position below is stretched on its way to the glass. */
    private static final double K = DeskLayout.KX;

    private static double tw(String t, double size) {
        return PanelDraw.width(t, size) / K;
    }

    /** Clip rectangle {x0, x1, s0, s1} in final panel coordinates (null: none): every primitive below intersects with it, so
     * a tab can never draw over the tab bar, command line, softkeys or CIA. */
    private static double[] cr;

    /** Frames: the drawing of a frame is mapped into its rectangle (x' = fox + x * fkx, s' = fos + s * fks); text shrinks with the smaller factor. */
    private static boolean fOn;
    private static double fkx = 1, fks = 1, fox, fos;

    /** A face in final coordinates (x without the monitor's offset, s already fitted), cut to the clip rectangle. */
    private static void face(double x0, double x1, double s0, double s1, double z, int rgb) {
        if (cr != null) {
            x0 = Math.max(x0, cr[0]);
            x1 = Math.min(x1, cr[1]);
            s0 = Math.max(s0, cr[2]);
            s1 = Math.min(s1, cr[3]);
            if (x0 >= x1 || s0 >= s1) {
                return;
            }
        }
        if (fOn) {
            x0 = fox + x0 * fkx;
            x1 = fox + x1 * fkx;
            s0 = fos + s0 * fks;
            s1 = fos + s1 * fks;
        }
        p.face(u0 + x0 * K, u0 + x1 * K, s0, s1, z, rgb, FB);
    }

    /** A picture part (tu0..tu1, tv0..tv1) in final coordinates, cut to the clip rectangle (its texture cut with it); false: not drawn (web mirror). */
    private static boolean picture(SheetImages.Tex t, double x0, double x1, double s0, double s1, float tu0, float tv0, float tu1, float tv1) {
        if (cr != null) {
            double w = x1 - x0, h = s1 - s0;
            double nx0 = Math.max(x0, cr[0]), nx1 = Math.min(x1, cr[1]), ns0 = Math.max(s0, cr[2]), ns1 = Math.min(s1, cr[3]);
            if (nx0 >= nx1 || ns0 >= ns1) {
                return true;
            }
            float du = tu1 - tu0, dv = tv1 - tv0;
            float a = (float) ((nx0 - x0) / w), b = (float) ((nx1 - x0) / w), c = (float) ((s1 - ns1) / h), d = (float) ((s1 - ns0) / h);
            tu0 += du * a;
            tu1 = tu0 - du * a + du * b;
            tv0 += dv * c;
            tv1 = tv0 - dv * c + dv * d;
            x0 = nx0;
            x1 = nx1;
            s0 = ns0;
            s1 = ns1;
        }
        if (fOn) {
            x0 = fox + x0 * fkx;
            x1 = fox + x1 * fkx;
            s0 = fos + s0 * fks;
            s1 = fos + s1 * fks;
        }
        return p.image(t.id(), u0 + x0 * K, u0 + x1 * K, s0, s1, Z - 0.0098, tu0, tv0, tu1, tv1, FB);
    }

    private static void rect(double x0, double x1, double s0, double s1, int rgb) {
        face(x0, x1, s0, s1, Z - 0.01, rgb);
    }

    /** A smooth stroke (icons), in front of fills; not clipped (icons sit in the chrome). */
    private static void ln(double xa, double sa, double xb, double sb, double w, int rgb) {
        p.line(u0 + xa * K, sa, u0 + xb * K, sb, w, Z - 0.02, rgb, FB);
    }

    /** A circle outline from short strokes. */
    private static void ring(double cx, double cy, double r, double w, int rgb) {
        for (int i = 0; i < 20; i++) {
            double a0 = i * Math.PI / 10, a1 = (i + 1) * Math.PI / 10;
            ln(cx + Math.cos(a0) * r / K, cy + Math.sin(a0) * r, cx + Math.cos(a1) * r / K, cy + Math.sin(a1) * r, w, rgb);
        }
    }

    /** A rectangle drawn in front of a frame's fill (e.g. a fader knob inside its frame). */
    private static void rectOver(double x0, double x1, double s0, double s1, int rgb) {
        face(x0, x1, s0, s1, Z - 0.016, rgb);
    }

    private static void frame(double x0, double x1, double s0, double s1, int edge, int fill) {
        face(x0, x1, s0, s1, Z - 0.008, edge);
        face(x0 + 0.06, x1 - 0.06, s0 + 0.06, s1 - 0.06, Z - 0.012, fill); // Eos: hairline edges
    }

    /** The open right-click menu's box on the monitor being drawn (x0, x1, s0, s1), or null: text under it is not drawn
     * (screen text always draws on top). */
    private static double[] clip, clip2;

    private static boolean under(double[] c, String t, double x, double sTop, double size) {
        return c != null && x < c[1] && x + tw(t, size) > c[0] && sTop > c[2] && sTop - size < c[3];
    }

    /** The colour of this desk as an sACN source in the Output Viewer. */
    private static final int SRC_COLOR = 0x3AA6A0;

    private static void text(String t, double x, double sTop, double size, int argb) {
        if (under(clip, t, x, sTop, size) || under(clip2, t, x, sTop, size)) {
            return;
        }
        double top = sTop, fs = size;
        if (cr != null) {
            // outside the clip rectangle: skipped; running over its right edge: trimmed
            if (top > cr[3] + 0.05 || top - fs < cr[2] - 0.2 * fs || x < cr[0] - 0.01 || x > cr[1]) {
                return;
            }
            while (t.length() > 1 && x + tw(t, fs) > cr[1] + 0.01) {
                t = t.substring(0, t.length() - 1);
            }
        }
        if (fOn) {
            x = fox + x * fkx;
            top = fos + top * fks;
            fs *= Math.min(fkx, fks);
        }
        p.frontText(t, u0 + x * K, top, TZ, fs, argb);
    }

    private static void textC(String t, double x0, double x1, double sTop, double size, int argb) {
        text(t, (x0 + x1) / 2 - tw(t, size) / 2, sTop, size, argb);
    }

    private static void textR(String t, double x1, double sTop, double size, int argb) {
        text(t, x1 - tw(t, size), sTop, size, argb);
    }

    /** One monitor's glass as shapes for the web mirror (x across from its left edge, s up): what {@link #draw} draws. */
    static String record(DeskBlockEntity be, int m) {
        PanelDraw.Rec rec = new PanelDraw.Rec(true, monitorU0(m));
        draw(PanelDraw.recording(rec), be, m);
        return rec.json();
    }

    static void draw(PanelDraw draw, DeskBlockEntity be, int m) {
        p = draw;
        u0 = monitorU0(m);
        DeskEngine e = be.engine;
        clip = null;
        clip2 = null;
        if (e.menuMon == m) {
            double[] b = DeskLayout.menuBox(e);
            clip = new double[] {b[0] - 0.1, b[0] + DeskLayout.MENU_W + 0.1, b[1] - 0.1, b[2] + 0.1};
            if (e.menuSub) {
                double[] sb = DeskLayout.subBox(e);
                clip2 = new double[] {sb[0] - 0.1, sb[0] + DeskLayout.SUB_W + 0.1, sb[1] - 0.1, sb[2] + 0.1};
            }
        }
        if (e.pickMon == m) {
            // the Patch type picker covers the list: what lies under it is not drawn (the page and the screen draw text above shapes)
            clip = new double[] {DeskLayout.PK_X0 - 0.1, DeskLayout.PK_X1 + 0.1, DeskLayout.pkBottom() - 0.1, DeskLayout.PK_TOP + 0.1};
        }
        Displays ds = e.displays;
        int tab = ds.current(m);
        curBe = be;
        curM = m;
        // top bar: monitor number, layout icons, show name, clock
        boolean blue = e.blind || e.patchMode;
        rect(0, 46, TOP_S0, GLASS_S1, blue ? 0x243C54 : BAR);
        double ix = 0.4;
        if (blue) {
            text("BLIND", 0.4, GLASS_S1 - 0.2, 0.43, 0xFF4AA8FF);
            ix = 3.0;
        }
        pageButtons(ix, m);
        // the open show's name, with "*" while it has unsaved changes (Eos)
        textC((be.showName.isEmpty() ? "(new show)" : be.showName) + (be.dirty() ? "*" : ""), 0, 46, GLASS_S1 - 0.2, 0.43, blue ? 0xFF4AA8FF : 0xFFFFFFFF);
        long t = Minecraft.getInstance().level == null ? 0 : (Minecraft.getInstance().level.getDayTime() + 6000) % 24000;
        keypadIcon(41.5, (TOP_S0 + GLASS_S1) / 2);
        textR(String.format("%d:%02d", t / 1000, (t % 1000) * 60 / 1000), 45.6, GLASS_S1 - 0.2, 0.46, 0xFFFFFFFF);
        p.box(u0, u0 + 46 * K, Z - 0.012, Z, TOP_S0 - 0.04, TOP_S0, blue ? 0x82B4FF : 0xC78B07, FB);
        // everything a tab draws stays inside the area between the top bar and the tab bar
        double[] area = Tabs.area(m);
        cr = new double[] {area[0], area[1], area[2], area[3]};
        // the display (or the label keyboard while a label is typed on monitor 1)
        if (!e.labelTarget.isEmpty() && m == 0) {
            text("Label " + e.labelTarget.replace("CUE ", "Cue "), 0.5, CONTENT_S1 - 0.05, 0.7, ORANGE);
            frame(0.5, 45.5, 21.0, 23.0, EOS_AMBER, 0x000000);
            text(e.labelBuf + "_", 1.0, 22.5, 1.1, TXT);
            for (int r = 0; r < LABEL_KEYS.length; r++) {
                String[] row = LABEL_KEYS[r];
                double kw = 46.0 / row.length;
                for (int c = 0; c < row.length; c++) {
                    if (c > 0 && row[c - 1].equals(row[c])) {
                        continue;
                    }
                    int span = 1;
                    while (c + span < row.length && row[c + span].equals(row[c])) {
                        span++;
                    }
                    double x0 = c * kw + 0.2, x1 = (c + span) * kw - 0.2, kt = LK_TOP - r * LK_ROW_H;
                    frame(x0, x1, kt - LK_ROW_H + 0.3, kt, 0x4A4B4E, EOS_PANEL);
                    String l = switch (row[c]) {
                        case " " -> "";
                        case "BKSP" -> "Back space";
                        case "ESC" -> "Esc";
                        case "ENTER" -> "Enter";
                        case "TAB" -> "Tab";
                        case "CAPS" -> e.labelCaps ? "CAPS" : "Caps";
                        case "SHIFT", "SHIFT2" -> e.labelShift ? "SHIFT" : "Shift";
                        case "SYM" -> "Sym";
                        default -> (e.labelCaps ^ e.labelShift) ? row[c].toUpperCase() : row[c];
                    };
                    textC(l, x0, x1, kt - LK_ROW_H / 2 + 0.3, 0.7, (0xFF000000 | EOS_AMBER));
                }
            }
        } else {
            frames(e, m, tab);
        }
        cr = null;
        // tab bar, command line and (monitor 2) softkeys, fader status and CIA: one box tree, also hit-tested by DeskLayout.screen
        curBe = be;
        curM = m;
        drawBox(e, Tabs.layoutChrome(Tabs.chrome(e, m)));
        if (e.menuMon == m) {
            tabMenu(e);
        }
        if (e.pickMon == m) {
            typePicker(e);
        }
    }

    /** The frames of the monitor: each draws its own tab at one scale into its part of the area (a frame tap focuses it). */
    private static void frames(DeskEngine e, int m, int tab) {
        Displays ds = e.displays;
        int n = ds.frameCount(m);
        double[] area = Tabs.area(m);
        if (n == 1) {
            content(e, m, tab);
            return;
        }
        double w = area[1] - area[0], h = area[3] - area[2];
        for (int f = 0; f < n; f++) {
            double[] r = ds.frameRect(m, f);
            double fx0 = area[0] + r[0] * w, fx1 = area[0] + r[1] * w, fs1 = area[3] - r[2] * h, fs0 = area[3] - r[3] * h;
            // the frame's own drawing: the tab laid out at the frame's real size (rows and columns reflow, text stays normal),
            // from the frame's top left; what does not fit is cut at the frame's edge
            double fw = fx1 - fx0, fh = fs1 - fs0;
            fkx = fks = 1;
            fox = fx0 - area[0];
            fos = fs1 - area[3];
            fOn = true;
            double[] keep = cr;
            cr = new double[] {area[0], area[0] + fw, area[3] - fh, area[3]};
            DeskLayout.viewport(new double[] {fw, fh, h});
            try {
                ds.peek(m, f, () -> content(e, m, ds.current(m)));
            } finally {
                DeskLayout.viewport(null);
                fOn = false;
                cr = keep;
            }
            // the frame's edge: gold for the one in focus
            int edge = f == ds.fsel[m] ? 0xF0A030 : 0x3A3B3E;
            rect(fx0, fx1, fs1 - 0.07, fs1, edge);
            rect(fx0, fx1, fs0, fs0 + 0.07, edge);
            rect(fx0, fx0 + 0.07, fs0, fs1, edge);
            rect(fx1 - 0.07, fx1, fs0, fs1, edge);
            String name = Displays.tabName(ds.frameTab(m, f));
            textR(name, fx1 - 0.3, fs1 - 0.12, 0.4, f == ds.fsel[m] ? ORANGE : DIM);
        }
    }

    /** What a tab shows in the area it is given. */
    private static void content(DeskEngine e, int m, int tab) {
        DeskBlockEntity be = curBe;
        switch (tab) {
            case Displays.BROWSER, Displays.MLCTRL, Displays.COLOR, Displays.VKEY, Displays.PSD, Displays.FADERS, Displays.CUSTOMDS,
                    Displays.OUTPUT, Displays.ABOUT, Displays.VIEW3D, Displays.DIRECT, Displays.FADERCFG -> tree(e, m, tab);
            case Displays.CHANNELS -> {
                if (e.format && e.blind) {
                    blindSpreadsheet(e, m);
                } else if (e.format) {
                    String[] head = {"Chan", "Int", "Pan", "Tilt", "Red", "Grn", "Blue", "Focus", "Gobo", "Type"};
                    list(e, m, "Live Spreadsheet", head, new double[] {1, 5, 9, 13, 17, 21, 25, 29, 33, 37},
                            sheetRows(e));
                } else {
                    tree(e, m, tab);
                }
            }
            case Displays.PATCH -> {
                if (e.g5b.patchSub == 1) {
                    list(e, m, "Patch: Augment3d", new String[] {"Chan", "Type", "X", "Y", "Z", "Yaw", "Pitch", "Roll"},
                            new double[] {1, 6, 21, 25.5, 30, 34.5, 38.5, 42.5}, a3dRows(e));
                } else if (e.patchByAddress) {
                    list(e, m, "Patch", new String[] {"Address", "Chan", "Type", "Label", "Output"},
                            new double[] {1, 4.4, TYPE_X0, TYPE_X1 + 0.5, 31}, patchAddrRows(e));
                } else {
                    list(e, m, "Patch", new String[] {"Chan", "Address", "Type", "Label", "Output", "Attributes", "Text"},
                            new double[] {1, 6, TYPE_X0, TYPE_X1 + 0.5, 28.5, 37, 41.5}, patchRows(e));
                }
            }
            case Displays.CUES -> cueListIndex(e, m);
            case Displays.GROUPS -> groupList(e, m);
            case Displays.SUBS -> list(e, m, "Submaster List", new String[] {"Sub", "Label", "Level", "Mode", "Chans", "Button", "Up", "Dwell", "Down", "Pri", "HTP", "Ex", "NoRec", "NoGM"},
                    new double[] {1, 3.5, 9.5, 12.5, 17.5, 20.5, 24.5, 28, 31.5, 35, 37.2, 39.6, 41.2, 43.8}, subRows(e));
            case Displays.HISTORY -> {
                List<String[]> hv = historyRows(e);
                // Eos: undone commands that can be redone are grey, a command that cannot be undone is grey too
                cellColor = (row, c) -> row < hv.size() && hv.get(row)[2].equals("u") ? 0xFF7A7F88 : row < hv.size() && hv.get(row)[2].equals("r") ? (0xFF000000 | EOS_AMBER) : TXT;
                list(e, m, "Command History", new String[] {"#", "Command"}, new double[] {1, 5}, hv);
                cellColor = null;
            }
            case Displays.IP, Displays.FP, Displays.CP, Displays.BP, Displays.PRESETS -> {
                int k = Displays.paletteKind(tab);
                list(e, m, Displays.def(tab).name(), new String[] {"#", "Chans", "Abs", "Lock", "Type", "Label / Values"},
                        new double[] {1, 4.5, 8, 11, 14, 17.5}, paletteRows(e, k));
            }
            case Displays.EFFECTS -> {
                if (e.fxEdit >= 0 && e.fx.effects.containsKey(e.fxEdit)) {
                    fxEditor(e, m);
                } else {
                    list(e, m, "Effect List", new String[] {"Effect", "Label", "Icon", "Type", "Entry",
                        "Exit", "Dur/Cyc", "Scale", "Pattern", "Param", "Cycle", "Grp", "Trail", "Attributes"}, DeskLayout.FX_COLS, effectRows(e));
                }
            }
            case Displays.FXSTATUS -> list(e, m, "Effect Status", new String[] {"Effect", "Type", "Source", "Chans", "Rate", "Size", "Shape", "Running"},
                    new double[] {1, 7, 14, 22, 27, 33, 39, 46}, fxStatusRows(e));
            case Displays.FXCHANS -> list(e, m, "Effect Channels", new String[] {"Chan", "Effect", "Type", "Param", "Now"},
                    new double[] {1, 8, 15, 24, 33}, fxChanRows(e));
            case Displays.PARK -> parkTab(e, m);
            case Displays.INUSE -> list(e, m, "Channels In Use", new String[] {"Chan", "Level", "Type"}, new double[] {1, 8, 15}, inUseRows(e));
            case Displays.FOCUSPTS -> list(e, m, "Focus Points", new String[] {"#", "Label", "Mode", "Target", "Height", "Lights"},
                    new double[] {1, 5, 14, 20, 36, 40}, focusRows(e));
            case Displays.TRACKABLES -> list(e, m, "Trackables", new String[] {"#", "Player", "Distance", "Position", "Online"},
                    new double[] {1, 5, 18, 24, 40}, trackableRows(e));
            case Displays.SNAPSHOTS -> list(e, m, "Snapshots", new String[] {"#", "Label", "Faders", "Encoders", "Direct Selects", "Monitors"},
                    new double[] {1, 5, 14, 20, 27, 35}, snapRows(e));
            case Displays.MACROS -> {
                if (e.macroEdit >= 0) {
                    // Macro Editor: one row per keystroke, the cursor row gold (keys typed go in there)
                    List<String> st = e.macros.getOrDefault(e.macroEdit, List.of());
                    List<String[]> rows = new ArrayList<>();
                    for (int i = 0; i <= st.size(); i++) {
                        rows.add(new String[] {i < st.size() ? Integer.toString(i + 1) : "", i < st.size() ? (DeskEngine.label(st.get(i)).equals(st.get(i)) ? DeskLayout.keyLabel(st.get(i)).replace("\n", " ") : DeskEngine.label(st.get(i))) : "(end)",
                            i == e.macroCursor ? "< cursor" : ""});
                    }
                    cellColor = (row, col) -> row == e.macroCursor ? (0xFF000000 | EOS_AMBER) : TXT;
                    list(e, m, "Macro Editor: Macro " + e.macroEdit, new String[] {"Step", "Key", ""},
                            new double[] {1, 6, 20}, rows);
                    cellColor = null;
                } else {
                    list(e, m, "Macro List", new String[] {"Macro", "Label", "Contents"},
                            new double[] {1, 6, 15}, macroRows(e));
                }
            }
            case Displays.FILE -> fileBrowser(be, m);
            case Displays.CURVES -> {
                var ce = e.curves.get(e.curveEdit);
                if (e.curveEdit >= 0 && ce != null) {
                    List<String[]> rows = new ArrayList<>();
                    for (int i = 0; i < ce.pts.length; i++) {
                        rows.add(new String[] {Integer.toString(i + 1), Math.round(100.0 * i / (ce.pts.length - 1)) + "%", ce.pts[i] + "%"});
                    }
                    Tabs.Table d = new Tabs.Table("Curve Editor: Curve " + e.curveEdit + (ce.stepped ? " (stepped)" : ""), new String[] {"Point", "In", "Out"},
                            new double[] {1, 6, 12}, rows);
                    d.extra.add(Box.at(18, 45.4, LIST_TOP - 11.5, LIST_TOP - 0.2).noClip().paint("curveGraph", ce));
                    drawTable(e, m, d);
                } else {
                    list(e, m, "Curves", new String[] {"#", "Curve", "Shape", "Chans"}, new double[] {1, 5, 18, 38}, curveRows(e));
                }
            }
            case Displays.SHEET -> tree(e, m, tab);
            case Displays.PIXPREVIEW -> tree(e, m, tab);
            case Displays.PIXMAPS -> list(e, m, "Pixel Maps", new String[] {"#", "Map", "Channels", "Size"}, new double[] {1, 5, 20, 34},
                    List.<String[]>of(new String[] {"1", "Desk map", "1-" + LAYOUT_CELLS, SHEET_COLS + " x " + ((LAYOUT_CELLS + SHEET_COLS - 1) / SHEET_COLS)}));
            case Displays.SHOWCTRL -> list(e, m, "Show Control", new String[] {"Cue", "Trigger", "Label"},
                    new double[] {1, 9, 24}, rtcRows(e));
            case Displays.DIAG -> list(e, m, "Diagnostics", new String[] {"Item", "Value"}, new double[] {1, 18}, diagRows(be));
            case Displays.MANUAL -> list(e, m, "User Manual", new String[] {"Command", "Does"}, new double[] {1, 21}, MANUAL_ROWS);
            case Displays.ENCMAPS -> list(e, m, "Encoder Mapping", new String[] {"Page", "Encoders"}, new double[] {1, 10}, encMapRows());
            case Displays.FADERLIST -> list(e, m, "Fader List",
                    new String[] {"Fader", "Level", "Mode", "Chans", "Bump", "Type", "Button A", "Button B"}, DeskLayout.FADER_COLS, faderRows(e));
            case Displays.PATHS -> pathsTab(e, m);
            case Displays.SHEETLIST -> list(e, m, "Magic Sheet List", new String[] {"#", "Label", "Objects", "Open"}, new double[] {1, 5, 24, 32},
                    magicSheetRows(e));
            case Displays.LAMP -> list(e, m, "Lamp Controls",
                    new String[] {"Action", "Does"}, new double[] {1, 12}, List.<String[]>of(new String[] {"Home", "every parameter to home"},
                            new String[] {"Center", "pan and tilt to 50"}, new String[] {"Open White", "full white, open gobo"},
                            new String[] {"Flip", "pan half a turn, tilt mirrored"}));
            default -> {
                textC(Displays.def(tab).name() + " [Tab " + tab + "]", 0, 46, 16, 1.1, GREY);
                textC("Not in this version yet", 0, 46, 14, 0.8, DIM);
            }
        }
    }

    /** The Patch fixture-type picker: every library entry, the current one highlighted, scroll bar on the right. */
    private static void typePicker(DeskEngine e) {
        double rows0 = DeskLayout.PK_TOP - DeskLayout.PK_HEAD, bot = DeskLayout.pkBottom();
        double x0 = DeskLayout.PK_X0, x1 = DeskLayout.PK_X1, bx = x1 - DeskLayout.PK_BAR_W - 0.1;
        int n = DeskEngine.LIBRARY.size(), vis = DeskEngine.PICK_ROWS, cur = e.pickCurrent();
        fl(6, x0, x1, bot, DeskLayout.PK_TOP, EOS_EDGE, EOS_PANEL);
        String who = e.pickPart > 0 ? "Chan " + (e.pickCh + 1) + " part " + e.pickPart : "Chan " + (e.pickCh + 1);
        menuText("Fixture Type - " + who, x0 + 0.5, DeskLayout.PK_TOP - 0.1, (0xFF000000 | EOS_AMBER));
        for (int k = 0; k < vis; k++) {
            int i = e.pickFirst + k;
            if (i >= n) {
                break;
            }
            var ft = DeskEngine.LIBRARY.get(i);
            double s1 = rows0 - k * DeskLayout.PK_ROW;
            if (i == cur) {
                rl(7, x0 + 0.15, bx - 0.1, s1 - DeskLayout.PK_ROW + 0.05, s1 - 0.05, 0x5A3A10);
            }
            String detail = ft.slots().length + "ch" + (ft.mode().isEmpty() ? "" : " " + ft.mode());
            menuText((i + 1) + "  " + ft.name(), x0 + 0.5, s1 - 0.05, i == cur ? (0xFF000000 | EOS_AMBER) : 0xFFE6E6EA);
            double w = tw(detail, 0.42);
            p.frontText(detail, u0 + (bx - 0.4 - w) * K, s1 - 0.45, -0.115, 0.42, 0xFF9A9CA3);
        }
        if (n > vis) {
            double top = rows0, h = vis * DeskLayout.PK_ROW;
            fl(7, bx, bx + DeskLayout.PK_BAR_W, top - h, top, EOS_EDGE_DIM, EOS_PANEL);
            double t0 = top - h * e.pickFirst / n, t1 = top - h * Math.min(n, e.pickFirst + vis) / n;
            rl(8, bx + 0.1, bx + DeskLayout.PK_BAR_W - 0.1, t1, t0, 0x9A9CA3);
        }
        fl(7, x0 + 8, x1 - 8, bot + 0.15, bot + DeskLayout.PK_FOOT - 0.15, EOS_EDGE, 0x2E2F34);
        menuTextC("Close", x0 + 8, x1 - 8, bot + DeskLayout.PK_FOOT - 0.15);
    }

    /** Eos top bar, left: the four page buttons (this monitor's number boxed in amber, then the layout pages). */
    private static void pageButtons(double ix, int m) {
        double y0 = TOP_S0 + 0.2, y1 = GLASS_S1 - 0.18;
        for (int i = 0; i < 4; i++) {
            double x0 = ix + i * 1.4, x1 = x0 + 0.7;
            int c = i == 0 ? 0xC78B07 : 0xFFFFFF;
            if (i < 2) {
                face(x0, x1, y0, y1, Z - 0.014, c);
                face(x0 + 0.05, x1 - 0.05, y0 + 0.05, y1 - 0.05, Z - 0.018, 0x141414);
                textC(i == 0 ? Integer.toString(m + 1) : "1", x0, x1, y1 - 0.07, 0.3, 0xFF000000 | c);
                if (i == 0) {
                    face(x0 - 0.1, x1 + 0.1, y0 - 0.1, y0 - 0.06, Z - 0.014, c);
                }
            } else { // a dashed box
                for (double d = 0; d < 0.7; d += 0.2) {
                    face(x0 + d, Math.min(x1, x0 + d + 0.12), y1 - 0.05, y1, Z - 0.014, c);
                    face(x0 + d, Math.min(x1, x0 + d + 0.12), y0, y0 + 0.05, Z - 0.014, c);
                }
                for (double d = 0; d < y1 - y0; d += 0.2) {
                    face(x0, x0 + 0.05, y0 + d, Math.min(y1, y0 + d + 0.12), Z - 0.014, c);
                    face(x1 - 0.05, x1, y0 + d, Math.min(y1, y0 + d + 0.12), Z - 0.014, c);
                }
            }
        }
    }

    /** Eos top bar: the light keypad icon left of the clock (a grey tile with a grid of keys). */
    private static void keypadIcon(double x, double cy) {
        face(x - 0.25, x + 1.2, TOP_S0 + 0.06, GLASS_S1 - 0.06, Z - 0.014, 0x3C4A5C);
        for (int r = 0; r < 3; r++) {
            for (int k = 0; k < 4; k++) {
                face(x + 0.05 + k * 0.24, x + 0.23 + k * 0.24, cy - 0.32 + r * 0.22, cy - 0.16 + r * 0.22, Z - 0.018, 0xA7A9AC);
            }
        }
    }

    /** A small gear: a ring with eight teeth. */
    private static void gear(double cx, double cy, int rgb) {
        // Eos gear: a ring with eight square teeth and an open centre, drawn with smooth strokes
        ring(cx, cy, 0.11, 0.06, rgb);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            ln(cx + Math.cos(a) * 0.12 / K, cy + Math.sin(a) * 0.12, cx + Math.cos(a) * 0.2 / K, cy + Math.sin(a) * 0.2, 0.07, rgb);
        }
    }

    /** Eos tab tools menu above its tab, and the display's configuration submenu beside it (as the ETC screenshots). */
    private static void tabMenu(DeskEngine e) {
        double[] b = DeskLayout.menuBox(e);
        var rows = DeskLayout.menuRows(e);
        double x0 = b[0], x1 = x0 + DeskLayout.MENU_W;
        fl(6, x0 - 0.1, x1 + 0.1, b[1] - 0.1, b[2] + 0.1, EOS_EDGE, EOS_PANEL);
        // the pointer down to the tab
        double[] mtx = DeskLayout.tabXs(e, e.menuMon);
        int mi = Math.min(e.menuTab, mtx.length - 2);
        double tx = mi < 0 ? TAB_X0 : (mtx[mi] + mtx[mi + 1]) / 2;
        if (tx > x0 && tx < x1) {
            rl(7, tx - 0.25, tx + 0.25, b[1] - 0.3, b[1] - 0.1, EOS_EDGE);
        }
        for (int i = 0; i < rows.size(); i++) {
            var r = rows.get(i);
            double s1 = b[2] - i * DeskLayout.MENU_ROW, sm = s1 - DeskLayout.MENU_ROW / 2;
            int col = r.enabled() ? 0xFFE6E6EA : 0xFF5A5B60;
            if (r.kind().equals("zoom")) {
                double hx = x0 + DeskLayout.MENU_W / 2;
                icon(x0 + 0.35, sm, r.enabled() ? 0xC8C8D0 : EOS_EDGE, "-");
                menuText(r.text(), x0 + 1.3, s1, col);
                icon(hx + 0.35, sm, 0xC8C8D0, "+");
                menuText(r.text2(), hx + 1.3, s1, 0xFFE6E6EA);
            } else if (r.kind().equals("sub")) {
                rl(7, x0 + 0.1, x1 - 0.1, s1 - 0.03, s1, EOS_EDGE_DIM);
                menuText("=", x0 + 0.4, s1, 0xFFE6E6EA);
                menuText(r.text(), x0 + 1.3, s1, r.on() ? (0xFF000000 | EOS_AMBER) : 0xFFE6E6EA);
                menuText(">", x1 - 0.9, s1, 0xFFE6E6EA);
            } else {
                icon(x0 + 0.35, sm, r.enabled() ? (r.on() ? EOS_AMBER : 0xC8C8D0) : EOS_EDGE, "");
                menuText(r.text() + (r.on() ? "  *" : ""), x0 + 1.3, s1, r.on() ? (0xFF000000 | EOS_AMBER) : col);
            }
        }
        if (!e.menuSub) {
            return;
        }
        double[] sb = DeskLayout.subBox(e);
        var sr = DeskLayout.subRows(e);
        double sx0 = sb[0], sx1 = sx0 + DeskLayout.SUB_W;
        fl(6, sx0 - 0.1, sx1 + 0.1, sb[1] - 0.1, sb[2] + 0.1, EOS_EDGE, EOS_PANEL);
        for (int i = 0; i < sr.size(); i++) {
            var r = sr.get(i);
            double s1 = sb[2] - i * DeskLayout.SUB_ROW, sm = s1 - DeskLayout.SUB_ROW / 2;
            switch (r.kind()) {
                case "check" -> {
                    fl(7, sx0 + 0.25, sx0 + 0.85, sm - 0.3, sm + 0.3, 0x9A9CA3, EOS_PANEL);
                    if (r.on()) {
                        rl(8, sx0 + 0.38, sx0 + 0.72, sm - 0.17, sm + 0.17, 0xE6E6EA);
                    }
                    menuText(r.text(), sx0 + 1.15, s1, 0xFFE6E6EA);
                }
                case "radio" -> {
                    fl(7, sx0 + 0.3, sx0 + 0.8, sm - 0.25, sm + 0.25, 0x9A9CA3, EOS_PANEL);
                    if (r.on()) {
                        rl(8, sx0 + 0.43, sx0 + 0.67, sm - 0.12, sm + 0.12, 0xE6E6EA);
                    }
                    menuText(r.text(), sx0 + 1.15, s1, 0xFFE6E6EA);
                }
                default -> {
                    double half = DeskLayout.SUB_W / 2;
                    fl(7, sx0 + 0.1, sx0 + half - 0.1, s1 - DeskLayout.SUB_ROW + 0.08, s1 - 0.08, EOS_EDGE_DIM, 0x2E2F34);
                    menuTextC(r.text(), sx0, sx0 + half, s1);
                    if (r.kind().equals("btn2")) {
                        fl(7, sx0 + half + 0.1, sx1 - 0.1, s1 - DeskLayout.SUB_ROW + 0.08, s1 - 0.08, EOS_EDGE_DIM, 0x2E2F34);
                        menuTextC(r.text2(), sx0 + half, sx1, s1);
                    }
                }
            }
        }
    }

    /** A menu row icon: a small framed square with an optional sign. */
    private static void icon(double x, double cy, int rgb, String sign) {
        fl(7, x, x + 0.6, cy - 0.3, cy + 0.3, rgb, EOS_PANEL);
        if (!sign.isEmpty()) {
            rl(8, x + 0.15, x + 0.45, cy - 0.04, cy + 0.04, rgb);
            if (sign.equals("+")) {
                rl(8, x + 0.26, x + 0.34, cy - 0.15, cy + 0.15, rgb);
            }
        }
    }

    private static void menuText(String t, double x, double s1, int argb) {
        p.frontText(fit(t, 0.42, 20), u0 + x * K, s1 - 0.4, -0.115, 0.42, argb);
    }

    private static void menuTextC(String t, double x0, double x1, double s1) {
        double w = tw(t, 0.38);
        p.frontText(t, u0 + ((x0 + x1) / 2 - w / 2) * K, s1 - 0.4, -0.115, 0.38, 0xFFE6E6EA);
    }

    /** Eos fader status bar (Element 2 L1 workbook p.6): the forty faders the Fader Mode Switch puts on the deck, two rows of
     * twenty. Each cell: channel or fader number, the label in fader mode, the level as a bar on the left and in percent, and on
     * the SD-1 (faders not motorised) the Eos match arrow (manual p.369-370): up when the level is above the physical fader (raise
     * it to match), down when below (lower it). The fader does nothing until it gets there. Channel faders orange, additive subs
     * yellow, inhibitive subs red. */
    /** What fader i shows: number, label, level, edge colour (Eos: red inhibitive subs, yellow additive subs, green playbacks, orange
     * presets and palettes and channel faders). */
    private static int sub0(DeskEngine e, int i) {
        return e.faderMode < 3 ? -1 : e.faderSub(i);
    }

    private static Object[] faderInfo(DeskEngine e, int i) {
        boolean chanMode = e.faderMode < 3;
        int ch = e.faderChannel(i), sub = e.faderSub(i);
        String head, label = "";
        int lvl, edge;
        if (chanMode) {
            head = ch < 0 ? "" : "Ch " + (ch + 1);
            lvl = ch < 0 ? 0 : e.chanFader[ch];
            label = ch < 0 ? "" : Integer.toString(ch + 1);
            edge = 0xE07820;
        } else {
            head = sub < 0 ? "" : Integer.toString(sub + 1);
            lvl = sub < 0 ? 0 : e.subEff(sub);
            label = sub < 0 ? "" : e.subLabel(sub);
            boolean empty = sub < 0 || !e.subUsed(sub);
            edge = empty ? EOS_EDGE_DIM : e.subInhibit[sub] ? 0xC02020 : 0xC8B020;
            if (empty) {
                label = "";
            }
            if (sub >= 0 && e.subPal.containsKey(sub)) {
                edge = 0xE07820;
            }
            if (sub >= 0 && e.faderSlot(i) >= 0 && e.fpb[e.faderSlot(i)] != null) {
                // a cue list on the fader: green, the list and its current cue
                var pb = e.fpb[e.faderSlot(i)];
                edge = 0x30C048;
                label = "L" + pb.list + (pb.current >= 0 ? " Q" + DeskEngine.cueName(pb.current) : "");
            }
        }
        return new Object[] {head, label, lvl, edge};
    }

    private static void faderStatusBar(DeskEngine e) {
        double w = 46.0 / 20, h = DeskLayout.FB_H / 2, s0 = SOFT_S0;
        for (int i = 0; i < DeskEngine.FADERS; i++) {
            int row = i < 20 ? 0 : 1;
            double x0 = (i % 20) * w, top = s0 + DeskLayout.FB_H - row * h;
            Object[] fi = faderInfo(e, i);
            String head = (String) fi[0], label = (String) fi[1];
            int lvl = (Integer) fi[2], edge = (Integer) fi[3];
            fl(0, x0 + 0.06, x0 + w - 0.06, top - h + 0.06, top - 0.03, edge, 0x2A1408);
            // level bar on the left
            rl(1, x0 + 0.14, x0 + 0.3, top - h + 0.12, top - h + 0.12 + (h - 0.24) * lvl / 100.0, 0xF07830);
            // three lines inside the cell: number (top right), label, percent
            textR(head + (sub0(e, i) >= 0 ? e.g4.ribbon(true, sub0(e, i)) : ""), x0 + w - 0.15, top - 0.14, 0.38, TXT); // C / F: a channel or parameter filter
            text(fit(label, 0.34, w - 0.6), x0 + 0.42, top - 0.5, 0.34, TXT);
            text(lvl + "%", x0 + 0.42, top - 0.86, 0.34, TXT);
            matchArrow(1, x0 + w - 0.36, top - 0.86 - 0.17, 0.15, e.faderMismatch(i));
        }
    }

    /** The Eos fader match arrow centred on (x, s), half-width r: dir 1 up (raise the fader), -1 down (lower it), 0 none. */
    private static void matchArrow(int layer, double x, double s, double r, int dir) {
        if (dir == 0) {
            return;
        }
        int col = 0xF0F0F0;
        // a head of three steps and a stem, drawn from faces so the web mirror gets the same shape
        double step = r * 0.45;
        for (int k = 0; k < 3; k++) {
            double half = r * (k + 1) / 3, s0 = s + dir * (r - (k + 1) * step);
            rl(layer + 1, x - half, x + half, Math.min(s0, s0 + dir * step), Math.max(s0, s0 + dir * step), col);
        }
        double tip = s + dir * (r - 3 * step);
        rl(layer + 1, x - r * 0.3, x + r * 0.3, Math.min(tip, s - dir * r * 1.1), Math.max(tip, s - dir * r * 1.1), col);
    }

    static String fit(String s, double size, double width) {
        while (s.length() > 1 && tw(s, size) > width) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    /** Icon tile colour and glyph of each display in the browser, after the reference. */
    private static final java.util.Map<Integer, Object[]> ICONS = new java.util.HashMap<>();

    static {
        int teal = 0x0E2A3A, purple = 0x3E1A5E, green = 0x0E4020, maroon = 0x4A0A1E, fx = 0x2E1840;
        Object[][] t = {
            {38, teal, "3d"}, {25, 0x0E2A4A, "BP"}, {1, teal, "="}, {32, teal, "[][]"}, {24, 0x2A2C30, "CP"}, {33, teal, "/\\"}, {16, green, "=>"},
            {21, teal, "_/"}, {39, teal, "[*]"}, {99, teal, "(~)"}, {8, fx, "~="}, {13, fx, "~"}, {40, teal, "(o)"}, {35, 0x5A1A10, "|="},
            {23, 0x0E3A24, "FP"}, {17, 0x1E3A44, "oo"}, {22, 0x6A1A10, "IP"}, {18, 0x2A2A2E, "[>]"}, {3, maroon, "/*"}, {14, maroon, "[/]"},
            {100, teal, "[=]"}, {20, 0x2A2A2E, "(n)"}, {12, teal, ">-<"}, {9, 0x5A3A10, "##"}, {26, 0x0E3A3A, "Pr"}, {2, green, "|>"},
            {37, teal, "@"}, {11, teal, "(i)"}, {19, maroon, "[o]"}, {15, green, "SUB"}, {29, purple, "?"}, {27, purple, "|>"},
            {30, purple, "{=}"}, {4, purple, "25"}, {6, purple, "~/"}, {36, purple, "[*]"}, {28, purple, "|||"}, {31, purple, "-*-"},
            {5, purple, "XX"}, {10, purple, "[]"}, {7, purple, "kb"}, {41, purple, "(>)"}, {42, purple, "[F]"}};
        for (Object[] r : t) {
            ICONS.put((Integer) r[0], new Object[] {r[1], r[2]});
        }
    }

    /** Small pictograms (5 by 5) for the Displays browser icons. */
    static final java.util.Map<String, String[]> GLYPHS = java.util.Map.ofEntries(
        java.util.Map.entry("grid", new String[] {"#.#.#", ".....", "#.#.#", ".....", "#.#.#"}),
        java.util.Map.entry("list", new String[] {"#####", ".....", "#####", ".....", "#####"}),
        java.util.Map.entry("cube", new String[] {".###.", "#..##", "####.", "#..#.", "###.."}),
        java.util.Map.entry("bulb", new String[] {".###.", "#...#", "#...#", ".###.", "..#.."}),
        java.util.Map.entry("swatch", new String[] {"##.##", "##.##", ".....", "##.##", "##.##"}),
        java.util.Map.entry("path", new String[] {"....#", "...#.", "..#..", ".#...", "#...."}),
        java.util.Map.entry("play", new String[] {"#....", "###..", "#####", "###..", "#...."}),
        java.util.Map.entry("curve", new String[] {"....#", "...#.", "...#.", "..#..", "##..."}),
        java.util.Map.entry("star", new String[] {"..#..", "#####", ".###.", ".#.#.", "#...#"}),
        java.util.Map.entry("pulse", new String[] {".....", "..#..", "#.#.#", "...#.", "....."}),
        java.util.Map.entry("wave", new String[] {".#...", "#.#..", "...#.", "....#", "....."}),
        java.util.Map.entry("knob", new String[] {".###.", "#.#.#", "#.#.#", "#...#", ".###."}),
        java.util.Map.entry("fader", new String[] {"#.#.#", "#.###", "###.#", "#.#.#", "#.#.#"}),
        java.util.Map.entry("target", new String[] {"#####", "#...#", "#.#.#", "#...#", "#####"}),
        java.util.Map.entry("group", new String[] {"##.##", "##.##", ".....", "##...", "##..."}),
        java.util.Map.entry("macro", new String[] {"#...#", "##.##", "#.#.#", "#...#", "#...#"}),
        java.util.Map.entry("sheet", new String[] {"#.#.#", ".#.#.", "#.#.#", ".#.#.", "#.#.#"}),
        java.util.Map.entry("book", new String[] {"##.##", "#.#.#", "#.#.#", "#.#.#", "#####"}),
        java.util.Map.entry("park", new String[] {"###..", "#..#.", "###..", "#....", "#...."}),
        java.util.Map.entry("patch", new String[] {"#...#", ".#.#.", "..#..", ".#.#.", "#...#"}),
        java.util.Map.entry("pixels", new String[] {"##.##", "#.##.", ".##.#", "##.##", "#.#.#"}),
        java.util.Map.entry("clock", new String[] {".###.", "#.#.#", "#.###", "#...#", ".###."}),
        java.util.Map.entry("camera", new String[] {".....", "####.", "#####", "####.", "....."}),
        java.util.Map.entry("info", new String[] {"..#..", ".....", "..#..", "..#..", "..#.."}),
        java.util.Map.entry("history", new String[] {"####.", ".....", "###..", ".....", "##..."}),
        java.util.Map.entry("keys", new String[] {"#.#.#", ".....", "#.#.#", ".....", ".###."}),
        java.util.Map.entry("lamp", new String[] {"#.#.#", ".###.", "##.##", ".###.", "#.#.#"}),
        java.util.Map.entry("move", new String[] {"..#..", ".###.", "#.#.#", "..#..", "..#.."}),
        java.util.Map.entry("disk", new String[] {"####.", "#..##", "#####", "#.#.#", "#####"}));
    static final java.util.Map<Integer, String> GLYPH_OF = new java.util.HashMap<>();

    static {
        Object[][] m = {{38, "cube"}, {25, "swatch"}, {1, "grid"}, {32, "grid"}, {24, "swatch"}, {33, "path"}, {16, "play"}, {21, "curve"},
            {39, "star"}, {99, "pulse"}, {8, "wave"}, {13, "wave"}, {40, "knob"}, {35, "fader"}, {23, "target"}, {17, "group"}, {22, "bulb"},
            {18, "macro"}, {3, "sheet"}, {14, "sheet"}, {100, "book"}, {20, "park"}, {12, "patch"}, {9, "pixels"}, {26, "swatch"}, {2, "play"},
            {37, "bulb"}, {11, "clock"}, {19, "camera"}, {15, "fader"}, {29, "info"}, {27, "target"}, {30, "history"}, {4, "grid"}, {6, "wave"},
            {36, "fader"}, {28, "fader"}, {31, "lamp"}, {5, "move"}, {10, "pixels"}, {7, "keys"}, {41, "camera"}, {42, "disk"}, {43, "target"}, {44, "group"}};
        for (Object[] r : m) {
            GLYPH_OF.put((Integer) r[0], (String) r[1]);
        }
    }

    /** One channel tombstone. */
    /** Size factor of the tiles being drawn (the tab's zoom), 1 normal. */
    private static double ts = 1;

    /** The tile of a cell of a multicell fixture: its number, its level and its colour. */
    private static void cellTile(DeskEngine e, int ch, int cell, double x0, double x1, double s0, double s1) {
        double z = ts;
        var g = e.g5b;
        boolean sel = g.cellSelected(ch, cell);
        fl(0, x0, x1, s0, s1, sel ? 0xD8A020 : 0x50505C, 0x18181C);
        rl(1, x0 + 0.08, x1 - 0.08, s1 - 0.62 * z, s1 - 0.08, 0x24242A);
        textC((ch + 1) + "." + cell, x0, x1, s1 - 0.13 * z, 0.45 * z, sel ? 0xFFF0F0F0 : 0xFFA8A8B4);
        int[] v = g.cellShow(ch, cell);
        textC(v[0] >= 100 ? "FL" : Integer.toString(v[0]), x0, x1, s1 - 0.7 * z, 0.5 * z, v[0] > 0 ? 0xFFE8E8E8 : 0xFF6A6A74);
        if (v[1] >= 0 && v[1] != 0) {
            rect(x0 + 0.2, x1 - 0.2, s0 + 0.12, s0 + 0.12 + 0.2 * z, v[1] | 0xFF000000);
        }
    }

    private static void tile(DeskEngine e, int ch, double x0, double x1, double s0, double s1, boolean sel) {
        double z = ts;
        boolean patched = e.patch[ch] > 0;
        // Eos cell (MEASURE-home.md): rounded hairline edge, number band, a thin line, the black level band, the foot band
        rbox(0, x0, x1, s0, s1, 0.07, sel ? EOS_AMBER : EOS_EDGE);
        rbox(1, x0 + 0.04, x1 - 0.04, s0 + 0.04, s1 - 0.04, 0.05, EOS_PANEL);
        rl(2, x0 + 0.04, x1 - 0.04, Math.max(s0 + 0.05, s1 - 1.15 * z), s1 - 0.57 * z, 0x000000);
        rl(2, x0 + 0.04, x1 - 0.04, s1 - 0.567 * z, s1 - 0.543 * z, 0x504A5E);
        int num = sel ? 0xFFFFFFFF : e.parked[ch] >= 0 ? 0xFFFFFFFF : e.captured[ch] ? 0xFFC78B07 : patched ? 0xFF8A8296 : 0xFF3A3642;
        textC(Integer.toString(ch + 1), x0, x1, s1 - 0.13 * z, 0.36 * z, num);
        int out = level(e, ch);
        boolean data = out > 0 || e.prog[ch] >= 0 || e.playCue() != null && e.playCue().expl[ch];
        if (data) {
            int ref = e.prog[ch] >= 0 ? e.progRef[ch][0] : -1;
            String v = ref >= 0 && !e.dataShown() ? refText(ref) : out >= 100 ? "FL" : Integer.toString(out);
            int ic = intColor(e, ch, out);
            if (!e.blind && e.fadingCh(ch)) {
                ic = lighter(ic); // data in transition: a lighter shade
            }
            textC(v, x0, x1, s1 - 0.68 * z, (ref >= 0 ? 0.36 : 0.43) * z, ic);
            DeskEngine.Cue ac = e.blind && e.blindKind.equals("CUE") ? e.blindCues().get(e.blindKey) : e.blind ? null : e.playCue();
            if (ac != null && e.prog[ch] < 0 && ac.autoBlk[ch * (DeskEngine.NP + 1)] && ac.expl[ch]) {
                // an AutoBlock: white with an underscore
                double w = tw(v, (ref >= 0 ? 0.36 : 0.43) * z), cx = (x0 + x1) / 2;
                rect(cx - w / 2, cx + w / 2, s1 - 0.68 * z - 0.42 * z, s1 - 0.68 * z - 0.38 * z, 0xFFFFFFFF);
            }
        }
        int sg = e.stagedLevel(ch);
        if (sg != DeskEngine.STG_NONE) {
            // Staging Mode: the staged value in orange over the live one
            rl(1, x0 + 0.08, x1 - 0.08, Math.max(s0 + 0.08, s1 - 1.22 * z), s1 - 0.62 * z, 0x000000);
            textC(sg < 0 ? "" : sg >= 100 ? "FL" : Integer.toString(sg), x0, x1, s1 - 0.7 * z, 0.55 * z, 0xFFF08A20);
        }
        int pv = e.previewLevel(ch);
        if (pv > 0 || pv == 0 && data) {
            text(pv >= 100 ? "FL" : Integer.toString(pv), x0 + 0.15, s1 - 0.7 * z, 0.38 * z, 0xFF58B8E8); // {Preview}: another cue's intensity under the live value
        }
        if (e.anyCaptured(ch)) {
            textR("C", x1 - 0.12, s1 - 0.68 * z, 0.32 * z, 0xFFF0E030);
        }
        // "R": a manual value over a palette reference in the cue; "I": held down by an inhibitive sub
        DeskEngine.Cue rc = e.playCue();
        if (!e.blind && e.prog[ch] >= 0 && e.progRef[ch][0] < 0 && rc != null && rc.refs[ch * (DeskEngine.NP + 1)] >= 0) {
            textR("R", x1 - 0.12, s1 - 0.68 * z, 0.32 * z, C_MANUAL);
        }
        String subFlag = (!e.blind && e.inhibited(ch) ? "I" : "") + (!e.blind && e.shielded(ch) ? "s" : "");
        if (!subFlag.isEmpty()) {
            textR(subFlag, x1 - 0.12, s1 - 0.68 * z, 0.32 * z, C_SUB);
        }
        if (e.parked[ch] >= 0 || e.parkP[ch] != 0) {
            text("P", x0 + 0.15, s0 + 0.45 * z, 0.32 * z, 0xFFFFFFFF);
        }
        if (e.anyNulled(ch)) {
            textR("N", x1 - 0.12, s0 + 0.45 * z, 0.32 * z, C_DEFAULT);
        }
        // discrete timing "t", channel assert "A", mark "M": red while manual, blue once in the playing cue
        DeskEngine.Cue pcue = e.playCue();
        boolean tMan = false, tCue = false;
        for (int k = 0; k < 4; k++) {
            tMan |= e.progTime[ch * 4 + k] >= 0;
            tCue |= pcue != null && pcue.chTime[ch * 4 + k] >= 0;
        }
        String flags = (tMan || tCue ? "t" : "") + (e.progAssert[ch] || pcue != null && pcue.assertCh[ch] ? "A" : "")
                + (e.progMark[ch] || pcue != null && pcue.markCh[ch] ? "M" : "") + (e.gelFlag(ch) ? "G" : "");
        if (!flags.isEmpty()) {
            boolean man = tMan || e.progAssert[ch] || e.progMark[ch] || e.gelFlag(ch);
            text(flags, x0 + 0.15, s1 - 0.66 * z, 0.3 * z, man ? C_MANUAL : C_UP);
        }
        // CP2: "c" a color path on the channel: red while set by hand (until recorded), blue once in the cue that is playing
        if (e.progPath[ch] != 0 || e.pathInCue(ch)) {
            text("c", x0 + 0.15 + (flags.isEmpty() ? 0 : tw(flags, 0.3 * z) + 0.05), s1 - 0.66 * z, 0.3 * z, e.progPath[ch] != 0 ? C_MANUAL : C_UP);
        }
        if (!DeskLayout.tall(e, ch) || s1 - s0 < 2.6 * z) {
            return; // intensity only, or the 100 Channel Display Mode's short rows
        }
        // Focus, Color, Beam rows: palette reference, the value when the category agrees, "+" when its parameters differ
        int[][] cats = {{DeskEngine.PAN, DeskEngine.TILT}, {DeskEngine.RED, DeskEngine.GREEN, DeskEngine.BLUE},
            {DeskEngine.FOCUS, DeskEngine.GOBO, DeskEngine.IRIS, DeskEngine.EDGE, DeskEngine.FROST, DeskEngine.STROBE, DeskEngine.GOBOROT, DeskEngine.PRISM, DeskEngine.PRISMROT, DeskEngine.ANIM, DeskEngine.ANIMROT, DeskEngine.THRUST_A, DeskEngine.ANGLE_A,
                DeskEngine.THRUST_B, DeskEngine.ANGLE_B, DeskEngine.THRUST_C, DeskEngine.ANGLE_C, DeskEngine.THRUST_D, DeskEngine.ANGLE_D, DeskEngine.FRAMEROT}};
        for (int k = 0; k < 3; k++) {
            String v = null;
            int color = C_DEFAULT, ref = -2;
            boolean differ = false, staged = false;
            int first = Integer.MIN_VALUE;
            for (int q : cats[k]) {
                if (!e.fixture(ch).has(q)) {
                    continue;
                }
                if (e.blind) {
                    // Blind: the target's value (a palette / sub: only what it holds)
                    int bv = e.blindValue(ch, q);
                    if (bv < 0) {
                        continue;
                    }
                    differ |= first != Integer.MIN_VALUE && first != bv;
                    first = first == Integer.MIN_VALUE ? bv : first;
                    ref = -1;
                    color = byTypeColor(e, ch, q, e.blindHas(ch, q) ? C_UP : color == C_DEFAULT ? C_TRACK : color);
                    continue;
                }
                int val = e.stagedParam(ch, q) >= 0 ? e.stagedParam(ch, q) : Math.round(e.paramLive(ch, q));
                staged |= e.stagedParam(ch, q) >= 0;
                differ |= first != Integer.MIN_VALUE && first != val;
                first = first == Integer.MIN_VALUE ? val : first;
                int r = e.progP[ch][q] >= 0 ? e.progRef[ch][1 + q] : -1;
                ref = ref == -2 ? r : ref == r ? ref : -1;
                if (e.progP[ch][q] >= 0) {
                    color = e.manualUpdated(ch, q) ? C_TRACK : C_MANUAL;
                } else if (color != C_MANUAL && e.playCue() != null) {
                    int pc = paramColor(e, ch, q);
                    color = pc == C_UP ? C_UP : color == C_DEFAULT ? pc : color;
                }
            }
            if (first == Integer.MIN_VALUE) {
                continue;
            }
            v = ref >= 0 && !e.dataShown() ? refText(ref) : differ ? "+" : Integer.toString(first);
            textC(v, x0, x1, s1 - (1.32 + k * 0.5) * ts, 0.36 * ts, staged ? C_STAGED : color);
        }
    }

    /** "IP 1", "FP 2", "CP 3", "BP 4", "Pr 5": a palette reference, its label when it has one. */
    private static DeskEngine refEngine;

    private static String refText(int ref) {
        String[] pre = {"IP", "FP", "CP", "BP", "Pr"};
        String r = pre[Math.min(4, DeskEngine.refKind(ref))] + " " + DeskEngine.tname(DeskEngine.refNum(ref));
        if (refEngine != null && refEngine.refLabels) {
            // Live config: Show Reference Labels: the palette's label instead of its number, when it has one
            String[] key = {"IP", "FP", "CP", "BP", "PRESET"};
            String lb = refEngine.labels.getOrDefault(key[Math.min(4, DeskEngine.refKind(ref))] + " " + DeskEngine.refNum(ref), "");
            if (!lb.isEmpty()) {
                return lb;
            }
        }
        return r;
    }

    /** A parameter set in the cue that is playing: blue; set in an earlier cue and tracked: magenta; never set by any cue
     * (the fixture's default): grey. */
    private static int paramColor(DeskEngine e, int ch, int q) {
        DeskEngine.Cue c = e.playCue();
        int i = ch * DeskEngine.NP + q;
        if (c == null) {
            return C_DEFAULT;
        }
        if (c.explP[i]) {
            return C_UP;
        }
        for (DeskEngine.Cue p : e.playCues().headMap(e.playKey, false).values()) {
            if (p.explP[i]) {
                return C_TRACK;
            }
        }
        return C_DEFAULT;
    }

    private static int lighter(int argb) {
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        return 0xFF000000 | (r + (255 - r) / 2) << 16 | (g + (255 - g) / 2) << 8 | (b + (255 - b) / 2);
    }

    /** T6: Blind on a By Type palette: leader blue, discrete data white, followers magenta; other targets keep {@code base}. */
    private static int byTypeColor(DeskEngine e, int ch, int q, int base) {
        return switch (e.blindRole(ch, q)) {
            case 1 -> C_UP;
            case 2 -> C_BLOCK;
            case 3 -> C_TRACK;
            default -> base;
        };
    }

    private static int intColor(DeskEngine e, int ch, int out) {
        if (e.blind) {
            // Blind colours: a cue's moves blue (up) / green (down), tracked magenta, blocked white; a palette's or sub's data blue
            if (!e.blindKind.equals("CUE")) {
                return byTypeColor(e, ch, DeskEngine.INT, e.blindHas(ch, DeskEngine.INT) ? C_UP : C_DEFAULT);
            }
            DeskEngine.Cue bc = e.blindCues().get(e.blindKey);
            if (bc == null) {
                return C_DEFAULT;
            }
            if (bc.blockedCh[ch] || bc.autoBlk[ch * (DeskEngine.NP + 1)] && bc.expl[ch]) {
                return C_BLOCK;
            }
            if (!bc.expl[ch]) {
                return C_TRACK;
            }
            Integer pk = e.blindCues().lowerKey(e.blindKey);
            int prev = pk == null ? 0 : e.trackedLevel(e.blindCues(), pk, ch);
            return out > prev ? C_UP : out < prev ? C_DOWN : C_TRACK;
        }
        if (e.nulled[ch]) {
            return C_DEFAULT; // {Make Null}: grey, ignored by Record
        }
        if (e.prog[ch] >= 0) {
            return e.manualUpdated(ch, DeskEngine.INT) ? C_TRACK : C_MANUAL;
        }
        if (e.sub(ch) > e.base(ch)) {
            return C_SUB;
        }
        DeskEngine.Cue c = e.playCue();
        if (c == null) {
            return C_DEFAULT;
        }
        if (c.blockedCh[ch] || c.autoBlk[ch * (DeskEngine.NP + 1)] && c.expl[ch]) {
            return C_BLOCK; // held by the cue's Block flag, or an AutoBlock (underscored)
        }
        if (!c.expl[ch]) {
            return C_TRACK;
        }
        Integer pk = e.playPrev();
        int prev = pk == null ? 0 : e.trackedLevel(e.playCues(), pk, ch);
        return out > prev ? C_UP : out < prev ? C_DOWN : C_TRACK;
    }

    // Eos value colours (support article "Color and Text Indicators on Channels/Tombstones")
    private static int C_TRACK = 0xFFE040E0;
    private static final int C_STAGED = 0xFFF08A20;
    private static final int C_MANUAL = 0xFFC80000, C_UP = 0xFF2E9BFF, C_DOWN = 0xFF7EE02A, C_SUB = 0xFFF0E030,
            C_BLOCK = 0xFFFFFFFF, C_DEFAULT = 0xFF8A8A94;

    private static boolean manualAny(DeskEngine e) {
        for (int ch = 0; ch < DeskEngine.CHANNELS; ch++) {
            if (e.prog[ch] >= 0) {
                return true;
            }
        }
        return false;
    }

    static String statusValue(DeskEngine e, DeskEngine.Cue c, String col) {
        return switch (col) {
            case "Cue" -> (e.viewList() == 1 ? "" : e.viewList() + "/") + DeskEngine.cueName(e.selCue >= 0 && e.viewCues().containsKey(e.selCue) ? e.selCue : e.viewCurrent());
            case "Int Up" -> time(c.up);
            case "Int Down" -> time(c.down);
            case "Dur" -> time(c.delay + Math.max(Math.max(c.up, c.down), Math.max(c.ftime, Math.max(c.ctime, c.btime))));
            case "Focus" -> time(c.ftime >= 0 ? c.ftime : c.up);
            case "Color" -> time(c.ctime >= 0 ? c.ctime : c.up);
            case "Beam" -> time(c.btime >= 0 ? c.btime : c.up);
            case "P" -> c.parts.isEmpty() ? "" : Integer.toString(c.parts.size());
            case "Mv" -> Integer.toString(c.moves());
            case "R" -> c.rate == 100 ? "" : c.rate + "%";
            case "Label" -> c.label;
            case "FX" -> c.fxText();
            case "M" -> e.g4.markFlag(c);
            case "B" -> c.blocked ? "B" : anyBlock(c) ? "b" : c.iblock ? "I" : "";
            case "A" -> c.asserted ? "A" : "";
            case "Fw/Hg" -> c.follow >= 0 ? "F" + time(c.follow) : c.hang != -1 ? "H" + time(c.hang) : "";
            case "Rate" -> c.rate == 100 ? "" : c.rate + "%";
            case "Curve" -> c.curve < 0 ? "" : Integer.toString(c.curve >= 1000 ? c.curve - 1000 : 901 + c.curve);
            case "Link" -> c.linkKey < 0 ? "" : DeskEngine.cueName(c.linkKey);
            case "Loop" -> c.loop < 0 ? "" : c.loop == 0 ? "Inf" : Integer.toString(c.loop);
            default -> "";
        };
    }

    private static String time(int tenths) {
        if (Math.abs(tenths) >= 600) {
            // a minute or more as Eos writes it: 1:15
            int t = Math.abs(tenths), m = t / 600, sec = t % 600;
            return (tenths < 0 ? "-" : "") + m + ":" + (sec / 10 < 10 ? "0" : "") + (sec % 10 == 0 ? Integer.toString(sec / 10) : String.format("%.1f", sec / 10F));
        }
        return tenths % 10 == 0 ? Integer.toString(tenths / 10) : String.format("%.1f", tenths / 10F);
    }

    /** ML Controls: actions for the selected fixtures and the encoders. */
    private static String pname(int q) {
        return q == DeskEngine.INT ? "Intensity" : DeskEngine.PARAMS[q];
    }

    private static int pval(DeskEngine e, int ch, int q) {
        return Math.round(q == DeskEngine.INT ? e.base(ch) : e.paramOut(ch, q));
    }

    /** Eos-style small button: dark grey with a lighter edge. */
    private static void mlBtn(String t, double x0, double x1, double s0, double s1, boolean lit) {
        fl(1, x0, x1, s0, s1, lit ? EOS_AMBER : EOS_EDGE, lit ? 0x3A2810 : EOS_PANEL);
        double size = Math.min(0.42, 0.42 * (x1 - x0 - 0.25) / Math.max(0.01, tw(t, 0.42)));
        textC(t, x0, x1, s1 - (s1 - s0) / 2 + size / 2, size, lit ? ORANGE : TXT);
    }

    // ---- box trees (dev.tonyd365.stagedesk.ui): the same tree is hit-tested by DeskLayout.screen ----

    private interface BoxPaint {
        void paint(DeskEngine e, Box b);
    }

    private static final Map<String, BoxPaint> PAINTERS = new java.util.HashMap<>();


    static {
        // Split PSD: the active cue (with its fade counting) and the pending cue
        PAINTERS.put("psdStatus", (e, b) -> {
            double w = (b.x1 - b.x0) / 2, h = b.s1 - b.s0;
            var vc = e.viewCues();
            int cur = e.viewCurrent();
            Integer pend = e.viewList() == e.list ? e.pending() : null;
            for (int side = 0; side < 2; side++) {
                double x0 = b.x0 + side * w, x1 = x0 + w - 0.15;
                Integer k = side == 0 ? (cur >= 0 ? cur : null) : pend;
                DeskEngine.Cue c = k == null ? null : vc.get(k);
                boolean running = side == 0 && e.fading() && !e.fades.paused;
                frame(x0, x1, b.s0, b.s1, side == 0 ? (running ? 0xD03030 : EOS_AMBER) : EOS_EDGE, 0x0C0C0E);
                text(side == 0 ? "Active Cue" : "Pending Cue", x0 + 0.4, b.s1 - 0.15, 0.45, GREY);
                if (c == null) {
                    text("-", x0 + 0.4, b.s1 - 0.75, 0.9, DIM);
                    continue;
                }
                text(fit(DeskEngine.cueName(k) + "  " + c.label, 0.9, w - 5), x0 + 0.4, b.s1 - 0.7, 0.9, running ? 0xFFFF5050 : side == 0 ? (0xFF000000 | EOS_AMBER) : TXT);
                int dur = c.delay + Math.max(Math.max(c.up, c.down), Math.max(c.ftime, Math.max(c.ctime, c.btime)));
                String t;
                if (running) {
                    float left = e.fades.remaining();
                    float total = Math.max(0.1F, dur / 10F);
                    t = e.psdCountdown ? "-" + String.format("%.1f", left) : String.format("%.1f", Math.max(0, total - left)) + " / " + time(dur);
                    double frac = Math.max(0, Math.min(1, 1 - left / total));
                    rect(x0 + 0.4, x1 - 0.4, b.s0 + 0.35, b.s0 + 0.55, EOS_EDGE_DIM);
                    rect(x0 + 0.4, x0 + 0.4 + (x1 - x0 - 0.8) * frac, b.s0 + 0.35, b.s0 + 0.55, 0xFFD04040);
                } else {
                    t = time(dur) + " s";
                }
                textR(t, x1 - 0.4, b.s1 - 0.7, 0.9, running ? 0xFFFF5050 : TXT);
                String det = "Up " + time(c.up) + "  Down " + time(c.down) + (c.delay > 0 ? "  Delay " + time(c.delay) : "")
                        + (c.follow >= 0 ? "  Follow " + time(c.follow) : c.hang != -1 ? "  Hang " + time(c.hang) : "");
                text(fit(det, 0.5, w - 1), x0 + 0.4, b.s1 - 1.75, 0.5, GREY);
            }
        });
        // Fader Display: ten faders of the page
        PAINTERS.put("psdFaders", (e, b) -> {
            double rh = Math.min(DisplayRenderer.PSD_ROW_H, (b.s1 - b.s0 - 0.8) / 10);
            int keep = e.faderMode;
            for (int r = 0; r < 10; r++) {
                double s1 = b.s1 - 0.2 - r * rh;
                textC(Integer.toString(r + 1), b.x0, b.x0 + DisplayRenderer.PSD_CARD_X0, s1 - rh / 2 - 0.17, 0.42, ORANGE);
                for (int k = 0; k < 10; k++) {
                    int g = r * 10 + k, pg = g / DeskEngine.FADERS;
                    double x = b.x0 + DisplayRenderer.PSD_CARD_X0 + k * DisplayRenderer.PSD_CARD_PITCH;
                    if (pg < 2) {
                        e.faderMode = 3 + pg; // the card of fader g on its own fader page
                        psdCard(e, g % DeskEngine.FADERS, x, x + DisplayRenderer.PSD_CARD_W, s1 - rh + 0.06, s1);
                        e.faderMode = keep;
                    } else {
                        frame(x, x + DisplayRenderer.PSD_CARD_W, s1 - rh + 0.06, s1, 0x3A3320, 0x000000);
                    }
                }
            }
            psdFLabels(b.x0, b.s1 - 0.2 - 10 * rh - 0.45);
        });
        // Direct Selects: gold outline = the target is on the command line, solid grey = it holds all the selected channels
        PAINTERS.put("vfKey", (e, b) -> {
            String t = (String) b.data;
            boolean on = t.startsWith("*");
            frame(b.x0, b.x1, b.s0, b.s1, on ? EOS_AMBER : EOS_EDGE, 0x141414);
            String l = on ? t.substring(1) : t.equals("^") ? "\u25B3" : t.equals("v") ? "\u25BD" : t;
            textC(l, b.x0, b.x1, (b.s0 + b.s1) / 2 + 0.14, t.length() == 1 ? 0.5 : 0.32, on ? ORANGE : TXT);
        });
        PAINTERS.put("fcBar", (e, b) -> {
            double s = b.s1;
            text("Page", b.x0 + 0.1, s - 0.25, 0.36, TXT);
            // Eos: the arrows are boxed keys
            for (double[] k : new double[][] {{2.0, 2.95}, {3.05, 4.0}, {6.6, 7.55}, {7.65, 8.6}}) {
                frame(k[0], k[1], s - 0.7, s - 0.05, 0x2A2E36, 0x1E222A);
            }
            textC("<<", 2.0, 2.95, s - 0.22, 0.42, TXT);
            textC("<", 3.05, 4.0, s - 0.22, 0.42, TXT);
            frame(4.2, 6.4, s - 0.65, s - 0.05, EOS_EDGE, 0x000000);
            textC(Integer.toString((Integer) b.data), 4.2, 6.4, s - 0.22, 0.36, TXT);
            textC(">", 6.6, 7.55, s - 0.22, 0.42, TXT);
            textC(">>", 7.65, 8.6, s - 0.22, 0.42, TXT);
            frame(38.0, 45.6, s - 0.65, s - 0.05, 0x141414, 0x141414);
            textC("Main Fader", 38.0, 45.6, s - 0.22, 0.36, TXT);
        });
        PAINTERS.put("fcPage", (e, b) -> textC("Page " + b.data, b.x0, b.x1, b.s1 - 0.2, 0.4, TXT));
        PAINTERS.put("fcCard", (e, b) -> {
            int sub = (Integer) b.data;
            double x0 = b.x0, x1 = b.x1, s = b.s1;
            double[] z = dev.tonyd365.stagedesk.ui.Tabs.FC_ZONE;
            boolean pb = sub < e.fpb.length && e.fpb[sub] != null;
            int on = 0;
            for (byte v : e.subContent[sub]) {
                on += v != 0 ? 1 : 0;
            }
            boolean mapped = on > 0 || pb || e.subPal.containsKey(sub) || !e.subLabel(sub).isEmpty();
            int edge = mapped ? 0x99731A : EOS_EDGE_DIM;
            frame(x0, x1, b.s0, s, edge, 0x000000);
            // header: "S n label", bump mode at the right
            // Eos: the header is two boxes, name and bump mode
            frame(x0 + 0.04, x1 - 1.0, s - z[0] + 0.02, s - 0.04, edge, 0x1E1E1E);
            frame(x1 - 0.96, x1 - 0.04, s - z[0] + 0.02, s - 0.04, edge, 0x1E1E1E);
            textC(fit((mapped ? "S " + (sub + 1) + " " + e.subLabel(sub) : "unmapped").trim(), 0.3, x1 - x0 - 1.2), x0, x1 - 1.0, s - 0.18, 0.3, TXT);
            textR(DeskEngine.SUB_BTN[Math.max(0, Math.min(DeskEngine.SUB_BTN.length - 1, e.subBumpMode[sub]))], x1 - 0.12, s - 0.18, 0.28, TXT);
            double y = s - z[0];
            text(e.subInhibit[sub] ? "Inhib" : "Add HTP", x0 + 0.12, y - 0.18, 0.3, TXT);
            y -= z[1];
            // level ticks with the level
            for (int t = 0; t <= 10; t++) {
                double tx = x0 + 0.15 + (x1 - x0 - 0.3) * t / 10;
                rect(tx - 0.015, tx + 0.015, y - z[2] + 0.2, y - z[2] + (t % 5 == 0 ? 0.55 : 0.4), EOS_EDGE_DIM);
            }
            double lx = x0 + 0.15 + (x1 - x0 - 0.3) * e.subLevel[sub] / 100.0;
            rect(x0 + 0.15, lx, y - z[2] + 0.12, y - z[2] + 0.18, mapped ? 0xC8901E : EOS_EDGE_DIM);
            y -= z[2];
            frame(x0 + 0.08, x1 - 0.08, y - z[3] + 0.08, y - 0.08, EOS_EDGE_DIM, 0x10161F);
            // a padlock at the left, as Eos
            frame(x0 + 0.2, x0 + 0.5, y - z[3] / 2 - 0.2, y - z[3] / 2 + 0.05, TXT, TXT);
            frame(x0 + 0.26, x0 + 0.44, y - z[3] / 2 + 0.05, y - z[3] / 2 + 0.25, TXT, 0x10161F);
            textC((on > 0 ? on + " ch  " : "") + "Load", x0, x1, y - z[3] / 2 + 0.14, 0.32, TXT);
            y -= z[3];
            String type = DeskEngine.FT_NAMES[pb ? e.pbType(e.fpb[sub]) : e.fType[sub]];
            text((sub / 10 + 1) + "/" + (sub % 10 + 1), x0 + 0.12, y - 0.3, 0.3, TXT);
            textC(type, x0, x1, y - z[4] + 0.3, 0.32, TXT);
            y -= z[4];
            frame(x0 + 0.08, x1 - 0.08, y - z[5] + 0.08, y - 0.08, EOS_EDGE_DIM, 0x10161F);
            textC(DeskEngine.FB_NAMES[e.fBtnA[sub]], x0, x1, y - z[5] / 2 + 0.14, 0.32, TXT);
            y -= z[5];
            frame(x0 + 0.08, x1 - 0.08, y - z[6] + 0.08, y - 0.08, EOS_EDGE_DIM, 0x10161F);
            textC(DeskEngine.FB_NAMES[e.fBtnB[sub]], x0, x1, y - z[6] / 2 + 0.14, 0.32, TXT);
        });
        PAINTERS.put("dsChoice", (e, b) -> {
            int i = (Integer) b.data, t = DeskEngine.DS_CHOOSER[i];
            if (t == 12) {
                frame(b.x0, b.x1, b.s0, b.s1, 0x141414, 0x000000); // Custom: outlined only
            } else {
                rect(b.x0, b.x1, b.s0, b.s1, DeskEngine.DS_CHOOSER_RGB[i]);
            }
            String n = DeskEngine.DS_TYPES[t];
            int sp = n.indexOf(' ');
            double mid = (b.s0 + b.s1) / 2;
            if (sp > 0) {
                textC(n.substring(0, sp), b.x0, b.x1, mid + 0.42, 0.42, 0xFFFFFFFF);
                textC(n.substring(sp + 1), b.x0, b.x1, mid - 0.06, 0.42, 0xFFFFFFFF);
            } else {
                textC(n, b.x0, b.x1, mid + 0.18, 0.42, 0xFFFFFFFF);
            }
        });
        PAINTERS.put("dsClose", (e, b) -> {
            frame(b.x0, b.x1, b.s0, b.s1, 0x141414, 0x000000);
            textC("Close", b.x0, b.x1, (b.s0 + b.s1) / 2 + 0.16, 0.38, 0xFFFFFFFF);
        });
        PAINTERS.put("dsType", (e, b) -> {
            int bank = (Integer) b.data;
            frame(b.x0, b.x1, b.s0, b.s1, EOS_EDGE, EOS_PANEL);
            textC(DeskEngine.DS_TYPES[e.dsBanks[bank]], b.x0, b.x1, b.s1 - 0.3, 0.6, ORANGE);
        });
        PAINTERS.put("homeBtn", (e, b) -> {
            Object[] d = (Object[]) b.data;
            boolean on = (Integer) d[1] == 1;
            frame(b.x0, b.x1, b.s0, b.s1, on ? EOS_AMBER : EOS_EDGE, on ? 0x3A2A10 : EOS_PANEL);
            text(fit((String) d[0], 0.6, b.x1 - b.x0 - 0.6), b.x0 + 0.4, b.s1 - 0.3, 0.6, on ? ORANGE : TXT);
        });
        PAINTERS.put("dsPager", (e, b) -> {
            String t = (String) b.data;
            boolean arrow = t.length() == 1;
            if (arrow) {
                frame(b.x0 + 0.1, b.x1 - 0.1, b.s0, b.s1, EOS_EDGE, EOS_PANEL);
            }
            textC(t, b.x0, b.x1, b.s1 - 0.4, arrow ? 0.8 : 0.5, arrow ? TXT : GREY);
        });
        PAINTERS.put("dsCell", (e, b) -> {
            String[] it = (String[]) ((Object[]) b.data)[0];
            int st = e.dsStateKey(it[1]);
            boolean line = e.dsOnLine(it[1]);
            boolean empty = it[1].startsWith("CUSTOMEMPTY");
            frame(b.x0 + 0.1, b.x1 - 0.1, b.s0 + 0.08, b.s1 - 0.08, line ? EOS_AMBER : empty ? EOS_EDGE_DIM : 0x5A5C62, st == 1 ? 0x4A4C52 : empty ? 0x0C0C0E : 0x16171A);
            // two lines: the target and its label (text keeps its size, what does not fit is cut)
            String t = it[0];
            double w = b.x1 - b.x0 - 0.5;
            String a = fit(t, 0.42, w);
            String rest = t.length() > a.length() ? t.substring(a.length()).stripLeading() : "";
            int sp = a.lastIndexOf(' ');
            if (!rest.isEmpty() && sp > 0) {
                rest = a.substring(sp + 1) + (a.substring(sp + 1).isEmpty() ? "" : " ") + rest;
                a = a.substring(0, sp);
            }
            int col = empty ? 0xFF6E737B : line ? (0xFF000000 | EOS_AMBER) : 0xFFD8DCE2;
            text(a, b.x0 + 0.3, b.s1 - 0.25, 0.42, col);
            if (!rest.isEmpty()) {
                text(fit(rest, 0.42, w), b.x0 + 0.3, b.s1 - 0.8, 0.42, col);
            }
        });
        PAINTERS.put("cueHead", (e, b) -> {
            // Eos Expanded Cue List: a grey-blue frame, dark rounded panels for the column groups with vertical grid lines,
            // two-line headers, and the group titles above (LTP over the flags, show control status over Fw/Hg..Rate)
            double bottom = (Double) b.data, rowTop = b.s0 - 0.05;
            double[] x = Tabs.cueX();
            rect(0.3, 45.7, b.s0 - 0.02, rowTop + 0.9, EOS_PANEL); // Eos: #141414 header band over a black body
            int[][] groups = {{1, 5}, {Tabs.CUE_FLAG0, Tabs.CUE_FLAG1}, {Tabs.CUE_FW, Tabs.CUE_LABEL - 1}, {Tabs.CUE_LABEL, Tabs.CUE_LABEL}, {Tabs.CUE_LABEL + 1, Tabs.CUE_LABEL + 3}};
            for (int[] g : groups) {
                rbox(0, x[g[0]] + 0.08, Math.min(45.6, x[g[1] + 1] - 0.08), bottom - 0.05, rowTop, 0.08, 0x000000);
                for (int i = g[0] + 1; i <= g[1]; i++) {
                    if (i < Tabs.CUE_FLAG0 || i > Tabs.CUE_FLAG1) {
                        rl(1, x[i] - 0.03, x[i] + 0.03, bottom - 0.05, rowTop, 0x2E2D3A); // the column's grid line
                    }
                }
            }
            for (int i : new int[] {1, 6, Tabs.CUE_FLAG0, Tabs.CUE_FW, Tabs.CUE_LABEL}) {
                rl(1, x[i] - 0.04, x[i] + 0.04, bottom - 0.15, rowTop + 0.9, 0x5E586B); // group dividers, up into the header
            }
            int hc = 0xFFA59BAA;
            for (int i = 0; i < Tabs.CUE_HEAD.length && x[i] < Tabs.CUE_EDGE; i++) {
                String h = Tabs.CUE_HEAD[i];
                double x0 = x[i], x1 = x[i + 1];
                if (h.equals("MV")) {
                    textC("M", x0, x1, rowTop + 0.66, 0.3, hc); // M over V, as Eos
                    textC("V", x0, x1, rowTop + 0.36, 0.3, hc);
                } else if (h.startsWith("Int ")) {
                    textC("Int", x0, x1, rowTop + 0.68, 0.36, hc);
                    textC(h.substring(4), x0, x1, rowTop + 0.34, 0.36, hc);
                } else if (i == 0 || i >= Tabs.CUE_LABEL) {
                    text(h, x0 + 0.2, rowTop + 0.5, 0.36, hc);
                } else {
                    textC(h, x0, x1, rowTop + 0.5, 0.36, hc);
                }
            }
            textC(e.listProp(e.viewList(), DeskEngine.L_HTP) ? "HTP" : "LTP", x[Tabs.CUE_FLAG0], x[Tabs.CUE_FLAG1 + 1], b.s1 - 0.02, 0.32, hc);
            textC("Analog TX/RX  OSC TX/RX", x[Tabs.CUE_FW], x[Tabs.CUE_LABEL], b.s1 - 0.02, 0.32, hc);
        });
        PAINTERS.put("cueRow", (e, b) -> {
            var vc = e.viewCues();
            int vcur = e.viewCurrent(), vl = e.viewList(), k = (Integer) b.data;
            double[] x = Tabs.cueX();
            Integer pend = vl == e.list ? e.pending() : null;
            // the cues inside a scene: from the cue that starts it to the one marked Scene End (or the next scene)
            java.util.Set<Integer> sceneRows = new java.util.HashSet<>();
            boolean inScene = false;
            for (var sc : vc.entrySet()) {
                if (!sc.getValue().scene.isEmpty()) {
                    inScene = true;
                }
                if (inScene) {
                    sceneRows.add(sc.getKey());
                }
                if (sc.getValue().sceneEnd) {
                    inScene = false;
                }
            }
            DeskEngine.Cue c = vc.get(k);
            boolean isCur = k == vcur, running = isCur && e.fading() && !e.fades.paused;
            double s = b.s1, r0 = s - CUE_ROW_H + 0.08, r1 = s - 0.08, mid = (r0 + r1) / 2;
            if (isCur) {
                // the current cue: a lighter band across the row, its number in a yellow pill (red while it fades)
                rl(2, x[1], b.x1 - 0.05, r0 - 0.02, r1 + 0.02, running ? 0x4A2424 : 0x4A4936);
                rbox(3, 0.45, x[1] - 0.15, r0 + 0.02, r1 - 0.02, 0.2, running ? 0xE04040 : 0xF2C82A);
            }
            if (k == e.selCue) {
                // selected (not current): a gold outline
                rl(5, 0.35, b.x1 - 0.05, r0 - 0.04, r0, EOS_AMBER);
                rl(5, 0.35, b.x1 - 0.05, r1, r1 + 0.04, EOS_AMBER);
                rl(5, 0.35, 0.39, r0, r1, EOS_AMBER);
                rl(5, b.x1 - 0.09, b.x1 - 0.05, r0, r1, EOS_AMBER);
            }
            int color = running ? 0xFFFF5050 : isCur ? 0xFFF4CC30 : TXT;
            boolean manRun = k == e.manualCue() && vl == e.list;
            String[] cells = psdCells(e, vc, vl, k, running, manRun);
            if (!c.scene.isEmpty()) {
                // a scene starts here: a green bar above the cue, with its name
                rl(5, 0.3, 45.7, s - 0.12, s - 0.02, 0x30C048);
                text(c.scene, 30.5, s + 0.05, 0.32, 0xFF30C048);
            }
            if (sceneRows.contains(k)) {
                rl(5, 0.3, 0.42, s - CUE_ROW_H + 0.06, s - 0.02, 0x30C048); // inside a scene
            }
            if (c.sceneEnd) {
                // {Scene End}: the scene's bar closes under this cue
                rl(5, 0.3, 45.7, s - CUE_ROW_H + 0.02, s - CUE_ROW_H + 0.12, 0x30C048);
            }
            // the cue number: big and white; on its pill dark
            String cn = cells[0];
            text(fit(cn, 0.5, x[1] - x[0] - 0.4), x[0] + 0.3, mid + 0.26, 0.5, isCur ? (running ? 0xFFFFFFFF : 0xFF2A2200) : 0xFFF4F4F8);
            if (!c.parts.isEmpty()) {
                text(Integer.toString(c.parts.size()), x[0] + 0.4 + tw(cn, 0.5), s - 0.08, 0.26, isCur ? 0xFF2A2200 : DIM); // parts
            }
            // Int Up / Int Down: one rounded box over both columns when they are the same, else one box each
            int boxEdge = isCur ? 0xF4CC30 : 0xC8CCD8, boxFill = isCur ? 0x2C2B20 : 0x101016;
            int tcol = manRun ? 0xFFFF5050 : color;
            if (cells[1].equals(cells[2])) {
                rbox(3, x[1] + 0.25, x[3] - 0.25, r0 + 0.08, r1 - 0.08, 0.2, boxEdge);
                rbox(4, x[1] + 0.33, x[3] - 0.33, r0 + 0.16, r1 - 0.16, 0.15, boxFill);
                textC(cells[1], x[1], x[3], mid + 0.21, 0.42, tcol);
            } else {
                for (int i = 1; i <= 2; i++) {
                    rbox(3, x[i] + 0.15, x[i + 1] - 0.15, r0 + 0.08, r1 - 0.08, 0.2, boxEdge);
                    rbox(4, x[i] + 0.23, x[i + 1] - 0.23, r0 + 0.16, r1 - 0.16, 0.15, boxFill);
                    textC(fit(cells[i], 0.42, x[i + 1] - x[i] - 0.5), x[i], x[i + 1], mid + 0.21, 0.42, tcol);
                }
            }
            if (c.delay > 0) {
                text(time(c.delay), x[1] + 0.3, s - 0.06, 0.26, DIM); // the delay, small
            }
            for (int i = 3; i < cells.length && x[i] < Tabs.CUE_EDGE; i++) {
                int col = color;
                if (i == Tabs.CUE_ALERT) {
                    int[] al = e.alertState(k);
                    col = al[0] == 2 ? 0xFFFF5050 : al[0] == 4 ? 0xFFF0B030 : al[0] == 5 ? 0xFF50D060 : col; // red learning, gold under 5 s, green at 0
                }
                if (i >= 3 && i <= 6 && manRun) {
                    col = 0xFFFF5050; // the faders are running this cue
                }
                String t = cells[i];
                boolean under = t.startsWith("_");
                if (under) {
                    t = t.substring(1);
                }
                double w = x[i + 1] - x[i];
                if (i >= Tabs.CUE_LABEL) {
                    text(fit(t, 0.42, Math.min(x[i + 1], 45.6) - x[i] - 0.4), x[i] + 0.2, mid + 0.21, 0.42, col);
                } else {
                    t = fit(t, 0.62, w - 0.1);
                    textC(t, x[i], x[i + 1], mid + 0.21, 0.42, col);
                }
                if (under && !t.isEmpty()) {
                    // underlined: an AutoBlock the system applied
                    double tw = tw(t, 0.62), cx = (x[i] + x[i + 1]) / 2;
                    rl(5, cx - tw / 2, cx + tw / 2, mid - 0.4, mid - 0.34, 0xF4F4F8);
                }
            }
            if (pend != null && k == pend && !isCur) {
                text("pending", b.x1 - 0.2 - tw("pending", 0.26), s - 0.08, 0.26, DIM);
            }
        });
        // Eos PSD foot: "Master:" with the list and its master level, and on the right the current and the next cue
        PAINTERS.put("psdMaster", (e, b) -> {
            // Eos Master strip (MEASURE-psd-faders.md): "Master:", the list and its level, the current and next cue, then the page's
            // ten fader cards with the fader page at the left and F1..F10 under them
            if (!e.g4.cfgOn(Displays.PSD, "master")) {
                return; // PSD configuration: Display Master Playback Status off
            }
            rbox(0, b.x0, b.x1, b.s0, b.s1, 0.25, 0x5A5968);
            rbox(1, b.x0 + 0.08, b.x1 - 0.08, b.s0 + 0.08, b.s1 - 0.08, 0.2, 0x24232D);
            double t = b.s1, mid = t - 0.75;
            text("Master:", b.x0 + 1.4, mid - 0.05, 0.4, 0xFFA59BAA);
            int vl = e.viewList();
            String ll = e.labels.getOrDefault("LIST " + vl, "");
            text("List " + vl + (ll.isEmpty() ? "" : ": " + ll), b.x0 + 6.6, mid + 0.25, 0.3, 0xFFA59BAA);
            text(e.master + "%", b.x0 + 6.6, mid - 0.22, 0.42, 0xFFF4CC30);
            int cur = e.viewCurrent();
            Integer pend = vl == e.list ? e.pending() : null;
            boolean running = e.fading() && !e.fades.paused;
            double px0 = b.x0 + 18.86, px1 = b.x0 + 22.4, r0 = mid - 0.4, r1 = mid + 0.34;
            rbox(2, px0, px1, r0, r1, 0.2, running ? 0xE04040 : 0xF2C82A);
            rbox(2, px1 + 0.1, b.x0 + 26.0, r0, r1, 0.2, 0x000000);
            text(cur >= 0 ? DeskEngine.cueName(cur) : "", px0 + 0.4, mid + 0.12, 0.42, running ? 0xFFFFFFFF : 0xFF2A2200);
            text(pend != null ? DeskEngine.cueName(pend) : "", px1 + 0.5, mid + 0.12, 0.42, 0xFFF4F4F8);
            double c1 = t - 1.76, c0 = t - 3.01;
            rl(2, b.x0 + 0.3, b.x1 - 0.3, c0 - 0.05, c1 + 0.05, 0x000000);
            textC(Integer.toString(e.psdFaderPage + 1), b.x0, b.x0 + DisplayRenderer.PSD_CARD_X0, (c0 + c1) / 2 - 0.17, 0.42, ORANGE);
            for (int k = 0; k < 10; k++) {
                double x = b.x0 + DisplayRenderer.PSD_CARD_X0 + k * DisplayRenderer.PSD_CARD_PITCH;
                psdCard(e, e.psdFaderPage * 10 + k, x, x + DisplayRenderer.PSD_CARD_W, c0, c1);
            }
            psdFLabels(b.x0, t - 3.45);
        });
    }

    /** Eos PSD fader cards, in display units (0.0568 u per manual pixel): page column 3.07 wide, cards 3.41 at a 3.69 pitch. */
    static final double PSD_CARD_X0 = 3.18, PSD_CARD_W = 3.41, PSD_CARD_PITCH = 3.69, PSD_ROW_H = 1.16;

    private static void psdFLabels(double x0, double s) {
        for (int k = 0; k < 10; k++) {
            double x = x0 + PSD_CARD_X0 + k * PSD_CARD_PITCH;
            textC("F" + (k + 1), x, x + PSD_CARD_W, s, 0.42, TXT); // Eos: white, larger
        }
    }

    /** One PSD fader card: coloured by type (green playback, yellow sub, red inhibitive, orange palette / preset), the left bar,
     * S / CL number at the top right, the label, the small level bar and the level; SD-1's mismatch arrow when the fader is away. */
    private static void psdCard(DeskEngine e, int f, double x0, double x1, double s0, double s1) {
        Object[] fi = faderInfo(e, f);
        String head = (String) fi[0], label = (String) fi[1];
        int lvl = (Integer) fi[2], col = (Integer) fi[3];
        boolean used = col != EOS_EDGE_DIM;
        boolean pb = col == 0x30C048, inh = col == 0xC02020;
        int fill = !used ? 0x000000 : pb ? 0x0C2412 : inh ? 0x4A1010 : 0x0C0C0C;
        fl(3, x0, x1, s0, s1, used ? col : 0x3A3320, fill);
        if (used) {
            rl(4, x0, x0 + 0.1, s0, s1, col);
        }
        if (!head.isEmpty()) {
            String h = pb ? "CL " + head : e.faderMode < 3 ? head : "S " + head;
            textR(h, x1 - 0.1, s1 - 0.22, 0.24, used ? TXT : DIM);
        }
        if (!label.isEmpty()) {
            textC(fit(label, 0.28, x1 - x0 - 0.4), x0, x1, (s0 + s1) / 2 - 0.05, 0.28, TXT);
        }
        if (used) {
            rl(4, x0 + 0.25, x0 + 0.25 + (x1 - x0 - 0.5) * lvl / 100.0, s0 + 0.08, s0 + 0.16, col);
            text(lvl + "%", x0 + 0.2, s0 + 0.42, 0.22, 0xFF000000 | col);
        }
        if (e.faderMismatch(f) != 0) {
            matchArrow(2, x1 - 0.35, s0 + 0.3, 0.2, e.faderMismatch(f));
        }
    }

    static {
        PAINTERS.put("fader", (e, b) -> {
            int f = (Integer) b.data, i = Math.max(0, e.faderMode - 3) * DeskEngine.FADERS + f;
            double x = b.x0, w = b.x1 - b.x0, s0 = b.s0, fdh = b.s1 - b.s0;
            // Eos fader card (MEASURE-faders.md): label box ("S n" top right, label, amber tick at the left when loaded), the load
            // button with its triangle, the level in %, a navy track on grid lines with a grey-edged handle, Group/Assert and Bump
            int lvl = e.subBump[i] ? 100 : e.subLevel[i];
            String sl = e.subLabel(i);
            boolean has = !sl.isEmpty() || e.subPal.containsKey(i) || i < e.fpb.length && e.fpb[i] != null || lvl > 0;
            double s1 = s0 + fdh, t0 = s0 + Tabs.FD_FOOT, t1 = s1 - Tabs.FD_HEAD, cx = x + w / 2;
            int edge = has ? 0x99731A : EOS_EDGE_DIM;
            frame(x, x + w, s1 - 1.35, s1, edge, 0x000000);
            if (has) {
                rect(x + 0.06, x + 0.18, s1 - 1.3, s1 - 0.9, 0xC8901E);
            }
            textR("S " + (i + 1), x + w - 0.08, s1 - 0.3, 0.3, TXT);
            if (!sl.isEmpty()) {
                textC(fit(sl, 0.36, w - 0.3), x, x + w, s1 - 0.82, 0.36, TXT);
            }
            frame(x, x + w, s1 - 2.6, s1 - 1.4, edge, 0x10161F);
            textC("\u25BD", x, x + w, s1 - 1.75, 0.6, TXT);
            textC(lvl + "%", x, x + w, s1 - 2.95, 0.45, TXT);
            for (int g = 1; g < 4; g++) {
                double gy = t0 + (t1 - t0) * g / 4;
                rl(1, x, x + w, gy - 0.01, gy + 0.01, 0x2A2E36);
            }
            rect(cx - 0.27, cx + 0.27, t0, t1, 0x1E3048);
            double c = t0 + (t1 - t0) * lvl / 100.0;
            if (has && lvl > 0) {
                rectOver(cx - 0.27, cx + 0.27, t0, c, 0x9A6A14);
            }
            // Eos fader colours: red inhibitive subs, amber additive subs, green playbacks, orange presets and palettes; blue-grey unmapped
            int knob = !has ? 0x2E4A66 : e.subPal.containsKey(i) ? 0xE07820 : i < e.fpb.length && e.fpb[i] != null ? 0x30C048 : e.subInhibit[i] ? 0xE03030 : 0xC8901E;
            face(cx - 0.47, cx + 0.47, c - 0.34, c + 0.34, Z - 0.017, 0x9A9AA0);
            face(cx - 0.42, cx + 0.42, c - 0.29, c + 0.29, Z - 0.018, knob);
            rl(3, cx - 0.2, cx + 0.2, c - 0.02, c + 0.02, 0x9A9AA0);
            frame(x, x + w, s0 + 0.62, s0 + 1.15, edge, 0x000000);
            textC("Group/Assert", x, x + w, s0 + 1.02, 0.34, has ? TXT : DIM);
            frame(x, x + w, s0 + 0.05, s0 + 0.57, edge, 0x000000);
            textC("Bump", x, x + w, s0 + 0.45, 0.34, has ? TXT : DIM);
        });
        PAINTERS.put("cdsCell", (e, b) -> {
            int ch = (Integer) b.data;
            double x = b.x0, t = b.s1;
            boolean sel = false;
            for (int i : e.selection) {
                sel |= i == ch;
            }
            frame(x + 0.15, x + 4.45, t - LIST_ROW_H + 0.1, t, sel ? 0xF0D060 : EOS_EDGE_DIM, Math.round(e.output(ch)) > 0 ? 0x22324A : 0x18191C);
            textC("Ch " + (ch + 1), x, x + 4.6, t - 0.3, 0.6, sel ? 0xFFF0D060 : TXT);
        });
        // sACN Output Viewer: patched addresses outlined, the value as a black-to-red ramp, unpatched cells show only their address
        PAINTERS.put("outRow", (e, b) -> {
            byte[] dmx = e.dmx();
            int[] owner = new int[513];
            java.util.Arrays.fill(owner, -1);
            int ubase = e.universe * 512;
            for (int c = 0; c < DeskEngine.CHANNELS; c++) {
                if (e.patch[c] > 0) {
                    for (int i = 0; i < e.fixtureOwn(c).slots().length; i++) {
                        int rel = e.patch[c] + i - ubase;
                        if (rel >= 1 && rel <= 512) {
                            owner[rel] = c;
                        }
                    }
                }
            }
            java.util.Set<Integer> sel = new java.util.HashSet<>();
            for (int c : e.selection) {
                sel.add(c);
            }
            int cols = 32, r = (Integer) b.data, pick = e.outputAddress();
            double w = Tabs.OUT_W, h = b.s1 - b.s0, s = b.s1;
            for (int c = 0; c < cols; c++) {
                int a = r * cols + c, v = Byte.toUnsignedInt(dmx[a]), ch = owner[a + 1];
                double x = Tabs.OUT_X0 + c * w;
                int fill = v == 0 ? 0x000000 : ((40 + v * 215 / 255) << 16) | ((v * 30 / 255) << 8) | (v * 30 / 255);
                if (a + 1 != pick && e.outInRange(a + 1)) {
                    frame(x, x + w, s - h + 0.04, s + 0.04, EOS_AMBER, ch >= 0 ? fill : 0x202428);
                }
                if (a + 1 == pick) {
                    frame(x, x + w, s - h + 0.04, s + 0.04, 0xFFFFFF, ch >= 0 ? fill : 0x202428);
                }
                if (ch >= 0) {
                    // patched cells take the colour of their source (this desk's DMX network)
                    frame(x + 0.04, x + w - 0.04, s - h + 0.08, s, sel.contains(ch) ? 0xF0B030 : SRC_COLOR, fill);
                    textC(Integer.toString(v), x, x + w, s - 0.62, 0.4, v > 160 ? 0xFFFFFFFF : TXT);
                } else if (v > 0) {
                    rect(x + 0.04, x + w - 0.04, s - h + 0.08, s, fill);
                }
                text(Integer.toString(a + 1), x + 0.1, s - 0.12, 0.26, ch >= 0 ? GREY : 0xFF4A4D52);
            }
        });
        PAINTERS.put("aboutBtn", (e, b) -> {
            Object[] d = (Object[]) b.data;
            boolean on = (Boolean) d[1];
            frame(b.x0, b.x1, b.s0, b.s1, on ? EOS_AMBER : EOS_EDGE, on ? 0x3A2A10 : EOS_PANEL);
            textC((String) d[0], b.x0, b.x1, b.s1 - 0.3, 0.5, on ? ORANGE : TXT);
        });
        PAINTERS.put("outBtn", (e, b) -> {
            frame(b.x0, b.x1, b.s0, b.s1, EOS_EDGE, EOS_PANEL);
            textC((String) b.data, b.x0, b.x1, b.s1 - 0.3, 0.6, TXT);
        });
        PAINTERS.put("outCheck", (e, b) -> {
            boolean on = (Boolean) b.data;
            frame(b.x0, b.x0 + 0.9, b.s0 + 0.1, b.s0 + 1.0, EOS_EDGE, 0x000000);
            if (on) {
                rectOver(b.x0 + 0.2, b.x0 + 0.7, b.s0 + 0.3, b.s0 + 0.8, EOS_AMBER);
            }
            text("Follow Command Line", b.x0 + 1.2, b.s1 - 0.15, 0.55, TXT);
        });
        PAINTERS.put("outInfo", (e, b) -> {
            int a = e.outputAddress();
            double x = b.x0, s = b.s1;
            text("Address", x, s, 0.55, ORANGE);
            s -= 0.9;
            if (a < 1) {
                text("none picked", x, s, 0.55, DIM);
            } else {
                int abs = e.universe * 512 + a, ch = e.channelAt(abs), v = Byte.toUnsignedInt(e.dmx()[a - 1]);
                text((e.universe + 1) + "/" + a + "  " + v + " (" + Math.round(v * 100F / 255) + "%)", x, s, 0.55, TXT);
                s -= 0.8;
                if (ch >= 0) {
                    var ft = e.fixture(ch);
                    int[] sl = ft.slots();
                    int q = sl[Math.max(0, Math.min(sl.length - 1, abs - e.patch[ch]))];
                    text("Chan " + (ch + 1) + (sl.length > 1 ? " " + DeskEngine.slotName(q) : ""), x, s, 0.55, TXT);
                    s -= 0.8;
                    text(fit(ft.name(), 0.55, b.x1 - x - 0.2), x, s, 0.55, GREY);
                    s -= 0.8;
                    String lb = e.chanLabel(ch);
                    if (!lb.isEmpty()) {
                        text(fit(lb, 0.55, b.x1 - x - 0.2), x, s, 0.55, GREY);
                        s -= 0.8;
                    }
                } else {
                    text("not patched", x, s, 0.55, DIM);
                    s -= 0.8;
                }
            }
            s -= 0.4;
            text("Sources", x, s, 0.55, ORANGE);
            s -= 0.9;
            int n = 0;
            for (int c = 0; c < DeskEngine.CHANNELS; c++) {
                n += e.patch[c] > 0 ? 1 : 0;
            }
            rect(x, x + 0.6, s - 0.55, s - 0.1, SRC_COLOR);
            text(fit("StageDesk" + (curBe != null && !curBe.netName.isEmpty() ? " (" + curBe.netName + ")" : ""), 0.55, b.x1 - x - 1), x + 0.9, s, 0.55, TXT);
            s -= 0.8;
            text(n + " channels patched", x + 0.9, s, 0.5, GREY);
        });
        // About Channel: patch and type, current value and where it comes from
        PAINTERS.put("aboutChLine", (e, b) -> {
            int ch = e.aboutCh, i = (Integer) b.data;
            var ft = e.fixture(ch);
            String l = switch (i) {
                case 0 -> "Type: " + ft.name() + "    Address: " + (e.patch[ch] > 0 ? DeskEngine.addrStr(e.patch[ch]) : "unpatched");
                case 1 -> "Intensity: " + Math.round(e.output(ch)) + "%    Source: " + e.sourceOf(ch);
                default -> (e.parked[ch] >= 0 || e.parkP[ch] != 0 ? "Parked  " : "") + (e.anyCaptured(ch) ? "Captured  " : "") + (e.anyNulled(ch) ? "Null  " : "")
                        + (e.highlight && java.util.Arrays.stream(e.selection).anyMatch(x -> x == ch) ? "Highlight" : "");
            };
            text(l, 1, b.s1, 0.65, i == 0 ? TXT : GREY);
        });
        PAINTERS.put("aboutParam", (e, b) -> {
            int ch = e.aboutCh, q = (Integer) b.data;
            double s = b.s1;
            text(q == DeskEngine.FOCUS ? "Zoom" : DeskEngine.PARAMS[q], 1, s, 0.55, TXT);
            text(e.stagedParam(ch, q) >= 0 ? Integer.toString(e.stagedParam(ch, q)) : Integer.toString(Math.round(e.paramLive(ch, q))), 12, s, 0.55, e.stagedParam(ch, q) >= 0 ? C_STAGED : TXT);
            text(e.progP[ch][q] >= 0 ? Integer.toString(e.progP[ch][q]) : "", 18, s, 0.55, C_MANUAL);
            text(e.progRef[ch][1 + q] >= 0 ? refText(e.progRef[ch][1 + q]) : "", 24, s, 0.55, C_UP);
        });
        PAINTERS.put("aboutLine", (e, b) -> {
            int i = (Integer) b.data;
            String l = switch (i) {
                case 0 -> "StageDesk SD-1 lighting console";
                case 1 -> "Channels: " + DeskEngine.CHANNELS + "    Faders: " + DeskEngine.FADERS + " x 2 pages";
                case 2 -> "Output: universe " + (e.universe + 1) + " on DMX network \"" + (curBe.netName.isEmpty() ? "none" : curBe.netName) + "\"";
                case 3 -> "Cues: " + e.cues.size() + "    Groups: " + e.groups.size();
                default -> "Grand Master: " + e.grandMaster + "%" + (e.blackout ? "  (Blackout)" : "");
            };
            text(l, 2, b.s1, 0.9, i == 0 ? TXT : GREY);
        });
        // Augment3d: the rig seen from a camera that orbits the stage; fixtures where the world (or the Patch Augment3d tab) puts them,
        // their beams to the floor, players and Focus Points; staged pan and tilt in orange
        PAINTERS.put("view3d", (e, b) -> {
            double[] vp = (double[]) b.data;
            var g = e.g5b;
            frame(vp[0], vp[1], vp[2], vp[3], EOS_EDGE_DIM, 0x08090A);
            double[] fc = g.focus();
            // the floor: dots every two (or four) blocks, the desk at the middle
            int gs = fc[3] > 24 ? 4 : 2;
            for (double gx = Math.floor((fc[0] - fc[3] * 1.2) / gs) * gs; gx <= fc[0] + fc[3] * 1.2; gx += gs) {
                for (double gz = Math.floor((fc[2] - fc[3] * 1.2) / gs) * gs; gz <= fc[2] + fc[3] * 1.2; gz += gs) {
                    double[] q = g.project(gx, dev.tonyd365.stagedesk.desk.Gap5b.FLOOR, gz, vp, fc);
                    if (q[0] > vp[0] + 0.2 && q[0] < vp[1] - 0.2 && q[1] > vp[2] + 0.2 && q[1] < vp[3] - 0.2) {
                        rect(q[0] - 0.05, q[0] + 0.05, q[1] - 0.05, q[1] + 0.05, gx == 0 || gz == 0 ? 0x4A4D55 : 0x2E3036);
                    }
                }
            }
            double[] dq = g.project(0, dev.tonyd365.stagedesk.desk.Gap5b.FLOOR, 0, vp, fc);
            rect(dq[0] - 0.4, dq[0] + 0.4, dq[1] - 0.25, dq[1] + 0.25, 0x8E9BAD);
            textC("desk", dq[0] - 2, dq[0] + 2, dq[1] - 0.3, 0.38, DIM);
            // players (the trackables) and Focus Points
            var tr = e.tracking;
            for (var t : tr.trackables.values()) {
                if (!t.online) {
                    continue;
                }
                double[] q = g.project(t.x - tr.deskX, t.y - tr.deskY, t.z - tr.deskZ, vp, fc);
                if (q[0] > vp[0] + 0.4 && q[0] < vp[1] - 0.4 && q[1] > vp[2] + 0.4 && q[1] < vp[3] - 0.4) {
                    rect(q[0] - 0.3, q[0] + 0.3, q[1] - 0.3, q[1] + 0.3, EOS_AMBER);
                    textC(t.name, q[0] - 4, q[0] + 4, q[1] - 0.35, 0.36, ORANGE);
                }
            }
            for (var en : tr.points.entrySet()) {
                double[] tg = tr.target(en.getValue());
                if (tg == null) {
                    continue;
                }
                double[] q = g.project(tg[0] - tr.deskX, tg[1] - tr.deskY, tg[2] - tr.deskZ, vp, fc);
                if (q[0] > vp[0] + 0.8 && q[0] < vp[1] - 0.8 && q[1] > vp[2] + 0.8 && q[1] < vp[3] - 0.8) {
                    rect(q[0] - 0.6, q[0] + 0.6, q[1] - 0.05, q[1] + 0.05, 0x60D060);
                    rect(q[0] - 0.05, q[0] + 0.05, q[1] - 0.6, q[1] + 0.6, 0x60D060);
                    textC("FP" + en.getKey(), q[0] - 2, q[0] + 2, q[1] - 0.7, 0.36, 0x60D060);
                }
            }
            java.util.List<Integer> placed = g.placed();
            if (placed.isEmpty()) {
                textC("No fixtures on this universe", vp[0], vp[1], (vp[2] + vp[3]) / 2, 0.7, DIM);
                return;
            }
            java.util.Set<Integer> sel = new java.util.HashSet<>();
            for (int i : e.selection) {
                sel.add(i);
            }
            // far to near, so the near ones are over the far ones
            placed.sort((x, y) -> {
                float[] a = g.pos(x), c = g.pos(y);
                return Double.compare(g.project(c[0], c[1], c[2], vp, fc)[2], g.project(a[0], a[1], a[2], vp, fc)[2]);
            });
            int beams = 0;
            for (int ch : placed) {
                float[] p = g.pos(ch);
                double[] q = g.project(p[0], p[1], p[2], vp, fc);
                if (q[0] < vp[0] + 0.5 || q[0] > vp[1] - 0.5 || q[1] < vp[2] + 0.5 || q[1] > vp[3] - 0.5) {
                    continue;
                }
                float lv = e.output(ch) / 100F;
                var ft = e.fixture(ch);
                int c = ft.has(DeskEngine.RED)
                        ? ((int) (e.paramLive(ch, DeskEngine.RED) * 2.55F * lv) << 16) | ((int) (e.paramLive(ch, DeskEngine.GREEN) * 2.55F * lv) << 8) | (int) (e.paramLive(ch, DeskEngine.BLUE) * 2.55F * lv)
                        : ((int) (255 * lv) << 16) | ((int) (235 * lv) << 8) | (int) (190 * lv);
                float pan = ft.has(DeskEngine.PAN) ? e.paramLive(ch, DeskEngine.PAN) : 50, tilt = ft.has(DeskEngine.TILT) ? e.paramLive(ch, DeskEngine.TILT) : 50;
                if ((lv > 0 || sel.contains(ch)) && beams < 150) {
                    beams++;
                    beam3d(g, vp, fc, ch, g.beam(ch, pan, tilt), sel.contains(ch) && lv == 0 ? 0x5A5A40 : (c >> 1) & 0x7F7F7F);
                }
                if (e.staging && (ft.has(DeskEngine.PAN) || ft.has(DeskEngine.TILT))) {
                    // staged pan and tilt, previewed in orange
                    int sp = e.stagedParam(ch, DeskEngine.PAN), st = e.stagedParam(ch, DeskEngine.TILT);
                    if (sp != DeskEngine.STG_NONE || st != DeskEngine.STG_NONE) {
                        beam3d(g, vp, fc, ch, g.beam(ch, sp != DeskEngine.STG_NONE ? sp : pan, st != DeskEngine.STG_NONE ? st : tilt), 0xF08030);
                    }
                }
                if (p.length > 5 && (p[4] != 0 || p[5] != 0)) {
                    // a leaning fixture: its up axis drawn as a short tick
                    double[] u = dev.tonyd365.stagedesk.desk.Gap5b.bodyUp(p);
                    double[] t = g.project(p[0] + u[0] * 0.8, p[1] + u[1] * 0.8, p[2] + u[2] * 0.8, vp, fc);
                    for (int i = 1; i <= 3; i++) {
                        rect(q[0] + (t[0] - q[0]) * i / 3 - 0.07, q[0] + (t[0] - q[0]) * i / 3 + 0.07, q[1] + (t[1] - q[1]) * i / 3 - 0.07, q[1] + (t[1] - q[1]) * i / 3 + 0.07, 0x60A0E0);
                    }
                }
                frame(q[0] - 0.45, q[0] + 0.45, q[1] - 0.45, q[1] + 0.45, sel.contains(ch) ? 0xF0D060 : 0x808080, c == 0 ? 0x1A1A1C : c);
                if (placed.size() <= 120 || sel.contains(ch)) {
                    textC(Integer.toString(ch + 1), q[0] - 1, q[0] + 1, q[1] - 0.5, 0.36, sel.contains(ch) ? 0xFFF0D060 : GREY);
                }
            }
        });
    }

    /** A beam of channel ch drawn as dots from the fixture to the floor (or four blocks out when it points up). */
    private static void beam3d(dev.tonyd365.stagedesk.desk.Gap5b g, double[] vp, double[] fc, int ch, double[] dir, int color) {
        float[] p = g.pos(ch);
        double[] hit = g.floorHit(ch, dir);
        double[] end = hit != null ? hit : new double[] {p[0] + dir[0] * 4, p[1] + dir[1] * 4, p[2] + dir[2] * 4};
        double[] a = g.project(p[0], p[1], p[2], vp, fc), z = g.project(end[0], end[1], end[2], vp, fc);
        double len = Math.hypot(z[0] - a[0], z[1] - a[1]);
        int n = (int) Math.min(30, Math.max(2, len / 0.5));
        for (int i = 1; i <= n; i++) {
            double x = a[0] + (z[0] - a[0]) * i / n, s = a[1] + (z[1] - a[1]) * i / n;
            if (x > vp[0] + 0.2 && x < vp[1] - 0.2 && s > vp[2] + 0.2 && s < vp[3] - 0.2) {
                rect(x - 0.06, x + 0.06, s - 0.06, s + 0.06, color);
            }
        }
        if (hit != null && z[0] > vp[0] + 0.4 && z[0] < vp[1] - 0.4 && z[1] > vp[2] + 0.4 && z[1] < vp[3] - 0.4) {
            rect(z[0] - 0.2, z[0] + 0.2, z[1] - 0.12, z[1] + 0.12, color);
        }
    }

    static {
        PAINTERS.put("tvItem", (e, b) -> {
            DeskLayout.TItem t = (DeskLayout.TItem) b.data;
            ts = 1;
            java.util.Set<Integer> sel = new java.util.HashSet<>();
            for (int i : e.selection) {
                sel.add(i);
            }
            switch (t.kind()) {
                case "tile" -> tile(e, t.ch(), t.x0(), t.x1(), t.s0(), t.s1(), sel.contains(t.ch()));
                case "title" -> {
                    text(DeskEngine.LIBRARY.get(Math.max(0, Math.min(DeskEngine.LIBRARY.size() - 1, t.type()))).name(),
                            t.x0() + 0.1, t.s1() - 0.2, 0.5, TXT);
                }
                case "head" -> {
                    var ft = DeskEngine.LIBRARY.get(Math.max(0, Math.min(DeskEngine.LIBRARY.size() - 1, t.type())));
                    double[] cols = DeskLayout.tableCols(ft, e.g4.tableFold());
                    int[] ps = DeskLayout.tableParams(ft, e.g4.tableFold());
                    fl(0, t.x0(), t.x1(), t.s0() - 0.02, t.s1(), 0x5A5A64, 0x111114);
                    // category names over their columns, then the parameter names
                    String[] cat = {"Focus", "Color", "Beam"};
                    for (int i = 0; i < ps.length; i++) {
                        int c = DeskLayout.colCategory(ps[i]);
                        if (i == 0 || DeskLayout.colCategory(ps[i - 1]) != c) {
                            text(cat[c], cols[2 + i] + 0.1, t.s1() - 0.12, 0.38, GREY);
                        }
                    }
                    String[] h = new String[ps.length + 2];
                    h[0] = "Ch";
                    h[1] = "Intens";
                    for (int i = 0; i < ps.length; i++) {
                        h[2 + i] = ps[i] <= DeskLayout.SUM ? cat[DeskLayout.SUM - ps[i]] : ps[i] == DeskEngine.FOCUS ? "Zoom" : DeskEngine.PARAMS[ps[i]];
                    }
                    for (int i = 0; i < h.length; i++) {
                        textC(fit(h[i], 0.4, cols[i + 1] - cols[i] - 0.1), cols[i], cols[i + 1], t.s1() - 0.72, 0.4, GREY);
                    }
                }
                case "row" -> {
                    int ch = t.ch();
                    var ft = e.fixture(ch);
                    double[] cols = DeskLayout.tableCols(ft, e.g4.tableFold());
                    int[] ps = DeskLayout.tableParams(ft, e.g4.tableFold());
                    boolean sl = sel.contains(ch);
                    int edge = sl ? EOS_AMBER : 0x3A3B42;
                    // Ch cell: the number, bright when patched; selected rows get the gold outline
                    fl(0, cols[0] + 0.05, cols[1] - 0.05, t.s0() + 0.06, t.s1() - 0.06, edge, EOS_PANEL);
                    textC(Integer.toString(ch + 1), cols[0], cols[1], t.s1() - 0.3, 0.45,
                            sl ? 0xFFF0F0F0 : e.patch[ch] > 0 ? 0xFFC8C8D0 : 0xFF5A5A64);
                    fl(0, cols[1] + 0.05, cols[2] - 0.05, t.s0() + 0.06, t.s1() - 0.06, edge, 0x000000);
                    int out = level(e, ch);
                    boolean data = out > 0 || e.prog[ch] >= 0;
                    if (data) {
                        int ref = e.prog[ch] >= 0 ? e.progRef[ch][0] : -1;
                        textC(ref >= 0 && !e.dataShown() ? refText(ref) : out >= 100 ? "FL" : Integer.toString(out), cols[1], cols[2], t.s1() - 0.3, 0.45,
                                intColor(e, ch, out));
                    }
                    for (int i = 0; i < ps.length; i++) {
                        int q = ps[i];
                        double x0 = cols[2 + i] + 0.05, x1 = cols[3 + i] - 0.05;
                        fl(0, x0, x1, t.s0() + 0.06, t.s1() - 0.06, edge, 0x000000);
                        if (q <= DeskLayout.SUM) {
                            // a collapsed category: one "*" when any of its parameters is not at default, in the strongest state's colour
                            int sc = DeskLayout.SUM - q, best = -1, bestColor = C_DEFAULT;
                            for (int pq = 0; pq < DeskEngine.NP; pq++) {
                                if (DeskEngine.categoryOf(pq) != sc || !ft.has(pq)) {
                                    continue;
                                }
                                boolean man = !e.blind && e.progP[ch][pq] >= 0;
                                boolean nonDef = e.blind ? e.blindHas(ch, pq) : man || Math.round(e.paramLive(ch, pq)) != DeskEngine.HOME[pq];
                                if (!nonDef) {
                                    continue;
                                }
                                int rank = man ? 2 : 1;
                                if (rank > best) {
                                    best = rank;
                                    bestColor = man ? (e.manualUpdated(ch, pq) ? C_TRACK : C_MANUAL) : e.blind ? C_UP : paramColor(e, ch, pq);
                                }
                            }
                            if (best >= 0) {
                                textC("*", x0, x1, t.s1() - 0.3, 0.5, bestColor);
                            }
                            continue;
                        }
                        boolean man = !e.blind && e.progP[ch][q] >= 0;
                        int ref = man ? e.progRef[ch][1 + q] : -1;
                        int color = man ? (e.manualUpdated(ch, q) ? C_TRACK : C_MANUAL) : C_DEFAULT;
                        if (e.blind) {
                            color = byTypeColor(e, ch, q, e.blindHas(ch, q) ? C_UP : C_TRACK);
                        } else if (!man && e.playCue() != null) {
                            color = paramColor(e, ch, q);
                        }
                        int bv = e.blind ? e.blindValue(ch, q) : 0;
                        String v = e.blind ? (bv < 0 ? "" : Integer.toString(bv)) : ref >= 0 && !e.dataShown() ? refText(ref) : Integer.toString(Math.round(e.paramLive(ch, q)));
                        if (e.stagedParam(ch, q) >= 0) {
                            v = Integer.toString(e.stagedParam(ch, q)); // Staging Mode: the staged value, orange
                            color = C_STAGED;
                        }
                        textC(v, x0, x1, t.s1() - 0.3, 0.42, color);
                    }
                    if (e.parked[ch] >= 0) {
                        text("P", cols[0] + 0.15, t.s1() - 0.32, 0.3, 0xFFFFFFFF);
                    }
                }
                default -> { }
            }
        });
        PAINTERS.put("chanHead", (e, b) -> {
            // Live config: High Contrast brightens the magenta of tracked values
            C_TRACK = e.highContrast ? 0xFFF060F0 : 0xFFB030B0;
            refEngine = e;
            double top = CONTENT_S1 - 0.05;
            if (!e.tableView) {
                ts = DeskLayout.scale(e, curM);
                int cols = DeskLayout.cols(e, curM), first = DeskLayout.gridTop(e, curM) * cols, rows = DeskLayout.rowTops(e, curM).length - 1, n = e.g5b.tiles().length;
                if (n > first + rows * cols || first > 0) {
                    // the count sits right of centre (the middle is Blind's target name)
                    text((first + 1) + "-" + Math.min(n, first + rows * cols) + " of " + n, 30, top, 0.36, 0xFFA59BAA);
                }
            }
            String mode = e.trackMode ? "Tracking" : "Cue Only";
            text(mode, 0.15, top, 0.32, ORANGE);
            double hx = 0.15 + tw(mode, 0.32);
            if (manualAny(e)) {
                text(" | ", hx, top, 0.36, 0xFF7D7382);
                text("Manual Channels", hx + tw(" | ", 0.36), top, 0.36, C_MANUAL);
            }
            if (e.dataShown()) {
                text("Data Latched", 30, top, 0.55, ORANGE);
            }
            if (e.blind) {
                textC("Blind: " + e.blindTitle(), 0, 46, top, 0.6, 0xFF6EA8FF);
            }
            boolean anyParked = false;
            for (int ch = 0; ch < DeskEngine.CHANNELS && !anyParked; ch++) {
                anyParked = e.parked[ch] >= 0 || e.parkScale[ch] >= 0;
            }
            if (anyParked || !e.parkedAddr.isEmpty()) {
                anyParked = true;
                textC(anyParked && !e.parkedAddr.isEmpty() && java.util.Arrays.stream(e.parked).allMatch(x -> x < 0)
                        && java.util.Arrays.stream(e.parkScale).allMatch(x -> x < 0) ? "Parked Dimmers" : "Parked Channels", 0, 46, top, 0.6, 0xFFFFFFFF);
            }
            if (e.remDim) {
                textC((anyParked ? "                                  " : "") + "Rem Dim", 0, 46, top, 0.6, ORANGE);
            }
            // the flexi state shows at the top right, as "Live Summary Manual"
            String label = (e.blind ? "Blind" : "Live") + (e.tableView ? " Table" : " Summary") + (e.flexi == 0 ? "" : " " + DeskEngine.FLEXI_SHORT[e.flexi])
                    + (e.flexi == 7 ? e.viewGroupName() : "");
            textR(label, 45.5, top, 0.36, 0xFFA59BAA);
            if (e.previewOn && !e.tableView) {
                text("Preview" + (e.previewKey >= 0 ? " Cue " + DeskEngine.cueName(e.previewKey) : ""), 0.5, top, 0.36, ORANGE);
            }
            if (e.highlight) {
                textR("Highlight   ", 45.5 - tw(label, 0.36), top, 0.36, ORANGE);
            }
        });
        PAINTERS.put("chanStrip", (e, b) -> {
            // target status bar, as on Eos: Cue | Int Up Int Down Focus Color Beam | Dur | M B A P Mv R | Fw/Hg Link Loop Curve Rate | Label | FX
            double so = off(curM);
            // Eos: "List n" and "Proportional" above a #141414 table with hairline edges, grey two-line headers, black value boxes
            double t1 = STRIP_S1 + so - 0.4, tTop = t1 - 0.55, tBot = STRIP_S0 + so;
            int shownKey = e.selCue >= 0 && e.viewCues().containsKey(e.selCue) ? e.selCue : e.viewCurrent();
            DeskEngine.Cue c = shownKey >= 0 ? e.viewCues().get(shownKey) : null;
            text("List " + Math.max(1, e.viewList()), 0.55, t1 - 0.05, 0.4, 0xFFA59BAA);
            Object[][] groups = {
                {3.4, new String[] {"Cue"}},
                {13.1, new String[] {"Int Up", "Int Down", "Focus", "Color", "Beam"}},
                {2.3, new String[] {"Dur"}},
                {4.5, new String[] {"M", "B", "A", "P", "Mv", "R"}},
                {11.4, new String[] {"Fw/Hg", "Link", "Loop", "Curve", "Rate"}},
                {6.0, new String[] {"Label"}},
                {4.1, new String[] {"FX"}},
                {0.6, new String[] {".."}}};
            double gx = 0.25, head = tTop - 0.2, b1 = tTop - 1.05, b0 = tBot + 0.15;
            for (Object[] g : groups) {
                double gw = (Double) g[0];
                String[] cols = (String[]) g[1];
                fl(0, gx, gx + gw, tBot, tTop, 0x5E586B, 0x141414);
                if (cols[0].equals("Fw/Hg")) {
                    textC("Proportional", gx, gx + gw, t1 - 0.05, 0.4, 0xFFA59BAA);
                }
                double cw = (gw - 0.2) / cols.length;
                for (int i = 0; i < cols.length; i++) {
                    double cx = gx + 0.1 + i * cw;
                    String[] h = cols[i].startsWith("Int ") ? cols[i].split(" ") : new String[] {cols[i]};
                    boolean narrow = cols.length > 5;
                    if (h.length == 2) {
                        textC(h[0], cx, cx + cw, head + 0.12, 0.4, 0xFFA59BAA);
                        textC(h[1], cx, cx + cw, head - 0.3, 0.4, 0xFFA59BAA);
                    } else if (cols[0].equals("Cue")) {
                        text(h[0], gx + 0.3, head - 0.1, 0.4, 0xFFA59BAA);
                    } else {
                        textC(h[0], cx, cx + cw, head - 0.1, narrow ? 0.34 : 0.4, 0xFFA59BAA);
                    }
                    if (!cols[0].equals("Cue") && !cols[0].equals("..")) {
                        rl(1, cx + 0.04, cx + cw - 0.04, b0, b1, 0x000000);
                    }
                    String v = c == null ? "" : statusValue(e, c, cols[i]);
                    textC(fit(v, 0.42, cw - 0.1), cx, cx + cw, b1 - 0.15, 0.42, cols[i].equals("Cue") ? ORANGE : 0xFFFFFFFF);
                }
                gx += gw;
            }
        });
        PAINTERS.put("chTile", (e, b) -> {
            int[] d = (int[]) b.data;
            ts = DeskLayout.scale(e, curM);
            if (d[1] == 1) {
                rl(2, b.x0 - 0.16, b.x0 - 0.08, b.s0, b.s1, 0xC8C8D0); // a gap in the channel numbers: a vertical line before the tile
            }
            if (d[0] >= 1000) {
                cellTile(e, d[0] % 1000, d[0] / 1000, b.x0, b.x1, b.s0, b.s1);
                return;
            }
            boolean sel = false;
            for (int i : e.selection) {
                sel |= i == d[0];
            }
            tile(e, d[0], b.x0, b.x1, b.s0, b.s1, sel);
        });
        PAINTERS.put("sheetStage", (e, b) -> {
            rect(1, 45, SHEET_TOP + 0.6, SHEET_TOP + 0.75, 0x404040);
            textC("Stage", 0, 46, SHEET_TOP + 0.55, 0.45, DIM);
        });
        PAINTERS.put("sheetPan", (e, b) -> {
            frame(b.x0, b.x1, b.s0, b.s1, EOS_EDGE, EOS_PANEL);
            textC((String) b.data, b.x0, b.x1, b.s1 - 0.2, 0.6, TXT);
        });
        PAINTERS.put("sheetBg", (e, b) -> {
            // the picture of the sheet as a real texture (full size, true colours): the part in view; the web mirror gets blocks
            Object[] d = (Object[]) b.data;
            SheetImages.Tex tex = SheetImages.texture((String) d[0]);
            if (tex != null) {
                int top0 = (Integer) d[1], vis0 = (Integer) d[2], pan0 = (Integer) d[3], vcols0 = (Integer) d[4];
                double cw0 = (Double) d[5], rh0 = (Double) d[6];
                // the picture is as wide as the sheet's columns and keeps its proportions (a cell is 2.85 x 2.3 units)
                double rowsAll = SHEET_COLS * (double) tex.h() / tex.w() * 2.85 / 2.3;
                double c1 = Math.min(SHEET_COLS, pan0 + vcols0), r1 = Math.min(rowsAll, top0 + vis0);
                if (c1 > pan0 && r1 > top0) {
                    if (picture(tex, 1, 1 + (c1 - pan0) * cw0, SHEET_TOP - (r1 - top0) * rh0, SHEET_TOP,
                            (float) (pan0 / (double) SHEET_COLS), (float) (top0 / rowsAll), (float) (c1 / SHEET_COLS), (float) (r1 / rowsAll))) {
                        return;
                    }
                }
            }
            SheetImages.Img img = SheetImages.get((String) d[0]);
            if (img == null) {
                return;
            }
            int top = (Integer) d[1], vis = (Integer) d[2], pan = (Integer) d[3], vcols = (Integer) d[4];
            double cw = (Double) d[5], rh = (Double) d[6], bw = cw / 4, bh = rh / 4;
            int b0 = pan * 4, b1 = Math.min(img.w(), (pan + vcols) * 4), r0 = top * 4, r1 = Math.min(img.h(), (top + vis) * 4);
            for (int r = r0; r < r1; r++) {
                double t = SHEET_TOP - (r - r0) * bh;
                for (int c = b0; c < b1; c++) {
                    int px = img.rgb()[r * img.w() + c];
                    if ((px >>> 24) < 40) {
                        continue;
                    }
                    double x = 1 + (c - b0) * bw;
                    rect(x, x + bw, t - bh, t, ((px >> 16 & 255) * 60 / 100) << 16 | ((px >> 8 & 255) * 60 / 100) << 8 | (px & 255) * 60 / 100);
                }
            }
        });
        PAINTERS.put("sheetCell", (e, b) -> {
            int[] d = (int[]) b.data;
            int cell = d[0], ch = d[1], col = d[2], abs = cell / SHEET_COLS;
            double x = b.x0, t = b.s1;
            final double SHEET_W = b.x1 - b.x0, SHEET_ROW = b.s1 - b.s0; // the cell at the sheet's zoom
            int fl = d.length > 3 ? d[3] : 0; // 1: its object or channel is drawn elsewhere (free position), 2: the free one
            if (e.layoutEdit && fl != 2) {
                // edit grid: dotted cell corners, like the Eos magic sheet editor's grid
                rect(x - 0.04, x + 0.04, t - 0.08, t, 0x3A3A3A);
                if (col == SHEET_COLS - 1) {
                    rect(x + SHEET_W - 0.04, x + SHEET_W + 0.04, t - 0.08, t, 0x3A3A3A);
                }
            }
            if (fl == 1) {
                return;
            }
            String obj = e.msObj.get(cell);
            if (obj != null) {
                // an object: a button with its target and label, coloured by kind; gold when active, grey when not applicable
                String name = e.msName(obj);
                if (obj.startsWith("TEXT ")) {
                    text(fit(name, 0.45, SHEET_W * 2), x + 0.2, t - SHEET_ROW / 2 - 0.1, 0.45, TXT);
                } else if (DeskEngine.isDeco(obj)) {
                    // a line or a box behind the objects of the sheet
                    int[] sty = e.msStyle.get(cell);
                    int cw = sty == null ? 1 : sty[0], chh = sty == null ? 1 : sty[1];
                    int lc = sty != null && sty[4] > 0 ? DeskEngine.MS_COLORS[sty[4]] : 0x9AA0A8;
                    if (e.msPick == cell) {
                        lc = 0x4AA8FF;
                    }
                    double xr = x + cw * SHEET_W, yb = t - chh * SHEET_ROW, mid = (t + yb) / 2;
                    if (obj.startsWith("BOX ")) {
                        double ins = 0.1;
                        rect(x + ins, xr - ins, t - ins - 0.07, t - ins, lc);
                        rect(x + ins, xr - ins, yb + ins, yb + ins + 0.07, lc);
                        rect(x + ins, x + ins + 0.07, yb + ins, t - ins, lc);
                        rect(xr - ins - 0.07, xr - ins, yb + ins, t - ins, lc);
                    } else if (cw >= chh) {
                        rect(x + 0.1, xr - 0.1, mid - 0.06, mid + 0.06, lc);
                    } else {
                        rect(x + SHEET_W / 2 - 0.06, x + SHEET_W / 2 + 0.06, yb + 0.1, t - 0.1, col);
                    }
                } else {
                    int st = e.msState(obj);
                    String kind = obj.split(" ")[0];
                    int fill = switch (kind) {
                        case "GROUP" -> 0x1A2E48;
                        case "IP" -> 0x3A2A10;
                        case "FP" -> 0x123A2A;
                        case "CP" -> 0x3A1838;
                        case "BP" -> 0x2E2E10;
                        case "PRESET" -> 0x2A1A40;
                        case "CUE" -> 0x10303A;
                        case "SUB" -> 0x203A10;
                        case "EFFECT" -> 0x3A1010;
                        default -> 0x262626;
                    };
                    int[] sty = e.msStyle.get(cell); // K2: size (cells), shape, font, colour
                    int cw = sty == null ? 1 : sty[0], chh = sty == null ? 1 : sty[1], shape = sty == null ? 0 : sty[2], font = sty == null ? 2 : sty[3];
                    if (sty != null && sty[4] > 0) {
                        int cc = DeskEngine.MS_COLORS[sty[4]];
                        fill = ((cc >> 16 & 0xFF) / 4) << 16 | ((cc >> 8 & 0xFF) / 4) << 8 | (cc & 0xFF) / 4;
                    }
                    double fs = font == 1 ? 0.28 : font == 3 ? 0.5 : 0.36, xr = x + cw * SHEET_W, yb = t - chh * SHEET_ROW;
                    int edge = st == 1 ? 0xF0B030 : e.msPick == cell ? 0x4AA8FF : 0x606060;
                    double ins = shape == 2 ? 0.35 : 0.15;
                    frame(x + ins, xr - ins, yb + 0.35, t - 0.1 - (shape == 2 ? 0.2 : 0), edge, st == -1 ? 0x141414 : fill);
                    if (shape == 1) {
                        rect(x + ins, xr - ins, t - 0.35, t - 0.1, st == 1 ? 0xF0B030 : 0x606060); // tab: a strip across the top
                    }
                    String[] w = name.split(" ", 3);
                    double mid = (t + yb) / 2;
                    textC(fit(w[0] + " " + (w.length > 1 ? w[1] : ""), fs, cw * SHEET_W - 0.3), x, xr, mid + 0.2, fs, st == 1 ? (0xFF000000 | EOS_AMBER) : st == -1 ? DIM : TXT);
                    if (w.length > 2) {
                        textC(fit(w[2], fs, cw * SHEET_W - 0.4), x, xr, mid - 0.5, fs, st == -1 ? DIM : GREY);
                    }
                }
            }
            if (ch >= 0) {
                // a channel: a lamp coloured by what it outputs
                boolean sel = false;
                for (int i : e.selection) {
                    sel |= i == ch;
                }
                float lv = e.output(ch) / 100F;
                float[] rgb = e.fixture(ch).has(DeskEngine.RED)
                        ? new float[] {e.paramLive(ch, DeskEngine.RED), e.paramLive(ch, DeskEngine.GREEN), e.paramLive(ch, DeskEngine.BLUE)}
                        : new float[] {100, 92, 75};
                int c = ((int) (rgb[0] * 2.55F * lv) << 16) | ((int) (rgb[1] * 2.55F * lv) << 8) | (int) (rgb[2] * 2.55F * lv);
                frame(x + 0.25, x + SHEET_W - 0.25, t - SHEET_ROW + 0.55, t - 0.1, sel ? 0xF0D060 : 0x505050, c == 0 ? 0x141414 : c);
                textC(Integer.toString(ch + 1), x, x + SHEET_W, t - SHEET_ROW + 0.5, 0.4, sel ? 0xFFF0D060 : GREY);
            }
        });
        PAINTERS.put("pixCell", (e, b) -> {
            int ch = (Integer) b.data;
            if (ch < 0) {
                return;
            }
            float lv = e.output(ch) / 100F;
            float[] rgb = e.fixture(ch).has(DeskEngine.RED)
                    ? new float[] {e.paramLive(ch, DeskEngine.RED), e.paramLive(ch, DeskEngine.GREEN), e.paramLive(ch, DeskEngine.BLUE)}
                    : new float[] {100, 100, 100};
            rect(b.x0 + 0.05, b.x1 - 0.05, b.s0 + 0.05, b.s1, ((int) (rgb[0] * 2.55F * lv) << 16) | ((int) (rgb[1] * 2.55F * lv) << 8) | (int) (rgb[2] * 2.55F * lv));
        });
    }

    static {
        PAINTERS.put("groupHead", (e, b) -> {
            rect(b.x0, b.x1, b.s0, b.s1, 0x10283C);
            text("Group List", 0.6, CONTENT_S1 - 0.1, 0.7, 0xFF4AA8FF);
            textR(e.groupNumeric ? "Numeric" : "Ordered", 45.4, CONTENT_S1 - 0.1, 0.6, TXT);
        });
        PAINTERS.put("blindHead", (e, b) -> {
            Object[] d = (Object[]) b.data;
            @SuppressWarnings("unchecked")
            List<int[]> cols = (List<int[]>) d[0];
            int first = (Integer) d[1], n = (Integer) d[2];
            double cw = dev.tonyd365.stagedesk.desk.Gap4.SHEET_CW, x0 = dev.tonyd365.stagedesk.desk.Gap4.SHEET_X0;
            rect(0.3, 45.7, CONTENT_S1 - 0.95, CONTENT_S1 + 0.05, 0x10283C);
            text("Blind Spreadsheet: " + e.blindTitle(), 0.6, CONTENT_S1 - 0.1, 0.65, 0xFF4AA8FF);
            text(e.blindKind.equals("CUE") ? "Cue" : e.blindKind.equals("SUB") ? "Sub" : "Target", 0.5, LIST_HEAD, 0.5, GREY);
            for (int i = 0; i < n && first + i < cols.size(); i++) {
                int ch = cols.get(first + i)[0], q = cols.get(first + i)[1];
                // the channel number over its intensity column, the parameter's name over the others
                String h = q == DeskEngine.INT ? Integer.toString(ch + 1) : DeskEngine.PARAMS[q].length() > 4 ? DeskEngine.PARAMS[q].substring(0, 4) : DeskEngine.PARAMS[q];
                textC(h, x0 + i * cw, x0 + (i + 1) * cw, LIST_HEAD, q == DeskEngine.INT ? 0.5 : 0.36, q == DeskEngine.INT ? TXT : GREY);
            }
            rect(0.3, 45.7, LIST_HEAD - 0.6, LIST_HEAD - 0.56, EOS_EDGE_DIM);
        });
        PAINTERS.put("fileHead", (e, b) -> {
            fl(0, b.x0, b.x1, b.s0, b.s1, EOS_AMBER, EOS_PANEL);
            text("Browser", 0.6, CONTENT_S1 - 0.12, 0.55, 0xFFE03030);
        });
        PAINTERS.put("fileDialog", (e, b) -> {
            dlgOff = e.displays.scroll[curM] * LIST_ROW_H;
            fileDialog(curBe);
            dlgOff = 0;
        });
    }

    /** Draws the migrated tab {@code tab} of monitor {@code m} from its box tree. */
    private static void tree(DeskEngine e, int m, int tab) {
        Box root = Tabs.root(e, m, tab);
        if (root != null) {
            drawBox(e, root);
        }
    }

    /** Draws a box and what is in it: clipped to its rectangle (unless it opted out), style, painter, children, scroll bar. */
    private static void drawBox(DeskEngine e, Box b) {
        if (!b.visible) {
            return;
        }
        double[] saveCr = cr;
        if (b.clip) {
            double[] r = {b.x0, b.x1, b.s0, b.s1};
            if (cr != null) {
                r = new double[] {Math.max(r[0], cr[0]), Math.min(r[1], cr[1]), Math.max(r[2], cr[2]), Math.min(r[3], cr[3])};
            }
            cr = r;
        }
        if (b.bg >= 0 && b.edge >= 0) {
            frame(b.x0, b.x1, b.s0, b.s1, b.edge, b.bg);
        } else if (b.bg >= 0) {
            rect(b.x0, b.x1, b.s0, b.s1, b.bg);
        }
        if (b.text != null) {
            boxText(b);
        }
        if (b.paint != null && PAINTERS.containsKey(b.paint)) {
            PAINTERS.get(b.paint).paint(e, b);
        }
        for (Box k : b.kids) {
            drawBox(e, k);
        }
        cr = saveCr;
        if ((b.bar || b.barInside) && b.kind == Box.Kind.LIST && b.total > b.visibleRows()) {
            // scroll bar at the right: the visible part of the list
            int vis = b.visibleRows();
            double top = b.s1, bot = top - vis * b.rowH, xr = b.barInside ? b.x1 - 0.55 : b.x1 + 0.1;
            rect(xr, xr + 0.5, bot, top, EOS_PANEL);
            double h = (top - bot) * vis / b.total, y1 = top - (top - bot) * b.first / b.total;
            rect(xr + 0.05, xr + 0.45, y1 - h, y1, 0x8A8E96);
        }
    }

    /** A box's text: shrunk to fit when asked, else cut with ".." when it does not fit. */
    private static void boxText(Box b) {
        String t = b.text;
        double size = b.size, w = b.x1 - b.x0;
        if (b.shrink && tw(t, size) > w) {
            size = Math.max(0.2, size * w / tw(t, size));
        }
        if (tw(t, size) > w) {
            while (t.length() > 1 && tw(t + "..", size) > w) {
                t = t.substring(0, t.length() - 1);
            }
            t += "..";
        }
        double tw = tw(t, size);
        double x = b.align == 1 ? (b.x0 + b.x1) / 2 - tw / 2 : b.align == 2 ? b.x1 - tw : b.x0;
        text(t, x, b.s1, size, 0xFF000000 | b.color);
    }

    static {
        PAINTERS.put("text", (e, b) -> {
        });
        // frame chrome
        PAINTERS.put("qaIcon", (e, b) -> {
            int i = (Integer) b.data;
            boolean on = e.displays.pop[curM] == Displays.QUICK[i];
            int c = on ? 0xFFC78B07 : 0xFFFFFFFF;
            double w = b.x1 - b.x0, h = b.s1 - b.s0, x = b.x0, s = b.s0;
            switch (i) {
                case 0 -> { // Eos wand: a thin stick rising to the right, a sparkle at its tip
                    ln(x + w * 0.12, s + h * 0.08, x + w * 0.62, s + h * 0.62, 0.06, c);
                    ln(x + w * 0.73, s + h * 0.5, x + w * 0.73, s + h * 0.98, 0.05, c);
                    ln(x + w * 0.5, s + h * 0.74, x + w * 0.96, s + h * 0.74, 0.05, c);
                    ln(x + w * 0.6, s + h * 0.6, x + w * 0.86, s + h * 0.88, 0.035, c);
                    ln(x + w * 0.6, s + h * 0.88, x + w * 0.86, s + h * 0.6, 0.035, c);
                }
                case 1 -> { // Eos fixture icon: a bar on top, two beams crossing below it
                    ln(x + w * 0.08, s + h * 0.92, x + w * 0.92, s + h * 0.92, 0.07, c);
                    ln(x + w * 0.22, s + h * 0.84, x + w * 0.82, s + h * 0.06, 0.06, c);
                    ln(x + w * 0.78, s + h * 0.84, x + w * 0.18, s + h * 0.06, 0.06, c);
                }
                default -> { // Eos camera: an outlined body, a round lens, the viewfinder bump
                    double l = x + w * 0.08, rr = x + w * 0.92, bt = s + h * 0.1, tp = s + h * 0.72;
                    ln(l, bt, rr, bt, 0.05, c);
                    ln(rr, bt, rr, tp, 0.05, c);
                    ln(rr, tp, l, tp, 0.05, c);
                    ln(l, tp, l, bt, 0.05, c);
                    ln(x + w * 0.34, tp, x + w * 0.4, s + h * 0.88, 0.05, c);
                    ln(x + w * 0.4, s + h * 0.88, x + w * 0.6, s + h * 0.88, 0.05, c);
                    ln(x + w * 0.6, s + h * 0.88, x + w * 0.66, tp, 0.05, c);
                    ring(x + w * 0.5, s + h * 0.41, h * 0.18, 0.045, c);
                }
            }
        });
        PAINTERS.put("tabBar", (e, b) -> rect(0, 46, b.s0 - 0.15, b.s1 + 0.15, BAR));
        PAINTERS.put("tabGear", (e, b) -> {
            rbox(0, 0.08, TAB_X0 - 0.08, b.s0 + 0.03, b.s1 - 0.03, 0.07, 0x3F3B47);
            rbox(1, 0.11, TAB_X0 - 0.11, b.s0 + 0.06, b.s1 - 0.06, 0.05, EOS_PANEL);
            gear(TAB_X0 / 2, (b.s0 + b.s1) / 2, e.menuMon == curM ? 0xFFFFFF : 0xC88C04);
        });
        PAINTERS.put("tab", (e, b) -> {
            Displays ds = e.displays;
            List<Integer> tabs = ds.tabs.get(curM);
            int i = (Integer) b.data;
            double o = b.s0 - TAB_S0, x0 = b.x0, x1 = b.x1, tw = x1 - x0;
            boolean front = i == Math.min(ds.active[curM], tabs.size() - 1) && !(ds.cia && curM == 1);
            // Eos: one focused tab (gold) across the monitors; the other front tab is lit but grey-edged
            boolean act = front && curM == ds.focus;
            int tb = tabs.get(i);
            boolean popup = CONTROL_TABS.contains(tb);
            // Eos: flat #141414 tabs, a thin purple-grey edge, the focused one edged and lettered in amber
            rbox(0, x0, x1, TAB_S0 + o + 0.03, TAB_S1 + o - 0.03, 0.07, act ? EOS_AMBER : 0x3F3B47);
            rbox(1, x0 + 0.03, x1 - 0.03, TAB_S0 + o + 0.06, TAB_S1 + o - 0.06, 0.05, EOS_PANEL);
            String name = Displays.number(tb) + " " + Displays.tabLabel(e, tb);
            double ty = TAB_S1 + o - 0.28;
            if (act) { // Eos: the focused tab's label is bold
                text(fit(name, 0.36, tw - 0.5), x0 + 0.262, ty, 0.36, ORANGE);
            }
            text(fit(name, 0.36, tw - 0.5), x0 + 0.25, ty, 0.36, act ? ORANGE : popup ? 0xFFC040A0 : front ? 0xFFD0CCD4 : 0xFF7D7382);
            if (front) {
                text("x", x1 - 0.38, ty, 0.31, 0xFF504A5E);
            }
        });
        PAINTERS.put("tabPlus", (e, b) -> { // Eos "+": a thin grey cross, drawn rather than a glyph
            double cx = (b.x0 + b.x1) / 2, cy = (b.s0 + b.s1) / 2;
            ln(cx - 0.22, cy, cx + 0.22, cy, 0.05, 0x7D7382);
            ln(cx, cy - 0.22, cx, cy + 0.22, 0.05, 0x7D7382);
        });
        PAINTERS.put("cmdLine", (e, b) -> {
            // command line (blue in Blind and Patch); on monitor 1 as Eos: search icon inside, User / Offline boxes and the circle after it
            boolean m1 = curM == 0, blueCmd = e.blind || e.patchMode || e.groupMode;
            double s0 = b.s0, s1 = b.s1, h = s1 - s0, xe = m1 ? 44.5 : 46, ty = s1 - (h - 0.27) / 2;
            int edge = CommandTyping.active(curBe) ? 0xFFE080 : blueCmd ? 0x2A6AB0 : EOS_AMBER;
            rbox(0, 0.05, xe, s0, s1, 0.05, edge);
            rbox(1, 0.08, xe - 0.03, s0 + 0.03, s1 - 0.03, 0.04, 0x000000);
            String mode = e.patchMode ? "Patch Channel: " : e.groupMode ? (e.groupEdit > 0 ? "BLIND: Group " + e.groupEdit + "  " : "BLIND: ") : e.blind ? "BLIND: " : "LIVE: ";
            text(mode, 0.2, ty, 0.33, blueCmd ? 0xFF4AA8FF : ORANGE);
            String typed = CommandTyping.word(curBe);
            text(e.commandLine() + (typed.isEmpty() ? "" : (e.commandLine().isEmpty() ? "" : " ") + typed) + (typed.contains("|") ? "" : "_"), 0.2 + tw(mode, 0.33),
                    ty, 0.33, blueCmd ? TXT : ORANGE);
            double mx = xe - 0.3;
            if (!e.message.isEmpty()) {
                textR(fit(e.message, 0.33, 18), mx - 0.4, ty, 0.33, e.message.startsWith("Error") ? 0xFFFF5050 : DIM);
            }
            if (m1) {
                double cy = (s0 + s1) / 2; // the search magnifier
                ring(mx, cy + 0.04, 0.1, 0.035, EOS_LABEL);
                ln(mx + 0.07, cy - 0.03, mx + 0.17, cy - 0.14, 0.04, EOS_LABEL);
                rbox(0, 44.6, 45.95, s0, s1, 0.03, 0x282828);
                textC("User 1", 44.6, 45.95, ty, 0.34, 0xFF24C177);
            } else {
                textR("User 1", 45.6, ty, 0.33, 0xFF24C177);
            }
        });
        PAINTERS.put("m1Row", (e, b) -> {
            // Eos: a box with the white triangle (Home), then four empty boxes
            double x = 0.05, w0 = 1.8, w = (46 - 0.05 - x - w0) / 4;
            for (int i = 0; i < 5; i++) {
                double x0 = i == 0 ? x : x + w0 + (i - 1) * w, x1 = i == 0 ? x + w0 : x0 + w;
                rbox(0, x0, x1, b.s0, b.s1, 0.03, i == 0 ? 0x484452 : 0x504A5E);
                rbox(1, x0 + 0.05, x1 - 0.05, b.s0 + 0.05, b.s1 - 0.05, 0.02, EOS_PANEL);
            }
            double cx = x + w0 / 2, cy = (b.s0 + b.s1) / 2;
            ln(cx - 0.17, cy - 0.13, cx + 0.17, cy - 0.13, 0.04, 0xFFFFFF);
            ln(cx + 0.17, cy - 0.13, cx, cy + 0.17, 0.04, 0xFFFFFF);
            ln(cx, cy + 0.17, cx - 0.17, cy - 0.13, 0.04, 0xFFFFFF);
        });
        PAINTERS.put("m1Key", (e, b) -> {
            int i = (Integer) b.data;
            boolean on = false;
            String sub = "", main;
            if (i < 7) {
                int[] cat = {-1, 0, 1, 2, 5, 4, 3};
                main = cat[i] < 0 ? "" : DeskEngine.ENC_PAGES[cat[i]];
                on = cat[i] >= 0 && cat[i] == e.encPage;
            } else {
                String[] l = dev.tonyd365.stagedesk.ui.Tabs.M1_LABELS[i - 7];
                sub = l[0];
                main = l[1];
                on = i == 10 && e.highlight;
            }
            rbox(0, b.x0, b.x1, b.s0, b.s1, 0.05, on ? EOS_AMBER : 0x484452);
            rbox(1, b.x0 + 0.05, b.x1 - 0.05, b.s0 + 0.05, b.s1 - 0.05, 0.03, EOS_PANEL);
            double mid = (b.s0 + b.s1) / 2;
            if (!sub.isEmpty()) {
                textC(sub, b.x0, b.x1, b.s1 - 0.1, 0.32, 0xFFA59BAA);
                textC(main, b.x0, b.x1, mid - 0.02, 0.36, on ? ORANGE : 0xFFFFFFFF);
            } else {
                textC(main, b.x0, b.x1, mid + 0.15, 0.36, on ? ORANGE : 0xFFFFFFFF);
            }
            if (i >= 7 && i < 13) {
                textR(Integer.toString(i - 6), b.x1 - 0.06, b.s0 + 0.26, 0.24, 0xFFA59BAA);
            }
            if (i == 13) { // More SK: the green LED
                ring((b.x0 + b.x1) / 2, b.s1 - 0.17, 0.06, 0.09, 0x30D040);
            }
        });
        PAINTERS.put("m1Cl", (e, b) -> {
            // Eos: the CL fader graphic, green level bars left of a black box with "CL 1"
            rl(0, b.x0 + 0.1, b.x0 + 0.17, b.s0 + 0.05, b.s1 - 0.05, 0x004A26);
            rl(0, b.x0 + 0.27, b.x0 + 0.34, b.s0 + 0.05, b.s1 - 0.05, 0x004A26);
            rl(0, b.x0 + 0.45, b.x1 - 0.1, b.s0 + 0.05, b.s1 - 0.05, 0x000000);
            textC("CL 1", b.x0 + 0.45, b.x1 - 0.1, b.s1 - 0.08, 0.26, 0xFFA59BAA);
        });
        PAINTERS.put("faderStatus", (e, b) -> faderStatusBar(e));
        PAINTERS.put("softKey", (e, b) -> {
            String[] sk = DeskLayout.softkeys(e);
            int i = (Integer) b.data;
            double w = b.x1 - b.x0;
            String k = sk[i];
            boolean on = e.softOn(k) || k.equals("PATCH") && e.patchMode || k.equals("HILITE") && e.highlight || k.equals("STAGE") && e.staging
                    || k.equals("BLIND") && e.blind || k.equals("FORMAT") && e.format;
            double sb = SOFT_S0 + DeskLayout.FB_H;
            frame(b.x0 + 0.15, b.x1 - 0.15, sb, sb + SOFT_S1 - SOFT_S0 - 0.1, on ? EOS_AMBER : 0x484452, on ? 0x3A2810 : 0x141414); // Eos softkey
            // Eos two-row softkey window: the active page white below, the other page grey above
            String[][] pgs = DeskLayout.pages(e);
            boolean paged = sk == pgs[Math.max(0, Math.min(pgs.length - 1, e.softPage))];
            if (paged) {
                String[] nx = pgs[(e.softPage + 1) % pgs.length];
                textC(i < nx.length ? DeskLayout.keyLabel(nx[i]).replace("\n", " ") : "", b.x0, b.x1, sb + 1.12, 0.36, DIM);
            }
            textC(DeskLayout.keyLabel(k).replace("\n", " "), b.x0, b.x1, sb + (paged ? 0.66 : 0.75), 0.5, on ? ORANGE : TXT);
        });
        PAINTERS.put("ciaBg", (e, b) -> rect(0, 46, b.s0, b.s1, e.ciaEnc ? 0x0A0B0E : 0x000000));
        // Eos lower band: grid keys (named ones filled #1E1E1E, the rest black with a #3A3A3A edge)
        PAINTERS.put("ciaGrid", (e, b) -> {
            String g = (String) b.data;
            boolean named = !g.isEmpty();
            if (!named && b.x0 < 1) {
                return; // the first column has no key where it has no name
            }
            fl(1, b.x0, b.x1, b.s0, b.s1, named ? 0x1E1E1E : 0x3A3A3A, named ? 0x1E1E1E : 0x000000);
            if (named) {
                boolean on = g.equals("AllNPs") && e.mlAllNps;
                textC(g, b.x0, b.x1, (b.s0 + b.s1) / 2 + 0.13, 0.36, on ? ORANGE : TXT);
            }
        });
        // Eos Browser: grey-edged panel, "Browser: <section>" header, the tree in 0.6 rows (chevrons, bold nodes, grey leaves)
        PAINTERS.put("ciaTree", (e, b) -> {
            DeskBlockEntity be = curBe;
            fl(1, b.x0, b.x1, b.s0, b.s1, 0x5E586B, 0x141414);
            double top = b.s1 - DeskLayout.CIA_THEAD;
            rl(2, b.x0 + 0.06, b.x1 - 0.06, top, b.s1 - 0.06, 0x2A2A2A);
            if (be == null) {
                return;
            }
            var rows = be.fileRows();
            String sec = "File";
            for (var fr : rows) {
                if (fr.kind().equals("hdr") && fr.expanded() && !fr.text().equals("File")) {
                    sec = fr.text();
                }
            }
            text("Browser: " + sec, b.x0 + 0.12, b.s1 - 0.32, 0.3, TXT);
            for (int r = 0; r < DeskLayout.CIA_TREE_ROWS; r++) {
                int idx = e.ciaScroll + r;
                if (idx >= rows.size()) {
                    break;
                }
                var fr = rows.get(idx);
                double s1 = top - r * DeskLayout.CIA_TROW, x = b.x0 + 0.37 + fr.depth() * 0.79;
                if (idx == be.fileSel) {
                    rl(2, x + 0.2, b.x1 - 0.5, s1 - DeskLayout.CIA_TROW + 0.04, s1 - 0.02, 0x2A2A2A);
                }
                if (fr.expandable()) {
                    text(fr.expanded() ? "v" : ">", x, s1 - 0.4, 0.3, TXT);
                }
                boolean node = fr.expandable();
                String t = fr.text();
                text(fit(t, 0.34, b.x1 - x - 1.2), x + 0.26, s1 - 0.4, 0.34, node ? TXT : 0xFFB4B4B4);
                if (node) {
                    text(fit(t, 0.34, b.x1 - x - 1.2), x + 0.29, s1 - 0.4, 0.34, TXT); // bold
                }
            }
            if (rows.size() > DeskLayout.CIA_TREE_ROWS) {
                // the scroll bar, as Eos, with its arrows
                double h = top - b.s0 - 0.1, th = Math.max(0.6, h * DeskLayout.CIA_TREE_ROWS / rows.size());
                double tt = top - 0.05 - (h - th) * e.ciaScroll / Math.max(1, rows.size() - DeskLayout.CIA_TREE_ROWS);
                rl(2, b.x1 - 0.42, b.x1 - 0.08, b.s0 + 0.05, top - 0.05, 0x1E1E1E);
                rl(3, b.x1 - 0.4, b.x1 - 0.1, tt - th, tt, 0x5A5A5A);
            }
        });
        PAINTERS.put("ciaCat", (e, b) -> {
            int i = (Integer) b.data;
            boolean on = i == e.encPage;
            frame(b.x0 + 0.1, b.x1 - 0.1, b.s0 + 0.05, b.s1 - 0.05, on ? EOS_AMBER : EOS_EDGE_DIM, on ? 0x3A2810 : 0x141518);
            textC(DeskEngine.ENC_PAGES[i], b.x0, b.x1, b.s1 - 0.4, 0.45, on ? ORANGE : TXT);
            if (on && e.encPageCount() > 1) {
                textC((Math.min(e.encSub, e.encPageCount() - 1) + 1) + "/" + e.encPageCount(), b.x0, b.x1, b.s0 + 0.42, 0.28, ORANGE);
            }
        });
        PAINTERS.put("ciaTile", (e, b) -> {
            int i = (Integer) b.data;
            int[] ps = e.encParams();
            int ch = e.selection.length > 0 ? e.selection[0] : -1;
            boolean has = i < ps.length;
            double s0 = CIA_S0, s1 = CIA_S1, cat = CIA_CAT_H;
            frame(b.x0 + 0.1, b.x1 - 0.1, s0 + 0.1, s1 - cat - 0.08, EOS_EDGE_DIM, has ? (e.dataShown() && !e.g4.hidden(ps[i]) ? 0x3A2E10 : 0x16171A) : 0x0A0B0E);
            if (has) {
                int q = ps[i];
                String name = q == DeskEngine.INT ? "Intensity" : DeskEngine.PARAMS[q];
                textC(name, b.x0, b.x1, s1 - cat - 0.4, 0.45, GREY);
                String v = ch < 0 ? "--" : Math.round(q == DeskEngine.INT ? e.output(ch) : e.paramLive(ch, q)) + "";
                boolean stg = ch >= 0 && q != DeskEngine.INT && e.stagedParam(ch, q) >= 0;
                textC(stg ? Integer.toString(e.stagedParam(ch, q)) : v, b.x0, b.x1, s0 + 0.75, 0.6, stg ? C_STAGED : ch < 0 ? DIM : TXT);
            }
        });
        PAINTERS.put("ciaEnc", (e, b) -> {
            int i = (Integer) b.data;
            int[] ps = e.encParams();
            int ch = e.selection.length > 0 ? e.selection[0] : -1;
            double s0 = CIA_S0, s1 = CIA_S1, x = b.x0, ew = b.x1 - b.x0;
            frame(x + 0.1, x + ew - 0.1, s0 + 0.1, s1 - 0.05, EOS_EDGE_DIM, EOS_PANEL);
            boolean xyz = e.xyzActive();
            boolean fxe = e.g3.fxEncOn() && i < 4; // an effect is selected: Rate, Size, Shape, Axis
            if (fxe || xyz && i < 3 || !xyz && i < ps.length) {
                int q = xyz || fxe ? -1 : ps[i];
                String name = fxe ? e.g3.fxEncName(i) : xyz ? "XYZ".substring(i, i + 1) : q == DeskEngine.INT ? "Intensity" : DeskEngine.PARAMS[q];
                String v = fxe ? e.g3.fxEncValue(i) + (i == 3 ? "\u00b0" : "%") : ch < 0 ? "" : xyz ? dev.tonyd365.stagedesk.desk.Tracking.fmt(e.xyzOf(ch)[i]) : Math.round(q == DeskEngine.INT ? e.output(ch) : e.paramLive(ch, q)) + "%";
                boolean stg = !fxe && !xyz && ch >= 0 && q != DeskEngine.INT && e.stagedParam(ch, q) >= 0;
                text(name, x + 0.2, s1 - 0.5, 0.4, ORANGE);
                textR(stg ? e.stagedParam(ch, q) + "%" : v, x + ew - 0.2, s1 - 0.5, 0.4, stg ? C_STAGED : TXT);
                double up0 = s0 + 0.9, up1 = s0 + 1.65, bw = ew / 4;
                frame(x + 0.2, x + ew / 2 - 0.1, up0, up1, EOS_EDGE, 0x1C1D21);
                frame(x + ew / 2 + 0.1, x + ew - 0.2, up0, up1, EOS_EDGE, 0x1C1D21);
                textC("-", x + 0.2, x + ew / 2 - 0.1, up1 - 0.12, 0.6, TXT);
                textC("+", x + ew / 2 + 0.1, x + ew - 0.2, up1 - 0.12, 0.6, TXT);
                String[] bl = {"Home", "Min", "Max", "Mode", "Next", "Last", "Expand", e.xyzFormat ? "XYZ on" : "XYZ"};
                for (int k = 0; k < 8; k++) {
                    double r0 = k < 4 ? s0 + 0.05 : s0 + 1.7;
                    boolean on = k == 3 && e.encFine || k == 6 && e.encExpandPrev >= 0 || k == 7 && e.xyzFormat;
                    frame(x + (k % 4) * bw + 0.04, x + (k % 4 + 1) * bw - 0.04, r0, r0 + 0.8, EOS_EDGE, on ? 0x3A2A10 : 0x1C1D21);
                    textC(bl[k], x + (k % 4) * bw, x + (k % 4 + 1) * bw, r0 + 0.58, 0.28, on ? ORANGE : TXT);
                }
            } else {
                textC("Encoder " + (i + 1), x, x + ew, s1 - 0.4, 0.4, DIM);
            }
        });
        // list tabs
        PAINTERS.put("tblRow", (e, b) -> {
            Tabs.Table d = curTable;
            int idx = (Integer) b.data, r = b.row;
            if (d == null || idx >= d.total) {
                return;
            }
            double s = b.s1;
            if (d.rowDraw != null) {
                d.rowDraw.accept(b, idx);
                return;
            }
            String[] row = d.rows.get(idx);
            boolean hist = d.title.equals("Command History");
            boolean picked = !hist && !e.tokens.isEmpty() && e.listSelMon == curM && e.listSelTab == e.displays.current(curM)
                    && idx >= Math.min(e.listSelA, e.listSelB) && idx <= Math.max(e.listSelA, e.listSelB);
            if (picked) {
                fl(0, 0.3, 45.7, b.s0 + 0.05, s - 0.05, EOS_AMBER, 0x2A2010);
            } else if (hist && e.undoPending && idx < e.undoCount) {
                // the commands [Enter] will undo, in gold
                fl(0, 0.3, 45.7, b.s0 + 0.05, s - 0.05, EOS_AMBER, 0x2A2010);
            } else {
                // Eos tables: black column cells on the panel colour (navy in Blind / Patch), no row stripes
                boolean navy = e.blind || e.patchMode;
                rect(0.3, 45.7, b.s0, s, navy ? 0x0F1923 : EOS_PANEL);
                for (int i = 0; i < d.col.length; i++) {
                    double c1 = i + 1 < d.col.length ? d.col[i + 1] - 0.4 : 45.6;
                    rl(1, d.col[i] - 0.3, c1, b.s0, s, 0x000000);
                }
            }
            double[] col = d.col;
            for (int i = 0; i < row.length && i < col.length; i++) {
                int nx = i + 1;
                while (nx < col.length && nx < row.length && row[nx].isEmpty()) {
                    nx++; // a cell may run over the empty ones after it
                }
                double wMax = (nx < col.length ? col[nx] : 45.5) - col[i] - 0.3;
                int cc = DisplayRenderer.cellColor == null ? TXT : DisplayRenderer.cellColor.apply(idx, i);
                if (hist && row.length > 2 && row[2].isEmpty() && idx == firstNormal(d.rows) && !e.undoPending) {
                    cc = (0xFF000000 | EOS_AMBER); // Eos: the most recent command in gold
                }
                text(fit(row[i], 0.42, wMax), col[i], s - 0.17 - (0.8 - (b.s1 - b.s0)) / 2, 0.42, cc);
            }
        });
        PAINTERS.put("vkey", (e, b) -> {
            Object[] d = (Object[]) b.data;
            String l = (String) d[0], c = (String) d[1];
            double f = (Double) d[2], x0 = b.x0, x1 = b.x1, s0 = b.s0, s1 = b.s1;
            frame(x0, x1, s0, s1, 0x6A6C70, 0x000000);
            if (!l.isEmpty()) {
                double w = x1 - x0, sz = Math.min(0.5, 0.9 * w / Math.max(0.01, tw(l, 1))), mid = (s0 + s1) / 2;
                int sp = l.indexOf(' ');
                if (sp > 0 && sz < 0.45) {
                    // a long name goes on two lines when that lets the text be bigger
                    String a = l.substring(0, sp), q = l.substring(sp + 1);
                    double s2 = Math.min(0.5, 0.9 * w / Math.max(0.01, Math.max(tw(a, 1), tw(q, 1))));
                    if (s2 > sz * 1.1) {
                        textC(a, x0, x1, mid + s2 * 0.95 + 0.02, s2, TXT);
                        textC(q, x0, x1, mid - 0.13, s2, TXT);
                        sz = 0;
                    }
                }
                if (sz > 0) {
                    textC(l, x0, x1, mid + sz * 0.45, sz, TXT);
                }
            }
            if (!c.isEmpty()) {
                textR(c, x1 - 0.1, s0 + 0.42, 0.3, DIM);
            }
        });
        PAINTERS.put("vkBg", (e, b) -> face(b.x0, b.x1, b.s0, b.s1, Z - 0.004, 0x0F1A2A));
        PAINTERS.put("vkDrop", (e, b) -> {
            double f = (Double) b.data;
            frame(b.x0, b.x1, b.s0, b.s1, 0x3A4A66, 0x2A3A56);
            double sz = Math.min(0.42, 0.9 * (b.x1 - b.x0) / tw("Keyboard Shortcuts v", 1));
            textC("Keyboard Shortcuts v", b.x0, b.x1, (b.s0 + b.s1) / 2 + sz * 0.45, sz, TXT);
        });
        PAINTERS.put("vkLeft", (e, b) -> {
            Object[] d = (Object[]) b.data;
            double f = (Double) d[0], ox = (Double) d[1], top = (Double) d[2];
            // reference pixel -> display units
            java.util.function.DoubleUnaryOperator X = px -> ox + px * f, S = py -> top - py * f;
            int grey = 0x555C66, blk = 0x000000, org = 0xDC8A00;
            frame(X.applyAsDouble(13), X.applyAsDouble(296), S.applyAsDouble(94), S.applyAsDouble(13), 0x1F5A2A, blk);
            rectOver(X.applyAsDouble(16), X.applyAsDouble(22), S.applyAsDouble(91), S.applyAsDouble(16), 0x0F5A1F);
            rectOver(X.applyAsDouble(27), X.applyAsDouble(34), S.applyAsDouble(91), S.applyAsDouble(16), 0x0F5A1F);
            textR("CL 1", X.applyAsDouble(293), S.applyAsDouble(19), 0.42, GREY);
            // load button with a down triangle, stop and go
            for (double[] bt : new double[][] {{108, 170}, {560, 620}, {625, 685}}) {
                frame(X.applyAsDouble(13), X.applyAsDouble(296), S.applyAsDouble(bt[1]), S.applyAsDouble(bt[0]), grey, 0x10161F);
            }
            textR("caL", X.applyAsDouble(290), S.applyAsDouble(166) + 0.5, 0.3, DIM);
            // outlines: down triangle, square, play triangle
            double cx = X.applyAsDouble(154), w = 18 * f;
            for (int i = 0; i < 20; i++) {
                double y = 121 + i * 1.6, half = w * (1 - i / 22.0);
                rectOver(cx - half, cx - half + 0.12, S.applyAsDouble(y + 2), S.applyAsDouble(y), 0xC0C4CC);
                rectOver(cx + half - 0.12, cx + half, S.applyAsDouble(y + 2), S.applyAsDouble(y), 0xC0C4CC);
            }
            rectOver(cx - w, cx + w, S.applyAsDouble(122), S.applyAsDouble(120), 0xC0C4CC);
            rectOver(X.applyAsDouble(140), X.applyAsDouble(170), S.applyAsDouble(606), S.applyAsDouble(576), 0xC0C4CC);
            rectOver(X.applyAsDouble(145), X.applyAsDouble(165), S.applyAsDouble(601), S.applyAsDouble(581), 0x10161F);
            for (int i = 0; i < 30; i++) {
                double y = 640 + i, half = 14 * (1 - Math.abs(i - 15) / 15.0) * 1.05;
                rectOver(X.applyAsDouble(140), X.applyAsDouble(140) + 0.12, S.applyAsDouble(640 + i + 1), S.applyAsDouble(y), 0xC0C4CC);
                double ex = X.applyAsDouble(140 + 30 * (1 - Math.abs(i - 15) / 15.0));
                rectOver(ex - 0.12, ex, S.applyAsDouble(y + 1), S.applyAsDouble(y), 0xC0C4CC);
            }
            for (int i = 0; i < 2; i++) {
                double c = i == 0 ? 83 : 225, lvl = (i == 0 ? e.master : e.masterB) / 100.0;
                for (double ty : new double[] {261, 322, 383, 445, 505}) {
                    rectOver(X.applyAsDouble(i == 0 ? 13 : 155), X.applyAsDouble(i == 0 ? 150 : 295), S.applyAsDouble(ty + 1), S.applyAsDouble(ty), 0x2C3340);
                }
                textC((int) Math.round(lvl * 100) + "%", X.applyAsDouble(c - 60), X.applyAsDouble(c + 60), S.applyAsDouble(180), 0.75, TXT);
                double kc = 263 + (1 - lvl) * 242;
                // orange up / down arrows and the bar from the knob to the bottom
                for (int j = 0; j < 22; j++) {
                    double half = (j + 1) / 22.0 * 60;
                    rect(X.applyAsDouble(c - half), X.applyAsDouble(c + half), S.applyAsDouble(215 + j + 1), S.applyAsDouble(215 + j), org);
                    double hd = (22 - j) / 22.0 * 60;
                    rect(X.applyAsDouble(c - hd), X.applyAsDouble(c + hd), S.applyAsDouble(531 + j + 1), S.applyAsDouble(531 + j), org);
                }
                rect(X.applyAsDouble(c - 12), X.applyAsDouble(c + 12), S.applyAsDouble(525), S.applyAsDouble(kc), org);
                frame(X.applyAsDouble(c - 24), X.applyAsDouble(c + 24), S.applyAsDouble(kc + 22), S.applyAsDouble(kc - 22), 0xE0A040, 0xC89040);
            }
        });
        PAINTERS.put("tblCount", (e, b) -> {
            Tabs.Table d = curTable;
            int vis = DeskLayout.listRows(curM), off = e.displays.scroll[curM];
            if (d != null && d.total > vis) {
                // the scroll bar at the right: the part of the list on show
                double top = LIST_TOP, bot = LIST_TOP - vis * LIST_ROW_H;
                rect(45.45, 45.95, bot, top, EOS_PANEL);
                double h = (top - bot) * vis / d.total, y1 = top - (top - bot) * off / d.total;
                rect(45.5, 45.9, y1 - h, y1, 0x8A8E96);
            }
            if (d != null && d.count && d.total > vis) {
                textR((off + 1) + "-" + Math.min(d.total, off + vis) + " of " + d.total, d.countX, d.countS, 0.55, DIM);
            }
        });
        PAINTERS.put("brItem", (e, b) -> {
            Displays.Def d = (Displays.Def) b.data;
            int c = d.column();
            double x0 = b.x0, s1 = b.s1;
            Object[] ic = ICONS.getOrDefault(d.tab(), new Object[] {c == 2 ? 0x3E1A5E : 0x0E2A3A, ""});
            rect(x0, x0 + 1.2, s1 - BR_ROW_H + 0.12, s1, (Integer) ic[0]);
            String[] g = GLYPHS.get(GLYPH_OF.getOrDefault(d.tab(), "list"));
            double px = 0.17, gx = x0 + 0.6 - 2.5 * px, gs = s1 - 0.06 - (BR_ROW_H - 0.12 - 5 * px) / 2;
            for (int gy = 0; gy < 5; gy++) {
                for (int gxi = 0; gxi < 5; gxi++) {
                    if (g[gy].charAt(gxi) == '#') {
                        rect(gx + gxi * px, gx + (gxi + 1) * px, gs - (gy + 1) * px, gs - gy * px, 0xD8DCE2);
                    }
                }
            }
            rect(x0 + 1.2, x0 + BR_COL_W - 0.3, s1 - BR_ROW_H + 0.12, s1, EOS_PANEL);
            String label = d.name() + " [Tab " + d.tab() + "]";
            text(fit(label, 0.62, BR_COL_W - 2), x0 + 1.5, s1 - 0.35, 0.62, d.works() ? TXT : DIM);
        });
        // ML Controls
        PAINTERS.put("mlrail", (e, b) -> {
            DeskLayout.MlCell c = (DeskLayout.MlCell) b.data;
            int k = 0;
            while (ML_RAIL[k] != c.page()) {
                k++;
            }
            boolean has = DeskLayout.mlPages(e).contains(c.page());
            frame(c.x0(), c.x1(), c.s0(), c.s1(), c.page() == e.mlStart && has ? EOS_AMBER : EOS_EDGE, 0x0F1923);
            textC(ML_RAIL_NAMES[k], c.x0(), c.x1(), (c.s0() + c.s1()) / 2 + 0.17, 0.42, ORANGE);
        });
        // Eos's category row along the top: the full names, amber on navy
        PAINTERS.put("mlcat", (e, b) -> {
            DeskLayout.MlCell c = (DeskLayout.MlCell) b.data;
            String[] full = {"Intensity", "Focus", "Color", "Form", "Image", "Shutter"};
            int k = 0;
            while (ML_RAIL[k] != c.page()) {
                k++;
            }
            frame(c.x0(), c.x1(), c.s0(), c.s1(), EOS_EDGE, 0x0F1923);
            textC(full[k], c.x0(), c.x1(), (c.s0() + c.s1()) / 2 + 0.16, 0.4, ORANGE);
        });
        PAINTERS.put("mlhomeall", (e, b) -> {
            DeskLayout.MlCell c = (DeskLayout.MlCell) b.data;
            frame(c.x0(), c.x1(), c.s0(), c.s1(), EOS_EDGE, EOS_PANEL);
            homeIcon((c.x0() + c.x1()) / 2, (c.s0() + c.s1()) / 2);
        });
        PAINTERS.put("curveGraph", (e, b) -> {
            var cv = (DeskEngine.Curve) b.data;
            double x0 = b.x0, x1 = b.x1, s0 = b.s0, s1 = b.s1;
            fl(0, x0, x1, s0, s1, EOS_EDGE, 0x141416);
            int n = cv.pts.length;
            double w = (x1 - x0) / n;
            for (int i = 0; i < n; i++) {
                double h = cv.pts[i] / 100.0 * (s1 - s0 - 0.3);
                rl(2, x0 + i * w + (n > 50 ? 0 : 0.05), x0 + (i + 1) * w - (n > 50 ? 0 : 0.05), s0 + 0.1, s0 + 0.1 + Math.max(0.03, h), EOS_AMBER);
            }
        });
        PAINTERS.put("fxTitle", (e, b) -> text((String) b.data, b.x0, b.s1 - 0.12, 0.5, ORANGE));
        PAINTERS.put("fxGraph", (e, b) -> {
            // Eos: a grey grid on black, the pattern as a blue path (each sample against the one a quarter cycle later), TILT / PAN axes
            var ef = (dev.tonyd365.stagedesk.desk.Effects.Effect) b.data;
            double x0 = b.x0, x1 = b.x1, s0 = b.s0, s1 = b.s1, cx = (x0 + x1) / 2, cs = (s0 + s1) / 2, r = (x1 - x0) / 2 * 0.78;
            rect(x0, x1, s0, s1, 0x000000);
            for (int k = 0; k <= 16; k++) {
                double gx = x0 + (x1 - x0) * k / 16, gs = s0 + (s1 - s0) * k / 16;
                rl(1, gx - 0.01, gx + 0.01, s0, s1, 0x3A3F48);
                rl(1, x0, x1, gs - 0.01, gs + 0.01, 0x3A3F48);
            }
            rl(1, cx - 0.025, cx + 0.025, s0, s1, 0x6E7FA0);
            rl(1, x0, x1, cs - 0.025, cs + 0.025, 0x6E7FA0);
            int[] g = dev.tonyd365.stagedesk.desk.Effects.graphOf(ef);
            int n = g.length;
            java.util.function.DoubleUnaryOperator at = t -> {
                // the pattern between its samples, so the path is continuous
                double u = ((t % n) + n) % n;
                int j = (int) u;
                return (g[j] + (g[(j + 1) % n] - g[j]) * (u - j)) / 100.0;
            };
            for (int i = 0; i < n * 12; i++) {
                double a = at.applyAsDouble(i / 12.0), q = at.applyAsDouble(i / 12.0 + n / 4.0);
                double px = cx + q * r, ps = cs + a * r;
                rl(2, px - 0.11, px + 0.11, ps - 0.11, ps + 0.11, 0x1E7BFF);
            }
            text("TILT", cx + 0.15, s1 - 0.2, 0.36, TXT);
            textR("PAN", x1 - 0.2, cs + 0.5, 0.36, TXT);
            text(dev.tonyd365.stagedesk.desk.Effects.PATTERNS[ef.pattern], x0 + 0.2, s0 + 0.3, 0.36, GREY);
        });
        PAINTERS.put("mlallnps", (e, b) -> {
            DeskLayout.MlCell c = (DeskLayout.MlCell) b.data;
            frame(c.x0(), c.x1(), c.s0(), c.s1(), e.mlAllNps ? EOS_AMBER : EOS_EDGE, e.mlAllNps ? 0x3A2810 : EOS_PANEL);
            textC("AllNPs", c.x0(), c.x1(), c.s1() - 0.32, 0.45, e.mlAllNps ? ORANGE : TXT);
        });
        PAINTERS.put("mlhead", (e, b) -> {
            DeskLayout.MlCell c = (DeskLayout.MlCell) b.data;
            frame(c.x0(), c.x1(), c.s0(), c.s1(), EOS_EDGE_DIM, EOS_PANEL);
            String n = DeskEngine.ENC_PAGES[c.page()];
            textC(n.equals("Intensity") ? "Intens" : n, c.x0(), c.x1(), c.s1() - 0.12, 0.45, ORANGE);
            double y = c.s1() - ML_TITLE;
            fl(1, c.x0() + 0.15, c.x1() - 0.15, y - ML_BTN + 0.1, y, EOS_EDGE, EOS_PANEL);
            homeIcon((c.x0() + c.x1()) / 2, y - ML_BTN / 2 + 0.05);
            String[] bs = DeskLayout.mlHeadButtons(c.page());
            for (int k = 0; k < bs.length; k++) {
                double t = y - (k + 1) * ML_BTN;
                mlBtn(bs[k], c.x0() + 0.15, c.x1() - 0.15, t - ML_BTN + 0.1, t, false);
            }
            double ft = y - DeskLayout.mlFoldSlot(c.page()) * ML_BTN;
            mlBtn(DeskLayout.mlFolded(e, c.page()) ? "Open" : "Fold", c.x0() + 0.15, c.x1() - 0.15, ft - ML_BTN + 0.1, ft, false);
        });
        PAINTERS.put("mlBar", (e, b) -> {
            int[] d = (int[]) b.data;
            rect(b.x0, b.x1, b.s0, b.s1, 0x1A1B1E);
            double h = b.s1 - b.s0, th = Math.max(1.0, h * d[1] / Math.max(1, d[2])), top = b.s1 - (h - th) * d[0] / Math.max(1, d[2] - d[1]);
            rect(b.x0, b.x1, top - th, top, EOS_EDGE);
        });
        PAINTERS.put("mltool", (e, b) -> mlTool(e, (DeskLayout.MlCell) b.data, e.selection.length == 0 ? -1 : e.selection[0], e.selection));
        PAINTERS.put("mlstrip", (e, b) -> mlStrip(e, (DeskLayout.MlCell) b.data, e.selection.length == 0 ? -1 : e.selection[0]));
        // Color Picker
        PAINTERS.put("cpSpace", (e, b) -> {
            Object[] d = (Object[]) b.data;
            boolean on = (Boolean) d[1];
            frame(b.x0 + 0.04, b.x1 - 0.04, b.s0, b.s1, on ? EOS_AMBER : EOS_EDGE, on ? 0x3A2A10 : EOS_PANEL);
            textC((String) d[0], b.x0, b.x1, b.s1 - 0.3, 0.4, on ? ORANGE : TXT);
        });
        PAINTERS.put("cpChart", (e, b) -> {
            double x0 = b.x0, x1 = b.x1, s0 = b.s0, s1 = b.s1;
            if (e.cpSpace >= 2) {
                colorSpaceBody(e, b);
                return;
            }
            int nx = 40, ny = 36;
            if (e.cpSpace == 1) {
                // CIE 1976 u'v': the same colours, the axes bent
                double cw = (x1 - x0) / nx, chh = (s1 - s0) / ny;
                for (int i = 0; i < nx; i++) {
                    for (int j = 0; j < ny; j++) {
                        double[] xy = ColorPicker.xyOfUv((i + 0.5) / nx * ColorPicker.UV_MAX, (j + 0.5) / ny * ColorPicker.UV_MAX);
                        rect(x0 + i * cw, x0 + (i + 1) * cw, s0 + j * chh, s0 + (j + 1) * chh, ColorPicker.chartColor(xy[0], xy[1]));
                    }
                }
                float[] c = e.pickerRgb();
                double[] xy = ColorPicker.xy(c[0] / 100.0, c[1] / 100.0, c[2] / 100.0), uv = ColorPicker.uv(xy[0], xy[1]);
                double hx = x0 + uv[0] / ColorPicker.UV_MAX * (x1 - x0), hs = s0 + uv[1] / ColorPicker.UV_MAX * (s1 - s0);
                dot(hx - 0.04, hx + 0.04, s0, s1, 0x9A9A9A);
                dot(x0, x1, hs - 0.04, hs + 0.04, 0x9A9A9A);
                return;
            }
            double cw = (x1 - x0) / nx, chh = (s1 - s0) / ny;
            for (int i = 0; i < nx; i++) {
                for (int j = 0; j < ny; j++) {
                    double cx = (i + 0.5) / nx * ColorPicker.XMAX, cy = (j + 0.5) / ny * ColorPicker.YMAX;
                    rect(x0 + i * cw, x0 + (i + 1) * cw, s0 + j * chh, s0 + (j + 1) * chh, ColorPicker.chartColor(cx, cy));
                }
            }
            if (e.cpGamut >= 0) {
                double[][] g = ColorPicker.GAMUT_XY[e.cpGamut];
                for (int k = 0; k < 3; k++) {
                    double[] a = g[k], c = g[(k + 1) % 3];
                    for (int t = 0; t <= 30; t++) {
                        double gx = a[0] + (c[0] - a[0]) * t / 30, gy = a[1] + (c[1] - a[1]) * t / 30;
                        double ux = x0 + gx / ColorPicker.XMAX * (x1 - x0), us = s0 + gy / ColorPicker.YMAX * (s1 - s0);
                        dot(ux - 0.07, ux + 0.07, us - 0.07, us + 0.07, 0xFFFFFF);
                    }
                }
            }
            if (e.cpLib >= 0) {
                // Eos: gel dots on the chart show where the chosen library's gels are
                for (ColorPicker.Gel g : ColorPicker.gels(e.cpLib)) {
                    double[] gxy = ColorPicker.xy(g.r() / 100.0, g.g() / 100.0, g.b() / 100.0);
                    double gx = x0 + gxy[0] / ColorPicker.XMAX * (x1 - x0), gs = s0 + gxy[1] / ColorPicker.YMAX * (s1 - s0);
                    dot(gx - 0.1, gx + 0.1, gs - 0.1, gs + 0.1, 0x101010);
                    dot(gx - 0.06, gx + 0.06, gs - 0.06, gs + 0.06, 0xF0F0F0);
                }
            }
            float[] c = e.pickerRgb();
            double[] xy = ColorPicker.xy(c[0] / 100.0, c[1] / 100.0, c[2] / 100.0);
            double hx = x0 + xy[0] / ColorPicker.XMAX * (x1 - x0), hs = s0 + xy[1] / ColorPicker.YMAX * (s1 - s0);
            dot(hx - 0.04, hx + 0.04, s0, s1, 0x9A9A9A);
            dot(x0, x1, hs - 0.04, hs + 0.04, 0x9A9A9A);
        });
        PAINTERS.put("cpWhite", (e, b) -> rect(b.x0, b.x1, b.s0, b.s1, 0xFFFFFF));
        PAINTERS.put("cpBright", (e, b) -> {
            for (int k = 0; k < 16; k++) {
                int v = 0x10 + k * 14;
                rect(b.x0 + 0.2, b.x1 - 0.2, b.s0 + k * (b.s1 - b.s0) / 16, b.s0 + (k + 1) * (b.s1 - b.s0) / 16, (v << 16) | (v << 8) | v);
            }
            double bs = b.s0 + (b.s1 - b.s0) * e.cpBright / 100;
            rect(b.x0, b.x1, bs - 0.05, bs + 0.05, EOS_AMBER);
        });
        PAINTERS.put("cpGamut", (e, b) -> {
            for (int g = 0; g < ColorPicker.GAMUTS.length; g++) {
                double t = b.s1 - g * ColorPicker.GAM_ROW;
                textC(ColorPicker.GAMUTS[g].equals("Pro Photo") ? "ProP" : ColorPicker.GAMUTS[g], b.x0 - 0.1, b.x1 + 0.1, t - 0.1, 0.3,
                        e.cpGamut == g ? ORANGE : DIM);
            }
        });
        PAINTERS.put("cpLibList", (e, b) -> {
        });
        PAINTERS.put("cpBtn", (e, b) -> {
            int r = (Integer) b.data;
            double t = b.s1;
            boolean tool = r < ColorPicker.TOOLS.length;
            boolean on = tool ? (r == 5 && e.cpSort == 3 || r == 1 && e.cpSort == 1 || r == 2 && e.cpSort == 2 || r == 3 && e.cpCone || r == 4 && e.cpLib == -2)
                    : e.cpLib == r - ColorPicker.TOOLS.length;
            int fill = tool ? (r == 4 ? 0x3A3A3C : on ? 0xC01890 : 0x7A1060) : on ? 0x4A4A50 : 0x232326;
            frame(b.x0, b.x1, t - ColorPicker.BTN_ROW + 0.08, t, EOS_PANEL, fill);
            String[] lines = tool ? r == 6 ? new String[] {"Match", ColorPicker.MATCH[e.cpMatch]} : new String[] {r == 3 ? "^" : ColorPicker.TOOLS[r]} : ColorPicker.LIBRARIES[r - ColorPicker.TOOLS.length].split("\n");
            for (int k = 0; k < lines.length; k++) {
                double top = t - ColorPicker.BTN_ROW / 2 + lines.length * 0.17 - k * 0.32;
                textC(lines[k], b.x0, b.x1, top, 0.28, r == 4 ? ORANGE : TXT);
            }
        });
        PAINTERS.put("cpGels", (e, b) -> {
            List<ColorPicker.Gel> gels = e.gels();
            double[] cr0 = (double[]) b.data;
            int cols = (int) cr0[0];
            double rowH = cr0[1], gw = (b.x1 - b.x0) / cols;
            for (int i = 0; i < gels.size() && i < 36; i++) {
                ColorPicker.Gel g = gels.get(i);
                double gx = b.x0 + (i % cols) * gw, gt = b.s1 - (i / cols) * rowH;
                int col = e.g5.whitePoint((Math.round(g.r() * 2.55F) << 16) | (Math.round(g.g() * 2.55F) << 8) | Math.round(g.b() * 2.55F)); // Setup: D65 or D50
                frame(gx + 0.1, gx + gw - 0.1, gt - rowH + 0.1, gt, 0x2A2A2C, col);
                textC(g.name(), gx, gx + gw, gt - rowH + 0.65, 0.42, (g.g() > 60 && g.r() > 40) || g.g() > 80 ? 0xFF101010 : 0xFFF0F0F0);
            }
        });
        PAINTERS.put("gelRow", (e, b) -> {
            List<ColorPicker.Gel> gels = e.gelWindowList();
            int r = (Integer) b.data;
            double cw = (Tabs.GEL_X1 - Tabs.GEL_X0) / Tabs.GEL_COLS, t = b.s1;
            for (int c = 0; c < Tabs.GEL_COLS; c++) {
                int i = r * Tabs.GEL_COLS + c;
                if (i >= gels.size()) {
                    break;
                }
                ColorPicker.Gel g = gels.get(i);
                double gx = Tabs.GEL_X0 + c * cw;
                int col = (Math.round(g.r() * 2.55F) << 16) | (Math.round(g.g() * 2.55F) << 8) | Math.round(g.b() * 2.55F);
                boolean last = g.name().equals(e.gelLast);
                frame(gx + 0.1, gx + cw - 0.1, t - Tabs.GEL_ROW_H + 0.1, t - 0.05, last ? 0xFFFFFF : 0x2A2A2C, col);
                boolean light = (0.2126 * g.r() + 0.7152 * g.g() + 0.0722 * g.b()) > 55;
                int tc = light ? 0xFF101010 : 0xFFF0F0F0;
                text(g.name(), gx + 0.3, t - 0.5, 0.5, tc);
                text(fit(g.title(), 0.38, cw - 0.7), gx + 0.3, t - 1.2, 0.38, tc);
            }
        });
        PAINTERS.put("cpField", (e, b) -> {
            int f = (Integer) b.data;
            float[] c = e.pickerRgb();
            double[] xy = ColorPicker.xy(c[0] / 100.0, c[1] / 100.0, c[2] / 100.0);
            String[] names = {"Brightness", "x", "y"};
            double[] vals = {e.cpBright / 100.0, xy[0] / ColorPicker.XMAX, xy[1] / ColorPicker.YMAX};
            String[] shown = {Integer.toString(e.cpBright), String.format("%.4f", xy[0]), String.format("%.4f", xy[1])};
            double t = b.s1;
            rect(b.x0, b.x1, t - ColorPicker.FIELD_ROW + 0.08, t, 0x1E1E20);
            rect(b.x0 + 2.4, b.x0 + 2.4 + (b.x1 - b.x0 - 2.4) * Math.min(1, vals[f]), t - ColorPicker.FIELD_ROW + 0.12, t - 0.04, 0x2E2E32);
            textR(names[f], b.x0 + 2.2, t - 0.25, 0.4, f == 0 ? ORANGE : DIM);
            text(shown[f], b.x0 + 2.6, t - 0.25, 0.4, TXT);
        });
    }

    /** The chart area of the HS Wheel (a wheel of hue and saturation) and of the HSB / RGB / CMY spaces (three sliders). */
    private static void colorSpaceBody(DeskEngine e, Box b) {
        float[] c = e.pickerRgb();
        double x0 = b.x0, x1 = b.x1, s0 = b.s0, s1 = b.s1;
        if (e.cpSpace == 2) {
            int n = 36;
            double cw = (x1 - x0) / n, chh = (s1 - s0) / n;
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    double dx = (i + 0.5) / n - 0.5, dy = (j + 0.5) / n - 0.5, r = Math.sqrt(dx * dx + dy * dy) * 2;
                    if (r <= 1) {
                        int[] rgb = ColorPicker.hsv((Math.toDegrees(Math.atan2(dy, dx)) + 360) % 360, r, 1);
                        rect(x0 + i * cw, x0 + (i + 1) * cw, s0 + j * chh, s0 + (j + 1) * chh, (Math.round(rgb[0] * 2.55F) << 16) | (Math.round(rgb[1] * 2.55F) << 8) | Math.round(rgb[2] * 2.55F));
                    }
                }
            }
            double[] hsb = ColorPicker.hsb(c[0], c[1], c[2]);
            double ang = Math.toRadians(hsb[0]), px = 0.5 + Math.cos(ang) * hsb[1] / 2, py = 0.5 + Math.sin(ang) * hsb[1] / 2;
            double hx = x0 + px * (x1 - x0), hs = s0 + py * (s1 - s0);
            dot(hx - 0.25, hx + 0.25, hs - 0.04, hs + 0.04, 0xFFFFFF);
            dot(hx - 0.04, hx + 0.04, hs - 0.25, hs + 0.25, 0xFFFFFF);
            return;
        }
        if (e.cpSpace == 6) {
            // Tint: relative colour moves in four rows of two buttons
            String[][] t = {{"Cooler", "Warmer"}, {"Less Saturated", "More Saturated"}, {"Less Magenta", "More Magenta"}, {"Hue Back", "Hue Forward"}};
            double rh = (s1 - s0) / 4;
            for (int r = 0; r < 4; r++) {
                for (int k = 0; k < 2; k++) {
                    double bx0 = x0 + k * (x1 - x0) / 2 + 0.2, bx1 = x0 + (k + 1) * (x1 - x0) / 2 - 0.2, by1 = s1 - r * rh - 0.15, by0 = by1 - rh + 0.3;
                    frame(bx0, bx1, by0, by1, EOS_EDGE, EOS_PANEL);
                    textC(t[r][k], bx0, bx1, (by0 + by1) / 2 - 0.15, 0.5, TXT);
                }
            }
            return;
        }
        if (e.cpSpace == 7) {
            spectrumBody(e, b, c);
            return;
        }
        // three virtual encoders as vertical sliders: name, value, the bar
        double[] hsb = ColorPicker.hsb(c[0], c[1], c[2]);
        String[] names = e.cpSpace == 3 ? new String[] {"Hue", "Sat", "Bright"} : e.cpSpace == 4 ? new String[] {"Red", "Green", "Blue"} : new String[] {"Cyan", "Magenta", "Yellow"};
        double[] vals = e.cpSpace == 3 ? new double[] {hsb[0] / 360, hsb[1], hsb[2]}
                : e.cpSpace == 4 ? new double[] {c[0] / 100.0, c[1] / 100.0, c[2] / 100.0} : new double[] {1 - c[0] / 100.0, 1 - c[1] / 100.0, 1 - c[2] / 100.0};
        String[] shown = e.cpSpace == 3 ? new String[] {Math.round(hsb[0]) + "", Math.round(hsb[1] * 100) + "%", Math.round(hsb[2] * 100) + "%"}
                : new String[] {Math.round(vals[0] * 100) + "%", Math.round(vals[1] * 100) + "%", Math.round(vals[2] * 100) + "%"};
        double w = (x1 - x0) / 3;
        for (int k = 0; k < 3; k++) {
            double bx0 = x0 + k * w + 0.4, bx1 = x0 + (k + 1) * w - 0.4;
            rect(bx0, bx1, s0 + 0.2, s1 - 1.6, 0x16171A);
            int fill = e.cpSpace == 3 ? (k == 0 ? 0x6A4AA0 : 0x4A6A8A) : k == 0 ? (e.cpSpace == 4 ? 0xA03030 : 0x30A0A0) : k == 1 ? (e.cpSpace == 4 ? 0x30A030 : 0xA030A0) : (e.cpSpace == 4 ? 0x3030A0 : 0xA0A030);
            rect(bx0, bx1, s0 + 0.2, s0 + 0.2 + (s1 - 1.8 - s0) * Math.max(0, Math.min(1, vals[k])), fill);
            textC(names[k], bx0, bx1, s1 - 0.35, 0.5, ORANGE);
            textC(shown[k], bx0, bx1, s1 - 1.0, 0.5, TXT);
        }
    }

    /** The Spectrum tool: each colour emitter as a bar across the spectrum (red, green and blue at their wavelengths), the grey line
     * of the colour they mix, the chosen gel as its dotted levels, and the Hold Color Point button. */
    private static void spectrumBody(DeskEngine e, Box b, float[] c) {
        double x0 = b.x0, x1 = b.x1, s0 = b.s0 + (b.s1 - b.s0) * 0.12, s1 = b.s1;
        for (int i = 0; i < 40; i++) {
            double nm = 380 + 320.0 * i / 40;
            int rgb = ColorPicker.wavelengthRgb(nm);
            rect(x0 + (x1 - x0) * i / 40, x0 + (x1 - x0) * (i + 1) / 40, s0, s1, (rgb & 0xFCFCFC) >> 2);
        }
        double w = (x1 - x0) / 3;
        String[] names = {"Red", "Green", "Blue"};
        int[] cols = {0xD03030, 0x30C030, 0x3050D0};
        for (int k = 0; k < 3; k++) {
            double bx0 = x0 + k * w + 0.5, bx1 = x0 + (k + 1) * w - 0.5, top = s0 + (s1 - s0 - 0.2) * Math.max(0, Math.min(1, c[k] / 100.0));
            rect(bx0, bx1, s0, top, cols[k]);
            textC(names[k] + " " + Math.round(c[k]) + "%", bx0 - 0.5, bx1 + 0.5, s1 - 0.4, 0.45, TXT);
        }
        // the composite: a grey line through the bar heights
        for (int i = 0; i <= 60; i++) {
            double nm = 380 + 320.0 * i / 60, v = 0;
            double[] cen = {630, 535, 460};
            for (int k = 0; k < 3; k++) {
                v = Math.max(v, c[k] / 100.0 * Math.exp(-Math.pow((nm - cen[k]) / 30, 2)));
            }
            double px = x0 + (x1 - x0) * i / 60, py = s0 + (s1 - s0 - 0.2) * v;
            dot(px - 0.05, px + 0.05, py - 0.05, py + 0.05, 0xB0B0B0);
        }
        if (!e.gelLast.isEmpty()) {
            for (var g : ColorPicker.gels(e.gelLib)) {
                if (g.name().equals(e.gelLast)) {
                    double[] gv = {g.r(), g.g(), g.b()};
                    for (int k = 0; k < 3; k++) {
                        double gy = s0 + (s1 - s0 - 0.2) * gv[k] / 100.0;
                        for (int d = 0; d < 6; d++) {
                            double gx = x0 + k * w + 0.5 + d * (w - 1) / 6;
                            dot(gx, gx + (w - 1) / 12, gy - 0.04, gy + 0.04, 0xFFFFFF);
                        }
                    }
                    text(g.name(), x0 + 0.3, s1 - 1.0, 0.4, TXT);
                }
            }
        }
        boolean on = e.cpHold;
        frame(x0 + 0.2, x1 - 0.2, b.s0 + 0.1, s0 - 0.1, on ? EOS_AMBER : EOS_EDGE, on ? 0x3A2A10 : EOS_PANEL);
        textC("Hold Color Point", x0, x1, b.s0 + 0.35, 0.45, on ? ORANGE : TXT);
    }

    /** A thin line / dot in front of a chart, cut to the clip rectangle. */
    private static void dot(double x0, double x1, double s0, double s1, int rgb) {
        face(x0, x1, s0, s1, Z - 0.02, rgb);
    }

    private static void homeIcon(double cx, double cy) {
        rl(3, cx - 0.22, cx + 0.22, cy - 0.25, cy + 0.05, 0xD8DCE2);
        rl(3, cx - 0.12, cx + 0.12, cy + 0.05, cy + 0.2, 0xD8DCE2);
        rl(3, cx - 0.05, cx + 0.05, cy + 0.2, cy + 0.28, 0xD8DCE2);
    }

    /** One parameter as an Eos fader strip: name, value, Home, Max, the fader, Min. */
    private static void mlStrip(DeskEngine e, DeskLayout.MlCell c, int ch0) {
        int q = c.q();
        frame(c.x0(), c.x1(), c.s0(), c.s1(), EOS_EDGE_DIM, EOS_PANEL);
        String n = pname(q);
        textC(n.length() > 9 ? n.substring(0, 9) : n, c.x0(), c.x1(), c.s1() - 0.12, 0.42, TXT);
        int v = ch0 < 0 || !(q == DeskEngine.INT || e.hasParam(ch0, q)) ? -1 : pval(e, ch0, q);
        boolean manual = v >= 0 && (q == DeskEngine.INT ? e.prog[ch0] >= 0 : e.progP[ch0][q] >= 0);
        textC(v < 0 ? "" : q == DeskEngine.INT ? Integer.toString(v) : e.unitText(Math.max(0, ch0), q, v), c.x0(), c.x1(), c.s1() - 0.62, 0.42, manual ? 0xFFFF4040 : GREY);
        double[] z = DeskLayout.stripZones(c);
        double bx0 = c.x0() + 0.2, bx1 = c.x1() - 0.2;
        fl(1, bx0, bx1, z[1] + 0.08, z[0], EOS_EDGE, EOS_PANEL);
        homeIcon((bx0 + bx1) / 2, (z[0] + z[1]) / 2 + 0.05);
        mlBtn("Max", bx0, bx1, z[2] + 0.08, z[1], false);
        mlBtn("Min", bx0, bx1, c.s0() + 0.15, c.s0() + ML_BTN, false);
        double cx = (c.x0() + c.x1()) / 2, t0 = z[4], t1 = z[3];
        rl(1, cx - 0.55, cx + 0.55, t0, t1, EOS_PANEL);
        for (int k = 0; k <= 10; k++) {
            double y = t0 + (t1 - t0) * k / 10;
            rl(2, cx - 0.55, cx - 0.3, y - 0.02, y + 0.02, EOS_EDGE_DIM);
            rl(2, cx + 0.3, cx + 0.55, y - 0.02, y + 0.02, EOS_EDGE_DIM);
        }
        rl(2, cx - 0.05, cx + 0.05, t0, t1, EOS_EDGE_DIM);
        if (v >= 0) {
            double y = t0 + (t1 - t0) * v / 100.0;
            rl(3, cx - 0.75, cx + 0.75, y - 0.18, y + 0.18, manual ? 0xB04040 : 0x9AA0A8);
            rl(4, cx - 0.75, cx + 0.75, y - 0.03, y + 0.03, 0x101010);
        }
    }

    /** A block's tool: Pan/Tilt grid (with Home and Flip), color picker, gobo select. */
    /** The Eos shutter controls: the aperture with the four blades as they are, their letters, and the buttons below. */
    private static void shutterGraphic(DeskEngine e, DeskLayout.MlCell c, int ch0) {
        double x0 = c.x0() + 0.2, x1 = c.x1() - 0.2, lo = c.s0() + 0.2, hi = c.s1() - ML_TITLE, g0 = lo + (hi - lo) * DeskLayout.SHUT_BTN;
        double m = DeskLayout.SHUT_MARGIN, w = x1 - x0, h = hi - g0;
        double ax0 = x0 + w * m, ax1 = x1 - w * m, a0 = g0 + h * m, a1 = hi - h * m;
        rl(1, ax0, ax1, a0, a1, 0xC9C2A6);
        int n = 24;
        for (int b = 0; b < 4 && ch0 >= 0; b++) {
            float t = e.paramOut(ch0, DeskEngine.THRUST_A + 2 * b), tilt = e.paramOut(ch0, DeskEngine.ANGLE_A + 2 * b) - 50;
            double ia = Math.max(0, Math.min(100, t + tilt)) / 100, ib = Math.max(0, Math.min(100, t - tilt)) / 100;
            for (int i = 0; i < n; i++) {
                double f = (i + 0.5) / n, depth = ia + (ib - ia) * f, p = (double) i / n, q = (double) (i + 1) / n, aw = ax1 - ax0, ah = a1 - a0;
                if (depth <= 0.001) {
                    continue;
                }
                // corner a is the counterclockwise end of the edge
                switch (b) {
                    case 0 -> rl(2, ax0 + aw * p, ax0 + aw * q, a1 - ah * depth, a1, EOS_EDGE_DIM);
                    case 1 -> rl(2, ax1 - aw * depth, ax1, a1 - ah * q, a1 - ah * p, EOS_EDGE_DIM);
                    case 2 -> rl(2, ax1 - aw * q, ax1 - aw * p, a0, a0 + ah * depth, EOS_EDGE_DIM);
                    default -> rl(2, ax0, ax0 + aw * depth, a0 + ah * p, a0 + ah * q, EOS_EDGE_DIM);
                }
            }
        }
        double mx = (x0 + x1) / 2, my = (g0 + hi) / 2, ts = 0.38;
        textC("<  A  >", x0, x1, hi - 0.05, ts, ORANGE);
        textC("<  C  >", x0, x1, g0 + ts + 0.05, ts, ORANGE);
        textC("B", x1 - w * m, x1, my + ts / 2, ts, ORANGE);
        textC("D", x0, x0 + w * m, my + ts / 2, ts, ORANGE);
        double third = w / 3;
        String[] bl = {"Thrust Home", "Angle Home", "A>D"};
        for (int k = 0; k < 3; k++) {
            boolean on = k == 2 && e.shutterAD;
            frame(x0 + k * third + 0.04, x0 + (k + 1) * third - 0.04, lo, g0 - 0.06, EOS_EDGE, on ? 0x3A2A10 : EOS_PANEL);
            textC(bl[k], x0 + k * third, x0 + (k + 1) * third, (lo + g0) / 2 + 0.14, 0.26, on ? ORANGE : TXT);
        }
    }

    private static void mlTool(DeskEngine e, DeskLayout.MlCell c, int ch0, int[] sel) {
        frame(c.x0(), c.x1(), c.s0(), c.s1(), EOS_EDGE_DIM, EOS_PANEL);
        String[] name = {"", "Pan/Tilt", "Color Picker", "Shutters", "Gobo Select", ""};
        textC(name[c.page()], c.x0(), c.x1(), c.s1() - 0.12, 0.45, GREY);
        double ix0 = c.x0() + 0.2, ix1 = c.x1() - 0.2, b0 = c.s0() + 0.2 + (c.page() == 1 ? ML_BTN : 0), b1 = c.s1() - ML_TITLE;
        switch (c.page()) {
            case 3 -> shutterGraphic(e, c, ch0);
            case 1 -> {
                rl(1, ix0, ix1, b0, b1, 0x050506);
                double mx = (ix0 + ix1) / 2, my = (b0 + b1) / 2;
                rl(2, mx - 0.03, mx + 0.03, b0, b1, EOS_EDGE_DIM);
                rl(2, ix0, ix1, my - 0.03, my + 0.03, EOS_EDGE_DIM);
                for (int r = sel.length - 1; r >= 0; r--) {
                    int ch = sel[r];
                    if (!e.hasParam(ch, DeskEngine.PAN)) {
                        continue;
                    }
                    double px = ix0 + (ix1 - ix0) * e.paramOut(ch, DeskEngine.PAN) / 100.0, py = b0 + (b1 - b0) * e.paramOut(ch, DeskEngine.TILT) / 100.0;
                    int col = r == 0 ? EOS_AMBER : 0x8A6A30;
                    rl(3, px - 0.45, px + 0.45, py - 0.025, py + 0.025, col);
                    rl(3, px - 0.025, px + 0.025, py - 0.45, py + 0.45, col);
                    rl(4, px - 0.1, px + 0.1, py - 0.1, py + 0.1, col);
                }
                double w3 = (ix1 - ix0) / 3;
                fl(1, ix0, ix0 + w3 - 0.05, c.s0() + 0.15, c.s0() + ML_BTN, EOS_EDGE, EOS_PANEL);
                homeIcon(ix0 + w3 / 2, c.s0() + 0.5);
                mlBtn("Flip", ix0 + w3 + 0.05, ix0 + 2 * w3 - 0.05, c.s0() + 0.15, c.s0() + ML_BTN, false);
                mlBtn("V.Enc", ix0 + 2 * w3 + 0.05, ix1, c.s0() + 0.15, c.s0() + ML_BTN, e.mlVirtEnc);
            }
            case 2 -> {
                int cols = 28, rws = 12;
                for (int cx = 0; cx < cols; cx++) {
                    for (int cy = 0; cy < rws; cy++) {
                        int rgb = java.awt.Color.HSBtoRGB((cx + 0.5F) / cols, (cy + 0.5F) / rws, 1F) & 0xFFFFFF;
                        rl(1, ix0 + (ix1 - ix0) * cx / cols, ix0 + (ix1 - ix0) * (cx + 1) / cols, b0 + (b1 - b0) * cy / rws, b0 + (b1 - b0) * (cy + 1) / rws, rgb);
                    }
                }
                if (ch0 >= 0 && e.hasParam(ch0, DeskEngine.RED)) {
                    float[] hsb = java.awt.Color.RGBtoHSB(Math.round(e.paramOut(ch0, DeskEngine.RED) * 2.55F), Math.round(e.paramOut(ch0, DeskEngine.GREEN) * 2.55F),
                            Math.round(e.paramOut(ch0, DeskEngine.BLUE) * 2.55F), null);
                    double px = ix0 + (ix1 - ix0) * hsb[0], py = b0 + (b1 - b0) * hsb[1];
                    rl(2, px - 0.02, px + 0.02, b0, b1, 0xFFFFFF);
                    rl(2, ix0, ix1, py - 0.02, py + 0.02, 0xFFFFFF);
                }
            }
            default -> {
                var gft = ch0 < 0 ? null : e.fixture(ch0);
                if (gft != null && !gft.gobos().isEmpty()) {
                    goboEntries(e, gft, ch0, ix0, ix1, b0, b1);
                    return;
                }
                int cols = GOBO_SLOTS / 2;
                int cur = ch0 < 0 ? -1 : Math.round(e.paramOut(ch0, DeskEngine.GOBO) / 100F * (GOBO_SLOTS - 1));
                double cw = (ix1 - ix0) / cols, rh = (b1 - b0) / 2;
                for (int i = 0; i < GOBO_SLOTS; i++) {
                    double gx = ix0 + (i % cols) * cw, gy = b1 - (i / cols + 1) * rh;
                    fl(1, gx + 0.1, gx + cw - 0.1, gy + 0.1, gy + rh - 0.1, i == cur ? EOS_AMBER : EOS_EDGE, 0x08080A);
                    gobo(i, gx + cw / 2, gy + rh / 2 + 0.3, Math.min(cw, rh) * 0.28);
                    textC(i == 0 ? "open" : "gobo " + i, gx, gx + cw, gy + 0.62, 0.4, i == cur ? ORANGE : TXT);
                }
            }
        }
    }

    /**
     * The Image tool of a fixture whose profile names its gobos: each entry as its picture (a 16 x 16 bitmap drawn
     * as lit cells, so the web mirror gets the same faces) and its name, four across and two rows high, with a
     * scroll bar on the right when there are more.
     */
    private static void goboEntries(DeskEngine e, DeskEngine.FixtureType ft, int ch0, double ix0, double ix1, double b0, double b1) {
        int n = ft.gobos().size(), cols = DeskLayout.GOBO_COLS, rows = DeskLayout.GOBO_ROWS;
        int allRows = (n + cols - 1) / cols, maxRow = Math.max(0, allRows - rows), first = Math.max(0, Math.min(maxRow, e.goboRow));
        double gw = (ix1 - ix0) * DeskLayout.GOBO_BAR, cw = gw / cols, rh = (b1 - b0) / rows;
        int cur = ft.goboAt(Math.round(e.paramOut(ch0, DeskEngine.GOBO) * 255 / 100F));
        for (int k = 0; k < cols * rows; k++) {
            int i = (first + k / cols) * cols + k % cols;
            if (i >= n) {
                break;
            }
            var g = ft.gobos().get(i);
            double gx = ix0 + (k % cols) * cw, gy = b1 - (k / cols + 1) * rh;
            fl(1, gx + 0.1, gx + cw - 0.1, gy + 0.1, gy + rh - 0.1, i == cur ? EOS_AMBER : EOS_EDGE, 0x08080A);
            int[] bm = dev.tonyd365.stagedesk.desk.FixtureProfiles.bitmap(g.image());
            if (bm != null) {
                double side = Math.min(cw - 0.5, rh - 0.9), px = side / 16, ox = gx + (cw - side) / 2, oy = gy + rh - 0.3 - side;
                for (int y = 0; y < 16; y++) {
                    int x = 0;
                    while (x < 16) {
                        if ((bm[y] & (1 << (15 - x))) == 0) {
                            x++;
                            continue;
                        }
                        int x1 = x;
                        while (x1 < 16 && (bm[y] & (1 << (15 - x1))) != 0) {
                            x1++;
                        }
                        rl(2, ox + x * px, ox + x1 * px, oy + (15 - y) * px, oy + (16 - y) * px, 0xE8E8E0);
                        x = x1;
                    }
                }
            }
            textC(fit(g.name(), 0.4, cw - 0.3), gx, gx + cw, gy + 0.2, 0.4, i == cur ? ORANGE : TXT);
        }
        if (allRows > rows) {
            double bx0 = ix0 + gw + 0.15, bx1 = ix1;
            fl(1, bx0, bx1, b0, b1, EOS_EDGE_DIM, EOS_PANEL);
            double t0 = b1 - (b1 - b0) * first / allRows, t1 = b1 - (b1 - b0) * Math.min(allRows, first + rows) / allRows;
            rl(2, bx0 + 0.1, bx1 - 0.1, t1, t0, 0x9A9CA3);
        }
    }

    /** Layered drawing inside a frame: higher layers lie on top. */
    private static void rl(int layer, double x0, double x1, double s0, double s1, int rgb) {
        face(x0, x1, s0, s1, Z - 0.014 - layer * 0.004, rgb);
    }

    /** A rounded box from axis-aligned faces (also recorded for the web mirror): r is the corner radius. */
    private static void rbox(int layer, double x0, double x1, double s0, double s1, double r, int rgb) {
        r = Math.min(r, Math.min(x1 - x0, s1 - s0) / 2);
        double q = r * 0.3;
        rl(layer, x0 + r, x1 - r, s0, s1, rgb);
        rl(layer, x0, x1, s0 + r, s1 - r, rgb);
        rl(layer, x0 + q, x1 - q, s0 + q, s1 - q, rgb);
    }

    private static void fl(int layer, double x0, double x1, double s0, double s1, int edge, int fill) {
        face(x0, x1, s0, s1, Z - 0.014 - layer * 0.004, edge);
        face(x0 + 0.06, x1 - 0.06, s0 + 0.06, s1 - 0.06, Z - 0.016 - layer * 0.004, fill);
    }

    /** A small gobo pattern: open, dots, star, bars, ring, breakup... */
    private static void gobo(int i, double cx, double cy, double r) {
        int w = 0xE8E8E0;
        switch (i) {
            case 0 -> rl(3, cx - r, cx + r, cy - r, cy + r, w);
            case 1 -> {
                for (int k = 0; k < 6; k++) {
                    double a = k * Math.PI / 3;
                    rl(3, cx + Math.cos(a) * r * 0.65 - r * 0.18, cx + Math.cos(a) * r * 0.65 + r * 0.18, cy + Math.sin(a) * r * 0.65 - r * 0.18, cy + Math.sin(a) * r * 0.65 + r * 0.18, w);
                }
            }
            case 2 -> {
                rl(3, cx - r, cx + r, cy - r * 0.15, cy + r * 0.15, w);
                rl(3, cx - r * 0.15, cx + r * 0.15, cy - r, cy + r, w);
            }
            case 3 -> {
                for (int k = -2; k <= 2; k++) {
                    rl(3, cx + k * r * 0.4 - r * 0.1, cx + k * r * 0.4 + r * 0.1, cy - r, cy + r, w);
                }
            }
            case 4 -> {
                fl(2, cx - r, cx + r, cy - r, cy + r, w, 0x08080A);
                fl(3, cx - r * 0.55, cx + r * 0.55, cy - r * 0.55, cy + r * 0.55, w, 0x08080A);
            }
            case 5 -> {
                for (int k = 0; k < 9; k++) {
                    double dx = ((k * 37) % 9 - 4) / 4.0 * r * 0.8, dy = ((k * 53) % 7 - 3) / 3.0 * r * 0.8;
                    rl(3, cx + dx - r * 0.15, cx + dx + r * 0.15, cy + dy - r * 0.12, cy + dy + r * 0.12, w);
                }
            }
            case 6 -> {
                for (int k = 0; k < 4; k++) {
                    double s0 = r * (1 - k * 0.25);
                    rl(3, cx - s0, cx + s0, cy - r * 0.08 + (k - 1.5) * r * 0.5, cy + r * 0.08 + (k - 1.5) * r * 0.5, w);
                }
            }
            default -> {
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4;
                    rl(3, cx + Math.cos(a) * r * 0.5 - r * 0.25, cx + Math.cos(a) * r * 0.5 + r * 0.25, cy + Math.sin(a) * r * 0.5 - r * 0.06, cy + Math.sin(a) * r * 0.5 + r * 0.06, w);
                }
            }
        }
    }

    /** Optional per-cell text colour for the next list (row, column) -> argb. */
    private static java.util.function.BiFunction<Integer, Integer, Integer> cellColor;

    private static void list(DeskEngine e, int m, String title, String[] head, double[] col, List<String[]> rows) {
        drawTable(e, m, new Tabs.Table(title, head, col, rows));
    }

    /** Draws a list tab from its box tree (title, heads, rows, count; the rows are what the server hit-tests). */
    private static void drawTable(DeskEngine e, int m, Tabs.Table d) {
        curM = m;
        curTable = d;
        Box root = Tabs.layoutIn(Tabs.table(e, m, e.displays.current(m), d), m);
        drawBox(e, root);
        curTable = null;
    }

    /** CP2: the Color Path display: every path with the fade it gives (from the first selected channel as it is to what was set by
     * hand; red to blue without one), the scrub bar of the Fade display and Replay. */
    private static void pathsTab(DeskEngine e, int m) {
        List<Integer> ps = e.pathList();
        double[] col = {1, 4, 20};
        Tabs.Table d = new Tabs.Table("Color Path", new String[] {"#", "Path", "Fade"}, col, null);
        d.total = ps.size() + 2;
        d.rowDraw = (b, idx) -> {
            double s = b.s1;
            if (b.row % 2 == 1) {
                rect(0.3, 45.7, s - LIST_ROW_H, s, EOS_PANEL);
            }
            int n = 24;
            double x0 = col[2], w = (44.5 - x0) / n;
            if (idx < ps.size()) {
                int p = ps.get(idx);
                boolean sel = p == e.pathSel;
                text(Integer.toString(p), col[0], s - 0.17, 0.42, sel ? ORANGE : TXT);
                text(fit(p < DeskEngine.PATHS.length ? DeskEngine.PATHS[p] : "User " + p + (e.labels.containsKey("PATH " + p) ? " " + e.labels.get("PATH " + p) : ""), 0.7, col[2] - col[1] - 0.3),
                        col[1], s - 0.17, 0.42, sel ? ORANGE : TXT);
                for (int i = 0; i < n; i++) {
                    rect(x0 + i * w, x0 + (i + 1) * w, s - LIST_ROW_H + 0.12, s - 0.12, e.pathColorAt(p, (i + 0.5F) / n));
                }
                if (sel) {
                    double mx = x0 + n * w * e.pathScrub / 100;
                    rect(mx - 0.06, mx + 0.06, s - LIST_ROW_H + 0.02, s - 0.02, 0xFFFFFF);
                }
            } else if (idx == ps.size()) {
                text("Scrub", col[0], s - 0.17, 0.42, TXT);
                text(Math.round(e.pathScrub) + "%", col[1], s - 0.17, 0.42, DIM);
                rect(x0, x0 + n * w, s - 0.65, s - 0.55, EOS_EDGE_DIM);
                double mx = x0 + n * w * e.pathScrub / 100;
                rect(mx - 0.15, mx + 0.15, s - LIST_ROW_H + 0.1, s - 0.1, EOS_AMBER);
            } else {
                text("Replay", col[0], s - 0.17, 0.42, e.pathPlay ? ORANGE : TXT);
                int c = e.pathColorAt(e.pathSel, e.pathScrub / 100);
                rect(col[2], col[2] + 4, s - LIST_ROW_H + 0.12, s - 0.12, c);
                text("tap a path, then Replay or the scrub bar", col[2] + 5, s - 0.17, 0.42, DIM);
            }
        };
        drawTable(e, m, d);
    }

    private static List<String[]> magicSheetRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        for (int n : e.msNumbers()) {
            int objs = n == e.msCur ? e.msObj.size() : e.msSheets.get(n).obj.size();
            r.add(new String[] {Integer.toString(n), e.labels.getOrDefault("MSHEET " + n, ""), Integer.toString(objs), n == e.msCur ? "open" : ""});
        }
        return r;
    }

    /** The Patch Augment3d sub-tab: the place (blocks from the desk) and the orientation (degrees) of every channel; * marks values set by hand. */
    private static List<String[]> a3dRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        var g = e.g5b;
        for (int ch = 0; ch < DeskEngine.CHANNELS; ch++) {
            float[] p = g.pos(ch);
            String mark = g.ov[ch] != null ? "*" : "";
            r.add(p == null ? new String[] {Integer.toString(ch + 1), e.fixture(ch).name(), "-", "-", "-", "-", "-", "-"}
                    : new String[] {Integer.toString(ch + 1), e.fixture(ch).name(), num(p[0]) + mark, num(p[1]) + mark, num(p[2]) + mark, num(p[3]), num(p[4]), num(p[5])});
        }
        return r;
    }

    private static String num(float f) {
        return Math.abs(f - Math.round(f)) < 0.05 ? Integer.toString(Math.round(f)) : String.format("%.1f", f);
    }

    private static List<String[]> patchRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        byte[] all = e.dmxAll();
        for (int ch = 0; ch < DeskEngine.CHANNELS; ch++) {
            int len = e.g5b.footprint(ch);
            String addr = e.patch[ch] == 0 ? "-" : (e.addrView == 1 ? Integer.toString(e.patch[ch])
                    : e.addrView == 2 ? Integer.toString(DeskEngine.addrOf(e.patch[ch])) : DeskEngine.addrStr(e.patch[ch]))
                    + (len > 1 ? "-" + DeskEngine.addrOf(e.patch[ch] + len - 1) : "");
            var parts = e.chParts.get(ch);
            if (parts != null) {
                // parts: "+ P2 1/101"
                for (var pe : parts.entrySet()) {
                    addr += "  + P" + pe.getKey() + " " + (pe.getValue()[1] > 0 ? DeskEngine.addrStr(pe.getValue()[1]) : "-");
                }
            }
            String attr = e.attrTags(ch) + (e.preheat[ch] > 100 ? " Preheat Preset" : e.preheat[ch] > 0 ? " Preheat " + e.preheat[ch] + "%" : ""), txt = patchText(e, ch);
            // Output: the value of every address of the fixture. The cell runs over the empty Attributes and Text cells after it; what
            // still does not fit is left out whole value by whole value and counted ("+3"), never shrunk
            double room = (!attr.isEmpty() ? 37 : !txt.isEmpty() ? 41.5 : 45.5) - 28.5 - 0.4;
            String out = "";
            if (e.patch[ch] > 0 && e.patch[ch] <= all.length) {
                int n = Math.min(len, all.length - e.patch[ch] + 1), shown = 0;
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < n; i++) {
                    String v = Integer.toString(all[e.patch[ch] - 1 + i] & 0xFF);
                    String more = i + 1 < n ? " +" + (n - i - 1) : "";
                    String next = sb + (i > 0 ? " " : "") + v;
                    if (i > 0 && tw(next + more, 0.7) > room) {
                        break;
                    }
                    sb.append(i > 0 ? " " : "").append(v);
                    shown++;
                }
                out = sb + (shown < n ? " +" + (n - shown) : "");
            }
            r.add(new String[] {(e.overlaps(ch) ? "! " : "") + (ch + 1), addr, e.fixture(ch).name(), e.chanLabel(ch), out, attr, txt});
        }
        return r;
    }

    /** P19: the first filled text field of a channel, "n: text" (+ the number of the others). */
    private static String patchText(DeskEngine e, int ch) {
        String first = "";
        int more = 0;
        for (int n = 1; n <= 10; n++) {
            String x = e.chanText(ch, n);
            if (x.isEmpty()) {
                continue;
            }
            if (first.isEmpty()) {
                first = n + ": " + x;
            } else {
                more++;
            }
        }
        return first + (more > 0 ? " +" + more : "");
    }

    /** Patch by address: every DMX address, the channel (and its slot) patched there, and the output value. */
    private static List<String[]> patchAddrRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        byte[] dmx = e.dmx();
        for (int a = 1; a <= 512; a++) {
            int abs = e.universe * 512 + a;
            int ch = e.channelAt(abs);
            // a multi-address fixture: each address shows the parameter it carries (Eos: "1 Red")
            String chs = "";
            int[] pa = e.partAt(abs);
            var ft = pa != null ? DeskEngine.LIBRARY.get(e.chParts.get(pa[0]).get(pa[1])[0]) : ch >= 0 ? e.fixture(ch) : null;
            if (ch >= 0) {
                int[] sl = ft.slots();
                int start = pa != null ? e.chParts.get(pa[0]).get(pa[1])[1] : e.patch[ch];
                int q = sl[abs - start];
                chs = (ch + 1) + (pa != null ? " P" + pa[1] : "")
                        + (sl.length > 1 ? " " + DeskEngine.slotName(q) : "");
            }
            r.add(new String[] {(e.universe + 1) + "/" + a, chs, ch < 0 ? "" : ft.name(), ch < 0 ? "" : e.chanLabel(ch),
                Integer.toString(dmx[a - 1] & 0xFF)});
        }
        return r;
    }

    /** The Alert column: the learned time, or while the cue runs the count-up (learning) / countdown to the next expected Go. */
    private static String alertCell(DeskEngine e, int k) {
        int[] a = e.alertState(k);
        return a[0] == 0 ? "" : time(a[1]);
    }

    /** The cells of a cue row as the PSD and the Cue List Index write them (columns {@link Tabs#CUE_HEAD}). */
    static String[] psdCells(DeskEngine e, java.util.TreeMap<Integer, DeskEngine.Cue> vc, int vl, int k, boolean running, boolean manRun) {
        DeskEngine.Cue c = vc.get(k);
        Integer prev = vc.lowerKey(k);
        DeskEngine.Cue pc = prev == null ? null : vc.get(prev);
        boolean fired = pc != null && (pc.follow >= 0 || pc.hang != -1);
        int dur = c.delay + Math.max(Math.max(c.up, c.down), Math.max(c.ftime, Math.max(c.ctime, c.btime)));
        boolean partAssert = false, partMark = false;
        boolean[] disc = new boolean[4];
        for (int ch = 0; ch < DeskEngine.CHANNELS; ch++) {
            partAssert |= c.assertCh[ch];
            partMark |= c.markCh[ch];
            for (int kk = 0; kk < 4; kk++) {
                disc[kk] |= c.chTime[ch * 4 + kk] >= 0;
            }
        }
        boolean autoBlk = false;
        for (boolean ab : c.autoBlk) {
            autoBlk |= ab;
        }
        // the LTP flag columns, Eos letters: M mark (m AutoMark), B block (b channel block, I intensity block, underlined
        // = a system AutoBlock), A assert (a channel assert, * AllFade), P preheat, MV L/D/+ live and dark moves, R release
        String fM = c.mark || partMark ? "M" : e.autoMark && e.autoMarked(vc, k) ? "m" : "";
        String fB = c.blocked ? "B" : anyBlock(c) ? "b" : c.iblock ? "I" : autoBlk ? "_b" : "";
        String fA = (c.asserted ? "A" : partAssert ? "a" : "") + (c.allFade ? "*" : "");
        String link = c.linkKey < 0 ? "" : vc.containsKey(c.linkKey) || c.linkList != vl
                ? (c.linkList == vl || c.linkList < 0 ? "" : c.linkList + "/") + DeskEngine.cueName(c.linkKey) : "*";
        // Man: the master faders run the cue (red while they do), TD: Time Disable, the cue is a cut
        String mt = manRun || c.manualTime ? "Man" : c.timeDis ? "TD" : null;
        Integer rt = e.rtc.get(k);
        // Focus / Color / Beam: a value only when the category has its own time in the cue (+ = discrete channel times)
        return new String[] {(fired ? ">" : "") + DeskEngine.cueName(k), mt != null ? mt : time(c.up) + (disc[0] ? "+" : ""), mt != null ? mt : time(c.down),
            mt != null ? "" : (c.ftime >= 0 ? time(c.ftime) : "") + (disc[1] ? "+" : ""),
            mt != null ? "" : (c.ctime >= 0 ? time(c.ctime) : "") + (disc[2] ? "+" : ""),
            mt != null ? "" : (c.btime >= 0 ? time(c.btime) : "") + (disc[3] ? "+" : ""),
            mt != null ? mt : running && e.psdCountdown ? "-" + String.format("%.1f", e.fades.remaining()) : time(dur),
            fM, fB, fA, c.preheat ? "P" : "", e.moveInd(vc, k), "",
            c.follow >= 0 ? "F" + time(c.follow) : c.hang != -1 ? "H" + time(c.hang) : "", link,
            c.loop < 0 ? "" : c.loop == 0 ? "Inf" : Integer.toString(c.loop), c.curve < 0 ? "" : Integer.toString(c.curve >= 1000 ? c.curve - 1000 : 901 + c.curve),
            c.rate == 100 ? "" : c.rate + "%", c.label, c.scene, c.fxText(),
            e.g3.linkText(c, vl)
            + c.fxh.bpm.keySet().stream().map(bk -> bk / 100000L).distinct().map(n -> "E" + n + "* ").collect(java.util.stream.Collectors.joining())
            + (rt == null ? "" : String.format("%02d:00", (rt / 1000 + 6) % 24)), alertCell(e, k), c.note};
    }

    /** Group List [Tab 17] after Eos: blind-blue header, one row per group (number, label, channels in stored or numeric order),
     * the group being edited in gold, Group List softkeys below. */
    private static void groupList(DeskEngine e, int m) {
        String[] head = {"Group", "Label", "Count", "Channels"};
        double[] col = {0.8, 4.2, 13.2, 16.2};
        List<Integer> keys = new ArrayList<>(e.groups.keySet());
        if (e.groupEdit > 0 && !e.groups.containsKey(e.groupEdit)) {
            keys.add(e.groupEdit);
            java.util.Collections.sort(keys);
        }
        Tabs.Table d = new Tabs.Table("", head, col, null);
        d.extra.add(Box.at(0.3, 45.7, CONTENT_S1 - 0.95, CONTENT_S1 + 0.05).noClip().paint("groupHead", null));
        d.total = keys.size();
        d.countX = 40;
        d.countS = CONTENT_S1 - 0.1;
        d.rowDraw = (b, idx) -> {
            int k = keys.get(idx);
            int[] v = e.groups.getOrDefault(k, new int[0]).clone();
            if (e.groupNumeric) {
                java.util.Arrays.sort(v);
            }
            double s = b.s1;
            boolean ed = k == e.groupEdit;
            if (ed) {
                fl(0, 0.3, 45.7, s - LIST_ROW_H + 0.05, s - 0.05, EOS_AMBER, 0x2A2010);
            } else if (b.row % 2 == 1) {
                rect(0.3, 45.7, s - LIST_ROW_H, s, EOS_PANEL);
            }
            text(DeskEngine.tname(k) + (e.groupIcon(k).isEmpty() ? "" : " " + e.groupIcon(k)), col[0], s - 0.17, 0.42, ed ? ORANGE : TXT);
            text(fit(e.labels.getOrDefault("GROUP " + k, ""), 0.65, col[2] - col[1] - 0.3), col[1], s - 0.32, 0.65, TXT);
            text(Integer.toString(v.length), col[2], s - 0.32, 0.65, DIM);
            StringBuilder sb = new StringBuilder();
            int[] subs = e.groupSubs.get(k);
            if (subs != null && !e.groupNumeric) {
                // G2: a subgroup is written in parentheses
                int at = 0;
                for (int sz : subs) {
                    sb.append(sb.isEmpty() ? "" : ", ").append(sz > 1 ? "(" : "");
                    for (int q = 0; q < sz && at < v.length; q++, at++) {
                        sb.append(q > 0 ? " " : "").append(v[at] + 1);
                    }
                    sb.append(sz > 1 ? ")" : "");
                }
                v = new int[0];
            }
            for (int i = 0; i < v.length; i++) {
                // runs of consecutive channels read as "1 Thru 5", as Eos prints them
                int j = i;
                while (j + 1 < v.length && v[j + 1] == v[j] + 1) {
                    j++;
                }
                sb.append(sb.isEmpty() ? "" : ", ").append(v[i] + 1);
                if (j - i >= 2) {
                    sb.append(" Thru ").append(v[j] + 1);
                    i = j;
                }
            }
            text(fit(sb.toString(), 0.65, 45.4 - col[3]), col[3], s - 0.32, 0.65, sb.isEmpty() ? DIM : TXT);
        };
        drawTable(e, m, d);
        if (keys.isEmpty()) {
            text("No groups. Group n Enter, then channels Enter (e.g. 7 1 Thru 8 2 Enter).", 0.8, LIST_TOP - 0.3, 0.6, DIM);
        }
    }

    /** Cue List Index (Tab 16) as Eos: the cues of the working list on top (the PSD's columns), then every cue list with where it
     * plays and its properties. */
    private static final String[] INDEX_HEAD = {"List", "Cues", "Playback", "Current", "Pending", "Pri", "Bkg", "Asrt", "Mode", "Back 1st", "Go Last", "Stomp", "Master", "Solo", "Partition"};

    private static List<String[]> cueListIndexRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        for (var en : e.lists.entrySet()) {
            int n = en.getKey();
            String pb = n == e.list ? "Master" : e.bgpb.containsKey(n) ? "Background" : "";
            String cur = n == e.list && e.current >= 0 ? DeskEngine.cueName(e.current) : "";
            String pend = "";
            if (n == e.list) {
                Integer p = e.pending();
                pend = p == null ? "" : DeskEngine.cueName(p);
            }
            for (int sl = 0; sl < DeskEngine.SUBS; sl++) {
                if (e.fpb[sl] != null && e.fpb[sl].list == n) {
                    pb = (pb.isEmpty() ? "" : pb + ", ") + "Fader " + (sl + 1);
                    cur = e.fpb[sl].current >= 0 ? DeskEngine.cueName(e.fpb[sl].current) : cur;
                    Integer p = e.fpb[sl].pending(e);
                    pend = p == null ? pend : DeskEngine.cueName(p);
                }
            }
            r.add(new String[] {Integer.toString(n), Integer.toString(en.getValue().size()), pb, cur, pend,
                Integer.toString(e.priority(n)), e.listProp(n, DeskEngine.L_BACKGROUND) ? "Yes" : "-", e.listProp(n, DeskEngine.L_ASSERT) ? "Yes" : "-",
                e.listProp(n, DeskEngine.L_HTP) ? "HTP" : "LTP", DeskEngine.LC_BACK_NAMES[e.backFromFirst(n)], DeskEngine.LC_BACK_NAMES[e.goFromLast(n)],
                DeskEngine.LC_STOMP_NAMES[e.listCfg(n, DeskEngine.LC_STOMP)], new String[] {"Prop", "Int", "Man"}[e.masterType(n)],
                e.listProp(n, DeskEngine.L_SOLO) ? "Solo" : "-", e.partitionName(n).isEmpty() ? "-" : e.partitionName(n)});
        }
        return r;
    }

    /** The Cue List Index: the list half (a row per cue list) and under it the cue half with the PSD's cue columns. */
    private static void cueListIndex(DeskEngine e, int m) {
        List<String[]> lists = cueListIndexRows(e);
        var keys = new ArrayList<>(e.cues.keySet());
        double[] col = DeskLayout.CUES_COLS.clone();
        // list-half widths so "Do Nothing", "Disable" and "Partition" fit: Playback gives 0.5, Back 1st gives the rest
        for (int i = 3; i <= 9; i++) {
            col[i] -= 0.5;
        }
        col[10] = 28.0; col[11] = 32.8; col[12] = 36.3; col[13] = 39.3; col[14] = 41.4;
        Tabs.Table d = new Tabs.Table("Cue List Index", INDEX_HEAD, col, null);
        int nl = lists.size();
        if (!e.g4.cfgOn(Displays.CUES, "cues")) {
            keys.clear(); // Cue List Index configuration: Display Cues off leaves only the cue lists
        }
        d.total = nl + 2 + keys.size();
        d.countX = 40;
        d.rowDraw = (b, idx) -> {
            double s = b.s1;
            if (idx < nl) {
                if (b.row % 2 == 1) {
                    rect(0.3, 45.7, s - LIST_ROW_H, s, EOS_PANEL);
                }
                int listNo = Integer.parseInt(lists.get(idx)[0]);
                if (listNo == e.list) {
                    fl(0, 0.3, 45.7, s - LIST_ROW_H + 0.05, s - 0.05, EOS_AMBER, 0x2A2010);
                }
                String[] row = lists.get(idx);
                for (int i = 0; i < row.length; i++) {
                    double wMax = (i + 1 < col.length ? col[i + 1] : 45.5) - col[i] - 0.2;
                    text(fit(row[i], 0.7, wMax), col[i], s - 0.17, 0.42, listNo == e.list && i == 0 ? ORANGE : TXT);
                }
            } else if (idx == nl) {
                text("Cues of list " + e.list + (e.labels.containsKey("LIST " + e.list) ? "  " + e.labels.get("LIST " + e.list) : ""), col[0], s - 0.17, 0.42, ORANGE);
            } else if (idx == nl + 1) {
                rect(0.3, 45.7, s - LIST_ROW_H, s, 0x161618);
                double x = 0.4;
                for (int i = 0; i < Tabs.CUE_HEAD.length && x < Tabs.CUE_EDGE; i++) {
                    text(Tabs.CUE_HEAD[i], x + 0.15, s - 0.3, 0.46, GREY);
                    x += Tabs.CUE_W[i];
                }
            } else {
                int k = keys.get(idx - nl - 2);
                boolean isCur = k == e.current;
                if (isCur) {
                    rect(0.3, 45.7, s - LIST_ROW_H + 0.05, s, 0x2E2410);
                }
                if (k == e.selCue) {
                    fl(1, 0.3, 45.7, s - LIST_ROW_H + 0.05, s - 0.03, EOS_AMBER, isCur ? 0x2E2410 : 0x0A0A0B);
                }
                String[] cells = psdCells(e, e.cues, e.list, k, false, false);
                double x = 0.4;
                for (int i = 0; i < cells.length && x < Tabs.CUE_EDGE; i++) {
                    text(fit(cells[i].startsWith("_") ? cells[i].substring(1) : cells[i], 0.62, Math.min(x + Tabs.CUE_W[i], 45.6) - x - 0.2), x + 0.15, s - 0.3, 0.62, isCur ? (0xFF000000 | EOS_AMBER) : TXT);
                    x += Tabs.CUE_W[i];
                }
            }
        };
        drawTable(e, m, d);
    }

    private static List<String[]> subRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        for (int s = 0; s < DeskEngine.SUBS; s++) {
            int on = 0;
            for (byte b : e.subContent[s]) {
                on += b != 0 ? 1 : 0;
            }
            String btn = DeskEngine.SUB_BTN[Math.max(0, Math.min(DeskEngine.SUB_BTN.length - 1, e.subBumpMode[s]))];
            r.add(new String[] {Integer.toString(s + 1), e.subLabel(s), e.subEff(s) + "%", e.subModeName(s),
                Integer.toString(on), btn + (e.subBump[s] ? " *" : ""), e.subTimed(s) ? time(e.subUp[s]) : "",
                e.subTimed(s) ? (e.subDwell[s] < 0 ? "Hold" : time(e.subDwell[s])) : "", e.subTimed(s) ? time(e.subDown[s]) : "",
                Integer.toString(e.subPriority(s)), e.subLtp[s] ? "LTP" : "HTP", e.subExcl[s] ? "Ex" : "", e.subNoRec[s] ? "X" : "", e.subNoGM[s] ? "X" : ""});
        }
        return r;
    }

    private static int firstNormal(List<String[]> rows) {
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).length > 2 && rows.get(i)[2].isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    private static List<String[]> historyRows(DeskEngine e) {
        return e.historyView();
    }

    /** Color Picker, laid out like the reference: chart, brightness bar, tool and library buttons, gels, fields. */
    private static final List<String[]> MANUAL_ROWS = List.of(
        new String[] {"1 Thru 10 @ Full Enter", "levels; + and - add / remove channels"},
        new String[] {"@ 0 Thru 100", "fan levels across the selection"},
        new String[] {"Record Cue 5 Time 3 / 5", "record with up / down times"},
        new String[] {"Update [Trace] [Q Only]", "manual values into the current cue"},
        new String[] {"Cue 2 / 5 Enter", "go to cue 5 of list 2"},
        new String[] {"Cue 5 Part 1 Time 8", "part timing"},
        new String[] {"Cue 5 Color Palette Time 6", "colour time"},
        new String[] {"Cue 5 Follow 2 / Hang 2", "automatic go"},
        new String[] {"Cue 5 Mark / Block / Assert", "cue flags"},
        new String[] {"Record Group 1 / CP 1", "groups and palettes from the selection"},
        new String[] {"@ CP 1 Enter", "recall a palette"},
        new String[] {"Effect 3 [Out]", "run / stop an effect"},
        new String[] {"Query Full", "select by what is on stage"},
        new String[] {"Recall From Cue 5", "take a cue's values"},
        new String[] {"Park, Capture, Rem Dim, Sneak", "manual control"},
        new String[] {"Learn Macro 5 ... Learn", "record keys; Macro 5 plays them"},
        new String[] {"Cue 5 Label", "type a label on monitor 1"},
        new String[] {"Blind, Format, Live", "edit without output, spreadsheet"},
        new String[] {"Tab 27 Enter", "open a display by number"},
        new String[] {"Shift + Clear / Undo", "clear the line / redo"});

    private static List<String[]> rtcRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        for (var c : e.cues.entrySet()) {
            Integer t = e.rtc.get(c.getKey());
            String when = t == null ? "-" : String.format("%02d:00 %s", (t / 1000 + 6) % 24, t == 0 ? "(morning)" : t == 6000 ? "(noon)"
                    : t == 12000 ? "(dusk)" : t == 13000 ? "(night)" : t == 18000 ? "(midnight)" : "(dawn)");
            r.add(new String[] {e.list + "/" + DeskEngine.cueName(c.getKey()), when, c.getValue().label});
        }
        return r;
    }

    private static List<String[]> diagRows(DeskBlockEntity be) {
        DeskEngine e = be.engine;
        int patched = 0;
        java.util.Set<Integer> unis = new java.util.TreeSet<>();
        for (int a : e.patch) {
            patched += a > 0 ? 1 : 0;
            if (a > 0) {
                unis.add(DeskEngine.uniOf(a));
            }
        }
        return List.of(new String[] {"DMX network", be.netName.isEmpty() ? "none" : be.netName},
                new String[] {"Universe", (e.universe + 1) + "   (patched: " + (unis.isEmpty() ? "none" : unis.toString().replaceAll("[\\[\\]]", "")) + ")"},
                new String[] {"Fixtures on the universe", Integer.toString(be.consumers)},
                new String[] {"Channels patched", patched + " of " + DeskEngine.CHANNELS},
                new String[] {"Cue lists / cues", e.lists.size() + " / " + e.cues.size()},
                new String[] {"Effects running", Integer.toString(e.fx.running.size())},
                new String[] {"Grand Master", e.grandMaster + "%" + (e.blackout ? " (blackout)" : "")});
    }

    private static List<String[]> encMapRows() {
        List<String[]> r = new ArrayList<>();
        for (int i = 0; i < DeskEngine.ENC_PAGES.length; i++) {
            StringBuilder sb = new StringBuilder();
            for (int q : DeskEngine.ENC_PARAMS[i]) {
                sb.append(sb.isEmpty() ? "" : ", ").append(q == DeskEngine.INT ? "Intensity" : DeskEngine.PARAMS[q]);
            }
            r.add(new String[] {DeskEngine.ENC_PAGES[i], sb.toString()});
        }
        return r;
    }

    private static List<String[]> faderRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        for (int s = 0; s < DeskEngine.SUBS; s++) {
            int on = 0;
            for (byte b : e.subContent[s]) {
                on += b != 0 ? 1 : 0;
            }
            boolean pb = e.fpb[s] != null;
            r.add(new String[] {Integer.toString(s + 1) + (e.subLabel(s).isEmpty() ? "" : " " + e.subLabel(s)), e.subLevel[s] + "%", e.subInhibit[s] ? "Inhibitive" : "Additive", Integer.toString(on),
                DeskEngine.SUB_BTN[Math.max(0, Math.min(DeskEngine.SUB_BTN.length - 1, e.subBumpMode[s]))], DeskEngine.FT_NAMES[pb ? e.pbType(e.fpb[s]) : e.fType[s]] + (pb ? (e.tempText(s).isEmpty() ? " (L" + e.fpb[s].list + ")" : " (" + e.tempText(s) + ")") : ""),
                DeskEngine.FB_NAMES[e.fBtnA[s]], DeskEngine.FB_NAMES[e.fBtnB[s]]});
        }
        return r;
    }

    private static List<String[]> curveRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        for (int c = 0; c < DeskEngine.CURVES.length; c++) {
            StringBuilder shape = new StringBuilder();
            for (int k = 0; k <= 10; k++) {
                int v = Math.round(DeskEngine.curve(c, k * 10, e.userCurve) / 100F * 7);
                shape.append("_.,-~*'^".charAt(Math.max(0, Math.min(7, v))));
            }
            int n = 0;
            for (int ch = 0; ch < DeskEngine.CHANNELS; ch++) {
                n += e.curve[ch] == c ? 1 : 0;
            }
            String sh = c == DeskEngine.CURVES.length - 1
                    ? e.userCurve[0] + "  " + e.userCurve[1] + "  " + e.userCurve[2] + "  " + e.userCurve[3] + "  " + e.userCurve[4] + " (tap)"
                    : shape.toString();
            r.add(new String[] {Integer.toString(901 + c), DeskEngine.CURVES[c], sh, Integer.toString(n)});
        }
        for (var en : e.curves.entrySet()) {
            var cv = en.getValue();
            StringBuilder shape = new StringBuilder();
            for (int k = 0; k <= 10; k++) {
                int v = Math.round(e.curveOut(1000 + en.getKey(), k * 10) / 100F * 7);
                shape.append("_.,-~*'^".charAt(Math.max(0, Math.min(7, v))));
            }
            int n = 0;
            for (int ch = 0; ch < DeskEngine.CHANNELS; ch++) {
                n += e.curve[ch] == 1000 + en.getKey() ? 1 : 0;
            }
            r.add(new String[] {Integer.toString(en.getKey()), e.curveName(1000 + en.getKey()).replaceFirst("^Curve \\d+ ?", "").isEmpty() ? "Curve " + en.getKey()
                    : e.curveName(1000 + en.getKey()).replaceFirst("^Curve \\d+ ?", ""), shape + " " + cv.pts.length + (cv.stepped ? " pts, stepped" : " pts"),
                Integer.toString(n)});
        }
        return r;
    }

    /** Some channels are blocked in the cue, but not the whole cue. */
    private static boolean anyBlock(DeskEngine.Cue c) {
        for (boolean b : c.blockedCh) {
            if (b) {
                return true;
            }
        }
        return false;
    }

    private static void blindSpreadsheet(DeskEngine e, int m) {
        // Eos: targets (cues, presets, palettes, submasters) down the side, channels and parameters across; edits are immediate
        var g = e.g4;
        List<Integer> keys = g.sheetKeys();
        List<int[]> cols = g.sheetCols();
        int first = g.sheetFirst(e.displays.scroll[m]);
        double cw = dev.tonyd365.stagedesk.desk.Gap4.SHEET_CW, x0 = dev.tonyd365.stagedesk.desk.Gap4.SHEET_X0;
        int ncol = (int) ((45.4 - x0) / cw);
        Tabs.Table d = new Tabs.Table("", new String[0], new double[0], null);
        d.total = Integer.MAX_VALUE;
        d.count = false;
        d.extra.add(Box.at(0.3, 45.7, LIST_HEAD - 0.85, CONTENT_S1 + 0.05).noClip().paint("blindHead", new Object[] {cols, first, ncol}));
        d.rowDraw = (b, idx) -> {
            if (b.row >= keys.size()) {
                return;
            }
            int k = keys.get(b.row);
            double s = b.s1;
            if (k == e.blindKey) {
                fl(0, 0.3, 45.7, s - LIST_ROW_H + 0.05, s - 0.05, EOS_AMBER, 0x2A2010);
            }
            text(fit(g.sheetName(k), 0.55, x0 - 0.9), 0.5, s - 0.3, 0.55, TXT);
            DeskEngine.Cue c = e.blindKind.equals("CUE") ? e.blindCues().get(k) : null;
            Integer pk = c == null ? null : e.blindCues().lowerKey(k);
            for (int i = 0; i < ncol && first + i < cols.size(); i++) {
                int ch = cols.get(first + i)[0], q = cols.get(first + i)[1];
                int stv = k == e.blindKey ? (q == DeskEngine.INT ? e.stagedLevel(ch) : e.stagedParam(ch, q)) : DeskEngine.STG_NONE;
                if (stv != DeskEngine.STG_NONE) {
                    textC(stv < 0 ? "" : stv >= 100 && q == DeskEngine.INT ? "FL" : Integer.toString(stv), x0 + i * cw, x0 + (i + 1) * cw, s - 0.3, 0.5, C_STAGED); // Staging Mode
                    continue;
                }
                int v = g.sheetValue(k, ch, q);
                if (v < 0 && q != DeskEngine.INT || v <= 0 && q == DeskEngine.INT && !g.sheetOwn(k, ch, q)) {
                    continue;
                }
                boolean own = g.sheetOwn(k, ch, q);
                int col = own ? C_UP : C_TRACK;
                if (c != null && q == DeskEngine.INT) {
                    int prev = pk == null ? 0 : e.trackedLevel(e.blindCues(), pk, ch);
                    col = c.blockedCh[ch] || c.autoBlk[ch * (DeskEngine.NP + 1)] && c.expl[ch] ? C_BLOCK : !c.expl[ch] ? C_TRACK : v > prev ? C_UP : v < prev ? C_DOWN : C_TRACK;
                }
                String txt = q == DeskEngine.INT ? (v >= 100 ? "FL" : Integer.toString(v)) : Integer.toString(v);
                textC(txt, x0 + i * cw, x0 + (i + 1) * cw, s - 0.3, 0.5, col);
            }
        };
        drawTable(e, m, d);
    }

    private static List<String[]> sheetRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        for (int ch : e.flexiChans()) {
            String[] row = new String[10];
            row[0] = Integer.toString(ch + 1);
            row[1] = Integer.toString(level(e, ch));
            for (int q = 0; q < DeskEngine.NP; q++) {
                row[2 + q] = e.fixture(ch).has(q) ? Integer.toString(Math.round(e.paramLive(ch, q))) : "";
            }
            row[9] = e.fixture(ch).name();
            r.add(row);
        }
        return r;
    }

    /** The level a channel shows: the blind cue's value in Blind, else the output. */
    static int level(DeskEngine e, int ch) {
        if (e.blind) {
            return Math.max(0, e.blindValue(ch, DeskEngine.INT)); // Blind shows the target, not the stage
        }
        return Math.round(e.output(ch));
    }

    /** Park display (Eos): two halves, the parked channels and their parameters, then the parked addresses with the channel and
     * parameter each affects; the parked values are white. */
    private static void parkTab(DeskEngine e, int m) {
        List<String[]> rows = parkRows(e);
        double[] col = {1, 9, 16, 22};
        Tabs.Table d = new Tabs.Table("Parked Channels", new String[] {"Channel", "Parked at", "Scaled", "Parameters"}, col, rows);
        d.rowDraw = (b, idx) -> {
            String[] row = rows.get(idx);
            double s = b.s1;
            if (row[4].equals("h")) {
                // the second half: the parked addresses
                fl(0, 0.3, 45.7, s - LIST_ROW_H + 0.05, s - 0.05, EOS_EDGE_DIM, 0x10283C);
                text("Addresses", 1, s - 0.17, 0.42, (0xFF000000 | EOS_AMBER));
                text("Parked at", col[1], s - 0.17, 0.42, GREY);
                text("Affects", col[2], s - 0.17, 0.42, GREY);
                return;
            }
            if (b.row % 2 == 1) {
                rect(0.3, 45.7, s - LIST_ROW_H, s, EOS_PANEL);
            }
            for (int i = 0; i < 4; i++) {
                int nx = i + 1;
                while (nx < 4 && row[nx].isEmpty()) {
                    nx++;
                }
                double w = (nx < 4 ? col[nx] : 45.5) - col[i] - 0.3;
                text(fit(row[i], 0.7, w), col[i], s - 0.17, 0.42, 0xFFFFFFFF);
            }
        };
        drawTable(e, m, d);
    }

    private static List<String[]> parkRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        for (int ch = 0; ch < DeskEngine.CHANNELS; ch++) {
            if (e.parked[ch] >= 0 || e.parkScale[ch] >= 0 || e.parkP[ch] != 0) {
                StringBuilder pp = new StringBuilder();
                for (int q = 0; q < DeskEngine.NP; q++) {
                    if ((e.parkP[ch] & (1 << (q + 1))) != 0) {
                        pp.append(DeskEngine.PARAMS[q]).append(' ').append(e.parkPV[ch][q]).append("  ");
                    }
                }
                r.add(new String[] {"Chan " + (ch + 1), e.parked[ch] >= 0 ? e.parked[ch] + "%" : "", e.parkScale[ch] >= 0 ? e.parkScale[ch] + "%" : "", pp.toString().trim(), "c"});
            }
        }
        if (!e.parkedAddr.isEmpty()) {
            r.add(new String[] {"", "", "", "", "h"});
            e.parkedAddr.forEach((a, v) -> {
                int ch = e.channelAt(a);
                String aff = "";
                if (ch >= 0) {
                    int[] sl = e.fixtureOwn(ch).slots();
                    int q = sl[Math.max(0, Math.min(sl.length - 1, a - e.patch[ch]))];
                    aff = "Chan " + (ch + 1) + (sl.length > 1 ? " " + DeskEngine.slotName(q) : "");
                }
                r.add(new String[] {"Addr " + DeskEngine.addrStr(a), v + "%", aff, "", "a"});
            });
        }
        return r;
    }

    private static List<String[]> inUseRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        for (int ch = 0; ch < DeskEngine.CHANNELS; ch++) {
            int v = Math.round(e.output(ch));
            if (v > 0 && e.g4.inUseShown(ch)) {
                r.add(new String[] {Integer.toString(ch + 1), v + "%", e.fixture(ch).name()});
            }
        }
        return r;
    }

    private static String tabsOf(net.minecraft.nbt.CompoundTag t, int m) {
        StringBuilder sb = new StringBuilder();
        for (int tab : t.getIntArray("tabs" + m)) {
            sb.append(sb.isEmpty() ? "" : ", ").append(Displays.tabName(tab));
        }
        return sb.toString();
    }

    private static List<String[]> focusRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        var tr = e.tracking;
        tr.points.forEach((n, p) -> {
            var t = p.track > 0 ? tr.trackables.get(p.track) : null;
            String target = p.track > 0 ? "Trackable " + p.track + (t == null ? "" : " " + t.name)
                    : dev.tonyd365.stagedesk.desk.Tracking.fmt(p.x) + " / " + dev.tonyd365.stagedesk.desk.Tracking.fmt(p.y) + " / " + dev.tonyd365.stagedesk.desk.Tracking.fmt(p.z);
            r.add(new String[] {Integer.toString(n) + (tr.cur == n ? " <" : ""), p.label.isEmpty() ? e.labels.getOrDefault("FOCUSPT " + n, "") : p.label,
                p.track > 0 ? "Track" : "Fixed", target, p.track > 0 ? "+" + dev.tonyd365.stagedesk.desk.Tracking.fmt(p.height) : "", Integer.toString(tr.followers(n).size())});
        });
        if (r.isEmpty()) {
            r.add(new String[] {"", "No Focus Points: Focus Point 1 Enter makes one", "", "", "", ""});
        }
        return r;
    }

    private static List<String[]> trackableRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        var tr = e.tracking;
        tr.trackables.forEach((n, t) -> {
            double dist = Math.sqrt((t.x - tr.deskX) * (t.x - tr.deskX) + (t.y - tr.deskY) * (t.y - tr.deskY) + (t.z - tr.deskZ) * (t.z - tr.deskZ));
            r.add(new String[] {Integer.toString(n), t.name, t.online ? String.format("%.1f", dist) : "-", dev.tonyd365.stagedesk.desk.Tracking.fmt(t.x)
                + " / " + dev.tonyd365.stagedesk.desk.Tracking.fmt(t.y) + " / " + dev.tonyd365.stagedesk.desk.Tracking.fmt(t.z), t.online ? "Online" : "Offline"});
        });
        if (r.isEmpty()) {
            r.add(new String[] {"", "No players yet", "", "", ""});
        }
        return r;
    }

    private static List<String[]> snapRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        // Eos: a snapshot records one monitor or the whole set
        r.add(new String[] {"+", "New snapshot of both monitors", "", "", "", ""});
        r.add(new String[] {"+", "New snapshot of monitor 1 only", "", "", "", ""});
        r.add(new String[] {"+", "New snapshot of monitor 2 only", "", "", "", ""});
        e.snapshots.forEach((n, t) -> {
            int el = DeskEngine.snapshotBits(t);
            r.add(new String[] {Integer.toString(n), e.labels.getOrDefault("SNAPSHOT " + n, ""),
                (el & 2) != 0 ? "Yes" : "-", (el & 4) != 0 ? "Yes" : "-", (el & 8) != 0 ? "Yes" : "-", (el & 1) == 0 ? "-"
                    : !t.contains("sMons") || t.getInt("sMons") == 3 ? tabsOf(t, 0) + " | " + tabsOf(t, 1)
                    : t.getInt("sMons") == 1 ? "Monitor 1: " + tabsOf(t, 0) : "Monitor 2: " + tabsOf(t, 1)});
        });
        return r;
    }

    private static List<String[]> macroRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        e.macros.forEach((n, l) -> {
            StringBuilder sb = new StringBuilder();
            for (String k : l) {
                sb.append(sb.isEmpty() ? "" : " ").append(DeskEngine.label(k));
            }
            r.add(new String[] {Integer.toString(n) + (e.learning == n ? " (learning)" : ""), e.labels.getOrDefault("MACRO " + n, "") + e.g3.macroTag(n), sb.toString()});
        });
        return r;
    }

    private static void fileBrowser(DeskBlockEntity be, int m) {
        DeskEngine e = be.engine;
        var rows = be.fileRows();
        boolean dialog = !be.fileDialog.isEmpty();
        Tabs.Table d = new Tabs.Table("", new String[0], new double[0], null);
        d.total = dialog ? 10 : rows.size();
        d.count = DeskLayout.listRows(m) < LIST_ROWS; // the shorter monitor says which rows it shows
        d.extra.add(Box.at(0.3, 45.7, LIST_TOP + 0.2, CONTENT_S1 + 0.05).noClip().paint("fileHead", null));
        if (dialog) {
            // the dialog is rows of the browser (its buttons sit on them): they scroll with it when the monitor is short
            d.extra.add(Box.at(0, 46, LIST_TOP - DeskLayout.listRows(m) * LIST_ROW_H, LIST_TOP).paint("fileDialog", null));
        }
        d.rowDraw = (b, idx) -> {
            if (dialog || idx >= rows.size()) {
                return;
            }
            var fr = rows.get(idx);
            double s = b.s1, x = 0.6 + fr.depth() * 1.4;
            if (idx == be.fileSel) {
                rect(0.4, 45.6, s - LIST_ROW_H + 0.08, s - 0.04, 0x5A0A0A);
            }
            if (fr.expandable()) {
                text(fr.expanded() ? "v" : ">", x, s - 0.17, 0.42, TXT);
            }
            double tx = x + 1.0;
            if (fr.kind().equals("archive")) {
                // a folder
                fl(1, tx, tx + 0.9, s - 1.0, s - 0.35, 0xC8C8D0, EOS_PANEL);
                tx += 1.3;
            }
            boolean del = !be.deleteShow.isEmpty() && fr.show().equals(be.deleteShow) && fr.version() == be.deleteVersion
                    && (fr.kind().equals("show") || fr.kind().equals("ver"));
            // Eos browser colours: Save / Save As green, Open / New / Clear red, Merge yellow
            int col = del ? 0xFFFF5050 : fr.kind().equals("ver") || fr.kind().equals("mver") ? GREY
                    : fr.kind().equals("save") || fr.kind().equals("saveas") ? 0xFF50D050
                    : fr.kind().equals("open") || fr.kind().equals("new") || fr.text().equals("Clear") || fr.kind().startsWith("clr") || fr.kind().equals("patch1to1") ? 0xFFFF5A50
                    : fr.kind().equals("merge") ? 0xFFF0D040 : fr.kind().equals("sethdr") ? ORANGE : TXT;
            String t = fr.text();
            text(fit(t, 0.6, 45 - tx), tx, s - 0.17, 0.42, col);
            if (fr.bold()) {
                text(fit(t, 0.6, 45 - tx), tx + 0.04, s - 0.17, 0.42, col); // bold: the newest of several versions
            }
        };
        drawTable(e, m, d);
    }

    /** The dialogs over the browser, worded as Eos's. Buttons sit on browser rows (DeskBlockEntity.dialogTap). */
    private static void fileDialog(DeskBlockEntity be) {
        double r1 = LIST_TOP + dlgOff;
        switch (be.fileDialog) {
            case "new" -> {
                text("Do you really want to create a new show?", 2, r1 - 1.3 - 0.3, 0.75, 0xFFE03030);
                dlgBtn("OK", 4, 4);
                dlgBtn("Cancel", 4, 18);
            }
            case "unsaved" -> {
                text("There are unsaved changes to your show.", 2, r1 - 0.3, 0.7, 0xFFE03030);
                text("Would you like to save them before continuing?", 2, r1 - 1.3 - 0.3, 0.7, 0xFFE03030);
                dlgBtn("Save", 4, 4);
                dlgBtn("Save As", 4, 18);
                dlgBtn("Continue w/o Saving", 6, 4);
                dlgBtn("Cancel", 6, 18);
            }
            case "confirm" -> {
                String what = switch (be.dialogFor) {
                    case "clrshow" -> "clear the show";
                    case "clrpatch" -> "clear the patch";
                    case "clrreset" -> "reset the system (a new show and every Setup value back to its default)";
                    default -> "patch every channel 1 to 1";
                };
                text("Do you really want to " + what + "?", 2, r1 - 0.3, 0.75, 0xFFE03030);
                text("This cannot be undone.", 2, r1 - 1.3 - 0.3, 0.65, 0xFFE03030);
                dlgBtn("OK", 4, 4);
                dlgBtn("Cancel", 4, 18);
            }
            case "parts" -> {
                text((be.dialogFor.equals("merge") ? "Merge: " : be.dialogFor.equals("cleartargets") ? "Clear Targets: " : "Open: ") + be.dialogShow
                        + (be.dialogVersion > 0 ? " (older version)" : "") + (be.dialogFor.equals("cleartargets") ? "choose what to clear" : "  - choose the show data"), 2, r1 - 0.3, 0.65, TXT);
                if (be.dialogFor.equals("cleartargets")) {
                    text("The data chosen is cleared from the console. This cannot be undone.", 2, r1 - 1.3 - 0.3, 0.5, 0xFFE03030);
                } else if (!be.dialogFor.equals("merge")) {
                    text("Data not chosen is cleared from the console (use Merge to keep it)", 2, r1 - 1.3 - 0.3, 0.5, 0xFFE03030);
                }
                for (int i = 0; i < be.parts.length; i++) {
                    int row = 3 + i / 2;
                    double x = i % 2 == 0 ? 2 : 16;
                    double s = LIST_TOP - row * LIST_ROW_H + dlgOff;
                    fl(1, x, x + 12, s - LIST_ROW_H + 0.12, s - 0.06, EOS_EDGE, be.parts[i] ? 0x5A5C62 : EOS_PANEL);
                    textC(DeskEngine.SHOW_PARTS[i], x, x + 12, s - 0.32, 0.55, be.parts[i] ? TXT : GREY);
                }
                if (!be.dialogFor.equals("cleartargets")) {
                    // H1 Advanced: the target range and the cue lists taken
                    String[] adv = {"Start: " + (be.opts.start > 0 ? be.opts.start : "-"), "End: " + (be.opts.end > 0 ? be.opts.end : "-"),
                        "Lists: " + (be.opts.lists.isEmpty() ? "all" : be.opts.lists.toString().replace("[", "").replace("]", "").replace(",", ""))};
                    double[] ax = {2, 16, 30};
                    for (int i = 0; i < 3; i++) {
                        double s = LIST_TOP - 10 * LIST_ROW_H + dlgOff;
                        fl(1, ax[i], ax[i] + 12, s - LIST_ROW_H + 0.12, s - 0.06, EOS_EDGE, EOS_PANEL);
                        textC(fit(adv[i], 0.55, 11.5), ax[i], ax[i] + 12, s - 0.32, 0.55, TXT);
                    }
                    if (be.dialogFor.equals("merge")) {
                        boolean[] on = {be.opts.mergeChannels, be.opts.patchMerge};
                        String[] nm = {"Merge Channels", "Merge Patch"};
                        for (int i = 0; i < 2; i++) {
                            double s = LIST_TOP - 11 * LIST_ROW_H + dlgOff;
                            fl(1, ax[i], ax[i] + 12, s - LIST_ROW_H + 0.12, s - 0.06, EOS_EDGE, on[i] ? 0x5A5C62 : EOS_PANEL);
                            textC(nm[i], ax[i], ax[i] + 12, s - 0.32, 0.55, on[i] ? TXT : GREY);
                        }
                    }
                }
                String[] b = {"Reset", "Deselect All", "OK", "Cancel"};
                for (int i = 0; i < 4; i++) {
                    double s = LIST_TOP - 9 * LIST_ROW_H + dlgOff, x = 2 + i * 10;
                    fl(1, x, x + 8, s - LIST_ROW_H + 0.12, s - 0.06, EOS_EDGE, 0x2A2B30);
                    textC(b[i], x, x + 8, s - 0.32, 0.55, TXT);
                }
            }
            default -> { }
        }
    }

    /** How far the dialog rows are scrolled up (in s). */
    private static double dlgOff;

    private static void dlgBtn(String t, int row, double x) {
        double s = LIST_TOP - row * LIST_ROW_H + dlgOff;
        fl(1, x, x + 12, s - LIST_ROW_H * 2 + 0.2, s - 0.06, EOS_EDGE, EOS_PANEL);
        textC(t, x, x + 12, s - LIST_ROW_H + 0.3, 0.6, TXT);
    }

    /** The effect editor: a chart of steps (Step / Absolute), or the pattern graph (Relative forms), then the variables. */
    private static void fxEditor(DeskEngine e, int m) {
        var ef = e.fx.effects.get(e.fxEdit);
        List<String[]> rows = fxEditorRows(e, ef);
        String[] head;
        double[] col;
        Tabs.Table d;
        if (dev.tonyd365.stagedesk.desk.Effects.relative(ef.type)) {
            // Eos's editor: the pattern drawn on a grid at the left, "Effect n :Label" in amber over the settings at the right
            head = new String[] {"Setting", "Value"};
            col = new double[] {30, 36.5};
            d = new Tabs.Table("Effect Editor: Effect " + e.fxEdit + " " + ef.label, head, col, rows);
            // the graph fills the height of the tab, square on the glass (the glass is stretched by KX), up to the settings at the right
            double g1 = LIST_TOP - 0.2, g0 = Tabs.area(m)[2] + 0.3;
            d.extra.add(Box.at(0.5, 0.5 + Math.min(29, (g1 - g0) / DeskLayout.KX), g0, g1).noClip().paint("fxGraph", ef));
            d.extra.add(Box.at(30, 45.5, CONTENT_S1 - 0.75, CONTENT_S1 - 0.05).noClip().paint("fxTitle", "Effect  " + e.fxEdit + " :" + ef.label));
        } else {
            head = new String[] {"Step", "Chans", "Param", "Step Time", ef.type == dev.tonyd365.stagedesk.desk.Effects.STEP ? "In" : "Time", "Dwell",
                "Decay", ef.type == dev.tonyd365.stagedesk.desk.Effects.STEP ? "On" : "Level", "Off"};
            col = new double[] {1, 4.5, 13, 20, 26, 29.5, 33, 37, 42};
            d = new Tabs.Table("Effect Editor: Effect " + e.fxEdit + " " + ef.label + " (" + dev.tonyd365.stagedesk.desk.Effects.TYPES[ef.type] + ")", head, col, rows);
        }
        int sel = e.fxStep;
        cellColor = (row, c) -> row == sel && !dev.tonyd365.stagedesk.desk.Effects.relative(ef.type) ? (0xFF000000 | EOS_AMBER) : TXT;
        drawTable(e, m, d);
        cellColor = null;
    }

    /** The rows of the effect editor (also what a tap on the editor means, see DeskBlock). */
    public static List<String[]> fxEditorRows(DeskEngine e, dev.tonyd365.stagedesk.desk.Effects.Effect ef) {
        List<String[]> rows = new ArrayList<>();
        if (dev.tonyd365.stagedesk.desk.Effects.relative(ef.type)) {
            rows.add(new String[] {"Type", dev.tonyd365.stagedesk.desk.Effects.TYPES[ef.type]});
            rows.add(new String[] {"Pattern", dev.tonyd365.stagedesk.desk.Effects.PATTERNS[ef.pattern]});
            rows.add(new String[] {"Param", dev.tonyd365.stagedesk.desk.Effects.PARAMS[ef.param]});
            rows.add(new String[] {"Size", ef.size + "%"});
            rows.add(new String[] {"Cycle", time(ef.cycle) + (ef.bpm > 0 ? "  " + ef.bpm + " BPM" : "")});
        } else {
            for (int i = 0; i < ef.chart.size(); i++) {
                var st = ef.chart.get(i);
                String chans = st.chans.length == 0 ? "All" : channelsText(st.chans);
                rows.add(new String[] {Integer.toString(i + 1), chans, dev.tonyd365.stagedesk.desk.Effects.PARAMS[st.param], time(st.stepTime), time(st.in),
                    time(st.dwell), time(st.decay), st.on, st.off});
            }
            rows.add(new String[] {Integer.toString(ef.chart.size() + 1), "(Step n adds a row)"});
        }
        rows.add(new String[] {""});
        for (int i = 0; i < dev.tonyd365.stagedesk.desk.Effects.VARS; i++) {
            rows.add(new String[] {"Var " + (i + 1), Integer.toString(ef.vars[i])});
        }
        return rows;
    }

    private static String channelsText(int[] c) {
        int[] z = java.util.Arrays.stream(c).map(x -> x - 1).toArray();
        return DeskEngine.channelRange(z).replace("-", " Thru ");
    }

    private static List<String[]> effectRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        String[] ent = {"Imm", "Casc", "Size", "Rate", "S+R", "St+F", "St+H"};
        e.fx.effects.forEach((n, f) -> {
            if (dev.tonyd365.stagedesk.desk.Effects.isTrack(n)) {
                return;
            }
            String attr = ((f.attrs & dev.tonyd365.stagedesk.desk.Effects.BOUNCE) != 0 ? "Bounce " : "")
                    + ((f.attrs & dev.tonyd365.stagedesk.desk.Effects.REVERSE) != 0 ? "Rev " : "")
                    + ((f.attrs & dev.tonyd365.stagedesk.desk.Effects.POSITIVE) != 0 ? "Pos " : "")
                    + ((f.attrs & dev.tonyd365.stagedesk.desk.Effects.NEGATIVE) != 0 ? "Neg " : "")
                    + ((f.attrs & dev.tonyd365.stagedesk.desk.Effects.RANDOM_GROUP) != 0 ? "RndGrp " : "")
                    + ((f.attrs & dev.tonyd365.stagedesk.desk.Effects.RANDOM_RATE) != 0 ? "RndRate " : "")
                    + ((f.attrs & dev.tonyd365.stagedesk.desk.Effects.CONTINUOUS) != 0 ? "Cont " : "")
                    + ((f.attrs & dev.tonyd365.stagedesk.desk.Effects.REPEAT_ON_GO) != 0 ? "Rpt " : "")
                    + ((f.attrs & dev.tonyd365.stagedesk.desk.Effects.BUILD) != 0 ? "Build " : "")
                    + ((f.attrs & dev.tonyd365.stagedesk.desk.Effects.BREAK_MODE) != 0 ? "Break " : "")
                    + ((f.attrs & dev.tonyd365.stagedesk.desk.Effects.BOUNCE_CHANNELS) != 0 ? "BncCh " : "")
                    + ((f.attrs & dev.tonyd365.stagedesk.desk.Effects.FORWARD) != 0 ? "Fwd" : "");
            String[] o = {Integer.toString(n), f.label, dev.tonyd365.stagedesk.desk.Effects.TYPES[f.type],
                dev.tonyd365.stagedesk.desk.Effects.relative(f.type) ? dev.tonyd365.stagedesk.desk.Effects.PATTERNS[f.pattern] : (f.chart.isEmpty() ? f.steps : f.chart.size()) + " steps",
                dev.tonyd365.stagedesk.desk.Effects.PARAMS[f.param], f.size + "%", time(f.cycle), ent[f.entry], ent[f.exit],
                f.grouping == 0 ? "Spr" : Integer.toString(f.grouping), f.trail < 0 ? "Even" : f.trail + "%", attr.trim(),
                f.cycles == 0 ? "Inf" : Integer.toString(f.cycles)};
            String[] row = new String[DeskLayout.FX_FIELD.length];
            for (int c = 0; c < row.length; c++) {
                row[c] = DeskLayout.FX_FIELD[c] < 0 ? "" : o[DeskLayout.FX_FIELD[c]]; // Eos's column order
            }
            r.add(row);
        });
        return r;
    }

    private static List<String[]> fxChanRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        for (int[] x : e.fx.channelRows()) {
            var f = e.fx.effects.get(x[1]);
            r.add(new String[] {Integer.toString(x[0] + 1), Integer.toString(x[1]), f == null ? "?" : dev.tonyd365.stagedesk.desk.Effects.TYPES[f.type],
                f == null ? "?" : dev.tonyd365.stagedesk.desk.Effects.PARAMS[f.param], Math.round(e.output(x[0])) + "%"});
        }
        return r;
    }

    /** Eos p.663: the BPM of a running effect; a cue level override shows with a "+" when only some channels have it. */
    private static String bpmText(DeskEngine e, dev.tonyd365.stagedesk.desk.Effects.Run run, dev.tonyd365.stagedesk.desk.Effects.Effect f) {
        int ov = run.chans().length == 0 ? 0 : e.fx.overrideOf(run, run.chans()[0]);
        for (int ch : run.chans()) {
            ov = Math.max(ov, e.fx.overrideOf(run, ch));
        }
        int own = f.bpm > 0 ? f.bpm : (int) Math.round(600F * (f.type == dev.tonyd365.stagedesk.desk.Effects.STEP ? Math.max(1, f.steps) : 1) / Math.max(1, f.cycle));
        return (ov > 0 ? ov : own) + "bpm" + (e.fx.overrideSome(run) ? "+" : "");
    }

    private static List<String[]> fxStatusRows(DeskEngine e) {
        List<String[]> r = new ArrayList<>();
        for (var run : e.fx.running) {
            var f = e.fx.settings(run);
            // F10: source (Man / cue list / sub), rate as the cycle time and BPM, size, shape
            String src = run.src() == 0 ? "Man" : run.src() > 0 ? "Cue " + run.src() : "Sub " + (-run.src());
            r.add(new String[] {Integer.toString(run.effect()), f == null ? "?" : dev.tonyd365.stagedesk.desk.Effects.TYPES[f.type], src,
                Integer.toString(run.chans().length), f == null ? "" : time(f.cycle) + "s " + bpmText(e, run, f),
                f == null ? "" : e.g3.fxCell(run, f, 0), f == null || !dev.tonyd365.stagedesk.desk.Effects.relative(f.type) ? ""
                : dev.tonyd365.stagedesk.desk.Effects.PATTERNS[f.pattern] + e.g3.fxCell(run, f, 1), (e.fx.ticks < run.start() ? "delay " + (run.start() - e.fx.ticks + 19) / 20 + "s" : (e.fx.ticks - run.start()) / 20 + "s")});
        }
        return r;
    }

    private static List<String[]> paletteRows(DeskEngine e, int k) {
        List<String[]> r = new ArrayList<>();
        e.palettes.get(DeskEngine.PAL_KINDS[k]).forEach((n, v) -> {
            int chans = 0;
            String first = "";
            for (int ch = 0; ch < DeskEngine.CHANNELS; ch++) {
                StringBuilder sb = new StringBuilder();
                for (int q = -1; q < DeskEngine.NP; q++) {
                    int x = v[ch * (DeskEngine.NP + 1) + (q + 1)];
                    if (x >= 0) {
                        sb.append(sb.isEmpty() ? "" : " ").append(q < 0 ? "I" : DeskEngine.PARAMS[q].substring(0, 1)).append(x);
                    }
                }
                if (!sb.isEmpty()) {
                    if (chans++ == 0) {
                        first = "Ch" + (ch + 1) + ": " + sb;
                    }
                }
            }
            String lb = e.labels.getOrDefault(DeskEngine.PAL_KINDS[k] + " " + n, "");
            r.add(new String[] {DeskEngine.tname(n), Integer.toString(chans), e.palFlag(k, n, DeskEngine.PAL_ABSOLUTE) ? "A" : "",
                e.palFlag(k, n, DeskEngine.PAL_LOCKED) ? "L" : "", e.palFlag(k, n, DeskEngine.PAL_BY_TYPE) ? "T" : "",
                (lb.isEmpty() ? "" : lb + "  ") + first + (chans > 1 ? " ..." : "")});
        });
        return r;
    }

}
