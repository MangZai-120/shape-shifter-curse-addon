package net.jackcooper.shapeShifterCurseAddon.block;

import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public final class FamiliarNestBlock extends BlockWithEntity {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty INCUBATING = BooleanProperty.of("incubating");
    private static final VoxelShape CUSHION = Block.createCuboidShape(0, 0, 0, 16, 3, 16);
    private static final VoxelShape[] EMPTY_OUTLINES = new VoxelShape[4];
    private static final VoxelShape[] FULL_OUTLINES = new VoxelShape[4];
    static {
        for (Direction side : Direction.Type.HORIZONTAL) {
            VoxelShape rim = VoxelShapes.union(CUSHION, rail(side, 0, 0, 2, 16, 5), rail(side, 14, 0, 16, 16, 5),
                    rail(side, 2, 14, 14, 16, 6), rail(side, 2, 0, 5, 2, 4), rail(side, 11, 0, 14, 2, 4));
            EMPTY_OUTLINES[side.getHorizontal()] = rim;
            FULL_OUTLINES[side.getHorizontal()] = VoxelShapes.union(rim, Block.createCuboidShape(5, 3, 5, 11, 8, 11));
        }
    }

    private static VoxelShape rail(Direction side, int x1, int z1, int x2, int z2, int height) {
        return switch (side) {
            case EAST -> Block.createCuboidShape(16 - z2, 0, x1, 16 - z1, height, x2);
            case SOUTH -> Block.createCuboidShape(16 - x2, 0, 16 - z2, 16 - x1, height, 16 - z1);
            case WEST -> Block.createCuboidShape(z1, 0, 16 - x2, z2, height, 16 - x1);
            default -> Block.createCuboidShape(x1, 0, z1, x2, height, z2);
        };
    }

    public FamiliarNestBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(INCUBATING, false));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(FACING, INCUBATING); }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }
    @Override public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return (state.get(INCUBATING) ? FULL_OUTLINES : EMPTY_OUTLINES)[state.get(FACING).getHorizontal()];
    }
    @Override public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) { return CUSHION; }
    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) { return new FamiliarNestBlockEntity(pos, state); }

    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return !world.isClient && state.get(INCUBATING) ? checkType(type, RegAddonBlockEntities.FAMILIAR_NEST, FamiliarNestBlockEntity::tick) : null;
    }

    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!player.getStackInHand(hand).isOf(RegAddonItems.FAMILIAR_MEATBALL)) return ActionResult.PASS;
        if (world.isClient) return ActionResult.SUCCESS;
        if (player instanceof ServerPlayerEntity owner && world.getBlockEntity(pos) instanceof FamiliarNestBlockEntity nest
                && nest.insert(owner, hand)) return ActionResult.CONSUME;
        return ActionResult.FAIL;
    }

    @Override public void onStateReplaced(BlockState old, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!old.isOf(next.getBlock()) && world instanceof ServerWorld server && world.getBlockEntity(pos) instanceof FamiliarNestBlockEntity nest) {
            nest.spill(server);
        }
        super.onStateReplaced(old, world, pos, next, moved);
    }
}
