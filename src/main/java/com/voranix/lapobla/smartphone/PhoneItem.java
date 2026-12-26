package com.voranix.lapobla.smartphone;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;
import java.util.List;

/** Telefono de La Pobla. Clic derecho abre la pantalla; la carcasa se guarda en el NBT del item. */
public class PhoneItem extends Item {
    public PhoneItem(Properties properties) {
        super(properties);
    }

    /** Mano que sostiene un telefono (principal si lo tiene, si no la secundaria). */
    public static InteractionHand holding(Player p) {
        return p.getMainHandItem().getItem() instanceof PhoneItem ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.voranix.lapobla.smartphone.client.ClientPhone.open());
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Carcasa: " + PhoneCase.of(stack).label).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Clic derecho para usar").withStyle(ChatFormatting.DARK_GRAY));
    }
}
