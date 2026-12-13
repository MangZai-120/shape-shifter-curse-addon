package net.jackcooper.shapeShifterCurseAddon.entity;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.jackcooper.shapeShifterCurseAddon.ability.NpcCombatEnhancements;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyEffects;
import net.jackcooper.shapeShifterCurseAddon.anomaly.SpellAnomalyHits;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.pathing.LandPathNodeMaker;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.GolemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class StoneGolemEntity extends GolemEntity {
    public static final Identifier ID = new Identifier("ssc_addon", "stone_golem");
    public static final EntityType<StoneGolemEntity> TYPE =
            FabricEntityTypeBuilder.<StoneGolemEntity>create(SpawnGroup.MISC, StoneGolemEntity::new)
                    .dimensions(EntityDimensions.fixed(1.35f, 2.5f)).trackRangeChunks(8).trackedUpdateRate(2)
                    .disableSaving().disableSummon().build();
    private static final Map<UUID, StoneGolemEntity> ACTIVE = new HashMap<>();
    private static final int RANGE = 12;
    private static final int ATTACK_INTERVAL = 40;
    private static final int ORDER_TICKS = 100;
    private ServerPlayerEntity owner;
    private long expiresAt;
    private LivingEntity orderedTarget;
    private int orderUntil;
    private int nextScan;
    private int nextPath;
    private int nextAttack;
    private int swingStart = -100;

    public static void register() {
        Registry.register(Registries.ENTITY_TYPE, ID, TYPE);
        FabricDefaultAttributeRegistry.register(TYPE, createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.8)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24));
        // 箭矢和法术未必更新原版的近战记录。月灵的光弹也归因主人，不能代主人下令。
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, source, amount) -> {
            if (amount > 0 && source.getAttacker() instanceof ServerPlayerEntity player
                    && !(source.getSource() instanceof LunarSpiritBoltEntity)) {
                StoneGolemEntity golem = ACTIVE.get(player.getUuid());
                if (golem != null && golem.validTarget(victim)) {
                    golem.orderedTarget = victim;
                    golem.orderUntil = golem.age + ORDER_TICKS;
                    golem.nextScan = golem.age;
                }
            }
            return true;
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof StoneGolemEntity golem) ACTIVE.remove(golem.getOwnerUuid(), golem);
        });
        // 模拟距离外的实体不走 mobTick，仍按世界时间到期。discard 会同步触发 ENTITY_UNLOAD。
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ACTIVE.isEmpty()) return;
            for (StoneGolemEntity golem : List.copyOf(ACTIVE.values())) {
                if (!golem.hasOwner() || golem.getWorld().getTime() >= golem.expiresAt) golem.expire();
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    private StoneGolemEntity(EntityType<? extends StoneGolemEntity> type, World world) {
        super(type, world);
        setPersistent();
        setStepHeight(1.0f);
    }

    public static boolean summon(ServerPlayerEntity caster, int health, float power, int ticks) {
        Vec3d ground = findGround(caster);
        if (ground == null) return false;
        ServerWorld world = caster.getServerWorld();
        StoneGolemEntity golem = new StoneGolemEntity(TYPE, world);
        golem.owner = caster;
        golem.addCommandTag("ssc_owner:" + caster.getUuid());
        golem.expiresAt = world.getTime() + ticks;
        golem.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(health);
        golem.setHealth(golem.getMaxHealth());
        golem.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE).setBaseValue(power);
        ((SpellAnomalyHits.SummonedData) golem).ssca$summonAnomaly(SpellAnomalyHits.current());
        golem.refreshPositionAndAngles(ground.x, ground.y, ground.z, caster.getYaw(), 0);
        golem.setOnGround(true);
        golem.orderedTarget = caster.getAttacking();
        golem.orderUntil = ORDER_TICKS - (caster.age - caster.getLastAttackTime());
        if (!world.spawnEntity(golem)) return false;
        // 生成成功才顶替。代厄之契在旧实体卸载时始终能找到新伙伴。
        StoneGolemEntity previous = ACTIVE.put(caster.getUuid(), golem);
        if (previous != null) previous.expire();
        golem.stoneParticles(world);
        AddonSoundRange.play(golem, SoundEvents.ENTITY_IRON_GOLEM_REPAIR, 1f, 1f);
        return true;
    }

    @Nullable
    public static Vec3d findGround(ServerPlayerEntity caster) {
        ServerWorld world = caster.getServerWorld();
        StoneGolemEntity previous = ACTIVE.get(caster.getUuid());
        for (BlockPos feet : BlockPos.iterateOutwards(caster.getBlockPos(), 3, 1, 3)) {
            Vec3d pos = Vec3d.ofBottomCenter(feet);
            Box box = TYPE.getDimensions().getBoxAt(pos);
            if (box.intersects(caster.getBoundingBox()) || !world.isInBuildLimit(feet.down())
                    || box.maxY > world.getTopY() || !world.getWorldBorder().contains(box)
                    || !groundLoaded(world, feet)
                    || LandPathNodeMaker.getLandNodeType(world, feet.mutableCopy()) != PathNodeType.WALKABLE
                    || !world.isSpaceEmpty(box) || world.containsFluid(box)
                    || !world.getOtherEntities(previous, box, e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator()).isEmpty()
                    || DomainManager.blocksPath(world, caster.getPos(), pos, TYPE.getWidth() * 0.5)) continue;
            if (world.raycast(new RaycastContext(caster.getEyePos(), box.getCenter(), RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, caster)).getType() == HitResult.Type.MISS) return pos;
        }
        return null;
    }

    private static boolean groundLoaded(ServerWorld world, BlockPos feet) {
        // 身体宽于一格，落点靠近区块边缘时寻路和碰撞检查还会读取相邻区块。
        for (int x = (feet.getX() - 1) >> 4; x <= (feet.getX() + 1) >> 4; x++) {
            for (int z = (feet.getZ() - 1) >> 4; z <= (feet.getZ() + 1) >> 4; z++) {
                if (!world.getChunkManager().isChunkLoaded(x, z)) return false;
            }
        }
        return true;
    }

    @Nullable
    public UUID getOwnerUuid() {
        return owner == null ? null : owner.getUuid();
    }

    private boolean hasOwner() {
        return owner != null && owner.isAlive() && !owner.isSpectator() && owner.getWorld() == getWorld();
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
    }

    @Override
    public void tick() {
        if (getWorld() instanceof ServerWorld && (!hasOwner() || ACTIVE.get(getOwnerUuid()) != this
                || getWorld().getTime() >= expiresAt)) {
            expire();
            return;
        }
        super.tick();
    }

    @Override
    protected void mobTick() {
        LivingEntity target = getTarget();
        if (age >= nextScan || target != null && !target.isAlive()) {
            nextScan = age + 8;
            LivingEntity choice = chooseTarget();
            if (choice != target) {
                getNavigation().stop();
                nextPath = age;
                setTarget(choice);
                target = choice;
            }
        }
        if (target == null) {
            followOwner();
            return;
        }
        getLookControl().lookAt(target, 30, 30);
        if (inReach(target)) {
            getNavigation().stop();
            if (age >= nextAttack) tryAttack(target);
        } else if (age >= nextPath) {
            getNavigation().startMovingTo(target, 1.1);
            nextPath = age + 8;
        }
    }

    private boolean inReach(LivingEntity target) {
        double reach = 1.65 + target.getWidth() * 0.5;
        return squaredDistanceTo(target) <= reach * reach && canSee(target);
    }

    private void followOwner() {
        if (age < nextPath) return;
        nextPath = age + 10;
        double distance = squaredDistanceTo(owner);
        if (distance <= 3 * 3 || DomainManager.blocksTargeting(this, owner)) {
            getNavigation().stop();
            return;
        }
        if (distance > 14 * 14 && !AnomalyEffects.teleportBlocked(this)) {
            Vec3d ground = findGround(owner);
            if (ground != null && !DomainManager.blocksTeleport(this, getWorld(), ground)) {
                getNavigation().stop();
                refreshPositionAndAngles(ground.x, ground.y, ground.z, owner.getYaw(), 0);
                setVelocity(Vec3d.ZERO);
                fallDistance = 0;
                stoneParticles(owner.getServerWorld());
                return;
            }
        }
        getNavigation().startMovingTo(owner, 1.15);
    }

    private boolean validTarget(LivingEntity target) {
        if (target == null || target == this || target == owner || !target.isAlive() || !target.isAttackable()
                || target.isInvulnerable() || target.isSpectator() || target instanceof ArmorStandEntity
                || target.getWorld() != getWorld() || squaredDistanceTo(target) > RANGE * RANGE
                || owner.squaredDistanceTo(target) > 16 * 16) return false;
        if (target instanceof Tameable tame && owner.getUuid().equals(tame.getOwnerUuid())
                || target instanceof LunarSpiritEntity spirit && owner.getUuid().equals(spirit.getOwnerUuid())
                || NpcCombatEnhancements.owner(target) == owner || target.isTeammate(owner)
                || WhitelistUtils.isProtected(owner, target)) return false;
        if (DomainManager.blocksTargeting(this, target) || DomainManager.blocksTargeting(owner, target)) return false;
        return !(target instanceof PlayerEntity player) || !player.isCreative()
                && owner.getServer().isPvpEnabled() && owner.shouldDamagePlayer(player);
    }

    @Nullable
    private LivingEntity chooseTarget() {
        if (squaredDistanceTo(owner) > 16 * 16 || DomainManager.blocksTargeting(this, owner)) return null;
        if (age < orderUntil && validTarget(orderedTarget) && canSee(orderedTarget)) return orderedTarget;
        LivingEntity attacker = owner.getAttacker();
        if (validTarget(attacker) && canSee(attacker)) return attacker;
        // 自动索敌只看生物，路过的玩家永远不会因距离近成为候选。
        MobEntity best = null;
        boolean defending = false;
        double nearest = Double.POSITIVE_INFINITY;
        for (MobEntity mob : getWorld().getEntitiesByClass(MobEntity.class, getBoundingBox().expand(RANGE), Entity::isAlive)) {
            boolean threatensOwner = mob.getTarget() == owner
                    || mob instanceof Angerable angry && owner.getUuid().equals(angry.getAngryAt());
            if (!threatensOwner && (defending || !(mob instanceof Monster) && mob.getTarget() != this)) continue;
            double distance = squaredDistanceTo(mob);
            if (threatensOwner == defending && distance >= nearest) continue;
            if (!validTarget(mob) || !canSee(mob)) continue;
            best = mob;
            defending = threatensOwner;
            nearest = distance;
        }
        return best;
    }

    @Override
    public boolean tryAttack(Entity enemy) {
        if (!(enemy instanceof LivingEntity target) || !(getWorld() instanceof ServerWorld world)
                || age < nextAttack || !hasOwner() || !validTarget(target) || !inReach(target)) return false;
        if (target instanceof PlayerEntity && target != owner.getAttacker()
                && (target != orderedTarget || age >= orderUntil)) return false;
        nextAttack = age + ATTACK_INTERVAL;
        world.sendEntityStatus(this, EntityStatuses.PLAY_ATTACK_SOUND);
        AddonSoundRange.play(this, SoundEvents.ENTITY_IRON_GOLEM_ATTACK, 1f, 1f);
        // 原版近战流程每次读取当前攻击属性，包含伙伴共鸣的临时修饰符。
        if (!super.tryAttack(target)) return false;
        double resistance = target.getAttributeValue(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE);
        target.addVelocity(0, 0.4 * Math.max(0, 1 - resistance), 0);
        target.velocityModified = true;
        SpellAnomalyHits.hit(((SpellAnomalyHits.SummonedData) this).ssca$summonAnomaly(), target);
        return true;
    }

    @Override
    public void handleStatus(byte status) {
        if (status == EntityStatuses.PLAY_ATTACK_SOUND) swingStart = age;
        else super.handleStatus(status);
    }

    public int swingStart() {
        return swingStart;
    }

    private void stoneParticles(ServerWorld world) {
        world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.TUFF.getDefaultState()),
                getX(), getBodyY(0.45), getZ(), 24, 0.45, 0.6, 0.45, 0.12);
    }

    private void expire() {
        if (getWorld() instanceof ServerWorld world) stoneParticles(world);
        discard();
    }

    @Override public boolean canBeLeashedBy(PlayerEntity player) { return false; }
    @Override public boolean canUsePortals() { return false; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_IRON_GOLEM_DEATH; }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        AddonSoundRange.play(this, SoundEvents.ENTITY_IRON_GOLEM_STEP, 1f, 1f);
    }
}
