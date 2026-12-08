package com.heavenhell.client;

import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class ModKeybinds {

    public static final String CATEGORY = "key.categories.heavenhell";

    /** Abre la ventana del sistema (o la elección pendiente). Configurable desde Controles. */
    public static final KeyMapping OPEN_SYSTEM = new KeyMapping(
            "key.heavenhell.open_system", GLFW.GLFW_KEY_K, CATEGORY);

    private ModKeybinds() {
    }
}
