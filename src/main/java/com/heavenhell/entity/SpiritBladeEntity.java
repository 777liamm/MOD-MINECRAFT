package com.heavenhell.entity;

import com.heavenhell.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * La espada que el mago hace flotar a su lado: cuando hay un enemigo a la vista sale disparada, lo atraviesa y vuelve.
 * Quién es blanco y cuánto duele lo decide la habilidad que la invocó.
 */
public class SpiritBladeEntity extends Entity {

    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(SpiritBladeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> STRIKING =
            SynchedEntityData.defineId(SpiritBladeEntity.class, EntityDataSerializers.BOOLEAN);

    private ServerPlayer owner;
    private LivingEntity target;
    private Function<ServerPlayer, LivingEntity> seek;
    private BiConsumer<ServerPlayer, LivingEntity> strike;
    private int life = 400;
    private int rest = 12;

    public SpiritBladeEntity(EntityType<? extends SpiritBladeEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static void spawn(ServerPlayer owner, int life, Function<ServerPlayer, LivingEntity> seek,
                             BiConsumer<ServerPlayer, LivingEntity> strike) {
        // una sola por mago: la nueva reemplaza a la anterior
        for (SpiritBladeEntity old : owner.level().getEntitiesOfClass(SpiritBladeEntity.class,
                owner.getBoundingBox().inflate(48.0D), e -> e.owner == owner)) {
            old.discard();
        }
        SpiritBladeEntity blade = new SpiritBladeEntity(ModEntities.SPIRIT_BLADE.get(), owner.level());
        blade.owner = owner;
        blade.seek = seek;
        blade.strike = strike;
        blade.life = life;
        blade.entityData.set(OWNER, owner.getId());
        blade.setPos(blade.resting(owner));
        owner.level().addFreshEntity(blade);
    }

    private Vec3 resting(Entity who) {
        double yaw = Math.toRadians(who.getYRot());
        Vec3 right = new Vec3(-Math.cos(yaw), 0.0D, -Math.sin(yaw));
        Vec3 back = new Vec3(Math.sin(yaw), 0.0D, -Math.cos(yaw));
        return who.position().add(right.scale(0.95D)).add(back.scale(0.35D))
                .add(0.0D, 1.45D + Math.sin(tickCount * 0.12D) * 0.1D, 0.0D);
    }

    public boolean isStriking() {
        return entityData.get(STRIKING);
    }

    @Nullable
    public Entity getOwnerEntity() {
        return level().getEntity(entityData.get(OWNER));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        if (owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != level() || tickCount > life) {
            discard();
            return;
        }
        Vec3 goal = resting(owner);
        if (target == null && --rest <= 0) {
            target = seek.apply(owner);
            entityData.set(STRIKING, target != null);
            rest = target == null ? 4 : rest;
        }
        double speed = 0.9D;
        if (target != null) {
            if (!target.isAlive() || target.distanceToSqr(owner) > 900.0D) {
                target = null;
                entityData.set(STRIKING, false);
                rest = 8;
            } else {
                goal = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
                speed = 1.35D;
            }
        }
        Vec3 to = goal.subtract(position());
        Vec3 step = to.length() <= speed ? to : to.normalize().scale(speed);
        setDeltaMovement(step);
        setPos(position().add(step));
        if (target != null && to.length() <= speed + 0.4D) {
            strike.accept(owner, target);
            target = null;
            entityData.set(STRIKING, false);
            rest = 18;
        }
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER, -1);
        entityData.define(STRIKING, false);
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
}
