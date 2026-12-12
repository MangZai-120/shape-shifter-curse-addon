package net.jackcooper.shapeShifterCurseAddon.loot;

import java.util.List;
import net.fabricmc.fabric.api.tag.convention.v1.ConventionalBlockTags;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.ChestBoatEntity;
import net.minecraft.entity.vehicle.ChestMinecartEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

public final class FigurineChestLoot {
    // Spectrum's preservation and heartbound chests use the singular convention tag.
    private static final TagKey<Block> CHEST = TagKey.of(RegistryKeys.BLOCK, new Identifier("c", "chest"));

    private FigurineChestLoot() {}

    public static void addBox(LootTable table, Inventory inventory, LootContextParameterSet parameters,
                              List<ItemStack> drops, int freeSlots, Random random) {
        Vec3d origin = parameters.getOptional(LootContextParameters.ORIGIN);
        if (origin == null || table == LootTable.EMPTY || !isChest(inventory, parameters, origin)) return;
        var world = parameters.getWorld();
        if (table == world.getServer().getLootManager().getLootTable(LootTables.SPAWN_BONUS_CHEST)) return;
        if (random.nextInt(4) != 0) return;

        ItemStack box = new ItemStack(RegAddonItems.FIGURINE_BLIND_BOX);
        if (drops.size() < freeSlots) {
            drops.add(box);
        } else {
            // A full modded chest must not lose existing loot to make room.
            ItemScatterer.spawn(world, origin.x, origin.y + 0.5, origin.z, box);
        }
    }

    private static boolean isChest(Inventory inventory, LootContextParameterSet parameters, Vec3d origin) {
        if (inventory instanceof ChestBlockEntity || inventory instanceof ChestMinecartEntity
                || inventory instanceof ChestBoatEntity) return true;
        if (inventory instanceof Entity) return false;
        // Personal loot inventories can be separate from the block that owns them.
        BlockState state = inventory instanceof BlockEntity block ? block.getCachedState()
                : parameters.getWorld().getBlockState(BlockPos.ofFloored(origin));
        return state.getBlock() instanceof ChestBlock || state.isIn(ConventionalBlockTags.CHESTS) || state.isIn(CHEST);
    }
}
