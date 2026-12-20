package dev.tonyd365.stagedesk.ui;

import dev.tonyd365.stagedesk.desk.DeskLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * One rectangle of a monitor, in panel coordinates (x across, s up). A tree of boxes decides both what a tab draws and what a
 * tap on it does, so the two cannot drift apart. Common code: the server hit-tests the same tree the client draws.
 *
 * <p>A box has a layout (how it places its children), a style or a named painter (what it draws), an optional hit (what a tap
 * on it gives) and flags that its descendants inherit (wheel scrolls it, a held drag keeps sending).
 */
public final class Box {
    /** The mouse wheel scrolls the control under the pointer (inherited by the boxes inside). */
    public static final int WHEEL = 1;
    /** A held left button keeps sending the control under the pointer (pads, charts, faders). */
    public static final int DRAG = 2;

    /** What a tap at (x, s) gives, in the coordinates of the box. */
    public interface Hitter {
        DeskLayout.Hit at(double x, double s);
    }

    public enum Kind {
        /** Children keep the rectangles they were given. */
        ABS,
        /** Children left to right. */
        ROW,
        /** Children top down. */
        COL,
        /** Children fill a cols by rows grid in reading order. */
        GRID,
        /** Children carry a {@link #row} and {@link #col}; only the rows from {@link #first} that fit are shown. */
        LIST
    }

    public double x0, x1, s0, s1;
    public Kind kind = Kind.ABS;
    public final List<Box> kids = new ArrayList<>();
    /** Size along a Row / Col: fixed, or a share of what is left ({@link #grow}), at least {@link #min}. */
    public double fixed = -1, grow = 0, min = 0, gap = 0;
    public boolean clip = true, visible = true;
    public int flags;
    public Hitter hit;

    // style: rgb or -1 for none; text is shrunk to fit when asked, else cut with an ellipsis
    public int bg = -1, edge = -1, color = 0xD8DCE2;
    public String text;
    public double size = 0.42; // Eos list text
    /** 0 left, 1 centre, 2 right. */
    public int align;
    public boolean shrink;
    /** Name of a custom painter (registered by the renderer) and what it needs. */
    public String paint;
    public Object data;

    // grid
    public int cols = 1, rows = 1;
    // list
    public double rowH = 1, colW;
    public int total, first, row, col;
    /** A list draws its scroll bar (right of the box) when not all rows fit. */
    public boolean bar;
    /** The scroll bar sits inside the right edge of the box (a list that already spans the whole width). */
    public boolean barInside;

    public static Box at(double x0, double x1, double s0, double s1) {
        Box b = new Box();
        b.x0 = x0;
        b.x1 = x1;
        b.s0 = s0;
        b.s1 = s1;
        return b;
    }

    public static Box row() {
        Box b = new Box();
        b.kind = Kind.ROW;
        return b;
    }

    public static Box col() {
        Box b = new Box();
        b.kind = Kind.COL;
        return b;
    }

    public static Box grid(int cols, int rows) {
        Box b = new Box();
        b.kind = Kind.GRID;
        b.cols = Math.max(1, cols);
        b.rows = Math.max(1, rows);
        return b;
    }

    /** Rows of {@code rowH}, {@code total} of them, scrolled to {@code scroll}; {@code colW} 0 = children span the width. */
    public static Box list(double rowH, double colW, int total, int scroll) {
        Box b = new Box();
        b.kind = Kind.LIST;
        b.rowH = rowH;
        b.colW = colW;
        b.total = total;
        b.first = scroll;
        return b;
    }

    // ---- building ----

    public Box add(Box k) {
        kids.add(k);
        return this;
    }

    public Box fixed(double n) {
        fixed = n;
        return this;
    }

    public Box grow(double w) {
        grow = w;
        return this;
    }

    public Box min(double n) {
        min = n;
        return this;
    }

    public Box gap(double n) {
        gap = n;
        return this;
    }

    public Box noClip() {
        clip = false;
        return this;
    }

    public Box flags(int f) {
        flags |= f;
        return this;
    }

    public Box hit(Hitter h) {
        hit = h;
        return this;
    }

    /** A fixed answer wherever the box is tapped. */
    public Box hit(DeskLayout.Hit h) {
        hit = (x, s) -> h;
        return this;
    }

