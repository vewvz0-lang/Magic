package dev.mysticarts.mixin;

import net.threetag.palladium.client.screen.power.PowerTab;
import net.threetag.palladium.power.IPowerHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = PowerTab.class, remap = false)
public interface NativePowerTabHolder {
    @Accessor("powerHolder") IPowerHolder mysticarts$getHolder();
}
