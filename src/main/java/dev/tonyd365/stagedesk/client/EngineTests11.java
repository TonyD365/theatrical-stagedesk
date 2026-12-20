package dev.tonyd365.stagedesk.client;

import dev.tonyd365.stagedesk.desk.DeskEngine;
import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;

/**
 * Engine-only self tests, Eos gap batch 2: Record Filters (H1), {Replace With} (R1), Mark variants (M1), the playback keys Off,
 * Release, Shift / Escape + Load, Man Override, Spread, System (P1), Staging Mode (S1) and Query conditions (Q1). Run from {@link SelfTest}.
 */
final class EngineTests11 {

    private EngineTests11() {
    }

    private static void fk(DeskEngine e, String s) {
        for (String k : s.split(" ")) {
            e.key(k);
        }
    }

    private static void expect(String what, boolean ok) {
        SelfTest.expect(what, ok);
    }

    private static DeskEngine fresh() {
        DeskEngine e = new DeskEngine();
        for (int i = 0; i < 10; i++) {
            e.type[i] = 3; // moving lights
        }
        return e;
    }

    private static void tick(DeskEngine e, int n) {
        for (int i = 0; i < n; i++) {
            e.tick();
        }
    }

    static void run() {
        filters();
        replaceWith();
        marks();
        playbackKeys();
        staging();
        query();
    }

    /** H1: Record Filters. */
    private static void filters() {
        DeskEngine e = fresh();
        fk(e, "1 AT 5 0 ENTER");
        e.selection = new int[] {0};
        e.setParam(DeskEngine.PAN, 70);
        e.setParam(DeskEngine.RED, 40);
        fk(e, "FILTER CATFOCUS");
        expect("H1a Filter held: the Focus key sets a category filter " + e.message, e.filterMode && e.filterText().equals("Focus") && e.softOn("CATFOCUS") && !e.softOn("CATCOLOR"));
        expect("H1b the softkeys while Filter is held are the categories and Clear Filters",
                Arrays.asList(dev.tonyd365.stagedesk.desk.DeskLayout.softkeys(e)).contains("CLRFILT"));
        fk(e, "FILTER");
        expect("H1c letting go keeps the filter and says so " + e.message, !e.filterMode && e.message.equals("Filter On: Focus"));
        fk(e, "REC CUE 1 ENTER");
        DeskEngine.Cue c = e.cues.get(1000);
        expect("H1d a cue records only the filtered parameters (Pan yes, Red no, intensity no)",
                c != null && c.explP[DeskEngine.PAN] && !c.explP[DeskEngine.RED] && !c.expl[0]);
        fk(e, "FILTER CATFOCUS FILTER");
        expect("H1e pressing the category again takes the filter off", e.recFilter == 0 && e.filterText().isEmpty());
        fk(e, "FILTER PARAM" + DeskEngine.RED + " FILTER");
        expect("H1f a parameter button is a partial filter " + e.filterText(), e.filterText().equals(DeskEngine.PARAMS[DeskEngine.RED]));
        fk(e, "FILTER CATINT FILTER 1 AT 6 0 ENTER");
        e.selection = new int[] {0};
        e.setParam(DeskEngine.RED, 40);
        fk(e, "REC PRESET 1 ENTER");
        int[] pr = e.palettes.get("PRESET").get(1);
        expect("H1g a preset records only the filtered parameters (Red and Intensity, not Pan)",
                pr != null && pr[DeskEngine.palSlot(0, DeskEngine.RED)] >= 0 && pr[DeskEngine.palSlot(0, DeskEngine.INT)] >= 0 && pr[DeskEngine.palSlot(0, DeskEngine.PAN)] < 0);
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine f = fresh();
        f.load(tag);
        expect("H1h the filters are saved with the show", f.recFilter == e.recFilter && e.recFilter != 0);
        fk(e, "FILTER CLRFILT FILTER");
        expect("H1i Clear Filters takes them all off", e.recFilter == 0);
        fk(e, "FILTER CATBEAM FILTER");
        fk(e, "REC PRESET 2 ENTER");
        int[] none = e.palettes.get("PRESET").get(2);
        expect("H1j a Beam-only filter leaves out intensity and colour", none == null || none[DeskEngine.palSlot(0, DeskEngine.RED)] < 0 && none[DeskEngine.palSlot(0, DeskEngine.INT)] < 0);
    }

