package com.heavenhell.client.gui;

import com.heavenhell.faction.Faction;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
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

    /**
     * Ventana del Sistema: un holograma azul entre dos rieles de luz que sobresalen a los costados, con las puntas
     * en rombo, líneas de barrido y motas que suben. Todo pegado a la pantalla: se lee siempre.
     */
    public static void window(GuiGraphics g, int x, int y, int w, int h, int accent, float alpha) {
        long now = Util.getMillis();
        // resplandor alrededor
        for (int i = 1; i <= 3; i++) {
            UiUtil.outline(g, x - i, y - i, w + i * 2, h + i * 2, UiUtil.withAlpha(accent, alpha * (0.16F - i * 0.04F)));
        }
        g.fillGradient(x, y, x + w, y + h, UiUtil.withAlpha(0xDC0A1C3C, alpha), UiUtil.withAlpha(0xE6040B1C, alpha));
        // la luz entra por arriba y por abajo
        g.fillGradient(x, y, x + w, y + Math.min(16, h / 2), UiUtil.withAlpha(accent, alpha * 0.22F), UiUtil.withAlpha(accent, 0.0F));
        g.fillGradient(x, y + h - Math.min(10, h / 2), x + w, y + h, UiUtil.withAlpha(accent, 0.0F), UiUtil.withAlpha(accent, alpha * 0.14F));
        for (int sy = y + 3; sy < y + h - 2; sy += 3) {
            g.fill(x + 1, sy, x + w - 1, sy + 1, UiUtil.withAlpha(accent, alpha * 0.035F));
        }
        // costados finos, con un tramo más fuerte en el medio
        int side = UiUtil.withAlpha(accent, alpha * 0.40F);
        g.fill(x, y, x + 1, y + h, side);
        g.fill(x + w - 1, y, x + w, y + h, side);
        int mid = UiUtil.withAlpha(accent, alpha * 0.9F);
        g.fill(x - 2, y + h / 2 - h / 8, x - 1, y + h / 2 + h / 8, mid);
        g.fill(x + w + 1, y + h / 2 - h / 8, x + w + 2, y + h / 2 + h / 8, mid);
        rail(g, x, y, w, accent, alpha);
        rail(g, x, y + h - 1, w, accent, alpha);
        for (int i = 0; i < 5; i++) {
            float t = (now / (2200.0F + i * 310.0F) + i * 0.37F) % 1.0F;
            int px = x + 6 + (i * 61 + 17) % Math.max(1, w - 12);
            int py = y + h - 3 - Math.round(t * Math.min(h - 6, 26));
            g.fill(px, py, px + 1, py + 1, UiUtil.withAlpha(accent, alpha * (1.0F - t) * 0.8F));
        }
    }

    private static void rail(GuiGraphics g, int x, int y, int w, int accent, float alpha) {
        g.fill(x - 7, y, x + w + 7, y + 1, UiUtil.withAlpha(accent, alpha * 0.95F));
        g.fill(x + 4, y - 1, x + w - 4, y, UiUtil.withAlpha(0xFFFFFFFF, alpha * 0.30F));
        int core = UiUtil.withAlpha(0xFFFFFFFF, alpha);
        for (int end : new int[]{x - 9, x + w + 8}) {
            g.fill(end, y - 1, end + 1, y + 2, UiUtil.withAlpha(accent, alpha));
            g.fill(end - 1, y, end + 2, y + 1, UiUtil.withAlpha(accent, alpha));
            g.fill(end, y, end + 1, y + 1, core);
        }
    }

    /** Cuánto achicar lo que va sobre el juego, sin que las letras queden deformes. */
    public static float hudScale() {
        double gui = Minecraft.getInstance().getWindow().getGuiScale();
        double pixels = Math.max(Math.min(2.0D, gui), Math.round(gui * 0.7D));
        return (float) (pixels / Math.max(1.0D, gui));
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
