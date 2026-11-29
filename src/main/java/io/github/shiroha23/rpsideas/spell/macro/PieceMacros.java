package io.github.shiroha23.rpsideas.spell.macro;

import io.github.shiroha23.rpsideas.spell.base.BlockRaycast;
import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import net.minecraft.world.phys.BlockHitResult;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.EnumPieceType;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellMetadata;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellPiece;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.StatLabel;
import vazkii.psi.api.spell.param.ParamNumber;

/**
 * Macro pieces: one piece that does what would otherwise take several (selector, raycast, axis...).
 * They act as selectors in the grid.
 */
public final class PieceMacros {

    private PieceMacros() {}

    /** Raycast from the caster's eyes along their look vector. */
    public abstract static class CasterRaycast extends SpellPiece {

        private SpellParam<Number> maxDistance;

        private final BlockRaycast.Mode mode;
        private final boolean axis;

        protected CasterRaycast(Spell spell, BlockRaycast.Mode mode, boolean axis) {
            super(spell);
            this.mode = mode;
            this.axis = axis;
            setStatLabel(EnumSpellStat.COMPLEXITY, new StatLabel(4));
        }

        @Override
        public void initParams() {
            addParam(maxDistance = new ParamNumber(SpellParam.GENERIC_NAME_MAX, SpellParam.RED, true, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            meta.addStat(EnumSpellStat.COMPLEXITY, 4);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            double length = RPSSpellHelpers.getBoundedNumber(this, context, maxDistance, SpellContext.MAX_DISTANCE);
            BlockHitResult hit = BlockRaycast.castFromEyes(context.caster, length, mode);
            return axis ? BlockRaycast.sideOf(hit) : BlockRaycast.blockOf(hit);
        }

        @Override
        public Object evaluate() {
            return null;
        }

        @Override
        public EnumPieceType getPieceType() {
            return EnumPieceType.SELECTOR;
        }

        @Override
        public Class<?> getEvaluationType() {
            return Vector3.class;
        }
    }

    public static class Raycast extends CasterRaycast {
        public Raycast(Spell spell) {
            super(spell, BlockRaycast.Mode.NORMAL, false);
        }
    }

    public static class RaycastAxis extends CasterRaycast {
        public RaycastAxis(Spell spell) {
            super(spell, BlockRaycast.Mode.NORMAL, true);
        }
    }

    public static class StrongRaycast extends CasterRaycast {
        public StrongRaycast(Spell spell) {
            super(spell, BlockRaycast.Mode.STRONG, false);
        }
    }

    public static class StrongRaycastAxis extends CasterRaycast {
        public StrongRaycastAxis(Spell spell) {
            super(spell, BlockRaycast.Mode.STRONG, true);
        }
    }

    public static class WeakRaycast extends CasterRaycast {
        public WeakRaycast(Spell spell) {
            super(spell, BlockRaycast.Mode.WEAK, false);
        }
    }

    public static class WeakRaycastAxis extends CasterRaycast {
        public WeakRaycastAxis(Spell spell) {
            super(spell, BlockRaycast.Mode.WEAK, true);
        }
    }

    /** Builds a vector; any unconnected component takes the "number" input, which itself defaults to 0.5. */
    public static class DefaultedVector extends SpellPiece {

        private SpellParam<Number> number;
        private SpellParam<Number> x;
        private SpellParam<Number> y;
        private SpellParam<Number> z;

        public DefaultedVector(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.COMPLEXITY, new StatLabel(1));
        }

        @Override
        public void initParams() {
            addParam(number = new ParamNumber(SpellParam.GENERIC_NAME_NUMBER, SpellParam.YELLOW, true, false));
            addParam(x = new ParamNumber(SpellParam.GENERIC_NAME_X, SpellParam.RED, true, false));
            addParam(y = new ParamNumber(SpellParam.GENERIC_NAME_Y, SpellParam.GREEN, true, false));
            addParam(z = new ParamNumber(SpellParam.GENERIC_NAME_Z, SpellParam.BLUE, true, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            meta.addStat(EnumSpellStat.COMPLEXITY, 1);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            double def = RPSSpellHelpers.getNumber(this, context, number, 0.5);
            return new Vector3(
                    RPSSpellHelpers.getNumber(this, context, x, def),
                    RPSSpellHelpers.getNumber(this, context, y, def),
                    RPSSpellHelpers.getNumber(this, context, z, def));
        }

        @Override
        public Object evaluate() {
            return null;
        }

        @Override
        public EnumPieceType getPieceType() {
            return EnumPieceType.SELECTOR;
        }

        @Override
        public Class<?> getEvaluationType() {
            return Vector3.class;
        }
    }
}
