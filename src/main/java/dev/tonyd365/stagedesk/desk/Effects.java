package dev.tonyd365.stagedesk.desk;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/**
 * Effects: step (channels take turns at full), absolute (a parameter steps through set values) and
 * relative (a wave added to the channels' own values, spread across them). An effect runs on the
 * channels it was applied to until it is stopped.
 */
public final class Effects {

    public static final String[] TYPES = {"Step", "Absolute", "Relative", "Linear", "Focus", "Color", "Track"};
    public static final String[] PATTERNS = {"Sine", "Ramp", "Square", "Circle", "Triangle", "Figure 8", "Custom"};
    public static final int STEP = 0, ABSOLUTE = 1, RELATIVE = 2, LINEAR = 3, FOCUS = 4, COLOR = 5, TRACK = 6, SINE = 0, RAMP = 1, SQUARE = 2, CIRCLE = 3,
        TRIANGLE = 4, FIGURE8 = 5, CUSTOM = 6;

    /** Relative effects: the plain Relative one and its Linear / Focus / Color forms. */
    public static boolean relative(int type) {
        return type >= RELATIVE && type != TRACK;
    }

    /** Effects 9001-9999 are the Focus Points' followers: effect 9000 + n points its channels at Focus Point n (moving lights that
     * follow a player). They are not in the effect list. */
    public static final int TRACK_BASE = 9000;

    public static boolean isTrack(int n) {
        return n > TRACK_BASE && n <= TRACK_BASE + 999;
    }

    /** Where a moving light must point (Pan / Tilt, 0-100) to look at Focus Point fp; {@code held} is what it had. */
    public interface Aim {
        float aim(int ch, int fp, int what, float held);
    }

    public Aim aimer;

    /** The follower of Focus Point fp, made when first used. */
    public void ensureTrack(int fp) {
        effects.computeIfAbsent(TRACK_BASE + fp, k -> {
            Effect e = new Effect();
            e.type = TRACK;
            e.attrs = CONTINUOUS;
            e.label = "Focus Point " + fp;
            return e;
        });
    }
    /** Parameter choices for an effect: intensity, then DeskEngine params; "Color" steps red/green/blue together. */
    public static final String[] PARAMS = {"Intensity", "Pan", "Tilt", "Red", "Green", "Blue", "Zoom", "Gobo", "Color"};
    public static final int P_COLOR = 8;
    static final int[][] COLORS = {{100, 0, 0}, {0, 100, 0}, {0, 0, 100}, {100, 100, 0}, {100, 0, 100}, {0, 100, 100}, {100, 100, 100}, {100, 50, 0}};

    /** Eos entry / exit modes. */
    public static final String[] ENTRY = {"Immediate", "Cascade", "Fade by Size", "Fade by Rate", "Fade by Size and Rate"};
    public static final String[] EXIT = {"Immediate", "Cascade", "Fade by Size", "Fade by Rate", "Fade by Size and Rate", "Stop and Fade",
        "Stop and Hold"};
    /** Attribute flags (Eos effect attributes). */
    public static final int BOUNCE = 1, REVERSE = 2, POSITIVE = 4, NEGATIVE = 8, RANDOM_GROUP = 16, RANDOM_RATE = 32, CONTINUOUS = 64, REPEAT_ON_GO = 128,
        /** F7: Build keeps a step's channels at their on state until the cycle ends; Break Mode scrolls a spot across a static background
         * (the channels do not wait for each other: a short tail); Bounce Channels runs the channel order forward, then reverse, on
         * alternate passes; Forward is the programmed direction (never together with Reverse). */
        BUILD = 256, BREAK_MODE = 512, BOUNCE_CHANNELS = 1024, FORWARD = 2048;

    /** Sets or clears one attribute flag; Forward and Reverse switch each other off. */
    public static int toggleAttr(int attrs, int flag) {
        boolean on = (attrs & flag) == 0;
        attrs = on ? attrs | flag : attrs & ~flag;
        if (on && flag == FORWARD) {
            attrs &= ~REVERSE;
        } else if (on && flag == REVERSE) {
            attrs &= ~FORWARD;
        }
        return attrs;
    }

    public static final class Effect {
        public int type = RELATIVE, pattern = SINE, param, size = 50, cycle = 20, steps = 4;
        /** Beats per minute set with {BPM} (0 none); editing the cycle time removes it (Eos). */
        public int bpm;
        /** Eos editor properties: label; entry / exit mode and time (tenths); grouping (0 = spread, else channels per group);
         * trail (-1 even, else 0-200 % of the cycle between groups); attribute flags; duration in cycles (0 infinite). */
        public String label = "";
        public int entry, exit, entryTime = 20, exitTime = 20, grouping, trail = -1, attrs, cycles;
        /** Random Modifier: -1 as before, 0 continuously random (a new behavior at every start), 1-9999 a fixed behavior. */
        public int randMod = -1;
        /** F3 / F4: the chart of a Step or Absolute effect, one row per step (empty: the plain steps / colour list). */
        public final List<Step> chart = new ArrayList<>();
        /** F12: ten variables (0-100) the chart's On / Off / Level can name. */
        public final int[] vars = new int[VARS];
        /** F5: the pattern graph (GRAPH_N points, -100 to 100) of a Custom pattern; null until a tool or Draw makes one. */
        public int[] graph;
    }

    public static final int VARS = 10, GRAPH_N = 32;

    /** One row of an effect chart. Step effect: channels (1-based positions in the effect, empty = all) that take this step,
     * the parameter (index in {@link #PARAMS}), Step Time (to the next step), In (fade in), Dwell (held on), Decay (fade out)
     * in tenths; On / Off states. Absolute effect: Action / Param, Step Time, Time (= in), Dwell, Level (= on). A state is a
     * number 0-100, "B" (the background value), "B+20" / "B-20" / "B/2" (from it), "V3" (variable 3) or, as a level, a
     * palette ("CP 3"). */
    public static final class Step {
        public int[] chans = new int[0];
        public int param, stepTime = 10, in, dwell, decay;
        public String on = "100", off = "0";

        public Step copy() {
            Step s = new Step();
            s.chans = chans.clone();
            s.param = param;
            s.stepTime = stepTime;
            s.in = in;
            s.dwell = dwell;
            s.decay = decay;
            s.on = on;
            s.off = off;
            return s;
        }

        boolean has(int pos) {
            return chans.length == 0 || java.util.Arrays.stream(chans).anyMatch(c -> c == pos);
        }
    }

    /** Palette lookup for a chart level such as "CP 3": value of parameter q (-1 intensity) of channel ch, or -1. */
    public interface PalLookup {
        int get(String kind, int n, int ch, int q);
    }

