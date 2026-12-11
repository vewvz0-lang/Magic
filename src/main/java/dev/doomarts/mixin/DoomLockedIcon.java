package dev.doomarts.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.doomarts.DoomArts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.threetag.palladium.client.screen.power.PowersScreen;
import net.threetag.palladium.client.screen.power.TreeAbilityWidget;
import net.threetag.palladium.power.ability.Ability;
import net.threetag.palladium.power.ability.AbilityInstance;
import net.threetag.palladium.util.context.DataContext;
import net.threetag.palladium.util.icon.TexturedIcon;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TreeAbilityWidget.class, remap = false)
public abstract class DoomLockedIcon {
    @Shadow @Final public AbilityInstance abilityInstance;

    @Inject(method = "drawDisplayIcon", at = @At("HEAD"), cancellable = true)
    private void doomarts$showAbility(Minecraft game, GuiGraphics gui, int x, int y, CallbackInfo callback) {
        var id = abilityInstance.getHolder().getPower().getId();
        if (abilityInstance.isUnlocked() || !id.equals(DoomArts.POWER)
                || !(abilityInstance.getProperty(Ability.ICON) instanceof TexturedIcon icon)) return;
        var iconTexture = icon.texture().getTexture(DataContext.forAbility(game.player, abilityInstance));
        RenderSystem.enableBlend();
        gui.setColor(.60f, .76f, .68f, 1);
        gui.blit(iconTexture, x, y, 16, 16, 0, 0, 32, 32, 32, 32);
        gui.setColor(1, 1, 1, 1);
        gui.blit(PowersScreen.WIDGETS, x + 11, y + 11, 8, 8, 90, 83, 16, 16, 256, 256);
        RenderSystem.disableBlend();
        callback.cancel();
    }
}
