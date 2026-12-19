package dev.tonyd365.stagedesk.desk;

import dev.tonyd365.stagedesk.StageDesk;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The SD-1's show (on the front-left block). Outputs its universe to a Theatrical DMX network. */
public class DeskBlockEntity extends BlockEntity {

    public final DeskEngine engine = new DeskEngine();
    private UUID networkId;
    private byte[] lastDmx;
    private final boolean[] sentUni = new boolean[DeskEngine.UNIVERSES];
    private int ticks;
    /** Network dropdown: open, and the networks offered to the player who opened it. */
    public boolean netOpen;
    public final java.util.List<UUID> netIds = new java.util.ArrayList<>();
    public final java.util.List<String> netNames = new java.util.ArrayList<>();
    /** Name of the output network, for the closed dropdown. */
    public String netName = "";
    /** SD-X fader wing page (0-3: faders 1-10 ... 31-40). */
    public int xPage;
    /** SD-X target columns: the page (of ten) each shows. */
    public final int[] tkPage = new int[4];

    public boolean sdx() {
        return getBlockState().getBlock() instanceof SdxBlock;
    }

    public DeskBlockEntity(BlockPos pos, BlockState state) {
        super(StageDesk.DESK_BE, pos, state);
        engine.motorized = state.getBlock() instanceof SdxBlock; // SD-X faders are motorised, the SD-1's are not
    }

    public UUID networkId() {
        return networkId;
    }

    public void setNetworkId(UUID id) {
        networkId = id;
        if (level instanceof ServerLevel sl) {
            var n = dev.tonyd365.stagedesk.compat.Dmx.get(sl, id);
            netName = n == null ? "" : n.name();
        }
        changed();
    }

    // ---- show files (Eos Browser > File, the world's Show File Archive) ----

    /** The open show's name ("" = a new show not saved yet). */
    public String showName = "";
    /** The archive as the File browser shows it: show name to its version stamps, newest first. */
    public final java.util.TreeMap<String, java.util.List<String>> archive = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    /** Browser state: Open / Merge expanded, the show whose versions are expanded, the selected row. */
    public boolean fileOpen = true, fileMerge, fileClear, fileSetup, fileTargets, fileXfer;
    public String fileExpand = "";
    public int fileSel = -1;
    /** A dialog over the browser: "" none, "new", "unsaved", "parts"; what it is for ("new", "open", "merge"); its show. */
    public String fileDialog = "", dialogFor = "", dialogShow = "";
    public int dialogVersion;
    public final boolean[] parts = new boolean[DeskEngine.SHOW_PARTS.length];
    /** H1 / H3: the Advanced options of the partial open / merge dialog (target range, cue lists, Merge Channels, patch merge). */
    public DeskEngine.ShowOpts opts = new DeskEngine.ShowOpts();
    /** A delete waiting for [Enter] (show name, version; "" none). */
    public String deleteShow = "";
    public int deleteVersion;

    public boolean dirty() {
        return engine.editCount != engine.savedEditCount;
    }

    /** One row of the File browser: kind (hdr, save, saveas, open, archive, show, ver, merge, mshow, mver, new), text, depth. */
    public record FileRow(String kind, String text, int depth, boolean bold, boolean expandable, boolean expanded, String show, int version) {
    }

    /** The displays Browser > Record Target Lists opens. */
    public static final int[] TARGET_TABS = {Displays.GROUPS, Displays.IP, Displays.FP, Displays.CP, Displays.BP, Displays.PRESETS, Displays.SUBS,
        Displays.CUES, Displays.EFFECTS, Displays.MACROS, Displays.SNAPSHOTS, Displays.CURVES, Displays.PATHS, Displays.SHEETLIST, Displays.PIXMAPS, Displays.PARK};

