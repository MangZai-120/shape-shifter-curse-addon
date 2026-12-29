package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.jackcooper.shapeShifterCurseAddon.ability.PrismPath.Bend;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.entity.LaserBeamEntity;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import org.joml.Vector3f;

/**
 * 荧光幼灵「法阵激光」渲染器：前方朝准星的发光法阵 + 释放期的双层信标式光柱。
 *
 * <p>法阵渲染在玩家眼前 {@code arrayDist} 处、法平面垂直于准星方向（本地 +Z=准星）；
 * 蓄力/释放/消退全程显示、随时间自转。光柱在释放(phase1)/消退(phase2)沿 +Z 延伸，
 * 消退期半径随进度缩小。
 */
@Environment(EnvType.CLIENT)
public class FluorescentLaserRenderer extends EntityRenderer<LaserBeamEntity> {
	// 与 LaserBeamEntity 一致（RELEASE_TICKS 仅作文档参考，渲染逻辑不直接读取故不在此声明）
	private static final int FADE_TICKS = 30;
	private static final int CORE_SAMPLES_PER_TICK = 3; // 60 particles per second at 20 TPS.
	private static final RenderLayer WARNING_LAYER = RenderLayer.getEntityTranslucentEmissive(
			new Identifier("minecraft", "textures/misc/white.png"));
	private static final float[] WARNING_COLOR = {1, .42f, .04f, .95f};

	// 增强斜后方三法阵偏移（与 Manager 一致）
	private static final int ENH_ARRAY_COUNT = 3;
	private static final double ENH_ARRAY_BACK = 1.6;
	private static final double ENH_ARRAY_SIDE = 1.3;
	private static final double ENH_ARRAY_UP = 1.7;

	public FluorescentLaserRenderer(EntityRendererFactory.Context ctx) {
		super(ctx);
	}

