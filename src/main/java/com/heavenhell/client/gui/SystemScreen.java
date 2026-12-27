package com.heavenhell.client.gui;

import com.heavenhell.classes.Subclass;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.client.ModKeybinds;
import com.heavenhell.faction.Faction;
import com.heavenhell.gear.GearFamily;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.C2SChooseSubclassPacket;
import com.heavenhell.network.packet.C2SEquipSkillPacket;
import com.heavenhell.network.packet.C2SSpendPointPacket;
import com.heavenhell.progression.Progression;
import com.heavenhell.progression.SystemAttribute;
import com.heavenhell.skill.Skill;
import com.heavenhell.skill.SkillManager;
import com.heavenhell.skill.Skills;
import com.heavenhell.title.TitleLadder;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * La ventana del Sistema. Estado: nivel, título y puntos. Habilidades: una lista simple, el detalle al lado y los
 * seis espacios abajo (se arrastran). Especialización: solo aparece cuando toca elegirla.
 */
public class SystemScreen extends Screen {

    public enum Tab {
        CHARACTER, SKILLS, SPEC
    }

    private static final int W = 360;
    private static final int H = 222;
    private static final int LIST_TOP = 28;
    private static final int LIST_BOTTOM = 178;
    private static final int SLOT_Y = 186;

    /** Una fila de la lista: un encabezado de grupo o una habilidad. */
    private record Row(Component header, Skill skill) {
        int height() {
            return skill == null ? 13 : 20;
        }
    }

    private final Faction faction;
    private final int accent;
    private Tab tab;
    private final int[] pending = new int[SystemAttribute.values().length];
    private final List<Row> rows = new ArrayList<>();
    private Skill selected;
    private Skill dragging;
    private int dragFrom = -1;
    private double pressX;
    private double pressY;
    private int scroll;
    private Subclass confirming = Subclass.NONE;
    private Subclass knownSubclass;
    private float scale = 1.0F;
    private int left;
    private int top;
    private int restTop;
    private List<Component> tooltip;

    public SystemScreen(Tab tab) {
        super(Component.translatable("screen.heavenhell.system.title"));
        this.tab = specPending() ? Tab.SPEC : tab;
        this.faction = ClientPlayerData.getFaction();
        this.accent = SysUi.accent(faction);
    }

    private static boolean specPending() {
        return Subclass.pending(ClientPlayerData.getSystemClass(), ClientPlayerData.getSubclass(), ClientPlayerData.getLevel());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        this.scale = Math.min(1.0F, Math.min((width - 8) / (float) W, (height - 8) / (float) H));
        this.left = Math.round((width - W * scale) / 2.0F);
        this.restTop = Math.round((height - H * scale) / 2.0F);
        this.top = restTop;
        buildRows();
    }

