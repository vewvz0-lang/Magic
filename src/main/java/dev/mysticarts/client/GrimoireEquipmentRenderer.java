package dev.mysticarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.doomarts.DoomContent;
import dev.mysticarts.MysticArts;
import dev.mysticarts.hero.strange.MysticCurios;
import dev.mysticarts.hero.strange.StrangeContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

@Mod.EventBusSubscriber(modid = MysticArts.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GrimoireEquipmentRenderer implements ICurioRenderer {
    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            CuriosRendererRegistry.register(StrangeContent.SLING_RING.get(), GrimoireEquipmentRenderer::new);
            CuriosRendererRegistry.register(StrangeContent.VISHANTI.get(), GrimoireEquipmentRenderer::new);
            CuriosRendererRegistry.register(StrangeContent.DARKHOLD.get(), GrimoireEquipmentRenderer::new);
            CuriosRendererRegistry.register(DoomContent.VISHANTI.get(), GrimoireEquipmentRenderer::new);
            CuriosRendererRegistry.register(DoomContent.DARKHOLD.get(), GrimoireEquipmentRenderer::new);
            CuriosRendererRegistry.register(StrangeContent.EYE.get(), GrimoireEquipmentRenderer::new);
            MinecraftForge.EVENT_BUS.addListener(GrimoireEquipmentRenderer::renderFirstPerson);
        });
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
            ItemStack stack, SlotContext slot, PoseStack pose, RenderLayerParent<T, M> parent,
            MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount,
            float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (slot.entity().isInvisible() || !(parent.getModel() instanceof HumanoidModel<?> model)) return;
        boolean ring = stack.is(StrangeContent.SLING_RING.get());
        boolean eye = stack.is(StrangeContent.EYE.get());
        if (ring && !MysticCurios.RING_SLOT.equals(slot.identifier())) return;
        if (eye && (!MysticCurios.NECKLACE_SLOT.equals(slot.identifier()) || slot.cosmetic())) return;
        if (!ring && !eye && (!MysticCurios.BOOK_SLOT.equals(slot.identifier()) || slot.index() != 0 || slot.cosmetic())) return;

        pose.pushPose();
        if (ring) {
            HumanoidArm arm = ringArm(slot);
            model.translateToHand(arm, pose);
            ringTransform(pose, arm);
        } else if (eye) {
            model.body.translateAndRotate(pose);
            pose.translate(0, .235f, -.172f);
            pose.mulPose(Axis.XP.rotationDegrees(180));
            pose.scale(.32f, .32f, .32f);
        } else {
            model.body.translateAndRotate(pose);
            pose.translate(.245f, .64f, .08f);
            pose.mulPose(Axis.XP.rotationDegrees(180));
            pose.mulPose(Axis.YP.rotationDegrees(78));
            pose.mulPose(Axis.ZP.rotationDegrees(-10));
            pose.scale(.42f, .42f, .42f);
        }
        renderEquipment(stack, slot.entity(), pose, buffers, light);
        pose.popPose();
    }

    private static void renderFirstPerson(RenderArmEvent event) {
        var player = event.getPlayer();
        if (player.isInvisible()) return;
        var arm = event.getArm();
        CuriosApi.getCuriosInventory(player).ifPresent(inventory -> {
            for (var ring : inventory.findCurios(MysticCurios.RING_SLOT)) {
                var slot = ring.slotContext();
                if (!slot.visible() || ringArm(slot) != arm || !ring.stack().is(StrangeContent.SLING_RING.get())) continue;
                var pose = event.getPoseStack();
                pose.pushPose();
                // Vanilla draws this arm from its unrotated model pivot in first person.
                float x = arm == HumanoidArm.RIGHT ? -5 : 5;
                float y = "slim".equals(player.getModelName()) ? 2.5f : 2;
                pose.translate(x / 16, y / 16, 0);
                ringTransform(pose, arm);
                renderEquipment(ring.stack(), player, pose, event.getMultiBufferSource(), event.getPackedLight());
                pose.popPose();
                break;
            }
        });
    }

    private static HumanoidArm ringArm(SlotContext slot) {
        HumanoidArm mainArm = slot.entity().getMainArm();
        return (slot.index() & 1) == 0 ? mainArm : mainArm.getOpposite();
    }

    private static void ringTransform(PoseStack pose, HumanoidArm arm) {
        float side = arm == HumanoidArm.RIGHT ? -1 : 1;
        pose.translate(side * .060f, .536f, -.105f);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.ZP.rotationDegrees(side * 6));
        pose.scale(.32f, .32f, .32f);
    }

    private static void renderEquipment(ItemStack stack, LivingEntity wearer, PoseStack pose,
                                        MultiBufferSource buffers, int light) {
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED,
                light, OverlayTexture.NO_OVERLAY, pose, buffers, wearer.level(), wearer.getId());
    }
}
