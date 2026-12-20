package dev.tonyd365.stagedesk.desk;

import dev.tonyd365.stagedesk.desk.DeskEngine.Cue;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;

/**
 * Eos gap batch 5a (kept apart from {@link DeskEngine}): fanning references and times, Patch Copy / Move with Plus Show, Only Show and
 * Only Text, Swap, whole universes, text field names and keywords, Stop All, Master Only and Global Effects faders, fader copy with
 * Attrs Only, fader button combinations, Rate override, Next / Last Unpatched, the Random Modifier of effects, the favorite and the lock of
 * the CIA, the encoder lock and flexi state, About tabs, a few Setup items and the Show Control actions Level By Address and sunrise /
 * sunset.
 */
public final class Gap5 {
    private final DeskEngine e;

    Gap5(DeskEngine e) {
        this.e = e;
    }

    private static final int NP = DeskEngine.NP;
    private static final int CH = DeskEngine.CHANNELS;

    // ---- State ----

    /** The display [Displays] opens (the favorite of the CIA; the Browser by default). */
    public int favCia = Displays.BROWSER;
    public boolean ciaLocked, ciaCollapsed, paramCollapsed, sheetLimited;
    /** The encoders ignore their wheels until an encoder page key is pressed; false = the encoder display hides parameters the
     * selection has not got (Flexi). */
    public boolean encLocked, encFlexi = true;
    /** About tabs hidden with the menu (bit per {@link DeskEngine#ABOUT_SECTIONS}). */
    public int aboutHidden;
    /** Rate override: on, percent (0-2000) and the playback faders collected for it (none = the master fader, every list). */
    public boolean rateOn;
    public int ratePct = 100;
    public final java.util.TreeSet<Integer> rateSlots = new java.util.TreeSet<>();
    /** Setup: 24 hour clock, in-cell editing, record target color brightness, Create Virtual HSB, Display Colors In D65. */
    public boolean clock24, inCell = true, virtualHsb = true, d65 = true;
    public int recColorBrightness = 50;
    /** Channel flags for the next cue ([chan] Stop Effect Stop Effect): stop effects from other sources when it plays. */
    public final boolean[] progStop = new boolean[CH];
    /** Discrete delays of channels typed, in tenths (-1 none), recorded with the next cue. */
    public final int[] progDelay = newMinus(CH);
    /** Global Effects fader options per fader: mode (0 Effect Rate, 1 Effect Size, 2 Disabled, 3 Effect Master), Manual only. */
    public final int[] gfxMode = new int[DeskEngine.SUBS];
    public final boolean[] gfxManual = new boolean[DeskEngine.SUBS];
    /** The filters of a Global Effects fader (empty = everything): cue lists, submasters (0-based), effects, channels. */
    public final java.util.Map<Integer, java.util.Set<Integer>> gfxLists = new java.util.HashMap<>(), gfxSubs = new java.util.HashMap<>(),
            gfxEffects = new java.util.HashMap<>(), gfxChans = new java.util.HashMap<>();

    void reset() {
        favCia = Displays.BROWSER;
        ciaLocked = ciaCollapsed = paramCollapsed = encLocked = false;
        encFlexi = true;
        aboutHidden = 0;
        rateOn = false;
        ratePct = 100;
        rateSlots.clear();
        clock24 = false;
        inCell = virtualHsb = d65 = true;
        recColorBrightness = 50;
    }

    // ---- Nested commands ----

    private void run(List<String> line) {
        e.nested(line);
    }

    private static List<String> l(String... s) {
        return new ArrayList<>(Arrays.asList(s));
    }

    // ---- Keys ----

    /** Keys of this batch that act before the normal handling. */
    boolean key(String k) {
        switch (k) {
            case "ENCLOCK" -> {
                encLocked = !encLocked;
                e.message = encLocked ? "Encoders locked: press an encoder page key to unlock" : "Encoders unlocked";
                return true;
            }
            case "ENCFLEXI" -> {
                encFlexi = !encFlexi;
                e.message = "Flexi encoders " + (encFlexi ? "on: parameters the selection lacks are hidden" : "off: every location shows");
                return true;
            }
            case "CIALOCK" -> {
                ciaLocked = !ciaLocked;
                e.message = ciaLocked ? "CIA locked: it cannot be collapsed" : "CIA unlocked";
                return true;
            }
            case "CIACOLL" -> {
                collapseCia(!ciaCollapsed);
                return true;
            }
            case "COLLPARAMS" -> {
                paramCollapsed = !paramCollapsed;
                e.message = paramCollapsed ? "Parameter display collapsed: {All NPs} and {All Speed} only" : "Parameter display expanded";
                return true;
            }
            case "FAVCIA" -> {
                int tab = e.displays.current(e.displays.focus);
                setFavorite(tab);
                return true;
            }
            case "ABOUTHIDE" -> {
                aboutHidden |= 1 << e.aboutSection;
                for (int i = 1; i <= DeskEngine.ABOUT_SECTIONS.length; i++) {
                    int n = (e.aboutSection + i) % DeskEngine.ABOUT_SECTIONS.length;
                    if ((aboutHidden & (1 << n)) == 0) {
                        e.aboutSection = n;
                        break;
                    }
                }
                e.message = "About tab hidden";
                return true;
            }
            case "LIMEXP" -> {
                sheetLimited = !sheetLimited;
                e.message = sheetLimited ? "Magic Sheet Limited Expand Mode: the sheet fills the screen, controls hidden" : "Magic Sheet Limited Expand Mode off";
                return true;
            }
            case "ABOUTSHOW" -> {
                aboutHidden = 0;
                e.message = "All About tabs shown";
                return true;
            }
            case "NEXTUNP" -> {
                int ch = e.aboutCh >= 0 ? e.aboutCh : e.selection.length > 0 ? e.selection[0] : -1;
                e.message = unpatchedNear(ch);
                return true;
            }
            case "STOPFX" -> {
                // [chans] [Stop Effect] / [chans] [Stop Effect] [Stop Effect]: kept on the line until Enter
                if (!e.tokens.isEmpty() && !e.tokens.get(0).equals("CUE") && !e.tokens.get(0).equals("SUB") && !e.tokens.contains("STOPFX")
                        && (DeskEngine.isNumber(e.tokens.get(e.tokens.size() - 1)) || e.tokens.get(0).equals("CHAN"))
                        || !e.tokens.isEmpty() && e.tokens.get(e.tokens.size() - 1).equals("STOPFX") && !e.tokens.get(0).equals("CUE")) {
                    e.tokens.add("STOPFX");
                    return true;
                }
            }
            default -> { }
        }
        return false;
    }

    /** A page key of the encoders: unlocks the encoders. */
    public void encKeyPressed() {
        if (encLocked) {
            encLocked = false;
            e.message = "Encoders unlocked";
        }
    }

    public void collapseCia(boolean on) {
        if (on && ciaLocked && false) {
            return;
        }
        ciaCollapsed = on;
        e.message = on ? "CIA collapsed" : "CIA expanded";
    }

    /** [Displays] &amp; [Page Down] collapses the CIA, [Displays] &amp; [Page Up] expands it (also while it is locked). */
    public void ciaPage(boolean up) {
        collapseCia(!up);
    }

    /** The gold star: that display opens when [Displays] is pressed. Only the displays of the CIA can be the favorite. */
    public void setFavorite(int tab) {
        if (tab < 0) {
            return;
        }
        favCia = favCia == tab ? Displays.BROWSER : tab;
        e.message = favCia == Displays.BROWSER ? "Favorite CIA display: the Browser" : "Favorite CIA display: " + Displays.tabName(tab);
    }

    // ---- Setup items ----

    static final String[][] SETUP = {
        {"clock24", "Device", "Displays: 24 Hour Clock"}, {"inCell", "Device", "Displays: In-Cell Editing"},
        {"recColor", "Device", "Displays: Record Target Color Brightness"}, {"virtualHsb", "System", "Patch: Create Virtual HSB"},
        {"d65", "System", "Patch: Display Colors In D65"}};

    public String setupValue(String key) {
        return switch (key) {
            case "clock24" -> (clock24 ? "Yes" : "No") + "  (" + clockText(java.time.LocalTime.now().getHour(), java.time.LocalTime.now().getMinute()) + ")";
            case "inCell" -> inCell ? "Yes" : "No";
            case "recColor" -> recColorBrightness + "%";
            case "virtualHsb" -> virtualHsb ? "Yes" : "No";
            case "d65" -> d65 ? "D65" : "D50";
            default -> "";
        };
    }

