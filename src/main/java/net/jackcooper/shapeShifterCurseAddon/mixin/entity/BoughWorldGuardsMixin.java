package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.BoughStance;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ServerWorld.class)
abstract class BoughWorldGuardsMixin implements BoughStance.GuardWorld {
    @Unique private final BoughStance.Guards ssca$boughGuards = new BoughStance.Guards();

    @Override public BoughStance.Guards ssca$boughGuards() {
        return ssca$boughGuards;
    }
}
