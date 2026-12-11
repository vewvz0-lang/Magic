package dev.mysticarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.mysticarts.MysticArts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;

final class MysticHud {
    private static final ResourceLocation MANDALA = MysticArts.id("textures/gui/mana_mandala.png");
    private static final ResourceLocation CHARGE = MysticArts.id("textures/gui/mana_mandala_charge.png");
    private static final ResourceLocation FONT = MysticArts.id("mana_runes");
    private static final int SIZE = 48;
    private static final int TEXEL_SIZE = 64;
    private static final int SEGMENTS = 32;
    private static final int ATLAS_COLUMNS = 8;
    private static final int ATLAS_ROWS = SEGMENTS / ATLAS_COLUMNS + 1;
    private static final int HOTBAR_HALF_WIDTH = 91;

    private MysticHud() {}

    static void render(GuiGraphics gui, int width, int height) {
        var minecraft = Minecraft.getInstance();
        var mana = ArtsClient.progress;
        if (!mana.initiated() || minecraft.player == null || minecraft.player.isSpectator()
                || minecraft.options.hideGui || (minecraft.screen != null && !(minecraft.screen instanceof ChatScreen))) {
            return;
        }

        int hotbarLeft = width / 2 - HOTBAR_HALF_WIDTH;
        int x = hotbarLeft - SIZE - 7;
        int y = height - SIZE - 3;
        if (x < 4) {
            x = Math.max(4, hotbarLeft);
            int pastHealth = minecraft.gui instanceof ForgeGui forgeGui ? forgeGui.leftHeight : 55;
            y = Math.max(4, height - pastHealth - SIZE - 4);
        }

        float fraction = Mth.clamp(mana.energy() / Math.max(1, mana.maximum()), 0, 1);
        int charged = fraction >= 1 ? SEGMENTS : (int) (fraction * SEGMENTS);
        gui.pose().pushPose();
        gui.pose().translate(0, 0, 200);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        gui.blit(MANDALA, x, y, SIZE, SIZE, 0, 0, TEXEL_SIZE, TEXEL_SIZE, TEXEL_SIZE, TEXEL_SIZE);
        if (charged > 0) {
            int u = charged % ATLAS_COLUMNS * TEXEL_SIZE;
            int v = charged / ATLAS_COLUMNS * TEXEL_SIZE;
            gui.blit(CHARGE, x, y, SIZE, SIZE, u, v, TEXEL_SIZE, TEXEL_SIZE,
                    ATLAS_COLUMNS * TEXEL_SIZE, ATLAS_ROWS * TEXEL_SIZE);
        }
        RenderSystem.disableBlend();

        var font = minecraft.font;
        int center = x + SIZE / 2;
        gui.pose().pushPose();
        gui.pose().translate(center, y + 17, 0);
        gui.pose().scale(.72f, .72f, 1);
        gui.drawCenteredString(font, Component.translatable("mysticarts.hud.energy")
                .withStyle(style -> style.withFont(FONT)), 0, 0, 0xF4BB7C);
        gui.pose().popPose();
        gui.pose().pushPose();
        gui.pose().translate(center, y + 24, 0);
        gui.pose().scale(.87f, .87f, 1);
        gui.drawCenteredString(font, Component.literal((int) mana.energy() + "/" + mana.maximum())
                .withStyle(style -> style.withFont(FONT)), 0, 0, 0xFFF2DC);
        gui.pose().popPose();
        gui.pose().popPose();
        RenderSystem.enableDepthTest();
    }
}