    public java.util.List<FileRow> fileRows() {
        java.util.List<FileRow> r = new java.util.ArrayList<>();
        // Eos Browser > Record Target Lists: the list display of every record target
        r.add(new FileRow("hdr", "Record Target Lists", 0, false, true, fileTargets, "", 0));
        if (fileTargets) {
            for (int t : TARGET_TABS) {
                r.add(new FileRow("tlist", Displays.def(t).name(), 1, false, false, false, Integer.toString(t), 0));
            }
        }
        r.add(new FileRow("hdr", "File", 0, false, true, true, "", 0));
        r.add(new FileRow("save", showName.isEmpty() ? "Save" : "Save (Show File Archive\\" + showName + ")", 1, false, false, false, "", 0));
        r.add(new FileRow("saveas", "Save As...", 1, false, true, false, "", 0));
        r.add(new FileRow("open", "Open", 1, false, true, fileOpen, "", 0));
        if (fileOpen) {
            tree(r, "show", "ver");
        }
        r.add(new FileRow("merge", "Merge", 1, false, true, fileMerge, "", 0));
        if (fileMerge) {
            tree(r, "mshow", "mver");
        }
        r.add(new FileRow("new", "New", 1, false, false, false, "", 0));
        // Eos Browser > File > Export / Import: CSV patch, CSV cues and USITT ASCII cues (files in config/stagedesk/exports)
        r.add(new FileRow("hdr", "Export / Import", 1, false, true, fileXfer, "", 0));
        if (fileXfer) {
            r.add(new FileRow("xp_patch", "Export Patch (CSV)", 2, false, false, false, "", 0));
            r.add(new FileRow("xc_csv", "Export Cues (CSV)", 2, false, false, false, "", 0));
            r.add(new FileRow("xc_asc", "Export Cues (USITT ASCII)", 2, false, false, false, "", 0));
            r.add(new FileRow("ip_patch", "Import Patch (CSV)", 2, false, false, false, "", 0));
            r.add(new FileRow("ic_asc", "Import Cues (USITT ASCII)", 2, false, false, false, "", 0));
        }
        // Eos Browser > Setup: System, User and Device settings; a tap changes the value
        r.add(new FileRow("hdr", "Setup", 0, false, true, fileSetup, "", 0));
        if (fileSetup) {
            String sec = "";
            for (String[] s : DeskEngine.setupItems()) {
                if (!s[1].equals(sec)) {
                    sec = s[1];
                    r.add(new FileRow("sethdr", sec, 1, false, false, false, "", 0));
                }
                r.add(new FileRow("set", s[2] + ":  " + engine.setupValue(s[0]), 2, false, false, false, s[0], 0));
            }
        }
        // Eos Browser > Clear: each asks for a confirm and cannot be undone
        r.add(new FileRow("hdr", "Clear", 0, false, true, fileClear, "", 0));
        if (fileClear) {
            r.add(new FileRow("clrtargets", "Clear Targets", 1, false, false, false, "", 0));
            r.add(new FileRow("clrshow", "Clear Show", 1, false, false, false, "", 0));
            r.add(new FileRow("clrpatch", "Clear Patch", 1, false, false, false, "", 0));
            r.add(new FileRow("patch1to1", "Patch 1 to 1", 1, false, false, false, "", 0));
            r.add(new FileRow("clrreset", "Reset System", 1, false, false, false, "", 0));
        }
        return r;
    }

    private void tree(java.util.List<FileRow> r, String showKind, String verKind) {
        r.add(new FileRow("archive", "Show File Archive", 2, false, true, true, "", 0));
        for (var en : archive.entrySet()) {
            java.util.List<String> v = en.getValue();
            boolean many = v.size() > 1, open = en.getKey().equals(fileExpand);
            r.add(new FileRow(showKind, en.getKey() + " " + (v.isEmpty() ? "" : v.get(0)), 3, many, many, open, en.getKey(), 0));
            if (open) {
                for (int i = 1; i < v.size(); i++) {
                    r.add(new FileRow(verKind, en.getKey() + " " + v.get(i), 4, false, false, false, en.getKey(), i));
                }
            }
        }
    }

    private void refreshArchive() {
        if (level instanceof ServerLevel sl) {
            ShowStore store = ShowStore.get(sl);
            archive.clear();
            for (String n : store.names()) {
                archive.put(n, store.versions(n));
            }
        }
    }

    private static String stamp() {
        return java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss"));
    }

    /** Saves the show as a new version under {@code name}. */
    public void saveShow(String name) {
        if (!(level instanceof ServerLevel sl) || name.isBlank()) {
            engine.message = "Error: Failed - give the show a name";
            return;
        }
        CompoundTag body = new CompoundTag();
        engine.save(body, true);
        ShowStore.get(sl).save(name, body, stamp());
        showName = name;
        engine.savedEditCount = engine.editCount;
        engine.message = "Success: saved " + name;
        refreshArchive();
    }

