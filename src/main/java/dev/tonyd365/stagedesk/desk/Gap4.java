package dev.tonyd365.stagedesk.desk;

import dev.tonyd365.stagedesk.desk.DeskEngine.Cue;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;

/**
 * Eos gap batch 4 (kept apart from {@link DeskEngine}): Staging Mode in Blind and its Stage key LED, parameter tile hiding with
 * [Data], the Tab Configuration menus, playback filters and the Exclude flags of cue lists and submasters, priority marks, the
 * mark prompt, the Blind Spreadsheet and CSV / USITT ASCII import and export.
 */
public final class Gap4 {
    private final DeskEngine e;

    Gap4(DeskEngine e) {
        this.e = e;
    }

    private static final int NP = DeskEngine.NP;
    private static final int CH = DeskEngine.CHANNELS;

    // ---- Staging Mode in Blind ----

    private Cue sCue;
    private int[] sPal, sPalCopy;
    private int sSub = -1;
    private byte[] sSubI, sSubP;
    private byte[] cLev, cPar;
    private boolean[] cExp, cExpP;

    /** Copies the data of the Blind target, to put it back after a staged edit. */
    void blindSnapshot() {
        sCue = null;
        sPal = null;
        sSub = -1;
        if (DeskEngine.palKind(e.blindKind) >= 0) {
            sPal = e.palettes.get(e.blindKind).get(e.blindKey);
            sPalCopy = sPal == null ? null : sPal.clone();
        } else if (e.blindKind.equals("SUB")) {
            sSub = e.blindKey;
            sSubI = e.subContent[sSub].clone();
            sSubP = e.sp(sSub).clone();
        } else {
            sCue = e.blindCues().get(e.blindKey);
            if (sCue != null) {
                cLev = sCue.levels.clone();
                cPar = sCue.params.clone();
                cExp = sCue.expl.clone();
                cExpP = sCue.explP.clone();
            }
        }
    }

    /** The snapshotted target as one array (channel x intensity and parameters), -1 where it holds nothing. */
    int[] blindRaw() {
        int[] r = new int[CH * (NP + 1)];
        java.util.Arrays.fill(r, -1);
        for (int ch = 0; ch < CH; ch++) {
            for (int sl = 0; sl <= NP; sl++) {
                int i = ch * (NP + 1) + sl, q = sl - 1;
                if (sCue != null) {
                    r[i] = sl == 0 ? (sCue.expl[ch] ? sCue.levels[ch] : -1) : sCue.explP[ch * NP + q] ? sCue.params[ch * NP + q] : -1;
                } else if (sPal != null) {
                    r[i] = sPal[i];
                } else if (sSub >= 0) {
                    r[i] = sl == 0 ? (e.subContent[sSub][ch] != 0 ? e.subContent[sSub][ch] : -1) : e.sp(sSub)[ch * NP + q];
                }
            }
        }
        return r;
    }

    void blindRestore() {
        if (sCue != null) {
            System.arraycopy(cLev, 0, sCue.levels, 0, cLev.length);
            System.arraycopy(cPar, 0, sCue.params, 0, cPar.length);
            System.arraycopy(cExp, 0, sCue.expl, 0, cExp.length);
            System.arraycopy(cExpP, 0, sCue.explP, 0, cExpP.length);
        } else if (sPal != null && sPalCopy != null) {
            System.arraycopy(sPalCopy, 0, sPal, 0, sPalCopy.length);
        } else if (sSub >= 0) {
            System.arraycopy(sSubI, 0, e.subContent[sSub], 0, sSubI.length);
            System.arraycopy(sSubP, 0, e.sp(sSub), 0, sSubP.length);
        }
    }

    /** The [Stage] key LED: 0 dark, 1 lit (in Staging Mode), 2 blinking (out of it, with content in the buffer). */
    public int stageLed() {
        return e.staging ? 1 : e.stagedCount() > 0 ? 2 : 0;
    }

    // ---- Data + parameter tile: hide or show a parameter in the table and the spreadsheet ----

    /** Parameters hidden from the Table and the Blind Spreadsheet (bit per parameter index). */
    public long hiddenParams;
    /** [Shift] & [Format] in the Blind Spreadsheet: intensity only. */
    public boolean sheetIntOnly;

    /** [Data] held and a parameter button pressed: that parameter is hidden, or shown again. */
    public void toggleHidden(int q) {
        if (q < 0 || q >= NP) {
            return;
        }
        hiddenParams ^= 1L << q;
        e.message = DeskEngine.PARAMS[q] + ((hiddenParams & (1L << q)) != 0 ? " hidden" : " shown");
    }

    public boolean hidden(int q) {
        return q >= 0 && q < NP && (hiddenParams & (1L << q)) != 0;
    }

    /** What the table's column layout is told: the collapsed categories (bits 0-2) and the hidden parameters above them. */
    public long tableFold() {
        return e.collapsedCats | hiddenParams << 3;
    }


    // ---- Tab Configuration menus (Eos p.340-370, 750): the options of a display, kept for the display type ----

