package dev.doomarts.mixin;

import dev.doomarts.client.DoomVisuals;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class DoomCastingPose {
    @Inject(method = {"setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
            "m_6973_(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V"}, remap = false, at = @At("RETURN"))
    private void doomarts$extendHand(LivingEntity entity, float walk, float amount, float time,
                                     float yaw, float pitch, CallbackInfo callback) {
        if (!DoomVisuals.aiming(entity.getId())) return;
        var model = (PlayerModel<?>) (Object) this;
        boolean right = entity.getMainArm() == HumanoidArm.RIGHT;
        var arm = right ? model.rightArm : model.leftArm;
        arm.xRot = -1.49f + model.head.xRot * .82f;
        arm.yRot = model.head.yRot * .59f + (right ? -.065f : .065f);
        arm.zRot = right ? .035f : -.035f;
        (right ? model.rightSleeve : model.leftSleeve).copyFrom(arm);
    }
}
