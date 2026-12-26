package com.voranix.lapobla.smartphone.client;

import com.voranix.lapobla.economy.Money;
import com.voranix.lapobla.smartphone.PhoneCase;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Pantalla del telefono: un solo Screen con varias paginas (apps). Todo el estado viene del servidor. */
public class PhoneScreen extends Screen {
    private enum Page { HOME, BANK, MSGS, CHAT, CONTACTS, MARKET, NEWS, NEWS_POST, SOS, CASES, NOTES, EVENTS, GPS, CLOCK, UPGRADE, SHOP, ADMIN }

    private record App(String name, String abbr, int color, Page page) {}
    private record Btn(int x, int y, int w, int h, String label, int color, Runnable run) {}

    private static final List<App> APPS = List.of(
            new App("Banco", "$", 0x2e9e5b, Page.BANK), new App("Mensajes", "Msj", 0x2b7de0, Page.MSGS),
            new App("Contactos", "Ctc", 0x8a5cd6, Page.CONTACTS), new App("Mercado", "Mkt", 0xe08a2b, Page.MARKET),
            new App("Noticias", "VX", 0xd6a21f, Page.NEWS), new App("SOS", "SOS", 0xd63a3a, Page.SOS),
            new App("Notas", "Nts", 0xc9b02e, Page.NOTES), new App("Calendario", "Cal", 0xe05a7a, Page.EVENTS),
            new App("GPS", "GPS", 0x2aa9a0, Page.GPS), new App("Reloj", "Hr", 0x555a66, Page.CLOCK),
            new App("Carcasas", "Crc", 0xb05cc0, Page.CASES),
            new App("Tienda", "Tnd", 0x3aa0d6, Page.SHOP),
            new App("Mejorar", "+", 0x4a90e2, Page.UPGRADE),
            new App("Admin", "Adm", 0x9a2f2f, Page.ADMIN));
    private static final Set<Page> PREMIUM = Set.of(Page.MARKET, Page.NOTES, Page.EVENTS, Page.GPS, Page.CASES, Page.SHOP);

    private List<App> visibleApps() {
        boolean full = st().getBoolean("full");
        List<App> out = new ArrayList<>();
        for (App a : APPS) {
            if (a.page == Page.ADMIN) { if (st().getBoolean("staff")) out.add(a); }
            else if (a.page == Page.UPGRADE ? !full : (full || !PREMIUM.contains(a.page))) out.add(a);
        }
        return out;
    }

    private static final net.minecraft.resources.ResourceLocation LOGO = new net.minecraft.resources.ResourceLocation("lapobla", "textures/gui/voranix.png");
    private static final int W = 156;
    private int px, py, H, top, bottom;
    private Page page = Page.HOME;
    private String peer = "";
    private boolean sellTab;
    private int scroll;
    private int tickCount;
    private String toast = "";
    private boolean toastOk = true;
    private int toastTicks;
    private final List<Btn> btns = new ArrayList<>();
    private final Map<String, EditBox> boxes = new HashMap<>();
    private final Map<Integer, ItemStack> stacks = new HashMap<>();
    private int clipTop, clipBottom;
    private String adminKey = "upgrade";

    public PhoneScreen() {
        super(Component.literal("Teléfono"));
    }

    private CompoundTag st() {
        return ClientPhone.state;
    }

    private ListTag list(String key) {
        return st().getList(key, Tag.TAG_COMPOUND);
    }

    @Override
    protected void init() {
        H = Math.min(268, height - 8);
        px = (width - W) / 2;
        py = (height - H) / 2;
        top = py + 34;
        bottom = py + H - 26;
        rebuild();
    }

    private void go(Page p) {
        page = p;
        scroll = 0;
        rebuild();
    }

    private EditBox box(String key, int x, int y, int w, String hint, int max) {
        EditBox b = new EditBox(font, x, y, w, 14, Component.literal(hint));
        b.setMaxLength(max);
        b.setHint(Component.literal(hint));
        boxes.put(key, b);
        addRenderableWidget(b);
        return b;
    }

    private String val(String key) {
        EditBox b = boxes.get(key);
        return b == null ? "" : b.getValue().trim();
    }

    private void clear(String... keys) {
        for (String k : keys) if (boxes.get(k) != null) boxes.get(k).setValue("");
    }

