package io.github.shiroha23.rpsideas.spell.operator.string;

import io.github.shiroha23.rpsideas.spell.base.RPSErrors;
import io.github.shiroha23.rpsideas.spell.base.RPSParams;
import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellMetadata;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.StatLabel;
import vazkii.psi.api.spell.param.ParamAny;
import vazkii.psi.api.spell.param.ParamNumber;
import vazkii.psi.api.spell.param.ParamVector;
import vazkii.psi.api.spell.piece.PieceOperator;

import java.util.IllegalFormatException;
import java.util.Optional;

/** Pieces that read their own comment, build strings or read sign text. */
public final class PieceStringOperators {

    private PieceStringOperators() {}

    /** Base for pieces that need a non-empty comment to compile. */
    public abstract static class CommentPiece extends PieceOperator {

        protected CommentPiece(Spell spell) {
            super(spell);
        }

        protected void requireComment() throws SpellCompilationException {
            if (comment == null || comment.isEmpty()) {
                throw new SpellCompilationException(RPSErrors.NAN_COMMENT, x, y);
            }
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            requireComment();
        }
    }

    /** The comment text itself. */
    public static class GetComment extends CommentPiece {

        public GetComment(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.COMPLEXITY, null);
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            requireComment(); // free, like in the original mod
        }

        @Override
        public Object execute(SpellContext context) {
            return comment;
        }

