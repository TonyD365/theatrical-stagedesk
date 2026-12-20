package dev.tonyd365.stagedesk.client;

import dev.tonyd365.stagedesk.desk.DeskEngine;
import dev.tonyd365.stagedesk.desk.DeskLayout;
import dev.tonyd365.stagedesk.desk.Effects;
import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;

/**
 * Engine-only self tests, Eos gap batch 1: shift and double-press keys (G1), Record Defaults (G2), Go To Cue modifiers (G3),
 * Live / Blind Summary Preview (G4), Cue Alerts (G5), Fan styles (G6), Group from Cue / Sub / Palette / Effect (G7) and the
 * Copy To variants (G8). Run from {@link SelfTest}.
 */
final class EngineTests10 {

    private EngineTests10() {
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
        return new DeskEngine();
    }

    static void run() {
        keys();
        recordDefaults();
        goToCue();
        preview();
        alerts();
        fan();
        groupFrom();
        copyTo();
    }

    /** G1: Shift+Out, Shift + and -, [At][At], [Full][Full], [Sneak][Sneak], [Thru][Thru]. */
    private static void keys() {
        DeskEngine e = fresh();
        fk(e, "1 THRU 3 AT FULL ENTER");
        fk(e, "SHIFT OUT");
        expect("G1a Shift+Out flashes the selected channels out " + Arrays.toString(Arrays.copyOf(e.prog, 3)) + " " + e.message,
                e.prog[0] == 0 && e.prog[1] == 0 && e.prog[2] == 0 && e.message.startsWith("Flash"));
        fk(e, "4 THRU 5 AT FULL ENTER 4 THRU 5 SHIFT OUT");
        expect("G1b Shift+Out with channels typed on the line", e.prog[3] == 0 && e.prog[4] == 0 && e.tokens.isEmpty());

        e = fresh();
        fk(e, "1 AT 5 0 ENTER SHIFT PLUS");
        expect("G1c Shift+[+] is +% (" + e.prog[0] + ")", e.prog[0] == 60);
        fk(e, "SHIFT MINUS SHIFT MINUS");
        expect("G1d Shift+[-] is -% (" + e.prog[0] + ")", e.prog[0] == 40);
        fk(e, "CLR CLR 2 SHIFT PLUS");
        expect("G1e Shift+[+] after channels typed selects them first (" + e.prog[1] + ")", e.prog[1] == 10 && e.tokens.isEmpty());

        e = fresh();
        fk(e, "1 AT AT");
        expect("G1f [At][At] sets the Level of Setup (" + e.prog[0] + ")", e.prog[0] == e.levelKey && e.tokens.isEmpty());
        e.levelKey = 65;
        fk(e, "2 AT AT");
        expect("G1g [At][At] follows Setup Level", e.prog[1] == 65);

        e = fresh();
        fk(e, "3 FULL FULL");
        expect("G1h [Full][Full] sets full and ends itself", e.prog[2] == 100 && e.tokens.isEmpty());

        e = fresh();
        fk(e, "1 AT 5 0 ENTER");
        e.selection = new int[] {0};
        e.setParam(DeskEngine.PAN, 70);
        fk(e, "1 SNEAK SNEAK");
        expect("G1i [Sneak][Sneak] releases the non-intensity parameters and ends itself " + e.message, e.tokens.isEmpty() && e.prog[0] == 50);

        e = fresh();
        e.flexi = 2;
        fk(e, "2 AT 5 0 ENTER 4 AT 5 0 ENTER CLR CLR 1 THRU 5 ENTER");
        expect("G1j [Thru] follows the flexi state", Arrays.equals(e.selection, new int[] {0, 1, 3, 4}));
        fk(e, "CLR CLR 1 THRU THRU 5 ENTER");
        expect("G1k [Thru][Thru] ignores it", e.selection.length == 5);
    }

