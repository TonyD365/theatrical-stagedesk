package dev.tonyd365.stagedesk.desk;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/**
 * Eos gap batch 5b (kept apart from {@link DeskEngine}): multicell fixtures (a master channel and cells {@code 5.1}, {@code 5.2} ...,
 * each cell with its own intensity and colour, the master's intensity over all of them), the Augment3d display (positions and
 * orientations of the fixtures, the camera, aiming moving lights by tapping the floor) and the Magic Sheet shapes.
 */
public final class Gap5b {
    private final DeskEngine e;
    /** Magic Sheet free positions, object groups and background pictures. */
    public final SheetFree sheet;

    Gap5b(DeskEngine e) {
        this.e = e;
        this.sheet = new SheetFree(e);
    }

    private static final int NP = DeskEngine.NP;
    private static final int CH = DeskEngine.CHANNELS;

    void reset() {
        Arrays.fill(cells, 0);
        cellV.clear();
        cellSel.clear();
        Arrays.fill(cellOff, null);
        Arrays.fill(unm, 0);
        palCells.clear();
        grpCells.clear();
        flexiCells = 0;
        patchSub = 0;
        camYaw = 35;
        camPitch = 35;
        camZoom = 1;
        Arrays.fill(world, null);
        Arrays.fill(ov, null);
        sheet.reset();
    }

    // ---- Multicell ----

    public static final int MAX_CELLS = 16;
    /** The cells of each channel (0: an ordinary fixture): cell k sits at the address after cell k - 1's footprint. */
    public final int[] cells = new int[CH];
    /** Cell values by channel: [cell - 1][parameter], the last slot ({@code NP}) the cell's intensity as a percent of the master;
     * -1 = not set (the cell follows the channel). */
    private final TreeMap<Integer, float[][]> cellV = new TreeMap<>();
    /** The cells selected, as channel * 100 + cell. They count while the channel selection is the one they were chosen with. */
    private final java.util.concurrent.ConcurrentSkipListSet<Integer> cellSel = new java.util.concurrent.ConcurrentSkipListSet<>();
    private int[] cellSelFor = new int[0];
    /** The cell {@link DeskEngine#dmxAll} is writing (0: none). */
    int curCell;

    /** Parameters a cell has of its own; anything else a cell is told goes to the master. */
    public static boolean cellOwned(int q) {
        return q == DeskEngine.INT || q == DeskEngine.RED || q == DeskEngine.GREEN || q == DeskEngine.BLUE;
    }

    public int cellCount(int ch) {
        return cells[ch];
    }

    /** DMX footprint of channel ch: its type's slots, once per cell. */
    public int footprint(int ch) {
        return span(ch);
    }

    private float[][] vals(int ch, boolean make) {
        float[][] v = cellV.get(ch);
        if ((v == null || v.length != cells[ch]) && make && cells[ch] > 0) {
            float[][] n = new float[cells[ch]][NP + 1];
            for (float[] r : n) {
                Arrays.fill(r, -1);
            }
            if (v != null) {
                for (int i = 0; i < Math.min(v.length, n.length); i++) {
                    n[i] = v[i];
                }
            }
            cellV.put(ch, n);
            return n;
        }
        return v;
    }

    /** The intensity of a cell as a percent of its master (full unless set). */
    public float cellInt(int ch, int cell) {
        float[][] v = vals(ch, false);
        if (v != null && cell >= 1 && cell <= v.length && v[cell - 1][NP] >= 0) {
            return v[cell - 1][NP];
        }
        float p = play(ch, cell, 0);
        return p >= 0 ? p : 100;
    }

    /** What a cell sends for parameter q: its own value, or the channel's. */
    public float cellParam(int ch, int cell, int q) {
        float[][] v = vals(ch, false);
        if (cellOwned(q) && q != DeskEngine.INT && v != null && cell >= 1 && cell <= v.length && v[cell - 1][q] >= 0) {
            return v[cell - 1][q];
        }
        if (cellOwned(q) && q != DeskEngine.INT) {
            float p = play(ch, cell, slotOf(q));
            if (p >= 0) {
                return p;
            }
        }
        return e.paramLive(ch, q);
    }

    public void setCell(int ch, int cell, int q, float value) {
        float[][] v = vals(ch, true);
        if (v == null || cell < 1 || cell > v.length) {
            return;
        }
        v[cell - 1][q == DeskEngine.INT ? NP : q] = Math.max(0, Math.min(100, value));
    }

    /** Cell values of the channels go back to following the channel ({@code null}: all). */
    public void releaseCells(int[] chans) {
        if (chans == null) {
            cellV.clear();
            return;
        }
        for (int ch : chans) {
            cellV.remove(ch);
        }
    }

    void resetChannel(int ch) {
        cells[ch] = 0;
        cellOff[ch] = null;
        unm[ch] = 0;
        cellV.remove(ch);
    }

    /** The selected cells (1 up) of the channel selection; empty once the channel selection has moved on. */
    public List<int[]> activeCells() {
        List<int[]> r = new ArrayList<>();
        if (cellSel.isEmpty()) {
            return r;
        }
        if (!Arrays.equals(e.selection, cellSelFor)) {
            cellSel.clear();
            return r;
        }
        for (int c : cellSel) {
            if (c % 100 >= 1 && cells[c / 100] >= c % 100) {
                r.add(new int[] {c / 100, c % 100});
            }
        }
        return r;
    }

    /** "5.1 5.2" style text of the selected cells for the command line message. */
    private String cellText(List<int[]> l) {
        StringBuilder sb = new StringBuilder();
        for (int[] c : l) {
            sb.append(sb.isEmpty() ? "" : ", ").append(c[0] + 1).append('.').append(c[1]);
            if (sb.length() > 40) {
                sb.append(" ...");
                break;
            }
        }
        return sb.toString();
    }

    /**
     * A parameter set by the encoders, the keypad or a palette-less control while cells are selected: the cell's own parameters
     * (intensity, colour) go to the cells; the rest goes to the master as Eos does. True when every selected channel was handled
     * here and the normal handling has nothing left to do.
     */
    boolean setParamCells(int q, int v) {
        List<int[]> act = activeCells();
        if (act.isEmpty()) {
            return false;
        }
        boolean rest = false;
        for (int ch : e.selection) {
            boolean has = false;
            for (int[] c : act) {
                has |= c[0] == ch;
            }
            rest |= !has;
        }
        if (!cellOwned(q)) {
            return false;
        }
        for (int[] c : act) {
            if (q == DeskEngine.INT || e.fixtureOwn(c[0]).has(q)) {
                setCell(c[0], c[1], q, v);
            }
        }
        e.message = (q == DeskEngine.INT ? "Intensity" : DeskEngine.PARAMS[q]) + " " + v + "% on cell " + cellText(act);
        return !rest;
    }

