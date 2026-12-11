package dev.mysticarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.mysticarts.MysticArts;
import dev.mysticarts.hero.strange.RitualBlock;
import dev.mysticarts.hero.strange.RitualVessel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;

final class RitualRenderer implements BlockEntityRenderer<RitualVessel> {
    private final ItemRenderer items;

    RitualRenderer(BlockEntityRendererProvider.Context ctx) { items = ctx.getItemRenderer(); }

    @Override public void render(RitualVessel vessel, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(vessel.getBlockState().getBlock() instanceof RitualBlock block) || vessel.getLevel() == null) return;
        double t = vessel.getLevel().getGameTime() % 12000 + partial;
        boolean occupied = !vessel.offering().isEmpty();
        boolean dark = block.kind.dark;
        float top = block.kind.pedestal ? .78f : .91f;
        float pulse = (float) ((Math.sin(t*.092 + vessel.getBlockPos().asLong()%31)+1)*.5);
        pose.pushPose();
        pose.translate(.5, top+.027, .5);
        pose.mulPose(Axis.YP.rotationDegrees((float) (t * (dark ? -2.2 : 1.8))));
        float radius = (block.kind.pedestal ? .39f : .61f) + pulse*.035f;
        glyph(pose,buffers,dark,radius,occupied ? .73f + .22f*pulse : .30f + .13f*pulse);
        if (occupied && !block.kind.pedestal) {
            pose.translate(0,.19+.035*pulse,0);
            pose.mulPose(Axis.YP.rotationDegrees((float)(-t*3.9)));
            glyph(pose,buffers,dark,.49f,.45f+.25f*pulse);
        }
        pose.popPose();
        if (occupied) {
            pose.pushPose();
            pose.translate(.5,top+.24+.06*pulse,.5);
            pose.mulPose(Axis.YP.rotationDegrees((float)(t*(dark ? -2.9 : 2.5))));
            pose.scale(.56f,.56f,.56f);
            items.renderStatic(vessel.offering(),ItemDisplayContext.GROUND,LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY,pose,buffers,vessel.getLevel(),(int)vessel.getBlockPos().asLong());
            pose.popPose();
        }
    }

    private static void glyph(PoseStack pose, MultiBufferSource buffers, boolean dark, float r, float alpha) {
        var sprite = MysticArts.id("textures/fx/" + (dark ? "dark" : "light") + "_seal.png");
        VertexConsumer vertex = buffers.getBuffer(RenderType.entityTranslucentEmissive(sprite));
        var p = pose.last();
        point(vertex,p,-r,-r,0,0,alpha);
        point(vertex,p,-r, r,0,1,alpha);
        point(vertex,p, r, r,1,1,alpha);
        point(vertex,p, r,-r,1,0,alpha);
    }

    private static void point(VertexConsumer vertex, PoseStack.Pose pose, float x, float z, float u, float v, float a) {
        vertex.vertex(pose.pose(),x,0,z).color(1f,1f,1f,a).uv(u,v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(),0,1,0).endVertex();
    }
}
