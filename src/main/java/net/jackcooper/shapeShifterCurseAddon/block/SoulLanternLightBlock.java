package net.jackcooper.shapeShifterCurseAddon.block;

import net.jackcooper.shapeShifterCurseAddon.entity.SoulLanternEntity;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.Waterloggable;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

public final class SoulLanternLightBlock extends Block implements Waterloggable {
    public SoulLanternLightBlock() {
        super(AbstractBlock.Settings.create().noCollision().nonOpaque().replaceable().dropsNothing()
                .pistonBehavior(PistonBehavior.DESTROY).luminance(state -> Blocks.SOUL_TORCH.getDefaultState().getLuminance()));
        setDefaultState(getDefaultState().with(Properties.WATERLOGGED, false));
    }

    public boolean canLight(BlockState state) {
        return state.isOf(this) || state.isAir() || state.isOf(Blocks.WATER) && state.getFluidState().isStill();
    }

    public void light(ServerWorld world, BlockPos pos) {
        BlockState old = world.getBlockState(pos);
        if (!old.isOf(this) && canLight(old))
            world.setBlockState(pos, getDefaultState().with(Properties.WATERLOGGED, old.isOf(Blocks.WATER)), Block.NOTIFY_ALL);
    }

    public void releaseIfUnused(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isOf(this) && world.getEntitiesByClass(SoulLanternEntity.class, new Box(pos).expand(2),
                lamp -> lamp.lights(pos)).isEmpty()) {
            world.setBlockState(pos, state.getFluidState().getBlockState(), Block.NOTIFY_ALL);
        }
    }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState old, boolean notify) {
        super.onBlockAdded(state, world, pos, old, notify);
        if (!old.isOf(this)) world.scheduleBlockTick(pos, this, 20);
    }

    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        releaseIfUnused(world, pos);
        if (world.getBlockState(pos).isOf(this)) world.scheduleBlockTick(pos, this, 20);
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(Properties.WATERLOGGED); }
    @Override public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.INVISIBLE; }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) { return VoxelShapes.empty(); }
    @Override public FluidState getFluidState(BlockState state) {
        return state.get(Properties.WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }
    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction dir, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (state.get(Properties.WATERLOGGED)) world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        return super.getStateForNeighborUpdate(state, dir, neighbor, world, pos, neighborPos);
    }
}