    public void setupTap(String key) {
        switch (key) {
            case "clock24" -> clock24 = !clock24;
            case "inCell" -> inCell = !inCell;
            case "recColor" -> recColorBrightness = recColorBrightness >= 100 ? 10 : recColorBrightness + 10;
            case "virtualHsb" -> virtualHsb = !virtualHsb;
            case "d65" -> d65 = !d65;
            default -> { }
        }
    }

    /** The CIA clock as text: 12 or 24 hour. */
    public String clockText(int hour, int minute) {
        if (clock24) {
            return String.format("%02d:%02d", hour, minute);
        }
        return String.format("%d:%02d %s", hour % 12 == 0 ? 12 : hour % 12, minute, hour < 12 ? "AM" : "PM");
    }

    /** The color of a record target's cell at the Setup brightness (0xRRGGBB, scaled; 50 % is the colors as they are). */
    public int recordColor(int rgb) {
        int f = recColorBrightness * 2;
        int r = Math.min(255, (rgb >> 16 & 255) * f / 100), g = Math.min(255, (rgb >> 8 & 255) * f / 100), b = Math.min(255, (rgb & 255) * f / 100);
        return r << 16 | g << 8 | b;
    }

    /** A color of a gel or of the light output at the white point of the Setup: D65 as they are, D50 (older software) a little warmer. */
    public int whitePoint(int rgb) {
        if (d65) {
            return rgb;
        }
        int r = Math.min(255, (rgb >> 16 & 255) * 104 / 100), g = rgb >> 8 & 255, b = (rgb & 255) * 84 / 100;
        return r << 16 | g << 8 | b;
    }

    // ---- Soft keys ----

    String[][] softPages() {
        List<String> tk = e.tokens;
        int cp = Math.max(tk.indexOf("COPY"), tk.indexOf("MOVE"));
        if (e.patchMode && cp > 0 && !tk.get(0).equals("CUE")) {
            return new String[][] {{"PLUSSHOW", "ONLYSHOW", "ONLYTEXT"}};
        }
        if (!e.patchMode && tk.size() >= 3 && tk.get(0).equals("FADER") && cp > 0) {
            return new String[][] {{"ATTRSONLY"}};
        }
        return null;
    }

    // ---- Commands ----

    /** Commands of this batch: true when the line was handled. */
    boolean command(List<String> t) {
        if (t.isEmpty()) {
            return false;
        }
        if (t.size() == 3 && t.get(0).equals("TEXTK") && t.get(2).equals("LABEL") && startRename(t.subList(0, 2))) {
            return true; // Text 1 Label: the name of the text field
        }
        return fanRefs(t) || fanTimes(t) || chanDelay(t) || universe(t) || patchCopy(t) || textFields(t) || stopEffects(t) || faderCommand(t) || rateCommand(t)
                || eventCommand(t);
    }

    // ---- Fan: references, times and delays ----

    private int fanN;
    private String fanStyle = "";

    /** Reads the style words after a fan's second value (Mirror, Reverse, Center, Repeat n, Cluster n ...). */
    private void readStyle(List<String> st) {
        fanStyle = "";
        fanN = 0;
        for (int i = 0; i < st.size(); i++) {
            String x = st.get(i);
            if (x.equals("REPEAT") || x.equals("CLUSTER")) {
                fanStyle = x;
                fanN = i + 1 < st.size() && DeskEngine.isNumber(st.get(i + 1)) ? Math.max(1, (int) DeskEngine.number(st, i + 1)) : 2;
            } else if (!DeskEngine.isNumber(x) && !x.equals("FAN")) {
                fanStyle = x.equals("FORWARD") ? "" : x.equals("MIRROROUT") ? "MIRROR" : x.equals("RANDCH") ? "RANDOM" : x;
            }
        }
    }

    /** Where item k of n sits between the first and the last value of a fan (0 to 1), as the style says. */
    private double fanFraction(String style, int k, int n, int rep) {
        double f = n == 1 ? 0 : k / (double) (n - 1);
        switch (style) {
            case "MIRROR" -> f = n == 1 ? 0 : Math.abs(k - (n - 1) / 2D) / ((n - 1) / 2D);
            case "CENTER" -> f = n == 1 ? 0 : (k - (n - 1) / 2D) / ((n - 1) / 2D);
            case "REPEAT" -> f = rep <= 1 ? 0 : (k % rep) / (double) (rep - 1);
            case "CLUSTER" -> {
                int cl = Math.min(rep, n);
                f = cl <= 1 ? 0 : Math.min(cl - 1, (int) ((long) k * cl / n)) / (double) (cl - 1);
            }
            default -> { }
        }
        return style.equals("REVERSE") ? 1 - f : f;
    }

    /** {@code [chans] Int Palette 1 Thru 3 Enter}: with more than two references they are repeated over the channels (the channels
     * reference them); with two the channels get the values between them as absolute data. */
    private boolean fanRefs(List<String> t) {
        int p = -1;
        for (int i = 0; i < t.size() && p < 0; i++) {
            p = DeskEngine.palKind(t.get(i)) >= 0 && i + 1 < t.size() && DeskEngine.isNumber(t.get(i + 1)) ? i : -1;
        }
        if (p < 0 || t.contains("COPY") || t.contains("MOVE") || t.contains("REC") || t.contains("AT") || t.contains("LABEL") || t.contains("DEL")
                || t.contains("UPDATE") || t.contains("RECONLY") || e.patchMode || e.blind || e.groupMode) {
            return false;
        }
        List<String> head = new ArrayList<>(t.subList(0, p));
        if (!head.isEmpty() && !e.selectionTokensOnly(head)) {
            return false;
        }
        int kind = DeskEngine.palKind(t.get(p));
        // the references: n, n Thru m, joined with + signs
        List<Integer> refs = new ArrayList<>();
        int i = p + 1;
        boolean list = false;
        while (i < t.size() && DeskEngine.isNumber(t.get(i))) {
            int a = e.tnum(t, i);
            if (i + 2 < t.size() && t.get(i + 1).equals("THRU") && DeskEngine.isNumber(t.get(i + 2))) {
                int b = e.tnum(t, i + 2);
                for (int n = a; n <= b; n++) {
                    if (e.palettes.get(DeskEngine.PAL_KINDS[kind]).containsKey(n)) {
                        refs.add(n);
                    }
                }
                list = true;
                i += 3;
            } else {
                refs.add(a);
                i++;
            }
            if (i < t.size() && t.get(i).equals("PLUS") && i + 1 < t.size() && DeskEngine.isNumber(t.get(i + 1))) {
                list = true;
                i++;
            } else {
                break;
            }
        }
        if (!list) {
            return false;
        }
        List<String> st = new ArrayList<>(t.subList(i, t.size()));
        if (!st.stream().allMatch(x -> x.equals("FAN") || DeskEngine.FAN_STYLES.contains(x) || DeskEngine.isNumber(x))) {
            return false;
        }
        int[] sel = head.isEmpty() ? e.selection : e.parseSelection(head);
        if (sel.length == 0 || refs.isEmpty()) {
            throw new IllegalArgumentException(refs.isEmpty() ? "no " + DeskEngine.PAL_NAMES[kind] + " in that range" : "no channels selected");
        }
        if (refs.size() == 1) {
            return false;
        }
        for (int n : refs) {
            if (e.palettes.get(DeskEngine.PAL_KINDS[kind]).get(n) == null) {
                throw new IllegalArgumentException("no " + DeskEngine.PAL_NAMES[kind] + " " + DeskEngine.tname(n));
            }
        }
        if (!st.isEmpty() && !st.equals(List.of("FAN"))) {
            readStyle(st);
        }
        String style = st.isEmpty() ? "" : fanStyle;
        int[] keepSel = e.selection;
        e.rememberSelection(keepSel);
        if (refs.size() > 2) {
            for (int k = 0; k < sel.length; k++) {
                e.selection = new int[] {sel[k]};
                e.recallPalette(kind, refs.get(k % refs.size()));
            }
            e.message = DeskEngine.PAL_NAMES[kind] + " " + DeskEngine.tname(refs.get(0)) + " to " + DeskEngine.tname(refs.get(refs.size() - 1)) + " over "
                    + sel.length + " ch";
        } else {
            int[] a = e.palettes.get(DeskEngine.PAL_KINDS[kind]).get(refs.get(0)), b = e.palettes.get(DeskEngine.PAL_KINDS[kind]).get(refs.get(1));
            for (int k = 0; k < sel.length; k++) {
                double f = fanFraction(style, k, sel.length, fanN);
                int ch = sel[k];
                for (int q : DeskEngine.PAL_PARAMS[kind]) {
                    int va = a[DeskEngine.palSlot(ch, q)], vb = b[DeskEngine.palSlot(ch, q)];
                    if (va < 0 && vb < 0) {
                        continue;
                    }
                    int v = va < 0 ? vb : vb < 0 ? va : (int) Math.round(va + (vb - va) * f);
                    if (q == DeskEngine.INT) {
                        e.prog[ch] = v;
                    } else {
                        e.progP[ch][q] = v;
                    }
                    e.progRef[ch][q == DeskEngine.INT ? 0 : 1 + q] = -1; // absolute data
                }
            }
            e.message = DeskEngine.PAL_NAMES[kind] + " " + DeskEngine.tname(refs.get(0)) + " to " + DeskEngine.tname(refs.get(1)) + " fanned (absolute) over "
                    + sel.length + " ch";
        }
        e.selection = sel;
        return true;
    }

