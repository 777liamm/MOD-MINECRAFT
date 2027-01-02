package com.heavenhell.skill;

import com.heavenhell.entity.ArcaneEntity;
import com.heavenhell.entity.ArcaneEntity.Element;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.S2CSkillAnimPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

/**
 * Animaciones de espada. El servidor solo avisa cuál empieza; el cliente dibuja el cuerpo, la mano
 * y la estela. Los tiempos del servidor (cuándo sale el golpe) están en {@link KnightSkills} y
 * coinciden con los fotogramas clave de {@code SwordAnimDefs}.
 */
public enum SwordAnim {
    ABYSS_SLASH,
    SLASH_FLURRY,
    DARK_EDGE,
    ABYSS_CLEAVE,
    LIGHT_STEP,
    LIGHT_WAVE,
    RADIANT_COUNTER,
    COUNTER_STRIKE,
    FLASH_STRIKE,
    CELESTIAL_BLADE,
    CAST_LANCE,
    BITE,
    BLOOD_STEP,
    CAST_BOLT,
    CAST_GROUND,
    CAST_HOLD,
    CAST_LEAP,
    LANCE_CHARGE,
    LANCE_THROW,
    /** Los mismos cuerpos que los tajos de caballero, sin estela: el arma de maná se dibuja sola. */
    MANA_SLASH,
    MANA_DASH,
    MANA_SLAM,
    /** Caballero despertado: mismos movimientos con estela de acero. */
    KNIGHT_CUT,
    KNIGHT_SPIN,
    KNIGHT_REND,
    DARK_EDGE_PLAIN,
    /** Puertas de grieta: empujarlas y cruzarlas. */
    GATE_PUSH,
    GATE_STEP;

    public static SwordAnim byOrdinal(int ordinal) {
        SwordAnim[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : null;
    }

    /** Avisa a quien lo ve (y al propio jugador) de que empieza la animación. */
    public void play(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new S2CSkillAnimPacket(player.getId(), ordinal(), trailTint(player)));
    }

    /** La estela de un caballero mágico es la de su elemento; -1 deja la propia del movimiento. */
    private static int trailTint(ServerPlayer player) {
        return switch (com.heavenhell.data.ModCapabilities.get(player).getSubclass()) {
            case GALE_KNIGHT -> 3;
            case STORM_KNIGHT -> 4;
            case FLAME_KNIGHT -> 5;
            case FROST_KNIGHT -> 6;
            default -> -1;
        };
    }

    /** Círculo de runas bajo el lanzador mientras dura la preparación del hechizo. */
    public static void glyph(ServerPlayer player, SpellSchool school, int ticks) {
        com.heavenhell.classes.SystemClass type = com.heavenhell.data.ModCapabilities.get(player).getSystemClass();
        if (type == com.heavenhell.classes.SystemClass.BARRIER_MASTER) {      // el maestro de barreras conserva el suyo
            ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                    new com.heavenhell.network.packet.S2CSpellFxPacket(player.getId(), school.ordinal(), ticks));
            return;
        }
        Element element = switch (school) {
            case BLOOD -> Element.BLOOD;
            case SHADOW -> type == com.heavenhell.classes.SystemClass.SOUL_DEVOURER ? Element.SOUL : Element.UMBRA;
            case HOLY -> Element.HOLY;
            default -> Element.STEEL;
        };
        ArcaneEntity.charge(player, element, Math.max(4, ticks - 8));
    }
}
