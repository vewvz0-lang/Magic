package dev.mysticarts.hero.strange;

import dev.mysticarts.MysticArts;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.threetag.palladium.power.ability.AbilityReference;

public enum Spell {
    SHIELD(School.ORDINARY, 0, 0, 20),
    PORTALS(School.ORDINARY, 1, 22, 80),
    BANDS(School.ORDINARY, 1, 22, 105),
    WHIP(School.ORDINARY, 0, 12, 55),
    SPARKS(School.ORDINARY, 0, 10, 45),
    PUSH(School.ORDINARY, 0, 16, 75),
    LEVITATION(School.ORDINARY, 0, 16, 75),
    MIRROR(School.VISHANTI, 2, 32, 220),
    ASTRAL(School.VISHANTI, 2, 28, 240),
    EYE(School.AGAMOTTO, 2, 34, 300),
    LOOP(School.AGAMOTTO, 3, 48, 400),
    TIME_STOP(School.AGAMOTTO, 3, 57, 1200),
    OBLIVION(School.VISHANTI, 1, 22, 160),
    CLONES(School.VISHANTI, 2, 31, 180),
    HEALING(School.VISHANTI, 1, 40, 165),
    DARK_BEAM(School.DARKHOLD, 0, 18, 75),
    SHADES(School.DARKHOLD, 2, 32, 240),
    SOUL_STEAL(School.DARKHOLD, 1, 26, 115),
    DREAMWALK(School.DARKHOLD, 2, 25, 135),
    DARK_FORM(School.DARKHOLD, 3, 42, 320),
    INSCRIPTION(School.VISHANTI, 0, 45, 0);

    public static final ResourceLocation ORDINARY = School.ORDINARY.power;
    public static final ResourceLocation VISHANTI = School.VISHANTI.power;
    public static final ResourceLocation DARKHOLD = School.DARKHOLD.power;
    public static final ResourceLocation AGAMOTTO = School.AGAMOTTO.power;
    public static final double WARD_OFFSET = 1.54;

    public enum School {
        ORDINARY("sorcerer_supreme"), VISHANTI("vishanti"), DARKHOLD("darkhold"), AGAMOTTO("agamotto");

        final ResourceLocation power;

        School(String path) { power = MysticArts.id("strange/" + path); }
    }

    public final School school;
    public final boolean dark;
    public final int tier, energy, cooldown;
    public final String id;

    Spell(School school, int tier, int energy, int cooldown) {
        this.school = school;
        this.dark = school == School.DARKHOLD;
        this.tier = tier;
        this.energy = energy;
        this.cooldown = cooldown;
        this.id = name().toLowerCase(Locale.ROOT);
    }

    public static Spell byId(String id) {
        for (var spell : values()) if (spell.id.equals(id)) return spell;
        throw new IllegalArgumentException("Unknown Mystic Arts spell " + id);
    }

    public Component title() { return Component.translatable("spell.mysticarts." + id); }
    public Component description() { return Component.translatable("spell.mysticarts." + id + ".desc"); }
    public ResourceLocation icon() {
        return this == INSCRIPTION ? new ResourceLocation("minecraft:textures/item/enchanted_book.png")
                : MysticArts.id("textures/gui/spell/" + id + ".png");
    }
    public AbilityReference reference() { return new AbilityReference(school.power, id); }
}
