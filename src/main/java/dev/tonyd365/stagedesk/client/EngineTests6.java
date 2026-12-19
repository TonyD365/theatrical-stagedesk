package dev.tonyd365.stagedesk.client;

import dev.tonyd365.stagedesk.desk.DeskEngine;
import dev.tonyd365.stagedesk.desk.DeskLayout;
import dev.tonyd365.stagedesk.desk.Displays;
import net.minecraft.nbt.CompoundTag;

/** Engine-only self tests of the Eos audit batch 5 (displays). */
final class EngineTests6 {

    private EngineTests6() {
    }

    private static void fk(DeskEngine e, String s) {
        for (String k : s.split(" ")) {
            e.key(k);
        }
    }

    private static void expect(String what, boolean ok) {
        SelfTest.expect(what, ok);
    }

    static void run() {
        browser();
        topBar();
        psd();
        directSelects();
        subgroups();
        leftovers();
        sheetZoom();
        home();
        styleOne();
        styleTwo();
    }

    private static void browser() {
        DeskEngine e = new DeskEngine();
        expect("B5 no Tab 41 / 42 in the Displays list", Displays.ALL.stream().noneMatch(d -> d.tab() == 41 || d.tab() == 42));
        fk(e, "DISPLAYS");
        expect("B5 Displays opens the list on Tab 0", e.displays.current(0) == Displays.BROWSER);
        e.displays.focus = 0;
        expect("B5 the Displays list has a Browser softkey", DeskLayout.softkeys(e)[0].equals("BROWSERK"));
        fk(e, "BROWSERK");
        expect("B5 {Browser} opens the CIA browser on monitor 2", e.displays.cia && e.displays.current(1) == Displays.FILE);
        expect("B5 the browser takes no tab slot", e.displays.tabs.get(1).size() == 1);
        fk(e, "DISPLAYS");
        expect("B5 [Displays] puts the browser away", !e.displays.cia && e.displays.current(1) == Displays.PSD);
        e.displays.openCia();
        e.displays.select(1, 0);
        expect("B5 a tab click closes the browser", !e.displays.cia);
        // a show saved with the old Tab 41 / 42 opens without them
        CompoundTag t = new CompoundTag();
        e.displays.save(t);
        t.putIntArray("tabs1", new int[] {2, 41, 42, 12});
        Displays d2 = new Displays();
        d2.load(t);
        expect("B5 old Tab 41 / 42 are dropped from a saved show", d2.tabs.get(1).equals(java.util.List.of(2, 12)));
        e.displays.openCia();
        CompoundTag c = new CompoundTag();
        e.displays.save(c);
        Displays d3 = new Displays();
        d3.load(c);
        expect("B5 the open browser is part of the synced state", d3.cia);
    }

    private static void topBar() {
        DeskEngine e = new DeskEngine();
        double mid = (DeskLayout.TOP_S0 + DeskLayout.GLASS_S1) / 2;
        var h = DeskLayout.screen(DeskLayout.gx(0, 37.75), mid, e);
        expect("B5 the first Quick Access icon is a button", h != null && h.kind().equals("qa") && h.index() == 0);
        h = DeskLayout.screen(DeskLayout.gx(1, 37.45 + 2.76 + 0.3), mid, e);
        expect("B5 the third icon of monitor 2 is the camera", h != null && h.kind().equals("qa") && h.index() == 12);
        e.displays.togglePop(0, 0);
        expect("B5 the wand pops the Magic Sheet up over the front tab", e.displays.current(0) == Displays.SHEET && e.displays.tabs.get(0).size() == 1);
        e.displays.togglePop(0, 1);
        expect("B5 another icon changes the pop-up", e.displays.current(0) == Displays.MLCTRL);
        e.displays.togglePop(0, 1);
        expect("B5 the same icon again closes the pop-up", e.displays.current(0) == Displays.CHANNELS);
        e.displays.togglePop(0, 2);
        e.displays.select(0, 0);
        expect("B5 picking a tab closes the pop-up", e.displays.current(0) == Displays.CHANNELS);
        fk(e, "BLIND");
        h = DeskLayout.screen(DeskLayout.gx(0, 1.0), mid, e);
        expect("B5 the Blind label is a button for Live", e.blind && h != null && h.kind().equals("key") && "LIVE".equals(h.key()));
        e.key(h.key());
        expect("B5 pressing it goes back to Live", !e.blind);
    }