    /** {@code 1 Thru 5 Time 6 Thru 10}, {@code Cue 1 Thru 5 Time 6 Thru 10}, {@code Cue 1 Part 1 Thru 3 Time 6 Thru 8}, and the same with
     * Delay: the values fan over the channels, cues or parts. */
    private boolean fanTimes(List<String> t) {
        int ti = Math.max(t.indexOf("TIME"), t.indexOf("DELAY"));
        if (ti < 1 || ti + 3 >= t.size() || !DeskEngine.isNumber(t.get(ti + 1)) || !t.get(ti + 2).equals("THRU") || !DeskEngine.isNumber(t.get(ti + 3))
                || t.contains("REC") || t.contains("AT") || t.contains("COPY") || t.contains("MOVE") || t.contains("LABEL") || t.contains("FOLLOW")
                || t.contains("HANG") || t.subList(0, ti).contains("TIME") || t.subList(0, ti).contains("DELAY")) {
            return false;
        }
        String what = t.get(ti);
        List<String> head = new ArrayList<>(t.subList(0, ti));
        List<String> st = new ArrayList<>(t.subList(ti + 4, t.size()));
        if (!st.stream().allMatch(x -> x.equals("FAN") || DeskEngine.FAN_STYLES.contains(x) || DeskEngine.isNumber(x))) {
            return false;
        }
        double va = DeskEngine.number(t, ti + 1), vb = DeskEngine.number(t, ti + 3);
        if (!st.isEmpty() && !st.equals(List.of("FAN"))) {
            readStyle(st);
        }
        String style = st.isEmpty() ? "" : fanStyle;
        List<List<String>> targets = new ArrayList<>();
        int pi = head.indexOf("PART");
        if (head.get(0).equals("CUE")) {
            List<String> cueHead = pi > 0 ? head.subList(0, pi) : head;
            String listPrefix = "";
            List<String> nums = new ArrayList<>(cueHead.subList(1, cueHead.size()));
            List<String> prefix = new ArrayList<>();
            int sl = nums.indexOf("SLASH");
            if (sl == 1 && sl + 1 < nums.size()) {
                prefix.add(nums.get(0));
                prefix.add("SLASH");
                nums = new ArrayList<>(nums.subList(2, nums.size()));
            }
            if (pi > 0) {
                // Cue 1 Part 1 Thru 3
                List<String> pn = head.subList(pi + 1, head.size());
                if (pn.size() != 3 || !pn.get(1).equals("THRU")) {
                    return false;
                }
                int a = (int) DeskEngine.number(pn, 0), b = (int) DeskEngine.number(pn, 2);
                for (int p = Math.min(a, b); p <= Math.max(a, b); p++) {
                    List<String> one = l("CUE");
                    one.addAll(prefix);
                    one.addAll(nums);
                    one.add("PART");
                    one.add(Integer.toString(p));
                    targets.add(one);
                }
            } else {
                if (nums.size() != 3 || !nums.get(1).equals("THRU")) {
                    return false;
                }
                int ka = DeskEngine.cueKey(nums, 0), kb = DeskEngine.cueKey(nums, 2);
                int ln = prefix.isEmpty() ? e.viewList() : (int) DeskEngine.number(prefix, 0);
                TreeMap<Integer, Cue> cs = e.lists.get(ln);
                if (cs == null) {
                    throw new IllegalArgumentException("no cue list " + ln);
                }
                for (int key : cs.keySet()) {
                    if (key >= Math.min(ka, kb) && key <= Math.max(ka, kb)) {
                        List<String> one = l("CUE");
                        one.addAll(prefix);
                        one.add(e.cueName(key));
                        targets.add(one);
                    }
                }
            }
        } else if (e.selectionTokensOnly(head)) {
            int[] sel = e.parseSelection(head);
            for (int ch : sel) {
                targets.add(l("CHAN", Integer.toString(ch + 1)));
            }
        } else {
            return false;
        }
        if (targets.isEmpty()) {
            throw new IllegalArgumentException("nothing to fan");
        }
        int n = targets.size();
        int[] keepSel = e.selection;
        for (int k = 0; k < n; k++) {
            double v = va + (vb - va) * fanFraction(style, k, n, fanN);
            List<String> line = new ArrayList<>(targets.get(k));
            line.add(what);
            line.add(String.format(java.util.Locale.ROOT, "%.1f", Math.max(0, v)));
            run(line);
        }
        if (head.get(0).equals("CUE")) {
            e.selection = keepSel;
        }
        e.message = what.charAt(0) + what.substring(1).toLowerCase() + " " + va + " to " + vb + " fanned over " + n;
        return true;
    }

    /** {@code [chans] Delay t Enter}: a discrete delay of those channels, recorded with the next cue (no time removes it). */
    private boolean chanDelay(List<String> t) {
        int di = t.indexOf("DELAY");
        if (di < 1 || t.get(0).equals("CUE") || t.get(0).equals("EFFECT") || t.get(0).equals("SUB") || t.contains("AT") || t.contains("REC") || t.contains("COPY")
                || t.contains("MOVE") || t.contains("LABEL") || t.contains("FOLLOW") || t.contains("HANG") || e.patchMode || t.contains("THRU") && di + 1 < t.size()
                && t.subList(di, t.size()).contains("THRU") || di + 2 < t.size()) {
            return false;
        }
        List<String> head = new ArrayList<>(t.subList(0, di));
        if (!e.selectionTokensOnly(head)) {
            return false;
        }
        int v = di + 1 < t.size() ? DeskEngine.timeOf(t, di + 1) : -1;
        int[] sel = e.parseSelection(head);
        for (int ch : sel) {
            progDelay[ch] = v;
        }
        e.selection = sel;
        e.message = "Discrete delay " + (v < 0 ? "removed" : v / 10F + " s") + ": " + sel.length + " ch";
        return true;
    }

    // ---- Patch: universes, Copy To / Move To with show data, Swap ----

    /** {@code Chans At 3 /}, {@code Address 2 / Copy To Copy To Address 3 /}, {@code Address 2 / Unpatch}. */
    private boolean universe(List<String> t) {
        if (!e.patchMode) {
            return false;
        }
        int n = t.size();
        // [chans] At u / : the same offsets in universe u
        if (n >= 4 && t.get(n - 1).equals("SLASH") && DeskEngine.isNumber(t.get(n - 2)) && t.get(n - 3).equals("AT") && !t.contains("ADDRESS")) {
            List<String> head = new ArrayList<>(t.subList(0, n - 3));
            int[] sel = head.isEmpty() ? e.selection : e.parseSelection(head);
            int u = (int) DeskEngine.number(t, n - 2);
            if (u < 1 || u > DeskEngine.UNIVERSES) {
                throw new IllegalArgumentException("universe 1-" + DeskEngine.UNIVERSES);
            }
            for (int ch : sel) {
                if (e.patch[ch] > 0) {
                    e.patch[ch] = DeskEngine.absAddr(u, DeskEngine.addrOf(e.patch[ch]));
                }
            }
            for (int ch : sel) {
                e.clearOverlaps(ch);
            }
            e.selection = sel;
            e.message = "Chan " + DeskEngine.channelRange(sel) + " moved to universe " + u;
            return true;
        }
        if (t.size() >= 3 && t.get(0).equals("ADDRESS") && DeskEngine.isNumber(t.get(1)) && t.get(2).equals("SLASH") && (n == 3 || t.get(3).equals("UNPATCH")
                || t.get(3).equals("COPY") || t.get(3).equals("MOVE"))) {
            int u = (int) DeskEngine.number(t, 1);
            if (u < 1 || u > DeskEngine.UNIVERSES) {
                throw new IllegalArgumentException("universe 1-" + DeskEngine.UNIVERSES);
            }
            List<Integer> in = new ArrayList<>();
            for (int ch = 0; ch < CH; ch++) {
                if (e.patch[ch] > 0 && DeskEngine.uniOf(e.patch[ch]) == u) {
                    in.add(ch);
                }
            }
            int[] chans = in.stream().mapToInt(Integer::intValue).toArray();
            if (n == 3) {
                e.selection = chans;
                e.message = "Universe " + u + ": " + chans.length + " channels";
                return true;
            }
            if (t.get(3).equals("UNPATCH")) {
                for (int ch : chans) {
                    e.patch[ch] = 0;
                }
                e.message = "Universe " + u + " unpatched: " + chans.length + " channels";
                return true;
            }
            // Address u / Copy To (Copy To) Address v / : the channels keep their offsets
            List<String> rest = new ArrayList<>(t.subList(4, n));
            rest.removeIf(x -> x.equals("COPY") || x.equals("MOVE") || x.equals("ADDRESS"));
            if (rest.size() != 2 || !rest.get(1).equals("SLASH")) {
                throw new IllegalArgumentException("Address u / Copy To Address v /");
            }
            int v = (int) DeskEngine.number(rest, 0);
            if (v < 1 || v > DeskEngine.UNIVERSES) {
                throw new IllegalArgumentException("universe 1-" + DeskEngine.UNIVERSES);
            }
            boolean move = t.get(3).equals("MOVE") || t.subList(3, n).contains("MOVE");
            if (!move) {
                throw new IllegalArgumentException("a universe is moved: Address u / Copy To Copy To Address v /");
            }
            for (int ch : chans) {
                e.patch[ch] = DeskEngine.absAddr(v, DeskEngine.addrOf(e.patch[ch]));
            }
            e.message = "Universe " + u + " moved to universe " + v + ": " + chans.length + " channels";
            return true;
        }
        return false;
    }

