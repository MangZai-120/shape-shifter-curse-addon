package net.jackcooper.shapeShifterCurseAddon.util;

import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.jackcooper.shapeShifterCurseAddon.network.DecorationParticles;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.random.Random;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ParticleUtils {
	private static final Logger LOGGER = LoggerFactory.getLogger("ssc_addon/particles");
	private ParticleUtils() {
	}

	// 广播半径：默认 512 格（32 区块，技能主特效/一次性爆发，远距 + 最小粒子设置下可见）；
	// 充能/引导态「每 tick 持续」的高频粒子用 64 格（见 spawnParticlesNearby），减少远处玩家的高频网络包。
	private static final double BROADCAST_RANGE_SQ = 262144.0; // 512^2（32 区块）
	private static final double NEARBY_RANGE_SQ = 4096.0;      // 64^2

	public static Vec3d randomInSphere(double radius, Random random) {
		return spherePoint(radius, random.nextDouble(), random.nextDouble(), random.nextDouble());
	}

	public static Vec3d randomInSphere(double radius, java.util.Random random) {
		return spherePoint(radius, random.nextDouble(), random.nextDouble(), random.nextDouble());
	}

	private static Vec3d spherePoint(double radius, double length, double azimuth, double elevation) {
		double r = radius * Math.cbrt(length);
		double theta = azimuth * 2 * Math.PI;
		double phi = Math.acos(2 * elevation - 1);
		double sinPhi = Math.sin(phi);
		return new Vec3d(r * sinPhi * Math.cos(theta), r * Math.cos(phi), r * sinPhi * Math.sin(theta));
	}

	/** Same forced broadcast as spawnParticles, with explicit ownership for personal skill decoration. */
	public static void spawnDecorationParticles(ServerWorld world, Entity owner,
			ParticleEffect particle, double x, double y, double z, int count,
			double offsetX, double offsetY, double offsetZ, double speed) {
		DecorationParticles.forced(world, owner, particle,
				x, y, z, count, offsetX, offsetY, offsetZ, speed, 512);
	}

	/**
	 * 强制生成粒子效果，无视客户端粒子设置（最小/减少）。默认 512 格（32 区块）广播。
	 */
	public static <T extends ParticleEffect> void spawnParticles(ServerWorld world, T particle, Vec3d pos, int count, double offsetX, double offsetY, double offsetZ, double speed) {
		spawnParticles(world, particle, pos.x, pos.y, pos.z, count, offsetX, offsetY, offsetZ, speed);
	}

	/**
	 * 强制生成粒子效果，无视客户端粒子设置（最小/减少）。默认 512 格（32 区块）广播。
	 */
	public static <T extends ParticleEffect> void spawnParticles(ServerWorld world, T particle, double x, double y, double z, int count, double offsetX, double offsetY, double offsetZ, double speed) {
		spawnParticlesRanged(world, particle, x, y, z, count, offsetX, offsetY, offsetZ, speed, BROADCAST_RANGE_SQ);
	}

	/**
	 * 强制生成粒子，但只广播给 64 格内玩家——用于充能/引导态「每 tick 持续」的高频粒子，
	 * 减少远处玩家收到的高频网络包（技能主特效/一次性爆发仍用 512 格 spawnParticles 保证远距可见）。
	 */
	public static <T extends ParticleEffect> void spawnParticlesNearby(ServerWorld world, T particle, Vec3d pos, int count, double offsetX, double offsetY, double offsetZ, double speed) {
		spawnParticlesRanged(world, particle, pos.x, pos.y, pos.z, count, offsetX, offsetY, offsetZ, speed, NEARBY_RANGE_SQ);
	}

	/**
	 * 强制生成粒子，但只广播给 64 格内玩家（xyz 重载）。
	 */
	public static <T extends ParticleEffect> void spawnParticlesNearby(ServerWorld world, T particle, double x, double y, double z, int count, double offsetX, double offsetY, double offsetZ, double speed) {
		spawnParticlesRanged(world, particle, x, y, z, count, offsetX, offsetY, offsetZ, speed, NEARBY_RANGE_SQ);
	}

	private static <T extends ParticleEffect> void spawnParticlesRanged(ServerWorld world, T particle, double x, double y, double z, int count, double offsetX, double offsetY, double offsetZ, double speed, double maxDistSq) {
		if (world == null) return;
		try {
			// 使用 force=true 的 ParticleS2CPacket，使粒子在"最小"设置下仍然可见
			ParticleS2CPacket packet = new ParticleS2CPacket(particle, true, x, y, z,
					(float) offsetX, (float) offsetY, (float) offsetZ, (float) speed, count);
			for (ServerPlayerEntity player : world.getPlayers()) {
				if (player.squaredDistanceTo(x, y, z) <= maxDistSq) {
					if (!DecorationParticles.trySendScoped(world, player, packet))
						player.networkHandler.sendPacket(packet);
				}
			}
		} catch (Exception e) {
			LOGGER.debug("Failed to send particle packet", e);
		}
	}

	public static void spawnSnowflakeParticles(ServerWorld world, Vec3d pos) {
		spawnParticles(world, ParticleTypes.SNOWFLAKE, pos, 5, 0.2, 0.2, 0.2, 0.02);
	}

	public static void spawnHitParticles(ServerWorld world, Vec3d pos) {
		spawnParticles(world, ParticleTypes.SNOWFLAKE, pos, 20, 0.5, 0.5, 0.5, 0.1);
		spawnParticles(world, ParticleTypes.CLOUD, pos, 10, 0.3, 0.3, 0.3, 0.05);
	}

	// ===== 水花爆开（仿 RC-4 药水破碎）：水矛落地 / 涡流释放共用 =====
	private static final DustParticleEffect WATER_CYAN_DUST =
			new DustParticleEffect(new Vector3f(0.20f, 0.62f, 0.92f), 1.5f);
	private static final BlockStateParticleEffect WATER_PRISMARINE =
			new BlockStateParticleEffect(ParticleTypes.BLOCK,
					Blocks.PRISMARINE.getDefaultState());

	/**
	 * 仿 RC-4 药水破碎的水花爆开特效：中心水花/泡泡/青色尘埃扩散云 + 向外抛射的水滴与青色碎块（带重力 → 抛物线）。
	 * 全部 force=true，最小粒子设置下也可见；scale 控制规模。
	 */
	public static void spawnWaterBurst(ServerWorld world, double x, double y, double z, double scale) {
		spawnWaterBurst(world, null, x, y, z, scale);
	}

	/** Own skill bursts can avoid the camera; projectile impacts use the original overload. */
	public static void spawnWaterBurst(ServerWorld world, Entity owner, double x, double y, double z, double scale) {
		if (world == null) return;
		Random rnd = world.getRandom();
		DecorationParticles.forced(world, owner, ParticleTypes.SPLASH, x, y, z, (int) (40 * scale), 0.6 * scale, 0.3, 0.6 * scale, 0.2, 512);
		DecorationParticles.forced(world, owner, ParticleTypes.BUBBLE, x, y, z, (int) (20 * scale), 0.5 * scale, 0.3, 0.5 * scale, 0.05, 512);
		DecorationParticles.forced(world, owner, WATER_CYAN_DUST, x, y + 0.3, z, (int) (18 * scale), 0.5 * scale, 0.35, 0.5 * scale, 0.02, 512);
		int n = (int) (24 * scale);
		for (int i = 0; i < n; i++) {
			double ang = rnd.nextDouble() * Math.PI * 2;
			double horiz = (0.3 + rnd.nextDouble() * 0.5) * scale;
			double vx = Math.cos(ang) * horiz;
			double vz = Math.sin(ang) * horiz;
			double vy = 0.35 + rnd.nextDouble() * 0.45;
			// count=0 → offset 作为速度向量；白色水花与青色海晶石碎块都带重力 → 抛物线
			DecorationParticles.forced(world, owner, (i & 1) == 0 ? ParticleTypes.SPLASH : WATER_PRISMARINE,
					x, y + 0.2, z, 0, vx, vy, vz, 1.0, 512);
		}
	}
}
