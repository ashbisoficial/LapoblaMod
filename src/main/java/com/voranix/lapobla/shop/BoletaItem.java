package com.voranix.lapobla.shop;

import com.voranix.lapobla.economy.Money;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Boleta de compra emitida por una caja registradora. */
public class BoletaItem extends Item {
    public BoletaItem(Properties p) {
        super(p);
    }

    public static ItemStack make(net.minecraft.world.item.Item item, String shop, long amount, String method, int folio, String date) {
        ItemStack s = new ItemStack(item);
        var t = s.getOrCreateTag();
        t.putString("shop", shop);
        t.putLong("amount", amount);
        t.putString("method", method);
        t.putInt("folio", folio);
        t.putString("date", date);
        return s;
    }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        if (!s.hasTag()) return;
        var t = s.getTag();
        tip.add(Component.translatable("lapobla.boleta.shop", t.getString("shop")).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("lapobla.boleta.total", Money.pesos(t.getLong("amount"))).withStyle(ChatFormatting.WHITE));
        tip.add(Component.translatable("lapobla.boleta.method", Component.translatable(t.getString("method").equals("card") ? "lapobla.shop.pay_card" : "lapobla.shop.pay_cash")).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("lapobla.boleta.folio", String.valueOf(t.getInt("folio"))).withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.literal(t.getString("date")).withStyle(ChatFormatting.DARK_GRAY));
    }
}
