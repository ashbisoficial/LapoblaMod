package com.voranix.lapobla.city;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

/**
 * Bloque generico de ciudad. Las cajas (en pixeles, orientadas hacia el norte) vienen del catalogo y
 * se giran segun {@code facing}. Los letreros de pared ({@code wall}) se apoyan en el bloque que
 * tienen detras y se caen si se lo quitan.
 */
public class CityBlock extends HorizontalDirectionalBlock {
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
    private final boolean wall;

    public CityBlock(CityCatalog.Entry e) {
        super(properties(e));
        this.wall = e.wall();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (double[] b : e.boxes()) {
                shape = Shapes.or(shape, rotate(b, d));
            }
            shapes.put(d, shape.optimize());
        }
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    private static BlockBehaviour.Properties properties(CityCatalog.Entry e) {
        SoundType sound = switch (e.sound()) {
            case "metal" -> SoundType.METAL;
            case "wool" -> SoundType.WOOL;
            default -> SoundType.STONE;
        };
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of()
                .strength(e.hardness(), 6.0F).sound(sound);
        if (!e.full()) {
            p = p.noOcclusion();
        }
        if (e.kind().equals("plaque")) {
            p = p.noCollission().strength(0.3F);
        }
        if (e.light() > 0) {
            int light = e.light();
            p = p.lightLevel(s -> light);
        }
        return p;
    }

    /** Gira una caja definida mirando al norte hasta {@code dir} (norte=0, este=90, sur=180, oeste=270). */
    private static VoxelShape rotate(double[] b, Direction dir) {
        double x1 = b[0], y1 = b[1], z1 = b[2], x2 = b[3], y2 = b[4], z2 = b[5];
        int turns = switch (dir) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
        for (int i = 0; i < turns; i++) {
            double nx1 = 16 - z2, nx2 = 16 - z1, nz1 = x1, nz2 = x2;
            x1 = nx1; x2 = nx2; z1 = nz1; z2 = nz2;
        }
        return Block.box(x1, y1, z1, x2, y2, z2);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes.get(state.getValue(FACING));
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction face = ctx.getClickedFace();
        Direction facing = (wall && face.getAxis().isHorizontal()) ? face : ctx.getHorizontalDirection().getOpposite();
        BlockState state = defaultBlockState().setValue(FACING, facing);
        return state.canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? state : null;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!wall) {
            return true;
        }
        Direction behind = state.getValue(FACING).getOpposite();
        BlockPos support = pos.relative(behind);
        return level.getBlockState(support).isFaceSturdy(level, support, state.getValue(FACING));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        if (wall && dir == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }
}
