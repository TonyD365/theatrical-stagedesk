package dev.tonyd365.stagedesk.desk;

import dev.tonyd365.stagedesk.desk.DeskEngine.Cue;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.nbt.CompoundTag;

/**
 * Eos gap batch 3 (kept apart from the 17,000 lines of {@link DeskEngine}): Cue and Submaster Triggers (Eos p.607-610, p.682),
 * Page Subs, the Effect Status overrides (p.655-658), the Setup items of Manual Timing / Default Times / System, the macro
 * properties (Mode, Color, Toggle Blink, Target Device) and Wait for Input, the Update dialog, and the cue list properties
 * Phantom and Background Priority.
 */
public final class Gap3 {
    private final DeskEngine e;

    Gap3(DeskEngine e) {
        this.e = e;
    }

    // ---- state ----

    /** Submaster triggers: sub index -> {type, a, b}. */
    public final TreeMap<Integer, List<int[]>> subTrig = new TreeMap<>();
    /** Cue list triggers: list -> the lists it executes (Eos: a cue list can only execute other cue lists). */
    public final TreeMap<Integer, List<Integer>> listExec = new TreeMap<>();
    private final java.util.Map<Integer, Boolean> subWasUp = new java.util.HashMap<>();
    /** Whether the cue that fires its triggers was reached in sequence (a Go to the next cue), for {OOS Sync}. */
    public boolean inSeq = true;

    public static final int T_MACRO = 0, T_CUE = 1, T_SNAP = 2;
    public static final String[] T_NAMES = {"Macro", "Cue", "Snapshot"};
    /** More cue list properties (bits of listProps, which holds Assert 1, Wrap 2, HTP 4, Background 8, Solo 16). */
    public static final int L_PHANTOM = 32, L_OOS = 64;

    // ---- triggers ----

    /** Every trigger of a cue as {type, a, b}: macros first, then cues, then snapshots, each in the order they were added. */
    public static List<int[]> trigs(Cue c) {
        List<int[]> r = new ArrayList<>();
        if (c.execMacro >= 0) {
            r.add(new int[] {T_MACRO, c.execMacro, 0});
        }
        if (c.execCue >= 0 && c.execList >= 0) {
            r.add(new int[] {T_CUE, c.execList, c.execCue});
        }
        if (c.execSnap >= 0) {
            r.add(new int[] {T_SNAP, c.execSnap, 0});
        }
        for (int[] x : c.xtrig) {
            r.add(x.clone());
        }
        r.sort(java.util.Comparator.comparingInt(x -> x[0]));
        return r;
    }

    /** Writes a trigger list back into a cue: the first of each type goes in the cue's own fields, the rest in {@code xtrig}. */
    static void store(Cue c, List<int[]> list) {
        c.execMacro = -1;
        c.execList = -1;
        c.execCue = -1;
        c.execSnap = -1;
        c.xtrig.clear();
        for (int[] x : list) {
            boolean first = switch (x[0]) {
                case T_MACRO -> c.execMacro < 0;
                case T_CUE -> c.execCue < 0;
                default -> c.execSnap < 0;
            };
            if (!first) {
                c.xtrig.add(x);
            } else if (x[0] == T_MACRO) {
                c.execMacro = x[1];
            } else if (x[0] == T_CUE) {
                c.execList = x[1];
                c.execCue = x[2];
            } else {
                c.execSnap = x[1];
            }
        }
    }

    private static boolean same(int[] a, int[] b) {
        return a[0] == b[0] && a[1] == b[1] && a[2] == b[2];
    }

    /** One trigger as text: "Macro 5", "Cue 2/3", "Snapshot 4". */
    public String name(int[] x) {
        return switch (x[0]) {
            case T_MACRO -> "Macro " + x[1];
            case T_CUE -> "Cue " + x[1] + "/" + DeskEngine.cueName(x[2]);
            default -> "Snapshot " + x[1];
        };
    }

    /** The trigger display of a cue as one line ("Macro 5, Macro 6, Cue 2/3, Go After Loop"), for the About display and the tests. */
    public String triggerList(Cue c) {
        List<String> p = new ArrayList<>();
        trigs(c).forEach(x -> p.add(name(x)));
        if (c.goAfterLoop) {
            p.add("Go After Loop");
        }
        return String.join(", ", p);
    }

    public String triggerList(int sub) {
        List<String> p = new ArrayList<>();
        subTrig.getOrDefault(sub, List.of()).forEach(x -> p.add(name(x)));
        return String.join(", ", p);
    }

    /** The Ext Links text of the Cue List Index / PSD: M5 Q2/3 Snap 4 GAL ({@code vl} the list shown). */
    public String linkText(Cue c, int vl) {
        StringBuilder sb = new StringBuilder();
        for (int[] x : trigs(c)) {
            sb.append(switch (x[0]) {
                case T_MACRO -> "M" + x[1];
                case T_CUE -> "Q" + (x[1] == vl ? "" : x[1] + "/") + DeskEngine.cueName(x[2]);
                default -> "Snap " + x[1];
            }).append(' ');
        }
        return sb + (c.goAfterLoop ? "GAL " : "");
    }

