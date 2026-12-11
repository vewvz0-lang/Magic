package dev.doomarts;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public enum Art {
    SHOT(Kind.TECH, 0, 11),
    LASER(Kind.TECH, 0, 130),
    FLIGHT(Kind.PASSIVE),
    OVERDRIVE(Kind.PASSIVE),
    PROJECTILE_GUARD(Kind.PASSIVE),
    BLAST_GUARD(Kind.PASSIVE),
    LAVA_GUARD(Kind.PASSIVE),
    DROWN_GUARD(Kind.PASSIVE),
    FORCE(Kind.MAGIC, 12, 44),
    TELEKINESIS(Kind.MAGIC, 19, 82),
    RUNE_CIRCLE(Kind.MAGIC, 50, 1500),
    CURSE(Kind.MAGIC, 24, 122),
    HELLFIRE(Kind.MAGIC, 30, 144),
    THRONE(Kind.PASSIVE),
    BLINK(Kind.MAGIC, 21, 105),
    CHAINS(Kind.MAGIC, 29, 168),
    STAT_HEALTH(Kind.STAT),
    STAT_ENERGY(Kind.STAT),
    STAT_POWER(Kind.STAT),
    STAT_RADIUS(Kind.STAT),
    STAT_FLIGHT(Kind.STAT);

    enum Kind { TECH, MAGIC, PASSIVE, STAT }

    public final String id = name().toLowerCase(Locale.ROOT);
    final Kind kind;
    final int energy;
    final int cooldown;

    Art(Kind kind) { this(kind, 0, 0); }
    Art(Kind kind, int energy, int cooldown) {
        this.kind = kind;
        this.energy = energy;
        this.cooldown = cooldown;
    }

    public boolean active() { return kind == Kind.TECH || kind == Kind.MAGIC; }
    public boolean held() { return this == LASER || this == TELEKINESIS; }
    public boolean technical() { return kind == Kind.TECH; }

    static Art parse(String id) { return valueOf(id.toUpperCase(Locale.ROOT)); }
    public Component title() { return Component.translatable("ability.doomarts." + id); }
    public ResourceLocation icon() { return DoomArts.id("textures/gui/art/" + id + ".png"); }
}
