package com.voranix.lapobla.shop;

import com.voranix.lapobla.economy.Money;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.EnumMap;

/**
 * Estante de tienda: repisa, cajon, estante y estante grande (2 bloques). Se pone cualquier item.
 * Dueño + agachado: con item en la mano lo deja en exhibicion; con la mano vacia retira el que apuntas.
 * Cliente: clic derecho compra 1 (precio fijado por el dueño con /estante precio monto).
 */
public class ShelfBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public final ShelfType type;
    private final EnumMap<Direction, VoxelShape> lower = new EnumMap<>(Direction.class);
    private final EnumMap<Direction, VoxelShape> upper = new EnumMap<>(Direction.class);

    public ShelfBlock(ShelfType type) {
        super(BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.WOOD).noOcclusion());
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER));
        double[][] boxes = switch (type) {
            case REPISA -> new double[][]{{0, 3, 14, 16, 10, 16}, {0, 6, 3, 16, 7.6, 14}};
            case CAJON -> new double[][]{{1, 0, 1, 15, 8, 15}};
            default -> new double[][]{{0, 0, 3, 16, 16, 16}};
        };
        for (Direction d : Direction.Plane.HORIZONTAL) {
            VoxelShape s = Shapes.empty();
            for (double[] b : boxes) s = Shapes.or(s, rot(d, b[0], b[1], b[2], b[3], b[4], b[5]));
            lower.put(d, s);
            upper.put(d, s);
        }
    }

    /** Gira una caja (en pixeles, frente al norte) segun el frente real. */
    private static VoxelShape rot(Direction d, double x0, double y0, double z0, double x1, double y1, double z1) {
        double[] a = {x0, z0}, b = {x1, z1};
        double[] ra = turn(d, a[0], a[1]), rb = turn(d, b[0], b[1]);
        return Block.box(Math.min(ra[0], rb[0]), y0, Math.min(ra[1], rb[1]), Math.max(ra[0], rb[0]), y1, Math.max(ra[1], rb[1]));
    }

    private static double[] turn(Direction d, double x, double z) {
        return switch (d) {
            case EAST -> new double[]{16 - z, x};
            case SOUTH -> new double[]{16 - x, 16 - z};
            case WEST -> new double[]{z, 16 - x};
            default -> new double[]{x, z};
        };
    }

    /** Posicion (en bloques, relativa al bloque) de un punto del frente-norte despues de girar. */
    public static double[] turnBlock(Direction d, double x, double z) {
        double[] r = turn(d, x * 16, z * 16);
        return new double[]{r[0] / 16, r[1] / 16};
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, HALF);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        if (type.tall && !ctx.getLevel().getBlockState(pos.above()).canBeReplaced(ctx)) return null;
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()).setValue(HALF, DoubleBlockHalf.LOWER);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (type.tall) level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
        if (placer instanceof Player p && level.getBlockEntity(pos) instanceof ShelfBE be) {
            be.owner = p.getUUID();
            be.ownerName = p.getGameProfile().getName();
            be.sync();
        }
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return (s.getValue(HALF) == DoubleBlockHalf.UPPER ? upper : lower).get(s.getValue(FACING));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new ShelfBE(pos, state) : null;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockState b = level.getBlockState(below);
            return b.is(this) && b.getValue(HALF) == DoubleBlockHalf.LOWER;
        }
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP) || type == ShelfType.REPISA;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState nb, LevelAccessor level, BlockPos pos, BlockPos nbPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (type.tall) {
            if (dir == (half == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN)) {
                return nb.is(this) && nb.getValue(HALF) != half ? state.setValue(FACING, nb.getValue(FACING)) : Blocks.AIR.defaultBlockState();
            }
        }
        if (half == DoubleBlockHalf.LOWER && dir == Direction.DOWN && !state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, dir, nb, level, pos, nbPos);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && type.tall && player.isCreative() && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos low = pos.below();
            BlockState bs = level.getBlockState(low);
            if (bs.is(this) && bs.getValue(HALF) == DoubleBlockHalf.LOWER) level.setBlock(low, Blocks.AIR.defaultBlockState(), 35);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && state.getValue(HALF) == DoubleBlockHalf.LOWER && level.getBlockEntity(pos) instanceof ShelfBE be) {
            for (ItemStack s : be.items) {
                if (!s.isEmpty()) net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, s);
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    /** Ranura mas cercana a un punto (relativo a la base del estante, en bloques). */
    public static int slotAt(ShelfType t, Direction facing, Vec3 rel) {
        int best = 0;
        double bd = Double.MAX_VALUE;
        for (int i = 0; i < t.count(); i++) {
            double[] w = turnBlock(facing, t.itemX(i), t.itemZ(i));
            double dx = rel.x - w[0], dy = rel.y - t.itemY(i), dz = rel.z - w[1];
            double d = dx * dx + dy * dy * 2.0 + dz * dz * 0.3;
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        return best;
    }

    public static BlockPos base(BlockState state, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos base = base(state, pos);
        if (!(level.getBlockEntity(base) instanceof ShelfBE be) || !(player instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        Direction facing = state.getValue(FACING);
        Vec3 rel = hit.getLocation().subtract(base.getX(), base.getY(), base.getZ());
        int slot = slotAt(type, facing, rel);
        boolean owner = be.owner == null || be.owner.equals(player.getUUID());
        ItemStack held = player.getItemInHand(hand);

        if (owner && player.isShiftKeyDown()) {
            if (!held.isEmpty()) {
                int target = be.items[slot].isEmpty() ? slot : -1;
                if (target < 0) {
                    for (int i = 0; i < type.count(); i++) {
                        if (be.items[i].isEmpty()) {
                            target = i;
                            break;
                        }
                    }
                }
                if (target < 0) {
                    player.displayClientMessage(Component.translatable("lapobla.shelf.full").withStyle(ChatFormatting.RED), true);
                    return InteractionResult.CONSUME;
                }
                be.items[target] = held.copy();
                be.prices[target] = 0;
                if (!player.isCreative()) player.setItemInHand(hand, ItemStack.EMPTY);
                be.sync();
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 1.1F);
                player.displayClientMessage(Component.translatable("lapobla.shelf.placed"), true);
            } else if (!be.items[slot].isEmpty()) {
                ItemStack back = be.items[slot];
                be.items[slot] = ItemStack.EMPTY;
                be.prices[slot] = 0;
                if (!player.getInventory().add(back)) player.drop(back, false);
                be.sync();
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }

        ItemStack s = be.items[slot];
        if (s.isEmpty()) {
            player.displayClientMessage(Component.translatable(owner ? "lapobla.shelf.hint" : "lapobla.shelf.empty").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        long price = be.prices[slot];
        if (price <= 0) {
            player.displayClientMessage(Component.translatable(owner ? "lapobla.shelf.noprice_owner" : "lapobla.shelf.notforsale").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        if (owner && be.owner != null && !be.infinite) {
            player.displayClientMessage(Component.translatable("lapobla.shelf.yours", s.getHoverName(), String.valueOf(s.getCount()), Money.pesos(price)), true);
            return InteractionResult.CONSUME;
        }
        String how = Pay.charge(sp, price, be.owner);
        if (how == null) {
            player.displayClientMessage(Component.translatable("lapobla.shop.no_money", Money.pesos(price)).withStyle(ChatFormatting.RED), true);
            level.playSound(null, pos, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 0.6F, 1.0F);
            return InteractionResult.CONSUME;
        }
        ItemStack one = s.copy();
        one.setCount(1);
        if (!be.infinite) s.shrink(1);
        if (s.isEmpty()) {
            be.items[slot] = ItemStack.EMPTY;
            be.prices[slot] = 0;
        }
        if (!player.getInventory().add(one)) player.drop(one, false);
        be.sync();
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.7F, 1.0F);
        player.displayClientMessage(Component.translatable("lapobla.shelf.bought", one.getHoverName(), Money.pesos(price),
                Component.translatable(how.equals("card") ? "lapobla.shop.pay_card" : "lapobla.shop.pay_cash")).withStyle(ChatFormatting.GREEN), true);
        if (be.owner != null) {
            ServerPlayer op = sp.server.getPlayerList().getPlayer(be.owner);
            if (op != null) op.displayClientMessage(Component.translatable("lapobla.reg.sold", player.getGameProfile().getName(), Money.pesos(price)).withStyle(ChatFormatting.GREEN), true);
        }
        return InteractionResult.CONSUME;
    }
}
