package com.heavenhell.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * Partícula a la deriva: brasa oscura que sube y titila, jirón de alma que serpentea hacia arriba, destello sagrado
 * que flota y pulsa, o pluma que cae meciéndose. Cada una tiene su propio ritmo; ninguna se mueve en línea recta.
 */
public class MagicDriftParticle extends TextureSheetParticle {

    public enum Mode {EMBER, WISP, SPARK, FEATHER}

    private final Mode mode;
    private final float baseSize;
    private final float phase;
    private final float swing;

    protected MagicDriftParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, Mode mode) {
        super(level, x, y, z);
        this.mode = mode;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.hasPhysics = false;
        this.phase = this.random.nextFloat() * Mth.TWO_PI;
        this.swing = 0.6F + this.random.nextFloat() * 0.8F;
        switch (mode) {
            case EMBER -> {
                this.lifetime = 22 + this.random.nextInt(18);
                this.baseSize = 0.07F + this.random.nextFloat() * 0.07F;
                this.gravity = -0.012F;
                this.friction = 0.94F;
            }
            case WISP -> {
                this.lifetime = 28 + this.random.nextInt(16);
                this.baseSize = 0.20F + this.random.nextFloat() * 0.10F;
                this.gravity = -0.010F;
                this.friction = 0.95F;
            }
            case SPARK -> {
                this.lifetime = 16 + this.random.nextInt(14);
                this.baseSize = 0.10F + this.random.nextFloat() * 0.10F;
                this.gravity = -0.004F;
                this.friction = 0.92F;
            }
            default -> {
                this.lifetime = 40 + this.random.nextInt(26);
                this.baseSize = 0.16F + this.random.nextFloat() * 0.08F;
                this.gravity = 0.010F;
                this.friction = 0.90F;
            }
        }
        this.quadSize = this.baseSize;
        this.roll = mode == Mode.FEATHER ? this.random.nextFloat() * 0.8F : (this.random.nextFloat() - 0.5F) * 0.5F;
        this.oRoll = this.roll;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        this.oRoll = this.roll;
        super.tick();
        if (!isAlive()) {
            return;
        }
        float t = this.age + this.phase;
        switch (this.mode) {
            case WISP -> {
                this.xd += Mth.sin(t * 0.35F) * 0.004D * this.swing;
                this.zd += Mth.cos(t * 0.29F) * 0.004D * this.swing;
            }
            case FEATHER -> {
                this.xd += Mth.sin(t * 0.22F) * 0.006D * this.swing;
                this.zd += Mth.cos(t * 0.18F) * 0.004D * this.swing;
                this.roll = 0.5F + Mth.sin(t * 0.22F) * 0.7F;
            }
            default -> {
                this.xd += Mth.sin(t * 0.5F) * 0.002D;
                this.zd += Mth.cos(t * 0.4F) * 0.002D;
            }
        }
        int left = this.lifetime - this.age;
        this.alpha = Math.min(1.0F, left / 8.0F) * Math.min(1.0F, this.age / 3.0F);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float t = Mth.clamp((this.age + partialTick) / this.lifetime, 0.0F, 1.0F);
        float pulse = 1.0F;
        if (this.mode == Mode.SPARK || this.mode == Mode.EMBER) {
            pulse = 0.65F + 0.35F * Mth.sin((this.age + partialTick) * 0.9F + this.phase);
        }
        return this.baseSize * pulse * (this.mode == Mode.WISP ? 0.6F + 0.7F * t : 1.0F - 0.3F * t);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return this.mode == Mode.FEATHER ? BloodParticles.lift(super.getLightColor(partialTick), 10, 8)
                : BloodParticles.lift(super.getLightColor(partialTick), 15, 12);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;
        private final Mode mode;

        public Provider(SpriteSet sprites, Mode mode) {
            this.sprites = sprites;
            this.mode = mode;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new MagicDriftParticle(level, x, y, z, vx, vy, vz, this.sprites, this.mode);
        }
    }
}
