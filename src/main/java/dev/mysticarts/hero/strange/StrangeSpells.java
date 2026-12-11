package dev.mysticarts.hero.strange;

import dev.mysticarts.hero.MageScaling;
import dev.mysticarts.item.BookBonuses;
import dev.mysticarts.network.ArtsNetwork;
import dev.mysticarts.network.VisualNetwork.Palette;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class StrangeSpells {
    private static final Map<UUID, SpellSession> SESSIONS = new HashMap<>();
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final String BOUND = "MysticArtsBound";
    private static final String FLIGHT_LEASE = "FlightLease";
    private static final String ANCHOR = "AstralAnchor";

    static SpellSession current(Player player) { return SESSIONS.get(player.getUUID()); }

    private static SpellSession session(ServerPlayer player) {
        return SESSIONS.computeIfAbsent(player.getUUID(), id -> new SpellSession(player.level().dimension()));
    }

    static boolean hostile(Player owner, LivingEntity entity) {
        return entity.isAlive() && entity instanceof Mob mob && !(mob instanceof ArcaneEcho)
                && !entity.isAlliedTo(owner)
                && (entity instanceof Enemy || mob.getTarget() == owner
                    || entity instanceof NeutralMob neutral && neutral.isAngryAt(owner));
    }

    public static int cast(ServerPlayer player, Spell spell) {
        StrangeProgress progress = StrangeProgress.of(player);
        if (!player.isAlive() || player.isSpectator() || TimeStop.frozen(player) || !progress.canCast(spell)) return 0;
        SpellSession session = session(player);
        long now = player.serverLevel().getGameTime();
        if (session.body != null) {
            if (spell == Spell.ASTRAL) returnFromProjection(player);
            else StrangeEvents.tell(player, "astral_only");
            return 0;
        }
        if (spell == Spell.INSCRIPTION) {
            VishantiInscription.open(player, session, progress);
            return 0;
        }
        if (spell == Spell.LEVITATION && session.flyingUntil > now) {
            stopFlight(player, session, true);
            return 6;
        }
        if (spell == Spell.SHIELD) {
            if (now < session.wardReadyAt) return 0;
            if (SeraphimWard.active(player) != null) {
                session.ward = null;
                session.wardReadyAt = now + spell.cooldown;
                StrangeFx.shieldClose(player);
                StrangeContent.play(player.serverLevel(), player.position(), StrangeContent.GUARD, .55f, .74f);
                return spell.cooldown;
            }
        }
        int rank = progress.rank(spell);
        int cost = switch (spell) {
            case LEVITATION -> CloakFlight.worn(player) ? 0 : spell.energy;
            case TIME_STOP -> spell.energy - (rank - 1) * 5;
            default -> spell.energy;
        };
        if (progress.energy() < cost) {
            StrangeEvents.tell(player, "energy");
            return 0;
        }

        var cast = new Casting(player, progress, session, rank, now);
        if (!cast.apply(spell)) return 0;
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);

        if (spell == Spell.PORTALS && session.firstPortal != null) return 6;
        if (cost > 0) {
            progress.useEnergy(cost);
            session.regenAfter = now + 30;
        }
        if ((spell == Spell.LEVITATION && session.flyingUntil > now) || spell == Spell.ASTRAL) {
            ArtsNetwork.sync(player);
            return 10;
        }
        ArtsNetwork.sync(player);
        return spell == Spell.TIME_STOP || spell == Spell.SHIELD ? spell.cooldown
                : Math.max(12, spell.cooldown - (cast.rank - 1) * (spell.cooldown / 18));
    }

    static boolean castScroll(ServerPlayer player, Spell spell, int rank) {
        if (StrangeProgress.boundOnlyToDoom(player)) {
            StrangeEvents.tell(player, "other_magic");
            return false;
        }
        if (!player.isAlive() || player.isSpectator() || TimeStop.frozen(player) || !ArcaneScroll.SPELLS.contains(spell)) return false;
        var progress = StrangeProgress.of(player);
        var session = session(player);
        if (session.body != null || (spell == Spell.LEVITATION && session.flyingUntil != 0)) return false;
        long now = player.serverLevel().getGameTime();
        var casting = new Casting(player, progress, session, rank, now);
        if (spell == Spell.SHIELD) {
            if (now < session.wardReadyAt || SeraphimWard.active(player) != null) return false;
            casting.shield(now + 200);
        } else if (!casting.apply(spell)) return false;
        session.scrollUntil = Math.max(now + 200, session.flyingUntil + 1);
        return true;
    }

    public static void closePortal(ServerPlayer player) {
        var state = current(player);
        if (state == null || player.isSpectator() || !player.isAlive() || TimeStop.frozen(player)
                || state.dimension != player.level().dimension()) return;
        var eye = player.getEyePosition();
        var limit = SpatialMagic.aim(player, 7);
        if (state.gate != null && (aimedAtPortal(eye, limit, state.gate.from()) || aimedAtPortal(eye, limit, state.gate.to()))) {
            state.gate = null;
        } else if (state.firstPortal != null && aimedAtPortal(eye, limit, state.firstPortal)) {
            state.firstPortal = null;
        } else return;

        StrangeFx.portalClose(player);
        StrangeContent.play(player.serverLevel(), player.position(), StrangeContent.PORTAL, .43f, .72f);
        StrangeEvents.tell(player, "portal_closed");
    }

    private static boolean aimedAtPortal(Vec3 eye, Vec3 limit, SpellSession.Portal portal) {
        return portal.plane().hitBy(portal.center(), eye, limit);
    }

    static void tick(ServerPlayer player, StrangeProgress progress) {
        var level = player.serverLevel();
        long now = level.getGameTime();
        var session = session(player);
        if (session.dimension != level.dimension()) {
            cleanup(player, true);
            session = session(player);
        }
        if (!player.isAlive() || player.isSpectator()) {
            cleanup(player, false);
            return;
        }
        if (!progress.initiated() && now >= session.scrollUntil) {
            cleanup(player, true);
            return;
        }
        endUnequippedEffects(player, session);
        record(player, session, now);
        if (session.ward != null) {
            if (session.ward.expired(now)) {
                session.ward = null;
                StrangeFx.shieldClose(player);
            } else session.ward.tick(player, now);
        }
        if (session.mirrorUntil > now && now % 5 == 0) {
            StrangeFx.field(player, session.mirrorRange, Palette.VISHANTI);
            for (var mob : SpatialMagic.nearby(player, player.position(), session.mirrorRange)) {
                if (mob.getTarget() == player || memory(mob, MemoryModuleType.ATTACK_TARGET) == player) {
                    clearAggro(mob, player);
                }
            }
        }
        if (session.body != null && (now >= session.flyingUntil || !player.hasEffect(StrangeContent.PROJECTION.get())
                || player.position().distanceToSqr(session.bodyLocation.pos()) > Math.pow(progress.data.getDouble("AstralRange"), 2))) {
            returnFromProjection(player);
        } else if (session.body == null && session.flyingUntil != 0) {
            if (!CloakFlight.worn(player) || now >= session.flyingUntil) {
                stopFlight(player, session, true);
            } else if (now % 5 == 0 && CloakFlight.active(player)) {
                StrangeFx.sparks(level, player.position().add(0, .73, 0), false, .19, 2);
            }
        }
        if (progress.initiated() && session.body == null && now >= session.regenAfter) {
            progress.setEnergy(progress.energy() + (12 + 4.2f * progress.rank(Stat.REGEN)) / 20f
                    + BookBonuses.manaPerTick(player));
        }
        if (player.hasEffect(StrangeContent.DARK_FORM.get()) && now % 10 == 0) {
            StrangeFx.sparks(level, player.getEyePosition().add(player.getLookAngle().scale(.42)), true, .23, 3);
        }
        if (MysticCurios.wearsSlingRing(player)) {
            SpatialMagic.gates(player, session, now);
        } else if (session.gate != null || session.firstPortal != null) {
            session.gate = null;
            session.firstPortal = null;
            StrangeFx.portalClose(player);
        }
        if (session.wave != null && !session.wave.tick(player, now)) session.wave = null;
        if (session.healing != null && !session.healing.tick(player, now)) session.healing = null;
        if (session.loop != null && !session.loop.tick(level, now)) session.loop = null;
    }

    static void endUnequippedEffects(ServerPlayer player, SpellSession state) {
        if (!MysticCurios.wearsEye(player)) TimeStop.stop(player);
        if (state == null) return;
        var level = player.serverLevel();
        boolean light = MysticCurios.wearsBook(player, false);
        boolean dark = MysticCurios.wearsBook(player, true);
        if (!light) {
            if (state.body != null) returnFromProjection(player);
            state.mirrorUntil = state.forgetUntil = 0;
            state.healing = null;
        }
        if (state.loop != null && !MysticCurios.wearsEye(player)) {
            state.loop.stop(level);
            state.loop = null;
        }
        if (!dark) player.removeEffect(StrangeContent.DARK_FORM.get());
        state.projections.removeIf(id -> {
            if (!(level.getEntity(id) instanceof ArcaneEcho echo)) return true;
            if (echo.role() == ArcaneEcho.SHADE ? dark : light) return false;
            echo.discard();
            return true;
        });
    }

    private static void record(ServerPlayer player, SpellSession session, long now) {
        var last = session.history.peekLast();
        if (last == null || last.time() != now) {
            session.history.addLast(snapshot(player, now));
        }
        while (!session.history.isEmpty() && session.history.peekFirst().time() < now - 205) {
            session.history.removeFirst();
        }
    }

    private static SpellSession.History snapshot(ServerPlayer player, long now) {
        return new SpellSession.History(now, player.position(), player.getYRot(), player.getXRot(), player.getHealth());
    }

    static void bindTick(Mob mob, long now) {
        var data = mob.getPersistentData();
        if (!data.contains(BOUND)) return;
        var binding = data.getCompound(BOUND);
        if (now >= binding.getLong("Until")) {
            data.remove(BOUND);
            return;
        }
        var lock = new Vec3(binding.getDouble("X"), mob.getY(), binding.getDouble("Z"));
        // Respect a subsequent teleport by another spell or another mod.
        if (lock.distanceToSqr(mob.position()) > 6.25) {
            data.remove(BOUND);
            return;
        }
        if (mob.level() instanceof ServerLevel level && SpatialMagic.free(level, mob, lock)) {
            mob.setPos(lock.x, lock.y, lock.z);
        }
        mob.getNavigation().stop();
        mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
        if (now % 5 == 0 && mob.level() instanceof ServerLevel level) {
            StrangeFx.bands(level, mob.position(), mob.getBbWidth() * .65 + .2, now);
        }
    }

    private static void clearAggro(Mob mob, Player caster) {
        if (mob.getTarget() == caster) mob.setTarget(null);
        if (mob.getLastHurtByMob() == caster) mob.setLastHurtByMob(null);
        if (memory(mob, MemoryModuleType.ATTACK_TARGET) == caster) {
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
        if (caster.getUUID().equals(memory(mob, MemoryModuleType.ANGRY_AT))) {
            mob.getBrain().eraseMemory(MemoryModuleType.ANGRY_AT);
        }
        if (mob instanceof NeutralMob neutral && caster.getUUID().equals(neutral.getPersistentAngerTarget())) {
            neutral.stopBeingAngry();
        }
    }

    private static <T> T memory(Mob mob, MemoryModuleType<T> type) {
        var entry = mob.getBrain().getMemoryInternal(type);
        return entry == null ? null : entry.orElse(null);
    }

    static boolean concealedFrom(ServerPlayer owner, LivingEntity mob) {
        if (owner.hasEffect(StrangeContent.PROJECTION.get())) return true;
        var session = current(owner);
        if (session == null) return false;
        long now = owner.serverLevel().getGameTime();
        return session.mirrorUntil > now && owner.distanceToSqr(mob) < session.mirrorRange * session.mirrorRange
                || session.forgetUntil > now && mob.getPersistentData().getLong(forgetKey(owner)) > now;
    }

    private static String forgetKey(Player player) { return "MysticArtsForget_" + player.getUUID(); }

    static ArcaneEcho decoy(ServerPlayer owner, LivingEntity attacker) {
        var session = current(owner);
        if (session == null) return null;
        ArcaneEcho nearest = null;
        double distance = 15 * 15;
        for (UUID id : session.projections) {
            if (owner.serverLevel().getEntity(id) instanceof ArcaneEcho echo && echo.isAlive() && echo.role() != ArcaneEcho.BODY
                    && attacker.distanceToSqr(echo) < distance && attacker.hasLineOfSight(echo)) {
                distance = attacker.distanceToSqr(echo);
                nearest = echo;
            }
        }
        return nearest;
    }

    static void startFlight(ServerPlayer player, SpellSession session, long until) {
        session.flyingUntil = until;
        session.mayFlyBefore = player.getAbilities().mayfly;
        session.flightGranted = !session.mayFlyBefore;
        if (session.flightGranted) StrangeProgress.of(player).data.putBoolean(FLIGHT_LEASE, true);
        player.getAbilities().mayfly = true;
        if (session.body != null) player.getAbilities().flying = true;
        player.fallDistance = 0;
        player.onUpdateAbilities();
        if (session.body == null) CloakFlight.launch(player, session);
    }

    static void stopFlight(ServerPlayer player, SpellSession session, boolean landing) {
        CloakFlight.release(player, session);
        session.flyingUntil = 0;
        if (session.flightGranted && !player.isCreative() && !player.isSpectator()) {
            player.getAbilities().flying = false;
            player.getAbilities().mayfly = session.mayFlyBefore;
            player.onUpdateAbilities();
            if (landing && player.isAlive() && !player.onGround()) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 82, 0, false, false));
            }
        }
        session.flightGranted = false;
        StrangeProgress.of(player).data.remove(FLIGHT_LEASE);
        session.regenAfter = player.serverLevel().getGameTime() + 25;
    }

    static void returnFromProjection(ServerPlayer player) {
        var session = current(player);
        if (session == null || session.body == null) return;
        var destination = session.bodyLocation;
        var body = player.serverLevel().getEntity(session.body);
        if (body != null) body.discard();
        session.body = null;
        if (player.isAlive() && destination != null && player.level().dimension() == session.dimension) {
            var pos = SpatialMagic.safe(player.serverLevel(), player, destination.pos());
            if (pos != null) player.connection.teleport(pos.x, pos.y, pos.z, destination.yaw(), destination.pitch());
        }
        session.bodyLocation = null;
        StrangeProgress.of(player).data.remove(ANCHOR);
        player.removeEffect(StrangeContent.PROJECTION.get());
        stopFlight(player, session, true);
        StrangeFx.burst(player.serverLevel(), player.position().add(0, 1, 0), Palette.VISHANTI, 1);
    }

    static void cleanup(ServerPlayer player, boolean alive) {
        TimeStop.stop(player);
        player.removeEffect(StrangeContent.DARK_FORM.get());
        var session = current(player);
        if (session == null) return;
        if (session.gate != null || session.firstPortal != null) StrangeFx.portalClose(player);
        if (alive) returnFromProjection(player);
        else if (session.body != null && player.serverLevel().getEntity(session.body) instanceof ArcaneEcho body) body.discard();
        if (session.flyingUntil != 0) stopFlight(player, session, false);
        var oldWorld = player.server.getLevel(session.dimension);
        if (oldWorld != null) {
            if (session.loop != null) session.loop.stop(oldWorld);
            for (var projection : session.projections) {
                if (oldWorld.getEntity(projection) instanceof ArcaneEcho echo) echo.discard();
            }
        }
        StrangeProgress.of(player).data.remove(ANCHOR);
        player.removeEffect(StrangeContent.PROJECTION.get());
        SESSIONS.remove(player.getUUID());
    }

    static void recoverFlight(ServerPlayer player) {
        CloakFlight.recover(player);
        var data = StrangeProgress.of(player).data;
        if (data.getBoolean(FLIGHT_LEASE) && !player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        data.remove(FLIGHT_LEASE);
        if (data.contains(ANCHOR)) {
            var anchor = data.getCompound(ANCHOR);
            if (player.level().dimension().location().equals(ResourceLocation.tryParse(anchor.getString("Dimension")))) {
                var pos = SpatialMagic.safe(player.serverLevel(), player,
                        new Vec3(anchor.getDouble("X"), anchor.getDouble("Y"), anchor.getDouble("Z")));
                if (pos != null) SpatialMagic.teleport(player, pos);
            }
            player.removeEffect(StrangeContent.PROJECTION.get());
        }
        data.remove(ANCHOR);
    }

    private static final class Casting {
        private final ServerPlayer player;
        private final StrangeProgress progress;
        private final SpellSession session;
        private final ServerLevel level;
        private final long now;
        private final int rank;
        private final double strength, distance, damageScale;

        Casting(ServerPlayer player, StrangeProgress progress, SpellSession session, int rank, long now) {
            this.player = player;
            this.progress = progress;
            this.session = session;
            level = player.serverLevel();
            this.rank = rank;
            var form = player.getEffect(StrangeContent.DARK_FORM.get());
            double formMultiplier = form == null ? 1 : 1.36 + .15 * form.getAmplifier();
            strength = (1 + .16 * (rank - 1) + .14 * progress.rank(Stat.POWER)) * formMultiplier;
            distance = 1 + .10 * (rank - 1) + .12 * progress.rank(Stat.RANGE);
            damageScale = strength * MageScaling.DAMAGE_MULTIPLIER * BookBonuses.spellPower(player);
            this.now = now;
        }

        boolean apply(Spell spell) {
            return switch (spell) {
                case SHIELD -> shield(Long.MAX_VALUE);
                case PORTALS -> portals();
                case BANDS -> bands();
                case WHIP -> whip();
                case SPARKS -> sparks();
                case PUSH -> push();
                case LEVITATION -> levitate();
                case MIRROR -> mirror();
                case ASTRAL -> astral();
                case EYE -> eye();
                case LOOP -> loop();
                case TIME_STOP -> stopTime();
                case OBLIVION -> oblivion();
                case CLONES -> summon(false);
                case HEALING -> heal();
                case DARK_BEAM -> darkBeam();
                case SHADES -> summon(true);
                case SOUL_STEAL -> soul();
                case DREAMWALK -> dreamwalk();
                case DARK_FORM -> darkForm();
                case INSCRIPTION -> false;
            };
        }

        boolean stopTime() {
            if (!TimeStop.start(player, progress)) return false;
            StrangeFx.burst(level, player.position().add(0, 1, 0), Palette.AGAMOTTO, 5.2);
            StrangeFx.disk(level, player.position().add(0, .14, 0), UP, 8, Palette.AGAMOTTO);
            sound(StrangeContent.TIME);
            StrangeEvents.tell(player, "time_stop", TimeStop.DURATION_SECONDS);
            return true;
        }

        boolean shield(long expires) {
            session.ward = new SeraphimWard(rank, expires);
            session.ward.tick(player, now);
            StrangeFx.disk(level, SeraphimWard.center(player), player.getLookAngle(), 2.2, Palette.ORDINARY);
            sound(StrangeContent.GUARD);
            return true;
        }

        boolean portals() {
            if (!MysticCurios.wearsSlingRing(player)) return fail("ring");
            long expires = now + 600;
            var anchor = SpatialMagic.portal(player, 40 * distance, expires);
            if (anchor == null) return fail(player.isShiftKeyDown() ? "safe_point" : "portal_surface");
            var first = session.firstPortal;
            if (first == null || first.expires() <= now) {
                session.firstPortal = anchor;
                StrangeEvents.tell(player, "portal_first");
            } else {
                double separation = first.center().distanceTo(anchor.center());
                if (separation < 3 || separation > 96 * distance) return fail("portal_range");
                session.gate = new SpellSession.Gate(first, anchor, expires, new HashSet<>());
                session.firstPortal = null;
                StrangeEvents.tell(player, "portal_open", (expires - now) / 20);
                StrangeContent.play(level, anchor.center(), StrangeContent.RESONANCE, .26f, .79f);
            }
            StrangeFx.disk(level, anchor.center(), anchor.plane().normal(), PortalPlane.HALF_WIDTH, false, 0, 38);
            sound(StrangeContent.PORTAL);
            return true;
        }

        boolean bands() {
            Vec3 end = SpatialMagic.aim(player, 28 * distance);
            if (!(SpatialMagic.target(player, end, false) instanceof Mob target)) return fail("target");
            var targets = new ArrayList<Mob>();
            targets.add(target);
            for (var mob : SpatialMagic.nearby(player, target.position(), (2.1 + .64 * rank) * distance)) {
                if (mob != target && targets.size() < 3 + rank && player.hasLineOfSight(mob)) targets.add(mob);
            }
            int duration = 180 + 30 * (rank - 1);
            for (var mob : targets) {
                var pos = mob.position();
                var data = new CompoundTag();
                data.putDouble("X", pos.x);
                data.putDouble("Z", pos.z);
                data.putLong("Until", now + duration);
                mob.getPersistentData().put(BOUND, data);
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                        duration, 8, false, false));
                hit(mob, 2.5);
                StrangeFx.bands(level, pos, mob.getBbWidth() * .65 + .2, now);
            }
            StrangeFx.burst(level, target.getBoundingBox().getCenter(), false, 2.15);
            sound(StrangeContent.CAST);
            return true;
        }

        boolean whip() {
            double reach = 32 * distance;
            var end = SpatialMagic.aim(player, reach);
            var target = SpatialMagic.target(player, end, false);
            boolean grapple = player.isShiftKeyDown() || target == null;
            if (grapple && end.distanceToSqr(player.getEyePosition()) >= Math.pow(reach - .08, 2)) return fail("target");
            if (grapple) {
                var pull = end.subtract(player.getEyePosition()).normalize();
                double impulse = Math.min(4.6, strength * 2.1);
                player.push(pull.x * impulse, Math.max(.23, pull.y * impulse), pull.z * impulse);
                player.hurtMarked = true;
                player.fallDistance = 0;
            } else {
                var pull = player.position().subtract(target.position()).normalize();
                double impulse = Math.min(6.0, strength * 2.55);
                target.push(pull.x * impulse, .34, pull.z * impulse);
                target.hurtMarked = true;
                hit(target, 4.35);
                end = target.getBoundingBox().getCenter();
                int forks = rank;
                for (var other : SpatialMagic.nearby(player, target.position(), 7 * distance)) {
                    if (forks == 0) break;
                    if (other == target || !player.hasLineOfSight(other)) continue;
                    Vec3 tug = target.position().subtract(other.position()).normalize();
                    double forkImpulse = Math.min(4.2, strength * 1.65);
                    other.push(tug.x * forkImpulse, .30, tug.z * forkImpulse);
                    other.hurtMarked = true;
                    hit(other, 2.8);
                    StrangeFx.beam(level, end, other.getBoundingBox().getCenter(), false, true);
                    forks--;
                }
            }
            StrangeFx.beam(level, player.getEyePosition(), end, false, true);
            StrangeFx.burst(level, end, false, 1.45);
            sound(StrangeContent.CAST);
            return true;
        }

        boolean sparks() {
            for (var mob : SpatialMagic.cone(player, 8.2 * distance, .29)) {
                if (hit(mob, 6)) mob.setSecondsOnFire(4 + rank);
            }
            Vec3 facing = player.getLookAngle();
            Vec3 at = player.getEyePosition().add(facing.scale(3.1));
            StrangeFx.disk(level, at, facing, 2.05, Palette.ORDINARY);
            StrangeFx.shockwave(level, at, facing, 2.7 * distance, false);
            StrangeFx.burst(level, at, false, 2.4);
            sound(StrangeContent.CAST);
            return true;
        }

        boolean push() {
            session.wave = new ForceWave(player.position(), player.getLookAngle(), 17.25 * distance, strength, damageScale, now);
            session.wave.tick(player, now);
            sound(StrangeContent.GUARD);
            return true;
        }

        boolean levitate() {
            if (player.isPassenger()) return fail("safe_point");
            if (CloakFlight.worn(player)) {
                startFlight(player, session, now + 330 + 58 * rank + 100 * progress.rank(Stat.FLIGHT));
            } else {
                player.push(0, .82 + .31 * strength, 0);
                player.hurtMarked = true;
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 90 + 14 * rank + 30 * progress.rank(Stat.FLIGHT),
                        0, false, false));
            }
            StrangeFx.disk(level, player.position(), UP, 3.0, Palette.ORDINARY);
            StrangeFx.burst(level, player.position().add(0, .3, 0), false, 2.5);
            sound(StrangeContent.CLOTH);
            return true;
        }

        boolean mirror() {
            session.mirrorUntil = now + 320 + 45L * (rank - 1);
            session.mirrorRange = 16 * distance;
            for (var mob : SpatialMagic.nearby(player, player.position(), session.mirrorRange)) {
                clearAggro(mob, player);
                var away = mob.position().subtract(player.position()).normalize().scale(2.7 * strength);
                var shift = SpatialMagic.safe(level, mob, mob.position().add(-away.z, 0, away.x));
                if (shift != null) SpatialMagic.teleport(mob, shift);
            }
            StrangeFx.ritual(level, player.position().add(0, .2, 0), Palette.VISHANTI);
            sound(StrangeContent.TIME);
            return true;
        }

        boolean astral() {
            if (player.isPassenger() || session.flyingUntil != 0 || !SpatialMagic.free(level, player, player.position())) {
                return fail("safe_point");
            }
            var origin = snapshot(player, now);
            int duration = 520 + 55 * (rank - 1);
            var body = ArcaneEcho.summon(player, origin.pos(), ArcaneEcho.BODY, duration + 20, rank);
            if (body == null) return fail("safe_point");
            session.body = body.getUUID();
            session.bodyLocation = origin;
            var anchor = new CompoundTag();
            anchor.putDouble("X", origin.pos().x);
            anchor.putDouble("Y", origin.pos().y);
            anchor.putDouble("Z", origin.pos().z);
            anchor.putString("Dimension", player.level().dimension().location().toString());
            progress.data.put(ANCHOR, anchor);
            startFlight(player, session, now + duration);
            player.addEffect(new MobEffectInstance(StrangeContent.PROJECTION.get(), duration + 5, 0, false, false));
            var rose = player.position().add(0, 1, 0);
            if (SpatialMagic.free(level, player, rose)) SpatialMagic.teleport(player, rose);
            var limit = 20 + 5.5 * rank + 2.3 * progress.rank(Stat.RANGE);
            progress.data.putDouble("AstralRange", limit);
            StrangeFx.burst(level, origin.pos().add(0, 1, 0), Palette.VISHANTI, 2.65);
            sound(StrangeContent.TIME);
            return true;
        }

        boolean eye() {
            long then = now - 200;
            var past = session.history.stream().filter(frame -> frame.time() == then).findFirst().orElse(null);
            if (past == null) return fail("history");
            if (!SpatialMagic.free(level, player, past.pos())) return fail("safe_point");
            if (player.position().distanceToSqr(past.pos()) > Math.pow(76 * distance, 2)) return fail("rewind_range");
            StrangeFx.beam(level, player.getEyePosition(), past.pos().add(0, 1.6, 0), Palette.AGAMOTTO, true);
            StrangeFx.burst(level, player.position().add(0, 1, 0), Palette.AGAMOTTO, 2.25);
            player.stopRiding();
            player.connection.teleport(past.pos().x, past.pos().y, past.pos().z, past.yaw(), past.pitch());
            player.fallDistance = 0;
            player.setDeltaMovement(Vec3.ZERO);
            player.setHealth(Math.min(player.getMaxHealth(), Math.max(player.getHealth(), past.health())));
            StrangeFx.burst(level, past.pos().add(0, 1, 0), Palette.AGAMOTTO, 2.5);
            sound(StrangeContent.TIME);
            return true;
        }

        boolean loop() {
            Vec3 point = player.position();
            double range = 11.5 * distance;
            var mobs = SpatialMagic.nearby(player, point, range).stream()
                    .filter(mob -> !mob.getPersistentData().contains(TimeLoop.LEASE))
                    .limit(7 + 4L * rank).toList();
            if (mobs.isEmpty()) return fail("target");
            if (session.loop != null) session.loop.stop(level);
            session.loop = new TimeLoop(now, 280 + 30 * (rank - 1), point, range, mobs);
            sound(StrangeContent.TIME);
            return true;
        }

        boolean oblivion() {
            long until = now + Math.round((180 + 25 * rank) * strength);
            double range = 20 * distance;
            for (var mob : SpatialMagic.nearby(player, player.position(), range)) {
                clearAggro(mob, player);
                mob.getPersistentData().putLong(forgetKey(player), until);
            }
            session.forgetUntil = until;
            StrangeFx.disk(level, player.position().add(0, .22, 0), UP, range, Palette.VISHANTI);
            sound(StrangeContent.TIME);
            return true;
        }

        boolean summon(boolean shades) {
            int role = shades ? ArcaneEcho.SHADE : ArcaneEcho.CLONE;
            int count = shades ? 3 : Math.min(2, rank);
            session.projections.removeIf(id -> !(level.getEntity(id) instanceof ArcaneEcho echo) || !echo.isAlive());
            var previous = session.projections.stream().filter(id -> level.getEntity(id) instanceof ArcaneEcho echo
                    && echo.role() == role).toList();
            var spawned = new ArrayList<ArcaneEcho>();
            for (int i = 0; i < count; i++) {
                double angle = player.getYRot() * Math.PI / 180 + i * 2 * Math.PI / count;
                Vec3 spot = player.position().add(Math.cos(angle) * 3.25, 0, Math.sin(angle) * 3.25);
                spot = SpatialMagic.safe(level, player, spot);
                if (spot == null) continue;
                var echo = ArcaneEcho.summon(player, spot, role, (int) (420 * strength), rank);
                if (echo != null) spawned.add(echo);
            }
            if (spawned.isEmpty()) return fail("safe_point");
            for (var id : previous) {
                if (level.getEntity(id) instanceof ArcaneEcho echo) echo.discard();
                session.projections.remove(id);
            }
            for (var echo : spawned) {
                session.projections.add(echo.getUUID());
                StrangeFx.burst(level, echo.position().add(0, 1, 0),
                        shades ? Palette.DARKHOLD : Palette.VISHANTI, 1.55);
            }
            for (var mob : SpatialMagic.nearby(player, player.position(), 20 * distance)) {
                if (mob.getTarget() == player) {
                    var decoy = decoy(player, mob);
                    if (decoy != null) mob.setTarget(decoy);
                }
            }
            sound(shades ? StrangeContent.WHISPER : StrangeContent.TIME);
            return true;
        }

        boolean heal() {
            session.healing = new HealingCircle(player.position(), 11 * distance, 7.5 * strength, now);
            sound(StrangeContent.HEAL);
            return true;
        }

        boolean darkBeam() {
            var end = SpatialMagic.aim(player, 40 * distance);
            var targets = SpatialMagic.targets(player, end, false);
            int penetration = 2 + rank / 2;
            int limit = Math.min(targets.size(), penetration);
            for (int i = 0; i < limit; i++) {
                var target = targets.get(i);
                hit(target, 9.1 * Math.pow(.80, i));
                StrangeFx.burst(level, target.getBoundingBox().getCenter(), true, 2.05);
            }
            if (limit == penetration) {
                end = targets.get(limit - 1).getBoundingBox().getCenter();
            }
            StrangeFx.beam(level, player.getEyePosition(), end, true, false);
            sound(StrangeContent.DARK);
            return true;
        }

        boolean soul() {
            var end = SpatialMagic.aim(player, 30 * distance);
            var target = SpatialMagic.target(player, end, false);
            if (target == null || !hit(target, 7.1)) return fail("target");
            player.heal((float) (13.2 * strength));
            StrangeFx.burst(level, target.getBoundingBox().getCenter(), true, 1.7);
            StrangeFx.beam(level, target.getBoundingBox().getCenter(), player.getEyePosition(), true, true);
            sound(StrangeContent.WHISPER);
            return true;
        }

        boolean dreamwalk() {
            var end = SpatialMagic.aim(player, 48 * distance);
            var target = SpatialMagic.target(player, end, true);
            var location = target == null ? end.subtract(player.getLookAngle().scale(.82))
                    : target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(1.4));
            var point = SpatialMagic.safe(level, player, location);
            if (point == null) return fail("safe_point");
            StrangeFx.burst(level, player.position().add(0, 1, 0), true, 2.2);
            SpatialMagic.teleport(player, point);
            StrangeFx.burst(level, point.add(0, 1, 0), true, 2.55);
            StrangeContent.play(level, point, StrangeContent.WHISPER, .8f, .9f);
            return true;
        }

        boolean darkForm() {
            player.addEffect(new MobEffectInstance(StrangeContent.DARK_FORM.get(),
                    290 + 55 * rank + 40 * progress.rank(Stat.POWER), (rank - 1) / 2, false, false));
            StrangeFx.burst(level, player.position().add(0, .95, 0), true, 3.45);
            StrangeFx.disk(level, player.position().add(0, .15, 0), UP, 4.2, Palette.DARKHOLD);
            sound(StrangeContent.WHISPER);
            return true;
        }

        private boolean hit(LivingEntity entity, double damage) {
            return entity.hurt(level.damageSources().indirectMagic(player, player), (float) (damage * damageScale));
        }

        private boolean fail(String reason) {
            StrangeEvents.tell(player, reason);
            return false;
        }

        private void sound(net.minecraftforge.registries.RegistryObject<net.minecraft.sounds.SoundEvent> event) {
            StrangeContent.play(level, player.position(), event, .75f, .95f + level.random.nextFloat() * .13f);
        }
    }
}
