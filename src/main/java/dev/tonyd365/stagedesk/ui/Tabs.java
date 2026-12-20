package dev.tonyd365.stagedesk.ui;

import static dev.tonyd365.stagedesk.desk.DeskLayout.*;

import dev.tonyd365.stagedesk.desk.ColorPicker;
import dev.tonyd365.stagedesk.desk.DeskEngine;
import dev.tonyd365.stagedesk.desk.DeskLayout;
import dev.tonyd365.stagedesk.desk.DeskLayout.Hit;
import dev.tonyd365.stagedesk.desk.Displays;

/**
 * One builder per migrated tab: a pure function of the engine state returning the box tree that the renderer draws and that
 * {@link DeskLayout#screen} hit-tests. A tab that has no builder yet gives null and still uses the old hand-made geometry.
 */
public final class Tabs {
    /** Eos monitor 1 right-hand keys: sub label, main label, key. */
    public static final String[] M1_KEYS = {"ADDRESS", "QUERY", "SNAPSHOT", "HILITE", "ASSERT", "PATH", "MORESK"};
    public static final String[][] M1_LABELS = {{"Preview", "Address"}, {"Fader", "Query"}, {"Offset", "Snapshot"}, {"", "Highlight"},
        {"", "Assert"}, {"", "Color Path"}, {"", "More SK"}};

    private Tabs() {
    }

    private static final int ORANGE = 0xF0A030, GREY = 0x9AA0A8, TXT = 0xD8DCE2, DIM = 0x6E737B;

    /** The part of a monitor a tab may draw in: between the top bar and the tab bar (monitor 2's sits above its CIA and softkeys). */
    public static double[] area(int m) {
        double[] v = viewport();
        return new double[] {0, v == null ? 46 : Math.min(46, v[0]), TAB_S1 + off(m) + 0.15 + lift(), TOP_S0};
    }

    /** The box tree of {@code tab} on monitor {@code m}, or null while the tab is not migrated. */
    public static Box root(DeskEngine e, int m, int tab) {
        Box r = switch (tab) {
            case Displays.BROWSER -> browser(e, m);
            case Displays.MLCTRL -> mlControls(e, m);
            case Displays.COLOR -> colorPicker(e, m);
            case Displays.VKEY -> vkeys(e, m);
            case Displays.PSD -> psd(e, m);
            case Displays.FADERS -> faders(e, m);
            case Displays.CUSTOMDS -> customDirect(e, m);
            case Displays.DIRECT -> directSelects(e, m);
            case Displays.FADERCFG -> faderCards(e, m);
            case Displays.OUTPUT -> output(e, m);
            case Displays.ABOUT -> about(e, m);
            case Displays.VIEW3D -> view3d(e, m);
            case Displays.SHEET -> sheet(e, m);
            case Displays.PIXPREVIEW -> pixelPreview(e, m);
            case Displays.CHANNELS -> e.format ? table(e, m, tab, null) : channels(e, m);
            default -> isTable(e, tab) ? table(e, m, tab, null) : null;
        };
        if (r == null) {
            return null;
        }
        double[] a = area(m);
        return r.layout(a[0], a[1], a[2], a[3]);
    }

    /** Lays a tab's tree out in the area of monitor {@code m}. */
    public static Box layoutIn(Box r, int m) {
        double[] a = area(m);
        return r.layout(a[0], a[1], a[2], a[3]);
    }

    /** The drawing area every tab is clipped to. */
    private static Box rootBox(Hit none) {
        Box b = new Box();
        b.hit = (x, s) -> none;
        return b;
    }

    private static Box text(double x0, double x1, double sTop, double size, int align, int color, String t) {
        return Box.at(x0, x1, sTop - size - 0.05, sTop).text(t, size, align, color).paint("text", null);
    }

    // ---- Displays browser ----

    public static Box browser(DeskEngine e, int m) {
        Box root = rootBox(new Hit("dlist", m, null, 0)).flags(Box.WHEEL);
        // Home: the four parts of the Workspace Layout Menu along the top
        // each button as wide as its heading at full size (text is never made smaller)
        double hx = 1;
        for (int i = 0; i < Displays.HOME_PARTS.length; i++) {
            double bw = dev.tonyd365.stagedesk.client.PanelDraw.width(Displays.HOME_PARTS[i], 0.6) / DeskLayout.KX + 1.0;
            double x0 = hx;
            hx += bw + 0.3;
            root.add(Box.at(x0, x0 + bw, BR_TOP + 0.75, BR_TOP + 1.65).noClip()
                    .paint("homeBtn", new Object[] {Displays.HOME_PARTS[i], e.displays.home == i ? 1 : 0}).hit(new Hit("homepart", i, null, m)));
        }
        if (e.displays.home != 0) {
            homeBody(e, m, root);
            return root;
        }
        int[] row = new int[3];
        int most = 0;
        // the list fills from the top of the lists down to the tab bar
        Box list = Box.list(BR_ROW_H, BR_COL_W, 0, e.displays.scroll[m]).bar();
        for (Displays.Def d : Displays.ALL) {
            int c = d.column(), r = row[c]++;
            most = Math.max(most, row[c]);
            list.add(Box.at(0, 0, 0, 0).cell(r, c).paint("brItem", d).hit(new Hit("dopen", m * 1000 + d.tab(), null, 0)));
        }
        list.total = most;
        list.x0 = 1;
        list.x1 = 1 + 3 * BR_COL_W;
        list.s1 = BR_TOP;
        list.s0 = TAB_S1 + off(m) + lift() + 0.2;
        root.data = list;
        root.add(list);
        return root;
    }

    private static void homeBody(DeskEngine e, int m, Box root) {
        Displays d = e.displays;
        double y = BR_TOP;
        switch (d.home) {
            case 1 -> {
                String[] names = {"Close All Tabs In This Workspace", "Reset This Workspace", "Reset ALL Monitors & Workspaces", "Monitor Mapping: Swap Monitors"};
                for (int i = 0; i < names.length; i++) {
                    root.add(Box.at(1, 1 + 26, y - 1.2, y).noClip().paint("homeBtn", new Object[] {names[i], 0}).hit(new Hit("homeopt", i, null, m)));
                    y -= 1.5;
                }
            }
            case 2 -> {
                root.add(Box.at(1, 27, y - 1.2, y).noClip().paint("homeBtn", new Object[] {"Record Snapshot Of Monitor " + (m + 1), 0}).hit(new Hit("homesnaprec", m, null, m)));
                y -= 1.5;
                for (int i = 0; i < d.monSnaps.size() && y > TAB_S1 + off(m) + lift() + 1.5; i++) {
                    root.add(Box.at(1, 27, y - 1.2, y).noClip().paint("homeBtn", new Object[] {d.monSnaps.get(i).name(), 0}).hit(new Hit("homesnap", i, null, m)));
                    y -= 1.5;
                }
            }
            default -> {
                for (int i = 0; i < Displays.WORKSPACES; i++) {
                    root.add(Box.at(1, 1 + 26, y - 1.2, y).noClip()
                            .paint("homeBtn", new Object[] {"Workspace " + (i + 1) + (d.workspaceUsed(i) ? "" : " (empty)"), d.workspace == i ? 1 : 0}).hit(new Hit("homews", i, null, m)));
                    y -= 1.5;
                }
            }
        }
    }

    /** The list of the tab on monitor {@code m} that the wheel scrolls (the one that draws a scroll bar), or null. */
    public static Box scrollList(DeskEngine e, int m) {
        Box r = root(e, m, e.displays.current(m));
        return r == null ? null : scrollList(r, 0);
    }

    private static Box scrollList(Box b, int inherited) {
        int f0 = inherited | b.flags;
        if (b.kind == Box.Kind.LIST && (b.bar || b.barInside) && (f0 & Box.WHEEL) != 0) {
            return b;
        }
        for (Box k : b.kids) {
            Box f = scrollList(k, f0);
            if (f != null) {
                return f;
            }
        }
        return null;
    }

    // ---- ML Controls ----

    public static Box mlControls(DeskEngine e, int m) {
        Box root = rootBox(new Hit("mlwheel", m, null, 0)).flags(Box.WHEEL);
        Box sc = root;
        double bottom = TAB_S1 + off(m) + lift() + 0.2;
        int[] sel = e.selection;
        int ch0 = sel.length == 0 ? -1 : sel[0];

        java.util.List<Integer> shown = mlPages(e);
        for (MlCell c : mlCells(e, m)) {
            Box b = Box.at(c.x0(), c.x1(), c.s0(), c.s1()).paint("ml" + c.kind(), c).noClip();
            b.hit = switch (c.kind()) {
                case "rail", "cat" -> (x, s) -> new Hit("mlrail", c.page(), null, 0);
                case "homeall" -> (x, s) -> new Hit("mlhome", -1, null, 0);
                case "allnps" -> (x, s) -> new Hit("mlall", 0, null, 0);
                case "head" -> (x, s) -> {
                    double y = c.s1() - ML_TITLE;
                    if (s > y) {
                        return new Hit("mlrail", c.page(), null, 0);
                    }
                    int k = (int) ((y - s) / ML_BTN);
                    if (k == 0) {
                        return new Hit("mlhome", c.page(), null, 0);
                    }
                    String[] bs = mlHeadButtons(c.page());
                    if (k == DeskLayout.mlFoldSlot(c.page())) {
                        return new Hit("mlfold", c.page(), null, 0);
                    }
                    return k - 1 < bs.length ? new Hit("mlbtn", c.page(), bs[k - 1], 0) : null;
                };
                case "tool" -> (x, s) -> {
                    double b0 = c.s0() + 0.2 + (c.page() == 1 ? ML_BTN : 0), b1 = c.s1() - ML_TITLE;
                    if (c.page() == 1 && s < b0) {
                        double third = (x - c.x0()) / (c.x1() - c.x0());
                        return new Hit("mlbtn", 1, third < 1.0 / 3 ? "Home Focus" : third < 2.0 / 3 ? "Flip" : "VEnc", 0);
                    }
                    double u = Math.max(0, Math.min(1, (x - c.x0() - 0.2) / (c.x1() - c.x0() - 0.4)));
                    double v = Math.max(0, Math.min(1, (s - b0) / (b1 - b0)));
                    return new Hit("mltool", c.page(), null, Math.round(u * 1000) * 1000 + Math.round(v * 1000), Box.DRAG);
                };
                default -> (x, s) -> {
                    double[] z = stripZones(c);
                    if (s > z[0]) {
                        return null; // name and value
                    }
                    if (s > z[1]) {
                        return new Hit("mlset", c.q(), null, c.q() == DeskEngine.INT ? 0 : DeskEngine.HOME[c.q()]);
                    }
                    if (s > z[2]) {
                        return new Hit("mlset", c.q(), null, 100);
                    }
                    if (s < z[4]) {
                        return new Hit("mlset", c.q(), null, 0);
                    }
                    double v = (s - z[4]) / (z[3] - z[4]);
                    return new Hit("mlslide", c.q(), null, Math.round(Math.max(0, Math.min(1, v)) * 100), Box.DRAG);
                };
            };
            sc.add(b);
        }
        // a scroll bar when not every category fits: the wheel (or the rail) moves the first block
        int heads = 0;
        for (MlCell c : mlCells(e, m)) {
            heads += c.kind().equals("head") ? 1 : 0;
        }
        int start = Math.max(0, shown.indexOf(e.mlStart));
        if (start > 0 || start + heads < shown.size()) {
            sc.add(Box.at(45.78, 45.98, bottom, 23.9).noClip().paint("mlBar", new int[] {start, heads, shown.size()}));
        }
        return root;
    }

