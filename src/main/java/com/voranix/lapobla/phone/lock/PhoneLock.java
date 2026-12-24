package com.voranix.lapobla.phone.lock;

import com.voranix.lapobla.LaPobla;
import com.voranix.lapobla.phone.apps.AppsNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

/**
 * Cada telefono tiene dueño: el primero que lo usa. Si otro jugador intenta abrirlo, no se abre
 * MRPhone sino la pantalla de bloqueo de La Pobla.
 */
@Mod.EventBusSubscriber(modid = LaPobla.MODID)
public final class PhoneLock {
    private static final String OWNER = "LaPoblaOwner";
    private static final String OWNER_NAME = "LaPoblaOwnerName";

    private PhoneLock() {
    }

    public static boolean isPhone(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && "newphone".equals(id.getNamespace())
                && ("z_phone".equals(id.getPath()) || "iphone_duo".equals(id.getPath()));
    }

    public static UUID owner(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID(OWNER) ? tag.getUUID(OWNER) : null;
    }

    public static String ownerName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? "" : tag.getString(OWNER_NAME);
    }

    public static void claim(ItemStack stack, Player player) {
        stack.getOrCreateTag().putUUID(OWNER, player.getUUID());
        stack.getOrCreateTag().putString(OWNER_NAME, player.getGameProfile().getName());
    }

    public static void release(ItemStack stack) {
        stack.removeTagKey(OWNER);
        stack.removeTagKey(OWNER_NAME);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        if (!isPhone(stack)) {
            return;
        }
        Player player = event.getEntity();
        UUID owner = owner(stack);
        if (owner == null) {
            if (player instanceof ServerPlayer) {
                claim(stack, player);
                player.sendSystemMessage(Component.literal(
                        "Este teléfono ahora es tuyo. Ponle clave con /telefono clave 1234")
                        .withStyle(ChatFormatting.GREEN));
            }
            return;
        }
        if (owner.equals(player.getUUID())) {
            return;
        }
        event.setCancellationResult(InteractionResult.CONSUME);
        event.setCanceled(true);
        if (player instanceof ServerPlayer serverPlayer) {
            AppsNetwork.showLock(serverPlayer, ownerName(stack));
        }
    }
}
