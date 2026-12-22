package com.heavenhell.dungeon;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.RiftPortalEntity;
import com.heavenhell.entity.mob.AbyssLocustEntity;
import com.heavenhell.entity.mob.HeraldEntity;
import com.heavenhell.entity.mob.RiftLarvaEntity;
import com.heavenhell.entity.mob.RiftWatcherEntity;
import com.heavenhell.entity.mob.StoneCreeperEntity;
import com.heavenhell.faction.Faction;
import com.heavenhell.gear.GearFamily;
import com.heavenhell.gear.GearRank;
import com.heavenhell.gear.IGear;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.NotificationStyle;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.progression.Progression;
import com.heavenhell.registry.ModEntities;
import com.heavenhell.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Mazmorras de grieta. Cada una es una instancia en la dimensión {@code heavenhell:rift}:
 * dos oleadas, una sala de élites y el Heraldo del bando contrario. Las instancias viven en memoria;
 * si el servidor se reinicia, quien estaba dentro vuelve a su punto de entrada.
 */
public final class DungeonManager {

    public static final ResourceKey<Level> RIFT = ResourceKey.create(Registries.DIMENSION,
            new ResourceLocation(HeavenHellMod.MODID, "rift"));

    private static final String RETURN_TAG = "HHRiftReturn";
    private static final int SPACING = 512;

    private static final class Run {
        final int id;
        final BlockPos origin;
        final Faction faction;
        final List<UUID> members = new ArrayList<>();
        int stage;
        int wait;
        int empty;
        HeraldEntity boss;

        Run(int id, BlockPos origin, Faction faction) {
            this.id = id;
            this.origin = origin;
            this.faction = faction;
        }
    }

    private static final Map<Integer, Run> RUNS = new HashMap<>();

    private DungeonManager() {
    }

    public static void clear() {
        RUNS.clear();
    }

    // ------------------------------------------------------------------ entrar y salir

    /**
     * Entra a una instancia. Si {@code runId} no existe se crea una nueva.
     *
     * @return el id de la instancia, o -1 si no pudo entrar.
     */
    public static int enter(ServerPlayer player, int runId, Faction portalFaction) {
        MinecraftServer server = player.getServer();
        ServerLevel rift = server == null ? null : server.getLevel(RIFT);
        if (rift == null) {
            player.displayClientMessage(Component.translatable("dungeon.heavenhell.no_dimension"), true);
            return -1;
        }
        if (ModCapabilities.get(player).getFaction() != portalFaction) {
            player.displayClientMessage(Component.translatable("dungeon.heavenhell.wrong_faction"), true);
            return -1;
        }
        Run run = RUNS.get(runId);
        if (run == null) {
            int slot = DungeonSavedData.get(server).takeSlot();
            run = new Run(slot, new BlockPos(slot * SPACING, 0, 0), portalFaction);
            DungeonBuilder.build(rift, run.origin, portalFaction == Faction.LIGHT);
            RUNS.put(run.id, run);
        }
        if (!run.members.contains(player.getUUID())) {
            run.members.add(player.getUUID());
        }
        saveReturn(player);
        player.stopRiding();
        player.teleportTo(rift, run.origin.getX() + 0.5D, DungeonBuilder.FLOOR, run.origin.getZ() + 3.5D, 0.0F, 0.0F);
        player.fallDistance = 0.0F;
        rift.playSound(null, player.blockPosition(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.25F, 1.6F);
        notify(player, "dungeon.heavenhell.entered");
        return run.id;
    }

    private static void saveReturn(ServerPlayer player) {
        if (player.level().dimension() == RIFT) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("Dim", player.level().dimension().location().toString());
        tag.putDouble("X", player.getX());
        tag.putDouble("Y", player.getY());
        tag.putDouble("Z", player.getZ());
        tag.putFloat("Yaw", player.getYRot());
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put(RETURN_TAG, tag);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    /** Devuelve al jugador a donde estaba antes de cruzar (o al punto de aparición del mundo). */
    public static void leave(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null || player.level().dimension() != RIFT) {
            return;
        }
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        ServerLevel level = server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        Vec3 pos = new Vec3(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D);
        float yaw = 0.0F;
        if (persisted.contains(RETURN_TAG)) {
            CompoundTag tag = persisted.getCompound(RETURN_TAG);
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("Dim"));
            ServerLevel saved = id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
            if (saved != null) {
                level = saved;
                pos = new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
                yaw = tag.getFloat("Yaw");
            }
        }
        for (Run run : RUNS.values()) {
            run.members.remove(player.getUUID());
        }
        player.stopRiding();
        player.teleportTo(level, pos.x, pos.y, pos.z, yaw, 0.0F);
        player.fallDistance = 0.0F;
    }

