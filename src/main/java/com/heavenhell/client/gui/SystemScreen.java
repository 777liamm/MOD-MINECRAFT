package com.heavenhell.client.gui;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.client.ModKeybinds;
import com.heavenhell.faction.Faction;
import com.heavenhell.gear.GearFamily;
import com.heavenhell.network.ModNetwork;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * La ventana del Sistema, con dos pestañas. Personaje: nivel, título y reparto de puntos (se preparan y se
 * confirman de una vez, o con el reparto recomendado de la clase). Habilidades: el camino de habilidades por
 * nivel, su detalle y los seis espacios. Todo se dibuja con pocas texturas, así que no pesa nada.
 */
public class SystemScreen extends Screen {

    public enum Tab {
        CHARACTER, SKILLS
    }

    private static final int W = 380;
    private static final int H = 236;
    private static final int COLUMNS = 4;
    private static final int CELL_W = 54;
    private static final int CELL_H = 47;
    private static final int ROWS_VISIBLE = 3;

    private final Faction faction;
    private final boolean light;
    private final ResourceLocation statsTex;
    private final ResourceLocation skillsTex;
    private final ResourceLocation widgetsTex;
    private final int textColor;
    private final int softColor;
    private final int accentColor;
    private final int goodColor;
    private final int badColor;

    private Tab tab;
    /** Puntos preparados y sin confirmar, por atributo. */
    private final int[] pending = new int[SystemAttribute.values().length];
    private List<Skill> skills = new ArrayList<>();
    private Skill selected;
    private int scrollRow;
    private float scale = 1.0F;
    private int left;
    private int top;
    private List<Component> tooltip;

    public SystemScreen(Tab tab) {
        super(Component.translatable("screen.heavenhell.system.title"));
        this.tab = tab;
        this.faction = ClientPlayerData.getFaction();
        this.light = faction == Faction.LIGHT;
        boolean mana = faction == Faction.AWAKENED;
        String kind = light ? "light" : mana ? "mana" : "dark";
        this.statsTex = gui("system_" + kind + "_stats");
        this.skillsTex = gui("system_" + kind + "_skills");
        this.widgetsTex = gui("system_" + kind + "_widgets");
        this.textColor = light ? 0xFF3A2C14 : mana ? 0xFFDCF2F0 : 0xFFE6DCE8;
        this.softColor = light ? 0xFF7A6844 : mana ? 0xFF86A8AC : 0xFF9C8AA4;
        this.accentColor = light ? 0xFF2F6FA8 : mana ? 0xFF74E8D4 : 0xFFB992FF;
        this.goodColor = light ? 0xFF23804A : 0xFF6FD08C;
        this.badColor = light ? 0xFFB03038 : 0xFFE0707A;
    }

    private static ResourceLocation gui(String name) {
        return new ResourceLocation(HeavenHellMod.MODID, "textures/gui/" + name + ".png");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        this.scale = Math.min(1.0F, Math.min((width - 8) / (float) W, (height - 8) / (float) H));
        this.left = Math.round((width - W * scale) / 2.0F);
        this.top = Math.round((height - H * scale) / 2.0F);
        this.skills = new ArrayList<>(Skills.availableList(ClientPlayerData.getSystemClass()));
        this.skills.sort(Comparator.comparingInt(Skill::getUnlockLevel));
        if (selected == null && !skills.isEmpty()) {
            selected = skills.get(0);
        }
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
        if (amount > 0) {
            amount = Math.min(amount, Math.min(free(), Progression.MAX_ATTRIBUTE - ClientPlayerData.getAttribute(attr) - pending[i]));
        } else {
            amount = Math.max(amount, -pending[i]);
        }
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
        g.fillGradient(0, 0, width, height, light ? 0x90101830 : faction == Faction.AWAKENED ? 0x90041014 : 0xA0080008, light ? 0xB0182440 : faction == Faction.AWAKENED ? 0xC0081C22 : 0xC0140418);
        int mx = (int) ((mouseX - left) / scale);
        int my = (int) ((mouseY - top) / scale);
        tooltip = null;

        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(scale, scale, 1.0F);
        RenderSystem.enableBlend();
        g.blit(tab == Tab.CHARACTER ? statsTex : skillsTex, 0, 0, 0.0F, 0.0F, W, H, 512, 256);

        drawTab(g, Tab.CHARACTER, 14, mx, my);
        drawTab(g, Tab.SKILLS, 88, mx, my);
        Component className = ClientPlayerData.getSystemClass() == SystemClass.NONE
                ? Component.translatable("screen.heavenhell.status.no_class")
                : ClientPlayerData.getSystemClass().getDisplayName();
        Component head = Component.literal("").append(faction.getDisplayName()).append(" · ").append(className);
        text(g, head, W - 16 - font.width(head), 15, softColor);

        if (tab == Tab.CHARACTER) {
            drawCharacter(g, mx, my);
        } else {
            drawSkills(g, mx, my);
        }
        g.pose().popPose();

        if (tooltip != null) {
            List<FormattedCharSequence> lines = new ArrayList<>();
            for (Component c : tooltip) {
                lines.addAll(font.split(c, 190));
            }
            g.renderTooltip(font, lines, mouseX, mouseY);
        }
    }

