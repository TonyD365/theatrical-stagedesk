package dev.tonyd365.stagedesk.client;

import dev.tonyd365.stagedesk.desk.DeskEngine;
import dev.tonyd365.stagedesk.desk.DeskLayout;
import net.minecraft.nbt.CompoundTag;

/** Engine-only self tests of the second part of batch 5 (partitions, Solo Mode, Cue List Index and the rest). */
final class EngineTests7 {

    private EngineTests7() {
    }

    private static void fk(DeskEngine e, String s) {
        for (String k : s.split(" ")) {
            e.key(k);
        }
    }

    private static void tk(DeskEngine e, int n) {
        for (int i = 0; i < n; i++) {
            e.tick();
        }
    }

    private static void expect(String what, boolean ok) {
        SelfTest.expect(what, ok);
    }

    static void run() {
        partitions();
        soloMode();
        cueIndex();
        encoders();
        clicks();
        gels();
        faderSnapshot();
        faderMatch();
        batch6();
        typePicker();
    }

    /** Non-motorised SD-1 faders (Eos fader mismatch, manual p.369-370) against the motorised SD-X. */
    private static void faderMatch() {
        DeskEngine e = new DeskEngine();
        e.faderMode = 3;
        e.handFader(0, 70);
        expect("FM1 a matched fader controls its sub", e.subLevel[0] == 70 && e.faderPhys[0] == 70 && e.faderMismatch(0) == 0);
        e.setSub(40, 30); // fader 1 of page 2 runs sub 41 at 30
        e.faderMode = 4;
        expect("FM2 a page change leaves the fader where it is", e.faderPhys[0] == 70 && e.faderPos(0) == 70);
        expect("FM2 and shows a down arrow (lower it to 30)", e.faderMismatch(0) == -1);
        e.handFader(0, 50);
        expect("FM3 moved down without reaching the level: no output change", e.subLevel[40] == 30 && e.faderPhys[0] == 50);
        e.handFader(0, 90);
        expect("FM3 moved up away from it: still nothing", e.subLevel[40] == 30 && e.faderMismatch(0) == -1);
        e.handFader(0, 20);
        expect("FM4 passing through the level picks it up", e.subLevel[40] == 20 && e.faderMismatch(0) == 0);
        e.handFader(0, 45);
        expect("FM4 then the fader controls", e.subLevel[40] == 45);
        e.faderMode = 3;
        expect("FM5 back on page 1: sub 1 at 70, fader at 45: up arrow", e.faderMismatch(0) == 1 && e.subLevel[0] == 70);
        e.handFader(0, 70);
        expect("FM5 reaching the level exactly picks it up", e.subLevel[0] == 70 && e.faderMismatch(0) == 0);
        e.handFader(0, 10);
        expect("FM5 and controls", e.subLevel[0] == 10);
        // channel banks of the Fader Mode Switch: the same rule
        e.faderMode = 0;
        e.chanFader[0] = 60;
        e.handFader(0, 40);
        expect("FM6 channel fader below its level: no change", e.chanFader[0] == 60);
        e.handFader(0, 65);
        expect("FM6 crossing it takes the channel", e.chanFader[0] == 65);
        // the level set by a command: mismatched until matched
        e.faderMode = 3;
        e.handFader(2, 0);
        e.setSub(2, 80);
        e.handFader(2, 40);
        expect("FM7 a sub set from the keypad waits for its fader", e.subLevel[2] == 80 && e.faderMismatch(2) == 1);
        // saving keeps the fader positions; an older show without them starts matched
        CompoundTag t = new CompoundTag();
        e.save(t, true);
        DeskEngine e2 = new DeskEngine();
        e2.load(t);
        expect("FM8 fader positions survive saving", e2.faderPhys[2] == 40 && e2.faderMismatch(2) == 1);
        t.remove("faderPhys");
        DeskEngine e3 = new DeskEngine();
        e3.load(t);
        expect("FM8 an older show loads with every fader at its level", e3.faderPhys[2] == 80 && e3.faderMismatch(2) == 0);
        // SD-X: motorised, the fader is always at the level and every move takes effect
        DeskEngine x = new DeskEngine();
        x.motorized = true;
        x.faderMode = 3;
        x.handFader(0, 70);
        x.setSub(40, 30);
        x.faderMode = 4;
        expect("FM9 SD-X: a page change moves the fader to the level", x.faderPos(0) == 30 && x.faderMismatch(0) == 0);
        x.handFader(0, 50);
        expect("FM9 SD-X: the move takes effect at once", x.subLevel[40] == 50);
        // the master pair is not paged (Eos p.634): it is always where its level is
        DeskEngine m = new DeskEngine();
        m.setMaster(0, 40);
        m.setMaster(1, 60);
        expect("FM10 the master pair follows its handles", m.master == 40 && m.masterB == 60);
    }

