package dev.doomarts.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.doomarts.DoomArts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.threetag.palladium.client.screen.power.PowerTab;
import net.threetag.palladium.client.screen.power.PowerTabType;
import net.threetag.palladium.client.screen.power.PowersScreen;
import net.threetag.palladium.client.screen.power.TreePowerTab;
import net.threetag.palladium.power.IPowerHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TreePowerTab.class, remap = false)
public abstract class DoomTreeGraphics extends PowerTab {
    @Unique private static final ResourceLocation DOOMARTS_CORE = DoomArts.id("textures/fx/latverian_core.png");
    @Shadow private double scrollX;
    @Shadow private double scrollY;
    @Shadow private boolean centered;

    protected DoomTreeGraphics(Minecraft game, PowersScreen screen, PowerTabType type, int index, IPowerHolder power) {
        super(game, screen, type, index, power);
    }

    @Inject(method = "drawContents", at = @At("HEAD"))
    private void doomarts$firstRow(GuiGraphics graphics, int x, int y, int mouseX, int mouseY,
                                 float tick, CallbackInfo callback) {
        if (!centered && powerHolder.getPower().getId().equals(DoomArts.POWER)) {
            scrollX = 19;
            scrollY = 31;
            centered = true;
        }
    }

    @Inject(method = "drawContents", at = @At(value = "INVOKE", ordinal = 0,
            target = "Ljava/util/List;iterator()Ljava/util/Iterator;"))
    private void doomarts$drawCore(GuiGraphics graphics, int x, int y, int mouseX, int mouseY,
                                  float tick, CallbackInfo callback) {
        if (!powerHolder.getPower().getId().equals(DoomArts.POWER)) return;
        int size = PowersScreen.WINDOW_INSIDE_HEIGHT;
        int left = (PowersScreen.WINDOW_INSIDE_WIDTH - size) / 2;
        RenderSystem.enableBlend();
        graphics.setColor(.29f, .76f, .48f, .17f);
        graphics.blit(DOOMARTS_CORE, left, 0, size, size, 0, 0, 32, 32, 32, 32);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }
}
