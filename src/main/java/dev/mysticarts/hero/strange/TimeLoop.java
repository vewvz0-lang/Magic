package dev.mysticarts.hero.strange;

import dev.mysticarts.network.VisualNetwork.Palette;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class TimeLoop {
    static final String LEASE = "MysticArtsTimeLoopUntil";
    private static final String FORMER_AI = "MysticArtsFormerNoAI";
    private static final int PERIOD = 40;

    private final long began;
    private final int duration;
    private final Vec3 center;
    private final double radius;
    private final Map<UUID, List<Motion>> tracks = new HashMap<>();
    private final Map<UUID, Integer> attacks = new HashMap<>();

    TimeLoop(long now, int duration, Vec3 center, double radius, List<Mob> mobs) {
        began = now;
        this.duration = duration;
        this.center = center;
        this.radius = radius;
        mobs.forEach(mob -> {
            tracks.put(mob.getUUID(), new ArrayList<>(PERIOD));
            attacks.put(mob.getUUID(), mob.getLastHurtMobTimestamp());
            mob.getPersistentData().putLong(LEASE, now + duration);
            mob.getPersistentData().putBoolean(FORMER_AI, mob.isNoAi());
        });
    }

    boolean tick(ServerLevel level, long now) {
        int age = (int) (now - began);
        if (age >= duration || age < 0) {
            stop(level);
            return false;
        }
        if (age % 15 == 0) StrangeFx.disk(level, center.add(0, .1, 0), new Vec3(0, 1, 0), radius, Palette.AGAMOTTO);
        for (var entry : tracks.entrySet()) {
            if (!(level.getEntity(entry.getKey()) instanceof Mob mob) || !mob.isAlive() || TimeStop.frozen(mob)) continue;
            var motion = entry.getValue();
            if (age <= PERIOD) {
                int stamp = mob.getLastHurtMobTimestamp();
                UUID strike = stamp != attacks.put(entry.getKey(), stamp) && mob.getLastHurtMob() != null
                        ? mob.getLastHurtMob().getUUID() : null;
                motion.add(new Motion(mob.position(), mob.getYRot(), mob.getXRot(), strike));
            } else if (!motion.isEmpty()) {
                mob.setNoAi(true);
                var frame = motion.get((age - PERIOD - 1) % motion.size());
                if (SpatialMagic.free(level, mob, frame.pos)) {
                    mob.teleportTo(frame.pos.x, frame.pos.y, frame.pos.z);
                    mob.setYRot(frame.yaw);
                    mob.setXRot(frame.pitch);
                    mob.setYHeadRot(frame.yaw);
                }
                mob.setDeltaMovement(Vec3.ZERO);
                if (frame.strike != null && level.getEntity(frame.strike) instanceof LivingEntity target
                        && target.isAlive() && mob.distanceToSqr(target) < 6.25 && mob.hasLineOfSight(target)) {
                    mob.doHurtTarget(target);
                }
            }
        }
        return true;
    }

    void stop(ServerLevel level) {
        for (UUID id : tracks.keySet()) {
            Entity entity = level.getEntity(id);
            if (entity instanceof Mob mob) release(mob);
        }
    }

    static void release(Mob mob) {
        var data = mob.getPersistentData();
        if (data.contains(LEASE)) {
            mob.setNoAi(data.getBoolean(FORMER_AI));
            data.remove(LEASE);
            data.remove(FORMER_AI);
        }
    }

    private record Motion(Vec3 pos, float yaw, float pitch, UUID strike) {}
}
