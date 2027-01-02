package com.heavenhell.skill;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.classes.Subclass;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.ArcaneEntity;
import com.heavenhell.entity.ArcaneEntity.Element;
import com.heavenhell.entity.AuraSlashEntity;
import com.heavenhell.entity.SpiritBladeEntity;
import com.heavenhell.item.ConjuredBladeItem;
import com.heavenhell.registry.ModItems;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Las espadas invocadas. La de hielo la comparten el Caballero de escarcha (la empuña y encadena golpes: el tercero
 * congela) y el Criomante (la hace flotar y la dirige a distancia, con menos fuerza). La de aura es del Caballero de aura.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class ConjuredSkills {

    private static final int DURATION = 600;

    private ConjuredSkills() {
    }

    static void register() {
        Skills.add(new Skill("ice_blade", SystemClass.KNIGHT, Skill.Kind.ACTIVE, 10, 35, 700,
                ConjuredSkills::iceBlade).of(Subclass.FROST_KNIGHT));
        Skills.add(new Skill("floating_ice_blade", SystemClass.MAGE, Skill.Kind.ACTIVE, 10, 35, 600,
                ConjuredSkills::floatingBlade).of(Subclass.CRYOMANCER));
        Skills.add(new Skill("aura_blade", SystemClass.KNIGHT, Skill.Kind.ACTIVE, 10, 35, 700,
                ConjuredSkills::auraBlade).of(Subclass.AURA_KNIGHT));
        Skills.add(new Skill("godspeed", SystemClass.MAGE, Skill.Kind.ACTIVE, 14, 40, 700,
                ConjuredSkills::godspeed).of(Subclass.ELECTROMANCER));
        Skills.add(new Skill("storm_godspeed", SystemClass.KNIGHT, Skill.Kind.ACTIVE, 14, 40, 700,
                ConjuredSkills::godspeed).of(Subclass.STORM_KNIGHT));
    }

    /** Pone la espada en un hueco libre de la barra y la selecciona: nunca pisa ni guarda lo que ya tenías. */
    private static boolean summon(ServerPlayer player, PlayerSkillState state, int element) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ModItems.CONJURED_BLADE.get())) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        int slot = inv.getItem(inv.selected).isEmpty() ? inv.selected : -1;
        for (int i = 0; i < 9 && slot < 0; i++) {
            if (inv.getItem(i).isEmpty()) {
                slot = i;
            }
        }
        if (slot < 0) {
            SkillManager.refuse(player, state, "message.heavenhell.no_free_slot");
            return false;
        }
        inv.setItem(slot, ConjuredBladeItem.create(new ItemStack(ModItems.CONJURED_BLADE.get()), element, player,
                player.level().getGameTime() + DURATION));
        inv.selected = slot;
        player.connection.send(new ClientboundSetCarriedItemPacket(slot));
        SwordAnim.DARK_EDGE_PLAIN.play(player);
        return true;
    }

    private static boolean iceBlade(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!summon(player, state, ConjuredBladeItem.ICE)) {
            return false;
        }
        state.bladeHits = 0;
        ArcaneEntity.charge(player, Element.ICE, 14);
        Auras.weapon(player, Auras.ICE, DURATION);
        MagicFx.ascend(player.serverLevel(), MagicFx.FROST, player.position(), 1.0D);
        SpellUtil.sound(player, SoundEvents.GLASS_PLACE, 1.0F, 0.6F);
        SpellUtil.sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 1.5F);
        return true;
    }

    private static boolean auraBlade(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!summon(player, state, ConjuredBladeItem.AURA)) {
            return false;
        }
        state.bladeHits = 0;
        Auras.weapon(player, Auras.AURA, DURATION);
        MagicFx.ascend(player.serverLevel(), MagicFx.AURA, player.position(), 1.0D);
        SpellUtil.sound(player, SoundEvents.BEACON_ACTIVATE, 0.9F, 1.6F);
        return true;
    }

    private static boolean floatingBlade(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SwordAnim.CAST_HOLD.play(player);
        ArcaneEntity.charge(player, Element.ICE, 14);
        SpellUtil.sound(player, SoundEvents.GLASS_PLACE, 1.0F, 0.6F);
        int[] hits = {0};
        double mastery = Mastery.sword(data.getSystemClass());
        SpiritBladeEntity.spawn(player, DURATION - 100, ConjuredSkills::seek, (owner, target) -> {
            Vec3 at = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
            SpellUtil.hurt(owner, target, (float) (7.0D * mastery));
            MagicFx.send(owner.serverLevel(), MagicFx.FROST, MagicFx.CLEAVE, at, owner.getLookAngle(), 0.45F);
            boolean third = ++hits[0] % 3 == 0;
            freeze(target, third ? 60 : 20, third ? 3 : 0);
            if (third) {
                MagicFx.burst(owner.serverLevel(), MagicFx.FROST, at, 0.6F);
            }
            SpellUtil.soundAt(owner.serverLevel(), at, SoundEvents.GLASS_BREAK, 0.7F, 1.4F);
        });
        return true;
    }

    /** A quién persigue: lo que el mago está mirando o, si no, lo que lo acaba de atacar. */
    private static LivingEntity seek(ServerPlayer owner) {
        LivingEntity seen = SpellUtil.targetInSight(owner, 22.0D, 0.93D);
        if (seen != null && !SpellUtil.isAlly(owner, seen)) {
            return seen;
        }
        LivingEntity attacker = owner.getLastHurtByMob();
        return attacker != null && attacker.isAlive() && attacker.distanceToSqr(owner) < 400.0D
                && !SpellUtil.isAlly(owner, attacker) ? attacker : null;
    }

    private static void freeze(LivingEntity target, int ticks, int level) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level));
        target.setTicksFrozen(Math.max(target.getTicksFrozen(), ticks * 3));
    }

    /**
     * Velocidad del trueno: diez segundos con el cuerpo cargado. Corre y salta como un relámpago, deja el rastro de
     * por dónde pasó y electrocuta a quien roza.
     */
    private static boolean godspeed(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        int time = 200;
        SwordAnim.CAST_HOLD.play(player);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, time, 4, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, time, 2, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, time, 2, false, false));
        Auras.body(player, Auras.LIGHTNING, time);
        Auras.weapon(player, Auras.LIGHTNING, time);
        SpellUtil.sound(player, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7F, 1.8F);
        Vec3[] last = {player.position()};
        java.util.Map<Integer, Integer> shocked = new java.util.HashMap<>();
        for (int t = 2; t <= time; t += 2) {
            int tick = t;
            SkillManager.schedule(t, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                Vec3 now = player.position();
                double moved = now.distanceTo(last[0]);
                if (moved > 0.6D && moved < 12.0D) {
                    MagicFx.send(player.serverLevel(), MagicFx.STORM, MagicFx.ARC, last[0].add(0.0D, 0.9D, 0.0D),
                            now.subtract(last[0]), 1.0F);
                } else if (tick % 12 == 0) {
                    double a = player.getRandom().nextDouble() * Math.PI * 2.0D;
                    MagicFx.send(player.serverLevel(), MagicFx.STORM, MagicFx.ARC, now.add(0.0D, 1.0D, 0.0D),
                            new Vec3(Math.cos(a) * 1.3D, -0.9D, Math.sin(a) * 1.3D), 1.0F);
                }
                last[0] = now;
                player.fallDistance = 0.0F;
                for (LivingEntity e : SpellUtil.around(player, now.add(0.0D, 1.0D, 0.0D), 2.0D)) {
                    if (!SpellUtil.isAlly(player, e) && tick - shocked.getOrDefault(e.getId(), -100) >= 20) {
                        shocked.put(e.getId(), tick);
                        SpellUtil.hurt(player, e, 4.0F);
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3));
                        MagicFx.send(player.serverLevel(), MagicFx.STORM, MagicFx.ARC, now.add(0.0D, 1.0D, 0.0D),
                                e.position().add(0.0D, e.getBbHeight() * 0.5D, 0.0D).subtract(now.add(0.0D, 1.0D, 0.0D)), 1.0F);
                        SpellUtil.soundAt(player.serverLevel(), e.position(), SoundEvents.TRIDENT_THUNDER, 0.25F, 2.0F);
                    }
                }
            });
        }
        return true;
    }

    /** Un golpe normal con la espada invocada: cada tercero suelta su efecto. */
    static void onBladeHit(ServerPlayer player, PlayerSkillState state, LivingEntity target, ItemStack stack) {
        Vec3 at = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
        Vec3 look = player.getLookAngle();
        boolean ice = ConjuredBladeItem.element(stack) == ConjuredBladeItem.ICE;
        int school = ice ? MagicFx.FROST : MagicFx.AURA;
        boolean third = ++state.bladeHits % 3 == 0;
        MagicFx.send(player.serverLevel(), school, MagicFx.CLEAVE, at, look, third ? 0.8F : 0.25F);
        if (ice) {
            freeze(target, third ? 60 : 25, third ? 4 : 0);
            if (third) {
                MagicFx.erupt(player.serverLevel(), school, target.position(), 0.9D, 2.4D);
                SpellUtil.soundAt(player.serverLevel(), at, SoundEvents.GLASS_BREAK, 1.0F, 0.8F);
            }
        } else if (third) {
            Vec3 origin = player.getEyePosition().add(0.0D, -0.35D, 0.0D).add(look.scale(1.2D));
            AuraSlashEntity.fire(player.level(), player, origin, look, AuraSlashEntity.AURA, -25.0F, 1.1F, 7.0F, 20.0F, 1.7F);
            SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.5F);
        }
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (event.getEntity().getItem().is(ModItems.CONJURED_BLADE.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        event.getDrops().removeIf(item -> item.getItem().is(ModItems.CONJURED_BLADE.get()));
    }
}
