package dev.tonyd365.stagedesk.client;

import dev.tonyd365.stagedesk.desk.DeskEngine;
import dev.tonyd365.stagedesk.desk.Gap4;
import java.util.List;
import net.minecraft.nbt.CompoundTag;

/**
 * Engine-only self tests, Eos gap batch 4: Staging Mode in Blind and the Stage LED (G1), Data + parameter tiles (D4), Tab
 * Configuration (C4), playback filters and Exclude flags (F4), priority marks and the Mark prompt (M4), the Blind Spreadsheet
 * (B4), CSV and USITT ASCII (X4), computer-keyboard shortcuts (K4), Frames and Magic Sheet tools (Y4). Run from {@link SelfTest}.
 */
final class EngineTests13 {

    private EngineTests13() {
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
        staging();
        data();
        tabConfig();
        shortcuts();
        xfer();
        sheet();
        filters();
        marks();
        compound();
    }

    /** G1: Staging Mode in Blind, orange parameters, the Stage LED. */
    private static void staging() {
        DeskEngine e = fresh();
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER");
        fk(e, "CLR CLR BLIND CUE 1 ENTER");
        expect("G1a Blind on cue 1 " + e.blind + " " + e.blindKey, e.blind && e.blindKey == 1000);
        fk(e, "STAGE");
        expect("G1b Stage works in Blind", e.staging && e.g4.stageLed() == 1);
        fk(e, "1 AT 8 0 ENTER");
        expect("G1c the Blind edit is staged, the cue is not changed " + e.stagedLevel(0) + " " + e.blindValue(0, DeskEngine.INT), e.stagedLevel(0) == 80 && e.blindValue(0, DeskEngine.INT) == 50);
        e.selection = new int[] {0};
        e.setParam(DeskEngine.PAN, 33);
        expect("G1d a staged parameter " + e.stagedParam(0, DeskEngine.PAN) + " " + e.blindValue(0, DeskEngine.PAN), e.stagedParam(0, DeskEngine.PAN) == 33 && e.blindValue(0, DeskEngine.PAN) != 33);
        e.encoder(0, 5);
        expect("G1e a staged encoder turn keeps adding to the buffer " + e.stagedParam(0, DeskEngine.PAN) + " " + e.stagedCount(), e.stagedCount() == 1);
        fk(e, "STAGE");
        expect("G1f leaving with content: the LED blinks", !e.staging && e.g4.stageLed() == 2);
        fk(e, "STAGE");
        fk(e, "COPY ENTER");
        expect("G1g Copy To Enter commits to the Blind cue " + e.blindValue(0, DeskEngine.INT) + " " + e.blindValue(0, DeskEngine.PAN) + " " + e.stagedCount(),
                e.blindValue(0, DeskEngine.INT) == 80 && e.blindValue(0, DeskEngine.PAN) >= 33 && e.stagedCount() == 0);
        expect("G1h still staging after the commit: the LED is lit", e.g4.stageLed() == 1);
        fk(e, "STAGE");
        expect("G1i dark when not staging and the buffer is empty", e.g4.stageLed() == 0);
        // Live too
        fk(e, "LIVE");
        e.selection = new int[] {1};
        fk(e, "STAGE");
        e.setParam(DeskEngine.TILT, 44);
        expect("G1j a staged parameter in Live, not manual " + e.stagedParam(1, DeskEngine.TILT) + " " + e.progP[1][DeskEngine.TILT], e.stagedParam(1, DeskEngine.TILT) == 44 && e.progP[1][DeskEngine.TILT] < 0);
    }

