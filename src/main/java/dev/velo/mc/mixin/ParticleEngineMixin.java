package dev.velo.mc.mixin;

import dev.velo.mc.Particles;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stops particles being created while FPS Boost or No Particles is on. */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true, require = 0)
    private void veloclient$skip(CallbackInfoReturnable<Particle> cir) {
        if (Particles.hidden()) cir.setReturnValue(null);
    }
}
