package com.voranix.lapobla.addiction;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Test rapido de drogas para la policia: clic derecho a un jugador. */
public class DrugTestItem extends Item {
    private static final long RECENT = 48_000L;     // ~2 dias de juego

    public DrugTestItem() {
        super(new Item.Properties().stacksTo(1).durability(30));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity target, InteractionHand hand) {
        if (user.level().isClientSide || !(user instanceof ServerPlayer cop) || !(target instanceof ServerPlayer sp)) return InteractionResult.PASS;
        if (cop.getCooldowns().isOnCooldown(this)) return InteractionResult.CONSUME;
        cop.getCooldowns().addCooldown(this, 100);
        AddictionData.Player p = AddictionData.get(cop.server).player(sp.getUUID());
        long now = sp.serverLevel().getGameTime();
        boolean recent = now - p.lastDose <= RECENT;
        boolean addicted = p.level >= Addiction.ADDICTED;
        Component res;
        if (recent) res = Component.literal("POSITIVO: consumo reciente").withStyle(ChatFormatting.RED);
        else if (addicted) res = Component.literal("NEGATIVO ahora, pero con signos de dependencia").withStyle(ChatFormatting.GOLD);
        else res = Component.literal("NEGATIVO").withStyle(ChatFormatting.GREEN);
        cop.sendSystemMessage(Component.literal("Test de drogas a " + sp.getGameProfile().getName() + ": ").withStyle(ChatFormatting.YELLOW).append(res));
        sp.displayClientMessage(Component.literal("Te hicieron un test de drogas.").withStyle(ChatFormatting.GRAY), true);
        stack.hurtAndBreak(1, cop, e -> e.broadcastBreakEvent(hand));
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Clic derecho a un jugador: detecta consumo reciente.").withStyle(ChatFormatting.GRAY));
    }
}
