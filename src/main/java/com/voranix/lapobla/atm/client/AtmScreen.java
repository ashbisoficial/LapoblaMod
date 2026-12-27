package com.voranix.lapobla.atm.client;

import com.voranix.lapobla.economy.Money;
import com.voranix.lapobla.smartphone.PhoneNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Interfaz del cajero: tarjeta, PIN, y luego depositar o retirar. El saldo siempre se ve arriba. */
public class AtmScreen extends Screen {
    private record Btn(int x, int y, int w, int h, Runnable run) {}

    private static final int W = 230, H = 206;
    private CompoundTag st = new CompoundTag();
    private final BlockPos pos;
    private final List<Btn> btns = new ArrayList<>();
    private int x0, y0;
    private float zoom = 1f;
    private String local = "";       // pantalla local: "" = la del servidor, "dep", "ret", "chpin"
    private String entry = "", first = "";
    private boolean notes = true;
    private String toast = "";
    private boolean toastOk;
    private int toastTicks, tickN;

    public AtmScreen(BlockPos pos) {
        super(Component.literal("Cajero"));
        this.pos = pos;
    }

    public static void open(BlockPos pos) {
        Minecraft.getInstance().setScreen(new AtmScreen(pos));
        CompoundTag t = new CompoundTag();
        t.putInt("x", pos.getX()); t.putInt("y", pos.getY()); t.putInt("z", pos.getZ());
        PhoneNet.sendAction("atm_open", t);
    }

    private void send(String a, CompoundTag t) { PhoneNet.sendAction(a, t); }

    public void onState(CompoundTag t) {
        String prev = st.getString("stage");
        st = t;
        if (t.contains("toast")) { toast = t.getString("toast"); toastOk = t.getBoolean("ok"); toastTicks = 70; }
        String now = t.getString("stage");
        if (!now.equals(prev) && !(local.equals("chpin") && now.equals("menu") && t.contains("toast") && toastOk)) { entry = ""; first = ""; if (!local.equals("dep") && !local.equals("ret")) local = ""; }
        if (local.equals("chpin") && t.contains("toast") && toastOk) local = "";
        if (!now.equals("menu") && !now.equals("setpin") && !local.equals("")) { if (!now.equals("setpin")) local = ""; }
        entry = (local.equals("dep") || local.equals("ret")) && t.contains("toast") && toastOk ? "" : entry;
    }

    @Override
    protected void init() {
        zoom = Math.max(1f, Math.min(2.2f, Math.min((height - 16f) / H, (width - 16f) / W)));
        x0 = (width - W) / 2;
        y0 = (height - H) / 2;
    }

    @Override
    public void tick() {
        tickN++;
        if (toastTicks > 0) toastTicks--;
        if (tickN % 40 == 0) send("atm_sync", new CompoundTag());
    }

