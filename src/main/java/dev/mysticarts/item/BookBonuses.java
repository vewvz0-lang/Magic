package dev.mysticarts.item;

import dev.doomarts.DoomArts;
import dev.mysticarts.MysticArts;
import dev.mysticarts.hero.strange.MysticCurios;
import dev.mysticarts.hero.strange.StrangeContent;
import dev.mysticarts.hero.strange.StrangeProgress;
import dev.mysticarts.item.GrimoireItem.Kind;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MysticArts.ID)
public final class BookBonuses {
    private static final UUID DARKHOLD_HEALTH = UUID.fromString("b384ea6a-b710-431d-b113-83d443574454");
    private static final int DARKHOLD_VITALITY = 12;
    private static final int VISHANTI_MANA = 120;
    private static final int VISHANTI_STRENGTH_LEVEL = 3;

    private BookBonuses() {}

    private static boolean initiated(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator()
                && (StrangeProgress.isInitiated(player) || DoomArts.isInitiated(player));
    }

    private static Kind equipped(ServerPlayer player) {
        var book = MysticCurios.equippedBook(player);
        if (book == Kind.DARKHOLD && StrangeProgress.isInitiated(player)
                && !StrangeProgress.hasDarkholdInitiation(player)) return null;
        return book;
    }

    private static Kind active(ServerPlayer player) {
        return initiated(player) ? equipped(player) : null;
    }

    public static int extraMana(ServerPlayer player) {
        return active(player) == Kind.VISHANTI ? VISHANTI_MANA : 0;
    }

    public static float manaPerTick(ServerPlayer player) {
        var book = active(player);
        if (book == Kind.DARKHOLD) return .45f;
        return book == Kind.VISHANTI ? .30f : 0;
    }

    public static float spellPower(ServerPlayer player) {
        var book = active(player);
        if (book == Kind.DARKHOLD) return 1.60f;
        return book == Kind.VISHANTI ? 1.25f : 1;
    }

    public static void tick(ServerPlayer player) {
        boolean initiated = initiated(player);
        var book = initiated ? equipped(player) : null;
        apply(player, book);
        if (!initiated || player.getHealth() >= player.getMaxHealth()) return;
        float recovery = player.tickCount % 40 == 0 ? 1 : 0;
        if (book == Kind.DARKHOLD && player.tickCount % 20 == 0) recovery += 1;
        if (book == Kind.VISHANTI && player.tickCount % 50 == 0) recovery += 1.5f;
        if (recovery > 0) player.heal(recovery);
    }

    public static void update(ServerPlayer player) {
        apply(player, active(player));
    }

    private static void apply(ServerPlayer player, Kind book) {
        var health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            var bonus = health.getModifier(DARKHOLD_HEALTH);
            if (book == Kind.DARKHOLD && (bonus == null || bonus.getAmount() != DARKHOLD_VITALITY)) {
                health.removeModifier(DARKHOLD_HEALTH);
                health.addTransientModifier(new AttributeModifier(DARKHOLD_HEALTH, "Darkhold vitality", DARKHOLD_VITALITY,
                        AttributeModifier.Operation.ADDITION));
            } else if (book != Kind.DARKHOLD && bonus != null) {
                health.removeModifier(DARKHOLD_HEALTH);
                if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
            }
        }
        var effect = StrangeContent.VISHANTI_STRENGTH.get();
        var current = player.getEffect(effect);
        var potion = player.getEffect(MobEffects.DAMAGE_BOOST);
        int remainingStrength = VISHANTI_STRENGTH_LEVEL - (potion == null ? 0 : potion.getAmplifier() + 1);
        int amplifier = remainingStrength - 1;
        if (book == Kind.VISHANTI && remainingStrength > 0) {
            if (current != null && current.getAmplifier() != amplifier) {
                player.removeEffect(effect);
                current = null;
            }
            if (current == null || current.getDuration() <= 20) {
                player.addEffect(new MobEffectInstance(effect, 40, amplifier, true, false, true));
            }
        } else if (current != null) {
            player.removeEffect(effect);
        }
        if (book == Kind.DARKHOLD && player.isOnFire()) player.clearFire();
    }

    @SubscribeEvent
    public static void protectFromFire(LivingAttackEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_FIRE) && event.getEntity() instanceof ServerPlayer player
                && active(player) == Kind.DARKHOLD) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void bookArmor(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        var book = active(player);
        if (book == Kind.VISHANTI) event.setAmount(event.getAmount() * .72f);
        else if (book == Kind.DARKHOLD) event.setAmount(event.getAmount() * .82f);
    }
}