    public static boolean hasRun(ServerPlayer player) {
        return RUNS.values().stream().anyMatch(r -> r.members.contains(player.getUUID()));
    }

    // ------------------------------------------------------------------ desarrollo de la instancia

    public static void tick(MinecraftServer server) {
        if (RUNS.isEmpty()) {
            return;
        }
        ServerLevel level = server.getLevel(RIFT);
        if (level == null) {
            return;
        }
        for (Run run : new ArrayList<>(RUNS.values())) {
            List<ServerPlayer> inside = new ArrayList<>();
            for (UUID id : run.members) {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                if (p != null && p.level() == level && p.isAlive()) {
                    inside.add(p);
                }
            }
            if (inside.isEmpty()) {
                if (++run.empty > 100) {
                    close(level, run);
                }
                continue;
            }
            run.empty = 0;
            for (ServerPlayer p : inside) {
                if (p.getY() < DungeonBuilder.FLOOR - 8) {
                    p.teleportTo(level, run.origin.getX() + 0.5D, DungeonBuilder.FLOOR, run.origin.getZ() + 3.5D, 0.0F, 0.0F);
                    p.fallDistance = 0.0F;
                }
            }
            if (run.wait > 0) {
                run.wait--;
                continue;
            }
            advance(level, run, inside);
        }
    }

    private static void advance(ServerLevel level, Run run, List<ServerPlayer> inside) {
        switch (run.stage) {
            case 0 -> {
                if (reached(run, inside, DungeonBuilder.FIRST)) {
                    spawn(level, run, inside, DungeonBuilder.FIRST, ModEntities.RIFT_LARVA.get(), 4, false);
                    spawn(level, run, inside, DungeonBuilder.FIRST, ModEntities.RIFT_WATCHER.get(), 1, false);
                    announce(inside, "dungeon.heavenhell.wave1");
                    next(run, 40);
                }
            }
            case 1 -> {
                if (cleared(level, run, DungeonBuilder.FIRST)) {
                    spawn(level, run, inside, DungeonBuilder.FIRST, ModEntities.RIFT_LARVA.get(), 3, false);
                    spawn(level, run, inside, DungeonBuilder.FIRST, ModEntities.RIFT_WATCHER.get(), 2, false);
                    spawn(level, run, inside, DungeonBuilder.FIRST, ModEntities.ABYSS_LOCUST.get(), 2, false);
                    announce(inside, "dungeon.heavenhell.wave2");
                    next(run, 40);
                }
            }
            case 2 -> {
                if (cleared(level, run, DungeonBuilder.FIRST)) {
                    open(level, run, inside, DungeonBuilder.FIRST_GATE_Z);
                    next(run, 10);
                }
            }
            case 3 -> {
                if (reached(run, inside, DungeonBuilder.SECOND)) {
                    spawn(level, run, inside, DungeonBuilder.SECOND, ModEntities.STONE_CREEPER.get(), 2, true);
                    spawn(level, run, inside, DungeonBuilder.SECOND, ModEntities.RIFT_WATCHER.get(), 2, true);
                    announce(inside, "dungeon.heavenhell.elite");
                    next(run, 40);
                }
            }
            case 4 -> {
                if (cleared(level, run, DungeonBuilder.SECOND)) {
                    open(level, run, inside, DungeonBuilder.SECOND_GATE_Z);
                    next(run, 10);
                }
            }
            case 5 -> {
                if (reached(run, inside, DungeonBuilder.ARENA)) {
                    spawnBoss(level, run, inside.size());
                    announce(inside, "dungeon.heavenhell.boss");
                    next(run, 20);
                }
            }
            case 6 -> tickBoss(level, run, inside);
            default -> {
            }
        }
    }