    /** D4: [Data] and a parameter tile hide that parameter in the table; [Data] and a category folds it. */
    private static void data() {
        DeskEngine e = fresh();
        var ft = e.fixture(0);
        int all = dev.tonyd365.stagedesk.desk.DeskLayout.tableParams(ft, e.g4.tableFold()).length;
        e.g4.toggleHidden(DeskEngine.PAN);
        int[] ps = dev.tonyd365.stagedesk.desk.DeskLayout.tableParams(ft, e.g4.tableFold());
        expect("D4a a hidden parameter leaves the table " + ps.length + "/" + all, ps.length == all - 1 && java.util.Arrays.stream(ps).noneMatch(q -> q == DeskEngine.PAN));
        expect("D4b the hidden one is listed " + e.message, e.g4.hidden(DeskEngine.PAN) && e.message.contains("hidden"));
        e.g4.toggleHidden(DeskEngine.PAN);
        expect("D4c again shows it", dev.tonyd365.stagedesk.desk.DeskLayout.tableParams(ft, e.g4.tableFold()).length == all);
        e.g4.toggleHidden(DeskEngine.PAN);
        e.foldCategory(2);
        ps = dev.tonyd365.stagedesk.desk.DeskLayout.tableParams(ft, e.g4.tableFold());
        expect("D4d a folded category keeps its summary column next to hidden parameters", java.util.Arrays.stream(ps).noneMatch(q -> q == DeskEngine.RED)
                && java.util.Arrays.stream(ps).anyMatch(q -> q <= dev.tonyd365.stagedesk.desk.DeskLayout.SUM));
        CompoundTag t = new CompoundTag();
        e.save(t, true);
        DeskEngine f = fresh();
        f.load(t);
        expect("D4e hidden parameters are saved with the show", f.g4.hidden(DeskEngine.PAN) && !f.g4.hidden(DeskEngine.TILT));
        e.g4.toggleHidden(99);
        expect("D4f a bad index changes nothing", e.g4.hiddenParams == 1L << DeskEngine.PAN);
    }

    /** C4: Tab Configuration menus per display. */
    private static void tabConfig() {
        DeskEngine e = fresh();
        for (int d : new int[] {dev.tonyd365.stagedesk.desk.Displays.PSD, dev.tonyd365.stagedesk.desk.Displays.CUES, dev.tonyd365.stagedesk.desk.Displays.INUSE,
            dev.tonyd365.stagedesk.desk.Displays.DIRECT, dev.tonyd365.stagedesk.desk.Displays.SHEET, dev.tonyd365.stagedesk.desk.Displays.FADERS}) {
            expect("C4a display " + d + " has a configuration menu", Gap4.hasConfig(d) && !e.g4.cfgRows(d).isEmpty());
        }
        int psd = dev.tonyd365.stagedesk.desk.Displays.PSD;
        expect("C4b Display Master Playback Status is on by default", e.g4.cfgOn(psd, "master"));
        e.g4.cfgPick("cfg:" + psd + ":master");
        expect("C4c a tap switches it off", !e.g4.cfgOn(psd, "master"));
        e.g4.cfgPick("cfg:" + psd + ":countdown");
        expect("C4d PSD Time Countdown is the Setup switch " + e.psdCountdown, e.psdCountdown && e.g4.cfgOn(dev.tonyd365.stagedesk.desk.Displays.CUES, "countdown"));
        // channels in use
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER");
        fk(e, "2 AT 5 0 ENTER REC LIST 2 CUE 1 ENTER");
        int inuse = dev.tonyd365.stagedesk.desk.Displays.INUSE;
        expect("C4e all cue lists by default", e.g4.inUseShown(0) && e.g4.inUseShown(1));
        e.g4.cfgPick("cfg:" + inuse + ":list=1");
        expect("C4f a cue list limits Channels In Use " + e.g4.inUseShown(0) + e.g4.inUseShown(1), e.g4.inUseShown(0) && !e.g4.inUseShown(1));
        int sheet = dev.tonyd365.stagedesk.desk.Displays.SHEET;
        e.g4.cfgPick("cfg:" + sheet + ":lock");
        expect("C4g the Magic Sheet lock", e.g4.sheetLocked());
        int ds = dev.tonyd365.stagedesk.desk.Displays.DIRECT;
        expect("C4h Direct Selects banks default 3, then 1", e.g4.cfg(ds, "banks") == 3);
        e.g4.cfgPick("cfg:" + ds + ":banks=1");
        expect("C4i a radio keeps its choice", e.g4.cfg(ds, "banks") == 1);
        CompoundTag t = new CompoundTag();
        e.save(t, true);
        DeskEngine f = fresh();
        f.load(t);
        expect("C4j options are saved " + f.g4.cfg(ds, "banks"), f.g4.cfg(ds, "banks") == 1 && f.g4.sheetLocked() && !f.g4.cfgOn(psd, "master"));
    }

