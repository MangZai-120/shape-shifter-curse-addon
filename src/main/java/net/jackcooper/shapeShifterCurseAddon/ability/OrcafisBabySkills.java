package net.jackcooper.shapeShifterCurseAddon.ability;

import dev.onyxstudios.cca.api.v3.component.ComponentKey;
import dev.onyxstudios.cca.api.v3.component.ComponentRegistry;
import dev.onyxstudios.cca.api.v3.component.sync.AutoSyncedComponent;
import dev.onyxstudios.cca.api.v3.component.tick.ClientTickingComponent;
import dev.onyxstudios.cca.api.v3.component.tick.ServerTickingComponent;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionManager;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisFamily;
import net.jackcooper.shapeShifterCurseAddon.item.OrcafisScaleArmorItem;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.power.FailAwareActiveSelfPower;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.jackcooper.shapeShifterCurseAddon.util.TrinketUtils;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.play.EntityPassengersSetS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.onixary.shapeShifterCurseFabric.event.SSCEvent;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Sync motion transitions and the resolved position of each jet pulse, including to new trackers. */
public final class OrcafisBabySkills implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<OrcafisBabySkills> STATE = ComponentRegistry.getOrCreate(
            new Identifier("ssc_addon", "orca_motion"), OrcafisBabySkills.class);
    public static final Identifier RUSH_ID = new Identifier("ssc_addon", "orca_rush");
    private static final String RUSH = RUSH_ID.toString();
    public static final Identifier BRAKE = new Identifier("ssc_addon", "orca_brake");
    public static final Identifier PLACE = new Identifier("ssc_addon", "orca_place");
    public static final Identifier IMPACT = new Identifier("ssc_addon", "orca_impact");
    public static final SoundEvent LAND_RAM = SoundEvent.of(new Identifier("ssc_addon", "orcafis_baby.land_ram"));
    private static final int LAND_RAM_TICKS = 159; // 7.92 seconds, including the fade-out.
    public static final int BITE = 1, SPIN = 2;
    private static final int WINDUP = 1, HOLDING = 2;
    private final PlayerEntity owner;
    private ServerWorld world;
    private long rushId = -1, attackStart, rushStart, jetStart;
    private long landRamEndsAt;
    private int attack, rushDuration;
    private boolean jet;
    private Vec3d jetEndpoint;
    private long jetSprayEnd;
    private LivingEntity prey;
    private OrcafisBabyRush rush;
    private long brakeTick = -1;
    private OrcafisGrip grip;
    private int clientGrip;
    private int heldId;
    private UUID heldUuid;
    private OrcafisBabyCombat.Sweep sweep;
    private OrcafisBabyTargets targets;
    private OrcafisHomeSwim homeSwim;
    OrcafisMining mining;
    boolean miningArea;

    public void followHome(@Nullable OrcafisHomeSwim swim) {
        homeSwim = swim;
    }

    public OrcafisBabySkills(PlayerEntity owner) {
        this.owner = owner;
    }

    OrcafisBabyTargets targets() {
        if (targets == null) targets = new OrcafisBabyTargets();
        return targets;
    }

    private void tickHitboxes() {
        boolean active = OrcafisBabyTargets.active(owner);
        if (active != (targets != null)) owner.calculateDimensions();
        if (active) targets().tick(owner);
        else targets = null;
    }

    @Override public void clientTick() {
        if (jetEndpoint != null && owner.getWorld().getTime() > jetSprayEnd) jetEndpoint = null;
        if (rushDuration > 0) {
            double dx = owner.getX() - owner.prevX, dz = owner.getZ() - owner.prevZ;
            if (dx * dx + dz * dz > .0016) owner.bodyYaw = OrcafisBabyRush.heading(dx, dz);
        }
        tickHitboxes();
    }

    public static boolean rushing(PlayerEntity p) { return STATE.get(p).rushDuration > 0; }
    public static boolean landRushing(PlayerEntity p) { return rushing(p) && OrcafisBabyRush.isDry(p); }

    public long rushStart() { return rushStart; }

    // The local player predicts travel. Scale each side's own velocity to preserve its vertical component.
    public void anchor(long start) {
        if (rushDuration > 0 && rushStart == start) owner.setVelocity(owner.getVelocity().multiply(.2, 1, .2));
    }

    public static boolean hitCobweb(PlayerEntity player, BlockPos pos, BlockState web) {
        OrcafisBabySkills state = STATE.get(player);
        if (state.rush == null || state.age(state.rushStart) >= state.rushDuration) return false;
        if (player instanceof ServerPlayerEntity serverPlayer && (state.world != serverPlayer.getWorld()
                || !canAct(serverPlayer) || !state.canContinueRush(serverPlayer))) return false;
        return state.rush.hitCobweb(player, pos, web);
    }

    public Vec3d pollWallImpact() {
        return rush == null ? Vec3d.ZERO : rush.pollWallImpact(owner);
    }

    static void sendImpact(ServerPlayerEntity player, float yaw, double speed) {
        if (!ServerPlayNetworking.canSend(player, IMPACT)) return;
        PacketByteBuf packet = PacketByteBufs.create();
        packet.writeByte(Math.round(yaw * 256 / 360));
        packet.writeByte((int) (255 * Math.min(1, speed)));
        ServerPlayNetworking.send(player, IMPACT, packet);
    }

    static void tryPlayLandRam(ServerPlayerEntity player) {
        OrcafisBabySkills state = STATE.get(player);
        long now = player.getServerWorld().getTime();
        if (now < state.landRamEndsAt || player.getRandom().nextInt(100) != 0) return;
        state.landRamEndsAt = now + LAND_RAM_TICKS;
        AddonSoundRange.playIncludingSource(player, LAND_RAM, .96f, 1);
    }

    /** The eight-second ice clip has six strokes. Smoothly accelerate its clock with the launch. */
    public static float landTicks(PlayerEntity p, float delta) {
        OrcafisBabySkills state = STATE.get(p);
        float t = state.age(state.rushStart) + delta;
        float ramp = Math.min(t, 18);
        return 2 * t - .8f * ramp * (1 - ramp / 36);
    }

    public static boolean diving(PlayerEntity p) {
        // The neck can break the surface a full block before the chest reaches it.
        return p.isSubmergedInWater() || p.isTouchingWater()
                && p.getWorld().getFluidState(p.getBlockPos().up()).isIn(FluidTags.WATER);
    }
    public static boolean surfing(PlayerEntity p) {
        return rushing(p) && !diving(p) && OrcafisBabyRush.canStart(p);
    }
    public static double waterline(PlayerEntity p) { return OrcafisBabyRush.waterline(p); }
    public static boolean jetting(PlayerEntity p) { return STATE.get(p).jet; }
    public boolean hasEffects() {
        return jetEndpoint != null || rushDuration > 0 || attack == SPIN || targets != null && owner.isTouchingWater();
    }
    public static int attack(PlayerEntity p) { return STATE.get(p).attack; }
    public static int attackTicks(PlayerEntity p) {
        OrcafisBabySkills state = STATE.get(p);
        if (state.attack == 0) return 0;
        int elapsed = state.age(state.attackStart);
        return state.carrying() ? 7 : elapsed;
    }
    private boolean gripping() {
        return clientGrip == WINDUP || grip != null && grip.pending() || carrying();
    }

    private boolean carrying() {
        return clientGrip == HOLDING || grip != null && grip.carrying();
    }

    public static boolean holdingPrey(PlayerEntity p) {
        return STATE.get(p).carrying();
    }

    /** The client can attach only a mob it actually tracks, including after numeric ID reuse. */
    public @Nullable MobEntity heldMob() {
        if (heldUuid == null) return null;
        var entity = owner.getWorld().getEntityById(heldId);
        return entity instanceof MobEntity mob && heldUuid.equals(mob.getUuid()) ? mob : null;
    }
    public static boolean climbing(PlayerEntity p) {
        return !p.isTouchingWater() && !rushing(p) && EvolutionTalents.isActive(p, "orca_climb") && p.isClimbing();
    }

    /** The receiver cannot reproduce all the owner's targeting rules (in particular their whitelist). */
    public Vec3d jetSprayPoint() {
        return jetEndpoint != null && owner.getWorld().getTime() <= jetSprayEnd ? jetEndpoint : null;
    }

    private int age(long start) { return (int) Math.max(0, owner.getWorld().getTime() - start); }

    /** Use the contact at each event, including snow and carpets over a different block. */
    public static BlockState contactSurface(PlayerEntity player) {
        BlockPos pos = player.getSteppingPos();
        BlockState top = player.getWorld().getBlockState(pos.up());
        return top.isIn(BlockTags.INSIDE_STEP_SOUND_BLOCKS)
                || top.isIn(BlockTags.COMBINATION_STEP_SOUND_BLOCKS) ? top : player.getWorld().getBlockState(pos);
    }

    public static void groundSound(Entity entity, boolean landing) {
        if (!(entity instanceof ServerPlayerEntity player) || player.isSilent() || player.isSpectator()) return;
        BlockState surface = contactSurface(player);
        if (surface.isAir()) return;
        BlockSoundGroup sounds = surface.getSoundGroup();
        SoundEvent sound = landing ? sounds.getFallSound() : sounds.getStepSound();
        float pitch = (landing ? .84f : 1.12f) + (player.getRandom().nextFloat() - .5f) * .08f;
        AddonSoundRange.playIncludingSource(player, sound, sounds.getVolume() * (landing ? .68f : .48f),
                sounds.getPitch() * pitch);
    }

    /** A placement is a one-shot gesture, not a state to replay to newly tracking players. */
    public static void placed(ServerPlayerEntity player, Hand hand, BlockPos pos) {
        PacketByteBuf packet = PacketByteBufs.create();
        packet.writeVarInt(player.getId());
        packet.writeEnumConstant(hand);
        packet.writeVarInt(Item.getRawId(player.getStackInHand(hand).getItem()));
        packet.writeBlockPos(pos);
        for (ServerPlayerEntity observer : PlayerLookup.tracking(player)) {
            if (observer != player && ServerPlayNetworking.canSend(observer, PLACE))
                ServerPlayNetworking.send(observer, PLACE, packet);
        }
        if (ServerPlayNetworking.canSend(player, PLACE)) ServerPlayNetworking.send(player, PLACE, packet);
    }

    public static void register() {
        Registry.register(Registries.SOUND_EVENT, LAND_RAM.getId(), LAND_RAM);
        OrcafisMining.register();
        // A walking player doesn't send a vanilla input packet. This one-shot modifier precedes
        // Apoli's ordinary activation and can never end a rush or grant a benefit on its own.
        ServerPlayNetworking.registerGlobalReceiver(BRAKE, (server, player, handler, buf, response) -> {
            if (buf.readableBytes() != Long.BYTES) return;
            long start = buf.readLong();
            server.execute(() -> {
                OrcafisBabySkills state = STATE.get(player);
                if (state.rush != null && state.rushStart == start && state.world == player.getWorld()) {
                    state.brakeTick = state.world.getTime();
                }
            });
        });
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (hand != Hand.MAIN_HAND || !(entity instanceof PlayerEntity mount) || !OrcafisBabyForm.is(mount)
                    || !player.getMainHandStack().isEmpty() || player.isSneaking() || !mount.isSneaking()
                    || FormUtils.cannotRide(player) || player.hasVehicle() || player.hasPassengers()
                    || mount.hasVehicle() || mount.hasPassengers()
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
        PlayerSessionCleanup.register((handler, server) -> clear(handler.player));
        ServerLivingEntityEvents.AFTER_DEATH.register((actor, source) -> {
            if (actor instanceof ServerPlayerEntity player) clear(player);
        });
        SSCEvent.FORM_CHANGE_END.register((player, previous, current) -> {
            if (previous instanceof OrcafisBabyForm && !(current instanceof OrcafisBabyForm)
                    && player instanceof ServerPlayerEntity serverPlayer) {
                clear(serverPlayer);
                // Revoke the mining modifier as soon as the form changes, before the next player tick.
                EvolutionManager.sync(serverPlayer);
                if (serverPlayer.getFirstPassenger() instanceof PlayerEntity) {
                    serverPlayer.removeAllPassengers();
                    serverPlayer.networkHandler.sendPacket(new EntityPassengersSetS2CPacket(serverPlayer));
                }
            }
        });
    }

    public static void clear(ServerPlayerEntity player) {
        OrcafisBabySkills state = STATE.get(player);
        state.mining = null;
        state.stop(player);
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
            if (rush != null) {
                boolean normal = world == player.getWorld() && validRush(player);
                if (normal && age(rushStart) < rushDuration && brakeTick >= 0 && age(brakeTick) <= 1
                        && OrcafisBabyRush.inWater(player)) {
                    OrcafisEscort.dock(player);
                    if (FormPerks.has(player, FormPerks.ANCHOR)) {
                        anchor(rushStart);
                        if (ServerPlayNetworking.canSend(player, BRAKE)) {
                            PacketByteBuf packet = PacketByteBufs.create();
                            packet.writeLong(rushStart);
                            ServerPlayNetworking.send(player, BRAKE, packet);
                        }
                    }
                }
                endRush(player, normal);
                return true;
            }
            if (GrudgeVines.bound(player) || player.isFallFlying() || player.getAbilities().flying) return false;
            if (!OrcafisBabyRush.canStart(player)) {
                player.sendMessage(Text.translatable("message.ssc_addon.orca.no_surface"), true);
                return false;
            }
            if (!SkillCooldowns.begin(player, RUSH)) return false;
            world = player.getServerWorld();
            rushId = SkillCooldowns.currentCastId(player, RUSH);
            rushDuration = EvolutionTalents.isActive(player, "orca_tide") ? 200 : 140;
            if (TrinketUtils.isWearing(player, RegAddonItems.WAVECHASER_RING)) rushDuration += 40;
            rushStart = world.getTime();
            rush = new OrcafisBabyRush(player);
            if (OrcafisBabyRush.inWater(player)) OrcafisFamily.rushing(player);
            SkillCooldowns.released(player, RUSH, rushId);
            SkillBarSync.countdown(player, RUSH, rushDuration);
            if (OrcafisBabyRush.inWater(player)) OrcafisEscort.start(player);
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
                jetEndpoint = null;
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
        if (rush != null && grip == null && canContinueRush(p)) grip = OrcafisGrip.prepare(p, target);
        p.swingHand(Hand.MAIN_HAND, true);
        p.resetLastAttackedTicks();
        STATE.sync(p);
    }

    private void endRush(ServerPlayerEntity p, boolean normal) {
        if (rush == null) return;
        boolean pursuit = normal && grip != null && grip.earned() && FormPerks.has(p, FormPerks.PURSUIT);
        if (grip != null) grip.release();
        grip = null;
        brakeTick = -1;
        rush = null;
        rushDuration = 0;
        if (SkillCooldowns.currentCastId(p, RUSH) == rushId) {
            if (pursuit) {
                int cooldown = SkillCooldowns.cooldown(p, RUSH);
                if (cooldown > 0) {
                    SkillCooldowns.retune(p, RUSH, rushId, Math.max(0, cooldown - 20));
                    p.sendMessage(Text.translatable("message.ssc_addon.orca.pursuit_used"), true);
                }
            }
            SkillCooldowns.ended(p, RUSH, rushId);
            SkillBarSync.clear(p, RUSH);
        }
        rushId = -1;
        STATE.sync(p);
    }

    private boolean canContinueRush(ServerPlayerEntity player) {
        return age(rushStart) < rushDuration && validRush(player);
    }

    private boolean validRush(ServerPlayerEntity player) {
        return SkillCooldowns.currentCastId(player, RUSH) == rushId && (grip == null || !rush.teleported(player))
                && !GrudgeVines.bound(player) && !player.getAbilities().flying && !player.isFallFlying();
    }

    static boolean clash(ServerPlayerEntity player, OrcafisBabyRush incoming, ServerPlayerEntity other) {
        OrcafisBabySkills state = STATE.get(other);
        if (state.rush == null || state.world != other.getWorld() || !canAct(other)
                || !state.canContinueRush(other) || !incoming.rebound(player, other, state.rush)) return false;
        // The caller ends its own rush when advance returns false. Stop the other side in the same tick.
        state.endRush(other, false);
        return true;
    }

    private void stop(ServerPlayerEntity p) {
        if (attack == 0 && !jet && rush == null) return;
        attack = 0;
        prey = null;
        jet = false;
        jetEndpoint = null;
        sweep = null;
        world = null;
        if (rush != null) endRush(p, false);
        else STATE.sync(p);
    }

    private void advanceRush(ServerPlayerEntity p) {
        if (!validRush(p)) {
            endRush(p, false);
        } else if (age(rushStart) >= rushDuration) {
            endRush(p, true);
        } else if (!rush.advance(p, grip == null ? null : grip.target)) {
            endRush(p, false);
        } else if (grip != null && grip.carrying()) {
            grip.carry(p, rush.step());
            if (!grip.carrying()) STATE.sync(p);
        } else if (grip != null && grip.pending() && (age(attackStart) > 7 || !OrcafisBabyRush.inWater(p))) {
            grip = null;
            STATE.sync(p);
        }
    }

    @Override public void serverTick() {
        tickHitboxes();
        if (owner.getFirstPassenger() instanceof ServerPlayerEntity rider && rider.isSubmergedIn(FluidTags.WATER)
                && TrinketUtils.isWearing(owner, RegAddonItems.TIDEBREATH_PENDANT)) {
            OrcafisScaleArmorItem.refreshWaterBreathing(rider);
        }
        if (attack == 0 && !jet && rush == null) return;
        if (!(owner instanceof ServerPlayerEntity p)) return;
        if (world != p.getWorld() || !canAct(p)) { stop(p); return; }
        if (rush != null) advanceRush(p);
        if (jet) {
            int time = age(jetStart);
            if (time == 1 || time == 12 || time == 23) {
                jetEndpoint = OrcafisBabyCombat.jet(p);
                // Preserve the short final spray even if its packet and the stop arrive together.
                jetSprayEnd = world.getTime() + (time == 23 ? 1 : 4);
                STATE.sync(p);
            }
            if (time >= 24) { jet = false; jetEndpoint = null; STATE.sync(p); }
        }
        if (attack != 0) {
            int time = age(attackStart);
            if (attack == BITE && time == 7) {
                boolean hit = OrcafisBabyCombat.bite(p, prey);
                if (grip != null && grip.pending()) {
                    if (!hit || !canAct(p) || !canContinueRush(p) || !grip.catchPrey(p)) grip = null;
                    // A local attack clock can run ahead of the server. Only a confirmed hit holds the jaw pose.
                    STATE.sync(p);
                }
            }
            if (attack == SPIN && time >= 8 && time <= 15) sweep.strike(p, time);
            if (time >= (attack == BITE ? 14 : 24) && !gripping()) {
                attack = 0;
                prey = null;
                sweep = null;
                STATE.sync(p);
            }
        }
        if (attack == 0 && !jet && rush == null) world = null;
    }

    public static Vec3d travel(PlayerEntity player, Vec3d input, boolean jumping) {
        OrcafisBabySkills state = STATE.get(player);
        if (state.homeSwim != null && !state.homeSwim.finished()) {
            state.homeSwim.steer();
            return Vec3d.ZERO;
        }
        if (state.rushDuration == 0 && !player.isTouchingWater()) return input;
        if (player.hasVehicle() || player.isFallFlying() || player.getAbilities().flying
                || !OrcafisBabyForm.is(player) || AbilityUseGuard.blocked(player)) return input;
        int elapsed = state.age(state.rushStart);
        int vertical = (jumping ? 1 : 0) - (player.isSneaking() ? 1 : 0);
        if (state.rushDuration > 0 && elapsed < state.rushDuration) {
            if (state.rush == null) state.rush = new OrcafisBabyRush(player);
            return state.rush.steer(player, input, elapsed, vertical, state.gripping() && state.age(state.attackStart) < 7);
        }
        if (player.isTouchingWater()) OrcafisBabyRush.swim(player, vertical);
        return input;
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
        if (attack == BITE && gripping()) {
            buf.writeByte(carrying() ? HOLDING : WINDUP);
            if (grip != null && grip.carrying() && !owner.isInvisibleTo(viewer)
                    && !grip.target.isInvisibleTo(viewer) && !DomainManager.blocksTargeting(viewer, owner)
                    && !DomainManager.blocksTargeting(viewer, grip.target)
                    && PlayerLookup.tracking(grip.target).contains(viewer)) {
                buf.writeInt(grip.target.getId());
                buf.writeUuid(grip.target.getUuid());
            }
        }
        if (jet && jetSprayPoint() != null) {
            buf.writeByte((int) (jetSprayEnd - owner.getWorld().getTime() + 1));
            buf.writeDouble(jetEndpoint.x);
            buf.writeDouble(jetEndpoint.y);
            buf.writeDouble(jetEndpoint.z);
        }
    }
    @Override public void applySyncPacket(PacketByteBuf buf) {
        rushDuration = buf.readVarInt();
        long start = rushDuration > 0 ? buf.readLong() : 0;
        if (rushDuration == 0 || rushStart != start) rush = null;
        rushStart = start;
        jet = buf.readBoolean();
        if (jet) jetStart = buf.readLong();
        attack = buf.readUnsignedByte();
        if (attack != 0) attackStart = buf.readLong();
        // Older bite updates ended at attackStart. The optional phase never overlaps jet data.
        clientGrip = attack == BITE && !jet && buf.isReadable() ? buf.readUnsignedByte() : 0;
        heldUuid = null;
        if (clientGrip == HOLDING && buf.readableBytes() >= Integer.BYTES + 2 * Long.BYTES) {
            heldId = buf.readInt();
            heldUuid = buf.readUuid();
        }
        if (jet) {
            jetEndpoint = null;
            if (buf.isReadable()) {
                // Local ticks can lag the server clock. Only replay the remaining visible ticks.
                jetSprayEnd = owner.getWorld().getTime() + buf.readUnsignedByte();
                jetEndpoint = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            }
        } else if (jetSprayEnd > owner.getWorld().getTime() + 2) {
            jetEndpoint = null;
        }
    }
}
