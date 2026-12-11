package dev.mysticarts.mixin;

import dev.doomarts.DoomArts;
import dev.mysticarts.hero.strange.Spell;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.threetag.palladium.client.screen.power.PowerTab;
import net.threetag.palladium.client.screen.power.PowersScreen;
import net.threetag.palladium.network.UpdatePowersMessage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = UpdatePowersMessage.class, remap = false)
public abstract class NativeBookPowerSync {
    @Shadow @Final private int entityId;
    @Shadow @Final private List<ResourceLocation> toRemove;
    @Shadow @Final private List<ResourceLocation> toAdd;

    @Inject(method = "handleClient", at = @At("TAIL"))
    private void mysticarts$refreshHeroTabs(CallbackInfo callback) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof PowersScreen screen) || minecraft.player == null
                || minecraft.player.getId() != this.entityId
                || (!mysticarts$containsHeroPower(this.toRemove) && !mysticarts$containsHeroPower(this.toAdd))) return;

        ResourceLocation selected = mysticarts$powerId(screen.selectedTab);
        if (selected != null && this.toRemove.contains(selected)) {
            screen.closeOverlayScreen();
            selected = Spell.ORDINARY;
        }
        screen.resize(minecraft, screen.width, screen.height);
        if (selected == null || selected.equals(mysticarts$powerId(screen.selectedTab))) return;

        for (PowerTab tab : ((NativePowerTabs) screen).mysticarts$getTabs()) {
            if (!selected.equals(mysticarts$powerId(tab))) continue;
            if (screen.selectedTab != null) screen.selectedTab.onClosed();
            screen.selectedTab = tab;
            tab.onOpened();
            return;
        }
    }

    @Unique
    private static boolean mysticarts$containsHeroPower(List<ResourceLocation> powers) {
        return powers.contains(Spell.ORDINARY) || powers.contains(Spell.VISHANTI) || powers.contains(Spell.DARKHOLD)
                || powers.contains(Spell.AGAMOTTO) || powers.contains(DoomArts.POWER);
    }

    @Unique
    private static ResourceLocation mysticarts$powerId(PowerTab tab) {
        return tab == null ? null : ((NativePowerTabHolder) tab).mysticarts$getHolder().getPower().getId();
    }
}