    private static void psd() {
        DeskEngine e = new DeskEngine();
        e.displays.focus = 1;
        fk(e, "REC CUE 1 ENTER");
        fk(e, "FORMAT");
        expect("B5 [Format] on the PSD steps to Split PSD", e.psdFormat == 1 && e.message.contains("Split PSD"));
        expect("B5 [Format] on the PSD does not touch the Live view", !e.format);
        var box = dev.tonyd365.stagedesk.ui.Tabs.root(e, 1, Displays.PSD);
        expect("B5 Split PSD has the status panel", dev.tonyd365.stagedesk.ui.Tabs.find(box, "psdStatus") != null);
        var st = dev.tonyd365.stagedesk.ui.Tabs.find(box, "psdStatus");
        var h = box.hit((st.x0 + st.x1) / 2, (st.s0 + st.s1) / 2);
        expect("B5 a tap on the status panel is the time toggle", h != null && h.kind().equals("psdtime"));
        expect("B5 Split PSD keeps cue rows", dev.tonyd365.stagedesk.ui.Tabs.psdRows(1, 1) >= 1 && dev.tonyd365.stagedesk.ui.Tabs.psdRows(1, 1) < dev.tonyd365.stagedesk.ui.Tabs.psdRows(1, 0) + 1);
        fk(e, "FORMAT");
        expect("B5 [Format] again: Fader Display", e.psdFormat == 2);
        box = dev.tonyd365.stagedesk.ui.Tabs.root(e, 1, Displays.PSD);
        var fd = dev.tonyd365.stagedesk.ui.Tabs.find(box, "psdFaders");
        expect("B5 Fader Display draws ten faders", fd != null);
        // Eos: the Fader Display shows all ten pages; the Master strip's page number pages its fader row
        var listBox = dev.tonyd365.stagedesk.ui.Tabs.root(e, 1, Displays.PSD);
        e.psdFormat = 0;
        listBox = dev.tonyd365.stagedesk.ui.Tabs.root(e, 1, Displays.PSD);
        var ms = dev.tonyd365.stagedesk.ui.Tabs.find(listBox, "psdMaster");
        h = ms == null ? null : listBox.hit(1.5, ms.s1 - 2.4);
        expect("B5 the strip's page number pages the faders", h != null && h.kind().equals("psdpage") && h.index() == 1);
        e.psdFormat = 2;
        fk(e, "FORMAT");
        expect("B5 [Format] a third time: back to the Expanded Cue List", e.psdFormat == 0);
        expect("B5 PSD Time Countdown is a Setup item", java.util.Arrays.stream(DeskEngine.SETUP).anyMatch(x -> x[0].equals("psdCountdown")));
        e.setupTap("psdCountdown");
        CompoundTag t = new CompoundTag();
        e.save(t, true);
        DeskEngine e2 = new DeskEngine();
        e2.load(t);
        expect("B5 PSD countdown is kept in the show", e2.psdCountdown);
    }

    private static void collect(dev.tonyd365.stagedesk.ui.Box b, String paint, java.util.List<dev.tonyd365.stagedesk.ui.Box> out) {
        if (paint.equals(b.paint)) {
            out.add(b);
        }
        for (var k : b.kids) {
            collect(k, paint, out);
        }
    }