    public PalLookup pal = (k, n, c, q) -> -1;

    /** Who started a run: 0 the command line (manual), n > 0 cue list n, -(s + 1) submaster s. */
    public static final int MANUAL = 0;

    /** A running effect; {@code stopAt} >= 0 once it is exiting (its exit mode runs out from then); {@code src} who started it. */
    public record Run(int effect, int[] chans, long start, long stopAt, int src, Effect snap, int[] sizes) {
        public Run(int effect, int[] chans, long start, long stopAt, int src, Effect snap) {
            this(effect, chans, start, stopAt, src, snap, null);
        }

        public Run(int effect, int[] chans, long start, long stopAt, int src) {
            this(effect, chans, start, stopAt, src, null);
        }

        public Run(int effect, int[] chans, long start) {
            this(effect, chans, start, -1, MANUAL, null);
        }

        public Run(int effect, int[] chans, long start, long stopAt) {
            this(effect, chans, start, stopAt, MANUAL, null);
        }
    }

    /** F13: the settings a run plays: its own copy when a cue / sub / preset started it (effects are copied into what records
     * them, not referenced), else the effect of that number. */
    public Effect settings(Run r) {
        return r.snap() != null ? r.snap() : effects.get(r.effect());
    }

    public final TreeMap<Integer, Effect> effects = new TreeMap<>();
    public final List<Run> running = new ArrayList<>();
    public long ticks;
    /** Per source (cue list n / manual 0 / sub -(s+1)): frozen since this tick, and the playback's effect rate and size in
     * percent (Effect Rate / Effect Size faders; 100 none). The rate shifts the source's own clock. */
    private final java.util.Map<Integer, Long> frozenAt = new java.util.HashMap<>();
    private final java.util.Map<Integer, Double> clockShift = new java.util.HashMap<>();
    private final java.util.Map<Integer, Integer> sizePct = new java.util.HashMap<>();

    /** Holds every effect the source started where it is. */
    public void freeze(int src) {
        frozenAt.putIfAbsent(src, ticks);
    }

    /** Lets a frozen source run on from where it was held. */
    public void thaw(int src) {
        Long at = frozenAt.remove(src);
        if (at != null) {
            clockShift.merge(src, (double) (at - ticks), Double::sum);
        }
    }

    public boolean frozen(int src) {
        return frozenAt.containsKey(src);
    }

    /** Effect Rate fader: the source's effects run at {@code pct} percent speed (called every tick). */
    public void rate(int src, int pct) {
        if (pct != 100) {
            clockShift.merge(src, pct / 100.0 - 1, Double::sum);
        }
    }

    /** A Global Effects fader: the source's size is scaled on top of what it has (called every tick). */
    public void scaleSize(int src, int pct) {
        int now = sizePct.getOrDefault(src, 100);
        sizeOf(src, now * pct / 100);
    }

    public void sizeOf(int src, int pct) {
        if (pct == 100) {
            sizePct.remove(src);
        } else {
            sizePct.put(src, pct);
        }
    }

    /** Eos p.663: BPM as a cue level override: per run, per channel (-1: the whole run) {bpm, speed factor, elapsed at t0, t0}. The
     * effect's own step / action times are left as they are; only the speed of the running effect changes. */
    private final java.util.IdentityHashMap<Run, java.util.Map<Integer, double[]>> bpmOv = new java.util.IdentityHashMap<>();

    /** The tempo an effect plays at without an override: its BPM, else one the cycle gives (a Step effect's cycle is all its steps). */
    public static double baseBpm(Effect e) {
        return e.bpm > 0 ? e.bpm : 600.0 * (e.type == STEP ? Math.max(1, e.steps) : 1) / Math.max(1, e.cycle);
    }

    /** Sets the BPM override of the running effect {@code n} on {@code chans} (null: all of its channels). Returns how many runs took it. */
    public int overrideBpm(int n, int[] chans, double bpm) {
        int hit = 0;
        for (Run r : running) {
            Effect e = settings(r);
            if (r.effect() != n || e == null || r.stopAt() >= 0) {
                continue;
            }
            double f = bpm / baseBpm(e);
            double c = clock(r.src());
            if (chans == null) {
                java.util.Map<Integer, double[]> m = bpmOv.computeIfAbsent(r, k -> new java.util.HashMap<>());
                m.keySet().removeIf(k -> k >= 0); // the whole-effect value replaces per channel ones
                m.put(-1, new double[] {bpm, f, scaledElapsed(r, -1, c), c});
                hit++;
            } else {
                for (int ch : chans) {
                    if (java.util.Arrays.stream(r.chans()).anyMatch(x -> x == ch)) {
                        java.util.Map<Integer, double[]> m = bpmOv.computeIfAbsent(r, k -> new java.util.HashMap<>());
                        m.put(ch, new double[] {bpm, f, scaledElapsed(r, ch, c), c});
                        hit++;
                    }
                }
            }
        }
        return hit;
    }

    private double scaledElapsed(Run r, int ch, double clock) {
        java.util.Map<Integer, double[]> m = bpmOv.get(r);
        double[] o = m == null ? null : m.getOrDefault(ch, m.get(-1));
        return o == null ? clock - r.start() : o[2] + (clock - o[3]) * o[1];
    }

    /** The override of a running effect: key 0 the whole effect, key channel + 1 one channel, value the BPM (empty: none). */
    public java.util.Map<Integer, Integer> overridesOf(int n) {
        java.util.Map<Integer, Integer> out = new java.util.TreeMap<>();
        for (Run r : running) {
            java.util.Map<Integer, double[]> m = r.effect() == n && r.stopAt() < 0 ? bpmOv.get(r) : null;
            if (m != null) {
                m.forEach((k, v) -> out.put(k + 1, (int) Math.round(v[0])));
            }
        }
        return out;
    }

    /** The BPM override a channel of a running effect has (0 none). */
    public int overrideOf(Run r, int ch) {
        java.util.Map<Integer, double[]> m = bpmOv.get(r);
        double[] o = m == null ? null : m.getOrDefault(ch, m.get(-1));
        return o == null ? 0 : (int) Math.round(o[0]);
    }

    /** Whether some channels of the run, not all, have their own override (the "+" of the Effect Status display). */
    public boolean overrideSome(Run r) {
        java.util.Map<Integer, double[]> m = bpmOv.get(r);
        return m != null && !m.containsKey(-1) && !m.isEmpty();
    }

