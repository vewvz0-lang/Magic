package dev.mysticarts.client;

import dev.mysticarts.MysticArts;
import dev.mysticarts.hero.strange.StrangeContent;
import dev.mysticarts.hero.strange.TimeStop;
import dev.mysticarts.network.ArtsNetwork;
import dev.mysticarts.network.TimeNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = MysticArts.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ArtsClient {
    static final ModelLayerLocation CLOAK = new ModelLayerLocation(MysticArts.id("strange_cloak"), "main");
    static final ModelLayerLocation EYES = new ModelLayerLocation(MysticArts.id("strange_eyes"), "main");
    static ArtsNetwork.Snapshot progress = ArtsNetwork.Snapshot.EMPTY;

    @SubscribeEvent public static void init(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ArtsNetwork.receiveSnapshots(snapshot -> progress = snapshot);
            ArtsNetwork.receiveInscriptions(menu -> {
                var game = Minecraft.getInstance();
                if (game.player != null && (game.screen == null || game.screen instanceof VishantiWheel)) {
                    game.setScreen(new VishantiWheel(menu));
                }
            });
        });
    }
    @SubscribeEvent public static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(StrangeContent.VISHANTI_SPARK.get(), frames -> new SigilSpark.Provider(frames, false));
        event.registerSpriteSet(StrangeContent.DARKHOLD_SPARK.get(), frames -> new SigilSpark.Provider(frames, false));
        event.registerSpriteSet(StrangeContent.PORTAL_SPARK.get(), frames -> new SigilSpark.Provider(frames, true));
    }
    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CLOAK, StrangePlayerLayer::cloakModel);
        event.registerLayerDefinition(EYES, StrangePlayerLayer::eyeModel);
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(StrangeContent.VESSEL.get(), RitualRenderer::new);
        event.registerEntityRenderer(StrangeContent.ECHO.get(), EchoRenderer::new);
    }
    @SubscribeEvent public static void playerLayer(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            var renderer = event.getSkin(skin);
            if (renderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new StrangePlayerLayer(playerRenderer,
                    event.getEntityModels().bakeLayer(CLOAK), event.getEntityModels().bakeLayer(EYES)));
            }
        }
    }

    @Mod.EventBusSubscriber(modid = MysticArts.ID, value = Dist.CLIENT)
    public static final class Input {
        @SubscribeEvent public static void attack(InputEvent.InteractionKeyMappingTriggered event) {
            if (event.isAttack() && Minecraft.getInstance().screen == null && MagicVisuals.canClosePortal()) {
                event.setCanceled(true);
                ArtsNetwork.requestPortalClose();
            }
        }

        @SubscribeEvent public static void hud(RenderGuiEvent.Post event) {
            var window = event.getWindow();
            MysticHud.render(event.getGuiGraphics(), window.getGuiScaledWidth(), window.getGuiScaledHeight());
        }

        @SubscribeEvent public static void disconnect(ClientPlayerNetworkEvent.LoggingOut event) {
            progress = ArtsNetwork.Snapshot.EMPTY;
            TimeStop.receive(TimeNetwork.Snapshot.EMPTY);
            TimeSoundscape.disconnect();
        }

        @SubscribeEvent public static void hiddenSpirit(RenderPlayerEvent.Pre event) {
            if (event.getEntity().hasEffect(StrangeContent.PROJECTION.get())) event.setCanceled(true);
        }
    }
}
