package com.heavenhell.client.gui;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.C2SChoosePathPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;

/**
 * Elección del despertar con ventanas holográficas flotando en el aire, estilo manhwa:
 * las dos ventanas (Luz y Oscuridad) aparecen a la vez sobre el mundo (que sigue visible),
 * ligeramente inclinadas hacia el centro, flotando y reaccionando al cursor.
 * Se elige pulsando el botón de una de ellas; después aparece una tercera ventana de confirmación
 * porque la elección es permanente.
 */
public class AwakeningChoiceScreen extends Screen {

    private enum Mode {
        CHOOSE, CONFIRM
    }

    private static final ResourceLocation EMBLEM_LIGHT = new ResourceLocation(HeavenHellMod.MODID, "textures/gui/emblem_light.png");
    private static final ResourceLocation EMBLEM_DARK = new ResourceLocation(HeavenHellMod.MODID, "textures/gui/emblem_dark.png");

    // Tamaño de las ventanas en coordenadas locales (antes de escalar a la pantalla).
    private static final int PW = 190;
    private static final int PH = 272;
    private static final int CW = 230;
    private static final int CH = 178;
    private static final int EMBLEM = 40;
    private static final int BTN_H = 18;
    private static final float TILT_COS = (float) Math.cos(Math.toRadians(22.0D));

    // Botón de las ventanas de elección (coordenadas locales).
    private static final int BX = -(PW - 28) / 2;
    private static final int BY = PH / 2 - 14 - BTN_H;
    private static final int BW = PW - 28;

    // Botones de la ventana de confirmación (coordenadas locales).
    private static final int CBW = (CW - 42) / 2;
    private static final int CBX1 = -CW / 2 + 14;
    private static final int CBX2 = CBX1 + CBW + 14;
    private static final int CBY = CH / 2 - 14 - BTN_H;

    private static final int REJECT_W = 160;
    private static final int REJECT_H = 16;

    private static final int H_NONE = 0;
    private static final int H_LIGHT_BTN = 1;
    private static final int H_DARK_BTN = 2;
    private static final int H_REJECT = 3;
    private static final int H_CONFIRM = 4;
    private static final int H_BACK = 5;

    private static final long APPEAR_DELAY_MS = 200L;
    private static final long STAGGER_MS = 260L;
    private static final long CONTENT_DELAY_MS = 450L;

    /** Posición/escala de una ventana en pantalla (se guarda para saber dónde se hace clic). */
    private static final class Geo {
        float cx;
        float cy;
        float sx;
        float sy;
        boolean ready;
    }

    private final long openedAt;
    private long modeAt;
    private Mode mode = Mode.CHOOSE;
    private Faction pending = Faction.NONE;

    private final Geo lightGeo = new Geo();
    private final Geo darkGeo = new Geo();
    private final Geo confirmGeo = new Geo();

    private float scale = 1.0F;
    private float spreadAmt = 0.0F;
    private float lightFocus = 0.0F;
    private float darkFocus = 0.0F;
    private int hover = H_NONE;
    private int rejectX;
    private int rejectY;
    private boolean soundLight;
    private boolean soundDark;
    private boolean soundConfirm;

    public AwakeningChoiceScreen() {
        super(Component.translatable("screen.heavenhell.choice.title"));
        this.openedAt = Util.getMillis();
        this.modeAt = this.openedAt;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        // Si el servidor cambió el estado (por ejemplo, un administrador), esta pantalla ya no tiene sentido.
        if (ClientPlayerData.getState() != AwakeningState.PENDING) {
            onClose();
        }
    }