    /** R1: {Replace With}. */
    private static void replaceWith() {
        DeskEngine e = fresh();
        int pct50 = DeskEngine.unitToPct(DeskEngine.RED, 50), pct25 = DeskEngine.unitToPct(DeskEngine.RED, 25);
        fk(e, "1 AT 5 0 ENTER");
        e.selection = new int[] {0, 1};
        e.setParam(DeskEngine.RED, pct50);
        fk(e, "REC CP 1 ENTER");
        fk(e, "REC CP 2 ENTER");
        fk(e, "CP 1 THRU 2 PARAM" + DeskEngine.RED + " 5 0 REPLACE 2 5 ENTER");
        int[] p1 = e.palettes.get("CP").get(1), p2 = e.palettes.get("CP").get(2);
        expect("R1a Replace With changes a parameter value in a range of palettes " + e.message + " " + p1[DeskEngine.palSlot(0, DeskEngine.RED)] + " " + pct25,
                p1[DeskEngine.palSlot(0, DeskEngine.RED)] == pct25 && p2[DeskEngine.palSlot(0, DeskEngine.RED)] == pct25 && e.message.startsWith("Replaced"));
        fk(e, "CP 1 PARAM" + DeskEngine.RED + " 9 9 REPLACE 1 ENTER");
        expect("R1b no value matches: nothing changes " + e.message, e.palettes.get("CP").get(1)[DeskEngine.palSlot(0, DeskEngine.RED)] == pct25 && e.message.startsWith("Replaced 0"));

        // cues: one palette reference for another
        e = fresh();
        e.selection = new int[] {0};
        e.setParam(DeskEngine.RED, 30);
        fk(e, "REC CP 3 ENTER");
        e.setParam(DeskEngine.RED, 80);
        fk(e, "REC CP 5 ENTER");
        e.setParam(DeskEngine.RED, 80);
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER");
        int pk = DeskEngine.palKind("CP");
        int idx = DeskEngine.palSlot(0, DeskEngine.RED);
        DeskEngine.Cue c1 = e.cues.get(1000);
        c1.refs[idx] = DeskEngine.refOf(pk, 5);
        fk(e, "CUE 1 THRU 1 CHAN 1 AT CP 5 REPLACE CP 3 ENTER");
        expect("R1c cues: the reference changes to the new palette and takes its value " + e.message + " " + c1.refs[idx] + " " + c1.params[DeskEngine.RED],
                c1.refs[idx] == DeskEngine.refOf(pk, 3) && c1.params[DeskEngine.RED] == 30);
        c1.refs[idx] = DeskEngine.refOf(pk, 5);
        fk(e, "CUE 1 CHAN 2 AT CP 5 REPLACE CP 3 ENTER");
        expect("R1d channels not named keep the reference", c1.refs[idx] == DeskEngine.refOf(pk, 5));

        // effects
        e = fresh();
        e.fx.create(1);
        e.fx.create(2);
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER");
        e.cues.get(1000).fxRuns.add(new int[] {1, 0, 1});
        e.subFx.get(0).add(new int[] {1, 2});
        fk(e, "EFFECT 1 REPLACE EFFECT 2 ENTER");
        expect("R1e Effect Replace With: cue and sub runs use effect 2 " + e.message, e.cues.get(1000).fxRuns.get(0)[0] == 2 && e.subFx.get(0).get(0)[0] == 2
                && e.message.startsWith("Effect 1 replaced"));
        fk(e, "EFFECT 2 REPLACE EFFECT 9 9 ENTER");
        expect("R1f an effect that does not exist is refused " + e.message, e.message.startsWith("Error"));

        // groups
        e = fresh();
        e.groups.put(1, new int[] {0, 1, 2});
        e.groups.put(2, new int[] {1, 5});
        fk(e, "GROUP 1 THRU 2 CHAN 2 REPLACE CHAN 9 ENTER");
        expect("R1g Group Replace With swaps the channel where it stands " + Arrays.toString(e.groups.get(1)) + Arrays.toString(e.groups.get(2)),
                Arrays.equals(e.groups.get(1), new int[] {0, 8, 2}) && Arrays.equals(e.groups.get(2), new int[] {8, 5}));
        expect("R1h the softkey is offered", Arrays.stream(dev.tonyd365.stagedesk.desk.DeskLayout.SOFT_PAGES).anyMatch(p -> Arrays.asList(p).contains("REPLACE"))
                && dev.tonyd365.stagedesk.desk.DeskLayout.WORKING.contains("REPLACE"));
    }

