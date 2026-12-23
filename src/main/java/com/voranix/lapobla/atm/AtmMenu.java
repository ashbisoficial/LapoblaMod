package com.voranix.lapobla.atm;

import com.voranix.lapobla.ModBlocks;
import com.voranix.lapobla.ModItems;
import com.voranix.lapobla.economy.BankData;
import com.voranix.lapobla.economy.BankOps;
import com.voranix.lapobla.economy.Cash;
import com.voranix.lapobla.economy.Coin;
import com.voranix.lapobla.economy.Money;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Pantalla del cajero. Es una ventana de cofre de 3 filas cuyos "botones" son items con nombre:
 * el servidor interpreta los clics, asi que el cliente solo necesita el mod por los bloques.
 * <pre>
 *   fila 1:  [ . . . . saldo . . . . ]
 *   fila 2:  [ . $1 $10 $100 $1.000 $10.000 $100.000 . . ]   (retirar)
 *   fila 3:  [ . depositar $100 / $1.000 / $10.000 . depositar todo . cerrar . ]
 * </pre>
 */
public class AtmMenu extends ChestMenu {
    private static final int SLOT_BALANCE = 4;
    private static final int[] WITHDRAW_SLOTS = {10, 11, 12, 13, 14, 15};
    private static final long[] WITHDRAW_AMOUNTS = {1, 10, 100, 1_000, 10_000, 100_000};
    private static final int[] DEPOSIT_SLOTS = {19, 20, 21};
    private static final long[] DEPOSIT_AMOUNTS = {100, 1_000, 10_000};
    private static final int SLOT_DEPOSIT_ALL = 23;
    private static final int SLOT_CLOSE = 25;
    private static final int SLOT_MODE = 16;

    /** false = retira monedas; true = retira billetes (1.000 a 20.000) y un fajo de 20.000. */
    private boolean billMode = false;

    private final ServerPlayer player;
    private final ServerLevel level;
    private final BlockPos pos;
    private final SimpleContainer buttons;

    public AtmMenu(int id, Inventory inventory, ServerLevel level, BlockPos lowerPos) {
        this(id, inventory, level, lowerPos, new SimpleContainer(27));
    }

    private AtmMenu(int id, Inventory inventory, ServerLevel level, BlockPos lowerPos, SimpleContainer buttons) {
        super(MenuType.GENERIC_9x3, id, inventory, buttons, 3);
        this.player = (ServerPlayer) inventory.player;
        this.level = level;
        this.pos = lowerPos;
        this.buttons = buttons;
        build();
    }

    // ----------------------------------------------------------------------------- botones

    private void build() {
        for (int i = 0; i < 27; i++) {
            buttons.setItem(i, named(Items.GRAY_STAINED_GLASS_PANE, " ", ChatFormatting.DARK_GRAY));
        }
        if (!billMode) {
            Coin[] coins = Coin.values();
            for (int i = 0; i < WITHDRAW_SLOTS.length; i++) {
                buttons.setItem(WITHDRAW_SLOTS[i], named(iconOf(coins[i]), "Retirar " + Money.pesos(WITHDRAW_AMOUNTS[i]),
                        ChatFormatting.GOLD, "Pasa saldo del banco a monedas."));
            }
        } else {
            for (int i = 0; i < Money.NOTE_VALUES.length; i++) {
                long v = Money.NOTE_VALUES[i];
                buttons.setItem(WITHDRAW_SLOTS[i], named(ModItems.NOTES.get(v).get(), "Retirar billete de " + Money.pesos(v),
                        ChatFormatting.GREEN, "Pasa saldo del banco a un billete."));
            }
            long v = Money.NOTE_VALUES[Money.NOTE_VALUES.length - 1];
            buttons.setItem(WITHDRAW_SLOTS[5], named(ModItems.BUNDLES.get(v).get(), "Retirar fajo de " + Money.pesos(v * 10),
                    ChatFormatting.GREEN, "10 billetes de " + Money.pesos(v) + "."));
        }
        buttons.setItem(SLOT_MODE, named(billMode ? Items.GOLD_NUGGET : Items.PAPER,
                billMode ? "Retirando en billetes (clic: cambiar a monedas)" : "Retirando en monedas (clic: cambiar a billetes)",
                ChatFormatting.YELLOW));
        for (int i = 0; i < DEPOSIT_SLOTS.length; i++) {
            buttons.setItem(DEPOSIT_SLOTS[i], named(Items.PAPER, "Depositar " + Money.pesos(DEPOSIT_AMOUNTS[i]),
                    ChatFormatting.GREEN, "Pasa efectivo al banco."));
        }
        buttons.setItem(SLOT_DEPOSIT_ALL, named(Items.EMERALD, "Depositar todo el efectivo", ChatFormatting.GREEN,
                "Incluye las monedas de tus billeteras."));
        buttons.setItem(SLOT_CLOSE, named(Items.BARRIER, "Cerrar", ChatFormatting.RED));
        refreshBalance();
    }

