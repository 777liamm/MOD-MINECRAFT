package com.heavenhell.entity.mob;

import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.S2COpenVisitorPacket;
import com.heavenhell.visit.VisitorKind;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import com.heavenhell.visit.VisitorSavedData;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.core.BlockPos;
import org.joml.Vector3f;

/**
 * Visitante del Otro Mundo: alguien que cruzó la grieta. A los de su bando les habla y les da encargos; a los del
 * bando contrario los ataca, y solo ellos pueden dañarlo.
 */
public class VisitorEntity extends PathfinderMob {

    /** Cómo te trata según tu bando. */
    public static final int NOT_YET = 0;
    public static final int FRIENDLY = 1;
    public static final int COLD = 2;

    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(VisitorEntity.class, EntityDataSerializers.INT);

    private static final int HOME_RADIUS = 12;

    /** Partida en la que lo instaló el mundo; -1 si lo puso un jugador. */
    private int epoch = -1;

    public VisitorEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 120.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.FOLLOW_RANGE, 14.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(KIND, 0);
    }

    public VisitorKind kind() {
        return VisitorKind.byOrdinal(entityData.get(KIND));
    }

    public void setKind(VisitorKind kind) {
        entityData.set(KIND, kind.ordinal());
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable(kind().langKey("name"));
    }

    /** Bando del que viene. */
    public Faction visitorFaction() {
        return kind().faction();
    }

    /** Los de un asentamiento no se alejan de su puesto. */
    private int homeRadius() {
        return kind().isResident() ? 3 : HOME_RADIUS;
    }

    public int attitudeTo(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (data.getState() != AwakeningState.CHOSEN || data.getFaction() == Faction.NONE) {
            return NOT_YET;
        }
        return data.getFaction() == visitorFaction() ? FRIENDLY : COLD;
    }

    /** Fija su lugar en el mundo. */
    public void settle(BlockPos pos, int worldEpoch) {
        restrictTo(pos, homeRadius());
        epoch = worldEpoch;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15D, true));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.8D));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 10.0F, 1.0F));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.6D, 0.001F));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> target instanceof ServerPlayer player && attitudeTo(player) == COLD));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            int attitude = attitudeTo(serverPlayer);
            if (attitude == COLD) {
                return InteractionResult.PASS;
            }
            getNavigation().stop();
            ModNetwork.sendTo(serverPlayer, new S2COpenVisitorPacket(getId(), attitude));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
        if (level() instanceof ServerLevel server) {
            if (epoch >= 0 && tickCount % 40 == 1 && epoch != VisitorSavedData.get(server.getServer()).epoch()) {
                discard();
                return;
            }
            if (getTarget() == null && tickCount % 40 == 0) {
                heal(4.0F);
            }
            if (tickCount % 10 == 0) {
                server.sendParticles(new DustParticleOptions(visitorFaction() == Faction.LIGHT
                                ? new Vector3f(0.95F, 0.82F, 0.45F) : new Vector3f(0.55F, 0.05F, 0.14F), 0.9F),
                        getX(), getY() + 0.15D, getZ(), 2, 0.35D, 0.05D, 0.35D, 0.0D);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean enemy = source.getEntity() instanceof ServerPlayer player && attitudeTo(player) == COLD;
        return (enemy || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) && super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (epoch >= 0 && level() instanceof ServerLevel server) {
            VisitorSavedData.get(server.getServer()).markFallen(kind(), server.getGameTime());
        }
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
        tag.putInt("WorldEpoch", epoch);
        if (hasRestriction()) {
            tag.put("Home", NbtUtils.writeBlockPos(getRestrictCenter()));
        }
        tag.putString("VisitorKind", kind().name());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        epoch = tag.contains("WorldEpoch") ? tag.getInt("WorldEpoch") : -1;
        if (tag.contains("Home")) {
        }
        for (VisitorKind k : VisitorKind.values()) {
            if (k.name().equals(tag.getString("VisitorKind"))) {
                setKind(k);
            }
        }
        if (tag.contains("Home")) {
            restrictTo(NbtUtils.readBlockPos(tag.getCompound("Home")), homeRadius());
        }
    }
}
