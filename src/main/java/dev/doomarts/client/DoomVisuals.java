package dev.doomarts.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.doomarts.DoomArts;
import dev.doomarts.DoomContent;
import dev.doomarts.DoomFx;
import dev.doomarts.DoomNetwork.Fx;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.ForgeRenderTypes;
import net.minecraftforge.client.event.RenderLevelStageEvent;

public final class DoomVisuals {
    private static final int LIMIT = 128;
    private static final int MAX_FIELD_PARTICLES = 16;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final int MINT = 0xB1FFDA;
    private static final RenderType BEAM = ForgeRenderTypes.getUnlitTranslucent(DoomArts.id("textures/fx/beam.png"));
    private static final RenderType CHAIN = ForgeRenderTypes.getUnlitTranslucent(DoomArts.id("textures/fx/chain.png"));
    static final RenderType CRYSTAL = ForgeRenderTypes.getUnlitTranslucent(DoomArts.id("textures/fx/prism.png"));
    private static final MultiBufferSource.BufferSource DRAW = MultiBufferSource.immediateWithBuffers(Map.of(
            BEAM, new BufferBuilder(196608), CHAIN, new BufferBuilder(12288), CRYSTAL, new BufferBuilder(65536)),
            new BufferBuilder(256));
    private static final List<Effect> effects = new ArrayList<>();
    private static ClientLevel world;

    private DoomVisuals() {}

    static void accept(Fx fx) {
        attach(Minecraft.getInstance().level);
        if (world == null) return;
        long time = world.getGameTime();
        if (fx.actor() >= 0 && fx.shape() != DoomFx.Shape.BURST) {
            for (Effect effect : effects) {
                if (effect.fx.actor() == fx.actor() && effect.fx.shape() == fx.shape()
                        && (fx.shape() != DoomFx.Shape.AURA || fx.point().distanceToSqr(effect.fx.point()) < .2)) {
                    effect.fx = fx;
                    effect.end = time + fx.ticks();
                    return;
                }
            }
        }
        if (effects.size() >= LIMIT) effects.remove(0);
        effects.add(new Effect(fx, time));
    }

    private static void attach(ClientLevel level) {
        if (world != level) effects.clear();
        world = level;
    }

    static void update() {
        var client = Minecraft.getInstance();
        attach(client.level);
        if (world == null) return;
        long now = world.getGameTime();
        effects.removeIf(effect -> effect.end <= now);
        if (!client.isPaused() && now % 3 == 0) {
            fieldParticles(client.gameRenderer.getMainCamera().getPosition());
        }
    }

    private static void fieldParticles(Vec3 camera) {
        int remaining = MAX_FIELD_PARTICLES;
        var random = world.random;
        for (var effect : effects) {
            if (remaining <= 0) break;
            Fx fx = effect.fx;
            if (fx.shape() != DoomFx.Shape.AURA) continue;
            var center = fx.point();
            var offset = camera.subtract(center);
            double radius = fx.radius();
            if (offset.lengthSqr() > (radius + 24) * (radius + 24)) continue;
            int count = Math.min(remaining, radius >= 20 ? 4 : 3);
            for (int i = 0; i < count; i++) {
                boolean wide = radius >= 20;
                double angle = wide ? Math.atan2(offset.z, offset.x) + (random.nextDouble() - .5) * 1.1
                        : random.nextDouble() * Math.PI * 2;
                double distance = wide ? Mth.clamp(offset.horizontalDistance() + (random.nextDouble() - .5) * 15,
                        radius * .32, radius) : radius * (.43 + .56 * random.nextDouble());
                var point = center.add(Math.cos(angle) * distance, .12 + random.nextDouble() * .62,
                        Math.sin(angle) * distance);
                var particle = i == 0 ? DoomContent.SHARD.get() : DoomContent.SPARK.get();
                world.addParticle(particle, point.x, point.y, point.z,
                        -Math.sin(angle) * .055, .052, Math.cos(angle) * .055);
            }
            remaining -= count;
        }
    }

