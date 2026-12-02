package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 变羊时备份并恢复生物原有的行为和目标选择器。 */
@Mixin(MobEntity.class)
public interface MobEntityGoalAccessor {

	@Accessor("goalSelector")
	GoalSelector ssca$getGoalSelector();

	@Accessor("targetSelector")
	GoalSelector ssca$getTargetSelector();
}
