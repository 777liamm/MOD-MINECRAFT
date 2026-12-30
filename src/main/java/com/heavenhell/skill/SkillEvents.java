package com.heavenhell.skill;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.AuraSlashEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.common.Mod;

/** Eventos del servidor que alimentan las habilidades: tick, golpes y contraataques. */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class SkillEvents {

    private SkillEvents() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            SkillManager.serverTick();
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            if (player.isRemoved()) {
                return;
            }
            try {
                SkillManager.playerTick(player);
            } catch (IllegalStateException e) {
                com.heavenhell.HeavenHellMod.LOGGER.error("Error en el tick de habilidades de {}", com.heavenhell.data.ModCapabilities.describe(player), e);
            }
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SkillManager.forget(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SkillManager.resetState(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SkillManager.clearAll();
        Marks.clear();
    }

    /** Devoraalmas: mata y guarda el alma; al morir pierde una parte. */
    @SubscribeEvent
    public static void onDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }
        ShadowArmy.onDeath(event.getEntity());
        if (event.getEntity() instanceof ServerPlayer dead) {
            PlayerSystemData d = ModCapabilities.get(dead);
            if (SkillManager.isActive(d) && d.getSystemClass() == SystemClass.SOUL_DEVOURER) {
                DarkSkills.onDeath(dead, d);
            }
        }
        if (event.getSource().getEntity() instanceof ServerPlayer killer && killer != event.getEntity()) {
            PlayerSystemData d = ModCapabilities.get(killer);
            if (SkillManager.isActive(d) && d.getSystemClass() == SystemClass.SOUL_DEVOURER) {
                DarkSkills.onKill(killer, d, event.getEntity());
            }
        }
    }

    /** Gracia de la Valquiria: no sufre daño por caídas. */
    @SubscribeEvent
    public static void onFall(net.minecraftforge.event.entity.living.LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            PlayerSystemData d = ModCapabilities.get(p);
            if (SkillManager.isActive(d) && d.getSystemClass() == SystemClass.VALKYRIE) {
                event.setDamageMultiplier(0.0F);
            }
        }
    }

    /** Pasivas: el aura del Caballero oscuro y el impulso sagrado del Caballero divino crecen con cada golpe. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        SpellHooks.onAnyHurt(event);
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player) {
            return;
        }
        PlayerSystemData data = ModCapabilities.get(player);
        if (!SkillManager.isActive(data)) {
            return;
        }
        PlayerSkillState state = SkillManager.state(player);
        long now = player.level().getGameTime();

        if (data.getSystemClass() == SystemClass.DARK_KNIGHT) {
            if (player.getMainHandItem().getItem() instanceof SwordItem) {
                int stacks = state.auraExpire >= now ? state.auraStacks : 0;
                state.auraStacks = Math.min(5, stacks + 1);
                state.auraExpire = now + 120L;
            }
            if (state.edgeUntil >= now) {
                Vec3 dir = player.getLookAngle();
                Vec3 origin = player.getEyePosition().add(0.0D, -0.4D, 0.0D).add(dir.scale(0.9D));
                float damage = (float) (1.5D + 0.5D * player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
                float roll = player.getRandom().nextFloat() * 60.0F - 30.0F;
                AuraSlashEntity.fire(player.level(), player, origin, dir, AuraSlashEntity.DARK, roll, 0.7F, damage, 20.0F, 1.5F);
            }
        } else if (data.getSystemClass() == SystemClass.SHADOW_MONARCH) {
            int w = ShadowArmy.weight(player);
            if (w > 0) {
                event.setAmount(event.getAmount() * (1.0F + 0.04F * w));
            }
        } else if (data.getSystemClass() == SystemClass.KNIGHT) {
            if (player.getMainHandItem().getItem() instanceof SwordItem) {
                // Disciplina: la espada en su mano pega más; el filo rúnico suma maná al acero.
                event.setAmount(event.getAmount() * 1.15F);
                if (state.runeUntil >= now) {
                    event.setAmount(event.getAmount() + 5.0F);
                    player.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANTED_HIT,
                            event.getEntity().getX(), event.getEntity().getY() + 1.0D, event.getEntity().getZ(),
                            14, 0.3D, 0.4D, 0.3D, 0.15D);
                }
            }
        } else if (data.getSystemClass() == SystemClass.DIVINE_KNIGHT) {
            int stacks = state.momentumExpire >= now ? state.momentum : 0;
            event.setAmount(event.getAmount() * (1.0F + 0.04F * stacks));
            state.momentum = Math.min(5, stacks + 1);
            state.momentumExpire = now + 60L;
        }
    }

    /** Contraataque radiante: si te golpean cuerpo a cuerpo durante la postura, anulás el daño y aparecés detrás del atacante. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof LivingEntity attacker) || source.getDirectEntity() != attacker) {
            return;
        }
        PlayerSkillState state = SkillManager.peek(player);
        if (state != null && state.parryUntil >= player.level().getGameTime()
                && ModCapabilities.get(player).getSystemClass() == SystemClass.KNIGHT) {
            state.parryUntil = 0L;
            event.setCanceled(true);
            SwordsmanSkills.riposte(player, attacker);
            return;
        }
        if (state == null || state.counterUntil < player.level().getGameTime()) {
            return;
        }
        if (ModCapabilities.get(player).getSystemClass() != SystemClass.DIVINE_KNIGHT) {
            return;
        }
        state.counterUntil = 0L;
        event.setCanceled(true);
        KnightSkills.counterStrike(player, attacker, state);
    }
}
