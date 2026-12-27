package com.heavenhell.network.packet;

import com.heavenhell.classes.Subclass;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.client.ClientPacketHandler;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.faction.Faction;
import com.heavenhell.progression.SystemAttribute;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: estado completo del sistema del jugador. */
public class S2CSyncDataPacket {

    public final AwakeningState state;
    public final Faction faction;
    public final int stage;
    public final int level;
    public final int xp;
    public final int points;
    public final int[] attributes;
    public final SystemClass systemClass;
    public final String[] equipped;
    public final int titleRank;
    public final int missionsDone;
    public final int abaddonKills;
    public final Subclass subclass;
    public final java.util.Set<String> learned;
    public final int feats;

    public S2CSyncDataPacket(PlayerSystemData data) {
        this(data.getState(), data.getFaction(), data.getStage(), data.getLevel(), data.getXp(), data.getPoints(),
                data.getAttributesCopy(), data.getSystemClass(), data.getEquippedCopy(),
                data.getTitleRank(), data.getMissionsDone(), data.getAbaddonKills(), data.getSubclass(),
                new java.util.LinkedHashSet<>(data.getLearned()), data.getFeats());
    }

    private S2CSyncDataPacket(AwakeningState state, Faction faction, int stage, int level, int xp, int points, int[] attributes,
                                SystemClass systemClass, String[] equipped, int titleRank, int missionsDone, int abaddonKills,
                                Subclass subclass, java.util.Set<String> learned, int feats) {
        this.learned = learned;
        this.feats = feats;
        this.subclass = subclass;
        this.titleRank = titleRank;
        this.missionsDone = missionsDone;
        this.abaddonKills = abaddonKills;
        this.state = state;
        this.faction = faction;
        this.stage = stage;
        this.level = level;
        this.xp = xp;
        this.points = points;
        this.attributes = attributes;
        this.systemClass = systemClass;
        this.equipped = equipped;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(state);
        buf.writeEnum(faction);
        buf.writeVarInt(stage);
        buf.writeVarInt(level);
        buf.writeVarInt(xp);
        buf.writeVarInt(points);
        for (int value : attributes) {
            buf.writeVarInt(value);
        }
        buf.writeEnum(systemClass);
        for (String id : equipped) {
            buf.writeUtf(id, 64);
        }
        buf.writeVarInt(titleRank);
        buf.writeVarInt(missionsDone);
        buf.writeVarInt(abaddonKills);
        buf.writeEnum(subclass);
        buf.writeCollection(learned, (b, id) -> b.writeUtf(id, 64));
        buf.writeVarInt(feats);
    }

    public static S2CSyncDataPacket decode(FriendlyByteBuf buf) {
        AwakeningState state = buf.readEnum(AwakeningState.class);
        Faction faction = buf.readEnum(Faction.class);
        int stage = buf.readVarInt();
        int level = buf.readVarInt();
        int xp = buf.readVarInt();
        int points = buf.readVarInt();
        int[] attributes = new int[SystemAttribute.values().length];
        for (int i = 0; i < attributes.length; i++) {
            attributes[i] = buf.readVarInt();
        }
        SystemClass systemClass = buf.readEnum(SystemClass.class);
        String[] equipped = new String[PlayerSystemData.SKILL_SLOTS];
        for (int i = 0; i < equipped.length; i++) {
            equipped[i] = buf.readUtf(64);
        }
        int titleRank = buf.readVarInt();
        int missionsDone = buf.readVarInt();
        int abaddonKills = buf.readVarInt();
        return new S2CSyncDataPacket(state, faction, stage, level, xp, points, attributes, systemClass, equipped,
                titleRank, missionsDone, abaddonKills, buf.readEnum(Subclass.class),
                buf.readCollection(java.util.LinkedHashSet::new, b -> b.readUtf(64)), buf.readVarInt());
    }

    public static void handle(S2CSyncDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleSync(msg)));
        ctx.get().setPacketHandled(true);
    }
}
