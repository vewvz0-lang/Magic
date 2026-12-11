package dev.doomarts;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class DoomFlight {
    private static final String FLIGHT_LEASE = "FlightGranted";
    private static final String GROUND_LEASE = "FlightSuppressed";

    private DoomFlight() {}

    static boolean qualified(ServerPlayer player, DoomProgress progress) {
        return progress.initiated() && DoomSuit.wornBy(player);
    }

    static int step(DoomProgress progress) {
        return Mth.clamp(progress.data.getInt("OverdriveStep"), 0, 9) + 1;
    }

    static boolean boosting(ServerPlayer player, DoomProgress progress, DoomSession state, long now) {
        return state != null && !state.grounded && state.boostUntil > now && player.getAbilities().flying
                && qualified(player, progress);
    }

    static void input(ServerPlayer player, boolean ctrl, int delta) {
        var progress = DoomProgress.of(player);
        var state = DoomSpells.session(player);
        long now = player.serverLevel().getGameTime();
        if (!ctrl || !player.isAlive() || player.isSpectator() || state.grounded
                || !qualified(player, progress) || !player.getAbilities().flying) {
            state.boostUntil = 0;
            return;
        }
        state.boostUntil = now + 12;
        if (delta != 0 && now >= state.nextWheel) {
            progress.data.putInt("OverdriveStep", Mth.clamp(step(progress) - 1 + Integer.signum(delta), 0, 9));
            state.nextWheel = now + 2;
            DoomNetwork.sync(player);
        }
    }

    static void tick(ServerPlayer player, DoomProgress progress, DoomSession state, boolean trapped, long now) {
        var abilities = player.getAbilities();
        if (trapped && !player.isSpectator()) {
            if (!state.grounded) {
                state.grounded = true;
                state.mayFlyBeforeCircle = abilities.mayfly && !state.flightGranted;
                progress.data.putBoolean(GROUND_LEASE, state.mayFlyBeforeCircle);
            }
            if (abilities.flying || abilities.mayfly) {
                abilities.flying = false;
                abilities.mayfly = false;
                player.onUpdateAbilities();
            }
            if (player.isFallFlying()) player.stopFallFlying();
            return;
        }
        boolean dirty = restoreGround(player, progress, state);
        boolean mayFly = player.isAlive() && qualified(player, progress) && !player.isPassenger() && !player.isSpectator();
        if (mayFly && !abilities.mayfly) {
            state.flightGranted = true;
            abilities.mayfly = true;
            progress.data.putBoolean(FLIGHT_LEASE, true);
            dirty = true;
        } else if (!mayFly && state.flightGranted) {
            dirty |= removeLease(player, progress, state);
        }
        if (mayFly) {
            if (!state.speedApplied) {
                state.originalSpeed = abilities.getFlyingSpeed();
                state.speedApplied = true;
            }
            float speed = .095f + .012f * progress.rank(Art.FLIGHT) + .012f * progress.rank(Art.STAT_FLIGHT);
            boolean boosted = boosting(player, progress, state, now);
            if (boosted) {
                speed += .075f + .026f * step(progress) + .016f * progress.rank(Art.OVERDRIVE);
            }
            if (Math.abs(abilities.getFlyingSpeed() - speed) > .001f) {
                abilities.setFlyingSpeed(speed);
                dirty = true;
            }
            if (abilities.flying && now % 5 == 0) {
                var engine = player.position().add(0, .18, 0);
                var look = player.getLookAngle();
                var heading = new Vec3(look.x, 0, look.z).normalize();
                var thrust = heading.scale(boosted ? -.74 : -.12).add(0, -.69, 0).normalize();
                DoomFx.emit(player, DoomFx.Shape.THRUST, engine, thrust, boosted ? 1.58f : .68f, DoomFx.GREEN, 7);
                DoomFx.sparks(player.serverLevel(), engine, boosted ? 3 : 2, .19);
            }
        } else {
            dirty |= restoreSpeed(player, state);
        }
        boolean flying = mayFly && abilities.flying;
        if (state.flying != flying) {
            state.flying = flying;
            DoomFx.sound(player, player.position(), DoomContent.SERVO.get(), .60f, flying ? .89f : .73f);
        }
        if (dirty) player.onUpdateAbilities();
    }

    static void logout(ServerPlayer player, DoomProgress progress, DoomSession state) {
        boolean dirty = restoreGround(player, progress, state);
        dirty |= removeLease(player, progress, state);
        dirty |= restoreSpeed(player, state);
        if (dirty && player.connection != null) player.onUpdateAbilities();
    }

    static void recover(ServerPlayer player, DoomProgress progress) {
        var abilities = player.getAbilities();
        if (progress.data.getBoolean(FLIGHT_LEASE) && !player.isCreative() && !player.isSpectator()) {
            abilities.mayfly = false;
            abilities.flying = false;
            abilities.setFlyingSpeed(.05f);
        }
        if (progress.data.getBoolean(GROUND_LEASE) || player.isCreative() || player.isSpectator()) {
            abilities.mayfly = true;
        }
        progress.data.remove(FLIGHT_LEASE);
        progress.data.remove(GROUND_LEASE);
        player.onUpdateAbilities();
    }

    private static boolean restoreGround(ServerPlayer player, DoomProgress progress, DoomSession state) {
        if (!state.grounded) return false;
        state.grounded = false;
        progress.data.remove(GROUND_LEASE);
        if (state.mayFlyBeforeCircle || player.isCreative()) {
            player.getAbilities().mayfly = true;
        }
        return true;
    }

    private static boolean removeLease(ServerPlayer player, DoomProgress progress, DoomSession state) {
        if (!state.flightGranted) return false;
        state.flightGranted = false;
        state.boostUntil = 0;
        progress.data.remove(FLIGHT_LEASE);
        if (player.isCreative() || player.isSpectator()) return false;
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.fallDistance = 0;
        return true;
    }

    private static boolean restoreSpeed(ServerPlayer player, DoomSession state) {
        if (!state.speedApplied) return false;
        state.speedApplied = false;
        player.getAbilities().setFlyingSpeed(state.originalSpeed);
        return true;
    }
}
