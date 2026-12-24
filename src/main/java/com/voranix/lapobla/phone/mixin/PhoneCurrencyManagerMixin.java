package com.voranix.lapobla.phone.mixin;

import com.mikasrevs.newphone.integration.currency.PhoneCurrencyIntegration;
import com.voranix.lapobla.phone.PhoneBankBridge;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/** Sustituye el banco del telefono por el de La Pobla. Solo se aplica si MRPhone esta instalado. */
@Pseudo
@Mixin(targets = "com.mikasrevs.newphone.integration.currency.PhoneCurrencyManager", remap = false)
public abstract class PhoneCurrencyManagerMixin {

    @Inject(method = "snapshot", at = @At("HEAD"), cancellable = true, remap = false)
    private static void lapobla$snapshot(ServerPlayer player,
                                         CallbackInfoReturnable<PhoneCurrencyIntegration.Snapshot> cir) {
        cir.setReturnValue(PhoneBankBridge.snapshot(player));
    }

    @Inject(method = "transfer(Lnet/minecraft/server/level/ServerPlayer;Ljava/util/UUID;Ljava/lang/String;JLjava/lang/String;)"
            + "Lcom/mikasrevs/newphone/integration/currency/PhoneCurrencyIntegration$TransferResult;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void lapobla$transfer(ServerPlayer sender, UUID targetId, String currencyId, long amount,
                                         String requestId,
                                         CallbackInfoReturnable<PhoneCurrencyIntegration.TransferResult> cir) {
        cir.setReturnValue(PhoneBankBridge.transfer(sender, targetId, currencyId, amount));
    }

    @Inject(method = "quote", at = @At("HEAD"), cancellable = true, remap = false)
    private static void lapobla$quote(ServerPlayer player, String currencyId, long amount,
                                      CallbackInfoReturnable<PhoneCurrencyIntegration.PriceQuote> cir) {
        cir.setReturnValue(PhoneBankBridge.quote(currencyId, amount));
    }

    @Inject(method = "recover", at = @At("HEAD"), cancellable = true, remap = false)
    private static void lapobla$recover(MinecraftServer server, CallbackInfo ci) {
        ci.cancel(); // las transferencias de La Pobla son inmediatas: no hay pendientes que recuperar
    }
}
