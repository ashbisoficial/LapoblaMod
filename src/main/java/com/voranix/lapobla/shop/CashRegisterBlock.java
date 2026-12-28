package com.voranix.lapobla.shop;

import com.voranix.lapobla.ModItems;
import com.voranix.lapobla.economy.Money;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Caja registradora. El dueño (quien la coloca) fija un cobro con /caja cobrar monto; el cliente hace
 * clic derecho con su tarjeta (sin contacto) o con efectivo: el dinero va a la cuenta del dueño, el cajón
 * se abre, la caja anota la venta y entrega una boleta. Dueño + agachado: resumen de ventas.
 */
public class CashRegisterBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    private static final VoxelShape SHAPE = Block.box(2, 0, 1, 14, 12.5, 13);

    public CashRegisterBlock() {
        super(BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CashRegisterBE(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (placer instanceof Player p && level.getBlockEntity(pos) instanceof CashRegisterBE be) {
            be.owner = p.getUUID();
            be.ownerName = p.getGameProfile().getName();
            be.setChanged();
        }
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState s, Direction d, BlockState nb, LevelAccessor l, BlockPos p, BlockPos np) {
        return d == Direction.DOWN && !s.canSurvive(l, p) ? Blocks.AIR.defaultBlockState() : super.updateShape(s, d, nb, l, p, np);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof CashRegisterBE be) || !(player instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        if (be.owner == null) {
            player.displayClientMessage(Component.translatable("lapobla.reg.noowner"), true);
            return InteractionResult.CONSUME;
        }
        boolean owner = be.owner.equals(player.getUUID());
        if (owner && player.isShiftKeyDown()) {
            player.sendSystemMessage(Component.translatable("lapobla.reg.summary", be.ownerName, String.valueOf(be.sales), Money.pesos(be.total), Money.pesos(be.pending)));
            return InteractionResult.CONSUME;
        }
        if (be.pending <= 0) {
            player.displayClientMessage(Component.translatable("lapobla.reg.nocharge").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        long amount = be.pending;
        String how = Pay.charge(sp, amount, be.owner);
        if (how == null) {
            player.displayClientMessage(Component.translatable("lapobla.shop.no_money", Money.pesos(amount)).withStyle(ChatFormatting.RED), true);
            level.playSound(null, pos, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 0.6F, 1.0F);
            return InteractionResult.CONSUME;
        }
        be.pending = 0; be.sync();
        be.total += amount;
        be.sales++;
        be.setChanged();
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        ItemStack boleta = BoletaItem.make(ModItems.BOLETA.get(), be.ownerName, amount, how, be.sales, date);
        if (!player.getInventory().add(boleta)) player.drop(boleta, false);
        level.setBlock(pos, state.setValue(OPEN, true), 3);
        level.scheduleTick(pos, this, 40);
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.9F, 1.5F);
        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.7F, 1.3F);
        player.displayClientMessage(Component.translatable("lapobla.reg.paid", Money.pesos(amount), be.ownerName,
                Component.translatable(how.equals("card") ? "lapobla.shop.pay_card" : "lapobla.shop.pay_cash")).withStyle(ChatFormatting.GREEN), true);
        ServerPlayer ownerPlayer = sp.server.getPlayerList().getPlayer(be.owner);
        if (ownerPlayer != null) ownerPlayer.displayClientMessage(Component.translatable("lapobla.reg.sold", player.getGameProfile().getName(), Money.pesos(amount)).withStyle(ChatFormatting.GREEN), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(OPEN)) {
            level.setBlock(pos, state.setValue(OPEN, false), 3);
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 1.3F);
        }
    }
}
