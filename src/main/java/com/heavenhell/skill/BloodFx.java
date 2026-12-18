package com.heavenhell.skill;

import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.S2CBloodFxPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

/** Avisa a los clientes cercanos de un efecto de sangre; el cliente decide cómo dibujarlo (BloodFxClient). */
public final class BloodFx {

    public static final int HIT = 0;
    public static final int IMPACT = 1;
    public static final int BLAST = 2;
    public static final int BITE = 3;
    public static final int STEP = 4;
    public static final int RELEASE = 5;
    public static final int FIZZLE = 6;
    public static final int COST = 7;

    private BloodFx() {
    }

    public static void send(ServerLevel level, int kind, Vec3 pos, Vec3 dir, float power) {
        ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() ->
                        new PacketDistributor.TargetPoint(pos.x, pos.y, pos.z, 64.0D, level.dimension())),
                new S2CBloodFxPacket(kind, pos.x, pos.y, pos.z, (float) dir.x, (float) dir.y, (float) dir.z, power));
    }
}
