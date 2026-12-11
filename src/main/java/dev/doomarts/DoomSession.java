package dev.doomarts;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

final class DoomSession {
    final ResourceKey<Level> dimension;
    final Map<UUID, Long> provoked = new HashMap<>();
    DoomSpells.Held held;
    long regenAt;
    boolean flightGranted;
    boolean grounded;
    boolean mayFlyBeforeCircle;
    long boostUntil;
    long nextWheel;
    float originalSpeed = .05f;
    boolean speedApplied;
    boolean flying;

    DoomSession(ResourceKey<Level> dimension) {
        this.dimension = dimension;
    }
}
