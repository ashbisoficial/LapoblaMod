package com.voranix.lapobla.wallet;

import com.voranix.lapobla.economy.Money;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import javax.annotation.Nullable;

import java.util.List;

/**
 * Billetera: un item que guarda hasta 9 espacios de monedas. Clic derecho para abrirla. Es dinero
 * fisico: si te la roban o la pierdes, se va con las monedas adentro. El banco la cuenta como
 * efectivo al depositar y cobra de ella cuando no alcanzan las monedas sueltas.
 */
public class WalletItem extends Item {
    public WalletItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> new WalletMenu(id, inventory, stack),
                    Component.translatable("item.lapobla.billetera")));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Contiene: " + Money.format(Wallet.value(stack))).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Clic derecho para abrir").withStyle(ChatFormatting.DARK_GRAY));
    }
}
