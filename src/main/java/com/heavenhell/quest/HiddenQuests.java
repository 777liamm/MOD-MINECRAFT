package com.heavenhell.quest;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.dungeon.DungeonManager;
import com.heavenhell.dungeon.DungeonSavedData;
import com.heavenhell.faction.Faction;
import com.heavenhell.item.SkillTomeItem;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.NotificationStyle;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.progression.Progression;
import com.heavenhell.registry.ModEntities;
import com.heavenhell.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Misiones ocultas. Aparecen de la nada: el Sistema avisa, todo se oscurece y el jugador despierta en otro lugar,
 * con sus propias reglas. El templo callado (las estatuas miran) y la arena sin salida.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class HiddenQuests {

    public static final String[] KINDS = {"temple", "arena"};

    private static final int MIN_LEVEL = 5;
    private static final int COOLDOWN_DAYS = 3;
    private static final int OMEN_TICKS = 20 * 8;
    private static final int LIMIT_TICKS = 20 * 60 * 6;
    private static final int FLOOR = 80;
    private static final String NEXT_DAY = "heavenhell_hidden_next";

    private static final class Quest {
        final String kind;
        int omen = OMEN_TICKS;
        int time = 0;
        int stage = 0;
        int wait = 80;
        int ending = -1;
        BlockPos origin;
        final List<UUID> foes = new ArrayList<>();
        // templo
        boolean watching = false;
        boolean caught = false;
        int eyes = 100;
        Vec3 frozen = Vec3.ZERO;

        Quest(String kind) {
            this.kind = kind;
        }
    }

    private static final Map<UUID, Quest> ACTIVE = new HashMap<>();

    private HiddenQuests() {
    }

    public static boolean isActive(Player player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    /** Arranca el presagio; a los pocos segundos se lo lleva. */
    public static boolean start(ServerPlayer player, String kind) {
        if (isActive(player) || player.level().dimension() == DungeonManager.RIFT
                || ModCapabilities.get(player).getFaction() == Faction.NONE) {
            return false;
        }
        ACTIVE.put(player.getUUID(), new Quest(kind));
        window(player, "notification.heavenhell.hidden.title", "hidden.heavenhell.omen");
        return true;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        Quest quest = ACTIVE.get(player.getUUID());
        if (quest == null) {
            if (player.tickCount % 400 == 0) {
                roll(player);
            }
        } else if (quest.origin == null) {
            omen(player, quest);
        } else if (player.level().dimension() != DungeonManager.RIFT) {
            // Murió adentro (lo expulsa la mazmorra) o salió de otra forma.
            end(player, quest);
        } else {
            run(player, quest);
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        ACTIVE.clear();
    }

    private static int today(ServerPlayer player) {
        return (int) (player.server.overworld().getDayTime() / 24000L) + 1;
    }

    private static void roll(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (data.getFaction() == Faction.NONE || data.getLevel() < MIN_LEVEL || player.isCreative() || player.isSpectator()
                || player.level().dimension() != Level.OVERWORLD || DungeonManager.hasRun(player)) {
            return;
        }
        var saved = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!saved.contains(NEXT_DAY)) {
            saved.putInt(NEXT_DAY, today(player) + 1);
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, saved);
            return;
        }
        // Una vez que ya puede tocar, cae en promedio cada veinte minutos de juego.
        if (today(player) >= saved.getInt(NEXT_DAY) && player.getRandom().nextInt(60) == 0) {
            start(player, KINDS[player.getRandom().nextInt(KINDS.length)]);
        }
    }

    private static void omen(ServerPlayer player, Quest quest) {
        // Entró a una mazmorra durante el presagio: se cancela para no pisar su punto de regreso.
        if (player.level().dimension() == DungeonManager.RIFT || DungeonManager.hasRun(player)) {
            ACTIVE.remove(player.getUUID());
            return;
        }
        quest.omen--;
        if (quest.omen % 25 == 0) {
            sound(player, SoundEvents.WARDEN_HEARTBEAT, 2.0F, 0.8F + (OMEN_TICKS - quest.omen) / 320.0F);
        }
        if (quest.omen == 50) {
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 90, 0, false, false));
        }
        if (quest.omen > 0) {
            return;
        }
        ServerLevel rift = player.server.getLevel(DungeonManager.RIFT);
        if (rift == null) {
            ACTIVE.remove(player.getUUID());
            return;
        }
        quest.origin = new BlockPos(DungeonSavedData.get(player.server).takeSlot() * 512, FLOOR, 20000);
        if (quest.kind.equals("temple")) {
            buildTemple(rift, quest.origin);
        } else {
            buildArena(rift, quest.origin);
        }
        var persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putInt(NEXT_DAY, today(player) + COOLDOWN_DAYS);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        DungeonManager.saveReturn(player);
        player.stopRiding();
        Vec3 at = at(quest, 0.0D, quest.kind.equals("temple") ? 1.0D : -9.0D);
        player.teleportTo(rift, at.x, at.y, at.z, 0.0F, 0.0F);
        player.fallDistance = 0.0F;
        sound(player, SoundEvents.PORTAL_TRAVEL, 0.3F, 0.6F);
        window(player, "hidden.heavenhell." + quest.kind, "hidden.heavenhell." + quest.kind + ".rule");
    }

    private static Vec3 at(Quest quest, double x, double z) {
        return new Vec3(quest.origin.getX() + 0.5D + x, FLOOR + 1, quest.origin.getZ() + 0.5D + z);
    }

    private static void run(ServerPlayer player, Quest quest) {
        ServerLevel level = player.serverLevel();
        quest.time++;
        if (quest.ending >= 0) {
            if (quest.ending-- == 0) {
                DungeonManager.leave(player);
                end(player, quest);
            }
            return;
        }
        if (quest.time > LIMIT_TICKS && !player.isCreative()) {
            window(player, "notification.heavenhell.hidden.title", "hidden.heavenhell.failed");
            DungeonManager.leave(player);
            end(player, quest);
            return;
        }
        if (player.getY() < FLOOR - 6) {
            Vec3 back = at(quest, 0.0D, quest.kind.equals("temple") ? 1.0D : 0.0D);
            player.teleportTo(level, back.x, back.y, back.z, 0.0F, 0.0F);
            player.fallDistance = 0.0F;
        }
        if (quest.kind.equals("temple")) {
            temple(player, level, quest);
        } else {
            arena(player, level, quest);
        }
    }

    // ------------------------------------------------------------------ el templo callado

    private static void temple(ServerPlayer player, ServerLevel level, Quest quest) {
        if (quest.stage == 0) {
            eyes(player, level, quest);
            double dz = player.getZ() - at(quest, 0.0D, 44.0D).z;
            if (Math.abs(dz) < 3.0D && Math.abs(player.getX() - at(quest, 0.0D, 0.0D).x) < 3.0D) {
                setEyes(level, quest.origin, false);
                quest.stage = 1;
                spawnChampion(player, level, quest, at(quest, 0.0D, 41.0D));
                window(player, "hidden.heavenhell.temple", "hidden.heavenhell.guardian");
            }
        } else if (cleared(level, quest)) {
            win(player, quest);
        }
    }

    /** Las estatuas abren y cierran los ojos. Mientras miran, moverse se paga. */
    private static void eyes(ServerPlayer player, ServerLevel level, Quest quest) {
        quest.eyes--;
        if (quest.watching) {
            if (quest.frozen == Vec3.ZERO && quest.eyes <= 45) {
                quest.frozen = player.position();       // medio segundo de gracia para frenar
            }
            if (quest.frozen != Vec3.ZERO && !quest.caught && !player.isCreative()
                    && player.position().distanceToSqr(quest.frozen) > 0.04D) {
                quest.caught = true;
                player.hurt(player.damageSources().magic(), player.getMaxHealth() * 0.3F);
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
                Vec3 back = at(quest, player.getX() - at(quest, 0.0D, 0.0D).x, Math.max(1.0D, player.getZ() - quest.origin.getZ() - 8.0D));
                player.teleportTo(level, back.x, back.y, back.z, player.getYRot(), player.getXRot());
                sound(player, SoundEvents.WARDEN_SONIC_BOOM, 0.6F, 1.4F);
            }
        }
        if (quest.eyes == 12 && !quest.watching) {
            sound(player, SoundEvents.GRINDSTONE_USE, 1.0F, 0.5F);      // la piedra cruje antes de mirar
        }
        if (quest.eyes <= 0) {
            quest.watching = !quest.watching;
            quest.caught = false;
            quest.frozen = Vec3.ZERO;
            quest.eyes = quest.watching ? 55 : 40 + player.getRandom().nextInt(60);
            setEyes(level, quest.origin, quest.watching);
            if (quest.watching) {
                sound(player, SoundEvents.BEACON_POWER_SELECT, 1.0F, 0.5F);
            }
        }
    }

    private static void set(ServerLevel level, BlockPos origin, int x, int y, int z, Block block) {
        level.setBlock(origin.offset(x, y, z), block.defaultBlockState(), 2);
    }

    private static void setEyes(ServerLevel level, BlockPos origin, boolean lit) {
        for (int z = 8; z <= 40; z += 8) {
            for (int side : new int[]{-1, 1}) {
                for (int dz : new int[]{-1, 1}) {
                    set(level, origin, side * 6, 7, z + dz, lit ? Blocks.SHROOMLIGHT : Blocks.POLISHED_BLACKSTONE);
                }
            }
        }
    }

    private static void buildTemple(ServerLevel level, BlockPos o) {
        for (int x = -9; x <= 9; x++) {
            for (int z = -3; z <= 49; z++) {
                boolean wall = Math.abs(x) == 9 || z == -3 || z == 49;
                set(level, o, x, 0, z, Math.abs(x) <= 2 ? Blocks.DEEPSLATE_TILES : Blocks.DEEPSLATE_BRICKS);
                for (int y = 1; y <= 10; y++) {
                    set(level, o, x, y, z, wall ? (y == 4 && (x + z) % 6 == 0 ? Blocks.SEA_LANTERN : Blocks.DEEPSLATE_BRICKS) : Blocks.AIR);
                }
            }
        }
        for (int z = 8; z <= 40; z += 8) {
            for (int side : new int[]{-1, 1}) {
                int x = side * 7;
                for (int dz = -1; dz <= 1; dz++) {
                    set(level, o, x, 1, z + dz, Blocks.CHISELED_DEEPSLATE);
                    set(level, o, x, 4, z + dz, Blocks.POLISHED_ANDESITE);     // hombros
                    set(level, o, side * 6, 8, z + dz, Blocks.POLISHED_BLACKSTONE);
                }
                for (int y = 2; y <= 6; y++) {
                    set(level, o, x, y, z, Blocks.ANDESITE);
                }
                set(level, o, side * 6, 4, z - 1, Blocks.ANDESITE_WALL);        // brazos al frente
                set(level, o, side * 6, 4, z + 1, Blocks.ANDESITE_WALL);
                set(level, o, side * 6, 7, z, Blocks.POLISHED_BLACKSTONE);
                set(level, o, x, 9, z - 1, Blocks.POLISHED_BLACKSTONE_WALL);
                set(level, o, x, 9, z + 1, Blocks.POLISHED_BLACKSTONE_WALL);
            }
        }
        setEyes(level, o, false);
        for (int x = -2; x <= 2; x++) {
            set(level, o, x, 1, 46, Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        set(level, o, 0, 2, 46, Blocks.CRYING_OBSIDIAN);
        set(level, o, -2, 2, 46, Blocks.SOUL_LANTERN);
        set(level, o, 2, 2, 46, Blocks.SOUL_LANTERN);
    }

    // ------------------------------------------------------------------ la arena sin salida

    private static void arena(ServerPlayer player, ServerLevel level, Quest quest) {
        if (!cleared(level, quest)) {
            return;
        }
        if (quest.wait-- > 0) {
            return;
        }
        quest.wait = 60;
        if (quest.stage == 3) {
            win(player, quest);
            return;
        }
        quest.stage++;
        sound(player, SoundEvents.BELL_RESONATE, 1.5F, 0.6F);
        if (quest.stage == 3) {
            spawnChampion(player, level, quest, at(quest, 0.0D, 6.0D));
            return;
        }
        List<EntityType<? extends Mob>> pool = enemies(player);
        for (int i = 0; i < 1 + quest.stage * 2; i++) {
            double a = i * Math.PI * 2.0D / (1 + quest.stage * 2);
            spawn(player, level, quest, pool.get(i % pool.size()), at(quest, Math.sin(a) * 9.0D, Math.cos(a) * 9.0D));
        }
    }

    private static void buildArena(ServerLevel level, BlockPos o) {
        for (int x = -16; x <= 16; x++) {
            for (int z = -16; z <= 16; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 16.0D) {
                    continue;
                }
                set(level, o, x, 0, z, d < 3.0D ? Blocks.CHISELED_POLISHED_BLACKSTONE
                        : (int) d % 5 == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.BLACKSTONE);
                for (int y = 1; y <= 9; y++) {
                    set(level, o, x, y, z, d >= 14.5D ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.AIR);
                }
            }
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0D;
            set(level, o, (int) Math.round(Math.sin(a) * 14), 3, (int) Math.round(Math.cos(a) * 14), Blocks.SHROOMLIGHT);
        }
    }

    // ------------------------------------------------------------------ enemigos, final y avisos

    /** Siempre gente del bando contrario. */
    private static List<EntityType<? extends Mob>> enemies(ServerPlayer player) {
        if (ModCapabilities.get(player).getFaction() == Faction.DARKNESS) {
            return List.of(ModEntities.SERAPH_LANCER.get(), ModEntities.BLIND_ARCHER.get(), ModEntities.OFANIM.get());
        }
        return List.of(ModEntities.ABYSS_GLUTTON.get(), ModEntities.FROST_STALKER.get(), ModEntities.LICH.get());
    }

    private static Mob spawn(ServerPlayer player, ServerLevel level, Quest quest, EntityType<? extends Mob> type, Vec3 pos) {
        Mob mob = type.create(level);
        if (mob == null) {
            return null;
        }
        mob.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
        mob.setPersistenceRequired();
        mob.setTarget(player);
        level.addFreshEntity(mob);
        quest.foes.add(mob.getUUID());
        return mob;
    }

    private static void spawnChampion(ServerPlayer player, ServerLevel level, Quest quest, Vec3 pos) {
        Mob mob = spawn(player, level, quest, enemies(player).get(0), pos);
        if (mob == null) {
            return;
        }
        var health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(health.getBaseValue() * (2.5D + ModCapabilities.get(player).getLevel() / 25.0D));
            mob.setHealth(mob.getMaxHealth());
        }
        mob.setCustomName(Component.translatable("hidden.heavenhell.champion"));
        mob.setCustomNameVisible(true);
        sound(player, SoundEvents.WITHER_SPAWN, 0.5F, 0.8F);
    }

    private static boolean cleared(ServerLevel level, Quest quest) {
        quest.foes.removeIf(id -> {
            var e = level.getEntity(id);
            return e == null || !e.isAlive();
        });
        return quest.foes.isEmpty();
    }

    private static void win(ServerPlayer player, Quest quest) {
        PlayerSystemData data = ModCapabilities.get(player);
        data.setPoints(data.getPoints() + 3);
        data.addMissionDone();
        give(player, SkillTomeItem.rewardFor(data, player.getRandom()));
        give(player, new ItemStack(ModItems.ANCIENT_RELIC.get()));
        if (player.getRandom().nextBoolean()) {
            give(player, new ItemStack(ModItems.RIFT_SHARD.get()));
        }
        Progression.addXp(player, 500 + 25 * data.getLevel());
        AwakeningManager.sync(player);
        window(player, "notification.heavenhell.hidden.title", "hidden.heavenhell.done");
        sound(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 0.8F);
        quest.ending = 120;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        player.sendSystemMessage(Component.translatable("mission.heavenhell.reward_item", stack.getHoverName()));
        ItemHandlerHelper.giveItemToPlayer(player, stack);
    }

    /** Termina la misión y limpia lo que haya quedado vivo. */
    private static void end(ServerPlayer player, Quest quest) {
        ACTIVE.remove(player.getUUID());
        MinecraftServer server = player.server;
        ServerLevel rift = server.getLevel(DungeonManager.RIFT);
        if (rift != null && quest.origin != null) {
            AABB area = new AABB(quest.origin).inflate(60.0D, 30.0D, 60.0D);
            rift.getEntitiesOfClass(Mob.class, area).forEach(Mob::discard);
        }
    }

    private static void window(ServerPlayer player, String title, String body) {
        ModNetwork.sendTo(player, new S2CNotificationPacket(NotificationStyle.SYSTEM, title, body));
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.playNotifySound(sound, SoundSource.PLAYERS, volume, pitch);
    }
}
