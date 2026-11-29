package io.github.shiroha23.rpsideas.spell.operator.vector;

import io.github.shiroha23.rpsideas.spell.base.RPSParams;
import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellPiece;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.param.ParamVector;
import vazkii.psi.api.spell.piece.PieceErrorHandler;
import vazkii.psi.api.spell.piece.PieceOperator;
import vazkii.psi.common.item.ItemVectorRuler;
import vazkii.psi.common.item.base.ModDataComponents;

/** Vector utilities: fallback values, error suppression and the vector ruler's origin. */
public final class PieceVectorOperators {

    private PieceVectorOperators() {}

    /** Passes the target along, or the fallback when the target is missing or zero. */
    public static class Fallback extends PieceOperator {

        private SpellParam<Vector3> vector;
        private SpellParam<Vector3> fallback;

        public Fallback(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(vector = new ParamVector(SpellParam.GENERIC_NAME_TARGET, SpellParam.RED, false, false));
            addParam(fallback = new ParamVector(RPSParams.FALLBACK, SpellParam.GREEN, false, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            Vector3 fallbackVal = getParamValue(context, fallback);
            return RPSSpellHelpers.getDefaultedVector(this, context, vector, fallbackVal);
        }

        @Override
        public Class<?> getEvaluationType() {
            return Vector3.class;
        }
    }

    /** Error handler: a failing vector piece evaluates to the zero vector instead. */
    public static class Suppress extends PieceErrorHandler {

        public Suppress(Spell spell) {
            super(spell);
        }

        @Override
        protected String paramName() {
            return SpellParam.GENERIC_NAME_TARGET;
        }

        @Override
        public boolean catchException(SpellPiece errorPiece, SpellContext context, SpellRuntimeException exception) {
            return errorPiece.getEvaluationType() == Vector3.class;
        }

        @Override
        public Object supplyReplacementValue(SpellPiece errorPiece, SpellContext context,
                SpellRuntimeException exception) {
            return new Vector3();
        }
    }

    /** First position marked on the caster's vector ruler. */
    public static class RulerOrigin extends PieceOperator {

        public RulerOrigin(Spell spell) {
            super(spell);
        }

        @Override
        public Object execute(SpellContext context) {
            return getRulerOrigin(context.caster);
        }

        public static Vector3 getRulerOrigin(Player player) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!stack.isEmpty() && stack.getItem() instanceof ItemVectorRuler) {
                    return Vector3.fromBlockPos(stack.getOrDefault(ModDataComponents.SRC_POS.get(), BlockPos.ZERO));
                }
            }
            return Vector3.zero;
        }

        @Override
        public Class<?> getEvaluationType() {
            return Vector3.class;
        }
    }
}
