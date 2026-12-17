package com.heavenhell.skill;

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
    LANCE_THROW;

    public static SwordAnim byOrdinal(int ordinal) {
        SwordAnim[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : null;
    }

    /** Avisa a quien lo ve (y al propio jugador) de que empieza la animación. */
    public void play(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new S2CSkillAnimPacket(player.getId(), ordinal()));
    }

    /** Círculo de runas bajo el lanzador mientras dura la preparación del hechizo. */
    /** Onomatopeya en el aire en el punto de impacto (ver ImpactFxClient.WORDS) con el color de la escuela. */
    public static void impactWord(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at, int word, SpellSchool school) {
        ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() ->
                        new PacketDistributor.TargetPoint(at.x, at.y, at.z, 64.0D, level.dimension())),
                new com.heavenhell.network.packet.S2CImpactFxPacket((float) at.x, (float) at.y, (float) at.z, word, school.ordinal()));
    }

    public static void glyph(ServerPlayer player, SpellSchool school, int ticks) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new com.heavenhell.network.packet.S2CSpellFxPacket(player.getId(), school.ordinal(), ticks));
    }
}
