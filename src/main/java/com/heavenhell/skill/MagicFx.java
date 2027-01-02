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
    public static final int STEEL = 4;
    public static final int BLOOD = 5;
    public static final int ABYSS = 6;
    public static final int AURA = 7;
    public static final int WIND = 8;
    public static final int STORM = 9;
    public static final int FLAME = 10;
    public static final int ARCANE = 11;
    public static final int FROST = 12;
    public static final int TIDE = 13;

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
    /** Aviso en el suelo que se llena (dir.x = radio, dir.y = ticks hasta el golpe). */
    public static final int SIGIL = 9;
    /** Columna que revienta desde el suelo (dir.x = radio, dir.y = altura). */
    public static final int ERUPT = 10;
    /** Onda de choque con lenguas y grietas (dir.x = radio). */
    public static final int SHOCK = 11;
    /** Barrido circular alrededor del que ataca (dir.x = radio). */
    public static final int SWEEP = 12;
    /** Carril que avisa una embestida (dir = hasta dónde, power = ticks / 40). */
    public static final int LANE = 13;
    /** Plumas que se desprenden y caen (dir.x = radio, power = cantidad). */
    public static final int FEATHERS = 14;
    /** El golpe de un tajo sobre alguien (dir = hacia donde iba el corte, power = tamaño). */
    public static final int CLEAVE = 15;
    /** Rayo quebrado entre dos puntos (dir = desplazamiento). */
    public static final int ARC = 16;
    /** Barrote macizo de energía entre dos puntos (dir = desplazamiento). */
    public static final int BAR = 17;

    private MagicFx() {
    }

    public static void send(ServerLevel level, int school, int kind, Vec3 pos, Vec3 dir, float power) {
        ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() ->
                        new PacketDistributor.TargetPoint(pos.x, pos.y, pos.z, 64.0D, level.dimension())),
                new S2CMagicFxPacket(school, kind, pos.x, pos.y, pos.z, (float) dir.x, (float) dir.y, (float) dir.z, power));
    }

    /** Aviso en el suelo que dura hasta que cae el golpe. */
    public static void sigil(ServerLevel level, int school, Vec3 pos, double radius, int ticks) {
        send(level, school, SIGIL, pos, new Vec3(radius, ticks, 0.0D), 0.5F);
    }

    public static void erupt(ServerLevel level, int school, Vec3 pos, double radius, double height) {
        send(level, school, ERUPT, pos, new Vec3(radius, height, 0.0D), 0.8F);
    }

    public static void shock(ServerLevel level, int school, Vec3 pos, double radius) {
        send(level, school, SHOCK, pos, new Vec3(radius, 0.0D, 0.0D), 1.0F);
    }

    public static void sweep(ServerLevel level, int school, Vec3 pos, double radius) {
        send(level, school, SWEEP, pos, new Vec3(radius, 0.0D, 0.0D), 0.8F);
    }

    public static void lane(ServerLevel level, int school, Vec3 from, Vec3 span, int ticks) {
        send(level, school, LANE, from, span, ticks / 40.0F);
    }

    public static void feathers(ServerLevel level, int school, Vec3 pos, double radius, float amount) {
        send(level, school, FEATHERS, pos, new Vec3(radius, 0.0D, 0.0D), amount);
    }

    /** La escuela que corresponde al bando del jugador (los despertados pelean con acero). */
    public static int school(com.heavenhell.data.PlayerSystemData data) {
        return switch (data.getFaction()) {
            case LIGHT -> HOLY;
            case DARKNESS -> UMBRA;
            default -> STEEL;
        };
    }

    /** Onda que se abre por el suelo hasta `radius`. */
    public static void wave(ServerLevel level, int school, Vec3 pos, double radius) {
        send(level, school, WAVE, pos, new Vec3(radius, 0.0D, 0.0D), 0.6F);
    }

    public static void burst(ServerLevel level, int school, Vec3 pos, float power) {
        send(level, school, BURST, pos, Vec3.ZERO, power);
    }

    /** Energía que sube en espiral alrededor de alguien. */
    public static void ascend(ServerLevel level, int school, Vec3 pos, double radius) {
        send(level, school, ASCEND, pos, new Vec3(radius, 0.0D, 0.0D), 0.6F);
    }

    public static void send(ServerLevel level, int school, int kind, Vec3 pos, float power) {
        send(level, school, kind, pos, Vec3.ZERO, power);
    }
}
