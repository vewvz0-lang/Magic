package dev.doomarts;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public final class DoomFx {
    public enum Shape {
        ARM, BEAM, BURST, AURA, LIFT, CHAINS, PUSH, PULL, CURSE, DISCHARGE, BLINK_OUT, BLINK_IN, THRUST
    }
    public static final int GREEN = 0x3DDC84;
    public static final int DARK_GREEN = 0x1F8A47;

    private DoomFx() {}

    static void emit(ServerPlayer owner, Shape shape, Vec3 center, Vec3 vector,
                     float radius, int color, int ticks) {
        DoomNetwork.fx(owner.serverLevel(), new DoomNetwork.Fx(shape, owner.getId(), center, vector,
                radius, color, ticks));
    }

    static void burst(ServerLevel level, Vec3 position, float radius) {
        DoomNetwork.fx(level, new DoomNetwork.Fx(Shape.BURST, -1, position, new Vec3(0, 1, 0),
                radius, GREEN, 20));
        sparks(level, position, 12, radius * .23);
        level.sendParticles(DoomContent.SHARD.get(), position.x, position.y, position.z,
                5, radius * .29, radius * .13, radius * .29, .12);
    }

    static void aura(ServerPlayer owner, Vec3 position, float radius, int ticks) {
        emit(owner, Shape.AURA, position, new Vec3(0, 1, 0), radius, GREEN, ticks);
    }

    static void sparks(ServerLevel level, Vec3 position, int count, double scale) {
        level.sendParticles(DoomContent.SPARK.get(), position.x, position.y, position.z,
                count, scale, scale * .54, scale, .085);
    }

    static void sound(ServerPlayer owner, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        owner.serverLevel().playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
