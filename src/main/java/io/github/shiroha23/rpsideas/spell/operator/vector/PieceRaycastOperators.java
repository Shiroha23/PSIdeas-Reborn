package io.github.shiroha23.rpsideas.spell.operator.vector;

import io.github.shiroha23.rpsideas.spell.base.BlockRaycast;
import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import net.minecraft.world.phys.BlockHitResult;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.param.ParamNumber;
import vazkii.psi.api.spell.param.ParamVector;
import vazkii.psi.api.spell.piece.PieceOperator;

/**
 * Strong and weak variants of Psi's vector raycast operators. Each one returns either the hit
 * block's position or the axial vector of the side that was hit.
 */
public final class PieceRaycastOperators {

    private PieceRaycastOperators() {}

    public abstract static class Base extends PieceOperator {

        private SpellParam<Vector3> origin;
        private SpellParam<Vector3> ray;
        private SpellParam<Number> max;

        private final BlockRaycast.Mode mode;
        private final boolean axis;

        protected Base(Spell spell, BlockRaycast.Mode mode, boolean axis) {
            super(spell);
            this.mode = mode;
            this.axis = axis;
        }

        @Override
        public void initParams() {
            addParam(origin = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.BLUE, false, false));
            addParam(ray = new ParamVector(SpellParam.GENERIC_NAME_RAY, SpellParam.GREEN, false, false));
            addParam(max = new ParamNumber(SpellParam.GENERIC_NAME_MAX, SpellParam.PURPLE, true, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            Vector3 originVal = RPSSpellHelpers.getVector(this, context, origin, false);
            Vector3 rayVal = RPSSpellHelpers.getVector(this, context, ray, false);
            double length = RPSSpellHelpers.getBoundedNumber(this, context, max, SpellContext.MAX_DISTANCE);
            BlockHitResult hit = BlockRaycast.cast(context.caster, originVal, rayVal, length, mode);
            return axis ? BlockRaycast.sideOf(hit) : BlockRaycast.blockOf(hit);
        }

        @Override
        public Class<?> getEvaluationType() {
            return Vector3.class;
        }
    }

    public static class Strong extends Base {
        public Strong(Spell spell) {
            super(spell, BlockRaycast.Mode.STRONG, false);
        }
    }

    public static class StrongAxis extends Base {
        public StrongAxis(Spell spell) {
            super(spell, BlockRaycast.Mode.STRONG, true);
        }
    }

    public static class Weak extends Base {
        public Weak(Spell spell) {
            super(spell, BlockRaycast.Mode.WEAK, false);
        }
    }

    public static class WeakAxis extends Base {
        public WeakAxis(Spell spell) {
            super(spell, BlockRaycast.Mode.WEAK, true);
        }
    }
}