    private boolean patchCopy(List<String> t) {
        int cp = Math.max(t.indexOf("COPY"), t.indexOf("MOVE"));
        boolean swap = t.contains("SWAPK");
        if (!e.patchMode || cp < 0 && !swap || t.get(0).equals("CUE") || t.contains("ADDRESS")) {
            return false;
        }
        List<String> line = new ArrayList<>(t);
        boolean plus = line.remove("PLUSSHOW"), only = line.remove("ONLYSHOW"), text = line.remove("ONLYTEXT");
        boolean move = line.contains("MOVE");
        if (swap) {
            int si = line.indexOf("SWAPK");
            int[] a = e.parseSelection(new ArrayList<>(line.subList(0, si)));
            int[] b = e.parseSelection(new ArrayList<>(line.subList(si + 1, line.size())));
            if (a.length != 1 || b.length != 1) {
                throw new IllegalArgumentException("Chan a Swap Chan b");
            }
            swapPatch(a[0], b[0]);
            slotOp(a[0], b[0], 2);
            e.message = "Swapped channels " + (a[0] + 1) + " and " + (b[0] + 1) + " through patch and the whole show";
            return true;
        }
        if (!plus && !only && !text && !move) {
            return false; // a plain Copy To in Patch is the old behavior
        }
        int ci = Math.max(line.indexOf("COPY"), line.indexOf("MOVE"));
        List<String> src = new ArrayList<>(line.subList(0, ci));
        List<String> dst = new ArrayList<>(line.subList(ci + 1, line.size()));
        dst.removeIf(x -> x.equals("COPY") || x.equals("MOVE"));
        if (!dst.isEmpty() && dst.get(0).equals("CHAN")) {
            dst.remove(0);
        }
        int[] from = src.isEmpty() ? e.selection : e.parseSelection(src), to = e.parseSelection(dst);
        if (from.length == 0 || to.length == 0) {
            throw new IllegalArgumentException("Chan Copy To Chan");
        }
        if (text) {
            for (int i = 0; i < from.length && i < to.length; i++) {
                copyText(from[i], to[i]);
            }
            e.message = "Copied the notes and keywords of " + DeskEngine.channelRange(from) + " to " + DeskEngine.channelRange(to);
            return true;
        }
        if (!only) {
            List<String> pl = new ArrayList<>();
            pl.addAll(src);
            pl.add(move ? "MOVE" : "COPY");
            pl.addAll(dst);
            e.copyMove(src, move, dst);
        }
        if (only || plus || move) {
            for (int i = 0; i < from.length && i < to.length; i++) {
                if (from[i] != to[i]) {
                    slotOp(from[i], to[i], move ? 1 : 0);
                    copyText(from[i], to[i]);
                }
            }
        }
        e.selection = to;
        e.message = (move ? "Moved " : "Copied ") + DeskEngine.channelRange(from) + " to " + DeskEngine.channelRange(to)
                + (only ? " in every record target (patch kept)" : move || plus ? " through patch and the whole show" : "");
        return true;
    }

    private void copyText(int f, int d) {
        for (int n = 1; n <= 10; n++) {
            String v = e.labels.get("CHTEXT " + (f + 1) + " " + n);
            if (v == null || v.isEmpty()) {
                e.labels.remove("CHTEXT " + (d + 1) + " " + n);
            } else {
                e.labels.put("CHTEXT " + (d + 1) + " " + n, v);
            }
        }
    }

    private void swapPatch(int a, int b) {
        swap(e.patch, a, b);
        swap(e.type, a, b);
        swap(e.preheat, a, b);
        swap(e.proportion, a, b);
        swap(e.curve, a, b);
        swap(e.defPath, a, b);
        swap(e.ldFlags, a, b);
        boolean[][] bs = {e.gmExempt, e.invertPan, e.invertTilt, e.swapPT};
        for (boolean[] x : bs) {
            boolean tmp = x[a];
            x[a] = x[b];
            x[b] = tmp;
        }
        String la = e.chanLabel(a), lb = e.chanLabel(b);
        setLabel("CHAN " + (a + 1), lb);
        setLabel("CHAN " + (b + 1), la);
        var pa = e.chParts.remove(a);
        var pb = e.chParts.remove(b);
        if (pb != null) {
            e.chParts.put(a, pb);
        }
        if (pa != null) {
            e.chParts.put(b, pa);
        }
        for (int n = 1; n <= 10; n++) {
            String ta = e.labels.get("CHTEXT " + (a + 1) + " " + n), tb = e.labels.get("CHTEXT " + (b + 1) + " " + n);
            setLabel("CHTEXT " + (b + 1) + " " + n, ta == null ? "" : ta);
            setLabel("CHTEXT " + (a + 1) + " " + n, tb == null ? "" : tb);
        }
    }

    private void setLabel(String key, String v) {
        if (v == null || v.isEmpty()) {
            e.labels.remove(key);
        } else {
            e.labels.put(key, v);
        }
    }

    private static void swap(int[] a, int i, int j) {
        int x = a[i];
        a[i] = a[j];
        a[j] = x;
    }

    private static void swap(byte[] a, int i, int j) {
        byte x = a[i];
        a[i] = a[j];
        a[j] = x;
    }

    private static void swap(boolean[] a, int i, int j) {
        boolean x = a[i];
        a[i] = a[j];
        a[j] = x;
    }

    private static void swap(float[] a, int i, int j) {
        float x = a[i];
        a[i] = a[j];
        a[j] = x;
    }

    private static void swap(int[] a, int i, int j, int w) {
        for (int k = 0; k < w; k++) {
            swap(a, i * w + k, j * w + k);
        }
    }

    /** Channel f's data in every record target goes to channel d: mode 0 copies, 1 moves (f is left empty), 2 swaps. */
    void slotOp(int f, int d, int mode) {
        Cue blank = new Cue();
        for (var list : e.lists.values()) {
            for (Cue c : list.values()) {
                cueSlot(c, f, d, mode, blank);
            }
        }
        for (var pal : e.palettes.values()) {
            for (int[] v : pal.values()) {
                for (int k = 0; k <= NP; k++) {
                    int x = v[f * (NP + 1) + k], y = v[d * (NP + 1) + k];
                    v[d * (NP + 1) + k] = x;
                    v[f * (NP + 1) + k] = mode == 2 ? y : mode == 1 ? -1 : x;
                }
            }
        }
        for (int s = 0; s < DeskEngine.SUBS; s++) {
            byte x = e.subContent[s][f], y = e.subContent[s][d];
            e.subContent[s][d] = x;
            e.subContent[s][f] = mode == 2 ? y : mode == 1 ? 0 : x;
            byte[] sp = e.spRead(s);
            if (sp != null && sp.length >= CH * NP) {
                byte[] w = e.sp(s);
                for (int q = 0; q < NP; q++) {
                    byte px = w[f * NP + q], py = w[d * NP + q];
                    w[d * NP + q] = px;
                    w[f * NP + q] = mode == 2 ? py : mode == 1 ? -1 : px;
                }
            }
        }
        for (var en : e.groups.entrySet()) {
            int[] g = en.getValue();
            boolean hf = DeskEngine.contains(g, f), hd = DeskEngine.contains(g, d);
            if (mode == 2) {
                int[] r = g.clone();
                for (int i = 0; i < r.length; i++) {
                    r[i] = r[i] == f ? d : r[i] == d ? f : r[i];
                }
                en.setValue(r);
            } else if (hf && !hd) {
                List<Integer> r = new ArrayList<>();
                for (int x : g) {
                    if (x != f || mode == 0) {
                        r.add(x);
                    }
                    if (x == f) {
                        r.add(d);
                    }
                }
                en.setValue(r.stream().mapToInt(Integer::intValue).toArray());
            } else if (hf && mode == 1) {
                en.setValue(Arrays.stream(g).filter(x -> x != f).toArray());
            }
        }
        swapOrCopyProg(f, d, mode);
    }

