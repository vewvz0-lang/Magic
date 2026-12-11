package dev.mysticarts.hero.strange;

import dev.mysticarts.MysticArts;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.threetag.palladium.entity.FlightHandler;
import net.threetag.palladium.entity.PalladiumAttributes;
import net.threetag.palladium.entity.PalladiumPlayerExtension;
import net.threetag.palladium.network.SyncFlightStateMessage;

@Mod.EventBusSubscriber(modid = MysticArts.ID)
public final class CloakFlight {
    private static final UUID CLOAK_SPEED = UUID.fromString("0a45a0fd-61b0-4a66-95c6-dce20f2c9466");

    private CloakFlight() {}

    static boolean worn(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).is(StrangeContent.CLOAK.get())
                && !StrangeProgress.boundOnlyToDoom(player);
    }

    static void catchFall(ServerPlayer player) {
        if (player.fallDistance < 5 || player.isPassenger() || player.isFallFlying()
                || player.getDeltaMovement().y >= -.48 || !worn(player)) return;
        var velocity = player.getDeltaMovement();
        player.setDeltaMovement(velocity.x, -.13, velocity.z);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.fallDistance = 0;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 45, 0, false, false));
        catchEffect(player);
    }

    @SubscribeEvent
    public static void preventFallDamage(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !worn(player) || event.getDistance() <= 3) return;
        event.setDamageMultiplier(0);
        catchEffect(player);
    }

    private static void catchEffect(ServerPlayer player) {
        StrangeContent.play(player.serverLevel(), player.position(), StrangeContent.CLOTH, .6f, .95f);
        StrangeFx.sparks(player.serverLevel(), player.position().add(0, .9, 0), false, .2, 4);
    }

    static void launch(ServerPlayer player, SpellSession session) {
        var speed = player.getAttribute(PalladiumAttributes.FLIGHT_SPEED.get());
        var flight = handler(player);
        if (speed == null || flight == null) return;

        var progress = StrangeProgress.of(player);
        double boost = .88 + .074 * progress.rank(Spell.LEVITATION) + .092 * progress.rank(Stat.FLIGHT);
        speed.removeModifier(CLOAK_SPEED);
        speed.addTransientModifier(new AttributeModifier(CLOAK_SPEED, "Cloak of Levitation", boost,
                AttributeModifier.Operation.ADDITION));
        syncSpeed(player, speed);

        session.levitatingBeforeCloak = flight.getFlightType().isLevitation();
        if (player.getAbilities().flying || flight.getFlightType().isNotNull() || player.isSwimming()) return;
        if (player.onGround()) {
            var movement = player.getDeltaMovement();
            player.setDeltaMovement(movement.x, Math.max(movement.y, .78), movement.z);
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
    }

    public static boolean armed(Player player) {
        var speed = player.getAttribute(PalladiumAttributes.FLIGHT_SPEED.get());
        return speed != null && speed.getModifier(CLOAK_SPEED) != null;
    }

    static boolean active(ServerPlayer player) {
        var flight = handler(player);
        return flight != null && flight.getFlightType().isNormal();
    }

    static void release(ServerPlayer player, SpellSession session) {
        removeSpeed(player, session.levitatingBeforeCloak);
        session.levitatingBeforeCloak = false;
    }

    static void recover(ServerPlayer player) {
        removeSpeed(player, false);
    }

    private static void removeSpeed(ServerPlayer player, boolean wasLevitating) {
        var speed = player.getAttribute(PalladiumAttributes.FLIGHT_SPEED.get());
        if (speed == null || speed.getModifier(CLOAK_SPEED) == null) return;

        speed.removeModifier(CLOAK_SPEED);
        syncSpeed(player, speed);
        var flight = handler(player);
        if (flight == null || !flight.getFlightType().isNormal() || speed.getValue() > 0) return;
        var fallback = FlightHandler.getAvailableFlightType(player);
        var restored = wasLevitating ? fallback : FlightHandler.FlightType.NONE;
        flight.setFlightType(restored);
        new SyncFlightStateMessage(player.getId(), restored.isNotNull()).sendToTrackingAndSelf(player);
    }

    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof ServerPlayer wearer) || !(event.getEntity() instanceof ServerPlayer observer)
                || !active(wearer)) return;

        var speed = wearer.getAttribute(PalladiumAttributes.FLIGHT_SPEED.get());
        if (speed != null && speed.getModifier(CLOAK_SPEED) != null) {
            observer.connection.send(new ClientboundUpdateAttributesPacket(wearer.getId(), List.of(speed)));
            new SyncFlightStateMessage(wearer.getId(), true).send(observer);
        }
    }

    private static void syncSpeed(ServerPlayer player, AttributeInstance speed) {
        player.serverLevel().getChunkSource().broadcastAndSend(player,
                new ClientboundUpdateAttributesPacket(player.getId(), List.of(speed)));
    }

    private static FlightHandler handler(ServerPlayer player) {
        return player instanceof PalladiumPlayerExtension extension ? extension.palladium$getFlightHandler() : null;
    }
}
