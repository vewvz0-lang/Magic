package dev.doomarts.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;

final class LatverianSpark extends TextureSheetParticle {
    private final SpriteSet frames;
    private final float size;
    private final float spin;

    private LatverianSpark(ClientLevel level, double x, double y, double z,
                           double vx, double vy, double vz, SpriteSet frames, boolean shard) {
        super(level, x, y, z);
        this.frames = frames;
        hasPhysics = false;
        xd = vx;
        yd = vy + (shard ? .028 : .008);
        zd = vz;
        gravity = shard ? .18f : 0;
        friction = shard ? .94f : .88f;
        lifetime = shard ? 16 + random.nextInt(9) : 7 + random.nextInt(9);
        size = (shard ? .105f : .064f) + random.nextFloat() * .08f;
        spin = (shard ? .15f : .29f) * (random.nextBoolean() ? 1 : -1);
        quadSize = size;
        roll = random.nextFloat() * 6.28f;
        oRoll = roll;
        setSpriteFromAge(frames);
    }

    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    @Override protected int getLightColor(float partial) { return LightTexture.FULL_BRIGHT; }

    @Override public void tick() {
        super.tick();
        float remaining = 1f - age / (float) lifetime;
        setAlpha(Math.min(1, Math.max(0, remaining * 2.2f)));
        quadSize = size * (.54f + remaining * .46f);
        oRoll = roll;
        roll += spin;
        setSpriteFromAge(frames);
    }

    record Provider(SpriteSet frames, boolean shard) implements ParticleProvider<SimpleParticleType> {
        @Override public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y,
                                                  double z, double vx, double vy, double vz) {
            return new LatverianSpark(level, x, y, z, vx, vy, vz, frames, shard);
        }
    }
}
