package com.heavenhell.skill;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Marcas temporales sobre enemigos: Corrupción (Mago oscuro) y Sellos (Exorcista). Solo existen en el servidor. */
final class Marks {

    static final class Mark {
        UUID owner;
        int stacks;
        float stored;
        long expire;
    }

    static final Map<Integer, Mark> CORRUPTION = new HashMap<>();
    static final Map<Integer, Mark> SEALS = new HashMap<>();

    private Marks() {
    }

    static Mark get(Map<Integer, Mark> map, int entityId, long now) {
        Mark mark = map.get(entityId);
        if (mark == null) {
            return null;
        }
        if (mark.expire < now) {
            map.remove(entityId);
            return null;
        }
        return mark;
    }

    static void clear() {
        CORRUPTION.clear();
        SEALS.clear();
    }
}
