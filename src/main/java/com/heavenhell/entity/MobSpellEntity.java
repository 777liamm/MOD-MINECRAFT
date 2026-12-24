package com.heavenhell.entity;

import com.heavenhell.entity.mob.geo.RiftCreature;
import com.heavenhell.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.UUID;

/**
 * Hechizo de una criatura con cuerpo propio (modelo GeckoLib). Cada tipo tiene sus reglas; todo el daño y las
 * ataduras se resuelven en el servidor, en el mismo instante en que la animacion lo muestra.
 */
public class MobSpellEntity extends Entity implements GeoEntity {

    /** file: nombre de modelo/textura/animacion (fx_*). life: ticks que dura. */
    public enum Kind {
        ICE_DAGGER("fx_ice_dagger", 40),
        FEATHER("fx_feather", 30),
        BILE_GLOB("fx_bile_glob", 60),
        ICE_SPIKE("fx_ice_spike", 30),
        LIGHT_BLADE("fx_light_blade", 30),
        BONE_HAND("fx_bone_hand", 36),
        BILE_POOL("fx_bile_pool", 120),
        ICE_PRISON("fx_ice_prison", 40),
        HALO_BIND("fx_halo_bind", 50),
        GAZE_EYE("fx_gaze_eye", 40),
        ARROW("fx_arrow", 30),
        SKY_ARROW("fx_sky_arrow", 30),
        VINES("fx_vines", 50),
        ECHO("fx_echo", 32);

        public final String file;
        final int life;

        Kind(String file, int life) {
            this.file = file;
            this.life = life;
        }

        boolean projectile() {
            return this == ICE_DAGGER || this == FEATHER || this == BILE_GLOB || this == ARROW;
        }
    }

