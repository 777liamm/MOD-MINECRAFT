package com.heavenhell.skill;

import com.heavenhell.classes.Subclass;
import com.heavenhell.classes.SystemClass;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Registro de todas las habilidades, en el orden en que se muestran dentro de cada clase. */
public final class Skills {

    private static final Map<String, Skill> BY_ID = new LinkedHashMap<>();

    static {
        KnightSkills.register();
        VampireSkills.register();
        DarkSkills.register();
        LightSkills.register();
        AwakenedSkills.register();
        BarrierSkills.register();
        MageSkills.register();
        SwordsmanSkills.register();
        ElementalKnightSkills.register();
        ConjuredSkills.register();
        NewSkills.register();
        GeneralSkills.register();
    }

    private Skills() {
    }

    static void add(Skill skill) {
        BY_ID.put(skill.getId(), skill);
    }

    public static Skill get(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static List<Skill> forClass(SystemClass systemClass) {
        List<Skill> list = new ArrayList<>();
        for (Skill skill : BY_ID.values()) {
            if (skill.getSystemClass() == systemClass) {
                list.add(skill);
            }
        }
        return list;
    }

    /** Habilidades generales: las puede usar cualquier clase (se registran con la clase NONE). */
    public static List<Skill> general() {
        return forClass(SystemClass.NONE);
    }

    /** Lo que ve un jugador en sus pantallas: las de su clase (y su especialización) y las generales. */
    public static List<Skill> availableList(SystemClass systemClass, Subclass subclass) {
        List<Skill> list = new ArrayList<>();
        for (Skill skill : forClass(systemClass)) {
            if (skill.getSubclass() == Subclass.NONE && !(skill.isBaseOnly() && subclass != Subclass.NONE)
                    || skill.getSubclass() != Subclass.NONE && skill.getSubclass() == subclass) {
                list.add(skill);
            }
        }
        list.addAll(general());
        return list;
    }

    /** Una clase solo se puede elegir si ya tiene habilidades programadas. */
    public static boolean isImplemented(SystemClass systemClass) {
        return !forClass(systemClass).isEmpty();
    }
}
