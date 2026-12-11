package dev.mysticarts.hero.strange;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

final class ForceWave {
    private static final int DURATION = 22;
    private final Set<UUID> struck = new HashSet<>();
    private final Vec3 origin;
    private final Vec3 direction;
    private final double reach, strength, damageScale;
    private final long start;

    ForceWave(Vec3 origin, Vec3 direction, double reach, double strength, double damageScale, long start) {
        this.origin = origin;
        this.direction = direction;
        this.reach = reach;
        this.strength = strength;
        this.damageScale = damageScale;
        this.start = start;
    }

    boolean tick(ServerPlayer caster, long tick) {
        long elapsed = tick - start;
        if (elapsed >= DURATION) return false;
        double radius = reach * (elapsed + 1) / DURATION;
        var level = caster.serverLevel();
        if (elapsed % 3 == 0) {
            Vec3 point = origin.add(0, 1.25, 0).add(direction.scale(radius));
            StrangeFx.shockwave(level, point, direction, .9 + radius * .39, false);
        }
        for (var mob : SpatialMagic.nearby(caster, origin, radius + .9)) {
            Vec3 offset = mob.position().subtract(origin);
            if (offset.length() < radius - 3 || offset.normalize().dot(direction) < .25 || !caster.hasLineOfSight(mob)
                    || !struck.add(mob.getUUID())) continue;
            Vec3 away = offset.normalize();
            mob.hurt(level.damageSources().indirectMagic(caster, caster), (float) (3.5 * damageScale));
            double impulse = Math.min(6.2, strength * 2.35);
            mob.push(away.x * impulse, .43 + .22 * strength, away.z * impulse);
            mob.hurtMarked = true;
            StrangeFx.sparks(level, mob.getBoundingBox().getCenter(), false, .22, 4);
        }
        return true;
    }
}
