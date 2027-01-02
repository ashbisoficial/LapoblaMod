package com.voranix.lapobla.shop;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.economy.Money;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * /estante precio monto — fija el precio del item que estas mirando (0 = no a la venta).
 * /cartel texto linea1|linea2|linea3 — escribe en el cartel que estas mirando.
 */
@Mod.EventBusSubscriber(modid = LaPobla.MODID)
public final class ShelfCommands {
    private ShelfCommands() {
    }

    private static BlockHitResult look(ServerPlayer p) {
        HitResult hr = p.pick(6.0, 0.0F, false);
        return hr instanceof BlockHitResult b && hr.getType() == HitResult.Type.BLOCK ? b : null;
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("estante")
                .then(Commands.literal("precio").then(Commands.argument("monto", LongArgumentType.longArg(0, 100_000_000L)).executes(ctx -> {
                    CommandSourceStack src = ctx.getSource();
                    long monto = LongArgumentType.getLong(ctx, "monto");
                    try {
                        ServerPlayer p = src.getPlayerOrException();
                        BlockHitResult b = look(p);
                        if (b != null && p.level().getBlockState(b.getBlockPos()).getBlock() instanceof ShelfBlock sb) {
                            BlockPos base = ShelfBlock.base(p.level().getBlockState(b.getBlockPos()), b.getBlockPos());
                            if (p.level().getBlockEntity(base) instanceof ShelfBE be) {
                                if (be.owner != null && !be.owner.equals(p.getUUID())) {
                                    src.sendFailure(Component.translatable("lapobla.shelf.notowner"));
                                    return 0;
                                }
                                Vec3 rel = b.getLocation().subtract(base.getX(), base.getY(), base.getZ());
                                int slot = ShelfBlock.slotAt(sb.type, p.level().getBlockState(base).getValue(ShelfBlock.FACING), rel);
                                if (be.items[slot].isEmpty()) {
                                    src.sendFailure(Component.translatable("lapobla.shelf.pointempty"));
                                    return 0;
                                }
                                be.prices[slot] = monto;
                                be.sync();
                                src.sendSuccess(() -> Component.translatable(monto > 0 ? "lapobla.shelf.price_set" : "lapobla.shelf.price_off",
                                        be.items[slot].getHoverName(), Money.pesos(monto)), false);
                                return 1;
                            }
                        }
                    } catch (Exception ignored) {
                    }
                    src.sendFailure(Component.translatable("lapobla.shelf.notlooking"));
                    return 0;
                })))
                .then(Commands.literal("infinito").requires(src -> src.hasPermission(2)).executes(ctx -> {
                    CommandSourceStack src = ctx.getSource();
                    try {
                        ServerPlayer p = src.getPlayerOrException();
                        BlockHitResult b = look(p);
                        if (b != null && p.level().getBlockState(b.getBlockPos()).getBlock() instanceof ShelfBlock) {
                            BlockPos base = ShelfBlock.base(p.level().getBlockState(b.getBlockPos()), b.getBlockPos());
                            if (p.level().getBlockEntity(base) instanceof ShelfBE be) {
                                be.infinite = !be.infinite;
                                be.sync();
                                boolean on = be.infinite;
                                src.sendSuccess(() -> Component.literal(on ? "Estante de tienda: stock infinito ACTIVADO." : "Estante de tienda: stock infinito desactivado."), false);
                                return 1;
                            }
                        }
                    } catch (Exception ignored) {
                    }
                    src.sendFailure(Component.translatable("lapobla.shelf.notlooking"));
                    return 0;
                })));
        event.getDispatcher().register(Commands.literal("cartel")
                .then(Commands.literal("texto").then(Commands.argument("texto", StringArgumentType.greedyString()).executes(ctx -> {
                    CommandSourceStack src = ctx.getSource();
                    try {
                        ServerPlayer p = src.getPlayerOrException();
                        BlockHitResult b = look(p);
                        if (b != null && p.level().getBlockEntity(b.getBlockPos()) instanceof SignBE be) {
                            if (be.owner != null && !be.owner.equals(p.getUUID())) {
                                src.sendFailure(Component.translatable("lapobla.shelf.notowner"));
                                return 0;
                            }
                            String[] parts = StringArgumentType.getString(ctx, "texto").split("\\|", -1);
                            for (int i = 0; i < 3; i++) be.lines[i] = i < parts.length ? parts[i].trim() : "";
                            be.sync();
                            src.sendSuccess(() -> Component.translatable("lapobla.sign.set"), false);
                            return 1;
                        }
                    } catch (Exception ignored) {
                    }
                    src.sendFailure(Component.translatable("lapobla.sign.notlooking"));
                    return 0;
                }))));
    }
}
