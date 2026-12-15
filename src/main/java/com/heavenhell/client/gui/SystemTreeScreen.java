package com.heavenhell.client.gui;

import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.client.ModKeybinds;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.C2SEquipSkillPacket;
import com.heavenhell.network.packet.C2SSpendPointPacket;
import com.heavenhell.progression.Progression;
import com.heavenhell.progression.SystemAttribute;
import com.heavenhell.skill.Skill;
import com.heavenhell.skill.SkillManager;
import com.heavenhell.skill.Skills;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * Árbol de atributos y habilidades (tecla K), a la manera de Path of Exile: un mapa que se arrastra y se
 * acerca, con cinco ramas de atributos y una rama con las habilidades de tu clase. Cada nodo de atributo
 * tiene 5 rangos (un punto cada uno); se compran en orden, de adentro hacia afuera.
 */
public class SystemTreeScreen extends Screen {

    private static final int RANKS = 5;
    private static final int NODES = Progression.MAX_ATTRIBUTE / RANKS;
    private static final int SLOT = 24;
    private static final int GAP = 4;

    private record Node(int kind, SystemAttribute attr, int index, Skill skill, double x, double y, int radius) {
        static final int CENTER = 0;
        static final int ATTR = 1;
        static final int SKILL = 2;
    }

    private record Link(Node a, Node b) {
    }

    private final long openedAt = Util.getMillis();
    private final Faction faction;
    private final List<Node> nodes = new ArrayList<>();
    private final List<Link> links = new ArrayList<>();
    private double panX;
    private double panY;
    private float zoom = 0.9F;
    private double pressX;
    private double pressY;
    private boolean dragged;
    private boolean pressedOnSlot;
    private Skill selected;

