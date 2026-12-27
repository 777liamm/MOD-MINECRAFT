package com.heavenhell.config;

import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.List;

/**
 * Configuración del mod.
 * <ul>
 *   <li>COMMON: valores de juego/balance (en un servidor dedicado se lee de config/heavenhell-common.toml).</li>
 *   <li>CLIENT: preferencias locales del jugador (notificaciones, temblor de cámara, overlay).</li>
 * </ul>
 */
public final class HHConfig {

    public static final Common COMMON;
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final Client CLIENT;
    public static final ForgeConfigSpec CLIENT_SPEC;

    static {
        Pair<Common, ForgeConfigSpec> common = new ForgeConfigSpec.Builder().configure(Common::new);
        COMMON = common.getLeft();
        COMMON_SPEC = common.getRight();

        Pair<Client, ForgeConfigSpec> client = new ForgeConfigSpec.Builder().configure(Client::new);
        CLIENT = client.getLeft();
        CLIENT_SPEC = client.getRight();
    }

    private HHConfig() {
    }

    public static final class Common {
        public final ForgeConfigSpec.IntValue sequenceDurationSeconds;
        public final ForgeConfigSpec.IntValue pendingOpenDelaySeconds;
        public final ForgeConfigSpec.BooleanValue announceAwakening;
        public final ForgeConfigSpec.BooleanValue changeWeather;
        public final ForgeConfigSpec.IntValue maxLevel;
        public final ForgeConfigSpec.DoubleValue xpMultiplier;
        public final ForgeConfigSpec.DoubleValue soulLossOnDeath;
        public final ForgeConfigSpec.DoubleValue keyLootChance;
        public final ForgeConfigSpec.BooleanValue veilEnabled;
        public final ForgeConfigSpec.DoubleValue veilPhysicalDamage;
        public final ForgeConfigSpec.DoubleValue pvpDamage;
        public final ForgeConfigSpec.IntValue netherTitleRank;
        public final ForgeConfigSpec.IntValue endTitleRank;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> keyLootTables;

        private static final List<String> DEFAULT_LOOT_TABLES = List.of(
                "minecraft:chests/simple_dungeon",
                "minecraft:chests/abandoned_mineshaft",
                "minecraft:chests/stronghold_corridor",
                "minecraft:chests/stronghold_crossing",
                "minecraft:chests/stronghold_library",
                "minecraft:chests/ancient_city",
                "minecraft:chests/desert_pyramid",
                "minecraft:chests/jungle_temple",
                "minecraft:chests/woodland_mansion",
                "minecraft:chests/bastion_treasure",
                "minecraft:chests/nether_bridge",
                "minecraft:chests/end_city_treasure",
                "minecraft:chests/buried_treasure",
                "minecraft:chests/shipwreck_treasure",
                "minecraft:chests/underwater_ruin_big"
        );