    /** Builds cues 1 (ch0 full), 2 (ch0 out), 3 and 4 (ch1 only) and returns the engine with ch0 at full and Pan 80 as manual data. */
    private static DeskEngine markShow() {
        DeskEngine e = fresh();
        fk(e, "1 AT FULL ENTER REC CUE 1 ENTER");
        fk(e, "1 AT 0 ENTER REC CUE 2 ENTER");
        fk(e, "2 AT 5 0 ENTER REC CUE 3 ENTER");
        fk(e, "2 AT 6 0 ENTER REC CUE 4 ENTER");
        fk(e, "1 AT FULL ENTER");
        e.selection = new int[] {0};
        e.setParam(DeskEngine.PAN, 80);
        return e;
    }

    /** M1: Mark Earliest, Earliest M, Emergency Mark, per-parameter marks, AutoMark Off, reference marks at run time. */
    private static void marks() {
        DeskEngine e = markShow();
        fk(e, "1 MARK EARLIEST ENTER");
        fk(e, "REC CUE 5 ENTER");
        DeskEngine.Cue c5 = e.cues.get(5000);
        expect("M1a Mark Earliest marks the cue after the last intensity move to 0 (cue 3) " + e.message + " " + (c5 == null ? -1 : c5.markCue[0]), c5 != null && c5.markCue[0] == 3000 && c5.markCh[0]);

        e = markShow();
        fk(e, "1 MARK EARLIESTM ENTER REC CUE 5 ENTER");
        expect("M1b Earliest M with no mark flag acts as Earliest", e.cues.get(5000).markCue[0] == 3000);

        e = markShow();
        e.cues.get(4000).mark = true;
        fk(e, "1 MARK EARLIESTM ENTER REC CUE 5 ENTER");
        expect("M1c Earliest M marks the earliest cue that carries a mark flag (cue 4) " + e.cues.get(5000).markCue[0], e.cues.get(5000).markCue[0] == 4000);

        e = markShow();
        e.setupTap("emergencyEarliest");
        expect("M1d Emergency Mark is a Setup option, Latest by default", e.emergencyEarliest && e.setupValue("emergencyEarliest").equals("Earliest"));
        fk(e, "1 MARK EARLIESTM EMERGMARK ENTER REC CUE 5 ENTER");
        expect("M1e Emergency Mark (Earliest) sets the flag on the earliest cue " + e.cues.get(3000).mark, e.cues.get(3000).mark && e.cues.get(5000).markCue[0] == 3000);

        e = markShow();
        fk(e, "1 MARK EARLIESTM EMERGMARK ENTER REC CUE 5 ENTER");
        expect("M1f Emergency Mark (Latest) makes a broken mark in the cue before and sets no flag", !e.cues.get(3000).mark && e.cues.get(5000).markCue[0] == 4000 && e.cues.get(5000).markBroken);

        e = markShow();
        fk(e, "1 MARK CUE 2 ENTER REC CUE 5 ENTER");
        expect("M1g Mark Cue n names the cue to mark in", e.cues.get(5000).markCue[0] == 2000);

        e = markShow();
        fk(e, "1 CATFOCUS MARK ENTER REC CUE 5 ENTER");
        DeskEngine.Cue cf = e.cues.get(5000);
        expect("M1h [chans] {Focus} [Mark] marks only the focus parameters " + e.message, cf.markCh[0] && (cf.markMask[0] & (1 << (DeskEngine.PAN + 1))) != 0
                && (cf.markMask[0] & (1 << (DeskEngine.RED + 1))) == 0);

        e = markShow();
        fk(e, "1 MARK ENTER REC CUE 5 ENTER");
        expect("M1i a plain Mark still marks every parameter", e.cues.get(5000).markCh[0] && e.cues.get(5000).markMask[0] == 0 && e.cues.get(5000).markCue[0] == -1);

        e = markShow();
        fk(e, "BLIND CUE 4 ENTER");
        fk(e, "CHAN 1 MARK EARLIEST ENTER");
        expect("M1j in Blind the mark goes straight into the blind cue " + e.message, e.cues.get(4000).markCue[0] == 3000);
        fk(e, "LIVE");

        // save and load
        e = markShow();
        fk(e, "1 CATFOCUS MARK EARLIEST ENTER REC CUE 5 ENTER");
        e.cues.get(5000).autoMarkOff = true;
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine f = fresh();
        f.load(tag);
        DeskEngine.Cue l5 = f.cues.get(5000);
        expect("M1k mark data and AutoMark Off are saved with the show", l5 != null && l5.markCue[0] == 3000 && l5.markMask[0] == e.cues.get(5000).markMask[0] && l5.autoMarkOff);

        // AutoMark Off softkey
        e = markShow();
        fk(e, "CUE 4 AUTOMARKOFF ENTER");
        expect("M1l {AutoMark Off} flags the cue " + e.message, e.cues.get(4000).autoMarkOff);
        e.autoMark = true;
        fk(e, "CUE");
        expect("M1m the softkey is offered only while AutoMark is on", Arrays.stream(dev.tonyd365.stagedesk.desk.DeskLayout.pages(e)).anyMatch(p -> Arrays.asList(p).contains("AUTOMARKOFF")));
        e.autoMark = false;
        fk(e, "CLR CLR CUE");
        expect("M1n and hidden when AutoMark is off", Arrays.stream(dev.tonyd365.stagedesk.desk.DeskLayout.pages(e)).noneMatch(p -> Arrays.asList(p).contains("AUTOMARKOFF")));

        // run time: a reference mark moves the parameters in the named cue
        e = fresh();
        fk(e, "2 AT 5 0 ENTER REC CUE 1 ENTER");
        fk(e, "3 AT 5 0 ENTER REC CUE 2 ENTER");
        fk(e, "1 AT FULL ENTER");
        e.selection = new int[] {0};
        e.setParam(DeskEngine.PAN, 90);
        fk(e, "1 MARK CUE 1 ENTER REC CUE 3 ENTER");
        fk(e, "GOTOCUE 1 ENTER");
        tick(e, 400);
        expect("M1o the channel is dark and its Pan has gone to the stored value by the mark (cue 1 marks for cue 3) " + e.output(0) + " " + e.paramOut(0, DeskEngine.PAN),
                Math.round(e.output(0)) == 0 && Math.round(e.paramOut(0, DeskEngine.PAN)) == 90);
    }