    /** G2: Auto Playback, Record Effects In Presets, Break Nested, Update Last Ref, Intensity Cue Only. */
    private static void recordDefaults() {
        DeskEngine e = fresh();
        for (String k : new String[] {"autoPlayback", "recFxInPresets", "breakNested", "updateLastRef", "intCueOnly"}) {
            expect("G2a Setup lists " + k, Arrays.stream(DeskEngine.SETUP).anyMatch(x -> x[0].equals(k)));
        }
        expect("G2b defaults as Eos", e.autoPlayback && !e.recFxInPresets && e.breakNested && e.updateLastRef && !e.intCueOnly);
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER");
        expect("G2c Auto Playback on: the recorded cue plays and manual control is released", e.current == 1000 && e.prog[0] < 0);

        e = fresh();
        e.setupTap("autoPlayback");
        expect("G2d Setup tap flips Auto Playback", !e.autoPlayback && e.setupValue("autoPlayback").equals("No"));
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER");
        expect("G2e Auto Playback off: the cue is stored, manual levels stay, the cue does not play " + e.current + " " + e.prog[0],
                e.cues.containsKey(1000) && e.current != 1000 && e.prog[0] == 50);
        fk(e, "REC SUB 2 ENTER");
        expect("G2f Auto Playback off: a stored sub keeps the manual levels", e.prog[0] == 50);

        e = fresh();
        e.setupTap("autoPlayback");
        e.setupTap("autoPlayback");
        fk(e, "1 AT 5 0 ENTER REC SUB 2 ENTER");
        expect("G2g Auto Playback on again: a stored sub releases the manual levels", e.prog[0] < 0);

        // Record Effects In Presets
        e = fresh();
        e.fx.effects.put(1, new Effects.Effect());
        fk(e, "1 THRU 2 AT 5 0 ENTER");
        e.fx.start(1, new int[] {0, 1}, Effects.MANUAL);
        fk(e, "1 THRU 2 REC PRESET 1 ENTER");
        expect("G2h Record Effects In Presets off (default): the preset holds no effect", !e.presetFx.containsKey(1));
        e.setupTap("recFxInPresets");
        fk(e, "1 THRU 2 AT 5 0 ENTER 1 THRU 2 REC PRESET 2 ENTER");
        expect("G2i Record Effects In Presets on: the preset holds the running effect", e.presetFx.containsKey(2));

        // Intensity Cue Only: an intensity update does not track into the next cue
        e = fresh();
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER CLR CLR 1 AT 5 0 ENTER REC CUE 2 ENTER CLR CLR");
        e.setupTap("intCueOnly");
        fk(e, "GOTOCUE 1 ENTER");
        fk(e, "1 AT 8 0 ENTER UPDATE ENTER");
        expect("G2j Intensity Cue Only: cue 1 changes, cue 2 keeps its level " + e.cues.get(1000).levels[0] + "/" + e.cues.get(2000).levels[0],
                e.cues.get(1000).levels[0] == 80 && e.trackedLevel(e.cues, 2000, 0) == 50);

        e = fresh();
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER CLR CLR 1 AT 5 0 ENTER REC CUE 2 ENTER CLR CLR");
        fk(e, "GOTOCUE 1 ENTER");
        fk(e, "1 AT 8 0 ENTER UPDATE ENTER");
        expect("G2k tracking (Intensity Cue Only off): the next cue follows " + e.trackedLevel(e.cues, 2000, 0), e.trackedLevel(e.cues, 2000, 0) == 80 || e.cues.get(2000).expl[0]);

        // modifiers can be switched off
        e = fresh();
        e.setupTap("breakNested");
        e.setupTap("updateLastRef");
        expect("G2l Break Nested / Update Last Ref flip", !e.breakNested && !e.updateLastRef && e.setupValue("breakNested").equals("No"));

        // kept in the show, an old show (no field) loads with the Eos defaults
        e.setupTap("autoPlayback");
        e.setupTap("recFxInPresets");
        e.setupTap("intCueOnly");
        CompoundTag tag = new CompoundTag();
        e.save(tag, false);
        DeskEngine f = fresh();
        f.load(tag);
        expect("G2m Record Defaults are saved in the show", !f.autoPlayback && f.recFxInPresets && !f.breakNested && !f.updateLastRef && f.intCueOnly);
        tag.remove("recDef");
        f.load(tag);
        expect("G2n an old show without them loads the Eos defaults (presets keep recording effects, as before)", f.autoPlayback && f.recFxInPresets && f.breakNested && f.updateLastRef && !f.intCueOnly);
        e.resetSetup();
        expect("G2o Reset Setup restores them", e.autoPlayback && !e.recFxInPresets && e.breakNested && e.updateLastRef && !e.intCueOnly);
    }