    /** K4: the Eos computer-keyboard shortcuts. */
    private static void shortcuts() {
        var sc = dev.tonyd365.stagedesk.desk.Shortcuts.KEYS;
        int bad = 0;
        StringBuilder why = new StringBuilder();
        for (var en : sc.entrySet()) {
            String w = dev.tonyd365.stagedesk.desk.Shortcuts.word(en.getValue());
            String back = DeskEngine.typedKeyOf(w);
            if (!en.getValue().equals(back) && !(en.getValue().equals("TIME") && "TIME2".equals(back))) {
                bad++;
                why.append(en.getKey()).append("=").append(en.getValue()).append("/").append(w).append("/").append(back).append(" ");
            }
        }
        expect("K4a every shortcut's word types back to its key " + why, bad == 0);
        var S = dev.tonyd365.stagedesk.desk.Shortcuts.class;
        expect("K4b F1 Live, F2 Blind, F4 Format, F6 Stage, F9 Displays", "LIVE".equals(S_lookup("F1", false)) && "BLIND".equals(S_lookup("F2", false))
                && "FORMAT".equals(S_lookup("F4", false)) && "STAGE".equals(S_lookup("F6", false)) && "DISPLAYS".equals(S_lookup("F9", false)));
        expect("K4c Control+D is Data, Alt+C is Color Palette, Alt+1 is softkey 1", "DATA".equals(S_lookup("CONTROL+D", false)) && "CP".equals(S_lookup("ALT+C", false))
                && "SK1".equals(S_lookup("ALT+1", false)));
        expect("K4d plain letters need hotkeys on", S_lookup("Q", false) == null && "CUE".equals(S_lookup("Q", true)) && "REC".equals(S_lookup("R", true)));
        expect("K4e the editing keys are not shortcuts (the command line edits with them)", S_lookup("BACKSPACE", true) == null && S_lookup("ENTER", true) == null);
        expect("K4f Shift+Backspace is Clear, Shift+= is Plus %", "CLR".equals(S_lookup("SHIFT+BACKSPACE", false)) && "PLUSP".equals(S_lookup("SHIFT+EQUALS", true)));
        String j = dev.tonyd365.stagedesk.desk.Shortcuts.json();
        expect("K4g the web table is JSON with the plain keys marked " + j.substring(0, Math.min(60, j.length())), j.startsWith("{\"F1\":\"Live\"") && j.contains("\"Q\":\"!Cue\""));
        expect("K4h GLFW names: F1, Enter, a letter", "F1".equals(dev.tonyd365.stagedesk.desk.Shortcuts.glfwName(290)) && "ENTER".equals(dev.tonyd365.stagedesk.desk.Shortcuts.glfwName(257))
                && "Q".equals(dev.tonyd365.stagedesk.desk.Shortcuts.glfwName(81)));
        // a shortcut's key works on the engine as the key itself does
        DeskEngine e = fresh();
        fk(e, dev.tonyd365.stagedesk.desk.Shortcuts.KEYS.get("F2"));
        expect("K4i F2 puts the engine in Blind", e.blind);
        fk(e, dev.tonyd365.stagedesk.desk.Shortcuts.KEYS.get("F1"));
        expect("K4j F1 back to Live", !e.blind);
    }

    private static String S_lookup(String combo, boolean hot) {
        return dev.tonyd365.stagedesk.desk.Shortcuts.lookup(combo, hot);
    }

