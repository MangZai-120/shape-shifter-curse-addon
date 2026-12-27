package net.jackcooper.shapeShifterCurseAddon.block;

import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.SkullBlock;
import net.minecraft.block.WallSkullBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** Reuse the dragon head's placement rules without picking up its vanilla skull model. */
public class OrcafisHeadBlock extends BlockWithEntity {
    private final Block dragonHead;
    private final String translationKey;

    OrcafisHeadBlock(String id) {
        this(Blocks.DRAGON_HEAD, id);
    }

    private OrcafisHeadBlock(Block dragonHead, String id) {
        super(FabricBlockSettings.copyOf(dragonHead).drops(new Identifier("ssc_addon", "blocks/" + id))
                .nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
        this.dragonHead = dragonHead;
        translationKey = "item.ssc_addon." + id;
        setDefaultState(getStateWithProperties(dragonHead.getDefaultState()));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(SkullBlock.ROTATION);
    }

    static final class Wall extends OrcafisHeadBlock {
        Wall(String id) {
            super(Blocks.DRAGON_WALL_HEAD, id);
        }

        @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(WallSkullBlock.FACING);
        }
    }

    @Override public String getTranslationKey() {
        return translationKey;
    }

    @Nullable @Override public BlockState getPlacementState(ItemPlacementContext context) {
        BlockState placement = dragonHead.getPlacementState(context);
        return placement == null ? null : getStateWithProperties(placement);
    }

    @Override public BlockState rotate(BlockState state, BlockRotation rotation) {
        return getStateWithProperties(dragonHead.getStateWithProperties(state).rotate(rotation));
    }

    @Override public BlockState mirror(BlockState state, BlockMirror mirror) {
        return getStateWithProperties(dragonHead.getStateWithProperties(state).mirror(mirror));
    }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return dragonHead.getStateWithProperties(state).getOutlineShape(world, pos, context);
    }

    @Override public boolean canPathfindThrough(BlockState state, BlockView world, BlockPos pos, NavigationType type) {
        return false;
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new OrcafisHeadBlockEntity(pos, state);
    }

    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? checkType(type, RegAddonBlockEntities.ORCAFIS_HEAD, OrcafisHeadBlockEntity::tick) : null;
    }
}
