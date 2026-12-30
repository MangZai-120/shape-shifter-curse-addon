package net.jackcooper.shapeShifterCurseAddon.mixin.entity;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.FruitGarden;
import net.jackcooper.shapeShifterCurseAddon.ability.BatSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.NetherSever;
import net.jackcooper.shapeShifterCurseAddon.ability.SoulFall;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import net.jackcooper.shapeShifterCurseAddon.ability.NovaRescue;
import net.jackcooper.shapeShifterCurseAddon.ability.NovaHunt;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisFamily;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaBackstab;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.BanishmentInteractions;

import net.jackcooper.shapeShifterCurseAddon.effect.SpellPoison;
import net.jackcooper.shapeShifterCurseAddon.spell.spells.TaotieSovereignSpell;

import io.github.apace100.apoli.component.PowerHolderComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityGroup;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.jackcooper.shapeShifterCurseAddon.ability.GoldenSandstormRegen;
import net.jackcooper.shapeShifterCurseAddon.ability.AllaySPRangedHitPassive;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaMarkManager;
import net.jackcooper.shapeShifterCurseAddon.ability.BatDesmodusBloodThirst;
import net.jackcooper.shapeShifterCurseAddon.ability.InfectionSporeManager;
import net.jackcooper.shapeShifterCurseAddon.effect.BatPoisonEffect;
import net.jackcooper.shapeShifterCurseAddon.ability.NineLivesManager;
import net.jackcooper.shapeShifterCurseAddon.ability.SnowFoxSpTeleportAttack;
import net.jackcooper.shapeShifterCurseAddon.ability.SnowFoxSpMeleeAbility;
import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowRangedSkills;
import net.jackcooper.shapeShifterCurseAddon.ability.VortexChargeManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WindSpiritClawManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NpcCombatEnhancements;
import net.jackcooper.shapeShifterCurseAddon.ability.NpcCombatState;
import net.jackcooper.shapeShifterCurseAddon.ability.NpcCombatStateAccess;
import net.jackcooper.shapeShifterCurseAddon.item.BindingAnkletItem;
import net.jackcooper.shapeShifterCurseAddon.ability.SpiderMoonWeaverSwingManager;
import net.jackcooper.shapeShifterCurseAddon.event.LoginHealthRestoreHandler;
import net.jackcooper.shapeShifterCurseAddon.ability.DreamSpirit;
import net.jackcooper.shapeShifterCurseAddon.event.LoginResourceRestoreHandler;
import net.jackcooper.shapeShifterCurseAddon.effect.SheepFormRestoreHandler;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.jackcooper.shapeShifterCurseAddon.effect.FrostFreezeEffect;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.power.EffectEfficiencyReductionPower;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.jackcooper.shapeShifterCurseAddon.util.UndeadNeutralState;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.jackcooper.shapeShifterCurseAddon.evolution.FamiliarFoxTree;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.ability.AnubisWolfSpSoulEnergy;
import net.jackcooper.shapeShifterCurseAddon.ability.BeepSheepFormManager;
import net.jackcooper.shapeShifterCurseAddon.ability.FrostArmorManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareDreamManager;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareFearManager;
import net.jackcooper.shapeShifterCurseAddon.ability.WitherFrenzyManager;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyEffects;
import net.jackcooper.shapeShifterCurseAddon.anomaly.FrozenControl;
import net.jackcooper.shapeShifterCurseAddon.compat.FamiliarFoxSpPerks;
import net.jackcooper.shapeShifterCurseAddon.effect.CurseMarkEffect;
import net.jackcooper.shapeShifterCurseAddon.enchantment.RegAddonEnchantments;
import net.jackcooper.shapeShifterCurseAddon.enchantment.SpellResistanceEnchantment;
import net.jackcooper.shapeShifterCurseAddon.item.PortableMoisturizerItem;
import net.jackcooper.shapeShifterCurseAddon.power.ParasiticFruitSeedPower;
import net.jackcooper.shapeShifterCurseAddon.spell.CalamityPact;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.FrostArmorState;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellChannelManager;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellDamageSource;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellHitHelper;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;
import net.onixary.shapeShifterCurseFabric.minion.mobs.AnubisWolfMinionEntity;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntity.class)
public abstract class SscAddonLivingEntityMixin implements NpcCombatStateAccess, SheepFormRestoreHandler.MobSnapshotAccess, BatPoisonEffect.OwnerAccess, SpellHitHelper.BonusTarget {
	@Shadow protected float lastDamageTaken;
	@Unique private DamageSource ssca$sunsetBonus;

	@Unique
	private UUID ssca$batPoisonOwner;

	@Override
	public UUID ssca$getBatPoisonOwner() { return ssca$batPoisonOwner; }

	@Override
	public void ssca$setBatPoisonOwner(UUID owner) { ssca$batPoisonOwner = owner; }

	@Unique
	private SheepFormRestoreHandler.MobSnapshot ssca$pendingSheepSnapshot;

	@Override
	public void ssca$resumeSheepSnapshot() {
		if (ssca$pendingSheepSnapshot != null) {
			SheepFormRestoreHandler.resumeMobSnapshot((LivingEntity)(Object)this, ssca$pendingSheepSnapshot);
			ssca$pendingSheepSnapshot = null;
		}
	}

	@Override
	public void ssca$suspendSheepSnapshot() {
		if (ssca$pendingSheepSnapshot == null && !((Object)this instanceof PlayerEntity))
			ssca$pendingSheepSnapshot = SheepFormRestoreHandler.suspendMobSnapshot((LivingEntity)(Object)this);
	}
	@Unique
	private NpcCombatState ssca$npcCombatState;

	@Override
	public NpcCombatState ssca$getNpcCombatState() {
		if (ssca$npcCombatState == null) ssca$npcCombatState = new NpcCombatState();
		return ssca$npcCombatState;
	}

	@Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
	private void ssca$saveNpcCombat(NbtCompound nbt, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (ssca$batPoisonOwner != null && self.hasStatusEffect(SscAddon.BAT_POISON)) nbt.putUuid("SSCA.BatPoisonOwner", ssca$batPoisonOwner);
		if (!(self instanceof PlayerEntity) && ssca$npcCombatState != null) {
			NbtCompound state = ssca$npcCombatState.write(self.getWorld().getTime());
			if (!state.getCompound("Fallen").isEmpty() || !state.getCompound("WildCat").isEmpty()) nbt.put("SSCA.NpcCombat", state);
			else nbt.remove("SSCA.NpcCombat");
		}
	}

	@Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
	private void ssca$loadNpcCombat(NbtCompound nbt, CallbackInfo ci) {
		ssca$batPoisonOwner = nbt.containsUuid("SSCA.BatPoisonOwner") && ((LivingEntity)(Object)this).hasStatusEffect(SscAddon.BAT_POISON)
				? nbt.getUuid("SSCA.BatPoisonOwner") : null;
		if (nbt.contains("SSCA.NpcCombat", NbtElement.COMPOUND_TYPE)) ssca$getNpcCombatState().read(nbt.getCompound("SSCA.NpcCombat"));
		else ssca$npcCombatState = null;
	}

	@ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float ssca$npcCombatDamage(float amount, DamageSource source) {
		LivingEntity target = (LivingEntity) (Object) this;
		amount = TaotieSovereignSpell.modifyFireDamage(target, source, amount);
		return AnomalyEffects.modifyDamage(target, source,
				NpcCombatEnhancements.modifyDamage(target, source, amount));
	}

	@Inject(method = "onStatusEffectRemoved", at = @At("TAIL"))
	private void ssca$clearNpcCombatEffect(StatusEffectInstance effect, CallbackInfo ci) {
		if (effect.getEffectType() == SscAddon.BAT_POISON) ssca$batPoisonOwner = null;
		// 实际到期/清除才结算霜甲；效果刷新走 onStatusEffectUpgraded，不能在效果 onRemoved 中结算。
		if (effect.getEffectType() == SscAddon.FROST_ARMOR) {
			FrostArmorState.removeFrom((LivingEntity) (Object) this);
		}
		if (ssca$npcCombatState == null) return;
		if (effect.getEffectType() == StatusEffects.GLOWING) ssca$npcCombatState.clearFallen();
		if (effect.getEffectType() == SscAddon.STUN) ssca$npcCombatState.clearWildCat();
	}

