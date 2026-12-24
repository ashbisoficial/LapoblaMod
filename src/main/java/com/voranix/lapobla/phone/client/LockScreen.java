package com.voranix.lapobla.phone.client;

import com.voranix.lapobla.economy.BankData;
import com.voranix.lapobla.economy.Money;
import com.voranix.lapobla.phone.apps.AppsNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Pantalla de un telefono ajeno: pide la clave del dueño; con ella muestra su cuenta, solo lectura. */
public class LockScreen extends Screen {
    private static final int W = 160;
    private static final int H = 220;
    private AppsNetwork.Locked state;
    private EditBox key;

    private LockScreen(AppsNetwork.Locked state) {
        super(Component.literal("Teléfono bloqueado"));
        this.state = state;
    }

    public static void receive(AppsNetwork.Locked locked) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof LockScreen screen) {
            screen.state = locked;
            screen.rebuildWidgets();
        } else {
            mc.setScreen(new LockScreen(locked));
        }
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return Math.max(2, (height - H) / 2);
    }

    @Override
    protected void init() {
        int x = left();
        int y = top();
        if (!state.open()) {
            key = new EditBox(font, x + 30, y + 90, 100, 20, Component.literal("Clave"));
            key.setMaxLength(8);
            key.setFilter(text -> text.matches("[0-9]*"));
            key.setFormatter((text, cursor) -> Component.literal("*".repeat(text.length())).getVisualOrderText());
            addRenderableWidget(key);
            setInitialFocus(key);
            addRenderableWidget(Button.builder(Component.literal("Desbloquear"),
                    b -> AppsNetwork.unlock(key.getValue())).bounds(x + 30, y + 116, 100, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> onClose())
                .bounds(x + 8, y + H - 28, 144, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int x = left();
        int y = top();
        g.fill(x + 2, y, x + W - 2, y + H, 0xFF26344E);
        g.fill(x, y + 2, x + W, y + H - 2, 0xFF26344E);
        g.fill(x + 4, y + 4, x + W - 4, y + H - 4, 0xFF0E121F);
        g.drawCenteredString(font, "Teléfono de", x + W / 2, y + 20, 0x9AA5B5);
        g.drawCenteredString(font, state.owner(), x + W / 2, y + 34, 0xFFFFFF);
        if (state.open()) {
            g.drawString(font, "Saldo " + Money.format(state.balance()), x + 10, y + 56, 0x7CF0A8);
            for (int i = 0; i < 5 && i < state.movements().size(); i++) {
                BankData.Movement m = state.movements().get(i);
                int row = y + 72 + i * 23;
                g.drawString(font, m.label(), x + 10, row, 0xFFFFFF);
                g.drawString(font, (m.amount() < 0 ? "-" : "+") + Money.format(Math.abs(m.amount())),
                        x + 10, row + 10, m.amount() < 0 ? 0xFF7474 : 0x7CF0A8);
            }
        } else {
            g.drawCenteredString(font, "Ingresa su clave", x + W / 2, y + 70, 0x9AA5B5);
            int line = 0;
            for (var part : font.split(Component.literal(state.message()), W - 20)) {
                g.drawString(font, part, x + 10, y + 144 + 11 * line++, 0xFF7474);
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
