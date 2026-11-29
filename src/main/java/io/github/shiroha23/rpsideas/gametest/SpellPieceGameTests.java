package io.github.shiroha23.rpsideas.gametest;

import io.github.shiroha23.rpsideas.RPSIdeas;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellPiece;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * In-game checks for the spell pieces, run with {@code ./gradlew runGameTestServer}.
 * <p>
 * Each test puts the piece in the middle of a spell grid, places a Psi piece of the right type on
 * each input side and feeds the input values straight into the spell context, then executes the piece.
 */
@GameTestHolder(RPSIdeas.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpellPieceGameTests {

    private static final String TEMPLATE = "empty";
    private static final int X = 4;
    private static final int Y = 4;
    private static final SpellParam.Side[] SIDES = {
            SpellParam.Side.LEFT, SpellParam.Side.TOP, SpellParam.Side.BOTTOM, SpellParam.Side.RIGHT };

    private SpellPieceGameTests() {}

    /** Result of running one piece. */
    static final class Run {
        final Player player;
        final SpellPiece piece;
        final SpellContext context;

        Run(Player player, SpellPiece piece, SpellContext context) {
            this.player = player;
            this.piece = piece;
            this.context = context;
        }

        Object execute() throws SpellRuntimeException {
            return piece.execute(context);
        }
    }

    /**
     * Sets up {@code name} with the given inputs, in the piece's parameter order. A {@code null}
     * input leaves that parameter unconnected.
     */
    private static Run setup(GameTestHelper helper, String name, String comment, Object... inputs) {
        return setup(helper.makeMockPlayer(GameType.SURVIVAL), name, comment, inputs);
    }

    /** Like {@link #setup(GameTestHelper, String, String, Object...)} with a given caster. */
    static Run setup(Player player, String name, String comment, Object... inputs) {
        Spell spell = new Spell();
        SpellPiece piece = create(spell, RPSIdeas.id(name));
        piece.comment = comment;
        place(spell, piece, X, Y);

        SpellContext context = new SpellContext().setPlayer(player);
        List<SpellParam<?>> params = new ArrayList<>(piece.params.values());
        for (int i = 0; i < inputs.length; i++) {
            if (inputs[i] == null) {
                continue;
            }
            SpellParam.Side side = SIDES[i];
            piece.paramSides.put(params.get(i), side);
            int nx = X + side.offx;
            int ny = Y + side.offy;
            place(spell, create(spell, inputPiece(inputs[i])), nx, ny);
            context.evaluatedObjects[nx][ny] = inputs[i] == Player.class ? player : inputs[i];
        }
        return new Run(player, piece, context);
    }

    private static Run setup(GameTestHelper helper, String name, Object... inputs) {
        return setup(helper, name, "", inputs);
    }

    /** A Psi piece whose evaluation type fits the input value. */
    private static ResourceLocation inputPiece(Object value) {
        if (value instanceof Vector3) {
            return PsiAPI.location("operator_vector_construct");
        } else if (value == Player.class || value instanceof Entity) {
            return PsiAPI.location("selector_caster");
        }
        return PsiAPI.location("constant_number");
    }

    private static SpellPiece create(Spell spell, ResourceLocation id) {
        return Objects.requireNonNull(PsiAPI.SPELL_PIECE_REGISTRY.get(id), "No spell piece " + id).create(spell);
    }

    private static void place(Spell spell, SpellPiece piece, int x, int y) {
        piece.x = x;
        piece.y = y;
        piece.isInGrid = true;
        spell.grid.gridData[x][y] = piece;
    }

    static void expect(GameTestHelper helper, String what, Object expected, Object actual) {
        helper.assertTrue(Objects.equals(expected, actual), what + ": expected " + expected + " but got " + actual);
    }

    static Object exec(GameTestHelper helper, Run run) {
        try {
            return run.execute();
        } catch (SpellRuntimeException e) {
            helper.fail(run.piece.getRegistryKey() + " threw " + e.getMessage());
            return null;
        }
    }

    private static Object run(GameTestHelper helper, String name, Object... inputs) {
        return exec(helper, setup(helper, name, inputs));
    }

    @GameTest(template = TEMPLATE)
    public static void allPiecesCreate(GameTestHelper helper) {
        int count = 0;
        for (ResourceLocation id : PsiAPI.SPELL_PIECE_REGISTRY.keySet()) {
            if (!id.getNamespace().equals(RPSIdeas.MOD_ID)) {
                continue;
            }
            SpellPiece piece = create(new Spell(), id);
            expect(helper, "registry key of " + id, id, piece.getRegistryKey());
            count++;
        }
        helper.assertTrue(count >= 50, "expected at least 50 pieces, found " + count);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void bitwise(GameTestHelper helper) {
        expect(helper, "and", 4.0, run(helper, "operator_bitwise_and", 12.0, 6.0));
        expect(helper, "and3", 4.0, run(helper, "operator_bitwise_and", 12.0, 6.0, 4.0));
        expect(helper, "or", 14.0, run(helper, "operator_bitwise_or", 12.0, 6.0));
        expect(helper, "xor", 10.0, run(helper, "operator_bitwise_xor", 12.0, 6.0));
        expect(helper, "not", -13.0, run(helper, "operator_bitwise_not", 12.0));
        expect(helper, "shl", 16.0, run(helper, "operator_bitwise_shl", 1.0, 4.0));
        expect(helper, "shr", -2.0, run(helper, "operator_bitwise_shr", -8.0, 2.0));
        expect(helper, "lshr", 15.0, run(helper, "operator_bitwise_logic_shr", -1.0, 28.0));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void math(GameTestHelper helper) {
        expect(helper, "to_degrees", 180.0, run(helper, "operator_to_degrees", Math.PI));
        expect(helper, "to_radians", Math.PI, run(helper, "operator_to_radians", 180.0));
        expect(helper, "truncate", -2.0, run(helper, "operator_truncate", -2.7));
        expect(helper, "visualize", "ff", run(helper, "operator_visualize_number", 255.0, 16.0));
        expect(helper, "swizzle", 321.0, run(helper, "operator_swizzle", 123.0, 123.0));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void strings(GameTestHelper helper) {
        expect(helper, "concatenate", "ab", run(helper, "operator_string_concatenate", "a", "b"));
        expect(helper, "join", "a b", run(helper, "operator_string_join", "a", "b"));
        expect(helper, "get_comment", "hello",
                exec(helper, setup(helper, "operator_get_comment", "hello")));
        expect(helper, "comment_number", 31.0,
                exec(helper, setup(helper, "operator_get_comment_number", "0x1F")));
        expect(helper, "evaluate_comment", 5.0,
                exec(helper, setup(helper, "operator_evaluate_comment", "BITAND(12, 6) + 1")));
        expect(helper, "comment_format", "x=3",
                exec(helper, setup(helper, "operator_comment_format", "x=%s", "3")));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void vectors(GameTestHelper helper) {
        expect(helper, "defaulted_vector", new Vector3(1, 2, 2),
                run(helper, "macro_defaulted_vector", 2.0, 1.0));
        expect(helper, "fallback (missing)", new Vector3(1, 0, 0),
                run(helper, "vector_fallback", null, new Vector3(1, 0, 0)));
        expect(helper, "fallback (present)", new Vector3(0, 3, 0),
                run(helper, "vector_fallback", new Vector3(0, 3, 0), new Vector3(1, 0, 0)));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void entities(GameTestHelper helper) {
        Run health = setup(helper, "operator_max_entity_health", Player.class);
        expect(helper, "max_health", (double) health.player.getMaxHealth(), exec(helper, health));
        expect(helper, "affected_by_potions", 0.0, run(helper, "selector_affected_by_potions", Player.class));
        Object empty = run(helper, "selector_empty_list");
        helper.assertTrue(empty instanceof EntityListWrapper list && list.size() == 0, "empty_list: " + empty);
        expect(helper, "eidos_timestamp", (double) helper.getLevel().getGameTime(), run(helper, "selector_eidos_timestamp"));
        helper.succeed();
    }
}
