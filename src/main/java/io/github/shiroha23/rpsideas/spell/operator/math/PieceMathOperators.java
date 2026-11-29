package io.github.shiroha23.rpsideas.spell.operator.math;

import io.github.shiroha23.rpsideas.spell.base.RPSParams;
import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellMetadata;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.StatLabel;
import vazkii.psi.api.spell.param.ParamNumber;
import vazkii.psi.api.spell.piece.PieceOperator;

/** Small numeric operators: angle conversion, truncation, radix display and digit swizzling. */
public final class PieceMathOperators {

    private PieceMathOperators() {}

    public static class ToDegrees extends PieceOperator {

        private SpellParam<Number> num;

        public ToDegrees(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(num = new ParamNumber(RPSParams.RADIAN, SpellParam.BLUE, false, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            return Math.toDegrees(RPSSpellHelpers.getNumber(this, context, num, 0));
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }

    public static class ToRadians extends PieceOperator {

        private SpellParam<Number> num;

        public ToRadians(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(num = new ParamNumber(RPSParams.DEGREE, SpellParam.BLUE, false, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            return Math.toRadians(RPSSpellHelpers.getNumber(this, context, num, 0));
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }

    /** Drops the fractional part, rounding towards zero. */
    public static class Truncate extends PieceOperator {

        private SpellParam<Number> num;

        public Truncate(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(num = new ParamNumber(SpellParam.GENERIC_NAME_NUMBER, SpellParam.BLUE, false, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            return (double) (long) RPSSpellHelpers.getNumber(this, context, num, 0);
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }

    /** Writes an integer in the given radix, as a string. Costs no complexity. */
    public static class VisualizeNumber extends PieceOperator {

        private SpellParam<Number> num;
        private SpellParam<Number> radix;

        public VisualizeNumber(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.COMPLEXITY, null);
        }

        @Override
        public void initParams() {
            addParam(num = new ParamNumber(SpellParam.GENERIC_NAME_NUMBER, SpellParam.RED, false, false));
            addParam(radix = new ParamNumber(RPSParams.RADIX, SpellParam.BLUE, false, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            // Free, like in the original mod
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            int value = (int) RPSSpellHelpers.getNumber(this, context, num, 0);
            int base = (int) RPSSpellHelpers.getNumber(this, context, radix, 10);
            return Integer.toString(value, base);
        }

        @Override
        public Class<?> getEvaluationType() {
            return String.class;
        }
    }

    /**
     * Rebuilds a number from its own digits. Each decimal digit of the mask picks a digit of the
     * number (1 = least significant), so a mask of 123 reverses the last three digits.
     */
    public static class Swizzle extends PieceOperator {

        private SpellParam<Number> num;
        private SpellParam<Number> mask;
        private SpellParam<Number> base;

        public Swizzle(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.COMPLEXITY, new StatLabel(3));
        }

        @Override
        public void initParams() {
            addParam(num = new ParamNumber(SpellParam.GENERIC_NAME_NUMBER, SpellParam.GREEN, false, false));
            addParam(mask = new ParamNumber(SpellParam.GENERIC_NAME_MASK, SpellParam.BLUE, false, false));
            addParam(base = new ParamNumber(SpellParam.GENERIC_NAME_BASE, SpellParam.RED, true, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            meta.addStat(EnumSpellStat.COMPLEXITY, paramSides.get(base).isEnabled() ? 4 : 3);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            int n = (int) RPSSpellHelpers.getNumber(this, context, num, 0);
            int m = (int) RPSSpellHelpers.getNumber(this, context, mask, 0);
            int b = (int) RPSSpellHelpers.getNumber(this, context, base, 10);
            if (b < Character.MIN_RADIX) {
                throw new SpellRuntimeException(SpellRuntimeException.INVALID_BASE);
            }
            return (double) swizzle(n, m, b);
        }

        public static int swizzle(int n, int mask, int base) {
            int sign = Integer.compare(n * mask, 0);
            int[] digits = decompose(Math.abs(n), base);
            int[] picks = decompose(Math.abs(mask), 10);
            int[] result = new int[picks.length];
            for (int i = 0; i < result.length; i++) {
                int idx = picks[i];
                if (idx > 0 && idx <= digits.length) {
                    result[i] = digits[idx - 1];
                }
            }
            return sign * compose(result, base);
        }

        private static int compose(int[] digits, int base) {
            int n = 0;
            for (int i = digits.length - 1; i >= 0; i--) {
                n = n * base + digits[i];
            }
            return n;
        }

        /** Digits of {@code n} in {@code base}, least significant first. */
        private static int[] decompose(int n, int base) {
            if (n == 0) {
                return new int[] { 0 };
            }
            int size = 0;
            for (int rest = n; rest != 0; rest /= base) {
                size++;
            }
            int[] digits = new int[size];
            for (int i = 0; i < size; i++) {
                digits[i] = n % base;
                n /= base;
            }
            return digits;
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }
}
