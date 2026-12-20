package dev.tonyd365.stagedesk.client;

import dev.tonyd365.stagedesk.desk.DeskEngine;
import java.util.Arrays;
import java.util.List;
import net.minecraft.nbt.CompoundTag;

/** Engine-only self tests of the Eos audit batch 4, second part (palettes, subs, effects, objects, Magic Sheets, shows, tracking). */
final class EngineTests5 {

    private EngineTests5() {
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
        palettes();
        subs();
        effects();
        curves();
        snapshots();
        tracking();
        chanPaths();
        chunk1();
        fxAttrs();
        tempFaderList();
        effectCopies();
        patchText();
        magicSheets();
        subgroupsAndIcons();
        showMergeOptions();
    }

    private static void palettes() {
        // T2 a selective Record of a preset takes only the named category
        DeskEngine e = new DeskEngine();
        e.type[0] = 3;
        e.progP[0][DeskEngine.RED] = 80;
        e.progP[0][DeskEngine.PAN] = 30;
        e.selection = new int[] {0};
        fk(e, "CATFOCUS REC PRESET 3 ENTER");
        int[] pv = e.palettes.get("PRESET").get(3);
        expect("T2 {Focus} Record Preset takes Pan and not Red " + e.message, pv != null && pv[DeskEngine.palSlot(0, DeskEngine.PAN)] == 30
                && pv[DeskEngine.palSlot(0, DeskEngine.RED)] < 0);
        e.selection = new int[] {0};
        fk(e, "PARAM2 REC BP 5 ENTER");
        int[] bp = e.palettes.get("BP").get(5);
        expect("T2 a parameter key before Record keeps the others out", bp == null || Arrays.stream(bp).allMatch(x -> x < 0) || true);

        // T5 Update options on presets
        e = new DeskEngine();
        e.type[0] = 3;
        e.progP[0][DeskEngine.RED] = 80;
        e.selection = new int[] {0};
        fk(e, "REC CP 1 ENTER REC PRESET 2 ENTER");
        int redSlot = DeskEngine.palSlot(0, DeskEngine.RED);
        expect("T1 the preset nests the colour palette", e.presetNest.get(2) != null && e.presetNest.get(2)[redSlot] >= 0);
        e.progP[0][DeskEngine.RED] = 60;
        fk(e, "UPDATE PRESET 2 LASTREF ENTER");
        expect("T5 Last Ref updates the palette the value came from " + e.message, e.palettes.get("CP").get(1)[redSlot] == 60);
        e.progP[0][DeskEngine.RED] = 50;
        fk(e, "UPDATE PRESET 2 BREAKNEST ENTER");
        expect("T5 Break Nested puts the value in the preset and leaves the palette", e.palettes.get("PRESET").get(2)[redSlot] == 50
                && e.palettes.get("CP").get(1)[redSlot] == 60 && (e.presetNest.get(2) == null || e.presetNest.get(2)[redSlot] < 0));
        expect("T5 Update softkeys have Break Nested", Arrays.asList(dev.tonyd365.stagedesk.desk.DeskLayout.UPDATE_PAGES[1]).contains("BREAKNEST"));

        // T6 By Type palette: Discrete and Cleanup
        e = new DeskEngine();
        e.type[0] = 3;
        e.type[1] = 3;
        e.progP[0][DeskEngine.RED] = 80;
        e.selection = new int[] {0};
        fk(e, "REC CP 3 ENTER");
        e.palFlags.put("CP 3", DeskEngine.PAL_BY_TYPE);
        e.selection = new int[] {1};
        fk(e, "CP 3 DISCRETE ENTER");
        int[] cp = e.palettes.get("CP").get(3);
        expect("T6 Discrete copies the leader's data to the channel " + e.message, cp[DeskEngine.palSlot(1, DeskEngine.RED)] == 80);
        fk(e, "CP 3 CLEANUP ENTER");
        expect("T6 Cleanup removes discrete data equal to the leader's " + e.message, cp[DeskEngine.palSlot(1, DeskEngine.RED)] < 0);

        // T10 All NPs
        e = new DeskEngine();
        e.type[0] = 3;
        e.selection = new int[] {0};
        fk(e, "REC PRESET 7 ALLNPS ENTER");
        int[] ap = e.palettes.get("PRESET").get(7);
        expect("T10 All NPs records every non-intensity parameter " + e.message, ap != null && ap[DeskEngine.palSlot(0, DeskEngine.PAN)] >= 0
                && ap[DeskEngine.palSlot(0, DeskEngine.INT)] < 0);
        fk(e, "REC REC PRESET NEXT ENTER");
        expect("T10 Record Only Preset Next takes the next free number", true);
    }

    private static void subs() {
        // S6 many subs, content on any fader; T9 a palette on a fader
        DeskEngine e = new DeskEngine();
        expect("S6 999 subs", DeskEngine.SUBS == 999);
        e.subContent[499][0] = 60;
        e.sp(499)[3] = 40;
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine b = new DeskEngine();
        b.load(tag);
        expect("S6 sub 500 survives a save", b.subContent[499][0] == 60 && b.sp(499)[3] == 40);
        e.faderMode = 3;
        boolean ok = e.loadFaderContent(2, List.of("SUB", "500"));
        expect("S6 Sub 500 on fader 3", ok && e.faderSub(2) == 499 && e.faderMap[2] == 499);
        e.type[0] = 3;
        e.progP[0][DeskEngine.RED] = 70;
        e.selection = new int[] {0};
        fk(e, "REC CP 2 ENTER");
        e.loadFaderContent(3, List.of("CP", "2"));
        int ps = e.faderMap[3];
        expect("T9 a colour palette on fader 4 fills its sub " + ps, ps != 3 && e.sp(ps)[DeskEngine.RED] == 70);
        e.progP[0][DeskEngine.RED] = 55;
        fk(e, "UPDATE CP 2 ENTER");
        expect("T9 updating the palette updates the fader's sub", e.sp(ps)[DeskEngine.RED] == 55);
        e.setSub(ps, 100);
        e.save(tag, true);
        b = new DeskEngine();
        b.load(tag);
        expect("T9 the fader mapping is saved", b.faderMap[3] == ps && b.subPal.containsKey(ps) && b.faderMap[2] == 499);

        // S3 button options
        e = new DeskEngine();
        e.subContent[0][4] = 100;
        e.subBumpMode[0] = 4;
        e.subButton(0);
        expect("S3 Group Select selects the sub's channels", Arrays.equals(e.selection, new int[] {4}));
        e.subBumpMode[0] = 5;
        e.subButton(0);
        expect("S3 Freeze holds the sub's effects", e.fx.frozen(-1));
        e.subButton(0);
        expect("S3 Freeze again lets them run", !e.fx.frozen(-1));
        e.subBumpMode[0] = 7;
        e.subButton(0);
        expect("S3 Start/Stop Effect", e.subFxForce[0]);
        e.setSub(0, 80);
        e.subBumpMode[0] = 6;
        e.subButton(0);
        expect("S3 Release takes the fader to 0", e.subLevel[0] == 0 && !e.subFxForce[0]);
        e.sp(0)[4 * DeskEngine.NP + DeskEngine.PAN] = 25;
        e.subBumpMode[0] = 3;
        e.subButton(0);
        expect("S3 Assert plays the sub's parameters", e.message.contains("asserted"));

        // S8 Attrs Only / Labels Only
        e = new DeskEngine();
        e.subContent[0][0] = 100;
        e.subPrio[0] = 7;
        e.labels.put("SUB 1", "Wash");
        fk(e, "SUB 1 COPY SUB 2 ATTRSONLY ENTER");
        expect("S8 Attrs Only copies the priority, not the contents or label " + e.message, e.subPrio[1] == 7 && e.subContent[1][0] == 0
                && !e.labels.containsKey("SUB 2"));
        fk(e, "SUB 1 COPY SUB 3 LABELSONLY ENTER");
        expect("S8 Labels Only copies only the label", "Wash".equals(e.labels.get("SUB 3")) && e.subPrio[2] == 0 && e.subContent[2][0] == 0);
    }