    /** The colour picker with cells selected: the cells' colour. */
    boolean setColorCells(int r, int g, int b) {
        List<int[]> act = activeCells();
        if (act.isEmpty()) {
            return false;
        }
        for (int[] c : act) {
            if (e.fixtureOwn(c[0]).has(DeskEngine.RED)) {
                setCell(c[0], c[1], DeskEngine.RED, r);
                setCell(c[0], c[1], DeskEngine.GREEN, g);
                setCell(c[0], c[1], DeskEngine.BLUE, b);
            }
        }
        e.message = "Color on cell " + cellText(act);
        return true;
    }

    // ---- Multicell commands ----

    boolean command(List<String> t) {
        if (t.isEmpty()) {
            return false;
        }
        if (t.get(0).startsWith("MS") && sheet.command(t)) {
            return true;
        }
        if (t.contains("MINUSCELLS")) {
            t = minusCells(t);
            if (t.isEmpty()) {
                return true;
            }
        }
        if (t.contains("GRPCELLS")) {
            return groupCells(t);
        }
        if (t.contains("EDITMC")) {
            return editMulti(t);
        }
        if (t.contains("CONVERT")) {
            return convert(t);
        }
        if (selectGroupCells(t)) {
            return true;
        }
        int ci = t.indexOf("CELLK");
        if (ci > 0 || ci == 0 && t.size() <= 2) {
            return createCells(t, ci);
        }
        if (t.get(0).equals("POS3D") || t.get(0).equals("ORIENT") || t.contains("POS3D") || t.contains("ORIENT")) {
            return positionCommand(t);
        }
        int atx = t.indexOf("AT");
        if (hasDecimal(atx < 0 ? t : t.subList(0, atx))) {
            return cellSelect(t);
        }
        if (t.get(0).equals("AT") && t.size() >= 2) {
            List<int[]> act = activeCells();
            if (!act.isEmpty() && e.selection.length > 0) {
                return cellLevel(act, t.subList(1, t.size()));
            }
        }
        return false;
    }

    /** Minus Cells after a channel number means its master only (5 Minus Cells = 5.0). */
    private List<String> minusCells(List<String> t) {
        List<String> r = new ArrayList<>();
        for (String s : t) {
            if (s.equals("MINUSCELLS") && !r.isEmpty() && DeskEngine.isNumber(r.get(r.size() - 1)) && r.get(r.size() - 1).indexOf('.') < 0) {
                r.set(r.size() - 1, r.get(r.size() - 1) + ".0");
            } else if (!s.equals("MINUSCELLS")) {
                r.add(s);
            }
        }
        if (r.isEmpty() && e.selection.length > 0) {
            cellSel.clear();
            e.message = "Master only: Chan " + DeskEngine.channelRange(e.selection);
        }
        return r.isEmpty() ? List.of() : r;
    }

    private static boolean hasDecimal(List<String> t) {
        for (String s : t) {
            if (s.length() > 1 && Character.isDigit(s.charAt(0)) && s.indexOf('.') > 0 || s.length() > 1 && s.charAt(0) == '.') {
                return true;
            }
            if (s.length() > 1 && s.endsWith(".") && Character.isDigit(s.charAt(0))) {
                return true;
            }
        }
        return false;
    }

    /** {@code [chans] Cells n Enter}: makes the channels multicell fixtures of n cells; {@code Cells 0} or {@code Cells} alone takes the cells away. */
    private boolean createCells(List<String> t, int ci) {
        int[] sel = ci > 0 ? e.parseSelection(new ArrayList<>(t.subList(0, ci))) : e.selection;
        if (sel.length == 0) {
            throw new IllegalArgumentException("select the channels first");
        }
        int n = ci + 1 < t.size() ? (int) DeskEngine.number(t, ci + 1) : 0;
        if (n < 0 || n > MAX_CELLS) {
            throw new IllegalArgumentException("cells 0-" + MAX_CELLS);
        }
        for (int ch : sel) {
            cells[ch] = n;
            cellV.remove(ch);
            cellOff[ch] = null;
            unm[ch] = 0;
        }
        e.selection = sel;
        cellSel.clear();
        e.message = n == 0 ? "Chan " + DeskEngine.channelRange(sel) + ": no cells" : "Chan " + DeskEngine.channelRange(sel) + ": " + n + " cell" + (n == 1 ? "" : "s")
                + (e.patch[sel[0]] > 0 ? ", " + DeskEngine.addrStr(e.patch[sel[0]]) + " - " + DeskEngine.addrStr(e.patch[sel[0]] + footprint(sel[0]) - 1) : "");
        return true;
    }

    /** One item of a cell selection: channel, and the cell (-1 the whole fixture, -2 every cell: a trailing point). */
    private record Item(int ch, int cell) {
    }

    private static Item item(String s) {
        int dot = s.indexOf('.');
        try {
            if (dot < 0) {
                return new Item(Integer.parseInt(s) - 1, -1);
            }
            int ch = dot == 0 ? -1 : Integer.parseInt(s.substring(0, dot)) - 1;
            String c = s.substring(dot + 1);
            return new Item(ch, c.isEmpty() ? -2 : Integer.parseInt(c));
        } catch (NumberFormatException x) {
            throw new IllegalArgumentException("bad channel " + s);
        }
    }

    /** {@code 5.1}, {@code 5.1 Thru 5.4}, {@code 5.1 Thru 3}, {@code 1 Thru 4.1}, {@code 5.} (every cell), {@code 5.0} (the master),
     * joined with {@code +}; then optionally {@code At level}. */
    private boolean cellSelect(List<String> t) {
        int at = t.indexOf("AT");
        List<String> sel = at < 0 ? t : t.subList(0, at);
        TreeSet<Integer> out = new TreeSet<>();
        TreeSet<Integer> chans = new TreeSet<>();
        boolean cellsUsed = false;
        for (int i = 0; i < sel.size(); i++) {
            String s = sel.get(i);
            if (s.equals("PLUS") || s.equals("CHAN")) {
                continue;
            }
            if (!DeskEngine.isNumber(s)) {
                return false;
            }
            Item a = item(s);
            Item b = null;
            if (i + 2 < sel.size() + 0 && sel.get(i + 1).equals("THRU") && DeskEngine.isNumber(sel.get(i + 2))) {
                b = item(sel.get(i + 2));
                i += 2;
            }
            if (a.ch < 0) {
                a = new Item(chans.isEmpty() ? 0 : chans.last(), a.cell);
            }
            if (b == null) {
                cellsUsed |= add(out, chans, a.ch, a.ch, a.cell, a.cell);
            } else if (a.cell == -1 && b.cell == -1) {
                cellsUsed |= add(out, chans, a.ch, b.ch, -1, -1);
            } else if (a.cell == -1 && b.cell == -2) {
                cellsUsed |= add(out, chans, a.ch, b.ch, -2, -2);
            } else if (a.cell == -1 && b.cell >= 0) {
                cellsUsed |= add(out, chans, a.ch, b.ch, b.cell, b.cell);
            } else if (a.cell >= 0 && b.cell == -1) {
                cellsUsed |= add(out, chans, a.ch, a.ch, a.cell, b.ch + 1);
            } else if (a.cell >= 0 && b.cell >= 0 && a.ch == b.ch) {
                cellsUsed |= add(out, chans, a.ch, a.ch, a.cell, b.cell);
            } else if (a.cell >= 0 && b.cell == a.cell) {
                cellsUsed |= add(out, chans, a.ch, b.ch, a.cell, a.cell);
            } else if (a.cell == -2 && b.cell == -2 || a.cell == -2 && b.cell == -1) {
                cellsUsed |= add(out, chans, a.ch, b.ch, -2, -2);
            } else {
                throw new IllegalArgumentException("cells: 5.1 Thru 5.4, 5.1 Thru 3 or 1 Thru 4.1");
            }
        }
        if (chans.isEmpty()) {
            return false;
        }
        int[] cs = chans.stream().mapToInt(Integer::intValue).toArray();
        e.selection = cs;
        cellSelFor = cs.clone();
        cellSel.clear();
        if (cellsUsed) {
            cellSel.addAll(out);
        }
        List<int[]> act = activeCells();
        if (at >= 0) {
            return cellLevel(act, t.subList(at + 1, t.size()));
        }
        e.message = act.isEmpty() ? "Selected Chan " + DeskEngine.channelRange(cs) : "Selected cell " + cellText(act);
        return true;
    }

