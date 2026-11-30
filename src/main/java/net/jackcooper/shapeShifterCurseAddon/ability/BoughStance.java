package net.jackcooper.shapeShifterCurseAddon.ability;

import com.google.common.collect.MapMaker;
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
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.BoughProjectileAccessor;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.PersistentProjectileGroundAccessor;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;

import java.util.List;
import java.util.Map;

public final class BoughStance {
    public static final Identifier TOGGLE = new Identifier("ssc_addon", "bough_toggle");
    public static final Identifier MISS = new Identifier("ssc_addon", "bough_tail_miss");
    public static final Identifier ANIMATE = new Identifier("ssc_addon", "bough_tail_attack");
    public static final Identifier ANIMATED_TRAIL = new Identifier("ssc_addon", "bough_animated_trail");

    public static final Identifier HAND_SWING = new Identifier("ssc_addon", "bough_hand_swing");
    public static final int HAND_1 = 8, HAND_2 = 9, HAND_3 = 10;
    private static final int RAPID_CLICK_GAP = 2;
    private static final int RAPID_HAND_ANIMATION_TICKS = 14;

    public static final int TAIL_BLOCK_FRONT = 4;
    public static final int TAIL_BLOCK_RIGHT = 5;
    public static final int TAIL_BLOCK_LEFT = 6;
    public static final int TAIL_BLOCK_BACK = 7;
    private static final double BLOCK_RADIUS = 3.0;
    private static final int BLOCK_INTERVAL_TICKS = 6;

    public static final int CHARGE_TICKS = 30;
    // All three tail clips are 0.83333 s, including the thrust's return from contact at tick six.
    public static final int TAIL_RECOVERY_TICKS = 17;

    // Respawn reuses the numeric entity ID. Swing and toggle timers belong to this player's lifetime.
    private static final Map<PlayerEntity, CombatState> states = new MapMaker().weakKeys().makeMap();
    private static final class CombatState {
        int lastSwing = -1;
        int nextAttack;
        long nextBlock;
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
        List<ServerPlayerEntity> ssca$boughDefenders();
    }

    public static void updateDefender(ServerWorld world, ServerPlayerEntity player, boolean prone) {
        var defenders = ((GuardWorld)world).ssca$boughDefenders();
        if (!prone) {
            // Respawn can reuse an entity ID. Remove only the old instance.
            defenders.removeIf(candidate -> candidate == player);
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
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ServerPlayerEntity player && isFeral(player)) updateDefender(world, player, true);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof ServerPlayerEntity player) updateDefender(world, player, false);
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
        return !canAct(player) || state.pendingAttack != 0 || state.lastSwing == player.age || player.age < state.nextAttack;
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

    public static boolean intercept(ServerWorld world, ProjectileEntity projectile) {
        var defenders = ((GuardWorld)world).ssca$boughDefenders();
        if (defenders.isEmpty() || projectile.isRemoved()
                || projectile instanceof PersistentProjectileEntity arrow && ((PersistentProjectileGroundAccessor) arrow).ssca$isEmbedded()) {
            return false;
        }
        Vec3d start = projectile.getPos();
        Vec3d velocity = projectile.getVelocity();
        ServerPlayerEntity defender = null;
        double firstEntry = Double.POSITIVE_INFINITY;
        long now = world.getTime();
        for (int i = 0; i < defenders.size(); i++) {
            ServerPlayerEntity player = defenders.get(i);
            double entry = sphereEntry(start, velocity, player.getBoundingBox().getCenter());
            if (entry >= firstEntry || !player.isAlive() || player.isSpectator() || player.isSleeping() || !isFeral(player)) continue;
            CombatState state = states.get(player);
            if (state != null && now < state.nextBlock) continue;
            var ownerId = ((BoughProjectileAccessor) projectile).ssca$getShooterUuid();
            if (ownerId == null && projectile.getOwner() != null) ownerId = projectile.getOwner().getUuid();
            if (ownerId != null && (player.getUuid().equals(ownerId)
                    || AllaySPGroupHeal.isInWhitelist(player.getCommandTags(), ownerId)
                    || WhitelistUtils.isMobWhitelisted(player, ownerId))) continue;
            defender = player;
            firstEntry = entry;
        }
        if (defender == null) return false;
        // A fast projectile can cross the sphere in one tick, or hit a wall before reaching it.
        if (firstEntry > 0) {
            Vec3d travel = velocity.multiply(firstEntry);
            Vec3d end = start.add(travel);
            boolean noClip = projectile instanceof PersistentProjectileEntity arrow && arrow.isNoClip();
            if (!noClip && world.raycast(new RaycastContext(start, end, RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, projectile)).getType() != HitResult.Type.MISS) return false;
            boolean piercing = projectile instanceof PersistentProjectileEntity arrow && arrow.getPierceLevel() > 0;
            if (!noClip && !piercing && ProjectileUtil.getEntityCollision(world, projectile, start, end,
                    projectile.getBoundingBox().stretch(travel).expand(1.0),
                    ((BoughProjectileAccessor) projectile)::ssca$canHit) != null) return false;
        }
        CombatState state = state(defender);
        state.nextBlock = now + BLOCK_INTERVAL_TICKS;
        projectile.discard();
        Vec3d contact = start.add(velocity.multiply(firstEntry)).subtract(defender.getBoundingBox().getCenter());
        sendAnimation(defender, blockDirection(defender.bodyYaw, contact, velocity));
        return true;
    }

    private static int blockDirection(float bodyYaw, Vec3d contact, Vec3d velocity) {
        // A projectile directly overhead has no horizontal bearing. Use its incoming path if possible.
        Vec3d bearing = contact.horizontalLengthSquared() > 1.0e-8 ? contact : velocity.negate();
        double yaw = Math.toRadians(bodyYaw);
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        double forward = bearing.z * cos - bearing.x * sin;
        double right = -bearing.x * cos - bearing.z * sin;
        if (Math.abs(forward) >= Math.abs(right)) return forward >= 0 ? TAIL_BLOCK_FRONT : TAIL_BLOCK_BACK;
        return right >= 0 ? TAIL_BLOCK_RIGHT : TAIL_BLOCK_LEFT;
    }

    private static double sphereEntry(Vec3d start, Vec3d velocity, Vec3d center) {
        double dx = start.x - center.x, dy = start.y - center.y, dz = start.z - center.z;
        double outside = dx * dx + dy * dy + dz * dz - BLOCK_RADIUS * BLOCK_RADIUS;
        if (outside <= 0) return 0;
        double approach = -(dx * velocity.x + dy * velocity.y + dz * velocity.z);
        if (approach <= 0) return Double.POSITIVE_INFINITY;
        double discriminant = approach * approach - velocity.lengthSquared() * outside;
        if (discriminant < 0) return Double.POSITIVE_INFINITY;
        double entry = outside / (approach + Math.sqrt(discriminant));
        return entry <= 1 ? entry : Double.POSITIVE_INFINITY;
    }
}
