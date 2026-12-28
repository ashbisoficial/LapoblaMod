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
    private static final int COLS = 3, CW = 104, CH = 46, GAP = 4, HEAD = 36, FOOT = 40;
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
            if (ok && current.pending >= 0) { current.dropped = current.stacks.get(current.pending).copy(); current.dispense = 20; }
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
        if (dispense > 0) dispense--;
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

    private int selected = -1, pending = -1;
    private int dispense;     // ticks de animacion de caida
    private ItemStack dropped = ItemStack.EMPTY;

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        // carcasa roja con borde
        g.fill(x0 - 3, y0 - 3, x0 + w + 3, y0 + h + 3, 0xFF2A0606);
        g.fill(x0, y0, x0 + w, y0 + h, 0xFFC4202A);
        g.fill(x0 + 3, y0 + 3, x0 + w - 3, y0 + 7, 0xFFE8505A);
        // cabecera luminosa
        g.fill(x0 + 6, y0 + 8, x0 + w - 6, y0 + HEAD - 4, 0xFFF2B705);
        g.drawCenteredString(font, Component.translatable("lapobla.shop.title").withStyle(net.minecraft.ChatFormatting.BOLD), x0 + w / 2, y0 + 11, 0xFF3A0A0A);
        g.drawCenteredString(font, Component.translatable("lapobla.shop.subtitle"), x0 + w / 2, y0 + 21, 0xFF5A1A0A);
        // vitrina: fondo oscuro y vidrio
        int vx0 = x0 + 6, vy0 = y0 + HEAD, vx1 = x0 + w - 6, vy1 = y0 + h - FOOT - 4;
        g.fill(vx0, vy0, vx1, vy1, 0xFF05080C);
        long t = System.currentTimeMillis();
        int hover = -1;
        int rows = (stacks.size() + COLS - 1) / COLS;
        for (int r = 0; r < rows; r++) {
            int sy = cellY(r * COLS) + CH - 4;                 // estante metalico
            g.fill(vx0 + 2, sy, vx1 - 2, sy + 3, 0xFF8E96A2);
            g.fill(vx0 + 2, sy + 3, vx1 - 2, sy + 4, 0xFF3A404A);
        }
        for (int i = 0; i < stacks.size(); i++) {
            int cx = cellX(i), cy = cellY(i);
            boolean over = mx >= cx && mx < cx + CW && my >= cy && my < cy + CH;
            if (over) hover = i;
            boolean sel = i == selected;
            // luz del compartimento
            g.fill(cx, cy, cx + CW, cy + CH - 5, sel ? 0xFF2C5A8C : over ? 0xFF1D3550 : 0xFF0F1722);
            if (over || sel) { g.fill(cx, cy, cx + CW, cy + 1, 0xFF6FB8FF); g.fill(cx, cy + CH - 6, cx + CW, cy + CH - 5, 0xFF6FB8FF); }
            // producto (3 en fila, como en los espirales reales)
            for (int k = 0; k < 3; k++) {
                g.pose().pushPose();
                g.pose().translate(cx + 4 + k * 11, cy + 4 + (k % 2) * 1, 0);
                g.pose().scale(0.75F, 0.75F, 1F);
                g.renderItem(stacks.get(i), 0, 0);
                g.pose().popPose();
            }
            // etiqueta de precio con codigo
            g.fill(cx + 38, cy + 3, cx + CW - 3, cy + CH - 8, 0xFF1A2230);
            String name = stacks.get(i).getHoverName().getString();
            g.drawString(font, font.plainSubstrByWidth(name, CW - 46), cx + 41, cy + 6, 0xFFFFFFFF, false);
            g.drawString(font, Money.pesos(prices.get(i)), cx + 41, cy + 17, 0xFF7CE07C, false);
            g.fill(cx + 2, cy + CH - 15, cx + 18, cy + CH - 7, 0xFFF2B705);
            g.drawCenteredString(font, "A" + (i + 1), cx + 10, cy + CH - 14, 0xFF2A1400);
        }
        // reflejo del vidrio
        g.fill(vx0, vy0, vx1, vy0 + 2, 0x33FFFFFF);
        g.fill(vx0 + 10, vy0, vx0 + 16, vy1, 0x0FFFFFFF);
        g.fill(vx0 + 24, vy0, vx0 + 27, vy1, 0x0AFFFFFF);
        // pie: pantalla LED, lector de tarjeta y bandeja de salida
        int fy = y0 + h - FOOT;
        g.fill(x0 + 6, fy, x0 + w - 6, y0 + h - 6, 0xFF1B1F27);
        int lx0 = x0 + 10, lx1 = x0 + w / 2 + 40;
        g.fill(lx0, fy + 4, lx1, fy + 18, 0xFF000000);
        boolean blink = (t / 400) % 2 == 0;
        Component msg = toastTicks > 0 ? toast : (selected >= 0 ? Component.literal("A" + (selected + 1) + "  " + Money.pesos(prices.get(selected))) : Component.translatable("lapobla.shop.hint1"));
        int col = toastTicks > 0 ? (toastOk ? 0xFF7CE07C : 0xFFFF6B6B) : 0xFFFFB000;
        g.drawString(font, font.plainSubstrByWidth(msg.getString(), lx1 - lx0 - 8), lx0 + 4, fy + 8, col, false);
        g.drawString(font, Component.translatable("lapobla.shop.hint2").getString(), lx0, fy + 21, 0xFF8892A4, false);
        // lector de tarjeta
        int rx = lx1 + 8;
        g.fill(rx, fy + 4, rx + 30, fy + 22, 0xFF2E3440);
        g.fill(rx + 4, fy + 8, rx + 26, fy + 10, blink ? 0xFF3DDC6A : 0xFF1C5A30);
        g.fill(rx + 4, fy + 14, rx + 26, fy + 17, 0xFF0A0C10);
        // bandeja de salida
        int tx = x0 + w - 62;
        g.fill(tx, fy + 3, x0 + w - 10, fy + 25, 0xFF0A0C10);
        g.fill(tx, fy + 3, x0 + w - 10, fy + 5, 0xFF555C68);
        if (dispense > 0 && !dropped.isEmpty()) {
            float f = 1F - dispense / 20F;
            int iy = (int) (vy1 - 4 + f * (fy + 8 - (vy1 - 4)));
            g.renderItem(dropped, tx + 18, Math.min(iy, fy + 8));
        } else if (!dropped.isEmpty()) {
            g.renderItem(dropped, tx + 18, fy + 8);
        }
        super.render(g, mx, my, pt);
        if (hover >= 0) g.renderTooltip(font, stacks.get(hover), mx, my);
    }

    private void buy(int i) {
        if (i >= 0 && i < stacks.size()) { selected = i; pending = i; ShopNet.CHANNEL.sendToServer(new ShopNet.Buy(pos, i)); }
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
