package net.jackcooper.shapeShifterCurseAddon.block;

import java.util.EnumMap;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

public final class FormFigurineBlock extends HorizontalFacingBlock {
    private static final Identifier ID = new Identifier("ssc_addon", "form_figurine");
    public static final EnumProperty<Figurine> FORM = Figurine.PROPERTY;
    private static final VoxelShape BASE = createCuboidShape(3, 0, 3, 13, 1, 13);
    private static final VoxelShape STANDING = VoxelShapes.union(BASE, createCuboidShape(5, 1, 5, 11, 13, 11));
    private static final EnumMap<Direction, VoxelShape> QUADRUPED = HorizontalBlockShapes.fromNorth(
            VoxelShapes.union(BASE, createCuboidShape(5, 1, 2, 11, 8, 14)));

    public FormFigurineBlock() {
        super(Settings.create().mapColor(MapColor.SPRUCE_BROWN).sounds(BlockSoundGroup.WOOD)
                .strength(0.5F).nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(FORM, Figurine.DEFAULT));
    }

    public void register() {
        Registry.register(Registries.BLOCK, ID, this);
        Registry.register(Registries.ITEM, ID, new BlockItem(this, new Item.Settings()) {
            @Override public Text getName(ItemStack stack) {
                Identifier form = Figurine.fromStack(stack).formId();
                Text name = Text.translatable(form.toTranslationKey("codex.form", "name"));
                String source = form.getNamespace().equals(ID.getNamespace()) ? "SSCA" : "SSC";
                return Text.translatable("block.ssc_addon.form_figurine.named", name, source);
            }
        });
        Registry.register(Registries.ITEM_GROUP, new Identifier("ssc_addon", "figurines"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.ssc_addon.figurines"))
                .icon(() -> stackFor(Figurine.DEFAULT))
                .entries((context, entries) -> {
                    entries.add(RegAddonItems.FIGURINE_BLIND_BOX);
                    for (Figurine form : Figurine.COLLECTION) entries.add(stackFor(form));
                })
                .build());
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, FORM);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite())
                .with(FORM, Figurine.fromStack(context.getStack()));
    }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(FORM).isQuadruped() ? QUADRUPED.get(state.get(FACING)) : STANDING;
    }

    @Override public ItemStack getPickStack(BlockView world, BlockPos pos, BlockState state) {
        return stackFor(state.get(FORM));
    }

    public ItemStack stackFor(Figurine form) {
        ItemStack stack = new ItemStack(this);
        stack.getOrCreateSubNbt(BlockItem.BLOCK_STATE_TAG_KEY).putString(FORM.getName(), form.asString());
        return stack;
    }
}
