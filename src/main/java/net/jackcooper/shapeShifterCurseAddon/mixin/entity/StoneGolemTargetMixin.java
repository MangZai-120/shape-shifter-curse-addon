package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import java.util.function.Predicate;
import net.jackcooper.shapeShifterCurseAddon.entity.StoneGolemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.passive.GolemEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ActiveTargetGoal.class)
abstract class StoneGolemTargetMixin {
    // Share the original goal's search box, visibility rules and nearest-target selection.
    @WrapOperation(method = "findClosestTarget", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/World;getEntitiesByClass(Ljava/lang/Class;Lnet/minecraft/util/math/Box;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private List<LivingEntity> ssca$includeStoneGolems(World world, Class<? extends LivingEntity> type,
            Box box, Predicate<? super LivingEntity> filter, Operation<List<LivingEntity>> original) {
        if (type != IronGolemEntity.class) return original.call(world, type, box, filter);
        Predicate<GolemEntity> candidates = golem ->
                (golem instanceof IronGolemEntity || golem instanceof StoneGolemEntity) && filter.test(golem);
        return original.call(world, GolemEntity.class, box, candidates);
    }
}