    @Override
    public void removed() {
        send("atm_close", new CompoundTag());
        super.removed();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    // ------------------------------------------------------------------ dibujo

    private void rr(GuiGraphics g, int a, int b, int c, int d, int r, int col) {
        g.fill(a + r, b, c - r, d, col);
        g.fill(a, b + r, a + r, d - r, col);
        g.fill(c - r, b + r, c, d - r, col);
        for (int i = 1; i < r; i++) {
            int inset = r - (int) Math.round(Math.sqrt(r * r - (r - i) * (r - i)));
            g.fill(a + inset, b + i - 1, a + r, b + i, col);
            g.fill(c - r, b + i - 1, c - inset, b + i, col);
            g.fill(a + inset, d - i, a + r, d - i + 1, col);
            g.fill(c - r, d - i, c - inset, d - i + 1, col);
        }
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String label, int color, int mx, int my, Runnable run) {
        boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
        rr(g, x, y, x + w, y + h, 4, 0xFF000000 | (hov ? 0xFFFFFF : 0x9fb4d6));
        rr(g, x + 1, y + 1, x + w - 1, y + h - 1, 3, 0xFF000000 | (hov ? lighter(color) : color));
        String f = font.plainSubstrByWidth(label, w - 4);
        g.drawString(font, f, x + (w - font.width(f)) / 2, y + (h - 8) / 2, 0xFFFFFFFF, false);
        btns.add(new Btn(x, y, w, h, run));
    }

    private static int lighter(int c) {
        int r = Math.min(255, ((c >> 16) & 255) + 30), gg = Math.min(255, ((c >> 8) & 255) + 30), b = Math.min(255, (c & 255) + 30);
        return (r << 16) | (gg << 8) | b;
    }

    private void bigText(GuiGraphics g, String s, int cx, int y, float sc, int col) {
        g.pose().pushPose();
        g.pose().translate(cx - font.width(s) * sc / 2f, y, 0);
        g.pose().scale(sc, sc, 1f);
        g.drawString(font, s, 0, 0, col, false);
        g.pose().popPose();
    }

    @Override
    public void render(GuiGraphics g, int mx0, int my0, float pt) {
        renderBackground(g);
        btns.clear();
        int mx = (int) ((mx0 - width / 2.0) / zoom + width / 2.0), my = (int) ((my0 - height / 2.0) / zoom + height / 2.0);
        g.pose().pushPose();
        g.pose().translate(width / 2f, height / 2f, 0);
        g.pose().scale(zoom, zoom, 1f);
        g.pose().translate(-width / 2f, -height / 2f, 0);
        // carcasa del cajero
        rr(g, x0 - 8, y0 - 8, x0 + W + 8, y0 + H + 8, 12, 0xFF2b3038);
        rr(g, x0 - 6, y0 - 6, x0 + W + 6, y0 + H + 6, 10, 0xFF4a515d);
        rr(g, x0, y0, x0 + W, y0 + H, 6, 0xFF0d1a33);
        for (int i = 0; i < H; i += 2) g.fill(x0 + 2, y0 + i, x0 + W - 2, y0 + i + 1, 0x10FFFFFF);
        String stage = st.getString("stage").equals("collect") ? "collect" : local.isEmpty() ? st.getString("stage") : local;
        boolean authed = st.getBoolean("authed");
        // cabecera: nombre del banco y saldo siempre visibles
        g.fill(x0, y0, x0 + W, y0 + 34, 0xFF14407e);
        g.fill(x0, y0 + 34, x0 + W, y0 + 35, 0xFF2f7fdc);
        g.drawString(font, "BANCO LA POBLA", x0 + 8, y0 + 6, 0xFFFFFFFF, false);
        if (authed) {
            String bal = Money.pesos(st.getLong("bal"));
            g.drawString(font, "Saldo", x0 + 8, y0 + 19, 0xFF9fc6ff, false);
            float sc = Math.min(1.5f, (W - 60f) / Math.max(1, font.width(bal)));
            g.pose().pushPose();
            g.pose().translate(x0 + W - 8 - font.width(bal) * sc, y0 + 17, 0);
            g.pose().scale(sc, sc, 1f);
            g.drawString(font, bal, 0, 0, 0xFF7dffa8, false);
            g.pose().popPose();
            String c = "Efectivo: " + Money.pesos(st.getLong("cash"));
            g.drawString(font, font.plainSubstrByWidth(c, W - 90), x0 + W - 8 - Math.min(font.width(c), W - 90), y0 + 6, 0xFFb8c8e8, false);
        } else {
            String n = st.getString("name");
            if (!n.isEmpty()) g.drawString(font, font.plainSubstrByWidth(n, W - 16), x0 + 8, y0 + 19, 0xFF9fc6ff, false);
        }
        if (st.isEmpty()) {
            bigText(g, "Conectando...", x0 + W / 2, y0 + 100, 1f, 0xFFAAAAAA);
        } else switch (stage) {
            case "card" -> drawCard(g, mx, my, true);
            case "nocard" -> drawCard(g, mx, my, false);
            case "setpin", "chpin" -> drawPin(g, mx, my, true);
            case "pin" -> drawPin(g, mx, my, false);
            case "menu" -> drawMenu(g, mx, my);
            case "collect" -> drawCollect(g, mx, my);
            case "dep", "ret" -> drawAmount(g, mx, my, stage.equals("ret"));
            default -> { }
        }
        if (toastTicks > 0 && !toast.isEmpty()) {
            String m = font.plainSubstrByWidth(toast, W - 20);
            rr(g, x0 + 8, y0 + H - 22, x0 + W - 8, y0 + H - 8, 5, toastOk ? 0xEE1f6b3c : 0xEE7a2222);
            g.drawString(font, m, x0 + (W - font.width(m)) / 2, y0 + H - 18, 0xFFFFFFFF, false);
        }
        g.pose().popPose();
    }

    private void drawCollect(GuiGraphics g, int mx, int my) {
        int cx = x0 + W / 2;
        bigText(g, "Retira tu efectivo", cx, y0 + 46, 1.3f, 0xFFFFFFFF);
        bigText(g, Money.pesos(st.getLong("pend")), cx, y0 + 64, 1.4f, 0xFF7dffa8);
        // bandeja y billetes saliendo
        int sy = y0 + 150;
        int prog = Math.min(40, tickN % 90);
        int rise = Math.min(34, prog * 2);
        for (int i = 0; i < 3; i++) {
            int bx = cx - 40 + i * 14, by = sy - rise + i * 3 - (i == 1 ? 4 : 0);
            rr(g, bx, by, bx + 54, by + 26, 2, 0xFF2f7d4b);
            rr(g, bx + 2, by + 2, bx + 52, by + 24, 2, 0xFF4fbf7a);
            g.fill(bx + 20, by + 8, bx + 34, by + 18, 0xFF2f7d4b);
        }
        rr(g, cx - 56, sy, cx + 56, sy + 10, 3, 0xFF050a14);
        rr(g, cx - 58, sy + 8, cx + 58, sy + 14, 3, 0xFF3a4252);
        button(g, cx - 60, y0 + 172, 120, 20, "Recoger efectivo", 0x2e9e5b, mx, my, () -> send("atm_collect", new CompoundTag()));
    }

    private void drawCard(GuiGraphics g, int mx, int my, boolean has) {
        int cx = x0 + W / 2;
        bigText(g, "Bienvenido", cx, y0 + 48, 1.6f, 0xFFFFFFFF);
        int bob = (int) (Math.sin(tickN / 6.0) * 3);
        int cy = y0 + 82 + bob;
        rr(g, cx - 34, cy, cx + 34, cy + 44, 5, 0xFF1c3f78);
        rr(g, cx - 33, cy + 1, cx + 33, cy + 43, 4, 0xFF2f6fc4);
        rr(g, cx - 26, cy + 10, cx - 12, cy + 22, 2, 0xFFE8C860);
        g.fill(cx - 26, cy + 30, cx + 20, cy + 32, 0xFFcfe0ff);
        g.fill(cx - 26, cy + 35, cx, cy + 37, 0xFF9fc0ee);
        if (has) {
            bigText(g, "Inserta tu tarjeta para empezar", cx, y0 + 140, 1f, 0xFFD6DEF0);
            button(g, cx - 60, y0 + 158, 120, 20, "Insertar tarjeta", 0x2e9e5b, mx, my, () -> send("atm_insert", new CompoundTag()));
        } else {
            bigText(g, "No llevas tu tarjeta", cx, y0 + 140, 1f, 0xFFFFC27a);
            button(g, cx - 60, y0 + 158, 120, 20, "Solicitar tarjeta", 0x2b7de0, mx, my, () -> send("atm_card_give", new CompoundTag()));
        }
    }

    private int keyCy(int r) { return y0 + 98 + r * 25; }

    private void drawPin(GuiGraphics g, int mx, int my, boolean create) {
        int cx = x0 + W / 2;
        int lock = st.getInt("lock");
        String title = create ? (first.isEmpty() ? "Crea tu PIN de 4 dígitos" : "Repite tu PIN") : "Ingresa tu PIN";
        bigText(g, title, cx, y0 + 42, 1.2f, 0xFFFFFFFF);
        if (lock > 0) bigText(g, "Bloqueado " + lock + " s", cx, y0 + 56, 1f, 0xFFFF8a8a);
        for (int i = 0; i < 4; i++) rr(g, cx - 28 + i * 16, y0 + 70, cx - 20 + i * 16, y0 + 78, 4, i < entry.length() ? 0xFFFFFFFF : 0x66FFFFFF);
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "<", "0", "ok"};
        for (int i = 0; i < 12; i++) {
            String k = keys[i];
            int bx = cx - 52 + (i % 3) * 36, by = y0 + 84 + (i / 3) * 24 + (i / 3 == 0 ? 0 : 0);
            button(g, bx, by, 32, 20, k.equals("<") ? "«" : k.equals("ok") ? "✓" : k, k.equals("ok") ? 0x2e9e5b : 0x27406b, mx, my, () -> key(k, create));
        }
        button(g, x0 + W - 66, y0 + 84, 58, 20, create && authedNow() ? "Cancelar" : "Retirar tarjeta", 0x8a3a3a, mx, my, () -> {
            if (create && authedNow()) { local = ""; entry = ""; first = ""; } else { entry = ""; first = ""; send("atm_eject", new CompoundTag()); }
        });
    }

