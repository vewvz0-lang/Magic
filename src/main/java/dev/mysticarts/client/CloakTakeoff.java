package dev.mysticarts.client;

import dev.mysticarts.MysticArts;
import dev.mysticarts.hero.strange.CloakFlight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.threetag.palladium.entity.FlightHandler;
import net.threetag.palladium.entity.PalladiumPlayerExtension;
import net.threetag.palladium.network.SetFlyingStateMessage;

@Mod.EventBusSubscriber(modid = MysticArts.ID, value = Dist.CLIENT)
public final class CloakTakeoff {
    private static LocalPlayer wearer;
    private static int launchWindow;

    private CloakTakeoff() {}

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        var player = Minecraft.getInstance().player;
        if (!(player instanceof PalladiumPlayerExtension extension) || !CloakFlight.armed(player)) {
            wearer = null;
            launchWindow = 0;
            return;
        }
        if (player != wearer) {
            wearer = player;
            launchWindow = 20;
        }
        if (launchWindow == 0) return;
        launchWindow--;

        var flight = extension.palladium$getFlightHandler();
        if (flight.getFlightType().isNotNull() || player.getAbilities().flying) {
            launchWindow = 0;
        } else if (!player.onGround() && !player.isSwimming() && !player.isFallFlying() && !player.isPassenger()) {
            // A server-only activation can arrive before the grounded client has processed takeoff.
            flight.setFlightType(FlightHandler.FlightType.NORMAL);
            new SetFlyingStateMessage(true).send();
            launchWindow = 0;
        }
    }
}