        Common(ForgeConfigSpec.Builder builder) {
            builder.push("awakening");

            sequenceDurationSeconds = builder
                    .comment("Duración (en segundos) del desgarro del cielo, desde que se usa la llave hasta el clímax. Después vienen unos 12 segundos más de secuela antes de que todos puedan elegir.")
                    .defineInRange("sequenceDurationSeconds", 75, 20, 300);

            pendingOpenDelaySeconds = builder
                    .comment("Segundos que esperan los jugadores que entran al servidor (con el despertar ya ocurrido) antes de que se les abra la elección.")
                    .defineInRange("pendingOpenDelaySeconds", 4, 0, 60);

            announceAwakening = builder
                    .comment("Si es true, cuando un jugador elige su camino el resto recibe un aviso de [SISTEMA] (sin revelar la facción).")
                    .define("announceAwakening", true);

            maxLevel = builder
                    .comment("Nivel máximo del Sistema.")
                    .defineInRange("maxLevel", 100, 10, 200);

            xpMultiplier = builder
                    .comment("Multiplicador de la experiencia del Sistema que se gana al matar enemigos y minar minerales.")
                    .defineInRange("xpMultiplier", 1.0D, 0.1D, 10.0D);

            soulLossOnDeath = builder
                    .comment("Fracción de las almas del Devoraalmas que se pierde al morir (0.20 = 20%). Configurable por servidor.")
                    .defineInRange("soulLossOnDeath", 0.20D, 0.0D, 1.0D);

            changeWeather = builder
                    .comment("Si es true, durante el despertar se desata una tormenta eléctrica en el Overworld y luego despeja.")
                    .define("changeWeather", true);

            builder.pop();

            builder.push("magic");

            pvpDamage = builder
                    .comment("Fraccion del daño entre jugadores despertados (0.6 = 60 %). Evita duelos de un solo golpe.")
                    .defineInRange("pvpDamage", 0.60D, 0.1D, 1.0D);

            veilEnabled = builder
                    .comment("Las criaturas del Otro Mundo reciben menos daño de golpes y armas sin maná.")
                    .define("plainDamagePenalty", true);

            veilPhysicalDamage = builder
                    .comment("Fraccion del daño que hace un golpe sin maná contra ellas (0.5 = la mitad).")
                    .defineInRange("plainWeaponDamage", 0.50D, 0.0D, 1.0D);

            netherTitleRank = builder
                    .comment("Rango de titulo para cruzar al Nether despues del despertar (2 = nivel 10 y 3 misiones). 0 = sin sello.")
                    .defineInRange("netherTitleRank", 2, 0, 6);

            endTitleRank = builder
                    .comment("Rango de titulo para cruzar al End despues del despertar (3 = nivel 25 y 8 misiones). 0 = sin sello.")
                    .defineInRange("endTitleRank", 3, 0, 6);

            builder.pop();

            builder.push("awakeningKey");

            keyLootChance = builder
                    .comment("Probabilidad (0.0 a 1.0) de que cada cofre de las tablas de botín indicadas contenga una Llave del Despertar.")
                    .defineInRange("keyLootChance", 0.10D, 0.0D, 1.0D);

            keyLootTables = builder
                    .comment("Tablas de botín (cofres) en las que puede aparecer la Llave del Despertar.")
                    .defineListAllowEmpty("keyLootTables", DEFAULT_LOOT_TABLES, o -> o instanceof String);

            builder.pop();
        }
    }

    public static final class Client {
        public final ForgeConfigSpec.BooleanValue notificationsEnabled;
        public final ForgeConfigSpec.IntValue notificationSeconds;
        public final ForgeConfigSpec.IntValue maxVisibleNotifications;
        public final ForgeConfigSpec.BooleanValue cameraShakeEnabled;
        public final ForgeConfigSpec.DoubleValue cameraShakeIntensity;
        public final ForgeConfigSpec.BooleanValue awakeningOverlayEnabled;
        public final ForgeConfigSpec.BooleanValue skyEffectsEnabled;
        public final ForgeConfigSpec.BooleanValue persistentRift;
        public final ForgeConfigSpec.BooleanValue hudEnabled;

        Client(ForgeConfigSpec.Builder builder) {
            builder.push("notifications");

            notificationsEnabled = builder
                    .comment("Mostrar las ventanas [SISTEMA] en pantalla.")
                    .define("notificationsEnabled", true);

            notificationSeconds = builder
                    .comment("Segundos que permanece visible cada notificación.")
                    .defineInRange("notificationSeconds", 5, 2, 15);

            maxVisibleNotifications = builder
                    .comment("Máximo de notificaciones visibles a la vez.")
                    .defineInRange("maxVisibleNotifications", 3, 1, 6);

            builder.pop();

            builder.push("awakeningEffects");

            cameraShakeEnabled = builder
                    .comment("Activar el temblor de cámara durante la secuencia del despertar.")
                    .define("cameraShakeEnabled", true);

            cameraShakeIntensity = builder
                    .comment("Intensidad del temblor de cámara (1.0 = normal, 0.0 = sin temblor).")
                    .defineInRange("cameraShakeIntensity", 1.0D, 0.0D, 1.5D);

            awakeningOverlayEnabled = builder
                    .comment("Mostrar el oscurecimiento de bordes y el destello de la secuencia del despertar (desactívalo si eres sensible a los destellos).")
                    .define("awakeningOverlayEnabled", true);

            skyEffectsEnabled = builder
                    .comment("Dibujar el portal, el color del cielo y los rayos de luz durante el despertar (desactívalo si tu equipo va justo).")
                    .define("skyEffectsEnabled", true);

            hudEnabled = builder
                    .comment("Mostrar en pantalla tu nivel, tu experiencia y los puntos sin gastar.")
                    .define("hudEnabled", true);

            persistentRift = builder
                    .comment("Dejar una grieta tenue en el cielo del Overworld después del despertar.")
                    .define("persistentRift", true);

            builder.pop();
        }
    }
}