    /** Adds channels lo - hi with cells from - to (-1 whole fixture, -2 every cell, 0 the master); true when it names cells. */
    private boolean add(TreeSet<Integer> out, TreeSet<Integer> chans, int lo, int hi, int from, int to) {
        if (lo < 0 || hi >= CH || hi < lo) {
            throw new IllegalArgumentException("channel 1-" + CH);
        }
        boolean named = false;
        for (int ch = lo; ch <= hi; ch++) {
            chans.add(ch);
            if (from == -1) {
                out.add(ch * 100);
                for (int k = 1; k <= cells[ch]; k++) {
                    out.add(ch * 100 + k);
                }
                continue;
            }
            if (cells[ch] == 0) {
                throw new IllegalArgumentException("Chan " + (ch + 1) + " has no cells (Chan Cells n)");
            }
            named = true;
            int a = from == -2 ? 1 : from, b = from == -2 ? cells[ch] : to;
            if (b > cells[ch] || a < 0) {
                throw new IllegalArgumentException("Chan " + (ch + 1) + " has " + cells[ch] + " cells");
            }
            for (int k = a; k <= b; k++) {
                out.add(ch * 100 + k);
            }
        }
        return named;
    }

    /** {@code At 50}: the cells' intensity (a percent of their master); {@code At Full}. */
    private boolean cellLevel(List<int[]> act, List<String> v) {
        if (act.isEmpty()) {
            return false;
        }
        float lv;
        if (v.size() == 1 && v.get(0).equals("FULL")) {
            lv = 100;
        } else if (v.size() == 1 && DeskEngine.isNumber(v.get(0))) {
            lv = (float) DeskEngine.number(v, 0);
        } else {
            return false;
        }
        for (int[] c : act) {
            setCell(c[0], c[1], DeskEngine.INT, lv);
        }
        e.message = "Cell " + cellText(act) + " at " + Math.round(Math.max(0, Math.min(100, lv))) + "% of the master";
        return true;
    }

    // ---- Multicell in cues, palettes, groups; cell layout ----

    private static int slotOf(int q) {
        return q == DeskEngine.INT ? 0 : q == DeskEngine.RED ? 1 : q == DeskEngine.GREEN ? 2 : 3;
    }

    private static final int[] OWNED = {DeskEngine.INT, DeskEngine.RED, DeskEngine.GREEN, DeskEngine.BLUE};
    /** DMX offsets of the cells from the channel's address (null: one type's footprint apart), see {@code Edit Multicell}. */
    private final int[][] cellOff = new int[CH][];
    /** Bit k - 1 set: cell k is not mastered (its intensity is absolute, not a percent of the master). */
    private final int[] unm = new int[CH];
    /** Palette and preset cell data: "kind n" -> channel * 100 + cell -> {intensity, red, green, blue}. */
    private final TreeMap<String, TreeMap<Integer, float[]>> palCells = new TreeMap<>();
    /** Cells recorded in a group: group -> channel * 100 + cell. */
    private final TreeMap<Integer, TreeSet<Integer>> grpCells = new TreeMap<>();
    /** Flexichannel multicell mode: 0 cells and masters, 1 Cells Off (masters only), 2 Masters Off (cells only). */
    public int flexiCells;

    /** The address of cell k (1 up) of channel ch; 0 when unpatched. */
    public int cellAddr(int ch, int k) {
        if (e.patch[ch] < 1) {
            return 0;
        }
        int len = e.fixtureOwn(ch).slots().length;
        return e.patch[ch] + (cellOff[ch] != null && k <= cellOff[ch].length ? cellOff[ch][k - 1] : (k - 1) * len);
    }

    public boolean mastered(int ch, int k) {
        return (unm[ch] >> (k - 1) & 1) == 0;
    }

    private int span(int ch) {
        int len = e.fixtureOwn(ch).slots().length;
        if (cellOff[ch] == null) {
            return len * Math.max(1, cells[ch]);
        }
        int m = 0;
        for (int o : cellOff[ch]) {
            m = Math.max(m, o);
        }
        return m + len;
    }

    /** What the cues hold for a cell at the playing cue (tracked back through the list); -1 when none does. */
    private float play(int ch, int cell, int slot) {
        TreeMap<Integer, DeskEngine.Cue> cs = e.viewCues();
        int cur = e.viewCurrent();
        if (cs == null || cur < 0) {
            return -1;
        }
        for (Integer k = cs.floorKey(cur); k != null; k = cs.lowerKey(k)) {
            float[] v = cs.get(k).cells.get(ch * 100 + cell);
            if (v != null && v[slot] >= 0) {
                return v[slot];
            }
        }
        return -1;
    }

    /** Record and Update of a cue: the manual cell values go into it (later cues track them). */
    void recordCue(DeskEngine.Cue c) {
        cellV.forEach((ch, rows) -> {
            if (cells[ch] < 1) {
                return;
            }
            for (int k = 1; k <= rows.length; k++) {
                float[] r = rows[k - 1];
                float[] v = c.cells.get(ch * 100 + k);
                boolean any = false;
                for (int q : OWNED) {
                    float x = r[q == DeskEngine.INT ? NP : q];
                    if (x >= 0) {
                        if (v == null) {
                            v = new float[] {-1, -1, -1, -1};
                        }
                        v[slotOf(q)] = x;
                        any = true;
                    }
                }
                if (any) {
                    c.cells.put(ch * 100 + k, v);
                }
            }
        });
    }

