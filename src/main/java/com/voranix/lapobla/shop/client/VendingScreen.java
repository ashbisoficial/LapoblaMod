package com.voranix.lapobla.shop.client;

import com.voranix.lapobla.economy.Money;
import com.voranix.lapobla.shop.ShopNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** Interfaz de la maquina expendedora: rejilla de productos con icono, nombre y precio; clic en uno para comprarlo. */
public class VendingScreen extends Screen {
    private static final int COLS = 3, CW = 104, CH = 44, GAP = 6, HEAD = 34, FOOT = 34;
    private static VendingScreen current;

    private final BlockPos pos;
    private final List<ItemStack> stacks = new ArrayList<>();
    private final List<Long> prices;
    private int x0, y0, w, h;
    private Component toast = Component.empty();
    private boolean toastOk;
    private int toastTicks;

    private VendingScreen(BlockPos pos, List<String> ids, List<Long> prices) {
        super(Component.translatable("lapobla.shop.title"));
        this.pos = pos;
        this.prices = prices;
        for (String id : ids) {
            Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id.contains(":") ? id : "cocteleria:" + id));
            stacks.add(new ItemStack(it == null ? Items.BARRIER : it));
        }
    }

    public static void open(BlockPos pos, List<String> ids, List<Long> prices) {
        current = new VendingScreen(pos, ids, prices);
        Minecraft.getInstance().setScreen(current);
    }

    public static void toast(Component text, boolean ok) {
        if (current != null && Minecraft.getInstance().screen == current) {
            current.toast = text;
            current.toastOk = ok;
            current.toastTicks = 80;
        }
    }

    @Override
    protected void init() {
        int rows = (stacks.size() + COLS - 1) / COLS;
        w = COLS * CW + (COLS + 1) * GAP;
        h = HEAD + rows * CH + (rows + 1) * GAP + FOOT;
        x0 = (width - w) / 2;
        y0 = (height - h) / 2;
    }

    @Override
    public void tick() {
        if (toastTicks > 0) toastTicks--;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int cellX(int i) {
        return x0 + GAP + (i % COLS) * (CW + GAP);
    }

    private int cellY(int i) {
        return y0 + HEAD + GAP + (i / COLS) * (CH + GAP);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(x0 - 2, y0 - 2, x0 + w + 2, y0 + h + 2, 0xFF300808);
        g.fill(x0, y0, x0 + w, y0 + h, 0xFFC4202A);
        g.fill(x0 + 4, y0 + 4, x0 + w - 4, y0 + h - 4, 0xFF161B24);
        g.fill(x0 + 4, y0 + 4, x0 + w - 4, y0 + HEAD - 2, 0xFFF2B705);
        g.drawCenteredString(font, Component.translatable("lapobla.shop.title").withStyle(net.minecraft.ChatFormatting.BOLD), x0 + w / 2, y0 + 8, 0xFF3A0A0A);
        g.drawCenteredString(font, Component.translatable("lapobla.shop.subtitle"), x0 + w / 2, y0 + 20, 0xFF5A1A0A);
        int hover = -1;
        for (int i = 0; i < stacks.size(); i++) {
            int cx = cellX(i), cy = cellY(i);
            boolean over = mx >= cx && mx < cx + CW && my >= cy && my < cy + CH;
            if (over) hover = i;
            g.fill(cx, cy, cx + CW, cy + CH, over ? 0xFF3D8FD6 : 0xFF2A3342);
            g.fill(cx + 1, cy + 1, cx + CW - 1, cy + CH - 1, over ? 0xFF1F5E96 : 0xFF1E2531);
            g.fill(cx + 5, cy + 8, cx + 33, cy + 36, 0xFF0E1218);
            g.pose().pushPose();
            g.pose().translate(cx + 7, cy + 10, 0);
            g.pose().scale(1.5F, 1.5F, 1F);
            g.renderItem(stacks.get(i), 0, 0);
            g.pose().popPose();
            String name = stacks.get(i).getHoverName().getString();
            g.drawString(font, font.plainSubstrByWidth(name, CW - 40), cx + 37, cy + 9, 0xFFFFFFFF, false);
            g.drawString(font, Money.pesos(prices.get(i)), cx + 37, cy + 22, 0xFF7CE07C, false);
            g.drawString(font, "[" + (i + 1) + "]", cx + 37, cy + 33, 0xFF8892A4, false);
        }
        int fy = y0 + h - FOOT + 2;
        if (toastTicks > 0) {
            g.drawCenteredString(font, toast, x0 + w / 2, fy + 6, toastOk ? 0xFF7CE07C : 0xFFFF6B6B);
        } else {
            g.drawCenteredString(font, Component.translatable("lapobla.shop.hint1"), x0 + w / 2, fy + 2, 0xFFB8C0D0);
            g.drawCenteredString(font, Component.translatable("lapobla.shop.hint2"), x0 + w / 2, fy + 14, 0xFF8892A4);
        }
        super.render(g, mx, my, pt);
        if (hover >= 0) g.renderTooltip(font, stacks.get(hover), mx, my);
    }

    private void buy(int i) {
        if (i >= 0 && i < stacks.size()) ShopNet.CHANNEL.sendToServer(new ShopNet.Buy(pos, i));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (int i = 0; i < stacks.size(); i++) {
                int cx = cellX(i), cy = cellY(i);
                if (mx >= cx && mx < cx + CW && my >= cy && my < cy + CH) {
                    Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.2F));
                    buy(i);
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key >= 49 && key <= 57) {
            buy(key - 49);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
