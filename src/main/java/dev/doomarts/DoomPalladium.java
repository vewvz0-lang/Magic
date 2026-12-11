package dev.doomarts;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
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

final class DoomPalladium {
    private static final DeferredRegister<Ability> ABILITIES =
            DeferredRegister.create(Ability.REGISTRY.getRegistryKey(), DoomArts.NAMESPACE);
    private static final DeferredRegister<ConditionSerializer> CONDITIONS =
            DeferredRegister.create(ConditionSerializer.REGISTRY.getRegistryKey(), DoomArts.NAMESPACE);
    private static final RegistryObject<ConditionSerializer> RANK = CONDITIONS.register("rank", RankSerializer::new);

    private DoomPalladium() {}

    static void register(IEventBus bus) {
        ABILITIES.register("cast", CastAbility::new);
        ABILITIES.register(bus);
        CONDITIONS.register(bus);
    }

    private static final class CastAbility extends Ability {
        @Override public void firstTick(LivingEntity entity, AbilityInstance entry, IPowerHolder holder, boolean enabled) {
            if (enabled && entity instanceof ServerPlayer player) {
                var art = Art.parse(entry.getReference().abilityId());
                int cooldown = DoomSpells.cast(player, art, DoomSpells.Source.PALLADIUM);
                if (cooldown > 0 && !art.held()) entry.startCooldown(player, cooldown);
            }
        }

        @Override public void lastTick(LivingEntity entity, AbilityInstance entry, IPowerHolder holder, boolean enabled) {
            if (entity instanceof ServerPlayer player) {
                var art = Art.parse(entry.getReference().abilityId());
                if (art.held()) {
                    int cooldown = DoomSpells.release(player, art, DoomSpells.Source.PALLADIUM);
                    if (cooldown > 0) entry.startCooldown(player, cooldown);
                }
            }
        }
    }

    private static final class RankSerializer extends ConditionSerializer {
        private static final StringProperty ART = new StringProperty("art");
        private static final IntegerProperty LEVEL = new IntegerProperty("rank");

        RankSerializer() {
            withProperty(ART, "shot");
            withProperty(LEVEL, 1);
        }

        @Override public ConditionEnvironment getContextEnvironment() { return ConditionEnvironment.DATA; }

        @Override public Condition make(JsonObject json) {
            int rank = getProperty(json, LEVEL);
            if (rank < 1 || rank > DoomProgress.MAX_RANK) throw new JsonParseException("Invalid Doom Arts rank " + rank);
            try {
                return new RankPurchase(Art.parse(getProperty(json, ART)), rank);
            } catch (IllegalArgumentException broken) {
                throw new JsonParseException("Unknown Doom Arts ability", broken);
            }
        }
    }

    private static final class RankPurchase extends ExperienceLevelBuyableCondition {
        private final Art art;
        private final int rank;

        RankPurchase(Art art, int rank) {
            super(DoomProgress.upgradeCost(rank), true);
            this.art = art;
            this.rank = rank;
        }

        @Override public List<String> getDependentAbilities() {
            if (rank == 1 && art == Art.OVERDRIVE) return List.of(Art.FLIGHT.id);
            return rank == 1 ? List.of() : List.of(rank == 2 ? art.id : art.id + "_rank_" + (rank - 1));
        }

        @Override public boolean active(DataContext context) {
            var entry = context.get(DataContextType.ABILITY);
            if (entry == null || !(context.getLivingEntity() instanceof ServerPlayer player)) return false;
            boolean owned = DoomProgress.of(player).rank(art) >= rank;
            if (entry.getProperty(BOUGHT) != owned) entry.setUniqueProperty(BOUGHT, owned);
            return owned;
        }

        @Override public boolean isAvailable(LivingEntity entity) {
            return entity instanceof ServerPlayer player && DoomProgress.of(player).canBuy(art, rank);
        }

        @Override public boolean takeFromEntity(LivingEntity entity) {
            return entity instanceof ServerPlayer player && DoomProgress.of(player).purchase(art, rank);
        }

        @Override public ConditionSerializer getSerializer() { return RANK.get(); }
    }
}
