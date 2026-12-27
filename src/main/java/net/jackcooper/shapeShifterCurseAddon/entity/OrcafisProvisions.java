package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.block.OrcafisBasketBlock;
import net.jackcooper.shapeShifterCurseAddon.block.OrcafisBasketBlockEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntryList.Named;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;
import org.slf4j.LoggerFactory;

public final class OrcafisProvisions {
    private static final Identifier[] SHIPWRECKS = {
            LootTables.SHIPWRECK_TREASURE_CHEST, LootTables.SHIPWRECK_MAP_CHEST, LootTables.SHIPWRECK_SUPPLY_CHEST
    };
    private static final List<Item> VANILLA_FISH = List.of(Items.COD, Items.SALMON, Items.TROPICAL_FISH,
            Items.PUFFERFISH, Items.COOKED_COD, Items.COOKED_SALMON);
    private static boolean warnedAboutFish;

    private OrcafisProvisions() {}

    public static void register() { OrcafisBasketBlock.register(); }

    // Honor live data packs, including additional species. A cleared tag must not crash a returning father.
    private static @Nullable Named<Item> species() {
        var tag = Registries.ITEM.getEntryList(ItemTags.FISHES).orElse(null);
        if (tag != null && tag.size() > 0) {
            warnedAboutFish = false;
            return tag;
        }
        if (!warnedAboutFish) {
            LoggerFactory.getLogger(OrcafisProvisions.class).warn(
                    "Empty #minecraft:fishes tag. Orcafis will catch and accept the six vanilla fish.");
            warnedAboutFish = true;
        }
        return null;
    }

    private static boolean isFish(ItemStack stack, boolean vanillaOnly) {
        return !stack.isEmpty() && (vanillaOnly ? VANILLA_FISH.contains(stack.getItem()) : stack.isIn(ItemTags.FISHES));
    }

    public static int countFish(ServerPlayerEntity player) {
        return countFish(player.getInventory(), species() == null, Integer.MAX_VALUE);
    }

    static boolean hasFish(ServerPlayerEntity player, int amount) {
        return countFish(player.getInventory(), species() == null, amount) >= amount;
    }

    // Rescue needs a threshold every tick. Only the menu needs to count the whole inventory.
    private static int countFish(PlayerInventory inventory, boolean vanillaOnly, int threshold) {
        ItemStack offHand = inventory.offHand.get(0);
        int count = isFish(offHand, vanillaOnly) ? offHand.getCount() : 0;
        for (int i = 0; i < inventory.main.size() && count < threshold; i++) {
            ItemStack stack = inventory.main.get(i);
            if (isFish(stack, vanillaOnly)) count += stack.getCount();
        }
        return count;
    }

    /** Check the complete payment before removing anything. Exclude armor, cursor and crafting slots. */
    public static boolean payFish(ServerPlayerEntity player, int count) {
        PlayerInventory inventory = player.getInventory();
        boolean vanillaOnly = species() == null;
        if (count <= 0 || countFish(inventory, vanillaOnly, count) < count) return false;
        for (int slot = 0; slot < inventory.main.size() && count > 0; slot++) {
            if (isFish(inventory.main.get(slot), vanillaOnly)) count -= inventory.removeStack(slot, count).getCount();
        }
        if (count > 0) inventory.removeStack(PlayerInventory.OFF_HAND_SLOT, count);
        inventory.markDirty();
        return true;
    }

    public static List<ItemStack> catchFish(ServerWorld world) {
        return catchFish(world.getRandom(), world.getRandom().nextBetween(4, 12));
    }

