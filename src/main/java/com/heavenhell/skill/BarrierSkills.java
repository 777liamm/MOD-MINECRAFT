package com.heavenhell.skill;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.ArcaneEntity;
import com.heavenhell.entity.BarrierEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Maestro de barreras: dibuja el sello con la mano. También resuelve las guardias de los despertados. */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class BarrierSkills {

    private static final int MAX_BARRIERS = 2;
    private static final Map<UUID, List<BarrierEntity>> RAISED = new HashMap<>();

    private BarrierSkills() {
    }

    static void register() {
        SystemClass c = SystemClass.BARRIER_MASTER;
        Skills.add(new Skill("steady_hand", c, Skill.Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(new Skill("barrier_palm", c, Skill.Kind.ACTIVE, 1, 8, 16, BarrierSkills::palm));
        Skills.add(Skill.charged("glyph_draw", c, 1, 30, 100, (player, data, state) -> {
            state.glyph = null;
            SpellUtil.sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 1.5F);
            return true;
        }, BarrierSkills::seal));
        Skills.add(new Skill("barrier_break", c, Skill.Kind.ACTIVE, 3, 15, 30, BarrierSkills::detonate));
    }

    public static void receiveGlyph(ServerPlayer player, float[] points) {
        PlayerSkillState state = SkillManager.peek(player);
        if (state != null && state.chargeSlot >= 0 && "glyph_draw".equals(state.chargeSkill)) {
            state.glyph = points;
        }
    }

    private static boolean palm(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SwordAnim.CAST_BOLT.play(player);
        SpellUtil.sound(player, SoundEvents.SHIELD_BLOCK, 0.6F, 1.8F);
        Vec3 look = player.getLookAngle();
        Vec3 from = player.getEyePosition().add(look.scale(0.9D)).add(0.0D, -0.3D, 0.0D);
        ArcaneEntity.spawn(player, ArcaneEntity.Kind.PANEL, from, look.scale(1.1D), (hit, at) -> {
            SpellUtil.soundAt(player.serverLevel(), at, SoundEvents.AMETHYST_BLOCK_HIT, 1.0F, 1.3F);
            if (hit != null && !SpellUtil.isAlly(player, hit)) {
                SpellUtil.hurt(player, hit, 5.0F);
                hit.setDeltaMovement(look.x * 0.9D, 0.3D, look.z * 0.9D);
                hit.hurtMarked = true;
            }
        });
        return true;
    }

    private static int seal(ServerPlayer player, PlayerSystemData data, PlayerSkillState state, int held, float charge) {
        float[] points = state.glyph;
        state.glyph = null;
        if (held < 0) {
            return -1;
        }
        Glyph glyph = Glyph.read(points);
        if (glyph == null) {
            player.displayClientMessage(Component.translatable("message.heavenhell.glyph_failed"), true);
            SpellUtil.sound(player, SoundEvents.FIRE_EXTINGUISH, 0.4F, 1.6F);
            return -1;
        }
        float yaw = player.getYRot();
        float rad = yaw * ((float) Math.PI / 180.0F);
        Vec3 forward = new Vec3(-Math.sin(rad), 0.0D, Math.cos(rad));
        // El tamaño del trazo (en grados) decide el de la barrera; la prolijidad, su fuerza y duración.
        float big = Math.max(0.0F, Math.min(1.0F, (glyph.size - 8.0F) / 34.0F));
        float power = 0.7F + 0.5F * glyph.precision;
        int life = Math.round(160 + 160 * glyph.precision);
        switch (glyph.shape) {
            case BarrierEntity.WALL -> raise(player, BarrierEntity.WALL, player.position().add(forward.scale(2.5D)), yaw,
                    1.8F + 2.2F * big, life, power);
            case BarrierEntity.DOME -> raise(player, BarrierEntity.DOME, player.position(), yaw, 2.6F + 2.0F * big, life, power);
            case BarrierEntity.CAGE -> {
                LivingEntity target = SpellUtil.targetInSight(player, 24.0D, 0.93D);
                Vec3 at = target != null ? target.position() : SpellUtil.groundPoint(player, 20.0D);
                raise(player, BarrierEntity.CAGE, at, 0.0F, 1.3F + 1.2F * big, life / 2 + 60, power);
            }
            default -> raise(player, BarrierEntity.PRISM, player.position().add(forward.scale(1.6D)), yaw,
                    1.0F + 0.8F * big, life, power);
        }
        String name = new String[]{"line", "circle", "square", "triangle"}[glyph.shape];
        player.displayClientMessage(Component.translatable("glyph.heavenhell." + name)
                .append(" · " + Math.round(glyph.precision * 100.0F) + "%"), true);
        SwordAnim.CAST_GROUND.play(player);
        SwordAnim.glyph(player, SpellSchool.ARCANE, 20);
        SpellUtil.sound(player, SoundEvents.BEACON_ACTIVATE, 0.8F, 1.7F);
        SpellUtil.sound(player, SoundEvents.AMETHYST_CLUSTER_PLACE, 1.0F, 0.8F);
        return 60;
    }

    private static List<BarrierEntity> raised(ServerPlayer player) {
        List<BarrierEntity> list = RAISED.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
        list.removeIf(b -> b.isRemoved() || b.getOwnerPlayer() != player);
        return list;
    }

    private static void raise(ServerPlayer player, int shape, Vec3 at, float yaw, float size, int life, float power) {
        List<BarrierEntity> list = raised(player);
        while (list.size() >= MAX_BARRIERS) {
            list.remove(0).discard();
        }
        list.add(BarrierEntity.raise(player, shape, at, yaw, size, life, power));
    }

    private static boolean detonate(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        List<BarrierEntity> list = raised(player);
        if (list.isEmpty()) {
            SkillManager.refuse(player, state, "message.heavenhell.no_barrier");
            return false;
        }
        SwordAnim.CAST_HOLD.play(player);
        for (BarrierEntity barrier : new ArrayList<>(list)) {
            barrier.detonate();
        }
        list.clear();
        return true;
    }

    // ------------------------------------------------------------------ guardias

    /** Filo y guardia: el golpe recibido durante la guardia se anula y se devuelve. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerSkillState state = SkillManager.peek(player);
        if (state == null || player.level().getGameTime() > state.guardUntil
                || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == player) {
            return;
        }
        state.guardUntil = 0L;
        event.setCanceled(true);
        SpellUtil.sound(player, SoundEvents.ANVIL_PLACE, 0.6F, 1.8F);
        if (player.distanceToSqr(attacker) < 25.0D) {
            SpellUtil.hurt(player, attacker, 6.0F + event.getAmount() * 0.5F);
        }
    }

    /** Pulso firme: dibujando se recibe menos daño. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerSkillState state = SkillManager.peek(player);
            if (state != null && state.chargeSlot >= 0 && "glyph_draw".equals(state.chargeSkill)) {
                event.setAmount(event.getAmount() * 0.6F);
            }
        }
    }
}