    // ------------------------------------------------------------------ interacción

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int target = computeHover(mouseX, mouseY);
            switch (target) {
                case H_LIGHT_BTN -> {
                    ui(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4F, 0.8F);
                    askConfirmation(Faction.LIGHT);
                    return true;
                }
                case H_DARK_BTN -> {
                    ui(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.7F, 0.8F);
                    askConfirmation(Faction.DARKNESS);
                    return true;
                }
                case H_REJECT -> {
                    ui(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 0.7F);
                    rejectBoth();
                    return true;
                }
                case H_CONFIRM -> {
                    ui(SoundEvents.AMETHYST_BLOCK_RESONATE, pending == Faction.LIGHT ? 1.6F : 0.5F, 1.0F);
                    confirmChoice();
                    return true;
                }
                case H_BACK -> {
                    ui(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 0.7F);
                    mode = Mode.CHOOSE;
                    modeAt = Util.getMillis();
                    soundConfirm = false;
                    return true;
                }
                default -> {
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void askConfirmation(Faction faction) {
        this.pending = faction;
        this.mode = Mode.CONFIRM;
        this.modeAt = Util.getMillis();
        this.soundConfirm = false;
    }

    private void confirmChoice() {
        if (pending == Faction.LIGHT || pending == Faction.DARKNESS) {
            // Solo se envía la intención; el servidor valida y aplica la elección.
            ModNetwork.sendToServer(new C2SChoosePathPacket(pending));
        }
        onClose();
    }

    private void rejectBoth() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.translatable("message.heavenhell.declined_both"), true);
        }
        onClose();
    }

    private static void ui(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    // ------------------------------------------------------------------ geometría

    /** Convierte coordenadas de pantalla a las locales de una ventana (inversa de traslación + escala). */
    private static float[] local(Geo geo, double mx, double my) {
        if (geo.sx <= 0.0001F || geo.sy <= 0.0001F) {
            return new float[]{-99999.0F, -99999.0F};
        }
        return new float[]{(float) ((mx - geo.cx) / geo.sx), (float) ((my - geo.cy) / geo.sy)};
    }

    private static boolean inRect(float[] p, float x, float y, float w, float h) {
        return p[0] >= x && p[0] <= x + w && p[1] >= y && p[1] <= y + h;
    }

    private int computeHover(double mx, double my) {
        if (mode == Mode.CHOOSE) {
            if (lightGeo.ready && inRect(local(lightGeo, mx, my), BX, BY, BW, BTN_H)) {
                return H_LIGHT_BTN;
            }
            if (darkGeo.ready && inRect(local(darkGeo, mx, my), BX, BY, BW, BTN_H)) {
                return H_DARK_BTN;
            }
            if (darkGeo.ready && mx >= rejectX && mx <= rejectX + REJECT_W && my >= rejectY && my <= rejectY + REJECT_H) {
                return H_REJECT;
            }
        } else if (confirmGeo.ready) {
            float[] p = local(confirmGeo, mx, my);
            if (inRect(p, CBX1, CBY, CBW, BTN_H)) {
                return H_CONFIRM;
            }
            if (inRect(p, CBX2, CBY, CBW, BTN_H)) {
                return H_BACK;
            }
        }
        return H_NONE;
    }

    private static float appearOf(long elapsedMs) {
        return Mth.clamp(elapsedMs / 700.0F, 0.0F, 1.0F);
    }

    private static float easeOut(float t) {
        float k = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - k * k * k;
    }

    private void layout(float t, float appearLight, float appearDark, float appearConfirm, int mouseX, int mouseY) {
        scale = Mth.clamp(Math.min((height - 140.0F) / PH, (width - 30.0F) / (2.0F * PW * TILT_COS + 18.0F)), 0.45F, 1.15F);

        float parallaxX = (mouseX - width / 2.0F) * 0.015F;
        float parallaxY = (mouseY - height / 2.0F) * 0.010F;
        float offset = PW * TILT_COS * scale / 2.0F + 6.0F * scale;
        float spread = spreadAmt * 34.0F * scale;
        float baseY = height / 2.0F + parallaxY;

        place(lightGeo, width / 2.0F - offset - spread + parallaxX * 0.8F,
                baseY + (float) Math.sin(t * 1.25D) * 2.5F * scale, scale * (1.0F + 0.04F * lightFocus), TILT_COS, appearLight);
        place(darkGeo, width / 2.0F + offset + spread + parallaxX * 1.2F,
                baseY + (float) Math.sin(t * 1.25D + 1.7D) * 2.5F * scale, scale * (1.0F + 0.04F * darkFocus), TILT_COS, appearDark);
        place(confirmGeo, width / 2.0F + parallaxX,
                baseY + (float) Math.sin(t * 1.1D + 0.6D) * 2.0F * scale, Math.min(1.2F, scale * 1.08F), 1.0F, appearConfirm);

        rejectX = width / 2 - REJECT_W / 2;
        rejectY = (int) (lightGeo.cy + PH * scale / 2.0F + 12.0F);
    }

    private static void place(Geo geo, float cx, float cy, float s, float widthFactor, float appear) {
        float e = easeOut(appear);
        geo.cx = cx;
        geo.cy = cy;
        geo.sx = s * widthFactor * (0.55F + 0.45F * e);
        geo.sy = s * (0.03F + 0.97F * e);
        geo.ready = appear >= 0.9F;
    }

    // ------------------------------------------------------------------ dibujo

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        float t = (now - openedAt) / 1000.0F;

        float appearLight = appearOf(now - openedAt - APPEAR_DELAY_MS);
        float appearDark = appearOf(now - openedAt - APPEAR_DELAY_MS - STAGGER_MS);
        float appearConfirm = mode == Mode.CONFIRM ? Mth.clamp((now - modeAt) / 550.0F, 0.0F, 1.0F) : 0.0F;

        if (appearLight > 0.0F && !soundLight) {
            soundLight = true;
            ui(SoundEvents.ENCHANTMENT_TABLE_USE, 1.5F, 0.7F);
        }
        if (appearDark > 0.0F && !soundDark) {
            soundDark = true;
            ui(SoundEvents.ENCHANTMENT_TABLE_USE, 0.7F, 0.7F);
        }
        if (appearConfirm > 0.0F && !soundConfirm) {
            soundConfirm = true;
            ui(SoundEvents.ENCHANTMENT_TABLE_USE, pending == Faction.LIGHT ? 1.8F : 0.6F, 0.8F);
        }

        spreadAmt += ((mode == Mode.CONFIRM ? 1.0F : 0.0F) - spreadAmt) * 0.15F;

        layout(t, appearLight, appearDark, appearConfirm, mouseX, mouseY);

        // Foco al pasar el cursor sobre una ventana de elección.
        boolean overLight = mode == Mode.CHOOSE && lightGeo.ready && inRect(local(lightGeo, mouseX, mouseY), -PW / 2.0F, -PH / 2.0F, PW, PH);
        boolean overDark = mode == Mode.CHOOSE && darkGeo.ready && inRect(local(darkGeo, mouseX, mouseY), -PW / 2.0F, -PH / 2.0F, PW, PH);
        lightFocus += ((overLight ? 1.0F : 0.0F) - lightFocus) * 0.2F;
        darkFocus += ((overDark ? 1.0F : 0.0F) - darkFocus) * 0.2F;

        int newHover = computeHover(mouseX, mouseY);
        if (newHover != H_NONE && newHover != hover) {
            ui(SoundEvents.AMETHYST_BLOCK_CHIME, 1.7F, 0.35F);
        }
        hover = newHover;

        // Degradados suaves arriba y abajo para que el texto se lea sobre cualquier mundo.
        g.fillGradient(0, 0, width, height / 3, 0x70000000, 0x00000000);
        g.fillGradient(0, height * 2 / 3, width, height, 0x00000000, 0x70000000);

        drawHeader(g, t, Math.min(appearLight, 1.0F) * (1.0F - 0.5F * spreadAmt));

        drawChoicePanel(g, Faction.LIGHT, lightGeo, appearLight, spreadAmt, lightFocus, t, 0.0F,
                now - openedAt - APPEAR_DELAY_MS - CONTENT_DELAY_MS);
        drawChoicePanel(g, Faction.DARKNESS, darkGeo, appearDark, spreadAmt, darkFocus, t, 1.7F,
                now - openedAt - APPEAR_DELAY_MS - STAGGER_MS - CONTENT_DELAY_MS);

        if (mode == Mode.CONFIRM && appearConfirm > 0.0F) {
            drawConfirmPanel(g, appearConfirm, t, now - modeAt - 350L);
        }

        if (mode == Mode.CHOOSE && appearDark >= 0.9F) {
            drawRejectPill(g, t);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawHeader(GuiGraphics g, float t, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        SystemTheme theme = SystemTheme.NEUTRAL;
        float top = lightGeo.cy - PH * scale / 2.0F;
        int cx = width / 2;
        float pulse = 0.85F + 0.15F * (float) Math.sin(t * 2.2D);

        // Las coronas sobresalen 28 unidades por encima de las ventanas; el encabezado va más arriba.
        float crestTop = top - 28.0F * scale;
        drawScaledCentered(g, Component.translatable("screen.heavenhell.choice.title"), cx, (int) (crestTop - 36.0F), 1.6F,
                UiUtil.withAlpha(theme.title(), alpha * pulse));
        if (alpha > 0.06F) {
            g.drawCenteredString(font, Component.translatable("screen.heavenhell.choice.subtitle"), cx, (int) (crestTop - 19.0F),
                    UiUtil.withAlpha(theme.accent(), alpha));
        }
    }

    private void drawRejectPill(GuiGraphics g, float t) {
        SystemTheme theme = SystemTheme.NEUTRAL;
        boolean hov = hover == H_REJECT;
        int bg = hov ? theme.buttonHover() : theme.buttonBg();

        g.fillGradient(rejectX, rejectY, rejectX + REJECT_W, rejectY + REJECT_H,
                UiUtil.withAlpha(bg, 0.85F), UiUtil.withAlpha(UiUtil.lerpColor(bg, 0xFF000000, 0.3F), 0.85F));
        UiUtil.outline(g, rejectX, rejectY, REJECT_W, REJECT_H, UiUtil.withAlpha(hov ? theme.title() : theme.border(), 0.8F));
        g.drawCenteredString(font, Component.translatable("screen.heavenhell.reject_both"), width / 2, rejectY + 4,
                hov ? theme.title() : theme.text());
        g.drawCenteredString(font, Component.translatable("screen.heavenhell.hint"), width / 2, rejectY + REJECT_H + 6,
                UiUtil.withAlpha(0xFFB8B8C8, 0.7F));
    }

    private void drawChoicePanel(GuiGraphics g, Faction faction, Geo geo, float appear, float dim, float focus,
                                 float t, float phase, long contentAge) {
        if (appear <= 0.0F) {
            return;
        }
        SystemTheme theme = SystemTheme.forFaction(faction);
        boolean light = faction == Faction.LIGHT;
        String key = light ? "light" : "dark";

        float alpha = holoAlpha(appear, t, phase) * (1.0F - 0.6F * dim) * (0.85F + 0.15F * focus);
        float glitch = appear >= 1.0F && ((t * 0.43F + phase) % 1.0F) < 0.012F ? 2.0F : 0.0F;

        g.pose().pushPose();
        g.pose().translate(geo.cx + glitch, geo.cy, 0.0F);
        g.pose().scale(geo.sx, geo.sy, 1.0F);

        int x = -PW / 2;
        int y = -PH / 2;

        drawHoloBase(g, theme, x, y, PW, PH, alpha, focus, t, phase, true);

        if (contentAge > 0L && alpha > 0.05F) {
            float pulse = 0.85F + 0.15F * (float) Math.sin(t * 2.0D + phase);
            drawEmblem(g, light ? EMBLEM_LIGHT : EMBLEM_DARK, -EMBLEM / 2, y + 14, EMBLEM, alpha * pulse * lineAlpha(contentAge, 0));

            int ty = y + 14 + EMBLEM + 6;
            drawScaledCentered(g, Component.translatable("screen.heavenhell." + key + ".title"), 0, ty, 1.2F,
                    UiUtil.withAlpha(theme.title(), alpha * lineAlpha(contentAge, 1)));
            ty += 14;
            drawCentered(g, Component.translatable("screen.heavenhell." + key + ".subtitle"), 0, ty,
                    UiUtil.withAlpha(theme.accent(), alpha * lineAlpha(contentAge, 2)));
            ty += 11;
            UiUtil.drawDivider(g, 0, ty, PW / 2 - 18, UiUtil.withAlpha(theme.border(), alpha * lineAlpha(contentAge, 2)));
            ty += 7;

            int tx = x + 14;
            int tw = PW - 28;
            ty = drawParagraph(g, Component.translatable("screen.heavenhell." + key + ".intro").withStyle(Style.EMPTY.withItalic(true)),
                    tx, ty, tw, theme.text(), alpha * lineAlpha(contentAge, 3));
            ty += 4;
            ty = drawLabeled(g, theme, "responsibility", key, tx, ty, tw, alpha * lineAlpha(contentAge, 4));
            ty = drawLabeled(g, theme, "advantage", key, tx, ty, tw, alpha * lineAlpha(contentAge, 5));
            drawLabeled(g, theme, "consequence", key, tx, ty, tw, alpha * lineAlpha(contentAge, 6));

            drawButton(g, theme, BX, BY, BW, BTN_H,
                    Component.translatable("screen.heavenhell." + key + ".accept"),
                    hover == (light ? H_LIGHT_BTN : H_DARK_BTN), alpha * lineAlpha(contentAge, 7), t);
        }

        g.pose().popPose();
    }

    private void drawConfirmPanel(GuiGraphics g, float appear, float t, long contentAge) {
        boolean light = pending == Faction.LIGHT;
        String key = light ? "light" : "dark";
        SystemTheme theme = SystemTheme.forFaction(pending);
        float alpha = holoAlpha(appear, t, 3.3F);

        g.pose().pushPose();
        g.pose().translate(confirmGeo.cx, confirmGeo.cy, 0.0F);
        g.pose().scale(confirmGeo.sx, confirmGeo.sy, 1.0F);

        int x = -CW / 2;
        int y = -CH / 2;
        drawHoloBase(g, theme, x, y, CW, CH, alpha, 0.6F, t, 3.3F, true);

        if (contentAge > 0L && alpha > 0.05F) {
            int size = 36;
            drawEmblem(g, light ? EMBLEM_LIGHT : EMBLEM_DARK, -size / 2, y + 14, size,
                    alpha * (0.85F + 0.15F * (float) Math.sin(t * 2.4D)) * lineAlpha(contentAge, 0));
            int ty = y + 14 + size + 4;
            drawScaledCentered(g, Component.translatable("screen.heavenhell.confirm.title"), 0, ty, 1.2F,
                    UiUtil.withAlpha(theme.title(), alpha * lineAlpha(contentAge, 1)));
            ty += 14;
            UiUtil.drawDivider(g, 0, ty, CW / 2 - 18, UiUtil.withAlpha(theme.border(), alpha * lineAlpha(contentAge, 1)));
            ty += 7;

            int tx = x + 16;
            int tw = CW - 32;
            ty = drawParagraph(g, Component.translatable("screen.heavenhell.confirm." + key + ".body"),
                    tx, ty, tw, theme.text(), alpha * lineAlpha(contentAge, 2));
            ty += 4;
            drawParagraph(g, Component.translatable("screen.heavenhell.confirm.permanent")
                            .withStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(theme.title() & 0xFFFFFF))),
                    tx, ty, tw, theme.title(), alpha * lineAlpha(contentAge, 3));

            float buttonsAlpha = alpha * lineAlpha(contentAge, 4);
            drawButton(g, theme, CBX1, CBY, CBW, BTN_H, Component.translatable("screen.heavenhell.confirm"),
                    hover == H_CONFIRM, buttonsAlpha, t);
            drawButton(g, theme, CBX2, CBY, CBW, BTN_H, Component.translatable("screen.heavenhell.back"),
                    hover == H_BACK, buttonsAlpha, t);
        }

        g.pose().popPose();
    }

    // ------------------------------------------------------------------ piezas del holograma

    /** Opacidad holográfica: parpadea mientras se materializa y vibra levemente después. */
    private static float holoAlpha(float appear, float t, float phase) {
        float base = Mth.clamp(appear * 2.0F, 0.0F, 1.0F);
        float flicker;
        if (appear < 1.0F) {
            float s = (float) Math.sin(t * 70.0F + phase * 11.0F);
            flicker = 0.6F + 0.4F * s * s;
        } else {
            flicker = 0.95F + 0.05F * (float) Math.sin(t * 9.0F + phase);
        }
        return base * flicker;
    }

    /** Fondo translúcido, líneas de escaneo, banda de luz que recorre la ventana, motas y reflejo. */
    private void drawHoloBase(GuiGraphics g, SystemTheme theme, int x, int y, int w, int h,
                              float alpha, float focus, float t, float phase, boolean crest) {
        SystemTheme.Kind kind = theme.kind();
        float opacity = kind == SystemTheme.Kind.LIGHT ? 0.84F : (kind == SystemTheme.Kind.DARK ? 0.82F : 0.68F);
        UiUtil.drawPanel(g, x, y, w, h, theme, alpha * opacity, 0.55F + 0.45F * focus, crest);

        // Líneas de escaneo (oscuras sobre el dorado, violetas sobre el negro).
        int scan = kind == SystemTheme.Kind.DARK
                ? UiUtil.withAlpha(0xFF8A3FFC, alpha * 0.10F)
                : UiUtil.withAlpha(0x50000000, alpha * (kind == SystemTheme.Kind.LIGHT ? 0.35F : 1.0F));
        for (int yy = y + 3; yy < y + h - 3; yy += 3) {
            g.fill(x + 3, yy, x + w - 3, yy + 1, scan);
        }

        // Banda de luz que sube y baja.
        float band = ((t * 0.28F + phase * 0.2F) % 1.3F) - 0.15F;
        int by = y + (int) (band * h);
        int glow = UiUtil.withAlpha(theme.glow(), alpha * 0.18F);
        int clear = UiUtil.withAlpha(theme.glow(), 0.0F);
        bandFill(g, x + 3, w - 6, by - 9, by, y + 3, y + h - 3, clear, glow);
        bandFill(g, x + 3, w - 6, by, by + 3, y + 3, y + h - 3, glow, clear);

        // Motas de luz.
        for (int i = 0; i < 14; i++) {
            float seed = i * 12.9898F + phase * 7.3F;
            float bx = Mth.frac((float) Math.sin(seed) * 43758.547F);
            float byy = Mth.frac((float) Math.sin(seed * 1.7F + 3.1F) * 9631.17F);
            float rise = 1.0F - Mth.frac(byy + t * (0.05F + (i % 4) * 0.02F));
            int px = x + 4 + (int) (bx * (w - 8));
            int py = y + 4 + (int) (rise * (h - 8));
            float tw = 0.35F + 0.65F * (0.5F + 0.5F * (float) Math.sin(t * 2.0F + i * 1.3F));
            // Sobre el dorado las motas son blancas; en el resto usan los acentos de la facción.
            int mote = kind == SystemTheme.Kind.LIGHT ? 0xFFFFFFFF : (i % 3 == 0 ? theme.accent() : theme.title());
            g.fill(px, py, px + 1, py + 1, UiUtil.withAlpha(mote, alpha * tw * 0.8F));
        }

        // Reflejo de proyección bajo la ventana.
        g.fill(x + 10, y + h + 5, x + w - 10, y + h + 6, UiUtil.withAlpha(theme.glow(), alpha * 0.35F));
        g.fill(x + 30, y + h + 8, x + w - 30, y + h + 9, UiUtil.withAlpha(theme.glow(), alpha * 0.18F));
    }

    private static void bandFill(GuiGraphics g, int x, int w, int y1, int y2, int minY, int maxY, int top, int bottom) {
        int a = Math.max(y1, minY);
        int b = Math.min(y2, maxY);
        if (a < b) {
            g.fillGradient(x, a, x + w, b, top, bottom);
        }
    }

    private void drawButton(GuiGraphics g, SystemTheme theme, int x, int y, int w, int h, Component label,
                            boolean hovered, float alpha, float t) {
        if (alpha <= 0.02F) {
            return;
        }
        int bg = hovered ? theme.buttonHover() : theme.buttonBg();
        g.fillGradient(x, y, x + w, y + h, UiUtil.withAlpha(bg, alpha), UiUtil.withAlpha(UiUtil.lerpColor(bg, 0xFF000000, 0.3F), alpha));
        float pulse = hovered ? 0.8F + 0.2F * (float) Math.sin(t * 8.0F) : 0.85F;
        UiUtil.outline(g, x, y, w, h, UiUtil.withAlpha(hovered ? theme.glow() : theme.border(), alpha * pulse));
        if (hovered) {
            UiUtil.outline(g, x - 1, y - 1, w + 2, h + 2, UiUtil.withAlpha(theme.glow(), alpha * 0.5F));
        }
        if (alpha > 0.06F) {
            g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2,
                    UiUtil.withAlpha(hovered ? theme.buttonTextHover() : theme.buttonText(), alpha));
        }
    }

    private int drawLabeled(GuiGraphics g, SystemTheme theme, String label, String factionKey, int x, int y, int width, float alpha) {
        Component text = Component.empty()
                .append(Component.translatable("screen.heavenhell.label." + label)
                        .withStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(theme.accent() & 0xFFFFFF))))
                .append(Component.literal(" "))
                .append(Component.translatable("screen.heavenhell." + factionKey + "." + label));
        return drawParagraph(g, text, x, y, width, theme.text(), alpha) + 3;
    }

    /** Dibuja un párrafo ajustado al ancho y devuelve la coordenada Y siguiente. */
    private int drawParagraph(GuiGraphics g, Component text, int x, int y, int width, int color, float alpha) {
        List<FormattedCharSequence> lines = font.split(text, width);
        int drawColor = UiUtil.withAlpha(color | 0xFF000000, alpha);
        for (FormattedCharSequence line : lines) {
            // Con alfa casi nulo el renderizador de texto lo vuelve opaco, por eso se omite.
            if (alpha > 0.06F) {
                g.drawString(font, line, x, y, drawColor, false);
            }
            y += 9;
        }
        return y;
    }

    private void drawCentered(GuiGraphics g, Component text, int cx, int y, int color) {
        if (((color >>> 24) & 0xFF) >= 16) {
            g.drawCenteredString(font, text, cx, y, color);
        }
    }

    private void drawScaledCentered(GuiGraphics g, Component text, int cx, int y, float scale, int color) {
        if (((color >>> 24) & 0xFF) < 16) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(cx, y, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawCenteredString(font, text, 0, 0, color);
        g.pose().popPose();
    }

    private void drawEmblem(GuiGraphics g, ResourceLocation texture, int x, int y, int size, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        RenderSystem.enableBlend();
        g.setColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
        g.blit(texture, x, y, size, size, 0.0F, 0.0F, 96, 96, 96, 96);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    /** Opacidad escalonada: cada línea aparece un poco después de la anterior. */
    private static float lineAlpha(long contentAgeMs, int index) {
        return Mth.clamp((contentAgeMs - index * 150L) / 420.0F, 0.0F, 1.0F);
    }
}
