package dev.mysticarts;

import dev.doomarts.DoomArts;
import dev.mysticarts.hero.strange.StrangeContent;
import dev.mysticarts.hero.strange.StrangeEvents;
import dev.mysticarts.hero.strange.StrangePalladium;
import dev.mysticarts.network.ArtsNetwork;
import dev.mysticarts.network.VisualNetwork;
import dev.mysticarts.network.TimeNetwork;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.threetag.palladiumcore.forge.PalladiumCoreForge;

@Mod(MysticArts.ID)
public final class MysticArts {
    public static final String ID = "mysticarts";

    public MysticArts() {
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        PalladiumCoreForge.registerModEventBus(ID, modBus);
        StrangeContent.register(modBus);
        StrangePalladium.register();
        ArtsNetwork.register();
        VisualNetwork.register();
        TimeNetwork.register();
        MinecraftForge.EVENT_BUS.register(StrangeEvents.class);
        DoomArts.register(modBus);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(ID, path);
    }
}
