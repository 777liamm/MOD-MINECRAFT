package com.heavenhell.client;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.C2SGlyphPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Dibujo del sello en el aire. Mientras se mantiene la tecla, el mouse no gira la cámara: mueve la mano del
 * personaje y deja un trazo luminoso frente a él. No se abre ninguna pantalla.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class GlyphDraw {

    private static final float MAX_X = 34.0F;
    private static final float MAX_Y = 26.0F;
    private static final double PLANE = 1.3D;

    private static final List<float[]> POINTS = new ArrayList<>();
    private static boolean active;
    private static float lockYaw;
    private static float lockPitch;
    private static float x;
    private static float y;

    private GlyphDraw() {
    }

    private static boolean holding() {
        int slot = ClientCharge.slot();
        return slot >= 0 && "glyph_draw".equals(ClientPlayerData.getEquipped(slot));
    }

    /** Manda el trazo (justo antes de avisar que se soltó la tecla). */
    public static void send() {
        if (!active) {
            return;
        }
        int step = Math.max(1, (POINTS.size() + C2SGlyphPacket.MAX_POINTS - 1) / C2SGlyphPacket.MAX_POINTS);
        List<float[]> kept = new ArrayList<>();
        for (int i = 0; i < POINTS.size(); i += step) {
            kept.add(POINTS.get(i));
        }
        float[] data = new float[kept.size() * 2];
        for (int i = 0; i < kept.size(); i++) {
            data[2 * i] = kept.get(i)[0];
            data[2 * i + 1] = kept.get(i)[1];
        }
        ModNetwork.sendToServer(new C2SGlyphPacket(data));
        active = false;
        POINTS.clear();
    }

    /** Antes de dibujar cada cuadro: lo que el mouse giró se convierte en trazo y la vista vuelve a su lugar. */
    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !holding()) {
            active = false;
            POINTS.clear();
            return;
        }
        if (!active) {
            active = true;
            POINTS.clear();
            x = 0.0F;
            y = 0.0F;
            lockYaw = player.getYRot();
            lockPitch = Mth.clamp(player.getXRot(), -55.0F, 55.0F);
        }
        x = Mth.clamp(x + Mth.wrapDegrees(player.getYRot() - lockYaw), -MAX_X, MAX_X);
        y = Mth.clamp(y + player.getXRot() - lockPitch, -MAX_Y, MAX_Y);
        player.setYRot(lockYaw);
        player.setXRot(lockPitch);
        player.yRotO = lockYaw;
        player.xRotO = lockPitch;
        float[] last = POINTS.isEmpty() ? null : POINTS.get(POINTS.size() - 1);
        if (last == null || Math.hypot(x - last[0], y - last[1]) > 0.7D) {
            if (POINTS.size() < 600) {
                POINTS.add(new float[]{x, y});
            }
        }
    }

    // ------------------------------------------------------------------ la mano

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!active || player == null) {
            return;
        }
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // la mano sigue la punta del trazo
        pose.translate(-0.36F + x / MAX_X * 0.42F, 0.24F - y / MAX_Y * 0.34F, -0.1F);
        // misma colocación que usa el juego para el brazo derecho en primera persona
        pose.translate(0.64000005F, -0.6F, -0.71999997F);
        pose.mulPose(Axis.YP.rotationDegrees(45.0F));
        pose.translate(-1.0F, 3.6F, 3.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(120.0F));
        pose.mulPose(Axis.XP.rotationDegrees(200.0F));
        pose.mulPose(Axis.YP.rotationDegrees(-135.0F));
        pose.translate(5.6F, 0.0F, 0.0F);
        if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
            RenderSystem.setShaderTexture(0, player.getSkinTextureLocation());
            renderer.renderRightHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
        }
        pose.popPose();
    }

    // ------------------------------------------------------------------ el trazo

    private static Vec3 worldPoint(Vec3 eye, float dx, float dy) {
        // plano frente a la vista fijada: las rectas dibujadas se ven rectas
        Vec3 forward = Vec3.directionFromRotation(lockPitch, lockYaw);
        Vec3 right = Vec3.directionFromRotation(0.0F, lockYaw + 90.0F);
        Vec3 up = right.cross(forward).normalize();
        return eye.add(forward.scale(PLANE))
                .add(right.scale(Math.tan(dx * Mth.DEG_TO_RAD) * PLANE))
                .add(up.scale(-Math.tan(dy * Mth.DEG_TO_RAD) * PLANE));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!active || mc.player == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        Vec3 eye = mc.player.getEyePosition(event.getPartialTick());
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        Matrix4f matrix = pose.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(770, 1);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Vec3 view = Vec3.directionFromRotation(lockPitch, lockYaw);
        for (int i = 1; i < POINTS.size(); i++) {
            Vec3 a = worldPoint(eye, POINTS.get(i - 1)[0], POINTS.get(i - 1)[1]);
            Vec3 b = worldPoint(eye, POINTS.get(i)[0], POINTS.get(i)[1]);
            segment(buffer, matrix, a, b, view, 0.022D, 60, 160, 165, 110);
            segment(buffer, matrix, a, b, view, 0.007D, 210, 255, 244, 230);
        }
        Vec3 tip = worldPoint(eye, x, y);
        Vec3 right = Vec3.directionFromRotation(0.0F, lockYaw + 90.0F).scale(0.022D);
        segment(buffer, matrix, tip.subtract(right), tip.add(right), view, 0.022D, 230, 255, 248, 255);
        Tesselator.getInstance().end();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        pose.popPose();
    }

    private static void segment(BufferBuilder buffer, Matrix4f m, Vec3 a, Vec3 b, Vec3 view, double width,
                                int r, int g, int bl, int alpha) {
        Vec3 along = b.subtract(a);
        if (along.lengthSqr() < 1.0E-9D) {
            return;
        }
        Vec3 side = along.cross(view).normalize().scale(width);
        Vec3 cap = along.normalize().scale(width * 0.6D);
        Vec3 s = a.subtract(cap);
        Vec3 e = b.add(cap);
        vertex(buffer, m, s.add(side), r, g, bl, alpha);
        vertex(buffer, m, e.add(side), r, g, bl, alpha);
        vertex(buffer, m, e.subtract(side), r, g, bl, alpha);
        vertex(buffer, m, s.subtract(side), r, g, bl, alpha);
    }

    private static void vertex(BufferBuilder buffer, Matrix4f m, Vec3 p, int r, int g, int b, int a) {
        buffer.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, a).endVertex();
    }
}
