package dev.tonyd365.stagedesk.desk;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentSkipListMap;
import net.minecraft.nbt.CompoundTag;

/**
 * Magic Sheet layout beyond the cell grid (kept apart from {@link DeskEngine}): objects and channels at free positions
 * (in tenths of a cell), object groups that move together, and the background picture of a sheet (by file name, from
 * config/stagedesk/magicsheets). The data is kept per sheet number; an entry only counts while the object it was made for is
 * still at its anchor cell.
 */
public final class SheetFree {
    private final DeskEngine e;

    SheetFree(DeskEngine e) {
        this.e = e;
    }

    /** An object's extras: its object key (to tell it is still the same one), free position (tenths of a cell from the sheet's top left, -1 none) and group. */
    private static final class Entry {
        String obj;
        int x = -1, y = -1, group;
    }

    private final ConcurrentSkipListMap<Integer, ConcurrentSkipListMap<Integer, Entry>> objs = new ConcurrentSkipListMap<>();
    /** Channels at a free position: sheet -> channel -> {x, y} in tenths of a cell. */
    private final ConcurrentSkipListMap<Integer, ConcurrentSkipListMap<Integer, int[]>> chans = new ConcurrentSkipListMap<>();
    private final ConcurrentSkipListMap<Integer, String> bg = new ConcurrentSkipListMap<>();

    void reset() {
        objs.clear();
        chans.clear();
        bg.clear();
    }

    /** The extras of the current sheet's objects (only the commands change them; the drawing and the web page only read). */
    private ConcurrentSkipListMap<Integer, Entry> mine(boolean make) {
        ConcurrentSkipListMap<Integer, Entry> m = objs.get(e.msCur);
        if (m == null && make) {
            m = new ConcurrentSkipListMap<>();
            objs.put(e.msCur, m);
        }
        if (m != null && make) {
            m.entrySet().removeIf(en -> !en.getValue().obj.equals(e.msObj.get(en.getKey())) || en.getValue().x < 0 && en.getValue().group == 0);
        }
        return m;
    }

    private Entry entryNow(int anchor) {
        ConcurrentSkipListMap<Integer, Entry> m = objs.get(e.msCur);
        Entry en = m == null ? null : m.get(anchor);
        return en != null && en.obj.equals(e.msObj.get(anchor)) ? en : null;
    }

    private Entry entry(int anchor, boolean make) {
        if (!make) {
            return entryNow(anchor);
        }
        ConcurrentSkipListMap<Integer, Entry> m = mine(true);
        Entry en = m == null ? null : m.get(anchor);
        if (en == null && make && e.msObj.containsKey(anchor)) {
            en = new Entry();
            en.obj = e.msObj.get(anchor);
            m.put(anchor, en);
        }
        return en;
    }

    /** The free position (cells, x then y) of the object anchored at a cell; null on the grid. */
    public float[] pos(int anchor) {
        Entry en = entry(anchor, false);
        return en == null || en.x < 0 ? null : new float[] {en.x / 10F, en.y / 10F};
    }

    /** The anchors of the objects of the current sheet that are off the grid. */
    public List<Integer> freeObjects() {
        List<Integer> r = new ArrayList<>();
        ConcurrentSkipListMap<Integer, Entry> m = objs.get(e.msCur);
        if (m != null) {
            for (Integer k : new ArrayList<>(m.keySet())) {
                Entry v = entryNow(k);
                if (v != null && v.x >= 0) {
                    r.add(k);
                }
            }
        }
        return r;
    }

    public int group(int anchor) {
        Entry en = entry(anchor, false);
        return en == null ? 0 : en.group;
    }

    /** Channels at a free position on the current sheet. */
    public ConcurrentSkipListMap<Integer, int[]> freeChannels() {
        ConcurrentSkipListMap<Integer, int[]> m = chans.get(e.msCur), r = new ConcurrentSkipListMap<>();
        if (m != null) {
            for (var en : new ArrayList<>(m.entrySet())) {
                if (e.sheetCell[en.getKey()] >= 0) {
                    r.put(en.getKey(), en.getValue());
                }
            }
        }
        return r;
    }

    public String bg() {
        return bg.get(e.msCur);
    }