    void saveCue(CompoundTag t, DeskEngine.Cue q) {
        if (q.cells.isEmpty()) {
            return;
        }
        int[] a = new int[q.cells.size() * 5];
        int i = 0;
        for (var en : q.cells.entrySet()) {
            a[i++] = en.getKey();
            for (float f : en.getValue()) {
                a[i++] = Math.round(f * 100);
            }
        }
        t.putIntArray("cells5b", a);
    }

    void loadCue(CompoundTag t, DeskEngine.Cue q) {
        int[] a = t.getIntArray("cells5b");
        for (int i = 0; i + 4 < a.length; i += 5) {
            q.cells.put(a[i], new float[] {a[i + 1] / 100F, a[i + 2] / 100F, a[i + 3] / 100F, a[i + 4] / 100F});
        }
    }

    /** A palette or preset is recorded: the manual cell values of its parameters go into it. */
    void recordPalCells(int kind, int n, boolean selective, boolean update) {
        String key = DeskEngine.PAL_KINDS[kind] + " " + n;
        TreeMap<Integer, float[]> m = selective || update ? palCells.get(key) : null;
        if (m == null) {
            m = new TreeMap<>();
        }
        boolean[] take = new boolean[4];
        for (int q : DeskEngine.PAL_PARAMS[kind]) {
            if (DeskEngine.PAL_PARAMS[kind] != null && cellOwned(q)) {
                take[slotOf(q)] = true;
            }
        }
        for (var en : cellV.entrySet()) {
            int ch = en.getKey();
            for (int k = 1; k <= en.getValue().length && cells[ch] >= k; k++) {
                float[] r = en.getValue()[k - 1];
                float[] v = m.get(ch * 100 + k);
                if (update && v == null) {
                    continue;
                }
                for (int q : OWNED) {
                    float x = r[q == DeskEngine.INT ? NP : q];
                    if (x >= 0 && take[slotOf(q)]) {
                        if (v == null) {
                            v = new float[] {-1, -1, -1, -1};
                        }
                        v[slotOf(q)] = x;
                    }
                }
                if (v != null) {
                    m.put(ch * 100 + k, v);
                }
            }
        }
        if (m.isEmpty()) {
            palCells.remove(key);
        } else {
            palCells.put(key, m);
        }
    }

    /** True while cells of ch are selected and q is a parameter the cells have: the cells take it, the master leaves it. */
    boolean skipOwned(int ch, int q) {
        if (!cellOwned(q)) {
            return false;
        }
        for (int[] c : activeCells()) {
            if (c[0] == ch) {
                return true;
            }
        }
        return false;
    }

    /** A palette is recalled: onto selected cells it sets their intensity / colour; onto whole channels it hands every cell back to the channel. */
    void recallPalCells(int kind, int n, int[] v) {
        TreeMap<Integer, float[]> m = palCells.get(DeskEngine.PAL_KINDS[kind] + " " + n);
        List<int[]> act = activeCells();
        int[] params = DeskEngine.PAL_PARAMS[kind];
        if (!act.isEmpty()) {
            for (int[] c : act) {
                float[] ent = m == null ? null : m.get(c[0] * 100 + c[1]);
                for (int q : params) {
                    if (!cellOwned(q) || q != DeskEngine.INT && !e.fixtureOwn(c[0]).has(q)) {
                        continue;
                    }
                    float x = ent != null && ent[slotOf(q)] >= 0 ? ent[slotOf(q)] : v[DeskEngine.palSlot(c[0], q)];
                    if (x >= 0) {
                        setCell(c[0], c[1], q, x);
                    }
                }
            }
            return;
        }
        for (int ch : e.selection) {
            if (cells[ch] < 1) {
                continue;
            }
            float[][] rows = vals(ch, false);
            for (int q : params) {
                if (rows != null && cellOwned(q) && v[DeskEngine.palSlot(ch, q)] >= 0) {
                    for (float[] r : rows) {
                        r[q == DeskEngine.INT ? NP : q] = -1; // the cells follow the channel again
                    }
                }
            }
            for (int k = 1; m != null && k <= cells[ch]; k++) {
                float[] ent = m.get(ch * 100 + k);
                if (ent != null) {
                    for (int q : params) {
                        if (cellOwned(q) && ent[slotOf(q)] >= 0) {
                            setCell(ch, k, q, ent[slotOf(q)]);
                        }
                    }
                }
            }
        }
    }

    /** Channels of the selected cells. */
    int[] activeCellChans() {
        return activeCells().stream().mapToInt(c -> c[0]).distinct().toArray();
    }

    /** A group is recorded: the selected cells go with it. */
    void recordGroupCells(int g) {
        List<int[]> act = activeCells();
        if (act.isEmpty()) {
            grpCells.remove(g);
            return;
        }
        TreeSet<Integer> s = new TreeSet<>();
        for (int[] c : act) {
            s.add(c[0] * 100 + c[1]);
        }
        grpCells.put(g, s);
    }

    /** {@code Group n}: selects the group, and the cells it was recorded with. */
    private boolean selectGroupCells(List<String> t) {
        if (e.groupMode || t.size() != 2 || !t.get(0).equals("GROUP") || !DeskEngine.isNumber(t.get(1))) {
            return false; // in the Group List the pick is an edit (groupListCommand), which brings the cells back itself
        }
        return restoreGroupCells((int) DeskEngine.number(t, 1));
    }

    /** The group's channels and the cells it was recorded with become the selection (false: the group has no recorded cells). */
    public boolean restoreGroupCells(int g) {
        TreeSet<Integer> s = grpCells.get(g);
        int[] chs = e.groups.get(g);
        if (s == null || chs == null) {
            return false;
        }
        e.selection = chs.clone();
        cellSelFor = e.selection;
        cellSel.clear();
        cellSel.addAll(s);
        e.message = "Group " + g + ": cells " + cellText(activeCells());
        return true;
    }

    /** {@code [chans] Group Cells}: the cells of the fixtures only, as a selection. */
    private boolean groupCells(List<String> t) {
        int i = t.indexOf("GRPCELLS");
        int[] sel = i > 0 ? e.parseSelection(new ArrayList<>(t.subList(0, i))) : e.selection;
        int n = 0;
        TreeSet<Integer> s = new TreeSet<>();
        for (int ch : sel) {
            for (int k = 1; k <= cells[ch]; k++) {
                s.add(ch * 100 + k);
                n++;
            }
        }
        if (n == 0) {
            throw new IllegalArgumentException("none of those channels has cells");
        }
        e.selection = sel;
        cellSelFor = sel;
        cellSel.clear();
        cellSel.addAll(s);
        e.message = "Cells only: " + n + " cell" + (n == 1 ? "" : "s") + " of " + DeskEngine.channelRange(sel);
        return true;
    }

