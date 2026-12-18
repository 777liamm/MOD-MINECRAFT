package com.heavenhell.client.particle;

import com.heavenhell.HeavenHellMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sacudida de cámara de los hechizos grandes, más fuerte cuanto más cerca ocurre. */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class MagicShake {

    private static float shake;

    private MagicShake() {
    }

    public static void add(double x, double y, double z, float amp) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer == null || mc.gameRenderer.getMainCamera() == null) {
            return;
        }
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        double dist = cam.distanceTo(new Vec3(x, y, z));
        float att = Mth.clamp(1.0F - (float) dist / 24.0F, 0.0F, 1.0F);
        shake = Math.max(shake, amp * att);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            shake *= 0.85F;
            if (shake < 0.01F) {
                shake = 0.0F;
            }
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (shake <= 0.0F) {
            return;
        }
        double t = Util.getMillis() / 50.0D;
        event.setRoll(event.getRoll() + (float) (Math.sin(t * 2.5D) * shake * 1.8D));
        event.setPitch(event.getPitch() + (float) (Math.sin(t * 3.1D + 1.0D) * shake * 1.4D));
        event.setYaw(event.getYaw() + (float) (Math.sin(t * 2.0D + 2.0D) * shake * 0.9D));
    }
}
