package net.jackcooper.shapeShifterCurseAddon.state;

import dev.onyxstudios.cca.api.v3.component.tick.ServerTickingComponent;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.block.Figurine;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks;
import net.jackcooper.shapeShifterCurseAddon.compat.EasyAuthBalanceCompatibility;
import net.jackcooper.shapeShifterCurseAddon.network.FigurineRevealPacket;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import org.slf4j.LoggerFactory;

/** Saved with the inventory. Only the current connection can finish a live reveal. */
public final class PendingFigurine implements ServerTickingComponent {
    private final PlayerEntity owner;
    private Figurine reward;
    private int slot = -1;
    private UUID openingId;

    public PendingFigurine(PlayerEntity owner) {
        this.owner = owner;
    }

    public static PendingFigurine get(ServerPlayerEntity player) {
        return RegPendingFigurine.KEY.get(player);
    }

    public boolean hasReward() {
        return reward != null;
    }

    public void open(ServerPlayerEntity player, Figurine form, Hand hand, boolean emptiedHand) {
        reward = form;
        if (emptiedHand) {
            slot = hand == Hand.OFF_HAND ? PlayerInventory.OFF_HAND_SLOT : player.getInventory().selectedSlot;
        }
        // The client must see the paid stack (including an empty offhand) before the reveal.
        player.playerScreenHandler.sendContentUpdates();
        if (FigurineRevealPacket.supportedBy(player)) {
            openingId = UUID.randomUUID();
            new FigurineRevealPacket(form, hand, openingId).send(player);
        } else {
            // Clients without the close handshake have no pending screen to wait for.
            var label = RegAddonBlocks.FORM_FIGURINE.stackFor(form).getName();
            player.sendMessage(Text.translatable("message.ssc_addon.figurine_blind_box.opened", label), true);
            player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ITEM_BUNDLE_DROP_CONTENTS,
                    SoundCategory.PLAYERS, 1, 1);
        }
    }

    public void finish(UUID id) {
        if (id.equals(openingId)) openingId = null;
    }

    @Override public void serverTick() {
        if (reward == null || openingId != null) return;
        if (!(owner instanceof ServerPlayerEntity player) || !player.isAlive() || player.isDisconnected()
                || !EasyAuthBalanceCompatibility.canSynchronize(player)) return;

        ItemStack stack = RegAddonBlocks.FORM_FIGURINE.stackFor(reward);
        int originalSlot = slot;
        reward = null;
        slot = -1;
        PlayerInventory inventory = player.getInventory();
        if (originalSlot >= 0 && inventory.getStack(originalSlot).isEmpty()) {
            inventory.setStack(originalSlot, stack);
            inventory.markDirty();
        } else {
            inventory.offerOrDrop(stack);
        }
        player.playerScreenHandler.sendContentUpdates();
    }

    @Override public void writeToNbt(NbtCompound nbt) {
        if (reward == null) return;
        nbt.putString("Form", reward.asString());
        nbt.putInt("Slot", slot);
    }

    @Override public void readFromNbt(NbtCompound nbt) {
        // Login and respawn end the old screen. Never wait for a receipt from the old player.
        openingId = null;
        reward = null;
        slot = -1;
        if (!nbt.contains("Form")) return;
        reward = Figurine.byName(nbt.getString("Form")).orElse(null);
        if (reward == null) {
            LoggerFactory.getLogger("ssc_addon").warn("Unknown pending figurine {} for {}", nbt.get("Form"), owner.getUuid());
            return;
        }
        int saved = nbt.contains("Slot", NbtElement.INT_TYPE) ? nbt.getInt("Slot") : -1;
        slot = PlayerInventory.isValidHotbarIndex(saved) || saved == PlayerInventory.OFF_HAND_SLOT ? saved : -1;
    }
}