	@ModifyVariable(method = "addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)Z", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private StatusEffectInstance ssca$npcFruitDebuff(StatusEffectInstance effect, StatusEffectInstance original, Entity source) {
		return NpcCombatEnhancements.enhanceFruitDebuff((LivingEntity) (Object) this, effect, source);
	}
	// ==== 平衡快照读取器：本 mixin 函数内字面量改运行时快照读取（注入点均在服务端 damage/heal 路径，安全）====
	@Unique
	private static final BalanceReader BAL_MOON_TETHER = new BalanceReader("abilities.moon_tether");
	@Unique
	private static final BalanceReader BAL_BAT_BLOOD_THIRST = new BalanceReader("abilities.bat_blood_thirst");
	@Unique
	private static final BalanceReader BAL_MANCIANIMA_EXTRA = new BalanceReader("abilities.mancianima_extra");
	@Unique
	private static final BalanceReader BAL_EFFECT_REDUCTION = new BalanceReader("abilities.effect_reduction");
	@Unique
	private static final BalanceReader BAL_PARASITIC_FRUIT = new BalanceReader("abilities.parasitic_fruit");
	@Unique
	private static final BalanceReader BAL_FROST_FREEZE = new BalanceReader("abilities.frost_freeze");
	@Unique
	private static final BalanceReader BAL_NINE_LIVES_EXTRA = new BalanceReader("abilities.nine_lives_extra");
	@Unique
	private static final BalanceReader BAL_ANUBIS_WITHER_EXTRA = new BalanceReader("abilities.anubis_wither_extra");
	@Unique
	private static final BalanceReader BAL_ALLAY_SP_EXTRA = new BalanceReader("abilities.allay_sp_extra");
	@Unique
	private static final BalanceReader BAL_NIGHTMARE_FEAR_EXTRA = new BalanceReader("abilities.nightmare_fear_extra");
	@Unique
	private static final BalanceReader BAL_UPGRADE_FOX_NODES = new BalanceReader("abilities.upgrade_fox_nodes");

	/** 月织蛛拴友军分担伤害致拴主牺牲时的伤害源（死亡消息 death.attack.tether_sacrifice）。 */
	@Unique
	private static final RegistryKey<DamageType> ssca$TETHER_SACRIFICE_KEY =
			RegistryKey.of(RegistryKeys.DAMAGE_TYPE, new Identifier("ssc_addon", "tether_sacrifice"));

	/**
	 * 定身(STUN)的核心拦截：让 isImmobile() 在 STUN 期间返回 true。
	 * <p>原版 {@code LivingEntity.tickMovement} 在跑 AI 前判 {@code if (isImmobile()) { 清零跳跃/移动输入 }
	 * else if (canMoveVoluntarily()) { tickNewAi(); }}——STUN 走前一分支即<b>整体跳过 tickNewAi</b>，
	 * 而 tickNewAi 含 goalSelector / targetSelector / navigation / moveControl / lookControl / jumpControl / mobTick，
	 * 是怪物 AI 的全部。原 MobEntityMixin 只 cancel 了其中的 mobTick（子类特定逻辑），拦不住 goalSelector，
	 * 故此前怪物中 STUN 仍会寻路攻击。改 isImmobile 单点拦截、最小侵入、服务端权威多人一致。
	 * <p>物理不受影响：重力 / 击退 / 流体由 tickMovement 后续代码处理，STUN 怪仍会下坠/被击退，只是 AI 停。
	 * <p><b>施法特殊档不挂此处</b>（2026-09-18 定稿）：特殊档用「0% 移速属性 + jump HEAD 拦截 +
	 * 客户端 NovaSprintLockMixin 清跳跃/疾跑输入」实现完全禁移动/禁跳，相机/转身从不受限；
	 * 不走 isImmobile（该分支语义含 AI 停机，与玩家施法无关且会清 travel 输入）。
	 */
	@Inject(method = "isImmobile", at = @At("RETURN"), cancellable = true)
	private void ssca$stunImmobile(CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && (((LivingEntity) (Object) this).hasStatusEffect(SscAddon.STUN)
				|| FrozenControl.blocked((LivingEntity)(Object)this))) {
			cir.setReturnValue(true);
		}
		// 变羊（羊了个羊）：mob 不再走 isImmobile 冻结（2026-09-29 用户定稿改为「羊 AI」——
		// 变羊期间 AI 暂时变成羊：清仇恨 + 受惊远离施法者，见 SheepFormAiController；
		// 变羊玩家仍可移动；交互和攻击分别由 SheepFormGuard 与 StunnedInputMixin 拦截。
	}

	// 跳蛛「跳杀」腾空期免疫（纯否决）已迁至 SscaDamageVetoHandler（ServerLivingEntityEvents.ALLOW_DAMAGE）。

	// ============== 跳蛛 - 毒免疫（自控，吃流食囊例外） ==============
	/** 跳蛛正在吃流食囊的放行标记：吃茧期间放行 minecraft:poison（其余时刻免疫）。服务端单线程 eatFood 期间生效。 */
	@Unique
	private static final ThreadLocal<Boolean> ssca$salticidaeCocoonBypass = ThreadLocal.withInitial(() -> Boolean.FALSE);
	@Unique
	private static final Identifier ssca$SPIDER_FLUID_COCOON = new Identifier("shape-shifter-curse", "spider_fluid_cocoon");

	/**
	 * 跳蛛毒免疫（附属自控，替代原版 apoli effect_immunity）：跳蛛保留对毒素的免疫，
	 * <b>唯独吃流食囊时例外</b>——吃茧期间由下方 eatFood 放行标记开窗，让物品自带的中毒 I 生效
	 * （与其它形态吃它完全一致）。其余任何毒来源（蜘蛛咬、毒药水等）仍免疫。
	 */
	@Inject(method = "canHaveStatusEffect", at = @At("HEAD"), cancellable = true)
	private void ssca$salticidaePoisonImmunity(StatusEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
		if (effect.getEffectType() == StatusEffects.POISON
				&& (Object) this instanceof ServerPlayerEntity sp
				&& FormUtils.isForm(sp, FormIdentifiers.SPIDER_SALTICIDAE)
				&& !ssca$salticidaeCocoonBypass.get()) {
			cir.setReturnValue(false);
		}
	}

	/** 跳蛛吃流食囊：开窗放行毒素（HEAD 置标记，RETURN 复位），让物品自带中毒穿过毒免疫。 */
	@Inject(method = "eatFood", at = @At("HEAD"))
	private void ssca$salticidaeCocoonEatHead(World world, ItemStack stack,
			CallbackInfoReturnable<ItemStack> cir) {
		if (!world.isClient && (Object) this instanceof ServerPlayerEntity sp
				&& FormUtils.isForm(sp, FormIdentifiers.SPIDER_SALTICIDAE)
				&& Registries.ITEM.getId(stack.getItem()).equals(ssca$SPIDER_FLUID_COCOON)) {
			ssca$salticidaeCocoonBypass.set(Boolean.TRUE);
		}
	}

	@Inject(method = "eatFood", at = @At("RETURN"))
	private void ssca$salticidaeCocoonEatReturn(World world, ItemStack stack,
			CallbackInfoReturnable<ItemStack> cir) {
		if (ssca$salticidaeCocoonBypass.get()) ssca$salticidaeCocoonBypass.set(Boolean.FALSE);
	}

