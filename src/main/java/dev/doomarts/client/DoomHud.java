package dev.doomarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.doomarts.Art;
import dev.doomarts.DoomArts;
import dev.doomarts.DoomNetwork.Status;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.client.gui.overlay.ForgeGui;

final class DoomHud {
    private static final ResourceLocation PLATE = DoomArts.id("textures/gui/mana_seal.png");
    private static final ResourceLocation CHARGE = DoomArts.id("textures/gui/mana_seal_charge.png");
    private static final ResourceLocation FONT = DoomArts.id("mana_runes");
    private static final int SIZE = 48;
    private static final int TILE = 64;
    private static final int STEPS = 32;
    private static final int COLUMNS = 8;
    private static final int ROWS = STEPS / COLUMNS + 1;

    private DoomHud() {}

    static void render(ForgeGui forgeGui, GuiGraphics gui, int width, int height, Status mana, boolean boost) {
        var game = Minecraft.getInstance();
        var player = game.player;
        if (!mana.initiated() || player == null || player.isSpectator() || game.options.hideGui
                || (game.screen != null && !(game.screen instanceof ChatScreen))) return;

        int hotbarLeft = width / 2 - 91;
        int besideHotbar = hotbarLeft - SIZE - 7;
        boolean offhandOnLeft = !player.getOffhandItem().isEmpty() && player.getMainArm() == HumanoidArm.RIGHT;
        int x = besideHotbar;
        int y = height - SIZE - 3;
        if (besideHotbar < 4) {
            x = Math.max(4, hotbarLeft);
            y = height - forgeGui.leftHeight - SIZE - 4;
        } else if (offhandOnLeft) {
            y -= 24;
        }
        y = Mth.clamp(y, boost ? 17 : 4, Math.max(boost ? 17 : 4, height - SIZE));

        gui.pose().pushPose();
        gui.pose().translate(0, 0, 200);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.blit(PLATE, x, y, SIZE, SIZE, 0, 0, TILE, TILE, TILE, TILE);
        float charge = Mth.clamp(mana.energy() / Math.max(1, mana.maximum()), 0, 1);
        int segments = Mth.floor(charge * STEPS);
        if (segments > 0) {
            gui.blit(CHARGE, x, y, SIZE, SIZE, segments % COLUMNS * TILE, segments / COLUMNS * TILE,
                    TILE, TILE, COLUMNS * TILE, ROWS * TILE);
        }

        var font = game.font;
        int center = x + SIZE / 2;
        label(gui, font, Component.translatable("gui.doomarts.mana"), center, y + 17, .73f, 0x7CE6AB);
        label(gui, font, Component.literal(Mth.floor(mana.energy()) + "/" + mana.maximum()),
                center, y + 24, .86f, 0xE0FFEB);

        if (boost) overdrive(gui, font, x, y - 15, mana.speed());
        RenderSystem.disableBlend();
        gui.pose().popPose();
        RenderSystem.enableDepthTest();
    }

    private static void label(GuiGraphics gui, net.minecraft.client.gui.Font font, Component label,
                              int x, int y, float scale, int color) {
        gui.pose().pushPose();
        gui.pose().translate(x, y, 0);
        gui.pose().scale(scale, scale, 1);
        gui.drawCenteredString(font, label.copy().withStyle(style -> style.withFont(FONT)), 0, 0, color);
        gui.pose().popPose();
    }

    private static void overdrive(GuiGraphics gui, net.minecraft.client.gui.Font font, int x, int y, int speed) {
        gui.fill(x + 2, y, x + SIZE - 2, y + 13, 0xE8152820);
        gui.renderOutline(x + 2, y, SIZE - 4, 13, 0xFF466B56);
        gui.blit(Art.OVERDRIVE.icon(), x + 5, y + 1, 9, 9, 0, 0, 32, 32, 32, 32);
        label(gui, font, Component.literal(speed + "/10"), x + 29, y + 2, .71f, 0xD7FFE6);
        for (int step = 0; step < 10; step++) {
            int tick = x + 5 + 4 * step;
            gui.fill(tick, y + 10, tick + 2, y + 11, step < speed ? 0xFF67E6A0 : 0xFF304C3F);
        }
    }
}
