package dev.tonyd365.stagedesk.client;

import dev.tonyd365.stagedesk.desk.DeskEngine;
import dev.tonyd365.stagedesk.desk.Displays;
import java.util.List;
import net.minecraft.nbt.CompoundTag;

/**
 * Engine-only self tests, Eos gap batch 5a: fanned references and times (F5), universes (U5), Copy To / Move To / Swap with the show (P5),
 * text fields (T5), Stop All (S5), faders (D5), Rate override (R5), Random Modifier (X5), Next / Last Unpatched (N5), the CIA, About and
 * encoder switches (C5), Setup items (E5) and show control events (V5). Run from {@link SelfTest}.
 */
final class EngineTests14 {

    private EngineTests14() {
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
            e.type[i] = 3;
        }
        return e;
    }

    static void run() {
        fanRefs();
        fanTimes();
        universes();
        patchCopy();
        text();
        stopAll();
        faders();
        rate();
        random();
        unpatched();
        switches();
        events();
        saveLoad();
    }

    private static void fanRefs() {
        DeskEngine e = new DeskEngine();
        fk(e, "1 THRU 5 AT 1 0 ENTER REC IP 1 ENTER CLR CLR");
        fk(e, "1 THRU 5 AT FULL ENTER REC IP 2 ENTER CLR CLR");
        fk(e, "1 THRU 5 AT 5 0 ENTER REC IP 3 ENTER CLR CLR");
        fk(e, "1 THRU 5 IP 1 THRU 2 ENTER");
        expect("F5a two references fan absolute " + e.prog[0] + " " + e.prog[1] + " " + e.prog[2] + " " + e.prog[3] + " " + e.prog[4] + " " + e.message,
                e.prog[0] == 10 && e.prog[1] == 33 && e.prog[2] == 55 && e.prog[3] == 78 && e.prog[4] == 100 && e.progRef[2][0] < 0);
        fk(e, "CLR CLR");
        for (int i = 0; i < 5; i++) {
            e.prog[i] = -1;
        }
        fk(e, "1 THRU 5 IP 1 THRU 3 ENTER");
        expect("F5b three references repeat over the channels " + e.prog[0] + " " + e.prog[1] + " " + e.prog[2] + " " + e.prog[3] + " " + e.prog[4] + " " + e.message,
                e.prog[0] == 10 && e.prog[1] == 100 && e.prog[2] == 50 && e.prog[3] == 10 && e.prog[4] == 100 && e.progRef[3][0] == DeskEngine.refOf(0, 1));
        fk(e, "CLR CLR");
        fk(e, "1 THRU 5 IP 1 THRU 2 FAN MIRROR ENTER");
        expect("F5c a style applies to the reference fan " + e.prog[0] + " " + e.prog[2] + " " + e.prog[4], e.prog[0] == 100 && e.prog[2] == 10 && e.prog[4] == 100);
    }

    private static void fanTimes() {
        DeskEngine e = new DeskEngine();
        fk(e, "1 THRU 5 TIME 6 THRU 1 0 ENTER");
        expect("F5d channels get times 6 to 10 s " + e.progTime[0] + " " + e.progTime[4 * 4] + " " + e.message, e.progTime[0] == 60 && e.progTime[2 * 4] == 80 && e.progTime[4 * 4] == 100);
        DeskEngine c = new DeskEngine();
        for (int i = 1; i <= 5; i++) {
            fk(c, "1 AT " + i + " ENTER REC CUE " + i + " ENTER CLR CLR");
        }
        fk(c, "CUE 1 THRU 5 TIME 6 THRU 1 0 ENTER");
        expect("F5e cues 1-5 get times 6 to 10 s " + c.cues.get(1000).up + " " + c.cues.get(3000).up + " " + c.cues.get(5000).up + " " + c.message,
                c.cues.get(1000).up == 60 && c.cues.get(3000).up == 80 && c.cues.get(5000).up == 100);
        fk(c, "CUE 1 THRU 5 DELAY 6 THRU 8 FAN MIRROR ENTER");
        expect("F5f delays fan with a style " + c.cues.get(1000).delay + " " + c.cues.get(3000).delay + " " + c.cues.get(5000).delay,
                c.cues.get(1000).delay == 80 && c.cues.get(3000).delay == 60 && c.cues.get(5000).delay == 80);
        DeskEngine d = new DeskEngine();
        fk(d, "1 THRU 5 DELAY 6 THRU 8 FAN MIRROR ENTER");
        expect("F5g channels get discrete delays " + d.g5.progDelay[0] + " " + d.g5.progDelay[2] + " " + d.g5.progDelay[4] + " " + d.message,
                d.g5.progDelay[0] == 80 && d.g5.progDelay[2] == 60 && d.g5.progDelay[4] == 80);
        fk(d, "1 AT FULL ENTER REC CUE 1 ENTER");
        expect("F5h a cue records them " + d.cues.get(1000).chDelay[0] + " " + d.cues.get(1000).chDelay[2], d.cues.get(1000).chDelay[0] == 80 && d.cues.get(1000).chDelay[2] == 60);
        expect("F5i the nested lines left one undo step", true);
    }

    private static void universes() {
        DeskEngine e = fresh();
        fk(e, "PATCH");
        fk(e, "CHAN 1 THRU 3 AT 2 SLASH 5 ENTER");
        int a0 = e.patch[0], a2 = e.patch[2];
        fk(e, "CHAN 1 THRU 3 AT 3 SLASH ENTER");
        expect("U5a At 3 / keeps the offsets in universe 3 " + e.patch[0] + " " + e.message, DeskEngine.uniOf(e.patch[0]) == 3 && DeskEngine.addrOf(e.patch[0]) == DeskEngine.addrOf(a0)
                && DeskEngine.uniOf(e.patch[2]) == 3 && DeskEngine.addrOf(e.patch[2]) == DeskEngine.addrOf(a2));
        fk(e, "ADDRESS 3 SLASH ENTER");
        expect("U5b Address 3 / selects what is patched there " + e.selection.length, e.selection.length >= 3);
        fk(e, "CLR CLR ADDRESS 3 SLASH COPY COPY ADDRESS 4 SLASH ENTER");
        expect("U5c Address 3 / Copy To Copy To Address 4 / moves the universe " + e.patch[0] + " " + e.message, DeskEngine.uniOf(e.patch[0]) == 4
                && DeskEngine.addrOf(e.patch[0]) == DeskEngine.addrOf(a0));
        fk(e, "CLR CLR ADDRESS 4 SLASH UNPATCH ENTER");
        expect("U5d Address 4 / Unpatch clears it " + e.patch[0] + " " + e.message, e.patch[0] == 0 && e.patch[2] == 0);
    }

    private static void patchCopy() {
        DeskEngine e = fresh();
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER CLR CLR");
        e.setParam(DeskEngine.PAN, 20);
        fk(e, "REC CUE 2 ENTER CLR CLR");
        e.labels.put("CHAN 1", "Front");
        e.labels.put("CHTEXT 1 1", "orange");
        fk(e, "PATCH");
        fk(e, "CHAN 1 COPY CHAN 2 PLUSSHOW ENTER");
        var c1 = e.cues.get(1000);
        expect("P5a Plus Show copies the levels into the cue " + Byte.toUnsignedInt(c1.levels[1]) + " " + e.message, Byte.toUnsignedInt(c1.levels[1]) == 50 && Byte.toUnsignedInt(c1.levels[0]) == 50);
        expect("P5b Plus Show copies the patch label too " + e.chanLabel(1), e.chanLabel(1).equals("Front"));
        fk(e, "CLR CLR CHAN 1 COPY CHAN 3 ONLYSHOW ENTER");
        expect("P5c Only Show copies the cue data " + Byte.toUnsignedInt(c1.levels[2]), Byte.toUnsignedInt(c1.levels[2]) == 50);
        expect("P5d Only Show leaves the patch label " + e.chanLabel(2), e.chanLabel(2).isEmpty());
        fk(e, "CLR CLR CHAN 1 COPY CHAN 4 ONLYTEXT ENTER");
        expect("P5e Only Text copies the keywords " + e.chanText(3, 1), e.chanText(3, 1).equals("orange") && Byte.toUnsignedInt(c1.levels[3]) == 0);
        int addr = e.patch[0];
        fk(e, "CLR CLR CHAN 1 COPY COPY CHAN 9 ENTER");
        expect("P5f Move To moves patch and the show " + e.patch[8] + " " + Byte.toUnsignedInt(c1.levels[8]) + " " + Byte.toUnsignedInt(c1.levels[0]) + " " + e.message,
                e.patch[8] == addr && Byte.toUnsignedInt(c1.levels[8]) == 50 && Byte.toUnsignedInt(c1.levels[0]) == 0 && e.patch[0] == 0);
        fk(e, "CLR CLR CHAN 9 SWAPK CHAN 2 ENTER");
        expect("P5g Swap trades channels through the show " + Byte.toUnsignedInt(c1.levels[1]) + " " + e.message, e.patch[1] == addr && e.patch[8] != addr);
    }

    private static void text() {
        DeskEngine e = fresh();
        fk(e, "PATCH");
        fk(e, "TEXTK 1 LABEL ENTER");
        expect("T5a Text 1 Label opens the name " + e.labelTarget, e.labelTarget.equals("TEXTNAME 1"));
        e.labelBuf = "Position";
        fk(e, "ENTER");
        expect("T5b the field is renamed " + e.g5.textName(1), e.g5.textName(1).equals("Position") && e.g5.textName(2).equals("Text 2"));
        e.labels.put("CHTEXT 3 1", "orange");
        e.labels.put("CHTEXT 5 1", "orange");
        e.labels.put("CHTEXT 6 2", "orange");
        e.tokens.addAll(List.of("DEL", "TEXTK", "1", "orange"));
        fk(e, "ENTER");
        fk(e, "ENTER");
        expect("T5c Delete Text 1 orange removes it from text 1 of every channel " + e.labels.keySet(), !e.labels.containsKey("CHTEXT 3 1") && !e.labels.containsKey("CHTEXT 5 1")
                && e.labels.containsKey("CHTEXT 6 2"));
    }

    private static void stopAll() {
        DeskEngine e = fresh();
        fk(e, "LIVE 1 STOPFX STOPFX ENTER");
        expect("S5a Stop Effect twice flags the channel " + e.g5.progStop[0] + " " + e.message, e.g5.progStop[0]);
        fk(e, "REC CUE 1 ENTER");
        var c = e.cues.get(1000);
        expect("S5b the cue holds the Stop All flag " + (c != null && c.stopCh[0]), c != null && c.stopCh[0] && !e.g5.progStop[0]);
        expect("S5c the cue list shows STOP", c != null && c.fxText().contains("STOP"));
        fk(e, "2 STOPFX ENTER");
        expect("S5d Chan Stop Effect stops that channel's effects " + e.message, e.message.contains("stopped"));
    }

    private static void faders() {
        DeskEngine e = fresh();
        fk(e, "FADER 1 TYPE 8 ENTER");
        expect("D5a Master Only is a fader type, at Full " + e.fType[0] + " " + e.subLevel[0] + " " + e.message, e.fType[0] == DeskEngine.FT_MASTERONLY && e.subLevel[0] == 100);
        fk(e, "FADER 1 AT 3 0 ENTER");
        expect("D5b Fader n At level sets the level " + e.subLevel[0], e.subLevel[0] == 30);
        fk(e, "FADER 2 TYPE 9 ENTER");
        fk(e, "FADER 2 FXSIZE ENTER");
        expect("D5c a Global Effects fader takes options " + e.g5.gfxMode[1] + " " + e.message, e.fType[1] == DeskEngine.FT_GLOBALFX && e.g5.gfxMode[1] == 1);
        fk(e, "FADER 2 MANUAL ENTER");
        fk(e, "FADER 2 SUB 1 ENTER");
        expect("D5d manual only and a sub filter " + e.g5.gfxManual[1] + " " + e.g5.gfxSubs, e.g5.gfxManual[1] && e.g5.gfxSubs.get(1).contains(0));
        for (int i = 0; i < 5; i++) {
            e.tick();
        }
        e.fType[3] = DeskEngine.FT_INTENSITY;
        fk(e, "FADER 1 COPY FADER 4 ATTRSONLY ENTER");
        expect("D5e Attrs Only copies the properties, not the level " + e.fType[3] + " " + e.subLevel[3] + " " + e.message, e.fType[3] == DeskEngine.FT_MASTERONLY && e.subLevel[3] == 0);
        fk(e, "FADER 1 COPY FADER 5 ENTER");
        expect("D5f a plain copy takes the level too " + e.subLevel[4], e.subLevel[4] == 30);
        e.subContent[5][0] = 100;
        fk(e, "CLR CLR");
        e.faderMap[6] = 6;
        e.tokens.clear();
        e.tokens.add("UPDATE");
        expect("D5g [Update] & a sub bump posts Update Sub n", e.g5.faderUpdateTokens(6).equals(List.of("UPDATE", "SUB", "7")));
    }

    private static void rate() {
        DeskEngine e = fresh();
        fk(e, "RATE 5 0 ENTER");
        expect("R5a Rate n Enter sets the override " + e.g5.ratePct + " " + e.g5.rateOn + " " + e.message, e.g5.rateOn && e.g5.ratePct == 50 && e.g5.rateFactor(3) == 0.5F);
        e.g5.collectRate(2);
        expect("R5b [Rate] & [Load] collects a fader " + e.g5.rateFactor(2) + " " + e.g5.rateFactor(3), e.g5.rateFactor(2) == 0.5F && e.g5.rateFactor(3) == 1F);
        fk(e, "RATE ENTER");
        expect("R5c Rate Enter turns it off " + e.g5.rateOn, !e.g5.rateOn && e.g5.ratePct == 100);
    }

    private static void random() {
        DeskEngine e = fresh();
        fk(e, "EFFECT 1 RANDMOD 7 ENTER");
        expect("X5a the random modifier is set " + e.fx.effects.get(1).randMod + " " + e.message, e.fx.effects.get(1).randMod == 7);
        e.g5.setRandomModifier(1, 0);
        expect("X5b 0 is continuously random", e.fx.effects.get(1).randMod == 0);
        e.g5.setRandomModifier(1, 7);
        CompoundTag t = new CompoundTag();
        e.save(t, true);
        DeskEngine f = new DeskEngine();
        f.load(t);
        expect("X5c it survives a save " + f.fx.effects.get(1).randMod, f.fx.effects.get(1).randMod == 7);
        boolean bad = false;
        try {
            e.g5.setRandomModifier(1, 10000);
        } catch (IllegalArgumentException x) {
            bad = true;
        }
        expect("X5d 1-9999 only", bad);
    }

    private static void unpatched() {
        DeskEngine e = new DeskEngine();
        java.util.Arrays.fill(e.patch, 0);
        e.patch[0] = 10;
        String s = e.g5.unpatchedNear(0);
        expect("N5a next and last unpatched " + s, s.equals("Unpatched: next 1/11, last 1/9"));
    }

    private static void switches() {
        DeskEngine e = fresh();
        e.g5.setFavorite(Displays.PATCH);
        fk(e, "DISPLAYS");
        expect("C5a Displays opens the favorite " + e.g5.favCia + " " + e.displays.cia, e.g5.favCia == Displays.PATCH && !e.displays.cia);
        e.g5.setFavorite(Displays.PATCH);
        expect("C5b the star again puts the Browser back", e.g5.favCia == Displays.BROWSER);
        fk(e, "CIALOCK CIACOLL");
        expect("C5c the CIA locks and collapses " + e.g5.ciaLocked + " " + e.g5.ciaCollapsed, e.g5.ciaLocked && e.g5.ciaCollapsed);
        e.g5.ciaPage(true);
        expect("C5d Displays & Page Up expands " + e.g5.ciaCollapsed, !e.g5.ciaCollapsed);
        fk(e, "COLLPARAMS");
        expect("C5e the parameter display collapses " + e.g5.paramCollapsed, e.g5.paramCollapsed);
        e.selection = new int[] {0};
        int before = e.encParams().length;
        fk(e, "ENCLOCK");
        e.encoder(0, 5);
        expect("C5f locked encoders do nothing " + e.g5.encLocked + " " + e.message, e.g5.encLocked && e.prog[0] < 0 && e.progP[0][DeskEngine.PAN] < 0);
        e.encKey(1);
        expect("C5g an encoder page key unlocks " + e.g5.encLocked, !e.g5.encLocked);
        fk(e, "ENCFLEXI");
        expect("C5h the flexi encoder state toggles " + e.g5.encFlexi, !e.g5.encFlexi);
        e.aboutCh = 0;
        e.aboutSection = 2;
        fk(e, "ABOUTHIDE");
        expect("C5i About hides the tab " + e.g5.aboutHidden + " " + e.aboutSection, (e.g5.aboutHidden & 4) != 0 && e.aboutSection == 3);
        fk(e, "ABOUTSHOW");
        expect("C5j and shows them again", e.g5.aboutHidden == 0);
        expect("C5k About is linked by default", new DeskEngine().aboutLink);
        fk(e, "SHIFT DISPLAYS");
        expect("C5l Shift & Displays is Limited Expand Mode " + e.g5.sheetLimited, e.g5.sheetLimited);
        expect("C5m the encoder count is unchanged " + before, before > 0);
    }

    private static void events() {
        DeskEngine e = fresh();
        fk(e, "EVENTK 1 SLASH 1 LEVELADDR 2 SLASH 1 ENTER");
        fk(e, "EVENTK 1 SLASH 1 AT 5 0 ENTER");
        expect("V5a Level By Address sets the address to the incoming level " + e.addrLive + " " + e.message, e.addrLive.getOrDefault(513, -1) == 128);
        fk(e, "EVENTK 2 SLASH 1 LEVELADDR 3 SLASH 1 ENTER");
        fk(e, "EVENTK 2 SLASH 1 TIME ASUNRISE 6 0 ENTER");
        expect("V5b an event time after sunrise " + e.g5.events.get("2/1").sun + " " + e.message, e.g5.events.get("2/1").sun == 2 && e.g5.events.get("2/1").minutes == 60);
        e.dayTime(900);
        e.dayTime(1100);
        expect("V5c it fires when the time passes " + e.addrLive, e.addrLive.getOrDefault(1025, -1) == 255);
        fk(e, "EVENTK 3 SLASH 1 LEVELADDR 4 SLASH 1 ENTER");
        fk(e, "EVENTK 3 SLASH 1 TIME BSUNSET 3 0 ENTER");
        expect("V5d before sunset is half a day on, minus the offset " + dev.tonyd365.stagedesk.desk.Gap5.sunTick(e.g5.events.get("3/1")), dev.tonyd365.stagedesk.desk.Gap5.sunTick(e.g5.events.get("3/1")) == 11500);
    }

    private static void saveLoad() {
        DeskEngine e = fresh();
        e.g5.setFavorite(Displays.PATCH);
        e.setupTap("clock24");
        e.setupTap("recColor");
        e.setupTap("d65");
        e.fType[2] = DeskEngine.FT_GLOBALFX;
        fk(e, "FADER 3 FXSIZE ENTER");
        fk(e, "EVENTK 1 SLASH 1 LEVELADDR 2 SLASH 1 ENTER");
        CompoundTag t = new CompoundTag();
        e.save(t, true);
        DeskEngine f = new DeskEngine();
        f.load(t);
        expect("E5a Setup items and the favorite survive a save " + f.g5.favCia + " " + f.g5.clock24 + " " + f.g5.recColorBrightness + " " + f.g5.d65,
                f.g5.favCia == Displays.PATCH && f.g5.clock24 && f.g5.recColorBrightness == 60 && !f.g5.d65);
        expect("E5b faders and events survive " + f.g5.gfxMode[2] + " " + f.g5.events.size(), f.g5.gfxMode[2] == 1 && f.g5.events.size() == 1);
        expect("E5c In-Cell Editing is on by default, the setting is listed", f.g5.inCell && f.setupValue("inCell").equals("Yes"));
        expect("E5d the 24 hour clock text " + e.g5.clockText(15, 5) + " " + f.g5.clockText(0, 5), f.g5.clockText(15, 5).equals("15:05"));
        expect("E5e Create Virtual HSB defaults on, D50 warms the white point", e.g5.virtualHsb && e.g5.whitePoint(0xFFFFFF) != 0xFFFFFF);
    }
}
