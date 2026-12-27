package com.voranix.lapobla.atm;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** Tarjeta bancaria: pertenece a un jugador y se usa en el cajero junto con su PIN. */
public class CardItem extends Item {
    public CardItem(Properties p) {
        super(p);
    }

    public static ItemStack make(ServerPlayer p) {
        ItemStack s = new ItemStack(com.voranix.lapobla.ModItems.CARD.get());
        s.getOrCreateTag().putString("owner", p.getUUID().toString());
        s.getTag().putString("name", p.getGameProfile().getName());
        return s;
    }

    public static boolean isOwnedBy(ItemStack s, UUID id) {
        return s.getItem() instanceof CardItem && s.hasTag() && s.getTag().getString("owner").equals(id.toString());
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        String n = s.hasTag() ? s.getTag().getString("name") : "";
        tip.add(Component.literal(n.isEmpty() ? "Sin titular" : "Titular: " + n).withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Úsala en un cajero con tu PIN.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
