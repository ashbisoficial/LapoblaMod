package com.voranix.lapobla.shop;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.voranix.lapobla.LaPobla;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** /cabina &lt;jugador&gt; &lt;mensaje&gt;: llamada desde una cabina, anonima; requiere ficha pagada. */
@Mod.EventBusSubscriber(modid = LaPobla.MODID)
public final class BoothCommands {
    private BoothCommands() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("cabina").then(Commands.argument("jugador", EntityArgument.player())
                .then(Commands.argument("mensaje", StringArgumentType.greedyString()).executes(ctx -> {
                    ServerPlayer from = ctx.getSource().getPlayerOrException();
                    ServerPlayer to = EntityArgument.getPlayer(ctx, "jugador");
                    long now = from.serverLevel().getGameTime();
                    if (PhoneBoothBlock.TOKENS.getOrDefault(from.getUUID(), 0L) <= now) {
                        ctx.getSource().sendFailure(Component.literal("Necesitas pagar la ficha en una cabina telefónica."));
                        return 0;
                    }
                    PhoneBoothBlock.TOKENS.remove(from.getUUID());
                    String msg = StringArgumentType.getString(ctx, "mensaje");
                    if (msg.length() > 200) msg = msg.substring(0, 200);
                    to.sendSystemMessage(Component.literal("☎ Llamada de cabina telefónica (" + from.getBlockX() + ", " + from.getBlockZ() + "): " + msg).withStyle(ChatFormatting.AQUA));
                    to.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.get(), SoundSource.PLAYERS, 1F, 1.4F);
                    ctx.getSource().sendSuccess(() -> Component.literal("Llamada enviada."), false);
                    return 1;
                }))));
    }
}
