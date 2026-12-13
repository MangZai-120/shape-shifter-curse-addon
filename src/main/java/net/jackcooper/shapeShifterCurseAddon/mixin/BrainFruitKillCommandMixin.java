package net.jackcooper.shapeShifterCurseAddon.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.context.CommandContext;
import java.util.Collection;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitKillSelection;
import net.minecraft.entity.Entity;
import net.minecraft.server.command.KillCommand;
import net.minecraft.server.command.ServerCommandSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KillCommand.class)
abstract class BrainFruitKillCommandMixin {
    @WrapOperation(method = "method_13431", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/command/argument/EntityArgumentType;getEntities(Lcom/mojang/brigadier/context/CommandContext;Ljava/lang/String;)Ljava/util/Collection;"))
    private static Collection<? extends Entity> ssca$selectKillTargets(CommandContext<ServerCommandSource> context,
            String argument, Operation<Collection<? extends Entity>> original) {
        return BrainFruitKillSelection.select(() -> original.call(context, argument));
    }
}