	@Override
	public void render(LaserBeamEntity entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vcp, int light) {
		// 海晶荧光坠增强单道：不依赖 owner 准星，实体本身就在法阵起点，按存的 dir 画缩型法阵 + 24 格光柱
		if (entity.isEnhanced()) {
			renderEnhanced(entity, tickDelta, matrices, vcp);
			return;
		}
		Entity owner = entity.getWorld().getEntityById(entity.getTrackedOwnerId());
		if (owner == null) return;

		Vec3d aim = entity.getBeamAim(tickDelta);
		if (aim.lengthSquared() == 0) return;
		float beamYaw = (float) Math.toDegrees(Math.atan2(-aim.x, aim.z));
		float beamPitch = (float) Math.toDegrees(Math.atan2(-aim.y, aim.horizontalLength()));
		double d = LaserBeamEntity.arrayDist();

		double ox = MathHelper.lerp(tickDelta, owner.prevX, owner.getX());
		double oy = MathHelper.lerp(tickDelta, owner.prevY, owner.getY()) + owner.getStandingEyeHeight();
		double oz = MathHelper.lerp(tickDelta, owner.prevZ, owner.getZ());
		double ex = MathHelper.lerp(tickDelta, entity.prevX, entity.getX());
		double ey = MathHelper.lerp(tickDelta, entity.prevY, entity.getY());
		double ez = MathHelper.lerp(tickDelta, entity.prevZ, entity.getZ());

		matrices.push();
		// The circle, charge lines and beam share the server's firing direction.
		matrices.translate((ox - ex) + aim.x * d, (oy - ey) + aim.y * d, (oz - ez) + aim.z * d);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-beamYaw));
		matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(beamPitch));

		int phaseId = entity.getPhaseId();
		float pt = entity.getPhaseTick() + tickDelta;
		float age = entity.age + tickDelta;
		float visibility = SpellSprites.fade(age / 6);
		if (phaseId == 2) visibility *= SpellSprites.fade((FADE_TICKS - pt) / 12);
		Vec3d start = new Vec3d(ox, oy, oz).add(aim.multiply(d));
		drawArray(SpellSprites.circles(vcp), matrices, start, 2.2f, age, visibility);
		if (entity.flashWarning() && owner == MinecraftClient.getInstance().player) {
			var pose = matrices.peek();
			SpellArrayMesh.ring(vcp.getBuffer(WARNING_LAYER), pose.getPositionMatrix(), pose.getNormalMatrix(),
					.19f, .018f, 32, 0, WARNING_COLOR);
		}
		matrices.pop();
		ArrayAfterglow.remember(entity, 0, start, -beamYaw, beamPitch, 2.2f, age, visibility, tickDelta);
		float radius = phaseId == 2 ? 2.5f * Math.max(0, 1 - pt / FADE_TICKS) : 2.5f;
		if (phaseId == 0) spawnArrayCoreParticles(entity, start, age);
		if (radius > .02f) {
			lightPath(entity, matrices, vcp, tickDelta, new Vec3d(ex,ey,ez), start, start.add(aim.multiply(entity.beamLength())),
					radius, phaseId == 0 ? pt * 140f / entity.getChargeTicks() : -1);
		}
		super.render(entity, yaw, tickDelta, matrices, vcp, light);
	}

	/** 海晶荧光坠增强渲染：在玩家斜后方左/右/上三位置画缩小旋转法阵（剩余数由实体同步）；发射时从对应法阵朝命中方向画光柱。 */
	private void renderEnhanced(LaserBeamEntity entity, float tickDelta, MatrixStack matrices, VertexConsumerProvider vcp) {
		Entity owner = entity.getWorld().getEntityById(entity.getTrackedOwnerId());
		if (owner == null) return;
		float oyaw = MathHelper.lerp(tickDelta, owner.prevYaw, owner.getYaw());
		float opitch = MathHelper.lerp(tickDelta, owner.prevPitch, owner.getPitch());
		double yawR = Math.toRadians(oyaw), pitchR = Math.toRadians(opitch);
		double ax = -Math.sin(yawR) * Math.cos(pitchR);
		double ay = -Math.sin(pitchR);
		double az = Math.cos(yawR) * Math.cos(pitchR);
		double ox = MathHelper.lerp(tickDelta, owner.prevX, owner.getX());
		double oy = MathHelper.lerp(tickDelta, owner.prevY, owner.getY()) + owner.getStandingEyeHeight();
		double oz = MathHelper.lerp(tickDelta, owner.prevZ, owner.getZ());
		double ex = MathHelper.lerp(tickDelta, entity.prevX, entity.getX());
		double ey = MathHelper.lerp(tickDelta, entity.prevY, entity.getY());
		double ez = MathHelper.lerp(tickDelta, entity.prevZ, entity.getZ());
		Vec3d aimV = new Vec3d(ax, ay, az);
		Vec3d rightV = aimV.crossProduct(new Vec3d(0, 1, 0));
		if (rightV.lengthSquared() < 1.0e-6) rightV = new Vec3d(1, 0, 0);
		rightV = rightV.normalize();
		Vec3d base = new Vec3d(ox, oy, oz).subtract(aimV.multiply(ENH_ARRAY_BACK));   // 斜后方
		Vec3d[] pos = new Vec3d[]{
				base.subtract(rightV.multiply(ENH_ARRAY_SIDE)),   // 左
				base.add(rightV.multiply(ENH_ARRAY_SIDE)),        // 右
				base.add(0, ENH_ARRAY_UP, 0)                      // 上
		};
		int left = entity.getArraysLeft();
		int firingIdx = entity.isFiring() ? entity.getFiringIdx() : -1;
		float age = entity.age + tickDelta;
		float visibility = SpellSprites.fade(age / 6);
		float arrayRadius = 2.2f * entity.enhArrayScale();
		VertexConsumer buf = SpellSprites.circles(vcp);
		// 剩余待发射法阵（斜后方，缩小旋转，实时朝锁定点预瞑——未同步时回退朝准星）
		Vec3d lock = entity.getLockPoint();
		for (int i = ENH_ARRAY_COUNT - left; i < ENH_ARRAY_COUNT; i++) {
			if (i < 0 || i > 2) continue;
			Vec3d p = pos[i];
			float ryaw = -oyaw, rpitch = opitch;   // 回退：朝玩家准星
			if (lock != null) {
				Vec3d d = lock.subtract(p);
				if (d.lengthSquared() > 1.0e-6) {
					d = d.normalize();
					ryaw = -(float) Math.toDegrees(Math.atan2(-d.x, d.z));
					rpitch = (float) Math.toDegrees(Math.asin(MathHelper.clamp(-d.y, -1.0, 1.0)));
				}
			}
			matrices.push();
			matrices.translate(p.x - ex, p.y - ey, p.z - ez);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ryaw));
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rpitch));
			drawArray(buf, matrices, p, arrayRadius, age, visibility);
			ArrayAfterglow.remember(entity, i, p, ryaw, rpitch, arrayRadius, age, visibility, tickDelta);
			matrices.pop();
		}
		// 发射光柱：从当前法阵位置指向「发射瞬间定格的世界锁定点」——法阵随玩家移动，激光始终连法阵与固定落点（追踪锁定）
		if (firingIdx >= 0 && firingIdx <= 2) {
			Vec3d fireLock = entity.getFireLock();
			Vec3d fp = pos[firingIdx];
			Vec3d d = fireLock.subtract(fp);
			double len = d.length();
			if (len > 1.0e-4) {
				Vec3d dir = d.multiply(1.0 / len);
				float fyaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
				float fpitch = (float) Math.toDegrees(Math.asin(MathHelper.clamp(-dir.y, -1.0, 1.0)));
				matrices.push();
				matrices.translate(fp.x - ex, fp.y - ey, fp.z - ez);
				matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-fyaw));
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(fpitch));
				drawArray(buf, matrices, fp, arrayRadius, age, visibility);
				ArrayAfterglow.remember(entity, firingIdx, fp, -fyaw, fpitch, arrayRadius, age, visibility, tickDelta);
				matrices.pop();
				float radius = entity.enhBeamRadius() * (owner instanceof LivingEntity living && FormUtils.isForm(living, FormIdentifiers.AXOLOTL_ALING) ? 1.2f : 1);
				lightPath(entity, matrices, vcp, tickDelta, new Vec3d(ex,ey,ez), fp, fireLock, radius, -1);
			}
		}
	}

	/**
	 * 法阵核心发光粒子（END_ROD）：仅在非第一人称视角下生成。
	 * <p>第一人称下法阵紧贴相机，中央粒子会遮挡视线 → 不生成；
	 * 第三人称（含施法者本人按 F5 切换）→ 在法阵位置生成 END_ROD。
	 * 该粒子为纯客户端粒子，每个玩家各自按自己视角判定，互不影响。
	 */
	private void spawnArrayCoreParticles(LaserBeamEntity entity, Vec3d center, float age) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.isPaused()) return;

		int sample = MathHelper.floor(age * CORE_SAMPLES_PER_TICK);
		int previous = entity.clientChargeSample;
		if (sample <= previous) return;
		entity.clientChargeSample = sample;
		if (mc.options.getPerspective().isFirstPerson()) return;

		// Catch up across slow frames, but never replay an off-screen charge on return.
		int elapsed = sample - previous;
		int count = previous < 0 || elapsed > CORE_SAMPLES_PER_TICK * 2 ? 1 : elapsed;
		for (int i = 0; i < count; i++) {
			mc.world.addParticle(ParticleTypes.END_ROD, center.x, center.y, center.z,
					(mc.world.random.nextDouble() - 0.5) * 0.02,
					(mc.world.random.nextDouble() - 0.5) * 0.02,
					(mc.world.random.nextDouble() - 0.5) * 0.02);
		}
	}

	// ==================== 蓄力四线（XY 平面四角 → +Z）====================
	private static final int LINE_EXTEND_END = 50;
	private static final int LINE_ROTATE_END = 130;
	private static final float CORNER_START = 2.4f;
	private static final float CORNER_END = 0.55f;

	private void drawChargeLines(VertexConsumer buf, MatrixStack matrices, float time, float pt, float beamLen) {
		float length;
		float spacing;
		float rot;
		if (pt <= LINE_EXTEND_END) {
			float p = pt / LINE_EXTEND_END;
			length = (float) beamLen * p;
			spacing = CORNER_START;
			rot = 0f;
		} else if (pt <= LINE_ROTATE_END) {
			float p = (pt - LINE_EXTEND_END) / (LINE_ROTATE_END - LINE_EXTEND_END);
			length = (float) beamLen;
			spacing = CORNER_START + (CORNER_END - CORNER_START) * (p * p);   // 加速收拢
			float smooth = p * p * (3 - 2 * p);
			rot = smooth * (float) (Math.PI * 6.0);
		} else {
			length = (float) beamLen;
			spacing = CORNER_END;
			rot = (float) (Math.PI * 6.0);
		}
		float halfW = 0.05f;
		for (int i = 0; i < 4; i++) {
			float ang = rot + i * (float) (Math.PI / 2) + (float) (Math.PI / 4);
			float ox = (float) Math.cos(ang) * spacing;
			float oy = (float) Math.sin(ang) * spacing;
			if (length <= 0) continue;
			matrices.push();
			matrices.translate(ox, oy, 0);
			SpellBeam.laser(buf, matrices, halfW, length, time, 0xA9EEFF, false);
			matrices.pop();
		}
	}

	static void drawArray(VertexConsumer buf, MatrixStack matrices, Vec3d center, float radius, float age, float visibility) {
		SpellSprites.upright(buf, matrices, center, SpellSprites.TIDE, radius, age * .03f, visibility);
		SpellSprites.upright(buf, matrices, center, SpellSprites.STAR, radius, age * .024f, visibility);
	}

	private void lightPath(LaserBeamEntity entity, MatrixStack ms, VertexConsumerProvider vcp, float tickDelta, Vec3d base,
	                       Vec3d start, Vec3d end, float radius, float charge) {
		Bend bend = entity.bend();
		boolean spiral = !entity.isEnhanced() && charge < 0 && entity.clientParticleGate != entity.getPhaseTick();
		if (spiral) entity.clientParticleGate = entity.getPhaseTick();
		section(entity, ms, vcp, tickDelta, base, start, bend == null ? end : bend.center(), radius, charge, spiral);
		if (bend != null) {
			section(entity, ms, vcp, tickDelta, base, bend.center(), bend.end(), radius, charge, spiral);
			if (bend.straight() != null) {
				section(entity, ms, vcp, tickDelta, base, bend.center(), bend.straight(), radius, charge, false);
			}
		}
	}

	private void section(LaserBeamEntity entity, MatrixStack ms, VertexConsumerProvider vcp, float tickDelta, Vec3d base,
	                     Vec3d start, Vec3d end, float radius, float charge, boolean spiral) {
		Vec3d delta = end.subtract(start);
		float length = (float) delta.length();
		if (length < .0001f) return;
		ms.push();
		ms.translate(start.x-base.x, start.y-base.y, start.z-base.z);
		ms.multiply(RotationAxis.POSITIVE_Y.rotation((float)Math.atan2(delta.x,delta.z)));
		ms.multiply(RotationAxis.POSITIVE_X.rotation((float)Math.atan2(-delta.y,delta.horizontalLength())));
		if (charge >= 0) {
			drawChargeLines(SpellBeam.vertices(vcp), ms, entity.age + tickDelta, charge, length);
		} else {
			var mc = MinecraftClient.getInstance();
			boolean localBend = entity.bend() != null && mc.player != null && mc.getCameraEntity() == mc.player
					&& entity.getTrackedOwnerId() == mc.player.getId() && mc.options.getPerspective() == Perspective.FIRST_PERSON;
			SpellBeam.laser(SpellBeam.vertices(vcp), ms, radius, length, entity.age + tickDelta, 0x4CDBFF, localBend);
		}
		ms.pop();
		if (spiral) spawnBeamSpiralClient(start, delta.normalize(), radius, entity.getPhaseTick(), length);
	}

	@Override
	public Identifier getTexture(LaserBeamEntity entity) {
		return SpellSprites.CIRCLES;
	}

	// ===== 螺旋粒子配色（与服务端 WHITE/CYAN dust 常量逐项一致） =====
	private static final DustParticleEffect SPIRAL_WHITE =
			new DustParticleEffect(new Vector3f(0.92f, 0.98f, 1.0f), 1.2f);
	private static final DustParticleEffect SPIRAL_CYAN =
			new DustParticleEffect(new Vector3f(0.35f, 0.90f, 1.0f), 1.3f);

	/**
	 * 光柱两侧只保留稀疏螺旋粒子，避免挡住信标内芯的流动纹理。
	 * 门控：同实体 tick 只发一次（render 每帧调用不超频，频率=服务端每 tick 原频）。
	 * 触发段与光柱 mesh 完全一致（RELEASE 满半径 / FADE 缩小半径），时机天然对齐。
	 */
	private void spawnBeamSpiralClient(Vec3d start, Vec3d aim, double radius, int phaseTick, double beamLen) {
		ParticleManager pm = MinecraftClient.getInstance().particleManager;
		Vec3d right = aim.crossProduct(new Vec3d(0, 1, 0));
		if (right.lengthSquared() < 1.0e-6) right = new Vec3d(1, 0, 0);
		right = right.normalize();
		Vec3d up = right.crossProduct(aim).normalize();
		int steps = Math.max(1, (int) (beamLen / 2.4));
		double baseAng = phaseTick * 0.6;
		for (int s = 0; s <= steps; s++) {
			double dd = beamLen * s / steps;
			// 双螺旋（白 + 青，相位差 π）
			double ang1 = baseAng + dd * 0.9;
			double ang2 = ang1 + Math.PI;
			Vec3d axis = start.add(aim.multiply(dd));
			Vec3d o1 = right.multiply(Math.cos(ang1) * radius).add(up.multiply(Math.sin(ang1) * radius));
			Vec3d o2 = right.multiply(Math.cos(ang2) * radius).add(up.multiply(Math.sin(ang2) * radius));
			if (s % 2 == 0) {
				Vec3d p1 = axis.add(o1);
				pm.addParticle(SPIRAL_WHITE, p1.x, p1.y, p1.z, 0, 0, 0);
				Vec3d p2 = axis.add(o2);
				pm.addParticle(SPIRAL_CYAN, p2.x, p2.y, p2.z, 0, 0, 0);
			}
			// 沿轴线点缀少量闪烁粒子。
			if (s % 5 == 0) {
				pm.addParticle(ParticleTypes.END_ROD, axis.x, axis.y, axis.z, 0.05, 0.05, 0.05);
			}
		}
	}
}