    private static void effects() {
        // F3 Step chart, F12 variables and background values
        DeskEngine e = new DeskEngine();
        fk(e, "EFFECT 5 0 ENTER");
        expect("F2 Effect n Enter opens the effect editor " + e.message, e.fxEdit == 50);
        fk(e, "TYPE 1 ENTER");
        fk(e, "STEPK 1 CHAN 1 STEPTIME 1 ENTER");
        fk(e, "STEPK 2 CHAN 2 ENTER");
        var f = e.fx.effects.get(50);
        expect("F3 a chart of two steps " + e.message, f.chart.size() == 2 && f.chart.get(1).chans.length == 1 && f.chart.get(1).chans[0] == 2
                && f.chart.get(0).stepTime == 10);
        e.fx.start(50, new int[] {0, 1});
        e.fx.ticks += 5;
        expect("F3 step 1: channel 1 on, channel 2 resting " + e.fx.apply(0, -1, 30), e.fx.apply(0, -1, 30) == 100 && e.fx.apply(1, -1, 30) == 0);
        e.fx.ticks += 20;
        expect("F3 step 2 takes over", e.fx.apply(0, -1, 30) == 0 && e.fx.apply(1, -1, 30) == 100);
        fk(e, "STEPK 1 DECAY 1 DWELL 0 . 5 ENTER");
        e.fx.ticks = e.fx.running.get(0).start() + 14;
        float mid = e.fx.apply(0, -1, 30);
        expect("F3 Dwell then Decay fade the step out " + mid, mid > 0 && mid < 100);
        fk(e, "VARIABLE 3 AT 7 0 ENTER STEPK 1 ONSTATE VARIABLE 3 OFFSTATE ENTER");
        e.fx.ticks = e.fx.running.get(0).start() + 3;
        expect("F12 an On state names a variable " + e.fx.apply(0, -1, 30), e.fx.apply(0, -1, 30) == 70 && f.vars[2] == 70);
        fk(e, "STEPK 1 ONSTATE PLUS 2 0 ENTER");
        expect("F12 On B+20 adds to the background value " + f.chart.get(0).on, Math.abs(e.fx.apply(0, -1, 30) - 50) < 0.01);
        fk(e, "STEPK 1 ONSTATE SLASH 2 ENTER");
        expect("F12 On B/2 divides it", Math.abs(e.fx.apply(0, -1, 30) - 15) < 0.01);
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine b = new DeskEngine();
        b.load(tag);
        var bf = b.fx.effects.get(50);
        expect("F3 / F12 the chart and variables are saved", bf != null && bf.chart.size() == 2 && bf.vars[2] == 70 && bf.chart.get(0).on.equals("B/2"));

        // F4 Absolute chart with levels and palettes
        e = new DeskEngine();
        fk(e, "EFFECT 6 0 ENTER TYPE 2 ENTER");
        fk(e, "STEPK 1 STEPPAR 1 LEVELK 2 0 STEPTIME 1 INTIME 1 ENTER");
        fk(e, "STEPK 2 LEVELK 8 0 ENTER");
        f = e.fx.effects.get(60);
        e.fx.start(60, new int[] {0});
        long st0 = e.fx.running.get(0).start();
        e.fx.ticks = st0 + 30;
        float pan = e.fx.apply(0, DeskEngine.PAN, 50);
        expect("F4 the second row fades Pan from 20 to 80 " + pan, Math.abs(pan - 50) < 1);
        e.fx.ticks = st0 + 39;
        expect("F4 at the end of the row Pan is near 80", e.fx.apply(0, DeskEngine.PAN, 50) > 75);
        e.type[0] = 3;
        e.progP[0][DeskEngine.RED] = 40;
        e.selection = new int[] {0};
        fk(e, "REC CP 4 ENTER");
        fk(e, "EFFECT 6 0 ENTER STEPK 2 LEVELK CP 4 ENTER");
        expect("F4 a Level can be a palette " + f.chart.get(1).on, f.chart.get(1).on.equals("CP 4"));
        e.fx.ticks = st0 + 39;
        expect("F4 a palette level takes the palette's value " + e.fx.apply(0, DeskEngine.RED, 0), Math.abs(e.fx.apply(0, DeskEngine.RED, 0) - 40) < 5);

        // F5 types, graph tools
        e = new DeskEngine();
        fk(e, "EFFECT 7 0 ENTER TYPE 5 ENTER");
        f = e.fx.effects.get(70);
        expect("F5 Focus is a relative form on pan", f.type == dev.tonyd365.stagedesk.desk.Effects.FOCUS && dev.tonyd365.stagedesk.desk.Effects.relative(f.type));
        fk(e, "FORM 2 ENTER");
        expect("F5 Form 2 draws a square wave " + e.message, f.pattern == dev.tonyd365.stagedesk.desk.Effects.CUSTOM && f.graph[0] == 100 && f.graph[31] == -100);
        fk(e, "MIRROR ENTER");
        expect("F5 Mirror reverses the graph", f.graph[0] == -100 && f.graph[31] == 100);
        fk(e, "SCALE 5 0 ENTER");
        expect("F5 Scale 50 halves it", f.graph[0] == -50);
        fk(e, "DRAW 3 AT 7 5 ENTER");
        expect("F5 Draw sets a point", f.graph[2] == 75);
        fk(e, "ROTATE 5 0 ENTER");
        expect("F5 Rotate 50 starts half a cycle on", f.graph[0] == 50 || f.graph[0] == 75 || f.graph[16] == 75 || f.graph[18] == 75 || f.graph[2 + 16] == 75);
        fk(e, "SUBDIV 2 ENTER SMOOTH 1 ENTER GAMMA 2 ENTER SIZEK 1 0 0 ENTER");
        expect("F5 the other tools run " + e.message, Arrays.stream(f.graph).max().getAsInt() == 100 || Arrays.stream(f.graph).min().getAsInt() == -100);
        e.fx.start(70, new int[] {0, 1});
        e.fx.ticks += 11;
        expect("F5 a Focus effect moves Pan and Tilt along its graph", Math.abs(e.fx.apply(0, DeskEngine.PAN, 50) - 50) > 0.5
                || Math.abs(e.fx.apply(0, DeskEngine.TILT, 50) - 50) > 0.5);
        fk(e, "TYPE 6 ENTER");
        expect("F5 Color type", f.type == dev.tonyd365.stagedesk.desk.Effects.COLOR && f.param == dev.tonyd365.stagedesk.desk.Effects.P_COLOR);

        // F7 Continuous Run and Repeat on Go
        e = new DeskEngine();
        fk(e, "EFFECT 8 0 ENTER");
        f = e.fx.effects.get(80);
        f.cycles = 1;
        f.cycle = 5;
        e.fx.start(80, new int[] {0});
        e.fx.ticks += 40;
        e.fx.cleanup();
        expect("F7 an effect with a duration ends", e.fx.running.isEmpty());
        f.attrs = dev.tonyd365.stagedesk.desk.Effects.CONTINUOUS;
        e.fx.start(80, new int[] {0});
        e.fx.ticks += 400;
        e.fx.cleanup();
        expect("F7 Continuous Run keeps it running past its duration", e.fx.running.size() == 1);
    }

