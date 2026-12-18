package com.heavenhell.client.particle;

import com.heavenhell.registry.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** Gota de sangre: cae con gravedad, choca con los bloques y, al tocar el suelo, deja una mancha. */
public class BloodDropParticle extends TextureSheetParticle {

    private final boolean stain;

    protected BloodDropParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.gravity = 0.85F;
        this.friction = 0.985F;
        this.hasPhysics = true;
        this.lifetime = 40 + this.random.nextInt(30);
        this.quadSize = 0.045F + this.random.nextFloat() * 0.045F;
        this.stain = this.random.nextFloat() < 0.55F;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive()) {
            return;
        }
        int left = this.lifetime - this.age;
        if (left < 10) {
            this.alpha = left / 10.0F;
        }
        if (this.onGround) {
            if (this.stain) {
                this.level.addParticle(ModParticles.BLOOD_SPLAT.get(), this.x, this.y + 0.02D, this.z, this.quadSize * 3.4D, 0.0D, 0.0D);
            }
            remove();
        }
    }

    @Override
    protected int getLightColor(float partialTick) {
        return BloodParticles.lift(super.getLightColor(partialTick), 5, 5);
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
            return new BloodDropParticle(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
