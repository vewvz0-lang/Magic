package dev.mysticarts.hero.strange;

import dev.doomarts.DoomBolt;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class SeraphimWard {
    private final long expires;
    private final double radius;
    private Map<Integer, Vec3> creatureCenters = Map.of();
    private float health = 100;
    private long nextFeedback;

    SeraphimWard(int rank, long expires) {
        this.expires = expires;
        radius = 2.05 + .15 * (rank - 1);
    }

    static SeraphimWard active(ServerPlayer player) {
        var state = StrangeSpells.current(player);
        return state == null || state.ward == null || state.ward.expired(player.serverLevel().getGameTime())
                ? null : state.ward;
    }

    boolean expired(long now) { return now >= expires; }

    static Vec3 center(ServerPlayer player) {
        return player.getEyePosition().add(player.getLookAngle().scale(Spell.WARD_OFFSET));
    }

    void tick(ServerPlayer owner, long now) {
        var level = owner.serverLevel();
        var normal = owner.getLookAngle();
        var center = center(owner);
        var neighborhood = new AABB(center, center);
        if (now % 4 == 0) StrangeFx.shield(owner, radius, 8);

        for (var projectile : level.getEntitiesOfClass(Projectile.class, neighborhood.inflate(radius + 7),
                candidate -> candidate.isAlive() && candidate.getOwner() != owner)) {
            var start = projectile.getBoundingBox().getCenter();
            var motion = projectile.getDeltaMovement();
            double speed = motion.dot(normal);
            if (speed >= -.001) continue;
            double time = center.subtract(start).dot(normal) / speed;
            if (time < 0 || time > 1) continue;
            Vec3 contact = start.add(motion.scale(time));
            if (contact.distanceToSqr(center) <= radius * radius) {
                intercept(owner, projectile, contact);
                if (health <= 0) return;
            }
        }

        var observed = new HashMap<Integer, Vec3>();
        for (var creature : level.getEntitiesOfClass(LivingEntity.class, neighborhood.inflate(radius + 5),
                candidate -> candidate != owner && candidate.isAlive() && !candidate.isSpectator() && !candidate.isPassenger())) {
            var current = creature.getBoundingBox().getCenter();
            Vec3 correction = stopCreature(creature, current, creatureCenters.get(creature.getId()), center, normal);
            observed.put(creature.getId(), current.add(correction));
        }
        creatureCenters = observed;
    }

    private Vec3 stopCreature(LivingEntity creature, Vec3 current, Vec3 previous, Vec3 center, Vec3 normal) {
        var offset = current.subtract(center);
        double depth = offset.dot(normal);
        double front = (Math.abs(normal.x) + Math.abs(normal.z)) * creature.getBbWidth() * .5
                + Math.abs(normal.y) * creature.getBbHeight() * .5 + .11;
        if (depth > front + .12) return Vec3.ZERO;

        boolean crossed = false;
        if (previous != null && depth < front) {
            var from = previous.subtract(center);
            double start = from.dot(normal);
            if (start >= front) {
                offset = from.lerp(offset, (start - front) / (start - depth));
                crossed = true;
            }
        }
        if ((!crossed && depth < -.18) || offset.subtract(normal.scale(offset.dot(normal))).lengthSqr() > radius * radius) {
            return Vec3.ZERO;
        }

        // Position corrections hold the plane even when another player's movement comes from client packets.
        var correction = normal.scale(Math.max(0, front - depth));
        if (correction.lengthSqr() > .0004 && creature.level().noCollision(creature, creature.getBoundingBox().move(correction))) {
            var position = creature.position().add(correction);
            if (creature instanceof ServerPlayer player) {
                player.connection.teleport(position.x, position.y, position.z, player.getYRot(), player.getXRot());
            } else {
                creature.setPos(position);
            }
        } else {
            correction = Vec3.ZERO;
        }
        var motion = creature.getDeltaMovement();
        double outward = motion.dot(normal);
        if (outward < .19) {
            creature.setDeltaMovement(motion.add(normal.scale(.24 - outward)));
            creature.hurtMarked = true;
        }
        return correction;
    }

    boolean blocks(ServerPlayer owner, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.getEntity() == owner) return false;
        if (source.is(DamageTypes.SONIC_BOOM)) return true;
        if (source.getDirectEntity() instanceof Projectile projectile) return blocks(owner, projectile);

        var origin = source.getSourcePosition();
        return origin != null && front(owner, origin);
    }

    boolean blocks(ServerPlayer owner, Projectile projectile) {
        return projectile.getOwner() != owner && (front(owner, projectile.position())
                || projectile.getDeltaMovement().normalize().dot(owner.getLookAngle()) < -.18);
    }

    private static boolean front(ServerPlayer owner, Vec3 point) {
        return point.subtract(owner.getEyePosition()).normalize().dot(owner.getLookAngle()) >= -.18;
    }

    boolean intercept(ServerPlayer owner, Projectile projectile, Vec3 position) {
        if (!projectile.isAlive() || !absorb(owner, position, projectileDamage(projectile))) return false;
        projectile.discard();
        return true;
    }

    private static float projectileDamage(Projectile projectile) {
        if (projectile instanceof DoomBolt bolt) return bolt.impactDamage();
        if (projectile instanceof ThrownTrident) return 8;
        if (projectile instanceof AbstractArrow arrow) {
            return (float) Math.max(1, Math.ceil(arrow.getDeltaMovement().length() * arrow.getBaseDamage()));
        }
        if (projectile instanceof LargeFireball fireball) {
            int power = fireball.saveWithoutId(new CompoundTag()).getInt("ExplosionPower");
            return 6 + Math.max(1, power) * 6f;
        }
        if (projectile instanceof SmallFireball) return 5;
        if (projectile instanceof WitherSkull) return 8;
        return 4;
    }

    boolean absorb(ServerPlayer player, Vec3 position, float damage) {
        if (!(damage > 0) || health <= 0) return false;
        health = Math.max(0, health - damage);
        if (health > 0) {
            impact(player, position);
        } else {
            var state = StrangeSpells.current(player);
            if (state != null && state.ward == this) {
                state.ward = null;
                state.wardReadyAt = player.serverLevel().getGameTime() + Spell.SHIELD.cooldown;
            }
            StrangeFx.shieldClose(player);
            StrangeFx.burst(player.serverLevel(), position, false, 2.6);
            StrangeContent.play(player.serverLevel(), position, StrangeContent.GUARD, .78f, .68f);
        }
        return true;
    }

    private void impact(ServerPlayer player, Vec3 position) {
        long now = player.serverLevel().getGameTime();
        if (now < nextFeedback) return;
        nextFeedback = now + 3;
        StrangeFx.burst(player.serverLevel(), position, false, 1.45);
        StrangeContent.play(player.serverLevel(), position, StrangeContent.GUARD, .64f, 1.12f);
    }
}
