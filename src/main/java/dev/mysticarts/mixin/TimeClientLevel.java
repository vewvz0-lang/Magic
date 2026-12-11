package dev.mysticarts.mixin;

import dev.mysticarts.hero.strange.TimeStop;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class TimeClientLevel {
    @Inject(method = {"tickNonPassenger", "m_104639_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$tickEntity(Entity entity, CallbackInfo callback) {
        if (TimeStop.frozen(entity)) {
            entity.setOldPosAndRot();
            callback.cancel();
        }
    }

    @Inject(method = {"tickPassenger", "m_104641_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$tickRider(Entity vehicle, Entity rider, CallbackInfo callback) {
        if (TimeStop.frozen(rider)) {
            rider.setOldPosAndRot();
            callback.cancel();
        }
    }
}
