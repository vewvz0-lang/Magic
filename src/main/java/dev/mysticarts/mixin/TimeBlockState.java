package dev.mysticarts.mixin;

import dev.mysticarts.hero.strange.TimeStop;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class TimeBlockState {
    @Inject(method = {"randomTick", "m_222972_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$randomTick(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo callback) {
        if (TimeStop.frozen(level, pos)) callback.cancel();
    }

    @Inject(method = {"neighborChanged", "m_60690_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$neighborChanged(Level level, BlockPos pos, Block block, BlockPos from, boolean moving,
                                           CallbackInfo callback) {
        if (level instanceof ServerLevel server
                && TimeStop.deferNeighbor(server, (BlockState) (Object) this, pos, block, from, moving)) callback.cancel();
    }
}
