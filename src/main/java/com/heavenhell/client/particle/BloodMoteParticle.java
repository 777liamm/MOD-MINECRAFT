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
 * Gota que viaja en espiral hasta un punto. La "velocidad" con que se crea es el desplazamiento desde donde nace hasta
 * donde llega; acelera hacia el final, como sangre succionada hacia un centro.
 */
public class BloodMoteParticle extends TextureSheetParticle {

    private final double dx;
    private final double dy;
    private final double dz;
    private final double tx;
    private final double ty;
    private final double tz;
    private final float swirl;
    private final float baseSize;

    protected BloodMoteParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x, y, z);
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.tx = x + dx;
        this.ty = y + dy;
        this.tz = z + dz;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.lifetime = 9 + this.random.nextInt(5);
        this.baseSize = 0.040F + this.random.nextFloat() * 0.035F;
        this.quadSize = this.baseSize;
        this.swirl = (this.random.nextBoolean() ? 1.0F : -1.0F) * (1.2F + this.random.nextFloat());
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            remove();
            return;
        }
        float u = this.age / (float) this.lifetime;
        double e = Math.pow(u, 1.6D);
        double rem = 1.0D - e;
        float ang = this.swirl * (float) rem;
        double cos = Mth.cos(ang);
        double sin = Mth.sin(ang);
        double ox = -this.dx * rem;
        double oz = -this.dz * rem;
        this.x = this.tx + ox * cos - oz * sin;
        this.z = this.tz + ox * sin + oz * cos;
        double arc = 0.35D * Math.sin(Math.PI * e) * Math.min(1.0D, Math.hypot(this.dx, this.dz));
        this.y = this.ty - this.dy * rem + arc;
        this.alpha = Math.min(1.0F, this.age / 2.0F);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float t = Mth.clamp((this.age + partialTick) / this.lifetime, 0.0F, 1.0F);
        return this.baseSize * (1.0F - 0.55F * t * t);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return BloodParticles.lift(super.getLightColor(partialTick), 7, 6);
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
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new BloodMoteParticle(level, x, y, z, dx, dy, dz, this.sprites);
        }
    }
}
