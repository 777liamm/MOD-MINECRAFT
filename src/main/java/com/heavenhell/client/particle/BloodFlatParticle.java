package com.heavenhell.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Partícula plana pegada al suelo. Como mancha (splat) se abre de golpe y se seca oscureciéndose hasta desvanecerse;
 * como corona (ring) se expande rápido por el suelo y se apaga. Se dibuja horizontal, no mirando a la cámara.
 * Velocidad X: tamaño (media anchura en bloques); velocidad Y: duración en ticks (solo corona).
 */
public class BloodFlatParticle extends TextureSheetParticle {

    private final boolean ring;
    private final float size;

    protected BloodFlatParticle(ClientLevel level, double x, double y, double z, double sizeArg, double lifeArg, SpriteSet sprites, boolean ring) {
        super(level, x, y, z);
        this.ring = ring;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
        this.roll = this.random.nextFloat() * Mth.TWO_PI;
        pickSprite(sprites);
        if (ring) {
            this.size = sizeArg > 0.0D ? (float) sizeArg : 2.5F;
            this.lifetime = lifeArg > 1.0D ? (int) lifeArg : 16;
        } else {
            this.size = sizeArg > 0.0D ? (float) sizeArg : 0.28F + this.random.nextFloat() * 0.2F;
            this.lifetime = 150 + this.random.nextInt(80);
        }
        snapToGround();
    }

    /** Baja el efecto hasta la superficie sólida más cercana por debajo, para que no flote en el aire. */
    private void snapToGround() {
        for (int i = 0; i < 9; i++) {
            BlockPos pos = BlockPos.containing(this.x, this.y + 0.5D - i, this.z);
            BlockState state = this.level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(this.level, pos);
            if (shape.isEmpty()) {
                continue;
            }
            double top = pos.getY() + shape.max(Direction.Axis.Y);
            if (top <= this.y + 0.6D) {
                this.y = top + 0.02D;
                this.yo = this.y;
                return;
            }
        }
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            remove();
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 cam = camera.getPosition();
        float px = (float) (Mth.lerp(partialTicks, this.xo, this.x) - cam.x());
        float py = (float) (Mth.lerp(partialTicks, this.yo, this.y) - cam.y());
        float pz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - cam.z());
        float age = this.age + partialTicks;
        float half;
        float a;
        float tint;
        if (this.ring) {
            float t = Mth.clamp(age / this.lifetime, 0.0F, 1.0F);
            float e = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
            half = this.size * (0.16F + 0.84F * e);
            a = 0.95F * (1.0F - (float) Math.pow(t, 2.2D));
            tint = 1.0F;
        } else {
            half = this.size * Math.min(1.0F, 0.45F + 0.55F * (age / 3.0F));
            a = 0.95F * Mth.clamp((this.lifetime - age) / 50.0F, 0.0F, 1.0F);
            tint = 1.0F - 0.45F * Mth.clamp(age / this.lifetime, 0.0F, 1.0F);
        }
        if (a <= 0.01F) {
            return;
        }
        float cos = Mth.cos(this.roll) * half;
        float sin = Mth.sin(this.roll) * half;
        float[][] corner = {{-1.0F, -1.0F}, {-1.0F, 1.0F}, {1.0F, 1.0F}, {1.0F, -1.0F}};
        float[] u = {getU1(), getU1(), getU0(), getU0()};
        float[] v = {getV1(), getV0(), getV0(), getV1()};
        int light = BloodParticles.lift(getLightColor(partialTicks), this.ring ? 8 : 3, this.ring ? 8 : 3);
        // Doble cara: se ve igual desde arriba y desde abajo según el orden de vértices.
        for (int side = 0; side < 2; side++) {
            for (int k = 0; k < 4; k++) {
                int i = side == 0 ? k : 3 - k;
                float cx = corner[i][0];
                float cz = corner[i][1];
                float vx = (cx * cos - cz * sin) * 1.0F;
                float vz = (cx * sin + cz * cos) * 1.0F;
                buffer.vertex(px + vx, py, pz + vz).uv(u[i], v[i]).color(tint, tint, tint, a).uv2(light).endVertex();
            }
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class SplatProvider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;

        public SplatProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new BloodFlatParticle(level, x, y, z, vx, vy, this.sprites, false);
        }
    }

    public static class RingProvider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;

        public RingProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new BloodFlatParticle(level, x, y, z, vx, vy, this.sprites, true);
        }
    }
}