    private void refreshBalance() {
        long balance = BankData.get(player.server).balance(player.getUUID());
        buttons.setItem(SLOT_BALANCE, named(Items.WRITABLE_BOOK, "Saldo: " + Money.pesos(balance), ChatFormatting.AQUA,
                "Efectivo encima: " + Money.pesos(Cash.count(player))));
    }

    private static Item iconOf(Coin coin) {
        Item item = coin.item();
        return item != null ? item : Items.GOLD_NUGGET;
    }

    private static ItemStack named(Item item, String name, ChatFormatting color, String... lore) {
        ItemStack stack = new ItemStack(item);
        stack.setHoverName(Component.literal(name).setStyle(Style.EMPTY.withItalic(false).withColor(color)));
        if (lore.length > 0) {
            CompoundTag display = stack.getOrCreateTagElement("display");
            ListTag lines = new ListTag();
            for (String line : lore) {
                lines.add(StringTag.valueOf(Component.Serializer.toJson(
                        Component.literal(line).setStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GRAY)))));
            }
            display.put("Lore", lines);
        }
        return stack;
    }

    // ---------------------------------------------------------------------------- clics

    @Override
    public void clicked(int slotId, int button, ClickType type, Player clicker) {
        if (slotId >= 0 && slotId < 27) {
            if (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE) {
                handle(slotId);
            }
            return; // los botones nunca se pueden sacar ni mover
        }
        if (type == ClickType.QUICK_CRAFT || type == ClickType.QUICK_MOVE || type == ClickType.PICKUP_ALL) {
            return; // nada de meter items en el cajero
        }
        super.clicked(slotId, button, type, clicker);
    }

    private void handle(int slot) {
        BankOps.Result result = null;
        for (int i = 0; i < WITHDRAW_SLOTS.length; i++) {
            if (slot == WITHDRAW_SLOTS[i]) {
                if (!billMode) {
                    result = BankOps.withdraw(player, WITHDRAW_AMOUNTS[i]);
                } else if (i < Money.NOTE_VALUES.length) {
                    long v = Money.NOTE_VALUES[i];
                    result = BankOps.withdrawItem(player, ModItems.NOTES.get(v).get(), v, 1);
                } else {
                    long v = Money.NOTE_VALUES[Money.NOTE_VALUES.length - 1];
                    result = BankOps.withdrawItem(player, ModItems.BUNDLES.get(v).get(), v * 10, 1);
                }
                if (result.ok()) {
                    AtmBlock.startDispensing(level, pos);
                }
            }
        }
        if (slot == SLOT_MODE) {
            billMode = !billMode;
            build();
            return;
        }
        for (int i = 0; i < DEPOSIT_SLOTS.length; i++) {
            if (slot == DEPOSIT_SLOTS[i]) {
                result = BankOps.deposit(player, DEPOSIT_AMOUNTS[i]);
            }
        }
        if (slot == SLOT_DEPOSIT_ALL) {
            result = BankOps.deposit(player, -1L);
        }
        if (slot == SLOT_CLOSE) {
            player.closeContainer();
            return;
        }
        if (result != null) {
            player.displayClientMessage(Component.literal(result.message())
                    .withStyle(result.ok() ? ChatFormatting.GREEN : ChatFormatting.RED), true);
            refreshBalance();
        }
    }

    @Override
    public net.minecraft.world.item.ItemStack quickMoveStack(Player clicker, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player clicker) {
        return level.getBlockState(pos).is(ModBlocks.ATM.get())
                && clicker.distanceToSqr(Vec3.atCenterOf(pos)) <= 64.0;
    }
}