    /** A cell whose object or channel is drawn elsewhere (free): the grid cell shows nothing. */
    public boolean hidden(int cell) {
        if (e.msObj.containsKey(cell) && pos(cell) != null) {
            return true;
        }
        int ch = DeskEngine.inCell(e.sheetCell, cell);
        return ch >= 0 && chans.getOrDefault(e.msCur, new ConcurrentSkipListMap<>()).containsKey(ch);
    }

    /** The object or channel at a cell goes with the cell again (it was moved, deleted or replaced). */
    void forget(int anchor) {
        ConcurrentSkipListMap<Integer, Entry> m = objs.get(e.msCur);
        if (m != null) {
            m.remove(anchor);
        }
    }

    /** An object was put down on another cell: its entry and its group's other members come along. */
    void moved(int from, int to) {
        ConcurrentSkipListMap<Integer, Entry> m = objs.get(e.msCur);
        Entry en = m == null ? null : m.get(from);
        if (en == null) {
            return;
        }
        m.remove(from);
        en.x = -1;
        en.y = -1;
        en.obj = e.msObj.get(to);
        m.put(to, en);
        if (en.group == 0) {
            return;
        }
        int cols = DeskLayout.SHEET_COLS;
        int dr = to / cols - from / cols, dc = to % cols - from % cols;
        List<Integer> others = new ArrayList<>();
        for (var o : new ArrayList<>(m.entrySet())) {
            if (o.getKey() != to && o.getValue().group == en.group && o.getValue().obj.equals(e.msObj.get(o.getKey()))) {
                others.add(o.getKey());
            }
        }
        for (int a : others) {
            int nc = a % cols + dc, nr = a / cols + dr, t = nr * cols + nc;
            Entry oe = m.get(a);
            if (nc < 0 || nc >= cols || t < 0 || t >= DeskLayout.SHEET_CELLS || e.msObj.containsKey(t)) {
                continue;
            }
            e.msObj.put(t, e.msObj.remove(a));
            int[] st = e.msStyle.remove(a);
            if (st != null) {
                e.msStyle.put(t, st);
            }
            m.remove(a);
            oe.x = oe.y = -1;
            m.put(t, oe);
        }
    }

    private static int tenths(List<String> t, int i) {
        return (int) Math.round(Double.parseDouble(t.get(i)) * 10);
    }

    /** {@code Obj Position x / y}, {@code Obj Group n}, {@code Background n}. */
    boolean command(List<String> t) {
        if (t.isEmpty()) {
            return false;
        }
        if (t.get(0).equals("MSPOS")) {
            return position(t);
        }
        if (t.get(0).equals("MSGRP")) {
            return group(t);
        }
        if (t.get(0).equals("MSBG")) {
            return background(t);
        }
        return false;
    }

