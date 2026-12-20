package dev.tonyd365.stagedesk.desk;

import java.util.ArrayList;
import java.util.List;

/**
 * Where everything on the SD-1 is, in model units (1/16 block) of the front-left block's frame:
 * {@code u} to the operator's right (0-96), {@code depth} away from the front edge (0-32),
 * {@code h} up. The deck (h = {@link #DECK}) spans both rows: left, 40 faders in two rows, each row
 * four groups of five, one button under each fader; centre, the master fader pair with Stop/Back
 * and Go below it; right, two key clusters under the name plate, then a small cluster above the
 * recessed level wheel. Two monitors on stands stand behind the deck, leaning back slightly; on
 * them a point is (u, s), s measured up the glass.
 */
public final class DeskLayout {

    private DeskLayout() {
    }

    public static final int COLS = 6;
    /** The deck is drawn and hit-tested in its own frame, WIDTH x 32 units; the block grid is {@code BLOCKS} wide, so the deck is scaled up
     * by DSCALE (width and depth, not height) to fill the footprint as wide as the monitors. */
    public static final double WIDTH = COLS * 16;
    public static final int BLOCKS = COLS + 2;
    public static final double DSCALE = BLOCKS * 16 / WIDTH, REAL_W = BLOCKS * 16;
    /** The monitors stand this far behind where they did on the unscaled deck (one more row of blocks of deck depth). */
    public static final double MON_D = 16;
    public static final double DECK = 5;
    /** The deck's usable plate, between the front palm rest and the back edge. */
    public static final double PLATE_D0 = 3.2, PLATE_D1 = 24;

    // ---- faders: 1-20 on the back row, 21-40 on the front row; four groups of five per row ----
    public static final int PER_ROW = 20;
    private static final double[] GROUP_U = {2.7, 15.3, 27.9, 40.4};

    public static double faderU(int i) {
        int j = i % PER_ROW;
        return GROUP_U[j / 5] + (j % 5) * 2.15 + 0.9;
    }

    private static boolean back(int i) {
        return i < PER_ROW;
    }

    /** Fader track (depth), the select button above the bump button (with its LED), all under the track. */
    public static double trackD0(int i) {
        return back(i) ? 25.6 : 12.2;
    }

    public static final double TRACK_LEN = 5.0, BTN_W = 0.85;

    public static double selD0(int i) {
        return back(i) ? 23.3 : 9.9;
    }

    public static double bumpD0(int i) {
        return back(i) ? 20.6 : 7.2;
    }

    public static final double SEL_LEN = 1.4, BUMP_LEN = 1.8;

    // ---- centre column: paging knob, Master button, fader pair, Stop, Go ----
    public static final double C_U0 = 52.9, C_U1 = 57.6, KNOB_D = 27.7, MASTER_D0 = 23.4, MASTER_D1 = 24.8;
    public static final double A_U = 54.1, B_U = 56.4, MT_D0 = 15.0, MT_D1 = 21.8;
    public static final double STOP_D0 = 11.7, STOP_D1 = 13.2, GO_D0 = 9.6, GO_D1 = 11.1;

    // ---- level wheel in its well (into the palm rest) ----
    public static final double WELL_U0 = 88.2, WELL_U1 = 93.3, WELL_D0 = 4.3, WELL_D1 = 14.4;
    public static final double WH_U0 = 89.4, WH_U1 = 92.1, WH_D0 = 7.4, WH_D1 = 13.6;
    public static final double PALM_D = 6;

    // ---- DMX network dropdown, bottom right on the palm rest; its list opens upward ----
    public static final double NET_U0 = 62, NET_U1 = 84, NET_D0 = 1.2, NET_D1 = 4.6, NET_ROW = 1.8;

    public static double netRowD0(int i) {
        return NET_D1 + 0.3 + i * NET_ROW;
    }

    // ---- keys ----
    public record Key(String key, double u0, double u1, double d0, double d1) {
    }

    /** Every key on the deck (fader buttons and the centre column are separate). */
    public static final List<Key> KEYS = new ArrayList<>();

    /** Key positions are taken from the reference facepanel drawing (pixels), scaled onto the deck. */
    static final double PX = 0.0138, PX_U0 = 62.3, PX_D0 = 26.6;

    private static void key(String id, double x, double y, double w, double h) {
        KEYS.add(new Key(id, PX_U0 + (x - 90) * PX, PX_U0 + (x + w - 90) * PX, PX_D0 - (y + h - 85) * PX, PX_D0 - (y - 85) * PX));
    }

