package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.network.DeerSignals;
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
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Item;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypeFilter;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShapes;
import net.onixary.shapeShifterCurseFabric.mana.ManaUtils;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Predicate;

public final class DeerSkills {
    public static final List<String> ACTIONS = List.of("mist_leap", "mist_return", "mist_herd", "crown_roots", "crown_grove");
    public static final Identifier ECHO = new Identifier("ssc_addon", "mist_echo");
    public static final Identifier ALERT = new Identifier("ssc_addon", "mist_alert");
    public static final Identifier GROWTH = new Identifier("ssc_addon", "crown_growth");
    public static final int HERD_COST = 40, ROOT_COST = 15, GROVE_COST = 65;
    private static final Identifier GUARD_POWER = new Identifier("shape-shifter-curse", "form_sika_deer_3_antler_block_guard");
    private static final Map<LivingEntity, Long> DEW_UNTIL = new WeakHashMap<>();
    private static final String MIST_LEAP = "ssc_addon:mist_leap";
    private static final TagKey<Item> DEER_TOOLS = TagKey.of(RegistryKeys.ITEM,
            new Identifier("shape-shifter-curse", "deer_weapons_and_tools"));
    private static final int GROVE_TICKS = 160;
    private static final Map<UUID, DeerSkills> ACTIVE = new HashMap<>();

    private final ServerPlayerEntity player;
    private final ServerWorld world;
    private final boolean mist;
    private MistDeerEntity echo;
    // Retrace spends the swap, but the decoy keeps running for the rest of its lifetime.
    private boolean canReturn, turned, braveReturn;
    private long haltStart = -1;
    private DeerSignals.Kind echoSignal;
    private MistHerd herd;
    private LivingEntity moon;
    private long moonEnd;
    private long evadeUntil, nextReward, groveEnd;
    private Vec3d grove;
    private final CrownGuard guard;
    private final Map<LivingEntity, Guest> guests = new HashMap<>();
    private boolean groveHealed;
    private final List<LivingEntity> roots = new ArrayList<>();
    private long harvestUntil;

