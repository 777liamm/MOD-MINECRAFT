package com.heavenhell.test;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.dungeon.DungeonBuilder;
import com.heavenhell.dungeon.DungeonManager;
import com.heavenhell.entity.mob.AbaddonEntity;
import com.heavenhell.entity.mob.HeraldEntity;
import com.heavenhell.gear.GearRank;
import com.heavenhell.gear.ManaCrystals;
import com.heavenhell.faction.Faction;
import com.heavenhell.quest.HiddenQuests;
import com.heavenhell.registry.ModEntities;
import com.heavenhell.skill.Skill;
import com.heavenhell.skill.SkillManager;
import com.heavenhell.skill.Skills;
import com.heavenhell.world.RuinFeature;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;
import com.heavenhell.entity.mob.VisitorEntity;
import com.heavenhell.network.packet.C2STradePacket;
import com.heavenhell.settlement.SettlementBuilder;
import com.heavenhell.settlement.SettlementType;
import com.heavenhell.shop.Shop;

import net.minecraft.world.phys.AABB;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Prueba automática de la compilación: con la variable HH_SMOKE, el servidor crea cada criatura, genera las ruinas,
 * usa todas las habilidades con un jugador de mentira, anota lo que falle y se apaga. En una partida normal no hace nada.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class SmokeTest {

    private static final boolean ENABLED = System.getenv("HH_SMOKE") != null;
    private static final int Y = 200;

    private static final List<String> FAILURES = new ArrayList<>();
    private static final List<Entity> SPAWNED = new ArrayList<>();
    private static List<Skill> skills;
    private static int tick;
    private static int next;

    private SmokeTest() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        ServerLevel level = server.overworld();
        BlockPos base = new BlockPos(level.getSharedSpawnPos().getX(), Y, level.getSharedSpawnPos().getZ());
        tick++;
        if (tick == 20) {
            attempt("plataforma", () -> platform(level, base));
            attempt("recetas", () -> {
                long n = server.getRecipeManager().getRecipeIds().filter(id -> id.getNamespace().equals(HeavenHellMod.MODID)).count();
                if (n < 10) {
                    throw new IllegalStateException("solo cargaron " + n + " recetas");
                }
            });
            attempt("botines", () -> {
                for (String kind : RuinFeature.KINDS) {
                    var id = new ResourceLocation(HeavenHellMod.MODID, "chests/ruin_" + kind);
                    if (server.getLootData().getLootTable(id) == LootTable.EMPTY) {
                        throw new IllegalStateException("no cargo " + id);
                    }
                }
            });
            attempt("cristal de mana", () -> {
                ItemStack sword = new ItemStack(Items.IRON_SWORD);
                sword.getOrCreateTag().putInt("HHCrystal", GearRank.C.ordinal());
                double total = 1.0D + sword.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)
                        .stream().mapToDouble(m -> m.getAmount()).sum();
                if (Math.abs(total - ManaCrystals.swordDamage(GearRank.C)) > 0.01D) {
                    throw new IllegalStateException("la espada con cristal pega " + total);
                }
            });
            for (RegistryObject<EntityType<?>> type : ModEntities.ENTITIES.getEntries()) {
                attempt("criatura " + type.getId(), () -> {
                    Entity e = type.get().create(level);
                    if (e != null) {
                        e.moveTo(base.getX() + 0.5D, Y + 1, base.getZ() + 0.5D, 0.0F, 0.0F);
                        level.addFreshEntity(e);
                        SPAWNED.add(e);
                        if (e instanceof Mob mob) {
                            mob.setTarget(dummy(level, base));
                        }
                    }
                });
            }
        }
        // Jefes: cada uno pelea un rato contra un muñeco.
        if (tick == 320) {
            clear(level, base);
            attempt("heraldo de la aurora", () -> fight(level, base,
                    HeraldEntity.summon(level, base.getX(), Y + 1, base.getZ(), HeraldEntity.SIDE_LIGHT)));
            attempt("heraldo del ocaso", () -> fight(level, base,
                    HeraldEntity.summon(level, base.getX() + 3, Y + 1, base.getZ(), HeraldEntity.SIDE_DARK)));
            attempt("abadon", () -> fight(level, base, AbaddonEntity.summon(level, base.getX(), Y + 1, base.getZ() + 3)));
        }
        if (tick == 800) {
            clear(level, base);
            ServerLevel rift = server.getLevel(DungeonManager.RIFT);
            for (int n = 0; n < 4; n++) {
                boolean dark = n % 2 == 0;
                boolean mirror = n >= 2;
                BlockPos at = new BlockPos(4000 + n * 512, DungeonBuilder.FLOOR, 4000);
                attempt("mazmorra " + n, () -> DungeonBuilder.build(rift, at, dark, mirror));
            }
            int i = 0;
            for (String kind : RuinFeature.KINDS) {
                BlockPos at = base.offset(40 + 20 * i++, 0, 0);
                attempt("ruina " + kind, () -> RuinFeature.build(level, at, level.random, kind));
            }
            attempt("arena", () -> HiddenQuests.buildArena(level, base.offset(0, 0, 60)));
            int k = 0;
            for (SettlementType type : SettlementType.values()) {
                BlockPos at = new BlockPos(base.getX() + 600 + 120 * k++, 0, base.getZ() + 600);
                attempt("pueblo " + type.template, () -> settlement(level, type, at));
            }
            skills = new ArrayList<>();
            for (SystemClass cls : SystemClass.values()) {
                skills.addAll(Skills.forClass(cls));
            }
        }
        if (skills != null && tick % 10 == 0) {
            clear(level, base);
            if (next < skills.size()) {
                Skill skill = skills.get(next++);
                attempt("habilidad " + skill.getId(), () -> cast(level, base, skill));
            } else if (next++ == skills.size() + 60) {      // margen para lo que queda volando
                finish(server);
            }
        }
    }

    private static void settlement(ServerLevel level, SettlementType type, BlockPos at) {
        var template = SettlementBuilder.template(level, type).orElseThrow();
        int y = SettlementBuilder.groundLevel(level, at.getX(), at.getZ(), template.getSize());
        BlockPos center = new BlockPos(at.getX(), y, at.getZ());
        if (!SettlementBuilder.build(level, type, center)) {
            throw new IllegalStateException("no se construyo");
        }
        BlockPos origin = center.offset(type.x0, 0, type.z0);
        AABB area = new AABB(origin, origin.offset(template.getSize())).inflate(2.0D);
        var residents = level.getEntitiesOfClass(VisitorEntity.class, area);
        if (residents.size() != (type.capital ? 3 : 0)) {
            throw new IllegalStateException("habitantes: " + residents.size());
        }
        for (VisitorEntity resident : residents) {
            trade(level, resident);
        }
        residents.forEach(Entity::discard);
    }

    /** Le da al jugador lo que pide el primer trato y comprueba que se cumpla. */
    private static void trade(ServerLevel level, VisitorEntity resident) {
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("hh_trader".getBytes()), "hh_trader"));
        PlayerSystemData data = ModCapabilities.get(player);
        data.setState(PlayerSystemData.AwakeningState.CHOSEN);
        data.setFaction(resident.visitorFaction());
        data.setSystemClass(resident.visitorFaction() == Faction.LIGHT ? SystemClass.DIVINE_KNIGHT : SystemClass.DARK_KNIGHT);
        data.setLevel(80);
        player.getInventory().clearContent();
        var offers = Shop.offers(resident.kind(), data.getSystemClass());
        if (offers.isEmpty()) {
            throw new IllegalStateException(resident.kind() + " no ofrece nada");
        }
        offers.get(0).cost().forEach(c -> player.getInventory().add(new ItemStack(c.item().get(), c.count())));
        if (!C2STradePacket.trade(player, resident, 0)) {
            throw new IllegalStateException(resident.kind() + " no cerro el trato");
        }
    }

    private static Mob dummy(ServerLevel level, BlockPos base) {
        Mob golem = EntityType.IRON_GOLEM.create(level);
        golem.moveTo(base.getX() + 4.5D, Y + 1, base.getZ() + 0.5D, 90.0F, 0.0F);
        golem.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024.0D);
        golem.setHealth(1024.0F);
        golem.setNoAi(true);
        level.addFreshEntity(golem);
        return golem;
    }

    private static void fight(ServerLevel level, BlockPos base, Mob boss) {
        boss.setTarget(dummy(level, base));
    }

    private static void cast(ServerLevel level, BlockPos base, Skill skill) {
        if (skill.isPassive()) {
            return;
        }
        SystemClass cls = skill.getSystemClass() == SystemClass.NONE ? SystemClass.MAGE : skill.getSystemClass();
        FakePlayer player = FakePlayerFactory.get(level,
                new GameProfile(UUID.nameUUIDFromBytes(("hh_" + cls.name()).getBytes()), "hh_" + cls.ordinal()));
        player.moveTo(base.getX() + 0.5D, Y + 1, base.getZ() - 3.5D, 0.0F, 0.0F);
        player.setHealth(player.getMaxHealth());
        player.setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(cls == SystemClass.VALKYRIE ? Items.IRON_AXE : Items.IRON_SWORD));
        PlayerSystemData data = ModCapabilities.get(player);
        data.setState(PlayerSystemData.AwakeningState.CHOSEN);
        data.setFaction(switch (cls) {
            case EXORCIST, DIVINE_KNIGHT, DIVINE_MAGE, SAINT, VALKYRIE -> Faction.LIGHT;
            case SHADOW_MONARCH, VAMPIRE, SOUL_DEVOURER, DARK_KNIGHT, DARK_MAGE -> Faction.DARKNESS;
            default -> Faction.AWAKENED;
        });
        data.setSystemClass(cls);
        data.setSubclass(skill.getSubclass());
        data.setLevel(80);
        data.setTitleRank(7);
        data.getLearned().add(skill.getId());
        data.setFeats(1000);
        data.setEquipped(0, skill.getId());
        SkillManager.resetState(player);
        Entity dummy = EntityType.HUSK.create(level);
        dummy.moveTo(base.getX() + 0.5D, Y + 1, base.getZ() + 0.5D, 180.0F, 0.0F);
        level.addFreshEntity(dummy);
        SkillManager.cast(player, 0);
        if (skill.isCharged()) {
            SkillManager.release(player, 0);
        }
    }

    private static void platform(ServerLevel level, BlockPos base) {
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                level.setBlock(base.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
            }
        }
    }

    private static void clear(ServerLevel level, BlockPos base) {
        level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(base).inflate(40.0D))
                .forEach(Entity::discard);
    }

    private static void attempt(String what, Runnable action) {
        HeavenHellMod.LOGGER.info("SMOKE probando {}", what);
        try {
            action.run();
        } catch (Throwable t) {
            HeavenHellMod.LOGGER.error("SMOKE fallo en {}", what, t);
            FAILURES.add(what + ": " + t);
        }
    }

    private static void finish(MinecraftServer server) {
        HeavenHellMod.LOGGER.info("SMOKE terminado: {} habilidades, {} criaturas, {} ticks", skills.size(), SPAWNED.size(), tick);
        List<String> report = new ArrayList<>();
        report.add(FAILURES.isEmpty() ? "SMOKE OK" : "SMOKE FALLO " + FAILURES.size());
        report.addAll(FAILURES);
        try {
            Files.write(Path.of("smoke.txt"), report);
        } catch (IOException e) {
            HeavenHellMod.LOGGER.error("SMOKE no pudo escribir el informe", e);
        }
        skills = null;
        server.halt(false);
    }
}
