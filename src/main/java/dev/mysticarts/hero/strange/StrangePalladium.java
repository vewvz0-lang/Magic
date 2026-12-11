package dev.mysticarts.hero.strange;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import dev.mysticarts.MysticArts;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.threetag.palladium.condition.Condition;
import net.threetag.palladium.condition.ConditionEnvironment;
import net.threetag.palladium.condition.ConditionSerializer;
import net.threetag.palladium.condition.ExperienceLevelBuyableCondition;
import net.threetag.palladium.power.IPowerHolder;
import net.threetag.palladium.power.ability.Ability;
import net.threetag.palladium.power.ability.AbilityInstance;
import net.threetag.palladium.util.context.DataContext;
import net.threetag.palladium.util.context.DataContextType;
import net.threetag.palladium.util.property.IntegerProperty;
import net.threetag.palladium.util.property.StringProperty;
import net.threetag.palladiumcore.registry.DeferredRegister;
import net.threetag.palladiumcore.registry.RegistrySupplier;

public final class StrangePalladium {
    private static final DeferredRegister<Ability> ABILITIES =
            DeferredRegister.create(MysticArts.ID, Ability.REGISTRY);
    private static final DeferredRegister<ConditionSerializer> CONDITIONS =
            DeferredRegister.create(MysticArts.ID, ConditionSerializer.REGISTRY);
    private static final RegistrySupplier<ConditionSerializer> RANK =
            CONDITIONS.register("strange_rank", RankSerializer::new);

    public static void register() {
        ABILITIES.register("strange_spell", CastAbility::new);
        ABILITIES.register();
        CONDITIONS.register();
    }

    private static final class CastAbility extends Ability {
        @Override
        public void firstTick(LivingEntity entity, AbilityInstance entry, IPowerHolder holder, boolean enabled) {
            if (enabled && entity instanceof ServerPlayer player) {
                var spell = Spell.byId(entry.getReference().abilityId());
                int cooldown = StrangeSpells.cast(player, spell);
                if (cooldown > 0) entry.startCooldown(player, cooldown);
            }
        }
    }

    private static final class RankSerializer extends ConditionSerializer {
        private static final StringProperty UPGRADE = new StringProperty("upgrade");
        private static final IntegerProperty LEVEL = new IntegerProperty("rank");

        RankSerializer() {
            withProperty(UPGRADE, "shield");
            withProperty(LEVEL, 1);
        }

        @Override
        public ConditionEnvironment getContextEnvironment() { return ConditionEnvironment.DATA; }

        @Override
        public Condition make(JsonObject json) {
            String id = getProperty(json, UPGRADE);
            int rank = getProperty(json, LEVEL);
            if (rank < 1 || rank > StrangeProgress.MAX_RANK) throw new JsonParseException("Invalid spell rank " + rank);

            try {
                if (id.startsWith("stat_")) {
                    Stat stat = Stat.valueOf(id.substring(5).toUpperCase(Locale.ROOT));
                    return new RankPurchase(id, null, stat, rank);
                }
                return new RankPurchase(id, Spell.byId(id), null, rank);
            } catch (IllegalArgumentException e) {
                throw new JsonParseException("Unknown Mystic Arts upgrade " + id, e);
            }
        }
    }

    private static final class RankPurchase extends ExperienceLevelBuyableCondition {
        private final Spell spell;
        private final Stat stat;
        private final int rank;
        private final List<String> parents;
        private final String rankKey;

        RankPurchase(String id, Spell spell, Stat stat, int rank) {
            super(StrangeProgress.upgradeCost(rank), true);
            this.spell = spell;
            this.stat = stat;
            this.rank = rank;
            rankKey = StrangeProgress.rankKey(spell, stat);
            parents = rank == 1 ? List.of() : List.of(rank == 2 ? id : id + "_rank_" + (rank - 1));
        }

        @Override
        public List<String> getDependentAbilities() { return parents; }

        @Override
        public boolean active(DataContext context) {
            var entry = context.get(DataContextType.ABILITY);
            if (entry == null || !(context.getLivingEntity() instanceof ServerPlayer player)) return false;
            // The durable player rank survives removing and re-equipping a Palladium book power.
            boolean bought = StrangeProgress.savedRank(player, rankKey) >= rank;
            if (entry.getProperty(BOUGHT) != bought) entry.setUniqueProperty(BOUGHT, bought);
            return bought;
        }

        @Override
        public boolean isAvailable(LivingEntity entity) {
            return entity instanceof ServerPlayer player && StrangeProgress.of(player).canUpgrade(spell, stat, rank);
        }

        @Override
        public boolean takeFromEntity(LivingEntity entity) {
            return entity instanceof ServerPlayer player && StrangeProgress.of(player).upgrade(spell, stat, rank);
        }

        @Override
        public ConditionSerializer getSerializer() { return RANK.get(); }
    }
}