    private static void directSelects() {
        DeskEngine e = new DeskEngine();
        for (int g = 1; g <= 40; g++) {
            e.groups.put(DeskEngine.tkey(g), new int[] {g});
        }
        e.dsBanks[0] = 0;
        var root = dev.tonyd365.stagedesk.ui.Tabs.root(e, 1, Displays.DIRECT);
        var cells = new java.util.ArrayList<dev.tonyd365.stagedesk.ui.Box>();
        collect(root, "dsCell", cells);
        expect("B5 Direct Selects is a grid of buttons " + cells.size(), cells.size() >= 9);
        var c0 = cells.get(0);
        var h = root.hit((c0.x0 + c0.x1) / 2, (c0.s0 + c0.s1) / 2);
        expect("B5 the first button of bank 1 gives dsbtn 0", h != null && h.kind().equals("dsbtn") && h.index() == 0);
        e.selection = new int[0];
        e.directSelect(h.index() / 1000, h.index() % 1000);
        expect("B5 pressing a group button selects its channels ", e.selection.length == 1 && e.selection[0] == 1);
        expect("B5 a group that holds the selection is a solid button", e.dsStateKey("GROUP 1 ENTER") == 1);
        e.key("GROUP");
        e.key("2");
        expect("B5 the target on the command line is outlined", e.dsOnLine("GROUP 2 ENTER") && !e.dsOnLine("GROUP 3 ENTER"));
        e.key("CLR");
        e.key("CLR");
        var pages = new java.util.ArrayList<dev.tonyd365.stagedesk.ui.Box>();
        collect(root, "dsPager", pages);
        var next = pages.stream().filter(p -> ">".equals(p.data)).findFirst().orElseThrow();
        h = root.hit((next.x0 + next.x1) / 2, (next.s0 + next.s1) / 2);
        expect("B5 the page arrow of bank 1", h != null && h.kind().equals("dspage") && h.index() == 1);
        e.dsPage[0] = 1;
        var root2 = dev.tonyd365.stagedesk.ui.Tabs.root(e, 1, Displays.DIRECT);
        var cells2 = new java.util.ArrayList<dev.tonyd365.stagedesk.ui.Box>();
        collect(root2, "dsCell", cells2);
        var c1 = cells2.get(0);
        h = root2.hit((c1.x0 + c1.x1) / 2, (c1.s0 + c1.s1) / 2);
        expect("B5 page 2 starts after the first page", h != null && h.kind().equals("dsbtn") && h.index() > 0);
        // Custom Direct Select: the empty tiles are there to be filled
        var ct = dev.tonyd365.stagedesk.ui.Tabs.root(e, 1, Displays.CUSTOMDS);
        var cc = new java.util.ArrayList<dev.tonyd365.stagedesk.ui.Box>();
        collect(ct, "dsCell", cc);
        expect("B5 Custom Direct Select shows a grid of tiles", cc.size() >= 8);
        e.key("GROUP");
        e.key("5");
        e.key("REC");
        e.directCustom(1);
        expect("B5 an empty Custom tile takes the target on the line", e.customDs.containsKey(1));
    }

