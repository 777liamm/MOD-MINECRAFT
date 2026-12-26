package com.heavenhell.client.gui;

import com.heavenhell.faction.Faction;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** El único estilo de las ventanas del Sistema: vidrio azul noche, un borde fino del color del bando y nada más. */
public final class SysUi {

    public static final int TEXT = 0xFFEAF2FF;
    public static final int SOFT = 0xFF8C9AB4;
    public static final int GOOD = 0xFF7BE0A0;
    public static final int BAD = 0xFFF0808C;

    private SysUi() {
    }

    public static int accent(Faction faction) {
        return faction == Faction.LIGHT ? 0xFFF0CC6A : faction == Faction.DARKNESS ? 0xFFB672F0 : 0xFF66CCFF;
    }

    /** Ventana: fondo translúcido, borde tenue y cuatro esquinas marcadas. */
    public static void window(GuiGraphics g, int x, int y, int w, int h, int accent, float alpha) {
        g.fillGradient(x, y, x + w, y + h, UiUtil.withAlpha(0xEC0B1424, alpha), UiUtil.withAlpha(0xEC060A14, alpha));
        UiUtil.outline(g, x, y, w, h, UiUtil.withAlpha(accent, alpha * 0.45F));
        int c = UiUtil.withAlpha(accent, alpha);
        for (int sx = 0; sx < 2; sx++) {
            for (int sy = 0; sy < 2; sy++) {
                int cx = sx == 0 ? x - 1 : x + w + 1;
                int cy = sy == 0 ? y - 1 : y + h + 1;
                int dx = sx == 0 ? 1 : -1;
                int dy = sy == 0 ? 1 : -1;
                g.fill(Math.min(cx, cx + dx * 9), Math.min(cy, cy + dy), Math.max(cx, cx + dx * 9), Math.max(cy, cy + dy), c);
                g.fill(Math.min(cx, cx + dx), Math.min(cy, cy + dy * 9), Math.max(cx, cx + dx), Math.max(cy, cy + dy * 9), c);
            }
        }
    }

    /** Un recuadro interior (fila, casillero, botón). */
    public static void box(GuiGraphics g, int x, int y, int w, int h, int accent, boolean lit) {
        g.fill(x, y, x + w, y + h, lit ? UiUtil.withAlpha(accent, 0.20F) : 0x50182438);
        UiUtil.outline(g, x, y, w, h, lit ? UiUtil.withAlpha(accent, 0.9F) : 0x605A6C8C);
    }

    public static void button(GuiGraphics g, Font font, int x, int y, int w, Component label, boolean enabled, boolean hover, int accent) {
        box(g, x, y, w, 16, accent, enabled && hover);
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + 4, enabled ? TEXT : SOFT, false);
    }

    /** Texto achicado: como mucho a `scale`, y menos si no entra en `maxWidth`. */
    public static void small(GuiGraphics g, Font font, Component c, float x, float y, int maxWidth, int color) {
        float s = Math.min(0.75F, maxWidth / (float) Math.max(1, font.width(c)));
        scaled(g, font, c, x, y, s, color);
    }

    public static void scaled(GuiGraphics g, Font font, Component c, float x, float y, float s, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(s, s, 1.0F);
        g.drawString(font, c, 0, 0, color, false);
        g.pose().popPose();
    }
}
