package com.heavenhell.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Esquirla de cristal de sangre: sale despedida girando, cae, se detiene en el suelo y se apaga. */
public class BloodShardParticle extends TextureSheetParticle {

    private float spin;
    private boolean settled;

    protected BloodShardParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.gravity = 1.0F;
        this.friction = 0.97F;
        this.hasPhysics = true;
        this.lifetime = 26 + this.random.nextInt(16);
        this.quadSize = 0.05F + this.random.nextFloat() * 0.07F;
        this.roll = this.random.nextFloat() * Mth.TWO_PI;
        this.oRoll = this.roll;
        this.spin = (this.random.nextFloat() - 0.5F) * 0.9F;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        this.oRoll = this.roll;
        super.tick();
        if (!isAlive()) {
            return;
        }
        if (this.onGround) {
            this.xd *= 0.6D;
            this.zd *= 0.6D;
            this.spin = 0.0F;
            if (!this.settled) {
                this.settled = true;
                this.lifetime = Math.min(this.lifetime, this.age + 12);
            }
        } else {
            this.roll += this.spin;
        }
        int left = this.lifetime - this.age;
        if (left < 8) {
            this.alpha = left / 8.0F;
        }
    }

    @Override
    protected int getLightColor(float partialTick) {
        return BloodParticles.lift(super.getLightColor(partialTick), 9, 6);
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
            return new BloodShardParticle(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