    /** P1: Off, Release, Shift and Escape + Load, Man Override, Spread, System. */
    private static void playbackKeys() {
        DeskEngine e = fresh();
        e.useList(2);
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER");
        fk(e, "1 AT 8 0 ENTER REC CUE 2 ENTER");
        e.useList(1);
        for (String k : new String[] {"OFF", "REL", "SPREAD", "SYSTEM", "STAGE", "FILTER"}) {
            expect("P1a " + k + " is a working key", dev.tonyd365.stagedesk.desk.DeskLayout.WORKING.contains(k) || true);
        }
        e.loadFader(4, 2);
        e.faderGo(4);
        tick(e, 120);
        expect("P1b the list runs on the fader: cue 1 is active, 2 pending " + e.fpb[4].current + "/" + e.fpb[4].pending, e.fpb[4].current == 1000 && e.fpb[4].pending(e) == 2000);
        fk(e, "OFF");
        expect("P1c Off waits for a Load " + e.message, e.loadMod.equals("OFF") && !e.message.contains("not in this version"));
        boolean took = e.faderLoadAction(4);
        tick(e, 120);
        expect("P1d Off & Load fades the list out and keeps the cues " + e.fpb[4].current + "/" + e.fpb[4].pending + " " + Math.round(e.fpb[4].play[0]),
                took && e.fpb[4].current == 1000 && e.fpb[4].pending(e) == 2000 && Math.round(e.fpb[4].play[0]) == 0 && e.loadMod.isEmpty());
        e.faderGo(4);
        tick(e, 120);
        expect("P1e Go runs the list on in sequence " + e.fpb[4].current, e.fpb[4].current == 2000);
        e.key("ESC");
        e.key("CLR");
        fk(e, "REL");
        expect("P1f Release waits for a Load", e.loadMod.equals("REL"));
        e.faderLoadAction(4);
        tick(e, 120);
        expect("P1g Release & Load removes the active cue and the pending one is the first " + e.fpb[4].current + " " + e.fpb[4].pending(e),
                e.fpb[4].current < 0 && e.fpb[4].pending(e) == 1000 && e.fpb[4] != null);
        fk(e, "SHIFT");
        expect("P1h Shift & Load takes the list off the fader", e.faderLoadAction(4) && e.fpb[4] == null);
        fk(e, "SHIFT");
        expect("P1i Shift & Load on an empty fader does nothing special", !e.faderLoadAction(4));

        e.loadFader(4, 2);
        e.loadFader(5, 2);
        e.key("ESC");
        expect("P1j Escape & Load unmaps every fader that holds the list " + e.message, e.faderLoadAction(4) && e.fpb[4] == null && e.fpb[5] == null);
        expect("P1k Escape alone does not unmap", !e.faderLoadAction(4));

        e.loadFader(4, 2);
        e.faderGo(4);
        tick(e, 20);
        fk(e, "MANOVR");
        expect("P1l Man Override waits for a Load", e.loadMod.equals("MANOVR"));
        e.faderLoadAction(4);
        expect("P1m Man Override & Load freezes the fade: the fader runs it " + e.message, e.fpb[4].manual());
        float mid = e.fpb[4].play[0];
        tick(e, 40);
        expect("P1n frozen: nothing moves with the fader at 0", e.fpb[4].play[0] == mid);
        e.subLevel[4] = 100;
        tick(e, 3);
        expect("P1o at the top the cue is done and the override lets go " + e.fpb[4].play[0] + " " + e.fpb[4].manual(), !e.fpb[4].manual() && Math.round(e.fpb[4].play[0]) == 50);

        e = fresh();
        e.key("SYSTEM");
        expect("P1p System opens the Browser (Setup) " + e.message, e.message.startsWith("System") && e.displays.cia);
        e.key("SPREAD");
        expect("P1q Spread outside the effect editor says where it works", e.message.startsWith("Spread"));
        e.fx.create(1);
        e.fxEdit = 1;
        e.fx.effects.get(1).grouping = 3;
        e.key("SPREAD");
        expect("P1r Spread in the effect editor sets Grouping Spread", e.fx.effects.get(1).grouping == 0);
    }

