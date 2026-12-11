package dev.mysticarts.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;

final class SigilSpark extends TextureSheetParticle {
    private final SpriteSet frames;
    private final float size, spin;

    private SigilSpark(ClientLevel level, double x, double y, double z,
                       double vx, double vy, double vz, SpriteSet frames, boolean portal) {
        super(level, x, y, z);
        this.frames = frames;
        xd = portal ? vx : vx * .45;
        yd = portal ? vy : .04 + vy * .27;
        zd = portal ? vz : vz * .45;
        hasPhysics = false;
        gravity = portal ? .043f : .013f;
        friction = portal ? .92f : .88f;
        lifetime = portal ? 11 + random.nextInt(8) : 12 + random.nextInt(9);
        size = (portal ? .064f : .047f) + random.nextFloat() * .027f;
        quadSize = size;
        spin = (random.nextFloat() - .5f) * .29f;
        roll = random.nextFloat() * (float) Math.PI;
        setSpriteFromAge(frames);
    }

    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    @Override protected int getLightColor(float partial) { return LightTexture.FULL_BRIGHT; }

    @Override public void tick() {
        super.tick();
        if (!isAlive()) return;
        float remaining = 1f - age / (float) lifetime;
        setAlpha(Math.min(1f, remaining * 2.4f));
        quadSize = size * (.55f + .45f * remaining);
        oRoll = roll;
        roll += spin;
        setSpriteFromAge(frames);
    }

    record Provider(SpriteSet frames, boolean portal) implements ParticleProvider<SimpleParticleType> {
        @Override public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y,
                                                 double z, double vx, double vy, double vz) {
            return new SigilSpark(level, x, y, z, vx, vy, vz, frames, portal);
        }
    }
}