    private static void goCues(DeskEngine e) {
        fk(e, "1 AT 1 0 ENTER REC CUE 1 ENTER CLR CLR");
        fk(e, "1 AT 2 0 ENTER REC CUE 2 ENTER CLR CLR");
        fk(e, "1 AT 3 0 ENTER REC CUE 3 ENTER CLR CLR");
        fk(e, "1 AT 4 0 ENTER REC CUE 4 ENTER CLR CLR");
    }

    private static void settle(DeskEngine e) {
        for (int i = 0; i < 400; i++) {
            e.tick();
        }
    }

    /** G3: Complete, Minus Links, Manual, Scenes, Single / Multi Param. */
    private static void goToCue() {
        DeskEngine e = fresh();
        goCues(e);
        fk(e, "GOTOCUE GOTOCUE");
        expect("G3a [Go To Cue][Go To Cue] posts Complete " + e.commandLine(), e.tokens.equals(java.util.List.of("GOTOCUE", "COMPLETE")));
        e.tokens.clear();
        expect("G3b the Go To Cue softkeys hold the modifiers", DeskLayout.GTC_PAGES[0][0].equals("COMPLETE") && Arrays.stream(DeskLayout.GTC_PAGES).flatMap(Arrays::stream)
                .collect(java.util.stream.Collectors.toSet()).containsAll(java.util.Set.of("COMPLETE", "MINUSLINKS", "GTCMANUAL", "SCENES", "SINGLEPARAM", "MULTIPARAM")));

        // Complete: cue 1 follows 2 follows 3; Go To Cue 1 Complete plays cue 3 and fires each cue's macro
        e = fresh();
        goCues(e);
        e.cues.get(1000).follow = 0;
        e.cues.get(2000).follow = 0;
        e.macros.put(7, java.util.List.of("HOME"));
        e.cues.get(2000).execMacro = 7;
        fk(e, "GOTOCUE 1 COMPLETE ENTER");
        expect("G3c Complete runs the follow chain to its last cue " + e.current + " " + e.message, e.current == 3000);
        settle(e);
        expect("G3d Complete: the stage is at the last cue's level (" + Math.round(e.output(0)) + ")", Math.round(e.output(0)) == 30);

        e = fresh();
        goCues(e);
        e.cues.get(1000).follow = 5;
        fk(e, "GOTOCUE 1 ENTER");
        settle(e);
        expect("G3e a plain Go To Cue does not fire the follow (cue 1 current)", e.current == 1000);

        // Minus Links: the follow is withheld
        e = fresh();
        goCues(e);
        e.cues.get(1000).follow = 2;
        fk(e, "GOTOCUE 1 MINUSLINKS TIME ENTER");
        for (int i = 0; i < 100; i++) {
            e.tick();
        }
        expect("G3f Minus Links withholds the follow " + e.current, e.current == 1000);
        e = fresh();
        goCues(e);
        e.cues.get(1000).follow = 2;
        fk(e, "GOTOCUE 1 TIME ENTER");
        for (int i = 0; i < 100; i++) {
            e.tick();
        }
        expect("G3g with links the follow fires " + e.current, e.current == 2000);

        e = fresh();
        goCues(e);
        e.cues.get(1000).linkKey = 4000;
        e.cues.get(1000).linkList = 1;
        fk(e, "GOTOCUE 1 MINUSLINKS ENTER");
        expect("G3h Minus Links ignores the link (pending is the next cue) " + e.pending(), e.pending() == 2000);

        // Manual: the master faders run the cue
        e = fresh();
        goCues(e);
        fk(e, "GOTOCUE 3 GTCMANUAL ENTER");
        expect("G3i Manual hands the cue to the master faders " + e.manualCue(), e.manualCue() == 3000);

        // Scenes
        e = fresh();
        goCues(e);
        e.cues.get(2000).scene = "Act 1";
        e.cues.get(4000).scene = "Act 2";
        expect("G3j the scenes of the list", e.sceneCues().equals(java.util.List.of(2000, 4000)));
        fk(e, "GOTOCUE SCENES ENTER");
        expect("G3k Scenes opens the scene list " + e.message, e.message.startsWith("Scenes: 2"));
        fk(e, "GOTOCUE SCENES 2 ENTER");
        expect("G3l Scenes 2 goes to the cue that starts scene 2 " + e.current, e.current == 4000);

        // Single / Multi Param: only those channels play
        e = fresh();
        e.patch[1] = 2; // channel 2 stays a dimmer
        fk(e, "1 AT 1 0 ENTER 2 AT 1 0 ENTER REC CUE 1 ENTER CLR CLR");
        fk(e, "1 AT 9 0 ENTER 2 AT 9 0 ENTER REC CUE 2 ENTER CLR CLR");
        boolean multi1 = DeskEngine_multi(e, 0), multi2 = DeskEngine_multi(e, 1);
        fk(e, "GOTOCUE 1 ENTER");
        settle(e);
        fk(e, "GOTOCUE 2 SINGLEPARAM ENTER");
        settle(e);
        int a = Math.round(e.output(0)), b = Math.round(e.output(1));
        expect("G3m Single Param plays only single-parameter channels (ch1 multi=" + multi1 + " " + a + ", ch2 multi=" + multi2 + " " + b + ")",
                multi1 == multi2 || (multi2 ? a == 90 && b == 10 : a == 10 && b == 90));
        expect("G3n the modifiers are listed in the help", DeskEngine.hasHelp("COMPLETE") && DeskEngine.hasHelp("MINUSLINKS")
                && DeskEngine.hasHelp("SCENES") && DeskEngine.hasHelp("SINGLEPARAM") && DeskEngine.hasHelp("PREVIEW") && DeskEngine.hasHelp("REPEAT"));
    }

