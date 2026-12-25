package net.jackcooper.shapeShifterCurseAddon.block;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.spell.pocket.PocketSpaceManager;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Dismounting;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** Tiles are numbered left to right, starting at the pillow. Only the centre holds occupancy. */
public final class OrcafisBedBlock extends HorizontalFacingBlock {
    private static final IntProperty TILE = IntProperty.of("tile", 0, 8);
    private static final int CENTRE = 4;
    private static final int FOOT = 7;
    private static final VoxelShape MATTRESS = Block.createCuboidShape(0, 3, 0, 16, 9, 16);
    private static final List<EnumMap<Direction, VoxelShape>> OUTLINES = outlines();

    private static List<EnumMap<Direction, VoxelShape>> outlines() {
        var shapes = new ArrayList<EnumMap<Direction, VoxelShape>>(9);
        for (int tile = 0; tile < 9; tile++) {
            int column = tile % 3, row = tile / 3;
            VoxelShape shape = MATTRESS;
            if (column != 1 && row != 1) {
                int x = column == 0 ? 0 : 13, z = row == 0 ? 0 : 13;
                shape = VoxelShapes.union(shape, Block.createCuboidShape(x, 0, z, x + 3, 3, z + 3));
            }
            if (row == 0) {
                shape = VoxelShapes.union(shape, Block.createCuboidShape(column == 0 ? 5 : 0, 9, 3, column == 2 ? 11 : 16, 11, 13));
            }
            shapes.add(HorizontalBlockShapes.fromNorth(shape));
        }
        return shapes;
    }

