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
            sp.sendSystemMessage(Component.literal("Plantillas a la venta (clic para comprar):").withStyle(ChatFormatting.YELLOW));
            for (Tattoos.Design t : Tattoos.ALL) {
                long pr = com.voranix.lapobla.shop.ShopPrices.price(sp.server, "stencil_" + t.id());
                sp.sendSystemMessage(Component.literal(" ▸ ").withStyle(ChatFormatting.GRAY)
                        .append(Component.translatable("lapobla.tattoo.name." + t.id()).withStyle(s2 -> s2.withColor(ChatFormatting.AQUA).withUnderlined(true)
                                .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/tatuaje plantilla " + t.id()))))
                        .append(Component.literal("  " + com.voranix.lapobla.economy.Money.pesos(pr)).withStyle(ChatFormatting.GREEN)));
            }
            return InteractionResult.CONSUME;
        }
        TattooData data = TattooData.get(sp.server);
        if (data.of(sp.getUUID()).size() >= Tattoos.MAX_PER_PLAYER) {
            player.displayClientMessage(Component.translatable("lapobla.tattoo.max", String.valueOf(Tattoos.MAX_PER_PLAYER)).withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        java.util.List<String> taken = new java.util.ArrayList<>();
        for (String e : data.of(sp.getUUID())) taken.add(TattooPart.partOf(e).id);
        TattooNet.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> sp), new TattooNet.Open(pos, id, com.voranix.lapobla.shop.ShopPrices.price(sp.server, "tattoo_" + id), taken));
        return InteractionResult.CONSUME;
    }

    /** El cliente eligio zona: valida, cobra y tatua. */
    public static void apply(ServerPlayer sp, BlockPos pos, String id, String partId) {
        Level level = sp.level();
        if (!(level.getBlockState(pos).getBlock() instanceof TattooMachineBlock) || sp.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64) return;
        InteractionHand hand = InteractionHand.MAIN_HAND;
        if (!id.equals(stencilId(sp.getItemInHand(hand)))) {
            sp.displayClientMessage(Component.translatable("lapobla.tattoo.need_stencil"), true);
            return;
        }
        Tattoos.Design d = Tattoos.find(id);
        TattooPart part = TattooPart.byId(partId);
        if (d == null || part == null || !TattooPart.allowed(id, part)) return;
        TattooData data = TattooData.get(sp.server);
        if (data.of(sp.getUUID()).size() >= Tattoos.MAX_PER_PLAYER) {
            sp.displayClientMessage(Component.translatable("lapobla.tattoo.max", String.valueOf(Tattoos.MAX_PER_PLAYER)).withStyle(ChatFormatting.RED), true);
            return;
        }
        if (data.partTaken(sp.getUUID(), part)) {
            sp.displayClientMessage(Component.translatable("lapobla.tattoo.part_taken").withStyle(ChatFormatting.RED), true);
            return;
        }
        long cost = com.voranix.lapobla.shop.ShopPrices.price(sp.server, "tattoo_" + id);
        String how = Pay.charge(sp, cost, null);
        if (how == null) {
            sp.displayClientMessage(Component.translatable("lapobla.tattoo.nopay", Money.pesos(cost)).withStyle(ChatFormatting.RED), true);
            return;
        }
        data.add(sp.getUUID(), id, part);
        TattooNet.broadcast(sp.server, sp.getUUID());
        if (!sp.getAbilities().instabuild) sp.getItemInHand(hand).shrink(1);
        sp.hurt(level.damageSources().generic(), 1.0F);
        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0));
        level.playSound(null, pos, SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS, 1.0F, 1.6F);
        level.playSound(null, pos, SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.4F, 1.5F);
        if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.CRIT, sp.getX(), sp.getY() + 1.2, sp.getZ(), 8, 0.3, 0.3, 0.3, 0.05);
        sp.displayClientMessage(Component.translatable("lapobla.tattoo.done_part", Component.translatable("lapobla.tattoo.name." + id), Component.translatable("lapobla.tattoo.part." + part.id), Money.pesos(cost)).withStyle(ChatFormatting.GREEN), true);
    }
}