    public static final double BILE_GRAVITY = 0.05D;

    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(MobSpellEntity.class, EntityDataSerializers.INT);
    /** Entidad a la que sigue (prision, aros, ojo); -1 si esta suelto. */
    private static final EntityDataAccessor<Integer> DATA_ANCHOR =
            SynchedEntityData.defineId(MobSpellEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerId;
    private float damage;
    /** Seres atrapados por las raices (solo servidor). */
    private final java.util.List<LivingEntity> caught = new java.util.ArrayList<>();

    public MobSpellEntity(EntityType<? extends MobSpellEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    // ------------------------------------------------------------------ creacion

    private static MobSpellEntity make(ServerLevel level, LivingEntity owner, Kind kind, Vec3 pos, float damage) {
        MobSpellEntity spell = new MobSpellEntity(ModEntities.MOB_SPELL.get(), level);
        spell.entityData.set(DATA_KIND, kind.ordinal());
        spell.ownerId = owner.getUUID();
        spell.damage = damage;
        spell.setPos(pos.x, pos.y, pos.z);
        return spell;
    }

    /** Proyectil: sale de `from` con la velocidad dada. */
    public static void shoot(ServerLevel level, LivingEntity owner, Kind kind, Vec3 from, Vec3 velocity, float damage) {
        MobSpellEntity spell = make(level, owner, kind, from, damage);
        spell.setDeltaMovement(velocity);
        spell.aim(velocity);
        level.addFreshEntity(spell);
    }

    /** Brota del suelo debajo de `near`. */
    public static void erupt(ServerLevel level, LivingEntity owner, Kind kind, Vec3 near, float damage) {
        MobSpellEntity spell = make(level, owner, kind, ground(level, near, owner), damage);
        spell.setYRot(level.random.nextFloat() * 360.0F);
        level.addFreshEntity(spell);
    }

    /** Se pega a un ser y lo sigue. */
    public static void attach(ServerLevel level, LivingEntity owner, Kind kind, LivingEntity anchor, float damage) {
        MobSpellEntity spell = make(level, owner, kind, anchor.position(), damage);
        spell.entityData.set(DATA_ANCHOR, anchor.getId());
        spell.follow(anchor);
        level.addFreshEntity(spell);
    }

    private static Vec3 ground(Level level, Vec3 near, Entity context) {
        Vec3 from = near.add(0.0D, 1.5D, 0.0D);
        HitResult hit = level.clip(new ClipContext(from, near.add(0.0D, -6.0D, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, context));
        return hit.getType() == HitResult.Type.MISS ? near : hit.getLocation();
    }

    // ------------------------------------------------------------------ estado

    public Kind getKind() {
        return Kind.values()[Mth.clamp(this.entityData.get(DATA_KIND), 0, Kind.values().length - 1)];
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_KIND, 0);
        this.entityData.define(DATA_ANCHOR, -1);
    }

    private void aim(Vec3 dir) {
        this.setYRot((float) (Mth.atan2(dir.z, dir.x) * (180.0D / Math.PI)) - 90.0F);
        this.setXRot((float) (-Math.asin(Mth.clamp(dir.normalize().y, -1.0D, 1.0D)) * (180.0D / Math.PI)));
    }

    private void follow(Entity anchor) {
        double up = getKind() == Kind.GAZE_EYE ? anchor.getBbHeight() + 1.6D : 0.0D;
        this.setPos(anchor.getX(), anchor.getY() + up, anchor.getZ());
    }

    @Override
    public void tick() {
        super.tick();
        Kind kind = getKind();
        int anchorId = this.entityData.get(DATA_ANCHOR);
        Entity anchor = anchorId < 0 ? null : this.level().getEntity(anchorId);
        if (anchor != null) {
            follow(anchor);
        }
        if (this.level().isClientSide) {
            if (kind.projectile()) {
                Vec3 move = this.getDeltaMovement();
                if (kind == Kind.BILE_GLOB) {
                    move = move.add(0.0D, -BILE_GRAVITY, 0.0D);
                    this.setDeltaMovement(move);
                }
                this.setPos(this.position().add(move));
            }
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        Entity found = this.ownerId == null ? null : level.getEntity(this.ownerId);
        LivingEntity owner = found instanceof LivingEntity living && living.isAlive() ? living : null;
        // Las ataduras mueren con quien las lanzo o con quien las sufre.
        if (anchorId >= 0 && (owner == null || anchor == null || !anchor.isAlive())) {
            discard();
            return;
        }
        if (this.tickCount > kind.life) {
            discard();
            return;
        }
        switch (kind) {
            case ICE_DAGGER, FEATHER, BILE_GLOB, ARROW -> fly(level, owner, kind);
            case SKY_ARROW -> {
                if (this.tickCount == 14) {
                    sound(SoundEvents.ARROW_HIT, 1.2F, 0.7F);
                    for (LivingEntity e : victims(level, owner, this.position().add(0, 1.0D, 0), 1.1D)) {
                        e.hurt(source(owner), this.damage);
                    }
                }
            }
            case VINES -> {
                if (this.tickCount == 14) {
                    sound(SoundEvents.ROOTS_BREAK, 2.0F, 0.6F);
                    sound(SoundEvents.AZALEA_LEAVES_PLACE, 2.0F, 0.8F);
                    for (LivingEntity e : victims(level, owner, this.position().add(0, 1.0D, 0), 1.5D)) {
                        if (e.hurt(source(owner), this.damage)) {
                            this.caught.add(e);
                        }
                    }
                }
                if (this.tickCount >= 14 && this.tickCount < 46) {
                    this.caught.forEach(MobSpellEntity::root);
                }
            }
            case ECHO -> {
                // Solo se ve: la escucha la resuelve el arquero.
            }
            case ICE_SPIKE -> {
                if (this.tickCount == 13) {
                    sound(SoundEvents.GLASS_HIT, 1.2F, 0.6F);
                    sound(SoundEvents.PLAYER_HURT_FREEZE, 0.8F, 0.8F);
                    for (LivingEntity e : victims(level, owner, this.position().add(0, 1, 0), 1.3D)) {
                        if (e.hurt(source(owner), this.damage)) {
                            chill(e, 80, 2);
                            e.push(0.0D, 0.45D, 0.0D);
                            e.hurtMarked = true;
                        }
                    }
                }
            }
            case LIGHT_BLADE -> {
                if (this.tickCount == 14) {
                    sound(SoundEvents.TRIDENT_HIT_GROUND, 1.0F, 1.6F);
                    sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 0.7F);
                    for (LivingEntity e : victims(level, owner, this.position().add(0, 1.2D, 0), 1.2D)) {
                        e.hurt(source(owner), this.damage);
                    }
                }
            }
            case BONE_HAND -> {
                if (this.tickCount == 9) {
                    sound(SoundEvents.SKELETON_AMBIENT, 1.0F, 0.5F);
                }
                if (this.tickCount == 17) {
                    sound(SoundEvents.SKELETON_HURT, 1.0F, 0.6F);
                    for (LivingEntity e : victims(level, owner, this.position().add(0, 1, 0), 1.1D)) {
                        if (e.hurt(source(owner), this.damage)) {
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 6));
                            e.setDeltaMovement(0.0D, 0.0D, 0.0D);
                            e.hurtMarked = true;
                        }
                    }
                }
            }
            case BILE_POOL -> {
                if (this.tickCount % 10 == 0) {
                    for (LivingEntity e : victims(level, owner, this.position().add(0, 0.6D, 0), 1.5D)) {
                        if (Math.abs(e.getY() - getY()) < 1.0D && e.hurt(source(owner), this.damage)) {
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
                            e.addEffect(new MobEffectInstance(MobEffects.WITHER, 30, 0));
                        }
                    }
                    level.sendParticles(ParticleTypes.ITEM_SLIME, getX(), getY() + 0.2D, getZ(), 3, 0.8D, 0.1D, 0.8D, 0.0D);
                }
            }
            case ICE_PRISON -> {
                LivingEntity held = (LivingEntity) anchor;
                if (this.tickCount == 1) {
                    sound(SoundEvents.PLAYER_HURT_FREEZE, 1.4F, 0.6F);
                }
                if (held == null) {
                    return;
                }
                if (this.tickCount >= 6 && this.tickCount < 37) {
                    root(held);
                    held.setTicksFrozen(Math.min(130, held.getTicksFrozen() + 12));
                }
                if (this.tickCount == 37) {
                    sound(SoundEvents.GLASS_HIT, 1.6F, 0.5F);
                    held.hurt(source(owner), this.damage);
                }
            }
            case HALO_BIND -> {
                LivingEntity held = (LivingEntity) anchor;
                if (held == null) {
                    return;
                }
                if (this.tickCount == 8) {
                    sound(SoundEvents.BEACON_ACTIVATE, 1.0F, 1.8F);
                }
                if (this.tickCount >= 9 && this.tickCount < 46) {
                    root(held);
                    if (this.tickCount % 12 == 0) {
                        held.hurt(source(owner), this.damage);
                    }
                }
            }
            case GAZE_EYE -> gaze(level, owner);
        }
    }

