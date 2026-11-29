package io.github.shiroha23.rpsideas.spell.operator.string;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.ezylang.evalex.EvaluationException;
import com.ezylang.evalex.Expression;
import com.ezylang.evalex.config.ExpressionConfiguration;
import com.ezylang.evalex.data.EvaluationValue;
import com.ezylang.evalex.functions.AbstractFunction;
import com.ezylang.evalex.functions.FunctionParameter;
import com.ezylang.evalex.parser.ParseException;
import com.ezylang.evalex.parser.Token;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;

/**
 * Evaluates math expressions written in a piece's comment, using EvalEx 3.
 * <p>
 * On top of EvalEx's standard operators and functions this adds the constants {@code TAU} and {@code PHI}
 * (and the Greek letters) and integer functions {@code BITAND}, {@code BITOR}, {@code BITXOR}, {@code SHL},
 * {@code SHR} and {@code BITNOT}. {@code RANDOM} is disabled so that a spell always evaluates the same way.
 * The original mod used EvalEx 2 word operators ({@code a and b}); EvalEx 3 only parses symbolic operators,
 * so those are functions now ({@code BITAND(a, b)}).
 */
public final class CommentExpressions {

    private static final BigDecimal TAU = new BigDecimal(
            "6.2831853071795864769252867665590057683943387987502116419498891846156328125724179972560696506842341359");
    private static final BigDecimal PHI = new BigDecimal(
            "1.6180339887498948482045868343656381177203091798057628621354486227052604628189024497072072041893911374");

    private static final ExpressionConfiguration CONFIG = createConfig();

    /** Results by expression text. Expressions have no variables, so the result never changes. */
    private static final Cache<String, Optional<Double>> CACHE = CacheBuilder.newBuilder()
            .expireAfterAccess(5, TimeUnit.MINUTES)
            .maximumSize(1024)
            .build();

    private CommentExpressions() {}

    /** The value of {@code text}, or empty when it is not a valid expression. */
    public static Optional<Double> evaluate(String text) {
        Optional<Double> cached = CACHE.getIfPresent(text);
        if (cached == null) {
            cached = compute(text);
            CACHE.put(text, cached);
        }
        return cached;
    }

    private static Optional<Double> compute(String text) {
        try {
            EvaluationValue value = new Expression(text, CONFIG).evaluate();
            if (!value.isNumberValue()) {
                return Optional.empty();
            }
            double result = value.getNumberValue().doubleValue();
            return Double.isFinite(result) ? Optional.of(result) : Optional.empty();
        } catch (EvaluationException | ParseException | RuntimeException e) {
            return Optional.empty();
        }
    }

    private static ExpressionConfiguration createConfig() {
        Map<String, EvaluationValue> constants = new HashMap<>(ExpressionConfiguration.StandardConstants);
        EvaluationValue tau = EvaluationValue.numberValue(TAU);
        EvaluationValue phi = EvaluationValue.numberValue(PHI);
        constants.put("TAU", tau);
        constants.put("PHI", phi);
        constants.put("τ", tau); // τ
        constants.put("φ", phi); // φ
        constants.put("π", constants.get("PI")); // π

        return ExpressionConfiguration.builder()
                .mathContext(MathContext.DECIMAL128)
                .defaultConstants(constants)
                .build()
                .withAdditionalFunctions(
                        Map.entry("BITAND", new Binary(BigInteger::and)),
                        Map.entry("BITOR", new Binary(BigInteger::or)),
                        Map.entry("BITXOR", new Binary(BigInteger::xor)),
                        Map.entry("SHL", new Binary((a, b) -> a.shiftLeft(b.intValue()))),
                        Map.entry("SHR", new Binary((a, b) -> a.shiftRight(b.intValue()))),
                        Map.entry("BITNOT", new Unary(BigInteger::not)),
                        Map.entry("RANDOM", new Disabled()));
    }

    @FunctionParameter(name = "a")
    @FunctionParameter(name = "b")
    private static final class Binary extends AbstractFunction {
        private final BinaryOperator<BigInteger> op;

        Binary(BinaryOperator<BigInteger> op) {
            this.op = op;
        }

        @Override
        public EvaluationValue evaluate(Expression expression, Token token, EvaluationValue... args) {
            BigInteger a = args[0].getNumberValue().toBigInteger();
            BigInteger b = args[1].getNumberValue().toBigInteger();
            return EvaluationValue.numberValue(new BigDecimal(op.apply(a, b)));
        }
    }

    @FunctionParameter(name = "a")
    private static final class Unary extends AbstractFunction {
        private final UnaryOperator<BigInteger> op;

        Unary(UnaryOperator<BigInteger> op) {
            this.op = op;
        }

        @Override
        public EvaluationValue evaluate(Expression expression, Token token, EvaluationValue... args) {
            return EvaluationValue.numberValue(new BigDecimal(op.apply(args[0].getNumberValue().toBigInteger())));
        }
    }

    private static final class Disabled extends AbstractFunction {
        @Override
        public EvaluationValue evaluate(Expression expression, Token token, EvaluationValue... args)
                throws EvaluationException {
            throw new EvaluationException(token, "Function is disabled");
        }
    }
}
