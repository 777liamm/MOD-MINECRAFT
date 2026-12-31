package com.heavenhell.test;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.client.gui.SystemScreen;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.RiftPortalEntity;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.NotificationStyle;
import com.heavenhell.network.packet.S2CLevelUpPacket;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.quest.HiddenQuests;
import com.heavenhell.registry.ModEntities;
import com.heavenhell.registry.ModItems;
import com.heavenhell.skill.SkillManager;
import com.heavenhell.world.RuinFeature;
import com.heavenhell.client.gui.TradeScreen;
import com.heavenhell.entity.mob.VisitorEntity;
import com.heavenhell.network.packet.S2COpenVisitorPacket;
import com.heavenhell.settlement.SettlementBuilder;
import com.heavenhell.settlement.SettlementType;
import com.heavenhell.visit.VisitorKind;
import com.heavenhell.visit.VisitorManager;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Capturas automáticas: con la variable HH_SHOTS el cliente recorre unas escenas, saca fotos y se cierra.
 * En una partida normal no hace nada.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class ShotTest {

    private static final boolean ENABLED = System.getenv("HH_SHOTS") != null;

    private record Step(int delay, Runnable action) {
    }

    private static final List<Step> STEPS = new ArrayList<>();
    private static int next;
    private static int wait = 200;
    private static BlockPos home;

    private ShotTest() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getSingleplayerServer() == null) {
            // Avisos previos a entrar al mundo (ajustes experimentales, copia de seguridad): se aceptan.
            if (mc.screen != null && mc.screen.getClass().getSimpleName().matches(".*(Confirm|Backup).*") && wait-- <= 0) {
                wait = 40;
                mc.screen.children().stream().filter(c -> c instanceof Button).map(c -> (Button) c).findFirst()
                        .ifPresent(Button::onPress);
            }
            return;
        }
        if (STEPS.isEmpty()) {
            script();
            wait = 120;
        }
        if (--wait > 0) {
            return;
        }
        if (next >= STEPS.size()) {
            mc.stop();
            return;
        }
        Step step = STEPS.get(next++);
        wait = step.delay();
        try {
            step.action().run();
        } catch (Throwable t) {
            HeavenHellMod.LOGGER.error("SHOT fallo en el paso {}", next, t);
        }
    }

    private static void add(int wait, Runnable action) {
        STEPS.add(new Step(wait, action));
    }

    private static void server(int wait, Consumer<ServerPlayer> action) {
        add(wait, () -> {
            Minecraft mc = Minecraft.getInstance();
            MinecraftServer server = mc.getSingleplayerServer();
            server.execute(() -> {
                try {
                    action.accept(server.getPlayerList().getPlayer(mc.player.getUUID()));
                } catch (Throwable t) {
                    HeavenHellMod.LOGGER.error("SHOT fallo en el servidor", t);
                }
            });
        });
    }

    /** Dispara efectos parado el jugador en el punto de partida. */
    private static void abyss(int wait, java.util.function.BiConsumer<net.minecraft.server.level.ServerLevel, Vec3> fx) {
        server(wait, p -> fx.accept(p.serverLevel(), Vec3.atBottomCenterOf(home)));
    }

    private static void shot(String name) {
        add(15, () -> {
            Minecraft mc = Minecraft.getInstance();
            Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> { });
            HeavenHellMod.LOGGER.info("SHOT {}", name);
        });
    }

    /** Mira hacia +Z desde `back` bloques detrás del punto de la escena. */
    private static void look(int wait, double dx, double dy, double dz, float yaw, float pitch) {
        server(wait, p -> p.teleportTo(p.server.overworld(), home.getX() + 0.5D + dx, home.getY() + dy,
                home.getZ() + 0.5D + dz, yaw, pitch));
    }

    private static void clear(ServerPlayer p) {
        p.serverLevel().getEntitiesOfClass(Entity.class, new AABB(home).inflate(80.0D), e -> !(e instanceof ServerPlayer))
                .forEach(Entity::discard);
    }

    private static Entity spawn(ServerPlayer p, EntityType<?> type, double dx, double dz) {
        ServerLevel level = p.serverLevel();
        Entity e = type.create(level);
        e.moveTo(home.getX() + 0.5D + dx, home.getY(), home.getZ() + 0.5D + dz, 180.0F, 0.0F);
        e.setYHeadRot(180.0F);
        e.setYBodyRot(180.0F);
        if (e instanceof Mob mob) {
            mob.setNoAi(true);
        }
        level.addFreshEntity(e);
        return e;
    }

    private static void script() {
        server(60, p -> {
            MinecraftServer s = p.server;
            s.overworld().setDayTime(6000L);
            s.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, s);
            s.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, s);
            s.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, s);
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            // Lejos de lo que dejó la prueba del servidor, para que nada haga sombra.
            home = s.overworld().getSharedSpawnPos().offset(2000, 0, 0);
            p.teleportTo(s.overworld(), home.getX() + 0.5D, home.getY(), home.getZ() + 0.5D, 0.0F, 0.0F);
            clear(p);
            PlayerSystemData d = ModCapabilities.get(p);
            d.setState(PlayerSystemData.AwakeningState.CHOSEN);
            d.setFaction(Faction.DARKNESS);
            d.setSystemClass(SystemClass.DARK_KNIGHT);
            d.setLevel(30);
            d.setStage(3);
            d.setTrial(2);
            d.setPoints(12);
            d.setEquipped(0, "abyss_slash");
            d.setEquipped(1, "slash_flurry");
            d.setEquipped(2, "dark_edge");
            d.setEquipped(3, "abyss_cleave");
            AwakeningManager.sync(p);
            SkillManager.resetState(p);
            SkillManager.sendState(p);
        });
        look(200, 0, 0, -8, 0.0F, 5.0F);
        shot("01_hud");
        server(30, p -> ModNetwork.sendTo(p, new S2CLevelUpPacket(31, 12)));
        shot("02_ventana_nivel");
        add(120, () -> { });
        server(30, p -> ModNetwork.sendTo(p, new S2CNotificationPacket(NotificationStyle.SYSTEM,
                "notification.heavenhell.trial.title", "trial.heavenhell.offer")));
        shot("03_ventana_juicio");
        add(140, () -> { });
        server(30, p -> {
            var mission = com.heavenhell.mission.Missions.byId("rift_cull");
            com.heavenhell.mission.MissionManager.start(p, ModCapabilities.get(p), mission);
            com.heavenhell.mission.MissionManager.sync(p);
        });
        shot("03b_mision");
        server(10, p -> com.heavenhell.mission.MissionManager.clear(p));
        add(120, () -> { });
        add(20, () -> Minecraft.getInstance().setScreen(new SystemScreen(SystemScreen.Tab.CHARACTER)));
        shot("04_menu_estado");
        add(20, () -> Minecraft.getInstance().setScreen(new SystemScreen(SystemScreen.Tab.SKILLS)));
        shot("05_menu_habilidades");
        add(10, () -> Minecraft.getInstance().setScreen(null));

        // Armas en la mano, primera y tercera persona.
        int n = 0;
        for (var entry : ModItems.GEAR.entrySet()) {
            if (!entry.getKey().isHeld()) {
                continue;
            }
            String id = entry.getKey().id();
            server(25, p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(entry.getValue().get())));
            shot("10_arma_" + (n++) + "_" + id);
        }
        add(20, () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        server(30, p -> p.setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(ModItems.GEAR.values().iterator().next().get())));
        shot("11_tercera_persona");
        add(10, () -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
        server(20, p -> {
            p.getInventory().clearContent();
            int slot = 9;
            for (var item : ModItems.ITEMS.getEntries()) {
                if (slot < 36 && !item.getId().getPath().endsWith("_egg")) {
                    p.getInventory().setItem(slot++, new ItemStack(item.get()));
                }
            }
            p.setGameMode(GameType.SURVIVAL);
        });
        add(20, () -> Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player)));
        shot("12_inventario");
        add(10, () -> Minecraft.getInstance().setScreen(null));
        server(20, p -> {
            p.getInventory().clearContent();
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        });
        add(5, () -> Minecraft.getInstance().options.hideGui = true);

        // Criaturas, de a tres.
        EntityType<?>[] mobs = {ModEntities.SERAPH_LANCER.get(), ModEntities.BLIND_ARCHER.get(), ModEntities.OFANIM.get(),
                ModEntities.ABYSS_GLUTTON.get(), ModEntities.FROST_STALKER.get(), ModEntities.LICH.get(),
                ModEntities.RIFT_LARVA.get(), ModEntities.RIFT_WATCHER.get(), ModEntities.STONE_CREEPER.get()};
        for (int g = 0; g < 3; g++) {
            int group = g;
            server(30, p -> {
                clear(p);
                for (int i = 0; i < 3; i++) {
                    spawn(p, mobs[group * 3 + i], (i - 1) * 4.0D, 0.0D);
                }
            });
            look(30, 0, 0.5, -7, 0.0F, 5.0F);
            shot("20_criaturas_" + g);
        }
        server(30, p -> {
            clear(p);
            spawn(p, ModEntities.ABADDON.get(), 0.0D, 2.0D);
        });
        look(130, 0, 1, -10, 0.0F, -12.0F);
        shot("21_abadon");
        look(20, 7, 1, -5, 45.0F, -12.0F);
        shot("21_abadon_lado");

        // Los ataques de Abadón, sin él: cada efecto sobre el piso vacío.
        server(10, p -> clear(p));
        look(10, 0, 4, -6, 0.0F, 24.0F);
        abyss(14, (l, o) -> {
            com.heavenhell.skill.MagicFx.sigil(l, 6, o.add(-3.5D, 0.0D, 1.0D), 2.1D, 20);
            com.heavenhell.skill.MagicFx.sigil(l, 6, o.add(3.5D, 0.0D, 1.0D), 2.1D, 40);
            com.heavenhell.skill.MagicFx.lane(l, 6, o.add(0.0D, 0.0D, -5.0D), new Vec3(0.0D, 0.0D, 12.0D), 40);
        });
        shot("26_abadon_aviso");
        abyss(30, (l, o) -> {
        });
        abyss(5, (l, o) -> com.heavenhell.skill.MagicFx.erupt(l, 6, o.add(0.0D, 0.0D, 2.0D), 2.1D, 5.5D));
        shot("27_abadon_pozo");
        abyss(30, (l, o) -> {
        });
        abyss(5, (l, o) -> com.heavenhell.skill.MagicFx.shock(l, 6, o.add(0.0D, 0.0D, 2.0D), 6.0D));
        shot("28_abadon_golpe");
        abyss(30, (l, o) -> {
        });
        abyss(5, (l, o) -> {
            com.heavenhell.skill.MagicFx.sweep(l, 6, o.add(0.0D, 1.1D, 2.0D), 4.6D);
            com.heavenhell.skill.MagicFx.feathers(l, 6, o.add(0.0D, 2.5D, 2.0D), 4.0D, 0.6F);
        });
        shot("29_abadon_barrido");

        // Puerta.
        server(10, p -> {
            clear(p);
            RiftPortalEntity gate = new RiftPortalEntity(ModEntities.RIFT_PORTAL.get(), p.serverLevel());
            gate.moveTo(home.getX() + 0.5D, home.getY(), home.getZ() + 6.5D, 180.0F, 0.0F);
            gate.configure(Faction.DARKNESS, false, -1);
            p.serverLevel().addFreshEntity(gate);
        });
        look(100, 0, 1, -10, 0.0F, -17.0F);
        shot("22_puerta_cerrada");
        server(70, p -> p.serverLevel().getEntitiesOfClass(RiftPortalEntity.class, new AABB(home).inflate(20.0D))
                .forEach(g -> g.interact(p, InteractionHand.MAIN_HAND)));
        shot("23_puerta_abierta");
        server(10, p -> {
            clear(p);
            RiftPortalEntity gate = new RiftPortalEntity(ModEntities.RIFT_PORTAL.get(), p.serverLevel());
            gate.moveTo(home.getX() + 0.5D, home.getY(), home.getZ() + 6.5D, 180.0F, 0.0F);
            gate.configure(Faction.LIGHT, false, -1);
            p.serverLevel().addFreshEntity(gate);
        });
        look(100, 0, 1, -10, 0.0F, -17.0F);
        shot("24_puerta_luz");
        server(70, p -> p.serverLevel().getEntitiesOfClass(RiftPortalEntity.class, new AABB(home).inflate(20.0D))
                .forEach(g -> g.interact(p, InteractionHand.MAIN_HAND)));
        shot("25_puerta_luz_abierta");

        // Ruinas y lugares de misión.
        int k = 0;
        for (String kind : RuinFeature.KINDS) {
            double x = 60.0D + 30.0D * k++;
            server(40, p -> {
                clear(p);
                RuinFeature.build(p.serverLevel(), home.offset((int) x, 0, 0), p.getRandom(), kind);
            });
            look(60, x, 6, -13, 0.0F, 22.0F);
            shot("30_ruina_" + kind);
        }
        server(40, p -> HiddenQuests.buildArena(p.serverLevel(), home.offset(-80, 0, 0)));
        look(60, -80, 2, -12, 0.0F, 8.0F);
        shot("31_arena");

        add(5, () -> Minecraft.getInstance().options.hideGui = true);
        int s = 0;
        for (SettlementType type : SettlementType.values()) {
            int sz = 300 + 120 * s++;
            server(20, p -> SettlementBuilder.build(p.serverLevel(), type, home.offset(0, -1, sz)));
            double back = type.capital ? 40.0D : 15.0D;
            // de espectador: así no se cae mientras saca la foto
            server(5, p -> p.setGameMode(GameType.SPECTATOR));
            look(100, back, type.capital ? 34.0D : 14.0D, sz + back, 135.0F, 28.0F);
            add(100, () -> { });
            shot("40_" + type.template + "_aire");
            server(5, p -> {
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
            });
            look(60, 0, type.capital ? 3.0D : 3.0D, sz + (type.capital ? 23.0D : 9.0D), 180.0F, 0.0F);
            shot("41_" + type.template + "_piso");
        }
        // La gente, en fila, y la ventana de tratos.
        server(40, p -> {
            clear(p);
            int i = 0;
            for (VisitorKind kind : VisitorKind.values()) {
                if (kind.isResident()) {
                    VisitorEntity v = VisitorManager.spawn(p.serverLevel(), kind, home.offset(-5 + 2 * i++, 0, 0), -1);
                    if (v != null) {
                        v.setNoAi(true);
                        v.setYRot(180.0F);
                        v.setYHeadRot(180.0F);
                        v.setYBodyRot(180.0F);
                    }
                }
            }
        });
        look(80, 0, 0.5D, -7, 0.0F, 3.0F);
        shot("42_habitantes");
        add(5, () -> Minecraft.getInstance().options.hideGui = false);
        server(30, p -> {
            p.getInventory().add(new ItemStack(ModItems.SERAPH_PLUME.get(), 12));
            p.getInventory().add(new ItemStack(ModItems.ASH_MARK.get(), 40));
            p.serverLevel().getEntitiesOfClass(VisitorEntity.class, new AABB(home).inflate(20.0D)).stream()
                    .filter(v -> v.kind() == VisitorKind.DARK_SMITH).findFirst()
                    .ifPresent(v -> ModNetwork.sendTo(p, new S2COpenVisitorPacket(v.getId(), VisitorEntity.FRIENDLY)));
        });
        add(100, () -> { });
        shot("43_hablar");
        add(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.level.entitiesForRendering().forEach(e -> {
                if (e instanceof VisitorEntity v && v.kind() == VisitorKind.DARK_SMITH) {
                    mc.setScreen(new TradeScreen(v.getId(), v.kind()));
                }
            });
        });
        add(20, () -> { });
        shot("44_tratos");
        add(10, () -> Minecraft.getInstance().setScreen(null));
    }
}
