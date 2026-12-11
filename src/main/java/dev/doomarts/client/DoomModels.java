package dev.doomarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.doomarts.DoomArts;
import dev.doomarts.DoomBolt;
import dev.doomarts.DoomContent;
import dev.doomarts.LatverianAltar;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.ForgeRenderTypes;

public final class DoomModels {
    private static final ResourceLocation BOLT_TEX = DoomArts.id("textures/fx/latverian_core.png");

    private DoomModels() {}

    static final class AltarRenderer implements BlockEntityRenderer<LatverianAltar.Offering> {
        private final net.minecraft.client.renderer.entity.ItemRenderer items;

        AltarRenderer(BlockEntityRendererProvider.Context context) { items = context.getItemRenderer(); }

        @Override public void render(LatverianAltar.Offering vessel, float partial, PoseStack pose,
                                     MultiBufferSource buffers, int light, int overlay) {
            if (vessel.item().isEmpty() || vessel.getLevel() == null) return;
            float age = vessel.getLevel().getGameTime() % 10000 + partial;
            boolean base = vessel.getBlockState().is(DoomContent.PEDESTAL.get());
            pose.pushPose();
            pose.translate(.5, (base ? .99 : 1.13) + Math.sin(age * .12) * .055, .5);
            pose.mulPose(Axis.YP.rotationDegrees(age * 3.2f));
            pose.scale(.49f, .49f, .49f);
            items.renderStatic(vessel.item(), ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, pose, buffers, vessel.getLevel(), (int) vessel.getBlockPos().asLong());
            pose.popPose();
        }
    }

    static final class BoltRenderer extends EntityRenderer<DoomBolt> {
        BoltRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override public ResourceLocation getTextureLocation(DoomBolt bolt) { return BOLT_TEX; }

        @Override public void render(DoomBolt bolt, float yaw, float partial, PoseStack pose,
                                     MultiBufferSource buffers, int light) {
            float age = bolt.tickCount + partial;
            float pulse = 1 + .1f * (float) Math.sin(age * .75);
            var direction = bolt.getDeltaMovement().normalize();
            if (direction.lengthSqr() < .001) direction = new Vec3(0, 1, 0);
            DoomVisuals.crystal(buffers.getBuffer(DoomVisuals.CRYSTAL), pose.last(), Vec3.ZERO, direction,
                    .31 * pulse, .52, age * .37, 0xC4FFE0, 1);
            pose.pushPose();
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            pose.mulPose(Axis.ZP.rotationDegrees(age * 14));
            var glow = buffers.getBuffer(ForgeRenderTypes.getUnlitTranslucent(BOLT_TEX));
            sprite(glow, pose.last(), .70f * pulse, 0, 0x45F299, .46f);
            pose.popPose();
        }

        private static void sprite(com.mojang.blaze3d.vertex.VertexConsumer draw, PoseStack.Pose pose,
                                   float radius, float z, int color, float alpha) {
            DoomVisuals.vertex(draw, pose, -radius, -radius, z, 0, 1, color, alpha, 0, 0, 1);
            DoomVisuals.vertex(draw, pose, radius, -radius, z, 1, 1, color, alpha, 0, 0, 1);
            DoomVisuals.vertex(draw, pose, radius, radius, z, 1, 0, color, alpha, 0, 0, 1);
            DoomVisuals.vertex(draw, pose, -radius, radius, z, 0, 0, color, alpha, 0, 0, 1);
        }
    }
}