    /** X4: CSV patch, CSV cues and USITT ASCII cues. */
    private static void xfer() {
        DeskEngine e = fresh();
        e.patch[0] = DeskEngine.absAddr(1, 1);
        e.patch[1] = DeskEngine.absAddr(2, 20);
        e.labels.put("CHAN 1", "Front, \"wash\"");
        String csv = e.g4.patchCsv();
        expect("X4a the patch CSV has a header and one row per patched channel " + csv.replace("\n", "|"), csv.startsWith("Channel,Address,Type,Label\n") && csv.contains("2/20") && csv.lines().count() >= 3);
        DeskEngine f = fresh();
        var errs = new java.util.ArrayList<String>();
        int n = f.g4.importPatchCsv(csv, errs);
        expect("X4b the CSV reads back the same patch " + n + " " + errs, n >= 2 && f.patch[0] == e.patch[0] && f.patch[1] == e.patch[1] && f.type[0] == e.type[0]);
        expect("X4c a label with a comma and quotes survives " + f.chanLabel(0), f.chanLabel(0).equals("Front, \"wash\""));
        errs.clear();
        int bad = f.g4.importPatchCsv("Channel,Address,Type,Label\n5000,1/1,,\n3,9/9,Nothing Such,\nx,,,\n4,1/5,,Ok\n", errs);
        expect("X4d bad rows are reported and skipped " + bad + " " + errs, bad == 1 && errs.size() == 3 && f.patch[3] == DeskEngine.absAddr(1, 5));
        // cues
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER");
        e.cues.get(1000).label = "Opening";
        fk(e, "1 THRU 2 AT 8 0 ENTER REC CUE 2 ENTER");
        e.cues.get(2000).up = 25;
        e.cues.get(2000).follow = 40;
        e.selection = new int[] {1};
        e.setParam(DeskEngine.PAN, 61);
        fk(e, "REC CUE 3 ENTER");
        String cc = e.g4.cuesCsv();
        expect("X4e the cue CSV lists every cue " + cc.replace("\n", "|"), cc.startsWith("List,Cue,Label") && cc.contains("1,1,Opening,") && cc.lines().count() == 4);
        String asc = e.g4.asciiCues();
        expect("X4f the ASCII file has the USITT header and the cue blocks " + asc.lines().limit(8).toList(), asc.startsWith("Ident 3:0\nManufacturer ETC") && asc.contains("Cue 2\n") && asc.contains("$$Text Opening")
                && asc.contains("Chan 1@80"));
        DeskEngine g = fresh();
        errs.clear();
        int nc = g.g4.importAscii(asc, errs);
        DeskEngine.Cue c2 = g.lists.get(1).get(2000);
        expect("X4g the ASCII reads back: 3 cues, times, levels " + nc + " " + errs, nc == 3 && errs.isEmpty() && c2 != null && c2.up == 25 && c2.follow == 40 && Math.round(c2.levels[0]) == 80 && c2.expl[1]);
        expect("X4h label and parameter come back", g.lists.get(1).get(1000).label.equals("Opening") && g.lists.get(1).get(3000).explP[1 * DeskEngine.NP + DeskEngine.PAN]
                && g.lists.get(1).get(3000).params[1 * DeskEngine.NP + DeskEngine.PAN] == 61);
        e.g4.asciiHex = false;
        e.g4.asciiMixed = false;
        e.g4.asciiManuf = false;
        e.g4.asciiStdDelim = false;
        String plain = e.g4.asciiCues();
        expect("X4i decimal, upper case, no manufacturer data, commas " + plain.lines().limit(10).toList(), plain.contains("CUE 2\n") && plain.contains("CHAN 1@80,2@80") && !plain.contains("$$PARAM") && !plain.contains("$$FOLLOW"));
        DeskEngine h = fresh();
        errs.clear();
        h.g4.importAscii(plain, errs);
        expect("X4j the plain file reads back too " + errs, errs.isEmpty() && Math.round(h.lists.get(1).get(2000).levels[1]) == 80);
        errs.clear();
        fresh().g4.importAscii("Chan 1@FF\n", errs);
        expect("X4k data before a Cue line is a reported problem " + errs, errs.size() == 1);
        // the files
        try {
            java.nio.file.Path dir = java.nio.file.Files.createTempDirectory("sdx");
            Gap4.exportDirOverride = dir;
            e.g4.asciiHex = true;
            e.g4.xfer("xc_asc", "My Show");
            e.g4.xfer("xp_patch", "My Show");
            expect("X4l the files are written " + e.message, java.nio.file.Files.isRegularFile(dir.resolve("My Show.asc")) && java.nio.file.Files.isRegularFile(dir.resolve("My Show-patch.csv")));
            DeskEngine k = fresh();
            k.g4.xfer("ic_asc", "My Show");
            expect("X4m the browser's Import reads the file " + k.message, k.lists.containsKey(1) && k.lists.get(1).size() == 3 && k.message.startsWith("Imported 3 cues"));
            k.g4.xfer("ip_patch", "Missing");
            expect("X4n a missing file is an error " + k.message, k.message.startsWith("Error"));
        } catch (java.io.IOException x) {
            expect("X4l temp dir " + x, false);
        } finally {
            Gap4.exportDirOverride = null;
        }
    }

