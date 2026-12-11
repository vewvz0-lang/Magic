package dev.mysticarts.hero.strange;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class SpellSession {
    ResourceKey<Level> dimension;
    final ArrayDeque<History> history = new ArrayDeque<>(208);
    SeraphimWard ward;
    long wardReadyAt;
    long mirrorUntil;
    double mirrorRange;
    long forgetUntil;
    long flyingUntil;
    boolean levitatingBeforeCloak;
    boolean mayFlyBefore;
    boolean flightGranted;
    UUID body;
    History bodyLocation;
    Portal firstPortal;
    Gate gate;
    TimeLoop loop;
    ForceWave wave;
    HealingCircle healing;
    VishantiInscription.Selection inscription;
    final Set<UUID> projections = new HashSet<>();
    long regenAfter;
    long scrollUntil;

    SpellSession(ResourceKey<Level> dimension) { this.dimension = dimension; }

    record History(long time, Vec3 pos, float yaw, float pitch, float health) {}
    record Portal(Vec3 center, PortalPlane plane, boolean onSurface, long expires) {}
    record Gate(Portal from, Portal to, long expires, Set<UUID> occupied) {}
}