    // ---- Color Picker ----

    /** The first box under {@code b} with this painter. */
    public static Box find(Box b, String paint) {
        if (paint.equals(b.paint)) {
            return b;
        }
        for (Box k : b.kids) {
            Box f = find(k, paint);
            if (f != null) {
                return f;
            }
        }
        return null;
    }

    /** The scrolling library list of the Color Picker on monitor {@code m} (to scroll it with the wheel). */
    public static Box colorLibList(DeskEngine e, int m) {
        Box r = root(e, m, Displays.COLOR);
        return find(r, "cpLibList");
    }

    /**
     * The Color Picker as real layout: the chart keeps its true aspect (x 0.80 by y 0.90 as on the first monitor) and takes the
     * height that is left above the three value rows; the brightness bar, the buttons (tools fixed, libraries a scrolling list)
     * and the swatch grid follow to the right, the swatches using all the width that remains. Text keeps its size.
     */
    public static Box colorPicker(DeskEngine e, int m) {
        if (e.gelWin) {
            return gelPicker(e, m);
        }
        Box root = rootBox(new Hit("none", 0, null, 0));
        double top = ColorPicker.CH_S1, bottom = area(m)[2] + 0.1, fieldsH = 3 * ColorPicker.FIELD_ROW;
        double spaceH = 1.0, chH = Math.max(4, top - bottom - fieldsH - 0.14 - spaceH - 0.1);
        // the chart fills the height the tab has; its width keeps the chart's true aspect on the glass (the glass is stretched by KX)
        double chW = Math.min(chH * (ColorPicker.XMAX / ColorPicker.YMAX) / DeskLayout.KX, 30);
        double cx0 = ColorPicker.CH_X0, cx1 = cx0 + chW, bx0 = cx1 + 0.12, bx1 = bx0 + 0.72, tx0 = bx1 + 0.19, tx1 = tx0 + 1.45, sx0 = tx1 + 0.6, sx1 = 45.6;
        double chS0 = top - chH;
        // the chart
        int space = e.cpSpace;
        Box.Hitter chartHit = (x, s) -> {
            double fx = Math.max(0, Math.min(1, (x - cx0) / (cx1 - cx0))), fy = Math.max(0, Math.min(1, (s - chS0) / (top - chS0)));
            switch (space) {
                case 1 -> {
                    double[] xy = ColorPicker.xyOfUv(fx * ColorPicker.UV_MAX, fy * ColorPicker.UV_MAX);
                    return new Hit("cpick", (int) Math.round(xy[0] * 10000) * 10000 + (int) Math.round(xy[1] * 10000), null, 0, Box.DRAG);
                }
                case 2 -> {
                    // the wheel fills the shorter side of the box
                    double dx = fx - 0.5, dy = fy - 0.5, r = Math.sqrt(dx * dx + dy * dy) * 2, hue = (Math.toDegrees(Math.atan2(dy, dx)) + 360) % 360;
                    return new Hit("cwheel", (int) Math.round(hue * 10), null, Math.min(1, r), Box.DRAG);
                }
                case 3, 4, 5 -> {
                    int bar = Math.min(2, (int) (fx * 3));
                    return new Hit("ccomp", space * 10 + bar, null, fy, Box.DRAG);
                }
                case 6 -> {
                    // Tint: four rows of a minus and a plus button
                    int row = Math.min(3, (int) ((1 - fy) * 4));
                    return new Hit("ctint", row * 2 + (fx < 0.5 ? 0 : 1), null, 0);
                }
                case 7 -> {
                    if (fy < 0.12) {
                        return new Hit("chold", 0, null, 0);
                    }
                    return new Hit("cspec", Math.min(2, (int) (fx * 3)), null, Math.max(0, Math.min(100, (fy - 0.12) / 0.88 * 100)), Box.DRAG);
                }
                default -> {
                    double px = fx * ColorPicker.XMAX, py = fy * ColorPicker.YMAX;
                    return new Hit("cpick", (int) Math.round(px * 10000) * 10000 + (int) Math.round(py * 10000), null, 0, Box.DRAG);
                }
            }
        };
        // a margin round the chart: a press just outside it (the corners of a wide gamut) clamps to the edge instead of doing nothing
        root.add(Box.at(cx0 - 0.25, cx1 + 0.25, chS0 - 0.04, top + 0.25).hit(chartHit));
        root.add(Box.at(cx0, cx1, chS0, top).paint("cpChart", null).noClip().hit(chartHit));
        // the colour spaces (Eos Color Tools): one button each under the chart
        double sw = (cx1 - cx0) / ColorPicker.SPACES.length;
        for (int k = 0; k < ColorPicker.SPACES.length; k++) {
            root.add(Box.at(cx0 + k * sw, cx0 + (k + 1) * sw, chS0 - spaceH - 0.05, chS0 - 0.05).noClip()
                    .paint("cpSpace", new Object[] {ColorPicker.SPACES[k], e.cpSpace == k}).hit(new Hit("cspace", k, null, 0)));
        }
        // brightness column: its white swatch, the bar, the gamut buttons under it
        int ng = ColorPicker.GAMUTS.length;
        Box br = Box.col().gap(0.1);
        br.x0 = bx0;
        br.x1 = bx1;
        br.s0 = chS0;
        br.s1 = top;
        br.add(Box.at(0, 0, 0, 0).fixed(0.6).paint("cpWhite", null));
        br.add(Box.at(0, 0, 0, 0).paint("cpBright", null).noClip().min(2).hit((x, s) -> null));
        br.add(Box.at(0, 0, 0, 0).fixed(ng * ColorPicker.GAM_ROW).paint("cpGamut", null).noClip());
        root.add(br);
        Box bar = br.kids.get(1), gam = br.kids.get(2);
        bar.hit = (x, s) -> new Hit("cbright", 0, null, (s - bar.s0) / (bar.s1 - bar.s0) * 100);
        gam.hit = (x, s) -> {
            int g = (int) Math.floor((gam.s1 - s) / ColorPicker.GAM_ROW);
            return g >= 0 && g < ng ? new Hit("cgamut", g, null, 0) : null;
        };
        // buttons: the tools fixed at the top, the libraries below as a list that scrolls when they do not all fit
        Box btns = Box.col();
        btns.x0 = tx0;
        btns.x1 = tx1;
        btns.s0 = bottom;
        btns.s1 = top;
        btns.noClip(); // the library list draws its scroll bar just outside its box
        int nt = ColorPicker.TOOLS.length;
        Box tools = Box.col().fixed(nt * ColorPicker.BTN_ROW);
        for (int r = 0; r < nt; r++) {
            tools.add(Box.at(0, 0, 0, 0).fixed(ColorPicker.BTN_ROW).paint("cpBtn", r).noClip().hit(new Hit("ctool", r, null, 0)));
        }
        btns.add(tools);
        int nl = ColorPicker.LIBRARIES.length;
        Box libs = Box.list(ColorPicker.BTN_ROW, 0, nl, e.displays.scroll[m]).bar().flags(Box.WHEEL).paint("cpLibList", null);
        for (int r = 0; r < nl; r++) {
            libs.add(Box.at(0, 0, 0, 0).cell(r, 0).paint("cpBtn", nt + r).noClip().hit(new Hit("clib", r, Integer.toString(m), 0)));
        }
        btns.add(libs);
        root.add(btns);
        // gels of the chosen library: a grid of swatches over the width that is left, a tap anywhere in it names its place
        int shown = Math.min(36, e.gels().size());
        int cols = Math.max(2, (int) ((sx1 - sx0) / 5.2));
        int rws = Math.max(1, (shown + cols - 1) / cols);
        double rowH = Math.max(1.4, (top - bottom) / rws), gw = (sx1 - sx0) / cols;
        root.add(Box.at(sx0, sx1, bottom, top).paint("cpGels", new double[] {cols, rowH}).noClip().hit((x, s) -> {
            int col = Math.min(cols - 1, (int) ((x - sx0) / gw));
            int row = (int) Math.floor((top - s) / rowH);
            return new Hit("cgel", row * cols + col, null, 0);
        }));
        // brightness, x, y fields: three rows, the bar part of each is a slider
        Box fields = Box.col();
        fields.x0 = 0.2;
        fields.x1 = bx1;
        // Eos: the fields sit right under the chart's space row
        fields.s1 = chS0 - spaceH - 0.15;
        fields.s0 = fields.s1 - fieldsH;
        for (int f = 0; f < 3; f++) {
            int ff = f;
            Box fb = Box.at(0, 0, 0, 0).fixed(ColorPicker.FIELD_ROW).paint("cpField", f).noClip();
            fb.hit = (x, s) -> x >= fb.x0 + 2.4 ? new Hit("cfield", ff, null, (x - fb.x0 - 2.4) / (fb.x1 - fb.x0 - 2.4)) : null;
            fields.add(fb);
        }
        root.add(fields);
        return root;
    }

    /** Gel Picker window geometry: six gels across, each a swatch with its number and name. */
    public static final int GEL_COLS = 6;
    public static final double GEL_X0 = 0.3, GEL_X1 = 45.5, GEL_ROW_H = 2.0;

