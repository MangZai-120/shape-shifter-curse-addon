package net.jackcooper.shapeShifterCurseAddon.skill;

import java.util.Objects;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.FrostSpikeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMemorySkills;
import net.jackcooper.shapeShifterCurseAddon.ability.ParasiticCombatTracker;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowMemorySkills;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCastManager;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.text.Text;
import net.minecraft.screen.Property;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

public final class FormSkillsHandler extends ScreenHandler {
    public static final int READY = 0, IN_COMBAT = 1, USING_SKILL = 2;
    private final PlayerEntity owner;
    public static final int LEARN = 16;
    private final Identifier form;
    private final Hand memoryHand;
    private final Property lock = Property.create();
    private final Property hasMemory = Property.create();

    public FormSkillsHandler(int syncId, PlayerEntity owner, @Nullable Identifier form) {
        this(syncId, owner, form, null);
    }

    public FormSkillsHandler(int syncId, PlayerEntity owner, @Nullable Identifier form, @Nullable Hand memoryHand) {
        super(FormSkills.SCREEN, syncId);
        this.memoryHand = memoryHand;
        this.owner = owner;
        this.form = form;
        addProperty(lock);
        addProperty(hasMemory);
        if (owner instanceof ServerPlayerEntity player) {
            lock.set(lockReason(player));
            hasMemory.set(memoryInHand() ? 1 : 0);
        }
    }

    public @Nullable Identifier form() { return form; }
    public boolean learning() { return memoryHand != null; }
    private boolean memoryInHand() { return learning() && owner.getStackInHand(memoryHand).isOf(FormSkillLoadout.learningItem(form)); }
    public boolean holdsMemory() { return owner instanceof ServerPlayerEntity ? memoryInHand() : hasMemory.get() != 0; }
    public int lock() { return lock.get(); }

    private static int lockReason(ServerPlayerEntity player) {
        if (ParasiticCombatTracker.isInCombat(player)) return IN_COMBAT;
        if (player.hasStatusEffect(SscAddon.PLAYING_DEAD) || FrostSpikeManager.hasActiveSkill(player) || MancianimaMemorySkills.isActive(player)
                || SnowMemorySkills.hasActiveCast(player)
                || SkillCastManager.get(player.getServerWorld()).hasActiveCast(player.getUuid())) {
            return USING_SKILL;
        }
        return READY;
    }

    @Override public void sendContentUpdates() {
        if (owner instanceof ServerPlayerEntity player) {
            lock.set(lockReason(player));
            hasMemory.set(memoryInHand() ? 1 : 0);
        }
        super.sendContentUpdates();
    }

    @Override public boolean onButtonClick(PlayerEntity actor, int button) {
        if (!(actor instanceof ServerPlayerEntity player) || !canUse(actor)) return false;
        FormSkillLoadout loadout = FormSkills.LOADOUT.get(player);
        // 0..15 equip (catalog index * 2 + physical slot), 16+ learn (catalog index).
        // The catalog index identifies the edited stance, independently of the active stance.
        lock.set(lockReason(player));
        if (lock.get() != READY && (button < LEARN || FormSkillLoadout.snowFox(form))) return false;
        if (button >= LEARN) {
            if (!holdsMemory() || !loadout.learn(form, button - LEARN)) return false;
            if (!player.getAbilities().creativeMode) player.getStackInHand(memoryHand).decrement(1);
            player.playerScreenHandler.sendContentUpdates();
            return true;
        }
        if (button < 0 || !loadout.knows(form, button / 2)) return false;
        boolean primary = button % 2 == 0;
        String selected = FormSkillLoadout.skill(form, button / 2);
        FormSkillLoadout.Pair old = loadout.equipped(form, button / 2 >= FormSkillLoadout.RANGED_START);
        if (FormSkillLoadout.GUARDIAN.equals(old.slot(primary)) && !selected.equals(old.slot(!primary))
                && !selected.equals(old.slot(primary)) && FormSkills.FLAMES.get(player).remaining() > 0) {
            player.sendMessage(Text.translatable("gui.ssc_addon.form_skills.expend_foxfire"), true);
            return false;
        }
        loadout.equip(form, primary, button / 2);
        return true;
    }

    @Override public boolean canUse(PlayerEntity player) {
        return player == owner && player.isAlive() && Objects.equals(form, FormIdMigration.canonical(FormUtils.getCurrentFormId(player)));
    }

    @Override public ItemStack quickMove(PlayerEntity player, int slot) { return ItemStack.EMPTY; }
}