    private boolean position(List<String> t) {
        boolean obj = e.msPick >= 0 && e.msObj.containsKey(e.msPick);
        if (!e.layoutEdit || !obj && e.selection.length == 0) {
            throw new IllegalArgumentException("in edit mode, pick up an object (or select a channel) first");
        }
        int rows = (DeskLayout.SHEET_CELLS + DeskLayout.SHEET_COLS - 1) / DeskLayout.SHEET_COLS;
        int cols = DeskLayout.SHEET_COLS;
        if (t.size() == 1) {
            // back on the grid: the nearest cell
            if (obj) {
                Entry en = entry(e.msPick, false);
                if (en != null && en.x >= 0) {
                    int c = Math.min(cols - 1, Math.round(en.x / 10F)), r = Math.min(rows - 1, Math.round(en.y / 10F)), cell = r * cols + c;
                    int[] st = e.msStyle.get(e.msPick);
                    if (cell == e.msPick || e.msFree(cell, st == null ? 1 : st[0], st == null ? 1 : st[1], e.msPick)) {
                        e.msObj.put(cell, e.msObj.remove(e.msPick));
                        if (st != null) {
                            e.msStyle.put(cell, e.msStyle.remove(e.msPick));
                        }
                        ConcurrentSkipListMap<Integer, Entry> m = mine(false);
                        Entry x = m.remove(e.msPick);
                        x.x = x.y = -1;
                        x.obj = e.msObj.get(cell);
                        m.put(cell, x);
                        e.msPick = cell;
                        e.message = "Back on the grid";
                        return true;
                    }
                    throw new IllegalArgumentException("that cell is taken");
                }
            } else {
                ConcurrentSkipListMap<Integer, int[]> cm = chans.get(e.msCur);
                if (cm != null) {
                    for (int ch : e.selection) {
                        cm.remove(ch);
                    }
                }
            }
            e.message = "On the grid";
            return true;
        }
        if (t.size() != 4 || !t.get(2).equals("SLASH") || !DeskEngine.isNumber(t.get(1)) || !DeskEngine.isNumber(t.get(3))) {
            throw new IllegalArgumentException("Obj Position x / y (cells from the top left, 0.1 steps)");
        }
        int x = tenths(t, 1), y = tenths(t, 3);
        if (x < 0 || x > (cols - 1) * 10 || y < 0 || y > (rows - 1) * 10) {
            throw new IllegalArgumentException("x 0 - " + (cols - 1) + ", y 0 - " + (rows - 1));
        }
        if (!obj) {
            ConcurrentSkipListMap<Integer, int[]> cm = chans.computeIfAbsent(e.msCur, k -> new ConcurrentSkipListMap<>());
            for (int ch : e.selection) {
                if (e.sheetCell[ch] < 0) {
                    throw new IllegalArgumentException("Chan " + (ch + 1) + " is not on this sheet");
                }
                cm.put(ch, new int[] {x, y});
            }
            e.message = "Chan " + DeskEngine.channelRange(e.selection) + " at " + x / 10.0 + " / " + y / 10.0;
            return true;
        }
        Entry en = entry(e.msPick, true);
        int dx = x - (en.x >= 0 ? en.x : e.msPick % cols * 10), dy = y - (en.y >= 0 ? en.y : e.msPick / cols * 10);
        en.x = x;
        en.y = y;
        int n = 1;
        if (en.group != 0) {
            // the group moves by the same amount
            for (var o : new ArrayList<>(mine(true).entrySet())) {
                Entry oe = o.getValue();
                if (oe != en && oe.group == en.group) {
                    int ox = (oe.x >= 0 ? oe.x : o.getKey() % cols * 10) + dx, oy = (oe.y >= 0 ? oe.y : o.getKey() / cols * 10) + dy;
                    oe.x = Math.max(0, Math.min((cols - 1) * 10, ox));
                    oe.y = Math.max(0, Math.min((rows - 1) * 10, oy));
                    n++;
                }
            }
        }
        e.message = e.msName(e.msObj.get(e.msPick)) + (n > 1 ? " and its group (" + n + ")" : "") + " at " + x / 10.0 + " / " + y / 10.0;
        return true;
    }

    private boolean group(List<String> t) {
        if (e.msPick < 0 || !e.msObj.containsKey(e.msPick)) {
            throw new IllegalArgumentException("pick up an object first (edit mode)");
        }
        int g = t.size() > 1 && DeskEngine.isNumber(t.get(1)) ? (int) DeskEngine.number(t, 1) : 0;
        if (g < 0 || g > 99) {
            throw new IllegalArgumentException("Obj Group 1 - 99 (0 or alone takes it out)");
        }
        Entry en = entry(e.msPick, g != 0);
        if (en == null) {
            e.message = "Not in a group";
            return true;
        }
        en.group = g;
        if (g == 0 && en.x < 0) {
            mine(false);
        }
        e.message = g == 0 ? e.msName(e.msObj.get(e.msPick)) + " is out of its group" : e.msName(e.msObj.get(e.msPick)) + " is in object group " + g + " (moves with the others of it)";
        return true;
    }

    public static java.nio.file.Path picDir() {
        if (picDirOverride != null) {
            return picDirOverride;
        }
        try {
            return dev.architectury.platform.Platform.getConfigFolder().resolve("stagedesk").resolve("magicsheets");
        } catch (Throwable x) {
            return java.nio.file.Path.of("config", "stagedesk", "magicsheets");
        }
    }

    /** Test hook: another folder. */
    static java.nio.file.Path picDirOverride;

    /** The pictures in the folder, by name. */
    public static List<String> pictures() {
        List<String> r = new ArrayList<>();
        java.nio.file.Path d = picDir();
        try (var s = java.nio.file.Files.list(d)) {
            s.map(p -> p.getFileName().toString()).filter(n -> n.toLowerCase().endsWith(".png")).sorted().forEach(r::add);
        } catch (java.io.IOException | RuntimeException x) {
            // no folder: no pictures
        }
        return r;
    }