    /** {@code [chans] Edit Multicell cell / offset / mastered}: the DMX offset of a cell from the channel's address and whether the master's
     * intensity is over it; {@code Edit Multicell 0} puts the standard layout back; alone it lists the layout. */
    private boolean editMulti(List<String> t) {
        int i = t.indexOf("EDITMC");
        int[] sel = i > 0 ? e.parseSelection(new ArrayList<>(t.subList(0, i))) : e.selection;
        List<Integer> a = new ArrayList<>();
        for (int j = i + 1; j < t.size(); j++) {
            if (DeskEngine.isNumber(t.get(j))) {
                a.add((int) DeskEngine.number(t, j));
            }
        }
        if (sel.length == 0) {
            throw new IllegalArgumentException("select a multicell channel first");
        }
        for (int ch : sel) {
            if (cells[ch] < 1) {
                throw new IllegalArgumentException("Chan " + (ch + 1) + " has no cells (Chan Cells n)");
            }
        }
        int len = e.fixtureOwn(sel[0]).slots().length;
        if (a.isEmpty()) {
            StringBuilder sb = new StringBuilder("Chan " + (sel[0] + 1) + ":");
            for (int k = 1; k <= cells[sel[0]]; k++) {
                int off = cellOff[sel[0]] != null && k <= cellOff[sel[0]].length ? cellOff[sel[0]][k - 1] : (k - 1) * len;
                sb.append(' ').append(k).append('@').append(off).append(mastered(sel[0], k) ? "" : " (own level)");
                if (sb.length() > 70) {
                    sb.append(" ...");
                    break;
                }
            }
            e.message = sb.toString();
            return true;
        }
        if (a.size() == 1 && a.get(0) == 0) {
            for (int ch : sel) {
                cellOff[ch] = null;
                unm[ch] = 0;
            }
            e.message = "Chan " + DeskEngine.channelRange(sel) + ": standard cell layout";
            return true;
        }
        int cell = a.get(0), off = a.size() > 1 ? a.get(1) : -1, mast = a.size() > 2 ? a.get(2) : 1;
        for (int ch : sel) {
            if (cell < 1 || cell > cells[ch]) {
                throw new IllegalArgumentException("Chan " + (ch + 1) + " has cells 1-" + cells[ch]);
            }
            if (off >= 0) {
                if (off > 511) {
                    throw new IllegalArgumentException("offset 0-511");
                }
                if (cellOff[ch] == null) {
                    cellOff[ch] = new int[cells[ch]];
                    for (int k = 0; k < cells[ch]; k++) {
                        cellOff[ch][k] = k * len;
                    }
                }
                cellOff[ch][cell - 1] = off;
            }
            unm[ch] = mast == 0 ? unm[ch] | 1 << cell - 1 : unm[ch] & ~(1 << cell - 1);
        }
        e.message = "Chan " + DeskEngine.channelRange(sel) + " cell " + cell + (off >= 0 ? " at offset " + off : "") + (mast == 0 ? ", own level" : ", mastered");
        return true;
    }

    /** {@code a Thru b Convert to Cell}: the channels become the cells of the first (each keeps its address as the cell's offset). */
    private boolean convert(List<String> t) {
        int i = t.indexOf("CONVERT");
        int[] sel = i > 0 ? e.parseSelection(new ArrayList<>(t.subList(0, i))) : e.selection;
        if (sel.length < 2 || sel.length > MAX_CELLS) {
            throw new IllegalArgumentException("select 2 - " + MAX_CELLS + " channels of the same type");
        }
        int first = sel[0];
        for (int ch : sel) {
            if (e.patch[ch] < 1 || e.type[ch] != e.type[first] || cells[ch] > 0) {
                throw new IllegalArgumentException("Chan " + (ch + 1) + " must be patched, of the same type and not multicell");
            }
            if (e.patch[ch] < e.patch[first] || e.patch[ch] - e.patch[first] > 511) {
                throw new IllegalArgumentException("the first channel must have the lowest address");
            }
        }
        int[] off = new int[sel.length];
        for (int k = 0; k < sel.length; k++) {
            off[k] = e.patch[sel[k]] - e.patch[first];
        }
        for (int k = 1; k < sel.length; k++) {
            e.resetChannelPatch(sel[k]);
        }
        cells[first] = sel.length;
        cellV.remove(first);
        cellOff[first] = off;
        unm[first] = 0;
        e.selection = new int[] {first};
        cellSel.clear();
        e.message = "Chan " + DeskEngine.channelRange(sel) + " converted: Chan " + (first + 1) + " has " + sel.length + " cells";
        return true;
    }

    /** The tiles of the Live summary: the channels, the cells of multicell fixtures after their master (as ch + 1000 * cell). */
    public int[] tiles() {
        int[] base = e.flexiChans();
        if (flexiCells == 0 && Arrays.stream(cells).allMatch(c -> c == 0) || e.tableView) {
            return base;
        }
        List<Integer> r = new ArrayList<>();
        for (int ch : base) {
            if (cells[ch] < 1) {
                r.add(ch);
                continue;
            }
            if (flexiCells != 2) {
                r.add(ch);
            }
            if (flexiCells != 1) {
                for (int k = 1; k <= cells[ch]; k++) {
                    r.add(ch + 1000 * k);
                }
            }
        }
        return r.stream().mapToInt(Integer::intValue).toArray();
    }

    /** The channel selection is a whole-channel one again. */
    public void clearCells() {
        cellSel.clear();
    }

    /** A tile of a cell was tapped: that cell is selected (with its channel). */
    public void touchCell(int ch, int cell) {
        e.selection = new int[] {ch};
        cellSelFor = e.selection;
        cellSel.clear();
        cellSel.add(ch * 100 + cell);
        e.message = "Chan " + (ch + 1) + "." + cell;
    }

    public boolean cellSelected(int ch, int cell) {
        return activeCells().stream().anyMatch(c -> c[0] == ch && c[1] == cell);
    }

    /** The value shown on a cell's tile: its level (percent of the master's output) and colour 0xRRGGBB, or -1 without colour. */
    public int[] cellShow(int ch, int cell) {
        int lv = Math.round(e.output(ch) * (mastered(ch, cell) ? 1 : 0) * cellInt(ch, cell) / 100F + (mastered(ch, cell) ? 0 : cellInt(ch, cell)));
        int col = -1;
        if (e.fixtureOwn(ch).has(DeskEngine.RED)) {
            col = Math.round(cellParam(ch, cell, DeskEngine.RED) * 2.55F) << 16 | Math.round(cellParam(ch, cell, DeskEngine.GREEN) * 2.55F) << 8 | Math.round(cellParam(ch, cell, DeskEngine.BLUE) * 2.55F);
        }
        return new int[] {lv, col};
    }

    // ---- Save / load ----

