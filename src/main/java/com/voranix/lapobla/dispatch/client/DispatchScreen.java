package com.voranix.lapobla.dispatch.client;

import com.voranix.lapobla.dispatch.Dispatch;
import com.voranix.lapobla.dispatch.DispatchNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Pantalla del computador de despacho: lista de alertas con ubicacion, distancia y boton para atender. */
public class DispatchScreen extends Screen {
    private final BlockPos pos;
    private final String kind;
    private List<DispatchNet.Entry> list;
    private static DispatchScreen current;
    private int x0, y0, w, h;

    private DispatchScreen(BlockPos pos, String kind, List<DispatchNet.Entry> list) {
        super(Component.literal("Despacho " + Dispatch.label(kind)));
        this.pos = pos; this.kind = kind; this.list = list;
    }

    public static void open(BlockPos pos, String kind, List<DispatchNet.Entry> list) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DispatchScreen ds && ds.pos.equals(pos)) { ds.list = list; ds.rebuild(); return; }
        current = new DispatchScreen(pos, kind, list);
        mc.setScreen(current);
    }

    private int accent() {
        return switch (kind) { case "ems" -> 0xFF2AAA64; case "bomberos" -> 0xFFD23C28; default -> 0xFF2858C8; };
    }

    @Override
    protected void init() {
        w = Math.min(width - 20, 330);
        h = Math.min(height - 20, 36 + 12 * 30 + 24);
        x0 = (width - w) / 2; y0 = (height - h) / 2;
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        if (w == 0) return;
        for (int i = 0; i < list.size() && 36 + (i + 1) * 30 < h - 18; i++) {
            DispatchNet.Entry e = list.get(i);
            if (!e.by().isEmpty()) continue;
            addRenderableWidget(Button.builder(Component.literal("Atender"), b -> DispatchNet.CHANNEL.sendToServer(new DispatchNet.Attend(pos, kind, e.time()))).bounds(x0 + w - 62, y0 + 36 + i * 30 + 4, 54, 18).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose()).bounds(x0 + w - 56, y0 + h - 20, 50, 16).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(x0 - 3, y0 - 3, x0 + w + 3, y0 + h + 3, 0xFF0A0C12);
        g.fill(x0, y0, x0 + w, y0 + h, 0xFF141822);
        g.fill(x0, y0, x0 + w, y0 + 26, accent());
        g.drawString(font, "DESPACHO " + Dispatch.label(kind).toUpperCase() + "  ·  ALERTAS RECIENTES", x0 + 8, y0 + 9, 0xFFFFFFFF, false);
        var me = Minecraft.getInstance().player;
        if (list.isEmpty()) g.drawString(font, "Sin alertas por ahora.", x0 + 10, y0 + 44, 0xFF8791AA, false);
        for (int i = 0; i < list.size() && 36 + (i + 1) * 30 < h - 18; i++) {
            DispatchNet.Entry e = list.get(i);
            int y = y0 + 36 + i * 30;
            boolean done = !e.by().isEmpty();
            g.fill(x0 + 6, y, x0 + w - 6, y + 27, done ? 0xFF1B2A22 : 0xFF222838);
            g.fill(x0 + 6, y, x0 + 9, y + 27, done ? 0xFF3AAA66 : 0xFFE0A030);
            int dist = me == null ? 0 : (int) Math.sqrt(me.distanceToSqr(e.x() + .5, e.y() + .5, e.z() + .5));
            g.drawString(font, e.player() + "  ·  " + e.x() + " " + e.y() + " " + e.z() + "  ·  " + dist + " m", x0 + 14, y + 4, 0xFFFFFFFF, false);
            String note = e.note().isEmpty() ? "(sin detalle)" : e.note();
            g.drawString(font, font.plainSubstrByWidth(note, w - 90), x0 + 14, y + 15, 0xFF9AA6C0, false);
            String age = e.age() < 60 ? e.age() + " s" : e.age() / 60 + " min";
            g.drawString(font, "hace " + age, x0 + w - 62, y + 4, 0xFFB8C0D8, false);
            if (done) g.drawString(font, "Atiende: " + e.by(), x0 + w - 62 - font.width("Atiende: " + e.by()) + 54, y + 15, 0xFF7CE07C, false);
        }
        super.render(g, mx, my, pt);
    }
}