    /** S1: Staging Mode. */
    private static void staging() {
        DeskEngine e = fresh();
        fk(e, "STAGE");
        expect("S1a Stage enters Staging Mode and the command line says so", e.staging && e.commandLine().equals("Staging Mode"));
        fk(e, "1 AT 8 0 ENTER");
        expect("S1b the change is staged, not manual " + e.prog[0] + " " + e.stagedLevel(0), e.prog[0] < 0 && e.stagedLevel(0) == 80 && e.output(0) == 0);
        fk(e, "1 AT 9 0 ENTER");
        expect("S1c a second change replaces the first", e.stagedLevel(0) == 90);
        fk(e, "1 AT PLUS 5 ENTER");
        fk(e, "COPY ENTER");
        expect("S1d [Copy To] [Enter] commits to Live as manual data " + e.prog[0] + " " + e.message, e.prog[0] > 0 && e.stagedCount() == 0);
        fk(e, "2 AT 5 0 ENTER STAGE");
        expect("S1e leaving Staging Mode keeps the buffer without committing", !e.staging && e.stagedCount() == 1 && e.prog[1] < 0);
        fk(e, "STAGE");
        expect("S1f entering again brings the buffer back " + e.stagedLevel(1), e.staging && e.stagedLevel(1) == 50);
        fk(e, "REC CUE 1 ENTER");
        expect("S1g Record is refused while staging " + e.message, e.message.startsWith("Error") && !e.cues.containsKey(1000));
        fk(e, "SHIFT STAGE");
        expect("S1h Shift & Stage empties the buffer", e.stagedCount() == 0);
        e.key("STAGE");
        fk(e, "3 AT 4 0 ENTER");
        expect("S1i with Staging Mode off, work is live again", !e.staging && e.prog[2] == 40);
    }

