package dev.mysticarts.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.mysticarts.MysticArts;
import dev.mysticarts.hero.strange.PortalPlane;
import dev.mysticarts.hero.strange.Spell;
import dev.mysticarts.hero.strange.StrangeContent;
import dev.mysticarts.hero.strange.TimeStop;
import dev.mysticarts.network.VisualNetwork;
import dev.mysticarts.network.VisualNetwork.Palette;
import dev.mysticarts.network.VisualNetwork.Pulse;
import dev.mysticarts.network.VisualNetwork.Shape;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = MysticArts.ID, value = Dist.CLIENT)
public final class MagicVisuals {
    private static final int LIMIT = 160;
    private static final int PORTAL_SPARK_BUDGET = 32;
    private static final double PORTAL_SPARK_RANGE = 32 * 32;
    private static final double PORTAL_SCALE = 1.12;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final ResourceLocation OUTER = texture("mandala_outer");
    private static final ResourceLocation INNER = texture("mandala_inner");
    private static final ResourceLocation GATE = texture("portal_ring");
    private static final ResourceLocation GATE_RUNES = texture("portal_runes");
    private static final ResourceLocation GATE_SPARKS = texture("portal_sparks");
    private static final ResourceLocation GATE_HALO = texture("portal_halo");
    private static final RenderType GATE_EDGE = RenderType.entityTranslucentEmissive(texture("portal_edge"));
    private static final RenderType GATE_EMISSION = RenderType.eyes(texture("portal_emission"));
    private static final ResourceLocation IMPACT = texture("spell_impact");
    private static final ResourceLocation TRAIL = texture("spell_trail");
    private static final ResourceLocation MIRROR = texture("mirror_panel");
    private static final List<Effect> EFFECTS = new ArrayList<>();
    private static final Comparator<Effect> OLDEST = Comparator.comparingLong(effect -> effect.last);
    private static final MultiBufferSource.BufferSource DRAW = MultiBufferSource.immediate(new BufferBuilder(262144));
    private static ClientLevel world;

    private MagicVisuals() {}

    @Mod.EventBusSubscriber(modid = MysticArts.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent public static void install(FMLClientSetupEvent event) {
            event.enqueueWork(() -> VisualNetwork.receive(MagicVisuals::accept));
        }
    }

    private static ResourceLocation texture(String name) { return MysticArts.id("textures/fx/" + name + ".png"); }
    private static boolean gate(Shape shape) { return shape == Shape.PORTAL || shape == Shape.PORTAL_PREVIEW; }

    private static void useWorld(ClientLevel level) {
        if (world != level) EFFECTS.clear();
        world = level;
    }

    private static void accept(Pulse pulse) {
        useWorld(Minecraft.getInstance().level);
        if (world == null) return;
        long time = world.getGameTime();
        if (pulse.shape() == Shape.PORTAL_CLOSE) {
            for (Effect effect : EFFECTS) {
                if (gate(effect.pulse.shape()) && effect.pulse.actor() == pulse.actor()) {
                    effect.closing = true;
                    effect.end = time + 8;
                }
            }
            return;
        }
        if (pulse.shape() == Shape.SHIELD_CLOSE) {
            for (Effect effect : EFFECTS) {
                if (effect.pulse.shape() == Shape.SHIELD && effect.pulse.actor() == pulse.actor()) {
                    effect.closing = true;
                    effect.end = time + pulse.duration();
                }
            }
            return;
        }
        if (gate(pulse.shape()) || pulse.shape() == Shape.SHIELD || pulse.shape() == Shape.FIELD || pulse.shape() == Shape.HELIX) {
            for (Effect effect : EFFECTS) {
                Pulse old = effect.pulse;
                boolean sameGate = gate(old.shape()) && gate(pulse.shape())
                        && old.center().distanceToSqr(pulse.center()) < .0001;
                boolean sameActor = !gate(pulse.shape()) && old.shape() == pulse.shape() && pulse.actor() >= 0;
                boolean sameHelix = old.shape() == Shape.HELIX && pulse.shape() == Shape.HELIX
                        && old.center().distanceToSqr(pulse.center()) < .012;
                if (!effect.closing && old.actor() == pulse.actor() && (sameGate || sameActor || sameHelix)) {
                    effect.pulse = pulse;
                    effect.last = time;
                    effect.end = time + pulse.duration();
                    return;
                }
            }
        }
        if (EFFECTS.size() >= LIMIT) EFFECTS.stream().min(OLDEST).ifPresent(EFFECTS::remove);
        EFFECTS.add(new Effect(pulse, time));
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var client = Minecraft.getInstance();
        useWorld(client.level);
        if (world == null || client.isPaused()) return;
        long now = world.getGameTime();
        EFFECTS.removeIf(effect -> effect.end <= now);
        Vec3 camera = client.gameRenderer.getMainCamera().getPosition();
        int budget = PORTAL_SPARK_BUDGET;
        for (Effect effect : EFFECTS) {
            if (budget == 0) break;
            Pulse pulse = effect.pulse;
            Vec3 center = pulse.center();
            if (effect.closing || !gate(pulse.shape()) || center.distanceToSqr(camera) > PORTAL_SPARK_RANGE
                    || TimeStop.frozen(world, center.x, center.y, center.z)) continue;
            int count = pulse.shape() == Shape.PORTAL ? Math.min(3, budget) : 1;
            portalSparks(pulse, Math.min(1, (now - effect.start + 1) / 4d), count);
            budget -= count;
        }
    }