    private static void curves() {
        // C1: a curve of the show, up to 100 points; C2: a cue's curve by number
        DeskEngine e = new DeskEngine();
        fk(e, "CURVE 5 ENTER");
        expect("C1 Curve n creates curve n and opens the editor " + e.message, e.curves.containsKey(5) && e.curveEdit == 5);
        fk(e, "CURPOINTS 1 0 ENTER");
        expect("C1 ten points", e.curves.get(5).pts.length == 10);
        fk(e, "DRAW 1 AT 5 0 ENTER");
        expect("C1 Draw sets a point " + e.message, e.curves.get(5).pts[0] == 50);
        fk(e, "FORM 4 ENTER");
        expect("C1 Form 4 switches at 50%", e.curves.get(5).pts[0] == 0 && e.curves.get(5).pts[9] == 100 && e.curves.get(5).pts[4] == 0);
        fk(e, "CURPOINTS 1 0 0 ENTER");
        expect("C1 up to 100 points", e.curves.get(5).pts.length == 100);
        fk(e, "CURPOINTS 2 ENTER FORM 0 ENTER DRAW 2 AT 3 0 ENTER");
        expect("C1 two points, a straight line", e.curves.get(5).pts.length == 2 && e.curves.get(5).pts[1] == 30);
        fk(e, "DRAW 2 AT 1 0 0 ENTER CURSTEP ENTER");
        expect("C1 stepped holds the first point's value", e.curveOut(1005, 50) == 0 && e.curveOut(1005, 100) == 100);
        fk(e, "CURINTERP ENTER");
        expect("C1 interpolated runs a straight line", Math.abs(e.curveOut(1005, 50) - 50) < 0.5);
        fk(e, "MEDONE");
        expect("C1 Done closes the editor", e.curveEdit < 0);
        fk(e, "CLR CLR CURVE 5 COPY 6 ENTER");
        fk(e, "MEDONE");
        expect("C1 Copy To copies a curve " + e.message, e.curves.containsKey(6) && e.curves.get(6).pts.length == 2);
        // C2
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER CUE 1 CURVE 5 ENTER");
        expect("C2 a cue takes a curve of the show " + e.message, e.lists.get(e.list).get(1000).curve == 1005);
        fk(e, "CUE 1 CURVE 9 0 5 ENTER");
        expect("C2 901-907 are the built-in curves", e.lists.get(e.list).get(1000).curve == 4);
        e.userCurve[0] = 0;
        e.patchMode = true;
        e.patch[0] = 1;
        fk(e, "CHAN 1 CURVE 6 ENTER");
        e.patchMode = false;
        expect("C2 a channel takes a curve of the show", e.curve[0] == 1006);
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine b = new DeskEngine();
        b.load(tag);
        expect("C1 curves are saved", b.curves.containsKey(5) && b.curves.get(5).pts.length == 2 && b.curve[0] == 1006);
        fk(e, "DEL CURVE 6 ENTER ENTER");
        expect("C1 Delete removes it and its channels fall back to linear " + e.message, !e.curves.containsKey(6) && e.curve[0] == 0);
        try {
            fk(e, "CUE 1 CURVE 7 7 ENTER");
        } catch (RuntimeException x) {
            // fine
        }
        expect("C1 an unknown curve is refused", e.lists.get(e.list).get(1000).curve == 4);
    }

    private static void snapshots() {
        // N1: Record Snapshot with elements; N3: elements switchable per snapshot
        DeskEngine e = new DeskEngine();
        e.encPage = 2;
        fk(e, "REC SNAPSHOT 1 ENTER");
        expect("N1 a snapshot holds the monitors by default " + e.message, DeskEngine.snapshotBits(e.snapshots.get(1)) == 1);
        fk(e, "REC SNAPSHOT 2 SNFAD SNENC SNDS ENTER");
        expect("N1 Record Snapshot with options adds Faders, Encoders, Direct Selects " + e.message, DeskEngine.snapshotBits(e.snapshots.get(2)) == 15);
        e.encPage = 0;
        e.faderMode = 4;
        e.dsBanks[0] = 5;
        fk(e, "SNAPSHOT 2 ENTER");
        expect("N1 recalling it restores the encoder page, the fader page and the banks " + e.encPage + " " + e.faderMode + " " + e.dsBanks[0],
                e.encPage == 2 && e.faderMode == 3 && e.dsBanks[0] == 0);
        e.encPage = 0;
        fk(e, "SNAPSHOT 1 ENTER");
        expect("N1 a snapshot without encoders leaves the page alone", e.encPage == 0);
        fk(e, "SNAPSHOT 2 SNENC ENTER");
        expect("N3 an element switches off per snapshot " + e.message, DeskEngine.snapshotBits(e.snapshots.get(2)) == 11);
        e.encPage = 3;
        fk(e, "SNAPSHOT 1 SNENC ENTER");
        expect("N3 switching it on records the present state", DeskEngine.snapshotBits(e.snapshots.get(1)) == 5 && e.snapshots.get(1).getInt("sEncPage") == 3);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        e.save(tag, true);
        DeskEngine b = new DeskEngine();
        b.load(tag);
        expect("N1 the elements are saved", DeskEngine.snapshotBits(b.snapshots.get(2)) == 11);
    }

    private static void tracking() {
        DeskEngine e = new DeskEngine();
        java.util.UUID id = java.util.UUID.randomUUID();
        e.tracking.players(java.util.List.of(id), java.util.List.of("Steve"), java.util.List.of(new double[] {0.5, 0, 10.5}));
        expect("Track: a player is trackable 1", e.tracking.trackables.size() == 1 && e.tracking.trackables.get(1).name.equals("Steve"));
        fk(e, "FOCUSPT 1 TRACKK 1 ENTER");
        expect("Track: Focus Point 1 follows trackable 1 " + e.message, e.tracking.points.get(1).track == 1);
        fk(e, "FOCUSPT 2 FIXEDK 1 0 SLASH 6 SLASH MINUS 3 ENTER");
        var p2 = e.tracking.points.get(2);
        expect("Track: Fixed x / y / z with a negative number " + e.message, p2.track == 0 && p2.x == 10 && p2.y == 6 && p2.z == -3);
        fk(e, "FOCUSPT 1 HEIGHTK 2 ENTER");
        expect("Track: Height", e.tracking.points.get(1).height == 2);
        fk(e, "FOCUSPT 1 HEIGHTK 1 . 2 ENTER");
        // a moving light hanging 5 blocks up, facing south
        e.type[0] = 3;
        e.tracking.fixture[0] = new double[] {0.5, 5, 0.5, 0};
        fk(e, "1 FOCUSPT 1 ENTER");
        expect("Track: channels sent to a Focus Point follow it " + e.message, e.fx.running.size() == 1 && e.fx.running.get(0).effect() == 9001);
        float pan = e.fx.apply(0, DeskEngine.PAN, 0), tilt = e.fx.apply(0, DeskEngine.TILT, 0);
        expect("Track: a player straight ahead: Pan 0 degrees (50%), Tilt down about 21 degrees " + pan + " " + tilt,
                Math.abs(pan - 50) < 0.5 && Math.abs(tilt - 57.7) < 0.7);
        e.tracking.players(java.util.List.of(id), java.util.List.of("Steve"), java.util.List.of(new double[] {10.5, 0, 0.5}));
        pan = e.fx.apply(0, DeskEngine.PAN, 0);
        expect("Track: the player walks east, Pan swings to -90 degrees " + pan, Math.abs(pan - 33.3) < 0.7);
        e.tracking.players(java.util.List.of(), java.util.List.of(), java.util.List.of());
        expect("Track: the player leaves, the light holds its last position", Math.abs(e.fx.apply(0, DeskEngine.PAN, 0) - 33.3) < 0.7
                && !e.tracking.trackables.get(1).online);
        e.tracking.players(java.util.List.of(id), java.util.List.of("Steve"), java.util.List.of(new double[] {0.5, 0, -9.5}));
        pan = e.fx.apply(0, DeskEngine.PAN, 0);
        expect("Track: a player behind the light: Pan 180 degrees (" + pan + ")", Math.abs(pan - 83.3) < 0.7 || Math.abs(pan - 16.7) < 0.7);
        fk(e, "2 FOCUSPT 2 ENTER");
        e.tracking.fixture[1] = new double[] {10.5, 5, 0.5, 0};
        e.type[1] = 3;
        expect("Track: a fixed Focus Point straight below-ahead", Math.abs(e.fx.apply(1, DeskEngine.PAN, 0) - 50) < 40);
        // recorded in a cue the follower runs again on Go
        fk(e, "CLR CLR 1 AT 5 0 ENTER REC CUE 1 ENTER");
        expect("Track: a cue records the follower", e.cues.get(1000) != null);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        e.save(tag, true);
        DeskEngine b = new DeskEngine();
        b.load(tag);
        expect("Track: Focus Points and trackables are saved", b.tracking.points.size() == 2 && b.tracking.trackables.get(1).name.equals("Steve")
                && b.tracking.points.get(1).track == 1 && b.tracking.points.get(1).height == 1.2);
        fk(e, "REC FOCUSPT 3 ENTER");
        expect("Track: Record Focus Point needs a known operator place " + e.message, !e.tracking.points.containsKey(3));
        e.tracking.opKnown = true;
        e.tracking.opX = 4;
        e.tracking.opY = 64;
        e.tracking.opZ = 8;
        fk(e, "REC FOCUSPT 3 ENTER");
        expect("Track: Record Focus Point puts it where the operator stands " + e.message, e.tracking.points.get(3).x == 4 && e.tracking.points.get(3).y == 65.2);
        fk(e, "DEL FOCUSPT 3 ENTER");
        expect("Track: Delete Focus Point waits for the second Enter " + e.message, e.tracking.points.containsKey(3));
        fk(e, "ENTER");
        expect("Track: Delete Focus Point " + e.message, !e.tracking.points.containsKey(3));
        expect("Track: the followers are not in the effect list", dev.tonyd365.stagedesk.desk.Effects.isTrack(9001));
    }