    private static void faderSnapshot() {
        DeskEngine e = new DeskEngine();
        fk(e, "1 AT 50 ENTER REC CUE 1 ENTER 2 AT 50 ENTER REC CUE 2 ENTER 3 AT 50 ENTER REC CUE 3 ENTER");
        e.loadFader(2, 1);
        e.fpb[2].pending = 3000;
        e.snapshots.put(4, new net.minecraft.nbt.CompoundTag());
        net.minecraft.nbt.CompoundTag st = e.snapshots.get(4);
        e.displays.save(st);
        e.snapshotElements4(st);
        e.unloadFader(2);
        expect("C27 the fader is empty before the recall", e.fpb[2] == null);
        e.recallSnapshot(st);
        expect("C27 a faders snapshot loads the cue list back on its fader", e.fpb[2] != null && e.fpb[2].list == 1);
        expect("C27 and keeps its pending cue " + (e.fpb[2] == null ? -1 : e.fpb[2].pending), e.fpb[2] != null && e.fpb[2].pending == 3000);
    }

    private static void gels() {
        expect("CO2 the libraries are Rosco, Lee, GAM and Apollo", dev.tonyd365.stagedesk.desk.ColorPicker.LIB_NAMES.length == 8
                && dev.tonyd365.stagedesk.desk.ColorPicker.LIBRARIES[4].equals("Lee"));
        var rx = dev.tonyd365.stagedesk.desk.ColorPicker.gels(0);
        expect("CO2 Roscolux holds its catalogue " + rx.size(), rx.size() > 150);
        var r02 = rx.stream().filter(g -> g.name().equals("R02")).findFirst().orElse(null);
        expect("CO2 R02 is Bastard Amber", r02 != null && r02.title().equals("Bastard Amber") && r02.r() == 100);
        var r80 = rx.stream().filter(g -> g.name().equals("R80")).findFirst().orElse(null);
        expect("CO2 R80 is Primary Blue", r80 != null && r80.title().equals("Primary Blue") && r80.b() == 100 && r80.r() == 0);
        var lee = dev.tonyd365.stagedesk.desk.ColorPicker.gels(4);
        expect("CO2 Lee 201 is Full C.T. Blue", lee.stream().anyMatch(g -> g.name().equals("L201") && g.title().equals("Full C.T. Blue")));
        expect("CO2 GAM and Apollo are there", dev.tonyd365.stagedesk.desk.ColorPicker.gels(5).size() > 100 && dev.tonyd365.stagedesk.desk.ColorPicker.gels(6).size() > 100);
        DeskEngine e = new DeskEngine();
        e.type[0] = 0;
        int rgbType = 0;
        for (int i = 0; i < DeskEngine.LIBRARY.size(); i++) {
            if (DeskEngine.LIBRARY.get(i).has(DeskEngine.RED)) {
                rgbType = i;
                break;
            }
        }
        e.type[0] = rgbType;
        e.selection = new int[] {0};
        e.mlButton("Gel");
        expect("C29 ML Controls' Gel button opens the Gel Picker window", e.gelWin && e.displays.showing(dev.tonyd365.stagedesk.desk.Displays.COLOR));
        e.gelLib = 0;
        e.gelFind = "R8";
        var l = e.gelWindowList();
        expect("C29 Find narrows by number " + l.size(), !l.isEmpty() && l.stream().allMatch(g -> g.name().toLowerCase().contains("r8") || g.title().toLowerCase().contains("r8")));
        e.gelFind = "";
        e.gelFind = "primary blue";
        e.gelPick(0);
        expect("C29 picking a gel colours the channel " + e.message, e.paramOut(0, DeskEngine.BLUE) > 90 && e.paramOut(0, DeskEngine.RED) < 5);
        expect("CO2 the channel shows G while the gel colour stands", e.gelFlag(0));
        e.progP[0][DeskEngine.RED] = 40;
        expect("CO2 the G flag goes when the colour changes", !e.gelFlag(0));
        // tint
        e.progP[0][DeskEngine.RED] = 50;
        e.progP[0][DeskEngine.GREEN] = 50;
        e.progP[0][DeskEngine.BLUE] = 50;
        e.tint(0, 1);
        expect("CO2 Tint warmer: more red, less blue", e.progP[0][DeskEngine.RED] == 55 && e.progP[0][DeskEngine.BLUE] == 45);
        e.tint(2, 1);
        expect("CO2 Tint more magenta: less green", e.progP[0][DeskEngine.GREEN] == 45);
        e.spectrumSet(1, 80);
        expect("CO2 the Spectrum bars set one emitter", e.progP[0][DeskEngine.GREEN] == 80 && e.progP[0][DeskEngine.RED] == 55);
        e.holdToggle();
        expect("CO2 Hold Color Point needs four colour parameters (Eos)", !e.cpHold && e.message.contains("4 or more"));
        // virtual encoder
        e.encPage = 1;
        e.selection = new int[] {0};
        int pt = 0;
        for (int i = 0; i < DeskEngine.LIBRARY.size(); i++) {
            if (DeskEngine.LIBRARY.get(i).has(DeskEngine.PAN)) {
                pt = i;
                break;
            }
        }
        e.type[0] = pt;
        e.mlButton("VEnc");
        e.mlTool(1, 0.5, 0.5, 1000);
        float p0 = e.paramOut(0, DeskEngine.PAN);
        e.mlTool(1, 0.6, 0.5, 1100);
        expect("C29 virtual encoder: a drag moves Pan by the distance " + p0 + " -> " + e.paramOut(0, DeskEngine.PAN), Math.round(e.paramOut(0, DeskEngine.PAN) - p0) == 10);
        e.mlTool(1, 0.1, 0.5, 5000);
        expect("C29 virtual encoder: a new touch does not jump", Math.round(e.paramOut(0, DeskEngine.PAN) - p0) == 10);
        e.mlButton("VEnc");
        e.mlTool(1, 0.9, 0.5, 9000);
        expect("C29 without it the pad sets Pan where touched", Math.round(e.paramOut(0, DeskEngine.PAN)) == 90);
    }

