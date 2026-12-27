package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.AxolotlTailFlint;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughFire;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.jackcooper.shapeShifterCurseAddon.util.SscIgnitedEntityAccessor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class SscAddonEntityIgnitionMixin implements SscIgnitedEntityAccessor, BoughFire.BurnClock {

	@Unique
	private UUID sscAddon$igniterUuid;

	// Vanilla fire ticks and the fox-fire status effect can have different casters.
	@Unique
	private UUID sscAddon$fireOwner;

	@Unique
	private boolean ssca$halfBurnTick;

	@Override
	public void sscAddon$setFireOwner(UUID owner) {
		sscAddon$fireOwner = owner;
	}

	@Inject(method = "setFireTicks", at = @At("HEAD"))
	private void sscAddon$clearReplacedFire(int ticks, CallbackInfo ci) {
		if (ticks <= 0) ssca$halfBurnTick = false;
		if ((Object)this instanceof ServerPlayerEntity player
				&& (ticks > 0) != (player.getFireTicks() > 0)) {
			AxolotlTailFlint.STATE.get(player).endSelfIgnition(player);
		}
		if (sscAddon$fireOwner != null && (ticks <= 0 || ticks > ((Entity)(Object)this).getFireTicks())) {
			sscAddon$fireOwner = null;
		}
	}

	@Override
	public void sscAddon$setIgniterUuid(UUID uuid) {
		this.sscAddon$igniterUuid = uuid;
	}

	@Override
	public UUID sscAddon$getIgniterUuid() {
		return this.sscAddon$igniterUuid;
	}

	@Inject(method = "writeNbt", at = @At("HEAD"))
	private void injectWriteNbt(NbtCompound nbt, CallbackInfoReturnable<NbtCompound> cir) {
		if (this.sscAddon$igniterUuid != null) {
			nbt.putUuid("SscAddonIgniter", this.sscAddon$igniterUuid);
		}
		if (sscAddon$fireOwner != null) {
			nbt.putUuid("SscAddonFireOwner", sscAddon$fireOwner);
		} else if (sscAddon$igniterUuid != null && ((Entity)(Object)this).getFireTicks() > 0) {
			// Older saves used a shared igniter. Record explicitly when this fire has no owner.
			nbt.putBoolean("SscAddonFireOwner", false);
		}
	}

	@Inject(method = "readNbt", at = @At("HEAD"))
	private void injectReadNbt(NbtCompound nbt, CallbackInfo ci) {
		sscAddon$igniterUuid = nbt.containsUuid("SscAddonIgniter") ? nbt.getUuid("SscAddonIgniter") : null;
		sscAddon$fireOwner = null;
		if (nbt.getShort("Fire") > 0) {
			if (nbt.containsUuid("SscAddonFireOwner")) sscAddon$fireOwner = nbt.getUuid("SscAddonFireOwner");
			else if (!nbt.contains("SscAddonFireOwner")) sscAddon$fireOwner = sscAddon$igniterUuid;
		}
	}

	@ModifyArg(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;damage(Lnet/minecraft/entity/damage/DamageSource;F)Z"), index = 0)
	private DamageSource modifyFireDamageSource(DamageSource source) {
		if (source.isOf(DamageTypes.ON_FIRE)) {
			UUID igniter = sscAddon$fireOwner;
			if (igniter != null) {
				Entity entity = (Entity) (Object) this;
				if (!entity.getWorld().isClient) {
					PlayerEntity player = entity.getWorld().getPlayerByUuid(igniter);
					if (player != null) {
						return new DamageSource(source.getTypeRegistryEntry(), null, player);
					}
				}
			}
		}
		return source;
	}

	/**
	 * 装死（PLAYING_DEAD）期间锁定视角，取消视角输入。（原 SscAddonEntityMixin 合并至此；行为不变。）
	 */
	@Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
	private void ssc_addon$onChangeLookDirectionPlayDead(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
		if ((Object) this instanceof LivingEntity entity && entity.hasStatusEffect(SscAddon.PLAYING_DEAD)) {
			ci.cancel();
		}
	}

	@Override
	public boolean ssca$heldBurnTick() {
		return ssca$halfBurnTick;
	}

	// Slow the countdown itself so fire aspect, lava and spells that set raw ticks all last twice as long.
	@ModifyArg(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;setFireTicks(I)V", ordinal = 1))
	private int ssca$countBurnTick(int next) {
		if (!((Object)this instanceof PlayerEntity player) || !BoughStance.isBough(player)) return next;
		ssca$halfBurnTick = !ssca$halfBurnTick;
		return ssca$halfBurnTick ? next + 1 : next;
	}

	// Vanilla applies damage every 20 ticks. Use elapsed world ticks for this single modulo check.
	@ModifyExpressionValue(method = "baseTick", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;fireTicks:I", opcode = Opcodes.GETFIELD),
			slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;extinguish()V", ordinal = 1),
					to = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;isInLava()Z", ordinal = 0)))
	private int ssca$burnDamageClock(int ticks) {
		return (Object)this instanceof PlayerEntity player && BoughStance.isBough(player)
				? ticks * 2 - (ssca$halfBurnTick ? 1 : 0) : ticks;
	}
}