    /** Eos Effect Status overrides (p.655-658): per run, per channel (key 0 the whole run, else channel + 1) the Rate, Size, H Form,
     * V Form (percent) and Axis (degrees) this cue / sub / the hand sets over the effect's own; {@link #UNSET} keeps the effect's. */
    public static final int OV_RATE = 0, OV_SIZE = 1, OV_HFORM = 2, OV_VFORM = 3, OV_AXIS = 4, OV_N = 5, UNSET = Integer.MIN_VALUE;
    private final java.util.IdentityHashMap<Run, java.util.Map<Integer, int[]>> ovr = new java.util.IdentityHashMap<>();

    public static int[] noOverride() {
        int[] a = new int[OV_N];
        java.util.Arrays.fill(a, UNSET);
        return a;
    }

    /** Sets one override of running effect n on {@code chans} (null: the whole effect); {@code value} UNSET removes it. Returns the runs it reached. */
    public int override(int n, int[] chans, int what, int value) {
        int hit = 0;
        for (Run r : running) {
            Effect e = settings(r);
            if (r.effect() != n || e == null || r.stopAt() >= 0) {
                continue;
            }
            java.util.Map<Integer, int[]> m = ovr.computeIfAbsent(r, k -> new java.util.HashMap<>());
            if (chans == null) {
                m.computeIfAbsent(0, k -> noOverride())[what] = value;
                hit++;
            } else {
                for (int ch : chans) {
                    if (java.util.Arrays.stream(r.chans()).anyMatch(x -> x == ch)) {
                        m.computeIfAbsent(ch + 1, k -> noOverride())[what] = value;
                        hit++;
                    }
                }
            }
            m.values().removeIf(a -> java.util.Arrays.stream(a).allMatch(x -> x == UNSET));
            if (m.isEmpty()) {
                ovr.remove(r);
            }
            if (what == OV_RATE) {
                // the rate runs through the same clock as {BPM}: a factor on the effect's own tempo
                double base = baseBpm(e);
                java.util.Map<Integer, double[]> bm = bpmOv.computeIfAbsent(r, k -> new java.util.HashMap<>());
                double c = clock(r.src());
                for (int key : chans == null ? new int[] {-1} : chans) {
                    if (value == UNSET || value == 100) {
                        bm.remove(key);
                    } else {
                        double bpm = Math.max(0.01, base * value / 100.0);
                        if (key < 0) {
                            bm.keySet().removeIf(k -> k >= 0);
                        }
                        bm.put(key, new double[] {bpm, value / 100.0, scaledElapsed(r, key, c), c});
                    }
                }
                if (bm.isEmpty()) {
                    bpmOv.remove(r);
                }
            }
        }
        return hit;
    }

    /** Runs whose settings were edited by hand ({Attributes} override): Record / Update stores their own copy. */
    public final java.util.Set<Run> attrOv = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    /** The run with a settings copy of its own (so an attribute override does not change the effect), keeping its overrides. */
    public Run own(Run r) {
        if (r.snap() != null) {
            return r;
        }
        Effect se = effects.get(r.effect());
        if (se == null) {
            return r;
        }
        Run n = new Run(r.effect(), r.chans(), r.start(), r.stopAt(), r.src(), copyOf(se), r.sizes());
        for (int i = 0; i < running.size(); i++) {
            if (running.get(i) == r) {
                running.set(i, n);
            }
        }
        if (bpmOv.containsKey(r)) {
            bpmOv.put(n, bpmOv.remove(r));
        }
        if (ovr.containsKey(r)) {
            ovr.put(n, ovr.remove(r));
        }
        if (attrOv.remove(r)) {
            attrOv.add(n);
        }
        return n;
    }

    /** The overrides of the running effect n: key (0 whole, else channel + 1) to its five values. */
    public java.util.Map<Integer, int[]> overridesFull(int n) {
        java.util.Map<Integer, int[]> out = new java.util.TreeMap<>();
        for (Run r : running) {
            java.util.Map<Integer, int[]> m = r.effect() == n && r.stopAt() < 0 ? ovr.get(r) : null;
            if (m != null) {
                m.forEach((k, v) -> out.put(k, v.clone()));
            }
        }
        return out;
    }

    /** The overrides in force for a channel of a run: the whole-run ones, the channel's own over them. */
    public int[] overrideFor(Run r, int ch) {
        java.util.Map<Integer, int[]> m = ovr.get(r);
        int[] o = noOverride();
        if (m == null) {
            return o;
        }
        int[] a = m.get(0), c = m.get(ch + 1);
        for (int i = 0; i < OV_N; i++) {
            o[i] = c != null && c[i] != UNSET ? c[i] : a != null ? a[i] : UNSET;
        }
        return o;
    }

    /** Whether some channels of the run have their own override (the "+" of the Effect Status and Effect Channels displays). */
    public boolean channelOverrides(Run r) {
        java.util.Map<Integer, int[]> m = ovr.get(r);
        return m != null && m.keySet().stream().anyMatch(k -> k > 0);
    }

    private double clock(int src) {
        Long at = frozenAt.get(src);
        return (at != null ? at : ticks) + clockShift.getOrDefault(src, 0.0);
    }

    public Effects() {
        put(1, RELATIVE, SINE, 0, 50, 20, 4);
        put(2, RELATIVE, CIRCLE, 1, 30, 40, 4);
        put(3, STEP, SINE, 0, 100, 20, 4);
        put(4, ABSOLUTE, SINE, P_COLOR, 100, 30, 3);
        put(5, RELATIVE, RAMP, 0, 100, 10, 4);
        put(6, RELATIVE, SQUARE, 0, 100, 2, 4);
        for (int n = 901; n <= 910; n++) {
            builtin(n);
        }
    }

    /** Eos built-in relative effects 901+ (deleting one puts it back). */
    public static boolean isBuiltin(int n) {
        return n >= 901 && n <= 910;
    }

    private static final String[] BUILTIN_NAMES = {"Rainbow RGB", "Rainbow CMY", "Pan Circle", "Tilt Sweep", "Intensity Sine", "Intensity Ramp",
        "Intensity Square", "Zoom Sweep", "Color Chase", "Focus Circle"};

    /** (Re)creates built-in effect n. */
    public void builtin(int n) {
        int i = n - 901;
        int[] params = {P_COLOR, P_COLOR, 1, 2, 0, 0, 0, 6, P_COLOR, 1};
        int[] pat = {SINE, SINE, CIRCLE, SINE, SINE, RAMP, SQUARE, SINE, RAMP, CIRCLE};
        put(n, i == 8 ? ABSOLUTE : RELATIVE, pat[i], params[i], i < 2 ? 100 : 50, i == 0 || i == 1 ? 80 : 40, 4);
        effects.get(n).label = BUILTIN_NAMES[i];
    }

