package com.heavenhell.progression;

import com.heavenhell.config.HHConfig;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.faction.Faction;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.NotificationStyle;
import com.heavenhell.skill.SkillManager;
import com.heavenhell.network.packet.S2CLevelUpPacket;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.network.packet.S2CXpGainPacket;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

/**
 * Reglas de niveles, experiencia y atributos. Todo se decide en el servidor:
 * el cliente solo envía intenciones (gastar un punto) y recibe el resultado.
 */
public final class Progression {

    public static final int POINTS_PER_LEVEL = 3;
    public static final int INITIAL_POINTS = 3;
    public static final int MAX_ATTRIBUTE = 100;

    private static final UUID ID_STRENGTH = UUID.fromString("5d0f1c10-7a31-4e58-9a10-6e7b00000001");
    private static final UUID ID_AGILITY_MOVE = UUID.fromString("5d0f1c10-7a31-4e58-9a10-6e7b00000002");
    private static final UUID ID_AGILITY_ATTACK = UUID.fromString("5d0f1c10-7a31-4e58-9a10-6e7b00000003");
    private static final UUID ID_VITALITY = UUID.fromString("5d0f1c10-7a31-4e58-9a10-6e7b00000004");
    private static final UUID ID_SPIRIT = UUID.fromString("5d0f1c10-7a31-4e58-9a10-6e7b00000005");
    private static final UUID ID_WILL_ARMOR = UUID.fromString("5d0f1c10-7a31-4e58-9a10-6e7b00000006");
    private static final UUID ID_WILL_KNOCKBACK = UUID.fromString("5d0f1c10-7a31-4e58-9a10-6e7b00000007");

    private Progression() {
    }

    // ------------------------------------------------------------------ fórmulas (puras, también las usa el cliente)

    /** XP necesaria para pasar de este nivel al siguiente. */
    public static int xpForLevel(int level) {
        int n = Math.max(0, level - 1);
        return 100 + 40 * n + 6 * n * n;
    }

    /** Etapa del Sistema (1..5) según el nivel. */
    public static int stageForLevel(int level) {
        if (level >= 80) {
            return 5;
        }
        if (level >= 50) {
            return 4;
        }
        if (level >= 25) {
            return 3;
        }
        if (level >= 10) {
            return 2;
        }
        return 1;
    }

    /** La Luz favorece lo defensivo (Vitalidad, Voluntad) y la Oscuridad lo ofensivo (Fuerza, Agilidad): +10 %. */
    public static double affinity(Faction faction, SystemAttribute attribute) {
        if (faction == Faction.LIGHT && (attribute == SystemAttribute.VITALITY || attribute == SystemAttribute.WILL)) {
            return 1.10D;
        }
        if (faction == Faction.DARKNESS && (attribute == SystemAttribute.STRENGTH || attribute == SystemAttribute.AGILITY)) {
            return 1.10D;
        }
        return 1.0D;
    }

    /**
     * Efectos que da un atributo con ese valor, en el orden en que los muestra el texto del atributo:
     * Fuerza [daño], Agilidad [% velocidad, % vel. ataque], Vitalidad [vida], Espíritu [suerte, % XP, % daño mágico],
     * Voluntad [armadura, % resistencia al empuje].
     */
    public static double[] effects(Faction faction, SystemAttribute attribute, int value) {
        double a = affinity(faction, attribute);
        return switch (attribute) {
            case STRENGTH -> new double[]{0.25D * value * a};
            case AGILITY -> new double[]{0.25D * value * a, 0.3D * value * a};
            case VITALITY -> new double[]{0.6D * value * a};
            case SPIRIT -> new double[]{0.25D * value, 1.0D * value, 100.0D * com.heavenhell.balance.Balance.PER_SPIRIT * value};
            case WILL -> new double[]{0.25D * value * a, Math.min(60.0D, 1.0D * value * a)};
        };
    }

    // ------------------------------------------------------------------ aplicar atributos al jugador

