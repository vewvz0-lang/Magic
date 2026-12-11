package dev.doomarts.mixin;

import dev.doomarts.client.DoomClient;
import net.minecraft.client.KeyboardHandler;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class DoomKeyboard {
    @Inject(method = {"keyPress", "m_90893_"}, remap = false, at = @At("HEAD"), cancellable = true)
    private void doomarts$openWheel(long window, int key, int scanCode, int action, int modifiers, CallbackInfo callback) {
        if (action == GLFW.GLFW_PRESS && DoomClient.openWheel(window, key, scanCode)) callback.cancel();
    }
}
