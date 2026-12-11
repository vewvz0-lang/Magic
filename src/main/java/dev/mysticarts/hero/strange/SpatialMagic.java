package dev.mysticarts.hero.strange;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;

final class SpatialMagic {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    static Vec3 aim(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        return trace(player, eye, eye.add(player.getLookAngle().scale(range))).getLocation();
    }

    static LivingEntity target(ServerPlayer player, Vec3 end, boolean players) {
        var hits = targets(player, end, players);
        return hits.isEmpty() ? null : hits.get(0);
    }

    static List<LivingEntity> targets(ServerPlayer player, Vec3 end, boolean players) {
        record RayHit(LivingEntity entity, double distance) {}
        Vec3 start = player.getEyePosition();
        var box = new AABB(start, end).inflate(.85);
        var hits = new ArrayList<RayHit>();
        for (LivingEntity entity : player.serverLevel().getEntitiesOfClass(LivingEntity.class, box,
                candidate -> candidate != player && candidate.isAlive() && !candidate.isSpectator()
                        && (players ? candidate instanceof ServerPlayer : StrangeSpells.hostile(player, candidate)))) {
            entity.getBoundingBox().inflate(.36).clip(start, end)
                    .ifPresent(hit -> hits.add(new RayHit(entity, start.distanceToSqr(hit))));
        }
        return hits.stream().sorted(java.util.Comparator.comparingDouble(RayHit::distance)).map(RayHit::entity).toList();
    }

    static List<Mob> nearby(ServerPlayer owner, Vec3 center, double radius) {
        return owner.serverLevel().getEntitiesOfClass(Mob.class, new AABB(center, center).inflate(radius),
                entity -> owner.distanceToSqr(entity) < 14400 && center.distanceToSqr(entity.position()) <= radius * radius
                        && StrangeSpells.hostile(owner, entity));
    }

    static List<Mob> cone(ServerPlayer owner, double radius, double dot) {
        var mobs = nearby(owner, owner.position(), radius);
        Vec3 facing = owner.getLookAngle();
        return mobs.stream().filter(mob -> mob.getBoundingBox().getCenter().subtract(owner.getEyePosition())
                .normalize().dot(facing) >= dot && owner.hasLineOfSight(mob)).toList();
    }

    static boolean free(ServerLevel world, Entity entity, Vec3 position) {
        BlockPos block = BlockPos.containing(position);
        if (!world.isInWorldBounds(block) || !world.getWorldBorder().isWithinBounds(block) || !world.hasChunkAt(block)) return false;
        AABB bounds = entity.getBoundingBox().move(position.subtract(entity.position()));
        return world.noCollision(entity, bounds) && !world.containsAnyLiquid(bounds);
    }

    static Vec3 safe(ServerLevel world, Entity entity, Vec3 around) {
        var offsets = new Vec3[]{Vec3.ZERO, UP, UP.scale(2), new Vec3(1, 0, 0), new Vec3(-1, 0, 0),
                new Vec3(0, 0, 1), new Vec3(0, 0, -1)};
        for (var offset : offsets) {
            var point = around.add(offset);
            if (free(world, entity, point)) return point;
        }
        return null;
    }