    private void swapOrCopyProg(int f, int d, int mode) {
        int x = e.prog[f], y = e.prog[d];
        e.prog[d] = x;
        e.prog[f] = mode == 2 ? y : mode == 1 ? -1 : x;
        int[] px = e.progP[f].clone(), py = e.progP[d].clone();
        e.progP[d] = px;
        e.progP[f] = mode == 2 ? py : mode == 1 ? newMinus(NP) : px.clone();
    }

    private static int[] newMinus(int n) {
        int[] a = new int[n];
        Arrays.fill(a, -1);
        return a;
    }

    private void cueSlot(Cue c, int f, int d, int mode, Cue blank) {
        // intensity and parameters
        byte lf = c.levels[f], ld = c.levels[d];
        c.levels[d] = lf;
        c.levels[f] = mode == 2 ? ld : mode == 1 ? blank.levels[f] : lf;
        for (int q = 0; q < NP; q++) {
            byte pf = c.params[f * NP + q], pd = c.params[d * NP + q];
            c.params[d * NP + q] = pf;
            c.params[f * NP + q] = mode == 2 ? pd : mode == 1 ? blank.params[f * NP + q] : pf;
            boolean ef = c.explP[f * NP + q], ed = c.explP[d * NP + q];
            c.explP[d * NP + q] = ef;
            c.explP[f * NP + q] = mode == 2 ? ed : mode == 1 ? false : ef;
        }
        flip(c.expl, f, d, mode);
        flip(c.assertCh, f, d, mode);
        flip(c.markCh, f, d, mode);
        flip(c.blockedCh, f, d, mode);
        flip(c.iblockCh, f, d, mode);
        flip(c.stopCh, f, d, mode);
        int df = c.chDelay[f], dd = c.chDelay[d];
        c.chDelay[d] = df;
        c.chDelay[f] = mode == 2 ? dd : mode == 1 ? -1 : df;
        for (int k = 0; k <= NP; k++) {
            boolean bf = c.autoBlk[f * (NP + 1) + k], bd = c.autoBlk[d * (NP + 1) + k];
            c.autoBlk[d * (NP + 1) + k] = bf;
            c.autoBlk[f * (NP + 1) + k] = mode == 2 ? bd : mode == 1 ? false : bf;
            int rf = c.refs[f * (NP + 1) + k], rd = c.refs[d * (NP + 1) + k];
            c.refs[d * (NP + 1) + k] = rf;
            c.refs[f * (NP + 1) + k] = mode == 2 ? rd : mode == 1 ? -1 : rf;
        }
        for (int k = 0; k < 4; k++) {
            int tf = c.chTime[f * 4 + k], td = c.chTime[d * 4 + k];
            c.chTime[d * 4 + k] = tf;
            c.chTime[f * 4 + k] = mode == 2 ? td : mode == 1 ? -1 : tf;
        }
        byte pf = c.part[f], pd = c.part[d];
        c.part[d] = pf;
        c.part[f] = mode == 2 ? pd : mode == 1 ? 0 : pf;
        for (int[] r : c.fxRuns) {
            for (int i = 1; i < r.length; i++) {
                if (mode == 2) {
                    r[i] = r[i] == f ? d : r[i] == d ? f : r[i];
                }
            }
        }
        if (mode != 2) {
            for (int idx = 0; idx < c.fxRuns.size(); idx++) {
                int[] r = c.fxRuns.get(idx);
                boolean hf = false, hd = false;
                for (int i = 1; i < r.length; i++) {
                    hf |= r[i] == f;
                    hd |= r[i] == d;
                }
                if (hf && !hd) {
                    List<Integer> nr = new ArrayList<>();
                    nr.add(r[0]);
                    for (int i = 1; i < r.length; i++) {
                        if (r[i] != f || mode == 0) {
                            nr.add(r[i]);
                        }
                        if (r[i] == f) {
                            nr.add(d);
                        }
                    }
                    c.fxRuns.set(idx, nr.stream().mapToInt(Integer::intValue).toArray());
                }
            }
        }
    }

    private static void flip(boolean[] a, int f, int d, int mode) {
        boolean x = a[f], y = a[d];
        a[d] = x;
        a[f] = mode == 2 ? y : mode == 1 ? false : x;
    }

    // ---- Text fields: names and keywords ----

    public String textName(int n) {
        return e.labels.getOrDefault("TEXTNAME " + n, "Text " + n);
    }

    private boolean textFields(List<String> t) {
        // Delete Text 1 orange Enter Enter: the keyword goes out of every channel's text field
        if (t.size() >= 3 && t.get(0).equals("DEL") && t.get(1).equals("TEXTK") && DeskEngine.isNumber(t.get(2))) {
            int n = (int) DeskEngine.number(t, 2);
            if (n < 1 || n > 10) {
                throw new IllegalArgumentException("Text 1 - 10");
            }
            String word = String.join(" ", t.subList(3, t.size())).trim();
            if (word.isEmpty()) {
                throw new IllegalArgumentException("Delete Text n <keyword>");
            }
            if (!e.confirmed && e.deleteConfirm) {
                e.confirmLine = new ArrayList<>(e.lastLine);
                e.message = "Delete the keyword " + word + " from text field " + n + "? [Enter] to confirm";
                return true;
            }
            return deleteKeyword(n, word);
        }
        return false;
    }

    /** Deletes a keyword from a text field of every channel; true. */
    public boolean deleteKeyword(int n, String word) {
        int count = 0;
        for (String k : new ArrayList<>(e.labels.keySet())) {
            if (k.startsWith("CHTEXT ") && k.endsWith(" " + n) && e.labels.get(k).equalsIgnoreCase(word)) {
                e.labels.remove(k);
                count++;
            }
        }
        e.message = "Keyword " + word + " deleted from " + count + " channel" + (count == 1 ? "" : "s");
        return true;
    }

    /** {@code Text 1 Label}: the name of a text field. */
    public boolean startRename(List<String> t) {
        if (t.size() == 2 && t.get(0).equals("TEXTK") && DeskEngine.isNumber(t.get(1))) {
            int n = (int) DeskEngine.number(t, 1);
            if (n < 1 || n > 10) {
                throw new IllegalArgumentException("Text 1 - 10");
            }
            e.labelTarget = "TEXTNAME " + n;
            e.labelBuf = e.labels.getOrDefault("TEXTNAME " + n, "");
            e.message = "Name of Text " + n + ": type on the keyboard display, Enter to keep";
            return true;
        }
        return false;
    }

    // ---- Stop effects and Stop All ----

    private boolean stopEffects(List<String> t) {
        int si = t.indexOf("STOPFX");
        if (si < 1 || t.get(0).equals("CUE") || t.get(0).equals("SUB") || t.contains("REC")) {
            return false;
        }
        List<String> head = new ArrayList<>(t.subList(0, si));
        if (!e.selectionTokensOnly(head)) {
            return false;
        }
        int[] sel = e.parseSelection(head);
        boolean all = t.size() > si + 1 && t.get(si + 1).equals("STOPFX");
        if (all) {
            for (int ch : sel) {
                progStop[ch] = true;
            }
            e.selection = sel;
            e.message = "Stop All: " + sel.length + " ch (recorded with the next cue)";
        } else {
            e.fx.stop(-1, sel);
            e.selection = sel;
            e.message = "Effects stopped on " + sel.length + " ch";
        }
        return true;
    }

    /** What a cue's Stop All flags do when it plays: the effects running on those channels stop, whoever started them. */
    public void playStops(Cue c) {
        int n = 0;
        int[] chans = new int[CH];
        for (int ch = 0; ch < CH; ch++) {
            if (c.stopCh[ch]) {
                chans[n++] = ch;
            }
        }
        if (n > 0) {
            e.fx.stop(-1, Arrays.copyOf(chans, n));
        }
    }

