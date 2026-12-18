package com.heavenhell.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Nube espesa de sangre: nace compacta, se abre y se deshilacha cambiando de cuadro, girando despacio. */
public class BloodMistParticle extends TextureSheetParticle {

    private final SpriteSet sprites;
    private final float spin;
    private final float startSize;

    protected BloodMistParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.friction = 0.88F;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = 16 + this.random.nextInt(10);
        this.startSize = 0.30F + this.random.nextFloat() * 0.25F;
        this.quadSize = this.startSize;
        this.alpha = 0.9F;
        this.roll = this.random.nextFloat() * Mth.TWO_PI;
        this.oRoll = this.roll;
        this.spin = (this.random.nextFloat() - 0.5F) * 0.12F;
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        this.oRoll = this.roll;
        this.roll += this.spin;
        super.tick();
        if (isAlive()) {
            setSpriteFromAge(this.sprites);
            float t = this.age / (float) this.lifetime;
            this.alpha = 0.9F * (1.0F - t * t);
        }
    }

    @Override
    public float getQuadSize(float partialTick) {
        float t = (this.age + partialTick) / this.lifetime;
        return this.startSize * (0.55F + 0.85F * Mth.sqrt(Mth.clamp(t, 0.0F, 1.0F)));
    }

    @Override
    protected int getLightColor(float partialTick) {
        return BloodParticles.lift(super.getLightColor(partialTick), 3, 3);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new BloodMistParticle(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
