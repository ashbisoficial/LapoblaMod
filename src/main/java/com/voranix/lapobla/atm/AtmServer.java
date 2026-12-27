package com.voranix.lapobla.atm;

import com.voranix.lapobla.ModBlocks;
import com.voranix.lapobla.ModItems;
import com.voranix.lapobla.economy.BankData;
import com.voranix.lapobla.economy.Cash;
import com.voranix.lapobla.economy.Money;
import com.voranix.lapobla.smartphone.PhoneNet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Logica del cajero con tarjeta y PIN. El servidor decide todo; la pantalla solo dibuja. */
public final class AtmServer {
    private AtmServer() {
    }

    private static final class Session {
        BlockPos pos;
        boolean card, authed;
        int fails;
        long lockUntil;
        java.util.List<ItemStack> pending = new java.util.ArrayList<>();
        long pendAmt;
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private static void addStacks(Session s, net.minecraft.world.item.Item item, long count) {
        while (count > 0) {
            int n = (int) Math.min(count, item.getMaxStackSize());
            s.pending.add(new ItemStack(item, n));
            count -= n;
        }
    }

    private static void collect(ServerPlayer p, Session s) {
        for (ItemStack st : s.pending) {
            if (!p.getInventory().add(st)) p.drop(st, false);
        }
        s.pending.clear();
        s.pendAmt = 0;
        p.containerMenu.broadcastChanges();
    }

    private static boolean hasCard(ServerPlayer p) {
        for (ItemStack s : p.getInventory().items) if (CardItem.isOwnedBy(s, p.getUUID())) return true;
        return CardItem.isOwnedBy(p.getOffhandItem(), p.getUUID());
    }

    private static CompoundTag state(ServerPlayer p, Session s, String toast, boolean ok) {
        BankData bank = BankData.get(p.server);
        CompoundTag t = new CompoundTag();
        t.putBoolean("_atm", true);
        String stage;
        if (s.pendAmt > 0) stage = "collect";
        else if (!s.card) stage = hasCard(p) ? "card" : "nocard";
        else if (!bank.hasPin(p.getUUID())) stage = "setpin";
        else if (!s.authed) stage = "pin";
        else stage = "menu";
        t.putString("stage", stage);
        t.putLong("pend", s.pendAmt);
        t.putLong("bal", bank.balance(p.getUUID()));
        t.putLong("cash", Cash.count(p));
        t.putString("name", p.getGameProfile().getName());
        t.putBoolean("authed", s.authed);
        long now = System.currentTimeMillis();
        t.putInt("lock", s.lockUntil > now ? (int) ((s.lockUntil - now) / 1000 + 1) : 0);
        if (toast != null) { t.putString("toast", toast); t.putBoolean("ok", ok); }
        return t;
    }

    private static void send(ServerPlayer p, Session s, String toast, boolean ok) {
        PhoneNet.sendState(p, state(p, s, toast, ok));
    }

