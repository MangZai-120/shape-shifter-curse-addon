package net.jackcooper.shapeShifterCurseAddon.ability;

import dev.onyxstudios.cca.api.v3.component.ComponentKey;
import dev.onyxstudios.cca.api.v3.component.ComponentRegistry;
import dev.onyxstudios.cca.api.v3.component.sync.AutoSyncedComponent;
import dev.onyxstudios.cca.api.v3.component.tick.ClientTickingComponent;
import dev.onyxstudios.cca.api.v3.component.tick.ServerTickingComponent;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.power.FailAwareActiveSelfPower;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.play.EntityPassengersSetS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.event.SSCEvent;

/** Motion is transient. Only start/end transitions are synchronized, including to newly tracking players. */
public final class OrcafisBabySkills implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<OrcafisBabySkills> STATE = ComponentRegistry.getOrCreate(
            new Identifier("ssc_addon", "orca_motion"), OrcafisBabySkills.class);
    private static final String RUSH = "ssc_addon:orca_rush";
    static final SoundEvent LAND_RAM = SoundEvent.of(new Identifier("ssc_addon", "orcafis_baby.land_ram"));
    public static final int BITE = 1, SPIN = 2;
    private final PlayerEntity owner;
    private ServerWorld world;
    private long rushId = -1, attackStart, rushStart, jetStart;
    private int attack, rushDuration;
    private boolean jet;
    private LivingEntity prey;
    private OrcafisBabyRush rush;
    private OrcafisBabyCombat.Sweep sweep;
    private OrcafisBabyTargets targets;

    public OrcafisBabySkills(PlayerEntity owner) {
        this.owner = owner;
    }

    OrcafisBabyTargets targets() {
        if (targets == null) targets = new OrcafisBabyTargets();
        return targets;
    }

    private void tickHitboxes() {
        if (OrcafisBabyTargets.active(owner)) targets().tick(owner);
        else targets = null;
    }

    @Override public void clientTick() {
        tickHitboxes();
    }

    public static boolean rushing(PlayerEntity p) { return STATE.get(p).rushDuration > 0; }
    public static boolean landRushing(PlayerEntity p) { return rushing(p) && OrcafisBabyRush.isDry(p); }
    public static boolean surfing(PlayerEntity p) { return rushing(p) && OrcafisBabyRush.canStart(p); }
    public static boolean jetting(PlayerEntity p) { return STATE.get(p).jet; }
    public boolean hasEffects() { return jet || rushDuration > 0 || attack == SPIN; }
    public static int attack(PlayerEntity p) { return STATE.get(p).attack; }
    public static int attackTicks(PlayerEntity p) {
        OrcafisBabySkills state = STATE.get(p);
        return state.attack == 0 ? 0 : state.age(state.attackStart);
    }
    public static boolean climbing(PlayerEntity p) {
        return !p.isTouchingWater() && !rushing(p) && EvolutionTalents.isActive(p, "orca_climb") && p.isClimbing();
    }

    public boolean jetSpray() {
        if (!jet) return false;
        int tick = age(jetStart);
        return tick <= 26 && tick % 11 <= 4;
    }

    private int age(long start) { return (int) Math.max(0, owner.getWorld().getTime() - start); }

    public static void register() {
        Registry.register(Registries.SOUND_EVENT, LAND_RAM.getId(), LAND_RAM);
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (hand != Hand.MAIN_HAND || !(entity instanceof PlayerEntity mount) || !OrcafisBabyForm.is(mount)
                    || !player.getMainHandStack().isEmpty() || player.isSneaking() || !mount.isSneaking()
                    || player.hasVehicle() || player.hasPassengers() || mount.hasVehicle() || mount.hasPassengers()
                    || !mount.isAlive() || !player.isAlive() || player.isSpectator() || mount.isSpectator()
                    || player.isSleeping() || mount.isSleeping() || AbilityUseGuard.blocked(mount)
                    || AbilityUseGuard.blocked(player) || player.squaredDistanceTo(mount) > 16) return ActionResult.PASS;
            if (!world.isClient && player.startRiding(mount)) {
                AddonSoundRange.playIncludingSource(mount, SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, .65f, 1.15f);
            }
            return ActionResult.SUCCESS;
        });
        AttackEntityCallback.EVENT.register((p, w, hand, target, hit) -> {
            if (hand != Hand.MAIN_HAND || !p.getMainHandStack().isEmpty() || !OrcafisBabyForm.is(p)
                    || !(target instanceof LivingEntity living) || p.isSpectator()) return ActionResult.PASS;
            if (w.isClient) return ActionResult.PASS;
            if (p instanceof ServerPlayerEntity player) STATE.get(player).bite(player, living);
            return ActionResult.FAIL;
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATE.get(handler.player).stop(handler.player));
        ServerLivingEntityEvents.AFTER_DEATH.register((actor, source) -> {
            if (actor instanceof ServerPlayerEntity player) STATE.get(player).stop(player);
        });
        SSCEvent.FORM_CHANGE_END.register((player, previous, current) -> {
            if (previous instanceof OrcafisBabyForm && !(current instanceof OrcafisBabyForm)
                    && player instanceof ServerPlayerEntity serverPlayer) {
                STATE.get(player).stop(serverPlayer);
                if (serverPlayer.getFirstPassenger() instanceof PlayerEntity) {
                    serverPlayer.removeAllPassengers();
                    serverPlayer.networkHandler.sendPacket(new EntityPassengersSetS2CPacket(serverPlayer));
                }
            }
        });
    }

    private static boolean canAct(ServerPlayerEntity player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator() && !player.hasVehicle()
                && !player.isSleeping() && !player.hasStatusEffect(SscAddon.PURIFIED)
                && OrcafisBabyForm.is(player) && !AbilityUseGuard.blocked(player);
    }

    public static void use(Entity actor, String skill) {
        if (actor instanceof ServerPlayerEntity player && canAct(player) && !AbilityUseGuard.cannotStart(player)
                && !SkillBlocker.isSkillBlocked(player, "orcafis_baby", skill)
                && STATE.get(player).start(player, skill)) return;
        if (!skill.equals("orca_rush")) FailAwareActiveSelfPower.markFail();
    }

    private boolean start(ServerPlayerEntity player, String skill) {
        if (skill.equals("orca_rush")) {
            if (rush != null) { endRush(player); return true; }
            if (GrudgeVines.bound(player) || player.isFallFlying() || player.getAbilities().flying) return false;
            if (!OrcafisBabyRush.canStart(player)) {
                player.sendMessage(Text.translatable("message.ssc_addon.orca.no_surface"), true);
                return false;
            }
            if (!SkillCooldowns.begin(player, RUSH)) return false;
            world = player.getServerWorld();
            rushId = SkillCooldowns.currentCastId(player, RUSH);
            rushDuration = EvolutionTalents.isActive(player, "orca_tide") ? 200 : 140;
            rushStart = world.getTime();
            rush = new OrcafisBabyRush(player);
            SkillCooldowns.released(player, RUSH, rushId);
            SkillBarSync.countdown(player, RUSH, rushDuration);
            OrcafisBabyRush.launchSound(player);
        } else {
            if (attack != 0 || jet || !EvolutionTalents.isActive(player, skill)) return false;
            world = player.getServerWorld();
            if (skill.equals("orca_spin")) {
                attack = SPIN;
                attackStart = world.getTime();
                sweep = new OrcafisBabyCombat.Sweep(player);
                AddonSoundRange.playIncludingSource(player, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, .85f, .65f);
            } else if (skill.equals("orca_jet")) {
                jetStart = world.getTime();
                jet = true;
                AddonSoundRange.playIncludingSource(player, SoundEvents.ITEM_BUCKET_EMPTY, .76f, 1.45f);
            } else return false;
        }
        STATE.sync(player);
        return true;
    }

    private void bite(ServerPlayerEntity p, LivingEntity target) {
        if (attack != 0 || jet || !canAct(p) || !OrcafisBabyCombat.enemy(p, target)
                || target.squaredDistanceTo(p) > (target instanceof PlayerEntity other && OrcafisBabyTargets.active(other) ? 36 : 25)
                || !p.canSee(target)) return;
        world = p.getServerWorld();
        attack = BITE;
        attackStart = world.getTime();
        prey = target;
        p.swingHand(Hand.MAIN_HAND, true);
        p.resetLastAttackedTicks();
        STATE.sync(p);
    }

    private void endRush(ServerPlayerEntity p) {
        rush = null;
        rushDuration = 0;
        if (SkillCooldowns.currentCastId(p, RUSH) == rushId) {
            SkillCooldowns.ended(p, RUSH, rushId);
            SkillBarSync.clear(p, RUSH);
        }
        rushId = -1;
        STATE.sync(p);
    }

    private void stop(ServerPlayerEntity p) {
        if (attack == 0 && !jet && rush == null) return;
        attack = 0;
        prey = null;
        jet = false;
        sweep = null;
        world = null;
        if (rush != null) endRush(p);
        else STATE.sync(p);
    }

    @Override public void serverTick() {
        tickHitboxes();
        if (attack == 0 && !jet && rush == null) return;
        if (!(owner instanceof ServerPlayerEntity p)) return;
        if (world != p.getWorld() || !canAct(p)) { stop(p); return; }
        if (rush != null) {
            if (age(rushStart) >= rushDuration || !SkillCooldowns.isCasting(p, RUSH)
                    || GrudgeVines.bound(p) || p.getAbilities().flying || p.isFallFlying() || !rush.advance(p)) {
                endRush(p);
            }
        }
        if (jet) {
            int time = age(jetStart);
            if (time == 1 || time == 12 || time == 23) OrcafisBabyCombat.jet(p);
            if (time >= 24) { jet = false; STATE.sync(p); }
        }
        if (attack != 0) {
            int time = age(attackStart);
            if (attack == BITE && time == 7) OrcafisBabyCombat.bite(p, prey);
            if (attack == SPIN && time >= 8 && time <= 15) sweep.strike(p, time);
            if (time >= (attack == BITE ? 14 : 24)) {
                attack = 0;
                prey = null;
                sweep = null;
                STATE.sync(p);
            }
        }
        if (attack == 0 && !jet && rush == null) world = null;
    }

    public static void travel(PlayerEntity player, Vec3d input) {
        OrcafisBabySkills state = STATE.get(player);
        if (state.rushDuration == 0) return;
        int elapsed = state.age(state.rushStart);
        if (elapsed < state.rushDuration && !player.hasVehicle() && !player.isFallFlying()
                && !player.getAbilities().flying && OrcafisBabyForm.is(player)
                && !AbilityUseGuard.blocked(player)) OrcafisBabyRush.steer(player, input, elapsed);
    }

    public static boolean armored(PlayerEntity p) {
        return rushing(p) && EvolutionTalents.isActive(p, "orca_armor");
    }

    @Override public void writeToNbt(NbtCompound tag) {}
    @Override public void readFromNbt(NbtCompound tag) {}
    @Override public void writeSyncPacket(PacketByteBuf buf, ServerPlayerEntity viewer) {
        buf.writeVarInt(rushDuration);
        if (rushDuration > 0) buf.writeLong(rushStart);
        buf.writeBoolean(jet);
        if (jet) buf.writeLong(jetStart);
        buf.writeByte(attack);
        if (attack != 0) buf.writeLong(attackStart);
    }
    @Override public void applySyncPacket(PacketByteBuf buf) {
        rushDuration = buf.readVarInt();
        if (rushDuration > 0) rushStart = buf.readLong();
        jet = buf.readBoolean();
        if (jet) jetStart = buf.readLong();
        attack = buf.readUnsignedByte();
        if (attack != 0) attackStart = buf.readLong();
    }
}
