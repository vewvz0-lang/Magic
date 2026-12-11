package dev.doomarts;

import net.minecraftforge.common.ForgeConfigSpec;

public final class DoomConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.IntValue MIN_Y, MAX_Y, VEINS_MIN, VEINS_MAX, SIZE_MIN, SIZE_MAX;
    static final ForgeConfigSpec SPEC;

    static {
        BUILDER.push("ore");
        MIN_Y = BUILDER.defineInRange("minY", 8, 0, 127);
        MAX_Y = BUILDER.defineInRange("maxY", 22, 0, 127);
        VEINS_MIN = BUILDER.defineInRange("minVeinsPerChunk", 3, 0, 24);
        VEINS_MAX = BUILDER.defineInRange("maxVeinsPerChunk", 5, 0, 24);
        SIZE_MIN = BUILDER.defineInRange("minVeinSize", 2, 1, 16);
        SIZE_MAX = BUILDER.defineInRange("maxVeinSize", 4, 1, 16);
        BUILDER.pop();
        SPEC = BUILDER.build();
    }

}