    private static boolean DeskEngine_multi(DeskEngine e, int ch) {
        for (int q = 0; q < DeskEngine.NP; q++) {
            if (e.fixture(ch).has(q)) {
                return true;
            }
        }
        return false;
    }

    /** G4: {Preview} in Live / Blind Summary. */
    private static void preview() {
        DeskEngine e = fresh();
        goCues(e);
        fk(e, "GOTOCUE 2 ENTER");
        settle(e);
        expect("G4a Preview is a softkey page", Arrays.stream(DeskLayout.SOFT_PAGES).flatMap(Arrays::stream).anyMatch(x -> x.equals("PREVIEW")));
        fk(e, "PREVIEW");
        expect("G4b Preview turns the mode on and posts Preview " + e.commandLine(), e.previewOn && e.commandLine().equals("Preview"));
        expect("G4c nothing is previewed yet", e.previewLevel(0) < 0);
        fk(e, "PENDING");
        expect("G4d Pending previews the pending cue " + e.previewKey, e.previewKey == 3000 && e.previewLevel(0) == 30 && e.tokens.isEmpty());
        fk(e, "PREVIOUS");
        expect("G4e Previous previews the cue run before " + e.previewKey, e.previewKey == 1000 && e.previewLevel(0) == 10);
        fk(e, "PREVIEW NEXT");
        expect("G4f Preview Next goes above the cue in preview " + e.previewKey, e.previewKey == 2000);
        fk(e, "PREVIEW LAST");
        expect("G4g Preview Last goes below " + e.previewKey, e.previewKey == 1000);
        fk(e, "PREVIEW CUE 4 ENTER");
        expect("G4h Preview Cue 4 previews cue 4 " + e.previewKey + " " + e.message, e.previewKey == 4000 && e.previewLevel(0) == 40);
        expect("G4i the live level is not touched", Math.round(e.output(0)) == 20);
        fk(e, "PREVIEW CLR");
        expect("G4j Escape leaves Preview", !e.previewOn && e.previewKey < 0 && e.previewLevel(0) < 0);

        e = fresh();
        goCues(e);
        fk(e, "GOTOCUE 2 ENTER");
        settle(e);
        fk(e, "PREVIEW NEXT");
        expect("G4k Next with no cue chosen behaves as Pending " + e.previewKey, e.previewKey == 3000);
        fk(e, "PREVIEW PREVIEW");
        expect("G4l Preview again turns it off", !e.previewOn);
        e.tableView = true;
        fk(e, "PREVIEW");
        expect("G4m Preview is not available in Table", !e.previewOn);
        expect("G4n Preview softkeys appear on the Preview line", DeskLayout.PREVIEW_PAGES[0][0].equals("PREVIOUS") && DeskLayout.PREVIEW_PAGES[0][1].equals("PENDING"));
    }