    private static void next(Run run, int wait) {
        run.stage++;
        run.wait = wait;
    }

    private static boolean reached(Run run, List<ServerPlayer> inside, DungeonBuilder.Room room) {
        return inside.stream().anyMatch(p -> p.getZ() > run.origin.getZ() + room.z0() + 3);
    }

    private static AABB box(Run run, DungeonBuilder.Room room) {
        return new AABB(run.origin.getX() - room.halfWidth(), DungeonBuilder.FLOOR - 1, run.origin.getZ() + room.z0(),
                run.origin.getX() + room.halfWidth() + 1, DungeonBuilder.FLOOR + room.height(), run.origin.getZ() + room.z1() + 1);
    }

    private static boolean isRiftMob(Mob m) {
        return m instanceof RiftLarvaEntity || m instanceof RiftWatcherEntity
                || m instanceof StoneCreeperEntity || m instanceof AbyssLocustEntity;
    }

    private static boolean cleared(ServerLevel level, Run run, DungeonBuilder.Room room) {
        // Se mira toda la sala y sus pasillos: un enemigo que se escapó al pasillo sigue contando.
        AABB area = box(run, room).inflate(1.0D, 1.0D, 7.0D);
        return level.getEntitiesOfClass(Mob.class, area, m -> m.isAlive() && isRiftMob(m)).isEmpty();
    }

    private static <T extends Mob> void spawn(ServerLevel level, Run run, List<ServerPlayer> inside, DungeonBuilder.Room room,
                                              EntityType<T> type, int count, boolean elite) {
        int total = count + (inside.size() - 1) * Math.max(1, count / 2);
        for (int i = 0; i < total; i++) {
            T mob = type.create(level);
            if (mob == null) {
                return;
            }
            double x = run.origin.getX() + 0.5D + (level.random.nextDouble() * 2.0D - 1.0D) * (room.halfWidth() - 3);
            double z = run.origin.getZ() + room.z0() + (room.z1() - room.z0()) * (0.5D + level.random.nextDouble() * 0.35D);
            double y = DungeonBuilder.FLOOR + (mob instanceof RiftWatcherEntity || mob instanceof AbyssLocustEntity ? 3.0D : 0.0D);
            mob.moveTo(x, y, z, 180.0F, 0.0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
            mob.setPersistenceRequired();
            if (elite) {
                scale(mob, Attributes.MAX_HEALTH, 2.5D);
                scale(mob, Attributes.ATTACK_DAMAGE, 1.4D);
                mob.setHealth(mob.getMaxHealth());
                mob.setCustomName(Component.translatable("dungeon.heavenhell.elite_name", type.getDescription()));
                mob.setCustomNameVisible(true);
            }
            mob.setTarget(inside.get(level.random.nextInt(inside.size())));
            level.addFreshEntity(mob);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y + 0.6D, z, 30, 0.3D, 0.6D, 0.3D, 0.05D);
        }
        level.playSound(null, run.origin.offset(0, DungeonBuilder.FLOOR, (room.z0() + room.z1()) / 2),
                SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 2.0F, 0.6F);
    }