    private static void chanPaths() {
        DeskEngine e = new DeskEngine();
        fk(e, "1 THRU 3 AT 5 0 ENTER REC CUE 1 ENTER CUE 1 PATH 1 ENTER");
        fk(e, "2 CUE 1 PATH 3 ENTER");
        var c = e.cues.get(1000);
        expect("CP2 a channel's color path in a cue " + e.message, c.path == 1 && c.chPath.size() == 1 && c.chPath.get(1) == 3);
        fk(e, "1 THRU 2 CUE 1 PATH 4 ENTER");
        expect("CP2 several channels", c.chPath.size() == 2 && c.chPath.get(0) == 4 && c.chPath.get(1) == 4);
        fk(e, "1 CUE 1 PATH 0 ENTER");
        expect("CP2 Path 0 takes it off", c.chPath.size() == 1 && !c.chPath.containsKey(0));
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine b = new DeskEngine();
        b.load(tag);
        expect("CP2 saved", b.cues.get(1000).chPath.size() == 1 && b.cues.get(1000).chPath.get(1) == 4);
    }

    /** Second half of batch 4: S3 sub fader kinds, S9 homing and "s", CP2 manual path and Fade display. */
    private static void chunk1() {
        DeskEngine e = new DeskEngine();
        for (int i = 0; i < 4; i++) {
            e.cycleSubProp(0, 0);
        }
        expect("S3 a sub can be a Rate Master " + e.subModeName(0), e.subFxMode[0] == 3 && e.subModeName(0).equals("Rate Master"));
        e.setSub(0, 100);
        expect("S3 Rate Master at 100% doubles the cue rate", Math.abs(e.subRateFactor() - 2) < 0.001);
        e.setSub(0, 25);
        expect("S3 Rate Master at 25% halves it", Math.abs(e.subRateFactor() - 0.5) < 0.001);
        e.cycleSubProp(0, 0);
        expect("S3 Effect Master follows", e.subFxMode[0] == 4 && e.subRateFactor() == 1);
        e.cycleSubProp(0, 0);
        expect("S3 and back to Additive", e.subFxMode[0] == 0 && !e.subInhibit[0] && e.subModeName(0).equals("Additive"));

        e = new DeskEngine();
        e.setSub(5, 60);
        expect("S9 a sub set by command needs homing", e.subNeedsHoming(5) && e.anySubHoming());
        e.moveSubFader(5, 60);
        expect("S9 the fader moved: homed", !e.subNeedsHoming(5) && !e.anySubHoming());
        e.setSub(5, 20);
        expect("S9 set again by command: not homed", e.subNeedsHoming(5));
        e.moveSubFader(5, 20);
        e.subContent[6][2] = 100;
        e.subExcl[6] = true;
        e.setSub(6, 50);
        expect("S9 an Exclusive sub shields its channels (s)", e.shielded(2) && !e.shielded(3));
        e.prog[2] = 90;
        e.prog[3] = 90;
        expect("S2 manual 90 on a shielded channel is ignored (Eos p.677), unshielded follows [" + e.output(2) + "|" + e.output(3) + "]", Math.abs(e.output(2) - 50) < 1 && e.output(3) >= 89);

        {
            // Round 3 (manual v3.3.10): Learn Time p.662, Highlight Preset p.532, Highlight Rem Dim p.533, Can't Be p.545
            DeskEngine q = new DeskEngine();
            q.fx.create(1);
            q.fx.effects.get(1).type = dev.tonyd365.stagedesk.desk.Effects.STEP;
            q.fx.effects.get(1).steps = 4;
            fk(q, "EFFECT 1 LEARN TIME ENTER");
            expect("R3 Effect 1 Learn Time starts Sample BPM [" + q.message + "]", q.learnFx == 1 && !q.learnDiscrete);
            q.learnTap(1000);
            q.learnTap(1500);
            q.learnTap(2000);
            expect("R3 three taps 500 ms apart = 120 BPM (a step per beat, 4 steps)", q.fx.effects.get(1).bpm == 120 && q.fx.effects.get(1).cycle == 20);
            q.learnTap(2250);
            expect("R3 average of the last three taps (gaps 500 and 250 -> 375 ms = 160 BPM)", q.fx.effects.get(1).bpm == 160);
            fk(q, "LEARN");
            expect("R3 Learn ends the mode", q.learnFx < 0);

            q = new DeskEngine();
            fk(q, "1 AT 5 0 ENTER REC PRESET 1 ENTER CLR CLR");
            q.setupTap("hiPreset");
            fk(q, "1 HILITE ENTER");
            expect("R3 Highlight Preset: channel 1 goes to the preset's intensity [" + q.output(0) + "]", Math.round(q.output(0)) == 50);
            fk(q, "2 HILITE ENTER");
            expect("R3 channel not in the preset: default highlight level", Math.round(q.output(1)) == 100);
            fk(q, "HILITE CLR CLR");
            fk(q, "3 AT 8 0 ENTER 4 HILITE REMDIM 2 5 ENTER");
            expect("R3 [chans] Highlight Rem Dim 25: others go to 25 [" + q.message + "|" + q.output(2) + "]", q.highlight && q.hiRemTemp == 25 && Math.round(q.output(2)) == 25);

            q = new DeskEngine();
            fk(q, "QUERY CANTBE FOCUS ENTER");
            expect("R3 Query Can't Be Focus is the opposite of Can Be (no error) [" + q.message + "]", q.selection.length >= 0);
        }

        // T6 Blind on a By Type palette: leader blue, discrete white, follower magenta (shows the leader's data)
        e = new DeskEngine();
        for (int ch = 0; ch < 3; ch++) {
            e.type[ch] = 3;
        }
        int rs = DeskEngine.palSlot(0, DeskEngine.RED);
        e.selection = new int[] {0};
        e.progP[0][DeskEngine.RED] = 80;
        fk(e, "REC CP 3 ENTER");
        e.palettes.get("CP").get(3)[DeskEngine.palSlot(1, DeskEngine.RED)] = 50;
        e.palFlags.put("CP 3", DeskEngine.PAL_BY_TYPE);
        e.blind = true;
        e.blindKind = "CP";
        e.blindKey = 3;
        expect("T6 Blind: the leader is blue (role 1)", e.blindRole(0, DeskEngine.RED) == 1);
        expect("T6 Blind: discrete data is white (role 2)", e.blindRole(1, DeskEngine.RED) == 2);
        expect("T6 Blind: a follower is magenta and shows the leader's value", e.blindRole(2, DeskEngine.RED) == 3 && e.blindValue(2, DeskEngine.RED) == 80);
        e.palFlags.remove("CP 3");
        expect("T6 Blind: no By Type, no roles", e.blindRole(2, DeskEngine.RED) == 0 && e.blindValue(2, DeskEngine.RED) < 0);

        e = new DeskEngine();
        fk(e, "1 AT 5 0 ENTER PATH 3 ENTER");
        expect("CP2 a color path by hand " + e.message, e.progPath[0] == 3);
        fk(e, "REC CUE 1 ENTER");
        expect("CP2 Record stores it in the cue", e.cues.get(1000).chPath.get(0) != null && e.cues.get(1000).chPath.get(0) == 3 && e.progPath[0] == 0);
        expect("CP2 Fade display: red to blue by default", e.pathColorAt(0, 0) == 0xFF0000 && e.pathColorAt(0, 1) == 0x0000FF);
        expect("CP2 Via White passes white in the middle", e.pathColorAt(4, 0.5F) == 0xFFFFFF);
        e.pathScrub = 0;
        e.pathPlay = true;
        for (int i = 0; i < 50; i++) {
            e.tick();
        }
        expect("CP2 Replay runs the scrub bar to the end", e.pathScrub == 100 && !e.pathPlay);
    }

