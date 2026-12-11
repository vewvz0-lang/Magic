package dev.doomarts.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.doomarts.DoomContent;
import dev.doomarts.DoomNetwork;
import dev.doomarts.DoomSuit;
import dev.mysticarts.MysticArts;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = MysticArts.ID, value = Dist.CLIENT)
public final class DoomClient {
    static final KeyMapping WHEEL = new KeyMapping("key.doomarts.wheel", GLFW.GLFW_KEY_R, "key.categories.doomarts");
    static DoomNetwork.Status status = DoomNetwork.Status.EMPTY;
    private static boolean steering;
    private static int steeringTicks;

    private DoomClient() {}

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        DoomVisuals.update();
        var game = Minecraft.getInstance();
        if (game.player == null || !status.initiated()) return;
        if (game.screen == null && WHEEL.consumeClick()) {
            game.setScreen(new DoomWheel());
        }
        boolean boost = mayBoost(game) && Screen.hasControlDown() && game.screen == null;
        if (boost != steering || (boost && ++steeringTicks >= 5)) {
            steering = boost;
            steeringTicks = 0;
            DoomNetwork.flight(boost, 0);
        }
    }

    @SubscribeEvent public static void wheel(InputEvent.MouseScrollingEvent event) {
        var game = Minecraft.getInstance();
        if (mayBoost(game) && game.screen == null && Screen.hasControlDown() && event.getScrollDelta() != 0) {
            event.setCanceled(true);
            DoomNetwork.flight(true, event.getScrollDelta() > 0 ? 1 : -1);
        }
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        status = DoomNetwork.Status.EMPTY;
        steering = false;
        steeringTicks = 0;
    }

    @SubscribeEvent public static void effects(RenderLevelStageEvent event) { DoomVisuals.render(event); }

    public static boolean openWheel(long window, int key, int scan) {
        var game = Minecraft.getInstance();
        if (window != game.getWindow().getWindow() || game.player == null || !status.initiated()
                || game.screen != null || !WHEEL.matches(key, scan)) return false;
        game.setScreen(new DoomWheel());
        return true;
    }

    static boolean held(KeyMapping mapping) {
        var input = mapping.getKey();
        long handle = Minecraft.getInstance().getWindow().getWindow();
        if (input.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(handle, input.getValue()) == GLFW.GLFW_PRESS;
        }
        return InputConstants.isKeyDown(handle, input.getValue());
    }

    private static boolean mayBoost(Minecraft game) {
        return game.player != null && status.initiated() && game.player.getAbilities().flying && DoomSuit.wornBy(game.player);
    }

    @Mod.EventBusSubscriber(modid = MysticArts.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent public static void init(FMLClientSetupEvent event) {
            event.enqueueWork(() -> DoomNetwork.client(message -> status = message, DoomVisuals::accept));
        }

        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event) {
            event.register(WHEEL);
        }

        @SubscribeEvent public static void overlay(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("mystic_energy", (forgeGui, graphics, partial, width, height) -> {
                boolean boost = status.boost() || (mayBoost(Minecraft.getInstance()) && Screen.hasControlDown());
                DoomHud.render(forgeGui, graphics, width, height, status, boost);
            });
        }

        @SubscribeEvent public static void particles(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(DoomContent.SPARK.get(), frames -> new LatverianSpark.Provider(frames, false));
            event.registerSpriteSet(DoomContent.SHARD.get(), frames -> new LatverianSpark.Provider(frames, true));
        }

        @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(DoomContent.BOLT.get(), DoomModels.BoltRenderer::new);
            event.registerBlockEntityRenderer(DoomContent.OFFERING.get(), DoomModels.AltarRenderer::new);
        }

    }
}