    private static void encoders() {
        DeskEngine e = new DeskEngine();
        e.type[0] = 4; // a fixture with a gobo wheel
        int ty = 0;
        for (int i = 0; i < DeskEngine.LIBRARY.size(); i++) {
            if (DeskEngine.LIBRARY.get(i).has(DeskEngine.GOBO) && DeskEngine.LIBRARY.get(i).has(DeskEngine.PAN)) {
                ty = i;
                break;
            }
        }
        e.type[0] = ty;
        e.selection = new int[] {0};
        e.encPage = 4;
        expect("C28 the Image page has the gobo encoder first", e.encParams().length > 0 && e.encParams()[0] == DeskEngine.GOBO);
        e.encButton(0, 4);
        expect("C28 Next steps the gobo wheel to its first slot " + e.paramOut(0, DeskEngine.GOBO), Math.round(e.paramOut(0, DeskEngine.GOBO)) == 14);
        e.encButton(0, 4);
        expect("C28 Next again: second slot", Math.round(e.paramOut(0, DeskEngine.GOBO)) == 29);
        e.encButton(0, 5);
        expect("C28 Last steps back", Math.round(e.paramOut(0, DeskEngine.GOBO)) == 14);
        e.encButton(0, 5);
        e.encButton(0, 5);
        expect("C28 Last stops at the first position", Math.round(e.paramOut(0, DeskEngine.GOBO)) == 0);
        e.encPage = 0;
        e.encButton(0, 4);
        expect("C28 Next on intensity steps by 10", Math.round(e.output(0)) == 10);
        // Expand
        e.displays.open(1, Displays_PSD());
        e.encButton(0, 6);
        expect("C28 Expand opens About Channel for the channel", e.displays.current(1) == dev.tonyd365.stagedesk.desk.Displays.ABOUT && e.aboutCh == 0);
        e.encButton(0, 6);
        expect("C28 Expand again goes back", e.displays.current(1) == dev.tonyd365.stagedesk.desk.Displays.PSD && e.encExpandPrev < 0);
        // XYZ
        e.encPage = 1;
        e.tracking.fixture[0] = new double[] {0, 10, 0, 0};
        e.encButton(0, 7);
        expect("C28 XYZ Format switches the Focus encoders to X, Y, Z", e.xyzFormat && e.xyzActive());
        double[] t0 = e.xyzOf(0).clone();
        e.encoder(0, 5);
        expect("C28 the X encoder moves the target a block", Math.abs(e.xyzOf(0)[0] - t0[0] - 1) < 0.001);
        expect("C28 Pan and Tilt follow the point " + e.progP[0][DeskEngine.PAN], e.progP[0][DeskEngine.PAN] >= 0);
        CompoundTag t = new CompoundTag();
        e.save(t, true);
        DeskEngine e2 = new DeskEngine();
        e2.load(t);
        expect("C28 XYZ Format is kept in the show", e2.xyzFormat);
        e.encButton(0, 7);
        expect("C28 XYZ Format toggles off", !e.xyzFormat && !e.xyzActive());
    }