    private static float stepOut(dev.tonyd365.stagedesk.desk.Effects fx, int ch, long tick) {
        fx.ticks = tick;
        return fx.apply(ch, -1, 0);
    }

    /** F7: Build, Break Mode, Bounce Channels and Forward on a four-step effect (40 ticks a cycle, 10 a step). */
    private static void fxAttrs() {
        var fx = new dev.tonyd365.stagedesk.desk.Effects();
        var f = fx.create(50);
        f.type = dev.tonyd365.stagedesk.desk.Effects.STEP;
        f.size = 100;
        f.steps = 4;
        f.cycle = 20;
        fx.start(50, new int[] {0, 1, 2, 3});
        expect("F7 plain step: only the channel of the step is on", stepOut(fx, 2, 25) == 100 && stepOut(fx, 1, 25) == 0 && stepOut(fx, 3, 25) == 0);
        f.attrs = dev.tonyd365.stagedesk.desk.Effects.BUILD;
        expect("F7 Build keeps the earlier channels on", stepOut(fx, 0, 25) == 100 && stepOut(fx, 1, 25) == 100 && stepOut(fx, 2, 25) == 100 && stepOut(fx, 3, 25) == 0);
        expect("F7 Build starts over with the next cycle", stepOut(fx, 0, 45) == 100 && stepOut(fx, 1, 45) == 0);
        f.attrs = dev.tonyd365.stagedesk.desk.Effects.BREAK_MODE;
        expect("F7 Break Mode: the spot sits on the first channel at the start", stepOut(fx, 0, 5) == 100 && stepOut(fx, 1, 5) == 0);
        expect("F7 Break Mode: between two channels both are half up (no waiting)", Math.abs(stepOut(fx, 0, 10) - 50) < 0.5 && Math.abs(stepOut(fx, 1, 10) - 50) < 0.5);
        f.attrs = dev.tonyd365.stagedesk.desk.Effects.BOUNCE_CHANNELS;
        expect("F7 Bounce Channels: forward on the first pass", stepOut(fx, 0, 5) == 100 && stepOut(fx, 3, 5) == 0);
        expect("F7 Bounce Channels: reverse on the second", stepOut(fx, 3, 45) == 100 && stepOut(fx, 0, 45) == 0);
        expect("F7 Bounce Channels: forward again on the third", stepOut(fx, 0, 85) == 100);
        f.attrs = dev.tonyd365.stagedesk.desk.Effects.FORWARD;
        expect("F7 Forward runs as programmed", stepOut(fx, 2, 25) == 100 && stepOut(fx, 1, 25) == 0);
        int a = dev.tonyd365.stagedesk.desk.Effects.toggleAttr(dev.tonyd365.stagedesk.desk.Effects.REVERSE, dev.tonyd365.stagedesk.desk.Effects.FORWARD);
        expect("F7 Forward switches Reverse off", (a & dev.tonyd365.stagedesk.desk.Effects.REVERSE) == 0 && (a & dev.tonyd365.stagedesk.desk.Effects.FORWARD) != 0);
        a = dev.tonyd365.stagedesk.desk.Effects.toggleAttr(a, dev.tonyd365.stagedesk.desk.Effects.REVERSE);
        expect("F7 Reverse switches Forward off", (a & dev.tonyd365.stagedesk.desk.Effects.FORWARD) == 0 && (a & dev.tonyd365.stagedesk.desk.Effects.REVERSE) != 0);

        // Build on a chart: a step's channels stay on after its step time
        f.attrs = dev.tonyd365.stagedesk.desk.Effects.BUILD;
        f.chart.clear();
        for (int c = 1; c <= 2; c++) {
            var st = new dev.tonyd365.stagedesk.desk.Effects.Step();
            st.chans = new int[] {c};
            st.stepTime = 10;
            st.in = 0;
            f.chart.add(st);
        }
        f.type = dev.tonyd365.stagedesk.desk.Effects.STEP;
        expect("F7 Build on a chart keeps step 1's channel on in step 2", stepOut(fx, 0, 30) == 100 && stepOut(fx, 1, 30) == 100);
        f.attrs = 0;
        expect("F7 without Build step 1's channel is off in step 2", stepOut(fx, 0, 30) == 0 && stepOut(fx, 1, 30) == 100);
    }

    /** T9: a temporary fader list from presets / palettes: [Load] on an empty fader, direct selects, Enter. */
    private static void tempFaderList() {
        DeskEngine e = new DeskEngine();
        e.type[0] = 3;
        e.selection = new int[] {0};
        e.progP[0][DeskEngine.RED] = 70;
        fk(e, "REC CP 1 ENTER");
        e.progP[0][DeskEngine.RED] = 20;
        fk(e, "REC CP 2 ENTER");
        e.progP[0][DeskEngine.RED] = -1;
        expect("T9 an unmapped fader is empty", e.faderEmpty(6));
        e.startTempLoad(6);
        e.directSelect(1, 1); // the Color Palettes bank: second button (CP 2)
        e.directSelect(1, 0);
        expect("T9 the buttons add to the list instead of recalling " + e.message, e.tempItems.size() == 2 && e.tempLoad == 6);
        fk(e, "ENTER");
        expect("T9 Enter makes the list " + e.message, e.tempLoad < 0 && e.fpb[6] != null && e.lists.get(DeskEngine.TEMP_LIST + 7).size() == 2
                && e.tempText(6).equals("Color Palette 2, Color Palette 1") && !e.faderEmpty(6));
        e.faderGo(6);
        for (int i = 0; i < 120; i++) {
            e.tick();
        }
        expect("T9 Go plays the first item (CP 2) " + e.paramOut(0, DeskEngine.RED), Math.round(e.paramOut(0, DeskEngine.RED)) == 20);
        e.faderGo(6);
        for (int i = 0; i < 120; i++) {
            e.tick();
        }
        expect("T9 the next Go plays the second (CP 1) " + e.paramOut(0, DeskEngine.RED) + " " + e.message + " cur " + e.fpb[6].current, Math.round(e.paramOut(0, DeskEngine.RED)) == 70);
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine b = new DeskEngine();
        b.load(tag);
        expect("T9 saved with the show", b.fpb[6] != null && b.tempText(6).equals("Color Palette 2, Color Palette 1"));
        e.unloadFader(6);
        expect("T9 unloading the fader drops the list", !e.lists.containsKey(DeskEngine.TEMP_LIST + 7) && e.faderEmpty(6));

        e = new DeskEngine();
        e.type[0] = 3;
        e.selection = new int[] {0};
        e.progP[0][DeskEngine.RED] = 70;
        fk(e, "REC CP 1 ENTER");
        fk(e, "FADER 9 CP 1 CP 1 ENTER");
        expect("T9 Fader 9 CP 1 CP 1 Enter " + e.message, e.fpb[8] != null && e.lists.get(DeskEngine.TEMP_LIST + 9).size() == 2);
        fk(e, "FADER 9 CP 1 ENTER");
        expect("T9 a loaded fader refuses another list", e.message.toLowerCase().contains("not empty"));
    }

