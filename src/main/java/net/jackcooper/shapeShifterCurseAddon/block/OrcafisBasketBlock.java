package net.jackcooper.shapeShifterCurseAddon.block;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisFamily;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.Waterloggable;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import org.jetbrains.annotations.Nullable;

/** An existing nest can acquire its basket without replacing either natural loot chest. */
public final class OrcafisBasketBlock extends BlockWithEntity implements Waterloggable {
    private static final Identifier ID = new Identifier("ssc_addon", "orcafis_basket");
    public static final OrcafisBasketBlock BASKET = new OrcafisBasketBlock();
    static BlockEntityType<OrcafisBasketBlockEntity> type;
    private static final VoxelShape SHAPE = createCuboidShape(0, 0, 1, 16, 12, 15);

    private OrcafisBasketBlock() {
        super(Settings.create().nonOpaque().strength(2.5f, 1200).pistonBehavior(PistonBehavior.BLOCK)
                .sounds(BlockSoundGroup.BAMBOO_WOOD));
        setDefaultState(getDefaultState().with(Properties.WATERLOGGED, false));
    }

    public static void register() {
        Registry.register(Registries.BLOCK, ID, BASKET);
        Registry.register(Registries.ITEM, ID, new BlockItem(BASKET, new Item.Settings()));
        type = Registry.register(Registries.BLOCK_ENTITY_TYPE, ID,
                FabricBlockEntityTypeBuilder.create(OrcafisBasketBlockEntity::new, BASKET).build());
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new OrcafisBasketBlockEntity(pos, state);
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(Properties.WATERLOGGED);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(Properties.WATERLOGGED,
                context.getWorld().getFluidState(context.getBlockPos()).getFluid() == Fluids.WATER);
    }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        // A mined basket already has the original family in BlockEntityTag. Only
        // an unbound basket (e.g. from a command) can take the placer's family.
        if (placer instanceof ServerPlayerEntity child && world.getBlockEntity(pos) instanceof OrcafisBasketBlockEntity basket
                && !basket.bound()) {
            var mother = OrcafisFamily.parentsOf(child).mother();
            if (mother != null) basket.bind(mother);
        }
    }

    @Override public FluidState getFluidState(BlockState state) {
        return state.get(Properties.WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }

    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
                                                         WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (state.get(Properties.WATERLOGGED)) world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        return super.getStateForNeighborUpdate(state, side, neighbor, world, pos, neighborPos);
    }

    @Override public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                         Hand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayerEntity child && world.getBlockEntity(pos) instanceof OrcafisBasketBlockEntity basket) {
            basket.open(child);
        }
        return ActionResult.success(world.isClient);
    }

    @Override public float calcBlockBreakingDelta(BlockState state, PlayerEntity player, BlockView world, BlockPos pos) {
        if (player instanceof ServerPlayerEntity child && world.getBlockEntity(pos) instanceof OrcafisBasketBlockEntity basket
                && basket.bound() && !basket.allows(child)) return 0;
        return super.calcBlockBreakingDelta(state, player, world, pos);
    }

    @Override public void onStateReplaced(BlockState old, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!old.isOf(next.getBlock()) && world instanceof ServerWorld server
                && world.getBlockEntity(pos) instanceof OrcafisBasketBlockEntity basket) basket.spill(server);
        super.onStateReplaced(old, world, pos, next, moved);
    }
}
