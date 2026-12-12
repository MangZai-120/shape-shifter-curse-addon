package net.jackcooper.shapeShifterCurseAddon.ability;

import dev.onyxstudios.cca.api.v3.component.sync.AutoSyncedComponent;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.entity.GuardianFoxfireEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.SoulLanternEntity;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkills;
import net.jackcooper.shapeShifterCurseAddon.spell.FormSpellStyle;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Direction;
import net.onixary.shapeShifterCurseFabric.mana.RegManaComponent;

/** The player owns unspent charges; the orbiting entities only represent them in the current world. */
public final class FamiliarMemorySkills implements AutoSyncedComponent {
    public static final Identifier INPUT = new Identifier("ssc_addon", "familiar_memory_input");
    public static final int LANTERN_COST = 12, FOXFIRE_COST = 18;
    private static final Identifier SP_REGEN_PAUSE = new Identifier("ssc_addon", "form_familiar_fox_sp_mana_regen_regen_pause_timer");
    private static final Identifier RED_REGEN_PAUSE = new Identifier("ssc_addon", "form_familiar_fox_red_mana_regen_regen_pause_timer");
    private static final String FIRE = "ssc_addon:guardian_foxfire", LAMP = "ssc_addon:soul_lantern";
    private final PlayerEntity owner;
    private final GuardianFoxfireEntity[] orbit = new GuardianFoxfireEntity[3];
    private int remaining;
    private boolean empowered, fireDown, repeat, lampDown;
    private long nextShotMs;
    private long lastSearchTick = Long.MIN_VALUE;

