package com.heavenhell.client.gui;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.C2SChoosePathPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/**
 * Las ventanas de la elección, flotando EN el mundo: están ancladas a un punto del espacio frente al jugador,
 * se proyectan en 3D (cambian de tamaño y de inclinación según dónde estés) y se "tocan" apuntando con la mira
 * y haciendo clic. No es una pantalla (Screen): el jugador puede caminar y mirar alrededor mientras están abiertas.
 */
public class HoloChoiceView {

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

    /** Ancho de una ventana de elección en bloques. */
    private static final float WINDOW_BLOCKS = 1.15F;
    /** Separación horizontal del centro a cada ventana, en bloques. */
    private static final double SIDE_OFFSET = 0.88D;
    /** Distancia a la que flotan frente al jugador: a un brazo y medio, como un sistema pegado a la cara. */
    private static final double DISTANCE = 2.2D;
    /** Al materializarse vienen desde un poco más lejos y se acercan hasta DISTANCE. */
    private static final double APPEAR_PUSH = 0.35D;
    /** Qué tan por debajo de los ojos queda el centro (para que el título entre en pantalla). */
    private static final double EYE_DROP = 0.10D;
    /** Qué rápido se recentran las ventanas cuando giras la cámara (por segundo). Más bajo = más peso. */
    private static final double FOLLOW_RATE = 3.0D;
    /** Máximo desfase angular respecto a donde miras: nunca se quedan atrás del todo. */
    private static final double MAX_LAG = Math.toRadians(30.0D);
    /** Qué rápido siguen tu posición al caminar (por segundo). */
    private static final double POSITION_RATE = 7.0D;

    // Botón de las ventanas de elección (coordenadas locales).
    private static final int BX = -(PW - 28) / 2;
    private static final int BY = PH / 2 - 14 - BTN_H;
    private static final int BW = PW - 28;

    // Botones de la ventana de confirmación (coordenadas locales).
    private static final int CBW = (CW - 42) / 2;
    private static final int CBX1 = -CW / 2 + 14;
    private static final int CBX2 = CBX1 + CBW + 14;
    private static final int CBY = CH / 2 - 14 - BTN_H;

    // Pastilla "rechazar" (coordenadas locales de la ventana central).
    private static final int REJECT_W = 160;
    private static final int REJECT_H = 16;
    private static final int REJECT_X = -REJECT_W / 2;
    private static final int REJECT_Y = PH / 2 + 16;

    private static final int H_NONE = 0;
    private static final int H_LIGHT_BTN = 1;
    private static final int H_DARK_BTN = 2;
    private static final int H_REJECT = 3;
    private static final int H_CONFIRM = 4;
    private static final int H_BACK = 5;

    private static final long APPEAR_DELAY_MS = 200L;
    private static final long STAGGER_MS = 260L;
    private static final long CONTENT_DELAY_MS = 450L;

    /** Posición/escala de una ventana en pantalla (se guarda para saber dónde se toca). */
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
    private Faction pending = Faction.NONE;

    // Anclas en el mundo: siguen al jugador con suavidad, para que floten con peso y no salgan disparadas al girar.
    private Vec3 center;
    private Vec3 right;
    private Vec3 viewPoint;
    private double yaw;
    private Vec3 smoothEye;
    private long lastFrameMs = -1L;

    // Datos de cámara del fotograma actual.
    private Vec3 camPos = Vec3.ZERO;
    private Vector3f look = new Vector3f(0.0F, 0.0F, 1.0F);
    private Vector3f left = new Vector3f(1.0F, 0.0F, 0.0F);
    private Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
    private float focalPx = 400.0F;
    private int screenW;
    private int screenH;

    private final Geo lightGeo = new Geo();
    private final Geo darkGeo = new Geo();
    private final Geo confirmGeo = new Geo();
    private final Geo hubGeo = new Geo();

    private float spreadAmt = 0.0F;
    private float lightFocus = 0.0F;
    private float darkFocus = 0.0F;
    private int hover = H_NONE;
    private boolean soundLight;
    private boolean soundDark;
    private boolean soundConfirm;
    private long rippleAt = -10_000L;
    private boolean closeRequested;

    public HoloChoiceView(Vec3 eye, double yawRadians) {
        this.yaw = yawRadians;
        this.smoothEye = eye;
        updateAnchors(DISTANCE + APPEAR_PUSH);
    }

    private static double wrap(double angle) {
        while (angle > Math.PI) {
            angle -= Math.PI * 2.0D;
        }
        while (angle < -Math.PI) {
            angle += Math.PI * 2.0D;
        }
        return angle;
    }

    private void updateAnchors(double distance) {
        Vec3 forward = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        this.right = new Vec3(-Math.cos(yaw), 0.0D, -Math.sin(yaw));
        this.viewPoint = smoothEye;
        this.center = smoothEye.add(forward.scale(distance)).add(0.0D, -EYE_DROP, 0.0D);
    }