    void save(CompoundTag tag) {
        CompoundTag g = new CompoundTag();
        List<Integer> cs = new ArrayList<>();
        for (int i = 0; i < CH; i++) {
            if (cells[i] > 0) {
                cs.add(i);
                cs.add(cells[i]);
            }
        }
        g.putIntArray("cells", cs.stream().mapToInt(Integer::intValue).toArray());
        CompoundTag cv = new CompoundTag();
        cellV.forEach((ch, rows) -> {
            if (cells[ch] > 0) {
                float[] flat = new float[rows.length * (NP + 1)];
                for (int i = 0; i < rows.length; i++) {
                    System.arraycopy(rows[i], 0, flat, i * (NP + 1), NP + 1);
                }
                CompoundTag c = new CompoundTag();
                ListTag l = new ListTag();
                for (float f : flat) {
                    l.add(net.minecraft.nbt.FloatTag.valueOf(f));
                }
                c.put("v", l);
                cv.put(Integer.toString(ch), c);
            }
        });
        g.put("cellV", cv);
        g.putInt("camYaw", Math.round(camYaw));
        g.putInt("camPitch", Math.round(camPitch));
        g.putInt("camZoom", Math.round(camZoom * 100));
        g.putInt("patchSub", patchSub);
        g.putInt("flexiCells", flexiCells);
        List<Integer> lay = new ArrayList<>();
        for (int i = 0; i < CH; i++) {
            if (cells[i] > 0 && (cellOff[i] != null || unm[i] != 0)) {
                lay.add(i);
                lay.add(unm[i]);
                lay.add(cellOff[i] == null ? -1 : cellOff[i].length);
                if (cellOff[i] != null) {
                    for (int o : cellOff[i]) {
                        lay.add(o);
                    }
                }
            }
        }
        g.putIntArray("layout", lay.stream().mapToInt(Integer::intValue).toArray());
        CompoundTag pc = new CompoundTag();
        palCells.forEach((k, m) -> {
            int[] a = new int[m.size() * 5];
            int i = 0;
            for (var en : m.entrySet()) {
                a[i++] = en.getKey();
                for (float f : en.getValue()) {
                    a[i++] = Math.round(f * 100);
                }
            }
            pc.putIntArray(k, a);
        });
        g.put("palCells", pc);
        CompoundTag gc = new CompoundTag();
        grpCells.forEach((k, m) -> gc.putIntArray(Integer.toString(k), m.stream().mapToInt(Integer::intValue).toArray()));
        g.put("grpCells", gc);
        saveAug(g);
        sheet.save(g);
        tag.put("gap5b", g);
    }

    void load(CompoundTag tag) {
        reset();
        if (!tag.contains("gap5b")) {
            return;
        }
        CompoundTag g = tag.getCompound("gap5b");
        int[] cs = g.getIntArray("cells");
        for (int i = 0; i + 1 < cs.length; i += 2) {
            if (cs[i] >= 0 && cs[i] < CH) {
                cells[cs[i]] = Math.max(0, Math.min(MAX_CELLS, cs[i + 1]));
            }
        }
        CompoundTag cv = g.getCompound("cellV");
        for (String k : cv.getAllKeys()) {
            int ch = Integer.parseInt(k);
            ListTag l = cv.getCompound(k).getList("v", 5);
            if (ch >= 0 && ch < CH && cells[ch] > 0 && l.size() == cells[ch] * (NP + 1)) {
                float[][] rows = vals(ch, true);
                for (int i = 0; i < l.size(); i++) {
                    rows[i / (NP + 1)][i % (NP + 1)] = l.getFloat(i);
                }
            }
        }
        camYaw = g.contains("camYaw") ? g.getInt("camYaw") : 35;
        camPitch = g.contains("camPitch") ? g.getInt("camPitch") : 35;
        camZoom = g.contains("camZoom") ? g.getInt("camZoom") / 100F : 1;
        patchSub = g.getInt("patchSub");
        flexiCells = g.getInt("flexiCells");
        int[] lay = g.getIntArray("layout");
        for (int i = 0; i + 2 < lay.length; ) {
            int ch = lay[i], n = lay[i + 2];
            if (ch >= 0 && ch < CH) {
                unm[ch] = lay[i + 1];
                if (n >= 0 && i + 3 + n <= lay.length) {
                    cellOff[ch] = Arrays.copyOfRange(lay, i + 3, i + 3 + n);
                }
            }
            i += 3 + Math.max(0, n);
        }
        CompoundTag pc = g.getCompound("palCells");
        for (String k : pc.getAllKeys()) {
            int[] a = pc.getIntArray(k);
            TreeMap<Integer, float[]> m = new TreeMap<>();
            for (int i = 0; i + 4 < a.length; i += 5) {
                m.put(a[i], new float[] {a[i + 1] / 100F, a[i + 2] / 100F, a[i + 3] / 100F, a[i + 4] / 100F});
            }
            palCells.put(k, m);
        }
        CompoundTag gc = g.getCompound("grpCells");
        for (String k : gc.getAllKeys()) {
            TreeSet<Integer> ts = new TreeSet<>();
            for (int v : gc.getIntArray(k)) {
                ts.add(v);
            }
            grpCells.put(Integer.parseInt(k), ts);
        }
        loadAug(g);
        sheet.load(g);
    }

    // ---- Keys ----

    public boolean key(String k) {
        if (k.equals("FLEXICELLS") || k.equals("MASTERSOFF")) {
            int to = k.equals("FLEXICELLS") ? 1 : 2;
            flexiCells = flexiCells == to ? 0 : to;
            e.message = "Flexi: " + (flexiCells == 0 ? "cells and masters" : flexiCells == 1 ? "Cells Off (masters only)" : "Masters Off (cells only)");
            return true;
        }
        return a3dKey(k);
    }

    // ---- Augment3d ----

    /** Where the fixtures hang, as the world has them: x, y, z (blocks from the desk) and the yaw they face; null where unknown. */
    public final float[][] world = new float[CH][];
    /** Places and orientations set by hand (Patch Augment3d): x, y, z, yaw, pitch, roll; null follows the world. */
    public final float[][] ov = new float[CH][];
    /** The camera of the Augment3d display: orbit angle and height angle in degrees, zoom factor. The Patch sub-tab shown (0 Patch, 1 Augment3d). */
    public float camYaw = 35, camPitch = 35, camZoom = 1;
    public int patchSub;
    /** The floor of the stage, a block under the desk's centre. */
    public static final float FLOOR = -0.5F;

    /** The server tells where a fixture is; true when that is news. */
    public boolean setWorld(int ch, float x, float y, float z, float yaw) {
        float[] w = world[ch];
        if (w != null && w[0] == x && w[1] == y && w[2] == z && w[3] == yaw) {
            return false;
        }
        world[ch] = new float[] {x, y, z, yaw};
        return true;
    }

    /** The place of channel ch (x, y, z, yaw, pitch, roll): set by hand, else from the world, null if neither. */
    public float[] pos(int ch) {
        if (ov[ch] != null) {
            return ov[ch];
        }
        return world[ch] == null ? null : new float[] {world[ch][0], world[ch][1], world[ch][2], world[ch][3], 0, 0};
    }

