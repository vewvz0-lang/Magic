package dev.mysticarts.hero.strange;

import dev.doomarts.DoomArts;
import dev.mysticarts.hero.MageScaling;
import dev.mysticarts.item.BookBonuses;
import dev.mysticarts.network.ArtsNetwork;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.threetag.palladium.power.PowerManager;
import net.threetag.palladium.power.SuperpowerUtil;

public final class StrangeProgress {
    static final String DATA = "mysticarts_strange";
    private static final UUID HEALTH_BONUS = UUID.fromString("92ed52ce-8c31-4b0a-9473-18aeea2d0927");
    private static final Spell.School[] SCHOOLS = Spell.School.values();
    public static final int MAX_RANK = 5;
    private static final int MASTER_TIER = 3;
    public static final int DARK_RITUAL_COST = 10;

    final ServerPlayer player;
    final CompoundTag data;

    private StrangeProgress(ServerPlayer player) {
        this.player = player;
        var persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        data = persisted.getCompound(DATA);
        persisted.put(DATA, data);
    }

    public static StrangeProgress of(ServerPlayer player) { return new StrangeProgress(player); }
    public boolean initiated() { return data.getBoolean("Initiated"); }

    public static boolean isInitiated(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG)
                .getCompound(DATA).getBoolean("Initiated");
    }

    public static boolean hasDarkholdInitiation(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG)
                .getCompound(DATA).getBoolean("Darkhold");
    }

    static boolean boundOnlyToDoom(Player player) {
        return DoomArts.isInitiated(player) && !isInitiated(player);
    }
    public boolean dark() { return data.getBoolean("Darkhold"); }
    public int spent() { return data.getInt("Spent"); }
    public int tier() {
        int invested = spent();
        if (data.getBoolean("OperatorMastery") || invested >= 180) return MASTER_TIER;
        return invested >= 90 ? 2 : invested >= 30 ? 1 : 0;
    }
    public static Component tierName(int tier) { return Component.translatable("mysticarts.tier." + tier); }
    public int rank(Spell spell) { return data.getInt(rankKey(spell, null)); }
    public int rank(Stat stat) { return data.getInt(rankKey(null, stat)); }

    static String rankKey(Spell spell, Stat stat) { return spell == null ? "Stat_" + stat.id : "Spell_" + spell.id; }

    static int savedRank(ServerPlayer player, String key) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(DATA).getInt(key);
    }
    public int maximum() {
        return initiated() ? MageScaling.manaCapacity(rank(Stat.ENERGY)) + BookBonuses.extraMana(player) : 100;
    }
    public float energy() { return Mth.clamp(data.getFloat("Energy"), 0, maximum()); }
    public boolean hasSchool(Spell.School school) {
        if (!initiated()) return false;
        return switch (school) {
            case ORDINARY -> true;
            case VISHANTI -> MysticCurios.wearsBook(player, false);
            case DARKHOLD -> dark() && MysticCurios.wearsBook(player, true);
            case AGAMOTTO -> MysticCurios.wearsEye(player);
        };
    }

    boolean canCast(Spell spell) {
        return hasSchool(spell.school) && rank(spell) > 0 && tier() >= spell.tier;
    }

    boolean grant(boolean forbidden) {
        if (boundOnlyToDoom(player)) return false;
        var id = forbidden ? Spell.DARKHOLD : Spell.ORDINARY;
        if (PowerManager.getInstance(player.level()).getPower(id) == null) return false;
        data.putBoolean(forbidden ? "Darkhold" : "Initiated", true);
        if (!forbidden) setEnergy(maximum());
        updateHealth();
        refreshBookPowers();
        return true;
    }

    boolean maxSpells() {
        if (boundOnlyToDoom(player)) return false;
        var powerManager = PowerManager.getInstance(player.level());
        if (powerManager.getPower(Spell.ORDINARY) == null || powerManager.getPower(Spell.VISHANTI) == null
                || powerManager.getPower(Spell.DARKHOLD) == null || powerManager.getPower(Spell.AGAMOTTO) == null) {
            return false;
        }

        boolean firstInitiation = !initiated();
        data.putBoolean("Initiated", true);
        data.putBoolean("Darkhold", true);
        data.putBoolean("OperatorMastery", true);
        for (Spell spell : Spell.values()) data.putInt(rankKey(spell, null), MAX_RANK);
        if (firstInitiation) setEnergy(maximum());
        updateHealth();
        refreshBookPowers();
        ArtsNetwork.sync(player);
        return true;
    }

    void restorePowers() {
        refreshBookPowers();
        updateHealth();
    }

    public static void renounce(ServerPlayer player) {
        if (!isInitiated(player)) return;
        var progress = of(player);
        progress.data.remove("Initiated");
        StrangeSpells.cleanup(player, player.isAlive());
        progress.restorePowers();
        ArtsNetwork.sync(player);
    }

    public boolean unequip(Spell.School school) {
        if (!hasSchool(school) || !MysticCurios.unequipSchool(player, school)) return false;
        if (school == Spell.School.DARKHOLD) player.removeEffect(StrangeContent.DARK_FORM.get());
        StrangeSpells.endUnequippedEffects(player, StrangeSpells.current(player));
        refreshBookPowers();
        BookBonuses.update(player);
        ArtsNetwork.sync(player);
        return true;
    }

    public void refreshBookPowers() {
        var ids = SuperpowerUtil.getSuperpowerIds(player);
        var powerManager = PowerManager.getInstance(player.level());
        List<ResourceLocation> next = null;
        for (var school : SCHOOLS) {
            var id = school.power;
            boolean shouldHave = hasSchool(school) && powerManager.getPower(id) != null;
            if (ids.contains(id) == shouldHave) continue;
            if (next == null) next = new ArrayList<>(ids);
            if (shouldHave) next.add(id);
            else next.remove(id);
        }
        if (next != null) SuperpowerUtil.setSuperpowerIds(player, next);
    }

    boolean canUpgrade(Spell spell, Stat stat, int targetRank) {
        if (!initiated() || player.isSpectator() || !player.isAlive()
                || targetRank < 1 || targetRank > MAX_RANK) return false;
        if (spell != null) {
            if (!hasSchool(spell.school) || tier() < spell.tier || rank(spell) != targetRank - 1) return false;
        } else if (rank(stat) != targetRank - 1) {
            return false;
        }
        return player.experienceLevel >= upgradeCost(targetRank);
    }

    static int upgradeCost(int rank) { return rank * 3; }

    boolean upgrade(Spell spell, Stat stat, int targetRank) {
        if (!canUpgrade(spell, stat, targetRank)) return false;
        int cost = upgradeCost(targetRank);
        if (!spend(cost)) return false;
        int oldTier = tier();
        data.putInt(rankKey(spell, stat), targetRank);
        data.putInt("Spent", spent() + cost);
        updateHealth();
        if (tier() > oldTier) {
            player.displayClientMessage(Component.translatable("mysticarts.message.tier", tierName(tier())), false);
        }
        StrangeContent.play(player.serverLevel(), player.position(), StrangeContent.AWAKEN, .55f, 1.1f);
        ArtsNetwork.sync(player);
        return true;
    }

    boolean canSpend(int cost) {
        if (player.experienceLevel >= cost) return true;
        StrangeEvents.tell(player, "experience", cost);
        return false;
    }

    boolean spend(int cost) {
        if (!canSpend(cost)) return false;
        int before = player.experienceLevel;
        player.giveExperienceLevels(-cost);
        if (player.experienceLevel == before - cost) return true;
        player.setExperienceLevels(before);
        StrangeEvents.tell(player, "payment_changed");
        return false;
    }

    void updateHealth() {
        var attribute = player.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null) return;
        var old = attribute.getModifier(HEALTH_BONUS);
        int bonus = initiated() ? MageScaling.bonusHealth(rank(Stat.HEALTH)) : 0;
        if (old != null && old.getAmount() == bonus) return;
        if (old != null) attribute.removeModifier(HEALTH_BONUS);
        if (bonus > 0) {
            attribute.addTransientModifier(new AttributeModifier(
                    HEALTH_BONUS, "Mystic Arts health", bonus, AttributeModifier.Operation.ADDITION));
        }
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    void setEnergy(float energy) { data.putFloat("Energy", Mth.clamp(energy, 0, maximum())); }
    void useEnergy(float cost) { setEnergy(energy() - cost); }
}
