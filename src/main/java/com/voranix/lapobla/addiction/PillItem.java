package com.voranix.lapobla.addiction;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.ChatFormatting;

import java.util.List;

/** Pastillas para manejar la dependencia: calmante, recuperacion y sustituto. */
public class PillItem extends Item {
    public enum Kind { CALM, RECOVERY, SUBSTITUTE }

    private final Kind kind;

    public PillItem(Kind kind) {
        super(new Item.Properties().stacksTo(16));
        this.kind = kind;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 16;
    }

    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        if (player.getCooldowns().isOnCooldown(this)) return net.minecraft.world.InteractionResultHolder.fail(player.getItemInHand(hand));
        return net.minecraft.world.item.ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer sp) {
            Addiction.pill(sp, kind);
            sp.getCooldowns().addCooldown(this, kind == Kind.RECOVERY ? 2400 : 1200);
        }
        if (!(entity instanceof net.minecraft.world.entity.player.Player pl && pl.getAbilities().instabuild)) stack.shrink(1);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        String k = kind == Kind.CALM ? "calm" : kind == Kind.RECOVERY ? "rec" : "sub";
        tip.add(Component.translatable("lapobla.pill." + k + ".tip").withStyle(ChatFormatting.GRAY));
    }
}
