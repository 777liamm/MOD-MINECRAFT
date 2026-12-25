package com.heavenhell.title;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.faction.Faction;

/**
 * Escalera de títulos. Cada título pide un nivel y además condiciones de camino: misiones cumplidas y victorias
 * contra Abadón. El último título lleva el nombre de la clase (Rey Demonio de la Sangre, Arcángel de la Espada...),
 * así que en un servidor no hay dos "Reyes Demonio" iguales.
 */
public final class TitleLadder {

    public static final int MAX_RANK = 6;

    /** Nivel, misiones cumplidas, Abadones derrotados y puntos de atributo que da cada rango (índice 1..6). */
    private static final int[] LEVEL = {0, 1, 10, 25, 50, 75, 100};
    private static final int[] MISSIONS = {0, 0, 3, 8, 15, 30, 50};
    private static final int[] ABADDON = {0, 0, 0, 0, 1, 3, 5};
    private static final int[] POINTS = {0, 0, 2, 3, 5, 8, 12};

    private TitleLadder() {
    }

    public static int level(int rank) {
        return LEVEL[clamp(rank)];
    }

    public static int missions(int rank) {
        return MISSIONS[clamp(rank)];
    }

    public static int abaddon(int rank) {
        return ABADDON[clamp(rank)];
    }

    public static int points(int rank) {
        return POINTS[clamp(rank)];
    }

    private static int clamp(int rank) {
        return Math.max(1, Math.min(MAX_RANK, rank));
    }

    /** Clave de traducción del título de ese rango para esa facción y clase. */
    public static String nameKey(int rank, Faction faction, SystemClass systemClass) {
        int r = clamp(rank);
        if (r == 5) {
            return "title." + HeavenHellMod.MODID + ".rank.5." + (faction == Faction.LIGHT ? "light" : faction == Faction.DARKNESS ? "dark" : "awakened");
        }
        if (r == 6) {
            return "title." + HeavenHellMod.MODID + ".final." + systemClass.getId();
        }
        return "title." + HeavenHellMod.MODID + ".rank." + r;
    }
}