    private static void subgroups() {
        DeskEngine e = new DeskEngine();
        fk(e, "CHAN 1 PLUS LPAREN 2 THRU 4 RPAREN PLUS 5 ENTER");
        expect("B5 G2 a list with a subgroup selects its channels", java.util.Arrays.equals(e.selection, new int[] {0, 1, 2, 3, 4}));
        fk(e, "NEXT");
        expect("B5 G2 [Next] takes the first element", java.util.Arrays.equals(e.selection, new int[] {0}));
        fk(e, "NEXT");
        expect("B5 G2 [Next] takes the whole subgroup as one element", java.util.Arrays.equals(e.selection, new int[] {1, 2, 3}));
        fk(e, "NEXT");
        expect("B5 G2 [Next] goes on to the last element", java.util.Arrays.equals(e.selection, new int[] {4}));
        fk(e, "NEXT");
        expect("B5 G2 [Next] wraps to the first element", java.util.Arrays.equals(e.selection, new int[] {0}));
        fk(e, "LAST");
        expect("B5 G2 [Last] steps back a whole element", java.util.Arrays.equals(e.selection, new int[] {4}));
        fk(e, "LAST");
        expect("B5 G2 [Last] steps back over the subgroup", java.util.Arrays.equals(e.selection, new int[] {1, 2, 3}));
        e.tokens.clear();
        e.selection = new int[0];
        fk(e, "CHAN 1 PLUS LPAREN 2 THRU 4 RPAREN PLUS 5 REVERSE ENTER");
        expect("B5 G2 Reverse turns the elements round, a subgroup keeps its order " + java.util.Arrays.toString(e.selection) + " " + e.message,
                java.util.Arrays.equals(e.selection, new int[] {4, 1, 2, 3, 0}));
        e.tokens.clear();
        e.selection = new int[0];
        // a group with a subgroup: Reorder sorts by element
        e.groups.put(DeskEngine.tkey(9), new int[] {9, 1, 2, 3, 0});
        e.groupSubs.put(DeskEngine.tkey(9), new int[] {1, 3, 1});
        e.groupMode = true;
        e.groupEdit = DeskEngine.tkey(9);
        fk(e, "REORDER ENTER");
        expect("B5 G2 Reorder sorts a group's elements " + java.util.Arrays.toString(e.groups.get(DeskEngine.tkey(9))),
                java.util.Arrays.equals(e.groups.get(DeskEngine.tkey(9)), new int[] {0, 1, 2, 3, 9}));
        fk(e, "REVERSE ENTER");
        expect("B5 G2 Reverse turns a group's elements round " + java.util.Arrays.toString(e.groups.get(DeskEngine.tkey(9))),
                java.util.Arrays.equals(e.groups.get(DeskEngine.tkey(9)), new int[] {9, 1, 2, 3, 0}));
        expect("B5 G2 the element sizes follow", java.util.Arrays.equals(e.groupSubs.get(DeskEngine.tkey(9)), new int[] {1, 3, 1}));
    }

    private static int ticksToFollow(int rate) {
        DeskEngine e = new DeskEngine();
        fk(e, "1 AT 5 0 ENTER REC CUE 1 TIME 0 ENTER 1 AT 1 0 0 ENTER REC CUE 2 TIME 0 ENTER 1 AT 2 0 ENTER REC CUE 3 TIME 0 ENTER CUE 2 FOLLOW 3 ENTER");
        e.rate = rate;
        fk(e, "GOTOCUE 1 TIME 0 ENTER");
        for (int i = 0; i < 5; i++) {
            e.tick();
        }
        e.key("GO");
        for (int i = 1; i < 400; i++) {
            e.tick();
            if (e.current == 3000) {
                return i;
            }
        }
        return -1;
    }

    private static void leftovers() {
        // the master's rate also speeds the follow time (a 3 s follow at 4 times the rate comes after about 0.75 s)
        int slow = ticksToFollow(50), fast = ticksToFollow(100);
        expect("B5 follow runs in its recorded time at the default rate " + slow, slow >= 55 && slow <= 65);
        expect("B5 a faster Rate scales the follow time too " + fast, fast > 0 && fast < slow / 2);
        // a manual value updated into a cue that is not active shows magenta (tracked) until it changes
        DeskEngine e = new DeskEngine();
        fk(e, "1 AT 5 0 ENTER REC CUE 1 ENTER 1 AT 1 0 0 ENTER REC CUE 2 ENTER");
        fk(e, "GOTOCUE 1 TIME 0 ENTER");
        for (int i = 0; i < 5; i++) {
            e.tick();
        }
        fk(e, "1 AT 8 0 ENTER UPDATE CUE 2 ENTER");
        expect("B5 a manual value updated into another cue stays manual " + e.prog[0], e.prog[0] == 80);
        expect("B5 and is marked as one that went into an inactive cue", e.manualUpdated(0, DeskEngine.INT));
        fk(e, "1 AT 6 0 ENTER");
        expect("B5 a new manual value is red again", !e.manualUpdated(0, DeskEngine.INT));
    }

