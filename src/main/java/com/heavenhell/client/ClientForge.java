package com.heavenhell.client;

import com.heavenhell.client.gui.ForgeScreen;
import net.minecraft.client.Minecraft;

public final class ClientForge {

    private ClientForge() {
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new ForgeScreen());
    }
}