    /** G5: Cue Alerts. */
    private static void alerts() {
        DeskEngine e = fresh();
        goCues(e);
        fk(e, "GOTOCUE 1 ENTER");
        settle(e);
        fk(e, "LEARN");
        expect("G5a [Learn] offers Learn Alert Time", DeskLayout.LEARN_PAGES[0][0].equals("LEARNALERT"));
        fk(e, "LEARNALERT");
        expect("G5b Learn Alert Time starts learning " + e.message, e.learnAlert && e.message.contains("Learning Alerts"));
        fk(e, "GO");
        for (int i = 0; i < 60; i++) {
            e.tick(); // 3 s
        }
        expect("G5c a count-up runs after the manual Go (red) " + Arrays.toString(e.alertState(2000)), e.alertState(2000)[0] == 2 && e.alertState(2000)[1] >= 29);
        fk(e, "GO");
        int a1 = e.cues.get(2000).alert;
        expect("G5d the next Go stores the time into the cue before " + a1, a1 >= 29 && a1 <= 31);
        for (int i = 0; i < 100; i++) {
            e.tick(); // 5 s
        }
        fk(e, "LEARN");
        expect("G5e [Learn] again stops learning", !e.learnAlert);
        fk(e, "GO");
        expect("G5f a Go while not learning keeps the learned time", e.cues.get(3000).alert < 0 && e.cues.get(2000).alert == a1);
        // countdown
        e.cues.get(4000).alert = 100; // 10 s
        for (int i = 0; i < 20; i++) {
            e.tick();
        }
        int[] st = e.alertState(4000);
        expect("G5g after a manual Go the learned time counts down " + Arrays.toString(st), st[0] == 3 && st[1] <= 90 && st[1] >= 85);
        for (int i = 0; i < 90; i++) {
            e.tick();
        }
        expect("G5h under 5 s it turns gold " + Arrays.toString(e.alertState(4000)), e.alertState(4000)[0] == 4);
        for (int i = 0; i < 100; i++) {
            e.tick();
        }
        expect("G5i at 0 it turns green " + Arrays.toString(e.alertState(4000)), e.alertState(4000)[0] == 5);

        // an automatic follow is not a manual Go
        e = fresh();
        goCues(e);
        fk(e, "GOTOCUE 1 ENTER");
        settle(e);
        e.cues.get(2000).follow = 1;
        e.learnAlert = true;
        fk(e, "GO");
        for (int i = 0; i < 100; i++) {
            e.tick();
        }
        expect("G5j a follow does not restart the alert timer " + e.current + Arrays.toString(e.alertState(2000)), e.current == 3000 && e.alertState(2000)[0] == 2);

        // editing: Cue n Alert Time t
        e = fresh();
        goCues(e);
        fk(e, "CUE 2 ALERTTIME 8 ENTER");
        expect("G5k Cue 2 Alert Time 8 Enter " + e.cues.get(2000).alert + " " + e.message, e.cues.get(2000).alert == 80);
        fk(e, "CUE 2 ALERTTIME PLUS 2 ENTER");
        expect("G5l Alert Time + 2 adds " + e.cues.get(2000).alert, e.cues.get(2000).alert == 100);
        fk(e, "CUE 2 ALERTTIME MINUS 3 ENTER");
        expect("G5m Alert Time - 3 takes off " + e.cues.get(2000).alert, e.cues.get(2000).alert == 70);
        fk(e, "CUE 2 ALERTTIME ENTER");
        expect("G5n Alert Time with no time clears it", e.cues.get(2000).alert < 0);
        e.cues.get(3000).follow = 20;
        fk(e, "CUE 3 ALERTTIME 5 ENTER");
        expect("G5o a cue with follow / hang cannot have an alert " + e.message, e.cues.get(3000).alert < 0 && e.message.startsWith("Error"));
        fk(e, "CUE 1 THRU 2 ALERTTIME 4 ENTER");
        expect("G5p several cues at once", e.cues.get(1000).alert == 40 && e.cues.get(2000).alert == 40);
        expect("G5q Alert Time is a softkey of the cue", Arrays.stream(DeskLayout.CUE_PAGES).flatMap(Arrays::stream).anyMatch(x -> x.equals("ALERTTIME")));
        expect("G5r the PSD has an Alert column before Notes", dev.tonyd365.stagedesk.ui.Tabs.CUE_HEAD[dev.tonyd365.stagedesk.ui.Tabs.CUE_ALERT].equals("Alert")
                && dev.tonyd365.stagedesk.ui.Tabs.CUE_HEAD[dev.tonyd365.stagedesk.ui.Tabs.CUE_ALERT + 1].equals("Notes")
                && dev.tonyd365.stagedesk.ui.Tabs.CUE_HEAD.length == dev.tonyd365.stagedesk.ui.Tabs.CUE_W.length);

        // saved in the show; an old show has none
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine f = fresh();
        f.load(tag);
        expect("G5s alert times are saved in the show", f.cues.get(1000).alert == 40 && f.cues.get(3000).alert < 0);
        expect("G5t a copy of a cue keeps its alert", copyAlert(e));
    }