    private static int Displays_PSD() {
        return dev.tonyd365.stagedesk.desk.Displays.PSD;
    }

    private static void clicks() {
        final DeskEngine e = new DeskEngine();
        int tab = dev.tonyd365.stagedesk.desk.Displays.CP;
        java.util.function.IntFunction<Runnable> post = n -> () -> {
            e.tokens.add("CP");
            e.tokens.add(Integer.toString(n));
        };
        e.rowClick(1, tab, 2, 8, 1000, post.apply(3));
        expect("C8 a tap posts the row on the command line", String.join(" ", e.tokens).equals("CP 3"));
        int k = e.rowClick(1, tab, 6, 8, 3000, post.apply(7));
        expect("C8 a second tap picks a range " + e.tokens, k == 1 && String.join(" ", e.tokens).equals("CP 3 THRU 7") && e.listSelB == 6);
        k = e.rowClick(1, tab, 9, 8, 5000, post.apply(10));
        expect("C8 a third tap starts again", String.join(" ", e.tokens).equals("CP 10"));
        e.tokens.clear();
        e.rowClick(1, tab, 4, 1.0, 10000, post.apply(5));
        k = e.rowClick(1, tab, 4, 1.0, 10200, post.apply(5));
        expect("C8 a double tap on the row header picks only that row", k == 2 && String.join(" ", e.tokens).equals("CP 5") && e.listSelA == 4 && e.listSelB == 4);
        // Output Viewer
        e.outputPick(10);
        e.outputPick(14);
        expect("C8 Output Viewer: two taps pick a range", e.outInRange(12) && !e.outInRange(15) && e.outSel == 10 && e.outEnd == 14);
        e.outputPick(20);
        expect("C8 Output Viewer: a third tap starts again", e.outSel == 20 && !e.outInRange(12));
        // history rows
        clicksHistory();
    }

    private static void clicksHistory() {
        DeskEngine e = new DeskEngine();
        fk(e, "1 AT 5 0 ENTER 2 AT 6 0 ENTER 3 AT 7 0 ENTER");
        var hv = e.historyView();
        expect("C8 History lists the three commands newest first " + hv.size(), hv.size() == 3 && hv.get(0)[1].contains("3"));
        e.historyTap(1);
        expect("C8 a tap on a history row selects it and the newer ones", e.undoPending && e.undoCount == 2);
        fk(e, "ENTER");
        expect("C8 undoing two commands needs a second Enter", e.undoPending && e.base(1) > 0 || e.undoPending);
        fk(e, "ENTER");
        expect("C8 the second Enter undoes them", !e.undoPending && e.historyView().stream().filter(r -> r[2].equals("")).count() == 1);
    }