    /**
     * {@code t[i]} is {Execute}: {@code [+ / -] Macro n / Cue l/n / Snapshot n / Go After Loop} (Eos syntax, p.609). A target and
     * number replaces the triggers of that type (more than one asks for a confirmation), {+} adds one, {-} removes one; a target
     * alone (or {- target}) removes every trigger of the type; nothing after {Execute} removes all of them. A cue ({@code c}) or a
     * submaster ({@code sub}) is edited. Returns the index after what it read.
     */
    int execute(List<String> t, int i, Cue c, int sub) {
        List<int[]> cur = c != null ? trigs(c) : new ArrayList<>(subTrig.getOrDefault(sub, List.of()));
        int j = i + 1, mode = 0;
        if (j < t.size() && t.get(j).equals("PLUS")) {
            mode = 1;
            j++;
        } else if (j < t.size() && t.get(j).equals("MINUS")) {
            mode = 2;
            j++;
        }
        if (j >= t.size() || t.get(j).equals("ENTER")) {
            if (mode == 0) {
                if (cur.size() > 1 && needConfirm("Remove all " + cur.size() + " triggers?")) {
                    return t.size();
                }
                cur.clear();
                if (c != null) {
                    c.goAfterLoop = false;
                }
                save(c, sub, cur, "Triggers removed");
            }
            return j;
        }
        String w = t.get(j);
        if (w.equals("GOAFTERLOOP")) {
            if (c == null) {
                throw new IllegalArgumentException("Go After Loop is a cue trigger");
            }
            c.goAfterLoop = mode != 2;
            e.message = "Go After Loop " + (c.goAfterLoop ? "on" : "off");
            return j + 1;
        }
        if (w.equals("OOSSYNC")) {
            throw new IllegalArgumentException("OOS Sync belongs to a cue list: Cue l / Execute OOS Sync");
        }
        int type, next;
        int[] val = null;
        if (w.equals("CUE")) {
            type = T_CUE;
            if (j + 1 < t.size() && DeskEngine.isNumber(t.get(j + 1))) {
                next = e.cueRef(t, j + 1);
                val = new int[] {type, e.refList, e.refKey};
            } else {
                next = j + 1;
            }
        } else if (w.equals("SNAPSHOT")) {
            type = T_SNAP;
            next = j + 1;
            if (next < t.size() && DeskEngine.isNumber(t.get(next))) {
                val = new int[] {type, (int) DeskEngine.number(t, next), 0};
                next++;
            }
        } else if (w.equals("MACRO") || DeskEngine.isNumber(w)) {
            type = T_MACRO;
            next = w.equals("MACRO") ? j + 1 : j;
            if (next < t.size() && DeskEngine.isNumber(t.get(next))) {
                val = new int[] {type, (int) DeskEngine.number(t, next), 0};
                next++;
            }
        } else {
            throw new IllegalArgumentException("Execute: Macro, Cue, Snapshot or Go After Loop");
        }
        final int ty = type;
        long ofType = cur.stream().filter(x -> x[0] == ty).count();
        if (val == null) {
            if (mode == 1) {
                throw new IllegalArgumentException("Execute + " + T_NAMES[type] + ": which one?");
            }
            if (ofType > 1 && mode == 0 && needConfirm("Remove " + ofType + " " + T_NAMES[type] + " triggers?")) {
                return t.size();
            }
            cur.removeIf(x -> x[0] == ty);
            save(c, sub, cur, T_NAMES[type] + " triggers removed");
            return next;
        }
        final int[] v = val;
        if (mode == 0) {
            if (ofType > 1 && needConfirm("Replace " + ofType + " " + T_NAMES[type] + " triggers with " + name(v) + "?")) {
                return t.size();
            }
            cur.removeIf(x -> x[0] == ty);
            cur.add(v);
        } else if (mode == 1) {
            if (cur.stream().noneMatch(x -> same(x, v))) {
                cur.add(v);
            }
        } else {
            cur.removeIf(x -> same(x, v));
        }
        save(c, sub, cur, "Triggers");
        return next;
    }

    private boolean needConfirm(String what) {
        if (e.confirmed) {
            return false;
        }
        e.confirmLine = new ArrayList<>(e.lastLine);
        e.message = what + " [Enter] to confirm";
        return true;
    }

    private void save(Cue c, int sub, List<int[]> cur, String what) {
        if (c != null) {
            store(c, cur);
            e.message = what + ": " + (triggerList(c).isEmpty() ? "none" : triggerList(c));
        } else if (cur.isEmpty()) {
            subTrig.remove(sub);
            e.message = what + ": none";
        } else {
            subTrig.put(sub, cur);
            e.message = "Sub " + (sub + 1) + " " + what.toLowerCase() + ": " + triggerList(sub);
        }
    }

    /** [Cue] l [/] {Execute} ...: a cue list's triggers: {Cue} n (executes list n with it) and {OOS Sync}. */
    void listExecute(int l, List<String> t, int i) {
        int j = i + 1, mode = 0;
        if (j < t.size() && t.get(j).equals("PLUS")) {
            mode = 1;
            j++;
        } else if (j < t.size() && t.get(j).equals("MINUS")) {
            mode = 2;
            j++;
        }
        List<Integer> cur = listExec.computeIfAbsent(l, k -> new ArrayList<>());
        if (j >= t.size()) {
            if (cur.size() > 1 && needConfirm("Remove all " + cur.size() + " executed lists?")) {
                return;
            }
            cur.clear();
            e.message = "Cue List " + l + ": triggers removed";
        } else if (t.get(j).equals("OOSSYNC")) {
            e.toggleListProp(l, L_OOS);
            e.message = "Cue List " + l + ": OOS Sync " + (e.listProp(l, L_OOS) ? "on" : "off");
        } else if (t.get(j).equals("CUE")) {
            if (j + 1 >= t.size() || !DeskEngine.isNumber(t.get(j + 1))) {
                cur.clear();
                e.message = "Cue List " + l + ": executed lists removed";
            } else {
                int m = (int) DeskEngine.number(t, j + 1);
                if (m == l) {
                    throw new IllegalArgumentException("a cue list cannot execute itself");
                }
                if (mode == 0) {
                    cur.clear();
                }
                if (mode == 2) {
                    cur.remove(Integer.valueOf(m));
                } else if (!cur.contains(m)) {
                    cur.add(m);
                }
                e.message = "Cue List " + l + " executes " + (cur.isEmpty() ? "no list" : "list " + cur);
            }
        } else {
            throw new IllegalArgumentException("a cue list executes Cue (a list) or OOS Sync");
        }
        if (cur.isEmpty()) {
            listExec.remove(l);
        }
    }