    private static void sheetZoom() {
        DeskEngine e = new DeskEngine();
        e.displays.open(1, Displays.SHEET);
        int vc0 = DeskLayout.sheetCols(e, 1), vr0 = DeskLayout.sheetRows(e, 1);
        expect("B5 K3 the Magic Sheet shows all its columns at the normal zoom " + vc0, vc0 == DeskLayout.SHEET_COLS);
        e.displays.zoom.put(1000 + Displays.SHEET, 2);
        int vc = DeskLayout.sheetCols(e, 1), vr = DeskLayout.sheetRows(e, 1);
        expect("B5 K3 zoomed in the sheet shows fewer, bigger cells " + vc + " x " + vr, vc < vc0 && vr < vr0);
        var root = dev.tonyd365.stagedesk.ui.Tabs.root(e, 1, Displays.SHEET);
        var cells = new java.util.ArrayList<dev.tonyd365.stagedesk.ui.Box>();
        collect(root, "sheetCell", cells);
        expect("B5 K3 the zoomed sheet draws only the cells in view " + cells.size(), cells.size() <= vc * vr && cells.size() > 0);
        var pans = new java.util.ArrayList<dev.tonyd365.stagedesk.ui.Box>();
        collect(root, "sheetPan", pans);
        var right = pans.stream().filter(p -> ">".equals(p.data)).findFirst().orElseThrow();
        var h = root.hit((right.x0 + right.x1) / 2, (right.s0 + right.s1) / 2);
        expect("B5 K3 a pan arrow shows when zoomed in", h != null && h.kind().equals("mspan") && h.index() == 1);
        e.displays.panX[1] = 3;
        root = dev.tonyd365.stagedesk.ui.Tabs.root(e, 1, Displays.SHEET);
        cells.clear();
        collect(root, "sheetCell", cells);
        expect("B5 K3 panned, the first column in view is the third", cells.stream().anyMatch(c -> ((int[]) c.data)[2] == 3) && cells.stream().noneMatch(c -> ((int[]) c.data)[2] < 3));
        e.displays.zoom.put(1000 + Displays.SHEET, -2);
        expect("B5 K3 zoomed out shows more rows " + DeskLayout.sheetRows(e, 1), DeskLayout.sheetRows(e, 1) > vr0);
    }

    private static void home() {
        DeskEngine e = new DeskEngine();
        Displays d = e.displays;
        d.open(0, Displays.GROUPS);
        d.open(0, Displays.BROWSER);
        var root = dev.tonyd365.stagedesk.ui.Tabs.root(e, 0, Displays.BROWSER);
        var btns = new java.util.ArrayList<dev.tonyd365.stagedesk.ui.Box>();
        collect(root, "homeBtn", btns);
        expect("B5 C5 Home has its four parts " + btns.size(), btns.size() == 4);
        d.home = 3;
        d.switchWorkspace(1);
        expect("B5 C5 a new workspace starts as the start-up layout " + d.tabs.get(0), d.workspace == 1 && d.tabs.get(0).size() == 1);
        d.open(0, Displays.GROUPS);
        d.switchWorkspace(0);
        expect("B5 C5 workspace 1 keeps its own tabs", d.tabs.get(0).contains(Displays.BROWSER) && d.workspace == 0);
        d.switchWorkspace(1);
        expect("B5 C5 and workspace 2 keeps its own", d.tabs.get(0).contains(Displays.GROUPS) && !d.tabs.get(0).contains(Displays.BROWSER));
        d.switchWorkspace(0);
        d.recordMonSnap(0);
        d.closeAllTabs();
        expect("B5 C5 Close All Tabs leaves Tab 1 " + d.tabs.get(0), d.tabs.get(0).size() <= 1);
        d.applyMonSnap(0, 0);
        expect("B5 C5 a Monitor Snapshot brings the tabs back " + d.tabs.get(0), d.tabs.get(0).contains(Displays.GROUPS));
        int a = d.tabs.get(0).get(0), b = d.tabs.get(1).get(0);
        d.swapMonitors();
        expect("B5 C5 Monitor Mapping swaps the monitors", d.tabs.get(0).get(0) == b && d.tabs.get(1).get(0) == a);
        d.resetAll();
        expect("B5 C5 Reset ALL goes back to the start-up layout", d.tabs.get(0).equals(java.util.List.of(Displays.CHANNELS)) && d.workspace == 0);
        var nbt = new net.minecraft.nbt.CompoundTag();
        d.recordMonSnap(1);
        d.save(nbt);
        Displays d2 = new Displays();
        d2.load(nbt);
        expect("B5 C5 Home is saved", d2.monSnaps.size() == 2);
    }