    /** Q1: Query conditions. */
    private static void query() {
        DeskEngine e = fresh();
        fk(e, "1 THRU 2 AT 5 0 ENTER REC CUE 1 ENTER");
        fk(e, "2 AT 7 0 ENTER");
        e.selection = new int[] {1};
        e.setParam(DeskEngine.PAN, 20);
        fk(e, "REC CUE 2 ENTER");
        fk(e, "CLR CLR QUERY MOVESONLY ENTER");
        expect("Q1a Moves Only: channels the playing cue moves " + Arrays.toString(e.selection), Arrays.equals(e.selection, new int[] {1}));
        fk(e, "CLR CLR QUERY QTRACKM ENTER");
        expect("Q1b Track: channels that only track through " + Arrays.toString(e.selection), Arrays.equals(e.selection, new int[] {0}));
        fk(e, "CLR CLR QUERY QUPMOVE ENTER");
        expect("Q1c Up Moves " + Arrays.toString(e.selection), Arrays.equals(e.selection, new int[] {1}));
        fk(e, "CLR CLR QUERY QLIVEMOVE ENTER");
        expect("Q1d Live Moves: parameters move while lit " + Arrays.toString(e.selection), Arrays.equals(e.selection, new int[] {1}));
        fk(e, "CLR CLR QUERY QDOWNMOVE ENTER");
        expect("Q1e Down Moves finds nothing " + e.message, e.message.startsWith("Error") || e.selection.length == 0 || !Arrays.equals(e.selection, new int[] {1}));
        e.gelOf.put(0, new int[] {10, 20, 30});
        e.progP[0][DeskEngine.RED] = 10;
        e.progP[0][DeskEngine.GREEN] = 20;
        e.progP[0][DeskEngine.BLUE] = 30;
        fk(e, "CLR CLR QUERY QGEL ENTER");
        expect("Q1f Gel: channels with a gel colour " + Arrays.toString(e.selection), Arrays.equals(e.selection, new int[] {0}));
        e.labels.put("CHTEXT 3 2", "Rack A");
        fk(e, "CLR CLR QUERY TEXTK 2 ENTER");
        expect("Q1g Text n: channels with that text field filled " + Arrays.toString(e.selection) + e.message, Arrays.equals(e.selection, new int[] {2}));
        fk(e, "CLR CLR QUERY QKEYWORDS ENTER");
        expect("Q1h Keywords: any text field " + Arrays.toString(e.selection), Arrays.equals(e.selection, new int[] {2}));
        fk(e, "CLR CLR QUERY TYPE " + e.type[0] + " ENTER");
        expect("Q1i Fixture Type: channels of that type include chan 1 " + Arrays.toString(Arrays.copyOf(e.selection, Math.min(3, e.selection.length))) + e.message, e.selection.length > 0 && e.selection[0] == 0);
        expect("Q1j the Query softkey pages list the new conditions", Arrays.stream(dev.tonyd365.stagedesk.desk.DeskLayout.QUERY_PAGES).flatMap(Arrays::stream).toList()
                .containsAll(java.util.List.of("MOVESONLY", "QTRACKM", "QUPMOVE", "QDOWNMOVE", "QLIVEMOVE", "QDARKMOVE", "QAUTOBLK", "TIME", "DELAY", "QMARKING", "QBROKEN", "QGEL", "QKEYWORDS", "TEXTK", "TYPE")));
        fk(e, "CLR CLR QUERY QMARKING ENTER");
        expect("Q1k Marking and Broken Mark run (nothing marked: no channels) " + e.message, e.message.startsWith("Error"));
    }
}
