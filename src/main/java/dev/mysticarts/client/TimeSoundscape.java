package dev.mysticarts.client;

import dev.mysticarts.MysticArts;
import dev.mysticarts.hero.strange.TimeStop;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MysticArts.ID, value = Dist.CLIENT)
public final class TimeSoundscape {
    private static final RandomSource RANDOM = RandomSource.create();
    private static Resonance resonance;
    private static int untilChime = 10;

    private TimeSoundscape() {}

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var minecraft = Minecraft.getInstance();
        var manager = minecraft.getSoundManager();
        if (minecraft.player == null || !TimeStop.insideField(minecraft.player)) {
            if (resonance != null) resonance.inside = false;
            untilChime = 10;
            return;
        }
        if (minecraft.options.getSoundSourceVolume(SoundSource.AMBIENT) <= 0
                || minecraft.options.getSoundSourceVolume(SoundSource.MASTER) <= 0) return;

        if (resonance == null || resonance.isStopped() || !manager.isActive(resonance)) {
            resonance = new Resonance();
            manager.play(resonance);
        }
        resonance.inside = true;
        if (--untilChime <= 0) {
            float pitch = RANDOM.nextBoolean() ? .78f : .98f;
            manager.play(new SimpleSoundInstance(SoundEvents.AMETHYST_BLOCK_CHIME.getLocation(), SoundSource.AMBIENT,
                    .13f, pitch, RANDOM, false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
            untilChime = 83 + RANDOM.nextInt(40);
        }
    }

    static void disconnect() {
        if (resonance != null) Minecraft.getInstance().getSoundManager().stop(resonance);
        resonance = null;
        untilChime = 10;
    }

    private static final class Resonance extends AbstractTickableSoundInstance {
        boolean inside = true;

        Resonance() {
            super(SoundEvents.BEACON_AMBIENT, SoundSource.AMBIENT, RANDOM);
            volume = .02f;
            pitch = .67f;
            relative = true;
            looping = true;
            attenuation = SoundInstance.Attenuation.NONE;
        }

        @Override public void tick() {
            volume = Mth.approach(volume, inside ? .22f : 0, inside ? .011f : .019f);
            if (!inside && volume <= .001f) stop();
        }
    }
}
