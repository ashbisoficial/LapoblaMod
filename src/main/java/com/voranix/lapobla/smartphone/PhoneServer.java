package com.voranix.lapobla.smartphone;

import com.voranix.lapobla.economy.BankData;
import com.voranix.lapobla.economy.BankOps;
import com.voranix.lapobla.economy.Cash;
import com.voranix.lapobla.economy.Money;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/** Logica del telefono en el servidor: cada accion del cliente termina devolviendo una foto completa del estado. */
@Mod.EventBusSubscriber(modid = com.voranix.lapobla.LaPobla.MODID)
public final class PhoneServer {
    private static final Map<UUID, Long> SOS_COOLDOWN = new HashMap<>();
    private static final int MAX_LISTINGS_PER_PLAYER = 6;
    private static final long MAX_PRICE = 100_000_000L;

    private static final Set<String> PREMIUM = Set.of("shop_buy", "sell", "buy", "unlist", "case_buy", "note_add", "note_del", "event_add", "event_del", "way_add", "way_del");

    private static CompoundTag withToast(CompoundTag t, String msg, boolean ok) {
        t.putString("toast", msg);
        t.putBoolean("toastOk", ok);
        return t;
    }

    private PhoneServer() {
    }

    /** Jugador -> id del telefono que desbloqueo (se borra al cerrar la pantalla, al bloquear o al salir). */
    private static final Map<UUID, String> UNLOCKED = new HashMap<>();
    /** Jugador -> {intentos fallidos, bloqueado hasta (ms)}. */
    private static final Map<UUID, long[]> FAILS = new HashMap<>();

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        UNLOCKED.remove(e.getEntity().getUUID());
        if (e.getEntity() instanceof ServerPlayer sp) endCall(sp.server, sp.getUUID(), "perdida");
    }

    // ---------- llamadas ----------
    private static final class Call {
        final UUID a, b; boolean video, active; final long start = System.currentTimeMillis(); long answered;
        final List<String[]> lines = new ArrayList<>();
        Call(UUID a, UUID b, boolean video) { this.a = a; this.b = b; this.video = video; }
        UUID other(UUID me) { return me.equals(a) ? b : a; }
    }
    private static final Map<UUID, Call> CALLS = new HashMap<>();
    private static final long RING_MS = 30_000L;

    private static final Map<UUID, Long> LAST_FRAME = new HashMap<>();

    /** Un cuadro de la videollamada: lo que ve el jugador, reenviado a quien esta al otro lado. */
    private static void callFrame(ServerPlayer p, CompoundTag a) {
        Call c = CALLS.get(p.getUUID());
        if (c == null || !c.active || !c.video) {
            CompoundTag off = new CompoundTag();
            off.putBoolean("_frame", true); off.putBoolean("off", true);
            PhoneNet.sendState(p, off);
            return;
        }
        long now = System.currentTimeMillis();
        Long last = LAST_FRAME.get(p.getUUID());
        if (last != null && now - last < 700) return;
        byte[] img = a.getByteArray("img");
        if (!PhotoStore.valid(img, PhotoStore.MAX_FRAME)) return;
        LAST_FRAME.put(p.getUUID(), now);
        ServerPlayer o = p.server.getPlayerList().getPlayer(c.other(p.getUUID()));
        if (o == null) return;
        CompoundTag t = new CompoundTag();
        t.putBoolean("_frame", true); t.putByteArray("data", img);
        PhoneNet.sendState(o, t);
    }

    private static boolean hasPhone(ServerPlayer p) {
        return p.getMainHandItem().getItem() instanceof PhoneItem || p.getOffhandItem().getItem() instanceof PhoneItem;
    }

    /** Empuja el estado a quien tiene el telefono en la mano y desbloqueado (o sin codigo). */
    private static void pushIfOpen(ServerPlayer p, PhoneData d) {
        if (p == null || !hasPhone(p)) return;
        ItemStack ph = p.getItemInHand(PhoneItem.holding(p));
        if (PhoneItem.hasLock(ph) && !PhoneItem.phoneId(ph).equals(UNLOCKED.get(p.getUUID()))) return;
        PhoneNet.sendState(p, state(p, d, ""));
    }

    private static void logCall(PhoneData d, UUID me, String other, String kind) {
        ListTag l = d.personal(me).getList("calls", Tag.TAG_COMPOUND);
        CompoundTag e = new CompoundTag();
        e.putString("a", other); e.putString("b", kind); e.putLong("t", System.currentTimeMillis());
        l.add(0, e);
        while (l.size() > 25) l.remove(l.size() - 1);
        d.personal(me).put("calls", l);
        d.setDirty();
    }

    /** Termina la llamada de este jugador. kind: "perdida" / "rechazada" / "terminada" (se registra distinto a cada lado). */
    private static void endCall(net.minecraft.server.MinecraftServer server, UUID me, String kind) {
        Call c = CALLS.get(me);
        if (c == null) return;
        CALLS.remove(c.a); CALLS.remove(c.b);
        PhoneData d = PhoneData.get(server);
        UUID other = c.other(me);
        boolean wasActive = c.active;
        boolean meCaller = me.equals(c.a);
        String secs = wasActive ? (" (" + ((System.currentTimeMillis() - c.answered) / 1000) + " s)") : "";
        logCall(d, c.a, d.nameOf(c.b), wasActive ? "saliente" + secs : (kind.equals("perdida") && meCaller ? "sin respuesta" : "saliente sin respuesta"));
        logCall(d, c.b, d.nameOf(c.a), wasActive ? "entrante" + secs : "perdida");
        ServerPlayer o = server.getPlayerList().getPlayer(other);
        if (o != null) {
            o.displayClientMessage(Component.literal(wasActive ? "Llamada terminada." : "Llamada no contestada."), true);
            pushIfOpen(o, d);
        }
        ServerPlayer m = server.getPlayerList().getPlayer(me);
        if (m != null) pushIfOpen(m, d);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || CALLS.isEmpty() || e.getServer().getTickCount() % 20 != 0) return;
        long now = System.currentTimeMillis();
        for (Call c : new HashSet<>(CALLS.values())) {
            if (c.active) continue;
            ServerPlayer callee = e.getServer().getPlayerList().getPlayer(c.b);
            if (now - c.start > RING_MS || callee == null) { endCall(e.getServer(), c.a, "perdida"); continue; }
            if (((now - c.start) / 1000) % 2 == 0) {
                callee.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.get(), SoundSource.PLAYERS, 1f, 1.5f);
                callee.displayClientMessage(Component.literal((c.video ? "Videollamada" : "Llamada") + " de " + PhoneData.get(e.getServer()).nameOf(c.a) + " - abre el teléfono").withStyle(ChatFormatting.GREEN), true);
            }
        }
    }

    private static CompoundTag lockedState(ItemStack ph) {
        CompoundTag t = new CompoundTag();
        t.putBoolean("locked", true);
        t.putString("lockType", PhoneItem.lockType(ph));
        t.putInt("lockLen", PhoneItem.lockLen(ph));
        t.putString("case", PhoneCase.of(ph).id);
        t.putString("model", PhoneModel.of(ph).id);
        return t;
    }

    /** true si se puede seguir; si el telefono esta bloqueado responde y devuelve false. */
    private static boolean gate(ServerPlayer p, PhoneData d, String action, CompoundTag a) {
        ItemStack ph = p.getItemInHand(PhoneItem.holding(p));
        if (action.equals("close")) { UNLOCKED.remove(p.getUUID()); return false; }
        if (!PhoneItem.hasLock(ph)) {
            if (action.equals("lock_set")) return true;
            PhoneNet.sendState(p, lockedState(ph));   // sin PIN: obligatorio crearlo antes de usar el telefono
            return false;
        }
        String id = PhoneItem.phoneId(ph);
        if (action.equals("relock")) { UNLOCKED.remove(p.getUUID()); PhoneNet.sendState(p, lockedState(ph)); return false; }
        if (id.equals(UNLOCKED.get(p.getUUID()))) return true;
        CompoundTag st = lockedState(ph);
        if (action.equals("unlock")) {
            long now = System.currentTimeMillis();
            long[] f = FAILS.computeIfAbsent(p.getUUID(), k -> new long[2]);
            if (f[1] > now) {
                PhoneNet.sendState(p, withToast(st, "Demasiados intentos. Espera " + ((f[1] - now) / 1000 + 1) + " s.", false));
            } else if (PhoneItem.checkCode(ph, a.getString("code"))) {
                f[0] = 0;
                UNLOCKED.put(p.getUUID(), id);
                PhoneNet.sendState(p, state(p, d, ""));
            } else {
                f[0]++;
                String msg = "Código incorrecto.";
                if (f[0] >= 5) { f[0] = 0; f[1] = now + 30_000L; msg = "Código incorrecto. Bloqueado por 30 s."; p.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1f, 1f); }
                PhoneNet.sendState(p, withToast(st, msg, false));
            }
            return false;
        }
        PhoneNet.sendState(p, st);
        return false;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            PhoneData pd = PhoneData.get(sp.server);
            pd.names.put(sp.getUUID(), sp.getGameProfile().getName());
            if (pd.welcomed.add(sp.getUUID())) {
                ItemStack basic = new ItemStack(com.voranix.lapobla.ModItems.PHONE.get());
                if (!sp.getInventory().add(basic)) sp.drop(basic, false);
                sp.sendSystemMessage(Component.literal("Recibiste un teléfono básico. Se mejora desde la app Mejorar.").withStyle(ChatFormatting.YELLOW));
            }
            pd.setDirty();
        }
    }


    /** Alerta SOS (telefono o poste). Devuelve el mensaje; empieza con "!" si no se pudo enviar. */
    public static String raiseSos(ServerPlayer p, String kindIn, String noteIn) {
        PhoneData d = PhoneData.get(p.server);
        long now = System.currentTimeMillis();
        if (now - SOS_COOLDOWN.getOrDefault(p.getUUID(), 0L) < 20_000L) return "!Espera unos segundos antes de otra alerta.";
        SOS_COOLDOWN.put(p.getUUID(), now);
        String kind = switch (kindIn) { case "ems" -> "ems"; case "bomberos" -> "bomberos"; default -> "policia"; };
        String label = switch (kind) { case "ems" -> "Ambulancia"; case "bomberos" -> "Bomberos"; default -> "Policía"; };
        String note = clean(noteIn, 120);
        int x = p.getBlockX(), y = p.getBlockY(), z = p.getBlockZ();
        d.alerts.add(new PhoneData.Alert(kind, p.getGameProfile().getName(), x, y, z, note, now));
        while (d.alerts.size() > PhoneData.MAX_ALERTS) d.alerts.remove(0);
        d.setDirty();
        int n = 0;
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
            if (o != p && (o.getTags().contains(kind) || isStaff(o))) {
                o.sendSystemMessage(Component.literal("[SOS " + label + "] " + p.getGameProfile().getName() + " en " + x + " " + y + " " + z
                        + (note.isEmpty() ? "" : ": " + note)).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                o.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.get(), SoundSource.PLAYERS, 1f, 0.8f);
                o.displayClientMessage(Component.literal("⚠ Nueva alerta de " + label + " — revisa el computador de despacho").withStyle(ChatFormatting.RED), true);
                n++;
            }
        }
        return n > 0 ? "Alerta enviada a " + n + " persona(s)." : "No hay unidades conectadas. La alerta quedó registrada.";
    }

    private static String clean(String s, int max) {
        if (s == null) return "";
        s = s.replaceAll("[\\p{Cntrl}&&[^\n]]", "").trim();
        return s.length() > max ? s.substring(0, max) : s;
    }

    private static boolean isStaff(ServerPlayer p) {
        return p.hasPermissions(2);
    }

    public static void handle(ServerPlayer p, String action, CompoundTag a) {
        if (action.startsWith("atm_")) { com.voranix.lapobla.atm.AtmServer.handle(p, action, a); return; }
        if (action.equals("call_frame")) { callFrame(p, a); return; }
        PhoneData d = PhoneData.get(p.server);
        d.names.put(p.getUUID(), p.getGameProfile().getName());
        if (!gate(p, d, action, a)) return;
        if (action.equals("photo_get")) {
            byte[] data = PhotoStore.get(p.server, a.getString("id"));
            if (data != null) {
                CompoundTag t = new CompoundTag();
                t.putBoolean("_photo", true); t.putString("id", a.getString("id")); t.putByteArray("data", data);
                PhoneNet.sendState(p, t);
            }
            return;
        }
        String toast = null;
        boolean ok = true;
        boolean full = PhoneItem.isFull(p.getItemInHand(PhoneItem.holding(p)));
        if (!full && PREMIUM.contains(action)) {
            PhoneNet.sendState(p, withToast(state(p, d, a.getString("peer")), "Esa app es del teléfono completo. Mejóralo en la app Mejorar.", false));
            return;
        }
        try {
            switch (action) {
                case "upgrade" -> {
                    ItemStack ph = p.getItemInHand(PhoneItem.holding(p));
                    if (full) { ok = false; toast = "Tu teléfono ya es completo."; }
                    else if (!BankData.get(p.server).withdraw(p.getUUID(), d.price("upgrade"))) { ok = false; toast = "Saldo insuficiente. Cuesta " + Money.pesos(d.price("upgrade")) + "."; }
                    else { PhoneItem.setFull(ph); toast = "Teléfono mejorado: ahora tiene todas las apps."; }
                }
                case "lock_set" -> {
                    ItemStack ph = p.getItemInHand(PhoneItem.holding(p));
                    String type = a.getString("type"), code = a.getString("code");
                    boolean valid = false;
                    if (type.equals("pin")) valid = code.matches("\\d{4,6}");
                    else if (type.equals("pattern") && code.matches("[0-8](-[0-8]){3,8}")) {
                        valid = new HashSet<>(Arrays.asList(code.split("-"))).size() == code.split("-").length;
                    }
                    if (!valid) { toast = "Código no válido."; ok = false; }
                    else {
                        String id = PhoneItem.phoneId(ph);
                        ph.getTag().putString(PhoneItem.LOCK_TYPE, type);
                        ph.getTag().putString(PhoneItem.LOCK_CODE, PhoneItem.hash(code, id));
                        ph.getTag().putInt(PhoneItem.LOCK_LEN, type.equals("pin") ? code.length() : 0);
                        UNLOCKED.put(p.getUUID(), id);
                        toast = type.equals("pin") ? "PIN guardado." : "Patrón guardado.";
                    }
                }
                case "phone_buy" -> {
                    PhoneModel m = PhoneModel.of(a.getString("model"));
                    long price = d.price(m.priceKey());
                    ItemStack cur = p.getItemInHand(PhoneItem.holding(p));
                    if (m == PhoneModel.LITE) { ok = false; toast = "Ese modelo no se vende."; }
                    else if (!BankData.get(p.server).withdraw(p.getUUID(), price)) { ok = false; toast = "Saldo insuficiente. Cuesta " + Money.pesos(price) + "."; }
                    else {
                        ItemStack ns = new ItemStack(com.voranix.lapobla.ModItems.PHONE.get());
                        PhoneCase.apply(ns, PhoneCase.of(cur));
                        PhoneModel.apply(ns, m);
                        PhoneItem.setFull(ns);
                        give(p, ns);
                        toast = "Compraste un " + m.label + ". Lo dejé en tu inventario.";
                    }
                }
                case "lock_clear" -> {
                    toast = "El PIN es obligatorio.";
                    ok = false;
                }
                case "deposit" -> {
                    var r = BankOps.deposit(p, a.getLong("amount") <= 0 ? -1 : a.getLong("amount"));
                    toast = r.message(); ok = r.ok();
                }
                case "withdraw" -> {
                    var r = BankOps.withdraw(p, a.getLong("amount"));
                    toast = r.message(); ok = r.ok();
                }
                case "transfer" -> {
                    Optional<UUID> to = d.findByName(a.getString("name"));
                    long amount = a.getLong("amount");
                    if (to.isEmpty()) { toast = "No conozco a ese jugador."; ok = false; }
                    else if (to.get().equals(p.getUUID())) { toast = "No puedes transferirte a ti mismo."; ok = false; }
                    else if (amount <= 0) { toast = "Ingresa un monto válido."; ok = false; }
                    else if (!BankData.get(p.server).transfer(p.getUUID(), to.get(), amount)) { toast = "Saldo insuficiente."; ok = false; }
                    else {
                        toast = "Transferiste " + Money.pesos(amount) + " a " + d.nameOf(to.get()) + ".";
                        ServerPlayer rec = p.server.getPlayerList().getPlayer(to.get());
                        if (rec != null) {
                            rec.sendSystemMessage(Component.literal("[Banco] " + p.getGameProfile().getName() + " te transfirió " + Money.pesos(amount) + ".").withStyle(ChatFormatting.GREEN));
                            rec.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1f, 1.2f);
                        }
                    }
                }
                case "contact_add" -> {
                    Optional<UUID> id = d.findByName(a.getString("name"));
                    if (id.isEmpty()) { toast = "No conozco a ese jugador (tiene que haber entrado al servidor)."; ok = false; }
                    else if (id.get().equals(p.getUUID())) { toast = "Ese eres tú."; ok = false; }
                    else {
                        var set = d.contacts.computeIfAbsent(p.getUUID(), k -> new LinkedHashSet<>());
                        if (set.size() >= 100) { toast = "Agenda llena."; ok = false; }
                        else { set.add(id.get()); d.setDirty(); toast = d.nameOf(id.get()) + " agregado."; }
                    }
                }
                case "contact_del" -> {
                    try {
                        var set = d.contacts.get(p.getUUID());
                        if (set != null) { set.remove(UUID.fromString(a.getString("id"))); d.setDirty(); }
                        toast = "Contacto eliminado.";
                    } catch (IllegalArgumentException e) { ok = false; toast = "Contacto inválido."; }
                }
                case "call_start" -> {
                    UUID to = uuid(a.getString("peer"));
                    ServerPlayer rec = to == null ? null : p.server.getPlayerList().getPlayer(to);
                    if (to == null || to.equals(p.getUUID())) { ok = false; toast = "Contacto inválido."; }
                    else if (rec == null) { ok = false; toast = "No está conectado."; }
                    else if (CALLS.containsKey(p.getUUID())) { ok = false; toast = "Ya estás en una llamada."; }
                    else if (CALLS.containsKey(to)) { ok = false; toast = "Está ocupado."; }
                    else {
                        Call c = new Call(p.getUUID(), to, a.getBoolean("video"));
                        CALLS.put(p.getUUID(), c); CALLS.put(to, c);
                        rec.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.get(), SoundSource.PLAYERS, 1f, 1.5f);
                        rec.displayClientMessage(Component.literal((c.video ? "Videollamada" : "Llamada") + " de " + p.getGameProfile().getName() + " - abre el teléfono").withStyle(ChatFormatting.GREEN), true);
                        rec.sendSystemMessage(Component.literal("[Teléfono] " + p.getGameProfile().getName() + " te está llamando.").withStyle(ChatFormatting.GREEN));
                        pushIfOpen(rec, d);
                    }
                }
                case "call_accept" -> {
                    Call c = CALLS.get(p.getUUID());
                    if (c != null && !c.active && c.b.equals(p.getUUID())) {
                        c.active = true; c.answered = System.currentTimeMillis();
                        pushIfOpen(p.server.getPlayerList().getPlayer(c.a), d);
                    }
                }
                case "call_end" -> { endCall(p.server, p.getUUID(), "terminada"); }
                case "call_video" -> {
                    Call c = CALLS.get(p.getUUID());
                    if (c != null) { c.video = a.getBoolean("on"); pushIfOpen(p.server.getPlayerList().getPlayer(c.other(p.getUUID())), d); }
                }
                case "call_line" -> {
                    Call c = CALLS.get(p.getUUID());
                    String text = clean(a.getString("text"), 100);
                    if (c != null && c.active && !text.isEmpty()) {
                        c.lines.add(new String[]{p.getUUID().toString(), text});
                        while (c.lines.size() > 12) c.lines.remove(0);
                        pushIfOpen(p.server.getPlayerList().getPlayer(c.other(p.getUUID())), d);
                    }
                }
                case "post_add" -> {
                    String text = clean(a.getString("text"), 200);
                    String img = a.contains("img") ? PhotoStore.put(p.server, a.getByteArray("img")) : "";
                    if (text.isEmpty() && img.isEmpty()) { ok = false; toast = "Escribe algo o agrega una foto."; }
                    else {
                        CompoundTag e = new CompoundTag();
                        e.putString("img", img);
                        e.putInt("id", d.nextId++); e.putString("uid", p.getUUID().toString()); e.putString("name", p.getGameProfile().getName());
                        e.putString("text", text); e.putLong("time", System.currentTimeMillis());
                        e.put("likes", new ListTag()); e.put("comments", new ListTag());
                        d.social.add(0, e);
                        while (d.social.size() > 60) d.social.remove(d.social.size() - 1);
                        d.setDirty(); toast = "Publicado.";
                    }
                }
                case "post_like" -> {
                    for (Tag t : d.social) {
                        CompoundTag e = (CompoundTag) t;
                        if (e.getInt("id") != a.getInt("id")) continue;
                        ListTag likes = e.getList("likes", Tag.TAG_STRING);
                        StringTag me = StringTag.valueOf(p.getUUID().toString());
                        if (!likes.remove(me)) likes.add(me);
                        e.put("likes", likes); d.setDirty();
                    }
                }
                case "post_comment" -> {
                    String text = clean(a.getString("text"), 120);
                    if (text.isEmpty()) { ok = false; toast = "Escribe algo."; }
                    else for (Tag t : d.social) {
                        CompoundTag e = (CompoundTag) t;
                        if (e.getInt("id") != a.getInt("id")) continue;
                        ListTag cs = e.getList("comments", Tag.TAG_COMPOUND);
                        if (cs.size() >= 30) { ok = false; toast = "Ya hay muchos comentarios."; break; }
                        CompoundTag c = new CompoundTag(); c.putString("n", p.getGameProfile().getName()); c.putString("t", text);
                        cs.add(c); e.put("comments", cs); d.setDirty(); toast = "Comentado.";
                    }
                }
                case "follow" -> {
                    String uid = a.getString("uid");
                    if (uid.equals(p.getUUID().toString())) return;
                    ListTag fl = d.personal(p.getUUID()).getList("follows", Tag.TAG_STRING);
                    StringTag u = StringTag.valueOf(uid);
                    boolean was = fl.remove(u);
                    if (!was) fl.add(u);
                    d.personal(p.getUUID()).put("follows", fl);
                    d.setDirty();
                    toast = was ? "Dejaste de seguir." : "Ahora sigues a esta cuenta.";
                }
                case "post_del" -> {
                    d.social.removeIf(t -> {
                        CompoundTag e = (CompoundTag) t;
                        return e.getInt("id") == a.getInt("id") && (e.getString("uid").equals(p.getUUID().toString()) || isStaff(p));
                    });
                    d.setDirty(); toast = "Eliminada.";
                }
                case "send" -> {
                    String text = clean(a.getString("text"), 240);
                    UUID to = uuid(a.getString("peer"));
                    if (a.contains("img")) {
                        String iid = PhotoStore.put(p.server, a.getByteArray("img"));
                        if (iid.isEmpty()) { ok = false; toast = "La foto no se pudo enviar."; text = ""; }
                        else { text = "[img:" + iid + "]" + text; toast = "Foto enviada."; }
                    }
                    if (to == null || text.isEmpty()) { ok = false; if (toast == null) toast = "Mensaje vacío."; }
                    else if (!d.names.containsKey(to)) { ok = false; toast = "Jugador desconocido."; }
                    else {
                        d.addMessage(p.getUUID(), to, text);
                        ServerPlayer rec = p.server.getPlayerList().getPlayer(to);
                        if (rec != null) {
                            rec.sendSystemMessage(Component.literal("[Mensaje] " + p.getGameProfile().getName() + ": " + (text.startsWith("[img:") ? "(foto) " + text.substring(text.indexOf(']') + 1) : text)).withStyle(ChatFormatting.AQUA));
                            rec.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.get(), SoundSource.PLAYERS, 0.8f, 1.4f);
                        }
                    }
                }
                case "sell" -> {
                    long price = a.getLong("price");
                    InteractionHand phoneHand = PhoneItem.holding(p);
                    InteractionHand other = phoneHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
                    ItemStack st = p.getItemInHand(other);
                    long mine = d.listings.values().stream().filter(l -> l.seller.equals(p.getUUID())).count();
                    if (price <= 0 || price > d.price("maxprice")) { ok = false; toast = "Precio inválido (1 a " + Money.pesos(d.price("maxprice")) + ")."; }
                    else if (st.isEmpty() || st.getItem() instanceof PhoneItem) { ok = false; toast = "Sostén en la otra mano el ítem que quieres vender."; }
                    else if (mine >= MAX_LISTINGS_PER_PLAYER) { ok = false; toast = "Máximo " + MAX_LISTINGS_PER_PLAYER + " publicaciones."; }
                    else {
                        PhoneData.Listing l = new PhoneData.Listing();
                        l.id = d.nextId++;
                        l.seller = p.getUUID();
                        l.sellerName = p.getGameProfile().getName();
                        l.stack = st.copy();
                        l.price = price;
                        d.listings.put(l.id, l);
                        p.setItemInHand(other, ItemStack.EMPTY);
                        d.setDirty();
                        toast = "Publicado por " + Money.pesos(price) + ".";
                    }
                }
                case "buy" -> {
                    PhoneData.Listing l = d.listings.get(a.getInt("id"));
                    if (l == null) { ok = false; toast = "Esa publicación ya no existe."; }
                    else if (l.seller.equals(p.getUUID())) { ok = false; toast = "Es tuya: usa Retirar."; }
                    else if (!BankData.get(p.server).withdraw(p.getUUID(), l.price)) { ok = false; toast = "Saldo insuficiente."; }
                    else {
                        long fee = l.price * d.price("feepct") / 100;
                        BankData.get(p.server).deposit(l.seller, l.price - fee);
                        d.listings.remove(l.id);
                        d.setDirty();
                        give(p, l.stack.copy());
                        toast = "Compraste " + l.stack.getHoverName().getString() + " por " + Money.pesos(l.price) + ".";
                        ServerPlayer seller = p.server.getPlayerList().getPlayer(l.seller);
                        if (seller != null) {
                            seller.sendSystemMessage(Component.literal("[Mercado] " + p.getGameProfile().getName() + " compró " + l.stack.getHoverName().getString() + " por " + Money.pesos(l.price) + ".").withStyle(ChatFormatting.GREEN));
                        }
                    }
                }
                case "unlist" -> {
                    PhoneData.Listing l = d.listings.get(a.getInt("id"));
                    if (l == null || (!l.seller.equals(p.getUUID()) && !isStaff(p))) { ok = false; toast = "No puedes retirar eso."; }
                    else {
                        d.listings.remove(l.id);
                        d.setDirty();
                        give(p, l.stack.copy());
                        toast = "Retiraste tu publicación.";
                    }
                }
                case "admin_set" -> {
                    String key = a.getString("key");
                    long v = a.getLong("value");
                    if (!isStaff(p)) { ok = false; toast = "Solo el staff."; }
                    else if (!PhoneData.DEFAULTS.containsKey(key) && !com.voranix.lapobla.shop.ShopPrices.has(key)) { ok = false; toast = "Precio desconocido."; }
                    else {
                        long max = key.equals("feepct") ? 50 : 1_000_000_000_000L;
                        long min = key.equals("maxprice") ? 1 : 0;
                        if (v < min || v > max) { ok = false; toast = "Valor fuera de rango (" + min + " a " + max + ")."; }
                        else { d.prices.put(key, v); d.setDirty(); toast = "Guardado."; }
                    }
                }
                case "admin_unit" -> {
                    if (!isStaff(p)) { ok = false; toast = "Solo el staff."; }
                    else {
                        var be = p.level().getBlockEntity(new net.minecraft.core.BlockPos(a.getInt("x"), a.getInt("y"), a.getInt("z")));
                        String mode = a.getString("mode");
                        if (be instanceof com.voranix.lapobla.shop.ShelfBE sh) {
                            if (mode.equals("price")) {
                                long v = Math.max(0, Math.min(1_000_000_000L, a.getLong("value")));
                                for (int i = 0; i < sh.items.length; i++) if (!sh.items[i].isEmpty()) sh.prices[i] = v;
                                sh.sync(); toast = "Precio aplicado a todo el estante.";
                            } else if (mode.equals("owner_clear")) {
                                sh.owner = null; sh.ownerName = ""; sh.sync(); toast = "Dueño quitado.";
                            } else { ok = false; toast = "Acción desconocida."; }
                        } else if (be instanceof com.voranix.lapobla.shop.SignBE sg) {
                            String[] parts = a.getString("text").split("\\|", -1);
                            for (int i = 0; i < 3; i++) sg.lines[i] = i < parts.length ? parts[i].trim().substring(0, Math.min(parts[i].trim().length(), 24)) : "";
                            sg.sync(); toast = "Cartel actualizado.";
                        } else { ok = false; toast = "Ya no existe."; }
                    }
                }
                case "shop_add" -> {
                    long price = a.getLong("price");
                    ItemStack st = p.getItemInHand(PhoneItem.holding(p) == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
                    if (!isStaff(p)) { ok = false; toast = "Solo el staff."; }
                    else if (price <= 0) { ok = false; toast = "Escribe un precio válido."; }
                    else if (st.isEmpty() || st.getItem() instanceof PhoneItem) { ok = false; toast = "Sostén en la otra mano el ítem del catálogo."; }
                    else if (d.shop.size() >= 60) { ok = false; toast = "Catálogo lleno."; }
                    else {
                        PhoneData.ShopItem it = new PhoneData.ShopItem();
                        it.id = d.nextId++; it.stack = st.copy(); it.price = price;
                        d.shop.put(it.id, it); d.setDirty();
                        toast = "Agregado al catálogo.";
                    }
                }
                case "shop_price" -> {
                    PhoneData.ShopItem it = d.shop.get(a.getInt("id"));
                    long price = a.getLong("price");
                    if (!isStaff(p)) { ok = false; toast = "Solo el staff."; }
                    else if (it == null || price <= 0) { ok = false; toast = "Ítem o precio inválido."; }
                    else { it.price = price; d.setDirty(); toast = "Precio actualizado."; }
                }
                case "shop_del" -> {
                    if (!isStaff(p)) { ok = false; toast = "Solo el staff."; }
                    else { d.shop.remove(a.getInt("id")); d.setDirty(); toast = "Quitado del catálogo."; }
                }
                case "shop_buy" -> {
                    PhoneData.ShopItem it = d.shop.get(a.getInt("id"));
                    if (it == null) { ok = false; toast = "Ese producto ya no está."; }
                    else if (!BankData.get(p.server).withdraw(p.getUUID(), it.price)) { ok = false; toast = "Saldo insuficiente."; }
                    else { give(p, it.stack.copy()); toast = "Compraste " + it.stack.getHoverName().getString() + " por " + Money.pesos(it.price) + "."; }
                }
                case "news_post" -> {
                    if (!isStaff(p)) { ok = false; toast = "Solo el staff publica noticias."; }
                    else {
                        String title = clean(a.getString("title"), 60), text = clean(a.getString("text"), 400), url = clean(a.getString("url"), 200);
                        if (title.isEmpty()) { ok = false; toast = "Falta el título."; }
                        else if (!url.isEmpty() && !(url.startsWith("https://") || url.startsWith("http://"))) { ok = false; toast = "El enlace debe empezar con https://"; }
                        else {
                            d.news.add(0, new PhoneData.News(d.nextId++, title, text, url, System.currentTimeMillis()));
                            while (d.news.size() > PhoneData.MAX_NEWS) d.news.remove(d.news.size() - 1);
                            d.setDirty();
                            toast = "Publicado.";
                            for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
                                o.sendSystemMessage(Component.literal("[Voranix] " + title).withStyle(ChatFormatting.GOLD));
                            }
                        }
                    }
                }
                case "news_del" -> {
                    if (!isStaff(p)) { ok = false; toast = "Solo el staff."; }
                    else { int id = a.getInt("id"); d.news.removeIf(n -> n.id() == id); d.setDirty(); toast = "Eliminada."; }
                }
                case "sos" -> {
                    String r = raiseSos(p, a.getString("kind"), a.getString("note"));
                    if (r.startsWith("!")) { ok = false; toast = r.substring(1); } else toast = r;
                }
                case "case_buy" -> {
                    PhoneCase c = PhoneCase.of(a.getString("id"));
                    long price = d.price("case_price");
                    if (!BankData.get(p.server).withdraw(p.getUUID(), price)) { ok = false; toast = "Saldo insuficiente. Cuesta " + Money.pesos(price) + "."; }
                    else { give(p, CaseItem.of(c)); toast = "Compraste la carcasa " + c.label + ". Úsala con el teléfono en la otra mano."; }
                }
                case "note_add" -> toast = addTo(d, p, "notes", clean(a.getString("a"), 40), clean(a.getString("b"), 300), 40);
                case "event_add" -> toast = addTo(d, p, "events", clean(a.getString("a"), 20), clean(a.getString("b"), 80), 60);
                case "way_add" -> {
                    CompoundTag e = new CompoundTag();
                    e.putString("n", clean(a.getString("a"), 30).isEmpty() ? "Punto" : clean(a.getString("a"), 30));
                    e.putInt("x", p.getBlockX()); e.putInt("y", p.getBlockY()); e.putInt("z", p.getBlockZ());
                    e.putString("dim", p.level().dimension().location().toString());
                    ListTag l = d.personal(p.getUUID()).getList("way", Tag.TAG_COMPOUND);
                    if (l.size() >= 40) { ok = false; toast = "Máximo 40 lugares."; }
                    else { l.add(e); d.personal(p.getUUID()).put("way", l); d.setDirty(); toast = "Lugar guardado."; }
                }
                case "note_del", "event_del", "way_del" -> {
                    String key = action.startsWith("note") ? "notes" : action.startsWith("event") ? "events" : "way";
                    ListTag l = d.personal(p.getUUID()).getList(key, Tag.TAG_COMPOUND);
                    int i = a.getInt("i");
                    if (i >= 0 && i < l.size()) { l.remove(i); d.personal(p.getUUID()).put(key, l); d.setDirty(); }
                    toast = "Eliminado.";
                }
                default -> { }
            }
        } catch (RuntimeException ex) {
            ok = false;
            toast = "Error del teléfono: " + ex.getClass().getSimpleName();
        }
        CompoundTag st = state(p, d, a.getString("peer"));
        if (toast != null) { st.putString("toast", toast); st.putBoolean("toastOk", ok); }
        PhoneNet.sendState(p, st);
    }

    private static String addTo(PhoneData d, ServerPlayer p, String key, String a, String b, int max) {
        if (a.isEmpty()) return "Falta el título.";
        ListTag l = d.personal(p.getUUID()).getList(key, Tag.TAG_COMPOUND);
        if (l.size() >= max) return "Lista llena.";
        CompoundTag e = new CompoundTag();
        e.putString("a", a); e.putString("b", b);
        l.add(e);
        d.personal(p.getUUID()).put(key, l);
        d.setDirty();
        return "Guardado.";
    }

    private static UUID uuid(String s) {
        try { return UUID.fromString(s); } catch (IllegalArgumentException e) { return null; }
    }

    private static void give(ServerPlayer p, ItemStack st) {
        if (!p.getInventory().add(st)) p.drop(st, false);
    }

    public static CompoundTag state(ServerPlayer p, PhoneData d, String peerStr) {
        CompoundTag t = new CompoundTag();
        UUID me = p.getUUID();
        t.putString("name", p.getGameProfile().getName());
        t.putBoolean("staff", isStaff(p));
        t.putLong("bal", BankData.get(p.server).balance(me));
        t.putLong("cash", Cash.count(p));
        InteractionHand h = PhoneItem.holding(p);
        t.putString("case", PhoneCase.of(p.getItemInHand(h)).id);
        t.putBoolean("full", PhoneItem.isFull(p.getItemInHand(h)));
        t.putLong("upgradePrice", d.price("upgrade"));
        t.putString("model", PhoneModel.of(p.getItemInHand(h)).id);
        t.putLong("casePrice", d.price("case_price"));
        ListTag models = new ListTag();
        for (PhoneModel m : PhoneModel.values()) {
            if (m == PhoneModel.LITE) continue;
            CompoundTag e = new CompoundTag();
            e.putString("id", m.id); e.putString("label", m.label); e.putLong("price", d.price(m.priceKey()));
            models.add(e);
        }
        t.put("models", models);
        t.putString("lockType", PhoneItem.hasLock(p.getItemInHand(h)) ? PhoneItem.lockType(p.getItemInHand(h)) : "");
        t.putInt("lockLen", PhoneItem.lockLen(p.getItemInHand(h)));
        if (isStaff(p)) {
            ListTag sp = new ListTag();
            for (var e : com.voranix.lapobla.shop.ShopPrices.ALL.entrySet()) {
                CompoundTag c = new CompoundTag();
                String lab = (String) e.getValue()[0];
                if (lab.startsWith("vend:")) {
                    String id = lab.substring(5);
                    net.minecraft.world.item.Item it = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(id.contains(":") ? id : "cocteleria:" + id));
                    lab = "Expendedora: " + (it == null ? id : new ItemStack(it).getHoverName().getString());
                } else if (lab.startsWith("plantilla:")) {
                    lab = "Plantilla: " + net.minecraft.network.chat.Component.translatable("lapobla.tattoo.name." + lab.substring(10)).getString();
                } else if (lab.startsWith("tattoo:")) {
                    lab = "Tatuaje: " + net.minecraft.network.chat.Component.translatable("lapobla.tattoo.name." + lab.substring(7)).getString();
                }
                c.putString("key", e.getKey()); c.putString("label", lab); c.putLong("price", d.price(e.getKey()));
                sp.add(c);
            }
            t.put("shopPrices", sp);
            ListTag units = new ListTag();
            java.util.List<net.minecraft.world.level.block.entity.BlockEntity> bes = new java.util.ArrayList<>();
            for (var be : com.voranix.lapobla.shop.ShopPrices.SHELVES)
                if (!be.isRemoved() && be.getLevel() == p.level()) bes.add(be);
            bes.sort(java.util.Comparator.comparingDouble(b -> b.getBlockPos().distSqr(p.blockPosition())));
            for (var be : bes) {
                if (units.size() >= 40) break;
                CompoundTag c = new CompoundTag();
                c.putInt("x", be.getBlockPos().getX()); c.putInt("y", be.getBlockPos().getY()); c.putInt("z", be.getBlockPos().getZ());
                c.putInt("dist", (int) Math.sqrt(be.getBlockPos().distSqr(p.blockPosition())));
                if (be instanceof com.voranix.lapobla.shop.ShelfBE sh) {
                    int n = 0; for (var it : sh.items) if (!it.isEmpty()) n++;
                    c.putString("kind", "shelf"); c.putString("info", (sh.ownerName.isEmpty() ? "sin dueño" : sh.ownerName) + " · " + n + " ítems");
                } else if (be instanceof com.voranix.lapobla.shop.SignBE sg) {
                    c.putString("kind", "sign"); c.putString("info", String.join(" | ", sg.lines));
                } else continue;
                units.add(c);
            }
            t.put("shopUnits", units);
        }
        t.putLong("maxprice", d.price("maxprice"));
        t.putLong("feepct", d.price("feepct"));
        t.putInt("x", p.getBlockX()); t.putInt("y", p.getBlockY()); t.putInt("z", p.getBlockZ());
        t.putString("dim", p.level().dimension().location().toString());

        ListTag online = new ListTag();
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) if (o != p) online.add(StringTag.valueOf(o.getGameProfile().getName()));
        t.put("online", online);

        ListTag contacts = new ListTag();
        for (UUID c : d.contacts.getOrDefault(me, new LinkedHashSet<>())) {
            CompoundTag e = new CompoundTag();
            e.putString("id", c.toString()); e.putString("name", d.nameOf(c));
            e.putBoolean("on", p.server.getPlayerList().getPlayer(c) != null);
            contacts.add(e);
        }
        t.put("contacts", contacts);

        // hilos: ultimo mensaje por interlocutor
        LinkedHashMap<UUID, PhoneData.Msg> last = new LinkedHashMap<>();
        for (PhoneData.Msg m : d.messages) {
            if (m.from().equals(me) || m.to().equals(me)) {
                UUID peer = m.from().equals(me) ? m.to() : m.from();
                last.remove(peer);
                last.put(peer, m);
            }
        }
        ListTag threads = new ListTag();
        List<Map.Entry<UUID, PhoneData.Msg>> es = new ArrayList<>(last.entrySet());
        Collections.reverse(es);
        for (var en : es) {
            CompoundTag e = new CompoundTag();
            e.putString("id", en.getKey().toString()); e.putString("name", d.nameOf(en.getKey()));
            e.putString("last", (en.getValue().from().equals(me) ? "Tú: " : "") + (en.getValue().text().startsWith("[img:") ? "Foto" : en.getValue().text()));
            e.putLong("time", en.getValue().time());
            threads.add(e);
        }
        t.put("threads", threads);

        UUID peer = uuid(peerStr);
        if (peer != null) {
            CompoundTag th = new CompoundTag();
            th.putString("id", peer.toString()); th.putString("name", d.nameOf(peer));
            ListTag ms = new ListTag();
            List<PhoneData.Msg> all = new ArrayList<>();
            for (PhoneData.Msg m : d.messages) {
                if ((m.from().equals(me) && m.to().equals(peer)) || (m.from().equals(peer) && m.to().equals(me))) all.add(m);
            }
            for (PhoneData.Msg m : all.subList(Math.max(0, all.size() - 40), all.size())) {
                CompoundTag e = new CompoundTag();
                e.putBoolean("me", m.from().equals(me)); e.putString("x", m.text()); e.putLong("time", m.time());
                ms.add(e);
            }
            th.put("msgs", ms);
            t.put("thread", th);
        }

        ListTag ls = new ListTag();
        int cnt = 0;
        List<PhoneData.Listing> rev = new ArrayList<>(d.listings.values());
        Collections.reverse(rev);
        for (PhoneData.Listing l : rev) {
            if (cnt++ >= 60) break;
            CompoundTag e = new CompoundTag();
            e.putInt("id", l.id); e.putString("seller", l.sellerName); e.putBoolean("mine", l.seller.equals(me));
            e.putLong("price", l.price); e.put("stack", l.stack.save(new CompoundTag()));
            ls.add(e);
        }
        t.put("listings", ls);

        ListTag nw = new ListTag();
        for (PhoneData.News n : d.news) {
            CompoundTag e = new CompoundTag();
            e.putInt("id", n.id()); e.putString("title", n.title()); e.putString("text", n.text()); e.putString("url", n.url()); e.putLong("time", n.time());
            nw.add(e);
        }
        t.put("news", nw);

        ListTag shop = new ListTag();
        for (PhoneData.ShopItem it : d.shop.values()) {
            CompoundTag e = new CompoundTag();
            e.putInt("id", it.id); e.putLong("price", it.price); e.put("stack", it.stack.save(new CompoundTag()));
            shop.add(e);
        }
        t.put("shop", shop);
        Call call = CALLS.get(me);
        if (call != null) {
            UUID o = call.other(me);
            CompoundTag c = new CompoundTag();
            c.putString("peer", o.toString()); c.putString("name", d.nameOf(o));
            c.putBoolean("video", call.video);
            c.putString("status", call.active ? "active" : (call.a.equals(me) ? "out" : "in"));
            c.putLong("secs", call.active ? (System.currentTimeMillis() - call.answered) / 1000 : (System.currentTimeMillis() - call.start) / 1000);
            ListTag ls2 = new ListTag();
            for (String[] ln : call.lines) {
                CompoundTag e = new CompoundTag(); e.putBoolean("me", ln[0].equals(me.toString())); e.putString("x", ln[1]); ls2.add(e);
            }
            c.put("lines", ls2);
            t.put("call", c);
        }
        t.put("calls", d.personal(me).getList("calls", Tag.TAG_COMPOUND));
        ListTag posts = new ListTag();
        ListTag myFollows = d.personal(me).getList("follows", Tag.TAG_STRING);
        t.putInt("nfollow", myFollows.size());
        for (int i = 0; i < Math.min(40, d.social.size()); i++) {
            CompoundTag e = d.social.getCompound(i);
            CompoundTag o = new CompoundTag();
            o.putInt("id", e.getInt("id")); o.putString("name", e.getString("name")); o.putString("text", e.getString("text"));
            o.putLong("time", e.getLong("time"));
            o.putString("img", e.getString("img"));
            ListTag likes = e.getList("likes", Tag.TAG_STRING);
            o.putInt("likes", likes.size());
            o.putBoolean("liked", likes.contains(StringTag.valueOf(me.toString())));
            o.putBoolean("mine", e.getString("uid").equals(me.toString()));
            o.putString("uid", e.getString("uid"));
            o.putBoolean("following", myFollows.contains(StringTag.valueOf(e.getString("uid"))));
            ListTag cs = e.getList("comments", Tag.TAG_COMPOUND);
            o.putInt("ccount", cs.size());
            ListTag lastC = new ListTag();
            for (int k = Math.max(0, cs.size() - 2); k < cs.size(); k++) lastC.add(cs.get(k));
            o.put("comments", lastC);
            posts.add(o);
        }
        t.put("posts", posts);
        CompoundTag pers = d.personal(me);
        t.put("notes", pers.getList("notes", Tag.TAG_COMPOUND));
        t.put("events", pers.getList("events", Tag.TAG_COMPOUND));
        t.put("way", pers.getList("way", Tag.TAG_COMPOUND));
        return t;
    }
}
