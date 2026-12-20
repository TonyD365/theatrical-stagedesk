package dev.tonyd365.stagedesk.desk;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;

/**
 * A cue list on a fader (or in the background, with no fader), as Eos's playbacks: its own current and pending cue and its
 * own fades. The fader scales the list's intensity (Master types), runs its crossfade (Manual Master), its times (Rate
 * Master) or its effects (Effect Rate / Size); button A (go) and B (stop/back) do what the Fader Configuration says. Between
 * playbacks the higher priority owns a channel, with equal priority the latest move (LTP); a Background list sits under the
 * rest.
 *
 * The cue is played by the same code as the master's ({@link CueRun}, {@link Fades}): follow and hang, link and loop with a
 * loop count, rate, curve, AllFade, category and discrete times, parts, down delay, the back time, preheat, mark and
 * assert, an Execute macro and effects that track through the cues all work for a fader's list too.
 */
public final class Playback {

    private static final int CH = DeskEngine.CHANNELS, NP = DeskEngine.NP;

    public final int list;
    /** The fader (submaster slot) this playback is on, -1 for a background playback. */
    public int slot = -1;
    public int current = -1, pending = -1;
    public final float[] play = new float[CH];
    public final float[][] playP = new float[CH][NP];
    /** When this playback last moved each channel (the engine's move counter; 0 never): the latest wins. */
    public final long[] moved = new long[CH];
    public final Fades fades = new Fades(play, playP);
    private final Map<Integer, Integer> loopsLeft = new HashMap<>();
    private int autoGoAt = -1;
    /** Ticks since the last Go, scaled by the rate (a Rate Master slows or speeds follow and hang times as it does the fades). */
    private float sinceGo;
    /** Off / Release: the values fade out; the playback owns nothing and lets go of its channels when the fade is done. */
    public boolean releasing;
    public boolean solo;
    /** Manual Master: the cue the fader is crossfading to (-1 none) and the values it crosses from and to. */
    public int manualKey = -1;
    private float[] xFrom, xTo;
    private float[][] xFromP, xToP;
    /** Frozen: fades and effects held. */
    public boolean frozen;

    public Playback(int list) {
        this.list = list;
        for (float[] p : playP) {
            System.arraycopy(homeF(), 0, p, 0, NP);
        }
    }

    private static float[] homeF() {
        float[] h = new float[NP];
        for (int q = 0; q < NP; q++) {
            h[q] = DeskEngine.HOME[q];
        }
        return h;
    }

    public boolean fading() {
        return fades.fading() || manualKey >= 0;
    }

    public boolean paused() {
        return fades.paused;
    }

    /** Whether a manual crossfade by the fader is under way. */
    public boolean manual() {
        return manualKey >= 0;
    }

    /** Runs cue {@code key} of the list in the given times (tenths): the cue's own for Go, the back time for Back. */
    public void fadeTo(DeskEngine e, int key, long stamp, int up, int down, int delay) {
        TreeMap<Integer, DeskEngine.Cue> cues = e.lists.get(list);
        DeskEngine.Cue c = cues == null ? null : cues.get(key);
        if (c == null) {
            return;
        }
        manualKey = -1;
        releasing = false;
        boolean ownTimes = up == c.up && down == c.down && delay == c.delay;
        if (c.allFade) {
            e.allFade(cues, key, ownTimes && c.rate != 100 && c.rate > 0 ? down * 100 / c.rate : down);
        }
        // {Link/Loop}: the linked cue goes to pending (a loop only so many times)
        pending = e.goMinusLinks ? -1 : DeskEngine.linkAfter(cues, list, key, loopsLeft);
        Integer after = current < 0 ? null : cues.higherKey(current);
        boolean inSeq = after != null && after == key || e.goMovesOnly;
        fades.paused = false;
        frozen = false;
        if (c.asserted) {
            e.clearManual(c);
        }
        fades.partial = e.goAt;
        if (e.goMarks) {
            CueRun.useMarks(e, fades, cues, key);
        }
        int longest = CueRun.run(e, fades, moved, stamp, cues, list, key, inSeq, up, down, delay);
        fades.partial = 1;
        e.syncFx(list, cues, key, inSeq);
        if (!e.goMinusLinks) {
            e.g3.inSeq = inSeq;
            e.fireExecutes(c, list);
        }
        current = key;
        sinceGo = 0;
        // follow counts from Go, hang from the end of the fade (a negative hang lets the next cue overlap)
        autoGoAt = e.goMinusLinks ? -1 : c.follow >= 0 ? c.follow * 2 : c.hang != -1 ? Math.max(0, longest + c.hang * 2) : -1;
        if (!fades.fading()) {
            CueRun.mark(e, fades, cues, current);
        }
    }