    public Box paint(String name, Object data) {
        paint = name;
        this.data = data;
        return this;
    }

    public Box style(int bg, int edge) {
        this.bg = bg;
        this.edge = edge;
        return this;
    }

    public Box text(String t, double size, int align, int color) {
        text = t;
        this.size = size;
        this.align = align;
        this.color = color;
        return this;
    }

    public Box shrink() {
        shrink = true;
        return this;
    }

    public Box bar() {
        bar = true;
        return this;
    }

    /** In a list: the row (and column) this child sits in. */
    public Box cell(int row, int col) {
        this.row = row;
        this.col = col;
        return this;
    }

    // ---- layout ----

    /** Gives this box its rectangle and lays out everything inside. */
    public Box layout(double x0, double x1, double s0, double s1) {
        this.x0 = x0;
        this.x1 = x1;
        this.s0 = s0;
        this.s1 = s1;
        layoutKids();
        return this;
    }

    private void place(double x0, double x1, double s0, double s1) {
        this.x0 = x0;
        this.x1 = x1;
        this.s0 = s0;
        this.s1 = s1;
        layoutKids();
    }

    private void layoutKids() {
        switch (kind) {
            case ROW, COL -> {
                boolean row = kind == Kind.ROW;
                double main = row ? x1 - x0 : s1 - s0, fixedSum = gap * Math.max(0, kids.size() - 1), growSum = 0;
                for (Box k : kids) {
                    if (k.fixed >= 0) {
                        fixedSum += k.fixed;
                    } else {
                        growSum += k.grow > 0 ? k.grow : 1;
                    }
                }
                double left = Math.max(0, main - fixedSum), at = row ? x0 : s1;
                for (Box k : kids) {
                    double n = k.fixed >= 0 ? k.fixed : Math.max(k.min, growSum <= 0 ? 0 : left * (k.grow > 0 ? k.grow : 1) / growSum);
                    if (row) {
                        k.place(at, at + n, s0, s1);
                        at += n + gap;
                    } else {
                        k.place(x0, x1, at - n, at);
                        at -= n + gap;
                    }
                }
            }
            case GRID -> {
                double cw = (x1 - x0) / cols, ch = (s1 - s0) / rows;
                for (int i = 0; i < kids.size(); i++) {
                    int c = i % cols, r = i / cols;
                    kids.get(i).place(x0 + c * cw, x0 + (c + 1) * cw, s1 - (r + 1) * ch, s1 - r * ch);
                }
            }
            case LIST -> {
                int vis = visibleRows();
                first = Math.max(0, Math.min(first, Math.max(0, total - vis)));
                for (Box c : kids) {
                    c.visible = c.row >= first && c.row < first + vis;
                    double cx = colW > 0 ? x0 + c.col * colW : x0, cw = colW > 0 ? colW : x1 - x0, top = s1 - (c.row - first) * rowH;
                    c.place(cx, cx + cw, top - rowH, top);
                }
            }
            default -> {
                for (Box c : kids) {
                    c.layoutKids();
                }
            }
        }
    }

    /** List: rows that fit. */
    public int visibleRows() {
        return Math.max(1, (int) Math.floor((s1 - s0) / rowH + 1e-9));
    }

    /** List: the largest first row (what the wheel can scroll to). */
    public int maxScroll() {
        return Math.max(0, total - visibleRows());
    }

    // ---- hit ----

    /** What a tap at (x, s) gives: the deepest box under it with a hit, with the wheel / drag flags of every box on the way. */
    public DeskLayout.Hit hit(double x, double s) {
        return hit0(x, s, 0);
    }

    private DeskLayout.Hit hit0(double x, double s, int inherited) {
        if (!visible) {
            return null;
        }
        boolean inside = x >= x0 && x <= x1 && s >= s0 && s <= s1;
        if (!inside && clip) {
            return null;
        }
        int f = inherited | flags;
        for (int i = kids.size() - 1; i >= 0; i--) {
            DeskLayout.Hit h = kids.get(i).hit0(x, s, f);
            if (h != null) {
                return h;
            }
        }
        if (inside && hit != null) {
            DeskLayout.Hit h = hit.at(x, s);
            return h == null ? null : h.withFlags(f);
        }
        return null;
    }
}
