package dev.mysticarts.mixin;

import dev.mysticarts.hero.strange.TimeStop;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockEventData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
public abstract class TimeServerLevel {
    @Shadow(remap = false, aliases = "f_184048_") @Final
    private List<BlockEventData> blockEventsToReschedule;

    @Inject(method = {"tickNonPassenger", "m_8647_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$tickEntity(Entity entity, CallbackInfo callback) {
        if (TimeStop.frozen(entity)) callback.cancel();
    }

    @Inject(method = {"tickPassenger", "m_8662_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$tickRider(Entity vehicle, Entity rider, CallbackInfo callback) {
        if (TimeStop.frozen(rider)) callback.cancel();
    }

    @Inject(method = {"tickBlock", "m_184112_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$scheduledBlock(BlockPos pos, Block block, CallbackInfo callback) {
        var level = (ServerLevel) (Object) this;
        if (!TimeStop.frozen(level, pos)) return;
        level.scheduleTick(pos, block, 1);
        callback.cancel();
    }

    @Inject(method = {"tickFluid", "m_184076_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$scheduledFluid(BlockPos pos, Fluid fluid, CallbackInfo callback) {
        var level = (ServerLevel) (Object) this;
        if (!TimeStop.frozen(level, pos)) return;
        level.scheduleTick(pos, fluid, 1);
        callback.cancel();
    }

    @Inject(method = {"doBlockEvent", "m_8698_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$blockEvent(BlockEventData event, CallbackInfoReturnable<Boolean> callback) {
        if (!TimeStop.frozen((ServerLevel) (Object) this, event.pos())) return;
        blockEventsToReschedule.add(event);
        callback.setReturnValue(false);
    }
}