    /** The cue Go runs next. */
    public Integer pending(DeskEngine e) {
        TreeMap<Integer, DeskEngine.Cue> cues = e.lists.get(list);
        if (cues == null || cues.isEmpty()) {
            return null;
        }
        if (pending >= 0 && cues.containsKey(pending)) {
            return pending;
        }
        Integer p = current < 0 ? cues.firstKey() : cues.higherKey(current);
        return p == null && e.goFromLast(list) == 2 ? cues.firstKey() : p;
    }

    public String go(DeskEngine e, long stamp) {
        return go(e, stamp, false);
    }

    /** Go; {@code cut} runs the cue in no time (Shift & Go). */
    public String go(DeskEngine e, long stamp, boolean cut) {
        if (fades.fading() && fades.paused) {
            fades.paused = false;
            frozen = false;
            e.fx.thaw(list);
            return "List " + list + ": resumed";
        }
        if (manualKey >= 0) {
            return "List " + list + ": the fader runs Cue " + DeskEngine.cueName(manualKey);
        }
        Integer k = pending(e);
        if (k == null) {
            int g = e.goFromLast(list);
            if (g == 1) {
                return cueOut(e, stamp, e.backTime);
            }
            if (g == 3) {
                return off(e, true);
            }
            return "List " + list + ": no pending cue";
        }
        DeskEngine.Cue c = e.lists.get(list).get(k);
        if (!cut && slot >= 0 && e.pbType(this) == DeskEngine.FT_MANUAL && e.subLevel[slot] == 0 || !cut && c.manualTime && slot >= 0
                && e.subLevel[slot] == 0) {
            manualArm(e, k);
            return "Go " + list + "/" + DeskEngine.cueName(k) + ": Man";
        }
        if (cut || c.timeDis) {
            int tdt = cut ? 0 : e.g3.tdTime; // Timing Disable time (Setup, 0 by default)
            fadeTo(e, k, stamp, tdt, tdt, 0); // a cut (Shift & Go) or a cue with Time Disable
        } else {
            int up = e.tempTime >= 0 && e.tempKey == k ? e.tempTime : c.up, dn = e.tempTime >= 0 && e.tempKey == k ? e.tempTime : c.down;
            fadeTo(e, k, stamp, up, dn, e.tempTime >= 0 && e.tempKey == k ? 0 : c.delay);
            if (e.tempKey == k) {
                e.tempTime = -1;
            }
        }
        return "Go " + list + "/" + DeskEngine.cueName(k);
    }

    /** Stop/Back: holds a running fade, else goes back one cue in the back time. */
    public String stopBack(DeskEngine e, long stamp) {
        if (fades.fading() && !fades.paused) {
            fades.paused = true;
            return "List " + list + ": fade held";
        }
        return back(e, stamp);
    }

    /** Back: one cue back in the back time; on the first cue by the list's Back From First property. */
    public String back(DeskEngine e, long stamp) {
        TreeMap<Integer, DeskEngine.Cue> cues = e.lists.get(list);
        Integer prev = cues == null || current < 0 ? null : cues.lowerKey(current);
        autoGoAt = -1;
        if (prev == null) {
            return switch (e.backFromFirst(list)) {
                case 0 -> "Back " + list + ": no previous cue";
                case 2 -> {
                    if (cues == null || cues.isEmpty()) {
                        yield "Back " + list + ": no previous cue";
                    }
                    fadeTo(e, cues.lastKey(), stamp, e.backTime, e.backTime, 0);
                    autoGoAt = -1;
                    yield "Back " + list + "/" + DeskEngine.cueName(cues.lastKey());
                }
                case 3 -> off(e, true);
                default -> cueOut(e, stamp, e.backTime);
            };
        }
        fadeTo(e, prev, stamp, e.backTime, e.backTime, 0);
        autoGoAt = -1;
        return "Back " + list + "/" + DeskEngine.cueName(prev);
    }

    /** Every intensity of the list to 0 in {@code tenths}, the first cue pending; the list keeps its channels while it fades. */
    public String cueOut(DeskEngine e, long stamp, int tenths) {
        return cueOut(e, stamp, tenths, false);
    }

