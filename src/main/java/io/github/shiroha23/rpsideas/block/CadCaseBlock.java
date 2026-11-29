package io.github.shiroha23.rpsideas.block;

import com.mojang.serialization.MapCodec;
import io.github.shiroha23.rpsideas.block.entity.CadCaseBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A small case that holds a CAD (left slot) and a socketable item or spell holder (right slot).
 * Sneak-use opens or closes it, as does a redstone signal. Click an open case to put in or take out
 * the item on that side. The contents stay in the item when it is broken.
 */
public class CadCaseBlock extends HorizontalDirectionalBlock implements EntityBlock {

    public static final MapCodec<CadCaseBlock> CODEC = simpleCodec(p -> new CadCaseBlock(DyeColor.WHITE, p));
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    private static final VoxelShape NORTH_SOUTH = Block.box(0.5, 0, 3.5, 15.5, 4.5, 12.5);
    private static final VoxelShape EAST_WEST = Block.box(3.5, 0, 0.5, 12.5, 4.5, 15.5);

    private final DyeColor color;

    public CadCaseBlock(DyeColor color, Properties properties) {
        super(properties);
        this.color = color;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(OPEN, false).setValue(POWERED, false));
    }

    public DyeColor color() {
        return color;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, POWERED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean powered = context.getLevel().hasNeighborSignal(context.getClickedPos());
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(OPEN, powered).setValue(POWERED, powered);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NORTH_SOUTH : EAST_WEST;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
            net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos)
                ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos,
            boolean movedByPiston) {
        if (level.isClientSide()) {
            return;
        }
        boolean wasPowered = state.getValue(POWERED);
        boolean isPowered = level.hasNeighborSignal(pos);
        if (isPowered == wasPowered) {
            return;
        }
        BlockState next = state.setValue(POWERED, isPowered);
        // A signal change only moves the lid if it was in the position the old signal would have put it
        if (state.getValue(OPEN) == wasPowered) {
            next = next.setValue(OPEN, isPowered);
            playSound(level, pos, !isPowered);
        }
        level.setBlock(pos, next, Block.UPDATE_CLIENTS);
    }

    private static void playSound(Level level, BlockPos pos, boolean closing) {
        level.playSound(null, pos, closing ? SoundEvents.WOODEN_DOOR_CLOSE : SoundEvents.WOODEN_DOOR_OPEN,
                SoundSource.BLOCKS, 1F, 1F);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide()) {
                boolean wasOpen = state.getValue(OPEN);
                level.setBlock(pos, state.setValue(OPEN, !wasOpen), Block.UPDATE_CLIENTS);
                playSound(level, pos, wasOpen);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return click(state, level, pos, player, InteractionHand.MAIN_HAND, hit)
                ? InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (player.isSecondaryUseActive()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return click(state, level, pos, player, hand, hit)
                ? ItemInteractionResult.sidedSuccess(level.isClientSide())
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static boolean click(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (!state.getValue(OPEN) || !(level.getBlockEntity(pos) instanceof CadCaseBlockEntity entity)) {
            return false;
        }
        double localX = hit.getLocation().x - pos.getX();
        double localZ = hit.getLocation().z - pos.getZ();
        return entity.click(slotAt(state.getValue(FACING), localX, localZ), player, hand);
    }

    /** Slot 0 (CAD) is on the case's left, slot 1 on its right, as seen from the front. */
    static int slotAt(Direction facing, double x, double z) {
        double across = switch (facing) {
            case NORTH -> 1 - x;
            case SOUTH -> x;
            case EAST -> 1 - z;
            case WEST -> z;
            default -> x;
        };
        return across < 0.5 ? 1 : 0;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CadCaseBlockEntity(pos, state);
    }
}
