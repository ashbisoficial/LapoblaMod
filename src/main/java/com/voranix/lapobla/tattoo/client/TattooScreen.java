package com.voranix.lapobla.tattoo.client;

import com.voranix.lapobla.economy.Money;
import com.voranix.lapobla.tattoo.TattooNet;
import com.voranix.lapobla.tattoo.TattooPart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Selector de zona del cuerpo: dos siluetas (frente y espalda); se hace clic en la zona donde quieres el tatuaje. */
public class TattooScreen extends Screen {
    private record Zone(TattooPart part, boolean back, int x, int y, int w, int h) {
    }

    private static final int K = 5;
    private final BlockPos pos;
    private final String design;
    private final long price;
    private final List<String> taken;
    private final List<Zone> zones = new ArrayList<>();
    private int ox, oy;

    private TattooScreen(BlockPos pos, String design, long price, List<String> taken) {
        super(Component.translatable("lapobla.tattoo.pick_title"));
        this.pos = pos;
        this.design = design;
        this.price = price;
        this.taken = taken;
    }

    public static void open(BlockPos pos, String design, long price, List<String> taken) {
        Minecraft.getInstance().setScreen(new TattooScreen(pos, design, price, taken));
    }

    @Override
    protected void init() {
        ox = width / 2;
        oy = height / 2 - 68;
        zones.clear();
        for (int f = 0; f < 2; f++) {
            boolean back = f == 1;
            int cx = ox + (back ? 70 : -70);
            int top = oy + 22;
            // vista de frente: el brazo derecho del personaje queda a la izquierda de la imagen; de espalda, al reves
            TattooPart left = back ? TattooPart.ARM_L : TattooPart.ARM_R, right = back ? TattooPart.ARM_R : TattooPart.ARM_L;
            TattooPart lleft = back ? TattooPart.LEG_L : TattooPart.LEG_R, lright = back ? TattooPart.LEG_R : TattooPart.LEG_L;
            TattooPart cl = back ? TattooPart.CHEEK_L : TattooPart.CHEEK_R, cr = back ? TattooPart.CHEEK_R : TattooPart.CHEEK_L;
            if (!back) {
                zones.add(new Zone(cl, false, cx - 4 * K, top, 4 * K, 8 * K));
                zones.add(new Zone(cr, false, cx, top, 4 * K, 8 * K));
            }
            int ty = top + 8 * K + 2;
            zones.add(new Zone(back ? TattooPart.BACK : TattooPart.CHEST, back, cx - 4 * K, ty, 8 * K, 12 * K));
            zones.add(new Zone(left, back, cx - 8 * K - 2, ty, 4 * K, 12 * K));
            zones.add(new Zone(right, back, cx + 4 * K + 2, ty, 4 * K, 12 * K));
            zones.add(new Zone(lleft, back, cx - 4 * K, ty + 12 * K + 2, 4 * K, 12 * K));
            zones.add(new Zone(lright, back, cx, ty + 12 * K + 2, 4 * K, 12 * K));
        }
    }

    private boolean valid(Zone z) {
        return TattooPart.allowed(design, z.part()) && !taken.contains(z.part().id);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int px0 = ox - 160, px1 = ox + 160, py0 = oy - 6, py1 = oy + 22 + 8 * K + 2 + 24 * K + 4 + 36;
        g.fill(px0 - 2, py0 - 2, px1 + 2, py1 + 2, 0xFF101018);
        g.fill(px0, py0, px1, py1, 0xFF1C1F2B);
        g.drawCenteredString(font, Component.translatable("lapobla.tattoo.pick_title", Component.translatable("lapobla.tattoo.name." + design)), ox, oy + 2, 0xFFFFD34D);
        g.drawCenteredString(font, Component.translatable("lapobla.tattoo.front"), ox - 70, oy + 12, 0xFF8892A4);
        g.drawCenteredString(font, Component.translatable("lapobla.tattoo.back"), ox + 70, oy + 12, 0xFF8892A4);
        Zone hover = null;
        for (Zone z : zones) {
            boolean over = mx >= z.x() && mx < z.x() + z.w() && my >= z.y() && my < z.y() + z.h();
            boolean ok = valid(z);
            if (over && ok) hover = z;
            int col = !TattooPart.allowed(design, z.part()) ? 0xFF2A2E3C : taken.contains(z.part().id) ? 0xFF6A2A2A : over ? 0xFFFFD34D : 0xFF4E86C8;
            g.fill(z.x(), z.y(), z.x() + z.w(), z.y() + z.h(), col);
            g.fill(z.x() + 1, z.y() + 1, z.x() + z.w() - 1, z.y() + z.h() - 1, !TattooPart.allowed(design, z.part()) ? 0xFF222634 : taken.contains(z.part().id) ? 0xFF4A1E1E : over ? 0xFF8A6A12 : 0xFF2C4F7E);
        }
        String foot = hover != null ? Component.translatable("lapobla.tattoo.part." + hover.part().id).getString() : Component.translatable("lapobla.tattoo.pick_hint").getString();
        g.drawCenteredString(font, foot, ox, py1 - 30, 0xFFFFFFFF);
        g.drawCenteredString(font, Component.translatable("lapobla.tattoo.price", Money.pesos(price)), ox, py1 - 18, 0xFF7CE07C);
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (Zone z : zones) {
                if (mx >= z.x() && mx < z.x() + z.w() && my >= z.y() && my < z.y() + z.h() && valid(z)) {
                    TattooNet.CHANNEL.sendToServer(new TattooNet.Choose(pos, design, z.part().id));
                    onClose();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }
}
