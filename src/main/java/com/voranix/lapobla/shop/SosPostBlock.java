package com.voranix.lapobla.shop;

import com.voranix.lapobla.smartphone.PhoneServer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** Poste de emergencia: clic = Policia, agachado = Ambulancia, agachado con un item en la mano = Bomberos. */
public class SosPostBlock extends Block {
    private static final VoxelShape SHAPE = Shapes.box(0.25, 0, 0.25, 0.75, 1, 0.75);

    public SosPostBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion()
                .lightLevel(s -> 6));
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        String kind = !player.isShiftKeyDown() ? "policia" : player.getMainHandItem().isEmpty() ? "ems" : "bomberos";
        String r = PhoneServer.raiseSos(sp, kind, "Poste de emergencia");
        sp.displayClientMessage(Component.literal(r.startsWith("!") ? r.substring(1) : r).withStyle(r.startsWith("!") ? ChatFormatting.RED : ChatFormatting.GREEN), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Clic: Policía · Agachado: Ambulancia · Agachado con item: Bomberos").withStyle(ChatFormatting.GRAY));
    }
}
