package dev.mysticarts.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.mysticarts.MysticArts;
import dev.mysticarts.hero.strange.ArcaneEcho;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;

final class EchoRenderer extends MobRenderer<ArcaneEcho, HumanoidModel<ArcaneEcho>> {
    private final Map<ArcaneEcho, Appearance> appearances = new WeakHashMap<>();

    EchoRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), .32f);
    }

    @Override
    public void render(ArcaneEcho echo, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (echo.level() instanceof ClientLevel level && echo.casterId().isPresent()) {
            var id = echo.casterId().orElseThrow();
            var appearance = appearances.get(echo);
            var connection = Minecraft.getInstance().getConnection();
            var info = connection == null ? null : connection.getPlayerInfo(id);
            var profile = info == null ? null : info.getProfile();
            if (appearance == null || !appearance.getUUID().equals(id)
                    || (profile != null && appearance.getGameProfile() != profile)) {
                if (profile == null) profile = new GameProfile(id, "Arcane Echo");
                appearance = new Appearance(level, profile);
                appearances.put(echo, appearance);
            }
            var renderer = entityRenderDispatcher.getSkinMap().get(appearance.getModelName());
            if (renderer instanceof PlayerRenderer playerRenderer) {
                appearance.copyFrom(echo);
                var offset = playerRenderer.getRenderOffset(appearance, partial);
                pose.pushPose();
                pose.translate(offset.x, offset.y, offset.z);
                playerRenderer.render(appearance, yaw, partial, pose, buffers, light);
                pose.popPose();
                return;
            }
        }
        super.render(echo, yaw, partial, pose, buffers, light);
    }

    @Override public ResourceLocation getTextureLocation(ArcaneEcho echo) {
        String texture = switch (echo.role()) {
            case ArcaneEcho.SHADE -> "shade";
            case ArcaneEcho.BODY -> "astral_body";
            default -> "clone";
        };
        return MysticArts.id("textures/entity/" + texture + ".png");
    }

    /** Client-only player model. It is never added to the level or ticked as an entity. */
    private static final class Appearance extends RemotePlayer {
        private int clothing;
        private int remainingUse = -1;
        private InteractionHand useHand = InteractionHand.MAIN_HAND;

        Appearance(ClientLevel level, GameProfile profile) {
            super(level, profile);
        }

        void copyFrom(ArcaneEcho echo) {
            setPos(echo.position());
            setYRot(echo.getYRot());
            setXRot(echo.getXRot());
            yRotO = echo.yRotO;
            xRotO = echo.xRotO;
            yBodyRot = echo.yBodyRot;
            yBodyRotO = echo.yBodyRotO;
            yHeadRot = echo.yHeadRot;
            yHeadRotO = echo.yHeadRotO;
            hurtTime = echo.hurtTime;
            deathTime = echo.deathTime;
            oAttackAnim = echo.oAttackAnim;
            attackAnim = echo.attackAnim;
            swingingArm = echo.swingingArm;
            setMainArm(echo.getMainArm());
            setPose(echo.mirrorsCrouch() ? Pose.CROUCHING : Pose.STANDING);
            setOnGround(echo.onGround());
            setDeltaMovement(echo.getDeltaMovement());
            setInvisible(echo.isInvisible());

            if (tickCount != echo.tickCount) {
                tickCount = echo.tickCount;
                walkAnimation.update(echo.walkAnimation.speed(), 1f);
                xCloakO = xCloak;
                yCloakO = yCloak;
                zCloakO = zCloak;
                xCloak = echo.getX();
                yCloak = echo.getY();
                zCloak = echo.getZ();
            }
            xo = echo.xo;
            yo = echo.yo;
            zo = echo.zo;

            var inventory = getInventory();
            inventory.items.set(0, echo.mirroredItem(EquipmentSlot.MAINHAND));
            inventory.offhand.set(0, echo.mirroredItem(EquipmentSlot.OFFHAND));
            for (var slot : EquipmentSlot.values()) {
                if (slot.getType() == EquipmentSlot.Type.ARMOR) {
                    inventory.armor.set(slot.getIndex(), echo.mirroredItem(slot));
                }
            }
            clothing = 0;
            for (var part : PlayerModelPart.values()) {
                if (echo.copiesModelPart(part)) clothing |= part.getMask();
            }
            useHand = echo.mirroredUseHand();
            remainingUse = echo.mirroredUseTicks();
        }

        @Override public boolean isModelPartShown(PlayerModelPart part) { return (clothing & part.getMask()) != 0; }
        @Override public boolean isUsingItem() { return remainingUse > 0 && !getItemInHand(useHand).isEmpty(); }
        @Override public InteractionHand getUsedItemHand() { return useHand; }
        @Override public ItemStack getUseItem() { return isUsingItem() ? getItemInHand(useHand) : ItemStack.EMPTY; }
        @Override public int getUseItemRemainingTicks() { return Math.max(0, remainingUse); }
        @Override public int getTicksUsingItem() { return isUsingItem() ? getUseItem().getUseDuration() - remainingUse : 0; }
    }
}
