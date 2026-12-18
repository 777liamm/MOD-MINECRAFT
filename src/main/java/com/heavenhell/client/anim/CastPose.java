package com.heavenhell.client.anim;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.skill.SwordAnim;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.AnimationFormat;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Poses de conjuro en tercera persona (brazos y torso) con Player Animator.
 * <p>
 * Las poses se construyen aquí mismo, en grados, con cuatro cosas por pose: brazo derecho, brazo izquierdo, torso y
 * la curva de cada tramo. Todas parten y terminan en reposo para que el cambio al movimiento normal no se note.
 * Brazo derecho: roll positivo = hacia afuera. Brazo izquierdo: roll negativo = hacia afuera.
 * Pitch negativo = hacia adelante y arriba (-90 horizontal, -180 recto arriba).
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class CastPose {

    private static final ResourceLocation LAYER = new ResourceLocation(HeavenHellMod.MODID, "cast_pose");
    private static final Map<SwordAnim, KeyframeAnimation> POSES = new EnumMap<>(SwordAnim.class);
    /** Poses en bucle que hay que soltar si el servidor nunca avisa del final (jugador muerto, carga cancelada). */
    private static final Map<Integer, Integer> LOOPING = new HashMap<>();
    private static final int MAX_LOOP_TICKS = 175;

    private CastPose() {
    }

    // ------------------------------------------------------------------ registro

    /** Se llama una vez en el arranque del cliente. */
    public static void register() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 42, player -> new ModifierLayer<>());
        POSES.put(SwordAnim.LANCE_CHARGE, charge());
        POSES.put(SwordAnim.LANCE_THROW, thrust(0, 3, 5, 16, true));
        POSES.put(SwordAnim.CAST_LANCE, thrust(8, 14, 16, 28, false));
        POSES.put(SwordAnim.CAST_BOLT, bolt());
        POSES.put(SwordAnim.CAST_GROUND, slam());
        POSES.put(SwordAnim.CAST_HOLD, openHands());
        POSES.put(SwordAnim.CAST_LEAP, leap());
    }

    // ------------------------------------------------------------------ control

    public static void play(int entityId, SwordAnim anim) {
        KeyframeAnimation pose = anim == null ? null : POSES.get(anim);
        if (pose == null) {
            return;
        }
        ModifierLayer<IAnimation> layer = layerOf(entityId);
        if (layer == null) {
            return;
        }
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(anim == SwordAnim.LANCE_THROW ? 2 : 5, Ease.OUTCUBIC),
                new KeyframeAnimationPlayer(pose));
        if (pose.isInfinite) {
            LOOPING.put(entityId, 0);
        } else {
            LOOPING.remove(entityId);
        }
    }

    public static void stop(int entityId) {
        LOOPING.remove(entityId);
        ModifierLayer<IAnimation> layer = layerOf(entityId);
        if (layer != null && layer.isActive()) {
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(8, Ease.INOUTSINE), null);
        }
    }

    public static void clear() {
        LOOPING.clear();
    }

    @SuppressWarnings("unchecked")
    private static ModifierLayer<IAnimation> layerOf(int entityId) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return null;
        }
        Entity entity = level.getEntity(entityId);
        if (!(entity instanceof AbstractClientPlayer player)) {
            return null;
        }
        IAnimation layer = PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER);
        return layer instanceof ModifierLayer<?> ? (ModifierLayer<IAnimation>) layer : null;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || LOOPING.isEmpty()) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            LOOPING.clear();
            return;
        }
        Iterator<Map.Entry<Integer, Integer>> it = LOOPING.entrySet().iterator();
        java.util.List<Integer> release = new java.util.ArrayList<>();
        while (it.hasNext()) {
            Map.Entry<Integer, Integer> e = it.next();
            Entity entity = level.getEntity(e.getKey());
            int ticks = e.getValue() + 1;
            if (entity == null || !entity.isAlive() || ticks > MAX_LOOP_TICKS) {
                release.add(e.getKey());
            } else {
                e.setValue(ticks);
            }
        }
        for (int id : release) {
            stop(id);
        }
    }

    // ------------------------------------------------------------------ constructor de poses

    private static final class Pose {
        final KeyframeAnimation.AnimationBuilder builder;

        Pose(int end, boolean loop, int returnTick) {
            builder = new KeyframeAnimation.AnimationBuilder(AnimationFormat.JSON_EMOTECRAFT);
            builder.beginTick = 0;
            builder.endTick = end;
            builder.stopTick = end;
            builder.isLooped = loop;
            builder.returnTick = returnTick;
        }

        Pose rightArm(int tick, float pitch, float yaw, float roll, Ease ease) {
            return key(builder.rightArm, tick, pitch, yaw, roll, ease);
        }

        Pose leftArm(int tick, float pitch, float yaw, float roll, Ease ease) {
            return key(builder.leftArm, tick, pitch, yaw, roll, ease);
        }

        Pose torso(int tick, float pitch, float yaw, float roll, Ease ease) {
            return key(builder.torso, tick, pitch, yaw, roll, ease);
        }

        private Pose key(KeyframeAnimation.StateCollection part, int tick, float pitch, float yaw, float roll, Ease ease) {
            part.pitch.setEnabled(true);
            part.yaw.setEnabled(true);
            part.roll.setEnabled(true);
            part.pitch.addKeyFrame(tick, (float) Math.toRadians(pitch), ease);
            part.yaw.addKeyFrame(tick, (float) Math.toRadians(yaw), ease);
            part.roll.addKeyFrame(tick, (float) Math.toRadians(roll), ease);
            return this;
        }

        KeyframeAnimation done() {
            return builder.build();
        }
    }

    private static KeyframeAnimation make(int end, boolean loop, int returnTick, Consumer<Pose> fill) {
        Pose pose = new Pose(end, loop, returnTick);
        fill.accept(pose);
        return pose.done();
    }

    // ------------------------------------------------------------------ poses

    private static final Ease SOFT = Ease.INOUTSINE;
    private static final Ease RISE = Ease.OUTCUBIC;
    private static final Ease SNAP = Ease.OUTEXPO;

    /**
     * Invocación sostenida: el brazo derecho se alza hacia el cielo con la palma abierta mientras el izquierdo se abre
     * hacia abajo, como tirando del poder hacia un punto. El torso se arquea un poco hacia atrás y respira. Bucle 14→46.
     */
    private static KeyframeAnimation charge() {
        return make(46, true, 14, p -> p
                .rightArm(0, 0, 0, 0, SOFT).rightArm(14, -135, 0, 20, RISE).rightArm(30, -143, 0, 29, SOFT).rightArm(46, -135, 0, 20, SOFT)
                .leftArm(0, 0, 0, 0, SOFT).leftArm(14, 12, 0, -38, RISE).leftArm(30, 17, 0, -51, SOFT).leftArm(46, 12, 0, -38, SOFT)
                .torso(0, 0, 0, 0, SOFT).torso(14, -7, 0, 0, RISE).torso(30, -11, 0, 0, SOFT).torso(46, -7, 0, 0, SOFT));
    }

    /**
     * Lanzamiento: el brazo se echa atrás (carga), y todo el cuerpo se tira hacia adelante en el tick del golpe.
     * {@code fromCharge} empieza ya con la pose de invocación; si no, sube desde el reposo.
     */
    private static KeyframeAnimation thrust(int rise, int windup, int strike, int end, boolean fromCharge) {
        return make(end, false, 0, p -> {
            if (fromCharge) {
                p.rightArm(0, -135, 0, 20, SOFT).leftArm(0, 12, 0, -38, SOFT).torso(0, -7, 0, 0, SOFT);
            } else {
                p.rightArm(0, 0, 0, 0, SOFT).leftArm(0, 0, 0, 0, SOFT).torso(0, 0, 0, 0, SOFT)
                        .rightArm(rise, -135, 0, 20, RISE).leftArm(rise, 12, 0, -38, RISE).torso(rise, -7, 0, 0, RISE);
            }
            p.rightArm(windup, -165, 0, 34, SOFT).leftArm(windup, 22, 0, -55, SOFT).torso(windup, -17, 0, 0, SOFT)
                    .rightArm(strike, -88, 0, 3, SNAP).leftArm(strike, -25, 0, -60, SNAP).torso(strike, 20, 0, 0, SNAP)
                    .rightArm(strike + 5, -84, 0, 2, Ease.OUTSINE).leftArm(strike + 5, -10, 0, -30, Ease.OUTSINE).torso(strike + 5, 14, 0, 0, Ease.OUTSINE)
                    .rightArm(end, 0, 0, 0, SOFT).leftArm(end, 0, 0, 0, SOFT).torso(end, 0, 0, 0, SOFT);
        });
    }

    /** Dardo / proyectil: la palma derecha empuja al frente y la izquierda se recoge atrás. */
    private static KeyframeAnimation bolt() {
        return make(20, false, 0, p -> p
                .rightArm(0, 0, 0, 0, SOFT).rightArm(4, -100, 0, 10, RISE).rightArm(7, -90, 0, 2, SNAP).rightArm(13, -90, 0, 2, SOFT).rightArm(20, 0, 0, 0, SOFT)
                .leftArm(0, 0, 0, 0, SOFT).leftArm(4, -30, 0, -20, RISE).leftArm(7, 10, 0, -30, SNAP).leftArm(13, 10, 0, -30, SOFT).leftArm(20, 0, 0, 0, SOFT)
                .torso(0, 0, 0, 0, SOFT).torso(5, 10, 0, 0, SNAP).torso(13, 6, 0, 0, SOFT).torso(20, 0, 0, 0, SOFT));
    }

    /** Golpe al suelo: ambos brazos suben al cielo y caen con todo el cuerpo inclinado. */
    private static KeyframeAnimation slam() {
        return make(22, false, 0, p -> p
                .rightArm(0, 0, 0, 0, SOFT).rightArm(7, -170, 0, 12, RISE).rightArm(10, -175, 0, 14, SOFT).rightArm(13, -10, 0, 6, SNAP).rightArm(22, 0, 0, 0, SOFT)
                .leftArm(0, 0, 0, 0, SOFT).leftArm(7, -170, 0, -12, RISE).leftArm(10, -175, 0, -14, SOFT).leftArm(13, -10, 0, -6, SNAP).leftArm(22, 0, 0, 0, SOFT)
                .torso(0, 0, 0, 0, SOFT).torso(7, -12, 0, 0, RISE).torso(10, -14, 0, 0, SOFT).torso(13, 32, 0, 0, SNAP).torso(22, 0, 0, 0, SOFT));
    }

    /** Manos abiertas a la altura del pecho: concentración, aura, meditación. */
    private static KeyframeAnimation openHands() {
        return make(24, false, 0, p -> p
                .rightArm(0, 0, 0, 0, SOFT).rightArm(8, -70, 0, 40, RISE).rightArm(16, -72, 0, 42, SOFT).rightArm(24, 0, 0, 0, SOFT)
                .leftArm(0, 0, 0, 0, SOFT).leftArm(8, -70, 0, -40, RISE).leftArm(16, -72, 0, -42, SOFT).leftArm(24, 0, 0, 0, SOFT)
                .torso(0, 0, 0, 0, SOFT).torso(8, -6, 0, 0, RISE).torso(16, -6, 0, 0, SOFT).torso(24, 0, 0, 0, SOFT));
    }

    /** Salto / embestida: los brazos van hacia atrás y el torso se tira hacia adelante. */
    private static KeyframeAnimation leap() {
        return make(18, false, 0, p -> p
                .rightArm(0, 0, 0, 0, SOFT).rightArm(5, 35, 0, 18, RISE).rightArm(12, 35, 0, 18, SOFT).rightArm(18, 0, 0, 0, SOFT)
                .leftArm(0, 0, 0, 0, SOFT).leftArm(5, 35, 0, -18, RISE).leftArm(12, 35, 0, -18, SOFT).leftArm(18, 0, 0, 0, SOFT)
                .torso(0, 0, 0, 0, SOFT).torso(5, 18, 0, 0, RISE).torso(12, 14, 0, 0, SOFT).torso(18, 0, 0, 0, SOFT));
    }
}
