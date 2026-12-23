package com.heavenhell.dungeon;

import java.util.ArrayList;
import java.util.List;

/**
 * La forma de la mazmorra, sin nada de Minecraft: qué celdas quedan huecas y dónde va cada cosa.
 * Coordenadas relativas: x a los costados, y = 0 a la altura de la entrada, z hacia adelante.
 *
 * <p>Recorrido: antesala redonda, escalera que baja torciendo, caverna con un puente sobre el vacío,
 * rotonda central, dos alas (cripta al oeste, galería de trampas al este) cuyos sellos abren la procesión
 * que sube hasta la cámara del jefe.</p>
 */
public final class DungeonLayout {

    public record Pos(int x, int y, int z) {
    }

    /** Trampa rúnica del suelo: entra en erupción cada {@code PERIOD} ticks, desfasada {@code offset}. */
    public record Trap(int x, int y, int z, int offset) {
    }

    // ---- puntos de interés
    public static final Pos START = new Pos(0, 0, -2);
    public static final Pos AFTER_BRIDGE = new Pos(0, -6, 61);
    public static final Pos HUB = new Pos(0, -6, 80);
    public static final Pos WEST_ROOM = new Pos(-44, -6, 90);
    public static final Pos EAST_ROOM = new Pos(44, -6, 89);
    public static final Pos WEST_SEAL = new Pos(-51, -5, 90);
    public static final Pos EAST_SEAL = new Pos(44, -5, 94);
    public static final Pos EAST_CHEST = new Pos(50, -6, 89);
    public static final Pos ARENA = new Pos(0, 0, 133);

    public static final int ARENA_RADIUS = 20;

    private DungeonLayout() {
    }

    public static List<Trap> traps() {
        List<Trap> traps = new ArrayList<>();
        // Galería del este: hay que leer el ritmo para cruzar.
        int[][] east = {{20, 80}, {24, 76}, {24, 72}, {28, 68}, {32, 67}, {32, 69}, {36, 68}, {40, 72}, {40, 76}};
        for (int i = 0; i < east.length; i++) {
            traps.add(new Trap(east[i][0], -6, east[i][1], i * 13));
        }
        // La procesión hacia el jefe.
        traps.add(new Trap(-2, -6, 97, 0));
        traps.add(new Trap(2, -6, 97, 30));
        traps.add(new Trap(0, -6, 102, 15));
        traps.add(new Trap(-2, -5, 106, 45));
        traps.add(new Trap(2, -5, 106, 5));
        return traps;
    }
}