    /** B4: the Blind Spreadsheet over many targets. */
    private static void sheet() {
        DeskEngine e = fresh();
        fk(e, "1 THRU 2 AT 5 0 ENTER REC CUE 1 ENTER");
        fk(e, "1 AT 8 0 ENTER");
        e.selection = new int[] {0};
        e.setParam(DeskEngine.PAN, 40);
        fk(e, "REC CUE 2 ENTER");
        fk(e, "2 AT 2 0 ENTER REC CUE 3 ENTER");
        fk(e, "CLR CLR BLIND CUE 1 ENTER FORMAT");
        expect("B4a Blind and the format steps to the spreadsheet " + e.format + e.tableView, e.blind && (e.format || e.tableView));
        while (!e.format) {
            fk(e, "FORMAT");
        }
        var keys = e.g4.sheetKeys();
        expect("B4b the rows are the cues " + keys, keys.equals(List.of(1000, 2000, 3000)));
        var cols = e.g4.sheetCols();
        expect("B4c the columns are channels, each with its intensity and parameters " + cols.size(), cols.size() > 20 && cols.get(0)[0] == 0 && cols.get(0)[1] == DeskEngine.INT && cols.get(1)[0] == 0 && cols.get(1)[1] >= 0);
        expect("B4d cells read each target: ch 1 is 50, 80, 80 (tracked) and ch 2 is 50, 50, 20 " + e.g4.sheetValue(1000, 0, DeskEngine.INT) + e.g4.sheetValue(2000, 0, DeskEngine.INT) + e.g4.sheetValue(3000, 0, DeskEngine.INT),
                e.g4.sheetValue(1000, 0, DeskEngine.INT) == 50 && e.g4.sheetValue(2000, 0, DeskEngine.INT) == 80 && e.g4.sheetValue(3000, 0, DeskEngine.INT) == 80
                && e.g4.sheetValue(3000, 1, DeskEngine.INT) == 20);
        expect("B4e own data against tracking", e.g4.sheetOwn(2000, 0, DeskEngine.INT) && !e.g4.sheetOwn(3000, 0, DeskEngine.INT) && e.g4.sheetValue(2000, 0, DeskEngine.PAN) == 40);
        int before = e.blindKey;
        expect("B4f a cell of another cue is set at once, the Blind cue stays " + e.blindKey, e.g4.sheetSet(3000, 1, DeskEngine.INT, 65) && e.g4.sheetValue(3000, 1, DeskEngine.INT) == 65 && e.blindKey == before);
        expect("B4g and taken out again (At Enter)", e.g4.sheetSet(3000, 1, DeskEngine.INT, -1) && e.g4.sheetValue(3000, 1, DeskEngine.INT) == 50);
        e.g4.sheetPick(1, dev.tonyd365.stagedesk.desk.Gap4.SHEET_X0 + 0.5, 0);
        expect("B4h a tap picks the row's cue and the column's channel " + e.blindKey + " " + java.util.Arrays.toString(e.selection), e.blindKey == 2000 && java.util.Arrays.equals(e.selection, new int[] {0}));
        fk(e, "AT 3 3 ENTER");
        expect("B4i typing then edits that cue at once " + e.g4.sheetValue(2000, 0, DeskEngine.INT), e.g4.sheetValue(2000, 0, DeskEngine.INT) == 33);
        fk(e, "SHIFT FORMAT");
        expect("B4j Shift Format: intensity only " + e.g4.sheetCols().size(), e.g4.sheetIntOnly && e.g4.sheetCols().stream().allMatch(c -> c[1] == DeskEngine.INT) && e.format);
        fk(e, "SHIFT FORMAT");
        expect("B4k and back", !e.g4.sheetIntOnly && e.g4.sheetCols().size() > 20);
        e.g4.toggleHidden(DeskEngine.PAN);
        expect("B4l a hidden parameter is not a column", e.g4.sheetCols().stream().noneMatch(c -> c[1] == DeskEngine.PAN));
        e.g4.toggleHidden(DeskEngine.PAN);
        e.foldCategory(2);
        expect("B4m a folded category hides its parameters", e.g4.sheetCols().stream().noneMatch(c -> c[1] == DeskEngine.RED));
        e.foldCategory(2);
        // presets and subs
        fk(e, "CLR CLR LIVE");
        fk(e, "1 AT 7 0 ENTER REC PRESET 1 ENTER");
        fk(e, "2 AT 4 0 ENTER REC PRESET 2 ENTER");
        fk(e, "BLIND PRESET 1 ENTER");
        expect("B4n presets list as rows too " + e.blindKind + " " + e.g4.sheetKeys(), e.g4.sheetKeys().size() == 2 && e.g4.sheetValue(e.g4.sheetKeys().get(1), 1, DeskEngine.INT) == 40);
    }