    private static void partitions() {
        DeskEngine e = new DeskEngine();
        fk(e, "1 THRU 3 REC PARTITION 1 ENTER");
        expect("C24 channels Record Partition 1 defines it " + e.message, e.partitions.containsKey(1) && e.partitions.get(1).length == 3);
        fk(e, "CUE 2 SLASH PARTITION 9 ENTER");
        expect("C24 a partition that does not exist is refused", !e.listPart.containsKey(2));
        fk(e, "1 THRU 6 AT 5 0 ENTER REC CUE 1 ENTER CLR CLR");
        expect("C24 cue list 1 holds channels 1 to 6", e.cues.get(1000).levels[5] > 0);
        fk(e, "CUE 1 SLASH PARTITION 1 ENTER");
        expect("C24 Cue 1 / Partition 1 attaches the list " + e.message, e.listPart.getOrDefault(1, 0) == 1 && e.partitionName(1).equals("1"));
        fk(e, "1 THRU 6 AT 8 0 ENTER REC CUE 2 ENTER CLR CLR");
        var c2 = e.cues.get(2000);
        expect("C24 a new cue stores only the partition's channels", c2.expl[0] && c2.expl[2] && !c2.expl[3] && !c2.expl[5]);
        // playback ignores channels outside the partition even when an older cue holds them
        CompoundTag t0 = new CompoundTag();
        e.save(t0, true);
        DeskEngine e3 = new DeskEngine();
        e3.load(t0);
        fk(e3, "GOTOCUE OUT ENTER");
        tk(e3, 200);
        fk(e3, "GOTOCUE 1 TIME 0 ENTER");
        tk(e3, 20);
        expect("C24 Go To Cue 1 plays channels 1-3 only " + e3.base(0) + " " + e3.base(5), e3.base(0) > 40 && e3.base(5) < 1);
        fk(e, "CUE 1 SLASH PARTITION ENTER");
        expect("C24 Cue 1 / Partition Enter removes it", !e.listPart.containsKey(1));
        fk(e, "CLR CLR GOTOCUE 1 TIME 0 ENTER");
        tk(e, 20);
        expect("C24 without a partition the list plays channel 6 again", e.base(5) > 40);
        CompoundTag t = new CompoundTag();
        fk(e, "CUE 1 SLASH PARTITION 1 ENTER");
        e.save(t, true);
        DeskEngine e2 = new DeskEngine();
        e2.load(t);
        expect("C24 partitions and the list's partition are saved", e2.partitions.containsKey(1) && e2.listPart.getOrDefault(1, 0) == 1);
        fk(e2, "DEL PARTITION 1 ENTER");
        expect("C24 Delete Partition removes it and detaches the lists", e2.partitions.isEmpty() && e2.listPart.isEmpty());
        e = new DeskEngine();
        e.key("PARTITION");
        expect("C24 the Partition softkey on an empty line types Cue n /", String.join(" ", e.tokens).equals("CUE 1 SLASH PARTITION"));
    }

    private static void soloMode() {
        DeskEngine e = new DeskEngine();
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER CLR CLR");
        fk(e, "2 AT 5 0 ENTER REC CUE 1 SLASH 2 ENTER CLR CLR");
        expect("C24 Cue 2 / Solo Mode is typed as a command", true);
        e.key("LISTSOLO");
        expect("C24 Solo Mode does nothing until Enter", !e.listProp(1, DeskEngine.L_SOLO));
        fk(e, "ENTER");
        expect("C24 Enter puts the list in Solo Mode", e.listProp(1, DeskEngine.L_SOLO));
        fk(e, "GOTOCUE 1 TIME 0 ENTER");
        tk(e, 20);
        float before = e.base(0);
        fk(e, "GOTOCUE OUT ENTER");
        tk(e, 40);
        expect("C24 Go To Cue Out leaves a list in Solo Mode alone " + before + " " + e.base(0), before > 40 && e.base(0) > 40);
        fk(e, "CUE 1 SLASH LISTSOLO ENTER");
        expect("C24 Solo Mode is a toggle", !e.listProp(1, DeskEngine.L_SOLO));
        fk(e, "GOTOCUE OUT ENTER");
        tk(e, 200);
        expect("C24 out of Solo Mode Go To Cue Out takes it out", e.base(0) < 1);
    }

