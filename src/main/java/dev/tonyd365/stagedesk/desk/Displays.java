package dev.tonyd365.stagedesk.desk;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;

/**
 * The two monitors' tabs. Every display has a fixed tab number (as listed in the Displays browser);
 * each monitor has its own open tabs, the active one, and a scroll offset for list displays.
 * The browser opens with the "+" at the end of a monitor's tab bar.
 */
public final class Displays {

    /** A display: its tab number, name, browser column (0-1 displays, 2 controls), and whether it works yet. */
    public record Def(int tab, String name, int column, boolean works) {
    }

    public static final int CHANNELS = 1, PSD = 2, VKEY = 7, PATCH = 12, SUBS = 15, CUES = 16, GROUPS = 17,
            FADERS = 28, ABOUT = 29, HISTORY = 30, OUTPUT = 37, IP = 22, FP = 23, CP = 24, BP = 25, PRESETS = 26, EFFECTS = 13, FXSTATUS = 6, PARK = 20, SNAPSHOTS = 19,
            MACROS = 18, DIRECT = 4, INUSE = 32, FILE = -42, COLOR = 27, CURVES = 21, SHEET = 3, VIEW3D = 38, PIXMAPS = 9, PIXPREVIEW = 10,
            SHOWCTRL = 11, DIAG = 99, MANUAL = 100, ENCMAPS = 40, FADERCFG = 36, FADERLIST = 35, PATHS = 33, CUSTOMDS = 39, SHEETLIST = 14,
            LAMP = 31, FXCHANS = 8, MLCTRL = 5, FOCUSPTS = 43, TRACKABLES = 44;

    /** The palette kind (index in DeskEngine.PAL_KINDS) a display lists, or -1. */
    public static int paletteKind(int tab) {
        return switch (tab) {
            case IP -> 0;
            case FP -> 1;
            case CP -> 2;
            case BP -> 3;
            case PRESETS -> 4;
            default -> -1;
        };
    }
    /** Pseudo-tab: the Displays browser. */
    public static final int BROWSER = 0;

    public static final List<Def> ALL = List.of(
        new Def(38, "Augment3d", 0, true), new Def(BP, "Beam Palettes", 0, true), new Def(CHANNELS, "Channels (Table)", 0, true),
        new Def(INUSE, "Channels In Use", 0, true), new Def(CP, "Color Palettes", 0, true), new Def(33, "Color Path", 0, true),
        new Def(CUES, "Cue List", 0, true), new Def(CURVES, "Curves", 0, true), new Def(39, "Custom Direct Select", 0, true),
        new Def(99, "Diagnostics", 0, true), new Def(FXCHANS, "Effect Channels", 0, true), new Def(EFFECTS, "Effects", 0, true),
        new Def(40, "Encoder Mapping", 0, true), new Def(35, "Fader List Display", 0, true), new Def(FP, "Focus Palettes", 0, true),
        new Def(GROUPS, "Groups", 1, true), new Def(IP, "Intensity Palettes", 1, true), new Def(MACROS, "Macros", 1, true),
        new Def(SHEET, "Magic Sheet", 1, true), new Def(14, "Magic Sheet List", 1, true), new Def(100, "User Manual", 1, true),
        new Def(PARK, "Park", 1, true), new Def(PATCH, "Patch", 1, true), new Def(9, "Pixel Maps", 1, true),
        new Def(PRESETS, "Presets", 1, true), new Def(PSD, "Playback Status Display", 1, true), new Def(OUTPUT, "sACN Output Viewer", 1, true),
        new Def(11, "Show Control", 1, true), new Def(SNAPSHOTS, "Snapshots", 1, true), new Def(SUBS, "Submaster List", 1, true),
        new Def(ABOUT, "About", 2, true), new Def(COLOR, "Color Picker", 2, true), new Def(HISTORY, "Command History", 2, true),
        new Def(DIRECT, "Direct Selects", 2, true), new Def(FXSTATUS, "Effect Status", 2, true), new Def(36, "Fader Configuration", 2, true),
        new Def(FADERS, "Virtual Faders", 2, true), new Def(31, "Lamp Controls", 2, true), new Def(5, "ML Controls", 2, true),
        new Def(10, "Pixel Preview", 2, true), new Def(VKEY, "Virtual Keyboard", 2, true),
        new Def(FOCUSPTS, "Focus Points", 0, true), new Def(TRACKABLES, "Trackables", 2, true));

    /** A second (third ...) instance of a display is stored as tab + 1000 * (instance - 1): Tab 1.2 = 1001. */
    public static int base(int raw) {
        return raw % 1000;
    }

    public static int instance(int raw) {
        return raw / 1000 + 1;
    }

