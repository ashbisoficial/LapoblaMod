package com.voranix.lapobla.phone;

import com.mikasrevs.newphone.integration.currency.PhoneCurrencyIntegration.Balance;
import com.mikasrevs.newphone.integration.currency.PhoneCurrencyIntegration.PriceQuote;
import com.mikasrevs.newphone.integration.currency.PhoneCurrencyIntegration.Snapshot;
import com.mikasrevs.newphone.integration.currency.PhoneCurrencyIntegration.TransferResult;
import com.mikasrevs.newphone.integration.currency.PhoneCurrencyIntegration.TransferStatus;
import com.mikasrevs.newphone.integration.currency.PhoneCurrencyIntegration.Unit;
import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.economy.BankData;
import com.voranix.lapobla.economy.Money;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;

/**
 * Conecta la app Banco de MRPhone con el banco de La Pobla. El saldo sigue viviendo solo en
 * {@link BankData}: el telefono, el cajero y /banco ven la misma cuenta.
 */
public final class PhoneBankBridge {
    private static final String CURRENCY = "pesos";
    private static final String PROVIDER = "Banco La Pobla";

    private PhoneBankBridge() {
    }

    public static Snapshot snapshot(ServerPlayer player) {
        if (player == null || player.server == null) {
            return new Snapshot(false, "ERROR", PROVIDER, "", List.of());
        }
        long balance = BankData.get(player.server).balance(player.getUUID());
        List<Unit> units = List.of(new Unit("$1", 1L), new Unit("$1.000", 1_000L), new Unit("$10.000", 10_000L));
        return new Snapshot(true, "OK", PROVIDER, player.getGameProfile().getName(),
                List.of(new Balance(CURRENCY, "Pesos", Money.format(balance), balance, units)), 1L, false);
    }

    public static TransferResult transfer(ServerPlayer sender, UUID targetId, String currencyId, long amount) {
        if (sender == null || sender.server == null || !sender.server.isSameThread() || targetId == null
                || targetId.equals(sender.getUUID()) || !CURRENCY.equals(currencyId) || amount <= 0) {
            return new TransferResult(TransferStatus.INVALID_AMOUNT, "");
        }
        BankData bank = BankData.get(sender.server);
        if (bank.balance(sender.getUUID()) < amount) {
            return new TransferResult(TransferStatus.INSUFFICIENT_FUNDS, "");
        }
        if (!bank.transfer(sender.getUUID(), targetId, amount)) {
            return new TransferResult(TransferStatus.FAILED, "");
        }
        LaPobla.LOGGER.info("[banco-telefono] {} -> {}: {}", sender.getGameProfile().getName(), targetId, amount);
        return new TransferResult(TransferStatus.SUCCESS, Money.format(amount));
    }

    public static PriceQuote quote(String currencyId, long amount) {
        boolean valid = CURRENCY.equals(currencyId) && amount > 0;
        return new PriceQuote(valid, valid ? "Pesos" : "", valid ? Money.format(amount) : "");
    }
}
