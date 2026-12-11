package dev.mysticarts.mixin;

import dev.mysticarts.hero.strange.TimeStop;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FluidState.class)
public abstract class TimeFluidState {
    @Inject(method = {"randomTick", "m_230562_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$randomTick(Level level, BlockPos pos, RandomSource random, CallbackInfo callback) {
        if (TimeStop.frozen(level, pos)) callback.cancel();
    }
}