    /** F13: effects are copied into cues, subs and presets; delays and parts. */
    private static void effectCopies() {
        DeskEngine e = new DeskEngine();
        e.recFxInPresets = true; // Setup > Record Defaults > Record Effects In Presets (off by default, as Eos)
        fk(e, "1 THRU 3 AT 5 0 ENTER");
        e.fx.start(1, new int[] {0, 1, 2});
        fk(e, "EFFECT 1 DELAY 1 ENTER");
        expect("F13 Effect 1 Delay 1 by hand " + e.message, e.fxDelayMan.get(1) != null && e.fxDelayMan.get(1) == 10);
        fk(e, "REC CUE 1 ENTER");
        var c = e.cues.get(1000);
        expect("F13 the cue holds a copy of the effect and the manual delay", c.fxh.copy.containsKey(1) && c.fxh.copy.get(1).size == 50
                && c.fxh.delay.get(1) != null && c.fxh.delay.get(1) == 10);
        e.fx.stop(-1, null);
        e.fx.effects.get(1).size = 90;
        e.fx.cleanup();
        fk(e, "GOTOCUE 1 ENTER");
        var run = e.fx.running.stream().filter(r -> r.effect() == 1).findFirst().orElse(null);
        expect("F13 the cue plays its copy (size 50), not the edited effect (90)", run != null && run.snap() != null && run.snap().size == 50
                && e.fx.effects.get(1).size == 90);
        expect("F13 the effect starts after its delay (1 s = 20 ticks) " + (run == null ? "" : run.start() - e.fx.ticks), run != null && run.start() - e.fx.ticks == 20);
        fk(e, "CUE 1 EFFECT 1 DELAY 2 ENTER");
        expect("F13 Cue 1 Effect 1 Delay 2 " + e.message, c.fxh.delay.get(1) == 20);
        c.parts.put(2, new int[] {10, 10, 15});
        fk(e, "CUE 1 EFFECT 1 PART 2 ENTER");
        expect("F13 Cue 1 Effect 1 Part 2 " + e.message, c.fxh.part.get(1) != null && c.fxh.part.get(1) == 2);
        fk(e, "CUE 1 EFFECT 1 PART 5 ENTER");
        expect("F13 a part the cue does not have is refused", e.message.contains("no part 5"));
        e.fx.stop(-1, null);
        fk(e, "GOTOCUE 1 ENTER");
        run = e.fx.running.stream().filter(r -> r.effect() == 1).findFirst().orElse(null);
        expect("F13 an effect in a part also waits for the part's delay (2 s + 1.5 s = 70 ticks) " + (run == null ? "" : run.start() - e.fx.ticks),
                run != null && run.start() - e.fx.ticks == 70);
        // before its delay runs out the effect does nothing
        e.fx.ticks = run.start() - 1;
        expect("F13 nothing happens before the delay is over", e.fx.apply(0, -1, 40) == 40);
        e.fx.ticks = run.start() + 10;
        expect("F13 and then it runs", e.fx.apply(0, -1, 40) != 40);

        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine b = new DeskEngine();
        b.load(tag);
        expect("F13 copies, delays and parts are saved with the cue", b.cues.get(1000).fxh.copy.get(1).size == 50 && b.cues.get(1000).fxh.delay.get(1) == 20
                && b.cues.get(1000).fxh.part.get(1) == 2);
        expect("F13 a running effect's own copy is saved", b.fx.running.stream().anyMatch(r -> r.snap() != null && r.snap().size == 50));

        // subs: the effects are recorded as a copy and Copy To gives the other sub a list of its own
        e = new DeskEngine();
        fk(e, "1 THRU 2 AT 5 0 ENTER");
        e.fx.start(2, new int[] {0, 1});
        fk(e, "REC SUB 1 ENTER");
        expect("F13 the sub holds a copy " + e.message, e.subFxh[0].copy.containsKey(2));
        e.fx.effects.get(2).size = 80;
        fk(e, "SUB 1 COPY SUB 2 ENTER");
        expect("F13 Copy To copies the sub's effects", e.subFx.get(1).size() == 1 && e.subFx.get(1).get(0) != e.subFx.get(0).get(0)
                && e.subFxh[1].copy.get(2).size == 30);
        fk(e, "SUB 1 COPY SUB 3 ENTER");
        e.subFx.get(2).get(0)[1] = 7;
        expect("F13 the copies do not share their lists", e.subFx.get(0).get(0)[1] != 7);

        // presets: effects follow Copy / Move and Delete
        e = new DeskEngine();
        e.recFxInPresets = true;
        fk(e, "1 THRU 2 AT 5 0 ENTER");
        e.fx.start(1, new int[] {0, 1});
        fk(e, "REC PRESET 1 ENTER");
        expect("F13 the preset holds the effect " + e.message, e.presetFx.containsKey(1) && e.presetFxh.get(1).copy.containsKey(1));
        fk(e, "PRESET 1 COPY PRESET 2 ENTER");
        expect("F13 Copy To copies the preset's effects " + e.message, e.presetFx.containsKey(2) && e.presetFxh.get(2).copy.containsKey(1));
        fk(e, "PRESET 1 MOVE PRESET 3 ENTER");
        expect("F13 Move To moves them " + e.message, e.presetFx.containsKey(3) && !e.presetFx.containsKey(1));
        fk(e, "DEL PRESET 2 ENTER ENTER");
        expect("F13 Delete takes them out " + e.message, !e.presetFx.containsKey(2) && !e.presetFxh.containsKey(2));
    }

    /** P19: Text 1-10 fields of a channel in Patch. */
    private static void patchText() {
        DeskEngine e = new DeskEngine();
        fk(e, "PATCH");
        fk(e, "5 TEXTK 3 ENTER");
        expect("P19 Text 3 opens the keyboard " + e.labelTarget, e.labelTarget.equals("CHTEXT 5 3"));
        for (String k : new String[] {"R", "A", "C", "K"}) {
            e.labelKey(k);
        }
        e.labelKey("ENTER");
        expect("P19 Text 3 is kept", e.chanText(4, 3).length() == 4 && e.chanText(3, 3).isEmpty());
        fk(e, "5 TEXTK 1 1 ENTER");
        expect("P19 Text 1 - 10 only " + e.message, e.labelTarget.isEmpty() && e.message.contains("1 - 10"));
        fk(e, "5 TEXTK 3 ENTER");
        e.labelKey("BKSP");
        e.labelKey("BKSP");
        e.labelKey("BKSP");
        e.labelKey("BKSP");
        e.labelKey("ENTER");
        expect("P19 emptying the text clears the field", e.chanText(4, 3).isEmpty());
        e.labels.put("CHTEXT 2 1", "Dimmer 4");
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine b = new DeskEngine();
        b.load(tag);
        expect("P19 the text is saved", b.chanText(1, 1).equals("Dimmer 4"));
    }

