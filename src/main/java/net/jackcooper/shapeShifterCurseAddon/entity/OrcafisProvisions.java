package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.block.OrcafisBasketBlock;
import net.jackcooper.shapeShifterCurseAddon.block.OrcafisBasketBlockEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisDens.Den;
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
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntryList.Named;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemScatterer;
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
    private static final List<Item> RAW_CATCH = List.of(Items.COD, Items.SALMON, Items.TROPICAL_FISH);
    private static final TagKey<Item> RAW_FISH = TagKey.of(RegistryKeys.ITEM,
            new Identifier("shape-shifter-curse", "raw_fish"));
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
                    "Empty #minecraft:fishes tag. Orcafis use vanilla fish for feeding and raw fish for hunting.");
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

    // Feeding is deliberately more permissive. SSC's raw tag alone includes pufferfish and
    // prepared ingredients; the general fish tag alone also contains cooked fish.
    private static List<Item> preyFish() {
        var fish = species();
        if (fish == null) return RAW_CATCH;
        List<Item> eligible = new ArrayList<>();
        for (var entry : fish) {
            Item item = entry.value();
            if (RAW_CATCH.contains(item) || !VANILLA_FISH.contains(item) && entry.isIn(RAW_FISH)) eligible.add(item);
        }
        return eligible.isEmpty() ? RAW_CATCH : eligible;
    }

    /** Only old, unclaimed catches are migrated. Never change player inventories or basket contents. */
    static ItemStack unclaimedFish(ItemStack stack) {
        if (stack.isEmpty() || RAW_CATCH.contains(stack.getItem())
                || !VANILLA_FISH.contains(stack.getItem()) && stack.isIn(RAW_FISH) && stack.isIn(ItemTags.FISHES)) return stack;
        return new ItemStack(stack.isOf(Items.COOKED_SALMON) ? Items.SALMON : Items.COD, stack.getCount());
    }

    private static List<ItemStack> catchFish(Random random, int count) {
        List<Item> prey = preyFish();
        List<ItemStack> catchList = new ArrayList<>(Math.min(prey.size(), count));
        for (int i = 0; i < count; i++) {
            Item item = prey.get(random.nextInt(prey.size()));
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

    /** Furnish a nest once. Its last known basket position also records that it was furnished. */
    public static @Nullable BlockPos ensureBasket(ServerWorld world, BlockPos home, UUID mother) {
        BlockPos place = null;
        int priority = -1;
        for (BlockPos pos : BlockPos.iterateOutwards(home, 6, 1, 6)) {
            int dx = Math.abs(pos.getX() - home.getX()), dz = Math.abs(pos.getZ() - home.getZ());
            if (Math.max(dx, dz) < 4 || !world.isChunkLoaded(pos) || !world.getWorldBorder().contains(pos)) continue;
            BlockState state = world.getBlockState(pos);
            if (state.isOf(OrcafisBasketBlock.BASKET)
                    && world.getBlockEntity(pos) instanceof OrcafisBasketBlockEntity existing && existing.belongsTo(mother)) {
                return pos.toImmutable();
            }
            if (priority == 3) continue;
            boolean water = state.isOf(Blocks.WATER) && state.getFluidState().isStill();
            if (!state.isAir() && !water) continue;
            // Keep the five-block entrance clear in every template rotation. If space is
            // limited, retain the old placement fallback and always reuse an existing basket.
            int score = (water ? 0 : 2) + (Math.min(dx, dz) >= 3 ? 1 : 0);
            if (score <= priority) continue;
            BlockPos floor = pos.down();
            BlockState support = world.getBlockState(floor);
            if (support.hasBlockEntity() || !support.isSideSolidFullSquare(world, floor, Direction.UP)
                    || !world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()
                    || !world.canPlace(OrcafisBasketBlock.BASKET.getDefaultState(), pos, ShapeContext.absent())) continue;
            place = pos.toImmutable();
            priority = score;
        }
        if (place == null) return null;
        BlockState state = OrcafisBasketBlock.BASKET.getDefaultState().with(Properties.WATERLOGGED, priority < 2);
        if (!world.setBlockState(place, state, Block.NOTIFY_ALL)) return null;
        if (!(world.getBlockEntity(place) instanceof OrcafisBasketBlockEntity basket)) {
            throw new IllegalStateException("Missing Orcafis basket block entity at " + place);
        }
        basket.bind(mother);
        return place;
    }

    // Only search on delivery. An owner may have moved the basket since the last visit.
    private static @Nullable OrcafisBasketBlockEntity basket(ServerWorld world, Den den) {
        BlockPos home = den.home;
        int range = OrcafisNest.RANGE;
        if (den.basket != null && home.getSquaredDistance(den.basket) <= range * range && world.isChunkLoaded(den.basket)
                && world.getBlockEntity(den.basket) instanceof OrcafisBasketBlockEntity saved && saved.belongsTo(den.id))
            return saved;
        for (int x = (home.getX() - range) >> 4; x <= (home.getX() + range) >> 4; x++) {
            for (int z = (home.getZ() - range) >> 4; z <= (home.getZ() + range) >> 4; z++) {
                var chunk = world.getChunkManager().getWorldChunk(x, z);
                if (chunk == null) continue;
                for (var block : chunk.getBlockEntities().values()) {
                    if (block instanceof OrcafisBasketBlockEntity found && !found.isRemoved() && found.belongsTo(den.id)
                            && home.getSquaredDistance(found.getPos()) <= range * range) {
                        den.basket = found.getPos();
                        return found;
                    }
                }
            }
        }
        return null;
    }

    private static BlockPos dropSite(ServerWorld world, BlockPos home) {
        // Dad may be in the water when he reaches the delivery radius.
        for (BlockPos pos : BlockPos.iterateOutwards(home, 5, 2, 5)) {
            if (!world.isChunkLoaded(pos) || !world.getWorldBorder().contains(pos)
                    || !world.getBlockState(pos).isAir()) continue;
            BlockPos floor = pos.down();
            if (world.getBlockState(floor).isSideSolidFullSquare(world, floor, Direction.UP)) return pos.toImmutable();
        }
        return home;
    }

    static void deliver(ServerWorld world, Den den) {
        OrcafisBasketBlockEntity basket = basket(world, den);
        BlockPos pos = basket == null ? dropSite(world, den.home) : basket.getPos();
        Random random = world.getRandom();
        List<ItemStack> cargo = catchFish(random, random.nextBetween(28, 52));
        if (random.nextInt(4) == 0) addTreasure(world, pos, cargo, random.nextBetween(1, 3));
        for (ItemStack stack : cargo) {
            if (basket == null) ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), stack);
            else basket.deposit(world, stack);
        }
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
