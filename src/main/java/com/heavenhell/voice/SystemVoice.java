package com.heavenhell.voice;

import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.NotificationStyle;
import com.heavenhell.network.packet.S2CNotificationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * La voz del sistema "amigo": Aurea (Luz) y Nyx (Oscuridad). Decide cuándo habla y qué dice;
 * los textos viven en los archivos de idioma (ver {@link VoiceLines}).
 * Solo habla a jugadores que ya eligieron camino.
 */
public final class SystemVoice {

    /** Mensaje pendiente de enviar dentro de N ticks. */
    private static final class Task {
        final UUID player;
        final String event;
        /** Si es > 0, número fijo de variante (por ejemplo, la línea de la presentación); si no, se elige al azar. */
        final int fixedVariant;
        int ticks;

        Task(UUID player, String event, int fixedVariant, int ticks) {
            this.player = player;
            this.event = event;
            this.fixedVariant = fixedVariant;
            this.ticks = ticks;
        }
    }

    private static final int[] INTRO_DELAYS = {90, 210, 330, 470};
    private static final long LOW_HEALTH_COOLDOWN_TICKS = 20L * 60L;
    private static final float LOW_HEALTH_THRESHOLD = 6.0F;

    private static final List<Task> TASKS = new ArrayList<>();
    private static final Map<UUID, Long> LAST_LOW_HEALTH = new HashMap<>();

    private SystemVoice() {
    }

    // ------------------------------------------------------------------ agenda

    /** Presentación: el sistema deja el tono formal y se presenta como amigo (varias líneas, con pausas). */
    public static void scheduleIntro(ServerPlayer player) {
        for (int i = 0; i < VoiceLines.INTRO_LINES; i++) {
            TASKS.add(new Task(player.getUUID(), "intro", i + 1, INTRO_DELAYS[Math.min(i, INTRO_DELAYS.length - 1)]));
        }
    }

    /** Dice dentro de unos ticks una línea al azar del evento indicado (login, respawn, ...). */
    public static void scheduleEvent(ServerPlayer player, String event, int delayTicks) {
        TASKS.add(new Task(player.getUUID(), event, 0, delayTicks));
    }

    /** Se llama cada tick del servidor. */
    public static void tick(MinecraftServer server) {
        if (TASKS.isEmpty()) {
            return;
        }
        Iterator<Task> iterator = TASKS.iterator();
        while (iterator.hasNext()) {
            Task task = iterator.next();
            task.ticks--;
            if (task.ticks > 0) {
                continue;
            }
            iterator.remove();
            ServerPlayer player = server.getPlayerList().getPlayer(task.player);
            if (player != null) {
                deliver(player, task);
            }
        }
    }

    public static void clearAll() {
        TASKS.clear();
        LAST_LOW_HEALTH.clear();
    }

    public static void onLogout(ServerPlayer player) {
        LAST_LOW_HEALTH.remove(player.getUUID());
    }

    // ------------------------------------------------------------------ eventos

    /** Avisa (con cariño o sarcasmo) cuando al jugador le quedan pocos corazones. Con enfriamiento para no molestar. */
    public static void onDamaged(ServerPlayer player, float healthAfterDamage) {
        if (healthAfterDamage <= 0.0F || healthAfterDamage > LOW_HEALTH_THRESHOLD) {
            return;
        }
        long now = player.serverLevel().getGameTime();
        Long last = LAST_LOW_HEALTH.get(player.getUUID());
        if (last != null && now - last < LOW_HEALTH_COOLDOWN_TICKS) {
            return;
        }
        LAST_LOW_HEALTH.put(player.getUUID(), now);
        say(player, "low_health", 0);
    }

    // ------------------------------------------------------------------ envío

    private static void deliver(ServerPlayer player, Task task) {
        say(player, task.event, task.fixedVariant);
    }

    private static void say(ServerPlayer player, String event, int fixedVariant) {
        PlayerSystemData data = ModCapabilities.get(player);
        Faction faction = data.getFaction();
        if (data.getState() != AwakeningState.CHOSEN || !VoiceLines.hasVoice(faction)) {
            return;
        }
        int variant = fixedVariant > 0 ? fixedVariant : 1 + player.getRandom().nextInt(VoiceLines.count(event));
        int style = faction == Faction.LIGHT ? NotificationStyle.VOICE_LIGHT : NotificationStyle.VOICE_DARK;
        ModNetwork.sendTo(player, new S2CNotificationPacket(style,
                VoiceLines.nameKey(faction),
                VoiceLines.lineKey(faction, event, variant),
                player.getGameProfile().getName()));
    }
}
