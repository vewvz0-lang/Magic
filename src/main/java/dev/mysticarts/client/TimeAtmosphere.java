package dev.mysticarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.mysticarts.MysticArts;
import dev.mysticarts.hero.strange.TimeStop;
import dev.mysticarts.network.TimeNetwork.Origin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MysticArts.ID, value = Dist.CLIENT)
public final class TimeAtmosphere {
    private static final ResourceLocation VEIL = MysticArts.id("textures/fx/time_veil.png");
    private static final ResourceLocation GLINT = MysticArts.id("textures/fx/time_glint.png");
    private static final ResourceLocation VIGNETTE = MysticArts.id("textures/gui/time_vignette.png");
    private static final RenderType SHELL = RenderType.entityTranslucentEmissive(VEIL);
    private static final RenderType MOTES = RenderType.entityTranslucentEmissive(GLINT);
    private static final MultiBufferSource.BufferSource DRAW = MultiBufferSource.immediate(new BufferBuilder(524_288));
    private static final int SLICES = 64;
    private static final int STACKS = 28;
    private static final double CELL = 4;
    private static final Vec3[][] SPHERE = sphere();
    private static ClientLevel world;
    private static float interior;

    private TimeAtmosphere() {}

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var minecraft = Minecraft.getInstance();
        if (world != minecraft.level) {
            world = minecraft.level;
            interior = 0;
        }
        boolean inside = minecraft.player != null && TimeStop.insideField(minecraft.player);
        interior = Mth.clamp(interior + (inside ? .145f : -.085f), 0f, 1f);
    }

    @SubscribeEvent public static void fog(ViewportEvent.ComputeFogColor event) {
        if (interior <= 0) return;
        float tint = interior * .16f;
        event.setRed(Mth.lerp(tint, event.getRed(), .14f));
        event.setGreen(Mth.lerp(tint, event.getGreen(), .43f));
        event.setBlue(Mth.lerp(tint, event.getBlue(), .39f));
    }

    @SubscribeEvent public static void overlay(RenderGuiEvent.Pre event) {
        var minecraft = Minecraft.getInstance();
        if (interior <= 0 || minecraft.options.hideGui) return;
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        var gui = event.getGuiGraphics();
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1, 1, 1, interior);
        gui.blit(VIGNETTE, 0, 0, width, height, 0, 0, 128, 128, 128, 128);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();

        if (minecraft.player != null && TimeStop.frozen(minecraft.player)) {
            gui.drawCenteredString(minecraft.font, Component.translatable("mysticarts.time.frozen"),
                    width / 2, 6, 0xDDF9D9);
        }
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || world == null) return;
        var origins = TimeStop.clientOrigins(world);
        if (origins.isEmpty()) return;
        Vec3 camera = event.getCamera().getPosition();
        double now = world.getGameTime() + event.getPartialTick();
        double reach = TimeStop.RADIUS + Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0;
        var pose = event.getPoseStack();

        // Draw the surface and the nearby interior in separate batches for stable translucent blending.
        for (var origin : origins) {
            Vec3 center = center(origin, event.getPartialTick());
            double distance = center.distanceTo(camera);
            if (distance > reach) continue;
            pose.pushPose();
            Vec3 relative = center.subtract(camera);
            pose.translate(relative.x, relative.y, relative.z);
            pose.mulPose(Axis.YP.rotationDegrees((float) (now % 14_400) * .025f));
            drawShell(pose.last(), distance < TimeStop.RADIUS ? .72f : .87f);
            pose.popPose();
        }
        DRAW.endBatch(SHELL);

        var sideways = event.getCamera().getLeftVector();
        var upwards = event.getCamera().getUpVector();
        Vec3 right = new Vec3(sideways.x, sideways.y, sideways.z).scale(-1);
        Vec3 up = new Vec3(upwards.x, upwards.y, upwards.z);
        for (var origin : origins) {
            Vec3 center = center(origin, event.getPartialTick());
            if (center.distanceToSqr(camera) < (TimeStop.RADIUS + 14) * (TimeStop.RADIUS + 14)) {
                drawMotes(pose.last(), center, camera, right, up, now, origin.owner().hashCode());
            }
        }
        DRAW.endBatch(MOTES);
    }

    private static Vec3 center(Origin origin, float partial) {
        var wearer = world.getPlayerByUUID(origin.owner());
        return wearer == null ? origin.pos() : wearer.getPosition(partial);
    }

    private static void drawShell(PoseStack.Pose pose, float alpha) {
        var buffer = DRAW.getBuffer(SHELL);
        for (int row = 0; row < STACKS; row++) {
            float top = (float) row / STACKS;
            float bottom = (float) (row + 1) / STACKS;
            for (int column = 0; column < SLICES; column++) {
                float left = (float) column / SLICES;
                float right = (float) (column + 1) / SLICES;
                vertex(buffer, pose, SPHERE[row][column], left, top, 0xD6FDEB, alpha);
                vertex(buffer, pose, SPHERE[row + 1][column], left, bottom, 0xD6FDEB, alpha);
                vertex(buffer, pose, SPHERE[row + 1][column + 1], right, bottom, 0xD6FDEB, alpha);
                vertex(buffer, pose, SPHERE[row][column + 1], right, top, 0xD6FDEB, alpha);
            }
        }
    }

    private static void drawMotes(PoseStack.Pose pose, Vec3 center, Vec3 camera, Vec3 right, Vec3 up,
                                  double time, int salt) {
        var buffer = DRAW.getBuffer(MOTES);
        int originX = Mth.floor(camera.x / CELL);
        int originY = Mth.floor(camera.y / CELL);
        int originZ = Mth.floor(camera.z / CELL);
        for (int x = originX - 3; x <= originX + 3; x++) {
            for (int y = originY - 2; y <= originY + 2; y++) {
                for (int z = originZ - 3; z <= originZ + 3; z++) {
                    int code = mix(x * 73856093 ^ y * 19349663 ^ z * 83492791 ^ salt);
                    if ((code & 3) == 0) continue;
                    Vec3 point = new Vec3((x + unit(code >>> 2)) * CELL, (y + unit(code >>> 12)) * CELL,
                            (z + unit(code >>> 22)) * CELL);
                    double distance = point.distanceToSqr(camera);
                    if (distance > 14 * 14 || distance < 1.75 * 1.75
                            || point.distanceToSqr(center) > TimeStop.RADIUS * TimeStop.RADIUS) continue;

                    float fade = (float) Mth.clamp((196 - distance) / 96, 0, 1)
                            * (float) Mth.clamp((distance - 3) / 9, 0, 1);
                    float shimmer = (float) (.77 + .23 * Math.sin(time * .112 + (code & 255)));
                    double size = .022 + ((code >>> 5) & 7) * .008;
                    Vec3 relative = point.subtract(camera);
                    Vec3 w = right.scale(size);
                    Vec3 h = up.scale(size * 1.25);
                    int color = (code & 8) == 0 ? 0xB8F2DE : 0xF9EFC7;
                    float alpha = fade * shimmer * .72f;
                    vertex(buffer, pose, relative.subtract(w).add(h), 0, 0, color, alpha);
                    vertex(buffer, pose, relative.subtract(w).subtract(h), 0, 1, color, alpha);
                    vertex(buffer, pose, relative.add(w).subtract(h), 1, 1, color, alpha);
                    vertex(buffer, pose, relative.add(w).add(h), 1, 0, color, alpha);
                }
            }
        }
    }

    private static int mix(int value) {
        value ^= value >>> 16;
        value *= 0x7feb352d;
        value ^= value >>> 15;
        value *= 0x846ca68b;
        return value ^ value >>> 16;
    }

    private static double unit(int value) { return .12 + (value & 1023) / 1023.0 * .76; }

    private static Vec3[][] sphere() {
        var points = new Vec3[STACKS + 1][SLICES + 1];
        for (int row = 0; row <= STACKS; row++) {
            double latitude = Math.PI * row / STACKS;
            double height = TimeStop.RADIUS * Math.cos(latitude);
            double horizontal = TimeStop.RADIUS * Math.sin(latitude);
            for (int column = 0; column <= SLICES; column++) {
                double bearing = column * 2 * Math.PI / SLICES;
                points[row][column] = new Vec3(Math.cos(bearing) * horizontal, height, Math.sin(bearing) * horizontal);
            }
        }
        return points;
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, Vec3 point,
                               float u, float v, int tint, float alpha) {
        buffer.vertex(pose.pose(), (float) point.x, (float) point.y, (float) point.z)
                .color((tint >> 16) & 255, (tint >> 8) & 255, tint & 255, (int) (255 * alpha))
                .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), 0, 1, 0).endVertex();
    }
}
