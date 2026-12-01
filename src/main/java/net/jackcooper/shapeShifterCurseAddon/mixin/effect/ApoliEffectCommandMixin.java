package net.jackcooper.shapeShifterCurseAddon.mixin.effect;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.apace100.apoli.power.factory.action.BlockActions;
import io.github.apace100.apoli.power.factory.action.EntityActions;
import net.jackcooper.shapeShifterCurseAddon.ability.PowerEffectCommands;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({BlockActions.class, EntityActions.class})
abstract class ApoliEffectCommandMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/server/command/CommandManager;executeWithPrefix(Lnet/minecraft/server/command/ServerCommandSource;Ljava/lang/String;)I"))
    private static int ssca$executePowerCommand(CommandManager manager, ServerCommandSource source, String command,
                                                 Operation<Integer> original) {
        return PowerEffectCommands.execute(() -> original.call(manager, source, command));
    }
}
