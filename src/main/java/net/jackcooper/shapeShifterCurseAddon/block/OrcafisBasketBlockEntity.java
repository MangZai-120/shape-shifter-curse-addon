package net.jackcooper.shapeShifterCurseAddon.block;

import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisFamily;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;

public final class OrcafisBasketBlockEntity extends BlockEntity {
    private UUID mother;
    // Keep the inventory behind the family check, including while the screen is open. No hopper access.
    private final SimpleInventory contents = new SimpleInventory(54) {
        @Override public boolean canPlayerUse(PlayerEntity player) {
            return player instanceof ServerPlayerEntity child && allows(child);
        }

        @Override public void markDirty() {
            super.markDirty();
            OrcafisBasketBlockEntity.this.markDirty();
        }
    };

    OrcafisBasketBlockEntity(BlockPos pos, BlockState state) {
        super(OrcafisBasketBlock.type, pos, state);
    }

    public void bind(UUID mother) {
        this.mother = mother;
        markDirty();
    }

    public boolean belongsTo(UUID family) { return family.equals(mother); }

    boolean bound() { return mother != null; }

    boolean allows(ServerPlayerEntity child) {
        return mother != null && child.getWorld() == world && child.isAlive() && !child.isSpectator()
                && Inventory.canPlayerUse(this, child) && OrcafisFamily.canUseBasket(child, mother);
    }

    void open(ServerPlayerEntity child) {
        if (!allows(child)) {
            child.sendMessage(Text.translatable("orcafis_family.ssc_addon.basket_private"), true);
            return;
        }
        child.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (id, inventory, player) -> GenericContainerScreenHandler.createGeneric9x6(id, inventory, contents),
                getCachedState().getBlock().getName()));
    }

    public void deposit(ServerWorld server, ItemStack stack) {
        ItemStack rest = contents.addStack(stack);
        if (!rest.isEmpty()) ItemScatterer.spawn(server, pos.getX(), pos.getY() + 1, pos.getZ(), rest);
    }

    void spill(ServerWorld server) {
        ItemScatterer.spawn(server, pos, contents);
        contents.clear();
    }

    // Preserve slot indices. SimpleInventory's list format compacts stacks and merges matching items.
    @Override protected void writeNbt(NbtCompound tag) {
        super.writeNbt(tag);
        if (mother != null) tag.putUuid("Mother", mother);
        DefaultedList<ItemStack> slots = DefaultedList.ofSize(contents.size(), ItemStack.EMPTY);
        for (int i = 0; i < slots.size(); i++) slots.set(i, contents.getStack(i));
        Inventories.writeNbt(tag, slots);
    }

    @Override public void readNbt(NbtCompound tag) {
        super.readNbt(tag);
        mother = tag.containsUuid("Mother") ? tag.getUuid("Mother") : null;
        DefaultedList<ItemStack> slots = DefaultedList.ofSize(contents.size(), ItemStack.EMPTY);
        Inventories.readNbt(tag, slots);
        for (int i = 0; i < slots.size(); i++) contents.setStack(i, slots.get(i));
    }
}