    public static boolean aiming(int entityId) {
        if (world == null) return false;
        for (var effect : effects) {
            if (effect.fx.shape() == DoomFx.Shape.ARM && effect.fx.actor() == entityId
                    && effect.end > world.getGameTime()) return true;
        }
        return false;
    }

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || world == null || effects.isEmpty()) return;
        Vec3 camera = event.getCamera().getPosition();
        double time = world.getGameTime() + event.getPartialTick();
        var pose = event.getPoseStack();
        for (var effect : effects) {
            Fx fx = effect.fx;
            if (time >= effect.end || fx.point().distanceToSqr(camera) > 130 * 130) continue;
            double age = Math.max(0, time - effect.start);
            float alpha = (float) Math.min(1, (effect.end - time) / 5);
            Vec3 pos = fx.point();
            Vec3 line = fx.vector();
            if (fx.shape() == DoomFx.Shape.ARM && world.getEntity(fx.actor()) instanceof LivingEntity caster) {
                line = caster.getViewVector(event.getPartialTick());
                pos = caster.getEyePosition(event.getPartialTick()).add(line.scale(.88))
                        .add(line.cross(UP).normalize().scale(.27)).add(0, -.27, 0);
            } else if (fx.shape() == DoomFx.Shape.THRUST && world.getEntity(fx.actor()) instanceof LivingEntity pilot) {
                pos = pilot.getPosition(event.getPartialTick()).add(0, .18, 0);
            }
            Vec3 relative = pos.subtract(camera);
            pose.pushPose();
            pose.translate(relative.x, relative.y, relative.z);
            draw(pose.last(), fx, line, age, time, alpha);
            pose.popPose();
        }
        DRAW.endBatch();
    }

    private static void draw(PoseStack.Pose pose, Fx fx, Vec3 line, double age, double now, float alpha) {
        double radius = fx.radius();
        int color = fx.tint();
        switch (fx.shape()) {
            case ARM -> {
                var axis = direction(line);
                ripple(pose, Vec3.ZERO, axis, radius, .053, now * .18, 7, color, alpha * .86f);
                ripple(pose, axis.scale(.24), axis, radius * .64, .038, -now * .23, 6, MINT, alpha * .95f);
            }
            case BEAM -> beam(pose, line, radius, now, alpha);
            case BURST -> burst(pose, direction(line), radius, age, color, alpha);
            case AURA -> drawAura(pose, Vec3.ZERO, radius, now, color, alpha);
            case LIFT -> cage(pose, line.subtract(fx.point()), radius, now, color, alpha);
            case CHAINS -> {
                chain(pose, Vec3.ZERO, radius, now * .26, 0x91FFC0, alpha);
                chain(pose, UP.scale(.13), radius * 1.1, -now * .26, color, alpha);
            }
            case PUSH, PULL -> wave(pose, direction(line), radius, age, fx.shape() == DoomFx.Shape.PULL, alpha);
            case CURSE -> seal(pose, radius, age, now, alpha);
            case DISCHARGE -> discharge(pose, radius, age, alpha);
            case BLINK_OUT, BLINK_IN -> blink(pose, radius, age, fx.shape() == DoomFx.Shape.BLINK_IN, alpha);
            case THRUST -> thrust(pose, direction(line), radius, now, alpha);
        }
    }

    private static void burst(PoseStack.Pose pose, Vec3 normal, double radius, double age, int color, float alpha) {
        double spread = radius * (.17 + Math.min(.93, age * .078));
        var cross = Plane.perpendicularTo(normal);
        ripple(pose, Vec3.ZERO, normal, spread * 1.20, .051 + radius * .022, age * .073,
                10, color, alpha * .86f);
        if (radius >= 1.8) {
            ripple(pose, normal.scale(.16), normal, spread * .72, .036 + radius * .023, -age * .13,
                    7, MINT, alpha * .75f);
        }
        for (int i = 0; i < (radius >= 2 ? 8 : 4); i++) {
            var radial = cross.radial(i * 2.399 + age * .025);
            Vec3 from = radial.scale(spread * .36);
            Vec3 to = radial.scale(spread * (.70 + .078 * i))
                    .add(normal.scale(spread * (.21 + .10 * Math.sin(i * 1.8 + age * .12))));
            arc(pose, from, to, .042 + radius * .018, radius * .086, age * .23 + i * 1.4,
                    i % 3 == 0 ? MINT : color, alpha * .83f);
        }
    }

    private static void drawAura(PoseStack.Pose pose, Vec3 center, double radius, double time, int tint, float alpha) {
        boolean wide = radius >= 20;
        double phase = time * .028;
        ripple(pose, center.add(0, .12, 0), UP, radius, wide ? .65 : .14,
                .20, wide ? 18 : 10, MINT, alpha * .88f);
        ripple(pose, center.add(0, .16, 0), UP, radius * .73, wide ? .46 : .10,
                -phase, wide ? 14 : 8, tint, alpha * .83f);

        int strikes = wide ? 12 : 6;
        for (int i = 0; i < strikes; i++) {
            double angle = i * Math.PI * 2 / strikes + .14;
            var radial = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            double distance = radius * (i % 3 == 0 ? .91 : .97);
            Vec3 base = center.add(radial.scale(distance)).add(0, .14, 0);
            double flicker = .53 + .47 * Math.sin(phase * 7 + i * 2.17);
            double height = wide ? 1.1 + flicker * 2.85 : Math.min(.8, radius * .38) + flicker * .43;
            Vec3 tip = base.add(radial.scale(wide ? 2.9 : .56)).add(0, height, 0);
            arc(pose, base, tip, wide ? .17 : .080, height * .29, phase * 4 + i, MINT,
                    alpha * (float) (.43 + .53 * flicker));
            crystal(DRAW.getBuffer(CRYSTAL), pose, base.add(0, height * .63, 0), UP,
                    wide ? .35 : .15, height * .32, phase * 9 + i, tint, alpha * .88f);
        }
    }

    private static void wave(PoseStack.Pose pose, Vec3 axis, double reach, double age, boolean inward, float alpha) {
        var axes = Plane.perpendicularTo(axis);
        var edges = DRAW.getBuffer(BEAM);
        for (int shell = 0; shell < 3; shell++) {
            double travel = Mth.clamp((age - shell * 1.9) / 16.5, 0, 1);
            double distance = inward ? 1 - travel : travel;
            Vec3 center = axis.scale(.9 + reach * .73 * distance);
            double span = .48 + reach * .31 * distance;
            double spin = (inward ? -1 : 1) * (age * .09 + shell * .29);
            float strength = alpha * (1 - shell * .14f);
            ripple(pose, center, axis, span, .12 + distance * .18, spin, 8, DoomFx.GREEN, strength);
            for (int i = 0; i < 4; i++) {
                double angle = spin + i * Math.PI / 2;
                var outside = axes.radial(angle).scale(span);
                var flank = axes.radial(angle + .32).scale(span * .68);
                Vec3 tip = center.add(outside).add(axis.scale(inward ? -.34 : .42));
                Vec3 inner = center.add(flank).add(axis.scale(inward ? .35 : -.34));
                strip(edges, pose, inner, tip, axes.radial(angle + 1).scale(.15 + distance * .22),
                        MINT, strength * .86f, false);
            }
        }
    }

    private static void cage(PoseStack.Pose pose, Vec3 caster, double radius, double time, int color, float alpha) {
        double spin = time * .13;
        var beams = DRAW.getBuffer(BEAM);
        var solids = DRAW.getBuffer(CRYSTAL);
        for (int i = 0; i < 5; i++) {
            double angle = spin + i * Math.PI * 2 / 5;
            Vec3 lower = horizontal(angle).scale(radius).add(0, -.87, 0);
            Vec3 upper = horizontal(angle + .49).scale(radius * .79).add(0, .93, 0);
            Vec3 elbow = horizontal(angle + .18).scale(radius * 1.13).add(0, -.02, 0);
            Vec3 width = horizontal(angle).scale(.15);
            strip(beams, pose, lower, elbow, width, color, alpha * .87f, false);
            strip(beams, pose, elbow, upper, width.scale(.65), MINT, alpha, false);
            crystal(solids, pose, elbow, UP, .105, .22, -spin * 2, MINT, alpha);
        }
        ripple(pose, UP.scale(-.87), UP, radius, .14, -spin, 7, MINT, alpha);
        ripple(pose, UP.scale(.93), UP, radius * .79, .125, spin, 7, color, alpha * .89f);
        arc(pose, Vec3.ZERO, caster.add(0, .29, 0), .067, .30, time * .28, color, alpha * .69f);
    }

    private static void seal(PoseStack.Pose pose, double radius, double age, double time, float alpha) {
        double spread = radius * (.59 + .41 * Math.max(0, 1 - age / 20));
        ripple(pose, UP.scale(-.93), UP, spread, .16, .4, 7, DoomFx.GREEN, alpha * .86f);
        var solids = DRAW.getBuffer(CRYSTAL);
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3 - time * .098;
            double height = Math.sin(i * 1.6 + age * .23) * .62 + .24;
            Vec3 piece = horizontal(angle).scale(spread).add(0, height, 0);
            crystal(solids, pose, piece, piece.normalize(), .21, .44, time * .15 + i,
                    i % 3 == 0 ? MINT : DoomFx.GREEN, alpha);
        }
    }

    private static void discharge(PoseStack.Pose pose, double radius, double age, float alpha) {
        double reach = radius * (.28 + .58 * Math.min(1, age / 13));
        var solids = DRAW.getBuffer(CRYSTAL);
        crystal(solids, pose, UP.scale(.62), UP, .28, .75, age * .19, MINT, alpha);
        for (int i = 0; i < 7; i++) {
            double angle = 2.399 * i + age * .03;
            Vec3 from = UP.scale(.48 + .28 * Math.sin(age * .33 + i));
            Vec3 strike = horizontal(angle).scale(reach * (.32 + .095 * i)).add(0, -.80, 0);
            float flicker = .62f + .38f * (float) Math.sin(age * .81 + i * 2.6);
            arc(pose, from, strike, .15 + .024 * i, .33 + .14 * i, age * .8 + i, MINT, alpha * flicker);
            arc(pose, strike.scale(.67), strike.add(horizontal(angle + .67).scale(.96)).add(0, .52, 0),
                    .085, .31, -age * .41, DoomFx.GREEN, alpha * .76f);
            crystal(solids, pose, strike.add(0, .28 + .29 * Math.sin(i + age * .5), 0),
                    UP, .15, .26, age * .4 + i, DoomFx.GREEN, alpha * .91f);
        }
    }

    private static void blink(PoseStack.Pose pose, double radius, double age, boolean entering, float alpha) {
        double motion = Mth.clamp(age / 18, 0, 1);
        double spread = radius * (.14 + .86 * (entering ? motion : 1 - motion));
        double spin = age * (entering ? .16 : -.17);
        ripple(pose, UP.scale(-.72), UP, spread, .15, spin, 7, DoomFx.GREEN, alpha * .9f);
        var solids = DRAW.getBuffer(CRYSTAL);
        for (int i = 0; i < 7; i++) {
            double angle = spin + i * Math.PI * 2 / 7;
            var outward = horizontal(angle);
            Vec3 center = outward.scale(spread).add(0, Math.sin(i * 1.66 + spin) * .36, 0);
            crystal(solids, pose, center, UP.add(outward.scale(.28)).normalize(), .135,
                    .71 + (1 - motion) * .37, angle, i % 2 == 0 ? MINT : DoomFx.GREEN, alpha);
        }
    }

    private static void thrust(PoseStack.Pose pose, Vec3 axis, double length, double time, float alpha) {
        Vec3 side = axis.cross(UP).normalize();
        if (side.lengthSqr() < .001) side = EAST;
        var plumes = DRAW.getBuffer(CRYSTAL);
        double flicker = .88 + Math.sin(time * .83) * .12;
        for (int foot = -1; foot <= 1; foot += 2) {
            Vec3 root = side.scale(foot * .20);
            Vec3 tip = root.add(axis.scale(length * flicker));
            arc(pose, root, tip, .095, .084, time * .71 + foot, DoomFx.GREEN, alpha * .91f);
            crystal(plumes, pose, root.lerp(tip, .46), axis, .087, length * .33, time * .17, MINT, alpha);
        }
    }

    private static Vec3 horizontal(double angle) {
        return new Vec3(Math.cos(angle), 0, Math.sin(angle));
    }

    private static void ripple(PoseStack.Pose pose, Vec3 center, Vec3 normal, double radius, double width,
                               double phase, int segments, int color, float alpha) {
        if (radius < .01) return;
        var axes = Plane.perpendicularTo(normal);
        var draw = DRAW.getBuffer(BEAM);
        for (int i = 0; i < segments; i++) {
            double a = phase + i * (2 * Math.PI / segments);
            double b = a + 2 * Math.PI / segments * (i % 3 == 0 ? .55 : .85);
            Vec3 from = axes.radial(a);
            Vec3 to = axes.radial(b);
            var out = from.add(to).normalize();
            strip(draw, pose, center.add(from.scale(radius)), center.add(to.scale(radius)), out.scale(width),
                    color, alpha * (i % 3 == 0 ? .50f : .85f), false);
        }
    }

    private static Vec3 direction(Vec3 vector) {
        return vector.lengthSqr() < .001 ? UP : vector.normalize();
    }

    private static void arc(PoseStack.Pose pose, Vec3 start, Vec3 end, double width, double bend, double phase,
                            int color, float alpha) {
        var delta = end.subtract(start);
        if (delta.lengthSqr() < .001 || alpha < .025f) return;
        var axes = Plane.perpendicularTo(delta.normalize());
        var draw = DRAW.getBuffer(BEAM);
        var previous = start;
        var wide = axes.u.scale(width);
        var narrow = axes.v.scale(width * .78);
        for (int i = 1; i <= 5; i++) {
            double t = i / 5d;
            Vec3 next = start.add(delta.scale(t));
            if (i < 5) {
                double amplitude = Math.sin(t * Math.PI) * bend * (i % 2 == 0 ? -1 : 1);
                next = next.add(axes.radial(phase + i * .83).scale(amplitude));
            }
            strip(draw, pose, previous, next, wide, color, alpha, false);
            strip(draw, pose, previous, next, narrow, color, alpha * .70f, false);
            previous = next;
        }
    }

    private static void beam(PoseStack.Pose pose, Vec3 end, double width, double time, float alpha) {
        if (end.lengthSqr() < .001) return;
        var draw = DRAW.getBuffer(BEAM);
        Vec3 normal = end.normalize();
        Vec3 side = normal.cross(Math.abs(normal.y) > .92 ? EAST : UP).normalize();
        Vec3 up = normal.cross(side);
        double pulse = 1 + .15 * Math.sin(time * .7);
        for (Vec3 widthAxis : List.of(side, up)) {
            strip(draw, pose, Vec3.ZERO, end, widthAxis.scale(width * pulse), DoomFx.GREEN, alpha * .61f, false);
            strip(draw, pose, Vec3.ZERO, end, widthAxis.scale(width * .51), 0xE2FFEC, alpha, false);
        }
        for (int i = 0; i < 22; i++) {
            double t = i / 22d;
            double next = (i + 1) / 22d;
            double angle = t * Math.PI * 7 - time * .42;
            double turn = next * Math.PI * 7 - time * .42;
            double flare = width * (1.50 + .38 * Math.sin(t * Math.PI));
            Vec3 from = end.scale(t).add(side.scale(Math.cos(angle) * flare)).add(up.scale(Math.sin(angle) * flare));
            Vec3 to = end.scale(next).add(side.scale(Math.cos(turn) * flare)).add(up.scale(Math.sin(turn) * flare));
            strip(draw, pose, from, to, side.scale(width * .34), MINT, alpha * .91f, false);
        }
        for (int ring = 0; ring < 3; ring++) {
            double t = (time * .095 + ring * .31) % 1;
            ripple(pose, end.scale(t), normal, width * (1.43 + .58 * t), width * .10, time * .15,
                    7, 0x76FFA6, alpha * (float) (.75 - .37 * t));
            crystal(DRAW.getBuffer(CRYSTAL), pose, end.scale(t), normal, width * .28, width * 1.3,
                    time * .37 + ring, MINT, alpha);
        }
    }

    private static void chain(PoseStack.Pose pose, Vec3 center, double radius, double time,
                              int color, float alpha) {
        var draw = DRAW.getBuffer(CHAIN);
        for (int segment = 0; segment < 26; segment++) {
            double angle = segment * Math.PI / 6 + time * .14;
            double next = angle + Math.PI / 6;
            double y = (segment / 26d - .5) * radius * 2.1;
            var start = center.add(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
            var end = center.add(Math.cos(next) * radius, y + radius * .086, Math.sin(next) * radius);
            strip(draw, pose, start, end, UP.scale(.15), color, alpha, true);
        }
    }

    private static void strip(VertexConsumer draw, PoseStack.Pose pose, Vec3 start, Vec3 end, Vec3 width,
                              int color, float alpha, boolean across) {
        Vec3 normal = end.subtract(start).cross(width).normalize();
        put(draw, pose, start.subtract(width), 0, 0, color, alpha, normal);
        put(draw, pose, start.add(width), across ? 0 : 1, across ? 1 : 0, color, alpha, normal);
        put(draw, pose, end.add(width), 1, 1, color, alpha, normal);
        put(draw, pose, end.subtract(width), across ? 1 : 0, across ? 0 : 1, color, alpha, normal);
    }

    private static void put(VertexConsumer draw, PoseStack.Pose pose, Vec3 pos, float u, float v,
                            int color, float alpha, Vec3 normal) {
        vertex(draw, pose, (float) pos.x, (float) pos.y, (float) pos.z, u, v, color, alpha,
                (float) normal.x, (float) normal.y, (float) normal.z);
    }

    static void crystal(VertexConsumer draw, PoseStack.Pose pose, Vec3 center, Vec3 axis, double radius,
                        double length, double spin, int tint, float alpha) {
        var axes = Plane.perpendicularTo(axis);
        Vec3 tip = center.add(axis.scale(length));
        Vec3 tail = center.subtract(axis.scale(length * .75));
        for (int face = 0; face < 4; face++) {
            Vec3 a = center.add(axes.radial(spin + face * Math.PI / 2).scale(radius));
            Vec3 b = center.add(axes.radial(spin + (face + 1) * Math.PI / 2).scale(radius));
            prismFace(draw, pose, tip, a, b, tint, alpha * (face % 2 == 0 ? .96f : .72f));
            prismFace(draw, pose, tail, b, a, tint, alpha * (face % 2 == 0 ? .73f : .91f));
        }
    }

    private static void prismFace(VertexConsumer draw, PoseStack.Pose pose, Vec3 tip, Vec3 a, Vec3 b,
                                  int color, float alpha) {
        Vec3 normal = a.subtract(tip).cross(b.subtract(tip)).normalize();
        put(draw, pose, tip, .5f, .02f, color, alpha, normal);
        put(draw, pose, a, .02f, .98f, color, alpha, normal);
        put(draw, pose, b, .98f, .98f, color, alpha, normal);
        put(draw, pose, b, .98f, .98f, color, alpha, normal);
    }

    static void vertex(VertexConsumer draw, PoseStack.Pose pose, float x, float y, float z, float u, float v,
                       int color, float alpha, float nx, float ny, float nz) {
        draw.vertex(pose.pose(), x, y, z)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, (int) (Mth.clamp(alpha, 0, 1) * 255))
                .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), nx, ny, nz).endVertex();
    }

    private record Plane(Vec3 u, Vec3 v) {
        static Plane perpendicularTo(Vec3 normal) {
            Vec3 u = normal.cross(Math.abs(normal.y) > .92 ? EAST : UP).normalize();
            return new Plane(u, normal.cross(u));
        }

        Vec3 radial(double angle) {
            return u.scale(Math.cos(angle)).add(v.scale(Math.sin(angle)));
        }
    }

    private static final class Effect {
        Fx fx;
        final long start;
        long end;

        Effect(Fx fx, long start) {
            this.fx = fx;
            this.start = start;
            end = start + fx.ticks();
        }
    }
}
