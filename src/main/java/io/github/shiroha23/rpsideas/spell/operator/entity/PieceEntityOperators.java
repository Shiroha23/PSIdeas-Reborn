package io.github.shiroha23.rpsideas.spell.operator.entity;

import io.github.shiroha23.rpsideas.spell.base.RPSParams;
import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellMetadata;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.StatLabel;
import vazkii.psi.api.spell.param.ParamEntity;
import vazkii.psi.api.spell.param.ParamVector;
import vazkii.psi.api.spell.piece.PieceOperator;

/** Entity and position queries. */
public final class PieceEntityOperators {

    private PieceEntityOperators() {}

    /** Distance from a position straight down to the first block with a solid top face. */
    public static class DistanceFromGround extends PieceOperator {

        private SpellParam<Vector3> target;

        public DistanceFromGround(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(target = new ParamVector(SpellParam.GENERIC_NAME_TARGET, SpellParam.BLUE, false, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            Vector3 targetVal = RPSSpellHelpers.getVector(this, context, target, true);
            Level level = context.caster.level();
            int minY = level.getMinBuildHeight();
            if (targetVal.y < minY) {
                throw new SpellRuntimeException(SpellRuntimeException.NEGATIVE_NUMBER);
            }
            BlockPos.MutableBlockPos pointer = targetVal.toBlockPos().mutable();
            pointer.setY(Math.min(pointer.getY(), level.getMaxBuildHeight()));
            while (pointer.getY() > minY) {
                pointer.move(Direction.DOWN);
                BlockState state = level.getBlockState(pointer);
                if (state.isFaceSturdy(level, pointer, Direction.UP)) {
                    break;
                }
            }
            return targetVal.y - (pointer.getY() + 1);
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }

    /** 1 if the target has any active potion effect, otherwise 0. */
    public static class AffectedByPotions extends PieceOperator {

        private SpellParam<Entity> entity;

        public AffectedByPotions(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(entity = new ParamEntity(SpellParam.GENERIC_NAME_TARGET, SpellParam.RED, false, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            LivingEntity living = RPSSpellHelpers.ensureLiving(this, context, entity);
            return living.getActiveEffects().isEmpty() ? 0.0 : 1.0;
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }

    public static class MaxHealth extends PieceOperator {

        private SpellParam<Entity> entity;

        public MaxHealth(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(entity = new ParamEntity(SpellParam.GENERIC_NAME_TARGET, SpellParam.RED, false, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            return (double) RPSSpellHelpers.ensureLiving(this, context, entity).getMaxHealth();
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }

    /** 1 if the viewer has line of sight to the viewed entity, otherwise 0. */
    public static class IsVisible extends PieceOperator {

        private SpellParam<Entity> viewer;
        private SpellParam<Entity> viewed;

        public IsVisible(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(viewer = new ParamEntity(RPSParams.VIEWER, SpellParam.BLUE, false, false));
            addParam(viewed = new ParamEntity(RPSParams.VIEWED, SpellParam.RED, false, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            LivingEntity viewerEntity = RPSSpellHelpers.ensureLiving(this, context, viewer);
            Entity viewedEntity = RPSSpellHelpers.ensureEntity(this, context, viewed);
            return viewerEntity.hasLineOfSight(viewedEntity) ? 1.0 : 0.0;
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }

    /** Damage value of the item in the caster's target slot (0 for undamaged or undamageable items). */
    public static class GetDamage extends PieceOperator {

        public GetDamage(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.COMPLEXITY, new StatLabel(2));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            meta.addStat(EnumSpellStat.COMPLEXITY, 2);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            ItemStack stack = context.caster.getInventory().getItem(context.getTargetSlot());
            return stack.isEmpty() ? 0.0 : (double) stack.getDamageValue();
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }
}
