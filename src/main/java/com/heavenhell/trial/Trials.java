package com.heavenhell.trial;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.dungeon.DungeonManager;
import com.heavenhell.dungeon.DungeonSavedData;
import com.heavenhell.entity.RiftPortalEntity;
import com.heavenhell.entity.mob.AbaddonEntity;
import com.heavenhell.entity.mob.HeraldEntity;
import com.heavenhell.faction.Faction;
import com.heavenhell.item.SkillTomeItem;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.NotificationStyle;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.progression.Progression;
import com.heavenhell.quest.HiddenQuests;
import com.heavenhell.registry.ModEntities;
import com.heavenhell.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Los juicios: cuatro jefes en cadena. El nivel se frena en 10, 25, 50 y 80 hasta vencer al de turno, y cada victoria
 * abre la etapa siguiente del Sistema. Se entra por una puerta que abre el Sello del juicio; otros pueden cruzarla
 * para ayudar.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class Trials {

    public static final int[] LEVELS = {10, 25, 50, 80};

    private static final int FLOOR = 80;

    private static final class Fight {
        final int tier;
        final BlockPos origin;
        final Set<UUID> members = new HashSet<>();
        final boolean lightFoe;
        int wait = 120;
        int ending = -1;
        int phase = 0;
        int wave = 160;
        int warning = 0;
        UUID boss;
        ServerBossEvent bar;

        Fight(int tier, BlockPos origin, boolean lightFoe) {
            this.tier = tier;
            this.origin = origin;
            this.lightFoe = lightFoe;
        }
    }

    private static final Map<UUID, Fight> FIGHTS = new HashMap<>();

    /** A quién ya se le entregó el Sello en esta sesión, para no repetirlo con cada punto de experiencia. */
    private static final Set<UUID> OFFERED = new HashSet<>();

    private Trials() {
    }

    /** Hasta qué nivel puede subir antes del próximo juicio. */
    public static int cap(PlayerSystemData data) {
        return data.getTrial() < LEVELS.length ? LEVELS[data.getTrial()] : Integer.MAX_VALUE;
    }

    public static boolean pending(PlayerSystemData data) {
        return data.getTrial() < LEVELS.length && data.getLevel() >= LEVELS[data.getTrial()];
    }

    public static boolean isFighting(ServerPlayer player) {
        return FIGHTS.values().stream().anyMatch(f -> f.members.contains(player.getUUID()));
    }

    /** Entrega el Sello si hace falta y no lo lleva encima. */
    public static void offer(ServerPlayer player) {
        if (!pending(ModCapabilities.get(player)) || isFighting(player)
                || player.getInventory().contains(new ItemStack(ModItems.TRIAL_SEAL.get()))
                || !OFFERED.add(player.getUUID())) {
            return;
        }
        ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(ModItems.TRIAL_SEAL.get()));
        window(player, "notification.heavenhell.trial.title", "trial.heavenhell.offer");
    }

    /** Para el comando de pruebas: vuelve a permitir la entrega. */
    public static void forget(ServerPlayer player) {
        OFFERED.remove(player.getUUID());
    }

    /** Alguien cruzó la puerta del juicio de `owner`. */
    public static void enter(ServerPlayer player, UUID owner) {
        if (player.level().dimension() == DungeonManager.RIFT || isFighting(player)) {
            return;
        }
        ServerLevel rift = player.server.getLevel(DungeonManager.RIFT);
        if (rift == null) {
            return;
        }
        Fight fight = FIGHTS.get(owner);
        if (fight == null) {
            PlayerSystemData data = ModCapabilities.get(player);
            if (!player.getUUID().equals(owner) || !pending(data)) {
                return;
            }
            boolean lightFoe = data.getFaction() == Faction.DARKNESS
                    || data.getFaction() == Faction.AWAKENED && player.getRandom().nextBoolean();
            fight = new Fight(data.getTrial(),
                    new BlockPos(DungeonSavedData.get(player.server).takeSlot() * 512, FLOOR, -20000), lightFoe);
            HiddenQuests.buildArena(rift, fight.origin);
            FIGHTS.put(owner, fight);
        } else if (fight.ending >= 0) {
            return;
        }
        fight.members.add(player.getUUID());
        DungeonManager.saveReturn(player);
        player.stopRiding();
        Vec3 at = at(fight, fight.members.size() - 1.0D, -10.0D);
        player.teleportTo(rift, at.x, at.y, at.z, 0.0F, 0.0F);
        player.fallDistance = 0.0F;
        window(player, "trial.heavenhell.title." + (fight.tier + 1), "trial.heavenhell.rule");
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || FIGHTS.isEmpty()) {
            return;
        }
        ServerLevel rift = event.getServer().getLevel(DungeonManager.RIFT);
        FIGHTS.values().removeIf(fight -> {
            if (rift != null && run(event.getServer(), rift, fight)) {
                return false;
            }
            cleanup(rift, fight);
            return true;
        });
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        FIGHTS.clear();
        OFFERED.clear();
    }

    /** Devuelve false cuando el juicio terminó. */
    private static boolean run(MinecraftServer server, ServerLevel level, Fight fight) {
        List<ServerPlayer> players = new ArrayList<>();
        fight.members.removeIf(id -> {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null || p.level() != level) {
                if (fight.bar != null && p != null) {
                    fight.bar.removePlayer(p);
                }
                return true;
            }
            players.add(p);
            return false;
        });
        if (players.isEmpty()) {
            return false;
        }
        for (ServerPlayer p : players) {
            if (p.getY() < FLOOR - 6) {
                Vec3 back = at(fight, 0.0D, -10.0D);
                p.teleportTo(level, back.x, back.y, back.z, 0.0F, 0.0F);
                p.fallDistance = 0.0F;
            }
        }
        if (fight.ending >= 0) {
            if (fight.ending-- == 0) {
                players.forEach(DungeonManager::leave);
                return false;
            }
            return true;
        }
        if (fight.boss == null) {
            if (fight.wait % 25 == 0) {
                sound(level, fight, SoundEvents.WARDEN_HEARTBEAT, 2.0F, 0.7F);
            }
            if (--fight.wait <= 0) {
                spawnBoss(level, fight, players);
            }
            return true;
        }
        Entity found = level.getEntity(fight.boss);
        if (!(found instanceof LivingEntity boss) || !boss.isAlive()) {
            win(players, fight);
            return true;
        }
        float health = boss.getHealth() / boss.getMaxHealth();
        if (fight.bar != null) {
            fight.bar.setProgress(health);
            players.forEach(fight.bar::addPlayer);
        }
        if ((fight.phase == 0 && health < 0.66F) || (fight.phase == 1 && health < 0.33F)) {
            fight.phase++;
            sound(level, fight, SoundEvents.ENDER_DRAGON_GROWL, 1.0F, 0.7F);
            EntityType<? extends Mob> minion = fight.lightFoe ? ModEntities.BLIND_ARCHER.get() : ModEntities.RIFT_LARVA.get();
            int count = fight.lightFoe ? fight.phase : 2 + fight.phase * 2;
            for (int i = 0; i < count; i++) {
                double a = i * Math.PI * 2.0D / count;
                spawn(level, minion, at(fight, Math.sin(a) * 11.0D, Math.cos(a) * 11.0D), players.get(i % players.size()));
            }
        }
        // Los campeones no tienen ataque de área propio: golpean el piso y la onda se salta.
        if (fight.bar != null) {
            shockwave(level, fight, boss, players);
        }
        return true;
    }

    private static void shockwave(ServerLevel level, Fight fight, LivingEntity boss, List<ServerPlayer> players) {
        if (fight.warning > 0) {
            fight.warning--;
            double r = 7.0D * (1.0D - fight.warning / 30.0D);
            for (int i = 0; i < 40; i++) {
                double a = i * Math.PI / 20.0D;
                level.sendParticles(fight.lightFoe ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME,
                        boss.getX() + Math.cos(a) * r, FLOOR + 1.15D, boss.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
            if (fight.warning == 0) {
                sound(level, fight, SoundEvents.GENERIC_EXPLODE, 0.7F, 0.6F);
                for (ServerPlayer p : players) {
                    if (p.onGround() && p.distanceTo(boss) < 7.5F) {
                        p.hurt(level.damageSources().mobAttack(boss), 6.0F + fight.tier * 3.0F);
                        p.setDeltaMovement(p.position().subtract(boss.position()).normalize().scale(0.9D).add(0.0D, 0.5D, 0.0D));
                        p.hurtMarked = true;
                    }
                }
            }
        } else if (--fight.wave <= 0) {
            fight.wave = 180 - fight.phase * 40;
            fight.warning = 30;
            sound(level, fight, SoundEvents.WARDEN_SONIC_CHARGE, 1.0F, 1.3F);
        }
    }

    private static void spawnBoss(ServerLevel level, Fight fight, List<ServerPlayer> players) {
        Vec3 pos = at(fight, 0.0D, 5.0D);
        // Con compañía el jefe aguanta más.
        double party = 1.0D + 0.6D * (players.size() - 1);
        LivingEntity boss;
        if (fight.tier == 1) {
            boss = HeraldEntity.summon(level, pos.x, pos.y, pos.z, fight.lightFoe ? HeraldEntity.SIDE_LIGHT : HeraldEntity.SIDE_DARK);
            scale(boss, 320.0D * party, 1.0D);
        } else if (fight.tier == 3) {
            boss = AbaddonEntity.summon(level, pos.x, pos.y, pos.z);
            scale(boss, 650.0D * party, 1.5D);
        } else {
            boolean first = fight.tier == 0;
            EntityType<? extends Mob> type = fight.lightFoe
                    ? (first ? ModEntities.SERAPH_LANCER.get() : ModEntities.OFANIM.get())
                    : (first ? ModEntities.ABYSS_GLUTTON.get() : ModEntities.LICH.get());
            Mob mob = spawn(level, type, pos, players.get(0));
            if (mob == null) {
                fight.ending = 20;
                return;
            }
            scale(mob, (first ? 140.0D : 480.0D) * party, first ? 1.0D : 1.6D);
            Component name = Component.translatable("trial.heavenhell.boss." + (fight.tier + 1) + (fight.lightFoe ? ".light" : ".dark"));
            mob.setCustomName(name);
            fight.bar = new ServerBossEvent(name, fight.lightFoe ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.PURPLE,
                    BossEvent.BossBarOverlay.NOTCHED_6);
            boss = mob;
        }
        fight.boss = boss.getUUID();
        sound(level, fight, SoundEvents.WITHER_SPAWN, 0.7F, 0.7F);
    }

    private static void scale(LivingEntity boss, double health, double damage) {
        var max = boss.getAttribute(Attributes.MAX_HEALTH);
        if (max != null) {
            max.setBaseValue(health);
            boss.setHealth(boss.getMaxHealth());
        }
        var attack = boss.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.setBaseValue(attack.getBaseValue() * damage);
        }
    }

    private static Mob spawn(ServerLevel level, EntityType<? extends Mob> type, Vec3 pos, ServerPlayer target) {
        Mob mob = type.create(level);
        if (mob == null) {
            return null;
        }
        mob.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
        mob.setPersistenceRequired();
        mob.setTarget(target);
        level.addFreshEntity(mob);
        return mob;
    }

    private static void win(List<ServerPlayer> players, Fight fight) {
        fight.ending = 160;
        if (fight.bar != null) {
            fight.bar.removeAllPlayers();
        }
        for (ServerPlayer player : players) {
            PlayerSystemData data = ModCapabilities.get(player);
            boolean passed = data.getTrial() == fight.tier && pending(data);
            if (passed) {
                data.setTrial(fight.tier + 1);
                OFFERED.remove(player.getUUID());
                data.setStage(fight.tier + 2);
                data.setPoints(data.getPoints() + 5);
                player.getInventory().clearOrCountMatchingItems(s -> s.is(ModItems.TRIAL_SEAL.get()), -1,
                        player.inventoryMenu.getCraftSlots());
                ItemHandlerHelper.giveItemToPlayer(player, SkillTomeItem.rewardFor(data, player.getRandom()));
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(ModItems.ANCIENT_RELIC.get()));
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(
                        fight.tier >= 2 ? ModItems.GREATER_MANA_CRYSTAL.get() : ModItems.MANA_CRYSTAL.get()));
                window(player, "notification.heavenhell.stage.title", "stage.heavenhell." + data.getStage());
            } else {
                window(player, "notification.heavenhell.trial.title", "trial.heavenhell.helped");
            }
            Progression.addXp(player, 300 * (fight.tier + 1) * (fight.tier + 1));
            AwakeningManager.sync(player);
            player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 0.8F);
        }
    }

    private static void cleanup(ServerLevel level, Fight fight) {
        if (fight.bar != null) {
            fight.bar.removeAllPlayers();
        }
        if (level != null) {
            AABB area = new AABB(fight.origin).inflate(60.0D, 40.0D, 60.0D);
            level.getEntitiesOfClass(Mob.class, area).forEach(Mob::discard);
        }
    }

    private static Vec3 at(Fight fight, double x, double z) {
        return new Vec3(fight.origin.getX() + 0.5D + x, FLOOR + 1, fight.origin.getZ() + 0.5D + z);
    }

    private static void sound(ServerLevel level, Fight fight, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        level.playSound(null, fight.origin.above(), sound, SoundSource.HOSTILE, volume * 2.0F, pitch);
    }

    private static void window(ServerPlayer player, String title, String body) {
        ModNetwork.sendTo(player, new S2CNotificationPacket(NotificationStyle.SYSTEM, title, body));
    }
}