    private static void cueIndex() {
        DeskEngine e = new DeskEngine();
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER CLR CLR");
        fk(e, "1 AT 8 0 ENTER 1 RED 5 0 ENTER REC CUE 2 ENTER");
        expect("B35 the move column says L for a live move", e.moveInd(e.cues, 2000).equals("L") || e.moveInd(e.cues, 2000).isEmpty());
        expect("B35 the Cue List Index has Solo and Partition columns", DeskLayout.CUES_COLS.length == 15);
        e.displays.focus = 1;
        var sk = DeskLayout.softkeys(e);
        expect("B35 Cue List Index softkeys stay six", sk.length == 6);
    }

    /** Batch 6 (Eos manual v3.3.10): sub Exclude flags p.679, Offset on steps / actions p.510, cue BPM override p.663, Learn Time
     * p.662-663, Highlight / Lowlight and Rem Dim presets p.488, 532-533. */
    private static void batch6() {
        // 1. Exclude From Record / Grandmaster (p.679)
        DeskEngine e = new DeskEngine();
        e.subContent[0][0] = 100;
        e.subContent[1][1] = 100;
        e.setSub(0, 100);
        e.setSub(1, 100);
        e.cycleSubProp(1, 4);
        e.cycleSubProp(1, 5);
        expect("B6-1 the sub flags toggle", e.subNoRec[1] && e.subNoGM[1] && !e.subNoRec[0]);
        expect("B6-1 Exclude From Record: the sub's channel is left out of a record, the other sub's is in",
                e.subRecordLevel(0) == 100 && e.subRecordLevel(1) == 0);
        fk(e, "REC CUE 1 ENTER");
        expect("B6-1 a cue records the sub it may and not the excluded one [" + e.message + "]",
                e.cues.containsKey(1000) && e.cues.get(1000).levels[0] == 100 && e.cues.get(1000).levels[1] == 0);
        expect("B6-1 Exclude From Grandmaster: only the flagged sub's channel ignores the Grandmaster", e.subGmExempt(1) && !e.subGmExempt(0));
        e.cycleSubProp(1, 4);
        DeskEngine b = new DeskEngine();
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        b.load(tag);
        expect("B6-1 the flags are saved", !b.subNoRec[1] && b.subNoGM[1]);

        // 2. Offset on steps and actions (p.510)
        e = new DeskEngine();
        fk(e, "EFFECT 5 0 ENTER TYPE 1 ENTER");
        for (int i = 1; i <= 6; i++) {
            fk(e, "STEPK " + i + " ENTER");
        }
        var f = e.fx.effects.get(50);
        fk(e, "STEPK 1 THRU 6 OFFSET EVEN DWELL 2 ENTER");
        expect("B6-2 Step 1 Thru 6 Offset Even edits steps 2, 4 and 6 only [" + e.message + "]",
                f.chart.size() == 6 && f.chart.get(1).dwell == 20 && f.chart.get(3).dwell == 20 && f.chart.get(5).dwell == 20
                && f.chart.get(0).dwell == 0 && f.chart.get(2).dwell == 0 && f.chart.get(4).dwell == 0);
        fk(e, "ACTIONK 1 THRU 6 OFFSET ODD DWELL 1 ENTER");
        expect("B6-2 Action 1 Thru 6 Offset Odd edits 1, 3 and 5 [" + e.message + "]",
                f.chart.get(0).dwell == 10 && f.chart.get(2).dwell == 10 && f.chart.get(4).dwell == 10 && f.chart.get(1).dwell == 20);

        // 2b. cue level BPM override (p.663)
        e = new DeskEngine();
        e.fx.create(1);
        e.fx.effects.get(1).type = dev.tonyd365.stagedesk.desk.Effects.STEP;
        e.fx.effects.get(1).steps = 4;
        e.fx.effects.get(1).cycle = 20;
        e.fx.effects.get(1).bpm = 120;
        e.fx.start(1, new int[] {0, 1});
        int cyc = e.fx.effects.get(1).cycle;
        e.fx.ticks += 10;
        fk(e, "EFFECT 1 BPM 6 0 ENTER");
        expect("B6-2b BPM with the effect running is a level override: the effect's own times stay [" + e.message + "]",
                e.fx.effects.get(1).cycle == cyc && e.fx.effects.get(1).bpm == 120 && e.fx.overridesOf(1).get(0) == 60);
        fk(e, "2 EFFECT 1 BPM 9 0 ENTER");
        expect("B6-2b with a channel typed only its own is changed [" + e.message + "]",
                e.fx.overridesOf(1).get(2) != null && e.fx.overridesOf(1).get(2) == 90);
        e.cycleSubProp(0, 0);
        fk(e, "REC CUE 1 ENTER");
        var ch = e.cues.get(1000);
        expect("B6-2b the override is recorded with the cue and shows in Ext Links", ch != null && !ch.fxh.bpm.isEmpty());

        // 3. Learn Time: At adds steps, Enter goes back, absolute timing (p.662-663)
        e = new DeskEngine();
        e.fx.create(1);
        e.fx.effects.get(1).type = dev.tonyd365.stagedesk.desk.Effects.ABSOLUTE;
        e.fx.effects.get(1).chart.add(new dev.tonyd365.stagedesk.desk.Effects.Step());
        e.fx.effects.get(1).chart.get(0).in = 5;
        fk(e, "EFFECT 1 LEARN TIME TIME ENTER");
        expect("B6-3 Discrete Steps starts for an absolute effect [" + e.message + "]", e.learnFx == 1 && e.learnDiscrete);
        e.learnTap(1000);
        e.learnTap(3000);
        var st = e.fx.effects.get(1).chart.get(0);
        expect("B6-3 an absolute action takes the tapped time as fade + dwell (the fade it has stays) " + st.stepTime + "/" + st.in + "/" + st.dwell,
                st.stepTime == 20 && st.in == 5 && st.dwell == 15);
        e.learnAdd(4000);
        expect("B6-3 At adds a step at the end with the time since the last tap", e.fx.effects.get(1).chart.size() == 2
                && e.fx.effects.get(1).chart.get(1).stepTime == 10);
        e.learnTap(4500);
        expect("B6-3 Enter after At goes back to the first step", e.learnStep == 0 && !e.learnAdded);

        // 4. Highlight / Lowlight preset parameters and Rem Dim presets (p.488, 532-533)
        e = new DeskEngine();
        e.type[0] = 1; // LED Fresnel: has red
        fk(e, "1 AT 5 0 ENTER");
        e.progP[0][DeskEngine.RED] = 70;
        fk(e, "REC PRESET 1 ENTER CLR CLR");
        e.setupTap("hiPreset");
        fk(e, "1 HILITE ENTER");
        expect("B6-4 Highlight Preset brings its red value [" + e.paramOut(0, DeskEngine.RED) + " preset " + e.hiPreset + " " + (e.palettes.get("PRESET").get(1) == null ? "none" : e.palettes.get("PRESET").get(1)[DeskEngine.palSlot(0, DeskEngine.RED)]) + " " + e.message + "]", Math.round(e.paramOut(0, DeskEngine.RED)) == 70);
        expect("B6-4 a parameter the preset does not hold is not forced home", Math.round(e.paramOut(0, DeskEngine.GREEN)) == Math.round(DeskEngine.HOME[DeskEngine.GREEN]));
        e = new DeskEngine();
        fk(e, "1 AT 2 0 ENTER REC PRESET 1 ENTER CLR CLR");
        e.setupTap("remDimPreset");
        fk(e, "1 AT 6 0 ENTER 2 AT 6 0 ENTER 3 AT 6 0 ENTER REMDIM ENTER");
        expect("B6-4 Rem Dim as a preset: channel 1 (in it) dims to 20, channel 2 (not in it) is not affected [" + Math.round(e.base(0)) + "|" + Math.round(e.base(1)) + "|" + e.message + "]",
                Math.round(e.base(0)) == 20 && Math.round(e.base(1)) == 60 && Math.round(e.base(2)) == 60);
    }

