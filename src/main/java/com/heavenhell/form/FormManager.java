package com.heavenhell.form;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.entity.SpellFormEntity;
import com.heavenhell.entity.mob.VisitorEntity;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.NotificationStyle;
import com.heavenhell.network.packet.S2CFormPacket;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.skill.SkillManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Transformaciones: duran poco, recargan lento y al terminar dejan cansancio. Mientras duran se puede volar,
 * se pega más fuerte y se recibe menos daño. Todo el estado vive en el servidor.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class FormManager {

    /** Rango de título «Élite»: recién ahí se puede transformar. */
    public static final int MIN_RANK = 3;
    public static final int DURATION = 20 * 40;
    public static final int COOLDOWN = 20 * 60 * 4;
    private static final int EXHAUSTION = 20 * 8;

    private static final String FLIGHT_FLAG = "heavenhell_form_flight";
    private static final String READY_AT = "heavenhell_form_ready";
    private static final UUID SPEED_ID = UUID.fromString("7c1b5c0e-5b1e-4a53-9d8a-3f6f2a9c1e11");
    private static final UUID STEADY_ID = UUID.fromString("7c1b5c0e-5b1e-4a53-9d8a-3f6f2a9c1e12");

    private record Active(Form form, long endsAt) {
    }

    private static final Map<UUID, Active> ACTIVE = new HashMap<>();

    private FormManager() {
    }

    /** Tecla de transformación: activa, o si ya está transformado vuelve a la normalidad. */
    public static void toggle(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        if (ACTIVE.containsKey(player.getUUID())) {
            end(player, true);
            return;
        }
        PlayerSystemData data = ModCapabilities.get(player);
        Form form = data.getState() == AwakeningState.CHOSEN ? Form.of(data.getFaction()) : null;
        if (form == null) {
            refuse(player, Component.translatable("form.heavenhell.no_faction"));
            return;
        }
        long now = player.level().getGameTime();
        // en creativo no hay requisitos, para poder probar
        if (!player.isCreative()) {
            if (data.getTitleRank() < MIN_RANK) {
                refuse(player, Component.translatable("form.heavenhell.elite"));
                return;
            }
            long left = persisted(player).getLong(READY_AT) - now;
            if (left > 0) {
                refuse(player, Component.translatable("form.heavenhell.cooldown", (left + 19) / 20));
                return;
            }
        }
        begin(player, form, now);
    }

    private static void begin(ServerPlayer player, Form form, long now) {
        ACTIVE.put(player.getUUID(), new Active(form, now + DURATION));
        player.heal(player.getMaxHealth() * 0.35F);
        SkillManager.restoreMana(player, 0.5D);
        modify(player, Attributes.MOVEMENT_SPEED, SPEED_ID, form.speed(), AttributeModifier.Operation.MULTIPLY_TOTAL);
        modify(player, Attributes.KNOCKBACK_RESISTANCE, STEADY_ID, 0.6D, AttributeModifier.Operation.ADDITION);
        if (!player.isCreative()) {
            persisted(player).putBoolean(FLIGHT_FLAG, true);
            grantFlight(player);
        }
        burst(player, form);
        sync(player);
        boolean light = form == Form.SERAPH;
        ModNetwork.sendTo(player, new S2CNotificationPacket(light ? NotificationStyle.LIGHT : NotificationStyle.DARK,
                "form.heavenhell." + form.id(), "form.heavenhell." + form.id() + ".desc"));
    }

    private static void end(ServerPlayer player, boolean tired) {
        if (ACTIVE.remove(player.getUUID()) == null) {
            return;
        }
        remove(player, Attributes.MOVEMENT_SPEED, SPEED_ID);
        remove(player, Attributes.KNOCKBACK_RESISTANCE, STEADY_ID);
        revokeFlight(player);
        if (!player.isCreative()) {
            persisted(player).putLong(READY_AT, player.level().getGameTime() + COOLDOWN);
            if (tired && player.isAlive()) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, EXHAUSTION, 0));
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, EXHAUSTION, 0));
            }
        }
        sync(player);
    }

    /** La irrupción: sello en el suelo, estallido y empuje a los enemigos cercanos. */
    private static void burst(ServerPlayer player, Form form) {
        ServerLevel level = player.serverLevel();
        int school = form == Form.SERAPH ? SpellFormEntity.HOLY : SpellFormEntity.UMBRA;
        SpellFormEntity.circle(level, school, player.position(), 3.2F, 36);
        SpellFormEntity.rings(level, school, player.position(), 1.4F, 3.0F, 28);
        SpellFormEntity.blast(level, school, player.position().add(0.0D, 1.0D, 0.0D), 3.0F, 18);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(5.0D))) {
            if (isFoe(player, target)) {
                target.knockback(1.6D, player.getX() - target.getX(), player.getZ() - target.getZ());
                target.hurtMarked = true;
            }
        }
    }

    private static boolean isFoe(ServerPlayer player, LivingEntity target) {
        if (target == player) {
            return false;
        }
        if (target instanceof VisitorEntity visitor) {
            return visitor.attitudeTo(player) == VisitorEntity.COLD;
        }
        if (target instanceof ServerPlayer other) {
            return ModCapabilities.get(other).getFaction() != ModCapabilities.get(player).getFaction();
        }
        return target instanceof Enemy;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Active active = ACTIVE.get(player.getUUID());
        if (active == null) {
            return;
        }
        if (player.level().getGameTime() >= active.endsAt()) {
            end(player, true);
            return;
        }
        if (!player.isCreative() && !player.isSpectator() && !player.getAbilities().mayfly) {
            grantFlight(player);
        }
        if (active.form() == Form.SERAPH && player.tickCount % 20 == 0) {
            player.heal(1.0F);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof Player attacker && attacker != event.getEntity()) {
            Active active = ACTIVE.get(attacker.getUUID());
            if (active != null) {
                event.setAmount(event.getAmount() * active.form().dealt());
            }
        }
        if (event.getEntity() instanceof Player victim) {
            Active active = ACTIVE.get(victim.getUUID());
            if (active != null) {
                event.setAmount(event.getAmount() * active.form().taken());
            }
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && ACTIVE.containsKey(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            end(player, false);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            end(player, false);
        }
    }

    /** Si el servidor se cortó en medio de una transformación, se le quita el vuelo al volver. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !ACTIVE.containsKey(player.getUUID())) {
            revokeFlight(player);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer watcher) {
            Active active = ACTIVE.get(target.getUUID());
            if (active != null) {
                ModNetwork.sendTo(watcher, packet(target, active));
            }
        }
    }

    private static S2CFormPacket packet(ServerPlayer player, Active active) {
        int left = active == null ? 0 : (int) Math.max(0L, active.endsAt() - player.level().getGameTime());
        int cooldown = player.isCreative() ? 0
                : (int) Math.max(0L, persisted(player).getLong(READY_AT) - player.level().getGameTime());
        return new S2CFormPacket(player.getId(), active == null ? -1 : active.form().ordinal(), left, cooldown);
    }

    private static void sync(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                packet(player, ACTIVE.get(player.getUUID())));
    }

    private static void grantFlight(ServerPlayer player) {
        player.getAbilities().mayfly = true;
        player.getAbilities().setFlyingSpeed(0.04F);
        player.onUpdateAbilities();
    }

    private static void revokeFlight(ServerPlayer player) {
        CompoundTag tag = persisted(player);
        if (!tag.getBoolean(FLIGHT_FLAG)) {
            return;
        }
        tag.remove(FLIGHT_FLAG);
        if (!player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.getAbilities().setFlyingSpeed(0.05F);
            player.onUpdateAbilities();
            // que quedarse sin alas en el aire no sea una muerte segura
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 8, 0));
        }
    }

    /** Datos que sobreviven a la muerte. */
    private static CompoundTag persisted(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        CompoundTag tag = root.getCompound(Player.PERSISTED_NBT_TAG);
        root.put(Player.PERSISTED_NBT_TAG, tag);
        return tag;
    }

    private static void refuse(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    private static void modify(ServerPlayer player, net.minecraft.world.entity.ai.attributes.Attribute attribute, UUID id,
                               double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
            instance.addTransientModifier(new AttributeModifier(id, "heavenhell form", amount, operation));
        }
    }

    private static void remove(ServerPlayer player, net.minecraft.world.entity.ai.attributes.Attribute attribute, UUID id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }
}