    /** Vuelve a calcular los modificadores del jugador a partir de sus atributos. Se llama en cada sincronización. */
    public static void applyAttributes(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        boolean active = data.getState() == AwakeningState.CHOSEN;
        Faction faction = data.getFaction();

        // Atributo efectivo = puntos gastados + bonos del equipo puesto (arma en mano y objetos de Curios).
        double[] str = active ? effects(faction, SystemAttribute.STRENGTH, effective(player, data, SystemAttribute.STRENGTH)) : new double[]{0.0D};
        double[] agi = active ? effects(faction, SystemAttribute.AGILITY, effective(player, data, SystemAttribute.AGILITY)) : new double[]{0.0D, 0.0D};
        double[] vit = active ? effects(faction, SystemAttribute.VITALITY, effective(player, data, SystemAttribute.VITALITY)) : new double[]{0.0D};
        double[] spi = active ? effects(faction, SystemAttribute.SPIRIT, effective(player, data, SystemAttribute.SPIRIT)) : new double[]{0.0D, 0.0D};
        double[] wil = active ? effects(faction, SystemAttribute.WILL, effective(player, data, SystemAttribute.WILL)) : new double[]{0.0D, 0.0D};

        setModifier(player, Attributes.ATTACK_DAMAGE, ID_STRENGTH, "Heaven&Hell Fuerza", str[0], AttributeModifier.Operation.ADDITION);
        setModifier(player, Attributes.MOVEMENT_SPEED, ID_AGILITY_MOVE, "Heaven&Hell Agilidad", agi[0] / 100.0D, AttributeModifier.Operation.MULTIPLY_BASE);
        setModifier(player, Attributes.ATTACK_SPEED, ID_AGILITY_ATTACK, "Heaven&Hell Agilidad", agi[1] / 100.0D, AttributeModifier.Operation.MULTIPLY_BASE);
        setModifier(player, Attributes.MAX_HEALTH, ID_VITALITY, "Heaven&Hell Vitalidad", vit[0], AttributeModifier.Operation.ADDITION);
        setModifier(player, Attributes.LUCK, ID_SPIRIT, "Heaven&Hell Espíritu", spi[0], AttributeModifier.Operation.ADDITION);
        setModifier(player, Attributes.ARMOR, ID_WILL_ARMOR, "Heaven&Hell Voluntad", wil[0], AttributeModifier.Operation.ADDITION);
        setModifier(player, Attributes.KNOCKBACK_RESISTANCE, ID_WILL_KNOCKBACK, "Heaven&Hell Voluntad", wil[1] / 100.0D, AttributeModifier.Operation.ADDITION);

        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static int effective(ServerPlayer player, PlayerSystemData data, SystemAttribute attribute) {
        return data.getAttribute(attribute) + com.heavenhell.gear.GearBonuses.bonus(player, attribute);
    }

    private static void setModifier(ServerPlayer player, Attribute attribute, UUID id, String name, double value,
                                    AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(id);
        if (Math.abs(value) > 1.0E-9D) {
            instance.addTransientModifier(new AttributeModifier(id, name, value, operation));
        }
    }

    // ------------------------------------------------------------------ experiencia y niveles

    public static int maxLevel() {
        return HHConfig.COMMON.maxLevel.get();
    }

    /** Da experiencia (ya con bonificaciones y multiplicador) y sube de nivel las veces que haga falta. */
    public static void addXp(ServerPlayer player, int baseAmount) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (data.getState() != AwakeningState.CHOSEN || baseAmount <= 0 || data.getLevel() >= maxLevel()) {
            return;
        }
        double spirit = effects(data.getFaction(), SystemAttribute.SPIRIT, data.getAttribute(SystemAttribute.SPIRIT))[1];
        int amount = (int) Math.max(1L, Math.round(baseAmount * HHConfig.COMMON.xpMultiplier.get() * (1.0D + spirit / 100.0D)));

        data.setXp(data.getXp() + amount);
        int oldLevel = data.getLevel();
        int gained = 0;
        int cap = com.heavenhell.trial.Trials.cap(data);
        while (data.getLevel() < Math.min(maxLevel(), cap) && data.getXp() >= xpForLevel(data.getLevel())) {
            data.setXp(data.getXp() - xpForLevel(data.getLevel()));
            data.setLevel(data.getLevel() + 1);
            data.setPoints(data.getPoints() + POINTS_PER_LEVEL);
            gained++;
        }
        if (data.getLevel() >= maxLevel()) {
            data.setXp(0);
        } else if (data.getLevel() >= cap) {
            // Frenado por el juicio: la barra queda llena y esperando.
            data.setXp(Math.min(data.getXp(), xpForLevel(data.getLevel()) - 1));
        }

        ModNetwork.sendTo(player, new S2CXpGainPacket(amount));
        if (gained > 0) {
            onLevelUp(player, data, gained);
            SkillManager.onLevelChanged(player, oldLevel);
        }
        AwakeningManager.sync(player);
        com.heavenhell.trial.Trials.offer(player);
    }

