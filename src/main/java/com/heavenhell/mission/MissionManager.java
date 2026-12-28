package com.heavenhell.mission;

import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.entity.mob.AbaddonEntity;
import com.heavenhell.entity.mob.AbyssLocustEntity;
import com.heavenhell.entity.mob.RiftLarvaEntity;
import com.heavenhell.entity.mob.RiftWatcherEntity;
import com.heavenhell.entity.mob.StoneCreeperEntity;
import com.heavenhell.faction.Faction;
import com.heavenhell.gear.GearFamily;
import com.heavenhell.gear.IGear;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.NotificationStyle;
import com.heavenhell.network.packet.S2CMissionPacket;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.progression.Progression;
import com.heavenhell.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.List;

/**
 * Misiones del Sistema: una diaria. Si la cumplís ganás XP, puntos y equipo; si no, simplemente se pierde. Todo el estado vive en el servidor.
 */
public final class MissionManager {

    private MissionManager() {
    }

    // ------------------------------------------------------------------ ciclo

    public static void tick(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (data.getState() != AwakeningState.CHOSEN || data.getLevel() < 1 || !player.isAlive()) {
            return;
        }
        String id = data.getMissionId();
        if (id.isEmpty()) {
            tickOffer(player, data);
            return;
        }
        Mission mission = Missions.byId(id);
        if (mission == null) {
            data.finishMission(false);
            sync(player);
            return;
        }
        int left = data.getMissionTicksLeft() - 1;
        data.setMissionTicksLeft(left);
        if (mission.type() == MissionType.SURVIVE) {
            data.setMissionProgress(Math.min(mission.target(), (limit(mission) - left) / 20));
        }
        if (left <= 0) {
            if (mission.type() == MissionType.SURVIVE) {
                complete(player, data, mission);
            } else {
                fail(player, data, mission, "mission.heavenhell.fail.time");
            }
            return;
        }
        if (player.tickCount % 20 == 0) {
            sync(player);
        }
    }

    /** Una misión por cada día de Minecraft. El día del despertar no hay ninguna. */
    private static void tickOffer(ServerPlayer player, PlayerSystemData data) {
        if (player.tickCount % 100 != 0) {
            return;
        }
        int today = today(player);
        if (data.getMissionDay() == 0) {
            data.setMissionDay(today);
        } else if (today > data.getMissionDay()) {
            data.setMissionDay(today);
            offer(player, data);
        }
    }

    private static int today(ServerPlayer player) {
        return (int) (player.server.overworld().getDayTime() / 24000L) + 1;
    }

    private static void offer(ServerPlayer player, PlayerSystemData data) {
        List<Mission> options = Missions.eligible(data.getFaction(), data.getStage());
        options.removeIf(m -> m.id().equals(data.getLastMissionId()));
        options.removeIf(m -> m.type() == MissionType.SLAY_ABADDON && !hasSeal(player));
        if (options.isEmpty()) {
            return;
        }
        start(player, data, options.get(player.getRandom().nextInt(options.size())));
    }

    /** Encargo pedido a una visitante: empieza uno ahora si no hay ninguno activo. */
    public static boolean requestMission(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (data.getState() != AwakeningState.CHOSEN || data.getLevel() < 1 || !data.getMissionId().isEmpty()) {
            return false;
        }
        offer(player, data);
        return !data.getMissionId().isEmpty();
    }

    private static boolean hasSeal(ServerPlayer player) {
        return player.getInventory().contains(new ItemStack(ModItems.ABADDON_SEAL.get()));
    }