    /** Las ventanas se quedan un poco atrás al girar y luego se recentran; así se mueven, pero con peso. */
    private void follow(double playerYawDegrees, double dt, double distance) {
        double target = Math.toRadians(playerYawDegrees);
        yaw += wrap(target - yaw) * (1.0D - Math.exp(-dt * FOLLOW_RATE));
        double lag = wrap(target - yaw);
        if (Math.abs(lag) > MAX_LAG) {
            yaw = target - Math.signum(lag) * MAX_LAG;
        }
        double k = 1.0D - Math.exp(-dt * POSITION_RATE);
        smoothEye = smoothEye.add(camPos.subtract(smoothEye).scale(k));
        updateAnchors(distance);
    }

    public boolean isCloseRequested() {
        return closeRequested;
    }

    public boolean isHoveringButton() {
        return hover != H_NONE;
    }

    // ------------------------------------------------------------------ interacción

    /** Clic con la mira sobre lo que se esté apuntando. @return true si el clic se usó (no debe atacar). */
    public boolean click() {
        rippleAt = Util.getMillis();
        switch (hover) {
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
                return false;
            }
        }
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
        closeRequested = true;
    }

    private void rejectBoth() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.translatable("message.heavenhell.declined_both"), true);
        }
        closeRequested = true;
    }

    private static void ui(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    // ------------------------------------------------------------------ mundo

    /** Chispas alrededor de las ventanas mientras se materializan. */
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        long age = Util.getMillis() - openedAt;
        if (age > 2500L) {
            return;
        }
        Vec3 lightPos = windowPos(-1.0D, 0.0F, 0.0F);
        Vec3 darkPos = windowPos(1.0D, 0.0F, 0.0F);
        for (int i = 0; i < 2; i++) {
            double ox = (level.random.nextDouble() - 0.5D) * 1.2D;
            double oy = (level.random.nextDouble() - 0.5D) * 2.0D;
            level.addParticle(ParticleTypes.END_ROD, lightPos.x + ox, lightPos.y + oy, lightPos.z + ox, 0.0D, 0.02D, 0.0D);
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, darkPos.x + ox, darkPos.y + oy, darkPos.z + ox, 0.0D, 0.02D, 0.0D);
        }
    }

    private Vec3 windowPos(double side, float t, float bobPhase) {
        double spread = 1.0D + 0.25D * spreadAmt;
        double bob = Math.sin(t * 1.25D + bobPhase) * 0.03D;
        return center.add(right.scale(side * SIDE_OFFSET * spread)).add(0.0D, bob, 0.0D);
    }

    /** Proyecta un punto del mundo a pantalla. out = {x, y, píxeles por bloque}. @return false si está detrás de la cámara. */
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

    /** Coloca una ventana: la normal apunta al punto desde el que se invocó; se estrecha al verla de lado. */
    private void place(Geo geo, Vec3 worldPos, float appear, float sizeFactor) {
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
        float s = Mth.clamp(p[2] * WINDOW_BLOCKS / PW * sizeFactor, 0.25F, 2.4F);
        float e = easeOut(appear);
        geo.cx = p[0];
        geo.cy = p[1];
        geo.sx = s * widthFactor * (0.55F + 0.45F * e);
        geo.sy = s * (0.03F + 0.97F * e);
        geo.ready = appear >= 0.9F;
    }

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
            if (hubGeo.ready && inRect(local(hubGeo, mx, my), REJECT_X, REJECT_Y, REJECT_W, REJECT_H)) {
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

        float appearLight = appearOf(now - openedAt - APPEAR_DELAY_MS);

        double dt = lastFrameMs < 0L ? 0.0D : Mth.clamp((now - lastFrameMs) / 1000.0D, 0.0D, 0.1D);
        lastFrameMs = now;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            follow(minecraft.player.getViewYRot(partialTick), dt, DISTANCE + APPEAR_PUSH * (1.0D - easeOut(appearLight)));
        }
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

        place(lightGeo, windowPos(-1.0D, t, 0.0F), appearLight, 1.0F + 0.04F * lightFocus);
        place(darkGeo, windowPos(1.0D, t, 1.7F), appearDark, 1.0F + 0.04F * darkFocus);
        place(hubGeo, center, 1.0F, 1.0F);
        hubGeo.ready = hubGeo.sx > 0.0F && appearDark >= 0.9F;
        Vec3 confirmPos = center.add(0.0D, Math.sin(t * 1.1D + 0.6D) * 0.025D, 0.0D)
                .add(viewPoint.subtract(center).multiply(1.0D, 0.0D, 1.0D).normalize().scale(0.25D));
        place(confirmGeo, confirmPos, appearConfirm, 1.12F);

        // La mira (centro de la pantalla) es el "dedo".
        double aimX = width / 2.0D;
        double aimY = height / 2.0D;

        boolean overLight = mode == Mode.CHOOSE && lightGeo.ready && inRect(local(lightGeo, aimX, aimY), -PW / 2.0F, -PH / 2.0F, PW, PH);
        boolean overDark = mode == Mode.CHOOSE && darkGeo.ready && inRect(local(darkGeo, aimX, aimY), -PW / 2.0F, -PH / 2.0F, PW, PH);
        lightFocus += ((overLight ? 1.0F : 0.0F) - lightFocus) * 0.2F;
        darkFocus += ((overDark ? 1.0F : 0.0F) - darkFocus) * 0.2F;

        int newHover = computeHover(aimX, aimY);
        if (newHover != H_NONE && newHover != hover) {
            ui(SoundEvents.AMETHYST_BLOCK_CHIME, 1.7F, 0.35F);
        }
        hover = newHover;

        drawChoicePanel(g, Faction.LIGHT, lightGeo, appearLight, spreadAmt, lightFocus, t, 0.0F,
                now - openedAt - APPEAR_DELAY_MS - CONTENT_DELAY_MS);
        drawChoicePanel(g, Faction.DARKNESS, darkGeo, appearDark, spreadAmt, darkFocus, t, 1.7F,
                now - openedAt - APPEAR_DELAY_MS - STAGGER_MS - CONTENT_DELAY_MS);

        if (mode == Mode.CONFIRM && appearConfirm > 0.0F) {
            drawConfirmPanel(g, appearConfirm, t, now - modeAt - 350L);
        }

        if (hubGeo.sx > 0.0F) {
            g.pose().pushPose();
            g.pose().translate(hubGeo.cx, hubGeo.cy, 0.0F);
            g.pose().scale(hubGeo.sx, hubGeo.sy, 1.0F);
            drawHeader(g, t, Math.min(appearLight, 1.0F) * (1.0F - 0.6F * spreadAmt));
            if (mode == Mode.CHOOSE && appearDark >= 0.9F) {
                drawRejectPill(g);
            }
            g.pose().popPose();
        }

        drawPointer(g, width, height, now);
    }

    /** Puntero de la mira: un marco tecnológico que se cierra y brilla al apuntar a un botón, con onda al tocar. */
    private void drawPointer(GuiGraphics g, int width, int height, long now) {
        int cx = width / 2;
        int cy = height / 2;
        boolean over = hover != H_NONE;
        SystemTheme theme = mode == Mode.CONFIRM ? SystemTheme.forFaction(pending) : SystemTheme.NEUTRAL;
        int half = over ? 6 : 9;
        int color = UiUtil.withAlpha(over ? theme.title() : 0xFFFFFFFF, over ? 0.95F : 0.55F);
        // Cuatro esquinas.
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

    private void drawHeader(GuiGraphics g, float t, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        SystemTheme theme = SystemTheme.NEUTRAL;
        float pulse = 0.85F + 0.15F * (float) Math.sin(t * 2.2D);

        // Coordenadas locales de la ventana central: las coronas sobresalen 28 unidades por encima de las ventanas.
        int crestTop = -PH / 2 - 28;
        drawScaledCentered(g, Component.translatable("screen.heavenhell.choice.title"), 0, crestTop - 36, 1.6F,
                UiUtil.withAlpha(theme.title(), alpha * pulse));
        if (alpha > 0.06F) {
            g.drawCenteredString(font, Component.translatable("screen.heavenhell.choice.subtitle"), 0, crestTop - 19,
                    UiUtil.withAlpha(theme.accent(), alpha));
        }
    }

    private void drawRejectPill(GuiGraphics g) {
        SystemTheme theme = SystemTheme.NEUTRAL;
        boolean hov = hover == H_REJECT;
        int bg = hov ? theme.buttonHover() : theme.buttonBg();

        g.fillGradient(REJECT_X, REJECT_Y, REJECT_X + REJECT_W, REJECT_Y + REJECT_H,
                UiUtil.withAlpha(bg, 0.85F), UiUtil.withAlpha(UiUtil.lerpColor(bg, 0xFF000000, 0.3F), 0.85F));
        UiUtil.outline(g, REJECT_X, REJECT_Y, REJECT_W, REJECT_H, UiUtil.withAlpha(hov ? theme.title() : theme.border(), 0.8F));
        g.drawCenteredString(font, Component.translatable("screen.heavenhell.reject_both"), 0, REJECT_Y + 4,
                hov ? theme.title() : theme.text());
        g.drawCenteredString(font, Component.translatable("screen.heavenhell.hint"), 0, REJECT_Y + REJECT_H + 6,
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
