package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.FormSpellStyle;
import net.jackcooper.shapeShifterCurseAddon.spell.FormationElement;
import net.jackcooper.shapeShifterCurseAddon.spell.MoistureHealing;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoLegacyCasting;
import net.jackcooper.shapeShifterCurseAddon.util.UuidStringList;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class ReturningMoonEntity extends SpellBoltEntity {
    private static final double SPEED = 1.0;
    private static final double MAX_DISTANCE = 16.0;
    private static final double HIT_HEAL_BONUS = 2.0;
    private static final BalanceReader BAL = new BalanceReader("spells.returning_moon_entity");
    private static final TrackedData<Boolean> RETURNING =
            DataTracker.registerData(ReturningMoonEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> CHARGED =
            DataTracker.registerData(ReturningMoonEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private final Set<UUID> touched = new HashSet<>();
    private double speed;
    private float heal;
    private float bonus;
    private boolean reversed;
    private MoistureHealing healing;

    ReturningMoonEntity(EntityType<? extends ReturningMoonEntity> type, World world) {
        super(type, world);
    }

    public ReturningMoonEntity(ServerPlayerEntity caster, float damage, float heal, float nominal,
                               double speedMultiplier, int exp, UUID refundCastId) {
        this(SpellBolts.RETURNING_MOON, caster.getWorld());
        launch(caster, damage, BAL.d("speed", SPEED) * speedMultiplier, maxDistance(), exp, refundCastId);
        this.heal = heal;
        bonus = nominal > 0 ? (float)(BAL.d("hit_heal_bonus", HIT_HEAL_BONUS) * heal / nominal) : 0;
        healing = FormSpellStyle.currentHealing(caster);
        reversed = NeoLegacyCasting.reversed();
    }

    public static double maxDistance() {
        return BAL.d("max_distance", MAX_DISTANCE);
    }

    @Override
    protected void initDataTracker() {
        dataTracker.startTracking(RETURNING, false);
        dataTracker.startTracking(CHARGED, false);
    }

    public boolean isReturning() {
        return dataTracker.get(RETURNING);
    }

    public boolean isCharged() {
        return dataTracker.get(CHARGED);
    }

    @Override
    protected void fly(ServerPlayerEntity caster) {
        if (!isReturning()) {
            // 首刻已应用形态速度倍率。最后一刻的去程可能被射程裁短，不能用它决定回程速度。
            if (speed == 0) speed = getVelocity().length();
            super.fly(caster);
            return;
        }
        Vec3d toCaster = caster.getBoundingBox().getCenter().subtract(getPos());
        boolean arrived = toCaster.lengthSquared() <= speed * speed;
        Vec3d motion = arrived ? toCaster : toCaster.normalize().multiply(speed);
        setVelocity(motion);
        boolean blocked = sweep(caster, motion, false);
        if (isRemoved()) return;
        if (arrived && !blocked) restore(caster);
        if (blocked || arrived) discard();
    }

    @Override
    protected void reachEnd(ServerPlayerEntity caster) {
        touched.clear();
        dataTracker.set(RETURNING, true);
        setVelocity(caster.getBoundingBox().getCenter().subtract(getPos()).normalize().multiply(speed));
        velocityDirty = true;
        caster.getServerWorld().spawnParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 9, .16, .16, .16, .035);
        AddonSoundRange.play(this, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, .7f, isCharged() ? 1.6f : 1.25f);
    }

    @Override
    protected boolean accepts(ServerPlayerEntity caster, LivingEntity target) {
        if (target == caster || touched.contains(target.getUuid())) return false;
        if (!isReturning()) return super.accepts(caster, target);
        return !reversed && target.isAlive() && !target.isSpectator() && !(target instanceof ArmorStandEntity)
                && WhitelistUtils.isBuffTarget(caster, target) && !DomainManager.blocksTargeting(caster, target);
    }

    @Override
    protected void onEntityHit(EntityHitResult contact) {
        LivingEntity target = (LivingEntity)contact.getEntity();
        if (!touched.add(target.getUuid())) return;
        if (isReturning()) {
            restore(target);
            return;
        }
        super.onEntityHit(contact);
        if (hit(target, FormationElement.LUNAR)) {
            dataTracker.set(CHARGED, true);
            Vec3d point = contact.getPos();
            ((ServerWorld)getWorld()).spawnParticles(ParticleTypes.END_ROD, point.x, point.y, point.z, 6, .1, .1, .1, .04);
        }
    }

    private void restore(LivingEntity target) {
        float amount = isCharged() ? heal + bonus : heal;
        if (reversed) {
            target.damage(target.getDamageSources().magic(), amount);
            return;
        }
        if (healing != null) healing.heal(target, amount, value -> target.heal((float)value));
        else target.heal(amount);
        ServerWorld world = (ServerWorld)getWorld();
        world.spawnParticles(ParticleTypes.HEART, target.getX(), target.getBodyY(.8), target.getZ(),
                isCharged() ? 3 : 1, .24, .18, .24, 0);
        AddonSoundRange.play(world, null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.PLAYERS, .6f, isCharged() ? 1.75f : 1.4f);
    }

    @Override
    protected void trail() {
        getWorld().addParticle(isReturning() && isCharged() ? ParticleTypes.WAX_OFF : ParticleTypes.END_ROD,
                getX(), getY(), getZ(), 0, .01, 0);
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound tag) {
        super.writeCustomDataToNbt(tag);
        tag.putBoolean("Returning", isReturning());
        tag.putBoolean("Charged", isCharged());
        tag.putBoolean("Reversed", reversed);
        tag.putDouble("Speed", speed);
        tag.putFloat("Heal", heal);
        tag.putFloat("Bonus", bonus);
        UuidStringList.write(tag, "Touched", touched);
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound tag) {
        super.readCustomDataFromNbt(tag);
        dataTracker.set(RETURNING, tag.getBoolean("Returning"));
        dataTracker.set(CHARGED, tag.getBoolean("Charged"));
        reversed = tag.getBoolean("Reversed");
        speed = tag.getDouble("Speed");
        heal = tag.getFloat("Heal");
        bonus = tag.getFloat("Bonus");
        touched.clear();
        UuidStringList.read(tag, "Touched", touched);
    }
}