    public static boolean hasStops(Cue c) {
        for (boolean b : c.stopCh) {
            if (b) {
                return true;
            }
        }
        return false;
    }

    /** The Stop All flags and discrete delays typed since the last cue went into {@code c}. */
    public void recordStops(Cue c, int ch) {
        if (progDelay[ch] >= 0) {
            c.chDelay[ch] = progDelay[ch];
            progDelay[ch] = -1;
        }
        if (progStop[ch]) {
            c.stopCh[ch] = true;
            progStop[ch] = false;
        }
    }

    // ---- Faders: Fader n At, Attrs Only, Master Only, Global Effects ----

    private int slot(List<String> t, int i) {
        int s = (int) DeskEngine.number(t, i) - 1;
        if (s < 0 || s >= DeskEngine.FADER_SLOTS) {
            throw new IllegalArgumentException("fader 1-" + DeskEngine.FADER_SLOTS);
        }
        return s;
    }

    private boolean faderCommand(List<String> t) {
        if (t.size() == 4 && t.get(0).equals("EFFECT") && t.get(2).equals("RANDMOD") && DeskEngine.isNumber(t.get(1)) && DeskEngine.isNumber(t.get(3))) {
            setRandomModifier((int) DeskEngine.number(t, 1), (int) DeskEngine.number(t, 3));
            return true;
        }
        if (!t.get(0).equals("FADER") || t.size() < 3 || !DeskEngine.isNumber(t.get(1))) {
            return false;
        }
        if (t.get(2).equals("TYPE") && t.size() == 4) {
            int s = slot(t, 1), k = (int) DeskEngine.number(t, 3) - 1;
            if (s >= DeskEngine.SUBS || k < 0 || k >= DeskEngine.FT_NAMES.length) {
                throw new IllegalArgumentException("fader type 1-" + DeskEngine.FT_NAMES.length);
            }
            e.fType[s] = k;
            typeSet(s);
            e.message = "Fader " + (s + 1) + ": " + DeskEngine.FT_NAMES[k];
            return true;
        }
        if (globalOption(t)) {
            return true;
        }
        if (t.get(2).equals("AT")) {
            // Fader n At level: the level of a fader from the command line (Master Only, Global Effects and every other fader)
            int s = slot(t, 1);
            if (s >= DeskEngine.SUBS) {
                throw new IllegalArgumentException("fader 1-" + DeskEngine.SUBS);
            }
            int v = t.size() == 4 && t.get(3).equals("FULL") ? 100 : t.size() == 4 && t.get(3).equals("OUT") ? 0 : e.levelOf(t.subList(3, t.size()));
            e.moveSubFader(s, v);
            e.message = "Fader " + (s + 1) + " at " + v + "%";
            return true;
        }
        int ci = Math.max(t.indexOf("COPY"), t.indexOf("MOVE"));
        if (ci == 2 && t.contains("ATTRSONLY") || ci == 2 && t.subList(ci, t.size()).contains("FADER")) {
            int from = slot(t, 1);
            List<String> d = new ArrayList<>(t.subList(ci + 1, t.size()));
            boolean attrs = d.remove("ATTRSONLY");
            d.removeIf(x -> x.equals("COPY") || x.equals("MOVE") || x.equals("FADER"));
            int to = slot(d, 0);
            if (from >= DeskEngine.SUBS || to >= DeskEngine.SUBS) {
                throw new IllegalArgumentException("fader 1-" + DeskEngine.SUBS);
            }
            copyFader(from, to, attrs, t.get(ci).equals("MOVE"));
            e.message = (t.get(ci).equals("MOVE") ? "Moved" : "Copied") + " fader " + (from + 1) + " to fader " + (to + 1) + (attrs ? " (attributes only)" : "");
            return true;
        }
        return false;
    }

    /** Copies a fader: its properties (type, buttons, bump mode, mode, filters, priority) and, unless {@code attrsOnly}, its content,
     * levels, effects and label. */
    public void copyFader(int from, int to, boolean attrsOnly, boolean move) {
        e.fType[to] = e.fType[from];
        e.fBtnA[to] = e.fBtnA[from];
        e.fBtnB[to] = e.fBtnB[from];
        e.subBumpMode[to] = e.subBumpMode[from];
        gfxMode[to] = gfxMode[from];
        gfxManual[to] = gfxManual[from];
        if (!attrsOnly) {
            System.arraycopy(e.subContent[from], 0, e.subContent[to], 0, CH);
            System.arraycopy(e.sp(from), 0, e.sp(to), 0, e.sp(from).length);
            e.subLevel[to] = e.subLevel[from];
            String lb = e.subLabel(from);
            e.setSubLabel(to, lb);
        }
        if (move) {
            if (!attrsOnly) {
                Arrays.fill(e.subContent[from], (byte) 0);
                e.subLevel[from] = 0;
                e.setSubLabel(from, "");
            }
            e.fType[from] = 0;
        }
    }

    /** Options of a Global Effects fader: {@code Fader n Rate / Size / Effect / Out}, {@code Manual}, and filters {@code Cue l}, {@code Sub s},
     * {@code Effect e}, {@code Chan list} (again takes it out; {@code Clear Filters} empties them). */
    private boolean globalOption(List<String> t) {
        String w = t.get(2);
        if (!(w.equals("RATE") || w.equals("FXSIZE") || w.equals("EFFECT") || w.equals("OUT") || w.equals("MANUAL") || w.equals("CUE") || w.equals("SUB")
                || w.equals("CHAN") || w.equals("CLRFILT"))) {
            return false;
        }
        int s = slot(t, 1);
        if (s >= DeskEngine.SUBS || e.fType[s] != DeskEngine.FT_GLOBALFX) {
            throw new IllegalArgumentException("fader " + (s + 1) + " is not a Global Effects fader (Fader " + (s + 1) + " Type " + (DeskEngine.FT_GLOBALFX + 1) + ")");
        }
        List<String> rest = new ArrayList<>(t.subList(3, t.size()));
        switch (w) {
            case "RATE" -> gfxMode[s] = 0;
            case "FXSIZE" -> gfxMode[s] = 1;
            case "OUT" -> gfxMode[s] = 2;
            case "MANUAL" -> gfxManual[s] = !gfxManual[s];
            case "CLRFILT" -> {
                gfxLists.remove(s);
                gfxSubs.remove(s);
                gfxEffects.remove(s);
                gfxChans.remove(s);
                gfxManual[s] = false;
            }
            case "EFFECT" -> {
                if (rest.isEmpty()) {
                    gfxMode[s] = 3;
                } else {
                    toggle(gfxEffects, s, (int) DeskEngine.number(rest, 0));
                }
            }
            case "CUE" -> toggle(gfxLists, s, (int) DeskEngine.number(rest, 0));
            case "SUB" -> toggle(gfxSubs, s, (int) DeskEngine.number(rest, 0) - 1);
            default -> {
                for (int ch : e.parseSelection(rest)) {
                    toggle(gfxChans, s, ch);
                }
            }
        }
        e.message = "Fader " + (s + 1) + " Global Effects: " + new String[] {"Effect Rate", "Effect Size", "Disabled", "Effect Master"}[gfxMode[s]]
                + (gfxManual[s] ? ", manual effects only" : "") + (gfxLists.containsKey(s) || gfxSubs.containsKey(s) || gfxEffects.containsKey(s) || gfxChans.containsKey(s)
                ? ", filtered" : "");
        return true;
    }

    private static void toggle(java.util.Map<Integer, java.util.Set<Integer>> m, int s, int v) {
        var set = m.computeIfAbsent(s, k -> new java.util.TreeSet<>());
        if (!set.remove(v)) {
            set.add(v);
        }
        if (set.isEmpty()) {
            m.remove(s);
        }
    }

    /** A fader cycles through the types; Master Only starts at Full. */
    public void typeSet(int s) {
        if (e.fType[s] == DeskEngine.FT_MASTERONLY) {
            e.moveSubFader(s, 100);
        }
    }

    /** Master of every running effect, filtered: called every tick. A Global Effects fader scales the rate and size of the effects of
     * the sources that pass its filters (cue lists, submasters, manual) and run the chosen effects / channels. */
    void tickGlobalFx() {
        for (int s = 0; s < DeskEngine.SUBS; s++) {
            if (e.fType[s] != DeskEngine.FT_GLOBALFX || gfxMode[s] == 2) {
                continue;
            }
            int pct = e.subLevel[s] * 2;
            for (int src : sources(s)) {
                if (gfxMode[s] == 0 || gfxMode[s] == 3) {
                    e.fx.rate(src, pct);
                }
                if (gfxMode[s] == 1 || gfxMode[s] == 3) {
                    e.fx.scaleSize(src, pct);
                }
            }
        }
    }