    /** Fija el nivel directamente (comando de administración). Reinicia XP y recalcula puntos para ese nivel. */
    public static void setLevel(ServerPlayer player, int level) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (data.getState() != AwakeningState.CHOSEN) {
            return;
        }
        int oldLevel = data.getLevel();
        int target = Math.max(1, Math.min(level, maxLevel()));
        int spent = 0;
        for (SystemAttribute attribute : SystemAttribute.values()) {
            spent += data.getAttribute(attribute);
        }
        data.setLevel(target);
        data.setXp(0);
        data.setPoints(Math.max(0, INITIAL_POINTS + POINTS_PER_LEVEL * (target - 1) - spent));
        data.setStage(stageForLevel(target));
        data.setTrial(stageForLevel(target) - 1);      // el comando de administración saltea los juicios
        SkillManager.onLevelChanged(player, oldLevel);
        AwakeningManager.sync(player);
    }

    /** Devuelve todos los puntos gastados (comando de reasignación). */
    public static void respec(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (data.getState() != AwakeningState.CHOSEN) {
            return;
        }
        data.setPoints(INITIAL_POINTS + POINTS_PER_LEVEL * (data.getLevel() - 1));
        data.clearAttributes();
        AwakeningManager.sync(player);
    }

    /** Gasta puntos en un atributo. El servidor valida todo; el cliente solo pide. */
    public static boolean spendPoints(ServerPlayer player, SystemAttribute attribute, int requested) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (attribute == null || data.getState() != AwakeningState.CHOSEN || requested <= 0) {
            return false;
        }
        int amount = Math.min(requested, data.getPoints());
        amount = Math.min(amount, MAX_ATTRIBUTE - data.getAttribute(attribute));
        if (amount <= 0) {
            return false;
        }
        data.setPoints(data.getPoints() - amount);
        data.addAttribute(attribute, amount);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                0.6F, data.getFaction() == Faction.LIGHT ? 1.6F : 0.8F);
        AwakeningManager.sync(player);
        return true;
    }

    private static void onLevelUp(ServerPlayer player, PlayerSystemData data, int gained) {
        int oldStage = data.getStage();
        // La etapa no la da el nivel sino el juicio superado.
        int newStage = Math.max(oldStage, data.getTrial() + 1);
        data.setStage(newStage);
        player.setHealth(player.getMaxHealth());

        ServerLevel level = player.serverLevel();
        boolean light = data.getFaction() != Faction.DARKNESS;
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, light ? 1.3F : 0.7F);
        level.playSound(null, player.blockPosition(), light ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 0.8F, light ? 1.4F : 0.5F);
        ParticleOptions particle = light ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME;
        level.sendParticles(particle, player.getX(), player.getY() + 1.0D, player.getZ(), 40, 0.5D, 1.0D, 0.5D, 0.06D);

        ModNetwork.sendTo(player, new S2CLevelUpPacket(data.getLevel(), data.getPoints()));
        if (newStage > oldStage) {
            int style = data.getFaction().noticeStyle();
            ModNetwork.sendTo(player, new S2CNotificationPacket(style, "notification.heavenhell.stage.title", "stage.heavenhell." + newStage));
        }
    }
}
