package com.heavenhell.entity;

import com.heavenhell.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * Efecto visual del Monarca de las sombras. No hace daño ni tiene lógica de juego: el servidor lo coloca y el cliente
 * dibuja la geometría (zarcillos, sellos, garras, estelas). Tres formas:
 * RITUAL (la sombra se forma desde el cadáver), GRASP (garras de sombra que atan al objetivo) y STEP (estela entre
 * el punto de partida y el de llegada).
 */
public class ShadowRiteEntity extends Entity {

    public static final int RITUAL = 0;
    public static final int GRASP = 1;
    public static final int STEP = 2;
    /** Efectos de sangre del Vampiro (comparten el motor de dibujo pero con paleta de sangre). */
    public static final int BLOOD_BURST = 10;
    public static final int BLOOD_STEP = 11;
    public static final int BITE = 12;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(ShadowRiteEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(ShadowRiteEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HEIGHT = SynchedEntityData.defineId(ShadowRiteEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_WIDTH = SynchedEntityData.defineId(ShadowRiteEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_DX = SynchedEntityData.defineId(ShadowRiteEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_DY = SynchedEntityData.defineId(ShadowRiteEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_DZ = SynchedEntityData.defineId(ShadowRiteEntity.class, EntityDataSerializers.FLOAT);

    /** Entidad que el efecto acompaña (garras sobre el objetivo), solo en el servidor. */
    private int followId = -1;

    public ShadowRiteEntity(EntityType<? extends ShadowRiteEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static ShadowRiteEntity spawn(Level level, Vec3 pos, int kind, int life, float height, float width, Vec3 delta) {
        ShadowRiteEntity e = new ShadowRiteEntity(ModEntities.SHADOW_RITE.get(), level);
        e.entityData.set(DATA_KIND, kind);
        e.entityData.set(DATA_LIFE, life);
        e.entityData.set(DATA_HEIGHT, height);
        e.entityData.set(DATA_WIDTH, width);
        if (delta != null) {
            e.entityData.set(DATA_DX, (float) delta.x);
            e.entityData.set(DATA_DY, (float) delta.y);
            e.entityData.set(DATA_DZ, (float) delta.z);
        }
        e.setPos(pos.x, pos.y, pos.z);
        level.addFreshEntity(e);
        return e;
    }

    /** Hace que el efecto siga a otra entidad mientras dure (las garras acompañan al objetivo). */
    public ShadowRiteEntity follow(Entity target) {
        this.followId = target.getId();
        return this;
    }

    public int getKind() {
        return this.entityData.get(DATA_KIND);
    }

    public int getLifeTicks() {
        return Math.max(1, this.entityData.get(DATA_LIFE));
    }

    public float getRiteHeight() {
        return this.entityData.get(DATA_HEIGHT);
    }

    public float getRiteWidth() {
        return this.entityData.get(DATA_WIDTH);
    }

    public Vec3 getDelta() {
        return new Vec3(this.entityData.get(DATA_DX), this.entityData.get(DATA_DY), this.entityData.get(DATA_DZ));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_KIND, RITUAL);
        this.entityData.define(DATA_LIFE, 30);
        this.entityData.define(DATA_HEIGHT, 1.8F);
        this.entityData.define(DATA_WIDTH, 1.0F);
        this.entityData.define(DATA_DX, 0.0F);
        this.entityData.define(DATA_DY, 0.0F);
        this.entityData.define(DATA_DZ, 0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            if (followId >= 0) {
                Entity t = this.level().getEntity(followId);
                if (t != null && t.isAlive()) {
                    this.setPos(t.getX(), t.getY(), t.getZ());
                }
            }
            if (this.tickCount >= getLifeTicks()) {
                this.discard();
            }
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(6.0D).minmax(this.getBoundingBox().move(getDelta()).inflate(6.0D));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public boolean isPickable() {
        return false;
    }
}
