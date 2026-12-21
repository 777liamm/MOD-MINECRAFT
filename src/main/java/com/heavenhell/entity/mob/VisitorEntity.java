package com.heavenhell.entity.mob;

import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.S2COpenVisitorPacket;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/**
 * Visitante del Otro Mundo: alguien que cruzó la grieta. No es un aldeano: llega, habla, ofrece un encargo y se va.
 * No se le puede dañar.
 */
public class VisitorEntity extends PathfinderMob {

    /** Cómo te trata según tu bando. */
    public static final int NOT_YET = 0;
    public static final int FRIENDLY = 1;
    public static final int COLD = 2;

    private static final int STAY_TICKS = 20 * 60 * 5;

    private int age;

    public VisitorEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }

    /** Bando al que pertenece esta visitante. */
    public Faction visitorFaction() {
        return Faction.DARKNESS;
    }

    public int attitudeTo(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (data.getState() != AwakeningState.CHOSEN || data.getFaction() == Faction.NONE) {
            return NOT_YET;
        }
        return data.getFaction() == visitorFaction() ? FRIENDLY : COLD;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 10.0F, 1.0F));
        goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.6D, 0.001F));
        goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            getNavigation().stop();
            ModNetwork.sendTo(serverPlayer, new S2COpenVisitorPacket(getId(), attitudeTo(serverPlayer)));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel server) {
            if (++age >= STAY_TICKS) {
                farewell(server);
            } else if (age % 10 == 0) {
                server.sendParticles(new DustParticleOptions(new Vector3f(0.55F, 0.05F, 0.14F), 0.9F),
                        getX(), getY() + 0.15D, getZ(), 3, 0.35D, 0.05D, 0.35D, 0.0D);
            }
        }
    }

    /** Se va por donde vino. */
    public void farewell(ServerLevel server) {
        server.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.0D, getZ(), 60, 0.3D, 0.8D, 0.3D, 0.05D);
        server.playSound(null, blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, getSoundSource(), 1.0F, 0.8F);
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // solo /kill y el vacío pueden quitarla
        return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("VisitAge", age);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        age = tag.getInt("VisitAge");
    }
}