    private static void portalSparks(Pulse pulse, double opening, int count) {
        PortalPlane plane = PortalPlane.facing(pulse.direction());
        var random = world.random;
        double width = pulse.radius() * PORTAL_SCALE * (.8 + .2 * opening);
        double height = width * PortalPlane.HALF_HEIGHT / PortalPlane.HALF_WIDTH;
        for (int spark = 0; spark < count; spark++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double cos = Math.cos(angle), sin = Math.sin(angle);
            double rim = .83 + random.nextDouble() * .08;
            Vec3 radial = plane.right().scale(cos * width).add(plane.up().scale(sin * height));
            Vec3 tangent = plane.right().scale(-sin).add(plane.up().scale(cos));
            Vec3 point = pulse.center().add(radial.scale(rim))
                    .add(plane.normal().scale(.045 + random.nextDouble() * .10));
            Vec3 velocity = tangent.scale(.045 + random.nextDouble() * .086)
                    .add(radial.scale(.024 + random.nextDouble() * .055))
                    .add(plane.normal().scale(.012 + random.nextDouble() * .052));
            world.addParticle(StrangeContent.PORTAL_SPARK.get(), point.x, point.y, point.z,
                    velocity.x, velocity.y, velocity.z);
        }
    }

    /** Selection stays aligned with the server's ray-plane hit check. */
    public static boolean canClosePortal() {
        var client = Minecraft.getInstance();
        var owner = client.player;
        if (world == null || world != client.level || owner == null) return false;
        Vec3 eye = owner.getEyePosition();
        Vec3 aim = owner.getLookAngle();
        Vec3 limit = world.clip(new ClipContext(eye, eye.add(aim.scale(7)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
        for (Effect effect : EFFECTS) {
            Pulse pulse = effect.pulse;
            if (effect.closing || !gate(pulse.shape()) || pulse.actor() != owner.getId()) continue;
            if (PortalPlane.facing(pulse.direction()).hitBy(pulse.center(), eye, limit)) return true;
        }
        return false;
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (world == null || EFFECTS.isEmpty()) return;
        // Submit portal geometry before deferred shader packs shade the entity buffers.
        boolean portals = event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES;
        if (!portals && event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        double now = world.getGameTime() + event.getPartialTick();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        for (Effect effect : EFFECTS) {
            Pulse pulse = effect.pulse;
            if (gate(pulse.shape()) != portals || now >= effect.end || pulse.center().distanceToSqr(camera) > 92 * 92) continue;
            Vec3 point = pulse.center();
            Vec3 normal = pulse.direction();
            if (pulse.shape() == Shape.SHIELD || pulse.shape() == Shape.FIELD) {
                var caster = world.getEntity(pulse.actor());
                if (caster == null || !caster.isAlive()) continue;
                if (pulse.shape() == Shape.SHIELD) {
                    normal = caster.getViewVector(event.getPartialTick());
                    point = caster.getEyePosition(event.getPartialTick()).add(normal.scale(Spell.WARD_OFFSET));
                } else {
                    point = caster.getPosition(event.getPartialTick()).add(0, .08, 0);
                }
            }
            pose.pushPose();
            Vec3 relative = point.subtract(camera);
            pose.translate(relative.x, relative.y, relative.z);
            renderEffect(pose.last(), effect, normal, now);
            pose.popPose();
        }
        DRAW.endBatch();
    }

    private static void renderEffect(PoseStack.Pose pose, Effect effect, Vec3 normal, double time) {
        Pulse pulse = effect.pulse;
        double age = Math.max(0, time - effect.start);
        double life = Math.max(1, effect.end - effect.start);
        float progress = (float) (age / life);
        boolean steady = gate(pulse.shape()) || pulse.shape() == Shape.FIELD || pulse.shape() == Shape.HELIX;
        float fadeIn = (float) Math.min(1, (age + 1) / 4);
        float fadeOut = !steady || effect.closing ? (float) Mth.clamp((effect.end - time) / 7, 0, 1) : 1;
        float opacity = fadeIn * fadeOut;
        double radius = pulse.radius();
        if (effect.closing) radius *= .2 + .8 * fadeOut;
        int tint = pulse.palette().accent;
        int white = pulse.palette().highlight;
        boolean dark = pulse.palette() == Palette.DARKHOLD;
        switch (pulse.shape()) {
            case SHIELD -> {
                double scale = radius * (.79 + .21 * fadeIn);
                double orbit = age * .054;
                glyph(pose, OUTER, normal.scale(-.17), normal, scale * 1.12, scale * 1.12, -orbit,
                        0xC9531B, opacity * .43f);
                glyph(pose, OUTER, Vec3.ZERO, normal, scale, scale, orbit, tint, opacity * .91f);
                glyph(pose, INNER, normal.scale(.085), normal, scale * .81, scale * .81, -.105 * age,
                        white, opacity * .71f);
                var basis = Basis.of(normal);
                for (int marker = 0; marker < 6; marker++) {
                    double angle = marker * Math.PI / 3 + orbit;
                    Vec3 rim = basis.u.scale(Math.cos(angle)).add(basis.v.scale(Math.sin(angle)));
                    Vec3 point = rim.scale(scale * .86).add(normal.scale(.13));
                    glyph(pose, INNER, point, normal.add(rim.scale(.33)), scale * .145, scale * .145,
                            -angle, white, opacity * .82f);
                }
            }
            case PORTAL, PORTAL_PREVIEW -> {
                boolean active = pulse.shape() == Shape.PORTAL;
                double scale = radius * (.8 + .2 * fadeIn) * PORTAL_SCALE;
                double height = scale * (PortalPlane.HALF_HEIGHT / PortalPlane.HALF_WIDTH);
                float brightness = opacity * (active ? 1f : .80f);
                float shimmer = (float) (.85 + .15 * Math.sin(age * .42));
                glyph(pose, GATE_HALO, normal.scale(-.006), normal, scale * 1.14, height * 1.14,
                        .036 * age, 0xFFFFFF, brightness * shimmer);
                glyph(pose, GATE, normal.scale(.008), normal, scale, height, .059 * age, 0xFFFFFF, brightness);
                portalEdge(pose, normal, scale, height, age * .038, brightness * .72f);
                glyph(pose, GATE_RUNES, normal.scale(.014), normal, scale, height, -.026 * age, 0xFFFFFF, brightness);
                glyph(pose, GATE_SPARKS, normal.scale(.018), normal, scale, height, .081 * age, 0xFFFFFF, brightness);
                glyph(pose, GATE_RUNES, normal.scale(scale * .16), normal, scale * .92, height * .92,
                        -.11 * age, 0xFFF3C6, brightness * .54f);
                // Shader loaders route the vanilla eyes pass to their emissive program.
                int emission = Math.round(255 * brightness * shimmer) * 0x010101;
                glyph(pose, GATE_EMISSION, normal.scale(.024), normal, scale, height, .116 * age,
                        emission, brightness * shimmer);
                glyph(pose, GATE_EMISSION, normal.scale(-.024), normal.reverse(), scale, height, -.116 * age,
                        emission, brightness * shimmer);
            }
            case FIELD -> {
                glyph(pose, OUTER, Vec3.ZERO, normal, radius, radius, .027 * age, tint, opacity * .62f);
                glyph(pose, INNER, UP.scale(.025), UP, radius * .77, radius * .77, -.041 * age,
                        white, opacity * .39f);
                int panels = radius >= 20 ? 12 : 8;
                for (int panel = 0; panel < panels; panel++) {
                    double angle = panel * Math.PI * 2 / panels + age * .023;
                    Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                    double height = 2.15 + Math.sin(age * .085 + panel * 2) * .68;
                    Vec3 point = out.scale(radius * .72).add(0, height, 0);
                    glyph(pose, MIRROR, point, out, radius * .16, 2.1,
                            Math.sin(age * .08 + panel) * .19, tint, opacity * .74f);
                    if ((panel & 1) == 0) {
                        glyph(pose, MIRROR, point.scale(.88).add(0, 2.15, 0), out, radius * .10, 1.15,
                                Math.sin(age * .06 + panel) * .28, white, opacity * .30f);
                    }
                }
            }
            case DISK -> {
                double scale = radius * (.73 + .40 * progress);
                glyph(pose, OUTER, Vec3.ZERO, normal, scale, scale, .082 * age, tint, opacity * .70f);
                glyph(pose, INNER, Vec3.ZERO, normal, scale * .75, scale * .75, -.105 * age,
                        white, opacity * .51f);
            }
            case BURST -> {
                double scale = radius * (.45 + 1.14 * progress);
                glyph(pose, OUTER, UP.scale(.04), UP, scale * 1.36, scale * 1.36,
                        -.073 * age, tint, opacity * .41f);
                if (dark) glyph(pose, IMPACT, UP.scale(.03), UP, scale * 1.16, scale * 1.16,
                        -.10 * age, 0x30102D, opacity * .87f);
                glyph(pose, IMPACT, Vec3.ZERO, UP, scale, scale, .11 * age, tint, opacity * .75f);
                glyph(pose, IMPACT, UP.scale(.1 + progress * .46), EAST,
                        scale * .68, scale * .68, -.11 * age, white, opacity * .64f);
                glyph(pose, IMPACT, UP.scale(.12), new Vec3(0, 0, 1), scale * .65, scale * .65,
                        .13 * age, white, opacity * .57f);
            }
            case WAVE -> {
                for (int shell = 0; shell < 4; shell++) {
                    float p = Mth.clamp(progress * 1.24f - shell * .16f, 0, 1);
                    if (p <= 0) continue;
                    double scale = radius * (.25 + p * .75);
                    Vec3 center = normal.scale(p * Math.min(7.4, 2.5 + radius * .45));
                    glyph(pose, shell == 0 ? OUTER : GATE, center, normal, scale, scale, age * .08,
                            tint, opacity * (.86f - shell * .22f));
                }
            }
            case HELIX -> helix(pose, radius, time, opacity);
            case BEAM, LASH -> beam(pose, normal, radius, pulse.shape() == Shape.LASH,
                    dark, progress, age, tint, white, opacity);
            default -> {}
        }
    }

    private static void portalEdge(PoseStack.Pose pose, Vec3 normal, double width, double height,
                                   double rotation, float alpha) {
        if (alpha < .015f) return;
        Basis basis = Basis.of(normal);
        var draw = DRAW.getBuffer(GATE_EDGE);
        int sections = 36;
        double step = 2 * Math.PI / sections;
        double depth = width * .21;
        Vec3 back = normal.scale(.012);
        Vec3 middle = normal.scale(.012 + depth * .50);
        Vec3 front = normal.scale(.012 + depth);
        for (int sector = 0; sector < sections; sector++) {
            double from = rotation + sector * step;
            double to = from + step;
            Vec3 a = basis.u.scale(Math.cos(from) * width).add(basis.v.scale(Math.sin(from) * height));
            Vec3 b = basis.u.scale(Math.cos(to) * width).add(basis.v.scale(Math.sin(to) * height));
            Vec3 out = a.add(b).normalize();
            float u0 = sector / (float) sections;
            float u1 = (sector + 1) / (float) sections;
            Vec3 aMiddle = a.scale(.876).add(middle);
            Vec3 bMiddle = b.scale(.876).add(middle);
            vertex(draw, pose, a.scale(.851).add(back), u0, 0, 0xFFFFFF, alpha, out);
            vertex(draw, pose, b.scale(.851).add(back), u1, 0, 0xFFFFFF, alpha, out);
            vertex(draw, pose, bMiddle, u1, .5f, 0xFFFFFF, alpha, out);
            vertex(draw, pose, aMiddle, u0, .5f, 0xFFFFFF, alpha, out);
            vertex(draw, pose, aMiddle, u0, .5f, 0xFFFFFF, alpha, out);
            vertex(draw, pose, bMiddle, u1, .5f, 0xFFFFFF, alpha, out);
            vertex(draw, pose, b.scale(.841).add(front), u1, 1, 0xFFFFFF, alpha, out);
            vertex(draw, pose, a.scale(.841).add(front), u0, 1, 0xFFFFFF, alpha, out);
        }
    }

    private static void glyph(PoseStack.Pose pose, ResourceLocation texture, Vec3 position, Vec3 normal,
                              double x, double y, double rotation, int color, float alpha) {
        glyph(pose, RenderType.entityTranslucentEmissive(texture), position, normal, x, y, rotation, color, alpha);
    }

    private static void glyph(PoseStack.Pose pose, RenderType type, Vec3 position, Vec3 normal,
                              double x, double y, double rotation, int color, float alpha) {
        if (alpha < .015f) return;
        var basis = Basis.of(normal);
        // Apply rotation in texture coordinates so stretched rings keep their silhouette.
        double c = Math.cos(rotation), s = Math.sin(rotation);
        Vec3 u = basis.u.scale(c * x).add(basis.v.scale(s * y));
        Vec3 v = basis.u.scale(-s * x).add(basis.v.scale(c * y));
        var draw = DRAW.getBuffer(type);
        vertex(draw, pose, position.subtract(u).subtract(v), 0, 1, color, alpha, basis.normal);
        vertex(draw, pose, position.add(u).subtract(v), 1, 1, color, alpha, basis.normal);
        vertex(draw, pose, position.add(u).add(v), 1, 0, color, alpha, basis.normal);
        vertex(draw, pose, position.subtract(u).add(v), 0, 0, color, alpha, basis.normal);
    }

    private static void helix(PoseStack.Pose pose, double radius, double time, float alpha) {
        var draw = DRAW.getBuffer(RenderType.entityTranslucentEmissive(TRAIL));
        for (int lane = 0; lane < 2; lane++) {
            for (int i = 0; i < 24; i++) {
                double t = i / 24d, next = (i + 1) / 24d;
                Vec3 a = helixPoint(radius, t, time, lane);
                Vec3 b = helixPoint(radius, next, time, lane);
                strip(draw, pose, a, b, UP.scale(.135), UP.scale(.135), lane == 0 ? 0xF87573 : 0xE83F47, alpha * .88f);
                Vec3 ridge = UP.scale(.046);
                strip(draw, pose, a.add(0, .064, 0), b.add(0, .064, 0), ridge, ridge,
                        0xFFD5AA, alpha * .73f);
            }
        }
    }

    private static Vec3 helixPoint(double radius, double t, double time, int lane) {
        double angle = t * Math.PI * 4 + lane * Math.PI + time * .11;
        return new Vec3(Math.cos(angle) * radius, .24 + t * 2.32, Math.sin(angle) * radius);
    }

    private static void beam(PoseStack.Pose pose, Vec3 line, double radius, boolean curved,
                             boolean dark, float progress, double age, int tint, int white, float alpha) {
        if (line.lengthSqr() < .001) return;
        var basis = Basis.of(line);
        int points = curved ? 27 : 9;
        float travel = Mth.clamp(progress * 4.2f + .12f, 0, 1);
        var draw = DRAW.getBuffer(RenderType.entityTranslucentEmissive(TRAIL));
        for (int n = 0; n < points; n++) {
            double t = (n / (double) points) * travel;
            double next = ((n + 1) / (double) points) * travel;
            Vec3 from = beamPoint(line, basis, t, age, curved);
            Vec3 to = beamPoint(line, basis, next, age, curved);
            double width = radius * (curved ? .82 + .42 * Math.sin(t * Math.PI) : .97 + .36 * Math.sin(t * Math.PI));
            if (dark) {
                Vec3 shadow = basis.u.scale(width * 1.65).add(basis.v.scale(width * .5));
                strip(draw, pose, from, to, shadow, shadow, 0x2F0B25, alpha * .81f);
            }
            strip(draw, pose, from, to, basis.u.scale(width), basis.u.scale(width), tint, alpha * .89f);
            strip(draw, pose, from, to, basis.v.scale(width), basis.v.scale(width), tint, alpha * .82f);
            if (!curved || n % 2 == 0) {
                strip(draw, pose, from, to, basis.v.scale(width * .44), basis.v.scale(width * .44), white, alpha * .79f);
            }
            double phase = t * Math.PI * 7 - age * .45;
            double phaseNext = next * Math.PI * 7 - age * .45;
            Vec3 arcStart = from.add(basis.u.scale(Math.sin(phase) * width * 1.38))
                    .add(basis.v.scale(Math.cos(phase) * width * 1.38));
            Vec3 arcEnd = to.add(basis.u.scale(Math.sin(phaseNext) * width * 1.38))
                    .add(basis.v.scale(Math.cos(phaseNext) * width * 1.38));
            Vec3 arc = basis.v.scale(width * .19);
            strip(draw, pose, arcStart, arcEnd, arc, arc, white, alpha * .75f);
        }
        if (!curved) {
            for (int pulse = 0; pulse < 4; pulse++) {
                double t = (pulse * .24 + age * .070) % 1;
                if (t > travel) continue;
                double halo = radius * (1.38 + .61 * Math.sin(t * Math.PI));
                glyph(pose, OUTER, line.scale(t), basis.normal, halo, halo, age * .14 + pulse,
                        tint, alpha * (float) (.58 * (1 - .38 * t)));
            }
        }
    }

    private static Vec3 beamPoint(Vec3 line, Basis basis, double t, double age, boolean curved) {
        Vec3 point = line.scale(t);
        if (!curved) return point;
        double angle = t * Math.PI * 4 - age * .24;
        double amplitude = Math.min(1.26, line.length() * .09) * Math.sin(t * Math.PI);
        return point.add(basis.u.scale(Math.sin(angle) * amplitude)).add(basis.v.scale(Math.cos(angle) * amplitude));
    }

    private static void strip(VertexConsumer draw, PoseStack.Pose pose, Vec3 from, Vec3 to,
                              Vec3 fromWidth, Vec3 toWidth, int color, float alpha) {
        Vec3 normal = to.subtract(from).cross(fromWidth).normalize();
        vertex(draw, pose, from.subtract(fromWidth), 0, 0, color, alpha, normal);
        vertex(draw, pose, from.add(fromWidth), 1, 0, color, alpha, normal);
        vertex(draw, pose, to.add(toWidth), 1, 1, color, alpha, normal);
        vertex(draw, pose, to.subtract(toWidth), 0, 1, color, alpha, normal);
    }

    private static void vertex(VertexConsumer draw, PoseStack.Pose pose, Vec3 point,
                               float u, float v, int color, float opacity, Vec3 normal) {
        draw.vertex(pose.pose(), (float) point.x, (float) point.y, (float) point.z)
                .color((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, opacity)
                .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), (float) normal.x, (float) normal.y, (float) normal.z).endVertex();
    }

    private record Basis(Vec3 normal, Vec3 u, Vec3 v) {
        static Basis of(Vec3 vector) {
            Vec3 normal = vector.lengthSqr() < 1e-5 ? UP : vector.normalize();
            Vec3 across = (Math.abs(normal.y) > .92 ? EAST : UP).cross(normal).normalize();
            return new Basis(normal, across, normal.cross(across).normalize());
        }
    }

    private static final class Effect {
        private Pulse pulse;
        private final long start;
        private long last, end;
        private boolean closing;

        private Effect(Pulse pulse, long time) {
            this.pulse = pulse;
            start = last = time;
            end = time + pulse.duration();
        }
    }
}