    /** The Gel Picker window (Eos: opened from ML Controls' Gel button): a library button for every catalogue, Find, Match and Close,
     * and the library's gels in a scrolling grid; a tap on a gel applies it to the selected channels. */
    public static Box gelPicker(DeskEngine e, int m) {
        Box root = rootBox(new Hit("none", 0, null, 0)).flags(Box.WHEEL);
        double top = CONTENT_S1 - 0.05, bottom = area(m)[2] + 0.1;
        root.add(text(0.5, 20, top, 0.7, 0, ORANGE, "Gel Picker"));
        root.add(text(20, 45.5, top, 0.6, 2, GREY, e.gelWindowList().size() + " gels" + (e.gelFind.isEmpty() ? "" : "  Find \"" + e.gelFind + "\"")));
        int nl = ColorPicker.LIB_NAMES.length;
        double bw = (GEL_X1 - GEL_X0 - (nl - 1) * 0.2) / nl, y1 = top - 1.0, y0 = y1 - 1.1;
        for (int i = 0; i < nl; i++) {
            root.add(Box.at(GEL_X0 + i * (bw + 0.2), GEL_X0 + i * (bw + 0.2) + bw, y0, y1).noClip()
                    .paint("aboutBtn", new Object[] {ColorPicker.LIB_NAMES[i], e.gelLib == i}).hit(new Hit("gellib", i, null, 0)));
        }
        double b1 = y0 - 0.2, b0 = b1 - 1.0, x = GEL_X0;
        root.add(Box.at(x, x + 7, b0, b1).noClip().paint("outBtn", "Find" + (e.gelFind.isEmpty() ? "" : " " + e.gelFind)).hit(new Hit("gelfind", 0, null, 0)));
        x += 7.2;
        root.add(Box.at(x, x + 9.5, b0, b1).noClip().paint("outBtn", "Match " + ColorPicker.MATCH[e.cpMatch]).hit(new Hit("gelmatch", 0, null, 0)));
        root.add(Box.at(GEL_X1 - 7, GEL_X1, b0, b1).noClip().paint("outBtn", "Close").hit(new Hit("gelclose", 0, null, 0)));
        double g1 = b0 - 0.3;
        int rows = (int) Math.floor((g1 - bottom) / GEL_ROW_H), total = (e.gelWindowList().size() + GEL_COLS - 1) / GEL_COLS;
        Box list = Box.list(GEL_ROW_H, 0, total, e.displays.scroll[m]).bar().flags(Box.WHEEL).paint("cpLibList", null);
        list.x0 = GEL_X0;
        list.x1 = GEL_X1;
        list.s1 = g1;
        list.s0 = g1 - Math.max(1, rows) * GEL_ROW_H;
        list.barInside = true;
        list.clip = false;
        double cw = (GEL_X1 - GEL_X0) / GEL_COLS;
        for (int r = 0; r < total; r++) {
            int row = r;
            list.add(Box.at(0, 0, 0, 0).cell(r, 0).noClip().paint("gelRow", r).hit((px, s) -> {
                int c = Math.max(0, Math.min(GEL_COLS - 1, (int) ((px - GEL_X0) / cw)));
                return new Hit("cgelw", row * GEL_COLS + c, Integer.toString(m), 0);
            }));
        }
        root.add(list);
        return root;
    }

    // ---- list tabs: title, column heads, rows that scroll (Patch, Cue List, Groups, palettes, subs, effects, macros ...) ----

    /** What a list tab shows (client side only: the server hit-tests the same tree without it). */
    public static final class Table {
        public final String title;
        public final String[] head;
        public final double[] col;
        public final java.util.List<String[]> rows;
        public int total;
        /** Where the "first-last of total" note is right aligned. */
        public double countX = 33, countS = CONTENT_S1 - 0.05;
        /** A tab that draws its own rows: called with the row's box and the index of its data. */
        public java.util.function.BiConsumer<Box, Integer> rowDraw;
        /** Boxes of the tab's own (instead of or besides the title and heads): drawn first, under the rows. */
        public final java.util.List<Box> extra = new java.util.ArrayList<>();
        /** Whether the "first-last of total" note shows. */
        public boolean count = true;

        public Table(String title, String[] head, double[] col, java.util.List<String[]> rows) {
            this.title = title;
            this.head = head;
            this.col = col;
            this.rows = rows;
            this.total = rows == null ? 0 : rows.size();
        }
    }

    /** The record target lists (Eos shows them with the blue Blind header). */
    public static boolean blueList(int tab) {
        return switch (tab) {
            case Displays.CUES, Displays.SUBS, Displays.IP, Displays.FP, Displays.CP, Displays.BP, Displays.PRESETS, Displays.EFFECTS,
                    Displays.MACROS, Displays.SNAPSHOTS, Displays.CURVES, Displays.SHEETLIST, Displays.PIXMAPS, Displays.PATHS -> true;
            default -> false;
        };
    }

    /** Tabs whose rows are a list the user taps (a row gives {@code drow}). */
    public static boolean isTable(DeskEngine e, int tab) {
        return switch (tab) {
            case Displays.CHANNELS -> e.format;
            case Displays.PATCH, Displays.CUES, Displays.GROUPS, Displays.CURVES, Displays.SUBS, Displays.HISTORY, Displays.EFFECTS,
                    Displays.FXSTATUS, Displays.FXCHANS, Displays.PARK, Displays.SNAPSHOTS, Displays.MACROS,
                    Displays.INUSE, Displays.FILE, Displays.PIXMAPS, Displays.SHOWCTRL, Displays.DIAG, Displays.MANUAL,
                    Displays.ENCMAPS, Displays.FADERLIST, Displays.PATHS, Displays.SHEETLIST, Displays.LAMP,
                    Displays.IP, Displays.FP, Displays.CP, Displays.BP, Displays.PRESETS, Displays.FOCUSPTS, Displays.TRACKABLES -> true;
            default -> false;
        };
    }

    /**
     * A list tab: the title and column heads on top, then as many rows as fit above the tab bar (the same count on both
     * monitors, {@link DeskLayout#listRows}); the rows show the data from the scroll offset on. {@code d} is null when only
     * the hit-test needs the tree.
     */
    public static Box table(DeskEngine e, int m, int tab, Table d) {
        boolean tap = tab != Displays.FXCHANS;
        // Eos's Patch table starts 56 L under the top bar (room for its group titles), 0.5 lower than the other tables
        double dy = tab == Displays.PATCH ? 0.5 : 0, lt = LIST_TOP - dy, lh = LIST_HEAD - dy;
        Box root = rootBox(tap ? new Hit("dlist", m, null, 0) : new Hit("none", 0, null, 0));
        if (tap) {
            root.flags(Box.WHEEL);
        }
        root.data = d;
        if (tab == Displays.PATCH) {
            // the Patch sub-tabs: the patch itself and Augment3d (a place and an orientation for each channel)
            root.add(Box.at(34.5, 45.5, CONTENT_S1 - 0.95, CONTENT_S1 - 0.05).noClip().paint("sheetPan", e.g5b.patchSub == 0 ? "Augment3d" : "Patch")
                    .hit(new Hit("key", 0, "PATCHSUB", 0)));
        }
        if (d != null) {
            d.extra.forEach(root::add);
            if (blueList(tab)) {
                // Eos: the record target lists are Blind-type displays, with the blue header
                root.add(Box.at(0.3, 45.7, CONTENT_S1 - 0.95, CONTENT_S1 + 0.05).style(0x10283C, -1));
            }
            if (tab != Displays.PATCH && tab != Displays.EFFECTS && tab != Displays.FADERCFG) { // Eos has no title over these tables
                root.add(text(0.5, 32, CONTENT_S1 - 0.05, 0.46, 0, blueList(tab) ? 0x4AA8FF : ORANGE, d.title));
            }
            // Eos: the header band on the panel colour (navy in Blind / Patch)
            root.add(Box.at(0.3, 45.7, lt, lh + 0.15).style(e.blind || e.patchMode ? 0x0F1923 : 0x141414, -1));
            for (int i = 0; i < d.head.length; i++) {
                // Eos: the header row has the black column cells too
                double c1 = i + 1 < d.col.length ? d.col[i + 1] - 0.4 : 45.6;
                root.add(Box.at(d.col[i] - 0.3, c1, lt + 0.05, lh + 0.1).style(0x000000, -1));
                root.add(text(d.col[i], 45.7, lh, 0.4, 0, GREY, d.head[i]));
            }
            root.add(Box.at(0.3, 45.7, lh - 0.6, lh - 0.56).style(0x3A3642, -1));
        }
        // Eos's Patch rows are 30 px (0.72), the other tables 33 px
        double rh = tab == Displays.PATCH ? 0.86 : LIST_ROW_H;
        int vis = tab == Displays.PATCH ? Math.min(60, (int) Math.floor((DeskLayout.listRows(m) * LIST_ROW_H - dy) / rh)) : DeskLayout.listRows(m), off = e.displays.scroll[m];
        Box list = Box.list(rh, 0, vis, 0);
        list.x0 = 0;
        list.x1 = 46;
        list.s1 = lt;
        list.s0 = lt - vis * rh;
        for (int r = 0; r < vis; r++) {
            Box b = Box.at(0, 0, 0, 0).cell(r, 0).paint("tblRow", r + off);
            if (tap) {
                int idx = m * 1000 + r + off;
                b.hit = (x, s) -> new Hit("drow", idx, null, x);
            }
            list.add(b);
        }
        root.add(list);
        if (d != null) {
            // Eos frames the table (header and rows) with a thin #5E586B outline
            double f0 = list.s0 - 0.05, f1 = lh + 0.15, t = 0.035;
            for (double[] r : new double[][] {{0.3, 45.7, f1 - t, f1}, {0.3, 45.7, f0, f0 + t}, {0.3, 0.3 + t, f0, f1}, {45.7 - t, 45.7, f0, f1}}) {
                root.add(Box.at(r[0], r[1], r[2], r[3]).style(0x5E586B, -1));
            }
            root.add(Box.at(0, 46, 0, 0).paint("tblCount", null));
        }
        return root;
    }

    // ---- frame chrome: tab bar, command line, softkeys, CIA and encoders ----

    /** Gives the chrome tree its rectangles (the whole monitor). */
    public static Box layoutChrome(Box r) {
        return r.layout(0, 46, GLASS_S0, GLASS_S1);
    }

