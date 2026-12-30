package com.voranix.lapobla.shop;

import com.voranix.lapobla.economy.Money;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/** Maquina expendedora (1x2): agachado + clic cambia de producto, clic compra (tarjeta sin contacto o efectivo). */
public class VendingBlock extends HorizontalDirectionalBlock {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final IntegerProperty SEL = IntegerProperty.create("sel", 0, 7);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    /** id del item en la coctelería, nombre visible, precio en pesos. */
    public record Product(String id, long price) {
    }

    public static final Product[] PRODUCTS = {
            new Product("bebida_cola", 1_200), new Product("bebida_naranja", 1_200), new Product("agua_mineral", 900), new Product("jugo_caja_naranja", 1_000),
            new Product("energetica", 1_800), new Product("papas_bolsa", 1_300), new Product("galletas_chocolate", 1_000), new Product("chocolate_barra", 1_200),
            new Product("lapobla:grano_cafe", 800),
            new Product("lapobla:pastilla_calmante", 3_500), new Product("lapobla:pastilla_sustituto", 4_000), new Product("lapobla:pastilla_recuperacion", 6_000)};

    public VendingBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(4.0F, 6.0F).sound(SoundType.METAL).noOcclusion()
                .requiresCorrectToolForDrops().lightLevel(s -> s.getValue(HALF) == DoubleBlockHalf.UPPER ? 9 : 0));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER).setValue(SEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, HALF, SEL);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        Level level = ctx.getLevel();
        if (pos.getY() < level.getMaxBuildHeight() - 1 && level.getBlockState(pos.above()).canBeReplaced(ctx)) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()).setValue(HALF, DoubleBlockHalf.LOWER).setValue(SEL, 0);
        }
        return null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        if (state.getValue(HALF) == DoubleBlockHalf.LOWER) return below.isFaceSturdy(level, pos.below(), Direction.UP);
        return below.is(this) && below.getValue(HALF) == DoubleBlockHalf.LOWER;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState nb, LevelAccessor level, BlockPos pos, BlockPos nbPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (dir.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER) == (dir == Direction.UP)) {
            return nb.is(this) && nb.getValue(HALF) != half ? state.setValue(FACING, nb.getValue(FACING)).setValue(SEL, nb.getValue(SEL)) : Blocks.AIR.defaultBlockState();
        }
        return half == DoubleBlockHalf.LOWER && dir == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, dir, nb, level, pos, nbPos);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos below = pos.below();
            BlockState bs = level.getBlockState(below);
            if (bs.is(this) && bs.getValue(HALF) == DoubleBlockHalf.LOWER) {
                level.setBlock(below, Blocks.AIR.defaultBlockState(), 35);
                level.levelEvent(player, 2001, below, Block.getId(bs));
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    private static Item itemOf(Product p) {
        Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(p.id().contains(":") ? p.id() : "cocteleria:" + p.id()));
        return it == null ? Items.AIR : it;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos lower = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        level.playSound(null, lower, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.6F, 1.4F);
        ShopNet.open((ServerPlayer) player, lower);
        return InteractionResult.CONSUME;
    }

    /** Compra el producto indice idx de la maquina en pos (lo pide el cliente desde la interfaz). */
    public static void buy(ServerPlayer sp, BlockPos pos, int idx) {
        Level level = sp.level();
        if (idx < 0 || idx >= PRODUCTS.length || sp.distanceToSqr(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5) > 64) return;
        if (!(level.getBlockState(pos).getBlock() instanceof VendingBlock)) return;
        Product pr = PRODUCTS[idx];
        Item it = itemOf(pr);
        if (it == Items.AIR) {
            ShopNet.toast(sp, Component.translatable("lapobla.shop.unavailable"), false);
            return;
        }
        long price = ShopPrices.price(sp.server, ShopPrices.vendKey(pr.id()));
        String how = Pay.charge(sp, price, null);
        if (how == null) {
            ShopNet.toast(sp, Component.translatable("lapobla.shop.no_money", Money.pesos(price)), false);
            level.playSound(null, pos, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 0.6F, 1.0F);
            return;
        }
        level.playSound(null, pos, SoundEvents.DISPENSER_DISPENSE, SoundSource.BLOCKS, 0.9F, 0.9F);
        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 1.4F);
        ItemStack out = new ItemStack(it);
        if (!sp.getInventory().add(out)) sp.drop(out, false);
        ShopNet.toast(sp, Component.translatable("lapobla.shop.bought", out.getHoverName(), Money.pesos(price),
                Component.translatable(how.equals("card") ? "lapobla.shop.pay_card" : "lapobla.shop.pay_cash")), true);
    }
}