    private void text(GuiGraphics g, Component c, int x, int y, int color) {
        g.drawString(font, c, x, y, color, false);
    }

    private void centered(GuiGraphics g, Component c, int cx, int y, int color) {
        g.drawString(font, c, cx - font.width(c) / 2, y, color, false);
    }

    private void small(GuiGraphics g, Component c, int x, int y, int maxWidth, int color) {
        float s = Math.min(0.75F, maxWidth / (float) Math.max(1, font.width(c)));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(s, s, 1.0F);
        g.drawString(font, c, 0, 0, color, false);
        g.pose().popPose();
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Botón de ancho libre armado con tres tramos de la textura. */
    private void button(GuiGraphics g, int x, int y, int w, Component label, boolean enabled, int mx, int my) {
        int u = !enabled ? 48 : inside(mx, my, x, y, w, 16) ? 24 : 0;
        g.blit(widgetsTex, x, y, u, 0, 6, 16, 256, 128);
        g.blit(widgetsTex, x + 6, y, w - 12, 16, u + 6, 0, 12, 16, 256, 128);
        g.blit(widgetsTex, x + w - 6, y, u + 18, 0, 6, 16, 256, 128);
        centered(g, label, x + w / 2, y + 4, enabled ? (light ? 0xFF3A2C14 : 0xFFFFF0F4) : softColor);
    }

    private void square(GuiGraphics g, int x, int y, String sign, boolean enabled, int mx, int my) {
        int u = !enabled ? 28 : inside(mx, my, x, y, 14, 14) ? 14 : 0;
        g.blit(widgetsTex, x, y, u, 20, 14, 14, 256, 128);
        centered(g, Component.literal(sign), x + 7, y + 3, enabled ? (light ? 0xFF3A2C14 : 0xFFFFF0F4) : softColor);
    }

    private void drawTab(GuiGraphics g, Tab which, int x, int mx, int my) {
        boolean active = tab == which;
        g.blit(widgetsTex, x, 11, active ? 0 : 70, 36, 70, 16, 256, 128);
        Component label = Component.translatable(which == Tab.CHARACTER
                ? "screen.heavenhell.system.character" : "screen.heavenhell.system.skills");
        centered(g, label, x + 35, 15, active || inside(mx, my, x, 11, 70, 16) ? textColor : softColor);
        if (which == Tab.CHARACTER && ClientPlayerData.getPoints() > 0 && !active) {
            g.fill(x + 63, 12, x + 68, 17, 0xFFFFC83C);
        }
    }

    private void drawCharacter(GuiGraphics g, int mx, int my) {
        // ---- columna del personaje
        int cx = 71;
        UiUtil.drawTexture(g, light ? UiUtil.EMBLEM_LIGHT : faction == Faction.AWAKENED ? UiUtil.EMBLEM_MANA : UiUtil.EMBLEM_DARK, cx - 20, 38, 40, 40, 96, 96, 1.0F);
        RenderSystem.enableBlend();
        int rank = ClientPlayerData.getTitleRank();
        Component title = Component.translatable(TitleLadder.nameKey(rank, faction, ClientPlayerData.getSystemClass()));
        int tw = font.width(title);
        if (tw > 112) {
            small(g, title, cx - Math.min(112, Math.round(tw * 0.75F)) / 2, 85, 112, accentColor);
        } else {
            centered(g, title, cx, 84, accentColor);
        }
        centered(g, Component.translatable("hud.heavenhell.level", ClientPlayerData.getLevel()), cx, 95, textColor);

        int needed = ClientPlayerData.xpNeeded();
        float frac = Mth.clamp(ClientPlayerData.getXp() / (float) Math.max(1, needed), 0.0F, 1.0F);
        g.fill(18, 112, 124, 119, light ? 0xFF6A5530 : 0xFF050208);
        g.fill(19, 113, 123, 118, light ? 0xFFD6CAAA : 0xFF1C1020);
        g.fill(19, 113, 19 + Math.round(104 * frac), 118, light ? 0xFFE0A830 : faction == Faction.AWAKENED ? 0xFF4CC8B8 : 0xFF9A50E0);
        centered(g, Component.translatable("screen.heavenhell.status.xp", ClientPlayerData.getXp(), needed), cx, 123, softColor);
        centered(g, Component.translatable("screen.heavenhell.system.missions", ClientPlayerData.getMissionsDone()), cx, 137, softColor);

        if (rank < TitleLadder.MAX_RANK) {
            int next = rank + 1;
            small(g, Component.translatable("title.heavenhell.next",
                    Component.translatable(TitleLadder.nameKey(next, faction, ClientPlayerData.getSystemClass()))), 18, 158, 108, accentColor);
            requirement(g, 170, Component.translatable("title.heavenhell.req.level", TitleLadder.level(next)),
                    ClientPlayerData.getLevel() >= TitleLadder.level(next));
            requirement(g, 182, Component.translatable("title.heavenhell.req.missions", ClientPlayerData.getMissionsDone(),
                    TitleLadder.missions(next)), ClientPlayerData.getMissionsDone() >= TitleLadder.missions(next));
            if (TitleLadder.abaddon(next) > 0) {
                requirement(g, 194, Component.translatable("title.heavenhell.req.abaddon", ClientPlayerData.getAbaddonKills(),
                        TitleLadder.abaddon(next)), ClientPlayerData.getAbaddonKills() >= TitleLadder.abaddon(next));
            }
        }

        // ---- atributos
        int free = free();
        text(g, Component.translatable("screen.heavenhell.status.points", free), 146, 40, free > 0 ? accentColor : softColor);
        SystemAttribute[] attrs = SystemAttribute.values();
        for (int i = 0; i < attrs.length; i++) {
            SystemAttribute a = attrs[i];
            int y = 52 + i * 28;
            g.blit(widgetsTex, 148, y + 5, i * 16, 82, 16, 16, 256, 128);
            int value = ClientPlayerData.getAttribute(a);
            int add = pending[i];
            Component name = Component.translatable(a.getNameKey());
            text(g, name, 172, y + 4, textColor);
            Component number = Component.literal(add > 0 ? value + " +" + add : String.valueOf(value));
            text(g, number, 318 - font.width(number), y + 4, add > 0 ? goodColor : textColor);
            small(g, effect(a, value + add), 172, y + 17, 188, add > 0 ? goodColor : softColor);
            square(g, 326, y + 2, "-", add > 0, mx, my);
            square(g, 346, y + 2, "+", free > 0 && value + add < Progression.MAX_ATTRIBUTE, mx, my);
            if (inside(mx, my, 143, y, 180, 27)) {
                tooltip = List.of(name, effect(a, value + add),
                        Component.translatable("screen.heavenhell.system.step_hint"));
            }
        }
        button(g, 144, 201, 80, Component.translatable("screen.heavenhell.system.recommend"), free > 0, mx, my);
        button(g, 228, 201, 60, Component.translatable("screen.heavenhell.system.undo"), pendingTotal() > 0, mx, my);
        button(g, 292, 201, 72, Component.translatable("screen.heavenhell.system.confirm"), pendingTotal() > 0, mx, my);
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
        g.fill(18, y + 1, 22, y + 5, done ? goodColor : badColor);
        small(g, c, 27, y, 100, done ? goodColor : softColor);
    }

    private int cellX(int index) {
        int row = index / COLUMNS;
        int col = index % COLUMNS;
        // El camino va y vuelve, como una serpiente.
        if (row % 2 == 1) {
            col = COLUMNS - 1 - col;
        }
        return 18 + col * CELL_W;
    }

    private int cellY(int index) {
        // Con pocas filas, el camino queda centrado en su panel.
        int rows = Math.min(ROWS_VISIBLE, (skills.size() + COLUMNS - 1) / COLUMNS);
        return 41 + (ROWS_VISIBLE - Math.max(1, rows)) * CELL_H / 2 + (index / COLUMNS - scrollRow) * CELL_H;
    }

    private boolean visible(int index) {
        int row = index / COLUMNS - scrollRow;
        return row >= 0 && row < ROWS_VISIBLE;
    }

    private int maxScroll() {
        return Math.max(0, (skills.size() + COLUMNS - 1) / COLUMNS - ROWS_VISIBLE);
    }

    private Skill skillAt(int mx, int my) {
        for (int i = 0; i < skills.size(); i++) {
            if (visible(i) && inside(mx, my, cellX(i) + 8, cellY(i), 30, 30)) {
                return skills.get(i);
            }
        }
        return null;
    }

    private static int slotAt(int mx, int my) {
        for (int i = 0; i < SkillManager.SLOTS; i++) {
            if (inside(mx, my, 20 + i * 37, 194, 26, 26)) {
                return i;
            }
        }
        return -1;
    }

    private boolean unlocked(Skill skill) {
        return ClientPlayerData.getLevel() >= skill.getUnlockLevel();
    }

    private boolean equipped(Skill skill) {
        for (int i = 0; i < SkillManager.SLOTS; i++) {
            if (skill.getId().equals(ClientPlayerData.getEquipped(i))) {
                return true;
            }
        }
        return false;
    }

    private void drawSkills(GuiGraphics g, int mx, int my) {
        if (ClientPlayerData.getSystemClass() == SystemClass.NONE) {
            button(g, 66, 100, 120, Component.translatable("screen.heavenhell.status.choose_class"), true, mx, my);
        }
        // Camino que une las habilidades en orden de nivel.
        for (int i = 1; i < skills.size(); i++) {
            if (!visible(i) || !visible(i - 1)) {
                continue;
            }
            int color = unlocked(skills.get(i)) ? (light ? 0xFFD29A2C : faction == Faction.AWAKENED ? 0xFF3C9CA0 : 0xFFB0304E) : (light ? 0xFFC4BBA2 : 0xFF3C2C40);
            int x0 = cellX(i - 1) + 23;
            int y0 = cellY(i - 1) + 13;
            int x1 = cellX(i) + 23;
            int y1 = cellY(i) + 13;
            if (y0 == y1) {
                g.fill(Math.min(x0, x1), y0 - 1, Math.max(x0, x1), y0 + 1, color);
            } else {
                g.fill(x0 - 1, y0, x0 + 1, y1, color);
            }
        }
        Skill hovered = skillAt(mx, my);
        for (int i = 0; i < skills.size(); i++) {
            if (!visible(i)) {
                continue;
            }
            Skill skill = skills.get(i);
            int x = cellX(i) + 10;
            int y = cellY(i);
            boolean open = unlocked(skill);
            int u = skill == selected ? 26 : !open ? 52 : skill == hovered ? 78 : 0;
            RenderSystem.enableBlend();
            g.blit(widgetsTex, x, y, u, 54, 26, 26, 256, 128);
            SkillBarHud.blitIcon(g, skill.getId(), x + 5, y + 5, 16, open ? 1.0F : 0.3F);
            RenderSystem.enableBlend();
            Component under = !open ? Component.translatable("screen.heavenhell.skills.locked", skill.getUnlockLevel())
                    : skill.isPassive() ? Component.translatable("screen.heavenhell.skills.kind.passive")
                    : equipped(skill) ? Component.translatable("screen.heavenhell.system.equipped")
                    : Component.translatable("screen.heavenhell.system.ready");
            int color = !open ? softColor : equipped(skill) ? goodColor : textColor;
            int w = Math.min(50, Math.round(font.width(under) * 0.75F));
            small(g, under, x + 13 - w / 2, y + 30, 50, color);
        }
        if (maxScroll() > 0) {
            small(g, Component.translatable("screen.heavenhell.system.scroll"), 18, 177, 220, softColor);
        }

        drawDetail(g, mx, my);

        // ---- espacios
        for (int i = 0; i < SkillManager.SLOTS; i++) {
            int x = 20 + i * 37;
            boolean hover = slotAt(mx, my) == i;
            RenderSystem.enableBlend();
            g.blit(widgetsTex, x, 194, hover ? 78 : 0, 54, 26, 26, 256, 128);
            Skill skill = Skills.get(ClientPlayerData.getEquipped(i));
            if (skill != null) {
                SkillBarHud.blitIcon(g, skill.getId(), x + 5, 199, 16, 1.0F);
                if (hover) {
                    tooltip = List.of(skill.getName(), Component.translatable("screen.heavenhell.tree.slot_hint"));
                }
            }
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            Component key = ModKeybinds.SKILL_SLOTS[i].getTranslatedKeyMessage();
            g.drawString(font, key, x + 27 - font.width(key), 213, light ? 0xFF3A2C14 : 0xFFFFFFFF, !light);
            g.pose().popPose();
        }
    }

    private void drawDetail(GuiGraphics g, int mx, int my) {
        if (selected == null) {
            return;
        }
        int cx = 309;
        SkillBarHud.blitIcon(g, selected.getId(), cx - 12, 48, 24, unlocked(selected) ? 1.0F : 0.35F);
        RenderSystem.enableBlend();
        List<FormattedCharSequence> name = font.split(selected.getName(), 108);
        int y = 82;
        for (int i = 0; i < Math.min(2, name.size()); i++) {
            g.drawString(font, name.get(i), cx - font.width(name.get(i)) / 2, y, textColor, false);
            y += 10;
        }
        Component info = selected.isPassive() ? Component.translatable("screen.heavenhell.skills.kind.passive")
                : Component.translatable("screen.heavenhell.skills.cost", selected.getManaCost(), selected.getCooldownTicks() / 20);
        int w = Math.min(108, Math.round(font.width(info) * 0.75F));
        small(g, info, cx - w / 2, 111, 108, accentColor);

        // La descripción va en letra chica para que entre completa.
        g.pose().pushPose();
        g.pose().translate(255, 122, 0);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        List<FormattedCharSequence> lines = font.split(selected.getDescription(), 144);
        for (int i = 0; i < Math.min(10, lines.size()); i++) {
            g.drawString(font, lines.get(i), 0, i * 10, textColor, false);
        }
        g.pose().popPose();
        if (lines.size() > 10 && inside(mx, my, 252, 120, 114, 78)) {
            tooltip = List.of(selected.getDescription());
        }

        if (!unlocked(selected)) {
            centered(g, Component.translatable("screen.heavenhell.skills.locked", selected.getUnlockLevel()), cx, 206, badColor);
        } else if (!selected.isPassive()) {
            boolean on = equipped(selected);
            button(g, 259, 203, 100, Component.translatable(on ? "screen.heavenhell.system.unequip" : "screen.heavenhell.system.equip"),
                    true, mx, my);
        }
    }

    // ------------------------------------------------------------------ entrada

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) ((mouseX - left) / scale);
        int my = (int) ((mouseY - top) / scale);
        if (inside(mx, my, 14, 11, 70, 16) || inside(mx, my, 88, 11, 70, 16)) {
            tab = mx < 86 ? Tab.CHARACTER : Tab.SKILLS;
            HoloUi.ui(SoundEvents.UI_BUTTON_CLICK.get(), 1.1F, 0.5F);
            return true;
        }
        if (tab == Tab.CHARACTER) {
            return clickCharacter(mx, my);
        }
        return clickSkills(mx, my, button);
    }

    private boolean clickCharacter(int mx, int my) {
        int step = hasControlDown() ? 1000 : hasShiftDown() ? 5 : 1;
        SystemAttribute[] attrs = SystemAttribute.values();
        for (int i = 0; i < attrs.length; i++) {
            int y = 52 + i * 28 + 2;
            if (inside(mx, my, 326, y, 14, 14)) {
                addPending(attrs[i], -step);
                return true;
            }
            if (inside(mx, my, 346, y, 14, 14)) {
                addPending(attrs[i], step);
                return true;
            }
        }
        if (inside(mx, my, 144, 201, 80, 16) && free() > 0) {
            recommend();
        } else if (inside(mx, my, 228, 201, 60, 16)) {
            java.util.Arrays.fill(pending, 0);
        } else if (inside(mx, my, 292, 201, 72, 16) && pendingTotal() > 0) {
            confirm();
        }
        return true;
    }

    private boolean clickSkills(int mx, int my, int button) {
        if (ClientPlayerData.getSystemClass() == SystemClass.NONE && inside(mx, my, 66, 100, 120, 16)) {
            onClose();
            com.heavenhell.client.ClientHoloClass.toggle();
            return true;
        }
        Skill skill = skillAt(mx, my);
        if (skill != null) {
            selected = skill;
            HoloUi.ui(SoundEvents.UI_BUTTON_CLICK.get(), 1.3F, 0.4F);
            return true;
        }
        int slot = slotAt(mx, my);
        if (slot >= 0) {
            if (button == 1) {
                equip(slot, null);
            } else if (selected != null) {
                equip(slot, selected);
            }
            return true;
        }
        if (selected != null && unlocked(selected) && !selected.isPassive() && inside(mx, my, 259, 203, 100, 16)) {
            if (equipped(selected)) {
                for (int i = 0; i < SkillManager.SLOTS; i++) {
                    if (selected.getId().equals(ClientPlayerData.getEquipped(i))) {
                        equip(i, null);
                    }
                }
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
            scrollRow = Mth.clamp(scrollRow - (int) Math.signum(delta), 0, maxScroll());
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
