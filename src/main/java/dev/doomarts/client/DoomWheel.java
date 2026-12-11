package dev.doomarts.client;

import dev.doomarts.Art;
import dev.doomarts.DoomNetwork;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class DoomWheel extends Screen {
    private static final List<Art> ARTS = Arrays.stream(Art.values()).filter(Art::active).toList();
    private Art selected;
    private boolean finished;

    DoomWheel() { super(Component.translatable("key.doomarts.wheel")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void tick() {
        if (!DoomClient.held(DoomClient.WHEEL)) acceptSelection();
    }

    private void acceptSelection() {
        if (finished) return;
        finished = true;
        if (selected != null && DoomClient.status.rank(selected) > 0) DoomNetwork.select(selected);
        onClose();
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && selected != null) {
            acceptSelection();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public boolean keyReleased(int key, int scan, int modifiers) {
        if (DoomClient.WHEEL.matches(key, scan)) {
            acceptSelection();
            return true;
        }
        return super.keyReleased(key, scan, modifiers);
    }

    @Override public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
        gui.fillGradient(0, 0, width, height, 0xA70A2014, 0xD2112119);
        int cx = width / 2;
        int cy = height / 2 - 4;
        int radius = Math.max(42, Math.min(76, Math.min(cx - 28, cy - 24)));
        double step = Math.PI * 2 / ARTS.size();
        double bearing = Math.atan2(mouseY - cy, mouseX - cx) + Math.PI / 2;
        int sector = Math.floorMod((int) Math.round(bearing / step), ARTS.size());
        double distance = Math.hypot(mouseX - cx, mouseY - cy);
        selected = distance >= 25 && distance < radius + 38 ? ARTS.get(sector) : null;
        var data = DoomClient.status;
        for (int index = 0; index < ARTS.size(); index++) {
            Art art = ARTS.get(index);
            double angle = index * step - Math.PI / 2;
            int x = cx + (int) Math.round(Math.cos(angle) * radius);
            int y = cy + (int) Math.round(Math.sin(angle) * radius);
            boolean focus = art == selected;
            boolean ready = data.rank(art) > 0 && data.cooldown(art) == 0;
            int frame = focus ? 0xFF85F8B4 : ready ? 0xFF367352 : 0xFF3C4E46;
            gui.fill(x - 15, y - 15, x + 15, y + 15, focus ? 0xFF295C43 : 0xFF172A22);
            gui.renderOutline(x - 15, y - 15, 30, 30, frame);
            gui.setColor(1, 1, 1, data.rank(art) > 0 ? 1 : .42f);
            gui.blit(art.icon(), x - 12, y - 12, 24, 24, 0, 0, 32, 32, 32, 32);
            gui.setColor(1, 1, 1, 1);
            if (data.cooldown(art) > 0) {
                gui.drawCenteredString(font, String.valueOf((data.cooldown(art) + 19) / 20), x, y + 4, 0xF2FFE9);
            }
        }
        if (selected != null) {
            gui.drawCenteredString(font, selected.title(), cx, cy - 9, 0xDBF9E4);
            Component availability = data.rank(selected) == 0
                    ? Component.translatable("gui.doomarts.locked")
                    : data.cooldown(selected) > 0 ? Component.translatable("gui.doomarts.cooldown",
                    (data.cooldown(selected) + 19) / 20)
                    : data.held() == selected.ordinal() ? Component.translatable("gui.doomarts.held")
                    : Component.translatable("gui.doomarts.release", DoomClient.WHEEL.getTranslatedKeyMessage());
            gui.drawCenteredString(font, availability, cx, cy + 6, 0x87C3A2);
        } else {
            gui.drawCenteredString(font, Component.translatable("power.doomarts.doom"), cx, cy - 7, 0xAFF1CA);
        }
    }
}
