package com.heavenhell.network;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.network.packet.C2SCastSkillPacket;
import com.heavenhell.network.packet.C2SChooseClassPacket;
import com.heavenhell.network.packet.C2SChoosePathPacket;
import com.heavenhell.network.packet.C2SEquipSkillPacket;
import com.heavenhell.network.packet.S2CSkillStatePacket;
import com.heavenhell.network.packet.C2SSpendPointPacket;
import com.heavenhell.network.packet.S2CLevelUpPacket;
import com.heavenhell.network.packet.S2CXpGainPacket;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.network.packet.S2COpenChoicePacket;
import com.heavenhell.network.packet.S2CSequencePacket;
import com.heavenhell.network.packet.S2CSyncDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ModNetwork {

    private static final String PROTOCOL_VERSION = "14";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(HeavenHellMod.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int nextId = 0;

    private ModNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(nextId++, S2CSyncDataPacket.class,
                S2CSyncDataPacket::encode, S2CSyncDataPacket::decode, S2CSyncDataPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, S2CSequencePacket.class,
                S2CSequencePacket::encode, S2CSequencePacket::decode, S2CSequencePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, S2COpenChoicePacket.class,
                S2COpenChoicePacket::encode, S2COpenChoicePacket::decode, S2COpenChoicePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, S2CNotificationPacket.class,
                S2CNotificationPacket::encode, S2CNotificationPacket::decode, S2CNotificationPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, S2CXpGainPacket.class,
                S2CXpGainPacket::encode, S2CXpGainPacket::decode, S2CXpGainPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, S2CLevelUpPacket.class,
                S2CLevelUpPacket::encode, S2CLevelUpPacket::decode, S2CLevelUpPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, C2SSpendPointPacket.class,
                C2SSpendPointPacket::encode, C2SSpendPointPacket::decode, C2SSpendPointPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, C2SChoosePathPacket.class,
                C2SChoosePathPacket::encode, C2SChoosePathPacket::decode, C2SChoosePathPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, C2SChooseClassPacket.class,
                C2SChooseClassPacket::encode, C2SChooseClassPacket::decode, C2SChooseClassPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.C2SChooseSubclassPacket.class,
                com.heavenhell.network.packet.C2SChooseSubclassPacket::encode,
                com.heavenhell.network.packet.C2SChooseSubclassPacket::decode,
                com.heavenhell.network.packet.C2SChooseSubclassPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, C2SCastSkillPacket.class,
                C2SCastSkillPacket::encode, C2SCastSkillPacket::decode, C2SCastSkillPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, C2SEquipSkillPacket.class,
                C2SEquipSkillPacket::encode, C2SEquipSkillPacket::decode, C2SEquipSkillPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, S2CSkillStatePacket.class,
                S2CSkillStatePacket::encode, S2CSkillStatePacket::decode, S2CSkillStatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.S2CSkillAnimPacket.class,
                com.heavenhell.network.packet.S2CSkillAnimPacket::encode,
                com.heavenhell.network.packet.S2CSkillAnimPacket::decode,
                com.heavenhell.network.packet.S2CSkillAnimPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.S2CSpellFxPacket.class,
                com.heavenhell.network.packet.S2CSpellFxPacket::encode,
                com.heavenhell.network.packet.S2CSpellFxPacket::decode,
                com.heavenhell.network.packet.S2CSpellFxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.S2CBloodFxPacket.class,
                com.heavenhell.network.packet.S2CBloodFxPacket::encode,
                com.heavenhell.network.packet.S2CBloodFxPacket::decode,
                com.heavenhell.network.packet.S2CBloodFxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.S2CMagicFxPacket.class,
                com.heavenhell.network.packet.S2CMagicFxPacket::encode,
                com.heavenhell.network.packet.S2CMagicFxPacket::decode,
                com.heavenhell.network.packet.S2CMagicFxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.C2SForgeAscendPacket.class,
                com.heavenhell.network.packet.C2SForgeAscendPacket::encode,
                com.heavenhell.network.packet.C2SForgeAscendPacket::decode,
                com.heavenhell.network.packet.C2SForgeAscendPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.S2CMissionPacket.class,
                com.heavenhell.network.packet.S2CMissionPacket::encode,
                com.heavenhell.network.packet.S2CMissionPacket::decode,
                com.heavenhell.network.packet.S2CMissionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.S2COpenVisitorPacket.class,
                com.heavenhell.network.packet.S2COpenVisitorPacket::encode,
                com.heavenhell.network.packet.S2COpenVisitorPacket::decode,
                com.heavenhell.network.packet.S2COpenVisitorPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.C2SVisitorMissionPacket.class,
                com.heavenhell.network.packet.C2SVisitorMissionPacket::encode,
                com.heavenhell.network.packet.C2SVisitorMissionPacket::decode,
                com.heavenhell.network.packet.C2SVisitorMissionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.C2STradePacket.class,
                com.heavenhell.network.packet.C2STradePacket::encode,
                com.heavenhell.network.packet.C2STradePacket::decode,
                com.heavenhell.network.packet.C2STradePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.S2CFormPacket.class,
                com.heavenhell.network.packet.S2CFormPacket::encode,
                com.heavenhell.network.packet.S2CFormPacket::decode,
                com.heavenhell.network.packet.S2CFormPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.C2SToggleFormPacket.class,
                com.heavenhell.network.packet.C2SToggleFormPacket::encode,
                com.heavenhell.network.packet.C2SToggleFormPacket::decode,
                com.heavenhell.network.packet.C2SToggleFormPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        registerGlyph();
    }

    public static void registerGlyph() {
        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.S2CGateFadePacket.class,
                com.heavenhell.network.packet.S2CGateFadePacket::encode,
                com.heavenhell.network.packet.S2CGateFadePacket::decode,
                com.heavenhell.network.packet.S2CGateFadePacket::handle);
        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.S2CAuraPacket.class,
                com.heavenhell.network.packet.S2CAuraPacket::encode,
                com.heavenhell.network.packet.S2CAuraPacket::decode,
                com.heavenhell.network.packet.S2CAuraPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, com.heavenhell.network.packet.C2SGlyphPacket.class,
                com.heavenhell.network.packet.C2SGlyphPacket::encode,
                com.heavenhell.network.packet.C2SGlyphPacket::decode,
                com.heavenhell.network.packet.C2SGlyphPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendTo(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static void sendToAll(Object message) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), message);
    }

    public static void sendToServer(Object message) {
        CHANNEL.sendToServer(message);
    }
}