    /** Options per display: "check|key|label|default" or "radio|group|value|label|default". */
    private static final java.util.Map<Integer, String[]> CFG = java.util.Map.of(
        Displays.PSD, new String[] {"check|parts|Display Cue Parts|0", "check|links|Display Cue Links|1", "check|scenes|Display Scenes|1",
            "check|followhang|Display Follow/Hang Indicator|1", "check|countdown|Display PSD Time Countdown|0", "check|master|Display Master Playback Status|1",
            "check|ribbon|Display Fader Ribbon|1", "check|notes|Display Notes|0", "check|pnotes|Display Pending Cue Notes|0", "check|alert|Display Alert Column|0"},
        Displays.CUES, new String[] {"check|parts|Display Cue Parts|0", "check|links|Display Cue Links|1", "check|scenes|Display Scenes|1",
            "check|countdown|Display PSD Time Countdown|0", "check|cues|Display Cues|1"},
        Displays.SHEET, new String[] {"check|lock|Lock|0", "check|reflabels|Show Reference Labels|0"},
        Displays.DIRECT, new String[] {"radio|banks|1|1 Bank|0", "radio|banks|2|2 Banks|0", "radio|banks|3|3 Banks|1", "check|ctrlleft|Control Buttons On The Left|0",
            "check|dblclick|Double Click Jumps To The Target|0"},
        Displays.FADERS, new String[] {"check|mainpair|Show Main Fader Pair|0", "radio|size|0|Fader Display Small|1", "radio|size|1|Fader Display Large|0",
            "radio|size|2|Fader Display Hidden|0", "check|nudge|Use Nudge Buttons|0"},
        Displays.COLOR, new String[] {"check|gel|Show Gel Dots|1", "check|brightest|Brightest Match|0"});

    private final TreeMap<String, Integer> cfgVal = new TreeMap<>();

    /** Whether a display has a configuration submenu (the Live and Blind one is the engine's own). */
    public static boolean hasConfig(int disp) {
        return disp == Displays.INUSE || CFG.containsKey(disp);
    }

    private static String[] def(int disp, String key) {
        for (String r : CFG.getOrDefault(disp, new String[0])) {
            String[] p = r.split("\\|");
            if (p[1].equals(key)) {
                return p;
            }
        }
        return null;
    }

    /** The value of a display option: a check 0 / 1, a radio group its chosen value. */
    public int cfg(int disp, String key) {
        Integer v = cfgVal.get(disp + "." + key);
        if (v != null) {
            return v;
        }
        if (disp == Displays.INUSE) {
            return 0;
        }
        String[] rows = CFG.getOrDefault(disp, new String[0]);
        for (String r : rows) {
            String[] p = r.split("\\|");
            if (p[0].equals("check") && p[1].equals(key)) {
                return Integer.parseInt(p[3]);
            }
            if (p[0].equals("radio") && p[1].equals(key) && p[4].equals("1")) {
                return Integer.parseInt(p[2]);
            }
        }
        return 0;
    }

    public boolean cfgOn(int disp, String key) {
        if (disp == Displays.PSD && key.equals("countdown") || disp == Displays.CUES && key.equals("countdown")) {
            return e.psdCountdown; // the Setup item and the two menus are one switch
        }
        if (disp == Displays.SHEET && key.equals("reflabels")) {
            return e.refLabels;
        }
        return cfg(disp, key) != 0;
    }

    /** The rows of a display's configuration submenu: {kind, key, text, on}. */
    public List<String[]> cfgRows(int disp) {
        List<String[]> r = new ArrayList<>();
        if (disp == Displays.INUSE) {
            int cur = cfg(disp, "list");
            r.add(new String[] {"radio", "cfg:" + disp + ":list=0", "All cue lists", cur == 0 ? "1" : "0"});
            for (int l : e.lists.keySet()) {
                if (r.size() < 9) {
                    r.add(new String[] {"radio", "cfg:" + disp + ":list=" + l, "Cue list " + l, cur == l ? "1" : "0"});
                }
            }
            return r;
        }
        for (String row : CFG.getOrDefault(disp, new String[0])) {
            String[] p = row.split("\\|");
            if (p[0].equals("check")) {
                r.add(new String[] {"check", "cfg:" + disp + ":" + p[1], p[2], cfgOn(disp, p[1]) ? "1" : "0"});
            } else {
                r.add(new String[] {"radio", "cfg:" + disp + ":" + p[1] + "=" + p[2], p[3], cfg(disp, p[1]) == Integer.parseInt(p[2]) ? "1" : "0"});
            }
        }
        return r;
    }

    /** A tap in a configuration submenu (key "cfg:disp:key" or "cfg:disp:group=value"). */
    public void cfgPick(String k) {
        String[] a = k.split(":", 3);
        int disp = Integer.parseInt(a[1]);
        if (a[2].contains("=")) {
            String[] g = a[2].split("=");
            cfgVal.put(disp + "." + g[0], Integer.parseInt(g[1]));
            return;
        }
        if (a[2].equals("countdown") && (disp == Displays.PSD || disp == Displays.CUES)) {
            e.psdCountdown = !e.psdCountdown;
        } else if (a[2].equals("reflabels") && disp == Displays.SHEET) {
            e.refLabels = !e.refLabels;
        } else {
            cfgVal.put(disp + "." + a[2], cfg(disp, a[2]) != 0 ? 0 : 1);
        }
    }

    /** Channels In Use with a cue list chosen in its configuration menu: only the channels that list's cues use. */
    public boolean inUseShown(int ch) {
        int l = cfg(Displays.INUSE, "list");
        if (l == 0) {
            return true;
        }
        TreeMap<Integer, Cue> cs = e.lists.get(l);
        if (cs == null) {
            return false;
        }
        for (Cue c : cs.values()) {
            if (c.expl[ch]) {
                return true;
            }
        }
        return false;
    }

    /** The Magic Sheet is locked: it cannot be zoomed or panned. */
    public boolean sheetLocked() {
        return cfg(Displays.SHEET, "lock") != 0;
    }


