package dev.mysticarts.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientboundSetEntityDataPacket.class)
public abstract class PalladiumEntityDataThread {
    @Inject(method = {
            "handle(Lnet/minecraft/network/protocol/game/ClientGamePacketListener;)V",
            "m_5797_(Lnet/minecraft/network/protocol/game/ClientGamePacketListener;)V"
    }, at = @At("HEAD"), cancellable = true, remap = false)
    private void mysticarts$queueEntityData(ClientGamePacketListener handler, CallbackInfo callback) {
        if (!(handler instanceof ClientPacketListener listener)) return;
        // Queue before invoking the listener where Palladium reads the level at method entry.
        PacketUtils.ensureRunningOnSameThread((ClientboundSetEntityDataPacket) (Object) this, handler,
                Minecraft.getInstance());
        if (listener.getLevel() == null) callback.cancel();
    }
}
