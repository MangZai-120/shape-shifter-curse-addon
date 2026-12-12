package net.jackcooper.shapeShifterCurseAddon.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;

final class OrcafisBaitBlock extends BlockWithEntity {
    static final BooleanProperty SINKING = BooleanProperty.of("sinking");
    private static final VoxelShape SHAPE = createCuboidShape(2, 0, 3, 14, 5, 13);

    OrcafisBaitBlock() {
        super(Settings.create().noCollision().nonOpaque().breakInstantly()
                .sounds(BlockSoundGroup.LILY_PAD).pistonBehavior(PistonBehavior.DESTROY));
        setDefaultState(getDefaultState().with(SINKING, false));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(SINKING);
    }

    @Override public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        BlockPos below = pos.down();
        var fluid = world.getFluidState(below);
        return fluid.isIn(FluidTags.WATER) && fluid.isStill()
                && world.getBlockState(below).getCollisionShape(world, below).isEmpty();
    }

    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
                                                           WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN && !state.canPlaceAt(world, pos)) return Blocks.AIR.getDefaultState();
        return super.getStateForNeighborUpdate(state, direction, neighbor, world, pos, neighborPos);
    }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(SINKING) ? VoxelShapes.empty() : SHAPE;
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new OrcafisBaitBlockEntity(pos, state);
    }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (world instanceof ServerWorld server && placer instanceof PlayerEntity player
                && world.getBlockEntity(pos) instanceof OrcafisBaitBlockEntity bait) bait.offer(server, player);
    }

    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!player.getStackInHand(hand).isEmpty() || state.get(SINKING)) return ActionResult.PASS;
        if (world instanceof ServerWorld server && world.getBlockEntity(pos) instanceof OrcafisBaitBlockEntity bait)
            bait.offer(server, player);
        return ActionResult.success(world.isClient);
    }

    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(SINKING)) world.removeBlock(pos, false);
        else if (world.getBlockEntity(pos) instanceof OrcafisBaitBlockEntity bait) bait.tryLure(world);
    }

    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient && state.get(SINKING)
                ? checkType(type, RegAddonBlockEntities.ORCAFIS_BAIT, OrcafisBaitBlockEntity::sink) : null;
    }
}
