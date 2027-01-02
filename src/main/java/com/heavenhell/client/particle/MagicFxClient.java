package com.heavenhell.client.particle;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.render.magic.SchoolVfx;
import com.heavenhell.skill.MagicFx;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Efectos de magia sin entidad propia: el servidor avisa qué pasó y acá se guardan unos ticks y se dibujan con los
 * mismos sprites que el resto de la magia (ver {@link SchoolVfx}).
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class MagicFxClient {

    private static final List<Fx> ACTIVE = new ArrayList<>();
    private static ClientLevel world;
    private static int counter;

    private static final class Fx {
        final int school;
        final int kind;
        final Vec3 pos;
        final Vec3 dir;
        final float power;
        final int life;
        final int salt;
        int age;

        Fx(int school, int kind, Vec3 pos, Vec3 dir, float power, int life, int salt) {
            this.school = school;
            this.kind = kind;
            this.pos = pos;
            this.dir = dir;
            this.power = power;
            this.life = life;
            this.salt = salt;
        }
    }

    private MagicFxClient() {
    }

    public static void handle(int school, int kind, double x, double y, double z, float dx, float dy, float dz, float power) {
        int life = switch (kind) {
            case MagicFx.ASCEND -> 26;
            case MagicFx.WAVE -> 16;
            case MagicFx.MARK -> 22;
            case MagicFx.BURST -> 22;
            case MagicFx.GATHER -> 14;
            case MagicFx.BEAM -> 12;
            case MagicFx.SIGIL -> Math.max(4, Math.min(100, (int) dy + 6));
            case MagicFx.ERUPT -> 26;
            case MagicFx.SHOCK -> 30;
            case MagicFx.SWEEP -> 15;
            case MagicFx.LANE -> Math.max(3, (int) (power * 40.0F));
            case MagicFx.FEATHERS -> 46;
            case MagicFx.CLEAVE -> 16;
            case MagicFx.ARC -> 22;
            case MagicFx.PILLAR -> 14;
            case MagicFx.BAR -> 15;
            default -> 10;
        };
        ACTIVE.add(new Fx(school, kind, new Vec3(x, y, z), new Vec3(dx, dy, dz), Math.max(0.0F, Math.min(1.0F, power)),
                life, ++counter));
        if (ACTIVE.size() > 120) {
            ACTIVE.remove(0);
        }
        if (kind == MagicFx.CLEAVE) {
            MagicShake.add(x, y, z, 0.35F + 0.6F * power);
        } else if (kind == MagicFx.BURST && power >= 0.3F) {
            MagicShake.add(x, y, z, 0.18F + 0.4F * power);
        } else if (kind == MagicFx.SHOCK) {
            MagicShake.add(x, y, z, 0.8F);
        } else if (kind == MagicFx.ERUPT) {
            MagicShake.add(x, y, z, 0.3F);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.isPaused()) {
            return;
        }
        if (mc.level != world) {
            world = mc.level;
            ACTIVE.clear();
        }
        ACTIVE.removeIf(fx -> ++fx.age >= fx.life);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Camera camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (Fx fx : ACTIVE) {
            pose.pushPose();
            pose.translate(fx.pos.x - eye.x, fx.pos.y - eye.y, fx.pos.z - eye.z);
            SchoolVfx.loose(fx.school, fx.kind, fx.age + event.getPartialTick(), fx.life, fx.power, fx.dir, fx.salt, pose,
                    buffers, camera.rotation(), camera);
            pose.popPose();
        }
        buffers.endBatch();
    }
}