    /** Displays that may have more instances (Eos: Live/Blind, PSD, Magic Sheet, Effect Channels, Park). */
    public static boolean multi(int tab) {
        return tab == CHANNELS || tab == PSD || tab == SHEET || tab == FXCHANS || tab == PARK;
    }

    /** The tab number as Eos writes it: "1", "1.2". */
    public static String number(int raw) {
        return base(raw) + (instance(raw) > 1 ? "." + instance(raw) : "");
    }

    public static Def def(int tab) {
        tab = base(tab);
        if (tab == FILE) {
            return new Def(FILE, "Browser", 2, true);
        }
        for (Def d : ALL) {
            if (d.tab() == tab) {
                return d;
            }
        }
        return new Def(tab, tab == BROWSER ? "Browser" : "Tab " + tab, 0, tab == BROWSER);
    }

    /** Short tab-bar name. */
    public static String tabName(int tab) {
        return switch (base(tab)) {
            case CHANNELS -> "Live Table";
            case BROWSER -> "Displays";
            default -> def(tab).name();
        };
    }

    /** The tab-bar text after the number: Tab 1 follows the live/blind mode and the view format. */
    public static String tabLabel(DeskEngine e, int tab) {
        if (base(tab) == CHANNELS) {
            String view = e.blind ? (e.format ? "Spreadsheet" : e.tableView ? "Table" : "Summary") : e.tableView ? "Table" : "Summary";
            return (e.blind ? "Blind " : "Live ") + view;
        }
        return tabName(tab);
    }

    public static final int MONITORS = 2, MAX_TABS = 6;
    public final List<List<Integer>> tabs = new ArrayList<>();
    public final int[] active = new int[MONITORS];
    public final int[] scroll = new int[MONITORS];
    /** The monitor whose front tab has focus (Eos: one focused tab, gold, across all monitors; keys act on it). */
    public int focus;

    public Displays() {
        tabs.add(new ArrayList<>(List.of(CHANNELS)));
        tabs.add(new ArrayList<>(List.of(PSD)));
    }

    public int current(int m) {
        return base(rawCurrent(m));
    }

    /** The Browser (Eos: a window in the CIA, opened with [Displays] {Browser}); it covers the front tab of monitor 2 while open. */
    public boolean cia;
    /** Quick Access pop-ups (Eos: the wand, the beams and the camera at the top of a monitor): a display shown over the front tab of
     * that monitor until the icon is pressed again or a tab is picked (0 none). */
    public final int[] pop = new int[MONITORS];
    /** Home (Eos: the Workspace Layout Menu): the part shown (0 Displays and Controls, 1 Layout Options, 2 Single Monitor Snapshots,
     * 3 Workspaces), the Single Monitor Snapshots, the workspace in use and what the other workspaces hold. */
    public int home;
    public static final String[] HOME_PARTS = {"Display and Control Icons", "Layout Options", "Single Monitor Snapshots", "Workspaces"};
    public static final int WORKSPACES = 4;

    /** A Single Monitor Snapshot: the tabs of one monitor. */
    public record MonSnap(String name, int[] tabs, int active) {
    }

    public final List<MonSnap> monSnaps = new ArrayList<>();
    public int workspace;
    /** The tabs of the workspaces that are not in use: per workspace tabs of monitor 1, monitor 2 and the two active tabs (null: untouched). */
    private final int[][][] wsSaved = new int[WORKSPACES][][];

    private int[] ints(List<Integer> l) {
        return l.stream().mapToInt(Integer::intValue).toArray();
    }

    /** Layout Options > Close All Tabs In This Workspace: only Tab 1 and 2 stay. */
    public void closeAllTabs() {
        for (int m = 0; m < MONITORS; m++) {
            tabs.get(m).removeIf(Displays::closable);
            active[m] = 0;
            scroll[m] = 0;
            pop[m] = 0;
        }
        cia = false;
    }

    /** Layout Options > Reset This Workspace: the start-up layout, Live Table on monitor 1 and the PSD on monitor 2. */
    public void resetWorkspace() {
        for (int m = 0; m < MONITORS; m++) {
            tabs.get(m).clear();
            tabs.get(m).add(m == 0 ? CHANNELS : PSD);
            active[m] = 0;
            scroll[m] = 0;
            pop[m] = 0;
            locked[m] = false;
            zoom.clear();
        }
        newTabsMon = -1;
        cia = false;
        focus = 0;
        clearFrames();
    }

    /** Layout Options > Reset ALL Monitors & Workspaces. */
    public void resetAll() {
        resetWorkspace();
        java.util.Arrays.fill(wsSaved, null);
        workspace = 0;
    }

