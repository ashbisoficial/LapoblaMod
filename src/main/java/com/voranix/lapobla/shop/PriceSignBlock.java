package com.voranix.lapobla.shop;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.EnumMap;

/** Carteles para escribir precios: pizarra de pie (3 lineas) y etiqueta de mesa (2 lineas). Texto con /cartel texto. */
public class PriceSignBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public final boolean board;
    private final EnumMap<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    public PriceSignBlock(boolean board) {
        super(BlockBehaviour.Properties.of().strength(0.8F).sound(board ? SoundType.WOOD : SoundType.STONE).noOcclusion());
        this.board = board;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        double[] b = board ? new double[]{1, 0, 6, 15, 16, 12} : new double[]{3, 0, 6, 13, 9, 10};
        for (Direction d : Direction.Plane.HORIZONTAL) {
            double[] a = turn(d, b[0], b[2]), c = turn(d, b[3], b[5]);
            shapes.put(d, Block.box(Math.min(a[0], c[0]), b[1], Math.min(a[1], c[1]), Math.max(a[0], c[0]), b[4], Math.max(a[1], c[1])));
        }
    }

    private static double[] turn(Direction d, double x, double z) {
        return switch (d) {
            case EAST -> new double[]{16 - z, x};
            case SOUTH -> new double[]{16 - x, 16 - z};
            case WEST -> new double[]{z, 16 - x};
            default -> new double[]{x, z};
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return shapes.get(s.getValue(FACING));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SignBE(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (placer instanceof Player p && level.getBlockEntity(pos) instanceof SignBE be) {
            be.owner = p.getUUID();
            be.lines[0] = board ? "PRECIOS" : "Precio";
            be.sync();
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
}
