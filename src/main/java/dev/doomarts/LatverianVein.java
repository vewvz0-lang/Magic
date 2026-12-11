package dev.doomarts;

import java.util.ArrayList;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class LatverianVein extends Feature<NoneFeatureConfiguration> {
    private static final Direction[] SIDES = Direction.values();

    LatverianVein() { super(NoneFeatureConfiguration.CODEC); }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel world = context.level();
        if (!world.getLevel().dimension().equals(Level.NETHER)) return false;
        var random = context.random();
        var chunk = new ChunkPos(context.origin());
        int low = Math.min(DoomConfig.MIN_Y.get(), DoomConfig.MAX_Y.get());
        int high = Math.max(DoomConfig.MIN_Y.get(), DoomConfig.MAX_Y.get());
        int count = between(random, DoomConfig.VEINS_MIN.get(), DoomConfig.VEINS_MAX.get());
        boolean placed = false;
        for (int i = 0; i < count; i++) {
            int size = between(random, DoomConfig.SIZE_MIN.get(), DoomConfig.SIZE_MAX.get());
            for (int attempt = 0; attempt < 8; attempt++) {
                var start = new BlockPos(chunk.getMinBlockX() + random.nextInt(16),
                        random.nextIntBetweenInclusive(low, high), chunk.getMinBlockZ() + random.nextInt(16));
                if (!world.getBlockState(start).is(BlockTags.BASE_STONE_NETHER)) continue;
                var vein = new ArrayList<BlockPos>();
                var visited = new HashSet<BlockPos>();
                vein.add(start);
                visited.add(start);
                while (vein.size() < size) {
                    var neighbors = new ArrayList<BlockPos>();
                    for (BlockPos block : vein) {
                        for (Direction side : SIDES) {
                            var point = block.relative(side);
                            if (point.getY() >= low && point.getY() <= high
                                    && (point.getX() >> 4) == chunk.x && (point.getZ() >> 4) == chunk.z
                                    && visited.add(point) && world.getBlockState(point).is(BlockTags.BASE_STONE_NETHER)) {
                                neighbors.add(point);
                            }
                        }
                    }
                    if (neighbors.isEmpty()) break;
                    vein.add(neighbors.get(random.nextInt(neighbors.size())));
                    visited.clear();
                    visited.addAll(vein);
                }
                if (vein.size() != size) continue;
                for (BlockPos point : vein) setBlock(world, point, DoomContent.ORE.get().defaultBlockState());
                placed = true;
                break;
            }
        }
        return placed;
    }

    private static int between(RandomSource random, int first, int second) {
        return random.nextIntBetweenInclusive(Math.min(first, second), Math.max(first, second));
    }
}