    /** Opens (partial open: what is not chosen is cleared) or merges the chosen parts of a saved version. */
    public void takeShow(String name, int version, boolean merge) {
        if (!(level instanceof ServerLevel sl)) {
            return;
        }
        CompoundTag show = ShowStore.get(sl).show(name, version);
        if (show == null) {
            engine.message = "Error: no show " + name;
            return;
        }
        java.util.Set<String> chosen = new java.util.HashSet<>();
        for (int i = 0; i < parts.length; i++) {
            if (parts[i]) {
                chosen.add(DeskEngine.SHOW_PARTS[i]);
            }
        }
        engine.takeShow(show, chosen, merge, opts);
        if (!merge) {
            showName = name;
            engine.savedEditCount = engine.editCount;
        }
        engine.message = (merge ? "Merged " : "Opened ") + name + " (" + chosen.size() + " of " + parts.length + ")";
    }

    /** Browser > Clear: Clear Show, Clear Patch, Patch 1 to 1 (after their confirm). */
    public void clearFunction(String what) {
        switch (what) {
            case "clrshow" -> {
                newShow();
                engine.message = "Show cleared";
            }
            case "clrreset" -> {
                // Reset System: a new show and every Setup value back to its default
                newShow();
                engine.resetSetup();
                engine.message = "System reset";
            }
            case "clrpatch" -> {
                java.util.Arrays.fill(engine.patch, 0);
                java.util.Arrays.fill(engine.type, 0);
                engine.labels.keySet().removeIf(k -> k.startsWith("CHAN "));
                engine.editCount++;
                engine.message = "Patch cleared";
            }
            case "patch1to1" -> {
                // every channel a dimmer at the address of its number (channels past 512 unpatched)
                for (int c = 0; c < DeskEngine.CHANNELS; c++) {
                    engine.type[c] = 0;
                    engine.patch[c] = c < 512 ? c + 1 : 0;
                }
                engine.editCount++;
                engine.message = "Patched 1 to 1";
            }
            default -> { }
        }
    }

    public void newShow() {
        java.util.Arrays.fill(parts, true);
        CompoundTag blank = new CompoundTag();
        new DeskEngine().save(blank, true);
        engine.takeShow(blank, java.util.Set.of(DeskEngine.SHOW_PARTS), false);
        showName = "";
        engine.savedEditCount = engine.editCount;
        engine.message = "New show";
    }

    /** Starts what a row or dialog asks: for Open / New with unsaved changes the save warning comes first. */
    private void startFlow(String what, String show, int version) {
        dialogFor = what;
        dialogShow = show;
        dialogVersion = version;
        if (!what.equals("merge") && dirty()) {
            fileDialog = "unsaved";
        } else {
            nextDialog();
        }
    }

    private void nextDialog() {
        if (dialogFor.equals("new")) {
            fileDialog = "new";
        } else {
            // partial open: every part chosen; merge: none chosen, as on Eos
            java.util.Arrays.fill(parts, dialogFor.equals("open"));
            opts = new DeskEngine.ShowOpts();
            fileDialog = "parts";
        }
    }

    /** A tap on the File browser (row index, x across the display). */
    public void fileTap(int row, double x) {
        if (!fileDialog.isEmpty()) {
            dialogTap(row, x);
            return;
        }
        java.util.List<FileRow> rows = fileRows();
        if (row < 0 || row >= rows.size()) {
            return;
        }
        FileRow fr = rows.get(row);
        fileSel = row;
        deleteShow = "";
        switch (fr.kind()) {
            case "save" -> {
                if (showName.isEmpty()) {
                    engine.labelTarget = "SHOWNAME";
                    engine.labelBuf = "";
                } else {
                    saveShow(showName);
                }
            }
            case "saveas" -> {
                engine.labelTarget = "SHOWNAME";
                engine.labelBuf = showName;
                engine.message = "Save As: type the show name, Enter";
            }
            case "open" -> fileOpen = !fileOpen;
            case "merge" -> fileMerge = !fileMerge;
            case "show", "mshow" -> {
                if (fr.expandable() && x < 2.2 + fr.depth() * 1.4) {
                    fileExpand = fr.expanded() ? "" : fr.show(); // the arrow: the older versions
                } else {
                    startFlow(fr.kind().equals("show") ? "open" : "merge", fr.show(), 0);
                }
            }
            case "ver", "mver" -> startFlow(fr.kind().equals("ver") ? "open" : "merge", fr.show(), fr.version());
            case "new" -> startFlow("new", "", 0);
            case "xp_patch", "xc_csv", "xc_asc", "ip_patch", "ic_asc" -> {
                engine.g4.xfer(fr.kind(), showName);
                engine.editCount++;
            }
            case "hdr" -> {
                if (fr.text().equals("Record Target Lists")) {
                    fileTargets = !fileTargets;
                } else if (fr.text().equals("Clear")) {
                    fileClear = !fileClear;
                } else if (fr.text().equals("Setup")) {
                    fileSetup = !fileSetup;
                } else if (fr.text().equals("Export / Import")) {
                    fileXfer = !fileXfer;
                }
            }
            case "tlist" -> {
                // the list opens on monitor 2 in place of the browser window
                engine.displays.open(1, Integer.parseInt(fr.show()));
                engine.syncMode();
            }
            case "set" -> {
                engine.setupTap(fr.show());
                engine.editCount++;
            }
            case "clrtargets" -> {
                // choose the targets to clear, as on Eos (the show-data buttons)
                dialogFor = "cleartargets";
                java.util.Arrays.fill(parts, false);
                fileDialog = "parts";
            }
            case "clrshow", "clrpatch", "patch1to1", "clrreset" -> {
                dialogFor = fr.kind();
                fileDialog = "confirm";
            }
            default -> { }
        }
    }

