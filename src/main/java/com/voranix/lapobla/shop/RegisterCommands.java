package com.voranix.lapobla.shop;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.economy.Money;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** /caja cobrar monto | resumen | cerrar — actuan sobre la caja registradora tuya que estás mirando. */
@Mod.EventBusSubscriber(modid = LaPobla.MODID)
public final class RegisterCommands {
    private RegisterCommands() {
    }

    private static CashRegisterBE target(CommandSourceStack src) {
        try {
            ServerPlayer p = src.getPlayerOrException();
            HitResult hr = p.pick(6.0, 0.0F, false);
            if (hr instanceof BlockHitResult bhr && p.level().getBlockEntity(bhr.getBlockPos()) instanceof CashRegisterBE be) {
                if (be.owner != null && !be.owner.equals(p.getUUID())) {
                    src.sendFailure(Component.translatable("lapobla.reg.notowner"));
                    return null;
                }
                return be;
            }
            src.sendFailure(Component.translatable("lapobla.reg.notlooking"));
        } catch (Exception e) {
            src.sendFailure(Component.translatable("lapobla.reg.notlooking"));
        }
        return null;
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("caja")
                .then(Commands.literal("cobrar").then(Commands.argument("monto", LongArgumentType.longArg(1, 100_000_000L)).executes(ctx -> {
                    CashRegisterBE be = target(ctx.getSource());
                    if (be == null) return 0;
                    be.pending = LongArgumentType.getLong(ctx, "monto"); be.sync();
                    be.setChanged();
                    ctx.getSource().sendSuccess(() -> Component.translatable("lapobla.reg.charge_set", Money.pesos(be.pending)), false);
                    return 1;
                })))
                .then(Commands.literal("resumen").executes(ctx -> {
                    CashRegisterBE be = target(ctx.getSource());
                    if (be == null) return 0;
                    ctx.getSource().sendSuccess(() -> Component.translatable("lapobla.reg.summary", be.ownerName, String.valueOf(be.sales), Money.pesos(be.total), Money.pesos(be.pending)), false);
                    return 1;
                }))
                .then(Commands.literal("cerrar").executes(ctx -> {
                    CashRegisterBE be = target(ctx.getSource());
                    if (be == null) return 0;
                    int s = be.sales;
                    long t = be.total;
                    be.sales = 0;
                    be.total = 0;
                    be.pending = 0; be.sync();
                    be.setChanged();
                    ctx.getSource().sendSuccess(() -> Component.translatable("lapobla.reg.closed", String.valueOf(s), Money.pesos(t)), false);
                    return 1;
                })));
    }
}
