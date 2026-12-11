package dev.mysticarts.mixin;

import java.util.List;
import net.threetag.palladium.client.screen.power.PowerTab;
import net.threetag.palladium.client.screen.power.PowersScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = PowersScreen.class, remap = false)
public interface NativePowerTabs {
    @Accessor("tabs") List<PowerTab> mysticarts$getTabs();
}
