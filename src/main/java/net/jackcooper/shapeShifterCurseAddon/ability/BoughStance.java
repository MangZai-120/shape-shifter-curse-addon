package net.jackcooper.shapeShifterCurseAddon.ability;

import com.google.common.collect.MapMaker;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.World;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.BoughProjectileAccessor;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypeFilter;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class BoughStance {
    public static final Identifier TOGGLE = new Identifier("ssc_addon", "bough_toggle");
    public static final Identifier MISS = new Identifier("ssc_addon", "bough_tail_miss");
    public static final Identifier ANIMATE = new Identifier("ssc_addon", "bough_tail_attack");
    public static final Identifier ANIMATED_TRAIL = new Identifier("ssc_addon", "bough_animated_trail");
    public static final Identifier PARRY = new Identifier("ssc_addon", "bough_parry");
    public static final Identifier PARRY_HIT = new Identifier("ssc_addon", "bough_parry_hit");

    public static final Identifier HAND_SWING = new Identifier("ssc_addon", "bough_hand_swing");
    public static final int HAND_1 = 8, HAND_2 = 9, HAND_3 = 10;
    private static final int RAPID_CLICK_GAP = 2;
    private static final int RAPID_HAND_ANIMATION_TICKS = 14;

    public static final int TAIL_BLOCK_FRONT = 4;
    public static final int TAIL_BLOCK_RIGHT = 5;
    public static final int TAIL_BLOCK_LEFT = 6;
    public static final int TAIL_BLOCK_BACK = 7;
    private static final int BLOCK_INTERVAL_TICKS = 6;
    private static final double WARNING_RANGE = 16;
    private static final TypeFilter<Entity, ProjectileEntity> PROJECTILES = TypeFilter.instanceOf(ProjectileEntity.class);

    public static final int CHARGE_TICKS = 30;
    // All three tail clips are 0.83333 s, including the thrust's return from contact at tick six.
    public static final int TAIL_RECOVERY_TICKS = 17;

    // Respawn reuses the numeric entity ID. Swing and toggle timers belong to this player's lifetime.
    private static final Map<PlayerEntity, CombatState> states = new MapMaker().weakKeys().makeMap();
    private static final class CombatState {
        int lastSwing = -1;
        int nextAttack;
        long nextBlock;
        BoughProjectileParry parry;
        long lastCutTick = Long.MIN_VALUE;
        IntOpenHashSet seen, entered;
        int lastToggle = -5;
        boolean secondSlash;
        int lastHandClick = -100, quickIntervals, nextRapidAnimation;
        boolean secondHand;
        int pendingAttack, originalTarget;
        float sweepPitch;
        long impactTick;
        RegistryKey<World> attackWorld;
        LivingEntity impactTarget;
        float impactDamage;
        boolean impactLanded;
    }

    private BoughStance() {}

    public static boolean isFeral(PlayerEntity player) {
        return BoughForm.isProne(player);
    }

    public static boolean hasTailAttack(PlayerEntity player) {
        return player.getMainHandStack().isEmpty() && isFeral(player);
    }

    public static boolean isBough(PlayerEntity player) {
        var form = FormUtils.getPlayerForm(player);
        return form != null && BoughForm.ID.equals(form.getFormID());
    }

    public interface GuardWorld {
        Guards ssca$boughGuards();
    }

    public static final class Guards {
        final List<ServerPlayerEntity> players = new ArrayList<>();
        final List<ProjectileEntity> nearby = new ArrayList<>();
        final IntOpenHashSet reserved = new IntOpenHashSet();
        int loadedProjectiles;
    }

    public static void updateDefender(ServerWorld world, ServerPlayerEntity player, boolean prone) {
        Guards guards = ((GuardWorld)world).ssca$boughGuards();
        var defenders = guards.players;
        if (!prone) {
            // Respawn can reuse an entity ID. Remove only the old instance.
            defenders.removeIf(candidate -> candidate == player);
            CombatState state = states.get(player);
            if (state != null) {
                if (state.parry != null) guards.reserved.remove(state.parry.targetId);
                state.parry = null;
                if (state.seen != null) state.seen.clear();
            }
            return;
        }
        for (var defender : defenders) if (defender == player) return;
        // Rebuild only on entry. The original world roster order resolves simultaneous, equal-distance hits.
        defenders.clear();
        for (var candidate : world.getPlayers()) {
            if (candidate == player || isFeral(candidate)) defenders.add(candidate);
        }
    }

    public static void register() {
        BoughTailStrike.registerParticles();
        ServerTickEvents.START_WORLD_TICK.register(BoughStance::tickParries);
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ServerPlayerEntity player && isFeral(player)) updateDefender(world, player, true);
            else if (entity instanceof ProjectileEntity) ((GuardWorld)world).ssca$boughGuards().loadedProjectiles++;
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof ServerPlayerEntity player) updateDefender(world, player, false);
            else if (entity instanceof ProjectileEntity) ((GuardWorld)world).ssca$boughGuards().loadedProjectiles--;
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.COPY_FROM.register(BoughWoodFood::copyOnRespawn);
        ServerPlayNetworking.registerGlobalReceiver(TOGGLE, (server, player, handler, buf, sender) ->
                server.execute(() -> {
                    if (!canAct(player) || !isBough(player)) return;
                    CombatState state = states.computeIfAbsent(player, ignored -> new CombatState());
                    if (player.age - state.lastToggle < 4) return;
                    BoughForm.setProne(player, !isFeral(player));
                    state.lastToggle = player.age;
                    state.secondSlash = false;
                    state.secondHand = false;
                    state.lastHandClick = -100;
                    state.quickIntervals = state.nextRapidAnimation = 0;
                    state.pendingAttack = 0;
                }));
        ServerPlayNetworking.registerGlobalReceiver(HAND_SWING, (server, player, handler, buf, sender) ->
                server.execute(() -> handSwing(player)));
        ServerPlayNetworking.registerGlobalReceiver(MISS, (server, player, handler, buf, sender) ->
                server.execute(() -> beginAttack(player, -1)));
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            for (ServerPlayerEntity player : world.getPlayers()) {
                BoughFire.tick(player);
                CombatState state = states.get(player);
                if (state == null || state.pendingAttack == 0) continue;
                if (!world.getRegistryKey().equals(state.attackWorld) || !canAct(player) || player.isSleeping() || !hasTailAttack(player)) {
                    state.pendingAttack = 0;
                    continue;
                }
                if (world.getTime() < state.impactTick) continue;
                int attack = state.pendingAttack;
                state.pendingAttack = 0;
                BoughTailStrike.resolve(player, attack, state.originalTarget, state.sweepPitch);
            }
        });
    }

    private static CombatState state(ServerPlayerEntity player) {
        return states.computeIfAbsent(player, ignored -> new CombatState());
    }

    private static boolean canAct(ServerPlayerEntity player) {
        return player.isAlive() && !player.isSpectator() && !player.isUsingItem()
                && !AbilityUseGuard.blocked(player);
    }

    public static boolean isLocked(ServerPlayerEntity player) {
        CombatState state = state(player);
        return !canAct(player) || state.pendingAttack != 0 || state.lastSwing == player.age || player.age < state.nextAttack
                || state.parry != null || state.lastCutTick == player.getWorld().getTime();
    }

    public static float impactDamage(PlayerEntity player, Entity target) {
        if (!(player instanceof ServerPlayerEntity serverPlayer)) return 0;
        CombatState state = states.get(serverPlayer);
        return state == null || state.impactTarget != target ? 0 : state.impactDamage;
    }

    public static void confirmImpact(ServerPlayerEntity player, Entity target) {
        CombatState state = states.get(player);
        if (state != null && state.impactTarget == target) state.impactLanded = true;
    }

    static boolean hitAtContact(ServerPlayerEntity player, LivingEntity target, float damage) {
        CombatState state = state(player);
        state.impactTarget = target;
        state.impactDamage = damage;
        state.impactLanded = false;
        try {
            player.attack(target);
            return state.impactLanded;
        } finally {
            state.impactTarget = null;
            state.impactDamage = 0;
        }
    }

    public static void beginAttack(ServerPlayerEntity player, int targetId) {
        if (!hasTailAttack(player) || player.isSleeping() || isLocked(player)) return;
        CombatState state = state(player);
        state.lastSwing = player.age;
        state.nextAttack = player.age + TAIL_RECOVERY_TICKS;
        int attack = 3;
        if (player.getAttackCooldownProgress(0) < 1f) {
            attack = state.secondSlash ? 2 : 1;
            state.secondSlash = !state.secondSlash;
            state.sweepPitch = BoughTailStrike.sweepPitch(player.getPitch());
        }
        state.pendingAttack = attack;
        state.originalTarget = targetId;
        state.attackWorld = player.getWorld().getRegistryKey();
        float contact = attack == 3 ? BoughTailStrike.THRUST_CONTACT : BoughTailStrike.SLASH_CONTACT;
        state.impactTick = player.getWorld().getTime() + Math.round(contact * 20f);
        player.resetLastAttackedTicks();
        sendAnimation(player, attack);
    }

    public static boolean hasHandAttack(PlayerEntity player) {
        if (!player.getMainHandStack().isEmpty()) return false;
        return BoughForm.isStanding(player);
    }

    private static void handSwing(ServerPlayerEntity player) {
        if (!hasHandAttack(player) || !canAct(player) || player.isSleeping()) return;
        CombatState state = state(player);
        int gap = player.age - state.lastHandClick;
        if (gap <= 0) return;
        state.lastHandClick = player.age;
        state.quickIntervals = gap <= RAPID_CLICK_GAP ? Math.min(2, state.quickIntervals + 1) : 0;
        if (state.quickIntervals == 2) {
            if (player.age >= state.nextRapidAnimation) {
                sendAnimation(player, HAND_3);
                state.nextRapidAnimation = player.age + RAPID_HAND_ANIMATION_TICKS;
            }
        } else {
            sendAnimation(player, state.secondHand ? HAND_2 : HAND_1);
            state.secondHand = !state.secondHand;
            state.nextRapidAnimation = 0;
        }
    }

    private static void sendAnimation(ServerPlayerEntity player, int attack) {
        PacketByteBuf out = PacketByteBufs.create();
        out.writeVarInt(player.getId());
        out.writeByte(attack);
        if (attack == 1 || attack == 2) out.writeFloat(state(player).sweepPitch);
        for (ServerPlayerEntity viewer : PlayerLookup.tracking(player)) {
            sendAnimation(viewer, out, attack);
        }
        sendAnimation(player, out, attack);
    }

    private static void sendAnimation(ServerPlayerEntity viewer, PacketByteBuf packet, int attack) {
        Identifier channel = attack <= 3 && ServerPlayNetworking.canSend(viewer, ANIMATED_TRAIL) ? ANIMATED_TRAIL : ANIMATE;
        ServerPlayNetworking.send(viewer, channel, packet);
    }

    private static void tickParries(ServerWorld world) {
        Guards guards = ((GuardWorld) world).ssca$boughGuards();
        if (guards.players.isEmpty() || guards.loadedProjectiles == 0 && guards.reserved.isEmpty()) return;
        // START_WORLD_TICK precedes the vanilla game-time increment and projectile motion.
        long now = world.getTime() + 1;
        for (int i = 0; i < guards.players.size(); i++) {
            ServerPlayerEntity player = guards.players.get(i);
            CombatState state = state(player);
            BoughProjectileParry swing = state.parry;
            if (swing != null) {
                if (now < swing.cutTick) continue;
                guards.reserved.remove(swing.targetId);
                state.parry = null;
                state.lastCutTick = now;
                if (now == swing.cutTick && canDefend(player)) resolveParry(world, player, swing, now);
                continue;
            }
            if (now < state.nextBlock || state.pendingAttack != 0
                    || (now + player.getId()) % BoughProjectileParry.SCAN_INTERVAL != 0 || !canDefend(player)) continue;
            findParry(world, guards, player, state, now);
        }
    }

    private static boolean canDefend(ServerPlayerEntity player) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping() && isFeral(player);
    }

    private static void findParry(ServerWorld world, Guards guards, ServerPlayerEntity player, CombatState state, long now) {
        world.collectEntitiesByType(PROJECTILES, player.getBoundingBox().expand(WARNING_RANGE),
                BoughProjectileParry::flying, guards.nearby);
        BoughProjectileParry best = null;
        for (int i = 0; i < guards.nearby.size(); i++) {
            ProjectileEntity shot = guards.nearby.get(i);
            if (!BoughProjectileParry.inWarningRange(player, shot)) continue;
            if (state.seen == null) {
                state.seen = new IntOpenHashSet(4);
                state.entered = new IntOpenHashSet(4);
            }
            int id = shot.getId();
            state.entered.add(id);
            if (state.seen.contains(id) || guards.reserved.contains(id)) continue;
            BoughProjectileParry candidate = BoughProjectileParry.onEntry(player, shot, now);
            if (candidate != null && (best == null || candidate.startTick < best.startTick
                    || candidate.startTick == best.startTick && id < best.targetId) && !friendly(player, shot)) best = candidate;
        }
        guards.nearby.clear();
        if (state.seen != null) {
            state.seen.clear();
            IntOpenHashSet old = state.seen;
            state.seen = state.entered;
            state.entered = old;
        }
        if (best == null) return;
        guards.reserved.add(best.targetId);
        state.parry = best;
        state.nextBlock = Math.max(now + BLOCK_INTERVAL_TICKS, best.cutTick + 1);
        PacketByteBuf out = PacketByteBufs.create();
        out.writeVarInt(player.getId());
        out.writeByte(best.direction);
        out.writeDouble(best.startTick);
        out.writeFloat(best.yaw);
        out.writeDouble(best.anchor.x);
        out.writeDouble(best.anchor.y);
        out.writeDouble(best.anchor.z);
        out.writeVarInt(best.targetId);
        out.writeDouble(now);
        sendParry(player, PARRY, out, 0);
    }

    private static void resolveParry(ServerWorld world, ServerPlayerEntity player, BoughProjectileParry swing, long now) {
        if (!(world.getEntityById(swing.targetId) instanceof ProjectileEntity shot)
                || !BoughProjectileParry.flying(shot) || friendly(player, shot)) return;
        double t = swing.cutFraction(player, shot);
        if (t < 0) return;
        Vec3d contact = shot.getPos().add(shot.getVelocity().multiply(t));
        if (BoughProjectileParry.unobstructed(world, shot, contact)) cutProjectile(player, shot, contact, now + t, swing.direction);
    }

    private static void cutProjectile(ServerPlayerEntity player, ProjectileEntity projectile, Vec3d contact, double contactTime, int direction) {
        projectile.setPosition(contact);
        projectile.discard();
        PacketByteBuf out = PacketByteBufs.create();
        out.writeVarInt(player.getId());
        out.writeDouble(contact.x);
        out.writeDouble(contact.y);
        out.writeDouble(contact.z);
        out.writeVarInt(projectile.getId());
        out.writeDouble(contactTime);
        Vec3d velocity = projectile.getVelocity();
        out.writeDouble(velocity.x);
        out.writeDouble(velocity.y);
        out.writeDouble(velocity.z);
        sendParry(player, PARRY_HIT, out, direction);
    }

    private static boolean friendly(ServerPlayerEntity player, ProjectileEntity projectile) {
        var ownerId = ((BoughProjectileAccessor) projectile).ssca$getShooterUuid();
        if (ownerId == null && projectile.getOwner() != null) ownerId = projectile.getOwner().getUuid();
        return ownerId != null && (player.getUuid().equals(ownerId)
                || AllaySPGroupHeal.isInWhitelist(player.getCommandTags(), ownerId)
                || WhitelistUtils.isMobWhitelisted(player, ownerId));
    }

    private static void sendParry(ServerPlayerEntity player, Identifier channel, PacketByteBuf out, int confirmedDirection) {
        PacketByteBuf legacy = null;
        if (confirmedDirection != 0) {
            legacy = PacketByteBufs.create();
            legacy.writeVarInt(player.getId());
            legacy.writeByte(confirmedDirection);
        }
        for (ServerPlayerEntity viewer : PlayerLookup.tracking(player)) {
            sendParryTo(viewer, channel, out, legacy);
        }
        sendParryTo(player, channel, out, legacy);
    }

    private static void sendParryTo(ServerPlayerEntity viewer, Identifier channel, PacketByteBuf out, PacketByteBuf legacy) {
        if (ServerPlayNetworking.canSend(viewer, channel)) ServerPlayNetworking.send(viewer, channel, out);
        else if (legacy != null && !ServerPlayNetworking.canSend(viewer, PARRY) && ServerPlayNetworking.canSend(viewer, ANIMATE)) {
            ServerPlayNetworking.send(viewer, ANIMATE, legacy);
        }
    }
}
