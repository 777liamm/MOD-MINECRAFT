package com.heavenhell.entity;

import com.heavenhell.dungeon.DungeonManager;
import com.heavenhell.faction.Faction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/** Desgarro en el aire: la entrada a una mazmorra de grieta, o su salida. */
public class RiftPortalEntity extends Entity {

    public static final int OPEN_TICKS = 30;
    public static final int LIFETIME = 20 * 60;

    private static final EntityDataAccessor<Boolean> EXIT = SynchedEntityData.defineId(RiftPortalEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> LIGHT_OWNER = SynchedEntityData.defineId(RiftPortalEntity.class, EntityDataSerializers.BOOLEAN);

    private int runId = -1;

    public RiftPortalEntity(EntityType<? extends RiftPortalEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void configure(Faction faction, boolean exit, int runId) {
        this.entityData.set(LIGHT_OWNER, faction == Faction.LIGHT);
        this.entityData.set(EXIT, exit);
        this.runId = runId;
    }

    public boolean isExit() {
        return this.entityData.get(EXIT);
    }

    /** El desgarro muestra el color de lo que hay del otro lado. */
    public boolean showsDarkness() {
        return isExit() != this.entityData.get(LIGHT_OWNER);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(EXIT, false);
        this.entityData.define(LIGHT_OWNER, true);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            for (int i = 0; i < 2; i++) {
                double y = getY() + random.nextDouble() * 3.0D;
                level().addParticle(showsDarkness() ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.END_ROD,
                        getX() + (random.nextDouble() - 0.5D) * 1.2D, y, getZ() + (random.nextDouble() - 0.5D) * 1.2D,
                        0.0D, 0.01D, 0.0D);
            }
            return;
        }
        if (tickCount == 1) {
            playSound(SoundEvents.PORTAL_TRIGGER, 0.35F, 1.8F);
        }
        if (!isExit() && tickCount > LIFETIME) {
            discard();
            return;
        }
        if (tickCount < OPEN_TICKS) {
            return;
        }
        Faction faction = this.entityData.get(LIGHT_OWNER) ? Faction.LIGHT : Faction.DARKNESS;
        for (ServerPlayer player : level().getEntitiesOfClass(ServerPlayer.class, getBoundingBox(), p -> p.isAlive() && !p.isSpectator())) {
            if (isExit()) {
                DungeonManager.leave(player);
            } else {
                int id = DungeonManager.enter(player, runId, faction);
                if (id >= 0) {
                    runId = id;
                }
            }
        }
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
