package dev.mysticarts.mixin;

import dev.mysticarts.hero.strange.TimeStop;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class TimePlayerPackets {
    @Shadow(remap = false, aliases = "f_9736_") private boolean clientIsFloating;
    @Shadow(remap = false, aliases = "f_9738_") private boolean clientVehicleIsFloating;

    @Inject(method = {"tick", "m_9933_"}, at = @At("HEAD"), remap = false)
    private void mysticarts$holdPosition(CallbackInfo callback) {
        if (TimeStop.frozen(((ServerGamePacketListenerImpl) (Object) this).player)) {
            clientIsFloating = false;
            clientVehicleIsFloating = false;
        }
    }

    @Inject(method = {
            "handleMovePlayer", "m_7185_", "handleMoveVehicle", "m_5659_", "handlePlayerAction", "m_7502_",
            "handleUseItem", "m_5760_", "handleUseItemOn", "m_6371_", "handleInteract", "m_6946_",
            "handlePlayerCommand", "m_5681_", "handleContainerClick", "m_5914_", "handlePlayerAbilities", "m_6828_"
    }, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$pauseInput(CallbackInfo callback) {
        var player = ((ServerGamePacketListenerImpl) (Object) this).player;
        if (player.serverLevel().getServer().isSameThread() && TimeStop.frozen(player)) callback.cancel();
    }
}