    private static DeskEngine.Cue cue(DeskEngine e, int list, int key, int ch, int level) {
        DeskEngine.Cue c = e.lists.computeIfAbsent(list, k -> new java.util.TreeMap<>()).get(key);
        if (c == null) {
            c = new DeskEngine.Cue();
            c.up = 0;
            c.down = 0;
            e.lists.get(list).put(key, c);
        }
        c.levels[ch] = (byte) level;
        c.expl[ch] = true;
        return c;
    }

    /** F4: Chan and Param Filters on cue lists and subs, Exclude flags. */
    private static void filters() {
        DeskEngine e = fresh();
        cue(e, 1, 1000, 0, 80);
        DeskEngine.Cue c = cue(e, 1, 1000, 1, 60);
        c.params[0 * DeskEngine.NP + DeskEngine.PAN] = 30;
        c.explP[0 * DeskEngine.NP + DeskEngine.PAN] = true;
        e.cues = e.lists.get(1);
        e.g4.setChanFilter(false, 1, new int[] {0});
        e.key("GOTOCUE");
        fk(e, "1 ENTER");
        tick(e, 200);
        expect("F4a a Chan Filter: only channel 1 plays " + Math.round(e.base(0)) + " " + Math.round(e.base(1)), Math.round(e.base(0)) == 80 && Math.round(e.base(1)) == 0);
        expect("F4b the filter is shown in the About text " + e.g4.filterText(false, 1), e.g4.filterText(false, 1).contains("1 ch"));
        e = fresh();
        c = cue(e, 1, 1000, 0, 80);
        cue(e, 1, 1000, 1, 60);
        c.params[0 * DeskEngine.NP + DeskEngine.PAN] = 30;
        c.explP[0 * DeskEngine.NP + DeskEngine.PAN] = true;
        e.cues = e.lists.get(1);
        e.g4.setParamFilter(false, 1, 1);
        fk(e, "GOTOCUE 1 ENTER");
        tick(e, 200);
        expect("F4c a Param Filter of Intensity alone: levels play, the pan does not " + Math.round(e.base(1)) + " " + e.paramOut(0, DeskEngine.PAN), Math.round(e.base(0)) == 80 && Math.round(e.base(1)) == 60
                && Math.round(e.paramOut(0, DeskEngine.PAN)) == DeskEngine.HOME[DeskEngine.PAN]);
        e.g4.setParamFilter(false, 1, 0);
        expect("F4d clearing both filters", !e.g4.hasFilter(false, 1));
        // tapping
        e.selection = new int[] {3, 4};
        e.g4.tapChanFilter(false, 2);
        expect("F4e a tap takes the selection as the filter", e.g4.hasFilter(false, 2) && e.g4.listPlays(2, 3) && !e.g4.listPlays(2, 5));
        e.g4.tapChanFilter(false, 2);
        expect("F4f the same again clears it", !e.g4.hasFilter(false, 2));
        e.recFilter = 1;
        e.g4.tapParamFilter(false, 2);
        expect("F4g the Filter keys' parameters go to the Param Filter " + e.g4.filterText(false, 2), e.g4.hasFilter(false, 2) && e.g4.listParamOk(2, DeskEngine.INT) && !e.g4.listParamOk(2, DeskEngine.PAN));
        e.recFilter = 0;
        // a list on a fader
        DeskEngine f = fresh();
        cue(f, 2, 1000, 5, 70);
        cue(f, 2, 1000, 6, 70);
        f.g4.setChanFilter(false, 2, new int[] {6});
        f.loadFader(4, 2);
        f.faderGo(4);
        tick(f, 80);
        expect("F4h a list on a fader plays only its filtered channels " + Math.round(f.output(5)) + " " + Math.round(f.output(6)), Math.round(f.output(5)) == 0 && Math.round(f.output(6)) == 70);
        // subs
        DeskEngine g = fresh();
        g.subContent[0][0] = 100;
        g.subContent[0][1] = 100;
        g.subLevel[0] = 100;
        g.subBump[0] = false;
        float both = g.sub(0) + g.sub(1);
        g.g4.setChanFilter(true, 0, new int[] {1});
        expect("F4i a sub's Chan Filter " + both + " " + g.sub(0) + " " + g.sub(1), both == 200 && g.sub(0) == 0 && g.sub(1) == 100);
        expect("F4j the fader ribbon says C and F", g.g4.ribbon(true, 0).equals(" C") && (g.g4.ribbon(false, 2).isEmpty()));
        // Exclude flags
        DeskEngine h = fresh();
        h.type[20] = 0;
        h.patch[20] = 100;
        cue(h, 2, 1000, 20, 100);
        h.loadFader(3, 2);
        h.faderGo(3);
        tick(h, 80);
        h.grandMaster = 50;
        byte[] d1 = h.dmx();
        h.g4.toggleExcl(2, Gap4.L_XGM);
        byte[] d2 = h.dmx();
        expect("F4k Exclude From Grandmaster: the list's channel is not mastered " + (d1[99] & 255) + " " + (d2[99] & 255) + " " + h.message, (d1[99] & 255) < 140 && (d2[99] & 255) > 250);
        h.g4.toggleExcl(2, Gap4.L_XGM);
        h.subContent[2][20] = 30;
        h.subInhibit[2] = true;
        h.subLevel[2] = 100;
        float inh = h.output(20);
        h.g4.toggleExcl(2, Gap4.L_XINH);
        expect("F4l Exclude From Inhibitive Sub " + inh + " " + h.output(20), Math.round(inh) == 30 && Math.round(h.output(20)) == 100);
        h.g4.toggleExcl(2, Gap4.L_XINH);
        // exclude from record
        fk(h, "5 AT 2 0 ENTER");
        h.g4.toggleExcl(2, Gap4.L_XREC);
        fk(h, "REC CUE 1 ENTER");
        DeskEngine.Cue rc = h.lists.get(1).get(1000);
        expect("F4m Exclude From Record: the list's channel is left out of a Record, manual data is in " + rc, rc != null && rc.expl[4] && !rc.expl[20]);
        h.g4.toggleExcl(2, Gap4.L_XREC);
        fk(h, "REC CUE 2 ENTER");
        expect("F4n without the flag it records", h.lists.get(1).get(2000).expl[20] || h.lists.get(1).get(2000).levels[20] == 100);
        // save
        e.g4.setChanFilter(false, 1, new int[] {2, 3});
        e.g4.setParamFilter(true, 4, 1);
        e.toggleListProp(1, Gap4.L_XSOLO);
        CompoundTag t = new CompoundTag();
        e.save(t, true);
        DeskEngine k = fresh();
        k.load(t);
        expect("F4o filters and flags are saved", k.g4.listPlays(1, 3) && !k.g4.listPlays(1, 0) && !k.g4.subOk(4, 0, DeskEngine.PAN) && k.g4.subOk(4, 0, DeskEngine.INT) && k.listProp(1, Gap4.L_XSOLO));
    }

