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
 * Lengua de fuego mágico (oscuro, de almas o sagrado según la textura): sube con un vaivén, cambia de cuadro para
 * parpadear, crece al nacer y se encoge hacia la punta al apagarse. Siempre brilla, también de noche.
 */
public class MagicFlameParticle extends TextureSheetParticle {

    private final SpriteSet sprites;
    private final float startSize;
    private final float phase;
    private final int frameOffset;

    protected MagicFlameParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.xd = vx;
        this.yd = vy + 0.02D;
        this.zd = vz;
        this.friction = 0.93F;
        this.gravity = -0.004F;
        this.hasPhysics = false;
        this.lifetime = 12 + this.random.nextInt(10);
        this.startSize = 0.30F + this.random.nextFloat() * 0.26F;
        this.quadSize = this.startSize;
        this.phase = this.random.nextFloat() * Mth.TWO_PI;
        this.frameOffset = this.random.nextInt(4);
        setSprite(sprites.get(this.frameOffset, 3));
    }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive()) {
            return;
        }
        this.xd += Mth.sin(this.age * 0.55F + this.phase) * 0.0025D;
        this.zd += Mth.cos(this.age * 0.47F + this.phase) * 0.0025D;
        setSprite(this.sprites.get((this.age / 2 + this.frameOffset) % 4, 3));
        float t = this.age / (float) this.lifetime;
        this.alpha = t < 0.7F ? 1.0F : 1.0F - (t - 0.7F) / 0.3F;
    }

    @Override
    public float getQuadSize(float partialTick) {
        float t = Mth.clamp((this.age + partialTick) / this.lifetime, 0.0F, 1.0F);
        float grow = Mth.clamp(t / 0.18F, 0.0F, 1.0F);
        float shrink = 1.0F - Mth.clamp((t - 0.35F) / 0.65F, 0.0F, 1.0F) * 0.75F;
        return this.startSize * (0.45F + 0.55F * grow) * shrink;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return BloodParticles.lift(super.getLightColor(partialTick), 15, 12);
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
            return new MagicFlameParticle(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