    static void teleport(LivingEntity entity, Vec3 pos) {
        entity.stopRiding();
        if (entity instanceof ServerPlayer player) player.connection.teleport(pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
        else entity.teleportTo(pos.x, pos.y, pos.z);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.fallDistance = 0;
    }

    static SpellSession.Portal portal(ServerPlayer player, double range, long expires) {
        var level = player.serverLevel();
        SpellSession.Portal portal;
        if (player.isShiftKeyDown()) {
            double yaw = Math.toRadians(player.getYRot());
            Vec3 facing = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
            Vec3 origin = player.getBoundingBox().getCenter();
            Vec3 end = origin.add(facing.scale(3.7));
            var obstacle = trace(player, origin, end);
            double clearance = obstacle.getType() == HitResult.Type.BLOCK
                    ? origin.distanceTo(obstacle.getLocation()) - .20 : 3.7;
            if (clearance < 1.35) return null;
            double lift = Math.max(0, PortalPlane.HALF_HEIGHT - player.getBbHeight() * .5 + .12);
            portal = new SpellSession.Portal(origin.add(facing.scale(clearance)).add(0, lift, 0),
                    PortalPlane.facing(facing.scale(-1)), false, expires);
        } else {
            Vec3 eye = player.getEyePosition();
            var hit = trace(player, eye, eye.add(player.getLookAngle().scale(range)));
            if (hit.getType() != HitResult.Type.BLOCK || hit.isInside()) return null;
            Direction face = hit.getDirection();
            Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
            portal = new SpellSession.Portal(hit.getLocation().add(normal.scale(.055)),
                    PortalPlane.facing(normal), true, expires);
        }
        return exit(level, player, portal) == null ? null : portal;
    }

    private static BlockHitResult trace(ServerPlayer player, Vec3 start, Vec3 end) {
        return player.serverLevel().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
    }

    static void gates(ServerPlayer owner, SpellSession session, long now) {
        ServerLevel level = owner.serverLevel();
        if (session.firstPortal != null) {
            if (now >= session.firstPortal.expires()) session.firstPortal = null;
            else if (now % 6 == 0) draw(owner, session.firstPortal, true);
        }
        var gate = session.gate;
        if (gate == null) return;
        if (now >= gate.expires()) {
            session.gate = null;
            return;
        }
        if (now % 4 == 0) {
            draw(owner, gate.from(), false);
            draw(owner, gate.to(), false);
        }
        if (!loaded(level, gate.from()) || !loaded(level, gate.to())) return;
        gate.occupied().removeIf(id -> {
            var entity = level.getEntity(id);
            return entity == null || (!touches(entity, gate.from(), .65) && !touches(entity, gate.to(), .65));
        });
        cross(level, gate.from(), gate.to(), gate);
        cross(level, gate.to(), gate.from(), gate);
    }

    private static boolean loaded(ServerLevel level, SpellSession.Portal portal) {
        return level.hasChunkAt(BlockPos.containing(portal.center()));
    }

    private static void draw(ServerPlayer owner, SpellSession.Portal portal, boolean preview) {
        if (loaded(owner.serverLevel(), portal)) {
            StrangeFx.portal(owner, portal.center(), portal.plane().normal(), preview);
        }
    }

    private static void cross(ServerLevel level, SpellSession.Portal from, SpellSession.Portal to, SpellSession.Gate gate) {
        var candidates = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(from.center(), from.center()).inflate(PortalPlane.HALF_HEIGHT + 1.0),
                entity -> entity.isAlive() && !entity.isSpectator() && !entity.isPassenger() && !TimeStop.frozen(entity)
                        && (entity instanceof Player || entity instanceof Mob && !(entity instanceof ArcaneEcho))
                        && !entity.hasEffect(StrangeContent.PROJECTION.get()));
        for (var entity : candidates) {
            if (gate.occupied().contains(entity.getUUID()) || !touches(entity, from, .12)) continue;
            Vec3 destination = exit(level, entity, to);
            if (destination == null) continue;
            gate.occupied().add(entity.getUUID());
            teleport(entity, destination);
            StrangeContent.play(level, destination, StrangeContent.PORTAL, .38f, 1.15f);
        }
    }

    private static boolean touches(Entity entity, SpellSession.Portal portal, double padding) {
        var plane = portal.plane();
        Vec3 offset = entity.getBoundingBox().getCenter().subtract(portal.center());
        double gap = offset.dot(plane.normal());
        if (portal.onSurface() && gap < -padding) return false;
        return Math.abs(gap) <= extent(entity, plane.normal()) + padding && plane.contains(offset, padding);
    }

    private static Vec3 exit(ServerLevel level, Entity entity, SpellSession.Portal portal) {
        var plane = portal.plane();
        Vec3 offset = plane.normal().scale(extent(entity, plane.normal()) + .32);
        Vec3 feet = portal.center().add(offset).subtract(0, entity.getBbHeight() * .5, 0);
        Vec3 vertical = plane.up();
        Vec3 horizontal = plane.right();
        Vec3[] shifts = {Vec3.ZERO, vertical.scale(.45), vertical.scale(.9), horizontal.scale(.42),
                horizontal.scale(-.42), vertical.scale(-.45)};
        for (Vec3 shift : shifts) {
            Vec3 candidate = feet.add(shift);
            if (free(level, entity, candidate)) return candidate;
        }
        return null;
    }

    private static double extent(Entity entity, Vec3 normal) {
        double halfWidth = entity.getBbWidth() * .5;
        return (Math.abs(normal.x) + Math.abs(normal.z)) * halfWidth
                + Math.abs(normal.y) * entity.getBbHeight() * .5;
    }
}
