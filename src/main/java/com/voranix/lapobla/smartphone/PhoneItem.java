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
    public static final String TIER_TAG = "LaPoblaFull";
    /** Precio de mejorar el telefono basico al completo (en pesos del banco). */
    public static final long UPGRADE_PRICE = 50_000L;

    public static final String LOCK_TYPE = "LaPoblaLockType", LOCK_CODE = "LaPoblaLockCode", LOCK_LEN = "LaPoblaLockLen", ID_TAG = "LaPoblaId";

    public static String lockType(ItemStack s) {
        return s.hasTag() ? s.getTag().getString(LOCK_TYPE) : "";
    }

    public static boolean hasLock(ItemStack s) {
        return !lockType(s).isEmpty() && s.getTag().getString(LOCK_CODE).length() > 0;
    }

    public static int lockLen(ItemStack s) {
        return s.hasTag() ? s.getTag().getInt(LOCK_LEN) : 0;
    }

    public static String phoneId(ItemStack s) {
        net.minecraft.nbt.CompoundTag t = s.getOrCreateTag();
        if (!t.contains(ID_TAG)) t.putString(ID_TAG, java.util.UUID.randomUUID().toString());
        return t.getString(ID_TAG);
    }

    public static String hash(String code, String id) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] b = md.digest((id + "|" + code).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte x : b) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Exception e) {
            return id + code;
        }
    }

    public static boolean checkCode(ItemStack s, String code) {
        return hasLock(s) && hash(code, phoneId(s)).equals(s.getTag().getString(LOCK_CODE));
    }

    public static boolean isFull(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(TIER_TAG);
    }

    public static void setFull(ItemStack stack) {
        stack.getOrCreateTag().putBoolean(TIER_TAG, true);
    }

    public PhoneItem(Properties properties) {
        super(properties);
    }

    /** Mano que sostiene un telefono (principal si lo tiene, si no la secundaria). */
    public static InteractionHand holding(Player p) {
        return p.getMainHandItem().getItem() instanceof PhoneItem ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        // si la otra mano tiene una carcasa, se la pone al telefono (si no, la mano principal abriria el telefono primero)
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (other.getItem() instanceof CaseItem) {
            CaseItem.apply(level, player, other, player.getItemInHand(hand));
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.voranix.lapobla.smartphone.client.ClientPhone.open());
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(isFull(stack) ? "Teléfono completo" : "Teléfono básico").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("Modelo: " + PhoneModel.of(stack).label).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Carcasa: " + PhoneCase.of(stack).label).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Clic derecho para usar").withStyle(ChatFormatting.DARK_GRAY));
    }
}
