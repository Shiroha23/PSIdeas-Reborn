package io.github.shiroha23.rpsideas.spell.operator.bitwise;

import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.param.ParamNumber;
import vazkii.psi.api.spell.piece.PieceOperator;

/**
 * Integer bitwise operators (radix numerics). Numbers are truncated to 32-bit ints, as in the original mod.
 *
 * @author WireSegal (original implementation)
 */
public final class PieceBitwiseOperators {

    private PieceBitwiseOperators() {}

    /** Two required inputs and an optional third, combined left to right. */
    public abstract static class Ternary extends PieceOperator {

        private SpellParam<Number> num1;
        private SpellParam<Number> num2;
        private SpellParam<Number> num3;

        protected Ternary(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(num1 = new ParamNumber(SpellParam.GENERIC_NAME_NUMBER1, SpellParam.RED, false, false));
            addParam(num2 = new ParamNumber(SpellParam.GENERIC_NAME_NUMBER2, SpellParam.GREEN, false, false));
            addParam(num3 = new ParamNumber(SpellParam.GENERIC_NAME_NUMBER3, SpellParam.GREEN, true, false));
        }

        /** Value an unconnected third input takes, so that it does not change the result. */
        protected abstract int identity();

        protected abstract int apply(int a, int b);

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            int a = (int) RPSSpellHelpers.getNumber(this, context, num1, identity());
            int b = (int) RPSSpellHelpers.getNumber(this, context, num2, identity());
            int c = (int) RPSSpellHelpers.getNumber(this, context, num3, identity());
            return (double) apply(apply(a, b), c);
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }

    /** Number and shift amount. */
    public abstract static class Shift extends PieceOperator {

        private SpellParam<Number> num1;
        private SpellParam<Number> num2;

        protected Shift(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(num1 = new ParamNumber(SpellParam.GENERIC_NAME_NUMBER1, SpellParam.RED, false, false));
            addParam(num2 = new ParamNumber(SpellParam.GENERIC_NAME_NUMBER2, SpellParam.GREEN, false, false));
        }

        protected abstract int apply(int value, int amount);

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            int a = (int) RPSSpellHelpers.getNumber(this, context, num1, 0);
            int b = (int) RPSSpellHelpers.getNumber(this, context, num2, 0);
            return (double) apply(a, b);
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }

    public static class And extends Ternary {
        public And(Spell spell) {
            super(spell);
        }

        @Override
        protected int identity() {
            return -1;
        }

        @Override
        protected int apply(int a, int b) {
            return a & b;
        }
    }

    public static class Or extends Ternary {
        public Or(Spell spell) {
            super(spell);
        }

        @Override
        protected int identity() {
            return 0;
        }

        @Override
        protected int apply(int a, int b) {
            return a | b;
        }
    }

    public static class Xor extends Ternary {
        public Xor(Spell spell) {
            super(spell);
        }

        @Override
        protected int identity() {
            return 0;
        }

        @Override
        protected int apply(int a, int b) {
            return a ^ b;
        }
    }

    public static class ShiftLeft extends Shift {
        public ShiftLeft(Spell spell) {
            super(spell);
        }

        @Override
        protected int apply(int value, int amount) {
            return value << amount;
        }
    }

    public static class ShiftRight extends Shift {
        public ShiftRight(Spell spell) {
            super(spell);
        }

        @Override
        protected int apply(int value, int amount) {
            return value >> amount;
        }
    }

    public static class LogicalShiftRight extends Shift {
        public LogicalShiftRight(Spell spell) {
            super(spell);
        }

        @Override
        protected int apply(int value, int amount) {
            return value >>> amount;
        }
    }

    public static class Not extends PieceOperator {

        private SpellParam<Number> num;

        public Not(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(num = new ParamNumber(SpellParam.GENERIC_NAME_NUMBER, SpellParam.RED, false, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            return (double) ~(int) RPSSpellHelpers.getNumber(this, context, num, 0);
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }
}
