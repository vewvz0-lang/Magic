package dev.mysticarts.mixin;

import dev.mysticarts.hero.strange.TimeStop;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.level.chunk.LevelChunk$BoundTickingBlockEntity", remap = false)
public abstract class TimeBlockEntity {
    @Shadow(aliases = "f_156428_") @Final private BlockEntity blockEntity;

    @Inject(method = {"tick", "m_142224_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$tickBlockEntity(CallbackInfo callback) {
        if (TimeStop.frozen(blockEntity.getLevel(), blockEntity.getBlockPos())) callback.cancel();
    }
}
