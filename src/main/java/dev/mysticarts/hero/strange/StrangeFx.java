package dev.mysticarts.hero.strange;

import dev.mysticarts.network.VisualNetwork;
import dev.mysticarts.network.VisualNetwork.Palette;
import dev.mysticarts.network.VisualNetwork.Shape;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class StrangeFx {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final DustParticleOptions TIME_DUST = new DustParticleOptions(new Vector3f(.28f, .89f, .60f), .8f);

    private StrangeFx() {}

    static void burst(ServerLevel level, Vec3 center, boolean dark, double radius) {
        burst(level, center, palette(dark), radius);
    }

    static void burst(ServerLevel level, Vec3 center, Palette palette, double radius) {
        VisualNetwork.emit(level, Shape.BURST, center, UP, radius, palette, 18, -1);
        sparks(level, center, palette, radius * .28, 5);
    }

    static void sparks(ServerLevel level, Vec3 center, boolean dark, double spread, int count) {
        sparks(level, center, palette(dark), spread, count);
    }

    static void sparks(ServerLevel level, Vec3 center, Palette palette, double spread, int count) {
        var particle = switch (palette) {
            case ORDINARY -> StrangeContent.VISHANTI_SPARK.get();
            case VISHANTI -> ParticleTypes.END_ROD;
            case DARKHOLD -> StrangeContent.DARKHOLD_SPARK.get();
            case AGAMOTTO -> TIME_DUST;
        };
        level.sendParticles(particle, center.x, center.y, center.z, count,
                spread, spread * .55, spread, .075);
    }

    static void disk(ServerLevel level, Vec3 center, Vec3 normal, double radius, boolean dark, double phase, int count) {
        disk(level, center, normal, radius, palette(dark));
    }

    static void disk(ServerLevel level, Vec3 center, Vec3 normal, double radius, Palette palette) {
        VisualNetwork.emit(level, Shape.DISK, center, normal, radius, palette, 14, -1);
    }

    static void shockwave(ServerLevel level, Vec3 center, Vec3 normal, double radius, boolean dark) {
        VisualNetwork.emit(level, Shape.WAVE, center, normal, radius, palette(dark), 19, -1);
    }

    static void field(ServerPlayer actor, double radius, Palette palette) {
        VisualNetwork.emit(actor.serverLevel(), Shape.FIELD, actor.position(), UP, radius, palette, 11, actor.getId());
    }

    static void beam(ServerLevel level, Vec3 start, Vec3 end, boolean dark, boolean curve) {
        beam(level, start, end, palette(dark), curve);
    }

    static void beam(ServerLevel level, Vec3 start, Vec3 end, Palette palette, boolean curve) {
        VisualNetwork.emit(level, curve ? Shape.LASH : Shape.BEAM, start, end.subtract(start),
                curve ? .20 : .52, palette, curve ? 20 : 14, -1);
        sparks(level, end, palette, .18, 4);
    }

    static void bands(ServerLevel level, Vec3 target, double width, long phase) {
        VisualNetwork.emit(level, Shape.HELIX, target, UP, width * 1.32, Palette.ORDINARY, 10, -1);
    }

    static void shield(ServerPlayer actor, double radius, int duration) {
        VisualNetwork.emit(actor.serverLevel(), Shape.SHIELD, actor.getEyePosition(), actor.getLookAngle(),
                radius, Palette.ORDINARY, duration, actor.getId());
    }

    static void shieldClose(ServerPlayer actor) {
        VisualNetwork.emit(actor.serverLevel(), Shape.SHIELD_CLOSE, actor.getEyePosition(), UP,
                0, Palette.ORDINARY, 4, actor.getId());
    }

    static void portal(ServerPlayer owner, Vec3 center, Vec3 normal, boolean preview) {
        VisualNetwork.emit(owner.serverLevel(), preview ? Shape.PORTAL_PREVIEW : Shape.PORTAL,
                center, normal, PortalPlane.HALF_WIDTH, Palette.ORDINARY, 12, owner.getId());
    }

    static void portalClose(ServerPlayer owner) {
        VisualNetwork.emit(owner.serverLevel(), Shape.PORTAL_CLOSE, owner.position(), UP, 0, Palette.ORDINARY, 9, owner.getId());
    }

    static void ritual(ServerLevel level, Vec3 center, boolean dark) {
        ritual(level, center, palette(dark));
    }

    static void ritual(ServerLevel level, Vec3 center, Palette palette) {
        VisualNetwork.emit(level, Shape.DISK, center, UP, 2.35, palette, 35, -1);
        VisualNetwork.emit(level, Shape.DISK, center.add(0, .5, 0), UP, 1.45, palette, 27, -1);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2;
            beam(level, center.add(Math.cos(a) * 2, -.12, Math.sin(a) * 2),
                    center.add(0, 1.48, 0), palette, true);
        }
        burst(level, center.add(0, 1, 0), palette, 1.9);
    }

    private static Palette palette(boolean dark) {
        return dark ? Palette.DARKHOLD : Palette.ORDINARY;
    }
}