    /** M4: Create Mark Cue prompt, priority marks. */
    private static void marks() {
        DeskEngine e = fresh();
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER");
        fk(e, "1 MARK CUE 9 ENTER");
        expect("M4a a mark to a cue that is not there asks first: " + e.message, e.message.contains("Create Mark Cue?"));
        fk(e, "ENTER");
        String m1 = e.message;
        fk(e, "REC CUE 5 ENTER");
        expect("M4b the second Enter creates the mark cue and marks to it " + m1 + " | " + e.message + " " + e.cues.keySet() + " " + e.current, e.cues.containsKey(9000) && e.cues.get(5000) != null && e.cues.get(5000).markCue[0] == 9000);
        expect("M4c that cue carries the mark flag", e.cues.get(9000).mark);
        // priority
        DeskEngine g = fresh();
        fk(g, "1 AT 8 0 ENTER REC CUE 1 ENTER");
        fk(g, "1 AT 0 ENTER REC CUE 2 ENTER");
        fk(g, "REC CUE 3 ENTER");
        fk(g, "REC CUE 4 ENTER");
        fk(g, "1 AT 6 0 ENTER REC CUE 5 ENTER");
        fk(g, "CUE 2 MARK MARKLO ENTER");
        fk(g, "CUE 3 MARK MARKHI ENTER");
        expect("M4d priority flags " + g.cues.get(2000).markPri + g.cues.get(3000).markPri, g.cues.get(2000).markPri == 2 && g.cues.get(3000).markPri == 1 && g.cues.get(2000).mark);
        expect("M4e flags read mh and ml " + g.g4.markFlag(g.cues.get(3000)) + g.g4.markFlag(g.cues.get(2000)), g.g4.markFlag(g.cues.get(3000)).equals("mh") && g.g4.markFlag(g.cues.get(2000)).equals("ml"));
        expect("M4f a plain Mark picks the high priority cue " + g.g4.pickMark(g.cues, 5000, 0), g.g4.pickMark(g.cues, 5000, 0) == 3000);
        fk(g, "CUE 3 MARK ENTER");
        expect("M4g a plain Mark takes the flag and priority off, the low one is left " + g.g4.pickMark(g.cues, 5000, 0), g.g4.pickMark(g.cues, 5000, 0) == 2000 && !g.cues.get(3000).mark);
        CompoundTag t = new CompoundTag();
        g.save(t, true);
        DeskEngine k = fresh();
        k.load(t);
        expect("M4h priorities save and load", k.cues.get(2000).markPri == 2);
    }

