package dev.mysticarts.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.mysticarts.MysticArts;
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
public abstract class NativeTreeBackground extends PowerTab {
    @Unique private static final ResourceLocation MYSTICARTS$MANDALA = MysticArts.id("textures/gui/mandala_tree.png");
    @Shadow private double scrollX;
    @Shadow private double scrollY;
    @Shadow private boolean centered;

    protected NativeTreeBackground(Minecraft minecraft, PowersScreen screen, PowerTabType type,
                                   int index, IPowerHolder holder) {
        super(minecraft, screen, type, index, holder);
    }

    @Inject(method = "drawContents", at = @At("HEAD"))
    private void mysticarts$startAtFirstRow(GuiGraphics graphics, int x, int y, int mouseX, int mouseY,
                                            float tick, CallbackInfo info) {
        if (!this.centered && mysticarts$isMysticArts()) {
            this.scrollX = 20;
            this.scrollY = 26;
            this.centered = true;
        }
    }

    @Inject(method = "drawContents", at = @At(value = "INVOKE", ordinal = 0,
            target = "Ljava/util/List;iterator()Ljava/util/Iterator;"))
    private void mysticarts$drawShield(GuiGraphics graphics, int x, int y, int mouseX, int mouseY,
                                       float tick, CallbackInfo info) {
        if (!mysticarts$isMysticArts()) return;
        int size = PowersScreen.WINDOW_INSIDE_HEIGHT;
        int left = (PowersScreen.WINDOW_INSIDE_WIDTH - size) / 2;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(MYSTICARTS$MANDALA, left, 0, size, size, 0f, 0f, 256, 256, 256, 256);
        RenderSystem.disableBlend();
    }

    @Unique
    private boolean mysticarts$isMysticArts() {
        return this.powerHolder.getPower().getId().getNamespace().equals(MysticArts.ID);
    }
}
