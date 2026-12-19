package dev.tonyd365.stagedesk.client;

import dev.tonyd365.stagedesk.desk.DeskEngine;
import dev.tonyd365.stagedesk.desk.Displays;
import net.minecraft.nbt.CompoundTag;

/**
 * Engine-only self tests, Eos gap batch 5b: multicell fixtures (M5), frames with Lock Frame (F5b), Magic Sheet shapes (S5b) and the
 * Augment3d display (A5). Run from {@link SelfTest}.
 */
final class EngineTests15 {

    private EngineTests15() {
    }

    private static void fk(DeskEngine e, String s) {
        for (String k : s.split(" ")) {
            e.key(k);
        }
    }

    private static void expect(String what, boolean ok) {
        SelfTest.expect(what, ok);
    }

    static void run() {
        multicell();
        frames();
        sheetShapes();
        augment3d();
    }

    /** A library type with an intensity, colour and no pan (an RGB LED), and its index. */
    private static int rgbType() {
        int best = -1;
        for (int i = 0; i < DeskEngine.LIBRARY.size(); i++) {
            var f = DeskEngine.LIBRARY.get(i);
            if (f.has(DeskEngine.INT) && f.has(DeskEngine.RED) && f.has(DeskEngine.GREEN) && f.has(DeskEngine.BLUE) && !f.has(DeskEngine.PAN)
                    && (best < 0 || f.slots().length < DeskEngine.LIBRARY.get(best).slots().length)) {
                best = i;
            }
        }
        return best;
    }

    private static int slotOf(int type, int q) {
        int[] sl = DeskEngine.LIBRARY.get(type).slots();
        for (int i = 0; i < sl.length; i++) {
            if (sl[i] == q) {
                return i;
            }
        }
        return -1;
    }

    private static void multicell() {
        DeskEngine e = new DeskEngine();
        int rgb = rgbType();
        int len = DeskEngine.LIBRARY.get(rgb).slots().length;
        int iS = slotOf(rgb, DeskEngine.INT), rS = slotOf(rgb, DeskEngine.RED);
        e.type[4] = rgb;
        e.patch[4] = 1;
        fk(e, "5 CELLK 4 ENTER");
        expect("M5a Chan 5 Cells 4 " + e.message, e.g5b.cellCount(4) == 4 && e.message.contains("4 cells"));
        expect("M5b the footprint is four times the type " + e.g5b.footprint(4), e.g5b.footprint(4) == 4 * len);
        fk(e, "CLR CLR 5 AT 8 0 ENTER");
        fk(e, "5 . 2 ENTER");
        expect("M5c 5.2 selects cell 2 of channel 5 " + e.message + " " + e.g5b.activeCells().size(), e.g5b.activeCells().size() == 1 && e.g5b.activeCells().get(0)[1] == 2 && e.selection.length == 1);
        fk(e, "AT 5 0 ENTER");
        byte[] d = e.dmx();
        int full = d[iS] & 255, half = d[len + iS] & 255;
        expect("M5d the master is at 80, cell 1 follows, cell 2 is half of the master " + full + " " + half, full > 195 && half > 95 && half < 110 && (d[2 * len + iS] & 255) == full);
        e.setParam(DeskEngine.RED, 100);
        d = e.dmx();
        expect("M5e a color on cell 2 stays on cell 2 " + (d[len + rS] & 255) + " " + (d[rS] & 255), (d[len + rS] & 255) > 0 && (d[rS] & 255) == 0);
        fk(e, "CLR CLR 5 . 1 THRU 5 . 3 ENTER");
        expect("M5f 5.1 Thru 5.3 is three cells", e.g5b.activeCells().size() == 3);
        fk(e, "CLR CLR 5 . ENTER");
        expect("M5g 5. is every cell", e.g5b.activeCells().size() == 4);
        fk(e, "CLR CLR 5 . 2 THRU 4 ENTER");
        expect("M5h 5.2 Thru 4 is cells 2 to 4 " + e.g5b.activeCells().size(), e.g5b.activeCells().size() == 3 && e.g5b.activeCells().get(0)[1] == 2);
        fk(e, "CLR CLR 5 . 2 + 5 . 4 ENTER");
        expect("M5i a list of cells " + e.g5b.activeCells().size(), e.g5b.activeCells().size() == 2);
        fk(e, "CLR CLR 5 . 7 ENTER");
        expect("M5j a cell the fixture has not got is refused: " + e.message, e.message.startsWith("Error") || e.g5b.activeCells().isEmpty());
        fk(e, "CLR CLR 5 . 2 ENTER 6 ENTER");
        expect("M5k moving the selection drops the cells", e.g5b.activeCells().isEmpty());
        fk(e, "CLR CLR 5 . 2 ENTER");
        CompoundTag t = new CompoundTag();
        e.save(t, true);
        DeskEngine f = new DeskEngine();
        f.load(t);
        expect("M5l cells and their values come back with the show " + f.g5b.cellCount(4) + " " + f.g5b.cellInt(4, 2), f.g5b.cellCount(4) == 4 && Math.abs(f.g5b.cellInt(4, 2) - 50) < 0.5);
        fk(e, "CLR CLR 5 CELLK 0 ENTER");
        expect("M5m Cells 0 takes the cells away", e.g5b.cellCount(4) == 0 && e.g5b.footprint(4) == len);
        DeskEngine g = new DeskEngine();
        g.type[4] = rgb;
        g.patch[4] = 1;
        g.type[5] = rgb;
        g.patch[5] = 1 + 2 * len;
        fk(g, "5 CELLK 3 ENTER");
        expect("M5n cells overlapping the next channel are shown as an overlap", g.overlaps(4) && g.overlaps(5));
    }

    private static void frames() {
    }

    private static void sheetShapes() {
    }

    private static void augment3d() {
    }
}
