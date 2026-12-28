package com.heavenhell.client.gui;

import com.heavenhell.entity.mob.VisitorEntity;
import com.heavenhell.faction.Faction;
import com.heavenhell.visit.VisitorKind;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.C2SVisitorMissionPacket;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/** Ventana del Sistema para hablar con una visitante: retrato a la izquierda, sus palabras a la derecha. */
public class VisitorScreen extends Screen {

    private static final int PW = 300;
    private static final int PH = 140;
    private static final int PORTRAIT_W = 76;

    private final int entityId;
    private final int attitude;
    private final long openedAt = Util.getMillis();

    public VisitorScreen(int entityId, int attitude) {
        super(Component.empty());
        this.entityId = entityId;
        this.attitude = attitude;
    }

    public static void open(int entityId, int attitude) {
        Minecraft.getInstance().setScreen(new VisitorScreen(entityId, attitude));
    }

    private VisitorKind kind() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.getEntity(entityId) instanceof VisitorEntity visitor
                ? visitor.kind() : VisitorKind.VESPERA;
    }

    private SystemTheme theme() {
        return kind().faction() == Faction.LIGHT ? SystemTheme.LIGHT : SystemTheme.DARK;
    }

    private int left() {
        return (width - PW) / 2;
    }

    private int top() {
        return height - PH - 36;
    }

    @Override
    protected void init() {
        int x = left() + PORTRAIT_W + 8;
        int y = top() + PH - 24;
        VisitorKind.Role role = kind().role();
        if (attitude == VisitorEntity.FRIENDLY && role != VisitorKind.Role.GUEST) {
            addRenderableWidget(new SystemButton(x, y, 70, 16, Component.translatable("visitor.heavenhell.trade." + role.name().toLowerCase(java.util.Locale.ROOT)),
                    b -> Minecraft.getInstance().setScreen(new TradeScreen(entityId, kind())), theme()));
            x += 76;
        }
        if (attitude == VisitorEntity.FRIENDLY && (role == VisitorKind.Role.GUEST || role == VisitorKind.Role.CAPTAIN)) {
            addRenderableWidget(new SystemButton(x, y, 100, 16, Component.translatable("visitor.heavenhell.ask_task"), b -> {
                ModNetwork.sendToServer(new C2SVisitorMissionPacket(entityId));
                onClose();
            }, theme()));
            x += 106;
        }
        addRenderableWidget(new SystemButton(x, y, 66, 16, Component.translatable("visitor.heavenhell.leave"),
                b -> onClose(), theme()));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float fade = Mth.clamp((Util.getMillis() - openedAt) / 250.0F, 0.0F, 1.0F);
        int x = left();
        int y = top();
        SystemTheme theme = theme();
        UiUtil.drawPanel(g, x, y, PW, PH, theme, fade, 0.7F);

        // retrato
        g.fill(x + 8, y + 10, x + PORTRAIT_W, y + PH - 10, UiUtil.withAlpha(theme.buttonBg(), fade));
        UiUtil.outline(g, x + 8, y + 10, PORTRAIT_W - 8, PH - 20, UiUtil.withAlpha(theme.border(), fade));
        if (minecraft != null && minecraft.level != null && minecraft.level.getEntity(entityId) instanceof LivingEntity living) {
            int cx = x + 8 + (PORTRAIT_W - 8) / 2;
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx, y + PH - 16, 52, cx - mouseX, y + 50 - mouseY, living);
        }

        int tx = x + PORTRAIT_W + 8;
        int tw = PW - PORTRAIT_W - 18;
        g.drawString(font, Component.translatable(kind().langKey("name")).withStyle(Style.EMPTY.withBold(true)),
                tx, y + 12, theme.title(), false);
        UiUtil.drawDivider(g, tx + tw / 2, y + 26, tw / 2, UiUtil.withAlpha(theme.border(), fade));

        String key = kind().langKey(switch (attitude) {
            case VisitorEntity.FRIENDLY -> "friendly";
            case VisitorEntity.COLD -> "cold";
            default -> "not_yet";
        });
        // el texto se escribe de a poco, como si hablara
        String full = Component.translatable(key).getString();
        int shown = Mth.clamp((int) ((Util.getMillis() - openedAt) / 22L), 0, full.length());
        List<FormattedCharSequence> lines = font.split(Component.literal(full.substring(0, shown)), tw);
        for (int i = 0; i < lines.size() && i < 7; i++) {
            g.drawString(font, lines.get(i), tx, y + 33 + i * 11, theme.text(), false);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }
}