    public static void handle(ServerPlayer p, String action, CompoundTag a) {
        if (action.equals("atm_open")) {
            BlockPos pos = new BlockPos(a.getInt("x"), a.getInt("y"), a.getInt("z"));
            ServerLevel lv = p.serverLevel();
            if (!lv.getBlockState(pos).is(ModBlocks.ATM.get()) || p.distanceToSqr(Vec3.atCenterOf(pos)) > 64) return;
            Session s = new Session();
            s.pos = pos;
            SESSIONS.put(p.getUUID(), s);
            send(p, s, null, true);
            return;
        }
        Session s = SESSIONS.get(p.getUUID());
        if (s == null) return;
        ServerLevel lv = p.serverLevel();
        if (!lv.getBlockState(s.pos).is(ModBlocks.ATM.get()) || p.distanceToSqr(Vec3.atCenterOf(s.pos)) > 64) {
            SESSIONS.remove(p.getUUID());
            return;
        }
        BankData bank = BankData.get(p.server);
        String toast = null;
        boolean ok = true;
        switch (action) {
            case "atm_close" -> { collect(p, s); SESSIONS.remove(p.getUUID()); return; }
            case "atm_sync" -> { if (s.pendAmt > 0) AtmBlock.startDispensing(lv, s.pos); }
            case "atm_collect" -> {
                if (s.pendAmt > 0) { toast = "Recogiste " + Money.pesos(s.pendAmt) + "."; collect(p, s); lv.playSound(null, s.pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8f, 1.1f); }
            }
            case "atm_card_give" -> {
                if (hasCard(p)) { toast = "Ya tienes tu tarjeta."; ok = false; }
                else {
                    ItemStack c = CardItem.make(p);
                    if (!p.getInventory().add(c)) p.drop(c, false);
                    toast = "Tarjeta entregada.";
                }
            }
            case "atm_insert" -> {
                if (!hasCard(p)) { toast = "No encuentro tu tarjeta."; ok = false; }
                else { s.card = true; s.authed = false; lv.playSound(null, s.pos, SoundEvents.UI_BUTTON_CLICK.get(), SoundSource.BLOCKS, 1f, 1.4f); }
            }
            case "atm_eject" -> { s.card = false; s.authed = false; }
            case "atm_setpin" -> {
                String pin = a.getString("pin");
                if (!s.card || !(s.authed || !bank.hasPin(p.getUUID()))) return;
                if (!pin.matches("\\d{4}")) { toast = "El PIN debe tener 4 dígitos."; ok = false; }
                else { bank.setPin(p.getUUID(), pin); s.authed = true; toast = "PIN guardado."; }
            }
            case "atm_pin" -> {
                long now = System.currentTimeMillis();
                if (!s.card) return;
                if (s.lockUntil > now) { toast = "Espera " + ((s.lockUntil - now) / 1000 + 1) + " s."; ok = false; }
                else if (bank.checkPin(p.getUUID(), a.getString("pin"))) { s.authed = true; s.fails = 0; }
                else {
                    s.fails++;
                    toast = "PIN incorrecto. Intento " + s.fails + " de 3.";
                    ok = false;
                    p.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1f, 1f);
                    if (s.fails >= 3) { s.fails = 0; s.lockUntil = now + 30_000L; toast = "Tarjeta bloqueada por 30 s."; }
                }
            }
            case "atm_deposit" -> {
                if (!s.authed || s.pendAmt > 0) return;
                var r = com.voranix.lapobla.economy.BankOps.deposit(p, a.getLong("amount"));
                toast = r.message(); ok = r.ok();
                if (ok) lv.playSound(null, s.pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8f, 1.5f);
            }
            case "atm_withdraw" -> {
                if (!s.authed || s.pendAmt > 0) return;
                long amt = a.getLong("amount");
                if (amt <= 0) { toast = "Ingresa un monto."; ok = false; }
                else if (!bank.withdraw(p.getUUID(), amt)) { toast = "Saldo insuficiente."; ok = false; }
                else {
                    long left = amt;
                    if (a.getBoolean("notes")) {
                        for (int i = Money.NOTE_VALUES.length - 1; i >= 0; i--) {
                            long v = Money.NOTE_VALUES[i];
                            long n = left / v;
                            left %= v;
                            addStacks(s, ModItems.NOTES.get(v).get(), n);
                        }
                    }
                    for (com.voranix.lapobla.economy.Coin coin : com.voranix.lapobla.economy.Coin.DESCENDING) {
                        if (coin.item() == null) continue;
                        long n = left / coin.units();
                        left %= coin.units();
                        addStacks(s, coin.item(), n);
                    }
                    s.pendAmt = amt;
                    toast = "Retira tu efectivo de la bandeja.";
                    AtmBlock.startDispensing(lv, s.pos);
                }
            }
            default -> { return; }
        }
        send(p, s, toast, ok);
    }
}
