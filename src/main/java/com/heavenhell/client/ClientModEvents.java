package com.heavenhell.client;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.gui.SystemOverlay;
import com.heavenhell.client.model.AbyssLocustModel;
import com.heavenhell.client.model.ModModelLayers;
import com.heavenhell.client.model.RiftLarvaModel;
import com.heavenhell.client.model.RiftWatcherModel;
import com.heavenhell.client.model.StoneCreeperModel;
import com.heavenhell.client.render.AuraSlashRenderer;
import com.heavenhell.client.render.RiftMobRenderer;
import com.heavenhell.entity.mob.AbyssLocustEntity;
import com.heavenhell.entity.mob.RiftLarvaEntity;
import com.heavenhell.entity.mob.RiftWatcherEntity;
import com.heavenhell.entity.mob.StoneCreeperEntity;
import net.minecraft.resources.ResourceLocation;
import com.heavenhell.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Eventos del bus del mod (registro) solo en cliente. */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {

    private ClientModEvents() {
    }

    /** Los huevos de la gente del Otro Mundo se pintan como los de Minecraft: cáscara y motas. */
    @SubscribeEvent
    public static void onItemColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Item event) {
        com.heavenhell.registry.ModItems.peopleEggs().forEach((kind, egg) -> {
            int[] colors = eggColors(kind);
            event.register((stack, layer) -> colors[layer == 0 ? 0 : 1], egg.get());
        });
    }

    private static int[] eggColors(com.heavenhell.visit.VisitorKind kind) {
        return switch (kind) {
            case VESPERA -> new int[]{0x2A1420, 0xC8283C};
            case MALAKAR -> new int[]{0x3A2030, 0xD8B070};
            case AURELIO -> new int[]{0xC9CDD8, 0x2D4F9A};
            case ILSE -> new int[]{0xEDE6D8, 0x7C5BB0};
            case LIGHT_SMITH -> new int[]{0xD9C9A8, 0xB5651D};
            case LIGHT_MERCHANT -> new int[]{0xD9C9A8, 0x2E8B57};
            case LIGHT_CAPTAIN -> new int[]{0xD9C9A8, 0xC9A227};
            case DARK_SMITH -> new int[]{0x1D1A2A, 0xB5651D};
            case DARK_MERCHANT -> new int[]{0x1D1A2A, 0x2E8B57};
            case DARK_CAPTAIN -> new int[]{0x1D1A2A, 0x8A1F2D};
        };
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(com.heavenhell.client.anim.CastPose::register);
        event.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(
                com.heavenhell.registry.ModItems.SKILL_GRIMOIRE.get(),
                new net.minecraft.resources.ResourceLocation(HeavenHellMod.MODID, "school"),
                (stack, level, entity, seed) -> com.heavenhell.item.SkillGrimoireItem.schoolIndex(stack)));
        event.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(
                com.heavenhell.registry.ModItems.CONJURED_BLADE.get(),
                new net.minecraft.resources.ResourceLocation(HeavenHellMod.MODID, "element"),
                (stack, level, entity, seed) -> com.heavenhell.item.ConjuredBladeItem.element(stack) / 10.0F));
    }

    @SubscribeEvent
    public static void onAddLayers(net.minecraftforge.client.event.EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> renderer = event.getSkin(skin);
            if (renderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer players) {
                players.addLayer(new com.heavenhell.client.render.FormLayer(players));
                players.addLayer(new AuraClient.Layer(players));
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(ModKeybinds.OPEN_SYSTEM);
        event.register(ModKeybinds.OPEN_SKILLS);
        event.register(ModKeybinds.TRANSFORM);
        for (net.minecraft.client.KeyMapping key : ModKeybinds.SKILL_SLOTS) {
            event.register(key);
        }
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.AURA_SLASH.get(), AuraSlashRenderer::new);
        event.registerEntityRenderer(ModEntities.RIFT_PORTAL.get(), com.heavenhell.client.render.RiftPortalRenderer::new);
        event.registerEntityRenderer(ModEntities.SHADOW_RITE.get(), com.heavenhell.client.render.ShadowRiteRenderer::new);
        event.registerEntityRenderer(ModEntities.BLOOD_LANCE.get(), com.heavenhell.client.render.BloodLanceRenderer::new);
        event.registerEntityRenderer(ModEntities.SPELL_BOLT.get(), com.heavenhell.client.render.SpellBoltRenderer::new);
        event.registerEntityRenderer(ModEntities.MOB_SPELL.get(), com.heavenhell.client.render.MobSpellRenderer::new);
        event.registerEntityRenderer(ModEntities.ARCANE.get(), com.heavenhell.client.render.ArcaneRenderer::new);
        event.registerEntityRenderer(ModEntities.SPIRIT_BLADE.get(), com.heavenhell.client.render.SpiritBladeRenderer::new);
        event.registerEntityRenderer(ModEntities.BARRIER.get(), com.heavenhell.client.render.BarrierRenderer::new);
        event.registerEntityRenderer(ModEntities.SPELL_FORM.get(), com.heavenhell.client.render.SpellFormRenderer::new);
        event.registerEntityRenderer(ModEntities.RIFT_LARVA.get(), ctx -> new RiftMobRenderer<RiftLarvaEntity, RiftLarvaModel>(
                ctx, new RiftLarvaModel(ctx.bakeLayer(ModModelLayers.RIFT_LARVA)), 0.3F, tex("rift_larva"), tex("rift_larva_glow")));
        event.registerEntityRenderer(ModEntities.RIFT_WATCHER.get(), ctx -> new RiftMobRenderer<RiftWatcherEntity, RiftWatcherModel>(
                ctx, new RiftWatcherModel(ctx.bakeLayer(ModModelLayers.RIFT_WATCHER)), 0.3F, tex("rift_watcher"), tex("rift_watcher_glow")));
        event.registerEntityRenderer(ModEntities.SERAPH_LANCER.get(), ctx -> new com.heavenhell.client.render.RiftCreatureRenderer<>(ctx, "seraph_lancer", 0.8F, 0.6F));
        event.registerEntityRenderer(ModEntities.BLIND_ARCHER.get(), ctx -> new com.heavenhell.client.render.RiftCreatureRenderer<>(ctx, "blind_archer", 0.85F, 0.5F));
        event.registerEntityRenderer(ModEntities.OFANIM.get(), ctx -> new com.heavenhell.client.render.RiftCreatureRenderer<>(ctx, "ofanim", 1.0F, 0.9F));
        event.registerEntityRenderer(ModEntities.ABYSS_GLUTTON.get(), ctx -> new com.heavenhell.client.render.RiftCreatureRenderer<>(ctx, "abyss_glutton", 0.85F, 0.8F));
        event.registerEntityRenderer(ModEntities.FROST_STALKER.get(), ctx -> new com.heavenhell.client.render.RiftCreatureRenderer<>(ctx, "frost_stalker", 0.85F, 0.5F));
        event.registerEntityRenderer(ModEntities.LICH.get(), ctx -> new com.heavenhell.client.render.RiftCreatureRenderer<>(ctx, "lich", 0.9F, 0.5F));
        event.registerEntityRenderer(ModEntities.STONE_CREEPER.get(), ctx -> new RiftMobRenderer<StoneCreeperEntity, StoneCreeperModel>(
                ctx, new StoneCreeperModel(ctx.bakeLayer(ModModelLayers.STONE_CREEPER)), 0.6F, tex("stone_creeper"), tex("stone_creeper_glow")));
        event.registerEntityRenderer(ModEntities.SHADOW_SOLDIER.get(), ctx -> new com.heavenhell.client.render.ShadowSoldierRenderer(
                ctx, new net.minecraft.client.model.HumanoidModel<>(ctx.bakeLayer(ModModelLayers.SHADOW_SOLDIER))));
        event.registerEntityRenderer(ModEntities.SHADOW_HOUND.get(), ctx -> new com.heavenhell.client.render.ShadowBeastRenderer(ctx,
                new com.heavenhell.client.model.ShadowHoundModel(ctx.bakeLayer(ModModelLayers.SHADOW_HOUND)), "shadow_hound", 0.5F, 1.0F, false));
        event.registerEntityRenderer(ModEntities.SHADOW_BRUTE.get(), ctx -> new com.heavenhell.client.render.ShadowBeastRenderer(ctx,
                new com.heavenhell.client.model.ShadowBruteModel(ctx.bakeLayer(ModModelLayers.SHADOW_BRUTE)), "shadow_brute", 1.2F, 1.0F, false));
        event.registerEntityRenderer(ModEntities.SHADOW_WASP.get(), ctx -> new com.heavenhell.client.render.ShadowBeastRenderer(ctx,
                new com.heavenhell.client.model.ShadowWaspModel(ctx.bakeLayer(ModModelLayers.SHADOW_WASP)), "shadow_wasp", 0.3F, 1.0F, true));
        event.registerEntityRenderer(ModEntities.HERALD.get(), ctx -> new com.heavenhell.client.render.HeraldRenderer(
                ctx, new com.heavenhell.client.model.HeraldModel(ctx.bakeLayer(ModModelLayers.HERALD))));
        event.registerEntityRenderer(ModEntities.ABADDON.get(), com.heavenhell.client.render.AbaddonRenderer::new);
        event.registerEntityRenderer(ModEntities.VISITOR.get(), com.heavenhell.client.render.VisitorRenderer::new);
        event.registerEntityRenderer(ModEntities.ABYSS_LOCUST.get(), ctx -> new RiftMobRenderer<AbyssLocustEntity, AbyssLocustModel>(
                ctx, new AbyssLocustModel(ctx.bakeLayer(ModModelLayers.ABYSS_LOCUST)), 0.2F, tex("abyss_locust"), tex("abyss_locust_glow"), 1.3F));
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(HeavenHellMod.MODID, "textures/entity/" + name + ".png");
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModModelLayers.RIFT_LARVA, RiftLarvaModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.RIFT_WATCHER, RiftWatcherModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.STONE_CREEPER, StoneCreeperModel::createBodyLayer);
        event.registerLayerDefinition(com.heavenhell.client.model.VisitorModel.layer(com.heavenhell.visit.VisitorKind.VESPERA),
                com.heavenhell.client.model.VisitorParts::vespera);
        event.registerLayerDefinition(com.heavenhell.client.model.VisitorModel.layer(com.heavenhell.visit.VisitorKind.MALAKAR),
                com.heavenhell.client.model.VisitorParts::malakar);
        event.registerLayerDefinition(com.heavenhell.client.model.VisitorModel.layer(com.heavenhell.visit.VisitorKind.AURELIO),
                com.heavenhell.client.model.VisitorParts::aurelio);
        event.registerLayerDefinition(com.heavenhell.client.model.VisitorModel.layer(com.heavenhell.visit.VisitorKind.ILSE),
                com.heavenhell.client.model.VisitorParts::ilse);
        event.registerLayerDefinition(com.heavenhell.client.model.VisitorModel.layer(com.heavenhell.visit.VisitorKind.LIGHT_SMITH),
                com.heavenhell.client.model.VisitorParts::light_smith);
        event.registerLayerDefinition(com.heavenhell.client.model.VisitorModel.layer(com.heavenhell.visit.VisitorKind.LIGHT_MERCHANT),
                com.heavenhell.client.model.VisitorParts::light_merchant);
        event.registerLayerDefinition(com.heavenhell.client.model.VisitorModel.layer(com.heavenhell.visit.VisitorKind.LIGHT_CAPTAIN),
                com.heavenhell.client.model.VisitorParts::light_captain);
        event.registerLayerDefinition(com.heavenhell.client.model.VisitorModel.layer(com.heavenhell.visit.VisitorKind.DARK_SMITH),
                com.heavenhell.client.model.VisitorParts::dark_smith);
        event.registerLayerDefinition(com.heavenhell.client.model.VisitorModel.layer(com.heavenhell.visit.VisitorKind.DARK_MERCHANT),
                com.heavenhell.client.model.VisitorParts::dark_merchant);
        event.registerLayerDefinition(com.heavenhell.client.model.VisitorModel.layer(com.heavenhell.visit.VisitorKind.DARK_CAPTAIN),
                com.heavenhell.client.model.VisitorParts::dark_captain);
        event.registerLayerDefinition(ModModelLayers.HERALD, com.heavenhell.client.model.HeraldModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.ABYSS_LOCUST, AbyssLocustModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.SHADOW_SOLDIER, com.heavenhell.client.model.ShadowSoldierLayer::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.SHADOW_HOUND, com.heavenhell.client.model.ShadowHoundModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.BLOOD_LANCE, com.heavenhell.client.model.BloodLanceModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.SHADOW_BRUTE, com.heavenhell.client.model.ShadowBruteModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.SHADOW_WASP, com.heavenhell.client.model.ShadowWaspModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("system_overlay", new SystemOverlay());
    }
}