    private DeerSkills(ServerPlayerEntity player, boolean mist) {
        this.player = player;
        this.world = player.getServerWorld();
        this.mist = mist;
        this.guard = mist ? null : new CrownGuard(player);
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
            if (state.herd != null) state.herd.clear();
            state.clearMoon();
            if (state.echo != null) {
                state.hideEcho();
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
        if (guard.guarding()) return false;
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

    private void updateEcho() {
        if (echo == null) return;
        if (!echo.isAlive()) {
            stopEcho();
            echo = null;
            return;
        }
        if (!canReturn) return;

        long now = world.getTime();
        boolean halt = FormPerks.has(player, FormPerks.MIST_HALT) && !AbilityUseGuard.blocked(player);
        boolean canTurn = !turned && FormPerks.has(player, FormPerks.MIST_BEND);
        boolean waiting = halt && player.isSneaking();
        echo.halt(waiting);
        if (waiting) {
            if (haltStart < 0) haltStart = now;
            if (canTurn && now - haltStart >= 10 && now % 4 == 0)
                mist(echo.getEyePos().add(0, .35, 0), 3);
        } else if (haltStart >= 0) {
            if (halt && canTurn && now - haltStart >= 10) {
                echo.redirect(forward());
                turned = true;
            }
            haltStart = -1;
        }
        if (!FormPerks.has(player, FormPerks.MIST_TRACE)) {
            hideEcho();
        } else if (echoSignal == null || now % 4 == 0) {
            var signal = returnLanding(echo.getPos()) == null ? DeerSignals.Kind.OBSTRUCTED : DeerSignals.Kind.ECHO;
            if (signal != echoSignal || now % 20 == 0) {
                DeerSignals.mark(player, player, echo, signal, 30);
                echoSignal = signal;
            }
        }
    }

    private void hideEcho() {
        if (echoSignal != null) DeerSignals.mark(player, player, echo, echoSignal, 0);
        echoSignal = null;
    }

    private void stopEcho() {
        hideEcho();
        echo.halt(false);
        haltStart = -1;
        canReturn = false;
        PowerUtils.setResourceValueAndSync(player, ECHO, 0);
    }

    private void tickMist() {
        updateEcho();
        PowerUtils.setResourceValueAndSync(player, ECHO, canReturn ? 1 : 0);
        if (herd != null && !herd.tick()) herd = null;
        if (moon != null && (world.getTime() >= moonEnd || !moon.isAlive() || moon.getWorld() != world
                || !FormPerks.has(player, FormPerks.MIST_MOON) || !AbilityUseGuard.enemy(player, moon))) clearMoon();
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
        if (echo != null) {
            hideEcho();
            echo.discard();
        }
        echo = decoy;
        turned = false;
        braveReturn = false;
        haltStart = -1;
        canReturn = true;
        SkillBarSync.countdown(player, MIST_LEAP, decoy.lifetime());
        boolean lured = decoy.lure(player);
        double fear = 1.0 - ManaUtils.getPlayerManaPercent(player, 0);
        player.setVelocity(direction.multiply(0.98 + 0.36 * fear).add(0, 0.38, 0));
        player.velocityModified = true;
        evadeUntil = world.getTime() + 4 + Math.round(3 * fear);
        if (lured) reward();
        PowerUtils.setResourceValueAndSync(player, ECHO, 1);
        updateEcho();
        play(player.getPos(), SoundEvents.ENTITY_FOX_TELEPORT, 1.4f);
        mist(player.getPos().add(0, 0.7, 0), 18);
        return true;
    }

    private void reward() {
        if (canReturn) braveReturn = true;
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
        stopEcho();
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
        List<LivingEntity> targets = world.getEntitiesByClass(LivingEntity.class, path, e -> {
            if (e == player || e instanceof MistDeerEntity) return false;
            Box box = e.getBoundingBox().expand(0.85);
            return (box.contains(a) || box.raycast(a, b).isPresent()) && AbilityUseGuard.enemy(player, e) && player.canSee(e);
        });
        LivingEntity nearest = null;
        if (FormPerks.has(player, FormPerks.MIST_MOON)) {
            for (var target : targets) {
                if (nearest == null || player.squaredDistanceTo(target) < player.squaredDistanceTo(nearest)) nearest = target;
            }
        }
        for (LivingEntity target : targets) {
            float amount = target == nearest && braveReturn && FormPerks.has(player, FormPerks.MIST_NERVE) ? 11 : damage;
            float before = target.getHealth();
            boolean damaged = target.damage(world.getDamageSources().playerAttack(player), amount);
            if (target == nearest && damaged && target.isAlive() && target.getHealth() < before) {
                clearMoon();
                moon = target;
                moonEnd = world.getTime() + 60;
                DeerSignals.mark(player, player, moon, DeerSignals.Kind.MOON, 60);
            }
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
        var cast = new MistHerd(player);
        if (player.isSneaking() && FormPerks.has(player, FormPerks.MIST_PINCER)) {
            if (!canReturn || echo == null || !echo.isAlive() || echo.getWorld() != world) return fail("echo");
            Vec3d diff = echo.getPos().subtract(player.getPos());
            if (diff.lengthSquared() < 16 || diff.lengthSquared() > 256 || Math.abs(diff.y) > 3
                    || !player.canSee(echo) || !echo.canSee(player)) return fail("pincer");
            Vec3d towardEcho = diff.multiply(1, 0, 1).normalize();
            if (!cast.spawn(player.getPos(), towardEcho, 4) || !cast.spawn(echo.getPos(), towardEcho.negate(), 3)) {
                cast.clear();
                return fail("space");
            }
        } else if (!cast.spawn(player.getPos(), forward(), 7)) return fail("space");
        if (herd != null) herd.clear();
        herd = cast;
        ManaUtils.consumePlayerMana(player, HERD_COST);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 55, 2, false, false, false));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 35, 0, false, false, false));
        play(player.getPos(), SoundEvents.ENTITY_HORSE_GALLOP, 0.83f);
        return true;
    }

    static boolean friend(ServerPlayerEntity owner, LivingEntity target) {
        return target.isAlive() && !target.isSpectator() && WhitelistUtils.isBuffTarget(owner, target)
                && !AbilityUseGuard.enemy(owner, target);
    }

    private void clearMoon() {
        if (moon != null) DeerSignals.mark(player, player, moon, DeerSignals.Kind.MOON, 0);
        moon = null;
    }

    public static boolean moonKick(ServerPlayerEntity attacker, LivingEntity target) {
        DeerSkills state = ACTIVE.get(attacker.getUuid());
        return state != null && state.player == attacker && state.moon == target
                && state.world.getTime() < state.moonEnd && FormPerks.has(attacker, FormPerks.MIST_MOON)
                && !attacker.getMainHandStack().isIn(DEER_TOOLS) && !WindSpiritClawManager.isHoldingWeapon(attacker)
                && AbilityUseGuard.enemy(attacker, target);
    }

    public static void afterMelee(ServerPlayerEntity attacker, LivingEntity target, boolean kick) {
        if (ACTIVE.isEmpty()) return;
        DeerSkills state = ACTIVE.get(attacker.getUuid());
        if (kick && state != null && state.moon == target) {
            state.clearMoon();
            int remaining = SkillCooldowns.remaining(attacker, MIST_LEAP);
            if (remaining > 0 && FormPerks.has(attacker, FormPerks.MIST_REBOUND))
                SkillCooldowns.force(attacker, MIST_LEAP, Math.max(0, remaining - 30));
        }
        if (!target.hasStatusEffect(SscAddon.ROOTED)) return;
        for (DeerSkills caster : ACTIVE.values()) {
            if (caster.mist || caster.world != attacker.getWorld() || caster.harvestUntil <= caster.world.getTime()
                    || !caster.roots.contains(target) || !FormPerks.has(caster.player, FormPerks.CROWN_HARVEST)
                    || !friend(caster.player, attacker)) continue;
            caster.harvestUntil = 0;
            caster.player.heal(2);
            caster.healingLeaves(caster.player, 5);
            if (attacker != caster.player) {
                attacker.heal(2);
                caster.healingLeaves(attacker, 5);
            }
        }
    }

    private void tickForest() {
        if (grove != null && world.getTime() >= groveEnd) {
            if (groveHealed && player.squaredDistanceTo(grove) <= 49 && FormPerks.has(player, FormPerks.CROWN_REGROW))
                ManaUtils.gainPlayerMana(player, 15);
            grove = null;
            guests.clear();
        }
        double courage = ManaUtils.getPlayerMana(player);
        int stage = grove != null ? 0 : courage >= 70 ? 2 : courage >= 30 ? 1 : 0;
        PowerUtils.setResourceValueAndSync(player, GROWTH, stage);
        if (stage > 0 && player.age % 20 == 0) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 25, stage - 1, false, false, false));
            if (stage == 2 && player.age % 40 == 0) {
                for (LivingEntity friend : nearby(player.getPos(), 5)) {
                    dew(friend);
                    if (friend.getHealth() < friend.getMaxHealth() && WhitelistUtils.isBuffTarget(player, friend)) {
                        friend.heal(1);
                        healingLeaves(friend, 3);
                    }
                }
            }
        }
        if (grove != null) {
            int age = (int) (world.getTime() - groveEnd + GROVE_TICKS);
            SustainedVisuals.touchAt(player, Kind.CROWN_GROVE, grove, age, GROVE_TICKS, 7, 0);
            boolean due = age > 0 && age % 20 == 0;
            boolean carry = FormPerks.has(player, FormPerks.CROWN_CARRY);
            if (!carry && !guests.isEmpty()) guests.clear();
            if (due || carry) {
                List<LivingEntity> inside = nearby(grove, 7);
                if (carry) trackGuests(inside);
                if (due) pulse(inside, false);
            }
        }
        guard.tick();
        if (harvestUntil > 0 && !FormPerks.has(player, FormPerks.CROWN_HARVEST)) harvestUntil = 0;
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
        Vec3d center = player.getPos();
        int radius = 6;
        if (player.isSneaking() && FormPerks.has(player, FormPerks.CROWN_REACH)) {
            var hit = player.raycast(8, 1, false);
            if (!(hit instanceof BlockHitResult block) || block.getType() != HitResult.Type.BLOCK
                    || block.getSide() != Direction.UP || !world.getWorldBorder().contains(block.getBlockPos()))
                return fail("roots");
            center = block.getPos();
            radius = 4;
        }
        ManaUtils.consumePlayerMana(player, ROOT_COST);
        roots.clear();
        harvestUntil = 0;
        for (LivingEntity target : nearby(center, radius)) {
            if (!AbilityUseGuard.enemy(player, target) || !player.canSee(target)) continue;
            if (target.addStatusEffect(new StatusEffectInstance(SscAddon.ROOTED, 55, 0, false, false, true), player))
                roots.add(target);
            target.damage(world.getDamageSources().playerAttack(player), 5);
            foliage(target.getPos().add(0, 0.4, 0), 12);
        }
        if (!roots.isEmpty()) {
            if (FormPerks.has(player, FormPerks.CROWN_ANCHOR)) ManaUtils.gainPlayerMana(player, 5);
            if (FormPerks.has(player, FormPerks.CROWN_HARVEST)) harvestUntil = world.getTime() + 55;
            if (TrinketUtils.isWearing(player, RegAddonItems.ROOTGUARD_RING)) {
                for (LivingEntity ally : nearby(player.getPos(), 6)) {
                    if (friend(player, ally))
                        ally.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 100, 0), player);
                }
            }
        }
        play(center, SoundEvents.BLOCK_ROOTED_DIRT_BREAK, 0.65f);
        ring(center, radius);
        return true;
    }

    private boolean grow() {
        if (!player.isOnGround()) return fail("ground");
        if (!enough(GROVE_COST)) return false;
        ManaUtils.consumePlayerMana(player, GROVE_COST);
        grove = player.getPos();
        groveEnd = world.getTime() + GROVE_TICKS;
        groveHealed = false;
        guests.clear();
        List<LivingEntity> inside = nearby(grove, 7);
        if (FormPerks.has(player, FormPerks.CROWN_CARRY)) trackGuests(inside);
        pulse(inside, TrinketUtils.isWearing(player, RegAddonItems.FIRST_RAIN_AMBER));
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

    private void dew(LivingEntity target) {
        if (!target.isOnFire() || !FormPerks.has(player, FormPerks.CROWN_DEW) || !friend(player, target)) return;
        long now = world.getTime();
        if (DEW_UNTIL.getOrDefault(target, 0L) > now) return;
        target.extinguish();
        DEW_UNTIL.put(target, now + 160);
        world.spawnParticles(ParticleTypes.SPLASH, target.getX(), target.getBodyY(.6), target.getZ(), 8, .3, .3, .3, .04);
    }

    // A first exit reserves two of this grove's scheduled pulses, including any spent back inside.
    private static final class Guest {
        boolean left;
        int remaining;
    }

    private void trackGuests(List<LivingEntity> inside) {
        for (var entry : guests.entrySet()) {
            var ally = entry.getKey();
            Guest guest = entry.getValue();
            if (guest.left && guest.remaining == 0) continue;
            if (ally.getWorld() != world || !friend(player, ally)) {
                guest.left = true;
                guest.remaining = 0;
            } else if (!guest.left && ally.squaredDistanceTo(grove) > 49) {
                guest.left = true;
                guest.remaining = 2;
            }
        }
        for (var ally : inside) {
            if (!guests.containsKey(ally) && friend(player, ally)) guests.put(ally, new Guest());
        }
    }

    private void treat(LivingEntity target, boolean firstRain) {
        float before = target.getHealth();
        if (before >= target.getMaxHealth()) return;
        boolean rescue = firstRain && before <= target.getMaxHealth() * .5f;
        target.heal(rescue ? 6 : 2);
        if (target.getHealth() > before) {
            groveHealed = true;
            healingLeaves(target, rescue ? 8 : 5);
        }
    }

    private void pulse(List<LivingEntity> inside, boolean firstRain) {
        world.spawnParticles(ParticleTypes.CHERRY_LEAVES, grove.x, grove.y + 2.5, grove.z, 16, 3, 1, 3, 0.03);
        for (LivingEntity target : inside) {
            if (WhitelistUtils.isBuffTarget(player, target)) {
                dew(target);
                treat(target, firstRain);
            } else if (AbilityUseGuard.enemy(player, target)) {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 22, 2, false, true, true), player);
            }
        }
        if (guests.isEmpty()) return;
        for (var entry : guests.entrySet()) {
            Guest guest = entry.getValue();
            if (guest.remaining <= 0) continue;
            guest.remaining--;
            LivingEntity ally = entry.getKey();
            if (ally.squaredDistanceTo(grove) > 49) treat(ally, false);
        }
    }

    public static void blocked(ServerPlayerEntity player, Identifier power) {
        if (!GUARD_POWER.equals(power)) return;
        DeerSkills state = state(player);
        if (state != null && !state.mist) state.guard.blocked();
    }

    public static void lower(ServerPlayerEntity player) {
        DeerSkills state = ACTIVE.get(player.getUuid());
        if (state != null && !state.mist && state.player == player && player.isAlive() && !player.isSpectator()
                && state.world == player.getWorld() && FormUtils.isForm(player, FormIdentifiers.CROWNWOOD)) state.guard.lower();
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
            if (state.mist || state.world != victim.getWorld() || state.player == attacker || !state.player.isAlive()
                    || !FormUtils.isForm(state.player, FormIdentifiers.CROWNWOOD)) continue;
            if (!(damage.getSource() instanceof PersistentProjectileEntity shot && shot.getPierceLevel() > 0)
                    && state.guard.shelters(victim, attacker)) return true;
            if (state.guard.covers(victim, attacker)) {
                state.guard.blocked();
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
}