    /** Layout Options > Monitor Mapping: the two monitors swap their tabs. */
    public void swapMonitors() {
        List<Integer> a = new ArrayList<>(tabs.get(0));
        tabs.get(0).clear();
        tabs.get(0).addAll(tabs.get(1));
        tabs.get(1).clear();
        tabs.get(1).addAll(a);
        int t = active[0];
        active[0] = active[1];
        active[1] = t;
        int l = layout[0];
        layout[0] = layout[1];
        layout[1] = l;
        l = fsel[0];
        fsel[0] = fsel[1];
        fsel[1] = l;
        java.util.Collections.swap(rects, 0, 1);
        Frame[] fr = frames[0];
        frames[0] = frames[1];
        frames[1] = fr;
        cia = false;
        pop[0] = pop[1] = 0;
    }

    /** Switches to workspace {@code i}: the tabs of this one are kept and the other's come back (a new one starts as the start-up layout). */
    public void switchWorkspace(int i) {
        if (i == workspace || i < 0 || i >= WORKSPACES) {
            return;
        }
        wsSaved[workspace] = new int[][] {ints(tabs.get(0)), ints(tabs.get(1)), {active[0], active[1]}};
        int[][] to = wsSaved[i];
        workspace = i;
        if (to == null) {
            resetWorkspace();
            return;
        }
        for (int m = 0; m < MONITORS; m++) {
            tabs.get(m).clear();
            for (int x : to[m]) {
                tabs.get(m).add(x);
            }
            if (tabs.get(m).isEmpty()) {
                tabs.get(m).add(m == 0 ? CHANNELS : PSD);
            }
            active[m] = Math.max(0, Math.min(to[2][m], tabs.get(m).size() - 1));
            scroll[m] = 0;
            pop[m] = 0;
        }
        cia = false;
    }

    public boolean workspaceUsed(int i) {
        return i == workspace || wsSaved[i] != null;
    }

    /** Records the tabs of monitor m as a Single Monitor Snapshot. */
    /** Loads the monitors of a snapshot: mask 1 monitor 1 only, 2 monitor 2 only, 3 both (the other monitor keeps its tabs). */
    public void loadMonitors(net.minecraft.nbt.CompoundTag st, int mask) {
        if (mask == 3) {
            load(st.copy());
            return;
        }
        int keep = mask == 1 ? 1 : 0;
        List<Integer> kt = new ArrayList<>(tabs.get(keep));
        int ka = active[keep];
        load(st.copy());
        tabs.get(keep).clear();
        tabs.get(keep).addAll(kt);
        active[keep] = Math.max(0, Math.min(ka, kt.size() - 1));
    }

    public void recordMonSnap(int m) {
        monSnaps.add(new MonSnap("Snapshot " + (monSnaps.size() + 1), ints(tabs.get(m)), active[m]));
    }

    /** Puts a Single Monitor Snapshot on monitor m. */
    public void applyMonSnap(int m, int i) {
        if (i < 0 || i >= monSnaps.size()) {
            return;
        }
        MonSnap s = monSnaps.get(i);
        tabs.get(m).clear();
        for (int x : s.tabs()) {
            tabs.get(m).add(x);
        }
        if (tabs.get(m).isEmpty()) {
            tabs.get(m).add(m == 0 ? CHANNELS : PSD);
        }
        active[m] = Math.max(0, Math.min(s.active(), tabs.get(m).size() - 1));
        scroll[m] = 0;
        pop[m] = 0;
        if (m == 1) {
            cia = false;
        }
        focus = m;
    }

    /** The first column the Magic Sheet shows on each monitor (zoomed in, it shows part of its width). */
    public final int[] panX = new int[MONITORS];
    public static final int[] QUICK = {SHEET, MLCTRL, SNAPSHOTS};

    public void togglePop(int m, int i) {
        int tab = QUICK[i];
        pop[m] = pop[m] == tab ? 0 : tab;
        if (pop[m] != 0) {
            if (m == 1) {
                cia = false;
            }
            focus = m;
        }
    }

    public void openCia() {
        cia = true;
        focus = 1;
    }

    /** The front tab of monitor m with its instance (Tab 1.2 = 1001). */
    public int rawCurrent(int m) {
        if (cia && m == 1) {
            return FILE;
        }
        if (pop[m] != 0) {
            return pop[m];
        }
        List<Integer> t = tabs.get(m);
        return t.isEmpty() ? BROWSER : t.get(Math.min(active[m], t.size() - 1));
    }