    public FamiliarMemorySkills(PlayerEntity owner) { this.owner = owner; }
    public int remaining() { return remaining; }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(INPUT, (server, player, handler, buf, sender) -> {
            if (buf.readableBytes() != 2) return;
            int index = buf.readUnsignedByte();
            boolean down = buf.readBoolean();
            if (index != 2 && index != 3) return;
            server.execute(() -> FormSkills.FLAMES.get(player).input(player, index, down));
        });
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            for (ServerPlayerEntity player : world.getPlayers()) FormSkills.FLAMES.get(player).tick(player);
        });
        PlayerSessionCleanup.register((handler, server) -> FormSkills.FLAMES.get(handler.player).clearOrbit());
    }

    private static boolean available(ServerPlayerEntity player, int index) {
        Identifier form = FormUtils.getCurrentFormId(player);
        return player.isAlive() && !player.isSpectator() && FormSkillLoadout.familiar(form)
                && FormSkillLoadout.slotOf(player, form, index) >= 0;
    }

    public void input(ServerPlayerEntity player, int index, boolean down) {
        if (down && player.currentScreenHandler != player.playerScreenHandler) return;
        if (index == 2) {
            if (down && !lampDown && available(player, index) && !AbilityUseGuard.blocked(player)) placeLamp(player);
            lampDown = down;
            return;
        }
        if (!down) { fireDown = repeat = false; return; }
        if (fireDown || !available(player, 3) || AbilityUseGuard.blocked(player)) return;
        fireDown = true;
        if (remaining > 0) {
            repeat = true;
            fire(player);
        } else {
            KillEmpowerState state = KillEmpowerManager.readState(player);
            if (!canStart(player, FIRE, state) || !pay(player, state, FOXFIRE_COST)) return;
            empowered = state.hasReady();
            remaining = 3;
            nextShotMs = 0;
            restoreOrbit(player);
            FormSkills.FLAMES.sync(player);
            player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 0.7F, 1.55F);
        }
    }

    private static boolean canStart(ServerPlayerEntity player, String skill, KillEmpowerState state) {
        // An empowered cast leaves the ordinary cooldown running, just like an empowered breath.
        return state.hasReady() ? SkillCooldowns.spec(player, skill) != null : SkillCooldowns.ready(player, skill);
    }

    private static boolean pay(ServerPlayerEntity player, KillEmpowerState state, int cost) {
        if (state.hasReady()) KillEmpowerManager.writeState(player, state.consume());
        else {
            var mana = RegManaComponent.MANA.get(player);
            if (mana.getMana() < cost) {
                player.sendMessage(Text.translatable("gui.ssc_addon.form_skills.need_mana", cost), true);
                return false;
            }
            mana.consumeMana(cost);
            PowerUtils.setResourceValueAndSync(player, FormUtils.isFamiliarFoxRed(player) ? RED_REGEN_PAUSE : SP_REGEN_PAUSE, 120);
        }
        return true;
    }

    private static void placeLamp(ServerPlayerEntity player) {
        KillEmpowerState state = KillEmpowerManager.readState(player);
        if (!canStart(player, LAMP, state)) return;
        HitResult hit = player.raycast(16, 1F, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK || block.getSide() != Direction.UP) {
            player.sendMessage(Text.translatable("gui.ssc_addon.form_skills.aim_ground"), true);
            return;
        }
        if (!pay(player, state, LANTERN_COST)) return;
        SoulLanternEntity lamp = new SoulLanternEntity(SscAddon.SOUL_LANTERN_ENTITY, player.getWorld());
        lamp.place(player, hit.getPos());
        player.getWorld().spawnEntity(lamp);
        if (!state.hasReady()) SkillCooldowns.force(player, LAMP, SkillCooldowns.cooldown(player, LAMP));
    }

    private void fire(ServerPlayerEntity player) {
        long tick = player.getServer().getOverworld().getTime();
        long now = tick * 50;
        if (remaining == 0 || now + 25 < nextShotMs || lastSearchTick == tick) return;
        lastSearchTick = tick;
        LivingEntity target = FormSpellStyle.findTarget(player, 32, 30, GuardianFoxfireEntity::canLockOn);
        if (target == null) return;
        restoreOrbit(player);
        GuardianFoxfireEntity shot = orbit[remaining - 1];
        if (shot == null) return;
        shot.launch(target, empowered);
        orbit[--remaining] = null;
        // Round each scheduled shot to the nearest game tick; a late tap starts a fresh interval.
        nextShotMs = (Math.abs(now - nextShotMs) <= 25 ? nextShotMs : now) + 330;
        if (remaining == 0) {
            repeat = false;
            if (!empowered) SkillCooldowns.force(player, FIRE, SkillCooldowns.cooldown(player, FIRE));
        }
        FormSkills.FLAMES.sync(player);
        player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 0.35F, 1.8F);
    }

    private void tick(ServerPlayerEntity player) {
        if (remaining == 0) return;
        if (!available(player, 3)) { clearOrbit(); return; }
        restoreOrbit(player);
        if (AbilityUseGuard.blocked(player) || player.currentScreenHandler != player.playerScreenHandler) fireDown = repeat = false;
        if (repeat) fire(player);
    }

    private void restoreOrbit(ServerPlayerEntity player) {
        for (int i = 0; i < remaining; i++) {
            GuardianFoxfireEntity old = orbit[i];
            if (old != null && !old.isRemoved() && old.getWorld() == player.getWorld()) continue;
            if (old != null) old.discard();
            var flame = new GuardianFoxfireEntity(SscAddon.GUARDIAN_FOXFIRE_ENTITY, player.getWorld());
            flame.orbit(player, i);
            orbit[i] = player.getWorld().spawnEntity(flame) ? flame : null;
        }
    }

    public boolean owns(int index, GuardianFoxfireEntity entity) {
        return index >= 0 && index < remaining && orbit[index] == entity;
    }

    private void clearOrbit() {
        fireDown = lampDown = repeat = false;
        for (int i = 0; i < orbit.length; i++) {
            if (orbit[i] != null) orbit[i].discard();
            orbit[i] = null;
        }
    }

    @Override public boolean shouldSyncWith(ServerPlayerEntity recipient) { return recipient == owner; }
    @Override public void writeToNbt(NbtCompound nbt) {
        nbt.putInt("charges", remaining);
        if (remaining > 0) {
            nbt.putBoolean("empowered", empowered);
            nbt.putLong("nextShotMs", nextShotMs);
        }
    }
    @Override public void readFromNbt(NbtCompound nbt) {
        remaining = Math.max(0, Math.min(3, nbt.getInt("charges")));
        empowered = nbt.getBoolean("empowered");
        nextShotMs = nbt.getLong("nextShotMs");
    }
}
