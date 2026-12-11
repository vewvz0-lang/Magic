package dev.doomarts;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

public final class DoomArts {
    // The resource namespace is kept for saves made with the separate Doom Arts mod.
    public static final String NAMESPACE = "doomarts";
    public static final ResourceLocation POWER = id("doctor_doom");

    private DoomArts() {}

    public static void register(IEventBus bus) {
        DoomContent.register(bus);
        DoomPalladium.register(bus);
        DoomNetwork.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, DoomConfig.SPEC, "doomarts-server.toml");
    }

    public static boolean isInitiated(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG)
                .getCompound(DoomProgress.STORAGE).getBoolean("Initiated");
    }

    public static void renounce(ServerPlayer player) {
        if (!isInitiated(player)) return;
        var progress = DoomProgress.of(player);
        progress.data.remove("Initiated");
        DoomSpells.cleanup(player);
        progress.restore();
        DoomNetwork.sync(player);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(NAMESPACE, path);
    }
}
