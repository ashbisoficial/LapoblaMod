package com.voranix.lapobla.dispatch;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Walkie-talkie: clic derecho cambia de canal; se habla con /r <mensaje>. */
public class RadioItem extends Item {
    public static final String[] CH = {"General", "Policía", "Salud", "Bomberos"};
    public static final String[] TAG = {"", "policia", "ems", "bomberos"};

    public RadioItem() {
        super(new Item.Properties().stacksTo(1));
    }

    public static int channel(ItemStack s) {
        CompoundTag t = s.getTag();
        return t == null ? 0 : Math.floorMod(t.getInt("ch"), CH.length);
    }

    public static boolean canUse(ServerPlayer p, int ch) {
        return ch == 0 || p.getTags().contains(TAG[ch]) || p.hasPermissions(2);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(st);
        int ch = channel(st);
        for (int i = 1; i <= CH.length; i++) {
            int n = (ch + i) % CH.length;
            if (canUse((ServerPlayer) player, n)) { ch = n; break; }
        }
        st.getOrCreateTag().putInt("ch", ch);
        player.displayClientMessage(Component.literal("Radio en canal: " + CH[ch]).withStyle(ChatFormatting.GREEN), true);
        return InteractionResultHolder.consume(st);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Canal: " + CH[channel(stack)]).withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("Clic derecho: cambiar canal · /r <mensaje>: hablar").withStyle(ChatFormatting.GRAY));
    }
}