    public static void setPicDir(java.nio.file.Path p) {
        picDirOverride = p;
    }

    private boolean background(List<String> t) {
        List<String> pics = pictures();
        if (t.size() == 1) {
            if (bg.remove(e.msCur) != null) {
                e.message = "Background removed";
            } else {
                e.message = pics.isEmpty() ? "No pictures: put .png files in config/stagedesk/magicsheets" : "Background n: " + listing(pics);
            }
            return true;
        }
        int n = (int) DeskEngine.number(t, 1);
        if (n == 0) {
            bg.remove(e.msCur);
            e.message = "Background removed";
            return true;
        }
        if (n < 1 || n > pics.size()) {
            throw new IllegalArgumentException(pics.isEmpty() ? "no pictures in config/stagedesk/magicsheets" : "Background 1 - " + pics.size() + ": " + listing(pics));
        }
        bg.put(e.msCur, pics.get(n - 1));
        e.message = "Background: " + pics.get(n - 1);
        return true;
    }

    private static String listing(List<String> pics) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < pics.size() && sb.length() < 60; i++) {
            sb.append(i == 0 ? "" : ", ").append(i + 1).append(' ').append(pics.get(i));
        }
        return sb.toString();
    }

    void save(CompoundTag g) {
        CompoundTag o = new CompoundTag();
        objs.forEach((sh, m) -> {
            ConcurrentSkipListMap<Integer, Entry> keep = new ConcurrentSkipListMap<>(m);
            if (sh != e.msCur) {
                // another sheet's objects are not at hand: kept as they are
            }
            List<Integer> a = new ArrayList<>();
            CompoundTag names = new CompoundTag();
            keep.forEach((k, v) -> {
                if (v.x >= 0 || v.group != 0) {
                    a.add(k);
                    a.add(v.x);
                    a.add(v.y);
                    a.add(v.group);
                    names.putString(Integer.toString(k), v.obj);
                }
            });
            if (!a.isEmpty()) {
                CompoundTag c = new CompoundTag();
                c.putIntArray("e", a.stream().mapToInt(Integer::intValue).toArray());
                c.put("o", names);
                o.put(Integer.toString(sh), c);
            }
        });
        g.put("sheetObjs", o);
        CompoundTag c = new CompoundTag();
        chans.forEach((sh, m) -> {
            List<Integer> a = new ArrayList<>();
            m.forEach((ch, p) -> {
                a.add(ch);
                a.add(p[0]);
                a.add(p[1]);
            });
            if (!a.isEmpty()) {
                c.putIntArray(Integer.toString(sh), a.stream().mapToInt(Integer::intValue).toArray());
            }
        });
        g.put("sheetChans", c);
        CompoundTag b = new CompoundTag();
        bg.forEach((sh, n) -> b.putString(Integer.toString(sh), n));
        g.put("sheetBg", b);
    }

    void load(CompoundTag g) {
        reset();
        CompoundTag o = g.getCompound("sheetObjs");
        for (String sh : o.getAllKeys()) {
            CompoundTag c = o.getCompound(sh);
            int[] a = c.getIntArray("e");
            ConcurrentSkipListMap<Integer, Entry> m = new ConcurrentSkipListMap<>();
            for (int i = 0; i + 3 < a.length; i += 4) {
                Entry en = new Entry();
                en.x = a[i + 1];
                en.y = a[i + 2];
                en.group = a[i + 3];
                en.obj = c.getCompound("o").getString(Integer.toString(a[i]));
                m.put(a[i], en);
            }
            objs.put(Integer.parseInt(sh), m);
        }
        CompoundTag c = g.getCompound("sheetChans");
        for (String sh : c.getAllKeys()) {
            int[] a = c.getIntArray(sh);
            ConcurrentSkipListMap<Integer, int[]> m = new ConcurrentSkipListMap<>();
            for (int i = 0; i + 2 < a.length; i += 3) {
                m.put(a[i], new int[] {a[i + 1], a[i + 2]});
            }
            chans.put(Integer.parseInt(sh), m);
        }
        CompoundTag b = g.getCompound("sheetBg");
        for (String sh : b.getAllKeys()) {
            bg.put(Integer.parseInt(sh), b.getString(sh));
        }
    }
}