    private static void scale(Mob mob, net.minecraft.world.entity.ai.attributes.Attribute attribute, double factor) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(instance.getBaseValue() * factor);
        }
    }

    private static void spawnBoss(ServerLevel level, Run run, int players) {
        int side = run.faction == Faction.LIGHT ? HeraldEntity.SIDE_DARK : HeraldEntity.SIDE_LIGHT;
        Vec3 c = arenaCenter(run);
        run.boss = HeraldEntity.summon(level, c.x, c.y, c.z + 6.0D, side);
        if (players > 1) {
            scale(run.boss, Attributes.MAX_HEALTH, 1.0D + 0.6D * (players - 1));
            run.boss.setHealth(run.boss.getMaxHealth());
        }
    }

    private static Vec3 arenaCenter(Run run) {
        DungeonBuilder.Room a = DungeonBuilder.ARENA;
        return new Vec3(run.origin.getX() + 0.5D, DungeonBuilder.FLOOR, run.origin.getZ() + (a.z0() + a.z1()) / 2 + 0.5D);
    }

    private static void tickBoss(ServerLevel level, Run run, List<ServerPlayer> inside) {
        HeraldEntity boss = run.boss;
        if (boss != null && boss.isDeadOrDying()) {
            win(level, run, inside);
            next(run, 0);
            return;
        }
        if (boss == null || boss.isRemoved()) {
            spawnBoss(level, run, inside.size());
            run.wait = 20;
            return;
        }
        // El Heraldo se mueve a saltos: nunca puede quedar fuera de su cámara.
        if (!box(run, DungeonBuilder.ARENA).contains(boss.position())) {
            Vec3 c = arenaCenter(run);
            boss.teleportTo(c.x, c.y, c.z);
        }
    }

    private static void win(ServerLevel level, Run run, List<ServerPlayer> inside) {
        for (ServerPlayer player : inside) {
            PlayerSystemData data = ModCapabilities.get(player);
            GearFamily family = weapon(data);
            if (family != null) {
                GearRank rank = GearRank.values()[0];
                for (GearRank r : GearRank.values()) {
                    if (data.getLevel() >= r.requiredLevel()) {
                        rank = r;
                    }
                }
                give(player, IGear.stack(ModItems.GEAR.get(family).get(), rank));
            }
            give(player, new ItemStack(ModItems.ABYSS_FEATHER.get(), 2 + level.random.nextInt(2)));
            Progression.addXp(player, 400 + 20 * data.getLevel());
            notify(player, "dungeon.heavenhell.cleared");
            player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        RiftPortalEntity exit = new RiftPortalEntity(ModEntities.RIFT_PORTAL.get(), level);
        Vec3 c = arenaCenter(run);
        exit.moveTo(c.x, c.y, c.z, 0.0F, 0.0F);
        exit.configure(run.faction, true, run.id);
        level.addFreshEntity(exit);
    }

    private static GearFamily weapon(PlayerSystemData data) {
        for (GearFamily family : GearFamily.values()) {
            if (family.isHeld() && !family.classes().isEmpty() && family.fitsClass(data.getSystemClass())) {
                return family;
            }
        }
        return null;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        player.sendSystemMessage(Component.translatable("mission.heavenhell.reward_item", stack.getHoverName()));
        ItemHandlerHelper.giveItemToPlayer(player, stack);
    }

    private static void open(ServerLevel level, Run run, List<ServerPlayer> inside, int z) {
        DungeonBuilder.openGate(level, run.origin, z);
        level.playSound(null, run.origin.offset(0, DungeonBuilder.FLOOR + 2, z), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 3.0F, 0.5F);
        announce(inside, "dungeon.heavenhell.gate");
    }

    private static void close(ServerLevel level, Run run) {
        AABB all = box(run, DungeonBuilder.ARENA).minmax(box(run, DungeonBuilder.HALL)).inflate(4.0D);
        for (Entity e : level.getEntitiesOfClass(Entity.class, all, e -> !(e instanceof Player))) {
            e.discard();
        }
        RUNS.remove(run.id);
    }

    private static void announce(List<ServerPlayer> players, String bodyKey) {
        players.forEach(p -> notify(p, bodyKey));
    }

    private static void notify(ServerPlayer player, String bodyKey) {
        ModNetwork.sendTo(player, new S2CNotificationPacket(NotificationStyle.SYSTEM, "dungeon.heavenhell.title", bodyKey));
    }
}
