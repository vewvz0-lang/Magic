package dev.mysticarts.client;

import dev.mysticarts.hero.strange.Spell;
import dev.mysticarts.hero.strange.VishantiCharm;
import dev.mysticarts.network.ArtsNetwork;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class VishantiWheel extends Screen {
    private static final VishantiCharm[] CHARMS = VishantiCharm.values();
    private final ArtsNetwork.InscriptionMenu menu;
    private final ItemStack[] books = new ItemStack[CHARMS.length];
    private final int[] levels = new int[CHARMS.length];
    private final int[] xs = new int[CHARMS.length];
    private final int[] ys = new int[CHARMS.length];
    private int halfSize;

    VishantiWheel(ArtsNetwork.InscriptionMenu menu) {
        super(Spell.INSCRIPTION.title());
        this.menu = menu;
        for (int i = 0; i < CHARMS.length; i++) {
            levels[i] = CHARMS[i].nextLevel(menu.preview(), menu.rank());
            books[i] = CHARMS[i].book(Math.max(1, levels[i]));
        }
    }

    @Override protected void init() {
        int radius = Math.max(33, Math.min(83, (Math.min(width, height) - 36) / 2));
        halfSize = radius < 46 ? 10 : 13;
        for (int i = 0; i < CHARMS.length; i++) {
            double angle = Math.PI * 2 * i / CHARMS.length - Math.PI / 2;
            xs[i] = width / 2 + (int) Math.round(Math.cos(angle) * radius);
            ys[i] = height / 2 + (int) Math.round(Math.sin(angle) * radius);
        }
    }

    @Override public boolean isPauseScreen() { return false; }

    private int hovered(double x, double y) {
        for (int i = 0; i < CHARMS.length; i++) {
            if (Math.abs(x - xs[i]) < halfSize && Math.abs(y - ys[i]) < halfSize) return i;
        }
        return -1;
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        int index = hovered(x, y);
        if (button != 0 || index < 0) return super.mouseClicked(x, y, button);
        if (levels[index] > 0) {
            ArtsNetwork.chooseInscription(menu.token(), index);
            onClose();
        }
        return true;
    }

    @Override public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        gui.fillGradient(0, 0, width, height, 0xBC191123, 0xE815101B);
        int hovered = hovered(mouseX, mouseY);
        for (int i = 0; i < CHARMS.length; i++) {
            int x = xs[i], y = ys[i];
            boolean eligible = levels[i] > 0;
            int frame = i == hovered ? 0xFFF9D991 : eligible ? 0xFFAE8B54 : 0xFF65596B;
            gui.fill(x - halfSize, y - halfSize, x + halfSize, y + halfSize,
                    eligible ? 0xFF42304F : 0xFF29232E);
            gui.renderOutline(x - halfSize, y - halfSize, halfSize * 2, halfSize * 2, frame);
            gui.renderItem(books[i], x - 8, y - 8);
        }
        int centerX = width / 2, centerY = height / 2;
        if (halfSize > 10) {
            gui.drawCenteredString(font, title, centerX, centerY - 17, 0xFFF9D991);
            String item = font.plainSubstrByWidth(menu.preview().getHoverName().getString(), 120);
            gui.drawCenteredString(font, item, centerX, centerY - 3, 0xFFEEE2F3);
            gui.drawCenteredString(font, Component.translatable("mysticarts.inscription.cost", Spell.INSCRIPTION.energy),
                    centerX, centerY + 11, 0xFFCBB4D5);
        }
        if (hovered >= 0) {
            int level = levels[hovered];
            Component detail = level > 0
                    ? Component.translatable("mysticarts.inscription.apply", Spell.INSCRIPTION.energy)
                    : Component.translatable("mysticarts.inscription.unavailable");
            gui.renderTooltip(font, List.of(CHARMS[hovered].name(Math.max(level, 1)),
                    detail.copy().withStyle(ChatFormatting.GRAY)), Optional.empty(), mouseX, mouseY);
        }
    }
}
