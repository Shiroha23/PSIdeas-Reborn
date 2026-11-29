package io.github.shiroha23.rpsideas.spell.selector;

import io.github.shiroha23.rpsideas.spell.base.RPSErrors;
import io.github.shiroha23.rpsideas.spell.base.RPSParams;
import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellMetadata;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.StatLabel;
import vazkii.psi.api.spell.param.ParamEntity;
import vazkii.psi.api.spell.param.ParamEntityListWrapper;
import vazkii.psi.api.spell.param.ParamNumber;
import vazkii.psi.api.spell.param.ParamVector;
import vazkii.psi.api.spell.piece.PieceSelector;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;
import vazkii.psi.common.entity.EntitySpellCharge;

import java.util.List;

/** Entity list selectors and other simple selectors. */
public final class PieceSelectors {

    private PieceSelectors() {}

    private static AABB around(Vector3 center, double radius) {
        return new AABB(center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
    }

    public static class EmptyList extends PieceSelector {

        public EmptyList(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.COMPLEXITY, null);
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            // Free, like in the original mod
        }

        @Override
        public Object execute(SpellContext context) {
            return EntityListWrapper.EMPTY;
        }

        @Override
        public Class<?> getEvaluationType() {
            return EntityListWrapper.class;
        }
    }

    /** The entity at an index of a list. */
    public static class ListFilter extends PieceSelector {

        private SpellParam<EntityListWrapper> list;
        private SpellParam<Number> num;

        public ListFilter(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.COMPLEXITY, new StatLabel(2));
        }

        @Override
        public void initParams() {
            addParam(list = new ParamEntityListWrapper(SpellParam.GENERIC_NAME_LIST, SpellParam.CYAN, false, false));
            addParam(num = new ParamNumber(SpellParam.GENERIC_NAME_NUMBER, SpellParam.PURPLE, false, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            meta.addStat(EnumSpellStat.COMPLEXITY, 1);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            int index = (int) RPSSpellHelpers.getNumber(this, context, num, 0);
            EntityListWrapper listVal = RPSSpellHelpers.ensureNonEmptyList(this, context, list);
            if (index < 0 || index >= listVal.size()) {
                throw new SpellRuntimeException(RPSErrors.OUT_OF_BOUNDS);
            }
            return listVal.get(index);
        }

        @Override
        public Class<?> getEvaluationType() {
            return Entity.class;
        }
    }

    /** Entities within a radius of the viewer that the viewer has line of sight to. */
    public static class VisibleEntities extends PieceSelector {

        private SpellParam<Entity> viewer;
        private SpellParam<Number> radius;

        public VisibleEntities(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(viewer = new ParamEntity(RPSParams.VIEWER, SpellParam.RED, false, false));
            addParam(radius = new ParamNumber(SpellParam.GENERIC_NAME_RADIUS, SpellParam.GREEN, false, true));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            RPSSpellHelpers.ensurePositiveAndNonzero(this, radius, 0);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            LivingEntity living = RPSSpellHelpers.ensureLiving(this, context, viewer);
            double radiusVal = RPSSpellHelpers.getBoundedNumber(this, context, radius, SpellContext.MAX_DISTANCE);
            Vector3 pos = Vector3.fromEntity(living);
            if (!context.isInRadius(pos)) {
                throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
            }
            List<Entity> found = context.caster.level().getEntitiesOfClass(Entity.class, around(pos, radiusVal),
                    e -> e != context.caster && e != context.focalPoint && e != living
                            && context.isInRadius(e) && living.hasLineOfSight(e));
            return EntityListWrapper.make(found);
        }

        @Override
        public Class<?> getEvaluationType() {
            return EntityListWrapper.class;
        }
    }

    /** The digit set with the Keypad (0-9). */
    public static class KeypadDigit extends PieceSelector {

        public KeypadDigit(Spell spell) {
            super(spell);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            var data = vazkii.psi.common.core.handler.PlayerDataHandler.get(context.caster).getCustomData();
            if (!data.contains(io.github.shiroha23.rpsideas.item.RPSTools.TAG_KEYPAD)) {
                throw new SpellRuntimeException(RPSErrors.NO_DIGIT);
            }
            return (double) data.getInt(io.github.shiroha23.rpsideas.item.RPSTools.TAG_KEYPAD);
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }

    /** World game time in ticks. */
    public static class EidosTimestamp extends PieceSelector {

        public EidosTimestamp(Spell spell) {
            super(spell);
        }

        @Override
        public Object execute(SpellContext context) {
            return (double) context.caster.level().getGameTime();
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }

    /** How many of the caster's own spell charges are near a position. */
    public static class NumberCharges extends PieceSelector {

        private SpellParam<Vector3> position;
        private SpellParam<Number> radius;

        public NumberCharges(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.BLUE, false, false));
            addParam(radius = new ParamNumber(SpellParam.GENERIC_NAME_RADIUS, SpellParam.GREEN, true, true));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            RPSSpellHelpers.ensurePositiveAndNonzero(this, radius, SpellContext.MAX_DISTANCE);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            Vector3 positionVal = RPSSpellHelpers.getVector(this, context, position, true);
            double radiusVal = RPSSpellHelpers.getBoundedNumber(this, context, radius, SpellContext.MAX_DISTANCE);
            List<EntitySpellCharge> charges = context.caster.level().getEntitiesOfClass(EntitySpellCharge.class,
                    around(positionVal, radiusVal),
                    e -> context.isInRadius(e) && e.getOwner() == context.caster);
            return (double) charges.size();
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }
}