    OrcafisBedBlock() {
        super(Settings.create().mapColor(MapColor.CYAN).sounds(BlockSoundGroup.WOOD)
                .strength(.2f).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(TILE, CENTRE).with(Properties.OCCUPIED, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, TILE, Properties.OCCUPIED);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return OUTLINES.get(state.get(TILE)).get(state.get(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        // Keep the sleeping surface flat across all nine tiles, including the pillow.
        return MATTRESS;
    }

    private static BlockPos tilePos(BlockPos centre, Direction facing, int tile) {
        return centre.offset(facing, 1 - tile / 3).offset(facing.rotateYClockwise(), tile % 3 - 1);
    }

    private static BlockPos centreOf(BlockPos pos, BlockState state) {
        return tilePos(pos, state.get(FACING).getOpposite(), state.get(TILE));
    }

    private boolean matches(BlockState state, Direction facing, int tile) {
        return state.isOf(this) && state.get(FACING) == facing && state.get(TILE) == tile;
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        if (mirror == BlockMirror.NONE) return state;
        int tile = state.get(TILE);
        return super.mirror(state, mirror).with(TILE, tile + 2 - 2 * (tile % 3));
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        World world = ctx.getWorld();
        Direction facing = ctx.getHorizontalPlayerFacing();
        BlockPos centre = ctx.getBlockPos().offset(facing);
        BlockState state = getDefaultState().with(FACING, facing);
        PlayerEntity player = ctx.getPlayer();
        ShapeContext shape = player == null ? ShapeContext.absent() : ShapeContext.of(player);
        for (int tile = 0; tile < 9; tile++) {
            BlockPos pos = tilePos(centre, facing, tile);
            if (!world.getWorldBorder().contains(pos) || !world.getBlockState(pos).canReplace(ctx)
                    || player != null && !world.canPlayerModifyAt(player, pos)
                    || !world.canPlace(state.with(TILE, tile), pos, shape)) return null;
        }
        return state.with(TILE, FOOT);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (world.isClient) return;
        BlockPos centre = centreOf(pos, state);
        for (int tile = 0; tile < 9; tile++) {
            if (tile != FOOT) world.setBlockState(tilePos(centre, state.get(FACING), tile), state.with(TILE, tile), NOTIFY_ALL);
        }
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        super.onStateReplaced(state, world, pos, next, moved);
        if (world.isClient || next.isOf(this)) return;
        Direction facing = state.get(FACING);
        BlockPos centre = centreOf(pos, state);
        // The tile broken by the player runs its own loot table. Remove the rest without drops.
        if (state.get(TILE) != CENTRE) {
            if (matches(world.getBlockState(centre), facing, CENTRE)) world.removeBlock(centre, false);
            return;
        }
        for (int tile = 0; tile < 9; tile++) {
            if (tile == CENTRE) continue;
            BlockPos other = tilePos(centre, facing, tile);
            if (matches(world.getBlockState(other), facing, tile)) world.removeBlock(other, false);
        }
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (world.isClient) return ActionResult.CONSUME;
        BlockPos centre = centreOf(pos, state);
        BlockState bed = world.getBlockState(centre);
        if (!matches(bed, state.get(FACING), CENTRE)) return ActionResult.FAIL;
        if (!OrcafisBabyForm.is(player)) {
            player.sendMessage(Text.translatable("block.ssc_addon.orcafis_bed.exclusive"), true);
        } else if (PocketSpaceManager.isPocket(world)) {
            PocketSpaceManager.message(player, "no_sleep");
        } else if (!BedBlock.isBedWorking(world)) {
            world.removeBlock(centre, false);
            Vec3d at = centre.toCenterPos();
            world.createExplosion(null, world.getDamageSources().badRespawnPoint(at), null, at, 5f, true, World.ExplosionSourceType.BLOCK);
        } else if (bed.get(Properties.OCCUPIED)) {
            player.sendMessage(Text.translatable("block.minecraft.bed.occupied"), true);
        } else if (wakeUpPosition(world, centre).isEmpty()) {
            player.sendMessage(Text.translatable("block.minecraft.bed.obstructed"), true);
        } else {
            player.trySleep(centre).ifLeft(reason -> {
                if (reason.getMessage() != null) player.sendMessage(reason.getMessage(), true);
            });
        }
        return ActionResult.SUCCESS;
    }

    private boolean isCentre(BlockState state) {
        return state.isOf(this) && state.get(TILE) == CENTRE;
    }

    private boolean wrongBed(PlayerEntity player, BlockPos pos) {
        return OrcafisBabyForm.is(player) && !isCentre(player.getWorld().getBlockState(pos));
    }

    void registerSleepEvents() {
        // Give the same hint in daylight, when trySleep would stop before ALLOW_SLEEPING.
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (player.isSpectator() || !(world.getBlockState(hit.getBlockPos()).getBlock() instanceof BedBlock)
                    || !BedBlock.isBedWorking(world) || !OrcafisBabyForm.is(player)) return ActionResult.PASS;
            if (player.shouldCancelInteraction() && (!player.getMainHandStack().isEmpty()
                    || !player.getOffHandStack().isEmpty())) return ActionResult.PASS;
            if (!world.isClient) player.sendMessage(Text.translatable("block.ssc_addon.orcafis_bed.required"), true);
            return ActionResult.success(world.isClient);
        });
        // Vanilla sets the spawn point before checking the time and calling ALLOW_SLEEPING.
        EntitySleepEvents.ALLOW_SETTING_SPAWN.register((player, pos) -> !wrongBed(player, pos));
        EntitySleepEvents.ALLOW_SLEEPING.register((player, pos) ->
                wrongBed(player, pos) ? PlayerEntity.SleepFailureReason.OTHER_PROBLEM : null);
        EntitySleepEvents.ALLOW_BED.register((entity, pos, state, vanilla) -> {
            if (isCentre(state)) return ActionResult.SUCCESS;
            if (entity instanceof PlayerEntity player && OrcafisBabyForm.is(player)) return ActionResult.FAIL;
            return ActionResult.PASS;
        });
        EntitySleepEvents.MODIFY_SLEEPING_DIRECTION.register((entity, pos, direction) -> {
            BlockState state = entity.getWorld().getBlockState(pos);
            return state.isOf(this) ? state.get(FACING) : direction;
        });
        EntitySleepEvents.MODIFY_WAKE_UP_POSITION.register((entity, pos, state, original) ->
                state.isOf(this) ? wakeUpPosition(entity.getWorld(), pos).orElse(original) : original);
    }

    /** Vanilla tests the player type's 0.6-wide box. Leave room for the calf's raised neck and fins. */
    public static Optional<Vec3d> wakeUpPosition(World world, BlockPos centre) {
        Vec3d top = Vec3d.ofCenter(centre, 9.0 / 16);
        if (fits(world, top)) return Optional.of(top);
        for (Direction side : Direction.Type.HORIZONTAL) {
            Vec3d beside = Dismounting.findRespawnPos(EntityType.PLAYER, world, centre.offset(side, 3), true);
            if (beside != null && fits(world, beside)) return Optional.of(beside);
        }
        return Optional.empty();
    }

    private static boolean fits(World world, Vec3d pos) {
        Box box = OrcafisBabyForm.STANDING.getBoxAt(pos);
        return world.getWorldBorder().contains(box) && world.isSpaceEmpty(box);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable BlockView world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("block.ssc_addon.orcafis_bed.tooltip").formatted(Formatting.GRAY));
    }
}
