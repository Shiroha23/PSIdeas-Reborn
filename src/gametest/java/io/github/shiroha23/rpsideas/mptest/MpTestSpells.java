package io.github.shiroha23.rpsideas.mptest;

import io.github.shiroha23.rpsideas.RPSIdeas;
import net.minecraft.resources.ResourceLocation;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellPiece;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Spells used by the multiplayer test. */
final class MpTestSpells {

    private MpTestSpells() {}

    /**
     * Conjures an ethereal block one block ahead of the caster's feet:
     * <pre>
     *   caster ─ look
     *     │        │
     *  position ─ sum ─ Trick: Conjure Ethereal Block
     * </pre>
     */
    static Spell etherealAhead() {
        Spell spell = new Spell();
        spell.name = "mp test";
        place(spell, PsiAPI.location("selector_caster"), 3, 3);
        place(spell, PsiAPI.location("operator_entity_position"), 3, 4, SpellParam.Side.TOP);
        place(spell, PsiAPI.location("operator_entity_look"), 4, 3, SpellParam.Side.LEFT);
        place(spell, PsiAPI.location("operator_vector_sum"), 4, 4, SpellParam.Side.LEFT, SpellParam.Side.TOP);
        place(spell, RPSIdeas.id("trick_conjure_ethereal_block"), 5, 4, SpellParam.Side.LEFT);
        return spell;
    }

    /** Places a piece and connects its first parameters to the given sides, in parameter order. */
    private static void place(Spell spell, ResourceLocation id, int x, int y, SpellParam.Side... sides) {
        SpellPiece piece = Objects.requireNonNull(PsiAPI.SPELL_PIECE_REGISTRY.get(id), "No spell piece " + id).create(spell);
        piece.x = x;
        piece.y = y;
        piece.isInGrid = true;
        List<SpellParam<?>> params = new ArrayList<>(piece.params.values());
        for (int i = 0; i < sides.length; i++) {
            piece.paramSides.put(params.get(i), sides[i]);
        }
        spell.grid.gridData[x][y] = piece;
    }
}