    /** The bands of {@code frame} geometry; monitor 2's bands sit above its softkey row (see {@link DeskLayout#off}). */
    public static Box chrome(DeskEngine e, int m) {
        double o = off(m);
        Box root = Box.at(0, 46, GLASS_S0, GLASS_S1).noClip();
        // top bar: the Blind label goes back to Live; the three Quick Access icons (wand, beams, camera) open pop-ups
        boolean blue = e.blind || e.patchMode;
        double ix = blue ? 3.0 : 0.4;
        if (blue) {
            root.add(Box.at(0.2, 2.8, TOP_S0, GLASS_S1).noClip().hit(new Hit("key", 0, "LIVE", 0)));
        }
        for (int i = 0; i < 3; i++) {
            root.add(Box.at(37.45 + i * 1.38, 38.05 + i * 1.38, TOP_S0 + 0.16, GLASS_S1 - 0.16).noClip().paint("qaIcon", i).hit(new Hit("qa", m * 10 + i, null, 0)));
        }
        // tab bar: the tab tools gear, the tabs, the plus
        Box bar = Box.at(0, 46, TAB_S0 + o, TAB_S1 + o).noClip().paint("tabBar", null).hit(new Hit("none", 0, null, 0));
        bar.add(Box.at(0, TAB_X0, TAB_S0 + o, TAB_S1 + o).noClip().paint("tabGear", null).hit(new Hit("dgear", m, null, 0)));
        int n = e.displays.tabs.get(m).size();
        double[] tx = DeskLayout.tabXs(e, m);
        for (int i = 0; i < n; i++) {
            double t0 = tx[i], t1 = tx[i + 1] - 0.15;
            int idx = m * 32 + i;
            // the close mark shows on the front tab only (Eos has none on the others)
            boolean front = i == Math.min(e.displays.active[m], n - 1);
            bar.add(Box.at(t0, t1, TAB_S0 + o, TAB_S1 + o).noClip().paint("tab", i)
                    .hit((x, s) -> new Hit(front && x >= t1 - 0.7 ? "dclose" : "dtab", idx, null, 0)));
        }
        double p0 = tx[n];
        bar.add(Box.at(p0, p0 + PLUS_W, TAB_S0 + o, TAB_S1 + o).noClip().paint("tabPlus", null).hit(new Hit("dplus", m, null, 0)));
        root.add(bar);
        if (m == 0) {
            // Eos monitor 1: the triangle row, the command line with the user boxes, the softkey row
            root.add(Box.at(0, 46, M1_ROW_S0, M1_ROW_S1).noClip().paint("m1Row", null));
            root.add(Box.at(0, 46, M1_CMD_S0, M1_CMD_S1).noClip().paint("cmdLine", null).hit(new Hit("cmdline", m, null, 0)));
            int[] cat = {-1, 0, 1, 2, 5, 4, 3};
            for (int i = 0; i < 7; i++) {
                double x0 = 0.05 + i * M1_SK_PITCH;
                Box k = Box.at(x0, x0 + M1_SK_W, M1_SK_S0, M1_SK_S1).noClip().paint("m1Key", i);
                root.add(cat[i] < 0 ? k : k.hit(new Hit("encpage", cat[i], null, 0)));
            }
            for (int i = 0; i < 7; i++) {
                double x1 = 46 - 0.05 - (6 - i) * M1_SK_PITCH;
                root.add(Box.at(x1 - M1_SK_W, x1, M1_SK_S0, M1_SK_S1).noClip().paint("m1Key", 7 + i).hit(new Hit("soft", i, M1_KEYS[i], 0)));
            }
            root.add(Box.at(21.9, 24.1, M1_SK_S0, M1_SK_S1).noClip().paint("m1Cl", null));
            return root;
        }
        root.add(Box.at(0, 46, CMD_S0 + o, CMD_S1 + o).noClip().paint("cmdLine", null).hit(new Hit("cmdline", m, null, 0)));
        if (m != 1) {
            return root;
        }
        // monitor 2: the fader status bar and the six softkeys under the command line, the CIA band above them
        root.add(Box.at(0, 46, -1000, SOFT_S0 + FB_H).noClip().paint("faderStatus", null).hit(new Hit("dlist", m, null, 0)));
        String[] sk = DeskLayout.softkeys(e);
        Box keys = Box.row().noClip();
        keys.x0 = 0;
        keys.x1 = 46;
        keys.s0 = SOFT_S0 + FB_H;
        keys.s1 = SOFT_S1 + FB_H;
        for (int i = 0; i < sk.length; i++) {
            keys.add(Box.at(0, 0, 0, 0).grow(1).noClip().paint("softKey", i).hit(new Hit("soft", i, sk[i], 0)));
        }
        root.add(keys);
        Box cia = Box.at(0, 46, CIA_S0, CIA_S1).noClip().paint("ciaBg", null);
        if (!e.ciaEnc) {
            // Eos lower band, Browser view (MEASURE-monitor2.md): the category grid at the left, the Browser tree at the right
            String[][] grid = DeskLayout.CIA_GRID;
            for (int r = 0; r < 6; r++) {
                for (int c = 0; c < 7; c++) {
                    String g = grid[r][c];
                    if (g.equals("-")) {
                        continue; // covered by the wide key to its left
                    }
                    int span = c + 1 < 7 && grid[r][c + 1].equals("-") ? (c + 2 < 7 && grid[r][c + 2].equals("-") ? 3 : 2) : 1;
                    double x0 = DeskLayout.CIA_GX0 + c * DeskLayout.CIA_GPITCH, x1 = x0 + (span - 1) * DeskLayout.CIA_GPITCH + DeskLayout.CIA_GW;
                    double s1 = CIA_S1 - 0.05 - r * DeskLayout.CIA_GROW, s0 = s1 - DeskLayout.CIA_GH;
                    Hit hit = switch (g) {
                        case "Intens" -> new Hit("ciacat", 0, null, 0);
                        case "Beam" -> new Hit("ciacat", 3, null, 0);
                        case "AllNPs" -> new Hit("mlall", 0, null, 0);
                        default -> new Hit("none", 0, null, 0);
                    };
                    cia.add(Box.at(x0, x1, s0, s1).noClip().paint("ciaGrid", g).hit(hit));
                }
            }
            double tx0 = DeskLayout.CIA_TX0, top = CIA_S1 - 0.05 - DeskLayout.CIA_THEAD;
            Box tree = Box.at(tx0, 45.9, CIA_S0 + 0.05, CIA_S1 - 0.05).noClip().paint("ciaTree", null).flags(Box.WHEEL).hit(new Hit("ciatree", 0, null, 0));
            for (int r = 0; r < DeskLayout.CIA_TREE_ROWS; r++) {
                int idx = e.ciaScroll + r;
                double s1 = top - r * DeskLayout.CIA_TROW;
                tree.add(Box.at(tx0, 45.4, s1 - DeskLayout.CIA_TROW, s1).noClip().flags(Box.WHEEL).hit((x, y) -> new Hit("ciafile", idx, null, x - DeskLayout.CIA_TX0)));
            }
            cia.add(tree);
            root.add(cia);
            return root;
        }
        int np = DeskEngine.ENC_PAGES.length;
        Box cats = Box.row().noClip();
        cats.x0 = 0;
        cats.x1 = CIA_ENC_X0 - 2.6;
        cats.s0 = CIA_S1 - CIA_CAT_H;
        cats.s1 = CIA_S1;
        for (int i = 0; i < np; i++) {
            cats.add(Box.at(0, 0, 0, 0).grow(1).noClip().paint("ciaCat", i).hit(new Hit(e.dataShown() ? "catfold" : "encpage", i, null, 0)));
        }
        cia.add(cats);
        // back to the Browser
        cia.add(Box.at(CIA_ENC_X0 - 2.5, CIA_ENC_X0 - 0.1, CIA_S1 - CIA_CAT_H + 0.05, CIA_S1 - 0.05).noClip().paint("ciaGrid", "Browser").hit(new Hit("ciabrowse", 0, null, 0)));
        int[] ps = e.encParams();
        Box tiles = Box.row().noClip();
        tiles.x0 = 0;
        tiles.x1 = CIA_ENC_X0;
        tiles.s0 = CIA_S0;
        tiles.s1 = CIA_S1 - CIA_CAT_H;
        for (int i = 0; i < 4; i++) {
            tiles.add(Box.at(0, 0, 0, 0).grow(1).noClip().paint("ciaTile", i).hit(i < ps.length ? new Hit(e.dataShown() ? "parhide" : "ciaparam", ps[i], null, 0) : new Hit("none", 0, null, 0)));
        }
        cia.add(tiles);
        double ew = (46 - CIA_ENC_X0) / 4;
        for (int i = 0; i < 4; i++) {
            double x = CIA_ENC_X0 + i * ew, up0 = CIA_S0 + 0.9, up1 = CIA_S0 + 1.65, bw = ew / 4;
            Box enc = Box.at(x, x + ew, CIA_S0, CIA_S1).noClip().paint("ciaEnc", i).hit(new Hit("enc", i, null, 0));
            enc.add(Box.at(x, x + ew / 2, up0, up1).noClip().hit(new Hit("enc", i, null, -5)));
            enc.add(Box.at(x + ew / 2, x + ew, up0, up1).noClip().hit(new Hit("enc", i, null, 5)));
            // Encoder Controls: Home, Min, Max, Mode under each encoder, Next, Last, Expand and XYZ Format above them
            for (int k = 0; k < 8; k++) {
                double r0 = k < 4 ? CIA_S0 + 0.05 : CIA_S0 + 1.7;
                enc.add(Box.at(x + (k % 4) * bw, x + (k % 4 + 1) * bw, r0, r0 + 0.8).noClip().hit(new Hit("encbtn", i * 8 + k, null, 0)));
            }
            cia.add(enc);
        }
        root.add(cia);
        return root;
    }

    // ---- Virtual Keyboard and Video ----

    /** One virtual key in reference pixels (the Eos tab 7 picture is 2000 x 700): code, printed name and shortcut in its corner. */
    private record VK(double x, double y, double w, double h, String code, String label, String corner) {
    }

    private static final java.util.List<VK> VK_LIST = new java.util.ArrayList<>();

