package com.heavenhell.client;

import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class ModKeybinds {

    public static final String CATEGORY = "key.categories.heavenhell";

    /** Abre la ventana del sistema (o la elección pendiente). Configurable desde Controles. */
    public static final KeyMapping OPEN_SYSTEM = new KeyMapping(
            "key.heavenhell.open_system", GLFW.GLFW_KEY_K, CATEGORY);

    /** Abre la ventana de habilidades (para equiparlas). */
    public static final KeyMapping OPEN_SKILLS = new KeyMapping(
            "key.heavenhell.open_skills", GLFW.GLFW_KEY_H, CATEGORY);

    /** Transformación de la facción. */
    public static final KeyMapping TRANSFORM = new KeyMapping(
            "key.heavenhell.transform", GLFW.GLFW_KEY_G, CATEGORY);

    /** Los seis espacios de habilidad. */
    public static final KeyMapping[] SKILL_SLOTS = {
            slot(1, GLFW.GLFW_KEY_Z),
            slot(2, GLFW.GLFW_KEY_X),
            slot(3, GLFW.GLFW_KEY_C),
            slot(4, GLFW.GLFW_KEY_V),
            slot(5, GLFW.GLFW_KEY_B),
            slot(6, GLFW.GLFW_KEY_N)
    };

    private ModKeybinds() {
    }

    private static KeyMapping slot(int number, int key) {
        return new KeyMapping("key.heavenhell.skill_" + number, key, CATEGORY);
    }
}