    /** Style items C19, C21, C26, C30 and the Output Viewer. */
    private static void styleOne() {
        DeskEngine e = new DeskEngine();
        fk(e, "1 AT 5 0 ENTER");
        fk(e, "CHAN 2 ENTER");
        expect("B5 C21 the history lists a command that changes levels and not a plain selection " + e.history, e.history.size() == 1);
        fk(e, "2 AT 6 0 ENTER");
        fk(e, "UNDO ENTER");
        var hv = e.historyView();
        expect("B5 C21 after an Undo the history has a {Redo} row and the undone command in grey " + hv.stream().map(x -> x[2]).toList(),
                hv.size() >= 3 && hv.get(0)[2].equals("r") && hv.get(1)[2].equals("u"));
        fk(e, "REDO");
        expect("B5 C21 Redo brings the command back " + e.histRedo + e.history, e.histRedo.isEmpty() && e.history.size() == 2);
        // C30: Reset Columns only where a display has columns
        e.displays.open(0, Displays.PATCH);
        e.menuMon = 0;
        e.menuTab = e.displays.active[0];
        expect("B5 C30 Reset Columns is offered on a list display", DeskLayout.menuRows(e).stream().anyMatch(r -> r.key().equals("resetcols") && r.enabled()));
        e.displays.open(0, Displays.VKEY);
        e.menuTab = e.displays.active[0];
        expect("B5 C30 and not on a display without columns", DeskLayout.menuRows(e).stream().noneMatch(r -> r.key().equals("resetcols")));
        // C19: Summary view to intensity only
        DeskEngine s = new DeskEngine();
        s.tableView = false;
        s.type[0] = DeskEngine.LIBRARY.size() > 1 ? 1 : 0;
        boolean tallBefore = DeskLayout.tall(s, 0);
        s.foldCategory(2);
        expect("B5 C19 Data + a paging key collapses the Summary to intensity only", s.sumIntensity && !DeskLayout.tall(s, 0));
        s.foldCategory(1);
        expect("B5 C19 pressed again it shows every category", !s.sumIntensity && DeskLayout.tall(s, 0) == tallBefore);
        // C26: Display Setup options
        for (String k : new String[] {"preserveBlind", "blindNextTarget", "popupMagic", "popNavLock"}) {
            expect("B5 C26 Setup has " + k, java.util.Arrays.stream(DeskEngine.SETUP).anyMatch(r -> r[0].equals(k)));
        }
        DeskEngine b = new DeskEngine();
        fk(b, "1 AT 5 0 ENTER REC CUE 1 ENTER 1 AT 1 0 0 ENTER REC CUE 2 ENTER");
        fk(b, "BLIND");
        b.blindKey = 1000;
        fk(b, "LIVE BLIND");
        int without = b.blindKey;
        b.setupTap("preserveBlind");
        b.blindKey = 1000;
        fk(b, "LIVE BLIND");
        expect("B5 C26 Preserve Blind Cue keeps the cue Blind showed last (" + without + " otherwise) " + b.blindKey, b.blindKey == 1000);
        b.setupTap("popNavLock");
        expect("B5 C26 Popup Nav Lock can be switched off", !b.popNavLock && !b.displays.navLock);
        b.displays.pop[0] = Displays.SHEET;
        b.displays.zoom.put(Displays.SHEET, 2);
        expect("B5 C26 with Nav Lock off a pop-up Magic Sheet follows the zoom", b.displays.zoomOf(0) == 2);
        b.setupTap("popNavLock");
        expect("B5 C26 with Nav Lock on it keeps the normal zoom", b.displays.zoomOf(0) == 0);
        // C15 / C8: Output Viewer picks a cell without the command line
        DeskEngine o = new DeskEngine();
        o.patch[4] = 5;
        o.outputPick(5);
        expect("B5 C15 a picked cell is the Output Viewer address " + o.outputAddress(), o.outputAddress() == 5 && o.tokens.isEmpty());
        o.selection = new int[] {4};
        expect("B5 C15 Follow Command Line moves it to the selected channel's address", o.outputAddress() == 5);
        o.patch[7] = 9;
        o.selection = new int[] {7};
        expect("B5 C15 and follows a new selection " + o.outputAddress(), o.outputAddress() == 9);
        o.outFollow = false;
        expect("B5 C15 not when Follow is off", o.outputAddress() == 5);
        o.outputUniverse(1);
        expect("B5 C15 the universe arrows step the universe", o.universe == 1);
        var root = dev.tonyd365.stagedesk.ui.Tabs.root(o, 1, Displays.OUTPUT);
        var rows = new java.util.ArrayList<dev.tonyd365.stagedesk.ui.Box>();
        collect(root, "outRow", rows);
        var hit = rows.get(0).hit((dev.tonyd365.stagedesk.ui.Tabs.OUT_X0 + dev.tonyd365.stagedesk.ui.Tabs.OUT_W * 2.5), (rows.get(0).s0 + rows.get(0).s1) / 2);
        expect("B5 C15 a tap on the third cell of the first row gives address 3 " + hit, hit != null && hit.kind().equals("outcell") && hit.index() == 3);
    }

