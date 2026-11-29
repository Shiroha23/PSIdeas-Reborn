package io.github.shiroha23.rpsideas.block;

import io.github.shiroha23.rpsideas.block.entity.ConjuredBlockEntity;
import io.github.shiroha23.rpsideas.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The invisible blocks conjured by this mod's tricks. They are drawn only with particles by their
 * {@link ConjuredBlockEntity}, drop nothing and vanish when their timer runs out.
 */
public class ConjuredBlock extends Block implements EntityBlock {

    public static final BooleanProperty BLOCK_UP = BooleanProperty.create("block_up");
    public static final BooleanProperty BLOCK_DOWN = BooleanProperty.create("block_down");
    public static final BooleanProperty BLOCK_NORTH = BooleanProperty.create("block_north");
    public static final BooleanProperty BLOCK_SOUTH = BooleanProperty.create("block_south");
    public static final BooleanProperty BLOCK_WEST = BooleanProperty.create("block_west");
    public static final BooleanProperty BLOCK_EAST = BooleanProperty.create("block_east");

    private static final VoxelShape SMALL = Block.box(4, 4, 4, 12, 12, 12);

    public enum Kind {
        /** Ethereal: full-block outline you can walk through. */
        ETHEREAL(false, true, false),
        /** Solid block that falls like sand. */
        GRAVITY(true, true, false),
        /** Solid block that emits a full redstone signal. */
        PULSAR(true, true, true),
        /** Small light that emits a full redstone signal. */
        PULSAR_LIGHT(false, false, true),
        /** Small light that draws rays of particles. */
        STAR(false, false, false);

        public final boolean solid;
        public final boolean fullShape;
        public final boolean redstone;

        Kind(boolean solid, boolean fullShape, boolean redstone) {
            this.solid = solid;
            this.fullShape = fullShape;
            this.redstone = redstone;
        }
    }

    private final Kind kind;

    public ConjuredBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any()
                .setValue(BLOCK_UP, false).setValue(BLOCK_DOWN, false)
                .setValue(BLOCK_NORTH, false).setValue(BLOCK_SOUTH, false)
                .setValue(BLOCK_WEST, false).setValue(BLOCK_EAST, false));
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BLOCK_UP, BLOCK_DOWN, BLOCK_NORTH, BLOCK_SOUTH, BLOCK_WEST, BLOCK_EAST);
    }

    public static BooleanProperty propertyFor(Direction direction) {
        return switch (direction) {
            case UP -> BLOCK_UP;
            case DOWN -> BLOCK_DOWN;
            case NORTH -> BLOCK_NORTH;
            case SOUTH -> BLOCK_SOUTH;
            case WEST -> BLOCK_WEST;
            case EAST -> BLOCK_EAST;
        };
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction facing, BlockState facingState, LevelAccessor level,
            BlockPos pos, BlockPos facingPos) {
        if (kind == Kind.GRAVITY) {
            level.scheduleTick(pos, this, 2);
        }
        return state.setValue(propertyFor(facing), facingState.is(this));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (kind == Kind.GRAVITY) {
            level.scheduleTick(pos, this, 2);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (kind == Kind.GRAVITY) {
            fall(state, level, pos);
        }
    }

    private void fall(BlockState state, ServerLevel level, BlockPos pos) {
        if (!FallingBlock.isFree(level.getBlockState(pos.below())) || pos.getY() <= level.getMinBuildHeight()) {
            return;
        }
        CompoundTag data = null;
        if (level.getBlockEntity(pos) instanceof ConjuredBlockEntity conjured) {
            data = conjured.saveWithoutMetadata(level.registryAccess());
            data.putLong(ConjuredBlockEntity.TAG_FELL_AT, level.getGameTime());
        }
        FallingBlockEntity falling = FallingBlockEntity.fall(level, pos, state);
        falling.dropItem = false;
        falling.blockData = data;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return kind.fullShape ? Shapes.block() : SMALL;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return kind.solid ? Shapes.block() : Shapes.empty();
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1F;
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return kind.redstone;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return kind.redstone ? 15 : 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConjuredBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != ModBlocks.CONJURED_BLOCK_ENTITY.get()) {
            return null;
        }
        return level.isClientSide()
                ? (lvl, pos, st, be) -> ((ConjuredBlockEntity) be).clientTick()
                : (lvl, pos, st, be) -> ((ConjuredBlockEntity) be).serverTick();
    }
}
