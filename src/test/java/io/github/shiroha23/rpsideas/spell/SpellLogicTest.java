package io.github.shiroha23.rpsideas.spell;

import io.github.shiroha23.rpsideas.spell.operator.math.PieceMathOperators;
import io.github.shiroha23.rpsideas.spell.operator.string.CommentExpressions;
import io.github.shiroha23.rpsideas.spell.operator.string.PieceStringOperators;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpellLogicTest {

    private static double eval(String expression) {
        return CommentExpressions.evaluate(expression).orElseThrow();
    }

    @Test
    void evaluatesArithmetic() {
        assertEquals(7.0, eval("1 + 2 * 3"));
        assertEquals(2.0, eval("SQRT(4)"));
        assertEquals(Math.PI * 2, eval("TAU"), 1e-12);
        assertEquals(Math.PI * 2, eval("τ"), 1e-12);
        assertEquals(1.618033988749895, eval("PHI"), 1e-12);
    }

    @Test
    void evaluatesBitFunctions() {
        assertEquals(4.0, eval("BITAND(12, 6)"));
        assertEquals(14.0, eval("BITOR(12, 6)"));
        assertEquals(10.0, eval("BITXOR(12, 6)"));
        assertEquals(48.0, eval("SHL(12, 2)"));
        assertEquals(3.0, eval("SHR(12, 2)"));
        assertEquals(-13.0, eval("BITNOT(12)"));
    }

    @Test
    void rejectsInvalidExpressions() {
        assertTrue(CommentExpressions.evaluate("1 +").isEmpty());
        assertTrue(CommentExpressions.evaluate("hello").isEmpty());
        assertTrue(CommentExpressions.evaluate("RANDOM()").isEmpty());
        assertTrue(CommentExpressions.evaluate("1 / 0").isEmpty());
    }

    @Test
    void parsesNumbersInAnyRadix() {
        assertEquals(255.0, PieceStringOperators.GetCommentNumber.parseDouble("ff", 16));
        assertEquals(5.0, PieceStringOperators.GetCommentNumber.parseDouble("101", 2));
        assertEquals(2.5, PieceStringOperators.GetCommentNumber.parseDouble("10.1", 2));
        assertEquals(-8.0, PieceStringOperators.GetCommentNumber.parseDouble("-10", 8));
        assertEquals(1.5, PieceStringOperators.GetCommentNumber.parseDouble("1.5", 10));
        assertThrows(NumberFormatException.class, () -> PieceStringOperators.GetCommentNumber.parseDouble("12", 2));
    }

    @Test
    void swizzlesDigits() {
        // Mask digits pick digits of the number, 1 = least significant
        assertEquals(321, PieceMathOperators.Swizzle.swizzle(123, 123, 10));
        assertEquals(111, PieceMathOperators.Swizzle.swizzle(123, 333, 10));
        assertEquals(-32, PieceMathOperators.Swizzle.swizzle(-123, 12, 10));
        assertEquals(0, PieceMathOperators.Swizzle.swizzle(0, 12, 10));
        assertEquals(0b01, PieceMathOperators.Swizzle.swizzle(0b10, 2, 2));
    }
}
