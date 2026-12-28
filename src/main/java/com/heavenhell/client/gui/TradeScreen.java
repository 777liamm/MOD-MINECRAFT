package com.heavenhell.client.gui;

import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.entity.mob.VisitorEntity;
import com.heavenhell.faction.Faction;
import com.heavenhell.gear.ForgeCosts;
import com.heavenhell.gear.IGear;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.C2STradePacket;
import com.heavenhell.shop.Offer;
import com.heavenhell.shop.Shop;
import com.heavenhell.visit.VisitorKind;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Ventana de tratos de un habitante: a la izquierda lo que entregás, a la derecha lo que recibís. */
public class TradeScreen extends Screen {

    private static final int W = 300;
    private static final int H = 196;
    private static final int ROW = 24;
    private static final int ROWS = 6;

    private final int entityId;
    private final VisitorKind kind;
    private int scroll;

    public TradeScreen(int entityId, VisitorKind kind) {
        super(Component.translatable(kind.langKey("name")));
        this.entityId = entityId;
        this.kind = kind;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private List<Offer> offers() {
        return Shop.offers(kind, ClientPlayerData.getSystemClass());
    }

    @Override
    public void tick() {
        if (minecraft == null || minecraft.player == null || minecraft.level == null
                || !(minecraft.level.getEntity(entityId) instanceof VisitorEntity visitor)
                || minecraft.player.distanceToSqr(visitor) > 64.0D) {
            onClose();
        }
    }

    private boolean available(Offer offer) {
        return minecraft != null && minecraft.player != null && ClientPlayerData.getLevel() >= offer.level()
                && ForgeCosts.canAfford(minecraft.player.getInventory(), offer.cost(), -1);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (minecraft == null || minecraft.player == null) {
            return;
        }
        SystemTheme theme = kind.faction() == Faction.LIGHT ? SystemTheme.LIGHT : SystemTheme.DARK;
        int x = (width - W) / 2;
        int y = (height - H) / 2;
        UiUtil.drawPanel(g, x, y, W, H, theme, 0.95F, 0.5F, false);
        g.drawCenteredString(font, title, x + W / 2, y + 10, theme.title());
        UiUtil.drawDivider(g, x + W / 2, y + 23, W / 2 - 16, UiUtil.withAlpha(theme.border(), 0.8F));

        List<Offer> offers = offers();
        scroll = Mth.clamp(scroll, 0, Math.max(0, offers.size() - ROWS));
        List<Component> tooltip = null;
        for (int row = 0; row < ROWS && scroll + row < offers.size(); row++) {
            Offer offer = offers.get(scroll + row);
            int ry = y + 30 + row * ROW;
            boolean can = available(offer);
            boolean hover = mouseX >= x + 10 && mouseX < x + W - 10 && mouseY >= ry && mouseY < ry + ROW - 2;
            g.fill(x + 10, ry, x + W - 10, ry + ROW - 2,
                    UiUtil.withAlpha(hover && can ? theme.buttonHover() : theme.buttonBg(), can ? 0.95F : 0.5F));
            UiUtil.outline(g, x + 10, ry, W - 20, ROW - 2, UiUtil.withAlpha(hover && can ? theme.glow() : theme.border(), 0.7F));

            int cx = x + 15;
            for (ForgeCosts.Cost cost : offer.cost()) {
                ItemStack icon = new ItemStack(cost.item().get());
                int have = ForgeCosts.count(minecraft.player.getInventory(), cost, -1);
                g.renderItem(icon, cx, ry + 3);
                String amount = String.valueOf(cost.count());
                g.drawString(font, amount, cx + 17, ry + 7, have >= cost.count() ? 0xFF8FE0A8 : 0xFFE0707A, false);
                if (mouseX >= cx && mouseX < cx + 16 && mouseY >= ry + 3 && mouseY < ry + 19) {
                    tooltip = new ArrayList<>();
                    tooltip.add(icon.getHoverName());
                    tooltip.add(Component.translatable("screen.heavenhell.trade.have", have));
                }
                cx += 20 + font.width(amount);
            }
            g.drawString(font, ">", x + 130, ry + 7, theme.accent(), false);

            ItemStack result = offer.result().get();
            g.renderItem(result, x + 142, ry + 3);
            g.renderItemDecorations(font, result, x + 142, ry + 3);
            MutableComponent name = Component.empty();
            if (result.getItem() instanceof IGear) {
                name.append(Component.literal("[" + IGear.rank(result).letter() + "] ").withStyle(IGear.rank(result).color()));
            }
            name.append(result.getItem().getName(result));
            if (ClientPlayerData.getLevel() < offer.level()) {
                name = Component.translatable("screen.heavenhell.trade.level", offer.level());
            } else if (offer.xp() > 0) {
                name.append(Component.literal("  +" + offer.xp() + " XP"));
            }
            g.drawString(font, font.substrByWidth(name, W - 176).getString(), x + 162, ry + 7,
                    can ? theme.buttonText() : 0xFF8A8A92, false);
        }
        if (offers.size() > ROWS) {
            g.drawCenteredString(font, (scroll + 1) + "-" + Math.min(offers.size(), scroll + ROWS) + " / " + offers.size(),
                    x + W / 2, y + H - 13, 0x99FFFFFF);
        }
        super.render(g, mouseX, mouseY, partialTick);
        if (tooltip != null) {
            g.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = (width - W) / 2;
        int y = (height - H) / 2;
        List<Offer> offers = offers();
        for (int row = 0; button == 0 && row < ROWS && scroll + row < offers.size(); row++) {
            int ry = y + 30 + row * ROW;
            if (mouseX >= x + 10 && mouseX < x + W - 10 && mouseY >= ry && mouseY < ry + ROW - 2) {
                if (available(offers.get(scroll + row))) {
                    ModNetwork.sendToServer(new C2STradePacket(entityId, scroll + row));
                    HoloUi.ui(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.get(), 1.2F, 0.4F);
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll = Mth.clamp(scroll - (int) Math.signum(delta), 0, Math.max(0, offers().size() - ROWS));
        return true;
    }
}
