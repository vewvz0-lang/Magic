package dev.mysticarts.hero.strange;

import dev.mysticarts.network.TimeNetwork;
import dev.mysticarts.network.TimeNetwork.Origin;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class TimeStop {
    public static final double RADIUS = 100;
    static final int DURATION_SECONDS = 10;
    private static final double RADIUS_SQUARED = RADIUS * RADIUS;
    private static final String LAST_CAST = "TimeStopLastCast";
    private static final String LEGACY_READY_AT = "TimeStopReadyAt";
    private static final Map<ServerLevel, Field> SERVER = new IdentityHashMap<>();
    private static TimeNetwork.Snapshot client = TimeNetwork.Snapshot.EMPTY;

    private TimeStop() {}

    static boolean start(ServerPlayer owner, StrangeProgress progress) {
        var level = owner.serverLevel();
        long now = level.getGameTime();
        if (progress.data.contains(LEGACY_READY_AT)) {
            // Releases through 2.3.1 stored the end of their 90-second cooldown.
            progress.data.putLong(LAST_CAST, progress.data.getLong(LEGACY_READY_AT) - 1800);
            progress.data.remove(LEGACY_READY_AT);
        }
        long readyAt = progress.data.contains(LAST_CAST) ? progress.data.getLong(LAST_CAST) + Spell.TIME_STOP.cooldown : 0;
        if (now < readyAt) {
            StrangeEvents.tell(owner, "time_stop_cooldown", (readyAt - now + 19) / 20);
            return false;
        }
        owner.stopRiding();
        var field = SERVER.computeIfAbsent(level, key -> new Field());
        field.zones.put(owner.getUUID(), new Zone(owner, now + 20L * DURATION_SECONDS));
        progress.data.putLong(LAST_CAST, now);
        sync(level, field);
        return true;
    }

    static void stop(ServerPlayer owner) {
        var level = owner.serverLevel();
        var field = SERVER.get(level);
        if (field != null && field.zones.remove(owner.getUUID()) != null) sync(level, field);
    }

    static void tick(ServerLevel level) {
        var field = SERVER.get(level);
        if (field == null) return;
        long now = level.getGameTime();
        boolean changed = field.zones.values().removeIf(zone -> !zone.active(level, now)
                || !StrangeProgress.of(zone.owner()).hasSchool(Spell.School.AGAMOTTO));
        if (changed || (!field.zones.isEmpty() && now % 5 == 0)) sync(level, field);
        var ready = new ArrayList<Neighbor>();
        var iterator = field.neighbors.iterator();
        while (iterator.hasNext() && ready.size() < 4096) {
            var update = iterator.next();
            if (frozen(level, update.pos())) continue;
            iterator.remove();
            ready.add(update);
        }
        for (var update : ready) {
            if (level.hasChunkAt(update.pos()) && level.getBlockState(update.pos()) == update.state()) {
                level.neighborChanged(update.state(), update.pos(), update.block(), update.source(), update.moving());
            }
        }
        if (field.zones.isEmpty() && field.neighbors.isEmpty()) SERVER.remove(level);
    }

    static void unload(ServerLevel level) { SERVER.remove(level); }

    public static boolean frozen(Entity entity) {
        return frozen(entity.level(), entity.getUUID(), entity.getX(), entity.getY(), entity.getZ());
    }

    public static boolean insideField(Entity entity) {
        return frozen(entity.level(), null, entity.getX(), entity.getY(), entity.getZ());
    }

    public static boolean frozen(Level level, BlockPos pos) {
        return frozen(level, null, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5);
    }

    public static boolean frozen(Level level, double x, double y, double z) {
        return frozen(level, null, x, y, z);
    }

    public static boolean clientFieldActive() { return !client.origins().isEmpty(); }

    public static List<Origin> clientOrigins(Level level) {
        return level != null && level.dimension().location().equals(client.dimension()) ? client.origins() : List.of();
    }

    public static boolean deferNeighbor(ServerLevel level, BlockState state, BlockPos pos,
                                        Block block, BlockPos source, boolean moving) {
        if (!frozen(level, pos)) return false;
        SERVER.get(level).neighbors.add(new Neighbor(state, pos.immutable(), block, source.immutable(), moving));
        return true;
    }

    private static boolean frozen(Level level, UUID entity, double x, double y, double z) {
        if (level instanceof ServerLevel server) {
            var field = SERVER.get(server);
            if (field == null) return false;
            for (var zone : field.zones.values()) {
                if (!zone.owner().getUUID().equals(entity) && zone.active(server, server.getGameTime())
                        && close(zone.owner().position(), x, y, z)) return true;
            }
        } else {
            for (var origin : clientOrigins(level)) {
                if (!origin.owner().equals(entity) && close(origin.pos(), x, y, z)) return true;
            }
        }
        return false;
    }

    private static boolean close(Vec3 pos, double x, double y, double z) {
        return pos.distanceToSqr(x, y, z) <= RADIUS_SQUARED;
    }

    public static void receive(TimeNetwork.Snapshot snapshot) { client = snapshot; }

    private static void sync(ServerLevel level, Field field) {
        ResourceLocation dimension = level.dimension().location();
        List<Origin> origins = field.zones.values().stream()
                .map(zone -> new Origin(zone.owner().getUUID(), zone.owner().position())).toList();
        TimeNetwork.send(level, new TimeNetwork.Snapshot(dimension, origins));
    }

    private static final class Field {
        final Map<UUID, Zone> zones = new LinkedHashMap<>();
        final LinkedHashSet<Neighbor> neighbors = new LinkedHashSet<>();
    }

    private record Zone(ServerPlayer owner, long endsAt) {
        boolean active(ServerLevel level, long now) {
            return owner.level() == level && owner.isAlive() && !owner.isRemoved() && now < endsAt;
        }
    }

    private record Neighbor(BlockState state, BlockPos pos, Block block, BlockPos source, boolean moving) {}
}
