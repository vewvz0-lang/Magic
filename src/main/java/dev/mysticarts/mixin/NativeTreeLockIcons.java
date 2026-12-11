package dev.mysticarts.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.mysticarts.MysticArts;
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
public abstract class NativeTreeLockIcons {
    @Shadow @Final public AbilityInstance abilityInstance;

    @Inject(method = "drawDisplayIcon", at = @At("HEAD"), cancellable = true)
    private void mysticarts$drawLockedIcon(Minecraft minecraft, GuiGraphics graphics, int x, int y,
                                            CallbackInfo callback) {
        var power = this.abilityInstance.getHolder().getPower().getId();
        if (this.abilityInstance.isUnlocked() || !power.getNamespace().equals(MysticArts.ID)
                || !power.getPath().startsWith("strange/")
                || !(this.abilityInstance.getProperty(Ability.ICON) instanceof TexturedIcon icon)) return;

        var context = DataContext.forAbility(minecraft.player, this.abilityInstance);
        var texture = icon.texture().getTexture(context);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(.80f, .77f, .75f, 1f);
        graphics.blit(texture, x, y, 16, 16, 0f, 0f, 16, 16, 16, 16);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        graphics.blit(PowersScreen.WIDGETS, x + 11, y + 11, 8, 8, 90f, 83f, 16, 16, 256, 256);
        RenderSystem.disableBlend();
        callback.cancel();
    }
}
