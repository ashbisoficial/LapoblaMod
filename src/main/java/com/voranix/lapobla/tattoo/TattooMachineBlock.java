package com.voranix.lapobla.tattoo;

import com.voranix.lapobla.economy.Money;
import com.voranix.lapobla.shop.Pay;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;

/** Maquina de tatuar: con una plantilla en la mano, tatua el diseño a quien la usa (se paga con tarjeta o efectivo). */
public class TattooMachineBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 11.5, 15);

    public TattooMachineBlock() {
        super(BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).noOcclusion());
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    /** id del diseño si el item es una plantilla, o null. */
    public static String stencilId(ItemStack s) {
        var key = ForgeRegistries.ITEMS.getKey(s.getItem());
        return key != null && key.getNamespace().equals("lapobla") && key.getPath().startsWith("plantilla_") ? key.getPath().substring(10) : null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ServerPlayer sp = (ServerPlayer) player;
        String id = stencilId(player.getItemInHand(hand));
        Tattoos.Design d = id == null ? null : Tattoos.find(id);
        if (d == null) {
            player.displayClientMessage(Component.translatable("lapobla.tattoo.need_stencil"), true);
            return InteractionResult.CONSUME;
        }
        TattooData data = TattooData.get(sp.server);
        if (data.of(sp.getUUID()).contains(id)) {
            player.displayClientMessage(Component.translatable("lapobla.tattoo.have").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        if (data.of(sp.getUUID()).size() >= Tattoos.MAX_PER_PLAYER) {
            player.displayClientMessage(Component.translatable("lapobla.tattoo.max", String.valueOf(Tattoos.MAX_PER_PLAYER)).withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        String how = Pay.charge(sp, d.price(), null);
        if (how == null) {
            player.displayClientMessage(Component.translatable("lapobla.tattoo.nopay", Money.pesos(d.price())).withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        data.add(sp.getUUID(), id);
        TattooNet.broadcast(sp.server, sp.getUUID());
        if (!player.getAbilities().instabuild) player.getItemInHand(hand).shrink(1);
        player.hurt(level.damageSources().generic(), 1.0F);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0));
        level.playSound(null, pos, SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS, 1.0F, 1.6F);
        level.playSound(null, pos, SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.4F, 1.5F);
        if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.2, player.getZ(), 8, 0.3, 0.3, 0.3, 0.05);
        player.displayClientMessage(Component.translatable("lapobla.tattoo.done", Component.translatable("lapobla.tattoo.name." + id), Money.pesos(d.price())).withStyle(ChatFormatting.GREEN), true);
        return InteractionResult.CONSUME;
    }
}