    public boolean showing(int tab) {
        for (int m = 0; m < MONITORS; m++) {
            if (current(m) == tab) {
                return true;
            }
            for (int f = 0; f < frameCount(m); f++) {
                if (f != fsel[m] && base(frameTab(m, f)) == tab) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Opens {@code tab} on monitor m (or brings it forward if it is already open there). */
    public void open(int m, int tab) {
        pop[m] = 0;
        if (m == 1) {
            cia = false;
        }
        List<Integer> t = tabs.get(m);
        t.remove(Integer.valueOf(BROWSER));
        int i = t.indexOf(tab);
        if (i < 0) {
            if (t.size() >= MAX_TABS) {
                t.remove(0);
            }
            t.add(tab);
            i = t.size() - 1;
        }
        active[m] = i;
        scroll[m] = 0;
        focus = m;
    }

    public void select(int m, int i) {
        pop[m] = 0;
        if (m == 1) {
            cia = false;
        }
        if (i < tabs.get(m).size()) {
            active[m] = i;
            scroll[m] = 0;
            focus = m;
        }
    }

    /** [Tab] alone: focus moves to the next open tab, in tab-number order across the monitors. */
    public void nextFocus() {
        List<int[]> all = new ArrayList<>();
        for (int m = 0; m < MONITORS; m++) {
            for (int i = 0; i < tabs.get(m).size(); i++) {
                all.add(new int[] {tabs.get(m).get(i), m, i});
            }
        }
        if (all.isEmpty()) {
            return;
        }
        all.sort((a, b) -> a[0] != b[0] ? a[0] - b[0] : a[1] - b[1]);
        int cur = 0;
        for (int k = 0; k < all.size(); k++) {
            if (all.get(k)[1] == focus && all.get(k)[2] == Math.min(active[focus], tabs.get(focus).size() - 1)) {
                cur = k;
            }
        }
        int[] n = all.get((cur + 1) % all.size());
        active[n[1]] = n[2];
        focus = n[1];
    }

    /** [Shift]&[Tab]: closes every tab on monitor m but Tab 1 / 2 (a locked monitor keeps its tabs). */
    public void clearTabs(int m) {
        if (locked[m]) {
            return;
        }
        tabs.get(m).removeIf(Displays::closable);
        active[m] = Math.max(0, Math.min(active[m], tabs.get(m).size() - 1));
    }

    public void close(int m, int i) {
        List<Integer> t = tabs.get(m);
        if (i < t.size()) {
            t.remove(i);
            active[m] = Math.max(0, Math.min(active[m], t.size() - 1));
        }
    }

    /** Toggles a display: closes it where it is showing, else opens it on monitor 0. */
    public void toggle(int tab) {
        for (int m = 0; m < MONITORS; m++) {
            if (current(m) == tab) {
                close(m, active[m]);
                return;
            }
        }
        open(0, tab);
    }

    /** Tab tools: Lock Frame (no new tabs open on that monitor unless picked in the browser), Open New Tabs In This Frame. */
    public final boolean[] locked = new boolean[MONITORS];
    public int newTabsMon = -1;
    /** Tab tools Zoom: per monitor and tab (m * 1000 + tab), -2 (out) .. +2 (in). */
    public final java.util.Map<Integer, Integer> zoom = new java.util.HashMap<>();

    /** Setup > Popup Nav Lock: a pop-up Magic Sheet keeps the normal zoom and scroll. */
    public boolean navLock = true;

    public int zoomOf(int m) {
        if (pop[m] == SHEET && navLock) {
            return 0;
        }
        return zoom.getOrDefault(m * 1000 + current(m), 0);
    }

    /** Opens a display the console decides where (a key, a command): on the Open New Tabs In This Frame monitor if set,
     * and not on a locked monitor where the display is not open yet. */
    public void openAuto(int preferred, int tab) {
        int m = newTabsMon >= 0 ? newTabsMon : preferred;
        if (newTabsMon >= 0 && newTabsFrame < frameCount(m) && newTabsFrame != fsel[m]) {
            focusFrame(m, newTabsFrame);
        }
        if (locked[m] && !tabs.get(m).contains(tab)) {
            int o = 1 - m;
            if (locked[o] && !tabs.get(o).contains(tab)) {
                return;
            }
            m = o;
        }
        open(m, tab);
    }


    // ---- Frames (Eos: the workspace is split into frames, each with its own tabs; Lock Frame, Open New Tabs In This Frame) ----

    public static final String[] LAYOUTS = {"1 Frame", "2 Columns", "2 Rows", "4 Frames", "3 Columns", "1 + 2 Frames", "9 Frames", "16 Frames"};
    public static final int MAX_FRAMES = 16;

    /** The frames of a preset layout as fractions of the area: x0, x1 from the left, y0, y1 from the top. */
    private static List<double[]> preset(int l) {
        List<double[]> r = new ArrayList<>();
        switch (l) {
            case 1 -> {
                r.add(new double[] {0, .5, 0, 1});
                r.add(new double[] {.5, 1, 0, 1});
            }
            case 2 -> {
                r.add(new double[] {0, 1, 0, .5});
                r.add(new double[] {0, 1, .5, 1});
            }
            case 3, 6, 7 -> {
                int n = l == 3 ? 2 : l == 6 ? 3 : 4;
                for (int y = 0; y < n; y++) {
                    for (int x = 0; x < n; x++) {
                        r.add(new double[] {(double) x / n, (double) (x + 1) / n, (double) y / n, (double) (y + 1) / n});
                    }
                }
            }
            case 4 -> {
                for (int x = 0; x < 3; x++) {
                    r.add(new double[] {x / 3., (x + 1) / 3., 0, 1});
                }
            }
            case 5 -> {
                r.add(new double[] {0, .5, 0, 1});
                r.add(new double[] {.5, 1, 0, .5});
                r.add(new double[] {.5, 1, .5, 1});
            }
            default -> r.add(new double[] {0, 1, 0, 1});
        }
        return r;
    }

    /** The tabs of a frame that is not in focus (the focused frame's live in {@link #tabs}, {@link #active}, {@link #scroll}, {@link #locked}). */
    public static final class Frame {
        public final List<Integer> tabs = new ArrayList<>();
        public int active, scroll;
        public boolean locked;
    }

    /** The frame layout of each monitor (index in {@link #LAYOUTS}, -1 once frames were split, merged or resized), the frame in focus and the data of the others. */
    public final int[] layout = new int[MONITORS];
    private final List<List<double[]>> rects = new ArrayList<>();

    {
        for (int m = 0; m < MONITORS; m++) {
            rects.add(preset(0));
        }
    }

    public String layoutName(int m) {
        return layout[m] >= 0 ? LAYOUTS[layout[m]] : frameCount(m) + " Frames (own layout)";
    }
    public final int[] fsel = new int[MONITORS];
    private final Frame[][] frames = new Frame[MONITORS][MAX_FRAMES];
    /** Open New Tabs In This Frame: the frame of monitor {@link #newTabsMon}. */
    public int newTabsFrame;

    public int frameCount(int m) {
        return rects.get(m).size();
    }

    /** Frame f of monitor m as fractions of the content area: x0, x1 from the left, y0, y1 from the top. */
    public double[] frameRect(int m, int f) {
        return rects.get(m).get(Math.max(0, Math.min(frameCount(m) - 1, f)));
    }

    /** The frame under (fx, fy), fractions of the content area from the left and from the top. */
    public int frameAt(int m, double fx, double fy) {
        for (int f = 0; f < frameCount(m); f++) {
            double[] r = frameRect(m, f);
            if (fx >= r[0] && fx < r[1] && fy >= r[2] && fy < r[3]) {
                return f;
            }
        }
        return Math.max(0, frameCount(m) - 1);
    }

    private void store(int m) {
        Frame fr = frames[m][fsel[m]];
        if (fr == null) {
            fr = new Frame();
            frames[m][fsel[m]] = fr;
        }
        fr.tabs.clear();
        fr.tabs.addAll(tabs.get(m));
        fr.active = active[m];
        fr.scroll = scroll[m];
        fr.locked = locked[m];
    }

    private void fetch(int m, int f) {
        Frame fr = frames[m][f];
        fsel[m] = f;
        tabs.get(m).clear();
        if (fr == null || fr.tabs.isEmpty()) {
            tabs.get(m).add(BROWSER);
            active[m] = 0;
            scroll[m] = 0;
            locked[m] = false;
            return;
        }
        tabs.get(m).addAll(fr.tabs);
        active[m] = Math.max(0, Math.min(fr.active, fr.tabs.size() - 1));
        scroll[m] = fr.scroll;
        locked[m] = fr.locked;
    }

    /** Puts frame f of monitor m in focus (a tap in it, or the tab tools): the monitor's tab bar is then that frame's. */
    public void focusFrame(int m, int f) {
        if (f < 0 || f >= frameCount(m)) {
            return;
        }
        if (f != fsel[m]) {
            store(m);
            fetch(m, f);
        }
        pop[m] = 0;
        focus = m;
    }

    /** Runs {@code r} with frame f's tabs in place of the focused frame's (drawing only: the drawing of every frame uses the tab code of the monitor). */
    public void peek(int m, int f, Runnable r) {
        if (f == fsel[m]) {
            r.run();
            return;
        }
        int keep = fsel[m], keepPop = pop[m];
        store(m);
        fetch(m, f);
        pop[m] = 0;
        try {
            r.run();
        } finally {
            store(m);
            fetch(m, keep);
            pop[m] = keepPop;
        }
    }

    /** The tab frame f of monitor m shows. */
    public int frameTab(int m, int f) {
        if (f == fsel[m]) {
            return rawCurrent(m);
        }
        Frame fr = frames[m][f];
        return fr == null || fr.tabs.isEmpty() ? BROWSER : fr.tabs.get(Math.max(0, Math.min(fr.active, fr.tabs.size() - 1)));
    }

    /** Splits (or joins) the frames of monitor m. Joining keeps the tabs of the frames that go in the first frame. */
    public void setLayout(int m, int l) {
        l = Math.max(0, Math.min(LAYOUTS.length - 1, l));
        int old = frameCount(m);
        store(m);
        layout[m] = l;
        rects.set(m, preset(l));
        int n = frameCount(m);
        int f = fsel[m];
        if (n < old) {
            Frame first = frames[m][0];
            for (int i = n; i < old; i++) {
                Frame fr = frames[m][i];
                if (fr != null && first != null) {
                    for (int t : fr.tabs) {
                        if (t != BROWSER && !first.tabs.contains(t) && first.tabs.size() < MAX_TABS) {
                            first.tabs.add(t);
                        }
                    }
                }
                frames[m][i] = null;
            }
            if (f >= n) {
                f = 0;
            }
            if (newTabsFrame >= n) {
                newTabsFrame = 0;
            }
        }
        for (int i = old; i < n; i++) {
            Frame fr = new Frame();
            fr.tabs.add(BROWSER);
            frames[m][i] = fr;
        }
        fetch(m, f);
    }

    public void cycleLayout(int m) {
        setLayout(m, (Math.max(0, layout[m]) + 1) % LAYOUTS.length);
    }

    private static boolean same(double a, double b) {
        return Math.abs(a - b) < 1e-4;
    }

    /** Split tool: the focused frame becomes two (side by side, or one above the other); the new frame shows the Displays browser. */
    public boolean splitFrame(int m, boolean columns) {
        int n = frameCount(m);
        if (n >= MAX_FRAMES) {
            return false;
        }
        store(m);
        int f = fsel[m];
        double[] r = rects.get(m).get(f);
        double[] a, b;
        if (columns) {
            double mid = (r[0] + r[1]) / 2;
            a = new double[] {r[0], mid, r[2], r[3]};
            b = new double[] {mid, r[1], r[2], r[3]};
        } else {
            double mid = (r[2] + r[3]) / 2;
            a = new double[] {r[0], r[1], r[2], mid};
            b = new double[] {r[0], r[1], mid, r[3]};
        }
        rects.get(m).set(f, a);
        rects.get(m).add(b);
        Frame fr = new Frame();
        fr.tabs.add(BROWSER);
        frames[m][n] = fr;
        layout[m] = -1;
        fetch(m, f);
        return true;
    }

    /** Merge tool: the focused frame and a neighbour that shares a whole edge with it become one (the tabs of both stay). */
    public boolean mergeFrame(int m) {
        store(m);
        int f = fsel[m];
        double[] r = rects.get(m).get(f);
        int g = -1;
        for (int i = 0; i < frameCount(m) && g < 0; i++) {
            double[] o = rects.get(m).get(i);
            boolean row = same(o[2], r[2]) && same(o[3], r[3]) && (same(o[0], r[1]) || same(o[1], r[0]));
            boolean col = same(o[0], r[0]) && same(o[1], r[1]) && (same(o[2], r[3]) || same(o[3], r[2]));
            if (i != f && (row || col)) {
                g = i;
            }
        }
        if (g < 0) {
            return false;
        }
        int keep = Math.min(f, g), gone = Math.max(f, g);
        double[] a = rects.get(m).get(keep), b = rects.get(m).get(gone);
        rects.get(m).set(keep, new double[] {Math.min(a[0], b[0]), Math.max(a[1], b[1]), Math.min(a[2], b[2]), Math.max(a[3], b[3])});
        Frame fk = frames[m][keep], fg = frames[m][gone];
        if (fk != null && fg != null) {
            for (int t : fg.tabs) {
                if (t != BROWSER && !fk.tabs.contains(t) && fk.tabs.size() < MAX_TABS) {
                    fk.tabs.add(t);
                }
            }
        }
        int n = frameCount(m);
        for (int i = gone; i < n - 1; i++) {
            frames[m][i] = frames[m][i + 1];
        }
        frames[m][n - 1] = null;
        rects.get(m).remove(gone);
        int nf = fsel[m] == gone ? keep : fsel[m] > gone ? fsel[m] - 1 : fsel[m];
        newTabsFrame = newTabsFrame == gone ? keep : newTabsFrame > gone ? newTabsFrame - 1 : newTabsFrame;
        layout[m] = -1;
        fetch(m, nf);
        return true;
    }

    /** Resize tool: moves an edge of the focused frame (dir 0 left, 1 right, 2 top, 3 bottom) by delta of the area; every frame on that edge moves with it. */
    public boolean resizeFrame(int m, int dir, double delta) {
        double[] r = rects.get(m).get(fsel[m]);
        double edge = r[dir];
        if (dir == 0 && same(edge, 0) || dir == 1 && same(edge, 1) || dir == 2 && same(edge, 0) || dir == 3 && same(edge, 1)) {
            return false; // the edge of the area
        }
        int lo = dir < 2 ? 0 : 2, hi = lo + 1;
        List<double[]> moved = new ArrayList<>();
        for (double[] o : rects.get(m)) {
            if (same(o[lo], edge) || same(o[hi], edge)) {
                moved.add(o);
            }
        }
        for (double[] o : moved) {
            double nl = same(o[lo], edge) ? o[lo] + delta : o[lo], nh = same(o[hi], edge) ? o[hi] + delta : o[hi];
            if (nh - nl < 0.1) {
                return false;
            }
        }
        for (double[] o : moved) {
            if (same(o[lo], edge)) {
                o[lo] += delta;
            } else {
                o[hi] += delta;
            }
        }
        layout[m] = -1;
        return true;
    }

    private void clearFrames() {
        java.util.Arrays.fill(layout, 0);
        for (int m = 0; m < MONITORS; m++) {
            rects.set(m, preset(0));
        }
        java.util.Arrays.fill(fsel, 0);
        for (Frame[] fr : frames) {
            java.util.Arrays.fill(fr, null);
        }
        newTabsFrame = 0;
    }

    private void saveFrames(CompoundTag tag) {
        if (java.util.Arrays.stream(layout).allMatch(x -> x == 0)) {
            return;
        }
        tag.putIntArray("frLayout", layout);
        for (int m = 0; m < MONITORS; m++) {
            if (layout[m] < 0) {
                int[] a = new int[frameCount(m) * 4];
                for (int f = 0; f < frameCount(m); f++) {
                    for (int k = 0; k < 4; k++) {
                        a[f * 4 + k] = (int) Math.round(rects.get(m).get(f)[k] * 100000);
                    }
                }
                tag.putIntArray("frRects" + m, a);
            }
        }
        tag.putIntArray("frSel", fsel);
        tag.putInt("frNewTabs", newTabsFrame);
        for (int m = 0; m < MONITORS; m++) {
            for (int f = 0; f < frameCount(m); f++) {
                Frame fr = frames[m][f];
                if (f != fsel[m] && fr != null) {
                    CompoundTag c = new CompoundTag();
                    c.putIntArray("tabs", fr.tabs.stream().mapToInt(Integer::intValue).toArray());
                    c.putInt("active", fr.active);
                    c.putInt("scroll", fr.scroll);
                    c.putBoolean("locked", fr.locked);
                    tag.put("frame" + m + "_" + f, c);
                }
            }
        }
    }

    private void loadFrames(CompoundTag tag) {
        clearFrames();
        int[] l = tag.getIntArray("frLayout"), s = tag.getIntArray("frSel");
        for (int m = 0; m < MONITORS && m < l.length; m++) {
            layout[m] = Math.max(-1, Math.min(LAYOUTS.length - 1, l[m]));
            int[] ra = tag.getIntArray("frRects" + m);
            if (layout[m] < 0 && ra.length >= 4 && ra.length <= MAX_FRAMES * 4 && ra.length % 4 == 0) {
                List<double[]> rl = new ArrayList<>();
                for (int i = 0; i < ra.length; i += 4) {
                    rl.add(new double[] {ra[i] / 100000., ra[i + 1] / 100000., ra[i + 2] / 100000., ra[i + 3] / 100000.});
                }
                rects.set(m, rl);
            } else {
                layout[m] = Math.max(0, layout[m]);
                rects.set(m, preset(layout[m]));
            }
            fsel[m] = m < s.length ? Math.max(0, Math.min(frameCount(m) - 1, s[m])) : 0;
            for (int f = 0; f < frameCount(m); f++) {
                if (f != fsel[m] && tag.contains("frame" + m + "_" + f)) {
                    CompoundTag c = tag.getCompound("frame" + m + "_" + f);
                    Frame fr = new Frame();
                    for (int t : c.getIntArray("tabs")) {
                        fr.tabs.add(t);
                    }
                    fr.active = c.getInt("active");
                    fr.scroll = c.getInt("scroll");
                    fr.locked = c.getBoolean("locked");
                    frames[m][f] = fr;
                }
            }
        }
        newTabsFrame = tag.getInt("frNewTabs");
    }

    /** Tabs 1 (Live / Blind) and 2 (PSD) cannot be closed on Eos. */
    public static boolean closable(int tab) {
        return tab != CHANNELS && tab != PSD;
    }

    public void save(CompoundTag tag) {
        for (int m = 0; m < MONITORS; m++) {
            tag.putIntArray("tabs" + m, tabs.get(m).stream().mapToInt(Integer::intValue).toArray());
        }
        tag.putIntArray("tabActive", active);
        tag.putIntArray("tabScroll", scroll);
        tag.putByteArray("tabLocked", new byte[] {(byte) (locked[0] ? 1 : 0), (byte) (locked[1] ? 1 : 0)});
        tag.putInt("newTabsMon", newTabsMon);
        tag.putInt("tabFocus", focus);
        tag.putBoolean("tabCia", cia);
        tag.putIntArray("tabPop", pop);
        tag.putIntArray("tabPanX", panX);
        tag.putInt("home", home);
        tag.putInt("workspace", workspace);
        CompoundTag ms = new CompoundTag();
        for (int i = 0; i < monSnaps.size(); i++) {
            CompoundTag c = new CompoundTag();
            c.putString("name", monSnaps.get(i).name());
            c.putIntArray("tabs", monSnaps.get(i).tabs());
            c.putInt("active", monSnaps.get(i).active());
            ms.put(Integer.toString(i), c);
        }
        tag.put("monSnaps", ms);
        CompoundTag ws = new CompoundTag();
        for (int i = 0; i < WORKSPACES; i++) {
            if (wsSaved[i] != null) {
                CompoundTag c = new CompoundTag();
                c.putIntArray("t0", wsSaved[i][0]);
                c.putIntArray("t1", wsSaved[i][1]);
                c.putIntArray("a", wsSaved[i][2]);
                ws.put(Integer.toString(i), c);
            }
        }
        tag.put("workspaces", ws);
        int[] z = new int[zoom.size() * 2];
        int i = 0;
        for (var en : zoom.entrySet()) {
            z[i++] = en.getKey();
            z[i++] = en.getValue();
        }
        tag.putIntArray("tabZoom", z);
        saveFrames(tag);
    }

    public void load(CompoundTag tag) {
        if (!tag.contains("tabs0")) {
            return;
        }
        for (int m = 0; m < MONITORS; m++) {
            List<Integer> t = tabs.get(m);
            t.clear();
            for (int x : tag.getIntArray("tabs" + m)) {
                if (x != 41 && x != 42) { // Video Stream and File went into the CIA browser
                    t.add(x);
                }
            }
            if (t.isEmpty()) {
                t.add(m == 0 ? CHANNELS : PSD);
            }
        }
        System.arraycopy(tag.getIntArray("tabActive"), 0, active, 0, Math.min(MONITORS, tag.getIntArray("tabActive").length));
        System.arraycopy(tag.getIntArray("tabScroll"), 0, scroll, 0, Math.min(MONITORS, tag.getIntArray("tabScroll").length));
        byte[] lk = tag.getByteArray("tabLocked");
        for (int m = 0; m < MONITORS; m++) {
            locked[m] = m < lk.length && lk[m] != 0;
        }
        newTabsMon = tag.contains("newTabsMon") ? tag.getInt("newTabsMon") : -1;
        focus = Math.max(0, Math.min(MONITORS - 1, tag.getInt("tabFocus")));
        cia = tag.getBoolean("tabCia");
        java.util.Arrays.fill(pop, 0);
        java.util.Arrays.fill(panX, 0);
        home = Math.max(0, Math.min(HOME_PARTS.length - 1, tag.getInt("home")));
        workspace = Math.max(0, Math.min(WORKSPACES - 1, tag.getInt("workspace")));
        monSnaps.clear();
        CompoundTag ms = tag.getCompound("monSnaps");
        for (int i = 0; ms.contains(Integer.toString(i)); i++) {
            CompoundTag c = ms.getCompound(Integer.toString(i));
            monSnaps.add(new MonSnap(c.getString("name"), c.getIntArray("tabs"), c.getInt("active")));
        }
        java.util.Arrays.fill(wsSaved, null);
        CompoundTag ws = tag.getCompound("workspaces");
        for (int i = 0; i < WORKSPACES; i++) {
            if (ws.contains(Integer.toString(i))) {
                CompoundTag c = ws.getCompound(Integer.toString(i));
                wsSaved[i] = new int[][] {c.getIntArray("t0"), c.getIntArray("t1"), c.getIntArray("a").length == 2 ? c.getIntArray("a") : new int[2]};
            }
        }
        int[] px = tag.getIntArray("tabPanX");
        System.arraycopy(px, 0, panX, 0, Math.min(MONITORS, px.length));
        int[] pp = tag.getIntArray("tabPop");
        System.arraycopy(pp, 0, pop, 0, Math.min(MONITORS, pp.length));
        zoom.clear();
        int[] z = tag.getIntArray("tabZoom");
        for (int i = 0; i + 1 < z.length; i += 2) {
            zoom.put(z[i], z[i + 1]);
        }
        loadFrames(tag);
    }
}