    // ---- CSV and USITT ASCII import / export (Eos p.404-407) ----

    /** Where the exports go and the imports are read from; null: {@code config/stagedesk/exports} of the game. */
    public static volatile java.nio.file.Path exportDirOverride;
    /** ASCII export options (Eos {Hexadecimal Levels}, {Mixed Case}, {Manufctr Data}, Standard Delimiter). */
    public boolean asciiHex = true, asciiMixed = true, asciiManuf = true, asciiStdDelim = true;

    public static java.nio.file.Path exportDir() {
        if (exportDirOverride != null) {
            return exportDirOverride;
        }
        try {
            return dev.architectury.platform.Platform.getConfigFolder().resolve("stagedesk").resolve("exports");
        } catch (Throwable t) {
            return java.nio.file.Path.of("config", "stagedesk", "exports");
        }
    }

    private static String csv(String v) {
        return v.contains(",") || v.contains("\"") || v.contains("\n") ? "\"" + v.replace("\"", "\"\"") + "\"" : v;
    }

    /** One CSV line split into its fields (quotes and doubled quotes as Excel writes them). */
    static List<String> csvFields(String line) {
        List<String> r = new ArrayList<>();
        StringBuilder b = new StringBuilder();
        boolean q = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (q) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    b.append('"');
                    i++;
                } else if (c == '"') {
                    q = false;
                } else {
                    b.append(c);
                }
            } else if (c == '"') {
                q = true;
            } else if (c == ',') {
                r.add(b.toString());
                b.setLength(0);
            } else {
                b.append(c);
            }
        }
        r.add(b.toString());
        return r;
    }

    /** The patch as CSV: Channel, Address (universe/address), Type, Label, Part. A channel is listed when it is patched or labelled. */
    public String patchCsv() {
        StringBuilder sb = new StringBuilder("Channel,Address,Type,Label\n");
        for (int ch = 0; ch < CH; ch++) {
            String lb = e.chanLabel(ch);
            if (e.patch[ch] <= 0 && lb.isEmpty()) {
                continue;
            }
            sb.append(ch + 1).append(',').append(e.patch[ch] > 0 ? DeskEngine.addrStr(e.patch[ch]) : "").append(',')
                    .append(csv(e.fixture(ch).name())).append(',').append(csv(lb)).append('\n');
        }
        return sb.toString();
    }

    /** Reads a patch CSV (as {@link #patchCsv} writes it; the header row is optional). Returns the number of channels set; problems are
     * listed in {@code errors}. Nothing is changed for a row with a bad channel, address or type. */
    public int importPatchCsv(String text, List<String> errors) {
        int n = 0, row = 0;
        for (String line : text.split("\\r?\\n")) {
            row++;
            if (line.isBlank()) {
                continue;
            }
            List<String> f = csvFields(line);
            String c0 = f.get(0).trim();
            if (row == 1 && !c0.isEmpty() && !Character.isDigit(c0.charAt(0))) {
                continue; // the header
            }
            try {
                int ch = Integer.parseInt(c0) - 1;
                if (ch < 0 || ch >= CH) {
                    throw new IllegalArgumentException("channel " + c0 + " is out of range");
                }
                int abs = 0;
                String a = f.size() > 1 ? f.get(1).trim() : "";
                if (!a.isEmpty()) {
                    if (a.contains("/")) {
                        String[] p = a.split("/");
                        abs = DeskEngine.absAddr(Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim()));
                    } else {
                        abs = Integer.parseInt(a);
                    }
                    if (abs < 1 || abs > DeskEngine.UNIVERSES * 512) {
                        throw new IllegalArgumentException("address " + a + " is out of range");
                    }
                }
                int type = e.type[ch];
                String tn = f.size() > 2 ? f.get(2).trim() : "";
                if (!tn.isEmpty()) {
                    type = -1;
                    for (int i = 0; i < DeskEngine.LIBRARY.size(); i++) {
                        var ft = DeskEngine.LIBRARY.get(i);
                        if (ft.name().equalsIgnoreCase(tn) || tn.equalsIgnoreCase(ft.fixtureId())) {
                            type = i;
                            break;
                        }
                    }
                    if (type < 0) {
                        throw new IllegalArgumentException("no fixture type " + tn);
                    }
                }
                e.type[ch] = type;
                e.patch[ch] = abs;
                if (f.size() > 3 && !f.get(3).isBlank()) {
                    e.labels.put("CHAN " + (ch + 1), f.get(3).trim());
                }
                n++;
            } catch (IllegalArgumentException x) {
                errors.add("Line " + row + ": " + x.getMessage());
            }
        }
        return n;
    }

    /** The cues of every list as CSV (the Cue List Index: list, cue, label, times, flags). */
    public String cuesCsv() {
        StringBuilder sb = new StringBuilder("List,Cue,Label,Up,Down,Delay,Follow,Hang,Scene,Notes,Moves\n");
        for (var lst : e.lists.entrySet()) {
            for (var en : lst.getValue().entrySet()) {
                Cue c = en.getValue();
                int mv = 0;
                for (boolean b : c.expl) {
                    mv += b ? 1 : 0;
                }
                sb.append(lst.getKey()).append(',').append(DeskEngine.cueName(en.getKey())).append(',').append(csv(c.label)).append(',').append(c.up / 10.0)
                        .append(',').append(c.down / 10.0).append(',').append(c.delay / 10.0).append(',').append(c.follow >= 0 ? Double.toString(c.follow / 10.0) : "")
                        .append(',').append(c.hang >= 0 ? Double.toString(c.hang / 10.0) : "").append(',').append(csv(c.scene)).append(',').append(csv(c.note))
                        .append(',').append(mv).append('\n');
            }
        }
        return sb.toString();
    }

    private String kw(String w) {
        return asciiMixed ? w : w.toUpperCase(java.util.Locale.ROOT);
    }

    private String time(int tenths) {
        return tenths % 10 == 0 ? Integer.toString(tenths / 10) : Double.toString(tenths / 10.0);
    }

    /**
     * The cues of every list as USITT ASCII 3.0 (Eos export, p.405): {@code Cue}, {@code Up}, {@code Down}, {@code Wait} and the cue's
     * tracking channel levels on {@code Chan} lines (hex 00-FF or decimal 0-100); with manufacturer data also the non-intensity values
     * ({@code $$Param}), labels, {@code $$Text}, follow and hang times. Only a cue's own moves are written (the file tracks).
     */
    public String asciiCues() {
        String d = asciiStdDelim ? " " : ",";
        StringBuilder sb = new StringBuilder();
        sb.append(kw("Ident")).append(" 3:0\n").append(kw("Manufacturer")).append(" ETC\n").append(kw("Console")).append(" StageDesk\n");
        sb.append("$$").append(kw("Levels")).append(' ').append(asciiHex ? "Hex" : "Decimal").append('\n');
        sb.append(kw("Clear")).append(' ').append(kw("Cues")).append('\n');
        for (var lst : e.lists.entrySet()) {
            sb.append("$").append(kw("CueList")).append(' ').append(lst.getKey()).append('\n');
            for (var en : lst.getValue().entrySet()) {
                Cue c = en.getValue();
                sb.append(kw("Cue")).append(' ').append(DeskEngine.cueName(en.getKey())).append('\n');
                sb.append(kw("Down")).append(' ').append(time(c.down)).append('\n');
                sb.append(kw("Up")).append(' ').append(time(c.up)).append('\n');
                sb.append(kw("Wait")).append(' ').append(time(c.delay)).append('\n');
                if (!c.label.isEmpty()) {
                    sb.append("$$").append(kw("Text")).append(' ').append(c.label).append('\n');
                }
                if (asciiManuf) {
                    if (c.follow >= 0) {
                        sb.append("$$").append(kw("Follow")).append(' ').append(time(c.follow)).append('\n');
                    }
                    if (c.hang >= 0) {
                        sb.append("$$").append(kw("Hang")).append(' ').append(time(c.hang)).append('\n');
                    }
                    if (!c.note.isEmpty()) {
                        sb.append("$$").append(kw("Note")).append(' ').append(c.note).append('\n');
                    }
                }
                StringBuilder line = new StringBuilder();
                for (int ch = 0; ch < CH; ch++) {
                    if (!c.expl[ch]) {
                        continue;
                    }
                    if (line.length() > 60) {
                        sb.append(kw("Chan")).append(' ').append(line).append('\n');
                        line.setLength(0);
                    }
                    int lv = c.levels[ch];
                    line.append(line.length() > 0 ? d : "").append(ch + 1).append('@').append(asciiHex ? String.format("%02X", Math.round(lv * 2.55F)) : Integer.toString(lv));
                }
                if (line.length() > 0) {
                    sb.append(kw("Chan")).append(' ').append(line).append('\n');
                }
                if (asciiManuf) {
                    for (int ch = 0; ch < CH; ch++) {
                        for (int q = 0; q < NP; q++) {
                            if (c.explP[ch * NP + q]) {
                                sb.append("$$").append(kw("Param")).append(' ').append(ch + 1).append(' ').append(DeskEngine.PARAMS[q].replace(' ', '_')).append(' ')
                                        .append(c.params[ch * NP + q]).append('\n');
                            }
                        }
                    }
                }
            }
        }
        sb.append(kw("EndData")).append('\n');
        return sb.toString();
    }

    /** Reads USITT ASCII as {@link #asciiCues} writes it (hex or decimal levels, any case, space / comma / slash / semicolon / at
     * delimiters). Cues are added to their lists (an existing cue is replaced). Returns the number of cues read. */
    public int importAscii(String text, List<String> errors) {
        int n = 0, row = 0, list = 1;
        boolean hex = true;
        Cue c = null;
        TreeMap<Integer, Cue> target = null;
        for (String raw : text.split("\\r?\\n")) {
            row++;
            String line = raw.strip();
            if (line.isEmpty()) {
                continue;
            }
            String[] w = line.split("[\\s]+", 2);
            String k = w[0].toUpperCase(java.util.Locale.ROOT), rest = w.length > 1 ? w[1].strip() : "";
            try {
                switch (k) {
                    case "$$LEVELS" -> hex = !rest.equalsIgnoreCase("Decimal");
                    case "$CUELIST" -> {
                        list = Integer.parseInt(rest.trim());
                        target = e.lists.computeIfAbsent(list, x -> new TreeMap<>());
                        c = null;
                    }
                    case "CUE" -> {
                        if (target == null) {
                            target = e.lists.computeIfAbsent(list, x -> new TreeMap<>());
                        }
                        int key = (int) Math.round(Double.parseDouble(rest.trim()) * 1000);
                        c = new Cue();
                        c.up = 0;
                        c.down = 0;
                        target.put(key, c);
                        if (list == e.list) {
                            e.cues = e.lists.get(list);
                        }
                        n++;
                    }
                    case "DOWN" -> need(c).down = (int) Math.round(Double.parseDouble(rest.split("[\\s,/;]+")[0]) * 10);
                    case "UP" -> need(c).up = (int) Math.round(Double.parseDouble(rest.split("[\\s,/;]+")[0]) * 10);
                    case "WAIT" -> need(c).delay = (int) Math.round(Double.parseDouble(rest.split("[\\s,/;]+")[0]) * 10);
                    case "$$TEXT" -> need(c).label = rest;
                    case "$$FOLLOW" -> need(c).follow = (int) Math.round(Double.parseDouble(rest) * 10);
                    case "$$HANG" -> need(c).hang = (int) Math.round(Double.parseDouble(rest) * 10);
                    case "$$NOTE" -> need(c).note = rest;
                    case "CHAN" -> {
                        Cue cc = need(c);
                        for (String tok : rest.split("[\\s,;/<=>]+")) {
                            if (tok.isEmpty()) {
                                continue;
                            }
                            String[] p = tok.split("@");
                            if (p.length != 2) {
                                throw new IllegalArgumentException("bad channel level " + tok);
                            }
                            int ch = Integer.parseInt(p[0]) - 1;
                            if (ch < 0 || ch >= CH) {
                                throw new IllegalArgumentException("channel " + p[0] + " is out of range");
                            }
                            int lv = hex ? (int) Math.round(Integer.parseInt(p[1], 16) / 2.55) : Integer.parseInt(p[1]);
                            cc.levels[ch] = (byte) Math.max(0, Math.min(100, lv));
                            cc.expl[ch] = true;
                        }
                    }
                    case "$$PARAM" -> {
                        String[] p = rest.split("\\s+");
                        int ch = Integer.parseInt(p[0]) - 1, q = -1;
                        for (int i = 0; i < NP; i++) {
                            if (DeskEngine.PARAMS[i].replace(' ', '_').equalsIgnoreCase(p[1])) {
                                q = i;
                            }
                        }
                        if (q < 0 || ch < 0 || ch >= CH) {
                            throw new IllegalArgumentException("bad parameter line");
                        }
                        Cue cc = need(c);
                        cc.params[ch * NP + q] = (byte) Math.max(0, Math.min(100, Integer.parseInt(p[2])));
                        cc.explP[ch * NP + q] = true;
                    }
                    default -> { } // IDENT, MANUFACTURER, CONSOLE, CLEAR, ENDDATA, other $$ lines: nothing to read
                }
            } catch (RuntimeException x) {
                errors.add("Line " + row + ": " + x.getMessage());
            }
        }
        return n;
    }

    private static Cue need(Cue c) {
        if (c == null) {
            throw new IllegalArgumentException("data before any Cue line");
        }
        return c;
    }

    /** The file browser's Export and Import rows: writes or reads {@code <show>-patch.csv}, {@code <show>-cues.csv}, {@code <show>.asc}. */
    public void xfer(String what, String show) {
        String base = (show == null || show.isBlank() ? "show" : show.replaceAll("[^A-Za-z0-9._ -]", "_"));
        java.nio.file.Path dir = exportDir();
        try {
            switch (what) {
                case "xp_patch" -> write(dir.resolve(base + "-patch.csv"), patchCsv(), "Exported the patch");
                case "xc_csv" -> write(dir.resolve(base + "-cues.csv"), cuesCsv(), "Exported the cues");
                case "xc_asc" -> write(dir.resolve(base + ".asc"), asciiCues(), "Exported USITT ASCII");
                case "ip_patch", "ic_asc" -> {
                    java.nio.file.Path f = dir.resolve(what.equals("ip_patch") ? base + "-patch.csv" : base + ".asc");
                    if (!java.nio.file.Files.isRegularFile(f)) {
                        e.message = "Error: no file " + f;
                        return;
                    }
                    String text = java.nio.file.Files.readString(f, java.nio.charset.StandardCharsets.UTF_8);
                    List<String> errs = new ArrayList<>();
                    int n = what.equals("ip_patch") ? importPatchCsv(text, errs) : importAscii(text, errs);
                    e.message = (what.equals("ip_patch") ? "Imported " + n + " channels from " : "Imported " + n + " cues from ") + f.getFileName()
                            + (errs.isEmpty() ? "" : " (" + errs.size() + " problems: " + errs.get(0) + ")");
                }
                default -> { }
            }
        } catch (java.io.IOException x) {
            e.message = "Error: " + x.getMessage();
        }
    }

    private void write(java.nio.file.Path f, String text, String what) throws java.io.IOException {
        java.nio.file.Files.createDirectories(f.getParent());
        java.nio.file.Files.writeString(f, text, java.nio.charset.StandardCharsets.UTF_8);
        e.message = what + ": " + f;
    }


    // ---- Blind Spreadsheet (Eos p.334): targets down, channels and parameters across ----

    public static final double SHEET_X0 = 4.2, SHEET_CW = 2.1;

    /** The keys of the targets the spreadsheet lists: the cues of the Blind list, the palettes or presets of the Blind kind, the
     * submasters that hold anything. */
    public List<Integer> sheetKeys() {
        List<Integer> r = new ArrayList<>();
        if (DeskEngine.palKind(e.blindKind) >= 0) {
            r.addAll(e.palettes.get(e.blindKind).keySet());
        } else if (e.blindKind.equals("SUB")) {
            for (int s = 0; s < DeskEngine.SUBS; s++) {
                boolean any = false;
                for (int ch = 0; ch < CH && !any; ch++) {
                    any = e.subContent[s][ch] != 0;
                }
                if (any) {
                    r.add(s);
                }
            }
        } else {
            r.addAll(e.blindCues().keySet());
        }
        return r;
    }

    /** The name of a spreadsheet row. */
    public String sheetName(int key) {
        if (DeskEngine.palKind(e.blindKind) >= 0) {
            return DeskEngine.tname(key);
        }
        return e.blindKind.equals("SUB") ? "Sub " + (key + 1) : e.blindCueLabelOf(key);
    }

    /** The columns, as {channel, parameter} (parameter {@link DeskEngine#INT} for the intensity): each channel of the Flexi view, its
     * intensity, then the parameters its fixture has that are not hidden (with [Data] and a parameter or category button, or all
     * but the intensity with [Shift] [Format]). */
    public List<int[]> sheetCols() {
        List<int[]> r = new ArrayList<>();
        for (int ch : e.flexiChans()) {
            r.add(new int[] {ch, DeskEngine.INT});
            if (sheetIntOnly) {
                continue;
            }
            for (int q = 0; q < NP; q++) {
                if (e.fixture(ch).has(q) && !hidden(q) && (e.collapsedCats & (1 << DeskEngine.categoryOf(q))) == 0) {
                    r.add(new int[] {ch, q});
                }
            }
        }
        return r;
    }

    /** What a spreadsheet cell holds in the target {@code key} of the Blind kind (a cue: what tracks into it), -1 none. */
    public int sheetValue(int key, int ch, int q) {
        int was = e.blindKey;
        e.blindKey = key;
        try {
            return e.blindValue(ch, q);
        } finally {
            e.blindKey = was;
        }
    }

    /** Whether the target itself holds the cell (a move in a cue, data in a palette), not just tracking it. */
    public boolean sheetOwn(int key, int ch, int q) {
        int was = e.blindKey;
        e.blindKey = key;
        try {
            return e.blindHas(ch, q);
        } finally {
            e.blindKey = was;
        }
    }

    /** Sets (v >= 0) or removes (v < 0) a cell of any target: changes in the spreadsheet are immediate, nothing is recorded. */
    public boolean sheetSet(int key, int ch, int q, int v) {
        int was = e.blindKey;
        e.blindKey = key;
        try {
            e.blindSet(ch, q, v);
            return true;
        } catch (IllegalArgumentException x) {
            return false;
        } finally {
            e.blindKey = was;
        }
    }

    /** The first column shown for a scroll position (five columns a step). */
    public int sheetFirst(int scroll) {
        return Math.max(0, Math.min(scroll * 5, sheetCols().size() - 1));
    }

    /** A tap on the spreadsheet: row {@code row} becomes the Blind target and the column's channel is selected. */
    public void sheetPick(int row, double x, int firstCol) {
        List<Integer> keys = sheetKeys();
        if (row < 0 || row >= keys.size()) {
            return;
        }
        e.blindKey = keys.get(row);
        List<int[]> cols = sheetCols();
        int c = firstCol + (int) Math.floor((x - SHEET_X0) / SHEET_CW);
        if (x >= SHEET_X0 && c >= 0 && c < cols.size()) {
            e.selection = new int[] {cols.get(c)[0]};
            e.message = "Blind: " + e.blindTitle() + "  Chan " + (cols.get(c)[0] + 1) + " " + (cols.get(c)[1] == DeskEngine.INT ? "Intensity" : DeskEngine.PARAMS[cols.get(c)[1]]);
        } else {
            e.message = "Blind: " + e.blindTitle();
        }
    }

    /** Keys of this batch that act before the normal handling. */
    boolean key(String k) {
        if (k.equals("SHEETINT")) {
            sheetIntOnly = !sheetIntOnly;
            e.message = sheetIntOnly ? "Blind Spreadsheet: intensity only" : "Blind Spreadsheet: intensity and parameters";
            return true;
        }
        return false;
    }


    // ---- Playback filters and Exclude flags (Eos p.370, p.581-582, p.677) ----

    /** More cue list properties (bits of listProps, after {@link Gap3#L_PHANTOM} 32 and {@link Gap3#L_OOS} 64): Exclude From Record,
     * Grandmaster, Inhibitive Sub and Solo. */
    public static final int L_XREC = 128, L_XGM = 256, L_XINH = 512, L_XSOLO = 1024;
    public static final String[] X_NAMES = {"Exclude From Record", "Exclude From Grandmaster", "Exclude From Inhibitive Sub", "Exclude From Solo"};
    public static final int[] X_BITS = {L_XREC, L_XGM, L_XINH, L_XSOLO};

    /** Channel filters ({@code {Chan Filter}}) and parameter filters ({@code {Param Filter}}, a bitOf mask with bit 0 the intensity): only
     * the channels and parameters named are played back by the cue list or submaster; nothing is filtered when unset. */
    private final TreeMap<Integer, java.util.BitSet> listChan = new TreeMap<>(), subChan = new TreeMap<>();
    private final TreeMap<Integer, Integer> listParam = new TreeMap<>(), subParam = new TreeMap<>();
    private boolean anyExcl;

    public void refreshExcl() {
        anyExcl = false;
        for (int f : e.listProps.values()) {
            anyExcl |= (f & (L_XREC | L_XGM | L_XINH | L_XSOLO)) != 0;
        }
    }

    private static int bit(int q) {
        return q == DeskEngine.INT ? 1 : 1 << (q + 1);
    }

    /** Whether the cue list plays the channel's data. */
    public boolean listPlays(int list, int ch) {
        java.util.BitSet b = listChan.get(list);
        return b == null || b.get(ch);
    }

    /** Whether the cue list plays this parameter ({@link DeskEngine#INT} the intensity). */
    public boolean listParamOk(int list, int q) {
        Integer m = listParam.get(list);
        return m == null || (m & bit(q)) != 0;
    }

    public boolean subOk(int s, int ch, int q) {
        if (subChan.isEmpty() && subParam.isEmpty()) {
            return true;
        }
        java.util.BitSet b = subChan.get(s);
        Integer m = subParam.get(s);
        return (b == null || b.get(ch)) && (m == null || (m & bit(q)) != 0);
    }

    public boolean hasFilter(boolean sub, int n) {
        return sub ? subChan.containsKey(n) || subParam.containsKey(n) : listChan.containsKey(n) || listParam.containsKey(n);
    }

    public String filterText(boolean sub, int n) {
        java.util.BitSet b = (sub ? subChan : listChan).get(n);
        Integer m = (sub ? subParam : listParam).get(n);
        String c = b == null ? "none" : b.cardinality() + " ch";
        String p = "none";
        if (m != null) {
            int keep = e.recFilter;
            e.recFilter = m;
            p = e.filterText();
            e.recFilter = keep;
        }
        return "Chan Filter: " + c + "   Param Filter: " + p;
    }

    /** {@code {Chan Filter}}: the channels (an empty list clears the filter). */
    public void setChanFilter(boolean sub, int n, int[] chans) {
        var m = sub ? subChan : listChan;
        if (chans.length == 0) {
            m.remove(n);
            e.message = (sub ? "Sub " + (n + 1) : "Cue List " + n) + ": channel filter cleared";
            return;
        }
        java.util.BitSet b = new java.util.BitSet(CH);
        for (int ch : chans) {
            b.set(ch);
        }
        m.put(n, b);
        e.message = (sub ? "Sub " + (n + 1) : "Cue List " + n) + ": only " + chans.length + " channels play back";
    }

    /** {@code {Param Filter}}: the parameters as a record filter mask ({@code Filter} keys); 0 clears the filter. */
    public void setParamFilter(boolean sub, int n, int mask) {
        var m = sub ? subParam : listParam;
        if (mask == 0) {
            m.remove(n);
            e.message = (sub ? "Sub " + (n + 1) : "Cue List " + n) + ": parameter filter cleared";
            return;
        }
        m.put(n, mask);
        e.message = (sub ? "Sub " + (n + 1) : "Cue List " + n) + ": parameter filter " + filterText(sub, n).replaceAll(".*Param Filter: ", "");
    }

    /** A tap on Chan Filter in the About of a cue list / sub: the selection becomes the filter; with no selection, or the same one again,
     * the filter is cleared. */
    public void tapChanFilter(boolean sub, int n) {
        java.util.BitSet b = (sub ? subChan : listChan).get(n);
        boolean same = b != null && b.cardinality() == e.selection.length && java.util.Arrays.stream(e.selection).allMatch(b::get);
        setChanFilter(sub, n, same ? new int[0] : e.selection);
    }

    public void tapParamFilter(boolean sub, int n) {
        Integer m = (sub ? subParam : listParam).get(n);
        setParamFilter(sub, n, m != null && m == e.recFilter ? 0 : e.recFilter);
    }

    public void toggleExcl(int list, int bit) {
        e.toggleListProp(list, bit);
        refreshExcl();
        int i = java.util.Arrays.stream(X_BITS).boxed().toList().indexOf(bit);
        e.message = "Cue List " + list + ": " + (i >= 0 ? X_NAMES[i] : "") + (e.listProp(list, bit) ? " on" : " off");
    }

    /** The list a channel's output comes from (the one that owns it, else the master's list), -1 when manual data, a sub or nothing holds it. */
    private int sourceList(int ch) {
        if (e.prog[ch] >= 0) {
            return -1;
        }
        Playback o = e.ownerPb(ch);
        return o != null ? o.list : e.list;
    }

    /** Whether the channel's playing list carries an Exclude flag ({@link #L_XGM} ...). */
    public boolean listExcl(int ch, int bit) {
        if (!anyExcl) {
            return false;
        }
        int l = sourceList(ch);
        return l >= 0 && e.listProp(l, bit);
    }

    /** Exclude From Record: the channel's output comes from such a list and no manual data is on it, so a Record leaves it out. */
    public boolean recExcluded(int ch) {
        if (!anyExcl || !listExcl(ch, L_XREC)) {
            return false;
        }
        for (int q = 0; q < NP; q++) {
            if (e.progP[ch][q] >= 0) {
                return false;
            }
        }
        return true;
    }

    /** The fader ribbon's "C" (channel filter) and "F" (parameter filter) for a sub or fader. */
    public String ribbon(boolean sub, int n) {
        return (sub ? subChan : listChan).containsKey(n) ? (sub ? subParam : listParam).containsKey(n) ? " CF" : " C" : (sub ? subParam : listParam).containsKey(n) ? " F" : "";
    }


    // ---- Priority marks and the Create Mark Cue prompt (Eos p.605-606) ----

    /** Cue {@code key} flagged as a mark cue with a priority: 0 normal, 1 high, 2 low ({@code {High Priority}}, {@code {Low Priority}}). */
    public void setMarkPriority(Cue c, int pri) {
        c.mark = true;
        c.markPri = pri;
    }

    /**
     * The cue a channel marks in when it was not told: of the cues in the dark run before the source cue that carry a mark flag, a high
     * priority one first, then a normal one, then a low one (the nearest of its kind). -1 when none is flagged with a priority, so the
     * plain mark keeps working as before.
     */
    public int pickMark(TreeMap<Integer, Cue> cs, int src, int ch) {
        boolean anyPri = false;
        int best = -1, bestRank = 9;
        Integer k = cs.lowerKey(src);
        while (k != null && e.trackedLevel(cs, k, ch) <= 0) {
            Cue c = cs.get(k);
            if (c.mark || c.markPri != 0) {
                anyPri |= c.markPri != 0;
                int rank = c.markPri == 1 ? 0 : c.markPri == 0 ? 1 : 2;
                if (rank < bestRank) {
                    best = k;
                    bestRank = rank; // walking back, the first of a rank is the nearest
                }
            }
            k = cs.lowerKey(k);
        }
        return anyPri ? best : -1;
    }

    /** The mark flag text of a cue: "M" for a plain mark flag, "mh" / "Mh" high priority, "ml" / "Ml" low (capital while a channel
     * marks in it). */
    public String markFlag(Cue c) {
        if (!c.mark && c.markPri == 0) {
            return "";
        }
        if (c.markPri == 0) {
            return "M";
        }
        boolean used = false;
        Integer key = null;
        for (var en : e.viewCues().entrySet()) {
            if (en.getValue() == c) {
                key = en.getKey();
            }
        }
        if (key != null) {
            for (Cue o : e.viewCues().values()) {
                for (int ch = 0; ch < CH && !used; ch++) {
                    used = o.markCue[ch] == key;
                }
            }
        }
        return (used ? "M" : "m") + (c.markPri == 1 ? "h" : "l");
    }

    /** Mark to a cue that does not exist yet: asks "Create Mark Cue?" once; true when the command has to wait for the second Enter. */
    boolean markNeedsCue(TreeMap<Integer, Cue> cs, int to) {
        if (to < 0 || cs.containsKey(to) || e.confirmed) {
            return false;
        }
        e.confirmLine = new ArrayList<>(e.lastLine);
        e.message = "Create Mark Cue? [Enter] to confirm";
        return true;
    }

    /** The empty cue a mark was asked for (it tracks, and carries the mark flag). */
    void createMarkCue(TreeMap<Integer, Cue> cs, int to) {
        if (cs.containsKey(to)) {
            return;
        }
        Cue c = new Cue();
        c.up = e.cueTime;
        c.down = e.downTime;
        c.mark = true;
        cs.put(to, c);
    }

    String[][] softPages() {
        List<String> tk = e.tokens;
        if (tk.size() >= 3 && tk.get(0).equals("CUE") && tk.get(tk.size() - 1).equals("MARK") && !tk.contains("REC") && !tk.contains("COPY")) {
            return new String[][] {{"MARKHI", "MARKLO"}};
        }
        return null;
    }

    // ---- save / load ----

    void save(CompoundTag tag) {
        tag.putLong("g4hidden", hiddenParams);
        tag.putBoolean("g4sheetInt", sheetIntOnly);
        CompoundTag cv = new CompoundTag();
        cfgVal.forEach(cv::putInt);
        tag.put("g4cfg", cv);
        for (var en : new Object[][] {{"g4lc", listChan}, {"g4sc", subChan}}) {
            CompoundTag t = new CompoundTag();
            @SuppressWarnings("unchecked")
            TreeMap<Integer, java.util.BitSet> m = (TreeMap<Integer, java.util.BitSet>) en[1];
            m.forEach((k, b) -> t.putIntArray(Integer.toString(k), b.stream().toArray()));
            tag.put((String) en[0], t);
        }
        for (var en : new Object[][] {{"g4lp", listParam}, {"g4sp", subParam}}) {
            CompoundTag t = new CompoundTag();
            @SuppressWarnings("unchecked")
            TreeMap<Integer, Integer> m = (TreeMap<Integer, Integer>) en[1];
            m.forEach((k, v) -> t.putInt(Integer.toString(k), v));
            tag.put((String) en[0], t);
        }
    }

    void load(CompoundTag tag) {
        hiddenParams = tag.getLong("g4hidden");
        sheetIntOnly = tag.getBoolean("g4sheetInt");
        cfgVal.clear();
        CompoundTag cv = tag.getCompound("g4cfg");
        for (String k : cv.getAllKeys()) {
            cfgVal.put(k, cv.getInt(k));
        }
        listChan.clear();
        subChan.clear();
        listParam.clear();
        subParam.clear();
        for (var en : new Object[][] {{"g4lc", listChan}, {"g4sc", subChan}}) {
            CompoundTag t = tag.getCompound((String) en[0]);
            @SuppressWarnings("unchecked")
            TreeMap<Integer, java.util.BitSet> m = (TreeMap<Integer, java.util.BitSet>) en[1];
            for (String k : t.getAllKeys()) {
                java.util.BitSet b = new java.util.BitSet(CH);
                for (int c : t.getIntArray(k)) {
                    b.set(c);
                }
                m.put(Integer.parseInt(k), b);
            }
        }
        for (var en : new Object[][] {{"g4lp", listParam}, {"g4sp", subParam}}) {
            CompoundTag t = tag.getCompound((String) en[0]);
            @SuppressWarnings("unchecked")
            TreeMap<Integer, Integer> m = (TreeMap<Integer, Integer>) en[1];
            for (String k : t.getAllKeys()) {
                m.put(Integer.parseInt(k), t.getInt(k));
            }
        }
        refreshExcl();
    }

    void reset() {
        hiddenParams = 0;
        sheetIntOnly = false;
    }
}
