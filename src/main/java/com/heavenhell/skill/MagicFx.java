package com.heavenhell.skill;

import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.S2CMagicFxPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

/**
 * Efectos de magia por escuela. El servidor solo dice qué pasó (escuela, tipo, dónde, hacia dónde, con qué fuerza) y el
 * cliente (MagicFxClient) decide cómo se ve con las partículas de esa escuela.
 */
public final class MagicFx {

    // escuelas
    public static final int UMBRA = 1;
    public static final int SOUL = 2;
    public static final int HOLY = 3;

    // tipos
    /** Poder que se junta en un punto (la mano) antes de lanzar. */
    public static final int HAND = 0;
    /** Estallido en un punto: esquirlas, humo, corona en el suelo. */
    public static final int BURST = 1;
    /** Columna de fuego en un disco (dir.x = radio, dir.y = altura); se envía cada pocos ticks mientras dura. */
    public static final int PILLAR = 2;
    /** Marca que se enrosca alrededor de un ser (dir.y = altura). */
    public static final int MARK = 3;
    /** Hilo de partículas entre dos puntos (dir = desplazamiento). */
    public static final int BEAM = 4;
    /** Partículas de alrededor que viajan hacia un punto (dir = desplazamiento al destino). */
    public static final int GATHER = 5;
    /** Espiral ascendente (dir.x = radio): curar, bendecir, absorber. */
    public static final int ASCEND = 6;
    /** Onda que se abre por el suelo (dir.x = radio). */
    public static final int WAVE = 7;
    /** Estela corta detrás de algo que se mueve (dir = hacia donde va). */
    public static final int TRAIL = 8;

    private MagicFx() {
    }

    public static void send(ServerLevel level, int school, int kind, Vec3 pos, Vec3 dir, float power) {
        ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() ->
                        new PacketDistributor.TargetPoint(pos.x, pos.y, pos.z, 64.0D, level.dimension())),
                new S2CMagicFxPacket(school, kind, pos.x, pos.y, pos.z, (float) dir.x, (float) dir.y, (float) dir.z, power));
    }

    public static void send(ServerLevel level, int school, int kind, Vec3 pos, float power) {
        send(level, school, kind, pos, Vec3.ZERO, power);
    }
}