	/**
	 * 登录血量恢复（修复带 max_health 修饰符的形态重进存档血量被裸 20 上限钳掉）：
	 * 在 {@code readCustomDataFromNbt} 末尾记录存档里的原始血量快照，交
	 * {@link LoginHealthRestoreHandler} 于 Apoli 的 max_health 修饰符挂载完成后把血量补回。
	 * 仅服务端玩家；非玩家与普通玩家均无副作用。详见该 handler。
	 */
	@Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
	private void ssca$snapshotLoginHealth(NbtCompound nbt, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayerEntity player
				&& nbt.contains("Health", NbtElement.NUMBER_TYPE)) {
			LoginHealthRestoreHandler.recordSnapshot(player.getUuid(), nbt.getFloat("Health"));
		}
                // 同一快照点顺带记录 Apoli resource powers 的存档值（cardinal_components→apoli:powers→Powers），
                // 交 LoginResourceRestoreHandler 在登录形态重挂（init power 重置）完成后恢复，
                // 修复「能量重进游戏被重置」。路径存在性由 handler 内部自行判空，此处不重复校验。
                if ((Object) this instanceof ServerPlayerEntity player) {
                        LoginResourceRestoreHandler.recordSnapshot(player.getUuid(), nbt);
                        // 变羊原形态快照恢复（羊了个羊形态切换架构）：重进后 SNAPSHOTS 表重建，
                        // 到期切回/CD 回写有据可依；无记录时 no-op（未变羊玩家零开销）
                         BeepSheepFormManager.onReadNbt(player, nbt);
                 } else {
                         LivingEntity self = (LivingEntity)(Object)this;
                         if (!(self instanceof PlayerEntity) && self.getWorld() instanceof ServerWorld world) {
                                 ssca$pendingSheepSnapshot = SheepFormRestoreHandler.readMobSnapshot(self, nbt);
                                 if (ssca$pendingSheepSnapshot != null && world.getEntity(self.getUuid()) == self) ssca$resumeSheepSnapshot();
                         }
                 }
        }

	/**
	 * 变羊原形态快照持久化（羊了个羊）：writeCustomDataToNbt 末尾把原 FormID + Apoli CD 快照 +
	 * 变羊时刻写入玩家 NBT（键 {@code SSCA.SheepForm}），断线/停服不丢；仅变羊中玩家写入。
	 */
	@Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
	private void ssca$writeSheepFormSnapshot(NbtCompound nbt, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayerEntity player) {
			BeepSheepFormManager.onWriteNbt(player, nbt);
		} else {
			LivingEntity self = (LivingEntity)(Object)this;
			if (!(self instanceof PlayerEntity) && !self.getWorld().isClient)
				SheepFormRestoreHandler.writeMobSnapshot(self, nbt, ssca$pendingSheepSnapshot);
		}
	}

	/**
	 * SP 美西螈涡流蓄力：蓄力中的玩家不参与实体碰撞推挤——被涡流吸到身上的怪也挤不动玩家。
	 * <p>{@code pushAwayFrom} 是 vanilla 实体互推的统一入口（碰撞双方各调一次），在 HEAD 处判定：
	 * 只要推挤双方任一是「蓄力中的玩家」就整体取消，玩家站得住、怪仍被吸附/震荡但推不动玩家。
	 * 服务端用 {@link VortexChargeManager#isCharging} 快速查表；客户端用每 tick 缓存标记，避免每次碰撞读 Apoli 资源。
	 */
	@Inject(method = "pushAwayFrom", at = @At("HEAD"), cancellable = true)
	private void ssc_addon$vortexChargingNoPush(Entity entity, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (ssc_addon$isVortexChargingPlayer(self) || ssc_addon$isVortexChargingPlayer(entity)) {
			ci.cancel();
		}
	}

	@Unique
	private static boolean ssc_addon$isVortexChargingPlayer(Entity e) {
		if (!(e instanceof PlayerEntity)) return false;
		if (e instanceof ServerPlayerEntity sp) {
			return VortexChargeManager.isCharging(sp);
		}
		// 客户端本地玩家：用每 tick 缓存标记（避免每次碰撞读 Apoli 资源）
		return e.getWorld().isClient() && VortexChargeManager.isClientLocalCharging();
	}

	/**
	 * 寄生果蝠被动：被「灵果寄生」的敌方削弱果寄生时，目标受到的任何形式回血减少 50%。
	 * heal(float) 是 vanilla 几乎所有回血的统一入口（自然回血、再生效果、金苹果等食物、治疗等），
	 * 在 HEAD 处按 0.5 倍缩放 amount 即可统一削减；持续时间跟随削弱果存在时间（由
	 * ParasiticFruitSeedPower.tick 维护的全局寄生表决定）。仅服务端判定，主客机一致。
	 */
	@ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
	private float ssc_addon$reduceHealWhenParasitized(float amount) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient() || amount <= 0.0f) {
			return amount;
		}
		if (ParasiticFruitSeedPower
				.isParasitizedByEnemyFruit(self.getUuid(), self.getWorld().getTime())) {
			return amount * (float) BAL_PARASITIC_FRUIT.d("heal_reduce", 0.5);
		}
		return amount;
	}

	@Inject(method = "damage", at = @At("HEAD"), cancellable = true)
	private void ssca$domainRejectDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		if (DomainManager.blocksDamage((LivingEntity) (Object) this, source)) cir.setReturnValue(false);
	}

	@Inject(method = "heal", at = @At("HEAD"), cancellable = true)
	private void ssca$phaseHeal(float amount, CallbackInfo ci) {
		LivingEntity target = (LivingEntity) (Object) this;
		if (Banishment.active(target.getWorld()) && Banishment.separated(BanishmentInteractions.actor(), target)) ci.cancel();
	}

	@ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float ssca$domainDamage(float amount, DamageSource source) {
		return DomainManager.modifyDamage((LivingEntity) (Object) this, source, amount);
	}

	@Inject(method = "addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
	private void ssca$domainRejectEffect(StatusEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
		if (DomainManager.blocksEffect((LivingEntity) (Object) this, source, effect.getEffectType() == SscAddon.PURIFIED)) cir.setReturnValue(false);
	}

	@Inject(method = "addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)Z",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;canHaveStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;)Z"))
	private void ssca$attributeFrost(StatusEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
		if (effect.getEffectType() != SscAddon.FROST_FALL && effect.getEffectType() != SscAddon.FROST_FREEZE) return;
		LivingEntity victim = (LivingEntity) (Object) this;
		if (victim.getWorld().isClient || victim.getStatusEffect(effect.getEffectType()) == effect) return;
		((SnowRangedSkills.FrostOwner) effect).ssca$setFrostOwner(source instanceof ServerPlayerEntity p ? p.getUuid() : null);
	}

	/**
	 * 契灵·绑定脚环灵气：被劫掠阵营 NPC 攻击、且攻击者 16 格内有装备绑定脚环的契灵玩家时，本次伤害 ×1.2。
	 * （原 BindingAnkletAuraMixin 合并至此，减少 mixin 文件数；行为不变。）
	 */
	@ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float ssc_addon$bindingAnkletBoost(float amount, DamageSource source) {
		if (amount <= 0.0F) return amount;
		Entity raw = source.getAttacker();
		if (!(raw instanceof LivingEntity attacker)) return amount;
		if (!BindingAnkletItem.isRaiderFaction(attacker)) return amount;
		if (!BindingAnkletItem.hasAnkletAuraNearby(attacker)) return amount;
		return amount * BindingAnkletItem.DAMAGE_MULTIPLIER;
	}

	/**
	 * 法术抗性附魔（ssc_addon:spell_resistance，最高 5 级，jackcooper）：受到「法术伤害」
	 * （ssc_addon:spell_damage，魔法体系伤害专用类型）时按总等级每级 -13% 缩放
	 * （合计最高 -65%）。多件护甲等级求和、上限 5；服务端判定、多人一致；
	 * 此独立结算在原版保护附魔通道之外，法术穿透原版附魔后仍然有效。
	 * 与原版保护系附魔互斥（铁砧侧限制，见 SpellResistanceEnchantment#canAccept）。
	 */
	@ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float ssca$spellResistanceReduce(float amount, DamageSource source) {
		if (amount <= 0.0F || source == null) return amount;
		if (!source.isOf(SpellDamageSource.SPELL_DAMAGE)
				&& !AnomalyEffects.isReaction(source)) return amount;
		LivingEntity self = (LivingEntity) (Object) this;
		int totalLevel = 0;
		for (EquipmentSlot slot : ssca$ARMOR_SLOTS) {
			totalLevel += EnchantmentHelper.getLevel(
					RegAddonEnchantments.SPELL_RESISTANCE,
					self.getEquippedStack(slot));
		}
		if (totalLevel <= 0) return amount;
		totalLevel = Math.min(totalLevel,
				SpellResistanceEnchantment.MAX_LEVEL);
		return amount * (1.0F - SpellResistanceEnchantment.REDUCTION_PER_LEVEL * totalLevel);
	}

	/** 法术抗性结算的四个护甲槽。 */
	@Unique
	private static final EquipmentSlot[] ssca$ARMOR_SLOTS = {
				EquipmentSlot.HEAD, EquipmentSlot.CHEST,
				EquipmentSlot.LEGS, EquipmentSlot.FEET };

	/**
	 * 诅咒标记（诅咒系法术）：带 CURSE_MARK 状态的实体受到的所有伤害加深。
	 * 倍率随施法等级：1.2 + 0.1×amplifier（L1=×1.2 … L5=×1.6；amplifier 由施法时写入）。
	 * HARMFUL 类别 → 月辉系「月华治愈」清负面效果时可一并净化。服务端判定，多人一致。
	 */
	@ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float ssc_addon$curseMarkDamageTaken(float amount, DamageSource source) {
		if (amount <= 0.0F || source == null) return amount;
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return amount;
		StatusEffectInstance mark = self.getStatusEffect(SscAddon.CURSE_MARK);
		if (mark == null) return amount;
		float multiplier = CurseMarkEffect.takenBase() + 1.0f
				+ CurseMarkEffect.takenPerLevel() * mark.getAmplifier();
		return amount * multiplier;
	}

	/**
	 * 诅咒标记第二段（2026-09-17 用户定稿）：被标记的实体<b>造成的伤害</b>也削弱，
	 * 幅度 = 0.15 + 0.0875×amplifier（L1=−15% … L5=−50%，线性内插），与受伤加深同源同寿命。
	 * 判定：受害者身上的 CURSE_MARK 才算（攻击者带标记不影响它打别人）——本 mixin 挂在
	 * damage HEAD，受害者=self，故需经 source.getAttacker() 找到攻击者再查其标记状态。
	 * 服务端判定，多人一致。
	 */
	@ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float ssc_addon$curseMarkWeakenOutput(float amount, DamageSource source) {
		if (amount <= 0.0F || source == null) return amount;
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return amount;
		// 攻击者（被标记者）身上的 CURSE_MARK
		if (!(source.getAttacker() instanceof LivingEntity attacker)) return amount;
		if (attacker == self) return amount; // 自伤不叠
		StatusEffectInstance mark = attacker.getStatusEffect(SscAddon.CURSE_MARK);
		if (mark == null) return amount;
		float weaken = CurseMarkEffect.outputWeakenBase()
				+ CurseMarkEffect.outputWeakenPerLevel() * mark.getAmplifier();
		return amount * (1.0f - weaken);
	}

	/**
	 * 三级便携加湿器：佩戴者（美西螈系玩家）造成的所有伤害 +15%。
	 */
	@ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float ssc_addon$moisturizerLevel3DamageBoost(float amount, DamageSource source) {
		if (amount <= 0.0F) return amount;
		if (!(source.getAttacker() instanceof PlayerEntity attacker)) return amount;
		if (!FormUtils.isMoistureDependent(attacker)) return amount;
		if (!PortableMoisturizerItem.isLevel3Equipped(attacker)) return amount;
		return amount * 1.15F;
	}

	/**
	 * 月织蛛蛛丝拴生物（区分敌我）：
	 * <ul>
	 *   <li><b>拴敌人（非白名单）</b>：拴主对其伤害 +25%；它对拴主伤害 -25%。</li>
	 *   <li><b>拴友军（白名单）</b>：友军只受 50% 伤害，另 50% 转移给拴主代为承担（链接护守）。</li>
	 * </ul>
	 * 仅服务端判定，多人一致。转移伤害用 magic()（无 attacker）+ 拴主非被拴目标 → 不会递归。
	 */
	@ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float ssc_addon$spiderTetherDamage(float amount, DamageSource source) {
		if (amount <= 0.0F || source == null) return amount;
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return amount;
		Entity attacker = source.getAttacker();

		// A. self 是被某玩家拴住的目标
		ServerPlayerEntity owner = attacker instanceof ServerPlayerEntity player
				&& SpiderMoonWeaverSwingManager.isTethering(player, self)
				? player : SpiderMoonWeaverSwingManager.getTetheringPlayer(self);
		if (owner != null && owner != self) {
			if (WhitelistUtils.isProtected(owner, self)) {
				// The summon is already paying its share. Sending it back would trigger the same pact again.
				if (source.isOf(CalamityPact.TRANSFER)) return amount;
				// 拴住友军：友军只受 50%，另 50% 转移给拴主代为承担。
				// 转移伤害延迟到主线程下一任务施加，避免在 damage 调用栈内同步重入 damage
				// （重入会污染 MC/Apoli 伤害中间状态或抛异常，导致友军 damage 异常返回 → 表现为无敌打不动）。
				// 死亡归属：用 tether_sacrifice 伤害源 + 攻击友军的凶手作为击杀者，死亡消息说明「为守护同伴牺牲」。
				float transfer = amount * (float) BAL_MOON_TETHER.d("ally_transfer_share", 0.5);
				if (transfer > 0.0F) {
					final ServerPlayerEntity fOwner = owner;
					final Entity killer = attacker;
					fOwner.getServer().execute(() -> {
						if (!fOwner.isAlive()) return;
						DamageSource ds = (killer != null)
								? fOwner.getDamageSources().create(ssca$TETHER_SACRIFICE_KEY, killer)
								: fOwner.getDamageSources().create(ssca$TETHER_SACRIFICE_KEY);
						fOwner.damage(ds, transfer);
					});
				}
				return amount * (float) BAL_MOON_TETHER.d("ally_taken_share", 0.5);
			} else if (attacker == owner) {
				// 拴主攻击敌人：NPC +15%，玩家沿用 +25%。
				return amount * (self instanceof PlayerEntity ? (float) BAL_MOON_TETHER.d("owner_vs_enemy_mul", 1.25)
						: (float) NpcCombatEnhancements.value("moon_tether_dealt", 1.15));
			}
		}

		// B. 被自己拴住的敌人攻击：NPC -40%，玩家沿用 -25%。
		if (self instanceof ServerPlayerEntity vp && attacker instanceof LivingEntity la
				&& SpiderMoonWeaverSwingManager.isTethering(vp, la)
				&& !WhitelistUtils.isProtected(vp, la)) {
			return amount * (la instanceof PlayerEntity ? (float) BAL_MOON_TETHER.d("enemy_vs_owner_mul", 0.75)
					: (float) NpcCombatEnhancements.value("moon_tether_taken", 0.6));
		}

		return amount;
	}

	/**
	 * 冰霜冻结受伤 +35% / 传送攻击期间受伤 -65%。（原 FrostFreezeDamageMixin 合并至此；行为不变。）
	 */
	@ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float ssc_addon$modifyDamageForFrostEffects(float amount, DamageSource source) {
		LivingEntity self = (LivingEntity) (Object) this;
		float modifiedAmount = amount;
		// 1. 传送攻击期间减伤 65%（2026-10-20 起默认 100%）
		if (self instanceof ServerPlayerEntity serverPlayer) {
			float reduction = SnowFoxSpTeleportAttack.getDamageReduction(serverPlayer);
			if (reduction > 0) {
				modifiedAmount = modifiedAmount * (1.0f - reduction);
			}
		}
		// 1b. 雪刺冲刺期间免伤（2026-10-20 新增，默认 100%；与瞬移攻击同一免伤管线）
		if (self instanceof ServerPlayerEntity dashingPlayer) {
			float dashReduction = SnowFoxSpMeleeAbility.getDashDamageReduction(dashingPlayer);
			if (dashReduction > 0) {
				modifiedAmount = modifiedAmount * (1.0f - dashReduction);
			}
		}
		// 2. 冰霜冻结效果（物理/魔法伤害）+35%
		StatusEffectInstance frostFreezeEffect = self.getStatusEffect(SscAddon.FROST_FREEZE);
		if (frostFreezeEffect != null && FrostFreezeEffect.isPhysicalOrMagicDamage(source)) {
			modifiedAmount = modifiedAmount * (float) BAL_FROST_FREEZE.d("taken_mul", 1.35);
		}
		return modifiedAmount;
	}

	/**
	 * 风灵徒手近战伤害缩放（过热期弱普攻 / 副技能 ×1.5；拿武器不吃）。（原 ClawDamageBoostMixin 合并至此；行为不变。）
	 */
	@ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float ssc_addon$scaleWindSpiritMelee(float value, DamageSource source, float amount) {
		if (source != null
				&& source.getAttacker() instanceof ServerPlayerEntity p
				&& source.isOf(DamageTypes.PLAYER_ATTACK)
				&& FormUtils.isOcelotSP(p)
				&& !WindSpiritClawManager.isHoldingWeapon(p)) {
			float mult = WindSpiritClawManager.getNormalMeleeMultiplier(p, (LivingEntity) (Object) this);
			if (mult != 1.0f) {
				return value * mult;
			}
		}
		return value;
	}

	/**
	 * 中立生物被玩家攻击时，记录全局挑衅状态。
	 * 裁决者: 攻击任何亡灵触发挑衅
	 * 金沙岚: 攻击尸壳或咒文胡狼触发挑衅
	 */
	@Inject(method = "damage", at = @At("HEAD"))
	private void ssc_addon$onUndeadDamaged(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {		LivingEntity self = (LivingEntity) (Object) this;
		// 朔望九命：复活无敌与概率闪避（纯否决）已迁至 SscaDamageVetoHandler（ALLOW_DAMAGE）；
		// 此处仅保留：战斗标记、致死触发复活（须在血量结算前发生，事件时机不等价）+ 复活补击退。
		if (!self.getWorld().isClient()) {
			if (self instanceof ServerPlayerEntity nova && FormUtils.isForm(nova, FormIdentifiers.OCELOT_NOVA)) {
				NineLivesManager.markCombat(nova);
			}
			if (source.getAttacker() instanceof ServerPlayerEntity attacker && FormUtils.isForm(attacker, FormIdentifiers.OCELOT_NOVA)) {
				NineLivesManager.markCombat(attacker);
			}
		}
		if (self instanceof MobEntity mob
				&& source.getAttacker() instanceof PlayerEntity player) {
			// 裁决者: 所有亡灵触发挑衅
			if (mob.getGroup() == EntityGroup.UNDEAD
					&& FormUtils.isForm(player, FormIdentifiers.ANUBIS_WOLF_SP)) {
				UndeadNeutralState.PROVOKE_TIMESTAMPS.put(player.getUuid(), mob.getWorld().getTime());
			}
			// 金沙岚: 仅尸壳和咒文胡狼触发挑衅
			if ((mob instanceof HuskEntity || FormUtils.isTransformativeWolf(mob))
					&& FormUtils.isForm(player, FormIdentifiers.GOLDEN_SANDSTORM_SP)) {
				UndeadNeutralState.PROVOKE_TIMESTAMPS.put(player.getUuid(), mob.getWorld().getTime());
			}
		}

		// ==== 金沙岚回血系统 ====
		if (!self.getWorld().isClient()) {
			// 金沙岚玩家亲手造成伤害 → 标记战斗状态
			if (source.getAttacker() instanceof ServerPlayerEntity attacker
					&& FormUtils.isForm(attacker, FormIdentifiers.GOLDEN_SANDSTORM_SP)) {
				GoldenSandstormRegen.markCombat(attacker);
			}
			// 冥狼造成伤害 → 为主人（金沙岚）标记战斗状态
			if (source.getAttacker() instanceof AnubisWolfMinionEntity wolf
					&& self.getWorld() instanceof ServerWorld serverWorld) {
				UUID ownerUuid = wolf.getMinionOwnerUUID();
				if (ownerUuid != null) {
					PlayerEntity owner = serverWorld.getPlayerByUuid(ownerUuid);
					if (owner instanceof ServerPlayerEntity ownerPlayer
							&& FormUtils.isForm(ownerPlayer, FormIdentifiers.GOLDEN_SANDSTORM_SP)) {
						GoldenSandstormRegen.markCombat(ownerPlayer);
					}
				}
			}
		}
	}

    /** Rejected damage must never generate healing; include successful lethal wither damage. */
    @Inject(method = "damage", at = @At("RETURN"))
    private void ssc_addon$healAfterSuccessfulWither(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.getWorld().isClient() && Boolean.TRUE.equals(cir.getReturnValue()) && source.isOf(DamageTypes.WITHER)) {
            GoldenSandstormRegen.onWitherTickDamage(self);
        }
    }

	/**
	 * 拦截带源的 addStatusEffect：当金沙岚玩家给受害者施加凋零时，注册凋零来源用于回血。
	 */
	@Inject(method = "addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)Z", at = @At("RETURN"))
	private void ssc_addon$registerGoldenSandstormWitherSource(StatusEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
        if (!Boolean.TRUE.equals(cir.getReturnValue())) return;
		if (effect.getEffectType() != StatusEffects.WITHER) return;
		LivingEntity self = (LivingEntity) (Object) this;
		if (source instanceof ServerPlayerEntity sp) {
			if (FormUtils.isForm(sp, FormIdentifiers.GOLDEN_SANDSTORM_SP)) {
				GoldenSandstormRegen.registerWitherSource(self, sp, effect.getDuration());
			}
			// 阿努比斯玩家直接施加的凋零（领域/技能）注册来源（供凋零 DOT 击杀回溯灵魂能量）
			if (FormUtils.isForm(sp, FormIdentifiers.ANUBIS_WOLF_SP)) {
				AnubisWolfSpSoulEnergy.registerWitherSource(self, sp, effect.getDuration());
			}
			return;
		}
		// 冥狼（召唤物）施加的凋零：按 minion owner 归属到阿努比斯玩家
		if (source instanceof AnubisWolfMinionEntity wolf) {
			UUID ownerUuid = wolf.getMinionOwnerUUID();
			if (ownerUuid == null) return;
			PlayerEntity owner = self.getWorld().getPlayerByUuid(ownerUuid);
			if (owner instanceof ServerPlayerEntity ownerSp
					&& FormUtils.isForm(ownerSp, FormIdentifiers.ANUBIS_WOLF_SP)) {
				AnubisWolfSpSoulEnergy.registerWitherSource(self, ownerSp, effect.getDuration());
			}
		}
	}

	/**
	 * 单参 addStatusEffect（冥狼攻击等不带 source 的施加点）：凋零时无归因信息，
	 * 通过「24 格内最近且正在战斗的阿努比斯玩家」近似归属（服务端，保守判定）。
	 */
	@Inject(method = "addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;)Z", at = @At("RETURN"))
	private void ssc_addon$registerAnubisWitherSourceNoSource(StatusEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
        if (!Boolean.TRUE.equals(cir.getReturnValue())) return;
		if (effect.getEffectType() != StatusEffects.WITHER) return;
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return;
		// 找 24 格内最近的阿努比斯玩家（含持有冥狼的主人判定），最多 1 个候选才注册（防多人误归因）
		ServerPlayerEntity best = null;
		double attribRadius = BAL_ANUBIS_WITHER_EXTRA.d("attrib_radius", 24.0);
		double bestDist = attribRadius * attribRadius;
		for (PlayerEntity p : self.getWorld().getPlayers()) {
			if (!(p instanceof ServerPlayerEntity sp)) continue;
			if (!FormUtils.isForm(sp, FormIdentifiers.ANUBIS_WOLF_SP)) continue;
			double d = p.squaredDistanceTo(self);
			if (d < bestDist) {
				bestDist = d;
				best = sp;
			}
		}
		if (best != null) {
			AnubisWolfSpSoulEnergy.registerWitherSource(self, best, effect.getDuration());
		}
	}

	@ModifyArgs(method = "damage", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;applyDamage(Lnet/minecraft/entity/damage/DamageSource;F)V"))
	private void ssc_addon$shareCalamityPactHit(Args args) {
		if ((Object) this instanceof ServerPlayerEntity player) {
			args.set(1, CalamityPact.distributeDamage(player, args.get(0), args.get(1)));
		}
	}

	/**
	 * 食梦魔「入梦」debuff 拦截：已入梦的敌方对食梦魔本人施加<b>负面/高光</b>状态效果时整体无效。
	 * 挂 addStatusEffect(effect, source) 的 HEAD cancellable：source 是入梦者 + 受体是把它打入梦的
	 * 食梦魔 + 效果为 HARMFUL 或 GLOWING（GLOWING 是 NEUTRAL 类别、属透视高光，用户确认一并拦）→ 直接 cancel
	 * （含 ssc_addon:stun 定身）。正面效果（自己/队友给的增益）不受影响；未入梦敌方的 debuff 正常生效。
	 * 注意：项目内大部分敌方施加点已改为双参传施法者；Apoli JSON 的 apply_effect 无 source，
	 * 由 power JSON 侧的 {@code ssc_addon:not_dream_blocked} BiEntity 条件门控。
	 */
	@Inject(method = "addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
	private void ssc_addon$blockDreamingDebuff(StatusEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
		StatusEffect type = effect.getEffectType();
		boolean harmful = type.getCategory() == StatusEffectCategory.HARMFUL;
		boolean glowing = type == StatusEffects.GLOWING;
		if (!harmful && !glowing) return;
		if (!(source instanceof LivingEntity livingSource)) return;
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return;
		if (NightmareDreamManager.isBlocked(livingSource, self)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "damage", at = @At("RETURN"))
	private void ssc_addon$onAllayRangedHit(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValue()) return;
		LivingEntity self = (LivingEntity) (Object) this;
		if (amount > 0 && self instanceof ServerPlayerEntity player) {
			SpellChannelManager.onDamaged(player);
		}
		AllaySPRangedHitPassive.onDamageApplied(self, source);
		// 寒棘狐被动「寒棘护体·反刺」：被近战命中（伤害已生效）→ 攻击者叠寒棘层 / 满 3 层棘爆
		if (!self.getWorld().isClient()
				&& self instanceof ServerPlayerEntity frostspine
				&& FormUtils.isForm(frostspine, FormIdentifiers.SNOW_FOX_FROSTSPINE)) {
			FrostArmorManager.onFrostspineMeleeHit(frostspine, source);
		}
		// 食梦魔「入梦」累计：食梦魔玩家对目标造成伤害（成功命中）→ 累计 10 点触发入梦 / 已入梦刷新重算
		if (!self.getWorld().isClient()
				&& source.getAttacker() instanceof ServerPlayerEntity nightmareAttacker
				&& NightmareDreamManager.isNightmare(nightmareAttacker)) {
			NightmareDreamManager
					.onNightmareDealtDamage(nightmareAttacker, self, amount);
		}
		// 冥裁者「凋零传染」：玩家本人或其冥狼攻击命中时，消耗自身凋零时间转移给目标。
		// 玩家本人攻击
		if (!self.getWorld().isClient()
				&& source.getAttacker() instanceof ServerPlayerEntity attacker
				&& FormUtils.isForm(attacker, FormIdentifiers.ANUBIS_WOLF_SP)) {
			WitherFrenzyManager.tryWitherInfect(attacker, self);
			return;
		}
		// 冥狼攻击 → 找主人，以主人的凋零状态传染
		if (!self.getWorld().isClient()
				&& source.getAttacker() instanceof AnubisWolfMinionEntity wolf
				&& self.getWorld() instanceof ServerWorld serverWorld) {
			UUID ownerUuid = wolf.getMinionOwnerUUID();
			if (ownerUuid != null) {
				PlayerEntity owner = serverWorld.getPlayerByUuid(ownerUuid);
				if (owner instanceof ServerPlayerEntity ownerPlayer
						&& FormUtils.isForm(ownerPlayer, FormIdentifiers.ANUBIS_WOLF_SP)) {
					WitherFrenzyManager.tryWitherInfect(ownerPlayer, self);
				}
			}
		}
	}

	@ModifyArgs(method = "damage", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;applyDamage(Lnet/minecraft/entity/damage/DamageSource;F)V"))
	private void ssc_addon$allayProtection(Args args) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return;
		DamageSource source = args.get(0);
		if (!FormUtils.isAllaySP(self)) return;
		if (source.isOf(DamageTypes.OUT_OF_WORLD) || source.isOf(DamageTypes.GENERIC_KILL)) return;

		float amount = args.get(1);
		float maxDamage = self.getMaxHealth() * (float) BAL_ALLAY_SP_EXTRA.d("damage_cap_ratio", 0.25);
		if (amount > maxDamage) {
			args.set(1, maxDamage);
		}
	}

	/**
	 * 寒棘狐被动「寒棘护体·棘甲」：受近战伤害时按环绕冰锥数动态减伤（每根 4%，满 5 根 20%）。
	 * 挂 applyDamage 调用点（ModifyArgs），不吞事件不吞击退；冰锥数实时读 FrostSpikeManager。
	 */
	@ModifyArgs(method = "damage", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;applyDamage(Lnet/minecraft/entity/damage/DamageSource;F)V"))
	private void ssc_addon$frostspineThornArmor(Args args) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return;
		if (!(self instanceof ServerPlayerEntity sp)) return;
		if (!FormUtils.isForm(sp, FormIdentifiers.SNOW_FOX_FROSTSPINE)) return;
		DamageSource source = args.get(0);
		float amount = args.get(1);
		float modified = FrostArmorManager.applyArmor(sp, source, amount);
		if (modified != amount) {
			args.set(1, modified);
		}
	}

	/**
	 * 寄生果蝠「感染孢子」：被感染的实体造成伤害时减免 15%。
	 * 伤害源攻击者命中：检查 attacker 是否处于感染状态，是则按 0.85x 缩放 amount。
	 */
	@ModifyArgs(method = "damage", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;applyDamage(Lnet/minecraft/entity/damage/DamageSource;F)V"))
	private void ssc_addon$infectionAttackerDamageReduction(Args args) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return;
		DamageSource source = args.get(0);
		Entity attacker = source.getAttacker();
		if (!(attacker instanceof LivingEntity living)) return;
		if (!InfectionSporeManager.isInfected(living.getUuid())) return;
		float amount = args.get(1);
		args.set(1, InfectionSporeManager.reduceDamageIfInfected(living, amount));
	}

	/**
	 * 冥裁者「凋零阶梯」：自身有凋零时，按凋零持续时长分阶增伤（+10%/+20%/+30%）。
	 * 覆盖两类攻击者：
	 *   1. SP阿努比斯玩家本人造成的伤害
	 *   2. 该玩家召唤的冥狼（AnubisWolfMinionEntity）造成的伤害 —— 经 getMinionOwnerUUID() 找主人
	 * 增伤倍率由 WitherFrenzyManager.getDamageMultiplier 统一给出。仅服务端判定。
	 */
	@ModifyArgs(method = "damage", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;applyDamage(Lnet/minecraft/entity/damage/DamageSource;F)V"))
	private void ssc_addon$anubisWolfWitherFrenzy(Args args) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return;
		DamageSource source = args.get(0);
		Entity attacker = source.getAttacker();
		float amount = args.get(1);

		// 1) 玩家本人攻击
		if (attacker instanceof ServerPlayerEntity sp
				&& FormUtils.isForm(sp, FormIdentifiers.ANUBIS_WOLF_SP)) {
			args.set(1, amount * WitherFrenzyManager.getDamageMultiplier(sp));
			return;
		}
		// 2) 冥狼攻击 → 找主人
		if (attacker instanceof AnubisWolfMinionEntity wolf) {
			UUID ownerUuid = wolf.getMinionOwnerUUID();
			if (ownerUuid == null) return;
			if (!(self.getWorld() instanceof ServerWorld serverWorld)) return;
			PlayerEntity owner = serverWorld.getPlayerByUuid(ownerUuid);
			if (owner instanceof ServerPlayerEntity ownerPlayer
					&& FormUtils.isForm(ownerPlayer, FormIdentifiers.ANUBIS_WOLF_SP)) {
				args.set(1, amount * WitherFrenzyManager.getDamageMultiplier(ownerPlayer));
			}
		}
	}

	/**
	 * 冥裁者「凋零抗性」：凋零对 SP阿努比斯造成的伤害减免 20%，且伤害间隔延长 40%
	 * （每 7 次 tick 跳过 2 次，等效间隔 ×1.4）。净伤害 ≈ 原值 57%。
	 * 凋零伤害来源 = DamageTypes.WITHER。
	 */
	@ModifyArgs(method = "damage", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;applyDamage(Lnet/minecraft/entity/damage/DamageSource;F)V"))
	private void ssc_addon$anubisWolfWitherResistance(Args args) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return;
		if (!(self instanceof ServerPlayerEntity sp)) return;
		if (!FormUtils.isForm(sp, FormIdentifiers.ANUBIS_WOLF_SP)) return;
		DamageSource source = args.get(0);
		if (!source.isOf(DamageTypes.WITHER)) return;
		float scale = WitherFrenzyManager.getWitherDamageScale(sp);
		if (scale <= 0f) {
			// 本次凋零 tick 跳过（间隔延长）
			args.set(1, 0.0f);
		} else {
			args.set(1, (float) args.get(1) * scale);
		}
	}

	/**
	 * 食梦魔「恐惧」伤害翻倍（一次性）：恐惧中的目标受「任何食梦魔<b>及其白名单成员</b>」的
	 * <b>第一次</b>伤害 ×2（整轮恐惧仅触发一次，由 NightmareFearManager 消耗标记；再次施加恐惧重新可触发）。
	 * 同时：梦魔攻击恐惧目标 → 该梦魔在目标眼里「显形 1 秒」（清隐匿窗口，显形期内不再隐匿）。
	 */
	@ModifyArgs(method = "damage", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;applyDamage(Lnet/minecraft/entity/damage/DamageSource;F)V"))
	private void ssc_addon$fearDoubleDamage(Args args) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return;
		if (!NightmareFearManager
				.isFeared(self.getUuid(), self.getWorld().getTime())) return;
		if (!(self.getWorld() instanceof ServerWorld serverWorld)) return;
		DamageSource source = args.get(0);
		if (!(source.getAttacker() instanceof ServerPlayerEntity attacker)) return;
		// 受益者：任一食梦魔，或任一在线食梦魔的白名单友军（用户定稿扩展）
		if (!NightmareFearManager
				.isDoubleDamageBeneficiary(attacker, serverWorld)) return;
		// 一次性消耗：本轮恐惧首次受梦魔/白名单成员伤害才 ×2
		if (NightmareFearManager
				.tryConsumeDoubleDamage(self.getUuid(), self.getWorld().getTime())) {
			args.set(1, (float) args.get(1) * (float) BAL_NIGHTMARE_FEAR_EXTRA.d("first_hit_mul", 2.0));
		}
		// 攻击显形（规格③）：梦魔在恐惧目标眼里现形 1.5s 并重置可见性脉冲相位（每次攻击都触发）
		if (self instanceof ServerPlayerEntity fearedPlayer) {
			NightmareFearManager
					.onNightmareAttackFeared(fearedPlayer, attacker);
		}
	}

	@ModifyVariable(method = "addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)Z", at = @At("HEAD"), argsOnly = true)
	private StatusEffectInstance modifyStatusEffect(StatusEffectInstance effect) {
		if (!effect.getEffectType().isInstant()
				&& FamiliarFoxSpPerks.preservesEffectDuration(
					(LivingEntity) (Object) this, effect.getEffectType())) {
			return FamiliarFoxSpPerks.levelOneWithOriginalDuration(effect);
		}
		if (!effect.getEffectType().isInstant() && PowerHolderComponent.hasPower((LivingEntity) (Object) this, EffectEfficiencyReductionPower.class)) {
			int originalAmp = effect.getAmplifier();
			int newDuration;

			// Logic:
			// Level 1 (amp 0): Duration * 0.4 (40%)
			// Level 2 (amp 1): Duration * 0.6 (60%), Amp -> 0
			// Level 3 (amp 2): Duration * 0.8 (80%), Amp -> 0
			// Level 4+ (amp 3+): Duration * 1.0 (100%), Amp -> 0

			if (originalAmp == 0) {
				// Level 1
				newDuration = (int) (effect.getDuration() * BAL_EFFECT_REDUCTION.d("dur_l1", 0.4));
			} else if (originalAmp == 1) {
				// Level 2
				newDuration = (int) (effect.getDuration() * BAL_EFFECT_REDUCTION.d("dur_l2", 0.6));
			} else if (originalAmp == 2) {
				// Level 3
				newDuration = (int) (effect.getDuration() * BAL_EFFECT_REDUCTION.d("dur_l3", 0.8));
			} else {
				// Level 4+
				newDuration = effect.getDuration();
			}

			return SpellPoison.copyOwner(effect, new StatusEffectInstance(
					effect.getEffectType(),
					newDuration,
					0, // Always force to Level 1 (amplifier 0)
					effect.isAmbient(),
					effect.shouldShowParticles(),
					effect.shouldShowIcon(),
					null,
					effect.getFactorCalculationData()
			));
		}
		return effect;
	}

	// ============== 契灵 - 抗伤值 / 无敌帧 / 恐惧伤害修正 ==============

	/**
	 * HEAD 注入：契灵抗伤值与无敌帧。
	 * - 受害者是契灵 + iframes>0 → 取消伤害（不消耗抗伤）
	 * - 受害者是契灵 + resistance>0 → 取消伤害+取消击退，消耗1抗伤，置iframes=4tick(0.2s)
	 */
	@Inject(method = "damage", at = @At("HEAD"), cancellable = true)
	private void ssc_addon$mancianimaResistance(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!(self instanceof ServerPlayerEntity sp)) return;
		if (!FormUtils.isForm(sp, FormIdentifiers.FAMILIAR_FOX_MANCIANIMA)) return;
		// 跳过虚空/直接击杀，避免BUG
		if (source.isOf(DamageTypes.OUT_OF_WORLD) || source.isOf(DamageTypes.GENERIC_KILL)) return;
		// 受击 → 重置 15s 抗伤回复计时（任何来源的伤害都重置；主动攻击不打断）
		MancianimaMarkManager.markCombat(sp.getUuid(), sp.getServerWorld().getTime());
		// 仅处理"由其它玩家/生物造成的伤害"（近战、远程、魔法）。
		// 环境伤害（坠落、溺水、岩浆、火焰、窒息、仙人掌、饥饿等）的 attacker 为 null，将不抵挡（但仍会重置回复计时）。
		Entity attacker = source.getAttacker();
		if (!(attacker instanceof LivingEntity) || attacker == sp) return;
		int iframes = PowerUtils.getResourceValue(sp, FormIdentifiers.MANCIANIMA_IFRAMES);
		if (iframes > 0) {
			cir.setReturnValue(false);
			return;
		}
		int resist = PowerUtils.getResourceValue(sp, FormIdentifiers.MANCIANIMA_RESISTANCE);
		if (resist > 0) {
			PowerUtils.setResourceValueAndSync(sp, FormIdentifiers.MANCIANIMA_RESISTANCE, resist - BAL_MANCIANIMA_EXTRA.i("resist_cost", 1));
			PowerUtils.setResourceValueAndSync(sp, FormIdentifiers.MANCIANIMA_IFRAMES, BAL_MANCIANIMA_EXTRA.i("iframes_ticks", 4));
			// 抵抗触发音效：铁砧落地（全场可听见，提示周围玩家）
			sp.getServerWorld().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
					SoundEvents.BLOCK_ANVIL_LAND,
					SoundCategory.PLAYERS, 0.6f, 1.6f);
			cir.setReturnValue(false);
		}
	}

	/**
	 * 恐惧伤害修正：契灵 marker 对其红标受害者 +25%；红标受害者对 marker -25%。
	 * 注入 applyDamage 调用点，可同时访问 DamageSource 和 amount。
	 */
	@ModifyArgs(method = "damage", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;applyDamage(Lnet/minecraft/entity/damage/DamageSource;F)V"))
	private void ssc_addon$mancianimaFearAmount(Args args) {
		LivingEntity self = (LivingEntity) (Object) this;
		DamageSource source = args.get(0);
		// 落日以实际损失为基准，首段已结算红标的攻防倍率。
		if (source == ssca$sunsetBonus) return;
		float amount = args.get(1);
		Entity attacker = source.getAttacker();
		if (attacker == null || attacker.getWorld() != self.getWorld()) return;
		// 攻击方为契灵：不再重置抗伤回复计时（15s 未受击即回复，主动攻击不打断）
		if (attacker instanceof ServerPlayerEntity ap
				&& MancianimaMarkManager.isRedMarkedBy(ap.getUuid(), self.getUuid())) {
			args.set(1, amount * (float) BAL_MANCIANIMA_EXTRA.d("redmark_attacker_mul", 1.25));
			return;
		}
		if (self instanceof ServerPlayerEntity sp
				&& MancianimaMarkManager.isRedMarkedBy(sp.getUuid(), attacker.getUuid())) {
			args.set(1, amount * (float) BAL_MANCIANIMA_EXTRA.d("redmark_victim_mul", 0.75));
		}
	}

	// ============== 吸血蝙蝠 - 血渴值系统 ==============

	/**
	 * 蝙蝠玩家受到/造成伤害时的战斗打点（HEAD）。

	/**
	 * 蝙蝠玩家受到/造成伤害时的战斗打点（HEAD）。
	 * - 攻击方为蝙蝠玩家：标记战斗
	 * - 受害方为蝙蝠玩家：标记战斗
	 * 实际命中累计 +8 走 RETURN 分支（保证伤害真正生效）。
	 */
	@Inject(method = "damage", at = @At("HEAD"))
	private void ssc_addon$batDesmodusCombatHead(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return;
		if (source.getAttacker() instanceof ServerPlayerEntity attacker
				&& FormUtils.isForm(attacker, FormIdentifiers.BAT_DESMODUS)) {
			BatDesmodusBloodThirst.markCombat(attacker);
		}
		if (self instanceof ServerPlayerEntity sp
				&& source.getAttacker() != null && source.getAttacker() != sp
				&& FormUtils.isForm(sp, FormIdentifiers.BAT_DESMODUS)) {
			BatDesmodusBloodThirst.markCombat(sp);
		}
		// 进化使魔战斗打点（受击或主动伤敌）：用于脱战 mana 回复判定，复用契灵的 LAST_COMBAT 计时
		if (source.getAttacker() instanceof ServerPlayerEntity atkFox
				&& FormUtils.isForm(atkFox, FormIdentifiers.UPGRADE_FAMILIAR_FOX)) {
			MancianimaMarkManager.markCombat(atkFox.getUuid(), atkFox.getServerWorld().getTime());
		}
		if (self instanceof ServerPlayerEntity defFox
				&& source.getAttacker() != null && source.getAttacker() != defFox
				&& FormUtils.isForm(defFox, FormIdentifiers.UPGRADE_FAMILIAR_FOX)) {
			MancianimaMarkManager.markCombat(defFox.getUuid(), defFox.getServerWorld().getTime());
		}
	}

	/**
	 * 蝙蝠玩家普攻命中其它生物（伤害真正生效）→ 累计 +8（受白名单与 0.3s 内CD约束）。
	 * 同时承担「造成伤害的吸血效果」：50-75 → 30%、75-100 → 52.5%（原 20%/35%，强化 +50%）。
	 */
	@Inject(method = "damage", at = @At("RETURN"))
	private void ssc_addon$batDesmodusOnHit(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && source.getAttacker() instanceof LivingEntity attacker)
            FruitGarden.hurt((LivingEntity)(Object)this,attacker);
		if (!cir.getReturnValue()) return;
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return;
		if (!(source.getAttacker() instanceof ServerPlayerEntity attacker)) return;
		if (!FormUtils.isForm(attacker, FormIdentifiers.BAT_DESMODUS)) return;
		if (self == attacker) return;

		// 普攻命中：仅近战玩家攻击算（排除魔法 / 间接魔法 / 起爆 AOE 等）
		// 标准玩家近战伤害 source 类型为 player_attack
		boolean isMeleeAttack = source.isOf(DamageTypes.PLAYER_ATTACK);
		if (isMeleeAttack && !BatSkills.isBlade(source)) {
			BatDesmodusBloodThirst.onAttackHit(attacker, self);
		}

		// 吸血：玩家亲手造成的近战 / 起爆 AOE 都吸血（魔法源 + 玩家发起，但排除环境 / 间接伤害）
		if (isMeleeAttack || (source.getSource() == attacker
				&& !source.isOf(DamageTypes.INDIRECT_MAGIC)
				&& !source.isOf(DamageTypes.OUT_OF_WORLD)
				&& !source.isOf(DamageTypes.GENERIC_KILL))) {
			int stage = BatDesmodusBloodThirst.getStage(attacker);
			float lifestealRate = 0f;
			if (stage == 2) lifestealRate = (float) BAL_BAT_BLOOD_THIRST.d("lifesteal_stage2", 0.30);    // 原为 0.20f，强化 +50%
			else if (stage == 3) lifestealRate = (float) BAL_BAT_BLOOD_THIRST.d("lifesteal_stage3", 0.525);   // 原为 0.35f，强化 +50%
			// 嗜血指环：高血渴阶段（已有吸血）额外 +15% 吸血率
			if (lifestealRate > 0f && BatDesmodusBloodThirst.hasBloodlustRing(attacker)) {
				lifestealRate += (float) BAL_BAT_BLOOD_THIRST.d("ring_bonus", 0.15);
			}
			if (lifestealRate > 0f && amount > 0f) {
				attacker.heal(amount * lifestealRate);
			}
		}
	}

	/**
	 * 血渴值阶段对伤害的修正（同时处理 incoming 与 outgoing，复用 applyDamage 调用点）：
	 * - 受害方为蝙蝠玩家 + 0-25 阶段 → 受到伤害 ×0.85（排除虚空 / 直接击杀 / 间接魔法-喷溅滞留药水）
	 * - 攻击方为蝙蝠玩家 + 75-100 阶段 → 造成伤害 ×1.15
	 */
	@ModifyArgs(method = "damage", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;applyDamage(Lnet/minecraft/entity/damage/DamageSource;F)V"))
	private void ssc_addon$batDesmodusDamageScaling(Args args) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return;
		DamageSource source = args.get(0);
		float amount = args.get(1);
		Entity attacker = source.getAttacker();

		// 0-25 阶段：受害方为蝙蝠玩家 → -15%
		if (self instanceof ServerPlayerEntity sp
				&& FormUtils.isForm(sp, FormIdentifiers.BAT_DESMODUS)
				&& !source.isOf(DamageTypes.OUT_OF_WORLD)
				&& !source.isOf(DamageTypes.GENERIC_KILL)
				&& !source.isOf(DamageTypes.INDIRECT_MAGIC)) {
			if (BatDesmodusBloodThirst.getStage(sp) == 0) {
				amount *= (float) BAL_BAT_BLOOD_THIRST.d("stage0_taken_mul", 0.85);
				args.set(1, amount);
			}
		}

		// 75-100 阶段：攻击方为蝙蝠玩家 → +15%（血雾光环等被动伤害不受加成）
		if (attacker instanceof ServerPlayerEntity ap
				&& attacker != self
				&& !BatDesmodusBloodThirst.SUPPRESS_OUTGOING_BUFF.get()
				&& FormUtils.isForm(ap, FormIdentifiers.BAT_DESMODUS)) {
			if (BatDesmodusBloodThirst.getStage(ap) == 3) {
				args.set(1, amount * (float) BAL_BAT_BLOOD_THIRST.d("stage3_out_mul", 1.15));
			}
		}
	}

	// ============== 进化使魔 - 药水伤害减免（magic伤害，按加点梯度） ==============
	/**
	 * 进化使魔受到 magic 伤害（含伤害药水）时，按加点提供与 ssc 使魔一致的药水免伤：
	 * - 解锁 buff_immunity 节点：提供一半免伤（25% 减伤）
	 * - 解锁 alchemy 节点：提供另一半免伤（25% 减伤）
	 * - 两者都解锁：25% + 25% = 50% 减伤（相加，与 ssc 使魔的 50% 药水免伤一致，
	 *   而非两个 0.75 相乘得到的 43.75%）。
	 * 用 Java mixin 而非 Apoli condition，确保严格按加点生效（condition 在 modify_damage_taken 中可能不阻止 modifier）。
	 */
	@ModifyArgs(method = "damage", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;applyDamage(Lnet/minecraft/entity/damage/DamageSource;F)V"))
	private void ssc_addon$upgradeFoxPotionResist(Args args) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getWorld().isClient()) return;
		if (!(self instanceof ServerPlayerEntity sp)) return;
		if (!FormUtils.isForm(sp, FormIdentifiers.UPGRADE_FAMILIAR_FOX)) return;
		DamageSource source = args.get(0);
		// 仅对魔法伤害（含伤害药水）生效
		if (!source.isOf(DamageTypes.MAGIC) && !source.isOf(DamageTypes.INDIRECT_MAGIC)) return;
		// 两个当前有效节点各提供 25% 减伤，相加，齐备时合计 50%。
		float reduction = 0f;
		if (EvolutionTalents.isActive(sp, FamiliarFoxTree.NODE_BUFF_IMMUNITY)) {
			reduction += (float) BAL_UPGRADE_FOX_NODES.d("potion_node_reduction", 0.25);
		}
		if (EvolutionTalents.isActive(sp, FamiliarFoxTree.NODE_ALCHEMY)) {
			reduction += (float) BAL_UPGRADE_FOX_NODES.d("potion_node_reduction", 0.25);
		}
		if (reduction > 0f) {
			float amount = args.get(1);
			args.set(1, amount * (1f - reduction));
		}
	}

	// 两个原版受击分支都在此结算护甲、吸收和生命，早于不死图腾与死亡回调。
	@WrapOperation(method = "damage", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/LivingEntity;applyDamage(Lnet/minecraft/entity/damage/DamageSource;F)V"))
	private void ssca$observeAppliedDamage(LivingEntity victim, DamageSource source, float amount,
			Operation<Void> original, @Share("sunsetDamage") LocalFloatRef bonus) {
		MancianimaBackstab hit = source == ssca$sunsetBonus ? null : MancianimaBackstab.capture(victim, source);
		DreamSpirit dream = DreamSpirit.capture(source, victim);
		float redHealth = dream == null ? 0 : victim.getHealth();
		float before = victim instanceof ServerPlayerEntity ? victim.getHealth() + victim.getAbsorptionAmount() : 0;
        // 此处已经检查过无敌和攻击许可。冥断只结算一次有效生命，保留后续九命、脑果和图腾判断。
        if (NetherSever.executing(source)) {
            victim.getDamageTracker().onDamage(source, victim.getHealth());
            victim.setAbsorptionAmount(0);
            victim.setHealth(0);
        } else {
            original.call(victim, source, SoulFall.exposed(victim) ? amount * 1.3f : amount);
        }
		if (dream != null) dream.afterHit(victim, source, redHealth);
		if (hit != null) bonus.set(hit.finish(victim));
		// 在护甲、抗性和吸收结算后，原版图腾判定前，检查本次实际损失。
		if (!(victim instanceof ServerPlayerEntity player) || before <= player.getHealth() + player.getAbsorptionAmount()) return;
		NovaHunt.recordHit(player, source);
		DreamSpirit.hurt(player, source);
		OrcafisFamily.childHurt(player, source);
		if (player.getHealth() > 0 || player.isRemoved() || source.isOf(DamageTypes.OUT_OF_WORLD)
				|| source.isOf(DamageTypes.GENERIC_KILL)) return;
		if (NovaRescue.saveAlly(player)) return;
		if (!FormUtils.isForm(player, FormIdentifiers.OCELOT_NOVA)) return;
		if (!NineLivesManager.tryRevive(player)) {
			NovaRescue.saveSelf(player);
			return;
		}
		Entity kbSource = source.getSource();
		if (kbSource != null) {
			double kbStrength = BAL_NINE_LIVES_EXTRA.d("revive_knockback", 0.4);
			player.takeKnockback(kbStrength, kbSource.getX() - player.getX(), kbSource.getZ() - player.getZ());
			player.velocityModified = true;
		}
	}

	// 等首段完成后再追加，避免首段重复处理死亡或覆盖追击的伤害来源。
	@Inject(method = "damage", at = @At("RETURN"))
	private void ssca$dealSunsetBonus(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir,
			@Share("sunsetDamage") LocalFloatRef bonus) {
		if (bonus.get() <= 0 || !(source.getAttacker() instanceof ServerPlayerEntity caster)) return;
		LivingEntity victim = (LivingEntity) (Object) this;
		if (!victim.isAlive()) return;
		DamageSource previousBonus = ssca$sunsetBonus;
		ssca$sunsetBonus = SpellDamageSource.of(victim.getDamageSources(), caster);
		try {
			ssca$applySpellBonus(ssca$sunsetBonus, bonus.get());
		} finally {
			ssca$sunsetBonus = previousBonus;
		}
	}

	@Override
	public void ssca$applySpellBonus(DamageSource source, float amount) {
		LivingEntity victim = (LivingEntity) (Object) this;
		int hurtWindow = victim.timeUntilRegen;
		float previousDamage = lastDamageTaken;
		try {
			victim.timeUntilRegen = 0;
			victim.damage(source, amount);
		} finally {
			victim.timeUntilRegen = hurtWindow;
			lastDamageTaken = previousDamage;
		}
	}
}