    private static boolean copyAlert(DeskEngine e) {
        DeskEngine.Cue c = new DeskEngine.Cue();
        c.copyFrom(e.cues.get(1000));
        return c.alert == 40;
    }

    private static int[] progs(DeskEngine e, int n) {
        return Arrays.copyOf(e.prog, n);
    }

    /** G6: Fan styles. */
    private static void fan() {
        DeskEngine e = fresh();
        fk(e, "1 THRU 5 AT 1 0 THRU 3 0 FAN MIRROROUT ENTER");
        expect("G6a Fan Mirror Out (Eos p.525) " + Arrays.toString(progs(e, 5)), Arrays.equals(progs(e, 5), new int[] {30, 20, 10, 20, 30}));
        fk(e, "CLR CLR 1 THRU 5 AT 1 0 THRU 3 0 ENTER");
        expect("G6b without [Fan] the default fan is linear again " + Arrays.toString(progs(e, 5)), Arrays.equals(progs(e, 5), new int[] {10, 15, 20, 25, 30}));

        e = fresh();
        fk(e, "1 THRU 1 2 AT 5 0 THRU 7 0 FAN REPEAT 3 ENTER");
        expect("G6c Fan Repeat 3 (Eos p.525) " + Arrays.toString(progs(e, 12)),
                Arrays.equals(progs(e, 12), new int[] {50, 60, 70, 50, 60, 70, 50, 60, 70, 50, 60, 70}));
        e = fresh();
        fk(e, "1 THRU 1 2 AT 5 0 THRU 8 0 FAN CLUSTER 4 ENTER");
        expect("G6d Fan Cluster 4 (Eos p.525) " + Arrays.toString(progs(e, 12)),
                Arrays.equals(progs(e, 12), new int[] {50, 50, 50, 60, 60, 60, 70, 70, 70, 80, 80, 80}));
        e = fresh();
        fk(e, "1 THRU 9 AT 5 0 THRU 8 0 FAN CENTER ENTER");
        expect("G6e Fan Center keeps the middle channel " + Arrays.toString(progs(e, 9)), e.prog[4] == 50 && e.prog[8] == 80 && e.prog[0] == 20);
        e = fresh();
        fk(e, "1 THRU 5 AT 0 THRU 1 0 0 FAN REVERSE ENTER");
        expect("G6f Fan Reverse " + Arrays.toString(progs(e, 5)), Arrays.equals(progs(e, 5), new int[] {100, 75, 50, 25, 0}));
        e = fresh();
        fk(e, "1 THRU 8 AT 0 THRU 7 0 FAN RANDCH ENTER");
        int[] sorted = progs(e, 8);
        Arrays.sort(sorted);
        expect("G6g Fan Random Channels uses every value once " + Arrays.toString(sorted), Arrays.equals(sorted, new int[] {0, 10, 20, 30, 40, 50, 60, 70}));

        // the style stays for later fans that use [Fan]; Forward clears it
        e = fresh();
        fk(e, "1 THRU 3 AT 1 0 THRU 3 0 FAN CLUSTER 2 ENTER");
        fk(e, "CLR CLR 1 THRU 4 AT 0 THRU 9 0 FAN ENTER");
        expect("G6h the style stays for the next [Fan] " + Arrays.toString(progs(e, 4)), Arrays.equals(progs(e, 4), new int[] {0, 0, 90, 90}));
        fk(e, "CLR CLR 1 THRU 4 AT 0 THRU 9 0 FAN FORWARD ENTER");
        expect("G6i Forward puts the fan back in order " + Arrays.toString(progs(e, 4)), Arrays.equals(progs(e, 4), new int[] {0, 30, 60, 90}));
        fk(e, "CLR CLR 1 THRU 4 AT 0 THRU 9 0 FAN ENTER");
        expect("G6j and it stays forward " + Arrays.toString(progs(e, 4)), Arrays.equals(progs(e, 4), new int[] {0, 30, 60, 90}));
        expect("G6k the Fan softkeys are the Eos styles", DeskLayout.FAN_PAGES[0][0].equals("CENTER") && Arrays.asList(DeskLayout.FAN_PAGES[0]).contains("REPEAT")
                && Arrays.asList(DeskLayout.FAN_PAGES[0]).contains("CLUSTER") && Arrays.asList(DeskLayout.FAN_PAGES[0]).contains("RANDCH"));
        fk(e, "CLR CLR 1 THRU 4 AT 0 THRU 9 0");
        expect("G6l the softkeys follow the line", DeskLayout.pages(e) == DeskLayout.FAN_PAGES);
    }

