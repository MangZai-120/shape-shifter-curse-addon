package net.jackcooper.shapeShifterCurseAddon.skill;

import java.util.Objects;
import net.jackcooper.shapeShifterCurseAddon.ability.FrostSpikeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.ParasiticCombatTracker;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCastManager;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.Property;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

public final class FormSkillsHandler extends ScreenHandler {
    public static final int READY = 0, IN_COMBAT = 1, USING_SKILL = 2;
    private final PlayerEntity owner;
    private final Identifier form;
    private final Property lock = Property.create();

    public FormSkillsHandler(int syncId, PlayerEntity owner, @Nullable Identifier form) {
        super(FormSkills.SCREEN, syncId);
        this.owner = owner;
        this.form = form;
        addProperty(lock);
        if (owner instanceof ServerPlayerEntity player) lock.set(lockReason(player));
    }

    public @Nullable Identifier form() { return form; }
    public int lock() { return lock.get(); }

    private static int lockReason(ServerPlayerEntity player) {
        if (ParasiticCombatTracker.isInCombat(player)) return IN_COMBAT;
        if (FrostSpikeManager.hasActiveCharge(player) || SkillCastManager.get(player.getServerWorld()).hasActiveCast(player.getUuid())) {
            return USING_SKILL;
        }
        return READY;
    }

    @Override public void sendContentUpdates() {
        if (owner instanceof ServerPlayerEntity player) lock.set(lockReason(player));
        super.sendContentUpdates();
    }

    @Override public boolean onButtonClick(PlayerEntity actor, int button) {
        if (!(actor instanceof ServerPlayerEntity player) || actor != owner || !canUse(actor)
                || FormSkillLoadout.initial(form) == null || button < 0 || button >= 4) return false;
        lock.set(lockReason(player));
        if (lock.get() != READY) return false;
        FormSkills.LOADOUT.get(player).equip(form, button % 2 == 0, button / 2);
        return true;
    }

    @Override public boolean canUse(PlayerEntity player) {
        return player == owner && player.isAlive() && Objects.equals(form, FormIdMigration.canonical(FormUtils.getCurrentFormId(player)));
    }

    @Override public ItemStack quickMove(PlayerEntity player, int slot) { return ItemStack.EMPTY; }
}