    /** A block of square keys: rows top to bottom, keys left to right, 148 px apart. */
    private static void block(double x, double y, String[][] rows) {
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length; c++) {
                if (rows[r][c] != null) {
                    key(rows[r][c], x + c * 148, y + r * 147, 140, 140);
                }
            }
        }
    }

    /** Keys drawn short, with their name printed on the plate above them. */
    public static final java.util.Set<String> SHORT = java.util.Set.of("TAB", "FLEXI", "TIME2", "FORMAT", "EXPAND", "DATA");

    static {
        // upper band, first row
        block(95, 90, new String[][] {{"DISPLAYS", "PATCH", "MLCTRL"}});
        block(615, 90, new String[][] {{"SK1", "SK2", "SK3"}});
        block(1140, 90, new String[][] {{"SK4", "SK5", "SK6"}});
        block(1660, 90, new String[][] {{"MORESK"}});
        block(1930, 90, new String[][] {{"LIVE", "BLIND", "SCROLLLOCK"}});
        // upper band, two rows
        block(95, 315, new String[][] {{"MACRO", "HELP", "LEARN"}, {"DEL", "PATH", "EFFECT"}});
        block(615, 315, new String[][] {{"QUERY", "COPY", "RECALL"}, {"GOTOCUE", "BLOCK", "ASSERT"}});
        block(1140, 315, new String[][] {{"LABEL", "BLANK", "ABOUT"}, {"UNDO", "HILITE", "FAN"}});
        block(1660, 315, new String[][] {{"PARK"}, {"CAPTURE"}});
        block(1930, 315, new String[][] {{"ESC", "UP", "SELECT"}, {"PGLEFT", "PGDOWN", "PGRIGHT"}});
        // short keys with printed names, above the level wheel
        String[][] shortKeys = {{"TAB", "FLEXI", "TIME2"}, {"FORMAT", "EXPAND", "DATA"}};
        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 3; c++) {
                key(shortKeys[r][c], 1900 + c * 177, 680 + r * 147, 150, 60);
            }
        }
        // lower band
        block(95, 685, new String[][] {
            {"PART", "CUE", "REC"}, {"IP", "FP", "RECONLY"}, {"CP", "BP", "UPDATE"}, {"PRESET", "SUB", "GROUP"}, {"SHIFT", "DELAY", "TIME"}});
        block(615, 685, new String[][] {
            {"PLUS", "THRU", "MINUS"}, {"7", "8", "9"}, {"4", "5", "6"}, {"1", "2", "3"}, {"CLR", "0", "."}});
        block(1140, 685, new String[][] {
            {"SLASH", "MARK", "SNEAK"}, {"REMDIM", "PLUSP", "HOME"}, {"OUT", "MINUSP", "TRACE"}, {"FULL", "LEVEL", "QONLY"}, {"AT", null, null}});
        key("ENTER", 1140 + 148, 685 + 4 * 147, 288, 140);
        block(1660, 685, new String[][] {{"SELLAST"}, {"SELMAN"}, {"SELACT"}, {"LAST"}, {"NEXT"}});
    }

    /** Keys the SD-1 software runs today; the rest say so when pressed. */
    public static final java.util.Set<String> WORKING = withExtra(java.util.Set.of(
        "REC", "CUE", "SUB", "GROUP", "IP", "FP", "CP", "BP", "PRESET", "COPY", "MOVE", "DEL", "TIME", "TIME2", "PATCH", "UNDO",
        "UNIV+", "UNIV-", "REL", "HILITE", "BO", "GM-", "GM+", "PLUS", "THRU", "MINUS", "CLR", "AT", "FULL", "OUT",
        "SNEAK", "MINUSP", "PLUSP", "BKSP", "HOME", "CHAN", "LAST", "NEXT", "ENTER", "GOTOCUE", "GO", "BACK", "DISPLAYS",
        "SK1", "SK2", "SK3", "SK4", "SK5", "SK6", "LIVE", "ABOUT", "ESC", "UP", "PGDOWN", "PGLEFT", "PGRIGHT", "TAB",
        "CATSHUTTER", "SELLAST", "SELMAN", "SELACT", "QUERY", "RECALL", "BLOCK", "ASSERT", "FAN", "PATH", "PART", "LABEL", "REMDIM", "TRACE", "CAPTURE", "SHIFT", "MORESK", "ODD", "EVEN", "REVERSE", "OFFSET", "DATA", "SCENE", "EXECUTE", "LINK", "RATE", "CURVE", "ALLFADE", "ADDRESS", "MAKENULL", "MIRRORIN", "MIRROROUT", "MIRROR", "LEVEL", "MAKEMAN", "MAKEABS", "HELP", "MEDONE", "MEDEL", "PREHEAT", "ABSOLUTE", "LOCKED", "BYTYPE", "INSBEFORE", "INSAFTER", "REORDER", "RANDOM", "REDO", "BLIND", "FORMAT", "PARK", "MACRO", "LEARN", "EFFECT", "STOPFX", "NOTE", "MANUAL", "TIMEDIS", "SCENEEND", "MOVESONLY", "USEMARKS", "COMPLETE", "MINUSLINKS", "GTCMANUAL", "SCENES", "SINGLEPARAM", "MULTIPARAM", "PREVIEW", "PREVIOUS", "PENDING", "COPYDMX", "COPYABS", "COPYLIVE", "NOTESONLY", "SCENEONLY", "CENTER", "REPEAT", "CLUSTER", "RANDCH", "FORWARD", "LEARNALERT", "ALERTTIME", "ABCLEAN", "PARTITION", "LISTSOLO", "LISTPROPS", "LISTEDIT", "REFONLY", "UPDALL", "LASTREF", "CATINT", "CATFOCUS", "CATCOLOR", "CATBEAM", "SEARCH", "ISIN", "ISNTIN", "CANBE", "CANTBE", "OR", "LESS", "GREATER", "ONLYLEV", "ONLYACT", "HTP", "CHCHECK", "CHECK", "FLASHSK", "CHPERGRP", "NUMGRPS", "INTERLEAVE", "JUMP", "SELNSUB", "CUTGO", "CUTBACK", "NOTEKEY", "RECONLY", "UPDATE", "QONLY", "MARK", "DELAY", "SLASH", "FOLLOW", "HANG", "SNAPSHOT", "PROPORTION", "GMEXEMPT", "INVPAN", "INVTILT", "SWAPPT", "LDFLAGS", "UNPATCH", "IBLOCK", "TYPE", "LOOPB", "LOOPE", "WAITK", "BPM", "LOAD", "FADER", "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "."));

    private static java.util.Set<String> withExtra(java.util.Set<String> base) {
        java.util.Set<String> r = new java.util.HashSet<>(base);
        r.addAll(Extra.KEYS.keySet());
        return java.util.Collections.unmodifiableSet(r);
    }

    /** The printed name of a key ("\n" splits a two-line name). */
    public static String keyLabel(String k) {
        return switch (k) {
            case "DISPLAYS" -> "Displays";
            case "PATCH" -> "Address\nPatch";
            case "MLCTRL" -> "ML\nControls";
            case "SK1", "SK2", "SK3", "SK4", "SK5", "SK6" -> "S" + k.charAt(2);
            case "MORESK" -> "More\nSK";
            case "LIVE" -> "Live";
            case "BLIND" -> "Blind";
            case "SCROLLLOCK" -> "Scroll\nLock";
            case "MACRO" -> "Macro";
            case "HELP" -> "Help";
            case "LEARN" -> "Learn";
            case "DEL" -> "Delete";
            case "PATH" -> "Path";
            case "EFFECT" -> "Effect";
            case "QUERY" -> "Query";
            case "COPY" -> "Copy\nTo";
            case "RECALL" -> "Recall\nFrom";
            case "GOTOCUE" -> "Go To\nCue";
            case "BLOCK" -> "Block";
            case "ASSERT" -> "Assert";
            case "LABEL" -> "Label";
            case "BLANK" -> "";
            case "FADER" -> "Fader";
            case "STAGE" -> "Stage";
            case "SYSTEM" -> "System";
            case "LOAD" -> "Load";
            case "SPREAD" -> "Spread";
            case "OFF" -> "Off";
            case "FILTER" -> "Filter";
            case "FREEZE" -> "Freeze";
            case "ABOUT" -> "About";
            case "UNDO" -> "Undo";
            case "HILITE" -> "High";
            case "FAN" -> "Fan";
            case "PARK" -> "Park";
            case "CAPTURE" -> "Capture";
            case "ESC" -> "Escape";
            case "UP" -> "^";
            case "SELECT" -> "Select";
            case "PGLEFT" -> "< Page";
            case "PGDOWN" -> "Page v";
            case "PGRIGHT" -> "Page >";
            case "TAB" -> "Tab";
            case "FLEXI" -> "Flexi";
            case "TIME", "TIME2" -> "Time";
            case "FORMAT" -> "Format";
            case "EXPAND" -> "Expand";
            case "DATA" -> "Data";
            case "PART" -> "Part";
            case "CUE" -> "Cue";
            case "REC" -> "Record";
            case "IP" -> "Intensity\nPalette";
            case "FP" -> "Focus\nPalette";
            case "RECONLY" -> "Record\nOnly";
            case "CP" -> "Color\nPalette";
            case "BP" -> "Beam\nPalette";
            case "UPDATE" -> "Update";
            case "PRESET" -> "Preset";
            case "SUB" -> "Sub";
            case "GROUP" -> "Group";
            case "SHIFT" -> "Shift";
            case "DELAY" -> "Delay";
            case "PLUS" -> "+";
            case "THRU" -> "Thru";
            case "MINUS" -> "-";
            case "CLR" -> "Clear";
            case "SLASH" -> "/";
            case "MARK" -> "Mark";
            case "SNEAK" -> "Sneak";
            case "REMDIM" -> "Rem\nDim";
            case "PLUSP" -> "+%";
            case "HOME" -> "Home";
            case "OUT" -> "Out";
            case "MINUSP" -> "-%";
            case "TRACE" -> "Trace";
            case "FULL" -> "Full";
            case "LEVEL" -> "Level";
            case "QONLY" -> "Q Only\nTrack";
            case "AT" -> "At";
            case "ENTER" -> "Enter";
            case "SELLAST" -> "Select\nLast";
            case "SELMAN" -> "Select\nManual";
            case "SELACT" -> "Select\nActive";
            case "LAST" -> "Last";
            case "NEXT" -> "Next";
            // keys only on the virtual keyboard and softkeys
            case "CHAN" -> "Chan";
            case "MOVE" -> "Move To";
            case "SNAPSHOT" -> "Snapshot";
            case "PROPORTION" -> "Proportion";
            case "TYPE" -> "Type";
            case "LOOPB" -> "Loop\nBegin";
            case "LOOPE" -> "Loop\nEnd";
            case "WAITK" -> "Wait";
            case "BPM" -> "BPM";
            case "GMEXEMPT" -> "GM\nExempt";
            case "INVPAN" -> "Invert\nPan";
            case "INVTILT" -> "Invert\nTilt";
            case "SWAPPT" -> "Swap\nP/T";
            case "LDFLAGS" -> "LD\nFlags";
            case "UNPATCH" -> "Unpatch";
            case "IBLOCK" -> "Intensity\nBlock";
            case "REL" -> "Release";
            case "UNIV+" -> "Univ+";
            case "UNIV-" -> "Univ-";
            case "BKSP" -> "<-";
            case "BO" -> "B.O.";
            case "FOLLOW" -> "Follow";
            case "STOPFX" -> "Stop FX";
            case "INSBEFORE" -> "Insert\nBefore";
            case "INSAFTER" -> "Insert\nAfter";
            case "REORDER" -> "Reorder";
            case "RANDOM" -> "Random";
            case "MAKEMAN" -> "Make\nManual";
            case "LINK" -> "Link/\nLoop";
            case "RATE" -> "Rate";
            case "CURVE" -> "Curve";
            case "ALLFADE" -> "AF/MF";
            case "SCENE" -> "Scene";
            case "EXECUTE" -> "Execute";
            case "NOTE" -> "Note";
            case "MANUAL" -> "Manual";
            case "TIMEDIS" -> "Time\nDisable";
            case "SCENEEND" -> "Scene\nEnd";
            case "MOVESONLY" -> "Moves\nOnly";
            case "USEMARKS" -> "Use\nMarks";
            case "COMPLETE" -> "Complete";
            case "MINUSLINKS" -> "Minus\nLinks";
            case "PREVIEW" -> "Preview";
            case "COPYDMX" -> "DMX";
            case "COPYABS" -> "From\nAbsolute";
            case "COPYLIVE" -> "Live";
            case "NOTESONLY" -> "Notes\nOnly";
            case "SCENEONLY" -> "Scene\nOnly";
            case "CENTER" -> "Center";
            case "REPEAT" -> "Repeat";
            case "CLUSTER" -> "Cluster";
            case "RANDCH" -> "Random\nChannels";
            case "FORWARD" -> "Forward";
            case "LEARNALERT" -> "Learn Alert\nTime";
            case "ALERTTIME" -> "Alert\nTime";
            case "PREVIOUS" -> "Previous";
            case "PENDING" -> "Pending";
            case "GTCMANUAL" -> "Manual";
            case "SCENES" -> "Scenes";
            case "SINGLEPARAM" -> "Single\nParam";
            case "MULTIPARAM" -> "Multi\nParam";
            case "ABCLEAN" -> "Autoblock\nClean";
            case "PARTITION" -> "Partition";
            case "LISTSOLO" -> "Solo\nMode";
            case "LISTPROPS" -> "Properties";
            case "LISTEDIT" -> "Edit";
            case "REFONLY" -> "Ref Only";
            case "UPDALL" -> "All";
            case "LASTREF" -> "Last Ref";
            case "CATINT" -> "Intensity";
            case "CATFOCUS" -> "Focus";
            case "CATCOLOR" -> "Color";
            case "CATBEAM" -> "Beam";
            case "CATSHUTTER" -> "Shutter";
            case "CUTGO" -> "Cut Go";
            case "CUTBACK" -> "Cut Back";
            case "MAKENULL" -> "Make\nNull";
            case "ISIN" -> "Is In";
            case "ISNTIN" -> "Isn't In";
            case "CANBE" -> "Can Be";
            case "CANTBE" -> "Can't Be";
            case "OR" -> "Or";
            case "LESS" -> "Less\nThan";
            case "GREATER" -> "Greater\nThan";
            case "ONLYLEV" -> "Only\nLevels";
            case "ONLYACT" -> "Only\nActive";
            case "HTP" -> "HTP";
            case "CHCHECK" -> "Chan\nCheck";
            case "CHECK" -> "Check";
            case "FLASHSK" -> "Flash";
            case "CHPERGRP" -> "Chan Per\nGroup";
            case "NUMGRPS" -> "Num\nGroups";
            case "INTERLEAVE" -> "Inter\nLeave";
            case "JUMP" -> "Jump";
            case "SEARCH" -> "Search";
            case "SELNSUB" -> "Select\nNon-Sub";
            case "MIRRORIN" -> "Mirror\nIn";
            case "MIRROROUT" -> "Mirror\nOut";
            case "MIRROR" -> "Mirror";
            case "REDO" -> "Redo";
            case "ADDRESS" -> "Address";
            case "MAKEABS" -> "Make\nAbsolute";
            case "ABSOLUTE" -> "Absolute";
            case "MEDONE" -> "Done";
            case "PREHEAT" -> "Preheat";
            case "MEDEL" -> "Delete\nStep";
            case "LOCKED" -> "Locked";
            case "BYTYPE" -> "By Type";
            case "ODD" -> "Odd";
            case "EVEN" -> "Even";
            case "REVERSE" -> "Reverse";
            case "OFFSET" -> "Offset";
            case "HANG" -> "Hang";
            case "GM-" -> "GM -";
            case "GM+" -> "GM +";
            default -> Extra.KEYS.containsKey(k) ? Extra.KEYS.get(k)[0] : k;
        };
    }

    // ---- monitors, on stands behind the desk ----
    /** Bottom edge of the glass, and the direction up the glass (unit vector in depth, h). */
    /** How much taller the monitors are than the first Eos-look build (26 -> 35 units of glass): the glass grows downward in s
     * (everything under the content moves down by this much) and the glass origin moves up the same, so the bottom edge stays put. */
    public static final double TALL = 9.0;
    public static final double SCR_DD = 0.139, SCR_DH = 0.990, SCR_D0 = 36 + MON_D + TALL * SCR_DD, SCR_H0 = 4.5 + TALL * SCR_DH, SCR_LEN = 27.4;
    public static final double TILT_DEG = Math.toDegrees(Math.atan2(SCR_DD, SCR_DH));
    /** The monitors are wider than the first Eos-look build (46 -> 58 units): every x of the layout (0-46) is stretched by KX on the
     * glass while text keeps its size, so columns and margins open up. They are as wide as the (scaled) deck. */
    public static final double LAYOUT_W = 46, GLASS_W = 58, KX = GLASS_W / LAYOUT_W;
    public static final double S1_U0 = REAL_W / 2 - 0.8 - GLASS_W, S1_U1 = REAL_W / 2 - 0.8, S2_U0 = REAL_W / 2 + 0.8, S2_U1 = REAL_W / 2 + 0.8 + GLASS_W,
            GLASS_S0 = 0.8 - TALL, GLASS_S1 = 26.6;
    // monitor regions, in s (up the glass)
    public static final double TOP_S0 = 25.81, CONTENT_S0 = 2.45 - TALL, CONTENT_S1 = 25.75, TAB_S0 = 1.5 - TALL, TAB_S1 = 2.37 - TALL, CMD_S0 = 0.8 - TALL, CMD_S1 = 1.45 - TALL; // Eos: 24 px tab bar, 18 px command line
    public static final double TAB_X0 = 0.9, TAB_W = 8, PLUS_W = 1.6;

    /** Width of one tab when {@code n} tabs share the bar: shrinks so every tab and the "+" stay on the monitor. */
    public static double tabW(int n) {
        return Math.min(TAB_W, (46 - TAB_X0 - PLUS_W - 0.2) / Math.max(1, n));
    }

    /** Eos tabs are as wide as their label (estimated per character, the same on server and client), the row shrunk to fit. */
    public static double[] tabXs(DeskEngine e, int m) {
        java.util.List<Integer> tabs = e.displays.tabs.get(m);
        int n = tabs.size();
        double[] w = new double[n];
        double sum = 0;
        for (int i = 0; i < n; i++) {
            String l = Displays.number(tabs.get(i)) + " " + Displays.tabLabel(e, tabs.get(i));
            w[i] = 0.6 + 0.2 * l.length() + (i == Math.min(e.displays.active[m], n - 1) ? 0.45 : 0); // padding, label, close mark
            sum += w[i];
        }
        double k = Math.min(1, (46 - TAB_X0 - PLUS_W - 0.2) / Math.max(0.01, sum));
        double[] x = new double[n + 1];
        x[0] = TAB_X0;
        for (int i = 0; i < n; i++) {
            x[i + 1] = x[i] + w[i] * k;
        }
        return x;
    }
    // Channels (Table): tiles, and the cue strip under them
    public static final int GRID_COLS = 20;
    /** Cells on the Layout Sheet and the Pixel Map, one per channel; 15 x 8 show at a time and the wheel scrolls. */
    public static final int LAYOUT_CELLS = DeskEngine.CHANNELS, LAYOUT_ROWS = 8;
    /** The Magic Sheet has room past the channels for its objects (8 more rows). */
    public static final int SHEET_CELLS = LAYOUT_CELLS + 15 * 8;
    public static final double GRID_X0 = 0.6, GRID_X1 = 45.4, GRID_TOP = 25.05, STRIP_S0 = 2.6 - TALL, STRIP_S1 = 5.45 - TALL + 3.0; // the Home list takes 3 of the taller monitor
    // PSD cue rows and the softkey row
    public static final int CUE_ROWS = 24;
    /** Monitor 2 has the softkey row under its command line; its bottom bars sit this much higher. */
    public static final double SK_H = 1.45;
    public static final double MASTER_S0 = 4.0, MASTER_S1 = 6.0;
    // ML Controls, as Eos's Tab 5: category keys down the left, then every category as a block of
    // a header column, its tool, and one fader strip per parameter, flowing over two rows
    public static final double ML_RAIL_X1 = 1.78, ML_X0 = 1.92, ML_X1 = 45.7, ML_ROW1_S1 = 24.65, ML_ROW_H = 9.0, ML_ROW_GAP = 0.3;
    public static final double ML_HEAD_W = 2.5, ML_STRIP_W = 2.3, ML_TOOL_W = 7.6, ML_GOBO_W = 9.0;
    /** Eos's rail order: Intens, Focus, Color, Form, Image, Shutter (indices into ENC_PAGES). */
    public static final int[] ML_RAIL = {0, 1, 2, 5, 4, 3};
    public static final String[] ML_RAIL_NAMES = {"Intens", "Focus", "Color", "Form", "Image", "Shutter"};
    /** The Image block's gobo select: slots across the Gobo range (slot 0 = open). */
    public static final int GOBO_SLOTS = 8;
    /** The shutter controls: share of the tool's height for its button band, and of the graphic for the letter / angle margin. */
    public static final double SHUT_BTN = 0.16, SHUT_MARGIN = 0.14;
    /** A fixture with named gobo entries: pictures in this many columns and rows, the scroll bar from this share of the width. */
    public static final int GOBO_COLS = 4, GOBO_ROWS = 2;
    public static final double GOBO_BAR = 0.92;

    /** One thing on ML Controls: what it is, which category page or parameter, where. */
    public record MlCell(String kind, int page, int q, double x0, double x1, double s0, double s1) {
    }

    /** The categories ML Controls shows: those the selection has (all with AllNPs). */
    public static List<Integer> mlPages(DeskEngine e) {
        List<Integer> l = new ArrayList<>();
        for (int pg : ML_RAIL) {
            if (e.mlAllNps || mlParams(e, pg).length > 0) {
                l.add(pg);
            }
        }
        return l;
    }

    /** The parameters of a category the selection has (every one with AllNPs or nothing selected). */
    public static int[] mlParams(DeskEngine e, int page) {
        int[] ps = DeskEngine.ENC_PARAMS[page];
        if (e.mlAllNps || e.selection.length == 0) {
            return e.selection.length == 0 && !e.mlAllNps ? new int[0] : ps;
        }
        java.util.Set<Integer> has = new java.util.LinkedHashSet<>();
        for (int q : ps) {
            for (int ch : e.selection) {
                if (e.hasParam(ch, q)) {
                    has.add(q);
                }
            }
        }
        return has.stream().mapToInt(Integer::intValue).toArray();
    }

    /** ML Controls: the block of this category is collapsed to its header. */
    public static boolean mlFolded(DeskEngine e, int page) {
        return (e.mlFold & (1 << page)) != 0;
    }

    private static double toolW(DeskEngine e, int page) {
        boolean framing = e.selection.length > 0 && e.hasParam(e.selection[0], DeskEngine.THRUST_A);
        return page == 1 || page == 2 ? ML_TOOL_W : page == 4 ? ML_GOBO_W : page == 3 && framing ? ML_TOOL_W : 0;
    }

    /** Every cell of ML Controls on the first monitor, laid out from the first category the rail scrolled to. */
    public static List<MlCell> mlCells(DeskEngine e) {
        return mlCells(e, 0);
    }

    /**
     * Every cell of ML Controls on monitor {@code m}: the rail at the left, then the category blocks in at most two rows whose
     * height is what the monitor leaves (never smaller text; a block that does not fit wraps to the second row) and whose
     * strips and tools grow to use the whole width.
     */
    public static List<MlCell> mlCells(DeskEngine e, int m) {
        List<MlCell> c = new ArrayList<>();
        double bottom = TAB_S1 + off(m) + lift() + 0.2, avail = ML_ROW1_S1 - bottom;
        // Eos (MEASURE-ml.md): rail keys 65 x 37 L at a 40 L pitch from 11 L under the top; the category row 65 x 26 L, 71 L pitch
        double top = CONTENT_S1 - 0.27, rh = Math.min(0.96, (top - bottom) / (ML_RAIL.length + 2));
        for (int i = 0; i < ML_RAIL.length; i++) {
            double t = top - i * rh;
            c.add(new MlCell("rail", ML_RAIL[i], -1, 0.22, ML_RAIL_X1, t - rh + 0.07, t));
            c.add(new MlCell("cat", ML_RAIL[i], -1, ML_X0 + i * 1.71, ML_X0 + i * 1.71 + 1.56, top - 0.68, top - 0.05));
        }
        double t2 = top - ML_RAIL.length * rh - 0.3;
        c.add(new MlCell("homeall", -1, -1, 0.22, ML_RAIL_X1, t2 - rh + 0.07, t2));
        c.add(new MlCell("allnps", -1, -1, 0.22, ML_RAIL_X1, t2 - 2 * rh + 0.07, t2 - rh));
        List<Integer> pages = mlPages(e);
        int start = Math.max(0, pages.indexOf(e.mlStart));
        // which blocks go in which row (a block that does not fit what is left of a row wraps)
        List<List<Integer>> rows = new ArrayList<>();
        List<Integer> cur = new ArrayList<>();
        double x = ML_X0;
        for (int k = start; k < pages.size(); k++) {
            int pg = pages.get(k);
            double w = ML_HEAD_W + (mlFolded(e, pg) ? 0 : toolW(e, pg) + mlParams(e, pg).length * ML_STRIP_W) + 0.3;
            if (x + w > ML_X1 + 0.01 && !cur.isEmpty()) {
                rows.add(cur);
                cur = new ArrayList<>();
                x = ML_X0;
                if (rows.size() >= 2) {
                    cur = null;
                    break;
                }
            }
            cur.add(pg);
            x += w;
        }
        if (cur != null && !cur.isEmpty()) {
            rows.add(cur);
        }
        int n = rows.size();
        // two rows share the height (up to the usual 9); a lone row may use up to 12.5
        double rowH = n == 0 ? ML_ROW_H : Math.min(n == 1 ? 12.5 : ML_ROW_H, (avail - (n - 1) * ML_ROW_GAP) / n);
        for (int row = 0; row < n; row++) {
            double heads = 0, flex = 0;
            for (int pg : rows.get(row)) {
                heads += ML_HEAD_W + 0.3;
                flex += mlFolded(e, pg) ? 0 : toolW(e, pg) + mlParams(e, pg).length * ML_STRIP_W;
            }
            // strips and tools grow into the width that is left
            double f = flex <= 0 ? 1 : Math.max(1, Math.min(1.6, (ML_X1 - ML_X0 + 0.3 - heads) / flex));
            double s1 = ML_ROW1_S1 - row * (rowH + ML_ROW_GAP), s0 = s1 - rowH;
            x = ML_X0;
            for (int pg : rows.get(row)) {
                c.add(new MlCell("head", pg, -1, x, x + ML_HEAD_W - 0.1, s0, s1));
                x += ML_HEAD_W;
                if (mlFolded(e, pg)) {
                    x += 0.3;
                    continue; // a collapsed block is only its header
                }
                if (toolW(e, pg) > 0) {
                    c.add(new MlCell("tool", pg, -1, x, x + toolW(e, pg) * f - 0.1, s0, s1));
                    x += toolW(e, pg) * f;
                }
                for (int q : mlParams(e, pg)) {
                    c.add(new MlCell("strip", pg, q, x, x + ML_STRIP_W * f - 0.1, s0, s1));
                    x += ML_STRIP_W * f;
                }
                x += 0.3;
            }
        }
        return c;
    }

    /** Header column buttons of a block (below its name and Home): Eos's extras for that category. */
    public static String[] mlHeadButtons(int page) {
        return switch (page) {
            case 1 -> new String[] {"Invert Pan", "Invert Tilt", "Center"};
            case 2 -> new String[] {"Open White", "Gel"};
            default -> new String[0];
        };
    }

    /** The row of a header column that collapses / expands the block (after Home and the extra buttons). */
    public static int mlFoldSlot(int page) {
        return mlHeadButtons(page).length + 1;
    }

    /** Heights in a block: title band, and the rows of a header column and of a strip. */
    public static final double ML_TITLE = 0.75, ML_BTN = 0.8;

    /** Monitor 2 keeps the Eos fader status bar (two rows of twenty faders) along its bottom, under the softkeys. */
    public static final double FB_H = 3.0;
    /** The CIA band of monitor 2 (Eos Central Information Area): parameter display and encoders, between the softkeys and
     * the command line. */
    public static final double CIA_H = 6.85, CIA_S0 = 2.1 - TALL + 3.0 + 0.05, CIA_S1 = CIA_S0 + CIA_H, CIA_CAT_H = 1.15, CIA_ENC_X0 = 25.5;

    /** Monitor 1, under the tab bar as on Eos: the triangle row, the command line and the softkey row (Eos sizes, MEASURE-home.md). */
    public static final double M1_SK_S0 = 0.85 - TALL, M1_SK_S1 = 1.88 - TALL, M1_CMD_S0 = 1.98 - TALL, M1_CMD_S1 = 2.58 - TALL, M1_ROW_S0 = 2.69 - TALL, M1_ROW_S1 = 3.41 - TALL,
            M1_SK_W = 1.755, M1_SK_PITCH = 1.827;

    /** Monitor 2's Browser view, as the lower half of Eos's screen (MEASURE-monitor2.md, 1.5 L per measured px, k = 0.02404):
     * a grid of 7 x 6 keys 1.69 x 1.01 at a 1.84 x 1.14 pitch, the tree from x 12.85 with a 0.43 header and 0.6 rows. */
    public static final double CIA_GX0 = 0.05, CIA_GPITCH = 1.84, CIA_GW = 1.69, CIA_GROW = 1.14, CIA_GH = 1.01;
    public static final double CIA_TX0 = 12.85, CIA_THEAD = 0.43, CIA_TROW = 0.6;
    public static final int CIA_TREE_ROWS = 10;
    public static final String[][] CIA_GRID = {
        {"", "", "", "", "", "", ""}, {"Filters", "", "", "", "", "", ""}, {"", "", "", "", "", "", ""},
        {"All Speed", "", "", "", "", "", ""}, {"AllNPs", "", "", "", "", "", ""}, {"", "Intens", "", "", "Beam", "-", "-"}};

    /** The size {width, height, height of the whole area} of the frame being laid out or drawn (null: the whole content area): a tab laid out in a frame is laid out at its real size. */
    private static final ThreadLocal<double[]> VIEW = new ThreadLocal<>();

    public static void viewport(double[] wh) {
        if (wh == null) {
            VIEW.remove();
        } else {
            VIEW.set(wh);
        }
    }

    public static double[] viewport() {
        return VIEW.get();
    }

    /** How far the bottom of the tab layout is raised because the frame is shorter than the whole content area. */
    public static double lift() {
        double[] v = VIEW.get();
        return v == null ? 0 : Math.max(0, v[2] - v[1]);
    }

    public static double off(int m) {
        return m == 1 ? SK_H + FB_H + CIA_H : 3.45 - TALL - TAB_S0;
    }

    /** Rows of a list display that fit above the tab bar of monitor {@code m}. */
    public static int listRows(int m) {
        return Math.min(LIST_ROWS, (int) Math.floor((LIST_TOP - (TAB_S1 + off(m) + lift() + 0.2)) / LIST_ROW_H));
    }

    /** Lowest point of the Live channel area on monitor {@code m} (above its target status bar). */
    public static double gridBottom(int m) {
        return GRID_BOTTOM + off(m);
    }

    /** As above; with the target status bar suppressed (Live config menu) the channels use its space too. */
    public static double gridBottom(DeskEngine e, int m) {
        return e.suppressStatus ? STRIP_S0 + 0.2 + off(m) : gridBottom(m);
    }
    // PSD encoder band: page buttons, then four encoders
    public static final double ENC_S0 = 11.0, ENC_S1 = 19.0, ENC_PAGE_W = 4.6, ENC_X0 = 19.6, ENC_W = 6.5;
    // Patch display: the Type column (tap to change the type)
    public static final double TYPE_X0 = 10, TYPE_X1 = 22;
    public static final double CUE_TOP = 24.3, CUE_ROW_H = 1.0, SOFT_S0 = 0.8 - TALL, SOFT_S1 = 2.1 - TALL;
    /** Softkey pages (More SK steps through them). */
    public static final String[][] SOFT_PAGES = {
        {"PATCH", "HILITE", "HOME", "SELMAN", "SELACT", "QUERY"},
        {"FORMAT", "BLIND", "LIVE", "CAPTURE", "ADDRESS", "RECALL"},
        {"ODD", "EVEN", "REVERSE", "OFFSET", "REMDIM", "TRACE"},
        {"MAKEMAN", "MAKEABS", "MAKENULL", "CHCHECK", "PARK", "FLASHSK"},
        {"CATINT", "CATFOCUS", "CATCOLOR", "CATBEAM", "QONLY", "CATSHUTTER"},
        {"FOCUSPT", "TRACKK", "HEIGHTK", "FIXEDK", "MSHEET"},
        {"LPAREN", "RPAREN", "ICONK", "PREVIEW"},
        {"REPLACE", "MANOVR", "EMERGMARK", "PAGESUBS"}};
    /** The Magic Sheet editor (edit mode): sheets, object looks and quick placing. */
    public static final String[][] MS_PAGES = {{"MSHEET", "MSSIZE", "MSSHAPE", "MSFONT", "MSCOLOR", "QLAYOUT"},
        {"QTARGET", "MSBTN", "MSSOFT", "MSCMD", "MSFADER", "PIXMAPK"}, {"LABEL", "SNAPSHOT", "GROUP", "MACRO", "CP", "PRESET"},
        {"MSLINE", "MSBOX", "MSARRAY", "MSALIGN"}, {"MSPOS", "MSGRP", "MSBG"}};
    /** Blind softkey pages: {Release} takes the selected channels' data out of the Blind cue or target. */
    public static final String[][] BLIND_PAGES = {
        {"REL", "MAKENULL", "HILITE", "HOME", "PATCH", "SELMAN"},
        SOFT_PAGES[1], SOFT_PAGES[2], SOFT_PAGES[3], SOFT_PAGES[4], {"PREVIEW"}};
    /** Patch softkeys: the channel attributes (page 1) and the rest (page 2, More SK). */
    public static final String[][] PATCH_PAGES = {
        {"PROPORTION", "CURVE", "GMEXEMPT", "INVPAN", "INVTILT", "SWAPPT"},
        {"LDFLAGS", "UNPATCH", "PREHEAT", "PART", "LABEL", "OFFSET"},
        {"TYPE", "PATH", "CHCHECK", "FLASHSK", "DATA", "FORMAT"},
        {"TEXTK", "CELLK", "POS3D", "ORIENT", "PATCHSUB"},
        {"EDITMC", "CONVERT", "MINUSCELLS", "GRPCELLS", "FLEXICELLS", "MASTERSOFF"}};

    /** The softkey pages in force (More SK steps through them). */
    public static String[][] pages(DeskEngine e) {
        String[][] g5p = e.g5.softPages(); // Copy To in Patch: Plus Show, Only Show, Only Text
        if (g5p != null) {
            return g5p;
        }
        String[][] c = contextPages(e);
        return c != null ? c : e.groupMode ? GROUP_PAGES : e.macroEdit >= 0 ? MACRO_PAGES : e.patchMode ? PATCH_PAGES : e.blind ? BLIND_PAGES : SOFT_PAGES;
    }

    /** The softkey pages the command line asks for (cue attributes, Update, Go To Cue, the Cue List Index), else null. */
    static String[][] contextPages(DeskEngine e) {
        List<String> tk = e.tokens;
        if (e.groupMode || e.macroEdit >= 0 || e.patchMode) {
            return null;
        }
        if (e.curveEdit >= 0) {
            return CURVE_PAGES;
        }
        if (e.filterMode) {
            return FILTER_PAGES;
        }
        String[][] g3p = e.g3.softPages(); // macro properties, Effect Status, the trigger targets
        if (g3p != null) {
            return g3p;
        }
        String[][] g4p = e.g4.softPages(); // High Priority / Low Priority after Cue n Mark
        if (g4p != null) {
            return g4p;
        }
        if (tk.size() >= 2 && tk.get(tk.size() - 1).equals("MARK") && !tk.get(0).equals("CUE") && !tk.contains("REC") && !tk.contains("QUERY")) {
            return MARK_PAGES;
        }
        int cpy = Math.max(tk.indexOf("COPY"), tk.indexOf("MOVE"));
        if (cpy > 0 && !e.patchMode && (tk.get(0).equals("CUE") || tk.get(0).equals("SUB") || tk.get(0).equals("CHAN") || DeskEngine.isNumberToken(tk.get(0)))) {
            return tk.get(0).equals("CUE") ? COPY_CUE_PAGES : tk.get(0).equals("SUB") ? COPY_SUB_PAGES : COPY_PAGES; // Copy To variants
        }
        if (tk.isEmpty() && !e.displays.cia && e.displays.current(e.displays.focus) == Displays.BROWSER) {
            return BROWSER_PAGES;
        }
        if (e.layoutEdit && e.displays.showing(Displays.SHEET) && (tk.isEmpty() || tk.get(0).startsWith("MS") || tk.get(0).equals("QTARGET"))) {
            return MS_PAGES;
        }
        if (tk.size() == 1 && tk.get(0).equals("LEARN")) {
            return LEARN_PAGES;
        }
        if (e.previewOn && !tk.isEmpty() && tk.get(0).equals("PREVIEW")) {
            return PREVIEW_PAGES;
        }
        if (tk.size() >= 2 && tk.contains("SNAPSHOT")) {
            return SNAP_PAGES;
        }
        if (tk.contains("FOCUSPT")) {
            return FOCUSPT_PAGES;
        }
        if (e.fxEdit >= 0) {
            var fe = e.fx.effects.get(e.fxEdit);
            return fe != null && Effects.relative(fe.type) ? FX_REL_PAGES : FX_CHART_PAGES;
        }
        if (tk.size() >= 2 && java.util.Set.of("IP", "FP", "CP", "BP", "PRESET").contains(tk.get(0))) {
            return null;
        }
        if ((tk.contains("REC") || tk.contains("RECONLY")) && tk.contains("PRESET")) {
            return REC_PRESET_PAGES;
        }
        if (!tk.isEmpty() && (tk.get(0).equals("CUE") || tk.size() > 1 && tk.get(0).equals("REC") && tk.get(1).equals("CUE"))) {
            return e.autoMark ? CUE_PAGES_AM : CUE_PAGES;
        }
        if (e.highlight && tk.isEmpty() && !e.blind) {
            return HILITE_PAGES;
        }
        if (tk.contains("QUERY")) {
            return QUERY_PAGES;
        }
        if (tk.contains("RECALL")) {
            return RECALL_PAGES;
        }
        if (!tk.isEmpty() && tk.get(0).equals("ADDRESS")) {
            return ADDRESS_PAGES;
        }
        if (tk.contains("UPDATE") || tk.contains("QUICKUPDATE")) {
            return UPDATE_PAGES;
        }
        if (!tk.isEmpty() && tk.get(0).equals("GOTOCUE")) {
            return GTC_PAGES;
        }
        if (tk.isEmpty() && !e.undoPending && e.displays.showing(Displays.CUES)) {
            return CUES_PAGES;
        }
        int at = tk.indexOf("AT");
        if (at >= 0 && tk.subList(at, tk.size()).contains("THRU") && !tk.contains("OFFSET")) {
            return FAN_PAGES; // [Fan] styles
        }
        return null;
    }

    /** Cue {Attributes} softkeys, while a cue is on the command line (as Eos after [Cue] n). */
    /** Effect List column starts (Eos effect editor fields). */
    /** Effect List columns in Eos's order (Effect, Label, Icon, Type, Entry, Exit, Dur/Cyc, Scale), then ours (Pattern, Param,
     * Cycle, Grp, Trail, Attributes). */
    public static final double[] FX_COLS = {0.8, 3, 10.5, 12.6, 16.0, 18.4, 20.8, 23.2, 25.6, 29.4, 33.0, 35.6, 37.6, 40.0};
    /** The field each Effect List column edits (the old column order; -1: the Icon column, nothing to edit). */
    public static final int[] FX_FIELD = {0, 1, -1, 2, 7, 8, 12, 5, 3, 4, 6, 9, 10, 11};
        public static final String[] CUE_SOFT = {"LINK", "RATE", "CURVE", "ALLFADE", "SCENE", "EXECUTE"};
    /** Cue attributes, two pages (More SK): the second holds Note, Manual time, Time Disable, Scene End. */
    public static final String[][] CUE_PAGES = {CUE_SOFT, {"NOTE", "MANUAL", "TIMEDIS", "SCENEEND", "PREHEAT", "STOPFX"}, {"ALERTTIME", "REPLACE"}};
    /** The same with AutoMark on in Setup: {AutoMark Off} is offered. */
    public static final String[][] CUE_PAGES_AM = {CUE_SOFT, {"NOTE", "MANUAL", "TIMEDIS", "SCENEEND", "PREHEAT", "STOPFX"}, {"ALERTTIME", "AUTOMARKOFF", "REPLACE"}};
    /** While {Filter} is held: the category keys and Clear Filters (the parameter tiles of the CIA also set filters). */
    public static final String[][] FILTER_PAGES = {{"CATINT", "CATFOCUS", "CATCOLOR", "CATBEAM", "CATSHUTTER", "CLRFILT"}};
    /** After [chans] [Mark]: where to mark. */
    public static final String[][] MARK_PAGES = {{"EARLIEST", "EARLIESTM", "EMERGMARK", "CATFOCUS", "CATCOLOR", "CATBEAM"}};
    /** While Update is on the line: Make Absolute (the default), Ref Only, All, Last Ref. */
    public static final String[][] UPDATE_PAGES = {{"MAKEABS", "REFONLY", "UPDALL", "LASTREF", "QONLY", "TRACE"}, {"BREAKNEST", "MAKEABS", "LASTREF", "RESETUPD"}};
    /** [Copy To] variants: the channel ones, the cue ones (a cue as source and destination), the sub ones. */
    public static final String[][] COPY_PAGES = {{"COPYDMX", "COPYABS", "COPYLIVE"}};
    public static final String[][] COPY_CUE_PAGES = {{"NOTESONLY", "SCENEONLY", "LABELSONLY"}};
    public static final String[][] COPY_SUB_PAGES = {{"ATTRSONLY", "LABELSONLY"}};
    /** After [Learn]: Learn Alert Time. */
    public static final String[][] LEARN_PAGES = {{"LEARNALERT"}};
    /** While {Preview} is on the line (Live / Blind Summary). */
    public static final String[][] PREVIEW_PAGES = {{"PREVIOUS", "PENDING", "NEXT", "LAST", "PREVIEW"}};
    /** While Go To Cue is on the line. */
    public static final String[][] GTC_PAGES = {{"COMPLETE", "MINUSLINKS", "GTCMANUAL", "SCENES", "MOVESONLY", "USEMARKS"}, {"SINGLEPARAM", "MULTIPARAM", "TIME", "AT", "OUT", "NEXT"}};
    /** In the Cue List Index: Autoblock Clean and friends. */
    public static final String[][] CUES_PAGES = {{"PARTITION", "ABCLEAN", "LISTSOLO", "EXECUTE", "LISTPROPS", "LISTEDIT"}};
    /** {Offset} softkeys, while Offset is on the command line. */
    public static final String[][] OFFSET_PAGES = {{"ODD", "EVEN", "REVERSE", "RANDOM", "MIRRORIN", "MIRROROUT"},
        {"CHPERGRP", "NUMGRPS", "INTERLEAVE", "JUMP", "MIRRORIN", "MIRROROUT"}};
    /** While Query / Recall From / Address is on the line: the conditions, the sources, the check modes. */
    public static final String[][] QUERY_PAGES = {{"FULL", "OUT", "CUE", "GROUP", "SUB", "PARK"}, {"CAPTURE", "MARK", "EFFECT", "ASSERT", "BLOCK", "PART"},
        {"ISIN", "ISNTIN", "CANBE", "CANTBE", "OR", "LESS"}, {"GREATER", "UNPATCH", "MOVESONLY", "QTRACKM", "QUPMOVE", "QDOWNMOVE"},
        {"QLIVEMOVE", "QDARKMOVE", "QAUTOBLK", "TIME", "DELAY", "QMARKING"}, {"QBROKEN", "QGEL", "QKEYWORDS", "TEXTK", "TYPE"}};
    public static final String[][] RECALL_PAGES = {{"CUE", "SUB", "PARK", "GROUP", "IP", "FP"}, {"CP", "BP", "PRESET", "ONLYLEV", "ONLYACT", "HTP"},
        {"SNEAK", "CATINT", "CATFOCUS", "CATCOLOR", "CATBEAM", "MAKEABS"}};
    /** Blind and Highlight softkeys. */
    public static final String[][] HILITE_PAGES = {{"HILITE", "REMDIM", "MAKEMAN", "MAKENULL", "SELMAN", "SELACT"}};
    public static final String[][] ADDRESS_PAGES = {{"CHECK", "FLASHSK", "FULL", "OUT", "NEXT", "LAST"}};
    /** {Fan} styles, while a fan (At a Thru b) is on the command line. */
    public static final String[][] FAN_PAGES = {{"CENTER", "REVERSE", "MIRROROUT", "REPEAT", "CLUSTER", "RANDCH"}, {"FORWARD", "FAN", "HILITE", "SNEAK"}};
    /** Command History softkeys. */
    public static final String[] HISTORY_SOFT = {"REDO", "UNDO", "PATCH", "HILITE", "BLIND", "LIVE"};
    public static final String[] SOFTKEYS = SOFT_PAGES[0];

    /** Group List softkeys, as on Eos. */
    public static final String[] GROUP_SOFT = {"INSBEFORE", "INSAFTER", "REORDER", "REVERSE", "RANDOM", "FORMAT"};
    /** Group List, {Offset} page (More SK): Offset and its sub-group words. */
    public static final String[][] GROUP_PAGES = {GROUP_SOFT, {"OFFSET", "ODD", "EVEN", "MIRRORIN", "CHPERGRP", "INTERLEAVE"},
        {"LPAREN", "RPAREN", "ICONK", "REPLACE"}, {"GRPCELLS", "MINUSCELLS"}};

    /** Palette softkeys (Eos palette list): the palette's options. */
    /** Macro Editor softkeys. */
    public static final String[] MACRO_SOFT = {"MEDONE", "MEDEL", "LAST", "NEXT", "ENTER", "CLR"};
    public static final String[][] MACRO_PAGES = {MACRO_SOFT, {"LOOPB", "LOOPE", "WAITK", "MEDEL", "MEDONE", "CLR"}, {"WAITENT", "WAITINP"}};
    public static final String[] PALETTE_SOFT = {"ABSOLUTE", "LOCKED", "BYTYPE", "LABEL", "UPDATE", "QUERY"};
    /** Effect editor softkeys: the chart of a Step / Absolute effect, the pattern graph tools of a Relative one. */
    public static final String[][] CURVE_PAGES = {{"DRAW", "FORM", "CURPOINTS", "CURSTEP", "CURINTERP", "MEDONE"}};
    public static final String[][] FX_CHART_PAGES = {{"STEPK", "STEPPAR", "STEPTIME", "INTIME", "DWELL", "DECAY"},
        {"ONSTATE", "OFFSTATE", "LEVELK", "VARIABLE", "INSBEFORE", "MEDONE"}, {"ACTIONK", "OFFSET"}};
    public static final String[][] FX_REL_PAGES = {{"FORM", "SCALE", "GAMMA", "SIZEK", "ROTATE", "SMOOTH"},
        {"MIRROR", "SUBDIV", "DRAW", "VARIABLE", "TYPE", "MEDONE"}};
    public static final String[][] SNAP_PAGES = {{"SNMON", "SNFAD", "SNENC", "SNDS", "LABEL"}};
    public static final String[][] BROWSER_PAGES = {{"BROWSERK"}};
    public static final String[][] FOCUSPT_PAGES = {{"TRACKK", "HEIGHTK", "FIXEDK", "LABEL"}};
    public static final String[][] REC_PRESET_PAGES = {{"ALLNPS", "LABEL", "CATFOCUS", "CATCOLOR", "CATBEAM", "CATINT"}};
    public static final String[][] PALETTE_PAGES = {PALETTE_SOFT, {"DISCRETE", "CLEANUP", "OFFSET", "LABEL", "UPDATE", "QUERY"}, {"REPLACE"}};

    public static String[] softkeys(DeskEngine e) {
        if (e.groupMode) {
            return GROUP_PAGES[Math.max(0, Math.min(GROUP_PAGES.length - 1, e.softPage))];
        }
        List<String> tk = e.tokens;
        if (e.macroEdit >= 0) {
            return MACRO_PAGES[Math.max(0, Math.min(MACRO_PAGES.length - 1, e.softPage))];
        }
        if (tk.size() >= 2 && java.util.Set.of("IP", "FP", "CP", "BP", "PRESET").contains(tk.get(0))
                || e.blind && tk.isEmpty() && DeskEngine.palKind(e.blindKind) >= 0) {
            return PALETTE_PAGES[Math.max(0, Math.min(PALETTE_PAGES.length - 1, e.softPage))];
        }
        String[][] ctx = contextPages(e);
        if (ctx != null) {
            return ctx[Math.max(0, Math.min(ctx.length - 1, e.softPage))];
        }
        if (!tk.isEmpty() && tk.contains("OFFSET") && !tk.contains("AT")) {
            return OFFSET_PAGES[Math.min(1, Math.max(0, e.softPage))];
        }
        int at = tk.indexOf("AT");
        if (at >= 0 && tk.subList(at, tk.size()).contains("THRU")) {
            return FAN_PAGES[Math.max(0, Math.min(FAN_PAGES.length - 1, e.softPage))];
        }
        if (e.undoPending) {
            return HISTORY_SOFT;
        }
        String[][] pg = pages(e);
        return pg[Math.max(0, Math.min(pg.length - 1, e.softPage))];
    }
    /** Cue List Index columns: List, Cues, Playback, Current, Pending, Priority, Background, Assert, Mode, Back From First, Go From
     * Last, Stomp, Master. */
    public static final double[] CUES_COLS = {0.8, 2.8, 4.8, 9.2, 12.4, 15.6, 17.6, 19.8, 22.0, 24.6, 29.6, 34.6, 37.6, 40.4, 42.6};
    /** Fader Configuration columns: Fader, Level, Mode, Chans, Bump, Type, Button A, Button B. */
    public static final double[] FADER_COLS = {0.8, 6.3, 10.3, 17, 21, 26.5, 35, 40.5};
    // list displays
    public static final int LIST_ROWS = 28;
    public static final double LIST_HEAD = 24.75, LIST_TOP = 24.15, LIST_ROW_H = 0.95; // Eos: 20 px rows
    // Faders display: two banks of twenty strips
    public static final double FD_TOP0 = 15.2, FD_TOP1 = 5.2, FD_H = 7.6;

    /** Height of a fader bank on monitor m (monitor 2 has less room above its CIA). */
    public static double fdH(int m) {
        return m == 0 ? FD_H : Math.min(FD_H, (CONTENT_S1 - 1.0 - (CONTENT_S0 + off(m))) / 2 - 0.3);
    }

    /** Bottom of fader bank {@code bank} on monitor m. */
    public static double fdTop(int bank, int m) {
        if (m == 0) {
            return bank == 0 ? FD_TOP0 : FD_TOP1;
        }
        double h = fdH(m);
        return bank == 0 ? CONTENT_S1 - 1.0 - h : CONTENT_S1 - 1.0 - 2 * h - 0.3;
    }
    // Displays browser
    public static final double BR_TOP = 23.2, BR_ROW_H = 1.3, BR_COL_W = 14.8;

    // Virtual keyboard
    /** Label keyboard (shown on monitor 1 while a label is typed). */
    public static final String[][] LABEL_KEYS = {
        {"ESC", "`", "1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "-", "=", "BKSP", "BKSP"},
        {"TAB", "TAB", "q", "w", "e", "r", "t", "y", "u", "i", "o", "p", "[", "]", "\\", "\\"},
        {"CAPS", "CAPS", "a", "s", "d", "f", "g", "h", "j", "k", "l", ";", "'", "ENTER", "ENTER", "ENTER"},
        {"SHIFT", "SHIFT", "z", "x", "c", "v", "b", "n", "m", ",", ".", "/", "SHIFT2", "SHIFT2", "SHIFT2", "SHIFT2"},
        {"SYM", "SYM", " ", " ", " ", " ", " ", " ", " ", " ", " ", " ", " ", " ", " ", " "}};
    public static final double LK_TOP = 19.0, LK_ROW_H = 2.6;
    // Layout sheet
    public static final int SHEET_COLS = 15;
    public static final double SHEET_TOP = 23.2, SHEET_ROW = 2.3, SHEET_W = 2.85, PIX_ROW = 2.2, PIX_W = 2.93;
    public static final double VK_TOP = 23.2;

    /** The deck-frame u of layout x on monitor {@code m} (layout x is stretched by KX on the glass). */
    public static double gx(int m, double x) {
        return monitorU0(m) + x * KX;
    }

    public static double monitorU0(int m) {
        return m == 0 ? S1_U0 : S2_U0;
    }

    /** What a click hits. kind: fader, select, bump, master, rate, wheel, key, grid, cue, soft, none. */
    /** First grid row shown on the Live table of display {@code m}, clamped to the channels Flexi shows. */
    /** Live summary as on Eos: 20 tiles a row in groups of 5, a row of intensity-only channels short, one with F/C/B rows tall. */
    public static final double GRID_GAP = 0.7, GRID_BOTTOM = 5.6 - TALL + 3.0, TILE_SHORT = 1.90, TILE_TALL = 3.0, ROW_GAP = 0.096, COL_GAP = 0.072;

    public static double tileW() {
        return (GRID_X1 - GRID_X0 - 3 * GRID_GAP) / GRID_COLS;
    }

    public static double colX(int col) {
        return GRID_X0 + col * tileW() + (col / 5) * GRID_GAP;
    }

    /** Tiles a row on monitor m: the tab's zoom (Zoom Out 30, 25; normal 20; Zoom In 15, 10), or the 100 Channel Display
     * Mode (5x20, 4x25). */
    public static int cols(DeskEngine e, int m) {
        if (e.hundredMode > 0) {
            return e.hundredMode == 1 ? 20 : 25;
        }
        return new int[] {44, 38, 32, 22, 16}[e.displays.zoomOf(m) + 2]; // Eos cell size (1.30 u wide): 32 a row
    }

    /** Size of tiles and their text relative to the normal view. */
    public static double scale(DeskEngine e, int m) {
        return Math.min(1.6, 32.0 / cols(e, m));
    }

    /** As {@link #colX(int)}, for the zoom / mode of monitor m and the Live config "Group Channels By 5" (off: no gaps). */
    public static double colX(DeskEngine e, int m, int col) {
        int n = cols(e, m);
        return GRID_X0 + col * tileW(e, m) + (e.groupBy5 ? (col / 5) * GRID_GAP : 0);
    }

    public static double tileW(DeskEngine e, int m) {
        int n = cols(e, m);
        return e.groupBy5 ? (GRID_X1 - GRID_X0 - (n / 5 - 1) * GRID_GAP) / n : (GRID_X1 - GRID_X0) / n;
    }

    /** A channel whose fixture has more than intensity: its tile shows the Focus, Color and Beam rows. */
    public static boolean tall(DeskEngine e, int ch) {
        if (e.sumIntensity && !e.tableView) {
            return false;
        }
        for (int q = 0; q < DeskEngine.NP; q++) {
            if (e.fixture(ch).has(q)) {
                return true;
            }
        }
        return false;
    }

    /** Top of each visible grid row (and one more entry: the bottom of the last), from the scroll position. */
    public static double[] rowTops(DeskEngine e, int m) {
        int[] shown = e.g5b.tiles();
        List<Double> r = new ArrayList<>();
        double s = GRID_TOP;
        int n = cols(e, m);
        double sc = scale(e, m);
        // 100 Channel Display Mode: a fixed number of rows that fill the channel area
        int fixed = e.hundredMode == 1 ? 5 : e.hundredMode == 2 ? 4 : 0;
        double fixedH = fixed == 0 ? 0 : (GRID_TOP - gridBottom(e, m) - 0.3 * (fixed - 1)) / fixed - 0.01;
        for (int row = gridTop(e, m); row * n < shown.length; row++) {
            boolean t = false;
            for (int i = row * n; i < Math.min(shown.length, (row + 1) * n); i++) {
                t |= shown[i] < 1000 && tall(e, shown[i]);
            }
            double h = fixed > 0 ? fixedH : (t ? TILE_TALL : TILE_SHORT) * sc;
            if (s - h < gridBottom(e, m)) {
                break;
            }
            r.add(s);
            s -= h + ROW_GAP;
        }
        r.add(s);
        return r.stream().mapToDouble(Double::doubleValue).toArray();
    }

    // ---- Table view (Eos Live/Blind Table): intensity-only channels as tiles, other fixtures in tables by fixture type ----
    public static final double TB_TILE_W = (GRID_X1 - GRID_X0) / 22, TB_TILE_H = 1.75, TB_ROW = 1.05, TB_TITLE = 0.95,
            TB_HEAD = 1.55, TB_CH_W = 2.4, TB_INT_W = 2.8, TB_P_W = 2.75, TB_GAP = 0.45, TB_SCROLL = 1.75;
    /** Table columns in Eos category order: Focus (Pan, Tilt), Color (Red, Green, Blue), Beam (the rest). */
    public static final int[] TB_ORDER = {DeskEngine.PAN, DeskEngine.TILT, DeskEngine.RED, DeskEngine.GREEN, DeskEngine.BLUE,
        DeskEngine.FOCUS, DeskEngine.GOBO, DeskEngine.GOBOROT, DeskEngine.PRISM, DeskEngine.PRISMROT, DeskEngine.ANIM, DeskEngine.ANIMROT,
        DeskEngine.IRIS, DeskEngine.EDGE, DeskEngine.FROST, DeskEngine.STROBE, DeskEngine.THRUST_A, DeskEngine.ANGLE_A, DeskEngine.THRUST_B, DeskEngine.ANGLE_B,
        DeskEngine.THRUST_C, DeskEngine.ANGLE_C, DeskEngine.THRUST_D, DeskEngine.ANGLE_D, DeskEngine.FRAMEROT};

    /** One piece of the Table view: kind tile / title / head / row; ch the channel (-1 none); type the fixture type. */
    public record TItem(String kind, int ch, int type, double x0, double x1, double s0, double s1) {
    }

    /** The parameters a fixture type shows as table columns. */
    public static int[] tableParams(DeskEngine.FixtureType ft) {
        return tableParams(ft, 0);
    }

    /** As above, without the categories collapsed in {@code collapsed} (bit per category: Focus 1, Color 2, Beam 4). */
    public static int[] tableParams(DeskEngine.FixtureType ft, long collapsed) {
        // a collapsed category keeps one summary column (marker SUM - category) in place of its parameters
        List<Integer> r = new ArrayList<>();
        boolean[] done = new boolean[3];
        for (int q : TB_ORDER) {
            if (!ft.has(q) || ((collapsed >> (q + 3)) & 1) != 0) {
                continue; // not on the fixture, or hidden with [Data] and its tile
            }
            int c = DeskEngine.categoryOf(q);
            if ((collapsed & (1 << c)) == 0) {
                r.add(q);
            } else if (!done[c]) {
                done[c] = true;
                r.add(SUM - c);
            }
        }
        return r.stream().mapToInt(Integer::intValue).toArray();
    }

    /** Marker of a collapsed category's summary column in {@link #tableParams}: SUM - category. */
    public static final int SUM = -10;

    /** The category (0 Focus, 1 Color, 2 Beam) of a table column parameter or summary marker. */
    public static int colCategory(int q) {
        return q <= SUM ? SUM - q : DeskEngine.categoryOf(q);
    }

    /** x of each column of a fixture-type table: [Ch, Intens, params...] starts, then the right edge. */
    public static double[] tableCols(DeskEngine.FixtureType ft) {
        return tableCols(ft, 0);
    }

    public static double[] tableCols(DeskEngine.FixtureType ft, long collapsed) {
        int[] ps = tableParams(ft, collapsed);
        double[] x = new double[ps.length + 3];
        x[0] = GRID_X0;
        x[1] = x[0] + TB_CH_W;
        x[2] = x[1] + TB_INT_W;
        for (int i = 0; i < ps.length; i++) {
            // a little space between the Focus, Color and Beam groups
            boolean newCat = i > 0 && DeskEngine.category(ps[i]) != DeskEngine.category(ps[i - 1]);
            x[3 + i] = x[2 + i] + TB_P_W + (newCat ? 0.3 : 0);
        }
        // shift: x[2 + i] is the start of param i, the last entry the right edge
        return x;
    }

    /** The whole Table view laid out from the top (scroll 0), in display order. */
    public static List<TItem> tableAll(DeskEngine e) {
        int[] shown = e.flexiChans();
        List<TItem> r = new ArrayList<>();
        double s = GRID_TOP;
        int i = 0;
        while (i < shown.length) {
            if (!tall(e, shown[i])) {
                // a run of intensity-only channels: tiles, as in the summary view
                int col = 0;
                while (i < shown.length && !tall(e, shown[i])) {
                    if (col == 22) {
                        col = 0;
                        s -= TB_TILE_H + 0.2;
                    }
                    double x0 = GRID_X0 + col * TB_TILE_W;
                    r.add(new TItem("tile", shown[i], -1, x0 + 0.05, x0 + TB_TILE_W - 0.05, s - TB_TILE_H, s));
                    col++;
                    i++;
                }
                s -= TB_TILE_H + TB_GAP;
            } else {
                // a run of one fixture type: its name, the column heads, one row per channel
                int type = e.type[shown[i]];
                double[] cols = tableCols(e.fixture(shown[i]), e.g4.tableFold());
                double x1 = cols[cols.length - 1];
                r.add(new TItem("title", -1, type, GRID_X0, x1, s - TB_TITLE, s));
                s -= TB_TITLE;
                r.add(new TItem("head", -1, type, GRID_X0, x1, s - TB_HEAD, s));
                s -= TB_HEAD;
                while (i < shown.length && tall(e, shown[i]) && e.type[shown[i]] == type) {
                    r.add(new TItem("row", shown[i], type, GRID_X0, x1, s - TB_ROW, s));
                    s -= TB_ROW;
                    i++;
                }
                s -= TB_GAP;
            }
        }
        return r;
    }

    /** The visible part of the Table view for display {@code m}: shifted by the scroll, clipped to the channel area. */
    public static List<TItem> tableItems(DeskEngine e, int m) {
        double off = gridTop(e, m) * TB_SCROLL;
        List<TItem> r = new ArrayList<>();
        for (TItem t : tableAll(e)) {
            double s0 = t.s0() + off, s1 = t.s1() + off;
            if (s1 <= GRID_TOP + 0.01 && s0 >= gridBottom(e, m) - 0.01) {
                r.add(new TItem(t.kind(), t.ch(), t.type(), t.x0(), t.x1(), s0, s1));
            }
        }
        return r;
    }

    public static int gridTop(DeskEngine e, int m) {
        int d = e.displays.current(m);
        boolean layout = d == Displays.SHEET || d == Displays.PIXPREVIEW;
        if (!layout && d == Displays.CHANNELS && e.tableView && !e.format) {
            List<TItem> all = tableAll(e);
            double bottom = all.isEmpty() ? GRID_TOP : all.get(all.size() - 1).s0();
            int over = (int) Math.ceil((gridBottom(e, m) - bottom) / TB_SCROLL);
            return Math.max(0, Math.min(e.displays.scroll[m], over));
        }
        int n = d == Displays.SHEET ? SHEET_COLS : layout ? GRID_COLS : cols(e, m);
        int rows = ((d == Displays.SHEET ? SHEET_CELLS : layout ? LAYOUT_CELLS : e.g5b.tiles().length) + n - 1) / n;
        int vis = d == Displays.SHEET ? sheetRows(e, m) : layout ? layoutRows(d, m) : e.hundredMode == 1 ? 5 : e.hundredMode == 2 ? 4
                : Math.max(1, (int) ((GRID_TOP - gridBottom(e, m)) / (TILE_SHORT * scale(e, m) + 0.3)));
        return Math.max(0, Math.min(e.displays.scroll[m], rows - vis));
    }

    /** True when the wheel scrolls display {@code m} by grid rows (Live table, Layout Sheet, Pixel Map). */
    public static boolean gridScroll(DeskEngine e, int m) {
        int d = e.displays.current(m);
        return d == Displays.SHEET || d == Displays.PIXPREVIEW || d == Displays.CHANNELS && !e.format;
    }

    // ---- tab tools menu (Eos: gear icon left of the tabs, or right-click / double-click on the tab in focus) ----
    public static final double MENU_W = 13, MENU_ROW = 1.25, SUB_W = 15.5, SUB_ROW = 1.15;

    /** One row of the tab tools menu or of the display's configuration submenu. kind: row, zoom (two halves), sub (the
     * display's name and an arrow), check, radio, btn2 (two buttons), btn (one). */
    public record MenuRow(String kind, String key, String text, boolean on, boolean enabled, String key2, String text2) {
    }

    public static List<MenuRow> menuRows(DeskEngine e) {
        List<MenuRow> r = new ArrayList<>();
        List<Integer> t = e.displays.tabs.get(Math.max(0, e.menuMon));
        int tab = e.menuTab < t.size() ? t.get(e.menuTab) : -1;
        boolean cl = tab >= 0 && Displays.closable(tab);
        r.add(new MenuRow("row", "close", "Close Tab", false, cl, null, null));
        r.add(new MenuRow("row", "replace", "Replace Tab", false, cl, null, null));
        r.add(new MenuRow("row", "closeothers", "Close All Tabs But This", false, true, null, null));
        r.add(new MenuRow("row", "closeall", "Close All Tabs", false, true, null, null));
        if (tab >= 0 && dev.tonyd365.stagedesk.ui.Tabs.isTable(e, Displays.base(tab))) {
            // Eos: only a display that has columns offers them to be reset
            r.add(new MenuRow("row", "resetcols", "Reset Columns", false, true, null, null));
        }
        if (tab >= 0 && tab != Displays.BROWSER) {
            r.add(new MenuRow("check", "favcia", "Favorite CIA Display (star)", e.g5.favCia == tab, true, null, null));
        }
        r.add(new MenuRow("row", "lock", "Lock Frame", e.menuMon >= 0 && e.displays.locked[e.menuMon], true, null, null));
        r.add(new MenuRow("row", "newtabs", "Open New Tabs In This Frame", e.displays.newTabsMon == e.menuMon && e.menuMon >= 0 && e.displays.newTabsFrame == e.displays.fsel[e.menuMon], true, null, null));
        r.add(new MenuRow("row", "frames", "Frames: " + (e.menuMon >= 0 ? e.displays.layoutName(e.menuMon) : "1 Frame"), false, true, null, null));
        r.add(new MenuRow("zoom", "fsplitc", "Split Frame: Columns", false, true, "fsplitr", "Rows"));
        if (e.menuMon >= 0 && e.displays.frameCount(e.menuMon) > 1) {
            r.add(new MenuRow("row", "fmerge", "Merge Frame", false, true, null, null));
            r.add(new MenuRow("zoom", "fleftin", "Left Edge In", false, true, "fleft", "Out"));
            r.add(new MenuRow("zoom", "frightin", "Right Edge In", false, true, "fright", "Out"));
            r.add(new MenuRow("zoom", "ftopin", "Top Edge In", false, true, "ftop", "Out"));
            r.add(new MenuRow("zoom", "fbottomin", "Bottom Edge In", false, true, "fbottom", "Out"));
        }
        r.add(new MenuRow("zoom", "zoomout", "Zoom Out", false, true, "zoomin", "Zoom In"));
        if (tab == Displays.CHANNELS) {
            r.add(new MenuRow("sub", "sub", (e.blind ? "Blind" : "Live") + (e.tableView ? " Table" : " Summary"), e.menuSub, true, null, null));
        } else if (tab >= 0 && Gap4.hasConfig(Displays.base(tab))) {
            r.add(new MenuRow("sub", "sub", Displays.tabName(tab) + " Configuration", e.menuSub, true, null, null)); // Eos: a Tab Configuration menu per display
        }
        return r;
    }

    /** The Live / Blind configuration submenu. */
    public static List<MenuRow> subRows(DeskEngine e) {
        List<MenuRow> r = new ArrayList<>();
        List<Integer> mt = e.displays.tabs.get(Math.max(0, e.menuMon));
        int mtab = e.menuTab < mt.size() ? mt.get(e.menuTab) : -1;
        if (mtab >= 0 && mtab != Displays.CHANNELS && Gap4.hasConfig(Displays.base(mtab))) {
            for (String[] c : e.g4.cfgRows(Displays.base(mtab))) {
                r.add(new MenuRow(c[0], c[1], c[2], c[3].equals("1"), true, null, null));
            }
            return r;
        }
        r.add(new MenuRow("check", "statusbar", "Suppress Target Status Bar", e.suppressStatus, true, null, null));
        r.add(new MenuRow("check", "mcwrap", "MC Line Wrap", e.mcWrap, true, null, null));
        r.add(new MenuRow("check", "suppresslabels", "Suppress Target Labels", e.suppressLabels, true, null, null));
        r.add(new MenuRow("check", "reflabels", "Show Reference Labels", e.refLabels, true, null, null));
        r.add(new MenuRow("check", "group5", "Group Channels By 5", e.groupBy5, true, null, null));
        r.add(new MenuRow("check", "contrast", "High Contrast", e.highContrast, true, null, null));
        r.add(new MenuRow("radio", "h0", "Disable 100 Channel Display Mode", e.hundredMode == 0, true, null, null));
        r.add(new MenuRow("radio", "h1", "Enable 100 Channel Display Mode - 5x20", e.hundredMode == 1, true, null, null));
        r.add(new MenuRow("radio", "h2", "Enable 100 Channel Display Mode - 4x25", e.hundredMode == 2, true, null, null));
        r.add(new MenuRow("btn2", "resetdef", "Reset to Default", false, true, "setdef", "Set Current as Default"));
        r.add(new MenuRow("btn", "eosdef", "Reset to Eos Default", false, true, null, null));
        return r;
    }

    // ---- Patch fixture-type picker: a box over the content, a list with a scroll bar on the right, a Close button ----
    public static final double PK_X0 = 9, PK_X1 = 37, PK_TOP = 24.4, PK_HEAD = 1.5, PK_ROW = 1.2, PK_FOOT = 1.5, PK_BAR_W = 0.9;

    /** Bottom of the picker box. */
    public static double pkBottom() {
        return PK_TOP - PK_HEAD - DeskEngine.PICK_ROWS * PK_ROW - PK_FOOT;
    }

    /** What a tap at x, s lands on in the picker (always a hit: a tap outside closes it). */
    public static Hit pickHit(DeskEngine e, int m, double x, double s) {
        double rows0 = PK_TOP - PK_HEAD, rowsEnd = rows0 - DeskEngine.PICK_ROWS * PK_ROW;
        int n = DeskEngine.LIBRARY.size();
        if (x >= PK_X0 && x < PK_X1 && s <= PK_TOP && s >= pkBottom()) {
            if (s < rowsEnd) {
                return x >= PK_X0 + 8 && x < PK_X1 - 8 ? new Hit("tpclose", m, null, 0) : new Hit("none", 0, null, 0);
            }
            if (s <= rows0) {
                if (x >= PK_X1 - PK_BAR_W - 0.2) {
                    // the scroll bar: above the thumb pages up, below it pages down
                    return n > DeskEngine.PICK_ROWS ? new Hit("tpscroll", m, null, s > (rows0 + rowsEnd) / 2 ? -1 : 1) : new Hit("none", 0, null, 0);
                }
                int i = e.pickFirst + (int) Math.floor((rows0 - s) / PK_ROW);
                return i >= 0 && i < n ? new Hit("tpick", i, null, 0) : new Hit("none", 0, null, 0);
            }
            return new Hit("none", 0, null, 0);
        }
        return new Hit("tpclose", m, null, 0);
    }

    /** The menu box above its tab: {x0, bottom, top}. */
    public static double[] menuBox(DeskEngine e) {
        int n = menuRows(e).size();
        double x0 = Math.max(0.2, Math.min(tabXs(e, e.menuMon)[Math.min(e.menuTab, e.displays.tabs.get(e.menuMon).size())] - 0.5, 46 - MENU_W - (e.menuSub ? SUB_W + 0.3 : 0) - 0.2));
        double bot = TAB_S1 + off(e.menuMon) + 0.35;
        return new double[] {x0, bot, bot + n * MENU_ROW};
    }

    /** The submenu box beside the menu: {x0, bottom, top}. */
    public static double[] subBox(DeskEngine e) {
        double[] b = menuBox(e);
        int n = subRows(e).size();
        return new double[] {b[0] + MENU_W + 0.3, b[1], b[1] + n * SUB_ROW};
    }

    /** What a tap lands on. {@code flags} are the {@link dev.tonyd365.stagedesk.ui.Box} wheel / drag flags of the boxes it sits in. */
    public record Hit(String kind, int index, String key, double value, int flags) {
        public Hit(String kind, int index, String key, double value) {
            this(kind, index, key, value, 0);
        }

        public Hit withFlags(int f) {
            return (flags | f) == flags ? this : new Hit(kind, index, key, value, flags | f);
        }
    }

    /** A strip's zones top down: below name/value, below Home, below Max, slider top, slider bottom (Min under it). */
    public static double[] stripZones(MlCell c) {
        double t = c.s1() - 1.25;
        return new double[] {t, t - ML_BTN, t - 2 * ML_BTN, t - 2 * ML_BTN - 0.15, c.s0() + ML_BTN + 0.25};
    }

    private static double level(double d, double d0, double d1) {
        return Math.max(0, Math.min(100, (d - d0) / (d1 - d0) * 100));
    }

    /** A point on the deck, in the deck's own frame (the panel's u and depth divided by {@link #DSCALE}). */
    public static Hit deck(double u, double d, int netRows) {
        if (u >= NET_U0 && u <= NET_U1) {
            for (int i = 0; i < netRows; i++) {
                if (d >= netRowD0(i) && d < netRowD0(i) + NET_ROW) {
                    return new Hit("netpick", i, null, 0);
                }
            }
            if (d >= NET_D0 && d <= NET_D1) {
                return new Hit("net", 0, null, 0);
            }
        }
        for (int i = 0; i < DeskEngine.FADERS; i++) {
            if (Math.abs(u - faderU(i)) <= 0.95) {
                if (d >= bumpD0(i) && d < bumpD0(i) + BUMP_LEN) {
                    return new Hit("bump", i, null, 0);
                }
                if (d >= selD0(i) && d < selD0(i) + SEL_LEN) {
                    return new Hit("select", i, null, 0);
                }
                double t0 = trackD0(i), t1 = t0 + TRACK_LEN;
                if (d >= t0 - 0.5 && d <= t1 + 0.5) {
                    return new Hit("fader", i, null, level(d, t0, t1));
                }
            }
        }
        if (d >= MT_D0 - 0.6 && d <= MT_D1 + 0.6) {
            if (Math.abs(u - A_U) <= 1.0) {
                return new Hit("master", 0, null, level(d, MT_D0, MT_D1));
            }
            if (Math.abs(u - B_U) <= 1.0) {
                return new Hit("rate", 0, null, level(d, MT_D0, MT_D1));
            }
        }
        if (u >= C_U0 && u <= C_U1) {
            if (d >= STOP_D0 && d <= STOP_D1) {
                return new Hit("key", 0, "BACK", 0);
            }
            if (d >= GO_D0 && d <= GO_D1) {
                return new Hit("key", 0, "GO", 0);
            }
            if (Math.abs(d - KNOB_D) <= 1.0) {
                return new Hit("fswitch", 0, null, 0);
            }
            if (d >= MASTER_D0 && d <= MASTER_D1) {
                return new Hit("key", 0, "MASTERBTN", 0);
            }
        }
        if (u >= WH_U0 && u <= WH_U1 && d >= WH_D0 && d <= WH_D1) {
            double c = (WH_D0 + WH_D1) / 2;
            int step = (int) Math.ceil(Math.abs(d - c) / 1.2);
            return new Hit("wheel", 0, null, d > c ? step : -step);
        }
        for (Key k : KEYS) {
            if (u >= k.u0() && u <= k.u1() && d >= k.d0() && d <= k.d1()) {
                return new Hit("key", 0, k.key(), 0);
            }
        }
        return null;
    }

    /**
     * A click from the eye ({@code o}) along {@code v}, both in panel coordinates (u, depth, h):
     * the monitors if the ray meets their glass, otherwise the deck.
     */
    public static Hit ray(double ou, double od, double oh, double vu, double vd, double vh, DeskEngine e, int netRows) {
        Hit h = rayScreens(ou, od, oh, vu, vd, vh, e);
        if (h != null) {
            return h;
        }
        if (vh < 0) {
            double t = (DECK - oh) / vh;
            return deck((ou + vu * t) / DSCALE, (od + vd * t) / DSCALE, netRows);
        }
        return null;
    }

    /** The monitors' part of a click, or null when the ray misses their glass. */
    public static Hit rayScreens(double ou, double od, double oh, double vu, double vd, double vh, DeskEngine e) {
        double nd = SCR_DH, nh = -SCR_DD;
        double den = vd * nd + vh * nh;
        if (Math.abs(den) > 1e-6) {
            double t = ((SCR_D0 - od) * nd + (SCR_H0 - oh) * nh) / den;
            if (t > 0) {
                double pu = ou + vu * t, pd = od + vd * t, ph = oh + vh * t;
                return screen(pu, (pd - SCR_D0) * SCR_DD + (ph - SCR_H0) * SCR_DH, e);
            }
        }
        return null;
    }

    /** Where the ray meets the monitors' glass: {monitor, x on it, s up the glass}, or null. */
    public static double[] glassPoint(double ou, double od, double oh, double vu, double vd, double vh) {
        if (!onGlass(ou, od, oh, vu, vd, vh)) {
            return null;
        }
        double nd = SCR_DH, nh = -SCR_DD, den = vd * nd + vh * nh;
        double t = ((SCR_D0 - od) * nd + (SCR_H0 - oh) * nh) / den;
        double pu = ou + vu * t, s = (od + vd * t - SCR_D0) * SCR_DD + (oh + vh * t - SCR_H0) * SCR_DH;
        int m = pu < S1_U1 ? 0 : 1;
        return new double[] {m, (pu - monitorU0(m)) / KX, s};
    }

    /** Whether the ray meets the monitors' glass. */
    public static boolean onGlass(double ou, double od, double oh, double vu, double vd, double vh) {
        double nd = SCR_DH, nh = -SCR_DD, den = vd * nd + vh * nh;
        if (Math.abs(den) < 1e-6) {
            return false;
        }
        double t = ((SCR_D0 - od) * nd + (SCR_H0 - oh) * nh) / den;
        double pu = ou + vu * t, s = (od + vd * t - SCR_D0) * SCR_DD + (oh + vh * t - SCR_H0) * SCR_DH;
        return t > 0 && s >= GLASS_S0 && s <= GLASS_S1 && (pu >= S1_U0 && pu < S1_U1 || pu >= S2_U0 && pu < S2_U1);
    }

    /** A point on the monitors: u across, s up the glass. */
    /** The monitor the last {@link #screen} hit-test landed on (-1 none). */
    public static int lastMonitor = -1;

    public static Hit screen(double u, double s, DeskEngine e) {
        int m = u >= S1_U0 && u < S1_U1 ? 0 : u >= S2_U0 && u < S2_U1 ? 1 : -1;
        lastMonitor = m >= 0 && s >= GLASS_S0 && s <= GLASS_S1 ? m : -1;
        if (m < 0 || s < GLASS_S0 || s > GLASS_S1) {
            return null;
        }
        double x = (u - monitorU0(m)) / KX;
        Displays ds = e.displays;
        if (e.pickMon == m) {
            return pickHit(e, m, x, s);
        }
        if (e.menuMon >= 0) {
            if (e.menuMon == m) {
                double[] b = menuBox(e);
                List<MenuRow> rows = menuRows(e);
                int i = (int) Math.floor((b[2] - s) / MENU_ROW);
                if (x >= b[0] && x < b[0] + MENU_W && i >= 0 && i < rows.size()) {
                    MenuRow r = rows.get(i);
                    String k = r.kind().equals("zoom") && x >= b[0] + MENU_W / 2 ? r.key2() : r.key();
                    return r.enabled() ? new Hit("menu", i, k, 0) : new Hit("none", 0, null, 0);
                }
                if (e.menuSub) {
                    double[] sb = subBox(e);
                    List<MenuRow> sr = subRows(e);
                    int j = (int) Math.floor((sb[2] - s) / SUB_ROW);
                    if (x >= sb[0] && x < sb[0] + SUB_W && j >= 0 && j < sr.size()) {
                        MenuRow r = sr.get(j);
                        String k = r.kind().equals("btn2") && x >= sb[0] + SUB_W / 2 ? r.key2() : r.key();
                        return new Hit("menu", 100 + j, k, 0);
                    }
                }
            }
            // a click anywhere else closes the menu
            return new Hit("menuclose", m, null, 0);
        }
        // the frame (tab bar, command line, and on monitor 2 the fader status, softkeys and CIA): the box tree the renderer draws
        dev.tonyd365.stagedesk.ui.Box frameTree = dev.tonyd365.stagedesk.ui.Tabs.layoutChrome(dev.tonyd365.stagedesk.ui.Tabs.chrome(e, m));
        Hit chromeHit = frameTree.hit(x, s);
        if (chromeHit != null) {
            return chromeHit;
        }
        double so = s - off(m);
        if (so < CONTENT_S0 || s > CONTENT_S1) {
            return new Hit("none", 0, null, 0);
        }
        int tab = ds.current(m);
        if (!e.labelTarget.isEmpty() && m == 0) {
            int row = (int) Math.floor((LK_TOP - s) / LK_ROW_H);
            if (row >= 0 && row < LABEL_KEYS.length) {
                String[] r = LABEL_KEYS[row];
                int col = (int) (x / (46.0 / r.length));
                return new Hit("key", 0, r[Math.min(col, r.length - 1)], 0);
            }
            return new Hit("none", 0, null, 0);
        }
        double hx = x, hs = s;
        if (ds.frameCount(m) > 1) {
            // frames: a tap in another frame puts it in focus; in the focused one the tab is laid out at the frame's real size, from its top left
            double[] a = dev.tonyd365.stagedesk.ui.Tabs.area(m);
            double w = a[1] - a[0], h = a[3] - a[2];
            double fx = (x - a[0]) / w, fy = (a[3] - s) / h;
            int f = ds.frameAt(m, fx, fy);
            if (f != ds.fsel[m]) {
                return new Hit("frame", f, null, m);
            }
            double[] r = ds.frameRect(m, f);
            double fw = (r[1] - r[0]) * w, fh = (r[3] - r[2]) * h;
            hx = a[0] + (fx - r[0]) * w;
            hs = a[3] - (fy - r[2]) * h;
            if (hx > a[0] + fw || hs < a[3] - fh) {
                return new Hit("none", 0, null, 0);
            }
            viewport(new double[] {fw, fh, h});
        }
        try {
        dev.tonyd365.stagedesk.ui.Box tree = dev.tonyd365.stagedesk.ui.Tabs.root(e, m, tab);
        if (tree != null) {
            // migrated tab: the box tree that the renderer draws decides the hit (and carries its wheel / drag flags)
            Hit h = tree.hit(hx, hs);
            return h != null ? h : new Hit("none", 0, null, 0);
        }
        return new Hit("none", 0, null, 0);
        } finally {
            viewport(null);
        }
    }

    /** K3: the Magic Sheet's zoom (the tab tools Zoom -2 .. +2) as the factor its cells are drawn at. */
    public static double sheetScale(DeskEngine e, int m) {
        return new double[] {0.6, 0.8, 1, 1.4, 1.9}[Math.max(-2, Math.min(2, e.displays.zoomOf(m))) + 2];
    }

    /** Columns of the Magic Sheet that show at its zoom (zoomed in, the rest are reached with the pan arrows). */
    public static int sheetCols(DeskEngine e, int m) {
        return Math.max(1, Math.min(SHEET_COLS, (int) Math.floor(44.5 / (SHEET_W * sheetScale(e, m)))));
    }

    /** Rows of the Magic Sheet that fit above the tab bar at its zoom. */
    public static int sheetRows(DeskEngine e, int m) {
        return Math.max(1, Math.min(40, (int) Math.floor((SHEET_TOP - (TAB_S1 + off(m) + lift() + 0.15)) / (SHEET_ROW * sheetScale(e, m)))));
    }

    /** Rows of the Layout Sheet or Pixel Preview that fit above the tab bar of monitor {@code m} (at most {@link #LAYOUT_ROWS}). */
    public static int layoutRows(int tab, int m) {
        double row = tab == Displays.SHEET ? SHEET_ROW : PIX_ROW;
        return Math.max(1, Math.min(LAYOUT_ROWS, (int) Math.floor((SHEET_TOP - (TAB_S1 + off(m) + lift() + 0.15)) / row)));
    }

    /** Cue rows that fit above the tab bar of monitor {@code m} (at most {@link #CUE_ROWS}). */
    public static int cueRows(int m) {
        return Math.min(CUE_ROWS, (int) Math.floor((CUE_TOP - (TAB_S1 + off(m) + lift() + 0.15)) / CUE_ROW_H));
    }
}
