package com.heavenhell.skill;

/** Estado transitorio (no se guarda) de las habilidades de un jugador: maná, enfriamientos y efectos activos. */
public final class PlayerSkillState {

    /** La habilidad ya explicó por qué no se pudo usar (no mostrar el aviso genérico). */
    boolean customRefusal;
    /** Santo: Penitencia acumulada (decae 1 por segundo) y cuándo se actualizó. Mago divino: último hechizo. */
    float penance;
    long penanceTime;
    long lastSpell;
    /** Santo: escudo de dolor activo hasta. */
    long consecrateUntil;
    /** Habilidad de carga en curso: ranura (-1 = ninguna), tick en que empezó, id y entidad asociada. */
    public int chargeSlot = -1;
    public long chargeStart;
    public String chargeSkill = "";
    public int chargeEntity = -1;
    public double mana = -1.0D;
    public final long[] cooldownEnd = new long[SkillManager.SLOTS];
    public long globalCooldownEnd;

    // Caballero oscuro
    public int auraStacks;
    public long auraExpire;
    public long edgeUntil;

    // Caballero divino
    public int momentum;
    public long momentumExpire;
    public long counterUntil;

    // Maestro de armas: última arma usada, cambios encadenados y guardia.
    String lastWeapon = "";
    long lastWeaponTime;
    int comboStacks;
    long guardUntil;

    // Caballero: guardia de desvío y filo rúnico.
    long parryUntil;
    long runeUntil;
    /** Golpes dados con la espada invocada (el tercero suelta su efecto). */
    int bladeHits;

    /** Maestro de barreras: trazo dibujado (pares x, y en grados), recibido antes de soltar la tecla. */
    public float[] glyph;

    // Último valor enviado al cliente (para no repetir paquetes).
    public int sentMana = -1;
    public int sentStacks = -1;

    /** Cargas visibles del pasivo de la clase (0..5). */
    public int visibleStacks(long now, boolean darkKnight) {
        if (darkKnight) {
            return auraExpire >= now ? auraStacks : 0;
        }
        return momentumExpire >= now ? momentum : 0;
    }
}
