package com.heavenhell.entity.mob.geo;

import com.heavenhell.entity.SpellBoltEntity;
import com.heavenhell.entity.SpellFormEntity;
import com.heavenhell.entity.mob.RiftLarvaEntity;
import com.heavenhell.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Liche: dispara tres orbes en abanico y, cada tanto, abre sellos de los que salen larvas. */
public class LichEntity extends FloatingCreature {

    private static final int CAST = 1;
    private static final int SUMMON = 2;

    private int summonCooldown = 60;

    public LichEntity(EntityType<? extends LichEntity> type, Level level) {
        super(type, level);
        this.xpReward = 30;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 70.0D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FLYING_SPEED, 0.4D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D)
                .add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public boolean isLight() {
        return false;
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEAD;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.summonCooldown > 0) {
            this.summonCooldown--;
        }
    }

    @Override
    protected String animationFor(int action) {
        return action == CAST ? "cast" : "summon";
    }

    @Override
    protected void chooseAction(LivingEntity target) {
        if (this.summonCooldown <= 0) {
            this.summonCooldown = 260;
            startAction(SUMMON, 44, 30);
            this.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 2.0F, 0.6F);
        } else {
            startAction(CAST, 32, 34);
            this.playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.0F, 0.7F);
        }
    }

    @Override
    protected void performAction(int action, int tick) {
        ServerLevel level = (ServerLevel) this.level();
        LivingEntity target = getTarget();
        if (action == CAST && tick == 20 && target != null) {
            Vec3 from = this.position().add(0.0D, 1.8D, 0.0D);
            Vec3 aim = target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D).subtract(from).normalize();
            for (int i = -1; i <= 1; i++) {
                Vec3 dir = aim.yRot(i * 0.3F);
                SpellBoltEntity.create(level, this, SpellBoltEntity.SHADOW_ORB, from.add(dir.scale(1.0D)),
                        power(0.9F), 0.7D, 26.0D, 0, false).direct(dir);
            }
            this.playSound(SoundEvents.WITHER_SHOOT, 0.8F, 1.3F);
        } else if (action == SUMMON && tick == 28) {
            SpellFormEntity.rings(level, SpellFormEntity.UMBRA, this.position(), 1.5F, 3.0F, 24);
            int alive = level.getEntitiesOfClass(RiftLarvaEntity.class, getBoundingBox().inflate(20.0D)).size();
            for (int i = 0; i < 2 && alive + i < 4; i++) {
                RiftLarvaEntity larva = ModEntities.RIFT_LARVA.get().create(level);
                if (larva == null) {
                    break;
                }
                Vec3 at = this.position().add(i == 0 ? 2.0D : -2.0D, 0.0D, 0.0D);
                larva.moveTo(at.x, at.y, at.z, this.getYRot(), 0.0F);
                larva.setTarget(target);
                level.addFreshEntity(larva);
                SpellFormEntity.flame(level, SpellFormEntity.UMBRA, at, 0.9F, 2.0F, 14);
            }
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_SKELETON_DEATH;
    }
}
