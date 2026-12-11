package com.heavenhell.client.gui;

import com.heavenhell.classes.SystemClass;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.C2SChooseClassPacket;
import com.heavenhell.skill.Skills;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/**
 * Ventanas flotantes de la elección de clase: una por clase de la facción, dispuestas en arco alrededor del
 * jugador, ancladas en el mundo. Se tocan apuntando con la mira y haciendo clic, igual que la elección de facción.
 */
public class HoloClassView {

    private enum Mode {
        CHOOSE, CONFIRM
    }

    private static final int PW = 150;
    private static final int PH = 226;
    private static final int CW = 230;
    private static final int CH = 150;
    private static final int BTN_H = 18;
    private static final int BX = -(PW - 24) / 2;
    private static final int BY = PH / 2 - 12 - BTN_H;
    private static final int BW = PW - 24;
    private static final int CBW = (CW - 42) / 2;
    private static final int CBX1 = -CW / 2 + 14;
    private static final int CBX2 = CBX1 + CBW + 14;
    private static final int CBY = CH / 2 - 14 - BTN_H;

    private static final float WINDOW_BLOCKS = 0.95F;
    private static final double RADIUS = 2.9D;
    private static final double ARC_STEP_DEGREES = 17.0D;
    private static final double EYE_DROP = 0.05D;

    private static final int H_NONE = 0;
    private static final int H_CONFIRM = 1;
    private static final int H_BACK = 2;
    private static final int H_CARD = 10;

    private static final long APPEAR_DELAY_MS = 200L;
    private static final long STAGGER_MS = 170L;
    private static final long CONTENT_DELAY_MS = 450L;

    private static final class Geo {
        float cx;
        float cy;
        float sx;
        float sy;
        boolean ready;
    }

    private final Font font = Minecraft.getInstance().font;
    private final long openedAt = Util.getMillis();
    private long modeAt = openedAt;
    private Mode mode = Mode.CHOOSE;
    private SystemClass pending = SystemClass.NONE;

    private final Faction faction;
    private final SystemTheme theme;
    private final List<SystemClass> classes;
    private final Vec3 viewPoint;
    private final Vec3[] positions;
    private final Vec3 centerPos;

    private Vec3 camPos = Vec3.ZERO;
    private Vector3f look = new Vector3f(0.0F, 0.0F, 1.0F);
    private Vector3f left = new Vector3f(1.0F, 0.0F, 0.0F);
    private Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
    private float focalPx = 400.0F;
    private int screenW;
    private int screenH;

    private final Geo[] geos;
    private final float[] focus;
    private final boolean[] appearSound;
    private final Geo confirmGeo = new Geo();
    private int hover = H_NONE;
    private boolean confirmSound;
    private long rippleAt = -10_000L;
    private boolean closeRequested;

    public HoloClassView(Vec3 eye, double yawRadians, Faction faction) {
        this.faction = faction;
        this.theme = SystemTheme.forFaction(faction);
        this.classes = SystemClass.forFaction(faction);
        this.viewPoint = eye;
        int n = classes.size();
        this.geos = new Geo[n];
        this.focus = new float[n];
        this.appearSound = new boolean[n];
        this.positions = new Vec3[n];
        for (int i = 0; i < n; i++) {
            geos[i] = new Geo();
            double yaw = yawRadians + Math.toRadians((i - (n - 1) / 2.0D) * ARC_STEP_DEGREES);
            Vec3 forward = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
            positions[i] = eye.add(forward.scale(RADIUS)).add(0.0D, -EYE_DROP, 0.0D);
        }
        Vec3 forward = new Vec3(-Math.sin(yawRadians), 0.0D, Math.cos(yawRadians));
        this.centerPos = eye.add(forward.scale(2.3D)).add(0.0D, -EYE_DROP, 0.0D);
    }

    public boolean isCloseRequested() {
        return closeRequested;
    }

    public Vec3 getViewPoint() {
        return viewPoint;
    }

    // ------------------------------------------------------------------ interacción

    public boolean click() {
        rippleAt = Util.getMillis();
        if (hover >= H_CARD) {
            HoloUi.ui(SoundEvents.AMETHYST_BLOCK_RESONATE, faction == Faction.LIGHT ? 1.5F : 0.7F, 0.8F);
            pending = classes.get(hover - H_CARD);
            mode = Mode.CONFIRM;
            modeAt = Util.getMillis();
            confirmSound = false;
            return true;
        }
        if (hover == H_CONFIRM) {
            HoloUi.ui(SoundEvents.AMETHYST_BLOCK_RESONATE, faction == Faction.LIGHT ? 1.6F : 0.5F, 1.0F);
            if (pending != SystemClass.NONE) {
                // Solo se envía la intención; el servidor valida y aplica la elección.
                ModNetwork.sendToServer(new C2SChooseClassPacket(pending));
            }
            closeRequested = true;
            return true;
        }
        if (hover == H_BACK) {
            HoloUi.ui(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 0.7F);
            mode = Mode.CHOOSE;
            modeAt = Util.getMillis();
            return true;
        }
        return false;
    }