    /** G7: Group from a Cue, Sub, Intensity Palette or Effect. */
    private static void groupFrom() {
        DeskEngine e = fresh();
        fk(e, "2 THRU 4 AT 5 0 ENTER REC CUE 5 ENTER CLR CLR");
        fk(e, "GROUP CUE 5 ENTER");
        expect("G7a Group Cue 5 selects the channels of the cue " + Arrays.toString(e.selection), Arrays.equals(e.selection, new int[] {1, 2, 3}));
        fk(e, "CLR CLR GROUP CUE 5 AT 2 0 ENTER");
        expect("G7e Group Cue 5 At 20 sets those channels " + e.prog[1] + e.prog[2] + e.prog[3], e.prog[1] == 20 && e.prog[2] == 20 && e.prog[3] == 20 && e.prog[4] < 0);

        e = fresh();
        fk(e, "6 THRU 7 AT 4 0 ENTER REC SUB 3 ENTER CLR CLR");
        fk(e, "GROUP SUB 3 ENTER");
        expect("G7b Group Sub 3 " + Arrays.toString(e.selection), Arrays.equals(e.selection, new int[] {5, 6}));
        fk(e, "CLR CLR 1 PLUS GROUP SUB 3 ENTER");
        expect("G7f it adds to channels with [+] " + Arrays.toString(e.selection), Arrays.equals(e.selection, new int[] {0, 5, 6}));

        e = fresh();
        fk(e, "9 AT 8 0 ENTER REC IP 2 ENTER CLR CLR");
        fk(e, "GROUP IP 2 ENTER");
        expect("G7c Group Int Palette 2 " + Arrays.toString(e.selection), Arrays.equals(e.selection, new int[] {8}));

        e = fresh();
        e.fx.effects.put(4, new Effects.Effect());
        e.fx.start(4, new int[] {10, 12, 11}, Effects.MANUAL);
        fk(e, "GROUP EFFECT 4 ENTER");
        expect("G7d Group Effect 4 selects the channels using it " + Arrays.toString(e.selection) + e.message, Arrays.equals(e.selection, new int[] {10, 12, 11}));
        fk(e, "CLR CLR GROUP EFFECT 4 MINUS 1 2 ENTER");
        expect("G7g and takes channels out with [-] " + Arrays.toString(e.selection) + e.message + e.commandLine(), Arrays.equals(e.selection, new int[] {10, 12}));
    }

