package com.heavenhell.entity;

import com.heavenhell.dungeon.DungeonManager;
import com.heavenhell.faction.Faction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * La puerta de grieta: brota del suelo, se abre con clic derecho y al cruzarla se entra a la mazmorra (o se sale).
 */
public class RiftPortalEntity extends Entity implements GeoEntity {

    public static final int RISE_TICKS = 40;
    public static final int OPEN_TICKS = 50;
    public static final int LIFETIME = 20 * 180;

    private static final EntityDataAccessor<Boolean> EXIT = SynchedEntityData.defineId(RiftPortalEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> LIGHT_OWNER = SynchedEntityData.defineId(RiftPortalEntity.class, EntityDataSerializers.BOOLEAN);
    /** Tick en el que se empezó a abrir; -1 mientras está cerrada. */
    private static final EntityDataAccessor<Integer> OPENED_AT = SynchedEntityData.defineId(RiftPortalEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int runId = -1;
    private java.util.UUID trialOwner;
    /** Quienes ya dieron el paso adentro y en qué tick. */
    private final java.util.Map<java.util.UUID, Integer> crossing = new java.util.HashMap<>();
    private static final int CROSS_TICKS = 13;

    public RiftPortalEntity(EntityType<? extends RiftPortalEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public void configure(Faction faction, boolean exit, int runId) {
        this.entityData.set(LIGHT_OWNER, faction == Faction.LIGHT);
        this.entityData.set(EXIT, exit);
        this.runId = runId;
    }

    /** Puerta de un juicio: quien la cruce pelea junto a su dueño. */
    public void setTrialOwner(java.util.UUID owner) {
        this.trialOwner = owner;
    }

    public boolean isExit() {
        return this.entityData.get(EXIT);
    }

    /** La puerta muestra cómo es lo que hay del otro lado. */
    public boolean showsDarkness() {
        return isExit() != this.entityData.get(LIGHT_OWNER);
    }

    public boolean isOpening() {
        return this.entityData.get(OPENED_AT) >= 0;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(EXIT, false);
        this.entityData.define(LIGHT_OWNER, true);
        this.entityData.define(OPENED_AT, -1);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (tickCount < RISE_TICKS || isOpening()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide) {
            this.entityData.set(OPENED_AT, tickCount);
            playSound(SoundEvents.IRON_DOOR_OPEN, 2.0F, 0.5F);
            playSound(SoundEvents.PORTAL_TRIGGER, 0.4F, 0.6F);
            if (player instanceof ServerPlayer server) {
                com.heavenhell.skill.SwordAnim.GATE_PUSH.play(server);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientParticles();
            return;
        }
        if (tickCount == 1) {
            playSound(SoundEvents.WARDEN_EMERGE, 1.2F, 1.2F);
        }
        if (!isExit() && tickCount > LIFETIME) {
            discard();
            return;
        }
        if (tickCount < RISE_TICKS) {
            return;
        }
        boolean open = isOpening() && tickCount - this.entityData.get(OPENED_AT) >= OPEN_TICKS;
        Faction faction = this.entityData.get(LIGHT_OWNER) ? Faction.LIGHT : Faction.DARKNESS;
        Vec3 front = Vec3.directionFromRotation(0.0F, getYRot());
        finishCrossings(faction);
        for (ServerPlayer player : level().getEntitiesOfClass(ServerPlayer.class, getBoundingBox(), p -> p.isAlive() && !p.isSpectator())) {
            Vec3 rel = player.position().subtract(position());
            double along = rel.x * front.x + rel.z * front.z;
            double across = rel.x * front.z - rel.z * front.x;
            if (Math.abs(along) > 0.7D || Math.abs(across) > 1.5D) {
                continue;
            }
            if (!open) {
                // Cerrada no se atraviesa.
                double side = along < 0.0D ? -0.35D : 0.35D;
                player.setDeltaMovement(front.x * side, 0.05D, front.z * side);
                player.hurtMarked = true;
            } else if (!crossing.containsKey(player.getUUID())) {
                if (!isExit() && trialOwner == null && com.heavenhell.data.ModCapabilities.get(player).getFaction() != faction) {
                    // no es su puerta: nada de fundido, solo el aviso
                    player.displayClientMessage(net.minecraft.network.chat.Component.translatable("dungeon.heavenhell.wrong_faction"), true);
                } else {
                    startCrossing(player);
                }
            }
        }
    }

    /** El paso no es un salto: el cuerpo entra, la pantalla se cierra y recién ahí se viaja. */
    private void startCrossing(ServerPlayer player) {
        crossing.put(player.getUUID(), tickCount);
        com.heavenhell.skill.SwordAnim.GATE_STEP.play(player);
        com.heavenhell.network.ModNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
                new com.heavenhell.network.packet.S2CGateFadePacket(showsDarkness()));
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, CROSS_TICKS, 3, false, false, false));
        player.playNotifySound(SoundEvents.PORTAL_TRAVEL, net.minecraft.sounds.SoundSource.PLAYERS, 0.25F, 1.6F);
    }

    private void finishCrossings(Faction faction) {
        var it = crossing.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (tickCount - entry.getValue() < CROSS_TICKS) {
                continue;
            }
            it.remove();
            if (!(level().getPlayerByUUID(entry.getKey()) instanceof ServerPlayer player) || !player.isAlive()) {
                continue;
            }
            if (trialOwner != null) {
                com.heavenhell.trial.Trials.enter(player, trialOwner);
            } else if (isExit()) {
                DungeonManager.leave(player);
            } else {
                int id = DungeonManager.enter(player, runId, faction);
                if (id >= 0) {
                    runId = id;
                }
            }
        }
    }

    private void clientParticles() {
        if (tickCount < RISE_TICKS) {
            Vec3 front = Vec3.directionFromRotation(0.0F, getYRot());
            for (int i = 0; i < 12; i++) {
                double across = (random.nextDouble() - 0.5D) * 6.0D;
                double along = (random.nextDouble() - 0.5D) * 2.0D;
                level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLED_DEEPSLATE.defaultBlockState()),
                        getX() + front.z * across + front.x * along, getY() + 0.2D, getZ() - front.x * across + front.z * along,
                        0.0D, 0.2D, 0.0D);
            }
        } else if (isOpening() && random.nextInt(2) == 0) {
            level().addParticle(showsDarkness() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD,
                    getX() + (random.nextDouble() - 0.5D) * 2.0D, getY() + random.nextDouble() * 5.0D,
                    getZ() + (random.nextDouble() - 0.5D) * 2.0D, 0.0D, 0.02D, 0.0D);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "gate", 0, state -> {
            if (isOpening()) {
                return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("open"));
            }
            if (!isExit() && tickCount < RISE_TICKS) {
                return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("rise"));
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop("closed"));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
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