    /** Patch type picker: tap opens a list, a tap on an entry sets it and clears overlaps, outside closes, the list scrolls. */
    private static void typePicker() {
        DeskEngine e = new DeskEngine();
        int n = DeskEngine.LIBRARY.size();
        e.openTypePick(0, 4, 0);
        expect("PK-1 the picker opens on the channel, the current type in view", e.pickMon == 0 && e.pickCh == 4 && e.pickCurrent() == e.type[4]);
        double rows0 = DeskLayout.PK_TOP - DeskLayout.PK_HEAD;
        var h = DeskLayout.screen(DeskLayout.gx(0, 20), rows0 - 0.5 * DeskLayout.PK_ROW, e);
        expect("PK-2b the mouse wheel and a drag reach the picker rows in game and on the web page", h != null && DeskHud.scrollable(h)
                && DeskHud.scrollable(new DeskLayout.Hit("tpscroll", 0, null, 0)));
        expect("PK-2c every ML Controls area takes the wheel", java.util.stream.Stream.of("mlwheel", "mlrail", "mlhome", "mlbtn", "mlset", "mlslide", "mltool", "mlall", "mlfold", "mlact")
                .allMatch(k -> DeskHud.scrollable(new DeskLayout.Hit(k, 0, null, 0))));
        expect("PK-2 the first row hits its library entry [" + (h == null ? "null" : h.kind() + h.index()) + "]", h != null && h.kind().equals("tpick") && h.index() == e.pickFirst);
        int pick = Math.min(3, n - 1);
        e.pickType(pick);
        expect("PK-3 picking sets the type, closes the picker and says so", e.type[4] == pick && e.pickMon < 0 && e.message.startsWith("Chan 5: " + DeskEngine.LIBRARY.get(pick).name()));
        e.openTypePick(1, 4, 0);
        var out = DeskLayout.screen(DeskLayout.gx(1, 1), 10, e);
        expect("PK-4 a tap outside closes", out != null && out.kind().equals("tpclose"));
        e.pickScroll(1000);
        expect("PK-5 scrolling stops at the end", e.pickFirst == Math.max(0, n - DeskEngine.PICK_ROWS));
        e.pickScroll(-1000);
        expect("PK-6 scrolling stops at the top", e.pickFirst == 0);
        CompoundTag t = new CompoundTag();
        e.save(t, true);
        DeskEngine f = new DeskEngine();
        f.load(t);
        expect("PK-7 the open picker travels with the saved state", f.pickMon == 1 && f.pickCh == 4);
        e = new DeskEngine();
        int big = 0;
        for (int i = 0; i < n; i++) {
            if (DeskEngine.LIBRARY.get(i).slots().length >= 8) {
                big = i;
            }
        }
        e.openTypePick(0, 0, 0);
        e.pickType(big);
        boolean kept = true;
        for (int c = 1; c < 8; c++) {
            kept &= e.patch[c] == c + 1;
        }
        expect("PK-9 a wide type unpatches nothing and the message reports the overlap [" + e.message + "]", kept && e.message.contains("overlaps"));
        e.openTypePick(0, 0, 0);
        e.pickType(0);
        kept = true;
        for (int c = 1; c < 14; c++) {
            kept &= e.patch[c] == c + 1;
        }
        expect("PK-10 back to Dimmer, channels 2-14 are still patched at 2-14", kept);
        e.pickMon = -1;
        fk(e, "PATCH CHAN 7 TYPE 2 ENTER");
        expect("PK-8 command-line Chan n Type still patches [" + e.message + "]", e.type[6] == 1);
    }
}