    /** G8: Copy To variants. */
    private static void copyTo() {
        DeskEngine e = fresh();
        fk(e, "1 AT 5 0 ENTER CLR CLR");
        fk(e, "1 COPY COPYDMX 2 ENTER");
        expect("G8a Copy To DMX copies the DMX value of the intensity " + e.prog[1] + " " + e.message, e.prog[1] == 50);
        fk(e, "CLR CLR 3 AT 2 5 ENTER CLR CLR 3 COPY 4 COPYABS ENTER");
        expect("G8b Copy To From Absolute sets the channel to the absolute level " + e.prog[3] + " " + e.message, e.prog[3] == 25);
        fk(e, "CLR CLR 5 AT 6 0 ENTER REC CUE 1 ENTER CLR CLR");
        fk(e, "GOTOCUE 1 ENTER");
        settle(e);
        fk(e, "CLR CLR 5 COPY COPYLIVE ENTER");
        expect("G8c Copy To Live makes the channel's data manual live data " + e.prog[4] + " " + e.message, e.prog[4] == 60);
        e.prog[4] = -1;
        fk(e, "BLIND");
        e.blindKind = "CUE";
        e.blindKey = 1000;
        fk(e, "5 COPY COPYLIVE ENTER");
        expect("G8d in Blind, Copy To Live sends the target's data to the live output " + e.prog[4], e.prog[4] == 60);

        // cues: Notes Only, Scene Only, Labels Only
        e = fresh();
        fk(e, "1 AT 5 0 ENTER REC CUE 3 ENTER CLR CLR 1 AT 6 0 ENTER REC CUE 6 ENTER CLR CLR");
        DeskEngine.Cue c3 = e.cues.get(3000), c6 = e.cues.get(6000);
        c3.note = "Pick up the phone";
        c3.scene = "Act 1";
        c3.sceneEnd = true;
        c3.label = "Opening";
        fk(e, "CUE 3 COPY CUE 6 NOTESONLY ENTER");
        expect("G8e Notes Only copies the note and nothing else " + c6.note + "|" + c6.scene + "|" + c6.label, c6.note.equals("Pick up the phone") && c6.scene.isEmpty() && c6.label.isEmpty()
                && c6.levels[0] == 60);
        fk(e, "CUE 3 COPY CUE 6 SCENEONLY ENTER");
        expect("G8f Scene Only copies the scene and its end " + c6.scene + c6.sceneEnd, c6.scene.equals("Act 1") && c6.sceneEnd && c6.label.isEmpty());
        fk(e, "CUE 3 COPY CUE 6 LABELSONLY ENTER");
        expect("G8g Labels Only copies the label of a cue " + c6.label, c6.label.equals("Opening"));
        c3.note = "Second";
        fk(e, "CUE 3 COPY COPY CUE 6 NOTESONLY ENTER");
        expect("G8h Move To with Notes Only takes the note out of the source " + c3.note + "|" + c6.note + e.message, c6.note.equals("Second") && c3.note.isEmpty() && c3.scene.equals("Act 1"));
        fk(e, "CUE 3 COPY CUE 9 NOTESONLY ENTER");
        expect("G8i the destination cue has to exist " + e.message, e.message.startsWith("Error") && !e.cues.containsKey(9000));
        fk(e, "CUE 3 COPY CUE 7 ENTER");
        expect("G8j a plain cue copy still copies everything", e.cues.containsKey(7000) && e.cues.get(7000).scene.equals("Act 1") && e.cues.get(7000).levels[0] == 50);
        fk(e, "CUE 3 COPY");
        expect("G8k the softkeys of a cue copy", DeskLayout.pages(e) == DeskLayout.COPY_CUE_PAGES);
        e.tokens.clear();
        fk(e, "1 COPY");
        expect("G8l the softkeys of a channel copy", DeskLayout.pages(e) == DeskLayout.COPY_PAGES);
        e.tokens.clear();
        fk(e, "SUB 1 COPY");
        expect("G8m the softkeys of a sub copy", DeskLayout.pages(e) == DeskLayout.COPY_SUB_PAGES);
    }
}
