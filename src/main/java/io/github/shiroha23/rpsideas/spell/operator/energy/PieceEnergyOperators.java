package io.github.shiroha23.rpsideas.spell.operator.energy;

import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellMetadata;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.StatLabel;
import vazkii.psi.api.spell.param.ParamVector;
import vazkii.psi.api.spell.piece.PieceOperator;

import java.util.function.ToDoubleFunction;

/**
 * Forge Energy (FE) queries on the block at a position. The optional side vector picks the
 * face to query; without it the face pointing towards the caster is used. Blocks without an
 * energy storage evaluate to 0.
 */
public final class PieceEnergyOperators {

    private PieceEnergyOperators() {}

    public abstract static class Base extends PieceOperator {

        private SpellParam<Vector3> position;
        private SpellParam<Vector3> side;
        private final ToDoubleFunction<IEnergyStorage> query;

        protected Base(Spell spell, ToDoubleFunction<IEnergyStorage> query) {
            super(spell);
            this.query = query;
            setStatLabel(EnumSpellStat.COMPLEXITY, new StatLabel(2));
        }

        @Override
        public void initParams() {
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.RED, false, false));
            addParam(side = new ParamVector(SpellParam.GENERIC_NAME_TARGET, SpellParam.BLUE, true, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            meta.addStat(EnumSpellStat.COMPLEXITY, 2);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            BlockPos pos = RPSSpellHelpers.getBlockPos(this, context, position);
            Direction towardsCaster = Direction.getNearest(
                    context.caster.getX() - (pos.getX() + 0.5),
                    context.caster.getEyeY() - (pos.getY() + 0.5),
                    context.caster.getZ() - (pos.getZ() + 0.5));
            Direction face = RPSSpellHelpers.getFacing(this, context, side, towardsCaster);
            IEnergyStorage storage = context.caster.level().getCapability(Capabilities.EnergyStorage.BLOCK, pos, face);
            return storage == null ? 0.0 : query.applyAsDouble(storage);
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }

    public static class Stored extends Base {
        public Stored(Spell spell) {
            super(spell, IEnergyStorage::getEnergyStored);
        }
    }

    public static class MaxStored extends Base {
        public MaxStored(Spell spell) {
            super(spell, IEnergyStorage::getMaxEnergyStored);
        }
    }

    /** How much energy the block would accept right now (simulated). */
    public static class MaxInput extends Base {
        public MaxInput(Spell spell) {
            super(spell, s -> s.receiveEnergy(Integer.MAX_VALUE, true));
        }
    }

    /** How much energy the block would give right now (simulated). */
    public static class MaxOutput extends Base {
        public MaxOutput(Spell spell) {
            super(spell, s -> s.extractEnergy(Integer.MAX_VALUE, true));
        }
    }

    public static class CanReceive extends Base {
        public CanReceive(Spell spell) {
            super(spell, s -> s.canReceive() ? 1.0 : 0.0);
        }
    }

    public static class CanExtract extends Base {
        public CanExtract(Spell spell) {
            super(spell, s -> s.canExtract() ? 1.0 : 0.0);
        }
    }
}
