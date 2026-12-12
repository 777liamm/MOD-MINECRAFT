package com.heavenhell.client;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.gui.SystemOverlay;
import com.heavenhell.client.render.AuraSlashRenderer;
import com.heavenhell.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Eventos del bus del mod (registro) solo en cliente. */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {

    private ClientModEvents() {
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(ModKeybinds.OPEN_SYSTEM);
        event.register(ModKeybinds.OPEN_SKILLS);
        for (net.minecraft.client.KeyMapping key : ModKeybinds.SKILL_SLOTS) {
            event.register(key);
        }
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.AURA_SLASH.get(), AuraSlashRenderer::new);
        event.registerEntityRenderer(ModEntities.BLOOD_LANCE.get(), com.heavenhell.client.render.BloodLanceRenderer::new);
        event.registerEntityRenderer(ModEntities.SPELL_BOLT.get(), com.heavenhell.client.render.SpellBoltRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("system_overlay", new SystemOverlay());
    }
}