        @Override
        public Class<?> getEvaluationType() {
            return String.class;
        }
    }

    /**
     * The comment parsed as a number. Accepts 0b / 0o / 0x prefixes and a leading 0 for octal,
     * or an explicit radix input.
     */
    public static class GetCommentNumber extends CommentPiece {

        private SpellParam<Number> base;

        public GetCommentNumber(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(base = new ParamNumber(RPSParams.RADIX, SpellParam.BLUE, true, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            if (comment == null || comment.isEmpty()) {
                throw new SpellRuntimeException(RPSErrors.NAN);
            }
            Number radixVal = getParamValue(context, base);
            int radix = radixVal == null ? 10 : radixVal.intValue();
            boolean any = radixVal == null;
            String text = comment.trim();
            if (text.startsWith("0b") && (any || radix == 2)) {
                radix = 2;
                text = text.substring(2);
            } else if (text.startsWith("0x") && (any || radix == 16)) {
                radix = 16;
                text = text.substring(2);
            } else if (text.startsWith("0o") && (any || radix == 8)) {
                radix = 8;
                text = text.substring(2);
            } else if (text.length() > 1 && text.startsWith("0") && text.charAt(1) != '.' && (any || radix == 8)) {
                radix = 8;
            }
            try {
                return parseDouble(text, radix);
            } catch (NumberFormatException e) {
                throw new SpellRuntimeException(RPSErrors.NAN);
            }
        }

        /** Parses a possibly fractional number in any radix from 2 to 36. */
        public static double parseDouble(String s, int radix) throws NumberFormatException {
            if (radix < Character.MIN_RADIX || radix > Character.MAX_RADIX) {
                radix = 10;
            }
            if (radix == 10) {
                return Double.parseDouble(s);
            }
            boolean negative = s.startsWith("-");
            if (negative || s.startsWith("+")) {
                s = s.substring(1);
            }
            int dot = s.indexOf('.');
            String whole = dot == -1 ? s : s.substring(0, dot);
            String fraction = dot == -1 ? "" : s.substring(dot + 1);
            if (whole.isEmpty() && fraction.isEmpty()) {
                throw new NumberFormatException("Empty number");
            }
            double value = 0;
            for (char c : whole.toCharArray()) {
                value = value * radix + digit(c, radix, s);
            }
            double scale = 1;
            for (char c : fraction.toCharArray()) {
                scale /= radix;
                value += digit(c, radix, s) * scale;
            }
            return negative ? -value : value;
        }

        private static int digit(char c, int radix, String s) {
            int d = Character.digit(c, radix);
            if (d < 0) {
                throw new NumberFormatException("Invalid symbol " + c + " in " + s);
            }
            return d;
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }

    /** The comment evaluated as a math expression, see {@link CommentExpressions}. */
    public static class EvaluateComment extends CommentPiece {

        public EvaluateComment(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.COMPLEXITY, new StatLabel(2));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            meta.addStat(EnumSpellStat.COMPLEXITY, 2);
            requireComment();
            if (CommentExpressions.evaluate(comment).isEmpty()) {
                throw new SpellCompilationException(RPSErrors.NAN_COMMENT, x, y);
            }
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            if (comment == null || comment.isEmpty()) {
                throw new SpellRuntimeException(RPSErrors.NAN);
            }
            Optional<Double> value = CommentExpressions.evaluate(comment);
            if (value.isEmpty()) {
                throw new SpellRuntimeException(RPSErrors.NAN);
            }
            return value.get();
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }

    /** {@link String#format} with the comment as the format string and up to three arguments. */
    public static class CommentFormat extends CommentPiece {

        private SpellParam<SpellParam.Any> param1;
        private SpellParam<SpellParam.Any> param2;
        private SpellParam<SpellParam.Any> param3;

        public CommentFormat(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.COMPLEXITY, null);
        }

        @Override
        public void initParams() {
            addParam(param1 = new ParamAny(RPSParams.PARAM1, SpellParam.RED, false));
            addParam(param2 = new ParamAny(RPSParams.PARAM2, SpellParam.BLUE, true));
            addParam(param3 = new ParamAny(RPSParams.PARAM3, SpellParam.GREEN, true));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            requireComment(); // free, like in the original mod
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            Object o1 = getParamValue(context, param1);
            Object o2 = getParamValue(context, param2);
            Object o3 = getParamValue(context, param3);
            if (o1 == null) {
                throw new SpellRuntimeException(RPSErrors.NULL_STRING);
            }
            try {
                if (o2 == null) {
                    return String.format(comment, o1);
                }
                return o3 == null ? String.format(comment, o1, o2) : String.format(comment, o1, o2, o3);
            } catch (IllegalFormatException e) {
                throw new SpellRuntimeException(RPSErrors.NULL_STRING);
            }
        }

        @Override
        public Class<?> getEvaluationType() {
            return String.class;
        }
    }

    /** Joins the text of two values with a separator. */
    public abstract static class Join extends PieceOperator {

        private SpellParam<SpellParam.Any> param1;
        private SpellParam<SpellParam.Any> param2;
        private final String separator;

        protected Join(Spell spell, String separator) {
            super(spell);
            this.separator = separator;
        }

        @Override
        public void initParams() {
            addParam(param1 = new ParamAny(RPSParams.PARAM1, SpellParam.RED, false));
            addParam(param2 = new ParamAny(RPSParams.PARAM2, SpellParam.BLUE, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            Object p1 = getParamValue(context, param1);
            Object p2 = getParamValue(context, param2);
            if (p1 == null || p2 == null) {
                return "null";
            }
            return p1 + separator + p2;
        }

        @Override
        public Class<?> getEvaluationType() {
            return String.class;
        }
    }

    public static class Concatenate extends Join {
        public Concatenate(Spell spell) {
            super(spell, "");
        }
    }

    public static class JoinWithSpace extends Join {
        public JoinWithSpace(Spell spell) {
            super(spell, " ");
        }
    }

    /** Text on the front of a sign, all lines joined. */
    public static class GetSignText extends PieceOperator {

        private SpellParam<Vector3> position;

        public GetSignText(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.BLUE, false, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            BlockPos pos = RPSSpellHelpers.getBlockPos(this, context, position);
            if (!(context.caster.level().getBlockEntity(pos) instanceof SignBlockEntity sign)) {
                return "";
            }
            StringBuilder text = new StringBuilder();
            net.minecraft.world.level.block.entity.SignText front = sign.getFrontText();
            for (Component line : front.getMessages(false)) {
                text.append(line.getString());
            }
            return text.toString();
        }

        @Override
        public Class<?> getEvaluationType() {
            return String.class;
        }
    }
}