    /** Channels the Augment3d display shows: those with a place and (if patched) all of them. */
    public List<Integer> placed() {
        List<Integer> l = new ArrayList<>();
        for (int ch = 0; ch < CH; ch++) {
            if (pos(ch) != null) {
                l.add(ch);
            }
        }
        return l;
    }

    /** {@code [chans] Position x / y / z} (blocks from the desk, Minus for negative) and {@code [chans] Orientation yaw / pitch / roll}
     * (degrees); either alone puts the channels back to the world's values. */
    private boolean positionCommand(List<String> t) {
        int pi = Math.max(t.indexOf("POS3D"), t.indexOf("ORIENT"));
        boolean orient = t.indexOf("ORIENT") == pi;
        int[] sel = pi > 0 ? e.parseSelection(new ArrayList<>(t.subList(0, pi))) : e.selection;
        if (sel.length == 0) {
            throw new IllegalArgumentException("select the channels first");
        }
        List<Double> v = new ArrayList<>();
        boolean neg = false;
        for (String s : t.subList(pi + 1, t.size())) {
            if (s.equals("MINUS")) {
                neg = true;
            } else if (s.equals("SLASH")) {
                neg = false;
            } else if (DeskEngine.isNumber(s)) {
                v.add((neg ? -1 : 1) * Double.parseDouble(s));
                neg = false;
            } else {
                throw new IllegalArgumentException("Position x / y / z or Orientation yaw / pitch / roll");
            }
        }
        if (v.size() > 3) {
            throw new IllegalArgumentException("three values");
        }
        for (double d : v) {
            if (Math.abs(d) > (orient ? 360 : 512)) {
                throw new IllegalArgumentException(orient ? "degrees -360 to 360" : "blocks -512 to 512");
            }
        }
        e.selection = sel;
        for (int ch : sel) {
            if (v.isEmpty()) {
                if (orient && ov[ch] != null) {
                    ov[ch][3] = world[ch] == null ? 0 : world[ch][3];
                    ov[ch][4] = ov[ch][5] = 0;
                } else if (!orient) {
                    ov[ch] = null;
                }
                continue;
            }
            float[] o = ov[ch] != null ? ov[ch] : world[ch] != null ? new float[] {world[ch][0], world[ch][1], world[ch][2], world[ch][3], 0, 0} : new float[6];
            for (int i = 0; i < v.size(); i++) {
                o[(orient ? 3 : 0) + i] = v.get(i).floatValue();
            }
            ov[ch] = o;
        }
        e.message = (orient ? "Orientation" : "Position") + (v.isEmpty() ? " back to the world: " : " set: ") + "Chan " + DeskEngine.channelRange(sel);
        return true;
    }

    boolean a3dKey(String k) {
        if (k.equals("PATCHSUB")) {
            patchSub = 1 - patchSub;
            e.message = patchSub == 1 ? "Patch: Augment3d (position and orientation of each channel)" : "Patch";
            return true;
        }
        return false;
    }

    /** The view's buttons: 0 / 1 orbit left and right, 2 / 3 look down and level, 4 / 5 zoom in and out, 6 the first view. */
    public void camera(int code) {
        switch (code) {
            case 0 -> camYaw = (camYaw + 345) % 360;
            case 1 -> camYaw = (camYaw + 15) % 360;
            case 2 -> camPitch = Math.min(90, camPitch + 10);
            case 3 -> camPitch = Math.max(0, camPitch - 10);
            case 4 -> camZoom = Math.min(8, camZoom * 1.25F);
            case 5 -> camZoom = Math.max(0.25F, camZoom / 1.25F);
            default -> {
                camYaw = 35;
                camPitch = 35;
                camZoom = 1;
            }
        }
    }

