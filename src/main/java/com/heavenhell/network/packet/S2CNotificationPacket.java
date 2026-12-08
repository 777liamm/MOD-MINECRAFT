package com.heavenhell.network.packet;

import com.heavenhell.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Servidor -> cliente: ventana [SISTEMA]. Se envían claves de traducción, no texto.
 * {@code arg} (opcional) se inserta en el texto del cuerpo como %s (por ejemplo, el nombre del jugador).
 */
public class S2CNotificationPacket {

    public final int style;
    public final String titleKey;
    public final String bodyKey;
    public final String arg;

    public S2CNotificationPacket(int style, String titleKey, String bodyKey) {
        this(style, titleKey, bodyKey, "");
    }

    public S2CNotificationPacket(int style, String titleKey, String bodyKey, String arg) {
        this.style = style;
        this.titleKey = titleKey;
        this.bodyKey = bodyKey;
        this.arg = arg;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(style);
        buf.writeUtf(titleKey, 128);
        buf.writeUtf(bodyKey, 128);
        buf.writeUtf(arg, 64);
    }

    public static S2CNotificationPacket decode(FriendlyByteBuf buf) {
        int style = buf.readByte();
        String title = buf.readUtf(128);
        String body = buf.readUtf(128);
        String arg = buf.readUtf(64);
        return new S2CNotificationPacket(style, title, body, arg);
    }

    public static void handle(S2CNotificationPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleNotification(msg)));
        ctx.get().setPacketHandled(true);
    }
}
