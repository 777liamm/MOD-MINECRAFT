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
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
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
    private static final Set<SwordAnim> FULL_BODY = EnumSet.noneOf(SwordAnim.class);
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
        POSES.put(SwordAnim.MANA_DASH, thrust(0, 3, 5, 16, true));
        POSES.put(SwordAnim.MANA_SLAM, slam());
        POSES.put(SwordAnim.MANA_SLASH, bolt());
        POSES.put(SwordAnim.CAST_GROUND, slam());
        POSES.put(SwordAnim.CAST_HOLD, openHands());
        POSES.put(SwordAnim.CAST_LEAP, leap());
        Map<SwordAnim, KeyframeAnimation> full = new EnumMap<>(SwordAnim.class);
        SwordPoses.register(full);
        FULL_BODY.addAll(full.keySet());
        POSES.putAll(full);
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
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(fadeTicks(anim, pose), Ease.OUTCUBIC),
                new KeyframeAnimationPlayer(pose));
        if (pose.isInfinite) {
            LOOPING.put(entityId, 0);
        } else {
            LOOPING.remove(entityId);
        }
    }

    /** Los cortes entran casi de golpe para no comerse la preparación; los conjuros, más suaves. */
    private static int fadeTicks(SwordAnim anim, KeyframeAnimation pose) {
        if (FULL_BODY.contains(anim)) {
            return pose.endTick < 15 ? 1 : 2;
        }
        return anim == SwordAnim.LANCE_THROW ? 2 : 5;
    }

    /** Si la animación mueve el cuerpo entero; entonces no hace falta girarlo por otro lado. */
    static boolean has(SwordAnim anim) {
        return FULL_BODY.contains(anim);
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

        /** Piernas: pitch negativo = la pierna va hacia adelante; roll abre la postura. */
        Pose legs(int tick, float right, float left, float spread, Ease ease) {
            key(builder.rightLeg, tick, right, 0, spread, ease);
            return key(builder.leftLeg, tick, left, 0, -spread, ease);
        }

        /** Altura de todo el cuerpo en bloques (negativo = agachado). */
        Pose height(int tick, float blocks, Ease ease) {
            builder.body.y.setEnabled(true);
            builder.body.y.addKeyFrame(tick, blocks, ease);
            return this;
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
     * Invocación sostenida: planta los pies abiertos, baja el peso y alza el brazo derecho mientras el izquierdo tira del
     * poder desde abajo. El cuerpo respira con la carga. Bucle 16→48.
     */
    private static KeyframeAnimation charge() {
        return make(48, true, 16, p -> p
                .rightArm(0, 0, 0, 0, SOFT).rightArm(5, 25, 0, 14, SOFT).rightArm(16, -138, 0, 20, RISE).rightArm(32, -146, 0, 29, SOFT).rightArm(48, -138, 0, 20, SOFT)
                .leftArm(0, 0, 0, 0, SOFT).leftArm(5, -25, 0, -12, SOFT).leftArm(16, 14, 0, -40, RISE).leftArm(32, 20, 0, -53, SOFT).leftArm(48, 14, 0, -40, SOFT)
                .torso(0, 0, 0, 0, SOFT).torso(5, 10, 0, 0, SOFT).torso(16, -8, 0, 0, RISE).torso(32, -12, 0, 0, SOFT).torso(48, -8, 0, 0, SOFT)
                .legs(0, 0, 0, 0, SOFT).legs(16, 14, -18, 6, RISE).legs(48, 14, -18, 6, SOFT)
                .height(0, 0, SOFT).height(5, -0.14F, SOFT).height(16, -0.08F, RISE).height(32, -0.11F, SOFT).height(48, -0.08F, SOFT));
    }

    /**
     * Lanzamiento: se echa atrás cargando el peso en la pierna trasera y da un paso al soltar.
     * {@code fromCharge} empieza ya con la pose de invocación; si no, sube desde el reposo.
     */
    private static KeyframeAnimation thrust(int rise, int windup, int strike, int end, boolean fromCharge) {
        return make(end, false, 0, p -> {
            if (fromCharge) {
                p.rightArm(0, -138, 0, 20, SOFT).leftArm(0, 14, 0, -40, SOFT).torso(0, -8, 0, 0, SOFT)
                        .legs(0, 14, -18, 6, SOFT).height(0, -0.08F, SOFT);
            } else {
                p.rightArm(0, 0, 0, 0, SOFT).leftArm(0, 0, 0, 0, SOFT).torso(0, 0, 0, 0, SOFT).legs(0, 0, 0, 0, SOFT).height(0, 0, SOFT)
                        .rightArm(rise, -135, 0, 20, RISE).leftArm(rise, 12, 0, -38, RISE).torso(rise, -7, 0, 0, RISE);
            }
            p.rightArm(windup, -172, 0, 36, SOFT).leftArm(windup, -55, 0, -30, SOFT).torso(windup, -20, 0, 0, SOFT)
                    .legs(windup, 24, -26, 6, SOFT).height(windup, -0.06F, SOFT)
                    .rightArm(strike, -80, 0, 2, SNAP).leftArm(strike, 30, 0, -55, SNAP).torso(strike, 24, 0, 0, SNAP)
                    .legs(strike, 34, -40, 4, SNAP).height(strike, -0.22F, SNAP)
                    .rightArm(strike + 3, -52, 0, -6, Ease.OUTSINE).torso(strike + 3, 27, 0, 0, Ease.OUTSINE)
                    .rightArm(end, 0, 0, 0, SOFT).leftArm(end, 0, 0, 0, SOFT).torso(end, 0, 0, 0, SOFT)
                    .legs(end, 0, 0, 0, SOFT).height(end, 0, SOFT);
        });
    }

    /** Dardo / proyectil: recoge la mano junto al pecho y la dispara con un paso corto; el retroceso lo sacude. */
    private static KeyframeAnimation bolt() {
        return make(22, false, 0, p -> p
                .rightArm(0, 0, 0, 0, SOFT).rightArm(4, -45, 0, -22, RISE).rightArm(7, -94, 0, 4, SNAP).rightArm(10, -108, 0, 6, RISE).rightArm(14, -92, 0, 3, SOFT).rightArm(22, 0, 0, 0, SOFT)
                .leftArm(0, 0, 0, 0, SOFT).leftArm(4, -55, 0, 24, RISE).leftArm(7, 30, 0, -28, SNAP).leftArm(14, 22, 0, -24, SOFT).leftArm(22, 0, 0, 0, SOFT)
                .torso(0, 0, 0, 0, SOFT).torso(4, -9, 0, 0, RISE).torso(7, 13, 0, 0, SNAP).torso(10, 3, 0, 0, RISE).torso(22, 0, 0, 0, SOFT)
                .legs(0, 0, 0, 0, SOFT).legs(4, 6, -4, 3, SOFT).legs(7, 20, -26, 3, SNAP).legs(14, 16, -20, 3, SOFT).legs(22, 0, 0, 0, SOFT)
                .height(0, 0, SOFT).height(4, -0.04F, SOFT).height(7, -0.12F, SNAP).height(22, 0, SOFT));
    }

    /** Golpe al suelo: se estira con los brazos al cielo y cae en cuclillas clavando las manos. */
    private static KeyframeAnimation slam() {
        return make(28, false, 0, p -> p
                .rightArm(0, 0, 0, 0, SOFT).rightArm(8, -172, 0, 12, RISE).rightArm(11, -186, 0, 18, SOFT).rightArm(13, -38, 0, 8, SNAP).rightArm(19, -34, 0, 10, SOFT).rightArm(28, 0, 0, 0, SOFT)
                .leftArm(0, 0, 0, 0, SOFT).leftArm(8, -172, 0, -12, RISE).leftArm(11, -186, 0, -18, SOFT).leftArm(13, -38, 0, -8, SNAP).leftArm(19, -34, 0, -10, SOFT).leftArm(28, 0, 0, 0, SOFT)
                .torso(0, 0, 0, 0, SOFT).torso(8, -14, 0, 0, RISE).torso(11, -18, 0, 0, SOFT).torso(13, 34, 0, 0, SNAP).torso(19, 30, 0, 0, SOFT).torso(28, 0, 0, 0, SOFT)
                .legs(0, 0, 0, 0, SOFT).legs(11, 0, 0, 2, SOFT).legs(13, 30, -48, 10, SNAP).legs(19, 30, -48, 10, SOFT).legs(28, 0, 0, 0, SOFT)
                .height(0, 0, SOFT).height(11, 0.08F, RISE).height(13, -0.42F, SNAP).height(19, -0.38F, SOFT).height(28, 0, SOFT));
    }

    /** Manos abiertas: junta el poder contra el pecho y lo abre de golpe hacia los lados. */
    private static KeyframeAnimation openHands() {
        return make(28, false, 0, p -> p
                .rightArm(0, 0, 0, 0, SOFT).rightArm(7, -78, 0, -30, RISE).rightArm(11, -74, 0, -34, SOFT).rightArm(14, -52, 0, 68, SNAP).rightArm(21, -48, 0, 72, SOFT).rightArm(28, 0, 0, 0, SOFT)
                .leftArm(0, 0, 0, 0, SOFT).leftArm(7, -78, 0, 30, RISE).leftArm(11, -74, 0, 34, SOFT).leftArm(14, -52, 0, -68, SNAP).leftArm(21, -48, 0, -72, SOFT).leftArm(28, 0, 0, 0, SOFT)
                .torso(0, 0, 0, 0, SOFT).torso(9, 14, 0, 0, SOFT).torso(14, -12, 0, 0, SNAP).torso(21, -9, 0, 0, SOFT).torso(28, 0, 0, 0, SOFT)
                .legs(0, 0, 0, 0, SOFT).legs(9, -6, 6, 2, SOFT).legs(14, 10, -12, 9, SNAP).legs(21, 10, -12, 9, SOFT).legs(28, 0, 0, 0, SOFT)
                .height(0, 0, SOFT).height(9, -0.13F, SOFT).height(14, 0, SNAP).height(28, 0, SOFT));
    }

    /** Salto / embestida: se agazapa y sale disparado con los brazos atrás. */
    private static KeyframeAnimation leap() {
        return make(20, false, 0, p -> p
                .rightArm(0, 0, 0, 0, SOFT).rightArm(3, -30, 0, 10, SOFT).rightArm(6, 58, 0, 20, SNAP).rightArm(13, 50, 0, 18, SOFT).rightArm(20, 0, 0, 0, SOFT)
                .leftArm(0, 0, 0, 0, SOFT).leftArm(3, -30, 0, -10, SOFT).leftArm(6, 58, 0, -20, SNAP).leftArm(13, 50, 0, -18, SOFT).leftArm(20, 0, 0, 0, SOFT)
                .torso(0, 0, 0, 0, SOFT).torso(3, 16, 0, 0, SOFT).torso(6, 26, 0, 0, SNAP).torso(13, 18, 0, 0, SOFT).torso(20, 0, 0, 0, SOFT)
                .legs(0, 0, 0, 0, SOFT).legs(3, 20, -34, 4, SOFT).legs(6, 36, -30, 2, SNAP).legs(13, 26, -18, 2, SOFT).legs(20, 0, 0, 0, SOFT)
                .height(0, 0, SOFT).height(3, -0.2F, SOFT).height(6, 0.05F, SNAP).height(20, 0, SOFT));
    }
}
