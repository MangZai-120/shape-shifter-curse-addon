package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.util.Knockback;
import net.jackcooper.shapeShifterCurseAddon.util.SscIgnitedEntityAccessor;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.minecraft.entity.Entity;
import net.minecraft.entity.FlyingItemEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.network.visual.ParametricVisuals;
import net.jackcooper.shapeShifterCurseAddon.util.ParticleUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillAim;

import java.util.List;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.spell.FormCastingStyle;
import net.jackcooper.shapeShifterCurseAddon.spell.FormSpellStyle;
import net.jackcooper.shapeShifterCurseAddon.spell.FormationElement;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellHitHelper;
import net.jackcooper.shapeShifterCurseAddon.spell.SpiderSpellLink;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;

/**
 * 月尘魔法·陨火实体（jackcooper）。两阶段：
 * <ol>
	 *   <li><b>落点标记阶段</b>（前 {@link #DELAY_TICKS} tick）：悬停在目标落点上空，服务端同步
	 *       预警参数，客户端按同一时间线生成火焰/烟圈粒子，提示落点范围；</li>
 *   <li><b>落下阶段</b>：从落点上空 20 格急速坠落到落点，撞击后 AOE 结算
 *       （伤害 + 点燃 3s + 击退，白名单保护、不含施法者），火光/爆炸音效/粒子，随即消失。</li>
 * </ol>
 * 伤害与半径由施法逻辑写入。可命中判定：标记阶段与下落中的实体本身不可被攻击（canHit 恒 false）。
 */
public class SpellMeteorEntity extends ProjectileEntity implements FlyingItemEntity {

	/** 落点预警延迟（tick）。10t = 0.5 秒。 */
	private static final int DELAY_TICKS = 10;
	/** 下落起始高度（落点上空）。 */
	private static final double FALL_HEIGHT = 20.0;
	/** 下落速度（格/tick）。 */
	private static final double FALL_SPEED = 2.5;

	// 阶段 5：服务端权威快照读取（快照未初始化回退默认常量）
	private static final BalanceReader BAL = new BalanceReader("spells.meteor_entity");

