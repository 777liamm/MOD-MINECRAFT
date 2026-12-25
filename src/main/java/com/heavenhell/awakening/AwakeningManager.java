package com.heavenhell.awakening;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.config.HHConfig;
import com.heavenhell.data.AwakeningSavedData;
import com.heavenhell.data.AwakeningSavedData.Phase;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.progression.Progression;
import com.heavenhell.network.NotificationStyle;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.network.packet.S2COpenChoicePacket;
import com.heavenhell.network.packet.S2CSequencePacket;
import com.heavenhell.network.packet.S2CSyncDataPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lógica del servidor del despertar. Todo se decide aquí: el cliente nunca modifica facción ni etapa.
 *
 * Flujo:
 *  1. Un jugador usa la Llave del Despertar -> {@link #tryStartSequence}.
 *  2. Durante la secuencia (temblor, latidos, rayos) todos los jugadores reciben avisos.
 *  3. Al terminar, todo jugador sin elegir pasa a PENDING y se le abre la elección.
 *  4. Los jugadores que entran después reciben su elección al conectarse.
 *  5. El cliente envía su intención y {@link #handleChoice} la valida y aplica (permanente).
 */
public final class AwakeningManager {

    /** Secuela tras el clímax: el cielo sigue abierto y retumba antes de que aparezca la elección. */
    private static final int AFTERMATH_TICKS = 240;
    private static final int OPEN_DELAY_AFTER_CLIMAX_TICKS = AFTERMATH_TICKS + 20;
    /** Distancia a la que suenan los efectos de la grieta, en la dirección del cielo donde está. */
    private static final double SKY_SOUND_DISTANCE = 24.0D;

    // Estado transitorio de la secuencia en curso (el estado persistente vive en AwakeningSavedData).
    private static boolean sequenceRunning = false;
    private static int sequenceTotal = 0;
    private static int sequenceTick = 0;
    /** -1 si no hay secuela en curso. */
    private static int aftermathTick = -1;

    /** Jugadores a los que hay que abrirles la elección dentro de N ticks. */
    private static final Map<UUID, Integer> OPEN_DELAYS = new HashMap<>();

    private AwakeningManager() {
    }

    // ------------------------------------------------------------------ ciclo de vida

    public static void onServerStarted(MinecraftServer server) {
        resetTransientState();
        AwakeningSavedData data = AwakeningSavedData.get(server);
        // Si el servidor se cerró en medio de la secuencia, se da por cumplida.
        if (data.getPhase() == Phase.SEQUENCE) {
            data.setPhase(Phase.AWAKENED);
            HeavenHellMod.LOGGER.info("La secuencia del despertar quedó interrumpida; se marca el mundo como despertado.");
        }
    }

    public static void onServerStopped() {
        resetTransientState();
    }

    private static void resetTransientState() {
        sequenceRunning = false;
        sequenceTotal = 0;
        sequenceTick = 0;
        aftermathTick = -1;
        OPEN_DELAYS.clear();
    }

    public static void onPlayerLogin(ServerPlayer player) {
        sync(player);

        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        Phase phase = AwakeningSavedData.get(server).getPhase();

        if (phase == Phase.SEQUENCE && sequenceRunning) {
            int remaining = Math.max(1, sequenceTotal - sequenceTick);
            ModNetwork.sendTo(player, new S2CSequencePacket(sequenceTotal, remaining, false));
        } else if (phase == Phase.AWAKENED) {
            ModNetwork.sendTo(player, new S2CSequencePacket(0, 0, true));
            PlayerSystemData data = ModCapabilities.get(player);
            if (data.getState() == AwakeningState.NONE) {
                data.setState(AwakeningState.PENDING);
                sync(player);
            }
            if (data.getState() == AwakeningState.PENDING) {
                OPEN_DELAYS.put(player.getUUID(), HHConfig.COMMON.pendingOpenDelaySeconds.get() * 20);
            }
        }
    }

    public static void onPlayerLogout(ServerPlayer player) {
        OPEN_DELAYS.remove(player.getUUID());
    }

    // ------------------------------------------------------------------ secuencia

    /** @return true si la secuencia empezó; false si el despertar ya ocurrió o está en curso. */
    public static boolean tryStartSequence(MinecraftServer server) {
        AwakeningSavedData data = AwakeningSavedData.get(server);
        if (data.getPhase() != Phase.DORMANT) {
            return false;
        }

        sequenceTotal = HHConfig.COMMON.sequenceDurationSeconds.get() * 20;
        sequenceTick = 0;
        sequenceRunning = true;
        data.setPhase(Phase.SEQUENCE);

        ModNetwork.sendToAll(new S2CSequencePacket(sequenceTotal, sequenceTotal, false));
        notifyAll(server, NotificationStyle.SYSTEM, "notification.heavenhell.omen.title", "notification.heavenhell.omen.body");
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 1.0F, 0.7F);
        }
        HeavenHellMod.LOGGER.info("Secuencia del despertar iniciada ({} ticks).", sequenceTotal);
        return true;
    }

    public static void serverTick(MinecraftServer server) {
        if (sequenceRunning) {
            tickSequence(server);
        }
        if (aftermathTick >= 0) {
            tickAftermath(server);
        }
        if (!OPEN_DELAYS.isEmpty()) {
            tickOpenDelays(server);
        }
    }

    private static void tickSequence(MinecraftServer server) {
        int total = sequenceTotal;
        int t = sequenceTick;
        float progress = total <= 0 ? 1.0F : (float) t / (float) total;
        List<ServerPlayer> players = server.getPlayerList().getPlayers();

        // Latido constante que se acelera hacia el final.
        int heartbeatInterval = progress < 0.5F ? 40 : (progress < 0.8F ? 30 : 20);
        if (t > 0 && t % heartbeatInterval == 0) {
            for (ServerPlayer player : players) {
                player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 1.0F, 0.7F + 0.5F * progress);
            }
        }

        if (t == total / 6) {
            setStorm(server, true);
        }
        riftSounds(server, players, t, total, progress);

        if (t == total / 4) {
            notifyAll(server, NotificationStyle.WARNING, "notification.heavenhell.warn1.title", "notification.heavenhell.warn1.body");
            playAll(players, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.AMBIENT, 0.5F, 0.6F);
        } else if (t == total / 2) {
            notifyAll(server, NotificationStyle.WARNING, "notification.heavenhell.warn2.title", "notification.heavenhell.warn2.body");
            playAll(players, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.8F, 0.5F);
        } else if (t == (total * 3) / 4) {
            notifyAll(server, NotificationStyle.WARNING, "notification.heavenhell.warn3.title", "notification.heavenhell.warn3.body");
            playAll(players, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.AMBIENT, 0.8F, 0.5F);
        }

        // En el último 40% empiezan a caer rayos puramente visuales cerca de cada jugador.
        if (progress >= 0.6F && t % 30 == 0) {
            for (ServerPlayer player : players) {
                spawnVisualLightning(player);
                player.playNotifySound(SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 1.2F, 0.6F + 0.3F * progress);
            }
        }

        sequenceTick++;
        if (sequenceTick >= total) {
            finishSequence(server);
        }
    }

    private static void finishSequence(MinecraftServer server) {
        sequenceRunning = false;
        sequenceTick = 0;

        AwakeningSavedData.get(server).setPhase(Phase.AWAKENED);
        ModNetwork.sendToAll(new S2CSequencePacket(0, 0, true));
        aftermathTick = 0;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.playNotifySound(SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 3.0F, 0.5F);
            player.playNotifySound(SoundEvents.END_PORTAL_SPAWN, SoundSource.AMBIENT, 0.7F, 0.8F);
            playSky(player, SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 0.5F);
            playSky(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 4.0F, 0.5F);
            spawnVisualLightning(player);
            spawnVisualLightning(player);
            markPending(player);
        }
        HeavenHellMod.LOGGER.info("Secuencia del despertar completada.");
    }

    /**
     * Sonidos del desgarro, emitidos desde la dirección del cielo donde está la grieta:
     * primero el tajo, luego crujidos que se aceleran mientras se extiende y se abre, y gruñidos graves.
     */
    private static void riftSounds(MinecraftServer server, List<ServerPlayer> players, int t, int total, float progress) {
        if (t == (int) (total * 0.05F)) {
            // El tajo.
            for (ServerPlayer player : players) {
                playSky(player, SoundEvents.PLAYER_ATTACK_SWEEP, 4.0F, 0.5F);
                playSky(player, SoundEvents.TRIDENT_THUNDER, 4.0F, 0.6F);
                playSky(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 3.0F, 0.6F);
            }
            return;
        }
        if (progress < 0.05F) {
            return;
        }

        // Crujidos de cristal y amatista mientras el cielo se rasga; cada vez más seguidos.
        int interval = Math.max(5, (int) (22.0F - 17.0F * progress));
        if (t % interval == 0) {
            for (ServerPlayer player : players) {
                float pitch = 0.45F + player.getRandom().nextFloat() * 0.35F;
                playSky(player, t % (interval * 2) == 0 ? SoundEvents.DEEPSLATE_BREAK : SoundEvents.STONE_BREAK,
                        2.4F + 1.2F * progress, pitch);
            }
        }
        // Zumbido grave de la abertura que sube de tono.
        if (t % 50 == 0) {
            for (ServerPlayer player : players) {
                playSky(player, SoundEvents.PORTAL_AMBIENT, 3.5F, 0.5F + 0.5F * progress);
            }
        }
        // Los grandes desgarros.
        if (t == (int) (total * 0.30F) || t == (int) (total * 0.55F) || t == (int) (total * 0.75F) || t == (int) (total * 0.90F)) {
            for (ServerPlayer player : players) {
                playSky(player, SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 0.45F + 0.2F * progress);
                playSky(player, SoundEvents.LIGHTNING_BOLT_THUNDER, 4.0F, 0.5F);
            }
        }
        if (t == (int) (total * 0.45F) || t == (int) (total * 0.82F)) {
            for (ServerPlayer player : players) {
                playSky(player, SoundEvents.WITHER_AMBIENT, 4.0F, 0.5F);
            }
        }
    }

    /** La secuela: el cielo queda abierto, retumba y se va calmando antes de la elección. */
    private static void tickAftermath(MinecraftServer server) {
        int t = aftermathTick;
        List<ServerPlayer> players = server.getPlayerList().getPlayers();

        if (t == 30) {
            for (ServerPlayer player : players) {
                playSky(player, SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 0.6F);
            }
        } else if (t == 70) {
            notifyAll(server, NotificationStyle.SYSTEM, "notification.heavenhell.awakened.title", "notification.heavenhell.awakened.body");
            for (ServerPlayer player : players) {
                playSky(player, SoundEvents.BELL_RESONATE, 4.0F, 0.5F);
            }
        } else if (t == 120) {
            for (ServerPlayer player : players) {
                playSky(player, SoundEvents.TRIDENT_THUNDER, 3.0F, 0.5F);
                playSky(player, SoundEvents.PORTAL_AMBIENT, 4.0F, 0.6F);
            }
        } else if (t == 170) {
            for (ServerPlayer player : players) {
                playSky(player, SoundEvents.BEACON_AMBIENT, 4.0F, 0.6F);
            }
        }
        if (t % 40 == 20) {
            for (ServerPlayer player : players) {
                playSky(player, SoundEvents.DEEPSLATE_BREAK, 2.4F, 0.5F + player.getRandom().nextFloat() * 0.3F);
            }
        }
        // Rayos que se van espaciando.
        if (t < 150 && t % 45 == 15) {
            for (ServerPlayer player : players) {
                spawnVisualLightning(player);
            }
        }

        aftermathTick++;
        if (aftermathTick >= AFTERMATH_TICKS) {
            aftermathTick = -1;
            setStorm(server, false);
        }
    }

    /** Sonido que viene de la dirección del cielo donde está la grieta (solo lo oye ese jugador). */
    private static void playSky(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        Vec3 pos = player.position().add(SkyRift.DIRECTION.scale(SKY_SOUND_DISTANCE));
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
                SoundSource.AMBIENT, pos.x, pos.y, pos.z, volume, pitch, player.serverLevel().random.nextLong()));
    }

    /** Tormenta eléctrica (o cielo despejado) en el Overworld. Respeta la opción changeWeather. */
    private static void setStorm(MinecraftServer server, boolean storm) {
        if (!HHConfig.COMMON.changeWeather.get()) {
            return;
        }
        ServerLevel overworld = server.overworld();
        if (storm) {
            overworld.setWeatherParameters(0, sequenceTotal + 600, true, true);
        } else {
            overworld.setWeatherParameters(6000, 0, false, false);
        }
    }

    private static void markPending(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (data.getState() == AwakeningState.NONE) {
            data.setState(AwakeningState.PENDING);
            sync(player);
        }
        if (data.getState() == AwakeningState.PENDING) {
            OPEN_DELAYS.put(player.getUUID(), OPEN_DELAY_AFTER_CLIMAX_TICKS);
        }
    }

    private static void tickOpenDelays(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Integer>> iterator = OPEN_DELAYS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            int left = entry.getValue() - 1;
            if (left > 0) {
                entry.setValue(left);
                continue;
            }
            iterator.remove();

            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player != null && ModCapabilities.get(player).getState() == AwakeningState.PENDING) {
                ModNetwork.sendTo(player, new S2CNotificationPacket(NotificationStyle.SYSTEM,
                        "notification.heavenhell.choose.title", "notification.heavenhell.choose.body"));
                ModNetwork.sendTo(player, new S2COpenChoicePacket());
            }
        }
    }

    // ------------------------------------------------------------------ elección

    /** Valida y aplica la elección de un jugador. Es permanente: solo se acepta desde PENDING. */
    public static void handleChoice(ServerPlayer player, Faction faction) {
        if (faction == Faction.NONE) {
            HeavenHellMod.LOGGER.warn("{} envió una facción inválida: {}", player.getGameProfile().getName(), faction);
            return;
        }

        PlayerSystemData data = ModCapabilities.get(player);
        if (data.getState() != AwakeningState.PENDING) {
            HeavenHellMod.LOGGER.warn("{} intentó elegir facción sin tener una elección pendiente (estado {}).",
                    player.getGameProfile().getName(), data.getState());
            return;
        }

        data.setFaction(faction);
        data.setState(AwakeningState.CHOSEN);
        data.startProgression();
        data.setSystemClass(com.heavenhell.classes.SystemClass.NONE);
        data.clearEquipped();
        OPEN_DELAYS.remove(player.getUUID());
        sync(player);

        playChoiceEffects(player, faction);

        int style = faction.noticeStyle();
        String factionKey = faction == Faction.LIGHT ? "light" : faction == Faction.DARKNESS ? "dark" : "awakened";
        ModNetwork.sendTo(player, new S2CNotificationPacket(style,
                "notification.heavenhell.chosen." + factionKey + ".title",
                "notification.heavenhell.chosen." + factionKey + ".body"));
        ModNetwork.sendTo(player, new S2CNotificationPacket(style,
                "notification.heavenhell.stage.title", "stage.heavenhell.1"));

        MinecraftServer server = player.getServer();
        if (server != null && HHConfig.COMMON.announceAwakening.get()) {
            for (ServerPlayer other : server.getPlayerList().getPlayers()) {
                if (other != player) {
                    ModNetwork.sendTo(other, new S2CNotificationPacket(NotificationStyle.SYSTEM,
                            "notification.heavenhell.someone.title", ""));
                }
            }
        }
        HeavenHellMod.LOGGER.info("{} eligió el camino: {}", player.getGameProfile().getName(), faction);
    }

    private static void playChoiceEffects(ServerPlayer player, Faction faction) {
        ServerLevel level = player.serverLevel();
        if (faction == Faction.LIGHT) {
            player.playNotifySound(SoundEvents.BEACON_ACTIVATE, SoundSource.MASTER, 1.0F, 1.2F);
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, 1.0F, 0.8F);
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 80, 0.5D, 1.0D, 0.5D, 0.08D);
        } else if (faction == Faction.AWAKENED) {
            player.playNotifySound(SoundEvents.BEACON_POWER_SELECT, SoundSource.MASTER, 1.0F, 1.1F);
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, 1.0F, 0.9F);
            level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.5D, player.getZ(), 120, 0.6D, 1.0D, 0.6D, 0.6D);
        } else {
            player.playNotifySound(SoundEvents.ENDER_DRAGON_GROWL, SoundSource.MASTER, 0.7F, 0.8F);
            player.playNotifySound(SoundEvents.BLAZE_SHOOT, SoundSource.MASTER, 1.0F, 0.6F);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.0D, player.getZ(), 80, 0.5D, 1.0D, 0.5D, 0.08D);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1.0D, player.getZ(), 30, 0.5D, 1.0D, 0.5D, 0.03D);
        }
    }

    // ------------------------------------------------------------------ administración / pruebas

    /** Abre la elección a un jugador (para pruebas). No funciona si ya eligió. */
    public static boolean adminOpenChoice(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (data.getState() == AwakeningState.CHOSEN) {
            return false;
        }
        data.setState(AwakeningState.PENDING);
        sync(player);
        ModNetwork.sendTo(player, new S2COpenChoicePacket());
        return true;
    }

    /** Devuelve a un jugador al estado inicial (para pruebas). Si el mundo ya despertó, vuelve a poder elegir. */
    public static void adminResetPlayer(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        data.reset();
        OPEN_DELAYS.remove(player.getUUID());

        MinecraftServer server = player.getServer();
        if (server != null && AwakeningSavedData.get(server).getPhase() == Phase.AWAKENED) {
            data.setState(AwakeningState.PENDING);
            OPEN_DELAYS.put(player.getUUID(), 20);
        }
        sync(player);
    }

    /** Fuerza una facción sin pasar por la elección (para pruebas). */
    public static void adminSetFaction(ServerPlayer player, Faction faction) {
        PlayerSystemData data = ModCapabilities.get(player);
        data.setFaction(faction);
        data.setState(AwakeningState.CHOSEN);
        data.startProgression();
        data.setSystemClass(com.heavenhell.classes.SystemClass.NONE);
        data.clearEquipped();
        OPEN_DELAYS.remove(player.getUUID());
        sync(player);
    }

    /** Devuelve el mundo al estado previo al despertar (la llave vuelve a funcionar). */
    public static void adminResetWorld(MinecraftServer server) {
        sequenceRunning = false;
        sequenceTick = 0;
        aftermathTick = -1;
        AwakeningSavedData.get(server).setPhase(Phase.DORMANT);
        ModNetwork.sendToAll(new S2CSequencePacket(0, 0, false));
        setStorm(server, false);
    }

    public static Phase getPhase(MinecraftServer server) {
        return AwakeningSavedData.get(server).getPhase();
    }

    // ------------------------------------------------------------------ utilidades

    public static void sync(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        Progression.applyAttributes(player);
        ModNetwork.sendTo(player, new S2CSyncDataPacket(data));
        com.heavenhell.skill.SkillManager.sendState(player);
    }

    private static void notifyAll(MinecraftServer server, int style, String titleKey, String bodyKey) {
        ModNetwork.sendToAll(new S2CNotificationPacket(style, titleKey, bodyKey));
    }

    private static void playAll(List<ServerPlayer> players, SoundEvent sound, SoundSource source, float volume, float pitch) {
        for (ServerPlayer player : players) {
            player.playNotifySound(sound, source, volume, pitch);
        }
    }

    /** Rayo sin daño ni fuego, solo para el espectáculo. Solo cae si el jugador está a cielo abierto. */
    private static void spawnVisualLightning(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (!level.canSeeSky(player.blockPosition())) {
            return;
        }
        double angle = level.random.nextDouble() * Math.PI * 2.0D;
        double distance = 12.0D + level.random.nextDouble() * 12.0D;
        BlockPos target = BlockPos.containing(
                player.getX() + Math.cos(angle) * distance,
                player.getY(),
                player.getZ() + Math.sin(angle) * distance);
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, target);

        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) {
            return;
        }
        bolt.moveTo(Vec3.atBottomCenterOf(top));
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
    }
}
