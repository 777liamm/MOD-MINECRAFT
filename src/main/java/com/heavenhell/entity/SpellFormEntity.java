package com.heavenhell.entity;

import com.heavenhell.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * Forma de magia con cuerpo propio: columna de llama, sello giratorio en el suelo, aros que suben por un cuerpo o
 * cadena de eslabones. Es solo presencia: el daño y los efectos los decide la habilidad que la crea; esta entidad
 * existe para que el hechizo sea un objeto (con modelo y animación) y no una nube de partículas.
 */
public class SpellFormEntity extends Entity {

    public static final int FLAME = 0;
    public static final int CIRCLE = 1;
    public static final int RINGS = 2;
    public static final int CHAIN = 3;
    public static final int BLAST = 4;
    public static final int TETHER = 5;
    public static final int WINGS = 6;

    public static final int UMBRA = 0;
    public static final int SOUL = 1;
    public static final int HOLY = 2;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(SpellFormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SCHOOL = SynchedEntityData.defineId(SpellFormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(SpellFormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(SpellFormEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HEIGHT = SynchedEntityData.defineId(SpellFormEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(SpellFormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(SpellFormEntity.class, EntityDataSerializers.INT);

    public SpellFormEntity(EntityType<? extends SpellFormEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    // ------------------------------------------------------------------ creación

    private static SpellFormEntity spawn(ServerLevel level, int kind, int school, Vec3 pos, float size, float height, int life, int ownerId, int targetId) {
        SpellFormEntity e = new SpellFormEntity(ModEntities.SPELL_FORM.get(), level);
        e.setPos(pos.x, pos.y, pos.z);
        e.entityData.set(DATA_KIND, kind);
        e.entityData.set(DATA_SCHOOL, school);
        e.entityData.set(DATA_LIFE, Math.max(2, life));
        e.entityData.set(DATA_SIZE, size);
        e.entityData.set(DATA_HEIGHT, height);
        e.entityData.set(DATA_OWNER, ownerId);
        e.entityData.set(DATA_TARGET, targetId);
        level.addFreshEntity(e);
        playFormSound(level, kind, school, pos, size);
        return e;
    }

    /** Sonido propio de cada escuela: impacto en las explosiones, conjuro en el resto. */
    private static void playFormSound(ServerLevel level, int kind, int school, Vec3 pos, float size) {
        boolean holy = school == HOLY;
        boolean impact = kind == BLAST;
        net.minecraft.sounds.SoundEvent ev = holy
                ? (impact ? com.heavenhell.registry.ModSounds.HOLY_IMPACT.get() : com.heavenhell.registry.ModSounds.HOLY_CAST.get())
                : (impact ? com.heavenhell.registry.ModSounds.DEMON_IMPACT.get() : com.heavenhell.registry.ModSounds.DEMON_CAST.get());
        float vol = 0.7F + Math.min(0.5F, size * 0.08F);
        level.playSound(null, pos.x, pos.y, pos.z, ev, net.minecraft.sounds.SoundSource.PLAYERS, vol, 0.95F + level.random.nextFloat() * 0.1F);
    }

    /** Columna de llamas: radio en la base, altura y duración en ticks. */
    public static SpellFormEntity flame(ServerLevel level, int school, Vec3 pos, float radius, float height, int life) {
        return spawn(level, FLAME, school, pos, radius, height, life, -1, -1);
    }

    /** Sello giratorio pegado al suelo. */
    public static SpellFormEntity circle(ServerLevel level, int school, Vec3 pos, float radius, int life) {
        return spawn(level, CIRCLE, school, pos, radius, 0.0F, life, -1, -1);
    }

    /** Aros de sello que suben alrededor de un cuerpo de la altura dada. */
    public static SpellFormEntity rings(ServerLevel level, int school, Vec3 pos, float radius, float height, int life) {
        return spawn(level, RINGS, school, pos, radius, height, life, -1, -1);
    }

    /** Cadena que une la mano del lanzador con el objetivo y lo ata con un collar de eslabones. */
    /** Explosion demoniaca: caparazon que se infla y se desgarra, onda de aros rotos y esquirlas. */
    public static SpellFormEntity blast(ServerLevel level, int school, Vec3 pos, float radius, int life) {
        return spawn(level, BLAST, school, pos, radius, 0.0F, life, -1, -1);
    }

    /** Atadura de energia de la mano del lanzador al objetivo (garra de alma, hilo de curacion). */
    public static SpellFormEntity tether(ServerLevel level, int school, LivingEntity owner, LivingEntity target, int life) {
        return spawn(level, TETHER, school, target.position(), 1.0F, 0.0F, life, owner.getId(), target.getId());
    }

    /** Alas de plumas que siguen al lanzador mientras dura la habilidad. */
    public static SpellFormEntity wings(ServerLevel level, int school, LivingEntity owner, int life) {
        return spawn(level, WINGS, school, owner.position(), 1.0F, 0.0F, life, owner.getId(), -1);
    }

    public static SpellFormEntity chain(ServerLevel level, int school, LivingEntity owner, LivingEntity target, int life) {
        return spawn(level, CHAIN, school, target.position(), target.getBbWidth(), target.getBbHeight(), life, owner.getId(), target.getId());
    }

    // ------------------------------------------------------------------ datos

    public int getKind() {
        return this.entityData.get(DATA_KIND);
    }

    public int getSchool() {
        return this.entityData.get(DATA_SCHOOL);
    }

    public int getLife() {
        return this.entityData.get(DATA_LIFE);
    }

    public float getSize() {
        return this.entityData.get(DATA_SIZE);
    }

    public float getHeight2() {
        return this.entityData.get(DATA_HEIGHT);
    }

    public int getOwnerEntityId() {
        return this.entityData.get(DATA_OWNER);
    }

    public int getTargetEntityId() {
        return this.entityData.get(DATA_TARGET);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_KIND, FLAME);
        this.entityData.define(DATA_SCHOOL, UMBRA);
        this.entityData.define(DATA_LIFE, 20);
        this.entityData.define(DATA_SIZE, 1.0F);
        this.entityData.define(DATA_HEIGHT, 2.0F);
        this.entityData.define(DATA_OWNER, -1);
        this.entityData.define(DATA_TARGET, -1);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (this.tickCount >= getLife()) {
            this.discard();
            return;
        }
        if (getKind() == WINGS) {
            Entity owner = this.level().getEntity(getOwnerEntityId());
            if (owner == null || !owner.isAlive()) {
                this.discard();
            }
        }
        if (getKind() == CHAIN) {
            Entity target = this.level().getEntity(getTargetEntityId());
            Entity owner = this.level().getEntity(getOwnerEntityId());
            if (target == null || !target.isAlive() || owner == null || !owner.isAlive()) {
                this.discard();
            }
        }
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
