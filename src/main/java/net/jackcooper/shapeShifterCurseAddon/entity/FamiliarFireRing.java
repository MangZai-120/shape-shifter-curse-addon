package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.List;
import java.util.function.Predicate;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.util.ParticleUtils;
import net.minecraft.enchantment.ProtectionEnchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.explosion.Explosion;

public final class FamiliarFireRing {
    private static final int COOLDOWN = 240;
    private static final RegistryKey<DamageType> DAMAGE = RegistryKey.of(RegistryKeys.DAMAGE_TYPE,
            new Identifier("ssc_addon", "witch_familiar_fire_ring"));
    private static final float FIRE_RING_EFFECT_RADIUS = 6.0f;
    private static final float FIRE_RING_DAMAGE = 6.0f;
    private static final int FIRE_RING_IGNITE_SECONDS = 3;
    private static final float PARTICLE_OUTER_RADIUS = 4.0f;
    private static final float PARTICLE_INNER_RADIUS = 2.0f;

    private final MobEntity fox;
    private final Predicate<LivingEntity> affects;
    private int cooldown;

    FamiliarFireRing(MobEntity fox, Predicate<LivingEntity> affects) {
        this.fox = fox;
        this.affects = affects;
    }

    void tick() {
        if (cooldown > 0) cooldown--;
        LivingEntity target = fox.getTarget();
        if (cooldown == 0 && target != null && fox.squaredDistanceTo(target) <= FIRE_RING_EFFECT_RADIUS * FIRE_RING_EFFECT_RADIUS
                && affects.test(target)) {
            useFireRing();
            cooldown = COOLDOWN;
        }
    }

    void read(NbtCompound nbt) { cooldown = Math.max(0, nbt.getInt("FireRingCooldown")); }
    void write(NbtCompound nbt) { nbt.putInt("FireRingCooldown", cooldown); }

	private void useFireRing() {
		if (!(fox.getWorld() instanceof ServerWorld serverWorld)) return;

		double x = fox.getX();
		double y = fox.getY();
		double z = fox.getZ();

		// 音效
		AddonSoundRange.play(serverWorld, null, x, y, z, SoundEvents.ITEM_FIRECHARGE_USE, fox.getSoundCategory(), 0.5f, 1.0f);
		AddonSoundRange.play(serverWorld, null, x, y, z, SoundEvents.BLOCK_FIRE_AMBIENT, fox.getSoundCategory(), 0.5f, 1.0f);
		AddonSoundRange.play(serverWorld, null, x, y, z, SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, fox.getSoundCategory(), 0.5f, 1.0f);

		// 粒子效果 - 外圈火焰（半径4格，64个采样点）
		for (int i = 0; i < 64; i++) {
			double angle = 2 * Math.PI * i / 64;
			double px = x + Math.cos(angle) * PARTICLE_OUTER_RADIUS;
			double pz = z + Math.sin(angle) * PARTICLE_OUTER_RADIUS;
			ParticleUtils.spawnParticles(serverWorld, ParticleTypes.FLAME, px, y + 0.5, pz, 1, 0.4, 0.6, 0.4, 0.01);
		}
		// 内圈火焰粒子
		for (int i = 0; i < 8; i++) {
			double angle = 2 * Math.PI * i / 8;
			double px = x + Math.cos(angle) * PARTICLE_INNER_RADIUS;
			double pz = z + Math.sin(angle) * PARTICLE_INNER_RADIUS;
			ParticleUtils.spawnParticles(serverWorld, ParticleTypes.FLAME, px, y + 0.5, pz, 1, 0.2, 0.3, 0.2, 0.04);
		}
		// 灵魂火焰粒子
		ParticleUtils.spawnParticles(serverWorld, ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.5, z, 8, 2.0, 1.0, 2.0, 0.0);

		// 爆炸游戏事件（原版会触发）
		serverWorld.emitGameEvent(fox, GameEvent.EXPLODE, fox.getPos());

		// === 复刻原版 ExplosionDamageEntityAction 逻辑 ===
		Vec3d explosionPos = fox.getPos();
		float q = FIRE_RING_EFFECT_RADIUS; // power * 2.0 = 6.0

		int k = MathHelper.floor(explosionPos.getX() - q - 1.0);
		int l = MathHelper.floor(explosionPos.getX() + q + 1.0);
		int r = MathHelper.floor(explosionPos.getY() - q - 1.0);
		int s = MathHelper.floor(explosionPos.getY() + q + 1.0);
		int t = MathHelper.floor(explosionPos.getZ() - q - 1.0);
		int u = MathHelper.floor(explosionPos.getZ() + q + 1.0);

		// 获取范围内所有实体（排除自身）
		List<Entity> entityList = serverWorld.getOtherEntities(
				fox, new Box(k, r, t, l, s, u));


		for (Entity targetEntity : entityList) {
			// 跳过爆炸免疫实体
			if (targetEntity.isImmuneToExplosion()) continue;
			// 跳过非生物实体或不应受火环影响的实体
			if (!(targetEntity instanceof LivingEntity living)) continue;
			if (!affects.test(living)) continue;

			// 计算归一化距离
			double w = Math.sqrt(targetEntity.squaredDistanceTo(explosionPos)) / (double) q;
			if (w > 1.0) continue;

			double dx = targetEntity.getX() - explosionPos.getX();
			double dy = living.getEyeY() - explosionPos.getY();
			double dz = targetEntity.getZ() - explosionPos.getZ();
			double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
			if (dist == 0.0) continue;

			dx /= dist;
			dy /= dist;
			dz /= dist;

			// 暴露度计算（视线检查）
			double exposure = Explosion.getExposure(explosionPos, targetEntity);
			double intensity = (1.0 - w) * exposure;

			// explosion_damage_entity = false，不造成爆炸伤害
			// 但应用爆炸击退
			double knockbackIntensity = ProtectionEnchantment.transformExplosionKnockback(living, intensity);
			targetEntity.setVelocity(targetEntity.getVelocity().add(
					dx * knockbackIntensity, dy * knockbackIntensity, dz * knockbackIntensity));

			// entity_action: 6点普通伤害（受护甲减伤）并点燃目标
			living.damage(living.getDamageSources().create(DAMAGE, fox), FIRE_RING_DAMAGE);
			living.setOnFireFor(FIRE_RING_IGNITE_SECONDS);
		}
	}
}
