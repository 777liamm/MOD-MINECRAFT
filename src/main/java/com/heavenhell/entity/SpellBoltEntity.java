package com.heavenhell.entity;

import com.heavenhell.registry.ModEntities;
import com.heavenhell.skill.SpellHooks;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Proyectil de hechizo con varias formas: orbe abisal, talismán, lanza de luz y lanza celestial.
 * Si tiene tiempo de formación, primero se condensa delante del lanzador y luego sale disparado.
 * Lo que pasa al golpear lo decide SpellHooks según la variante.
 */
public class SpellBoltEntity extends Entity {

    public static final int SHADOW_ORB = 0;
    public static final int TALISMAN = 1;
    public static final int LIGHT_LANCE = 2;
    public static final int CELESTIAL_SPEAR = 3;

    private static final DustParticleOptions SHADOW = new DustParticleOptions(new Vector3f(0.22F, 0.16F, 0.34F), 1.2F);
    private static final DustParticleOptions SHADOW_FINE = new DustParticleOptions(new Vector3f(0.42F, 0.36F, 0.58F), 0.7F);
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.86F, 0.45F), 1.0F);
    private static final DustParticleOptions GOLD_FINE = new DustParticleOptions(new Vector3f(1.0F, 0.95F, 0.78F), 0.7F);

    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(SpellBoltEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FORM =
            SynchedEntityData.defineId(SpellBoltEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FLYING =
            SynchedEntityData.defineId(SpellBoltEntity.class, EntityDataSerializers.BOOLEAN);

    /** Solo cliente: ultimas posiciones (la mas reciente primero) para dibujar la estela con volumen. */
    public final java.util.ArrayDeque<Vec3> trail = new java.util.ArrayDeque<>();

    private UUID ownerId;
    private float damage = 5.0F;
    private double speed = 1.5D;
    private int life = 20;
    private boolean pierce;
    private final Set<Integer> alreadyHit = new HashSet<>();

    public SpellBoltEntity(EntityType<? extends SpellBoltEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** formTicks = 0: sale directamente desde `origin`. Si no, se forma delante del lanzador y luego dispara. */
    public static SpellBoltEntity create(Level level, LivingEntity owner, int variant, Vec3 origin, float damage,
                                         double speed, double range, int formTicks, boolean pierce) {
        SpellBoltEntity bolt = new SpellBoltEntity(ModEntities.SPELL_BOLT.get(), level);
        bolt.ownerId = owner.getUUID();
        bolt.damage = damage;
        bolt.speed = speed;
        bolt.life = Math.max(1, Mth.ceil(range / speed));
        bolt.pierce = pierce;
        bolt.entityData.set(DATA_VARIANT, variant);
        bolt.entityData.set(DATA_FORM, formTicks);
        bolt.setPos(origin.x, origin.y, origin.z);
        bolt.aimAt(owner.getLookAngle());
        bolt.xo = origin.x;
        bolt.yo = origin.y;
        bolt.zo = origin.z;
        if (formTicks <= 0) {
            bolt.entityData.set(DATA_FLYING, true);
            bolt.setDeltaMovement(owner.getLookAngle().normalize().scale(speed));
        }
        level.addFreshEntity(bolt);
        return bolt;
    }

    /** Para hechizos de criaturas, que apuntan a un punto en vez de usar la mirada. */
    public void direct(Vec3 dir) {
        aimAt(dir);
        this.setDeltaMovement(dir.normalize().scale(this.speed));
    }

    public int getVariant() {
        return this.entityData.get(DATA_VARIANT);
    }

    public int getFormTicks() {
        return this.entityData.get(DATA_FORM);
    }

    public boolean isFlying() {
        return this.entityData.get(DATA_FLYING);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_VARIANT, SHADOW_ORB);
        this.entityData.define(DATA_FORM, 0);
        this.entityData.define(DATA_FLYING, false);
    }

    private void aimAt(Vec3 look) {
        this.setYRot((float) (Mth.atan2(-look.x, look.z) * (180.0D / Math.PI)));
        this.setXRot((float) (-Math.asin(Mth.clamp(look.y, -1.0D, 1.0D)) * (180.0D / Math.PI)));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            clientTick();
            if (isFlying()) {
                Vec3 m = this.getDeltaMovement();
                this.setPos(this.getX() + m.x, this.getY() + m.y, this.getZ() + m.z);
            }
            return;
        }
        ServerLevel server = (ServerLevel) this.level();
        Entity owner = this.ownerId == null ? null : server.getEntity(this.ownerId);

        if (!isFlying()) {
            if (!(owner instanceof LivingEntity living) || !living.isAlive()) {
                this.discard();
                return;
            }
            int form = getFormTicks();
            float p = Mth.clamp(this.tickCount / (float) Math.max(1, form), 0.0F, 1.0F);
            Vec3 look = living.getLookAngle();
            Vec3 right = new Vec3(-look.z, 0.0D, look.x);
            right = right.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
            Vec3 pos = living.getEyePosition().add(look.scale(1.2D + 0.4D * p)).add(right.scale(-0.12D)).add(0.0D, -0.3D, 0.0D);
            this.setPos(pos.x, pos.y, pos.z);
            aimAt(look);
            if (this.tickCount >= form) {
                aimAt(look);
                this.setDeltaMovement(look.normalize().scale(this.speed));
                this.entityData.set(DATA_FLYING, true);
                SpellHooks.onBoltLaunch(server, this, getVariant());
            }
            return;
        }

        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 to = from.add(motion);
        BlockHitResult hit = server.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) {
            SpellHooks.onBoltBlock(server, this, getVariant(), owner, hit.getLocation(), damage);
            this.discard();
            return;
        }
        double inflate = getVariant() == CELESTIAL_SPEAR ? 0.8D : getVariant() == SHADOW_ORB ? 0.6D : 0.5D;
        AABB box = new AABB(from, to).inflate(inflate);
        List<LivingEntity> targets = server.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != owner && !(e instanceof ArmorStand)
                        && !(owner instanceof com.heavenhell.entity.mob.geo.RiftCreature caster && caster.isAlliedTo(e)) && !this.alreadyHit.contains(e.getId()));
        for (LivingEntity target : targets) {
            this.alreadyHit.add(target.getId());
            boolean stop = SpellHooks.onBoltEntity(server, this, getVariant(), owner, target, damage, motion);
            if (stop || !pierce) {
                this.discard();
                return;
            }
        }
        if (--this.life <= 0) {
            SpellHooks.onBoltBlock(server, this, getVariant(), owner, to, damage);
            this.discard();
            return;
        }
        this.setPos(to.x, to.y, to.z);
    }

    // ------------------------------------------------------------------ cliente

    private void clientTick() {
        int school = getVariant() == SHADOW_ORB ? com.heavenhell.skill.MagicFx.UMBRA : com.heavenhell.skill.MagicFx.HOLY;
        if (isFlying()) {
            this.trail.addFirst(this.position());
            while (this.trail.size() > 14) {
                this.trail.removeLast();
            }
        }
        if (getVariant() == SHADOW_ORB) {
            // El orbe demoniaco se dibuja con malla propia (DemonFx): aca solo se guarda la estela y alguna brasa suelta.
            if (isFlying()) {
                if (this.tickCount % 4 == 0) {
                    Vec3 m = this.getDeltaMovement();
                    final double x = this.getX(), y = this.getY(), z = this.getZ();
                    final float dx = (float) m.x, dy = (float) m.y, dz = (float) m.z;
                    net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                            () -> () -> com.heavenhell.client.particle.MagicFxClient.handle(school, com.heavenhell.skill.MagicFx.TRAIL, x, y, z, dx, dy, dz, 0.25F));
                }
            }
            return;
        }
        if (!isFlying()) {
            // Formación: el poder se junta en espiral hacia el punto donde nace el hechizo.
            if (this.tickCount % 2 == 0) {
                float p = Mth.clamp(this.tickCount / (float) Math.max(1, getFormTicks()), 0.0F, 1.0F);
                final double x = this.getX();
                final double y = this.getY();
                final double z = this.getZ();
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> com.heavenhell.client.particle.MagicFxClient.handle(school, com.heavenhell.skill.MagicFx.HAND, x, y, z, 0.0F, 0.0F, 0.0F, p));
            }
        } else if (this.tickCount % 3 == 0) {
            Vec3 m = this.getDeltaMovement();
            final double x = this.getX();
            final double y = this.getY();
            final double z = this.getZ();
            final float dx = (float) m.x;
            final float dy = (float) m.y;
            final float dz = (float) m.z;
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.heavenhell.client.particle.MagicFxClient.handle(school, com.heavenhell.skill.MagicFx.TRAIL, x, y, z, dx, dy, dz, 0.35F));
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

    @Override
    public boolean isPickable() {
        return false;
    }
}