    private boolean authedNow() { return st.getBoolean("authed"); }

    private void key(String k, boolean create) {
        if (k.equals("<")) { if (!entry.isEmpty()) entry = entry.substring(0, entry.length() - 1); return; }
        if (k.equals("ok")) { submitPin(create); return; }
        if (entry.length() < 4) entry += k;
        if (entry.length() == 4) submitPin(create);
    }

    private void submitPin(boolean create) {
        if (entry.length() != 4) { toast = "El PIN tiene 4 dígitos."; toastOk = false; toastTicks = 50; return; }
        CompoundTag t = new CompoundTag();
        if (create) {
            if (first.isEmpty()) { first = entry; entry = ""; return; }
            if (!first.equals(entry)) { toast = "No coinciden. Empieza de nuevo."; toastOk = false; toastTicks = 60; first = ""; entry = ""; return; }
            t.putString("pin", entry);
            send("atm_setpin", t);
        } else {
            t.putString("pin", entry);
            send("atm_pin", t);
        }
        entry = ""; first = "";
    }

    private void drawMenu(GuiGraphics g, int mx, int my) {
        int cx = x0 + W / 2;
        bigText(g, "¿Qué deseas hacer?", cx, y0 + 46, 1.2f, 0xFFFFFFFF);
        button(g, x0 + 14, y0 + 66, 94, 62, "", 0x1f7a4a, mx, my, () -> { local = "dep"; entry = ""; });
        bigText(g, "Depositar", x0 + 14 + 47, y0 + 92, 1.1f, 0xFFFFFFFF);
        g.drawString(font, "+", x0 + 14 + 44, y0 + 74, 0xFFB8FFD0, false);
        button(g, x0 + W - 108, y0 + 66, 94, 62, "", 0x2b6fd0, mx, my, () -> { local = "ret"; entry = ""; });
        bigText(g, "Retirar", x0 + W - 108 + 47, y0 + 92, 1.1f, 0xFFFFFFFF);
        g.drawString(font, "-", x0 + W - 108 + 45, y0 + 74, 0xFFCFE0FF, false);
        button(g, x0 + 14, y0 + 142, 94, 20, "Cambiar PIN", 0x44506e, mx, my, () -> { local = "chpin"; entry = ""; first = ""; });
        button(g, x0 + W - 108, y0 + 142, 94, 20, "Salir", 0x8a3a3a, mx, my, this::onClose);
    }

