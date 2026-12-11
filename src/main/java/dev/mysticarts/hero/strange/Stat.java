package dev.mysticarts.hero.strange;

import java.util.Locale;
import net.minecraft.network.chat.Component;

public enum Stat {
    HEALTH, ENERGY, REGEN, POWER, RANGE, FLIGHT;

    public final String id = name().toLowerCase(Locale.ROOT);
    public Component title() { return Component.translatable("stat.mysticarts." + id); }
    public Component description() { return Component.translatable("stat.mysticarts." + id + ".desc"); }
}
