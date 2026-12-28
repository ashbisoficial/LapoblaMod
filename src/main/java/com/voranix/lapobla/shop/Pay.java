package com.voranix.lapobla.shop;

import com.voranix.lapobla.atm.CardItem;
import com.voranix.lapobla.economy.BankData;
import com.voranix.lapobla.economy.Cash;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** Cobro en comercios: tarjeta sin contacto (hasta el limite, sin PIN) o efectivo. */
public final class Pay {
    /** Maximo por compra sin contacto; sobre eso se paga en efectivo o con el cajero. */
    public static final long CONTACTLESS_LIMIT = 30_000L;

    private Pay() {
    }

    private static boolean holdsCard(ServerPlayer p) {
        return CardItem.isOwnedBy(p.getMainHandItem(), p.getUUID()) || CardItem.isOwnedBy(p.getOffhandItem(), p.getUUID());
    }

    /** Cobra {@code amount}. Devuelve "card", "cash" o null si no pudo. {@code payee} null = el sistema (sin destinatario). */
    public static String charge(ServerPlayer p, long amount, UUID payee) {
        BankData bank = BankData.get(p.server);
        if (holdsCard(p) && amount <= CONTACTLESS_LIMIT && bank.balance(p.getUUID()) >= amount) {
            boolean ok = payee != null ? bank.transfer(p.getUUID(), payee, amount) : bank.withdraw(p.getUUID(), amount);
            if (ok) return "card";
        }
        if (Cash.count(p) >= amount && Cash.pay(p, amount)) {
            if (payee != null) bank.deposit(payee, amount);
            return "cash";
        }
        return null;
    }
}