    /** A new, empty effect n (Relative sine on intensity). */
    public Effect create(int n) {
        Effect e = new Effect();
        effects.put(n, e);
        return e;
    }

    /** A copy of effect n's settings. */
    public static Effect copyOf(Effect o) {
        Effect e = new Effect();
        e.type = o.type;
        e.pattern = o.pattern;
        e.param = o.param;
        e.size = o.size;
        e.cycle = o.cycle;
        e.bpm = o.bpm;
        e.steps = o.steps;
        e.label = o.label;
        e.entry = o.entry;
        e.exit = o.exit;
        e.entryTime = o.entryTime;
        e.exitTime = o.exitTime;
        e.grouping = o.grouping;
        e.trail = o.trail;
        e.attrs = o.attrs;
        e.randMod = o.randMod;
        e.cycles = o.cycles;
        o.chart.forEach(x -> e.chart.add(x.copy()));
        System.arraycopy(o.vars, 0, e.vars, 0, VARS);
        e.graph = o.graph == null ? null : o.graph.clone();
        return e;
    }

    private void put(int n, int type, int pattern, int param, int size, int cycle, int steps) {
        Effect e = new Effect();
        e.type = type;
        e.pattern = pattern;
        e.param = param;
        e.size = size;
        e.cycle = cycle;
        e.steps = steps;
        effects.put(n, e);
    }

    /** Starts effect n on the channels (replacing it where it already runs on them). */
    public void start(int n, int[] chans) {
        start(n, chans, MANUAL);
    }

    public void start(int n, int[] chans, int src) {
        start(n, chans, src, null, 0);
    }

    /** Starts effect n with its own copy of the settings {@code snap} (null: the effect list's), {@code delay} ticks from now. */
    public void start(int n, int[] chans, int src, Effect snap, long delay) {
        start(n, chans, src, snap, delay, null);
    }

    /** G2: {@code sizes} are the elements of the channels, in order (a subgroup counts as one element), null: every channel is one. */
    public void start(int n, int[] chans, int src, Effect snap, long delay, int[] sizes) {
        running.removeIf(r -> r.effect() == n && java.util.Arrays.equals(r.chans(), chans));
        stopNow(n, chans);
        running.add(new Run(n, chans.clone(), ticks + Math.max(0, delay), -1, src, snap, sizes));
    }

    /** Takes effect n off the channels at once (no exit). */
    private void stopNow(int n, int[] chans) {
        List<Run> keep = new ArrayList<>();
        for (Run r : running) {
            if (r.effect() != n) {
                keep.add(r);
                continue;
            }
            List<Integer> left = new ArrayList<>();
            for (int c : r.chans()) {
                boolean in = false;
                for (int x : chans) {
                    in |= x == c;
                }
                if (!in) {
                    left.add(c);
                }
            }
            if (!left.isEmpty()) {
                keep.add(new Run(r.effect(), left.stream().mapToInt(Integer::intValue).toArray(), r.start(), r.stopAt(), r.src(), r.snap()));
            }
        }
        running.clear();
        running.addAll(keep);
    }

    /** Drops runs whose exit or duration has run out (called each tick). */
    public void cleanup() {
        bpmOv.keySet().removeIf(k -> !running.contains(k));
        ovr.keySet().removeIf(k -> !running.contains(k));
        attrOv.removeIf(k -> !running.contains(k));
        running.removeIf(r -> {
            Effect e = settings(r);
            if (e == null) {
                return true;
            }
            if (r.stopAt() >= 0 && e.exit != 6 && ticks - r.stopAt() >= Math.max(1, e.exitTime * 2)) {
                return true;
            }
            return e.cycles > 0 && (e.attrs & CONTINUOUS) == 0 && r.stopAt() < 0 && ticks - r.start() >= (long) e.cycles * Math.max(1, e.cycle * 2);
        });
    }

    /** Stops effect n (or all, n < 0) on the channels (or all, null): its Exit mode runs (Immediate removes it). */
    public void stop(int n, int[] chans) {
        stop(n, chans, Integer.MIN_VALUE);
    }

    /** As {@link #stop(int, int[])}, only the runs started by {@code src} (Integer.MIN_VALUE: any). */
    public void stop(int n, int[] chans, int src) {
        List<Run> keep = new ArrayList<>();
        for (Run r : running) {
            if (n >= 0 && r.effect() != n || src != Integer.MIN_VALUE && r.src() != src) {
                keep.add(r);
                continue;
            }
            Effect fe = settings(r);
            if (chans == null && fe != null && fe.exit != 0 && r.stopAt() < 0) {
                keep.add(new Run(r.effect(), r.chans(), r.start(), ticks, r.src(), r.snap(), r.sizes())); // exiting: fades / holds out in its exit time
                continue;
            }
            if (chans != null) {
                List<Integer> left = new ArrayList<>();
                for (int c : r.chans()) {
                    boolean in = false;
                    for (int x : chans) {
                        in |= x == c;
                    }
                    if (!in) {
                        left.add(c);
                    }
                }
                if (!left.isEmpty()) {
                    keep.add(new Run(r.effect(), left.stream().mapToInt(Integer::intValue).toArray(), r.start(), r.stopAt(), r.src(), r.snap()));
                }
            }
        }
        running.clear();
        running.addAll(keep);
    }

    private static double wave(int pattern, double ph) {
        ph -= Math.floor(ph);
        return switch (pattern) {
            case RAMP -> ph * 2 - 1;
            case SQUARE -> ph < 0.5 ? 1 : -1;
            case TRIANGLE -> ph < 0.5 ? ph * 4 - 1 : 3 - ph * 4;
            default -> Math.sin(ph * 2 * Math.PI);
        };
    }

    private static double wave(Effect e, double ph) {
        return e.pattern == CUSTOM && e.graph != null ? graphAt(e.graph, ph) : wave(e.pattern, ph);
    }

    /** The graph at phase ph (a cycle is 0-1), -1 to 1, interpolated between its points. */
    static double graphAt(int[] g, double ph) {
        ph -= Math.floor(ph);
        double x = ph * g.length;
        int i = (int) Math.floor(x);
        double f = x - i;
        return (g[i % g.length] * (1 - f) + g[(i + 1) % g.length] * f) / 100.0;
    }

    /** The pattern of effect e as graph points (its Custom graph, or a sample of the built-in pattern). */
    public static int[] graphOf(Effect e) {
        if (e.graph != null) {
            return e.graph;
        }
        int[] g = new int[GRAPH_N];
        for (int i = 0; i < GRAPH_N; i++) {
            double ph = (double) i / GRAPH_N;
            g[i] = (int) Math.round((e.pattern == FIGURE8 ? Math.sin(ph * 4 * Math.PI) : wave(e.pattern, ph)) * 100);
        }
        return g;
    }

