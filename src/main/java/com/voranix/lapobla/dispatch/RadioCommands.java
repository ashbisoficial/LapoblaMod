package com.voranix.lapobla.dispatch;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LaPobla.MODID)
public final class RadioCommands {
    private RadioCommands() {
    }

    /** Canal de la primera radio que lleva el jugador, o -1. */
    static int channelOf(ServerPlayer p) {
        for (ItemStack s : p.getInventory().items) if (s.is(ModItems.RADIO.get())) return RadioItem.channel(s);
        for (ItemStack s : p.getInventory().offhand) if (s.is(ModItems.RADIO.get())) return RadioItem.channel(s);
        return -1;
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("r").then(Commands.argument("mensaje", StringArgumentType.greedyString()).executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            int ch = channelOf(p);
            if (ch < 0) { ctx.getSource().sendFailure(Component.literal("Necesitas una radio en el inventario.")); return 0; }
            if (!RadioItem.canUse(p, ch)) { ctx.getSource().sendFailure(Component.literal("No tienes acceso a ese canal.")); return 0; }
            String msg = StringArgumentType.getString(ctx, "mensaje");
            if (msg.length() > 200) msg = msg.substring(0, 200);
            Component line = Component.literal("[Radio " + RadioItem.CH[ch] + "] ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(p.getGameProfile().getName() + ": ").withStyle(ChatFormatting.YELLOW)).append(Component.literal(msg).withStyle(ChatFormatting.WHITE));
            int n = 0;
            for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
                if (channelOf(o) == ch && RadioItem.canUse(o, ch)) {
                    o.sendSystemMessage(line);
                    if (o != p) o.playNotifySound(SoundEvents.UI_BUTTON_CLICK.get(), SoundSource.PLAYERS, 0.7F, 0.6F);
                    n++;
                }
            }
            return n;
        })));
    }
}