    /** Dialog buttons, laid out on rows of the browser (see DisplayRenderer.fileDialog). */
    private void dialogTap(int row, double x) {
        boolean left = x < 17;
        if (!fileDialog.equals("parts")) {
            row = row == 5 ? 4 : row == 7 ? 6 : row; // the big buttons span two rows
        }
        switch (fileDialog) {
            case "new" -> {
                if (row == 4) {
                    fileDialog = "";
                    if (left) {
                        newShow();
                    }
                }
            }
            case "confirm" -> {
                if (row == 4) {
                    fileDialog = "";
                    if (left) {
                        clearFunction(dialogFor);
                    }
                }
            }
            case "unsaved" -> {
                if (row == 4 && left) {
                    if (showName.isEmpty()) {
                        engine.labelTarget = "SHOWNAME";
                        engine.labelBuf = "";
                        fileDialog = "";
                        return;
                    }
                    saveShow(showName);
                    nextDialog();
                } else if (row == 4) {
                    engine.labelTarget = "SHOWNAME";
                    engine.labelBuf = showName;
                    fileDialog = "";
                } else if (row == 6 && left) {
                    nextDialog(); // Continue w/o Saving
                } else if (row == 6) {
                    fileDialog = "";
                }
            }
            case "parts" -> {
                int pi = (row - 3) * 2 + (left ? 0 : 1);
                if (row >= 3 && row < 3 + (parts.length + 1) / 2 && pi < parts.length && x < 30) {
                    parts[pi] = !parts[pi];
                } else if (row == 10 && !dialogFor.equals("cleartargets")) {
                    // Advanced: Start / End target, Lists (typed on the keyboard display)
                    engine.labelTarget = "SHOWADV " + (x < 14 ? "start" : x < 28 ? "end" : "lists");
                    engine.labelBuf = "";
                    engine.message = "Advanced " + (x < 14 ? "start target" : x < 28 ? "end target" : "cue lists (1 3 5-7)") + ": type it, Enter (empty: no bound)";
                } else if (row == 11 && dialogFor.equals("merge")) {
                    if (x < 14) {
                        opts.mergeChannels = !opts.mergeChannels;
                    } else if (x < 28) {
                        opts.patchMerge = !opts.patchMerge;
                    }
                } else if (row == 9) {
                    if (x < 10) {
                        java.util.Arrays.fill(parts, dialogFor.equals("open")); // Reset
                    } else if (x < 20) {
                        java.util.Arrays.fill(parts, false); // Deselect All
                    } else if (x < 30) {
                        fileDialog = "";
                        if (dialogFor.equals("cleartargets")) {
                            // Clear Targets: the chosen data taken from an empty show
                            java.util.Set<String> sel = new java.util.HashSet<>();
                            for (int i = 0; i < parts.length; i++) {
                                if (parts[i]) {
                                    sel.add(DeskEngine.SHOW_PARTS[i]);
                                }
                            }
                            CompoundTag blank = new CompoundTag();
                            new DeskEngine().save(blank, true);
                            engine.takeShow(blank, sel, false);
                            engine.editCount++;
                            engine.message = sel.isEmpty() ? "Nothing cleared" : "Cleared " + String.join(", ", sel);
                        } else {
                            takeShow(dialogShow, dialogVersion, dialogFor.equals("merge")); // OK
                        }
                    } else {
                        fileDialog = ""; // Cancel
                    }
                }
            }
            default -> fileDialog = "";
        }
    }