    /** Eos graph tools (F5): Form n (0 sine, 1 ramp up, 2 square, 3 triangle, 4 ramp down), Scale % (all points), Size % (the
     * peak becomes that percent), Gamma g (bends the curve), Rotate % (the cycle starts that far on), Smooth n (n passes),
     * Mirror (reverses in time), Subdivide n (n repeats per cycle), Draw p v (point p, 1-based, to v). The effect gets a Custom pattern. */
    public static String tool(Effect e, String tool, double a, double b) {
        int[] g = graphOf(e).clone();
        int n = g.length;
        switch (tool) {
            case "FORM" -> {
                int f = (int) a;
                for (int i = 0; i < n; i++) {
                    double ph = (double) i / n;
                    double w = switch (f) {
                        case 1 -> ph * 2 - 1;
                        case 2 -> ph < 0.5 ? 1 : -1;
                        case 3 -> wave(TRIANGLE, ph);
                        case 4 -> 1 - ph * 2;
                        default -> Math.sin(ph * 2 * Math.PI);
                    };
                    g[i] = (int) Math.round(w * 100);
                }
            }
            case "SCALE" -> {
                for (int i = 0; i < n; i++) {
                    g[i] = clamp(g[i] * a / 100);
                }
            }
            case "SIZE" -> {
                int peak = 1;
                for (int x : g) {
                    peak = Math.max(peak, Math.abs(x));
                }
                for (int i = 0; i < n; i++) {
                    g[i] = clamp(g[i] * a / peak);
                }
            }
            case "GAMMA" -> {
                double gm = Math.max(0.1, a);
                for (int i = 0; i < n; i++) {
                    g[i] = clamp(Math.signum(g[i]) * Math.pow(Math.abs(g[i]) / 100.0, 1 / gm) * 100);
                }
            }
            case "ROTATE" -> {
                int[] o = g.clone();
                int sh = (int) Math.round(a / 100.0 * n);
                for (int i = 0; i < n; i++) {
                    g[i] = o[Math.floorMod(i + sh, n)];
                }
            }
            case "SMOOTH" -> {
                for (int pass = 0; pass < Math.max(1, (int) a); pass++) {
                    int[] o = g.clone();
                    for (int i = 0; i < n; i++) {
                        g[i] = (int) Math.round((o[Math.floorMod(i - 1, n)] + 2 * o[i] + o[(i + 1) % n]) / 4.0);
                    }
                }
            }
            case "MIRROR" -> {
                int[] o = g.clone();
                for (int i = 0; i < n; i++) {
                    g[i] = o[n - 1 - i];
                }
            }
            case "SUBDIV" -> {
                int k = Math.max(1, (int) a);
                int[] o = g.clone();
                for (int i = 0; i < n; i++) {
                    g[i] = o[(i * k) % n];
                }
            }
            case "DRAW" -> {
                int p = (int) a;
                if (p < 1 || p > n) {
                    throw new IllegalArgumentException("point 1-" + n);
                }
                g[p - 1] = clamp(b);
            }
            default -> throw new IllegalArgumentException("unknown tool " + tool);
        }
        e.graph = g;
        e.pattern = CUSTOM;
        return tool;
    }

    private static int clamp(double v) {
        return (int) Math.max(-100, Math.min(100, Math.round(v)));
    }

