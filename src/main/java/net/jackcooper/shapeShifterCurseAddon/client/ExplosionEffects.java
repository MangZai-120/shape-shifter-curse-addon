package net.jackcooper.shapeShifterCurseAddon.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.ExplosionWarningRing;
import net.jackcooper.shapeShifterCurseAddon.spell.ExplosionRules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Vector3f;
import java.util.List;
import java.util.stream.Stream;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundEvents;

/** Bounded local particles and the 21-second theme audio for one server-authorized sequence.
 * 2026-09-22 rework: the theme track (3s fade-in, blast at its 8th second) is the sole audio —
 * vanilla TNT blast overlay and pre-blast warning beeps are removed. Volume follows the agreed
 * distance curve (full within 128, linear to zero at 328) times the 3-second fade-in. */
@Environment(EnvType.CLIENT)
public final class ExplosionEffects {
	private static final DustParticleEffect RED = new DustParticleEffect(new Vector3f(1, 0.12f, 0.08f), 2.5f);
	private ExplosionWarningRing warning;
	private boolean interrupted;
	private ThemeSound theme;
	/** 生效核心半径：包内快照优先（reload 后与服务端结算同源），无包值回退当前 Rules。 */
	private static double coreRadius(Double packetCore) {
		return packetCore != null && packetCore > 0 ? packetCore : ExplosionRules.coreRadius();
	}

	public void tick(ClientWorld world, Vec3d center, int elapsed, boolean detonated, Double packetCoreRadius) {
		if (interrupted) return;
		// The enlarged audience receives audio; geometry/particles retain the original 200-block range.
		if (!detonated && elapsed >= ExplosionRules.SOUND_START_TICKS && theme == null) {
			theme = new ThemeSound(world, center);
			MinecraftClient.getInstance().getSoundManager().play(theme);
		}
		var listener = MinecraftClient.getInstance().player;
		if (listener == null || !ExplosionRules.visualsInRange(listener.squaredDistanceTo(center))) return;
		if (detonated) {
			// 大团火光和烟由快照时钟驱动的像素动画承担，只留少量独立运动的火星。
			int since = elapsed - ExplosionRules.EXPLODE_TICKS;
			if (since >= 0 && since < ExplosionRules.AFTER_GLOW_TICKS)
				sparks(world, center, since < 6 ? 16 : 4, packetCoreRadius);
			return;
		}
		// 400 伤警示圈（2026-09-22 用户需求）：爆炸前 8 秒起，红/黑/紫三色粒子圈标出 400 伤范围
		// （32 格处伤害恰为 400，即 CORE_RADIUS；与音频起播、光柱启动同时刻）。
		if (elapsed >= ExplosionRules.SOUND_START_TICKS && world.getTime() % 2 == 0) {
			if (warning == null) warning = new ExplosionWarningRing();
			warning.emit(world.getTime(), elapsed - ExplosionRules.SOUND_START_TICKS, coreRadius(packetCoreRadius));
		}
		// The beam and circles are textured. Sparse sparks never require particle packets.
		double height = ExplosionRules.beamHeight(elapsed);
		for (int i = 0; i < 6 && height > 0; i++) {
			particle(RED, center.add((world.random.nextDouble() - 0.5) * 0.5,
					world.random.nextDouble() * height, (world.random.nextDouble() - 0.5) * 0.5), Vec3d.ZERO, 14);
		}
	}

	public ExplosionWarningRing warning() {
		return warning;
	}

	/** 火星：火焰粒子从核心杀伤圈内随机位置向上蹦出（带随机水平散布，向上速度 0.2-0.7）。 */
	private static void sparks(ClientWorld world, Vec3d center, int count, Double packetCore) {
		for (int i = 0; i < count; i++) {
			double angle = world.random.nextDouble() * Math.PI * 2;
			double dist = world.random.nextDouble() * coreRadius(packetCore);
			Vec3d pos = center.add(Math.cos(angle) * dist, world.random.nextDouble() * 2, Math.sin(angle) * dist);
			Vec3d vel = new Vec3d((world.random.nextDouble() - 0.5) * 0.4,
					0.2 + world.random.nextDouble() * 0.5, (world.random.nextDouble() - 0.5) * 0.4);
			particle(ParticleTypes.FLAME, pos, vel, 30);
		}
	}

	private static void particle(ParticleEffect effect, Vec3d position, Vec3d velocity, int life) {
		var particle = MinecraftClient.getInstance().particleManager.addParticle(effect,
				position.x, position.y, position.z, velocity.x, velocity.y, velocity.z);
		if (particle != null) particle.setMaxAge(life);
	}

	public void stop() {
		if (theme != null) MinecraftClient.getInstance().getSoundManager().stop(theme);
		theme = null;
	}

	/** Stop the theme before playing one pair of local cancellation cues. No blast particles are emitted. */
	public void interrupt(Vec3d center, boolean playCue) {
		if (interrupted) return;
		interrupted = true;
		stop();
		if(playCue)playSuppressionCues(center);
	}
	public static void playSuppressionCues(Vec3d center) {
		var client=MinecraftClient.getInstance();if(client.player==null)return;
		for(var sound:suppressionCues(Math.sqrt(client.player.squaredDistanceTo(center))))client.getSoundManager().play(sound);
	}

	private static List<SoundInstance> suppressionCues(double distance) {
		float volume = ExplosionRules.soundVolume(distance);
		if (volume <= 0) return List.of();
		// Listener-relative feedback retains the explosion audience curve and PLAYERS volume,
		// while the domain's world-sound barrier cannot swallow the cancellation notification.
		return Stream.of(SoundEvents.BLOCK_GLASS_BREAK, SoundEvents.BLOCK_FIRE_EXTINGUISH)
				.<SoundInstance>map(sound -> new PositionedSoundInstance(
						sound.getId(), SoundCategory.PLAYERS, volume, 1f, Random.create(), false, 0,
						SoundInstance.AttenuationType.NONE, 0, 0, 0, true)).toList();
	}

	/** 主题音频实例：AttenuationType.NONE 绕开原版二次衰减，音量逐 tick 按渐入×距离曲线重算。 */
	private static final class ThemeSound extends MovingSoundInstance {
		private final ClientWorld world;
		private final Vec3d center;
		private final long startedAt;

		ThemeSound(ClientWorld world, Vec3d center) {
			super(SscAddon.EXPLOSION_THEME_EVENT,
					SoundCategory.PLAYERS, Random.create());
			this.world = world;
			this.center = center;
			this.startedAt = world.getTime();
			x = center.x; y = center.y; z = center.z;
			this.pitch = 1.0f;
			attenuationType = AttenuationType.NONE;
			repeat = false;
			tick();
		}

		@Override public void tick() {
			var client = MinecraftClient.getInstance();
			if (client.world != world || client.player == null) {
				volume = 0;
				setDone();
				return;
			}
			int since = (int) Math.max(0, world.getTime() - startedAt);
			volume = ExplosionRules.themeVolume(ExplosionRules.SOUND_START_TICKS + since,
					Math.sqrt(client.player.squaredDistanceTo(center)));
			if (volume <= 0f && since > ExplosionRules.SOUND_FADE_TICKS) setDone();
		}

		@Override public boolean shouldAlwaysPlay() { return true; }
	}
}
