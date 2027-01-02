package com.heavenhell.skill;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Dominio: las clases que no aprenden leyendo ganan sus técnicas peleando a su manera. Los caballeros con espada,
 * la valquiria y el maestro de armas con su arma, el vampiro mordiendo, el monarca y el devorador con sus muertes.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class Mastery {

    private Mastery() {
    }

    /** Maestría con la espada: los caballeros pegan un 20 % más; los magos, un 10 % menos. */
    public static double sword(SystemClass cls) {
        return switch (cls) {
            case KNIGHT, DARK_KNIGHT, DIVINE_KNIGHT -> 1.2D;
            case MAGE, DARK_MAGE, DIVINE_MAGE -> 0.9D;
            default -> 1.0D;
        };
    }

    public static void add(ServerPlayer player, int amount) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (data.getSystemClass() == SystemClass.NONE || Skill.readsTomes(data.getSystemClass())) {
            return;
        }
        java.util.Set<String> before = SkillManager.available(data);
        data.setFeats(data.getFeats() + amount);
        SkillManager.announceNew(player, before);
        AwakeningManager.sync(player);
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Enemy) || !(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        var id = ForgeRegistries.ITEMS.getKey(held.getItem());
        boolean mod = id != null && HeavenHellMod.MODID.equals(id.getNamespace());
        boolean counts = switch (ModCapabilities.get(player).getSystemClass()) {
            case KNIGHT, DARK_KNIGHT, DIVINE_KNIGHT -> held.getItem() instanceof SwordItem || mod;
            case WEAPON_MASTER, VALKYRIE -> held.getItem() instanceof SwordItem || held.getItem() instanceof AxeItem || mod;
            case SHADOW_MONARCH, SOUL_DEVOURER -> true;
            default -> false;       // el vampiro gana dominio mordiendo
        };
        if (counts) {
            add(player, event.getEntity().getMaxHealth() >= 100.0F ? 5 : 1);
        }
    }
}
