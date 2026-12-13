package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.BoughEffectInstanceAccessor;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.FormationElement;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellHitHelper;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Comparator;
import java.util.UUID;

public final class LightEaterEntity extends SpellBoltEntity implements SpellHitHelper.FollowUp {
    private static final double SPEED = 1.6;
    private static final double MAX_DISTANCE = 40.0;
    private static final int DEVOUR_TICKS = 100;
    private static final double DAMAGE_PER_SECOND = 1.0;
    private static final BalanceReader BAL = new BalanceReader("spells.light_eater_entity");
    private static final Comparator<StatusEffectInstance> PRIORITY =
            Comparator.comparingInt(StatusEffectInstance::getAmplifier)
                    .thenComparingInt(StatusEffectInstance::getDuration)
                    .thenComparing(effect -> Registries.STATUS_EFFECT.getId(effect.getEffectType()));

    private float damagePerSecond;
    private int devourTicks;

    LightEaterEntity(EntityType<? extends LightEaterEntity> type, World world) {
        super(type, world);
    }

    public LightEaterEntity(ServerPlayerEntity caster, float damage, float nominal,
                            double speedMultiplier, int exp, UUID refundCastId) {
        this(SpellBolts.LIGHT_EATER, caster.getWorld());
        launch(caster, damage, BAL.d("speed", SPEED) * speedMultiplier, maxDistance(), exp, refundCastId);
        devourTicks = BAL.i("devour_ticks", DEVOUR_TICKS);
        damagePerSecond = nominal > 0 ? (float)(BAL.d("damage_per_second", DAMAGE_PER_SECOND) * damage / nominal) : 0;
    }

    public static double maxDistance() {
        return BAL.d("max_distance", MAX_DISTANCE);
    }

    @Override
    protected void initDataTracker() {}

    @Override
    protected void onEntityHit(EntityHitResult contact) {
        super.onEntityHit(contact);
        LivingEntity target = (LivingEntity)contact.getEntity();
        if (hit(target, FormationElement.VOID)) {
            Vec3d pos = contact.getPos();
            ((ServerWorld)getWorld()).spawnParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y, pos.z,
                    16, .18, .18, .18, .07);
            AddonSoundRange.play(getWorld(), null, pos.x, pos.y, pos.z,
                    SoundEvents.BLOCK_SCULK_CATALYST_BLOOM, SoundCategory.PLAYERS, .8f, .95f);
        }
        discard();
    }

    @Override
    public float bonusAfterHit(LivingEntity target) {
        StatusEffectInstance effect = target.getStatusEffects().stream().filter(LightEaterEntity::ordinaryBuff)
                .max(PRIORITY).orElse(null);
        if (effect == null) return 0;
        int duration = effect.getDuration();
        int spent = Math.min(duration, devourTicks);
        if (spent <= 0) return 0;
        var access = (BoughEffectInstanceAccessor)(Object)effect;
        if (spent < duration) {
            // 仅扣当前层时长，不重放吸收、生命提升等属性，也不覆盖粒子、图标及隐藏层。
            access.ssca$setDuration(duration - spent);
            var packet = new EntityStatusEffectS2CPacket(target.getId(), effect);
            if (target instanceof ServerPlayerEntity player) player.networkHandler.sendPacket(packet);
            if (target.getControllingPassenger() instanceof ServerPlayerEntity rider) rider.networkHandler.sendPacket(packet);
        } else {
            StatusEffectInstance hidden = access.ssca$hiddenEffect();
            if (hidden == null) {
                if (!target.removeStatusEffect(effect.getEffectType())) return 0;
            } else {
                target.setStatusEffect(hidden, null);
                if (target.getStatusEffect(effect.getEffectType()) != hidden) return 0;
            }
        }
        ((ServerWorld)getWorld()).spawnParticles(ParticleTypes.SOUL, target.getX(), target.getBodyY(.6),
                target.getZ(), 5, .18, .25, .18, .02);
        return spent * damagePerSecond / 20f;
    }

    private static boolean ordinaryBuff(StatusEffectInstance effect) {
        StatusEffect type = effect.getEffectType();
        return type.getCategory() == StatusEffectCategory.BENEFICIAL && !type.isInstant()
                && !effect.isInfinite() && effect.getDuration() > 0 && !BoughEffectLayers.isAbility(effect)
                && Registries.STATUS_EFFECT.getId(type).getNamespace().equals("minecraft");
    }

    @Override
    protected void trail() {
        getWorld().addParticle(ParticleTypes.REVERSE_PORTAL, getX(), getY(), getZ(), 0, .02, 0);
        getWorld().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, 0, 0);
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound tag) {
        super.writeCustomDataToNbt(tag);
        tag.putInt("DevourTicks", devourTicks);
        tag.putFloat("DamagePerSecond", damagePerSecond);
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound tag) {
        super.readCustomDataFromNbt(tag);
        devourTicks = tag.getInt("DevourTicks");
        damagePerSecond = tag.getFloat("DamagePerSecond");
    }
}