	/** 魔法等级（1-5），DataTracker 同步。 */
	private static final TrackedData<Integer> LEVEL =
			DataTracker.registerData(SpellMeteorEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> RESUME_TICKS =
			DataTracker.registerData(SpellMeteorEntity.class, TrackedDataHandlerRegistry.INTEGER);

	private int ticksAlive = 0;
	private float damage = 8.0f;
	/** AOE 半径（格）。 */
	private double radius = 3.0;
	private boolean falling = false;
	private boolean legacyFallingResume;
	private double[] warningVisualParams;
    private int runeFireTicks=60;
    public void setFireTicks(int ticks){runeFireTicks=Math.max(0,ticks);}

	/** 命中发放的经验赏金（×10 整数；exp_mode 1/2 挂起部分由施法时装入，NBT 持久化跨 tick）。 */
	private int expBountyTen = 0;

	public void setExpBountyTen(int expTen) {
		this.expBountyTen = Math.max(0, expTen);
	}

	/** 本次施法实际耗蓝（命中返还类流派用；与经验赏金同模式跨 tick 存 NBT）。 */
	private UUID refundCastId;

	public void setRefundCastId(UUID castId) {
		this.refundCastId = castId;
	}

	public SpellMeteorEntity(EntityType<? extends SpellMeteorEntity> entityType, World world) {
		super(entityType, world);
	}

	public SpellMeteorEntity(World world, LivingEntity owner) {
		super(SscAddon.SPELL_METEOR_ENTITY, world);
		this.setOwner(owner);
	}

	@Override
	protected void initDataTracker() {
		// 不调 super（同冰锥写法：dataTracker 由 Entity 构造器初始化）
		this.dataTracker.startTracking(LEVEL, 1);
		this.dataTracker.startTracking(RESUME_TICKS, 0);
	}

	/** 设置陨火 AOE 伤害。 */
	public void setDamage(float damage) {
		this.damage = damage;
	}

	/** 设置 AOE 半径（格）。 */
	public void setRadius(double radius) {
		this.radius = radius;
	}

	/** 魔法等级（1-5）。 */
	public int getSpellLevel() {
		return this.dataTracker.get(LEVEL);
	}

	/** 设置魔法等级（DataTracker 自动同步客户端）。 */
	public void setLevel(int level) {
		this.dataTracker.set(LEVEL, Math.max(1, Math.min(5, level)));
	}

	/** 初始化落点：悬停位置 = 落点上空 FALL_HEIGHT（施法时调用）。 */
	public void setImpactTarget(double x, double y, double z) {
		this.setPosition(x, y + BAL.d("fall_height", FALL_HEIGHT), z);
	}

	/** Displacement on the next simulation tick, including guidance and the last partial step. */
	public Vec3d nextFlightStep() {
		if (!falling || legacyFallingResume) return Vec3d.ZERO;
		var homing = (FormSpellStyle.HomingProjectile)this;
		return fallStep(ticksAlive + 1, homing, homing.ssca$isHoming(), homing.ssca$flightSpeedMultiplier());
	}

	private Vec3d fallStep(int tick, FormSpellStyle.HomingProjectile homing,
	                       boolean guided, double factor) {
		double speed = BAL.d("fall_speed", FALL_SPEED) * factor;
		if (!guided && factor != 1) {
			int elapsed = Math.max(0, tick - BAL.i("delay_ticks", DELAY_TICKS) - 1);
			speed = Math.min(speed, Math.max(0, BAL.d("fall_height", FALL_HEIGHT) - elapsed * speed));
		}
		return homing.ssca$guidedVelocity(new Vec3d(0, -speed, 0));
	}

	@Override
	public void tick() {
		super.tick();
        if(this.isRemoved())return;
		if (getWorld().isClient && ticksAlive == 0) {
			ticksAlive = dataTracker.get(RESUME_TICKS);
			falling = ticksAlive >= BAL.i("delay_ticks", DELAY_TICKS);
		}
		// Old saves lack the remaining fall time. Resolve at the saved position rather than
		// replaying a complete descent through the original impact point.
		if (legacyFallingResume && getWorld() instanceof ServerWorld serverWorld) {
			legacyFallingResume = false;
			explode(serverWorld);
			return;
		}
		ticksAlive++;

		if (!falling) {
			// 阶段 5：同函数多次读取局部变量化
			double fallHeight = BAL.d("fall_height", FALL_HEIGHT);
			// The fixed impact warning uses one shared timeline instead of one packet per ring point.
			if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld serverWorld) {
				int visualAgeOffset = this.age - ticksAlive;
				if (warningVisualParams == null || warningVisualParams[0] != radius || warningVisualParams[1] != visualAgeOffset)
					warningVisualParams = new double[]{radius, visualAgeOffset};
				ParametricVisuals.touch(this, this.getUuid(), ParametricVisuals.Kind.METEOR_WARNING,
						null, this.getPos().add(0, -fallHeight, 0), false,
						serverWorld.getTime() - ticksAlive, BAL.i("delay_ticks", DELAY_TICKS),
						Math.hypot(radius, 0.5), warningVisualParams);
			}
			// 延迟期满：切入下落阶段（双端都切，客户端实体也要开始下落动画）
			if (ticksAlive >= BAL.i("delay_ticks", DELAY_TICKS)) {
				falling = true;
				if (!this.getWorld().isClient) {
					AddonSoundRange.play(this.getWorld(), null, this.getX(), this.getY(), this.getZ(),
							SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 1.0f, 0.6f);
				}
			}
			return;
		}

		// 下落阶段：双端同步下坠（客户端按速度插值即可看到火球砸下）
        var homing=(FormSpellStyle.HomingProjectile)this;
        boolean guided=homing.ssca$isHoming();
        double speedFactor=homing.ssca$flightSpeedMultiplier();
        Vec3d velocity = fallStep(ticksAlive, homing, guided, speedFactor);
        boolean weaving=((SpiderSpellLink.WebProjectile)this).ssca$weave().enabled();
        if (getWorld() instanceof ServerWorld impactWorld) {
            Vec3d start = getPos();
            Vec3d end = start.add(velocity);
            boolean checksTerrain = guided || weaving;
            var wall = checksTerrain ? impactWorld.raycast(new RaycastContext(start, end,
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this)) : null;
            Vec3d clipped = wall != null && wall.getType() == HitResult.Type.BLOCK ? wall.getPos() : end;
            // 先由地形截短扫掠段。目标脚点可能在段外，不能用它判断是否已经撞到实体。
            var hit = checksTerrain ? ProjectileUtil.getEntityCollision(impactWorld, this, start, clipped,
                    getBoundingBox().stretch(velocity).expand(1), e -> e != getOwner() && e instanceof LivingEntity && e.isAlive()) : null;
            Vec3d contact = hit == null ? clipped : SkillAim.projectileContact(start, clipped, hit);
            if (FrostWallPillarEntity.intercept(this, contact, damage)) {
                explode(impactWorld);
                return;
            }
            if (hit != null) {
                // 直击仍以目标位置结算伤害衰减和击退。
                setPosition(hit.getPos());
                explode(impactWorld, (LivingEntity) hit.getEntity(), null);
                return;
            }
            if(wall != null && wall.getType()==HitResult.Type.BLOCK){
                this.setPosition(wall.getPos());explode(impactWorld,null,wall);return;
            }
        }
		this.setPosition(this.getPos().add(velocity));
		if (this.getWorld() instanceof ServerWorld serverWorld) {
			ParametricVisuals.stop(this.getUuid(), ParametricVisuals.Kind.METEOR_WARNING);
			ParticleUtils.spawnParticles(serverWorld, ParticleTypes.FLAME,
					this.getX(), this.getY(), this.getZ(), 4, 0.2, 0.2, 0.2, 0.02);
		}

		// 服务端：下落阶段每 tick 降 FALL_SPEED，累计 ceil(FALL_HEIGHT / FALL_SPEED) tick 后到达落点，引爆
		if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld impactWorld) {
			// 阶段 5：同函数多次读取局部变量化（与标记阶段、下落速度保持同一 tick 快照一致性）
			double fallHeight2 = BAL.d("fall_height", FALL_HEIGHT);
			double fallSpeed2 = BAL.d("fall_speed", FALL_SPEED)*speedFactor;
			int delayTicks2 = BAL.i("delay_ticks", DELAY_TICKS);
			if (!guided&&ticksAlive >= delayTicks2 + Math.ceil(fallHeight2 / fallSpeed2)) {
                // 20/2.5等整除落点恰好落在方块上表面，射线终点可能不进入方块；只探测脚下薄层。
                var floor=weaving?impactWorld.raycast(new RaycastContext(
                        this.getPos().add(0,.01,0),this.getPos().add(0,-.05,0),
                        RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,this)):null;
                explode(impactWorld,null,floor!=null&&floor.getType()==HitResult.Type.BLOCK?floor:null);
			}
            if(guided&&ticksAlive>160)this.discard();
		}
	}

	/** 引爆：AOE 伤害 + 点燃 3s + 击退，白名单保护、不含施法者；火光爆炸演出后自毁。 */
	private void explode(ServerWorld serverWorld) {
        explode(serverWorld,null,null);
    }
    private void explode(ServerWorld serverWorld,LivingEntity direct,BlockHitResult ground) {
        if (getOwner() instanceof LivingEntity sender && damage>0) GrudgeVines.area(sender,getPos(),radius);
        var weave=((SpiderSpellLink.WebProjectile)this).ssca$weave();
        if(direct!=null)weave.direct();
		double ix = this.getX();
		double iy = this.getY();
		double iz = this.getZ();
		boolean hitAnyTarget = false;
		LivingEntity lastHitTarget = null;   // 最后一个实际受伤目标（燎原燃烧返还判定用）
		LivingEntity killedTarget = null;    // 本次爆炸击杀的目标（优先传给命中钩子，击杀返 50% 判定用）
		boolean hitBurningTarget = false;
		List<LivingEntity> targets = serverWorld.getEntitiesByClass(LivingEntity.class,
				this.getBoundingBox().expand(radius), e -> e != this.getOwner() && e.isAlive());
		for (LivingEntity target : targets) {
			double dist = target.distanceTo(this);
			if (dist > radius) {
				continue;
			}
			// 距离衰减：中心满伤 → 边缘 40%
			float dmg = damage * (float) (1.0 - 0.6 * (dist / radius));
			if (dmg <= 0) {
				continue;
			}
			// 公共命中结算（白名单豁免 → 法术伤害 → 经验补发；流派钩子为聚合语义，循环外调）：见 SpellHitHelper
			var hit = SpellHitHelper.hitFire(
					this, target, dmg, hitAnyTarget ? 0 : expBountyTen);
			if (hit != SpellHitHelper.HitResult.HIT) {
				continue;
			}
			hitBurningTarget |= target.getFireTicks() > 0;
            if(target==direct)SpiderSpellLink.directHit(this,target);
			hitAnyTarget = true;
			lastHitTarget = target;
			// 击杀判定快照（damage 后立即查——修复：原先传给钩子的目标先 filter(isAlive) 导致击杀分支永不可达）
			if (!target.isAlive() || target.getHealth() <= 0f) {
				killedTarget = target;
			}
			// 点燃 3s + 轻微击退（离开爆心方向）
			SscIgnitedEntityAccessor.setSpellFire(target, runeFireTicks, getOwner());
			Vec3d knock = new Vec3d(target.getX() - ix, 0.1, target.getZ() - iz).normalize().multiply(0.6);
			Knockback.add(target, knock.x, knock.y, knock.z);
		}
		// 流派命中钩子（2026-09-17）：燎原按本次耗蓝返还（含击杀判定）；固定值类不依赖耗蓝。
		// 钩子目标优先取被击杀者（击杀返 50% 分支），无击杀取最后受伤目标（燃烧 20% 分支）
		if (hitAnyTarget && this.getOwner() instanceof ServerPlayerEntity styleOwner) {
			LivingEntity hookTarget = killedTarget != null ? killedTarget : lastHitTarget;
			FormCastingStyle.onSpellHit(
					styleOwner, hookTarget,
					FormationElement.FIRE, refundCastId, hitBurningTarget);
		}
		// 演出：爆炸粒子 + 火光 + 双层音效
		serverWorld.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, ix, iy + 0.5, iz, 1, 0, 0, 0, 0);
		serverWorld.spawnParticles(ParticleTypes.FLAME, ix, iy + 0.5, iz, 40, (double) (radius * 0.6), 0.4, (double) (radius * 0.6), 0.15);
		serverWorld.spawnParticles(ParticleTypes.LARGE_SMOKE, ix, iy + 0.5, iz, 20, (double) (radius * 0.5), 0.3, (double) (radius * 0.5), 0.1);
		AddonSoundRange.play(this.getWorld(), null, ix, iy, iz,
				SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 1.2f, 1.1f);
		AddonSoundRange.play(this.getWorld(), null, ix, iy, iz,
				SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 1.0f, 0.5f);
        if(ground!=null&&this.getOwner() instanceof ServerPlayerEntity caster&&caster.getWorld()==serverWorld)weave.ground(caster,ground);
		this.discard();
	}

	@Override
	protected boolean canHit(Entity entity) {
		return false; // 纯区域魔法载体：不可被攻击命中
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
        runeFireTicks=nbt.contains("RuneFireTicks")?Math.max(0,nbt.getInt("RuneFireTicks")):60;
		if (nbt.contains("Damage")) {
			this.damage = nbt.getFloat("Damage");
		}
		if (nbt.contains("Radius")) {
			this.radius = nbt.getDouble("Radius");
		}
		if (nbt.contains("SpellLevel")) {
			setLevel(nbt.getInt("SpellLevel"));
		}
		if (nbt.contains("Falling")) {
			this.falling = nbt.getBoolean("Falling");
		}
		legacyFallingResume = this.falling && !nbt.contains("TicksAlive");
		this.ticksAlive = Math.max(0, nbt.contains("TicksAlive") ? nbt.getInt("TicksAlive")
				: this.falling ? BAL.i("delay_ticks", DELAY_TICKS) : 0);
		this.dataTracker.set(RESUME_TICKS, ticksAlive);
		if (nbt.contains("ExpBountyTen")) {
			this.expBountyTen = Math.max(0, nbt.getInt("ExpBountyTen"));
		}
		refundCastId = nbt.containsUuid("RefundCastId") ? nbt.getUuid("RefundCastId") : null;
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
        nbt.putInt("RuneFireTicks",runeFireTicks);
		nbt.putFloat("Damage", this.damage);
		nbt.putDouble("Radius", this.radius);
		nbt.putInt("SpellLevel", getSpellLevel());
		nbt.putBoolean("Falling", this.falling);
		nbt.putInt("TicksAlive", this.ticksAlive);
		nbt.putInt("ExpBountyTen", this.expBountyTen);
		if (refundCastId != null) nbt.putUuid("RefundCastId", refundCastId);
	}

	@Override
	public ItemStack getStack() {
		// 渲染用：小规模火焰弹物品（FlyingItemEntityRenderer 精灵，客户端不必知道真实伤害）
		return new ItemStack(Items.FIRE_CHARGE);
		// 陨火本体主要靠粒子拖尾 + 火焰弹精灵组合表现
	}
}
