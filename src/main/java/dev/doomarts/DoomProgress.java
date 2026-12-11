package dev.doomarts;

import dev.mysticarts.hero.strange.MysticCurios;
import dev.mysticarts.hero.strange.StrangeProgress;
import dev.mysticarts.hero.MageScaling;
import dev.mysticarts.item.BookBonuses;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.threetag.palladium.power.PowerManager;
import net.threetag.palladium.power.SuperpowerUtil;

final class DoomProgress {
    static final String STORAGE = "DoomArts";
    private static final String GRIMOIRE_MIGRATED = "GrimoireCurios";
    private static final UUID HEARTS = UUID.fromString("9dd69f5f-620a-4cd7-9a08-4fc40e6f4d71");
    static final int MAX_RANK = 5;
    static final float DAMAGE_MULTIPLIER = 3 * MageScaling.DAMAGE_MULTIPLIER;
    private final ServerPlayer player;
    final CompoundTag data;

    private DoomProgress(ServerPlayer player) {
        this.player = player;
        var persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!player.getPersistentData().contains(Player.PERSISTED_NBT_TAG)) {
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        }
        if (!persisted.contains(STORAGE)) persisted.put(STORAGE, new CompoundTag());
        data = persisted.getCompound(STORAGE);
    }

    static DoomProgress of(ServerPlayer player) { return new DoomProgress(player); }
    boolean initiated() { return data.getBoolean("Initiated") && !boundToStrange(); }

    boolean boundToStrange() {
        // Saves with both initiations keep their Strange school and retain Doom ranks.
        return StrangeProgress.isInitiated(player);
    }
    int rank(Art art) { return Mth.clamp(data.getInt(art.id), 0, MAX_RANK); }
    int maximum() {
        if (!initiated()) return 100;
        return Math.round(1.5f * MageScaling.manaCapacity(rank(Art.STAT_ENERGY))) + BookBonuses.extraMana(player);
    }
    float energy() { return Mth.clamp(data.getFloat("Energy"), 0, maximum()); }
    void energy(float energy) { data.putFloat("Energy", Mth.clamp(energy, 0, maximum())); }

    boolean grant() {
        if (boundToStrange() || PowerManager.getInstance(player.level()).getPower(DoomArts.POWER) == null) return false;
        data.putBoolean("Initiated", true);
        data.putBoolean(GRIMOIRE_MIGRATED, true);
        energy(maximum());
        restore();
        DoomNetwork.sync(player);
        return true;
    }

    void restore() {
        data.remove("Corruption"); // Retired in Doom Arts 1.0.2.
        if (initiated()) {
            if (!SuperpowerUtil.hasSuperpower(player, DoomArts.POWER)) {
                SuperpowerUtil.addSuperpower(player, DoomArts.POWER);
            }
        } else {
            SuperpowerUtil.removeSuperpower(player, DoomArts.POWER);
        }
        updateHealth();
    }

    void reconcileSchool() {
        if (!boundToStrange() || !SuperpowerUtil.hasSuperpower(player, DoomArts.POWER)) return;
        DoomSpells.cleanup(player);
        restore();
        DoomNetwork.sync(player);
    }

    void migrateGrimoire() {
        if (initiated() && !data.getBoolean(GRIMOIRE_MIGRATED) && MysticCurios.migrateLegacyOffhand(player)) {
            data.putBoolean(GRIMOIRE_MIGRATED, true);
        }
    }

    long ready(Art art) { return data.getLong("Cooldown_" + art.id); }
    void cooldown(Art art, long until) { data.putLong("Cooldown_" + art.id, until); }

    static int upgradeCost(int rank) { return rank * 3; }

    boolean canBuy(Art art, int wanted) {
        return initiated() && wanted >= 1 && wanted <= MAX_RANK && rank(art) == wanted - 1
                && (art != Art.OVERDRIVE || rank(Art.FLIGHT) > 0)
                && player.experienceLevel >= upgradeCost(wanted);
    }

    boolean purchase(Art art, int wanted) {
        if (!canBuy(art, wanted)) return false;
        int levels = upgradeCost(wanted);
        int before = player.experienceLevel;
        player.giveExperienceLevels(-levels);
        if (player.experienceLevel != before - levels) {
            player.setExperienceLevels(before);
            return false;
        }
        data.putInt(art.id, wanted);
        if (art == Art.STAT_HEALTH) updateHealth();
        DoomNetwork.sync(player);
        return true;
    }

    void updateHealth() {
        var health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        int bonus = initiated() ? 10 + Math.round(1.5f * MageScaling.bonusHealth(rank(Art.STAT_HEALTH))) : 0;
        var previous = health.getModifier(HEARTS);
        if (previous != null && previous.getAmount() == bonus) return;
        health.removeModifier(HEARTS);
        if (bonus != 0) {
            health.addTransientModifier(new AttributeModifier(HEARTS, "Doom Arts health", bonus,
                    AttributeModifier.Operation.ADDITION));
        }
        player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
    }

    static void message(ServerPlayer player, String code, Object... values) {
        player.displayClientMessage(Component.translatable("message.doomarts." + code, values), true);
    }
}