    public String cueOut(DeskEngine e, long stamp, int tenths, boolean paramsHome) {
        TreeMap<Integer, DeskEngine.Cue> cues = e.lists.get(list);
        for (int ch = 0; ch < CH; ch++) {
            if (play[ch] > 0) {
                moved[ch] = stamp;
            }
        }
        manualKey = -1;
        releasing = true;
        e.fadeAllOut(fades, tenths, paramsHome);
        e.syncFx(list, cues == null ? new TreeMap<>() : cues, null);
        current = -1;
        pending = -1;
        autoGoAt = -1;
        return "Back " + list + ": Cue Out";
    }

    /** Off: the values fade out and the list lets go of its channels (what a background list holds comes back); the list
     * stays loaded with its first cue pending. Release also sends the parameters home. */
    public String off(DeskEngine e, boolean release) {
        TreeMap<Integer, DeskEngine.Cue> cues = e.lists.get(list);
        manualKey = -1;
        e.fadeAllOut(fades, e.backTime, release);
        e.syncFx(list, cues == null ? new TreeMap<>() : cues, null);
        current = -1;
        pending = -1;
        autoGoAt = -1;
        releasing = true;
        frozen = false;
        e.fx.thaw(list);
        return (release ? "Release " : "Off ") + list;
    }

    /** [Off] & [Load] (Eos p.645): like Off, but the current and pending cues remain, so Go runs the list on in sequence. */
    public String offKeep(DeskEngine e) {
        int c = current, p = pending;
        String r = off(e, false);
        current = c;
        pending = p;
        return r;
    }

    /** {Man Override} & [Load] (Eos p.645): the fade in progress is frozen where it is and the fader finishes it by hand; the
     * override lets go by itself when the fader reaches the top. */
    public String manOverride(DeskEngine e) {
        TreeMap<Integer, DeskEngine.Cue> cues = e.lists.get(list);
        if (slot < 0 || current < 0 || cues == null || !fades.fading()) {
            return "Man Override: nothing is fading on list " + list;
        }
        xFrom = play.clone();
        xTo = new float[CH];
        xFromP = new float[CH][NP];
        xToP = new float[CH][NP];
        for (int ch = 0; ch < CH; ch++) {
            xTo[ch] = e.trackedLevel(cues, current, ch);
            for (int q = 0; q < NP; q++) {
                xFromP[ch][q] = playP[ch][q];
                xToP[ch][q] = e.trackedParam(cues, current, ch, q);
            }
        }
        fades.clear();
        manualKey = current;
        releasing = false;
        e.subLevel[slot] = 0;
        return "Man Override: fader " + (slot + 1) + " finishes Cue " + DeskEngine.cueName(current);
    }

    /** Assert: the list takes every channel it holds again (its latest move, whatever the others did since). */
    public String assertNow(DeskEngine e, long stamp) {
        int n = 0;
        for (int ch = 0; ch < CH; ch++) {
            if (moved[ch] > 0 && !releasing) {
                moved[ch] = stamp;
                n++;
            }
        }
        return "List " + list + ": asserted " + n + " ch";
    }

    /** Freeze: every fade and effect of the list is held until the next press (or Go). */
    public String freeze(DeskEngine e) {
        frozen = !frozen;
        fades.paused = frozen;
        if (frozen) {
            e.fx.freeze(list);
        } else {
            e.fx.thaw(list);
        }
        return "List " + list + (frozen ? ": frozen" : ": released from freeze");
    }

    public String toggleSolo() {
        solo = !solo;
        return "List " + list + (solo ? ": solo" : ": solo off");
    }

    /** Go To Cue: the cue in the given times, the autofollow stopped. */
    public void goTo(DeskEngine e, int key, long stamp, int up, int down, int delay, boolean keepFollow) {
        fadeTo(e, key, stamp, up, down, delay);
        if (!keepFollow) {
            autoGoAt = -1;
        }
    }

    public void cancelAuto() {
        autoGoAt = -1;
    }

    // ---- Manual Master: the fader runs the crossfade ----

