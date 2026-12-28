package com.heavenhell.settlement;

import com.heavenhell.faction.Faction;

/**
 * Los asentamientos del Otro Mundo. {@code dx}/{@code dz} es dónde se levanta respecto del punto en que se abrió la
 * grieta (Luz al este, Oscuridad al oeste) y {@code x0}/{@code z0} la esquina de la plantilla respecto de su centro.
 */
public enum SettlementType {
    SANTUARIO("santuario_luz", Faction.LIGHT, 320, 0, -27, -30, true),
    ATALAYA("atalaya_luz", Faction.LIGHT, 170, 160, -7, -8, false),
    SANTUARIO_MENOR("santuario_menor", Faction.LIGHT, 150, -180, -9, -9, false),
    BASTION("bastion_oscuro", Faction.DARKNESS, -320, 0, -29, -30, true),
    CAMPAMENTO("campamento_oscuro", Faction.DARKNESS, -170, 160, -11, -11, false),
    ALTAR("altar_oscuro", Faction.DARKNESS, -150, -180, -9, -9, false);

    public final String template;
    public final Faction faction;
    public final int dx;
    public final int dz;
    public final int x0;
    public final int z0;
    public final boolean capital;

    SettlementType(String template, Faction faction, int dx, int dz, int x0, int z0, boolean capital) {
        this.template = template;
        this.faction = faction;
        this.dx = dx;
        this.dz = dz;
        this.x0 = x0;
        this.z0 = z0;
        this.capital = capital;
    }
}