    /** What the camera looks at (the middle of the placed fixtures and the desk) and how far it has to reach: x, y, z, radius. */
    public double[] focus() {
        double x0 = 0, x1 = 0, y0 = FLOOR, y1 = 0, z0 = 0, z1 = 0;
        for (int ch = 0; ch < CH; ch++) {
            float[] p = pos(ch);
            if (p != null) {
                x0 = Math.min(x0, p[0]);
                x1 = Math.max(x1, p[0]);
                y0 = Math.min(y0, p[1]);
                y1 = Math.max(y1, p[1]);
                z0 = Math.min(z0, p[2]);
                z1 = Math.max(z1, p[2]);
            }
        }
        double r = Math.max(4, Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0)) / 2);
        return new double[] {(x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2, r};
    }

    /** A point of the stage (blocks from the desk) on the view {@code vp} (x0, x1, s0, s1): x, s and the depth (larger = further). */
    public double[] project(double x, double y, double z, double[] vp, double[] fc) {
        double dx = x - fc[0], dy = y - fc[1], dz = z - fc[2];
        double th = Math.toRadians(camYaw), ph = Math.toRadians(camPitch);
        double a = dx * Math.cos(th) + dz * Math.sin(th), b = -dx * Math.sin(th) + dz * Math.cos(th);
        double up = dy * Math.cos(ph) + b * Math.sin(ph), depth = b * Math.cos(ph) - dy * Math.sin(ph);
        double k = Math.max(0.35, 1 / (1 + depth * 0.03));
        double scale = camZoom * Math.min((vp[1] - vp[0]) / (2 * fc[3]), (vp[3] - vp[2]) / (2 * fc[3])) * 0.85;
        return new double[] {(vp[0] + vp[1]) / 2 + a * scale * k, (vp[2] + vp[3]) / 2 + up * scale * k, depth};
    }

    /** Where a fixture's beam goes: the unit vector from its pan and tilt (percent; null = as now) and the yaw it faces. */
    /** Fixture frame to world: yaw about up, then pitch (positive nose down), then roll about the beam axis. */
    private static double[] rot(float[] p, double x, double y, double z, boolean inverse) {
        double ya = Math.toRadians(p == null ? 0 : p[3]), pi = Math.toRadians(p == null || p.length < 5 ? 0 : p[4]), ro = Math.toRadians(p == null || p.length < 6 ? 0 : p[5]);
        double t;
        if (!inverse) {
            t = x * Math.cos(ro) - y * Math.sin(ro);
            y = x * Math.sin(ro) + y * Math.cos(ro);
            x = t;
            t = y * Math.cos(pi) - z * Math.sin(pi);
            z = y * Math.sin(pi) + z * Math.cos(pi);
            y = t;
            t = x * Math.cos(ya) - z * Math.sin(ya);
            z = x * Math.sin(ya) + z * Math.cos(ya);
            x = t;
        } else {
            t = x * Math.cos(ya) + z * Math.sin(ya);
            z = -x * Math.sin(ya) + z * Math.cos(ya);
            x = t;
            t = y * Math.cos(pi) + z * Math.sin(pi);
            z = -y * Math.sin(pi) + z * Math.cos(pi);
            y = t;
            t = x * Math.cos(ro) + y * Math.sin(ro);
            y = -x * Math.sin(ro) + y * Math.cos(ro);
            x = t;
        }
        return new double[] {x, y, z};
    }

    /** The fixture's own up axis in the world (it leans with pitch and roll). */
    public static double[] bodyUp(float[] p) {
        return rot(p, 0, 1, 0, false);
    }

    /** The world direction of the beam at pan / tilt degrees for a fixture placed with yaw, pitch and roll. */
    public static double[] worldDir(float[] p, double panDeg, double tiltDeg) {
        double w = Math.toRadians(panDeg), tl = Math.toRadians(tiltDeg);
        return rot(p, -Math.sin(w) * Math.cos(tl), -Math.sin(tl), Math.cos(w) * Math.cos(tl), false);
    }

    /** Pan and tilt (degrees) that point a fixture placed with p along the world vector d. */
    public static double[] localAngles(float[] p, double dx, double dy, double dz) {
        double[] l = rot(p, dx, dy, dz, true);
        return new double[] {Math.toDegrees(Math.atan2(-l[0], l[2])), Math.toDegrees(Math.atan2(-l[1], Math.sqrt(l[0] * l[0] + l[2] * l[2])))};
    }

    public double[] beam(int ch, float pan, float tilt) {
        float[] p = pos(ch);
        double yaw = p == null ? 0 : p[3];
        var ft = e.fixture(ch);
        double pd = 0, td = 45;
        if (ft.has(DeskEngine.PAN)) {
            double[] r = e.unitRange(ch, DeskEngine.PAN);
            pd = r[0] + (r[1] - r[0]) * pan / 100;
        }
        if (ft.has(DeskEngine.TILT)) {
            double[] r = e.unitRange(ch, DeskEngine.TILT);
            td = r[0] + (r[1] - r[0]) * tilt / 100;
        } else {
            td = 90;
        }
        return worldDir(p, pd, td);
    }

    /** Where the beam of channel ch meets the floor (blocks from the desk), or null when it points up. */
    public double[] floorHit(int ch, double[] dir) {
        float[] p = pos(ch);
        if (p == null || dir[1] > -0.02) {
            return null;
        }
        double t = (FLOOR - p[1]) / dir[1];
        return new double[] {p[0] + dir[0] * t, FLOOR, p[2] + dir[2] * t};
    }

    /** What a tap at (x, s) of the view lands on: a fixture (index = channel) or a place on the floor (index x * 10, value z * 10). */
    public DeskLayout.Hit a3dHit(double x, double s, double[] vp, int flags) {
        double[] fc = focus();
        int best = -1;
        double bd = 0.9 * 0.9;
        for (int ch : placed()) {
            float[] p = pos(ch);
            double[] q = project(p[0], p[1], p[2], vp, fc);
            double d = (q[0] - x) * (q[0] - x) + (q[1] - s) * (q[1] - s);
            if (d < bd) {
                bd = d;
                best = ch;
            }
        }
        if (best >= 0) {
            return new DeskLayout.Hit("a3dsel", best, null, 0, flags);
        }
        // the floor: the grid point nearest to the tap
        double r = fc[3] * 1.4, step = Math.max(0.25, r / 40), bx = 0, bz = 0, bdist = 1e9;
        for (double gx = -r + fc[0]; gx <= r + fc[0]; gx += step) {
            for (double gz = -r + fc[2]; gz <= r + fc[2]; gz += step) {
                double[] q = project(gx, FLOOR, gz, vp, fc);
                double d = (q[0] - x) * (q[0] - x) + (q[1] - s) * (q[1] - s);
                if (d < bdist) {
                    bdist = d;
                    bx = gx;
                    bz = gz;
                }
            }
        }
        if (bdist > 1.5 * 1.5) {
            return new DeskLayout.Hit("none", 0, null, 0, flags);
        }
        return new DeskLayout.Hit("a3dfloor", (int) Math.round(bx * 10), null, Math.round(bz * 10), flags);
    }

    /** Taps a fixture: the channel is selected (a second tap takes it out). */
    public void a3dSelect(int ch) {
        e.touchChannel(ch);
    }

    /** The floor was tapped or dragged: the selected moving lights turn to look at that place (staged while Staging is on). */
    public void aimFloor(double x, double z) {
        int[] sel = e.selection.clone();
        int n = 0;
        try {
            for (int ch : sel) {
                float[] p = pos(ch);
                var ft = e.fixture(ch);
                if (p == null || !ft.has(DeskEngine.PAN) || !ft.has(DeskEngine.TILT)) {
                    continue;
                }
                double[] a = localAngles(p, x - p[0], FLOOR - p[1], z - p[2]);
                double[] pr = e.unitRange(ch, DeskEngine.PAN), tr = e.unitRange(ch, DeskEngine.TILT);
                double pd = a[0];
                if (pd < pr[0]) {
                    pd += 360;
                } else if (pd > pr[1]) {
                    pd -= 360;
                }
                if (pd < pr[0] || pd > pr[1] || a[1] < tr[0] || a[1] > tr[1]) {
                    continue; // out of reach: it stays
                }
                e.selection = new int[] {ch};
                e.setParam(DeskEngine.PAN, (int) Math.round((pd - pr[0]) / (pr[1] - pr[0]) * 100));
                e.setParam(DeskEngine.TILT, (int) Math.round((a[1] - tr[0]) / (tr[1] - tr[0]) * 100));
                n++;
            }
        } finally {
            e.selection = sel;
        }
        e.message = n == 0 ? "Select moving lights first (their beam must reach that place)" : "Focus: " + n + " ch at " + Math.round(x * 10) / 10.0 + " / " + Math.round(z * 10) / 10.0;
    }

    private void saveAug(CompoundTag g) {
        List<Integer> w = new ArrayList<>(), o = new ArrayList<>();
        for (int ch = 0; ch < CH; ch++) {
            if (world[ch] != null) {
                w.add(ch);
                for (float f : world[ch]) {
                    w.add(Math.round(f * 100));
                }
            }
            if (ov[ch] != null) {
                o.add(ch);
                for (float f : ov[ch]) {
                    o.add(Math.round(f * 100));
                }
            }
        }
        g.putIntArray("world", w.stream().mapToInt(Integer::intValue).toArray());
        g.putIntArray("ov", o.stream().mapToInt(Integer::intValue).toArray());
    }

    private void loadAug(CompoundTag g) {
        int[] w = g.getIntArray("world"), o = g.getIntArray("ov");
        for (int i = 0; i + 4 < w.length; i += 5) {
            if (w[i] >= 0 && w[i] < CH) {
                world[w[i]] = new float[] {w[i + 1] / 100F, w[i + 2] / 100F, w[i + 3] / 100F, w[i + 4] / 100F};
            }
        }
        for (int i = 0; i + 6 < o.length; i += 7) {
            if (o[i] >= 0 && o[i] < CH) {
                ov[o[i]] = new float[] {o[i + 1] / 100F, o[i + 2] / 100F, o[i + 3] / 100F, o[i + 4] / 100F, o[i + 5] / 100F, o[i + 6] / 100F};
            }
        }
    }
}