    /** File actions the keys asked for (Save As name typed, [Shift] & [Update], [Delete] / [Enter] in the browser). */
    private void fileRequests() {
        String r = engine.fileRequest;
        if (r.isEmpty()) {
            return;
        }
        engine.fileRequest = "";
        if (r.startsWith("SAVEAS\t")) {
            saveShow(r.substring(7));
            if (dialogFor.equals("new") || dialogFor.equals("open")) {
                if (!dialogFor.isEmpty() && fileDialog.isEmpty() && !engine.message.startsWith("Error")) {
                    nextDialog();
                }
            }
        } else if (r.startsWith("ADV\t")) {
            String[] a = r.split("\t", 3);
            String v = a.length > 2 ? a[2].trim() : "";
            try {
                switch (a[1]) {
                    case "start" -> opts.start = v.isEmpty() ? 0 : Integer.parseInt(v);
                    case "end" -> opts.end = v.isEmpty() ? 0 : Integer.parseInt(v);
                    default -> {
                        opts.lists.clear();
                        opts.lists.addAll(DeskEngine.parseNumbers(v));
                    }
                }
                engine.message = "Advanced: " + opts.toText();
            } catch (NumberFormatException x) {
                engine.message = "Error: type numbers";
            }
        } else if (r.equals("SAVE")) {
            if (showName.isEmpty()) {
                engine.labelTarget = "SHOWNAME";
                engine.labelBuf = "";
                engine.message = "Save As: type the show name, Enter";
            } else {
                saveShow(showName);
            }
        } else if (r.equals("DEL")) {
            java.util.List<FileRow> rows = fileRows();
            if (fileSel >= 0 && fileSel < rows.size() && (rows.get(fileSel).kind().equals("show") || rows.get(fileSel).kind().equals("ver"))) {
                deleteShow = rows.get(fileSel).show();
                deleteVersion = rows.get(fileSel).version();
                engine.message = "Delete " + deleteShow + (deleteVersion > 0 ? " (older version)" : "") + "? [Enter] confirms";
            }
        } else if (r.equals("ENTER") && !deleteShow.isEmpty() && level instanceof ServerLevel sl) {
            ShowStore.get(sl).delete(deleteShow, deleteVersion);
            engine.message = "Deleted " + deleteShow;
            deleteShow = "";
            fileSel = -1;
            refreshArchive();
        } else {
            deleteShow = "";
        }
    }

    /** Networks a player may send DMX on: public ones and those where they have the send role. */
    public static boolean maySend(ServerLevel sl, UUID id, net.minecraft.world.entity.player.Player p) {
        return dev.tonyd365.stagedesk.compat.Dmx.maySend(sl, id, p);
    }

    /** Opens (listing the player's networks) or closes the network dropdown. */
    public void toggleNetworks(net.minecraft.world.entity.player.Player p) {
        netOpen = !netOpen;
        netIds.clear();
        netNames.clear();
        if (netOpen && level instanceof ServerLevel sl) {
            for (var n : dev.tonyd365.stagedesk.compat.Dmx.sendable(sl, p)) {
                if (netIds.size() < 8) {
                    netIds.add(n.id());
                    netNames.add(n.name());
                }
            }
            engine.message = netIds.isEmpty() ? "No DMX network you can send on" : "Pick a DMX network";
        }
        changed();
    }

    /** Picks network {@code i} of the open list; the permission is checked here, never per tick. */
    public void pickNetwork(int i, net.minecraft.world.entity.player.Player p) {
        if (!netOpen || i >= netIds.size() || !(level instanceof ServerLevel sl)) {
            return;
        }
        var n = dev.tonyd365.stagedesk.compat.Dmx.get(sl, netIds.get(i));
        netOpen = false;
        if (n != null && maySend(sl, n.id(), p)) {
            setNetworkId(n.id());
            engine.message = "Output network: " + n.name();
        } else {
            engine.message = "Error: you can't send on that network";
        }
        changed();
    }

    /** The DMX bytes last sent (null before the first send). */
    public byte[] lastDmx() {
        return lastDmx;
    }

