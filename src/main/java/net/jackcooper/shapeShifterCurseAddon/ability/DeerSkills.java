package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.minecraft.util.TypeFilter;
import java.util.function.Predicate;
import io.github.apace100.apoli.power.CooldownPower;
import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.PowerTypeReference;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.entity.MistDeerEntity;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.jackcooper.shapeShifterCurseAddon.network.DecorationParticles;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.network.SustainedVisuals;
import net.jackcooper.shapeShifterCurseAddon.network.VisualRecipe.Kind;
import net.jackcooper.shapeShifterCurseAddon.power.FailAwareActiveSelfPower;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.jackcooper.shapeShifterCurseAddon.util.TrinketUtils;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShapes;
import net.onixary.shapeShifterCurseFabric.mana.ManaUtils;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class DeerSkills {
    public static final List<String> ACTIONS = List.of("mist_leap", "mist_return", "mist_herd", "crown_roots", "crown_grove");
    public static final Identifier ECHO = new Identifier("ssc_addon", "mist_echo");
    public static final Identifier ALERT = new Identifier("ssc_addon", "mist_alert");
    public static final Identifier GROWTH = new Identifier("ssc_addon", "crown_growth");
    public static final int HERD_COST = 40, ROOT_COST = 15, GROVE_COST = 65;
    private static final PowerType<?> HELD = new PowerTypeReference<>(
            new Identifier("shape-shifter-curse", "form_sika_deer_3_antler_block_held"));
    private static final String MIST_LEAP = "ssc_addon:mist_leap";
    private static final int GROVE_TICKS = 160;
    private static final Map<UUID, DeerSkills> ACTIVE = new HashMap<>();

    private final ServerPlayerEntity player;
    private final ServerWorld world;
    private final boolean mist;
    private MistDeerEntity echo;
    // Retrace spends the swap, but the decoy keeps running for the rest of its lifetime.
    private boolean canReturn;
    private long evadeUntil, nextReward, groveEnd;
    private Vec3d grove;
    private long guardStart = -1;
    private final List<LivingEntity> roots = new ArrayList<>();

    private DeerSkills(ServerPlayerEntity player, boolean mist) {
        this.player = player;
        this.world = player.getServerWorld();
        this.mist = mist;
    }

    private static DeerSkills state(ServerPlayerEntity player) {
        UUID id = player.getUuid();
        DeerSkills state = ACTIVE.get(id);
        Identifier form = FormUtils.getCurrentFormId(player);
        boolean mist = FormIdentifiers.MISTVEIL.equals(form);
        boolean valid = (mist || FormIdentifiers.CROWNWOOD.equals(form)) && player.isAlive() && !player.isSpectator();
        if (state != null && (!valid || player != state.player || state.world != player.getWorld() || mist != state.mist)) {
            clear(state.player);
            state = null;
        }
        if (valid && state == null) {
            state = new DeerSkills(player, mist);
            ACTIVE.put(id, state);
        }
        return state;
    }

    public static void clear(ServerPlayerEntity player) {
        DeerSkills state = ACTIVE.get(player.getUuid());
        if (state != null && state.player == player) {
            ACTIVE.remove(player.getUuid());
            if (state.echo != null) {
                state.echo.discard();
                SkillBarSync.clear(player, MIST_LEAP);
            }
        }
    }

    public static void tick(ServerPlayerEntity player) {
        DeerSkills state = state(player);
        if (state == null) return;
        if (state.mist) state.tickMist();
        else state.tickForest();
    }

    public static void use(Entity actor, String skill) {
        if (actor instanceof ServerPlayerEntity player && !AbilityUseGuard.cannotStart(player)) {
            DeerSkills state = state(player);
            if (state != null && !SkillBlocker.isSkillBlocked(player, FormUtils.getCurrentFormId(player).getPath(), skill)
                    && state.cast(skill)) return;
        }
        FailAwareActiveSelfPower.markFail();
    }

    private boolean cast(String skill) {
        if (mist) {
            return switch (skill) {
                case "mist_leap" -> leap();
                case "mist_return" -> swap();
                case "mist_herd" -> herd();
                default -> false;
            };
        }
        if (guarding()) return false;
        return switch (skill) {
            case "crown_roots" -> roots();
            case "crown_grove" -> grow();
            default -> false;
        };
    }

    private boolean enough(int cost) {
        if (ManaUtils.getPlayerMana(player) >= cost) return true;
        return fail("courage");
    }

    private boolean fail(String reason) {
        player.sendMessage(Text.translatable("message.ssc_addon.deer." + reason), true);
        return false;
    }

    private Vec3d forward() {
        return Vec3d.fromPolar(0, player.getYaw()).normalize();
    }

    private void play(Vec3d at, SoundEvent sound, float pitch) {
        world.playSound(null, at.x, at.y, at.z, sound, SoundCategory.PLAYERS, 0.85f, pitch);
    }

    private void tickMist() {
        if (echo != null && !echo.isAlive()) {
            echo = null;
            canReturn = false;
            SkillBarSync.clear(player, MIST_LEAP);
        }
        PowerUtils.setResourceValueAndSync(player, ECHO, canReturn ? 1 : 0);
        if (player.age % 4 != 0) return;
        double courage = ManaUtils.getPlayerMana(player);
        if (courage < 50) player.addStatusEffect(new StatusEffectInstance(
                StatusEffects.SPEED, 10, courage < 25 ? 1 : 0, false, false, false));
        Box area = player.getBoundingBox().expand(5);
        boolean threat = hasThreat(MobEntity.class, area,
                mob -> mob.getTarget() == player && mob.squaredDistanceTo(player) < 16 && mob.canSee(player))
                || hasThreat(ProjectileEntity.class, area, this::incoming);
        if (threat && PowerUtils.getResourceValue(player, ALERT) == 0) {
            play(player.getEyePos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.65f);
            mist(player.getEyePos(), 8);
        }
        PowerUtils.setResourceValueAndSync(player, ALERT, threat ? 1 : 0);
        if (player.isSprinting() && player.age % 8 == 0) mist(player.getPos().add(0, 0.55, 0), 2);
    }

    private <T extends Entity> boolean hasThreat(Class<T> type, Box area, Predicate<T> matches) {
        // 放逐按当前技能施法者过滤 getEntitiesByType，直接收集会绕过这个检查。
        if (Banishment.activeOnServer()) return !world.getEntitiesByClass(type, area, matches).isEmpty();
        var found = new ArrayList<T>();
        world.collectEntitiesByType(TypeFilter.instanceOf(type), area, matches, found, 1);
        return !found.isEmpty();
    }

    private boolean incoming(ProjectileEntity shot) {
        return shot.getOwner() != player && shot.getVelocity().lengthSquared() > 0.04
                && player.getBoundingBox().expand(0.4).raycast(shot.getPos(), shot.getPos().add(shot.getVelocity().multiply(6))).isPresent();
    }

    private void mist(Vec3d at, int count) {
        world.spawnParticles(ParticleTypes.GLOW, at.x, at.y, at.z, count, 0.32, 0.25, 0.32, 0.02);
    }

    private boolean canMove() {
        return !SandSkills.rooted(player) && !player.hasVehicle() && !player.isSleeping()
                && !player.isFallFlying() && !player.isInsideWall();
    }

    private boolean leap() {
        if (!canMove() || !player.isOnGround() && !player.isTouchingWater()) return fail("ground");
        Vec3d stride = PlayerMomentum.current(player).multiply(1, 0, 1);
        Vec3d direction = stride.lengthSquared() > 0.0025 && stride.lengthSquared() < 4
                ? stride.normalize() : forward();
        MistDeerEntity decoy = MistDeerEntity.spawn(player, player.getPos(), forward(), null);
        if (decoy == null) return fail("space");
        if (echo != null) echo.discard();
        echo = decoy;
        canReturn = true;
        SkillBarSync.countdown(player, MIST_LEAP, decoy.lifetime());
        boolean lured = decoy.lure(player);
        double fear = 1.0 - ManaUtils.getPlayerManaPercent(player, 0);
        player.setVelocity(direction.multiply(0.98 + 0.36 * fear).add(0, 0.38, 0));
        player.velocityModified = true;
        evadeUntil = world.getTime() + 4 + Math.round(3 * fear);
        if (lured) reward();
        PowerUtils.setResourceValueAndSync(player, ECHO, 1);
        play(player.getPos(), SoundEvents.ENTITY_FOX_TELEPORT, 1.4f);
        mist(player.getPos().add(0, 0.7, 0), 18);
        return true;
    }

    private void reward() {
        if (world.getTime() >= nextReward) {
            ManaUtils.gainPlayerMana(player, 15);
            nextReward = world.getTime() + 10;
            mist(player.getEyePos(), 8);
        }
    }

    // The decoy is 1.7 blocks high. A full-sized deer can need a slight offset under a low ceiling.
    @Nullable
    private Vec3d returnLanding(Vec3d feet) {
        if (PlayerMomentum.safe(player, feet)) return feet;
        var chunk = echo.getChunkPos();
        if (!world.getChunkManager().isChunkLoaded(chunk.x, chunk.z)) return null;

        Box body = player.getBoundingBox();
        Vec3d center = body.getCenter().add(feet.subtract(player.getPos()));
        var nearest = world.findClosestCollision(player, VoxelShapes.cuboid(Box.of(center, 2, 2, 2)), center,
                body.getXLength(), body.getYLength(), body.getZLength());
        if (nearest.isEmpty()) return null;
        Vec3d adjusted = feet.add(nearest.get().subtract(center));
        return PlayerMomentum.safe(player, adjusted) ? adjusted : null;
    }

    private boolean swap() {
        if (!canReturn || echo == null || !echo.isAlive() || echo.getWorld() != world) return fail("echo");
        if (SandSkills.rooted(player) || player.hasVehicle() || player.isSleeping()) return fail("immobile");
        Vec3d from = player.getPos(), original = echo.getPos();
        Vec3d to = returnLanding(original);
        if (to == null) return fail("landing");

        // A teleport can be vetoed by a domain. Spend the swap only once both moves succeed.
        echo.requestTeleport(from.x, from.y, from.z);
        if (echo.getPos().squaredDistanceTo(from) > 1.0E-6) return fail("landing");
        player.requestTeleport(to.x, to.y, to.z);
        if (player.getPos().squaredDistanceTo(to) > 1.0E-6) {
            echo.requestTeleport(original.x, original.y, original.z);
            return fail("landing");
        }
        player.setVelocity(Vec3d.ZERO);
        player.velocityModified = true;
        player.fallDistance = 0;
        canReturn = false;
        PowerUtils.setResourceValueAndSync(player, ECHO, 0);
        returnTrail(from.add(0, 0.85, 0), to.add(0, 0.85, 0));
        play(to, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1.5f);
        return true;
    }

    private void returnTrail(Vec3d a, Vec3d b) {
        float damage = ManaUtils.getPlayerMana(player) > 50 ? 11 : 7;
        boolean frost = TrinketUtils.isWearing(player, RegAddonItems.FROSTTRAIL_RING);
        boolean frostHit = false;
        // LivingEntity.canSee already rejects targets beyond 128 blocks in 1.20.1.
        // Bound the damage query and particle count independently of the teleport distance.
        Box path = new Box(a, b).expand(1.1).intersection(player.getBoundingBox().expand(128));
        // A diagonal swap can enclose a crowd. Only check teams for entities on the trail.
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, path, e -> {
            if (e == player || e instanceof MistDeerEntity) return false;
            Box box = e.getBoundingBox().expand(0.85);
            return (box.contains(a) || box.raycast(a, b).isPresent()) && AbilityUseGuard.enemy(player, e);
        })) {
            if (!player.canSee(target)) continue;
            boolean damaged = target.damage(world.getDamageSources().playerAttack(player), damage);
            if (frost && damaged) {
                frostHit = true;
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1), player);
                world.spawnParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getBodyY(0.5), target.getZ(),
                        10, 0.35, 0.35, 0.35, 0.025);
            }
        }
        if (frostHit) ManaUtils.gainPlayerMana(player, 10);
        int n = Math.min(128, (int) (a.distanceTo(b) * 2) + 1);
        for (int i = 0; i <= n; i++) mist(a.lerp(b, (double) i / n), 2);
    }

    private boolean herd() {
        if (!enough(HERD_COST)) return false;
        Set<UUID> hit = new HashSet<>();
        Vec3d front = forward(), side = front.rotateY((float) Math.PI / 2);
        int spawned = 0;
        for (int i = -3; i <= 3; i++) {
            Vec3d at = player.getPos().add(side.multiply(i * 1.18)).subtract(front.multiply(Math.abs(i) * 0.48));
            if (PlayerMomentum.safe(player, at)
                    && MistDeerEntity.spawn(player, at, front.rotateY(-0.035f * i), hit) != null) spawned++;
        }
        if (spawned == 0) return fail("space");
        ManaUtils.consumePlayerMana(player, HERD_COST);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 55, 2, false, false, false));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 35, 0, false, false, false));
        play(player.getPos(), SoundEvents.ENTITY_HORSE_GALLOP, 0.83f);
        return true;
    }

    private boolean guarding() {
        return HELD.get(player) instanceof CooldownPower held && held.getRemainingTicks() > 0
                && !AbilityUseGuard.blocked(player) && !SkillBlocker.isSkillBlocked(player, "sika_deer_crownwood", "crown_guard");
    }

    private void tickForest() {
        double courage = ManaUtils.getPlayerMana(player);
        if (grove != null && world.getTime() >= groveEnd) grove = null;
        int stage = grove != null ? 0 : courage >= 70 ? 2 : courage >= 30 ? 1 : 0;
        PowerUtils.setResourceValueAndSync(player, GROWTH, stage);
        if (stage > 0 && player.age % 20 == 0) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 25, stage - 1, false, false, false));
            if (stage == 2 && player.age % 40 == 0) {
                for (LivingEntity friend : nearby(player.getPos(), 5)) {
                    if (friend.getHealth() < friend.getMaxHealth() && WhitelistUtils.isBuffTarget(player, friend)) {
                        friend.heal(friend == player ? 1.5f : 1);
                        healingLeaves(friend, 3);
                    }
                }
            }
        }
        if (grove != null) {
            int age = (int) (world.getTime() - groveEnd + GROVE_TICKS);
            SustainedVisuals.touchAt(player, Kind.CROWN_GROVE, grove, age, GROVE_TICKS, 7, 0);
            if (age > 0 && age % 20 == 0) pulse(false);
        }
        if (guarding()) {
            if (guardStart < 0) guardStart = world.getTime();
            SustainedVisuals.touch(player, Kind.CROWN_GUARD, (int) (world.getTime() - guardStart), 0, 2.5, 0);
        } else guardStart = -1;
        if (!roots.isEmpty()) {
            roots.removeIf(target -> !target.isAlive() || target.getWorld() != world || !target.hasStatusEffect(SscAddon.ROOTED));
            for (LivingEntity target : roots) {
                int remaining = target.getStatusEffect(SscAddon.ROOTED).getDuration();
                SustainedVisuals.touch(target, Kind.CROWN_ROOT, Math.max(0, 55 - remaining), 55, 0, 0);
            }
        }
    }

    private List<LivingEntity> nearby(Vec3d at, int radius) {
        // Include feet exactly on the upper boundary. The distance check defines the sphere.
        Box bounds = new Box(BlockPos.ofFloored(at)).expand(radius);
        return world.getEntitiesByClass(LivingEntity.class, bounds,
                e -> e.isAlive() && !e.isSpectator() && !(e instanceof MistDeerEntity) && e.squaredDistanceTo(at) <= radius * radius);
    }

    private void foliage(Vec3d at, int count) {
        world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y, at.z, count, 0.15, 0.25, 0.15, 0.02);
    }

    private void healingLeaves(LivingEntity target, int count) {
        // Mark the recipient, not the caster, for first-person particle avoidance.
        DecorationParticles.spawn(world, target, ParticleTypes.HAPPY_VILLAGER,
                target.getX(), target.getBodyY(1) + 0.6, target.getZ(), count, 0.3, 0.1, 0.3, 0.02);
    }

    private boolean roots() {
        if (!player.isOnGround()) return fail("ground");
        if (!enough(ROOT_COST)) return false;
        ManaUtils.consumePlayerMana(player, ROOT_COST);
        List<LivingEntity> allies = TrinketUtils.isWearing(player, RegAddonItems.ROOTGUARD_RING) ? new ArrayList<>() : null;
        boolean rooted = false;
        for (LivingEntity target : nearby(player.getPos(), 6)) {
            // With the whitelist off, a PvP opponent can also pass the generic buff check.
            if (!AbilityUseGuard.enemy(player, target)) {
                if (allies != null && WhitelistUtils.isBuffTarget(player, target)) allies.add(target);
                continue;
            }
            if (!player.canSee(target)) continue;
            if (target.addStatusEffect(new StatusEffectInstance(SscAddon.ROOTED, 55, 0, false, false, true), player)) {
                roots.add(target);
                rooted = true;
            }
            target.damage(world.getDamageSources().playerAttack(player), 5);
            foliage(target.getPos().add(0, 0.4, 0), 12);
        }
        if (rooted && allies != null) {
            for (LivingEntity ally : allies) {
                if (ally.isAlive()) ally.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 100, 0), player);
            }
        }
        play(player.getPos(), SoundEvents.BLOCK_ROOTED_DIRT_BREAK, 0.65f);
        ring(player.getPos(), 6);
        return true;
    }

    private boolean grow() {
        if (!player.isOnGround()) return fail("ground");
        if (!enough(GROVE_COST)) return false;
        ManaUtils.consumePlayerMana(player, GROVE_COST);
        grove = player.getPos();
        groveEnd = world.getTime() + GROVE_TICKS;
        pulse(TrinketUtils.isWearing(player, RegAddonItems.FIRST_RAIN_AMBER));
        play(grove, SoundEvents.BLOCK_FLOWERING_AZALEA_PLACE, 0.75f);
        play(grove, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.35f);
        return true;
    }

    private void ring(Vec3d center, int radius) {
        for (int i = 0; i < 36; i++) {
            double angle = i * Math.PI / 18;
            foliage(center.add(radius * Math.cos(angle), 0.25, radius * Math.sin(angle)), 1);
        }
    }

    private void pulse(boolean firstRain) {
        world.spawnParticles(ParticleTypes.CHERRY_LEAVES, grove.x, grove.y + 2.5, grove.z, 16, 3, 1, 3, 0.03);
        for (LivingEntity target : nearby(grove, 7)) {
            if (WhitelistUtils.isBuffTarget(player, target)) {
                if (target.getHealth() < target.getMaxHealth()) {
                    boolean rescue = firstRain && target.getHealth() <= target.getMaxHealth() * 0.5f;
                    target.heal(rescue ? 6 : 2);
                    healingLeaves(target, rescue ? 8 : 5);
                }
            } else if (AbilityUseGuard.enemy(player, target)) {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 22, 2, false, true, true), player);
            }
        }
    }

    public static boolean intercepts(LivingEntity victim, DamageSource damage) {
        if (ACTIVE.isEmpty() || damage.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || damage.isIn(DamageTypeTags.BYPASSES_SHIELD) || damage.getAttacker() == victim
                || !(damage.getAttacker() instanceof LivingEntity attacker)) return false;
        DeerSkills own = ACTIVE.get(victim.getUuid());
        if (own != null && own.mist && own.player == victim && own.world == victim.getWorld()
                && own.evadeUntil > own.world.getTime() && FormUtils.isForm(victim, FormIdentifiers.MISTVEIL)
                && !AbilityUseGuard.blocked(victim)) {
            own.reward();
            return true;
        }
        for (DeerSkills state : ACTIVE.values()) {
            if (state.mist || state.world != victim.getWorld() || state.player == victim || state.player == attacker
                    || !state.player.isAlive() || state.player.squaredDistanceTo(victim) > 32
                    || !FormUtils.isForm(state.player, FormIdentifiers.CROWNWOOD) || !state.guarding()) continue;
            if (state.covers(victim, attacker)) {
                if (state.nextReward <= state.world.getTime()) {
                    ManaUtils.gainPlayerMana(state.player, 10);
                    state.nextReward = state.world.getTime() + 5;
                    state.play(state.player.getPos(), SoundEvents.ITEM_SHIELD_BLOCK, 0.9f);
                    state.foliage(victim.getEyePos(), 6);
                }
                return true;
            }
        }
        return false;
    }

    // Intersect the incoming attack with the antler wall. Flanking and attacks from inside pass through.
    private boolean covers(LivingEntity victim, LivingEntity attacker) {
        Vec3d normal = forward(), center = player.getPos().add(normal.multiply(0.85)).add(0, 1.2, 0);
        Vec3d start = attacker.getEyePos().subtract(center), end = victim.getEyePos().subtract(center);
        double from = start.dotProduct(normal), to = end.dotProduct(normal);
        if (from <= 0 || to >= 0 || to < -5) return false;
        Vec3d crossing = start.lerp(end, from / (from - to));
        return Math.abs(crossing.y) <= 1.3 && crossing.horizontalLengthSquared() <= 6.25
                && WhitelistUtils.isBuffTarget(player, victim);
    }
}
