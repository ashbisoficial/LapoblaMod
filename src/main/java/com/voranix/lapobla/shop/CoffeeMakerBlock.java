package com.voranix.lapobla.shop;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;

/** Cafetera: con un grano (cacao) en la mano prepara un café (necesita el item "cafe" de la cocteleria). */
public class CoffeeMakerBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty BREWING = BooleanProperty.create("brewing");
    public static final IntegerProperty RECIPE = IntegerProperty.create("recipe", 0, 4);
    /** {id de la bebida, ingredientes}. "grano" = cafe en grano (o granos de cacao); los demas son items de la cocteleria o de minecraft. */
    private static final String[][] RECIPES = {
            {"cafe", "grano"},
            {"cafe_con_leche", "grano", "cocteleria:leche"},
            {"capuchino", "grano", "cocteleria:leche", "cocteleria:azucar"},
            {"te", "cocteleria:menta"},
            {"chocolate_caliente", "minecraft:cocoa_beans", "cocteleria:leche", "cocteleria:azucar"}};
    private static final String[] NAMES = {"Café", "Café con leche", "Capuchino", "Té de menta", "Chocolate caliente"};
    private static final VoxelShape SHAPE = Block.box(3, 0, 4, 13, 13.5, 12);

    public CoffeeMakerBlock() {
        super(BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.METAL).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BREWING, false).setValue(RECIPE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, BREWING, RECIPE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return SHAPE;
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
        if (state.getValue(BREWING)) {
            player.displayClientMessage(Component.translatable("lapobla.coffee.brewing"), true);
            return InteractionResult.CONSUME;
        }
        int r = state.getValue(RECIPE);
        if (player.isShiftKeyDown()) {                         // agachado: cambia la bebida
            r = (r + 1) % RECIPES.length;
            level.setBlock(pos, state.setValue(RECIPE, r), 3);
            level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.6F, 1.3F);
            player.displayClientMessage(Component.translatable("lapobla.coffee.recipe", NAMES[r], needsText(r)).withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }
        if (cup(r) == Items.AIR) {
            player.displayClientMessage(Component.translatable("lapobla.coffee.unavailable").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        String missing = missing(player, r);
        if (missing != null) {
            player.displayClientMessage(Component.translatable("lapobla.coffee.missing", NAMES[r], missing).withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        long cprice = ShopPrices.price(((net.minecraft.server.level.ServerLevel) level).getServer(), "cafe_" + r);
        if (cprice > 0 && !player.getAbilities().instabuild) {
            if (Pay.charge((net.minecraft.server.level.ServerPlayer) player, cprice, null) == null) {
                player.displayClientMessage(Component.translatable("lapobla.shop.no_money", com.voranix.lapobla.economy.Money.pesos(cprice)).withStyle(ChatFormatting.RED), true);
                return InteractionResult.CONSUME;
            }
        }
        if (!player.getAbilities().instabuild) {
            for (int k = 1; k < RECIPES[r].length; k++) take(player, RECIPES[r][k]);
        }
        level.setBlock(pos, state.setValue(BREWING, true), 3);
        level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.8F, 0.8F);
        level.scheduleTick(pos, this, 80);
        player.displayClientMessage(Component.translatable("lapobla.coffee.brewing_what", NAMES[r]), true);
        return InteractionResult.CONSUME;
    }

    private static Item itemOf(String id) {
        if (id.equals("grano")) return com.voranix.lapobla.ModItems.COFFEE_BEANS.get();
        Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        return it == null ? Items.AIR : it;
    }

    private static String nameOf(String id) {
        return id.equals("grano") ? "Café en grano" : new ItemStack(itemOf(id)).getHoverName().getString();
    }

    private static String needsText(int r) {
        StringBuilder sb = new StringBuilder();
        for (int k = 1; k < RECIPES[r].length; k++) sb.append(k > 1 ? " + " : "").append(nameOf(RECIPES[r][k]));
        return sb.toString();
    }

    private static boolean matches(ItemStack s, String id) {
        if (s.isEmpty()) return false;
        if (id.equals("grano")) return s.is(com.voranix.lapobla.ModItems.COFFEE_BEANS.get()) || s.is(Items.COCOA_BEANS);
        return s.is(itemOf(id));
    }

    private static int count(Player p, String id) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (matches(s, id)) n += s.getCount();
        if (matches(p.getOffhandItem(), id)) n += p.getOffhandItem().getCount();
        return n;
    }

    private static String missing(Player p, int r) {
        StringBuilder sb = new StringBuilder();
        for (int k = 1; k < RECIPES[r].length; k++) {
            if (count(p, RECIPES[r][k]) < 1) sb.append(sb.length() > 0 ? ", " : "").append(nameOf(RECIPES[r][k]));
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    private static void take(Player p, String id) {
        if (id.equals("grano")) {                              // primero el cafe en grano, luego el cacao
            for (ItemStack s : p.getInventory().items) if (s.is(com.voranix.lapobla.ModItems.COFFEE_BEANS.get())) { s.shrink(1); return; }
        }
        for (ItemStack s : p.getInventory().items) if (matches(s, id)) { s.shrink(1); return; }
        if (matches(p.getOffhandItem(), id)) p.getOffhandItem().shrink(1);
    }

    private static Item cup(int r) {
        Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation("cocteleria", RECIPES[r][0]));
        return it == null ? Items.AIR : it;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(BREWING)) return;
        level.setBlock(pos, state.setValue(BREWING, false), 3);
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.8F, 1.6F);
        Direction f = state.getValue(FACING);
        Block.popResource(level, pos.relative(f), new ItemStack(cup(state.getValue(RECIPE))));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(BREWING) && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 0, 0.02, 0);
            level.addParticle(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 0, 0, 0);
        }
    }
}