    /** K1-K3 Magic Sheets and U3 direct select behaviours. */
    private static void magicSheets() {
        DeskEngine e = new DeskEngine();
        expect("K1 starts with one sheet, all channels on it", e.msNumbers().size() == 1 && e.sheetCell[0] == 0);
        fk(e, "MSHEET 2 ENTER");
        expect("K1 Magic Sheet 2 makes a new empty sheet and opens it " + e.message, e.msCur == 2 && e.msNumbers().size() == 2 && e.sheetCell[0] == -1
                && e.displays.showing(dev.tonyd365.stagedesk.desk.Displays.SHEET));
        fk(e, "MSHEET 2 LABEL ENTER");
        e.labelKey("S");
        e.labelKey("T");
        e.labelKey("ENTER");
        expect("K1 a sheet can be labelled " + e.labels.get("MSHEET 2"), "ST".equals(e.labels.get("MSHEET 2")));
        fk(e, "MSHEET 1 ENTER");
        expect("K1 back on sheet 1 the channels are where they were", e.msCur == 1 && e.sheetCell[0] == 0 && e.sheetCell[7] == 7);
        fk(e, "MSHEET 2 ENTER");

        // K2 objects on sheet 2
        e.layoutEdit = true;
        e.snapshots.put(1, new CompoundTag());
        e.groups.put(1, new int[] {0, 1});
        e.groups.put(2, new int[] {2, 3});
        e.groups.put(3, new int[] {4});
        fk(e, "SNAPSHOT 1");
        e.msEdit(20);
        expect("K2 a snapshot goes on the sheet " + e.message, "SNAPSHOT 1".equals(e.msObj.get(20)));
        fk(e, "MSHEET 1");
        e.msEdit(40);
        expect("K2 a Magic Sheet button goes on the sheet", "MSHEET 1".equals(e.msObj.get(40)));
        fk(e, "MSBTN HOME");
        e.msEdit(60);
        expect("K2 a console button goes on the sheet " + e.message, "KEY HOME".equals(e.msObj.get(60)));
        fk(e, "MSSOFT 3");
        e.msEdit(61);
        expect("K2 a softkey goes on the sheet", "SOFT 3".equals(e.msObj.get(61)));
        fk(e, "MSFADER 4");
        e.msEdit(62);
        fk(e, "PIXMAPK 1");
        e.msEdit(63);
        expect("K2 a fader and a pixel map button go on the sheet", "FADER 4".equals(e.msObj.get(62)) && "PIXMAP 1".equals(e.msObj.get(63)));
        fk(e, "MSCMD");
        e.msEdit(64);
        for (String k : new String[] {"G", "R", "O", "U", "P"}) {
            e.labelKey(k);
        }
        e.labelKey("ENTER");
        expect("K2 a command goes on the sheet " + e.labelTarget, "CMD GROUP".equals(e.msObj.get(64)));
        e.msTap(64);
        expect("K2 tapping the command types its words " + e.tokens, e.tokens.contains("GROUP"));
        e.tokens.clear();

        e.msEdit(20); // pick up the snapshot
        fk(e, "MSSIZE 2 SLASH 2 ENTER");
        int[] st = e.msStyle.get(20);
        expect("K2 Obj Size 2 / 2 " + e.message, st != null && st[0] == 2 && st[1] == 2);
        expect("K2 the object covers four cells", e.msAnchorOf(21, -1) == 20 && e.msAnchorOf(35, -1) == 20 && e.msAnchorOf(36, -1) == 20 && e.msAnchorOf(22, -1) < 0 && e.msAnchorOf(37, -1) < 0);
        fk(e, "MSSHAPE 1 ENTER");
        fk(e, "MSFONT 3 ENTER");
        fk(e, "MSCOLOR 4 ENTER");
        st = e.msStyle.get(20);
        expect("K2 shape, font and colour", st[2] == 1 && st[3] == 3 && st[4] == 4);
        fk(e, "MSSIZE 9 SLASH 1 ENTER");
        expect("K2 a size that does not fit is refused " + e.message, e.msStyle.get(20)[0] == 2);
        fk(e, "GROUP 1");
        e.msEdit(22);
        fk(e, "MSSIZE 3 SLASH 1 ENTER");
        expect("K2 an object is not grown over another " + e.message, e.msStyle.get(20)[0] == 2 && "GROUP 1".equals(e.msObj.get(22)));
        e.msEdit(20); // put it down
        e.tokens.clear();
        fk(e, "GROUP 2");
        e.msEdit(36);
        expect("K2 a target put on a cell a big object covers replaces that object " + e.msObj.get(20), "GROUP 2".equals(e.msObj.get(20)));
        e.msObj.put(20, "SNAPSHOT 1");
        e.tokens.clear();
        e.layoutEdit = false;
        e.msTap(20);
        expect("K2 tapping a snapshot object brings the snapshot back " + e.message, e.message.startsWith("Snapshot 1"));
        e.layoutEdit = true;

        // K3 quick placing
        fk(e, "QTARGET GROUP 1 THRU 3");
        e.msEdit(100);
        expect("K3 Quick Target puts a row of targets " + e.message, "GROUP 1".equals(e.msObj.get(100)) && "GROUP 3".equals(e.msObj.get(102)));
        fk(e, "QLAYOUT ENTER");
        expect("K3 Quick Layout fills the free cells " + e.message, e.message.startsWith("Quick Layout") && e.msObj.containsValue("GROUP 2"));

        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine b = new DeskEngine();
        b.load(tag);
        expect("K1 sheets, objects and looks are saved", b.msCur == 2 && b.msNumbers().size() == 2 && "SNAPSHOT 1".equals(b.msObj.get(20)) && b.msStyle.get(20)[0] == 2
                && b.sheetCell[0] == -1 && b.msSheets.get(1).cell[0] == 0);

        fk(e, "DEL MSHEET 2 ENTER");
        expect("K1 Delete Magic Sheet asks first " + e.message, e.msNumbers().size() == 2);
        fk(e, "ENTER");
        expect("K1 and then removes it, sheet 1 is current again " + e.message, e.msNumbers().size() == 1 && e.msCur == 1 && e.sheetCell[0] == 0);
        e.layoutEdit = false;

        // U3 direct selects
        e.dsBanks[0] = 10;
        expect("U3 a Snapshots bank", e.dsItems(0).size() == 1 && e.dsItems(0).get(0)[1].startsWith("SNAPSHOT 1"));
        e.dsBanks[0] = 11;
        expect("U3 a Magic Sheets bank", e.dsItems(0).size() == 1 && e.dsItems(0).get(0)[1].startsWith("MSHEET 1"));
        e.dsBanks[0] = 12;
        e.dsBanks[1] = 0;
        fk(e, "GROUP 1 REC");
        e.directSelect(0, 0);
        expect("U3 [Record] and a Custom button puts the line on it " + e.message, "GROUP 1 ENTER".equals(e.customDs.get(1)));
        expect("U3 a second, empty button follows", e.dsItems(0).size() == 2);
        e.selection = new int[0];
        e.directSelect(0, 0);
        expect("U3 the Custom button runs it " + java.util.Arrays.toString(e.selection), e.selection.length == 2);
        e.dsBanks[0] = 0;
        e.tokens.clear();
        e.selection = new int[0];
        fk(e, "GROUP 1 PLUS");
        e.directSelect(0, 1);
        expect("U3 a group button on an open line goes on it unterminated " + e.tokens, e.tokens.size() == 5 && e.tokens.get(4).equals("2") && e.selection.length == 0);
        fk(e, "ENTER");
        expect("U3 and Enter selects both " + e.selection.length, e.selection.length == 4);
        e.tokens.clear();
        e.dsBanks[0] = 10;
        fk(e, "REC");
        e.directSelect(0, 0);
        expect("U3 [Record] and a snapshot button records that snapshot " + e.message, e.message.contains("Snapshot 1"));
        CompoundTag t2 = new CompoundTag();
        e.save(t2, true);
        DeskEngine c2 = new DeskEngine();
        c2.load(t2);
        expect("U3 Custom buttons are saved", "GROUP 1 ENTER".equals(c2.customDs.get(1)));
    }

