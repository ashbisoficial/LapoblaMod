package com.voranix.lapobla.smartphone.client;

import com.voranix.lapobla.economy.Money;
import com.voranix.lapobla.smartphone.PhoneCase;
import com.voranix.lapobla.smartphone.PhoneItem;
import com.voranix.lapobla.smartphone.PhoneModel;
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

import java.io.File;
import java.io.FileInputStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Pantalla del telefono: un solo Screen con varias paginas (apps). Todo el estado viene del servidor. */
public class PhoneScreen extends Screen {
    private enum Page { HOME, BANK, MSGS, CHAT, CONTACTS, MARKET, NEWS, NEWS_POST, SOS, CASES, NOTES, EVENTS, GPS, CLOCK, UPGRADE, SHOP, ADMIN, ADMIN2, SETTINGS, LOCKSET, SEARCH, PHONES, CALC, CAMERA, GALLERY, WEATHER, STOPWATCH, SNAKE, CALLS, CALL, SOCIAL, SOCIAL_POST }

    private record App(String name, String abbr, int color, Page page) {}
    private record Btn(int x, int y, int w, int h, String label, int color, Runnable run) {}

    private static final List<App> APPS = List.of(
            new App("Banco", "$", 0x2e9e5b, Page.BANK), new App("WhatsApp", "WA", 0x25a244, Page.MSGS),
            new App("Contactos", "Ctc", 0x8a5cd6, Page.CONTACTS), new App("Llamadas", "Tel", 0x2fb55a, Page.CALLS), new App("Instagram", "IG", 0xe1306c, Page.SOCIAL), new App("Mercado", "Mkt", 0xe08a2b, Page.MARKET),
            new App("Noticias", "VX", 0xd6a21f, Page.NEWS), new App("SOS", "SOS", 0xd63a3a, Page.SOS),
            new App("Notas", "Nts", 0xc9b02e, Page.NOTES), new App("Calendario", "Cal", 0xe05a7a, Page.EVENTS),
            new App("GPS", "GPS", 0x2aa9a0, Page.GPS), new App("Reloj", "Hr", 0x555a66, Page.CLOCK),
            new App("Carcasas", "Crc", 0xb05cc0, Page.CASES),
            new App("Tienda", "Tnd", 0x3aa0d6, Page.SHOP),
            new App("Móviles", "Mov", 0x14b8a6, Page.PHONES), new App("Ajustes", "Aj", 0x6b7280, Page.SETTINGS), new App("Calculadora", "Clc", 0xf0883e, Page.CALC),
            new App("Clima", "Clm", 0x3b9ae1, Page.WEATHER), new App("Cronómetro", "Crn", 0x2f9e8f, Page.STOPWATCH),
            new App("Cámara", "Cam", 0x374151, Page.CAMERA), new App("Galería", "Gal", 0xa855f7, Page.GALLERY),
            new App("Snake", "Snk", 0x22a55a, Page.SNAKE),
            new App("Mejorar", "+", 0x4a90e2, Page.UPGRADE),
            new App("Admin", "Adm", 0x9a2f2f, Page.ADMIN),
            new App("Máquinas", "$", 0xb5651d, Page.ADMIN2));
    private static final Set<Page> PREMIUM = Set.of(Page.MARKET, Page.NOTES, Page.EVENTS, Page.GPS, Page.CASES, Page.SHOP, Page.CAMERA, Page.GALLERY, Page.SNAKE);

    private List<App> visibleApps() {
        boolean full = st().getBoolean("full");
        List<App> out = new ArrayList<>();
        for (App a : APPS) {
            if (a.page == Page.ADMIN || a.page == Page.ADMIN2) { if (st().getBoolean("staff")) out.add(a); }
            else if (a.page == Page.UPGRADE ? !full : (full || !PREMIUM.contains(a.page))) out.add(a);
        }
        return out;
    }

    private static final net.minecraft.resources.ResourceLocation LOGO = new net.minecraft.resources.ResourceLocation("lapobla", "textures/gui/voranix.png");
    private int W = 156;
    private int px, px0, py, H, top, bottom;
    private PhoneModel model = PhoneModel.LITE;
    private Page page = Page.HOME;
    private String peer = "";
    private int commentId;
    private boolean callRecents;
    private long callRecv;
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

    // --- fondos de pantalla ---
    private record Wall(String name, int c1, int c2) {}
    private static final Wall[] WALLS = {
            new Wall("Noche", 0x1a2350, 0x3a1d5c), new Wall("Atardecer", 0xF7971E, 0xC2185B), new Wall("Océano", 0x0f4c81, 0x1fa2a6),
            new Wall("Bosque", 0x0f3d26, 0x3f9b5f), new Wall("Chicle", 0xff9acb, 0x9b5de5), new Wall("Grafito", 0x2a2d35, 0x0b0c0f),
            new Wall("Aurora", 0x00c9a7, 0x4b2a85), new Wall("Cereza", 0x7a0f2b, 0xe0405a), new Wall("Cielo", 0x5aa9ff, 0xcfe8ff),
            new Wall("Voranix", 0x050505, 0x181826), new Wall("Mundo", 0, 0)};

    // --- estado de pantalla de bloqueo / inicio ---
    private boolean locked;
    private float zoom = 1f;
    private int focX = -1, focY = -1;
    private long animStart;
    private boolean closing;
    private int lockStage;               // 0 = pantalla con widgets, 1 = ingresar codigo
    private boolean unlockWait, pendingSettings;
    private String secret = "";          // PIN que se esta escribiendo
    private final List<Integer> pat = new ArrayList<>();
    private boolean patDown;
    private double patMx, patMy;
    private String setType = "pin", firstEntry = "";
    private int setStage;
    private Double oldGamma;
    private int homePage, homePages = 1;
    private float slide;
    private boolean pressing;
    private double pressX, pressY;
    private Btn pressedBtn;

    // --- calculadora ---
    private String calcCur = "0";
    private double calcAcc;
    private char calcOp;
    private boolean calcFresh;

    // --- cronometro ---
    private long swStart, swAcc;
    private boolean swRun;
    private final List<Long> laps = new ArrayList<>();

    // --- galeria ---
    private List<File> shots = new ArrayList<>();
    private int shotIdx;
    private net.minecraft.client.renderer.texture.DynamicTexture shotTex;
    private net.minecraft.resources.ResourceLocation shotRl;
    private int shotW, shotH;

    // --- snake ---
    private static final int SN = 14, SC = 9;
    private final int[] sx = new int[SN * SN], sy = new int[SN * SN];
    private int slen, sdir, sndir, fx, fy, score, snakeTick;
    private boolean snakeOver, snakeStarted;
    private final Random rnd = new Random();

    public PhoneScreen() {
        super(Component.literal("Teléfono"));
        PhonePrefs.load();
        locked = true;
        animStart = System.currentTimeMillis();
        var pl = Minecraft.getInstance().player;
        if (pl != null) model = PhoneModel.of(pl.getItemInHand(PhoneItem.holding(pl)));
    }

    private CompoundTag st() {
        return ClientPhone.state;
    }

    private ListTag list(String key) {
        return st().getList(key, Tag.TAG_COMPOUND);
    }

    @Override
    protected void init() {
        int hm;
        switch (model) {
            case MINI -> { W = 128; hm = 232; }
            case MAX -> { W = 176; hm = 288; }
            case AIR -> { W = 148; hm = 278; }
            case FOLD -> { W = 216; hm = 250; }
            case FLIP -> { W = 140; hm = 252; }
            case DUO -> { W = 140; hm = 214; }
            default -> { W = 156; hm = 268; }
        }
        W = Math.min(W, Math.max(100, (model == PhoneModel.DUO ? (width - 50) / 2 : width - 28)));
        PhoneCase pc0 = curCase();
        int extra = pc0.ears() ? 34 : 0;     // espacio para orejitas arriba y colgante abajo
        H = Math.min(hm, height - 8 - 2 * extra);
        if (model == PhoneModel.DUO) {
            px0 = (width - (2 * W + 14)) / 2;
            px = px0 + W + 14;
        } else {
            px = (width - W) / 2;
        }
        py = (height - H) / 2;
        float tw = model == PhoneModel.DUO ? 2 * W + 14 : W;
        zoom = Math.max(1f, Math.min(1.9f, Math.min((height - 20f) / (H + 26f + 2 * extra), (width - 20f) / (tw + 26f))));
        top = py + 34;
        bottom = py + H - 26;
        rebuild();
    }