    private void buildRows() {
        knownSubclass = ClientPlayerData.getSubclass();
        rows.clear();
        SystemClass cls = ClientPlayerData.getSystemClass();
        List<Skill> all = new ArrayList<>(Skills.availableList(cls, knownSubclass));
        all.sort(Comparator.comparingInt(Skill::getUnlockLevel));
        if (cls != SystemClass.NONE) {
            group(cls.getDisplayName(), all, cls, Subclass.NONE);
            if (knownSubclass != Subclass.NONE) {
                group(knownSubclass.getDisplayName(), all, cls, knownSubclass);
            }
        }
        group(Component.translatable("screen.heavenhell.system.group_general"), all, SystemClass.NONE, Subclass.NONE);
        if (selected == null || !all.contains(selected)) {
            selected = all.isEmpty() ? null : all.get(0);
        }
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    private void group(Component title, List<Skill> all, SystemClass cls, Subclass spec) {
        boolean first = true;
        for (Skill skill : all) {
            if (skill.getSystemClass() == cls && skill.getSubclass() == spec) {
                if (first) {
                    rows.add(new Row(title, null));
                    first = false;
                }
                rows.add(new Row(null, skill));
            }
        }
    }

    private int maxScroll() {
        int space = LIST_BOTTOM - LIST_TOP - 6;
        int from = rows.size();
        while (from > 0 && space >= rows.get(from - 1).height()) {
            space -= rows.get(--from).height();
        }
        return from;
    }

    // ------------------------------------------------------------------ puntos

    private int pendingTotal() {
        int total = 0;
        for (int p : pending) {
            total += p;
        }
        return total;
    }

    private int free() {
        return Math.max(0, ClientPlayerData.getPoints() - pendingTotal());
    }

    private void addPending(SystemAttribute attr, int amount) {
        int i = attr.ordinal();
        amount = amount > 0
                ? Math.min(amount, Math.min(free(), Progression.MAX_ATTRIBUTE - ClientPlayerData.getAttribute(attr) - pending[i]))
                : Math.max(amount, -pending[i]);
        if (amount != 0) {
            pending[i] += amount;
            HoloUi.ui(SoundEvents.UI_BUTTON_CLICK.get(), amount > 0 ? 1.4F : 0.9F, 0.4F);
        }
    }

    /** Reparte lo que queda según lo que más le sirve a tu clase (los mismos pesos que su arma). */
    private void recommend() {
        double[] weights = {0.2D, 0.2D, 0.2D, 0.2D, 0.2D};
        for (GearFamily family : GearFamily.values()) {
            if (family.isHeld() && !family.classes().isEmpty() && family.fitsClass(ClientPlayerData.getSystemClass())) {
                for (SystemAttribute a : SystemAttribute.values()) {
                    // Siempre algo de vida, aunque el arma no la pida.
                    weights[a.ordinal()] = family.weight(a) + (a == SystemAttribute.VITALITY ? 0.15D : 0.0D);
                }
                break;
            }
        }
        while (free() > 0) {
            SystemAttribute best = null;
            double bestScore = Double.MAX_VALUE;
            for (SystemAttribute a : SystemAttribute.values()) {
                int value = ClientPlayerData.getAttribute(a) + pending[a.ordinal()];
                if (value >= Progression.MAX_ATTRIBUTE || weights[a.ordinal()] <= 0.0D) {
                    continue;
                }
                double score = (value + 1) / weights[a.ordinal()];
                if (score < bestScore) {
                    best = a;
                    bestScore = score;
                }
            }
            if (best == null) {
                break;
            }
            pending[best.ordinal()]++;
        }
        HoloUi.ui(SoundEvents.AMETHYST_BLOCK_CHIME, 1.3F, 0.6F);
    }

    private void confirm() {
        for (SystemAttribute a : SystemAttribute.values()) {
            if (pending[a.ordinal()] > 0) {
                ModNetwork.sendToServer(new C2SSpendPointPacket(a, pending[a.ordinal()]));
                pending[a.ordinal()] = 0;
            }
        }
        HoloUi.ui(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F, 1.0F);
    }

    // ------------------------------------------------------------------ dibujo

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (knownSubclass != ClientPlayerData.getSubclass()) {
            buildRows();        // llegó la especialización desde el servidor
        }
        if (tab == Tab.SPEC && !specPending()) {
            tab = Tab.SKILLS;
        }
        // Sin fondo oscuro: la ventana flota sobre el mundo y se mece.
        top = restTop + Math.round((float) Math.sin(net.minecraft.Util.getMillis() / 600.0D) * 2.0F);
        int mx = (int) ((mouseX - left) / scale);
        int my = (int) ((mouseY - top) / scale);
        tooltip = null;

        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(scale, scale, 1.0F);
        RenderSystem.enableBlend();
        SysUi.window(g, 0, 0, W, H, accent, 0.90F);
        Floating.glow(g, 0, 0, W, H, accent, 0.8F);
        drawHeader(g, mx, my);
        switch (tab) {
            case CHARACTER -> drawCharacter(g, mx, my);
            case SKILLS -> drawSkills(g, mx, my);
            case SPEC -> drawSpec(g, mx, my);
        }
        g.pose().popPose();

        if (dragging != null && dragMoved(mouseX, mouseY)) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            SkillBarHud.blitIcon(g, dragging.getId(), mouseX - 8, mouseY - 8, 16, 0.9F);
            g.pose().popPose();
        } else if (tooltip != null) {
            List<FormattedCharSequence> lines = new ArrayList<>();
            for (Component c : tooltip) {
                lines.addAll(font.split(c, 190));
            }
            g.renderTooltip(font, lines, mouseX, mouseY);
        }
    }

    private boolean dragMoved(double x, double y) {
        return Math.abs(x - pressX) > 3 || Math.abs(y - pressY) > 3;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void text(GuiGraphics g, Component c, int x, int y, int color) {
        g.drawString(font, c, x, y, color, false);
    }

    private void small(GuiGraphics g, Component c, float x, float y, int maxWidth, int color) {
        SysUi.small(g, font, c, x, y, maxWidth, color);
    }

    private void button(GuiGraphics g, int x, int y, int w, Component label, boolean enabled, int mx, int my) {
        SysUi.button(g, font, x, y, w, label, enabled, inside(mx, my, x, y, w, 16), accent);
    }

    private List<Tab> tabs() {
        return specPending() ? List.of(Tab.CHARACTER, Tab.SKILLS, Tab.SPEC) : List.of(Tab.CHARACTER, Tab.SKILLS);
    }

    private static int tabX(int index) {
        return 8 + index * 74;
    }

    private static int tabW(Tab t) {
        return t == Tab.SPEC ? 100 : 72;
    }

    private void drawHeader(GuiGraphics g, int mx, int my) {
        List<Tab> tabs = tabs();
        for (int i = 0; i < tabs.size(); i++) {
            Tab t = tabs.get(i);
            Component label = Component.translatable("screen.heavenhell.system." + t.name().toLowerCase(java.util.Locale.ROOT));
            int x = tabX(i);
            boolean active = tab == t;
            boolean hover = inside(mx, my, x, 6, tabW(t), 16);
            if (active) {
                g.fill(x, 21, x + tabW(t), 23, accent);
            }
            small(g, label, x + tabW(t) / 2.0F - Math.min(tabW(t) - 4, font.width(label) * 0.75F) / 2.0F, 11, tabW(t) - 4,
                    active || hover ? SysUi.TEXT : t == Tab.SPEC ? SysUi.GOOD : SysUi.SOFT);
        }
        SystemClass cls = ClientPlayerData.getSystemClass();
        Component name = cls == SystemClass.NONE ? Component.translatable("screen.heavenhell.status.no_class")
                : ClientPlayerData.getSubclass() != Subclass.NONE ? ClientPlayerData.getSubclass().getDisplayName() : cls.getDisplayName();
        Component head = Component.literal("").append(faction.getDisplayName()).append(" · ").append(name);
        int room = W - 16 - tabX(tabs.size() - 1) - tabW(tabs.get(tabs.size() - 1));
        small(g, head, W - 8 - Math.min(room, font.width(head) * 0.75F), 11, room, SysUi.SOFT);
        g.fill(8, 23, W - 8, 24, UiUtil.withAlpha(accent, 0.35F));
    }

    private void drawCharacter(GuiGraphics g, int mx, int my) {
        // ---- quién sos
        int cx = 62;
        SysUi.box(g, 8, 30, 108, 184, accent, false);
        String level = String.valueOf(ClientPlayerData.getLevel());
        small(g, Component.translatable("screen.heavenhell.system.level"), cx - 12, 36, 60, SysUi.SOFT);
        SysUi.scaled(g, font, Component.literal(level), cx - font.width(level) * 1.5F, 46, 3.0F, SysUi.TEXT);

        int rank = ClientPlayerData.getTitleRank();
        Component title = Component.translatable(TitleLadder.nameKey(rank, faction, ClientPlayerData.getSystemClass()));
        small(g, title, cx - Math.min(100, font.width(title) * 0.75F) / 2.0F, 74, 100, accent);

        int needed = ClientPlayerData.xpNeeded();
        float frac = Mth.clamp(ClientPlayerData.getXp() / (float) Math.max(1, needed), 0.0F, 1.0F);
        g.fill(16, 86, 108, 90, 0xFF1A2438);
        g.fill(16, 86, 16 + Math.round(92 * frac), 90, accent);
        Component xp = Component.translatable("screen.heavenhell.status.xp", ClientPlayerData.getXp(), needed);
        small(g, xp, cx - Math.min(100, font.width(xp) * 0.75F) / 2.0F, 94, 100, SysUi.SOFT);
        small(g, Component.translatable("screen.heavenhell.system.missions", ClientPlayerData.getMissionsDone()), 16, 108, 92, SysUi.SOFT);

        if (rank < TitleLadder.MAX_RANK) {
            int next = rank + 1;
            small(g, Component.translatable("title.heavenhell.next",
                    Component.translatable(TitleLadder.nameKey(next, faction, ClientPlayerData.getSystemClass()))), 16, 164, 92, accent);
            requirement(g, 176, Component.translatable("title.heavenhell.req.level", TitleLadder.level(next)),
                    ClientPlayerData.getLevel() >= TitleLadder.level(next));
            requirement(g, 187, Component.translatable("title.heavenhell.req.missions", ClientPlayerData.getMissionsDone(),
                    TitleLadder.missions(next)), ClientPlayerData.getMissionsDone() >= TitleLadder.missions(next));
            if (TitleLadder.abaddon(next) > 0) {
                requirement(g, 198, Component.translatable("title.heavenhell.req.abaddon", ClientPlayerData.getAbaddonKills(),
                        TitleLadder.abaddon(next)), ClientPlayerData.getAbaddonKills() >= TitleLadder.abaddon(next));
            }
        }

        // ---- atributos
        int free = free();
        text(g, Component.translatable("screen.heavenhell.status.points", free), 124, 32, free > 0 ? accent : SysUi.SOFT);
        SystemAttribute[] attrs = SystemAttribute.values();
        for (int i = 0; i < attrs.length; i++) {
            SystemAttribute a = attrs[i];
            int y = 45 + i * 29;
            int value = ClientPlayerData.getAttribute(a);
            int add = pending[i];
            SysUi.box(g, 122, y, 230, 26, accent, inside(mx, my, 122, y, 230, 26));
            Component name = Component.translatable(a.getNameKey());
            text(g, name, 128, y + 4, SysUi.TEXT);
            Component number = Component.literal(add > 0 ? value + " +" + add : String.valueOf(value));
            text(g, number, 306 - font.width(number), y + 4, add > 0 ? SysUi.GOOD : SysUi.TEXT);
            small(g, effect(a, value + add), 128, y + 16, 180, add > 0 ? SysUi.GOOD : SysUi.SOFT);
            SysUi.button(g, font, 312, y + 5, 16, Component.literal("-"), add > 0, inside(mx, my, 312, y + 5, 16, 16), accent);
            SysUi.button(g, font, 331, y + 5, 16, Component.literal("+"), free > 0 && value + add < Progression.MAX_ATTRIBUTE,
                    inside(mx, my, 331, y + 5, 16, 16), accent);
            if (inside(mx, my, 122, y, 186, 26)) {
                tooltip = List.of(name, effect(a, value + add), Component.translatable("screen.heavenhell.system.step_hint"));
            }
        }
        button(g, 122, 196, 90, Component.translatable("screen.heavenhell.system.recommend"), free > 0, mx, my);
        button(g, 216, 196, 60, Component.translatable("screen.heavenhell.system.undo"), pendingTotal() > 0, mx, my);
        button(g, 280, 196, 72, Component.translatable("screen.heavenhell.system.confirm"), pendingTotal() > 0, mx, my);
    }

    private Component effect(SystemAttribute attribute, int value) {
        double[] fx = Progression.effects(faction, attribute, value);
        Object[] args = new Object[fx.length];
        for (int i = 0; i < fx.length; i++) {
            args[i] = String.format(java.util.Locale.ROOT, "%.1f", fx[i]);
        }
        return Component.translatable(attribute.getEffectKey(), args);
    }

    private void requirement(GuiGraphics g, int y, Component c, boolean done) {
        g.fill(16, y + 1, 19, y + 4, done ? SysUi.GOOD : SysUi.BAD);
        small(g, c, 23, y, 88, done ? SysUi.GOOD : SysUi.SOFT);
    }

    private boolean unlocked(Skill skill) {
        return ClientPlayerData.getLevel() >= skill.getUnlockLevel() && skill.knownBy(ClientPlayerData.getSystemClass(),
                ClientPlayerData.getLearned(), ClientPlayerData.getFeats(), ClientPlayerData.getTitleRank());
    }

    /** Qué le falta: el nivel o la forma de conseguirla. */
    private Component lock(Skill skill, boolean detail) {
        String key = "screen.heavenhell.lock." + (detail ? "long." : "short.");
        if (ClientPlayerData.getLevel() < skill.getUnlockLevel()) {
            return Component.translatable("screen.heavenhell.skills.locked", skill.getUnlockLevel());
        }
        return switch (skill.getSource()) {
            case DEED -> Component.translatable(key + "deed", ClientPlayerData.getFeats(), skill.getFeatCost());
            case TOME -> Component.translatable(key + "tome." + ClientPlayerData.getSystemClass().getId());
            case ELITE -> Component.translatable(key + "elite");
            default -> Component.translatable(key + "relic");
        };
    }

    private int slotOf(Skill skill) {
        for (int i = 0; i < SkillManager.SLOTS; i++) {
            if (skill.getId().equals(ClientPlayerData.getEquipped(i))) {
                return i;
            }
        }
        return -1;
    }

    private static int slotAt(int mx, int my) {
        for (int i = 0; i < SkillManager.SLOTS; i++) {
            if (inside(mx, my, 8 + i * 31, SLOT_Y, 28, 28)) {
                return i;
            }
        }
        return -1;
    }

    private Skill skillAt(int mx, int my) {
        int y = LIST_TOP + 3;
        for (int i = scroll; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (y + row.height() > LIST_BOTTOM) {
                break;
            }
            if (row.skill() != null && inside(mx, my, 10, y, 140, row.height() - 1)) {
                return row.skill();
            }
            y += row.height();
        }
        return null;
    }

    private void drawSkills(GuiGraphics g, int mx, int my) {
        // ---- lista
        SysUi.box(g, 8, LIST_TOP, 148, LIST_BOTTOM - LIST_TOP, accent, false);
        Skill hovered = skillAt(mx, my);
        int y = LIST_TOP + 3;
        for (int i = scroll; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (y + row.height() > LIST_BOTTOM) {
                break;
            }
            Skill skill = row.skill();
            if (skill == null) {
                small(g, row.header(), 13, y + 4, 130, accent);
                int after = 16 + Math.round(Math.min(130, font.width(row.header()) * 0.75F));
                g.fill(after, y + 7, 150, y + 8, UiUtil.withAlpha(accent, 0.25F));
            } else {
                boolean open = unlocked(skill);
                if (skill == selected || skill == hovered) {
                    g.fill(10, y, 154, y + 19, UiUtil.withAlpha(accent, skill == selected ? 0.22F : 0.10F));
                }
                if (skill == selected) {
                    g.fill(10, y, 12, y + 19, accent);
                }
                SkillBarHud.blitIcon(g, skill.getId(), 14, y + 2, 16, open ? 1.0F : 0.3F);
                RenderSystem.enableBlend();
                int slot = slotOf(skill);
                Component tag = !open ? lock(skill, false)
                        : slot >= 0 ? ModKeybinds.SKILL_SLOTS[slot].getTranslatedKeyMessage() : Component.empty();
                int tagW = Math.round(Math.min(40, font.width(tag) * 0.75F));
                small(g, tag, 150 - tagW, y + 7, 40, open ? accent : SysUi.SOFT);
                small(g, skill.getName(), 34, y + 7, 112 - tagW, open ? SysUi.TEXT : SysUi.SOFT);
            }
            y += row.height();
        }
        if (maxScroll() > 0) {
            int track = LIST_BOTTOM - LIST_TOP - 4;
            int thumb = Math.max(16, track / (maxScroll() + 1));
            int ty = LIST_TOP + 2 + (track - thumb) * scroll / maxScroll();
            g.fill(153, ty, 155, ty + thumb, UiUtil.withAlpha(accent, 0.7F));
        }

        drawDetail(g, mx, my);

        // ---- espacios
        for (int i = 0; i < SkillManager.SLOTS; i++) {
            int x = 8 + i * 31;
            boolean hover = slotAt(mx, my) == i;
            SysUi.box(g, x, SLOT_Y, 28, 28, accent, hover || (dragging != null && !dragging.isPassive()));
            Skill skill = Skills.get(ClientPlayerData.getEquipped(i));
            if (skill != null) {
                SkillBarHud.blitIcon(g, skill.getId(), x + 6, SLOT_Y + 4, 16, 1.0F);
                RenderSystem.enableBlend();
                if (hover) {
                    tooltip = List.of(skill.getName(), Component.translatable("screen.heavenhell.tree.slot_hint"));
                }
            }
            Component key = ModKeybinds.SKILL_SLOTS[i].getTranslatedKeyMessage();
            small(g, key, x + 26 - Math.min(24, font.width(key) * 0.75F), SLOT_Y + 20, 24, SysUi.SOFT);
        }
        List<FormattedCharSequence> hint = font.split(Component.translatable("screen.heavenhell.system.drag_hint"), 200);
        for (int i = 0; i < Math.min(4, hint.size()); i++) {
            g.pose().pushPose();
            g.pose().translate(200, SLOT_Y + 4 + i * 7.5F, 0);
            g.pose().scale(0.75F, 0.75F, 1.0F);
            g.drawString(font, hint.get(i), 0, 0, SysUi.SOFT, false);
            g.pose().popPose();
        }
    }

    private void drawDetail(GuiGraphics g, int mx, int my) {
        SysUi.box(g, 162, LIST_TOP, 190, LIST_BOTTOM - LIST_TOP, accent, false);
        if (ClientPlayerData.getSystemClass() == SystemClass.NONE) {
            button(g, 197, 148, 120, Component.translatable("screen.heavenhell.status.choose_class"), true, mx, my);
        }
        if (selected == null) {
            return;
        }
        SysUi.box(g, 170, 36, 40, 40, accent, true);
        SkillBarHud.blitIcon(g, selected.getId(), 174, 40, 32, unlocked(selected) ? 1.0F : 0.35F);
        RenderSystem.enableBlend();
        List<FormattedCharSequence> name = font.split(selected.getName(), 128);
        int y = name.size() > 1 ? 39 : 44;
        for (int i = 0; i < Math.min(2, name.size()); i++) {
            g.drawString(font, name.get(i), 216, y, SysUi.TEXT, false);
            y += 10;
        }
        Component info = selected.isPassive() ? Component.translatable("screen.heavenhell.skills.kind.passive")
                : Component.translatable("screen.heavenhell.skills.cost", selected.getManaCost(), selected.getCooldownTicks() / 20);
        small(g, info, 216, y + 2, 130, accent);

        List<FormattedCharSequence> lines = font.split(selected.getDescription(), 232);
        g.pose().pushPose();
        g.pose().translate(171, 84, 0);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        for (int i = 0; i < Math.min(10, lines.size()); i++) {
            g.drawString(font, lines.get(i), 0, i * 10, SysUi.TEXT, false);
        }
        g.pose().popPose();
        if (lines.size() > 10 && inside(mx, my, 168, 82, 180, 76)) {
            tooltip = List.of(selected.getDescription());
        }

        if (!unlocked(selected)) {
            small(g, lock(selected, true), 171, 164, 172, SysUi.BAD);
        } else if (!selected.isPassive()) {
            button(g, 207, 158, 100, Component.translatable(slotOf(selected) >= 0
                    ? "screen.heavenhell.system.unequip" : "screen.heavenhell.system.equip"), true, mx, my);
        }
    }

    private static int cardWidth(int count) {
        return (344 - (count - 1) * 6) / Math.max(1, count);
    }

    private void drawSpec(GuiGraphics g, int mx, int my) {
        List<Subclass> specs = Subclass.of(ClientPlayerData.getSystemClass());
        small(g, Component.translatable("screen.heavenhell.system.choose"), 8, 28, 344, SysUi.SOFT);
        int w = cardWidth(specs.size());
        for (int i = 0; i < specs.size(); i++) {
            Subclass spec = specs.get(i);
            int x = 8 + i * (w + 6);
            int color = 0xFF000000 | spec.getColor();
            boolean hover = inside(mx, my, x, 38, w, 176);
            SysUi.box(g, x, 38, w, 176, color, hover);
            g.fill(x, 38, x + w, 40, color);
            Component name = spec.getDisplayName();
            small(g, name, x + w / 2.0F - Math.min(w - 6, font.width(name) * 0.75F) / 2.0F, 45, w - 6, color);

            List<FormattedCharSequence> lines = font.split(spec.getDescription(), (int) ((w - 8) / 0.7F));
            g.pose().pushPose();
            g.pose().translate(x + 4, 56, 0);
            g.pose().scale(0.7F, 0.7F, 1.0F);
            for (int l = 0; l < Math.min(8, lines.size()); l++) {
                g.drawString(font, lines.get(l), 0, l * 10, SysUi.TEXT, false);
            }
            g.pose().popPose();

            int y = 118;
            for (Skill skill : Skills.forClass(spec.getParent())) {
                if (skill.getSubclass() != spec || y > 170) {
                    continue;
                }
                SkillBarHud.blitIcon(g, skill.getId(), x + 4, y, 16, 1.0F);
                RenderSystem.enableBlend();
                small(g, skill.getName(), x + 23, y + 5, w - 27, SysUi.SOFT);
                if (inside(mx, my, x + 2, y - 1, w - 4, 18)) {
                    tooltip = List.of(skill.getName(), skill.getDescription());
                }
                y += 19;
            }
            if (tooltip == null && inside(mx, my, x, 54, w, 60)) {
                tooltip = List.of(spec.getDisplayName(), spec.getDescription());
            }
            button(g, x + 4, 193, w - 8, Component.translatable(confirming == spec
                    ? "screen.heavenhell.system.sure" : "screen.heavenhell.system.pick"), true, mx, my);
        }
    }

    // ------------------------------------------------------------------ entrada

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) ((mouseX - left) / scale);
        int my = (int) ((mouseY - top) / scale);
        List<Tab> tabs = tabs();
        for (int i = 0; i < tabs.size(); i++) {
            if (inside(mx, my, tabX(i), 6, tabW(tabs.get(i)), 16)) {
                tab = tabs.get(i);
                confirming = Subclass.NONE;
                HoloUi.ui(SoundEvents.UI_BUTTON_CLICK.get(), 1.1F, 0.5F);
                return true;
            }
        }
        pressX = mouseX;
        pressY = mouseY;
        return switch (tab) {
            case CHARACTER -> clickCharacter(mx, my);
            case SKILLS -> clickSkills(mx, my, button);
            case SPEC -> clickSpec(mx, my);
        };
    }

    private boolean clickCharacter(int mx, int my) {
        int step = hasControlDown() ? 1000 : hasShiftDown() ? 5 : 1;
        SystemAttribute[] attrs = SystemAttribute.values();
        for (int i = 0; i < attrs.length; i++) {
            int y = 45 + i * 29 + 5;
            if (inside(mx, my, 312, y, 16, 16)) {
                addPending(attrs[i], -step);
                return true;
            }
            if (inside(mx, my, 331, y, 16, 16)) {
                addPending(attrs[i], step);
                return true;
            }
        }
        if (inside(mx, my, 122, 196, 90, 16) && free() > 0) {
            recommend();
        } else if (inside(mx, my, 216, 196, 60, 16)) {
            java.util.Arrays.fill(pending, 0);
        } else if (inside(mx, my, 280, 196, 72, 16) && pendingTotal() > 0) {
            confirm();
        }
        return true;
    }

    private boolean clickSkills(int mx, int my, int button) {
        if (ClientPlayerData.getSystemClass() == SystemClass.NONE && inside(mx, my, 197, 148, 120, 16)) {
            onClose();
            com.heavenhell.client.ClientHoloClass.toggle();
            return true;
        }
        Skill skill = skillAt(mx, my);
        if (skill != null) {
            selected = skill;
            if (unlocked(skill) && !skill.isPassive()) {
                dragging = skill;
                dragFrom = -1;
            }
            HoloUi.ui(SoundEvents.UI_BUTTON_CLICK.get(), 1.3F, 0.4F);
            return true;
        }
        int slot = slotAt(mx, my);
        if (slot >= 0) {
            Skill there = Skills.get(ClientPlayerData.getEquipped(slot));
            if (button == 1) {
                equip(slot, null);
            } else if (there != null) {
                dragging = there;
                dragFrom = slot;
                selected = there;
            } else if (selected != null) {
                equip(slot, selected);
            }
            return true;
        }
        if (selected != null && unlocked(selected) && !selected.isPassive() && inside(mx, my, 207, 158, 100, 16)) {
            int current = slotOf(selected);
            if (current >= 0) {
                equip(current, null);
            } else {
                int target = 0;
                for (int i = 0; i < SkillManager.SLOTS; i++) {
                    if (Skills.get(ClientPlayerData.getEquipped(i)) == null) {
                        target = i;
                        break;
                    }
                }
                equip(target, selected);
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging != null) {
            if (dragMoved(mouseX, mouseY)) {
                int slot = slotAt((int) ((mouseX - left) / scale), (int) ((mouseY - top) / scale));
                if (slot >= 0 && slot != dragFrom) {
                    equip(slot, dragging);
                } else if (slot < 0 && dragFrom >= 0) {
                    equip(dragFrom, null);      // soltarla afuera la saca
                }
            }
            dragging = null;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private boolean clickSpec(int mx, int my) {
        List<Subclass> specs = Subclass.of(ClientPlayerData.getSystemClass());
        int w = cardWidth(specs.size());
        for (int i = 0; i < specs.size(); i++) {
            if (inside(mx, my, 8 + i * (w + 6) + 4, 193, w - 8, 16)) {
                Subclass spec = specs.get(i);
                if (confirming == spec) {
                    ModNetwork.sendToServer(new C2SChooseSubclassPacket(spec));
                    HoloUi.ui(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 1.0F);
                    confirming = Subclass.NONE;
                } else {
                    confirming = spec;
                    HoloUi.ui(SoundEvents.UI_BUTTON_CLICK.get(), 1.2F, 0.5F);
                }
                return true;
            }
        }
        confirming = Subclass.NONE;
        return true;
    }

    private void equip(int slot, Skill skill) {
        if (skill != null && (skill.isPassive() || !unlocked(skill))) {
            return;
        }
        ModNetwork.sendToServer(new C2SEquipSkillPacket(slot, skill == null ? "" : skill.getId()));
        HoloUi.ui(SoundEvents.AMETHYST_BLOCK_CHIME, skill == null ? 0.8F : 1.5F, 0.6F);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (tab == Tab.SKILLS) {
            scroll = Mth.clamp(scroll - (int) Math.signum(delta), 0, maxScroll());
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ModKeybinds.OPEN_SYSTEM.matches(keyCode, scanCode) || ModKeybinds.OPEN_SKILLS.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        // Con una habilidad elegida, apretar la tecla de un espacio la pone ahí.
        if (tab == Tab.SKILLS && selected != null) {
            for (int i = 0; i < SkillManager.SLOTS; i++) {
                if (ModKeybinds.SKILL_SLOTS[i].matches(keyCode, scanCode)) {
                    equip(i, selected);
                    return true;
                }
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