    private void rebuild() {
        clearWidgets();
        boxes.clear();
        int cx = px + 8, cw = W - 16;
        switch (page) {
            case BANK -> {
                box("name", cx, top + 92, cw, "Nombre del jugador", 24);
                box("amount", cx, top + 110, cw, "Monto en pesos", 12).setFilter(s -> s.matches("\\d*"));
            }
            case CHAT -> box("text", cx, py + H - 44, cw - 36, "Escribe un mensaje", 200);
            case CONTACTS -> box("name", cx, top, cw - 24, "Agregar por nombre", 24);
            case MARKET -> { if (sellTab) box("price", cx, top + 52, cw, "Precio en pesos", 10).setFilter(s -> s.matches("\\d*")); }
            case NEWS_POST -> {
                box("title", cx, top, cw, "Título", 60);
                box("text", cx, top + 18, cw, "Texto", 300);
                box("url", cx, top + 36, cw, "Enlace al clip (https://...)", 200);
            }
            case SOS -> box("note", cx, top + 96, cw, "Qué pasa (opcional)", 100);
            case NOTES -> { box("a", cx, top, cw, "Título", 40); box("b", cx, top + 18, cw, "Nota", 280); }
            case EVENTS -> { box("a", cx, top, cw, "Fecha (ej. 25/12 20:00)", 20); box("b", cx, top + 18, cw, "Qué es", 80); }
            case GPS -> box("a", cx, top + 30, cw, "Nombre del lugar", 30);
            case ADMIN -> box("val", cx, top, cw, "Valor (pesos o %)", 12).setFilter(s -> s.matches("\\d*"));
            default -> { }
        }
    }

    public void onState() {
        CompoundTag s = st();
        if (s.contains("toast")) {
            toast = s.getString("toast");
            toastOk = s.getBoolean("toastOk");
            toastTicks = 100;
            if (toastOk) {
                switch (page) {
                    case BANK -> clear("amount");
                    case NOTES, EVENTS -> clear("a", "b");
                    case GPS -> clear("a");
                    case CONTACTS -> clear("name");
                    case NEWS_POST -> { clear("title", "text", "url"); page = Page.NEWS; rebuild(); }
                    case MARKET -> clear("price");
                    case SOS -> clear("note");
                    default -> { }
                }
            }
        }
        stacks.clear();
        for (Tag t : list("shop")) {
            CompoundTag c = (CompoundTag) t;
            stacks.put(-c.getInt("id"), ItemStack.of(c.getCompound("stack")));
        }
        for (Tag t : list("listings")) {
            CompoundTag c = (CompoundTag) t;
            stacks.put(c.getInt("id"), ItemStack.of(c.getCompound("stack")));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (toastTicks > 0) toastTicks--;
        if (++tickCount % 80 == 0) sendSync();
    }

    private void sendSync() {
        CompoundTag a = new CompoundTag();
        if (!peer.isEmpty()) a.putString("peer", peer);
        ClientPhone.send("sync", a);
    }

    private void act(String action, CompoundTag a) {
        if (!peer.isEmpty() && !a.contains("peer")) a.putString("peer", peer);
        ClientPhone.send(action, a);
    }

    // ---------- dibujo ----------

    private static int argb(int rgb) {
        return 0xFF000000 | rgb;
    }

    private void btn(GuiGraphics g, int x, int y, int w, int h, String label, int rgb, Runnable run, int mx, int my) {
        if (y < clipTop || y + h > clipBottom) return;
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        int c = hover ? lighten(rgb) : rgb;
        g.fill(x, y, x + w, y + h, argb(c));
        g.fill(x, y, x + w, y + 1, 0x33FFFFFF);
        String t = font.plainSubstrByWidth(label, w - 4);
        g.drawString(font, t, x + (w - font.width(t)) / 2, y + (h - 8) / 2 + 1, 0xFFFFFFFF, false);
        btns.add(new Btn(x, y, w, h, label, rgb, run));
    }

    private static int lighten(int rgb) {
        int r = Math.min(255, ((rgb >> 16) & 255) + 28), gg = Math.min(255, ((rgb >> 8) & 255) + 28), b = Math.min(255, (rgb & 255) + 28);
        return (r << 16) | (gg << 8) | b;
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x, y, color, false);
    }

    private String fit(String s, int w) {
        return font.plainSubstrByWidth(s, w);
    }

