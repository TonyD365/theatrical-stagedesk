package dev.tonyd365.stagedesk.desk;

import java.util.TreeMap;

/**
 * How a cue plays, shared by the master and the fader playbacks. A Go starts fades only for what the cue moves: in sequence
 * its recorded moves, Assert and Mark; out of sequence also every value whose tracked level in the cue differs from where it
 * is heading. Everything else keeps fading in its own time.
 */
final class CueRun {

    private static final int CH = DeskEngine.CHANNELS, NP = DeskEngine.NP;

    private CueRun() {
    }

    /** Whether any cue up to {@code key} holds data for the channel (Assert replays only what is tracked). */
    static boolean holds(TreeMap<Integer, DeskEngine.Cue> cues, int key, int ch) {
        for (var en = cues.floorEntry(key); en != null; en = cues.lowerEntry(en.getKey())) {
            DeskEngine.Cue c = en.getValue();
            if (c.expl[ch]) {
                return true;
            }
            for (int q = 0; q < NP; q++) {
                if (c.explP[ch * NP + q]) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether the cue is asserted for the channel (the cue's Assert, the list's, or the channel's own). */
    static boolean asserts(DeskEngine e, int list, DeskEngine.Cue c, int ch) {
        return c.asserted || e.listProp(list, DeskEngine.L_ASSERT) || c.assertCh[ch];
    }

    /**
     * Starts the fades of cue {@code cue}: times in tenths (the cue's own, a Go To Cue time or the back time). Channels the
     * cue moves are stamped {@code stamp} in {@code moved} (LTP). Returns the longest fade it started, in ticks (at least the
     * cue's own up / down time plus delay).
     */
    static int run(DeskEngine e, Fades f, long[] moved, long stamp, TreeMap<Integer, DeskEngine.Cue> cues, int list, int cue,
            boolean inSeq, int up, int down, int delay) {
        DeskEngine.Cue c = cues.get(cue);
        boolean ownTimes = up == c.up && down == c.down && delay == c.delay;
        if (ownTimes && c.rate != 100 && c.rate > 0) {
            // {Rate}: every time of the cue scaled
            up = up * 100 / c.rate;
            down = down * 100 / c.rate;
            delay = delay * 100 / c.rate;
        }
        int ddelay = ownTimes && c.ddelay >= 0 ? c.ddelay * 2 * 100 / Math.max(1, c.rate) : -1;
        boolean back = up == e.backTime && down == e.backTime && delay == 0 && !(c.up == e.backTime && c.down == e.backTime);
        int catF = back || c.ftime < 0 ? -1 : c.ftime * 2, catC = back || c.ctime < 0 ? -1 : c.ctime * 2,
            catB = back || c.btime < 0 ? -1 : c.btime * 2;
        int catDF = back || c.fdelay < 0 ? -1 : c.fdelay * 2, catDC = back || c.cdelay < 0 ? -1 : c.cdelay * 2,
            catDB = back || c.bdelay < 0 ? -1 : c.bdelay * 2;
        int longest = 0;
        for (int ch = 0; ch < CH; ch++) {
            if (!e.partOk(list, ch)) {
                continue; // outside the list's partition
            }
            if (e.goChanFilter != 0 && (e.goChanFilter == 2) != DeskEngine.multiParam(e, ch)) {
                continue; // Go To Cue {SingleParam} / {MultiParam}
            }
            if (!e.g4.listPlays(list, ch)) {
                continue; // the list's Chan Filter
            }
            boolean assertCh = asserts(e, list, c, ch) && holds(cues, cue, ch);
            int[] pt = back ? null : c.parts.get((int) c.part[ch]);
            int chUp = (pt != null ? pt[0] : up) * 2, chDown = (pt != null ? pt[1] : down) * 2, chDelay = (pt != null ? pt[2] : delay) * 2;
            // discrete timing: the channel's own intensity and category times
            if (!back && c.chTime[ch * 4] >= 0) {
                chUp = chDown = c.chTime[ch * 4] * 2;
            }
            if (!back && c.chDelay[ch] >= 0) {
                chDelay = c.chDelay[ch] * 2; // discrete delay
            }
            int to = e.trackedLevel(cues, cue, ch);
            boolean anyP = false;
            boolean mvI = (c.expl[ch] || assertCh || !inSeq && Math.abs(f.targetI(ch) - to) > 0.001F) && e.g4.listParamOk(list, DeskEngine.INT);
            if (mvI) {
                boolean dn = to < f.out[ch];
                int dl = dn && ddelay >= 0 ? ddelay : chDelay;
                int dur = dn ? chDown : chUp;
                f.moveI(ch, to, dl, dur, c.curve);
                longest = Math.max(longest, dl + dur);
            }
            boolean rgb = false;
            for (int q = 0; q < NP; q++) {
                float tp = e.trackedParam(cues, cue, ch, q);
                boolean mv = (c.explP[ch * NP + q] || assertCh || !inSeq && Math.abs(f.targetP(ch, q) - tp) > 0.001F) && e.g4.listParamOk(list, q);
                anyP |= mv;
                rgb |= mv && q >= DeskEngine.RED && q <= DeskEngine.BLUE;
            }
            int path = back ? 0 : c.chPath.getOrDefault(ch, c.path != 0 ? c.path : e.defPath[ch]);
            if (rgb) {
                if (path >= DeskEngine.PATHS.length) {
                    int[] uv = e.userPaths.get(path);
                    path = uv == null ? 0 : path;
                    f.setPath(ch, uv == null ? 0 : 2, uv == null ? e.pathVia : uv);
                } else {
                    f.setPath(ch, path, e.pathVia);
                }
            }
            for (int q = 0; q < NP; q++) {
                float tp = e.trackedParam(cues, cue, ch, q);
                boolean mv = (c.explP[ch * NP + q] || assertCh || !inSeq && Math.abs(f.targetP(ch, q) - tp) > 0.001F) && e.g4.listParamOk(list, q);
                if (!mv && !(path != 0 && rgb && q >= DeskEngine.RED && q <= DeskEngine.BLUE)) {
                    continue;
                }
                int cat = DeskEngine.category(q);
                int chCat = !back && c.chTime[ch * 4 + 1 + cat] >= 0 ? c.chTime[ch * 4 + 1 + cat] * 2 : -1;
                int ct = chCat >= 0 ? chCat : cat == 0 ? catF : cat == 1 ? catC : catB;
                int cd = cat == 0 ? catDF : cat == 1 ? catDC : catDB;
                int dur = ct >= 0 ? ct : chUp, dl = cd >= 0 ? cd : chDelay;
                f.moveP(ch, q, tp, dl, dur);
                longest = Math.max(longest, dl + dur);
            }
            // LTP: the channels this Go moves belong to the playback now (out of sequence it takes all it holds)
            boolean stamp1 = c.expl[ch] || assertCh || !inSeq && to > 0 || anyP && !inSeq;
            for (int q = 0; q < NP && !stamp1; q++) {
                stamp1 = c.explP[ch * NP + q];
            }
            if (stamp1) {
                moved[ch] = stamp;
            }
        }
        longest = Math.max(longest, delay * 2 + Math.max(Math.max(catF, catC), catB));
        return Math.max(longest, Math.max(1, delay * 2 + Math.max(up * 2, down * 2)));
    }

    /** {Use Marks} on an out of sequence Go: the marked channels' parameters go to their new values at once, before the fade. */
    static void useMarks(DeskEngine e, Fades f, TreeMap<Integer, DeskEngine.Cue> cues, int key) {
        DeskEngine.Cue c = cues.get(key);
        for (int ch = 0; ch < CH; ch++) {
            if (!(c.mark || c.markCh[ch] || e.autoMark && !c.autoMarkOff) || f.out[ch] > 0 || e.trackedLevel(cues, key, ch) <= 0) {
                continue;
            }
            for (int q = 0; q < NP; q++) {
                if (c.markMask[ch] != 0 && (c.markMask[ch] & (1 << (q + 1))) == 0) {
                    continue; // a per-parameter mark: the other parameters move live
                }
                f.snapP(ch, q, e.trackedParam(cues, key, ch, q));
            }
        }
    }

    /**
     * Mark: after a fade, the parameters of channels that are dark and come up in the next cue move to their new values in
     * the Mark Time (0 = the next cue's own category time), a timed fade. With AutoMark every cue behaves as marked.
     */
    static void mark(DeskEngine e, Fades f, TreeMap<Integer, DeskEngine.Cue> cues, int current) {
        Integer next = current < 0 ? null : cues.higherKey(current);
        if (next == null) {
            return;
        }
        refMarks(e, f, cues, current);
        DeskEngine.Cue nc = cues.get(next);
        for (int ch = 0; ch < CH; ch++) {
            if (!(nc.mark || nc.markCh[ch] || e.autoMark && !nc.autoMarkOff) || f.out[ch] > 0 || f.fadingI(ch) || e.trackedLevel(cues, next, ch) <= 0) {
                continue;
            }
            for (int q = 0; q < NP; q++) {
                if (nc.markMask[ch] != 0 && (nc.markMask[ch] & (1 << (q + 1))) == 0) {
                    continue; // a per-parameter mark: the other parameters move live
                }
                float tp = e.trackedParam(cues, next, ch, q);
                if (Math.abs(f.targetP(ch, q) - tp) <= 0.001F) {
                    continue;
                }
                int cat = DeskEngine.category(q);
                int ct = cat == 0 ? nc.ftime : cat == 1 ? nc.ctime : nc.btime;
                int tenths = e.markTime > 0 ? e.markTime : ct >= 0 ? ct : nc.up;
                if (e.markTime <= 0 && nc.rate != 100 && nc.rate > 0) {
                    tenths = tenths * 100 / nc.rate;
                }
                f.moveP(ch, q, tp, 0, tenths * 2);
            }
        }
    }

    /**
     * Reference marks that name this cue ({@code [chans] Mark Cue n}, Mark Earliest): a later source cue holds the channel's
     * markCue = this cue, so the channel's parameters move to the source cue's values while this cue has finished and the channel is dark.
     */
    static void refMarks(DeskEngine e, Fades f, TreeMap<Integer, DeskEngine.Cue> cues, int current) {
        for (var en : cues.tailMap(current, false).entrySet()) {
            DeskEngine.Cue sc = en.getValue();
            for (int ch = 0; ch < CH; ch++) {
                if (sc.markCue[ch] != current || f.out[ch] > 0 || f.fadingI(ch) || e.trackedLevel(cues, en.getKey(), ch) <= 0) {
                    continue;
                }
                for (int q = 0; q < NP; q++) {
                    if (sc.markMask[ch] != 0 && (sc.markMask[ch] & (1 << (q + 1))) == 0) {
                        continue;
                    }
                    float tp = e.trackedParam(cues, en.getKey(), ch, q);
                    if (Math.abs(f.targetP(ch, q) - tp) <= 0.001F) {
                        continue;
                    }
                    int cat = DeskEngine.category(q);
                    int ct = cat == 0 ? sc.ftime : cat == 1 ? sc.ctime : sc.btime;
                    int tenths = e.markTime > 0 ? e.markTime : ct >= 0 ? ct : sc.up;
                    f.moveP(ch, q, tp, 0, tenths * 2);
                }
            }
        }
    }

    /** Whether the cue moves parameters of a channel that is up in the cue: a live move ("L"). */
    static boolean liveMoves(DeskEngine e, TreeMap<Integer, DeskEngine.Cue> cues, int key) {
        DeskEngine.Cue c = cues.get(key);
        if (c == null) {
            return false;
        }
        for (int ch = 0; ch < CH; ch++) {
            boolean any = false;
            for (int q = 0; q < NP && !any; q++) {
                any = c.explP[ch * NP + q];
            }
            if (any && e.trackedLevel(cues, key, ch) > 0) {
                return true;
            }
        }
        return false;
    }

    /** Whether the cue moves parameters of a channel that is at 0 in the cue: a dark move ("D"). */
    static boolean darkMoves(DeskEngine e, TreeMap<Integer, DeskEngine.Cue> cues, int key) {
        DeskEngine.Cue c = cues.get(key);
        if (c == null) {
            return false;
        }
        for (int ch = 0; ch < CH; ch++) {
            boolean any = false;
            for (int q = 0; q < NP && !any; q++) {
                any = c.explP[ch * NP + q];
            }
            if (any && e.trackedLevel(cues, key, ch) <= 0) {
                return true;
            }
        }
        return false;
    }

    /** Whether AutoMark acts for the cue: a channel comes up from 0 in it and it changes that channel's parameters. */
    static boolean autoMarked(DeskEngine e, TreeMap<Integer, DeskEngine.Cue> cues, int key) {
        DeskEngine.Cue c = cues.get(key);
        Integer prev = cues.lowerKey(key);
        if (c == null) {
            return false;
        }
        for (int ch = 0; ch < CH; ch++) {
            if (!c.expl[ch] || c.levels[ch] <= 0) {
                continue;
            }
            boolean any = false;
            for (int q = 0; q < NP && !any; q++) {
                any = c.explP[ch * NP + q];
            }
            if (any && (prev == null || e.trackedLevel(cues, prev, ch) <= 0)) {
                return true;
            }
        }
        return false;
    }
}
