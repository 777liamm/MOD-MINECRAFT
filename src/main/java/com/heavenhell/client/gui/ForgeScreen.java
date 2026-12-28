package com.heavenhell.client.gui;

import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.gear.ForgeCosts;
import com.heavenhell.gear.GearRank;
import com.heavenhell.gear.IGear;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.C2SForgeAscendPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Ventana del Sistema de la Forja: elegís un objeto de tu inventario y lo subís de rango pagando materiales. */
public class ForgeScreen extends Screen {

    private static final int W = 320;
    private static final int H = 206;
    private static final int ROW = 22;
    private static final int ROWS = 6;

    private int selectedSlot = -1;
    private int scroll;
    private final List<Integer> slots = new ArrayList<>();

    public ForgeScreen() {
        super(Component.translatable("screen.heavenhell.forge.title"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void refresh(Inventory inventory) {
        slots.clear();
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof IGear && IGear.rank(stack).ordinal() < GearRank.values().length - 1) {
                slots.add(i);
            }
        }
        if (!slots.contains(selectedSlot)) {
            selectedSlot = slots.isEmpty() ? -1 : slots.get(0);
        }
        scroll = Mth.clamp(scroll, 0, Math.max(0, slots.size() - ROWS));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Inventory inventory = mc.player.getInventory();
        refresh(inventory);
        renderBackground(g);
        SystemTheme theme = SystemTheme.forFaction(ClientPlayerData.getFaction());
        int x = (width - W) / 2;
        int y = (height - H) / 2;
        UiUtil.drawPanel(g, x, y, W, H, theme, 0.95F, 0.5F, false);

        g.drawCenteredString(font, title, x + W / 2, y + 10, theme.title());
        UiUtil.drawDivider(g, x + W / 2, y + 23, W / 2 - 16, UiUtil.withAlpha(theme.border(), 0.8F));

        // Lista de objetos a la izquierda.
        int listX = x + 12;
        int listY = y + 32;
        int listW = 150;
        if (slots.isEmpty()) {
            g.drawString(font, Component.translatable("screen.heavenhell.forge.empty"), listX, listY + 4, theme.text(), false);
        }
        for (int row = 0; row < ROWS; row++) {
            int index = scroll + row;
            if (index >= slots.size()) {
                break;
            }
            int slot = slots.get(index);
            ItemStack stack = inventory.getItem(slot);
            int ry = listY + row * ROW;
            boolean selected = slot == selectedSlot;
            boolean hover = mouseX >= listX && mouseX < listX + listW && mouseY >= ry && mouseY < ry + ROW - 2;
            g.fill(listX, ry, listX + listW, ry + ROW - 2, UiUtil.withAlpha(selected ? theme.buttonHover() : theme.buttonBg(), hover || selected ? 1.0F : 0.7F));
            UiUtil.outline(g, listX, ry, listW, ROW - 2, UiUtil.withAlpha(selected ? theme.glow() : theme.border(), 0.9F));
            g.renderItem(stack, listX + 3, ry + 1);
            GearRank rank = IGear.rank(stack);
            g.drawString(font, Component.literal("[" + rank.letter() + "] ").withStyle(rank.color())
                    .append(Component.translatable(stack.getItem().getDescriptionId())), listX + 24, ry + 5, theme.buttonText(), false);
        }
        if (slots.size() > ROWS) {
            g.drawString(font, Component.literal((scroll + 1) + "-" + Math.min(slots.size(), scroll + ROWS) + "/" + slots.size()),
                    listX, listY + ROWS * ROW, 0xAAFFFFFF, false);
        }

        // Detalle a la derecha: costo y botón.
        int dx = x + 176;
        int dy = y + 32;
        boolean canForge = false;
        if (selectedSlot >= 0) {
            ItemStack stack = inventory.getItem(selectedSlot);
            GearRank rank = IGear.rank(stack);
            GearRank target = GearRank.byOrdinal(rank.ordinal() + 1);
            g.drawString(font, Component.translatable("screen.heavenhell.forge.ascend",
                    Component.literal(rank.letter()).withStyle(rank.color()),
                    Component.literal(target.letter()).withStyle(target.color())), dx, dy, theme.accent(), false);
            g.drawString(font, Component.translatable("screen.heavenhell.forge.cost"), dx, dy + 16, theme.text(), false);
            int cy = dy + 30;
            canForge = true;
            for (ForgeCosts.Cost cost : ForgeCosts.costs(target)) {
                ItemStack icon = new ItemStack(cost.item().get());
                int have = ForgeCosts.count(inventory, cost, selectedSlot);
                boolean ok = have >= cost.count();
                canForge &= ok;
                g.renderItem(icon, dx, cy - 3);
                g.drawString(font, Component.translatable(cost.anyRemains() ? "screen.heavenhell.forge.remains"
                        : icon.getItem().getDescriptionId()), dx + 20, cy, theme.text(), false);
                String amount = have + "/" + cost.count();
                g.drawString(font, amount, dx + 128 - font.width(amount), cy, ok ? 0xFF6FD08C : 0xFFE0707A, false);
                cy += 20;
            }
            g.drawString(font, Component.translatable("screen.heavenhell.forge.level",
                    target.requiredLevel()), dx, cy + 4, 0xAAFFFFFF, false);
        }

        int bx = x + 176;
        int by = y + H - 36;
        int bw = 128;
        boolean hoverButton = mouseX >= bx && mouseX < bx + bw && mouseY >= by && mouseY < by + 18;
        int color = canForge ? (hoverButton ? theme.buttonHover() : theme.buttonBg()) : 0xFF2A2A2E;
        g.fill(bx, by, bx + bw, by + 18, UiUtil.withAlpha(color, 1.0F));
        UiUtil.outline(g, bx, by, bw, 18, UiUtil.withAlpha(canForge ? theme.glow() : 0xFF555560, 0.9F));
        g.drawCenteredString(font, Component.translatable("screen.heavenhell.forge.button"), bx + bw / 2, by + 5,
                canForge ? (hoverButton ? theme.buttonTextHover() : theme.buttonText()) : 0xFF77777F);

        g.drawCenteredString(font, Component.translatable("screen.heavenhell.forge.hint"), x + W / 2, y + H - 14, 0x88FFFFFF);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Minecraft mc = Minecraft.getInstance();
        if (button == 0 && mc.player != null) {
            int x = (width - W) / 2;
            int y = (height - H) / 2;
            int listX = x + 12;
            int listY = y + 32;
            for (int row = 0; row < ROWS; row++) {
                int index = scroll + row;
                int ry = listY + row * ROW;
                if (index < slots.size() && mouseX >= listX && mouseX < listX + 150 && mouseY >= ry && mouseY < ry + ROW - 2) {
                    selectedSlot = slots.get(index);
                    return true;
                }
            }
            int bx = x + 176;
            int by = y + H - 36;
            if (selectedSlot >= 0 && mouseX >= bx && mouseX < bx + 128 && mouseY >= by && mouseY < by + 18) {
                ItemStack stack = mc.player.getInventory().getItem(selectedSlot);
                GearRank target = GearRank.byOrdinal(IGear.rank(stack).ordinal() + 1);
                if (ForgeCosts.canAfford(mc.player.getInventory(), target, selectedSlot)) {
                    ModNetwork.sendToServer(new C2SForgeAscendPacket(selectedSlot));
                    HoloUi.ui(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.get(), 1.2F, 0.4F);
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll = Mth.clamp(scroll - (int) Math.signum(delta), 0, Math.max(0, slots.size() - ROWS));
        return true;
    }
}
