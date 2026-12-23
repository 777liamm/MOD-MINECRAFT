package com.heavenhell.dungeon;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.RiftPortalEntity;
import com.heavenhell.entity.mob.HeraldEntity;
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
import com.heavenhell.entity.SpellFormEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

    /** Un grupo de enemigos de una sala: la sala está limpia cuando no queda ninguno vivo. */
    private static final class Pack {
        final List<Mob> mobs = new ArrayList<>();

        boolean dead() {
            return mobs.stream().noneMatch(Mob::isAlive);
        }
    }

    /** Un ala: se llena al acercarse y su sello se toca cuando no queda ningún guardián. */
    private static final class Wing {
        Pack pack;
        boolean announced;
        boolean sealed = true;
    }

    private static final class Run {
        final int id;
        final BlockPos origin;
        final Faction faction;
        final boolean mirror;
        final List<UUID> members = new ArrayList<>();
        DungeonLayout.Pos checkpoint = DungeonLayout.START;
        final Wing west = new Wing();
        final Wing east = new Wing();
        Pack bridge;
        Pack hub = new Pack();
        int wave;
        boolean sidesOpen;
        boolean northOpen;
        boolean won;
        int time;
        int wait;
        int empty;
        int level = 1;
        HeraldEntity boss;

        Run(int id, BlockPos origin, Faction faction, boolean mirror) {
            this.id = id;
            this.origin = origin;
            this.faction = faction;
            this.mirror = mirror;
        }

        Vec3 at(DungeonLayout.Pos p) {
            return new Vec3(origin.getX() + (mirror ? -p.x() : p.x()) + 0.5D, DungeonBuilder.FLOOR + p.y(), origin.getZ() + p.z() + 0.5D);
        }

        boolean darkTheme() {
            return faction == Faction.LIGHT;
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
            run = new Run(slot, new BlockPos(slot * SPACING, 0, 0), portalFaction, rift.random.nextBoolean());
            run.level = Math.max(1, ModCapabilities.get(player).getLevel());
            DungeonBuilder.build(rift, run.origin, run.darkTheme(), run.mirror);
            RUNS.put(run.id, run);
        }
        if (!run.members.contains(player.getUUID())) {
            run.members.add(player.getUUID());
        }
        saveReturn(player);
        player.stopRiding();
        Vec3 start = run.at(run.checkpoint);
        player.teleportTo(rift, start.x, start.y, start.z, 0.0F, 0.0F);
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
            run.time++;
            for (ServerPlayer p : inside) {
                // Lo más bajo que se camina está a -6: cualquier cosa por debajo es haber caído al abismo.
                if (p.getY() < DungeonBuilder.FLOOR - 7.5D) {
                    fall(level, run, p);
                }
            }
            tickTraps(level, run, inside);
            if (run.wait > 0) {
                run.wait--;
                continue;
            }
            advance(level, run, inside);
        }
    }

    /** Caer al abismo cuesta vida y devuelve al último punto alcanzado. */
    private static void fall(ServerLevel level, Run run, ServerPlayer p) {
        Vec3 back = run.at(run.checkpoint);
        p.teleportTo(level, back.x, back.y, back.z, 0.0F, 0.0F);
        p.fallDistance = 0.0F;
        if (!p.isCreative()) {
            p.hurt(p.damageSources().magic(), p.getMaxHealth() * 0.25F);
        }
    }

    private static boolean near(Run run, List<ServerPlayer> inside, DungeonLayout.Pos pos, double radius) {
        Vec3 c = run.at(pos);
        return inside.stream().anyMatch(p -> {
            double dx = p.getX() - c.x;
            double dz = p.getZ() - c.z;
            return dx * dx + dz * dz <= radius * radius;
        });
    }

    private static void advance(ServerLevel level, Run run, List<ServerPlayer> inside) {
        // Emboscada en el puente.
        if (run.bridge == null && near(run, inside, new DungeonLayout.Pos(0, -6, 43), 9.0D)) {
            run.bridge = new Pack();
            add(level, run, inside, run.bridge, ModEntities.ABYSS_LOCUST.get(), new DungeonLayout.Pos(-9, -3, 45), 2, 3, false);
            add(level, run, inside, run.bridge, ModEntities.ABYSS_LOCUST.get(), new DungeonLayout.Pos(9, -3, 43), 2, 3, false);
            announce(inside, "dungeon.heavenhell.bridge");
        }
        if (run.checkpoint == DungeonLayout.START && near(run, inside, DungeonLayout.AFTER_BRIDGE, 4.0D)) {
            run.checkpoint = DungeonLayout.AFTER_BRIDGE;
        }

        tickHub(level, run, inside);
        if (run.sidesOpen) {
            tickWing(level, run, inside, run.west, DungeonLayout.WEST_ROOM, DungeonLayout.WEST_SEAL, "dungeon.heavenhell.crypt", true);
            tickWing(level, run, inside, run.east, DungeonLayout.EAST_ROOM, DungeonLayout.EAST_SEAL, "dungeon.heavenhell.chapel", false);
        }
        if (!run.northOpen && !run.west.sealed && !run.east.sealed) {
            run.northOpen = true;
            run.checkpoint = DungeonLayout.HUB;
            open(level, run, inside, DungeonBuilder.Gate.NORTH, "dungeon.heavenhell.north");
        }
        if (run.northOpen && !run.won) {
            if (run.boss == null) {
                // La pelea empieza recién cuando alguien entra en la cámara.
                if (near(run, inside, DungeonLayout.ARENA, DungeonLayout.ARENA_RADIUS - 4)) {
                    spawnBoss(level, run, inside.size());
                    run.checkpoint = new DungeonLayout.Pos(0, 0, 116);
                    announce(inside, "dungeon.heavenhell.boss");
                }
            } else {
                tickBoss(level, run, inside);
            }
        }
    }

    private static EntityType<? extends Mob> blade(Run run) {
        return run.darkTheme() ? ModEntities.DARK_ELF_BLADE.get() : ModEntities.HIGH_ELF_BLADE.get();
    }

    private static EntityType<? extends Mob> caster(Run run) {
        return run.darkTheme() ? ModEntities.DARK_ELF_SORCERESS.get() : ModEntities.HIGH_ELF_ARCHER.get();
    }

    private static EntityType<? extends Mob> guardian(Run run) {
        return run.darkTheme() ? ModEntities.LICH.get() : ModEntities.OFANIM.get();
    }

    private static void tickHub(ServerLevel level, Run run, List<ServerPlayer> inside) {
        if (run.sidesOpen) {
            return;
        }
        if (run.wave == 0 && !near(run, inside, DungeonLayout.HUB, 11.0D)) {
            return;
        }
        if (run.wave > 0 && !run.hub.dead()) {
            return;
        }
        run.checkpoint = DungeonLayout.AFTER_BRIDGE;
        run.hub = new Pack();
        switch (run.wave) {
            case 0 -> {
                add(level, run, inside, run.hub, blade(run), new DungeonLayout.Pos(-7, -6, 84), 1, 2, false);
                add(level, run, inside, run.hub, blade(run), new DungeonLayout.Pos(7, -6, 84), 1, 2, false);
                add(level, run, inside, run.hub, ModEntities.RIFT_LARVA.get(), new DungeonLayout.Pos(0, -6, 90), 2, 3, false);
            }
            case 1 -> {
                add(level, run, inside, run.hub, blade(run), new DungeonLayout.Pos(0, -6, 76), 1, 2, false);
                add(level, run, inside, run.hub, caster(run), new DungeonLayout.Pos(-8, -6, 90), 1, 1, false);
                add(level, run, inside, run.hub, caster(run), new DungeonLayout.Pos(8, -6, 90), 1, 1, false);
            }
            case 2 -> {
                add(level, run, inside, run.hub, guardian(run), new DungeonLayout.Pos(0, -4, 88), 1, 1, false);
                add(level, run, inside, run.hub, blade(run), new DungeonLayout.Pos(0, -6, 76), 1, 2, false);
            }
            default -> {
                run.sidesOpen = true;
                DungeonBuilder.openGate(level, run.origin, run.mirror, DungeonBuilder.Gate.WEST);
                open(level, run, inside, DungeonBuilder.Gate.EAST, "dungeon.heavenhell.sides");
                return;
            }
        }
        run.wave++;
        announce(inside, "dungeon.heavenhell.wave" + run.wave);
        run.wait = 30;
    }

    private static void tickWing(ServerLevel level, Run run, List<ServerPlayer> inside, Wing wing, DungeonLayout.Pos room,
                                 DungeonLayout.Pos seal, String enterKey, boolean crypt) {
        if (!wing.sealed) {
            return;
        }
        if (wing.pack == null) {
            if (!near(run, inside, room, 9.0D)) {
                return;
            }
            wing.pack = new Pack();
            int x = room.x();
            int z = room.z();
            if (crypt) {
                add(level, run, inside, wing.pack, blade(run), new DungeonLayout.Pos(x - 3, -6, z), 1, 2, true);
                add(level, run, inside, wing.pack, ModEntities.RIFT_LARVA.get(), new DungeonLayout.Pos(x, -6, z - 6), 2, 2, false);
                add(level, run, inside, wing.pack, ModEntities.RIFT_LARVA.get(), new DungeonLayout.Pos(x, -6, z + 6), 2, 2, false);
            } else {
                add(level, run, inside, wing.pack, caster(run), new DungeonLayout.Pos(x - 2, -6, z + 2), 1, 2, true);
                add(level, run, inside, wing.pack, blade(run), new DungeonLayout.Pos(x + 3, -6, z), 1, 1, false);
                add(level, run, inside, wing.pack, ModEntities.ABYSS_LOCUST.get(), new DungeonLayout.Pos(x, -3, z), 2, 3, false);
            }
            announce(inside, enterKey);
            run.wait = 20;
            return;
        }
        if (!wing.pack.dead()) {
            return;
        }
        if (!wing.announced) {
            wing.announced = true;
            announce(inside, "dungeon.heavenhell.seal_ready");
        }
        Vec3 c = run.at(seal);
        if (run.time % 4 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 1.6D, c.z, 3, 0.2D, 0.5D, 0.2D, 0.02D);
        }
        if (near(run, inside, seal, 2.4D)) {
            wing.sealed = false;
            DungeonBuilder.lightSeal(level, run.origin, run.darkTheme(), run.mirror, seal);
            level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 1.0D, c.z, 80, 0.3D, 2.0D, 0.3D, 0.15D);
            level.playSound(null, BlockPos.containing(c), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.7F);
            announce(inside, "dungeon.heavenhell.seal_lit");
        }
    }

    /** Trampas rúnicas: avisan un segundo (chispas en el suelo) y después estallan hacia arriba. */
    private static void tickTraps(ServerLevel level, Run run, List<ServerPlayer> inside) {
        int school = run.darkTheme() ? 0 : 2;
        for (DungeonLayout.Trap trap : DungeonLayout.traps()) {
            Vec3 c = run.at(new DungeonLayout.Pos(trap.x(), trap.y(), trap.z()));
            if (inside.stream().noneMatch(p -> p.distanceToSqr(c) < 24.0D * 24.0D)) {
                continue;
            }
            int phase = (run.time + trap.offset()) % 70;
            if (phase == 0) {
                SpellFormEntity.circle(level, school, c.add(0.0D, 0.05D, 0.0D), 1.5F, 22);
            } else if (phase == 20) {
                SpellFormEntity.flame(level, school, c, 1.2F, 3.0F, 14);
                for (ServerPlayer p : inside) {
                    double dx = p.getX() - c.x;
                    double dz = p.getZ() - c.z;
                    if (!p.isCreative() && dx * dx + dz * dz <= 2.4D && p.getY() > c.y - 1.0D && p.getY() < c.y + 2.5D) {
                        p.hurt(p.damageSources().magic(), Math.max(5.0F, p.getMaxHealth() * 0.2F));
                    }
                }
            }
        }
    }

    private static <T extends Mob> void add(ServerLevel level, Run run, List<ServerPlayer> inside, Pack pack,
                                            EntityType<T> type, DungeonLayout.Pos where, int count, int coopCount, boolean elite) {
        int total = inside.size() > 1 ? coopCount : count;
        Vec3 c = run.at(where);
        for (int i = 0; i < total; i++) {
            T mob = type.create(level);
            if (mob == null) {
                return;
            }
            double x = c.x + (level.random.nextDouble() - 0.5D) * 2.5D;
            double z = c.z + (level.random.nextDouble() - 0.5D) * 2.5D;
            mob.moveTo(x, c.y, z, 180.0F, 0.0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
            mob.setPersistenceRequired();
            // Crecen con el nivel de quien abrió la grieta.
            scale(mob, Attributes.MAX_HEALTH, (mob instanceof com.heavenhell.entity.mob.geo.RiftCreature ? (elite ? 2.0D : 1.0D) : (elite ? 4.0D : 1.8D)) + run.level / 30.0D);
            scale(mob, Attributes.ATTACK_DAMAGE, (elite ? 1.7D : 1.25D) + run.level / 90.0D);
            mob.setHealth(mob.getMaxHealth());
            if (elite) {
                mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0, false, false));
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, MobEffectInstance.INFINITE_DURATION, 0, false, false));
                mob.setCustomName(Component.translatable("dungeon.heavenhell.elite_name", type.getDescription()));
                mob.setCustomNameVisible(true);
            }
            mob.setTarget(inside.get(level.random.nextInt(inside.size())));
            level.addFreshEntity(mob);
            pack.mobs.add(mob);
            SpellFormEntity.rings(level, run.darkTheme() ? 0 : 2, new Vec3(x, c.y, z), 0.9F, 2.0F, 16);
        }
        level.playSound(null, BlockPos.containing(c), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.5F, 0.6F);
    }

    private static void scale(Mob mob, net.minecraft.world.entity.ai.attributes.Attribute attribute, double factor) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(instance.getBaseValue() * factor);
        }
    }

    private static void spawnBoss(ServerLevel level, Run run, int players) {
        int side = run.faction == Faction.LIGHT ? HeraldEntity.SIDE_DARK : HeraldEntity.SIDE_LIGHT;
        Vec3 c = run.at(DungeonLayout.ARENA);
        run.boss = HeraldEntity.summon(level, c.x, c.y, c.z + 6.0D, side);
        scale(run.boss, Attributes.MAX_HEALTH, 1.0D + run.level / 50.0D + 0.6D * (players - 1));
        run.boss.setHealth(run.boss.getMaxHealth());
    }

    private static void tickBoss(ServerLevel level, Run run, List<ServerPlayer> inside) {
        HeraldEntity boss = run.boss;
        if (boss.isDeadOrDying()) {
            run.won = true;
            win(level, run, inside);
            return;
        }
        if (boss.isRemoved()) {
            run.boss = null;
            return;
        }
        // El Heraldo se mueve a saltos: nunca puede quedar fuera de su cámara.
        Vec3 c = run.at(DungeonLayout.ARENA);
        double dx = boss.getX() - c.x;
        double dz = boss.getZ() - c.z;
        double limit = DungeonLayout.ARENA_RADIUS - 2.0D;
        if (dx * dx + dz * dz > limit * limit || boss.getY() < c.y - 2.0D || boss.getY() > c.y + 14.0D) {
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
        Vec3 c = run.at(DungeonLayout.ARENA);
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

    private static void open(ServerLevel level, Run run, List<ServerPlayer> inside, DungeonBuilder.Gate gate, String key) {
        DungeonBuilder.openGate(level, run.origin, run.mirror, gate);
        level.playSound(null, BlockPos.containing(run.at(DungeonLayout.HUB)), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 3.0F, 0.5F);
        announce(inside, key);
    }

    private static void close(ServerLevel level, Run run) {
        AABB all = new AABB(run.origin.getX() - 70, 0, run.origin.getZ() - 20, run.origin.getX() + 70, 140, run.origin.getZ() + 170);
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
