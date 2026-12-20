package dev.tonyd365.stagedesk.desk;

import dev.tonyd365.stagedesk.StageDesk;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The StageDesk SD-1: four blocks wide, two deep. The front row carries the submaster faders,
 * playback and keypad; the back row the two touch screens. Everything is used by right-clicking it.
 */
public class DeskBlock extends BaseEntityBlock {

    /** Rows 0-2: the desk; row 3: the monitors' stands behind it; rows 4-5: the monitors, above row 3. */
    public static final int COLS = DeskLayout.BLOCKS, ROWS = 6; // desk (3 deep), stands, and two rows of monitor above them (the taller monitors)
    /** Blocks of depth under the deck (the deck is scaled up and takes three). */
    private static final int DESK_ROWS = 3;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty COL = IntegerProperty.create("col", 0, SdxLayout.COLS + 1);
    public static final IntegerProperty ROW = IntegerProperty.create("row", 0, SdxLayout.ROWS - 1);
    private static final VoxelShape FRONT = box(0, 0, 0, 16, DeskLayout.DECK, 16);
    private static final VoxelShape FULL = box(0, 0, 0, 16, 16, 16);
    /** Debounce of held right-click: player -> last control and time. */
    private static final Map<UUID, String> LAST = new HashMap<>();
    private static final Map<UUID, Long> LAST_T = new HashMap<>();
    private static final Map<UUID, Integer> DRAG_A = new HashMap<>();
    private static final Map<UUID, Long> DRAG_T = new HashMap<>();

