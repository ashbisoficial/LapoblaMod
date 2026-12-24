package com.voranix.lapobla.phone.client;

import com.voranix.lapobla.economy.BankData;
import com.voranix.lapobla.economy.Money;
import com.voranix.lapobla.phone.apps.AppsNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.text.SimpleDateFormat;
import java.util.Date;

/** Apps propias de La Pobla dentro de un marco de telefono pixelado: Movimientos y Salud. */
public class AppsScreen extends Screen {
    private static final int W = 160;
    private static final int H = 220;
    private static AppsNetwork.Data data;

    private final Screen parent;
    private boolean health;
    private boolean confirm;
    private int scroll;

    public AppsScreen(Screen parent) {
        super(Component.literal("Apps La Pobla"));
        this.parent = parent;
        data = null;
    }

    public static void receive(AppsNetwork.Data received) {
        data = received;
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
        addRenderableWidget(button("Movimientos", x + 8, y + 24, 70, () -> show(false)));
        addRenderableWidget(button("Salud", x + 82, y + 24, 70, () -> show(true)));
        if (health) {
            // el tratamiento cobra plata: pide un segundo clic
            addRenderableWidget(button(confirm ? "Confirmar pago" : "Tratamiento $50.000", x + 8, y + H - 52, 144, () -> {
                if (confirm && minecraft != null && minecraft.player != null) {
                    minecraft.player.connection.sendCommand("adiccion tratamiento");
                    AppsNetwork.request();
                }
                confirm = !confirm;
                rebuildWidgets();
            }));
        }
        addRenderableWidget(button("Volver", x + 8, y + H - 28, 144, this::onClose));
        AppsNetwork.request();
    }

    private Button button(String text, int x, int y, int w, Runnable action) {
        return Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 20).build();
    }

    private void show(boolean showHealth) {
        health = showHealth;
        confirm = false;
        scroll = 0;
        rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int size = data == null ? 0 : data.movements().size();
        scroll = Math.max(0, Math.min(Math.max(0, size - 5), scroll - (int) Math.signum(delta)));
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int x = left();
        int y = top();
        g.fill(x + 2, y, x + W - 2, y + H, 0xFF26344E);
        g.fill(x, y + 2, x + W, y + H - 2, 0xFF26344E);
        g.fill(x + 4, y + 4, x + W - 4, y + H - 4, 0xFF0E121F);
        g.drawCenteredString(font, "La Pobla", x + W / 2, y + 10, 0xFFFFFF);
        if (data == null) {
            g.drawCenteredString(font, "Cargando...", x + W / 2, y + 80, 0x9AA5B5);
        } else if (health) {
            g.drawCenteredString(font, "Tu estado", x + W / 2, y + 60, 0x9AA5B5);
            int line = 0;
            for (var part : font.split(Component.literal(data.health()), W - 20)) {
                g.drawString(font, part, x + 10, y + 76 + 11 * line++, 0xFFFF80);
            }
        } else {
            g.drawString(font, "Saldo " + Money.format(data.balance()), x + 10, y + 50, 0x7CF0A8);
            if (data.movements().isEmpty()) {
                g.drawString(font, "Sin movimientos", x + 10, y + 70, 0x9AA5B5);
            }
            SimpleDateFormat date = new SimpleDateFormat("dd/MM HH:mm");
            for (int i = 0; i < 5 && i + scroll < data.movements().size(); i++) {
                BankData.Movement m = data.movements().get(i + scroll);
                int row = y + 64 + i * 25;
                g.drawString(font, m.label(), x + 10, row, 0xFFFFFF);
                g.drawString(font, date.format(new Date(m.time())), x + 10, row + 11, 0x6F7A8C);
                String amount = (m.amount() < 0 ? "-" : "+") + Money.format(Math.abs(m.amount()));
                g.drawString(font, amount, x + W - 10 - font.width(amount), row + 11,
                        m.amount() < 0 ? 0xFF7474 : 0x7CF0A8);
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
