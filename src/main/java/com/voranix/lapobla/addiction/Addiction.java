package com.voranix.lapobla.addiction;

import com.voranix.lapobla.LaPobla;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * Dependencia. Cada vez que un jugador termina de usar un item marcado como sustancia sube su
 * nivel de dependencia (0-100). Con nivel &gt;= {@link #ADDICTED} y sin dosis por
 * {@link #GRACE_TICKS}, entra en abstinencia: debilidad, lentitud, fatiga y, si es grave,
 * nauseas. Otra dosis la alivia. Limpio por un tiempo, el nivel baja solo; el tratamiento
 * (o el staff) lo borra. Varias dosis seguidas provocan una sobredosis (malestar, nunca muerte).
 */
@Mod.EventBusSubscriber(modid = LaPobla.MODID)
public final class Addiction {
    /** Nivel desde el cual se considera adicto. */
    public static final double ADDICTED = 20;
    /** Ticks sin dosis antes de la abstinencia (12.000 = medio dia de juego, 10 min reales). */
    public static final long GRACE_TICKS = 12_000L;
    /** Bajada de nivel por dia de juego (24.000 ticks) mientras esta limpio. */
    public static final double DECAY_PER_DAY = 25;
    /** Dosis dentro de {@link #OVERDOSE_WINDOW} que provocan sobredosis. */
    public static final int OVERDOSE_DOSES = 5;
    public static final long OVERDOSE_WINDOW = 1_200L;
    /** Costo del tratamiento, en pesos. */
    public static final long TREATMENT_COST = 50_000L;

    private static final int CHECK_EVERY = 100;
    private static final List<MobEffect> WITHDRAWAL_EFFECTS =
            List.of(MobEffects.WEAKNESS, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.DIG_SLOWDOWN, MobEffects.CONFUSION);

    private Addiction() {
    }

    @SubscribeEvent
    public static void onUse(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = event.getItem();
        var key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null) {
            return;
        }
        AddictionData data = AddictionData.get(player.server);
        int potency = data.potency(key.toString());
        if (potency <= 0) {
            return;
        }
        dose(player, data, potency);
    }

    /** Una dosis: sube el nivel, alivia la abstinencia y puede causar sobredosis. */
    public static void dose(ServerPlayer player, AddictionData data, int potency) {
        long now = player.serverLevel().getGameTime();
        AddictionData.Player p = data.player(player.getUUID());
        // estar "pasado": la pantalla se distorsiona (nauseas) segun la potencia de la sustancia
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, Math.min(1200, 160 + potency * 12), 0, false, false));
        long lastBefore = p.lastDose;
        p.recentDoses = (now - p.lastDose <= OVERDOSE_WINDOW) ? p.recentDoses + 1 : 1;
        p.lastDose = now;
        double before = p.level;
        p.level = Math.min(100, p.level + potency);
        boolean wasWithdrawing = p.inWithdrawal;
        boolean wasCraving = !wasWithdrawing && before >= ADDICTED && now - lastBefore > GRACE_TICKS / 2;
        p.inWithdrawal = false;
        clearWithdrawal(player);
        data.setDirty();
        sync(player, p, 0);

        if (p.recentDoses >= OVERDOSE_DOSES) {
            player.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300, 0));
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
            player.displayClientMessage(Component.literal("Sobredosis: te sientes muy mal.")
                    .withStyle(ChatFormatting.DARK_RED), true);
            p.recentDoses = 0;
        } else if (wasWithdrawing || wasCraving) {
            // alivio: el cuerpo se calma un rato
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0, false, false));
            player.removeEffect(MobEffects.HUNGER);
            player.displayClientMessage(Component.literal("Se te pasa el malestar... por ahora.")
                    .withStyle(ChatFormatting.GRAY), true);
        } else if (before < ADDICTED && p.level >= ADDICTED) {
            player.displayClientMessage(Component.literal("Empiezas a necesitarlo.")
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.tickCount % CHECK_EVERY != 0) {
            return;
        }
        AddictionData data = AddictionData.get(player.server);
        AddictionData.Player p = data.peek(player.getUUID());
        if (p == null || p.level <= 0) {
            if (LAST.remove(player.getUUID()) != null) AddictionNet.send(player, 0, 0);
            return;
        }
        long since = player.serverLevel().getGameTime() - p.lastDose;
        if (player.serverLevel().getGameTime() < p.calmUntil) {       // pastilla calmante activa
            sync(player, p, 0);
            return;
        }
        sync(player, p, since);
        if (since <= GRACE_TICKS) {
            // ansias: pasada la mitad del plazo el cuerpo empieza a pedir la dosis
            if (p.level >= ADDICTED && since > GRACE_TICKS / 2) {
                applyCraving(player, p, since);
            }
            return;
        }
        // limpio: el nivel baja de a poco
        p.level = Math.max(0, p.level - DECAY_PER_DAY / (24_000.0 / CHECK_EVERY));
        data.setDirty();
        if (p.level < ADDICTED) {
            p.inWithdrawal = false;
            return;
        }
        applyWithdrawal(player, p);
    }

    /** Efecto de una pastilla. */
    public static void pill(ServerPlayer player, PillItem.Kind kind) {
        AddictionData data = AddictionData.get(player.server);
        AddictionData.Player p = data.player(player.getUUID());
        long now = player.serverLevel().getGameTime();
        switch (kind) {
            case CALM -> {
                p.calmUntil = now + 6_000L;
                p.inWithdrawal = false;
                clearWithdrawal(player);
                player.removeEffect(MobEffects.HUNGER);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0, false, false));
                player.displayClientMessage(Component.literal("Las ansias se calman por un rato.").withStyle(ChatFormatting.AQUA), true);
            }
            case RECOVERY -> {
                p.level = Math.max(0, p.level - 20);
                p.inWithdrawal = false;
                clearWithdrawal(player);
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0, false, false));
                player.displayClientMessage(Component.literal("Te sientes más estable: bajó tu dependencia.").withStyle(ChatFormatting.GREEN), true);
            }
            case SUBSTITUTE -> {
                p.lastDose = now;
                p.inWithdrawal = false;
                clearWithdrawal(player);
                player.removeEffect(MobEffects.HUNGER);
                player.displayClientMessage(Component.literal("El sustituto te quita las ansias sin darte el colocón.").withStyle(ChatFormatting.YELLOW), true);
            }
        }
        data.setDirty();
        sync(player, p, 0);
    }

    private static final java.util.Map<java.util.UUID, Integer> LAST = new java.util.HashMap<>();

    /** Manda la barra al jugador si cambio (nivel redondeado o estado). */
    private static void sync(ServerPlayer player, AddictionData.Player p, long since) {
        int state = p.inWithdrawal ? 2 : (p.level >= ADDICTED && since > GRACE_TICKS / 2) ? 1 : 0;
        int key = Math.round((float) p.level) * 4 + state;
        Integer old = LAST.put(player.getUUID(), key);
        if (old == null || old != key) AddictionNet.send(player, (float) p.level, state);
    }

    private static final String[] CRAVINGS = {
            "Te late la cabeza... necesitas una dosis.", "Se te va la mente, solo piensas en consumir.",
            "Te sudan las manos. Tienes ansias.", "No puedes concentrarte: tu cuerpo te pide más."};

    /** Fase previa a la abstinencia: mensajes, inquietud y malestar leve que crecen con el tiempo sin consumir. */
    private static void applyCraving(ServerPlayer player, AddictionData.Player p, long since) {
        double t = (since - GRACE_TICKS / 2.0) / (GRACE_TICKS / 2.0);
        if (player.getRandom().nextInt(8) == 0) {
            player.displayClientMessage(Component.literal(CRAVINGS[player.getRandom().nextInt(CRAVINGS.length)])
                    .withStyle(ChatFormatting.GOLD), true);
        }
        if (t > 0.35) {
            player.addEffect(new MobEffectInstance(MobEffects.HUNGER, CHECK_EVERY + 40, 0, true, false));
        }
        if (t > 0.7 && p.level >= 50) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, CHECK_EVERY + 40, 0, true, false));
        }
    }

    private static void applyWithdrawal(ServerPlayer player, AddictionData.Player p) {
        double severity = p.level / 100.0;
        if (!p.inWithdrawal) {
            p.inWithdrawal = true;
            player.displayClientMessage(Component.literal("Estás con abstinencia. Necesitas una dosis.")
                    .withStyle(ChatFormatting.RED), true);
        }
        int duration = CHECK_EVERY + 60;
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, severity > 0.5 ? 1 : 0, true, false));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, severity > 0.7 ? 1 : 0, true, false));
        if (severity > 0.4) {
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, duration, 0, true, false));
        }
        if (severity > 0.7) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, duration, 0, true, false));
        }
    }

    public static void clearWithdrawal(Player player) {
        WITHDRAWAL_EFFECTS.forEach(player::removeEffect);
    }

    /** Estado en palabras para mostrar al jugador o al staff. */
    public static String describe(double level) {
        if (level < 1) {
            return "limpio";
        }
        if (level < ADDICTED) {
            return "consumo ocasional";
        }
        if (level < 50) {
            return "adicción leve";
        }
        if (level < 80) {
            return "adicción fuerte";
        }
        return "adicción severa";
    }
}
