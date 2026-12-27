package net.jackcooper.shapeShifterCurseAddon.mixin.player;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Optional;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabyCombat;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisEscort;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.jackcooper.shapeShifterCurseAddon.block.OrcafisBedBlock;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.minecraft.block.BedBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
abstract class OrcafisBabyPlayerMixin extends LivingEntity {
    protected OrcafisBabyPlayerMixin(EntityType<? extends LivingEntity> type, World world) {
        super(type, world);
    }

    // Fabric's wake-up event only runs when leaving sleep. Death uses a separate vanilla bed check.
    @Inject(method = "findRespawnPosition", at = @At("HEAD"), cancellable = true)
    private static void ssca$orcafisBedSpawn(ServerWorld world, BlockPos pos, float angle, boolean forced, boolean alive,
                                            CallbackInfoReturnable<Optional<Vec3d>> cir) {
        if (world.getBlockState(pos).getBlock() instanceof OrcafisBedBlock && BedBlock.isBedWorking(world)) {
            cir.setReturnValue(OrcafisBedBlock.wakeUpPosition(world, pos));
        }
    }

    @ModifyVariable(method = "travel", at = @At("HEAD"), argsOnly = true)
    private Vec3d ssca$surf(Vec3d input) {
        PlayerEntity player = (PlayerEntity)(Object)this;
        if (!player.isLogicalSideForUpdatingMovement()) return input;
        if (OrcafisIncubation.active(player)) return OrcafisIncubation.KEY.get(player).travel(input);
        return OrcafisBabySkills.travel(player, input, jumping);
    }

    // Check after difficulty scaling, before the hurt timer, armor wear and on-hit effects.
    @WrapOperation(method = "damage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;damage(Lnet/minecraft/entity/damage/DamageSource;F)Z"))
    private boolean ssca$waveGuard(PlayerEntity player, DamageSource source, float amount, Operation<Boolean> hit) {
        float remaining = OrcafisBabyCombat.waveGuard(player, source, amount);
        return remaining > 0 && hit.call(player, source, remaining);
    }

    // 原版刚结算完护甲、抗性及保护附魔，下一步才扣吸收值。
    @ModifyExpressionValue(method = "applyDamage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerEntity;modifyAppliedDamage(Lnet/minecraft/entity/damage/DamageSource;F)F"))
    private float ssca$escort(float damage, DamageSource source, float amount) {
        return (Object)this instanceof ServerPlayerEntity player ? OrcafisEscort.protect(player, source, damage) : damage;
    }

    // 只有乘客主动下背时择岸，不对换形、强制卸客、死亡或断线选点。
    @WrapOperation(method = "tickRiding", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerEntity;stopRiding()V"))
    private void ssca$landfall(PlayerEntity rider, Operation<Void> dismount) {
        World world = rider.getWorld();
        Vec3d shore = rider instanceof ServerPlayerEntity player ? OrcafisEscort.shore(player) : null;
        dismount.call(rider);
        if (shore == null || rider.getWorld() != world || rider.hasVehicle() || !rider.isAlive()) return;
        // EntityTrackerEntry 同步离座时会把最终位置发送给乘客。
        rider.setPosition(shore);
        rider.onLanding();
        rider.setVelocity(Vec3d.ZERO);
        rider.velocityModified = true;
    }

    // Fabric ALLOW_DAMAGE sees raw damage. Here vanilla has already applied armor, resistance and absorption.
    @ModifyVariable(method = "applyDamage", argsOnly = true, ordinal = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/damage/DamageSource;getExhaustion()F"))
    private float ssca$leaveForSwallow(float damage, DamageSource source, float amount) {
        return (Object) this instanceof ServerPlayerEntity player
                ? OrcafisIncubation.limitDamage(player, source, damage) : damage;
    }

    // Vanilla must first resolve the fall and any death or revival it caused.
    @Inject(method = "handleFallDamage", at = @At("RETURN"))
    private void ssca$crashDown(float distance, float multiplier, DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (distance >= 5 && (Object)this instanceof ServerPlayerEntity player && OrcafisBabyForm.is(player)) {
            OrcafisBabyCombat.land(player, distance);
        }
    }
}