    /** The key of a cue in a list, or -1. */
    private int keyOf(Cue c, int l) {
        TreeMap<Integer, Cue> m = e.lists.get(l);
        if (m != null) {
            for (var en : m.entrySet()) {
                if (en.getValue() == c) {
                    return en.getKey();
                }
            }
        }
        return -1;
    }

    /** A cue ran: its triggers fire (macros run on the next tick), then the lists its list executes play the cue of the same number. */
    void fire(Cue c, int fromList) {
        int key = keyOf(c, fromList);
        for (int[] x : trigs(c)) {
            fire1(x, fromList, c);
        }
        List<Integer> ex = listExec.get(fromList);
        if (ex != null && key >= 0) {
            for (int m : List.copyOf(ex)) {
                TreeMap<Integer, Cue> lm = e.lists.get(m);
                if (lm == null || lm.isEmpty()) {
                    continue;
                }
                Integer hit = lm.containsKey(key) ? Integer.valueOf(key) : null;
                if (hit == null && e.listProp(m, L_OOS) && !inSeq) {
                    hit = lm.ceilingKey(key); // {OOS Sync}: the earliest cue of the list from there on
                }
                if (hit != null) {
                    e.runCueOnList(m, hit, -1, -1, 0, true);
                }
            }
        }
    }

    private void fire1(int[] x, int fromList, Cue c) {
        switch (x[0]) {
            case T_MACRO -> e.queueMacro(x[1]);
            case T_CUE -> {
                if (x[2] >= 0 && x[1] >= 0 && e.lists.containsKey(x[1]) && e.lists.get(x[1]).containsKey(x[2])
                        && !(c != null && x[1] == fromList && e.lists.get(fromList).get(x[2]) == c)) {
                    e.runCueOnList(x[1], x[2], -1, -1, 0, true);
                }
            }
            default -> {
                if (e.snapshots.containsKey(x[1])) {
                    e.recallSnapshot(e.snapshots.get(x[1]));
                }
            }
        }
    }

    /** Submasters whose level came up from nothing fire their triggers (called every tick). */
    void tickSubs() {
        for (var en : subTrig.entrySet()) {
            int s = en.getKey();
            boolean up = e.subLevel[s] > 0 || e.subBump[s];
            boolean was = subWasUp.getOrDefault(s, false);
            subWasUp.put(s, up);
            if (up && !was) {
                for (int[] x : List.copyOf(en.getValue())) {
                    fire1(x, -1, null);
                }
            }
        }
    }

    // ---- Page Subs (Element 2: hold {Page Subs}, press a bump button) ----

    public boolean pageSubsOn;

    /** A bump button while {Page Subs} is on: bump n goes to fader page n (two pages). True when it took the press. */
    public boolean pageSubsBump(int strip) {
        if (!pageSubsOn) {
            return false;
        }
        return pageSubsGo(strip % 20 + 1);
    }

    boolean pageSubsGo(int n) {
        if (n < 1 || n > 2) {
            e.message = "Page Subs: bump 1 or 2";
            return true;
        }
        e.faderMode = 2 + n;
        pageSubsOn = false;
        e.message = "Faders: " + DeskEngine.FADER_MODES[e.faderMode];
        return true;
    }

    // ---- Effect Status overrides ----

    /** The effect the encoders edit (Rate, Size, Shape, Axis), -1 none, and the selection it was picked under. */
    public int fxSel = -1;
    private int fxSelHash;
    /** The Shape encoder edits the vertical form ({Mode} toggles it). */
    public boolean fxVertical;
    /** Effects the next Record / Update stores with {Restart Effect} (true) or without it (false). */
    public final java.util.Map<Integer, Boolean> restartMan = new java.util.TreeMap<>();
    static final String[] OV_NAMES = {"Rate", "Size", "H Form", "V Form", "Axis"};
    static final String[] ATTR_NAMES = {"Bounce", "Reverse", "Positive", "Negative", "Random Group", "Random Rate", "Continuous", "Repeat on Go",
        "Build", "Break Mode", "Bounce Channels", "Forward"};

    public void fxSelect(int n) {
        fxSel = n;
        fxSelHash = Arrays.hashCode(e.selection);
    }

    private boolean fxRunning(int n) {
        return e.fx.running.stream().anyMatch(r -> r.effect() == n && r.stopAt() < 0);
    }

    /** Whether the four encoders are the Effect Status ones (Rate, Size, Shape, Axis). */
    public boolean fxEncOn() {
        return fxSel >= 0 && fxRunning(fxSel) && Arrays.hashCode(e.selection) == fxSelHash;
    }

    public String fxEncName(int i) {
        return i == 0 ? "Rate" : i == 1 ? "Size" : i == 2 ? (fxVertical ? "V Form" : "H Form") : "Axis";
    }

    /** The value an encoder shows (percent, degrees for Axis). */
    public int fxEncValue(int i) {
        int what = i == 0 ? Effects.OV_RATE : i == 1 ? Effects.OV_SIZE : i == 2 ? (fxVertical ? Effects.OV_VFORM : Effects.OV_HFORM) : Effects.OV_AXIS;
        for (Effects.Run r : e.fx.running) {
            if (r.effect() == fxSel && r.stopAt() < 0) {
                int v = e.fx.overrideFor(r, r.chans().length > 0 ? r.chans()[0] : 0)[what];
                return v == Effects.UNSET ? (what == Effects.OV_AXIS ? 0 : 100) : v;
            }
        }
        return what == Effects.OV_AXIS ? 0 : 100;
    }