    public SystemTreeScreen() {
        super(Component.translatable("screen.heavenhell.tree.title"));
        this.faction = ClientPlayerData.getFaction();
        buildTree();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ estructura

    private void buildTree() {
        Node center = new Node(Node.CENTER, null, 0, null, 0.0D, 0.0D, 16);
        nodes.add(center);

        SystemAttribute[] attrs = SystemAttribute.values();
        for (int i = 0; i < attrs.length; i++) {
            double angle = Math.toRadians(-90.0D + 72.0D * i);
            double dx = Math.cos(angle);
            double dy = Math.sin(angle);
            Node previous = center;
            for (int k = 0; k < NODES; k++) {
                double dist = 64.0D + k * 24.0D;
                double wiggle = Math.sin(k * 0.9D + i) * 5.0D;
                double x = dx * dist - dy * wiggle;
                double y = dy * dist + dx * wiggle;
                boolean milestone = (k + 1) % 5 == 0;
                Node node = new Node(Node.ATTR, attrs[i], k, null, x, y, milestone ? 10 : 7);
                nodes.add(node);
                links.add(new Link(previous, node));
                previous = node;
            }
        }

        List<Skill> skills = new ArrayList<>(Skills.availableList(ClientPlayerData.getSystemClass()));
        skills.sort(java.util.Comparator.comparingInt(Skill::getUnlockLevel));
        Node previous = center;
        for (int j = 0; j < skills.size(); j++) {
            double dist = 76.0D + j * 40.0D;
            double wiggle = Math.sin(j * 1.3D) * 8.0D;
            Node node = new Node(Node.SKILL, null, j, skills.get(j), wiggle, dist, 13);
            nodes.add(node);
            links.add(new Link(previous, node));
            previous = node;
        }
    }

    private static int rankOf(SystemAttribute attr, int index) {
        return Mth.clamp(ClientPlayerData.getAttribute(attr) - index * RANKS, 0, RANKS);
    }

    private static boolean isFrontier(Node node) {
        if (node.kind != Node.ATTR) {
            return false;
        }
        return rankOf(node.attr, node.index) < RANKS && (node.index == 0 || rankOf(node.attr, node.index - 1) == RANKS);
    }

    private static boolean unlocked(Node node) {
        if (node.kind == Node.SKILL) {
            return ClientPlayerData.getLevel() >= node.skill.getUnlockLevel();
        }
        if (node.kind == Node.ATTR) {
            return rankOf(node.attr, node.index) > 0;
        }
        return true;
    }

    // ------------------------------------------------------------------ coordenadas

    private double sx(double wx) {
        return width / 2.0D + (wx - panX) * zoom;
    }

    private double sy(double wy) {
        return height / 2.0D + (wy - panY) * zoom;
    }

    private Node nodeAt(double mx, double my) {
        Node best = null;
        double bestDist = Double.MAX_VALUE;
        for (Node node : nodes) {
            double r = node.radius * zoom + 3.0D;
            double dx = sx(node.x) - mx;
            double dy = sy(node.y) - my;
            double d = dx * dx + dy * dy;
            if (d <= r * r && d < bestDist) {
                best = node;
                bestDist = d;
            }
        }
        return best;
    }

    private int slotX(int slot) {
        int total = SkillManager.SLOTS * SLOT + (SkillManager.SLOTS - 1) * GAP;
        return (width - total) / 2 + slot * (SLOT + GAP);
    }

    private int slotY() {
        return height - SLOT - 22;
    }

    private int slotAt(double mx, double my) {
        for (int i = 0; i < SkillManager.SLOTS; i++) {
            int x = slotX(i);
            if (mx >= x && mx < x + SLOT && my >= slotY() && my < slotY() + SLOT) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ dibujo

    private static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.floor(Math.sqrt(r * r - dy * dy) + 0.3D);
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    private static void ring(GuiGraphics g, int cx, int cy, int r, int color, double from, double to) {
        int steps = Math.max(12, (int) (r * 7));
        for (int i = 0; i < steps; i++) {
            double t = i / (double) steps;
            if (t < from || t > to) {
                continue;
            }
            double a = -Math.PI / 2.0D + t * Math.PI * 2.0D;
            int x = cx + (int) Math.round(Math.cos(a) * r);
            int y = cy + (int) Math.round(Math.sin(a) * r);
            g.fill(x, y, x + 1, y + 1, color);
        }
    }

    private static void line(GuiGraphics g, double x0, double y0, double x1, double y1, int color, int thick) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy))));
        int half = thick / 2;
        for (int i = 0; i <= steps; i++) {
            int x = (int) Math.round(x0 + dx * i / steps);
            int y = (int) Math.round(y0 + dy * i / steps);
            g.fill(x - half, y - half, x - half + thick, y - half + thick, color);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        SystemTheme theme = SystemTheme.forFaction(faction);
        long now = Util.getMillis();
        float fade = Mth.clamp((now - openedAt) / 300.0F, 0.0F, 1.0F);
        boolean dark = theme.kind() == SystemTheme.Kind.DARK;
        int accent = 0xFF000000 | theme.glow();

        g.fillGradient(0, 0, width, height, dark ? 0xF0080510 : 0xF00A1020, dark ? 0xF0140820 : 0xF0141C34);
        drawStars(g, dark);

        // Conexiones
        for (Link link : links) {
            double ax = sx(link.a.x);
            double ay = sy(link.a.y);
            double bx = sx(link.b.x);
            double by = sy(link.b.y);
            if (outside(ax, ay, bx, by)) {
                continue;
            }
            boolean lit = unlocked(link.b);
            line(g, ax, ay, bx, by, lit ? accent : 0x55808090, lit ? 2 : 1);
        }

        Node hovered = nodeAt(mouseX, mouseY);
        for (Node node : nodes) {
            drawNode(g, theme, node, node == hovered, now);
        }

        drawInfoPanel(g, theme);
        drawSlots(g, theme, mouseX, mouseY);

        Font f = font;
        Component hint = Component.translatable("screen.heavenhell.tree.hint");
        g.drawString(f, hint, 10, height - 12, 0x99FFFFFF, false);

        if (slotAt(mouseX, mouseY) < 0 && hovered != null) {
            drawTooltip(g, theme, hovered, mouseX, mouseY);
        } else {
            int slot = slotAt(mouseX, mouseY);
            Skill skill = slot >= 0 ? Skills.get(ClientPlayerData.getEquipped(slot)) : null;
            if (skill != null) {
                List<Component> lines = new ArrayList<>();
                lines.add(skill.getName());
                lines.add(Component.translatable("screen.heavenhell.tree.slot_hint"));
                drawLines(g, theme, lines, mouseX, mouseY);
            }
        }
        if (fade < 1.0F) {
            g.fill(0, 0, width, height, UiUtil.withAlpha(0xFF000000, 1.0F - fade));
        }
    }

    private boolean outside(double ax, double ay, double bx, double by) {
        return (ax < -30 && bx < -30) || (ax > width + 30 && bx > width + 30)
                || (ay < -30 && by < -30) || (ay > height + 30 && by > height + 30);
    }

    private void drawStars(GuiGraphics g, boolean dark) {
        long seed = 1234567L;
        for (int i = 0; i < 90; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            double px = ((seed >>> 33) % 2000) / 2000.0D;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            double py = ((seed >>> 33) % 2000) / 2000.0D;
            double depth = 0.15D + (i % 5) * 0.05D;
            int x = (int) Math.floorMod((long) (px * width - panX * zoom * depth), (long) Math.max(1, width));
            int y = (int) Math.floorMod((long) (py * height - panY * zoom * depth), (long) Math.max(1, height));
            int a = 40 + (i % 4) * 25;
            g.fill(x, y, x + 1, y + 1, (a << 24) | (dark ? 0xD8B8FF : 0xBFD8FF));
        }
    }

    private void drawNode(GuiGraphics g, SystemTheme theme, Node node, boolean hovered, long now) {
        double dx = sx(node.x);
        double dy = sy(node.y);
        int r = Math.max(3, Math.round(node.radius * zoom));
        if (dx < -r - 4 || dx > width + r + 4 || dy < -r - 4 || dy > height + r + 4) {
            return;
        }
        int cx = (int) Math.round(dx);
        int cy = (int) Math.round(dy);
        int accent = 0xFF000000 | theme.glow();
        int border = 0xFF000000 | theme.border();

        switch (node.kind) {
            case Node.CENTER -> {
                disc(g, cx, cy, r + 3, 0x66000000 | (theme.glow() & 0xFFFFFF));
                disc(g, cx, cy, r, 0xFF0A0A14);
                ring(g, cx, cy, r, border, 0.0D, 1.0D);
                float xp = Mth.clamp(ClientPlayerData.getXp() / (float) Math.max(1, ClientPlayerData.xpNeeded()), 0.0F, 1.0F);
                ring(g, cx, cy, r + 3, accent, 0.0D, xp);
                String level = String.valueOf(ClientPlayerData.getLevel());
                g.drawString(font, level, cx - font.width(level) / 2, cy - 4, 0xFFFFFFFF, true);
            }
            case Node.ATTR -> {
                int rank = rankOf(node.attr, node.index);
                boolean frontier = isFrontier(node);
                boolean canBuy = frontier && ClientPlayerData.getPoints() > 0;
                int fill = rank >= RANKS ? accent : rank > 0 ? UiUtil.withAlpha(accent, 0.55F) : 0xFF14141E;
                if (canBuy) {
                    float pulse = 0.5F + 0.5F * (float) Math.sin(now / 240.0D);
                    disc(g, cx, cy, r + 2, UiUtil.withAlpha(accent, 0.25F + 0.35F * pulse));
                }
                disc(g, cx, cy, r, fill);
                disc(g, cx, cy, Math.max(1, r - 2), rank >= RANKS ? 0xFFFFFFFF : rank > 0 ? UiUtil.withAlpha(0xFFFFFFFF, 0.35F) : 0xFF0C0C14);
                ring(g, cx, cy, r, hovered ? 0xFFFFFFFF : (rank > 0 || frontier ? border : 0x88808090), 0.0D, 1.0D);
                if (rank > 0 && rank < RANKS) {
                    ring(g, cx, cy, r + 2, accent, 0.0D, rank / (double) RANKS);
                }
                if (node.radius >= 10) {
                    String label = String.valueOf((node.index + 1) * RANKS);
                    g.pose().pushPose();
                    g.pose().translate(cx - font.width(label) * 0.25F, cy - 2, 0);
                    g.pose().scale(0.5F, 0.5F, 1.0F);
                    g.drawString(font, label, 0, 0, rank >= RANKS ? 0xFF101018 : 0xCCFFFFFF, false);
                    g.pose().popPose();
                }
            }
            case Node.SKILL -> {
                boolean open = ClientPlayerData.getLevel() >= node.skill.getUnlockLevel();
                boolean sel = node.skill == selected;
                disc(g, cx, cy, r + 2, sel ? 0xFFFFFFFF : open ? UiUtil.withAlpha(accent, 0.5F) : 0x55808090);
                disc(g, cx, cy, r, 0xFF0A0A14);
                ring(g, cx, cy, r, hovered ? 0xFFFFFFFF : open ? border : 0x88808090, 0.0D, 1.0D);
                int size = Math.max(8, Math.round(16 * zoom));
                SkillBarHud.blitIcon(g, node.skill.getId(), cx - size / 2, cy - size / 2, size, open ? 1.0F : 0.35F);
                if (!open) {
                    String lv = String.valueOf(node.skill.getUnlockLevel());
                    g.drawString(font, lv, cx - font.width(lv) / 2, cy + r + 3, 0xAAFFFFFF, false);
                }
            }
            default -> {
            }
        }
    }

    private void drawInfoPanel(GuiGraphics g, SystemTheme theme) {
        int x = 10;
        int y = 10;
        int w = 150;
        int h = 52;
        UiUtil.drawPanel(g, x, y, w, h, theme, 0.92F, 0.3F);
        g.drawString(font, Component.translatable("hud.heavenhell.level", ClientPlayerData.getLevel()), x + 10, y + 9, theme.text(), false);
        float xp = Mth.clamp(ClientPlayerData.getXp() / (float) Math.max(1, ClientPlayerData.xpNeeded()), 0.0F, 1.0F);
        g.fill(x + 10, y + 21, x + w - 10, y + 25, 0xFF111118);
        g.fill(x + 10, y + 21, x + 10 + Math.round((w - 20) * xp), y + 25, 0xFF000000 | theme.border());
        Component points = Component.translatable("screen.heavenhell.tree.points", ClientPlayerData.getPoints());
        g.drawString(font, points, x + 10, y + 32, theme.text(), false);
        drawTitlePanel(g, theme, x, y + h + 4, w);
    }

    /** Título actual y lo que falta para el siguiente: nivel, misiones y victorias contra Abadón. */
    private void drawTitlePanel(GuiGraphics g, SystemTheme theme, int x, int y, int w) {
        int rank = ClientPlayerData.getTitleRank();
        Component current = Component.translatable(com.heavenhell.title.TitleLadder.nameKey(rank,
                ClientPlayerData.getFaction(), ClientPlayerData.getSystemClass()));
        boolean last = rank >= com.heavenhell.title.TitleLadder.MAX_RANK;
        int h = last ? 30 : 74;
        UiUtil.drawPanel(g, x, y, w, h, theme, 0.92F, 0.2F);
        g.drawString(font, Component.translatable("title.heavenhell.panel"), x + 10, y + 7, theme.title(), false);
        g.drawString(font, current, x + 10, y + 18, theme.text(), false);
        if (last) {
            return;
        }
        int next = rank + 1;
        Component nextName = Component.translatable(com.heavenhell.title.TitleLadder.nameKey(next,
                ClientPlayerData.getFaction(), ClientPlayerData.getSystemClass()));
        g.drawString(font, Component.translatable("title.heavenhell.next", nextName), x + 10, y + 31, theme.accent(), false);
        reqLine(g, x + 10, y + 42, Component.translatable("title.heavenhell.req.level", com.heavenhell.title.TitleLadder.level(next)),
                ClientPlayerData.getLevel() >= com.heavenhell.title.TitleLadder.level(next));
        reqLine(g, x + 10, y + 52, Component.translatable("title.heavenhell.req.missions", ClientPlayerData.getMissionsDone(),
                com.heavenhell.title.TitleLadder.missions(next)),
                ClientPlayerData.getMissionsDone() >= com.heavenhell.title.TitleLadder.missions(next));
        if (com.heavenhell.title.TitleLadder.abaddon(next) > 0) {
            reqLine(g, x + 10, y + 62, Component.translatable("title.heavenhell.req.abaddon", ClientPlayerData.getAbaddonKills(),
                    com.heavenhell.title.TitleLadder.abaddon(next)),
                    ClientPlayerData.getAbaddonKills() >= com.heavenhell.title.TitleLadder.abaddon(next));
        }
    }

    private void reqLine(GuiGraphics g, int x, int y, Component text, boolean done) {
        g.drawString(font, text, x, y, done ? 0xFF6FD08C : 0xFFE0707A, false);
    }

    private void drawSlots(GuiGraphics g, SystemTheme theme, int mouseX, int mouseY) {
        for (int i = 0; i < SkillManager.SLOTS; i++) {
            int x = slotX(i);
            int y = slotY();
            boolean hover = slotAt(mouseX, mouseY) == i;
            g.fill(x, y, x + SLOT, y + SLOT, 0xCC000000);
            UiUtil.outline(g, x, y, SLOT, SLOT, hover && selected != null ? 0xFFFFFFFF : UiUtil.withAlpha(theme.border(), 0.9F));
            Skill skill = Skills.get(ClientPlayerData.getEquipped(i));
            if (skill != null) {
                SkillBarHud.blitIcon(g, skill.getId(), x + 4, y + 4, 16, 1.0F);
            }
            Component key = ModKeybinds.SKILL_SLOTS[i].getTranslatedKeyMessage();
            g.drawString(font, key, x + SLOT / 2 - font.width(key) / 2, y + SLOT + 2, 0xB0FFFFFF, false);
        }
    }

    private void drawTooltip(GuiGraphics g, SystemTheme theme, Node node, int mx, int my) {
        List<Component> lines = new ArrayList<>();
        switch (node.kind) {
            case Node.CENTER -> {
                lines.add(Component.translatable("screen.heavenhell.tree.center"));
                lines.add(Component.translatable("hud.heavenhell.level", ClientPlayerData.getLevel()));
            }
            case Node.ATTR -> {
                int total = ClientPlayerData.getAttribute(node.attr);
                lines.add(Component.translatable(node.attr.getNameKey()));
                lines.add(Component.translatable("screen.heavenhell.tree.rank", rankOf(node.attr, node.index), RANKS));
                lines.add(Component.translatable("screen.heavenhell.tree.total", total, Progression.MAX_ATTRIBUTE));
                lines.add(Component.translatable(node.attr.getEffectKey()));
                if (isFrontier(node)) {
                    lines.add(Component.translatable("screen.heavenhell.tree.buy"));
                } else if (rankOf(node.attr, node.index) >= RANKS) {
                    lines.add(Component.translatable("screen.heavenhell.tree.full"));
                } else {
                    lines.add(Component.translatable("screen.heavenhell.tree.locked_node"));
                }
            }
            case Node.SKILL -> {
                Skill skill = node.skill;
                lines.add(skill.getName());
                lines.add(skill.getDescription());
                if (skill.getSystemClass() == com.heavenhell.classes.SystemClass.NONE) {
                    lines.add(Component.translatable("screen.heavenhell.skills.general"));
                }
                if (ClientPlayerData.getLevel() < skill.getUnlockLevel()) {
                    lines.add(Component.translatable("screen.heavenhell.skills.locked", skill.getUnlockLevel()));
                } else if (skill.isPassive()) {
                    lines.add(Component.translatable("screen.heavenhell.skills.kind.passive"));
                } else {
                    lines.add(Component.translatable("screen.heavenhell.skills.cost", skill.getManaCost(), skill.getCooldownTicks() / 20));
                    lines.add(Component.translatable("screen.heavenhell.tree.select_skill"));
                }
            }
            default -> {
            }
        }
        drawLines(g, theme, lines, mx, my);
    }

    private void drawLines(GuiGraphics g, SystemTheme theme, List<Component> lines, int mx, int my) {
        int w = 120;
        for (Component line : lines) {
            w = Math.max(w, Math.min(220, font.width(line)));
        }
        List<net.minecraft.util.FormattedCharSequence> wrapped = new ArrayList<>();
        for (Component line : lines) {
            wrapped.addAll(font.split(line, w));
        }
        int h = wrapped.size() * 10 + 16;
        int pw = w + 20;
        int x = Mth.clamp(mx + 14, 4, Math.max(4, width - pw - 4));
        int y = Mth.clamp(my + 12, 4, Math.max(4, height - h - 4));
        UiUtil.drawPanel(g, x, y, pw, h, theme, 0.96F, 0.3F);
        int ty = y + 8;
        for (net.minecraft.util.FormattedCharSequence seq : wrapped) {
            g.drawString(font, seq, x + 10, ty, theme.text(), false);
            ty += 10;
        }
    }

    // ------------------------------------------------------------------ entrada

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        pressX = mx;
        pressY = my;
        dragged = false;
        pressedOnSlot = false;
        int slot = slotAt(mx, my);
        if (slot >= 0) {
            pressedOnSlot = true;
            if (button == 1) {
                ModNetwork.sendToServer(new C2SEquipSkillPacket(slot, ""));
                HoloUi.ui(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.get(), 0.9F, 0.5F);
            } else if (button == 0 && selected != null) {
                ModNetwork.sendToServer(new C2SEquipSkillPacket(slot, selected.getId()));
                HoloUi.ui(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F, 0.6F);
            }
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (pressedOnSlot) {
            return true;
        }
        if (Math.abs(mx - pressX) + Math.abs(my - pressY) > 4.0D) {
            dragged = true;
        }
        if (dragged) {
            panX -= dx / zoom;
            panY -= dy / zoom;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (!dragged && !pressedOnSlot && button == 0) {
            Node node = nodeAt(mx, my);
            if (node != null) {
                click(node);
            }
        }
        dragged = false;
        pressedOnSlot = false;
        return true;
    }

    private void click(Node node) {
        if (node.kind == Node.ATTR) {
            if (isFrontier(node) && ClientPlayerData.getPoints() > 0) {
                int missing = RANKS - rankOf(node.attr, node.index);
                int amount = hasShiftDown() ? missing : 1;
                ModNetwork.sendToServer(new C2SSpendPointPacket(node.attr, amount));
                HoloUi.ui(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.5F);
            }
        } else if (node.kind == Node.SKILL && !node.skill.isPassive()
                && ClientPlayerData.getLevel() >= node.skill.getUnlockLevel()) {
            selected = node.skill == selected ? null : node.skill;
            HoloUi.ui(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.get(), 1.2F, 0.4F);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        double wx = panX + (mx - width / 2.0D) / zoom;
        double wy = panY + (my - height / 2.0D) / zoom;
        zoom = Mth.clamp(zoom * (delta > 0 ? 1.12F : 0.89F), 0.45F, 2.2F);
        panX = wx - (mx - width / 2.0D) / zoom;
        panY = wy - (my - height / 2.0D) / zoom;
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ModKeybinds.OPEN_SYSTEM.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        if (keyCode == 82) { // R: volver al centro
            panX = 0.0D;
            panY = 0.0D;
            zoom = 0.9F;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