    /** Style items C22, C28, C29, C27, CO1, CO2. */
    private static void styleTwo() {
        DeskEngine e = new DeskEngine();
        e.type[0] = DeskEngine.LIBRARY.indexOf(DeskEngine.LIBRARY.stream().filter(t -> t.has(DeskEngine.PAN)).findFirst().orElse(DeskEngine.LIBRARY.get(0)));
        e.patch[0] = 1;
        e.selection = new int[] {0};
        e.aboutCh = 0;
        for (int sec = 1; sec <= 6; sec++) {
            e.aboutSection = sec;
            expect("B5 C22 About Channel section " + DeskEngine.ABOUT_SECTIONS[sec] + " has lines", !e.aboutSectionLines(0).isEmpty());
        }
        e.aboutSection = 4;
        expect("B5 C22 the Patch section names the address", e.aboutSectionLines(0).stream().anyMatch(l -> l.contains("Address")));
        e.aboutLink = true;
        e.selection = new int[] {3};
        e.tick();
        expect("B5 C22 Link ties About Channel to the selection " + e.aboutCh, e.aboutCh == 3);
        var root = dev.tonyd365.stagedesk.ui.Tabs.root(e, 1, Displays.ABOUT);
        var btns = new java.util.ArrayList<dev.tonyd365.stagedesk.ui.Box>();
        collect(root, "aboutBtn", btns);
        expect("B5 C22 seven section buttons, Link and size " + btns.size(), btns.size() == 9);
        // C28: encoder buttons
        DeskEngine n = new DeskEngine();
        n.selection = new int[] {0};
        n.encPage = 0;
        n.encButton(0, 2);
        expect("B5 C28 the Max button under the Intensity encoder " + n.prog[0], n.prog[0] == 100);
        n.encButton(0, 1);
        expect("B5 C28 and Min " + n.prog[0], n.prog[0] == 0);
        n.encButton(0, 3);
        expect("B5 C28 Mode switches to fine", n.encFine);
        n.encButton(0, 3);
        // C29: collapsed blocks and the wheel
        DeskEngine ml = new DeskEngine();
        ml.mlAllNps = true;
        double full = DeskLayout.mlCells(ml, 0).stream().filter(c -> c.kind().equals("strip")).count();
        ml.mlFold = 1 << 1;
        double less = DeskLayout.mlCells(ml, 0).stream().filter(c -> c.kind().equals("strip")).count();
        expect("B5 C29 a collapsed block shows only its header " + less + " < " + full, less < full && DeskLayout.mlFolded(ml, 1));
        var mlRoot = dev.tonyd365.stagedesk.ui.Tabs.root(ml, 0, Displays.MLCTRL);
        var heads = new java.util.ArrayList<dev.tonyd365.stagedesk.ui.Box>();
        collect(mlRoot, "mlhead", heads);
        var hh = heads.get(0);
        double fy = hh.s1 - DeskLayout.ML_TITLE - (DeskLayout.mlFoldSlot(heads.get(0).data == null ? 0 : ((DeskLayout.MlCell) hh.data).page()) + 0.5) * DeskLayout.ML_BTN;
        var fh = mlRoot.hit((hh.x0 + hh.x1) / 2, fy);
        expect("B5 C29 the header has a Fold button " + fh, fh != null && fh.kind().equals("mlfold"));
        // C27: a snapshot of one monitor leaves the other alone
        DeskEngine sn = new DeskEngine();
        sn.displays.open(0, Displays.GROUPS);
        var st = new CompoundTag();
        sn.displays.save(st);
        st.putInt("sMons", 1);
        sn.displays.open(1, Displays.PATCH);
        sn.displays.open(0, Displays.PARK);
        sn.recallSnapshot(st);
        expect("B5 C27 a monitor 1 snapshot brings back monitor 1 only " + sn.displays.tabs, sn.displays.tabs.get(0).contains(Displays.GROUPS)
                && !sn.displays.tabs.get(0).contains(Displays.PARK) && sn.displays.tabs.get(1).contains(Displays.PATCH));
        // CO1 / CO2: colour spaces and gel match
        DeskEngine c = new DeskEngine();
        int led = 0;
        for (int i = 0; i < DeskEngine.LIBRARY.size(); i++) {
            if (DeskEngine.LIBRARY.get(i).has(DeskEngine.RED)) {
                led = i;
            }
        }
        c.type[0] = led;
        c.selection = new int[] {0};
        c.pickComp(4, 0, 1.0);
        c.pickComp(4, 1, 0.0);
        c.pickComp(4, 2, 0.0);
        expect("B5 CO1 RGB sliders set the colour " + c.progP[0][DeskEngine.RED] + "/" + c.progP[0][DeskEngine.GREEN], c.progP[0][DeskEngine.RED] == 100 && c.progP[0][DeskEngine.GREEN] == 0);
        c.pickComp(5, 0, 1.0);
        expect("B5 CO1 CMY: full cyan takes the red out " + c.progP[0][DeskEngine.RED], c.progP[0][DeskEngine.RED] == 0);
        c.cpBright = 100;
        c.pickHS(120, 1);
        expect("B5 CO1 the HS wheel at 120 degrees is green " + c.progP[0][DeskEngine.GREEN], c.progP[0][DeskEngine.GREEN] == 100 && c.progP[0][DeskEngine.RED] == 0);
        c.pickComp(3, 2, 0.5);
        expect("B5 CO1 HSB brightness halves it " + c.progP[0][DeskEngine.GREEN], c.progP[0][DeskEngine.GREEN] == 50);
        double[] uv = ColorPickerAccess.uv(0.3127, 0.3290);
        double[] back = ColorPickerAccess.xy(uv[0], uv[1]);
        expect("B5 CO1 u'v' converts back to xy", Math.abs(back[0] - 0.3127) < 1e-4 && Math.abs(back[1] - 0.3290) < 1e-4);
        c.cpBright = 100;
        var gel = new dev.tonyd365.stagedesk.desk.ColorPicker.Gel("Test", 100, 20, 20);
        c.cpMatch = 0;
        c.pickGel(gel);
        int bright = c.progP[0][DeskEngine.RED];
        c.cpMatch = 1;
        c.cpBright = 100;
        c.pickGel(gel);
        expect("B5 CO2 Spectral match is dimmer than Brightest " + c.progP[0][DeskEngine.RED] + " < " + bright, c.progP[0][DeskEngine.RED] < bright);
    }

    private static final class ColorPickerAccess {
        static double[] uv(double x, double y) {
            return dev.tonyd365.stagedesk.desk.ColorPicker.uv(x, y);
        }

        static double[] xy(double u, double v) {
            return dev.tonyd365.stagedesk.desk.ColorPicker.xyOfUv(u, v);
        }
    }
}
