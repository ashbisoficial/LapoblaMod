package com.voranix.lapobla.smartphone;

import com.voranix.lapobla.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Carcasa suelta: clic derecho con el telefono en la otra mano para ponersela. La carcasa anterior vuelve al inventario. */
public class CaseItem extends Item {
    public CaseItem(Properties p) {
        super(p);
    }

    public static ItemStack of(PhoneCase c) {
        ItemStack st = new ItemStack(ModItems.CASE.get());
        PhoneCase.apply(st, c);
        return st;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal("Carcasa " + PhoneCase.of(stack).label);
    }

    /** Pone la carcasa al telefono (en el servidor). */
    public static void apply(Level level, Player pl, ItemStack caseStack, ItemStack phone) {
        if (level.isClientSide) return;
        PhoneCase old = PhoneCase.of(phone), nw = PhoneCase.of(caseStack);
        PhoneCase.apply(phone, nw);
        if (!pl.getAbilities().instabuild) caseStack.shrink(1);
        if (old != PhoneCase.CLASICA && old != nw) {
            ItemStack back = of(old);
            if (!pl.getInventory().add(back)) pl.drop(back, false);
        }
        pl.displayClientMessage(Component.literal("Carcasa puesta: " + nw.label), true);
        level.playSound(null, pl.blockPosition(), SoundEvents.ARMOR_EQUIP_GENERIC, SoundSource.PLAYERS, 1f, 1.3f);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player pl, InteractionHand hand) {
        ItemStack mine = pl.getItemInHand(hand);
        ItemStack ph = pl.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!(ph.getItem() instanceof PhoneItem)) {
            if (!level.isClientSide) pl.displayClientMessage(Component.literal("Ten el teléfono en la otra mano para ponerle la carcasa."), true);
            return InteractionResultHolder.fail(mine);
        }
        apply(level, pl, mine, ph);
        return InteractionResultHolder.sidedSuccess(mine, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Clic derecho con el teléfono en la otra mano").withStyle(ChatFormatting.GRAY));
    }
}
