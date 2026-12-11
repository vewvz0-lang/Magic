package dev.mysticarts.mixin;

import dev.mysticarts.hero.strange.TimeStop;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
public abstract class TimeParticles {
    @Inject(method = {"tickParticle", "m_107393_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$tickParticle(Particle particle, CallbackInfo callback) {
        if (!TimeStop.clientFieldActive()) return;
        var pos = particle.getBoundingBox().getCenter();
        if (TimeStop.frozen(Minecraft.getInstance().level, pos.x, pos.y, pos.z)) callback.cancel();
    }
}
