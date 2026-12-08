package com.heavenhell.voice;

import com.heavenhell.faction.Faction;

import java.util.Map;

/**
 * Claves de los textos del sistema "amigo" de cada facción (Aurea para la Luz, Nyx para la Oscuridad).
 * Los textos están en los archivos de idioma; aquí solo se define cuántas variantes hay de cada evento.
 * Si se agregan o quitan variantes en el idioma, hay que actualizar también este conteo.
 * <p>
 * Clave de texto: voice.heavenhell.&lt;light|dark&gt;.&lt;evento&gt;.&lt;n&gt; (n desde 1).
 * Nombre del sistema: voice.heavenhell.&lt;light|dark&gt;.name
 */
public final class VoiceLines {

    /** Líneas de presentación que se dicen, en orden, justo después de elegir camino. */
    public static final int INTRO_LINES = 4;

    private static final Map<String, Integer> COUNTS = Map.of(
            "login", 4,
            "respawn", 5,
            "low_health", 4,
            "status", 4
    );

    private VoiceLines() {
    }

    public static int count(String event) {
        return COUNTS.getOrDefault(event, 1);
    }

    public static boolean hasVoice(Faction faction) {
        return faction == Faction.LIGHT || faction == Faction.DARKNESS;
    }

    public static String factionKey(Faction faction) {
        return faction == Faction.LIGHT ? "light" : "dark";
    }

    public static String nameKey(Faction faction) {
        return "voice.heavenhell." + factionKey(faction) + ".name";
    }

    public static String lineKey(Faction faction, String event, int n) {
        return "voice.heavenhell." + factionKey(faction) + "." + event + "." + n;
    }
}
