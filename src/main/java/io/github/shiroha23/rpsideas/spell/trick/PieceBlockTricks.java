package io.github.shiroha23.rpsideas.spell.trick;

import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.SpecialPlantable;
import net.neoforged.neoforge.event.level.BlockEvent;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellMetadata;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.StatLabel;
import vazkii.psi.api.spell.param.ParamNumber;
import vazkii.psi.api.spell.param.ParamVector;
import vazkii.psi.api.spell.piece.PieceTrick;
import vazkii.psi.common.spell.trick.block.PieceTrickPlaceBlock;

/** Tricks that change blocks in the world: freezing, rotating and planting. */
public final class PieceBlockTricks {

    private PieceBlockTricks() {}

    /** Whether the caster may change the block, asking other mods through a break event. */
    static boolean mayEdit(Player player, Level level, BlockPos pos) {
        if (!level.isLoaded(pos) || !level.mayInteract(player, pos)) {
            return false;
        }
        return !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, level.getBlockState(pos), player)).isCanceled();
    }

    /**
     * Water turns to ice, still lava to obsidian, flowing lava to cobblestone, snow layers grow,
     * and any other block with a solid top gets a layer of snow (except in hot dimensions).
     */
    public static class Freeze extends PieceTrick {

        private SpellParam<Vector3> position;

        public Freeze(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.POTENCY, new StatLabel(9));
            setStatLabel(EnumSpellStat.COST, new StatLabel(30));
        }

        @Override
        public void initParams() {
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.RED, false, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            meta.addStat(EnumSpellStat.POTENCY, 9);
            meta.addStat(EnumSpellStat.COST, 30);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            BlockPos pos = RPSSpellHelpers.getBlockPos(this, context, position);
            Level level = context.caster.level();
            if (mayEdit(context.caster, level, pos)) {
                freeze(level, pos);
            }
            return null;
        }

        public static void freeze(Level level, BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            FluidState fluid = state.getFluidState();
            if (state.is(Blocks.WATER) && fluid.isSource()) {
                level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
            } else if (state.is(Blocks.LAVA)) {
                level.setBlockAndUpdate(pos, (fluid.isSource() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).defaultBlockState());
            } else if (state.getBlock() instanceof SnowLayerBlock) {
                int layers = state.getValue(SnowLayerBlock.LAYERS);
                if (layers < SnowLayerBlock.MAX_HEIGHT) {
                    level.setBlockAndUpdate(pos, state.setValue(SnowLayerBlock.LAYERS, layers + 1));
                }
            } else if (!level.dimensionType().ultraWarm() && state.isFaceSturdy(level, pos, Direction.UP)) {
                BlockPos above = pos.above();
                BlockState stateAbove = level.getBlockState(above);
                if (stateAbove.canBeReplaced() && stateAbove.getFluidState().is(Fluids.EMPTY)) {
                    level.setBlockAndUpdate(above, Blocks.SNOW.defaultBlockState());
                }
            }
        }
    }

    /** Points a block's facing or axis property along a direction. */
    public static class Rotate extends PieceTrick {

        private SpellParam<Vector3> position;
        private SpellParam<Vector3> direction;

        public Rotate(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.COMPLEXITY, new StatLabel(3));
            setStatLabel(EnumSpellStat.COST, new StatLabel(2));
        }

        @Override
        public void initParams() {
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.BLUE, false, false));
            addParam(direction = new ParamVector(SpellParam.GENERIC_NAME_DIRECTION, SpellParam.GREEN, false, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            meta.addStat(EnumSpellStat.COMPLEXITY, 2);
            meta.addStat(EnumSpellStat.COST, 2);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            BlockPos pos = RPSSpellHelpers.getBlockPos(this, context, position);
            Vector3 dir = RPSSpellHelpers.getVector(this, context, direction, false);
            if (!dir.isAxial() || dir.isZero()) {
                throw new SpellRuntimeException(SpellRuntimeException.NON_AXIAL_VECTOR);
            }
            Direction facing = Direction.getNearest(dir.x, dir.y, dir.z);
            Level level = context.caster.level();
            if (!level.getBlockState(pos).isAir() && mayEdit(context.caster, level, pos)) {
                rotate(level, pos, facing);
            }
            return null;
        }

        public static boolean rotate(Level level, BlockPos pos, Direction facing) {
            BlockState state = level.getBlockState(pos);
            if (!canRotate(state, level, pos)) {
                return false;
            }
            BlockState rotated = withDirection(state, facing);
            if (rotated == null || rotated == state) {
                return false;
            }
            level.setBlockAndUpdate(pos, rotated);
            return true;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static BlockState withDirection(BlockState state, Direction facing) {
            for (Property<?> prop : state.getProperties()) {
                String name = prop.getName();
                if (!name.equals("facing") && !name.equals("axis")) {
                    continue;
                }
                if (prop.getValueClass() == Direction.class && prop.getPossibleValues().contains(facing)) {
                    return state.setValue((Property) prop, facing);
                }
                if (prop.getValueClass() == Direction.Axis.class && prop.getPossibleValues().contains(facing.getAxis())) {
                    return state.setValue((Property) prop, facing.getAxis());
                }
            }
            return null;
        }

        private static boolean canRotate(BlockState state, Level level, BlockPos pos) {
            if (state.getBlock() instanceof PistonBaseBlock) {
                return !state.getValue(BlockStateProperties.EXTENDED);
            }
            if (state.is(Blocks.PISTON_HEAD) || state.is(Blocks.MOVING_PISTON)) {
                return false;
            }
            return state.getDestroySpeed(level, pos) >= 0 && state.getPistonPushReaction() != PushReaction.DESTROY
                    && state.getPistonPushReaction() != PushReaction.BLOCK;
        }
    }

    /** Plants the seed, sapling or flower in the caster's target slot on top of a block. */
    public static class Plant extends PieceTrick {

        private SpellParam<Vector3> position;

        public Plant(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.POTENCY, new StatLabel(8));
            setStatLabel(EnumSpellStat.COST, new StatLabel(8));
        }

        @Override
        public void initParams() {
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.BLUE, false, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            meta.addStat(EnumSpellStat.POTENCY, 8);
            meta.addStat(EnumSpellStat.COST, 8);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            BlockPos pos = RPSSpellHelpers.getBlockPos(this, context, position);
            plant(context.caster, context.caster.level(), pos, context.getTargetSlot());
            return null;
        }

        /** Plants on top of {@code soil}. Returns whether something was planted. */
        public static boolean plant(Player player, Level level, BlockPos soil, int slot) {
            BlockPos plantPos = soil.above();
            if (!level.isLoaded(plantPos) || !level.mayInteract(player, plantPos)) {
                return false;
            }
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty() || !level.getBlockState(plantPos).canBeReplaced()) {
                return false;
            }
            boolean planted = false;
            if (stack.getItem() instanceof SpecialPlantable special) {
                if (special.canPlacePlantAtPosition(stack, level, plantPos, Direction.DOWN)) {
                    special.spawnPlantAtPosition(stack, level, plantPos, Direction.DOWN);
                    planted = true;
                }
            } else if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof BushBlock) {
                Block block = blockItem.getBlock();
                BlockState plantState = block.defaultBlockState();
                if (plantState.canSurvive(level, plantPos)) {
                    planted = level.setBlockAndUpdate(plantPos, plantState);
                }
            }
            if (planted) {
                PieceTrickPlaceBlock.removeFromInventory(player, stack, false);
            }
            return planted;
        }
    }

    public static class PlantSequence extends PieceTrick {

        private SpellParam<Vector3> position;
        private SpellParam<Vector3> target;
        private SpellParam<Number> maxBlocks;

        public PlantSequence(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.POTENCY, new StatLabel(SpellParam.GENERIC_NAME_MAX, true).mul(8));
            setStatLabel(EnumSpellStat.COST, new StatLabel(SpellParam.GENERIC_NAME_MAX, true).mul(8));
        }

        @Override
        public void initParams() {
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.BLUE, false, false));
            addParam(target = new ParamVector(SpellParam.GENERIC_NAME_TARGET, SpellParam.GREEN, false, false));
            addParam(maxBlocks = new ParamNumber(SpellParam.GENERIC_NAME_MAX, SpellParam.RED, false, true));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            double max = RPSSpellHelpers.ensurePositiveAndNonzero(this, maxBlocks, 0);
            meta.addStat(EnumSpellStat.POTENCY, (int) multiplySafe(max, 8));
            meta.addStat(EnumSpellStat.COST, (int) multiplySafe(max, 8));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            Vector3 positionVal = RPSSpellHelpers.getVector(this, context, position, true);
            Vector3 targetVal = RPSSpellHelpers.getVector(this, context, target, false);
            int max = (int) RPSSpellHelpers.getNumber(this, context, maxBlocks, 0);
            int length = Math.min((int) targetVal.mag(), max);
            Vector3 step = targetVal.copy().normalize();
            int slot = context.getTargetSlot();
            for (int i = 0; i < length; i++) {
                Vector3 at = positionVal.copy().add(step.copy().multiply(i));
                if (context.isInRadius(at)) {
                    Plant.plant(context.caster, context.caster.level(), at.toBlockPos(), slot);
                }
            }
            return null;
        }
    }
}
