package com.heavenhell.client.anim;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.skill.SpellSchool;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Onomatopeyas en el aire, como en las viñetas: "¡ZAS!", "¡PUM!"... Aparecen con un golpe de escala, se inclinan,
 * suben un poco y se desvanecen. El color es el de la escuela de magia que pegó.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class ImpactFxClient {

    public static final String[] WORDS = {"¡ZAS!", "¡PUM!", "¡CRASH!", "¡TAJ!"};
    private static final int LIFE = 24;

    private record Pop(Vec3 pos, String word, SpellSchool school, long start, float tilt) {
    }

    private static final List<Pop> POPS = new ArrayList<>();

    private ImpactFxClient() {
    }

    public static void pop(float x, float y, float z, int word, int school) {
        ClientLevel level = Minecraft.getInstance().level;
        SpellSchool[] all = SpellSchool.values();
        if (level == null || school < 0 || school >= all.length) {
            return;
        }
        String text = WORDS[Mth.clamp(word, 0, WORDS.length - 1)];
        float tilt = (level.random.nextFloat() - 0.5F) * 30.0F;
        POPS.add(new Pop(new Vec3(x, y, z), text, all[school], level.getGameTime(), tilt));
        if (POPS.size() > 24) {
            POPS.remove(0);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || POPS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            POPS.clear();
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        PoseStack stack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Font font = mc.font;
        float partial = event.getPartialTick();

        POPS.removeIf(p -> level.getGameTime() - p.start > LIFE);
        for (Pop pop : POPS) {
            float age = (level.getGameTime() - pop.start) + partial;
            float punch = age < 3.0F ? 0.45F + 0.8F * (age / 3.0F) : age < 7.0F ? 1.25F - 0.25F * ((age - 3.0F) / 4.0F) : 1.0F;
            float rise = 0.75F * (1.0F - (1.0F - Mth.clamp(age / LIFE, 0.0F, 1.0F)) * (1.0F - Mth.clamp(age / LIFE, 0.0F, 1.0F)));
            float fade = Mth.clamp((LIFE - age) / 7.0F, 0.0F, 1.0F);
            int alpha = Math.max(10, (int) (255 * fade));
            int rgb = pop.school.light & 0xFFFFFF;
            Component text = Component.literal(pop.word).withStyle(Style.EMPTY.withBold(true));
            float width = font.width(text);

            stack.pushPose();
            stack.translate(pop.pos.x - cam.x, pop.pos.y - cam.y + 0.6D + rise, pop.pos.z - cam.z);
            stack.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            stack.mulPose(Axis.ZP.rotationDegrees(pop.tilt));
            float s = 0.09F * punch;
            stack.scale(-s, -s, s);
            Matrix4f pose = stack.last().pose();
            int outline = (alpha << 24);
            // Contorno negro grueso (ocho desplazamientos) y el color de la escuela encima.
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (dx != 0 || dy != 0) {
                        font.drawInBatch(text, -width / 2.0F + dx * 1.2F, -4.0F + dy * 1.2F, outline, false, pose, buffers,
                                Font.DisplayMode.SEE_THROUGH, 0, 15728880);
                    }
                }
            }
            stack.translate(0.0F, 0.0F, -0.02F);
            font.drawInBatch(text, -width / 2.0F, -4.0F, (alpha << 24) | rgb, false, stack.last().pose(), buffers,
                    Font.DisplayMode.SEE_THROUGH, 0, 15728880);
            stack.popPose();
        }
        buffers.endBatch();
    }
}
