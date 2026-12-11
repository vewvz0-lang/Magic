package dev.mysticarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mysticarts.MysticArts;
import dev.mysticarts.hero.strange.StrangeContent;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.threetag.palladium.entity.PalladiumPlayerExtension;

final class StrangePlayerLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final RenderType CLOAK_RENDER =
            RenderType.entityCutoutNoCull(MysticArts.id("textures/entity/levitation_cloak.png"));
    private static final RenderType EYE_RENDER = RenderType.eyes(MysticArts.id("textures/entity/dark_eyes.png"));

    private final ModelPart mantle, upper, middle, lower, leftTail, rightTail, eyes;

    StrangePlayerLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                       ModelPart cloakRoot, ModelPart eyesRoot) {
        super(parent);
        mantle = cloakRoot.getChild("mantle");
        upper = mantle.getChild("upper");
        middle = upper.getChild("middle");
        lower = middle.getChild("lower");
        leftTail = lower.getChild("left_tail");
        rightTail = lower.getChild("right_tail");
        eyes = eyesRoot.getChild("eyes");
    }

    static LayerDefinition cloakModel() {
        var mesh = new MeshDefinition();
        var mantle = mesh.getRoot().addOrReplaceChild("mantle", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -1.4f, 2.8f, 10, 3, 1)
                .texOffs(24, 0).addBox(-6.8f, -.55f, -2.4f, 3, 2, 6)
                .texOffs(49, 0).addBox(3.8f, -.55f, -2.4f, 3, 2, 6)
                .texOffs(0, 9).addBox(-5.4f, .95f, -2.65f, 2, 3, 1)
                .texOffs(9, 9).addBox(3.4f, .95f, -2.65f, 2, 3, 1)
                .texOffs(24, 10).addBox(-3.4f, 1.45f, -2.35f, 7, 1, 1), PartPose.ZERO);
        mantle.addOrReplaceChild("left_collar",
                CubeListBuilder.create().texOffs(45, 10).addBox(-1, -3.2f, -1.6f, 2, 4, 4),
                PartPose.offsetAndRotation(-5.55f, .35f, 1.65f, -.24f, -.32f, -.18f));
        mantle.addOrReplaceChild("right_collar",
                CubeListBuilder.create().texOffs(60, 10).addBox(-1, -3.2f, -1.6f, 2, 4, 4),
                PartPose.offsetAndRotation(5.55f, .35f, 1.65f, -.24f, .32f, .18f));

        var upper = mantle.addOrReplaceChild("upper",
                CubeListBuilder.create().texOffs(0, 21).addBox(-6.5f, 0, 0, 13, 6, 1),
                PartPose.offset(0, .75f, 2.58f));
        var middle = upper.addOrReplaceChild("middle",
                CubeListBuilder.create().texOffs(0, 31).addBox(-7, 0, 0, 14, 6, 1),
                PartPose.offset(0, 5.75f, .03f));
        var lower = middle.addOrReplaceChild("lower",
                CubeListBuilder.create().texOffs(0, 41).addBox(-7.5f, 0, 0, 15, 6, 1),
                PartPose.offset(0, 5.75f, .03f));
        lower.addOrReplaceChild("left_tail",
                CubeListBuilder.create().texOffs(36, 22).addBox(-3.5f, 0, 0, 7, 5, 1)
                        .texOffs(36, 32).addBox(-2.5f, 4.7f, .04f, 5, 1, 1),
                PartPose.offset(-3.98f, 5.65f, .03f));
        lower.addOrReplaceChild("right_tail",
                CubeListBuilder.create().texOffs(58, 22).addBox(-3.5f, 0, 0, 7, 6, 1)
                        .texOffs(58, 32).addBox(-2.5f, 5.7f, .04f, 5, 1, 1),
                PartPose.offset(3.98f, 5.65f, .03f));
        return LayerDefinition.create(mesh, 96, 64);
    }

    static LayerDefinition eyeModel() {
        var mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("eyes",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.2f, -4.15f, -4.26f, 2.1f, 1, .18f)
                        .texOffs(0, 0).addBox(1.1f, -4.15f, -4.26f, 2.1f, 1, .18f), PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float walk, float amplitude, float partial, float age, float yaw, float pitch) {
        if (player.isInvisible()) return;
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(StrangeContent.CLOAK.get())) {
            mantle.copyFrom(getParentModel().body);
            animateCloak(player, walk, amplitude, partial, age);
            mantle.render(pose, buffers.getBuffer(CLOAK_RENDER), light, OverlayTexture.NO_OVERLAY);
        }
        if (player.hasEffect(StrangeContent.DARK_FORM.get())) {
            eyes.copyFrom(getParentModel().head);
            eyes.render(pose, buffers.getBuffer(EYE_RENDER), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    1, .72f + .26f * Mth.sin(age * .17f), .65f, 1);
        }
    }

    private void animateCloak(AbstractClientPlayer player, float walk, float amplitude, float partial, float age) {
        var flight = player instanceof PalladiumPlayerExtension extension ? extension.palladium$getFlightHandler() : null;
        float hovering = flight == null ? 0 : flight.getHoveringAnimation(partial);
        float forwardFlight = flight == null ? 0 : flight.getFlightAnimation(partial);
        float boost = Mth.clamp((forwardFlight - 1) * .5f, 0, 1);

        double motionX = player.getX() - player.xOld;
        double motionZ = player.getZ() - player.zOld;
        float speed = Mth.clamp((float) Math.sqrt(motionX * motionX + motionZ * motionZ) * 2.6f, 0, 1);
        float yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        float lateral = Mth.clamp((float) (motionX * Mth.cos(yaw) + motionZ * Mth.sin(yaw)) * 1.6f, -.36f, .36f);
        float turning = Mth.clamp(Mth.wrapDegrees(player.yBodyRot - player.yBodyRotO) * .013f, -.4f, .4f);
        float lift = Mth.clamp((float) (player.yOld - player.getY()) * .5f, -.13f, .24f);
        float crouching = getParentModel().crouching ? .21f : 0;
        float phase = age * .24f + (player.getId() & 15);
        float wave = .055f + .072f * hovering + .092f * speed;
        float flutter = wave * .31f * boost * Mth.sin(age * .61f + (player.getId() & 15));
        float sway = (lateral + turning) * (.58f + boost * .26f);

        upper.xRot = .14f + crouching + .26f * speed + .14f * hovering + lift - .29f * boost
                + wave * .32f * Mth.sin(phase) + Mth.sin(walk * .7f) * .035f * amplitude;
        upper.zRot = sway * .26f;
        middle.xRot = -.10f + .085f * speed + .19f * hovering - .10f * boost + wave * Mth.sin(phase - .8f);
        middle.yRot = sway * .62f;
        middle.zRot = sway * .31f;
        lower.xRot = -.057f + .055f * hovering - .07f * boost + wave * 1.3f * Mth.sin(phase - 1.65f);
        lower.yRot = sway * .27f;
        lower.zRot = -.033f * Mth.cos(phase - 1.6f) + sway * .22f;
        leftTail.xRot = wave * 1.65f * Mth.sin(phase - 2.5f) - sway * .25f + flutter;
        rightTail.xRot = wave * 1.65f * Mth.sin(phase - 2.1f) + sway * .25f - flutter;
        leftTail.zRot = .075f + .055f * speed + .032f * Mth.sin(phase - 2.4f);
        rightTail.zRot = -.075f - .055f * speed - .032f * Mth.sin(phase - 2);
    }
}
