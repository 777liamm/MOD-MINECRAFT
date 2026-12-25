package com.heavenhell.client.anim;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.skill.SpellSchool;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Círculo de runas que aparece bajo el lanzador mientras prepara un hechizo (uno por escuela). */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class SpellFxClient {

    private static final ResourceLocation GLYPH_BLOOD =
            new ResourceLocation(HeavenHellMod.MODID, "textures/fx/glyph_blood.png");

    private static final ResourceLocation GLYPH_SHADOW =
            new ResourceLocation(HeavenHellMod.MODID, "textures/fx/glyph_shadow.png");
    private static final ResourceLocation GLYPH_HOLY =
            new ResourceLocation(HeavenHellMod.MODID, "textures/fx/glyph_holy.png");
    private static final ResourceLocation GLYPH_ARCANE =
            new ResourceLocation(HeavenHellMod.MODID, "textures/fx/glyph_arcane.png");

    private record Glyph(SpellSchool school, long start, int duration) {
    }

    private static final Map<Integer, Glyph> GLYPHS = new HashMap<>();

    private SpellFxClient() {
    }

    public static void startGlyph(int entityId, int school, int duration) {
        ClientLevel level = Minecraft.getInstance().level;
        SpellSchool[] all = SpellSchool.values();
        if (level == null || school < 0 || school >= all.length) {
            return;
        }
        GLYPHS.put(entityId, new Glyph(all[school], level.getGameTime(), Math.max(6, duration)));
        if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.getId() == entityId) {
            com.heavenhell.client.gui.ScreenFx.trigger(all[school], 480L);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || GLYPHS.isEmpty()) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            GLYPHS.clear();
            return;
        }
        Iterator<Glyph> it = GLYPHS.values().iterator();
        while (it.hasNext()) {
            Glyph glyph = it.next();
            if (level.getGameTime() - glyph.start > glyph.duration + 2) {
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || GLYPHS.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        Matrix4f pose = event.getPoseStack().last().pose();
        float partial = event.getPartialTick();

        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.polygonOffset(-1.0F, -10.0F);
        RenderSystem.enablePolygonOffset();

        for (Map.Entry<Integer, Glyph> entry : GLYPHS.entrySet()) {
            Entity entity = level.getEntity(entry.getKey());
            Glyph glyph = entry.getValue();
            if (entity == null) {
                continue;
            }
            float age = (level.getGameTime() - glyph.start) + partial;
            float appear = Mth.clamp(age / 5.0F, 0.0F, 1.0F);
            float vanish = Mth.clamp((glyph.duration - age) / 6.0F, 0.0F, 1.0F);
            float alpha = appear * vanish;
            if (alpha <= 0.01F) {
                continue;
            }
            float radius = 1.9F * (0.55F + 0.45F * (1.0F - (1.0F - appear) * (1.0F - appear)));
            float angle = age * 0.07F;
            Vec3 pos = entity.getPosition(partial);
            draw(pose, cam, pos, radius, angle, alpha, glyph.school);
        }

        RenderSystem.disablePolygonOffset();
        RenderSystem.polygonOffset(0.0F, 0.0F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void draw(Matrix4f pose, Vec3 cam, Vec3 pos, float radius, float angle, float alpha, SpellSchool school) {
        RenderSystem.setShaderTexture(0, school == SpellSchool.ARCANE ? GLYPH_ARCANE : school == SpellSchool.SHADOW ? GLYPH_SHADOW : school == SpellSchool.HOLY ? GLYPH_HOLY : GLYPH_BLOOD);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double[][] corners = {{-1, -1, 0, 0}, {-1, 1, 0, 1}, {1, 1, 1, 1}, {1, -1, 1, 0}};
        for (double[] c : corners) {
            double lx = c[0] * radius;
            double lz = c[1] * radius;
            double wx = pos.x + lx * cos - lz * sin;
            double wz = pos.z + lx * sin + lz * cos;
            b.vertex(pose, (float) (wx - cam.x), (float) (pos.y + 0.03D - cam.y), (float) (wz - cam.z))
                    .uv((float) c[2], (float) c[3])
                    .color(1.0F, 1.0F, 1.0F, alpha)
                    .endVertex();
        }
        BufferUploader.drawWithShader(b.end());
    }
}
