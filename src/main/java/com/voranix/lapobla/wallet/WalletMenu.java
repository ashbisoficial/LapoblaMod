package com.voranix.lapobla.wallet;

import com.voranix.lapobla.cash.CashItems;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Ventana de la billetera: una fila de 9 espacios que solo aceptan monedas. Usa la ventana de cofre
 * de Minecraft, asi que no necesita nada especial en el cliente. Lo que se guarda se escribe en el
 * propio item en cada cambio.
 */
public class WalletMenu extends ChestMenu {
    private final ItemStack wallet;
    private final SimpleContainer container;

    public WalletMenu(int id, Inventory inventory, ItemStack wallet) {
        this(id, inventory, wallet, Wallet.read(wallet));
    }

    private WalletMenu(int id, Inventory inventory, ItemStack wallet, SimpleContainer container) {
        super(MenuType.GENERIC_9x1, id, inventory, container, 1);
        this.wallet = wallet;
        this.container = container;
        container.addListener(changed -> Wallet.write(wallet, container));
    }

    /** La billetera guarda monedas y billetes sueltos (no fajos: esos se dejan en una superficie). */
    private static boolean isCoin(ItemStack stack) {
        return CashItems.valueOf(stack) > 0 && !stack.getDescriptionId().contains("fajo_");
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        if (type == ClickType.QUICK_CRAFT) {
            return; // arrastrar items sobre varios espacios: no permitido, evita colar items que no son monedas
        }
        if (slotId >= 0 && slotId < this.slots.size()) {
            Slot slot = this.slots.get(slotId);
            if (slot.getItem() == wallet) {
                return; // no se puede mover la billetera que esta abierta
            }
            boolean inWallet = slotId < Wallet.SLOTS;
            if (type == ClickType.SWAP) {
                ItemStack other = button == 40
                        ? player.getInventory().offhand.get(0)
                        : (button >= 0 && button < 9 ? player.getInventory().getItem(button) : ItemStack.EMPTY);
                if (other == wallet) {
                    return;
                }
                if (inWallet && !other.isEmpty() && !isCoin(other)) {
                    return;
                }
            } else if (inWallet && type == ClickType.PICKUP && !getCarried().isEmpty() && !isCoin(getCarried())) {
                return;
            } else if (!inWallet && type == ClickType.QUICK_MOVE && !isCoin(slot.getItem())) {
                return;
            }
        }
        super.clicked(slotId, button, type, player);
    }

    @Override
    public boolean stillValid(Player player) {
        Inventory inventory = player.getInventory();
        for (ItemStack stack : inventory.items) {
            if (stack == wallet) {
                return true;
            }
        }
        return inventory.offhand.get(0) == wallet;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        Wallet.write(wallet, container);
    }
}