    private java.util.Set<Integer> sources(int s) {
        java.util.Set<Integer> r = new java.util.TreeSet<>();
        var lists = gfxLists.getOrDefault(s, java.util.Set.of());
        var subs = gfxSubs.getOrDefault(s, java.util.Set.of());
        var effs = gfxEffects.getOrDefault(s, java.util.Set.of());
        var chs = gfxChans.getOrDefault(s, java.util.Set.of());
        for (Effects.Run run : e.fx.running) {
            int src = run.src();
            if (gfxManual[s] && src != Effects.MANUAL) {
                continue;
            }
            boolean ok = src == Effects.MANUAL ? lists.isEmpty() && subs.isEmpty() || gfxManual[s]
                    : src > 0 ? lists.isEmpty() && (subs.isEmpty() || false) || lists.contains(src) : subs.isEmpty() && lists.isEmpty() || subs.contains(-src - 1);
            if (src > 0 && !lists.isEmpty()) {
                ok = lists.contains(src);
            }
            if (src < 0 && !subs.isEmpty()) {
                ok = subs.contains(-src - 1);
            }
            if (!effs.isEmpty() && !effs.contains(run.effect())) {
                ok = false;
            }
            if (!chs.isEmpty() && Arrays.stream(run.chans()).noneMatch(chs::contains)) {
                ok = false;
            }
            if (ok) {
                r.add(src);
            }
        }
        return r;
    }

    /** A fader's Load button with a key held (the command line): [Learn] opens the fader's configuration, [Rate] collects it for rate
     * control, [Record] records the next cue of its list, [Stop Effect] stops the effects on it. True when it was one of these. */
    boolean faderLoad(int slot) {
        List<String> tk = e.tokens;
        if (tk.equals(List.of("LEARN"))) {
            tk.clear();
            e.displays.openAuto(0, Displays.FADERCFG);
            e.message = "Fader " + (slot + 1) + " configuration";
            return true;
        }
        if (tk.equals(List.of("RATE"))) {
            tk.clear();
            collectRate(slot);
            tk.add("RATE");
            return true;
        }
        if (tk.equals(List.of("REC")) && e.fpb[slot] != null) {
            tk.clear();
            int list = e.fpb[slot].list;
            TreeMap<Integer, Cue> cs = e.lists.get(list);
            int next = cs == null || cs.isEmpty() ? 1000 : (cs.lastKey() / 1000 + 1) * 1000;
            try {
                e.record(l("CUE", Integer.toString(list), "SLASH", e.cueName(next)));
                e.message = "Recorded Cue " + list + "/" + e.cueName(next) + " on fader " + (slot + 1);
            } catch (IllegalArgumentException x) {
                e.message = "Error: " + x.getMessage();
            }
            return true;
        }
        if (tk.equals(List.of("STOPFX"))) {
            tk.clear();
            if (e.fpb[slot] != null) {
                e.fx.stop(-1, null, e.fpb[slot].list);
            } else {
                e.fx.stop(-1, null, -(slot + 1));
            }
            e.message = "Effects on fader " + (slot + 1) + " stopped";
            return true;
        }
        return false;
    }

    /** [Update] &amp; a submaster's bump button: updates that submaster. */
    boolean faderBump(int index) {
        int s = e.faderSub(index);
        if (s >= 0 && e.tokens.equals(List.of("UPDATE"))) {
            e.tokens.clear();
            e.tokens.addAll(faderUpdateTokens(s));
            e.key("ENTER");
            return true;
        }
        return false;
    }

    /** The command line [Update] &amp; the bump of submaster {@code s} (0-based) makes. */
    public List<String> faderUpdateTokens(int s) {
        return l("UPDATE", "SUB", Integer.toString(s + 1));
    }

    // ---- Rate override ----

    private boolean rateCommand(List<String> t) {
        if (!t.get(0).equals("RATE") || t.contains("CUE")) {
            return false;
        }
        if (t.size() == 1) {
            // [Rate] [Enter]: turns the rate control off and resets to 100 %
            rateOn = false;
            ratePct = 100;
            rateSlots.clear();
            e.message = "Rate override off";
            return true;
        }
        if (t.size() == 2 && DeskEngine.isNumber(t.get(1))) {
            int v = (int) DeskEngine.number(t, 1);
            if (v < 0 || v > 2000) {
                throw new IllegalArgumentException("rate 0-2000 %");
            }
            rateOn = true;
            ratePct = v;
            e.message = "Rate " + v + "%" + (rateSlots.isEmpty() ? " (master fader)" : " (" + rateSlots.size() + " fader" + (rateSlots.size() == 1 ? "" : "s") + ")");
            return true;
        }
        return false;
    }

    /** [Rate] &amp; [Load]: collects a playback fader for rate control. */
    public void collectRate(int slot) {
        rateSlots.add(slot);
        rateOn = true;
        e.message = "Rate control: fader " + (slot + 1) + " collected (" + ratePct + "%)";
    }

    /** The rate factor of the playback on a fader slot (1 = real time): the override applies to the collected faders or, with none
     * collected, to every list. */
    public float rateFactor(int slot) {
        if (!rateOn) {
            return 1;
        }
        return rateSlots.isEmpty() || rateSlots.contains(slot) ? ratePct / 100F : 1;
    }

    // ---- Unpatched addresses ----

    /** The addresses next to a channel's own that are unpatched: the next free one after it and the last free one before it. */
    public String unpatchedNear(int ch) {
        if (ch < 0 || e.patch[ch] <= 0) {
            return "Select a patched channel (About)";
        }
        boolean[] used = new boolean[DeskEngine.UNIVERSES * 512 + 2];
        for (int c = 0; c < CH; c++) {
            if (e.patch[c] > 0) {
                for (int i = 0; i < e.fixtureOwn(c).slots().length && e.patch[c] + i < used.length; i++) {
                    used[e.patch[c] + i] = true;
                }
            }
        }
        int a = e.patch[ch], end = a + e.fixtureOwn(ch).slots().length;
        int next = -1, last = -1;
        for (int x = end; x <= DeskEngine.UNIVERSES * 512 && next < 0; x++) {
            next = used[x] ? -1 : x;
        }
        for (int x = a - 1; x >= 1 && last < 0; x--) {
            last = used[x] ? -1 : x;
        }
        return "Unpatched: next " + (next < 0 ? "none" : DeskEngine.addrStr(next)) + ", last " + (last < 0 ? "none" : DeskEngine.addrStr(last));
    }

    // ---- Effects: Random Modifier ----

    /** {@code Effect n Random Modifier v}: 0 continuously random, 1-9999 a fixed behavior. In the editor: Random Modifier v. */
    public void setRandomModifier(int effect, int v) {
        Effects.Effect f = e.fx.effects.get(effect);
        if (f == null) {
            throw new IllegalArgumentException("no effect " + effect);
        }
        if (v < 0 || v > 9999) {
            throw new IllegalArgumentException("random modifier 0 (continuous) or 1-9999");
        }
        f.randMod = v;
        e.message = "Effect " + effect + " Random Modifier: " + (v == 0 ? "Continuously Random" : Integer.toString(v));
    }

    // ---- Show Control: Level By Address and sunrise / sunset ----

    /** One show control event: its time (sun kinds 0 none, 1 before sunrise, 2 after sunrise, 3 before sunset, 4 after sunset, with
     * minutes) and its action (0 none, 1 level by address, 2 go to a cue). */
    public static final class Event {
        public int sun, minutes, action, a, b;
        public String label = "";
    }

    public final TreeMap<String, Event> events = new TreeMap<>();
    public static final String[] SUN_NAMES = {"", "Before Sunrise", "After Sunrise", "Before Sunset", "After Sunset"};
    /** The Minecraft day: tick 0 is sunrise, 12000 sunset; a 24 hour clock of 1440 minutes maps to 24000 ticks. */
    public static final int SUNRISE = 0, SUNSET = 12000;

    /** The tick of the day an event fires at, -1 without a sun time. */
    public static int sunTick(Event ev) {
        if (ev.sun == 0) {
            return -1;
        }
        int base = ev.sun <= 2 ? SUNRISE : SUNSET;
        int off = Math.round(ev.minutes * 24000F / 1440F) * (ev.sun % 2 == 1 ? -1 : 1);
        return Math.floorMod(base + off, 24000);
    }