    private static List<ItemStack> catchFish(Random random, int count) {
        var species = species();
        int size = species == null ? VANILLA_FISH.size() : species.size();
        List<ItemStack> catchList = new ArrayList<>(Math.min(size, count));
        for (int i = 0; i < count; i++) {
            int index = random.nextInt(size);
            Item item = species == null ? VANILLA_FISH.get(index) : species.get(index).value();
            ItemStack target = null;
            for (ItemStack stack : catchList) {
                if (stack.isOf(item) && stack.getCount() < stack.getMaxCount()) {
                    target = stack;
                    break;
                }
            }
            if (target == null) catchList.add(new ItemStack(item));
            else target.increment(1);
        }
        return catchList;
    }

    /** One bounded search when a nest is first visited or its basket is lost. Never force a chunk load. */
    public static @Nullable BlockPos ensureBasket(ServerWorld world, BlockPos home, UUID mother) {
        BlockPos place = null;
        boolean submerged = false;
        for (BlockPos pos : BlockPos.iterateOutwards(home, 6, 1, 6)) {
            if (Math.max(Math.abs(pos.getX() - home.getX()), Math.abs(pos.getZ() - home.getZ())) < 4
                    || !world.isChunkLoaded(pos) || !world.getWorldBorder().contains(pos)) continue;
            BlockState state = world.getBlockState(pos);
            if (state.isOf(OrcafisBasketBlock.BASKET)
                    && world.getBlockEntity(pos) instanceof OrcafisBasketBlockEntity existing && existing.belongsTo(mother)) {
                return pos.toImmutable();
            }
            if (place != null && !submerged) continue;
            boolean water = state.isOf(Blocks.WATER) && state.getFluidState().isStill();
            if (!state.isAir() && (!water || place != null)) continue;
            BlockPos floor = pos.down();
            BlockState support = world.getBlockState(floor);
            if (support.hasBlockEntity() || !support.isSideSolidFullSquare(world, floor, Direction.UP)
                    || !world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()
                    || !world.canPlace(OrcafisBasketBlock.BASKET.getDefaultState(), pos, ShapeContext.absent())) continue;
            place = pos.toImmutable();
            submerged = water;
        }
        if (place == null) return null;
        BlockState state = OrcafisBasketBlock.BASKET.getDefaultState().with(Properties.WATERLOGGED, submerged);
        if (!world.setBlockState(place, state, Block.NOTIFY_ALL)) return null;
        if (!(world.getBlockEntity(place) instanceof OrcafisBasketBlockEntity basket)) {
            throw new IllegalStateException("Missing Orcafis basket block entity at " + place);
        }
        basket.bind(mother);
        return place;
    }

    /** Resolve the basket before rolling. A deferred homecoming has no loot or map generation side effects. */
    public static boolean deliver(ServerWorld world, BlockPos pos, UUID mother) {
        if (!world.isChunkLoaded(pos) || !(world.getBlockEntity(pos) instanceof OrcafisBasketBlockEntity basket)
                || !basket.belongsTo(mother)) return false;
        Random random = world.getRandom();
        List<ItemStack> cargo = catchFish(random, random.nextBetween(28, 52));
        if (random.nextInt(4) == 0) addTreasure(world, pos, cargo, random.nextBetween(1, 3));
        for (ItemStack stack : cargo) basket.deposit(world, stack);
        return true;
    }

    private static void addTreasure(ServerWorld world, BlockPos pos, List<ItemStack> cargo, int kinds) {
        LootContextParameterSet context = new LootContextParameterSet.Builder(world)
                .add(LootContextParameters.ORIGIN, Vec3d.ofCenter(pos)).build(LootContextTypes.CHEST);
        Set<Item> picked = new HashSet<>();
        // Use normal chest rolls, including quantities and NBT. Only sample another table if needed.
        for (Identifier id : Util.copyShuffled(SHIPWRECKS, world.getRandom())) {
            var stacks = world.getServer().getLootManager().getLootTable(id).generateLoot(context);
            Util.shuffle(stacks, world.getRandom());
            for (ItemStack stack : stacks) {
                if (stack.isEmpty() || !picked.add(stack.getItem())) continue;
                cargo.add(stack);
                if (picked.size() == kinds) return;
            }
        }
    }
}
