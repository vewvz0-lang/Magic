package dev.mysticarts.mixin;

import dev.mysticarts.hero.strange.TimeStop;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class TimeServerPlayer {
    @Inject(method = {"doTick", "m_9240_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$tickPlayer(CallbackInfo callback) {
        if (TimeStop.frozen((ServerPlayer) (Object) this)) callback.cancel();
    }
}
