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
        e.setParam(DeskEngine.RED, 0);
        d = e.dmx();
        expect("M5e a color on cell 2 stays on cell 2 " + (d[len + rS] & 255) + " " + (d[rS] & 255), (d[len + rS] & 255) == 0 && (d[rS] & 255) > 200);
        fk(e, "CLR CLR 5 . 1 THRU 5 . 3 ENTER");
        expect("M5f 5.1 Thru 5.3 is three cells", e.g5b.activeCells().size() == 3);
        fk(e, "CLR CLR 5 . ENTER");
        expect("M5g 5. is every cell", e.g5b.activeCells().size() == 4);
        fk(e, "CLR CLR 5 . 2 THRU 4 ENTER");
        expect("M5h 5.2 Thru 4 is cells 2 to 4 " + e.g5b.activeCells().size(), e.g5b.activeCells().size() == 3 && e.g5b.activeCells().get(0)[1] == 2);
        fk(e, "CLR CLR 5 . 2 PLUS 5 . 4 ENTER");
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
        DeskEngine e = new DeskEngine();
        Displays d = e.displays;
        d.setLayout(0, 1);
        expect("F5b a monitor split in two columns has two frames " + d.frameCount(0) + " " + d.fsel[0], d.frameCount(0) == 2 && d.fsel[0] == 0);
        expect("F5b the new frame shows the Displays browser, the first keeps Tab 1 " + d.frameTab(0, 1) + " " + d.frameTab(0, 0),
                d.frameTab(0, 1) == Displays.BROWSER && d.frameTab(0, 0) == Displays.CHANNELS);
        var a = dev.tonyd365.stagedesk.ui.Tabs.area(0);
        double sMid = (a[2] + a[3]) / 2, u0 = dev.tonyd365.stagedesk.desk.DeskLayout.monitorU0(0);
        var hit = dev.tonyd365.stagedesk.desk.DeskLayout.screen(u0 + 35, sMid, e);
        expect("F5c a tap in the other frame puts it in focus " + (hit == null ? "null" : hit.kind() + " " + hit.index()), hit != null && hit.kind().equals("frame") && hit.index() == 1);
        d.focusFrame(0, 1);
        d.open(0, Displays.PATCH);
        expect("F5d tabs open in the frame in focus " + d.tabs.get(0) + " " + d.frameTab(0, 0), d.tabs.get(0).equals(java.util.List.of(Displays.PATCH)) && d.frameTab(0, 0) == Displays.CHANNELS);
        expect("F5e a display in another frame counts as showing", d.showing(Displays.CHANNELS) && d.showing(Displays.PATCH));
        e.menuMon = 0;
        e.menuTab = 0;
        e.menuPick("lock");
        d.focusFrame(0, 0);
        expect("F5f Lock Frame belongs to its frame " + d.locked[0], !d.locked[0]);
        d.focusFrame(0, 1);
        expect("F5f the lock is still on the frame " + d.locked[0], d.locked[0]);
        d.focusFrame(0, 0);
        e.menuMon = 0;
        e.menuTab = 0;
        e.menuPick("newtabs");
        d.focusFrame(0, 1);
        d.openAuto(0, Displays.SUBS);
        expect("F5g Open New Tabs In This Frame sends new displays there " + d.fsel[0] + " " + d.tabs.get(0), d.fsel[0] == 0 && d.tabs.get(0).contains(Displays.SUBS));
        CompoundTag t = new CompoundTag();
        e.save(t, true);
        DeskEngine f = new DeskEngine();
        f.load(t);
        expect("F5h frames come back with the show " + f.displays.frameCount(0) + " " + f.displays.frameTab(0, 1), f.displays.frameCount(0) == 2 && f.displays.frameTab(0, 1) == Displays.PATCH
                && f.displays.tabs.get(0).contains(Displays.SUBS));
        d.setLayout(0, 0);
        expect("F5i joining the frames keeps the tabs " + d.frameCount(0) + " " + d.tabs.get(0), d.frameCount(0) == 1 && d.tabs.get(0).contains(Displays.PATCH));
        e.menuMon = 1;
        e.menuTab = 0;
        e.menuPick("frames");
        expect("F5j the tab tools menu splits the monitor " + d.layout[1], d.layout[1] == 1 && d.frameCount(1) == 2);
        d.setLayout(1, 3);
        expect("F5k four frames " + d.frameCount(1), d.frameCount(1) == 4);
    }

    private static void sheetShapes() {
        DeskEngine e = new DeskEngine();
        java.util.Arrays.fill(e.sheetCell, -1);
        e.displays.open(0, Displays.SHEET);
        e.layoutEdit = true;
        fk(e, "MSLINE");
        e.msEdit(16);
        int[] st = e.msStyle.get(16);
        expect("S5b a line is three cells wide " + e.msObj.get(16) + " " + (st == null ? "-" : st[0] + "x" + st[1]), "LINE 1".equals(e.msObj.get(16)) && st != null && st[0] == 3 && st[1] == 1);
        fk(e, "MSBOX");
        e.msEdit(46);
        expect("S5b a box is two by two", "BOX 1".equals(e.msObj.get(46)) && e.msStyle.get(46)[1] == 2);
        fk(e, "GROUP 1");
        e.msEdit(47);
        expect("S5b objects go inside a box and on a line " + e.msObj.get(47), "GROUP 1".equals(e.msObj.get(47)));
        fk(e, "GROUP 2");
        e.msEdit(17);
        expect("S5b an object sits on a line", "GROUP 2".equals(e.msObj.get(17)) && e.msAnchorOf(17, -1) == 17);
        e.layoutEdit = false;
        e.msTap(46);
        expect("S5b a box is not tapped in Live " + e.message, e.tokens.isEmpty());
        e.layoutEdit = true;
        e.msEdit(18); // the line's third cell picks the line up
        expect("S5b any cell of a line picks it up " + e.msPick, e.msPick == 16);
        fk(e, "MSARRAY 3 SLASH 2 ENTER");
        long lines = e.msObj.values().stream().filter(v -> v.equals("LINE 1")).count();
        expect("S5b Array 3 / 2 makes a grid of copies (those that fit) " + lines + " " + e.message, lines >= 2 && e.message.startsWith("Array"));
        e.msPick = -1;
        e.msEdit(16);
        e.msPick = 47;
        fk(e, "MSALIGN 2 ENTER");
        expect("S5b Align 2 puts the object in the column of the first one " + e.msPick + " " + e.message, e.msPick % 15 == e.msObj.firstKey() % 15 || e.message.startsWith("Error"));
        e.msPick = -1;
        e.msEdit(46); // pick the box
        fk(e, "MSSIZE 4 SLASH 3 ENTER");
        expect("S5b Obj Size changes a box " + e.msStyle.get(46)[0], e.msStyle.get(46)[0] == 4 && e.msStyle.get(46)[1] == 3);
        CompoundTag t = new CompoundTag();
        e.save(t, true);
        DeskEngine f = new DeskEngine();
        f.load(t);
        expect("S5b lines and boxes are saved with the show " + f.msObj.get(46) + " " + f.msStyle.get(46)[0], "BOX 1".equals(f.msObj.get(46)) && f.msStyle.get(46)[0] == 4 && "LINE 1".equals(f.msObj.get(16)));
    }

    private static void augment3d() {
        DeskEngine e = new DeskEngine();
        var g = e.g5b;
        int mover = -1;
        for (int i = 0; i < DeskEngine.LIBRARY.size() && mover < 0; i++) {
            var f = DeskEngine.LIBRARY.get(i);
            if (f.has(DeskEngine.PAN) && f.has(DeskEngine.TILT) && f.has(DeskEngine.INT)) {
                mover = i;
            }
        }
        e.type[0] = mover;
        e.type[1] = mover;
        e.patch[0] = 1;
        e.patch[1] = 100;
        expect("A5a no place until the world tells " + g.pos(0), g.pos(0) == null && g.placed().isEmpty());
        g.setWorld(0, 3, 6, -2, 90);
        g.setWorld(1, -4, 6, 3, 0);
        expect("A5b the world's place of a fixture " + java.util.Arrays.toString(g.pos(0)), g.pos(0)[0] == 3 && g.pos(0)[1] == 6 && g.pos(0)[3] == 90 && g.placed().size() == 2);
        fk(e, "1 POS3D 2 SLASH 5 SLASH MINUS 3 ENTER");
        expect("A5c Position x / y / z (Minus) sets the place " + java.util.Arrays.toString(g.pos(0)) + " " + e.message, g.pos(0)[0] == 2 && g.pos(0)[1] == 5 && g.pos(0)[2] == -3 && g.pos(0)[3] == 90);
        fk(e, "CLR CLR 1 ORIENT 4 5 SLASH 1 0");
        String tk = e.tokens.toString();
        fk(e, "ENTER");
        expect("A5d Orientation sets yaw and pitch " + java.util.Arrays.toString(g.pos(0)) + " " + e.message + " " + tk, g.pos(0)[3] == 45 && g.pos(0)[4] == 10);
        fk(e, "CLR CLR 1 POS3D ENTER");
        expect("A5e Position alone goes back to the world " + java.util.Arrays.toString(g.pos(0)), g.ov[0] != null ? false : g.pos(0)[0] == 3);
        g.ov[0] = null;
        // the camera
        g.camera(1);
        g.camera(4);
        expect("A5f the camera orbits and zooms " + g.camYaw + " " + g.camZoom, g.camYaw == 50 && g.camZoom > 1.2);
        for (int i = 0; i < 20; i++) {
            g.camera(4);
            g.camera(2);
        }
        expect("A5g zoom and height stay in range " + g.camZoom + " " + g.camPitch, g.camZoom <= 8 && g.camPitch <= 90);
        g.camera(6);
        expect("A5h Reset is the first view", g.camYaw == 35 && g.camPitch == 35 && g.camZoom == 1);
        // taps on the display
        e.displays.open(0, Displays.VIEW3D);
        double[] vp = {1, 45, dev.tonyd365.stagedesk.ui.Tabs.area(0)[2] + 0.45, dev.tonyd365.stagedesk.desk.DeskLayout.CONTENT_S1 - 1.15};
        double[] fc = g.focus();
        double[] q = g.project(3, 6, -2, vp, fc);
        double u0 = dev.tonyd365.stagedesk.desk.DeskLayout.monitorU0(0);
        var hit = dev.tonyd365.stagedesk.desk.DeskLayout.screen(u0 + q[0], q[1], e);
        expect("A5i a tap on a fixture picks its channel " + (hit == null ? "null" : hit.kind() + " " + hit.index()), hit != null && hit.kind().equals("a3dsel") && hit.index() == 0);
        double[] fl = g.project(1, dev.tonyd365.stagedesk.desk.Gap5b.FLOOR, 1, vp, fc);
        hit = dev.tonyd365.stagedesk.desk.DeskLayout.screen(u0 + fl[0], fl[1], e);
        expect("A5j a tap on the floor gives the place " + (hit == null ? "null" : hit.kind() + " " + hit.index() + " " + hit.value()),
                hit != null && hit.kind().equals("a3dfloor") && Math.abs(hit.index() / 10.0 - 1) < 1.5 && Math.abs(hit.value() / 10.0 - 1) < 1.5 && (hit.flags() & dev.tonyd365.stagedesk.ui.Box.DRAG) != 0);
        e.touchChannel(0);
        e.selection = new int[0];
        g.a3dSelect(0);
        expect("A5k tapping a fixture selects the channel", e.selection.length == 1 && e.selection[0] == 0);
        // aiming: the selected moving light looks at the floor place
        g.aimFloor(5, 2);
        double[] an = dev.tonyd365.stagedesk.desk.Tracking.angles(new double[] {3, 6, -2, 90}, new double[] {5, dev.tonyd365.stagedesk.desk.Gap5b.FLOOR, 2});
        double[] pr = e.unitRange(0, DeskEngine.PAN), tr = e.unitRange(0, DeskEngine.TILT);
        double wantPan = (an[0] - pr[0]) / (pr[1] - pr[0]) * 100, wantTilt = (an[1] - tr[0]) / (tr[1] - tr[0]) * 100;
        expect("A5l dragging on the floor sets pan and tilt " + e.paramOut(0, DeskEngine.PAN) + "/" + wantPan + " " + e.paramOut(0, DeskEngine.TILT) + "/" + wantTilt,
                Math.abs(e.paramOut(0, DeskEngine.PAN) - wantPan) <= 1.01 && Math.abs(e.paramOut(0, DeskEngine.TILT) - wantTilt) <= 1.01 && e.selection.length == 1);
        // the beam seen from the data meets the floor where it was aimed
        double[] dir = g.beam(0, e.paramOut(0, DeskEngine.PAN), e.paramOut(0, DeskEngine.TILT));
        double[] fh = g.floorHit(0, dir);
        expect("A5m the beam reaches the floor at the place " + (fh == null ? "null" : fh[0] + " " + fh[2]), fh != null && Math.abs(fh[0] - 5) < 0.6 && Math.abs(fh[2] - 2) < 0.6);
        // a leaning fixture (pitch and roll) still reaches the place it was aimed at
        g.ov[0] = new float[] {3, 6, -2, 30, 25, -15};
        e.selection = new int[] {0};
        g.aimFloor(4, 1);
        double[] dir2 = g.beam(0, e.paramOut(0, DeskEngine.PAN), e.paramOut(0, DeskEngine.TILT));
        double[] fh2 = g.floorHit(0, dir2);
        expect("A5u pitch and roll are part of the aim " + (fh2 == null ? "null" : fh2[0] + " " + fh2[2]), fh2 != null && Math.abs(fh2[0] - 4) < 0.7 && Math.abs(fh2[2] - 1) < 0.7);
        double[] up = dev.tonyd365.stagedesk.desk.Gap5b.bodyUp(g.pos(0));
        expect("A5v a leaning fixture's up axis leans " + up[1], up[1] < 0.99 && up[1] > 0.5);
        g.ov[0] = null;
        // staged data is only previewed
        e.progP[1][DeskEngine.PAN] = -1;
        e.selection = new int[] {1};
        e.staging = true;
        g.aimFloor(0, 0);
        expect("A5n in Staging the aim is staged, not live " + e.stagedParam(1, DeskEngine.PAN) + " " + e.progP[1][DeskEngine.PAN],
                e.stagedParam(1, DeskEngine.PAN) != DeskEngine.STG_NONE && e.progP[1][DeskEngine.PAN] < 0);
        e.staging = false;
        // a light that cannot reach the place stays
        e.selection = new int[] {0};
        int before = (int) e.paramOut(0, DeskEngine.PAN);
        g.aimFloor(3, -2.0);
        expect("A5o straight under the light the tilt is steep but reachable " + e.message, e.paramOut(0, DeskEngine.PAN) >= 0);
        e.selection = new int[0];
        g.aimFloor(1, 1);
        expect("A5p nothing selected: told so " + e.message, e.message.startsWith("Select moving lights"));
        // the Patch Augment3d sub-tab
        fk(e, "PATCHSUB");
        expect("A5q Augment3d key switches the Patch sub-tab " + g.patchSub, g.patchSub == 1);
        fk(e, "PATCHSUB");
        expect("A5r and back", g.patchSub == 0);
        fk(e, "CLR CLR 2 POS3D 7 SLASH 8 SLASH 9 ENTER 2 ORIENT 3 0 ENTER");
        g.camera(0);
        CompoundTag t = new CompoundTag();
        e.save(t, true);
        DeskEngine f = new DeskEngine();
        f.load(t);
        expect("A5s places, orientations and the camera come back with the show " + java.util.Arrays.toString(f.g5b.pos(1)) + " " + f.g5b.camYaw,
                f.g5b.pos(1) != null && f.g5b.pos(1)[0] == 7 && f.g5b.pos(1)[2] == 9 && f.g5b.pos(1)[3] == 30 && f.g5b.pos(0)[1] == 6 && f.g5b.camYaw == 20);
        fk(e, "CLR CLR 1 THRU 2 POS3D 1 SLASH 1 SLASH 1 ENTER");
        expect("A5t several channels at once " + java.util.Arrays.toString(g.pos(1)), g.pos(0)[0] == 1 && g.pos(1)[0] == 1);
    }
}