    public boolean isHoveringButton() {
        return hover != H_NONE;
    }

    // ------------------------------------------------------------------ mundo

    public void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || Util.getMillis() - openedAt > 2500L) {
            return;
        }
        for (Vec3 pos : positions) {
            double ox = (level.random.nextDouble() - 0.5D) * 0.8D;
            double oy = (level.random.nextDouble() - 0.5D) * 1.4D;
            level.addParticle(faction == Faction.LIGHT ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME,
                    pos.x + ox, pos.y + oy, pos.z + ox, 0.0D, 0.02D, 0.0D);
        }
    }

    private boolean project(Vec3 p, float[] out) {
        Vec3 v = p.subtract(camPos);
        double z = v.x * look.x() + v.y * look.y() + v.z * look.z();
        if (z < 0.35D) {
            return false;
        }
        double xl = v.x * left.x() + v.y * left.y() + v.z * left.z();
        double yu = v.x * up.x() + v.y * up.y() + v.z * up.z();
        out[0] = (float) (screenW / 2.0D - xl / z * focalPx);
        out[1] = (float) (screenH / 2.0D - yu / z * focalPx);
        out[2] = (float) (focalPx / z);
        return true;
    }

    private void place(Geo geo, Vec3 worldPos, float appear, float sizeFactor, float blocks, int localWidth) {
        float[] p = new float[3];
        if (!project(worldPos, p)) {
            geo.sx = 0.0F;
            geo.sy = 0.0F;
            geo.ready = false;
            return;
        }
        Vec3 normal = new Vec3(viewPoint.x - worldPos.x, 0.0D, viewPoint.z - worldPos.z);
        Vec3 view = new Vec3(worldPos.x - camPos.x, 0.0D, worldPos.z - camPos.z);
        double facing = 1.0D;
        if (normal.lengthSqr() > 1.0E-6D && view.lengthSqr() > 1.0E-6D) {
            facing = Math.abs(normal.normalize().dot(view.normalize()));
        }
        float widthFactor = Mth.clamp((float) facing, 0.25F, 1.0F);
        float s = Mth.clamp(p[2] * blocks / localWidth * sizeFactor, 0.25F, 2.6F);
        float e = HoloUi.easeOut(appear);
        geo.cx = p[0];
        geo.cy = p[1];
        geo.sx = s * widthFactor * (0.55F + 0.45F * e);
        geo.sy = s * (0.03F + 0.97F * e);
        geo.ready = appear >= 0.9F;
    }

    private static float[] local(Geo geo, double mx, double my) {
        if (geo.sx <= 0.0001F || geo.sy <= 0.0001F) {
            return new float[]{-99999.0F, -99999.0F};
        }
        return new float[]{(float) ((mx - geo.cx) / geo.sx), (float) ((my - geo.cy) / geo.sy)};
    }

    private static boolean inRect(float[] p, float x, float y, float w, float h) {
        return p[0] >= x && p[0] <= x + w && p[1] >= y && p[1] <= y + h;
    }

    private boolean enabled(SystemClass systemClass) {
        return Skills.isImplemented(systemClass);
    }

    private int computeHover(double mx, double my) {
        if (mode == Mode.CHOOSE) {
            for (int i = 0; i < geos.length; i++) {
                if (geos[i].ready && enabled(classes.get(i)) && inRect(local(geos[i], mx, my), BX, BY, BW, BTN_H)) {
                    return H_CARD + i;
                }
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

    // ------------------------------------------------------------------ dibujo

    public void render(GuiGraphics g, int width, int height, float partialTick, Camera camera, double fovDegrees) {
        this.screenW = width;
        this.screenH = height;
        this.camPos = camera.getPosition();
        this.look = camera.getLookVector();
        this.left = camera.getLeftVector();
        this.up = camera.getUpVector();
        this.focalPx = (float) (height / 2.0D / Math.tan(Math.toRadians(fovDegrees) / 2.0D));

        long now = Util.getMillis();
        float t = (now - openedAt) / 1000.0F;
        float appearConfirm = mode == Mode.CONFIRM ? Mth.clamp((now - modeAt) / 550.0F, 0.0F, 1.0F) : 0.0F;
        float spread = mode == Mode.CONFIRM ? 1.0F : 0.0F;

        double aimX = width / 2.0D;
        double aimY = height / 2.0D;

        float[] appear = new float[geos.length];
        for (int i = 0; i < geos.length; i++) {
            appear[i] = HoloUi.appearOf(now - openedAt - APPEAR_DELAY_MS - i * STAGGER_MS);
            if (appear[i] > 0.0F && !appearSound[i]) {
                appearSound[i] = true;
                HoloUi.ui(SoundEvents.ENCHANTMENT_TABLE_USE, faction == Faction.LIGHT ? 1.5F : 0.7F, 0.5F);
            }
            boolean over = mode == Mode.CHOOSE && geos[i].ready
                    && inRect(local(geos[i], aimX, aimY), -PW / 2.0F, -PH / 2.0F, PW, PH);
            focus[i] += ((over ? 1.0F : 0.0F) - focus[i]) * 0.2F;
            double bob = Math.sin(t * 1.25D + i * 1.3D) * 0.015D;
            place(geos[i], positions[i].add(0.0D, bob, 0.0D), appear[i], 1.0F + 0.14F * focus[i], WINDOW_BLOCKS, PW);
        }
        if (appearConfirm > 0.0F && !confirmSound) {
            confirmSound = true;
            HoloUi.ui(SoundEvents.ENCHANTMENT_TABLE_USE, faction == Faction.LIGHT ? 1.8F : 0.6F, 0.8F);
        }
        place(confirmGeo, centerPos.add(0.0D, Math.sin(t * 1.1D + 0.6D) * 0.015D, 0.0D), appearConfirm, 1.12F, 1.35F, PW + 40);

        int newHover = computeHover(aimX, aimY);
        if (newHover != H_NONE && newHover != hover) {
            HoloUi.ui(SoundEvents.AMETHYST_BLOCK_CHIME, 1.7F, 0.35F);
        }
        hover = newHover;

        for (int i = 0; i < geos.length; i++) {
            drawCard(g, i, appear[i], spread, t, now - openedAt - APPEAR_DELAY_MS - i * STAGGER_MS - CONTENT_DELAY_MS);
        }

        // Encabezado sobre la ventana central.
        Geo mid = geos[geos.length / 2];
        if (mid.sx > 0.0F && appear[geos.length / 2] > 0.1F) {
            g.pose().pushPose();
            g.pose().translate(mid.cx, mid.cy, 0.0F);
            g.pose().scale(mid.sx, mid.sy, 1.0F);
            float a = Math.min(appear[geos.length / 2], 1.0F) * (1.0F - 0.6F * spread);
            HoloUi.drawScaledCentered(g, font, Component.translatable("screen.heavenhell.class.title"), 0, -PH / 2 - 40, 1.6F,
                    UiUtil.withAlpha(theme.title() | 0xFF000000, a));
            HoloUi.drawCentered(g, font, Component.translatable("screen.heavenhell.class.subtitle"), 0, -PH / 2 - 21,
                    UiUtil.withAlpha(theme.accent(), a));
            g.pose().popPose();
        }

        if (mode == Mode.CONFIRM && appearConfirm > 0.0F) {
            drawConfirm(g, appearConfirm, t, now - modeAt - 350L);
        }
        drawPointer(g, width, height, now);
    }

    private void drawCard(GuiGraphics g, int index, float appear, float dim, float t, long contentAge) {
        if (appear <= 0.0F) {
            return;
        }
        Geo geo = geos[index];
        SystemClass systemClass = classes.get(index);
        boolean available = enabled(systemClass);
        float phase = index * 1.3F;
        float alpha = HoloUi.holoAlpha(appear, t, phase) * (1.0F - 0.6F * dim) * (0.85F + 0.15F * focus[index]);

        g.pose().pushPose();
        g.pose().translate(geo.cx, geo.cy, 0.0F);
        g.pose().scale(geo.sx, geo.sy, 1.0F);

        int x = -PW / 2;
        int y = -PH / 2;
        HoloUi.drawHoloBase(g, theme, x, y, PW, PH, alpha, focus[index], t, phase, false);

        if (contentAge > 0L && alpha > 0.05F) {
            int tx = x + 12;
            int tw = PW - 24;
            int ty = y + 12;
            HoloUi.drawScaledCentered(g, font, systemClass.getDisplayName(), 0, ty, 1.1F,
                    UiUtil.withAlpha(theme.title(), alpha * HoloUi.lineAlpha(contentAge, 0)));
            ty += 14;
            HoloUi.drawCentered(g, font, Component.translatable(systemClass.getKey("role")), 0, ty,
                    UiUtil.withAlpha(theme.accent(), alpha * HoloUi.lineAlpha(contentAge, 1)));
            ty += 11;
            UiUtil.drawDivider(g, 0, ty, PW / 2 - 14, UiUtil.withAlpha(theme.border(), alpha * HoloUi.lineAlpha(contentAge, 1)));
            ty += 7;
            ty = HoloUi.drawParagraph(g, font, Component.translatable(systemClass.getKey("desc")).withStyle(Style.EMPTY.withItalic(true)),
                    tx, ty, tw, theme.text(), alpha * HoloUi.lineAlpha(contentAge, 2));
            ty += 4;
            Component weak = Component.empty()
                    .append(Component.translatable("screen.heavenhell.label.weakness")
                            .withStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(theme.accent() & 0xFFFFFF))))
                    .append(Component.literal(" "))
                    .append(Component.translatable(systemClass.getKey("weakness")));
            HoloUi.drawParagraph(g, font, weak, tx, ty, tw, theme.text(), alpha * HoloUi.lineAlpha(contentAge, 3));

            Component label = available
                    ? Component.translatable("screen.heavenhell.class.choose")
                    : Component.translatable("screen.heavenhell.class.soon");
            HoloUi.drawButton(g, font, theme, BX, BY, BW, BTN_H, label, hover == H_CARD + index, available,
                    alpha * HoloUi.lineAlpha(contentAge, 4), t);
        }
        g.pose().popPose();
    }

    private void drawConfirm(GuiGraphics g, float appear, float t, long contentAge) {
        float alpha = HoloUi.holoAlpha(appear, t, 3.3F);
        g.pose().pushPose();
        g.pose().translate(confirmGeo.cx, confirmGeo.cy, 0.0F);
        g.pose().scale(confirmGeo.sx, confirmGeo.sy, 1.0F);

        int x = -CW / 2;
        int y = -CH / 2;
        HoloUi.drawHoloBase(g, theme, x, y, CW, CH, alpha, 0.6F, t, 3.3F, true);

        if (contentAge > 0L && alpha > 0.05F && pending != SystemClass.NONE) {
            int ty = y + 16;
            HoloUi.drawScaledCentered(g, font, Component.translatable("screen.heavenhell.class.confirm.title", pending.getDisplayName()),
                    0, ty, 1.2F, UiUtil.withAlpha(theme.title(), alpha * HoloUi.lineAlpha(contentAge, 0)));
            ty += 14;
            UiUtil.drawDivider(g, 0, ty, CW / 2 - 18, UiUtil.withAlpha(theme.border(), alpha * HoloUi.lineAlpha(contentAge, 0)));
            ty += 7;
            int tx = x + 16;
            int tw = CW - 32;
            ty = HoloUi.drawParagraph(g, font, Component.translatable("screen.heavenhell.class.confirm.body"),
                    tx, ty, tw, theme.text(), alpha * HoloUi.lineAlpha(contentAge, 1));
            ty += 4;
            HoloUi.drawParagraph(g, font, Component.translatable("screen.heavenhell.confirm.permanent")
                            .withStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(theme.title() & 0xFFFFFF))),
                    tx, ty, tw, theme.title(), alpha * HoloUi.lineAlpha(contentAge, 2));

            float buttonsAlpha = alpha * HoloUi.lineAlpha(contentAge, 3);
            HoloUi.drawButton(g, font, theme, CBX1, CBY, CBW, BTN_H, Component.translatable("screen.heavenhell.confirm"),
                    hover == H_CONFIRM, true, buttonsAlpha, t);
            HoloUi.drawButton(g, font, theme, CBX2, CBY, CBW, BTN_H, Component.translatable("screen.heavenhell.back"),
                    hover == H_BACK, true, buttonsAlpha, t);
        }
        g.pose().popPose();
    }

    private void drawPointer(GuiGraphics g, int width, int height, long now) {
        int cx = width / 2;
        int cy = height / 2;
        boolean over = hover != H_NONE;
        int half = over ? 6 : 9;
        int color = UiUtil.withAlpha(over ? theme.title() | 0xFF000000 : 0xFFFFFFFF, over ? 0.95F : 0.55F);
        int len = 3;
        g.fill(cx - half, cy - half, cx - half + len, cy - half + 1, color);
        g.fill(cx - half, cy - half, cx - half + 1, cy - half + len, color);
        g.fill(cx + half - len + 1, cy - half, cx + half + 1, cy - half + 1, color);
        g.fill(cx + half, cy - half, cx + half + 1, cy - half + len, color);
        g.fill(cx - half, cy + half, cx - half + len, cy + half + 1, color);
        g.fill(cx - half, cy + half - len + 1, cx - half + 1, cy + half + 1, color);
        g.fill(cx + half - len + 1, cy + half, cx + half + 1, cy + half + 1, color);
        g.fill(cx + half, cy + half - len + 1, cx + half + 1, cy + half + 1, color);
        if (over) {
            g.fill(cx, cy, cx + 1, cy + 1, color);
        }
        long since = now - rippleAt;
        if (since >= 0L && since < 450L) {
            float k = since / 450.0F;
            int r = 6 + (int) (k * 26.0F);
            UiUtil.outline(g, cx - r, cy - r, r * 2 + 1, r * 2 + 1, UiUtil.withAlpha(theme.glow(), (1.0F - k) * 0.8F));
        }
    }
}