    public DeskBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COL, 0).setValue(ROW, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, COL, ROW);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(ROW) <= 2 ? FRONT : FULL;
    }

    /** Blocks across (the SD-X is wider). */
    public int cols() {
        return COLS;
    }

    /** Rows of parts: desk (2), stands behind, then the monitors above them. */
    public int rows() {
        return ROWS;
    }

    private static int rows(BlockState s) {
        return s.getBlock() instanceof DeskBlock d ? d.rows() : ROWS;
    }

    private static int cols(BlockState s) {
        return s.getBlock() instanceof DeskBlock d ? d.cols() : COLS;
    }

    private static Direction right(Direction facing) {
        return facing.getCounterClockWise();
    }

    public static BlockPos mainPos(BlockState s, BlockPos pos) {
        Direction f = s.getValue(FACING);
        int r = s.getValue(ROW);
        return pos.relative(right(f), -s.getValue(COL)).relative(f.getOpposite(), -Math.min(r, DESK_ROWS)).below(Math.max(0, r - DESK_ROWS));
    }

    private static BlockPos partPos(BlockPos main, Direction f, int c, int r) {
        return main.relative(right(f), c).relative(f.getOpposite(), Math.min(r, DESK_ROWS)).above(Math.max(0, r - DESK_ROWS));
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction f = ctx.getHorizontalDirection().getOpposite();
        for (int c = 0; c < cols(); c++) {
            for (int r = 0; r < rows(); r++) {
                BlockPos p = partPos(ctx.getClickedPos(), f, c, r);
                if (!ctx.getLevel().getBlockState(p).canBeReplaced(ctx)) {
                    return null;
                }
            }
        }
        return defaultBlockState().setValue(FACING, f);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        place(level, pos, state);
        if (placer instanceof Player p && level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof DeskBlockEntity be) {
            be.setNetworkId(dev.tonyd365.stagedesk.compat.Dmx.defaultFor(sl, p));
        }
    }

    /** Places the other seven parts around the front-left block. */
    public static void place(Level level, BlockPos pos, BlockState state) {
        Direction f = state.getValue(FACING);
        for (int c = 0; c < cols(state); c++) {
            for (int r = 0; r < rows(state); r++) {
                if (c != 0 || r != 0) {
                    level.setBlock(partPos(pos, f, c, r), state.setValue(COL, c).setValue(ROW, r), 3);
                }
            }
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock())) {
            BlockPos main = mainPos(state, pos);
            Direction f = state.getValue(FACING);
            for (int c = 0; c < cols(state); c++) {
                for (int r = 0; r < rows(state); r++) {
                    BlockPos p = partPos(main, f, c, r);
                    if (!p.equals(pos) && level.getBlockState(p).is(this)) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 35);
                    }
                }
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(COL) == 0 && state.getValue(ROW) == 0 ? new DeskBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, StageDesk.DESK_BE, (l, p, s, be) -> be.serverTick());
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        Direction f = state.getValue(FACING);
        BlockPos main = mainPos(state, pos);
        if (!(level.getBlockEntity(main) instanceof DeskBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            bindWeb(sp, be);
        }
        DeskLayout.Hit h = hitFor(be, player);
        if (h == null || h.kind().equals("none")) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            click(be, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Whether the first block the look ray meets (within reach) is part of this desk, so nothing
     * stands between the eye and the control: no clicking through walls.
     */
    public static boolean inSight(DeskBlockEntity be, Level level, net.minecraft.world.phys.Vec3 eye, net.minecraft.world.phys.Vec3 look,
            @Nullable net.minecraft.world.entity.Entity who) {
        var end = eye.add(look.normalize().scale(REACH));
        BlockHitResult r = level.clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.OUTLINE,
                net.minecraft.world.level.ClipContext.Fluid.NONE, who));
        if (r.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
            return false;
        }
        BlockState s = level.getBlockState(r.getBlockPos());
        return s.getBlock() instanceof DeskBlock && mainPos(s, r.getBlockPos()).equals(be.getBlockPos());
    }

    /** Longest reach to any part of the desk (the monitors stand behind it, beyond normal block reach). */
    public static final double REACH = 8;

    /** A right-click on the desk by a player (from a block use, or the client's own desk ray): runs the control. */
    public static void click(DeskBlockEntity be, Player player) {
        click(be, player, player.getViewVector(1F));
    }

    /** As {@link #click(DeskBlockEntity, Player)}, aimed along {@code look} (the client's view when it clicked). */
    public static void click(DeskBlockEntity be, Player player, net.minecraft.world.phys.Vec3 look) {
        click(be, player, player.getEyePosition(), look, false);
    }

    public static void click(DeskBlockEntity be, Player player, net.minecraft.world.phys.Vec3 eye, net.minecraft.world.phys.Vec3 look) {
        click(be, player, eye, look, false);
    }

    /** A right-click on a tab opens the tab tools menu for it (Eos: right-click or double-click the tab in focus). */
    private static boolean contextMenu(DeskBlockEntity be, DeskLayout.Hit h) {
        DeskEngine e = be.engine;
        if (e.menuMon >= 0 || !(h.kind().equals("dtab") || h.kind().equals("dclose"))) {
            return false;
        }
        int m = h.index() / 32, i = h.index() % 32;
        e.displays.select(m, i);
        openMenu(e, m, i);
        return true;
    }

    static void openMenu(DeskEngine e, int m, int i) {
        e.menuMon = m;
        e.menuTab = i;
        e.menuSub = false;
    }

    /** Double-click on a tab: the last tab click (monitor * 32 + index) and its game time. */
    private static final Map<UUID, long[]> TAB_CLICK = new HashMap<>();

    /** As above, from {@code eye} (the screen view's camera in front of the monitors); {@code right} for the right button. */
    public static void click(DeskBlockEntity be, Player player, net.minecraft.world.phys.Vec3 eye, net.minecraft.world.phys.Vec3 look, boolean right) {
        if (!inSight(be, player.level(), eye, look, player)) {
            return;
        }
        DeskLayout.lastMonitor = -1;
        DeskLayout.Hit h = hitFor(be, eye, look);
        int mon = DeskLayout.lastMonitor;
        if (h == null || h.kind().equals("none") || player.distanceToSqr(be.getBlockPos().getCenter()) > (REACH + 4) * (REACH + 4)) {
            return;
        }
        if (player instanceof ServerPlayer sp) {
            bindWeb(sp, be);
        }
        activate(be, player, h, mon, right);
    }

    /** Runs a hit as a click of {@code player} (on monitor {@code mon}, -1 for the deck): focus, context menu, press, sound. */
    public static void activate(DeskBlockEntity be, Player player, DeskLayout.Hit h, int mon, boolean right) {
        activate(be, player, h, mon, right, true);
    }

    /**
     * As above; {@code debounce} false for the web page, whose clicks are deliberate: the double-tap guard counts game time,
     * which stands still while the game is paused (its window is in the background when the page is in use).
     */
    public static void activate(DeskBlockEntity be, Player player, DeskLayout.Hit h, int mon, boolean right, boolean debounce) {
        if (mon >= 0 && !be.engine.displays.tabs.get(mon).isEmpty()) {
            be.engine.displays.focus = mon; // a click on a monitor gives its front tab the focus
        }
        if (right && contextMenu(be, h)) {
            be.changed();
            return;
        }
        if (!debounce || press(player, be.getLevel().getGameTime(), h)) {
            apply(be, h, player);
            be.getLevel().playSound(null, be.getBlockPos(), SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.25F, 1.8F);
        }
    }

    // ---- web mirror: the desk each player's web page is bound to ----

    private static final Map<UUID, BlockPos> WEB = new HashMap<>();

    /** A normal in-game click on a desk (reach and sight as always) binds that player's web page to it. */
    public static void bindWeb(ServerPlayer sp, DeskBlockEntity be) {
        BlockPos pos = be.getBlockPos();
        if (!pos.equals(WEB.put(sp.getUUID(), pos))) {
            var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            buf.writeBlockPos(pos);
            dev.architectury.networking.NetworkManager.sendToPlayer(sp, StageDesk.WEB_BIND, buf);
        }
    }

    public static void unbindWeb(UUID who) {
        WEB.remove(who);
    }

    /** The desk the player's web page is bound to if it is {@code pos} (no distance or sight needed once bound). */
    public static boolean webBound(Player player, BlockPos pos) {
        return pos.equals(WEB.get(player.getUUID()));
    }

    /** The control at a point of a part of the desk: part 0 / 1 the monitors (x across, s up), 2 the deck (u across, depth). */
    public static DeskLayout.Hit webHit(DeskBlockEntity be, int part, double x, double y) {
        if (part < 2) {
            return DeskLayout.screen(DeskLayout.monitorU0(part) + x, y, be.engine);
        }
        int nets = be.netOpen ? be.netNames.size() : 0;
        return be.sdx() ? sdxFaders(be, SdxLayout.deck(x, y, nets)) : DeskLayout.deck(x, y, nets);
    }

    /** A click of the player's web page on a part of the desk it is bound to (the same action as an in-game click). */
    public static void webClick(DeskBlockEntity be, Player player, int part, double x, double y, int action) {
        DeskLayout.lastMonitor = -1;
        DeskLayout.Hit h = webHit(be, part, x, y);
        if (h == null || h.kind().equals("none")) {
            return;
        }
        if (action >= 2) {
            scroll(be, h, action == 2 ? 1 : -1);
        } else {
            if (player != null) {
                // a page click is never part of a drag: two quick clicks on tiles are two taps, not a Thru range
                DRAG_T.remove(player.getUUID());
                DRAG_A.remove(player.getUUID());
            }
            activate(be, player, h, part < 2 ? part : -1, action == 1, false);
        }
        pushNow(be, player);
    }

    /**
     * Sends the desk's state to the player at once. Changes normally travel with the chunk's next broadcast, which a paused game
     * never makes; the web page's clicks have to show even then.
     */
    public static void pushNow(DeskBlockEntity be, Player player) {
        if (player instanceof ServerPlayer sp && be.getLevel() != null && !be.getLevel().isClientSide) {
            sp.connection.send(be.getUpdatePacket());
        }
    }

    /** The control the player's crosshair is on (eye ray onto the monitors, else the deck). */
    public static DeskLayout.Hit hitFor(DeskBlockEntity be, Player player) {
        return hitFor(be, player.getEyePosition(), player.getViewVector(1F));
    }

    public static DeskLayout.Hit hitFor(DeskBlockEntity be, net.minecraft.world.phys.Vec3 eye, net.minecraft.world.phys.Vec3 look) {
        Direction f = be.getBlockState().getValue(FACING);
        BlockPos main = be.getBlockPos();
        double[] o = panel(f, eye.subtract(main.getX(), main.getY(), main.getZ()), true);
        double[] v = panel(f, look, false);
        int nets = be.netOpen ? be.netNames.size() : 0;
        if (!be.sdx()) {
            return DeskLayout.ray(o[0], o[1], o[2], v[0], v[1], v[2], be.engine, nets);
        }
        return sdxFaders(be, SdxLayout.ray(o[0], o[1], o[2], v[0], v[1], v[2], be.engine, nets));
    }

    private static DeskLayout.Hit sdxFaders(DeskBlockEntity be, DeskLayout.Hit h) {
        // the wing's ten faders stand for the engine faders on the current page
        return h != null && java.util.Set.of("fader", "select", "bump", "fscroll").contains(h.kind())
                ? new DeskLayout.Hit(h.kind(), SdxLayout.engineFader(be.xPage, h.index()), h.key(), h.value()) : h;
    }

    /** Whether the player looks at the desk's monitors. */
    public static boolean looksAtMonitor(DeskBlockEntity be, Player player) {
        Direction f = be.getBlockState().getValue(FACING);
        BlockPos main = be.getBlockPos();
        double[] o = panel(f, player.getEyePosition().subtract(main.getX(), main.getY(), main.getZ()), true);
        double[] v = panel(f, player.getViewVector(1F), false);
        return be.sdx() ? SdxLayout.onGlass(o[0], o[1], o[2], v[0], v[1], v[2]) : DeskLayout.onGlass(o[0], o[1], o[2], v[0], v[1], v[2]);
    }

    /** One notch of the mouse wheel on a control; false if the control doesn't scroll. */
    public static boolean scroll(DeskBlockEntity be, DeskLayout.Hit h, int dir) {
        DeskEngine e = be.engine;
        switch (h.kind()) {
            case "fader" -> e.handFader(h.index(), e.faderPos(h.index()) + 5 * dir);
            case "tpick", "tpscroll", "tpclose" -> e.pickScroll(-dir * 3);
            case "fswitch" -> e.faderMode = Math.floorMod(e.faderMode + dir, 5);
            case "vfpage", "vfbank" -> {
                for (int mm = 0; mm < e.displays.scroll.length; mm++) {
                    if (e.displays.current(mm) == Displays.FADERS) {
                        e.displays.scroll[mm] = Math.max(0, Math.min(DeskEngine.FADERS / 10 - 1, e.displays.scroll[mm] - dir));
                    }
                }
            }
            case "ciafile", "ciatree" -> e.ciaScroll = Math.max(0, Math.min(Math.max(0, be.fileRows().size() - DeskLayout.CIA_TREE_ROWS), e.ciaScroll - dir));
            case "fcpage", "fcfg" -> {
                for (int mm = 0; mm < e.displays.scroll.length; mm++) {
                    if (e.displays.current(mm) == Displays.FADERCFG) {
                        e.displays.scroll[mm] = Math.max(0, Math.min((DeskEngine.SUBS + 9) / 10 - 1, e.displays.scroll[mm] - dir));
                    }
                }
            }
            case "xpage" -> be.xPage = Math.floorMod(be.xPage + dir, DeskEngine.FADERS / SdxLayout.FADERS);
            case "fscroll" -> {
                return scroll(be, new DeskLayout.Hit("fader", h.index(), null, 0), dir);
            }
            case "master" -> e.setMaster(0, e.master + 5 * dir);
            case "rate" -> e.setMaster(1, e.masterB + 5 * dir);
            case "wheel" -> e.wheel(2 * dir);
            case "enc" -> e.encoder(h.index(), 2 * dir);
            case "mlwheel", "mlrail", "mlhome", "mlbtn", "mlset", "mlslide", "mltool", "mlall", "mlfold", "mlact" -> {
                // ML Controls: the wheel moves the first category block
                var pages = DeskLayout.mlPages(e);
                int at = Math.max(0, pages.indexOf(e.mlStart));
                if (!pages.isEmpty()) {
                    e.mlStart = pages.get(Math.max(0, Math.min(pages.size() - 1, at - dir)));
                }
            }
            case "drow", "dlist", "dopen" -> {
                // a browser row ("dopen") scrolls the list as well
                int m = h.kind().equals("dlist") ? h.index() : h.index() / 1000;
                dev.tonyd365.stagedesk.ui.Box list = dev.tonyd365.stagedesk.ui.Tabs.scrollList(e, m);
                if (list != null) {
                    // a list in the tab's box tree: its own count of rows decides how far it scrolls
                    e.displays.scroll[m] = Math.max(0, Math.min(list.maxScroll(), list.first - dir * 2));
                } else {
                    e.displays.scroll[m] = Math.max(0, e.displays.scroll[m] - dir * 2);
                    if (DeskLayout.gridScroll(e, m)) {
                        e.displays.scroll[m] = DeskLayout.gridTop(e, m);
                    }
                }
            }
            case "clib", "cgelw" -> {
                // the library list of the Color Picker, the gel list of the Gel Picker window
                int m = Integer.parseInt(h.key());
                dev.tonyd365.stagedesk.ui.Box list = dev.tonyd365.stagedesk.ui.Tabs.colorLibList(e, m);
                if (list == null) {
                    return false;
                }
                e.displays.scroll[m] = Math.max(0, Math.min(list.maxScroll(), list.first - dir));
            }
            case "grid", "lmove", "msedit", "msobj" -> {
                if (h.kind().equals("grid") && h.key() == null) {
                    return false;
                }
                int m = h.kind().equals("grid") ? Integer.parseInt(h.key()) : (int) h.value();
                e.displays.scroll[m] = DeskLayout.gridTop(e, m);
                e.displays.scroll[m] = Math.max(0, e.displays.scroll[m] - dir * 2);
                e.displays.scroll[m] = DeskLayout.gridTop(e, m);
            }
            default -> {
                return false;
            }
        }
        be.changed();
        return true;
    }

    /** A point (or direction) relative to the front-left block, as panel (u, depth, h) in 1/16 block. */
    /** The inverse of {@link #panel}: a panel point (u, d, h in pixels) or direction as a world offset from the main block. */
    public static net.minecraft.world.phys.Vec3 world(Direction f, double u, double d, double h, boolean point) {
        double ub = u / 16, db = d / 16, k = point ? 1 : 0, x, z;
        switch (f) {
            case SOUTH -> { x = ub; z = k - db; }
            case EAST -> { z = k - ub; x = k - db; }
            case WEST -> { z = ub; x = db; }
            default -> { x = k - ub; z = db; }
        }
        return new net.minecraft.world.phys.Vec3(x, h / 16, z);
    }

    public static double[] panelOf(Direction f, net.minecraft.world.phys.Vec3 w, boolean point) {
        return panel(f, w, point);
    }

    static double[] panel(Direction f, net.minecraft.world.phys.Vec3 w, boolean point) {
        double x = w.x, z = w.z, k = point ? 1 : 0, u, d;
        switch (f) {
            case SOUTH -> { u = x; d = k - z; }
            case EAST -> { u = k - z; d = k - x; }
            case WEST -> { u = z; d = x; }
            default -> { u = k - x; d = z; }
        }
        return new double[] {u * 16, d * 16, w.y * 16};
    }

    /** Held right-click repeats every 4 ticks: the same button only presses again after 6. */
    private static boolean press(Player p, long time, DeskLayout.Hit h) {
        if (h.kind().equals("fader") || h.kind().equals("fscroll") || h.kind().equals("master") || h.kind().equals("rate") || h.kind().equals("gm") || h.kind().equals("wheel") || h.kind().equals("enc")) {
            return true;
        }
        if ((h.flags() & dev.tonyd365.stagedesk.ui.Box.DRAG) != 0) {
            return true; // pads, charts and sliders follow a held button: every sample counts
        }
        // the value is part of the id: Max then Min of one strip a moment apart are two presses, not a double tap
        String id = h.kind() + h.index() + h.key() + h.value();
        Long t = LAST_T.get(p.getUUID());
        boolean again = id.equals(LAST.get(p.getUUID())) && t != null && time - t < 6;
        LAST.put(p.getUUID(), id);
        LAST_T.put(p.getUUID(), time);
        return !again;
    }

    public static void apply(DeskBlockEntity be, DeskLayout.Hit h) {
        apply(be, h, null);
    }

    public static void apply(DeskBlockEntity be, DeskLayout.Hit h, @Nullable Player player) {
        if (player != null) {
            // where the operator stands: Record Focus Point puts a point here
            be.engine.tracking.opX = player.getX();
            be.engine.tracking.opY = player.getY();
            be.engine.tracking.opZ = player.getZ();
            be.engine.tracking.opKnown = true;
        }
        if (h.kind().equals("net")) {
            be.toggleNetworks(player);
            return;
        }
        if (h.kind().equals("netpick")) {
            be.pickNetwork(h.index(), player);
            return;
        }
        DeskEngine e = be.engine;
        switch (h.kind()) {
            case "fader" -> e.handFader(h.index(), (int) Math.round(h.value()));
            case "fswitch" -> {
                e.faderMode = (e.faderMode + 1) % 5;
                e.message = "Faders: " + DeskEngine.FADER_MODES[e.faderMode];
            }
            case "xpage" -> {
                be.xPage = Math.floorMod(be.xPage + (int) h.value(), DeskEngine.FADERS / SdxLayout.FADERS);
                e.message = "Fader page " + (be.xPage + 1) + ": faders " + (be.xPage * SdxLayout.FADERS + 1) + "-" + (be.xPage + 1) * SdxLayout.FADERS;
            }
            case "fscroll" -> {
                scroll(be, new DeskLayout.Hit("fader", h.index(), null, 0), (int) Math.signum(h.value()));
                return;
            }
            case "target" -> e.directSelect(h.index() % 3, be.tkPage[h.index()] * 10 + (int) h.value());
            case "tkpage" -> {
                be.tkPage[h.index()] = Math.max(0, be.tkPage[h.index()] + (int) h.value());
                e.message = "Target bank " + (h.index() + 1) + ": items " + (be.tkPage[h.index()] * 10 + 1) + "-" + (be.tkPage[h.index()] + 1) * 10;
            }
            case "encstep" -> {
                e.encPage = Math.floorMod(e.encPage + (int) h.value(), DeskEngine.ENC_PAGES.length);
                e.encSub = 0;
            }
            case "master" -> e.setMaster(0, (int) Math.round(h.value()));
            case "rate" -> e.setMaster(1, (int) Math.round(h.value()));
            case "gm" -> e.grandMaster = (int) Math.round(h.value());
            case "wheel" -> e.wheel((int) h.value());
            case "select" -> {
                int sl = e.faderSlot(h.index());
                if (sl >= 0 && e.g5.faderLoad(sl)) {
                    be.changed(); // [Learn] & [Load], [Rate] & [Load], [Record] & [Load], [Stop Effect] & [Load]
                    return;
                }
                if (sl >= 0 && e.tokens.equals(java.util.List.of("LOAD"))) {
                    // T9: [Load] and an unmapped fader's button start a temporary list of presets and palettes
                    e.tokens.clear();
                    if (e.faderEmpty(sl)) {
                        e.startTempLoad(sl);
                    } else {
                        e.message = "Fader " + (sl + 1) + " is not empty";
                    }
                    be.changed();
                    return;
                }
                // S6 / T9: Sub n, or a palette, then the fader's Load: that content goes on the fader
                if (sl >= 0 && e.tokens.size() == 2 && (e.tokens.get(0).equals("SUB") || DeskEngine.palKind(e.tokens.get(0)) >= 0)) {
                    try {
                        if (e.loadFaderContent(sl, new java.util.ArrayList<>(e.tokens))) {
                            e.tokens.clear();
                        }
                    } catch (IllegalArgumentException ex) {
                        e.message = "Error: " + ex.getMessage();
                    }
                    be.changed();
                    return;
                }
                // [Off] / [Release] / {Man Override} then Load, [Shift] & Load, [Escape] & Load (Eos p.645)
                if (sl >= 0 && e.tokens.isEmpty() && e.faderLoadAction(sl)) {
                    be.changed();
                    return;
                }
                if (sl >= 0 && e.shift && e.faderMap[sl] != sl && e.fpb[sl] == null) {
                    e.shift = false;
                    e.faderMap[sl] = sl; // Shift & Load takes the loaded content off the fader again
                    e.message = "Fader " + (sl + 1) + " back to its own sub";
                    be.changed();
                    return;
                }
                // [Cue] n [/] then the fader's Load (select) button: cue list n on that fader (Eos playback fader)
                if (sl >= 0 && e.tokens.size() >= 3 && e.tokens.get(0).equals("CUE") && e.tokens.contains("SLASH")) {
                    int listNo = (int) Double.parseDouble(e.tokens.get(1));
                    e.tokens.clear();
                    e.loadFader(sl, listNo);
                    be.changed();
                    return;
                }
                // Record Cue, then a fader's Load: cue 1 of the next free list, loaded on that fader
                if (sl >= 0 && e.tokens.equals(java.util.List.of("REC", "CUE"))) {
                    e.recordCueLoad(sl);
                    be.changed();
                    return;
                }
                if (sl >= 0 && e.fpb[sl] != null) {
                    // a cue list fader: Shift & Load releases it; otherwise button B (Stop/Back unless set otherwise)
                    if (e.shift) {
                        e.shift = false;
                        e.unloadFader(sl);
                    } else {
                        e.faderButton(sl, 1);
                    }
                    be.changed();
                    return;
                }
                // Record, then a fader's select button: records the stage into that fader
                if (e.tokens.equals(java.util.List.of("REC")) && e.faderSub(h.index()) >= 0) {
                    e.tokens.add("SUB");
                    e.tokens.add(Integer.toString(e.faderSub(h.index()) + 1));
                    e.key("ENTER");
                    be.changed();
                    return;
                }
                int ch = e.faderChannel(h.index());
                if (ch >= 0) {
                    e.tokens.clear();
                    e.tapChannel(ch);
                } else if (e.faderSub(h.index()) >= 0) {
                    e.selectSub(e.faderSub(h.index()));
                }
            }
            case "bump" -> {
                if (e.g5.faderBump(h.index())) {
                    be.changed(); // [Update] & [Sub Bump]
                    return;
                }
                if (e.g3.pageSubsBump(h.index())) {
                    be.changed(); // {Page Subs}: the bump button picks the fader page
                    return;
                }
                int ch = e.faderChannel(h.index());
                int sl = e.faderSlot(h.index());
                if (ch < 0 && sl >= 0 && e.fpb[sl] != null) {
                    e.faderButton(sl, 0); // a cue list fader: button A (Go unless set otherwise)
                } else if (ch >= 0) {
                    e.chanFlash[ch] = !e.chanFlash[ch];
                } else if (e.faderSub(h.index()) >= 0) {
                    e.subButton(e.faderSub(h.index()));
                }
            }
            case "grid" -> {
                if (h.index() >= 1000) {
                    e.g5b.touchCell(h.index() % 1000, h.index() / 1000);
                    break;
                }
                e.g5b.clearCells();
                // tap selects; holding right-click across tiles drags a range
                Long dt = player == null ? null : DRAG_T.get(player.getUUID());
                long now = be.getLevel() == null ? 0 : be.getLevel().getGameTime();
                if (dt != null && now - dt <= 6 && DRAG_A.containsKey(player.getUUID())) {
                    e.touchRange(DRAG_A.get(player.getUUID()), h.index());
                } else {
                    e.touchChannel(h.index());
                    if (player != null) {
                        DRAG_A.put(player.getUUID(), h.index());
                    }
                }
                if (player != null) {
                    DRAG_T.put(player.getUUID(), now);
                }
            }
            case "dtab" -> {
                long now = be.getLevel() == null ? 0 : be.getLevel().getGameTime();
                long[] last = player == null ? null : TAB_CLICK.get(player.getUUID());
                e.displays.select(h.index() / 32, h.index() % 32);
                if (last != null && last[0] == h.index() && now - last[1] <= 8) {
                    // double-click on the tab in focus: the tab tools menu
                    openMenu(e, h.index() / 32, h.index() % 32);
                    TAB_CLICK.remove(player.getUUID());
                } else if (player != null) {
                    TAB_CLICK.put(player.getUUID(), new long[] {h.index(), now});
                }
            }
            case "dgear" -> openMenu(e, h.index(), e.displays.active[h.index()]);
            case "dclose" -> {
                int m = h.index() / 32, i = h.index() % 32;
                if (i < e.displays.tabs.get(m).size() && Displays.closable(e.displays.tabs.get(m).get(i))) {
                    e.displays.close(m, i);
                }
            }
            case "dplus" -> e.displays.open(h.index(), Displays.BROWSER);
            case "mspan" -> {
                int m = (int) h.value(), vc = DeskLayout.sheetCols(e, m);
                e.displays.panX[m] = Math.max(0, Math.min(DeskLayout.SHEET_COLS - vc, e.displays.panX[m] + h.index()));
            }
            case "dstype" -> e.dsChoose = h.index(); // Eos: the bank's header opens the row of category buttons
            case "dspick" -> {
                if (e.dsChoose >= 0 && e.dsChoose < 3) {
                    e.dsBanks[e.dsChoose] = h.index();
                    e.dsPage[e.dsChoose] = 0;
                }
                e.dsChoose = -1;
            }
            case "dsclose" -> e.dsChoose = -1;
            case "vfpage", "vfbank" -> {
                // Virtual Faders: which ten of the page's faders show
                for (int mm = 0; mm < e.displays.scroll.length; mm++) {
                    if (e.displays.current(mm) == Displays.FADERS) {
                        int v = h.kind().equals("vfbank") ? h.index() : e.displays.scroll[mm] + h.index();
                        e.displays.scroll[mm] = Math.max(0, Math.min(DeskEngine.FADERS / 10 - 1, v));
                    }
                }
            }
            case "fcpage" -> {
                int pages = (DeskEngine.SUBS + 9) / 10, m = h.index() == 0 ? 0 : -1;
                for (int mm = 0; mm < e.displays.scroll.length; mm++) {
                    if (e.displays.current(mm) == Displays.FADERCFG) {
                        e.displays.scroll[mm] = Math.max(0, Math.min(pages - 1, e.displays.scroll[mm] + h.index()));
                    }
                }
            }
            case "fcfg" -> {
                // Fader Configuration card: the same edits as the old table's columns
                int sub = h.index() / 10;
                switch (h.index() % 10) {
                    case 0 -> e.selectSub(sub);
                    case 1 -> e.subInhibit[sub] = !e.subInhibit[sub];
                    case 3 -> e.assignSub(sub);
                    case 4 -> e.cycleFader(sub, 0);
                    case 5 -> e.cycleFader(sub, -1);
                    case 6 -> e.cycleFader(sub, -2);
                    case 7 -> e.subBumpMode[sub] = (e.subBumpMode[sub] + 1) % DeskEngine.SUB_BTN.length;
                    default -> e.selectSub(sub);
                }
            }
            case "dspage" -> {
                int b = h.index() / 2;
                e.dsPage[b] = Math.max(0, e.dsPage[b] + (h.index() % 2 == 0 ? -1 : 1));
            }
            case "dsbtn" -> e.directSelect(h.index() / 1000, h.index() % 1000);
            case "homepart" -> e.displays.home = h.index();
            case "homeopt" -> {
                switch (h.index()) {
                    case 0 -> e.displays.closeAllTabs();
                    case 1 -> e.displays.resetWorkspace();
                    case 2 -> e.displays.resetAll();
                    default -> e.displays.swapMonitors();
                }
                e.syncMode();
            }
            case "homesnaprec" -> e.displays.recordMonSnap((int) h.value());
            case "homesnap" -> {
                e.displays.applyMonSnap((int) h.value(), h.index());
                e.syncMode();
            }
            case "homews" -> {
                e.displays.switchWorkspace(h.index());
                e.syncMode();
            }
            case "aboutsec" -> {
                e.aboutSection = h.index();
                e.aboutMode = "";
                e.displays.scroll[(int) h.value()] = 0;
            }
            case "aboutlink" -> {
                e.aboutLink = !e.aboutLink;
                e.message = "About: " + (e.aboutLink ? "linked to the command line" : "not linked");
            }
            case "aboutsize" -> e.aboutSize = (e.aboutSize + 1) % 3;
            case "outcell" -> e.outputPick(h.index());
            case "outuni" -> e.outputUniverse(h.index());
            case "outfollow" -> e.outFollow = !e.outFollow;
            case "outabout" -> {
                // {About}: the console's About for the address picked
                int a = e.outputAddress(), ch = a > 0 ? e.channelAt(e.universe * 512 + a) : -1;
                if (ch >= 0) {
                    e.aboutCh = ch;
                    e.aboutTarget = "";
                    e.displays.open(1, Displays.ABOUT);
                } else {
                    e.message = "Pick a patched address first";
                }
            }
            case "dscustom" -> e.directCustom(h.index());
            case "psdtime" -> {
                e.psdCountdown = !e.psdCountdown;
                e.message = "PSD time: " + (e.psdCountdown ? "counting down" : "counting up");
            }
            case "psdpage" -> e.psdFaderPage = Math.floorMod(e.psdFaderPage + h.index(), 4);
            case "qa" -> {
                e.displays.togglePop(h.index() / 10, h.index() % 10);
                if (e.displays.pop[h.index() / 10] == Displays.SHEET && e.popupMagic > 0 && e.msNumbers().contains(e.popupMagic)) {
                    e.msSwitch(e.popupMagic); // Setup > Popup Magic Sheet
                }
                e.syncMode();
            }
            case "dopen" -> {
                int m = h.index() / 1000, tab = h.index() % 1000;
                if (e.replaceTab >= 0 && e.replaceTab / 32 == m && e.replaceTab % 32 < e.displays.tabs.get(m).size()) {
                    // Replace Tab: the chosen display takes the old tab's place
                    e.displays.tabs.get(m).remove(Integer.valueOf(Displays.BROWSER));
                    int i = Math.min(e.replaceTab % 32, e.displays.tabs.get(m).size() - 1);
                    e.displays.tabs.get(m).set(i, tab);
                    e.displays.active[m] = i;
                    e.replaceTab = -1;
                } else {
                    e.displays.open(m, tab);
                }
            }
            case "menu" -> e.menuPick(h.key());
            case "tpick" -> e.pickType(h.index());
            case "tpscroll" -> e.pickScroll((int) h.value() * (DeskEngine.PICK_ROWS - 1));
            case "tpclose" -> e.pickMon = -1;
            case "menuclose" -> {
                e.menuMon = -1;
                e.menuSub = false;
            }
            case "drow" -> {
                int m = h.index() / 1000, row = h.index() % 1000;
                if (e.displays.current(m) == Displays.PATCH && h.value() >= DeskLayout.TYPE_X0 && h.value() < DeskLayout.TYPE_X1
                        && e.patchRowChannel(row) >= 0) {
                    int[] pa = e.patchByAddress ? e.partAt(e.universe * 512 + row + 1) : null;
                    if (pa != null) {
                        // a part's address: pick that part's type
                        e.openTypePick(m, pa[0], pa[1]);
                        return;
                    }
                    e.openTypePick(m, e.patchRowChannel(row), 0);
                } else if (e.displays.current(m) == Displays.FILE) {
                    be.fileTap(row, h.value());
                } else if (e.displays.current(m) == Displays.HISTORY) {
                    e.historyTap(row);
                } else {
                    int fr = row;
                    if (e.displays.current(m) == Displays.CHANNELS) {
                        // the Live table: taps add and take out single channels (a range is a drag, or Shift)
                        listRow(e, m, fr, h.value());
                        be.changed();
                        return;
                    }
                    e.rowClick(m, e.displays.current(m), row, h.value(), System.currentTimeMillis(), () -> listRow(e, m, fr, h.value()));
                }
            }
            case "cpick" -> e.pickXY(h.index() / 10000 / 10000.0, h.index() % 10000 / 10000.0);
            case "cbright" -> {
                float[] c = e.pickerRgb();
                float m = Math.max(1, Math.max(c[0], Math.max(c[1], c[2])));
                e.cpBright = (int) Math.round(h.value());
                e.setColor(c[0] * 100 / m, c[1] * 100 / m, c[2] * 100 / m);
            }
            case "cspace" -> e.cpSpace = h.index();
            case "cwheel" -> e.pickHS(h.index() / 10.0, h.value());
            case "ccomp" -> e.pickComp(h.index() / 10, h.index() % 10, h.value());
            case "cgamut" -> e.cpGamut = e.cpGamut == h.index() ? -1 : h.index();
            case "ctool" -> {
                switch (h.index()) {
                    case 0 -> {
                        float[] c = e.pickerRgb();
                        float m = Math.max(1, Math.max(c[0], Math.max(c[1], c[2])));
                        e.cpBright = 100;
                        e.setColor(c[0] * 100 / m, c[1] * 100 / m, c[2] * 100 / m);
                    }
                    case 1 -> e.cpSort = e.cpSort == 1 ? 0 : 1;
                    case 2 -> e.cpSort = e.cpSort == 2 ? 0 : 2;
                    case 3 -> e.cpCone = !e.cpCone;
                    case 5 -> e.cpSort = e.cpSort == 3 ? 0 : 3;
                    case 6 -> {
                        e.cpMatch = (e.cpMatch + 1) % ColorPicker.MATCH.length;
                        e.message = "Gel match: " + ColorPicker.MATCH[e.cpMatch];
                    }
                    case 7 -> e.gelWin = true;
                    default -> e.cpLib = e.cpLib == -2 ? -1 : -2;
                }
            }
            case "gellib" -> {
                e.gelLib = h.index();
                e.displays.scroll[0] = e.displays.scroll[1] = 0;
            }
            case "gelfind" -> e.gelFindKey();
            case "gelmatch" -> {
                e.cpMatch = (e.cpMatch + 1) % ColorPicker.MATCH.length;
                e.message = "Gel match: " + ColorPicker.MATCH[e.cpMatch];
            }
            case "gelclose" -> e.gelWin = false;
            case "ctint" -> e.tint(h.index() / 2, h.index() % 2 == 0 ? -1 : 1);
            case "chold" -> e.holdToggle();
            case "cspec" -> e.spectrumSet(h.index(), h.value());
            case "cgelw" -> e.gelPick(h.index());
            case "clib" -> e.cpLib = e.cpLib == h.index() ? -1 : h.index();
            case "cgel" -> {
                var gels = e.gels();
                if (h.index() < gels.size()) {
                    var g = gels.get(h.index());
                    e.pickGel(g);
                    e.message = "Gel " + g.name();
                }
            }
            case "cfield" -> {
                float[] c = e.pickerRgb();
                double[] xy = ColorPicker.xy(c[0] / 100.0, c[1] / 100.0, c[2] / 100.0);
                switch (h.index()) {
                    case 0 -> {
                        float m = Math.max(1, Math.max(c[0], Math.max(c[1], c[2])));
                        e.cpBright = (int) Math.round(h.value() * 100);
                        e.setColor(c[0] * 100 / m, c[1] * 100 / m, c[2] * 100 / m);
                    }
                    case 1 -> e.pickXY(h.value() * ColorPicker.XMAX, xy[1]);
                    default -> e.pickXY(xy[0], h.value() * ColorPicker.YMAX);
                }
            }
            case "encpage" -> {
                e.encKey(h.index());
                e.ciaEnc = true; // Eos: a category shows the encoders in the CIA
            }
            case "ciacat" -> {
                e.encKey(h.index());
                e.ciaEnc = true;
            }
            case "ciabrowse" -> e.ciaEnc = false;
            case "ciafile" -> {
                be.fileTap(h.index(), h.value());
                if (!be.fileDialog.isEmpty()) {
                    e.displays.openCia(); // the dialog shows on monitor 2's display, as the Browser tab
                }
            }
            case "mlwheel" -> { }
            case "mlfold" -> e.mlFold ^= 1 << h.index();
            case "mlrail" -> {
                e.mlStart = h.index();
                e.encPage = h.index();
                e.encSub = 0;
            }
            case "mlhome" -> {
                if (h.index() < 0) {
                    e.fixtureAction("HOME");
                    e.setParam(DeskEngine.INT, 0);
                } else if (h.index() == 0) {
                    e.setParam(DeskEngine.INT, 0);
                } else {
                    e.homePage(h.index());
                }
            }
            case "mlall" -> e.mlAllNps = !e.mlAllNps;
            case "mlbtn" -> e.mlButton(h.key());
            case "mlset", "mlslide" -> e.setParam(h.index(), (int) h.value());
            case "mltool" -> e.mlTool(h.index(), (int) h.value() / 1000 / 1000.0, (int) h.value() % 1000 / 1000.0);
            case "enc" -> {
                if (h.value() != 0) {
                    e.encoder(h.index(), (int) h.value());
                }
            }
            case "encbtn" -> e.encButton(h.index() / 8, h.index() % 8);
            case "ciaparam" -> e.key("PARAM" + h.index());
            case "catfold" -> e.foldCategory(h.index());
            case "parhide" -> e.g4.toggleHidden(h.index());
            case "ledit" -> {
                e.layoutEdit = !e.layoutEdit;
                e.msPick = -1;
                e.message = e.layoutEdit ? "Magic Sheet edit: type an object (Group 5, CP 3, Macro 1, Cue 4) or Label and tap a cell; tap an object to move it"
                        : "Magic Sheet edit off";
            }
            case "frame" -> e.displays.focusFrame((int) h.value(), h.index());
            case "a3dsel" -> e.g5b.a3dSelect(h.index());
            case "a3dfloor" -> e.g5b.aimFloor(h.index() / 10.0, h.value() / 10.0);
            case "a3dcam" -> e.g5b.camera(h.index());
            case "msedit" -> e.msEdit(h.index());
            case "msobj" -> e.msTap(h.index());
            case "lmove" -> e.moveToCell("pix".equals(h.key()) ? e.pixCell : e.sheetCell, h.index());
            case "cue" -> {
                e.tapCue(h.index());
            }
            default -> e.key(h.key());
        }
        e.syncMode();
        be.changed();
    }

    /** A tap on a row of a list display puts that item on the command line. */
    private static void listRow(DeskEngine e, int m, int row, double col) {
        if (!e.g5.inCell) {
            return; // Setup > Device > Displays {In-Cell Editing} off: the cells of a display are not clickable
        }
        switch (e.displays.current(m)) {
            case Displays.ABOUT -> {
                if (e.aboutCh >= 0 && e.aboutSection == 0 && e.aboutMode.isEmpty()) {
                    // About Channel, Current Value: a parameter row puts that parameter on the command line
                    int r = 0;
                    for (int q = 0; q < DeskEngine.NP; q++) {
                        if (e.fixture(e.aboutCh).has(q) && r++ == row) {
                            e.key("PARAM" + q);
                        }
                    }
                }
                if (e.aboutCh >= 0 && e.aboutSection == 6 && e.aboutMode.isEmpty()) {
                    // Lamp Controls: the action tapped goes to the selection
                    String[] acts = {"HOME", "CENTER", "WHITE", "FLIP"};
                    if (row >= 1 && row <= acts.length) {
                        e.fixtureAction(acts[row - 1]);
                    }
                }
                if (e.aboutTarget.startsWith("SUB ") && e.aboutCh < 0) {
                    int sn = Integer.parseInt(e.aboutTarget.substring(4)) - 1;
                    if (row == 3) {
                        if (e.recFilter != 0 && e.selection.length == 0) {
                            e.g4.tapParamFilter(true, sn);
                        } else {
                            e.g4.tapChanFilter(true, sn);
                        }
                    }
                }
                if (e.aboutTarget.startsWith("LIST ")) {
                    int l = Integer.parseInt(e.aboutTarget.substring(5));
                    switch (row) {
                        case 2 -> e.cycleListCfg(l, DeskEngine.LC_PRI);
                        case 3 -> e.cycleListCfg(l, -1);
                        case 4 -> e.cycleListCfg(l, DeskEngine.LC_BACK);
                        case 5 -> e.cycleListCfg(l, DeskEngine.LC_GO);
                        case 6 -> e.cycleListCfg(l, DeskEngine.LC_STOMP);
                        case 7 -> e.cycleListCfg(l, DeskEngine.LC_MASTER);
                        case 8 -> e.toggleListProp(l, DeskEngine.L_ASSERT);
                        case 9 -> e.toggleListProp(l, DeskEngine.L_HTP);
                        case 10 -> e.g3.togglePhantom(l);
                        case 11 -> e.g3.cycleBgPriority(l);
                        case 12 -> e.toggleListProp(l, Gap3.L_OOS);
                        case 13, 14, 15, 16 -> e.g4.toggleExcl(l, Gap4.X_BITS[row - 13]);
                        case 17 -> {
                            if (e.recFilter != 0 && e.selection.length == 0) {
                                e.g4.tapParamFilter(false, l); // no channels picked: the parameters of the Filter keys
                            } else {
                                e.g4.tapChanFilter(false, l);
                            }
                        }
                        default -> { }
                    }
                }
            }
            case Displays.SUBS -> {
                if (row < DeskEngine.SUBS) {
                    if (col >= 37) {
                        e.cycleSubProp(row, col >= 43.5 ? 5 : col >= 41 ? 4 : col >= 39.4 ? 3 : 2);
                    } else if (col >= 35) {
                        e.cycleSubProp(row, 1);
                    } else if (col >= 12.5 && col < 17.5) {
                        e.cycleSubProp(row, 0);
                    } else {
                        e.selectSub(row);
                    }
                }
            }
            case Displays.PATCH -> {
                if (row < (e.displays.current(m) == Displays.PATCH ? (e.patchByAddress ? 512 : DeskEngine.CHANNELS) : DeskEngine.SUBS)) {
                    if (e.displays.current(m) == Displays.PATCH) {
                        if (e.patchRowChannel(row) >= 0) {
                            e.tapChannel(e.patchRowChannel(row));
                        }
                    } else {
                        e.selectSub(row);
                    }
                }
            }
            case Displays.EFFECTS -> {
                var keys = new java.util.ArrayList<>(e.fx.effects.keySet());
                keys.removeIf(Effects::isTrack);
                if (e.fxEdit >= 0 && e.fx.effects.containsKey(e.fxEdit)) {
                    fxTap(e, row, col);
                } else if (row < keys.size()) {
                    int n = keys.get(row);
                    Effects.Effect fx = e.fx.effects.get(n);
                    // Effect List (Eos effect editor fields): a tap on a field steps its value
                    double[] x = DeskLayout.FX_COLS;
                    int f = 0;
                    while (f + 1 < x.length && col >= x[f + 1]) {
                        f++;
                    }
                    switch (DeskLayout.FX_FIELD[f]) {
                        case 0 -> {
                            e.tokens.add("EFFECT");
                            e.tokens.add(Integer.toString(n));
                        }
                        case 1 -> {
                            e.labelTarget = "EFFECT " + n;
                            e.labelBuf = fx.label;
                        }
                        case 2 -> fx.type = (fx.type + 1) % Effects.TYPES.length;
                        case 3 -> {
                            if (Effects.relative(fx.type)) {
                                fx.pattern = (fx.pattern + 1) % Effects.PATTERNS.length;
                            } else {
                                fx.steps = fx.steps >= 8 ? 2 : fx.steps + 1;
                            }
                        }
                        case 4 -> fx.param = (fx.param + 1) % Effects.PARAMS.length;
                        case 5 -> fx.size = fx.size >= 200 ? 25 : fx.size + 25;
                        case 6 -> {
                            fx.cycle = fx.cycle >= 600 ? 5 : fx.cycle * 2;
                            fx.bpm = 0; // Eos: editing the cycle time removes the BPM
                        }
                        case 7 -> fx.entry = (fx.entry + 1) % Effects.ENTRY.length;
                        case 8 -> fx.exit = (fx.exit + 1) % Effects.EXIT.length;
                        case 9 -> fx.grouping = (fx.grouping + 1) % 5;
                        case 10 -> fx.trail = fx.trail < 0 ? 0 : fx.trail >= 200 ? -1 : fx.trail + 50;
                        case 11 -> {
                            int[] seq = {0, Effects.BOUNCE, Effects.REVERSE, Effects.POSITIVE, Effects.NEGATIVE, Effects.RANDOM_GROUP,
                                Effects.BOUNCE | Effects.REVERSE, Effects.RANDOM_RATE, Effects.CONTINUOUS, Effects.REPEAT_ON_GO,
                                Effects.CONTINUOUS | Effects.REPEAT_ON_GO, Effects.BUILD, Effects.BREAK_MODE, Effects.BOUNCE_CHANNELS, Effects.FORWARD,
                                Effects.BUILD | Effects.BREAK_MODE};
                            int i = 0;
                            while (i < seq.length && seq[i] != fx.attrs) {
                                i++;
                            }
                            fx.attrs = seq[(i + 1) % seq.length];
                        }
                        default -> fx.cycles = fx.cycles >= 8 ? 0 : fx.cycles + 1;
                    }
                }
            }
            case Displays.CHANNELS -> {
                if (e.blind && e.format) {
                    e.g4.sheetPick(row, col, e.g4.sheetFirst(e.displays.scroll[m]));
                    return;
                }
                int[] shown = e.flexiChans();
                if (row < shown.length) {
                    e.touchChannel(shown[row]);
                }
            }
            case Displays.PARK -> {
                int k = 0;
                for (int ch = 0; ch < DeskEngine.CHANNELS; ch++) {
                    if ((e.parked[ch] >= 0 || e.parkScale[ch] >= 0 || e.parkP[ch] != 0) && k++ == row) {
                        e.parkP[ch] = 0;
                        e.parked[ch] = -1;
                        e.parkScale[ch] = -1;
                        e.message = "Chan " + (ch + 1) + " unparked";
                        return;
                    }
                }
                // past the header row: the parked addresses
                int ai = row - k - 1;
                if (ai >= 0 && ai < e.parkedAddr.size()) {
                    int a = new java.util.ArrayList<>(e.parkedAddr.keySet()).get(ai);
                    e.parkedAddr.remove(a);
                    e.message = "Address " + a + " unparked";
                }
            }
            case Displays.INUSE -> {
                int k = 0;
                for (int ch = 0; ch < DeskEngine.CHANNELS; ch++) {
                    if (Math.round(e.output(ch)) > 0 && k++ == row) {
                        e.tokens.clear();
                        e.tapChannel(ch);
                    }
                }
            }
            case Displays.FOCUSPTS -> {
                var keys = new java.util.ArrayList<>(e.tracking.points.keySet());
                if (row < keys.size()) {
                    e.tracking.cur = keys.get(row);
                    e.tokens.clear();
                    e.tokens.add("FOCUSPT");
                    e.tokens.add(Integer.toString(keys.get(row)));
                    e.message = "Focus Point " + keys.get(row) + ": " + e.tracking.describe(keys.get(row)) + " (Enter points the selected channels at it)";
                }
            }
            case Displays.TRACKABLES -> {
                var keys = new java.util.ArrayList<>(e.tracking.trackables.keySet());
                if (row < keys.size() && e.tracking.points.containsKey(e.tracking.cur)) {
                    // a tap links the current Focus Point to that player
                    var p = e.tracking.points.get(e.tracking.cur);
                    p.track = keys.get(row);
                    e.message = "Focus Point " + e.tracking.cur + ": " + e.tracking.describe(e.tracking.cur);
                } else if (row < keys.size()) {
                    e.message = "Make a Focus Point first (Focus Point 1 Enter), then tap the player to follow";
                }
            }
            case Displays.SNAPSHOTS -> {
                if (row < 3) {
                    int n = e.snapshots.isEmpty() ? 1 : e.snapshots.lastKey() + 1;
                    CompoundTag t = new CompoundTag();
                    e.displays.save(t);
                    int mask = row == 0 ? 3 : row;
                    if (mask != 3) {
                        t.putInt("sMons", mask);
                    }
                    e.snapshots.put(n, t);
                    e.message = "Snapshot " + n + " recorded" + (mask == 3 ? "" : " (monitor " + mask + " only)");
                } else {
                    row -= 2;
                    var keys = new java.util.ArrayList<>(e.snapshots.keySet());
                    if (row - 1 < keys.size() && col >= 14) {
                        // a tap on an element column switches that element of the snapshot on or off
                        int ci = col < 20 ? 1 : col < 27 ? 2 : col < 35 ? 3 : 0;
                        e.tokens.clear();
                        e.tokens.addAll(java.util.List.of("SNAPSHOT", Integer.toString(keys.get(row - 1)), java.util.List.of("SNMON", "SNFAD", "SNENC", "SNDS").get(ci)));
                        e.key("ENTER");
                    } else if (row - 1 < keys.size()) {
                        e.recallSnapshot(e.snapshots.get(keys.get(row - 1)));
                        e.message = "Snapshot " + keys.get(row - 1);
                    }
                }
            }
            case Displays.MACROS -> {
                var keys = new java.util.ArrayList<>(e.macros.keySet());
                if (e.macroEdit >= 0) {
                    // the macro editor: a tap puts the cursor on that step
                    e.macroCursor = Math.min(row, e.macros.getOrDefault(e.macroEdit, java.util.List.of()).size());
                } else if (row < keys.size() && col >= 15) {
                    // a tap on the contents opens the Macro Editor
                    e.macroEdit = keys.get(row);
                    e.macroCursor = e.macros.get(e.macroEdit).size();
                    e.message = "Macro Editor: keys go in at the cursor; Done to finish";
                } else if (row < keys.size()) {
                    e.tokens.clear();
                    e.tokens.add("MACRO");
                    e.tokens.add(Integer.toString(keys.get(row)));
                    e.key("ENTER");
                }
            }
            case Displays.CURVES -> {
                if (e.curveEdit >= 0 && e.curves.containsKey(e.curveEdit)) {
                    // a tap on a point of the curve raises it by 10 (wraps to 0)
                    var cv = e.curves.get(e.curveEdit);
                    if (row < cv.pts.length) {
                        cv.pts[row] = (cv.pts[row] + 10) % 110;
                        e.message = "Curve " + e.curveEdit + " point " + (row + 1) + " = " + cv.pts[row] + "%";
                    }
                } else if (row >= DeskEngine.CURVES.length && row - DeskEngine.CURVES.length < e.curves.size()) {
                    int n = new java.util.ArrayList<>(e.curves.keySet()).get(row - DeskEngine.CURVES.length);
                    if (e.selection.length == 0) {
                        e.curveEdit = n;
                        e.softPage = 0;
                        e.syncMode();
                        e.message = "Curve " + n + ": Draw p At v, Form, Points, Stepped, Interpolated (Done to leave)";
                    } else {
                        for (int ch : e.selection) {
                            e.curve[ch] = 1000 + n;
                        }
                        e.message = "Curve " + n + ": " + e.selection.length + " ch";
                    }
                } else if (row == DeskEngine.CURVES.length - 1 && col >= 18 && col < 38) {
                    // the user curve: tap a point to raise it by 10 (wraps to 0)
                    int pt = Math.min(4, (int) ((col - 18) / 4));
                    e.userCurve[pt] = (e.userCurve[pt] + 10) % 110;
                    e.message = "User curve point " + pt * 25 + "% -> " + e.userCurve[pt] + "%";
                } else if (row < DeskEngine.CURVES.length) {
                    for (int ch : e.selection) {
                        e.curve[ch] = row;
                    }
                    e.message = "Curve " + DeskEngine.CURVES[row] + ": " + e.selection.length + " ch";
                }
            }
            case Displays.FXCHANS -> {
                var rows = e.fx.channelRows();
                if (row < rows.size()) {
                    int[] r = rows.get(row);
                    e.stopFx(r[1], new int[] {r[0]});
                    e.message = "Effect " + r[1] + " stopped on channel " + (r[0] + 1);
                }
            }
            case Displays.FXSTATUS -> {
                if (row < e.fx.running.size()) {
                    var r = e.fx.running.get(row);
                    e.stopFx(r.effect(), r.chans());
                    e.message = "Effect " + r.effect() + " stopped";
                }
            }
            case Displays.CUES -> {
                // Cue List Index: a list row posts "Cue n /" (ready for a fader's Load); a cue row posts the cue
                var lists = new java.util.ArrayList<>(e.lists.keySet());
                var keys = new java.util.ArrayList<>(e.cues.keySet());
                if (row < lists.size() && col >= DeskLayout.CUES_COLS[5]) {
                    // the property columns cycle the list's properties
                    double[] cc = DeskLayout.CUES_COLS;
                    int l = lists.get(row);
                    if (col < cc[6]) {
                        e.cycleListCfg(l, DeskEngine.LC_PRI);
                    } else if (col < cc[7]) {
                        e.cycleListCfg(l, -1);
                    } else if (col < cc[8]) {
                        e.toggleListProp(l, DeskEngine.L_ASSERT);
                    } else if (col < cc[9]) {
                        e.toggleListProp(l, DeskEngine.L_HTP);
                    } else if (col < cc[10]) {
                        e.cycleListCfg(l, DeskEngine.LC_BACK);
                    } else if (col < cc[11]) {
                        e.cycleListCfg(l, DeskEngine.LC_GO);
                    } else if (col < cc[12]) {
                        e.cycleListCfg(l, DeskEngine.LC_STOMP);
                    } else if (col < cc[13]) {
                        e.cycleListCfg(l, DeskEngine.LC_MASTER);
                    } else if (col < cc[14]) {
                        e.toggleListProp(l, DeskEngine.L_SOLO);
                    } else {
                        e.cyclePartition(l);
                    }
                } else if (row < lists.size()) {
                    e.tokens.clear();
                    e.tokens.add("CUE");
                    e.tokens.add(Integer.toString(lists.get(row)));
                    e.tokens.add("SLASH");
                } else if (row - lists.size() - 2 >= 0 && row - lists.size() - 2 < keys.size()) {
                    e.tapCue(keys.get(row - lists.size() - 2));
                }
            }
            case Displays.GROUPS -> {
                var keys = new java.util.ArrayList<>(e.groups.keySet());
                if (row < keys.size()) {
                    e.tokens.clear();
                    e.tokens.add("GROUP");
                    e.tokens.add(DeskEngine.tname(keys.get(row)));
                    e.key("ENTER");
                }
            }
            case Displays.SHOWCTRL -> {
                var keys = new java.util.ArrayList<>(e.cues.keySet());
                if (row < keys.size()) {
                    int[] times = {-1, 0, 6000, 12000, 13000, 18000, 23000};
                    int cur = e.rtc.getOrDefault(keys.get(row), -1), i = 0;
                    while (i < times.length && times[i] != cur) {
                        i++;
                    }
                    int next = times[(i + 1) % times.length];
                    if (next < 0) {
                        e.rtc.remove(keys.get(row));
                    } else {
                        e.rtc.put(keys.get(row), next);
                    }
                }
            }
            case Displays.PATHS -> {
                // CP2: a path row picks the path (and puts Path n on the command line); the scrub row moves the Fade display; Replay
                // plays it from the start; a user path's via colour is set from the picker with a tap on the first column
                var ps = e.pathList();
                if (row < ps.size()) {
                    e.pathSel = ps.get(row);
                    if (ps.get(row) == 2 && col >= 30) {
                        e.setPathVia();
                    } else {
                        e.tokens.add("PATH");
                        e.tokens.add(Integer.toString(ps.get(row)));
                    }
                } else if (row == ps.size()) {
                    e.pathPlay = false;
                    e.pathScrub = (float) Math.max(0, Math.min(100, (col - 20) / (44.5 - 20) * 100));
                } else if (row == ps.size() + 1) {
                    e.pathScrub = 0;
                    e.pathPlay = true;
                }
            }
            case Displays.CUSTOMDS -> {
                // ten channel buttons per row
                int ch = row * 10 + (int) (col / 4.6);
                if (ch < DeskEngine.CHANNELS) {
                    e.touchChannel(ch);
                }
            }
            case Displays.SHEETLIST -> {
                var nums = new java.util.ArrayList<>(e.msNumbers());
                if (row >= 0 && row < nums.size()) {
                    e.msSwitch(nums.get(row));
                    e.message = "Magic Sheet " + nums.get(row);
                }
                e.displays.open(m, Displays.SHEET);
            }
            case Displays.PIXMAPS -> e.displays.open(m, Displays.PIXPREVIEW);
            case Displays.LAMP, Displays.MLCTRL -> {
                // fixture controls for the selection: Home, Center, Open White, Flip
                String[] acts = {"HOME", "CENTER", "WHITE", "FLIP"};
                if (row < acts.length) {
                    e.fixtureAction(acts[row]);
                }
            }
            case Displays.FADERCFG, Displays.FADERLIST -> {
                if (row < DeskEngine.SUBS) {
                    double[] fc = DeskLayout.FADER_COLS;
                    if (col >= fc[7]) {
                        e.cycleFader(row, -2);
                    } else if (col >= fc[6]) {
                        e.cycleFader(row, -1);
                    } else if (col >= fc[5]) {
                        e.cycleFader(row, 0);
                    } else if (col >= fc[4]) {
                        e.subBumpMode[row] = (e.subBumpMode[row] + 1) % DeskEngine.SUB_BTN.length;
                    } else if (col >= fc[3]) {
                        e.assignSub(row);
                    } else if (col >= fc[2]) {
                        e.subInhibit[row] = !e.subInhibit[row];
                    } else {
                        e.selectSub(row);
                    }
                }
            }
            case Displays.HISTORY -> {
                var hv = e.historyView();
                if (row < hv.size()) {
                    if (hv.get(row)[2].equals("r")) {
                        e.key("REDO");
                    } else {
                        e.message = hv.get(row)[1];
                    }
                }
            }
            default -> {
                int k = Displays.paletteKind(e.displays.current(m));
                if (k >= 0) {
                    var keys = new java.util.ArrayList<>(e.palettes.get(DeskEngine.PAL_KINDS[k]).keySet());
                    if (row < keys.size() && col >= 8 && col < 17.5) {
                        // the Abs / Lock / Type columns toggle the palette's options
                        e.togglePalFlag(k, keys.get(row), col < 11 ? DeskEngine.PAL_ABSOLUTE : col < 14 ? DeskEngine.PAL_LOCKED : DeskEngine.PAL_BY_TYPE);
                    } else if (row < keys.size()) {
                        boolean apply = e.selection.length > 0 && e.tokens.isEmpty();
                        e.tokens.add(DeskEngine.PAL_KINDS[k]);
                        e.tokens.add(DeskEngine.tname(keys.get(row)));
                        if (apply) {
                            e.key("ENTER");
                        }
                    }
                }
            }
        }
    }

    private static final double[] FX_CHART_COLS = {1, 4.5, 13, 20, 26, 29.5, 33, 37, 42};
    private static final String[] FX_STATES = {"100", "0", "50", "B", "B+20", "B-20", "B/2", "V1", "V2"};
    private static final int[] FX_TIMES = {0, 2, 5, 10, 20, 40};

    private static int nextIn(int[] a, int v) {
        for (int x : a) {
            if (x > v) {
                return x;
            }
        }
        return a[0];
    }

    private static String nextIn(String[] a, String v) {
        for (int i = 0; i < a.length; i++) {
            if (a[i].equals(v)) {
                return a[(i + 1) % a.length];
            }
        }
        return a[0];
    }

    /** A tap in the effect editor: a chart cell steps its value; a variable row steps by ten; a pattern setting cycles. */
    private static void fxTap(DeskEngine e, int row, double col) {
        var ef = e.fx.effects.get(e.fxEdit);
        if (Effects.relative(ef.type)) {
            switch (row) {
                case 0 -> {
                    ef.type = Effects.RELATIVE + (ef.type - Effects.RELATIVE + 1) % (Effects.TRACK - Effects.RELATIVE);
                    if (ef.type == Effects.FOCUS) {
                        ef.param = 1;
                        ef.pattern = Effects.CIRCLE;
                    } else if (ef.type == Effects.COLOR) {
                        ef.param = Effects.P_COLOR;
                    }
                }
                case 1 -> ef.pattern = (ef.pattern + 1) % Effects.PATTERNS.length;
                case 2 -> ef.param = (ef.param + 1) % Effects.PARAMS.length;
                case 3 -> ef.size = ef.size >= 200 ? 25 : ef.size + 25;
                case 4 -> {
                    ef.cycle = ef.cycle >= 600 ? 5 : ef.cycle * 2;
                    ef.bpm = 0; // Eos: editing the cycle time removes the BPM
                }
                default -> {
                    int v = row - 6;
                    if (v >= 0 && v < Effects.VARS) {
                        ef.vars[v] = ef.vars[v] >= 100 ? 0 : ef.vars[v] + 10;
                    }
                }
            }
            return;
        }
        int n = ef.chart.size();
        if (row < n) {
            var st = ef.chart.get(row);
            e.fxStep = row;
            int f = 0;
            while (f + 1 < FX_CHART_COLS.length && col >= FX_CHART_COLS[f + 1]) {
                f++;
            }
            switch (f) {
                case 1 -> st.chans = st.chans.length == 0 ? new int[] {1, 3, 5, 7, 9, 11, 13, 15} : st.chans.length > 1 && st.chans[0] == 1 && st.chans[1] == 3
                        ? new int[] {2, 4, 6, 8, 10, 12, 14, 16} : st.chans.length > 1 ? new int[] {1} : st.chans[0] >= 8 ? new int[0] : new int[] {st.chans[0] + 1};
                case 2 -> st.param = (st.param + 1) % Effects.PARAMS.length;
                case 3 -> st.stepTime = nextIn(new int[] {5, 10, 20, 40, 80}, st.stepTime);
                case 4 -> st.in = nextIn(FX_TIMES, st.in);
                case 5 -> st.dwell = nextIn(FX_TIMES, st.dwell);
                case 6 -> st.decay = nextIn(FX_TIMES, st.decay);
                case 7 -> st.on = nextIn(FX_STATES, st.on);
                case 8 -> st.off = nextIn(FX_STATES, st.off);
                default -> { }
            }
        } else if (row == n) {
            ef.chart.add(n == 0 ? new Effects.Step() : ef.chart.get(n - 1).copy());
            e.fxStep = n;
        } else {
            int v = row - n - 2;
            if (v >= 0 && v < Effects.VARS) {
                ef.vars[v] = ef.vars[v] >= 100 ? 0 : ef.vars[v] + 10;
            }
        }
    }
}