    private void fly(ServerLevel level, LivingEntity owner, Kind kind) {
        Vec3 from = this.position();
        Vec3 move = this.getDeltaMovement();
        if (kind == Kind.BILE_GLOB) {
            move = move.add(0.0D, -BILE_GRAVITY, 0.0D);
            this.setDeltaMovement(move);
        }
        Vec3 to = from.add(move);
        HitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) {
            to = wall.getLocation();
        }
        List<LivingEntity> hit = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(0.45D),
                e -> hostileTo(owner, e));
        if (!hit.isEmpty()) {
            LivingEntity e = hit.get(0);
            if (e.hurt(source(owner), this.damage)) {
                if (kind == Kind.ICE_DAGGER) {
                    chill(e, 60, 1);
                }
                sound(kind == Kind.ICE_DAGGER ? SoundEvents.GLASS_HIT : SoundEvents.ARROW_HIT, 1.0F, 1.4F);
            }
            land(level, owner, kind, e.position());
        } else if (wall.getType() != HitResult.Type.MISS) {
            sound(kind == Kind.BILE_GLOB ? SoundEvents.SLIME_BLOCK_BREAK : SoundEvents.ARROW_HIT, 0.8F, 1.0F);
            land(level, owner, kind, to);
        } else {
            this.setPos(to.x, to.y, to.z);
        }
    }

    /** El proyectil se deshace; la bilis deja un charco. */
    private void land(ServerLevel level, LivingEntity owner, Kind kind, Vec3 at) {
        if (kind == Kind.BILE_GLOB && owner != null) {
            erupt(level, owner, Kind.BILE_POOL, at.add(0.0D, 0.2D, 0.0D), this.damage * 0.4F);
        }
        discard();
    }

    /** El ojo se abre y castiga a quien lo este mirando (o a su dueño) en ese instante. */
    private void gaze(ServerLevel level, LivingEntity owner) {
        if (owner == null) {
            return;
        }
        LivingEntity focus = owner instanceof Mob mob ? mob.getTarget() : null;
        if (focus != null) {
            Vec3 to = focus.position().subtract(this.position());
            this.setYRot((float) (Mth.atan2(to.z, to.x) * (180.0D / Math.PI)) - 90.0F);
        }
        if (this.tickCount == 2) {
            sound(SoundEvents.BEACON_POWER_SELECT, 2.0F, 1.6F);
        }
        if (this.tickCount != 29) {
            return;
        }
        sound(SoundEvents.WARDEN_SONIC_BOOM, 0.8F, 2.0F);
        for (LivingEntity e : victims(level, owner, this.position(), 24.0D)) {
            Vec3 eyes = e.getEyePosition();
            Vec3 look = e.getViewVector(1.0F);
            boolean watching = look.dot(this.position().subtract(eyes).normalize()) > 0.75D
                    || look.dot(owner.position().add(0, 1.5D, 0).subtract(eyes).normalize()) > 0.75D;
            if (watching && e.hasLineOfSight(owner) && e.hurt(source(owner), this.damage)) {
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
            }
        }
    }

    // ------------------------------------------------------------------ comun

    private static boolean hostileTo(LivingEntity owner, LivingEntity e) {
        if (e == owner || !e.isAlive() || e instanceof RiftCreature other && owner instanceof RiftCreature own && own.isAlliedTo(other)) {
            return false;
        }
        if (e instanceof Player player) {
            return !player.isCreative() && !player.isSpectator();
        }
        return owner instanceof Mob mob && mob.getTarget() == e;
    }

    private List<LivingEntity> victims(ServerLevel level, LivingEntity owner, Vec3 at, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                e -> hostileTo(owner, e) && e.position().add(0, e.getBbHeight() / 2, 0).distanceTo(at) <= radius + e.getBbWidth());
    }

    private DamageSource source(LivingEntity owner) {
        return owner == null ? damageSources().magic() : damageSources().indirectMagic(this, owner);
    }

    private static void chill(LivingEntity e, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, amplifier));
        e.setTicksFrozen(Math.min(130, e.getTicksFrozen() + 60));
    }

    /** Clava al ser en el lugar: no camina ni salta mientras dure. */
    private static void root(LivingEntity e) {
        e.setDeltaMovement(0.0D, Math.min(0.0D, e.getDeltaMovement().y), 0.0D);
        e.hurtMarked = true;
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 6, false, false));
    }

    private void sound(SoundEvent event, float volume, float pitch) {
        this.level().playSound(null, getX(), getY(), getZ(), event, net.minecraft.sounds.SoundSource.HOSTILE, volume, pitch);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 0,
                state -> state.setAndContinue(RawAnimation.begin().thenPlay("play"))));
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
    public boolean isPickable() {
        return false;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