    /** A chart state at background value bg: a number, B, B+n, B-n, B/n or Vn. */
    private static float state(String s, float bg, Effect e) {
        if (s == null || s.isEmpty()) {
            return 0;
        }
        try {
            if (s.charAt(0) == 'V') {
                return e.vars[Math.max(1, Math.min(VARS, Integer.parseInt(s.substring(1)))) - 1];
            }
            if (s.charAt(0) == 'B') {
                if (s.length() == 1) {
                    return bg;
                }
                float n = Float.parseFloat(s.substring(2));
                return switch (s.charAt(1)) {
                    case '+' -> bg + n;
                    case '-' -> bg - n;
                    case '/' -> n == 0 ? bg : bg / n;
                    default -> bg;
                };
            }
            return Float.parseFloat(s);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static boolean paramIs(int param, int what) {
        return param == P_COLOR ? what >= DeskEngine.RED && what <= DeskEngine.BLUE : (param == 0 ? -1 : param - 1) == what;
    }

    /** F3: value of a Step chart for channel position pos (1-based) at tick t of the effect. */
    private float stepChart(Effect e, int pos, int what, float v, double t, int esize) {
        boolean build = (e.attrs & BUILD) != 0, brk = (e.attrs & BREAK_MODE) != 0;
        double total = 0;
        for (Step st : e.chart) {
            total += Math.max(1, st.stepTime * 2);
        }
        double start = 0, best = -1;
        String on = null, off = null, firstOff = null;
        for (Step st : e.chart) {
            double len = Math.max(1, st.stepTime * 2);
            if (st.has(pos) && paramIs(st.param, what) && st.param != P_COLOR) {
                firstOff = firstOff == null ? st.off : firstOff;
                double lt = t - start;
                if (lt >= 0) {
                    lt -= Math.floor(lt / total) * total;
                    double in = st.in * 2, dec = st.decay * 2, hold = st.dwell > 0 && !brk ? st.dwell * 2 : Math.max(0, len - in);
                    double f = lt < in ? lt / in : build || lt < in + hold ? 1 : lt < in + hold + dec ? 1 - (lt - in - hold) / dec : 0;
                    if (f > best) {
                        best = f;
                        on = st.on;
                        off = st.off;
                    }
                }
            }
            start += len;
        }
        if (on == null) {
            return firstOff == null ? v : state(firstOff, v, e); // before its first step the channel rests at that step's Off state
        }
        float a = state(on, v, e), b = state(off, v, e);
        return (float) (b + (a - b) * best * esize / 100.0);
    }

    /** F4: value of an Absolute chart: the row of the moment moves the parameter to its level in its Time (after its Dwell). */
    private float absChart(Effect e, int ch, int pos, int what, float v, double t, int esize) {
        double total = 0;
        for (Step st : e.chart) {
            total += Math.max(1, st.stepTime * 2);
        }
        t -= Math.floor(t / total) * total;
        java.util.List<double[]> rows = new ArrayList<>(); // {start, level}
        java.util.List<Step> ms = new ArrayList<>();
        double start = 0;
        for (Step st : e.chart) {
            double len = Math.max(1, st.stepTime * 2);
            if (st.has(pos)) {
                float lv = -1;
                int sp = st.on.indexOf(' ');
                if (sp > 0 && !st.on.startsWith("B")) {
                    lv = pal.get(st.on.substring(0, sp), Integer.parseInt(st.on.substring(sp + 1)), ch, what);
                } else if (paramIs(st.param, what)) {
                    lv = state(st.on, v, e);
                }
                if (lv >= 0) {
                    rows.add(new double[] {start, lv});
                    ms.add(st);
                }
            }
            start += len;
        }
        if (rows.isEmpty()) {
            return v;
        }
        int cur = rows.size() - 1;
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i)[0] <= t) {
                cur = i;
            }
        }
        boolean wrapped = rows.get(cur)[0] > t || cur == rows.size() - 1 && rows.get(cur)[0] > t;
        int prev = Math.floorMod(cur - 1, rows.size());
        double local = t - rows.get(cur)[0];
        double dwell = ms.get(cur).dwell * 2, time = ms.get(cur).in * 2;
        double lp = rows.get(prev)[1], lc = rows.get(cur)[1];
        double val = local < dwell ? lp : time <= 0 ? lc : lp + (lc - lp) * Math.min(1, (local - dwell) / time);
        return (float) (val * esize / 100.0);
    }

    /**
     * The value of {@code what} (-1 intensity, else a parameter) of a channel with effects applied.
     * {@code base} is the value without effects (0-100).
     */
    public float apply(int ch, int what, float base) {
        if (what != -1) {
            float v = base;
            for (Run r : running) {
                v = applyRun(r, ch, what, v);
            }
            return Math.max(0, Math.min(100, v));
        }
        // F14: intensity effects from different sources (cue lists, subs, manual) combine HTP; one source's effects stack
        java.util.Map<Integer, Float> acc = new java.util.HashMap<>();
        for (Run r : running) {
            acc.put(r.src(), applyRun(r, ch, what, acc.getOrDefault(r.src(), base)));
        }
        float v = -1;
        for (float x : acc.values()) {
            v = Math.max(v, x);
        }
        return Math.max(0, Math.min(100, acc.isEmpty() ? base : v));
    }

    private float applyRun(Run r, int ch, int what, float v) {
            Effect e = settings(r);
            if (e == null || clock(r.src()) < r.start()) {
                return v; // no such effect, or its delay has not run out
            }
            int idx = -1;
            for (int i = 0; i < r.chans().length; i++) {
                if (r.chans()[i] == ch) {
                    idx = i;
                }
            }
            if (idx < 0) {
                return v;
            }
            int nElems = r.chans().length;
            if (r.sizes() != null) {
                // G2: a subgroup is one element of the effect
                int acc = 0, el = 0;
                for (int sz : r.sizes()) {
                    if (idx < acc + sz) {
                        break;
                    }
                    acc += sz;
                    el++;
                }
                idx = el;
                nElems = r.sizes().length;
            }
            if (e.type == TRACK) {
                return (what == 0 || what == 1) && aimer != null ? aimer.aim(ch, r.effect() - TRACK_BASE, what, v) : v;
            }
            final int pos = idx + 1;
            double cyc = Math.max(1, e.cycle * 2);
            if ((e.attrs & RANDOM_RATE) != 0) {
                // F7 Random Rate: each channel runs at its own speed (70-130 % of the cycle)
                cyc *= 0.7 + Math.floorMod((long) idx * 7919L + 13 + (e.randMod < 0 ? 0 : e.randMod == 0 ? r.start() : e.randMod * 104729L), 61L) / 100.0;
            }
            double now = r.stopAt() >= 0 && e.exit == 6 ? r.stopAt() : clock(r.src()); // Stop and Hold freezes it
            if (bpmOv.containsKey(r) && !(r.stopAt() >= 0 && e.exit == 6)) {
                now = r.start() + scaledElapsed(r, ch, now);
            }
            int esize = e.size * sizePct.getOrDefault(r.src(), 100) / 100;
            int[] ovv = ovr.isEmpty() ? null : overrideFor(r, ch);
            if (ovv != null && ovv[OV_SIZE] != UNSET) {
                esize = esize * ovv[OV_SIZE] / 100; // Effect Status Size: a percent of the effect's own size
            }
            double hform = ovv != null && ovv[OV_HFORM] != UNSET ? ovv[OV_HFORM] / 100.0 : 1, vform = ovv != null && ovv[OV_VFORM] != UNSET ? ovv[OV_VFORM] / 100.0 : 1;
            double axis = ovv != null && ovv[OV_AXIS] != UNSET ? Math.toRadians(ovv[OV_AXIS]) : 0;
            // Grouping: channels in groups of n move together; Random Group shuffles the order once
            int n = nElems;
            int ord = idx;
            if ((e.attrs & RANDOM_GROUP) != 0) {
                ord = (int) Math.floorMod((long) idx * 7919L + (e.randMod > 0 ? e.randMod * 104729L : r.start()), (long) Math.max(1, n));
            }
            int grp = e.grouping > 0 ? ord / e.grouping : ord;
            int groups = e.grouping > 0 ? (n + e.grouping - 1) / e.grouping : n;
            idx = grp;
            double ph = (now - r.start()) / cyc;
            // Cascade entry: each group starts a step after the one before
            if (e.entry == 1) {
                double startAt = groups > 0 ? (double) grp / groups * cyc : 0;
                if (now - r.start() < startAt) {
                    return v;
                }
            }
            boolean bch = (e.attrs & BOUNCE_CHANNELS) != 0 && Math.floorMod((long) Math.floor(ph), 2L) == 1;
            if ((e.attrs & BOUNCE) != 0) {
                double f = ph - Math.floor(ph);
                ph = Math.floor(ph) + (((long) Math.floor(ph * 2)) % 2 == 0 ? f * 2 : 2 - f * 2) / 2;
            }
            if ((e.attrs & REVERSE) != 0) {
                ph = -ph;
            }
            // amplitude: Fade by Size in (entry) and out (exit)
            double amp = 1;
            if ((e.entry == 2 || e.entry == 4) && e.entryTime > 0) {
                amp = Math.min(1, (now - r.start()) / (e.entryTime * 2.0));
            }
            if (r.stopAt() >= 0 && e.exit != 6 && e.exit != 0) {
                amp *= Math.max(0, 1 - (ticks - r.stopAt()) / Math.max(1.0, e.exitTime * 2.0));
            }
            boolean color = e.param == P_COLOR;
            int target = e.param == 0 ? -1 : color ? -2 : e.param - 1;
            if (!e.chart.isEmpty() && (e.type == STEP || e.type == ABSOLUTE)) {
                double tt = now - r.start();
                if (tt < 0) {
                    return v;
                }
                v = e.type == STEP ? stepChart(e, pos, what, v, tt, esize) : absChart(e, ch, pos, what, v, tt, esize);
                return v;
            }
            switch (e.type) {
                case STEP -> {
                    if (what == -1) {
                        int ns = Math.max(1, e.steps);
                        int step = (int) Math.floorMod((long) Math.floor(ph * ns), (long) ns);
                        int slot = idx % ns;
                        if (bch) {
                            slot = ns - 1 - slot;
                        }
                        if ((e.attrs & BREAK_MODE) != 0) {
                            // a spot scrolling over a static background: it fades from one channel to the next, no waiting
                            double head = Math.floorMod((long) Math.floor(ph * ns), (long) ns) + (ph * ns - Math.floor(ph * ns));
                            double dist = Math.abs(head - (slot + 0.5));
                            dist = Math.min(dist, ns - dist);
                            v = (float) (esize * Math.max(0, 1 - dist));
                        } else if ((e.attrs & BUILD) != 0) {
                            v = slot <= step ? esize : 0; // channels stay on until the cycle starts over
                        } else {
                            v = slot == step ? esize : 0;
                        }
                    }
                }
                case ABSOLUTE -> {
                    int step = (int) Math.floor(ph * e.steps) % Math.max(1, e.steps);
                    if (color && what >= DeskEngine.RED && what <= DeskEngine.BLUE) {
                        int s2 = (step + idx) % COLORS.length;
                        v = COLORS[s2][what - DeskEngine.RED] * esize / 100F;
                    } else if (target == what) {
                        v = (float) ((step + idx) % e.steps) / Math.max(1, e.steps - 1) * esize;
                    }
                }
                default -> {
                    // Trail: Even spreads the groups over one cycle; else trail % of a cycle between groups
                    int ridx = bch ? groups - 1 - idx : idx;
                    double spread = groups > 1 ? (e.trail < 0 ? (double) ridx / groups : ridx * e.trail / 100.0 / groups) : 0;
                    boolean pt = (what == DeskEngine.PAN || what == DeskEngine.TILT) && (target == DeskEngine.PAN || target == DeskEngine.TILT);
                    if (pt && (e.pattern == CIRCLE || e.pattern == FIGURE8 || e.pattern == CUSTOM && e.type == FOCUS)) {
                        // a path in pan and tilt: circle, figure of eight, or the drawn graph (tilt a quarter cycle later)
                        double a = (ph + spread) * 2 * Math.PI;
                        double h, vv;
                        if (e.pattern == CIRCLE) {
                            h = Math.sin(a);
                            vv = Math.cos(a);
                        } else if (e.pattern == FIGURE8) {
                            h = Math.sin(a);
                            vv = Math.sin(2 * a);
                        } else {
                            h = graphAt(e.graph == null ? graphOf(e) : e.graph, ph + spread);
                            vv = graphAt(e.graph == null ? graphOf(e) : e.graph, ph + spread + 0.25);
                        }
                        h *= hform;
                        vv *= vform;
                        // Axis turns the path round the centre
                        double hr = h * Math.cos(axis) - vv * Math.sin(axis), vr = h * Math.sin(axis) + vv * Math.cos(axis);
                        v += (float) ((what == DeskEngine.PAN ? hr : vr) * esize / 2 * amp);
                    } else if (target == what || color && what >= DeskEngine.RED && what <= DeskEngine.BLUE
                            || axis != 0 && (target == DeskEngine.PAN || target == DeskEngine.TILT) && (what == DeskEngine.PAN || what == DeskEngine.TILT)) {
                        double off = color ? (what - DeskEngine.RED) / 3.0 : 0;
                        double w = wave(e, ph + spread + off);
                        // H / V Form: above 100 % the wave goes squarer (it saturates), below it flattens
                        double form = what == DeskEngine.TILT ? vform : hform;
                        w = Math.max(-1, Math.min(1, w * form));
                        if (axis != 0 && (what == DeskEngine.PAN || what == DeskEngine.TILT)) {
                            // Axis: the line the effect moves along in pan / tilt; 0 degrees is the effect's own parameter
                            w *= (what == target) ? Math.cos(axis) : Math.sin(axis);
                        }
                        if ((e.attrs & POSITIVE) != 0) {
                            w = (w + 1) / 2; // only above the channel's own value
                        } else if ((e.attrs & NEGATIVE) != 0) {
                            w = (w - 1) / 2; // only below it
                        }
                        v += (float) (w * esize / 2 * amp * ((e.attrs & (POSITIVE | NEGATIVE)) != 0 ? 2 : 1));
                    }
                }
            }
        return v;
    }

    /** Every channel an effect runs on, as {channel, effect}, by channel. */
    public List<int[]> channelRows() {
        List<int[]> r = new ArrayList<>();
        for (Run run : running) {
            for (int c : run.chans()) {
                r.add(new int[] {c, run.effect()});
            }
        }
        r.sort((a, b) -> a[0] != b[0] ? a[0] - b[0] : a[1] - b[1]);
        return r;
    }

    public boolean active() {
        return !running.isEmpty();
    }

    /** An effect's settings, chart, variables and graph as a tag (also how a cue / sub / preset keeps its copy). */
    public static CompoundTag toTag(Effect e) {
        CompoundTag c = new CompoundTag();
        c.putIntArray("a", new int[] {e.type, e.pattern, e.param, e.size, e.cycle, e.steps, e.entry, e.exit, e.entryTime, e.exitTime, e.grouping,
            e.trail, e.attrs, e.cycles});
        if (e.bpm > 0) {
            c.putInt("bpm", e.bpm);
        }
        if (e.randMod != -1) {
            c.putInt("rm", e.randMod);
        }
        c.putString("label", e.label);
        ListTag rows = new ListTag();
        for (Step st : e.chart) {
            CompoundTag r = new CompoundTag();
            r.putIntArray("chans", st.chans);
            r.putIntArray("t", new int[] {st.param, st.stepTime, st.in, st.dwell, st.decay});
            r.putString("on", st.on);
            r.putString("off", st.off);
            rows.add(r);
        }
        c.put("chart", rows);
        c.putIntArray("vars", e.vars);
        if (e.graph != null) {
            c.putIntArray("graph", e.graph);
        }
        return c;
    }

    public static Effect fromTag(CompoundTag c) {
        Effect e = new Effect();
        int[] a = c.getIntArray("a");
        if (a.length == 14) {
            e.type = a[0];
            e.pattern = a[1];
            e.param = a[2];
            e.size = a[3];
            e.cycle = a[4];
            e.steps = a[5];
            e.entry = a[6];
            e.exit = a[7];
            e.entryTime = a[8];
            e.exitTime = a[9];
            e.grouping = a[10];
            e.trail = a[11];
            e.attrs = a[12];
            e.cycles = a[13];
        }
        e.label = c.getString("label");
        e.bpm = c.getInt("bpm");
        e.randMod = c.contains("rm") ? c.getInt("rm") : -1;
        for (Tag t : c.getList("chart", Tag.TAG_COMPOUND)) {
            CompoundTag r = (CompoundTag) t;
            Step st = new Step();
            st.chans = r.getIntArray("chans");
            int[] b = r.getIntArray("t");
            if (b.length == 5) {
                st.param = b[0];
                st.stepTime = b[1];
                st.in = b[2];
                st.dwell = b[3];
                st.decay = b[4];
            }
            st.on = r.getString("on");
            st.off = r.getString("off");
            e.chart.add(st);
        }
        int[] vs = c.getIntArray("vars");
        System.arraycopy(vs, 0, e.vars, 0, Math.min(vs.length, VARS));
        e.graph = c.contains("graph") ? c.getIntArray("graph") : null;
        return e;
    }

    public void save(CompoundTag tag) {
        CompoundTag ef = new CompoundTag();
        effects.forEach((n, e) -> ef.putIntArray(Integer.toString(n), new int[] {e.type, e.pattern, e.param, e.size, e.cycle, e.steps,
            e.entry, e.exit, e.entryTime, e.exitTime, e.grouping, e.trail, e.attrs, e.cycles}));
        tag.put("effects", ef);
        CompoundTag rm = new CompoundTag();
        effects.forEach((n, e) -> {
            if (e.randMod != -1) {
                rm.putInt(Integer.toString(n), e.randMod);
            }
        });
        tag.put("fxRand", rm);
        CompoundTag bp = new CompoundTag();
        effects.forEach((n, e) -> {
            if (e.bpm > 0) {
                bp.putInt(Integer.toString(n), e.bpm);
            }
        });
        tag.put("fxBpm", bp);
        CompoundTag ex = new CompoundTag();
        effects.forEach((n, e) -> {
            if (e.chart.isEmpty() && e.graph == null && java.util.Arrays.stream(e.vars).allMatch(x -> x == 0)) {
                return;
            }
            CompoundTag c = new CompoundTag();
            ListTag rows = new ListTag();
            for (Step st : e.chart) {
                CompoundTag r = new CompoundTag();
                r.putIntArray("chans", st.chans);
                r.putIntArray("t", new int[] {st.param, st.stepTime, st.in, st.dwell, st.decay});
                r.putString("on", st.on);
                r.putString("off", st.off);
                rows.add(r);
            }
            c.put("chart", rows);
            c.putIntArray("vars", e.vars);
            if (e.graph != null) {
                c.putIntArray("graph", e.graph);
            }
            ex.put(Integer.toString(n), c);
        });
        tag.put("fxCharts", ex);
        CompoundTag fl = new CompoundTag();
        effects.forEach((n, e) -> fl.putString(Integer.toString(n), e.label));
        tag.put("fxLabels", fl);
        ListTag rl = new ListTag();
        for (Run r : running) {
            CompoundTag c = new CompoundTag();
            c.putInt("fx", r.effect());
            c.putIntArray("chans", r.chans());
            c.putLong("start", r.start());
            c.putLong("stopAt", r.stopAt());
            c.putInt("src", r.src());
            if (r.sizes() != null) {
                c.putIntArray("sizes", r.sizes());
            }
            if (r.snap() != null) {
                c.put("snap", toTag(r.snap()));
            }
            rl.add(c);
        }
        tag.put("fxRunning", rl);
        tag.putLong("fxTicks", ticks);
    }

    public void load(CompoundTag tag) {
        if (!tag.contains("effects", Tag.TAG_COMPOUND)) {
            return;
        }
        effects.clear();
        CompoundTag ef = tag.getCompound("effects");
        for (String k : ef.getAllKeys()) {
            int[] a = ef.getIntArray(k);
            if (a.length == 6 || a.length == 14) {
                put(Integer.parseInt(k), a[0], a[1], a[2], a[3], a[4], a[5]);
                Effect fe = effects.get(Integer.parseInt(k));
                if (a.length == 14) {
                    fe.entry = a[6];
                    fe.exit = a[7];
                    fe.entryTime = a[8];
                    fe.exitTime = a[9];
                    fe.grouping = a[10];
                    fe.trail = a[11];
                    fe.attrs = a[12];
                    fe.cycles = a[13];
                }
                fe.label = tag.getCompound("fxLabels").getString(k);
                fe.randMod = tag.getCompound("fxRand").contains(k) ? tag.getCompound("fxRand").getInt(k) : -1;
            }
        }
        CompoundTag fb = tag.getCompound("fxBpm");
        for (String k : fb.getAllKeys()) {
            Effect fe = effects.get(Integer.parseInt(k));
            if (fe != null) {
                fe.bpm = fb.getInt(k);
            }
        }
        CompoundTag ex = tag.getCompound("fxCharts");
        for (String k : ex.getAllKeys()) {
            Effect fe = effects.get(Integer.parseInt(k));
            if (fe == null) {
                continue;
            }
            CompoundTag c = ex.getCompound(k);
            for (Tag t : c.getList("chart", Tag.TAG_COMPOUND)) {
                CompoundTag r = (CompoundTag) t;
                Step st = new Step();
                st.chans = r.getIntArray("chans");
                int[] a = r.getIntArray("t");
                if (a.length == 5) {
                    st.param = a[0];
                    st.stepTime = a[1];
                    st.in = a[2];
                    st.dwell = a[3];
                    st.decay = a[4];
                }
                st.on = r.getString("on");
                st.off = r.getString("off");
                fe.chart.add(st);
            }
            int[] vs = c.getIntArray("vars");
            System.arraycopy(vs, 0, fe.vars, 0, Math.min(vs.length, VARS));
            fe.graph = c.contains("graph") ? c.getIntArray("graph") : null;
        }
        running.clear();
        for (Tag t : tag.getList("fxRunning", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            running.add(new Run(c.getInt("fx"), c.getIntArray("chans"), c.getLong("start"), c.contains("stopAt") ? c.getLong("stopAt") : -1, c.getInt("src"),
                    c.contains("snap") ? fromTag(c.getCompound("snap")) : null, c.contains("sizes") ? c.getIntArray("sizes") : null));
        }
        ticks = tag.getLong("fxTicks");
    }
}