    /** A block of keys: rows (top y of each) by columns, left x, pitch; cell = "CODE|Label|corner" ("" = blank key). */
    private static void vkBlock(double x, double pitch, double w, double h, double[] ys, String[][] rows) {
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length; c++) {
                String[] p = rows[r][c].split("\\|", -1);
                if (rows[r][c].isEmpty()) {
                    VK_LIST.add(new VK(x + c * pitch, ys[r], w, h, null, "", ""));
                } else {
                    VK_LIST.add(new VK(x + c * pitch, ys[r], w, h, p[0], p.length > 1 ? p[1] : DeskLayout.keyLabel(p[0]).replace('\n', ' '), p.length > 2 ? p[2] : ""));
                }
            }
        }
    }

    static {
        double[] ya = {13, 77, 157, 233, 295, 372, 437, 501, 565, 629}, yb = {151, 229, 291, 370, 433, 499, 564, 629}, ye = {13, 77, 157, 233, 295, 372, 437};
        vkBlock(537, 108, 102, 57, ya, new String[][] {
            {"SNAPSHOT|Snapshot|cS", "", "HELP|Help|a/"}, {"FADER|Fader|", "", "PATCH|Address Patch|aA"},
            {"MACRO|Macro|M", "", "LEARN|Learn|aL"}, {"", "", ""},
            {"DEL|Delete|Del", "PATH|Path|caW", "EFFECT|Effect|aE"}, {"PART|Part|P", "CUE|Cue|Q", "REC|Record|R"},
            {"IP|Int Palette|aI", "FP|Focus Palette|aF", "RECONLY|Record Only|cR"}, {"CP|Color Palette|aC", "BP|Beam Palette|aB", "UPDATE|Update|U"},
            {"PRESET|Preset|aP", "SUB|Sub|S", "GROUP|Group|G"}, {"SHIFT|Shift|Z", "DELAY|Delay|D", "TIME|Time|I"}});
        vkBlock(878, 106, 102, 57, yb, new String[][] {
            {"SK1|Hold|a1", "SK2|Execute|a2", "SK3|Manual|a3"}, {"QUERY|Query|cQ", "COPY|CopyTo|C", "RECALL|Recall From|E"},
            {"GOTOCUE|GoTo Cue|cG", "BLOCK|Block|B", "ASSERT|Assert|cW"}, {"PLUS|+|=", "THRU|Thru|T", "MINUS|-|-"},
            {"7|7|7", "8|8|8", "9|9|9"}, {"4|4|4", "5|5|5", "6|6|6"}, {"1|1|1", "2|2|2", "3|3|3"}, {"CLR|Clear|Back", "0|0|0", ".|.|."}});
        vkBlock(1213, 106, 102, 57, yb, new String[][] {
            {"SK4||a4", "SK5|Properties|a5", "SK6|Query|a6"}, {"LABEL|Label Note|L", "", "ABOUT|About|Y"},
            {"OFFSET|Offset|cO", "HILITE|High|\\", "FAN|Fan|W"}, {"SLASH|/|/", "MARK|Mark|K", "SNEAK|Sneak|N"},
            {"REMDIM|Rem Dim|H", "PLUSP|+%|ca=", "HOME|Home|Home"}, {"OUT|Out|O", "MINUSP|-%|ca-", "TRACE|Trace|J"},
            {"FULL|Full|F", "LEVEL|Level|cV", "QONLY|QOnly Track|X"}, {"AT|At|A"}});
        VK_LIST.add(new VK(1319, 629, 206, 57, "ENTER", "Enter", "Enter"));
        vkBlock(1548, 0, 98, 57, yb, new String[][] {
            {"MORESK|More SK|a7"}, {"PARK|Park|aK"}, {"CAPTURE|Capture|caP"}, {"SELLAST|Select Last|cL"},
            {"SELMAN|Select Manual|cM"}, {"SELACT|Select Active|cA"}, {"LAST|Last|PgUp"}, {"NEXT|Next|PgDn"}});
        vkBlock(1669, 106, 100, 57, ye, new String[][] {
            {"LIVE|Live|F1", "BLIND|Blind|F2", "STAGE|Stage|F6"}, {"DISPLAYS|Displays|F9", "", "SYSTEM|System|aS"},
            {"UNDO|Undo|cX", "", "SCROLLLOCK|Scroll Lock|c6"}, {"ESC|Escape|Esc", "UP|Page Up|Up", "SELECT|Select|cEnter"},
            {"PGLEFT|Page Left|Lt", "PGDOWN|Page Down|Dn", "PGRIGHT|Page Right|Rt"},
            {"TAB|Tab|Tab", "FLEXI|Flexi|F3", "TIME2|Time|caI"}, {"FORMAT|Format|F4", "EXPAND|Expand|F5", "DATA|Data|cD"}});
        vkBlock(314, 105, 100, 86, new double[] {171, 263, 355, 447}, new String[][] {
            {"REL|Release|caS", "LOAD|Load|"}, {"ASSERT|Assert|caA", "SPREAD|Spread|"}, {"OFF|Off|caO", "FILTER|Filter|"}, {"FREEZE|Freeze|caF", "TIMEDIS|Timing Disable|caT"}});
    }

    /** Reference picture size in pixels (Eos tab 7). */
    private static final double VK_W = 2000, VK_H = 700;

    /**
     * The virtual keyboard, copied from the Eos face panel picture: master fader pair and Go / Stop on the left, then the key blocks.
     * Everything is scaled by one factor to fit the width of the display and the height that is free on the monitor.
     */
    public static Box vkeys(DeskEngine e, int m) {
        Box root = rootBox(new Hit("none", 0, null, 0));
        root.add(text(0.5, 45, CONTENT_S1 - 0.05, 0.7, 0, ORANGE, "Virtual Keyboard"));
        double bottom = area(m)[2] + 0.1, f = Math.min(45.6 / VK_W, (VK_TOP - bottom) / VK_H);
        double ox = (46 - VK_W * f) / 2, top = VK_TOP;
        Box bg = Box.at(0, 46, bottom - 0.1, top + 0.15).noClip();
        bg.paint("vkBg", null);
        root.add(bg);
        for (VK k : VK_LIST) {
            double x0 = ox + k.x() * f, x1 = x0 + k.w() * f, s1 = top - k.y() * f, s0 = s1 - k.h() * f;
            Box c = Box.at(x0, x1, s0, s1).noClip().paint("vkey", new Object[] {k.label(), k.corner(), f});
            if (k.code() != null) {
                c.hit(new Hit("key", 0, k.code(), 0));
            }
            root.add(c);
        }
        // left column: cue list box, load button, two master faders (A and B), stop and go
        Box left = Box.at(ox + 13 * f, ox + 296 * f, top - 686 * f, top - 13 * f).noClip().paint("vkLeft", new Object[] {f, ox, top});
        root.add(left);
        for (int i = 0; i < 2; i++) {
            double cx = (i == 0 ? 83 : 225), t0 = top - 263 * f, t1 = top - 505 * f;
            final int idx = i;
            Box fd = Box.at(ox + (cx - 62) * f, ox + (cx + 62) * f, top - 553 * f, top - 215 * f).noClip().flags(Box.DRAG);
            fd.hit((x, s) -> new Hit(idx == 0 ? "master" : "rate", 0, null, Math.max(0, Math.min(100, (s - t1) / (t0 - t1) * 100))));
            root.add(fd);
        }
        root.add(Box.at(ox + 13 * f, ox + 296 * f, top - 620 * f, top - 560 * f).noClip().hit(new Hit("key", 0, "BACK", 0)));
        root.add(Box.at(ox + 13 * f, ox + 296 * f, top - 685 * f, top - 625 * f).noClip().hit(new Hit("key", 0, "GO", 0)));
        root.add(Box.at(ox + 1797 * f, ox + 1985 * f, top - 690 * f, top - 662 * f).noClip().paint("vkDrop", f));
        return root;
    }

    // ---- Cue List (PSD): the cue list as a table; the rows that fit follow the current cue ----

    /** Eos Expanded Cue List columns: the flags each in their own one-letter column under "LTP" (M B A P MV R). */
    public static final String[] CUE_HEAD = {"Cue", "Int Up", "Int Down", "Focus", "Color", "Beam", "Dur", "M", "B", "A", "P", "MV", "R",
        "Fw/Hg", "Link", "Loop", "Curve", "Rate", "Label", "Scene", "FX", "Ext Links", "Alert", "Notes"};
    public static final double[] CUE_W = {3.0, 2.4, 2.4, 2.3, 2.3, 2.3, 2.1, 0.8, 0.8, 1.0, 0.8, 0.8, 0.8, 2.4, 2.0, 1.9, 2.0, 1.9, 4.0, 2.8, 1.8, 3.0, 2.1, 5.0};
    /** Columns that start at or past this x are off the monitor's right edge (Notes: hidden by default on Eos too). */
    public static final double CUE_EDGE = 45.6;
    /** Column indexes: first flag column (M), last flag column (R), first of Fw/Hg..Rate. */
    public static final int CUE_FLAG0 = 7, CUE_FLAG1 = 12, CUE_FW = 13, CUE_LABEL = 18, CUE_ALERT = 22;
    /** Height of the Master strip under the PSD (list, master level, current and next cue). */
    public static final double PSD_MASTER = 4.43; // Eos (MEASURE-psd-faders.md): Master row, one fader row, F labels

    /** Left edge of each cue column (and the right edge of the last one at the end). */
    public static double[] cueX() {
        double[] x = new double[CUE_W.length + 1];
        x[0] = 0.4;
        for (int i = 0; i < CUE_W.length; i++) {
            x[i + 1] = x[i] + CUE_W[i];
        }
        return x;
    }

    /** The first cue shown when {@code rows} fit: the current cue stays in view. */
    public static int cueStart(DeskEngine e, int count, int rows) {
        java.util.List<Integer> all = new java.util.ArrayList<>(e.viewCues().keySet());
        int idx = Math.max(0, all.indexOf(e.viewCurrent()));
        return Math.max(0, Math.min(idx - 2, count - rows));
    }

    /** Height the Split PSD status panel takes above the cue list. */
    public static final double PSD_PANEL = 4.0;

    /** The Cue List rows that fit in PSD format {@code fmt} on monitor m. */
    public static int psdRows(int m, int fmt) {
        double top = fmt == 1 ? CUE_TOP - PSD_PANEL : CUE_TOP;
        return Math.max(1, Math.min(CUE_ROWS, (int) Math.floor((top - (TAB_S1 + off(m) + lift() + 0.15 + PSD_MASTER)) / CUE_ROW_H)));
    }

    public static Box psd(DeskEngine e, int m) {
        Box root = rootBox(new Hit("none", 0, null, 0));
        double top = CONTENT_S1 - 0.05;
        int fmt = e.psdFormat;
        root.add(text(0.4, 20, top, 0.38, 0, 0xA59BAA, fmt == 0 ? "List " + e.viewList() : DeskEngine.PSD_FORMATS[fmt]));
        root.add(text(0, 46, top, 0.32, 1, GREY, e.trackMode ? "Tracking" : "Cue Only"));
        root.add(text(0, 45.5, top, 0.32, 2, GREY, DeskEngine.LC_MASTER_NAMES[e.masterType(e.viewList())]));
        if (fmt == 2) {
            // Fader Display: ten faders of the page, with page arrows
            double bot = area(m)[2] + 0.2;
            // Fader Display (Eos): ten page rows of ten fader cards, page numbers at the left, F1..F10 under them
            root.add(Box.at(0.3, 45.7, bot, CONTENT_S1 - 0.9).noClip().paint("psdFaders", null));
            return root;
        }
        double top0 = fmt == 1 ? CUE_TOP - PSD_PANEL : CUE_TOP;
        if (fmt == 1) {
            root.add(Box.at(0.3, 45.7, top0 + 2.0, CONTENT_S1 - 0.9).noClip().paint("psdStatus", null).hit(new Hit("psdtime", 0, null, 0)));
        }
        int rows = psdRows(m, fmt);
        java.util.List<Integer> all = new java.util.ArrayList<>(e.viewCues().keySet());
        int start = cueStart(e, all.size(), rows);
        double bottom = top0 - rows * CUE_ROW_H;
        boolean compact = rows < CUE_ROWS;
        // Eos: the Master strip under the cue list (list, master level, the current and the next cue); the panels reach down to it
        double mb = area(m)[2];
        root.add(Box.at(0.3, 45.7, top0 + 0.05, top0 + 1.3).noClip().paint("cueHead", mb + PSD_MASTER + 0.1));
        root.add(Box.at(0.3, 45.7, mb, mb + PSD_MASTER - 0.1).noClip().paint("psdMaster", null));
        // the fader page number at the left of the strip's fader row: a tap shows the next page
        double mt = mb + PSD_MASTER - 0.1;
        root.add(Box.at(0.3, 3.4, mt - 3.01, mt - 1.76).noClip().hit(new Hit("psdpage", 1, null, 0)));
        // the list: rows that fit; the scroll bar shows on the shorter monitor
        Box list = Box.list(CUE_ROW_H, 0, all.size(), start);
        list.x0 = 0.3;
        list.x1 = compact ? 45.2 : 45.7;
        list.s1 = top0;
        list.s0 = bottom;
        list.clip = false;
        list.bar = compact;
        for (int i = start; i < Math.min(all.size(), start + rows); i++) {
            int k = all.get(i);
            list.add(Box.at(0, 0, 0, 0).cell(i, 0).noClip().paint("cueRow", k).hit(new Hit("cue", k, null, 0)));
        }
        root.add(list);
        if (all.isEmpty()) {
            root.add(text(1, 40, top0 - 0.2, 0.42, 0, DIM, "No cues. Record Cue 1 Enter"));
        }
        return root;
    }

    // ---- Faders: two banks of twenty strips ----

    /** Virtual fader card: label box, load button and level above the track (FD_HEAD), Group/Assert and Bump under it (FD_FOOT). */
    public static final double FD_HEAD = 3.5, FD_FOOT = 1.2;

    public static Box faders(DeskEngine e, int m) {
        // Eos (MEASURE-faders.md): ten fader cards, the page keys in a column at the right
        Box root = rootBox(new Hit("vfpage", 0, null, 0)).flags(Box.WHEEL);
        int banks = DeskEngine.FADERS / 10, bank = Math.max(0, Math.min(banks - 1, e.displays.scroll[m]));
        // Eos: 113 L pitch (2.72) from x 300 L (7.2), page keys 67 L wide at x 1638 L (39.4)
        double top = CONTENT_S1 - 0.2, bottom = area(m)[2] + 0.2, kx0 = 39.4, w = 2.72, fh = top - bottom;
        for (int i = 0; i < 10; i++) {
            int f = bank * 10 + i;
            double x = 7.2 + i * w;
            Box b = Box.at(x, x + w - 0.06, bottom, top).noClip().paint("fader", f).flags(Box.DRAG);
            b.hit = (hx, hs) -> new Hit("fader", f, null, Math.max(0, Math.min(100, (hs - b.s0 - FD_FOOT) / (fh - FD_FOOT - FD_HEAD) * 100)));
            root.add(b);
        }
        double kh = 0.95;
        root.add(Box.at(kx0, kx0 + 1.6, top - kh, top).paint("vfKey", "^").hit(new Hit("vfpage", -1, null, 0)));
        for (int p = 0; p < banks; p++) {
            double s1 = top - (p + 1) * (kh + 0.1);
            root.add(Box.at(kx0, kx0 + 1.6, s1 - kh, s1).paint("vfKey", p == bank ? "*Page " + (p + 1) : "Page " + (p + 1)).hit(new Hit("vfbank", p, null, 0)));
        }
        double s1 = top - (banks + 1) * (kh + 0.1);
        root.add(Box.at(kx0, kx0 + 1.6, s1 - kh, s1).paint("vfKey", "v").hit(new Hit("vfpage", 1, null, 0)));
        return root;
    }

    // ---- Fader Configuration: Eos's fader cards, ten a page row (MEASURE-faderconfig.md) ----

    /** Card zones from the top: header (S n + label; bump mode at the right), mode, level ticks, Load, type, Button A, Button B. */
    public static final double[] FC_ZONE = {0.6, 0.6, 0.9, 1.2, 1.3, 1.1, 1.1};

    public static Box faderCards(DeskEngine e, int m) {
        Box root = rootBox(new Hit("fcpage", 0, null, 0)).flags(Box.WHEEL);
        double k = 0.02404, top = CONTENT_S1 - 0.15, bottom = area(m)[2] + 0.1;
        int pages = (DeskEngine.SUBS + 9) / 10, first = Math.max(0, Math.min(pages - 1, e.displays.scroll[m]));
        // the page bar: Page << < n > >>, Main Fader at the right
        root.add(Box.at(0.2, 45.8, top - 0.75, top).paint("fcBar", first + 1).noClip());
        root.add(Box.at(2.0, 3.0, top - 0.7, top - 0.05).hit(new Hit("fcpage", -10, null, 0)));
        root.add(Box.at(3.0, 4.0, top - 0.7, top - 0.05).hit(new Hit("fcpage", -1, null, 0)));
        root.add(Box.at(6.6, 7.6, top - 0.7, top - 0.05).hit(new Hit("fcpage", 1, null, 0)));
        root.add(Box.at(7.6, 8.6, top - 0.7, top - 0.05).hit(new Hit("fcpage", 10, null, 0)));
        double cardH = 0;
        for (double z : FC_ZONE) {
            cardH += z;
        }
        double rowH = 0.75 + cardH + 0.3, s = top - 0.85;
        int fit = Math.max(1, (int) Math.floor((s - bottom) / rowH));
        if (pages - first >= fit) {
            rowH = (s - bottom) / fit; // the page rows spread over the whole height of the tab
        }
        double w = 45.6 / 10;
        for (int p = first; p < pages && s - rowH >= bottom; p++, s -= rowH) {
            root.add(Box.at(0.2, 45.8, s - 0.7, s).paint("fcPage", p + 1).noClip());
            double c1 = s - 0.75;
            for (int i = 0; i < 10 && p * 10 + i < DeskEngine.SUBS; i++) {
                int sub = p * 10 + i;
                double x0 = 0.2 + i * w + 0.05, x1 = x0 + w - 0.1, cs1 = c1;
                root.add(Box.at(x0, x1, c1 - cardH, c1).paint("fcCard", sub).noClip().hit((x, y) -> {
                    double d = cs1 - y;
                    int zone = 0;
                    while (zone < FC_ZONE.length - 1 && d > FC_ZONE[zone]) {
                        d -= FC_ZONE[zone++];
                    }
                    if (zone == 0 && x > x1 - 1.0) {
                        zone = 7; // the bump mode in the header's corner
                    }
                    return new Hit("fcfg", sub * 10 + zone, null, 0);
                }));
            }
        }
        return root;
    }

    // ---- Custom Direct Select: ten channel buttons a row, the rows scroll ----

    /** Direct Selects (Tab 4): three banks, each a grid of buttons under the bank's type button, with page arrows. */
    public static Box directSelects(DeskEngine e, int m) {
        Box root = rootBox(new Hit("none", 0, null, 0));
        if (e.dsChoose >= 0) {
            // Eos's category chooser (MEASURE-directselects.md): 13 buttons 98 x 88 L at a 100 L pitch from x 168 L, top 239 L
            // under the top bar; Close at the right
            double k = 0.02404, top = CONTENT_S1 - 239 * k;
            for (int i = 0; i < DeskEngine.DS_CHOOSER.length; i++) {
                double x0 = (168 + i * 100) * k;
                root.add(Box.at(x0, x0 + 98 * k, top - 88 * k, top).paint("dsChoice", i).hit(new Hit("dspick", DeskEngine.DS_CHOOSER[i], null, 0)));
            }
            root.add(Box.at(1630 * k, 1700 * k, CONTENT_S1 - 215 * k, CONTENT_S1 - 175 * k).paint("dsClose", null).hit(new Hit("dsclose", 0, null, 0)));
            return root;
        }
        double bottom = area(m)[2] + 0.1, cellH = 1.7, top = 22.6;
        int rows = Math.max(1, (int) Math.floor((top - (bottom + 1.55)) / cellH));
        cellH = (top - (bottom + 1.55)) / rows; // the buttons stretch to fill the tab's height
        for (int b = 0; b < 3; b++) {
            double x0 = 0.4 + b * 15.3, x1 = x0 + 15.0;
            root.add(Box.at(x0, x1, 22.85, 24.0).paint("dsType", b).hit(new Hit("dstype", b, null, 0)));
            java.util.List<String[]> items = e.dsItems(b);
            int per = 3 * rows, pages = Math.max(1, (items.size() + per - 1) / per), page = Math.max(0, Math.min(e.dsPage[b], pages - 1));
            Box grid = Box.grid(3, rows);
            grid.x0 = x0;
            grid.x1 = x1;
            grid.s1 = top;
            grid.s0 = top - rows * cellH;
            for (int k = 0; k < per && page * per + k < items.size(); k++) {
                int idx = page * per + k;
                grid.add(Box.at(0, 0, 0, 0).noClip().paint("dsCell", new Object[] {items.get(idx)}).hit(new Hit("dsbtn", b * 1000 + idx, null, 0)));
            }
            root.add(grid);
            double p0 = bottom, p1 = bottom + 1.4;
            root.add(Box.at(x0, x0 + 3, p0, p1).paint("dsPager", "<").hit(new Hit("dspage", b * 2, null, 0)));
            root.add(Box.at(x0 + 3, x1 - 3, p0, p1).paint("dsPager", "Page " + (page + 1) + " of " + pages));
            root.add(Box.at(x1 - 3, x1, p0, p1).paint("dsPager", ">").hit(new Hit("dspage", b * 2 + 1, null, 0)));
        }
        return root;
    }

    /** Custom Direct Select (Tab 39): one grid of buttons shared by the target types; an empty tile takes the target on the line. */
    public static Box customDirect(DeskEngine e, int m) {
        Box root = rootBox(new Hit("dlist", m, null, 0)).flags(Box.WHEEL);
        root.add(text(0.5, 20, CONTENT_S1 - 0.05, 0.7, 0, ORANGE, "Custom Direct Select"));
        int cols = 8, total = (100 + cols - 1) / cols;
        double cw = 44.8 / cols;
        Box list = Box.list(1.7, cw, total, e.displays.scroll[m]);
        list.x0 = 0.4;
        list.x1 = 0.4 + cols * cw;
        list.s1 = 24.0;
        list.s0 = area(m)[2] + 0.1;
        list.bar();
        java.util.List<String[]> items = e.dsCustomItems(100);
        for (int n = 0; n < items.size(); n++) {
            int idx = n + 1;
            list.add(Box.at(0, 0, 0, 0).cell(n / cols, n % cols).noClip().paint("dsCell", new Object[] {items.get(n)}).hit(new Hit("dscustom", idx, null, 0)));
        }
        root.add(list);
        return root;
    }

    // ---- sACN Output Viewer: 512 cells in rows of 32, the rows that fit scroll ----

    /** Output Viewer cells: 32 across, 16 rows, in the left part of the display; the right part holds the navigation, the details of
     * the picked address and the sACN sources. */
    public static final double OUT_X0 = 0.2, OUT_W = 1.04, OUT_PX = 33.9;

    public static Box output(DeskEngine e, int m) {
        Box root = rootBox(new Hit("dlist", m, null, 0)).flags(Box.WHEEL);
        root.add(text(0.5, 40, CONTENT_S1 - 0.05, 0.7, 0, ORANGE, "sACN Output Viewer"));
        Box list = Box.list(Math.max(1.25, (23.6 - (area(m)[2] - 0.15)) / 16), 0, 16, e.displays.scroll[m]); // the 16 rows fill the tab's height
        list.x0 = OUT_X0;
        list.x1 = OUT_X0 + 32 * OUT_W + 0.1;
        list.s1 = 23.6;
        list.s0 = area(m)[2] - 0.15;
        list.barInside = true;
        list.clip = false;
        for (int r = 0; r < 16; r++) {
            int row = r;
            list.add(Box.at(0, 0, 0, 0).cell(r, 0).noClip().paint("outRow", r).hit((x, s) -> {
                int c = (int) Math.floor((x - OUT_X0) / OUT_W);
                return c < 0 || c > 31 ? new Hit("none", 0, null, 0) : new Hit("outcell", row * 32 + c + 1, null, m);
            }));
        }
        root.add(list);
        // right part: universe arrows and box, Follow Command Line, About, details, sources
        double x0 = OUT_PX, x1 = 45.8, y = 23.6;
        root.add(Box.at(x0, x0 + 1.6, y - 1.2, y).noClip().paint("outBtn", "<").hit(new Hit("outuni", -1, null, m)));
        root.add(Box.at(x0 + 1.75, x1 - 1.75, y - 1.2, y).noClip().paint("outBtn", "Universe " + (e.universe + 1)).hit(new Hit("outuni", 0, null, m)));
        root.add(Box.at(x1 - 1.6, x1, y - 1.2, y).noClip().paint("outBtn", ">").hit(new Hit("outuni", 1, null, m)));
        y -= 1.5;
        root.add(Box.at(x0, x1, y - 1.1, y).noClip().paint("outCheck", e.outFollow).hit(new Hit("outfollow", 0, null, m)));
        y -= 1.4;
        root.add(Box.at(x0, x0 + 5, y - 1.1, y).noClip().paint("outBtn", "About").hit(new Hit("outabout", 0, null, m)));
        y -= 1.5;
        root.add(Box.at(x0, x1, area(m)[2] - 0.15, y).paint("outInfo", null));
        return root;
    }

    // ---- About: the desk, a channel, or a console target; lines that scroll when they do not fit ----

    public static Box about(DeskEngine e, int m) {
        Box root = rootBox(new Hit("dlist", m, null, 0)).flags(Box.WHEEL);
        double top = CONTENT_S1 - 0.05, bottom = area(m)[2] - 0.1;
        if (e.aboutCh >= 0) {
            int ch = e.aboutCh;
            root.add(text(0.5, 20, top, 0.7, 0, ORANGE, "About Channel " + (ch + 1)));
            if (!e.aboutMode.isEmpty()) {
                root.add(text(22, 45, top, 0.6, 0, ORANGE, "About " + DeskEngine.label(e.aboutMode)));
            }
            for (int i = 0; i < 3; i++) {
                root.add(Box.at(1, 45, 22.6 - i * 1.0 - 0.65, 22.6 - i * 1.0).noClip().paint("aboutChLine", i));
            }
            // Eos: seven section buttons, the Link icon and the size key {A}
            double bx = 0.4;
            for (int i = 0; i < DeskEngine.ABOUT_SECTIONS.length; i++) {
                if ((e.g5.aboutHidden & (1 << i)) != 0) {
                    continue; // hidden from the About menu
                }
                root.add(Box.at(bx, bx + 5.5, 18.7, 19.9).noClip().paint("aboutBtn", new Object[] {DeskEngine.ABOUT_SECTIONS[i], e.aboutSection == i && e.aboutMode.isEmpty()})
                        .hit(new Hit("aboutsec", i, null, m)));
                bx += 5.65;
            }
            root.add(Box.at(40.0, 42.8, 18.7, 19.9).noClip().paint("aboutBtn", new Object[] {"Link", e.aboutLink}).hit(new Hit("aboutlink", 0, null, m)));
            root.add(Box.at(43.0, 45.8, 18.7, 19.9).noClip().paint("aboutBtn", new Object[] {"A" + (e.aboutSize + 1), false}).hit(new Hit("aboutsize", 0, null, m)));
            double size = new double[] {0.5, 0.6, 0.75}[e.aboutSize], rowH = new double[] {0.95, 1.05, 1.1}[e.aboutSize];
            if (!e.aboutMode.isEmpty()) {
                root.add(lines(e, m, e.aboutModeLines(ch), rowH, size, 18.3, bottom, false));
                return root;
            }
            if (e.aboutSection != 0) {
                root.add(lines(e, m, e.aboutSectionLines(ch), rowH, size, 18.3, bottom, e.aboutSection == 6));
                return root;
            }
            root.add(text(1, 11, 18.4, 0.55, 0, GREY, "Parameter"));
            root.add(text(12, 17, 18.4, 0.55, 0, GREY, "Value"));
            root.add(text(18, 23, 18.4, 0.55, 0, GREY, "Manual"));
            root.add(text(24, 40, 18.4, 0.55, 0, GREY, "Reference"));
            Box list = Box.list(1.05, 0, 0, e.displays.scroll[m]);
            list.x0 = 0;
            list.x1 = 46;
            list.s1 = 17.4;
            list.s0 = bottom;
            list.barInside = true;
            list.clip = false;
            int r = 0;
            for (int q = 0; q < DeskEngine.NP; q++) {
                if (e.fixture(ch).has(q)) {
                    int row = r;
                    // Eos: a cell of the display goes on the command line when it is clicked
                    list.add(Box.at(0, 0, 0, 0).cell(r++, 0).noClip().paint("aboutParam", q).hit((x, s) -> new Hit("drow", m * 1000 + row, null, x)));
                }
            }
            list.total = r;
            root.add(list);
            return root;
        }
        if (!e.aboutTarget.isEmpty()) {
            String[] k = e.aboutTarget.split(" ");
            root.add(text(0.5, 45, top, 0.7, 0, ORANGE, k[0].equals("HELP") ? "Help: " + DeskLayout.keyLabel(k[1]).replace("\n", " ")
                    : "About " + DeskEngine.label(k[0]) + " " + k[1]));
            root.add(lines(e, m, e.aboutTargetLines(), LIST_ROW_H, 0.65, 22.6, bottom, e.aboutTarget.startsWith("LIST ")));
            return root;
        }
        root.add(text(0.5, 20, top, 0.7, 0, ORANGE, "About"));
        for (int i = 0; i < 5; i++) {
            root.add(Box.at(2, 45, 21.5 - i * 1.8 - 0.95, 21.5 - i * 1.8).noClip().paint("aboutLine", i));
        }
        return root;
    }

    /** Text lines under a title: a list of {@code rowH} rows from {@code top} down to {@code bottom}, scrolled by the display's offset. */
    private static Box lines(DeskEngine e, int m, java.util.List<String> l, double rowH, double size, double top, double bottom, boolean tap) {
        Box list = Box.list(rowH, 0, l.size(), e.displays.scroll[m]);
        list.x0 = 1;
        list.x1 = 44.4;
        list.s1 = top;
        list.s0 = bottom;
        list.barInside = true;
        list.clip = false;
        for (int i = 0; i < l.size(); i++) {
            Box b = Box.at(0, 0, 0, 0).cell(i, 0).text(l.get(i), size, 0, i == 0 && rowH > 1.1 ? TXT : rowH > 1.1 ? GREY : TXT).paint("text", null);
            if (tap) {
                int row = i;
                b.hit = (x, s) -> new Hit("drow", m * 1000 + row, null, x);
            }
            list.add(b);
        }
        return list;
    }

    // ---- Augment3d: the frame takes the height under the title, the scene is centred in it ----

    public static Box view3d(DeskEngine e, int m) {
        Box root = rootBox(new Hit("none", 0, null, 0));
        root.add(text(0.5, 20, CONTENT_S1 - 0.05, 0.7, 0, ORANGE, "Augment3d"));
        // the camera: orbit, look down / level, zoom, first view
        String[] lab = {"<", ">", "^", "v", "+", "-", "Reset"};
        double x = 27;
        for (int i = 0; i < lab.length; i++) {
            double w = i == 6 ? 4.2 : 2.2;
            root.add(Box.at(x, x + w, CONTENT_S1 - 0.95, CONTENT_S1 - 0.05).noClip().paint("sheetPan", lab[i]).hit(new Hit("a3dcam", i, null, 0)));
            x += w + 0.4;
        }
        double[] vp = {1, 45, area(m)[2] + 0.45, CONTENT_S1 - 1.15};
        root.add(Box.at(vp[0], vp[1], vp[2], vp[3]).noClip().paint("view3d", vp).flags(Box.DRAG).hit((hx, hs) -> e.g5b.a3dHit(hx, hs, vp, Box.DRAG)));
        return root;
    }

    // ---- Layout Sheet and Pixel Preview: rows of cells, the rows that fit scroll with the wheel ----

    /** The head band of a layout display: title (gold in edit mode), the rows shown, and a tap on it switches edit mode. */
    private static Box layoutHead(DeskEngine e, int m, int tab, String title, int first, int rows, int all) {
        Box band = Box.at(0, 46, SHEET_TOP + 0.4, CONTENT_S1 + 0.05).noClip().hit(new Hit("ledit", 0, null, 0));
        band.add(text(0.5, 30, CONTENT_S1 - 0.05, 0.7, 0, e.layoutEdit ? 0xF0D060 : ORANGE, title + (e.layoutEdit ? " [Edit]" : "")));
        band.add(text(30, 45.5, CONTENT_S1 - 0.05, 0.55, 2, DIM, "Rows " + (first + 1) + "-" + (first + rows) + " of " + all));
        return band;
    }

    public static Box sheet(DeskEngine e, int m) {
        Box root = rootBox(new Hit("none", 0, null, 0));
        int top = DeskLayout.gridTop(e, m), vis = DeskLayout.sheetRows(e, m);
        double sc = DeskLayout.sheetScale(e, m), cw = SHEET_W * sc, rh = SHEET_ROW * sc;
        int vcols = DeskLayout.sheetCols(e, m), pan = Math.max(0, Math.min(e.displays.panX[m], SHEET_COLS - vcols));
        int rowsAll = (SHEET_CELLS + SHEET_COLS - 1) / SHEET_COLS;
        Box head = layoutHead(e, m, Displays.SHEET, "Magic Sheet " + e.msCur + (e.labels.getOrDefault("MSHEET " + e.msCur, "").isEmpty() ? "" : ": " + e.labels.get("MSHEET " + e.msCur)),
                top, vis, rowsAll);
        head.add(Box.at(1, 45, SHEET_TOP + 0.4, SHEET_TOP + 0.9).noClip().paint("sheetStage", null));
        if (vcols < SHEET_COLS) {
            // zoomed in: arrows pan the sheet sideways
            head.add(Box.at(36, 38.5, CONTENT_S1 - 0.8, CONTENT_S1 + 0.05).noClip().paint("sheetPan", "<").hit(new Hit("mspan", -1, null, m)));
            head.add(Box.at(39, 41.5, CONTENT_S1 - 0.8, CONTENT_S1 + 0.05).noClip().paint("sheetPan", ">").hit(new Hit("mspan", 1, null, m)));
        }
        if (!e.g5.sheetLimited) {
            root.add(head); // Limited Expand Mode ([Shift] & [Displays]): the sheet alone, its controls hidden
        }
        Box grid = Box.at(0, 46, SHEET_TOP - vis * rh, SHEET_TOP).noClip().flags(Box.WHEEL);
        String bgName = e.g5b.sheet.bg();
        if (bgName != null) {
            // the background picture, behind everything: its part in view
            grid.add(Box.at(1, 45, SHEET_TOP - vis * rh, SHEET_TOP).noClip().paint("sheetBg", new Object[] {bgName, top, vis, pan, vcols, cw, rh}));
        }
        for (int vr = 0; vr < vis; vr++) {
            int abs = top + vr;
            for (int col = pan; col < pan + vcols; col++) {
                int cell = abs * SHEET_COLS + col;
                if (cell >= SHEET_CELLS) {
                    break;
                }
                double x = 1 + (col - pan) * cw + (abs % 2) * cw / 2 * (vcols == SHEET_COLS ? 1 : 0), t = SHEET_TOP - vr * rh;
                int ch = DeskEngine.inCell(e.sheetCell, cell);
                int cover = e.msAnchorOf(cell, -1); // K2: a big object covers several cells; a tap on any of them is a tap on it
                Hit h = e.layoutEdit ? new Hit("msedit", cell, null, m) : cover >= 0 ? new Hit("msobj", cover, null, m)
                        : ch < 0 ? new Hit("dlist", m, null, 0) : new Hit("grid", ch, Integer.toString(m), 0);
                grid.add(Box.at(x, x + cw, t - rh, t).noClip().paint("sheetCell", new int[] {cell, ch, col, e.g5b.sheet.hidden(cell) ? 1 : 0}).hit(h));
            }
        }
        // objects and channels at free positions (tenths of a cell from the sheet's top left)
        for (int a : e.g5b.sheet.freeObjects()) {
            float[] p = e.g5b.sheet.pos(a);
            double x = 1 + (p[0] - pan) * cw, t = SHEET_TOP - (p[1] - top) * rh;
            if (p[0] < pan || p[0] >= pan + vcols || p[1] < top || p[1] >= top + vis) {
                continue;
            }
            int cover = a;
            Hit h = e.layoutEdit ? new Hit("msedit", a, null, m) : new Hit("msobj", cover, null, m);
            grid.add(Box.at(x, x + cw, t - rh, t).noClip().paint("sheetCell", new int[] {a, -1, 0, 2}).hit(h));
        }
        e.g5b.sheet.freeChannels().forEach((fch, fp) -> {
            double px = fp[0] / 10.0, py = fp[1] / 10.0;
            if (px < pan || px >= pan + vcols || py < top || py >= top + vis) {
                return;
            }
            double x = 1 + (px - pan) * cw, t = SHEET_TOP - (py - top) * rh;
            Hit h = e.layoutEdit ? new Hit("msedit", e.sheetCell[fch], null, m) : new Hit("grid", fch, Integer.toString(m), 0);
            grid.add(Box.at(x, x + cw, t - rh, t).noClip().paint("sheetCell", new int[] {e.sheetCell[fch], fch, 0, 2}).hit(h));
        });
        root.add(grid);
        return root;
    }

    public static Box pixelPreview(DeskEngine e, int m) {
        Box root = rootBox(new Hit("none", 0, null, 0));
        int top = DeskLayout.gridTop(e, m), vis = DeskLayout.layoutRows(Displays.PIXPREVIEW, m);
        int rowsAll = (LAYOUT_CELLS + SHEET_COLS - 1) / SHEET_COLS;
        root.add(layoutHead(e, m, Displays.PIXPREVIEW, "Pixel Preview", top, vis, rowsAll));
        Box grid = Box.at(0, 46, SHEET_TOP - vis * PIX_ROW, SHEET_TOP).noClip().flags(Box.WHEEL);
        for (int vr = 0; vr < vis; vr++) {
            for (int col = 0; col < SHEET_COLS; col++) {
                int cell = (top + vr) * SHEET_COLS + col;
                if (cell >= LAYOUT_CELLS) {
                    break;
                }
                double x = 1 + col * PIX_W, t = SHEET_TOP - vr * PIX_ROW;
                int ch = DeskEngine.inCell(e.pixCell, cell);
                Hit h = e.layoutEdit ? new Hit("lmove", cell, "pix", m) : ch < 0 ? new Hit("dlist", m, null, 0) : new Hit("grid", ch, Integer.toString(m), 0);
                grid.add(Box.at(x, x + PIX_W, t - PIX_ROW, t).noClip().paint("pixCell", ch).hit(h));
            }
        }
        root.add(grid);
        return root;
    }

    // ---- Live channels: the summary tiles (Table view: tiles and per-fixture tables) over the target status bar ----

    public static Box channels(DeskEngine e, int m) {
        Box root = rootBox(new Hit("none", 0, null, 0));
        root.add(Box.at(0, 46, CONTENT_S1 - 0.95, CONTENT_S1 + 0.05).noClip().paint("chanHead", null));
        Box grid = Box.at(0, 46, DeskLayout.gridBottom(e, m), GRID_TOP).noClip().flags(Box.WHEEL).hit(new Hit("dlist", m, null, 0));
        int[] shown = e.tableView ? e.flexiChans() : e.g5b.tiles();
        if (e.tableView) {
            for (DeskLayout.TItem t : DeskLayout.tableItems(e, m)) {
                Box b = Box.at(t.x0(), t.x1(), t.s0(), t.s1()).noClip().paint("tvItem", t);
                if (t.ch() >= 0) {
                    b.hit(new Hit("grid", t.ch(), Integer.toString(m), 0));
                }
                grid.add(b);
            }
        } else {
            int cols = DeskLayout.cols(e, m), first = DeskLayout.gridTop(e, m) * cols;
            double[] tops = DeskLayout.rowTops(e, m);
            double tw = DeskLayout.tileW(e, m);
            for (int row = 0; row + 1 < tops.length; row++) {
                for (int col = 0; col < cols; col++) {
                    int idx = first + row * cols + col;
                    if (idx >= shown.length) {
                        break;
                    }
                    int ch = shown[idx];
                    double x0 = DeskLayout.colX(e, m, col) + 0.05;
                    boolean gap = idx > 0 && col > 0 && ch < 1000 && shown[idx - 1] < 1000 && shown[idx - 1] != ch - 1;
                    grid.add(Box.at(x0, x0 + tw - DeskLayout.COL_GAP, tops[row + 1] + DeskLayout.ROW_GAP, tops[row]).noClip().paint("chTile", new int[] {ch, gap ? 1 : 0})
                            .hit(new Hit("grid", ch, Integer.toString(m), 0)));
                }
            }
        }
        root.add(grid);
        if (!e.suppressStatus) {
            double so = off(m);
            root.add(Box.at(0.3, 45.7, STRIP_S0 + so, STRIP_S1 + so - 0.4).noClip().paint("chanStrip", null));
        }
        return root;
    }
}