    /** Saves the change and sends the desk to the players watching it. */
    public void changed() {
        if (level != null && !level.isClientSide) {
            fileRequests();
        }
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** Fixtures on the output universe as seen from the desk: x, z (1/16 block, desk frame), channel; for the 3D View. */
    public int[] rig = new int[0];
    public int consumers, sends;

    public void serverTick() {
        ticks++;
        engine.dayTime(level.getDayTime());
        if (ticks % 40 == 0) {
            scanRig();
        }
        if (ticks % 2 == 0) {
            scanPlayers();
        }
        if (engine.tick() && (ticks % 4 == 0 || !engine.fading() && !engine.fx.active())) {
            changed();
        }
        byte[] dmx = engine.dmxGlide();
        if (lastDmx == null || !Arrays.equals(dmx, lastDmx) || ticks % 20 == 0) {
            send(dmx);
        }
    }

    /** The players are the trackables: their places feed the Focus Points (twenty times a second is plenty to follow a walker). */
    private void scanPlayers() {
        if (!(level instanceof ServerLevel sl)) {
            return;
        }
        java.util.List<java.util.UUID> ids = new java.util.ArrayList<>();
        java.util.List<String> names = new java.util.ArrayList<>();
        java.util.List<double[]> pos = new java.util.ArrayList<>();
        for (var pl : sl.players()) {
            if (pl.isSpectator()) {
                continue;
            }
            ids.add(pl.getUUID());
            names.add(pl.getGameProfile().getName());
            pos.add(new double[] {pl.getX(), pl.getY(), pl.getZ()});
        }
        var tr = engine.tracking;
        tr.players(ids, names, pos);
        tr.deskX = worldPosition.getX() + 0.5;
        tr.deskY = worldPosition.getY() + 0.5;
        tr.deskZ = worldPosition.getZ() + 0.5;
    }

    private void scanRig() {
        if (networkId == null || !(level instanceof ServerLevel sl)) {
            return;
        }
        var cs = dev.tonyd365.stagedesk.compat.Dmx.consumers(sl, networkId, engine.universe);
        java.util.List<Integer> r = new java.util.ArrayList<>();
        boolean worldMoved = false;
        consumers = cs == null ? 0 : cs.size();
        if (cs != null) {
            for (var c : java.util.List.copyOf(cs)) {
                if (c instanceof BlockEntity b) {
                    int ch = -1;
                    for (int i = 0; i < DeskEngine.CHANNELS; i++) {
                        if (engine.patch[i] == DeskEngine.absAddr(engine.universe + 1, dev.tonyd365.stagedesk.compat.Dmx.address(c))) {
                            ch = i;
                        }
                    }
                    r.add(b.getBlockPos().getX() - worldPosition.getX());
                    r.add(b.getBlockPos().getZ() - worldPosition.getZ());
                    r.add(ch);
                    if (ch >= 0) {
                        // where the fixture hangs and which way it faces (Pan 0): for the Focus Points
                        float yaw = 0;
                        var st = b.getBlockState();
                        if (st.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                            yaw = st.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
                        }
                        engine.tracking.fixture[ch] = new double[] {b.getBlockPos().getX() + 0.5, b.getBlockPos().getY() + 0.5, b.getBlockPos().getZ() + 0.5, yaw};
                        worldMoved |= engine.g5b.setWorld(ch, b.getBlockPos().getX() - worldPosition.getX(), b.getBlockPos().getY() - worldPosition.getY(),
                                b.getBlockPos().getZ() - worldPosition.getZ(), yaw);
                    }
                }
            }
        }
        int[] n = r.stream().mapToInt(Integer::intValue).toArray();
        if (!java.util.Arrays.equals(n, rig) || worldMoved) {
            rig = n;
            changed();
        }
    }

    private void send(byte[] dmx) {
        lastDmx = dmx;
        sends++;
        if (networkId == null || !(level instanceof ServerLevel sl)) {
            return;
        }
        if (dev.tonyd365.stagedesk.compat.Dmx.get(sl, networkId) == null) {
            return;
        }
        // one frame per universe; Theatrical returns null for a universe nothing is patched on
        boolean[] active = engine.activeUniverses();
        for (int u = 0; u < DeskEngine.UNIVERSES; u++) {
            // only the universes this desk patches (and one more frame after the last channel left)
            boolean was = sentUni[u];
            sentUni[u] = active[u];
            if (!active[u] && !was) {
                continue;
            }
            java.util.Collection<dev.imabad.theatrical.api.dmx.DMXConsumer> consumers = dev.tonyd365.stagedesk.compat.Dmx.consumers(sl, networkId, u);
            if (consumers != null) {
                byte[] frame = java.util.Arrays.copyOfRange(dmx, u * 512, u * 512 + 512);
                for (var c : java.util.List.copyOf(consumers)) {
                    c.consume(frame);
                }
            }
        }
    }

    /** Power off (the desk is broken or its chunk unloads): the Setup > System > Shutdown Macro runs. */
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide) {
            engine.g3.shutdown();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        engine.save(tag, true);
        if (networkId != null) {
            tag.putUUID("network", networkId);
        }
        tag.putString("netName", netName);
        tag.putInt("xPage", xPage);
        tag.putIntArray("tkPage", tkPage);
        tag.putIntArray("rig", rig);
        tag.putInt("consumers", consumers);
        // the archive belongs to the world: every desk shows what any desk saved
        refreshArchive();
        CompoundTag ar = new CompoundTag();
        archive.forEach((n, v) -> {
            net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
            v.forEach(ts -> l.add(net.minecraft.nbt.StringTag.valueOf(ts)));
            ar.put(n, l);
        });
        tag.put("archive", ar);
        tag.putString("showName", showName);
        tag.putString("fileUi", (fileOpen ? "1" : "0") + (fileMerge ? "1" : "0") + (fileClear ? "1" : "0") + (fileSetup ? "1" : "0") + "\t" + fileExpand + "\t" + fileSel + "\t" + fileDialog + "\t"
                + dialogFor + "\t" + dialogShow + "\t" + dialogVersion + "\t" + deleteShow + "\t" + opts.toText());
        byte[] pb = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            pb[i] = (byte) (parts[i] ? 1 : 0);
        }
        tag.putByteArray("fileParts", pb);
        tag.putBoolean("netOpen", netOpen);
        net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
        for (int i = 0; i < netIds.size(); i++) {
            CompoundTag c = new CompoundTag();
            c.putUUID("id", netIds.get(i));
            c.putString("name", netNames.get(i));
            l.add(c);
        }
        tag.put("netList", l);
    }

    /** Bumped each time the desk's data arrives or changes (the client redraws its kept picture then). */
    public int version;

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        version++;
        engine.load(tag);
        networkId = tag.hasUUID("network") ? tag.getUUID("network") : null;
        netName = tag.getString("netName");
        xPage = tag.getInt("xPage");
        int[] tp = tag.getIntArray("tkPage");
        System.arraycopy(tp, 0, tkPage, 0, Math.min(tp.length, tkPage.length));
        rig = tag.getIntArray("rig");
        consumers = tag.getInt("consumers");
        archive.clear();
        CompoundTag ar = tag.getCompound("archive");
        for (String n : ar.getAllKeys()) {
            java.util.List<String> v = new java.util.ArrayList<>();
            for (net.minecraft.nbt.Tag t : ar.getList(n, net.minecraft.nbt.Tag.TAG_STRING)) {
                v.add(t.getAsString());
            }
            archive.put(n, v);
        }
        showName = tag.getString("showName");
        String[] ui = tag.getString("fileUi").split("\t", -1);
        if (ui.length == 9) {
            opts = DeskEngine.ShowOpts.fromText(ui[8]);
        }
        if (ui.length >= 8) {
            fileOpen = ui[0].charAt(0) == '1';
            fileMerge = ui[0].charAt(1) == '1';
            fileClear = ui[0].length() > 2 && ui[0].charAt(2) == '1';
            fileSetup = ui[0].length() > 3 && ui[0].charAt(3) == '1';
            fileExpand = ui[1];
            fileSel = Integer.parseInt(ui[2]);
            fileDialog = ui[3];
            dialogFor = ui[4];
            dialogShow = ui[5];
            dialogVersion = Integer.parseInt(ui[6]);
            deleteShow = ui[7];
        }
        byte[] pb = tag.getByteArray("fileParts");
        for (int i = 0; i < parts.length && i < pb.length; i++) {
            parts[i] = pb[i] != 0;
        }
        netOpen = tag.getBoolean("netOpen");
        netIds.clear();
        netNames.clear();
        for (net.minecraft.nbt.Tag t : tag.getList("netList", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            netIds.add(c.getUUID("id"));
            netNames.add(c.getString("name"));
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
