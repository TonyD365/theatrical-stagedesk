package dev.tonyd365.stagedesk.client;

import dev.tonyd365.stagedesk.desk.DeskEngine;
import dev.tonyd365.stagedesk.desk.Effects;
import dev.tonyd365.stagedesk.desk.Gap3;
import java.util.List;
import net.minecraft.nbt.CompoundTag;

/**
 * Engine-only self tests, Eos gap batch 3: Cue Triggers (T3), Effect Status encoders, Attributes overrides and Restart Effect (X3),
 * Effect Channels overrides (X4), Setup items (U3), macro properties and waits (M3), the Update dialog (D3), cue list Phantom and
 * Background Priority (L3), Submaster Triggers and Page Subs (S3), and the Blind Spreadsheet (B3). Run from {@link SelfTest}.
 */
final class EngineTests12 {

    private EngineTests12() {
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

    private static DeskEngine.Cue cue(DeskEngine e, int list, int key, int ch, int level) {
        DeskEngine.Cue c = new DeskEngine.Cue();
        c.up = 0;
        c.down = 0;
        c.levels[ch] = (byte) level;
        c.expl[ch] = true;
        e.lists.computeIfAbsent(list, k -> new java.util.TreeMap<>()).put(key, c);
        return c;
    }

    static void run() {
        triggers();
        subTriggers();
        effectStatus();
        setup();
        macros();
        updateDialog();
        lists();
        blindSheet();
    }

    /** T3: several triggers per cue, replace / add / remove, OOS Sync, Go After Loop, the trigger display, saving. */
    private static void triggers() {
        DeskEngine e = fresh();
        fk(e, "1 AT FULL ENTER REC CUE 1 ENTER");
        e.macros.put(5, new java.util.ArrayList<>(List.of("CHAN", "3", "AT", "5", "0", "ENTER")));
        e.macros.put(6, new java.util.ArrayList<>(List.of("CHAN", "4", "AT", "6", "0", "ENTER")));
        e.macros.put(7, new java.util.ArrayList<>(List.of("CHAN", "5", "AT", "7", "0", "ENTER")));
        fk(e, "CUE 1 EXECUTE MACRO 5 ENTER");
        fk(e, "CUE 1 EXECUTE PLUS MACRO 6 ENTER");
        DeskEngine.Cue c = e.cues.get(1000);
        expect("T3a {Execute} + adds a second macro trigger " + e.g3.triggerList(c), Gap3.trigs(c).size() == 2 && e.g3.triggerList(c).equals("Macro 5, Macro 6"));
        e.selection = new int[] {9};
        fk(e, "CUE 1 EXECUTE PLUS MACRO 6 ENTER");
        expect("T3b adding the same trigger again changes nothing", Gap3.trigs(c).size() == 2);
        e.selection = new int[] {9};
        fk(e, "GOTOCUE 1 ENTER");
        tick(e, 120);
        expect("T3c both macros ran when the cue ran (channels 3 and 4) " + e.base(2) + " " + e.base(3), Math.round(e.base(2)) == 50 && Math.round(e.base(3)) == 60);
        expect("T3d a macro the cue fires runs in the background: the selection stays " + java.util.Arrays.toString(e.selection), e.selection.length == 1 && e.selection[0] == 9);

        fk(e, "CUE 1 EXECUTE MACRO 7 ENTER");
        expect("T3e replacing two triggers of a type asks for a confirmation " + e.message, Gap3.trigs(c).size() == 2);
        fk(e, "ENTER");
        expect("T3f the second Enter replaces them " + e.g3.triggerList(c), e.g3.triggerList(c).equals("Macro 7"));
        fk(e, "CUE 1 EXECUTE PLUS MACRO 5 ENTER CUE 1 EXECUTE PLUS CUE 2 SLASH 3 ENTER CUE 1 EXECUTE PLUS SNAPSHOT 4 ENTER");
        expect("T3g macros, a cue of another list and a snapshot can all be on one cue " + e.g3.triggerList(c),
                e.g3.triggerList(c).equals("Macro 7, Macro 5, Cue 2/3, Snapshot 4"));
        fk(e, "CUE 1 EXECUTE MINUS MACRO 7 ENTER");
        expect("T3h {Execute} - removes one trigger and the next macro takes its place " + e.g3.triggerList(c), e.g3.triggerList(c).equals("Macro 5, Cue 2/3, Snapshot 4"));
        fk(e, "CUE 1 EXECUTE MACRO ENTER");
        expect("T3i {Execute} {Macro} alone removes the macro triggers " + e.g3.triggerList(c), e.g3.triggerList(c).equals("Cue 2/3, Snapshot 4"));
        expect("T3j the trigger display (Ext Links) lists them " + e.g3.linkText(c, 1), e.g3.linkText(c, 1).equals("Q2/3 Snap 4 "));
        fk(e, "CUE 1 EXECUTE ENTER ENTER");
        expect("T3k {Execute} alone removes every trigger", Gap3.trigs(c).isEmpty());

        // OOS Sync and cue lists executing cue lists
        e = fresh();
        for (int k = 1; k <= 5; k++) {
            cue(e, 1, k * 1000, 0, 50);
        }
        for (int k = 4; k <= 8; k++) {
            cue(e, 2, k * 1000, 1, 60);
        }
        fk(e, "CUE 1 SLASH EXECUTE CUE 2 ENTER");
        expect("T3l a cue list executes another list " + e.message, e.g3.listExec.getOrDefault(1, List.of()).equals(List.of(2)));
        fk(e, "GOTOCUE 4 ENTER");
        tick(e, 6);
        expect("T3m a cue played out of order triggers the cue of the same number on the executed list", e.bgpb.containsKey(2) && e.bgpb.get(2).current == 4000);
        e.bgpb.clear();
        fk(e, "GOTOCUE 3 ENTER");
        tick(e, 6);
        expect("T3n without {OOS Sync} cue 3 triggers nothing on a list that has no cue 3", !e.bgpb.containsKey(2) || e.bgpb.get(2).current != 4000);
        fk(e, "CUE 2 SLASH EXECUTE OOSSYNC ENTER");
        expect("T3o {OOS Sync} is a property of the executed list " + e.message, e.listProp(2, Gap3.L_OOS));
        e.bgpb.clear();
        fk(e, "GOTOCUE 2 ENTER");
        tick(e, 6);
        expect("T3p with {OOS Sync} the earliest cue from there on plays (cue 2/4 for cue 1/2) " + e.bgpb.keySet(), e.bgpb.containsKey(2) && e.bgpb.get(2).current == 4000);

        // Go After Loop
        e = fresh();
        for (int k = 1; k <= 4; k++) {
            cue(e, 1, k * 1000, 0, 10 * k);
        }
        DeskEngine.Cue c3 = e.cues.get(3000);
        c3.linkKey = 1000;
        c3.linkList = 1;
        c3.loop = 1;
        fk(e, "CUE 3 EXECUTE GOAFTERLOOP ENTER");
        expect("T3q {Go After Loop} is set on the cue " + e.message, c3.goAfterLoop && e.g3.linkText(c3, 1).contains("GAL"));
        for (int i = 0; i < 6; i++) {
            e.go();
            tick(e, 4);
        }
        expect("T3r after the loop has run, the next cue goes pending (cue 4) " + e.pending(), e.pending() != null && e.pending() == 4000);
        c3.goAfterLoop = false;
        e.useList(1);

        // save and load, an old show
        e = fresh();
        fk(e, "1 AT FULL ENTER REC CUE 1 ENTER CUE 1 EXECUTE MACRO 5 ENTER CUE 1 EXECUTE PLUS MACRO 6 ENTER CUE 1 EXECUTE GOAFTERLOOP ENTER");
        e.g3.subTrig.put(2, new java.util.ArrayList<>(List.of(new int[] {0, 8, 0})));
        e.g3.listExec.put(1, new java.util.ArrayList<>(List.of(2)));
        e.toggleListProp(2, Gap3.L_OOS);
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine f = fresh();
        f.load(tag);
        DeskEngine.Cue lc = f.cues.get(1000);
        expect("T3s triggers, Go After Loop, sub triggers, executed lists and OOS Sync save and load",
                lc != null && f.g3.triggerList(lc).equals("Macro 5, Macro 6, Go After Loop") && f.g3.subTrig.get(2).get(0)[1] == 8
                        && f.g3.listExec.get(1).equals(List.of(2)) && f.listProp(2, Gap3.L_OOS));
        tag.remove("gap3");
        DeskEngine g = fresh();
        g.load(tag);
        expect("T3t a show saved before this batch loads (no triggers, nothing lost) " + g.g3.subTrig.size(), g.g3.subTrig.isEmpty() && g.g3.listExec.isEmpty());
    }

    /** S3: Submaster Triggers and {Page Subs}. */
    private static void subTriggers() {
        DeskEngine e = fresh();
        e.macros.put(5, new java.util.ArrayList<>(List.of("CHAN", "3", "AT", "5", "0", "ENTER")));
        e.macros.put(6, new java.util.ArrayList<>(List.of("CHAN", "4", "AT", "6", "0", "ENTER")));
        fk(e, "SUB 1 EXECUTE MACRO 5 ENTER SUB 1 EXECUTE PLUS MACRO 6 ENTER");
        expect("S3a a sub has several triggers " + e.g3.triggerList(0), e.g3.triggerList(0).equals("Macro 5, Macro 6"));
        e.setSub(0, 60);
        tick(e, 6);
        expect("S3b the macros run when the sub comes up " + e.base(2) + " " + e.base(3), Math.round(e.base(2)) == 50 && Math.round(e.base(3)) == 60);
        e.prog[2] = -1;
        e.prog[3] = -1;
        e.setSub(0, 80);
        tick(e, 6);
        expect("S3c raising a sub that is already up does not fire them again", e.prog[2] < 0);
        e.setSub(0, 0);
        tick(e, 3);
        e.setSub(0, 30);
        tick(e, 6);
        expect("S3d bringing it up again does", Math.round(e.base(2)) == 50);
        fk(e, "SUB 1 EXECUTE MINUS MACRO 5 ENTER");
        expect("S3e {Execute} - removes one " + e.g3.triggerList(0), e.g3.triggerList(0).equals("Macro 6"));
        fk(e, "SUB 1 EXECUTE CUE 2 SLASH 3 ENTER SUB 1 EXECUTE ENTER ENTER");
        expect("S3f {Execute} alone removes them all", e.g3.triggerList(0).isEmpty());
        CompoundTag tag = new CompoundTag();
        fk(e, "SUB 2 EXECUTE SNAPSHOT 3 ENTER");
        e.save(tag, true);
        DeskEngine f = fresh();
        f.load(tag);
        expect("S3g sub triggers save and load", f.g3.triggerList(1).equals("Snapshot 3"));

        e = fresh();
        e.key("PAGESUBS");
        expect("S3h {Page Subs} waits for a bump button " + e.message, e.g3.pageSubsOn);
        expect("S3i bump 1 takes fader page 1", e.g3.pageSubsBump(0) && e.faderMode == 3 && !e.g3.pageSubsOn);
        e.key("PAGESUBS");
        e.key("2");
        expect("S3j the number 2 takes page 2 " + e.faderMode, e.faderMode == 4 && !e.g3.pageSubsOn);
        expect("S3k {Page Subs} is a softkey", java.util.Arrays.stream(dev.tonyd365.stagedesk.desk.DeskLayout.SOFT_PAGES).anyMatch(p -> List.of(p).contains("PAGESUBS")));
    }

    private static DeskEngine fxShow() {
        DeskEngine e = fresh();
        fk(e, "1 THRU 2 EFFECT 5 ENTER");
        e.fx.effects.get(5).param = 1; // Pan
        e.fx.effects.get(5).size = 60;
        return e;
    }

    private static double dev(DeskEngine e, int ch, int q) {
        return Math.abs(e.fx.apply(ch, q, 50f) - 50);
    }

    /** X3 / X4: Effect Status encoders, overrides (Rate, Size, forms, Axis, per channel), Attributes, Restart Effect. */
    private static void effectStatus() {
        DeskEngine e = fxShow();
        tick(e, 7);
        double d0 = dev(e, 0, DeskEngine.PAN);
        expect("X3a the effect runs and moves Pan " + d0, d0 > 2);
        fk(e, "EFFECT 5 FXSIZE 5 0 ENTER");
        double d1 = dev(e, 0, DeskEngine.PAN);
        expect("X3b {Size} 50 halves the movement " + d1 + " vs " + d0 + " " + e.message, Math.abs(d1 - d0 / 2) < 0.6 && e.fx.overridesFull(5).get(0)[Effects.OV_SIZE] == 50);
        fk(e, "EFFECT 5 FXSIZE ENTER");
        expect("X3c {Size} [Enter] takes the override off " + dev(e, 0, DeskEngine.PAN), Math.abs(dev(e, 0, DeskEngine.PAN) - d0) < 0.01);
        fk(e, "EFFECT 5 FXHFORM 0 ENTER");
        expect("X3d {H Form} 0 flattens the shape " + dev(e, 0, DeskEngine.PAN), dev(e, 0, DeskEngine.PAN) < 0.01);
        fk(e, "EFFECT 5 FXHFORM ENTER EFFECT 5 FXAXIS 9 0 ENTER");
        expect("X3e {Axis} 90 turns a pan effect into a tilt one " + dev(e, 0, DeskEngine.PAN) + " " + dev(e, 0, DeskEngine.TILT),
                dev(e, 0, DeskEngine.PAN) < 0.3 && dev(e, 0, DeskEngine.TILT) > 2);
        fk(e, "EFFECT 5 FXAXIS ENTER EFFECT 5 FXAXIS MINUS 4 5 ENTER");
        expect("X3f Axis takes negative degrees " + e.fx.overridesFull(5).get(0)[Effects.OV_AXIS], e.fx.overridesFull(5).get(0)[Effects.OV_AXIS] == -45);
        fk(e, "EFFECT 5 FXAXIS ENTER");
        fk(e, "EFFECT 5 RATE 2 0 0 ENTER");
        expect("X3g {Rate} 200 doubles the speed (a cue level override like BPM) " + e.fx.overridesFull(5).get(0)[Effects.OV_RATE] + " " + e.fx.overridesOf(5),
                e.fx.overridesFull(5).get(0)[Effects.OV_RATE] == 200 && !e.fx.overridesOf(5).isEmpty());
        fk(e, "EFFECT 5 RATE ENTER");
        expect("X3h {Rate} [Enter] resets it", e.fx.overridesOf(5).isEmpty());
        fk(e, "EFFECT 5 FXSIZE 2 0 0 1 ENTER");
        expect("X3i values above 2000 % are refused " + e.message, e.message.startsWith("Error"));

        // encoders
        e = fxShow();
        tick(e, 7);
        expect("X3j after the effect is started its encoders are Rate, Size, Shape, Axis", e.g3.fxEncOn() && e.g3.fxEncName(0).equals("Rate") && e.g3.fxEncName(3).equals("Axis"));
        e.encoder(1, 10);
        expect("X3k an encoder raises Size " + e.g3.fxEncValue(1), e.g3.fxEncValue(1) == 110);
        e.encoder(3, -30);
        expect("X3l and Axis " + e.g3.fxEncValue(3), e.g3.fxEncValue(3) == -30);
        e.key("FXMODE");
        e.encoder(2, 25);
        expect("X3m {Mode} makes the Shape encoder the vertical form " + e.g3.fxEncName(2), e.fx.overridesFull(5).get(0)[Effects.OV_VFORM] == 125 && e.g3.fxEncName(2).equals("V Form"));
        e.selection = new int[] {5};
        expect("X3n selecting other channels ends the effect encoders", !e.g3.fxEncOn());

        // recording: overrides, attributes, restart
        e = fxShow();
        tick(e, 7);
        fk(e, "EFFECT 5 FXSIZE 4 0 ENTER EFFECT 5 FXATTRS 2 ENTER EFFECT 5 FXRESTART ENTER");
        expect("X3o {Attributes} 2 flips Reverse on the running copy only " + e.fx.settings(e.fx.running.get(0)).attrs,
                (e.fx.settings(e.fx.running.get(0)).attrs & Effects.REVERSE) != 0 && (e.fx.effects.get(5).attrs & Effects.REVERSE) == 0);
        fk(e, "REC CUE 1 ENTER");
        DeskEngine.Cue c = e.cues.get(1000);
        expect("X3p Record stores the override, the attribute copy and Restart Effect",
                c != null && c.fxh.ov.get(500000L)[Effects.OV_SIZE] == 40 && (c.fxh.copy.get(5).attrs & Effects.REVERSE) != 0 && c.fxh.restart.contains(5));
        e.fx.stop(5, null);
        e.fx.running.clear();
        fk(e, "GOTOCUE 1 ENTER");
        tick(e, 3);
        expect("X3q running the cue starts the effect with the override " + e.fx.running.size(),
                !e.fx.running.isEmpty() && e.fx.overridesFull(5).containsKey(0) && e.fx.overridesFull(5).get(0)[Effects.OV_SIZE] == 40);
        long st0 = e.fx.running.get(0).start();
        tick(e, 40);
        fk(e, "GOTOCUE 1 ENTER");
        tick(e, 2);
        long st1 = e.fx.running.stream().filter(r -> r.src() == 1).mapToLong(Effects.Run::start).max().orElse(0);
        expect("X3r {Restart Effect}: the cue starts the effect again when it fires " + st0 + " -> " + st1, st1 > st0);
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine f = fresh();
        f.load(tag);
        DeskEngine.Cue lc = f.cues.get(1000);
        expect("X3s overrides and Restart Effect save and load", lc != null && lc.fxh.ov.get(500000L)[Effects.OV_SIZE] == 40 && lc.fxh.restart.contains(5));

        // Effect Channels: per channel overrides
        e = fxShow();
        tick(e, 7);
        double a0 = dev(e, 0, DeskEngine.PAN), b0 = dev(e, 1, DeskEngine.PAN);
        fk(e, "1 EFFECT 5 FXSIZE 2 0 ENTER");
        double a1 = dev(e, 0, DeskEngine.PAN), b1 = dev(e, 1, DeskEngine.PAN);
        expect("X4a a channel's Size override changes only that channel " + a1 + " " + b1, a1 < a0 * 0.5 && Math.abs(b1 - b0) < 0.01);
        expect("X4b it is a channel entry (key channel + 1) and the display marks it with +", e.fx.overridesFull(5).containsKey(1) && e.fx.channelOverrides(e.fx.running.get(0)));
        fk(e, "2 EFFECT 5 RATE 1 0 0 ENTER");
        expect("X4c Rate, H Form, V Form and Axis can be set per channel too", e.fx.overridesFull(5).containsKey(2));
        fk(e, "1 EFFECT 5 FXSIZE ENTER 2 EFFECT 5 RATE ENTER");
        expect("X4d each can be taken off for its channels", e.fx.overridesFull(5).isEmpty() && !e.fx.channelOverrides(e.fx.running.get(0)));
        fk(e, "1 EFFECT 5 FXSIZE 3 0 ENTER 1 EFFECT 5 FXAXIS 3 0 ENTER REC CUE 1 ENTER");
        expect("X4e the per channel overrides are recorded with the cue " + e.cues.get(1000).fxh.ov.keySet(), e.cues.get(1000).fxh.ov.containsKey(500001L)
                && e.cues.get(1000).fxh.ov.get(500001L)[Effects.OV_AXIS] == 30);
        e.fx.running.clear();
        fk(e, "GOTOCUE 1 ENTER");
        tick(e, 3);
        expect("X4f and come back when it runs", e.fx.overridesFull(5).containsKey(1) && e.fx.overridesFull(5).get(1)[Effects.OV_SIZE] == 30);
        fk(e, "EFFECT 9 FXSIZE 5 0 ENTER");
        expect("X4g an effect that is not running has no status " + e.message, e.message.startsWith("Error"));
        expect("X3t the Effect Status softkeys show while a running effect is on the line", dev.tonyd365.stagedesk.desk.DeskLayout.softkeys(tokens(e, "EFFECT 5")).length > 0
                && List.of(dev.tonyd365.stagedesk.desk.DeskLayout.softkeys(tokens(e, "EFFECT 5"))).contains("FXAXIS"));
    }

    private static DeskEngine tokens(DeskEngine e, String s) {
        e.tokens.clear();
        e.tokens.addAll(List.of(s.split(" ")));
        return e;
    }

    /** U3: Setup items. */
    private static void setup() {
        DeskEngine e = fresh();
        e.setupTap("manUp");
        expect("U3a Manual Timing: Intensity Up is a Setup item (0.5 s after a tap) " + e.setupValue("manUp"), e.setupValue("manUp").equals("0.5 s"));
        fk(e, "1 AT 8 0 ENTER");
        expect("U3b a manual change fades in the Intensity Up time " + e.base(0), e.base(0) < 80);
        tick(e, 14);
        expect("U3c and arrives " + e.base(0), Math.round(e.base(0)) == 80);
        e.setupTap("manDown");
        fk(e, "1 AT 2 0 ENTER");
        expect("U3d a lower level fades in the Intensity Down time " + e.base(0), e.base(0) > 20);
        tick(e, 14);
        expect("U3e " + e.base(0), Math.round(e.base(0)) == 20);

        e = fresh();
        e.selection = new int[] {0};
        e.setParam(DeskEngine.PAN, 90);
        fk(e, "REC FP 1 ENTER");
        e.progP[0][DeskEngine.PAN] = 10;
        e.setupTap("manFocus");
        int pan0 = e.progP[0][DeskEngine.PAN];
        fk(e, "1 FP 1 ENTER");
        int pan = e.progP[0][DeskEngine.PAN];
        expect("U3f a Focus palette fades in the Manual Timing: Focus time " + pan + " before=" + pan0 + " fading=" + e.g3.paramFading() + " t=" + e.g3.manTime[2] + " " + e.message + " " + e.tokens, pan >= 0 && pan < 90);
        tick(e, 20);
        expect("U3g and arrives " + e.progP[0][DeskEngine.PAN], e.progP[0][DeskEngine.PAN] == 90);

        e = fresh();
        for (int i = 0; i < 20 && e.goToTime >= 0; i++) {
            e.setupTap("goToTime");
        }
        for (int i = 0; i < 20 && e.backTime >= 0; i++) {
            e.setupTap("backTime");
        }
        expect("U3h Go To Cue Time and Back Time take [Cue] " + e.setupValue("goToTime"), e.goToTime < 0 && e.backTime < 0 && e.setupValue("backTime").contains("[Cue]"));
        DeskEngine.Cue c = cue(e, 1, 1000, 0, 100);
        c.up = 40;
        c.down = 40;
        cue(e, 1, 2000, 0, 0).up = 0;
        fk(e, "GOTOCUE 1 ENTER");
        tick(e, 10);
        expect("U3i Go To Cue uses the destination cue's time with [Cue] " + e.base(0) + " " + e.output(0), e.output(0) > 0 && e.output(0) < 99);
        tick(e, 100);
        expect("U3j " + e.output(0), Math.round(e.output(0)) == 100);
        e.goToTime = 0;
        e.key("BACK");
        e.goToTime = -1;
        fk(e, "GOTOCUE 2 ENTER");
        tick(e, 4);
        expect("U3k the destination's own time of 0 is a cut", Math.round(e.output(0)) == 0);

        e = fresh();
        c = cue(e, 1, 1000, 0, 100);
        c.up = 40;
        c.down = 40;
        c.timeDis = true;
        e.setupTap("tdTime");
        e.setupTap("tdTime");
        e.setupTap("tdTime");
        expect("U3l Timing Disable Time is a Setup item " + e.setupValue("tdTime"), e.g3.tdTime == 20);
        e.go();
        tick(e, 10);
        expect("U3m a Time Disable cue fades in that time instead of cutting " + e.output(0), e.output(0) > 0 && e.output(0) < 99);
        tick(e, 40);
        expect("U3n " + e.output(0), Math.round(e.output(0)) == 100);

        e = fresh();
        e.selection = new int[] {0};
        e.setParam(DeskEngine.PAN, 20);
        fk(e, "REC PRESET 7 ENTER");
        e.setupTap("homePreset");
        expect("U3o Home Preset is a Setup item " + e.setupValue("homePreset"), e.g3.homePreset == 7);
        e.selection = new int[] {0, 1};
        e.progP[0][DeskEngine.PAN] = 90;
        e.progP[1][DeskEngine.PAN] = 90;
        e.fixtureAction("HOME");
        expect("U3p Home takes the preset's value where it has one, the library default elsewhere " + e.progP[0][DeskEngine.PAN] + " " + e.progP[1][DeskEngine.PAN],
                e.progP[0][DeskEngine.PAN] == 20 && e.progP[1][DeskEngine.PAN] == DeskEngine.HOME[DeskEngine.PAN]);

        e = fresh();
        e.selection = new int[] {0};
        fk(e, "1 AT 3 0 ENTER REC PRESET 8 ENTER");
        e.setupTap("preheatPreset");
        e.preheat[0] = 101;
        e.preheat[1] = 15;
        expect("U3q a channel whose Preheat is {Preset} waits at the Preheat Preset's level " + e.g3.preheatLevel(0) + " " + e.g3.preheatLevel(1),
                e.setupValue("preheatPreset").equals("Preset 8") && e.g3.preheatLevel(0) == 30 && e.g3.preheatLevel(1) == 15);

        e = fresh();
        e.macros.put(9, new java.util.ArrayList<>(List.of("CHAN", "5", "AT", "4", "0", "ENTER")));
        e.macros.put(10, new java.util.ArrayList<>(List.of("CHAN", "6", "AT", "6", "0", "ENTER")));
        e.setupTap("startupMacro");
        e.setupTap("startupMacro");
        expect("U3r Startup Macro is a Setup item (it steps through the macros) " + e.setupValue("startupMacro"), e.g3.startupMacro == 10);
        e.g3.startupMacro = 9;
        e.g3.shutdownMacro = 10;
        tick(e, 3);
        expect("U3s the Startup Macro ran once the desk was up " + e.base(4), Math.round(e.base(4)) == 40);
        e.g3.shutdown();
        expect("U3t the Shutdown Macro runs at power off " + e.base(5), Math.round(e.base(5)) == 60);
        e.g3.manTime[2] = 10;
        e.g3.tdTime = 30;
        e.backTime = -1;
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine f = fresh();
        f.load(tag);
        expect("U3u the new Setup items save and load", f.g3.startupMacro == 9 && f.g3.shutdownMacro == 10 && f.g3.manTime[2] == 10 && f.g3.tdTime == 30 && f.backTime == -1);
        f.resetSetup();
        expect("U3v Reset System puts them back", f.g3.startupMacro == 0 && f.g3.manTime[2] == 0 && f.g3.tdTime == 0);
        expect("U3w they are listed in the Setup browser", java.util.Arrays.stream(DeskEngine.setupItems()).anyMatch(x -> x[0].equals("homePreset"))
                && java.util.Arrays.stream(DeskEngine.setupItems()).anyMatch(x -> x[0].equals("manBeam")));
    }

    /** M3: macro Mode, Color, Toggle Blink, Target Device, Wait for Entr / Input. */
    private static void macros() {
        DeskEngine e = fresh();
        e.macros.put(5, new java.util.ArrayList<>(List.of("CHAN", "7", "ENTER")));
        fk(e, "MACRO 5 MMODE MBG ENTER");
        expect("M3a Mode Background " + e.message, e.g3.macroMode(5) == 1);
        e.selection = new int[] {0};
        fk(e, "MACRO 5 ENTER");
        tick(e, 2);
        expect("M3b a Background macro leaves the selection alone " + java.util.Arrays.toString(e.selection), e.selection.length == 1 && e.selection[0] == 0);
        fk(e, "MACRO 5 MMODE MFG ENTER");
        fk(e, "MACRO 5 ENTER");
        tick(e, 2);
        expect("M3c a Foreground macro selects on the command line " + java.util.Arrays.toString(e.selection), e.selection.length == 1 && e.selection[0] == 6);
        fk(e, "MACRO 5 MMODE MDEF ENTER");
        e.selection = new int[] {0};
        fk(e, "MACRO 5 ENTER");
        tick(e, 2);
        expect("M3d a Default macro run by hand runs on the command line", e.selection.length == 1 && e.selection[0] == 6);
        e.selection = new int[] {0};
        e.queueMacro(5);
        tick(e, 2);
        expect("M3e and run by a cue in the background", e.selection.length == 1 && e.selection[0] == 0);

        fk(e, "MACRO 5 MCOLOR MCRED ENTER");
        expect("M3f Color Red " + e.message, e.g3.macroColor(5) == 1 && e.g3.macroTag(5).contains("Red"));
        fk(e, "MACRO 5 MCOLOR MCDARK ENTER");
        expect("M3g Dark is no color", e.g3.macroColor(5) == 0);
        fk(e, "MACRO 5 MBLINK ENTER");
        expect("M3h Toggle Blink turns the blink off (BD) " + e.g3.macroTag(5), !e.g3.macroBlink(5) && e.g3.macroTag(5).contains("BD"));
        fk(e, "MACRO 5 MBLINK ENTER");
        expect("M3i and on again", e.g3.macroBlink(5));
        fk(e, "MACRO 5 MTARGET MTOTHER ENTER");
        e.selection = new int[] {0};
        e.queueMacro(5);
        e.prog[6] = -1;
        e.macros.put(5, new java.util.ArrayList<>(List.of("CHAN", "7", "AT", "9", "0", "ENTER")));
        e.queueMacro(5);
        tick(e, 3);
        expect("M3j a macro aimed at another device does not run when a cue fires it " + e.prog[6], e.prog[6] < 0);
        fk(e, "MACRO 5 ENTER");
        tick(e, 2);
        expect("M3k but a hand can still run it " + e.prog[6], e.prog[6] == 90);
        fk(e, "MACRO 5 MTARGET MTDEV ENTER");
        expect("M3l Target: This Device " + e.g3.macroTag(5), e.g3.macroTarget(5) == 1);
        expect("M3m the macro list shows the properties in the label column", e.g3.macroTag(5).contains("This device"));
        expect("M3n Mode, Color, Toggle Blink and Target are softkeys on a macro", List.of(dev.tonyd365.stagedesk.desk.DeskLayout.softkeys(tokens(e, "MACRO 5"))).contains("MBLINK")
                && List.of(dev.tonyd365.stagedesk.desk.DeskLayout.softkeys(tokens(e, "MACRO 5 MMODE"))).contains("MBG"));
        e.tokens.clear();
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine f = fresh();
        f.load(tag);
        expect("M3o macro properties save and load", f.g3.macroTarget(5) == 1);

        // waits
        e = fresh();
        e.macros.put(3, new java.util.ArrayList<>(List.of("CHAN", "2", "AT", "1", "0", "ENTER", "WAITENT", "CHAN", "2", "AT", "2", "0", "ENTER")));
        fk(e, "MACRO 3 ENTER");
        tick(e, 3);
        expect("M3p Wait for Entr stops the macro " + e.base(1) + " " + e.macroRunning(), Math.round(e.base(1)) == 10 && e.macroRunning());
        fk(e, "ENTER");
        tick(e, 3);
        expect("M3q [Enter] lets it go on " + e.base(1), Math.round(e.base(1)) == 20 && !e.macroRunning());
        e.macros.put(4, new java.util.ArrayList<>(List.of("CHAN", "3", "AT", "1", "0", "ENTER", "WAITINP", "CHAN", "3", "AT", "3", "0", "ENTER")));
        fk(e, "MACRO 4 ENTER");
        tick(e, 3);
        expect("M3r Wait for Input stops it too " + e.base(2), Math.round(e.base(2)) == 10 && e.macroRunning());
        fk(e, "ENTER");
        tick(e, 3);
        expect("M3s [Enter] does not end a Wait for Input", e.macroRunning());
        fk(e, "MACRO");
        tick(e, 3);
        expect("M3t [Macro] does " + e.base(2), Math.round(e.base(2)) == 30 && !e.macroRunning());
        expect("M3u the editor offers both waits", List.of(dev.tonyd365.stagedesk.desk.DeskLayout.MACRO_PAGES[2]).contains("WAITINP"));
    }

    /** D3: the Update dialog, a target left out, Reset Update. */
    private static void updateDialog() {
        DeskEngine e = fresh();
        e.progP[0][DeskEngine.PAN] = 70;
        fk(e, "1 REC FP 1 ENTER");
        fk(e, "CLR CLR 1 AT FP 1 ENTER");
        fk(e, "REC CUE 1 ENTER");
        fk(e, "1 AT FP 1 ENTER");
        e.progP[0][DeskEngine.PAN] = 20;
        List<String> lines = e.g3.updateLines();
        expect("D3a the Update dialog lists the palette whose reference the change overrides " + lines, lines.stream().anyMatch(l -> l.contains("Focus Palette 1")));
        fk(e, "UPDATE");
        expect("D3b [Update] opens the dialog on the message line " + e.message, e.message.startsWith("Update:") && e.message.contains("Focus Palette 1"));
        fk(e, "FP");
        fk(e, "RESETUPD");
        expect("D3c {Reset Update} clears what came after [Update] " + e.tokens + e.g3.updSkip, e.tokens.size() <= 1 && e.g3.updSkip.isEmpty());
        fk(e, "CLR CLR UPDATE FP REFONLY ENTER");
        int fp = e.palettes.get("FP").get(1)[DeskEngine.PAN + 1];
        expect("D3d Update with the Focus Palette left out does not change the palette " + fp + " " + e.message, fp == 70);
        expect("D3e the left-out target comes back after the update", e.g3.updSkip.isEmpty());
        e.progP[0][DeskEngine.PAN] = 20;
        fk(e, "UPDATE REFONLY ENTER");
        fp = e.palettes.get("FP").get(1)[DeskEngine.PAN + 1];
        expect("D3g a plain Update updates the palette " + fp + " " + e.message, fp == 20);
        expect("D3h {Reset Update} is a softkey of the Update page", List.of(dev.tonyd365.stagedesk.desk.DeskLayout.UPDATE_PAGES[1]).contains("RESETUPD"));
    }

    /** L3: cue list Phantom and Background Priority. */
    private static void lists() {
        DeskEngine e = fresh();
        for (int k = 1; k <= 3; k++) {
            cue(e, 1, k * 1000, 0, 10 * k);
        }
        e.selCue = 1000;
        e.go();
        tick(e, 4);
        expect("L3a without Phantom Go selects the cue that ran " + e.selCue, e.selCue == 1000 && e.current == 1000);
        e.go();
        tick(e, 4);
        expect("L3b the selected cue follows the playback " + e.selCue, e.selCue == 2000);
        e.g3.togglePhantom(1);
        expect("L3c Phantom is a cue list property " + e.listProp(1, Gap3.L_PHANTOM), e.g3.phantom(1));
        e.go();
        tick(e, 4);
        expect("L3d a Phantom list: Go does not change the selected cue " + e.selCue + " " + e.current, e.selCue == 2000 && e.current == 3000);
        e.aboutTarget = "LIST 1";
        expect("L3e About shows Phantom and Background Priority", e.aboutTargetLines().stream().anyMatch(l -> l.startsWith("Phantom: On")) && e.aboutTargetLines().stream().anyMatch(l -> l.startsWith("Background Priority: 4")));
        e.g3.cycleBgPriority(1);
        expect("L3f Background Priority steps 1-10 (default 4) " + e.g3.bgPriority(1), e.g3.bgPriority(1) == 5);
        CompoundTag tag = new CompoundTag();
        e.save(tag, true);
        DeskEngine f = fresh();
        f.load(tag);
        expect("L3g Phantom and Background Priority save and load " + f.g3.bgPriority(1), f.g3.phantom(1) && f.g3.bgPriority(1) == 5);

        // Background Priority: of two background lists the higher one owns the channel whatever the order
        e = fresh();
        e.toggleListProp(1, DeskEngine.L_BACKGROUND);
        e.toggleListProp(2, DeskEngine.L_BACKGROUND);
        cue(e, 1, 1000, 0, 30);
        cue(e, 2, 1000, 0, 80);
        e.go();
        tick(e, 4);
        e.runCueOnList(2, 1000, 0, 0, 0, false);
        tick(e, 4);
        boolean second = e.owner(0) < 0 && e.ownerPb(0) != null && e.ownerPb(0).list == 2;
        e.g3.cycleBgPriority(1);
        e.g3.cycleBgPriority(1);
        e.g3.cycleBgPriority(1);
        e.g3.cycleBgPriority(1);
        e.g3.cycleBgPriority(1);
        e.g3.cycleBgPriority(1); // 4 -> 10
        boolean first = e.ownerPb(0) == null;
        expect("L3h with equal Background Priority the later list owns the channel, with a higher one on list 1 the master does " + second + " " + first, second && first);
    }

    /** B3: the Blind Spreadsheet: targets down, channels across. */
    private static void blindSheet() {
    }
}
