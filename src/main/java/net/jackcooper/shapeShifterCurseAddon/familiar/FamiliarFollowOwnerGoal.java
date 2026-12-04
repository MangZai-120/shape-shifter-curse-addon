package net.jackcooper.shapeShifterCurseAddon.familiar;

import net.jackcooper.shapeShifterCurseAddon.entity.TamedFamiliarEntity;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Movement;
import net.jackcooper.shapeShifterCurseAddon.familiar.FamiliarSettings.Posture;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.FollowOwnerGoal;

/** Let vanilla's wolf follow goal run when the companion is free to follow its owner. */
public final class FamiliarFollowOwnerGoal extends FollowOwnerGoal {
    static final int START_DISTANCE = 10;
    private final TamedFamiliarEntity fox;

    public FamiliarFollowOwnerGoal(TamedFamiliarEntity fox) {
        super(fox, 1.0, START_DISTANCE, 2.0f, false);
        this.fox = fox;
    }

    private boolean canFollow() {
        LivingEntity owner = fox.getOwner();
        return fox.companion().movement() == Movement.FOLLOW && !fox.companion().resting()
                && fox.getTarget() == null && owner != null && owner.isAlive() && !owner.isSpectator();
    }

    @Override public boolean canStart() { return canFollow() && super.canStart(); }
    @Override public boolean shouldContinue() { return canFollow() && super.shouldContinue(); }

    @Override public void start() {
        fox.setPosture(Posture.STANDING);
        super.start();
    }
}