    /** An encoder turned while an effect is selected; true when it took it. */
    boolean fxEncoder(int i, int delta) {
        if (i > 3 || !fxEncOn()) {
            return false;
        }
        int what = i == 0 ? Effects.OV_RATE : i == 1 ? Effects.OV_SIZE : i == 2 ? (fxVertical ? Effects.OV_VFORM : Effects.OV_HFORM) : Effects.OV_AXIS;
        int v = fxEncValue(i) + delta;
        v = what == Effects.OV_AXIS ? Math.max(-180, Math.min(180, v)) : Math.max(0, Math.min(2000, v));
        e.fx.override(fxSel, null, what, v);
        e.message = "Effect " + fxSel + " " + fxEncName(i) + " " + v + (what == Effects.OV_AXIS ? "\u00b0" : "%");
        return true;
    }

    /** The verb tokens of the Effect Status softkeys. */
    boolean fxVerb(String k) {
        return k.equals("RATE") || k.equals("FXSIZE") || k.equals("FXHFORM") || k.equals("FXVFORM") || k.equals("FXAXIS") || k.equals("FXATTRS")
                || k.equals("FXRESTART");
    }

    /**
     * {@code [chans] Effect n {Rate} / {Size} / {H Form} / {V Form} / {Axis} [value]}: an override of the running effect (a value of its
     * own on the channels typed, else on the whole effect; no value takes it off); {Attributes} k toggles attribute k of the running
     * effect; {Restart Effect} makes the next Record / Update store the effect with the restart flag.
     */
    void fxStatus(List<String> t, int effect, int[] sel, int n) {
        String verb = t.get(effect + 2);
        if (!fxRunning(n)) {
            throw new IllegalArgumentException("effect " + n + " is not running");
        }
        fxSelect(n);
        int[] chans = effect > 0 && sel.length > 0 ? sel : null;
        String where = chans == null ? "" : " on " + DeskEngine.channelRange(chans);
        if (verb.equals("FXRESTART")) {
            boolean on = !restartMan.getOrDefault(n, hasRestart(n));
            restartMan.put(n, on);
            e.message = "Effect " + n + ": Restart Effect " + (on ? "on" : "off") + " (Record or Update stores it with the cue)";
            return;
        }
        if (verb.equals("FXATTRS")) {
            if (effect + 3 >= t.size()) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < ATTR_NAMES.length; i++) {
                    sb.append(sb.isEmpty() ? "" : ", ").append(i + 1).append(' ').append(ATTR_NAMES[i]);
                }
                e.message = "Attributes: " + sb;
                return;
            }
            int k = (int) DeskEngine.number(t, effect + 3);
            if (k < 1 || k > ATTR_NAMES.length) {
                throw new IllegalArgumentException("attribute 1-" + ATTR_NAMES.length);
            }
            int flag = 1 << (k - 1);
            int hit = 0;
            for (Effects.Run r : List.copyOf(e.fx.running)) {
                if (r.effect() == n && r.stopAt() < 0) {
                    Effects.Run own = e.fx.own(r);
                    Effects.Effect se = e.fx.settings(own);
                    se.attrs = Effects.toggleAttr(se.attrs, flag);
                    e.fx.attrOv.add(own);
                    hit++;
                }
            }
            e.message = "Effect " + n + " " + ATTR_NAMES[k - 1] + " override (" + hit + " run" + (hit == 1 ? "" : "s") + ", stored by Record / Update)";
            return;
        }
        int what = switch (verb) {
            case "RATE" -> Effects.OV_RATE;
            case "FXSIZE" -> Effects.OV_SIZE;
            case "FXHFORM" -> Effects.OV_HFORM;
            case "FXVFORM" -> Effects.OV_VFORM;
            default -> Effects.OV_AXIS;
        };
        int v = Effects.UNSET;
        if (effect + 3 < t.size()) {
            boolean neg = t.get(effect + 3).equals("MINUS");
            int ni = effect + 3 + (neg || t.get(effect + 3).equals("PLUS") ? 1 : 0);
            double d = DeskEngine.number(t, ni) * (neg ? -1 : 1);
            if (what == Effects.OV_AXIS) {
                if (d < -180 || d > 180) {
                    throw new IllegalArgumentException("Axis -180 to 180");
                }
            } else if (d < 0 || d > 2000) {
                throw new IllegalArgumentException(OV_NAMES[what] + " 0-2000%");
            }
            v = (int) Math.round(d);
        }
        if (e.fx.override(n, chans, what, v) == 0) {
            throw new IllegalArgumentException("effect " + n + " does not run on those channels");
        }
        e.message = "Effect " + n + where + " " + OV_NAMES[what] + (v == Effects.UNSET ? " back to the effect's" : " " + v + (what == Effects.OV_AXIS ? "\u00b0" : "%"))
                + " (a cue level override)";
    }

    /** A cell of the Effect Status display: 0 the size (with the override, "+" when only some channels have one), 1 the forms and axis. */
    public String fxCell(Effects.Run run, Effects.Effect f, int col) {
        int ch = run.chans().length > 0 ? run.chans()[0] : 0;
        int[] o = e.fx.overrideFor(run, ch);
        String plus = e.fx.channelOverrides(run) ? "+" : "";
        if (col == 0) {
            return (o[Effects.OV_SIZE] == Effects.UNSET ? f.size : f.size * o[Effects.OV_SIZE] / 100) + "%" + plus;
        }
        StringBuilder sb = new StringBuilder();
        if (o[Effects.OV_HFORM] != Effects.UNSET) {
            sb.append(" H").append(o[Effects.OV_HFORM]);
        }
        if (o[Effects.OV_VFORM] != Effects.UNSET) {
            sb.append(" V").append(o[Effects.OV_VFORM]);
        }
        if (o[Effects.OV_AXIS] != Effects.UNSET) {
            sb.append(" ").append(o[Effects.OV_AXIS]).append('\u00b0');
        }
        return sb.toString();
    }

    /** Whether the stored cue holding effect n restarts it (the current cue's flag). */
    private boolean hasRestart(int n) {
        Cue c = e.cues.get(e.current);
        return c != null && c.fxh.restart.contains(n);
    }

    /** Record / Update stores the Restart Effect choices made since. */
    void recordRestart(Cue c, int n) {
        Boolean b = restartMan.get(n);
        if (b != null) {
            if (b) {
                c.fxh.restart.add(n);
            } else {
                c.fxh.restart.remove(n);
            }
        }
    }

    // ---- Setup ----

    /** Setup > Manual Timing (tenths): Intensity Up, Intensity Down, Focus, Color, Beam; Timing Disable time; Home / Preheat presets;
     * Startup / Shutdown macros (0 none). */
    public final int[] manTime = new int[5];
    public int tdTime, homePreset, preheatPreset, startupMacro, shutdownMacro;
    public static final String[][] SETUP = {
        {"manUp", "User", "Manual Timing: Intensity Up"}, {"manDown", "User", "Manual Timing: Intensity Down"},
        {"manFocus", "User", "Manual Timing: Focus"}, {"manColor", "User", "Manual Timing: Color"}, {"manBeam", "User", "Manual Timing: Beam"},
        {"tdTime", "User", "Default Times: Timing Disable Time"},
        {"homePreset", "System", "System: Home Preset"}, {"preheatPreset", "System", "System: Preheat Preset"},
        {"startupMacro", "System", "System: Startup Macro"}, {"shutdownMacro", "System", "System: Shutdown Macro"}};
    private static final int[] MAN_STEPS = {0, 5, 10, 20, 30, 50, 80, 100, 150, 200};

    public String setupValue(String key) {
        return switch (key) {
            case "manUp" -> manTime[0] / 10F + " s";
            case "manDown" -> manTime[1] / 10F + " s";
            case "manFocus" -> manTime[2] / 10F + " s";
            case "manColor" -> manTime[3] / 10F + " s";
            case "manBeam" -> manTime[4] / 10F + " s";
            case "tdTime" -> tdTime / 10F + " s";
            case "homePreset" -> homePreset == 0 ? "Library defaults" : "Preset " + homePreset;
            case "preheatPreset" -> preheatPreset == 0 ? "None" : "Preset " + preheatPreset;
            case "startupMacro" -> startupMacro == 0 ? "None" : "Macro " + startupMacro;
            case "shutdownMacro" -> shutdownMacro == 0 ? "None" : "Macro " + shutdownMacro;
            default -> "";
        };
    }

    private static int stepOf(int v) {
        for (int x : MAN_STEPS) {
            if (x > v) {
                return x;
            }
        }
        return MAN_STEPS[0];
    }

    private int nextMacro(int n) {
        Integer k = e.macros.higherKey(n);
        return k == null ? 0 : k;
    }

    public void setupTap(String key) {
        switch (key) {
            case "manUp" -> manTime[0] = stepOf(manTime[0]);
            case "manDown" -> manTime[1] = stepOf(manTime[1]);
            case "manFocus" -> manTime[2] = stepOf(manTime[2]);
            case "manColor" -> manTime[3] = stepOf(manTime[3]);
            case "manBeam" -> manTime[4] = stepOf(manTime[4]);
            case "tdTime" -> tdTime = stepOf(tdTime);
            case "homePreset" -> homePreset = e.nextPreset(homePreset);
            case "preheatPreset" -> preheatPreset = e.nextPreset(preheatPreset);
            case "startupMacro" -> startupMacro = nextMacro(startupMacro);
            case "shutdownMacro" -> shutdownMacro = nextMacro(shutdownMacro);
            default -> { }
        }
    }

    public void resetSetup() {
        Arrays.fill(manTime, 0);
        tdTime = homePreset = preheatPreset = startupMacro = shutdownMacro = 0;
    }

    /** Setup > System > Home Preset: the home value of a parameter (the preset's, else the library default). */
    public int homeValue(int ch, int q) {
        if (homePreset > 0 && q != DeskEngine.INT) {
            int[] pv = e.palettes.get("PRESET").get(homePreset);
            if (pv != null && pv[DeskEngine.palSlot(ch, q)] >= 0) {
                return pv[DeskEngine.palSlot(ch, q)];
            }
        }
        return DeskEngine.HOME[q];
    }

    /** The preheat level a channel waits at: its own, or with the patch value "Preset" (101) the Preheat Preset's intensity. */
    public int preheatLevel(int ch) {
        int p = e.preheat[ch];
        if (p <= 100) {
            return p;
        }
        int[] pv = preheatPreset > 0 ? e.palettes.get("PRESET").get(preheatPreset) : null;
        return pv == null ? 0 : Math.max(0, pv[DeskEngine.palSlot(ch, DeskEngine.INT)]);
    }

    /** A manual intensity change from the command line: Setup > Manual Timing > Intensity Up / Down make it a fade. */
    boolean manualLevel(int[] chans, int v) {
        if (manTime[0] <= 0 && manTime[1] <= 0 || e.blind) {
            return false;
        }
        for (int ch : chans) {
            int t = v >= Math.round(e.base(ch)) ? manTime[0] : manTime[1];
            e.sneak(new int[] {ch}, v, false, t);
        }
        return true;
    }

    /** Palette values fading in on parameters (Setup > Manual Timing > Focus / Color / Beam): ch * NP + q -> {from, to, left, total}. */
    private final java.util.Map<Integer, int[]> pFade = new java.util.HashMap<>();

    /** Wraps a manual parameter change (the stage values before and after): with a manual time for the category the change fades. */
    void manualParams(int[] chans, int[][] before) {
        if (e.blind) {
            return;
        }
        for (int ch : chans) {
            for (int q = 0; q < DeskEngine.NP; q++) {
                int cat = DeskEngine.category(q);
                int tm = manTime[2 + cat];
                int now = e.progP[ch][q];
                if (tm <= 0 || now == before[ch][q] || now < 0) {
                    continue;
                }
                int from = before[ch][q] >= 0 ? before[ch][q] : Math.round(e.paramOut(ch, q));
                e.progP[ch][q] = from;
                pFade.put(ch * DeskEngine.NP + q, new int[] {from, now, tm * 2, tm * 2, from});
            }
        }
    }

    void tickFades() {
        if (pFade.isEmpty()) {
            return;
        }
        for (var it = pFade.entrySet().iterator(); it.hasNext();) {
            var en = it.next();
            int ch = en.getKey() / DeskEngine.NP, q = en.getKey() % DeskEngine.NP;
            int[] f = en.getValue();
            if (e.progP[ch][q] != f[4]) {
                it.remove(); // a new manual value took the parameter over
                continue;
            }
            f[2]--;
            int v = f[2] <= 0 ? f[1] : Math.round(f[0] + (f[1] - f[0]) * (1 - f[2] / (float) f[3]));
            e.progP[ch][q] = v;
            f[4] = v;
            if (f[2] <= 0) {
                it.remove();
            }
        }
    }

    public boolean paramFading() {
        return !pFade.isEmpty();
    }

    private boolean startupDone;

    /** The Startup Macro runs once the desk is loaded and ticking. */
    void tickStartup() {
        if (!startupDone) {
            startupDone = true;
            if (startupMacro > 0 && e.macros.containsKey(startupMacro)) {
                e.startMacro(startupMacro, true);
            }
        }
    }

    /** Power off: the Shutdown Macro runs at once (what it can do without waiting). */
    public void shutdown() {
        if (shutdownMacro > 0 && e.macros.containsKey(shutdownMacro)) {
            e.startMacro(shutdownMacro, true);
            e.runMacrosNow();
        }
    }

    /** A loaded show: the Startup Macro runs again on the next tick. */
    void loaded() {
        startupDone = false;
        pFade.clear();
        subWasUp.clear();
        fxSel = -1;
        pageSubsOn = false;
    }

    // ---- Macros: Mode, Color, Toggle Blink, Target Device ----

    /** Per macro: Mode (0 Default, 1 Background, 2 Foreground), Color (0 Dark, 1 Red, 2 Green, 3 White), blink disabled, Target (0 any
     * device, 1 this device, 2 another device: it does not run here when a cue or show control fires it). */
    public final TreeMap<Integer, int[]> macroProps = new TreeMap<>();
    public static final String[] MODE_NAMES = {"Default", "Background", "Foreground"}, COLOR_NAMES = {"Dark", "Red", "Green", "White"},
        TARGET_NAMES = {"Any device", "This device", "Another device"};

    private int[] mp(int n) {
        return macroProps.computeIfAbsent(n, k -> new int[4]);
    }

    public int macroMode(int n) {
        int[] a = macroProps.get(n);
        return a == null ? 0 : a[0];
    }

    public int macroColor(int n) {
        int[] a = macroProps.get(n);
        return a == null ? 0 : a[1];
    }

    public boolean macroBlink(int n) {
        int[] a = macroProps.get(n);
        return a == null || a[2] == 0;
    }

    public int macroTarget(int n) {
        int[] a = macroProps.get(n);
        return a == null ? 0 : a[3];
    }

    /** The properties of a macro as text for its row in the macro list: " [Background] [Red] [BD] [Target: This device]". */
    public String macroTag(int n) {
        int[] a = macroProps.get(n);
        if (a == null) {
            return "";
        }
        return (a[0] != 0 ? " [" + MODE_NAMES[a[0]] + "]" : "") + (a[1] != 0 ? " [" + COLOR_NAMES[a[1]] + "]" : "") + (a[2] != 0 ? " [BD]" : "")
                + (a[3] != 0 ? " [" + TARGET_NAMES[a[3]] + "]" : "");
    }

    /** {@code Macro n {Mode} / {Color} / {Toggle Blink} / {Target} [choice] [Enter]}; true when the line was one of these. */
    boolean macroProp(List<String> t) {
        if (t.size() < 3 || !DeskEngine.isNumber(t.get(1))) {
            return false;
        }
        String v = t.get(2);
        if (!(v.equals("MMODE") || v.equals("MCOLOR") || v.equals("MBLINK") || v.equals("MTARGET"))) {
            return false;
        }
        int n = (int) DeskEngine.number(t, 1);
        if (!e.macros.containsKey(n)) {
            throw new IllegalArgumentException("no macro " + n);
        }
        String ch = t.size() > 3 ? t.get(3) : "";
        switch (v) {
            case "MMODE" -> {
                int m = switch (ch) {
                    case "MDEF" -> 0;
                    case "MBG" -> 1;
                    case "MFG" -> 2;
                    default -> (macroMode(n) + 1) % 3;
                };
                mp(n)[0] = m;
                e.message = "Macro " + n + " mode: " + MODE_NAMES[m];
            }
            case "MCOLOR" -> {
                int c = switch (ch) {
                    case "MCDARK" -> 0;
                    case "MCRED" -> 1;
                    case "MCGREEN" -> 2;
                    case "MCWHITE" -> 3;
                    default -> (macroColor(n) + 1) % 4;
                };
                mp(n)[1] = c;
                e.message = "Macro " + n + " color: " + COLOR_NAMES[c];
            }
            case "MBLINK" -> {
                mp(n)[2] = macroBlink(n) ? 1 : 0;
                e.message = "Macro " + n + (macroBlink(n) ? " blinks while it runs" : " does not blink (BD)");
            }
            default -> {
                int g = switch (ch) {
                    case "MTANY" -> 0;
                    case "MTDEV" -> 1;
                    case "MTOTHER" -> 2;
                    default -> (macroTarget(n) + 1) % 3;
                };
                mp(n)[3] = g;
                e.message = "Macro " + n + " target: " + TARGET_NAMES[g];
            }
        }
        if (Arrays.stream(macroProps.get(n)).allMatch(x -> x == 0)) {
            macroProps.remove(n);
        }
        return true;
    }

    // ---- Update dialog ----

    /** Palette kinds (0-4) left out of the next Update ({@code [Update] [Color Palette] [Enter]} takes the target out). */
    public final TreeSet<Integer> updSkip = new TreeSet<>();

    /** What the Update would touch: one line per record target (the cue, then each palette and preset the manual data overrides). */
    public List<String> updateLines() {
        List<String> out = new ArrayList<>();
        Cue c = e.cues.get(e.current);
        int chs = 0, params = 0;
        java.util.Map<Integer, int[]> refs = new TreeMap<>();
        for (int ch = 0; ch < DeskEngine.CHANNELS; ch++) {
            boolean any = false;
            for (int slot = 0; slot <= DeskEngine.NP; slot++) {
                boolean man = slot == 0 ? e.prog[ch] >= 0 : e.progP[ch][slot - 1] >= 0;
                if (!man) {
                    continue;
                }
                any = true;
                params++;
                int ref = e.progRef[ch][slot];
                if (ref >= 0) {
                    int[] a = refs.computeIfAbsent(ref, k -> new int[2]);
                    a[0]++;
                    a[1] |= 0;
                }
            }
            chs += any ? 1 : 0;
        }
        out.add((c == null ? "No cue" : "Cue " + (e.list == 1 ? "" : e.list + "/") + DeskEngine.cueName(e.current)) + ": " + chs + " ch, " + params + " values");
        for (var en : refs.entrySet()) {
            int k = DeskEngine.refKind(en.getKey());
            out.add((updSkip.contains(k) ? "(off) " : "") + DeskEngine.PAL_NAMES[k] + " " + DeskEngine.tname(DeskEngine.refNum(en.getKey())) + ": "
                    + en.getValue()[0] + " values (reference overridden)");
        }
        return out;
    }

    /** [Update] was pressed: the dialog lists the targets; a palette kind typed with no number takes it out of the update. */
    void updateKey() {
        e.message = "Update: " + String.join("; ", updateLines());
    }

    boolean updateToggle(String kindToken) {
        int k = DeskEngine.palKind(kindToken);
        if (k < 0 || k > 4) {
            return false;
        }
        if (!updSkip.remove(k)) {
            updSkip.add(k);
        }
        e.message = "Update: " + DeskEngine.PAL_NAMES[k] + " targets " + (updSkip.contains(k) ? "left out" : "in the update");
        return true;
    }

    /** Palette kinds typed after [Update] with no number leave their targets out; returns the tokens without them. */
    List<String> takeKinds(List<String> t) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < t.size(); i++) {
            String k = t.get(i);
            boolean bare = DeskEngine.palKind(k) >= 0 && (i + 1 >= t.size() || !DeskEngine.isNumber(t.get(i + 1)));
            if (bare && updateToggle(k)) {
                continue;
            }
            out.add(k);
        }
        return out;
    }

    /** {Reset Update}: the commands after [Update] are cleared, and the targets left out come back. */
    void resetUpdate() {
        int u = e.tokens.indexOf("UPDATE");
        if (u < 0) {
            u = e.tokens.indexOf("QUICKUPDATE");
        }
        if (u >= 0) {
            while (e.tokens.size() > u + 1) {
                e.tokens.remove(e.tokens.size() - 1);
            }
        }
        updSkip.clear();
        e.message = "Update reset";
    }

    // ---- Cue list properties ----

    private final TreeMap<Integer, Integer> bgPri = new TreeMap<>();

    public int bgPriority(int l) {
        return bgPri.getOrDefault(l, 4);
    }

    public boolean phantom(int l) {
        return e.listProp(l, L_PHANTOM);
    }

    /** Cue List Properties: {Phantom} and Background Priority (1-10, default 4), cycled by a tap in the About / Index. */
    public void cycleBgPriority(int l) {
        int v = bgPriority(l) % 10 + 1;
        if (v == 4) {
            bgPri.remove(l);
        } else {
            bgPri.put(l, v);
        }
        e.message = "Cue List " + l + ": Background Priority " + v;
    }

    public void togglePhantom(int l) {
        e.toggleListProp(l, L_PHANTOM);
        e.message = "Cue List " + l + ": Phantom " + (phantom(l) ? "on (Go leaves the selected cue alone)" : "off");
    }

    // ---- keys ----

    /** Keys of this batch that act before the normal handling; true when the key was taken. */
    boolean key(String k) {
        if (pageSubsOn) {
            if (k.equals("1") || k.equals("2")) {
                return pageSubsGo(Integer.parseInt(k));
            }
            if (k.equals("ESC") || k.equals("PAGESUBS")) {
                pageSubsOn = false;
                e.message = "Page Subs off";
                return true;
            }
            pageSubsOn = false; // any other key ends the wait
        }
        switch (k) {
            case "PAGESUBS" -> {
                pageSubsOn = true;
                e.message = "Page Subs: press bump 1 or 2 (or the number)";
                return true;
            }
            case "FXMODE" -> {
                fxVertical = !fxVertical;
                e.message = "Effect encoders: Shape is the " + (fxVertical ? "vertical" : "horizontal") + " form";
                return true;
            }
            case "RESETUPD" -> {
                resetUpdate();
                return true;
            }
            case "ENTER" -> {
                if (e.macroResume(true)) {
                    return true;
                }
            }
            case "MACRO" -> {
                if (e.macroResume(false)) {
                    return true;
                }
            }
            case "ESC", "CLR" -> {
                if (e.tokens.isEmpty()) {
                    fxSel = -1;
                }
            }
            default -> { }
        }
        if (k.equals("UPDATE") && e.tokens.isEmpty() && !e.blind) {
            // the dialog opens on [Update]: the message line lists the targets
            updSkip.clear();
        }
        return false;
    }

    /** The softkeys the command line asks for in this batch (macro properties, Effect Status, triggers), else null. */
    String[][] softPages() {
        List<String> tk = e.tokens;
        if (tk.isEmpty()) {
            return null;
        }
        String last = tk.get(tk.size() - 1);
        if (tk.get(0).equals("MACRO") && tk.size() >= 2 && DeskEngine.isNumber(tk.get(1)) && e.macroEdit < 0 && !tk.contains("REC") && !tk.contains("COPY")) {
            return switch (last) {
                case "MMODE" -> new String[][] {{"MDEF", "MBG", "MFG"}};
                case "MCOLOR" -> new String[][] {{"MCRED", "MCGREEN", "MCWHITE", "MCDARK"}};
                case "MTARGET" -> new String[][] {{"MTANY", "MTDEV", "MTOTHER"}};
                default -> tk.size() == 2 ? new String[][] {{"MMODE", "MCOLOR", "MBLINK", "MTARGET", "LABEL"}} : null;
            };
        }
        if (tk.contains("EXECUTE")) {
            int sl = tk.indexOf("SLASH");
            boolean cueList = sl >= 0 && tk.indexOf("EXECUTE") == sl + 1; // Cue l / Execute: the list's triggers
            boolean sub = tk.get(0).equals("SUB");
            if (last.equals("EXECUTE") || last.equals("PLUS") || last.equals("MINUS")) {
                return cueList ? new String[][] {{"CUE", "OOSSYNC", "PLUS", "MINUS"}}
                        : sub ? new String[][] {{"MACRO", "CUE", "SNAPSHOT", "PLUS", "MINUS"}}
                        : new String[][] {{"MACRO", "CUE", "SNAPSHOT", "GOAFTERLOOP", "PLUS", "MINUS"}};
            }
            return null;
        }
        int ef = tk.indexOf("EFFECT");
        if (ef >= 0 && ef + 1 < tk.size() && DeskEngine.isNumber(tk.get(ef + 1)) && e.fxEdit < 0) {
            int n = (int) DeskEngine.number(tk, ef + 1);
            if (fxRunning(n)) {
                return new String[][] {{"RATE", "FXSIZE", "FXHFORM", "FXVFORM", "FXAXIS", "BPM"}, {"FXATTRS", "FXRESTART", "FXMODE"}};
            }
        }
        return null;
    }

    // ---- save / load ----

    void save(CompoundTag tag) {
        CompoundTag g = new CompoundTag();
        CompoundTag st = new CompoundTag();
        subTrig.forEach((s, l) -> st.putIntArray(Integer.toString(s), l.stream().flatMapToInt(x -> java.util.stream.IntStream.of(x)).toArray()));
        g.put("subTrig", st);
        CompoundTag le = new CompoundTag();
        listExec.forEach((l, m) -> le.putIntArray(Integer.toString(l), m.stream().mapToInt(Integer::intValue).toArray()));
        g.put("listExec", le);
        g.putIntArray("manTime", manTime);
        g.putIntArray("setup", new int[] {tdTime, homePreset, preheatPreset, startupMacro, shutdownMacro});
        CompoundTag mpt = new CompoundTag();
        macroProps.forEach((n, a) -> mpt.putIntArray(Integer.toString(n), a));
        g.put("macroProps", mpt);
        CompoundTag bp = new CompoundTag();
        bgPri.forEach((l, v) -> bp.putInt(Integer.toString(l), v));
        g.put("bgPri", bp);
        tag.put("gap3", g);
    }

    void load(CompoundTag tag) {
        subTrig.clear();
        listExec.clear();
        macroProps.clear();
        bgPri.clear();
        Arrays.fill(manTime, 0);
        tdTime = homePreset = preheatPreset = startupMacro = shutdownMacro = 0;
        updSkip.clear();
        restartMan.clear();
        if (!tag.contains("gap3")) {
            return;
        }
        CompoundTag g = tag.getCompound("gap3");
        CompoundTag st = g.getCompound("subTrig");
        for (String k : st.getAllKeys()) {
            int[] a = st.getIntArray(k);
            List<int[]> l = new ArrayList<>();
            for (int i = 0; i + 2 < a.length; i += 3) {
                l.add(new int[] {a[i], a[i + 1], a[i + 2]});
            }
            if (!l.isEmpty()) {
                subTrig.put(Integer.parseInt(k), l);
            }
        }
        CompoundTag le = g.getCompound("listExec");
        for (String k : le.getAllKeys()) {
            List<Integer> l = new ArrayList<>();
            for (int m : le.getIntArray(k)) {
                l.add(m);
            }
            listExec.put(Integer.parseInt(k), l);
        }
        int[] mt = g.getIntArray("manTime");
        if (mt.length == 5) {
            System.arraycopy(mt, 0, manTime, 0, 5);
        }
        int[] su = g.getIntArray("setup");
        if (su.length == 5) {
            tdTime = su[0];
            homePreset = su[1];
            preheatPreset = su[2];
            startupMacro = su[3];
            shutdownMacro = su[4];
        }
        CompoundTag mpt = g.getCompound("macroProps");
        for (String k : mpt.getAllKeys()) {
            int[] a = mpt.getIntArray(k);
            if (a.length == 4) {
                macroProps.put(Integer.parseInt(k), a);
            }
        }
        CompoundTag bp = g.getCompound("bgPri");
        for (String k : bp.getAllKeys()) {
            bgPri.put(Integer.parseInt(k), bp.getInt(k));
        }
    }
}
