package dev.doomarts;

import dev.mysticarts.item.BookBonuses;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class DoomSpells {
    enum Source { PALLADIUM, WHEEL }
    static final String CHAIN = "DoomArtsChainUntil";
    static final double CIRCLE_RADIUS = 48;
    private static final double TELEKINESIS_RANGE = 34;
    private static final Map<UUID, DoomSession> SESSIONS = new HashMap<>();
    private static final Map<UUID, Circle> CIRCLES = new HashMap<>();
    private static final Vec3 UP = new Vec3(0, 1, 0);

    record Held(Art art, Source source, UUID target, long until) {}
    private record Circle(ServerLevel level, Vec3 center, long until, int rank) {}

    private DoomSpells() {}

    static DoomSession session(ServerPlayer player) {
        var old = SESSIONS.get(player.getUUID());
        if (old != null && !old.dimension.equals(player.level().dimension())) cleanup(player);
        return SESSIONS.computeIfAbsent(player.getUUID(), id -> new DoomSession(player.level().dimension()));
    }

    static DoomSession current(ServerPlayer player) { return SESSIONS.get(player.getUUID()); }

    static int cast(ServerPlayer player, Art art, Source source) {
        var progress = DoomProgress.of(player);
        if (!art.active() || !player.isAlive() || player.isSpectator() || !progress.initiated()) return 0;
        int rank = progress.rank(art);
        if (rank == 0) return fail(player, "not_learned");
        var state = session(player);
        if (state.held != null && state.held.art == art && source == Source.WHEEL && state.held.source == source) {
            return release(player, art, source);
        }
        long now = player.serverLevel().getGameTime();
        if (progress.ready(art) > now) return 0;
        if (art.technical() && !DoomSuit.wornBy(player)) return fail(player, "full_set");
        if (progress.energy() < art.energy) return fail(player, "low_energy");
        if (state.held != null && art.held()) return 0;

        var casting = new Casting(player, progress, state, rank, now);
        if (!casting.apply(art, source)) return 0;
        if (art.kind == Art.Kind.MAGIC) {
            progress.energy(progress.energy() - art.energy);
            state.regenAt = now + 30;
        }
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        if (art.held()) {
            DoomNetwork.sync(player);
            return 1;
        }
        return beginCooldown(player, art, rank, now);
    }

    static int release(ServerPlayer player, Art art, Source source) {
        var state = current(player);
        if (state == null || state.held == null || state.held.art != art || state.held.source != source) return 0;
        var progress = DoomProgress.of(player);
        return stopHeld(player, state, progress, progress.initiated());
    }

    private static int stopHeld(ServerPlayer player, DoomSession state, DoomProgress progress, boolean throwTarget) {
        var held = state.held;
        if (held == null) return 0;
        state.held = null;
        int rank = progress.rank(held.art);
        if (throwTarget && held.target != null && player.serverLevel().getEntity(held.target) instanceof LivingEntity target
                && target.isAlive() && withinLiftRange(player, target, progress, rank)) {
            var direction = player.getLookAngle();
            double strength = strengthMultiplier(progress, rank);
            float damage = (float) (4.3 * strength * DoomProgress.DAMAGE_MULTIPLIER * BookBonuses.spellPower(player));
            target.hurt(player.damageSources().indirectMagic(player, player), damage);
            target.setDeltaMovement(direction.scale(2.35 + .38 * rank + .22 * (strength - 1)).add(0, .5, 0));
            target.hurtMarked = true;
            DoomFx.burst(player.serverLevel(), target.getBoundingBox().getCenter(), 2.4f);
            DoomFx.sound(player, target.position(), DoomContent.MAGIC.get(), .55f, .94f);
        }
        return beginCooldown(player, held.art, rank, player.serverLevel().getGameTime());
    }

    private static int beginCooldown(ServerPlayer player, Art art, int rank, long now) {
        int cooldown = art == Art.RUNE_CIRCLE ? art.cooldown
                : Math.max(5, art.cooldown - Math.max(0, rank - 1) * Math.max(1, art.cooldown / 11));
        DoomProgress.of(player).cooldown(art, now + cooldown);
        DoomNetwork.sync(player);
        return cooldown;
    }

    static void tick(ServerPlayer player, DoomProgress progress) {
        var state = session(player);
        long now = player.serverLevel().getGameTime();
        DoomFlight.tick(player, progress, state, inCircle(player) != null, now);
        if (!player.isAlive() || player.isSpectator() || !progress.initiated()) {
            if (state.held != null) stopHeld(player, state, progress, false);
            return;
        }
        if (now >= state.regenAt) progress.energy(progress.energy() + 1.62f + BookBonuses.manaPerTick(player));
        if (now % 20 == 0) {
            state.provoked.values().removeIf(until -> until <= now);
        }
        if (state.held != null) tickHeld(player, progress, state, now);
        var circle = CIRCLES.get(player.getUUID());
        if (circle != null && now >= circle.until) CIRCLES.remove(player.getUUID());
        if (now % 8 == 0 && circle != null && now < circle.until) DoomFx.aura(player, circle.center, (float) CIRCLE_RADIUS, 15);
        if (now % 10 == 0) DoomNetwork.sync(player);
    }

    private static void tickHeld(ServerPlayer player, DoomProgress progress, DoomSession state, long now) {
        var held = state.held;
        if (now >= held.until || (held.art.technical() && !DoomSuit.wornBy(player))) {
            stopHeld(player, state, progress, true);
            return;
        }
        if (held.art == Art.LASER) {
            var casting = new Casting(player, progress, state, progress.rank(Art.LASER), now);
            casting.laser();
            return;
        }
        int rank = progress.rank(Art.TELEKINESIS);
        if (!(player.serverLevel().getEntity(held.target) instanceof LivingEntity target) || !target.isAlive()
                || !withinLiftRange(player, target, progress, rank) || !player.hasLineOfSight(target)) {
            stopHeld(player, state, progress, false);
            return;
        }
        if (now % 20 == 0) {
            if (progress.energy() < 2) {
                stopHeld(player, state, progress, true);
                return;
            }
            progress.energy(progress.energy() - 2);
            state.regenAt = now + 30;
        }
        var point = player.getEyePosition().add(player.getLookAngle().scale(5.15)).add(0, .67, 0);
        var offset = point.subtract(target.getBoundingBox().getCenter()).scale(.49);
        target.setDeltaMovement(offset.lengthSqr() > 5.76 ? offset.normalize().scale(2.4) : offset);
        target.fallDistance = 0;
        target.hurtMarked = true;
        if (now % 4 == 0) {
            DoomFx.emit(player, DoomFx.Shape.LIFT, target.getBoundingBox().getCenter(),
                    player.getBoundingBox().getCenter(), target.getBbWidth() * .65f + .75f, DoomFx.GREEN, 9);
            DoomFx.sparks(player.serverLevel(), target.getBoundingBox().getCenter(), 3, .32);
        }
    }

    private static boolean withinLiftRange(ServerPlayer player, LivingEntity target, DoomProgress progress, int rank) {
        double range = TELEKINESIS_RANGE * reachMultiplier(progress, rank) + 3;
        return target.distanceToSqr(player) <= range * range;
    }

    static boolean inRunes(Entity entity) { return inCircle(entity) != null; }

    private static Circle inCircle(Entity entity) {
        if (CIRCLES.isEmpty()) return null;
        long now = entity.level().getGameTime();
        Circle best = null;
        for (var entry : CIRCLES.entrySet()) {
            Circle circle = entry.getValue();
            if (circle.level != entity.level() || circle.until <= now || entry.getKey().equals(entity.getUUID())
                    || circle.center.distanceToSqr(entity.position()) > CIRCLE_RADIUS * CIRCLE_RADIUS) continue;
            if (best == null || circle.rank > best.rank) best = circle;
        }
        return best;
    }

    static void constrain(LivingEntity target) {
        if (!(target.level() instanceof ServerLevel) || target.isSpectator()) return;
        var circle = inCircle(target);
        if (circle != null) {
            if (target.tickCount % 8 == 0) {
                effect(target, MobEffects.MOVEMENT_SLOWDOWN, 14, 3 + circle.rank / 2);
                effect(target, MobEffects.WEAKNESS, 14, (circle.rank - 1) / 2);
            }
            var velocity = target.getDeltaMovement();
            if (!target.onGround() && velocity.y > -.22 && !(target instanceof ServerPlayer)) {
                target.setDeltaMovement(velocity.x * .61, velocity.y - .22, velocity.z * .61);
                target.hurtMarked = true;
            }
        }
        if (target.tickCount % 8 == 0) {
            if (target.hasEffect(DoomContent.HELLFIRE.get())) {
                DoomFx.sparks((ServerLevel) target.level(), target.getBoundingBox().getCenter(), 4, target.getBbWidth() * .62);
            } else DoomEffects.clearDischargeCaster(target);
        }
        if (chained(target)) {
            var motion = target.getDeltaMovement();
            target.setDeltaMovement(motion.x * .12, Math.min(motion.y, 0), motion.z * .12);
            if (target.tickCount % 7 == 0) {
                effect(target, MobEffects.MOVEMENT_SLOWDOWN, 14, 9);
                DoomNetwork.fx((ServerLevel) target.level(), new DoomNetwork.Fx(DoomFx.Shape.CHAINS, target.getId(),
                        target.getBoundingBox().getCenter(), UP, Math.max(.9f, target.getBbWidth()),
                        DoomFx.DARK_GREEN, 10));
            }
        }
    }

    static boolean chained(Entity target) {
        return target.getPersistentData().getLong(CHAIN) > target.level().getGameTime();
    }

    static void provoke(ServerPlayer attacker, LivingEntity target) {
        var state = current(attacker);
        if (state != null) state.provoked.put(target.getUUID(), attacker.level().getGameTime() + 600);
    }

    static boolean undisturbed(ServerPlayer owner, Mob mob) {
        if (!owner.isAlive() || owner.isSpectator() || !DoomSuit.wornBy(owner)) return false;
        var type = mob.getType();
        if (type == EntityType.WARDEN || type == EntityType.WITHER || type == EntityType.ENDER_DRAGON) return false;
        var progress = DoomProgress.of(owner);
        if (!progress.initiated()) return false;
        int rank = progress.rank(Art.THRONE);
        double range = 10 + 3.25 * rank;
        var state = current(owner);
        return owner.distanceToSqr(mob) <= range * range && (state == null
                || state.provoked.getOrDefault(mob.getUUID(), 0L) <= owner.level().getGameTime());
    }

    static void cleanup(ServerPlayer player) {
        var state = SESSIONS.remove(player.getUUID());
        CIRCLES.remove(player.getUUID());
        if (state != null) {
            var progress = DoomProgress.of(player);
            if (state.held != null) progress.cooldown(state.held.art, player.level().getGameTime() + state.held.art.cooldown);
            DoomFlight.logout(player, progress, state);
        }
    }

    static void clear() {
        SESSIONS.clear();
        CIRCLES.clear();
    }

    private static int fail(ServerPlayer player, String code) {
        DoomProgress.message(player, code);
        return 0;
    }

    private static void effect(LivingEntity target, net.minecraft.world.effect.MobEffect effect, int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(effect, ticks, amplifier, true, false, true));
    }

    private static double strengthMultiplier(DoomProgress progress, int rank) {
        return 1 + .15 * (rank - 1) + .125 * progress.rank(Art.STAT_POWER);
    }

    private static double reachMultiplier(DoomProgress progress, int rank) {
        return 1 + .09 * (rank - 1) + .13 * progress.rank(Art.STAT_RADIUS);
    }

    private static final class Casting {
        final ServerPlayer caster;
        final DoomSession state;
        final ServerLevel world;
        final Vec3 eye;
        final Vec3 look;
        final double strength;
        final double damageScale;
        final double reach;
        final int rank;
        final long now;

        Casting(ServerPlayer caster, DoomProgress progress, DoomSession state, int rank, long now) {
            this.caster = caster;
            this.state = state;
            world = caster.serverLevel();
            eye = caster.getEyePosition();
            look = caster.getLookAngle();
            this.rank = rank;
            this.now = now;
            strength = strengthMultiplier(progress, rank);
            damageScale = strength * DoomProgress.DAMAGE_MULTIPLIER * BookBonuses.spellPower(caster);
            reach = reachMultiplier(progress, rank);
        }

        boolean apply(Art art, Source source) {
            return switch (art) {
                case SHOT -> shot();
                case LASER -> startLaser(source);
                case FORCE -> force();
                case TELEKINESIS -> lift(source);
                case RUNE_CIRCLE -> circle();
                case CURSE -> curse();
                case HELLFIRE -> discharge();
                case BLINK -> blink();
                case CHAINS -> chains();
                default -> false;
            };
        }

        boolean shot() {
            var bolt = new DoomBolt(caster, (8.5f + 1.6f * rank) * DoomProgress.DAMAGE_MULTIPLIER,
                    3.0f + .48f * rank);
            Vec3 origin = muzzle();
            bolt.setPos(origin.x, origin.y, origin.z);
            bolt.shoot(look.x, look.y, look.z, 2.6f + .20f * rank, .11f);
            world.addFreshEntity(bolt);
            arm(12);
            DoomFx.sound(caster, eye, DoomContent.SHOT.get(), .68f, 1.12f);
            return true;
        }

        boolean startLaser(Source source) {
            state.held = new Held(Art.LASER, source, null, now + 70 + rank * 10L);
            DoomFx.sound(caster, eye, DoomContent.LASER.get(), .8f, 1);
            return true;
        }

        void laser() {
            Vec3 end = end(42 + rank * 4.4);
            var hit = target(end, .40 + .04 * rank);
            if (hit != null) {
                end = hit.getBoundingBox().getCenter();
                if (now % 10 == 0) {
                    hit.hurt(world.damageSources().indirectMagic(caster, caster),
                            (3.5f + .9f * rank) * DoomProgress.DAMAGE_MULTIPLIER);
                    DoomFx.burst(world, end, .82f + rank * .08f);
                }
            }
            if (now % 3 == 0) {
                Vec3 start = muzzle();
                arm(6);
                DoomFx.emit(caster, DoomFx.Shape.BEAM, start, end.subtract(start), .30f + rank * .028f,
                        DoomFx.GREEN, 7);
                DoomFx.sparks(world, end, 2, .10);
            }
            if (now % 24 == 0) DoomFx.sound(caster, eye, DoomContent.LASER.get(), .43f, .94f);
        }

        boolean force() {
            double distance = 24 * reach;
            boolean push = caster.isShiftKeyDown();
            Vec3 origin = eye.add(look.scale(.65));
            var pool = world.getEntities(caster, new AABB(origin, origin).inflate(distance),
                    entity -> (entity instanceof LivingEntity || entity instanceof ItemEntity) && entity.isAlive()
                            && !entity.isSpectator() && !entity.isPassenger() && !caster.isAlliedTo(entity));
            int moved = 0;
            for (Entity entity : pool) {
                var relative = entity.getBoundingBox().getCenter().subtract(eye);
                var angle = relative.normalize();
                if (relative.lengthSqr() > distance * distance || angle.dot(look) < .32
                        || !caster.hasLineOfSight(entity)) continue;
                if (push && entity instanceof LivingEntity target) {
                    target.hurt(world.damageSources().indirectMagic(caster, caster), (float) (3.1 * damageScale));
                }
                var direction = push ? angle : angle.reverse();
                double speed = push ? Math.min(5.8, 2.25 * strength)
                        : Math.min(1.95 * strength, Math.max(.12, (relative.length() - 1.25) / 4.8));
                entity.setDeltaMovement(direction.scale(speed).add(0, push ? .24 : .15, 0));
                entity.hurtMarked = true;
                if (moved++ < 8) DoomFx.sparks(world, entity.position().add(0, .35, 0), 3, .18);
                if (moved >= 64) break;
            }
            arm(15);
            DoomFx.emit(caster, push ? DoomFx.Shape.PUSH : DoomFx.Shape.PULL,
                    origin, look, 10.6f, DoomFx.GREEN, 21);
            DoomFx.sound(caster, eye, DoomContent.MAGIC.get(), .76f, push ? .82f : 1.14f);
            return true;
        }

        boolean lift(Source source) {
            var target = target(end(TELEKINESIS_RANGE * reach));
            if (target == null || target.isPassenger()) return missing();
            long duration = target instanceof ServerPlayer ? 55 : 160 + rank * 33L;
            state.held = new Held(Art.TELEKINESIS, source, target.getUUID(), now + duration);
            arm(13);
            DoomFx.sound(caster, target.position(), DoomContent.MAGIC.get(), .74f, 1.13f);
            return true;
        }

        boolean circle() {
            var pos = caster.position().add(0, .13, 0);
            CIRCLES.put(caster.getUUID(), new Circle(world, pos, now + 1200, rank));
            DoomFx.aura(caster, pos, (float) CIRCLE_RADIUS, 30);
            DoomFx.burst(world, pos.add(0, .9, 0), 4.6f);
            arm(20);
            DoomFx.sound(caster, pos, DoomContent.MAGIC.get(), 1, .61f);
            return true;
        }

        boolean curse() {
            var target = target(end(36 * reach));
            if (target == null) return missing();
            int duration = (int) (190 * strength);
            target.hurt(world.damageSources().indirectMagic(caster, caster), (float) (4.6 * damageScale));
            effect(target, MobEffects.WEAKNESS, duration, Math.min(2, rank / 2));
            effect(target, MobEffects.MOVEMENT_SLOWDOWN, duration, 1 + rank / 2);
            effect(target, MobEffects.WITHER, duration, rank >= 4 ? 2 : 1);
            Vec3 center = target.getBoundingBox().getCenter();
            DoomFx.emit(caster, DoomFx.Shape.CURSE, center, UP, target.getBbWidth() * .64f + .64f,
                    DoomFx.DARK_GREEN, 34);
            DoomFx.sparks(world, center, 7, .47);
            darkFeedback(center);
            return true;
        }

        boolean discharge() {
            Vec3 end = end(35 * reach);
            var target = target(end);
            if (target != null) end = target.getBoundingBox().getCenter();
            double radius = 6.0 * reach;
            int amplifier = Mth.clamp((int) Math.round(strength * BookBonuses.spellPower(caster) * 2.35 - 1), 0, 6);
            int duration = (int) (155 + strength * 45);
            int affected = 0;
            for (var victim : world.getEntitiesOfClass(LivingEntity.class, new AABB(end, end).inflate(radius),
                    this::valid)) {
                if (victim.getBoundingBox().getCenter().distanceToSqr(end) > radius * radius
                        || !caster.hasLineOfSight(victim)) continue;
                victim.hurt(world.damageSources().indirectMagic(caster, caster), (float) (3.3 * damageScale));
                DoomEffects.applyDischarge(caster, victim, duration, amplifier);
                if (++affected == 48) break;
            }
            DoomFx.emit(caster, DoomFx.Shape.DISCHARGE, end, UP, (float) radius, DoomFx.GREEN, 28);
            DoomFx.sparks(world, end, 13, .71);
            darkFeedback(end);
            return true;
        }

        boolean blink() {
            if (chained(caster)) return reject("bound");
            var hit = ray(Math.min(96, 51 * reach));
            if (hit.getType() == HitResult.Type.MISS) return reject("no_place");
            var face = hit.getDirection();
            Vec3 base = hit.getLocation().add(Vec3.atLowerCornerOf(face.getNormal()).scale(.42));
            if (face != Direction.UP) base = base.add(0, -.72, 0);
            for (Vec3 offset : List.of(Vec3.ZERO, UP, UP.scale(-1), UP.scale(2))) {
                Vec3 pos = base.add(offset);
                BlockPos block = BlockPos.containing(pos);
                var bounds = caster.getBoundingBox().move(pos.subtract(caster.position()));
                if (!world.hasChunkAt(block) || !world.isInWorldBounds(block) || !world.getWorldBorder().isWithinBounds(bounds)
                        || !world.noCollision(caster, bounds) || world.containsAnyLiquid(bounds)) continue;
                Vec3 origin = caster.position().add(0, .85, 0);
                caster.stopRiding();
                caster.connection.teleport(pos.x, pos.y, pos.z, caster.getYRot(), caster.getXRot());
                caster.setDeltaMovement(Vec3.ZERO);
                caster.fallDistance = 0;
                Vec3 destination = pos.add(0, .85, 0);
                DoomFx.emit(caster, DoomFx.Shape.BLINK_OUT, origin, UP, 1.65f, DoomFx.GREEN, 24);
                DoomFx.emit(caster, DoomFx.Shape.BLINK_IN, destination, UP, 1.65f, DoomFx.GREEN, 24);
                DoomFx.sparks(world, origin, 9, .44);
                DoomFx.sparks(world, destination, 9, .44);
                darkFeedback(destination);
                return true;
            }
            return reject("no_place");
        }

        boolean chains() {
            var target = target(end(36 * reach));
            if (target == null) return missing();
            int ticks = (int) (132 * strength);
            bind(target, ticks);
            if (rank >= 3) {
                double spread = 4.2 * reach;
                var nearby = world.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(spread),
                        entity -> entity != target && valid(entity) && entity.distanceToSqr(target) <= spread * spread);
                nearby.stream().sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(target)))
                        .filter(caster::hasLineOfSight)
                        .limit(rank - 1).forEach(entity -> bind(entity, ticks));
            }
            Vec3 center = target.getBoundingBox().getCenter();
            DoomFx.burst(world, center, 1.6f);
            darkFeedback(center);
            return true;
        }

        private void bind(LivingEntity target, int ticks) {
            if (target instanceof ServerPlayer) ticks = Math.min(ticks, 65);
            var persisted = target.getPersistentData();
            persisted.putLong(CHAIN, Math.max(persisted.getLong(CHAIN), now + ticks));
            target.setDeltaMovement(0, Math.min(target.getDeltaMovement().y, 0), 0);
            target.hurtMarked = true;
            effect(target, MobEffects.MOVEMENT_SLOWDOWN, ticks, 9);
        }

        private void darkFeedback(Vec3 pos) {
            arm(14);
            DoomFx.sound(caster, pos, DoomContent.DARK.get(), .7f, .88f);
            DoomFx.sound(caster, pos, DoomContent.REVERB.get(), .72f, 1f);
        }

        private void arm(int ticks) {
            DoomFx.emit(caster, DoomFx.Shape.ARM, muzzle(), look, .38f, DoomFx.GREEN, ticks);
        }

        private Vec3 muzzle() {
            Vec3 right = look.cross(UP).normalize().scale(.28);
            return eye.add(look.scale(.70)).add(right).add(0, -.26, 0);
        }

        private boolean missing() { return reject("target"); }

        private boolean reject(String message) {
            DoomProgress.message(caster, message);
            return false;
        }

        private net.minecraft.world.phys.BlockHitResult ray(double distance) {
            return world.clip(new ClipContext(eye, eye.add(look.scale(distance)), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, caster));
        }

        private Vec3 end(double distance) { return ray(distance).getLocation(); }

        private LivingEntity target(Vec3 end) {
            return target(end, .22);
        }

        private LivingEntity target(Vec3 end, double padding) {
            double best = eye.distanceToSqr(end);
            LivingEntity nearest = null;
            for (var entity : world.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(padding + .33), this::valid)) {
                var intersection = entity.getBoundingBox().inflate(padding).clip(eye, end);
                if (intersection.isEmpty()) continue;
                double hit = eye.distanceToSqr(intersection.get());
                if (hit < best) {
                    best = hit;
                    nearest = entity;
                }
            }
            return nearest;
        }

        private boolean valid(LivingEntity entity) {
            return entity != caster && entity.isAlive() && !entity.isSpectator() && !caster.isAlliedTo(entity);
        }
    }
}