    private long entryAmount() {
        if (entry.isEmpty()) return 0;
        try { return Long.parseLong(entry); } catch (NumberFormatException e) { return 0; }
    }

    private void drawAmount(GuiGraphics g, int mx, int my, boolean withdraw) {
        bigText(g, withdraw ? "Retirar dinero" : "Depositar dinero", x0 + W / 2, y0 + 40, 1.1f, 0xFFFFFFFF);
        rr(g, x0 + 10, y0 + 52, x0 + W - 10, y0 + 70, 4, 0xFF081226);
        String shown = Money.pesos(entryAmount());
        g.drawString(font, shown, x0 + W - 16 - font.width(shown), y0 + 57, 0xFFFFFFFF, false);
        g.drawString(font, "Monto", x0 + 16, y0 + 57, 0xFF7f94b8, false);
        long[] pre = {1000, 5000, 10000, 20000, 50000};
        for (int i = 0; i < 5; i++) {
            long v = pre[i];
            button(g, x0 + 10 + i * 42, y0 + 74, 40, 14, "$" + (v / 1000) + "k", 0x35507d, mx, my, () -> entry = String.valueOf(v));
        }
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "<", "0", "00"};
        for (int i = 0; i < 12; i++) {
            String k = keys[i];
            button(g, x0 + 10 + (i % 3) * 36, y0 + 92 + (i / 3) * 22, 32, 19, k.equals("<") ? "«" : k, 0x27406b, mx, my, () -> {
                if (k.equals("<")) { if (!entry.isEmpty()) entry = entry.substring(0, entry.length() - 1); }
                else if (entry.length() + k.length() <= 11 && !(entry.isEmpty() && k.startsWith("0"))) entry += k;
            });
        }
        int rx = x0 + 124, rw = W - 124 - 10;
        if (withdraw) button(g, rx, y0 + 92, rw, 19, notes ? "Billetes" : "Monedas", 0x6b4fd6, mx, my, () -> notes = !notes);
        else button(g, rx, y0 + 92, rw, 19, "Todo el efectivo", 0x6b4fd6, mx, my, () -> entry = String.valueOf(Math.max(0, st.getLong("cash"))));
        button(g, rx, y0 + 114, rw, 19, withdraw ? "Retirar" : "Depositar", 0x2e9e5b, mx, my, () -> {
            long amt = entryAmount();
            if (amt <= 0) { toast = "Ingresa un monto."; toastOk = false; toastTicks = 50; return; }
            CompoundTag t = new CompoundTag();
            t.putLong("amount", amt);
            if (withdraw) t.putBoolean("notes", notes);
            send(withdraw ? "atm_withdraw" : "atm_deposit", t);
            entry = "";
        });
        button(g, rx, y0 + 136, rw, 19, "Volver", 0x44506e, mx, my, () -> { local = ""; entry = ""; });
        g.drawString(font, "Efectivo y saldo se actualizan arriba", x0 + 10, y0 + 182, 0xFF6f86ad, false);
    }

    // ------------------------------------------------------------------- entrada

    @Override
    public boolean mouseClicked(double mx0, double my0, int button) {
        double mx = (mx0 - width / 2.0) / zoom + width / 2.0, my = (my0 - height / 2.0) / zoom + height / 2.0;
        for (int i = btns.size() - 1; i >= 0; i--) {
            Btn b = btns.get(i);
            if (mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h) { b.run.run(); return true; }
        }
        return super.mouseClicked(mx0, my0, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        String stage = local.isEmpty() ? st.getString("stage") : local;
        boolean pin = stage.equals("pin") || stage.equals("setpin") || stage.equals("chpin");
        boolean amt = stage.equals("dep") || stage.equals("ret");
        if (stage.equals("collect") && (key == 257 || key == 335)) { send("atm_collect", new CompoundTag()); return true; }
        if (pin || amt) {
            String d = key >= 48 && key <= 57 ? String.valueOf(key - 48) : key >= 320 && key <= 329 ? String.valueOf(key - 320) : null;
            if (d != null) {
                if (pin) key(d, !stage.equals("pin"));
                else if (entry.length() < 11 && !(entry.isEmpty() && d.equals("0"))) entry += d;
                return true;
            }
            if (key == 259) { if (!entry.isEmpty()) entry = entry.substring(0, entry.length() - 1); return true; }
            if (key == 257 || key == 335) {
                if (pin) submitPin(!stage.equals("pin"));
                else for (int i = btns.size() - 1; i >= 0; i--) { /* Enter confirma con el boton verde */ }
                return true;
            }
        }
        return super.keyPressed(key, scan, mods);
    }
}