    private int wrap(GuiGraphics g, String s, int x, int y, int w, int color, int maxLines) {
        List<FormattedCharSequence> lines = font.split(Component.literal(s), w);
        int n = 0;
        for (FormattedCharSequence l : lines) {
            if (n++ >= maxLines) break;
            g.drawString(font, l, x, y, color, false);
            y += 10;
        }
        return y;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        btns.clear();
        clipTop = Integer.MIN_VALUE;
        clipBottom = Integer.MAX_VALUE;
        PhoneCase pc = PhoneCase.of(st().getString("case"));
        // marco con la carcasa
        g.fill(px - 4, py - 4, px + W + 4, py + H + 4, argb(pc.body));
        g.fill(px - 4, py - 4, px + W + 4, py - 3, argb(pc.accent));
        g.fill(px - 4, py - 4, px - 3, py + H + 4, argb(pc.accent));
        g.fill(px, py, px + W, py + H, 0xFF12141a);
        // barra de estado
        g.fill(px, py, px + W, py + 18, 0xFF1b1e27);
        text(g, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), px + 6, py + 5, 0xFFFFFFFF);
        String nm = fit(st().getString("name"), 70);
        text(g, nm, px + W - 6 - font.width(nm), py + 5, 0xFF9aa3b5);
        if (st().isEmpty()) {
            text(g, "Conectando...", px + 40, py + H / 2, 0xFFAAAAAA);
            super.render(g, mx, my, pt);
            return;
        }
        clipTop = py + 18;
        clipBottom = py + H;
        switch (page) {
            case HOME -> drawHome(g, mx, my);
            case BANK -> drawBank(g, mx, my);
            case MSGS -> drawMsgs(g, mx, my);
            case CHAT -> drawChat(g, mx, my);
            case CONTACTS -> drawContacts(g, mx, my);
            case MARKET -> drawMarket(g, mx, my);
            case NEWS -> drawNews(g, mx, my);
            case NEWS_POST -> drawNewsPost(g, mx, my);
            case SOS -> drawSos(g, mx, my);
            case CASES -> drawCases(g, mx, my);
            case NOTES -> drawNotes(g, mx, my);
            case EVENTS -> drawEvents(g, mx, my);
            case GPS -> drawGps(g, mx, my);
            case CLOCK -> drawClock(g);
            case UPGRADE -> drawUpgrade(g, mx, my);
            case SHOP -> drawShop(g, mx, my);
            case ADMIN -> drawAdmin(g, mx, my);
        }
        if (page != Page.HOME) btn(g, px + W / 2 - 30, py + H - 20, 60, 15, "Inicio", 0x3a4152, () -> { peer = ""; go(Page.HOME); }, mx, my);
        if (toastTicks > 0 && !toast.isEmpty()) {
            int ty = py + H - 40;
            g.fill(px + 4, ty - 2, px + W - 4, ty + 20, toastOk ? 0xEE1f5a36 : 0xEE6a2222);
            wrap(g, toast, px + 8, ty + 1, W - 16, 0xFFFFFFFF, 2);
        }
        super.render(g, mx, my, pt);
    }

    private void title(GuiGraphics g, String s) {
        text(g, s, px + 8, py + 22, 0xFFFFFFFF);
        g.fill(px + 8, py + 31, px + W - 8, py + 32, 0x44FFFFFF);
    }

    private void drawHome(GuiGraphics g, int mx, int my) {
        int cols = 3, cell = 46;
        int x0 = px + (W - cols * cell) / 2, y0 = py + 26;
        List<App> apps = visibleApps();
        for (int i = 0; i < apps.size(); i++) {
            App a = apps.get(i);
            int x = x0 + (i % cols) * cell, y = y0 + (i / cols) * 54;
            int ix = x + 7, iy = y;
            g.fill(ix, iy, ix + 32, iy + 32, argb(a.color));
            g.fill(ix, iy, ix + 32, iy + 1, 0x44FFFFFF);
            if (a.page == Page.NEWS) {
                g.fill(ix, iy, ix + 32, iy + 32, 0xFF000000);
                g.blit(LOGO, ix, iy, 32, 32, 0f, 0f, 128, 128, 128, 128);
            } else {
                text(g, a.abbr, ix + (32 - font.width(a.abbr)) / 2, iy + 12, 0xFFFFFFFF);
            }
            String lbl = fit(a.name, cell);
            text(g, lbl, x + (cell - font.width(lbl)) / 2, iy + 36, 0xFFD0D4DE);
            btns.add(new Btn(ix, iy, 32, 44, a.name, a.color, () -> {
                if (a.page == Page.MSGS || a.page == Page.CHAT) peer = "";
                go(a.page);
                if (a.page == Page.MSGS) sendSync();
            }));
        }
    }

    private void drawBank(GuiGraphics g, int mx, int my) {
        title(g, "Banco");
        int cx = px + 8, cw = W - 16;
        text(g, "Saldo", cx, top, 0xFF9aa3b5);
        g.pose().pushPose();
        g.pose().translate(cx, top + 9, 0);
        g.pose().scale(1.6f, 1.6f, 1f);
        text(g, Money.pesos(st().getLong("bal")), 0, 0, 0xFF6fe39a);
        g.pose().popPose();
        text(g, "Efectivo encima: " + Money.pesos(st().getLong("cash")), cx, top + 26, 0xFF9aa3b5);
        btn(g, cx, top + 38, cw, 14, "Depositar todo mi efectivo", 0x2e9e5b, () -> act("deposit", new CompoundTag()), mx, my);
        long[] amts = {1000, 5000, 10000};
        for (int i = 0; i < 3; i++) {
            long v = amts[i];
            btn(g, cx + i * 48, top + 56, 44, 14, "-" + Money.format(v), 0x3a4152, () -> {
                CompoundTag a = new CompoundTag(); a.putLong("amount", v); act("withdraw", a);
            }, mx, my);
        }
        text(g, "Transferir a otro jugador", cx, top + 79, 0xFFFFFFFF);
        ListTag on = st().getList("online", Tag.TAG_STRING);
        for (int i = 0; i < Math.min(3, on.size()); i++) {
            String n = on.getString(i);
            btn(g, cx + i * 48, top + 128, 44, 14, fit(n, 40), 0x3a4152, () -> boxes.get("name").setValue(n), mx, my);
        }
        btn(g, cx, top + 146, cw, 16, "Transferir", 0x2b7de0, () -> {
            CompoundTag a = new CompoundTag();
            a.putString("name", val("name"));
            try { a.putLong("amount", Long.parseLong(val("amount"))); } catch (NumberFormatException e) { a.putLong("amount", 0); }
            act("transfer", a);
        }, mx, my);
    }

    private void drawMsgs(GuiGraphics g, int mx, int my) {
        title(g, "Mensajes");
        btn(g, px + W - 50, py + 20, 42, 11, "Nuevo", 0x2b7de0, () -> go(Page.CONTACTS), mx, my);
        ListTag th = list("threads");
        if (th.isEmpty()) {
            wrap(g, "Aún no tienes conversaciones. Toca Nuevo y elige un contacto.", px + 8, top + 4, W - 16, 0xFF9aa3b5, 4);
            return;
        }
        drawRows(g, th.size(), 24, top, bottom, mx, my, (i, y) -> {
            CompoundTag c = th.getCompound(i);
            text(g, fit(c.getString("name"), W - 24), px + 10, y + 2, 0xFFFFFFFF);
            text(g, fit(c.getString("last"), W - 24), px + 10, y + 12, 0xFF9aa3b5);
            btns.add(new Btn(px + 4, y, W - 8, 22, "", 0, () -> openChat(c.getString("id"))));
        });
    }

    private void openChat(String id) {
        peer = id;
        go(Page.CHAT);
        sendSync();
    }

    private void drawChat(GuiGraphics g, int mx, int my) {
        CompoundTag th = st().getCompound("thread");
        title(g, fit(th.getString("name").isEmpty() ? "Chat" : th.getString("name"), W - 20));
        ListTag ms = th.getList("msgs", Tag.TAG_COMPOUND);
        int y = py + H - 52;
        int minY = top;
        g.enableScissor(px, top, px + W, py + H - 50);
        for (int i = ms.size() - 1; i >= 0 && y > minY - 40; i--) {
            CompoundTag m = ms.getCompound(i);
            boolean me = m.getBoolean("me");
            List<FormattedCharSequence> lines = font.split(Component.literal(m.getString("x")), 98);
            int h = lines.size() * 10 + 4;
            y -= h + 3;
            int bw = 0;
            for (FormattedCharSequence l : lines) bw = Math.max(bw, font.width(l));
            int bx = me ? px + W - 8 - bw - 8 : px + 8;
            g.fill(bx, y, bx + bw + 8, y + h, me ? 0xFF2b7de0 : 0xFF2d3240);
            int ly = y + 2;
            for (FormattedCharSequence l : lines) { g.drawString(font, l, bx + 4, ly, 0xFFFFFFFF, false); ly += 10; }
        }
        g.disableScissor();
        btn(g, px + W - 8 - 32, py + H - 44, 32, 14, "Enviar", 0x2b7de0, this::sendChat, mx, my);
    }

    private void sendChat() {
        String t = val("text");
        if (t.isEmpty() || peer.isEmpty()) return;
        CompoundTag a = new CompoundTag();
        a.putString("text", t);
        a.putString("peer", peer);
        ClientPhone.send("send", a);
        clear("text");
    }

    private void drawContacts(GuiGraphics g, int mx, int my) {
        title(g, "Contactos");
        int cx = px + 8, cw = W - 16;
        btn(g, cx + cw - 20, top, 20, 14, "+", 0x2e9e5b, () -> {
            CompoundTag a = new CompoundTag(); a.putString("name", val("name")); act("contact_add", a);
        }, mx, my);
        ListTag cs = list("contacts");
        if (cs.isEmpty()) wrap(g, "Agrega a alguien por su nombre de jugador. Tiene que haber entrado al servidor al menos una vez.", cx, top + 22, cw, 0xFF9aa3b5, 5);
        drawRows(g, cs.size(), 20, top + 20, bottom, mx, my, (i, y) -> {
            CompoundTag c = cs.getCompound(i);
            g.fill(cx, y + 6, cx + 6, y + 12, c.getBoolean("on") ? 0xFF3fdc6e : 0xFF666b78);
            text(g, fit(c.getString("name"), 70), cx + 10, y + 5, 0xFFFFFFFF);
            btn(g, cx + cw - 52, y + 2, 28, 14, "Msj", 0x2b7de0, () -> openChat(c.getString("id")), mx, my);
            btn(g, cx + cw - 22, y + 2, 22, 14, "x", 0x8a3333, () -> {
                CompoundTag a = new CompoundTag(); a.putString("id", c.getString("id")); act("contact_del", a);
            }, mx, my);
        });
    }

    private void drawMarket(GuiGraphics g, int mx, int my) {
        title(g, "Mercado");
        int cx = px + 8, cw = W - 16;
        btn(g, cx, top - 2 + 0, 68, 13, "Comprar", sellTab ? 0x3a4152 : 0x2b7de0, () -> { sellTab = false; go(Page.MARKET); }, mx, my);
        btn(g, cx + 72, top - 2, 68, 13, "Vender", sellTab ? 0x2b7de0 : 0x3a4152, () -> { sellTab = true; go(Page.MARKET); }, mx, my);
        if (sellTab) {
            wrap(g, "Sostén en la otra mano el ítem que quieres vender, escribe el precio y publica. Pagan a tu cuenta del banco.", cx, top + 18, cw, 0xFF9aa3b5, 4);
            btn(g, cx, top + 70, cw, 16, "Publicar ítem de la otra mano", 0x2e9e5b, () -> {
                CompoundTag a = new CompoundTag();
                try { a.putLong("price", Long.parseLong(val("price"))); } catch (NumberFormatException e) { a.putLong("price", 0); }
                act("sell", a);
            }, mx, my);
            return;
        }
        ListTag ls = list("listings");
        if (ls.isEmpty()) { text(g, "No hay publicaciones.", cx, top + 22, 0xFF9aa3b5); return; }
        drawRows(g, ls.size(), 30, top + 16, bottom, mx, my, (i, y) -> {
            CompoundTag c = ls.getCompound(i);
            ItemStack s = stacks.getOrDefault(c.getInt("id"), ItemStack.EMPTY);
            g.renderItem(s, cx, y + 2);
            g.renderItemDecorations(font, s, cx, y + 2);
            text(g, fit(s.getHoverName().getString(), 70), cx + 20, y + 2, 0xFFFFFFFF);
            text(g, Money.pesos(c.getLong("price")), cx + 20, y + 12, 0xFF6fe39a);
            text(g, fit(c.getString("seller"), 60), cx + 20, y + 21, 0xFF9aa3b5);
            int id = c.getInt("id");
            boolean mine = c.getBoolean("mine");
            btn(g, cx + cw - 40, y + 6, 40, 14, mine ? "Retirar" : "Comprar", mine ? 0x8a3333 : 0x2e9e5b, () -> {
                CompoundTag a = new CompoundTag(); a.putInt("id", id); act(mine ? "unlist" : "buy", a);
            }, mx, my);
        });
    }

    private void drawNews(GuiGraphics g, int mx, int my) {
        title(g, "Noticias");
        g.blit(LOGO, px + 58, py + 19, 12, 12, 0f, 0f, 128, 128, 128, 128);
        boolean staff = st().getBoolean("staff");
        if (staff) btn(g, px + W - 56, py + 20, 48, 11, "Publicar", 0xd6a21f, () -> go(Page.NEWS_POST), mx, my);
        ListTag ns = list("news");
        if (ns.isEmpty()) { text(g, "Sin noticias por ahora.", px + 8, top + 4, 0xFF9aa3b5); return; }
        // filas de alto variable: se calcula el alto de cada una
        int cx = px + 8, cw = W - 16;
        int[] hs = new int[ns.size()];
        int total = 0;
        for (int i = 0; i < ns.size(); i++) {
            CompoundTag c = ns.getCompound(i);
            int lines = Math.min(5, font.split(Component.literal(c.getString("text")), cw).size());
            hs[i] = 12 + lines * 10 + (c.getString("url").isEmpty() && !staff ? 0 : 16) + 8;
            total += hs[i];
        }
        scroll = Math.max(0, Math.min(scroll, Math.max(0, total - (bottom - top))));
        int y = top - scroll;
        g.enableScissor(px, top, px + W, bottom);
        int oldTop = clipTop, oldBot = clipBottom;
        clipTop = top; clipBottom = bottom;
        for (int i = 0; i < ns.size(); i++) {
            CompoundTag c = ns.getCompound(i);
            g.fill(px + 4, y, px + W - 4, y + hs[i] - 3, 0xFF1b1e27);
            text(g, fit(c.getString("title"), cw), cx, y + 3, 0xFFFFD36B);
            int ny = wrap(g, c.getString("text"), cx, y + 14, cw, 0xFFD0D4DE, 5);
            String url = c.getString("url");
            if (!url.isEmpty()) btn(g, cx, ny + 1, 70, 13, "Ver clip", 0xd63a3a, () -> openLink(url), mx, my);
            if (staff) {
                int id = c.getInt("id");
                btn(g, cx + cw - 34, ny + 1, 34, 13, "Borrar", 0x8a3333, () -> { CompoundTag a = new CompoundTag(); a.putInt("id", id); act("news_del", a); }, mx, my);
            }
            y += hs[i];
        }
        clipTop = oldTop; clipBottom = oldBot;
        g.disableScissor();
    }

    private void openLink(String url) {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new ConfirmLinkScreen(yes -> {
            if (yes) Util.getPlatform().openUri(url);
            mc.setScreen(this);
        }, url, true));
    }

    private void drawNewsPost(GuiGraphics g, int mx, int my) {
        title(g, "Publicar noticia");
        int cx = px + 8, cw = W - 16;
        wrap(g, "Solo el staff. El enlace es opcional y se muestra como botón Ver clip.", cx, top + 56, cw, 0xFF9aa3b5, 4);
        btn(g, cx, top + 100, cw, 16, "Publicar", 0xd6a21f, () -> {
            CompoundTag a = new CompoundTag();
            a.putString("title", val("title")); a.putString("text", val("text")); a.putString("url", val("url"));
            act("news_post", a);
        }, mx, my);
    }

    private void drawSos(GuiGraphics g, int mx, int my) {
        title(g, "Emergencias");
        int cx = px + 8, cw = W - 16;
        String[][] k = {{"policia", "Llamar a la Policía"}, {"ems", "Llamar ambulancia"}, {"bomberos", "Llamar a Bomberos"}};
        int[] col = {0x2b5fd6, 0xd63a3a, 0xe08a2b};
        for (int i = 0; i < 3; i++) {
            String kind = k[i][0];
            btn(g, cx, top + i * 22, cw, 18, k[i][1], col[i], () -> {
                CompoundTag a = new CompoundTag(); a.putString("kind", kind); a.putString("note", val("note")); act("sos", a);
            }, mx, my);
        }
        text(g, "Detalle:", cx, top + 84, 0xFF9aa3b5);
        wrap(g, "Se envía tu ubicación a las unidades conectadas.", cx, top + 116, cw, 0xFF9aa3b5, 3);
    }

    private void drawCases(GuiGraphics g, int mx, int my) {
        title(g, "Carcasas");
        PhoneCase cur = PhoneCase.of(st().getString("case"));
        int cx = px + 8;
        PhoneCase[] all = PhoneCase.values();
        for (int i = 0; i < all.length; i++) {
            PhoneCase c = all[i];
            int x = cx + (i % 4) * 35, y = top + (i / 4) * 44;
            g.fill(x - 1, y - 1, x + 31, y + 37, c == cur ? 0xFFFFFFFF : 0xFF2d3240);
            g.fill(x, y, x + 30, y + 36, argb(c.body));
            g.fill(x + 3, y + 4, x + 27, y + 30, 0xFF12141a);
            g.fill(x, y + 36 - 2, x + 30, y + 36, argb(c.accent));
            btns.add(new Btn(x, y, 30, 36, c.label, c.body, () -> {
                CompoundTag a = new CompoundTag(); a.putString("id", c.id); act("case", a);
            }));
        }
        text(g, "Actual: " + cur.label, cx, top + 96, 0xFFFFFFFF);
        wrap(g, "Cambia el color de tu teléfono. Se ve en tu mano y en el ítem.", cx, top + 110, W - 16, 0xFF9aa3b5, 3);
    }

    private void drawNotes(GuiGraphics g, int mx, int my) {
        title(g, "Notas");
        int cx = px + 8, cw = W - 16;
        btn(g, cx, top + 36, cw, 14, "Guardar nota", 0xc9b02e, () -> {
            CompoundTag a = new CompoundTag(); a.putString("a", val("a")); a.putString("b", val("b")); act("note_add", a);
        }, mx, my);
        drawPersonal(g, mx, my, "notes", "note_del", top + 54);
    }

    private void drawEvents(GuiGraphics g, int mx, int my) {
        title(g, "Calendario");
        int cx = px + 8, cw = W - 16;
        btn(g, cx, top + 36, cw, 14, "Guardar evento", 0xe05a7a, () -> {
            CompoundTag a = new CompoundTag(); a.putString("a", val("a")); a.putString("b", val("b")); act("event_add", a);
        }, mx, my);
        drawPersonal(g, mx, my, "events", "event_del", top + 54);
    }

    private void drawPersonal(GuiGraphics g, int mx, int my, String key, String delAction, int from) {
        ListTag l = list(key);
        int cx = px + 8, cw = W - 16;
        drawRows(g, l.size(), 24, from, bottom, mx, my, (i, y) -> {
            CompoundTag c = l.getCompound(i);
            text(g, fit(c.getString("a"), cw - 24), cx, y + 2, 0xFFFFD36B);
            text(g, fit(c.getString("b"), cw - 24), cx, y + 12, 0xFFD0D4DE);
            int idx = i;
            btn(g, cx + cw - 18, y + 4, 18, 14, "x", 0x8a3333, () -> { CompoundTag a = new CompoundTag(); a.putInt("i", idx); act(delAction, a); }, mx, my);
        });
    }

    private void drawGps(GuiGraphics g, int mx, int my) {
        title(g, "GPS");
        int cx = px + 8, cw = W - 16;
        CompoundTag s = st();
        text(g, "Estás en " + s.getInt("x") + ", " + s.getInt("y") + ", " + s.getInt("z"), cx, top, 0xFFFFFFFF);
        btn(g, cx, top + 48, cw, 14, "Guardar este lugar", 0x2aa9a0, () -> {
            CompoundTag a = new CompoundTag(); a.putString("a", val("a")); act("way_add", a);
        }, mx, my);
        ListTag l = list("way");
        drawRows(g, l.size(), 26, top + 66, bottom, mx, my, (i, y) -> {
            CompoundTag c = l.getCompound(i);
            text(g, fit(c.getString("n"), cw - 24), cx, y + 2, 0xFF7be8df);
            String info;
            if (!c.getString("dim").equals(s.getString("dim"))) info = "Otra dimensión";
            else {
                int dx = c.getInt("x") - s.getInt("x"), dz = c.getInt("z") - s.getInt("z");
                int dist = (int) Math.round(Math.sqrt((double) dx * dx + (double) dz * dz));
                info = dist + " m al " + compass(dx, dz) + "  (" + c.getInt("x") + ", " + c.getInt("y") + ", " + c.getInt("z") + ")";
            }
            text(g, fit(info, cw - 20), cx, y + 13, 0xFFD0D4DE);
            int idx = i;
            btn(g, cx + cw - 18, y + 4, 18, 14, "x", 0x8a3333, () -> { CompoundTag a = new CompoundTag(); a.putInt("i", idx); act("way_del", a); }, mx, my);
        });
    }

    private static String compass(int dx, int dz) {
        double ang = Math.toDegrees(Math.atan2(dx, -dz));
        if (ang < 0) ang += 360;
        String[] n = {"N", "NE", "E", "SE", "S", "SO", "O", "NO"};
        return n[(int) Math.round(ang / 45.0) % 8];
    }

    private void drawUpgrade(GuiGraphics g, int mx, int my) {
        title(g, "Mejorar teléfono");
        int cx = px + 8, cw = W - 16;
        wrap(g, "Tu teléfono es básico: Banco, Mensajes, Contactos, Noticias, SOS y Reloj.", cx, top, cw, 0xFFD0D4DE, 4);
        wrap(g, "El completo suma Mercado, Notas, Calendario, GPS y Carcasas.", cx, top + 40, cw, 0xFFD0D4DE, 3);
        text(g, "Precio: " + Money.pesos(st().getLong("upgradePrice")), cx, top + 76, 0xFF6fe39a);
        btn(g, cx, top + 92, cw, 18, "Mejorar con plata del banco", 0x4a90e2, () -> act("upgrade", new CompoundTag()), mx, my);
    }

    private void drawShop(GuiGraphics g, int mx, int my) {
        title(g, "Tienda");
        int cx = px + 8, cw = W - 16;
        ListTag ls = list("shop");
        if (ls.isEmpty()) { text(g, "La tienda está vacía por ahora.", cx, top + 4, 0xFF9aa3b5); return; }
        drawRows(g, ls.size(), 28, top, bottom, mx, my, (i, y) -> {
            CompoundTag c = ls.getCompound(i);
            ItemStack s = stacks.getOrDefault(-c.getInt("id"), ItemStack.EMPTY);
            g.renderItem(s, cx, y + 4);
            g.renderItemDecorations(font, s, cx, y + 4);
            text(g, fit(s.getHoverName().getString(), 70), cx + 20, y + 4, 0xFFFFFFFF);
            text(g, Money.pesos(c.getLong("price")), cx + 20, y + 15, 0xFF6fe39a);
            int id = c.getInt("id");
            btn(g, cx + cw - 40, y + 7, 40, 14, "Comprar", 0x2e9e5b, () -> {
                CompoundTag a = new CompoundTag(); a.putInt("id", id); act("shop_buy", a);
            }, mx, my);
        });
    }

    private long boxNum() {
        try { return Long.parseLong(val("val")); } catch (NumberFormatException e) { return 0; }
    }

    private void drawAdmin(GuiGraphics g, int mx, int my) {
        title(g, "Admin: precios");
        int cx = px + 8, cw = W - 16;
        String[][] cfg = {{"upgrade", "Mejora teléfono"}, {"maxprice", "Precio máx. mercado"}, {"feepct", "Comisión mercado %"}};
        for (int i = 0; i < 3; i++) {
            String key = cfg[i][0];
            long v = st().getLong(key.equals("upgrade") ? "upgradePrice" : key);
            String label = cfg[i][1] + ": " + (key.equals("feepct") ? v + "%" : Money.pesos(v));
            btn(g, cx, top + 18 + i * 16, cw, 14, label, key.equals(adminKey) ? 0x4a90e2 : 0x3a4152, () -> {
                adminKey = key;
                boxes.get("val").setValue(String.valueOf(st().getLong(key.equals("upgrade") ? "upgradePrice" : key)));
            }, mx, my);
        }
        btn(g, cx, top + 68, cw, 14, "Guardar valor seleccionado", 0x2e9e5b, () -> {
            CompoundTag a = new CompoundTag(); a.putString("key", adminKey); a.putLong("value", boxNum()); act("admin_set", a);
        }, mx, my);
        btn(g, cx, top + 86, cw, 14, "Agregar ítem de la otra mano a la tienda", 0xd6a21f, () -> {
            CompoundTag a = new CompoundTag(); a.putLong("price", boxNum()); act("shop_add", a);
        }, mx, my);
        ListTag ls = list("shop");
        text(g, "Catálogo (el valor de arriba es el nuevo precio)", cx, top + 104, 0xFF9aa3b5);
        drawRows(g, ls.size(), 22, top + 116, bottom, mx, my, (i, y) -> {
            CompoundTag c = ls.getCompound(i);
            ItemStack s = stacks.getOrDefault(-c.getInt("id"), ItemStack.EMPTY);
            text(g, fit(s.getHoverName().getString(), 62), cx, y + 1, 0xFFFFFFFF);
            text(g, Money.pesos(c.getLong("price")), cx, y + 11, 0xFF6fe39a);
            int id = c.getInt("id");
            btn(g, cx + cw - 52, y + 3, 28, 14, "$", 0x2b7de0, () -> {
                CompoundTag a = new CompoundTag(); a.putInt("id", id); a.putLong("price", boxNum()); act("shop_price", a);
            }, mx, my);
            btn(g, cx + cw - 22, y + 3, 22, 14, "x", 0x8a3333, () -> {
                CompoundTag a = new CompoundTag(); a.putInt("id", id); act("shop_del", a);
            }, mx, my);
        });
    }

    private void drawClock(GuiGraphics g) {
        title(g, "Reloj");
        int cx = px + 8;
        g.pose().pushPose();
        g.pose().translate(cx + 12, top + 6, 0);
        g.pose().scale(3f, 3f, 1f);
        text(g, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), 0, 0, 0xFFFFFFFF);
        g.pose().popPose();
        text(g, "Hora real", cx + 40, top + 36, 0xFF9aa3b5);
        var level = Minecraft.getInstance().level;
        if (level != null) {
            long t = level.getDayTime();
            int hh = (int) ((t / 1000 + 6) % 24), mm = (int) ((t % 1000) * 60 / 1000);
            text(g, String.format("En el juego: %02d:%02d  (día %d)", hh, mm, t / 24000 + 1), cx, top + 56, 0xFFD0D4DE);
        }
    }

    // ---------- listas con scroll ----------

    @FunctionalInterface
    private interface Row {
        void draw(int index, int y);
    }

    private void drawRows(GuiGraphics g, int count, int rowH, int from, int to, int mx, int my, Row row) {
        int visible = Math.max(1, (to - from) / rowH);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, count - visible)));
        int oldTop = clipTop, oldBot = clipBottom;
        clipTop = from; clipBottom = to;
        g.enableScissor(px, from, px + W, to);
        for (int i = scroll; i < Math.min(count, scroll + visible + 1); i++) {
            int y = from + (i - scroll) * rowH;
            if (y + rowH > to + rowH) break;
            row.draw(i, y);
        }
        g.disableScissor();
        clipTop = oldTop; clipBottom = oldBot;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll = Math.max(0, scroll - (int) Math.signum(delta) * (page == Page.NEWS ? 20 : 1));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        for (int i = btns.size() - 1; i >= 0; i--) {
            Btn b = btns.get(i);
            if (mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h && my >= py + 18 && my < py + H) {
                b.run.run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (page == Page.CHAT && (key == 257 || key == 335) && boxes.get("text") != null && boxes.get("text").isFocused()) {
            sendChat();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