    /** P4: multipart and compound channels (Eos p.417). */
    private static void compound() {
        DeskEngine e = fresh();
        e.patchMode = true;
        int dim = 0;
        for (int i = 0; i < DeskEngine.LIBRARY.size(); i++) {
            if (DeskEngine.LIBRARY.get(i).has(DeskEngine.INT) && !DeskEngine.LIBRARY.get(i).has(DeskEngine.RED) && DeskEngine.LIBRARY.get(i).slots().length == 1) {
                dim = i;
                break;
            }
        }
        int rgb = -1;
        for (int i = 0; i < DeskEngine.LIBRARY.size() && rgb < 0; i++) {
            var f = DeskEngine.LIBRARY.get(i);
            if (f.has(DeskEngine.RED) && f.has(DeskEngine.GREEN) && f.has(DeskEngine.BLUE) && !f.has(DeskEngine.PAN)) {
                rgb = i;
            }
        }
        e.type[30] = dim;
        e.patch[30] = 31;
        fk(e, "3 1 PART 2 AT 1 0 0 TYPE " + (rgb + 1) + " ENTER");
        expect("P4a part 2 has its own type and address " + e.chParts.get(30), e.chParts.get(30) != null && e.chParts.get(30).get(2)[0] == rgb && e.chParts.get(30).get(2)[1] == 100);
        e.patchMode = false;
        expect("P4b the channel is one compound channel: color parameters from part 2 " + e.hasParam(30, DeskEngine.RED), e.hasParam(30, DeskEngine.RED) && e.hasParam(30, DeskEngine.INT) && !e.hasParam(30, DeskEngine.PAN));
        expect("P4c part 1 keeps its footprint " + e.fixtureOwn(30).slots().length, e.fixtureOwn(30).slots().length == 1 && e.channelAt(31) == 30);
        fk(e, "3 1 AT 5 0 ENTER");
        e.setParam(DeskEngine.RED, 100);
        byte[] d = e.dmx();
        int redSlot = -1;
        int[] sl = DeskEngine.LIBRARY.get(rgb).slots();
        for (int i = 0; i < sl.length; i++) {
            if (sl[i] == DeskEngine.RED) {
                redSlot = i;
            }
        }
        expect("P4d intensity goes out on part 1, the color on part 2 " + (d[30] & 255) + " " + (d[99 + redSlot] & 255), (d[30] & 255) > 120 && (d[30] & 255) < 135 && redSlot >= 0 && (d[99 + redSlot] & 255) > 120);
        e.patchMode = true;
        fk(e, "CLR CLR 3 1 PART 1 THRU 5");
        e.key("ENTER");
        expect("P4e Part 1 Thru 5 only selects, nothing is removed " + e.chParts.get(30), e.chParts.get(30) != null && e.chParts.get(30).containsKey(2));
        CompoundTag t = new CompoundTag();
        e.save(t, true);
        DeskEngine k = fresh();
        k.load(t);
        expect("P4f the compound channel saves and loads", k.hasParam(30, DeskEngine.RED) && k.chParts.get(30).get(2)[1] == 100);
    }
}
