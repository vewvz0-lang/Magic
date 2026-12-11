package dev.doomarts.mixin;

import dev.doomarts.DoomArts;
import dev.doomarts.DoomSuit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Inventory.class)
public abstract class DoomArmorWear {
    @Inject(method = {"hurtArmor", "m_150072_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void doomarts$guardDurability(DamageSource source, float amount, int[] slots, CallbackInfo callback) {
        if (amount > 0 && ((Inventory) (Object) this).player instanceof ServerPlayer player
                && DoomArts.isInitiated(player) && DoomSuit.wornBy(player)
                && player.getRandom().nextInt(3) != 0) callback.cancel();
    }
}