    /** Called with the day time before and after a step: fires the events whose time passed. */
    void dayTick(long from, long to) {
        for (var en : events.entrySet()) {
            int at = sunTick(en.getValue());
            if (at < 0) {
                continue;
            }
            boolean passed = from < to ? at > from && at <= to : at > from || at <= to;
            if (passed) {
                fire(en.getKey(), 100);
            }
        }
    }

    private String eventKey(List<String> t, int i) {
        return (int) DeskEngine.number(t, i) + "/" + (i + 2 < t.size() && t.get(i + 1).equals("SLASH") ? (int) DeskEngine.number(t, i + 2) : 1);
    }

    /** {@code Event 1 / 1 Level By Address 2 / 1}, {@code Event 1 / 1 Time After Sunrise 60}, {@code Event 1 / 1 Cue 5}, {@code Event 1 / 1 At 50}
     * (an incoming level). */
    private boolean eventCommand(List<String> t) {
        if (!t.get(0).equals("EVENTK") || t.size() < 2) {
            return false;
        }
        String key = eventKey(t, 1);
        int i = t.size() > 2 && t.get(2).equals("SLASH") ? 4 : 2;
        Event ev = events.computeIfAbsent(key, k -> new Event());
        if (i >= t.size()) {
            e.message = "Event " + key + ": " + describe(ev);
            return true;
        }
        switch (t.get(i)) {
            case "LEVELADDR" -> {
                List<String> a = new ArrayList<>(t.subList(i + 1, t.size()));
                int uni = 1, ad;
                if (a.size() >= 3 && a.get(1).equals("SLASH")) {
                    uni = (int) DeskEngine.number(a, 0);
                    ad = (int) DeskEngine.number(a, 2);
                } else if (a.size() == 1) {
                    ad = (int) DeskEngine.number(a, 0);
                } else {
                    throw new IllegalArgumentException("Level By Address u / a");
                }
                if (uni < 1 || uni > DeskEngine.UNIVERSES || ad < 1 || ad > 512) {
                    throw new IllegalArgumentException("address 1-512, universe 1-" + DeskEngine.UNIVERSES);
                }
                ev.action = 1;
                ev.a = DeskEngine.absAddr(uni, ad);
                e.message = "Event " + key + ": " + describe(ev);
            }
            case "CUE" -> {
                ev.action = 2;
                ev.a = DeskEngine.cueKey(t, i + 1);
                e.message = "Event " + key + ": " + describe(ev);
            }
            case "TIME" -> {
                if (i + 2 >= t.size()) {
                    throw new IllegalArgumentException("Time After Sunrise minutes");
                }
                int k = switch (t.get(i + 1)) {
                    case "BSUNRISE" -> 1;
                    case "ASUNRISE" -> 2;
                    case "BSUNSET" -> 3;
                    case "ASUNSET" -> 4;
                    default -> throw new IllegalArgumentException("Time {Before / After Sunrise / Sunset} minutes");
                };
                ev.sun = k;
                ev.minutes = Math.max(0, Math.min(1440, (int) DeskEngine.number(t, i + 2)));
                e.message = "Event " + key + ": " + describe(ev);
            }
            case "AT" -> {
                if (ev.action != 1) {
                    throw new IllegalArgumentException("Event " + key + " has no Level By Address action");
                }
                int lv = e.levelOf(t.subList(i + 1, t.size()));
                fire(key, lv);
            }
            default -> {
                events.remove(key);
                return false;
            }
        }
        return true;
    }

    public String describe(Event ev) {
        String time = ev.sun == 0 ? "no time" : ev.minutes + " min " + SUN_NAMES[ev.sun].toLowerCase();
        String act = switch (ev.action) {
            case 1 -> "Level By Address " + DeskEngine.addrStr(ev.a);
            case 2 -> "Cue " + e.cueName(ev.a);
            default -> "no action";
        };
        return time + ", " + act;
    }

    /** Runs an event's action: Level By Address sets the address to the incoming level (percent), a cue event goes to the cue. */
    public void fire(String key, int levelPct) {
        Event ev = events.get(key);
        if (ev == null) {
            return;
        }
        if (ev.action == 1) {
            e.addrLive.put(ev.a, Math.round(levelPct * 255F / 100F));
            e.message = "Event " + key + ": address " + DeskEngine.addrStr(ev.a) + " at " + levelPct + "%";
        } else if (ev.action == 2 && e.cues.containsKey(ev.a)) {
            e.goToCueKey(ev.a);
            e.message = "Event " + key + ": Go to Cue " + e.cueName(ev.a);
        }
    }

    // ---- Save / load ----

    void save(CompoundTag tag) {
        CompoundTag g = new CompoundTag();
        g.putInt("fav", favCia);
        g.putBoolean("lock", ciaLocked);
        g.putBoolean("coll", ciaCollapsed);
        g.putBoolean("pcoll", paramCollapsed);
        g.putBoolean("encLock", encLocked);
        g.putBoolean("encFlexi", encFlexi);
        g.putInt("aboutHidden", aboutHidden);
        g.putBoolean("rateOn", rateOn);
        g.putInt("ratePct", ratePct);
        g.putIntArray("rateSlots", rateSlots.stream().mapToInt(Integer::intValue).toArray());
        g.putBoolean("clock24", clock24);
        g.putBoolean("inCell", inCell);
        g.putBoolean("hsb", virtualHsb);
        g.putBoolean("d65", d65);
        g.putInt("recColor", recColorBrightness);
        g.putIntArray("gfxMode", gfxMode);
        boolean[] gm = gfxManual;
        byte[] gb = new byte[gm.length];
        for (int i = 0; i < gm.length; i++) {
            gb[i] = (byte) (gm[i] ? 1 : 0);
        }
        g.putByteArray("gfxManual", gb);
        byte[] ps = new byte[CH];
        for (int i = 0; i < CH; i++) {
            ps[i] = (byte) (progStop[i] ? 1 : 0);
        }
        g.putByteArray("progStop", ps);
        g.putIntArray("progDelay", progDelay);
        CompoundTag ev = new CompoundTag();
        events.forEach((k, v) -> ev.putIntArray(k, new int[] {v.sun, v.minutes, v.action, v.a, v.b}));
        g.put("events", ev);
        tag.put("g5", g);
    }

    void load(CompoundTag tag) {
        reset();
        Arrays.fill(gfxMode, 0);
        Arrays.fill(gfxManual, false);
        Arrays.fill(progStop, false);
        Arrays.fill(progDelay, -1);
        events.clear();
        if (!tag.contains("g5")) {
            return;
        }
        CompoundTag g = tag.getCompound("g5");
        favCia = g.getInt("fav");
        ciaLocked = g.getBoolean("lock");
        ciaCollapsed = g.getBoolean("coll");
        paramCollapsed = g.getBoolean("pcoll");
        encLocked = g.getBoolean("encLock");
        encFlexi = !g.contains("encFlexi") || g.getBoolean("encFlexi");
        aboutHidden = g.getInt("aboutHidden");
        rateOn = g.getBoolean("rateOn");
        ratePct = g.contains("ratePct") ? g.getInt("ratePct") : 100;
        for (int s : g.getIntArray("rateSlots")) {
            rateSlots.add(s);
        }
        clock24 = g.getBoolean("clock24");
        inCell = !g.contains("inCell") || g.getBoolean("inCell");
        virtualHsb = !g.contains("hsb") || g.getBoolean("hsb");
        d65 = !g.contains("d65") || g.getBoolean("d65");
        recColorBrightness = g.contains("recColor") ? g.getInt("recColor") : 50;
        int[] gmo = g.getIntArray("gfxMode");
        System.arraycopy(gmo, 0, gfxMode, 0, Math.min(gmo.length, gfxMode.length));
        byte[] gb = g.getByteArray("gfxManual");
        for (int i = 0; i < Math.min(gb.length, gfxManual.length); i++) {
            gfxManual[i] = gb[i] != 0;
        }
        int[] pdl = g.getIntArray("progDelay");
        System.arraycopy(pdl, 0, progDelay, 0, Math.min(pdl.length, CH));
        byte[] ps = g.getByteArray("progStop");
        for (int i = 0; i < Math.min(ps.length, CH); i++) {
            progStop[i] = ps[i] != 0;
        }
        CompoundTag ev = g.getCompound("events");
        for (String k : ev.getAllKeys()) {
            int[] v = ev.getIntArray(k);
            if (v.length == 5) {
                Event x = new Event();
                x.sun = v[0];
                x.minutes = v[1];
                x.action = v[2];
                x.a = v[3];
                x.b = v[4];
                events.put(k, x);
            }
        }
    }
}
