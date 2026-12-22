package com.heavenhell.client;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.form.Form;
import com.heavenhell.network.packet.S2CFormPacket;
import com.heavenhell.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Qué jugadores están transformados, según el servidor. */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class ClientForms {

    public static final int FOLD_TICKS = 14;

    public static final class State {
        public final Form form;
        public final long startedAt;
        /** Momento en que terminó, o -1 mientras sigue. */
        public long endedAt = -1L;
        public long endsAt;
        // animación de las alas (la actualiza el renderizador)
        public float phase;
        public float amplitude = 0.07F;
        public float lastAge = -1.0F;

        private State(Form form, long now) {
            this.form = form;
            this.startedAt = now;
        }
    }

    private static final Map<Integer, State> STATES = new HashMap<>();
    private static long cooldownUntil;

    private ClientForms() {
    }

    public static State get(int entityId) {
        return STATES.get(entityId);
    }

    public static long cooldownUntil() {
        return cooldownUntil;
    }

    public static void accept(S2CFormPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long now = mc.level.getGameTime();
        if (mc.player != null && mc.player.getId() == msg.entityId) {
            cooldownUntil = now + msg.cooldown;
        }
        Form form = Form.byOrdinal(msg.form);
        State state = STATES.get(msg.entityId);
        if (form == null) {
            if (state != null && state.endedAt < 0L) {
                state.endedAt = now;
            }
            return;
        }
        if (state == null || state.form != form || state.endedAt >= 0L) {
            // quien recién empieza a ver a alguien ya transformado no repite el despliegue
            boolean fresh = msg.ticksLeft > com.heavenhell.form.FormManager.DURATION - 40;
            state = new State(form, fresh ? now : now - 100L);
            STATES.put(msg.entityId, state);
        }
        state.endsAt = now + msg.ticksLeft;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (event.phase != TickEvent.Phase.END || level == null || Minecraft.getInstance().isPaused()) {
            return;
        }
        Iterator<Map.Entry<Integer, State>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, State> entry = it.next();
            State state = entry.getValue();
            if (state.endedAt >= 0L && level.getGameTime() - state.endedAt > FOLD_TICKS) {
                it.remove();
                continue;
            }
            Entity entity = level.getEntity(entry.getKey());
            if (entity instanceof Player player && !player.isInvisible() && level.random.nextInt(3) == 0) {
                // aura: pocas motas que suben alrededor del cuerpo
                double angle = level.random.nextDouble() * Math.PI * 2.0D;
                double radius = 0.55D + level.random.nextDouble() * 0.35D;
                level.addParticle(state.form == Form.SERAPH ? ModParticles.HOLY_MOTE.get() : ModParticles.UMBRA_MIST.get(),
                        player.getX() + Math.cos(angle) * radius, player.getY() + level.random.nextDouble() * 0.6D,
                        player.getZ() + Math.sin(angle) * radius, 0.0D, 0.035D, 0.0D);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        STATES.clear();
        cooldownUntil = 0L;
    }
}
