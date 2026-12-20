package dev.tonyd365.stagedesk.desk;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/**
 * The SD-1's show and its command line: channels, patch, programmer, cue list with fades, and
 * submasters. Levels are percent (0-100). Keys are the strings in {@link DeskLayout}.
 *
 * <p>Command syntax: {@code Chan 1 Thru 10 @ Full Enter}, {@code Chan 5 + 7 @ 50 Enter},
 * {@code @ 30 Enter} (last selection), {@code Record Cue 1 Time 2.5 Enter}, {@code Record Enter}
 * (next cue), {@code Cue 3 Enter} (go to cue), {@code Cue 3 Time 5 Enter}, {@code Delete Cue 3 Enter},
 * {@code Record Sub 2 Enter}, {@code Delete Sub 2 Enter}. In patch mode {@code Chan 5 @ 101 Enter}
 * patches channel 5 to DMX address 101 ({@code @ Out} unpatches).
 *
 * <p>Also: {@code Chan 1 Thru 5 Record Group 1 Enter}, {@code Group 1 @ 70 Enter} (groups work
 * anywhere a channel list does), {@code Delete Group 1 Enter}, {@code Chan 1 Copy To 5 Enter},
 * {@code Chan 1 Move To 5 Enter}, {@code Cue 1 Copy To 4 Enter}, {@code Group 1 Move To 2 Enter},
 * {@code Sneak Enter} / {@code Chan 3 Sneak Enter} (release manual levels), Undo, and the
 * Highlight / Lowlight softkeys (selection at full, the rest dimmed).
 */
public final class DeskEngine {

    public static final int CHANNELS = 512;
    public static final int SUBS = 999;
    /** Physical faders on the deck. */
    public static final int FADERS = 40;
    /** Fade used by Back, in tenths of a second. */
    public static final int BACK_TIME = 10;

    /** Non-intensity parameters, 0-100 %; their home values. */
    /**
     * Named as on Eos: Focus is pan/tilt, so the beam size is Zoom ({@link #FOCUS} keeps its old index and
     * is the slot Theatrical calls Focus). Shutter: Strobe; Image: Gobo, Gobo Rotate, Prism; Form: Zoom, Iris, Edge, Frost.
     */
    public static final String[] PARAMS = {"Pan", "Tilt", "Red", "Green", "Blue", "Zoom", "Gobo", "Iris", "Edge", "Frost", "Strobe", "Gobo Rot", "Prism",
        "Prism Rot", "Animation", "Anim Rot", "Thrust A", "Angle A", "Thrust B", "Angle B", "Thrust C", "Angle C", "Thrust D", "Angle D", "Frame Rot"};
    public static final int NP = PARAMS.length, PAN = 0, TILT = 1, RED = 2, GREEN = 3, BLUE = 4, FOCUS = 5, GOBO = 6,
            IRIS = 7, EDGE = 8, FROST = 9, STROBE = 10, GOBOROT = 11, PRISM = 12,
            // added later, appended: shows store parameters by index
            PRISMROT = 13, ANIM = 14, ANIMROT = 15, THRUST_A = 16, ANGLE_A = 17, THRUST_B = 18, ANGLE_B = 19,
            THRUST_C = 20, ANGLE_C = 21, THRUST_D = 22, ANGLE_D = 23, FRAMEROT = 24;
    /**
     * Pushrod framing shutters (Eos frame a1, b1 ... a4, b4: blades clockwise from the top, a the counterclockwise corner).
     * The desk holds each blade as Eos Thrust and Angle; a fixture with two insertions per blade gets them worked out on output.
     * Slot code of insertion i (0 = 1a, 1 = 1b, ... 7 = 4b): PUSHROD - i.
     */
    public static final int PUSHROD = -50;
    public static boolean isPushrod(int slot) {
        return slot <= PUSHROD && slot > PUSHROD - 8;
    }
    /**
     * Strobe on a channel that is a mechanical shutter as Theatrical: Extra Lights reads it: DMX 0 closed, 255 open, 1-254 a
     * strobe of 0.5 to 10 Hz. The desk's Strobe stays as it is (0 = open, 1-100 = slow to fast); only the DMX differs.
     */
    public static final int SHUTTER_STROBE = -60;

    /** The DMX value of a {@link #SHUTTER_STROBE} channel for the desk's Strobe (0-100): the desk's 1-100 is 1 to 10 Hz. */
    public static int shutterStrobeDmx(float strobe) {
        if (strobe < 0.5F) {
            return 255;
        }
        double hz = 1 + (Math.min(100F, Math.max(1F, strobe)) - 1) * 9 / 99;
        return (int) Math.max(1, Math.min(254, Math.round(1 + (hz - 0.5) / 9.5 * 253)));
    }

    /** Framing shutter parameters: the four blades and the framing assembly's rotation. */
    public static boolean isFraming(int q) {
        return q >= THRUST_A && q <= FRAMEROT;
    }
    /** Shows saved before 1.6.0 held 7 parameters per channel. */
    static final int OLD_NP = 7;
    /** Iris 100 = open, Strobe 0 = shutter open, Gobo Rot 50 = stopped. */
    public static final int[] HOME = {50, 50, 100, 100, 100, 50, 0, 100, 50, 0, 0, 50, 0,
        0, 0, 0, 0, 50, 0, 50, 0, 50, 0, 50, 50};
    /** A DMX slot that carries intensity rather than a parameter. */
    public static final int INT = -1;
    /** A DMX slot the fixture has but the desk does not drive (always 0). */
    public static final int SPARE = -2;
    /** The slot code of the fine (low) byte of a 16-bit parameter; {@code INT} gives -99. */
    public static int fineOf(int param) {
        return -100 - param;
    }
    public static boolean isFine(int slot) {
        return slot <= -99;
    }
    /** The parameter a slot carries (INT, 0..NP-1) or SPARE: the fine byte of a parameter belongs to that parameter. */
    public static int paramOf(int slot) {
        return isFine(slot) ? -100 - slot : slot == SHUTTER_STROBE ? STROBE : isPushrod(slot) ? THRUST_A + (PUSHROD - slot) / 2 * 2 : slot;
    }
    /** Display name of a slot: "Intensity", "Spare", a parameter, or "Pan Fine". */
    public static String slotName(int slot) {
        if (slot == SPARE) {
            return "Spare";
        }
        if (isPushrod(slot)) {
            int i = PUSHROD - slot;
            return "Frame " + "ab".charAt(i % 2) + (i / 2 + 1);
        }
        int q = paramOf(slot);
        return (q == INT ? "Intensity" : q == FOCUS ? "Zoom" : PARAMS[q]) + (isFine(slot) ? " Fine" : "");
    }

    /** A fixture type: its name, the Theatrical block it matches (or null), and what each DMX slot carries. */
    /** One position of a gobo wheel: its name, the DMX values (low to high) that select it, and a picture id ("namespace:name", or empty). */
    public record GoboEntry(String name, int lo, int hi, String image) {
    }

    public record FixtureType(String name, String fixtureId, int[] slots, String maker, String model, String mode, double[][] ranges, List<GoboEntry> gobos, List<String> aliases) {
        public FixtureType(String name, String fixtureId, int[] slots, String maker, String model, String mode, double[][] ranges) {
            this(name, fixtureId, slots, maker, model, mode, ranges, List.of(), List.of());
        }

        public FixtureType(String name, String fixtureId, int[] slots, String maker, String model, String mode, double[][] ranges, List<GoboEntry> gobos) {
            this(name, fixtureId, slots, maker, model, mode, ranges, gobos, List.of());
        }

        /** The index of the gobo entry a DMX value (0-255) selects, or -1. */
        public int goboAt(int dmx) {
            for (int i = 0; i < gobos.size(); i++) {
                if (dmx >= gobos.get(i).lo() && dmx <= gobos.get(i).hi()) {
                    return i;
                }
            }
            return -1;
        }

        /** The Gobo position (0-100 %) that sends a DMX value inside entry i, as near its middle as whole percents allow. */
        public int goboPercent(int i) {
            GoboEntry g = gobos.get(i);
            int mid = (g.lo() + g.hi()) / 2, best = Math.round(mid * 100F / 255), bestD = Integer.MAX_VALUE;
            for (int pct = 0; pct <= 100; pct++) {
                int dmx = Math.round(pct * 255 / 100F);
                int d = Math.abs(dmx - mid);
                if (dmx >= g.lo() && dmx <= g.hi() && d < bestD) {
                    best = pct;
                    bestD = d;
                }
            }
            return best;
        }

        public FixtureType(String name, String fixtureId, int[] slots) {
            this(name, fixtureId, slots, "Generic", name, "", null);
        }

        /** The unit range {min, max} of a parameter on this fixture (Eos: from the fixture profile). */
        public double[] range(int q) {
            return ranges != null && q >= 0 && q < ranges.length && ranges[q] != null ? ranges[q] : unitRange(q);
        }

        /** The Patch display's type text: "Maker Model Mode". */
        public String full() {
            return maker.equals("Generic") ? name : maker + " " + model + (mode.isEmpty() ? "" : " (" + mode + ")");
        }
        /** The stable id saved shows use: maker|model|mode. */
        public String id() {
            return maker + "|" + model + "|" + mode;
        }

        /** True when the fixture sends the fine byte of a parameter (16-bit). */
        public boolean hasFine(int param) {
            for (int x : slots) {
                if (x == fineOf(param)) {
                    return true;
                }
            }
            return false;
        }

        public boolean has(int param) {
            for (int x : slots) {
                if (x == param || x == SHUTTER_STROBE && param == STROBE || isPushrod(x) && (paramOf(x) == param || paramOf(x) + 1 == param)) {
                    return true;
                }
            }
            return false;
        }
    }

    public static final List<FixtureType> BUILTIN = List.of(
        new FixtureType("Dimmer", null, new int[] {INT}),
        new FixtureType("LED Fresnel", "theatrical:fresnel", new int[] {INT, RED, GREEN, BLUE}),
        new FixtureType("LED Panel", "theatrical:led_panel", new int[] {INT, RED, GREEN, BLUE}),
        new FixtureType("Moving Light", "theatrical:moving_light", new int[] {INT, RED, GREEN, BLUE, FOCUS, PAN, TILT}),
        new FixtureType("Moving Wash", "theatrical:moving_wash", new int[] {INT, RED, GREEN, BLUE, FOCUS, PAN, TILT}),
        new FixtureType("Spot 8ch", null, new int[] {INT, PAN, TILT, RED, GREEN, BLUE, GOBO, FOCUS}),
        new FixtureType("RGB 3ch", null, new int[] {RED, GREEN, BLUE}),
        new FixtureType("Dimmer + RGB 4ch", null, new int[] {INT, RED, GREEN, BLUE}),
        new FixtureType("RGB + Dimmer 4ch", null, new int[] {RED, GREEN, BLUE, INT}),
        new FixtureType("Moving Head 5ch", null, new int[] {INT, PAN, TILT, FOCUS, GOBO}),
        new FixtureType("Spot 14ch", null, new int[] {INT, PAN, TILT, RED, GREEN, BLUE, STROBE, GOBO, GOBOROT, PRISM, FOCUS, IRIS, EDGE, FROST}),
        new FixtureType("Wash 9ch", null, new int[] {INT, PAN, TILT, RED, GREEN, BLUE, STROBE, FOCUS, FROST}),
        // the fixture library (appended: shows store the index). Ranges are {min, max} per parameter, in degrees for Pan, Tilt and Zoom.
        fx("ETC", "ColorSource PAR", "Direct", new int[] {INT, RED, GREEN, BLUE}, null),
        fx("ETC", "ColorSource Spot", "Direct", new int[] {INT, RED, GREEN, BLUE, FOCUS}, rg(FOCUS, 19, 50)),
        fx("ETC", "Source Four LED Series 3", "Direct", new int[] {INT, RED, GREEN, BLUE, STROBE}, null),
        fx("ETC", "Selador Desire D40", "Direct", new int[] {INT, RED, GREEN, BLUE}, null),
        fx("Generic", "Dimmer", "Intensity", new int[] {INT}, null),
        fx("Generic", "LED Par", "RGB", new int[] {RED, GREEN, BLUE}, null),
        fx("Generic", "LED Par", "RGBI", new int[] {INT, RED, GREEN, BLUE, STROBE}, null),
        fx("Generic", "Moving Head", "Mode 1", new int[] {PAN, TILT, INT, STROBE, GOBO, FOCUS}, rg(FOCUS, 10, 40)),
        fx("Martin", "MAC Aura", "Basic", new int[] {PAN, TILT, INT, RED, GREEN, BLUE, STROBE, FOCUS}, rg(FOCUS, 11, 58)),
        fx("Martin", "MAC Viper Profile", "Standard", new int[] {PAN, TILT, INT, STROBE, GOBO, GOBOROT, PRISM, FOCUS, IRIS, EDGE, FROST}, rg(FOCUS, 11, 42)),
        fx("Martin", "MAC Quantum Wash", "Basic", new int[] {PAN, TILT, INT, RED, GREEN, BLUE, STROBE, FOCUS}, rg(FOCUS, 8, 40)),
        fx("Robe", "Robin MMX Spot", "Mode 1", new int[] {PAN, TILT, INT, RED, GREEN, BLUE, STROBE, GOBO, GOBOROT, PRISM, FOCUS, IRIS, EDGE, FROST}, rg(FOCUS, 7, 55)),
        fx("Robe", "Robin LEDBeam 150", "Mode 1", new int[] {PAN, TILT, INT, RED, GREEN, BLUE, STROBE, FOCUS}, rg(FOCUS, 4, 60)),
        fx("Chauvet", "Rogue R2 Wash", "Mode 1", new int[] {PAN, TILT, RED, GREEN, BLUE, FOCUS, INT, STROBE}, rg(FOCUS, 8, 50)),
        fx("Chauvet", "Rogue R2 Spot", "Mode 1", new int[] {PAN, TILT, INT, STROBE, GOBO, GOBOROT, PRISM, FOCUS, IRIS, EDGE, FROST}, rg(FOCUS, 13, 28)),
        fx("Elation", "Platinum Spot 5R Pro", "Mode 1", new int[] {PAN, TILT, INT, STROBE, GOBO, GOBOROT, PRISM, FOCUS, IRIS, FROST}, rg(FOCUS, 3, 20)),
        fx("Clay Paky", "Sharpy", "Standard", new int[] {PAN, TILT, INT, STROBE, GOBO, GOBOROT, PRISM, FOCUS, FROST}, rg(FOCUS, 0.3, 3)),
        fx("Vari-Lite", "VL2600 Wash", "Mode 1", new int[] {PAN, TILT, INT, RED, GREEN, BLUE, STROBE, FOCUS}, rg(FOCUS, 14, 65)),
        fx("Vari-Lite", "VL3500 Spot", "Mode 1", new int[] {PAN, TILT, INT, RED, GREEN, BLUE, STROBE, GOBO, GOBOROT, PRISM, FOCUS, IRIS, EDGE, FROST}, rg(FOCUS, 14, 42)));

    /**
     * The fixture library: the built-in entries (fixed order, shows from before profiles store their index) followed
     * by the profiles loaded from data files, see {@link FixtureProfiles}. Replaced once, at startup.
     */
    public static volatile List<FixtureType> LIBRARY = BUILTIN;

    /** Every desk engine alive, so a new library can renumber their types (by id) without losing any. */
    private static final java.util.Set<DeskEngine> ENGINES = java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));

    /** Types a channel has in its show that the library lacks for now (channel to id): kept so they come back with the library. */
    private final TreeMap<Integer, String> lostType = new TreeMap<>();

    /**
     * Replaces the library (startup, or the client's resource reload). Every engine's channel and part types move to
     * the same fixtures by id; a type that is gone becomes a Dimmer but its id is remembered and saved, and it comes
     * back when a later library has it again.
     */
    public static void setLibrary(List<FixtureType> lib) {
        List<FixtureType> old = LIBRARY;
        LIBRARY = lib;
        synchronized (ENGINES) {
            for (DeskEngine e : ENGINES) {
                e.remapTypes(old, lib);
            }
        }
    }

    private void remapTypes(List<FixtureType> old, List<FixtureType> lib) {
        for (int c = 0; c < CHANNELS; c++) {
            String id = lostType.containsKey(c) && type[c] == 0 ? lostType.get(c) : type[c] > 0 && type[c] < old.size() ? old.get(type[c]).id() : null;
            if (id != null) {
                int i = indexOfId(id);
                type[c] = Math.max(0, i);
                if (i < 0) {
                    lostType.put(c, id);
                } else {
                    lostType.remove(c);
                }
            }
        }
        chParts.forEach((ch, ps) -> ps.forEach((pn, v) -> {
            if (v[0] > 0 && v[0] < old.size()) {
                v[0] = Math.max(0, indexOfId(old.get(v[0]).id()));
            }
        }));
    }

    /** Gobo page of the Image tool: the first visible row of entries. */
    public int goboRow;

    /** The library index of a stable id (maker|model|mode), or -1. */
    public static int indexOfId(String id) {
        List<FixtureType> lib = LIBRARY;
        for (int i = 0; i < lib.size(); i++) {
            if (lib.get(i).id().equals(id)) {
                return i;
            }
        }
        for (int i = 0; i < lib.size(); i++) { // an old id of a profile whose mode was renamed
            if (lib.get(i).aliases().contains(id)) {
                return i;
            }
        }
        return -1;
    }

    /** Fixture types a loaded show names that the library does not have (shown in the message line). */
    private final java.util.TreeSet<String> missingTypes = new java.util.TreeSet<>();

    private int resolveType(String id, int idx) {
        if (id == null || id.isEmpty()) {
            return idx;
        }
        int i = indexOfId(id);
        if (i < 0) {
            missingTypes.add(id.replace('|', ' ').trim());
        }
        return Math.max(0, i);
    }

    private static double[][] rg(int q, double min, double max) {
        double[][] r = new double[NP][];
        r[q] = new double[] {min, max};
        return r;
    }

    private static FixtureType fx(String maker, String model, String mode, int[] slots, double[][] ranges) {
        return new FixtureType(maker + " " + model + " " + mode, null, slots, maker, model, mode, ranges);
    }

    /** The manufacturers of the library, in order. */
    public static List<String> makers() {
        return LIBRARY.stream().map(FixtureType::maker).distinct().toList();
    }

    /** Encoder pages and the parameters on each (INT = intensity). */
    public static final String[] ENC_PAGES = {"Intensity", "Focus", "Color", "Shutter", "Image", "Form"};
    public static final int[][] ENC_PARAMS = {{INT}, {PAN, TILT}, {RED, GREEN, BLUE}, {THRUST_A, ANGLE_A, THRUST_B, ANGLE_B, THRUST_C, ANGLE_C, THRUST_D, ANGLE_D, FRAMEROT, STROBE},
        {GOBO, GOBOROT, PRISM, PRISMROT, ANIM, ANIMROT}, {FOCUS, IRIS, EDGE, FROST}};
    /** Encoders in the CIA. A category with more parameters is paged by pressing its key again, as Eos. */
    public static final int ENCODERS = 4;
    /** The page within the encoder category. */
    public int encSub;
    /** Eos {A>D}: the shutter encoders show every Thrust on one page and every Angle on the next. */
    public boolean shutterAD;

    /** An encoder category key: opens the category, or turns to its next page when it is open already. */
    public void encKey(int page) {
        g5.encKeyPressed();
        encSub = page == encPage ? (encSub + 1) % encPageCount() : 0;
        encPage = page;
        if (page == 3 && selection.length > 0 && hasParam(selection[0], THRUST_A)) {
            // Eos: [Shutter] shows the shutter controls when a fixture with framing shutters is selected
            mlStart = 3;
            displays.open(0, Displays.MLCTRL);
        }
    }

    static int[] newMinus(int n) {
        int[] a = new int[n];
        Arrays.fill(a, -1);
        return a;
    }

    /** F13: what a cue, a sub or a preset keeps of the effects it holds, besides the run itself: its own copy of each effect's
     * settings (effects are copied in, not referenced, so editing the effect later does not change what was recorded), the delay
     * of the effect in tenths ({@code Effect n Delay t}) and the part of the cue it belongs to ({@code Effect n Part p}). */
    public static final class FxHold {
        public final Map<Integer, Effects.Effect> copy = new TreeMap<>();
        public final Map<Integer, Integer> delay = new TreeMap<>(), part = new TreeMap<>();
        /** Eos p.663: BPM as a cue level override, key effect * 100000 + (0 the effect, else channel + 1), value the BPM. */
        public final Map<Long, Integer> bpm = new TreeMap<>();
        /** Eos Effect Status overrides (Rate, Size, H Form, V Form, Axis; Effects.UNSET none), same key as {@link #bpm}; and the effects
         * the cue restarts every time it fires ({Restart Effect}, a flag of the cue, not of the effect). */
        public final Map<Long, int[]> ov = new TreeMap<>();
        public final java.util.Set<Integer> restart = new java.util.TreeSet<>();

        public boolean isEmpty() {
            return copy.isEmpty() && delay.isEmpty() && part.isEmpty() && bpm.isEmpty() && ov.isEmpty() && restart.isEmpty();
        }

        public void copyFrom(FxHold o) {
            copy.clear();
            o.copy.forEach((k, v) -> copy.put(k, Effects.copyOf(v)));
            delay.clear();
            delay.putAll(o.delay);
            part.clear();
            part.putAll(o.part);
            bpm.clear();
            bpm.putAll(o.bpm);
            ov.clear();
            o.ov.forEach((k, v) -> ov.put(k, v.clone()));
            restart.clear();
            restart.addAll(o.restart);
        }

        public void clear() {
            copy.clear();
            delay.clear();
            part.clear();
            bpm.clear();
            ov.clear();
            restart.clear();
        }

        public CompoundTag toTag() {
            CompoundTag t = new CompoundTag();
            CompoundTag c = new CompoundTag();
            copy.forEach((k, v) -> c.put(Integer.toString(k), Effects.toTag(v)));
            t.put("copy", c);
            t.putIntArray("delay", delay.entrySet().stream().flatMapToInt(en -> java.util.stream.IntStream.of(en.getKey(), en.getValue())).toArray());
            t.putLongArray("bpm", bpm.entrySet().stream().flatMapToLong(en -> java.util.stream.LongStream.of(en.getKey(), en.getValue())).toArray());
            t.putIntArray("part", part.entrySet().stream().flatMapToInt(en -> java.util.stream.IntStream.of(en.getKey(), en.getValue())).toArray());
            if (!ov.isEmpty()) {
                CompoundTag o = new CompoundTag();
                ov.forEach((k, v) -> o.putIntArray(Long.toString(k), v));
                t.put("ov", o);
            }
            if (!restart.isEmpty()) {
                t.putIntArray("restart", restart.stream().mapToInt(Integer::intValue).toArray());
            }
            return t;
        }

        public static FxHold fromTag(CompoundTag t) {
            FxHold h = new FxHold();
            CompoundTag c = t.getCompound("copy");
            for (String k : c.getAllKeys()) {
                h.copy.put(Integer.parseInt(k), Effects.fromTag(c.getCompound(k)));
            }
            long[] bp = t.getLongArray("bpm");
            for (int i = 0; i + 1 < bp.length; i += 2) {
                h.bpm.put(bp[i], (int) bp[i + 1]);
            }
            CompoundTag oc = t.getCompound("ov");
            for (String k : oc.getAllKeys()) {
                int[] a = oc.getIntArray(k);
                if (a.length == Effects.OV_N) {
                    h.ov.put(Long.parseLong(k), a);
                }
            }
            for (int n : t.getIntArray("restart")) {
                h.restart.add(n);
            }
            int[] d = t.getIntArray("delay"), p = t.getIntArray("part");
            for (int i = 0; i + 1 < d.length; i += 2) {
                h.delay.put(d[i], d[i + 1]);
            }
            for (int i = 0; i + 1 < p.length; i += 2) {
                h.part.put(p[i], p[i + 1]);
            }
            return h;
        }
    }

    public static final class Cue {
        public final FxHold fxh = new FxHold();
        public final byte[] levels = new byte[CHANNELS];
        /** Parameter values, [channel * NP + param]. */
        public final byte[] params = homeParams();
        /** Times in tenths of a second: intensity up, down, delay; follow and hang (-1 = none). */
        public int up = 30, down = 30, delay, follow = -1, hang = -1;
        /** Mark: moves parameters of dark channels in the cue before (move in black). */
        public boolean mark, asserted;
        /** Eos {Preheat}: while this cue is pending, the channels it brings up sit at their patch preheat level. */
        public boolean preheat;
        /** Times by parameter category in tenths (-1 = the up time): focus, color, beam. */
        public int ftime = -1, ctime = -1, btime = -1;
        /** Colour path: 0 straight RGB, 1 around the hue circle. */
        public int path;
        /** CP2: a color path for single channels (channel -> path), over the cue's own. */
        public final java.util.Map<Integer, Integer> chPath = new java.util.TreeMap<>();
        /** Eos cue attributes: {Rate} 0-2000 % of every time, {Curve} on the intensity fade (-1 none), {AF/MF} AllFade,
         * {Link/Loop} the cue to load after this one (list, cue key; -1 none) and its loop count (-1 none, 0 forever),
         * the down delay ({Delay} / n, -1 = the delay). */
        public int rate = 100, curve = -1, linkList = -1, linkKey = -1, loop = -1, ddelay = -1;
        /** Multicell values this cue holds: channel * 100 + cell -> {intensity %, red, green, blue}, -1 = not held (tracks from before). */
        public final java.util.TreeMap<Integer, float[]> cells = new java.util.TreeMap<>();
        public boolean allFade;
        /** Category delays in tenths (-1 = the cue delay): focus, color, beam. */
        public int fdelay = -1, cdelay = -1, bdelay = -1;
        /** Discrete timing by channel: [ch * 4 + k] k 0 intensity, 1 focus, 2 color, 3 beam, in tenths (-1 the cue's). */
        public final int[] chTime = newMinus(CHANNELS * 4);
        /** Discrete delay by channel in tenths (-1 the cue's), for the channel's intensity and parameters. */
        public final int[] chDelay = newMinus(CHANNELS);
        /** Channel-level Assert ("a") and Mark ("M": the channel's parameters move in the dark before this cue). */
        public final boolean[] assertCh = new boolean[CHANNELS], markCh = new boolean[CHANNELS];
        /** {Scene}: the cue starts a scene (green bar in the PSD) with this name; {Execute} Macro n when the cue runs (-1). */
        public String scene = "";
        /** Cue Alert: the time (tenths) a manual Go is expected after this cue ran, -1 none (a cue with follow / hang has none). */
        public int alert = -1;
        /** Effects the cue runs: effect number and its channels. */
        public final List<int[]> fxRuns = new ArrayList<>();
        /** Effects the cue stops (effect numbers), or every cue effect ({@code stopAllFx}): effects track through cues. */
        public final List<Integer> stopFx = new ArrayList<>();
        public boolean stopAllFx;
        /** Stop All ([chan] Stop Effect Stop Effect): playing the cue stops the effects running on these channels, whoever started them. */
        public final boolean[] stopCh = new boolean[CHANNELS];
        public int execMacro = -1;
        /** More {Execute} triggers (Eos allows several per cue): {type, a, b} with type 0 macro (a), 1 cue (a list, b cue), 2 snapshot (a);
         * the first of each type is in execMacro / execCue / execSnap. {Go After Loop}: after the loops of a link / loop run out the
         * next cue goes pending (and follows with this cue's follow time). */
        public final List<int[]> xtrig = new ArrayList<>();
        public boolean goAfterLoop;
        /** {Execute} Cue l/n (the cue fires cue n of list l when it runs) and {Execute} Snapshot n (-1 none). */
        public int execList = -1, execCue = -1, execSnap = -1;
        /** Manual time ("Man": the master faders run the cue's fade), Time Disable ("TD": the next Go is a cut), {Scene End}
         * (the scene ends at this cue) and the cue's note. */
        public boolean manualTime, timeDis, sceneEnd;
        public String note = "";
        /** Block flag: the values it holds that only tracked in (shown white); removing the block takes them out again. */
        public boolean blocked;
        public final boolean[] blockedCh = new boolean[CHANNELS];
        /** Intensity Block flag ("I"): the intensities that only tracked in are held; iblockCh marks the held channels. */
        public boolean iblock;
        public final boolean[] iblockCh = new boolean[CHANNELS];
        public String label = "";
        /** Part of each channel (0 = the cue's own times) and each part's up, down, delay. */
        public final byte[] part = new byte[CHANNELS];
        public final TreeMap<Integer, int[]> parts = new TreeMap<>();
        /** Palette references of the stored values (as {@link DeskEngine#progRef}), -1 none. */
        public final int[] refs = newRefs();
        /** Eos {AutoMark Off} (the cue lets its moves happen live although AutoMark is on) and a broken mark (an Emergency Mark that
         * found no mark flag: shown "x"); per source channel the cue it marks in (-1 none) and the parameters it marks (bitOf, 0 all). */
        public boolean autoMarkOff, markBroken;
        /** Priority of a mark cue: 0 normal, 1 high, 2 low. */
        public int markPri;
        public final int[] markCue = newMinus(CHANNELS);
        public final int[] markMask = new int[CHANNELS];
        /** Move instructions: which levels / parameters this cue sets; the rest track from earlier cues. */
        public final boolean[] expl = new boolean[CHANNELS];
        public final boolean[] explP = new boolean[CHANNELS * NP];
        /** AutoBlock: moves kept although they equal what tracks in ([ch * (NP + 1) + slot], slot 0 intensity); white, underscored. */
        public final boolean[] autoBlk = new boolean[CHANNELS * (NP + 1)];

        public void copyFrom(Cue o) {
            cells.clear();
            o.cells.forEach((k, v) -> cells.put(k, v.clone()));
            System.arraycopy(o.levels, 0, levels, 0, CHANNELS);
            System.arraycopy(o.params, 0, params, 0, params.length);
            System.arraycopy(o.expl, 0, expl, 0, CHANNELS);
            System.arraycopy(o.explP, 0, explP, 0, explP.length);
            System.arraycopy(o.autoBlk, 0, autoBlk, 0, autoBlk.length);
            up = o.up;
            down = o.down;
            delay = o.delay;
            follow = o.follow;
            hang = o.hang;
            mark = o.mark;
            asserted = o.asserted;
            preheat = o.preheat;
            ftime = o.ftime;
            ctime = o.ctime;
            btime = o.btime;
            path = o.path;
            chPath.clear();
            chPath.putAll(o.chPath);
            label = o.label;
            rate = o.rate;
            curve = o.curve;
            linkList = o.linkList;
            linkKey = o.linkKey;
            loop = o.loop;
            ddelay = o.ddelay;
            allFade = o.allFade;
            fdelay = o.fdelay;
            cdelay = o.cdelay;
            bdelay = o.bdelay;
            System.arraycopy(o.chTime, 0, chTime, 0, chTime.length);
            System.arraycopy(o.chDelay, 0, chDelay, 0, CHANNELS);
            System.arraycopy(o.assertCh, 0, assertCh, 0, CHANNELS);
            System.arraycopy(o.markCh, 0, markCh, 0, CHANNELS);
            scene = o.scene;
            alert = o.alert;
            fxRuns.clear();
            o.fxRuns.forEach(r -> fxRuns.add(r.clone()));
            fxh.copyFrom(o.fxh);
            stopFx.clear();
            stopFx.addAll(o.stopFx);
            stopAllFx = o.stopAllFx;
            System.arraycopy(o.stopCh, 0, stopCh, 0, CHANNELS);
            execMacro = o.execMacro;
            execList = o.execList;
            execCue = o.execCue;
            execSnap = o.execSnap;
            xtrig.clear();
            o.xtrig.forEach(x -> xtrig.add(x.clone()));
            goAfterLoop = o.goAfterLoop;
            manualTime = o.manualTime;
            timeDis = o.timeDis;
            sceneEnd = o.sceneEnd;
            note = o.note;
            blocked = o.blocked;
            System.arraycopy(o.blockedCh, 0, blockedCh, 0, CHANNELS);
            iblock = o.iblock;
            System.arraycopy(o.iblockCh, 0, iblockCh, 0, CHANNELS);
            System.arraycopy(o.part, 0, part, 0, CHANNELS);
            parts.clear();
            o.parts.forEach((k, v) -> parts.put(k, v.clone()));
            System.arraycopy(o.refs, 0, refs, 0, refs.length);
            autoMarkOff = o.autoMarkOff;
            markBroken = o.markBroken;
            markPri = o.markPri;
            System.arraycopy(o.markCue, 0, markCue, 0, CHANNELS);
            System.arraycopy(o.markMask, 0, markMask, 0, CHANNELS);
        }

        /** The PSD FX column: the first effect the cue runs ("+" more), then "STOP n" / "STOP" for the ones it stops. */
        public String fxText() {
            StringBuilder b = new StringBuilder();
            if (!fxRuns.isEmpty()) {
                b.append(fxRuns.get(0)[0]).append(fxRuns.size() > 1 ? "+" : "");
            }
            if (Gap5.hasStops(this)) {
                b.append(b.length() > 0 ? " " : "").append("STOP");
            }
            if (stopAllFx || !stopFx.isEmpty()) {
                b.append(b.length() > 0 ? " " : "").append(stopAllFx ? "STOP" : "STOP " + stopFx.get(0) + (stopFx.size() > 1 ? "+" : ""));
            }
            return b.toString();
        }

        public int moves() {
            int n = 0;
            for (boolean b : expl) {
                n += b ? 1 : 0;
            }
            return n;
        }
    }

    static int[] newRefs() {
        int[] r = new int[CHANNELS * (NP + 1)];
        Arrays.fill(r, -1);
        return r;
    }

    /** The value a palette reference stands for now, or {@code fallback}. */
    int refValue(int ref, int ch, int slot, int fallback) {
        if (ref < 0) {
            return fallback;
        }
        int[] v = palettes.get(PAL_KINDS[refKind(ref)]).get(refNum(ref));
        return v == null || v[ch * (NP + 1) + slot] < 0 ? fallback : v[ch * (NP + 1) + slot];
    }

    static byte[] homeParams() {
        byte[] b = new byte[CHANNELS * NP];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) HOME[i % NP];
        }
        return b;
    }

    /** Fixture type of each channel (index in {@link #LIBRARY}). */
    public final int[] type = new int[CHANNELS];
    /** Manual parameter values, -1 = not in the programmer. */
    public final int[][] progP = new int[CHANNELS][NP];
    public final float[][] playP = new float[CHANNELS][NP];
    public int encPage;

    /** Palette kinds (and presets) and the parameters each stores; INT = intensity. */
    public static final String[] PAL_KINDS = {"IP", "FP", "CP", "BP", "PRESET"};
    public static final String[] PAL_NAMES = {"Intensity Palette", "Focus Palette", "Color Palette", "Beam Palette", "Preset"};
    static final int[][] PAL_PARAMS = {{INT}, {PAN, TILT}, {RED, GREEN, BLUE}, {FOCUS, GOBO, IRIS, EDGE, FROST, STROBE, GOBOROT, PRISM, PRISMROT, ANIM, ANIMROT, THRUST_A, ANGLE_A, THRUST_B, ANGLE_B, THRUST_C, ANGLE_C, THRUST_D, ANGLE_D, FRAMEROT},
        {INT, PAN, TILT, RED, GREEN, BLUE, FOCUS, GOBO, IRIS, EDGE, FROST, STROBE, GOBOROT, PRISM, PRISMROT, ANIM, ANIMROT, THRUST_A, ANGLE_A, THRUST_B, ANGLE_B, THRUST_C, ANGLE_C, THRUST_D, ANGLE_D, FRAMEROT}};
    /** Palettes by kind and number: values [channel * (NP + 1) + 1 + param] (slot 0 = intensity), -1 = not stored. */
    public final java.util.Map<String, TreeMap<Integer, int[]>> palettes = new java.util.LinkedHashMap<>();

    {
        for (String k : PAL_KINDS) {
            palettes.put(k, new TreeMap<>(TORDER));
        }
    }

    /** Group and palette numbers may have one decimal (Eos: Group 1.5, CP 2.3). A number is kept as whole + decimal * 10000,
     * so whole numbers keep their keys; maps of them sort by the real number. */
    public static final java.util.Comparator<Integer> TORDER = java.util.Comparator.comparingInt(k -> (k % 10000) * 10 + k / 10000);

    public static int tkey(double n) {
        int w = (int) Math.floor(n + 1e-9);
        int d = (int) Math.min(9, Math.round((n - w) * 10));
        return w + d * 10000;
    }

    /** A group / palette number as Eos writes it: "5", "1.5". */
    public static String tname(int key) {
        return key % 10000 + (key / 10000 > 0 ? "." + key / 10000 : "");
    }

    int tnum(List<String> t, int i) {
        return tkey(number(t, i));
    }

    /** A palette reference (kind and number) as one int: whole numbers as refOf(kind, n) (as saved shows have them),
     * decimal ones above 1,000,000. */
    /** "GROUP 1.5" -> "GROUP 50001", the key labels are kept under (other targets unchanged). */
    public static String labelKeyOf(String obj) {
        String[] k = obj.split(" ");
        if (k.length == 2 && (k[0].equals("GROUP") || palKind(k[0]) >= 0)) {
            try {
                return k[0] + " " + tkey(Double.parseDouble(k[1]));
            } catch (NumberFormatException x) {
                return obj;
            }
        }
        return obj;
    }

    public static int refOf(int kind, int n) {
        return n < 1000 ? kind * 1000 + n : 1_000_000 + kind * 100_000 + n;
    }

    public static int refKind(int ref) {
        return ref >= 1_000_000 ? (ref - 1_000_000) / 100_000 : ref / 1000;
    }

    public static int refNum(int ref) {
        return ref >= 1_000_000 ? (ref - 1_000_000) % 100_000 : ref % 1000;
    }

    public static int palKind(String token) {
        for (int i = 0; i < PAL_KINDS.length; i++) {
            if (PAL_KINDS[i].equals(token)) {
                return i;
            }
        }
        return -1;
    }

    public static int palSlot(int ch, int param) {
        return ch * (NP + 1) + (param == INT ? 0 : 1 + param);
    }

    /** Records palette {@code n} of a kind from the selected channels' current values. */
    /** Channels with manual (red) data. */
    private int[] manualChans() {
        List<Integer> l = new ArrayList<>();
        for (int ch = 0; ch < CHANNELS; ch++) {
            if (prog[ch] >= 0 || Arrays.stream(progP[ch]).anyMatch(x -> x >= 0)) {
                l.add(ch);
            }
        }
        return l.stream().mapToInt(Integer::intValue).toArray();
    }

    private static int nextFree(TreeMap<Integer, ?> m) {
        int n = 1;
        while (m.containsKey(n)) {
            n++;
        }
        return n;
    }

    /**
     * Records palette / preset {@code n} as Eos: with no channels named, every channel not at default for the palette's
     * parameters (a preset: all parameters of each channel with any off home); named channels are a selective store that
     * merges into an existing one; Record Only takes manual values and adds them; Update changes only the channels already
     * in it (or adds the named ones). Overwriting asks for a second Enter. The recorded channels then reference it.
     */
    /** Palette options (Eos): "CP 1" -> bits ABSOLUTE (recalled as plain values, no reference), LOCKED (no record, update or
     * delete), BY_TYPE (data of one channel serves every channel of the same fixture type). */
    public final java.util.Map<String, Integer> palFlags = new java.util.HashMap<>();
    public static final int PAL_ABSOLUTE = 1, PAL_LOCKED = 2, PAL_BY_TYPE = 4;
    static final String[] PAL_OPTS = {"ABSOLUTE", "LOCKED", "BYTYPE"};

    public boolean palFlag(int kind, int n, int bit) {
        return (palFlags.getOrDefault(PAL_KINDS[kind] + " " + n, 0) & bit) != 0;
    }

    /** Toggles a palette option. */
    public void togglePalFlag(int kind, int n, int bit) {
        String k = PAL_KINDS[kind] + " " + n;
        int f = palFlags.getOrDefault(k, 0) ^ bit;
        if (f == 0) {
            palFlags.remove(k);
        } else {
            palFlags.put(k, f);
        }
        message = PAL_NAMES[kind] + " " + tname(n) + ": " + (bit == PAL_ABSOLUTE ? "Absolute" : bit == PAL_LOCKED ? "Locked" : "By Type")
                + ((f & bit) != 0 ? " on" : " off");
    }

    /** T5 options of the Update of a palette or preset: Last Ref, Break Nested, Make Absolute. */
    private boolean palUpdLast, palUpdBreak, palUpdAbs, palAllNps;

    private void recordPalette(int kind, int n, boolean only, boolean update) {
        String key = PAL_KINDS[kind];
        int[] old = palettes.get(key).get(n);
        if (old != null && palFlag(kind, n, PAL_LOCKED)) {
            throw new IllegalArgumentException(PAL_NAMES[kind] + " " + tname(n) + " is locked");
        }
        if (old != null && !update && !only && recChans == null && !confirmed && recordConfirm) {
            confirmLine = new ArrayList<>(lastLine);
            message = PAL_NAMES[kind] + " " + tname(n) + " exists: [Enter] to replace";
            return;
        }
        int[] params = kind == 4 ? ALL_PARAMS : PAL_PARAMS[kind];
        if (palAllNps && kind == 4) {
            params = Arrays.stream(ALL_PARAMS).filter(q -> q != INT).toArray(); // T10 {AllNPs}: every non-intensity parameter
        }
        int[] chs;
        if (palAllNps && kind == 4 && recChans == null) {
            chs = selection;
        } else if (recChans != null) {
            chs = recChans;
        } else if (update) {
            if (old == null) {
                throw new IllegalArgumentException("no " + PAL_NAMES[kind] + " " + tname(n));
            }
            List<Integer> l = new ArrayList<>();
            for (int ch = 0; ch < CHANNELS; ch++) {
                for (int q : params) {
                    if (old[palSlot(ch, q)] >= 0) {
                        l.add(ch);
                        break;
                    }
                }
            }
            chs = l.stream().mapToInt(Integer::intValue).toArray();
        } else {
            chs = only ? manualChans() : nonDefault(params);
        }
        if (chs.length == 0) {
            throw new IllegalArgumentException("no channels to record");
        }
        int[] v;
        if (old != null && (recChans != null || only || update)) {
            v = old.clone();
        } else {
            v = new int[CHANNELS * (NP + 1)];
            Arrays.fill(v, -1);
        }
        int[] nest = null;
        if (kind == 4) {
            nest = recChans != null || only || update ? presetNest.get(n) : null;
            nest = nest == null ? new int[CHANNELS * (NP + 1)] : nest.clone();
            if (recChans == null && !only && !update) {
                Arrays.fill(nest, -1);
            } else if (presetNest.get(n) == null) {
                Arrays.fill(nest, -1);
            }
        }
        for (int ch : chs) {
            for (int q : params) {
                if (q != INT && !fixture(ch).has(q)) {
                    continue;
                }
                curStoreCh = ch;
                boolean takes = storeTakes(q);
                curStoreCh = -1;
                if (!takes) {
                    continue; // T2: {Focus} {Color} ... Record, parameter keys before Record, Make Null: only those parameters
                }
                if (nest != null) {
                    int pr = progRef[ch][q == INT ? 0 : 1 + q];
                    if (!(update && pr == refOf(kind, n))) { // an update keeps the nesting of values still tied to this preset
                        nest[palSlot(ch, q)] = pr >= 0 && refKind(pr) < 4 && (q == INT ? prog[ch] >= 0 : progP[ch][q] >= 0) ? pr : -1;
                    }
                }
                if (only && (q == INT ? prog[ch] < 0 : progP[ch][q] < 0)) {
                    continue;
                }
                if (update && recChans == null && old[palSlot(ch, q)] < 0) {
                    continue;
                }
                int val = Math.round(q == INT ? base(ch) : paramOut(ch, q));
                int pr0 = progRef[ch][q == INT ? 0 : 1 + q];
                if (update && palUpdLast && nest != null && pr0 == refOf(kind, n) && nest[palSlot(ch, q)] >= 0) {
                    pr0 = nest[palSlot(ch, q)]; // the preset's value is nested: the palette inside it was the last reference
                }
                if (update && palUpdLast && pr0 >= 0 && refKind(pr0) < 4 && !(refKind(pr0) == kind && refNum(pr0) == n)) {
                    // T5 {Last Ref}: the value goes to the palette it was last recalled from, not to this one
                    int[] rp = palettes.get(PAL_KINDS[refKind(pr0)]).get(refNum(pr0));
                    if (rp != null && rp[palSlot(ch, q)] >= 0 && !palFlag(refKind(pr0), refNum(pr0), PAL_LOCKED)) {
                        rp[palSlot(ch, q)] = val;
                    }
                    continue;
                }
                v[palSlot(ch, q)] = val;
                if (nest != null && update && palUpdBreak) {
                    nest[palSlot(ch, q)] = -1; // T5 {Break Nested}: the preset holds its own value now
                }
                // the recorded values now reference the palette (Live shows "CP n")
                if (q == INT ? prog[ch] >= 0 : progP[ch][q] >= 0) {
                    progRef[ch][q == INT ? 0 : 1 + q] = update && palUpdAbs ? -1 : refOf(kind, n);
                }
            }
        }
        palettes.get(key).put(n, v);
        g5b.recordPalCells(kind, n, only || recChans != null, update);
        if (nest != null) {
            if (Arrays.stream(nest).anyMatch(x -> x >= 0)) {
                presetNest.put(n, nest);
            } else {
                presetNest.remove(n);
            }
        }
        if (key.equals("PRESET") && !update && recFxInPresets) {
            // presets hold the effects running on their channels (Setup > Record Defaults > Record Effects In Presets)
            List<int[]> runs = runsOn(recChans);
            if (!runs.isEmpty()) {
                presetFx.put(n, runs);
                FxHold ph = new FxHold();
                holdRuns(ph, recChans);
                presetFxh.put(n, ph);
            } else if (recChans == null && !only) {
                presetFx.remove(n);
                presetFxh.remove(n);
            }
        }
        refreshPalSubs();
        message = (update ? "Updated " : only ? "Recorded (only) " : "Recorded ") + PAL_NAMES[kind] + " " + tname(n) + " (" + chs.length + " ch)";
    }

    /** Applies palette {@code n} to the selection (or, with nothing selected, to the channels it holds). */
    /** T4: percent an Intensity Palette recall is scaled to ([IP] 5 [At] 50); 100 = as recorded. */
    private int palScale = 100;
    /** T1: nested palette references of presets: preset number -> per slot the referenced palette (refOf), -1 none. */
    public final TreeMap<Integer, int[]> presetNest = new TreeMap<>();

    private int presetNest(int n, int slot) {
        int[] a = presetNest.get(n);
        return a == null || slot >= a.length ? -1 : a[slot];
    }

    void recallPalette(int kind, int n) {
        if (g3.manTime[2] <= 0 && g3.manTime[3] <= 0 && g3.manTime[4] <= 0 || blind) {
            recallPalette0(kind, n);
            return;
        }
        // Setup > Manual Timing: the focus, color and beam values of the palette fade in their own time
        int[] sel = selection;
        int[][] before = new int[CHANNELS][];
        for (int ch : sel) {
            before[ch] = progP[ch].clone();
        }
        recallPalette0(kind, n);
        int[][] b2 = new int[CHANNELS][NP];
        for (int ch : sel) {
            b2[ch] = before[ch];
        }
        g3.manualParams(sel, b2);
    }

    private void recallPalette0(int kind, int n) {
        int[] v = palettes.get(PAL_KINDS[kind]).get(n);
        if (v == null) {
            throw new IllegalArgumentException("no " + PAL_NAMES[kind] + " " + tname(n));
        }
        int[] chans = selection;
        if (chans.length == 0) {
            // T11: a palette acts only on the selected channels; with nothing selected nothing happens
            message = PAL_NAMES[kind] + " " + tname(n) + ": no channels selected";
            return;
        }
        g5b.recallPalCells(kind, n, v);
        int applied = 0;
        boolean abs = palFlag(kind, n, PAL_ABSOLUTE), byType = palFlag(kind, n, PAL_BY_TYPE);
        for (int ch : chans) {
            boolean any = false;
            for (int q : PAL_PARAMS[kind]) {
                if (g5b.skipOwned(ch, q)) {
                    continue; // the selected cells take it (Multicell)
                }
                int x = v[palSlot(ch, q)];
                if (x < 0 && byType) {
                    // By Type: another channel of the same fixture type holds the data
                    for (int o = 0; o < CHANNELS && x < 0; o++) {
                        if (fixture(o) == fixture(ch)) {
                            x = v[palSlot(o, q)];
                        }
                    }
                }
                int nest = kind == 4 ? presetNest(n, palSlot(ch, q)) : -1;
                if (nest >= 0 && !abs && palettes.get(PAL_KINDS[refKind(nest)]).get(refNum(nest)) != null) {
                    // T1: a preset keeps nested palette references: the value is the palette's current one
                    int nx = palettes.get(PAL_KINDS[refKind(nest)]).get(refNum(nest))[palSlot(ch, q)];
                    x = nx >= 0 ? nx : x;
                } else {
                    nest = -1;
                }
                if (x >= 0) {
                    if (q == INT && palScale != 100) {
                        x = Math.round(x * palScale / 100F);
                    }
                    if (q == INT) {
                        prog[ch] = x;
                    } else {
                        progP[ch][q] = x;
                    }
                    progRef[ch][q == INT ? 0 : 1 + q] = abs || palScale != 100 ? -1 : nest >= 0 ? nest : refOf(kind, n);
                    any = true;
                }
            }
            applied += any ? 1 : 0;
        }
        if (PAL_KINDS[kind].equals("PRESET") && presetFx.containsKey(n)) {
            for (int[] r : presetFx.get(n)) {
                List<Integer> cs = new ArrayList<>();
                for (int i = 1; i < r.length; i++) {
                    if (contains(chans, r[i])) {
                        cs.add(r[i]);
                    }
                }
                if (!cs.isEmpty()) {
                    startHeld(presetFxh.get(n), null, r[0], cs.stream().mapToInt(Integer::intValue).toArray(), Effects.MANUAL);
                }
            }
        }
        message = PAL_NAMES[kind] + " " + tname(n) + ": " + applied + " ch";
    }

    /** T6 {Discrete} / {Cleanup} on a By Type palette (named on the line, or the Blind target): the leader of a fixture type is
     * the first channel holding data; Discrete copies the leader's data into the channels, Cleanup drops the discrete data that
     * equals the leader's (channels given, else all). */
    private void byTypeEdit(List<String> t) {
        boolean discrete = t.get(t.size() - 1).equals("DISCRETE");
        List<String> head = new ArrayList<>(t.subList(0, t.size() - 1));
        int kind = -1, n = -1;
        for (int i = 0; i < head.size(); i++) {
            if (palKind(head.get(i)) >= 0 && i + 1 < head.size() && isNumber(head.get(i + 1))) {
                kind = palKind(head.get(i));
                n = tnum(head, i + 1);
                head.remove(i + 1);
                head.remove(i);
                break;
            }
        }
        if (kind < 0 && blind && palKind(blindKind) >= 0) {
            kind = palKind(blindKind);
            n = blindKey;
        }
        int[] v = kind < 0 ? null : palettes.get(PAL_KINDS[kind]).get(n);
        if (v == null) {
            throw new IllegalArgumentException("name a palette: CP 3 Discrete");
        }
        if (palFlag(kind, n, PAL_LOCKED)) {
            throw new IllegalArgumentException(PAL_NAMES[kind] + " " + tname(n) + " is locked");
        }
        int[] sel = head.isEmpty() ? selection : parseSelection(head);
        if (discrete && sel.length == 0) {
            throw new IllegalArgumentException("select channels first");
        }
        int changed = 0;
        int[] chs = sel.length > 0 ? sel : java.util.stream.IntStream.range(0, CHANNELS).toArray();
        for (int ch : chs) {
            for (int q : kind == 4 ? ALL_PARAMS : PAL_PARAMS[kind]) {
                int lead = -1;
                for (int o = 0; o < CHANNELS && lead < 0; o++) {
                    if (fixture(o) == fixture(ch) && v[palSlot(o, q)] >= 0) {
                        lead = o;
                    }
                }
                if (lead < 0 || lead == ch) {
                    continue;
                }
                int slot = palSlot(ch, q);
                if (discrete && v[slot] < 0) {
                    v[slot] = v[palSlot(lead, q)];
                    changed++;
                } else if (!discrete && lead < ch && v[slot] >= 0 && v[slot] == v[palSlot(lead, q)]) {
                    v[slot] = -1;
                    changed++;
                }
            }
        }
        message = PAL_NAMES[kind] + " " + tname(n) + (discrete ? ": discrete data for " : ": cleaned up ") + changed + " value" + (changed == 1 ? "" : "s");
    }

    /** The effect the editor (Tab 13) is open on, -1 none, and its selected step (0-based). */
    public int fxEdit = -1, fxStep;
    /** Eos gap batch 3: triggers, Effect Status, Setup, macros, Update dialog (see {@link Gap3}). */
    public final Gap3 g3 = new Gap3(this);
    /** Eos gap batch 4: staging in Blind, parameter hiding, Tab Configuration, filters, Exclude flags, import / export (see {@link Gap4}). */
    public final Gap4 g4 = new Gap4(this);
    public final Gap5 g5 = new Gap5(this);
    /** Eos gap batch 5b: multicell fixtures, Augment3d and Magic Sheet shapes (see {@link Gap5b}). */
    public final Gap5b g5b = new Gap5b(this);
    private static final java.util.Set<String> FX_FIELDS = java.util.Set.of("CHAN", "STEPPAR", "STEPTIME", "INTIME", "DWELL", "DECAY", "ONSTATE",
        "OFFSTATE", "LEVELK", "INSBEFORE", "DEL");
    private static final java.util.Map<String, String> FX_TOOLS = java.util.Map.of("FORM", "FORM", "SCALE", "SCALE", "GAMMA", "GAMMA",
        "SIZEK", "SIZE", "ROTATE", "ROTATE", "SMOOTH", "SMOOTH", "MIRROR", "MIRROR", "SUBDIV", "SUBDIV", "DRAW", "DRAW");

    /** A chart state typed as keys: 50, + 20 (B+20), - 20, / 2, Variable 3, CP 3, nothing (B, the background). */
    private String fxState(List<String> v) {
        if (v.isEmpty()) {
            return "B";
        }
        return switch (v.get(0)) {
            case "PLUS" -> "B+" + fmtNum(number(v, 1));
            case "MINUS" -> "B-" + fmtNum(number(v, 1));
            case "SLASH" -> "B/" + fmtNum(number(v, 1));
            case "VARIABLE" -> "V" + Math.max(1, Math.min(Effects.VARS, (int) number(v, 1)));
            default -> {
                if (palKind(v.get(0)) >= 0) {
                    yield v.get(0) + " " + (int) number(v, 1);
                }
                yield fmtNum(Math.max(0, Math.min(100, number(v, 0))));
            }
        };
    }

    private static String fmtNum(double d) {
        return d == Math.rint(d) ? Integer.toString((int) d) : Double.toString(d);
    }

    /** Commands of the effect editor (F3 / F4 / F5 / F12): Step n [Chan ...] [Param p] [Step Time s] [In s] [Dwell s] [Decay s]
     * [On ...] [Off ...] [Level ...] / [Insert Before] / [Delete]; Variable n At v; Type k; the graph tools. */
    private boolean fxEditCommand(List<String> t) {
        Effects.Effect f = fx.effects.get(fxEdit);
        if (f == null) {
            fxEdit = -1;
            return false;
        }
        String h = t.get(0);
        if (h.equals("TYPE") && t.size() > 1) {
            int k = (int) number(t, 1) - 1;
            if (k < 0 || k >= Effects.TYPES.length) {
                throw new IllegalArgumentException("type 1-" + Effects.TYPES.length + " (" + String.join(", ", Effects.TYPES) + ")");
            }
            f.type = k;
            if (k == Effects.STEP || k == Effects.ABSOLUTE) {
                f.size = 100;
            } else if (k == Effects.FOCUS) {
                f.param = 1;
                f.pattern = Effects.CIRCLE;
            } else if (k == Effects.COLOR) {
                f.param = Effects.P_COLOR;
            }
            message = "Effect " + fxEdit + " is " + Effects.TYPES[k];
            return true;
        }
        if (h.equals("RANDMOD")) {
            g5.setRandomModifier(fxEdit, t.size() > 1 ? (int) number(t, 1) : 0);
            return true;
        }
        if (h.equals("VARIABLE")) {
            int n = (int) number(t, 1);
            if (n < 1 || n > Effects.VARS) {
                throw new IllegalArgumentException("variable 1-" + Effects.VARS);
            }
            f.vars[n - 1] = t.size() > 3 && t.get(2).equals("AT") ? Math.max(0, Math.min(100, (int) number(t, 3))) : f.vars[n - 1];
            message = "Variable " + n + " = " + f.vars[n - 1];
            return true;
        }
        if (FX_TOOLS.containsKey(h)) {
            double a = t.size() > 1 && isNumber(t.get(1)) ? number(t, 1) : 0;
            double b = t.size() > 3 && t.get(2).equals("AT") ? number(t, 3) : 0;
            if (!Effects.relative(f.type)) {
                throw new IllegalArgumentException("the graph tools are for Relative, Linear, Focus and Color effects");
            }
            Effects.tool(f, FX_TOOLS.get(h), a, b);
            message = "Effect " + fxEdit + ": " + label(h).replace("\n", " ") + (t.size() > 1 ? " " + fmtNum(a) : "");
            return true;
        }
        if (!h.equals("STEPK") && !h.equals("ACTIONK")) {
            return false;
        }
        if (Effects.relative(f.type)) {
            throw new IllegalArgumentException("Effect " + fxEdit + " is " + Effects.TYPES[f.type] + ": set its Type to Step or Absolute for a chart");
        }
        // Eos p.510: Step / Action n [Thru m] [Offset Even / Odd / n ...] selects several rows at once
        int i = 1;
        List<String> sel = new ArrayList<>();
        while (i < t.size() && !FX_FIELDS.contains(t.get(i))) {
            sel.add(t.get(i++));
        }
        int[] ns;
        if (sel.stream().anyMatch(x -> x.equals("OFFSET") || x.equals("ODD") || x.equals("EVEN") || x.equals("REVERSE") || x.equals("RANDOM")
                || x.equals("THRU") || x.equals("PLUS") || x.equals("MINUS"))) {
            ns = Arrays.stream(parseSelection(new ArrayList<>(sel))).map(c -> c + 1).toArray();
            if (ns.length == 0) {
                throw new IllegalArgumentException("no " + (h.equals("ACTIONK") ? "actions" : "steps") + " in that selection");
            }
            for (int x : ns) {
                if (x < 1 || x > f.chart.size()) {
                    throw new IllegalArgumentException((h.equals("ACTIONK") ? "action" : "step") + " 1-" + f.chart.size());
                }
            }
        } else {
            int n = (int) number(t, 1);
            if (n < 1 || n > f.chart.size() + 1 || n > 200) {
                throw new IllegalArgumentException((h.equals("ACTIONK") ? "action" : "step") + " 1-" + (f.chart.size() + 1));
            }
            if (n == f.chart.size() + 1) {
                Effects.Step add = f.chart.isEmpty() ? new Effects.Step() : f.chart.get(f.chart.size() - 1).copy();
                f.chart.add(add);
            }
            ns = new int[] {n};
        }
        boolean multi = ns.length > 1;
        // rows that change the length of the chart go from the last to the first so the numbers stay true
        int[] order = ns.clone();
        Arrays.sort(order);
        List<String> fields = new ArrayList<>(t.subList(i, t.size()));
        boolean lengthMoves = fields.contains("INSBEFORE") || fields.contains("DEL");
        for (int oi = 0; oi < order.length; oi++) {
            int n = lengthMoves ? order[order.length - 1 - oi] : order[oi];
            Effects.Step st = f.chart.get(n - 1);
            fxStep = n - 1;
            int j = 0;
            while (j < fields.size()) {
                String w = fields.get(j++);
                if (!FX_FIELDS.contains(w)) {
                    throw new IllegalArgumentException("unexpected " + label(w));
                }
                List<String> v = new ArrayList<>();
                while (j < fields.size() && !FX_FIELDS.contains(fields.get(j))) {
                    v.add(fields.get(j++));
                }
                switch (w) {
                    case "CHAN" -> {
                        v.removeIf(x -> x.equals("CHAN"));
                        st.chans = v.isEmpty() ? new int[0] : Arrays.stream(parseSelection(new ArrayList<>(v))).map(c -> c + 1).toArray();
                    }
                    case "STEPPAR" -> {
                        int p = (int) number(v, 0);
                        if (p < 0 || p >= Effects.PARAMS.length) {
                            throw new IllegalArgumentException("param 0-" + (Effects.PARAMS.length - 1) + " (" + String.join(", ", Effects.PARAMS) + ")");
                        }
                        st.param = p;
                    }
                    case "STEPTIME" -> st.stepTime = (int) Math.max(1, Math.round(number(v, 0) * 10));
                    case "INTIME" -> st.in = (int) Math.round(number(v, 0) * 10);
                    case "DWELL" -> st.dwell = (int) Math.round(number(v, 0) * 10);
                    case "DECAY" -> st.decay = (int) Math.round(number(v, 0) * 10);
                    case "ONSTATE", "LEVELK" -> st.on = fxState(v);
                    case "OFFSTATE" -> st.off = fxState(v);
                    case "INSBEFORE" -> {
                        f.chart.add(n - 1, st.copy());
                        fxStep = n - 1;
                    }
                    default -> {
                        f.chart.remove(n - 1);
                        fxStep = Math.max(0, Math.min(fxStep, f.chart.size() - 1));
                    }
                }
                if (w.equals("DEL")) {
                    break;
                }
            }
        }
        String what = h.equals("ACTIONK") ? "action" : "step";
        if (multi) {
            fxStep = Math.max(0, Math.min(order[0] - 1, f.chart.size() - 1));
            message = "Effect " + fxEdit + ": " + order.length + " " + what + "s edited (" + f.chart.size() + " in the chart)";
        } else {
            message = "Effect " + fxEdit + " " + what + " " + order[0] + " (" + f.chart.size() + " in the chart)";
        }
        if (f.chart.size() == 1 && (f.type == Effects.STEP || f.type == Effects.ABSOLUTE) && f.size < 100) {
            f.size = 100;
        }
        return true;
    }

    /** Captured channels keep their manual values through Clear, Sneak and Record. */
    public final boolean[] captured = new boolean[CHANNELS];
    /** Palette a manual value came from ([ch][0] intensity, [ch][1 + q] parameters): refOf(kind, n)umber, -1 none. */
    public final int[][] progRef = new int[CHANNELS][NP + 1];
    /** Labels of groups and palettes ("GROUP 1", "CP 2"). */
    public final java.util.Map<String, String> labels = new java.util.HashMap<>();
    /** Label entry: what is being labelled ("" none) and the text so far. */
    public String labelTarget = "", labelBuf = "";
    /** Show edits (each executed command): the show has unsaved changes while this differs from the count at its last save. */
    public int editCount, savedEditCount;
    /** A file action for the desk to carry out in the world (Save, Save As name), set by keys. */
    public String fileRequest = "";

    /** The record target components of a show, as Eos's partial open / merge screen lists them. */
    public static final String[] SHOW_PARTS = {"Cues", "Groups", "Palettes", "Presets", "Subs", "Effects", "Macros", "Snapshots",
        "Curves", "Patch"};

    /** Takes components of a saved show: partial open (merge false) clears the components not taken, as Eos does; merge keeps
     * them and lays the incoming targets over the existing ones. */
    public void takeShow(CompoundTag show, java.util.Set<String> parts, boolean merge) {
        takeShow(show, parts, merge, new ShowOpts());
    }

    /** H1 {Advanced} and H3 merge options of a partial open / merge: {@code start} / {@code end} bound the targets taken (0: no
     * bound; cue numbers for cues), {@code lists} the cue lists taken (empty: all), {@code mergeChannels} merges the moves of an
     * incoming cue into the cue of the same number instead of replacing it, {@code patchMerge} takes only the patched channels
     * of the incoming patch. */
    public static final class ShowOpts {
        public int start, end;
        public final java.util.Set<Integer> lists = new java.util.TreeSet<>();
        public boolean mergeChannels, patchMerge;

        public boolean in(int n) {
            return (start <= 0 || n >= start) && (end <= 0 || n <= end);
        }

        public boolean plain() {
            return start <= 0 && end <= 0 && lists.isEmpty() && !mergeChannels && !patchMerge;
        }

        public String toText() {
            return start + "," + end + "," + lists.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(" ")) + "," + (mergeChannels ? 1 : 0)
                    + "," + (patchMerge ? 1 : 0);
        }

        public static ShowOpts fromText(String s) {
            ShowOpts o = new ShowOpts();
            String[] p = s.split(",", -1);
            if (p.length == 5) {
                o.start = Integer.parseInt(p[0]);
                o.end = Integer.parseInt(p[1]);
                for (String l : p[2].trim().split(" ")) {
                    if (!l.isEmpty()) {
                        o.lists.add(Integer.parseInt(l));
                    }
                }
                o.mergeChannels = p[3].equals("1");
                o.patchMerge = p[4].equals("1");
            }
            return o;
        }
    }

    /** The list numbers of a typed list: "1 3 5-7". */
    public static java.util.Set<Integer> parseNumbers(String s) {
        java.util.Set<Integer> r = new java.util.TreeSet<>();
        for (String w : s.trim().split("[ ,]+")) {
            if (w.isEmpty()) {
                continue;
            }
            int d = w.indexOf('-');
            int a = Integer.parseInt(d > 0 ? w.substring(0, d) : w), b = d > 0 ? Integer.parseInt(w.substring(d + 1)) : a;
            for (int i = a; i <= b && i - a < 999; i++) {
                r.add(i);
            }
        }
        return r;
    }

    public void takeShow(CompoundTag show, java.util.Set<String> parts, boolean merge, ShowOpts o) {
        DeskEngine src = new DeskEngine();
        src.load(show);
        for (String part : SHOW_PARTS) {
            boolean take = parts.contains(part);
            if (!take && merge) {
                continue;
            }
            DeskEngine from = take ? src : new DeskEngine();
            switch (part) {
                case "Cues" -> {
                    if (!merge) {
                        lists.clear();
                    }
                    from.lists.forEach((n, l) -> {
                        if (take && !o.lists.isEmpty() && !o.lists.contains(n)) {
                            return;
                        }
                        TreeMap<Integer, Cue> mine = lists.computeIfAbsent(n, k -> new TreeMap<>());
                        l.forEach((k, c) -> {
                            if (take && !o.in(k / 1000)) {
                                return;
                            }
                            Cue have = mine.get(k);
                            if (merge && o.mergeChannels && have != null) {
                                // H3 Merge Channels: the incoming cue's moves go into the cue that is here
                                for (int ch = 0; ch < CHANNELS; ch++) {
                                    if (c.expl[ch]) {
                                        have.levels[ch] = c.levels[ch];
                                        have.expl[ch] = true;
                                        have.refs[ch * (NP + 1)] = c.refs[ch * (NP + 1)];
                                    }
                                    for (int q = 0; q < NP; q++) {
                                        if (c.explP[ch * NP + q]) {
                                            have.params[ch * NP + q] = c.params[ch * NP + q];
                                            have.explP[ch * NP + q] = true;
                                        }
                                    }
                                }
                                return;
                            }
                            Cue cc = new Cue();
                            cc.copyFrom(c);
                            mine.put(k, cc);
                        });
                    });
                    if (!lists.containsKey(1)) {
                        lists.put(1, new TreeMap<>());
                    }
                    useList(1);
                    cues = lists.get(1);
                    current = -1;
                    pendingKey = -1;
                    selCue = -1;
                }
                case "Groups" -> {
                    if (!merge) {
                        groups.clear();
                    }
                    from.groups.forEach((n, v) -> {
                        if (!take || o.in(n)) {
                            groups.put(n, v.clone());
                            if (from.groupSubs.containsKey(n)) {
                                groupSubs.put(n, from.groupSubs.get(n).clone());
                            }
                        }
                    });
                    copyLabels(from, "GROUP ", merge);
                }
                case "Palettes", "Presets" -> {
                    for (String kind : part.equals("Presets") ? new String[] {"PRESET"} : new String[] {"IP", "FP", "CP", "BP"}) {
                        if (!merge) {
                            palettes.get(kind).clear();
                        }
                        from.palettes.get(kind).forEach((n, v) -> {
                            if (!take || o.in(n)) {
                                palettes.get(kind).put(n, v.clone());
                                if (kind.equals("PRESET")) {
                                    if (from.presetFx.containsKey(n)) {
                                        presetFx.put(n, from.presetFx.get(n));
                                        presetFxh.put(n, from.presetFxh.get(n));
                                    }
                                }
                            }
                        });
                        copyLabels(from, kind + " ", merge);
                    }
                }
                case "Subs" -> {
                    for (int sb = 0; sb < SUBS; sb++) {
                        boolean has = from.subUsed(sb);
                        if (take && !o.in(sb + 1)) {
                            continue;
                        }
                        if (has || !merge) {
                            System.arraycopy(from.subContent[sb], 0, subContent[sb], 0, CHANNELS);
                            System.arraycopy(from.sp(sb), 0, sp(sb), 0, sp(sb).length);
                            subBumpMode[sb] = from.subBumpMode[sb];
                            subInhibit[sb] = from.subInhibit[sb];
                            subFxMode[sb] = from.subFxMode[sb];
                            subPrio[sb] = from.subPrio[sb];
                            subLtp[sb] = from.subLtp[sb];
                            subExcl[sb] = from.subExcl[sb];
                            subNoRec[sb] = from.subNoRec[sb];
                            subNoGM[sb] = from.subNoGM[sb];
                        }
                    }
                    copyLabels(from, "SUB ", merge);
                }
                case "Effects" -> {
                    if (!merge) {
                        fx.effects.clear();
                    }
                    from.fx.effects.forEach((n, f) -> {
                        if (!take || o.in(n)) {
                            fx.effects.put(n, f);
                        }
                    });
                }
                case "Macros" -> {
                    if (!merge) {
                        macros.clear();
                    }
                    from.macros.forEach((n, m) -> {
                        if (!take || o.in(n)) {
                            macros.put(n, new ArrayList<>(m));
                        }
                    });
                }
                case "Snapshots" -> {
                    if (!merge) {
                        snapshots.clear();
                    }
                    from.snapshots.forEach((n, sn) -> {
                        if (!take || o.in(n)) {
                            snapshots.put(n, sn);
                        }
                    });
                }
                case "Curves" -> {
                    System.arraycopy(from.userCurve, 0, userCurve, 0, userCurve.length);
                    System.arraycopy(from.curve, 0, curve, 0, CHANNELS);
                }
                case "Patch" -> {
                    if (merge && take && o.patchMerge) {
                        // H3 patch merge: only the channels patched in the incoming show
                        for (int ch = 0; ch < CHANNELS; ch++) {
                            if (from.patch[ch] > 0 && o.in(ch + 1)) {
                                patch[ch] = from.patch[ch];
                                type[ch] = from.type[ch];
                            }
                        }
                    } else {
                        for (int ch = 0; ch < CHANNELS; ch++) {
                            if (!take || o.in(ch + 1)) {
                                patch[ch] = from.patch[ch];
                                type[ch] = from.type[ch];
                            }
                        }
                    }
                }
                default -> { }
            }
        }
        if (!merge) {
            releaseLevels();
            releaseParams(null);
            Arrays.fill(play, 0);
        }
        editCount++;
    }

    private void copyLabels(DeskEngine from, String prefix, boolean merge) {
        if (!merge) {
            labels.keySet().removeIf(k -> k.startsWith(prefix));
        }
        from.labels.forEach((k, v) -> {
            if (k.startsWith(prefix)) {
                labels.put(k, v);
            }
        });
    }
    /** Label keyboard: Caps lock and a one-key Shift. */
    public boolean labelCaps, labelShift;
    /** Shift held for the next key; softkey page. */
    public boolean shift;
    public int softPage;
    private final java.util.ArrayDeque<CompoundTag> redo = new java.util.ArrayDeque<>();

    /** Releases manual levels (not captured ones). */
    void releaseLevels() {
        for (int ch = 0; ch < CHANNELS; ch++) {
            if (captured == null || !captured[ch]) {
                prog[ch] = -1;
                if (progRef != null) {
                    Arrays.fill(progRef[ch], -1);
                }
            }
        }
    }

    /** Manual levels, -1 = not in the programmer. */
    public final int[] prog = new int[CHANNELS];
    /** DMX universes a show can patch (Eos: addresses up to 32,767,488; here 64 universes). */
    public static final int UNIVERSES = 64;
    /** Absolute DMX address of each channel: (universe - 1) * 512 + address, so 1-512 is universe 1; 0 = unpatched. */
    public final int[] patch = new int[CHANNELS];

    public static int uniOf(int abs) {
        return (abs - 1) / 512 + 1;
    }

    public static int addrOf(int abs) {
        return (abs - 1) % 512 + 1;
    }

    public static int absAddr(int uni, int addr) {
        return (uni - 1) * 512 + addr;
    }

    /** "2/15" for the absolute address 527. */
    public static String addrStr(int abs) {
        return uniOf(abs) + "/" + addrOf(abs);
    }
    /** Cue lists by number; each holds cues by number in tenths (cue 1 = 10, cue 2.5 = 25). */
    public final TreeMap<Integer, TreeMap<Integer, Cue>> lists = new TreeMap<>();
    /** The cue list on the master playback, and its cues. */
    public int list = 1;
    public TreeMap<Integer, Cue> cues = new TreeMap<>();

    {
        lists.put(1, cues);
    }

    /** Record mode: tracking (true) or cue only. */
    public boolean trackMode = true;
    /** Ticks since the last Go, and when a follow or hang time fires the next Go (-1 none). */
    private int autoGoAt = -1;
    private float sinceGo;
    /** The pending cue (what Go runs; -1 = the next one after the current cue) and the selected cue (-1 none), as on Eos. */
    public int pendingKey = -1, selCue = -1;
    /** Go To Cue time in tenths (Setup > Manual Control; Eos default). */
    public static final int GTQ_TIME = 50;
    /** Loop passes left by cue key (a cue with {Link/Loop} n loops n times). */
    private final java.util.Map<Integer, Integer> loopsLeft = new java.util.HashMap<>();
    /** A record that would overwrite a cue waits for a second Enter (Record Confirm, Eos default). */
    List<String> confirmLine;
    public final float[] play = new float[CHANNELS];
    /** The master's running fades: one per channel intensity and parameter (see {@link Fades}). */
    public final Fades fades = new Fades(play, playP);
    public final int[] subLevel = new int[SUBS];
    public final boolean[] subBump = new boolean[SUBS];
    public final byte[][] subContent = new byte[SUBS][CHANNELS];
    /** Master fader pair (split crossfader): A moves channels going up, B channels going down. */
    public int master = 100, masterB = 100;
    /** A manual crossfade towards {@code manualKey} is under way; each handle counts once it has been to 0. */
    public boolean manual;
    private int manualKey;
    private boolean armA, armB;
    /** Submaster modes: false additive, true inhibitive (limits its channels to the fader level). */
    public final boolean[] subInhibit = new boolean[SUBS];
    /** S1 / S2: sub kind (0 Intensity, 1 Effect Rate master, 2 Effect Size master), priority (0 = the default 4, else 1-10),
     * LTP (else HTP) and Exclusive flags. */
    public final int[] subFxMode = new int[SUBS];
    public final int[] subPrio = new int[SUBS];
    public final boolean[] subLtp = new boolean[SUBS];
    public final boolean[] subExcl = new boolean[SUBS];
    /** Eos p.679 Exclude: From Record (the sub's output is not recorded into cues) and From Grandmaster (the Grandmaster cannot master it). */
    public final boolean[] subNoRec = new boolean[SUBS], subNoGM = new boolean[SUBS];
    /** M4: macro a sub's button fires (0 none). */
    public final int[] subMacro = new int[SUBS];
    public static final String[] SUB_KINDS = {"Intensity", "Effect Rate", "Effect Size", "Rate Master", "Effect Master"};

    /** S3: the mode column of a sub: its master (Additive / Inhibitive) or the fader type it was given. */
    public String subModeName(int s) {
        return subInhibit[s] ? "Inhibitive" : subFxMode[s] == 0 ? "Additive" : SUB_KINDS[subFxMode[s]];
    }

    /** S3: the product of the sub faders of kind Rate Master (50 % = as recorded, 100 % = twice as fast) over the cue playback. */
    public float subRateFactor() {
        float f = 1;
        for (int s = 0; s < SUBS; s++) {
            if (subFxMode[s] == 3) {
                f *= Math.max(0, subEff(s)) / 50F;
            }
        }
        return f;
    }

    public int subPriority(int s) {
        return subPrio[s] == 0 ? 4 : subPrio[s];
    }

    /** Taps on a Sub List property: 0 kind, 1 priority, 2 HTP / LTP, 3 Exclusive, 4 Exclude From Record, 5 Exclude From Grandmaster. */
    public void cycleSubProp(int s, int what) {
        switch (what) {
            case 0 -> {
                // Additive -> Inhibitive -> Effect Rate -> Effect Size -> Rate Master -> Effect Master -> Additive
                if (!subInhibit[s] && subFxMode[s] == 0) {
                    subInhibit[s] = true;
                } else if (subInhibit[s]) {
                    subInhibit[s] = false;
                    subFxMode[s] = 1;
                } else {
                    subFxMode[s] = (subFxMode[s] + 1) % SUB_KINDS.length;
                }
                message = "Sub " + (s + 1) + ": " + subModeName(s);
            }
            case 1 -> {
                subPrio[s] = subPriority(s) % 10 + 1;
                subPrio[s] = subPrio[s] == 4 ? 0 : subPrio[s];
                message = "Sub " + (s + 1) + " priority " + subPriority(s);
            }
            case 2 -> {
                subLtp[s] = !subLtp[s];
                message = "Sub " + (s + 1) + ": " + (subLtp[s] ? "LTP" : "HTP");
            }
            case 3 -> {
                subExcl[s] = !subExcl[s];
                message = "Sub " + (s + 1) + " exclusive " + (subExcl[s] ? "on" : "off");
            }
            case 4 -> {
                subNoRec[s] = !subNoRec[s];
                message = "Sub " + (s + 1) + " exclude from record " + (subNoRec[s] ? "on" : "off");
            }
            default -> {
                subNoGM[s] = !subNoGM[s];
                message = "Sub " + (s + 1) + " exclude from grandmaster " + (subNoGM[s] ? "on" : "off");
            }
        }
    }
    /** Fader selection wheel, five positions: channels 1-40, 41-80, 81-120, then fader pages 1-40 and 41-80. */
    public int faderMode = 3;
    public static final String[] FADER_MODES = {"Channels 1-40", "Channels 41-80", "Channels 81-120", "Faders 1-40", "Faders 41-80"};
    /** Channel faders (direct manual control) and their flash buttons. */
    public final int[] chanFader = new int[CHANNELS];
    public final boolean[] chanFlash = new boolean[CHANNELS];
    /** Fader B of the master pair: fade rate, 50 = real time, 0 = 1/4, 100 = 4x. */
    public int rate = 50;
    public int grandMaster = 100;
    public boolean blackout;
    /** Turns of the level wheel (for drawing it). */
    public int wheelPos;
    public int universe;
    /** sACN Output Viewer: the address picked with a tap (1-512 of the universe, 0 none), the selection it was picked under, and
     * whether the viewer follows the command line. */
    public int outSel;
    public int outSelHash;
    public boolean outFollow = true;

    /** The address the Output Viewer details show: the first selected channel's (Follow Command Line) unless a cell was tapped after
     * that selection, else the tapped one. 0 none. */
    public int outputAddress() {
        if (outFollow && selection.length > 0 && Arrays.hashCode(selection) != outSelHash && patch[selection[0]] > 0) {
            int rel = patch[selection[0]] - universe * 512;
            if (rel >= 1 && rel <= 512) {
                return rel;
            }
        }
        return outSel;
    }

    /** The far end of a range picked in the Output Viewer (equal to outSel for one address), and whether the next tap extends it. */
    public int outEnd;
    public boolean outRangeOpen;

    /** A tap on an Output Viewer cell: it is picked without going on the command line; a second tap picks the range up to it. */
    public void outputPick(int a) {
        if (outRangeOpen && outSel > 0 && a != outSel) {
            outEnd = a;
            outRangeOpen = false;
            message = "Addresses " + Math.min(outSel, outEnd) + " - " + Math.max(outSel, outEnd);
        } else {
            outSel = a;
            outEnd = a;
            outRangeOpen = true;
        }
        outSelHash = Arrays.hashCode(selection);
    }

    public boolean outInRange(int a) {
        return outSel > 0 && a >= Math.min(outSel, outEnd) && a <= Math.max(outSel, outEnd);
    }

    /** The universe box of the Output Viewer: the number typed on the keypad goes to it. */
    public void outputUniverse(int d) {
        if (d != 0) {
            universe = Math.max(0, Math.min(UNIVERSES - 1, universe + d));
            outSel = 0;
            return;
        }
        if (tokens.size() == 1 && isNumber(tokens.get(0))) {
            int n = (int) number(tokens, 0);
            if (n >= 1 && n <= UNIVERSES) {
                universe = n - 1;
                tokens.clear();
                outSel = 0;
                message = "Universe " + n;
                return;
            }
        }
        message = "Type a universe number 1-" + UNIVERSES + ", then tap the box";
    }
    /** Clickable displays: the rows picked by taps (a range after a second tap), and the last tap for double-click detection. */
    public int listSelMon = -1, listSelTab = -1, listSelA = -1, listSelB = -1;
    public boolean listRangeOpen;
    private int lastRowMon = -1, lastRowIdx = -1;
    private long lastRowMs;
    public static final long DOUBLE_CLICK_MS = 450;

    /**
     * Eos clickable displays: a tap posts the row on the command line, several taps in a row pick a range ({@code CP 3 Thru 7}) and a
     * double tap on the row header ({@code x < 3}) picks only that row. {@code post} runs the display's own tap (it puts the row's
     * target on the line); returns what the tap was: 0 a single pick, 1 a range end, 2 a header double-click.
     */
    public int rowClick(int m, int tab, int row, double x, long nowMs, Runnable post) {
        boolean dbl = lastRowMon == m && lastRowIdx == row && nowMs - lastRowMs < DOUBLE_CLICK_MS;
        lastRowMon = m;
        lastRowIdx = row;
        lastRowMs = nowMs;
        boolean sameList = listSelMon == m && listSelTab == tab && listRangeOpen && !tokens.isEmpty();
        List<String> before = new ArrayList<>(tokens);
        if (dbl && x < 3.0) {
            tokens.clear();
            post.run();
            listSelMon = m;
            listSelTab = tab;
            listSelA = listSelB = row;
            listRangeOpen = false;
            message = "Row " + (row + 1) + " only";
            return 2;
        }
        if (sameList && row != listSelA) {
            post.run();
            List<String> after = new ArrayList<>(tokens);
            int nb = before.size();
            if (after.size() == nb + 2 && nb >= 2 && after.get(nb).equals(before.get(nb >= 4 && before.get(nb - 2).equals("THRU") ? nb - 4 : nb - 2))
                    && isNumber(before.get(nb - 1)) && isNumber(after.get(nb + 1))) {
                List<String> t = new ArrayList<>(before);
                if (nb >= 4 && t.get(nb - 2).equals("THRU")) {
                    t.remove(nb - 1);
                    t.remove(nb - 2);
                }
                t.add("THRU");
                t.add(after.get(nb + 1));
                tokens.clear();
                tokens.addAll(t);
                listSelB = row;
                listRangeOpen = false;
                return 1;
            }
            // the display's tap did something of its own: nothing to turn into a range
            listSelA = listSelB = row;
            listRangeOpen = !tokens.isEmpty();
            return 0;
        }
        if (listSelMon == m && listSelTab == tab && !listRangeOpen && !tokens.isEmpty() && listSelB != listSelA) {
            tokens.clear(); // a third tap starts again
        }
        post.run();
        listSelMon = m;
        listSelTab = tab;
        listSelA = listSelB = row;
        listRangeOpen = !tokens.isEmpty();
        return 0;
    }

    public boolean patchMode;
    /** Group List (Tab 17) showing: the command line edits groups, as Eos's "BLIND: Group n". */
    public boolean groupMode;
    /** The group the Group List is editing, -1 none. */
    public int groupEdit = -1;
    /** Group List format: false ordered (as stored), true numeric. */
    public boolean groupNumeric;
    /** Current cue (tenths), or -1. */
    public int current = -1;
    public final List<String> tokens = new ArrayList<>();
    public String message = "";
    public int[] selection = new int[0];
    /** Flexichannel: which channels the Live / Blind table shows. */
    /** Eos order: [Flexi] steps through them; View Channels exists once {View Chans} defined it. */
    public static final String[] FLEXI = {"All Channels", "Patched Channels", "Manual Channels", "Show Channels", "Active Channels",
        "In Use Channels", "Selected Channels", "View Channels"};
    /** Short state names for the label at the top right of Live ("Live Summary Manual"). */
    public static final String[] FLEXI_SHORT = {"", "Patched", "Manual", "Show", "Active", "In Use", "Selected", "View"};
    public int flexi;
    /** The View Channels set, in the order it was selected. */
    public int[] viewChans = new int[0];

    /** The channels the table shows, in display order. */
    public int[] flexiChans() {
        if (flexi == 7) {
            return viewChans.clone();
        }
        if (flexi == 6) {
            int[] s = selection.clone();
            Arrays.sort(s);
            return s;
        }
        List<Integer> r = new ArrayList<>();
        for (int ch = 0; ch < CHANNELS; ch++) {
            final int c = ch;
            boolean sel = Arrays.stream(selection).anyMatch(x -> x == c);
            boolean in = switch (flexi) {
                case 1 -> patch[ch] > 0;
                // Manual: manual (red) data, plus the selected channels
                case 2 -> prog[ch] >= 0 || Arrays.stream(progP[ch]).anyMatch(v -> v >= 0);
                // Show: data stored in a cue, group or submaster, or active now
                case 3 -> Math.round(output(ch)) > 0 || lists.values().stream().anyMatch(l -> l.values().stream().anyMatch(q -> q.expl[c]))
                        || groups.values().stream().anyMatch(g -> Arrays.stream(g).anyMatch(x -> x == c));
                // Active: intensity above zero or a move instruction (a manual parameter)
                case 4 -> Math.round(output(ch)) > 0 || Arrays.stream(progP[ch]).anyMatch(v -> v >= 0);
                // In Use: Active, plus channels marking for a later cue
                case 5 -> Math.round(output(ch)) > 0 || Arrays.stream(progP[ch]).anyMatch(v -> v >= 0) || markingLater(ch);
                default -> true;
            };
            // in every flexi state the selected channels stay in view
            if (in || sel) {
                r.add(ch);
            }
        }
        return r.stream().mapToInt(Integer::intValue).toArray();
    }

    /** " (Group n Label)" when View Channels shows exactly a group's channels, in its order; else "". */
    public String viewGroupName() {
        for (var g : groups.entrySet()) {
            if (Arrays.equals(g.getValue(), viewChans)) {
                return " (Group " + tname(g.getKey()) + lbl("GROUP " + g.getKey()) + ")";
            }
        }
        return "";
    }

    /** A dark channel that a later cue's mark will move: In Use counts it. */
    private boolean markingLater(int ch) {
        if (current < 0 || Math.round(output(ch)) > 0) {
            return false;
        }
        for (Cue q : cues.tailMap(current, false).values()) {
            if (q.mark && q.expl[ch]) {
                return true;
            }
        }
        return false;
    }

    /** [Flexi] steps through the states in Eos order (View Channels only once defined). [Flexi] & {View Chans} ([Shift] [Flexi]
     * here) makes the selected channels the View Channels state, in the order they were selected, and shows it. */
    void flexiKey(boolean viewChansKey) {
        if (viewChansKey) {
            if (selection.length == 0) {
                message = "Error: select channels for View Chans";
                return;
            }
            int[] a = typedOrder.clone(), b = selection.clone();
            Arrays.sort(a);
            viewChans = Arrays.equals(a, b) ? typedOrder.clone() : selection.clone();
            flexi = 7;
        } else {
            do {
                flexi = (flexi + 1) % FLEXI.length;
            } while (flexi == 7 && viewChans.length == 0);
        }
        message = "Flexi: " + FLEXI[flexi] + " (" + flexiChans().length + ")";
    }
    private int[] lastSelection = new int[0];
    /** Live {Address} levels (address 1-512 to percent). */
    public final java.util.Map<Integer, Integer> addrLive = new java.util.TreeMap<>();
    /** Parked addresses (Eos {Address} n [At] v [Park]): address -> level 0-100; they override the output. */
    public final java.util.TreeMap<Integer, Integer> parkedAddr = new java.util.TreeMap<>();
    /** Scaled park (Eos [At] [/] n [Park]): the channel's live intensity times n percent (-1 none). */
    public final int[] parkScale = newMinus(CHANNELS);
    /** Per-parameter Capture / Null / Park (Eos: {@code 1 Focus Capture}, {@code 8 Focus Make Null}, {@code 2 Pan Park}):
     * one bit per parameter, bit 0 the intensity, bit q + 1 parameter q. The whole-channel arrays above stay for the plain forms. */
    public final int[] capP = new int[CHANNELS], nullP = new int[CHANNELS], parkP = new int[CHANNELS];
    /** The values of the parked parameters (parkP). */
    public final int[][] parkPV = new int[CHANNELS][NP];

    /** The unit range {min, max} the parameter is entered and shown in (Eos: Pan / Tilt in degrees, Zoom in degrees, the rest percent). */
    public static double[] unitRange(int q) {
        return switch (q) {
            case PAN -> new double[] {-270, 270};
            case TILT -> new double[] {-135, 135};
            case FOCUS -> new double[] {5, 50};
            case GOBOROT -> new double[] {-180, 180};
            default -> new double[] {0, 100};
        };
    }

    /** The unit range of parameter q on channel ch's fixture. */
    public double[] unitRange(int ch, int q) {
        return fixture(ch).range(q);
    }

    /** A value in the unit of channel ch's fixture profile as the engine's 0-100 position. */
    public int unitToPct(int ch, int q, double unit) {
        double[] r = unitRange(ch, q);
        if (unit < r[0] || unit > r[1]) {
            throw new IllegalArgumentException(PARAMS[q] + " range " + fmtUnit(r[0]) + " to " + fmtUnit(r[1]));
        }
        return (int) Math.round((unit - r[0]) / (r[1] - r[0]) * 100);
    }

    /** The engine's 0-100 position in the unit of channel ch's fixture profile. */
    public double pctToUnit(int ch, int q, float pct) {
        double[] r = unitRange(ch, q);
        return r[0] + pct / 100.0 * (r[1] - r[0]);
    }

    /** A unit value for display: one decimal when the range is small (Zoom of a Sharpy), else whole. */
    public String unitText(int ch, int q, float pct) {
        if (q == GOBO && ch >= 0 && ch < CHANNELS && !fixture(ch).gobos().isEmpty()) {
            int gi = fixture(ch).goboAt(Math.round(pct * 255 / 100F));
            if (gi >= 0) {
                return fixture(ch).gobos().get(gi).name();
            }
        }
        double[] r = unitRange(ch, q);
        double v = pctToUnit(ch, q, pct);
        return r[1] - r[0] < 10 ? String.format("%.1f", v) : Long.toString(Math.round(v));
    }

    private static String fmtUnit(double d) {
        return d == Math.rint(d) ? Long.toString((long) d) : String.format("%.1f", d);
    }

    /** A value in the parameter's unit as the engine's 0-100 position. */
    public static int unitToPct(int q, double unit) {
        double[] r = unitRange(q);
        if (unit < r[0] || unit > r[1]) {
            throw new IllegalArgumentException(PARAMS[q] + " range " + (int) r[0] + " to " + (int) r[1]);
        }
        return (int) Math.round((unit - r[0]) / (r[1] - r[0]) * 100);
    }

    /** The engine's 0-100 position in the parameter's unit. */
    public static double pctToUnit(int q, float pct) {
        double[] r = unitRange(q);
        return r[0] + pct / 100.0 * (r[1] - r[0]);
    }

    private static int bitOf(int q) {
        return 1 << (q + 1);
    }

    /** Takes the parameter / category tokens (Focus, Color, Beam, Intensity, one parameter) out of {@code head} and returns
     * them as a mask (0 when none was there). */
    private int paramMask(List<String> head) {
        int mask = 0;
        for (int j = 0; j < head.size(); ) {
            String x = head.get(j);
            boolean bare = j + 1 >= head.size() || !isNumber(head.get(j + 1));
            int m = 0;
            switch (x) {
                case "CATINT" -> m = 1;
                case "CATFOCUS" -> m = catMask(0);
                case "CATCOLOR" -> m = catMask(1);
                case "CATBEAM" -> m = catMask(2);
                case "CATSHUTTER" -> {
                    for (int q : ENC_PARAMS[3]) {
                        m |= bitOf(q);
                    }
                }
                case "IP" -> m = bare ? 1 : 0;
                case "FP" -> m = bare ? catMask(0) : 0;
                case "CP" -> m = bare ? catMask(1) : 0;
                case "BP" -> m = bare ? catMask(2) : 0;
                default -> {
                    if (x.startsWith("PARAM")) {
                        m = bitOf(Integer.parseInt(x.substring(5)));
                    }
                }
            }
            if (m != 0) {
                mask |= m;
                head.remove(j);
            } else {
                j++;
            }
        }
        return mask;
    }

    private static int catMask(int cat) {
        int m = 0;
        for (int q = 0; q < NP; q++) {
            m |= category(q) == cat ? bitOf(q) : 0;
        }
        return m;
    }

    /** True when parameter q (INT = intensity) of the channel is captured, wholly or by itself. */
    public boolean capturedP(int ch, int q) {
        return captured[ch] || (capP[ch] & bitOf(q)) != 0;
    }

    /** Any Capture / Null / Park of this channel, whole or by parameter. */
    public boolean anyCaptured(int ch) {
        return captured[ch] || capP[ch] != 0;
    }

    public boolean anyNulled(int ch) {
        return nulled[ch] || nullP[ch] != 0;
    }

    public boolean anyParkedP(int ch) {
        return parkP[ch] != 0;
    }

    /** [Capture] [Capture]: every later manual change is captured. */
    public boolean captureLatch;
    /** The last executed command line, for [Shift] & [Enter]. */
    List<String> lastLine = new ArrayList<>();
    /** The last five executed command lines and channel sets: [Shift]&[Enter] / [Shift]&[At] loop through them. */
    private final java.util.ArrayList<List<String>> lineHist = new java.util.ArrayList<>();
    private List<String> repostShown, lastChansShown;
    private int repostPos, lastChansPos;
    /** The last five selections ([Select Last] loops them, as on Eos). */
    private final java.util.ArrayDeque<int[]> selHistory = new java.util.ArrayDeque<>();
    private int selHistoryPos = -1;
    /** [Next] / [Last] walk this list (the selection they started from); [Select Last] gives it back. */
    private int[] walkList = new int[0];
    /** G2: the element sizes of the walk list, and the element [Next] / [Last] is on. */
    private int[] walkElems;
    /** Manual values (+ 1) that an Update put into a cue that is not the active one: shown magenta while they are unchanged. */
    public final int[] manUpdI = new int[CHANNELS], manUpdP = new int[CHANNELS * NP];

    /** Whether the manual value of a channel's parameter (INT intensity) is one that was updated into an inactive cue. */
    public boolean manualUpdated(int ch, int q) {
        return q == INT ? prog[ch] >= 0 && manUpdI[ch] == prog[ch] + 1 : progP[ch][q] >= 0 && manUpdP[ch * NP + q] == progP[ch][q] + 1;
    }
    private int walkIdx = -1;

    private int[] walkElem(int i) {
        int at = 0;
        for (int j = 0; j < i; j++) {
            at += walkElems[j];
        }
        return Arrays.copyOfRange(walkList, at, at + walkElems[i]);
    }
    /** [Undo] on an empty line opens the command history with the last command in gold; [Undo] again adds the one before;
     * [Enter] undoes them. */
    public boolean undoPending;
    public int undoCount;
    private boolean undoOpenedHistory;

    /** The history opened for Undo closes again when the undo is done or dropped, as the CIA view does on Eos. */
    private void closeUndoHistory() {
        if (undoOpenedHistory && displays.current(1) == Displays.HISTORY) {
            displays.close(1, displays.active[1]);
        }
        undoOpenedHistory = false;
    }
    /** {Make Null}: the channel keeps its look on stage but Record ignores it (grey with an N), until Go To Cue. */
    public final boolean[] nulled = new boolean[CHANNELS];
    /** Rem Dim is on: the stage before it, to put back when [Rem Dim] is pressed again. */
    public boolean remDim;
    private int[] remDimSaved;
    /** Rem Dim was set by a finished command: the next key other than Next / Last / Rem Dim ends the mode. */
    private boolean remDimLive;
    /** [About] plus a key: Live (DMX), Address, Park, Part, Cue, Mark, Label, Time, Path; double-tapping the key latches it. */
    public String aboutMode = "";
    private boolean aboutArm, aboutLatched;

    /** About Channel (Eos): the section the buttons chose (0 Current Value, 1 Background, 2 Moves, 3 Usage, 4 Patch, 5 Fixture Notes,
     * 6 Lamp Controls), the Link icon that ties it to the command line, and the size {A} (0 small, 1 medium, 2 large). */
    public int aboutSection, aboutSize = 1;
    public boolean aboutLink = true;
    public static final String[] ABOUT_SECTIONS = {"Current Value", "Background", "Moves", "Usage", "Patch", "Fixture Notes", "Lamp Controls"};

    /** Linked, About Channel follows the first channel selected. */
    private void linkAbout() {
        if (aboutLink && aboutCh >= 0 && selection.length > 0 && selection[0] != aboutCh) {
            aboutCh = selection[0];
        }
    }

    /** The lines of an About Channel section other than Current Value. */
    public List<String> aboutSectionLines(int ch) {
        List<String> r = new ArrayList<>();
        var ft = fixture(ch);
        switch (aboutSection) {
            case 1 -> {
                String keep = aboutMode;
                aboutMode = "CUE";
                r.addAll(aboutModeLines(ch));
                aboutMode = keep;
            }
            case 2 -> {
                lists.forEach((l, cl) -> cl.forEach((key, c) -> {
                    int np = 0;
                    for (int q = 0; q < NP; q++) {
                        np += c.explP[ch * NP + q] ? 1 : 0;
                    }
                    if (c.expl[ch] || np > 0) {
                        r.add("Cue " + l + "/" + cueName(key) + (c.expl[ch] ? "  intensity " + Byte.toUnsignedInt(c.levels[ch]) + "%" : "") + (np > 0 ? "  " + np + " parameter" + (np == 1 ? "" : "s") : ""));
                    }
                }));
                if (r.isEmpty()) {
                    r.add("No cue moves this channel");
                }
            }
            case 3 -> {
                groups.forEach((n, g) -> {
                    if (Arrays.stream(g).anyMatch(x -> x == ch)) {
                        r.add("Group " + cueName(n));
                    }
                });
                for (int sb = 0; sb < SUBS; sb++) {
                    if (subContent[sb][ch] != 0) {
                        r.add("Sub " + (sb + 1) + (subLabel(sb).isEmpty() ? "" : " " + subLabel(sb)));
                    }
                }
                palettes.forEach((kind, mp) -> mp.forEach((n, v) -> {
                    for (int q = -1; q < NP; q++) {
                        if (v[ch * (NP + 1) + q + 1] >= 0) {
                            r.add(label(kind) + " " + cueName(n));
                            break;
                        }
                    }
                }));
                int cn = 0;
                for (var cl : lists.values()) {
                    for (var c : cl.values()) {
                        cn += c.expl[ch] ? 1 : 0;
                    }
                }
                r.add("Recorded in " + cn + " cue" + (cn == 1 ? "" : "s"));
            }
            case 4 -> {
                r.add("Type: " + ft.name());
                r.add(g5.unpatchedNear(ch));
                r.add(patch[ch] > 0 ? "Address: " + addrStr(patch[ch]) + " to " + addrStr(patch[ch] + g5b.footprint(ch) - 1) : "Unpatched");
                if (g5b.cells[ch] > 0) {
                    r.add("Multicell: " + g5b.cells[ch] + " cells (" + (ch + 1) + ".1 - " + (ch + 1) + "." + g5b.cells[ch] + ")");
                }
                var parts = chParts.get(ch);
                if (parts != null) {
                    parts.forEach((pn, v) -> r.add("Part " + pn + ": " + LIBRARY.get(v[0]).name() + (v[1] > 0 ? "  address " + addrStr(v[1]) : "  unpatched")));
                }
                String at = attrTags(ch) + (preheat[ch] > 100 ? " Preheat Preset" : preheat[ch] > 0 ? " Preheat " + preheat[ch] + "%" : "");
                r.add("Attributes: " + (at.isBlank() ? "none" : at.trim()));
            }
            case 5 -> {
                r.add(ft.maker() + " " + ft.model() + (ft.mode().isEmpty() ? "" : "  mode " + ft.mode()));
                StringBuilder sb = new StringBuilder("Parameters: ");
                for (int q = 0; q < NP; q++) {
                    if (ft.has(q)) {
                        double[] rg = ft.range(q);
                        sb.append(PARAMS[q]).append(' ').append(rg[0]).append("-").append(rg[1]).append("  ");
                    }
                }
                r.add(sb.toString().trim());
            }
            case 6 -> {
                r.add("Tap an action to apply it to the selection");
                r.add("Home: every parameter to home");
                r.add("Center: pan and tilt to 50");
                r.add("Open White: full white, open gobo");
                r.add("Flip: pan half a turn, tilt mirrored");
            }
            default -> { }
        }
        return r;
    }

    /** The lines About Channel shows for the current About modifier. */
    public List<String> aboutModeLines(int ch) {
        List<String> r = new ArrayList<>();
        var ft = fixture(ch);
        Cue pc = playCue();
        switch (aboutMode) {
            case "LIVE" -> {
                r.add("DMX output of channel " + (ch + 1) + (patch[ch] > 0 ? "" : " (unpatched)"));
                byte[] d = dmxAll();
                for (int i = 0; i < fixtureOwn(ch).slots().length && patch[ch] > 0 && patch[ch] + i <= d.length; i++) {
                    r.add(addrStr(patch[ch] + i) + "  " + Byte.toUnsignedInt(d[patch[ch] + i - 1]));
                }
            }
            case "ADDRESS" -> r.add(patch[ch] > 0 ? "Address " + addrStr(patch[ch]) + " to " + addrStr(patch[ch] + fixtureOwn(ch).slots().length - 1) : "Unpatched");
            case "PARK" -> {
                r.add(parked[ch] >= 0 ? "Intensity parked at " + parked[ch] + "%" : parkScale[ch] >= 0 ? "Intensity scaled to " + parkScale[ch] + "%" : "Intensity not parked");
                for (int q = 0; q < NP; q++) {
                    if ((parkP[ch] & bitOf(q)) != 0) {
                        r.add(PARAMS[q] + " parked at " + parkPV[ch][q]);
                    }
                }
            }
            case "PART" -> {
                var m = chParts.get(ch);
                r.add(m == null || m.isEmpty() ? "No parts" : m.size() + " extra parts");
                if (m != null) {
                    m.forEach((pn, v) -> r.add("Part " + pn + "  address " + v[1]));
                }
            }
            case "CUE" -> {
                r.add(pc == null ? "No cue playing" : "Cue " + cueName(current) + ": intensity " + trackedLevel(cues, current, ch) + "%  "
                        + (pc.expl[ch] ? "stored in this cue" : "tracked"));
                for (int q = 0; q < NP && pc != null; q++) {
                    if (ft.has(q)) {
                        r.add(PARAMS[q] + " " + trackedParam(cues, current, ch, q) + (pc.explP[ch * NP + q] ? "  (stored)" : "  (tracked)"));
                    }
                }
            }
            case "MARK" -> {
                r.add("Mark in this cue: " + (pc != null && pc.markCh[ch] ? "yes" : "no") + "   Manual mark: " + (progMark[ch] ? "yes" : "no"));
                r.add("A later cue marks it: " + (markingLater(ch) ? "yes" : "no"));
            }
            case "LABEL" -> r.add("Label: " + (chanLabel(ch).isEmpty() ? "(none)" : chanLabel(ch)));
            case "TIME" -> {
                String[] n = {"Intensity up", "Focus", "Color", "Beam"};
                for (int k = 0; k < 4; k++) {
                    int t = pc == null ? -1 : pc.chTime[ch * 4 + k];
                    r.add(n[k] + " time: " + (t >= 0 ? t / 10.0 + " s" : "cue time") + (progTime[ch * 4 + k] >= 0 ? "   manual " + progTime[ch * 4 + k] / 10.0 + " s" : ""));
                }
            }
            case "PATH" -> r.add("Path: default (use Path in the cue to change)");
            default -> { }
        }
        return r;
    }

    /** Command-line search (Shift+About): the text typed so far; History shows only the lines holding it. */
    public boolean searchOn;
    public String searchText = "";
    /** Chan Check (1), Address Check (2) and Flash (3): Next / Last step, any other key ends the mode. */
    private int checkMode, checkIdx, checkLevel, checkAddr;
    private int[] checkList = new int[0];

    private boolean checkKey(List<String> t) {
        return t.contains("CHCHECK") || t.contains("CHECK") || t.contains("FLASHSK");
    }

    /** {Chan Check}: 1 At 70 {Chan Check} Enter; {Address} 1 At Full {Check} Enter; {chans} {Flash} Enter. */
    private void checkCommand(List<String> t) {
        endCheck();
        int ci = Math.max(t.indexOf("CHCHECK"), Math.max(t.indexOf("CHECK"), t.indexOf("FLASHSK")));
        List<String> head = new ArrayList<>(t.subList(0, ci));
        int at = head.indexOf("AT");
        if (!head.isEmpty() && head.get(0).equals("ADDRESS")) {
            int a = (int) number(head, 1);
            if (a >= 1 && a <= 512) {
                a = absAddr(universe + 1, a);
            }
            if (a < 1 || a > UNIVERSES * 512) {
                throw new IllegalArgumentException("address 1-512");
            }
            checkLevel = at >= 0 && at + 1 < head.size() ? dmxValue(head.subList(at + 1, head.size())) : 255;
            checkAddr = a;
            checkMode = 2;
            addrLive.put(a, checkLevel);
            message = "Address Check " + addrStr(a) + " (Next / Last to step)";
            return;
        }
        int[] sel = at != 0 && !head.isEmpty() ? parseSelection(new ArrayList<>(head.subList(0, at < 0 ? head.size() : at))) : selection;
        if (sel.length == 0) {
            throw new IllegalArgumentException("no channels selected");
        }
        boolean flash = t.contains("FLASHSK");
        checkLevel = at >= 0 && at + 1 < head.size() ? level(head.subList(at + 1, head.size())) : 100;
        List<Integer> l = new ArrayList<>();
        for (int ch = 0; ch < CHANNELS; ch++) {
            if (patch[ch] > 0 || ch == sel[0]) {
                l.add(ch);
            }
        }
        checkList = l.stream().mapToInt(Integer::intValue).toArray();
        checkIdx = Math.max(0, l.indexOf(sel[0]));
        checkMode = flash ? 3 : 1;
        selection = new int[] {sel[0]};
        if (!flash) {
            prog[sel[0]] = checkLevel;
        }
        message = (flash ? "Flash " : "Chan Check ") + (sel[0] + 1) + " (Next / Last to step)";
    }

    private void stepCheck(int d) {
        if (checkMode == 2) {
            addrLive.remove(checkAddr);
            int base = (checkAddr - 1) / 512 * 512;
            checkAddr = base + Math.floorMod(checkAddr - 1 - base + d, 512) + 1;
            addrLive.put(checkAddr, checkLevel);
            message = "Address Check " + addrStr(checkAddr);
            return;
        }
        int cur = checkList[checkIdx];
        prog[cur] = -1;
        checkIdx = Math.floorMod(checkIdx + d, checkList.length);
        cur = checkList[checkIdx];
        selection = new int[] {cur};
        if (checkMode == 1) {
            prog[cur] = checkLevel;
        }
        message = (checkMode == 3 ? "Flash " : "Chan Check ") + (cur + 1);
    }

    private void endCheck() {
        if (checkMode == 2) {
            addrLive.remove(checkAddr);
        } else if (checkMode != 0 && checkList.length > 0) {
            prog[checkList[checkIdx]] = -1;
        }
        checkMode = 0;
    }

    /** Whether Chan Check, Address Check or Flash is running (for the tests). */
    public int checkMode() {
        return checkMode;
    }
    /** Live RemDim level (Setup default 0). */
    public static final int REMDIM_LEVEL = 0;
    /** [Level] key level (Setup default 80). */
    public static final int LEVEL_KEY = 80;

    /** Remembers the selection being replaced, for [Select Last]. */
    void rememberSelection(int[] old) {
        if (old.length == 0 || !selHistory.isEmpty() && Arrays.equals(selHistory.peekFirst(), old)) {
            return;
        }
        selHistory.addFirst(old.clone());
        while (selHistory.size() > 5) {
            selHistory.removeLast();
        }
        selHistoryPos = -1;
    }

    boolean selectionTokensOnly(List<String> l) {
        return !l.isEmpty() && l.stream().allMatch(this::isSelectionToken);
    }

    /** {Highlight} level set with {Highlight} [At] n (-1 the Setup highlight level). */
    public int hiTemp = -1;
    /** [chans] [Highlight] [Rem Dim] [n]: a temporary Highlight Rem Dim level (-1 the Setup one). */
    public int hiRemTemp = -1;
    /** Setup Highlight Preset / Lowlight Preset: a preset number whose intensities replace the highlight / lowlight levels (0 none). */
    public int hiPreset, loPreset;
    /** Eos p.488 / p.533: Live Rem Dim Level and Highlight Rem Dim may be a preset (0 none): each channel in it dims to its intensity. */
    public int remDimPreset, hiRemPreset;

    /** Effect Learn Time (Eos p.662): the effect being learnt (-1 none), whether Discrete Steps, and the tap times. */
    public int learnFx = -1, learnStep;
    public boolean learnDiscrete;
    public final List<Long> learnTaps = new ArrayList<>();

    /** Set when [At] has added steps in Discrete Steps mode: the next [Enter] goes back to the first step. */
    public boolean learnAdded;

    /** Eos p.662: a step-based effect's step takes the tapped time as its step time; an absolute effect's action takes it as its
     * fade / dwell time: the fade it already has stays (up to the gap) and the rest of the gap is the dwell. */
    private static void learnSet(Effects.Effect e, Effects.Step st, long gapMs) {
        int t = (int) Math.max(1, Math.round(gapMs / 100.0));
        st.stepTime = t;
        if (e.type == Effects.ABSOLUTE) {
            st.in = Math.min(st.in, t);
            st.dwell = t - st.in;
        }
    }

    /** [At] in Discrete Steps Learn Time (Eos p.663): a new step at the end of the effect, its time the time since the last tap. */
    public void learnAdd(long ms) {
        Effects.Effect e = fx.effects.get(learnFx);
        if (e == null || !learnDiscrete) {
            return;
        }
        Effects.Step ns = e.chart.isEmpty() ? new Effects.Step() : e.chart.get(e.chart.size() - 1).copy();
        e.chart.add(ns);
        if (!learnTaps.isEmpty()) {
            learnSet(e, ns, ms - learnTaps.get(learnTaps.size() - 1));
        }
        learnTaps.add(ms);
        learnAdded = true;
        learnStep = e.chart.size() - 1;
        fxStep = learnStep;
        message = "Effect " + learnFx + " " + (e.type == Effects.ABSOLUTE ? "action " : "step ") + e.chart.size() + " added (Enter: back to the first)";
    }

    /** One [Enter] in Learn Time mode. Sample BPM: the average of the last three taps' gaps sets the BPM and the running effect
     * follows; Discrete Steps: the time since the last tap becomes the next step's step time. */
    public void learnTap(long ms) {
        Effects.Effect e = fx.effects.get(learnFx);
        if (e == null) {
            learnFx = -1;
            return;
        }
        if (learnDiscrete) {
            if (learnAdded) {
                // Eos p.663: [Enter] after steps were added with [At] sends you back to the first step
                learnAdded = false;
                learnStep = 0;
                learnTaps.clear();
                learnTaps.add(ms);
                message = "Effect " + learnFx + " Learn Time: back to " + (e.type == Effects.ABSOLUTE ? "action" : "step") + " 1";
                return;
            }
            if (!learnTaps.isEmpty() && !e.chart.isEmpty()) {
                long gap = ms - learnTaps.get(learnTaps.size() - 1);
                learnSet(e, e.chart.get(Math.min(learnStep, e.chart.size() - 1)), gap);
                learnStep = (learnStep + 1) % e.chart.size();
                message = "Effect " + learnFx + " " + (e.type == Effects.ABSOLUTE ? "action " : "step ") + learnStep + " time " + gap / 1000.0 + " s";
            }
            learnTaps.add(ms);
            return;
        }
        learnTaps.add(ms);
        while (learnTaps.size() > 3) {
            learnTaps.remove(0);
        }
        if (learnTaps.size() < 2) {
            message = "Effect " + learnFx + " Learn Time: tap again";
            return;
        }
        double gap = (learnTaps.get(learnTaps.size() - 1) - learnTaps.get(0)) / (double) (learnTaps.size() - 1);
        double bpm = Math.max(1, Math.min(1000, 60000.0 / gap));
        e.cycle = (int) Math.max(1, Math.round(600 / bpm) * (e.type == Effects.STEP ? Math.max(1, e.steps) : 1));
        e.bpm = (int) Math.round(bpm);
        message = "Effect " + learnFx + " learnt " + e.bpm + " BPM";
    }

    /** [chans] [Category / parameter] [Home] [Enter]: those non-intensity parameters go to home (never the intensity);
     * with no channels typed the selection is used. */
    private void homeCommand(List<String> t) {
        int hi = t.indexOf("HOME");
        List<String> head = new ArrayList<>(t.subList(0, hi));
        boolean[] want = new boolean[NP];
        boolean any = false;
        while (!head.isEmpty()) {
            String last = head.get(head.size() - 1);
            if (last.startsWith("PARAM")) {
                int q = Integer.parseInt(last.substring(5));
                if (q != INT) {
                    want[q] = true;
                    any = true;
                }
            } else if (last.equals("FP") || last.equals("CP") || last.equals("BP")) {
                int cat = last.equals("FP") ? 0 : last.equals("CP") ? 1 : 2;
                for (int q = 0; q < NP; q++) {
                    want[q] |= category(q) == cat;
                }
                any = true;
            } else {
                break;
            }
            head.remove(head.size() - 1);
        }
        int[] chans = head.isEmpty() ? selection : parseSelection(head);
        if (chans.length == 0) {
            throw new IllegalArgumentException("no channels");
        }
        for (int ch : chans) {
            for (int q = 0; q < NP; q++) {
                if (!any || want[q]) {
                    progP[ch][q] = g3.homeValue(ch, q);
                }
            }
        }
        selection = chans;
        message = "Home: " + chans.length + " ch";
    }

    /** The line is empty or a selection, followed by one [At]. */
    private boolean selectionLine0() {
        List<String> head = tokens.subList(0, tokens.size() - 1);
        return head.isEmpty() || head.stream().allMatch(this::isSelectionToken);
    }

    /** "Chan 1 Thru 5 + 9" as command-line tokens for a channel list. */
    private List<String> selectionTokens(int[] sel) {
        List<String> r = new ArrayList<>();
        r.add("CHAN");
        for (int i = 0; i < sel.length; i++) {
            int j = i;
            while (j + 1 < sel.length && sel[j + 1] == sel[j] + 1) {
                j++;
            }
            if (i > 0) {
                r.add("PLUS");
            }
            r.add(Integer.toString(sel[i] + 1));
            if (j > i) {
                r.add("THRU");
                r.add(Integer.toString(sel[j] + 1));
                i = j;
            }
        }
        return r;
    }

    private boolean isSelectionToken(String x) {
        return isNumber(x) || x.equals("CHAN") || x.equals("THRU") || x.equals("PLUS") || x.equals("MINUS") || x.equals("GROUP") || x.equals("LPAREN") || x.equals("RPAREN");
    }

    /** True when the line is a channel / group selection (the keys [Full], [Out] and [Level] can follow without [At]). */
    private boolean selectionLine() {
        return !tokens.isEmpty() && (tokens.get(0).equals("CHAN") || tokens.get(0).equals("GROUP") || isNumber(tokens.get(0)))
                && tokens.stream().allMatch(this::isSelectionToken);
    }
    /** Groups by number: their channels in order. */
    public final TreeMap<Integer, int[]> groups = new TreeMap<>(TORDER);
    public final Displays displays = new Displays();
    public final Effects fx = new Effects();
    /** Moving lights that follow a player: Focus Points and the trackables (the players). */
    public final Tracking tracking = new Tracking(this);

    {
        fx.aimer = tracking::aim;
    }

    {
        fx.pal = (kind, n, ch, q) -> {
            var m = palettes.get(kind);
            int[] v = m == null ? null : m.get(n);
            return v == null ? -1 : v[palSlot(ch, q)];
        };
    }
    /** Color Picker state: library (-1 none, -2 the show's colour palettes), sort (0 none, 1 hue, 2 similar), cone, gamut, brightness. */
    public int cpLib = -1, cpSort, cpGamut = -1, cpBright = 100;
    /** Color Picker: the colour space of the chart area (ColorPicker.SPACES) and the gel match mode (ColorPicker.MATCH). */
    public int cpSpace, cpMatch;

    /** A slider of the HSB / RGB / CMY spaces (bar 0-2) set to {@code f} (0-1). */
    public void pickComp(int space, int bar, double f) {
        float[] c = pickerRgb();
        double[] hsb = ColorPicker.hsb(c[0], c[1], c[2]);
        double v = Math.max(0, Math.min(1, f));
        if (space == 3) {
            double h = bar == 0 ? v * 359.99 : hsb[0], s = bar == 1 ? v : hsb[1], br = bar == 2 ? v : hsb[2];
            int[] rgb = ColorPicker.hsv(h, s, 1);
            cpBright = (int) Math.round(br * 100);
            setColor(rgb[0], rgb[1], rgb[2]);
            return;
        }
        double[] rgb = {c[0], c[1], c[2]};
        if (space == 5) {
            rgb = new double[] {100 - c[0], 100 - c[1], 100 - c[2]};
        }
        rgb[bar] = v * 100;
        if (space == 5) {
            rgb = new double[] {100 - rgb[0], 100 - rgb[1], 100 - rgb[2]};
        }
        double m = Math.max(rgb[0], Math.max(rgb[1], rgb[2]));
        cpBright = (int) Math.round(m);
        setColor(m <= 0 ? 100 : rgb[0] * 100 / m, m <= 0 ? 100 : rgb[1] * 100 / m, m <= 0 ? 100 : rgb[2] * 100 / m);
    }

    /** A point of the HS wheel: hue 0-360, saturation 0-1. */
    public void pickHS(double hue, double sat) {
        int[] rgb = ColorPicker.hsv(hue % 360, Math.max(0, Math.min(1, sat)), 1);
        setColor(rgb[0], rgb[1], rgb[2]);
    }

    /** A gel as the match mode applies it: Brightest at full brightness, Spectral as dim as the gel, Hybrid between. */
    public void pickGel(ColorPicker.Gel g) {
        double m = Math.max(1, Math.max(g.r(), Math.max(g.g(), g.b())));
        double lum = (0.2126 * g.r() + 0.7152 * g.g() + 0.0722 * g.b()) / 100.0;
        double k = cpMatch == 0 ? 1 : cpMatch == 1 ? Math.max(0.05, lum) : (1 + Math.max(0.05, lum)) / 2;
        int keep = cpBright;
        cpBright = (int) Math.round(100 * k);
        setColor(g.r() * 100 / m, g.g() * 100 / m, g.b() * 100 / m);
        if (cpMatch == 0) {
            cpBright = keep;
        }
        gelOf.clear();
        for (int ch : selection) {
            if (fixture(ch).has(RED)) {
                gelOf.put(ch, new int[] {progP[ch][RED], progP[ch][GREEN], progP[ch][BLUE]});
                gelNames.put(ch, g.name());
            }
        }
    }

    /** Channels whose colour was set from a gel and still is (Eos shows a "G" next to such a channel): the RGB at the time. */
    public final java.util.Map<Integer, int[]> gelOf = new java.util.HashMap<>();
    public final java.util.Map<Integer, String> gelNames = new java.util.HashMap<>();

    public boolean gelFlag(int ch) {
        int[] v = gelOf.get(ch);
        return v != null && progP[ch][RED] == v[0] && progP[ch][GREEN] == v[1] && progP[ch][BLUE] == v[2];
    }

    /** The Tint tool (relative colour changes whatever the fixture's emitters): 0 cooler / warmer, 1 less / more saturated,
     * 2 less / more magenta, 3 hue back / forward; {@code dir} -1 or +1; every step is 5 %. Returns false with no colour light. */
    public boolean tint(int kind, int dir) {
        int n = 0;
        for (int ch : selection) {
            if (!fixture(ch).has(RED)) {
                continue;
            }
            double r = paramOut(ch, RED), g = paramOut(ch, GREEN), b = paramOut(ch, BLUE);
            double[] hsb = ColorPicker.hsb(r, g, b);
            switch (kind) {
                case 0 -> {
                    r = Math.min(100, Math.max(0, r + dir * 5));
                    b = Math.min(100, Math.max(0, b - dir * 5));
                }
                case 1 -> {
                    int[] rgb = ColorPicker.hsv(hsb[0], Math.max(0, Math.min(1, hsb[1] + dir * 0.05)), 1);
                    double k = hsb[2];
                    r = rgb[0] * k;
                    g = rgb[1] * k;
                    b = rgb[2] * k;
                }
                case 2 -> g = Math.min(100, Math.max(0, g - dir * 5));
                default -> {
                    int[] rgb = ColorPicker.hsv((hsb[0] + dir * 5 + 360) % 360, hsb[1], 1);
                    double k = hsb[2];
                    r = rgb[0] * k;
                    g = rgb[1] * k;
                    b = rgb[2] * k;
                }
            }
            progP[ch][RED] = (int) Math.round(r);
            progP[ch][GREEN] = (int) Math.round(g);
            progP[ch][BLUE] = (int) Math.round(b);
            n++;
        }
        message = n == 0 ? "Tint: select a colour light" : "Tint " + new String[] {"temperature", "saturation", "magenta", "hue"}[kind] + (dir > 0 ? " +" : " -") + ": " + n + " ch";
        return n > 0;
    }

    /** Hold Color Point (Spectrum tool): works only for colour systems of four or more emitters. */
    public boolean cpHold;

    public int colorEmitters(int ch) {
        return (fixture(ch).has(RED) ? 1 : 0) + (fixture(ch).has(GREEN) ? 1 : 0) + (fixture(ch).has(BLUE) ? 1 : 0);
    }

    public void holdToggle() {
        int max = 0;
        for (int ch : selection) {
            max = Math.max(max, colorEmitters(ch));
        }
        if (max < 4) {
            cpHold = false;
            message = "Hold Color Point only works for colour systems of 4 or more parameters";
        } else {
            cpHold = !cpHold;
            message = "Hold Color Point " + (cpHold ? "on" : "off");
        }
    }

    /** A bar of the Spectrum tool (0 red, 1 green, 2 blue emitter) set to {@code v} percent on the selected colour lights. */
    public void spectrumSet(int emitter, double v) {
        int q = emitter == 0 ? RED : emitter == 1 ? GREEN : BLUE, n = 0;
        for (int ch : selection) {
            if (fixture(ch).has(q)) {
                progP[ch][q] = (int) Math.round(Math.max(0, Math.min(100, v)));
                n++;
            }
        }
        if (n > 0) {
            cpPicked[emitter] = (float) Math.max(0, Math.min(100, v));
        }
        message = n == 0 ? "Spectrum: select a colour light" : new String[] {"Red", "Green", "Blue"}[emitter] + " " + Math.round(v) + "%";
    }
    /** The colour last picked (RGB 0-100), shown when no colour channel is selected. */
    public float[] cpPicked = {100, 100, 100};
    public boolean cpCone;

    /** The Gel Picker window (opened by ML Controls' Gel button or the picker's Gels tool): the library, the Find text and the last gel. */
    public boolean gelWin;
    public int gelLib;
    public String gelFind = "";
    public String gelLast = "";

    /** The gels the window lists: the library's catalogue, narrowed by Find (a number or part of a name). */
    public List<ColorPicker.Gel> gelWindowList() {
        List<ColorPicker.Gel> l = new ArrayList<>();
        String f = gelFind.toLowerCase();
        for (ColorPicker.Gel g : ColorPicker.gels(gelLib)) {
            if (f.isEmpty() || g.name().toLowerCase().contains(f) || g.title().toLowerCase().contains(f)) {
                l.add(g);
            }
        }
        return l;
    }

    public void gelPick(int idx) {
        List<ColorPicker.Gel> l = gelWindowList();
        if (idx < 0 || idx >= l.size()) {
            return;
        }
        ColorPicker.Gel g = l.get(idx);
        pickGel(g);
        gelLast = g.name();
        message = "Gel " + g.name() + (g.title().isEmpty() ? "" : " " + g.title());
    }

    /** The Find box: the number typed on the keypad filters the list; with nothing typed it clears the filter. */
    public void gelFindKey() {
        if (tokens.size() == 1 && isNumber(tokens.get(0))) {
            gelFind = tokens.get(0);
            tokens.clear();
            message = "Gels matching " + gelFind + ": " + gelWindowList().size();
        } else {
            gelFind = "";
            message = "Type a gel number on the keypad, then tap Find";
        }
        displays.scroll[0] = displays.scroll[1] = 0;
    }

    /** The gels the Color Picker shows now. */
    public List<ColorPicker.Gel> gels() {
        List<ColorPicker.Gel> l = new ArrayList<>();
        if (cpLib == -2) {
            palettes.get("CP").forEach((n, v) -> {
                int ch = 0;
                while (ch < CHANNELS - 1 && v[palSlot(ch, RED)] < 0) {
                    ch++;
                }
                l.add(new ColorPicker.Gel("CP " + n, Math.max(0, v[palSlot(ch, RED)]), Math.max(0, v[palSlot(ch, GREEN)]), Math.max(0, v[palSlot(ch, BLUE)])));
            });
        } else if (cpLib >= 0) {
            l.addAll(ColorPicker.gels(cpLib));
        }
        float[] cur = pickerRgb();
        java.util.function.ToDoubleFunction<ColorPicker.Gel> dist = g -> Math.abs(g.r() - cur[0]) + Math.abs(g.g() - cur[1]) + Math.abs(g.b() - cur[2]);
        if (cpCone) {
            l.removeIf(g -> dist.applyAsDouble(g) > 90);
        }
        if (cpSort == 1) {
            l.sort(java.util.Comparator.comparingDouble(g -> {
                float[] hsb = java.awt.Color.RGBtoHSB(g.r() * 255 / 100, g.g() * 255 / 100, g.b() * 255 / 100, null);
                return hsb[0];
            }));
        } else if (cpSort == 2) {
            l.sort(java.util.Comparator.comparingDouble(dist));
        } else if (cpSort == 3) {
            l.sort(java.util.Comparator.comparingInt(g -> {
                String d = g.name().replaceAll("[^0-9]", "");
                return d.isEmpty() ? Integer.MAX_VALUE : Integer.parseInt(d.length() > 6 ? d.substring(0, 6) : d);
            }));
        }
        return l;
    }

    /** The colour of the first selected channel (RGB 0-100), white if none. */
    public float[] pickerRgb() {
        for (int ch : selection) {
            if (fixture(ch).has(RED)) {
                return new float[] {paramLive(ch, RED), paramLive(ch, GREEN), paramLive(ch, BLUE)};
            }
        }
        return cpPicked.clone();
    }

    /** Sets the selected channels' colour (RGB 0-100, scaled by the picker brightness). */
    public void setColor(double r, double g, double b) {
        if (staging && !inStage) {
            runStaged(() -> setColor(r, g, b));
            return;
        }
        cpPicked = new float[] {(float) r * cpBright / 100F, (float) g * cpBright / 100F, (float) b * cpBright / 100F};
        int n = 0;
        if (g5b.setColorCells((int) Math.round(r * cpBright / 100), (int) Math.round(g * cpBright / 100), (int) Math.round(b * cpBright / 100))) {
            return;
        }
        for (int ch : selection) {
            if (fixture(ch).has(RED)) {
                progP[ch][RED] = (int) Math.round(r * cpBright / 100);
                progP[ch][GREEN] = (int) Math.round(g * cpBright / 100);
                progP[ch][BLUE] = (int) Math.round(b * cpBright / 100);
                n++;
            }
        }
        message = n == 0 ? "Colour picked - select a colour light (e.g. an LED Fresnel or RGB type in Patch) to apply it" : "Color: " + n + " ch";
    }

    /** Picks a chromaticity on the chart. */
    public void pickXY(double x, double y) {
        if (cpGamut >= 0) {
            // a press outside the chosen gamut triangle lands on its nearest edge point
            double[] c = ColorPicker.clampToGamut(ColorPicker.GAMUT_XY[cpGamut], x, y);
            x = c[0];
            y = c[1];
        }
        double[] c = ColorPicker.rgb(x, y);
        setColor(c[0] * 100, c[1] * 100, c[2] * 100);
    }
    /** Blind: commands edit a record target instead of the stage: {@code blindKind} CUE (key {@code blindKey} in the list),
     * IP / FP / CP / BP / PRESET (number), or SUB (index). Nothing done in Blind reaches the stage. */
    public boolean blind;
    public int blindKey = -1;
    public String blindKind = "CUE";
    /** The cue list the Blind cue is in (-1: the master's list): selecting another list in Blind moves only this. */
    public int blindList = -1;

    /** The cues of the Blind cue's list. */
    public TreeMap<Integer, Cue> blindCues() {
        return blindList > 0 && lists.containsKey(blindList) ? lists.get(blindList) : cues;
    }

    private TreeMap<Integer, Cue> blindCuesFor(int l) {
        return lists.getOrDefault(l, new TreeMap<>());
    }

    String blindCueLabelOf(int key) {
        int bk = blindKey;
        blindKey = key;
        try {
            return blindCueLabel(key);
        } finally {
            blindKey = bk;
        }
    }

    private String blindCueLabel(int key) {
        int l = blindList > 0 ? blindList : list;
        return (l == 1 ? "" : l + "/") + cueName(key);
    }
    /** [About] on a channel (-1: the console's About), and [Data] latched. */
    public int aboutCh = -1;
    /** Setup (Eos Browser > Setup), in tenths of a second: System > Cue Settings default cue time, Back time, Go To Cue time;
     * User > Manual Control sneak time. */
    public int cueTime = 30, backTime = BACK_TIME, goToTime = GTQ_TIME, sneakTime = SNEAK_DEFAULT * 10;
    /** More Setup: Cue Settings (default down time, default Focus / Color / Beam times (-1 = the up time), Mark time (0 = the
     * cue's time), AutoMark, Preheat time), Manual Control (Level, Plus %, Minus %, Rem Dim level, Highlight level, Lowlight
     * preset) and Record Defaults (Record Confirm, Delete Confirm). */
    public int downTime = 30, focusTime = -1, colorTime = -1, beamTime = -1, markTime, preheatTime = 10;
    public boolean autoMark;
    public int levelKey = LEVEL_KEY, plusPct = 10, minusPct = 10, remDimLevel = REMDIM_LEVEL, highlightLevel = 100, lowlightLevel = -1, highlightRemDim = -1; // Eos: with no Lowlight Preset the other channels are left alone (-1)
    public boolean recordConfirm = true, deleteConfirm = true;
    /** Setup > Record Defaults (Eos): Auto Playback (a stored cue or sub plays back and manual control is released), Record Effects In
     * Presets, the update modifiers Break Nested and Update Last Ref, Intensity Cue Only (intensity updates never track). */
    public boolean autoPlayback = true, recFxInPresets, breakNested = true, updateLastRef = true, intCueOnly;
    /** PSD: 0 Expanded Cue List, 1 Split PSD, 2 Fader Display; the fader page (of ten) of the Fader Display; the time shown counting
     * down (Setup > Displays > PSD Time Countdown). */
    public int psdFormat, psdFaderPage;
    public boolean psdCountdown;
    /** Setup > Displays (Eos): Blind opens on the last cue it showed; Next / Last in Blind step the channels of a selection on the
     * line; the Magic Sheet the Quick Access wand pops up (0 = the sheet in use); the pop-up Magic Sheet ignores zoom and scroll. */
    public boolean preserveBlind, blindNextTarget, popNavLock = true;
    public int popupMagic;
    public static final String[] PSD_FORMATS = {"Expanded Cue List", "Split PSD", "Fader Display"};
    /** Record Defaults > Update Mode: 0 Make Absolute, 1 Ref Only, 2 All, 3 Last Ref. */
    public int updateMode;
    public static final String[] UPDATE_MODES = {"Make Absolute", "Ref Only", "All", "Last Ref"};

    /** Setup > everything back to its default (Browser > Clear > Reset System). */
    public void resetSetup() {
        g3.resetSetup();
        g5.reset();
        cueTime = downTime = 30;
        focusTime = colorTime = beamTime = -1;
        markTime = 0;
        preheatTime = 10;
        autoMark = false;
        backTime = BACK_TIME;
        goToTime = GTQ_TIME;
        sneakTime = SNEAK_DEFAULT * 10;
        trackMode = true;
        levelKey = LEVEL_KEY;
        plusPct = minusPct = 10;
        remDimLevel = REMDIM_LEVEL;
        highlightLevel = 100;
        lowlightLevel = -1;
        highlightRemDim = -1;
        hiPreset = loPreset = remDimPreset = hiRemPreset = 0;
        recordConfirm = deleteConfirm = true;
        autoPlayback = breakNested = updateLastRef = true;
        recFxInPresets = intCueOnly = false;
        emergencyEarliest = false;
        updateMode = 0;
        refLabels = highContrast = true;
        groupBy5 = false;
        psdCountdown = false;
        preserveBlind = blindNextTarget = false;
        popNavLock = true;
        displays.navLock = true;
        popupMagic = 0;
        tableView = false;
    }
    private static final int[] PCT_STEPS = {0, 5, 10, 15, 20, 25, 30, 40, 50, 60, 70, 80, 90, 100};
    /** The Setup items: key, section, name. */
    public static final String[][] SETUP = {
        {"cueTime", "System", "Cue Settings: Default Up Time"}, {"downTime", "System", "Cue Settings: Default Down Time"},
        {"focusTime", "System", "Cue Settings: Default Focus Time"}, {"colorTime", "System", "Cue Settings: Default Color Time"},
        {"beamTime", "System", "Cue Settings: Default Beam Time"}, {"markTime", "System", "Cue Settings: Mark Time (0 = cue time)"},
        {"autoMark", "System", "Cue Settings: AutoMark"}, {"preheatTime", "System", "Cue Settings: Preheat Time"},
        {"backTime", "System", "Cue Settings: Back Time"},
        {"goToTime", "System", "Cue Settings: Go To Cue Time"}, {"track", "System", "Cue Settings: Tracking (else Cue Only)"},
        {"sneakTime", "User", "Manual Control: Sneak Time"}, {"levelKey", "User", "Manual Control: Level"},
        {"plusPct", "User", "Manual Control: Plus %"}, {"minusPct", "User", "Manual Control: Minus %"},
        {"remDimLevel", "User", "Manual Control: Rem Dim Level"}, {"highlightLevel", "User", "Manual Control: Highlight Level"},
        {"lowlightLevel", "User", "Manual Control: Lowlight Level"},
        {"hiPreset", "User", "Manual Control: Highlight Preset"}, {"loPreset", "User", "Manual Control: Lowlight Preset"}, {"highlightRemDim", "User", "Manual Control: Highlight Rem Dim"},
        {"remDimPreset", "User", "Manual Control: Rem Dim Preset"}, {"hiRemPreset", "User", "Manual Control: Highlight Rem Dim Preset"},
        {"recordConfirm", "User", "Record Defaults: Record Confirm"}, {"deleteConfirm", "User", "Record Defaults: Delete Confirm"},
        {"updateMode", "User", "Record Defaults: Update Mode"},
        {"autoPlayback", "User", "Record Defaults: Auto Playback"}, {"recFxInPresets", "User", "Record Defaults: Record Effects In Presets"},
        {"breakNested", "User", "Record Defaults: Break Nested"}, {"updateLastRef", "User", "Record Defaults: Update Last Ref"},
        {"intCueOnly", "User", "Record Defaults: Intensity Cue Only"}, {"emergencyEarliest", "User", "Record Defaults: Emergency Mark"},
        {"refLabels", "User", "Displays: Show Reference Labels"}, {"psdCountdown", "User", "Displays: PSD Time Countdown"},
        {"preserveBlind", "User", "Displays: Preserve Blind Cue"}, {"blindNextTarget", "User", "Displays: Blind Next/Last Affects Target"},
        {"popupMagic", "User", "Displays: Popup Magic Sheet"}, {"popNavLock", "User", "Displays: Popup Nav Lock"},
        {"table", "Device", "Displays: Live opens in Table view"}, {"contrast", "Device", "Displays: High Contrast"},
        {"group5", "Device", "Displays: Group channels by 5"}};
    /** Every Setup item: the engine's own, then the ones of {@link Gap3}. */
    public static String[][] setupItems() {
        List<String[]> all = new ArrayList<>(Arrays.asList(SETUP));
        all.addAll(Arrays.asList(Gap3.SETUP));
        all.addAll(Arrays.asList(Gap5.SETUP));
        List<String> order = List.of("System", "User", "Device");
        all.sort(java.util.Comparator.comparingInt(x -> order.indexOf(x[1]))); // stable: the sections stay together
        return all.toArray(new String[0][]);
    }
    static final int[] TIME_STEPS = {0, 5, 10, 20, 30, 50, 80, 100, 150, 200};

    /** A Setup item's value as text. */
    public String setupValue(String key) {
        return switch (key) {
            case "cueTime" -> cueTime / 10F + " s";
            case "backTime" -> backTime < 0 ? "[Cue] (the cue's own time)" : backTime / 10F + " s";
            case "goToTime" -> goToTime < 0 ? "[Cue] (the cue's own time)" : goToTime / 10F + " s";
            case "sneakTime" -> sneakTime / 10F + " s";
            case "downTime" -> downTime / 10F + " s";
            case "focusTime" -> focusTime < 0 ? "Cue time" : focusTime / 10F + " s";
            case "colorTime" -> colorTime < 0 ? "Cue time" : colorTime / 10F + " s";
            case "beamTime" -> beamTime < 0 ? "Cue time" : beamTime / 10F + " s";
            case "markTime" -> markTime == 0 ? "Disabled" : markTime / 10F + " s";
            case "preheatTime" -> preheatTime / 10F + " s";
            case "autoMark" -> autoMark ? "Enabled" : "Disabled";
            case "levelKey" -> levelKey + "%";
            case "plusPct" -> plusPct + "%";
            case "minusPct" -> minusPct + "%";
            case "remDimLevel" -> remDimLevel + "%";
            case "highlightLevel" -> highlightLevel + "%";
            case "lowlightLevel" -> lowlightLevel < 0 ? "None" : lowlightLevel + "%";
            case "hiPreset" -> hiPreset == 0 ? "None" : "Preset " + hiPreset;
            case "loPreset" -> loPreset == 0 ? "None" : "Preset " + loPreset;
            case "remDimPreset" -> remDimPreset == 0 ? "None" : "Preset " + remDimPreset;
            case "hiRemPreset" -> hiRemPreset == 0 ? "None" : "Preset " + hiRemPreset;
            case "highlightRemDim" -> highlightRemDim < 0 ? "Off" : highlightRemDim + "%";
            case "recordConfirm" -> recordConfirm ? "Yes" : "No";
            case "deleteConfirm" -> deleteConfirm ? "Yes" : "No";
            case "updateMode" -> UPDATE_MODES[updateMode];
            case "autoPlayback" -> autoPlayback ? "Yes" : "No";
            case "recFxInPresets" -> recFxInPresets ? "Yes" : "No";
            case "breakNested" -> breakNested ? "Yes" : "No";
            case "updateLastRef" -> updateLastRef ? "Yes" : "No";
            case "intCueOnly" -> intCueOnly ? "Yes" : "No";
            case "emergencyEarliest" -> emergencyEarliest ? "Earliest" : "Latest";
            case "track" -> trackMode ? "Yes" : "No";
            case "refLabels" -> refLabels ? "Yes" : "No";
            case "psdCountdown" -> psdCountdown ? "Yes" : "No";
            case "preserveBlind" -> preserveBlind ? "Yes" : "No";
            case "blindNextTarget" -> blindNextTarget ? "Yes" : "No";
            case "popupMagic" -> popupMagic == 0 ? "In use" : "Sheet " + popupMagic;
            case "popNavLock" -> popNavLock ? "On" : "Off";
            case "table" -> tableView ? "Yes" : "No";
            case "contrast" -> highContrast ? "Yes" : "No";
            case "group5" -> groupBy5 ? "Yes" : "No";
            default -> {
                String v3 = g3.setupValue(key);
                yield v3.isEmpty() ? g5.setupValue(key) : v3;
            }
        };
    }

    /** A tap on a Setup item: a yes/no item flips, a time steps to the next value. */
    public void setupTap(String key) {
        switch (key) {
            case "cueTime" -> cueTime = nextStep(cueTime);
            case "backTime" -> backTime = backTime >= TIME_STEPS[TIME_STEPS.length - 1] ? -1 : nextStep(backTime);
            case "goToTime" -> goToTime = goToTime >= TIME_STEPS[TIME_STEPS.length - 1] ? -1 : nextStep(goToTime);
            case "sneakTime" -> sneakTime = nextStep(sneakTime);
            case "downTime" -> downTime = nextStep(downTime);
            case "focusTime" -> focusTime = focusTime >= TIME_STEPS[TIME_STEPS.length - 1] ? -1 : nextStep(focusTime);
            case "colorTime" -> colorTime = colorTime >= TIME_STEPS[TIME_STEPS.length - 1] ? -1 : nextStep(colorTime);
            case "beamTime" -> beamTime = beamTime >= TIME_STEPS[TIME_STEPS.length - 1] ? -1 : nextStep(beamTime);
            case "markTime" -> markTime = nextStep(markTime);
            case "preheatTime" -> preheatTime = nextStep(preheatTime);
            case "autoMark" -> autoMark = !autoMark;
            case "levelKey" -> levelKey = nextPct(levelKey);
            case "plusPct" -> plusPct = nextPct(plusPct);
            case "minusPct" -> minusPct = nextPct(minusPct);
            case "remDimLevel" -> remDimLevel = nextPct(remDimLevel);
            case "highlightLevel" -> highlightLevel = nextPct(highlightLevel);
            case "lowlightLevel" -> lowlightLevel = lowlightLevel >= 100 ? -1 : nextPct(lowlightLevel);
            case "hiPreset" -> hiPreset = nextPreset(hiPreset);
            case "loPreset" -> loPreset = nextPreset(loPreset);
            case "remDimPreset" -> remDimPreset = nextPreset(remDimPreset);
            case "hiRemPreset" -> hiRemPreset = nextPreset(hiRemPreset);
            case "highlightRemDim" -> highlightRemDim = highlightRemDim >= 100 ? -1 : nextPct(highlightRemDim);
            case "recordConfirm" -> recordConfirm = !recordConfirm;
            case "deleteConfirm" -> deleteConfirm = !deleteConfirm;
            case "updateMode" -> updateMode = (updateMode + 1) % UPDATE_MODES.length;
            case "autoPlayback" -> autoPlayback = !autoPlayback;
            case "recFxInPresets" -> recFxInPresets = !recFxInPresets;
            case "breakNested" -> breakNested = !breakNested;
            case "updateLastRef" -> updateLastRef = !updateLastRef;
            case "intCueOnly" -> intCueOnly = !intCueOnly;
            case "emergencyEarliest" -> emergencyEarliest = !emergencyEarliest;
            case "track" -> trackMode = !trackMode;
            case "refLabels" -> refLabels = !refLabels;
            case "psdCountdown" -> psdCountdown = !psdCountdown;
            case "preserveBlind" -> preserveBlind = !preserveBlind;
            case "blindNextTarget" -> blindNextTarget = !blindNextTarget;
            case "popupMagic" -> {
                // the next sheet that exists, then back to "in use"
                int next = 0;
                for (int n : msNumbers()) {
                    if (n > popupMagic && next == 0) {
                        next = n;
                    }
                }
                popupMagic = next;
            }
            case "popNavLock" -> {
                popNavLock = !popNavLock;
                displays.navLock = popNavLock;
            }
            case "table" -> tableView = !tableView;
            case "contrast" -> highContrast = !highContrast;
            case "group5" -> groupBy5 = !groupBy5;
            default -> {
                g3.setupTap(key);
                g5.setupTap(key);
            }
        }
        for (String[] s : setupItems()) {
            if (s[0].equals(key)) {
                message = s[2] + ": " + setupValue(key);
            }
        }
    }

    private static int nextPct(int v) {
        for (int x : PCT_STEPS) {
            if (x > v) {
                return x;
            }
        }
        return PCT_STEPS[0];
    }

    private static int nextStep(int v) {
        for (int x : TIME_STEPS) {
            if (x > v) {
                return x;
            }
        }
        return TIME_STEPS[0];
    }

    /** Effects recorded into subs ({effect, chans...}), run while the sub is up; and into presets, run when recalled. */
    public final List<List<int[]>> subFx = newSubFx();
    private final boolean[] subFxOn = new boolean[SUBS];
    public final java.util.TreeMap<Integer, List<int[]>> presetFx = new java.util.TreeMap<>();

    static List<List<int[]>> newSubFx() {
        List<List<int[]>> l = new ArrayList<>();
        for (int s = 0; s < SUBS; s++) {
            l.add(new ArrayList<>());
        }
        return l;
    }

    /** The manual effects on the given channels (null: all), as {effect, chans...}. */
    /** F13: effect delays set by hand ({@code Effect n Delay t}, tenths), stored by the next Record. */
    public final Map<Integer, Integer> fxDelayMan = new TreeMap<>();
    /** F13: the copies / delays of the effects of each sub (made when the sub is recorded) and of each preset. */
    public final FxHold[] subFxh = newHolds(SUBS);
    public final TreeMap<Integer, FxHold> presetFxh = new TreeMap<>();

    private static FxHold[] newHolds(int n) {
        FxHold[] a = new FxHold[n];
        for (int i = 0; i < n; i++) {
            a[i] = new FxHold();
        }
        return a;
    }

    /** Puts a copy of the settings of the running effects on {@code chs} (null: any) into a hold, with the manual delays. */
    private void holdRuns(FxHold h, int[] chs) {
        for (Effects.Run r : fx.running) {
            if (r.stopAt() >= 0 || chs != null && java.util.stream.IntStream.of(r.chans()).noneMatch(c -> contains(chs, c))) {
                continue;
            }
            Effects.Effect se = fx.settings(r);
            if (se != null) {
                h.copy.put(r.effect(), Effects.copyOf(se));
            }
            if (fxDelayMan.containsKey(r.effect())) {
                h.delay.put(r.effect(), fxDelayMan.get(r.effect()));
            }
            h.ov.keySet().removeIf(k -> k / 100000L == r.effect());
            fx.overridesFull(r.effect()).forEach((k, v) -> h.ov.put(r.effect() * 100000L + k, v));
        }
    }

    /** Starts effect n from a hold: its own copy of the settings and its delay (and its part's delay) in ticks. */
    private void startHeld(FxHold h, Cue partCue, int n, int[] chans, int src) {
        long delay = 0;
        if (h != null) {
            delay = h.delay.getOrDefault(n, 0) * 2L;
            int pt = h.part.getOrDefault(n, 0);
            int[] pd = partCue == null || pt == 0 ? null : partCue.parts.get(pt);
            delay += pd == null ? 0 : pd[2] * 2L;
        }
        fx.start(n, chans, src, h == null ? null : h.copy.get(n), delay);
        if (h != null && !h.bpm.isEmpty()) {
            // Eos p.663: the BPM the cue was recorded with as a level override
            Integer all = h.bpm.get(n * 100000L);
            if (all != null) {
                fx.overrideBpm(n, null, all);
            }
            for (var en : h.bpm.entrySet()) {
                if (en.getKey() / 100000L == n && en.getKey() % 100000L > 0) {
                    fx.overrideBpm(n, new int[] {(int) (en.getKey() % 100000L) - 1}, en.getValue());
                }
            }
        }
        if (h != null && !h.ov.isEmpty()) {
            // Effect Status overrides the cue was recorded with (Size, H / V Form, Axis, and the Rate as a percent)
            for (var en : h.ov.entrySet()) {
                if (en.getKey() / 100000L == n) {
                    int k = (int) (en.getKey() % 100000L);
                    for (int w = 0; w < Effects.OV_N; w++) {
                        if (en.getValue()[w] != Effects.UNSET) {
                            fx.override(n, k == 0 ? null : new int[] {k - 1}, w, en.getValue()[w]);
                        }
                    }
                }
            }
        }
    }

    private List<int[]> runsOn(int[] chs) {
        List<int[]> out = new ArrayList<>();
        for (Effects.Run r : fx.running) {
            if (r.stopAt() >= 0) {
                continue;
            }
            List<Integer> cs = new ArrayList<>();
            for (int c : r.chans()) {
                if (chs == null || contains(chs, c)) {
                    cs.add(c);
                }
            }
            if (!cs.isEmpty()) {
                int[] a = new int[cs.size() + 1];
                a[0] = r.effect();
                for (int i = 0; i < cs.size(); i++) {
                    a[i + 1] = cs.get(i);
                }
                out.add(a);
            }
        }
        return out;
    }

    /** Cue list properties (Eos): list -> bits ASSERT (every cue asserts), WRAP (Go after the last cue runs the first), HTP
     * (the list's intensity combines highest-takes-precedence instead of latest-takes-precedence). */
    public final java.util.TreeMap<Integer, Integer> listProps = new java.util.TreeMap<>();
    public static final int L_ASSERT = 1, L_WRAP = 2, L_HTP = 4, L_BACKGROUND = 8, L_SOLO = 16;
    /** More list properties (list -> values): Priority 1-10 (4), Back From First and Go From Last (0 Do Nothing, 1 Cue Out,
     * 2 Wrap, 3 Restore Background; Wrap for Go From Last is the L_WRAP bit), Stomp (0 Disabled, 1 Off, 2 Release) and
     * Master type (0 Proportional, 1 Intensity Master, 2 Manual Master). */
    public final java.util.TreeMap<Integer, int[]> listCfg = new java.util.TreeMap<>();
    public static final int LC_PRI = 0, LC_BACK = 1, LC_GO = 2, LC_STOMP = 3, LC_MASTER = 4;
    static final int[] LC_DEFAULT = {4, 1, 0, 0, 0};
    public static final String[] LC_BACK_NAMES = {"Do Nothing", "Cue Out", "Wrap", "Restore Background"},
        LC_STOMP_NAMES = {"Disabled", "Off", "Release"}, LC_MASTER_NAMES = {"Proportional", "Intensity Master", "Manual Master"};

    public int listCfg(int l, int k) {
        int[] c = listCfg.get(l);
        return c == null ? LC_DEFAULT[k] : c[k];
    }

    public void setListCfg(int l, int k, int v) {
        int[] c = listCfg.computeIfAbsent(l, x -> LC_DEFAULT.clone());
        c[k] = v;
        if (Arrays.equals(c, LC_DEFAULT)) {
            listCfg.remove(l);
        }
    }

    /** Back From First as 0-3 (Wrap = 2). */
    public int backFromFirst(int l) {
        return listCfg(l, LC_BACK);
    }

    /** Go From Last as 0-3: Wrap is the list's L_WRAP bit. */
    public int goFromLast(int l) {
        return listProp(l, L_WRAP) ? 2 : listCfg(l, LC_GO);
    }

    public int priority(int l) {
        return listCfg(l, LC_PRI);
    }

    /** The list's master type as 0-2, used where the fader has no type of its own. */
    public int masterType(int l) {
        return listCfg(l, LC_MASTER);
    }

    /** A tap on a list property in the Cue List Index or About: cycles the property (k = LC_*, or -1 Background). */
    public void cycleListCfg(int l, int k) {
        String what;
        if (k == LC_PRI) {
            setListCfg(l, k, listCfg(l, k) % 10 + 1);
            what = "Priority " + listCfg(l, k);
        } else if (k == LC_BACK) {
            setListCfg(l, k, (listCfg(l, k) + 1) % 4);
            what = "Back From First: " + LC_BACK_NAMES[listCfg(l, k)];
        } else if (k == LC_GO) {
            int v = (goFromLast(l) + 1) % 4;
            int f = listProps.getOrDefault(l, 0);
            f = v == 2 ? f | L_WRAP : f & ~L_WRAP;
            if (f == 0) {
                listProps.remove(l);
            } else {
                listProps.put(l, f);
            }
            setListCfg(l, k, v == 2 ? 0 : v);
            what = "Go From Last: " + LC_BACK_NAMES[v];
        } else if (k == LC_STOMP) {
            setListCfg(l, k, (listCfg(l, k) + 1) % 3);
            what = "Stomp: " + LC_STOMP_NAMES[listCfg(l, k)];
        } else if (k == LC_MASTER) {
            setListCfg(l, k, (listCfg(l, k) + 1) % 3);
            what = "Master: " + LC_MASTER_NAMES[listCfg(l, k)];
        } else {
            toggleListProp(l, L_BACKGROUND);
            return;
        }
        message = "Cue List " + l + ": " + what;
    }

    public boolean listProp(int l, int bit) {
        return (listProps.getOrDefault(l, 0) & bit) != 0;
    }

    public void toggleListProp(int l, int bit) {
        int f = listProps.getOrDefault(l, 0) ^ bit;
        if (f == 0) {
            listProps.remove(l);
        } else {
            listProps.put(l, f);
        }
        g4.refreshExcl();
        message = "Cue List " + l + ": " + (bit == L_ASSERT ? "Assert" : bit == L_WRAP ? "Wrap" : bit == L_BACKGROUND ? "Background" : "HTP")
                + ((f & bit) != 0 ? " on" : " off");
    }

    /** Macro editor (Eos: the Macro Editor display): the macro being edited (-1 none) and the cursor step. Keys typed go in
     * at the cursor; {Delete Step} removes the step there; [Last] / [Next] move the cursor; {Done} ends. */
    public int macroEdit = -1, macroCursor;

    /** [chans] [Block] [Enter]: those channels are blocked in the cue (Blind: the Blind cue; Live: the current cue); again
     * removes the block. */
    private void blockChannels(int[] chans) {
        int key = blind && blindKind.equals("CUE") ? blindKey : current;
        TreeMap<Integer, Cue> bc0 = blind && blindKind.equals("CUE") ? blindCues() : cues;
        Cue c = bc0.get(key);
        if (c == null) {
            throw new IllegalArgumentException("no cue to block in");
        }
        boolean on = Arrays.stream(chans).anyMatch(ch -> !c.blockedCh[ch]);
        for (int ch : chans) {
            if (on && !c.blockedCh[ch]) {
                if (!c.expl[ch]) {
                    c.levels[ch] = (byte) trackedLevel(cues, key, ch);
                    c.expl[ch] = true;
                    c.blockedCh[ch] = true;
                }
            } else if (!on && c.blockedCh[ch]) {
                c.blockedCh[ch] = false;
                c.expl[ch] = false;
            }
        }
        message = (on ? "Blocked " : "Unblocked ") + channelRange(chans) + " in Cue " + cueLabel(key);
    }

    /** Live / Blind table categories collapsed with [Data] & a category key: bit 1 Focus, 2 Color, 4 Beam. */
    public int collapsedCats;
    /** The Summary view shows intensity only. */
    public boolean sumIntensity;

    /** [Data] & a category key: that category's columns collapse in the table (again expands them). Encoder pages
     * Intensity, Focus, Color, Shutter, Image, Form; Shutter / Image / Form are Beam. */
    public void foldCategory(int page) {
        if (!tableView) {
            // Summary view (Eos): [Data] and an encoder paging key collapse the tiles to intensity only; again shows every category
            sumIntensity = page != 0 && !sumIntensity;
        }
        if (page == 0) {
            collapsedCats = 0;
            message = "All categories expanded";
            return;
        }
        int c = page == 1 ? 0 : page == 2 ? 1 : 2;
        collapsedCats ^= 1 << c;
        message = new String[] {"Focus", "Color", "Beam"}[c] + ((collapsedCats & (1 << c)) != 0 ? " collapsed" : " expanded");
    }

    /** Patch attribute {Preheat} (0-100, 0 none): the level a channel waits at while a preheat cue that brings it up is
     * pending. */
    public final int[] preheat = new int[CHANNELS];

    /** Words typed with the keyboard and the keys they stand for (built from the desk's keys and their names). */
    private static java.util.Map<String, String> wordKeys;

    private static String norm(String w) {
        return w.toLowerCase(java.util.Locale.ROOT).replaceAll("[\\s\n_]", "");
    }

    private static java.util.Map<String, String> wordKeys() {
        if (wordKeys == null) {
            java.util.Map<String, String> m = new java.util.HashMap<>();
            java.util.Set<String> keys = new java.util.HashSet<>(DeskLayout.WORKING);
            for (DeskLayout.Key k : DeskLayout.KEYS) {
                keys.add(k.key());
            }
            for (String k : keys) {
                if (k.length() == 1 && (Character.isDigit(k.charAt(0)) || k.equals("."))) {
                    continue;
                }
                m.putIfAbsent(norm(k), k);
                m.putIfAbsent(norm(label(k)), k);
                m.putIfAbsent(norm(DeskLayout.keyLabel(k)), k);
            }
            // common spellings
            String[][] alias = {{"record", "REC"}, {"delete", "DEL"}, {"clear", "CLR"}, {"channel", "CHAN"}, {"ch", "CHAN"}, {"@", "AT"},
                {"+", "PLUS"}, {"-", "MINUS"}, {"/", "SLASH"}, {"*", "FULL"}, {"goto", "GOTOCUE"}, {"highlight", "HILITE"}, {"escape", "ESC"},
                {"stop", "BACK"}, {"back", "BACK"}, {"enter", "ENTER"}, {"go", "GO"}, {"stage", "STAGE"}, {"staging", "STAGE"}, {"filter", "FILTER"}};
            for (String[] a : alias) {
                m.put(a[0], a[1]);
            }
            wordKeys = m;
        }
        return wordKeys;
    }

    /** Key names of two or more words ("Go To Cue", "Q Only"), as lists of lower-case words. */
    private static java.util.List<String[]> phrases;

    private static java.util.List<String[]> phrases() {
        if (phrases == null) {
            java.util.Set<String> keys = new java.util.HashSet<>(DeskLayout.WORKING);
            for (DeskLayout.Key k : DeskLayout.KEYS) {
                keys.add(k.key());
            }
            java.util.Set<String> seen = new java.util.HashSet<>();
            java.util.List<String[]> l = new java.util.ArrayList<>();
            for (String k : keys) {
                for (String name : new String[] {label(k), DeskLayout.keyLabel(k)}) {
                    if (name == null) {
                        continue;
                    }
                    String[] ws = name.toLowerCase(java.util.Locale.ROOT).trim().split("[\\s\n]+");
                    if (ws.length > 1 && seen.add(String.join(" ", ws))) {
                        l.add(ws);
                    }
                }
            }
            phrases = l;
        }
        return phrases;
    }

    /** True when these typed words are the start (not the whole) of a key name of more words: "go", "go to" for
     * "Go To Cue". The keyboard holds them back until the name is complete. */
    public static boolean typedPhraseStart(java.util.List<String> words) {
        for (String[] p : phrases()) {
            if (p.length > words.size()) {
                boolean ok = true;
                for (int i = 0; i < words.size() && ok; i++) {
                    ok = p[i].equals(words.get(i).toLowerCase(java.util.Locale.ROOT));
                }
                if (ok) {
                    return true;
                }
            }
        }
        return false;
    }

    /** True when the typed text (words joined) names a key. */
    public static boolean typedKey(String w) {
        return wordKeys().containsKey(norm(w));
    }

    /** The key a typed word presses ("label" -> "LABEL"), or null. */
    public static String typedKeyOf(String w) {
        return wordKeys().get(norm(w));
    }

    /** The command line ends with [Label]: words typed with the keyboard now are the label's text. */
    public boolean labelOnLine() {
        return !tokens.isEmpty() && tokens.get(tokens.size() - 1).equals("LABEL");
    }

    /**
     * Keyboard typing after [Label] (the label is typed on the command line, {@code Sub 1 Label Front Wash}): Enter ends the
     * command with that text as the label, without the label keyboard. Empty text keeps the label (Eos shows the old label
     * for editing); the text "label" alone is [Label] [Label] and clears it (Eos). A record command still records.
     */
    public void typedLabel(String text) {
        if (!labelOnLine()) {
            message = "Error: no Label on the command line";
            return;
        }
        text = text.strip();
        boolean clear = text.equalsIgnoreCase("label");
        String prev = message;
        message = "";
        List<String> line = new ArrayList<>(tokens);
        int r = Math.max(line.indexOf("REC"), line.indexOf("RECONLY"));
        if (r >= 0) {
            // a record command: record without [Label], then name what was recorded
            tokens.remove(tokens.size() - 1);
            key("ENTER");
            if (labelTarget.isEmpty() && !message.startsWith("Error")) {
                String rec = message;
                try {
                    startLabel(line.subList(r + 1, line.size() - 1));
                } catch (IllegalArgumentException x) {
                    labelTarget = "";
                }
                message = rec;
            }
        } else {
            key("ENTER");
        }
        if (!labelTarget.isEmpty()) {
            if (text.isEmpty()) {
                labelTarget = "";
                message = message.startsWith("Recorded") ? message : "Label unchanged";
            } else {
                String rec = message.startsWith("Recorded") ? message : null;
                int max = labelTarget.startsWith("CUENOTE") ? 80 : 24;
                labelBuf = clear ? "" : text.length() > max ? text.substring(0, max) : text;
                labelKey("ENTER");
                if (rec != null) {
                    message = rec + (clear ? ", label cleared" : ": " + labelBuf);
                } else if (clear) {
                    message = "Label cleared";
                }
            }
        } else if (message.isEmpty()) {
            message = prev;
        }
    }

    /** A word typed with the keyboard: a number goes in digit by digit, a key's name presses that key; anything else is an
     * error (nothing changes). True when it was taken. */
    public boolean typeWord(String w) {
        if (w.isEmpty()) {
            return true;
        }
        if (w.matches("[0-9.]+")) {
            for (char c : w.toCharArray()) {
                key(String.valueOf(c));
            }
            return true;
        }
        String k = wordKeys().get(norm(w));
        if (k == null) {
            // the closest key name, if near enough: "Do you mean ...?"
            String nw = norm(w), best = null;
            int bd = Integer.MAX_VALUE;
            for (var en : wordKeys().entrySet()) {
                int dd = editDistance(nw, en.getKey());
                if (dd < bd) {
                    bd = dd;
                    best = en.getValue();
                }
            }
            String hint = best != null && bd <= Math.max(2, nw.length() / 3)
                    ? " Do you mean \"" + DeskLayout.keyLabel(best).replace("\n", " ") + "\"?" : "";
            message = "Error: \"" + w + "\" is not a command." + hint;
            return false;
        }
        key(k);
        return true;
    }

    private static int editDistance(String a, String b) {
        int[] prev = new int[b.length() + 1], cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                cur[j] = Math.min(Math.min(cur[j - 1], prev[j]) + 1, prev[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
            }
            int[] t = prev;
            prev = cur;
            cur = t;
        }
        return prev[b.length()];
    }

    /** The tab [Tab] n just opened without Enter (-1 none). */
    private int autoTab = -1;
    /** [Help] was pressed: the next key is described, not run. */
    public boolean helpNext;
    /** Help text by key: what it does, then syntax examples. */
    private static final java.util.Map<String, String[]> HELP_MORE = java.util.Map.ofEntries(
        java.util.Map.entry("DISPLAYS", new String[] {"Opens the Displays browser, where every display and control is listed by tab number.", "Displays Enter", "Tab 20 Enter"}),
        java.util.Map.entry("MLCTRL", new String[] {"Opens the ML Controls display for the selected fixtures.", "1 Thru 5 ML Controls"}),
        java.util.Map.entry("SK1", new String[] {"Softkey 1 of the six softkeys under the command line; the labels change with the command line.", ""}),
        java.util.Map.entry("SK2", new String[] {"Softkey 2 of the six softkeys under the command line; the labels change with the command line.", ""}),
        java.util.Map.entry("SK3", new String[] {"Softkey 3 of the six softkeys under the command line; the labels change with the command line.", ""}),
        java.util.Map.entry("SK4", new String[] {"Softkey 4 of the six softkeys under the command line; the labels change with the command line.", ""}),
        java.util.Map.entry("SK5", new String[] {"Softkey 5 of the six softkeys under the command line; the labels change with the command line.", ""}),
        java.util.Map.entry("SK6", new String[] {"Softkey 6 of the six softkeys under the command line; the labels change with the command line.", ""}),
        java.util.Map.entry("SCROLLLOCK", new String[] {"Keeps the displays from scrolling on their own.", ""}),
        java.util.Map.entry("RECALL", new String[] {"Brings the data of a cue, palette, preset, sub or park into the selected channels as manual data. Pressed twice, it posts Recall From Cue.", "1 Thru 5 Recall From Cue 3 Enter", "Recall From Preset 2 Enter", "Recall From Cue 4 Enter"}),
        java.util.Map.entry("GOTOCUE", new String[] {"Runs a cue in the Go To Cue time, wherever it is in the list.", "Go To Cue 5 Enter", "Go To Cue 5 Time 3 Enter", "Go To Cue Out Enter"}),
        java.util.Map.entry("BLOCK", new String[] {"Flags a cue so its values stay as they are when earlier cues change. With channels named, blocks only those. Shift Block is Intensity Block.", "Cue 5 Block Enter", "1 Thru 5 Block Enter", "Cue 5 Intensity Block Enter"}),
        java.util.Map.entry("IBLOCK", new String[] {"Intensity Block: flags a cue so its intensities stay as they are when earlier cues change (flag I in the PSD).", "Cue 5 Intensity Block Enter"}),
        java.util.Map.entry("ASSERT", new String[] {"Flags a cue, or channels in it, so its values are played again even when they did not change.", "Cue 5 Assert Enter", "1 Thru 5 Assert Enter"}),
        java.util.Map.entry("BLANK", new String[] {"This key has no function.", ""}),
        java.util.Map.entry("FAN", new String[] {"Spreads the levels of a selection from one value to another.", "1 Thru 10 At 0 Thru 100 Enter"}),
        java.util.Map.entry("CAPTURE", new String[] {"Holds the values of channels so playback cannot change them. Twice, then Enter, captures every later change.", "1 Thru 5 Capture Enter", "Capture Capture Enter"}),
        java.util.Map.entry("UP", new String[] {"Scrolls the focused display up.", ""}),
        java.util.Map.entry("SELECT", new String[] {"Opens the select functions of the channel selection.", ""}),
        java.util.Map.entry("PGLEFT", new String[] {"Moves to the tab on the left of the focused monitor.", ""}),
        java.util.Map.entry("PGDOWN", new String[] {"Scrolls the focused display down one page.", ""}),
        java.util.Map.entry("PGRIGHT", new String[] {"Moves to the tab on the right of the focused monitor.", ""}),
        java.util.Map.entry("FLEXI", new String[] {"Flexichannel: shows only the channels in a state (all, manual, patched, active, a group ...). Shift Flexi shows them all.", "Flexi"}),
        java.util.Map.entry("TIME2", new String[] {"Sets fade times (the second Time key).", "Cue 5 Time 3 Enter"}),
        java.util.Map.entry("EXPAND", new String[] {"Expands or collapses the selected display where it can.", ""}),
        java.util.Map.entry("PART", new String[] {"Selects a part of a cue, or a part of a channel in Patch.", "Cue 5 Part 2 Time 3 Enter", "Patch: 1 Part 2 At 101 Enter"}),
        java.util.Map.entry("IP", new String[] {"Intensity Palette: records or recalls intensity values; twice opens the Intensity Palette list.", "Record Intensity Palette 3 Enter", "1 Thru 5 Intensity Palette 3 Enter"}),
        java.util.Map.entry("FP", new String[] {"Focus Palette: records or recalls pan, tilt and focus values; twice opens the Focus Palette list.", "Record Focus Palette 3 Enter", "1 Thru 5 Focus Palette 3 Enter"}),
        java.util.Map.entry("CP", new String[] {"Color Palette: records or recalls color values; twice opens the Color Palette list.", "Record Color Palette 3 Enter", "1 Thru 5 Color Palette 3 Enter"}),
        java.util.Map.entry("BP", new String[] {"Beam Palette: records or recalls beam values; twice opens the Beam Palette list.", "Record Beam Palette 3 Enter", "1 Thru 5 Beam Palette 3 Enter"}),
        java.util.Map.entry("PRESET", new String[] {"Preset: records or recalls all the values of channels together; twice opens the Preset list.", "Record Preset 3 Enter", "1 Thru 5 Preset 3 Enter"}),
        java.util.Map.entry("RECONLY", new String[] {"Record Only: records only the manual data into a target, adding to what is there. Record twice does the same.", "Record Only Cue 5 Enter", "Record Record Cue 5 Enter"}),
        java.util.Map.entry("SLASH", new String[] {"Separates a list from a cue, or a universe from an address; after At it scales the level.", "Cue 2 / 5 Enter", "Address 2 / 1 At 2 5 5 Enter", "1 At / 5 0 Enter"}),
        java.util.Map.entry("MARK", new String[] {"Flags a cue so the fixtures move to their values in the dark before the cue.", "Cue 5 Mark Enter", "1 Thru 5 Mark Enter"}),
        java.util.Map.entry("REMDIM", new String[] {"Remainder Dim: takes every channel that is not selected to the Rem Dim level. Press again to put them back.", "1 Thru 5 Rem Dim Enter", "Rem Dim At 1 0 Enter"}),
        java.util.Map.entry("PLUSP", new String[] {"Raises the level of the selected channels by the Plus % step (Setup, 10 by default). Channels typed on the line are selected first.", "1 Thru 5 +%"}),
        java.util.Map.entry("MINUSP", new String[] {"Lowers the level of the selected channels by the Minus % step (Setup, 10 by default). Channels typed on the line are selected first.", "1 Thru 5 -%"}),
        java.util.Map.entry("HOME", new String[] {"Takes parameters to their home values; the intensity is never touched. With no channels it homes the selection.", "1 Home Enter", "1 Thru 5 Color Home Enter", "Group 1 Home Enter"}),
        java.util.Map.entry("TRACE", new String[] {"Update, with Trace, sends a change back to the cue it tracked from.", "Update Trace Enter"}),
        java.util.Map.entry("LEVEL", new String[] {"Level: puts the selected channels at the Level set in Setup (80 by default). Pressed twice at the end of a selection it ends the command.", "1 Thru 5 Level"}),
        java.util.Map.entry("QONLY", new String[] {"Cue Only / Track: a record or update changes only that cue, or tracks into the cues that follow.", "Update Cue Only Enter"}),
        java.util.Map.entry("SELLAST", new String[] {"Select Last: brings back the last channel selection; each press goes one further back (five are kept).", "Select Last"}),
        java.util.Map.entry("SELMAN", new String[] {"Select Manual: selects the channels that have manual data.", "Select Manual Enter", "1 Thru 100 Select Manual Enter"}),
        java.util.Map.entry("SELACT", new String[] {"Select Active: selects the channels that are above zero.", "Select Active Enter"}),
        java.util.Map.entry("MOVE", new String[] {"Moves a target to another number (Copy To pressed twice does the same).", "Cue 2 Move To 5 Enter", "Group 3 Move To 8 Enter"}),
        java.util.Map.entry("CHAN", new String[] {"Names channels; a number on an empty line posts it for you.", "Chan 1 Thru 5 At Full Enter"}),
        java.util.Map.entry("REL", new String[] {"Release: in Blind, takes the selected channels' data out of the Blind cue or target. In Live it is not a function.", "Blind: 1 Thru 5 Release"}),
        java.util.Map.entry("UNIV+", new String[] {"Next DMX universe shown by the sACN output and patch.", ""}),
        java.util.Map.entry("UNIV-", new String[] {"Previous DMX universe shown by the sACN output and patch.", ""}),
        java.util.Map.entry("BO", new String[] {"Blackout: all intensity off until pressed again.", ""}),
        java.util.Map.entry("GM+", new String[] {"Raises the Grand Master by 10 %.", ""}),
        java.util.Map.entry("GM-", new String[] {"Lowers the Grand Master by 10 %.", ""}),
        java.util.Map.entry("BKSP", new String[] {"Removes the last keystroke of the command line.", ""}),
        java.util.Map.entry("SCENE", new String[] {"Starts a scene at a cue (a name shown above the cues in the PSD).", "Cue 5 Scene Enter"}),
        java.util.Map.entry("EXECUTE", new String[] {"Runs a macro when a cue runs.", "Cue 5 Execute Macro 3 Enter"}),
        java.util.Map.entry("LINK", new String[] {"Links a cue to another cue to run after it; a second press with a number loops it.", "Cue 5 Link 8 Enter", "Cue 5 Link 2 Link 3 Enter"}),
        java.util.Map.entry("NOTE", new String[] {"Note: opens the label keyboard for the note of a cue (the PSD Notes column).", "Cue 5 Note Enter"}),
        java.util.Map.entry("MANUAL", new String[] {"Manual time: the cue's fade is run by the master faders (PSD \"Man\").", "Cue 5 Time Manual Enter"}),
        java.util.Map.entry("TIMEDIS", new String[] {"Time Disable: the cue is a cut (PSD \"TD\"); with Load the pending cue is made a cut.", "Cue 5 Time Disable Enter"}),
        java.util.Map.entry("SCENEEND", new String[] {"Scene End: the scene of the PSD ends at this cue.", "Cue 7 Scene End Enter"}),
        java.util.Map.entry("MOVESONLY", new String[] {"Moves Only: Go To Cue plays only the channels the cue moves.", "Go To Cue 6 Moves Only Enter"}),
        java.util.Map.entry("LEARNALERT", new String[] {"Learn Alert Time: learns the time between manual Go presses of a cue list; the PSD Alert column then counts down to the next expected Go.", "Learn Learn Alert Time"}),
        java.util.Map.entry("ALERTTIME", new String[] {"Alert Time: the time a manual Go is expected after the cue (+ and - adjust it, nothing clears it). Not for cues with follow / hang.", "Cue 5 Alert Time 8 Enter", "Cue 5 Alert Time + 2 Enter"}),
        java.util.Map.entry("PREVIEW", new String[] {"Preview: shows the intensities of another cue under the live values in Live / Blind Summary. Then Previous, Pending, Next, Last or a cue number.", "Preview Pending", "Preview Cue 5 Enter"}),
        java.util.Map.entry("PREVIOUS", new String[] {"Previous: Preview the cue run before the current one.", "Preview Previous"}),
        java.util.Map.entry("PENDING", new String[] {"Pending: Preview the pending cue of the list.", "Preview Pending"}),
        java.util.Map.entry("COPYDMX", new String[] {"DMX: Copy To takes the DMX value of the channel's intensity.", "1 Copy To DMX 2 Enter"}),
        java.util.Map.entry("COPYABS", new String[] {"From Absolute: Copy To sets the channels to the absolute (not referenced) live data of the source.", "1 Copy To 2 From Absolute Enter"}),
        java.util.Map.entry("COPYLIVE", new String[] {"Live: Copy To sends the data of the channels to the live output (in Blind, the target's data).", "1 Copy To Live Enter"}),
        java.util.Map.entry("NOTESONLY", new String[] {"Notes Only: Copy To / Move To takes only the note of a cue.", "Cue 3 Copy To Cue 6 Notes Only Enter"}),
        java.util.Map.entry("SCENEONLY", new String[] {"Scene Only: Copy To / Move To takes only the scene of a cue.", "Cue 3 Copy To Cue 6 Scene Only Enter"}),
        java.util.Map.entry("COMPLETE", new String[] {"Complete: Go To Cue plays the cue and the follow / hang cues after it as one fade (Go To Cue Go To Cue posts it).", "Go To Cue 4 Complete Enter", "Go To Cue 2 At 50 Complete Enter"}),
        java.util.Map.entry("MINUSLINKS", new String[] {"Minus Links: Go To Cue withholds the links of the cue (follow / hang, macro, execute).", "Go To Cue 4 Minus Links Enter"}),
        java.util.Map.entry("GTCMANUAL", new String[] {"Manual: Go To Cue lets the master faders run the cue by hand.", "Go To Cue 6 Manual Enter"}),
        java.util.Map.entry("SCENES", new String[] {"Scenes: Go To Cue opens the scenes; a scene number goes to the cue that starts it.", "Go To Cue Scenes 2 Enter"}),
        java.util.Map.entry("SINGLEPARAM", new String[] {"Single Param: Go To Cue plays the channels of single parameter (intensity only) fixtures.", "Go To Cue 1 Single Param Enter"}),
        java.util.Map.entry("MULTIPARAM", new String[] {"Multi Param: Go To Cue plays the channels of multi-parameter fixtures.", "Go To Cue 2 Multi Param Enter"}),
        java.util.Map.entry("USEMARKS", new String[] {"Use Marks: Go To Cue sets the marked channels' parameters first.", "Go To Cue 6 Use Marks Enter"}),
        java.util.Map.entry("ABCLEAN", new String[] {"Autoblock Clean (Cue List Index): removes the blocks that hold nothing new.", "Autoblock Clean"}),
        java.util.Map.entry("PARTITION", new String[] {"Partition (Cue List Index): attaches a cue list to a partition of channels; the list then stores and plays only those channels. Define one with channels Record Partition n.", "1 Thru 20 Record Partition 1 Enter", "Cue 2 / Partition 1 Enter", "Cue 2 / Partition Enter (removes it)"}),
        java.util.Map.entry("LISTSOLO", new String[] {"Solo Mode (Cue List Index): pulls a cue list out of the others for editing; Go To Cue Out and Go To Cue 0 leave it alone. A toggle.", "Cue 2 / Solo Mode Enter"}),
        java.util.Map.entry("LISTPROPS", new String[] {"Properties (Cue List Index): opens the properties of the selected cue list.", "Cue 2 / About"}),
        java.util.Map.entry("LISTEDIT", new String[] {"Edit (Cue List Index): opens a Blind view of the selected cue.", "Blind"}),
        java.util.Map.entry("REFONLY", new String[] {"Ref Only: Update changes the palettes and presets the values refer to, not the cue.", "Update Ref Only Enter"}),
        java.util.Map.entry("UPDALL", new String[] {"All: Update changes the cue and the palettes and presets it refers to.", "Update All Enter"}),
        java.util.Map.entry("LASTREF", new String[] {"Last Ref: Update changes the last palette or preset a value was recalled from.", "Update Last Ref Enter"}),
        java.util.Map.entry("CATINT", new String[] {"Intensity: a category for a selective store.", "1 Thru 5 Intensity Record Cue 4 Enter"}),
        java.util.Map.entry("CATFOCUS", new String[] {"Focus: a category for a selective store.", "1 Thru 5 Focus Color Record Cue 4 Enter"}),
        java.util.Map.entry("CATCOLOR", new String[] {"Color: a category for a selective store, or - Color Record leaves it out.", "- Color Record Cue 4 Enter"}),
        java.util.Map.entry("CATSHUTTER", new String[] {"Shutter: the framing shutters and strobe, a category for a selective store.", "1 Thru 5 Shutter Record Cue 4 Enter"}),
        java.util.Map.entry("CATBEAM", new String[] {"Beam: a category for a selective store.", "1 Thru 5 Beam Record Cue 4 Enter"}),
        java.util.Map.entry("NOTEKEY", new String[] {"Shift & Label: the note of the selected cue (or of the cue on the line).", "Shift Label"}),
        java.util.Map.entry("CUTGO", new String[] {"Shift & Go: the next cue runs in no time.", "Shift Go"}),
        java.util.Map.entry("CUTBACK", new String[] {"Shift & Stop/Back: one cue back in no time.", "Shift Back"}),
        java.util.Map.entry("RATE", new String[] {"Sets a rate percent that scales all the times of a cue.", "Cue 5 Rate 2 0 0 Enter"}),
        java.util.Map.entry("CURVE", new String[] {"Sets the fade curve of a cue; in Patch, the curve of a channel's intensity.", "Cue 5 Curve 3 Enter", "Patch: 1 Curve 3 Enter"}),
        java.util.Map.entry("ALLFADE", new String[] {"AllFade: makes every parameter of a cue fade, not only the intensity.", "Cue 5 AF/MF Enter"}),
        java.util.Map.entry("MAKENULL", new String[] {"Make Null: the channels keep their look on stage but Record ignores them.", "1 Thru 5 Make Null Enter"}),
        java.util.Map.entry("MIRRORIN", new String[] {"Mirror In: orders the selection from the outside in.", "1 Thru 10 Offset Mirror In Enter"}),
        java.util.Map.entry("MIRROROUT", new String[] {"Mirror Out: orders the selection from the middle out.", "1 Thru 10 Offset Mirror Out Enter"}),
        java.util.Map.entry("MIRROR", new String[] {"Mirror (Mirror Out): a fan style that starts in the middle channel and ends at both ends. The style stays for later fans.", "1 Thru 10 At 0 Thru 100 Fan Mirror Out Enter"}),
        java.util.Map.entry("CENTER", new String[] {"Center: a fan style where the middle channel keeps the start value and the two halves go in opposite directions.", "1 Thru 9 At 50 Thru 80 Fan Center Enter"}),
        java.util.Map.entry("REPEAT", new String[] {"Repeat n: the number of channels fanned before the pattern repeats.", "1 Thru 12 At 50 Thru 70 Fan Repeat 3 Enter"}),
        java.util.Map.entry("CLUSTER", new String[] {"Cluster n: the channels fall into n clusters that each hold one value.", "1 Thru 12 At 50 Thru 80 Fan Cluster 4 Enter"}),
        java.util.Map.entry("RANDCH", new String[] {"Random Channels: the selection is put in a random order before the fan.", "1 Thru 10 At 0 Thru 100 Fan Random Channels Enter"}),
        java.util.Map.entry("FORWARD", new String[] {"Forward: the fan goes through the channels in numeric order again (clears the other fan styles).", "1 Thru 10 At 0 Thru 100 Fan Forward Enter"}),
        java.util.Map.entry("MAKEMAN", new String[] {"Make Manual: the channels' current values become manual data.", "1 Thru 5 Make Manual Enter"}),
        java.util.Map.entry("MAKEABS", new String[] {"Make Absolute: palette references of the values become plain values.", "1 Thru 5 Make Absolute Enter"}),
        java.util.Map.entry("MEDONE", new String[] {"Ends the macro editor.", ""}),
        java.util.Map.entry("LOOPB", new String[] {"Macro editor: starts a loop; the number typed after it is how many times (0 forever).", "Loop Begin 3 ... Loop End"}),
        java.util.Map.entry("LOOPE", new String[] {"Macro editor: ends the loop.", ""}),
        java.util.Map.entry("WAITK", new String[] {"Macro editor: waits the number of seconds typed after it before the next step.", "Wait 2"}),
        java.util.Map.entry("MEDEL", new String[] {"Deletes the step at the cursor of the macro editor.", ""}),
        java.util.Map.entry("PREHEAT", new String[] {"Preheat: a cue flag; in Patch, the level a channel waits at before a preheat cue.", "Cue 5 Preheat Enter", "Patch: 1 Preheat 2 0 Enter"}),
        java.util.Map.entry("ABSOLUTE", new String[] {"Absolute: a palette or preset holds plain values instead of references.", "Color Palette 3 Absolute Enter"}),
        java.util.Map.entry("LOCKED", new String[] {"Locked: a palette or preset cannot be recorded over or deleted.", "Color Palette 3 Locked Enter"}),
        java.util.Map.entry("BYTYPE", new String[] {"By Type: a palette or preset applies to fixtures of the same type.", "Color Palette 3 By Type Enter"}),
        java.util.Map.entry("INSBEFORE", new String[] {"Insert Before: adds channels to a group before the channel named.", ""}),
        java.util.Map.entry("INSAFTER", new String[] {"Insert After: adds channels to a group after the channel named.", ""}),
        java.util.Map.entry("REORDER", new String[] {"Reorder: changes the order of the channels in a group.", ""}),
        java.util.Map.entry("RANDOM", new String[] {"Random: puts the selection in a random order.", "1 Thru 10 Offset Random Enter"}),
        java.util.Map.entry("REDO", new String[] {"Brings back what Undo took away. Shift Undo does this.", ""}),
        java.util.Map.entry("STOPFX", new String[] {"Stops all running effects.", ""}),
        java.util.Map.entry("FOLLOW", new String[] {"Follow: the cue runs by itself a time after the one before it starts. Shift Delay does this.", "Cue 5 Follow 2 Enter"}),
        java.util.Map.entry("HANG", new String[] {"Hang: the cue runs by itself a time after the one before it finished. Shift Delay twice does this.", "Cue 5 Hang 2 Enter"}),
        java.util.Map.entry("ODD", new String[] {"Odd: keeps the odd channels of the selection.", "1 Thru 10 Offset Odd Enter"}),
        java.util.Map.entry("EVEN", new String[] {"Even: keeps the even channels of the selection.", "1 Thru 10 Offset Even Enter"}),
        java.util.Map.entry("REVERSE", new String[] {"Reverse: turns the order of the selection around.", "1 Thru 10 Offset Reverse Enter"}),
        java.util.Map.entry("OFFSET", new String[] {"Offset: thins the selection (Odd, Even, Reverse, Random, Mirror In and Out), or in Patch spaces addresses apart.", "1 Thru 10 Offset Odd Enter", "Patch: 1 Thru 10 At 1 Offset 4 Enter"}),
        java.util.Map.entry("SNAPSHOT", new String[] {"Snapshot: names a display snapshot.", "Delete Snapshot 2 Enter Enter"}),
        java.util.Map.entry("PROPORTION", new String[] {"Patch attribute: scales the intensity output of a channel, 0 to 200 %.", "Patch: 1 Proportion 1 2 5 Enter"}),
        java.util.Map.entry("GMEXEMPT", new String[] {"Patch attribute: the channel ignores the Grand Master and Blackout.", "Patch: 1 GM Exempt Enter"}),
        java.util.Map.entry("INVPAN", new String[] {"Patch attribute: inverts the pan of the channel in the DMX output.", "Patch: 1 Invert Pan Enter"}),
        java.util.Map.entry("INVTILT", new String[] {"Patch attribute: inverts the tilt of the channel in the DMX output.", "Patch: 1 Invert Tilt Enter"}),
        java.util.Map.entry("SWAPPT", new String[] {"Patch attribute: swaps pan and tilt of the channel in the DMX output.", "Patch: 1 Swap P/T Enter"}),
        java.util.Map.entry("LDFLAGS", new String[] {"Patch attribute: switches the Live and Dark move flags of the channel (stored).", "Patch: 1 LD Flags Enter"}),
        java.util.Map.entry("UNPATCH", new String[] {"Patch: resets a channel's address, type and label, after a second Enter.", "Patch: 1 Unpatch Enter Enter"}),
        java.util.Map.entry("PATH", new String[] {"Sets the color path of a cue: how colors travel between the cue before and this one.", "Cue 5 Path 1 Enter"}),
        java.util.Map.entry("LOAD", new String[] {"Load: then a fader's button on an empty fader starts a temporary list; tap Presets / Palettes (direct selects), then Enter. Play it with the fader's Go.", "Load (fader button) {CP 1} {CP 2} Enter"}),
        java.util.Map.entry("FADER", new String[] {"Fader: Fader n then Presets / Palettes makes a temporary list on fader n (a cue for each).", "Fader 10 Preset 1 Preset 2 Preset 3 Enter"}),
        java.util.Map.entry("LEARN", new String[] {"Records the keys you press into a macro until Learn is pressed again.", "Learn 5 Enter ... Learn"}),
        java.util.Map.entry("HELP", new String[] {"Shows what a key does: press Help, then the key.", "Help Record"}),
        java.util.Map.entry(".", new String[] {"A decimal point in a number (cues, groups and palettes may have decimals).", "Cue 5 . 5 Enter"}),
        java.util.Map.entry("0", new String[] {"A digit of a number on the command line.", "1 At 5 0 Enter"}),
        java.util.Map.entry("1", new String[] {"A digit of a number on the command line.", "1 At 5 0 Enter"}),
        java.util.Map.entry("2", new String[] {"A digit of a number on the command line.", "1 At 5 0 Enter"}),
        java.util.Map.entry("3", new String[] {"A digit of a number on the command line.", "1 At 5 0 Enter"}),
        java.util.Map.entry("4", new String[] {"A digit of a number on the command line.", "1 At 5 0 Enter"}),
        java.util.Map.entry("5", new String[] {"A digit of a number on the command line.", "1 At 5 0 Enter"}),
        java.util.Map.entry("6", new String[] {"A digit of a number on the command line.", "1 At 5 0 Enter"}),
        java.util.Map.entry("7", new String[] {"A digit of a number on the command line.", "1 At 5 0 Enter"}),
        java.util.Map.entry("8", new String[] {"A digit of a number on the command line.", "1 At 5 0 Enter"}),
        java.util.Map.entry("9", new String[] {"A digit of a number on the command line.", "1 At 5 0 Enter"}),
        java.util.Map.entry("CLR", new String[] {"Removes the last keystroke; on a finished line it deselects the channels. Shift Clear clears the line.", ""}),
        java.util.Map.entry("DATA", new String[] {"Shows the values behind palette references until the next key; twice in a row latches it, a press while latched lets go.", ""}),
        java.util.Map.entry("LAST", new String[] {"The previous channel or target. Shift Last goes back one cue.", "1 Thru 5 Last"}),
        java.util.Map.entry("NEXT", new String[] {"The next channel or target; in Patch, the next free address. Shift Next runs the next cue.", "1 At Next Enter"}),
        java.util.Map.entry("HILITE", new String[] {"Highlight: the selected channels at the highlight level while you work. At a level gives a temporary highlight level. Shift Highlight needs no Enter.", "Highlight Enter", "Highlight At 5 0 Enter", "1 Thru 5 Highlight Enter"}),
        java.util.Map.entry("COPY", new String[] {"Copies channels, cues or targets; the word after it names the destination. Pressed twice it is Move To.", "Group 1 Copy To 2 Enter", "Cue 2 Copy To Cue 3 Enter", "Group 3 Copy To Preset 6 Enter", "1 Thru 5 Copy To Color Palette 7 Enter"}),
        java.util.Map.entry("SNEAK", new String[] {"Takes manual values back to the cue, in time; pressed twice it runs by itself. Shift Sneak makes manual data unmanual.", "Sneak Enter", "1 Sneak Time 5 Enter", "Sneak Sneak"}),
        java.util.Map.entry("REC", new String[] {"Records a cue or target. Pressed twice it is Record Only. Record and Update end the channel selection.", "Record Cue 5 Enter", "Record Group 3 Enter", "1 Thru 5 Record CP 2 Enter"}),
        java.util.Map.entry("DEL", new String[] {"Deletes a target, after a second Enter. Cues, groups, palettes, subs, macros, effects and snapshots; several with + or Thru; in Patch, channels.", "Delete Cue 5 Enter Enter", "Delete Group 3 + Group 5 Enter Enter", "Delete CP 1 Thru 4 Enter Enter", "Delete Chan 3 Enter Enter"}),
        java.util.Map.entry("PATCH", new String[] {"Opens Patch, where channels get addresses, types, labels and attributes.", "1 At 1 / 400 Enter", "1 Thru 10 At 1 0 1 Offset 4 Enter", "1 At Next Enter", "1 Proportion 1 2 5 Enter"}),
        java.util.Map.entry("ADDRESS", new String[] {"Works on a DMX address instead of a channel; the level is a DMX value 0 to 255.", "Address 5 At 2 3 0 Enter", "Address 2 / 1 At Full Enter", "Address 5 At 5 0 Park Enter"}),
        java.util.Map.entry("SHIFT", new String[] {"The next key's second function.", "Shift Enter", "Shift Undo", "Shift Tab", "Shift Update", "Shift Sneak", "Shift Highlight"}));

    private static final java.util.Map<String, String[]> HELP_BASE = java.util.Map.ofEntries(
        java.util.Map.entry("AT", new String[] {"Sets the level or value of the selected channels.", "1 At 5 Enter (50%)", "1 Thru 5 At Full", "At At = Level"}),
        java.util.Map.entry("THRU", new String[] {"Selects a range of channels or targets.", "1 Thru 10 At 5", "Cue 1 Thru 5 Time 3 Enter"}),
        java.util.Map.entry("PLUS", new String[] {"Adds to the selection; after At, raises the level.", "1 + 3 + 5 At Full", "At + 1 0 Enter"}),
        java.util.Map.entry("MINUS", new String[] {"Takes channels out of the selection; after At, lowers the level.", "1 Thru 10 - 5 At 5"}),
        java.util.Map.entry("FULL", new String[] {"Full (100%). Pressed twice, ends the command.", "1 Full Full"}),
        java.util.Map.entry("OUT", new String[] {"Zero. Ends the command after a selection.", "1 Thru 5 Out"}),
        java.util.Map.entry("ENTER", new String[] {"Ends the command line. Shift Enter repeats the last command.", "1 At 5 Enter"}),
        java.util.Map.entry("UPDATE", new String[] {"Updates the target the manual values came from. Shift Update quick-saves the show.", "Update Enter", "Update Cue 5 Enter"}),
        java.util.Map.entry("CUE", new String[] {"Names a cue; twice opens the Cue List Index.", "Cue 5 Time 3 Enter", "Cue 2 / 5 Enter"}),
        java.util.Map.entry("GROUP", new String[] {"Selects or names a group; twice opens the Group List.", "Group 1 At Full", "Record Group 2 Enter"}),
        java.util.Map.entry("SUB", new String[] {"Names a submaster; twice opens the Submaster List.", "Sub 3 At 5 Enter", "Sub 8 Time 1 Time 2 Time 1 Enter"}),
        java.util.Map.entry("TIME", new String[] {"Sets fade times.", "Cue 5 Time 3 / 6 Enter", "1 At 5 Time 2 Enter"}),
        java.util.Map.entry("DELAY", new String[] {"Sets a delay before the fade.", "Cue 5 Delay 2 Enter"}),
        java.util.Map.entry("LABEL", new String[] {"Names a target or channel. Label Label clears the label.", "Cue 5 Label Enter", "Group 1 Label Label"}),
        java.util.Map.entry("PARK", new String[] {"Parks channels or addresses (they ignore playback). Twice opens the Park display.", "1 At 5 Park Enter", "Address 5 At 5 Park Enter", "1 At / 125 Park Enter"}),
        java.util.Map.entry("BLIND", new String[] {"Edits a target without changing the stage.", "Blind Cue 5 Enter"}),
        java.util.Map.entry("LIVE", new String[] {"Back to Live: the stage follows the edits.", ""}),
        java.util.Map.entry("FORMAT", new String[] {"Changes the display format (Summary, Table, Spreadsheet; Patch by Address).", ""}),
        java.util.Map.entry("TAB", new String[] {"Opens a tab by number; alone moves the focus. Shift Tab clears tabs.", "Tab 1 2", "Tab Enter"}),
        java.util.Map.entry("ESC", new String[] {"Clears the line; on an empty line closes the focused tab.", ""}),
        java.util.Map.entry("UNDO", new String[] {"Opens the command history; Enter Enter undoes the last command. Shift Undo redoes.", ""}),
        java.util.Map.entry("ABOUT", new String[] {"Shows details of the selected channel or a target.", "1 About", "Group 5 About"}),
        java.util.Map.entry("GO", new String[] {"Runs the pending cue on the selected cue list.", ""}),
        java.util.Map.entry("BACK", new String[] {"Stop / Back: stops a fade, or goes back one cue.", ""}),
        java.util.Map.entry("MACRO", new String[] {"Runs a macro; twice opens the Macro List.", "Macro 5 Enter", "Learn 5 Enter ... Learn"}),
        java.util.Map.entry("EFFECT", new String[] {"Runs an effect on the selected channels; twice opens the Effect List.", "1 Thru 8 Effect 1 Enter"}),
        java.util.Map.entry("QUERY", new String[] {"Selects channels by what they hold.", "Query Cue 5 Enter", "Query Full Enter"}),
        java.util.Map.entry("BPM", new String[] {"Sets the beats per minute for effects or the cue list rate.", ""}),
        java.util.Map.entry("CANBE", new String[] {"Query condition: keeps channels that are able to hold the named parameter.", ""}),
        java.util.Map.entry("CANTBE", new String[] {"Query condition: keeps channels that are not able to hold the named parameter (Eos p.545).", ""}),
        java.util.Map.entry("CHCHECK", new String[] {"Channel Check: steps through the selected channels one at a time, each at full on its own.", ""}),
        java.util.Map.entry("CHECK", new String[] {"Channel Check: steps through the selected channels one at a time, each at full on its own.", ""}),
        java.util.Map.entry("CHPERGRP", new String[] {"Channels Per Group: sets how many channels go into each group.", ""}),
        java.util.Map.entry("FLASHSK", new String[] {"Flash: holds the selected channels at full while pressed.", ""}),
        java.util.Map.entry("GREATER", new String[] {"Query condition: keeps channels whose level is greater than the number.", ""}),
        java.util.Map.entry("HTP", new String[] {"Highest Takes Precedence: only a level that is higher than the current one is taken.", ""}),
        java.util.Map.entry("INTERLEAVE", new String[] {"Interleaves the selection into alternating sets of channels.", ""}),
        java.util.Map.entry("ISIN", new String[] {"Query condition: keeps channels that are in the target that follows.", ""}),
        java.util.Map.entry("ISNTIN", new String[] {"Query condition: keeps channels that are not in the target that follows.", ""}),
        java.util.Map.entry("JUMP", new String[] {"Jumps to a cue or position in a list without running its fade.", ""}),
        java.util.Map.entry("LESS", new String[] {"Query condition: keeps channels whose level is less than the number.", ""}),
        java.util.Map.entry("NUMGRPS", new String[] {"Number of Groups: sets how many groups the channels are split into.", ""}),
        java.util.Map.entry("ONLYACT", new String[] {"Only Active: Recall From takes only parameters that are active.", ""}),
        java.util.Map.entry("ONLYLEV", new String[] {"Only Levels: Recall From takes only intensity.", ""}),
        java.util.Map.entry("OR", new String[] {"Query: joins two sets of conditions; channels matching either are selected.", ""}),
        java.util.Map.entry("SEARCH", new String[] {"Searches the open list for a name or label.", ""}),
        java.util.Map.entry("SELNSUB", new String[] {"Select Not Sub: selects the channels that are not in the sub.", ""}),
        java.util.Map.entry("TYPE", new String[] {"Sets the type of the item being recorded or edited.", ""}),
        java.util.Map.entry("MORESK", new String[] {"Turns to the other softkey page.", ""}));

    static final java.util.Map<String, String[]> HELP;

    static {
        java.util.Map<String, String[]> h = new java.util.HashMap<>(HELP_BASE);
        h.putAll(HELP_MORE);
        Extra.KEYS.forEach((k, v) -> h.put(k, new String[] {v[1], v[2]}));
        HELP = java.util.Collections.unmodifiableMap(h);
    }

    /** True when the key has a help text (the Help key and the guide list them). */
    public static boolean hasHelp(String key) {
        return HELP.containsKey(key);
    }

    /** The key before this one and this one (for double presses). */
    private String prevKey = "", lastKey = "";
    /** About on a target ("GROUP 5", "CP 2", "CUE 3", "SUB 1", "MACRO 4", "EFFECT 1"; "" none). */
    public String aboutTarget = "";

    /** The About lines of {@link #aboutTarget} (Eos [About] with a target): what it holds and where it is used. */
    public List<String> aboutTargetLines() {
        List<String> l = new ArrayList<>();
        String[] k = aboutTarget.split(" ");
        if (k.length < 2) {
            return l;
        }
        String lb = labels.getOrDefault(labelKeyOf(aboutTarget), "");
        switch (k[0]) {
            case "GROUP" -> {
                int[] g = groups.get(tkey(Double.parseDouble(k[1])));
                l.add("Label: " + lb);
                l.add("Channels: " + (g == null ? "none" : channelRange(g) + "  (" + g.length + " ch)"));
                l.add("Order: " + (groupNumeric ? "Numerical" : "Ordered (as stored)") + (g == null ? "" : "   " + Arrays.stream(g).limit(12).mapToObj(c -> Integer.toString(c + 1)).collect(java.util.stream.Collectors.joining(" "))));
            }
            case "IP", "FP", "CP", "BP", "PRESET" -> {
                int kind = palKind(k[0]), n = tkey(Double.parseDouble(k[1]));
                int[] v = palettes.get(k[0]).get(n);
                List<Integer> chs = new ArrayList<>();
                if (v != null) {
                    for (int ch = 0; ch < CHANNELS; ch++) {
                        for (int q = -1; q < NP; q++) {
                            if (v[ch * (NP + 1) + q + 1] >= 0 && !chs.contains(ch)) {
                                chs.add(ch);
                            }
                        }
                    }
                }
                l.add("Label: " + lb);
                l.add("Channels: " + (chs.isEmpty() ? "none" : channelRange(chs.stream().mapToInt(Integer::intValue).toArray()) + "  (" + chs.size() + " ch)"));
                l.add("Options: " + (palFlag(kind, n, PAL_ABSOLUTE) ? "Absolute " : "") + (palFlag(kind, n, PAL_LOCKED) ? "Locked " : "")
                        + (palFlag(kind, n, PAL_BY_TYPE) ? "By Type" : ""));
                // where it is used: cues whose stored values reference it
                StringBuilder used = new StringBuilder();
                int ref = refOf(kind, n);
                lists.forEach((list, cl) -> cl.forEach((key, c) -> {
                    for (int r : c.refs) {
                        if (r == ref) {
                            used.append(used.isEmpty() ? "" : ", ").append(list).append("/").append(cueName(key));
                            break;
                        }
                    }
                }));
                l.add("Referenced in cues: " + (used.isEmpty() ? "none" : used));
                if (kind < 4) {
                    StringBuilder pu = new StringBuilder();
                    presetNest.forEach((pn, a) -> {
                        if (Arrays.stream(a).anyMatch(x -> x == ref)) {
                            pu.append(pu.isEmpty() ? "" : ", ").append(tname(pn));
                        }
                    });
                    l.add("Nested in presets: " + (pu.isEmpty() ? "none" : pu));
                }
            }
            case "LIST" -> {
                int n = Integer.parseInt(k[1]);
                l.add("Cue list " + n + ": " + (lists.containsKey(n) ? lists.get(n).size() + " cues" : "empty"));
                if (labels.containsKey("LIST " + n)) {
                    l.add("Label: " + labels.get("LIST " + n));
                }
                Playback pb = n == list ? null : playbackOf(n);
                l.add("Playback: " + (n == list ? "Master" : pb == null ? "none" : pb.slot >= 0 ? "Fader " + (pb.slot + 1) : "Background"));
                l.add("Priority: " + priority(n) + "   (a higher priority owns a channel whatever the order)");
                l.add("Background: " + (listProp(n, L_BACKGROUND) ? "On" : "Off") + "   (comes back when the list above releases)");
                l.add("Back From First: " + LC_BACK_NAMES[backFromFirst(n)]);
                l.add("Go From Last: " + LC_BACK_NAMES[goFromLast(n)]);
                l.add("Stomp: " + LC_STOMP_NAMES[listCfg(n, LC_STOMP)]);
                l.add("Master: " + LC_MASTER_NAMES[masterType(n)]);
                l.add("Assert: " + (listProp(n, L_ASSERT) ? "On" : "Off"));
                l.add("Mode: " + (listProp(n, L_HTP) ? "HTP" : "LTP"));
                l.add("Phantom: " + (g3.phantom(n) ? "On" : "Off") + "   (Go does not change the selected cue)");
                l.add("Background Priority: " + g3.bgPriority(n));
                l.add("OOS Sync: " + (listProp(n, Gap3.L_OOS) ? "On" : "Off") + "   Executes: " + g3.listExec.getOrDefault(n, List.of()));
                for (int xi = 0; xi < Gap4.X_BITS.length; xi++) {
                    l.add(Gap4.X_NAMES[xi] + ": " + (listProp(n, Gap4.X_BITS[xi]) ? "On" : "Off"));
                }
                l.add(g4.filterText(false, n) + "   (tap: the selection / the Filter keys, again to clear)");
                l.add("Tap a property to change it.");
            }
            case "CUE" -> {
                Cue c = viewCues().get((int) Math.round(Double.parseDouble(k[1]) * 1000));
                if (c == null) {
                    l.add("Not recorded");
                    break;
                }
                int on = 0, mv = 0;
                for (int ch = 0; ch < CHANNELS; ch++) {
                    on += c.levels[ch] != 0 ? 1 : 0;
                }
                for (boolean b : c.expl) {
                    mv += b ? 1 : 0;
                }
                l.add("Label: " + c.label);
                l.add("Triggers: " + (g3.triggerList(c).isEmpty() ? "none" : g3.triggerList(c)));
                l.add("Channels up: " + on + "    Moves: " + mv);
                l.add("Time: " + c.up / 10F + " / " + c.down / 10F + "    Delay: " + c.delay / 10F + (c.follow >= 0 ? "    Follow: " + c.follow / 10F : "")
                        + (c.hang >= 0 ? "    Hang: " + c.hang / 10F : ""));
                l.add((c.mark ? "Mark  " : "") + (c.blocked ? "Block  " : "") + (c.asserted ? "Assert  " : "") + (c.allFade ? "AllFade  " : "")
                        + (c.scene.isEmpty() ? "" : "Scene: " + c.scene));
            }
            case "SUB" -> {
                int s = Integer.parseInt(k[1]) - 1;
                int on = 0;
                for (byte b : subContent[s]) {
                    on += b != 0 ? 1 : 0;
                }
                l.add("Label: " + subLabel(s));
                l.add("Channels: " + on + "    Level: " + subEff(s) + "%    " + subModeName(s));
                l.add("Kind: " + SUB_KINDS[subFxMode[s]] + "    Master: " + (subInhibit[s] ? "Inhibitive" : "Additive") + "    "
                        + (subLtp[s] ? "LTP" : "HTP") + "    Priority " + subPriority(s) + (subExcl[s] ? "    Exclusive" : "")
                        + (subNoRec[s] ? "    Exclude From Record" : "") + (subNoGM[s] ? "    Exclude From Grandmaster" : ""));
                l.add(g4.filterText(true, s) + "   (tap: the selection / the Filter keys, again to clear)");
                l.add("Bump: " + SUB_BTN[Math.max(0, Math.min(SUB_BTN.length - 1, subBumpMode[s]))]
                        + (subTimed(s) ? "    Up " + subUp[s] / 10F + "  Dwell " + (subDwell[s] < 0 ? "Hold" : subDwell[s] / 10F) + "  Down " + subDown[s] / 10F : ""));
            }
            case "HELP" -> {
                String[] h = HELP.get(k[1]);
                if (h == null) {
                    l.add("No help text for this key yet.");
                } else {
                    l.add(h[0]);
                    for (int i = 1; i < h.length; i++) {
                        if (!h[i].isEmpty()) {
                            l.add("Syntax: " + h[i]);
                        }
                    }
                }
            }
            case "MACRO" -> {
                List<String> m = macros.get(Integer.parseInt(k[1]));
                StringBuilder sb = new StringBuilder();
                for (String x : m == null ? List.<String>of() : m) {
                    sb.append(sb.isEmpty() ? "" : " ").append(label(x));
                }
                l.add("Label: " + lb);
                l.add("Contents: " + (m == null ? "empty" : sb));
                l.add("Used by cues: " + usageOf("MACRO", Integer.parseInt(k[1])));
            }
            case "SNAPSHOT" -> {
                int sn = Integer.parseInt(k[1]);
                l.add("Label: " + lb);
                l.add(snapshots.containsKey(sn) ? "Stored display layout" : "Empty");
                l.add("Used by cues: " + usageOf("SNAPSHOT", sn));
            }
            case "EFFECT" -> {
                var f = fx.effects.get(Integer.parseInt(k[1]));
                if (f != null) {
                    l.add("Label: " + f.label);
                    l.add("Type: " + Effects.TYPES[f.type] + "    Parameter: " + Effects.PARAMS[f.param] + "    Scale: " + f.size + "%    Cycle: " + f.cycle / 10F);
                    l.add("Entry: " + Effects.ENTRY[f.entry] + "    Exit: " + Effects.EXIT[f.exit]);
                    int n = Integer.parseInt(k[1]);
                    l.add("Running on: " + fx.running.stream().filter(r -> r.effect() == n).mapToInt(r -> r.chans().length).sum() + " ch");
                    l.add("Used by cues: " + usageOf("EFFECT", n));
                }
            }
            default -> {
            }
        }
        return l;
    }

    /** The cues (and subs) that use a macro, snapshot or effect, as "list/cue" names. */
    private String usageOf(String what, int n) {
        List<String> u = new ArrayList<>();
        lists.forEach((ln, cs) -> cs.forEach((key, c) -> {
            boolean uses = switch (what) {
                case "MACRO" -> c.execMacro == n;
                case "SNAPSHOT" -> c.execSnap == n;
                default -> c.fxRuns.stream().anyMatch(r -> r[0] == n);
            };
            if (uses && u.size() < 12) {
                u.add(ln + "/" + tname(key));
            }
        }));
        if (what.equals("EFFECT")) {
            for (int s = 0; s < SUBS; s++) {
                int ss = s;
                if (subFx.get(s).stream().anyMatch(r -> r[0] == n)) {
                    u.add("Sub " + (ss + 1));
                }
            }
        }
        return u.isEmpty() ? "none" : String.join(", ", u);
    }

    /** Channels as Eos writes them: "1 Thru 5 + 8". */
    public static String channelRange(int[] chs) {
        int[] a = chs.clone();
        Arrays.sort(a);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < a.length; i++) {
            int j = i;
            while (j + 1 < a.length && a[j + 1] == a[j] + 1) {
                j++;
            }
            sb.append(sb.isEmpty() ? "" : " + ").append(a[i] + 1).append(j > i ? " Thru " + (a[j] + 1) : "");
            i = j;
        }
        return sb.toString();
    }
    public boolean dataLatched;
    /** [Data] pressed once: the data shows until the next key. */
    public boolean dataTemp;

    /** The values behind palette references are shown ([Data] pressed, or latched). */
    public boolean dataShown() {
        return dataLatched || dataTemp;
    }

    /** The Blind target's name, as the top of the Blind display shows it. */
    public String blindTitle() {
        int k = palKind(blindKind);
        if (k >= 0) {
            return PAL_NAMES[k] + " " + tname(blindKey);
        }
        if (blindKind.equals("SUB")) {
            return "Sub " + (blindKey + 1);
        }
        return blindKey < 0 ? "no cue" : "Cue " + blindCueLabel(blindKey);
    }

    /** Whether the Blind target stores data for channel {@code ch} / parameter {@code q} (INT for intensity). */
    public boolean blindHas(int ch, int q) {
        int k = palKind(blindKind);
        if (k >= 0) {
            int[] v = palettes.get(blindKind).get(blindKey);
            return v != null && v[palSlot(ch, q)] >= 0;
        }
        if (blindKind.equals("SUB")) {
            return q == INT ? subContent[blindKey][ch] != 0 : sp(blindKey)[ch * NP + q] >= 0;
        }
        Cue c = blindCues().get(blindKey);
        return c != null && (q == INT ? c.expl[ch] : c.explP[ch * NP + q]);
    }

    /** T6: in Blind on a By Type palette, what a channel's data is: 0 none (or not a By Type palette), 1 the leader of its fixture type
     * (shown blue), 2 discrete data of its own (white), 3 a follower that uses the leader's data (magenta). */
    public int blindRole(int ch, int q) {
        int k = palKind(blindKind);
        if (k < 0 || !palFlag(k, blindKey, PAL_BY_TYPE)) {
            return 0;
        }
        int[] v = palettes.get(blindKind).get(blindKey);
        int lead = v == null ? -1 : byTypeLeader(v, ch, q);
        return lead < 0 ? 0 : lead == ch ? 1 : v[palSlot(ch, q)] >= 0 ? 2 : 3;
    }

    private int byTypeLeader(int[] v, int ch, int q) {
        for (int o = 0; o < CHANNELS; o++) {
            if (fixture(o) == fixture(ch) && v[palSlot(o, q)] >= 0) {
                return o;
            }
        }
        return -1;
    }

    /** The Blind target's value for a channel / parameter (a cue: what tracks into it), -1 when it holds none. */
    public int blindValue(int ch, int q) {
        int k = palKind(blindKind);
        if (k >= 0) {
            int[] v = palettes.get(blindKind).get(blindKey);
            int x = v == null ? -1 : v[palSlot(ch, q)];
            if (x < 0 && v != null && palFlag(k, blindKey, PAL_BY_TYPE)) {
                int lead = byTypeLeader(v, ch, q);
                x = lead < 0 ? -1 : v[palSlot(lead, q)]; // a follower shows the leader's data
            }
            return x;
        }
        if (blindKind.equals("SUB")) {
            return q == INT ? (subContent[blindKey][ch] != 0 ? subContent[blindKey][ch] : -1) : sp(blindKey)[ch * NP + q];
        }
        if (!blindCues().containsKey(blindKey)) {
            return -1;
        }
        return q == INT ? trackedLevel(blindCues(), blindKey, ch) : trackedParam(blindCues(), blindKey, ch, q);
    }

    /** Sets (v >= 0) or removes (v < 0, [At] [Enter] in Blind) the Blind target's data for a channel / parameter. */
    public void blindSet(int ch, int q, int v) {
        int k = palKind(blindKind);
        if (k >= 0) {
            int[] pv = palettes.get(blindKind).get(blindKey);
            if (pv != null) {
                pv[palSlot(ch, q)] = v < 0 ? -1 : v;
            }
            return;
        }
        if (blindKind.equals("SUB")) {
            if (q == INT) {
                subContent[blindKey][ch] = (byte) Math.max(0, v);
            } else {
                sp(blindKey)[ch * NP + q] = (byte) (v < 0 ? -1 : v);
            }
            return;
        }
        Cue c = blindCues().get(blindKey);
        if (c == null) {
            throw new IllegalArgumentException("no cue in Blind");
        }
        if (q == INT) {
            c.levels[ch] = (byte) Math.max(0, v);
            c.expl[ch] = v >= 0;
        } else {
            c.params[ch * NP + q] = (byte) Math.max(0, v);
            c.explP[ch * NP + q] = v >= 0;
        }
    }

    /** A channel held down by an inhibitive submaster. */
    public boolean inhibited(int ch) {
        for (int s = 0; s < SUBS; s++) {
            if (subInhibit[s] && subContent[s][ch] != 0 && subLevel[s] < 100) {
                return true;
            }
        }
        return false;
    }

    /** S9: a channel held by an Exclusive sub that is up: nothing else may move it (shown "s" in Live). */
    public boolean shielded(int ch) {
        for (int s = 0; s < SUBS; s++) {
            if (subExcl[s] && subFxMode[s] == 0 && !subInhibit[s] && subContent[s][ch] != 0 && subEff(s) > 0) {
                return true;
            }
        }
        return false;
    }

    /** A channel whose intensity is still on its way in the running fade. */
    public boolean fadingCh(int ch) {
        return fades.fadingI(ch) && !fades.paused;
    }

    /** Where a channel's intensity comes from, for About Channel. */
    public String sourceOf(int ch) {
        if (parked[ch] >= 0) {
            return "Parked at " + parked[ch];
        }
        if (prog[ch] >= 0) {
            return captured[ch] ? "Manual (captured)" : "Manual";
        }
        if (sub(ch) > 0 && sub(ch) >= play[ch]) {
            for (int s = 0; s < SUBS; s++) {
                if (subContent[s][ch] != 0 && subLevel[s] > 0) {
                    return "Sub " + (s + 1);
                }
            }
        }
        Playback o = others.length == 0 ? null : ownerPb(ch);
        if (o != null) {
            return "Cue " + o.list + "/" + cueName(o.current) + (o.slot >= 0 ? " (fader " + (o.slot + 1) + ")" : " (background)");
        }
        if (current >= 0) {
            Integer src = null;
            for (var en : cues.headMap(current, true).descendingMap().entrySet()) {
                if (en.getValue().expl[ch]) {
                    src = en.getKey();
                    break;
                }
            }
            return src == null ? "Default" : "Cue " + cueLabel(src) + (src == current ? "" : " (tracked)");
        }
        return "Default";
    }

    /** [Blind]: the selected cue (else the active one, else the pending one), as Eos opens Blind. */
    private void enterBlind() {
        // Preserve Blind Cue (Setup > Displays): Blind opens on the cue it showed last time
        boolean keep = preserveBlind && blindKind.equals("CUE") && blindKey >= 0 && cues.containsKey(blindKey);
        blind = true;
        blindKind = "CUE";
        Integer pend = pending();
        blindList = -1;
        if (keep) {
            displays.openAuto(0, Displays.CHANNELS);
            message = "Blind: " + blindTitle();
            return;
        }
        blindKey = selCue >= 0 && cues.containsKey(selCue) ? selCue : current >= 0 ? current : pend != null ? pend : -1;
        displays.openAuto(0, Displays.CHANNELS);
        message = "Blind: " + blindTitle();
    }

    /** [Next] / [Last] on an empty line in Blind: the next / last target of the same kind. */
    private void blindStep(int d) {
        TreeMap<Integer, ?> m = palKind(blindKind) >= 0 ? palettes.get(blindKind) : blindKind.equals("SUB") ? null : blindCues();
        if (m == null) {
            blindKey = Math.floorMod(blindKey + d, SUBS);
        } else {
            Integer k = d > 0 ? m.higherKey(blindKey) : m.lowerKey(blindKey);
            if (k == null) {
                message = "Blind: no " + (d > 0 ? "next" : "last") + " target";
                return;
            }
            blindKey = k;
        }
        if (blindKind.equals("CUE")) {
            selCue = blindKey;
        }
        message = "Blind: " + blindTitle();
    }
    /** Live / Blind table in spreadsheet format. */
    public boolean format;
    /** Live / Blind channel view: false Summary (tiles), true Table (fixture-type tables). Spreadsheet ({@link #format})
     * exists only in Blind, as on Eos. */
    public boolean tableView;
    /** Live / Blind configuration menu (in the tab tools menu of the Live tab), as on Eos. */
    public boolean suppressStatus, mcWrap = true, suppressLabels, refLabels = true, groupBy5 = false, highContrast = true;
    /** 100 Channel Display Mode: 0 off, 1 5x20, 2 4x25. */
    public int hundredMode;
    /** The Live configuration saved with Set Current as Default (Reset to Default goes back to it), -1 none. */
    public int liveDefault = -1;
    /** The open tab tools menu: its monitor (-1 none), the tab (index) it is for, and whether the display's own configuration
     * submenu is open beside it. */
    public int menuMon = -1, menuTab;
    public boolean menuSub;
    /** The Patch fixture-type picker: its monitor (-1 closed), the channel (0-based) and part (0 = the channel itself, else the
     * part number in by-address mode) it sets, and the first row shown. */
    public int pickMon = -1, pickCh, pickPart, pickFirst;
    public static final int PICK_ROWS = 13;

    /** Opens the type picker on monitor m for channel ch (or its part). */
    public void openTypePick(int m, int ch, int part) {
        pickMon = m;
        pickCh = ch;
        pickPart = part;
        int cur = pickCurrent();
        pickFirst = Math.max(0, Math.min(Math.max(0, LIBRARY.size() - PICK_ROWS), cur - PICK_ROWS / 2));
    }

    /** The library index of the type the picker is changing. */
    public int pickCurrent() {
        if (pickPart > 0) {
            var pm = chParts.get(pickCh);
            int[] v = pm == null ? null : pm.get(pickPart);
            return v == null ? 0 : v[0];
        }
        return type[pickCh];
    }

    public void pickScroll(int delta) {
        pickFirst = Math.max(0, Math.min(Math.max(0, LIBRARY.size() - PICK_ROWS), pickFirst + delta));
    }

    /** Sets the picked library entry on the channel / part and closes the picker. */
    public void pickType(int idx) {
        if (pickMon < 0 || idx < 0 || idx >= LIBRARY.size()) {
            return;
        }
        if (pickPart > 0) {
            var pm = chParts.get(pickCh);
            int[] v = pm == null ? null : pm.get(pickPart);
            if (v != null) {
                v[0] = idx;
                message = "Chan " + (pickCh + 1) + " part " + pickPart + ": " + LIBRARY.get(idx).name();
            }
        } else {
            type[pickCh] = idx;
            lostType.remove(pickCh);
            int over = overlapping(pickCh).length;
            message = "Chan " + (pickCh + 1) + ": " + fixture(pickCh).name()
                + (over > 0 ? " (overlaps " + over + " channel" + (over == 1 ? "" : "s") + ")" : "");
        }
        pickMon = -1;
    }
    /** Replace Tab: the tab (monitor * 32 + index) the next display chosen in the browser replaces, -1 none. */
    public int replaceTab = -1;

    public int liveBits() {
        return (suppressStatus ? 1 : 0) | (mcWrap ? 2 : 0) | (suppressLabels ? 4 : 0) | (refLabels ? 8 : 0) | (groupBy5 ? 16 : 0)
                | (highContrast ? 32 : 0) | hundredMode << 6;
    }

    public void setLiveBits(int b) {
        suppressStatus = (b & 1) != 0;
        mcWrap = (b & 2) != 0;
        suppressLabels = (b & 4) != 0;
        refLabels = (b & 8) != 0;
        groupBy5 = (b & 16) != 0;
        highContrast = (b & 32) != 0;
        hundredMode = (b >> 6) & 3;
    }

    /** Eos defaults of the Live / Blind configuration. */
    public static final int LIVE_EOS_DEFAULT = 2 | 8 | 32; // no Group Channels By 5: one continuous grid, as Eos Home

    /** Runs a tab tools menu entry; the configuration toggles keep the menu open, as on Eos. */
    public void menuPick(String k) {
        int m = menuMon;
        List<Integer> t = displays.tabs.get(m);
        int tab = menuTab < t.size() ? t.get(menuTab) : -1;
        boolean keepOpen = false;
        switch (k) {
            case "close" -> {
                if (tab >= 0 && Displays.closable(tab)) {
                    displays.close(m, menuTab);
                }
            }
            case "replace" -> {
                if (tab >= 0 && Displays.closable(tab)) {
                    replaceTab = m * 32 + menuTab;
                    displays.open(m, Displays.BROWSER);
                    message = "Replace Tab: choose a display (Escape returns)";
                }
            }
            case "closeothers" -> {
                for (int i = t.size() - 1; i >= 0; i--) {
                    if (i != menuTab && Displays.closable(t.get(i))) {
                        t.remove(i);
                    }
                }
                displays.active[m] = Math.max(0, t.indexOf(tab));
            }
            case "closeall" -> {
                t.removeIf(Displays::closable);
                displays.active[m] = 0;
            }
            case "resetcols" -> {
                displays.scroll[m] = 0;
                message = "Columns are at their default widths";
            }
            case "lock" -> displays.locked[m] = !displays.locked[m];
            case "newtabs" -> {
                boolean same = displays.newTabsMon == m && displays.newTabsFrame == displays.fsel[m];
                displays.newTabsMon = same ? -1 : m;
                displays.newTabsFrame = displays.fsel[m];
            }
            case "frames" -> {
                displays.cycleLayout(m);
                message = "Frames: " + displays.layoutName(m);
                keepOpen = true;
            }
            case "fsplitc", "fsplitr" -> {
                message = displays.splitFrame(m, k.equals("fsplitc")) ? "Frame split: " + displays.layoutName(m) : "Error: at most " + Displays.MAX_FRAMES + " frames";
                keepOpen = true;
            }
            case "fmerge" -> {
                message = displays.mergeFrame(m) ? "Frames merged: " + displays.layoutName(m) : "Error: no frame next to this one has the same width or height";
                keepOpen = true;
            }
            case "fleft", "fright", "ftop", "fbottom", "fleftin", "frightin", "ftopin", "fbottomin" -> {
                boolean in = k.endsWith("in");
                String edge = in ? k.substring(0, k.length() - 2) : k;
                int dir = edge.equals("fleft") ? 0 : edge.equals("fright") ? 1 : edge.equals("ftop") ? 2 : 3;
                double d = (dir == 0 || dir == 2) == in ? 0.05 : -0.05;
                message = displays.resizeFrame(m, dir, d) ? "Frame resized" : "Error: that edge cannot move";
                keepOpen = true;
            }
            case "favcia" -> {
                List<Integer> ft = displays.tabs.get(Math.max(0, menuMon));
                g5.setFavorite(menuTab < ft.size() ? ft.get(menuTab) : -1);
                keepOpen = true;
            }
            case "zoomin", "zoomout" -> {
                if (tab == Displays.SHEET && g4.sheetLocked()) {
                    message = "The Magic Sheet is locked";
                    keepOpen = true;
                    break;
                }
                int key = m * 1000 + tab, z = displays.zoom.getOrDefault(key, 0) + (k.equals("zoomin") ? 1 : -1);
                displays.zoom.put(key, Math.max(-2, Math.min(2, z)));
                keepOpen = true;
            }
            case "sub" -> {
                menuSub = !menuSub;
                keepOpen = true;
            }
            case "statusbar", "mcwrap", "suppresslabels", "reflabels", "group5", "contrast", "h0", "h1", "h2" -> {
                switch (k) {
                    case "statusbar" -> suppressStatus = !suppressStatus;
                    case "mcwrap" -> mcWrap = !mcWrap;
                    case "suppresslabels" -> suppressLabels = !suppressLabels;
                    case "reflabels" -> refLabels = !refLabels;
                    case "group5" -> groupBy5 = !groupBy5;
                    case "contrast" -> highContrast = !highContrast;
                    default -> hundredMode = k.charAt(1) - '0';
                }
                keepOpen = true;
            }
            case "resetdef" -> {
                setLiveBits(liveDefault >= 0 ? liveDefault : LIVE_EOS_DEFAULT);
                keepOpen = true;
            }
            case "setdef" -> {
                liveDefault = liveBits();
                message = "Live / Blind default set";
                keepOpen = true;
            }
            case "eosdef" -> {
                setLiveBits(LIVE_EOS_DEFAULT);
                keepOpen = true;
            }
            default -> {
                if (k.startsWith("cfg:")) {
                    g4.cfgPick(k);
                    keepOpen = true;
                }
            }
        }
        if (!keepOpen) {
            menuMon = -1;
            menuSub = false;
        }
        syncMode();
    }
    /** Dimmer curves: how a channel's level maps to its DMX intensity. */
    public static final String[] CURVES = {"Linear", "Square", "Inverse Square", "Preheat 10%", "Slow Top", "Switch at 50%", "User"};
    /** The user curve: output at 0, 25, 50, 75 and 100 % in (straight lines between). */
    public final int[] userCurve = {0, 25, 50, 75, 100};
    /** Colour path 2 (user): fades pass through this colour (R G B, 0-100), set from the Color Picker. */
    public final int[] pathVia = {100, 100, 100};
    /** User colour paths recorded from the picker's via colour ([Record] [Color Path] n, n above the built-in eight). */
    public final TreeMap<Integer, int[]> userPaths = new TreeMap<>();

    public int clampPath(int v) {
        return userPaths.containsKey(v) ? v : Math.max(0, Math.min(PATHS.length - 1, v));
    }

    public String pathName(int v) {
        return v < PATHS.length ? PATHS[v] : userPaths.containsKey(v) ? "User " + v : "?";
    }

    /** CP2: a color path chosen by hand for channels, kept until the next Record / Update puts it in the cue (red "c" in Live). */
    public final int[] progPath = new int[CHANNELS];
    /** CP2 Fade display: the path whose fade shows large, how far the scrub bar is (0-100) and whether Replay is running it. */
    public int pathSel;
    public float pathScrub = 100;
    public boolean pathPlay;

    /** CP2: the channel has a color path in the cue that is playing (blue "c"). */
    public boolean pathInCue(int ch) {
        Cue pc = playCue();
        return pc != null && pc.chPath.containsKey(ch);
    }

    /** CP2: the two colours (R G B, 0-100) the Fade display fades between: the first selected channel as it is now and as it was
     * programmed by hand; red to blue when there is no such fade. */
    public float[][] pathEnds() {
        if (selection.length > 0) {
            int ch = selection[0];
            float[] a = {playP[ch][RED], playP[ch][GREEN], playP[ch][BLUE]};
            float[] b = {progP[ch][RED], progP[ch][GREEN], progP[ch][BLUE]};
            if (b[0] >= 0 && b[1] >= 0 && b[2] >= 0 && (a[0] != b[0] || a[1] != b[1] || a[2] != b[2])) {
                return new float[][] {a, b};
            }
        }
        return new float[][] {{100, 0, 0}, {0, 0, 100}};
    }

    /** CP2: the colour (0xRRGGBB) of path p, {@code tp} (0-1) of the way from one end to the other. */
    public int pathColorAt(int p, float tp) {
        Object[] r = Fades.resolvePath(p >= PATHS.length ? 2 : p, userPaths.containsKey(p) && p >= PATHS.length ? userPaths.get(p) : pathVia);
        float[][] ends = pathEnds();
        int[] via = (int[]) r[2];
        float[] c = Fades.pathAt((Integer) r[0], (Boolean) r[1], new float[] {via[0], via[1], via[2]}, ends[0], ends[1], Math.max(0, Math.min(1, tp)));
        return Math.round(Math.max(0, Math.min(100, c[0])) * 2.55F) << 16 | Math.round(Math.max(0, Math.min(100, c[1])) * 2.55F) << 8
                | Math.round(Math.max(0, Math.min(100, c[2])) * 2.55F);
    }

    /** CP2: the paths the Color Path display lists, in order (the eight built-in ones, then the user's). */
    public List<Integer> pathList() {
        List<Integer> l = new ArrayList<>();
        for (int i = 0; i < PATHS.length; i++) {
            l.add(i);
        }
        l.addAll(userPaths.keySet());
        return l;
    }

    /** CP2: {@code [chans] Path p Enter} chooses a color path for those channels by hand (0 takes it off); the next Record / Update
     * stores it in the cue. */
    private boolean manualPathCommand(List<String> t) {
        int pi = t.indexOf("PATH");
        if (pi < 0 || patchMode || pi + 2 != t.size() || !isNumber(t.get(pi + 1)) || t.contains("CUE") || t.contains("REC") || t.contains("RECONLY")
                || t.contains("ABOUT") || t.contains("COPY") || t.contains("MOVE") || t.contains("LABEL") || t.contains("UPDATE")) {
            return false;
        }
        int[] sel = pi == 0 ? selection : parseSelection(new ArrayList<>(t.subList(0, pi)));
        if (sel.length == 0) {
            throw new IllegalArgumentException("select channels first (or: Cue n Path p)");
        }
        int p = clampPath((int) number(t, pi + 1));
        for (int ch : sel) {
            progPath[ch] = p;
        }
        selection = sel;
        message = channelRange(sel) + (p == 0 ? ": color path off" : " on " + pathName(p) + " (Record to keep it)");
        return true;
    }

    public static final String[] PATHS = {"Linear", "Hue", "User (via colour)", "Hue (other way)", "Via White", "Via Black", "Via Grey", "Via Saturation"};
    /** Layout Sheet and Pixel Map: the cell each channel sits in; edit mode moves channels between cells. */
    public final int[] sheetCell = new int[CHANNELS], pixCell = new int[CHANNELS];
    public boolean layoutEdit;

    {
        for (int i = 0; i < CHANNELS; i++) {
            sheetCell[i] = i;
            pixCell[i] = i;
        }
    }

    /** The channel in a layout cell. */
    public static int inCell(int[] cells, int cell) {
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] == cell) {
                return i;
            }
        }
        return -1;
    }

    /** Edit mode: moves the first selected channel to a cell, swapping with the channel there. */
    public void moveToCell(int[] cells, int cell) {
        if (selection.length == 0) {
            message = "Select a channel, then tap the cell to move it there";
            return;
        }
        int ch = selection[0], other = inCell(cells, cell);
        if (other >= 0) {
            cells[other] = cells[ch];
        }
        cells[ch] = cell;
        message = "Chan " + (ch + 1) + " moved to cell " + (cell + 1);
    }

    /** Colour path 2: the via colour from the Color Picker's current pick. */
    public void setPathVia() {
        for (int k = 0; k < 3; k++) {
            pathVia[k] = Math.round(cpPicked[k]);
        }
        message = "Path 2 via " + pathVia[0] + " " + pathVia[1] + " " + pathVia[2];
    }
    public final int[] curve = new int[CHANNELS];
    /** Patch attributes per channel: {Proportion} 0-200 % of the intensity, {GM Exempt} (ignores the Grand Master and Blackout),
     * {Invert Pan}, {Invert Tilt}, {Swap P/T} (applied in the DMX output) and {LD Flags} (stored only). */
    public final int[] proportion = newHundreds();
    public final boolean[] gmExempt = new boolean[CHANNELS], invertPan = new boolean[CHANNELS], invertTilt = new boolean[CHANNELS],
            swapPT = new boolean[CHANNELS], ldFlags = new boolean[CHANNELS];

    private static int[] newHundreds() {
        int[] a = new int[CHANNELS];
        Arrays.fill(a, 100);
        return a;
    }

    private static final java.util.Set<String> PATCH_ATTRS = java.util.Set.of("PROPORTION", "CURVE", "GMEXEMPT", "INVPAN", "INVTILT", "SWAPPT",
            "LDFLAGS", "UNPATCH", "TYPE", "PATH");
    /** Default colour path of each channel (Eos {Color Path} in Patch); a cue's own path wins. */
    public final int[] defPath = new int[CHANNELS];
    /** Patch address column: 0 entered (u/addr), 1 output (absolute), 2 offset in the universe (Eos [Data] in Patch). */
    public int addrView;

    /** The Attributes column of the Patch display: short tags of the channel's patch attributes. */
    public String attrTags(int ch) {
        StringBuilder sb = new StringBuilder();
        if (proportion[ch] != 100) {
            sb.append("Pr").append(proportion[ch]).append(' ');
        }
        if (curve[ch] != 0) {
            sb.append("Cv").append(curve[ch]).append(' ');
        }
 if (defPath[ch] != 0) {
            sb.append("Pa").append(defPath[ch]).append(' ');
        }
        sb.append(gmExempt[ch] ? "GMx " : "").append(invertPan[ch] ? "iP " : "").append(invertTilt[ch] ? "iT " : "")
                .append(swapPT[ch] ? "Sw " : "").append(ldFlags[ch] ? "LD " : "");
        return sb.toString().trim();
    }

    /** [chans] {Proportion} n / {Curve} n / {GM Exempt} / {Invert Pan} / {Invert Tilt} / {Swap P/T} / {LD Flags} [Enter]: Patch
     * attributes (a value key without a number removes it; the others toggle); [chans] {Unpatch} [Enter] [Enter] resets the
     * channel's patch, type and label. */
    private void patchAttr(List<String> t) {
        int ai = 0;
        while (!PATCH_ATTRS.contains(t.get(ai))) {
            ai++;
        }
        String attr = t.get(ai);
        int[] chans = ai == 0 ? selection : parseSelection(new ArrayList<>(t.subList(0, ai)));
        if (chans.length == 0) {
            throw new IllegalArgumentException("no channels");
        }
        boolean hasNum = ai + 1 < t.size() && isNumber(t.get(ai + 1));
        switch (attr) {
            case "UNPATCH" -> {
                if (!confirmed && deleteConfirm) {
                    confirmLine = new ArrayList<>(lastLine);
                    message = "Unpatch " + channelRange(chans) + "? [Enter] to confirm";
                    return;
                }
                for (int ch : chans) {
                    resetChannelPatch(ch);
                }
                message = "Unpatched (patch, type and label reset) " + channelRange(chans);
            }
            case "TYPE" -> {
                int n = hasNum ? (int) number(t, ai + 1) : -1;
                if (hasNum && (n < 1 || n > LIBRARY.size())) {
                    throw new IllegalArgumentException("type 1-" + LIBRARY.size());
                }
                for (int ch : chans) {
                    type[ch] = hasNum ? n - 1 : (type[ch] + 1) % LIBRARY.size();
                    lostType.remove(ch);
                }
                message = "Type " + (type[chans[0]] + 1) + ": " + fixture(chans[0]).full() + " (" + channelRange(chans) + ")";
            }
            case "PATH" -> {
                int v = hasNum ? clampPath((int) number(t, ai + 1)) : 0;
                for (int ch : chans) {
                    defPath[ch] = v;
                }
                message = "Color Path " + (hasNum ? pathName(v) : "removed") + ": " + channelRange(chans);
            }
            case "PROPORTION" -> {
                int v = hasNum ? (int) Math.max(0, Math.min(200, number(t, ai + 1))) : 100;
                for (int ch : chans) {
                    proportion[ch] = v;
                }
                message = "Proportion " + (hasNum ? v + "%" : "removed") + ": " + channelRange(chans);
            }
            case "CURVE" -> {
                int v = hasNum ? curveRef(number(t, ai + 1)) : 0;
                for (int ch : chans) {
                    curve[ch] = v;
                }
                message = "Curve " + (hasNum ? curveName(v) : "removed") + ": " + channelRange(chans);
            }
            default -> {
                boolean[] flag = switch (attr) {
                    case "GMEXEMPT" -> gmExempt;
                    case "INVPAN" -> invertPan;
                    case "INVTILT" -> invertTilt;
                    case "SWAPPT" -> swapPT;
                    default -> ldFlags;
                };
                boolean on = Arrays.stream(chans).anyMatch(c -> !flag[c]);
                for (int ch : chans) {
                    flag[ch] = on;
                }
                message = label(attr) + (on ? " on: " : " off: ") + channelRange(chans);
            }
        }
        selection = chans;
    }

    /** Patch, type, label, parts, preheat and patch attributes of a channel back to default. */
    void resetChannelPatch(int ch) {
        patch[ch] = 0;
        type[ch] = 0;
        labels.remove("CHAN " + (ch + 1));
        chParts.remove(ch);
        g5b.resetChannel(ch);
        preheat[ch] = 0;
        proportion[ch] = 100;
        curve[ch] = 0;
        defPath[ch] = 0;
        gmExempt[ch] = invertPan[ch] = invertTilt[ch] = swapPT[ch] = ldFlags[ch] = false;
    }

    /** [Delete] [Chan] n [Enter] [Enter]: the channel is unpatched and reset, and its data leaves the groups, palettes, subs
     * and cues. */
    private void deleteChannels(int[] chans) {
        for (int ch : chans) {
            resetChannelPatch(ch);
            prog[ch] = -1;
            Arrays.fill(progP[ch], -1);
            Arrays.fill(progRef[ch], -1);
            groups.replaceAll((k, g) -> Arrays.stream(g).filter(c -> c != ch).toArray());
            for (TreeMap<Integer, int[]> pm : palettes.values()) {
                for (int[] pv : pm.values()) {
                    for (int q = INT; q < NP; q++) {
                        pv[palSlot(ch, q)] = -1;
                    }
                }
            }
            for (int sb = 0; sb < SUBS; sb++) {
                subContent[sb][ch] = 0;
                for (int q = 0; q < NP; q++) {
                    sp(sb)[ch * NP + q] = -1;
                }
            }
            for (TreeMap<Integer, Cue> l : lists.values()) {
                for (Cue c : l.values()) {
                    c.expl[ch] = false;
                    c.levels[ch] = 0;
                    c.blockedCh[ch] = c.assertCh[ch] = c.markCh[ch] = c.iblockCh[ch] = false;
                    c.part[ch] = 0;
                    for (int q = 0; q < NP; q++) {
                        c.explP[ch * NP + q] = false;
                        c.params[ch * NP + q] = (byte) HOME[q];
                    }
                    for (int k = 0; k < 4; k++) {
                        c.chTime[ch * 4 + k] = -1;
                    }
                    for (int q = 0; q < NP + 1; q++) {
                        c.refs[ch * (NP + 1) + q] = -1;
                    }
                }
            }
        }
        message = "Deleted " + channelRange(chans);
    }

    public float curveOut(int c, float v) {
        if (c >= 1000) {
            Curve cv = curves.get(c - 1000);
            if (cv == null) {
                return v;
            }
            int n = cv.pts.length;
            float x = Math.max(0, Math.min(1, v / 100F)) * (n - 1);
            int i = Math.min(n - 2, (int) Math.floor(x + 1e-4F));
            if (cv.stepped) {
                return cv.pts[Math.min(n - 1, (int) Math.floor(x + 1e-4F))];
            }
            return cv.pts[i] + (cv.pts[i + 1] - cv.pts[i]) * (x - i);
        }
        return curve(c, v, userCurve);
    }

    /** C1: a curve of the show (numbers 1-899; the built-in ones are 901-907): output at evenly spaced inputs, 2 to 100 points,
     * interpolated or stepped. A channel or cue holds it as 1000 + its number. */
    public static final class Curve {
        public int[] pts = {0, 25, 50, 75, 100};
        public boolean stepped;
    }

    public final TreeMap<Integer, Curve> curves = new TreeMap<>();
    /** The curve the editor (Tab 21) is open on, -1 none. */
    public int curveEdit = -1;

    /** A curve number as typed (`Curve 3`, `Cue 5 Curve 905`): a curve of the show, else a built-in one (901-907, or the old
     * 0-6), as the index the desk stores. */
    public int curveRef(double typed) {
        int n = (int) typed;
        if (curves.containsKey(n)) {
            return 1000 + n;
        }
        if (n >= 901 && n <= 907) {
            return n - 901;
        }
        if (n >= 0 && n < CURVES.length) {
            return n;
        }
        throw new IllegalArgumentException("no curve " + n);
    }

    /** The name of a stored curve index: "Linear", "Curve 5". */
    public String curveName(int c) {
        return c >= 1000 ? "Curve " + (c - 1000) + (labels.containsKey("CURVE " + (c - 1000)) ? " " + labels.get("CURVE " + (c - 1000)) : "")
                : c >= 0 && c < CURVES.length ? CURVES[c] : "?";
    }

    private static final String[] CURVE_FORMS = {"linear", "square law", "inverse square", "S curve", "switch at 50%"};

    /** Partitioned Control: partition number -> its channels; the partition a cue list is attached to (0 none). */
    public final TreeMap<Integer, int[]> partitions = new TreeMap<>();
    public final TreeMap<Integer, Integer> listPart = new TreeMap<>();

    /** Whether a cue list uses the channel: a list attached to a partition stores and plays only that partition's channels. */
    public boolean partOk(int l, int ch) {
        Integer p = listPart.get(l);
        if (p == null || p == 0) {
            return true;
        }
        int[] chs = partitions.get(p);
        return chs != null && Arrays.binarySearch(chs, ch) >= 0;
    }

    /** A tap on the Partition column: the next defined partition, then none. */
    public void cyclePartition(int l) {
        int cur = listPart.getOrDefault(l, 0);
        Integer nx = cur == 0 ? partitions.isEmpty() ? null : partitions.firstKey() : partitions.higherKey(cur);
        if (nx == null) {
            listPart.remove(l);
            message = "Cue List " + l + (partitions.isEmpty() ? ": no partitions yet (channels Record Partition n)" : " has no partition");
        } else {
            listPart.put(l, nx);
            message = "Cue List " + l + " is in partition " + nx;
        }
    }

    public String partitionName(int l) {
        Integer p = listPart.get(l);
        return p == null || p == 0 ? "" : Integer.toString(p);
    }

    /** Cue List Index commands: {@code Cue n / Partition [p]}, {@code Cue n / Solo Mode}, {@code [chans] Record Partition p},
     * {@code Delete Partition p}. */
    private boolean listIndexCommand(List<String> t) {
        int pi = t.indexOf("PARTITION");
        if (t.size() >= 4 && t.get(0).equals("CUE") && t.get(2).equals("SLASH") && isNumber(t.get(1)) && (t.get(3).equals("LISTSOLO") || t.get(3).equals("PARTITION"))) {
            int l = (int) number(t, 1);
            if (!lists.containsKey(l)) {
                throw new IllegalArgumentException("no cue list " + l);
            }
            if (t.get(3).equals("LISTSOLO")) {
                if (t.size() > 4) {
                    throw new IllegalArgumentException("Cue n / Solo Mode");
                }
                toggleListProp(l, L_SOLO);
                message = "Cue List " + l + (listProp(l, L_SOLO) ? " in Solo Mode" : " out of Solo Mode");
                return true;
            }
            if (t.size() == 4) {
                listPart.remove(l);
                message = "Cue List " + l + " has no partition";
                return true;
            }
            int p = (int) number(t, 4);
            if (!partitions.containsKey(p)) {
                throw new IllegalArgumentException("no partition " + p + " (select channels, Record Partition " + p + ")");
            }
            listPart.put(l, p);
            message = "Cue List " + l + " is in partition " + p + ": " + channelRange(partitions.get(p));
            return true;
        }
        if (pi < 0) {
            return false;
        }
        if (t.get(t.size() - 2).equals("PARTITION") && isNumber(t.get(t.size() - 1)) && (t.contains("REC") || t.contains("DEL"))) {
            int p = (int) number(t, t.size() - 1);
            if (p < 1 || p > 99) {
                throw new IllegalArgumentException("partition 1-99");
            }
            if (t.contains("DEL")) {
                if (partitions.remove(p) == null) {
                    throw new IllegalArgumentException("no partition " + p);
                }
                listPart.values().removeIf(v -> v == p);
                message = "Partition " + p + " deleted";
                return true;
            }
            int[] chs = t.indexOf("REC") > 0 ? parseSelection(new ArrayList<>(t.subList(0, t.indexOf("REC")))) : selection;
            if (chs.length == 0) {
                throw new IllegalArgumentException("no channels selected");
            }
            int[] sorted = chs.clone();
            Arrays.sort(sorted);
            partitions.put(p, sorted);
            message = "Partition " + p + ": " + channelRange(sorted);
            return true;
        }
        return false;
    }

    /** F13: the delay and the part of an effect. {@code Effect n Delay t Enter} sets a delay by hand (recorded with the next cue, sub
     * or preset that holds the effect; no time removes it), {@code Cue c Effect n Delay t} / {@code Cue c Effect n Part p} /
     * {@code Sub s Effect n Delay t} change what a cue or sub holds. An effect in a part starts after the part's delay as well. */
    private boolean fxHoldCommand(List<String> t) {
        int ei = t.indexOf("EFFECT");
        if (ei < 0 || ei + 2 >= t.size() || !isNumber(t.get(ei + 1)) || !(t.get(ei + 2).equals("DELAY") || t.get(ei + 2).equals("PART"))
                || t.contains("REC") || t.contains("COPY") || t.contains("MOVE") || t.contains("LABEL") || t.contains("DEL")) {
            return false;
        }
        int n = (int) number(t, ei + 1);
        boolean delay = t.get(ei + 2).equals("DELAY");
        int vi = ei + 3;
        if (vi < t.size() && !isNumber(t.get(vi)) || t.size() > vi + 1) {
            throw new IllegalArgumentException("Effect n " + (delay ? "Delay t" : "Part p"));
        }
        boolean has = vi < t.size();
        if (!fx.effects.containsKey(n)) {
            throw new IllegalArgumentException("no effect " + n);
        }
        FxHold h;
        Cue cue = null;
        String where;
        if (ei == 0) {
            if (!delay) {
                throw new IllegalArgumentException("Cue c Effect n Part p");
            }
            int d = has ? time(t, vi) : -1;
            if (d < 0) {
                fxDelayMan.remove(n);
            } else {
                fxDelayMan.put(n, d);
            }
            message = "Effect " + n + (d < 0 ? " delay removed" : " delay " + d / 10F + " s (recorded with the next Record)");
            return true;
        }
        if (t.get(0).equals("SUB") && ei == 2) {
            int sb = subIndex(t, 1);
            h = subFxh[sb];
            where = "Sub " + (sb + 1);
            if (subFx.get(sb).stream().noneMatch(r -> r[0] == n)) {
                throw new IllegalArgumentException(where + " does not run effect " + n);
            }
        } else if (t.get(0).equals("CUE") && (ei == 2 || ei == 4 && t.get(2).equals("SLASH"))) {
            TreeMap<Integer, Cue> cs = ei == 2 ? cues : lists.get((int) number(t, 1));
            int key = cueKey(t, ei == 2 ? 1 : 3);
            cue = cs == null ? null : cs.get(key);
            if (cue == null) {
                throw new IllegalArgumentException("no cue " + cueName(key));
            }
            h = cue.fxh;
            where = "Cue " + cueName(key);
            if (cue.fxRuns.stream().noneMatch(r -> r[0] == n)) {
                throw new IllegalArgumentException(where + " does not run effect " + n + " itself");
            }
        } else {
            return false;
        }
        if (delay) {
            int d = has ? time(t, vi) : -1;
            if (d < 0) {
                h.delay.remove(n);
            } else {
                h.delay.put(n, d);
            }
            message = where + ": effect " + n + (d < 0 ? " delay removed" : " delay " + d / 10F + " s");
        } else {
            int p = has ? (int) number(t, vi) : 0;
            if (p != 0 && (cue == null || !cue.parts.containsKey(p))) {
                throw new IllegalArgumentException(where + " has no part " + p);
            }
            if (p == 0) {
                h.part.remove(n);
            } else {
                h.part.put(n, p);
            }
            message = where + ": effect " + n + (p == 0 ? " in the cue itself" : " in part " + p);
        }
        return true;
    }

    /** CP2: {@code [chans] Cue n Path p Enter} sets the color path of those channels in cue n (Path 0 takes it off again); the cue's
     * own path covers the others. */
    private boolean chanPathCommand(List<String> t) {
        int ci = t.indexOf("CUE"), pi = t.indexOf("PATH");
        if (ci <= 0 || pi != ci + 2 || pi + 2 != t.size() || !isNumber(t.get(ci + 1)) || !isNumber(t.get(pi + 1)) || t.contains("REC") || t.contains("COPY")) {
            return false;
        }
        int[] sel = parseSelection(new ArrayList<>(t.subList(0, ci)));
        int key = cueKey(t, ci + 1);
        Cue c = cues.get(key);
        if (c == null) {
            throw new IllegalArgumentException("no cue " + cueName(key));
        }
        int p = clampPath((int) number(t, pi + 1));
        for (int ch : sel) {
            if (p == 0) {
                c.chPath.remove(ch);
            } else {
                c.chPath.put(ch, p);
            }
        }
        selection = sel;
        message = "Cue " + cueName(key) + ": " + channelRange(sel) + (p == 0 ? " follow the cue's color path" : " on " + pathName(p));
        return true;
    }

    /** A signed number at t[i]: an optional Minus, then the number; returns {value, next index}. */
    private static double[] signedAt(List<String> t, int i) {
        boolean neg = i < t.size() && t.get(i).equals("MINUS");
        double v = number(t, neg ? i + 1 : i);
        return new double[] {neg ? -v : v, neg ? i + 2 : i + 1};
    }

    /**
     * Focus Points (moving lights that follow a player). {@code Focus Point n} (alone, nothing selected) makes or selects point n;
     * {@code Focus Point n Track m} links it to trackable m (a player), {@code Track} alone makes it fixed again,
     * {@code Height h} sets how far above the player's feet it looks, {@code Fixed x / y / z} puts it at a place;
     * {@code [chans] Focus Point n} points those channels at it (they start to follow); {@code Record Focus Point n} puts it where the
     * operator stands; {@code Delete Focus Point n}; {@code Label}.
     */
    private boolean focusPointCommand(List<String> t) {
        int fi = t.indexOf("FOCUSPT");
        boolean rec = t.get(0).equals("REC") || t.get(0).equals("RECONLY");
        boolean del = t.get(0).equals("DEL");
        if (!(fi == 0 || fi == 1 && (rec || del) || fi > 0 && !rec && !del && !t.contains("COPY") && !t.contains("MOVE") && !t.contains("LABEL"))) {
            return false;
        }
        if (t.contains("COPY") || t.contains("MOVE") || t.contains("LABEL")) {
            return false;
        }
        if (fi + 1 >= t.size() || !isNumber(t.get(fi + 1))) {
            throw new IllegalArgumentException("Focus Point n");
        }
        int n = (int) number(t, fi + 1);
        if (n < 1 || n > 999) {
            throw new IllegalArgumentException("focus point 1-999");
        }
        if (del) {
            if (!confirmed && deleteConfirm) {
                confirmLine = new ArrayList<>(lastLine);
                message = "Delete " + commandLineOf(t.subList(1, t.size())) + "? [Enter] to confirm";
                return true;
            }
            tracking.points.remove(n);
            fx.stop(Effects.TRACK_BASE + n, null);
            fx.effects.remove(Effects.TRACK_BASE + n);
            labels.remove("FOCUSPT " + n);
            message = "Deleted Focus Point " + n;
            return true;
        }
        if (rec) {
            if (!tracking.opKnown) {
                throw new IllegalArgumentException("the operator's place is not known (use the desk in the world, or Fixed x / y / z)");
            }
            Tracking.Point p = tracking.points.computeIfAbsent(n, k -> new Tracking.Point());
            p.track = 0;
            p.x = tracking.opX;
            p.y = tracking.opY + 1.2;
            p.z = tracking.opZ;
            fx.ensureTrack(n);
            message = "Focus Point " + n + " recorded at " + fmtNum(p.x) + " / " + fmtNum(p.y) + " / " + fmtNum(p.z);
            return true;
        }
        int sub = fi + 2;
        if (fi > 0) {
            // [chans] Focus Point n: the channels look at it
            if (sub < t.size()) {
                throw new IllegalArgumentException("unexpected " + label(t.get(sub)));
            }
            if (!tracking.points.containsKey(n)) {
                throw new IllegalArgumentException("no focus point " + n);
            }
            int[] sel = parseSelection(t.subList(0, fi));
            fx.ensureTrack(n);
            fx.start(Effects.TRACK_BASE + n, sel);
            selection = sel;
            tracking.cur = n;
            message = "Focus Point " + n + " on " + channelRange(sel);
            return true;
        }
        if (sub >= t.size() && selection.length > 0 && tracking.points.containsKey(n)) {
            // Focus Point n with channels already selected: they look at it
            fx.ensureTrack(n);
            fx.start(Effects.TRACK_BASE + n, selection);
            tracking.cur = n;
            message = "Focus Point " + n + " on " + channelRange(selection);
            return true;
        }
        boolean fresh = !tracking.points.containsKey(n);
        Tracking.Point p = tracking.points.computeIfAbsent(n, k -> new Tracking.Point());
        fx.ensureTrack(n);
        tracking.cur = n;
        int i = sub;
        while (i < t.size()) {
            switch (t.get(i)) {
                case "TRACKK" -> {
                    if (i + 1 < t.size() && isNumber(t.get(i + 1))) {
                        int m = (int) number(t, i + 1);
                        if (!tracking.trackables.containsKey(m)) {
                            throw new IllegalArgumentException("no trackable " + m + " (Trackables list: players who have been online)");
                        }
                        p.track = m;
                        i += 2;
                    } else {
                        p.track = 0;
                        i++;
                    }
                }
                case "HEIGHTK" -> {
                    p.height = Math.max(-10, Math.min(10, number(t, i + 1)));
                    i += 2;
                }
                case "FIXEDK" -> {
                    p.track = 0;
                    if (i + 1 < t.size() && !t.get(i + 1).equals("SLASH") && (isNumber(t.get(i + 1)) || t.get(i + 1).equals("MINUS"))) {
                        double[] x = signedAt(t, i + 1);
                        double[] y = signedAt(t, t.get((int) x[1]).equals("SLASH") ? (int) x[1] + 1 : (int) x[1]);
                        double[] z = signedAt(t, t.get((int) y[1]).equals("SLASH") ? (int) y[1] + 1 : (int) y[1]);
                        p.x = x[0];
                        p.y = y[0];
                        p.z = z[0];
                        i = (int) z[1];
                    } else {
                        i++;
                    }
                }
                default -> throw new IllegalArgumentException("unexpected " + label(t.get(i)));
            }
        }
        message = "Focus Point " + n + (fresh ? " created" : "") + ": " + tracking.describe(n);
        displays.openAuto(1, Displays.FOCUSPTS);
        return true;
    }

    /** Commands of the curve editor (C1): Draw p At v, Form n, Points n, Stepped, Interpolated; Done leaves. */
    private boolean curveEditCommand(List<String> t) {
        Curve cv = curves.get(curveEdit);
        if (cv == null) {
            curveEdit = -1;
            return false;
        }
        switch (t.get(0)) {
            case "DRAW" -> {
                int p = (int) number(t, 1);
                if (p < 1 || p > cv.pts.length || t.size() < 4 || !t.get(2).equals("AT")) {
                    throw new IllegalArgumentException("Draw 1-" + cv.pts.length + " At 0-100");
                }
                cv.pts[p - 1] = (int) Math.max(0, Math.min(100, number(t, 3)));
                message = "Curve " + curveEdit + " point " + p + " = " + cv.pts[p - 1];
            }
            case "FORM" -> {
                int f = (int) number(t, 1);
                if (f < 0 || f >= CURVE_FORMS.length) {
                    throw new IllegalArgumentException("form 0-" + (CURVE_FORMS.length - 1) + " (" + String.join(", ", CURVE_FORMS) + ")");
                }
                for (int i = 0; i < cv.pts.length; i++) {
                    float x = (float) i / (cv.pts.length - 1);
                    cv.pts[i] = Math.round(100 * switch (f) {
                        case 1 -> x * x;
                        case 2 -> (float) Math.sqrt(x);
                        case 3 -> x * x * (3 - 2 * x);
                        case 4 -> x >= 0.5F ? 1 : 0;
                        default -> x;
                    });
                }
                message = "Curve " + curveEdit + ": " + CURVE_FORMS[f];
            }
            case "CURPOINTS" -> {
                int n = (int) number(t, 1);
                if (n < 2 || n > 100) {
                    throw new IllegalArgumentException("2-100 points");
                }
                int[] np = new int[n];
                for (int i = 0; i < n; i++) {
                    np[i] = Math.round(curveAt(cv, (float) i / (n - 1)));
                }
                cv.pts = np;
                message = "Curve " + curveEdit + ": " + n + " points";
            }
            case "CURSTEP", "CURINTERP" -> {
                cv.stepped = t.get(0).equals("CURSTEP");
                message = "Curve " + curveEdit + (cv.stepped ? " stepped" : " interpolated");
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static float curveAt(Curve cv, float x) {
        int n = cv.pts.length;
        float p = x * (n - 1);
        int i = Math.min(n - 2, (int) Math.floor(p));
        return cv.pts[i] + (cv.pts[i + 1] - cv.pts[i]) * (p - i);
    }

    public static float curve(int c, float v, int[] user) {
        float t = v / 100F;
        return 100F * switch (c) {
            case 1 -> t * t;
            case 2 -> (float) Math.sqrt(t);
            case 3 -> 0.1F + 0.9F * t;
            case 4 -> (float) Math.sin(t * Math.PI / 2);
            case 5 -> t >= 0.5F ? 1 : 0;
            case 6 -> {
                float x = Math.max(0, Math.min(1, t)) * 4;
                int i = Math.min(3, (int) x);
                yield (user[i] + (user[i + 1] - user[i]) * (x - i)) / 100F;
            }
            default -> t;
        };
    }

    /** Direct Selects: what each of the three banks shows (index in {@link #DS_TYPES}). */
    public static final String[] DS_TYPES = {"Groups", "Color Palettes", "Presets", "Intensity Palettes", "Focus Palettes", "Beam Palettes",
        "Channels", "Macros", "Effects", "Submasters", "Snapshots", "Magic Sheets", "Custom"};
    /** U3: the buttons of a Custom bank: any object, put on by {@code <target> Record <button>} (a command word list: "Group 5", "Cue 3 ...").*/
    public final TreeMap<Integer, String> customDs = new TreeMap<>();
    public final int[] dsBanks = {0, 1, 2};
    /** The bank whose type chooser (Eos's row of coloured category buttons) is open, -1 none. */
    public int dsChoose = -1;
    /** Monitor 2's CIA (Eos lower band): the encoders (true, after a category is picked) or the Browser; the Browser's scroll. */
    public boolean ciaEnc;
    public int ciaScroll;
    /** The chooser's buttons in Eos's order (indices into {@link #DS_TYPES}) and their Eos colours. */
    public static final int[] DS_CHOOSER = {6, 0, 3, 4, 1, 5, 2, 7, 8, 10, 11, 9, 12};
    public static final int[] DS_CHOOSER_RGB = {0x13202E, 0x364757, 0x6E2A15, 0x003824, 0x31313D, 0x0E1A4A, 0x0A3742, 0x403837, 0x36154A,
        0x621111, 0x570D28, 0x004A26, 0x000000};

    /** The buttons of a Direct Selects bank: label and the keys a tap sends. */
    public List<String[]> dsItems(int bank) {
        List<String[]> l = new ArrayList<>();
        switch (dsBanks[bank]) {
            case 0 -> groups.keySet().forEach(n -> l.add(new String[] {"Group " + tname(n) + (groupIcon(n).isEmpty() ? "" : " [" + groupIcon(n) + "]") + lbl("GROUP " + n), "GROUP " + tname(n) + " ENTER"}));
            case 1, 2, 3, 4, 5 -> {
                String k = new String[] {"", "CP", "PRESET", "IP", "FP", "BP"}[dsBanks[bank]];
                palettes.get(k).keySet().forEach(n -> l.add(new String[] {label(k) + " " + tname(n) + lbl(k + " " + n), k + " " + tname(n) + " ENTER"}));
            }
            case 6 -> {
                for (int ch = 0; ch < CHANNELS; ch++) {
                    l.add(new String[] {"Chan " + (ch + 1), "CHAN " + (ch + 1) + " ENTER"});
                }
            }
            case 7 -> macros.keySet().forEach(n -> l.add(new String[] {"Macro " + n + lbl("MACRO " + n), "MACRO " + n + " ENTER"}));
            case 8 -> fx.effects.forEach((n, f) -> { if (!Effects.isTrack(n)) { l.add(new String[] {"Effect " + n + (f.label.isEmpty() ? "" : " " + f.label), "EFFECT " + n + " ENTER"}); } });
            case 10 -> snapshots.keySet().forEach(n -> l.add(new String[] {"Snapshot " + n + lbl("SNAPSHOT " + n), "SNAPSHOT " + n + " ENTER"}));
            case 11 -> msNumbers().forEach(n -> l.add(new String[] {"Magic Sheet " + n + lbl("MSHEET " + n), "MSHEET " + n + " ENTER"}));
            case 12 -> {
                // U3 Custom: any command put on a button; one empty button ends the row
                int last = customDs.isEmpty() ? 0 : customDs.lastKey();
                l.addAll(dsCustomItems(Math.min(60, last + 1)));
            }
            default -> {
                for (int s = 0; s < SUBS; s++) {
                    l.add(new String[] {"Sub " + (s + 1) + lbl("SUB " + (s + 1)), "SUBSEL " + s});
                }
            }
        }
        return l;
    }

    /** A direct select's state, as Eos shows it: 1 active (gold: the group is the selection, the palette applies to the
     * selected channels, the channel is selected, the sub is up), -1 not applicable (grey: the palette holds nothing for the
     * selected channels), 0 otherwise. */
    public int dsState(int bank, int i) {
        List<String[]> items = dsItems(bank);
        return i >= items.size() ? 0 : dsStateKey(items.get(i)[1]);
    }

    /** The page each bank is on (a page is as many buttons as the Direct Selects display has room for). */
    public final int[] dsPage = new int[3];

    /** Whether the target of a button (its keys) is on the command line, as Eos outlines it in gold. */
    public boolean dsOnLine(String key) {
        List<String> w = new ArrayList<>(List.of(key.split(" ")));
        if (!w.isEmpty() && w.get(w.size() - 1).equals("ENTER")) {
            w.remove(w.size() - 1);
        }
        int n = w.size(), t = tokens.size();
        return n > 0 && t >= n && tokens.subList(t - n, t).equals(w);
    }

    public int dsStateKey(String key) {
        String[] k = key.split(" ");
        switch (k[0]) {
            case "GROUP" -> {
                int[] g = groups.get(tkey(Double.parseDouble(k[1])));
                if (g == null || selection.length == 0) {
                    return 0;
                }
                int[] a = g.clone(), b = selection.clone();
                Arrays.sort(a);
                Arrays.sort(b);
                return Arrays.equals(a, b) ? 1 : 0;
            }
            case "CHAN" -> {
                int ch = Integer.parseInt(k[1]) - 1;
                return contains(selection, ch) ? 1 : 0;
            }
            case "SUBSEL" -> {
                return subEff(Integer.parseInt(k[1])) > 0 ? 1 : 0;
            }
            case "MSHEET" -> {
                return Integer.parseInt(k[1]) == msCur ? 1 : 0;
            }
            case "IP", "FP", "CP", "BP", "PRESET" -> {
                if (selection.length == 0) {
                    return 0;
                }
                int kind = palKind(k[0]), n = tkey(Double.parseDouble(k[1]));
                int[] pv = palettes.get(k[0]).get(n);
                boolean any = false, applied = true;
                for (int ch : selection) {
                    for (int q : PAL_PARAMS[kind]) {
                        if (pv != null && pv[palSlot(ch, q)] >= 0) {
                            any = true;
                            applied &= progRef[ch][q == INT ? 0 : 1 + q] == refOf(kind, n);
                        }
                    }
                }
                return !any ? -1 : applied ? 1 : 0;
            }
            default -> {
                return 0;
            }
        }
    }

    private String lbl(String key) {
        String v = labels.getOrDefault(key, "");
        return v.isEmpty() ? "" : " " + v;
    }

    /** A tap on a Direct Selects button. */
    private int dsLastCh = -1;
    private long dsLastAt;

    /** The next tap is never taken as the second half of a double tap. */
    public void forgetTap() {
        dsLastCh = -1;
    }

    /** A channel tap (direct select, Live tile or table row), as on Eos: additive ({Ch 6} adds 6, like [+] 6 [Enter]); a selected channel is taken out;
     * a double press selects only that channel. */
    public void directChannel(int ch) {
        long now = System.currentTimeMillis();
        boolean dbl = ch == dsLastCh && now - dsLastAt < 500;
        dsLastCh = ch;
        dsLastAt = now;
        rememberSelection(selection);
        if (dbl) {
            selection = new int[] {ch};
            dsLastCh = -1;
        } else {
            List<Integer> l = new ArrayList<>();
            for (int c : selection) {
                l.add(c);
            }
            if (l.contains(ch)) {
                l.remove(Integer.valueOf(ch));
            } else {
                l.add(ch);
            }
            // the first press after a single double-pressed channel undoes the add the double press made
            selection = l.stream().mapToInt(Integer::intValue).toArray();
        }
        tokens.clear();
        if (selection.length > 0) {
            tokens.addAll(selectionTokens(selection));
        }
        message = (dbl ? "Only chan " : contains(selection, ch) ? "Added chan " : "Removed chan ") + (ch + 1) + " (" + selection.length + " ch)";
    }

    /** Magic Sheet objects (Eos): cell -> object key ("GROUP 5", "CP 3", "PRESET 2", "MACRO 1", "CUE 4", "SUB 2", "EFFECT 1",
     * "TEXT words"); channels sit on the sheet by {@link #sheetCell}. {@code msPick} is the object picked up in edit mode (-1 none). */
    public final TreeMap<Integer, String> msObj = new TreeMap<>();
    public int msPick = -1;
    static final java.util.Set<String> MS_KINDS = java.util.Set.of("GROUP", "CP", "IP", "FP", "BP", "PRESET", "MACRO", "CUE", "SUB", "EFFECT",
            "SNAPSHOT", "MSHEET", "FADER");

    /** K1: a Magic Sheet's own data (the current sheet lives in {@link #sheetCell}, {@link #msObj} and {@link #msStyle}). */
    public static final class MSheet {
        public final int[] cell = new int[CHANNELS];
        public final TreeMap<Integer, String> obj = new TreeMap<>();
        public final TreeMap<Integer, int[]> style = new TreeMap<>();

        public MSheet() {
            Arrays.fill(cell, -1);
        }
    }

    /** The sheets other than the current one, by number. */
    public final TreeMap<Integer, MSheet> msSheets = new TreeMap<>();
    /** The number of the current sheet (Magic Sheet n). */
    public int msCur = 1;
    /** K2: an object's look by its cell: {width, height (cells), shape, font, colour}. */
    public final TreeMap<Integer, int[]> msStyle = new TreeMap<>();
    public static final String[] MS_SHAPES = {"Rectangle", "Tab", "Inset"};
    public static final int[] MS_COLORS = {0, 0xFF5050, 0xFF9030, 0xE8D040, 0x40C060, 0x40C8D0, 0x4080FF, 0xD060D0, 0xE0E0E0};

    private static CompoundTag styleTag(TreeMap<Integer, int[]> m) {
        CompoundTag t = new CompoundTag();
        m.forEach((k, v) -> t.putIntArray(Integer.toString(k), v));
        return t;
    }

    private static void readStyle(CompoundTag t, TreeMap<Integer, int[]> m) {
        for (String k : t.getAllKeys()) {
            int[] v = t.getIntArray(k);
            if (v.length == 5) {
                m.put(Integer.parseInt(k), v);
            }
        }
    }

    /** The numbers of all sheets, the current one included. */
    public java.util.Set<Integer> msNumbers() {
        java.util.Set<Integer> s = new java.util.TreeSet<>(msSheets.keySet());
        s.add(msCur);
        return s;
    }

    /** Opens sheet n (it is made empty if it is new): the current sheet's data is put away, the other one's comes in. */
    public void msSwitch(int n) {
        if (n < 1 || n > 99) {
            throw new IllegalArgumentException("Magic Sheet 1 - 99");
        }
        if (n == msCur) {
            return;
        }
        MSheet old = new MSheet();
        System.arraycopy(sheetCell, 0, old.cell, 0, CHANNELS);
        old.obj.putAll(msObj);
        msStyle.forEach((k, v) -> old.style.put(k, v.clone()));
        msSheets.put(msCur, old);
        MSheet next = msSheets.remove(n);
        if (next == null) {
            next = new MSheet();
        }
        System.arraycopy(next.cell, 0, sheetCell, 0, CHANNELS);
        msObj.clear();
        msObj.putAll(next.obj);
        msStyle.clear();
        msStyle.putAll(next.style);
        msCur = n;
        msPick = -1;
        displays.scroll[displays.focus] = 0;
    }

    /** Removes sheet n (the last one is only emptied). */
    private void msDelete(int n) {
        if (!msNumbers().contains(n)) {
            throw new IllegalArgumentException("no Magic Sheet " + n);
        }
        labels.remove("MSHEET " + n);
        if (n == msCur) {
            Integer other = msSheets.isEmpty() ? null : msSheets.firstKey();
            if (other == null) {
                Arrays.fill(sheetCell, -1);
                msObj.clear();
                msStyle.clear();
                return;
            }
            msCur = -1;
            MSheet next = msSheets.remove(other);
            System.arraycopy(next.cell, 0, sheetCell, 0, CHANNELS);
            msObj.clear();
            msObj.putAll(next.obj);
            msStyle.clear();
            msStyle.putAll(next.style);
            msCur = other;
        } else {
            msSheets.remove(n);
        }
    }

    /** The cell an object covers: the cells its size takes in (anchor, width, height). */
    boolean msFree(int cell, int w, int h, int ignore) {
        if (cell < 0 || cell % DeskLayout.SHEET_COLS + w > DeskLayout.SHEET_COLS || cell + (h - 1) * DeskLayout.SHEET_COLS >= DeskLayout.SHEET_CELLS) {
            return false;
        }
        for (int dy = 0; dy < h; dy++) {
            for (int dx = 0; dx < w; dx++) {
                int c = cell + dx + dy * DeskLayout.SHEET_COLS;
                if (inCell(sheetCell, c) >= 0 || msAnchorOf(c, ignore) >= 0) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The anchor cell of the object that covers a cell (not {@code ignore}'s), -1 none. */
    public int msAnchorOf(int cell, int ignore) {
        for (var en : msObj.entrySet()) {
            int a = en.getKey();
            if (a == ignore || isDeco(en.getValue())) {
                continue; // lines and boxes lie behind the objects: they never block a cell
            }
            int[] st = msStyle.get(a);
            int w = st == null ? 1 : st[0], h = st == null ? 1 : st[1];
            int dx = cell % DeskLayout.SHEET_COLS - a % DeskLayout.SHEET_COLS, dy = cell / DeskLayout.SHEET_COLS - a / DeskLayout.SHEET_COLS;
            if (dx >= 0 && dx < w && dy >= 0 && dy < h) {
                return a;
            }
        }
        return -1;
    }

    /** A line or a box: drawn behind the other objects of the sheet, not tapped in Live. */
    public static boolean isDeco(String obj) {
        return obj.startsWith("LINE ") || obj.startsWith("BOX ");
    }

    /** The anchor of the line or box that covers a cell (the last one drawn), -1 none. */
    public int msDecoAt(int cell) {
        int hit = -1;
        for (var en : msObj.entrySet()) {
            if (!isDeco(en.getValue())) {
                continue;
            }
            int a = en.getKey();
            int[] st = msStyle.get(a);
            int w = st == null ? 1 : st[0], h = st == null ? 1 : st[1];
            int dx = cell % DeskLayout.SHEET_COLS - a % DeskLayout.SHEET_COLS, dy = cell / DeskLayout.SHEET_COLS - a / DeskLayout.SHEET_COLS;
            if (dx >= 0 && dx < w && dy >= 0 && dy < h) {
                hit = a;
            }
        }
        return hit;
    }

    private int[] msStyleOf(int cell) {
        return msStyle.computeIfAbsent(cell, c -> new int[] {1, 1, 0, 2, 0});
    }

    /** K1-K3 commands: {@code Magic Sheet n Enter}, {@code Delete Magic Sheet n}, the object looks (Obj Size w / h, Shape, Font, Color
     * of the picked-up object), Quick Layout, Quick Target and the placing words (Button, Softkey, Command, Fader, Pixel Map). */
    private boolean msCommand(List<String> t) {
        if (t.isEmpty()) {
            return false;
        }
        String w = t.get(0);
        if (w.equals("MSHEET") && t.size() >= 2 && isNumber(t.get(1))) {
            int n = (int) number(t, 1);
            if (t.size() == 2) {
                boolean fresh = !msNumbers().contains(n);
                msSwitch(n);
                int m = displays.focus;
                if (!displays.showing(Displays.SHEET)) {
                    displays.open(m, Displays.SHEET);
                }
                message = "Magic Sheet " + n + (fresh ? " (new)" : "") + lbl("MSHEET " + n);
                return true;
            }
            return false;
        }
        if ((w.equals("DEL") || w.equals("DELETE")) && t.size() == 3 && t.get(1).equals("MSHEET") && isNumber(t.get(2))) {
            int n = (int) number(t, 2);
            if (!msNumbers().contains(n)) {
                throw new IllegalArgumentException("no Magic Sheet " + n);
            }
            if (!confirmed && deleteConfirm) {
                confirmLine = new ArrayList<>(lastLine);
                message = "Delete Magic Sheet " + n + "? [Enter] to confirm";
                return true;
            }
            msDelete(n);
            message = "Deleted Magic Sheet " + n;
            return true;
        }
        if (w.equals("MSSIZE") || w.equals("MSSHAPE") || w.equals("MSFONT") || w.equals("MSCOLOR")) {
            if (!layoutEdit || !displays.showing(Displays.SHEET)) {
                throw new IllegalArgumentException("object looks are set in the Magic Sheet editor (tap the title for edit mode)");
            }
            if (msPick < 0 || !msObj.containsKey(msPick)) {
                throw new IllegalArgumentException("tap an object to pick it up first");
            }
            int[] st = msStyleOf(msPick);
            List<String> v = t.subList(1, t.size());
            if (w.equals("MSSIZE")) {
                int sl = v.indexOf("SLASH");
                if (sl <= 0 || sl + 1 >= v.size()) {
                    throw new IllegalArgumentException("Obj Size w / h");
                }
                int ww = (int) number(v.subList(0, sl), 0), hh = (int) number(v.subList(sl + 1, v.size()), 0);
                boolean fits = isDeco(msObj.get(msPick)) ? msPick % DeskLayout.SHEET_COLS + ww <= DeskLayout.SHEET_COLS && msPick + (hh - 1) * DeskLayout.SHEET_COLS < DeskLayout.SHEET_CELLS
                        : msFree(msPick, ww, hh, msPick); // a line or a box lies behind the objects: it only has to stay on the sheet
                if (ww < 1 || ww > 6 || hh < 1 || hh > 6 || !fits) {
                    throw new IllegalArgumentException("no room for " + ww + " / " + hh + " there");
                }
                st[0] = ww;
                st[1] = hh;
                message = msName(msObj.get(msPick)) + ": size " + ww + " x " + hh;
            } else {
                int x = (int) number(v, 0);
                if (w.equals("MSSHAPE")) {
                    if (x < 0 || x >= MS_SHAPES.length) {
                        throw new IllegalArgumentException("shape 0 - " + (MS_SHAPES.length - 1));
                    }
                    st[2] = x;
                    message = msName(msObj.get(msPick)) + ": " + MS_SHAPES[x];
                } else if (w.equals("MSFONT")) {
                    if (x < 1 || x > 3) {
                        throw new IllegalArgumentException("font 1 - 3");
                    }
                    st[3] = x;
                    message = msName(msObj.get(msPick)) + ": font " + x;
                } else {
                    if (x < 0 || x >= MS_COLORS.length) {
                        throw new IllegalArgumentException("color 0 - " + (MS_COLORS.length - 1));
                    }
                    st[4] = x;
                    message = msName(msObj.get(msPick)) + ": color " + x;
                }
            }
            return true;
        }
        if (w.equals("MSARRAY") || w.equals("MSALIGN")) {
            if (!layoutEdit || !displays.showing(Displays.SHEET)) {
                throw new IllegalArgumentException("Array and Align work in the Magic Sheet editor (tap the title for edit mode)");
            }
            if (msPick < 0 || !msObj.containsKey(msPick)) {
                throw new IllegalArgumentException("tap an object to pick it up first");
            }
            int cols = DeskLayout.SHEET_COLS;
            if (w.equals("MSALIGN")) {
                int how = t.size() == 2 && isNumber(t.get(1)) ? (int) number(t, 1) : 0;
                if (how < 1 || how > 2) {
                    throw new IllegalArgumentException("Align 1 (row) or Align 2 (column)");
                }
                int first = msObj.firstKey();
                if (first == msPick) {
                    throw new IllegalArgumentException("it is the first object: nothing to align to");
                }
                int to = how == 1 ? first / cols * cols + msPick % cols : msPick / cols * cols + first % cols;
                int[] st = msStyle.get(msPick);
                if (!msFree(to, st == null ? 1 : st[0], st == null ? 1 : st[1], msPick) || msObj.containsKey(to)) {
                    throw new IllegalArgumentException("no room there");
                }
                msObj.put(to, msObj.remove(msPick));
                g5b.sheet.moved(msPick, to);
                if (st != null) {
                    msStyle.put(to, msStyle.remove(msPick));
                }
                message = "Aligned to the " + (how == 1 ? "row" : "column") + " of the first object";
                msPick = to;
                return true;
            }
            int nx = t.size() >= 2 && isNumber(t.get(1)) ? (int) number(t, 1) : 0, ny = 1;
            int sl = t.indexOf("SLASH");
            if (sl > 0 && sl + 1 < t.size() && isNumber(t.get(sl + 1))) {
                ny = (int) number(t, sl + 1);
            }
            if (nx < 1 || nx > 15 || ny < 1 || ny > 15) {
                throw new IllegalArgumentException("Array 4 or Array 4 / 3");
            }
            int[] st = msStyle.get(msPick);
            int sw = st == null ? 1 : st[0], sh = st == null ? 1 : st[1], made = 0;
            String obj = msObj.get(msPick);
            for (int j = 0; j < ny; j++) {
                for (int i = 0; i < nx; i++) {
                    if (i == 0 && j == 0) {
                        continue;
                    }
                    int c = msPick + i * sw + j * sh * cols;
                    if (c / cols == (msPick + j * sh * cols) / cols && c % cols >= msPick % cols && !msObj.containsKey(c) && msFree(c, sw, sh, -1)) {
                        msObj.put(c, obj);
                        if (st != null) {
                            msStyle.put(c, st.clone());
                        }
                        made++;
                    }
                }
            }
            message = "Array: " + made + " cop" + (made == 1 ? "y" : "ies") + " of " + msName(obj);
            return true;
        }
        if (w.equals("QLAYOUT") && t.size() == 1) {
            if (!layoutEdit || !displays.showing(Displays.SHEET)) {
                throw new IllegalArgumentException("Quick Layout works in the Magic Sheet editor");
            }
            List<String> objs = new ArrayList<>();
            groups.keySet().forEach(n -> objs.add("GROUP " + tname(n)));
            for (String k : new String[] {"IP", "FP", "CP", "BP", "PRESET"}) {
                palettes.get(k).keySet().forEach(n -> objs.add(k + " " + tname(n)));
            }
            macros.keySet().forEach(n -> objs.add("MACRO " + n));
            snapshots.keySet().forEach(n -> objs.add("SNAPSHOT " + n));
            for (int s = 0; s < SUBS; s++) {
                if (hasSubContent(s)) {
                    objs.add("SUB " + (s + 1));
                }
            }
            int placed = 0, cell = 0;
            for (String o : objs) {
                if (msObj.containsValue(o)) {
                    continue;
                }
                while (cell < DeskLayout.SHEET_CELLS && !msFree(cell, 1, 1, -1)) {
                    cell++;
                }
                if (cell >= DeskLayout.SHEET_CELLS) {
                    break;
                }
                msObj.put(cell++, o);
                placed++;
            }
            message = "Quick Layout: " + placed + " objects placed";
            return true;
        }
        return false;
    }

    private boolean hasSubContent(int s) {
        for (int ch = 0; ch < CHANNELS; ch++) {
            if (subContent[s][ch] != 0) {
                return true;
            }
        }
        return false;
    }

    /** A Magic Sheet cell tapped in edit mode: the command line names an object to place (Group 5, CP 3, Macro 1, Cue 4 ...),
     * Label starts a text object, Delete removes the object there; else an object there is picked up, a picked one is put down,
     * and the selected channel moves there. */
    public void msEdit(int cell) {
        int cover = msAnchorOf(cell, -1);
        if (cover >= 0) {
            cell = cover; // a tap anywhere on a big object is a tap on the object
        } else if ((tokens.isEmpty() || tokens.equals(List.of("DELETE")) || tokens.equals(List.of("DEL"))) && msPick < 0 && selection.length == 0 && msDecoAt(cell) >= 0) {
            cell = msDecoAt(cell); // a line or a box is picked up by any of its cells
        }
        String obj = msObj.get(cell);
        List<String> t = new ArrayList<>(tokens);
        if (t.size() == 1 && (t.get(0).equals("DELETE") || t.get(0).equals("DEL"))) {
            tokens.clear();
            message = obj == null ? "Nothing to delete there" : "Deleted " + msName(obj);
            msObj.remove(cell);
            msStyle.remove(cell);
            g5b.sheet.forget(cell);
            return;
        }
        if (t.size() == 1 && t.get(0).equals("LABEL")) {
            tokens.clear();
            labelTarget = "MSTEXT " + cell;
            labelBuf = obj != null && obj.startsWith("TEXT ") ? obj.substring(5) : "";
            message = "Type the text, Enter";
            return;
        }
        if (t.size() == 1 && t.get(0).equals("MSCMD")) {
            tokens.clear();
            labelTarget = "MSCMD " + cell;
            labelBuf = obj != null && obj.startsWith("CMD ") ? obj.substring(4) : "";
            message = "Type the command (words of the keys), Enter";
            return;
        }
        if (t.size() >= 3 && t.get(0).equals("QTARGET") && MS_KINDS.contains(t.get(1))) {
            // Quick Target Group 1 Thru 5, then a cell: the targets go in a row from there
            int th = t.indexOf("THRU");
            int a0 = (int) number(t, 2), a1 = th > 0 ? (int) number(t, th + 1) : a0;
            if (th > 0 && th < 3 || a1 < a0 || a1 - a0 > 60) {
                throw new IllegalArgumentException("Quick Target Group 1 Thru 5");
            }
            tokens.clear();
            int c = cell, n = 0;
            for (int i = a0; i <= a1; i++) {
                while (c < DeskLayout.SHEET_CELLS && !msFree(c, 1, 1, -1)) {
                    c++;
                }
                if (c >= DeskLayout.SHEET_CELLS) {
                    break;
                }
                msObj.put(c++, t.get(1) + " " + i);
                n++;
            }
            message = "Quick Target: " + n + " objects placed";
            return;
        }
        String placed = null;
        if (t.size() == 1 && (t.get(0).equals("MSLINE") || t.get(0).equals("MSBOX"))) {
            // a line (three cells long) or a box (two by two) behind the other objects; one cell if the sheet ends there
            boolean line = t.get(0).equals("MSLINE");
            int w = line ? 3 : 2, h = line ? 1 : 2;
            if (cell % DeskLayout.SHEET_COLS + w > DeskLayout.SHEET_COLS || cell + (h - 1) * DeskLayout.SHEET_COLS >= DeskLayout.SHEET_CELLS) {
                w = h = 1;
            }
            tokens.clear();
            msObj.put(cell, line ? "LINE 1" : "BOX 1");
            msStyle.put(cell, new int[] {w, h, 0, 2, 0});
            message = (line ? "Line" : "Box") + " placed: Obj Size changes it";
            return;
        }
        if (t.size() == 2 && t.get(0).equals("MSBTN")) {
            placed = "KEY " + t.get(1);
        } else if (t.size() == 2 && t.get(0).equals("MSSOFT") && isNumber(t.get(1)) && number(t, 1) >= 1 && number(t, 1) <= 6) {
            placed = "SOFT " + (int) number(t, 1);
        } else if (t.size() == 2 && t.get(0).equals("PIXMAPK") && isNumber(t.get(1))) {
            placed = "PIXMAP " + (int) number(t, 1);
        } else if (t.size() >= 2 && MS_KINDS.contains(t.get(0))) {
            StringBuilder n = new StringBuilder();
            for (int i = 1; i < t.size(); i++) {
                n.append(t.get(i));
            }
            placed = t.get(0) + " " + n;
        } else if (t.size() >= 2 && t.get(0).equals("MSFADER")) {
            StringBuilder n = new StringBuilder();
            for (int i = 1; i < t.size(); i++) {
                n.append(t.get(i));
            }
            placed = "FADER " + n;
        }
        if (placed != null) {
            int[] st = msStyle.get(cell);
            if (inCell(sheetCell, cell) >= 0 || !msFree(cell, st == null ? 1 : st[0], st == null ? 1 : st[1], cell)) {
                message = "Error: " + (inCell(sheetCell, cell) >= 0 ? "a channel is in that cell" : "no room there");
                return;
            }
            tokens.clear();
            msObj.put(cell, placed);
            message = "Placed " + msName(placed);
            return;
        }
        if (msPick >= 0) {
            int[] st = msStyle.get(msPick);
            if (msPick == cell) {
                msPick = -1;
                message = "Put down";
                return;
            }
            if (obj != null || !msFree(cell, st == null ? 1 : st[0], st == null ? 1 : st[1], msPick)) {
                message = "Error: that cell is taken";
                return;
            }
            msObj.put(cell, msObj.remove(msPick));
            if (st != null) {
                msStyle.put(cell, msStyle.remove(msPick));
            }
            g5b.sheet.moved(msPick, cell);
            message = "Moved " + msName(msObj.get(cell));
            msPick = -1;
            return;
        }
        if (obj != null) {
            msPick = cell;
            message = "Picked up " + msName(obj) + ": tap an empty cell, or set Obj Size / Shape / Font / Color";
            return;
        }
        if (selection.length > 0) {
            moveToCell(sheetCell, cell);
            return;
        }
        message = "Type an object (Group 5, CP 3, Macro 1, Cue 4, Snapshot 2, Magic Sheet 3 ...) or Label, then tap a cell";
    }

    /** A Magic Sheet object tapped in Live: it acts like its key (select the group, apply the palette, run the macro,
     * Go To Cue, bump the sub, run the effect). */
    public void msTap(int cell) {
        String obj = msObj.get(cell);
        if (obj == null || obj.startsWith("TEXT ") || isDeco(obj)) {
            return;
        }
        String[] k = obj.split(" ", 2);
        switch (k[0]) {
            case "SUB" -> {
                int s = Integer.parseInt(k[1]) - 1;
                if (s >= 0 && s < SUBS) {
                    bump(s);
                    message = "Sub " + k[1] + (subBump[s] ? " bump on" : " bump off");
                }
                return;
            }
            case "MSHEET" -> {
                msSwitch(Integer.parseInt(k[1]));
                message = "Magic Sheet " + k[1] + lbl("MSHEET " + k[1]);
                return;
            }
            case "PIXMAP" -> {
                displays.open(displays.focus, Displays.PIXPREVIEW);
                message = "Pixel Preview";
                return;
            }
            case "FADER" -> {
                int f = Integer.parseInt(k[1]) - 1;
                if (f >= 0 && f < FADER_SLOTS && faderMap[f] >= 0 && faderMap[f] < SUBS) {
                    bump(faderMap[f]);
                    message = "Fader " + k[1] + " bump";
                } else {
                    message = "Fader " + k[1] + " has no sub on it";
                }
                return;
            }
            case "KEY" -> {
                tokens.clear();
                key(k[1]);
                return;
            }
            case "SOFT" -> {
                String[][] pg = DeskLayout.pages(this);
                int i = Integer.parseInt(k[1]) - 1;
                String[] page = pg[Math.min(softPage, pg.length - 1)];
                if (i < page.length) {
                    key(page[i]);
                } else {
                    message = "No softkey " + k[1];
                }
                return;
            }
            case "CMD" -> {
                tokens.clear();
                for (String wd : k[1].trim().split("\\s+")) {
                    if (wd.isEmpty()) {
                        continue;
                    }
                    String u = wd.equals("@") ? "AT" : wd.toUpperCase();
                    if (isNumber(u)) {
                        for (char c : u.toCharArray()) {
                            key(String.valueOf(c));
                        }
                    } else {
                        key(u);
                    }
                }
                return;
            }
            case "CUE" -> {
                tokens.clear();
                key("GOTOCUE");
            }
            default -> {
                tokens.clear();
                key(k[0]);
            }
        }
        for (char c : k[1].toCharArray()) {
            key(String.valueOf(c));
        }
        key("ENTER");
    }

    /** A Magic Sheet object's text: its target and label. */
    public String msName(String obj) {
        if (obj.startsWith("TEXT ")) {
            return obj.substring(5);
        }
        if (isDeco(obj)) {
            return obj.startsWith("LINE ") ? "Line" : "Box";
        }
        if (obj.startsWith("CMD ")) {
            return "Cmd " + obj.substring(4);
        }
        if (obj.startsWith("KEY ")) {
            return "Key " + label(obj.substring(4));
        }
        if (obj.startsWith("SOFT ")) {
            return "Softkey " + obj.substring(5);
        }
        String[] k = obj.split(" ");
        String l = k[0].equals("EFFECT") && fx.effects.containsKey(parseIntOr(k[1])) ? fx.effects.get(parseIntOr(k[1])).label
                : k[0].equals("PIXMAP") || k[0].equals("FADER") ? "" : labels.getOrDefault(labelKeyOf(obj), "");
        String kind = switch (k[0]) {
            case "IP", "FP", "CP", "BP" -> k[0];
            case "PIXMAP" -> "Pixel Map";
            default -> label(k[0]);
        };
        return kind + " " + k[1] + (l.isEmpty() ? "" : " " + l);
    }

    private static int parseIntOr(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException x) {
            return -1;
        }
    }

    /** A Magic Sheet object's state, as direct selects show it: 1 active (gold), -1 not applicable (grey), 0 otherwise. */
    public int msState(String obj) {
        String[] k = obj.split(" ");
        try {
            switch (k[0]) {
                case "GROUP" -> {
                    int[] g = groups.get(tkey(Double.parseDouble(k[1])));
                    if (g == null) {
                        return -1;
                    }
                    if (selection.length == 0) {
                        return 0;
                    }
                    int[] a = g.clone(), b = selection.clone();
                    Arrays.sort(a);
                    Arrays.sort(b);
                    return Arrays.equals(a, b) ? 1 : 0;
                }
                case "SUB" -> {
                    return subEff(Integer.parseInt(k[1]) - 1) > 0 ? 1 : 0;
                }
                case "MACRO" -> {
                    return macros.containsKey(Integer.parseInt(k[1])) ? 0 : -1;
                }
                case "SNAPSHOT" -> {
                    return snapshots.containsKey(Integer.parseInt(k[1])) ? 0 : -1;
                }
                case "MSHEET" -> {
                    int n = Integer.parseInt(k[1]);
                    return n == msCur ? 1 : msNumbers().contains(n) ? 0 : -1;
                }
                case "FADER" -> {
                    int f = Integer.parseInt(k[1]) - 1;
                    return f < 0 || f >= FADER_SLOTS || faderMap[f] < 0 || faderMap[f] >= SUBS ? -1 : subBump[faderMap[f]] ? 1 : 0;
                }
                case "EFFECT" -> {
                    int n = Integer.parseInt(k[1]);
                    return !fx.effects.containsKey(n) ? -1 : fx.running.stream().anyMatch(r -> r.effect() == n && r.stopAt() < 0) ? 1 : 0;
                }
                case "CUE" -> {
                    return lists.getOrDefault(1, new TreeMap<>()).isEmpty() ? 0 : current >= 0 && cueName(current).equals(k[1]) ? 1 : 0;
                }
                case "IP", "FP", "CP", "BP", "PRESET" -> {
                    int kind = palKind(k[0]), n = tkey(Double.parseDouble(k[1]));
                    int[] pv = palettes.get(k[0]).get(n);
                    if (pv == null) {
                        return -1;
                    }
                    if (selection.length == 0) {
                        return 0;
                    }
                    boolean any = false, applied = true;
                    for (int ch : selection) {
                        for (int q : PAL_PARAMS[kind]) {
                            if (pv[palSlot(ch, q)] >= 0) {
                                any = true;
                                applied &= progRef[ch][q == INT ? 0 : 1 + q] == refOf(kind, n);
                            }
                        }
                    }
                    return !any ? -1 : applied ? 1 : 0;
                }
                default -> {
                    return 0;
                }
            }
        } catch (RuntimeException x) {
            return 0;
        }
    }

    public void directSelect(int bank, int i) {
        List<String[]> items = dsItems(bank);
        if (i < items.size()) {
            directSelectKey(items.get(i)[1]);
        }
    }

    /** The Custom Direct Select tab (Tab 39): button n (1 up) of the shared grid. */
    public void directCustom(int n) {
        directSelectKey(customDs.containsKey(n) ? "CUSTOM " + n : "CUSTOMEMPTY " + n);
    }

    /** The buttons of the Custom bank / Tab 39: {@code count} of them, the empty ones too. */
    public List<String[]> dsCustomItems(int count) {
        List<String[]> l = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            String c = customDs.get(i);
            l.add(new String[] {c == null ? "(empty)" : commandLineOf(List.of(c.replace(" ENTER", "").split(" "))), c == null ? "CUSTOMEMPTY " + i : "CUSTOM " + i});
        }
        return l;
    }

    private void directSelectKey(String key) {
        String[] k = key.split(" ");
        if (k[0].equals("SUBSEL")) {
            selectSub(Integer.parseInt(k[1]));
            return;
        }
        if (k[0].equals("CHAN")) {
            directChannel(Integer.parseInt(k[1]) - 1);
            return;
        }
        if (tempLoad >= 0 && palKind(k[0]) >= 0) {
            // T9: [Load] {DS 1} {DS 2}: the buttons add to the temporary fader list instead of recalling
            try {
                tempAdd(palKind(k[0]), tkey(Double.parseDouble(k[1])));
            } catch (IllegalArgumentException x) {
                message = "Error: " + x.getMessage();
            }
            return;
        }
        // T3: [Record] {palette direct select} records to that button
        if (k[0].startsWith("CUSTOM")) {
            // U3: a Custom button runs its command; an empty one takes the command on the line ("Group 5 Record" and a tap)
            int n = Integer.parseInt(k[1]);
            if (tokens.size() >= 2 && (tokens.get(tokens.size() - 1).equals("REC") || tokens.get(tokens.size() - 1).equals("RECONLY"))) {
                List<String> target = new ArrayList<>(tokens.subList(0, tokens.size() - 1));
                if (target.isEmpty() || palKind(target.get(0)) < 0 && !java.util.Set.of("GROUP", "SUB", "MACRO", "SNAPSHOT", "MSHEET", "CUE", "EFFECT").contains(target.get(0))) {
                    message = "Error: Custom buttons take a group, palette, sub, macro, snapshot, magic sheet, cue or effect";
                    return;
                }
                target.add("ENTER");
                customDs.put(n, String.join(" ", target));
                tokens.clear();
                message = "Custom button " + n + ": " + commandLineOf(target.subList(0, target.size() - 1));
                return;
            }
            if (k[0].equals("CUSTOMEMPTY")) {
                message = "Custom button " + n + " is empty: put a target on the line, [Record] and tap it";
                return;
            }
            tokens.clear();
            for (String w : customDs.get(n).split(" ")) {
                if (isNumber(w)) {
                    for (char c : w.toCharArray()) {
                        key(String.valueOf(c));
                    }
                } else {
                    key(w);
                }
            }
            return;
        }
        boolean rec = tokens.size() == 1 && (tokens.get(0).equals("REC") || tokens.get(0).equals("RECONLY")) && (palKind(k[0]) >= 0 || k[0].equals("GROUP") || k[0].equals("SNAPSHOT"));
        // U3: a group button added to an open line (Group 1 + ...) goes on the line without Enter, so the line can go on
        boolean open = !rec && k[0].equals("GROUP") && !tokens.isEmpty()
                && java.util.Set.of("PLUS", "MINUS", "THRU", "AT").contains(tokens.get(tokens.size() - 1));
        if (!rec && !open) {
            tokens.clear();
        }
        for (String t : k) {
            if (open && t.equals("ENTER")) {
                break;
            }
            if (isNumber(t)) {
                for (char c : t.toCharArray()) {
                    key(String.valueOf(c));
                }
            } else {
                key(t);
            }
        }
        if (rec) {
            key("ENTER");
        }
    }

    /** Parked levels (-1 not parked): they override everything. */
    public final int[] parked = new int[CHANNELS];
    /** Macros: key sequences; {@code learning} is the macro being learned (-1 none). */
    public final TreeMap<Integer, List<String>> macros = new TreeMap<>();
    public int learning = -1;
    /** Display snapshots: each the tabs of both monitors. */
    public final TreeMap<Integer, CompoundTag> snapshots = new TreeMap<>();
    /** N1/N3: what a snapshot can hold: the monitors' tabs, the fader layout, the encoder page, the Direct Selects banks. */
    public static final String[] SNAP_COLS = {"Monitors", "Faders", "Encoders", "Direct Selects"};
    static final java.util.Map<String, Integer> SNAP_BITS = java.util.Map.of("SNMON", 1, "SNFAD", 2, "SNENC", 4, "SNDS", 8);

    /** Adds the chosen elements of the desk to a snapshot (the monitors are already in it, from displays.save). */
    private void captureSnapshot(CompoundTag st, int el) {
        st.putInt("elements", el);
        if ((el & 2) != 0) {
            st.putInt("sFaderMode", faderMode);
            st.putIntArray("sFaderMap", faderMap.clone());
            // Eos: a fader snapshot holds what is on the faders, the pending cue of each cue list included
            int[] fl = new int[SUBS], fc = new int[SUBS], fp = new int[SUBS];
            for (int i = 0; i < SUBS; i++) {
                Playback pb = fpb[i];
                fl[i] = pb == null ? -1 : pb.list;
                fc[i] = pb == null ? -1 : pb.current;
                Integer pd = pb == null ? null : pb.pending(this);
                fp[i] = pd == null ? -1 : pd;
            }
            st.putIntArray("sFaderList", fl);
            st.putIntArray("sFaderCur", fc);
            st.putIntArray("sFaderPend", fp);
        }
        if ((el & 4) != 0) {
            st.putInt("sEncPage", encPage);
        }
        if ((el & 8) != 0) {
            st.putIntArray("sDsBanks", dsBanks.clone());
        }
    }

    /** The elements a snapshot holds (old snapshots: the monitors). */
    public static int snapshotBits(CompoundTag st) {
        return st.contains("elements") ? st.getInt("elements") : 1;
    }

    public static String snapshotWhat(CompoundTag st) {
        int el = snapshotBits(st);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < SNAP_COLS.length; i++) {
            if ((el & (1 << i)) != 0) {
                sb.append(sb.isEmpty() ? "" : ", ").append(SNAP_COLS[i]);
            }
        }
        return sb.toString();
    }

    /** Brings a snapshot back: whatever elements it holds. */
    public void recallSnapshot(CompoundTag st) {
        int el = snapshotBits(st);
        if ((el & 1) != 0) {
            displays.loadMonitors(st, st.contains("sMons") ? st.getInt("sMons") : 3);
        }
        if ((el & 2) != 0 && st.contains("sFaderMap")) {
            faderMode = st.getInt("sFaderMode");
            copy(st.getIntArray("sFaderMap"), faderMap);
            if (st.contains("sFaderList")) {
                int[] fl = st.getIntArray("sFaderList"), fc = st.getIntArray("sFaderCur"), fp = st.getIntArray("sFaderPend");
                for (int i = 0; i < SUBS && i < fl.length; i++) {
                    if (fl[i] < 0) {
                        if (fpb[i] != null && fpb[i].list <= TEMP_LIST) {
                            continue; // a list loaded since stays: the snapshot did not hold it
                        }
                        continue;
                    }
                    if (!lists.containsKey(fl[i]) || lists.get(fl[i]).isEmpty()) {
                        continue;
                    }
                    if (fpb[i] == null || fpb[i].list != fl[i]) {
                        loadFader(i, fl[i]);
                    }
                    if (fpb[i] != null) {
                        fpb[i].pending = i < fp.length && fp[i] >= 0 && lists.get(fl[i]).containsKey(fp[i]) ? fp[i] : -1;
                    }
                }
            }
        }
        if ((el & 4) != 0) {
            encPage = st.getInt("sEncPage");
        }
        if ((el & 8) != 0 && st.contains("sDsBanks")) {
            copy(st.getIntArray("sDsBanks"), dsBanks);
        }
    }

    /** Test hook: stores the desk's faders into a snapshot tag. */
    public void snapshotElements4(CompoundTag st) {
        captureSnapshot(st, 2);
    }

    /** `Snapshot n {Faders} Enter`: switches an element of a recorded snapshot on (recording the desk's present state of it) or off. */
    private void snapshotElements(int sn, List<String> t) {
        CompoundTag st = snapshots.get(sn);
        int el = snapshotBits(st);
        for (String w : t.subList(2, t.size())) {
            int b = SNAP_BITS.getOrDefault(w, 0);
            if (b == 0) {
                throw new IllegalArgumentException("Snapshot n: Monitors, Faders, Encoders or Direct Selects");
            }
            if ((el & b) != 0) {
                el &= ~b;
            } else {
                CompoundTag now = new CompoundTag();
                displays.save(now);
                captureSnapshot(now, b);
                for (String k : now.getAllKeys()) {
                    if (!k.equals("elements") && (b == 1 ? !k.startsWith("s") || k.startsWith("sc") : k.startsWith("s"))) {
                        st.put(k, now.get(k));
                    }
                }
                el |= b;
            }
        }
        st.putInt("elements", el);
        message = "Snapshot " + sn + ": " + snapshotWhat(st);
    }

    {
        Arrays.fill(parked, -1);
    }
    /** Executed command lines, newest last. */
    public final List<String> history = new ArrayList<>();
    /** The rows of the Command History: a {Redo} button when something was undone, the undone commands (grey), then the commands
     * newest first (kind "r" button, "u" undone, "" normal); the command-line search keeps only the lines holding its text. */
    public List<String[]> historyView() {
        List<String[]> r = new ArrayList<>();
        String q = searchText.toLowerCase();
        if (!histRedo.isEmpty()) {
            r.add(new String[] {"", "{Redo}", "r"});
            for (int i = 0; i < histRedo.size(); i++) {
                if (q.isEmpty() || histRedo.get(i).toLowerCase().contains(q)) {
                    r.add(new String[] {"", histRedo.get(i), "u"});
                }
            }
        }
        for (int i = history.size() - 1; i >= 0; i--) {
            if (q.isEmpty() || history.get(i).toLowerCase().contains(q)) {
                r.add(new String[] {Integer.toString(i + 1), history.get(i), ""});
            }
        }
        return r;
    }

    /** A tap on a Command History row (view row): selects the commands from the newest down to it for the Undo that [Enter] posts. */
    public void historyTap(int viewRow) {
        List<String[]> v = historyView();
        if (viewRow >= v.size()) {
            return;
        }
        if (v.get(viewRow)[2].equals("r")) {
            key("REDO");
            return;
        }
        if (v.get(viewRow)[2].equals("u")) {
            message = "That command was undone: {Redo} brings it back";
            return;
        }
        int n = 0;
        for (int i = 0; i <= viewRow; i++) {
            n += v.get(i)[2].isEmpty() ? 1 : 0;
        }
        if (n > undo.size()) {
            message = "That command can no longer be undone";
            return;
        }
        undoCount = n;
        undoPending = true;
        undoConfirm = false;
        message = "Undo " + n + " command" + (n == 1 ? "" : "s") + "  [Enter] to undo";
    }

    /** More than one command to undo needs a second [Enter]. */
    public boolean undoConfirm;

    /** The commands that were undone and can be redone (grey in the Command History, the next to redo first). */
    public final List<String> histRedo = new ArrayList<>();
    public boolean highlight;
    private final java.util.ArrayDeque<CompoundTag> undo = new java.util.ArrayDeque<>();

    /** A manual crossfade's start and end values. */
    private final float[] xFrom = new float[CHANNELS], xTo = new float[CHANNELS];
    private final float[][] xFromP = new float[CHANNELS][NP], xToP = new float[CHANNELS][NP];
    /** Length of the last Go's fade in ticks (follow and hang count from it). */
    public int fadeTicks;

    public DeskEngine() {
        ENGINES.add(this);
        releaseLevels();
        for (int i = 0; i < CHANNELS; i++) {
            patch[i] = i + 1;
            Arrays.fill(progP[i], -1);
            for (int q = 0; q < NP; q++) {
                playP[i][q] = HOME[q];
            }
        }
    }

    // ---- output ----

    /** Level of a channel from the programmer and playback, before submasters. */
    /** Cue lists loaded on faders (index = the fader's submaster slot), null where the fader is a submaster. */
    public final Playback[] fpb = new Playback[SUBS];
    /** The fader slots that hold a cue list. */
    private int[] pbSlots = new int[0];
    /** Move counter: each Go stamps the channels it moves; the latest stamp owns the channel (LTP). */
    public long moveStamp;
    public final long[] masterMoved = new long[CHANNELS];
    private CompoundTag pendingPb, pendingBg;
    /** Manual discrete timing ([ch * 4 + k]: intensity, focus, color, beam; tenths, -1 none), channel Assert and Mark: shown
     * red ("t", "A", "M") until recorded into a cue. */
    public final int[] progTime = newMinus(CHANNELS * 4);
    public final boolean[] progAssert = new boolean[CHANNELS], progMark = new boolean[CHANNELS];
    /** A cue's {Execute} macro, run on the next tick. */
    /** Macros cue and submaster triggers fired, waiting for the next tick. */
    private final java.util.ArrayDeque<Integer> queuedMacros = new java.util.ArrayDeque<>();

    /** Keys {Learn} does not record (Eos: Macro, arrows, Escape, Select keys). */
    private static final java.util.Set<String> MACRO_UNLEARNED = java.util.Set.of("MACRO", "ESC", "UP", "PGDOWN", "PGLEFT", "PGRIGHT",
            "SELLAST", "SELMAN", "SELACT", "LEARN");

    /** A macro playing: the steps, where it is, the wait left in ticks, and the loops it is in (start step, count left, 0 = endless). */
    private static final class MacroRun {
        List<String> steps;
        int pc, wait;
        /** Runs in the background (its keys leave the command line and the selection alone), and what it waits for: {Wait for Entr} /
         * {Wait for Input}; its own command line and selection while it is in the background. */
        boolean bg, waitEnter, waitInput;
        List<String> tok = new ArrayList<>();
        int[] sel = new int[0];
        final java.util.ArrayDeque<int[]> loops = new java.util.ArrayDeque<>();
    }

    private final List<MacroRun> macroRuns = new ArrayList<>();
    private boolean inMacro;

    public boolean macroRunning() {
        return !macroRuns.isEmpty();
    }

    /** Starts macro n (its keys run with {Loop Begin}, {Loop End} and {Wait} honoured, a step at a time on the ticks). */
    public void startMacro(int n) {
        startMacro(n, false);
    }

    /** {@code fromCue}: a cue, a submaster or the startup fires it: a Default mode macro then runs in the background, and one aimed at
     * another device (Target Device) does not run here. */
    public void startMacro(int n, boolean fromCue) {
        List<String> m = macros.get(n);
        if (m == null || macroRuns.size() >= 8 || fromCue && g3.macroTarget(n) == 2) {
            return;
        }
        MacroRun r = new MacroRun();
        r.steps = List.copyOf(m);
        int mode = g3.macroMode(n);
        r.bg = mode == 1 || mode == 0 && fromCue;
        macroRuns.add(r);
    }

    /** [Enter] / [Macro] press: a macro waiting for it goes on. True when one did (the key is spent). */
    boolean macroResume(boolean enter) {
        if (inMacro) {
            return false;
        }
        boolean any = false;
        for (MacroRun r : macroRuns) {
            if (enter && r.waitEnter) {
                r.waitEnter = false;
                any = true;
            } else if (!enter && r.waitInput) {
                r.waitInput = false;
                any = true;
            }
        }
        if (any) {
            message = enter ? "Macro goes on" : "Macro goes on (input done)";
        }
        return any;
    }

    /** The macros run to their first wait now (power off). */
    void runMacrosNow() {
        stepMacros();
    }

    /** Runs the macros up to their next {Wait}. */
    private void stepMacros() {
        if (macroRuns.isEmpty() || inMacro) {
            return;
        }
        inMacro = true;
        try {
            for (MacroRun r : List.copyOf(macroRuns)) {
                if (r.wait > 0) {
                    r.wait--;
                    continue;
                }
                if (r.waitEnter || r.waitInput) {
                    continue;
                }
                List<String> savedTok = null;
                int[] savedSel = null;
                String savedMsg = null;
                if (r.bg) {
                    // a background macro leaves the command line, the selection and the message of the desk alone
                    savedTok = new ArrayList<>(tokens);
                    savedSel = selection;
                    savedMsg = message;
                    tokens.clear();
                    tokens.addAll(r.tok);
                    selection = r.sel;
                }
                int budget = 4000;
                while (r.pc < r.steps.size() && r.wait <= 0 && !r.waitEnter && !r.waitInput && budget-- > 0 && macroRuns.contains(r)) {
                    String k = r.steps.get(r.pc++);
                    switch (k) {
                        case "LOOPB" -> {
                            int[] num = macroNumber(r);
                            r.loops.push(new int[] {r.pc, (int) num[0] / 10});
                        }
                        case "LOOPE" -> {
                            int[] top = r.loops.peek();
                            if (top != null) {
                                if (top[1] == 0 || --top[1] > 0) {
                                    r.pc = top[0];
                                } else {
                                    r.loops.pop();
                                }
                            }
                        }
                        case "WAITK" -> r.wait = Math.max(0, macroNumber(r)[0] * 2); // tenths of seconds -> ticks (20 a second)
                        case "WAITENT" -> r.waitEnter = true;
                        case "WAITINP" -> r.waitInput = true;
                        case "MACRO" -> { }
                        default -> key(k);
                    }
                }
                if (r.bg) {
                    r.tok = new ArrayList<>(tokens);
                    r.sel = selection;
                    tokens.clear();
                    tokens.addAll(savedTok);
                    selection = savedSel;
                    message = savedMsg;
                }
                if (r.pc >= r.steps.size() && r.wait <= 0 && !r.waitEnter && !r.waitInput) {
                    macroRuns.remove(r);
                }
            }
        } finally {
            inMacro = false;
        }
    }

    /** The number typed after {Loop Begin} / {Wait} in a macro (digits and a point), in tenths; {0} when none. */
    private static int[] macroNumber(MacroRun r) {
        StringBuilder sb = new StringBuilder();
        while (r.pc < r.steps.size() && (r.steps.get(r.pc).length() == 1 && (Character.isDigit(r.steps.get(r.pc).charAt(0)) || r.steps.get(r.pc).equals(".")))) {
            sb.append(r.steps.get(r.pc++));
        }
        try {
            return new int[] {sb.isEmpty() ? 0 : (int) Math.round(Double.parseDouble(sb.toString()) * 10)};
        } catch (NumberFormatException ex) {
            return new int[] {0};
        }
    }
    /** Channels a negative store leaves out (null none). */
    private int[] storeExclude;

    /** Background playbacks (Go To Cue of a list that is on no fader): list -> playback, no fader, full level. */
    public final TreeMap<Integer, Playback> bgpb = new TreeMap<>();
    /** Every playback except the master: the fader playbacks, then the background ones. */
    private Playback[] others = new Playback[0];

    private void refreshPbSlots() {
        List<Integer> l = new ArrayList<>();
        List<Playback> all = new ArrayList<>();
        for (int s = 0; s < SUBS; s++) {
            if (fpb[s] != null) {
                l.add(s);
                fpb[s].slot = s;
                all.add(fpb[s]);
            }
        }
        for (Playback b : bgpb.values()) {
            b.slot = -1;
            all.add(b);
        }
        pbSlots = l.stream().mapToInt(Integer::intValue).toArray();
        others = all.toArray(new Playback[0]);
    }

    /** The playback that has cue list {@code l} loaded (a fader, else a background playback), or null. */
    public Playback playbackOf(int l) {
        for (int s : pbSlots) {
            if (fpb[s].list == l) {
                return fpb[s];
            }
        }
        return bgpb.get(l);
    }

    /** Whether the playback has the channel in a way that counts for ownership. */
    private static boolean holds(Playback p, int ch) {
        return p.moved[ch] > 0 && !p.releasing;
    }

    /**
     * The playback that owns a channel, or null for the master. A higher priority owns the channel whatever the order; with
     * equal priority the latest move wins (LTP); a Background list sits under every other list. A releasing playback owns
     * nothing (its values only fade out, highest-takes-precedence).
     */
    public Playback ownerPb(int ch) {
        long best = masterReleasing ? 0 : masterMoved[ch];
        boolean bbg = listProp(list, L_BACKGROUND);
        int bp = bbg ? g3.bgPriority(list) : priority(list); // Background lists compare their Background Priority
        Playback o = null;
        boolean solo = false;
        for (Playback p : others) {
            solo |= p.solo && holds(p, ch);
        }
        for (Playback p : others) {
            if (!holds(p, ch) || solo && !p.solo) {
                continue;
            }
            boolean pbg = listProp(p.list, L_BACKGROUND);
            int pp = pbg ? g3.bgPriority(p.list) : priority(p.list);
            boolean wins;
            if (best <= 0 && o == null) {
                wins = true; // the master has not moved it
            } else if (pbg != bbg) {
                wins = !pbg;
            } else if (pp != bp) {
                wins = pp > bp;
            } else {
                wins = p.moved[ch] > best;
            }
            if (wins) {
                best = p.moved[ch];
                bp = pp;
                bbg = pbg;
                o = p;
            }
        }
        return o;
    }

    /** The fader playback that owns a channel (a slot), or -1 for the master or a background list. */
    public int owner(int ch) {
        Playback o = others.length == 0 ? null : ownerPb(ch);
        return o == null ? -1 : o.slot;
    }

    /** The fader types (Fader Configuration): 0 follows the list's master type, then the explicit ones. */
    public static final int FT_MASTER = 0, FT_INTENSITY = 1, FT_MANUAL = 2, FT_FXRATE = 3, FT_FXSIZE = 4, FT_RATE = 5, FT_LEVELS = 6, FT_MASTERONLY = 7, FT_GLOBALFX = 8;
    public static final String[] FT_NAMES = {"Master", "Intensity Master", "Manual Master", "Effect Rate", "Effect Size", "Rate Master", "Levels Only", "Master Only", "Global Effects"};
    /** Fader button functions (button A is the bump button, B the select button). */
    public static final String[] FB_NAMES = {"Go", "Stop Back", "Assert", "Freeze", "Off", "Release", "Solo", "Back", "Disabled"};
    public final int[] fType = new int[SUBS], fBtnA = new int[SUBS], fBtnB = newBtnB();

    private static int[] newBtnB() {
        int[] b = new int[SUBS];
        Arrays.fill(b, 1);
        return b;
    }

    /** The type a playback's fader acts as: its own, else the list's master type (background lists: the list's). */
    public int pbType(Playback p) {
        return p.slot >= 0 && fType[p.slot] != FT_MASTER ? fType[p.slot] : masterType(p.list);
    }

    /** How much of the playback's intensity gets out: the fader level for the master types (Proportional, Intensity, Levels
     * Only), full for a Manual Master (the fader runs the crossfade) and the rate / size types. */
    public float pbScale(Playback p) {
        if (p.slot < 0) {
            return 1;
        }
        int t = pbType(p);
        return t == FT_MANUAL || t == FT_FXRATE || t == FT_FXSIZE || t == FT_RATE ? 1 : subLevel[p.slot] / 100F;
    }

    public float base(int ch) {
        if (prog[ch] >= 0) {
            return prog[ch];
        }
        float v = play[ch];
        if (others.length > 0) {
            Playback o = ownerPb(ch);
            if (o != null) {
                // a cue list on a fader (or in the background): its master scales the list's intensity
                v = o.play[ch] * pbScale(o);
            }
            // HTP lists, and lists fading out after Off / Release: highest takes precedence with the rest
            for (Playback p : others) {
                if ((p.releasing || listProp(p.list, L_HTP)) && p.moved[ch] > 0) {
                    v = Math.max(v, p.play[ch] * pbScale(p));
                }
            }
            if (listProp(list, L_HTP) || masterReleasing) {
                v = Math.max(v, play[ch]);
            }
        }
        int phl = g3.preheatLevel(ch);
        if (phl > 0 && v < phl) {
            boolean warm = false;
            if (!fading()) {
                Integer p = pending();
                Cue pc = p == null ? null : cues.get(p);
                warm = pc != null && pc.preheat && pc.levels[ch] > 0;
            }
            for (Playback pb : others) {
                // a fader's list too: its pending cue is a preheat cue that brings the channel up
                if (!warm && !pb.fading()) {
                    Integer p = pb.pending(this);
                    TreeMap<Integer, Cue> fc = lists.get(pb.list);
                    Cue pc = p == null || fc == null ? null : fc.get(p);
                    warm = pc != null && pc.preheat && pc.levels[ch] > 0;
                }
            }
            if (warm) {
                v = phl; // the next cue is a preheat cue: the lamp warms up before it comes up
            }
        }
        return v;
    }

    /** Record, Cue, then a fader's Load: the stage is recorded as cue 1 of the next free cue list, which goes on that fader. */
    public void recordCueLoad(int s) {
        int n = 2;
        while (n == list || lists.containsKey(n) && !lists.get(n).isEmpty()) {
            n++;
        }
        tokens.clear();
        int[] sel = selection;
        try {
            record(new ArrayList<>(List.of("CUE", Integer.toString(n), "SLASH", "1")));
        } catch (IllegalArgumentException x) {
            message = "Error: " + x.getMessage();
            return;
        }
        selection = sel;
        loadFader(s, n);
        message = "Recorded Cue " + n + "/1 and loaded list " + n + " on fader " + (s + 1);
    }

    /** [Cue] n [/] then a fader's Load (select) button: cue list n goes on that fader, its first cue pending. */
    public void loadFader(int s, int listNo) {
        if (!lists.containsKey(listNo) || lists.get(listNo).isEmpty()) {
            message = "Error: no cue list " + listNo;
            return;
        }
        bgpb.remove(listNo);
        faderMap[s] = s;
        fpb[s] = new Playback(listNo);
        if (subLevel[s] == 0 && fType[s] != FT_MANUAL && masterType(listNo) != 2) {
            subLevel[s] = 100;
        }
        refreshPbSlots();
        message = "Cue list " + listNo + " on fader " + (s + 1);
    }

    public void unloadFader(int s) {
        if (fpb[s] != null && fpb[s].list > TEMP_LIST) {
            lists.remove(fpb[s].list); // a temporary list cannot be recalled once unloaded
            tempRefs.remove(fpb[s].list);
        }
        fpb[s] = null;
        refreshPbSlots();
        message = "Fader " + (s + 1) + " released";
    }

    public void faderGo(int s) {
        if (fpb[s] != null) {
            message = fpb[s].go(this, ++moveStamp);
        }
    }

    public void faderBack(int s) {
        if (fpb[s] != null) {
            message = fpb[s].stopBack(this, ++moveStamp);
        }
    }

    /** A press of a playback fader's button A (the bump button) or B (the select button): the function set in the Fader
     * Configuration (A is Go, B is Stop/Back by default). */
    public void faderButton(int s, int which) {
        Playback p = fpb[s];
        if (p == null) {
            return;
        }
        int f = which == 0 ? fBtnA[s] : fBtnB[s];
        long stamp = ++moveStamp;
        message = switch (f) {
            case 0 -> p.go(this, stamp);
            case 1 -> p.stopBack(this, stamp);
            case 2 -> p.assertNow(this, stamp);
            case 3 -> p.freeze(this);
            case 4 -> p.off(this, false);
            case 5 -> p.off(this, true);
            case 6 -> p.toggleSolo();
            case 7 -> p.back(this, stamp);
            default -> "Fader " + (s + 1) + ": button disabled";
        };
    }

    /** Cycles a fader's type (-1: its A button, -2: its B button function), as a tap in the Fader Configuration does. */
    public void cycleFader(int s, int what) {
        if (what >= 0) {
            fType[s] = (fType[s] + 1) % FT_NAMES.length;
            g5.typeSet(s);
            message = "Fader " + (s + 1) + ": " + FT_NAMES[fType[s]];
        } else if (what == -1) {
            fBtnA[s] = (fBtnA[s] + 1) % FB_NAMES.length;
            message = "Fader " + (s + 1) + " button A: " + FB_NAMES[fBtnA[s]];
        } else {
            fBtnB[s] = (fBtnB[s] + 1) % FB_NAMES.length;
            message = "Fader " + (s + 1) + " button B: " + FB_NAMES[fBtnB[s]];
        }
    }

    /**
     * Stomp: a list whose Stomp property is Off or Release is switched off once every channel it holds has been taken over by
     * another list (a higher priority, or a later move).
     */
    private void tickFxMasters() {
        for (int s = 0; s < SUBS; s++) {
            // S1: a sub in Effect Rate / Effect Size mode masters the effects it started (50 % = as recorded)
            fx.sizeOf(-(s + 1), subFxMode[s] == 2 || subFxMode[s] == 4 ? subEff(s) * 2 : 100);
            if (subFxMode[s] == 1 || subFxMode[s] == 4) {
                fx.rate(-(s + 1), subEff(s) * 2);
            }
        }
        g5.tickGlobalFx();
        for (Playback p : others) {
            int t = pbType(p);
            fx.sizeOf(p.list, t == FT_FXSIZE ? subLevel[p.slot] * 2 : 100);
            if (t == FT_FXRATE) {
                fx.rate(p.list, subLevel[p.slot] * 2);
            }
        }
    }

    private void checkStomp() {
        for (Playback p : others) {
            int mode = listCfg(p.list, LC_STOMP);
            if (mode == 0 || p.releasing || p.current < 0) {
                continue;
            }
            int held = 0, mine = 0;
            for (int ch = 0; ch < CHANNELS; ch++) {
                if (p.moved[ch] > 0 && (p.play[ch] > 0 || p.fades.targetI(ch) > 0)) {
                    held++;
                    mine += ownerPb(ch) == p ? 1 : 0;
                }
            }
            if (held > 0 && mine == 0) {
                p.off(this, mode == 2);
            }
        }
    }

    public float sub(int ch) {
        float v = 0;
        for (int s = 0; s < SUBS; s++) {
            if (subBump[s] && subBumpMode[s] == 1 && subContent[s][ch] == 0) {
                return 0; // a soloed sub keeps only its own channels
            }
        }
        // S2: an Exclusive sub that is up holds its channels: no other sub counts there
        boolean excl = false;
        for (int s = 0; s < SUBS && !excl; s++) {
            excl = subExcl[s] && subFxMode[s] == 0 && !subInhibit[s] && subContent[s][ch] != 0 && subEff(s) > 0 && g4.subOk(s, ch, INT);
        }
        // LTP subs: the highest priority (the later fader on a tie) beats HTP subs of a lower priority
        int ltp = -1;
        for (int s = 0; s < SUBS; s++) {
            if (subLtp[s] && subFxMode[s] == 0 && !subInhibit[s] && subContent[s][ch] != 0 && subEff(s) > 0 && g4.subOk(s, ch, INT) && (!excl || subExcl[s])
                    && (ltp < 0 || subPriority(s) >= subPriority(ltp))) {
                ltp = s;
            }
        }
        for (int s = 0; s < SUBS; s++) {
            if (subInhibit[s] || subFxMode[s] != 0 || excl && !subExcl[s] || subLtp[s] && s != ltp || !g4.subOk(s, ch, INT)) {
                continue;
            }
            if (ltp >= 0 && !subLtp[s] && subPriority(s) < subPriority(ltp)) {
                continue;
            }
            v = Math.max(v, subContent[s][ch] * subEff(s) / 100F);
        }
        if (ltp >= 0 && v == 0) {
            v = subContent[ltp][ch] * subEff(ltp) / 100F;
        }
        return v;
    }

    /** Eos p.679: the sub level that a record takes (additive intensity subs only), leaving out subs excluded from record. */
    public float subRecordLevel(int ch) {
        float v = 0;
        for (int s = 0; s < SUBS; s++) {
            if (!subNoRec[s] && !subInhibit[s] && subFxMode[s] == 0 && subContent[s][ch] != 0) {
                v = Math.max(v, subContent[s][ch] * subEff(s) / 100F);
            }
        }
        return v;
    }

    /** Eos p.679: a channel whose level comes from a sub that is excluded from the Grandmaster is not mastered by it. */
    public boolean subGmExempt(int ch) {
        float b = base(ch);
        for (int s = 0; s < SUBS; s++) {
            if (subNoGM[s] && !subInhibit[s] && subFxMode[s] == 0 && subContent[s][ch] != 0 && subEff(s) > 0
                    && subContent[s][ch] * subEff(s) / 100F >= b) {
                return true;
            }
        }
        return false;
    }

    /** Final output level (highest takes precedence between base and submasters). */
    public float output(int ch) {
        boolean solo = false, inSolo = false;
        for (int s = 0; s < SUBS; s++) {
            if (subBump[s] && subBumpMode[s] == 1) {
                solo = true;
                inSolo |= subContent[s][ch] != 0;
            }
        }
        if (solo && !inSolo && g4.listExcl(ch, Gap4.L_XSOLO)) {
            solo = false; // Exclude From Solo: the list's content ignores a soloed sub
        }
        float v = solo && !inSolo ? 0 : Math.max(Math.max(base(ch), sub(ch)), chanFlash[ch] ? 100 : chanFader[ch]);
        if (shielded(ch) && !(solo && !inSolo)) {
            // Eos p.677: a shielded sub's channels answer only to that sub and Park, not to cues or manual control
            v = sub(ch);
        }
        if (fx.active()) {
            v = fx.apply(ch, -1, v);
        }
        if (parked[ch] >= 0) {
            return parked[ch];
        }
        if (parkScale[ch] >= 0) {
            v = Math.min(100, v * parkScale[ch] / 100F);
        }
        for (int s = 0; s < SUBS; s++) {
            if (subInhibit[s] && subContent[s][ch] != 0 && !g4.listExcl(ch, Gap4.L_XINH)) {
                v = Math.min(v, subContent[s][ch] * subEff(s) / 100F);
            }
        }
        if (highlight) {
            for (int s : selection) {
                if (s == ch) {
                    return hiTemp >= 0 ? hiTemp : presetLevel(hiPreset, ch, highlightLevel);
                }
            }
            if ((lowlightLevel >= 0 || loPreset > 0) && walkList.length > 1 && contains(walkList, ch)) {
                // Eos p.532: the rest of the list at the lowlight preset while Next/Last step through it
                return presetLevel(loPreset, ch, lowlightLevel >= 0 ? lowlightLevel : (int) v);
            }
            int hrd = hiRemTemp >= 0 ? hiRemTemp : highlightRemDim;
            if (hiRemTemp < 0 && hiRemPreset > 0) {
                // Eos p.488: Highlight Rem Dim may be a preset: channels in it dim to its intensity, the others are not affected
                int pl = presetLevel(hiRemPreset, ch, -1);
                return pl >= 0 ? Math.min(v, pl) : v;
            }
            if (hrd >= 0) {
                return Math.min(v, hrd); // Eos Setup {Highlight Rem Dim}: the channels not selected drop to it
            }
        }
        return v;
    }

    /** The next recorded preset after n (0 = none, after the last). */
    int nextPreset(int n) {
        Integer k = palettes.get("PRESET").higherKey(n);
        return k == null ? 0 : k;
    }

    /** The intensity a Highlight / Lowlight preset holds for a channel, else the fallback (Eos p.532: not in the preset: unchanged). */
    private int presetLevel(int preset, int ch, int fallback) {
        int[] v = preset > 0 ? palettes.get("PRESET").get(preset) : null;
        int x = v == null ? -1 : v[palSlot(ch, INT)];
        return x >= 0 ? x : fallback;
    }

    /** Output value of a parameter (programmer over playback). */
    /** Parameter values stored in submasters ([sub][ch * NP + q], -1 none); the highest raised sub holding one wins. */
    private final byte[][] subRows = new byte[SUBS][];
    private static final byte[] NO_PARAMS = newRow();

    private static byte[] newRow() {
        byte[] r = new byte[CHANNELS * NP];
        Arrays.fill(r, (byte) -1);
        return r;
    }

    /** The parameter values of sub s (allocated on first use: rows of the 999 subs are 6 KB each). */
    public byte[] sp(int s) {
        if (subRows[s] == null) {
            subRows[s] = newRow();
        }
        return subRows[s];
    }

    /** Read only: the parameters of sub s, a shared empty row when it has none. */
    public byte[] spRead(int s) {
        return subRows[s] == null ? NO_PARAMS : subRows[s];
    }
    /** Bump button mode per submaster: 0 flash, 1 solo (only this sub's channels while bumped), 2 off. */
    public final int[] subBumpMode = new int[SUBS];


    public float paramOut(int ch, int q) {
        if ((parkP[ch] & bitOf(q)) != 0) {
            return parkPV[ch][q];
        }
        if (highlight) {
            // Eos p.532: the Highlight Preset (selected channels) and Lowlight Preset (the rest of a Next / Last walk) bring their
            // non-intensity values too; a channel the preset holds anything for keeps its other parameters as they are
            boolean sel = contains(selection, ch);
            int pre = sel ? hiPreset : walkList.length > 1 && contains(walkList, ch) ? loPreset : 0;
            int[] pv = pre > 0 ? palettes.get("PRESET").get(pre) : null;
            boolean held = false;
            if (pv != null) {
                for (int k = 0; k <= NP && !held; k++) {
                    held = pv[ch * (NP + 1) + k] >= 0;
                }
                if (pv[palSlot(ch, q)] >= 0) {
                    return pv[palSlot(ch, q)];
                }
            }
            if (sel && !held && q != PAN && q != TILT && q != FOCUS && q != STROBE) {
                // Eos default highlight: intensity full, colour and image at home, focus / shutter / form unchanged
                if (q == RED || q == GREEN || q == BLUE || q == GOBO || q == GOBOROT || q == PRISM || q == PRISMROT || q == ANIM || q == ANIMROT) {
                    return HOME[q];
                }
            }
        }
        if (progP[ch][q] >= 0) {
            return progP[ch][q];
        }
        int best = 0, val = -1;
        for (int s = 0; s < SUBS; s++) {
            int f = subEff(s);
            if (f > best && sp(s)[ch * NP + q] >= 0 && g4.subOk(s, ch, q)) {
                best = f;
                val = sp(s)[ch * NP + q];
            }
        }
        if (val < 0 && others.length > 0) {
            Playback o = ownerPb(ch);
            // Levels Only does not play parameters; a Proportional master at 0 is not up yet (an Intensity Master's parameters always play)
            if (o != null && pbType(o) != FT_LEVELS && !(pbType(o) == FT_MASTER && o.slot >= 0 && subLevel[o.slot] == 0)) {
                return o.playP[ch][q];
            }
        }
        return val >= 0 ? val : playP[ch][q];
    }

    /** A parameter as it goes out, with running effects. */
    public float paramLive(int ch, int q) {
        return fx.active() ? fx.apply(ch, q, paramOut(ch, q)) : paramOut(ch, q);
    }

    /** The channel's own (part 1) fixture type: its footprint at {@code patch[ch]}. */
    public FixtureType fixtureOwn(int ch) {
        return LIBRARY.get(Math.max(0, Math.min(LIBRARY.size() - 1, type[ch])));
    }

    /**
     * The fixture type the desk works with: a compound channel (Eos p.417, "1 Part 2 At 5 Type scroller") has every parameter of all its
     * parts, so the encoders and the color picker work on a channel whose intensity is part 1 and whose color is part 2. Without parts
     * it is the channel's own type.
     */
    public FixtureType fixture(int ch) {
        FixtureType own = fixtureOwn(ch);
        var ps = chParts.get(ch);
        if (ps == null || ps.isEmpty()) {
            return own;
        }
        List<Integer> extra = new ArrayList<>();
        for (int[] v : ps.values()) {
            FixtureType pt = LIBRARY.get(Math.max(0, Math.min(LIBRARY.size() - 1, v[0])));
            for (int sk : pt.slots()) {
                if (sk != SPARE && !own.has(paramOf(sk)) && !extra.contains(sk) && !isPushrod(sk)) {
                    boolean dup = false;
                    for (int x : extra) {
                        dup |= paramOf(x) == paramOf(sk);
                    }
                    if (!dup) {
                        extra.add(sk);
                    }
                }
            }
        }
        if (extra.isEmpty()) {
            return own;
        }
        int[] sl = Arrays.copyOf(own.slots(), own.slots().length + extra.size());
        for (int i = 0; i < extra.size(); i++) {
            sl[own.slots().length + i] = extra.get(i);
        }
        return new FixtureType(own.name(), own.fixtureId(), sl, own.maker(), own.model(), own.mode(), own.ranges(), own.gobos(), own.aliases());
    }

    /** Whether channel {@code ch}'s DMX footprint shares an address with another patched channel. */
    public boolean overlaps(int ch) {
        return overlapping(ch).length > 0;
    }

    private int[] overlapping(int ch) {
        if (patch[ch] < 1) {
            return new int[0];
        }
        int a0 = patch[ch], a1 = a0 + g5b.footprint(ch);
        List<Integer> r = new ArrayList<>();
        for (int i = 0; i < CHANNELS; i++) {
            if (i != ch && patch[i] >= 1 && patch[i] < a1 && patch[i] + g5b.footprint(i) > a0) {
                r.add(i);
            }
        }
        return r.stream().mapToInt(Integer::intValue).toArray();
    }

    /** Unpatches the channels whose addresses overlap channel {@code ch}'s footprint; returns how many. */
    public int clearOverlaps(int ch) {
        int[] o = overlapping(ch);
        for (int i : o) {
            patch[i] = 0;
        }
        return o.length;
    }

    /** Patch parts (Eos [Part]): channel -> part number (2, 3 ...) -> {fixture type, address}; part 1 is the channel's own
     * type and address. Every part outputs the channel's values in its own type. */
    public final TreeMap<Integer, TreeMap<Integer, int[]>> chParts = new TreeMap<>();

    /** The {channel, part} whose part footprint covers address a (null none). */
    public int[] partAt(int a) {
        for (var en : chParts.entrySet()) {
            for (var p : en.getValue().entrySet()) {
                int[] v = p.getValue();
                if (v[1] > 0 && a >= v[1] && a < v[1] + LIBRARY.get(v[0]).slots().length) {
                    return new int[] {en.getKey(), p.getKey()};
                }
            }
        }
        return null;
    }

    private void writeSlots(byte[] out, int ch, FixtureType ft, int addr) {
        int[] slots = ft.slots();
        for (int k = 0; k < slots.length; k++) {
            int a = addr + k;
            if (addr < 1 || a > UNIVERSES * 512) {
                continue;
            }
            float inten = Math.min(100F, (g5b.curCell > 0 && !g5b.mastered(ch, g5b.curCell) ? 100 : output(ch)) * proportion[ch] / 100F * (g5b.curCell > 0 ? g5b.cellInt(ch, g5b.curCell) / 100F : 1));
            float lvl = blackout && !gmExempt[ch] ? 0 : curveOut(curve[ch], inten) * (gmExempt[ch] || subGmExempt(ch) || g4.listExcl(ch, Gap4.L_XGM) ? 100 : grandMaster) / 100F;
            if (!ft.has(STROBE) && !strobeOpen(ch)) {
                lvl = 0; // no shutter channel on the fixture: the strobe chops its intensity
            }
            int sk = slots[k];
            if (sk == SPARE) {
                continue;
            }
            int q0 = paramOf(sk);
            float pct;
            if (isPushrod(sk)) {
                // Thrust pushes both corners in, Angle pushes one in further than the other
                float tilt = paramLive(ch, q0 + 1) - 50;
                pct = Math.max(0F, Math.min(100F, paramLive(ch, q0) + ((PUSHROD - sk) % 2 == 0 ? tilt : -tilt)));
            } else if (q0 == INT) {
                pct = lvl;
            } else if (!ft.has(INT) && category(q0) == 1) {
                // no dimmer channel: the colour is scaled by the channel's intensity (virtual intensity)
                pct = (g5b.curCell > 0 ? g5b.cellParam(ch, g5b.curCell, q0) : paramLive(ch, q0)) * lvl / 100F;
            } else if (q0 == FOCUS && !ft.has(IRIS)) {
                // no iris channel: closing the iris narrows the beam
                pct = paramLive(ch, FOCUS) * (0.15F + 0.85F * paramLive(ch, IRIS) / 100F);
            } else {
                int src = q0;
                if (swapPT[ch] && (src == PAN || src == TILT)) {
                    src = src == PAN ? TILT : PAN; // Swap P/T: the pan slot carries tilt and the other way round
                }
                float pv = g5b.curCell > 0 ? g5b.cellParam(ch, g5b.curCell, src) : paramLive(ch, src);
                if (q0 == PAN && invertPan[ch] || q0 == TILT && invertTilt[ch]) {
                    pv = 100 - pv;
                }
                pct = pv;
            }
            int v;
            if (sk == SHUTTER_STROBE) {
                v = shutterStrobeDmx(pct);
            } else if (isFine(sk)) {
                v = Math.round(Math.max(0F, Math.min(100F, pct)) * 65535 / 100F) & 0xFF;
            } else if (ft.hasFine(q0)) {
                v = Math.round(Math.max(0F, Math.min(100F, pct)) * 65535 / 100F) >> 8;
            } else {
                v = Math.round(pct * 255 / 100F);
            }
            out[a - 1] = (byte) Math.max(v, Byte.toUnsignedInt(out[a - 1]));
        }
    }

    /** The universes with something patched (channels, parts) or addressed by hand. */
    public boolean[] activeUniverses() {
        boolean[] a = new boolean[UNIVERSES];
        for (int p : patch) {
            if (p > 0) {
                a[Math.min(UNIVERSES - 1, (p - 1) / 512)] = true;
            }
        }
        chParts.values().forEach(m -> m.values().forEach(v -> {
            if (v[1] > 0) {
                a[Math.min(UNIVERSES - 1, (v[1] - 1) / 512)] = true;
            }
        }));
        for (int k : addrLive.keySet()) {
            a[Math.min(UNIVERSES - 1, Math.max(0, (k - 1) / 512))] = true;
        }
        for (int k : parkedAddr.keySet()) {
            a[Math.min(UNIVERSES - 1, Math.max(0, (k - 1) / 512))] = true;
        }
        return a;
    }

    /** The output of the viewed universe (the sACN viewer, About Live). */
    public byte[] dmx() {
        return Arrays.copyOfRange(dmxAll(), universe * 512, universe * 512 + 512);
    }

    /** The output of every universe, back to back: absolute address a is at index a - 1. */
    public byte[] dmxAll() {
        byte[] out = new byte[UNIVERSES * 512];
        for (int ch = 0; ch < CHANNELS; ch++) {
            if (g5b.cells[ch] > 0) {
                // multicell: every cell has the type's slots at its own address, the master's intensity over all of them
                for (int k = 1; k <= g5b.cells[ch]; k++) {
                    g5b.curCell = k;
                    writeSlots(out, ch, fixtureOwn(ch), g5b.cellAddr(ch, k));
                }
                g5b.curCell = 0;
                continue;
            }
            writeSlots(out, ch, fixtureOwn(ch), patch[ch]);
        }
        chParts.forEach((ch, ps) -> ps.values().forEach(v -> writeSlots(out, ch, LIBRARY.get(v[0]), v[1])));
        // {Address} n At level in Live: the address itself, until the command line moves on
        addrLive.forEach((a, v) -> {
            if (a >= 1 && a <= out.length) {
                out[a - 1] = (byte) v.intValue(); // a DMX value 0-255
            }
        });
        parkedAddr.forEach((a, v) -> {
            if (a >= 1 && a <= out.length) {
                out[a - 1] = (byte) Math.round(v * 255 / 100F);
            }
        });
        return out;
    }

    /** Strobe 1-100 = 1-10 flashes a second (DMX goes out 20 times a second); 0 = open. */
    public boolean strobeOpen(int ch) {
        float st = paramLive(ch, STROBE);
        if (st < 1) {
            return true;
        }
        double hz = 1 + (st - 1) * 9 / 99.0;
        return (System.currentTimeMillis() / 1000.0 * hz) % 1 < 0.5;
    }

    /** Clears manual parameter values (all channels, or those in {@code chans}). */
    void releaseParams(int[] chans) {
        g5b.releaseCells(chans);
        for (int ch = 0; ch < CHANNELS; ch++) {
            if ((chans == null || contains(chans, ch)) && !captured[ch]) {
                for (int q = 0; q < NP; q++) {
                    if ((capP[ch] & bitOf(q)) == 0) {
                        progP[ch][q] = -1;
                    }
                }
            }
        }
    }

    /** Moving light controls for the selection: Home, Center (pan/tilt 50), Open White, Flip (pan + 50, tilt mirrored). */
    public void fixtureAction(String a) {
        for (int ch : selection) {
            switch (a) {
                case "HOME" -> {
                    for (int q = 0; q < NP; q++) {
                        progP[ch][q] = g3.homeValue(ch, q);
                    }
                }
                case "CENTER" -> {
                    progP[ch][PAN] = 50;
                    progP[ch][TILT] = 50;
                }
                case "WHITE" -> {
                    progP[ch][RED] = 100;
                    progP[ch][GREEN] = 100;
                    progP[ch][BLUE] = 100;
                    progP[ch][GOBO] = 0;
                }
                default -> {
                    progP[ch][PAN] = Math.round(paramOut(ch, PAN) + 50) % 100;
                    progP[ch][TILT] = 100 - Math.round(paramOut(ch, TILT));
                }
            }
        }
        message = a.charAt(0) + a.substring(1).toLowerCase() + ": " + selection.length + " ch";
    }

    /** One encoder on the current page: moves that parameter of the selected channels. */
    /** The parameters on the current encoder page that the first selected fixture has. */
    public int[] encParams() {
        int[] ps = encAll();
        int from = Math.min(encSub, encPageCount() - 1) * ENCODERS;
        return Arrays.copyOfRange(ps, from, Math.min(ps.length, from + ENCODERS));
    }

    /** How many encoder pages the category has for the selection. */
    public int encPageCount() {
        return Math.max(1, (encAll().length + ENCODERS - 1) / ENCODERS);
    }

    private int[] encAll() {
        int[] ps = ENC_PARAMS[Math.max(0, Math.min(ENC_PARAMS.length - 1, encPage))];
        if (encPage == 3 && shutterAD) {
            ps = new int[] {THRUST_A, THRUST_B, THRUST_C, THRUST_D, ANGLE_A, ANGLE_B, ANGLE_C, ANGLE_D, FRAMEROT, STROBE};
        }
        if (selection.length == 0) {
            return ps;
        }
        int ch = selection[0];
        return java.util.Arrays.stream(ps).filter(q -> q == INT || hasParam(ch, q)).toArray();
    }

    /**
     * Whether a channel has a parameter: its own DMX slot, or a virtual one the desk makes itself
     * (Strobe chops the intensity of any fixture; Iris narrows the Zoom of a fixture without an iris).
     */
    public boolean hasParam(int ch, int q) {
        FixtureType ft = fixture(ch);
        return q == INT ? ft.has(INT) || ft.has(RED) : ft.has(q) || q == STROBE && (ft.has(INT) || ft.has(RED)) || q == IRIS && ft.has(FOCUS);
    }


    /** The label given with Sub n Label, or "". */
    /** A submaster with something recorded in it. */
    public boolean subUsed(int s) {
        for (int ch = 0; ch < CHANNELS; ch++) {
            if (subContent[s][ch] != 0) {
                return true;
            }
        }
        for (byte b : spRead(s)) {
            if (b >= 0) {
                return true;
            }
        }
        return false;
    }

    public void setSubLabel(int s, String v) {
        if (v == null || v.isEmpty()) {
            labels.remove("SUB " + (s + 1));
        } else {
            labels.put("SUB " + (s + 1), v);
        }
    }

    void goToCueKey(int key) {
        fadeTo(key);
    }

    public String subLabel(int s) {
        return labels.getOrDefault("SUB " + (s + 1), "");
    }

    /** Sets one parameter of the selected channels (ML Controls). */
    public void setParam(int q, int v) {
        if (staging && !inStage) {
            runStaged(() -> setParam(q, v));
            return;
        }
        if (blind) {
            for (int ch : selection) {
                if (q == INT || hasParam(ch, q)) {
                    blindSet(ch, q, Math.max(0, Math.min(100, v)));
                }
            }
            message = "Blind: " + blindTitle() + " " + (q == INT ? "Intensity" : PARAMS[q]) + " " + v + "%";
            return;
        }
        if (g5b.setParamCells(q, v)) {
            return;
        }
        for (int ch : selection) {
            if (q == INT) {
                prog[ch] = Math.max(0, Math.min(100, v));
            } else if (hasParam(ch, q)) {
                progP[ch][q] = Math.max(0, Math.min(100, v));
            }
        }
        if (selection.length > 0) {
            message = (q == INT ? "Intensity" : PARAMS[q]) + ": " + Math.max(0, Math.min(100, v)) + "%";
        }
    }

    /** ML Controls: AllNPs (every parameter, not only the selection's) and the category the view starts at. */
    public boolean mlAllNps;
    public int mlStart;
    /** ML Controls blocks collapsed to their headers (bit per category page). */
    public int mlFold;

    /** A header button on ML Controls (Eos's: Invert Pan / Tilt, Center, Flip, Open White, Gel). */
    public void mlButton(String b) {
        switch (b) {
            case "Invert Pan", "Invert Tilt" -> {
                int q = b.equals("Invert Pan") ? PAN : TILT;
                for (int ch : selection) {
                    if (hasParam(ch, q)) {
                        progP[ch][q] = 100 - Math.round(paramOut(ch, q));
                    }
                }
                message = b + ": " + selection.length + " ch";
            }
            case "Center" -> fixtureAction("CENTER");
            case "Flip" -> fixtureAction("FLIP");
            case "Open White" -> fixtureAction("WHITE");
            case "Home Focus" -> homePage(1);
            case "Gel" -> {
                gelWin = true;
                displays.openAuto(0, Displays.COLOR);
            }
            case "VEnc" -> {
                mlVirtEnc = !mlVirtEnc;
                mlLastMs = 0;
                message = mlVirtEnc ? "Virtual encoder: drag on the pad to move Pan and Tilt by the distance dragged" : "Virtual encoder off: the pad sets Pan and Tilt where you touch";
            }
            default -> {
            }
        }
    }

    /** ML Controls Pan/Tilt virtual encoder: the pad moves Pan and Tilt by the distance dragged instead of setting them where it is touched. */
    public boolean mlVirtEnc;
    private double mlLastU, mlLastV;
    private long mlLastMs;

    public void mlTool(int page, double u, double v) {
        mlTool(page, u, v, System.currentTimeMillis());
    }

    /**
     * A tap on the Eos shutter controls (u across, v up, 0-1). Bottom band: Thrust Home, Angle Home, A>D. Above it the graphic:
     * a tap inside pushes the nearest blade to that depth; the two buttons beside a blade's letter turn that blade.
     */
    public void shutterTool(double u, double v) {
        double g0 = DeskLayout.SHUT_BTN;
        if (v < g0) {
            if (u < 1.0 / 3) {
                for (int q = THRUST_A; q < FRAMEROT; q += 2) {
                    setParam(q, HOME[q]);
                }
                message = "Thrust Home";
            } else if (u < 2.0 / 3) {
                for (int q = ANGLE_A; q < FRAMEROT; q += 2) {
                    setParam(q, HOME[q]);
                }
                message = "Angle Home";
            } else {
                shutterAD = !shutterAD;
                encPage = 3;
                encSub = 0;
                message = shutterAD ? "A>D: Thrust on one encoder page, Angle on the next" : "A>D off";
            }
            return;
        }
        double x = u, y = (v - g0) / (1 - g0), m = DeskLayout.SHUT_MARGIN;
        // distance from each edge, clockwise from the top
        double[] d = {1 - y, 1 - x, y, x};
        int b = 0;
        for (int i = 1; i < 4; i++) {
            b = d[i] < d[b] ? i : b;
        }
        int thrust = THRUST_A + 2 * b;
        if (d[b] < m) {
            double along = b == 0 ? x : b == 1 ? 1 - y : b == 2 ? 1 - x : y;
            int step = along < 0.5 ? -5 : 5, now = selection.length == 0 ? 50 : Math.round(paramOut(selection[0], thrust + 1));
            setParam(thrust + 1, now + step);
            message = PARAMS[thrust + 1] + " " + Math.max(0, Math.min(100, now + step)) + "%";
            return;
        }
        int t = (int) Math.round(Math.max(0, Math.min(1, (d[b] - m) / (1 - 2 * m))) * 100);
        setParam(thrust, t);
        message = PARAMS[thrust] + " " + t + "%";
    }

    /** A tap in ML Controls' tool area (u across, v up, 0-1) for the page shown. */
    public void mlTool(int page, double u, double v, long nowMs) {
        if (page == 1 && mlVirtEnc) {
            boolean cont = nowMs - mlLastMs < 350;
            double du = u - mlLastU, dv = v - mlLastV;
            mlLastU = u;
            mlLastV = v;
            mlLastMs = nowMs;
            if (cont && !blind) {
                int dp = (int) Math.round(du * (encFine ? 25 : 100)), dt = (int) Math.round(dv * (encFine ? 25 : 100));
                for (int ch : selection) {
                    if (hasParam(ch, PAN)) {
                        progP[ch][PAN] = Math.max(0, Math.min(100, Math.round(paramOut(ch, PAN)) + dp));
                        progP[ch][TILT] = Math.max(0, Math.min(100, Math.round(paramOut(ch, TILT)) + dt));
                    }
                }
                if (selection.length > 0) {
                    message = "Pan " + Math.round(paramOut(selection[0], PAN)) + " Tilt " + Math.round(paramOut(selection[0], TILT));
                }
            }
            return;
        }
        int pu = (int) Math.round(u * 100), pv = (int) Math.round(v * 100);
        switch (page) {
            case 0 -> setParam(INT, pv);
            case 1 -> {
                setParam(PAN, pu);
                setParam(TILT, pv);
                message = "Pan " + pu + " Tilt " + pv;
            }
            case 2 -> {
                java.awt.Color c = java.awt.Color.getHSBColor((float) u, (float) v, 1F);
                setColor(c.getRed() / 2.55, c.getGreen() / 2.55, c.getBlue() / 2.55);
            }
            case 3 -> shutterTool(u, v);
            case 4 -> {
                FixtureType gft = selection.length > 0 ? fixture(selection[0]) : null;
                if (gft != null && !gft.gobos().isEmpty()) {
                    int rowsAll = (gft.gobos().size() + DeskLayout.GOBO_COLS - 1) / DeskLayout.GOBO_COLS, maxRow = Math.max(0, rowsAll - DeskLayout.GOBO_ROWS);
                    goboRow = Math.max(0, Math.min(maxRow, goboRow));
                    if (u >= DeskLayout.GOBO_BAR) {
                        goboRow = Math.max(0, Math.min(maxRow, goboRow + (v >= 0.5 ? -1 : 1)));
                        return;
                    }
                    int col = Math.min(DeskLayout.GOBO_COLS - 1, (int) (u / DeskLayout.GOBO_BAR * DeskLayout.GOBO_COLS));
                    int gi = (goboRow + (v >= 0.5 ? 0 : 1)) * DeskLayout.GOBO_COLS + col;
                    if (gi < gft.gobos().size()) {
                        setParam(GOBO, gft.goboPercent(gi));
                        message = "Gobo: " + gft.gobos().get(gi).name();
                    }
                    return;
                }
                int cols = DeskLayout.GOBO_SLOTS / 2;
                int slot = Math.min(cols - 1, (int) (u * cols)) + (v >= 0.5 ? 0 : cols);
                setParam(GOBO, Math.round(slot * 100F / (DeskLayout.GOBO_SLOTS - 1)));
                message = slot == 0 ? "Gobo: open" : "Gobo " + slot;
            }
            default -> {
                setParam(FOCUS, pu);
                setParam(IRIS, pv);
                message = "Zoom " + pu + " Iris " + pv;
            }
        }
    }

    /** {Home} on one parameter category (the encoder page), as Eos's category Home. */
    public void homePage(int page) {
        for (int ch : selection) {
            for (int q : ENC_PARAMS[page]) {
                if (q != INT) {
                    progP[ch][q] = g3.homeValue(ch, q);
                }
            }
        }
        message = "Home " + ENC_PAGES[page] + ": " + selection.length + " ch";
    }

    /** Encoder Controls {Mode}: fine (1 % a step) or coarse. */
    public boolean encFine;

    /** Eos {XYZ Format}: Pan and Tilt are set as a point in space (X, Y, Z in blocks), worked out from the fixture's position. */
    public boolean xyzFormat;
    public final java.util.Map<Integer, double[]> chXyz = new java.util.HashMap<>();
    /** The tab on monitor 2 before {Expand} opened About Channel (-1 none). */
    public int encExpandPrev = -1;

    /** Steps of a parameter that has ranges (a gobo wheel, the prism, the shutter); the others step by 10 %. */
    public static float[] rangeSteps(int q) {
        return switch (q) {
            case GOBO -> new float[] {0, 14, 29, 43, 57, 71, 86, 100};
            case PRISM -> new float[] {0, 100};
            case STROBE -> new float[] {0, 25, 50, 75, 100};
            default -> new float[] {0, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100};
        };
    }

    /** Whether the Focus page encoders are X, Y and Z now. */
    public boolean xyzActive() {
        return xyzFormat && encPage == 1 && selection.length > 0 && hasParam(selection[0], PAN) && hasParam(selection[0], TILT);
    }

    public double[] xyzOf(int ch) {
        return chXyz.computeIfAbsent(ch, c -> {
            double[] f = tracking.fixture[c];
            return f == null ? new double[] {0, 0, 0} : new double[] {f[0], f[1] - 4, f[2] + 4};
        });
    }

    private void xyzMove(int axis, int delta) {
        for (int ch : selection) {
            if (!hasParam(ch, PAN) || !hasParam(ch, TILT)) {
                continue;
            }
            double[] t = xyzOf(ch);
            t[axis] += delta / 5.0;
            for (int w = 0; w < 2; w++) {
                progP[ch][w == 0 ? PAN : TILT] = Math.round(tracking.aimAt(ch, t, w, progP[ch][w == 0 ? PAN : TILT]));
            }
        }
        double[] t = xyzOf(selection[0]);
        message = "XYZ " + Tracking.fmt(t[0]) + " / " + Tracking.fmt(t[1]) + " / " + Tracking.fmt(t[2]);
    }

    /** The Encoder Controls buttons under an encoder: 0 Home, 1 Min, 2 Max, 3 Mode (fine / coarse), 4 Next and 5 Last (the next range
     * step), 6 Expand (About Channel with every value of the device, again to go back), 7 XYZ Format. */
    public void encButton(int i, int b) {
        int[] ps = encParams();
        if (b == 3) {
            encFine = !encFine;
            message = "Encoders: " + (encFine ? "fine" : "coarse");
            return;
        }
        if (b == 7) {
            xyzFormat = !xyzFormat;
            message = "XYZ Format " + (xyzFormat ? "enabled: Focus encoders are X, Y, Z" : "disabled: Pan and Tilt");
            return;
        }
        if (b == 6) {
            if (encExpandPrev >= 0 && displays.current(1) == Displays.ABOUT) {
                displays.open(1, encExpandPrev);
                encExpandPrev = -1;
                message = "Expand off";
            } else if (selection.length > 0) {
                encExpandPrev = displays.current(1);
                aboutTarget = "";
                aboutCh = selection[0];
                aboutSection = 0;
                displays.open(1, Displays.ABOUT);
                message = "Expand: every value of channel " + (selection[0] + 1);
            } else {
                message = "Select a channel first";
            }
            return;
        }
        if (i >= ps.length || selection.length == 0) {
            return;
        }
        int q = ps[i];
        if (b == 4 || b == 5) {
            float cur = q == INT ? output(selection[0]) : paramOut(selection[0], q);
            float[] st = rangeSteps(q);
            float to = cur;
            if (b == 4) {
                to = st[st.length - 1];
                for (float v : st) {
                    if (v > cur + 0.5F) {
                        to = v;
                        break;
                    }
                }
            } else {
                to = st[0];
                for (int k = st.length - 1; k >= 0; k--) {
                    if (st[k] < cur - 0.5F) {
                        to = st[k];
                        break;
                    }
                }
            }
            setParam(q, Math.round(to));
            return;
        }
        setParam(q, b == 1 ? 0 : b == 2 ? 100 : q == INT ? 0 : HOME[q]);
    }

    public void encoder(int i, int delta) {
        if (g5.encLocked) {
            return; // locked: the encoders wait for an encoder page key
        }
        if (staging && !inStage) {
            int d0 = delta;
            runStaged(() -> encoder(i, d0));
            return;
        }
        if (encFine) {
            delta = Integer.signum(delta);
        }
        if (g3.fxEncoder(i, delta)) {
            return; // an effect is selected: the encoders are its Rate, Size, Shape and Axis
        }
        cancelSneak(selection);
        if (xyzActive() && !blind) {
            if (i < 3) {
                xyzMove(i, delta);
            }
            return;
        }
        int[] ps = encParams();
        if (i >= ps.length) {
            return;
        }
        if (ps[i] == INT) {
            wheel(delta);
            return;
        }
        int q = ps[i];
        if (blind) {
            // encoders in Blind edit the target, not the stage
            for (int ch : selection) {
                if (hasParam(ch, q)) {
                    int cur = blindValue(ch, q);
                    blindSet(ch, q, Math.max(0, Math.min(100, (cur < 0 ? HOME[q] : cur) + delta)));
                }
            }
            message = "Blind: " + PARAMS[q];
            return;
        }
        for (int ch : selection) {
            progP[ch][q] = Math.max(0, Math.min(100, Math.round(paramOut(ch, q)) + delta));
        }
        if (selection.length > 0) {
            message = PARAMS[q] + ": " + progP[selection[0]][q] + "%";
        }
    }

    public boolean fading() {
        return fades.fading();
    }

    private static float part(float elapsed, int delay, int dur) {
        if (elapsed < delay) {
            return 0;
        }
        return dur <= 0 ? 1 : Math.min(1, (elapsed - delay) / dur);
    }

    /** Advances effects, a running fade and follow / hang timers by one tick; true if the output changed. */
    public boolean tick() {
        linkAbout();
        if (checkMode == 3 && checkList.length > 0) {
            prog[checkList[checkIdx]] = System.currentTimeMillis() / 500 % 2 == 0 ? 100 : 15; // Flash blinks full / 15 %
        }
        fx.ticks++;
        fx.cleanup();
        subTicks++;
        alertTicks++;
        for (int s = 0; s < SUBS; s++) {
            boolean on = subEff(s) > 0 || subFxForce[s];
            if (on != subFxOn[s] && !subFx.get(s).isEmpty()) {
                for (int[] r : subFx.get(s)) {
                    int[] cs = Arrays.copyOfRange(r, 1, r.length);
                    if (on) {
                        startHeld(subFxh[s], null, r[0], cs, -(s + 1));
                    } else {
                        fx.stop(r[0], cs);
                    }
                }
            }
            subFxOn[s] = on;
        }
        for (int s = 0; s < SUBS; s++) {
            if (subEnvAt[s] >= 0) {
                long t = subTicks - subEnvAt[s];
                long end = (subUp[s] + Math.max(0, subDwell[s]) + subDown[s]) * 2L;
                if (subDwell[s] >= 0 && t > end) {
                    subEnvAt[s] = -1;
                    subBump[s] = false;
                }
            }
        }
        boolean moved = tickFade();
        while (!queuedMacros.isEmpty()) {
            startMacro(queuedMacros.poll(), true);
        }
        stepMacros();
        tickSubSneak();
        g3.tickSubs();
        g3.tickFades();
        g3.tickStartup();
        if (pathPlay) {
            pathScrub = Math.min(100, pathScrub + 2.5F);
            pathPlay = pathScrub < 100;
            moved = true;
        }
        for (Playback p : others) {
            moved |= p.tick(this);
        }
        if (others.length > 0) {
            checkStomp();
        }
        tickFxMasters();
        moved |= tickSneak();
        moved |= latchSubParams();
        return moved || fx.active();
    }

    /** A sub that is up takes its parameters (position, colour, beam) into the playback, so they stay where the sub put
     * them after it goes back to 0 (latest takes precedence), until a cue or another sub moves them. */
    private boolean latchSubParams() {
        // usually none is up: then there is nothing to look through
        int[] up = new int[SUBS];
        int n = 0;
        for (int s = 0; s < SUBS; s++) {
            if (subBump[s] || subLevel[s] > 0) {
                up[n++] = s;
            }
        }
        if (n == 0) {
            return false;
        }
        boolean changed = false;
        for (int ch = 0; ch < CHANNELS; ch++) {
            for (int q = 0; q < NP; q++) {
                int best = 0, val = -1;
                for (int i = 0; i < n; i++) {
                    int s = up[i];
                    int f = subEff(s);
                    if (f > best && sp(s)[ch * NP + q] >= 0 && g4.subOk(s, ch, q)) {
                        best = f;
                        val = sp(s)[ch * NP + q];
                    }
                }
                if (val >= 0 && playP[ch][q] != val) {
                    fades.snapP(ch, q, val);
                    changed = true;
                }
            }
        }
        return changed;
    }

    /** Last position sent per DMX address, for gliding pan and tilt (-1 = not sent yet). */
    private final float[] glide = new float[UNIVERSES * 512];
    {
        Arrays.fill(glide, -1);
    }
    /** Fastest glide: DMX steps per tick (a full sweep takes about 1.5 s). */
    public static final float GLIDE_MAX = 255F / 30F;

    /** {@link #dmx()} with pan and tilt gliding to their targets instead of jumping, so every move is seen travelling.
     * Call once per tick. */
    public byte[] dmxGlide() {
        byte[] out = dmxAll();
        boolean[] moving = new boolean[UNIVERSES * 512];
        for (int ch = 0; ch < CHANNELS; ch++) {
            int[] slots = fixtureOwn(ch).slots();
            for (int k = 0; k < slots.length; k++) {
                int a = patch[ch] + k - 1;
                if (patch[ch] >= 1 && a < moving.length && (slots[k] == PAN || slots[k] == TILT)) {
                    moving[a] = true;
                }
            }
        }
        for (int a = 0; a < out.length; a++) {
            float target = Byte.toUnsignedInt(out[a]);
            if (!moving[a] || glide[a] < 0) {
                glide[a] = target;
                continue;
            }
            float d = target - glide[a];
            // ease out: big moves travel at the top speed, the last part slows down
            float step = Math.min(GLIDE_MAX, Math.max(0.5F, Math.abs(d) * 0.2F));
            glide[a] = Math.abs(d) <= step ? target : glide[a] + Math.signum(d) * step;
            out[a] = (byte) Math.round(glide[a]);
        }
        return out;
    }

    /** Sneak: manual values fading to a level or back to the background ([Sneak] time, default 5 s). */
    public static final int SNEAK_DEFAULT = 5;
    private final int[] sneakLeft = new int[CHANNELS], sneakTotal = new int[CHANNELS], sneakTo = new int[CHANNELS];
    private final float[] sneakFrom = new float[CHANNELS];
    private final float[][] sneakFromP = new float[CHANNELS][NP];
    private final boolean[] sneakParams = new boolean[CHANNELS];

    /** Starts a sneak on {@code chans}: intensity to {@code to} (-1 background), parameters back to the background too
     * when {@code params}. Time in tenths of a second, 0 = at once. */
    void sneak(int[] chans, int to, boolean params, int tenths) {
        int ticks = Math.max(0, tenths * 2);
        for (int ch : chans) {
            if (captured[ch]) {
                continue;
            }
            sneakFrom[ch] = output(ch) > base(ch) ? base(ch) : base(ch);
            sneakTo[ch] = to;
            sneakParams[ch] = params;
            for (int q = 0; q < NP; q++) {
                sneakFromP[ch][q] = paramOut(ch, q);
            }
            sneakTotal[ch] = sneakLeft[ch] = ticks;
            if (ticks == 0) {
                prog[ch] = to;
                if (params) {
                    Arrays.fill(progP[ch], -1);
                }
            } else if (prog[ch] < 0) {
                prog[ch] = Math.round(sneakFrom[ch]);
            }
        }
    }

    /** A new manual change takes the channels out of a running sneak. */
    private void cancelSneak(int[] chans) {
        for (int ch : chans) {
            sneakLeft[ch] = 0;
        }
    }

    private final int[][] sneakToP = newSneakTo();

    private static int[][] newSneakTo() {
        int[][] a = new int[CHANNELS][NP];
        for (int[] r : a) {
            Arrays.fill(r, -1);
        }
        return a;
    }

    private boolean tickSneak() {
        boolean any = false;
        for (int ch = 0; ch < CHANNELS; ch++) {
            if (sneakLeft[ch] <= 0) {
                continue;
            }
            any = true;
            int left = --sneakLeft[ch];
            float f = 1 - left / (float) sneakTotal[ch];
            float target = sneakTo[ch] >= 0 ? sneakTo[ch] : play[ch];
            if (left == 0) {
                prog[ch] = sneakTo[ch];
                if (sneakParams[ch]) {
                    for (int q = 0; q < NP; q++) {
                        progP[ch][q] = sneakToP[ch][q];
                    }
                    Arrays.fill(sneakToP[ch], -1);
                }
                continue;
            }
            prog[ch] = Math.round(sneakFrom[ch] + (target - sneakFrom[ch]) * f);
            if (sneakParams[ch]) {
                for (int q = 0; q < NP; q++) {
                    if (progP[ch][q] >= 0 || sneakToP[ch][q] >= 0) {
                        float back = sneakToP[ch][q];
                        if (back < 0) {
                            int bg = progP[ch][q];
                            progP[ch][q] = -1;
                            back = paramOut(ch, q);
                            progP[ch][q] = bg;
                        }
                        progP[ch][q] = Math.round(sneakFromP[ch][q] + (back - sneakFromP[ch][q]) * f);
                    }
                }
            }
        }
        return any;
    }

    private boolean tickFade() {
        if (masterReleasing && !fades.fading()) {
            masterReleasing = false;
            Arrays.fill(masterMoved, 0);
            return true;
        }
        if (autoGoAt >= 0 && !fades.paused && (sinceGo += (float) Math.pow(2, (rate - 50) / 25.0)) >= autoGoAt) {
            autoGoAt = -1;
            autoGoing = true;
            try {
                go();
            } finally {
                autoGoing = false;
            }
            return true;
        }
        if (!fades.fading() || fades.paused) {
            return false;
        }
        fades.tick((float) Math.pow(2, (rate - 50) / 25.0), this::curveOut);
        if (!fades.fading()) {
            if (masterReleasing) {
                masterReleasing = false;
                Arrays.fill(masterMoved, 0);
            }
            markNext();
        }
        return true;
    }

    /** Level of a channel in a cue, tracked from the last cue that moves it. */
    public int trackedLevel(TreeMap<Integer, Cue> l, int key, int ch) {
        for (var en = l.floorEntry(key); en != null; en = l.lowerEntry(en.getKey())) {
            if (en.getValue().expl[ch]) {
                return refValue(en.getValue().refs[ch * (NP + 1)], ch, 0, en.getValue().levels[ch]);
            }
        }
        return 0;
    }

    public int trackedParam(TreeMap<Integer, Cue> l, int key, int ch, int q) {
        for (var en = l.floorEntry(key); en != null; en = l.lowerEntry(en.getKey())) {
            if (en.getValue().explP[ch * NP + q]) {
                return refValue(en.getValue().refs[ch * (NP + 1) + 1 + q], ch, 1 + q, en.getValue().params[ch * NP + q]);
            }
        }
        return HOME[q];
    }

    /** After a fade: if the next cue is marked, dark channels take its parameters (timed, in the Mark Time). */
    private void markNext() {
        CueRun.mark(this, fades, cues, current);
    }

    /** Sets up the from/to values of a manual crossfade towards {@code cue}. */
    private void prepare(int cue) {
        for (int i = 0; i < CHANNELS; i++) {
            xFrom[i] = play[i];
            xTo[i] = trackedLevel(cues, cue, i);
            for (int q = 0; q < NP; q++) {
                xFromP[i][q] = playP[i][q];
                xToP[i][q] = trackedParam(cues, cue, i, q);
            }
        }
    }

    /**
     * Moves a handle of the master pair (0 = A, 1 = B). With both at 0 before Go, Go holds the fade back and the handles run
     * it: A brings the channels going up, B the ones going down (a handle counts once it has been to 0). A timed fade that is
     * running is taken over by the handles when both are taken to 0.
     */
    public void setMaster(int handle, int v) {
        v = Math.max(0, Math.min(100, v));
        if (handle == 0) {
            master = v;
        } else {
            masterB = v;
        }
        if (fading() && !manual) {
            if (!(master == 0 && masterB == 0) || current < 0 || !cues.containsKey(current)) {
                return;
            }
            // take-over mid-fade: the handles carry on from where the fade is
            prepare(current);
            fades.clear();
            autoGoAt = -1;
            manual = true;
            manualKey = current;
            armA = armB = true;
            message = "Man: the master faders took over Cue " + cueLabel(current);
        }
        if (!manual) {
            return;
        }
        armA |= master == 0;
        armB |= masterB == 0;
        float pu = armA ? master / 100F : 0, pd = armB ? masterB / 100F : 0;
        for (int i = 0; i < CHANNELS; i++) {
            play[i] = xFrom[i] + (xTo[i] - xFrom[i]) * (xTo[i] >= xFrom[i] ? pu : pd);
            for (int q = 0; q < NP; q++) {
                playP[i][q] = xFromP[i][q] + (xToP[i][q] - xFromP[i][q]) * pu;
            }
        }
        if (armA && armB && master == 100 && masterB == 100) {
            manual = false;
            current = manualKey;
            playList = list;
            playKey = manualKey;
            selCue = manualKey;
            long stamp = ++moveStamp;
            Cue mc = cues.get(manualKey);
            for (int ch = 0; ch < CHANNELS; ch++) {
                boolean mv = mc != null && mc.expl[ch];
                for (int q = 0; q < NP && !mv && mc != null; q++) {
                    mv = mc.explP[ch * NP + q];
                }
                if (mv) {
                    masterMoved[ch] = stamp;
                }
            }
            pendingKey = mc == null ? -1 : linkAfter(cues, list, manualKey, loopsLeft);
            syncFx(list, cues, current, true);
            if (mc != null) {
                g3.inSeq = true;
                fireExecutes(mc, list);
            }
            markNext();
            message = "Cue " + list + "/" + cueName(manualKey) + " complete";
        }
    }

    /** Focus 0, Color 1, Beam 2. */
    public static int categoryOf(int q) {
        return category(q);
    }

    static int category(int q) {
        return q == PAN || q == TILT ? 0 : q == RED || q == GREEN || q == BLUE ? 1 : 2;
    }

    /** The cue list and cue whose fade set the playback levels (stays when the master changes list), for the Eos colours. */
    public int playList = -1, playKey = -1;

    /** The cue the playback levels come from, or null. */
    public Cue playCue() {
        TreeMap<Integer, Cue> l = lists.get(playList);
        return l == null ? null : l.get(playKey);
    }

    /** The cue before {@link #playCue()} in its list, or null. */
    public Integer playPrev() {
        TreeMap<Integer, Cue> l = lists.get(playList);
        return l == null ? null : l.lowerKey(playKey);
    }

    public TreeMap<Integer, Cue> playCues() {
        return lists.getOrDefault(playList, cues);
    }

    private void fadeTo(int cue, int up, int down, int delay) {
        Arrays.fill(nulled, false); // Go To Cue (any cue change) lifts Make Null
        Cue c = cues.get(cue);
        boolean ownTimes = up == c.up && down == c.down && delay == c.delay;
        if (c.allFade) {
            allFade(cues, cue, ownTimes && c.rate != 100 && c.rate > 0 ? down * 100 / c.rate : down);
        }
        // {Link/Loop}: the linked cue goes to pending (a loop only so many times)
        pendingKey = goMinusLinks ? -1 : linkAfter(cues, list, cue, loopsLeft);
        // in sequence the cue plays only its moves; out of sequence every value that differs from where it is heading
        Integer after = current < 0 ? null : cues.higherKey(current);
        boolean inSeq = after != null && after == cue || goMovesOnly;
        long stamp = ++moveStamp;
        masterReleasing = false;
        if (!g3.phantom(list)) {
            selCue = cue; // a Phantom cue list: Go leaves the cue selected on the command line alone
            viewList = -1;
        }
        current = cue;
        playList = list;
        playKey = cue;
        fades.paused = false;
        manual = false;
        if (c.asserted) {
            clearManual(c);
        }
        fades.partial = goAt;
        if (goMarks) {
            CueRun.useMarks(this, fades, cues, cue);
        }
        int longest = CueRun.run(this, fades, masterMoved, stamp, cues, list, cue, inSeq, up, down, delay);
        fades.partial = 1;
        syncFx(list, cues, cue, inSeq);
        if (!goMinusLinks) {
            g3.inSeq = inSeq;
            fireExecutes(c, list); // {Execute}: the cue fires its macros, cues, snapshots
        }
        fadeTicks = longest;
        sinceGo = 0;
        // follow counts from Go, hang from the end of the fade (a negative hang lets the next cue overlap)
        autoGoAt = goMinusLinks ? -1 : c.follow >= 0 ? c.follow * 2 : c.hang != -1 ? Math.max(0, fadeTicks + c.hang * 2) : -1;
        if (!fades.fading()) {
            markNext();
        }
    }

    /**
     * The effects the cues of a list hold at cue {@code key}: from the first cue, each cue adds its effects and removes the
     * ones it stops, up to and including {@code key}. Effect number -> its channels.
     */
    public java.util.LinkedHashMap<Integer, int[]> fxAt(TreeMap<Integer, Cue> cs, Integer key) {
        java.util.LinkedHashMap<Integer, int[]> set = new java.util.LinkedHashMap<>();
        if (key == null) {
            return set;
        }
        for (Cue c : cs.headMap(key, true).values()) {
            if (c.stopAllFx) {
                set.clear();
            }
            for (int n : c.stopFx) {
                set.remove(n);
            }
            for (int[] r : c.fxRuns) {
                set.put(r[0], Arrays.copyOfRange(r, 1, r.length));
            }
        }
        return set;
    }

    /**
     * Makes the running effects that cue list {@code l} started match the effects its cues hold at {@code key} (null: none):
     * missing ones start, extra ones stop with their exit mode. Manual effects and submaster effects are not touched.
     */
    void syncFx(int l, TreeMap<Integer, Cue> cs, Integer key) {
        syncFx(l, cs, key, false);
    }

    /**
     * {@code inSeq}: a Go to the next cue starts only the effects the cue itself runs and applies its stops, so an effect the
     * operator stopped by hand stays stopped; out of sequence (Go To Cue, Back) the whole tracked set is synced.
     */
    void syncFx(int l, TreeMap<Integer, Cue> cs, Integer key, boolean inSeq) {
        if (inSeq && key != null && cs.containsKey(key)) {
            Cue c = cs.get(key);
            if (c.stopAllFx) {
                fx.stop(-1, null, l);
            }
            g5.playStops(c);
            for (int n : c.stopFx) {
                fx.stop(n, null, l);
            }
            cueFxStopped.clear();
            cueFxStopAll = false;
            for (int[] r : c.fxRuns) {
                int[] chans = Arrays.copyOfRange(r, 1, r.length);
                boolean running = fx.running.stream().anyMatch(x -> x.src() == l && x.stopAt() < 0 && x.effect() == r[0]
                        && Arrays.equals(x.chans(), chans));
                if ((!running || c.fxh.restart.contains(r[0]) || (fx.effects.containsKey(r[0]) && (fx.effects.get(r[0]).attrs & Effects.REPEAT_ON_GO) != 0))
                        && fx.effects.containsKey(r[0])) {
                    startHeld(c.fxh, c, r[0], chans, l); // Repeat on Go starts it again; otherwise a running effect is left alone
                }
            }
            return;
        }
        var want = fxAt(cs, key);
        for (Effects.Run r : List.copyOf(fx.running)) {
            if (r.src() != l || r.stopAt() >= 0) {
                continue;
            }
            int[] w = want.get(r.effect());
            Effects.Effect de = fx.effects.get(r.effect());
            if ((w == null || !Arrays.equals(w, r.chans())) && !(de != null && (de.attrs & Effects.CONTINUOUS) != 0 && w == null)) {
                fx.stop(r.effect(), null, l);
            }
        }
        cueFxStopped.clear();
        cueFxStopAll = false;
        for (var en : want.entrySet()) {
            if (!fx.effects.containsKey(en.getKey())) {
                continue;
            }
            boolean running = fx.running.stream().anyMatch(r -> r.src() == l && r.stopAt() < 0 && r.effect() == en.getKey()
                    && Arrays.equals(r.chans(), en.getValue()));
            Cue oc = running && key != null && cs.get(key) != null && cs.get(key).fxh.restart.contains(en.getKey()) ? cs.get(key) : null;
            if (!running || oc != null && fxOrigin(cs, key, en.getKey()) == oc) {
                oc = fxOrigin(cs, key, en.getKey()); // {Restart Effect}: the cue that runs it starts it again when it fires
                startHeld(oc == null ? null : oc.fxh, oc, en.getKey(), en.getValue(), l);
            }
        }
    }

    /** The cue (at or before {@code key}) whose run of effect n is the one in force. */
    private Cue fxOrigin(TreeMap<Integer, Cue> cs, Integer key, int n) {
        Cue o = null;
        if (key == null) {
            return null;
        }
        for (Cue c : cs.headMap(key, true).values()) {
            if (c.stopAllFx || c.stopFx.contains(n)) {
                o = null;
            }
            for (int[] r : c.fxRuns) {
                if (r[0] == n) {
                    o = c;
                }
            }
        }
        return o;
    }

    /** Cue effects (of the master's list) stopped by hand since the last Go: Record stores them as stops in the new cue. */
    private final java.util.Set<Integer> cueFxStopped = new java.util.TreeSet<>();
    private boolean cueFxStopAll;

    /** Stops effect n (or all, n < 0) on the channels (or all, null) by hand; a stopped cue effect is noted for Record. */
    public void stopFx(int n, int[] chans) {
        if (n < 0) {
            fxDelayMan.clear();
        } else {
            fxDelayMan.remove(n);
        }
        for (Effects.Run r : fx.running) {
            if (r.src() == list && r.stopAt() < 0 && (n < 0 || r.effect() == n)) {
                cueFxStopped.add(r.effect());
                cueFxStopAll |= n < 0 && chans == null;
            }
        }
        fx.stop(n, chans);
    }

    /** An asserted cue takes the manual values of the channels it holds away (captured ones stay). */
    void clearManual(Cue c) {
        for (int ch = 0; ch < CHANNELS; ch++) {
            if (c.expl[ch] && !captured[ch]) {
                if ((capP[ch] & 1) == 0) {
                    prog[ch] = -1;
                }
                for (int q = 0; q < NP; q++) {
                    if ((capP[ch] & bitOf(q)) == 0) {
                        progP[ch][q] = -1;
                    }
                }
            }
        }
    }

    /** {AF/MF} AllFade: every manual value the cue does not hold fades out in its down time. */
    void allFade(TreeMap<Integer, Cue> cs, int cue, int down) {
        List<Integer> out = new ArrayList<>();
        for (int ch = 0; ch < CHANNELS; ch++) {
            if (!captured[ch] && prog[ch] > 0 && trackedLevel(cs, cue, ch) == 0) {
                out.add(ch);
            }
        }
        sneak(out.stream().mapToInt(Integer::intValue).toArray(), -1, true, down);
    }

    /** The cue {Link/Loop} of {@code cue} makes pending (-1 none); a loop counts down in {@code loops}. */
    static int linkAfter(TreeMap<Integer, Cue> cs, int list, int cue, java.util.Map<Integer, Integer> loops) {
        Cue c = cs.get(cue);
        if (c.linkKey >= 0 && (c.linkList < 0 || c.linkList == list) && cs.containsKey(c.linkKey)) {
            int left = loops.getOrDefault(cue, c.loop);
            if (c.loop < 0 || c.loop == 0 || left > 0) {
                if (c.loop > 0) {
                    loops.put(cue, left - 1);
                }
                return c.linkKey;
            }
            loops.remove(cue);
            if (c.goAfterLoop) {
                Integer nx = cs.higherKey(cue); // {Go After Loop}: the sequence ends, the next cue after this one goes pending
                return nx == null ? -1 : nx;
            }
        }
        return -1;
    }

    /** Whether the cue moves parameters of a channel that is at 0 in it (a dark move, PSD "D"). */
    /** The move column of the PSD flags as Eos: L live moves, D dark moves, + both. */
    public String moveInd(TreeMap<Integer, Cue> cs, int key) {
        boolean l = CueRun.liveMoves(this, cs, key), d = CueRun.darkMoves(this, cs, key);
        return l && d ? "+" : l ? "L" : d ? "D" : "";
    }

    public boolean darkMoves(TreeMap<Integer, Cue> cs, int key) {
        return CueRun.darkMoves(this, cs, key);
    }

    /** Whether AutoMark pre-moves a channel of the cue (it comes up from 0 and changes parameters), PSD "m". */
    public boolean autoMarked(TreeMap<Integer, Cue> cs, int key) {
        return CueRun.autoMarked(this, cs, key);
    }

    /** A cue's {Execute} macro runs on the next tick. */
    public void queueMacro(int n) {
        if (n >= 0 && macros.containsKey(n)) {
            queuedMacros.add(n);
        }
    }

    private void fadeTo(int cue) {
        Cue c = cues.get(cue);
        if (c.timeDis) {
            fadeTo(cue, g3.tdTime, g3.tdTime, 0); // Time Disable: the cue is a cut (Setup > Timing Disable Time, 0 by default)
            return;
        }
        if (tempTime >= 0 && tempKey == cue) {
            fadeTo(cue, tempTime, tempTime, 0); // Load with a temporary time
            tempTime = -1;
            return;
        }
        fadeTo(cue, c.up, c.down, c.delay);
    }

    /** Go To Cue modifiers for the cue about to run: {At} n (0-1 of the way), {Moves Only}, {Use Marks}. */
    float goAt = 1;
    boolean goMovesOnly, goMarks, goMinusLinks, goComplete, goManual;
    /** Go To Cue {SingleParam} (1) / {MultiParam} (2): only the channels of fixtures with one / several parameters play. */
    int goChanFilter;
    /** Load with a temporary time: the pending cue runs in this time (tenths) once (-1 none). */
    int tempTime = -1, tempKey = -1;
    private int execDepth;
    /** The master is fading out after Go From Last / Back From First = Restore Background: it holds no channel. */
    private boolean masterReleasing;

    /** A cue that runs fires what it executes: a cue of another list, and a display snapshot. */
    void fireExecutes(Cue c, int fromList) {
        if (execDepth > 3) {
            return;
        }
        execDepth++;
        try {
            g3.fire(c, fromList);
        } finally {
            execDepth--;
        }
    }

    // ---- playback ----

    public void go() {
        go(false);
    }

    /** Go; {@code cut} (Shift & Go) runs the cue in no time. */
    public void go(boolean cut) {
        if (fading() && fades.paused) {
            // Go after Stop/Back resumes the held fade, as on Eos
            fades.paused = false;
            message = "Go: resumed Cue " + list + "/" + cueName(current);
            return;
        }
        if (manual) {
            message = "Man: the master faders run Cue " + cueLabel(manualKey);
            return;
        }
        Integer next = pending();
        if (next == null) {
            int g = goFromLast(list);
            if (g == 1) {
                cueOutMaster(Math.max(0, backTime), false);
                message = "Go: Cue Out";
            } else if (g == 3) {
                releaseMaster();
            } else {
                message = "No pending cue";
            }
            return;
        }
        Cue nc = cues.get(next);
        alertOnGo(next);
        boolean sliders0 = master == 0 && masterB == 0;
        if (!cut && sliders0) {
            // master A / B at 0 before Go: the fade is held back and the sliders run it (Manual Master)
            prepare(next);
            manual = true;
            manualKey = next;
            armA = armB = true;
            fades.paused = false;
            message = "Go Cue " + cueLabel(next) + ": Man";
            return;
        }
        if (cut) {
            fadeTo(next, 0, 0, 0);
        } else {
            fadeTo(next);
        }
        message = "Go Cue " + cueLabel(next) + (cut ? " (cut)" : "");
    }

    /** The pending cue: what Go runs next. */
    public Integer pending() {
        Integer p = pendingKey >= 0 && cues.containsKey(pendingKey) ? Integer.valueOf(pendingKey)
                : current < 0 ? (cues.isEmpty() ? null : cues.firstKey()) : cues.higherKey(current);
        return p == null && goFromLast(list) == 2 && !cues.isEmpty() ? cues.firstKey() : p;
    }

    /** The cue the master faders are running by hand (Man), or -1. */
    public int manualCue() {
        return manual ? manualKey : -1;
    }

    /** "5" in list 1, "2/5" in other lists, as Eos writes cue numbers. */
    public String cueLabel(int key) {
        return (list == 1 ? "" : list + "/") + cueName(key);
    }

    /** The master's list: every intensity out in {@code tenths}, parameters home or staying, the first cue pending. */
    private void cueOutMaster(int tenths, boolean paramsHome) {
        for (int i = 0; i < CHANNELS; i++) {
            if (!captured[i]) {
                prog[i] = -1;
            }
        }
        fadeAllOut(fades, tenths, paramsHome);
        syncFx(list, cues, null);
        autoGoAt = -1;
        current = -1;
        pendingKey = -1;
        manual = false;
        masterReleasing = true; // the list lets go of its channels once they are out: a background list comes back
    }

    /** Restore Background: the master lets go of its channels as its values fade out (a background list comes back). */
    private void releaseMaster() {
        fadeAllOut(fades, Math.max(0, backTime), false);
        syncFx(list, cues, null);
        autoGoAt = -1;
        current = -1;
        pendingKey = -1;
        manual = false;
        masterReleasing = true;
        message = "Master released";
    }

    /** One list's Go To Cue 0 / Out: the master's list, or the playback that has the list loaded. */
    private boolean cueOutList(int l, boolean paramsHome) {
        if (l == list) {
            cueOutMaster(Math.max(0, goToTime), paramsHome);
            return true;
        }
        Playback p = playbackOf(l);
        if (p == null) {
            return l == list || lists.containsKey(l);
        }
        p.cueOut(this, ++moveStamp, Math.max(0, goToTime), paramsHome);
        return true;
    }

    /** Runs cue {@code key} of list {@code l} on the playback that has the list loaded (the master, a fader, else a background
     * playback with no fader that owns its channels like one). Times in tenths; negative = the cue's own. */
    public void runCueOnList(int l, int key, int up, int down, int delay, boolean ownTimes) {
        Cue c = lists.get(l).get(key);
        if (l == list) {
            if (ownTimes) {
                fadeTo(key);
            } else {
                fadeTo(key, up, down, delay);
                autoGoAt = -1;
            }
            return;
        }
        Playback p = playbackOf(l);
        if (p == null) {
            p = new Playback(l);
            bgpb.put(l, p);
            refreshPbSlots();
        }
        long stamp = ++moveStamp;
        if (ownTimes) {
            p.fadeTo(this, key, stamp, c.timeDis ? g3.tdTime : c.up, c.timeDis ? g3.tdTime : c.down, c.timeDis ? g3.tdTime : c.delay);
        } else {
            p.goTo(this, key, stamp, up, down, delay, false);
        }
    }

    /** [Go To Cue]: n [Enter] in the Go To Cue time; n [Time] [Enter] in the cue's own times (and its follow / hang);
     * n [Time] t (or t / d) in a given time; n [At] p goes p percent of the way; {Moves Only} and {Use Marks};
     * [Out] every parameter to its default and every list to its first cue; [0] the intensity of every list out;
     * l / 0 and l / Out the same for one list; [Enter] refreshes the current cue; [Next] / [Last] step. A cue of a list
     * that is not on the master runs on the playback that has it (or in the background). */
    private void goToCue(List<String> tt) {
        List<String> t = new ArrayList<>(tt);
        goMovesOnly = goMarks = goMinusLinks = goComplete = goManual = false;
        goChanFilter = 0;
        goAt = 1;
        for (int j = 0; j < t.size(); ) {
            String m = t.get(j);
            if (m.equals("MOVESONLY") || m.equals("USEMARKS") || m.equals("MINUSLINKS") || m.equals("COMPLETE") || m.equals("GTCMANUAL")
                    || m.equals("SINGLEPARAM") || m.equals("MULTIPARAM")) {
                goMovesOnly |= m.equals("MOVESONLY");
                goMarks |= m.equals("USEMARKS");
                goMinusLinks |= m.equals("MINUSLINKS");
                goComplete |= m.equals("COMPLETE");
                goManual |= m.equals("GTCMANUAL");
                goChanFilter = m.equals("SINGLEPARAM") ? 1 : m.equals("MULTIPARAM") ? 2 : goChanFilter;
                t.remove(j);
            } else {
                j++;
            }
        }
        if (!t.isEmpty() && t.get(0).equals("SCENES")) {
            goToScene(t);
            return;
        }
        int atI = t.indexOf("AT");
        if (atI > 0) {
            int ti = t.subList(atI, t.size()).indexOf("TIME");
            int end = ti < 0 ? t.size() : atI + ti;
            goAt = Math.max(0, Math.min(100, level(t.subList(atI + 1, end)))) / 100F;
            List<String> rest = new ArrayList<>(t.subList(0, atI));
            rest.addAll(t.subList(end, t.size()));
            t = rest;
        }
        try {
            goToCueRun(t);
        } finally {
            goAt = 1;
            goMovesOnly = goMarks = goMinusLinks = goComplete = goManual = false;
            goChanFilter = 0;
        }
    }

    /** The cues that start a scene on the master's list, in cue order (the Scenes list of Go To Cue). */
    public List<Integer> sceneCues() {
        List<Integer> r = new ArrayList<>();
        cues.forEach((k, c) -> {
            if (!c.scene.isEmpty()) {
                r.add(k);
            }
        });
        return r;
    }

    /** Go To Cue {Scenes}: opens the list of scenes; with a scene number ({Scenes} 2) goes to the cue that starts it. */
    private void goToScene(List<String> t) {
        List<Integer> sc = sceneCues();
        if (t.size() == 1) {
            displays.open(1, Displays.CUES);
            message = sc.isEmpty() ? "No scenes (Cue n Scene Enter)" : "Scenes: " + sc.size() + ", pick one: Go To Cue Scenes n Enter";
            return;
        }
        int n = (int) number(t, 1);
        if (n < 1 || n > sc.size()) {
            throw new IllegalArgumentException("no scene " + n);
        }
        goToCueFinish(List.of(), 0, list, sc.get(n - 1));
    }

    private void goToCueRun(List<String> t) {
        if (t.size() == 1 && (t.get(0).equals("OUT") || t.get(0).equals("0"))) {
            // every list: the master and every playback (Out also sends every parameter home)
            boolean out = t.get(0).equals("OUT");
            // a list in Solo Mode is left alone (Eos: Solo Mode pulls a list out of the others)
            if (!listProp(list, L_SOLO)) {
                cueOutMaster(Math.max(0, goToTime), out);
            }
            for (Playback p : others) {
                if (!listProp(p.list, L_SOLO)) {
                    p.cueOut(this, ++moveStamp, Math.max(0, goToTime), out);
                }
            }
            message = out ? "Go To Cue Out" : "Go To Cue 0";
            return;
        }
        if (t.size() == 3 && isNumber(t.get(0)) && t.get(1).equals("SLASH") && (t.get(2).equals("OUT") || t.get(2).equals("0"))) {
            int l = (int) number(t, 0);
            if (!lists.containsKey(l)) {
                throw new IllegalArgumentException("no cue list " + l);
            }
            boolean out = t.get(2).equals("OUT");
            cueOutList(l, out);
            message = "Go To Cue " + l + "/" + (out ? "Out" : "0");
            return;
        }
        int key;
        int i;
        int gl = list;
        if (t.isEmpty()) {
            if (current < 0) {
                throw new IllegalArgumentException("no active cue");
            }
            key = current;
            i = 0;
        } else if (t.get(0).equals("NEXT") || t.get(0).equals("LAST")) {
            Integer k = current < 0 ? (cues.isEmpty() ? null : cues.firstKey())
                    : t.get(0).equals("NEXT") ? cues.higherKey(current) : cues.lowerKey(current);
            if (k == null) {
                throw new IllegalArgumentException("no " + (t.get(0).equals("NEXT") ? "next" : "last") + " cue");
            }
            key = k;
            i = 1;
        } else {
            i = cueRef(t, 0);
            key = refKey;
            gl = refList;
        }
        goToCueFinish(t, i, gl, key);
    }

    private void goToCueFinish(List<String> t, int i, int gl, int key) {
        Cue c = lists.getOrDefault(gl, new TreeMap<>()).get(key);
        if (c == null) {
            throw new IllegalArgumentException("no cue " + (gl == 1 ? "" : gl + "/") + cueName(key));
        }
        Arrays.fill(nulled, false); // Go To Cue (any cue change) lifts Make Null
        if (goManual && gl == list) {
            // {Manual}: the master faders run the cue by hand
            prepare(key);
            manual = true;
            manualKey = key;
            armA = armB = true;
            fades.paused = false;
            message = "Go To Cue " + cueName(key) + ": Man";
            return;
        }
        if (goComplete) {
            // {Complete}: the cue and the follow / hang cues after it play as one fade to the last of them; every cue of the
            // chain still fires its links (macros, executes)
            TreeMap<Integer, Cue> cl = lists.get(gl);
            int guard = 0;
            while ((c.follow >= 0 || c.hang != -1) && cl.higherKey(key) != null && guard++ < 1000) {
                fireLinks(c, gl);
                key = cl.higherKey(key);
                c = cl.get(key);
            }
        }
        if (i < t.size() && t.get(i).equals("TIME")) {
            if (i + 1 >= t.size()) {
                runCueOnList(gl, key, -1, -1, 0, true); // the cue's own times and follow / hang
            } else {
                int up = time(t, i + 1), dn = up;
                if (i + 3 < t.size() && t.get(i + 2).equals("SLASH")) {
                    dn = time(t, i + 3);
                }
                runCueOnList(gl, key, up, dn, 0, false);
            }
        } else {
            if (goToTime < 0) {
                Cue gc = lists.get(gl).get(key); // Setup: Go To Cue Time = [Cue]: the cue's own time
                runCueOnList(gl, key, gc.up, gc.down, gc.delay, false);
            } else {
                runCueOnList(gl, key, goToTime, goToTime, 0, false);
            }
        }
        message = "Go To Cue " + (gl == 1 ? "" : gl + "/") + cueName(key)
                + (goAt < 1 ? " at " + Math.round(goAt * 100) : "") + (goMovesOnly ? " moves only" : "");
    }

    /** True when the fixture patched on channel {@code ch} has any parameter besides intensity. */
    static boolean multiParam(DeskEngine e, int ch) {
        FixtureType ft = e.fixture(ch);
        for (int q = 0; q < NP; q++) {
            if (ft.has(q)) {
                return true;
            }
        }
        return false;
    }

    /** Fan styles (Eos [Fan] softkeys); the style last chosen and the number of {Repeat} / {Cluster}; it stays for later fans. */
    static final List<String> FAN_STYLES = List.of("MIRROR", "MIRROROUT", "REVERSE", "RANDOM", "RANDCH", "CENTER", "REPEAT", "CLUSTER", "FORWARD");
    String fanStyle = "";
    int fanN;

    /** Cue Alerts: the clock (20 per second), the cue the last manual Go ran and when, and Learn Alert Time. */
    private long alertTicks, alertGoTick;
    private int alertCue = -1, alertList = -1;
    private boolean autoGoing;
    public boolean learnAlert;

    /** A manual Go of {@code next}: Learn Alert Time stores the time since the manual Go before into that cue; the timer restarts. */
    private void alertOnGo(int next) {
        if (autoGoing) {
            return; // a follow / hang is not a manual Go
        }
        if (learnAlert && alertCue >= 0 && alertList == list && cues.containsKey(alertCue)) {
            Cue pc = cues.get(alertCue);
            int t = (int) Math.min(MAX_TIME, (alertTicks - alertGoTick) / 2);
            if (pc.follow < 0 && pc.hang == -1 && t > 0) {
                pc.alert = t;
            }
        }
        alertCue = next;
        alertList = list;
        alertGoTick = alertTicks;
    }

    /** Learn Alert Time on / off ([Learn] {Learn Alert Time}). */
    private void toggleLearnAlert() {
        learnAlert = !learnAlert;
        tokens.clear();
        message = learnAlert ? "Learning Alerts After GO" : "Learn Alert Time off";
    }

    /**
     * The Alert column of the PSD for cue {@code key}: {state, tenths}. State 0 nothing, 1 the learned time, 2 learning (red, counting
     * up since the manual Go), 3 counting down, 4 under 5 s (gold), 5 reached 0 (green).
     */
    public int[] alertState(int key) {
        Cue c = viewCues().get(key);
        if (c == null) {
            return new int[] {0, 0};
        }
        boolean active = alertCue == key && alertList == viewList();
        int el = (int) Math.max(0, (alertTicks - alertGoTick) / 2);
        if (active && learnAlert) {
            return new int[] {2, el};
        }
        if (active && c.alert >= 0) {
            int left = c.alert - el;
            return left <= 0 ? new int[] {5, 0} : new int[] {left < 50 ? 4 : 3, left};
        }
        return c.alert >= 0 ? new int[] {1, c.alert} : new int[] {0, 0};
    }

    /** Live / Blind Summary {Preview}: the intensities of another cue show under the live values. Off, or the cue key (-1 = none yet). */
    public boolean previewOn;
    public int previewKey = -1;

    /** The preview cue's intensity (0-100) of channel {@code ch}, or -1 when no cue is being previewed. */
    public int previewLevel(int ch) {
        TreeMap<Integer, Cue> cs = viewCues();
        return previewOn && previewKey >= 0 && cs.containsKey(previewKey) ? Math.round(trackedLevel(cs, previewKey, ch)) : -1;
    }

    private Integer previewStep(String which) {
        TreeMap<Integer, Cue> cs = viewCues();
        int cur = viewCurrent();
        return switch (which) {
            case "PREVIOUS" -> cur < 0 ? null : cs.lowerKey(cur);
            case "PENDING" -> viewList() == list ? pending() : cur < 0 ? (cs.isEmpty() ? null : cs.firstKey()) : cs.higherKey(cur);
            case "NEXT" -> previewKey < 0 ? previewStep("PENDING") : cs.higherKey(previewKey);
            default -> previewKey < 0 ? previewStep("PREVIOUS") : cs.lowerKey(previewKey);
        };
    }

    private void previewSet(String which) {
        Integer k = previewStep(which);
        if (k == null) {
            message = "Preview: no " + label(which).toLowerCase() + " cue";
            return;
        }
        previewKey = k;
        message = "Preview Cue " + cueName(k);
    }

    /** The keys of Preview mode: {Preview}, {Previous}, {Pending}, [Next] / [Last] and a cue number. True when the key was used. */
    private boolean previewKeys(String k) {
        boolean line = tokens.size() >= 1 && tokens.get(0).equals("PREVIEW");
        switch (k) {
            case "PREVIEW" -> {
                if (tableView) {
                    message = "Preview is only in Live / Blind Summary";
                } else if (previewOn && tokens.isEmpty()) {
                    tokens.add("PREVIEW"); // back on the line: Previous, Pending, Next, Last or a cue number follow
                    message = "Preview: {Previous} {Pending} [Next] [Last] or a cue number";
                } else if (previewOn && tokens.size() == 1 && line) {
                    previewOn = false;
                    previewKey = -1;
                    tokens.clear();
                    message = "Preview off";
                } else {
                    previewOn = true;
                    tokens.clear();
                    tokens.add("PREVIEW");
                    message = "Preview: {Previous} {Pending} [Next] [Last] or a cue number";
                }
                return true;
            }
            case "PREVIOUS", "PENDING" -> {
                if (!previewOn) {
                    return false;
                }
                tokens.clear();
                previewSet(k);
                return true;
            }
            case "NEXT", "LAST" -> {
                if (previewOn && line && tokens.size() == 1) {
                    tokens.clear();
                    previewSet(k);
                    return true;
                }
            }
            case "ENTER" -> {
                if (line && tokens.size() >= 2) {
                    int i = tokens.get(1).equals("CUE") ? 2 : 1;
                    try {
                        int key = cueKey(tokens, i);
                        tokens.clear();
                        if (viewCues().containsKey(key)) {
                            previewKey = key;
                            message = "Preview Cue " + cueName(key);
                        } else {
                            message = "Preview: no cue " + cueName(key);
                        }
                    } catch (IllegalArgumentException x) {
                        tokens.clear();
                        message = "Error: " + x.getMessage();
                    }
                    return true;
                }
            }
            case "ESC", "CLR" -> {
                if (previewOn && line && tokens.size() == 1) {
                    previewOn = false;
                    previewKey = -1;
                    tokens.clear();
                    message = "Preview off";
                    return true;
                }
            }
            default -> { }
        }
        return false;
    }

    /** Fires what a cue links to when it runs: its macro, the cue it executes and the snapshot. */
    private void fireLinks(Cue c, int l) {
        g3.inSeq = false;
        fireExecutes(c, l);
    }

    /** Every intensity fades to 0 in {@code tenths}; parameters go home (Cue Out) or stay where they are (Cue 0, Back). */
    void fadeAllOut(Fades f, int tenths, boolean paramsHome) {
        int tk = tenths * 2;
        for (int i = 0; i < CHANNELS; i++) {
            if (f.out[i] > 0.001F || f.targetI(i) > 0.001F) {
                f.moveI(i, 0, 0, tk, -1);
            }
            for (int q = 0; q < NP; q++) {
                if (paramsHome) {
                    int hv = g3.homeValue(i, q);
                    if (Math.abs(f.targetP(i, q) - hv) > 0.001F) {
                        f.moveP(i, q, hv, 0, tk);
                    }
                } else {
                    f.holdP(i, q);
                }
            }
        }
        f.paused = false;
        fadeTicks = Math.max(1, tk);
    }

    /** Stop/Back: holds a running fade, otherwise goes back one cue. */
    public void stopBack() {
        stopBack(false);
    }

    /** {@code cut}: Shift & Stop/Back goes back in no time. */
    public void stopBack(boolean cut) {
        if (manual) {
            manual = false;
            manualKey = -1;
            message = "Manual crossfade cancelled";
            return;
        }
        if (fading() && !fades.paused && !cut) {
            fades.paused = true;
            message = "Fade held";
            return;
        }
        autoGoAt = -1;
        Integer prev = current < 0 ? null : cues.lowerKey(current);
        int bt = cut ? 0 : Math.max(0, backTime);
        boolean backCue = !cut && backTime < 0; // Setup: Back Time = [Cue]: the destination cue's own time
        if (prev == null) {
            switch (backFromFirst(list)) {
                case 0 -> message = "Back: no previous cue";
                case 2 -> {
                    if (cues.isEmpty() || current < 0) {
                        message = "Back: no previous cue";
                    } else {
                        if (backCue) {
                            fadeTo(cues.lastKey());
                        } else {
                            fadeTo(cues.lastKey(), bt, bt, 0);
                        }
                        message = "Back to Cue " + list + "/" + cueName(cues.lastKey());
                    }
                }
                case 3 -> releaseMaster();
                default -> {
                    // Eos: Back with nothing before the cue is a fade to Cue Out (every intensity to 0 in the back time)
                    cueOutMaster(bt, false);
                    message = "Back: Cue Out";
                }
            }
            return;
        }
        if (backCue) {
            fadeTo(prev);
        } else {
            fadeTo(prev, bt, bt, 0);
        }
        message = "Back to Cue " + list + "/" + cueName(prev) + (cut ? " (cut)" : "");
    }

    /** Makes list {@code n} the one on the master playback. */
    public void useList(int n) {
        viewList = -1;
        if (n != list) {
            list = n;
            cues = lists.computeIfAbsent(n, k -> new TreeMap<>());
            current = -1;
        }
    }

    /** Cue numbers are kept in thousandths (0.001 - 9999.999); printed without trailing zeros: 5, 5.5, 5.05, 5.001. */
    public static String cueName(int thousandths) {
        int f = thousandths % 1000;
        if (f == 0) {
            return Integer.toString(thousandths / 1000);
        }
        String fs = String.format("%03d", f);
        while (fs.endsWith("0")) {
            fs = fs.substring(0, fs.length() - 1);
        }
        return thousandths / 1000 + "." + fs;
    }

    /** One step of a cue number: 1 for a whole number, .1, .01 or .001 for the last decimal it has, in thousandths. */
    public static int cueStep(int thousandths) {
        return thousandths % 1000 == 0 ? 1000 : thousandths % 100 == 0 ? 100 : thousandths % 10 == 0 ? 10 : 1;
    }

    /** Fader select button: selects the submaster's channels and puts "Sub n" on the command line. */
    public void selectSub(int s) {
        List<Integer> ch = new ArrayList<>();
        for (int i = 0; i < CHANNELS; i++) {
            if (subContent[s][i] != 0) {
                ch.add(i);
            }
        }
        selection = ch.stream().mapToInt(Integer::intValue).toArray();
        tokens.clear();
        tokens.add("SUB");
        tokens.add(Integer.toString(s + 1));
        message = "Sub " + (s + 1) + ": " + selection.length + " ch selected";
    }

    /** Fader Config: makes the selected channels the submaster's contents, at their current levels (full where at zero). */
    public void assignSub(int s) {
        if (selection.length == 0) {
            message = "Select channels first, then tap Chans to assign them to fader " + (s + 1);
            return;
        }
        java.util.Arrays.fill(subContent[s], (byte) 0);
        for (int ch : selection) {
            int lv = Math.round(base(ch));
            subContent[s][ch] = (byte) (lv > 0 ? lv : 100);
        }
        message = "Fader " + (s + 1) + ": " + selection.length + " ch assigned";
    }

    /** Level wheel: raises or lowers the selected channels by {@code delta} percent. */
    public void wheel(int delta) {
        wheelPos += delta;
        for (int ch : selection) {
            prog[ch] = Math.max(0, Math.min(100, Math.round(base(ch)) + delta));
        }
        if (selection.length > 0) {
            message = "Wheel: " + selection.length + " ch @ " + prog[selection[0]];
        }
    }

    /** Sub bump timing (Eos [Sub] n [Time] up [Time] dwell [Time] down, tenths; dwell -1 = hold while pressed), and the
     * running envelope's start tick (-1 none). */
    public final int[] subUp = new int[SUBS], subDwell = new int[SUBS], subDown = new int[SUBS];
    public final long[] subEnvAt = newMinusL(SUBS);
    private long subTicks;

    static long[] newMinusL(int n) {
        long[] a = new long[n];
        Arrays.fill(a, -1);
        return a;
    }

    /** A sub's effective level: a running bump envelope, else full while bumped, else its fader. */
    public int subEff(int s) {
        if (subEnvAt[s] >= 0) {
            long t = subTicks - subEnvAt[s];
            int up = subUp[s] * 2, dw = Math.max(0, subDwell[s]) * 2, dn = subDown[s] * 2;
            float v;
            if (t < up) {
                v = up == 0 ? 100 : 100F * t / up;
            } else if (subDwell[s] < 0 && subBump[s] || t < up + dw) {
                v = 100;
            } else {
                long td = subDwell[s] < 0 ? t - up : t - up - dw;
                v = dn == 0 ? 0 : 100 - 100F * td / dn;
            }
            return Math.max(subLevel[s], Math.round(Math.max(0, Math.min(100, v))));
        }
        return subBump[s] ? 100 : subLevel[s];
    }

    public boolean subTimed(int s) {
        return subUp[s] > 0 || subDwell[s] != 0 || subDown[s] > 0;
    }

    /** A bump press: a timed sub runs its envelope; otherwise the bump flashes / latches as before. */
    /** S3: what a sub's button does (Bump mode 0 and Solo 1 flash it; the others are the Eos button options). */
    public static final String[] SUB_BTN = {"Bump", "Solo", "Off", "Assert", "Grp Sel", "Freeze", "Release", "FX On/Off", "Mark NPs", "Macro"};
    /** Subs whose effects the button started by hand ({Start Stop Effect}). */
    public final boolean[] subFxForce = new boolean[SUBS];

    /** A press of sub s's button: the function chosen in the Sub List. */
    public void subButton(int s) {
        int mode = Math.max(0, Math.min(SUB_BTN.length - 1, subBumpMode[s]));
        switch (mode) {
            case 0, 1 -> bump(s);
            case 2 -> { }
            case 3, 8 -> {
                // Assert: the sub's parameters take control again (position, colour, beam); Mark NPs: only on channels at 0
                int n = 0;
                for (int ch = 0; ch < CHANNELS; ch++) {
                    for (int q = 0; q < NP; q++) {
                        int v = sp(s)[ch * NP + q];
                        if (v >= 0 && (mode == 3 || Math.round(output(ch)) <= 0)) {
                            fades.snapP(ch, q, v);
                            n++;
                        }
                    }
                }
                message = "Sub " + (s + 1) + (mode == 3 ? " asserted: " : " marked: ") + n + " values";
            }
            case 4 -> selectSub(s);
            case 5 -> {
                if (fx.frozen(-(s + 1))) {
                    fx.thaw(-(s + 1));
                } else {
                    fx.freeze(-(s + 1));
                }
                message = "Sub " + (s + 1) + " effects " + (fx.frozen(-(s + 1)) ? "frozen" : "running");
            }
            case 6 -> {
                setSub(s, 0);
                subBump[s] = false;
                subEnvAt[s] = -1;
                subFxForce[s] = false;
                message = "Sub " + (s + 1) + " released";
            }
            case 7 -> {
                subFxForce[s] = !subFxForce[s];
                message = "Sub " + (s + 1) + " effects " + (subFxForce[s] ? "started" : "stopped");
            }
            default -> {
                if (subMacro[s] > 0 && macros.containsKey(subMacro[s])) {
                    startMacro(subMacro[s]);
                    message = "Sub " + (s + 1) + " macro " + subMacro[s];
                } else {
                    message = "Sub " + (s + 1) + ": no macro set";
                }
            }
        }
    }

    public void bump(int s) {
        if (subMacro[s] > 0 && macros.containsKey(subMacro[s])) {
            startMacro(subMacro[s]); // M4: a sub's button can fire a macro
        }
        if (subTimed(s)) {
            subEnvAt[s] = subTicks;
            subBump[s] = true;
        } else {
            subBump[s] = !subBump[s];
        }
    }

    private final int[] subSneakTo = newMinus(SUBS);
    private final float[] subSneakStep = new float[SUBS];

    /** Moves the sub levels that are sneaking one tick on. */
    private void tickSubSneak() {
        for (int s = 0; s < SUBS; s++) {
            if (subSneakTo[s] >= 0) {
                int d = subSneakTo[s] - subLevel[s];
                if (Math.abs(d) <= subSneakStep[s]) {
                    subLevel[s] = subSneakTo[s];
                    subSneakTo[s] = -1;
                } else {
                    subLevel[s] += (int) Math.signum(d) * Math.max(1, Math.round(subSneakStep[s]));
                }
            }
        }
    }

    public void setSub(int s, int level) {
        subSneakTo[s] = -1;
        subLevel[s] = Math.max(0, Math.min(100, level));
        subHome[s] = true;
    }

    /** S9: where each sub's fader really is (a hand moved it there); a sub set by a command, a macro or a sneak is somewhere else
     * until the fader is moved: its bump LED blinks until then ("needs homing"). */
    public final int[] subFaderPos = new int[SUBS];
    private final boolean[] subHome = new boolean[SUBS];

    /** A fader moved by hand. */
    public void moveSubFader(int s, int level) {
        setSub(s, level);
        subFaderPos[s] = subLevel[s];
        subHome[s] = false;
    }

    /** S9: the sub's level is not where its fader is. */
    public boolean subNeedsHoming(int s) {
        return subHome[s] && subLevel[s] != subFaderPos[s];
    }

    public boolean anySubHoming() {
        for (int s = 0; s < SUBS; s++) {
            if (subNeedsHoming(s)) {
                return true;
            }
        }
        return false;
    }

    /**
     * SD-1 faders are not motorised (Element 2 and the non-motorised Eos fader wings): where each of the forty physical faders
     * really is. A page or bank change (Fader Mode Switch), a snapshot, a command or a Load can leave a fader somewhere other than
     * the level of what it now runs: Eos then shows an arrow on the fader status display (Eos manual p.369-370, up: raise the
     * fader to match, down: lower it) and the fader does nothing until it reaches, or passes through, that level; from there on
     * it controls it. The SD-X has motorised faders: they move to the level, so this never applies there.
     */
    public final int[] faderPhys = new int[FADERS];
    /** The desk has motorised faders (SD-X): a fader always sits at its level and every move takes effect. Not saved. */
    public boolean motorized;

    /** The level of what physical fader i runs now (channel fader or sub / playback / palette fader), 0 for an unused fader. */
    public int faderTarget(int i) {
        int ch = faderChannel(i);
        if (ch >= 0) {
            return chanFader[ch];
        }
        int s = faderSub(i);
        return s >= 0 ? subLevel[s] : 0;
    }

    /** Where physical fader i is: its level on the SD-X, the hand's position on the SD-1. */
    public int faderPos(int i) {
        return motorized ? faderTarget(i) : faderPhys[i];
    }

    /** +1: the level is above the fader (raise it to match), -1: below (lower it), 0: the fader is in control. Never on the SD-X. */
    public int faderMismatch(int i) {
        if (motorized || faderChannel(i) < 0 && faderSub(i) < 0) {
            return 0;
        }
        return Integer.signum(faderTarget(i) - faderPhys[i]);
    }

    /**
     * A hand moves physical fader i to v. Motorised (SD-X): the level follows at once. SD-1: the fader moves, and its level
     * follows only if the move reaches or passes through the current level (the fader picks it up there).
     */
    public void handFader(int i, int v) {
        v = Math.max(0, Math.min(100, v));
        int from = faderPos(i), t = faderTarget(i);
        faderPhys[i] = v;
        if (!motorized && (t < Math.min(from, v) || t > Math.max(from, v))) {
            message = "Fader " + (i + 1) + " at " + v + "%, level " + t + "%: " + (t > v ? "raise" : "lower") + " it to match";
            return;
        }
        int ch = faderChannel(i), s = faderSub(i);
        if (ch >= 0) {
            chanFader[ch] = v;
        } else if (s >= 0) {
            moveSubFader(s, v);
        }
    }

    /** Puts every physical fader at the level it runs (shows saved before the SD-1 knew where its faders were). */
    public void faderPhysFromLevels() {
        for (int i = 0; i < FADERS; i++) {
            faderPhys[i] = faderTarget(i);
        }
    }

    // ---- command line ----

    private static String commandLineOf(List<String> t) {
        StringBuilder sb = new StringBuilder();
        for (String x : t) {
            sb.append(sb.isEmpty() ? "" : " ").append(label(x));
        }
        return sb.toString();
    }

    public String commandLine() {
        StringBuilder sb = new StringBuilder();
        for (String t : tokens) {
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(label(t));
        }
        if (staging) {
            sb.append(sb.isEmpty() ? "" : " ").append("Staging Mode");
        }
        return sb.toString();
    }

    public static String label(String t) {
        if (t.startsWith("PARAM")) {
            int q = Integer.parseInt(t.substring(5));
            return q == INT ? "Intensity" : PARAMS[q];
        }
        return switch (t) {
            case "CHAN" -> "Chan";
            case "LIST" -> "Cue List";
            case "AT" -> "@";
            case "THRU" -> "Thru";
            case "FULL" -> "Full";
            case "OUT" -> "Out";
            case "PLUS" -> "+";
            case "MINUS" -> "-";
            case "REC" -> "Record";
            case "CUE" -> "Cue";
            case "TIME" -> "Time";
            case "SUB" -> "Sub";
            case "DEL" -> "Delete";
            case "GROUP" -> "Group";
            case "COPY" -> "Copy To";
            case "MOVE" -> "Move To";
            case "SNEAK" -> "Sneak";
            case "TAB" -> "Tab";
            case "QUERY" -> "Query";
            case "RECALL" -> "Recall From";
            case "BLOCK" -> "Block";
            case "IBLOCK" -> "Intensity Block";
            case "SNAPSHOT" -> "Snapshot";
            case "PROPORTION" -> "Proportion";
            case "GMEXEMPT" -> "GM Exempt";
            case "INVPAN" -> "Invert Pan";
            case "INVTILT" -> "Invert Tilt";
            case "SWAPPT" -> "Swap P/T";
            case "LDFLAGS" -> "LD Flags";
            case "UNPATCH" -> "Unpatch";
            case "ASSERT" -> "Assert";
            case "FAN" -> "Fan";
            case "PATH" -> "Path";
            case "PART" -> "Part";
            case "LABEL" -> "Label";
            case "TRACE" -> "Trace";
            case "ODD" -> "Odd";
            case "EVEN" -> "Even";
            case "REVERSE" -> "Reverse";
            case "OFFSET" -> "Offset";
            case "INSBEFORE" -> "Insert Before";
            case "REMDIM" -> "Rem Dim";
            case "GOTOCUE" -> "Go To Cue";
            case "LINK" -> "Link/Loop";
            case "RATE" -> "Rate";
            case "CURVE" -> "Curve";
            case "ALLFADE" -> "AF/MF";
            case "SCENE" -> "Scene";
            case "EXECUTE" -> "Execute";
            case "NOTE" -> "Note";
            case "MANUAL" -> "Manual";
            case "TIMEDIS" -> "Time Disable";
            case "SCENEEND" -> "Scene End";
            case "MOVESONLY" -> "Moves Only";
            case "USEMARKS" -> "Use Marks";
            case "MINUSLINKS" -> "Minus Links";
            case "PREVIEW" -> "Preview";
            case "COPYDMX" -> "DMX";
            case "COPYABS" -> "From Absolute";
            case "COPYLIVE" -> "Live";
            case "NOTESONLY" -> "Notes Only";
            case "SCENEONLY" -> "Scene Only";
            case "CENTER" -> "Center";
            case "REPEAT" -> "Repeat";
            case "CLUSTER" -> "Cluster";
            case "RANDCH" -> "Random Channels";
            case "FORWARD" -> "Forward";
            case "LEARNALERT" -> "Learn Alert Time";
            case "ALERTTIME" -> "Alert Time";
            case "PREVIOUS" -> "Previous";
            case "PENDING" -> "Pending";
            case "COMPLETE" -> "Complete";
            case "GTCMANUAL" -> "Manual";
            case "SCENES" -> "Scenes";
            case "SINGLEPARAM" -> "Single Param";
            case "MULTIPARAM" -> "Multi Param";
            case "ABCLEAN" -> "Autoblock Clean";
            case "PARTITION" -> "Partition";
            case "LISTSOLO" -> "Solo Mode";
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
            case "NOTEKEY" -> "Note";
            case "CUTGO" -> "Cut Go";
            case "CUTBACK" -> "Cut Back";
            case "HILITE" -> "Highlight";
            case "CAPTURE" -> "Capture";
            case "CAPTUREEN" -> "Capture Enable";
            case "ADDRESS" -> "Address";
            case "MAKEMAN" -> "Make Manual";
            case "MAKENULL" -> "Make Null";
            case "MIRRORIN" -> "Mirror In";
            case "MIRROROUT" -> "Mirror Out";
            case "MIRROR" -> "Mirror";
            case "MAKEABS" -> "Make Absolute";
            case "ABSOLUTE" -> "Absolute";
            case "MEDONE" -> "Done";
            case "PREHEAT" -> "Preheat";
            case "MEDEL" -> "Delete Step";
            case "LOOPB" -> "Loop Begin";
            case "LOOPE" -> "Loop End";
            case "WAITK" -> "Wait";
            case "BPM" -> "BPM";
            case "LOCKED" -> "Locked";
            case "BYTYPE" -> "By Type";
            case "LEVEL" -> "Level";
            case "INSAFTER" -> "Insert After";
            case "REORDER" -> "Reorder";
            case "RANDOM" -> "Random";
            case "PARK" -> "Park";
            case "MACRO" -> "Macro";
            case "LEARN" -> "Learn";
            case "EFFECT" -> "Effect";
            case "RECONLY" -> "Record Only";
            case "UPDATE" -> "Update";
            case "QONLY" -> "Cue Only";
            case "MARK" -> "Mark";
            case "DELAY" -> "Delay";
            case "FOLLOW" -> "Follow";
            case "HANG" -> "Hang";
            case "SLASH" -> "/";
            case "IP" -> "Int Palette";
            case "FP" -> "Focus Palette";
            case "CP" -> "Color Palette";
            case "BP" -> "Beam Palette";
            case "PRESET" -> "Preset";
            default -> Extra.KEYS.containsKey(t) ? Extra.KEYS.get(t)[0].replace("\n", " ") : t;
        };
    }

    public static boolean isNumberToken(String t) {
        return isNumber(t);
    }

    static boolean isNumber(String t) {
        return !t.isEmpty() && (Character.isDigit(t.charAt(0)) || t.charAt(0) == '.');
    }

    /** Presses one key of the command keypad, the screens' softkeys or the playback. */
    public void key(String k) {
        if (staging && !inStage && labelTarget.isEmpty()) {
            stagedKey(k);
        } else {
            key0(k);
        }
        linkAbout();
        if (k.equals("UPDATE") && tokens.size() == 1 && tokens.get(0).equals("UPDATE") && !inMacro) {
            g3.updateKey(); // the Update dialog: what the update will touch
        }
    }

    private void key0(String k) {
        if (!labelTarget.isEmpty()) {
            labelKey(k);
            return;
        }
        if (shift) {
            shift = false;
            k = switch (k) {
                case "CLR" -> "ESC";
                case "UNDO" -> "REDO";
                case "NEXT" -> "SHNEXT";
                case "LAST" -> "SHLAST";
                case "BLOCK" -> "IBLOCK";
                case "DELAY" -> "FOLLOW".equals(prevKey) && !tokens.isEmpty() && tokens.get(tokens.size() - 1).equals("FOLLOW") ? "HANGSWAP" : "FOLLOW";
                case "SNEAK" -> "UNMANUAL";
                case "HILITE" -> "SHHILITE";
                case "FULL" -> "FLASH";
                case "SELACT" -> "SELNSUB";
                case "OUT" -> "FLASHOUT";
                case "PLUS" -> "PLUSP";
                case "MINUS" -> "MINUSP";
                case "ABOUT" -> "SEARCH";
                case "ENTER" -> "REPOST";
                case "LABEL" -> "NOTEKEY";
                case "GO" -> "CUTGO";
                case "BACK" -> "CUTBACK";
                case "UPDATE" -> "QUICKSAVE";
                case "AT" -> "LASTCHANS";
                case "TAB" -> "CLEARTABS";
                case "STAGE" -> "STAGECLR";
                case "FORMAT" -> blind && format ? "SHEETINT" : "FORMAT"; // Eos: [Shift] & [Format] in the Blind Spreadsheet: intensity only
                case "FLEXI" -> "FLEXIALL";
                case "DISPLAYS" -> "LIMEXP"; // [Shift] & [Displays]: Magic Sheet Limited Expand Mode
                default -> k;
            };
        }
        if (g3.key(k) || g4.key(k) || g5.key(k) || g5b.key(k) || gap2Key(k)) {
            return;
        }
        if (tempLoad >= 0) {
            if (k.equals("ENTER")) {
                // T9: palettes typed on the line count too: [Load] [Preset] 1 [Preset] 2 [Enter]
                try {
                    for (int i = 0; i + 1 < tokens.size(); i += 2) {
                        if (palKind(tokens.get(i)) >= 0 && isNumber(tokens.get(i + 1))) {
                            tempAdd(palKind(tokens.get(i)), tnum(tokens, i + 1));
                        }
                    }
                    tokens.clear();
                    finishTempLoad();
                } catch (IllegalArgumentException x) {
                    message = "Error: " + x.getMessage();
                    tempLoad = -1;
                    tempItems.clear();
                }
                return;
            }
            if (k.equals("ESC") || k.equals("CLR")) {
                tempLoad = -1;
                tempItems.clear();
                message = "Load cancelled";
                return;
            }
        }
        prevKey = lastKey;
        lastKey = k;
        if (remDim && remDimLive && !k.equals("NEXT") && !k.equals("LAST") && !k.equals("REMDIM") && !k.equals("SHIFT")) {
            remDim = false; // any other key ends Rem Dim mode, leaving the levels as they are
        }
        if (previewKeys(k)) {
            return;
        }
        if (aboutArm) {
            // [About] held with a modifier key: Live, Address, Park, Part, Cue, Mark, Label, Time, Path; Next / Last change channel
            String am = switch (k) {
                case "LIVE" -> "LIVE";
                case "ADDRESS" -> "ADDRESS";
                case "PARK" -> "PARK";
                case "PART" -> "PART";
                case "CUE" -> "CUE";
                case "MARK" -> "MARK";
                case "LABEL" -> "LABEL";
                case "TIME" -> "TIME";
                case "PATH" -> "PATH";
                default -> "";
            };
            if (!am.isEmpty()) {
                if (am.equals(aboutMode) && aboutLatched) {
                    aboutLatched = false; // a third tap lets go
                    aboutMode = "";
                } else if (am.equals(aboutMode)) {
                    aboutLatched = true; // a second tap latches it
                } else {
                    aboutMode = am;
                    aboutLatched = false;
                }
                message = aboutMode.isEmpty() ? "" : "About " + label(am) + (aboutLatched ? " (latched)" : "");
                return;
            }
            if ((k.equals("NEXT") || k.equals("LAST")) && aboutCh >= 0) {
                int[] view = flexiChans();
                int idx = -1;
                for (int j = 0; j < view.length; j++) {
                    idx = view[j] == aboutCh ? j : idx;
                }
                if (view.length > 0) {
                    aboutCh = view[Math.floorMod(idx + (k.equals("NEXT") ? 1 : -1), view.length)];
                    selection = new int[] {aboutCh};
                }
                return;
            }
            aboutArm = false;
            if (!aboutLatched) {
                aboutMode = "";
            }
        }
        if (searchOn) {
            switch (k) {
                case "ENTER", "ESC" -> {
                    searchOn = false;
                    message = "";
                }
                case "BKSP", "CLR" -> searchText = searchText.isEmpty() ? "" : searchText.substring(0, searchText.length() - 1);
                case "SHIFT" -> { }
                default -> searchText += k.length() == 1 ? k : label(k).toLowerCase().replace("\n", " ");
            }
            if (searchOn) {
                message = "Search: " + searchText;
            }
            return;
        }
        if (checkMode != 0 && !k.equals("NEXT") && !k.equals("LAST") && !k.equals("SHIFT")) {
            endCheck();
        }
        if (helpNext && !k.equals("HELP")) {
            // [Help] then a key: its name, what it does and how it is used (the key does not run)
            helpNext = false;
            aboutCh = -1;
            aboutTarget = "HELP " + k;
            displays.open(1, Displays.ABOUT);
            message = "Help: " + DeskLayout.keyLabel(k).replace("\n", " ");
            return;
        }
        if (curveEdit >= 0 && k.equals("MEDONE")) {
            message = "Curve " + curveEdit + " editor closed";
            curveEdit = -1;
            tokens.clear();
            softPage = 0;
            return;
        }
        if (fxEdit >= 0 && k.equals("MEDONE")) {
            message = "Effect " + fxEdit + " editor closed";
            fxEdit = -1;
            tokens.clear();
            softPage = 0;
            return;
        }
        if (macroEdit >= 0) {
            List<String> steps = macros.computeIfAbsent(macroEdit, x -> new ArrayList<>());
            macroCursor = Math.max(0, Math.min(macroCursor, steps.size()));
            switch (k) {
                case "MEDONE" -> {
                    message = "Macro " + macroEdit + ": " + steps.size() + " steps";
                    macroEdit = -1;
                }
                case "MEDEL" -> {
                    if (macroCursor < steps.size()) {
                        steps.remove(macroCursor);
                    }
                }
                case "LAST" -> macroCursor = Math.max(0, macroCursor - 1);
                case "NEXT" -> macroCursor = Math.min(steps.size(), macroCursor + 1);
                case "MORESK" -> softPage = (softPage + 1) % DeskLayout.MACRO_PAGES.length;
                case "SHIFT" -> { }
                default -> {
                    steps.add(macroCursor, k);
                    macroCursor++;
                }
            }
            return;
        }
        if (k.equals(".") && autoTab >= 0 && tokens.isEmpty()) {
            // [Tab] n opened at once, then [.]: the number comes back for an instance (Tab 20.2)
            tokens.add("TAB");
            tokens.add(autoTab + ".");
            autoTab = -1;
            return;
        }
        autoTab = -1;
        if (k.equals("HELP")) {
            helpNext = !helpNext;
            message = helpNext ? "Help: press any key" : "";
            return;
        }
        if (k.equals("ESC") && !inMacro && !macroRuns.isEmpty()) {
            macroRuns.clear(); // Escape stops a running macro
            message = "Macro stopped";
        }
        if (learning >= 0 && !k.equals("LEARN") && !MACRO_UNLEARNED.contains(k)) {
            macros.computeIfAbsent(learning, x -> new ArrayList<>()).add(k);
        }
        if (confirmLine != null && !k.equals("ENTER")) {
            confirmLine = null;
        }
        if (undoPending && !k.equals("ENTER") && !k.equals("UNDO") && !k.startsWith("SK")) {
            undoPending = false;
            undoConfirm = false;
            undoCount = 0;
            message = "";
            closeUndoHistory();
        }
        // a number on an empty line posts "Chan" (the keypad selects channels by default)
        if (k.length() == 1 && Character.isDigit(k.charAt(0)) && tokens.isEmpty() && !patchMode) {
            tokens.add("CHAN");
        }
        if (k.equals("LABEL") && tokens.size() > 1 && tokens.get(tokens.size() - 1).equals("LABEL")) {
            // [Label] [Label] clears the label of the target on the line
            List<String> t = new ArrayList<>(tokens.subList(0, tokens.size() - 1));
            tokens.clear();
            try {
                startLabel(t);
                String what = labelTarget;
                labelBuf = "";
                labelKey("ENTER");
                if (what.startsWith("CHAN ") || what.startsWith("GROUP ") || what.startsWith("SUB ") || what.startsWith("MACRO ") || what.startsWith("LIST ")
                        || palKind(what.split(" ")[0]) >= 0) {
                    labels.remove(what);
                }
                message = "Label cleared: " + commandLineOf(t);
            } catch (IllegalArgumentException x) {
                labelTarget = "";
                message = "Error: " + x.getMessage();
            }
            return;
        }
        if (!tokens.isEmpty() && tokens.get(tokens.size() - 1).equals(k) && (k.equals("REC") || k.equals("COPY") || k.equals("RECALL"))) {
            // [Record][Record] = Record Only, [Copy To][Copy To] = Move To, [Recall From][Recall From] = Recall From Cue
            switch (k) {
                case "REC" -> tokens.set(tokens.size() - 1, "RECONLY");
                case "COPY" -> tokens.set(tokens.size() - 1, "MOVE");
                default -> tokens.add("CUE");
            }
            return;
        }
        if (!k.equals("DATA")) {
            dataTemp = false; // [Data] shows the data only until the next key
        }
        if (tokens.size() == 1 && tokens.get(0).equals(k) && TARGET_LISTS.containsKey(k)) {
            // a target key pressed twice opens its list: [Group] [Group], [Sub] [Sub], [Macro] [Macro], ...
            tokens.clear();
            displays.openAuto(1, TARGET_LISTS.get(k));
            syncMode();
            return;
        }
        if (k.equals("DEL") && tokens.isEmpty() && displays.showing(Displays.FILE)) {
            fileRequest = "DEL"; // [Delete] on the selected show in File > Open
            return;
        }
        switch (k) {
            case "SHIFT" -> {
                shift = true;
                return;
            }
            case "FLEXI", "FLEXIALL" -> {
                flexiKey(k.equals("FLEXIALL"));
                return;
            }
            case "MORESK" -> {
                softPage = (softPage + 1) % DeskLayout.pages(this).length;
                message = "Softkeys page " + (softPage + 1);
            }
            case "REDO" -> {
                if (redo.isEmpty()) {
                    message = "Nothing to redo";
                } else {
                    CompoundTag now = new CompoundTag();
                    save(now, true);
                    undo.push(now);
                    List<String> keepRedo = new ArrayList<>(histRedo);
                    load(redo.pop());
                    histRedo.clear();
                    histRedo.addAll(keepRedo);
                    if (!histRedo.isEmpty()) {
                        histRedo.remove(histRedo.size() - 1); // the loaded state lists it again
                    }
                    tokens.clear();
                    message = "Redone";
                }
            }
            case "REMDIM" -> {
                if (tokens.isEmpty() && remDim) {
                    // pressed again: the stage goes back to how it was
                    System.arraycopy(remDimSaved, 0, prog, 0, CHANNELS);
                    remDim = false;
                    message = "Rem Dim off";
                } else {
                    tokens.add("REMDIM");
                }
            }
            case "FULL" -> {
                if (!tokens.isEmpty() && tokens.get(tokens.size() - 1).equals("FULL")) {
                    // [Full] [Full] sets full and ends the command
                    execute();
                } else {
                    if (tokens.isEmpty() || selectionLine()) {
                        tokens.add("AT");
                    }
                    tokens.add("FULL");
                }
            }
            case "OUT", "LEVEL" -> {
                // self-terminating after a channel selection, as on Eos
                boolean sel = tokens.isEmpty() || selectionLine();
                boolean afterAt = !tokens.isEmpty() && tokens.get(tokens.size() - 1).equals("AT");
                if (sel) {
                    tokens.add("AT");
                }
                tokens.add(k.equals("OUT") ? "OUT" : Integer.toString(levelKey));
                if (sel || afterAt && tokens.stream().allMatch(x -> isSelectionToken(x) || x.equals("AT") || x.equals("OUT") || isNumber(x))) {
                    execute();
                }
            }
            case "AT" -> {
                if (tokens.isEmpty() && learnFx >= 0 && learnDiscrete) {
                    learnAdd(System.currentTimeMillis());
                } else if (!tokens.isEmpty() && tokens.get(tokens.size() - 1).equals("AT") && selectionLine0()) {
                    // [At] [At] = [Level]
                    tokens.remove(tokens.size() - 1);
                    key("LEVEL");
                } else {
                    tokens.add("AT");
                }
            }
            case "CAPTURE" -> {
                if (!tokens.isEmpty() && tokens.get(tokens.size() - 1).equals("CAPTURE")) {
                    // [Capture] [Capture] [Enter]: Capture Enable, every later manual change is captured
                    tokens.set(tokens.size() - 1, "CAPTUREEN");
                    return;
                }
                if (tokens.isEmpty() && selection.length == 0 || !tokens.isEmpty() && !selectionLine()) {
                    tokens.add("CAPTURE");
                    return;
                }
                int[] sel = tokens.isEmpty() ? selection : parseSelection(new ArrayList<>(tokens));
                tokens.clear();
                // a mixed selection: the first press releases all, the next one captures all
                boolean all = Arrays.stream(sel).allMatch(c -> captured[c]);
                boolean anyCap = Arrays.stream(sel).anyMatch(c -> captured[c]);
                boolean on = !all && !anyCap;
                for (int ch : sel) {
                    captured[ch] = on;
                }
                selection = sel;
                message = (on ? "Captured " : "Released capture of ") + sel.length + " ch";
            }
            case "LEARN" -> {
                if (learnFx >= 0) {
                    message = "Effect " + learnFx + " Learn Time off";
                    learnFx = -1;
                } else if (learning >= 0) {
                    message = "Macro " + learning + " learned (" + macros.getOrDefault(learning, List.of()).size() + " keys)";
                    learning = -1;
                } else if (learnAlert && tokens.isEmpty()) {
                    toggleLearnAlert(); // [Learn] again stops learning alert times
                } else {
                    tokens.add("LEARN");
                }
            }
            case "LEARNALERT" -> toggleLearnAlert();
            case "BLIND" -> enterBlind();
            case "FORMAT" -> {
                if (!patchMode && !groupMode && displays.current(displays.focus) == Displays.PSD) {
                    // [Format] acts on the focused display: the PSD steps Expanded Cue List, Split PSD and Fader Display
                    psdFormat = (psdFormat + 1) % PSD_FORMATS.length;
                    message = "Playback Status Display: " + PSD_FORMATS[psdFormat];
                    return;
                }
                if (patchMode) {
                    // Patch: [Format] toggles by Channel / by Address
                    patchByAddress = !patchByAddress;
                    displays.scroll[displays.focus] = 0;
                    message = patchByAddress ? "Patch by Address" : "Patch by Channel";
                    return;
                }
                if (groupMode) {
                    groupNumeric = !groupNumeric;
                    message = groupNumeric ? "Group List: numeric" : "Group List: ordered";
                    return;
                }
                // [Format]: Live steps Summary and Table; Blind steps Summary, Table and Spreadsheet
                if (blind && tableView) {
                    tableView = false;
                    format = true;
                } else if (format) {
                    format = false;
                } else {
                    tableView = !tableView;
                }
                message = format ? "Spreadsheet" : tableView ? "Table" : "Summary";
            }
            case "ENTER" -> {
                if (tokens.isEmpty() && learnFx >= 0) {
                    learnTap(System.currentTimeMillis()); // Eos p.662: [Enter] in Learn Time mode is a tap
                    return;
                }
                if (tokens.isEmpty() && displays.showing(Displays.FILE)) {
                    fileRequest = "ENTER"; // confirms a delete in the File browser
                    return;
                }
                if (confirmLine != null && tokens.isEmpty()) {
                    List<String> again = confirmLine;
                    confirmLine = null;
                    confirmed = true;
                    try {
                        tokens.addAll(again);
                        execute();
                    } finally {
                        confirmed = false;
                    }
                    return;
                }
                if (undoPending && undoCount > 1 && !undoConfirm) {
                    // Eos: removing more than one command needs a confirmation
                    undoConfirm = true;
                    message = "Undo " + undoCount + " commands: [Enter] again to confirm";
                    return;
                }
                if (undoPending) {
                    undoPending = false;
                    undoConfirm = false;
                    int n = undoCount;
                    for (int i = 0; i < n; i++) {
                        key("UNDO_NOW");
                    }
                    message = "Undone " + n + " command" + (n == 1 ? "" : "s");
                    undoCount = 0;
                    closeUndoHistory();
                } else {
                    execute();
                }
            }
            case "CLR" -> {
                // Clear only edits the command line (it never touches stage levels; [Clear] [Sneak] [Enter] releases)
                if (tokens.isEmpty()) {
                    // a terminated (empty) line: [Clear] deselects (and an address held at a level goes back)
                    message = "";
                    addrLive.clear();
                    if (selection.length > 0) {
                        lastSelection = selection;
                        rememberSelection(selection);
                        selection = new int[0];
                        walkList = new int[0];
                    }
                } else {
                    key("BKSP");
                }
            }
            case "ESC" -> {
                // [Escape] on an empty line closes the focused tab (never Tab 1 / 2)
                int ft = displays.rawCurrent(displays.focus);
                if (tokens.isEmpty() && labelTarget.isEmpty() && menuMon < 0 && !displays.tabs.get(displays.focus).isEmpty() && Displays.closable(ft)) {
                    displays.close(displays.focus, displays.active[displays.focus]);
                    message = "Closed Tab " + Displays.number(ft);
                    syncMode();
                    return;
                }
                if (tokens.contains("ADDRESS") || tokens.isEmpty()) {
                    addrLive.clear(); // Address At Level: the address goes back when the command line is cleared
                }
                tokens.clear();
                message = "";
            }
            case "CLEARTABS" -> {
                // [Shift]&[Tab]: the focused monitor's tabs but 1 / 2; twice in a row: every monitor
                boolean again = "CLEARTABS".equals(prevKey);
                for (int m = 0; m < Displays.MONITORS; m++) {
                    if (again || m == displays.focus) {
                        displays.clearTabs(m);
                    }
                }
                message = again ? "Cleared tabs on all monitors" : "Cleared tabs on monitor " + (displays.focus + 1);
                syncMode();
            }
            case "TIME2" -> key("TIME");
            case "STOPFX" -> {
                if (!tokens.isEmpty() && tokens.get(0).equals("CUE")) {
                    tokens.add("STOPFX"); // Cue 7 Stop FX 2: the cue stops effect 2
                    break;
                }
                stopFx(-1, null);
                message = "All effects stopped";
            }
            case "QONLY" -> {
                if (tokens.isEmpty()) {
                    trackMode = !trackMode;
                    message = trackMode ? "Tracking" : "Cue Only";
                } else {
                    tokens.add("QONLY");
                }
            }
            case "DISPLAYS" -> {
                if (displays.cia) {
                    displays.cia = false; // [Displays] puts the browser away again
                } else {
                    displays.openAuto(0, g5.favCia);
                }
            }
            case "BROWSERK" -> displays.openCia();
            case "SK1", "SK2", "SK3", "SK4", "SK5", "SK6" -> key(DeskLayout.softkeys(this)[k.charAt(2) - '1']);
            case "LIVE" -> {
                blind = false;
                blindKind = "CUE";
                format = false;
                for (int m = 0; m < Displays.MONITORS; m++) {
                    if (displays.current(m) == Displays.PATCH) {
                        displays.close(m, displays.active[m]);
                    }
                }
                displays.open(0, Displays.CHANNELS);
                syncMode();
            }
            case "ABOUT" -> {
                // [About] with channels selected (or typed): About Channel for the first one; else the console's About
                aboutTarget = "";
                if (tokens.size() == 3 && tokens.get(0).equals("CUE") && tokens.get(2).equals("SLASH") && isNumber(tokens.get(1))) {
                    // [About] on a cue list ([Cue] 2 [/]): its properties
                    aboutTarget = "LIST " + (int) number(tokens, 1);
                    tokens.clear();
                    aboutCh = -1;
                    displays.open(1, Displays.ABOUT);
                    return;
                }
                if (tokens.size() >= 2 && java.util.Set.of("GROUP", "IP", "FP", "CP", "BP", "PRESET", "CUE", "SUB", "MACRO", "EFFECT").contains(tokens.get(0))) {
                    // [About] on a target: what it holds and where it is used
                    StringBuilder n = new StringBuilder();
                    for (int i = 1; i < tokens.size(); i++) {
                        n.append(tokens.get(i));
                    }
                    aboutTarget = tokens.get(0) + " " + n;
                    tokens.clear();
                    aboutCh = -1;
                    displays.open(1, Displays.ABOUT);
                    return;
                }
                int[] sel = !tokens.isEmpty() && selectionLine() ? parseSelection(new ArrayList<>(tokens)) : selection;
                tokens.clear();
                aboutCh = sel.length > 0 ? sel[0] : -1;
                aboutArm = aboutCh >= 0;
                if (!aboutLatched) {
                    aboutMode = "";
                }
                if (displays.current(1) == Displays.ABOUT && aboutCh < 0) {
                    displays.toggle(Displays.ABOUT);
                } else {
                    displays.open(1, Displays.ABOUT);
                }
            }
            case "DATA" -> {
                if (patchMode) {
                    addrView = (addrView + 1) % 3;
                    message = "Address shown as " + new String[] {"entered", "output (absolute)", "offset in the universe"}[addrView];
                    return;
                }
                // [Data]: the values behind palette references instead of the references ("Data Latched")
                // one press shows the data until the next key, two in a row latch it, a press while latched lets go
                if (dataLatched) {
                    dataLatched = false;
                    dataTemp = false;
                    message = "";
                } else if (dataTemp && "DATA".equals(prevKey)) {
                    dataLatched = true;
                    dataTemp = false;
                    message = "Data Latched";
                } else {
                    dataTemp = true;
                    message = "Data";
                }
            }
            case "UP", "PGDOWN" -> displays.scroll[displays.focus] = Math.max(0, displays.scroll[displays.focus] + (k.equals("UP") ? -1 : 1) * 7);
            case "PGLEFT", "PGRIGHT" -> {
                int fm = displays.focus, n = displays.tabs.get(fm).size();
                if (n > 0) {
                    displays.select(fm, Math.floorMod(displays.active[fm] + (k.equals("PGLEFT") ? -1 : 1), n));
                    syncMode();
                }
            }
            case "SELLAST" -> {
                if (walkList.length > 1 && selection.length == 1 && contains(walkList, selection[0])) {
                    // after [Next] / [Last]: the whole list comes back
                    selection = walkList.clone();
                } else if (!selHistory.isEmpty()) {
                    // loops through the last five selections, posted unterminated
                    selHistoryPos = (selHistoryPos + 1) % selHistory.size();
                    selection = new ArrayList<>(selHistory).get(selHistoryPos).clone();
                } else {
                    message = "No last selection";
                    return;
                }
                tokens.clear();
                tokens.addAll(selectionTokens(selection));
                message = "";
            }
            case "SELMAN", "SELACT", "SELNSUB" -> {
                // [chans] [Select Manual]: of those channels; a parameter key before it restricts to that parameter
                // ([Color] [Select Manual]); [Select Active] twice: active, minus what a submaster contributes
                List<String> head = new ArrayList<>(tokens);
                boolean minus = !head.isEmpty() && head.get(0).equals("MINUS");
                if (minus) {
                    head.remove(0); // - Select Manual: takes those channels out of the selection
                }
                int mask = k.equals("SELMAN") ? paramMask(head) : 0;
                boolean noSub = k.equals("SELNSUB") || k.equals("SELACT") && prevKey.equals("SELACT") && tokens.isEmpty();
                k = k.equals("SELNSUB") ? "SELACT" : k;
                int[] within = head.isEmpty() ? null : parseSelection(head);
                tokens.clear();
                List<Integer> l = new ArrayList<>();
                for (int ch = 0; ch < CHANNELS; ch++) {
                    if (within != null && !contains(within, ch)) {
                        continue;
                    }
                    boolean manual = false;
                    if (mask == 0) {
                        manual = prog[ch] >= 0;
                        for (int q = 0; q < NP && !manual; q++) {
                            manual = progP[ch][q] >= 0;
                        }
                    } else {
                        manual = (mask & 1) != 0 && prog[ch] >= 0;
                        for (int q = 0; q < NP && !manual; q++) {
                            manual = (mask & bitOf(q)) != 0 && progP[ch][q] >= 0;
                        }
                    }
                    if (k.equals("SELMAN") ? manual : output(ch) > 0 && (!noSub || sub(ch) <= 0)) {
                        l.add(ch);
                    }
                }
                lastSelection = selection;
                rememberSelection(selection);
                int[] picked = l.stream().mapToInt(Integer::intValue).toArray();
                selection = minus ? Arrays.stream(selection).filter(c -> !contains(picked, c)).toArray() : picked;
                message = (k.equals("SELMAN") ? "Select Manual: " : "Select Active: ") + selection.length + " ch";
            }
            case "BKSP" -> {
                if (!tokens.isEmpty()) {
                    String last = tokens.remove(tokens.size() - 1);
                    if (isNumber(last) && last.length() > 1) {
                        tokens.add(last.substring(0, last.length() - 1));
                    }
                }
            }
            case "SEARCH" -> {
                searchOn = true;
                searchText = "";
                if (displays.current(1) != Displays.HISTORY) {
                    displays.open(1, Displays.HISTORY);
                }
                message = "Search: type, [Enter] ends";
            }
            case "NEXT", "LAST" -> {
                int d = k.equals("NEXT") ? 1 : -1;
                if (checkMode != 0) {
                    stepCheck(d);
                    return;
                }
                if (patchMode && !tokens.isEmpty() && (tokens.get(tokens.size() - 1).equals("AT") || tokens.get(tokens.size() - 1).equals("SLASH"))) {
                    tokens.add(k); // patch: [At] [Next] = the next free address range
                    return;
                }
                if (!tokens.isEmpty() && (tokens.get(tokens.size() - 1).equals("REC") || tokens.get(tokens.size() - 1).equals("RECONLY"))) {
                    tokens.add(k); // Record [Next]: the next cue number
                    return;
                }
                if (blind && (tokens.isEmpty() ? !(blindNextTarget && selection.length > 0) : !blindNextTarget && selectionLine())) {
                    blindStep(d);
                    return;
                }
                if (remDim && tokens.stream().allMatch(this::isSelectionToken) && selection.length == 1 && walkList.length <= 1) {
                    // under Rem Dim the channel being left goes back to the Rem Dim level, the next one comes up at its own level
                    int[] view = flexiChans();
                    int cur = selection[0], idx = -1;
                    for (int j = 0; j < view.length; j++) {
                        idx = view[j] == cur ? j : idx;
                    }
                    if (view.length > 0) {
                        int nx = idx < 0 ? (d > 0 ? view[0] : view[view.length - 1]) : view[Math.floorMod(idx + d, view.length)];
                        if (nx != cur && remDimSaved != null) {
                            if (output(cur) > REMDIM_LEVEL && parked[cur] < 0) {
                                prog[cur] = REMDIM_LEVEL;
                            }
                            prog[nx] = remDimSaved[nx];
                        }
                        selection = new int[] {nx};
                        tokens.clear();
                        tokens.add("CHAN");
                        tokens.add(Integer.toString(nx + 1));
                        return;
                    }
                }
                // G2: a list with subgroups is stepped an element at a time (a subgroup is one element)
                int[] el = elemsFor(selection);
                boolean cont = walkElems != null && walkIdx >= 0 && walkIdx < walkElems.length && Arrays.stream(walkElems).sum() == walkList.length
                        && Arrays.equals(selection, walkElem(walkIdx));
                if (cont || selection.length > 1 && el != null && el.length > 1) {
                    if (cont) {
                        walkIdx = Math.floorMod(walkIdx + d, walkElems.length);
                    } else {
                        walkList = selection.clone();
                        walkElems = el.clone();
                        walkIdx = d > 0 ? 0 : el.length - 1;
                    }
                    selection = walkElem(walkIdx);
                    tokens.clear();
                    tokens.add("CHAN");
                    for (int i = 0; i < selection.length; i++) {
                        if (i > 0) {
                            tokens.add("PLUS");
                        }
                        tokens.add(Integer.toString(selection[i] + 1));
                    }
                    return;
                }
                int ch;
                if (selection.length > 1) {
                    // with a list selected, [Next] takes its first channel (and [Last] its last) and keeps the list
                    walkList = selection.clone();
                    ch = d > 0 ? walkList[0] : walkList[walkList.length - 1];
                } else if (selection.length == 1 && walkList.length > 1 && contains(walkList, selection[0])) {
                    int i = 0;
                    while (walkList[i] != selection[0]) {
                        i++;
                    }
                    ch = walkList[Math.floorMod(i + d, walkList.length)];
                } else {
                    // one channel: the next / last one in the flexi state
                    int[] view = flexiChans();
                    int cur = selection.length > 0 ? selection[0] : -1, i = -1;
                    for (int j = 0; j < view.length; j++) {
                        i = view[j] == cur ? j : i;
                    }
                    ch = view.length == 0 ? Math.floorMod(cur + d, CHANNELS)
                            : i < 0 ? (d > 0 ? view[0] : view[view.length - 1]) : view[Math.floorMod(i + d, view.length)];
                    walkList = new int[0];
                }
                selection = new int[] {ch};
                tokens.clear();
                tokens.add("CHAN");
                tokens.add(Integer.toString(ch + 1));
            }
            case "GO" -> go();
            case "BACK" -> stopBack();
            case "NOTEKEY" -> noteKey();
            case "ABCLEAN" -> autoblockClean();
            case "PARTITION", "LISTSOLO" -> {
                // Eos: Cue 2 / {Partition} 3 [Enter], Cue 2 / {Solo Mode} [Enter]; with an empty line the list index's list is typed first
                if (tokens.isEmpty()) {
                    tokens.add("CUE");
                    tokens.add(Integer.toString(list));
                    tokens.add("SLASH");
                }
                tokens.add(k);
            }
            case "LISTPROPS" -> {
                aboutTarget = "LIST " + list;
                aboutCh = -1;
                displays.open(1, Displays.ABOUT);
            }
            case "LISTEDIT" -> {
                enterBlind();
                syncMode();
            }
            case "CUTGO" -> go(true);
            case "CUTBACK" -> stopBack(true);
            case "PATCH" -> {
                displays.toggle(Displays.PATCH);
                syncMode();
            }
            case "UNIV-" -> universe = Math.max(0, universe - 1);
            case "UNIV+" -> universe = Math.min(63, universe + 1);
            case "HILITE" -> {
                // {Highlight} [Enter] enters (and leaves) Highlight mode; with a selection already typed it ends itself
                if (highlight && tokens.isEmpty()) {
                    // Eos: [High] while in Highlight leaves it, no [Enter] needed
                    highlight = false;
                    hiTemp = -1;
                    hiRemTemp = -1;
                    walkList = new int[0];
                    message = "Highlight off";
                } else if (!tokens.isEmpty() && tokens.get(tokens.size() - 1).equals("HILITE")) {
                    tokens.remove(tokens.size() - 1);
                } else {
                    tokens.add("HILITE");
                }
            }
            case "QUICKSAVE" -> fileRequest = "SAVE"; // [Shift] & [Update]: save to the current show
            case "REPOST" -> {
                // [Shift] & [Enter]: the last command line again, unterminated; pressed again, the one before (five back, then round)
                if (lineHist.isEmpty()) {
                    return;
                }
                repostPos = repostShown != null && tokens.equals(repostShown) ? (repostPos + 1) % lineHist.size() : 0;
                tokens.clear();
                tokens.addAll(lineHist.get(repostPos));
                repostShown = new ArrayList<>(tokens);
            }
            case "LASTCHANS" -> {
                // [Shift] & [At]: the last channels, ready for a level; pressed again, the set before (five back, then round)
                List<int[]> sets = new ArrayList<>();
                int[] cur = selection.length > 0 ? selection : lastSelection;
                if (cur.length > 0) {
                    sets.add(cur);
                }
                for (int[] h : selHistory) {
                    if (sets.stream().noneMatch(x -> Arrays.equals(x, h))) {
                        sets.add(h);
                    }
                }
                if (sets.isEmpty()) {
                    sets.add(cur);
                }
                List<String> shownNow = new ArrayList<>(tokens);
                lastChansPos = lastChansShown != null && shownNow.equals(lastChansShown) ? (lastChansPos + 1) % Math.min(5, sets.size()) : 0;
                tokens.clear();
                tokens.addAll(selectionTokens(sets.get(lastChansPos)));
                tokens.add("AT");
                lastChansShown = new ArrayList<>(tokens);
            }
            case "SHNEXT" -> go(); // [Shift]&[Next]: the next cue, the channel selection stays
            case "SHLAST" -> stopBack();
            case "HANGSWAP" -> tokens.set(tokens.size() - 1, "HANG"); // [Shift]&[Delay] twice
            case "UNMANUAL" -> {
                // [Shift]&[Sneak]: manual data stays on stage but is no longer manual (the playback takes it over)
                int[] chans = !tokens.isEmpty() && selectionLine() ? parseSelection(new ArrayList<>(tokens)) : null;
                boolean all = chans == null;
                tokens.clear();
                int n = 0;
                for (int ch = 0; ch < CHANNELS; ch++) {
                    if (!all && !contains(chans, ch) || captured[ch]) {
                        continue;
                    }
                    boolean any = prog[ch] >= 0;
                    if (prog[ch] >= 0) {
                        play[ch] = prog[ch];
                        prog[ch] = -1;
                    }
                    for (int q = 0; q < NP; q++) {
                        if (progP[ch][q] >= 0) {
                            playP[ch][q] = progP[ch][q];
                            progP[ch][q] = -1;
                            any = true;
                        }
                    }
                    n += any ? 1 : 0;
                }
                message = "Make Unmanual: " + n + " ch";
            }
            case "SHHILITE" -> {
                // [Shift]&[Highlight]: Highlight with the channels typed or selected, no [Enter]
                if (!tokens.isEmpty() && selectionLine()) {
                    selection = parseSelection(new ArrayList<>(tokens));
                }
                tokens.clear();
                highlight = !highlight;
                hiTemp = -1;
                hiRemTemp = -1;
                walkList = highlight ? walkList : new int[0];
                message = highlight ? "Highlight" : "Highlight off";
            }
            case "FLASHOUT" -> {
                // [Shift]&[Out]: the channels typed or selected go out ("Flash Off")
                int[] chans = !tokens.isEmpty() && selectionLine() ? parseSelection(new ArrayList<>(tokens)) : selection;
                tokens.clear();
                for (int ch : chans) {
                    prog[ch] = 0;
                }
                selection = chans;
                message = "Flash Off";
            }
            case "FLASH" -> {
                // [Shift]&[Full]: the channels typed or selected go to full
                int[] chans = !tokens.isEmpty() && selectionLine() ? parseSelection(new ArrayList<>(tokens)) : selection;
                tokens.clear();
                for (int ch : chans) {
                    prog[ch] = 100;
                }
                selection = chans;
                message = "Flash";
            }
            case "UNDO" -> {
                if (!tokens.isEmpty()) {
                    // [Undo] with something on the command line clears the line first
                    tokens.clear();
                    message = "Command line cleared";
                } else if (undo.isEmpty()) {
                    message = "Nothing to undo";
                } else {
                    // the command history opens on monitor 2; each further [Undo] takes one more command (shown in gold)
                    undoCount = undoPending ? Math.min(undo.size(), undoCount + 1) : 1;
                    undoPending = true;
                    if (displays.current(1) != Displays.HISTORY) {
                        displays.open(1, Displays.HISTORY);
                        undoOpenedHistory = true;
                    }
                    message = "Undo " + undoCount + " command" + (undoCount == 1 ? "" : "s") + "  [Enter] to undo";
                }
            }
            case "UNDO_NOW" -> {
                if (undo.isEmpty()) {
                    message = "Nothing to undo";
                } else {
                    CompoundTag now = new CompoundTag();
                    save(now, true);
                    redo.push(now);
                    List<String> keepRedo = new ArrayList<>(histRedo);
                    load(undo.pop());
                    histRedo.clear();
                    histRedo.addAll(keepRedo);
                    if (!history.isEmpty()) {
                        histRedo.add(history.remove(history.size() - 1));
                    }
                    tokens.clear();
                    message = "Undone";
                }
            }
            case "GM+", "GM-" -> {
                grandMaster = Math.max(0, Math.min(100, grandMaster + (k.equals("GM+") ? 10 : -10)));
                message = "Grand Master " + grandMaster + "%";
            }
            case "PLUSP", "MINUSP" -> {
                // channels typed on the line are selected first; the key then ends the command itself
                if (!tokens.isEmpty() && selectionLine()) {
                    int[] chans = parseSelection(new ArrayList<>(tokens));
                    if (chans.length > 0) {
                        lastSelection = selection;
                        rememberSelection(selection);
                        selection = chans;
                    }
                    tokens.clear();
                }
                wheel(k.equals("PLUSP") ? plusPct : -minusPct);
            }
            case "SNEAK" -> {
                tokens.add("SNEAK");
                if (tokens.size() >= 2 && tokens.get(tokens.size() - 2).equals("SNEAK")) {
                    execute(); // [Sneak][Sneak] ends itself
                }
            }
            case "GOTOCUE" -> {
                // [Go To Cue] [Go To Cue] posts Complete (also after a cue number and [Time])
                tokens.add(!tokens.isEmpty() && tokens.get(0).equals("GOTOCUE") && !tokens.contains("COMPLETE") ? "COMPLETE" : "GOTOCUE");
            }
            case "SNEAK2" -> key("SNEAK");
            case "BKSP2" -> key("BKSP");
            case "MASTERBTN" -> {
                // [Load] over the master: [Cue] n [Load] puts cue n in pending; [Cue] l / [Load] loads list l on the master with
                // its first cue pending; [Cue] n [Time] t [Load] loads it for one Go in that time; {Time Disable} [Load] makes
                // the pending cue a cut; on an empty line the selected cue
                int key = -1;
                boolean timeDis = tokens.remove("TIMEDIS");
                int tm = -1;
                if (tokens.size() == 3 && tokens.get(0).equals("CUE") && tokens.get(2).equals("SLASH") && isNumber(tokens.get(1))) {
                    int l = (int) number(tokens, 1);
                    if (!lists.containsKey(l) || lists.get(l).isEmpty()) {
                        tokens.clear();
                        message = "Error: no cue list " + l;
                        return;
                    }
                    useList(l);
                    key = cues.firstKey();
                } else if (tokens.size() >= 2 && tokens.get(0).equals("CUE")) {
                    cueRef(tokens, 1);
                    key = refKey;
                    int ti = tokens.indexOf("TIME");
                    if (ti >= 0 && ti + 1 < tokens.size()) {
                        tm = time(tokens, ti + 1);
                    }
                    useList(refList);
                } else if (tokens.isEmpty()) {
                    key = selCue;
                }
                tokens.clear();
                if (key < 0 && timeDis) {
                    key = pending() == null ? -1 : pending();
                }
                if (key >= 0 && cues.containsKey(key)) {
                    pendingKey = key;
                    if (timeDis) {
                        cues.get(key).timeDis = true;
                    }
                    if (tm >= 0) {
                        tempTime = tm;
                        tempKey = key;
                    }
                    message = "Loaded Cue " + cueLabel(key) + " (pending" + (tm >= 0 ? ", " + tm / 10F + " s" : "") + (timeDis ? ", TD" : "") + ")";
                } else {
                    message = "Error: no cue to load";
                }
            }
            case "BO" -> {
                blackout = !blackout;
                message = blackout ? "Blackout" : "Blackout off";
            }
            case "HOME" -> tokens.add("HOME"); // a command: [chans] [Category] [Home] [Enter]
            case "REL" -> {
                if (!blind) {
                    message = "Error: Release is a Blind function";
                    return;
                }
                // Blind {Release}: the selected channels' data comes out of the Blind cue / target (as [At] [Enter])
                int[] chans = !tokens.isEmpty() && selectionLine() ? parseSelection(new ArrayList<>(tokens)) : selection;
                tokens.clear();
                try {
                    for (int ch : chans) {
                        for (int q = INT; q < NP; q++) {
                            blindSet(ch, q, -1);
                        }
                    }
                    message = "Blind: " + blindTitle() + ": released " + chans.length + " ch";
                } catch (IllegalArgumentException x) {
                    message = "Error: " + x.getMessage();
                }
            }
            default -> {
                if (k.startsWith("PARAM")) {
                    // a parameter tile of the CIA: posts the parameter (after the selection, as Eos)
                    if (tokens.isEmpty() && selection.length == 0) {
                        message = "Select channels first";
                        return;
                    }
                    if (!tokens.isEmpty() && tokens.get(tokens.size() - 1).startsWith("PARAM")) {
                        tokens.remove(tokens.size() - 1);
                    }
                    tokens.add(k);
                    return;
                }
                if (!DeskLayout.WORKING.contains(k)) {
                    message = DeskLayout.keyLabel(k) + ": not in this version yet";
                    return;
                }
                if (k.length() == 1 && (Character.isDigit(k.charAt(0)) || k.equals("."))) {
                    if (!tokens.isEmpty() && isNumber(tokens.get(tokens.size() - 1))) {
                        String last = tokens.remove(tokens.size() - 1);
                        if (last.length() < (last.contains(".") || k.equals(".") ? 9 : 5) && !(k.equals(".") && last.contains("."))) {
                            last += k;
                        }
                        tokens.add(last);
                    } else {
                        tokens.add(k);
                    }
                    // [Tab]&[n]: the tab opens as soon as the number can only mean one tab (no Enter needed)
                    if (tokens.size() == 2 && tokens.get(0).equals("TAB") && !k.equals(".")) {
                        String n = tokens.get(1);
                        boolean longer = Displays.ALL.stream().anyMatch(d -> Integer.toString(d.tab()).startsWith(n) && !Integer.toString(d.tab()).equals(n));
                        boolean exists = Displays.ALL.stream().anyMatch(d -> Integer.toString(d.tab()).equals(n));
                        if (exists && !longer) {
                            execute();
                            autoTab = Integer.parseInt(n);
                            return;
                        }
                    }
                } else if (tokens.size() < 24) {
                    tokens.add(k);
                }
            }
        }
    }

    /** The command line is in patch mode while the Patch display is showing. */
    public void syncMode() {
        boolean p = displays.showing(Displays.PATCH);
        if (p != patchMode) {
            patchMode = p;
            tokens.clear();
            message = p ? "Patch: Chan n @ address Enter" : "";
        }
        boolean g = !p && displays.showing(Displays.GROUPS);
        if (g != groupMode) {
            groupMode = g;
            tokens.clear();
            if (!g) {
                groupEdit = -1;
            }
            message = g ? "Group List: Group n Enter, then channels Enter" : "";
        }
    }

    /** Group List editing as on Eos: [Group] n [Enter] picks (or creates) a group; then channels [Enter] set it, [+] / [-] add
     * and remove, n {Insert Before} / {Insert After} m move a channel, n [Delete] takes it out, {Reorder} / {Reverse} /
     * {Random} reorder it, [Label] names it. False when the command is not a group-list edit. */
    private boolean groupListCommand(List<String> t) {
        if (t.size() == 2 && t.get(0).equals("GROUP") && isNumber(t.get(1))) {
            groupEdit = tnum(t, 1);
            if (groupEdit < 1) {
                throw new IllegalArgumentException("no group " + groupEdit);
            }
            int[] g = groups.get(groupEdit);
            message = "Group " + tname(groupEdit) + (g == null ? ": new, type channels" : ": " + g.length + " ch");
            if (g != null) {
                g5b.restoreGroupCells(groupEdit); // a group recorded with cells brings them back, as in Live
            }
            return true;
        }
        if (groupEdit < 0) {
            return false;
        }
        int[] g = groups.getOrDefault(groupEdit, new int[0]);
        List<Integer> list = new ArrayList<>();
        for (int c : g) {
            list.add(c);
        }
        String last = t.get(t.size() - 1);
        int ins = Math.max(t.indexOf("INSBEFORE"), t.indexOf("INSAFTER"));
        if (t.size() == 1 && t.get(0).equals("LABEL")) {
            startLabel(List.of("GROUP", Integer.toString(groupEdit)));
            return true;
        } else if (t.size() == 1 && (last.equals("REORDER") || last.equals("REVERSE") || last.equals("RANDOM"))) {
            int[] sz = groupSubs.get(groupEdit);
            if (sz != null && Arrays.stream(sz).sum() == list.size()) {
                // G2: a subgroup is one element: the elements change their order, the channels inside keep theirs
                List<List<Integer>> els = new ArrayList<>();
                int at = 0;
                for (int n : sz) {
                    els.add(new ArrayList<>(list.subList(at, at + n)));
                    at += n;
                }
                switch (last) {
                    case "REORDER" -> els.sort(java.util.Comparator.comparingInt(x -> java.util.Collections.min(x)));
                    case "REVERSE" -> java.util.Collections.reverse(els);
                    default -> java.util.Collections.shuffle(els);
                }
                list.clear();
                els.forEach(list::addAll);
                groupSubs.put(groupEdit, els.stream().mapToInt(List::size).toArray());
            } else {
                switch (last) {
                    case "REORDER" -> java.util.Collections.sort(list);
                    case "REVERSE" -> java.util.Collections.reverse(list);
                    default -> java.util.Collections.shuffle(list);
                }
            }
        } else if (ins > 0) {
            int[] move = parseSelection(t.subList(0, ins));
            int at = (int) number(t, ins + 1) - 1;
            if (!list.contains(at)) {
                throw new IllegalArgumentException("chan " + (at + 1) + " not in group " + groupEdit);
            }
            for (int c : move) {
                list.remove(Integer.valueOf(c));
            }
            int i = list.indexOf(at) + (t.get(ins).equals("INSAFTER") ? 1 : 0);
            for (int k = 0; k < move.length; k++) {
                list.add(i + k, move[k]);
            }
        } else if (last.equals("DEL") && t.size() > 1) {
            for (int c : parseSelection(t.subList(0, t.size() - 1))) {
                list.remove(Integer.valueOf(c));
            }
        } else if (t.get(0).equals("PLUS") || t.get(0).equals("MINUS")) {
            boolean add = t.get(0).equals("PLUS");
            List<String> rest = t.subList(1, t.size());
            if (!rest.isEmpty() && rest.get(0).equals("CHAN")) {
                rest = rest.subList(1, rest.size());
            }
            int[] sel = !rest.isEmpty() && rest.get(0).equals("GROUP") ? groups.getOrDefault(tnum(rest, 1), new int[0]) : parseSelection(rest);
            for (int c : sel) {
                list.remove(Integer.valueOf(c));
                if (add) {
                    list.add(c);
                }
            }
        } else if (t.stream().allMatch(x -> isNumber(x) || x.equals("CHAN") || x.equals("THRU") || x.equals("PLUS") || x.equals("MINUS")
                || x.equals("ODD") || x.equals("EVEN") || x.equals("REVERSE") || x.equals("OFFSET")
                || x.equals("SLASH") && t.contains("OFFSET") || x.equals("CHPERGRP") || x.equals("NUMGRPS") || x.equals("INTERLEAVE")
                || x.equals("JUMP") || x.equals("REORDER") && t.contains("OFFSET") || x.equals("MIRRORIN") || x.equals("MIRROROUT") || x.equals("RANDOM"))) {
            int[] sel = parseSelection(t);
            int[] a = typedOrder.clone(), b = sel.clone();
            Arrays.sort(a);
            Arrays.sort(b);
            int[] ordered = Arrays.equals(a, b) && !t.contains("REVERSE") ? typedOrder.clone() : sel;
            list.clear();
            for (int c : ordered) {
                list.add(c);
            }
        } else {
            return false;
        }
        groups.put(groupEdit, list.stream().mapToInt(Integer::intValue).toArray());
        message = "Group " + tname(groupEdit) + ": " + list.size() + " ch";
        return true;
    }

    /** The fader slot (0-79) the physical fader i is in the current fader position, or -1 (channel faders). */
    public int faderSlot(int i) {
        return faderMode >= 3 ? (faderMode - 3) * FADERS + i : -1;
    }

    /** T9: cue lists above this number are temporary fader lists (list 9001 + the fader slot): a cue per preset or palette. */
    public static final int TEMP_LIST = 9000;
    /** The fader a [Load] is building a temporary list for (-1 none) and the presets / palettes chosen so far (refOf). */
    public int tempLoad = -1;
    public final List<Integer> tempItems = new ArrayList<>();
    /** The presets and palettes of each temporary list (list number -> refs), for the Fader Configuration list. */
    public final java.util.Map<Integer, List<Integer>> tempRefs = new java.util.TreeMap<>();

    /** A fader nothing is loaded on: its own empty sub, no cue list, no palette. */
    public boolean faderEmpty(int slot) {
        return slot >= 0 && slot < FADER_SLOTS && slot < SUBS && fpb[slot] == null && faderMap[slot] == slot && !subUsed(slot) && !subPal.containsKey(slot);
    }

    /** T9: [Load] on an unmapped fader starts a temporary list: presets and palettes (direct selects, or typed) are added, Enter makes the list. */
    public void startTempLoad(int slot) {
        tempLoad = slot;
        tempItems.clear();
        message = "Load fader " + (slot + 1) + ": tap Presets / Palettes (direct selects), then Enter";
    }

    /** Adds preset / palette {@code kind n} to the temporary list being made. */
    private void tempAdd(int pk, int n) {
        if (palettes.get(PAL_KINDS[pk]).get(n) == null) {
            throw new IllegalArgumentException("no " + PAL_NAMES[pk] + " " + tname(n));
        }
        tempItems.add(refOf(pk, n));
        StringBuilder sb = new StringBuilder();
        for (int r : tempItems) {
            sb.append(sb.isEmpty() ? "" : ", ").append(PAL_NAMES[refKind(r)]).append(' ').append(tname(refNum(r)));
        }
        message = "Fader " + (tempLoad + 1) + ": " + sb + " (Enter to finish)";
    }

    /** Makes the temporary list: one cue per item, in the order chosen, played from the fader. */
    private void finishTempLoad() {
        int slot = tempLoad;
        List<Integer> items = new ArrayList<>(tempItems);
        tempLoad = -1;
        tempItems.clear();
        if (items.isEmpty()) {
            message = "Load cancelled: nothing chosen";
            return;
        }
        makeTempList(slot, items);
    }

    /** T9: a temporary fader list from presets / palettes (refOf values), loaded on the fader. */
    public void makeTempList(int slot, List<Integer> items) {
        if (!faderEmpty(slot)) {
            throw new IllegalArgumentException("fader " + (slot + 1) + " is not empty");
        }
        int ln = TEMP_LIST + 1 + slot;
        TreeMap<Integer, Cue> l = new TreeMap<>();
        int n = 1;
        for (int ref : items) {
            int pk = refKind(ref), num = refNum(ref);
            int[] v = palettes.get(PAL_KINDS[pk]).get(num);
            Cue c = new Cue();
            c.up = c.down = cueTime;
            c.label = PAL_NAMES[pk] + " " + tname(num);
            for (int ch = 0; ch < CHANNELS; ch++) {
                int iv = v[palSlot(ch, INT)];
                if (iv >= 0 && PAL_PARAMS[pk] != null && Arrays.stream(PAL_PARAMS[pk]).anyMatch(q -> q == INT)) {
                    c.levels[ch] = (byte) iv;
                    c.expl[ch] = true;
                    c.refs[palSlot(ch, INT)] = ref;
                }
                for (int q = 0; q < NP; q++) {
                    int x = v[palSlot(ch, q)];
                    if (x >= 0) {
                        c.params[ch * NP + q] = (byte) x;
                        c.explP[ch * NP + q] = true;
                        c.refs[palSlot(ch, q)] = ref;
                    }
                }
            }
            l.put(n * 1000, c);
            n++;
        }
        lists.put(ln, l);
        tempRefs.put(ln, new ArrayList<>(items));
        loadFader(slot, ln);
        message = "Fader " + (slot + 1) + ": temporary list of " + items.size() + " (Go steps through it)";
    }

    /** The presets and palettes of the temporary list on a fader, as "CP 1, Preset 2", or "". */
    public String tempText(int slot) {
        Playback p = slot >= 0 && slot < fpb.length ? fpb[slot] : null;
        List<Integer> refs = p == null ? null : tempRefs.get(p.list);
        if (refs == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int r : refs) {
            sb.append(sb.isEmpty() ? "" : ", ").append(PAL_NAMES[refKind(r)]).append(' ').append(tname(refNum(r)));
        }
        return sb.toString();
    }

    /** {@code Fader 10 Preset 1 Preset 2 CP 3 Enter}: a temporary list on fader 10. */
    private boolean faderListCommand(List<String> t) {
        if (t.size() < 4 || !t.get(0).equals("FADER") || !isNumber(t.get(1))) {
            return false;
        }
        int slot = (int) number(t, 1) - 1;
        if (slot < 0 || slot >= FADER_SLOTS) {
            throw new IllegalArgumentException("fader 1-" + FADER_SLOTS);
        }
        List<Integer> items = new ArrayList<>();
        int i = 2;
        while (i < t.size()) {
            int pk = palKind(t.get(i));
            if (pk < 0 || i + 1 >= t.size() || !isNumber(t.get(i + 1))) {
                throw new IllegalArgumentException("Fader n Preset n Preset n ...");
            }
            int n = tnum(t, i + 1);
            if (palettes.get(PAL_KINDS[pk]).get(n) == null) {
                throw new IllegalArgumentException("no " + PAL_NAMES[pk] + " " + tname(n));
            }
            items.add(refOf(pk, n));
            i += 2;
        }
        makeTempList(slot, items);
        return true;
    }

    /** S6: the sub each fader slot runs (slot n runs sub n until another is loaded on it). */
    public final int[] faderMap = identity(FADER_SLOTS);
    public static final int FADER_SLOTS = 80;

    private static int[] identity(int n) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = i;
        }
        return a;
    }

    /** The sub the physical fader i runs, or -1 (channel faders). */
    public int faderSub(int i) {
        int sl = faderSlot(i);
        return sl < 0 ? -1 : faderMap[sl];
    }

    /** S6: {@code Sub 5} then a fader's Load: that sub is the fader's content (it keeps its own level). {@code IP 1} / {@code CP 3} /
     * {@code Preset 2} (T9): the palette goes on the fader as a sub of its own (kept up to date when the palette changes). */
    public boolean loadFaderContent(int slot, List<String> t) {
        if (slot < 0 || t.size() < 2 || !isNumber(t.get(1))) {
            return false;
        }
        int pk = palKind(t.get(0));
        if (t.get(0).equals("SUB")) {
            int s = subIndex(t, 1);
            fpb[slot] = null;
            refreshPbSlots();
            faderMap[slot] = s;
            message = "Sub " + (s + 1) + " on fader " + (slot + 1);
            return true;
        }
        if (pk < 0) {
            return false;
        }
        int n = tnum(t, 1);
        if (palettes.get(PAL_KINDS[pk]).get(n) == null) {
            throw new IllegalArgumentException("no " + PAL_NAMES[pk] + " " + tname(n));
        }
        int ref = refOf(pk, n), s = -1;
        for (var en : subPal.entrySet()) {
            if (en.getValue() == ref) {
                s = en.getKey();
            }
        }
        for (int c = SUBS - 1; c >= 0 && s < 0; c--) {
            if (!subUsed(c) && !subPal.containsKey(c) && !contains(faderMap, c)) {
                s = c;
            }
        }
        if (s < 0) {
            throw new IllegalArgumentException("no free sub");
        }
        fpb[slot] = null;
        refreshPbSlots();
        subPal.put(s, ref);
        faderMap[slot] = s;
        refreshPalSubs();
        if (!labels.containsKey("SUB " + (s + 1))) {
            labels.put("SUB " + (s + 1), PAL_KINDS[pk] + " " + tname(n));
        }
        message = PAL_NAMES[pk] + " " + tname(n) + " on fader " + (slot + 1) + " (sub " + (s + 1) + ")";
        return true;
    }

    /** T9: subs that hold a palette or preset (sub -> refOf), refreshed when the palette is recorded or updated. */
    public final java.util.Map<Integer, Integer> subPal = new java.util.TreeMap<>();

    /** Copies the current data of every palette on a fader into its sub. */
    void refreshPalSubs() {
        for (var en : subPal.entrySet()) {
            int[] v = palettes.get(PAL_KINDS[refKind(en.getValue())]).get(refNum(en.getValue()));
            int s = en.getKey();
            Arrays.fill(subContent[s], (byte) 0);
            subRows[s] = null;
            if (v == null) {
                continue;
            }
            for (int ch = 0; ch < CHANNELS; ch++) {
                int iv = v[palSlot(ch, INT)];
                if (iv > 0) {
                    subContent[s][ch] = (byte) iv;
                }
                for (int q = 0; q < NP; q++) {
                    int x = v[palSlot(ch, q)];
                    if (x >= 0) {
                        sp(s)[ch * NP + q] = (byte) x;
                    }
                }
            }
        }
    }

    public int faderChannel(int i) {
        int ch = faderMode < 3 ? faderMode * 40 + i : -1;
        return ch < CHANNELS ? ch : -1;
    }

    /** Appends "Chan n" (or "+ n" after a selection) for a tap on the channel grid. */
    /** A tap on a channel tile: selects just that channel (or adds to a command in progress), as on the real displays. */
    public void touchChannel(int ch) {
        boolean selectionOnly = tokens.stream().allMatch(t -> isNumber(t) || t.equals("CHAN") || t.equals("THRU") || t.equals("PLUS") || t.equals("MINUS"));
        if (shift && selectionOnly) {
            // Shift held: taps add to the selection (or take a selected channel out); Shift stays on for more taps
            boolean had = contains(selection, ch);
            tokens.clear();
            tokens.add("CHAN");
            for (int c : selection) {
                if (c != ch) {
                    if (tokens.size() > 1) {
                        tokens.add("PLUS");
                    }
                    tokens.add(Integer.toString(c + 1));
                }
            }
            if (!had) {
                tapChannel(ch);
            } else if (tokens.size() > 1) {
                lastSelection = selection;
                selection = parseSelection(tokens);
            } else {
                tokens.clear();
                lastSelection = selection;
                selection = new int[0];
            }
            message = had ? "Chan " + (ch + 1) + " removed" : "Chan " + (ch + 1) + " added (" + selection.length + " ch)";
            return;
        }
        if (selectionOnly) {
            // Eos: taps on the Live tiles / table rows add to the selection, a tap on a selected channel takes it out,
            // a double tap keeps only that channel (same as the channel direct selects)
            directChannel(ch);
            return;
        }
        tapChannel(ch);
    }

    /** Dragging across tiles: the range from where the drag started. */
    public void touchRange(int a, int b) {
        tokens.clear();
        tokens.add("CHAN");
        tokens.add(Integer.toString(Math.min(a, b) + 1));
        tokens.add("THRU");
        tokens.add(Integer.toString(Math.max(a, b) + 1));
        lastSelection = selection;
        selection = java.util.stream.IntStream.rangeClosed(Math.min(a, b), Math.max(a, b)).toArray();
    }

    /** Real-time clock triggers: cue number (tenths) by time of day in ticks (0-23999), list 1..n; -1 off. */
    public final TreeMap<Integer, Integer> rtc = new TreeMap<>();
    private long lastDay = -1;

    /** Runs show control: a cue whose trigger time has just passed goes. */
    public void dayTime(long t) {
        long d = t % 24000;
        if (lastDay >= 0 && d != lastDay) {
            for (var en : rtc.entrySet()) {
                long at = en.getValue();
                boolean passed = lastDay < d ? at > lastDay && at <= d : at > lastDay || at <= d;
                if (passed && cues.containsKey(en.getKey())) {
                    fadeTo(en.getKey());
                    message = "Show control: Go Cue " + list + "/" + cueName(en.getKey());
                }
            }
        }
        if (lastDay >= 0 && d != lastDay) {
            g5.dayTick(lastDay, d);
        }
        lastDay = d;
    }

    public void tapChannel(int ch) {
        if (!tokens.isEmpty() && isNumber(tokens.get(tokens.size() - 1))) {
            tokens.add("PLUS");
        } else if (tokens.isEmpty()) {
            tokens.add("CHAN");
        }
        tokens.add(Integer.toString(ch + 1));
        // as on the real software, a tapped channel is selected at once
        try {
            int[] sel = parseSelection(tokens);
            lastSelection = selection;
            selection = sel;
        } catch (IllegalArgumentException ignored) {
            // the command line holds more than a channel list
        }
    }

    public void tapCue(int cue) {
        if (tokens.isEmpty() || !tokens.get(tokens.size() - 1).equals("CUE")) {
            tokens.add("CUE");
        }
        tokens.add(cueName(cue));
    }

    /** Runs a command line from inside another command: the line leaves no history entry and no undo step of its own, and an error
     * it raises is thrown on. */
    void nested(List<String> line) {
        List<String> keepLast = lastLine;
        List<List<String>> keepHist = new ArrayList<>(lineHist);
        int hs = history.size(), us = undo.size();
        tokens.clear();
        tokens.addAll(line);
        message = "";
        execute();
        while (history.size() > hs) {
            history.remove(history.size() - 1);
        }
        while (undo.size() > us) {
            undo.pop();
        }
        lastLine = keepLast;
        lineHist.clear();
        lineHist.addAll(keepHist);
        if (message.startsWith("Error")) {
            throw new IllegalArgumentException(message.substring(Math.min(7, message.length())));
        }
    }

    void execute() {
        List<String> t = new ArrayList<>(tokens);
        String cmd = commandLine();
        tokens.clear();
        if (t.isEmpty()) {
            return;
        }
        // Eos: the history lists only completed commands that change manual input or record targets (a plain selection is left out)
        boolean selOnly = t.stream().allMatch(this::isSelectionToken) || t.get(0).equals("TAB");
        if (!selOnly) {
            history.add((patchMode ? "PATCH: " : groupMode ? "BLIND: " : "LIVE: ") + cmd);
        }
        lastLine = new ArrayList<>(t);
        lineHist.remove(lastLine);
        lineHist.add(0, lastLine);
        while (lineHist.size() > 5) {
            lineHist.remove(lineHist.size() - 1);
        }
        repostShown = null;
        if (!t.contains("ADDRESS")) {
            addrLive.clear();
        }
        while (history.size() > 40) {
            history.remove(0);
        }
        CompoundTag before = new CompoundTag();
        save(before, true);
        try {
            int rec = t.indexOf("REC"), sneak = t.indexOf("SNEAK"), effect = t.indexOf("EFFECT");
            if (effect > 0 && t.get(effect - 1).equals("GROUP")) {
                effect = -1; // [Group] [Effect] n collects the channels of an effect, it is a selection
            }
            boolean recOnlyTok = false;
            if (rec < 0 && t.indexOf("RECONLY") > 0) {
                rec = t.indexOf("RECONLY"); // [chans] [Record][Record]
                recOnlyTok = true;
            }
            List<String> recTail = rec < 0 ? List.of() : recTailOf(t, rec, recOnlyTok);
            boolean endsSelection = rec >= 0 || t.indexOf("UPDATE") >= 0 || t.get(0).equals("RECONLY");
            int copy = Math.max(t.indexOf("COPY"), t.indexOf("MOVE"));
            int park = t.indexOf("PARK"), recall = t.indexOf("RECALL");
            int remdim = t.indexOf("REMDIM");
            if (g5.command(t) || g5b.command(t)) {
                // a Gap5 command: fans of references and times, universes, Copy To with the show, Stop All, faders, Rate, events
            } else if (t.contains("FOCUSPT") && focusPointCommand(t)) {
                // a Focus Point command
            } else if (listIndexCommand(t)) {
                // Cue n / Partition [p], Cue n / Solo Mode, Record Partition p (Cue List Index)
            } else if (iconCommand(t)) {
                // Group n Icon k (G6)
            } else if (t.contains("REPLACE") && replaceCommand(t)) {
                // {Replace With}: palettes, presets, cues, effects, groups
            } else if (markCommand(t)) {
                // [chans] [params] Mark Earliest / Earliest M / Cue n (Eos p.605)
            } else if (msCommand(t)) {
                // Magic Sheet n, object looks, Quick Layout (K1-K3)
            } else if (textCommand(t)) {
                // [Chan] Text n (P19)
            } else if (fxHoldCommand(t)) {
                // Effect n Delay / Part (F13)
            } else if (faderListCommand(t)) {
                // Fader n Preset a Preset b ...: a temporary list on a fader (T9)
            } else if (chanPathCommand(t)) {
                // [chans] Cue n Path p: a color path for those channels in that cue
            } else if (manualPathCommand(t)) {
                // [chans] Path p: a color path by hand, stored by the next Record
            } else if (fxEdit >= 0 && fxEditCommand(t)) {
                // an effect editor command
            } else if (curveEdit >= 0 && curveEditCommand(t)) {
                // a curve editor command
            } else if (checkKey(t)) {
                checkCommand(t);
            } else if (t.contains("HILITE") && t.indexOf("REMDIM") == t.indexOf("HILITE") + 1
                    && (t.indexOf("HILITE") == 0 || selectionTokensOnly(t.subList(0, t.indexOf("HILITE"))))
                    && t.subList(t.indexOf("REMDIM") + 1, t.size()).stream().allMatch(x -> x.equals("SLASH") || isNumber(x))) {
                // Eos p.533: [chans] [Highlight] [Rem Dim] [/] [n]: Highlight with its own temporary rem dim level
                int hp = t.indexOf("HILITE");
                if (hp > 0) {
                    lastSelection = selection;
                    rememberSelection(selection);
                    selection = parseSelection(new ArrayList<>(t.subList(0, hp)));
                }
                List<String> num = new ArrayList<>(t.subList(t.indexOf("REMDIM") + 1, t.size()));
                num.remove("SLASH");
                hiRemTemp = num.isEmpty() ? remDimLevel : level(num);
                highlight = true;
                message = "Highlight, Rem Dim " + hiRemTemp;
            } else if (t.get(t.size() - 1).equals("HILITE") && (t.size() == 1 || selectionTokensOnly(t.subList(0, t.size() - 1)))) {
                // [Highlight] [Enter] toggles; [chans] [Highlight] [Enter] selects them and turns it on
                if (t.size() > 1) {
                    int[] old = selection;
                    lastSelection = selection;
                    rememberSelection(selection);
                    selection = parseSelection(new ArrayList<>(t.subList(0, t.size() - 1)));
                    highlight = !(highlight && Arrays.equals(old, selection));
                } else {
                    highlight = !highlight;
                }
                hiTemp = highlight ? hiTemp : -1;
                hiRemTemp = highlight ? hiRemTemp : -1;
                walkList = highlight ? walkList : new int[0];
                message = highlight ? "Highlight" : "Highlight off";
            } else if (t.size() >= 3 && t.get(0).equals("HILITE") && t.get(1).equals("AT")) {
                // {Highlight} [At] 50 [Enter]: a temporary highlight level, until [Highlight] is pressed again
                hiTemp = level(t.subList(2, t.size()));
                highlight = true;
                message = "Highlight at " + hiTemp;
            } else if (t.contains("HOME")) {
                homeCommand(t);
            } else if (t.get(t.size() - 1).equals("DISCRETE") || t.get(t.size() - 1).equals("CLEANUP")) {
                byTypeEdit(t);
            } else if (t.size() == 1 && t.get(0).equals("CAPTUREEN")) {
                captureLatch = !captureLatch;
                message = captureLatch ? "Capture Enable" : "Capture Disable";
            } else if (!t.isEmpty() && t.get(0).equals("ADDRESS")) {
                // {Address} n [At] level [Enter]; {Address} n [Enter] alone selects the address
                int at = t.indexOf("AT");
                if (t.size() == 2 && t.get(1).equals("PARK")) {
                    // {Address} [Park] [Enter]: unparks every address
                    message = "Unparked " + parkedAddr.size() + " addresses";
                    parkedAddr.clear();
                    return;
                }
                int a = (int) number(t, 1);
                if (t.size() > 3 && t.get(2).equals("SLASH") && isNumber(t.get(3))) {
                    // {Address} u [/] n
                    int n = (int) number(t, 3);
                    if (a < 1 || a > UNIVERSES || n < 1 || n > 512) {
                        throw new IllegalArgumentException("universe 1-" + UNIVERSES + ", address 1-512");
                    }
                    a = absAddr(a, n);
                } else if (a >= 1 && a <= 512) {
                    a = absAddr(universe + 1, a);
                }
                if (a < 1 || a > UNIVERSES * 512) {
                    throw new IllegalArgumentException("address 1-" + UNIVERSES * 512);
                }
                if (patchMode && at > 0 && at + 1 < t.size() && !t.get(t.size() - 1).equals("FULL") && !t.get(t.size() - 1).equals("PARK")) {
                    // Patch from the address side: {Address} 513 [At] 8 [Enter] patches channel 8 there
                    int[] pc = parseSelection(new ArrayList<>(t.subList(at + 1, t.size())));
                    if (pc.length == 0) {
                        throw new IllegalArgumentException("no channel");
                    }
                    int nx = a;
                    for (int ch : pc) {
                        patch[ch] = nx;
                        nx += fixtureOwn(ch).slots().length;
                    }
                    int cl = 0;
                    for (int ch : pc) {
                        cl += clearOverlaps(ch);
                    }
                    selection = pc;
                    message = "Chan " + channelRange(pc) + " patched at " + addrStr(a) + (cl > 0 ? " (" + cl + " overlapping unpatched)" : "");
                    return;
                }
                boolean lastFull = t.get(t.size() - 1).equals("FULL");
                if (t.get(t.size() - 1).equals("PARK")) {
                    // {Address} n [At] v [Park]: parks the address; {Address} n [Park] toggles it at its current value
                    if (at > 0 && at < t.size() - 2) {
                        parkedAddr.put(a, Math.round(dmxValue(t.subList(at + 1, t.size() - 1)) * 100 / 255F));
                    } else if (parkedAddr.remove(a) == null) {
                        parkedAddr.put(a, Math.round(Byte.toUnsignedInt(dmxAll()[a - 1]) * 100 / 255F));
                    } else {
                        message = "Address " + a + " unparked";
                        return;
                    }
                    message = "Address " + a + " parked at " + parkedAddr.get(a) + "%";
                    return;
                }
                if (at < 0 && !lastFull) {
                    message = "Address " + a;
                } else if (at == t.size() - 1) {
                    addrLive.remove(a);
                    message = "Address " + a + " released";
                } else {
                    // the level is a DMX value 0-255 (not percent); [Full] is 255
                    int lv = dmxValue(at < 0 ? t.subList(t.size() - 1, t.size()) : t.subList(at + 1, t.size()));
                    addrLive.put(a, lv);
                    message = "Address " + a + " At " + lv;
                }
            } else if (groupMode && groupListCommand(t)) {
                // edited in the Group List
            } else if (remdim >= 0 && rec > remdim) {
                // [chans] [Rem Dim] [Record] ...: the selected channels as they are, every other channel stored at 0
                List<String> head = new ArrayList<>(t.subList(0, remdim));
                int[] keep = head.isEmpty() ? selection : parseSelection(head);
                selection = keep;
                storeOnly = keep.clone();
                storeZeroOthers = true;
                recChans = keep.clone();
                try {
                    record(recTail);
                } finally {
                    storeOnly = null;
                    storeZeroOthers = false;
                    recChans = null;
                }
            } else if (remdim > 0 && rec >= 0 && remdim > rec) {
                // [chans] [Record] [Sub] n [Rem Dim]: the target is narrowed to those channels, the rest stored at 0
                List<String> head = new ArrayList<>(t.subList(0, rec));
                int[] keep = head.isEmpty() ? selection : parseSelection(head);
                selection = keep;
                List<String> tail = new ArrayList<>(t.subList(rec + 1, remdim));
                if (recOnlyTok) {
                    tail.add(0, "RECONLY");
                }
                storeOnly = keep.clone();
                storeZeroOthers = true;
                recChans = keep.clone();
                try {
                    record(tail);
                } finally {
                    storeOnly = null;
                    storeZeroOthers = false;
                    recChans = null;
                }
            } else if (remdim >= 0) {
                remDimCommand(t, remdim);
            } else if (patchMode && !t.contains("PART") && !t.contains("QUERY") && t.stream().anyMatch(PATCH_ATTRS::contains)) {
                patchAttr(t);
            } else if (!t.isEmpty() && t.get(t.size() - 1).equals("CAPTURE") && t.size() > 1) {
                // {chans} {Focus} [Capture] [Enter]: captures those parameters only
                List<String> head = new ArrayList<>(t.subList(0, t.size() - 1));
                int mask = paramMask(head);
                int[] sel = head.isEmpty() ? selection : parseSelection(head);
                int m2 = mask;
                boolean on = Arrays.stream(sel).anyMatch(c -> (capP[c] & m2) != m2);
                for (int ch : sel) {
                    capP[ch] = on ? capP[ch] | mask : capP[ch] & ~mask;
                }
                selection = sel;
                message = (on ? "Captured " : "Released capture of ") + sel.length + " ch";
            } else if (!t.isEmpty() && t.get(t.size() - 1).equals("MAKENULL")) {
                List<String> head = new ArrayList<>(t.subList(0, t.size() - 1));
                int mask = paramMask(head);
                int[] sel = !head.isEmpty() ? parseSelection(head) : selection;
                boolean on = mask != 0 ? Arrays.stream(sel).anyMatch(c -> (nullP[c] & mask) != mask) : Arrays.stream(sel).anyMatch(c -> !nulled[c]);
                for (int ch : sel) {
                    if (mask != 0) {
                        nullP[ch] = on ? nullP[ch] | mask : nullP[ch] & ~mask;
                    } else {
                        nulled[ch] = on;
                        nullP[ch] = 0;
                    }
                }
                selection = sel;
                message = (on ? "Make Null: " : "Null removed: ") + sel.length + " ch";
            } else if (patchMode && t.contains("PREHEAT") && t.indexOf("PREHEAT") > 0) {
                // Patch: [chans] {Preheat} n [Enter]: the channels' preheat level ({Preheat} [Enter] alone clears it)
                int pi = t.indexOf("PREHEAT");
                int[] sel = parseSelection(new ArrayList<>(t.subList(0, pi)));
                boolean preheatPre = pi + 1 < t.size() && t.get(pi + 1).equals("PRESET"); // {Preheat} {Preset}: the Setup > System > Preheat Preset
                int v = preheatPre ? 101 : pi + 1 < t.size() ? (int) Math.max(0, Math.min(100, number(t, pi + 1))) : 0;
                for (int ch : sel) {
                    preheat[ch] = v;
                }
                selection = sel;
                message = (preheatPre ? "Preheat: the Preheat Preset" : "Preheat " + v + "%") + ": " + channelRange(sel);
            } else if (t.size() >= 2 && t.get(t.size() - 1).equals("BLOCK") && (t.get(0).equals("CHAN") || isNumber(t.get(0)))) {
                int[] sel = parseSelection(new ArrayList<>(t.subList(0, t.size() - 1)));
                selection = sel;
                blockChannels(sel);
            } else if (!t.contains("UPDATE") && (t.get(t.size() - 1).equals("MAKEMAN") || t.get(t.size() - 1).equals("MAKEABS"))) {
                makeVerb(t);
            } else if (t.size() == 1 && t.get(0).equals("PARK")) {
                // [Park] [Enter]: unpark every channel, after a confirm
                if (!confirmed) {
                    confirmLine = new ArrayList<>(lastLine);
                    message = "Unpark all channels? [Enter] to confirm";
                    return;
                }
                int n = 0;
                for (int ch = 0; ch < CHANNELS; ch++) {
                    n += parked[ch] >= 0 || parkScale[ch] >= 0 || parkP[ch] != 0 ? 1 : 0;
                    parkP[ch] = 0;
                    parked[ch] = -1;
                    parkScale[ch] = -1;
                }
                message = "Unparked " + n + " ch";
            } else if (!t.isEmpty() && t.get(0).equals("MINUS") && rec > 0) {
                // negative store: [-] chans / {Color} / [Sub] n [Record] ... leaves those channels or categories out
                List<String> head = takeCats(new ArrayList<>(t.subList(1, rec)), true);
                int[] ex = new int[0];
                int si = head.indexOf("SUB");
                if (si >= 0) {
                    int sb = subIndex(head, si + 1);
                    List<Integer> chs = new ArrayList<>();
                    for (int ch = 0; ch < CHANNELS; ch++) {
                        if (subContent[sb][ch] != 0) {
                            chs.add(ch);
                        }
                    }
                    ex = chs.stream().mapToInt(Integer::intValue).toArray();
                } else if (!head.isEmpty()) {
                    ex = parseSelection(head);
                }
                storeExclude = ex;
                try {
                    record(recTail);
                } finally {
                    storeExclude = null;
                    clearCats();
                }
            } else if (!t.isEmpty() && !t.contains("AT") && !t.contains("CUE") && (t.get(t.size() - 1).equals("ASSERT") || t.get(t.size() - 1).equals("MARK"))
                    && isNumber(t.get(Math.max(0, t.size() - 2)))) {
                // [chans] {Assert} / [Mark] [Enter]: channel-level flags, red until recorded
                boolean as = t.get(t.size() - 1).equals("ASSERT");
                int[] sel = parseSelection(new ArrayList<>(t.subList(0, t.size() - 1)));
                for (int ch : sel) {
                    if (as) {
                        progAssert[ch] = !progAssert[ch];
                    } else {
                        progMark[ch] = !progMark[ch];
                        progMarkMask[ch] = 0;
                        progMarkTo[ch] = -1;
                        progMarkEmg[ch] = false;
                    }
                }
                selection = sel;
                message = (as ? "Assert: " : "Mark: ") + sel.length + " ch (recorded with the next cue)";
            } else if (!t.isEmpty() && !t.get(0).equals("CUE") && !t.contains("AT") && !t.contains("REC") && t.contains("TIME")
                    && t.indexOf("TIME") > 0 && isSelectionToken(t.get(0))) {
                // discrete timing: [chans] [Time] n, [chans] {Color} [Time] n (a palette key names the category)
                int ti = t.indexOf("TIME");
                int k = 0;
                List<String> head = new ArrayList<>(t.subList(0, ti));
                if (!head.isEmpty() && (head.get(head.size() - 1).equals("FP") || head.get(head.size() - 1).equals("CP") || head.get(head.size() - 1).equals("BP"))) {
                    String cat = head.remove(head.size() - 1);
                    k = cat.equals("FP") ? 1 : cat.equals("CP") ? 2 : 3;
                }
                int v = ti + 1 < t.size() ? time(t, ti + 1) : -1;
                int[] sel = head.isEmpty() ? selection : parseSelection(head);
                for (int ch : sel) {
                    progTime[ch * 4 + k] = v;
                }
                selection = sel;
                message = "Discrete time " + (v < 0 ? "removed" : v / 10F + " s") + ": " + sel.length + " ch";
            } else if (!t.isEmpty() && (t.get(0).equals("PLUS") || t.get(0).equals("MINUS")) && !patchMode) {
                // [+] / [-] edit the current selection
                int at = t.indexOf("AT");
                List<Integer> l = new ArrayList<>();
                for (int c : selection) {
                    l.add(c);
                }
                int[] more = parseSelection(new ArrayList<>(t.subList(1, at < 0 ? t.size() : at)));
                for (int c : more) {
                    l.remove(Integer.valueOf(c));
                    if (t.get(0).equals("PLUS")) {
                        l.add(c);
                    }
                }
                rememberSelection(selection);
                selection = l.stream().mapToInt(Integer::intValue).toArray();
                if (at >= 0) {
                    List<String> rest = new ArrayList<>(t.subList(at, t.size()));
                    levels(rest);
                }
                message = selection.length + " ch selected";
            } else if (t.size() >= 3 && t.get(0).equals("CUE") && t.get(t.size() - 1).equals("NOTE")) {
                startNote(t.subList(0, t.size() - 1));
            } else if (!t.isEmpty() && t.get(t.size() - 1).equals("LABEL") && !t.contains("REC") && !t.contains("RECONLY")) {
                startLabel(t.subList(0, t.size() - 1)); // Record ... Label records first (below), then names
            } else if (t.contains("QUERY")) {
                int qi = t.indexOf("QUERY");
                int[] within = qi > 0 ? parseSelection(new ArrayList<>(t.subList(0, qi))) : null;
                queryWithin = within;
                boolean qdel = patchMode && t.get(t.size() - 1).equals("DEL");
                try {
                    query(t.subList(qi + 1, qdel ? t.size() - 1 : t.size()));
                } finally {
                    queryWithin = null;
                }
                if (qdel) { // Eos: [Query] {Unpatched} [Delete] [Enter] [Enter]
                    if (!confirmed && deleteConfirm) {
                        confirmLine = new ArrayList<>(lastLine);
                        message = "Delete " + selection.length + " queried channels? [Enter] to confirm";
                        return;
                    }
                    deleteChannels(selection);
                }
            } else if (recall >= 0) {
                // {chans} {Focus} [Recall From] source {Color}: only those parameters; no channels: the source's channels
                List<String> rhead = new ArrayList<>(t.subList(0, recall));
                List<String> src = new ArrayList<>(t.subList(recall + 1, t.size()));
                int rmask = paramMask(rhead) | paramMask(src);
                boolean onlyLev = src.remove("ONLYLEV"), onlyAct = src.remove("ONLYACT"), htp = src.remove("HTP");
                int sk = src.indexOf("SNEAK");
                int sneakT = -1;
                if (sk >= 0) {
                    sneakT = sk + 1 < src.size() && isNumber(src.get(sk + 1)) ? (int) Math.round(number(src, sk + 1) * 10) : sneakTime;
                    while (src.size() > sk) {
                        src.remove(src.size() - 1);
                    }
                }
                boolean makeAbs = src.remove("MAKEABS");
                if (onlyLev) {
                    rmask |= 1;
                }
                int[] sel = !rhead.isEmpty() ? parseSelection(rhead) : selection;
                if (!src.isEmpty() && src.get(0).equals("GROUP")) {
                    // Recall From Group n: the group's channels as they are on stage now (Make Absolute drops palette references)
                    int[] gc = groups.get(tnum(src, 1));
                    if (gc == null) {
                        throw new IllegalArgumentException("no group " + src.get(1));
                    }
                    if (sel.length == 0) {
                        sel = gc.clone();
                    }
                    for (int ch : sel) {
                        prog[ch] = Math.round(base(ch));
                        for (int q = 0; q < NP; q++) {
                            if (hasParam(ch, q)) {
                                progP[ch][q] = Math.round(paramOut(ch, q));
                            }
                        }
                        if (makeAbs) {
                            Arrays.fill(progRef[ch], -1);
                        }
                    }
                    selection = sel;
                    message = "Recalled " + sel.length + " ch from Group " + src.get(1);
                    return;
                }
                if (!src.isEmpty() && src.get(0).equals("PARK")) {
                    if (sel.length == 0) {
                        sel = java.util.stream.IntStream.range(0, CHANNELS).filter(c -> parked[c] >= 0 || parkP[c] != 0).toArray();
                    }
                    for (int ch : sel) {
                        if (parked[ch] >= 0 && (rmask == 0 || (rmask & 1) != 0)) {
                            prog[ch] = parked[ch];
                        }
                        for (int q = 0; q < NP; q++) {
                            if ((parkP[ch] & bitOf(q)) != 0 && (rmask == 0 || (rmask & bitOf(q)) != 0)) {
                                progP[ch][q] = parkPV[ch][q];
                            }
                        }
                    }
                    selection = sel;
                    message = "Recalled " + sel.length + " ch from Park";
                    return;
                }
                if (sel.length == 0 && !src.isEmpty() && (src.get(0).equals("CUE") || isNumber(src.get(0)))) {
                    int ri0 = cueRef(src, src.get(0).equals("CUE") ? 1 : 0);
                    Cue c0 = lists.get(refList).get(refKey);
                    sel = c0 == null ? new int[0] : java.util.stream.IntStream.range(0, CHANNELS).filter(c -> c0.expl[c]).toArray();
                }
                if ((rmask != 0 || onlyAct || htp || sneakT >= 0) && !src.isEmpty() && (src.get(0).equals("CUE") || isNumber(src.get(0)))) {
                    int ri1 = cueRef(src, src.get(0).equals("CUE") ? 1 : 0);
                    TreeMap<Integer, Cue> rc1 = lists.get(refList);
                    if (rc1.get(refKey) == null) {
                        throw new IllegalArgumentException("no such cue");
                    }
                    for (int ch : sel) {
                        int lvl = trackedLevel(rc1, refKey, ch);
                        if (onlyAct && lvl <= 0) {
                            continue; // {Only Active}: channels the cue has up
                        }
                        if ((rmask == 0 || (rmask & 1) != 0) && (!htp || lvl > Math.round(output(ch)))) {
                            if (sneakT >= 0) {
                                sneak(new int[] {ch}, lvl, false, sneakT);
                            } else {
                                prog[ch] = lvl;
                            }
                        }
                        for (int q = 0; q < NP && !onlyLev; q++) {
                            if (rmask == 0 || (rmask & bitOf(q)) != 0) {
                                int pv = trackedParam(rc1, refKey, ch, q);
                                if (!htp || pv > Math.round(paramOut(ch, q))) {
                                    progP[ch][q] = pv;
                                }
                            }
                        }
                    }
                    selection = sel;
                    message = "Recalled " + sel.length + " ch from Cue " + refList + "/" + cueName(refKey);
                    return;
                }
                if (!src.isEmpty() && palKind(src.get(0)) >= 0) {
                    // Recall From a palette or preset: its values, as plain (absolute) values
                    int[] keepSel = selection;
                    selection = sel;
                    recallPalette(palKind(src.get(0)), tnum(src, 1));
                    for (int ch : sel) {
                        Arrays.fill(progRef[ch], -1);
                    }
                    message = "Recalled " + sel.length + " ch from " + label(src.get(0)) + " " + (int) number(src, 1);
                    selection = sel.length > 0 ? sel : keepSel;
                    return;
                }
                if (!src.isEmpty() && src.get(0).equals("SUB")) {
                    int sb = subIndex(src, 1);
                    for (int ch : sel) {
                        prog[ch] = subContent[sb][ch];
                        for (int q = 0; q < NP; q++) {
                            if (sp(sb)[ch * NP + q] >= 0) {
                                progP[ch][q] = sp(sb)[ch * NP + q];
                            }
                        }
                    }
                    selection = sel;
                    message = "Recalled " + sel.length + " ch from Sub " + (sb + 1);
                    return;
                }
                int i = !src.isEmpty() && src.get(0).equals("CUE") ? 1 : 0;
                int ri = cueRef(src, i);
                TreeMap<Integer, Cue> rcues = lists.get(refList);
                Cue rc = rcues.get(refKey);
                if (rc == null || ri != src.size()) {
                    throw new IllegalArgumentException("no such cue");
                }
                for (int ch : sel) {
                    prog[ch] = trackedLevel(rcues, refKey, ch);
                    for (int q = 0; q < NP; q++) {
                        progP[ch][q] = trackedParam(rcues, refKey, ch, q);
                    }
                }
                selection = sel;
                message = "Recalled " + sel.length + " ch from Cue " + refList + "/" + cueName(refKey);
            } else if (park > 0) {
                int at = t.indexOf("AT");
                List<String> phead = new ArrayList<>(t.subList(0, at > 0 && at < park ? at : park));
                int pmask = paramMask(phead);
                if (pmask != 0 && pmask != 1) {
                    // {chans} {Pan} [Park]: parks those parameters at their value (or at the one typed after [At]); again unparks
                    int[] sel = phead.isEmpty() ? selection : parseSelection(phead);
                    int pm = pmask & ~1;
                    boolean typed = at > 0 && at + 1 < park && !t.get(at + 1).equals("SLASH");
                    boolean on = typed || Arrays.stream(sel).anyMatch(c -> (parkP[c] & pm) != pm);
                    for (int ch : sel) {
                        for (int q = 0; q < NP; q++) {
                            if ((pm & bitOf(q)) == 0 || !hasParam(ch, q)) {
                                continue;
                            }
                            if (on) {
                                parkPV[ch][q] = typed ? level(t.subList(at + 1, park)) : Math.round(paramOut(ch, q));
                                parkP[ch] |= bitOf(q);
                            } else {
                                parkP[ch] &= ~bitOf(q);
                            }
                        }
                        if ((pmask & 1) != 0) {
                            parked[ch] = on ? Math.round(output(ch)) : -1;
                        }
                    }
                    selection = sel;
                    message = (on ? "Park: " : "Unparked: ") + sel.length + " ch";
                    return;
                }
                int[] sel = parseSelection(phead);
                boolean atPark = at == park - 1;
                boolean scaled = at > 0 && at + 1 < park && t.get(at + 1).equals("SLASH");
                // a plain [Park] on a mixed list unparks all of it (when any is parked), never swaps each channel
                boolean anyParked = at < 0 && Arrays.stream(sel).anyMatch(c -> parked[c] >= 0 || parkScale[c] >= 0 || parkP[c] != 0);
                for (int ch : sel) {
                    if (anyParked) {
                        parkP[ch] = 0;
                        parked[ch] = -1;
                        parkScale[ch] = -1;
                        continue;
                    }
                    if (scaled) {
                        // [At] [/] n [Park]: scaled park, n percent of the live intensity
                        parkScale[ch] = (int) number(t, at + 2);
                        parked[ch] = -1;
                    } else if (parkScale[ch] >= 0 && !(at > 0 && at < park && !atPark)) {
                        parkScale[ch] = -1;
                    } else {
                        parked[ch] = at > 0 && at < park && !atPark ? level(t.subList(at + 1, park)) : parked[ch] >= 0 ? -1 : Math.round(output(ch));
                    }
                }
                selection = sel;
                message = "Park: " + sel.length + " ch";
            } else if (effect >= 0 && effect + 1 < t.size() && t.contains("LEARN") && t.contains("TIME") && t.indexOf("LEARN") > effect + 1) {
                // Eos p.662: [Effect] n [Learn] [Time]: Sample BPM; [Time] [Time]: Discrete Steps
                int n = (int) number(t, effect + 1);
                Effects.Effect le = fx.effects.get(n);
                if (le == null) {
                    throw new IllegalArgumentException("no effect " + n);
                }
                learnDiscrete = t.indexOf("TIME") != t.lastIndexOf("TIME");
                if (!learnDiscrete && le.type != Effects.STEP && le.type != Effects.ABSOLUTE) {
                    throw new IllegalArgumentException("BPM: step-based and absolute effects only");
                }
                learnFx = n;
                learnAdded = false;
                learnTaps.clear();
                learnStep = 0;
                fxEdit = n;
                fxStep = 0;
                displays.openAuto(1, Displays.EFFECTS);
                syncMode();
                message = "Effect " + n + " Learn Time " + (learnDiscrete ? "Discrete Steps" : "Sample BPM") + " (Enter taps, Learn ends)";
            } else if (!t.isEmpty() && t.get(0).equals("LEARN")) {
                // Eos: [Learn] n [Enter] (or [Learn] [Macro] n) starts recording macro n; [Learn] again ends it
                learning = (int) number(t, t.size() > 1 && t.get(1).equals("MACRO") ? 2 : 1);
                macros.put(learning, new ArrayList<>());
                message = "Learning Macro " + learning + " (press Learn to end)";
            } else if (!t.isEmpty() && t.get(0).equals("MACRO") && copy < 0 && g3.macroProp(t)) {
                return;
            } else if (!t.isEmpty() && t.get(0).equals("MACRO") && copy < 0) {
                int mn = (int) number(t, 1);
                if (!macros.containsKey(mn)) {
                    throw new IllegalArgumentException("no macro " + t.get(1));
                }
                startMacro(mn);
                stepMacros();
                message = "Running Macro " + mn;
            } else if (effect >= 0 && rec < 0 && copy < 0 && !t.get(0).equals("DEL")) {
                int[] sel = effect > 0 ? parseSelection(t.subList(0, effect)) : selection;
                if (effect + 1 >= t.size()) {
                    // [chans] [Effect] [Enter]: stops every effect on those channels ([Effect] alone: all of them)
                    stopFx(-1, effect > 0 ? sel : null);
                    message = effect > 0 ? "Effects stopped on " + channelRange(sel) : "Effects stopped";
                    return;
                }
                int n = (int) number(t, effect + 1);
                if (effect + 2 < t.size() && g3.fxVerb(t.get(effect + 2)) && fxEdit != n) {
                    g3.fxStatus(t, effect, sel, n); // Effect Status: Rate, Size, Forms, Axis, Attributes, Restart Effect
                    return;
                }
                if (effect + 2 < t.size() && t.get(effect + 2).equals("BPM")) {
                    // [Effect] n [BPM] 120: the cycle time from a tempo (a cycle per beat)
                    if (!fx.effects.containsKey(n)) {
                        throw new IllegalArgumentException("no effect " + n);
                    }
                    double bpm = number(t, effect + 3);
                    if (bpm < 1 || bpm > 1000) {
                        throw new IllegalArgumentException("BPM 1-1000");
                    }
                    if (fxEdit != n && fx.running.stream().anyMatch(x -> x.effect() == n && x.stopAt() < 0)) {
                        // Eos p.663: with the effect running (and its editor closed) {BPM} is a cue level override: the speed of
                        // the running effect changes, the step / action times do not; with channels typed, only theirs
                        if (fx.overrideBpm(n, effect > 0 ? sel : null, bpm) == 0) {
                            throw new IllegalArgumentException("effect " + n + " does not run on those channels");
                        }
                        message = "Effect " + n + (effect > 0 ? " on " + channelRange(sel) : "") + " at " + (int) bpm + " BPM (cue level override)";
                        return;
                    }
                    Effects.Effect be = fx.effects.get(n);
                    if (be.type != Effects.STEP && be.type != Effects.ABSOLUTE) {
                        // Eos: BPM can be set for step-based and absolute effects only
                        throw new IllegalArgumentException("BPM: step-based and absolute effects only");
                    }
                    be.cycle = (int) Math.max(1, Math.round(600 / bpm) * (be.type == Effects.STEP ? Math.max(1, be.steps) : 1));
                    be.bpm = (int) Math.round(bpm);
                    message = "Effect " + n + " at " + (int) bpm + " BPM";
                    return;
                }
                if (!fx.effects.containsKey(n)) {
                    if (n < 1 || n > 9999) {
                        throw new IllegalArgumentException("effect 1-9999");
                    }
                    fx.create(n);
                    message = "Effect " + n + " created (Relative, Intensity)";
                }
                if (effect + 2 >= t.size() && sel.length == 0) {
                    // [Effect] n [Enter] with no channels opens the effect editor on it
                    fxEdit = n;
                    fxStep = 0;
                    softPage = 0;
                    g3.fxSelect(n);
                    displays.openAuto(1, Displays.EFFECTS);
                    syncMode();
                    message = "Effect " + n + " editor: " + Effects.TYPES[fx.effects.get(n).type] + " (Done to leave)";
                    return;
                }
                boolean out = effect + 2 < t.size() && t.get(effect + 2).equals("OUT");
                if (out) {
                    stopFx(n, sel.length > 0 ? sel : null);
                    message = "Effect " + n + " stopped";
                } else {
                    if (sel.length == 0) {
                        throw new IllegalArgumentException("no channels selected");
                    }
                    fx.start(n, sel, Effects.MANUAL, null, 0, elemsFor(sel));
                    message = "Effect " + n + " (" + Effects.TYPES[fx.effects.get(n).type] + ") on " + sel.length + " ch";
                }
                selection = sel;
                if (!out) {
                    g3.fxSelect(n); // the encoders are this effect's Rate, Size, Shape and Axis
                }
            } else if (copy > 0) {
                copyMove(t.subList(0, copy), t.get(copy).equals("MOVE"), t.subList(copy + 1, t.size()));
            } else if (rec > 0) {
                // [chans] {Focus} {Color} [Record] [Cue] n: a selective store of those channels (and those parameters only)
                List<String> head = takeCats(new ArrayList<>(t.subList(0, rec)), false);
                selection = head.isEmpty() ? selection : parseSelection(head);
                storeOnly = t.size() > rec + 1 && t.get(rec + 1).equals("CUE") ? selection.clone() : null;
                recChans = selection.clone();
                try {
                    record(recTail);
                } finally {
                    storeOnly = null;
                    recChans = null;
                    clearCats();
                }
            } else if (t.indexOf("UPDATE") > 0) {
                // [chans] [Update] target: adds the channels to it
                recChans = parseSelection(new ArrayList<>(t.subList(0, t.indexOf("UPDATE"))));
                try {
                    update(t.subList(t.indexOf("UPDATE") + 1, t.size()));
                } finally {
                    recChans = null;
                }
            } else if (t.size() >= 3 && t.indexOf("DEL") > 0 && t.indexOf("DEL") + 1 < t.size()
                    && (t.get(t.indexOf("DEL") + 1).equals("GROUP") || palKind(t.get(t.indexOf("DEL") + 1)) >= 0)) {
                // [chans] [Delete] [Group] n / [Palette] n: those channels come out of it
                int di = t.indexOf("DEL");
                int[] chs = parseSelection(new ArrayList<>(t.subList(0, di)));
                List<String> tg = t.subList(di + 1, t.size());
                int n = tnum(tg, 1);
                if (tg.get(0).equals("GROUP")) {
                    int[] g = groups.get(n);
                    if (g == null) {
                        throw new IllegalArgumentException("no group " + n);
                    }
                    groups.put(n, Arrays.stream(g).filter(c -> !contains(chs, c)).toArray());
                    message = "Removed " + chs.length + " ch from Group " + n;
                } else {
                    int[] pv = palettes.get(tg.get(0)).get(n);
                    if (pv == null) {
                        throw new IllegalArgumentException("no " + label(tg.get(0)) + " " + n);
                    }
                    for (int c : chs) {
                        for (int q = -1; q < NP; q++) {
                            pv[palSlot(c, q < 0 ? INT : q)] = -1;
                        }
                    }
                    message = "Removed " + chs.length + " ch from " + label(tg.get(0)) + " " + n;
                }
            } else if (sneak >= 0) {
                sneakCommand(t, sneak);
            } else switch (t.get(0)) {
                case "GOTOCUE" -> goToCue(new ArrayList<>(t.subList(1, t.size())));
                case "REC" -> record(t.subList(1, t.size()));
                case "CUE" -> cueCommand(t.subList(1, t.size()));
                case "DEL" -> delete(t.subList(1, t.size()));
                case "RECONLY" -> record(t);
                case "SNAPSHOT" -> {
                    // [Snapshot] n [Enter]: brings back the displays of that snapshot
                    int sn = (int) number(t, 1);
                    if (!snapshots.containsKey(sn)) {
                        throw new IllegalArgumentException("no snapshot " + sn);
                    }
                    if (t.size() > 2) {
                        snapshotElements(sn, t);
                        return;
                    }
                    recallSnapshot(snapshots.get(sn));
                    message = "Snapshot " + sn + (labels.containsKey("SNAPSHOT " + sn) ? ": " + labels.get("SNAPSHOT " + sn) : "");
                }
                case "UPDATE" -> update(t.subList(1, t.size()));
                case "CURVE" -> {
                    // {Curve} n [Enter]: opens (and makes) curve n of the show in the curve editor
                    int n = t.size() > 1 ? (int) number(t, 1) : 0;
                    if (n < 1 || n > 899) {
                        throw new IllegalArgumentException("curve 1-899 (901-907 are built in)");
                    }
                    boolean fresh = !curves.containsKey(n);
                    curves.computeIfAbsent(n, k -> new Curve());
                    curveEdit = n;
                    softPage = 0;
                    displays.openAuto(1, Displays.CURVES);
                    syncMode();
                    message = "Curve " + n + (fresh ? " created" : "") + ": Draw p At v, Form, Points, Stepped, Interpolated (Done to leave)";
                }
                case "TAB" -> {
                    if (t.size() == 1) {
                        // [Tab] alone: focus to the next open tab
                        displays.nextFocus();
                        syncMode();
                        int ft = displays.current(displays.focus);
                        message = "Focus: Tab " + ft + " " + Displays.def(ft).name();
                        return;
                    }
                    int n = (int) number(t, 1);
                    String ts = t.get(1);
                    if (ts.contains(".")) {
                        // [Tab] n [.] i: instance i of the display (Tab 1.2 = a second Live tab)
                        int inst = Integer.parseInt(ts.substring(ts.indexOf('.') + 1).isEmpty() ? "1" : ts.substring(ts.indexOf('.') + 1));
                        if (inst > 1 && !Displays.multi(n)) {
                            throw new IllegalArgumentException("Tab " + n + " has one instance");
                        }
                        if (inst < 1 || inst > 9) {
                            throw new IllegalArgumentException("instance 1-9");
                        }
                        displays.openAuto(displays.focus, n + 1000 * (inst - 1));
                        syncMode();
                        message = "Tab " + n + "." + inst + ": " + Displays.tabName(n);
                        return;
                    }
                    displays.openAuto(displays.focus, n);
                    syncMode();
                    message = "Tab " + n + ": " + Displays.def(n).name();
                }
                case "IP", "FP", "CP", "BP", "PRESET" -> {
                    int opt = t.size() == 3 ? Arrays.asList(PAL_OPTS).indexOf(t.get(2)) : -1;
                    if (opt >= 0) {
                        // [CP] n {Absolute} / {Locked} / {By Type} [Enter]
                        int n = tnum(t, 1);
                        if (!palettes.get(t.get(0)).containsKey(n)) {
                            throw new IllegalArgumentException("no " + PAL_NAMES[palKind(t.get(0))] + " " + tname(n));
                        }
                        togglePalFlag(palKind(t.get(0)), n, 1 << opt);
                        return;
                    }
                    if (blind && t.size() == 2) {
                        // in Blind, a palette or preset number opens it as the Blind target
                        int n = tnum(t, 1);
                        if (!palettes.get(t.get(0)).containsKey(n)) {
                            throw new IllegalArgumentException("no " + PAL_NAMES[palKind(t.get(0))] + " " + tname(n));
                        }
                        blindKind = t.get(0);
                        blindKey = n;
                        message = "Blind: " + blindTitle();
                    } else if (t.size() >= 4 && t.get(2).equals("AT") && t.get(0).equals("IP")) {
                        // T4: [Intensity Palette] 5 [At] 50 recalls in proportion and breaks the link
                        palScale = Math.max(0, Math.min(100, level(t.subList(3, t.size()))));
                        try {
                            recallPalette(0, tnum(t, 1));
                        } finally {
                            palScale = 100;
                        }
                    } else {
                        recallPalette(palKind(t.get(0)), tnum(t, 1));
                    }
                }
                case "SUB" -> {
                    int s = subIndex(t, 1);
                    if (blind && t.size() == 2) {
                        blindKind = "SUB";
                        blindKey = s;
                        message = "Blind: " + blindTitle();
                        return;
                    }
                    if (t.size() >= 3 && t.get(2).equals("EXECUTE")) {
                        g3.execute(t, 2, null, s); // [Sub] n [Execute] ...: the sub's triggers
                        return;
                    }
                    if (t.size() == 4 && t.get(2).equals("MACRO") && isNumber(t.get(3))) {
                        // M4: [Sub] n [Macro] m: the sub's button fires the macro (Macro 0 unlinks)
                        subMacro[s] = (int) number(t, 3);
                        message = "Sub " + (s + 1) + (subMacro[s] > 0 ? " button runs Macro " + subMacro[s] : " macro cleared");
                        return;
                    }
                    if (t.size() > 2 && t.get(2).equals("TIME")) {
                        // [Sub] n [Time] up [Time] dwell [Time] down; [Time] [Enter] resets
                        List<Integer> v = new ArrayList<>();
                        for (int i = 3; i < t.size(); i++) {
                            if (isNumber(t.get(i))) {
                                v.add(time(t, i));
                            }
                        }
                        subUp[s] = v.size() > 0 ? v.get(0) : 0;
                        subDwell[s] = v.size() > 1 ? v.get(1) : 0;
                        subDown[s] = v.size() > 2 ? v.get(2) : 0;
                        message = "Sub " + (s + 1) + " bump time " + subUp[s] / 10F + " / " + subDwell[s] / 10F + " / " + subDown[s] / 10F;
                        return;
                    }
                    expect(t, 2, "AT");
                    setSub(s, level(t.subList(3, t.size())));
                }
                default -> levels(t);
            }
            if (message.isEmpty() || message.startsWith("Error")) {
                message = cmd;
            }
            if (endsSelection && confirmLine == null && !message.startsWith("Error")) {
                // Record and Update end the selection (a manual action after it brings the last selection back)
                if (selection.length > 0) {
                    reselect = selection;
                }
                selection = new int[0];
                walkList = new int[0];
            }
            if (!selOnly) {
                undo.push(before);
                redo.clear();
                histRedo.clear();
            }
            editCount++;
            while (undo.size() > 100) {
                undo.removeLast();
            }
        } catch (IllegalArgumentException e) {
            message = "Error: " + e.getMessage() + " (" + cmd + ")";
            if (!selOnly && !history.isEmpty()) {
                history.remove(history.size() - 1); // a command that failed is not listed
            }
        }
    }

    /** Takes the category words ({Intensity} {Focus} {Color} {Beam}), the CIA's parameter tokens and bare palette keys out of the
     * words before a Record: they choose what a selective store takes (or, negative, leaves out). */
    private List<String> takeCats(List<String> head, boolean excl) {
        int mask = 0;
        boolean[] ps = null;
        for (int j = 0; j < head.size(); ) {
            String x = head.get(j);
            boolean bare = j + 1 >= head.size() || !isNumber(head.get(j + 1));
            int bit = switch (x) {
                case "CATINT" -> 1;
                case "CATFOCUS" -> 2;
                case "CATCOLOR" -> 4;
                case "CATBEAM" -> 8;
                case "IP" -> bare ? 1 : 0;
                case "FP" -> bare ? 2 : 0;
                case "CP" -> bare ? 4 : 0;
                case "BP" -> bare ? 8 : 0;
                default -> 0;
            };
            if (bit != 0) {
                mask |= bit;
                head.remove(j);
            } else if (x.equals("CATSHUTTER")) {
                if (ps == null) {
                    ps = new boolean[NP + 1];
                }
                for (int q : ENC_PARAMS[3]) {
                    ps[q + 1] = true;
                }
                head.remove(j);
            } else if (x.startsWith("PARAM")) {
                if (ps == null) {
                    ps = new boolean[NP + 1];
                }
                ps[Integer.parseInt(x.substring(5)) + 1] = true;
                head.remove(j);
            } else {
                j++;
            }
        }
        if (excl) {
            storeExclCats = mask;
            storeParamExcl = ps;
        } else if (mask != 0 || ps != null) {
            storeCats = mask;
            storeParamSel = ps;
        }
        return head;
    }

    private void clearCats() {
        storeCats = -1;
        storeExclCats = 0;
        storeParamSel = null;
        storeParamExcl = null;
    }

    /** What follows the Record key in {@code t}: after a double-pressed Record (Record Only) it keeps the RECONLY token. */
    private static List<String> recTailOf(List<String> t, int rec, boolean only) {
        List<String> tail = new ArrayList<>(t.subList(rec + 1, t.size()));
        if (only) {
            tail.add(0, "RECONLY");
        }
        return tail;
    }

    /** The selection Record / Update ended; the next manual action without channels takes it back. */
    private int[] reselect;

    private static void expect(List<String> t, int i, String token) {
        if (i >= t.size() || !t.get(i).equals(token)) {
            throw new IllegalArgumentException("expected " + label(token));
        }
    }

    static double number(List<String> t, int i) {
        if (i >= t.size() || !isNumber(t.get(i))) {
            throw new IllegalArgumentException("expected a number");
        }
        try {
            return Double.parseDouble(t.get(i));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("bad number");
        }
    }

    static int cueKey(List<String> t, int i) {
        int k = (int) Math.round(number(t, i) * 1000);
        if (k <= 0 || k > 9_999_999) {
            throw new IllegalArgumentException("bad cue number");
        }
        return k;
    }

    private static int subIndex(List<String> t, int i) {
        int s = (int) number(t, i);
        if (s < 1 || s > SUBS) {
            throw new IllegalArgumentException("sub 1-" + SUBS);
        }
        return s - 1;
    }

    /** An address level: a DMX value 0-255, or [Full] (255) / [Out] (0). */
    private static int dmxValue(List<String> v) {
        if (v.size() == 1 && v.get(0).equals("FULL")) {
            return 255;
        }
        if (v.size() == 1 && v.get(0).equals("OUT")) {
            return 0;
        }
        int n = (int) number(v, 0);
        if (v.size() != 1 || n < 0 || n > 255) {
            throw new IllegalArgumentException("DMX value 0-255");
        }
        return n;
    }

    static int timeOf(List<String> t, int i) {
        return time(t, i);
    }

    int levelOf(List<String> t) {
        return level(t);
    }

    private static int level(List<String> t) {
        if (t.size() == 1 && t.get(0).equals("FULL")) {
            return 100;
        }
        if (t.size() == 1 && t.get(0).equals("OUT")) {
            return 0;
        }
        if (t.size() == 1) {
            // Eos: a single digit is tens ([At] [5] = 50 %); type 05 for 5 %
            String d = t.get(0);
            double v = d.length() == 1 && Character.isDigit(d.charAt(0)) ? number(t, 0) * 10 : number(t, 0);
            return (int) Math.max(0, Math.min(100, Math.round(v)));
        }
        throw new IllegalArgumentException("expected a level");
    }

    /** [sel] [Rem Dim] [Enter], [sel] [At] n [Rem Dim] [Enter], [sel] [Rem Dim] n / [/] n [Enter]: every other lit channel
     * dims to the Rem Dim level (it only lowers; parked and sub-held channels stay). [Rem Dim] again puts the stage back. */
    private void remDimCommand(List<String> t, int i) {
        List<String> head = new ArrayList<>(t.subList(0, i));
        if (!head.isEmpty()) {
            levels(head);
        }
        List<String> v = t.subList(i + 1, t.size());
        boolean prop = !v.isEmpty() && v.get(0).equals("SLASH");
        int lv = v.isEmpty() ? remDimLevel : level(prop ? v.subList(1, v.size()) : v);
        // Eos p.488: Live Rem Dim Level may be a preset (used when no level is typed): each channel in it dims to its own intensity
        int rp = v.isEmpty() ? remDimPreset : 0;
        if (!remDim) {
            remDimSaved = prog.clone();
        }
        int n = 0;
        for (int ch = 0; ch < CHANNELS; ch++) {
            float o = base(ch);
            if (contains(selection, ch) || o <= 0 || parked[ch] >= 0 || sub(ch) >= o) {
                continue;
            }
            int to = prop ? Math.round(o * lv / 100F) : lv;
            if (rp > 0) {
                int pl = presetLevel(rp, ch, -1);
                if (pl < 0) {
                    continue; // not in the preset: not affected
                }
                to = pl;
            }
            if (to < o) {
                prog[ch] = to;
                n++;
            }
        }
        remDim = true;
        remDimLive = true;
        message = "Rem Dim: " + n + " ch";
    }

    /** {Make Manual}: the selection's current values become manual. {Make Absolute}: palette references become values. */
    private void makeVerb(List<String> t) {
        boolean man = t.get(t.size() - 1).equals("MAKEMAN");
        List<String> head = new ArrayList<>(t.subList(0, t.size() - 1));
        int mask = paramMask(head);
        int[] sel = !head.isEmpty() ? parseSelection(head) : selection;
        for (int ch : sel) {
            if (mask != 0) {
                // Make Manual / Make Absolute on single parameters or categories
                if ((mask & 1) != 0) {
                    if (man) {
                        prog[ch] = Math.round(base(ch));
                    } else {
                        progRef[ch][0] = -1;
                        prog[ch] = prog[ch] < 0 ? Math.round(base(ch)) : prog[ch];
                    }
                }
                for (int q = 0; q < NP; q++) {
                    if ((mask & bitOf(q)) != 0 && fixture(ch).has(q)) {
                        if (man) {
                            progP[ch][q] = Math.round(paramOut(ch, q));
                        } else {
                            progRef[ch][q + 1] = -1;
                            progP[ch][q] = progP[ch][q] < 0 ? Math.round(paramOut(ch, q)) : progP[ch][q];
                        }
                    }
                }
            } else if (man) {
                prog[ch] = Math.round(base(ch));
                for (int q = 0; q < NP; q++) {
                    if (fixture(ch).has(q)) {
                        progP[ch][q] = Math.round(paramOut(ch, q));
                    }
                }
            } else {
                Arrays.fill(progRef[ch], -1);
                if (prog[ch] < 0) {
                    prog[ch] = Math.round(base(ch));
                }
            }
        }
        selection = sel;
        message = (man ? "Make Manual: " : "Make Absolute: ") + sel.length + " ch";
    }

    /** [Sneak]: [sel] [Sneak] [Enter] releases manual data to the background in the sneak time (default 5 s);
     * [sel] [At] n [Sneak] fades to a level; [Sneak] n (or [Sneak] [Time] n) sets the time; [Sneak] [Sneak] releases only the
     * non-intensity parameters; [Sneak] alone sneaks every manual channel. */
    private void sneakCommand(List<String> t, int i) {
        List<String> head = t.subList(0, i), tail = new ArrayList<>(t.subList(i + 1, t.size()));
        boolean npsOnly = !tail.isEmpty() && tail.get(0).equals("SNEAK");
        if (npsOnly) {
            tail.remove(0);
        }
        if (!tail.isEmpty() && tail.get(0).equals("TIME")) {
            tail.remove(0);
        }
        int tenths = tail.isEmpty() ? sneakTime : (int) Math.round(number(tail, 0) * 10);
        int at = head.indexOf("AT");
        if (head.size() >= 4 && head.get(0).equals("SUB") && at >= 2) {
            // [Sub] n [At] level [Sneak]: the fader level fades there over the sneak time
            int s = subIndex(head, 1);
            subSneakTo[s] = Math.max(0, Math.min(100, level(head.subList(at + 1, head.size()))));
            subHome[s] = true;
            subSneakStep[s] = Math.max(0.05F, Math.abs(subSneakTo[s] - subLevel[s]) / Math.max(1F, tenths * 2F));
            message = "Sub " + (s + 1) + " sneaks to " + subSneakTo[s] + " in " + tenths / 10F + " s";
            return;
        }
        int pal = -1;
        for (int k = 0; k < head.size(); k++) {
            pal = palKind(head.get(k)) >= 0 && pal < 0 ? k : pal;
        }
        if (pal >= 0) {
            // [sel] {palette} n [Sneak] (t): parameters fade to the palette
            int[] sel = pal == 0 ? selection : parseSelection(new ArrayList<>(head.subList(0, pal)));
            int[] keepI = prog.clone();
            int[][] keepP = new int[CHANNELS][];
            for (int ch = 0; ch < CHANNELS; ch++) {
                keepP[ch] = progP[ch].clone();
            }
            int[] keepSel = selection;
            selection = sel;
            recallPalette(palKind(head.get(pal)), tnum(head, pal + 1));
            for (int ch : sel) {
                for (int q = 0; q < NP; q++) {
                    sneakToP[ch][q] = progP[ch][q] != keepP[ch][q] ? progP[ch][q] : keepP[ch][q];
                }
            }
            int[] newI = prog.clone();
            System.arraycopy(keepI, 0, prog, 0, CHANNELS);
            for (int ch = 0; ch < CHANNELS; ch++) {
                progP[ch] = keepP[ch];
            }
            selection = keepSel;
            for (int ch : sel) {
                sneak(new int[] {ch}, newI[ch] != keepI[ch] ? newI[ch] : prog[ch], true, tenths);
                if (prog[ch] < 0 && newI[ch] < 0) {
                    sneakTo[ch] = -1;
                }
            }
            selection = sel;
            message = "Sneak: " + sel.length + " ch to " + head.get(pal) + " " + tnum(head, pal + 1) + " in " + tenths / 10F + " s";
            return;
        }
        int[] chans;
        if (head.isEmpty()) {
            List<Integer> l = new ArrayList<>();
            for (int ch = 0; ch < CHANNELS; ch++) {
                if (prog[ch] >= 0 || Arrays.stream(progP[ch]).anyMatch(x -> x >= 0)) {
                    l.add(ch);
                }
            }
            chans = l.stream().mapToInt(Integer::intValue).toArray();
        } else {
            List<String> sel = at < 0 ? head : head.subList(0, at);
            chans = sel.isEmpty() ? selection : parseSelection(new ArrayList<>(sel));
        }
        if (at >= 0) {
            int lv = level(head.subList(at + 1, head.size()));
            sneak(chans, lv, false, tenths);
            selection = chans;
            message = "Sneak: " + chans.length + " ch to " + lv + " in " + tenths / 10F + " s";
        } else if (npsOnly) {
            for (int ch : chans) {
                sneak(new int[] {ch}, prog[ch], true, tenths);
            }
            message = "Sneak: parameters of " + chans.length + " ch in " + tenths / 10F + " s";
        } else {
            sneak(chans, -1, true, tenths);
            message = "Sneak: " + chans.length + " ch in " + tenths / 10F + " s";
        }
    }

    private void levels(List<String> t) {
        int pi = t.indexOf("PART");
        if (patchMode && pi > 0) {
            // Patch: [n] [Part] p [Thru] q [At] address [Type] n [Enter]: parts with their own address (and device type);
            // [n] [Part] p [At] [Enter] removes them. Several channels and a range of parts are allowed.
            int[] sel = parseSelection(new ArrayList<>(t.subList(0, pi)));
            int ti = t.indexOf("TYPE");
            int ptype = -1;
            if (ti > pi) {
                ptype = (int) number(t, ti + 1) - 1;
                if (ptype < 0 || ptype >= LIBRARY.size()) {
                    throw new IllegalArgumentException("type 1-" + LIBRARY.size());
                }
                t = new ArrayList<>(t.subList(0, ti));
            }
            int at = t.indexOf("AT");
            int p0 = (int) number(t, pi + 1), p1 = p0;
            if (pi + 2 < t.size() && t.get(pi + 2).equals("THRU") && pi + 3 < t.size() && isNumber(t.get(pi + 3))) {
                p1 = (int) number(t, pi + 3);
            }
            if (sel.length < 1 || p0 < 1 || p1 > 20 || p1 < p0) {
                throw new IllegalArgumentException("channels, part 1-20");
            }
            selection = sel;
            if (at < 0 && ptype >= 0) {
                for (int ch : sel) {
                    var m = chParts.get(ch);
                    for (int p = Math.max(2, p0); p <= p1; p++) {
                        if (m != null && m.containsKey(p)) {
                            m.get(p)[0] = ptype;
                        }
                    }
                }
                message = "Part type " + LIBRARY.get(ptype).full();
                return;
            }
            if (at < 0) {
                // Eos p.417: [1] [Part] [1] [Thru] [5] selects those parts for editing (delete or a new address); nothing changes yet
                message = "Selected Chan " + channelRange(sel) + " Part " + p0 + (p1 > p0 ? " Thru " + p1 : "");
                return;
            }
            if (at == t.size() - 1) {
                for (int ch : sel) {
                    var m = chParts.get(ch);
                    if (m != null) {
                        for (int p = Math.max(2, p0); p <= p1; p++) {
                            m.remove(p);
                        }
                        if (m.isEmpty()) {
                            chParts.remove(ch);
                        }
                    }
                }
                message = "Part " + p0 + (p1 > p0 ? " Thru " + p1 : "") + " removed: " + channelRange(sel);
                return;
            }
            int a = (int) number(t, at + 1);
            if (t.size() > at + 3 && t.get(at + 2).equals("SLASH")) {
                if (a < 1 || a > UNIVERSES) {
                    throw new IllegalArgumentException("universe 1-" + UNIVERSES);
                }
                int n = (int) number(t, at + 3);
                if (n < 1 || n > 512) {
                    throw new IllegalArgumentException("address 1-512");
                }
                a = absAddr(a, n);
            } else if (a <= 512) {
                a = absAddr(universe + 1, a);
            }
            if (a < 1 || a > UNIVERSES * 512) {
                throw new IllegalArgumentException("address 1-" + UNIVERSES * 512);
            }
            if (p0 < 2) {
                throw new IllegalArgumentException("parts 2-20 take an address (part 1 is the channel)");
            }
            int next = a;
            for (int ch : sel) {
                for (int p = p0; p <= p1; p++) {
                    int[] cur = chParts.computeIfAbsent(ch, x -> new TreeMap<>()).get(p);
                    int tp = ptype >= 0 ? ptype : cur != null ? cur[0] : type[ch];
                    chParts.get(ch).put(p, new int[] {tp, next});
                    next += LIBRARY.get(tp).slots().length;
                }
            }
            message = "Chan " + channelRange(sel) + " part " + p0 + (p1 > p0 ? "-" + p1 : "") + " at " + addrStr(a);
            return;
        }
        if (!t.contains("AT") && !patchMode) {
            // Eos: a parameter takes its value without [At]: Chan 1 Pan 10 Enter
            for (int i = 0; i + 1 < t.size(); i++) {
                if (t.get(i).startsWith("PARAM") && !t.get(i + 1).startsWith("PARAM") && palKind(t.get(i + 1)) < 0) {
                    t = new ArrayList<>(t);
                    t.add(i + 1, "AT");
                    break;
                }
            }
        }
        if (!t.contains("AT")) {
            // Eos: a palette or preset right after the channels applies it ([1] [Thru] [5] [Color Palette] [2] [Enter])
            for (int i = 1; i < t.size(); i++) {
                if (palKind(t.get(i)) >= 0 && !t.get(i - 1).equals("GROUP")) { // [Group] [Int Palette] n collects its channels
                    t = new ArrayList<>(t);
                    t.add(i, "AT");
                    break;
                }
            }
        }
        int at = t.indexOf("AT");
        List<String> sel = at < 0 ? t : t.subList(0, at);
        // a parameter before [At] (Eos: 1 {Pan} At 50): the value goes to that parameter
        int paramQ = -2;
        if (!sel.isEmpty() && sel.get(sel.size() - 1).startsWith("PARAM")) {
            paramQ = Integer.parseInt(sel.get(sel.size() - 1).substring(5));
            sel = sel.subList(0, sel.size() - 1);
        }
        if (sel.isEmpty() && selection.length == 0 && reselect != null) {
            selection = reselect; // after Record / Update a manual action brings the last selection back
        }
        reselect = null;
        int[] chans = sel.isEmpty() ? selection : parseSelection(sel);
        if (paramQ > -2 && at >= 0) {
            if (chans.length == 0) {
                throw new IllegalArgumentException("no channels");
            }
            selection = chans;
            List<String> pv = t.subList(at + 1, t.size());
            if (pv.isEmpty()) {
                for (int ch : chans) {
                    if (paramQ == INT) {
                        prog[ch] = -1;
                    } else {
                        progP[ch][paramQ] = -1;
                    }
                }
                message = (paramQ == INT ? "Intensity" : PARAMS[paramQ]) + " released: " + chans.length + " ch";
                return;
            }
            // Pan + 10 adds to the value, Pan + - 10 subtracts, Pan - 10 sets -10; values are in the parameter's own unit
            int sign = 0;
            List<String> nums = pv;
            if (!pv.isEmpty() && pv.get(0).equals("PLUS")) {
                sign = pv.size() > 1 && pv.get(1).equals("MINUS") ? -1 : 1;
                nums = pv.subList(sign < 0 ? 2 : 1, pv.size());
            }
            boolean neg = sign == 0 && !pv.isEmpty() && pv.get(0).equals("MINUS");
            if (neg) {
                nums = pv.subList(1, pv.size());
            }
            double[] ur = unitRange(paramQ);
            if (neg && ur[0] >= 0) {
                throw new IllegalArgumentException(PARAMS[Math.max(0, paramQ)] + " does not go below 0");
            }
            boolean word = nums.size() == 1 && (nums.get(0).equals("FULL") || nums.get(0).equals("OUT"));
            double unit = word ? 0 : paramQ == INT ? level(nums) : number(nums, 0) * (neg ? -1 : 1);
            int v = word ? level(nums) : paramQ == INT ? (int) unit : sign != 0 ? (int) Math.round(unit / (ur[1] - ur[0]) * 100)
                    : chans.length > 0 && hasParam(chans[0], paramQ) ? unitToPct(chans[0], paramQ, unit) : unitToPct(paramQ, unit);
            int n = 0;
            for (int ch : chans) {
                int nv = v;
                if (!word && sign == 0 && paramQ != INT && hasParam(ch, paramQ)) {
                    nv = unitToPct(ch, paramQ, unit);
                }
                if (sign != 0) {
                    int cur = paramQ == INT ? Math.round(base(ch)) : Math.round(progP[ch][paramQ] >= 0 ? progP[ch][paramQ] : playP[ch][paramQ]);
                    nv = Math.max(0, Math.min(100, cur + sign * v));
                }
                if (paramQ == INT) {
                    prog[ch] = nv;
                    n++;
                } else if (hasParam(ch, paramQ)) {
                    progP[ch][paramQ] = nv;
                    n++;
                }
            }
            message = (paramQ == INT ? "Intensity" : PARAMS[paramQ]) + " " + v + ": " + n + " ch";
            return;
        }
        if (chans.length == 0) {
            throw new IllegalArgumentException("no channels");
        }
        if (chans != selection) {
            lastSelection = selection;
            rememberSelection(selection);
            walkList = new int[0];
        }
        selection = chans;
        message = "";
        if (at < 0) {
            return;
        }
        cancelSneak(chans);
        if (captureLatch) {
            for (int ch : chans) {
                captured[ch] = true;
            }
        }
        List<String> value = t.subList(at + 1, t.size());
        if (blind && !patchMode) {
            // Blind: the target changes, the stage does not; [At] [Enter] removes the data
            if (!value.isEmpty() && palKind(value.get(0)) >= 0 && blindKind.equals("CUE")) {
                int pk = palKind(value.get(0)), pn = tnum(value, 1);
                int[] pv = palettes.get(PAL_KINDS[pk]).get(pn);
                if (pv == null) {
                    throw new IllegalArgumentException("no " + PAL_NAMES[pk] + " " + pn);
                }
                for (int ch : chans) {
                    for (int q : PAL_PARAMS[pk]) {
                        if (pv[palSlot(ch, q)] >= 0) {
                            blindSet(ch, q, pv[palSlot(ch, q)]);
                            Cue bc = blindCues().get(blindKey);
                            if (bc != null) {
                                bc.refs[ch * (NP + 1) + (q == INT ? 0 : 1 + q)] = pk * 1000 + pn;
                            }
                        }
                    }
                }
                message = "Blind: " + blindTitle() + ": " + label(value.get(0)) + " " + pn + " on " + chans.length + " ch";
                return;
            }
            for (int ch : chans) {
                int v;
                if (value.isEmpty()) {
                    v = -1;
                } else if (value.get(0).equals("PLUS") || value.get(0).equals("MINUS")) {
                    int cur = Math.max(0, blindValue(ch, INT));
                    v = Math.max(0, Math.min(100, cur + level(value.subList(1, value.size())) * (value.get(0).equals("PLUS") ? 1 : -1)));
                } else {
                    v = level(value);
                }
                blindSet(ch, INT, v);
            }
            message = "Blind: " + blindTitle() + " " + chans.length + " ch " + (value.isEmpty() ? "removed" : "@ " + label(value.get(0)));
            return;
        }
        if (!patchMode && !value.isEmpty() && palKind(value.get(0)) >= 0) {
            recallPalette(palKind(value.get(0)), tnum(value, 1));
            return;
        }
        if (patchMode) {
            if (value.isEmpty() || value.size() == 1 && value.get(0).equals("OUT")) {
                // Eos: [n] [At] [Enter] unpatches (type and label kept), after a confirm
                if (!confirmed) {
                    confirmLine = new ArrayList<>(lastLine);
                    message = "Unpatch " + channelRange(chans) + "? [Enter] to confirm";
                    return;
                }
                for (int c : chans) {
                    patch[c] = 0;
                }
                message = "Unpatched " + channelRange(chans);
                return;
            }
            // {Offset} n: each channel starts n addresses after the one before
            int pOff = -1, oi = value.indexOf("OFFSET");
            if (oi > 0) {
                pOff = (int) number(value, oi + 1);
                value = value.subList(0, oi);
            }
            int addr;
            int slash = value.indexOf("SLASH");
            int uni = universe + 1;
            if (value.get(value.size() - 1).equals("NEXT")) {
                // [At] [Next] / [At] u [/] [Next]: the first free range that holds them all
                if (slash > 0) {
                    uni = (int) number(value, 0);
                }
                if (uni < 1 || uni > UNIVERSES) {
                    throw new IllegalArgumentException("universe 1-" + UNIVERSES);
                }
                int need = 0;
                for (int c : chans) {
                    need += fixtureOwn(c).slots().length;
                }
                addr = nextFreeAddress(need, chans, uni);
                if (addr < 0) {
                    throw new IllegalArgumentException("no free range of " + need + " addresses");
                }
                addr = addrOf(addr);
            } else if (slash > 0) {
                // [At] u [/] address
                uni = (int) number(value, 0);
                addr = (int) number(value, slash + 1);
            } else {
                addr = (int) number(value, 0);
                if (addr > 512) {
                    // an absolute address: 513 = 2/1
                    uni = (addr - 1) / 512 + 1;
                    addr = (addr - 1) % 512 + 1;
                }
            }
            if (uni < 1 || uni > UNIVERSES) {
                throw new IllegalArgumentException("universe 1-" + UNIVERSES);
            }
            if (addr < 1 || addr > 512) {
                throw new IllegalArgumentException("address 1-512");
            }
            if (chans.length == 1 && pOff < 0 && patch[chans[0]] > 0 && patch[chans[0]] != absAddr(uni, addr)) {
                // Eos: patching a channel that already has an address adds a part (Part 2, 3 ...)
                int ch = chans[0], pn = 2;
                var pm = chParts.computeIfAbsent(ch, x -> new TreeMap<>());
                while (pm.containsKey(pn)) {
                    pn++;
                }
                pm.put(pn, new int[] {type[ch], absAddr(uni, addr)});
                selection = chans;
                message = "Chan " + (ch + 1) + " part " + pn + " at " + addrStr(absAddr(uni, addr));
                return;
            }
            int next = absAddr(uni, addr), cleared = 0;
            for (int i = 0; i < chans.length; i++) {
                if (next > UNIVERSES * 512) {
                    throw new IllegalArgumentException("past the last universe");
                }
                patch[chans[i]] = next;
                next += pOff > 0 ? pOff : fixtureOwn(chans[i]).slots().length;
            }
            for (int c : chans) {
                cleared += clearOverlaps(c);
            }
            if (cleared > 0) {
                message = cleared + " overlapping channel" + (cleared == 1 ? "" : "s") + " unpatched";
            }
            return;
        }
        boolean fanKey = value.contains("FAN");
        value = new ArrayList<>(value);
        value.removeAll(List.of("FAN"));
        int fan = value.indexOf("THRU");
        if (fan > 0) {
            // fan: the levels spread from the first value to the second across the selection, in order. Styles after the values
            // (Eos [Fan]): {Center}, {Reverse}, {Mirror Out} ({Mirror}), {Repeat} n, {Cluster} n, {Random Channels}, {Forward}.
            // A style chosen stays for the later fans that use [Fan] without naming one.
            int styleAt = value.size();
            for (int i = fan + 1; i < value.size(); i++) {
                if (FAN_STYLES.contains(value.get(i))) {
                    styleAt = i;
                    break;
                }
            }
            List<String> v2 = new ArrayList<>(value.subList(fan + 1, styleAt));
            List<String> st = new ArrayList<>(value.subList(styleAt, value.size()));
            if (!st.isEmpty()) {
                fanStyle = "";
                fanN = 0;
                for (int i = 0; i < st.size(); i++) {
                    String x = st.get(i);
                    if (x.equals("REPEAT") || x.equals("CLUSTER")) {
                        fanStyle = x;
                        fanN = i + 1 < st.size() && isNumber(st.get(i + 1)) ? Math.max(1, (int) number(st, i + 1)) : 2;
                    } else if (!isNumber(x)) {
                        fanStyle = x.equals("FORWARD") ? "" : x.equals("MIRROROUT") ? "MIRROR" : x.equals("RANDCH") ? "RANDOM" : x;
                    }
                }
            }
            String style = !st.isEmpty() || fanKey ? fanStyle : "";
            int a = level(value.subList(0, fan)), b = level(v2);
            int n = chans.length;
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                order.add(i);
            }
            if (style.equals("RANDOM")) {
                java.util.Collections.shuffle(order);
            }
            for (int i = 0; i < n; i++) {
                int k = order.get(i);
                float f = n == 1 ? 0 : k / (float) (n - 1);
                switch (style) {
                    case "MIRROR" -> f = n == 1 ? 0 : Math.abs(k - (n - 1) / 2F) / ((n - 1) / 2F);
                    case "CENTER" -> f = n == 1 ? 0 : (k - (n - 1) / 2F) / ((n - 1) / 2F); // the middle stays at the start value
                    case "REPEAT" -> f = fanN <= 1 ? 0 : (k % fanN) / (float) (fanN - 1);
                    case "CLUSTER" -> {
                        int cl = Math.min(fanN, n);
                        f = cl <= 1 ? 0 : Math.min(cl - 1, (int) ((long) k * cl / n)) / (float) (cl - 1);
                    }
                    default -> { }
                }
                if (style.equals("REVERSE")) {
                    f = 1 - f;
                }
                prog[chans[i]] = Math.max(0, Math.min(100, Math.round(a + (b - a) * f)));
            }
            message = "Fan " + a + " to " + b + (style.isEmpty() ? "" : " " + label(style) + (fanN > 0 && (style.equals("REPEAT") || style.equals("CLUSTER")) ? " " + fanN : ""))
                    + " over " + n + " ch";
            return;
        }
        if (value.isEmpty()) {
            // [At] [Enter] removes the manual move; with a cue active an Update then takes the channels' moves out of the cue
            for (int ch : chans) {
                prog[ch] = -1;
                removedMove[ch] = current >= 0 && cues.containsKey(current);
            }
            message = "Removed manual level of " + chans.length + " ch";
            return;
        }
        String op = value.get(0);
        if (op.equals("PLUS") || op.equals("MINUS")) {
            int d = level(value.subList(1, value.size())) * (op.equals("PLUS") ? 1 : -1);
            for (int ch : chans) {
                prog[ch] = Math.max(0, Math.min(100, Math.round(base(ch)) + d));
            }
            return;
        }
        if (op.equals("SLASH")) {
            boolean dmx = value.size() > 1 && value.get(1).equals("SLASH");
            double n = number(value, dmx ? 2 : 1);
            for (int ch : chans) {
                // [At] [/] n: n percent of the current level; [At] [/] [/] n: the DMX value n (0-255)
                prog[ch] = (int) Math.max(0, Math.min(100, Math.round(dmx ? n * 100 / 255 : base(ch) * n / 100)));
            }
            return;
        }
        int v = level(value);
        if (g3.manualLevel(chans, v)) {
            return; // Setup > Manual Timing: the change fades in the time of Intensity Up / Down
        }
        for (int ch : chans) {
            prog[ch] = v;
        }
    }

    static boolean contains(int[] a, int v) {
        for (int x : a) {
            if (x == v) {
                return true;
            }
        }
        return false;
    }

    private static String typeName(String t) {
        return t.equals("CHAN") ? "Chan" : label(t);
    }

    /** Copy To / Move To for channels, cues, groups, palettes and subs. */
    void copyMove(List<String> src, boolean move, List<String> dst) {
        String what = move ? "Moved " : "Copied ";
        // Copy To variants (Eos p.538): {DMX}, {From Absolute}, {Live} for channels; {Notes Only}, {Scene Only}, {Labels Only} for cues
        dst = new ArrayList<>(dst);
        boolean cDmx = dst.remove("COPYDMX"), cAbs = dst.remove("COPYABS"), cLive = dst.remove("COPYLIVE");
        boolean notesOnly = dst.remove("NOTESONLY"), sceneOnly = dst.remove("SCENEONLY"), cueLabelOnly = false;
        if (!src.isEmpty() && src.get(0).equals("CUE") && dst.remove("LABELSONLY")) {
            cueLabelOnly = true;
        }
        if (cLive && dst.isEmpty() || cLive && dst.stream().allMatch(x -> x.equals("CHAN"))) {
            copyLive(src.isEmpty() ? selection : parseSelection(new ArrayList<>(src)));
            return;
        }
        // the destination type is the target word after Copy To; a bare number keeps the source's type
        String st = src.size() == 2 && (src.get(0).equals("GROUP") || src.get(0).equals("SUB") || palKind(src.get(0)) >= 0) || !src.isEmpty() && src.get(0).equals("CUE")
                ? src.get(0) : "CHAN";
        boolean bareDst = dst.isEmpty() || !(dst.get(0).equals("CUE") || dst.get(0).equals("GROUP") || dst.get(0).equals("SUB")
                || dst.get(0).equals("CHAN") || palKind(dst.get(0)) >= 0);
        String dt = bareDst && !st.equals("CHAN") ? st : dst.isEmpty() || dst.get(0).equals("CHAN") || bareDst ? "CHAN" : dst.get(0);
        if (src.size() == 2 && src.get(0).equals("CURVE")) {
            int from = (int) number(src, 1);
            List<String> dd = new ArrayList<>(dst);
            if (!dd.isEmpty() && dd.get(0).equals("CURVE")) {
                dd.remove(0);
            }
            int to = (int) number(dd, 0);
            Curve cf = curves.get(from);
            if (cf == null || to < 1 || to > 899) {
                throw new IllegalArgumentException(cf == null ? "no curve " + from : "curve 1-899");
            }
            Curve cn = new Curve();
            cn.pts = cf.pts.clone();
            cn.stepped = cf.stepped;
            curves.put(to, cn);
            if (labels.containsKey("CURVE " + from)) {
                labels.put("CURVE " + to, labels.get("CURVE " + from));
            }
            if (move && from != to) {
                curves.remove(from);
                labels.remove("CURVE " + from);
                for (int ch = 0; ch < CHANNELS; ch++) {
                    curve[ch] = curve[ch] == 1000 + from ? 1000 + to : curve[ch];
                }
            }
            message = what + "Curve " + from + " to " + to;
            return;
        }
        if (!src.isEmpty() && (src.get(0).equals("EFFECT") || src.get(0).equals("MACRO") || src.get(0).equals("SNAPSHOT"))) {
            // Copy To / Move To for effects, macros and snapshots
            String w = src.get(0);
            int from = (int) number(src, 1);
            List<String> dd = new ArrayList<>(dst);
            if (!dd.isEmpty() && dd.get(0).equals(w)) {
                dd.remove(0);
            }
            int to = (int) number(dd, 0);
            if (to < 1 || to > 9999) {
                throw new IllegalArgumentException(w.toLowerCase() + " 1-9999");
            }
            switch (w) {
                case "EFFECT" -> {
                    if (!fx.effects.containsKey(from)) {
                        throw new IllegalArgumentException("no effect " + from);
                    }
                    fx.effects.put(to, Effects.copyOf(fx.effects.get(from)));
                    if (move) {
                        fx.stop(from, null);
                        fx.effects.remove(from);
                    }
                }
                case "MACRO" -> {
                    if (!macros.containsKey(from)) {
                        throw new IllegalArgumentException("no macro " + from);
                    }
                    macros.put(to, new ArrayList<>(macros.get(from)));
                    String lb = labels.get("MACRO " + from);
                    if (lb != null) {
                        labels.put("MACRO " + to, lb);
                    }
                    if (move) {
                        macros.remove(from);
                        labels.remove("MACRO " + from);
                    }
                }
                default -> {
                    if (!snapshots.containsKey(from)) {
                        throw new IllegalArgumentException("no snapshot " + from);
                    }
                    snapshots.put(to, snapshots.get(from).copy());
                    String lb = labels.get("SNAPSHOT " + from);
                    if (lb != null) {
                        labels.put("SNAPSHOT " + to, lb);
                    }
                    if (move) {
                        snapshots.remove(from);
                        labels.remove("SNAPSHOT " + from);
                    }
                }
            }
            message = what + label(w) + " " + from + " to " + to;
            return;
        }
        boolean channelSrc = st.equals("CHAN") || st.equals("GROUP");
        if (patchMode && st.equals("CHAN") && dt.equals("CHAN")) {
            // Patch: Copy To copies type, label, attributes and parts to the destination channels (not the address);
            // Move To moves the address and everything else, leaving the source default
            int[] from = src.isEmpty() ? selection : parseSelection(new ArrayList<>(src));
            List<String> dd = new ArrayList<>(dst);
            if (!dd.isEmpty() && dd.get(0).equals("CHAN")) {
                dd.remove(0);
            }
            int[] to = parseSelection(dd);
            for (int i = 0; i < from.length && i < to.length; i++) {
                int f = from[i], d = to[i];
                if (f == d) {
                    continue;
                }
                type[d] = type[f];
                String lb = chanLabel(f);
                if (lb.isEmpty()) {
                    labels.remove("CHAN " + (d + 1));
                } else {
                    labels.put("CHAN " + (d + 1), lb);
                }
                preheat[d] = preheat[f];
                proportion[d] = proportion[f];
                curve[d] = curve[f];
                defPath[d] = defPath[f];
                gmExempt[d] = gmExempt[f];
                invertPan[d] = invertPan[f];
                invertTilt[d] = invertTilt[f];
                swapPT[d] = swapPT[f];
                ldFlags[d] = ldFlags[f];
                chParts.remove(d);
                if (chParts.containsKey(f)) {
                    TreeMap<Integer, int[]> cp = new TreeMap<>();
                    chParts.get(f).forEach((k, v) -> cp.put(k, v.clone()));
                    chParts.put(d, cp);
                }
                if (move) {
                    patch[d] = patch[f];
                    resetChannelPatch(f);
                }
            }
            message = what + "patch of " + channelRange(from) + " to " + channelRange(to);
            return;
        }
        if (channelSrc ? false : !dt.equals(st) && !(palKind(st) >= 0 && palKind(dt) >= 0)) {
            throw new IllegalArgumentException("can't copy " + typeName(st) + " to " + typeName(dt));
        }
        if (channelSrc && !dt.equals("GROUP") && !dt.equals("CHAN") && !dt.equals("CUE") && !dt.equals("SUB") && palKind(dt) < 0) {
            throw new IllegalArgumentException("can't copy " + typeName(st) + " to " + typeName(dt));
        }
        if (channelSrc && (dt.equals("SUB") || palKind(dt) >= 0 || dt.equals("GROUP") && st.equals("CHAN"))) {
            // channels (or a group's channels) into a palette, preset, sub or group: a record of those channels
            int[] chs;
            if (st.equals("GROUP")) {
                chs = groups.get(tnum(src, 1));
                if (chs == null) {
                    throw new IllegalArgumentException("no group " + tnum(src, 1));
                }
            } else {
                chs = src.isEmpty() ? selection : parseSelection(src);
            }
            int[] keepRec = recChans;
            recChans = chs.clone();
            try {
                record(new ArrayList<>(dst));
            } finally {
                recChans = keepRec;
            }
            if (move && st.equals("GROUP")) {
                groups.remove(tnum(src, 1));
            }
            return;
        }
        if (!src.isEmpty() && src.get(0).equals("CUE")) {
            int from = cueKey(src, 1), to = cueKey(dst, dst.size() > 1 && dst.get(0).equals("CUE") ? 1 : 0);
            Cue c = cues.get(from);
            if (c == null) {
                throw new IllegalArgumentException("no cue " + cueName(from));
            }
            if (notesOnly || sceneOnly || cueLabelOnly) {
                // {Notes Only} / {Scene Only} / {Labels Only}: only that text goes to a cue that exists; Move To takes it out of the source
                Cue d = cues.get(to);
                if (d == null) {
                    throw new IllegalArgumentException("no cue " + cueName(to));
                }
                if (notesOnly) {
                    d.note = c.note;
                }
                if (sceneOnly) {
                    d.scene = c.scene;
                    d.sceneEnd = c.sceneEnd;
                }
                if (cueLabelOnly) {
                    d.label = c.label;
                }
                if (move && from != to) {
                    c.note = notesOnly ? "" : c.note;
                    c.scene = sceneOnly ? "" : c.scene;
                    c.sceneEnd = sceneOnly ? false : c.sceneEnd;
                    c.label = cueLabelOnly ? "" : c.label;
                }
                message = what + (notesOnly ? "note" : sceneOnly ? "scene" : "label") + " of Cue " + cueName(from) + " to " + cueName(to);
                return;
            }
            Cue n = new Cue();
            n.copyFrom(c);
            cues.put(to, n);
            if (move) {
                cues.remove(from);
                if (current == from) {
                    current = to;
                }
            }
            message = what + "Cue " + cueName(from) + " to " + cueName(to);
            return;
        }
        if ((src.size() == 2 || src.size() == 4 && src.get(2).equals("THRU")) && palKind(src.get(0)) >= 0) {
            // T8: [CP] 1 [Thru] 5 [Move To] 9 (a range keeps its spacing); the destination may be another type, which keeps
            // only the parameters of that type ([Preset] 1 Move To [CP] 3 keeps colour only)
            int sk = palKind(src.get(0));
            int dk = !dst.isEmpty() && palKind(dst.get(0)) >= 0 ? palKind(dst.get(0)) : sk;
            TreeMap<Integer, int[]> map = palettes.get(PAL_KINDS[sk]);
            TreeMap<Integer, int[]> dmap = palettes.get(PAL_KINDS[dk]);
            int from0 = tnum(src, 1), from1 = src.size() == 4 ? tnum(src, 3) : from0;
            int to0 = tnum(dst, !dst.isEmpty() && palKind(dst.get(0)) >= 0 ? 1 : 0);
            int moved = 0;
            for (int from = from0; from <= from1; from++) {
                int[] v = map.get(from);
                if (v == null) {
                    continue;
                }
                int to = to0 + (from - from0);
                int[] nv = v.clone();
                if (sk != dk) {
                    int[] keep = dk == 4 ? ALL_PARAMS : PAL_PARAMS[dk];
                    for (int ch = 0; ch < CHANNELS; ch++) {
                        for (int q : ALL_PARAMS) {
                            boolean ok = false;
                            for (int kq : keep) {
                                ok |= kq == q;
                            }
                            if (!ok) {
                                nv[palSlot(ch, q)] = -1;
                            }
                        }
                    }
                }
                dmap.put(to, nv);
                if (dk == 4 && sk == 4) {
                    // F13: a preset's effects are copied with it
                    if (presetFx.containsKey(from)) {
                        List<int[]> cp = new ArrayList<>();
                        presetFx.get(from).forEach(r -> cp.add(r.clone()));
                        presetFx.put(to, cp);
                        FxHold h = new FxHold();
                        if (presetFxh.containsKey(from)) {
                            h.copyFrom(presetFxh.get(from));
                        }
                        presetFxh.put(to, h);
                    } else if (from != to) {
                        presetFx.remove(to);
                        presetFxh.remove(to);
                    }
                }
                String lb = labels.get(PAL_KINDS[sk] + " " + from);
                if (lb != null) {
                    labels.put(PAL_KINDS[dk] + " " + to, lb);
                }
                if (move && !(sk == dk && from == to)) {
                    if (sk == 4) {
                        presetFx.remove(from);
                        presetFxh.remove(from);
                    }
                    map.remove(from);
                    labels.remove(PAL_KINDS[sk] + " " + from);
                }
                moved++;
            }
            if (moved == 0) {
                throw new IllegalArgumentException("no " + label(src.get(0)) + " " + from0);
            }
            message = what + label(src.get(0)) + " " + from0 + (from1 > from0 ? " thru " + from1 : "") + " to " + (sk != dk ? PAL_KINDS[dk] + " " : "") + to0;
            return;
        }
        if (src.size() == 2 && src.get(0).equals("SUB")) {
            // [Sub] 2 [Copy To] [Sub] 9: contents, label and properties; S8 {Attrs Only} (no contents, no label), {Labels Only}
            List<String> sd = new ArrayList<>(dst);
            boolean attrsOnly = sd.remove("ATTRSONLY"), labelsOnly = sd.remove("LABELSONLY");
            int from = subIndex(src, 1), to = subIndex(sd, sd.size() > 1 && sd.get(0).equals("SUB") ? 1 : 0);
            if (!attrsOnly && !labelsOnly) {
                System.arraycopy(subContent[from], 0, subContent[to], 0, CHANNELS);
                System.arraycopy(sp(from), 0, sp(to), 0, sp(to).length);
                // F13: the effects are copied in (a list of their own, not shared)
                subFx.get(to).clear();
                if (from != to) {
                    subFx.get(from).forEach(r -> subFx.get(to).add(r.clone()));
                    subFxh[to].copyFrom(subFxh[from]);
                }
            }
            if (!labelsOnly) {
                subBumpMode[to] = subBumpMode[from];
                subInhibit[to] = subInhibit[from];
                subFxMode[to] = subFxMode[from];
                subPrio[to] = subPrio[from];
                subLtp[to] = subLtp[from];
                subExcl[to] = subExcl[from];
                subNoRec[to] = subNoRec[from];
                subNoGM[to] = subNoGM[from];
                subMacro[to] = subMacro[from];
                if (g3.subTrig.containsKey(from)) {
                    g3.subTrig.put(to, new ArrayList<>(g3.subTrig.get(from).stream().map(int[]::clone).toList()));
                }
                subUp[to] = subUp[from];
                subDwell[to] = subDwell[from];
                subDown[to] = subDown[from];
            }
            if (!attrsOnly) {
                labels.put("SUB " + (to + 1), labels.getOrDefault("SUB " + (from + 1), ""));
            }
            if (move && from != to && !attrsOnly && !labelsOnly) {
                Arrays.fill(subContent[from], (byte) 0);
                Arrays.fill(sp(from), (byte) -1);
                subFx.get(from).clear();
                subFxh[from].clear();
                labels.remove("SUB " + (from + 1));
            }
            message = what + "Sub " + (from + 1) + " to " + (to + 1);
            return;
        }
        if (src.size() == 2 && src.get(0).equals("GROUP") && dt.equals("GROUP")) {
            int from = tnum(src, 1), to = tnum(dst, dst.size() > 1 ? 1 : 0);
            int[] g = groups.get(from);
            if (g == null) {
                throw new IllegalArgumentException("no group " + from);
            }
            groups.put(to, g.clone());
            if (groupSubs.containsKey(from)) {
                groupSubs.put(to, groupSubs.get(from).clone());
            } else {
                groupSubs.remove(to);
            }
            if (move && from != to) {
                groups.remove(from);
                groupSubs.remove(from);
                labels.remove("GROUPICON " + from);
            }
            if (labels.containsKey("GROUPICON " + from)) {
                labels.put("GROUPICON " + to, labels.get("GROUPICON " + from));
            }
            message = what + "Group " + tname(from) + " to " + tname(to);
            return;
        }
        int[] from = src.isEmpty() ? selection : parseSelection(src);
        if (dt.equals("CHAN") && !dst.isEmpty() && dst.get(0).equals("CHAN")) {
            dst = dst.subList(1, dst.size());
        }
        if (!dst.isEmpty() && dst.get(0).equals("CUE")) {
            // [chans] [Copy To] [Cue] n: the channels' current data goes into that cue
            int key = cueKey(dst, 1);
            Cue c = cues.get(key);
            if (c == null) {
                c = new Cue();
                cues.put(key, c);
            }
            for (int ch : from) {
                c.levels[ch] = (byte) Math.round(base(ch));
                c.expl[ch] = true;
                for (int q = 0; q < NP; q++) {
                    if (fixture(ch).has(q)) {
                        c.params[ch * NP + q] = (byte) Math.round(paramOut(ch, q));
                        c.explP[ch * NP + q] = true;
                    }
                }
            }
            message = what + from.length + " ch to Cue " + list + "/" + cueName(key);
            return;
        }
        if (cDmx || cAbs) {
            // {DMX}: the DMX value of the intensity goes to the destination (intensity only); {From Absolute}: the live levels and
            // parameters as absolute data (no palette references)
            int[] to = parseSelection(new ArrayList<>(dst));
            if (to.length == 0 || from.length == 0) {
                throw new IllegalArgumentException("no channel to copy to");
            }
            for (int i = 0; i < to.length; i++) {
                int f = from[Math.min(i, from.length - 1)], d = to[i];
                if (cDmx) {
                    int dmxv = Math.round(output(f) * 255 / 100F);
                    prog[d] = Math.round(dmxv * 100F / 255);
                    progRef[d][0] = -1;
                } else {
                    prog[d] = Math.round(output(f));
                    progRef[d][0] = -1;
                    for (int q = 0; q < NP; q++) {
                        if (fixture(f).has(q) && fixture(d).has(q) && (progP[f][q] >= 0 || paramOut(f, q) != HOME[q])) {
                            progP[d][q] = Math.round(paramOut(f, q));
                            progRef[d][1 + q] = -1;
                        }
                    }
                }
            }
            selection = to;
            message = what + (cDmx ? "DMX of chan " : "absolute data of chan ") + (from[0] + 1) + " to " + channelRange(to);
            return;
        }
        if (from.length == 1 && (dst.contains("THRU") || dst.contains("PLUS"))) {
            // one channel to many: [3] [Copy To] [4] [Thru] [9]
            int[] to = parseSelection(new ArrayList<>(dst));
            for (int d : to) {
                prog[d] = Math.round(base(from[0]));
                for (int q = 0; q < NP; q++) {
                    if (progP[from[0]][q] >= 0 || paramOut(from[0], q) != HOME[q]) {
                        progP[d][q] = Math.round(paramOut(from[0], q));
                    }
                }
            }
            selection = to;
            message = what + "chan " + (from[0] + 1) + " to " + to.length + " ch";
            return;
        }
        int start = (int) number(dst, dst.size() > 1 && dst.get(0).equals("CHAN") ? 1 : 0) - 1;
        if (from.length == 0 || start < 0 || start + from.length > CHANNELS) {
            throw new IllegalArgumentException("bad channels");
        }
        // Copy To copies all data: intensity and every parameter
        int[] levels = new int[from.length];
        int[][] pv = new int[from.length][NP];
        for (int i = 0; i < from.length; i++) {
            levels[i] = Math.round(base(from[i]));
            for (int q = 0; q < NP; q++) {
                pv[i][q] = progP[from[i]][q] >= 0 || paramOut(from[i], q) != HOME[q] ? Math.round(paramOut(from[i], q)) : -1;
            }
        }
        if (move) {
            for (int c : from) {
                prog[c] = 0;
            }
        }
        int[] sel = new int[from.length];
        for (int i = 0; i < from.length; i++) {
            prog[start + i] = levels[i];
            for (int q = 0; q < NP; q++) {
                if (pv[i][q] >= 0) {
                    progP[start + i][q] = pv[i][q];
                }
            }
            sel[i] = start + i;
        }
        selection = sel;
        message = what + from.length + " ch to " + (start + 1);
    }

    /**
     * [Copy To] {Live}: the data of the channels goes to the live output as manual data. In Live that is what the channels do now;
     * in Blind the target being edited is played out.
     */
    private void copyLive(int[] chans) {
        if (chans.length == 0) {
            throw new IllegalArgumentException("no channels selected");
        }
        for (int ch : chans) {
            if (blind) {
                int v = blindValue(ch, INT);
                if (v >= 0) {
                    prog[ch] = v;
                }
                for (int q = 0; q < NP; q++) {
                    int bv = blindValue(ch, q);
                    if (bv >= 0 && fixture(ch).has(q)) {
                        progP[ch][q] = bv;
                    }
                }
            } else {
                prog[ch] = Math.round(output(ch));
                for (int q = 0; q < NP; q++) {
                    if (fixture(ch).has(q) && (progP[ch][q] >= 0 || paramOut(ch, q) != HOME[q])) {
                        progP[ch][q] = Math.round(paramOut(ch, q));
                    }
                }
            }
        }
        selection = chans;
        message = "Copied " + channelRange(chans) + " to Live";
    }

    /** Selection with Odd / Even / Reverse / Offset n applied (in this order of the list). */
    /** G2: the elements of each group (sizes, in channel order) that has subgroups: a subgroup is one element for effects. */
    public final TreeMap<Integer, int[]> groupSubs = new TreeMap<>();
    /** The elements of the selection when it has subgroups (valid while the selection is {@link #selElemsFor}), else null. */
    private int[] selElems;
    private int[] selElemsFor;

    /** The element sizes of a channel list that is the selection (or a group) with subgroups, else null. */
    public int[] elemsFor(int[] chans) {
        return selElems != null && selElemsFor != null && Arrays.equals(chans, selElemsFor) ? selElems : null;
    }

    int[] parseSelection(List<String> t) {
        if (t.contains("LPAREN") || t.contains("RPAREN")) {
            // G2: ( ... ) makes a subgroup: its channels are one element
            List<String> plain = new ArrayList<>();
            List<List<String>> blocks = new ArrayList<>();
            List<String> cur = null;
            for (String x : t) {
                if (x.equals("LPAREN")) {
                    if (cur != null) {
                        throw new IllegalArgumentException("subgroups cannot sit inside subgroups");
                    }
                    cur = new ArrayList<>();
                } else if (x.equals("RPAREN")) {
                    if (cur == null || cur.isEmpty()) {
                        throw new IllegalArgumentException("( ) does not match");
                    }
                    blocks.add(cur);
                    cur = null;
                } else {
                    plain.add(x);
                    if (cur != null) {
                        cur.add(x);
                    }
                }
            }
            if (cur != null) {
                throw new IllegalArgumentException("( is not closed");
            }
            boolean rev = plain.remove("REVERSE");
            int[] r = parseSelection0(plain);
            List<int[]> bl = new ArrayList<>();
            for (List<String> b : blocks) {
                List<String> bb = new ArrayList<>(b);
                if (!bb.isEmpty() && (bb.get(0).equals("PLUS") || bb.get(0).equals("MINUS"))) {
                    bb.remove(0);
                }
                bl.add(parseSelection0(bb));
            }
            List<Integer> sizes = new ArrayList<>();
            int bi = 0;
            for (int i = 0; i < r.length;) {
                int size = 1;
                if (bi < bl.size() && bl.get(bi).length > 0 && i + bl.get(bi).length <= r.length
                        && Arrays.equals(Arrays.copyOfRange(r, i, i + bl.get(bi).length), bl.get(bi))) {
                    size = bl.get(bi++).length;
                }
                sizes.add(size);
                i += size;
            }
            if (rev) {
                // Reverse turns the elements round (a subgroup stays in its own order)
                List<int[]> els = new ArrayList<>();
                int at = 0;
                for (int n : sizes) {
                    els.add(Arrays.copyOfRange(r, at, at + n));
                    at += n;
                }
                java.util.Collections.reverse(els);
                r = els.stream().flatMapToInt(Arrays::stream).toArray();
                java.util.Collections.reverse(sizes);
            }
            selElems = sizes.stream().mapToInt(Integer::intValue).toArray();
            selElemsFor = r.clone();
            return r;
        }
        int[] r = parseSelection0(t);
        List<String> pure = new ArrayList<>(t);
        if (!pure.isEmpty() && pure.get(0).equals("CHAN")) {
            pure.remove(0);
        }
        if (pure.size() == 2 && pure.get(0).equals("GROUP") && isNumber(pure.get(1)) && groupSubs.containsKey(tnum(pure, 1))
                && groups.containsKey(tnum(pure, 1)) && Arrays.equals(groups.get(tnum(pure, 1)), r)) {
            selElems = groupSubs.get(tnum(pure, 1));
            selElemsFor = r.clone();
        }
        return r;
    }

    private int[] parseSelection0(List<String> t) {
        // Offset works per sub-list: 1 Thru 20 Offset Even + 60 Thru 80 Offset 3
        int firstMod = -1, lastOp = -1;
        for (int i = 0; i < t.size(); i++) {
            String x = t.get(i);
            if (firstMod < 0 && (x.equals("ODD") || x.equals("EVEN") || x.equals("REVERSE") || x.equals("RANDOM") || x.equals("OFFSET")
                    || x.equals("MIRRORIN") || x.equals("MIRROROUT"))) {
                firstMod = i;
            }
            if ((x.equals("PLUS") || x.equals("MINUS")) && firstMod >= 0) {
                lastOp = i;
            }
        }
        if (lastOp > 0 && !t.contains("GROUP")) {
            List<Integer> acc = new ArrayList<>();
            List<String> seg = new ArrayList<>();
            boolean add = true;
            for (int i = 0; i <= t.size(); i++) {
                String x = i < t.size() ? t.get(i) : "";
                if (i == t.size() || (x.equals("PLUS") || x.equals("MINUS")) && !seg.isEmpty() && i <= lastOp) {
                    int[] part = parseSelection(new ArrayList<>(seg));
                    for (int c : part) {
                        if (add) {
                            acc.remove(Integer.valueOf(c));
                            acc.add(c);
                        } else {
                            acc.remove(Integer.valueOf(c));
                        }
                    }
                    seg.clear();
                    add = !x.equals("MINUS");
                } else {
                    seg.add(x);
                }
            }
            return acc.stream().mapToInt(Integer::intValue).toArray();
        }
        List<String> plain = new ArrayList<>();
        List<String> mods = new ArrayList<>();
        for (int i = 0; i < t.size(); i++) {
            switch (t.get(i)) {
                case "ODD", "EVEN", "REVERSE", "RANDOM" -> mods.add(t.get(i));
                case "OFFSET" -> {
                    // {Offset} n: every nth channel; {Offset} alone opens the offset softkeys
                    if (i + 1 < t.size() && isNumber(t.get(i + 1))) {
                        int on = (int) number(t, i + 1);
                        i++;
                        if (i + 2 < t.size() && t.get(i + 1).equals("SLASH") && isNumber(t.get(i + 2))) {
                            // {Offset} 4 / 4: every 4th, starting at the 4th
                            mods.add("OFFSET" + on + "/" + (int) number(t, i + 2));
                            i += 2;
                        } else {
                            mods.add("OFFSET" + on);
                        }
                    }
                }
                case "MIRRORIN", "MIRROROUT", "INTERLEAVE" -> mods.add(t.get(i));
                case "REORDER" -> mods.add("REORDER"); // Eos p.509: back into numeric order
                case "CHPERGRP", "NUMGRPS", "JUMP" -> {
                    // {Chan Per Group} n, {Num Groups} n, {Jump} n: Offset's sub-group model
                    if (i + 1 < t.size() && isNumber(t.get(i + 1))) {
                        mods.add(t.get(i) + (int) number(t, i + 1));
                        i++;
                    }
                }
                default -> plain.add(t.get(i));
            }
        }
        int[] sel = plain.isEmpty() ? selection : parseChannels(plain);
        List<List<Integer>> grp = null;
        for (String m : mods) {
            if (m.equals("REORDER")) {
                // Eos p.509: {Reorder} puts the channels (and the sub-groups) back into numeric order
                if (grp != null) {
                    List<List<Integer>> sorted = new ArrayList<>();
                    for (List<Integer> g : grp) {
                        List<Integer> c = new ArrayList<>(g);
                        java.util.Collections.sort(c);
                        sorted.add(c);
                    }
                    sorted.sort(java.util.Comparator.comparingInt(g -> g.isEmpty() ? 0 : g.get(0)));
                    grp = sorted;
                    List<Integer> flat = new ArrayList<>();
                    grp.forEach(flat::addAll);
                    sel = flat.stream().mapToInt(Integer::intValue).toArray();
                } else {
                    sel = Arrays.stream(sel).sorted().toArray();
                }
                continue;
            }
            if (grp != null && (m.equals("MIRRORIN") || m.equals("MIRROROUT"))) {
                // with sub-groups, Mirror In / Out pair the groups
                {
                    grp = mirrorOrder(grp, m.equals("MIRROROUT"));
                }
                List<Integer> flat = new ArrayList<>();
                grp.forEach(flat::addAll);
                sel = flat.stream().mapToInt(Integer::intValue).toArray();
                continue;
            }
            if (m.startsWith("CHPERGRP") || m.startsWith("NUMGRPS") || m.startsWith("JUMP") || m.equals("INTERLEAVE")) {
                if (m.startsWith("CHPERGRP") || m.startsWith("NUMGRPS")) {
                    int n = Math.max(1, Integer.parseInt(m.substring(8)));
                    int per = m.startsWith("CHPERGRP") ? n : (int) Math.ceil(sel.length / (double) n);
                    grp = new ArrayList<>();
                    for (int i = 0; i < sel.length; i += Math.max(1, per)) {
                        List<Integer> g = new ArrayList<>();
                        for (int j = i; j < Math.min(sel.length, i + Math.max(1, per)); j++) {
                            g.add(sel[j]);
                        }
                        grp.add(g);
                    }
                } else if (m.startsWith("JUMP")) {
                    // Eos p.509: {Jump} n skips n channels after each group (Chan Per Group 3 Jump 1: 1-3, 5-7, 9-11)
                    int n = Math.max(0, Integer.parseInt(m.substring(4)));
                    int per = grp == null || grp.isEmpty() ? 1 : grp.get(0).size();
                    List<List<Integer>> kept = new ArrayList<>();
                    for (int i = 0; i < sel.length; i += per + n) {
                        List<Integer> g = new ArrayList<>();
                        for (int j = i; j < Math.min(sel.length, i + per); j++) {
                            g.add(sel[j]);
                        }
                        kept.add(g);
                    }
                    grp = kept;
                } else {
                    // Eos p.509: {InterLeave} makes sets spread through the list: Chan Per Group 4 on 1-12 = (1,4,7,10) (2,5,8,11) (3,6,9,12)
                    int per = grp == null || grp.isEmpty() ? Math.max(1, sel.length) : Math.max(1, grp.get(0).size());
                    int sets = (int) Math.ceil(sel.length / (double) per);
                    List<List<Integer>> ng = new ArrayList<>();
                    for (int k = 0; k < sets; k++) {
                        List<Integer> g = new ArrayList<>();
                        for (int j = k; j < sel.length; j += sets) {
                            g.add(sel[j]);
                        }
                        ng.add(g);
                    }
                    grp = ng;
                }
                List<Integer> flat = new ArrayList<>();
                grp = grp == null ? new ArrayList<>(List.of(new ArrayList<>(Arrays.stream(sel).boxed().toList()))) : grp;
                grp.forEach(flat::addAll);
                sel = flat.stream().mapToInt(Integer::intValue).toArray();
                continue;
            }
            List<Integer> out = new ArrayList<>();
            for (int i = 0; i < sel.length; i++) {
                boolean keep = switch (m) {
                    case "ODD" -> sel[i] % 2 == 0;
                    case "EVEN" -> sel[i] % 2 == 1;
                    case "REVERSE", "RANDOM", "MIRRORIN", "MIRROROUT" -> true;
                    default -> {
                        String[] nm = m.substring(6).split("/");
                        int every = Math.max(1, Integer.parseInt(nm[0]));
                        int from = nm.length > 1 ? Math.max(1, Integer.parseInt(nm[1])) - 1 : 0;
                        yield i >= from && (i - from) % every == 0;
                    }
                };
                if (keep) {
                    out.add(sel[i]);
                }
            }
            if (m.equals("MIRRORIN") || m.equals("MIRROROUT")) {
                // mirror: the outside pair first (In) or the middle pair first (Out)
                out = mirrorOrder(Arrays.stream(sel).boxed().toList(), m.equals("MIRROROUT"));
            } else if (m.equals("REVERSE")) {
                java.util.Collections.reverse(out);
            } else if (m.equals("RANDOM")) {
                java.util.Collections.shuffle(out);
            }
            sel = out.stream().mapToInt(Integer::intValue).toArray();
        }
        return sel;
    }

    /** Mirror order of a list: the outside pair first (In) or the middle pair first (Out). */
    private static <T> List<T> mirrorOrder(List<T> sel, boolean outward) {
        List<T> mo = new ArrayList<>();
        int a = 0, b = sel.size() - 1;
        while (a <= b) {
            mo.add(sel.get(a));
            if (a != b) {
                mo.add(sel.get(b));
            }
            a++;
            b--;
        }
        if (outward) {
            List<T> r = new ArrayList<>();
            for (int k = mo.size() - 2 + mo.size() % 2; k >= 0; k -= 2) {
                r.add(mo.get(k));
                if (k + 1 < mo.size() && mo.get(k + 1) != mo.get(k)) {
                    r.add(mo.get(k + 1));
                }
            }
            if (mo.size() % 2 == 1) {
                r.remove(mo.get(mo.size() - 1));
                r.add(0, mo.get(mo.size() - 1));
            }
            mo = r;
        }
        return mo;
    }

    /** The channels of the last parsed selection in the order they were typed (for View Channels). */
    private int[] typedOrder = new int[0];

    private int[] parseChannels(List<String> t) {
        int[] r = parseChannelsSorted(t);
        return r;
    }

    private int[] parseChannelsSorted(List<String> t) {
        TreeSet<Integer> set = new TreeSet<>();
        java.util.LinkedHashSet<Integer> typed = new java.util.LinkedHashSet<>();
        int i = t.get(0).equals("CHAN") ? 1 : 0;
        boolean add = true;
        while (i < t.size()) {
            if (t.get(i).equals("GROUP") && i + 1 < t.size() && (t.get(i + 1).equals("CUE") || t.get(i + 1).equals("SUB")
                    || t.get(i + 1).equals("EFFECT") || palKind(t.get(i + 1)) >= 0)) {
                // Group as a channel collector: [Group] [Cue] n, [Group] [Sub] n, [Group] [Palette] n, [Group] [Effect] n
                String what = t.get(i + 1);
                List<Integer> col = new ArrayList<>();
                if (what.equals("CUE")) {
                    Cue cc = cues.get(cueKey(t, i + 2));
                    for (int ch = 0; ch < CHANNELS && cc != null; ch++) {
                        if (cc.expl[ch]) {
                            col.add(ch);
                        }
                    }
                } else if (what.equals("EFFECT")) {
                    // the channels using the effect now, in the order they were stored in it
                    int en = (int) number(t, i + 2);
                    for (Effects.Run r : fx.running) {
                        if (r.effect() == en && r.stopAt() < 0) {
                            for (int c : r.chans()) {
                                if (!col.contains(c)) {
                                    col.add(c);
                                }
                            }
                        }
                    }
                } else if (what.equals("SUB")) {
                    int sb = subIndex(t, i + 2);
                    for (int ch = 0; ch < CHANNELS; ch++) {
                        if (subContent[sb][ch] != 0) {
                            col.add(ch);
                        }
                    }
                } else {
                    int[] pv = palettes.get(what).get(tnum(t, i + 2));
                    for (int ch = 0; ch < CHANNELS && pv != null; ch++) {
                        for (int q = -1; q < NP; q++) {
                            if (pv[palSlot(ch, q < 0 ? INT : q)] >= 0) {
                                col.add(ch);
                                break;
                            }
                        }
                    }
                }
                for (int c : col) {
                    if (add) {
                        set.add(c);
                        typed.add(c);
                    } else {
                        set.remove(c);
                        typed.remove(c);
                    }
                }
                i += 3;
                if (i < t.size()) {
                    String op = t.get(i++);
                    add = op.equals("PLUS");
                }
                continue;
            }
            if (t.get(i).equals("GROUP")) {
                int g0 = tnum(t, i + 1), g1 = g0;
                if (i + 3 < t.size() + 1 && i + 2 < t.size() && t.get(i + 2).equals("THRU")) {
                    g1 = tnum(t, i + 3);
                    i += 2;
                }
                List<Integer> gl = new ArrayList<>();
                // every group from g0 to g1 in number order (decimal groups between whole ones included)
                List<Integer> range = new ArrayList<>(g0 == g1 ? List.of(g0)
                        : groups.subMap(TORDER.compare(g0, g1) <= 0 ? g0 : g1, true, TORDER.compare(g0, g1) <= 0 ? g1 : g0, true).keySet());
                for (int gn : range) {
                    int[] gg = groups.get(gn);
                    if (gg == null && g0 == g1) {
                        throw new IllegalArgumentException("no group " + tname(gn));
                    }
                    for (int c : gg == null ? new int[0] : gg) {
                        gl.add(c);
                    }
                }
                int[] g = gl.stream().mapToInt(Integer::intValue).toArray();
                for (int c : g) {
                    if (add) {
                        set.add(c);
                        typed.add(c);
                    } else {
                        set.remove(c);
                        typed.remove(c);
                    }
                }
                i += 2;
                if (i < t.size()) {
                    String op = t.get(i++);
                    if (op.equals("GROUP")) {
                        i--; // [Group] 8 [Group] 9: an implied plus
                        add = true;
                    } else {
                        add = op.equals("PLUS");
                        if (!add && !op.equals("MINUS")) {
                            throw new IllegalArgumentException("unexpected " + label(op));
                        }
                    }
                }
                continue;
            }
            if (t.get(i).equals("CHAN")) {
                i++;
            }
            int a = (int) number(t, i++);
            int b = a;
            boolean viaFlexi = false;
            if (i < t.size() && t.get(i).equals("THRU")) {
                // a single [Thru] follows the Flexichannel state (channels outside it are skipped); [Thru] [Thru] ignores it
                viaFlexi = flexi != 0 && flexi != 6 && !(i + 1 < t.size() && t.get(i + 1).equals("THRU"));
                i += i + 1 < t.size() && t.get(i + 1).equals("THRU") ? 2 : 1;
                b = (int) number(t, i);
                i++;
            }
            int[] flexiView = viaFlexi ? flexiChans() : null;
            for (int c = a; a <= b ? c <= b : c >= b; c += a <= b ? 1 : -1) {
                if (c >= 1 && c <= CHANNELS && (flexiView == null || c == a || c == b || contains(flexiView, c - 1))) {
                    if (add) {
                        set.add(c - 1);
                        typed.add(c - 1);
                    } else {
                        set.remove(c - 1);
                        typed.remove(c - 1);
                    }
                }
            }
            if (i < t.size()) {
                String op = t.get(i++);
                if (op.equals("PLUS")) {
                    add = true;
                } else if (op.equals("MINUS")) {
                    add = false;
                } else {
                    throw new IllegalArgumentException("unexpected " + label(op));
                }
            }
        }
        typedOrder = typed.stream().mapToInt(Integer::intValue).toArray();
        return typedOrder.clone();
    }

    void record(List<String> t) {
        boolean only = !t.isEmpty() && t.get(0).equals("RECONLY");
        List<String> tt = only ? t.subList(1, t.size()) : t;
        if (tt.size() >= 2 && tt.get(0).equals("PATH") && isNumber(tt.get(1))) {
            // [Record] [Color Path] n: the picker's via colour becomes user path n (above the eight built-in ones)
            int pn = (int) number(tt, 1);
            if (pn < PATHS.length || pn > 1000) {
                throw new IllegalArgumentException("user colour path " + PATHS.length + "-1000");
            }
            userPaths.put(pn, pathVia.clone());
            message = "Color Path " + pn + " recorded: via " + pathVia[0] + " " + pathVia[1] + " " + pathVia[2];
            return;
        }
        if (!tt.isEmpty() && tt.get(0).equals("SNAPSHOT")) {
            // [Record] [Snapshot] n: stores the displays as they are now
            int sn = tt.size() > 1 && tt.get(1).equals("NEXT") ? (snapshots.isEmpty() ? 1 : snapshots.lastKey() + 1) : (int) number(tt, 1);
            if (sn < 1 || sn > 9999) {
                throw new IllegalArgumentException("snapshot 1-9999");
            }
            int el = 1;
            for (String w : tt) {
                el |= SNAP_BITS.getOrDefault(w, 0);
            }
            CompoundTag st = new CompoundTag();
            displays.save(st);
            captureSnapshot(st, el);
            snapshots.put(sn, st);
            message = "Snapshot " + sn + " recorded (" + snapshotWhat(st) + ")";
            return;
        }
        if (!tt.isEmpty() && palKind(tt.get(0)) >= 0) {
            int k = palKind(tt.get(0));
            int n = tt.size() > 1 && tt.get(1).equals("NEXT") ? nextFree(palettes.get(tt.get(0))) : tnum(tt, 1);
            palAllNps = tt.contains("ALLNPS");
            try {
                recordPalette(k, n, only, false);
            } finally {
                palAllNps = false;
            }
            if (tt.size() > 2 && tt.get(2).equals("LABEL") && confirmLine == null) {
                startLabel(List.of(tt.get(0), Integer.toString(n)));
            }
            return;
        }
        if (!tt.isEmpty() && tt.get(0).equals("GROUP")) {
            int g = tnum(tt, 1);
            // [Record] [Group] n with no channels: every channel not at its default; Record Only: the manual ones
            int[] chs = recChans != null ? recChans : g5b.activeCellChans().length > 0 ? g5b.activeCellChans() : only ? manualChans() : nonDefault(ALL_PARAMS);
            if (chs.length == 0) {
                throw new IllegalArgumentException("no channels to record");
            }
            if (groups.containsKey(g) && !confirmed && recordConfirm) {
                confirmLine = new ArrayList<>(lastLine);
                message = "Group " + tname(g) + " exists: [Enter] to replace";
                return;
            }
            groups.put(g, chs.clone());
            g5b.recordGroupCells(g);
            int[] subs = elemsFor(chs);
            if (subs != null) {
                groupSubs.put(g, subs.clone());
            } else {
                groupSubs.remove(g);
            }
            if (tt.size() > 2 && tt.get(2).equals("LABEL")) {
                startLabel(List.of("GROUP", Integer.toString(g)));
            }
            message = "Recorded Group " + tname(g) + " (" + chs.length + " ch)";
            return;
        }
        if (!tt.isEmpty() && tt.get(0).equals("SUB")) {
            int s = subIndex(tt, 1);
            // [Record] [Sub] n: all current values; Record Only: manual values; with channels: a selective store into it
            int[] chs = recChans != null ? recChans : only ? manualChans() : nonDefault(ALL_PARAMS);
            if (recChans == null && !only) {
                Arrays.fill(subContent[s], (byte) 0);
                subRows[s] = null;
            }
            for (int ch : chs) {
                int lv = Math.round(base(ch));
                subContent[s][ch] = (byte) Math.max(0, lv);
                for (int q = 0; q < NP; q++) {
                    boolean take = only ? progP[ch][q] >= 0 : fixture(ch).has(q) && Math.round(paramOut(ch, q)) != HOME[q];
                    if (take) {
                        sp(s)[ch * NP + q] = (byte) Math.round(paramOut(ch, q));
                    }
                }
            }
            // manual effects on its channels go into the sub, and run while it is up
            List<int[]> runs = runsOn(recChans);
            if (recChans == null && !only) {
                subFx.get(s).clear();
                subFxh[s].clear();
            }
            subFx.get(s).addAll(runs);
            holdRuns(subFxh[s], recChans);
            for (int[] r : runs) {
                fx.stop(r[0], Arrays.copyOfRange(r, 1, r.length));
            }
            subFxOn[s] = false;
            if (autoPlayback) {
                releaseLevels();
                releaseParams(null);
            }
            if (tt.size() > 2 && tt.get(2).equals("LABEL")) {
                startLabel(List.of("SUB", Integer.toString(s + 1)));
            }
            message = "Recorded Sub " + (s + 1) + " (" + chs.length + " ch" + (runs.isEmpty() ? "" : ", " + runs.size() + " effect" + (runs.size() == 1 ? "" : "s")) + ")";
            return;
        }
        boolean recOnly = false, update = false;
        int i = 0;
        if (!t.isEmpty() && t.get(0).equals("RECONLY")) {
            recOnly = true;
            i = 1;
        }
        if (i < t.size() && t.get(i).equals("CUE")) {
            i++;
        }
        int rl = viewList();
        List<Integer> given = null;
        if (i < t.size() && t.get(i).equals("NEXT")) {
            i++; // Record Next: the next cue by the step of the current one
        }
        if (i < t.size() && isNumber(t.get(i))) {
            if (t.get(i).startsWith(".") && !(i + 1 < t.size() && t.get(i + 1).equals("SLASH"))) {
                // Record . 5 while on cue 5 records 5.5 (a number with no whole part continues the current cue)
                int base = current >= 0 ? current : selCue;
                if (base < 0) {
                    throw new IllegalArgumentException("no current cue for " + t.get(i));
                }
                int frac = (int) Math.round(number(t, i) * 1000);
                if (frac <= 0 || frac >= 1000) {
                    throw new IllegalArgumentException("bad cue number");
                }
                given = List.of(base / 1000 * 1000 + frac);
                i++;
            } else {
                CueSet cs = cueSet(t, i, false);
                given = cs.keys;
                rl = cs.list;
                i = cs.next;
            }
        }
        final int fi = i;
        final List<Integer> fgiven = given;
        final boolean fro = recOnly;
        inList(rl, () -> {
            List<Integer> todo = fgiven;
            if (todo == null) {
                int last = current >= 0 ? current : (cues.isEmpty() ? 0 : cues.lastKey());
                int step = cueStep(last);
                int key = (last / step + 1) * step;
                while (cues.containsKey(key)) {
                    key += step;
                }
                todo = List.of(key);
            }
            if (todo.size() > 1 && !fro && !confirmed && recordConfirm && todo.stream().anyMatch(cues::containsKey)) {
                confirmLine = new ArrayList<>(lastLine);
                message = "Cues " + cueListNames(todo) + ": some exist, [Enter] to replace";
                return;
            }
            boolean sc = confirmed, sk = storeKeepManual;
            confirmed = confirmed || todo.size() > 1;
            try {
                for (int n = 0; n < todo.size(); n++) {
                    storeKeepManual = n < todo.size() - 1;
                    store(todo.get(n), t.subList(fi, t.size()), fro, false);
                }
            } finally {
                confirmed = sc;
                storeKeepManual = sk;
            }
            if (todo.size() > 1) {
                message = "Recorded Cue " + cueListNames(todo);
            }
        });
        showList(rl);
    }

    /** The cues named by a Record / Update / Delete / attribute command: n, n + m, n Thru m (the existing ones between), with an
     * optional list (l / n) in front of the first number. */
    private record CueSet(List<Integer> keys, int list, int next) { }

    private CueSet cueSet(List<String> t, int i, boolean existing) {
        int j = cueRef(t, i);
        int l = refList;
        List<Integer> keys = new ArrayList<>();
        int start = refKey;
        TreeMap<Integer, Cue> cs = lists.getOrDefault(l, new TreeMap<>());
        while (true) {
            if (j + 1 < t.size() && t.get(j).equals("THRU") && isNumber(t.get(j + 1))) {
                int end = cueKey(t, j + 1);
                int lo = Math.min(start, end), hi = Math.max(start, end);
                int before = keys.size();
                for (int k : cs.keySet()) {
                    if (k >= lo && k <= hi && !keys.contains(k)) {
                        keys.add(k);
                    }
                }
                if (keys.size() == before) {
                    throw new IllegalArgumentException("no cue between " + cueName(lo) + " and " + cueName(hi));
                }
                j += 2;
            } else {
                if (existing && !cs.containsKey(start)) {
                    throw new IllegalArgumentException("no cue " + (l == 1 ? "" : l + "/") + cueName(start));
                }
                if (!keys.contains(start)) {
                    keys.add(start);
                }
            }
            if (j + 1 < t.size() && t.get(j).equals("PLUS")) {
                int n = j + 1;
                if (n < t.size() && t.get(n).equals("CUE")) {
                    n++;
                }
                if (n < t.size() && isNumber(t.get(n))) {
                    start = cueKey(t, n);
                    j = n + 1;
                    continue;
                }
            }
            break;
        }
        return new CueSet(keys, l, j);
    }

    private static String cueListNames(List<Integer> ks) {
        StringBuilder b = new StringBuilder();
        for (int k : ks) {
            b.append(b.isEmpty() ? "" : " + ").append(cueName(k));
        }
        return b.toString();
    }

    /** Update: puts the manual values into the current cue (tracking or cue only), then clears them. */
    private void update(List<String> t) {
        t = g3.takeKinds(t); // [Update] [Color Palette]: that target is left out of the Update dialog
        try {
            update0(t);
        } finally {
            g3.updSkip.clear();
        }
    }

    private void update0(List<String> t) {
        if (!t.isEmpty() && palKind(t.get(0)) >= 0) {
            List<String> pt = new ArrayList<>(t);
            palUpdLast = pt.remove("LASTREF");
            palUpdBreak = pt.remove("BREAKNEST");
            palUpdAbs = pt.remove("MAKEABS");
            pt.remove("REFONLY");
            pt.remove("UPDALL");
            palUpdLast |= updateMode == 3 && !palUpdAbs; // Setup > Record Defaults > Update Mode
            palUpdLast &= updateLastRef; // Setup > Record Defaults: a modifier switched off there is not applied
            palUpdBreak &= breakNested;
            try {
                recordPalette(palKind(pt.get(0)), tnum(pt, 1), false, true);
            } finally {
                palUpdLast = palUpdBreak = palUpdAbs = false;
            }
            return;
        }
        if (!t.isEmpty() && t.get(0).equals("GROUP")) {
            int g = tnum(t, 1);
            int[] old = groups.getOrDefault(g, new int[0]);
            List<Integer> l = new ArrayList<>();
            for (int c : old) {
                l.add(c);
            }
            for (int c : recChans == null ? new int[0] : recChans) {
                if (!l.contains(c)) {
                    l.add(c); // added at the end of the ordered list
                }
            }
            groups.put(g, l.stream().mapToInt(Integer::intValue).toArray());
            message = "Updated Group " + tname(g) + " (" + l.size() + " ch)";
            return;
        }
        if (!t.isEmpty() && t.get(0).equals("SUB")) {
            int s = subIndex(t, 1);
            List<Integer> l = new ArrayList<>();
            for (int ch = 0; ch < CHANNELS; ch++) {
                if (subContent[s][ch] != 0 || recChans != null && contains(recChans, ch)) {
                    l.add(ch);
                }
            }
            for (int ch : l) {
                subContent[s][ch] = (byte) Math.round(base(ch));
                for (int q = 0; q < NP; q++) {
                    if (progP[ch][q] >= 0) {
                        sp(s)[ch * NP + q] = (byte) progP[ch][q];
                    }
                }
            }
            if (autoPlayback) {
                releaseLevels();
                releaseParams(null);
            }
            message = "Updated Sub " + (s + 1) + " (" + l.size() + " ch)";
            return;
        }
        // the Update dialogue: {Make Absolute} (default), {Ref Only}, {All}, {Last Ref}
        List<String> ut = new ArrayList<>(t);
        updateModeNow = -1;
        for (int j = 0; j < ut.size(); ) {
            int m = switch (ut.get(j)) {
                case "MAKEABS" -> 0;
                case "REFONLY" -> 1;
                case "UPDALL" -> 2;
                case "LASTREF" -> 3;
                default -> -1;
            };
            if (m >= 0) {
                updateModeNow = m;
                ut.remove(j);
            } else {
                j++;
            }
        }
        final List<String> t2 = ut;
        int i = !t2.isEmpty() && t2.get(0).equals("CUE") ? 1 : 0;
        int rl = viewList();
        List<Integer> given = null;
        if (i < t2.size() && isNumber(t2.get(i))) {
            CueSet cs = cueSet(t2, i, true);
            given = cs.keys;
            rl = cs.list;
            i = cs.next;
        }
        final int fi = i;
        final List<Integer> fgiven = given;
        final boolean master = rl == list;
        try {
            inList(rl, () -> {
                List<Integer> todo = fgiven != null ? fgiven : List.of(master ? current : selCue);
                for (int key : todo) {
                    if (key < 0 || !cues.containsKey(key)) {
                        throw new IllegalArgumentException("no cue to update");
                    }
                }
                boolean sk = storeKeepManual;
                try {
                    for (int n = 0; n < todo.size(); n++) {
                        storeKeepManual = n < todo.size() - 1;
                        store(todo.get(n), t2.subList(fi, t2.size()), true, true);
                    }
                } finally {
                    storeKeepManual = sk;
                }
                if (todo.size() > 1) {
                    message = "Updated Cue " + cueListNames(todo);
                }
            });
        } finally {
            updateModeNow = -1;
            Arrays.fill(removedMove, false);
        }
        showList(rl);
    }

    /** List and cue number parsed by {@link #cueRef}. */
    int refKey;

    /** Reads "n" or "list / n" at {@code i}; switches to that list; returns the index after it. */
    int cueRef(List<String> t, int i) {
        if (i + 2 < t.size() && t.get(i + 1).equals("SLASH") && isNumber(t.get(i + 2))) {
            // "list / n": the master playback stays on its list; only the list the displays show changes
            refList = (int) number(t, i);
            lists.computeIfAbsent(refList, k -> new TreeMap<>());
            refKey = cueKey(t, i + 2);
            return i + 3;
        }
        refList = viewList();
        refKey = cueKey(t, i);
        return i + 1;
    }

    /** The list parsed by the last {@link #cueRef}. */
    int refList;
    /** The list the PSD and the cue commands work on, when not the master's (-1 = the master's). */
    public int viewList = -1;

    public int viewList() {
        return viewList > 0 && lists.containsKey(viewList) ? viewList : list;
    }

    public TreeMap<Integer, Cue> viewCues() {
        return viewList() == list ? cues : lists.get(viewList());
    }

    /** The master's current cue when its list is the one shown, else none. */
    public int viewCurrent() {
        return viewList() == list ? current : -1;
    }

    /** Runs {@code r} with list {@code n} as the working list (record, update, delete ...) while the master playback keeps
     * its list and cue. */
    private void inList(int n, Runnable r) {
        int sv = viewList;
        viewList = -1;
        if (n == list) {
            try {
                r.run();
            } finally {
                viewList = sv;
            }
            return;
        }
        int sl = list, scur = current, spk = pendingKey, spl = playList, spkey = playKey;
        TreeMap<Integer, Cue> sc = cues;
        list = n;
        cues = lists.computeIfAbsent(n, k -> new TreeMap<>());
        current = -1;
        pendingKey = -1;
        try {
            r.run();
        } finally {
            list = sl;
            cues = sc;
            current = scur;
            pendingKey = spk;
            playList = spl;
            playKey = spkey;
            viewList = sv;
        }
    }

    /** Makes list {@code n} the one the displays and cue commands work on (without moving the master). */
    private void showList(int n) {
        viewList = n == list ? -1 : n;
    }

    /** Applies cue attributes: Time up [/ down], Delay, Follow, Hang, Mark; returns whether "Cue Only" was given. */
    /** Part named in the last record / cue command (0 none), and Trace given. */
    private int attrPart;
    private boolean blockPending, iblockPending, attrForce;
    /** How many Trace keys were given (Trace Trace goes back through every cue of the tracking range). */
    private int attrTrace;

    /** Block (a flag, as on Eos): the values that track into the cue are held there (shown white), so changes earlier in
     * the list stop at it; [Cue] n [Block] again removes the flag and the held values. */
    private void applyIBlock(int key, Cue c) {
        iblockPending = false;
        if (c.iblock) {
            for (int ch = 0; ch < CHANNELS; ch++) {
                if (c.iblockCh[ch]) {
                    c.expl[ch] = false;
                    c.iblockCh[ch] = false;
                }
            }
            c.iblock = false;
            return;
        }
        for (int ch = 0; ch < CHANNELS; ch++) {
            if (!c.expl[ch]) {
                c.levels[ch] = (byte) trackedLevel(cues, key, ch);
                c.expl[ch] = true;
                c.iblockCh[ch] = true;
            }
        }
        c.iblock = true;
    }

    private void applyBlock(int key, Cue c) {
        blockPending = false;
        if (c.blocked) {
            for (int ch = 0; ch < CHANNELS; ch++) {
                if (c.blockedCh[ch]) {
                    c.expl[ch] = false;
                    for (int q = 0; q < NP; q++) {
                        c.explP[ch * NP + q] = false;
                    }
                    c.blockedCh[ch] = false;
                }
            }
            c.blocked = false;
            return;
        }
        for (int ch = 0; ch < CHANNELS; ch++) {
            if (c.expl[ch]) {
                continue;
            }
            int lv = trackedLevel(cues, key, ch);
            int[] pv = new int[NP];
            for (int q = 0; q < NP; q++) {
                pv[q] = trackedParam(cues, key, ch, q);
            }
            c.levels[ch] = (byte) lv;
            c.expl[ch] = true;
            c.blockedCh[ch] = true;
            for (int q = 0; q < NP; q++) {
                if (!c.explP[ch * NP + q]) {
                    c.params[ch * NP + q] = (byte) pv[q];
                    c.explP[ch * NP + q] = true;
                }
            }
        }
        c.blocked = true;
    }

    private boolean attributes(Cue c, List<String> t) {
        boolean cueOnly = !trackMode;
        attrPart = 0;
        attrTrace = 0;
        attrForce = false;
        int cat = -1;
        int timeStep = 0;
        for (int i = 0; i < t.size(); ) {
            String tk = t.get(i);
            // Eos timing: [Time] n = up (and down); a second [Time] = down; then Focus, Color, Beam
            if (tk.equals("TIME") && cat < 0 && attrPart == 0) {
                timeStep++;
                if (i + 1 < t.size() && t.get(i + 1).equals("TIME")) {
                    i++;
                    continue;
                }
                if (timeStep > 1 && i + 1 < t.size() && isNumber(t.get(i + 1))) {
                    int v = time(t, i + 1);
                    switch (timeStep) {
                        case 2 -> c.down = v;
                        case 3 -> c.ftime = v;
                        case 4 -> c.ctime = v;
                        default -> c.btime = v;
                    }
                    i += 2;
                    continue;
                }
                if (i + 1 < t.size() && t.get(i + 1).equals("SLASH") && i + 2 < t.size()) {
                    // [Time] / n: the down time only
                    c.down = time(t, i + 2);
                    i += 3;
                    continue;
                }
            }
            if (tk.equals("DELAY") && cat >= 0 && i + 1 < t.size()) {
                // {Color} [Delay] n: one category's delay
                int v = time(t, i + 1);
                if (cat == 0) {
                    c.fdelay = v;
                } else if (cat == 1) {
                    c.cdelay = v;
                } else {
                    c.bdelay = v;
                }
                cat = -1;
                i += 2;
                continue;
            }
            if (tk.equals("STOPFX")) {
                // {Stop FX} n: the cue stops effect n (again removes the stop); alone: stops every effect
                if (i + 1 < t.size() && isNumber(t.get(i + 1))) {
                    int n = (int) number(t, i + 1);
                    if (!c.stopFx.remove(Integer.valueOf(n))) {
                        c.stopFx.add(n);
                    }
                    i += 2;
                } else {
                    c.stopAllFx = !c.stopAllFx;
                    i++;
                }
                continue;
            }
            if (tk.equals("SCENE")) {
                c.scene = c.scene.isEmpty() ? (c.label.isEmpty() ? "Scene" : c.label) : "";
                i++;
                continue;
            }
            if (tk.equals("EXECUTE")) {
                // {Execute} [+ / -] Macro n / Cue l / n / Snapshot n / Go After Loop: the cue's triggers (Eos p.608)
                i = g3.execute(t, i, c, -1);
                continue;
            }
            if (tk.equals("DELAY") && i + 2 < t.size() && t.get(i + 1).equals("SLASH")) {
                // [Delay] / n: the down fade's delay
                c.ddelay = time(t, i + 2);
                i += 3;
                continue;
            }
            if (tk.equals("HANG") && i + 2 < t.size() && t.get(i + 1).equals("MINUS")) {
                c.hang = -time(t, i + 2); // negative hang: the next cue overlaps
                c.follow = -1;
                i += 3;
                continue;
            }
            if (tk.equals("LINK")) {
                // {Link/Loop} n links to cue n (n / m: another list); {Link/Loop} n {Link/Loop} k loops k times; alone removes
                if (i + 1 >= t.size() || !isNumber(t.get(i + 1))) {
                    c.linkKey = -1;
                    c.linkList = -1;
                    c.loop = -1;
                    i++;
                    continue;
                }
                int j = cueRef(t, i + 1);
                c.linkKey = refKey;
                c.linkList = refList;
                i = j;
                if (i + 1 < t.size() && t.get(i).equals("LINK") && isNumber(t.get(i + 1))) {
                    c.loop = (int) number(t, i + 1);
                    i += 2;
                }
                continue;
            }
            if (tk.equals("RATE")) {
                c.rate = i + 1 < t.size() && isNumber(t.get(i + 1)) ? Math.max(0, Math.min(2000, (int) number(t, i + 1))) : 100;
                i += i + 1 < t.size() && isNumber(t.get(i + 1)) ? 2 : 1;
                continue;
            }
            if (tk.equals("CURVE")) {
                c.curve = i + 1 < t.size() && isNumber(t.get(i + 1)) ? curveRef(number(t, i + 1)) : -1;
                i += i + 1 < t.size() && isNumber(t.get(i + 1)) ? 2 : 1;
                continue;
            }
            if (tk.equals("ALLFADE")) {
                c.allFade = !c.allFade;
                i++;
                continue;
            }
            int[] pt = attrPart > 0 ? c.parts.computeIfAbsent(attrPart, k -> new int[] {c.up, c.down, 0}) : null;
            switch (t.get(i)) {
                case "PART" -> {
                    attrPart = (int) number(t, i + 1);
                    if (attrPart < 1 || attrPart > 20) {
                        throw new IllegalArgumentException("part 1-20");
                    }
                    i += 2;
                }
                case "FP", "CP", "BP", "CATFOCUS", "CATCOLOR", "CATBEAM" -> {
                    cat = t.get(i).equals("FP") || t.get(i).equals("CATFOCUS") ? 0 : t.get(i).equals("CP") || t.get(i).equals("CATCOLOR") ? 1 : 2;
                    i++;
                }
                case "MANUAL" -> {
                    c.manualTime = !c.manualTime;
                    i++;
                }
                case "TIMEDIS" -> {
                    c.timeDis = !c.timeDis;
                    i++;
                }
                case "SCENEEND" -> {
                    c.sceneEnd = !c.sceneEnd;
                    i++;
                }
                case "NOTE" -> i++; // opens the note keyboard when it ends the line (Cue 5 Note)
                case "ALERTTIME" -> {
                    // {Alert Time} t: the time a manual Go is expected after the cue; + / - adjust it; nothing clears it
                    int j0 = i + 1;
                    if (c.follow >= 0 || c.hang != -1) {
                        throw new IllegalArgumentException("a cue with follow / hang cannot have an alert");
                    }
                    if (j0 + 1 < t.size() && (t.get(j0).equals("PLUS") || t.get(j0).equals("MINUS")) && isNumber(t.get(j0 + 1))) {
                        int d = time(t, j0 + 1) * (t.get(j0).equals("PLUS") ? 1 : -1);
                        c.alert = clampTime(Math.max(0, c.alert) + d);
                        i += 3;
                    } else if (j0 < t.size() && isNumber(t.get(j0))) {
                        c.alert = clampTime(time(t, j0));
                        i += 2;
                    } else {
                        c.alert = -1;
                        i++;
                    }
                }
                case "TIME" -> {
                    int j0 = i + 1;
                    if (j0 < t.size() && t.get(j0).equals("MANUAL")) {
                        c.manualTime = !c.manualTime; // Time Manual: the master faders run the cue's fade
                        i += 2;
                        break;
                    }
                    if (j0 < t.size() && t.get(j0).equals("TIMEDIS")) {
                        c.timeDis = !c.timeDis;
                        i += 2;
                        break;
                    }
                    if (j0 + 1 < t.size() && (t.get(j0).equals("PLUS") || t.get(j0).equals("MINUS")) && isNumber(t.get(j0 + 1))) {
                        // Time + 3 / Time - 2: relative to the cue's time (a category's with Focus / Color / Beam before)
                        int d = time(t, j0 + 1) * (t.get(j0).equals("PLUS") ? 1 : -1);
                        i += 3;
                        if (cat >= 0) {
                            int base = cat == 0 ? c.ftime : cat == 1 ? c.ctime : c.btime;
                            int nv = clampTime((base < 0 ? c.up : base) + d);
                            if (cat == 0) {
                                c.ftime = nv;
                            } else if (cat == 1) {
                                c.ctime = nv;
                            } else {
                                c.btime = nv;
                            }
                            cat = -1;
                        } else if (pt != null) {
                            pt[0] = clampTime(pt[0] + d);
                            pt[1] = clampTime(pt[1] + d);
                        } else {
                            c.up = clampTime(c.up + d);
                            c.down = clampTime(c.down + d);
                        }
                        break;
                    }
                    if (j0 >= t.size() || !isNumber(t.get(j0)) && !t.get(j0).equals("SLASH")) {
                        // Time [Enter]: back to the Setup times (a category: its Setup time)
                        i++;
                        if (cat >= 0) {
                            if (cat == 0) {
                                c.ftime = focusTime;
                            } else if (cat == 1) {
                                c.ctime = colorTime;
                            } else {
                                c.btime = beamTime;
                            }
                            cat = -1;
                        } else {
                            c.up = cueTime;
                            c.down = downTime;
                            c.ftime = focusTime;
                            c.ctime = colorTime;
                            c.btime = beamTime;
                        }
                        break;
                    }
                    int v = time(t, i + 1);
                    i += 2;
                    if (cat >= 0) {
                        if (cat == 0) {
                            c.ftime = v;
                        } else if (cat == 1) {
                            c.ctime = v;
                        } else {
                            c.btime = v;
                        }
                        cat = -1;
                        break;
                    }
                    int dn = v;
                    if (i + 1 < t.size() && t.get(i).equals("SLASH")) {
                        dn = time(t, i + 1);
                        i += 2;
                    }
                    if (pt != null) {
                        pt[0] = v;
                        pt[1] = dn;
                    } else {
                        c.up = v;
                        c.down = dn;
                    }
                }
                case "DELAY" -> {
                    if (pt != null) {
                        pt[2] = time(t, i + 1);
                    } else {
                        c.delay = time(t, i + 1);
                    }
                    i += 2;
                }
                case "BLOCK" -> {
                    blockPending = true;
                    i++;
                }
                case "IBLOCK" -> {
                    iblockPending = true;
                    i++;
                }
                case "ASSERT" -> {
                    c.asserted = !c.asserted;
                    i++;
                }
                case "PATH" -> {
                    c.path = clampPath((int) number(t, i + 1));
                    i += 2;
                }
                case "TRACE" -> {
                    attrTrace++;
                    i++;
                }
                case "FOLLOW" -> {
                    c.follow = i + 1 < t.size() && t.get(i + 1).equals("OUT") ? -1 : time(t, i + 1);
                    c.hang = -1;
                    i += 2;
                }
                case "HANG" -> {
                    c.hang = i + 1 < t.size() && t.get(i + 1).equals("OUT") ? -1 : time(t, i + 1);
                    c.follow = -1;
                    i += 2;
                }
                case "MARK" -> {
                    boolean pri = i + 1 < t.size() && (t.get(i + 1).equals("MARKHI") || t.get(i + 1).equals("MARKLO"));
                    if (!pri) {
                        c.mark = !c.mark;
                        c.markPri = 0; // a plain Mark toggle takes the priority with it
                    }
                    i++;
                }
                case "AUTOMARKOFF" -> {
                    c.autoMarkOff = !c.autoMarkOff;
                    i++;
                }
                case "MARKHI", "MARKLO" -> {
                    g4.setMarkPriority(c, t.get(i).equals("MARKHI") ? 1 : 2);
                    i++;
                }
                case "PREHEAT" -> {
                    c.preheat = !c.preheat;
                    i++;
                }
                case "QONLY" -> {
                    cueOnly = !cueOnly;
                    // Track pressed when the Setup default is Cue Only: the values are forced through later blocks and moves
                    attrForce = !cueOnly && !trackMode;
                    i++;
                }
                default -> throw new IllegalArgumentException("unexpected " + label(t.get(i)));
            }
        }
        return cueOnly;
    }

    /**
     * Records into cue {@code key}: the whole stage (or only manual values for Record Only / Update)
     * becomes move instructions where it differs from what tracks in; in cue-only mode the next cue
     * keeps the old values so the change does not track on.
     */
    static final java.util.Map<String, Integer> TARGET_LISTS = java.util.Map.ofEntries(java.util.Map.entry("GROUP", Displays.GROUPS),
            java.util.Map.entry("SUB", Displays.SUBS), java.util.Map.entry("MACRO", Displays.MACROS), java.util.Map.entry("EFFECT", Displays.EFFECTS),
            java.util.Map.entry("PRESET", Displays.PRESETS), java.util.Map.entry("IP", Displays.IP), java.util.Map.entry("FP", Displays.FP),
            java.util.Map.entry("CP", Displays.CP), java.util.Map.entry("BP", Displays.BP), java.util.Map.entry("CUE", Displays.CUES),
            java.util.Map.entry("PARK", Displays.PARK));

    /** Channels named on a Record / Update line ([chans] [Record] target), null when the line starts with Record. */
    private int[] recChans;

    /** Channels with anything not at its default: intensity up, or a parameter off home (for the parameters asked). */
    private int[] nonDefault(int[] params) {
        List<Integer> l = new ArrayList<>();
        for (int ch = 0; ch < CHANNELS; ch++) {
            for (int q : params) {
                boolean on = q == INT ? Math.round(base(ch)) > 0 : fixture(ch).has(q) && Math.round(paramOut(ch, q)) != HOME[q];
                if (on) {
                    l.add(ch);
                    break;
                }
            }
        }
        return l.stream().mapToInt(Integer::intValue).toArray();
    }

    private static final int[] ALL_PARAMS = allParams();

    private static int[] allParams() {
        int[] a = new int[NP + 1];
        a[0] = INT;
        for (int q = 0; q < NP; q++) {
            a[q + 1] = q;
        }
        return a;
    }

    /** Channels a selective store records (null: all). */
    private int[] storeOnly;
    boolean confirmed;

    /** Selective store by category (bits 1 intensity, 2 focus, 4 color, 8 beam; -1 all) and by single parameter (index q + 1), and
     * what a negative store leaves out; Rem Dim Record stores the channels not selected at 0. */
    private int storeCats = -1, storeExclCats;
    private boolean[] storeParamSel, storeParamExcl;
    private boolean storeZeroOthers, storeKeepManual, storeForce;
    /** Update mode: 0 Make Absolute, 1 Ref Only, 2 All, 3 Last Ref (-1: the Setup default). */
    private int updateModeNow = -1;
    /** {@code Update} on channels taken out of the cue by {@code chan At Enter} while a cue was active. */
    private final boolean[] removedMove = new boolean[CHANNELS];

    private static int catBit(int q) {
        return q == INT ? 1 : category(q) == 0 ? 2 : category(q) == 1 ? 4 : 8;
    }

    /** Whether the selective store takes parameter q (INT intensity). */
    private int curStoreCh = -1;

    private boolean storeTakes(int q) {
        if (curStoreCh >= 0 && (nullP[curStoreCh] & bitOf(q)) != 0) {
            return false; // {Make Null} on this parameter: Record leaves it out
        }
        if (recFilter != 0 && (recFilter & bitOf(q)) == 0) {
            return false; // Record Filters: this parameter is not in the filter, it is not stored
        }
        boolean sel = (storeCats == -1 && storeParamSel == null) || (storeCats & catBit(q)) != 0 || storeParamSel != null && storeParamSel[q + 1];
        boolean excl = (storeExclCats & catBit(q)) != 0 || storeParamExcl != null && storeParamExcl[q + 1];
        return sel && !excl;
    }

    private void store(int key, List<String> attrs, boolean manualOnly, boolean update) {
        Cue old = cues.get(key);
        if (old != null && !update && !manualOnly && !confirmed && recordConfirm) {
            // Record Confirm: overwriting a cue needs a second [Enter]
            confirmLine = new ArrayList<>(lastLine);
            message = "Cue " + cueLabel(key) + " exists: [Enter] to replace";
            return;
        }
        Cue c = new Cue();
        if (old != null) {
            c.copyFrom(old);
        } else {
            c.up = cueTime; // Setup > Cue Settings > Default Up / Down / Focus / Color / Beam Time
            c.down = downTime;
            c.ftime = focusTime;
            c.ctime = colorTime;
            c.btime = beamTime;
        }
        boolean cueOnly = attributes(c, attrs);
        g5b.recordCue(c);
        boolean intOnly = update && intCueOnly && !cueOnly; // Setup > Record Defaults > Intensity Cue Only: intensity updates never track
        // manual effects running on stage are recorded into the cue (Eos records effects into cues)
        Integer prev = cues.lowerKey(key), next = cues.higherKey(key);
        // effects track: what the cues before already run is not stored again; one stopped by hand is stored as a stop
        var fxBefore = fxAt(cues, prev);
        for (Effects.Run r : fx.running) {
            if (r.stopAt() >= 0) {
                continue;
            }
            int[] run = new int[r.chans().length + 1];
            run[0] = r.effect();
            System.arraycopy(r.chans(), 0, run, 1, r.chans().length);
            c.fxRuns.removeIf(x -> x[0] == r.effect());
            c.stopFx.remove(Integer.valueOf(r.effect()));
            g3.recordRestart(c, r.effect());
            if (!Arrays.equals(fxBefore.get(r.effect()), r.chans()) || fx.attrOv.contains(r)) {
                c.fxRuns.add(run);
                Effects.Effect se = fx.settings(r);
                if (se != null) {
                    c.fxh.copy.put(r.effect(), Effects.copyOf(se));
                }
                if (fxDelayMan.containsKey(r.effect())) {
                    c.fxh.delay.put(r.effect(), fxDelayMan.get(r.effect()));
                }
            }
            // Eos p.663: a BPM override on the running effect is recorded with the cue (it is the cue's, not the effect's)
            c.fxh.bpm.keySet().removeIf(k -> k / 100000L == r.effect());
            fx.overridesOf(r.effect()).forEach((k, v) -> c.fxh.bpm.put(r.effect() * 100000L + k, v));
            c.fxh.ov.keySet().removeIf(k -> k / 100000L == r.effect());
            fx.overridesFull(r.effect()).forEach((k, v) -> c.fxh.ov.put(r.effect() * 100000L + k, v));
        }
        if (cueFxStopAll && !fxBefore.isEmpty()) {
            c.stopAllFx = true;
        } else {
            for (int n : cueFxStopped) {
                if (fxBefore.containsKey(n) && fx.running.stream().noneMatch(r -> r.effect() == n && r.stopAt() < 0)
                        && !c.stopFx.contains(n)) {
                    c.stopFx.add(n);
                }
            }
        }
        cueFxStopped.clear();
        cueFxStopAll = false;
        int changed = 0;
        int[] beforeL = new int[CHANNELS];
        int[][] beforeP = new int[CHANNELS][NP];
        for (int ch = 0; ch < CHANNELS; ch++) {
            beforeL[ch] = old != null ? trackedLevel(cues, key, ch) : prev == null ? 0 : trackedLevel(cues, prev, ch);
            for (int q = 0; q < NP; q++) {
                beforeP[ch][q] = old != null ? trackedParam(cues, key, ch, q) : prev == null ? HOME[q] : trackedParam(cues, prev, ch, q);
            }
        }
        int ufl = update ? (updateModeNow >= 0 ? updateModeNow : updateMode) : 0;
        for (int ch = 0; ch < CHANNELS; ch++) {
            boolean zeroOnly = storeZeroOthers && storeOnly != null && !contains(storeOnly, ch);
            curStoreCh = ch;
            if (nulled[ch] || !partOk(list, ch) || storeOnly != null && !contains(storeOnly, ch) && !zeroOnly || storeExclude != null && contains(storeExclude, ch)) {
                continue; // {Make Null}, a channel outside the list's partition, not in a selective store, or left out by a negative store
            }
            if (!storeKeepManual) {
                for (int k = 0; k < 4; k++) {
                    if (progTime[ch * 4 + k] >= 0) {
                        c.chTime[ch * 4 + k] = progTime[ch * 4 + k];
                        progTime[ch * 4 + k] = -1;
                    }
                }
                g5.recordStops(c, ch);
                if (progAssert[ch]) {
                    c.assertCh[ch] = true;
                    progAssert[ch] = false;
                }
                if (progMark[ch]) {
                    if (progMarkTo[ch] >= 0) {
                        g4.createMarkCue(cues, progMarkTo[ch]); // a mark to a cue that is not there yet makes it
                    }
                    applyMark(cues, key, c, ch, progMarkMask[ch], progMarkTo[ch], progMarkEmg[ch]);
                    progMark[ch] = false;
                    progMarkMask[ch] = 0;
                    progMarkTo[ch] = -1;
                    progMarkEmg[ch] = false;
                }
                if (progPath[ch] != 0) {
                    c.chPath.put(ch, progPath[ch]);
                    progPath[ch] = 0;
                }
            }
            if (update && removedMove[ch]) {
                // chan At Enter then Update: the channel's moves come out of the cue
                c.expl[ch] = false;
                for (int q = 0; q < NP; q++) {
                    c.explP[ch * NP + q] = false;
                }
                for (int sl = 0; sl <= NP; sl++) {
                    c.autoBlk[ch * (NP + 1) + sl] = false;
                    c.refs[ch * (NP + 1) + sl] = -1;
                }
                continue;
            }
            if (update && (ufl == 1)) {
                continue; // Ref Only: the cue itself is not changed
            }
            if (g4.recExcluded(ch)) {
                continue; // Exclude From Record: output of such a cue list is not recorded into another target
            }
            int lvl = zeroOnly ? 0 : Math.round(manualOnly ? base(ch) : Math.max(base(ch), subRecordLevel(ch)));
            int trackedIn = prev == null ? 0 : trackedLevel(cues, prev, ch);
            boolean take = manualOnly ? prog[ch] >= 0 : lvl != trackedIn || c.expl[ch];
            if (storeTakes(INT) && take && (lvl != beforeL[ch] || !manualOnly || prog[ch] >= 0)) {
                if (!c.expl[ch] || c.levels[ch] != lvl) {
                    changed++;
                }
                c.levels[ch] = (byte) lvl;
                boolean wasMove = old != null && old.expl[ch];
                boolean same = lvl == trackedIn;
                // AutoBlock: a move the cue already held stays one when it now equals what tracks in
                boolean auto = !manualOnly && wasMove && same;
                c.expl[ch] = !same || manualOnly || auto;
                c.autoBlk[ch * (NP + 1)] = auto || c.autoBlk[ch * (NP + 1)] && same && c.expl[ch];
                if (!same) {
                    c.autoBlk[ch * (NP + 1)] = false;
                }
            }
            for (int q = 0; q < NP; q++) {
                if (zeroOnly || !storeTakes(q)) {
                    continue;
                }
                int v = Math.round(paramOut(ch, q));
                int tracked = prev == null ? HOME[q] : trackedParam(cues, prev, ch, q);
                // a manual value that now references a palette is a change even when the number is the same
                boolean refMove = progP[ch][q] >= 0 && progRef[ch][1 + q] >= 0;
                boolean takeP = manualOnly ? progP[ch][q] >= 0 : v != tracked || refMove || c.explP[ch * NP + q];
                if (takeP) {
                    c.params[ch * NP + q] = (byte) v;
                    boolean wasMoveP = old != null && old.explP[ch * NP + q];
                    boolean autoP = !manualOnly && wasMoveP && v == tracked && !refMove;
                    c.explP[ch * NP + q] = v != tracked || refMove || manualOnly || autoP;
                    int ai = ch * (NP + 1) + 1 + q;
                    c.autoBlk[ai] = autoP || c.autoBlk[ai] && v == tracked && c.explP[ch * NP + q];
                    if (v != tracked) {
                        c.autoBlk[ai] = false;
                    }
                }
            }
        }
        if (attrPart > 0) {
            for (int ch : selection) {
                c.part[ch] = (byte) attrPart;
            }
        }
        // palette references: a value still equal to the palette it was recalled from keeps the reference
        for (int ch = 0; ch < CHANNELS; ch++) {
            for (int slot = 0; slot <= NP; slot++) {
                int ref = progRef[ch][slot];
                boolean ex = slot == 0 ? c.expl[ch] : c.explP[ch * NP + slot - 1];
                int val = slot == 0 ? c.levels[ch] : c.params[ch * NP + slot - 1];
                if (ex && ref >= 0 && refValue(ref, ch, slot, -999) == val && !(update && ufl == 0)) {
                    c.refs[ch * (NP + 1) + slot] = ref;
                } else if (ex && (slot == 0 ? prog[ch] >= 0 : progP[ch][slot - 1] >= 0)) {
                    c.refs[ch * (NP + 1) + slot] = -1;
                }
            }
        }
        cues.put(key, c);
        if (blockPending) {
            applyBlock(key, c);
        }
        if (iblockPending) {
            applyIBlock(key, c);
        }
        // trace: manual values go back into the cue they tracked from (every parameter, stopping at a block); Trace Trace goes
        // on back through the cues of the tracking range
        if (attrTrace > 0 && prev != null) {
            for (int ch = 0; ch < CHANNELS; ch++) {
                if (prog[ch] >= 0 && traceBack(c, key, ch, INT, prog[ch], attrTrace > 1)) {
                    c.expl[ch] = false;
                }
                for (int q = 0; q < NP; q++) {
                    if (progP[ch][q] >= 0 && traceBack(c, key, ch, q, progP[ch][q], attrTrace > 1)) {
                        c.explP[ch * NP + q] = false;
                    }
                }
            }
        }
        // Track pressed on Record Only: the values go through every later cue, blocks and moves too
        if (attrForce && manualOnly) {
            for (Cue lc : cues.tailMap(key, false).values()) {
                for (int ch = 0; ch < CHANNELS; ch++) {
                    if (prog[ch] >= 0 && lc.expl[ch]) {
                        lc.levels[ch] = (byte) prog[ch];
                        lc.autoBlk[ch * (NP + 1)] = false;
                    }
                    for (int q = 0; q < NP; q++) {
                        if (progP[ch][q] >= 0 && lc.explP[ch * NP + q]) {
                            lc.params[ch * NP + q] = (byte) progP[ch][q];
                            lc.autoBlk[ch * (NP + 1) + 1 + q] = false;
                        }
                    }
                }
            }
        }
        // cue only: the next cue keeps what it had before, so the change stops here
        if ((cueOnly || intOnly) && next != null) {
            Cue n = cues.get(next);
            for (int ch = 0; ch < CHANNELS; ch++) {
                if (!n.expl[ch] && trackedLevel(cues, key, ch) != beforeL[ch]) {
                    n.expl[ch] = true;
                    n.levels[ch] = (byte) beforeL[ch];
                }
                for (int q = 0; q < NP && cueOnly; q++) {
                    int k = ch * NP + q;
                    if (!n.explP[k] && trackedParam(cues, key, ch, q) != beforeP[ch][q]) {
                        n.explP[k] = true;
                        n.params[k] = (byte) beforeP[ch][q];
                    }
                }
            }
        }
        if ((!update || current == key) && autoPlayback) {
            current = key;
            masterReleasing = false;
            fades.clear();
            autoGoAt = -1;
            // the recorded cue is now active on the master: its moves belong to the master (LTP)
            long stamp = ++moveStamp;
            for (int ch = 0; ch < CHANNELS; ch++) {
                boolean mv = c.expl[ch];
                for (int q = 0; q < NP && !mv; q++) {
                    mv = c.explP[ch * NP + q];
                }
                if (mv) {
                    masterMoved[ch] = stamp;
                }
            }
            for (int ch = 0; ch < CHANNELS; ch++) {
                play[ch] = trackedLevel(cues, key, ch);
                for (int q = 0; q < NP; q++) {
                    playP[ch][q] = trackedParam(cues, key, ch, q);
                }
            }
        }
        if (update && ufl >= 1) {
            updatePalettes(ufl);
        }
        if (update && key != current) {
            // the manual values that went into a cue that is not active: they stay, shown magenta (Eos) until they change
            for (int ch = 0; ch < CHANNELS; ch++) {
                manUpdI[ch] = prog[ch] >= 0 ? prog[ch] + 1 : 0;
                for (int q = 0; q < NP; q++) {
                    manUpdP[ch * NP + q] = progP[ch][q] >= 0 ? progP[ch][q] + 1 : 0;
                }
            }
        }
        if (autoPlayback && !storeKeepManual && !(update && key != current)) { // Auto Playback off: manual levels stay, the cue is played by hand
            // updating a cue that is not the active one keeps the manual values (they are not yet in the stage)
            if (ufl == 1) {
                releaseRefValues();
            } else {
                releaseLevels();
                releaseParams(null);
            }
        }
        message = (update ? "Updated" : manualOnly ? "Recorded (only)" : "Recorded") + " Cue " + list + "/" + cueName(key)
                + (cueOnly ? " cue only" : " tracking") + " (" + c.up / 10F + (c.down != c.up ? "/" + c.down / 10F : "") + "s)";
    }

    /**
     * Trace: puts {@code value} of a channel's parameter (INT intensity) into the cue it tracks from, going back from cue
     * {@code key}: stops at a block (the cue then keeps the move), and with {@code all} (Trace Trace) goes on through the earlier
     * cues that hold the same old value, back to the start of the tracking range. True if the value went back.
     */
    private boolean traceBack(Cue cur, int key, int ch, int q, int value, boolean all) {
        Integer pk = cues.lowerKey(key);
        if (pk == null) {
            return false;
        }
        int old = q == INT ? trackedLevel(cues, pk, ch) : trackedParam(cues, pk, ch, q);
        boolean moved = false;
        for (var en = cues.lowerEntry(key); en != null; en = cues.lowerEntry(en.getKey())) {
            Cue sc = en.getValue();
            boolean has = q == INT ? sc.expl[ch] : sc.explP[ch * NP + q];
            if (!has) {
                continue;
            }
            if (sc.blockedCh[ch] || q == INT && sc.iblockCh[ch]) {
                break; // a block stops the change
            }
            int sv = q == INT ? sc.levels[ch] : sc.params[ch * NP + q];
            if (moved && sv != old) {
                break; // the start of the tracking range
            }
            if (q == INT) {
                sc.levels[ch] = (byte) value;
            } else {
                sc.params[ch * NP + q] = (byte) value;
            }
            sc.refs[ch * (NP + 1) + (q == INT ? 0 : 1 + q)] = -1;
            moved = true;
            if (!all) {
                break;
            }
        }
        return moved;
    }

    /** Autoblock Clean (Cue List Index): the autoblocks that now equal what tracks into their cue are taken out. */
    public void autoblockClean() {
        int n = 0;
        TreeMap<Integer, Cue> cs = viewCues();
        for (var en : cs.entrySet()) {
            Cue c = en.getValue();
            Integer pk = cs.lowerKey(en.getKey());
            for (int ch = 0; ch < CHANNELS; ch++) {
                if (c.autoBlk[ch * (NP + 1)] && c.expl[ch] && c.levels[ch] == (pk == null ? 0 : trackedLevel(cs, pk, ch))) {
                    c.expl[ch] = false;
                    c.autoBlk[ch * (NP + 1)] = false;
                    n++;
                }
                for (int q = 0; q < NP; q++) {
                    int ai = ch * (NP + 1) + 1 + q;
                    if (c.autoBlk[ai] && c.explP[ch * NP + q] && c.params[ch * NP + q] == (pk == null ? HOME[q] : trackedParam(cs, pk, ch, q))) {
                        c.explP[ch * NP + q] = false;
                        c.autoBlk[ai] = false;
                        n++;
                    }
                }
            }
        }
        message = "Autoblock Clean: " + n + " block" + (n == 1 ? "" : "s") + " removed";
    }

    /** Update Ref Only / All / Last Ref: the palettes and presets the manual values were recalled from take the new values. */
    private void updatePalettes(int mode) {
        int n = 0;
        for (int ch = 0; ch < CHANNELS; ch++) {
            for (int slot = 0; slot <= NP; slot++) {
                int ref = progRef[ch][slot];
                boolean manual = slot == 0 ? prog[ch] >= 0 : progP[ch][slot - 1] >= 0;
                if (ref < 0 || !manual || g3.updSkip.contains(refKind(ref))) {
                    continue; // (a target left out of the Update dialog is not updated)
                }
                int[] pv = palettes.get(PAL_KINDS[refKind(ref)]).get(refNum(ref));
                if (pv != null) {
                    int val = slot == 0 ? Math.round(base(ch)) : Math.round(paramOut(ch, slot - 1));
                    pv[ch * (NP + 1) + slot] = val;
                    n++;
                    // {All} follows the nesting: a preset's value that is a palette's goes into that palette too ({Last Ref} stops at the preset)
                    int nr = mode == 2 && refKind(ref) == 4 ? presetNest(refNum(ref), ch * (NP + 1) + slot) : -1;
                    if (nr >= 0 && refKind(nr) < 4) {
                        int[] np = palettes.get(PAL_KINDS[refKind(nr)]).get(refNum(nr));
                        if (np != null && np[ch * (NP + 1) + slot] >= 0) {
                            np[ch * (NP + 1) + slot] = val;
                            n++;
                        }
                    }
                }
            }
        }
        if (n > 0) {
            message = "Updated " + n + " reference" + (n == 1 ? "" : "s");
        }
    }

    /** Ref Only: only the values that came from a palette or preset are let go. */
    private void releaseRefValues() {
        for (int ch = 0; ch < CHANNELS; ch++) {
            if (progRef[ch][0] >= 0) {
                prog[ch] = -1;
            }
            for (int q = 0; q < NP; q++) {
                if (progRef[ch][1 + q] >= 0) {
                    progP[ch][q] = -1;
                }
            }
        }
    }

    /** The longest time: 99:59 in tenths of a second. */
    static final int MAX_TIME = 59990;

    private static int clampTime(int v) {
        return Math.max(0, Math.min(MAX_TIME, v));
    }

    private static int time(List<String> t, int i) {
        String raw = t.get(i);
        double n = number(t, i);
        if (!raw.contains(".") && raw.length() >= 3) {
            n = (int) n / 100 * 60 + (int) n % 100; // three or four digits are minutes and seconds: 1015 = 10:15
        }
        int v = (int) Math.round(n * 10);
        if (v < 0 || v > MAX_TIME) {
            throw new IllegalArgumentException("time 0 - 99:59");
        }
        return v;
    }

    private void cueCommand(List<String> t) {
        if (t.size() == 1 && t.get(0).equals("OUT")) {
            goToCue(new ArrayList<>(t));
            return;
        }
        if (t.size() == 2 && isNumber(t.get(0)) && t.get(1).equals("SLASH")) {
            // [Cue] l [/] [Enter]: selects cue list l. In Blind only the Blind target changes; the master keeps its list and cue.
            int l = (int) number(t, 0);
            TreeMap<Integer, Cue> lc = lists.computeIfAbsent(l, k -> new TreeMap<>());
            int first = lc.isEmpty() ? -1 : lc.firstKey();
            if (blind) {
                blindKind = "CUE";
                blindList = l == list ? -1 : l;
                blindKey = first;
                selCue = first;
                message = "Blind: " + blindTitle();
            } else {
                selCue = first;
                showList(l);
                message = "Cue list " + l + " selected";
            }
            return;
        }
        if (t.size() >= 3 && isNumber(t.get(0)) && t.get(1).equals("SLASH") && t.get(2).equals("EXECUTE")) {
            g3.listExecute((int) number(t, 0), t, 2); // [Cue] l [/] {Execute} ...: a cue list's triggers
            return;
        }
        CueSet cs = cueSet(t, 0, false);
        int i = cs.next(), rl = cs.list();
        int key = cs.keys().get(0);
        for (int k : cs.keys()) {
            if (!lists.get(rl).containsKey(k)) {
                throw new IllegalArgumentException("no cue " + rl + "/" + cueName(k));
            }
        }
        if (i < t.size()) {
            final int fi = i;
            inList(rl, () -> {
                // attributes of one cue, or of several (Cue 4 Thru 6 Time 2, Cue 4 + 6 Follow 3)
                for (int k : cs.keys()) {
                    Cue c = cues.get(k);
                    attributes(c, t.subList(fi, t.size()));
                    if (blockPending) {
                        applyBlock(k, c);
                    }
                    if (iblockPending) {
                        applyIBlock(k, c);
                    }
                }
                Cue c = cues.get(key);
                message = "Cue " + (cs.keys().size() > 1 ? cueListNames(cs.keys()) : list + "/" + cueName(key)) + ": " + c.up / 10F + "/" + c.down / 10F + "s"
                        + (c.delay > 0 ? " delay " + c.delay / 10F : "")
                        + (c.follow >= 0 ? " follow " + c.follow / 10F : "") + (c.hang >= 0 ? " hang " + c.hang / 10F : "") + (c.mark ? " M" : "");
            });
            return;
        }
        if (blind) {
            // Blind: only the Blind target changes (the list too); the master playback keeps its list and cue
            blindKind = "CUE";
            blindKey = key;
            blindList = rl == list ? -1 : rl;
            selCue = key;
            message = "Blind: Cue " + cueLabel(key);
            return;
        }
        // Eos: [Cue] n [Enter] selects the cue (gold outline in the PSD); [Go To Cue] plays it, [Load] makes it pending.
        // Selecting a cue of another list only changes what the PSD shows: the master keeps its list and cue.
        selCue = key;
        showList(rl);
        message = "Cue " + (rl == 1 ? "" : rl + "/") + cueName(key) + " selected";
    }

    /** Numbers of a delete target: n, n + m, n Thru m (a range takes the existing ones between). */
    private List<Integer> deleteKeys(List<String> t, int i, java.util.function.Function<Integer, Boolean> exists,
            java.util.function.Supplier<List<Integer>> all, boolean tkeys, String what) {
        List<Integer> r = new ArrayList<>();
        while (i < t.size()) {
            if (!isNumber(t.get(i))) {
                throw new IllegalArgumentException("expected a number");
            }
            int a = tkeys ? tnum(t, i) : (int) number(t, i);
            if (i + 2 < t.size() && t.get(i + 1).equals("THRU") && isNumber(t.get(i + 2))) {
                int b = tkeys ? tnum(t, i + 2) : (int) number(t, i + 2);
                int lo = Math.min(a, b), hi = Math.max(a, b);
                for (int k : all.get()) {
                    boolean in = tkeys ? TORDER.compare(k, lo) >= 0 && TORDER.compare(k, hi) <= 0 : k >= lo && k <= hi;
                    if (in && !r.contains(k)) {
                        r.add(k);
                    }
                }
                i += 3;
            } else {
                if (!exists.apply(a)) {
                    throw new IllegalArgumentException("no " + what + " " + (tkeys ? tname(a) : Integer.toString(a)));
                }
                if (!r.contains(a)) {
                    r.add(a);
                }
                i++;
            }
            if (i < t.size() && t.get(i).equals("PLUS")) {
                i++;
                if (i < t.size() && t.get(i).equals(t.get(0))) {
                    i++; // Delete Group 3 + Group 5
                }
            } else if (i < t.size()) {
                throw new IllegalArgumentException("unexpected " + label(t.get(i)));
            }
        }
        if (r.isEmpty()) {
            throw new IllegalArgumentException("no " + what + " in that range");
        }
        return r;
    }

    private static String names(List<Integer> ns, boolean tkeys) {
        StringBuilder sb = new StringBuilder();
        for (int n : ns) {
            sb.append(sb.isEmpty() ? "" : " + ").append(tkeys ? tname(n) : Integer.toString(n));
        }
        return sb.toString();
    }

    private void delete(List<String> t) {
        if (!confirmed && deleteConfirm) {
            // Eos: a delete waits for a second [Enter] (Setup > Record Defaults > Delete Confirm)
            confirmLine = new ArrayList<>(lastLine);
            message = "Delete " + commandLineOf(t) + "? [Enter] to confirm";
            return;
        }
        if (!t.isEmpty() && (t.get(0).equals("CHAN") || patchMode && isNumber(t.get(0)))) {
            deleteChannels(parseSelection(new ArrayList<>(t)));
            return;
        }
        if (!t.isEmpty() && palKind(t.get(0)) >= 0) {
            int k = palKind(t.get(0));
            TreeMap<Integer, int[]> map = palettes.get(PAL_KINDS[k]);
            List<Integer> ns = deleteKeys(t, 1, map::containsKey, () -> new ArrayList<>(map.keySet()), true, PAL_NAMES[k]);
            for (int n : ns) {
                if (palFlag(k, n, PAL_LOCKED)) {
                    throw new IllegalArgumentException(PAL_NAMES[k] + " " + tname(n) + " is locked");
                }
            }
            for (int n : ns) {
                map.remove(n);
                labels.remove(PAL_KINDS[k] + " " + n);
                if (PAL_KINDS[k].equals("PRESET")) {
                    presetFx.remove(n);
                    presetFxh.remove(n);
                }
            }
            message = "Deleted " + PAL_NAMES[k] + " " + names(ns, true);
            return;
        }
        if (!t.isEmpty() && t.get(0).equals("GROUP")) {
            List<Integer> ns = deleteKeys(t, 1, groups::containsKey, () -> new ArrayList<>(groups.keySet()), true, "group");
            for (int g : ns) {
                groups.remove(g);
                groupSubs.remove(g);
                labels.remove("GROUP " + g);
                labels.remove("GROUPICON " + g);
            }
            message = "Deleted Group " + names(ns, true);
            return;
        }
        if (!t.isEmpty() && t.get(0).equals("SUB")) {
            List<Integer> ns = deleteKeys(t, 1, n -> n >= 1 && n <= SUBS, () -> {
                List<Integer> l = new ArrayList<>();
                for (int i = 1; i <= SUBS; i++) {
                    l.add(i);
                }
                return l;
            }, false, "sub");
            for (int n : ns) {
                // contents and parameters, label, bump timing, effects and properties
                int s = n - 1;
                Arrays.fill(subContent[s], (byte) 0);
                subRows[s] = null;
                labels.remove("SUB " + n);
                subUp[s] = subDwell[s] = subDown[s] = 0;
                subFx.get(s).clear();
                subFxh[s].clear();
                subBumpMode[s] = 0;
                subInhibit[s] = false;
                subFxMode[s] = 0;
                subMacro[s] = 0;
                g3.subTrig.remove(s);
                subPrio[s] = 0;
                subLtp[s] = false;
                subExcl[s] = false;
                subNoRec[s] = false;
                subNoGM[s] = false;
                subFxOn[s] = false;
            }
            message = "Deleted Sub " + names(ns, false);
            return;
        }
        if (!t.isEmpty() && t.get(0).equals("MACRO")) {
            List<Integer> ns = deleteKeys(t, 1, macros::containsKey, () -> new ArrayList<>(macros.keySet()), false, "macro");
            for (int n : ns) {
                macros.remove(n);
                labels.remove("MACRO " + n);
            }
            message = "Deleted Macro " + names(ns, false);
            return;
        }
        if (!t.isEmpty() && t.get(0).equals("EFFECT")) {
            List<Integer> ns = deleteKeys(t, 1, fx.effects::containsKey, () -> new ArrayList<>(fx.effects.keySet()), false, "effect");
            for (int n : ns) {
                fx.stop(n, null);
                fx.effects.remove(n);
                if (Effects.isBuiltin(n)) {
                    fx.builtin(n); // a built-in comes back
                }
            }
            message = "Deleted Effect " + names(ns, false);
            return;
        }
        if (!t.isEmpty() && t.get(0).equals("CURVE")) {
            List<Integer> ns = deleteKeys(t, 1, curves::containsKey, () -> new ArrayList<>(curves.keySet()), false, "curve");
            for (int n : ns) {
                curves.remove(n);
                labels.remove("CURVE " + n);
                for (int ch = 0; ch < CHANNELS; ch++) {
                    curve[ch] = curve[ch] == 1000 + n ? 0 : curve[ch];
                }
                for (TreeMap<Integer, Cue> l : lists.values()) {
                    l.values().forEach(c -> c.curve = c.curve == 1000 + n ? -1 : c.curve);
                }
                if (curveEdit == n) {
                    curveEdit = -1;
                }
            }
            message = "Deleted Curve " + names(ns, false);
            return;
        }
        if (!t.isEmpty() && t.get(0).equals("SNAPSHOT")) {
            List<Integer> ns = deleteKeys(t, 1, snapshots::containsKey, () -> new ArrayList<>(snapshots.keySet()), false, "snapshot");
            for (int n : ns) {
                snapshots.remove(n);
                labels.remove("SNAPSHOT " + n);
            }
            message = "Deleted Snapshot " + names(ns, false);
            return;
        }
        expect(t, 0, "CUE");
        CueSet cs = cueSet(t, 1, true);
        if (cs.next() < t.size()) {
            throw new IllegalArgumentException("unexpected " + label(t.get(cs.next())));
        }
        final TreeMap<Integer, Cue> target = lists.get(cs.list());
        for (int key : cs.keys()) {
            target.remove(key);
            if (cs.list() == list && current == key) {
                current = -1;
            }
        }
        message = "Deleted Cue " + cueListNames(cs.keys());
    }

    // ---- saving ----

    /** @param full false leaves out the cues and submaster contents (live updates during a fade) */
    public void save(CompoundTag tag, boolean full) {
        byte[] p = new byte[CHANNELS];
        for (int i = 0; i < CHANNELS; i++) {
            p[i] = (byte) prog[i];
        }
        tag.putByteArray("prog", p);
        tag.putInt("np", NP);
        tag.putInt("cueFmt", 2);
        tag.putIntArray("patch", patch);
        tag.putBoolean("patchAbs", true);
        tag.putIntArray("type", type);
        CompoundTag tid = new CompoundTag();
        for (int c = 0; c < CHANNELS; c++) {
            if (type[c] != 0) {
                tid.putString(Integer.toString(c), fixture(c).id());
            } else if (lostType.containsKey(c)) {
                tid.putString(Integer.toString(c), lostType.get(c)); // a type the library lacks right now stays in the show
            }
        }
        tag.put("typeId", tid); // shows name the fixture type, the index above is only read when there is no id
        tag.putInt("encPage", encPage);
        tag.putInt("mlStart", mlStart);
        tag.putInt("mlFold", mlFold);
        tag.putBoolean("mlAllNps", mlAllNps);
        byte[] pp = new byte[CHANNELS * NP];
        byte[] pl2 = new byte[CHANNELS * NP];
        for (int i = 0; i < CHANNELS * NP; i++) {
            pp[i] = (byte) progP[i / NP][i % NP];
            pl2[i] = (byte) Math.round(playP[i / NP][i % NP]);
        }
        tag.putByteArray("progP", pp);
        tag.putByteArray("playP", pl2);
        int[] pl = new int[CHANNELS];
        for (int i = 0; i < CHANNELS; i++) {
            pl[i] = Math.round(play[i] * 10);
        }
        tag.putIntArray("play", pl);
        tag.putIntArray("subLevel", subLevel);
        byte[] bump = new byte[SUBS];
        for (int i = 0; i < SUBS; i++) {
            bump[i] = (byte) (subBump[i] ? 1 : 0);
        }
        tag.putByteArray("subBump", bump);
        tag.putInt("master", master);
        tag.putInt("masterB", masterB);
        tag.putByteArray("subInhibit", bits(subInhibit));
        tag.putIntArray("subFxMode", subFxMode);
        tag.putIntArray("subMacro", subMacro);
        tag.putIntArray("subPrio", subPrio);
        tag.putByteArray("subLtp", bits(subLtp));
        tag.putByteArray("subExcl", bits(subExcl));
        tag.putByteArray("subNoRec", bits(subNoRec));
        tag.putByteArray("subNoGM", bits(subNoGM));
        tag.putInt("universe", universe);
        tag.putBoolean("patchMode", patchMode);
        tag.putInt("groupEdit", groupEdit);
        tag.putBoolean("tableView", tableView);
        tag.putIntArray("cueSel", new int[] {pendingKey, selCue});
        putSparse(tag, "progTime", progTime, -1);
        tag.putByteArray("progAssert", bits(progAssert));
        tag.putByteArray("progMark", bits(progMark));
        putSparse(tag, "progPath", progPath, 0);
        CompoundTag pbs = new CompoundTag();
        for (int sl : pbSlots) {
            CompoundTag pt = new CompoundTag();
            fpb[sl].save(pt);
            pbs.put(Integer.toString(sl), pt);
        }
        tag.put("faderPlaybacks", pbs);
        CompoundTag bgs = new CompoundTag();
        bgpb.forEach((l, b) -> {
            CompoundTag bt = new CompoundTag();
            b.save(bt);
            bgs.put(Integer.toString(l), bt);
        });
        tag.put("bgPlaybacks", bgs);
        tag.putIntArray("fType", fType);
        tag.putIntArray("faderMap", faderMap);
        int[] spa = new int[subPal.size() * 2];
        int spi = 0;
        for (var en : subPal.entrySet()) {
            spa[spi++] = en.getKey();
            spa[spi++] = en.getValue();
        }
        tag.putIntArray("subPal", spa);
        CompoundTag tr = new CompoundTag();
        tempRefs.forEach((l, refs) -> tr.putIntArray(Integer.toString(l), refs.stream().mapToInt(Integer::intValue).toArray()));
        tag.put("tempRefs", tr);
        tag.putIntArray("fBtnA", fBtnA);
        tag.putIntArray("fBtnB", fBtnB);
        tag.putLong("moveStamp", moveStamp);
        tag.putLongArray("masterMoved", masterMoved);
        tag.putInt("liveCfg2", liveBits());
        tag.putInt("liveDefault", liveDefault);
        tag.putIntArray("tabMenu", new int[] {menuMon, menuTab, menuSub ? 1 : 0, replaceTab});
        tag.putIntArray("typePick", new int[] {pickMon, pickCh, pickPart, pickFirst});
        byte[] nb = new byte[CHANNELS];
        for (int ch = 0; ch < CHANNELS; ch++) {
            nb[ch] = (byte) (nulled[ch] ? 1 : 0);
        }
        tag.putByteArray("nulled", nb);
        tag.putIntArray("capP", capP);
        tag.putIntArray("nullP", nullP);
        tag.putIntArray("parkP", parkP);
        int[] pv = new int[CHANNELS * NP];
        for (int ch = 0; ch < CHANNELS; ch++) {
            System.arraycopy(parkPV[ch], 0, pv, ch * NP, NP);
        }
        tag.putIntArray("parkPV", pv);
        tag.putInt("undoCount", undoPending ? undoCount : 0);
        tag.putIntArray("playSrc", new int[] {playList, playKey});
        tag.putBoolean("groupMode", groupMode);
        tag.putBoolean("groupNumeric", groupNumeric);
        tag.putInt("current", current);
        tag.putInt("list", list);
        tag.putBoolean("cueOnlyMode", !trackMode);
        tag.putString("cmd", String.join(" ", tokens));
        tag.putString("msg", message);
        tag.putIntArray("sel", selection);
        displays.save(tag);
        tag.putBoolean("blind", blind);
        tag.putInt("blindKey", blindKey);
        tag.putString("blindKind", blindKind);
        tag.putInt("aboutCh", aboutCh);
        tag.putString("aboutTarget", aboutTarget);
        tag.putInt("hiRemDim", highlightRemDim);
        tag.putInt("hiPreset", hiPreset);
        tag.putInt("loPreset", loPreset);
        tag.putInt("remDimPreset", remDimPreset);
        tag.putInt("hiRemPreset", hiRemPreset);
        tag.putIntArray("setupTimes", new int[] {cueTime, backTime, goToTime, sneakTime});
        tag.putIntArray("setup2", new int[] {downTime, focusTime, colorTime, beamTime, markTime, preheatTime, autoMark ? 1 : 0, levelKey,
            plusPct, minusPct, remDimLevel, highlightLevel, lowlightLevel, recordConfirm ? 1 : 0, deleteConfirm ? 1 : 0});
        tag.putIntArray("preheat", preheat);
        tag.putInt("updateMode", updateMode);
        tag.putIntArray("recDef", new int[] {autoPlayback ? 1 : 0, recFxInPresets ? 1 : 0, breakNested ? 1 : 0, updateLastRef ? 1 : 0, intCueOnly ? 1 : 0});
        g3.save(tag);
        g4.save(tag);
        g5.save(tag);
        g5b.save(tag);
        tag.putInt("recFilter", recFilter);
        tag.putBoolean("emgEarliest", emergencyEarliest);
        tag.putInt("psdFormat", psdFormat);
        tag.putInt("psdFaderPage", psdFaderPage);
        tag.putBoolean("psdCountdown", psdCountdown);
        tag.putString("histRedo", String.join("\n", histRedo));
        tag.putIntArray("aboutUi", new int[] {aboutSection, aboutSize, aboutLink ? 1 : 0, encFine ? 1 : 0, outSel, outSelHash, outFollow ? 1 : 0});
        tag.putBoolean("preserveBlind", preserveBlind);
        tag.putBoolean("blindNextTarget", blindNextTarget);
        tag.putBoolean("popNavLock", popNavLock);
        tag.putInt("popupMagic", popupMagic);
        CompoundTag cp = new CompoundTag();
        chParts.forEach((ch, ps) -> ps.forEach((pn, v) -> cp.putIntArray(ch + "." + pn, v)));
        tag.put("chParts", cp);
        CompoundTag cpi = new CompoundTag();
        chParts.forEach((ch, ps) -> ps.forEach((pn, v) -> cpi.putString(ch + "." + pn, LIBRARY.get(Math.max(0, Math.min(LIBRARY.size() - 1, v[0]))).id())));
        tag.put("chPartIds", cpi);
        tag.putInt("collapsedCats", collapsedCats);
        tag.putBoolean("sumIntensity", sumIntensity);
        tag.putIntArray("macroEdit", new int[] {macroEdit, macroCursor});
        CompoundTag sfx = new CompoundTag();
        for (int s = 0; s < SUBS; s++) {
            if (!subFx.get(s).isEmpty()) {
                ListTag lt = new ListTag();
                for (int[] r : subFx.get(s)) {
                    lt.add(new net.minecraft.nbt.IntArrayTag(r));
                }
                sfx.put(Integer.toString(s), lt);
            }
        }
        tag.put("subFx", sfx);
        CompoundTag pfx = new CompoundTag();
        presetFx.forEach((n, runs) -> {
            ListTag lt = new ListTag();
            for (int[] r : runs) {
                lt.add(new net.minecraft.nbt.IntArrayTag(r));
            }
            pfx.put(Integer.toString(n), lt);
        });
        tag.put("presetFx", pfx);
        CompoundTag sfh = new CompoundTag();
        for (int s = 0; s < SUBS; s++) {
            if (!subFxh[s].isEmpty()) {
                sfh.put(Integer.toString(s), subFxh[s].toTag());
            }
        }
        tag.put("subFxh", sfh);
        CompoundTag pfh = new CompoundTag();
        presetFxh.forEach((n, h) -> pfh.put(Integer.toString(n), h.toTag()));
        tag.put("presetFxh", pfh);
        tag.putIntArray("fxDelayMan", fxDelayMan.entrySet().stream().flatMapToInt(en -> java.util.stream.IntStream.of(en.getKey(), en.getValue())).toArray());
        CompoundTag lp = new CompoundTag();
        listProps.forEach((l, f) -> lp.putInt(Integer.toString(l), f));
        tag.put("listProps", lp);
        CompoundTag lcf = new CompoundTag();
        listCfg.forEach((l, c) -> lcf.putIntArray(Integer.toString(l), c));
        tag.put("listCfg", lcf);
        CompoundTag pts = new CompoundTag();
        partitions.forEach((pn, c) -> pts.putIntArray(Integer.toString(pn), c));
        tag.put("partitions", pts);
        CompoundTag lps = new CompoundTag();
        listPart.forEach((ln, pn) -> lps.putInt(Integer.toString(ln), pn));
        tag.put("listPart", lps);
        tag.putBoolean("xyzFormat", xyzFormat);
        tag.putIntArray("gelUi", new int[] {gelWin ? 1 : 0, gelLib, mlVirtEnc ? 1 : 0});
        tag.putString("gelFind", gelFind);
        tag.putBoolean("patchByAddr", patchByAddress);
        tag.putInt("msPick", msPick);
        tag.putIntArray("subUp", subUp);
        tag.putIntArray("subDwell", subDwell);
        tag.putIntArray("subDown", subDown);
        tag.putIntArray("edits", new int[] {editCount, savedEditCount});
        tag.putBoolean("dataLatched", dataLatched);
        tag.putBoolean("format", format);
        tag.putInt("flexiEos", flexi);
        tag.putIntArray("viewChans", viewChans);
        tag.putIntArray("picker", new int[] {cpLib, cpSort, cpGamut, cpBright, cpCone ? 1 : 0, cpSpace, cpMatch});
        tag.putIntArray("parked", parked);
        tag.putIntArray("parkScale", parkScale);
        int[] pkA = new int[parkedAddr.size() * 2];
        int pkI = 0;
        for (var en : parkedAddr.entrySet()) {
            pkA[pkI++] = en.getKey();
            pkA[pkI++] = en.getValue();
        }
        tag.putIntArray("parkedAddr", pkA);
        tag.putIntArray("curve", curve);
        putSparse(tag, "proportion", proportion, 100);
        putSparse(tag, "defPath", defPath, 0);
        tag.putByteArray("gmExempt", bits(gmExempt));
        tag.putByteArray("invertPan", bits(invertPan));
        tag.putByteArray("invertTilt", bits(invertTilt));
        tag.putByteArray("swapPT", bits(swapPT));
        tag.putByteArray("ldFlags", bits(ldFlags));
        tag.putIntArray("userCurve", userCurve);
        CompoundTag cvs = new CompoundTag();
        curves.forEach((n, cv) -> {
            CompoundTag c = new CompoundTag();
            c.putIntArray("pts", cv.pts);
            c.putBoolean("stepped", cv.stepped);
            cvs.put(Integer.toString(n), c);
        });
        tag.put("curves", cvs);
        tag.putIntArray("pathVia", pathVia);
        CompoundTag up = new CompoundTag();
        userPaths.forEach((n, v) -> up.putIntArray(Integer.toString(n), v));
        tag.put("userPaths", up);
        tag.putIntArray("sheetCell", sheetCell);
        CompoundTag pf = new CompoundTag();
        palFlags.forEach(pf::putInt);
        tag.put("palFlags", pf);
        CompoundTag ms = new CompoundTag();
        msObj.forEach((c, o) -> ms.putString(Integer.toString(c), o));
        tag.put("magicSheet", ms);
        tag.putInt("msCur", msCur);
        CompoundTag cds = new CompoundTag();
        customDs.forEach((n, c) -> cds.putString(Integer.toString(n), c));
        tag.put("customDs", cds);
        tag.put("msStyle", styleTag(msStyle));
        CompoundTag shs = new CompoundTag();
        msSheets.forEach((n, sh) -> {
            CompoundTag c = new CompoundTag();
            c.putIntArray("cell", sh.cell);
            CompoundTag o = new CompoundTag();
            sh.obj.forEach((k, v) -> o.putString(Integer.toString(k), v));
            c.put("obj", o);
            c.put("style", styleTag(sh.style));
            shs.put(Integer.toString(n), c);
        });
        tag.put("msSheets", shs);
        tag.putIntArray("pixCell", pixCell);
        tag.putIntArray("subBumpMode", subBumpMode);
        CompoundTag sp = new CompoundTag();
        for (int s = 0; s < SUBS; s++) {
            putSparse(sp, Integer.toString(s), spRead(s), null);
        }
        tag.put("subParams", sp);
        tag.putIntArray("dsBanks", dsBanks);
        tag.putIntArray("dsPage", dsPage);
        tag.putInt("dsChoose", dsChoose);
        tag.putBoolean("ciaEnc", ciaEnc);
        tag.putInt("ciaScroll", ciaScroll);
        tag.putIntArray("fxEdit", new int[] {fxEdit, fxStep}); // the open effect editor reaches the screens
        CompoundTag rt = new CompoundTag();
        rtc.forEach((k, v) -> rt.putInt(Integer.toString(k), v));
        tag.put("rtc", rt);
        tag.putByteArray("captured", bits(captured));
        tag.putInt("softPage", softPage);
        tag.putString("labelTarget", labelTarget);
        tag.putString("labelBuf", labelBuf);
        CompoundTag lb = new CompoundTag();
        labels.forEach(lb::putString);
        tag.put("labels", lb);
        tag.putInt("learning", learning);
        CompoundTag mc = new CompoundTag();
        macros.forEach((n, l) -> mc.putString(Integer.toString(n), String.join(" ", l)));
        tag.put("macros", mc);
        CompoundTag sn = new CompoundTag();
        snapshots.forEach((n, c) -> sn.put(Integer.toString(n), c));
        tag.put("snapshots", sn);
        fx.save(tag);
        tracking.save(tag);
        tag.putString("history", String.join("\n", history));
        tag.putBoolean("highlight", highlight);
        fades.save(tag, "fades");
        tag.putIntArray("masters", new int[] {rate, grandMaster, blackout ? 1 : 0, wheelPos});
        tag.putInt("faderMode", faderMode);
        tag.putIntArray("chanFader", chanFader);
        byte[] fl = new byte[CHANNELS];
        for (int i = 0; i < CHANNELS; i++) {
            fl[i] = (byte) (chanFlash[i] ? 1 : 0);
        }
        tag.putByteArray("chanFlash", fl);
        tag.putIntArray("faderPhys", faderPhys);
        if (!full) {
            return;
        }
        CompoundTag ls = new CompoundTag();
        for (Map.Entry<Integer, TreeMap<Integer, Cue>> l : lists.entrySet()) {
            ListTag cl = new ListTag();
            for (Map.Entry<Integer, Cue> e : l.getValue().entrySet()) {
                Cue q = e.getValue();
                CompoundTag c = new CompoundTag();
                c.putInt("n", e.getKey());
                c.putIntArray("times", new int[] {q.up, q.down, q.delay, q.follow, q.hang, q.mark ? 1 : 0});
                c.putByteArray("levels", q.levels);
                putSparse(c, "params", q.params, homeParams());
                c.putByteArray("expl", bits(q.expl));
                c.putByteArray("explP", bits(q.explP));
                c.putByteArray("autoBlk", bits(q.autoBlk));
                c.putIntArray("more", new int[] {q.asserted ? 1 : 0, q.ftime, q.ctime, q.btime, q.path});
                if (!q.chPath.isEmpty()) {
                    int[] cpa = new int[q.chPath.size() * 2];
                    int ci2 = 0;
                    for (var cpe : q.chPath.entrySet()) {
                        cpa[ci2++] = cpe.getKey();
                        cpa[ci2++] = cpe.getValue();
                    }
                    c.putIntArray("chPath", cpa);
                }
                c.putIntArray("eosAttr", new int[] {q.rate, q.curve, q.linkList, q.linkKey, q.loop, q.ddelay, q.allFade ? 1 : 0, q.blocked ? 1 : 0});
                c.putByteArray("blockedCh", bits(q.blockedCh));
                c.putBoolean("iblock", q.iblock);
                c.putByteArray("iblockCh", bits(q.iblockCh));
                c.putIntArray("eosAttr2", new int[] {q.fdelay, q.cdelay, q.bdelay, q.execMacro});
                g5b.saveCue(c, q);
                c.putIntArray("eosAttr3", new int[] {q.manualTime ? 1 : 0, q.timeDis ? 1 : 0, q.sceneEnd ? 1 : 0, q.execList, q.execCue, q.execSnap});
                if (!q.xtrig.isEmpty()) {
                    c.putIntArray("xtrig", q.xtrig.stream().flatMapToInt(x -> java.util.stream.IntStream.of(x)).toArray());
                }
                if (q.goAfterLoop) {
                    c.putBoolean("goAfterLoop", true);
                }
                c.putString("note", q.note);
                c.putBoolean("preheat", q.preheat);
                putSparse(c, "chTime", q.chTime, -1);
                putSparse(c, "chDelay", q.chDelay, -1);
                c.putByteArray("assertCh", bits(q.assertCh));
                c.putByteArray("markCh", bits(q.markCh));
                if (q.autoMarkOff) {
                    c.putBoolean("amOff", true);
                }
                if (q.markPri != 0) {
                    c.putInt("mPri", q.markPri);
                }
                if (q.markBroken) {
                    c.putBoolean("mBroken", true);
                }
                putSparse(c, "markCue", q.markCue, -1);
                putSparse(c, "markMask", q.markMask, 0);
                c.putString("scene", q.scene);
                if (q.alert >= 0) {
                    c.putInt("alert", q.alert);
                }
                ListTag fxl = new ListTag();
                for (int[] r : q.fxRuns) {
                    fxl.add(new net.minecraft.nbt.IntArrayTag(r));
                }
                c.put("fxRuns", fxl);
                if (!q.fxh.isEmpty()) {
                    c.put("fxh", q.fxh.toTag());
                }
                if (!q.stopFx.isEmpty()) {
                    c.putIntArray("stopFx", q.stopFx.stream().mapToInt(Integer::intValue).toArray());
                }
                if (q.stopAllFx) {
                    c.putBoolean("stopAllFx", true);
                }
                if (Gap5.hasStops(q)) {
                    c.putByteArray("stopCh", bits(q.stopCh));
                }
                c.putString("label", q.label);
                c.putByteArray("part", q.part);
                int[] pa = new int[q.parts.size() * 4];
                int pi = 0;
                for (var pe : q.parts.entrySet()) {
                    pa[pi++] = pe.getKey();
                    pa[pi++] = pe.getValue()[0];
                    pa[pi++] = pe.getValue()[1];
                    pa[pi++] = pe.getValue()[2];
                }
                c.putIntArray("parts", pa);
                putSparse(c, "refs", q.refs, -1);
                cl.add(c);
            }
            ls.put(Integer.toString(l.getKey()), cl);
        }
        tag.put("lists", ls);
        ListTag subs = new ListTag();
        for (int s = 0; s < SUBS; s++) {
            CompoundTag c = new CompoundTag();
            c.putByteArray("levels", subContent[s]);
            subs.add(c);
        }
        tag.put("subs", subs);
        CompoundTag gr = new CompoundTag();
        groups.forEach((k, v) -> gr.putIntArray(Integer.toString(k), v));
        tag.put("groups", gr);
        CompoundTag gsb = new CompoundTag();
        groupSubs.forEach((k, v) -> gsb.putIntArray(Integer.toString(k), v));
        tag.put("groupSubs", gsb);
        CompoundTag pals = new CompoundTag();
        palettes.forEach((k, m) -> {
            CompoundTag c = new CompoundTag();
            m.forEach((n, v) -> putSparse(c, Integer.toString(n), v, -1));
            pals.put(k, c);
        });
        tag.put("palettes", pals);
        CompoundTag pn = new CompoundTag();
        presetNest.forEach((n, a) -> putSparse(pn, Integer.toString(n), a, -1));
        tag.put("presetNest", pn);
    }

    /** Saved shows count cues in tenths (cueFmt absent); now they count in thousandths: every cue number and cue reference
     * (links, the current / pending / selected / blind cue, the cue a fader playback stands at) is multiplied by 100. */
    static void migrateCueKeys(CompoundTag tag) {
        for (String k : new String[] {"current", "blindKey"}) {
            if (tag.contains(k) && tag.getInt(k) > 0) {
                tag.putInt(k, tag.getInt(k) * 100);
            }
        }
        int[] cs = tag.getIntArray("cueSel").clone();
        for (int i = 0; i < cs.length; i++) {
            cs[i] = cs[i] > 0 ? cs[i] * 100 : cs[i];
        }
        tag.putIntArray("cueSel", cs);
        int[] ps = tag.getIntArray("playSrc").clone();
        if (ps.length == 2 && ps[1] > 0) {
            ps[1] *= 100;
            tag.putIntArray("playSrc", ps);
        }
        CompoundTag rt = tag.getCompound("rtc"), rt2 = new CompoundTag();
        for (String k : rt.getAllKeys()) {
            rt2.putInt(Integer.toString(Integer.parseInt(k) * 100), rt.getInt(k));
        }
        tag.put("rtc", rt2);
        CompoundTag pbs = tag.getCompound("faderPlaybacks");
        for (String k : pbs.getAllKeys()) {
            CompoundTag pt = pbs.getCompound(k);
            int[] st = pt.getIntArray("state").clone();
            for (int i = 0; i < st.length; i++) {
                st[i] = st[i] > 0 ? st[i] * 100 : st[i];
            }
            pt.putIntArray("state", st);
        }
        CompoundTag ls = tag.getCompound("lists");
        for (String ln : ls.getAllKeys()) {
            for (Tag e : ls.getList(ln, Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) e;
                c.putInt("n", c.getInt("n") * 100);
                int[] ea = c.getIntArray("eosAttr").clone();
                if (ea.length == 8 && ea[3] > 0) {
                    ea[3] *= 100;
                    c.putIntArray("eosAttr", ea);
                }
            }
        }
        if (tag.contains("cues", Tag.TAG_LIST)) {
            for (Tag e : tag.getList("cues", Tag.TAG_COMPOUND)) {
                ((CompoundTag) e).putInt("n", ((CompoundTag) e).getInt("n") * 100);
            }
        }
    }

    public void load(CompoundTag tag) {
        if (tag.contains("prog") && !tag.contains("cueFmt")) {
            tag = tag.copy();
            migrateCueKeys(tag);
        }
        if (tag.contains("prog") && tag.getInt("np") != NP) {
            tag = tag.copy();
            migrate(tag, tag.contains("np") ? tag.getInt("np") : OLD_NP);
        }
        byte[] p = tag.getByteArray("prog");
        for (int i = 0; i < CHANNELS && i < p.length; i++) {
            prog[i] = p[i];
        }
        copy(tag.getIntArray("patch"), patch);
        copy(tag.getIntArray("type"), type);
        missingTypes.clear();
        lostType.clear();
        CompoundTag tid = tag.getCompound("typeId");
        for (String k : tid.getAllKeys()) {
            int c = Integer.parseInt(k);
            if (c >= 0 && c < CHANNELS) {
                type[c] = resolveType(tid.getString(k), type[c]);
                if (type[c] == 0 && !tid.getString(k).isEmpty() && indexOfId(tid.getString(k)) < 0) {
                    lostType.put(c, tid.getString(k));
                }
            }
        }
        encPage = tag.getInt("encPage");
        mlStart = tag.getInt("mlStart");
        mlFold = tag.getInt("mlFold");
        mlAllNps = tag.getBoolean("mlAllNps");
        byte[] pp = tag.getByteArray("progP"), pl2 = tag.getByteArray("playP");
        if (pp.length == pl2.length && pp.length % NP == 0 && pp.length <= CHANNELS * NP) {
            // shows saved before 1.4.0 hold 120 channels
            for (int i = 0; i < pp.length; i++) {
                progP[i / NP][i % NP] = pp[i];
                playP[i / NP][i % NP] = pl2[i];
            }
        }
        int[] pl = tag.getIntArray("play");
        for (int i = 0; i < CHANNELS && i < pl.length; i++) {
            play[i] = pl[i] / 10F;
        }
        copy(tag.getIntArray("subLevel"), subLevel);
        byte[] bump = tag.getByteArray("subBump");
        for (int i = 0; i < SUBS && i < bump.length; i++) {
            subBump[i] = bump[i] != 0;
        }
        master = tag.contains("master") ? tag.getInt("master") : 100;
        masterB = tag.contains("masterB") ? tag.getInt("masterB") : 100;
        unbits(tag.getByteArray("subInhibit"), subInhibit);
        copy(tag.getIntArray("subFxMode"), subFxMode);
        copy(tag.getIntArray("subMacro"), subMacro);
        copy(tag.getIntArray("subPrio"), subPrio);
        unbits(tag.getByteArray("subLtp"), subLtp);
        unbits(tag.getByteArray("subExcl"), subExcl);
        unbits(tag.getByteArray("subNoRec"), subNoRec);
        unbits(tag.getByteArray("subNoGM"), subNoGM);
        universe = tag.getInt("universe");
        patchMode = tag.getBoolean("patchMode");
        groupEdit = tag.contains("groupEdit") ? tag.getInt("groupEdit") : -1;
        groupNumeric = tag.getBoolean("groupNumeric");
        tableView = tag.getBoolean("tableView");
        int[] cs = tag.getIntArray("cueSel");
        pendingKey = cs.length == 2 ? cs[0] : -1;
        selCue = cs.length == 2 ? cs[1] : -1;
        Arrays.fill(progTime, -1);
        getSparse(tag, "progTime", progTime, -1);
        unbits(tag.getByteArray("progAssert"), progAssert);
        unbits(tag.getByteArray("progMark"), progMark);
        Arrays.fill(progPath, 0);
        getSparse(tag, "progPath", progPath, 0);
        moveStamp = tag.getLong("moveStamp");
        long[] mm = tag.getLongArray("masterMoved");
        Arrays.fill(masterMoved, 0);
        System.arraycopy(mm, 0, masterMoved, 0, Math.min(mm.length, CHANNELS));
        pendingPb = tag.getCompound("faderPlaybacks");
        pendingBg = tag.getCompound("bgPlaybacks");
        Arrays.fill(fType, 0);
        for (int i = 0; i < FADER_SLOTS; i++) {
            faderMap[i] = i;
        }
        copy(tag.getIntArray("faderMap"), faderMap);
        tempRefs.clear();
        CompoundTag trl = tag.getCompound("tempRefs");
        for (String k : trl.getAllKeys()) {
            List<Integer> refs = new ArrayList<>();
            for (int r : trl.getIntArray(k)) {
                refs.add(r);
            }
            tempRefs.put(Integer.parseInt(k), refs);
        }
        subPal.clear();
        int[] lpa = tag.getIntArray("subPal");
        for (int i = 0; i + 1 < lpa.length; i += 2) {
            subPal.put(lpa[i], lpa[i + 1]);
        }
        Arrays.fill(fBtnA, 0);
        Arrays.fill(fBtnB, 1);
        copy(tag.getIntArray("fType"), fType);
        copy(tag.getIntArray("fBtnA"), fBtnA);
        copy(tag.getIntArray("fBtnB"), fBtnB);
        setLiveBits(tag.contains("liveCfg2") ? tag.getInt("liveCfg2") : LIVE_EOS_DEFAULT);
        liveDefault = tag.contains("liveDefault") ? tag.getInt("liveDefault") : -1;
        int[] mn = tag.getIntArray("tabMenu");
        menuMon = mn.length == 4 ? mn[0] : -1;
        menuTab = mn.length == 4 ? mn[1] : 0;
        menuSub = mn.length == 4 && mn[2] != 0;
        replaceTab = mn.length == 4 ? mn[3] : -1;
        int[] tp = tag.getIntArray("typePick");
        pickMon = tp.length == 4 ? tp[0] : -1;
        pickCh = tp.length == 4 ? Math.max(0, Math.min(CHANNELS - 1, tp[1])) : 0;
        pickPart = tp.length == 4 ? tp[2] : 0;
        pickFirst = tp.length == 4 ? Math.max(0, tp[3]) : 0;
        byte[] nb = tag.getByteArray("nulled");
        for (int ch = 0; ch < CHANNELS; ch++) {
            nulled[ch] = ch < nb.length && nb[ch] != 0;
        }
        int[] lcap = tag.getIntArray("capP"), lnul = tag.getIntArray("nullP"), lpar = tag.getIntArray("parkP"), lpv = tag.getIntArray("parkPV");
        for (int ch = 0; ch < CHANNELS; ch++) {
            capP[ch] = ch < lcap.length ? lcap[ch] : 0;
            nullP[ch] = ch < lnul.length ? lnul[ch] : 0;
            parkP[ch] = ch < lpar.length ? lpar[ch] : 0;
            for (int q = 0; q < NP; q++) {
                parkPV[ch][q] = ch * NP + q < lpv.length ? lpv[ch * NP + q] : 0;
            }
        }
        undoCount = tag.getInt("undoCount");
        undoPending = undoCount > 0;
        int[] ps = tag.getIntArray("playSrc");
        playList = ps.length == 2 ? ps[0] : current >= 0 ? list : -1;
        playKey = ps.length == 2 ? ps[1] : current;
        groupMode = tag.getBoolean("groupMode");
        current = tag.contains("current") ? tag.getInt("current") : -1;
        trackMode = !tag.getBoolean("cueOnlyMode");
        tokens.clear();
        String cmd = tag.getString("cmd");
        if (!cmd.isEmpty()) {
            tokens.addAll(List.of(cmd.split(" ")));
        }
        message = tag.getString("msg");
        selection = tag.getIntArray("sel");
        displays.load(tag);
        blind = tag.getBoolean("blind");
        blindKey = tag.contains("blindKey") ? tag.getInt("blindKey") : -1;
        blindKind = tag.contains("blindKind") ? tag.getString("blindKind") : "CUE";
        aboutCh = tag.contains("aboutCh") ? tag.getInt("aboutCh") : -1;
        aboutTarget = tag.getString("aboutTarget");
        for (List<int[]> l : subFx) {
            l.clear();
        }
        CompoundTag sfx = tag.getCompound("subFx");
        for (String k : sfx.getAllKeys()) {
            for (Tag x : sfx.getList(k, Tag.TAG_INT_ARRAY)) {
                subFx.get(Integer.parseInt(k)).add(((net.minecraft.nbt.IntArrayTag) x).getAsIntArray());
            }
        }
        presetFx.clear();
        CompoundTag pfx = tag.getCompound("presetFx");
        for (String k : pfx.getAllKeys()) {
            List<int[]> runs = new ArrayList<>();
            for (Tag x : pfx.getList(k, Tag.TAG_INT_ARRAY)) {
                runs.add(((net.minecraft.nbt.IntArrayTag) x).getAsIntArray());
            }
            presetFx.put(Integer.parseInt(k), runs);
        }
        for (FxHold h : subFxh) {
            h.clear();
        }
        CompoundTag sfhl = tag.getCompound("subFxh");
        for (String k : sfhl.getAllKeys()) {
            subFxh[Integer.parseInt(k)].copyFrom(FxHold.fromTag(sfhl.getCompound(k)));
        }
        presetFxh.clear();
        CompoundTag pfhl = tag.getCompound("presetFxh");
        for (String k : pfhl.getAllKeys()) {
            presetFxh.put(Integer.parseInt(k), FxHold.fromTag(pfhl.getCompound(k)));
        }
        fxDelayMan.clear();
        int[] fdm = tag.getIntArray("fxDelayMan");
        for (int i = 0; i + 1 < fdm.length; i += 2) {
            fxDelayMan.put(fdm[i], fdm[i + 1]);
        }
        listProps.clear();
        CompoundTag lp = tag.getCompound("listProps");
        for (String k : lp.getAllKeys()) {
            listProps.put(Integer.parseInt(k), lp.getInt(k));
        }
        listCfg.clear();
        CompoundTag lcf = tag.getCompound("listCfg");
        for (String k : lcf.getAllKeys()) {
            int[] c = lcf.getIntArray(k);
            if (c.length == LC_DEFAULT.length) {
                listCfg.put(Integer.parseInt(k), c);
            }
        }
        partitions.clear();
        CompoundTag pts = tag.getCompound("partitions");
        for (String k : pts.getAllKeys()) {
            partitions.put(Integer.parseInt(k), pts.getIntArray(k));
        }
        listPart.clear();
        CompoundTag lps = tag.getCompound("listPart");
        for (String k : lps.getAllKeys()) {
            listPart.put(Integer.parseInt(k), lps.getInt(k));
        }
        xyzFormat = tag.getBoolean("xyzFormat");
        int[] gu = tag.getIntArray("gelUi");
        gelWin = gu.length == 3 && gu[0] != 0;
        gelLib = gu.length == 3 ? gu[1] : 0;
        mlVirtEnc = gu.length == 3 && gu[2] != 0;
        gelFind = tag.getString("gelFind");
        int[] me = tag.getIntArray("macroEdit");
        macroEdit = me.length == 2 ? me[0] : -1;
        macroCursor = me.length == 2 ? me[1] : 0;
        collapsedCats = tag.getInt("collapsedCats");
        sumIntensity = tag.getBoolean("sumIntensity");
        chParts.clear();
        CompoundTag cp = tag.getCompound("chParts");
        for (String k : cp.getAllKeys()) {
            String[] kp = k.split("\\.");
            chParts.computeIfAbsent(Integer.parseInt(kp[0]), x -> new TreeMap<>()).put(Integer.parseInt(kp[1]), cp.getIntArray(k));
        }
        CompoundTag cpi = tag.getCompound("chPartIds");
        for (String k : cpi.getAllKeys()) {
            String[] kp = k.split("\\.");
            var pm = chParts.get(Integer.parseInt(kp[0]));
            int[] v = pm == null ? null : pm.get(Integer.parseInt(kp[1]));
            if (v != null && v.length > 0) {
                v[0] = resolveType(cpi.getString(k), v[0]);
            }
        }
        if (!missingTypes.isEmpty()) {
            message = "Fixture type not in the library, patched as Dimmer: " + String.join(", ", missingTypes);
            org.slf4j.LoggerFactory.getLogger("StageDesk").warn("Show uses fixture types that are not loaded: {}", missingTypes);
        }
        Arrays.fill(preheat, 0);
        copy(tag.getIntArray("preheat"), preheat);
        updateMode = Math.floorMod(tag.getInt("updateMode"), UPDATE_MODES.length);
        int[] rd = tag.getIntArray("recDef");
        autoPlayback = rd.length != 5 || rd[0] != 0;
        recFxInPresets = rd.length != 5 || rd[1] != 0; // a show from before the setting keeps recording effects into presets
        breakNested = rd.length != 5 || rd[2] != 0;
        updateLastRef = rd.length != 5 || rd[3] != 0;
        intCueOnly = rd.length == 5 && rd[4] != 0;
        recFilter = tag.getInt("recFilter");
        emergencyEarliest = tag.getBoolean("emgEarliest");
        psdFormat = Math.max(0, Math.min(PSD_FORMATS.length - 1, tag.getInt("psdFormat")));
        psdFaderPage = Math.max(0, Math.min(3, tag.getInt("psdFaderPage")));
        psdCountdown = tag.getBoolean("psdCountdown");
        histRedo.clear();
        if (!tag.getString("histRedo").isEmpty()) {
            histRedo.addAll(List.of(tag.getString("histRedo").split("\n")));
        }
        int[] au = tag.getIntArray("aboutUi");
        if (au.length == 7) {
            aboutSection = Math.max(0, Math.min(ABOUT_SECTIONS.length - 1, au[0]));
            aboutSize = Math.max(0, Math.min(2, au[1]));
            aboutLink = au[2] != 0;
            encFine = au[3] != 0;
            outSel = au[4];
            outSelHash = au[5];
            outFollow = au[6] != 0;
        }
        preserveBlind = tag.getBoolean("preserveBlind");
        blindNextTarget = tag.getBoolean("blindNextTarget");
        popNavLock = !tag.contains("popNavLock") || tag.getBoolean("popNavLock");
        displays.navLock = popNavLock;
        popupMagic = tag.getInt("popupMagic");
        g3.load(tag);
        g3.loaded();
        g4.load(tag);
        g5.load(tag);
        g5b.load(tag);
        int[] st = tag.getIntArray("setupTimes");
        if (st.length == 4) {
            cueTime = st[0];
            backTime = st[1];
            goToTime = st[2];
            sneakTime = st[3];
        }
        int[] s2 = tag.getIntArray("setup2");
        if (s2.length == 15) {
            downTime = s2[0];
            focusTime = s2[1];
            colorTime = s2[2];
            beamTime = s2[3];
            markTime = s2[4];
            preheatTime = s2[5];
            autoMark = s2[6] != 0;
            levelKey = s2[7];
            plusPct = s2[8];
            minusPct = s2[9];
            remDimLevel = s2[10];
            highlightLevel = s2[11];
            lowlightLevel = s2[12];
            recordConfirm = s2[13] != 0;
            deleteConfirm = s2[14] != 0;
        }
        highlightRemDim = tag.contains("hiRemDim") ? tag.getInt("hiRemDim") : -1;
        hiPreset = tag.getInt("hiPreset");
        loPreset = tag.getInt("loPreset");
        remDimPreset = tag.getInt("remDimPreset");
        hiRemPreset = tag.getInt("hiRemPreset");
        patchByAddress = tag.getBoolean("patchByAddr");
        msPick = tag.contains("msPick") ? tag.getInt("msPick") : -1;
        for (String[] k : new String[][] {{"subUp"}, {"subDwell"}, {"subDown"}}) {
            int[] a = tag.getIntArray(k[0]);
            int[] dst = k[0].equals("subUp") ? subUp : k[0].equals("subDwell") ? subDwell : subDown;
            System.arraycopy(a, 0, dst, 0, Math.min(a.length, SUBS));
        }
        int[] ed = tag.getIntArray("edits");
        if (ed.length == 2) {
            editCount = ed[0];
            savedEditCount = ed[1];
        }
        dataLatched = tag.getBoolean("dataLatched");
        format = tag.getBoolean("format");
        // shows saved before the Eos order kept "flexi" in the old order: All, Patched, Selected, Active, Manual, Show, In Use, View
        flexi = tag.contains("flexiEos") ? Math.floorMod(tag.getInt("flexiEos"), FLEXI.length)
                : new int[] {0, 1, 6, 4, 2, 3, 5, 7}[Math.floorMod(tag.getInt("flexi"), FLEXI.length)];
        viewChans = Arrays.stream(tag.getIntArray("viewChans")).filter(c -> c >= 0 && c < CHANNELS).toArray();
        int[] pk = tag.getIntArray("picker");
        if (pk.length >= 5) {
            cpSpace = pk.length >= 7 ? pk[5] : 0;
            cpMatch = pk.length >= 7 ? pk[6] : 0;
            cpLib = pk[0];
            cpSort = pk[1];
            cpGamut = pk[2];
            cpBright = pk[3];
            cpCone = pk[4] != 0;
        }
        copy(tag.getIntArray("curve"), curve);
        Arrays.fill(proportion, 100);
        getSparse(tag, "proportion", proportion, 100);
        Arrays.fill(defPath, 0);
        getSparse(tag, "defPath", defPath, 0);
        unbits(tag.getByteArray("gmExempt"), gmExempt);
        unbits(tag.getByteArray("invertPan"), invertPan);
        unbits(tag.getByteArray("invertTilt"), invertTilt);
        unbits(tag.getByteArray("swapPT"), swapPT);
        unbits(tag.getByteArray("ldFlags"), ldFlags);
        viewList = -1;
        copy(tag.getIntArray("userCurve"), userCurve);
        curves.clear();
        CompoundTag lcv = tag.getCompound("curves");
        for (String k : lcv.getAllKeys()) {
            Curve cv = new Curve();
            int[] cpts = lcv.getCompound(k).getIntArray("pts");
            cv.pts = cpts.length >= 2 ? cpts : cv.pts;
            cv.stepped = lcv.getCompound(k).getBoolean("stepped");
            curves.put(Integer.parseInt(k), cv);
        }
        copy(tag.getIntArray("pathVia"), pathVia);
        userPaths.clear();
        CompoundTag upt = tag.getCompound("userPaths");
        for (String n : upt.getAllKeys()) {
            userPaths.put(Integer.parseInt(n), upt.getIntArray(n));
        }
        copy(tag.getIntArray("sheetCell"), sheetCell);
        palFlags.clear();
        CompoundTag pf = tag.getCompound("palFlags");
        for (String k : pf.getAllKeys()) {
            palFlags.put(k, pf.getInt(k));
        }
        msObj.clear();
        CompoundTag ms = tag.getCompound("magicSheet");
        for (String k : ms.getAllKeys()) {
            msObj.put(Integer.parseInt(k), ms.getString(k));
        }
        msCur = tag.contains("msCur") ? tag.getInt("msCur") : 1;
        customDs.clear();
        CompoundTag cdl = tag.getCompound("customDs");
        for (String k : cdl.getAllKeys()) {
            customDs.put(Integer.parseInt(k), cdl.getString(k));
        }
        msStyle.clear();
        readStyle(tag.getCompound("msStyle"), msStyle);
        msSheets.clear();
        CompoundTag shl = tag.getCompound("msSheets");
        for (String k : shl.getAllKeys()) {
            CompoundTag c = shl.getCompound(k);
            MSheet sh = new MSheet();
            copy(c.getIntArray("cell"), sh.cell);
            CompoundTag o = c.getCompound("obj");
            for (String ok : o.getAllKeys()) {
                sh.obj.put(Integer.parseInt(ok), o.getString(ok));
            }
            readStyle(c.getCompound("style"), sh.style);
            msSheets.put(Integer.parseInt(k), sh);
        }
        copy(tag.getIntArray("pixCell"), pixCell);
        copy(tag.getIntArray("subBumpMode"), subBumpMode);
        CompoundTag sp = tag.getCompound("subParams");
        for (int s = 0; s < SUBS; s++) {
            subRows[s] = null;
            if (sp.contains(s + "S") || sp.contains(Integer.toString(s))) {
                getSparse(sp, Integer.toString(s), sp(s));
            }
        }
        if (tag.contains("dsBanks")) {
            copy(tag.getIntArray("dsBanks"), dsBanks);
        }
        dsChoose = tag.contains("dsChoose") ? tag.getInt("dsChoose") : -1;
        ciaEnc = tag.getBoolean("ciaEnc");
        ciaScroll = tag.getInt("ciaScroll");
        int[] fe = tag.getIntArray("fxEdit");
        if (fe.length == 2) {
            fxEdit = fe[0];
            fxStep = fe[1];
        }
        if (tag.contains("dsPage")) {
            copy(tag.getIntArray("dsPage"), dsPage);
        }
        rtc.clear();
        CompoundTag rt = tag.getCompound("rtc");
        for (String k : rt.getAllKeys()) {
            rtc.put(Integer.parseInt(k), rt.getInt(k));
        }
        unbits(tag.getByteArray("captured"), captured);
        softPage = tag.getInt("softPage") % DeskLayout.SOFT_PAGES.length; // page numbers beyond a mode's pages wrap in softkeys()
        labelTarget = tag.getString("labelTarget");
        labelBuf = tag.getString("labelBuf");
        labels.clear();
        CompoundTag lb = tag.getCompound("labels");
        for (String k : lb.getAllKeys()) {
            labels.put(k, lb.getString(k));
        }
        if (tag.contains("parked")) {
            copy(tag.getIntArray("parked"), parked);
        }
        Arrays.fill(parkScale, -1);
        if (tag.contains("parkScale")) {
            copy(tag.getIntArray("parkScale"), parkScale);
        }
        parkedAddr.clear();
        int[] pkA = tag.getIntArray("parkedAddr");
        for (int i = 0; i + 1 < pkA.length; i += 2) {
            parkedAddr.put(pkA[i], pkA[i + 1]);
        }
        if (!tag.getBoolean("patchAbs") && universe > 0) {
            // older shows: addresses 1-512 on the one output universe become absolute
            for (int i = 0; i < CHANNELS; i++) {
                patch[i] = patch[i] > 0 ? patch[i] + universe * 512 : 0;
            }
            chParts.values().forEach(pm -> pm.values().forEach(v -> v[1] = v[1] > 0 ? v[1] + universe * 512 : 0));
            var old = new java.util.TreeMap<>(parkedAddr);
            parkedAddr.clear();
            old.forEach((k, v) -> parkedAddr.put(k + universe * 512, v));
        }
        learning = tag.contains("learning") ? tag.getInt("learning") : -1;
        if (tag.contains("macros", Tag.TAG_COMPOUND)) {
            macros.clear();
            CompoundTag mc = tag.getCompound("macros");
            for (String n : mc.getAllKeys()) {
                macros.put(Integer.parseInt(n), mc.getString(n).isEmpty() ? new ArrayList<>() : new ArrayList<>(List.of(mc.getString(n).split(" "))));
            }
        }
        if (tag.contains("snapshots", Tag.TAG_COMPOUND)) {
            snapshots.clear();
            CompoundTag sn = tag.getCompound("snapshots");
            for (String n : sn.getAllKeys()) {
                snapshots.put(Integer.parseInt(n), sn.getCompound(n));
            }
        }
        fx.load(tag);
        tracking.load(tag);
        history.clear();
        if (!tag.getString("history").isEmpty()) {
            history.addAll(List.of(tag.getString("history").split("\n")));
        }
        faderMode = tag.contains("faderMode") ? tag.getInt("faderMode") : 3;
        copy(tag.getIntArray("chanFader"), chanFader);
        byte[] fl = tag.getByteArray("chanFlash");
        for (int i = 0; i < CHANNELS && i < fl.length; i++) {
            chanFlash[i] = fl[i] != 0;
        }
        int[] m = tag.getIntArray("masters");
        if (m.length == 4) {
            rate = m[0];
            grandMaster = m[1];
            blackout = m[2] != 0;
            wheelPos = m[3];
        }
        highlight = tag.getBoolean("highlight");
        if (tag.contains("palettes", Tag.TAG_COMPOUND)) {
            CompoundTag pals = tag.getCompound("palettes");
            for (String k : PAL_KINDS) {
                TreeMap<Integer, int[]> pm = palettes.get(k);
                pm.clear();
                CompoundTag c = pals.getCompound(k);
                for (String n : c.getAllKeys()) {
                    String key = n.endsWith("S") ? n.substring(0, n.length() - 1) : n;
                    int[] v = new int[CHANNELS * (NP + 1)];
                    getSparse(c, key, v, -1);
                    pm.put(Integer.parseInt(key), v);
                }
            }
        }
        presetNest.clear();
        if (tag.contains("presetNest", Tag.TAG_COMPOUND)) {
            CompoundTag pn = tag.getCompound("presetNest");
            for (String n : pn.getAllKeys()) {
                String key = n.endsWith("S") ? n.substring(0, n.length() - 1) : n;
                int[] v = new int[CHANNELS * (NP + 1)];
                getSparse(pn, key, v, -1);
                presetNest.put(Integer.parseInt(key), v);
            }
        }
        if (tag.contains("groups", Tag.TAG_COMPOUND)) {
            groups.clear();
            CompoundTag gr = tag.getCompound("groups");
            for (String k : gr.getAllKeys()) {
                groups.put(Integer.parseInt(k), gr.getIntArray(k));
            }
        }
        groupSubs.clear();
        CompoundTag gsl = tag.getCompound("groupSubs");
        for (String k : gsl.getAllKeys()) {
            groupSubs.put(Integer.parseInt(k), gsl.getIntArray(k));
        }
        int[] f = tag.getIntArray("fade");
        int[] ff = tag.getIntArray("fadeFrom"), ftt = tag.getIntArray("fadeTo");
        fades.load(tag, "fades");
        if (f.length == 3 && f[1] / 100F < f[0] && ff.length == ftt.length) {
            // shows saved with the single running fade: a fade still under way finishes at once
            for (int i = 0; i < CHANNELS && i < ftt.length; i++) {
                play[i] = ftt[i] / 10F;
            }
        }
        if (tag.contains("lists", Tag.TAG_COMPOUND) || tag.contains("cues", Tag.TAG_LIST)) {
            lists.clear();
            CompoundTag ls = tag.getCompound("lists");
            if (!tag.contains("lists", Tag.TAG_COMPOUND)) {
                ls.put("1", tag.getList("cues", Tag.TAG_COMPOUND)); // older shows: one list
            }
            for (String ln : ls.getAllKeys()) {
                TreeMap<Integer, Cue> l = new TreeMap<>();
                for (Tag e : ls.getList(ln, Tag.TAG_COMPOUND)) {
                    CompoundTag c = (CompoundTag) e;
                    Cue cue = new Cue();
                    int[] tm = c.getIntArray("times");
                    if (tm.length == 6) {
                        cue.up = tm[0];
                        cue.down = tm[1];
                        cue.delay = tm[2];
                        cue.follow = tm[3];
                        cue.hang = tm[4];
                        cue.mark = tm[5] != 0;
                    } else {
                        cue.up = cue.down = c.getInt("time");
                    }
                    byte[] lv = c.getByteArray("levels");
                    System.arraycopy(lv, 0, cue.levels, 0, Math.min(lv.length, CHANNELS));
                    getSparse(c, "params", cue.params);
                    if (c.contains("expl")) {
                        unbits(c.getByteArray("expl"), cue.expl);
                        unbits(c.getByteArray("explP"), cue.explP);
                    } else {
                        // older shows stored whole stages: every value is a move
                        Arrays.fill(cue.expl, true);
                        Arrays.fill(cue.explP, true);
                    }
                    int[] ea = c.getIntArray("eosAttr");
                    if (ea.length == 8) {
                        cue.rate = ea[0];
                        cue.curve = ea[1];
                        cue.linkList = ea[2];
                        cue.linkKey = ea[3];
                        cue.loop = ea[4];
                        cue.ddelay = ea[5];
                        cue.allFade = ea[6] != 0;
                        cue.blocked = ea[7] != 0;
                        unbits(c.getByteArray("blockedCh"), cue.blockedCh);
                    }
                    cue.iblock = c.getBoolean("iblock");
                    unbits(c.getByteArray("iblockCh"), cue.iblockCh);
                    cue.preheat = c.getBoolean("preheat");
                    int[] ea2 = c.getIntArray("eosAttr2");
                    if (ea2.length == 4) {
                        cue.fdelay = ea2[0];
                        cue.cdelay = ea2[1];
                        cue.bdelay = ea2[2];
                        cue.execMacro = ea2[3];
                        getSparse(c, "chTime", cue.chTime, -1);
                        getSparse(c, "chDelay", cue.chDelay, -1);
                        unbits(c.getByteArray("assertCh"), cue.assertCh);
                        unbits(c.getByteArray("markCh"), cue.markCh);
                        cue.autoMarkOff = c.getBoolean("amOff");
                        cue.markBroken = c.getBoolean("mBroken");
                        cue.markPri = c.getInt("mPri");
                        getSparse(c, "markCue", cue.markCue, -1);
                        getSparse(c, "markMask", cue.markMask, 0);
                        cue.scene = c.getString("scene");
                        cue.alert = c.contains("alert") ? c.getInt("alert") : -1;
                        for (net.minecraft.nbt.Tag ft : c.getList("fxRuns", Tag.TAG_INT_ARRAY)) {
                            cue.fxRuns.add(((net.minecraft.nbt.IntArrayTag) ft).getAsIntArray());
                        }
                        for (int sf : c.getIntArray("stopFx")) {
                            cue.stopFx.add(sf);
                        }
                        cue.stopAllFx = c.getBoolean("stopAllFx");
                        unbits(c.getByteArray("stopCh"), cue.stopCh);
                        if (c.contains("fxh")) {
                            cue.fxh.copyFrom(FxHold.fromTag(c.getCompound("fxh")));
                        }
                    }
                    unbits(c.getByteArray("autoBlk"), cue.autoBlk);
                    int[] ea3 = c.getIntArray("eosAttr3");
                    if (ea3.length == 6) {
                        cue.manualTime = ea3[0] != 0;
                        cue.timeDis = ea3[1] != 0;
                        cue.sceneEnd = ea3[2] != 0;
                        cue.execList = ea3[3];
                        cue.execCue = ea3[4];
                        cue.execSnap = ea3[5];
                    }
                    int[] xt = c.getIntArray("xtrig");
                    for (int xi = 0; xi + 2 < xt.length; xi += 3) {
                        cue.xtrig.add(new int[] {xt[xi], xt[xi + 1], xt[xi + 2]});
                    }
                    cue.goAfterLoop = c.getBoolean("goAfterLoop");
                    cue.note = c.getString("note");
                    int[] more = c.getIntArray("more");
                    if (more.length == 5) {
                        cue.asserted = more[0] != 0;
                        cue.ftime = more[1];
                        cue.ctime = more[2];
                        cue.btime = more[3];
                        cue.path = more[4];
                        int[] cpl = c.getIntArray("chPath");
                        for (int ci2 = 0; ci2 + 1 < cpl.length; ci2 += 2) {
                            cue.chPath.put(cpl[ci2], cpl[ci2 + 1]);
                        }
                    }
                    g5b.loadCue(c, cue);
                    cue.label = c.getString("label");
                    byte[] pb = c.getByteArray("part");
                    System.arraycopy(pb, 0, cue.part, 0, Math.min(pb.length, CHANNELS));
                    int[] pa = c.getIntArray("parts");
                    for (int pi = 0; pi + 3 < pa.length; pi += 4) {
                        cue.parts.put(pa[pi], new int[] {pa[pi + 1], pa[pi + 2], pa[pi + 3]});
                    }
                    getSparse(c, "refs", cue.refs, -1);
                    l.put(c.getInt("n"), cue);
                }
                lists.put(Integer.parseInt(ln), l);
            }
            if (lists.isEmpty()) {
                lists.put(1, new TreeMap<>());
            }
            int cur = current;
            list = lists.containsKey(tag.getInt("list")) ? tag.getInt("list") : lists.firstKey();
            cues = lists.get(list);
            current = cur;
        }
        if (tag.contains("subs", Tag.TAG_LIST)) {
            ListTag subs = tag.getList("subs", Tag.TAG_COMPOUND);
            for (int s = 0; s < SUBS && s < subs.size(); s++) {
                byte[] l = subs.getCompound(s).getByteArray("levels");
                Arrays.fill(subContent[s], (byte) 0);
                System.arraycopy(l, 0, subContent[s], 0, Math.min(l.length, CHANNELS));
            }
        }
        if (pendingPb != null) {
            // fader playbacks stand at their cues again (rebuilt once the cue lists are loaded)
            Arrays.fill(fpb, null);
            for (String k : pendingPb.getAllKeys()) {
                int sl = Integer.parseInt(k);
                if (sl >= 0 && sl < SUBS) {
                    fpb[sl] = Playback.load(this, pendingPb.getCompound(k));
                }
            }
            bgpb.clear();
            if (pendingBg != null) {
                for (String k : pendingBg.getAllKeys()) {
                    bgpb.put(Integer.parseInt(k), Playback.load(this, pendingBg.getCompound(k)));
                }
            }
            refreshPbSlots();
            pendingPb = null;
            pendingBg = null;
        }
        if (tag.contains("faderPhys")) {
            copy(tag.getIntArray("faderPhys"), faderPhys);
        } else if (tag.contains("chanFader")) {
            faderPhysFromLevels(); // an older show: the faders sit where their levels are, nothing is mismatched
        }
    }

    // ---- shows saved with fewer parameters per channel ----

    private static int restride(int i, int os, int ns) {
        return i / os * ns + i % os;
    }

    /** Byte array of [channel * os + q] (whole or as "S" pairs) to [channel * ns + q]; new parameters take {@code def}. */
    private static void restrideBytes(CompoundTag c, String key, int os, int ns, int[] def) {
        if (c.contains(key + "S")) {
            int[] pr = c.getIntArray(key + "S");
            for (int i = 0; i + 1 < pr.length; i += 2) {
                pr[i] = restride(pr[i], os, ns);
            }
            c.putIntArray(key + "S", pr);
        } else if (c.contains(key)) {
            byte[] o = c.getByteArray(key);
            byte[] n = new byte[o.length / os * ns];
            for (int i = 0; i < n.length; i++) {
                n[i] = (byte) (def == null ? -1 : def[i % ns]);
            }
            for (int i = 0; i < o.length / os * os; i++) {
                n[restride(i, os, ns)] = o[i];
            }
            c.putByteArray(key, n);
        }
    }

    /** Int array of [channel * (os + 1) + slot] (whole or "S" pairs), new slots -1. */
    private static void restrideInts(CompoundTag c, String key, int os, int ns) {
        if (c.contains(key + "S")) {
            int[] pr = c.getIntArray(key + "S");
            for (int i = 0; i + 1 < pr.length; i += 2) {
                pr[i] = restride(pr[i], os + 1, ns + 1);
            }
            c.putIntArray(key + "S", pr);
        } else if (c.contains(key)) {
            int[] o = c.getIntArray(key);
            int[] n = new int[o.length / (os + 1) * (ns + 1)];
            Arrays.fill(n, -1);
            for (int i = 0; i < o.length / (os + 1) * (os + 1); i++) {
                n[restride(i, os + 1, ns + 1)] = o[i];
            }
            c.putIntArray(key, n);
        }
    }

    private static void restrideBits(CompoundTag c, String key, int os, int ns) {
        if (c.contains(key)) {
            byte[] o = c.getByteArray(key);
            boolean[] b = new boolean[o.length * 8];
            unbits(o, b);
            boolean[] n = new boolean[CHANNELS * ns];
            for (int i = 0; i < Math.min(b.length, CHANNELS * os); i++) {
                n[restride(i, os, ns)] = b[i];
            }
            c.putByteArray(key, bits(n));
        }
    }

    /** Rewrites a show saved with {@code os} parameters per channel to the current layout. */
    public static void migrate(CompoundTag tag, int os) {
        int ns = NP;
        int[] none = new int[ns];
        Arrays.fill(none, -1);
        restrideBytes(tag, "progP", os, ns, none);
        restrideBytes(tag, "playP", os, ns, HOME);
        java.util.function.Consumer<CompoundTag> cue = c -> {
            restrideBytes(c, "params", os, ns, HOME);
            restrideBits(c, "explP", os, ns);
            restrideBits(c, "autoBlk", os + 1, ns + 1);
            restrideInts(c, "refs", os, ns);
        };
        CompoundTag ls = tag.getCompound("lists");
        for (String ln : ls.getAllKeys()) {
            for (Tag e : ls.getList(ln, Tag.TAG_COMPOUND)) {
                cue.accept((CompoundTag) e);
            }
        }
        for (Tag e : tag.getList("cues", Tag.TAG_COMPOUND)) {
            cue.accept((CompoundTag) e);
        }
        CompoundTag sp = tag.getCompound("subParams");
        for (String k : sp.getAllKeys()) {
            if (!k.endsWith("S")) {
                restrideBytes(sp, k, os, ns, none);
            } else if (!sp.contains(k.substring(0, k.length() - 1))) {
                restrideBytes(sp, k.substring(0, k.length() - 1), os, ns, none);
            }
        }
        CompoundTag pals = tag.getCompound("palettes");
        for (String kind : pals.getAllKeys()) {
            CompoundTag c = pals.getCompound(kind);
            for (String n : new java.util.ArrayList<>(c.getAllKeys())) {
                if (!n.endsWith("S")) {
                    restrideInts(c, n, os, ns);
                } else if (!c.contains(n.substring(0, n.length() - 1))) {
                    restrideInts(c, n.substring(0, n.length() - 1), os, ns);
                }
            }
        }
        tag.putInt("np", ns);
    }

    // ---- query and labels ----

    /** Query: selects the channels at Full, Out, in a cue, group, palette or effect. */
    private int[] queryWithin;

    /** [Query] conditions: clauses join with AND, {Or} starts a new alternative; {Isn't In} turns a clause round, {Can Be} asks
     * what a fixture can do, {Less Than} / {Greater Than} compare the intensity. The result can be stepped with [Next] / [Last]. */
    private void query(List<String> t) {
        if (t.isEmpty()) {
            throw new IllegalArgumentException("query what?");
        }
        boolean[] any = new boolean[CHANNELS];
        List<List<String>> alts = new ArrayList<>();
        alts.add(new ArrayList<>());
        for (String x : t) {
            if (x.equals("OR")) {
                alts.add(new ArrayList<>());
            } else {
                alts.get(alts.size() - 1).add(x);
            }
        }
        for (List<String> alt : alts) {
            boolean[] all = new boolean[CHANNELS];
            Arrays.fill(all, true);
            List<List<String>> clauses = new ArrayList<>();
            for (String x : alt) {
                if (!clauses.isEmpty() && (x.equals("ISIN") || x.equals("ISNTIN") || x.equals("CANBE") || x.equals("CANTBE") || x.equals("LESS") || x.equals("GREATER"))) {
                    clauses.add(new ArrayList<>(List.of(x)));
                } else if (clauses.isEmpty() || isCondition(x) && !clauses.get(clauses.size() - 1).get(clauses.get(clauses.size() - 1).size() - 1).equals("AT")
                        && !(clauses.get(clauses.size() - 1).size() == 1 && (clauses.get(clauses.size() - 1).get(0).equals("ISIN") || clauses.get(clauses.size() - 1).get(0).equals("ISNTIN")))) {
                    clauses.add(new ArrayList<>(List.of(x)));
                } else {
                    clauses.get(clauses.size() - 1).add(x);
                }
            }
            for (List<String> c : clauses) {
                boolean neg = c.get(0).equals("ISNTIN") || c.get(0).equals("CANTBE");
                if (c.get(0).equals("ISIN") || neg) {
                    c = new ArrayList<>(c.subList(1, c.size()));
                }
                boolean[] set = new boolean[CHANNELS];
                if (c.isEmpty()) {
                    throw new IllegalArgumentException("query what?");
                }
                if (c.get(0).equals("LESS") || c.get(0).equals("GREATER")) {
                    int lv = level(c.subList(1, c.size()));
                    for (int ch = 0; ch < CHANNELS; ch++) {
                        set[ch] = c.get(0).equals("LESS") ? Math.round(output(ch)) <= lv : Math.round(output(ch)) >= lv; // Eos: both include "equal to"
                    }
                } else if (c.get(0).equals("CANBE") || c.get(0).equals("CANTBE")) {
                    List<String> pc = new ArrayList<>(c.subList(1, c.size()));
                    int mk = paramMask(pc);
                    for (int ch = 0; ch < CHANNELS; ch++) {
                        boolean can = mk == 0 && patch[ch] > 0;
                        for (int q = -1; q < NP && mk != 0 && !can; q++) {
                            can = (mk & bitOf(q)) != 0 && hasParam(ch, q);
                        }
                        set[ch] = can;
                    }
                } else {
                    for (int ch : queryChans(c, true)) {
                        set[ch] = true;
                    }
                }
                for (int ch = 0; ch < CHANNELS; ch++) {
                    all[ch] &= neg ? !set[ch] : set[ch];
                }
            }
            for (int ch = 0; ch < CHANNELS; ch++) {
                any[ch] |= all[ch];
            }
        }
        List<Integer> l = new ArrayList<>();
        for (int ch = 0; ch < CHANNELS; ch++) {
            if (any[ch] && (queryWithin == null || contains(queryWithin, ch))) {
                l.add(ch);
            }
        }
        if (l.isEmpty()) {
            throw new IllegalArgumentException("Query: no channels match");
        }
        lastSelection = selection;
        rememberSelection(selection);
        selection = l.stream().mapToInt(Integer::intValue).toArray();
        walkList = selection.clone(); // [Next] / [Last] step through the result
        message = "Query: " + selection.length + " ch";
    }

    private static boolean isCondition(String x) {
        return java.util.Set.of("FULL", "OUT", "CUE", "GROUP", "SUB", "PARK", "CAPTURE", "MARK", "ASSERT", "EFFECT", "BLOCK", "PART", "AT", "UNPATCH",
                "MOVESONLY", "QTRACKM", "QUPMOVE", "QDOWNMOVE", "QLIVEMOVE", "QDARKMOVE", "QAUTOBLK", "TIME", "DELAY", "QMARKING", "QBROKEN", "QGEL",
                "QKEYWORDS", "TEXTK", "TYPE").contains(x) || palKind(x) >= 0;
    }

    /** The channels one simple condition selects (not narrowed by the line's own channel list when {@code raw}). */
    private int[] queryChans(List<String> t, boolean raw) {
        if (t.get(0).equals("AT")) {
            // [Query] [At] n: channels at that level
            int lv = level(t.subList(1, t.size()));
            t = List.of("ATLEVEL", Integer.toString(lv));
        }
        List<Integer> l = new ArrayList<>();
        String what = t.get(0);
        int n = t.size() > 1 && isNumber(t.get(1)) ? (what.equals("GROUP") || palKind(what) >= 0 ? tnum(t, 1) : (int) number(t, 1)) : -1;
        int pk = palKind(what);
        int[] g = what.equals("GROUP") ? groups.get(n) : null;
        int qsub = what.equals("SUB") ? subIndex(t, 1) : -1;
        Cue qc = null;
        if (what.equals("CUE")) {
            cueRef(t, 1);
            qc = lists.get(refList).get(refKey);
        }
        for (int ch = 0; ch < CHANNELS; ch++) {
            final int c = ch;
            boolean in = switch (what) {
                case "ATLEVEL" -> Math.round(output(ch)) == n;
                case "FULL" -> Math.round(output(ch)) >= 100;
                case "OUT" -> patch[ch] > 0 && Math.round(output(ch)) == 0;
                // Eos: {Unpatched} works only in Patch; channels that exist (have a type or data) but have no address
                case "UNPATCH" -> patchMode && patch[ch] == 0 && (type[ch] != 0 || prog[ch] >= 0 || chParts.containsKey(c));
                case "CUE" -> qc != null && qc.expl[ch];
                case "GROUP" -> g != null && contains(g, ch);
                case "SUB" -> subContent[qsub][ch] != 0 || java.util.stream.IntStream.range(0, NP).anyMatch(q -> sp(qsub)[c * NP + q] >= 0);
                case "PARK" -> parked[ch] >= 0 || parkScale[ch] >= 0 || parkP[ch] != 0;
                case "CAPTURE" -> anyCaptured(ch);
                case "MARK" -> progMark[ch];
                case "ASSERT" -> progAssert[ch];
                case "BLOCK" -> playCue() != null && playCue().autoBlk[c * (NP + 1)];
                case "PART" -> chParts.containsKey(c);
                case "MOVESONLY", "QTRACKM", "QUPMOVE", "QDOWNMOVE", "QLIVEMOVE", "QDARKMOVE", "QAUTOBLK", "TIME", "DELAY", "QMARKING", "QBROKEN" -> queryCue(what, ch);
                case "QGEL" -> gelFlag(ch);
                case "QKEYWORDS" -> anyText(ch, -1);
                case "TEXTK" -> anyText(ch, n);
                case "TYPE" -> n >= 0 ? type[ch] == n && patch[ch] > 0 : patch[ch] > 0;
                case "EFFECT" -> fx.running.stream().anyMatch(r -> r.effect() == c ? false : r.effect() == c) || fx.running.stream().anyMatch(r -> (n < 0 || r.effect() == n) && contains(r.chans(), c));
                default -> pk >= 0 && palettes.get(what).containsKey(n) && java.util.Arrays.stream(PAL_PARAMS[pk]).anyMatch(q -> palettes.get(what).get(n)[palSlot(c, q)] >= 0);
            };
            if (in) {
                l.add(ch);
            }
        }
        return l.stream().mapToInt(Integer::intValue).toArray();
    }

    /** The first address of a free run of {@code need} addresses (ignoring the channels being patched), -1 none. */
    private int nextFreeAddress(int need, int[] moving, int uni) {
        boolean[] used = new boolean[UNIVERSES * 512 + 1];
        for (int c = 0; c < CHANNELS; c++) {
            if (patch[c] > 0 && !contains(moving, c)) {
                for (int i = 0; i < fixtureOwn(c).slots().length && patch[c] + i < used.length; i++) {
                    used[patch[c] + i] = true;
                }
            }
        }
        for (int a = (uni - 1) * 512 + 1; a + need - 1 <= uni * 512; a++) {
            boolean ok = true;
            for (int i = 0; i < need && ok; i++) {
                ok = !used[a + i];
            }
            if (ok) {
                return a;
            }
        }
        return -1;
    }

    /** Patch by address ([Format] in Patch): one row per DMX address instead of per channel. */
    public boolean patchByAddress;

    /** The channel on a Patch display row (by channel: the row; by address: the channel patched there, -1 none). */
    public int patchRowChannel(int row) {
        if (!patchByAddress) {
            return row < CHANNELS ? row : -1;
        }
        return channelAt(universe * 512 + row + 1);
    }

    /** The channel whose footprint covers DMX address a (-1 none). */
    public int channelAt(int a) {
        int[] pa = partAt(a);
        if (pa != null) {
            return pa[0];
        }
        for (int c = 0; c < CHANNELS; c++) {
            if (patch[c] > 0 && a >= patch[c] && a < patch[c] + fixtureOwn(c).slots().length) {
                return c;
            }
        }
        return -1;
    }

    /** A channel's label (Eos: [n] [Label] in Patch), "" none. */
    public String chanLabel(int ch) {
        return labels.getOrDefault("CHAN " + (ch + 1), "");
    }

    /** G6: the symbols a group can carry on its Direct Select button and in the Group List. */
    public static final String[] GROUP_ICONS = {"", "*", "+", "#", "o", "^", "v", "<", ">", "=", "~", "x", "!"};

    public String groupIcon(int g) {
        String v = labels.getOrDefault("GROUPICON " + g, "");
        return v.isEmpty() ? "" : GROUP_ICONS[Math.max(0, Math.min(GROUP_ICONS.length - 1, parseIntOr(v)))];
    }

    /** {@code Group n Icon k Enter} (G6): k 1-12 is a symbol, 0 takes it off. */
    private boolean iconCommand(List<String> t) {
        int ii = t.indexOf("ICONK");
        if (ii < 0) {
            return false;
        }
        if (ii < 2 || !t.get(0).equals("GROUP") || ii + 2 > t.size()) {
            throw new IllegalArgumentException("Group n Icon 1-12");
        }
        int g = tnum(t.subList(0, ii), 1);
        int k = (int) number(List.of(String.join("", t.subList(ii + 1, t.size()))), 0);
        if (!groups.containsKey(g)) {
            throw new IllegalArgumentException("no group " + tname(g));
        }
        if (k < 0 || k >= GROUP_ICONS.length) {
            throw new IllegalArgumentException("Icon 0 - " + (GROUP_ICONS.length - 1));
        }
        if (k == 0) {
            labels.remove("GROUPICON " + g);
        } else {
            labels.put("GROUPICON " + g, Integer.toString(k));
        }
        message = "Group " + tname(g) + (k == 0 ? ": icon off" : ": icon " + GROUP_ICONS[k]);
        return true;
    }

    /** P19: a channel's text field 1-10 (Patch {Text n}), "" none. */
    public String chanText(int ch, int n) {
        return labels.getOrDefault("CHTEXT " + (ch + 1) + " " + n, "");
    }

    /** {@code [Chan] Text n Enter}: the label keyboard opens for the text field n (1-10) of one channel. */
    private boolean textCommand(List<String> t) {
        int ti = t.indexOf("TEXTK");
        if (ti < 0 || t.contains("QUERY")) {
            return false;
        }
        if (ti + 2 > t.size() || !t.subList(ti + 1, t.size()).stream().allMatch(DeskEngine::isNumber)) {
            throw new IllegalArgumentException("[Chan] Text 1-10");
        }
        int n = (int) number(List.of(String.join("", t.subList(ti + 1, t.size()))), 0);
        if (n < 1 || n > 10) {
            throw new IllegalArgumentException("Text 1 - 10");
        }
        int[] ch = ti == 0 ? selection : parseSelection(new ArrayList<>(t.subList(0, ti)));
        if (ch.length != 1) {
            throw new IllegalArgumentException("text of one channel");
        }
        labelTarget = "CHTEXT " + (ch[0] + 1) + " " + n;
        labelBuf = chanText(ch[0], n);
        message = "Text " + n + " of channel " + (ch[0] + 1) + ": type on the keyboard display, Enter to keep";
        return true;
    }

    /** Starts label entry for a cue, group or palette (the Label key at the end of the command). */
    private void startLabel(List<String> t) {
        if (g5.startRename(t)) {
            return;
        }
        if (!t.isEmpty() && (t.get(0).equals("CHAN") || isNumber(t.get(0)))) {
            // [n] [Label]: a channel label (shown in Patch and About)
            int[] ch = parseSelection(new ArrayList<>(t));
            if (ch.length != 1) {
                throw new IllegalArgumentException("label one channel");
            }
            labelTarget = "CHAN " + (ch[0] + 1);
            labelBuf = chanLabel(ch[0]);
            message = "Label: type on the keyboard display, Enter to keep";
            return;
        }
        if (t.size() == 3 && t.get(0).equals("CUE") && isNumber(t.get(1)) && t.get(2).equals("SLASH")) {
            // [Cue] n [/] [Label]: the cue list's label
            int n = (int) number(t, 1);
            if (!lists.containsKey(n)) {
                throw new IllegalArgumentException("no cue list " + n);
            }
            labelTarget = "LIST " + n;
            labelBuf = labels.getOrDefault(labelTarget, "");
        } else if (t.size() >= 2 && t.get(0).equals("CUE")) {
            cueRef(t, 1);
            Cue c = lists.get(refList).get(refKey);
            if (c == null) {
                throw new IllegalArgumentException("no cue");
            }
            labelTarget = "CUE " + refList + " " + refKey;
            labelBuf = c.label;
        } else if (t.size() == 2 && t.get(0).equals("EFFECT")) {
            int n = (int) number(t, 1);
            if (!fx.effects.containsKey(n)) {
                throw new IllegalArgumentException("no effect " + n);
            }
            labelTarget = "EFFECT " + n;
            labelBuf = fx.effects.get(n).label;
        } else if (t.size() == 2 && (t.get(0).equals("GROUP") || t.get(0).equals("SUB") || t.get(0).equals("MACRO") || t.get(0).equals("SNAPSHOT") || t.get(0).equals("MSHEET") || palKind(t.get(0)) >= 0)) {
            if (t.get(0).equals("MSHEET") && !msNumbers().contains((int) number(t, 1))) {
                throw new IllegalArgumentException("no Magic Sheet " + (int) number(t, 1));
            }
            if (t.get(0).equals("SUB") && ((int) number(t, 1) < 1 || (int) number(t, 1) > SUBS)) {
                throw new IllegalArgumentException("no sub " + (int) number(t, 1));
            }
            labelTarget = t.get(0) + " " + (t.get(0).equals("GROUP") || palKind(t.get(0)) >= 0 ? tnum(t, 1) : (int) number(t, 1));
            labelBuf = labels.getOrDefault(labelTarget, "");
        } else {
            throw new IllegalArgumentException("label a cue, sub, group or palette");
        }
        message = "Label: type on the keyboard display, Enter to keep";
    }

    /** [Cue] n [Note]: the label keyboard opens for the cue's note (the PSD Notes column). */
    private void startNote(List<String> t) {
        cueRef(t, 1);
        Cue c = lists.getOrDefault(refList, new TreeMap<>()).get(refKey);
        if (c == null) {
            throw new IllegalArgumentException("no cue");
        }
        labelTarget = "CUENOTE " + refList + " " + refKey;
        labelBuf = c.note;
        message = "Note: type on the keyboard display, Enter to keep";
    }

    /** Shift & Label: the note of the cue on the line, else of the selected cue. */
    private void noteKey() {
        try {
            if (tokens.size() >= 2 && tokens.get(0).equals("CUE")) {
                List<String> t = new ArrayList<>(tokens);
                tokens.clear();
                startNote(t);
            } else if (selCue >= 0 && viewCues().containsKey(selCue)) {
                labelTarget = "CUENOTE " + viewList() + " " + selCue;
                labelBuf = viewCues().get(selCue).note;
                message = "Note: type on the keyboard display, Enter to keep";
            } else {
                message = "Error: select a cue first";
            }
        } catch (IllegalArgumentException x) {
            message = "Error: " + x.getMessage();
        }
    }

    /** A key of the label keyboard: letters, digits, space, BKSP, ENTER (keep), ESC (cancel). */
    public void labelKey(String k) {
        switch (k) {
            case "ENTER" -> {
                String[] p = labelTarget.split(" ");
                if (p[0].equals("SHOWADV")) {
                    fileRequest = "ADV\t" + p[1] + "\t" + labelBuf;
                    labelTarget = "";
                    return;
                }
                if (labelTarget.equals("SHOWNAME")) {
                    // Save As: the typed name, then [Enter]
                    fileRequest = "SAVEAS\t" + labelBuf.trim();
                    labelTarget = "";
                    return;
                }
                if (p[0].equals("MSTEXT")) {
                    int cell = Integer.parseInt(p[1]);
                    if (labelBuf.isEmpty()) {
                        msObj.remove(cell);
                    } else {
                        msObj.put(cell, "TEXT " + labelBuf);
                    }
                    message = "Magic Sheet text: " + labelBuf;
                    labelTarget = "";
                    return;
                }
                if (p[0].equals("MSCMD")) {
                    int cell = Integer.parseInt(p[1]);
                    if (labelBuf.isBlank()) {
                        msObj.remove(cell);
                    } else {
                        msObj.put(cell, "CMD " + labelBuf.trim());
                    }
                    message = "Magic Sheet command: " + labelBuf;
                    labelTarget = "";
                    return;
                }
                if (p[0].equals("EFFECT") && fx.effects.containsKey(Integer.parseInt(p[1]))) {
                    fx.effects.get(Integer.parseInt(p[1])).label = labelBuf;
                    message = "Labelled Effect " + p[1] + ": " + labelBuf;
                    labelTarget = "";
                    return;
                }
                if (p[0].equals("CUENOTE")) {
                    Cue c = lists.getOrDefault(Integer.parseInt(p[1]), new TreeMap<>()).get(Integer.parseInt(p[2]));
                    if (c != null) {
                        c.note = labelBuf;
                    }
                    message = "Note on Cue " + p[1] + "/" + cueName(Integer.parseInt(p[2])) + ": " + labelBuf;
                    labelTarget = "";
                    return;
                }
                if (p[0].equals("CUE")) {
                    Cue c = lists.getOrDefault(Integer.parseInt(p[1]), new TreeMap<>()).get(Integer.parseInt(p[2]));
                    if (c != null) {
                        c.label = labelBuf;
                    }
                } else {
                    if (labelBuf.isEmpty()) {
                        labels.remove(labelTarget);
                    } else {
                        labels.put(labelTarget, labelBuf);
                    }
                }
                message = "Labelled " + labelTarget + ": " + labelBuf;
                labelTarget = "";
            }
            case "ESC", "CLR" -> {
                labelTarget = "";
                message = "Label cancelled";
            }
            case "BKSP" -> labelBuf = labelBuf.isEmpty() ? "" : labelBuf.substring(0, labelBuf.length() - 1);
            case "CAPS" -> labelCaps = !labelCaps;
            case "SHIFT", "SHIFT2" -> labelShift = !labelShift;
            case "TAB", "SYM" -> {
            }
            default -> {
                if (labelBuf.length() < (labelTarget.startsWith("CUENOTE") ? 80 : 24) && k.length() == 1) {
                    boolean upper = labelCaps ^ labelShift;
                    labelBuf += Character.isLowerCase(k.charAt(0)) && upper ? k.toUpperCase() : k;
                    labelShift = false;
                }
            }
        }
    }

    private static byte[] bits(boolean[] b) {
        byte[] o = new byte[(b.length + 7) / 8];
        for (int i = 0; i < b.length; i++) {
            if (b[i]) {
                o[i / 8] |= (byte) (1 << (i % 8));
            }
        }
        return o;
    }

    private static void unbits(byte[] o, boolean[] b) {
        for (int i = 0; i < b.length && i / 8 < o.length; i++) {
            b[i] = (o[i / 8] & (1 << (i % 8))) != 0;
        }
    }

    /**
     * Stores {@code v} as index/value pairs under {@code key + "S"} when few entries differ from the default
     * ({@code def} per index), else whole under {@code key}: a 512-channel show stays small on the wire.
     */
    private static void putSparse(CompoundTag c, String key, int[] v, int def) {
        int n = 0;
        for (int x : v) {
            n += x != def ? 1 : 0;
        }
        if (n * 2 >= v.length) {
            c.putIntArray(key, v);
            return;
        }
        int[] p = new int[n * 2];
        for (int i = 0, j = 0; i < v.length; i++) {
            if (v[i] != def) {
                p[j++] = i;
                p[j++] = v[i];
            }
        }
        c.putIntArray(key + "S", p);
    }

    /** Reads what {@link #putSparse(CompoundTag, String, int[], int)} wrote; a shorter whole array (an older show) fills the front. */
    private static void getSparse(CompoundTag c, String key, int[] v, int def) {
        Arrays.fill(v, def);
        if (c.contains(key + "S")) {
            int[] p = c.getIntArray(key + "S");
            for (int i = 0; i + 1 < p.length; i += 2) {
                if (p[i] >= 0 && p[i] < v.length) {
                    v[p[i]] = p[i + 1];
                }
            }
        } else {
            copy(c.getIntArray(key), v);
        }
    }

    /** Byte version; {@code def} gives the default per index (null: -1). */
    private static void putSparse(CompoundTag c, String key, byte[] v, byte[] def) {
        int n = 0;
        for (int i = 0; i < v.length; i++) {
            n += v[i] != (def == null ? -1 : def[i]) ? 1 : 0;
        }
        if (n * 4 >= v.length) {
            c.putByteArray(key, v);
            return;
        }
        int[] p = new int[n * 2];
        for (int i = 0, j = 0; i < v.length; i++) {
            if (v[i] != (def == null ? -1 : def[i])) {
                p[j++] = i;
                p[j++] = v[i];
            }
        }
        c.putIntArray(key + "S", p);
    }

    /** Reads a byte array written by putSparse, keeping the current contents as the defaults. */
    private static void getSparse(CompoundTag c, String key, byte[] v) {
        if (c.contains(key + "S")) {
            int[] p = c.getIntArray(key + "S");
            for (int i = 0; i + 1 < p.length; i += 2) {
                if (p[i] >= 0 && p[i] < v.length) {
                    v[p[i]] = (byte) p[i + 1];
                }
            }
        } else {
            byte[] b = c.getByteArray(key);
            System.arraycopy(b, 0, v, 0, Math.min(b.length, v.length));
        }
    }

    private static void copy(int[] from, int[] to) {
        System.arraycopy(from, 0, to, 0, Math.min(from.length, to.length));
    }

    // ======================= Eos gap batch 2 =======================

    private static int[] fillArr(int n, int v) {
        int[] a = new int[n];
        Arrays.fill(a, v);
        return a;
    }

    private static int[][] fillArr2(int n, int m, int v) {
        int[][] a = new int[n][];
        for (int i = 0; i < n; i++) {
            a[i] = fillArr(m, v);
        }
        return a;
    }

    /** Record Filters (Eos p.591): the parameters that Record, Record Only and Update may store, as bitOf masks (0: none set, so all
     * parameters record). {@link #filterMode} is the {Filter} key held: the category and parameter keys then set filters. */
    public int recFilter;
    public boolean filterMode;
    /** Setup > Record Defaults > Emergency Mark: Latest (false, a broken mark) or Earliest (true, a mark flag on the earliest cue). */
    public boolean emergencyEarliest;
    /** [Off], [Release] or {Man Override} pressed, waiting for a fader's Load button ("" none). */
    public String loadMod = "";
    /** Staging Mode (Eos p.534): manual changes go to a buffer shown in orange until [Copy To] [Enter] commits them. */
    public boolean staging;
    public static final int STG_NONE = -2;
    private final int[] stgI = fillArr(CHANNELS, STG_NONE);
    private final int[][] stgP = fillArr2(CHANNELS, NP, STG_NONE);
    private final int[][] stgRef = fillArr2(CHANNELS, NP + 1, STG_NONE);
    private boolean inStage;
    /** Manual mark instructions waiting for the next record: the parameters ({@code bitOf}, 0 all), where to mark to (-1 the
     * nearest mark flag, a cue key, MK_EARLIEST, MK_EARLIEST_M) and Emergency Mark. */
    private final int[] progMarkMask = new int[CHANNELS];
    private final int[] progMarkTo = fillArr(CHANNELS, -1);
    private final boolean[] progMarkEmg = new boolean[CHANNELS];
    private static final int MK_EARLIEST = -2, MK_EARLIEST_M = -3;

    private int filterBits(String k) {
        return switch (k) {
            case "CATINT", "IP" -> 1;
            case "CATFOCUS", "FP" -> catMask(0);
            case "CATCOLOR", "CP" -> catMask(1);
            case "CATBEAM", "BP" -> catMask(2);
            case "CATSHUTTER" -> {
                int m = 0;
                for (int q : ENC_PARAMS[3]) {
                    m |= bitOf(q);
                }
                yield m;
            }
            default -> k.startsWith("PARAM") ? bitOf(Integer.parseInt(k.substring(5))) : 0;
        };
    }

    /** The record filters in words ("Intensity, Focus, Zoom"), "" when none is set. */
    public String filterText() {
        if (recFilter == 0) {
            return "";
        }
        List<String> n = new ArrayList<>();
        int rest = recFilter;
        if ((rest & 1) != 0) {
            n.add("Intensity");
            rest &= ~1;
        }
        String[] cn = {"Focus", "Color", "Beam"};
        for (int c = 0; c < 3; c++) {
            int m = catMask(c);
            if ((rest & m) == m) {
                n.add(cn[c]);
                rest &= ~m;
            }
        }
        for (int q = 0; q < NP; q++) {
            if ((rest & bitOf(q)) != 0) {
                n.add(PARAMS[q]);
            }
        }
        return String.join(", ", n);
    }

    /** A softkey drawn lit: a record filter that is on, while {Filter} is held. */
    public boolean softOn(String k) {
        int b = filterBits(k);
        return filterMode && b != 0 && (recFilter & b) == b;
    }

    /** Keys of this batch that act before the normal key handling; true when the key was taken. */
    private boolean gap2Key(String k) {
        boolean arm = k.equals("OFF") || k.equals("MANOVR") || k.equals("REL") && !blind && tokens.isEmpty();
        if (!arm && !k.equals("SHIFT") && !loadMod.isEmpty()) {
            loadMod = "";
        }
        if (k.equals("FILTER")) {
            filterMode = !filterMode;
            message = filterMode ? "Filter: tap a category or a parameter, Filter again to finish" + (recFilter == 0 ? "" : " (on: " + filterText() + ")")
                    : recFilter == 0 ? "Filters off: every parameter records" : "Filter On: " + filterText();
            return true;
        }
        if (filterMode) {
            int b = filterBits(k);
            if (k.equals("CLRFILT")) {
                recFilter = 0;
                message = "Filters cleared: every parameter records";
                return true;
            }
            if (k.equals("ESC")) {
                filterMode = false;
                message = recFilter == 0 ? "Filters off" : "Filter On: " + filterText();
                return true;
            }
            if (b != 0) {
                recFilter = (recFilter & b) == b ? recFilter & ~b : recFilter | b;
                message = recFilter == 0 ? "Filters off" : "Filter On: " + filterText();
                return true;
            }
            filterMode = false; // any other key lets go of {Filter}
        }
        if (arm) {
            loadMod = loadMod.equals(k) ? "" : k;
            message = loadMod.isEmpty() ? "" : (k.equals("OFF") ? "Off" : k.equals("REL") ? "Release" : "Man Override") + ": press a fader's Load";
            return true;
        }
        switch (k) {
            case "SPREAD" -> {
                if (fxEdit >= 0 && fx.effects.get(fxEdit) != null) {
                    fx.effects.get(fxEdit).grouping = 0;
                    message = "Effect " + fxEdit + ": Grouping Spread";
                } else {
                    message = "Spread: open an Absolute or Relative effect and press it for Grouping Spread";
                }
                return true;
            }
            case "SYSTEM" -> {
                displays.openCia();
                message = "System: Browser > Setup";
                return true;
            }
            case "STAGE" -> {
                staging = !staging;
                tokens.clear();
                message = staging ? "Staging Mode: changes show in orange, [Copy To] [Enter] commits" + (stagedCount() > 0 ? " (buffer: " + stagedCount() + " ch)" : "")
                        : stagedCount() > 0 ? "Staging Mode off, " + stagedCount() + " ch kept in the buffer" : "Staging Mode off";
                return true;
            }
            case "STAGECLR" -> {
                clearStaging();
                message = "Staging buffer cleared";
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    // ---- playback keys ----

    /** A fader's Load button: [Off] / [Release] / {Man Override} pressed first, or [Shift] or [Escape] held. False when none is
     * pending (the button then does what it always did). */
    public boolean faderLoadAction(int s) {
        String m = loadMod;
        if (m.isEmpty() && "ESC".equals(lastKey) && tokens.isEmpty()) {
            m = "ESC";
        }
        boolean content = fpb[s] != null || faderMap[s] != s || subPal.containsKey(s);
        if (m.isEmpty() && shift && content) {
            m = "SHIFT";
        }
        if (m.isEmpty()) {
            return false;
        }
        loadMod = "";
        if (m.equals("SHIFT")) {
            shift = false;
        }
        if (m.equals("ESC")) {
            lastKey = "";
        }
        int n = s + 1;
        switch (m) {
            case "OFF", "REL" -> {
                if (fpb[s] != null) {
                    message = (m.equals("OFF") ? fpb[s].offKeep(this) : fpb[s].off(this, false)) + " (fader " + n + ")";
                } else {
                    subLevel[s] = 0;
                    message = "Fader " + n + ": off";
                }
            }
            case "SHIFT" -> {
                if (fpb[s] != null) {
                    fpb[s].off(this, false);
                    unloadFader(s);
                } else {
                    subLevel[s] = 0;
                    faderMap[s] = s;
                }
                message = "Fader " + n + ": released and emptied";
            }
            case "ESC" -> {
                int unmapped = 0;
                if (fpb[s] != null) {
                    int l = fpb[s].list;
                    for (int t = 0; t < SUBS; t++) {
                        if (fpb[t] != null && fpb[t].list == l) {
                            fpb[t].off(this, false);
                            unloadFader(t);
                            unmapped++;
                        }
                    }
                } else if (faderMap[s] != s) {
                    int target = faderMap[s];
                    for (int t = 0; t < FADER_SLOTS; t++) {
                        if (faderMap[t] == target && t != target) {
                            faderMap[t] = t;
                            unmapped++;
                        }
                    }
                    if (subPal.containsKey(target) && !contains(faderMap, target)) {
                        subPal.remove(target);
                    }
                }
                message = "Escape & Load: " + unmapped + " fader" + (unmapped == 1 ? "" : "s") + " unmapped";
            }
            case "MANOVR" -> message = fpb[s] != null ? fpb[s].manOverride(this) : "Man Override: fader " + n + " has no cue list";
            default -> { }
        }
        return true;
    }

    // ---- Staging Mode ----

    public int stagedCount() {
        int n = 0;
        for (int ch = 0; ch < CHANNELS; ch++) {
            n += stagedAny(ch) ? 1 : 0;
        }
        return n;
    }

    /** The staged intensity of a channel (STG_NONE: nothing staged, -1: staged release). */
    public int stagedLevel(int ch) {
        return stgI[ch];
    }

    /** The staged value of a parameter (STG_NONE: nothing staged). */
    public int stagedParam(int ch, int q) {
        return stgP[ch][q];
    }

    public boolean stagedAny(int ch) {
        if (stgI[ch] != STG_NONE) {
            return true;
        }
        for (int q = 0; q < NP; q++) {
            if (stgP[ch][q] != STG_NONE) {
                return true;
            }
        }
        return false;
    }

    private void clearStaging() {
        Arrays.fill(stgI, STG_NONE);
        for (int ch = 0; ch < CHANNELS; ch++) {
            Arrays.fill(stgP[ch], STG_NONE);
            Arrays.fill(stgRef[ch], STG_NONE);
        }
    }

    /** One key in Staging Mode: [Copy To] [Enter] commits the buffer; any other key runs with the staged values laid over the
     * manual ones, and what it changed goes back into the buffer while the real manual values stay as they were. */
    private void stagedKey(String k) {
        if (shift && k.equals("STAGE")) {
            shift = false;
            clearStaging();
            message = "Staging buffer cleared";
            return;
        }
        if (k.equals("ENTER") && tokens.equals(List.of("COPY"))) {
            tokens.clear();
            int n = 0;
            for (int ch = 0; ch < CHANNELS; ch++) {
                if (!stagedAny(ch)) {
                    continue;
                }
                n++;
                if (blind) {
                    stagedToBlind(ch);
                    continue;
                }
                if (stgI[ch] != STG_NONE) {
                    prog[ch] = stgI[ch];
                    progRef[ch][0] = stgRef[ch][0] == STG_NONE ? -1 : stgRef[ch][0];
                }
                for (int q = 0; q < NP; q++) {
                    if (stgP[ch][q] != STG_NONE) {
                        progP[ch][q] = stgP[ch][q];
                        progRef[ch][q + 1] = stgRef[ch][q + 1] == STG_NONE ? -1 : stgRef[ch][q + 1];
                    }
                }
            }
            clearStaging();
            message = "Staging Mode: " + n + " ch committed to " + (blind ? "Blind" : "Live (manual)");
            return;
        }
        if (k.equals("ENTER") && tokens.stream().anyMatch(x -> x.equals("REC") || x.equals("RECONLY") || x.equals("UPDATE") || x.equals("DEL"))) {
            tokens.clear();
            message = "Error: not in Staging Mode, press Stage first";
            return;
        }
        runStaged(() -> key0(k));
    }

    /** Puts a staged channel into the Blind target. */
    private void stagedToBlind(int ch) {
        try {
            if (stgI[ch] != STG_NONE) {
                blindSet(ch, INT, stgI[ch] < 0 ? -1 : stgI[ch]);
            }
            for (int q = 0; q < NP; q++) {
                if (stgP[ch][q] != STG_NONE) {
                    blindSet(ch, q, stgP[ch][q]);
                }
            }
        } catch (IllegalArgumentException x) {
            message = "Error: " + x.getMessage();
        }
    }

    /** Runs an edit with the staged values laid over the manual ones (Live) or over the Blind target; what it changed goes
     * back into the buffer while the real data stays as it was. */
    private void runStaged(Runnable action) {
        if (inStage) {
            action.run();
            return;
        }
        if (blind) {
            runStagedBlind(action);
            return;
        }
        int[] rp = prog.clone();
        int[][] rpp = new int[CHANNELS][];
        int[][] rr = new int[CHANNELS][];
        for (int ch = 0; ch < CHANNELS; ch++) {
            rpp[ch] = progP[ch].clone();
            rr[ch] = progRef[ch].clone();
            if (stgI[ch] != STG_NONE) {
                prog[ch] = stgI[ch];
                progRef[ch][0] = stgRef[ch][0];
            }
            for (int q = 0; q < NP; q++) {
                if (stgP[ch][q] != STG_NONE) {
                    progP[ch][q] = stgP[ch][q];
                    progRef[ch][q + 1] = stgRef[ch][q + 1];
                }
            }
        }
        inStage = true;
        try {
            action.run();
        } finally {
            inStage = false;
            for (int ch = 0; ch < CHANNELS; ch++) {
                stgI[ch] = prog[ch] != rp[ch] ? prog[ch] : STG_NONE;
                stgRef[ch][0] = stgI[ch] != STG_NONE ? progRef[ch][0] : STG_NONE;
                for (int q = 0; q < NP; q++) {
                    stgP[ch][q] = progP[ch][q] != rpp[ch][q] ? progP[ch][q] : STG_NONE;
                    stgRef[ch][q + 1] = stgP[ch][q] != STG_NONE ? progRef[ch][q + 1] : STG_NONE;
                }
                prog[ch] = rp[ch];
                System.arraycopy(rpp[ch], 0, progP[ch], 0, NP);
                System.arraycopy(rr[ch], 0, progRef[ch], 0, NP + 1);
            }
        }
    }

    /** Staging in Blind: the target's data is copied, the buffer laid over it, the edit run, then the differences go into the
     * buffer and the target goes back to what it was. */
    private void runStagedBlind(Runnable action) {
        g4.blindSnapshot();
        for (int ch = 0; ch < CHANNELS; ch++) {
            if (stagedAny(ch)) {
                stagedToBlind(ch);
            }
        }
        int[] before = g4.blindRaw();
        inStage = true;
        try {
            action.run();
        } finally {
            inStage = false;
            int[] after = g4.blindRaw();
            for (int ch = 0; ch < CHANNELS; ch++) {
                for (int sl = 0; sl <= NP; sl++) {
                    int i = ch * (NP + 1) + sl;
                    if (before[i] != after[i]) {
                        if (sl == 0) {
                            stgI[ch] = after[i];
                        } else {
                            stgP[ch][sl - 1] = after[i];
                        }
                    }
                }
            }
            g4.blindRestore();
        }
    }

    // ---- Mark: Earliest, Earliest M, Emergency Mark, per-parameter marks ----

    /**
     * The cue a channel marks in for {@code Mark Earliest}: the cue after the last one that moved its intensity to 0 (Eos p.605),
     * or the cue just before the source when that one moved it. -1 when the channel is not dark before the source cue. With {@code m}
     * ({@code Earliest M}) the earliest cue in that run that already has a mark flag; with {@code emg} and none, Emergency Mark sets
     * the flag there (Setup Earliest) or leaves a broken mark in the cue before the source (Latest: result is -(key) - 10).
     */
    private int earliestMark(TreeMap<Integer, Cue> cs, int src, int ch, boolean m, boolean emg) {
        Integer prev = cs.lowerKey(src);
        if (prev == null || trackedLevel(cs, prev, ch) > 0) {
            return -1;
        }
        Integer cur = prev, earliest;
        while (true) {
            Integer p = cs.lowerKey(cur);
            if (p == null) {
                earliest = cur;
                break;
            }
            if (trackedLevel(cs, p, ch) <= 0) {
                cur = p;
                continue;
            }
            earliest = cur.equals(prev) ? cur : cs.higherKey(cur);
            break;
        }
        if (!m) {
            return earliest;
        }
        for (var en : cs.subMap(earliest, true, prev, true).entrySet()) {
            if (en.getValue().mark) {
                return en.getKey();
            }
        }
        if (!emg) {
            return earliest;
        }
        if (emergencyEarliest) {
            cs.get(earliest).mark = true;
            return earliest;
        }
        return -prev - 10;
    }

    /** Puts the mark instruction of channel ch into cue c (the source cue, key src). */
    private void applyMark(TreeMap<Integer, Cue> cs, int src, Cue c, int ch, int mask, int to, boolean emg) {
        c.markCh[ch] = true;
        c.markMask[ch] = mask;
        c.markCue[ch] = -1;
        if (to >= 0) {
            c.markCue[ch] = to;
        } else if (to == -1) {
            c.markCue[ch] = g4.pickMark(cs, src, ch); // priority marks: high, then normal, then low
        } else if (to == MK_EARLIEST || to == MK_EARLIEST_M) {
            int r = earliestMark(cs, src, ch, to == MK_EARLIEST_M, emg);
            if (r <= -10) {
                c.markCue[ch] = -(r + 10);
                c.markBroken = true;
            } else {
                c.markCue[ch] = r;
            }
        }
    }

    /** {@code [chans] [params] Mark [Earliest | Earliest M | Cue n] [Emergency Mark]}: mark instructions with a place to mark in or
     * only some parameters. A plain {@code [chans] Mark} (a toggle) stays with the old command. */
    private boolean markCommand(List<String> t) {
        int mi = t.indexOf("MARK");
        if (mi <= 0 || t.contains("REC") || t.contains("RECONLY") || t.contains("AT") || t.contains("UPDATE") || t.contains("COPY")
                || t.get(0).equals("CUE") || t.get(0).equals("QUERY")) {
            return false;
        }
        List<String> head = new ArrayList<>(t.subList(0, mi));
        List<String> tail = new ArrayList<>(t.subList(mi + 1, t.size()));
        int mask = paramMask(head);
        if (!head.isEmpty() && !selectionTokensOnly(head)) {
            return false;
        }
        int to = -1;
        boolean emg = false;
        for (int i = 0; i < tail.size(); i++) {
            String x = tail.get(i);
            switch (x) {
                case "EARLIEST" -> to = MK_EARLIEST;
                case "EARLIESTM" -> to = MK_EARLIEST_M;
                case "EMERGMARK" -> emg = true;
                case "CUE" -> {
                    if (i + 1 >= tail.size() || !isNumber(tail.get(i + 1))) {
                        throw new IllegalArgumentException("Mark Cue n");
                    }
                    to = cueKey(tail, i + 1);
                    i++;
                }
                default -> {
                    return false;
                }
            }
        }
        if (tail.isEmpty() && mask == 0) {
            return false;
        }
        int[] sel = head.isEmpty() ? selection : parseSelection(head);
        if (sel.length == 0) {
            throw new IllegalArgumentException("no channels selected");
        }
        if (to >= 0 && g4.markNeedsCue(blind ? blindCues() : cues, to)) {
            return true; // Eos: "Create Mark Cue?" and a second [Enter]
        }
        if (blind) {
            if (!blindKind.equals("CUE")) {
                throw new IllegalArgumentException("Mark works on a cue in Blind");
            }
            Cue c = blindCues().get(blindKey);
            if (c == null) {
                throw new IllegalArgumentException("no cue in Blind");
            }
            if (to >= 0) {
                g4.createMarkCue(blindCues(), to);
            }
            for (int ch : sel) {
                applyMark(blindCues(), blindKey, c, ch, mask, to, emg);
            }
            message = "Blind: Cue " + blindCueLabel(blindKey) + ": " + sel.length + " ch marked" + markWhere(c, sel[0]);
            selection = sel;
            return true;
        }
        for (int ch : sel) {
            progMark[ch] = true;
            progMarkMask[ch] = mask;
            progMarkTo[ch] = to;
            progMarkEmg[ch] = emg;
        }
        selection = sel;
        message = "Mark: " + sel.length + " ch" + (mask != 0 ? " (some parameters)" : "") + (to == MK_EARLIEST ? ", Earliest" : to == MK_EARLIEST_M ? ", Earliest M" : to >= 0 ? ", Cue " + cueLabel(to) : "")
                + " (recorded with the next cue)";
        return true;
    }

    private String markWhere(Cue c, int ch) {
        return c.markCue[ch] >= 0 ? " in Cue " + cueLabel(c.markCue[ch]) + (c.markBroken ? " (broken mark)" : "") : "";
    }


    // ---- {Replace With} ----

    /** The channels a selection part of a Replace With names (everything when empty); a leading Chan is dropped. */
    private int[] replaceSel(List<String> part) {
        List<String> l = new ArrayList<>(part);
        if (!l.isEmpty() && l.get(0).equals("CHAN")) {
            l.remove(0);
        }
        if (l.isEmpty()) {
            return null;
        }
        return parseSelection(l);
    }

    /**
     * Eos {Replace With} (p.567, p.617, p.668): values and references swapped across a range of targets.
     * <pre>
     * Beam Palette 1 Thru 5 {Iris} 50 Replace With 25      palettes / presets: a parameter value for another
     * Cue 1 Thru 9 Chan 1 Thru 7 At CP 5 Replace With CP 3 cues: one palette reference for another
     * Effect 1 Replace With Effect 2                      every use of an effect (cues, subs, presets, running)
     * Group 1 Thru 3 Chan 5 Replace With Chan 9           channels in groups
     * </pre>
     */
    private boolean replaceCommand(List<String> t) {
        int ri = t.indexOf("REPLACE");
        List<String> a = t.subList(0, ri), b = t.subList(ri + 1, t.size());
        if (a.isEmpty() || b.isEmpty()) {
            throw new IllegalArgumentException("Replace With: what with what?");
        }
        String w = a.get(0);
        if (w.equals("EFFECT")) {
            int from = (int) number(a, 1);
            int to = (int) number(b, b.get(0).equals("EFFECT") ? 1 : 0);
            if (!fx.effects.containsKey(to)) {
                throw new IllegalArgumentException("no effect " + to);
            }
            int n = replaceEffect(from, to);
            message = "Effect " + from + " replaced by Effect " + to + ": " + n + " use" + (n == 1 ? "" : "s");
            return true;
        }
        if (w.equals("GROUP")) {
            int ci = a.indexOf("CHAN");
            if (ci < 0) {
                throw new IllegalArgumentException("Group n Chan c Replace With Chan d");
            }
            int g0 = tnum(a, 1), g1 = ci >= 4 && a.get(2).equals("THRU") ? tnum(a, 3) : g0;
            int[] from = parseSelection(new ArrayList<>(a.subList(ci + 1, a.size())));
            int[] to = replaceSel(b);
            if (to == null) {
                throw new IllegalArgumentException("Replace With which channels?");
            }
            int n = 0;
            for (int g : new ArrayList<>(groups.keySet())) {
                if (g < Math.min(g0, g1) || g > Math.max(g0, g1)) {
                    continue;
                }
                List<Integer> out = new ArrayList<>();
                boolean hit = false;
                for (int ch : groups.get(g)) {
                    if (contains(from, ch)) {
                        if (!hit) {
                            for (int x : to) {
                                if (!out.contains(x)) {
                                    out.add(x);
                                }
                            }
                        }
                        hit = true;
                    } else if (!out.contains(ch)) {
                        out.add(ch);
                    }
                }
                if (hit) {
                    groups.put(g, out.stream().mapToInt(Integer::intValue).toArray());
                    groupSubs.remove(g);
                    n++;
                }
            }
            message = "Replaced channels in " + n + " group" + (n == 1 ? "" : "s");
            return true;
        }
        int pk = palKind(w);
        if (pk >= 0) {
            if (a.size() < 2 || !isNumber(a.get(1))) {
                throw new IllegalArgumentException(PAL_NAMES[pk] + " n Thru m, then a parameter and a value");
            }
            int lo = tnum(a, 1), hi = lo, i = 2;
            if (a.size() > 3 && a.get(2).equals("THRU") && isNumber(a.get(3))) {
                hi = tnum(a, 3);
                i = 4;
            }
            List<String> rest = new ArrayList<>(a.subList(i, a.size()));
            int pi = -1;
            for (int j = rest.size() - 1; j >= 0; j--) {
                if (rest.get(j).startsWith("PARAM") || rest.get(j).equals("CATINT")) {
                    pi = j;
                    break;
                }
            }
            if (pi < 0 || pi + 1 >= rest.size() || !isNumber(rest.get(pi + 1)) || !isNumber(b.get(0))) {
                throw new IllegalArgumentException("{Parameter} value Replace With value");
            }
            int q = rest.get(pi).equals("CATINT") ? INT : Integer.parseInt(rest.get(pi).substring(5));
            int[] sel = replaceSel(rest.subList(0, pi));
            int vf = q == INT ? (int) number(rest, pi + 1) : unitToPct(q, number(rest, pi + 1));
            int vt = q == INT ? (int) number(b, 0) : unitToPct(q, number(b, 0));
            int values = 0, targets = 0;
            for (var en : palettes.get(PAL_KINDS[pk]).entrySet()) {
                int n = en.getKey();
                if (TORDER.compare(n, Math.min(lo, hi)) < 0 || TORDER.compare(n, Math.max(lo, hi)) > 0 || palFlag(pk, n, PAL_LOCKED)) {
                    continue;
                }
                int[] v = en.getValue();
                int before = values;
                for (int ch = 0; ch < CHANNELS; ch++) {
                    if ((sel == null || contains(sel, ch)) && v[palSlot(ch, q)] == vf) {
                        v[palSlot(ch, q)] = vt;
                        values++;
                    }
                }
                targets += values > before ? 1 : 0;
            }
            message = "Replaced " + values + " value" + (values == 1 ? "" : "s") + " in " + targets + " " + PAL_NAMES[pk] + (targets == 1 ? "" : "s");
            return true;
        }
        if (w.equals("CUE") || blind && blindKind.equals("CUE") && a.contains("AT")) {
            TreeMap<Integer, Cue> cs;
            List<Integer> keys = new ArrayList<>();
            int i = 0;
            if (w.equals("CUE")) {
                CueSet set = cueSet(a, 1, true);
                keys = set.keys();
                cs = lists.get(set.list());
                i = set.next();
            } else {
                cs = blindCues();
                keys.add(blindKey);
            }
            int at = a.indexOf("AT");
            if (at < 0 || at + 2 >= a.size() + 0 || palKind(a.get(at + 1)) < 0) {
                throw new IllegalArgumentException("Cue n Chan c At <palette> n Replace With <palette> m");
            }
            int[] sel = replaceSel(a.subList(Math.min(i, at), at));
            int k1 = palKind(a.get(at + 1)), n1 = tnum(a, at + 2);
            int k2 = palKind(b.get(0)), n2 = tnum(b, 1);
            if (k2 < 0 || b.size() < 2) {
                throw new IllegalArgumentException("Replace With <palette> m");
            }
            int[] np = palettes.get(PAL_KINDS[k2]).get(n2);
            if (np == null) {
                throw new IllegalArgumentException("no " + PAL_NAMES[k2] + " " + tname(n2));
            }
            int moved = 0;
            for (int key : keys) {
                Cue c = cs.get(key);
                if (c == null) {
                    continue;
                }
                for (int ch = 0; ch < CHANNELS; ch++) {
                    if (sel != null && !contains(sel, ch)) {
                        continue;
                    }
                    for (int slot = 0; slot <= NP; slot++) {
                        int idx = ch * (NP + 1) + slot;
                        if (c.refs[idx] != refOf(k1, n1)) {
                            continue;
                        }
                        int nv = np[idx];
                        if (nv >= 0) {
                            c.refs[idx] = refOf(k2, n2);
                            if (slot == 0) {
                                c.levels[ch] = (byte) nv;
                            } else {
                                c.params[ch * NP + slot - 1] = (byte) nv;
                            }
                        } else {
                            c.refs[idx] = -1; // the new palette holds nothing for it: the value stays, the reference goes
                        }
                        moved++;
                    }
                }
            }
            message = "Replaced " + moved + " reference" + (moved == 1 ? "" : "s") + " to " + PAL_NAMES[k1] + " " + tname(n1) + " by " + PAL_NAMES[k2] + " " + tname(n2);
            return true;
        }
        return false;
    }

    /** Effect {@code from} becomes effect {@code to} wherever it is used (cues, cue stops, subs, presets, what is running now);
     * overrides are kept. Returns how many uses changed. */
    private int replaceEffect(int from, int to) {
        int n = 0;
        for (TreeMap<Integer, Cue> cs : lists.values()) {
            for (Cue c : cs.values()) {
                for (int[] r : c.fxRuns) {
                    if (r[0] == from) {
                        r[0] = to;
                        n++;
                    }
                }
                for (int i = 0; i < c.stopFx.size(); i++) {
                    if (c.stopFx.get(i) == from) {
                        c.stopFx.set(i, to);
                        n++;
                    }
                }
            }
        }
        for (List<int[]> l : subFx) {
            for (int[] r : l) {
                if (r[0] == from) {
                    r[0] = to;
                    n++;
                }
            }
        }
        for (List<int[]> l : presetFx.values()) {
            for (int[] r : l) {
                if (r[0] == from) {
                    r[0] = to;
                    n++;
                }
            }
        }
        for (Effects.Run r : new ArrayList<>(fx.running)) {
            if (r.effect() == from) {
                fx.stop(from, r.chans(), r.src());
                fx.start(to, r.chans(), r.src());
                n++;
            }
        }
        return n;
    }

    // ---- Query conditions (Eos p.544) ----

    private boolean anyText(int ch, int n) {
        for (int k = 1; k <= 10; k++) {
            if ((n < 0 || n == k) && !chanText(ch, k).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** The cue-state conditions of a query, read from the cue that is playing (Moves Only, Track, Up / Down / Live / Dark Moves,
     * Autoblock, Time, Delay, Marking, Broken Mark). */
    private boolean queryCue(String what, int ch) {
        Cue c = current >= 0 ? cues.get(current) : null;
        if (what.equals("QMARKING")) {
            return markingLater(ch);
        }
        if (what.equals("QBROKEN")) {
            for (Cue q : cues.values()) {
                if (q.markBroken && q.markCue[ch] >= 0) {
                    return true;
                }
            }
            return false;
        }
        if (what.equals("TIME") && progTime != null) {
            for (int k = 0; k < 4; k++) {
                if (progTime[ch * 4 + k] >= 0) {
                    return true;
                }
            }
        }
        if (c == null) {
            return false;
        }
        boolean anyP = false;
        for (int q = 0; q < NP && !anyP; q++) {
            anyP = c.explP[ch * NP + q];
        }
        int lv = trackedLevel(cues, current, ch);
        Integer pk = cues.lowerKey(current);
        int prev = pk == null ? 0 : trackedLevel(cues, pk, ch);
        return switch (what) {
            case "MOVESONLY" -> c.expl[ch] || anyP;
            case "QTRACKM" -> !c.expl[ch] && !anyP && lv > 0;
            case "QUPMOVE" -> c.expl[ch] && lv > prev;
            case "QDOWNMOVE" -> c.expl[ch] && lv < prev;
            case "QLIVEMOVE" -> anyP && lv > 0;
            case "QDARKMOVE" -> anyP && lv <= 0;
            case "QAUTOBLK" -> {
                boolean b = false;
                for (int slot = 0; slot <= NP && !b; slot++) {
                    b = c.autoBlk[ch * (NP + 1) + slot];
                }
                yield b;
            }
            case "TIME" -> {
                boolean b = false;
                for (int k = 0; k < 4 && !b; k++) {
                    b = c.chTime[ch * 4 + k] >= 0;
                }
                yield b;
            }
            case "DELAY" -> c.part[ch] != 0 && c.parts.get((int) c.part[ch]) != null && c.parts.get((int) c.part[ch])[2] > 0;
            default -> false;
        };
    }
}