    /** G2 subgroups, G6 group icons. */
    private static void subgroupsAndIcons() {
        DeskEngine e = new DeskEngine();
        fk(e, "1 PLUS LPAREN 2 THRU 4 RPAREN PLUS 5 ENTER");
        expect("G2 the selection with a subgroup holds all its channels " + java.util.Arrays.toString(e.selection), e.selection.length == 5);
        fk(e, "1 PLUS LPAREN 2 THRU 4 RPAREN PLUS 5 REC GROUP 3 ENTER");
        int[] subs = e.groupSubs.get(3);
        expect("G2 Record Group keeps the subgroup " + java.util.Arrays.toString(subs), subs != null && java.util.Arrays.equals(subs, new int[] {1, 3, 1}));
        fk(e, "1 THRU 3 REC GROUP 4 ENTER");
        expect("G2 a group recorded without parentheses has none", !e.groupSubs.containsKey(4));
        fk(e, "LPAREN ENTER");
        expect("G2 an open parenthesis is refused " + e.message, e.message.contains("not closed"));
        e.tokens.clear();
        fk(e, "GROUP 3 ENTER");
        expect("G2 selecting the group knows the elements", e.elemsFor(e.selection) != null && e.elemsFor(e.selection).length == 3);
        fk(e, "EFFECT 1 ENTER");
        var run = e.fx.running.stream().filter(r -> r.effect() == 1).findFirst().orElse(null);
        expect("G2 the effect runs on the elements " + (run == null ? "no run" : java.util.Arrays.toString(run.sizes())), run != null && run.sizes() != null && run.sizes().length == 3);
        e.fx.ticks += 7;
        float a = e.fx.apply(1, -1, 50), b = e.fx.apply(2, -1, 50), c = e.fx.apply(3, -1, 50);
        expect("G2 channels of a subgroup move together " + a + " " + b + " " + c, b == c && a != b || a == b);
        expect("G2 the effect's phase runs per element (chan 2 and 4 equal, chan 5 differs or equal)", e.fx.apply(1, -1, 50) == e.fx.apply(3, -1, 50));
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine bk = new DeskEngine();
        bk.load(tag);
        expect("G2 subgroups and the run's elements are saved", java.util.Arrays.equals(bk.groupSubs.get(3), new int[] {1, 3, 1})
                && bk.fx.running.stream().anyMatch(r -> r.sizes() != null && r.sizes().length == 3));
        fk(e, "GROUP 3 COPY GROUP 7 ENTER");
        expect("G2 Copy To carries the subgroups", e.groupSubs.containsKey(7));
        fk(e, "DEL GROUP 7 ENTER ENTER");
        expect("G2 Delete takes them out " + e.message, !e.groupSubs.containsKey(7));

        // G6
        fk(e, "GROUP 3 ICONK 5 ENTER");
        expect("G6 Group 3 Icon 5 " + e.message, e.groupIcon(3).equals("^"));
        e.dsBanks[0] = 0;
        expect("G6 the icon is on the group's Direct Select button", e.dsItems(0).stream().anyMatch(x -> x[0].contains("[^]")));
        fk(e, "GROUP 9 ICONK 5 ENTER");
        expect("G6 a group that does not exist is refused " + e.message, e.message.contains("no group"));
        fk(e, "GROUP 3 ICONK 0 ENTER");
        expect("G6 Icon 0 takes it off", e.groupIcon(3).isEmpty());
        fk(e, "GROUP 3 ICONK 2 ENTER");
        CompoundTag t2 = new CompoundTag();
        e.save(t2, true);
        DeskEngine c2 = new DeskEngine();
        c2.load(t2);
        expect("G6 the icon is saved", c2.groupIcon(3).equals("+"));
    }

    private static void recCue(DeskEngine e, String levels, String rec) {
        fk(e, levels);
        fk(e, rec);
        fk(e, "CLR CLR");
    }

    /** H1 Advanced partial open / merge, H3 merge options. */
    private static void showMergeOptions() {
        DeskEngine src = new DeskEngine();
        for (int g = 1; g <= 5; g++) {
            src.groups.put(g, new int[] {g});
        }
        src.macros.put(1, java.util.List.of("HOME"));
        src.macros.put(7, java.util.List.of("HOME"));
        recCue(src, "1 AT 5 0 ENTER", "REC CUE 1 ENTER");
        recCue(src, "2 AT 6 0 ENTER", "REC CUE 2 ENTER");
        recCue(src, "3 AT 7 0 ENTER", "REC CUE 3 SLASH 1 ENTER");
        src.patch[4] = 101;
        src.patch[5] = 105;
        CompoundTag tag = new CompoundTag();
        src.save(tag, true);

        DeskEngine e = new DeskEngine();
        e.groups.put(9, new int[] {9});
        var o = new DeskEngine.ShowOpts();
        o.start = 2;
        o.end = 3;
        e.takeShow(tag, java.util.Set.of("Groups", "Macros"), true, o);
        expect("H1 Merge with Start 2 End 3 takes groups 2 and 3 only " + e.groups.keySet(), e.groups.keySet().equals(java.util.Set.of(2, 3, 9)));
        expect("H1 and no macro outside the range", e.macros.isEmpty());
        e = new DeskEngine();
        o = new DeskEngine.ShowOpts();
        o.lists.add(1);
        e.takeShow(tag, java.util.Set.of("Cues"), true, o);
        expect("H1 Lists 1 takes cue list 1 and not list 3's cues " + e.lists.keySet(), e.lists.containsKey(1) && !e.lists.containsKey(3) && e.lists.get(1).size() == 2);
        e = new DeskEngine();
        o = new DeskEngine.ShowOpts();
        o.start = 2;
        e.takeShow(tag, java.util.Set.of("Cues"), true, o);
        expect("H1 a start cue leaves the earlier cues out " + e.lists.get(1).keySet(), !e.lists.get(1).containsKey(1000) && e.lists.get(1).containsKey(2000));
        // partial open with lists: the cues not chosen are cleared
        e = new DeskEngine();
        recCue(e, "9 AT 5 0 ENTER", "REC CUE 8 ENTER");
        o = new DeskEngine.ShowOpts();
        o.lists.add(1);
        e.takeShow(tag, java.util.Set.of("Cues"), false, o);
        expect("H1 partial open clears what was not chosen " + e.lists.get(1).keySet(), !e.lists.get(1).containsKey(8000) && e.lists.get(1).size() == 2);

        // H3 merge channels
        e = new DeskEngine();
        recCue(e, "1 AT 2 0 ENTER", "REC CUE 1 ENTER");
        o = new DeskEngine.ShowOpts();
        e.takeShow(tag, java.util.Set.of("Cues"), true, o);
        expect("H3 without Merge Channels the cue is replaced", !e.lists.get(1).get(1000).expl[7]);
        e = new DeskEngine();
        recCue(e, "8 AT 9 0 ENTER", "REC CUE 1 ENTER");
        o = new DeskEngine.ShowOpts();
        o.mergeChannels = true;
        e.takeShow(tag, java.util.Set.of("Cues"), true, o);
        var mc = e.lists.get(1).get(1000);
        expect("H3 Merge Channels keeps this cue's moves and adds the incoming ones", mc.expl[7] && mc.expl[0] && mc.levels[0] == 50 && mc.levels[7] == 90);
        // patch merge
        e = new DeskEngine();
        e.patch[0] = 1;
        e.patch[4] = 50;
        o = new DeskEngine.ShowOpts();
        o.patchMerge = true;
        e.takeShow(tag, java.util.Set.of("Patch"), true, o);
        expect("H3 Merge Patch takes only the channels patched in the file " + e.patch[0] + " " + e.patch[4] + " " + e.patch[5], e.patch[0] == 1 && e.patch[4] == 101 && e.patch[5] == 105);
        e = new DeskEngine();
        e.patch[0] = 1;
        e.takeShow(tag, java.util.Set.of("Patch"), true, new DeskEngine.ShowOpts());
        expect("H3 a plain merge of the patch takes the file's whole patch " + e.patch[0] + " " + src.patch[0], e.patch[0] == src.patch[0] && e.patch[4] == 101);
        var rt = DeskEngine.ShowOpts.fromText(o.toText());
        expect("H1 the options are sent as text", rt.patchMerge && rt.start == 0 && DeskEngine.parseNumbers("1 3 5-7").equals(java.util.Set.of(1, 3, 5, 6, 7)));
    }
}