    /** Go with the fader at 0: the cue is loaded for a crossfade the fader runs. */
    public void manualArm(DeskEngine e, int key) {
        TreeMap<Integer, DeskEngine.Cue> cues = e.lists.get(list);
        xFrom = play.clone();
        xTo = new float[CH];
        xFromP = new float[CH][NP];
        xToP = new float[CH][NP];
        for (int ch = 0; ch < CH; ch++) {
            xTo[ch] = e.trackedLevel(cues, key, ch);
            for (int q = 0; q < NP; q++) {
                xFromP[ch][q] = playP[ch][q];
                xToP[ch][q] = e.trackedParam(cues, key, ch, q);
            }
        }
        fades.clear();
        manualKey = key;
        releasing = false;
        pending = DeskEngine.linkAfter(cues, list, key, loopsLeft);
    }

    /** Follows the fader: the values lie between the old cue and the new one by its position; at the top the cue is done. */
    private boolean manualStep(DeskEngine e) {
        if (manualKey < 0 || slot < 0) {
            return false;
        }
        float p = e.subLevel[slot] / 100F;
        TreeMap<Integer, DeskEngine.Cue> cues = e.lists.get(list);
        long stamp = ++e.moveStamp;
        for (int ch = 0; ch < CH; ch++) {
            play[ch] = xFrom[ch] + (xTo[ch] - xFrom[ch]) * p;
            for (int q = 0; q < NP; q++) {
                playP[ch][q] = xFromP[ch][q] + (xToP[ch][q] - xFromP[ch][q]) * p;
            }
            if (p > 0 && (xTo[ch] != xFrom[ch] || cues.get(manualKey).expl[ch])) {
                moved[ch] = stamp;
            }
        }
        if (p >= 1) {
            current = manualKey;
            manualKey = -1;
            e.syncFx(list, cues, current, true);
            CueRun.mark(e, fades, cues, current);
        }
        return true;
    }

    /** One tick (20 a second). */
    public boolean tick(DeskEngine e) {
        if (releasing && !fades.fading()) {
            releasing = false;
            java.util.Arrays.fill(moved, 0); // let go of the channels: a background list comes back
            return true;
        }
        if (manualKey >= 0) {
            return manualStep(e);
        }
        float factor = slot >= 0 && e.pbType(this) == DeskEngine.FT_RATE ? e.subLevel[slot] / 50F : 1;
        factor *= e.subRateFactor();
        factor *= e.g5.rateFactor(slot);
        if (autoGoAt >= 0 && !fades.paused && (sinceGo += factor) >= autoGoAt) {
            autoGoAt = -1;
            go(e, ++e.moveStamp);
            return true;
        }
        if (!fades.fading() || fades.paused) {
            return false;
        }
        fades.tick(factor, e::curveOut);
        if (!fades.fading()) {
            if (releasing) {
                releasing = false;
                java.util.Arrays.fill(moved, 0);
            } else {
                TreeMap<Integer, DeskEngine.Cue> cues = e.lists.get(list);
                if (cues != null) {
                    CueRun.mark(e, fades, cues, current);
                }
            }
        }
        return true;
    }

    public void save(CompoundTag t) {
        t.putInt("list", list);
        t.putIntArray("state", new int[] {current, pending});
        long[] mv = moved.clone();
        t.putLongArray("moved", mv);
        t.putIntArray("flags", new int[] {releasing ? 1 : 0, solo ? 1 : 0, frozen ? 1 : 0});
        fades.save(t, "fades");
    }

    /** Rebuilds a playback from its saved list and cue: it stands at that cue, with the fades that were running. */
    public static Playback load(DeskEngine e, CompoundTag t) {
        Playback p = new Playback(t.getInt("list"));
        int[] st = t.getIntArray("state");
        p.current = st.length == 2 ? st[0] : -1;
        p.pending = st.length == 2 ? st[1] : -1;
        int[] fl = t.getIntArray("flags");
        if (fl.length == 3) {
            p.releasing = fl[0] != 0;
            p.solo = fl[1] != 0;
            p.frozen = fl[2] != 0;
        }
        long[] mv = t.getLongArray("moved");
        System.arraycopy(mv, 0, p.moved, 0, Math.min(mv.length, CH));
        TreeMap<Integer, DeskEngine.Cue> cues = e.lists.get(p.list);
        if (cues != null && p.current >= 0 && cues.containsKey(p.current)) {
            for (int ch = 0; ch < CH; ch++) {
                p.play[ch] = e.trackedLevel(cues, p.current, ch);
                for (int q = 0; q < NP; q++) {
                    p.playP[ch][q] = e.trackedParam(cues, p.current, ch, q);
                }
            }
        }
        p.fades.load(t, "fades");
        return p;
    }
}