    /** Empieza una misión (también la usa el comando de administración). */
    public static void start(ServerPlayer player, PlayerSystemData data, Mission mission) {
        // Las de cacería duran todo el día; las de resistir, lo que dice la misión.
        data.setMission(mission.id(), 0, limit(mission));
        int style = styleFor(data.getFaction());
        ModNetwork.sendTo(player, new S2CNotificationPacket(style, "mission.heavenhell.new.title", mission.titleKey()));
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.5F);
        sync(player);
    }

    private static int limit(Mission mission) {
        return mission.type() == MissionType.SURVIVE ? mission.ticks() : 24000;
    }

    // ------------------------------------------------------------------ avance

    public static void onKill(ServerPlayer player, LivingEntity dead) {
        PlayerSystemData data = ModCapabilities.get(player);
        Mission mission = Missions.byId(data.getMissionId());
        if (mission == null || data.getState() != AwakeningState.CHOSEN) {
            return;
        }
        boolean counts = switch (mission.type()) {
            case KILL_RIFT -> isRiftCreature(dead);
            case KILL_HOSTILE -> dead instanceof Enemy;
            case SLAY_ABADDON -> dead instanceof AbaddonEntity;
            case SURVIVE -> false;
        };
        if (!counts) {
            return;
        }
        data.setMissionProgress(data.getMissionProgress() + 1);
        if (data.getMissionProgress() >= mission.target()) {
            complete(player, data, mission);
        } else {
            sync(player);
        }
    }

    public static void onPlayerDeath(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        Mission mission = Missions.byId(data.getMissionId());
        if (mission != null && mission.type() == MissionType.SURVIVE) {
            fail(player, data, mission, "mission.heavenhell.fail.death");
        }
    }

    private static boolean isRiftCreature(LivingEntity dead) {
        return dead instanceof RiftLarvaEntity || dead instanceof RiftWatcherEntity || dead instanceof StoneCreeperEntity
                || dead instanceof AbyssLocustEntity || dead instanceof AbaddonEntity;
    }

    // ------------------------------------------------------------------ final

    private static void complete(ServerPlayer player, PlayerSystemData data, Mission mission) {
        data.finishMission(true);
        data.setPoints(data.getPoints() + mission.points());

        int style = styleFor(data.getFaction());
        ModNetwork.sendTo(player, new S2CNotificationPacket(style, "mission.heavenhell.complete.title",
                "mission.heavenhell.complete.body", String.valueOf(mission.xp())));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.9F, 1.2F);

        if (mission.gearRank() != null) {
            GearFamily family = weaponFamily(data);
            if (family != null) {
                give(player, IGear.stack(ModItems.GEAR.get(family).get(), mission.gearRank()));
            }
        }
        if (data.getMissionsDone() % 3 == 0) {
            give(player, com.heavenhell.item.SkillTomeItem.rewardFor(data, player.getRandom()));
        }
        if (mission.seal()) {
            give(player, new ItemStack(ModItems.ABADDON_SEAL.get()));
        }
        if (data.getFaction() != Faction.NONE) {
            give(player, new ItemStack(data.getFaction() == Faction.LIGHT ? ModItems.DAWN_MARK.get() : ModItems.ASH_MARK.get(),
                    6 + player.getRandom().nextInt(5)));
        }
        Progression.addXp(player, mission.xp());
        AwakeningManager.sync(player);
        sync(player);
    }

    private static void fail(ServerPlayer player, PlayerSystemData data, Mission mission, String reasonKey) {
        data.finishMission(false);
        ModNetwork.sendTo(player, new S2CNotificationPacket(NotificationStyle.WARNING, "mission.heavenhell.fail.title", reasonKey));
        sync(player);
    }

    /** El arma propia de su clase (la primera familia de mano que le corresponde). */
    private static GearFamily weaponFamily(PlayerSystemData data) {
        for (GearFamily family : GearFamily.values()) {
            if (family.isHeld() && !family.classes().isEmpty() && family.fitsClass(data.getSystemClass())) {
                return family;
            }
        }
        return null;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        player.sendSystemMessage(Component.translatable("mission.heavenhell.reward_item", stack.getHoverName()));
        ItemHandlerHelper.giveItemToPlayer(player, stack);
    }

    private static int styleFor(Faction faction) {
        return switch (faction) {
            case LIGHT -> NotificationStyle.LIGHT;
            case DARKNESS -> NotificationStyle.DARK;
            default -> NotificationStyle.SYSTEM;
        };
    }

    // ------------------------------------------------------------------ cliente

    public static void sync(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        Mission mission = Missions.byId(data.getMissionId());
        if (mission == null) {
            ModNetwork.sendTo(player, S2CMissionPacket.none());
            return;
        }
        ModNetwork.sendTo(player, new S2CMissionPacket(mission.id(), mission.type().ordinal(), data.getMissionProgress(),
                mission.target(), data.getMissionTicksLeft(), limit(mission)));
    }

    /** Comando de administración: cancela la misión activa sin castigo. */
    public static void clear(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        data.finishMission(false);
        data.setMissionDay(today(player));
        sync(player);
    }
}