    private void go(Page p) {
        if (p == Page.HOME) { attach = null; attachChat = false; pickFor = 0; draft = ""; PhotoCache.setPreview(null); }
        focX = -1;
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
            case SEARCH -> box("q", cx, top, cw, "Buscar apps", 20);
            case CALL -> { if (st().getCompound("call").getString("status").equals("active")) box("line", cx, py + H - 34, cw - 34, "Decir algo", 100); }
            case SOCIAL_POST -> box("text", cx, top, cw, commentId == 0 ? "¿Qué estás pensando?" : "Escribe un comentario", commentId == 0 ? 200 : 120);
            case ADMIN2 -> { box("val", cx, top, cw, "Valor en pesos (para $)", 12).setFilter(s -> s.matches("\\d*")); box("txt", cx, top + 17, cw, "Texto cartel: linea1|linea2|linea3", 80); }
            case ADMIN -> box("val", cx, top, cw, "Valor (pesos o %)", 12).setFilter(s -> s.matches("\\d*"));
            default -> { }
        }
    }

    public void onState() {
        CompoundTag s = st();
        if (s.getBoolean("locked")) {
            if (!locked) lockStage = 0;
            locked = true;
        } else if (unlockWait) {
            locked = false;
            unlockWait = false;
            lockStage = 0;
            secret = "";
            if (pendingSettings) { pendingSettings = false; go(Page.LOCKSET); }
        }
        if (!locked && s.contains("call")) {
            callRecv = System.currentTimeMillis();
            if (page != Page.CALL) { go(Page.CALL); } else if (boxes.get("line") == null && s.getCompound("call").getString("status").equals("active")) rebuild();
        } else if (page == Page.CALL && !s.contains("call")) go(Page.CALLS);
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
                    case SOCIAL_POST -> { clear("text"); attach = null; PhotoCache.setPreview(null); go(Page.SOCIAL); }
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
        if (closing && System.currentTimeMillis() - animStart >= 430) super.onClose();
        if (toastTicks > 0) toastTicks--;
        if (++tickCount % (st().contains("call") || page == Page.CALL || page == Page.CALLS ? 20 : 80) == 0) sendSync();
        if (page == Page.SNAKE && snakeStarted && !snakeOver && tickCount % 4 == 0 && !locked) snakeStep();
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

    private void rrect(GuiGraphics g, int x1, int y1, int x2, int y2, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2)));
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
            g.fill(x1 + inset, y1 + i, x2 - inset, y1 + i + 1, color);
            g.fill(x1 + inset, y2 - i - 1, x2 - inset, y2 - i, color);
        }
        g.fill(x1, y1 + r, x2, y2 - r, color);
    }

    private void btn(GuiGraphics g, int x, int y, int w, int h, String label, int rgb, Runnable run, int mx, int my) {
        if (y < clipTop || y + h > clipBottom) return;
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        rrect(g, x, y, x + w, y + h, 3, argb(hover ? lighten(rgb) : rgb));
        String t = font.plainSubstrByWidth(label, w - 4);
        g.drawString(font, t, x + (w - font.width(t)) / 2, y + (h - 8) / 2 + 1, 0xFFFFFFFF, false);
        btns.add(new Btn(x, y, w, h, label, rgb, run));
    }

    private static int lighten(int rgb) {
        int r = Math.min(255, ((rgb >> 16) & 255) + 28), gg = Math.min(255, ((rgb >> 8) & 255) + 28), b = Math.min(255, (rgb & 255) + 28);
        return (r << 16) | (gg << 8) | b;
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        if (x >= px && x < px + W - 6) s = font.plainSubstrByWidth(s, px + W - 6 - x);
        g.drawString(font, s, x, y, color, false);
    }

    private void ctext(GuiGraphics g, String s, int cxm, int y, int color) {
        text(g, s, cxm - font.width(s) / 2, y, color);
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

    private PhoneCase curCase() {
        if (st().contains("case")) return PhoneCase.of(st().getString("case"));
        var pl = Minecraft.getInstance().player;
        return pl == null ? PhoneCase.CLASICA : PhoneCase.of(pl.getItemInHand(PhoneItem.holding(pl)));
    }

    private void drawStatus(GuiGraphics g, boolean time, boolean icons) {
        if (time) text(g, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), px + 12, py + 6, 0xFFFFFFFF);
        switch (model) {
            case LITE -> rrect(g, px + W / 2 - 10, py + 5, px + W / 2 + 10, py + 8, 1, 0xFF000000);
            case AIR, FOLD, FLIP -> rrect(g, px + W / 2 - 3, py + 4, px + W / 2 + 3, py + 10, 3, 0xFF000000);
            default -> {
                rrect(g, px + W / 2 - 16, py + 4, px + W / 2 + 16, py + 12, 4, 0xFF000000);
                g.fill(px + W / 2 + 8, py + 7, px + W / 2 + 11, py + 10, 0xFF1c2a44);
            }
        }
        if (icons) {
            for (int i = 0; i < 4; i++) g.fill(px + W - 44 + i * 3, py + 11 - (i + 2), px + W - 42 + i * 3, py + 11, 0xFFFFFFFF);
            rrect(g, px + W - 28, py + 5, px + W - 12, py + 11, 2, 0xFFFFFFFF);
            g.fill(px + W - 12, py + 7, px + W - 11, py + 9, 0xFFFFFFFF);
            g.fill(px + W - 27, py + 6, px + W - 17, py + 10, 0xFF3fdc6e);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx0, int my0, float pt) {
        renderBackground(g);
        btns.clear();
        final int mx = (int) zx(mx0), my = (int) zy(my0);
        g.pose().pushPose();
        g.pose().translate(width / 2f, height / 2f, 0);
        g.pose().scale(zoom, zoom, 1f);
        g.pose().translate(-width / 2f, -height / 2f, 0);
        float ap = animP();
        boolean anim = ap < 1f;
        if (!anim) {
            drawBody(g, mx, my);
        } else {
            g.pose().pushPose();
            if (model == PhoneModel.FLIP) {
                float cy = py + H + 6;
                g.pose().translate(0, cy, 0); g.pose().scale(1f, 0.5f + 0.5f * ap, 1f); g.pose().translate(0, -cy, 0);
            } else {
                float cx = width / 2f;
                g.pose().translate(cx, 0, 0); g.pose().scale(0.5f + 0.5f * ap, 1f, 1f); g.pose().translate(-cx, 0, 0);
            }
            drawBody(g, mx, my);
            int sh = (int) ((1f - ap) * 150) << 24;
            int Lx = model == PhoneModel.DUO ? px0 : px;
            if (model == PhoneModel.FLIP) g.fill(Lx - 8, py - 8, px + W + 8, py + H / 2, sh);
            else if (model == PhoneModel.FOLD) g.fill(px + W / 2, py - 8, px + W + 8, py + H + 8, sh);
            g.pose().popPose();
            btns.clear();
        }
        drawFocus(g);
        super.render(g, mx, my, pt);
        g.pose().popPose();
    }

    private void drawBody(GuiGraphics g, int mx, int my) {
        clipTop = Integer.MIN_VALUE;
        clipBottom = Integer.MAX_VALUE;
        PhoneCase pc = curCase();
        boolean duo = model == PhoneModel.DUO;
        int L = duo ? px0 : px;
        if (pc.ears()) drawEars(g, pc, L);
        // cuerpo del telefono: marco redondeado (hueco para que se vea el mundo a traves de la pantalla), botones laterales
        band(g, L - 6, py - 6, px + W + 6, py + H + 6, 18, L - 5, py - 5, px + W + 5, py + H + 5, 17, argb(pc.accent));
        band(g, L - 5, py - 5, px + W + 5, py + H + 5, 17, L, py, px + W, py + H, 13, argb(pc.body));
        g.fill(L - 8, py + 50, L - 6, py + 64, argb(pc.accent));
        g.fill(L - 8, py + 70, L - 6, py + 84, argb(pc.accent));
        g.fill(px + W + 6, py + 62, px + W + 8, py + 86, argb(pc.accent));
        if (pc.ears()) drawCharm(g, pc, L);
        if (pc.glitter()) drawSparkles(g, pc, L);
        if (duo) {
            // bisagra entre las dos pantallas
            g.fill(px0 + W, py - 5, px, py + H + 5, argb(pc.body));
            g.fill(px0 + W + 5, py - 5, px - 5, py + H + 5, 0xFF0d0f14);
            int rx = px;
            px = px0;
            Page keep = page;
            page = Page.HOME;
            screen(g, mx, my, true);
            page = keep;
            px = rx;
            screen(g, mx, my, false);
        } else {
            screen(g, mx, my, false);
            if (model == PhoneModel.FLIP) { g.fill(px + 2, py + H / 2, px + W - 2, py + H / 2 + 1, 0x66000000); g.fill(px + 2, py + H / 2 + 1, px + W - 2, py + H / 2 + 2, 0x22FFFFFF); }
            if (model == PhoneModel.FOLD) { g.fill(px + W / 2, py + 14, px + W / 2 + 1, py + H - 14, 0x44000000); g.fill(px + W / 2 + 1, py + 14, px + W / 2 + 2, py + H - 14, 0x18FFFFFF); }
        }
    }

    private void drawFocus(GuiGraphics g) {
        if (locked || focX < 0) return;
        Btn b = btnAt(focX, focY);
        if (b == null) return;
        int c = 0xFFFFE066;
        g.fill(b.x - 1, b.y - 1, b.x + b.w + 1, b.y, c); g.fill(b.x - 1, b.y + b.h, b.x + b.w + 1, b.y + b.h + 1, c);
        g.fill(b.x - 1, b.y, b.x, b.y + b.h, c); g.fill(b.x + b.w, b.y, b.x + b.w + 1, b.y + b.h, c);
    }

    private Btn btnAt(int x, int y) {
        Btn best = null;
        for (Btn b : btns) {
            if (b.w <= 0 || b.h <= 0 || x < b.x || x >= b.x + b.w || y < b.y || y >= b.y + b.h) continue;
            if (best == null || b.w * b.h < best.w * best.h) best = b;
        }
        return best;
    }

    /** Navegacion con flechas: mueve el foco al boton mas cercano en esa direccion. Devuelve false si no habia a donde ir. */
    private boolean moveFocus(int dx, int dy) {
        Btn cur = focX < 0 ? null : btnAt(focX, focY);
        int cx = cur == null ? px + W / 2 : cur.x + cur.w / 2, cy = cur == null ? py + 20 : cur.y + cur.h / 2;
        Btn best = null;
        double bs = Double.MAX_VALUE;
        for (Btn b : btns) {
            if (b == cur || b.w < 6 || b.h < 6 || b.y < py + 14 || b.y + b.h > py + H || b.w > W - 4 && b.h > H / 2) continue;
            int bx = b.x + b.w / 2, by = b.y + b.h / 2;
            double fwd = dx != 0 ? (bx - cx) * dx : (by - cy) * dy;
            double side = dx != 0 ? Math.abs(by - cy) : Math.abs(bx - cx);
            if (cur == null) { fwd = 1; side = Math.hypot(bx - cx, by - cy); }
            if (fwd < 3) continue;
            double sc = fwd + side * 2.5;
            if (sc < bs) { bs = sc; best = b; }
        }
        if (best == null) return false;
        focX = best.x + best.w / 2; focY = best.y + best.h / 2;
        return true;
    }

    private void scis(GuiGraphics g, int x0, int y0, int x1, int y1) {
        float cx = width / 2f, cy = height / 2f;
        g.enableScissor(Math.round(cx + (x0 - cx) * zoom), Math.round(cy + (y0 - cy) * zoom), Math.round(cx + (x1 - cx) * zoom), Math.round(cy + (y1 - cy) * zoom));
    }

    private double zx(double x) { return (x - width / 2.0) / zoom + width / 2.0; }
    private double zy(double y) { return (y - height / 2.0) / zoom + height / 2.0; }

    private float animP() {
        if (model != PhoneModel.FOLD && model != PhoneModel.FLIP && model != PhoneModel.DUO) return 1f;
        float t = Math.min(1f, (System.currentTimeMillis() - animStart) / 420f);
        float e = t * t * (3 - 2 * t);
        return closing ? 1f - e : e;
    }

    @Override
    public void onClose() {
        if (!closing && animP() >= 1f && (model == PhoneModel.FOLD || model == PhoneModel.FLIP || model == PhoneModel.DUO)) {
            closing = true;
            animStart = System.currentTimeMillis();
            return;
        }
        if (closing && System.currentTimeMillis() - animStart < 430) return;
        super.onClose();
    }

    /** Una pantalla (el telefono normal, o una de las dos mitades del Duo). */
    private void screen(GuiGraphics g, int mx, int my, boolean leftPane) {
        boolean duo = model == PhoneModel.DUO;
        if (locked || page == Page.HOME) {
            drawWallpaper(g);
        } else {
            rrect(g, px, py, px + W, py + H, 13, 0xFF12141a);
        }
        drawStatus(g, !duo || leftPane, !duo || !leftPane);
        if (locked) {
            if (duo && !leftPane) drawLockPanel(g); else drawLock(g, mx, my);
            return;
        }
        if (st().isEmpty()) {
            text(g, "Conectando...", px + W / 2 - 30, py + H / 2, 0xFFAAAAAA);
            return;
        }
        clipTop = py + 14;
        clipBottom = py + H;
        if (duo && !leftPane && page == Page.HOME) {
            drawPanel(g, mx, my);
        } else {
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
                case ADMIN2 -> drawAdmin2(g, mx, my);
                case SETTINGS -> drawSettings(g, mx, my);
                case LOCKSET -> drawLockSet(g, mx, my);
                case SEARCH -> drawSearch(g, mx, my);
                case PHONES -> drawPhones(g, mx, my);
                case CALC -> drawCalc(g, mx, my);
                case CAMERA -> drawCamera(g, mx, my);
                case GALLERY -> drawGallery(g, mx, my);
                case WEATHER -> drawWeather(g);
                case STOPWATCH -> drawStopwatch(g, mx, my);
                case SNAKE -> drawSnake(g, mx, my);
                case CALLS -> drawCalls(g, mx, my);
                case CALL -> drawCall(g, mx, my);
                case SOCIAL -> drawSocial(g, mx, my);
                case SOCIAL_POST -> drawSocialPost(g, mx, my);
            }
        }
        // barra de inicio (como en los telefonos): toca para volver al inicio
        rrect(g, px + W / 2 - 24, py + H - 8, px + W / 2 + 24, py + H - 5, 1, 0xCCFFFFFF);
        if (page != Page.HOME && !leftPane) btns.add(new Btn(px + W / 2 - 34, py + H - 16, 68, 15, "", 0, () -> { peer = ""; go(Page.HOME); }));
        if (!leftPane && toastTicks > 0 && !toast.isEmpty()) {
            int ty = py + H - 40;
            g.fill(px + 4, ty - 2, px + W - 4, ty + 20, toastOk ? 0xEE1f5a36 : 0xEE6a2222);
            wrap(g, toast, px + 8, ty + 1, W - 16, 0xFFFFFFFF, 2);
        }
    }

    /** Pantalla derecha del Duo cuando no hay ninguna app abierta. */
    private void drawPanel(GuiGraphics g, int mx, int my) {
        text(g, "PANEL", px + 12, py + 20, 0xFFB8C0E0);
        Wx w = wx();
        rrect(g, px + 8, py + 32, px + W - 8, py + 78, 12, 0xAA2c6190);
        text(g, fit(w.biome, W - 80), px + 16, py + 37, 0xFFFFFFFF);
        g.pose().pushPose();
        g.pose().translate(px + 16, py + 47, 0);
        g.pose().scale(2.2f, 2.2f, 1f);
        text(g, w.temp + "°", 0, 0, 0xFFFFFFFF);
        g.pose().popPose();
        text(g, w.cond, px + 16, py + 67, 0xFFE6EEF8);
        drawWxIcon(g, w, px + W - 28, py + 50, 7);
        rrect(g, px + 8, py + 86, px + W - 8, py + 114, 8, 0x66101a33);
        text(g, "Saldo: " + Money.pesos(st().getLong("bal")), px + 16, py + 91, 0xFFFFFFFF);
        text(g, "Efectivo: " + Money.pesos(st().getLong("cash")), px + 16, py + 102, 0xFF9be0b5);
        text(g, "ATAJOS", px + 12, py + 122, 0xFFB8C0E0);
        Page[] quick = {Page.MSGS, Page.CALLS, Page.CAMERA, Page.GPS, Page.SOS, Page.NOTES};
        int tw = (W - 16 - 8) / 3;
        for (int i = 0; i < quick.length; i++) {
            Page pg = quick[i];
            App ap = null;
            for (App a2 : APPS) if (a2.page == pg) ap = a2;
            if (ap == null) continue;
            final App app = ap;
            int tx = px + 8 + (i % 3) * (tw + 4), ty = py + 134 + (i / 3) * 26;
            btn(g, tx, ty, tw, 22, app.name, app.color, () -> openApp(app), mx, my);
        }
        ListTag notes = list("notes");
        text(g, "ÚLTIMA NOTA", px + 12, py + 185, 0xFFB8C0E0);
        if (!notes.isEmpty()) {
            rrect(g, px + 8, py + 195, px + W - 8, py + 207, 6, 0x44101a33);
            text(g, fit(notes.getCompound(0).getString("a"), W - 28), px + 14, py + 198, 0xFFFFFFFF);
        } else text(g, "Sin notas", px + 14, py + 198, 0xFF8791aa);
    }

    private void drawLockPanel(GuiGraphics g) {
        text(g, "NOTIFICACIONES", px + 14, py + 24, 0xFFD6DEF0);
        rrect(g, px + 8, py + 38, px + W - 8, py + 84, 10, 0x66101a33);
        text(g, "Ya estás al día", px + 16, py + 46, 0xFFFFFFFF);
        wrap(g, "Tus notificaciones aparecerán aquí.", px + 16, py + 58, W - 28, 0xFFB8C0D8, 2);
    }

    private void title(GuiGraphics g, String s) {
        Page back = page == Page.GALLERY && pickFor != 0 ? (pickFor == 1 ? Page.SOCIAL_POST : Page.CHAT) : page == Page.CHAT ? Page.MSGS : page == Page.NEWS_POST ? Page.NEWS : page == Page.LOCKSET ? Page.SETTINGS : Page.HOME;
        text(g, "<", px + 9, py + 22, 0xFF6fa8ff);
        btns.add(new Btn(px + 4, py + 16, 16, 15, "", 0, () -> { if (back == Page.HOME) peer = ""; boolean pk = page == Page.GALLERY && pickFor != 0; pickFor = 0; go(back); if (pk) restoreDraft(); }));
        text(g, fit(s, W - 34), px + 22, py + 22, 0xFFFFFFFF);
        g.fill(px + 10, py + 32, px + W - 10, py + 33, 0x33FFFFFF);
    }

    private static final Set<Page> DOCK = Set.of(Page.MSGS, Page.BANK, Page.CONTACTS, Page.SOS);

    private int inset(int y, int y1, int y2, int r) {
        if (y < y1 || y >= y2) return -1;
        int i = y - y1;
        if (y >= y2 - r) i = y2 - 1 - y;
        if (i >= r) return 0;
        double dy = r - i - 0.5;
        return r - (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
    }

    /** Anillo entre dos rectangulos redondeados. */
    private void band(GuiGraphics g, int x1, int y1, int x2, int y2, int r, int ix1, int iy1, int ix2, int iy2, int ir, int color) {
        for (int y = y1; y < y2; y++) {
            int o = inset(y, y1, y2, r);
            int in = inset(y, iy1, iy2, ir);
            if (in < 0) g.fill(x1 + o, y, x2 - o, y + 1, color);
            else { g.fill(x1 + o, y, ix1 + in, y + 1, color); g.fill(ix2 - in, y, x2 - o, y + 1, color); }
        }
    }

    private boolean transparentWall() {
        return (locked || page == Page.HOME) && Math.floorMod(PhonePrefs.wall, WALLS.length) == WALLS.length - 1;
    }

    @Override
    public void renderBackground(GuiGraphics g) {
        if (!transparentWall()) super.renderBackground(g);
    }

    private void drawWallpaper(GuiGraphics g) {
        Wall w = WALLS[Math.floorMod(PhonePrefs.wall, WALLS.length)];
        if (w.name.equals("Mundo")) {
            // pantalla casi transparente: se ve el mundo detras, con un leve velo para leer el texto
            rrect(g, px, py, px + W, py + H, 13, 0x40000000);
            return;
        }
        g.fillGradient(px, py + 12, px + W, py + H - 12, argb(w.c1), argb(w.c2));
        rrect(g, px, py, px + W, py + 14, 13, argb(w.c1));
        rrect(g, px, py + H - 14, px + W, py + H, 13, argb(w.c2));
        g.fillGradient(px, py + 12, px + W, py + 16, argb(w.c1), argb(w.c1));
        if (w.name.equals("Voranix")) {
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            g.setColor(1f, 1f, 1f, 0.16f);
            g.blit(LOGO, px + W / 2 - 34, py + H / 2 - 34, 68, 68, 0f, 0f, 128, 128, 128, 128);
            g.setColor(1f, 1f, 1f, 1f);
        }
    }

    private String secretType() {
        return st().getString("lockType");
    }

    private void unlock() {
        locked = false;
        lockStage = 0;
        secret = "";
    }

    private void lockNow() {
        if (!secretType().isEmpty()) ClientPhone.send("relock", new CompoundTag());
        locked = true;
        lockStage = 0;
        secret = "";
        pat.clear();
        page = Page.HOME;
        rebuild();
    }

    /** Pasa de la pantalla de bloqueo a pedir el codigo (o abre directo si no hay codigo). */
    private void wake() {
        if (secretType().isEmpty()) { lockStage = 2; setType = "pin"; setStage = 0; firstEntry = ""; secret = ""; pat.clear(); return; }
        lockStage = 1;
        secret = "";
        pat.clear();
    }

    private void sendUnlock(String code) {
        CompoundTag t = new CompoundTag();
        t.putString("code", code);
        unlockWait = true;
        ClientPhone.send("unlock", t);
    }

    private void toastNow(String msg, boolean ok) {
        toast = msg;
        toastOk = ok;
        toastTicks = 50;
    }

    // ----- teclado y patron (sirven para desbloquear y para crear el codigo) -----

    private boolean padActive() {
        if (locked) return (lockStage == 1 && secretType().equals("pattern")) || (lockStage == 2 && setType.equals("pattern"));
        return page == Page.LOCKSET && setType.equals("pattern");
    }

    private int patCx(int c) { return px + W / 2 + (c - 1) * 34; }
    private int patCy(int r) { return py + H - 62 - (2 - r) * 34; }
    private int padStep() { return Math.max(28, Math.min(31, (H - 124) / 3)); }
    private int padCy(int r) { return py + H - 26 - 3 * padStep() + r * padStep(); }
    private boolean setupMode() { return locked ? lockStage == 2 : page == Page.LOCKSET; }

    private int patNodeAt(double mx, double my) {
        for (int i = 0; i < 9; i++) {
            double dx = mx - patCx(i % 3), dy = my - patCy(i / 3);
            if (dx * dx + dy * dy <= 15 * 15) return i;
        }
        return -1;
    }

    private void patAdd(int node) {
        if (pat.contains(node)) return;
        if (!pat.isEmpty()) {
            int a = pat.get(pat.size() - 1), ar = a / 3, ac = a % 3, br = node / 3, bc = node % 3;
            if ((ar + br) % 2 == 0 && (ac + bc) % 2 == 0) {
                int mid = ((ar + br) / 2) * 3 + (ac + bc) / 2;
                if (!pat.contains(mid)) pat.add(mid);
            }
        }
        pat.add(node);
    }

    private String patCode() {
        StringBuilder sb = new StringBuilder();
        for (int n : pat) { if (sb.length() > 0) sb.append('-'); sb.append(n); }
        return sb.toString();
    }

    private void patSubmit() {
        String code = patCode();
        boolean few = pat.size() < 4;
        pat.clear();
        if (few) { toastNow("Une al menos 4 puntos.", false); return; }
        if (locked && lockStage == 1) { sendUnlock(code); return; }
        if (setStage == 0) { firstEntry = code; setStage = 1; toastNow("Dibuja el patrón otra vez para confirmar.", true); }
        else if (code.equals(firstEntry)) saveLock("pattern", code);
        else { setStage = 0; firstEntry = ""; toastNow("No coinciden. Empieza de nuevo.", false); }
    }

    private void saveLock(String type, String code) {
        CompoundTag t = new CompoundTag();
        t.putString("type", type);
        t.putString("code", code);
        ClientPhone.send("lock_set", t);
        setStage = 0; firstEntry = ""; secret = "";
        if (locked) { unlockWait = true; lockStage = 0; } else go(Page.SETTINGS);
    }

    private void padKey(String k) {
        if (k.equals("<")) {
            if (!secret.isEmpty()) secret = secret.substring(0, secret.length() - 1);
            return;
        }
        if (k.equals("x")) {
            if (setupMode()) confirmPin(); else if (locked) { lockStage = 0; secret = ""; } else secret = "";
            return;
        }
        if (secret.length() >= 6) return;
        secret += k;
        if (locked && lockStage == 1 && st().getInt("lockLen") > 0 && secret.length() == st().getInt("lockLen")) {
            String code = secret;
            secret = "";
            sendUnlock(code);
        }
    }

    private void confirmPin() {
        if (secret.length() < 4) { toastNow("El PIN tiene de 4 a 6 dígitos.", false); return; }
        if (setStage == 0) { firstEntry = secret; secret = ""; setStage = 1; }
        else if (secret.equals(firstEntry)) saveLock("pin", secret);
        else { secret = ""; setStage = 0; firstEntry = ""; toastNow("No coinciden. Empieza de nuevo.", false); }
    }

    private void padButton(GuiGraphics g, int cx, int cy, String label, int mx, int my, Runnable run) {
        boolean hov = (mx - cx) * (mx - cx) + (my - cy) * (my - cy) <= 13 * 13;
        rrect(g, cx - 14, cy - 14, cx + 14, cy + 14, 14, hov ? 0xAA8fb2e8 : 0x88b0c4e8);
        rrect(g, cx - 13, cy - 13, cx + 13, cy + 13, 13, hov ? 0xEE35527f : 0xEE27406b);
        g.pose().pushPose();
        float sc = label.length() > 1 ? 1f : 1.4f;
        g.pose().translate(cx - font.width(label) * sc / 2f, cy - 4 * sc, 0);
        g.pose().scale(sc, sc, 1f);
        text(g, label, 0, 0, 0xFFFFFFFF);
        g.pose().popPose();
        btns.add(new Btn(cx - 14, cy - 14, 28, 28, label, 0, run));
    }

    private void line(GuiGraphics g, double x1, double y1, double x2, double y2, int color) {
        int n = (int) Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int i = 0; i <= n; i++) {
            int x = (int) (x1 + (x2 - x1) * i / Math.max(1, n)), y = (int) (y1 + (y2 - y1) * i / Math.max(1, n));
            g.fill(x - 1, y - 1, x + 1, y + 1, color);
        }
    }

    /** Dibuja el teclado de PIN o el patron segun el tipo. */
    private void drawPad(GuiGraphics g, int mx, int my, String type, int dotsCount) {
        if (type.equals("pattern")) {
            for (int i = 0; i + 1 < pat.size(); i++) line(g, patCx(pat.get(i) % 3), patCy(pat.get(i) / 3), patCx(pat.get(i + 1) % 3), patCy(pat.get(i + 1) / 3), 0xFFcfe0ff);
            if (patDown && !pat.isEmpty()) line(g, patCx(pat.get(pat.size() - 1) % 3), patCy(pat.get(pat.size() - 1) / 3), patMx, patMy, 0x88cfe0ff);
            for (int i = 0; i < 9; i++) {
                int x = patCx(i % 3), y = patCy(i / 3);
                boolean on = pat.contains(i);
                rrect(g, x - 8, y - 8, x + 8, y + 8, 8, on ? 0x66cfe0ff : 0x33FFFFFF);
                rrect(g, x - 4, y - 4, x + 4, y + 4, 4, on ? 0xFFFFFFFF : 0xFFcfd8ee);
            }
            return;
        }
        int n = Math.max(dotsCount, 4);
        for (int i = 0; i < n; i++) {
            int x = px + W / 2 - n * 8 + i * 16 + 4;
            rrect(g, x, padCy(0) - 34, x + 8, padCy(0) - 26, 4, i < secret.length() ? 0xFFFFFFFF : 0x66FFFFFF);
        }
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "x", "0", "<"};
        for (int i = 0; i < 12; i++) {
            String k = keys[i];
            padButton(g, px + W / 2 + (i % 3 - 1) * 34, padCy(i / 3), k.equals("x") ? (setupMode() ? "✓" : "×") : k.equals("<") ? "«" : k, mx, my, () -> padKey(k));
        }
    }

    private record Wx(int temp, String cond, boolean day, boolean rain, boolean storm, String biome, int rainPct) {}

    private Wx wx() {
        var mc = Minecraft.getInstance();
        var lv = mc.level;
        var pl = mc.player;
        if (lv == null || pl == null) return new Wx(18, "Despejado", true, false, false, "Minecraft", 0);
        long dt = lv.getDayTime() % 24000;
        var h = lv.getBiome(pl.blockPosition());
        String biome = h.unwrapKey().map(k -> k.location().getPath()).orElse("minecraft").replace('_', ' ');
        biome = biome.substring(0, 1).toUpperCase() + biome.substring(1);
        return new Wx(Math.round(h.value().getBaseTemperature() * 25f) - (lv.isRaining() ? 3 : 0),
                lv.isThundering() ? "Tormenta" : lv.isRaining() ? "Lluvia" : "Despejado", dt < 12500 || dt > 23500,
                lv.isRaining(), lv.isThundering(), biome, Math.round(lv.getRainLevel(1f) * 100));
    }

    private void drawSun(GuiGraphics g, int cx, int cy, int r, int color) {
        rrect(g, cx - r, cy - r, cx + r, cy + r, r, color);
        int a = r + 2, b = r + 5;
        g.fill(cx - 1, cy - b, cx + 1, cy - a, color); g.fill(cx - 1, cy + a, cx + 1, cy + b, color);
        g.fill(cx - b, cy - 1, cx - a, cy + 1, color); g.fill(cx + a, cy - 1, cx + b, cy + 1, color);
        int d = (int) (r * 1.1) + 2;
        g.fill(cx - d - 1, cy - d - 1, cx - d + 1, cy - d + 1, color); g.fill(cx + d - 1, cy - d - 1, cx + d + 1, cy - d + 1, color);
        g.fill(cx - d - 1, cy + d - 1, cx - d + 1, cy + d + 1, color); g.fill(cx + d - 1, cy + d - 1, cx + d + 1, cy + d + 1, color);
    }

    private void drawWxIcon(GuiGraphics g, Wx w, int cx, int cy, int r) {
        if (!w.rain) {
            if (w.day) drawSun(g, cx, cy, r, 0xFFFFD34D);
            else { rrect(g, cx - r, cy - r, cx + r, cy + r, r, 0xFFE8EAF2); rrect(g, cx - r + 4, cy - r - 1, cx + r + 4, cy + r - 1, r, 0xFF2a3350); }
        } else {
            int col = w.storm ? 0xFF8b92a6 : 0xFFcdd3e2;
            rrect(g, cx - r - 2, cy - 2, cx + r + 2, cy + r - 2, r / 2 + 2, col);
            rrect(g, cx - r / 2, cy - r, cx + r, cy + r / 2, r / 2 + 1, col);
            for (int i = 0; i < 3; i++) g.fill(cx - r + 3 + i * 5, cy + r - 1 + (tickCount + i * 3) % 4, cx - r + 4 + i * 5, cy + r + 3 + (tickCount + i * 3) % 4, 0xFF6fa8ff);
        }
    }

    private void drawLock(GuiGraphics g, int mx, int my) {
        if (lockStage == 2) {
            drawLockSet(g, mx, my);
        } else if (lockStage == 1) {
            String type = secretType();
            String t = type.equals("pattern") ? "Dibuja tu patrón" : "Introduce tu PIN";
            float sc = font.width(t) * 1.5f > W - 10 ? 1f : 1.5f;
            int dy = padCy(0) - 34;
            g.pose().pushPose();
            g.pose().translate(px + W / 2f - font.width(t) * sc / 2f, type.equals("pattern") ? py + 30 : dy - 44, 0);
            g.pose().scale(sc, sc, 1f);
            text(g, t, 0, 0, 0xFFFFFFFF);
            g.pose().popPose();
            String sub = fit(type.equals("pattern") ? "Une los puntos" : "Teléfono bloqueado", W - 12);
            text(g, sub, px + (W - font.width(sub)) / 2, type.equals("pattern") ? py + 50 : dy - 24, 0xFFD6DEF0);
            drawPad(g, mx, my, type, st().getInt("lockLen"));
            if (type.equals("pattern")) btn(g, px + W / 2 - 30, py + H - 36, 60, 14, "Cancelar", 0x44506e, () -> { lockStage = 0; pat.clear(); }, mx, my);
        } else {
            rrect(g, px + W / 2 - 5, py + 24, px + W / 2 + 5, py + 33, 3, 0xFFFFFFFF);
            g.fill(px + W / 2 - 3, py + 18, px + W / 2 - 1, py + 25, 0xFFFFFFFF); g.fill(px + W / 2 + 1, py + 18, px + W / 2 + 3, py + 25, 0xFFFFFFFF);
            g.fill(px + W / 2 - 3, py + 17, px + W / 2 + 3, py + 19, 0xFFFFFFFF);
            String t = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            float sc = Math.min(4f, (W - 16f) / font.width(t));
            g.pose().pushPose();
            g.pose().translate(px + W / 2f - font.width(t) * sc / 2f, py + 38, 0);
            g.pose().scale(sc, sc, 1f);
            text(g, t, 0, 0, 0xEEFFFFFF);
            g.pose().popPose();
            String d = fit(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", new Locale("es", "CL"))), W - 8);
            text(g, d, px + (W - font.width(d)) / 2, py + 76, 0xFFEAEFFA);
            Wx w = wx();
            rrect(g, px + 14, py + 90, px + W - 14, py + 118, 9, 0x66101a33);
            drawWxIcon(g, w, px + 30, py + 104, 7);
            String tp = w.temp + "°";
            g.pose().pushPose();
            g.pose().translate(px + 44, py + 95, 0);
            g.pose().scale(1.8f, 1.8f, 1f);
            text(g, tp, 0, 0, 0xFFFFFFFF);
            g.pose().popPose();
            int tend = px + 44 + (int) (font.width(tp) * 1.8f) + 6, avail = px + W - 20 - tend;
            if (avail >= 24) { String c = fit(w.cond, avail); text(g, c, px + W - 20 - font.width(c), py + 106, 0xFFD6DEF0); }
            rrect(g, px + 10, py + 126, px + W - 10, py + 156, 9, 0x66101a33);
            rrect(g, px + 15, py + 134, px + 31, py + 150, 8, 0xFF2e9e5b);
            text(g, "✓", px + 20, py + 138, 0xFFFFFFFF);
            int tw = W - 10 - 6 - 37;
            text(g, fit("Sin notificaciones", tw), px + 37, py + 133, 0xFFFFFFFF);
            text(g, fit("Estás al día", tw), px + 37, py + 144, 0xFFB8C0D8);
            int by = py + H - 40;
            padCircle(g, px + 24, by, "I", mx, my, this::toggleTorch);
            padCircle(g, px + W - 24, by, "o", mx, my, PhoneCamera::enter);
            String h = fit(secretType().isEmpty() ? "Desliza: crea tu PIN" : "Desliza hacia arriba", W - 12);
            int ha = (int) (Math.abs(Math.sin(tickCount / 8.0)) * 3);
            text(g, h, px + (W - font.width(h)) / 2, py + H - 22 - ha, 0xFFEAEFFA);
            rrect(g, px + W / 2 - 24, py + H - 8, px + W / 2 + 24, py + H - 5, 1, 0xDDFFFFFF);
            btns.add(new Btn(px + 10, py + H - 30, W - 20, 26, "", 0, this::wake));
        }
        if (toastTicks > 0 && !toast.isEmpty()) {
            int ty = lockStage >= 1 ? py + 16 : py + H - 62;
            String m = fit(toast, W - 24);
            rrect(g, px + 10, ty - 2, px + W - 10, ty + 10, 5, toastOk ? 0xEE1f5a36 : 0xEE6a2222);
            text(g, m, px + (W - font.width(m)) / 2, ty, 0xFFFFFFFF);
        }
    }

    private void padCircle(GuiGraphics g, int cx, int cy, String glyph, int mx, int my, Runnable run) {
        boolean hov = (mx - cx) * (mx - cx) + (my - cy) * (my - cy) <= 13 * 13;
        rrect(g, cx - 13, cy - 13, cx + 13, cy + 13, 13, hov ? 0x99101a33 : 0x66101a33);
        if (glyph.equals("I")) { g.fill(cx - 2, cy - 6, cx + 2, cy + 6, 0xFFFFFFFF); g.fill(cx - 4, cy - 6, cx + 4, cy - 4, 0xFFFFFFFF); g.fill(cx - 4, cy + 4, cx + 4, cy + 6, 0xFFFFFFFF); }
        else { rrect(g, cx - 7, cy - 4, cx + 7, cy + 6, 2, 0xFFFFFFFF); rrect(g, cx - 3, cy - 2, cx + 3, cy + 4, 3, 0xFF27406b); g.fill(cx - 3, cy - 6, cx + 2, cy - 4, 0xFFFFFFFF); }
        btns.add(new Btn(cx - 13, cy - 13, 26, 26, glyph, 0, run));
    }

    private void toggleTorch() {
        var o = Minecraft.getInstance().options;
        if (oldGamma == null) { oldGamma = o.gamma().get(); o.gamma().set(15.0); toastNow("Linterna encendida", true); }
        else { o.gamma().set(oldGamma); oldGamma = null; toastNow("Linterna apagada", true); }
    }

    @Override
    public void removed() {
        freeShot();
        if (oldGamma != null) { Minecraft.getInstance().options.gamma().set(oldGamma); oldGamma = null; }
        ClientPhone.send("close", new CompoundTag());
        super.removed();
    }

    private void drawLockSet(GuiGraphics g, int mx, int my) {
        if (locked) text(g, fit("Crea tu código de bloqueo", W - 20), px + 10, py + 20, 0xFFFFFFFF); else title(g, "Bloqueo del teléfono");
        int cx = px + 8, cw = W - 16, half = (cw - 3) / 2;
        btn(g, cx, top - 2, half, 14, "PIN", setType.equals("pin") ? 0x2e9e5b : 0x44506e, () -> { setType = "pin"; setStage = 0; secret = ""; pat.clear(); }, mx, my);
        btn(g, cx + half + 3, top - 2, half, 14, "Patrón", setType.equals("pattern") ? 0x2e9e5b : 0x44506e, () -> { setType = "pattern"; setStage = 0; secret = ""; pat.clear(); }, mx, my);
        String msg = setType.equals("pin")
                ? (setStage == 0 ? "Elige un PIN de 4 a 6 dígitos" : "Repite el PIN y pulsa ✓")
                : (setStage == 0 ? "Dibuja un patrón (mín. 4 puntos)" : "Dibuja el patrón otra vez");
        if (setType.equals("pin") && setStage == 0) msg = "PIN de 4 a 6 dígitos, luego ✓";
        String f = fit(msg, cw);
        text(g, f, px + (W - font.width(f)) / 2, top + 16, 0xFFD6DEF0);
        drawPad(g, mx, my, setType, secret.length());
    }

    private void changePage(int dir) {
        int np = homePage + dir;
        if (np < 0 || np >= homePages) return;
        homePage = np;
        slide = dir * W;
    }

    private void openApp(App a) {
        if (a.page == Page.MSGS || a.page == Page.CHAT) peer = "";
        if (a.page == Page.CAMERA) { PhoneCamera.enter(); return; }
        if (a.page == Page.GALLERY) loadShots();
        go(a.page);
        if (a.page == Page.MSGS) sendSync();
    }

    private void drawHome(GuiGraphics g, int mx, int my) {
        int style0 = Math.floorMod(PhonePrefs.menu, 3);
        boolean flip = model == PhoneModel.FLIP;
        if (style0 == 0) {
            Wx w = wx();
            rrect(g, px + 8, py + 18, px + W - 8, py + 70, 12, 0xAA2c6190);
            text(g, fit(w.biome, W - 90), px + 16, py + 23, 0xFFFFFFFF);
            g.pose().pushPose();
            g.pose().translate(px + 16, py + 33, 0);
            g.pose().scale(2.6f, 2.6f, 1f);
            text(g, w.temp + "°", 0, 0, 0xFFFFFFFF);
            g.pose().popPose();
            text(g, w.cond, px + 16, py + 58, 0xFFE6EEF8);
            drawWxIcon(g, w, px + W - 30, py + 34, 8);
            text(g, "Lluvia", px + W - 16 - font.width("Lluvia"), py + 48, 0xFFcfe0f2);
            String pc = w.rainPct + "%";
            text(g, pc, px + W - 16 - font.width(pc), py + 58, 0xFFFFFFFF);
            rrect(g, px + W / 2 - 34, py + 76, px + W / 2 + 34, py + 92, 8, 0x66101a33);
            rrect(g, px + W / 2 - 26, py + 80, px + W / 2 - 20, py + 86, 3, 0xFFFFFFFF);
            rrect(g, px + W / 2 - 25, py + 81, px + W / 2 - 21, py + 85, 2, 0xFF27406b);
            g.fill(px + W / 2 - 21, py + 86, px + W / 2 - 19, py + 88, 0xFFFFFFFF);
            text(g, "Buscar", px + W / 2 - 14, py + 80, 0xFFFFFFFF);
            btns.add(new Btn(px + W / 2 - 34, py + 76, 68, 16, "Buscar", 0, () -> go(Page.SEARCH)));
        } else {
            // reloj grande y nombre, como el widget de una pantalla de inicio
            g.pose().pushPose();
            float cs = model == PhoneModel.FLIP ? 4f : 2.2f;
            g.pose().translate(model == PhoneModel.FLIP ? px + W / 2f - font.width("00:00") * cs / 2f : px + 12, model == PhoneModel.FLIP ? py + 30 : py + 20, 0);
            g.pose().scale(cs, cs, 1f);
            text(g, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), 0, 0, 0xFFFFFFFF);
            g.pose().popPose();
            String hello = "Hola, " + st().getString("name");
            text(g, fit(hello, W - 24), model == PhoneModel.FLIP ? px + (W - font.width(fit(hello, W - 24))) / 2 : px + 12, model == PhoneModel.FLIP ? py + 72 : py + 40, 0xFFB8C0E0);
        }
        List<App> apps = visibleApps();
        int style = style0;
        if (style == 2) {
            homePages = 1;
            int from = flip ? py + H / 2 + 6 : py + 54, to = py + H - 16;
            drawRows(g, apps.size(), 31, from, to, mx, my, (i, y) -> {
                App a = apps.get(i);
                rrect(g, px + 6, y, px + W - 6, y + 29, 8, 0x30FFFFFF);
                btns.add(new Btn(px + 6, y, W - 12, 29, a.name, a.color, () -> openApp(a)));
                drawAppIcon(g, a, px + 8, y + 1, 28, false, mx, my);
                text(g, fit(a.name, W - 60), px + 42, y + 10, 0xFFFFFFFF);
            });
            return;
        }
        List<App> grid = new ArrayList<>(), dock = new ArrayList<>();
        for (App a : apps) (style == 0 && !flip && DOCK.contains(a.page) ? dock : grid).add(a);
        int cols = model == PhoneModel.FLIP || model == PhoneModel.MINI ? 3 : model == PhoneModel.FOLD ? 6 : 4;
        int cell = Math.min(36, (W - 8) / cols);
        boolean dockOn = style == 0 && !flip;
        int y0 = flip ? py + H / 2 + 6 : style == 0 ? py + 98 : py + 56;
        int availBottom = py + H - (dockOn ? 58 : 24);
        int rows = Math.max(1, (availBottom - y0) / 44);
        int per = cols * rows;
        homePages = Math.max(1, (grid.size() + per - 1) / per);
        homePage = Math.max(0, Math.min(homePage, homePages - 1));
        slide *= 0.72f;
        if (Math.abs(slide) < 0.6f) slide = 0;
        int x0 = px + (W - cols * cell) / 2, off = (int) slide;
        scis(g, px, y0 - 4, px + W, py + H - (dockOn ? 58 : 22));
        for (int pg = 0; pg < homePages; pg++) {
            int dx = (pg - homePage) * W + off;
            if (Math.abs(dx) >= W) continue;
            for (int i = pg * per; i < Math.min(grid.size(), (pg + 1) * per); i++) {
                int k = i - pg * per;
                drawAppIcon(g, grid.get(i), x0 + dx + (k % cols) * cell, y0 + (k / cols) * 44, cell, true, mx, my);
            }
        }
        g.disableScissor();
        if (homePages > 1) {
            int dy = dockOn ? py + H - 64 : py + H - 18;
            int dxs = px + W / 2 - homePages * 6;
            for (int i = 0; i < homePages; i++) {
                int x = dxs + i * 12;
                rrect(g, x, dy, x + 6, dy + 6, 3, i == homePage ? 0xFFFFFFFF : 0x66FFFFFF);
                int target = i;
                btns.add(new Btn(x - 2, dy - 3, 10, 12, "", 0, () -> { int d = target - homePage; homePage = target; slide = d * W; }));
            }
        }
        if (dockOn) {
            // dock translucido con las apps principales
            rrect(g, px + 6, py + H - 54, px + W - 6, py + H - 16, 10, 0x55FFFFFF);
            int dx0 = px + (W - dock.size() * cell) / 2;
            for (int i = 0; i < dock.size(); i++) {
                drawAppIcon(g, dock.get(i), dx0 + i * cell, py + H - 49, cell, false, mx, my);
            }
        }
    }

    private void drawAppIcon(GuiGraphics g, App a, int x, int y, int cell, boolean label, int mx, int my) {
        int ix = x + (cell - 28) / 2;
        boolean hover = mx >= ix && mx < ix + 28 && my >= y && my < y + 28;
        int col = argb(hover ? lighten(a.color) : a.color);
        rrect(g, ix, y, ix + 28, y + 28, 7, col);
        g.fillGradient(ix + 2, y + 1, ix + 26, y + 12, 0x30FFFFFF, 0x00FFFFFF);
        glyph(g, a.page, ix, y, a.color);
        if (label) {
            String lbl = font.plainSubstrByWidth(a.name, (int) (cell / 0.72f));
            g.pose().pushPose();
            g.pose().translate(x + cell / 2f - font.width(lbl) * 0.36f, y + 31, 0);
            g.pose().scale(0.72f, 0.72f, 1f);
            text(g, lbl, 0, 0, 0xFFE6E9F5);
            g.pose().popPose();
        }
        btns.add(new Btn(ix, y, 28, label ? 38 : 28, a.name, a.color, () -> openApp(a)));
    }

    private void glyph(GuiGraphics g, Page p, int x, int y, int bg) {
        int w = 0xFFFFFFFF;
        switch (p) {
            case BANK -> { rrect(g, x + 6, y + 6, x + 22, y + 22, 8, 0xFFFFE27A); text(g, "$", x + 12, y + 10, 0xFF8a6a00); }
            case MSGS -> {
                rrect(g, x + 5, y + 6, x + 23, y + 19, 5, w);
                g.fill(x + 8, y + 19, x + 13, y + 20, w); g.fill(x + 8, y + 20, x + 11, y + 22, w);
                for (int i = 0; i < 3; i++) g.fill(x + 9 + i * 4, y + 11, x + 11 + i * 4, y + 13, argb(bg));
            }
            case CONTACTS -> { rrect(g, x + 10, y + 5, x + 18, y + 13, 4, w); rrect(g, x + 6, y + 14, x + 22, y + 24, 5, w); }
            case MARKET -> {
                rrect(g, x + 6, y + 11, x + 22, y + 23, 3, w);
                g.fill(x + 10, y + 6, x + 11, y + 12, w); g.fill(x + 17, y + 6, x + 18, y + 12, w); g.fill(x + 10, y + 6, x + 18, y + 7, w);
            }
            case NEWS -> { g.fill(x, y, x + 28, y + 28, 0xFF000000); g.blit(LOGO, x, y, 28, 28, 0f, 0f, 128, 128, 128, 128); }
            case CALLS, CALL -> { rrect(g, x + 7, y + 6, x + 12, y + 22, 2, w); g.fill(x + 10, y + 6, x + 21, y + 11, w); g.fill(x + 10, y + 17, x + 21, y + 22, w); }
            case SOCIAL, SOCIAL_POST -> { rrect(g, x + 5, y + 7, x + 15, y + 17, 5, w); rrect(g, x + 13, y + 7, x + 23, y + 17, 5, w); rrect(g, x + 7, y + 12, x + 21, y + 24, 5, w); }
            case SOS -> { g.fill(x + 12, y + 5, x + 16, y + 23, w); g.fill(x + 5, y + 12, x + 23, y + 16, w); }
            case NOTES -> {
                rrect(g, x + 7, y + 5, x + 21, y + 23, 3, w);
                g.fill(x + 7, y + 5, x + 21, y + 9, 0xFFFFD34D);
                for (int i = 0; i < 3; i++) g.fill(x + 10, y + 12 + i * 3, x + 18 - (i == 2 ? 3 : 0), y + 13 + i * 3, 0xFF9aa0b0);
            }
            case EVENTS -> {
                rrect(g, x + 5, y + 6, x + 23, y + 23, 3, w);
                g.fill(x + 5, y + 6, x + 23, y + 11, 0xFFE0405A);
                String d = String.valueOf(java.time.LocalDate.now().getDayOfMonth());
                text(g, d, x + 14 - font.width(d) / 2, y + 14, 0xFF222222);
            }
            case GPS -> {
                rrect(g, x + 8, y + 5, x + 20, y + 17, 6, w);
                rrect(g, x + 12, y + 9, x + 16, y + 13, 2, argb(bg));
                g.fill(x + 11, y + 16, x + 17, y + 18, w); g.fill(x + 12, y + 18, x + 16, y + 20, w); g.fill(x + 13, y + 20, x + 15, y + 23, w);
            }
            case CLOCK -> {
                rrect(g, x + 5, y + 5, x + 23, y + 23, 9, w);
                g.fill(x + 13, y + 8, x + 15, y + 15, 0xFF333333); g.fill(x + 13, y + 14, x + 19, y + 16, 0xFF333333);
            }
            case CASES -> {
                rrect(g, x + 6, y + 6, x + 16, y + 16, 3, 0xFFFF8fb8); rrect(g, x + 12, y + 12, x + 22, y + 22, 3, 0xFF7fb0ff);
            }
            case SHOP -> {
                g.fill(x + 5, y + 7, x + 23, y + 12, w); rrect(g, x + 7, y + 12, x + 21, y + 23, 2, w);
                g.fill(x + 12, y + 16, x + 16, y + 23, argb(bg));
            }
            case UPGRADE -> {
                g.fill(x + 13, y + 5, x + 15, y + 6, w); g.fill(x + 11, y + 6, x + 17, y + 7, w); g.fill(x + 9, y + 7, x + 19, y + 8, w);
                g.fill(x + 7, y + 8, x + 21, y + 9, w); g.fill(x + 12, y + 9, x + 16, y + 23, w);
            }
            case ADMIN, ADMIN2 -> {
                rrect(g, x + 7, y + 5, x + 21, y + 19, 3, w); g.fill(x + 9, y + 19, x + 19, y + 21, w); g.fill(x + 12, y + 21, x + 16, y + 23, w);
                g.fill(x + 13, y + 9, x + 15, y + 15, argb(bg));
            }
            case PHONES -> {
                rrect(g, x + 8, y + 4, x + 20, y + 24, 3, w); rrect(g, x + 10, y + 7, x + 18, y + 20, 1, 0xFF2b3350);
                rrect(g, x + 12, y + 5, x + 16, y + 6, 0, 0xFF2b3350);
            }
            case SETTINGS -> {
                rrect(g, x + 6, y + 6, x + 22, y + 22, 8, w); rrect(g, x + 11, y + 11, x + 17, y + 17, 3, argb(bg));
                g.fill(x + 12, y + 4, x + 16, y + 6, w); g.fill(x + 12, y + 22, x + 16, y + 24, w);
                g.fill(x + 4, y + 12, x + 6, y + 16, w); g.fill(x + 22, y + 12, x + 24, y + 16, w);
            }
            case CALC -> {
                rrect(g, x + 7, y + 5, x + 21, y + 23, 3, w); g.fill(x + 9, y + 7, x + 19, y + 11, 0xFF3a4a66);
                for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) g.fill(x + 9 + c * 4, y + 13 + r * 3, x + 11 + c * 4, y + 15 + r * 3, 0xFF8a93a8);
            }
            case CAMERA -> {
                rrect(g, x + 5, y + 9, x + 23, y + 22, 3, w); g.fill(x + 10, y + 7, x + 16, y + 9, w);
                rrect(g, x + 10, y + 11, x + 18, y + 19, 4, 0xFF2b3350); rrect(g, x + 12, y + 13, x + 16, y + 17, 2, 0xFF6fa8ff);
            }
            case GALLERY -> {
                rrect(g, x + 5, y + 6, x + 23, y + 22, 3, w); rrect(g, x + 16, y + 9, x + 20, y + 13, 2, 0xFFFFD34D);
                g.fill(x + 7, y + 18, x + 13, y + 20, 0xFF3fa66a); g.fill(x + 9, y + 16, x + 12, y + 18, 0xFF3fa66a);
                g.fill(x + 13, y + 19, x + 21, y + 21, 0xFF2e8a55); g.fill(x + 16, y + 17, x + 19, y + 19, 0xFF2e8a55);
            }
            case WEATHER -> {
                rrect(g, x + 6, y + 5, x + 16, y + 15, 5, 0xFFFFD34D);
                rrect(g, x + 9, y + 12, x + 24, y + 21, 4, w); rrect(g, x + 6, y + 15, x + 16, y + 22, 3, w);
            }
            case STOPWATCH -> {
                rrect(g, x + 6, y + 8, x + 22, y + 24, 8, w); g.fill(x + 12, y + 4, x + 16, y + 7, w);
                g.fill(x + 13, y + 11, x + 15, y + 17, 0xFF333333); g.fill(x + 13, y + 16, x + 18, y + 18, 0xFF333333);
            }
            case SNAKE -> {
                g.fill(x + 5, y + 17, x + 17, y + 21, w); g.fill(x + 13, y + 9, x + 17, y + 21, w);
                g.fill(x + 13, y + 9, x + 23, y + 13, w); g.fill(x + 20, y + 10, x + 22, y + 12, 0xFF222222);
            }
            default -> { }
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
        btn(g, cx, top + 38, cw, 14, "Depositar mi efectivo", 0x2e9e5b, () -> act("deposit", new CompoundTag()), mx, my);
        long[] amts = {1000, 5000, 10000};
        int bw3 = (cw - 8) / 3;
        for (int i = 0; i < 3; i++) {
            long v = amts[i];
            btn(g, cx + i * (bw3 + 4), top + 56, bw3, 14, "-" + (v / 1000) + "k", 0x3a4152, () -> {
                CompoundTag a = new CompoundTag(); a.putLong("amount", v); act("withdraw", a);
            }, mx, my);
        }
        text(g, "Transferir a un jugador", cx, top + 79, 0xFFFFFFFF);
        ListTag on = st().getList("online", Tag.TAG_STRING);
        for (int i = 0; i < Math.min(3, on.size()); i++) {
            String n = on.getString(i);
            btn(g, cx + i * (bw3 + 4), top + 128, bw3, 14, fit(n, bw3 - 4), 0x3a4152, () -> boxes.get("name").setValue(n), mx, my);
        }
        btn(g, cx, top + 146, cw, 16, "Transferir", 0x2b7de0, () -> {
            CompoundTag a = new CompoundTag();
            a.putString("name", val("name"));
            try { a.putLong("amount", Long.parseLong(val("amount"))); } catch (NumberFormatException e) { a.putLong("amount", 0); }
            act("transfer", a);
        }, mx, my);
    }

    private void drawMsgs(GuiGraphics g, int mx, int my) {
        title(g, "WhatsApp");
        btn(g, px + W - 50, py + 20, 42, 11, "Nuevo", 0x2b7de0, () -> go(Page.CONTACTS), mx, my);
        ListTag th = list("threads");
        int rowTop = top;
        if (attachChat) { text(g, fit("Elige a quién enviar la foto", W - 16), px + 8, top, 0xFFFFD34D); rowTop = top + 12; }
        if (th.isEmpty()) {
            wrap(g, "Aún no tienes conversaciones. Toca Nuevo y elige un contacto.", px + 8, top + 4, W - 16, 0xFF9aa3b5, 4);
            return;
        }
        drawRows(g, th.size(), 24, rowTop, bottom, mx, my, (i, y) -> {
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
        if (attachChat && attach != null) { sendImg(attach, ""); attach = null; attachChat = false; PhotoCache.setPreview(null); note("Enviando foto..."); }
    }

    private void drawChat(GuiGraphics g, int mx, int my) {
        CompoundTag th = st().getCompound("thread");
        title(g, fit(th.getString("name").isEmpty() ? "Chat" : th.getString("name"), W - 20));
        ListTag ms = th.getList("msgs", Tag.TAG_COMPOUND);
        int y = py + H - 52;
        int minY = top;
        scis(g, px, top, px + W, py + H - 50);
        for (int i = ms.size() - 1; i >= 0 && y > minY - 40; i--) {
            CompoundTag m = ms.getCompound(i);
            boolean me = m.getBoolean("me");
            String raw = m.getString("x"), imgId = "", cap = raw;
            if (raw.startsWith("[img:") && raw.indexOf(']') > 5) { imgId = raw.substring(5, raw.indexOf(']')); cap = raw.substring(raw.indexOf(']') + 1); }
            List<FormattedCharSequence> lines = cap.isEmpty() ? new ArrayList<>() : font.split(Component.literal(cap), 98);
            int[] ib = imgId.isEmpty() ? new int[]{0, 0} : imgBox(imgId, 90, 70);
            int h = (imgId.isEmpty() ? 0 : ib[1] + 3) + lines.size() * 10 + 4;
            y -= h + 3;
            int bw = ib[0];
            for (FormattedCharSequence l : lines) bw = Math.max(bw, font.width(l));
            int bx = me ? px + W - 8 - bw - 8 : px + 8;
            g.fill(bx, y, bx + bw + 8, y + h, me ? 0xFF2b7de0 : 0xFF2d3240);
            int ly = y + 2;
            if (!imgId.isEmpty()) { PhotoCache.draw(g, imgId, bx + 4, ly, ib[0], ib[1]); ly += ib[1] + 3; }
            for (FormattedCharSequence l : lines) { g.drawString(font, l, bx + 4, ly, 0xFFFFFFFF, false); ly += 10; }
        }
        g.disableScissor();
        btn(g, px + W - 8 - 32, py + H - 44, 32, 14, "Enviar", 0x2b7de0, this::sendChat, mx, my);
        btn(g, px + 8, py + H - 27, 40, 12, "Foto", 0x2e9e5b, () -> { draft = val("text"); pickFor = 2; loadShots(); go(Page.GALLERY); }, mx, my);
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
        btn(g, cx, top - 2 + 0, (cw - 4) / 2, 13, "Comprar", sellTab ? 0x3a4152 : 0x2b7de0, () -> { sellTab = false; go(Page.MARKET); }, mx, my);
        btn(g, cx + (cw - 4) / 2 + 4, top - 2, (cw - 4) / 2, 13, "Vender", sellTab ? 0x2b7de0 : 0x3a4152, () -> { sellTab = true; go(Page.MARKET); }, mx, my);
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
        scis(g, px, top, px + W, bottom);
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

    // ---------- llamadas y red social ----------
    private static String ago(long t) {
        long s = Math.max(0, (System.currentTimeMillis() - t) / 1000);
        if (s < 60) return "ahora";
        if (s < 3600) return (s / 60) + " min";
        if (s < 86400) return (s / 3600) + " h";
        return (s / 86400) + " d";
    }

    private net.minecraft.resources.ResourceLocation skinOf(String uuid) {
        java.util.UUID id;
        try { id = java.util.UUID.fromString(uuid); } catch (IllegalArgumentException e) { id = java.util.UUID.randomUUID(); }
        var con = Minecraft.getInstance().getConnection();
        var info = con == null ? null : con.getPlayerInfo(id);
        return info != null ? info.getSkinLocation() : net.minecraft.client.resources.DefaultPlayerSkin.getDefaultSkin(id);
    }

    private void drawCalls(GuiGraphics g, int mx, int my) {
        title(g, "Llamadas");
        int cx = px + 8, cw = W - 16;
        btn(g, cx, top - 2, cw / 2 - 2, 13, "Contactos", callRecents ? 0x3a4152 : 0x2fb55a, () -> callRecents = false, mx, my);
        btn(g, cx + cw / 2 + 2, top - 2, cw / 2 - 2, 13, "Recientes", callRecents ? 0x2fb55a : 0x3a4152, () -> callRecents = true, mx, my);
        if (callRecents) {
            ListTag ls = list("calls");
            if (ls.isEmpty()) { text(g, "Sin llamadas todavía.", cx, top + 22, 0xFF9aa3b5); return; }
            drawRows(g, ls.size(), 20, top + 16, bottom, mx, my, (i, y) -> {
                CompoundTag c = ls.getCompound(i);
                boolean missed = c.getString("b").startsWith("perdida");
                text(g, fit(c.getString("a"), cw - 30), cx, y + 2, missed ? 0xFFFF6b6b : 0xFFFFFFFF);
                text(g, fit(c.getString("b"), cw - 30), cx, y + 11, 0xFF9aa3b5);
                text(g, ago(c.getLong("t")), cx + cw - font.width(ago(c.getLong("t"))), y + 2, 0xFF7f8799);
            });
            return;
        }
        ListTag cs = list("contacts");
        if (cs.isEmpty()) { wrap(g, "Agrega contactos en la app Contactos para poder llamarlos.", cx, top + 22, cw, 0xFF9aa3b5, 4); return; }
        drawRows(g, cs.size(), 20, top + 16, bottom, mx, my, (i, y) -> {
            CompoundTag c = cs.getCompound(i);
            boolean on = c.getBoolean("on");
            g.fill(cx, y + 6, cx + 6, y + 12, on ? 0xFF3fdc6e : 0xFF666b78);
            text(g, fit(c.getString("name"), cw - 66), cx + 10, y + 5, 0xFFFFFFFF);
            String id = c.getString("id");
            btn(g, cx + cw - 54, y + 2, 26, 14, "Tel", on ? 0x2fb55a : 0x444a56, () -> startCall(id, false), mx, my);
            btn(g, cx + cw - 26, y + 2, 26, 14, "Vid", on ? 0x2b7de0 : 0x444a56, () -> startCall(id, true), mx, my);
        });
    }

    private void startCall(String id, boolean video) {
        CompoundTag a = new CompoundTag();
        a.putString("peer", id); a.putBoolean("video", video);
        act("call_start", a);
    }

    private void drawCall(GuiGraphics g, int mx, int my) {
        int cx = px + 8, cw = W - 16;
        if (!st().contains("call")) { text(g, "Llamada terminada.", cx, top + 10, 0xFF9aa3b5); btn(g, cx, top + 26, cw, 16, "Volver", 0x3a4152, () -> go(Page.CALLS), mx, my); return; }
        CompoundTag c = st().getCompound("call");
        String status = c.getString("status");
        boolean video = c.getBoolean("video");
        boolean active = status.equals("active");
        long secs = c.getLong("secs") + Math.max(0, (System.currentTimeMillis() - callRecv) / 1000);
        int fw = Math.min(cw, active && video ? 96 : 54);
        int fh = active && video ? Math.min(110, bottom - top - 70) : fw;
        int fx = px + (W - fw) / 2, fy = top + 2;
        g.fill(fx - 2, fy - 2, fx + fw + 2, fy + fh + 2, active && video ? 0xFFE14646 : 0xFF3a4152);
        g.fill(fx, fy, fx + fw, fy + fh, 0xFF11141b);
        var mc = Minecraft.getInstance();
        net.minecraft.world.entity.player.Player other = null;
        try { other = mc.level == null ? null : mc.level.getPlayerByUUID(java.util.UUID.fromString(c.getString("peer"))); } catch (IllegalArgumentException ignored) { }
        if (active && video && PhotoCache.hasFrame()) {
            PhotoCache.drawFrame(g, fx, fy, fw, fh);
        } else if (active && video && other != null) {
            scis(g, fx, fy, fx + fw, fy + fh);
            net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(g, fx + fw / 2, fy + fh - 6, 34, (float) (fx + fw / 2) - mx, (float) (fy + 10) - my, other);
            g.disableScissor();
        } else {
            int fs = Math.min(fw, fh) - 8;
            net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, skinOf(c.getString("peer")), fx + (fw - fs) / 2, fy + (fh - fs) / 2, fs);
        }
        if (active && video) { g.fill(fx + 3, fy + 3, fx + 7, fy + 7, (tickCount / 10) % 2 == 0 ? 0xFFFF3b3b : 0xFF7a1d1d); }
        int y = fy + fh + 6;
        ctext(g, fit(c.getString("name"), cw), px + W / 2, y, 0xFFFFFFFF);
        String dots = ".".repeat(1 + (tickCount / 10) % 3);
        String sub = switch (status) {
            case "out" -> (video ? "Videollamando" : "Llamando") + dots;
            case "in" -> video ? "Videollamada entrante" : "Llamada entrante";
            default -> String.format("%02d:%02d", secs / 60, secs % 60);
        };
        ctext(g, sub, px + W / 2, y + 11, active ? 0xFF6fe39a : 0xFF9aa3b5);
        int by = Math.min(py + H - 52, y + 24);
        if (status.equals("in")) {
            btn(g, cx, by, cw / 2 - 2, 18, "Contestar", 0x2fb55a, () -> act("call_accept", new CompoundTag()), mx, my);
            btn(g, cx + cw / 2 + 2, by, cw / 2 - 2, 18, "Rechazar", 0xd63a3a, () -> act("call_end", new CompoundTag()), mx, my);
        } else if (status.equals("out")) {
            btn(g, cx, by, cw, 18, "Colgar", 0xd63a3a, () -> act("call_end", new CompoundTag()), mx, my);
        } else {
            btn(g, cx, by, cw / 2 - 2, 14, video ? "Cámara: sí" : "Cámara: no", video ? 0x2b7de0 : 0x44506e, () -> {
                CompoundTag a = new CompoundTag(); a.putBoolean("on", !video); act("call_video", a);
            }, mx, my);
            btn(g, cx + cw / 2 + 2, by, cw / 2 - 2, 14, "Colgar", 0xd63a3a, () -> act("call_end", new CompoundTag()), mx, my);
            ListTag ls = c.getList("lines", 10);
            int ly = by + 18;
            if (video) { text(g, fit("Compartes lo que ves", cw), cx, ly, 0xFF6fe39a); ly += 10; }
            for (int i = Math.max(0, ls.size() - 3); i < ls.size() && ly < py + H - 40; i++) {
                CompoundTag l = ls.getCompound(i);
                text(g, fit((l.getBoolean("me") ? "Tú: " : "Él: ") + l.getString("x"), cw), cx, ly, l.getBoolean("me") ? 0xFF9aa3b5 : 0xFFFFFFFF);
                ly += 10;
            }
            btn(g, cx + cw - 30, py + H - 34, 30, 14, "Enviar", 0x2fb55a, () -> {
                CompoundTag a = new CompoundTag(); a.putString("text", val("line")); act("call_line", a); clear("line");
            }, mx, my);
        }
    }

    private boolean feedFollow;

    // ---- fotos: adjuntar / compartir ----
    private byte[] attach;
    private boolean attachChat;
    private int pickFor;       // 1 = para publicar en Instagram, 2 = para enviar en el chat
    private String draft = "";

    private void note(String m) {
        toast = m;
        toastOk = false;
        toastTicks = 90;
    }

    private byte[] shotBytes() {
        if (shots.isEmpty()) return null;
        try (FileInputStream in = new FileInputStream(shots.get(shotIdx));
             com.mojang.blaze3d.platform.NativeImage im = com.mojang.blaze3d.platform.NativeImage.read(in)) {
            return PhotoCodec.encode(im, 288, 28000);
        } catch (Exception e) {
            return null;
        }
    }

    private void sendImg(byte[] b, String caption) {
        if (b == null || peer.isEmpty()) return;
        CompoundTag a = new CompoundTag();
        a.putByteArray("img", b);
        a.putString("text", caption);
        a.putString("peer", peer);
        ClientPhone.send("send", a);
    }

    private void restoreDraft() {
        if (boxes.get("text") != null) boxes.get("text").setValue(draft);
    }

    private void usePicked() {
        byte[] b = shotBytes();
        if (b == null) { note("No se pudo preparar la foto."); return; }
        int f = pickFor;
        pickFor = 0;
        if (f == 1) {
            attach = b;
            PhotoCache.setPreview(b);
            commentId = 0;
            go(Page.SOCIAL_POST);
            restoreDraft();
        } else {
            sendImg(b, draft);
            draft = "";
            go(Page.CHAT);
            note("Enviando foto...");
        }
    }

    private int[] imgBox(String id, int maxW, int maxH) {
        int h = PhotoCache.heightFor(id, maxW);
        int w = maxW;
        if (h > maxH) { w = maxW * maxH / h; h = maxH; }
        return new int[]{w, h};
    }

    private void drawSocial(GuiGraphics g, int mx, int my) {
        title(g, "Instagram");
        int cx = px + 8, cw = W - 16;
        btn(g, px + W - 38, py + 20, 30, 11, "+", 0xe1306c, () -> { commentId = 0; go(Page.SOCIAL_POST); }, mx, my);
        int tw = (cw - 4) / 2;
        btn(g, cx, top - 2, tw, 12, "Para ti", feedFollow ? 0x3a4152 : 0xe1306c, () -> { feedFollow = false; scroll = 0; }, mx, my);
        btn(g, cx + tw + 4, top - 2, tw, 12, "Siguiendo", feedFollow ? 0xe1306c : 0x3a4152, () -> { feedFollow = true; scroll = 0; }, mx, my);
        ListTag all = list("posts");
        List<CompoundTag> ps = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            CompoundTag c = all.getCompound(i);
            if (!feedFollow || c.getBoolean("following") || c.getBoolean("mine")) ps.add(c);
        }
        int ftop = top + 14;
        if (ps.isEmpty()) { wrap(g, feedFollow ? "Aún no sigues a nadie con publicaciones. Sigue cuentas desde Para ti." : "Aún no hay publicaciones. Sé el primero en publicar.", cx, ftop + 4, cw, 0xFF9aa3b5, 4); return; }
        boolean staff = st().getBoolean("staff");
        int[] hs = new int[ps.size()];
        int total = 0;
        for (int i = 0; i < ps.size(); i++) {
            CompoundTag c = ps.get(i);
            int lines = Math.min(6, font.split(Component.literal(c.getString("text")), cw - 8).size());
            String pim = c.getString("img");
            hs[i] = 24 + lines * 10 + (pim.isEmpty() ? 0 : imgBox(pim, cw - 8, 80)[1] + 4) + c.getList("comments", 10).size() * 10 + 20 + 8;
            total += hs[i];
        }
        scroll = Math.max(0, Math.min(scroll, Math.max(0, total - (bottom - ftop))));
        int y = ftop - scroll;
        scis(g, px, ftop, px + W, bottom);
        int oldTop = clipTop, oldBot = clipBottom;
        clipTop = ftop; clipBottom = bottom;
        for (int i = 0; i < ps.size(); i++) {
            CompoundTag c = ps.get(i);
            g.fill(px + 4, y, px + W - 4, y + hs[i] - 4, 0xFF1b1e27);
            String nm = c.getString("name");
            int hue = Math.abs(nm.hashCode()) % 360;
            int av = java.awt.Color.HSBtoRGB(hue / 360f, 0.55f, 0.85f) | 0xFF000000;
            rrect(g, cx - 1, y + 3, cx + 15, y + 19, 8, 0xFFFFFFFF);
            rrect(g, cx, y + 4, cx + 14, y + 18, 7, av);
            text(g, nm.isEmpty() ? "?" : nm.substring(0, 1).toUpperCase(), cx + 5, y + 8, 0xFFFFFFFF);
            text(g, fit(nm, cw - 80), cx + 20, y + 4, 0xFFFFFFFF);
            text(g, ago(c.getLong("time")), cx + 20, y + 13, 0xFF7f8799);
            String uid = c.getString("uid");
            if (!c.getBoolean("mine")) {
                boolean fo = c.getBoolean("following");
                btn(g, cx + cw - 46, y + 5, 44, 12, fo ? "Siguiendo" : "Seguir", fo ? 0x3a4152 : 0x2b7de0, () -> {
                    CompoundTag a = new CompoundTag(); a.putString("uid", uid); act("follow", a);
                }, mx, my);
            }
            int ny = wrap(g, c.getString("text"), cx + 2, y + 24, cw - 8, 0xFFE3E6EF, 6);
            String pimg = c.getString("img");
            if (!pimg.isEmpty()) { int[] pb = imgBox(pimg, cw - 8, 80); PhotoCache.draw(g, pimg, cx + 2, ny + 2, pb[0], pb[1]); ny += pb[1] + 4; }
            ListTag cm = c.getList("comments", 10);
            for (int k = 0; k < cm.size(); k++) {
                CompoundTag m = cm.getCompound(k);
                text(g, fit(m.getString("n") + " " + m.getString("t"), cw - 6), cx + 2, ny + 1, 0xFF9aa3b5);
                ny += 10;
            }
            int id = c.getInt("id");
            boolean liked = c.getBoolean("liked");
            btn(g, cx, ny + 3, 38, 13, (liked ? "♥ " : "♡ ") + c.getInt("likes"), liked ? 0xe1306c : 0x3a4152, () -> {
                CompoundTag a = new CompoundTag(); a.putInt("id", id); act("post_like", a);
            }, mx, my);
            btn(g, cx + 42, ny + 3, 38, 13, "Com " + c.getInt("ccount"), 0x2b7de0, () -> { commentId = id; go(Page.SOCIAL_POST); }, mx, my);
            if (c.getBoolean("mine") || staff) btn(g, cx + cw - 34, ny + 3, 34, 13, "Borrar", 0x8a3333, () -> {
                CompoundTag a = new CompoundTag(); a.putInt("id", id); act("post_del", a);
            }, mx, my);
            y += hs[i];
        }
        clipTop = oldTop; clipBottom = oldBot;
        g.disableScissor();
    }

    private void drawSocialPost(GuiGraphics g, int mx, int my) {
        title(g, commentId == 0 ? "Nueva publicación" : "Comentar");
        int cx = px + 8, cw = W - 16;
        if (commentId != 0) {
            wrap(g, "Tu comentario aparece bajo la publicación.", cx, top + 22, cw, 0xFF9aa3b5, 3);
            btn(g, cx, top + 60, cw, 16, "Comentar", 0xe1306c, () -> {
                CompoundTag a = new CompoundTag(); a.putString("text", val("text")); a.putInt("id", commentId);
                act("post_comment", a);
            }, mx, my);
            btn(g, cx, top + 80, cw, 14, "Cancelar", 0x3a4152, () -> go(Page.SOCIAL), mx, my);
            return;
        }
        int y = top + 20;
        if (attach != null && PhotoCache.drawPreview(g, cx, y, cw, 52)) {
            y += 56;
            btn(g, cx, y, cw, 12, "Quitar foto", 0x8a3333, () -> { attach = null; PhotoCache.setPreview(null); }, mx, my);
            y += 16;
        } else {
            btn(g, cx, y, cw, 14, "Agregar foto de la galería", 0x2b7de0, () -> { draft = val("text"); pickFor = 1; loadShots(); go(Page.GALLERY); }, mx, my);
            y += 18;
        }
        btn(g, cx, y, cw, 16, "Publicar", 0xe1306c, () -> {
            CompoundTag a = new CompoundTag(); a.putString("text", val("text"));
            if (attach != null) a.putByteArray("img", attach);
            act("post_add", a);
        }, mx, my);
        btn(g, cx, y + 20, cw, 14, "Cancelar", 0x3a4152, () -> { attach = null; PhotoCache.setPreview(null); go(Page.SOCIAL); }, mx, my);
    }

    // ---------- accesorios de carcasa: orejitas, colgante y brillos ----------
    private static int shade(int rgb, int d) {
        int r = Math.max(0, Math.min(255, ((rgb >> 16) & 255) + d)), gg = Math.max(0, Math.min(255, ((rgb >> 8) & 255) + d)), b = Math.max(0, Math.min(255, (rgb & 255) + d));
        return (r << 16) | (gg << 8) | b;
    }

    private void drawEars(GuiGraphics g, PhoneCase pc, int L) {
        int avail = py - 6;
        if (avail < 6) return;
        int body = argb(pc.body), edge = argb(shade(pc.body, -35)), inner = argb(shade(pc.accent, 25));
        String kind = pc.earKind();
        int[] xs = {L + 8, px + W - 8 - (kind.equals("conejo") ? 10 : 16)};
        for (int x : xs) {
            switch (kind) {
                case "gato" -> {
                    int h = Math.min(13, avail);
                    for (int r = 0; r < h; r++) {            // triangulo: ancho 16 abajo -> 2 arriba
                        int w = 2 + (r * 14) / Math.max(1, h - 1);
                        int y = py - 5 - r;
                        int x0 = x + (16 - w) / 2;
                        g.fill(x0, y, x0 + w, y + 1, body);
                        g.fill(x0, y, x0 + 1, y + 1, edge); g.fill(x0 + w - 1, y, x0 + w, y + 1, edge);
                    }
                    for (int r = 2; r < h - 3; r++) {
                        int w = Math.max(2, (2 + (r * 14) / Math.max(1, h - 1)) - 7);
                        int y = py - 5 - r, x0 = x + (16 - w) / 2;
                        g.fill(x0, y, x0 + w, y + 1, inner);
                    }
                }
                case "oso" -> {
                    int h = Math.min(12, avail);
                    rrect(g, x, py - 5 - h, x + 16, py - 4, 6, edge);
                    rrect(g, x + 1, py - 4 - h, x + 15, py - 4, 5, body);
                    rrect(g, x + 4, py - 1 - h + 3, x + 12, py - 5, 3, inner);
                }
                default -> {  // conejo: orejas largas y delgadas
                    int h = Math.min(24, avail);
                    rrect(g, x, py - 5 - h, x + 10, py - 4, 5, edge);
                    rrect(g, x + 1, py - 4 - h, x + 9, py - 4, 4, body);
                    rrect(g, x + 3, py - 1 - h + 4, x + 7, py - 6, 2, inner);
                }
            }
        }
    }

    private static final java.util.Map<String, String[]> PEND = java.util.Map.of(
            "corazon", new String[]{".X.X.", "XXXXX", "XXXXX", ".XXX.", "..X.."},
            "estrella", new String[]{"..X..", ".XXX.", "XXXXX", ".XXX.", ".X.X."},
            "pompon", new String[]{".XXX.", "XXXXX", "XXXXX", "XXXXX", ".XXX."},
            "cereza", new String[]{"..X..", ".X.X.", "XX.XX", "XX.XX", "....."},
            "moneda", new String[]{".XXX.", "XXXXX", "XXXXX", "XXXXX", ".XXX."},
            "luna", new String[]{".XX..", "XX...", "X....", "XX...", ".XX.."});

    private void drawCharm(GuiGraphics g, PhoneCase pc, int L) {
        int ax = px + W - 18, ay = py + H + 5;
        if (ay + 22 > this.height) { ax = px + W + 10; ay = py + H - 40; if (ay < py + 100) return; }
        int cord = argb(shade(pc.accent, -20));
        g.fill(ax, ay, ax + 1, ay + 7, cord);
        g.fill(ax - 1, ay + 7, ax + 2, ay + 9, cord);
        String[] grid = PEND.get(pc.charmKind());
        if (grid == null) return;
        int col = argb(pc.charmColor()), dark = argb(shade(pc.charmColor(), -60));
        int s = 2, x0 = ax - 5, y0 = ay + 9;
        for (int r = 0; r < grid.length; r++) for (int c = 0; c < grid[r].length(); c++) {
            if (grid[r].charAt(c) != 'X') continue;
            g.fill(x0 + c * s - 1, y0 + r * s - 1, x0 + c * s + s + 1, y0 + r * s + s + 1, dark);
        }
        for (int r = 0; r < grid.length; r++) for (int c = 0; c < grid[r].length(); c++) {
            if (grid[r].charAt(c) != 'X') continue;
            g.fill(x0 + c * s, y0 + r * s, x0 + c * s + s, y0 + r * s + s, col);
        }
        g.fill(x0 + 2, y0 + 2, x0 + 4, y0 + 4, 0xAAFFFFFF);
    }

    private void drawSparkles(GuiGraphics g, PhoneCase pc, int L) {
        int x1 = px + W + 5, y1 = py + H + 5, x0 = L - 5, y0 = py - 5;
        int w = x1 - x0, h = y1 - y0, per = 2 * (w + h);
        for (int i = 0; i < 16; i++) {
            int t = (i * 977 + 131) % per;
            int sx, sy;
            if (t < w) { sx = x0 + t; sy = y0 + 2; }
            else if (t < w + h) { sx = x1 - 2; sy = y0 + (t - w); }
            else if (t < 2 * w + h) { sx = x1 - (t - w - h); sy = y1 - 2; }
            else { sx = x0 + 2; sy = y1 - (t - 2 * w - h); }
            int ph = (tickCount / 4 + i * 3) % 12;
            int a = ph < 6 ? 0xFF : 0x55;
            int r = ph < 3 ? 3 : (ph < 6 ? 2 : 1);
            int c = i % 3 == 0 ? 0xFFE9A0 : 0xFFFFFF;
            int col = (a << 24) | c;
            g.fill(sx - r, sy, sx + r + 1, sy + 1, col);
            g.fill(sx, sy - r, sx + 1, sy + r + 1, col);
        }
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
        int cx = px + 8, cw = W - 16;
        PhoneCase cur = curCase();
        text(g, "Puesta: " + cur.label, cx, top - 2, 0xFFFFFFFF);
        PhoneCase[] all = PhoneCase.values();
        long price = st().getLong("casePrice");
        drawRows(g, all.length, 26, top + 10, bottom - 14, mx, my, (i, y) -> {
            PhoneCase c = all[i];
            rrect(g, cx, y, cx + cw, y + 24, 6, 0x33FFFFFF);
            rrect(g, cx + 5, y + 3, cx + 23, y + 21, 4, argb(c.body));
            g.fill(cx + 7, y + 5, cx + 8, y + 19, argb(c.accent));
            rrect(g, cx + 14, y + 5, cx + 20, y + 11, 2, 0xFF12141a);
            text(g, fit(c.label, cw - 90), cx + 28, y + 4, 0xFFFFFFFF);
            text(g, Money.pesos(price), cx + 28, y + 14, 0xFF6fe39a);
            btn(g, cx + cw - 44, y + 5, 40, 14, "Comprar", 0x2e9e5b, () -> {
                CompoundTag a = new CompoundTag(); a.putString("id", c.id); act("case_buy", a);
            }, mx, my);
        });
        wrap(g, "La carcasa llega como ítem. Ponla con clic derecho teniendo el teléfono en la otra mano.", cx, bottom - 12, cw, 0xFF9aa3b5, 2);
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

    private long adminValue(String key) {
        if (key.equals("case_price")) return st().getLong("casePrice");
        if (key.equals("upgrade")) return st().getLong("upgradePrice");
        for (Tag t : list("models")) if (("model_" + ((CompoundTag) t).getString("id")).equals(key)) return ((CompoundTag) t).getLong("price");
        return st().getLong(key);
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
        String[] mk = {"case_price", "model_air", "model_mini", "model_pro", "model_max", "model_duo", "model_fold", "model_flip"};
        String curM = java.util.Arrays.asList(mk).contains(adminKey) ? adminKey : mk[0];
        long mv = adminValue(curM);
        btn(g, cx, top + 66, cw, 14, (curM.equals("case_price") ? "Carcasa" : "Teléfono " + curM.substring(6)) + ": " + Money.pesos(mv) + " (cambiar)",
                java.util.Arrays.asList(mk).contains(adminKey) ? 0x4a90e2 : 0x3a4152, () -> {
            int idx = java.util.Arrays.asList(mk).contains(adminKey) ? (java.util.Arrays.asList(mk).indexOf(adminKey) + 1) % mk.length : 0;
            adminKey = mk[idx];
            boxes.get("val").setValue(String.valueOf(adminValue(adminKey)));
        }, mx, my);
        btn(g, cx, top + 84, cw, 14, "Guardar valor seleccionado", 0x2e9e5b, () -> {
            CompoundTag a = new CompoundTag(); a.putString("key", adminKey); a.putLong("value", boxNum()); act("admin_set", a);
        }, mx, my);
        btn(g, cx, top + 102, cw, 14, "Agregar ítem de la otra mano a la tienda", 0xd6a21f, () -> {
            CompoundTag a = new CompoundTag(); a.putLong("price", boxNum()); act("shop_add", a);
        }, mx, my);
        ListTag ls = list("shop");
        text(g, "Catálogo (el valor de arriba es el nuevo precio)", cx, top + 120, 0xFF9aa3b5);
        drawRows(g, ls.size(), 22, top + 132, bottom, mx, my, (i, y) -> {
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

    private int admTab;

    private void drawAdmin2(GuiGraphics g, int mx, int my) {
        title(g, "Máquinas y tiendas");
        int cx = px + 8, cw = W - 16;
        btn(g, cx, top + 36, cw / 2 - 2, 14, "Precios", admTab == 0 ? 0x2b7de0 : 0x444a58, () -> admTab = 0, mx, my);
        btn(g, cx + cw / 2 + 2, top + 36, cw / 2 - 2, 14, "Estantes y carteles", admTab == 1 ? 0x2b7de0 : 0x444a58, () -> admTab = 1, mx, my);
        if (admTab == 0) {
            ListTag ls = list("shopPrices");
            drawRows(g, ls.size(), 22, top + 54, bottom, mx, my, (i, y) -> {
                CompoundTag c = ls.getCompound(i);
                text(g, fit(c.getString("label"), W - 64), cx, y + 1, 0xFFFFFFFF);
                text(g, Money.pesos(c.getLong("price")), cx, y + 11, 0xFF6fe39a);
                String key = c.getString("key");
                btn(g, cx + cw - 22, y + 3, 22, 14, "$", 0x2b7de0, () -> {
                    CompoundTag a = new CompoundTag(); a.putString("key", key); a.putLong("value", boxNum()); act("admin_set", a);
                }, mx, my);
            });
        } else {
            ListTag ls = list("shopUnits");
            if (ls.isEmpty()) text(g, "No hay estantes ni carteles cargados cerca.", cx, top + 58, 0xFF9aa3b5);
            drawRows(g, ls.size(), 24, top + 54, bottom, mx, my, (i, y) -> {
                CompoundTag c = ls.getCompound(i);
                boolean shelf = c.getString("kind").equals("shelf");
                text(g, (shelf ? "Estante " : "Cartel ") + c.getInt("x") + "," + c.getInt("y") + "," + c.getInt("z") + " (" + c.getInt("dist") + "m)", cx, y + 1, 0xFFFFFFFF);
                text(g, fit(c.getString("info"), W - 70), cx, y + 12, 0xFF9aa3b5);
                CompoundTag base = new CompoundTag(); base.putInt("x", c.getInt("x")); base.putInt("y", c.getInt("y")); base.putInt("z", c.getInt("z"));
                if (shelf) {
                    btn(g, cx + cw - 46, y + 4, 22, 14, "$", 0x2b7de0, () -> { CompoundTag a = base.copy(); a.putString("mode", "price"); a.putLong("value", boxNum()); act("admin_unit", a); }, mx, my);
                    btn(g, cx + cw - 22, y + 4, 22, 14, "X", 0xa33a3a, () -> { CompoundTag a = base.copy(); a.putString("mode", "owner_clear"); act("admin_unit", a); }, mx, my);
                } else {
                    btn(g, cx + cw - 22, y + 4, 22, 14, "T", 0x2b7de0, () -> { CompoundTag a = base.copy(); a.putString("mode", "text"); a.putString("text", val("txt")); act("admin_unit", a); }, mx, my);
                }
            });
        }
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

    // ---------- apps nuevas ----------

    private void drawPhones(GuiGraphics g, int mx, int my) {
        title(g, "Tienda de teléfonos");
        int cx = px + 8, cw = W - 16;
        ListTag ms = list("models");
        String mine = st().getString("model");
        text(g, "Tu modelo: " + fit(modelLabel(mine), cw - 60), cx, top - 2, 0xFF9aa3b5);
        drawRows(g, ms.size(), 38, top + 10, bottom, mx, my, (i, y) -> {
            CompoundTag c = ms.getCompound(i);
            String id = c.getString("id");
            rrect(g, cx, y, cx + cw, y + 35, 6, 0x33FFFFFF);
            // silueta del modelo
            int sx = cx + 8, sy = y + 4;
            switch (id) {
                case "mini" -> rrect(g, sx + 3, sy + 4, sx + 15, sy + 27, 3, 0xFFdfe6f5);
                case "air" -> rrect(g, sx + 2, sy + 1, sx + 16, sy + 30, 3, 0xFFdfe6f5);
                case "max" -> rrect(g, sx, sy, sx + 18, sy + 31, 3, 0xFFdfe6f5);
                case "duo" -> { rrect(g, sx - 2, sy + 6, sx + 10, sy + 25, 2, 0xFFdfe6f5); rrect(g, sx + 11, sy + 6, sx + 23, sy + 25, 2, 0xFFdfe6f5); }
                default -> rrect(g, sx + 1, sy, sx + 17, sy + 30, 3, 0xFFdfe6f5);
            }
            if (!id.equals("duo")) { rrect(g, sx + 4, sy + 3, sx + 14, sy + 24, 1, 0xFF27406b); }
            else { g.fill(sx, sy + 8, sx + 8, sy + 23, 0xFF27406b); g.fill(sx + 13, sy + 8, sx + 21, sy + 23, 0xFF27406b); }
            text(g, fit(c.getString("label"), cw - 84), cx + 32, y + 5, 0xFFFFFFFF);
            text(g, Money.pesos(c.getLong("price")), cx + 32, y + 16, 0xFF6fe39a);
            btn(g, cx + cw - 44, y + 20, 40, 12, id.equals(mine) ? "Tienes" : "Comprar", id.equals(mine) ? 0x3a4258 : 0x2e9e5b, () -> {
                CompoundTag a = new CompoundTag(); a.putString("model", id); act("phone_buy", a);
            }, mx, my);
        });
    }

    private String modelLabel(String id) {
        for (Tag t : list("models")) if (((CompoundTag) t).getString("id").equals(id)) return ((CompoundTag) t).getString("label");
        return "Voranix Lite";
    }

    private void drawSearch(GuiGraphics g, int mx, int my) {
        title(g, "Buscar");
        String q = val("q").toLowerCase();
        List<App> found = new ArrayList<>();
        for (App a : visibleApps()) if (q.isEmpty() || a.name.toLowerCase().contains(q)) found.add(a);
        drawRows(g, found.size(), 31, top + 20, py + H - 16, mx, my, (i, y) -> {
            App a = found.get(i);
            rrect(g, px + 6, y, px + W - 6, y + 29, 8, 0x30FFFFFF);
            btns.add(new Btn(px + 6, y, W - 12, 29, a.name, a.color, () -> openApp(a)));
            drawAppIcon(g, a, px + 8, y + 1, 28, false, mx, my);
            text(g, fit(a.name, W - 60), px + 42, y + 10, 0xFFFFFFFF);
        });
    }

    private void drawSettings(GuiGraphics g, int mx, int my) {
        title(g, "Ajustes");
        int cx = px + 8, cw = W - 16;
        text(g, "Fondo de pantalla: " + WALLS[Math.floorMod(PhonePrefs.wall, WALLS.length)].name, cx, top - 0, 0xFF9aa3b5);
        int tw = 25, gap = 3;
        for (int i = 0; i < WALLS.length; i++) {
            int x = cx + (i % 5) * (tw + gap), y = top + 11 + (i / 5) * 27;
            int idx = i;
            boolean sel = Math.floorMod(PhonePrefs.wall, WALLS.length) == i;
            if (sel) rrect(g, x - 1, y - 1, x + tw + 1, y + 25, 5, 0xFFFFFFFF);
            rrect(g, x, y, x + tw, y + 24, 4, argb(WALLS[i].c1));
            g.fillGradient(x + 1, y + 4, x + tw - 1, y + 20, argb(WALLS[i].c1), argb(WALLS[i].c2));
            rrect(g, x, y + 16, x + tw, y + 24, 4, argb(WALLS[i].c2));
            btns.add(new Btn(x, y, tw, 24, "", 0, () -> { PhonePrefs.wall = idx; PhonePrefs.save(); }));
        }
        text(g, "Estilo de menú", cx, top + 68, 0xFF9aa3b5);
        String[] names = {"Dock", "Completo", "Lista"};
        int bw = (cw - 6) / 3;
        for (int i = 0; i < 3; i++) {
            int idx = i;
            boolean sel = Math.floorMod(PhonePrefs.menu, 3) == i;
            btn(g, cx + i * (bw + 3), top + 79, bw, 14, names[i], sel ? 0x2e9e5b : 0x44506e, () -> { PhonePrefs.menu = idx; homePage = 0; PhonePrefs.save(); }, mx, my);
        }
        text(g, "Seguridad", cx, top + 98, 0xFF9aa3b5);
        String lt = secretType();
        text(g, lt.equals("pin") ? "Bloqueo: PIN" : lt.equals("pattern") ? "Bloqueo: patrón" : "Sin código: cualquiera lo abre", cx, top + 109, lt.isEmpty() ? 0xFFd99a4a : 0xFF7fd69a);
        int half = (cw - 3) / 2;
        btn(g, cx, top + 121, half, 14, "Cambiar PIN", 0x4a90e2, () -> { setStage = 0; secret = ""; pat.clear(); go(Page.LOCKSET); }, mx, my);
        btn(g, cx + half + 3, top + 121, half, 14, "Bloquear", 0x6b4fd6, this::lockNow, mx, my);
    }

    private static String calcFmt(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "Error";
        if (v == Math.rint(v) && Math.abs(v) < 1e12) return String.valueOf((long) v);
        String t = String.format(Locale.ROOT, "%.6f", v);
        t = t.replaceAll("0+$", "").replaceAll("\\.$", "");
        return t;
    }

    private static double calcApply(double a, char op, double b) {
        return switch (op) {
            case '+' -> a + b;
            case '-' -> a - b;
            case 'x' -> a * b;
            case '/' -> b == 0 ? Double.NaN : a / b;
            default -> b;
        };
    }

    private void calcKey(String k) {
        char c = k.charAt(0);
        if (calcCur.equals("Error") && c != 'C') return;
        if (Character.isDigit(c)) {
            if (calcFresh || calcCur.equals("0")) calcCur = k; else if (calcCur.length() < 12) calcCur += k;
            calcFresh = false;
        } else if (c == '.') {
            if (calcFresh) { calcCur = "0."; calcFresh = false; } else if (!calcCur.contains(".")) calcCur += ".";
        } else if (c == 'C') {
            calcCur = "0"; calcAcc = 0; calcOp = 0; calcFresh = false;
        } else if (c == '<') {
            calcCur = (!calcFresh && calcCur.length() > 1) ? calcCur.substring(0, calcCur.length() - 1) : "0";
        } else if (c == '=') {
            if (calcOp != 0) {
                calcAcc = calcApply(calcAcc, calcOp, Double.parseDouble(calcCur));
                calcCur = calcFmt(calcAcc); calcOp = 0; calcFresh = true;
            }
        } else {
            double cur = Double.parseDouble(calcCur);
            calcAcc = (calcOp != 0 && !calcFresh) ? calcApply(calcAcc, calcOp, cur) : cur;
            calcOp = c; calcFresh = true; calcCur = calcFmt(calcAcc);
        }
    }

    private void drawCalc(GuiGraphics g, int mx, int my) {
        title(g, "Calculadora");
        int cx = px + 8, cw = W - 16;
        rrect(g, cx, top, cx + cw, top + 30, 5, 0xFF1d2230);
        String disp = calcCur;
        float sc = disp.length() > 9 ? 1.4f : 2f;
        g.pose().pushPose();
        g.pose().translate(cx + cw - 6 - font.width(disp) * sc, top + 15 - 4 * sc, 0);
        g.pose().scale(sc, sc, 1f);
        text(g, disp, 0, 0, 0xFFFFFFFF);
        g.pose().popPose();
        if (calcOp != 0) text(g, String.valueOf(calcOp), cx + 5, top + 4, 0xFF6fa8ff);
        String[][] rows = {{"C", "<", "/", "x"}, {"7", "8", "9", "-"}, {"4", "5", "6", "+"}, {"1", "2", "3", "="}, {"0", "0", ".", "="}};
        int kw = (cw - 9) / 4;
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 4; c++) {
                String k = rows[r][c];
                if (r == 4 && c == 1) continue;
                if (r == 4 && c == 3) continue;
                int x = cx + c * (kw + 3), y = top + 36 + r * 24, w = (r == 4 && c == 0) ? kw * 2 + 3 : kw;
                int col = Character.isDigit(k.charAt(0)) || k.equals(".") ? 0x3a4258 : k.equals("=") ? 0x2e9e5b : (k.equals("C") || k.equals("<")) ? 0x8a3a3a : 0xe08a2b;
                btn(g, x, y, w, 20, k.equals("/") ? "÷" : k.equals("x") ? "×" : k, col, () -> calcKey(k), mx, my);
            }
        }
    }

    private void drawCamera(GuiGraphics g, int mx, int my) {
        title(g, "Cámara");
        int cx = px + 8, cw = W - 16;
        int x1 = cx, x2 = cx + cw, y1 = top, y2 = top + 70;
        rrect(g, x1, y1, x2, y2, 6, 0xFF05060a);
        int L = 10;
        for (int[] c : new int[][]{{x1 + 6, y1 + 6, 1, 1}, {x2 - 6, y1 + 6, -1, 1}, {x1 + 6, y2 - 6, 1, -1}, {x2 - 6, y2 - 6, -1, -1}}) {
            g.fill(Math.min(c[0], c[0] + c[2] * L), c[1], Math.max(c[0], c[0] + c[2] * L), c[1] + 1, 0xFFFFFFFF);
            g.fill(c[0], Math.min(c[1], c[1] + c[3] * L), c[0] + 1, Math.max(c[1], c[1] + c[3] * L), 0xFFFFFFFF);
        }
        ctext(g, "Visor en vivo", px + W / 2, y1 + 30, 0xFF9aa3b5);
        btn(g, cx, y2 + 8, cw, 18, "Abrir cámara", 0x2b7de0, PhoneCamera::enter, mx, my);
        wrap(g, "Apuntas con el mouse. Rueda: zoom. Clic izquierdo: foto. Clic derecho: salir.", cx, y2 + 32, cw, 0xFF9aa3b5, 5);
    }

    private void loadShots() {
        shots = new ArrayList<>();
        File dir = new File(Minecraft.getInstance().gameDirectory, "screenshots");
        File[] fs = dir.listFiles((d, n) -> n.toLowerCase().endsWith(".png"));
        if (fs != null) {
            Arrays.sort(fs, Comparator.comparingLong(File::lastModified).reversed());
            for (int i = 0; i < Math.min(40, fs.length); i++) shots.add(fs[i]);
        }
        shotIdx = 0;
        loadShotTex();
    }

    private void freeShot() {
        if (shotTex != null) {
            Minecraft.getInstance().getTextureManager().release(shotRl);
            shotTex = null;
        }
    }

    private void loadShotTex() {
        freeShot();
        if (shots.isEmpty()) return;
        try (FileInputStream in = new FileInputStream(shots.get(shotIdx))) {
            com.mojang.blaze3d.platform.NativeImage img = com.mojang.blaze3d.platform.NativeImage.read(in);
            shotW = img.getWidth();
            shotH = img.getHeight();
            shotTex = new net.minecraft.client.renderer.texture.DynamicTexture(img);
            shotRl = new net.minecraft.resources.ResourceLocation("lapobla", "phone_shot");
            Minecraft.getInstance().getTextureManager().register(shotRl, shotTex);
        } catch (Exception e) {
            shotTex = null;
        }
    }


    private void drawGallery(GuiGraphics g, int mx, int my) {
        title(g, pickFor != 0 ? "Elegir foto" : "Galería");
        int cx = px + 8, cw = W - 16;
        if (shots.isEmpty()) {
            text(g, "Aún no hay fotos.", cx, top + 6, 0xFFD0D4DE);
            text(g, "Usa la Cámara o F2.", cx, top + 18, 0xFF9aa3b5);
        } else {
            int bh = 84;
            rrect(g, cx, top, cx + cw, top + bh, 5, 0xFF05060a);
            if (shotTex != null && shotW > 0) {
                float s = Math.min((cw - 4f) / shotW, (bh - 4f) / shotH);
                int dw = (int) (shotW * s), dh = (int) (shotH * s);
                g.blit(shotRl, cx + (cw - dw) / 2, top + (bh - dh) / 2, dw, dh, 0f, 0f, shotW, shotH, shotW, shotH);
            }
            text(g, (shotIdx + 1) + " / " + shots.size(), cx, top + bh + 4, 0xFF9aa3b5);
            String nm = fit(shots.get(shotIdx).getName(), cw - 40);
            text(g, nm, cx, top + bh + 14, 0xFF7f8aa3);
            int half = (cw - 3) / 2;
            btn(g, cx, top + bh + 26, half, 14, "< Anterior", 0x44506e, () -> { shotIdx = (shotIdx + shots.size() - 1) % shots.size(); loadShotTex(); }, mx, my);
            btn(g, cx + half + 3, top + bh + 26, half, 14, "Siguiente >", 0x44506e, () -> { shotIdx = (shotIdx + 1) % shots.size(); loadShotTex(); }, mx, my);
            if (pickFor != 0) {
                btn(g, cx, top + bh + 44, cw, 16, "Usar esta foto", 0x2e9e5b, this::usePicked, mx, my);
            } else {
                btn(g, cx, top + bh + 44, half, 16, "Instagram", 0xe1306c, () -> {
                    byte[] b = shotBytes();
                    if (b == null) { note("No se pudo preparar la foto."); return; }
                    attach = b; PhotoCache.setPreview(b); commentId = 0; draft = ""; go(Page.SOCIAL_POST);
                }, mx, my);
                btn(g, cx + half + 3, top + bh + 44, half, 16, "WhatsApp", 0x25a244, () -> {
                    byte[] b = shotBytes();
                    if (b == null) { note("No se pudo preparar la foto."); return; }
                    attach = b; attachChat = true; peer = ""; go(Page.MSGS); sendSync();
                }, mx, my);
            }
        }
        if (pickFor == 0) btn(g, cx, shots.isEmpty() ? top + 36 : top + 84 + 64, cw, 14, "Abrir carpeta de fotos", 0xa855f7, () -> Util.getPlatform().openFile(new File(Minecraft.getInstance().gameDirectory, "screenshots")), mx, my);
    }

    private void drawWeather(GuiGraphics g) {
        title(g, "Clima");
        var mc = Minecraft.getInstance();
        var lv = mc.level;
        var pl = mc.player;
        if (lv == null || pl == null) return;
        int cx = px + 8;
        long dt = lv.getDayTime() % 24000;
        boolean day = dt < 12500 || dt > 23500;
        String cond = lv.isThundering() ? "Tormenta" : lv.isRaining() ? "Lluvia" : "Despejado";
        int ix = px + W / 2 - 22, iy = top + 6;
        if (!lv.isRaining() && !lv.isThundering()) {
            if (day) rrect(g, ix + 4, iy, ix + 40, iy + 36, 18, 0xFFFFD34D);
            else { rrect(g, ix + 4, iy, ix + 40, iy + 36, 18, 0xFFE8EAF2); rrect(g, ix + 14, iy - 2, ix + 46, iy + 30, 16, 0xFF12141a); }
        } else {
            rrect(g, ix, iy + 4, ix + 44, iy + 28, 11, lv.isThundering() ? 0xFF7d8496 : 0xFFB8BECC);
            rrect(g, ix + 6, iy, ix + 30, iy + 20, 10, lv.isThundering() ? 0xFF7d8496 : 0xFFB8BECC);
            for (int i = 0; i < 4; i++) g.fill(ix + 8 + i * 9, iy + 32 + (tickCount + i * 3) % 8, ix + 10 + i * 9, iy + 37 + (tickCount + i * 3) % 8, 0xFF6fa8ff);
        }
        String c = cond;
        g.pose().pushPose();
        g.pose().translate(px + W / 2f - font.width(c) * 1.6f, top + 52, 0);
        g.pose().scale(3.2f, 3.2f, 1f);
        g.pose().popPose();
        text(g, c, px + (W - font.width(c)) / 2, top + 50, 0xFFFFFFFF);
        var h = lv.getBiome(pl.blockPosition());
        String biome = h.unwrapKey().map(k -> k.location().getPath()).orElse("desconocido").replace('_', ' ');
        int t = Math.round(h.value().getBaseTemperature() * 25f);
        text(g, "Bioma: " + fit(biome, W - 60), cx, top + 72, 0xFFD0D4DE);
        text(g, "Temperatura aprox.: " + t + " °C", cx, top + 84, 0xFFD0D4DE);
        text(g, "Momento: " + (day ? "día" : "noche"), cx, top + 96, 0xFFD0D4DE);
        text(g, String.format("Posición: %d, %d, %d", pl.blockPosition().getX(), pl.blockPosition().getY(), pl.blockPosition().getZ()), cx, top + 108, 0xFF9aa3b5);
    }

    private long swElapsed() {
        return swAcc + (swRun ? (System.nanoTime() - swStart) / 1_000_000L : 0);
    }

    private static String swFmt(long ms) {
        return String.format(Locale.ROOT, "%02d:%02d.%02d", ms / 60000, (ms / 1000) % 60, (ms / 10) % 100);
    }

    private void drawStopwatch(GuiGraphics g, int mx, int my) {
        title(g, "Cronómetro");
        int cx = px + 8, cw = W - 16;
        String t = swFmt(swElapsed());
        float sc = 2.3f;
        g.pose().pushPose();
        g.pose().translate(px + W / 2f - font.width(t) * sc / 2f, top + 6, 0);
        g.pose().scale(sc, sc, 1f);
        text(g, t, 0, 0, 0xFFFFFFFF);
        g.pose().popPose();
        int third = (cw - 6) / 3;
        btn(g, cx, top + 34, third, 16, swRun ? "Pausar" : "Iniciar", swRun ? 0xc99a1f : 0x2e9e5b, () -> {
            if (swRun) { swAcc = swElapsed(); swRun = false; } else { swStart = System.nanoTime(); swRun = true; }
        }, mx, my);
        btn(g, cx + third + 3, top + 34, third, 16, "Vuelta", 0x44506e, () -> { if (swRun || swAcc > 0) { laps.add(0, swElapsed()); if (laps.size() > 8) laps.remove(8); } }, mx, my);
        btn(g, cx + 2 * (third + 3), top + 34, third, 16, "Cero", 0x8a3a3a, () -> { swRun = false; swAcc = 0; laps.clear(); }, mx, my);
        for (int i = 0; i < laps.size(); i++) {
            text(g, "Vuelta " + (laps.size() - i) + "   " + swFmt(laps.get(i)), cx + 4, top + 60 + i * 11, 0xFFD0D4DE);
        }
    }

    private void snakeFood() {
        for (int tries = 0; tries < 200; tries++) {
            fx = rnd.nextInt(SN); fy = rnd.nextInt(SN);
            boolean ok = true;
            for (int i = 0; i < slen; i++) if (sx[i] == fx && sy[i] == fy) { ok = false; break; }
            if (ok) return;
        }
    }

    private void snakeReset() {
        slen = 3;
        for (int i = 0; i < 3; i++) { sx[i] = 6 - i; sy[i] = 7; }
        sdir = sndir = 1;
        score = 0;
        snakeOver = false;
        snakeStarted = true;
        snakeFood();
    }

    private void snakeStep() {
        sdir = sndir;
        int nx = Math.floorMod(sx[0] + (sdir == 1 ? 1 : sdir == 3 ? -1 : 0), SN);
        int ny = Math.floorMod(sy[0] + (sdir == 2 ? 1 : sdir == 0 ? -1 : 0), SN);
        for (int i = 0; i < slen - 1; i++) if (sx[i] == nx && sy[i] == ny) { snakeOver = true; return; }
        boolean eat = nx == fx && ny == fy;
        if (eat && slen < sx.length - 1) slen++;
        for (int i = slen - 1; i > 0; i--) { sx[i] = sx[i - 1]; sy[i] = sy[i - 1]; }
        sx[0] = nx; sy[0] = ny;
        if (eat) { score++; snakeFood(); }
    }

    private void snakeDir(int d) {
        if (!snakeStarted || snakeOver) { snakeReset(); }
        if ((d + 2) % 4 != sdir) sndir = d;
    }

    private void drawSnake(GuiGraphics g, int mx, int my) {
        title(g, "Snake   Puntos: " + score);
        int bx = px + (W - SN * SC) / 2, by = top + 4;
        g.fill(bx - 1, by - 1, bx + SN * SC + 1, by + SN * SC + 1, 0xFF3a4258);
        g.fill(bx, by, bx + SN * SC, by + SN * SC, 0xFF0e1a12);
        if (snakeStarted) {
            rrect(g, bx + fx * SC + 1, by + fy * SC + 1, bx + fx * SC + SC - 1, by + fy * SC + SC - 1, 3, 0xFFe0405a);
            for (int i = slen - 1; i >= 0; i--) {
                g.fill(bx + sx[i] * SC + 1, by + sy[i] * SC + 1, bx + sx[i] * SC + SC - 1, by + sy[i] * SC + SC - 1, i == 0 ? 0xFF9be27a : 0xFF3fa66a);
            }
        }
        if (!snakeStarted || snakeOver) {
            String m = snakeOver ? "Perdiste. Toca para reiniciar" : "Toca o usa flechas/WASD";
            g.fill(bx, by + 52, bx + SN * SC, by + 72, 0xCC000000);
            text(g, fit(m, SN * SC - 4), px + (W - font.width(fit(m, SN * SC - 4))) / 2, by + 58, 0xFFFFFFFF);
            btns.add(new Btn(bx, by, SN * SC, SN * SC, "", 0, this::snakeReset));
        }
        int cx = px + W / 2, y = by + SN * SC + 6;
        btn(g, cx - 14, y, 28, 16, "^", 0x44506e, () -> snakeDir(0), mx, my);
        btn(g, cx - 44, y + 18, 28, 16, "<", 0x44506e, () -> snakeDir(3), mx, my);
        btn(g, cx - 14, y + 18, 28, 16, "v", 0x44506e, () -> snakeDir(2), mx, my);
        btn(g, cx + 16, y + 18, 28, 16, ">", 0x44506e, () -> snakeDir(1), mx, my);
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
        scis(g, px, from, px + W, to);
        for (int i = scroll; i < Math.min(count, scroll + visible + 1); i++) {
            int y = from + (i - scroll) * rowH;
            if (y + rowH > to + rowH) break;
            row.draw(i, y);
        }
        g.disableScissor();
        clipTop = oldTop; clipBottom = oldBot;
    }

    @Override
    public boolean mouseScrolled(double mx0, double my0, double delta) {
        final double mx = zx(mx0), my = zy(my0);
        if (locked) return true;
        if (page == Page.HOME && Math.floorMod(PhonePrefs.menu, 3) != 2) {
            changePage(delta < 0 ? 1 : -1);
            return true;
        }
        scroll = Math.max(0, scroll - (int) Math.signum(delta) * (page == Page.NEWS ? 20 : 1));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx0, double my0, int button) {
        final double mx = zx(mx0), my = zy(my0);
        focX = -1;
        pressing = false;
        pressedBtn = null;
        if (super.mouseClicked(mx, my, button)) return true;
        // boton lateral: bloquear
        if (mx >= px + W + 5 && mx < px + W + 10 && my >= py + 58 && my < py + 90) {
            if (!locked) lockNow();
            return true;
        }
        Btn hit = null;
        for (int i = btns.size() - 1; i >= 0; i--) {
            Btn b = btns.get(i);
            if (mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h && my >= py + 14 && my < py + H) {
                hit = b;
                break;
            }
        }
        if (padActive()) {
            int n = patNodeAt(mx, my);
            if (n >= 0) { pat.clear(); pat.add(n); patDown = true; patMx = mx; patMy = my; return true; }
        }
        pressing = true;
        pressX = mx;
        pressY = my;
        if (hit == null) return false;
        if (page == Page.HOME && !locked) {
            pressedBtn = hit;
        } else {
            pressing = locked;
            hit.run.run();
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mx0, double my0, int button, double dx, double dy) {
        final double mx = zx(mx0), my = zy(my0);
        if (patDown) {
            patMx = mx; patMy = my;
            int n = patNodeAt(mx, my);
            if (n >= 0) patAdd(n);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx0, double my0, int button) {
        final double mx = zx(mx0), my = zy(my0);
        if (patDown) { patDown = false; patSubmit(); return true; }
        if (!pressing) return super.mouseReleased(mx, my, button);
        pressing = false;
        double dx = mx - pressX, dy = my - pressY;
        Btn b = pressedBtn;
        pressedBtn = null;
        if (locked) {
            if (dy < -30 && lockStage == 0) wake();
            return true;
        }
        if (page == Page.HOME) {
            if (Math.abs(dx) >= 22 && Math.abs(dx) > Math.abs(dy) && Math.floorMod(PhonePrefs.menu, 3) != 2) {
                changePage(dx < 0 ? 1 : -1);
                return true;
            }
            if (b != null) b.run.run();
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (locked) {
            if ((lockStage == 1 && secretType().equals("pin")) || (lockStage == 2 && setType.equals("pin"))) {
                if (key >= 48 && key <= 57) { padKey(String.valueOf(key - 48)); return true; }
                if (key >= 320 && key <= 329) { padKey(String.valueOf(key - 320)); return true; }
                if (key == 259) { padKey("<"); return true; }
                if (key == 257 || key == 335) {
                    if (lockStage == 2) confirmPin();
                    else if (secret.length() >= 4) { String c = secret; secret = ""; sendUnlock(c); }
                    return true;
                }
            } else if (lockStage == 0 && (key == 257 || key == 335 || key == 265 || key == 32)) {
                wake();
                return true;
            }
            if (key == 256 && lockStage >= 1) { lockStage = 0; secret = ""; return true; }
            return super.keyPressed(key, scan, mods);
        }
        boolean typing = getFocused() instanceof net.minecraft.client.gui.components.EditBox eb && eb.isFocused();
        if (!typing && page != Page.SNAKE && page != Page.CAMERA) {
            int ddx = key == 263 ? -1 : key == 262 ? 1 : 0, ddy = key == 265 ? -1 : key == 264 ? 1 : 0;
            if (ddx != 0 || ddy != 0) {
                if (moveFocus(ddx, ddy)) return true;
                if (page == Page.HOME && ddx != 0 && Math.floorMod(PhonePrefs.menu, 3) != 2) { focX = -1; changePage(ddx); return true; }
                if (focX < 0 || ddy == 0) return true;
                if (ddy != 0 && page != Page.HOME) { scroll = Math.max(0, scroll + ddy); return true; }
                return true;
            }
            if ((key == 257 || key == 335 || key == 32) && focX >= 0 && !(page == Page.CHAT)) {
                Btn b = btnAt(focX, focY);
                if (b != null) { b.run.run(); focX = -1; return true; }
            }
            if (key == 259 && page != Page.HOME) { peer = ""; focX = -1; go(Page.HOME); return true; }
        }
        if (page == Page.HOME && Math.floorMod(PhonePrefs.menu, 3) != 2 && focX < 0) {
            if (key == 263) { changePage(-1); return true; }
            if (key == 262) { changePage(1); return true; }
        }
        if (page == Page.SNAKE) {
            int d = switch (key) { case 265, 87 -> 0; case 262, 68 -> 1; case 264, 83 -> 2; case 263, 65 -> 3; default -> -1; };
            if (d >= 0) { snakeDir(d); return true; }
        }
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
