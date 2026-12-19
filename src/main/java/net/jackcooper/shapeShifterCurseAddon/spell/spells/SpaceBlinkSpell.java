package net.jackcooper.shapeShifterCurseAddon.spell.spells;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyEffects;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyTeleportGuard;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.network.DecorationParticles;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoLegacyCasting;
import net.jackcooper.shapeShifterCurseAddon.spell.Spell;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellRarity;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneCastContext;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneModifiers;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * 空间跳跃（空间系，绿色基底，jackcooper）：按住施法键在准星方向显示落点预览圈
 * （仿契灵平台传送交互 + 陨火按住瞄准管线），松开瞬移。
 *
 * <p>瞄地时取碰撞面的实际高度，其余方向优先找有地面的落点。
 * 空中可落在射程内的净空处，所有位置均使用施法者当前姿势的碰撞箱。</p>
 *
 * <p>数值外置 {@code data/ssc_addon/ssca_spells/space_blink.json}：
 * 基准距离 8 格（每级 +25%）/ cd 16s（L5 8s，每级 -2s）/ 耗蓝 30（每级 +25%）；
 * 吃空间法阵距离加成。</p>
 */
public class SpaceBlinkSpell extends Spell {

	/** 基础瞬移距离（格）默认，实际 = 基础 × speed_multiplier(level) × 空间法阵距离加成；运行时从 balance 快照读取。 */
	private static final double BASE_RANGE = 8.0;

	// 阶段 5：运行时快照读取（spells.space_blink；快照未初始化回退默认常量）。
	// 瞄准距离被客户端按住预览（getAimMaxRange 落点圈）与服务端结算共用 → 双端一致：
	// 客户端读客户端镜像快照，服务端读权威快照（同 TidalOrbEntity.tetherSoftRadius 模式）。
	private static final BalanceReader BAL = new BalanceReader("spells.space_blink");

	/** 基础瞬移距离（双端一致）：客户端读客户端镜像，服务端读权威快照。 */
	private static double baseRange() {
		return BAL.d("base_range", BASE_RANGE);
	}

	public SpaceBlinkSpell() {
		super(new Identifier("ssc_addon", "space_blink"), SpellRarity.GREEN);
	}

	/** 当前有效瞬移距离（客户端预览/服务端结算共用）。 */
	public double getBlinkRange(int level) {
        return RuneCastContext.current().scale(baseRange() * getSpeedMultiplier(level),RuneModifiers.Stat.DISTANCE)
                * RuneCastContext.formationRange();
	}

	/** 按住瞄准型：最大施法距离（客户端按住显示落点预览，松开施放）。 */
	@Override
	public double getAimMaxRange() {
		return getAimMaxRange(1);
	}

	@Override
	public double getAimMaxRange(int level) {
		return getBlinkRange(level);
	}

	/** 预览圈半径：小圈标记落点（0.5 格落地标记，同契灵平台传送视觉语言）。 */
	@Override
	public double getAimRadius(int level) {
		return 0.5;
	}

	@Override
	public boolean canCast(ServerPlayerEntity caster) {
		return !AnomalyEffects.teleportBlocked(caster);
	}

	@Override
	public Text getCastFailureMessage(ServerPlayerEntity caster) {
		return AnomalyEffects.teleportBlocked(caster) ? Text.translatable("message.ssc_addon.anomaly.teleport_blocked")
				: super.getCastFailureMessage(caster);
	}
    @Override public boolean canContinueCasting(ServerPlayerEntity caster, ItemStack scroll) {
        return canCast(caster);
    }

	@Override
	public void cast(ServerPlayerEntity caster, float power, boolean solo) {
		cast(caster, power, solo, 1);
	}

	@Override
	public void cast(ServerPlayerEntity caster, float power, boolean solo, int level) {
		if (AnomalyTeleportGuard.reject(caster)) {
            NeoLegacyCasting.miss(); return;
        }
		if (!(caster.getWorld() instanceof ServerWorld serverWorld)) {
			return;
		}
		Vec3d dest = getCastTarget(caster, level);
		if (dest == null || !canLand(caster, dest)) {
			caster.sendMessage(getCastFailureMessage(caster), true);
			NeoLegacyCasting.miss();
			return;
		}
		// 起点消散演出
		DecorationParticles.spawn(serverWorld, caster, ParticleTypes.PORTAL,
				caster.getX(), caster.getBodyY(0.5), caster.getZ(), 20, 0.3, 0.5, 0.3, 0.1);
		caster.teleport(dest.x, dest.y, dest.z);
		// 终点汇聚演出
		DecorationParticles.spawn(serverWorld, caster, ParticleTypes.END_ROD,
				dest.x, dest.y + 1.0, dest.z, 16, 0.3, 0.5, 0.3, 0.05);
		AddonSoundRange.play(serverWorld, null, dest.x, dest.y, dest.z,
				SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.4f);
	}

	@Override
	public Vec3d getAimPoint(PlayerEntity caster, int level) {
		Vec3d start = caster.getPos();
		Vec3d eye = caster.getEyePos();
		Vec3d dir = caster.getRotationVec(1.0F).normalize();
		double range = getBlinkRange(level);
		Vec3d offset = dir.multiply(range);
		Vec3d end = eye.add(offset);
		BlockHitResult hit = raycast(caster, eye, end);

		if (dir.y < 0) {
			// 微俯时准星可能看过射程，脚部射线却已入土。用射程末端眼位与脚位之间的实际地面接住落点。
			BlockHitResult ground = hit.getType() == HitResult.Type.MISS
					? raycast(caster, end, start.add(offset)) : hit;
			if (ground.getType() == HitResult.Type.BLOCK && ground.getSide() == Direction.UP) {
				Vec3d surface = ground.getPos();
				if (start.squaredDistanceTo(surface) <= 1.0E-8) return null;
				if (start.squaredDistanceTo(surface) <= range * range && canLand(caster, surface)) return surface;
			}
		}

		// 从远及近，只保留第一个空中备选点，沿途若能落地则优先落地。
		Vec3d air = null;
		for (double d = range; d >= 1.0; d -= 0.5) {
			Vec3d p = start.add(dir.multiply(d));
			if (canLand(caster, p)) {
				if (!caster.getWorld().getBlockState(BlockPos.ofFloored(p).down()).isAir()) return p;
				if (air == null) air = p;
			}
		}
		if (hit.getType() == HitResult.Type.BLOCK) {
			BlockPos block = hit.getBlockPos();
			double top = caster.getWorld().getBlockState(block).getCollisionShape(caster.getWorld(), block, ShapeContext.of(caster))
					.getEndingCoord(Direction.Axis.Y, 0.5, 0.5);
			if (Double.isFinite(top)) {
				Vec3d surface = Vec3d.ofBottomCenter(block).add(0, top, 0);
				if (start.squaredDistanceTo(surface) <= range * range && canLand(caster, surface)) return surface;
			}
		}
		return air;
	}

	private static BlockHitResult raycast(PlayerEntity caster, Vec3d from, Vec3d to) {
		return caster.getWorld().raycast(new RaycastContext(from, to,
				RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, caster));
	}

	private static boolean canLand(PlayerEntity caster, Vec3d feet) {
		Vec3d offset = feet.subtract(caster.getPos());
		return offset.lengthSquared() > 1.0E-8
				&& !Banishment.blocksTeleport(caster, caster.getWorld(), feet)
				&& caster.getWorld().isSpaceEmpty(caster, caster.getBoundingBox().offset(offset))
				&& !DomainManager.blocksAimBoundary(caster.getWorld(), caster.getPos(), feet);
	}
}
