package net.jackcooper.shapeShifterCurseAddon.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.jackcooper.shapeShifterCurseAddon.client.particle.AsyncParticleCompatibility;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleTextureSheet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;
import java.util.Set;

/** Async rendering maintains its own sync sets; mirror the normal queue's temporary translucent routing. */
@Pseudo
@Mixin(targets = "fabric.fun.qu_an.minecraft.asyncparticles.client.particle.AsyncRenderBehavior", remap = false)
public abstract class AsyncParticleSyncBatchMixin {
    @Shadow @Final private Map<ParticleTextureSheet, Set<Particle>> SYNC_PARTICLES;

    @ModifyReturnValue(method = "getSync", at = @At("RETURN"), require = 0)
    private Set<Particle> ssca$syncBatch(Set<Particle> original, ParticleTextureSheet sheet) {
        return AsyncParticleCompatibility.syncBatch(SYNC_PARTICLES, sheet, original);
    }
}
