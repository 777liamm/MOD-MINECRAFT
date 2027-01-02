package com.heavenhell.test;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.classes.Subclass;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.dungeon.DungeonBuilder;
import com.heavenhell.entity.MobSpellEntity;
import com.heavenhell.dungeon.DungeonLayout;
import com.heavenhell.dungeon.DungeonManager;
import com.heavenhell.faction.Faction;
import com.heavenhell.gear.GearFamily;
import com.heavenhell.quest.HiddenQuests;
import com.heavenhell.registry.ModItems;
import com.heavenhell.skill.Skill;
import com.heavenhell.skill.SkillManager;
import com.heavenhell.skill.Skills;
import com.heavenhell.trial.Trials;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Jugador automático: con la variable HH_BOT juega solo (mazmorra, juicios, misiones ocultas, yunque), mide cuánto pega
 * cada clase, pelea contra un jefe y fotografía cada habilidad. Escribe bot.txt y cierra. En una partida normal no hace nada.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class BotTest {

    private static final boolean ENABLED = System.getenv("HH_BOT") != null;
    /** Partes a correr, separadas por coma (hechizos, flujos, dano, jefe, fotos); "all" corre todo. */
    private static final String PARTS = String.valueOf(System.getenv("HH_BOT"));

    private static boolean part(String name) {
        return PARTS.contains("all") || PARTS.contains(name);
    }

    /** Un paso del guion: se llama en cada tick hasta que devuelve true. */
    private interface Task {
        boolean tick(ServerPlayer p, int t);
    }

    private static final Deque<Task> TASKS = new ArrayDeque<>();
    private static final List<String> REPORT = new ArrayList<>();
    private static int taskTime;
    private static int delay = 120;
    private static boolean built;
    private static boolean done;
    private static int clientWait = 200;
    private static BlockPos home;

    // medición
    private static LivingEntity target;
    private static float dealt;
    private static float melee;
    private static float taken;
    private static int deaths;
    private static final Map<String, Integer> CASTS = new LinkedHashMap<>();

    private BotTest() {
    }

    // ------------------------------------------------------------------ cliente

    @SubscribeEvent
    public static void onClient(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (done) {
            mc.stop();
        } else if (mc.player == null && mc.screen != null
                && mc.screen.getClass().getSimpleName().matches(".*(Confirm|Backup).*") && clientWait-- <= 0) {
            clientWait = 40;
            mc.screen.children().stream().filter(c -> c instanceof Button).map(c -> (Button) c).findFirst()
                    .ifPresent(Button::onPress);
        } else if (mc.player != null && mc.screen != null) {
            mc.setScreen(null);     // ninguna ventana tapa al jugador automático
        }
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> { }));
    }

    // ------------------------------------------------------------------ servidor

    @SubscribeEvent
    public static void onServer(TickEvent.ServerTickEvent event) {
        if (!ENABLED || done || event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (server.getPlayerList().getPlayers().isEmpty() || delay-- > 0) {
            return;
        }
        ServerPlayer p = server.getPlayerList().getPlayers().get(0);
        if (!built) {
            built = true;
            script();
        }
        Task task = TASKS.peek();
        if (task == null) {
            write();
            done = true;
            return;
        }
        try {
            if (task.tick(p, taskTime++)) {
                TASKS.poll();
                taskTime = 0;
            }
        } catch (Throwable t) {
            HeavenHellMod.LOGGER.error("BOT fallo", t);
            note("ERROR " + t);
            TASKS.poll();
            taskTime = 0;
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (!ENABLED || target == null) {
            return;
        }
        if (event.getEntity() == target) {
            dealt += event.getAmount();
            if (event.getSource().getDirectEntity() instanceof ServerPlayer
                    && event.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)) {
                melee += event.getAmount();
            }
        } else if (event.getEntity() instanceof ServerPlayer) {
            taken += event.getAmount();
        }
    }

    /** Si el jefe que se está peleando sale del mundo, se anota quién lo sacó. */
    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (ENABLED && !done && target != null && event.getEntity() == target && target.getHealth() > 0.0F) {
            note("    el rival salio del mundo con vida: " + target.getRemovalReason() + " en " + target.blockPosition());
            HeavenHellMod.LOGGER.info("BOT quien lo saco", new Throwable());
        }
    }

    /** El jugador automático no muere de verdad: se anota y sigue. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onDeath(LivingDeathEvent event) {
        if (ENABLED && !done && event.getEntity() instanceof ServerPlayer p) {
            deaths++;
            if (!event.isCanceled()) {
                p.setHealth(p.getMaxHealth());
                event.setCanceled(true);
            }
        }
    }

    private static void note(String line) {
        REPORT.add(line);
        HeavenHellMod.LOGGER.info("BOT {}", line);
        write();    // por si el juego se cae, lo anotado queda
    }

    private static void write() {
        try {
            Files.write(Path.of("bot.txt"), REPORT);
        } catch (IOException e) {
            HeavenHellMod.LOGGER.error("BOT no pudo escribir", e);
        }
    }

    private static void run(java.util.function.Consumer<ServerPlayer> action) {
        TASKS.add((p, t) -> {
            action.accept(p);
            return true;
        });
    }

    private static void pause(int ticks) {
        TASKS.add((p, t) -> t >= ticks);
    }

    // ------------------------------------------------------------------ preparar personaje

    private static void become(ServerPlayer p, SystemClass cls, Subclass sub, int level) {
        PlayerSystemData d = ModCapabilities.get(p);
        d.setState(PlayerSystemData.AwakeningState.CHOSEN);
        d.setFaction(switch (cls) {
            case EXORCIST, DIVINE_KNIGHT, DIVINE_MAGE, SAINT, VALKYRIE -> Faction.LIGHT;
            case SHADOW_MONARCH, VAMPIRE, SOUL_DEVOURER, DARK_KNIGHT, DARK_MAGE -> Faction.DARKNESS;
            default -> Faction.AWAKENED;
        });
        d.setSystemClass(cls);
        d.setSubclass(sub);
        d.setLevel(level);
        d.setStage(3);
        d.setTrial(2);
        d.setTitleRank(7);
        d.setFeats(1000);
        for (int i = 0; i < SkillManager.SLOTS; i++) {
            d.setEquipped(i, "");
        }
        int slot = 0;
        for (Skill skill : Skills.forClass(cls)) {
            d.getLearned().add(skill.getId());
            if (slot < SkillManager.SLOTS && !skill.isPassive() && skill.availableFor(d)) {
                d.setEquipped(slot++, skill.getId());
            }
        }
        AwakeningManager.sync(p);
        SkillManager.resetState(p);
        SkillManager.sendState(p);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
    }

    private static Subclass subclassOf(SystemClass cls) {
        return Skills.forClass(cls).stream().map(Skill::getSubclass).filter(s -> s != Subclass.NONE).findFirst().orElse(Subclass.NONE);
    }

    private static ItemStack weapon(SystemClass cls) {
        for (var entry : ModItems.GEAR.entrySet()) {
            GearFamily f = entry.getKey();
            if (f.isHeld() && f.classes().contains(cls)) {
                return new ItemStack(entry.getValue().get());
            }
        }
        return new ItemStack(Items.IRON_SWORD);
    }

    private static void armor(ServerPlayer p, boolean on) {
        p.setItemSlot(EquipmentSlot.HEAD, on ? new ItemStack(Items.IRON_HELMET) : ItemStack.EMPTY);
        p.setItemSlot(EquipmentSlot.CHEST, on ? new ItemStack(Items.IRON_CHESTPLATE) : ItemStack.EMPTY);
        p.setItemSlot(EquipmentSlot.LEGS, on ? new ItemStack(Items.IRON_LEGGINGS) : ItemStack.EMPTY);
        p.setItemSlot(EquipmentSlot.FEET, on ? new ItemStack(Items.IRON_BOOTS) : ItemStack.EMPTY);
    }

    private static void face(ServerPlayer p, Entity e) {
        double dx = e.getX() - p.getX();
        double dz = e.getZ() - p.getZ();
        double dy = e.getY() + e.getBbHeight() * 0.6D - p.getEyeY();
        float yaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        float pitch = (float) -(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0D / Math.PI);
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, pitch);
    }

    /** Un tick de pelea: mira, usa lo que tenga listo y pega cuando el golpe está cargado. */
    private static void fight(ServerPlayer p, LivingEntity foe, int t) {
        face(p, foe);
        PlayerSystemData d = ModCapabilities.get(p);
        var state = SkillManager.state(p);
        long now = p.level().getGameTime();
        if (state.chargeSlot >= 0) {
            Skill s = Skills.get(state.chargeSkill);
            if (s == null || now - state.chargeStart >= s.getMaxCharge() / 2) {
                SkillManager.release(p, state.chargeSlot);
                CASTS.merge(state.chargeSkill, 1, Integer::sum);
            }
        } else if (t % 8 == 0) {
            for (int i = 0; i < SkillManager.SLOTS; i++) {
                Skill s = Skills.get(d.getEquipped(i));
                if (s == null) {
                    continue;
                }
                double before = state.mana;
                SkillManager.cast(p, i);
                if (state.chargeSlot >= 0) {
                    break;
                }
                if (state.mana < before) {
                    CASTS.merge(s.getId(), 1, Integer::sum);
                    break;
                }
            }
        }
        if (p.distanceTo(foe) > 3.2F) {
            var step = foe.position().subtract(p.position()).multiply(1.0D, 0.0D, 1.0D).normalize().scale(0.22D);
            p.connection.teleport(p.getX() + step.x, p.getY(), p.getZ() + step.z, p.getYRot(), p.getXRot());
        } else if (p.getAttackStrengthScale(0.5F) >= 1.0F) {
            p.attack(foe);
            p.resetAttackStrengthTicker();
        }
    }

    private static void reset() {
        dealt = 0.0F;
        melee = 0.0F;
        taken = 0.0F;
        deaths = 0;
        CASTS.clear();
    }

    private static void clearAround(ServerPlayer p) {
        p.serverLevel().getEntitiesOfClass(Entity.class, p.getBoundingBox().inflate(60.0D), e -> !(e instanceof ServerPlayer))
                .forEach(Entity::discard);
    }

    private static Mob spawnDummy(ServerPlayer p, double distance, double health) {
        ServerLevel level = p.serverLevel();
        Mob m = EntityType.HUSK.create(level);
        m.moveTo(home.getX() + 0.5D, home.getY(), home.getZ() + 0.5D + distance, 180.0F, 0.0F);
        m.setNoAi(true);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        m.setHealth((float) health);
        m.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
        m.setPersistenceRequired();
        level.addFreshEntity(m);
        return m;
    }

    private static void goHome(ServerPlayer p) {
        p.teleportTo(p.server.overworld(), home.getX() + 0.5D, home.getY(), home.getZ() + 0.5D, 0.0F, 0.0F);
    }

    /** Mata todo lo hostil cerca como si lo hubiera matado el jugador. */
    private static int slay(ServerPlayer p, double radius) {
        List<Mob> mobs = p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(radius), Mob::isAlive);
        for (Mob m : mobs) {
            m.invulnerableTime = 0;
            m.hurt(p.damageSources().playerAttack(p), 100000.0F);
        }
        return mobs.size();
    }

    private static boolean inRift(ServerPlayer p) {
        return p.level().dimension() == DungeonManager.RIFT;
    }

    // ------------------------------------------------------------------ guion

    private static void script() {
        run(p -> {
            MinecraftServer s = p.server;
            s.overworld().setDayTime(18000L - 12000L);
            s.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, s);
            s.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, s);
            s.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, s);
            p.setGameMode(GameType.SURVIVAL);
            home = s.overworld().getSharedSpawnPos().offset(-2000, 0, 0);
            goHome(p);
        });
        pause(100);
        if (part("hechizos")) {
            spells();
        }
        if (part("flujos")) {
            dungeon();
            for (int tier = 0; tier < 4; tier++) {
                trial(tier);
            }
            hidden("arena");
            hidden("temple");
            anvil();
        }
        for (SystemClass cls : SystemClass.values()) {
            if (cls != SystemClass.NONE && part("dano")) {
                damage(cls);
            }
        }
        for (SystemClass cls : SystemClass.values()) {
            if (cls != SystemClass.NONE && part("jefe")) {
                boss(cls);
            }
        }
        if (part("fotos")) {
            photos();
        }
        if (PARTS.contains("nuevas")) {
            newShots();
        }
    }

    /** Muestra cada hechizo de criatura delante de la cámara: si alguno no se puede dibujar, se ve acá. */
    private static void spells() {
        for (MobSpellEntity.Kind kind : MobSpellEntity.Kind.values()) {
            run(p -> {
                goHome(p);
                clearAround(p);
                p.getAbilities().invulnerable = true;
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0.0F, 15.0F);
                Mob dummy = spawnDummy(p, 4.0D, 1024.0D);
                Vec3 at = dummy.position();
                HeavenHellMod.LOGGER.info("BOT dibujando {}", kind);
                switch (kind) {
                    case ICE_DAGGER, FEATHER, BILE_GLOB, ARROW ->
                            MobSpellEntity.shoot(p.serverLevel(), dummy, kind, at.add(3.0D, 1.5D, 0.0D), new Vec3(-0.15D, 0.05D, 0.0D), 0.0F);
                    case HALO_BIND, GAZE_EYE, ICE_PRISON -> MobSpellEntity.attach(p.serverLevel(), dummy, kind, dummy, 0.0F);
                    default -> MobSpellEntity.erupt(p.serverLevel(), dummy, kind, at.add(1.5D, 0.0D, 0.0D), 0.0F);
                }
            });
            pause(14);
            run(p -> shot("m_" + kind.name().toLowerCase(Locale.ROOT)));
            pause(10);
        }
        run(p -> {
            note("== HECHIZOS de criatura dibujados: " + MobSpellEntity.Kind.values().length);
            clearAround(p);
            p.getAbilities().invulnerable = false;
        });
    }

    private static void dungeon() {
        run(p -> {
            goHome(p);
            clearAround(p);
            p.getInventory().clearContent();
            become(p, SystemClass.DARK_KNIGHT, subclassOf(SystemClass.DARK_KNIGHT), 30);
            p.getAbilities().invulnerable = true;
            int id = DungeonManager.enter(p, -1, Faction.DARKNESS);
            note("== MAZMORRA entrar: id " + id + (inRift(p) ? " dentro" : " NO ENTRO"));
        });
        pause(60);
        run(p -> shot("d0_entrada"));
        stage("puente", DungeonLayout.AFTER_BRIDGE, 200, q -> false);
        stage("centro", DungeonLayout.HUB, 700, DungeonManager.Progress::sidesOpen);
        stage("ala_oeste", DungeonLayout.WEST_ROOM, 400, q -> false);
        stage("sello_oeste", DungeonLayout.WEST_SEAL, 100, q -> !q.westSealed());
        stage("ala_este", DungeonLayout.EAST_ROOM, 400, q -> false);
        stage("sello_este", DungeonLayout.EAST_SEAL, 100, q -> !q.eastSealed());
        stage("camara", DungeonLayout.ARENA, 2400, DungeonManager.Progress::won);
        pause(200);
        run(p -> {
            shot("d_fin");
            note("mazmorra fin: " + DungeonManager.progress(p) + ", nivel " + ModCapabilities.get(p).getLevel()
                    + ", objetos " + items(p));
            DungeonManager.leave(p);
            p.getAbilities().invulnerable = false;
        });
        pause(60);
    }

    /** Va a un punto de la mazmorra y mata lo que haya hasta que se cumpla `ready` o se acabe el tiempo. */
    private static void stage(String name, DungeonLayout.Pos pos, int limit,
                              java.util.function.Predicate<DungeonManager.Progress> ready) {
        double[] at = new double[2];
        int[] killed = new int[1];
        TASKS.add((p, t) -> {
            DungeonManager.Progress state = DungeonManager.progress(p);
            if (!inRift(p) || state == null) {
                note("mazmorra " + name + ": ya estaba fuera");
                return true;
            }
            if (t == 0) {
                // El origen cae en múltiplos de 512; en la mazmorra espejada las alas van del otro lado.
                at[0] = (int) Math.round(p.getX() / 512.0D) * 512 + (state.mirror() ? -pos.x() : pos.x()) + 0.5D;
                at[1] = pos.z() + 0.5D;
            }
            boolean seal = name.startsWith("sello");
            if (t % 40 == 0) {
                p.teleportTo(p.serverLevel(), at[0], DungeonBuilder.FLOOR + pos.y() + 0.2D, at[1], 0.0F, 10.0F);
            }
            if (t == 50) {
                shot("d_" + name);
            }
            if (!seal && t > 55 && t % 30 == 0) {
                killed[0] += slay(p, 30.0D);
            }
            boolean wing = name.startsWith("ala");
            boolean done = ready.test(state) || (wing || name.equals("puente")) && t >= limit;
            if (done || t >= limit) {
                note("mazmorra " + name + ": vencidos " + killed[0] + ", " + (done ? "listo" : "NO AVANZO") + " en " + t + " ticks " + state);
                return true;
            }
            return false;
        });
    }

    private static String items(ServerPlayer p) {
        List<String> names = new ArrayList<>();
        for (ItemStack s : p.getInventory().items) {
            if (!s.isEmpty()) {
                names.add(s.getCount() + "x" + ForgeRegistries.ITEMS.getKey(s.getItem()).getPath());
            }
        }
        return names.toString();
    }

    private static void trial(int tier) {
        run(p -> {
            goHome(p);
            p.getInventory().clearContent();
            become(p, SystemClass.DARK_KNIGHT, subclassOf(SystemClass.DARK_KNIGHT), Trials.LEVELS[tier]);
            ModCapabilities.get(p).setTrial(tier);
            p.getAbilities().invulnerable = true;
            Trials.enter(p, p.getUUID());
            note("== JUICIO " + (tier + 1) + ": " + (inRift(p) ? "dentro" : "NO ENTRO"));
        });
        TASKS.add((p, t) -> {
            if (t == 170) {
                shot("j" + (tier + 1));
            }
            if (t > 190 && t % 20 == 0 && inRift(p)) {
                slay(p, 60.0D);
            }
            if (t > 40 && !inRift(p) || t > 800) {
                note("juicio " + (tier + 1) + ": superado=" + (ModCapabilities.get(p).getTrial() == tier + 1)
                        + " volvio=" + !inRift(p) + " objetos " + items(p));
                DungeonManager.leave(p);
                p.getAbilities().invulnerable = false;
                return true;
            }
            return false;
        });
        pause(60);
    }

    private static void hidden(String kind) {
        run(p -> {
            goHome(p);
            p.getInventory().clearContent();
            become(p, SystemClass.DARK_KNIGHT, subclassOf(SystemClass.DARK_KNIGHT), 30);
            p.getAbilities().invulnerable = true;
            note("== OCULTA " + kind + ": arranca=" + HiddenQuests.start(p, kind));
        });
        boolean[] entered = {false};
        TASKS.add((p, t) -> {
            if (inRift(p) && !entered[0]) {
                entered[0] = true;
                note("oculta " + kind + ": lo llevo adentro");
            }
            if (t == 230) {
                shot("o_" + kind);
            }
            if (inRift(p) && kind.equals("temple") && t == 260) {
                int ox = (int) Math.round(p.getX() / 512.0D) * 512;
                p.teleportTo(p.serverLevel(), ox + 0.5D, 81.2D, 20044.5D, 0.0F, 0.0F);
            }
            if (inRift(p) && t > 300 && t % 20 == 0) {
                slay(p, 40.0D);
            }
            if (entered[0] && !inRift(p) || t > 1400) {
                note("oculta " + kind + ": terminada=" + !HiddenQuests.isActive(p) + " tick " + t + " objetos " + items(p));
                DungeonManager.leave(p);
                p.getAbilities().invulnerable = false;
                return true;
            }
            return false;
        });
        pause(60);
    }

    private static void anvil() {
        run(p -> {
            goHome(p);
            AnvilMenu menu = new AnvilMenu(0, p.getInventory(), ContainerLevelAccess.NULL);
            menu.getSlot(0).set(new ItemStack(Items.IRON_SWORD));
            menu.getSlot(1).set(new ItemStack(ModItems.MANA_CRYSTAL.get()));
            menu.createResult();
            ItemStack out = menu.getSlot(2).getItem();
            note("== YUNQUE: resultado " + (out.isEmpty() ? "VACIO" : out.getHoverName().getString() + " " + out.getTag())
                    + " costo " + menu.getCost());
        });
    }

    /** 30 segundos pegándole a un muñeco que no se mueve. */
    private static void damage(SystemClass cls) {
        run(p -> {
            goHome(p);
            clearAround(p);
            p.getInventory().clearContent();
            become(p, cls, subclassOf(cls), 30);
            p.setItemInHand(InteractionHand.MAIN_HAND, weapon(cls));
            target = spawnDummy(p, 3.0D, 1024.0D);
            reset();
        });
        TASKS.add((p, t) -> {
            if (t < 20) {
                return false;
            }
            target.setHealth(target.getMaxHealth());
            fight(p, target, t);
            if (t >= 620) {
                if (cls == SystemClass.values()[1]) {
                    note("== DAÑO a un muñeco, nivel 30, 30 s (por segundo / parte con el arma / recibido)");
                }
                note(String.format(Locale.ROOT, "%-14s %6.1f dps  arma %3.0f%%  recibio %.0f  lanzo %s", cls.name(),
                        dealt / 30.0F, dealt > 0 ? 100.0F * melee / dealt : 0.0F, taken, CASTS));
                List<String> never = new ArrayList<>();
                PlayerSystemData d = ModCapabilities.get(p);
                for (int i = 0; i < SkillManager.SLOTS; i++) {
                    if (!d.getEquipped(i).isEmpty() && !CASTS.containsKey(d.getEquipped(i))) {
                        never.add(d.getEquipped(i));
                    }
                }
                if (!never.isEmpty()) {
                    note("    nunca salieron: " + never);
                }
                target = null;
                clearAround(p);
                return true;
            }
            return false;
        });
        pause(40);
    }

    /** El primer juicio peleado de verdad: cuánto tarda y cuántas veces habría muerto. */
    private static void boss(SystemClass cls) {
        run(p -> {
            goHome(p);
            p.getInventory().clearContent();
            become(p, cls, subclassOf(cls), 10);
            ModCapabilities.get(p).setTrial(0);
            p.setItemInHand(InteractionHand.MAIN_HAND, weapon(cls));
            armor(p, true);
            reset();
            Trials.enter(p, p.getUUID());
        });
        Mob[] foe = new Mob[1];
        TASKS.add((p, t) -> {
            if (foe[0] == null) {
                foe[0] = p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(40.0D),
                        m -> m.getCustomName() != null).stream().findFirst().orElse(null);
                target = foe[0];
                if (t > 400) {
                    note("jefe " + cls.name() + ": no aparecio");
                    DungeonManager.leave(p);
                    return true;
                }
                return false;
            }
            if (foe[0].isAlive() && t < 2400 && inRift(p)) {
                if (p.getHealth() < p.getMaxHealth() * 0.5F) {
                    p.setHealth(p.getMaxHealth());
                }
                fight(p, foe[0], t);
                return false;
            }
            if (cls == SystemClass.values()[1]) {
                note("== PRIMER JUICIO peleado, nivel 10, armadura de hierro (tiempo / daño recibido en barras de vida)");
            }
            note(String.format(Locale.ROOT, "%-14s %s en %.0f s, recibio %.1f barras, muertes %d, vida del jefe %.0f%%", cls.name(),
                    foe[0].isAlive() ? "NO LO MATO" : "lo mato", taskTime / 20.0F - 7.0F, taken / p.getMaxHealth(), deaths,
                    100.0F * foe[0].getHealth() / foe[0].getMaxHealth()));
            if (!inRift(p) || foe[0].isRemoved()) {
                note("    jugador en la grieta=" + inRift(p) + " jugador " + p.blockPosition() + " rival " + foe[0].blockPosition()
                        + " quitado=" + foe[0].getRemovalReason());
            }
            target = null;
            target = null;
            foe[0].discard();
            armor(p, false);
            return true;
        });
        TASKS.add((p, t) -> {
            if (t > 200 && inRift(p)) {
                DungeonManager.leave(p);
            }
            return !inRift(p);
        });
        pause(40);
    }

    /** Ticks de las fotos de cada conjuro: preparación, salida, desarrollo e impacto. */
    private static int[] mageShots(String id) {
        return switch (id) {
            case "arcane_bolt", "fire_bolt", "frost_spike", "wind_burst" -> new int[]{5, 9, 11, 17};
            case "meteor" -> new int[]{10, 22, 34, 42};
            case "updraft", "arcane_step" -> new int[]{2, 6, 10, 18};
            case "flame_ring", "tornado" -> new int[]{9, 19, 30, 55};
            case "whirlpool", "blizzard", "healing_bubble" -> new int[]{9, 24, 40, 60};
            default -> new int[]{9, 16, 21, 29};
        };
    }

    /** Dos fotos de cada habilidad activa, con la cámara atrás. */
    private static void photos() {
        photos(false);
        if (PARTS.contains("vista")) {
            photos(true);
        }
    }

    /** {@code first}: las mismas habilidades del mago como las ve el jugador, en primera persona. */
    private static void photos(boolean first) {
        Entity[] camera = new Entity[1];
        run(p -> {
            goHome(p);
            clearAround(p);
            p.getInventory().clearContent();
            p.getAbilities().invulnerable = true;
            ArmorStand stand = EntityType.ARMOR_STAND.create(p.serverLevel());
            stand.moveTo(home.getX() - 6.5D, home.getY() + 1.2D, home.getZ() + 3.0D, -90.0F, 14.0F);
            if (PARTS.contains("cuerpo") || PARTS.contains("conjuros")) {      // de cerca, para ver las animaciones
                stand.moveTo(home.getX() - 3.2D, home.getY() + 0.6D, home.getZ() + 1.0D, -90.0F, 12.0F);
            }
            stand.setYHeadRot(-90.0F);
            stand.setInvisible(true);
            stand.setNoGravity(true);
            p.serverLevel().addFreshEntity(stand);
            camera[0] = stand;
        });
        pause(40);
        run(p -> {
            Minecraft mc = Minecraft.getInstance();
            int id = camera[0].getId();
            mc.execute(() -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                Entity stand = first ? mc.player : mc.level.getEntity(id);
                if (stand != null) {
                    mc.setCameraEntity(stand);
                }
            });
        });
        pause(10);
        for (SystemClass cls : SystemClass.values()) {
            for (Skill skill : Skills.forClass(cls)) {
                if (cls == SystemClass.NONE || skill.isPassive() || ((first || PARTS.contains("mago")) && cls != SystemClass.MAGE)
                        || (PARTS.contains("cuerpo") && !cls.name().contains("KNIGHT"))
                        || (PARTS.contains("conjuros") && cls != SystemClass.MAGE)) {
                    continue;
                }
                run(p -> {
                    goHome(p);
                    p.serverLevel().getEntitiesOfClass(Entity.class, p.getBoundingBox().inflate(60.0D),
                            e -> !(e instanceof ServerPlayer) && e != camera[0]).forEach(Entity::discard);
                    become(p, cls, skill.getSubclass(), 80);
                    p.setItemInHand(InteractionHand.MAIN_HAND, weapon(cls));
                    ModCapabilities.get(p).setEquipped(0, skill.getId());
                    AwakeningManager.sync(p);
                    p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0.0F, 12.0F);
                    spawnDummy(p, skill.getId().contains("bite") ? 2.6D : 5.0D, 1024.0D);
                    for (int g = 0; g < 3; g++) {
                        ModCapabilities.get(p).setSouls(g, 4);
                    }
                    if (cls == SystemClass.SHADOW_MONARCH && !skill.getId().contains("grasp")) {
                        // una sombra propia delante, para las órdenes e intercambios
                        com.heavenhell.entity.mob.ShadowSoldierEntity.spawn(p, 0, p.position().add(1.0D, 0.0D, 3.5D), 40, 1200);
                    }
                });
                pause(25);
                TASKS.add((p, t) -> {
                    if (t == 0) {
                        SkillManager.fillPenance(p);
                        SkillManager.cast(p, 0);
                    }
                    int hold = skill.isCharged() ? Math.max(10, skill.getMaxCharge() / 2) : 0;
                    if (skill.isCharged() && t == hold) {
                        SkillManager.release(p, 0);
                    }
                    // el mago se fotografía en sus cuatro tiempos; el resto, dos veces
                    int[] at = cls == SystemClass.MAGE ? mageShots(skill.getId()) : PARTS.contains("cuerpo") ? new int[]{3, 7, 11, 15} : new int[]{4, 14, 26};
                    for (int i = 0; i < at.length; i++) {
                        if (t == hold + at[i]) {
                            shot((first ? "v_" : "s_") + cls.name().toLowerCase(Locale.ROOT) + "_" + skill.getId() + "_" + (char) ('a' + i));
                        }
                    }
                    return t >= hold + at[at.length - 1] + 4;
                });
            }
        }
        if (PARTS.contains("cuerpo")) {
            gate(camera);
        }
    }

    /** Las espadas invocadas, las armas encendidas y el rayo: de frente y como las ve el jugador. */
    private static void newShots() {
        Entity[] camera = new Entity[1];
        run(p -> {
            goHome(p);
            clearAround(p);
            p.getInventory().clearContent();
            p.getAbilities().invulnerable = true;
            ArmorStand stand = EntityType.ARMOR_STAND.create(p.serverLevel());
            stand.moveTo(home.getX() - 2.4D, home.getY() + 0.5D, home.getZ() + 3.0D, -140.0F, 12.0F);
            stand.setYHeadRot(-140.0F);
            stand.setInvisible(true);
            stand.setNoGravity(true);
            p.serverLevel().addFreshEntity(stand);
            camera[0] = stand;
        });
        pause(40);
        shots(camera, false, "ice_blade", SystemClass.KNIGHT, Subclass.FROST_KNIGHT, 2.4D, 20, 40);
        swings("ice_blade");
        shots(camera, true, "ice_blade", SystemClass.KNIGHT, Subclass.FROST_KNIGHT, 2.4D, 20, 34);
        shots(camera, false, "aura_blade", SystemClass.KNIGHT, Subclass.AURA_KNIGHT, 2.4D, 20, 40);
        swings("aura_blade");
        shots(camera, true, "aura_blade", SystemClass.KNIGHT, Subclass.AURA_KNIGHT, 2.4D, 20, 34);
        shots(camera, false, "burning_blade", SystemClass.KNIGHT, Subclass.FLAME_KNIGHT, 5.0D, 16, 30);
        shots(camera, true, "burning_blade", SystemClass.KNIGHT, Subclass.FLAME_KNIGHT, 5.0D, 16, 30);
        shots(camera, false, "floating_ice_blade", SystemClass.MAGE, Subclass.CRYOMANCER, 6.0D, 10, 18, 22, 40);
        shots(camera, false, "frost_cleave", SystemClass.KNIGHT, Subclass.FROST_KNIGHT, 7.0D, 14, 20, 26);
        shots(camera, false, "glacial_guard", SystemClass.KNIGHT, Subclass.FROST_KNIGHT, 2.6D, 10, 40);
        shots(camera, false, "winter_field", SystemClass.KNIGHT, Subclass.FROST_KNIGHT, 5.0D, 24, 52, 90);
        shots(camera, false, "godspeed", SystemClass.MAGE, Subclass.ELECTROMANCER, 2.0D, 6, 20, 40);
        shots(camera, false, "spark_bolt", SystemClass.MAGE, Subclass.ELECTROMANCER, 9.0D, 7, 10, 13);
        shots(camera, false, "chain_lightning", SystemClass.MAGE, Subclass.ELECTROMANCER, 6.0D, 10, 14, 20);
        shots(camera, false, "thunderstrike", SystemClass.MAGE, Subclass.ELECTROMANCER, 5.0D, 16, 20, 30);
        areaShots(camera);
    }

    /** Habilidades que caen lejos del que las lanza: hace falta una cámara de costado que abarque el lugar. */
    private static void areaShots(Entity[] camera) {
        run(p -> {
            camera[0].moveTo(home.getX() - 13.0D, home.getY() + 4.0D, home.getZ() + 6.0D, -90.0F, 20.0F);
            camera[0].setYHeadRot(-90.0F);
        });
        pause(220);
        shots(camera, false, "static_net", SystemClass.MAGE, Subclass.ELECTROMANCER, 7.0D, 30, 50);
        shots(camera, false, "void_well", SystemClass.DARK_MAGE, Subclass.NONE, 7.0D, 30, 60);
        shots(camera, false, "fire_wall", SystemClass.MAGE, Subclass.PYROMANCER, 7.0D, 30, 60);
        pause(160);
        shots(camera, false, "ice_floor", SystemClass.MAGE, Subclass.CRYOMANCER, 7.0D, 40, 70);
        pause(160);
        shots(camera, false, "light_walls", SystemClass.DIVINE_MAGE, Subclass.NONE, 7.0D, 30);
        pause(100);
        shots(camera, false, "weapon_field", SystemClass.WEAPON_MASTER, Subclass.NONE, 7.0D, 30, 60);
        pause(100);
        shots(camera, false, "dawn_verdict", SystemClass.DIVINE_KNIGHT, Subclass.NONE, 7.0D, 16, 30);
        shots(camera, false, "barrier_cage", SystemClass.BARRIER_MASTER, Subclass.NONE, 7.0D, 30);
        shots(camera, false, "flood", SystemClass.MAGE, Subclass.HYDROMANCER, 5.0D, 30);
        pause(100);
        shots(camera, false, "sanctuary", SystemClass.SAINT, Subclass.NONE, 4.0D, 30);
    }

    private static void shots(Entity[] camera, boolean first, String id, SystemClass cls, Subclass sub, double distance,
                              int... at) {
        run(p -> {
            goHome(p);
            p.serverLevel().getEntitiesOfClass(Entity.class, p.getBoundingBox().inflate(60.0D),
                    e -> !(e instanceof ServerPlayer) && e != camera[0]).forEach(Entity::discard);
            p.getInventory().clearContent();
            p.removeAllEffects();
            become(p, cls, sub, 80);
            // la espada invocada necesita la mano libre; las demás pelean con la del mod
            if (!id.contains("blade") || id.equals("burning_blade")) {
                p.setItemInHand(InteractionHand.MAIN_HAND, weapon(cls));
            }
            ModCapabilities.get(p).setEquipped(0, id);
            AwakeningManager.sync(p);
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0.0F, first ? 8.0F : 6.0F);
            spawnDummy(p, distance, 1024.0D);
            Minecraft mc = Minecraft.getInstance();
            int stand = camera[0].getId();
            mc.execute(() -> {
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                Entity view = first ? mc.player : mc.level.getEntity(stand);
                if (view != null) {
                    mc.setCameraEntity(view);
                }
            });
        });
        pause(25);
        TASKS.add((p, t) -> {
            if (t == 0) {
                SkillManager.cast(p, 0);
                note("nueva " + id + (first ? " (primera persona)" : ""));
            }
            for (int i = 0; i < at.length; i++) {
                if (t == at[i]) {
                    shot((first ? "n1_" : "n3_") + id + "_" + (char) ('a' + i));
                }
            }
            return t >= at[at.length - 1] + 4;
        });
    }

    /** Tres golpes con la espada invocada: comprueba que sigue en la mano y cuánto sacó cada uno. */
    private static void swings(String id) {
        TASKS.add((p, t) -> {
            if (t % 14 == 2 && t < 44) {
                p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(5.0D)).stream().findFirst()
                        .ifPresent(foe -> {
                            face(p, foe);
                            float before = foe.getHealth();
                            foe.invulnerableTime = 0;
                            p.attack(foe);
                            note(id + ": golpe con " + p.getMainHandItem().getItem() + " = " + (before - foe.getHealth())
                                    + (foe.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN) ? " (lento)" : ""));
                        });
            }
            if (t == 33) {
                shot("n3_" + id + "_golpe");
            }
            return t >= 48;
        });
    }

    /** Abrir una puerta y cruzarla, fotografiado; comprueba que al final se llega al otro lado. */
    private static void gate(Entity[] camera) {
        com.heavenhell.entity.RiftPortalEntity[] portal = new com.heavenhell.entity.RiftPortalEntity[1];
        run(p -> {
            goHome(p);
            p.serverLevel().getEntitiesOfClass(Entity.class, p.getBoundingBox().inflate(60.0D),
                    e -> !(e instanceof ServerPlayer) && e != camera[0]).forEach(Entity::discard);
            become(p, SystemClass.DARK_KNIGHT, subclassOf(SystemClass.DARK_KNIGHT), 30);   // la puerta es de la oscuridad
            p.setItemInHand(InteractionHand.MAIN_HAND, weapon(SystemClass.DARK_KNIGHT));
            AwakeningManager.sync(p);
            camera[0].teleportTo(p.serverLevel(), home.getX() - 4.5D, home.getY() + 1.0D, home.getZ() - 1.5D,
                    java.util.Set.of(), -45.0F, 6.0F);
            camera[0].setYHeadRot(-45.0F);
            portal[0] = com.heavenhell.registry.ModEntities.RIFT_PORTAL.get().create(p.serverLevel());
            portal[0].configure(Faction.DARKNESS, false, -1);
            portal[0].moveTo(home.getX() + 0.5D, home.getY(), home.getZ() + 3.5D, 180.0F, 0.0F);
            p.serverLevel().addFreshEntity(portal[0]);
        });
        pause(60);
        TASKS.add((p, t) -> {
            if (t == 0) {
                portal[0].interact(p, InteractionHand.MAIN_HAND);
            }
            if (t == 10 || t == 18) {
                shot("s_puerta_" + t);
            }
            return t >= 65;
        });
        TASKS.add((p, t) -> {
            if (t == 0) {
                Minecraft.getInstance().options.hideGui = false;   // para que se vea el fundido
                p.teleportTo(home.getX() + 0.5D, home.getY(), home.getZ() + 3.2D);
            }
            if (t == 6 || t == 10) {
                shot("s_puerta_cruce_" + t);
            }
            if (t == 30) {
                Minecraft.getInstance().options.hideGui = true;
                note("puerta: cruzarla lleva a la mazmorra: " + (inRift(p) ? "OK" : "FALLA"));
            }
            return t >= 40;
        });
    }
}
