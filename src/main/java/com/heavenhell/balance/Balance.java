package com.heavenhell.balance;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.config.HHConfig;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.progression.SystemAttribute;
import com.heavenhell.skill.SkillManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Un solo lugar para el equilibrio del daño: la magia crece con el nivel y el Espíritu (la espada ya crece con la
 * Fuerza) y entre jugadores las habilidades pegan menos para que un duelo no termine de un golpe.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class Balance {

    public static final double PER_LEVEL = 0.02D;
    public static final double PER_SPIRIT = 0.006D;

    private Balance() {
    }

    /** Multiplicador del daño mágico de un jugador. */
    public static double magicPower(PlayerSystemData data) {
        double bonus = PER_LEVEL * Math.max(0, data.getLevel() - 1) + PER_SPIRIT * data.getAttribute(SystemAttribute.SPIRIT);
        return 1.0D + bonus * share(data.getSystemClass());
    }

    /** Cuánto del crecimiento le toca a cada clase: las que ya escalan por otro lado no lo cobran dos veces. */
    private static double share(SystemClass cls) {
        return switch (cls) {
            case DARK_KNIGHT, DIVINE_KNIGHT, KNIGHT -> 0.0D;   // sus técnicas ya usan el daño del arma
            case VAMPIRE -> 0.5D;                              // la sangre ya crece con la vida máxima
            default -> 1.0D;
        };
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player == event.getEntity()) {
            return;
        }
        PlayerSystemData data = ModCapabilities.get(player);
        if (!SkillManager.isActive(data)) {
            return;
        }
        boolean magic = event.getSource().is(DamageTypes.INDIRECT_MAGIC);
        if (magic) {
            event.setAmount((float) (event.getAmount() * magicPower(data)));
        }
        // Duelos: todo lo mágico y cualquier golpe de un despertado se reduce contra otro jugador.
        if (event.getEntity() instanceof ServerPlayer) {
            event.setAmount((float) (event.getAmount() * HHConfig.COMMON.pvpDamage.get()));
        }
    }
}
