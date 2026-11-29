package io.github.shiroha23.rpsideas.spell.other;

import io.github.shiroha23.rpsideas.spell.base.RPSParams;
import net.minecraft.network.chat.Component;
import vazkii.psi.api.spell.EnumPieceType;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.IGenericRedirector;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellMetadata;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellPiece;
import vazkii.psi.api.spell.StatLabel;
import vazkii.psi.api.spell.param.ParamAny;

/**
 * A connector with three sides. A piece reading through the "to" side gets the value from the
 * "target" side, and a piece reading through the "target" side gets the value from the "from" side.
 */
public class PieceInOutConnector extends SpellPiece implements IGenericRedirector {

    private static final int LINE_ONE = 0xA0A0A0;
    private static final int LINE_TWO = 0xA040FF;

    public SpellParam<SpellParam.Any> in;
    public SpellParam<SpellParam.Any> out;
    public SpellParam<SpellParam.Any> tar;

    public PieceInOutConnector(Spell spell) {
        super(spell);
        setStatLabel(EnumSpellStat.COMPLEXITY, new StatLabel(1));
    }

    @Override
    public void initParams() {
        addParam(in = new ParamAny(RPSParams.FROM, LINE_ONE, false));
        addParam(out = new ParamAny(RPSParams.TO, LINE_ONE, false, SpellParam.ArrowType.NONE));
        addParam(tar = new ParamAny(RPSParams.TAR, LINE_TWO, false));
    }

    @Override
    public boolean isInputSide(SpellParam.Side side) {
        return paramSides.get(in) == side || paramSides.get(tar) == side;
    }

    @Override
    public String getSortingName() {
        return "00000000001";
    }

    @Override
    public Component getEvaluationTypeString() {
        return Component.translatable("psi.datatype.any");
    }

    @Override
    public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
        meta.addStat(EnumSpellStat.COMPLEXITY, 1);
    }

    @Override
    public EnumPieceType getPieceType() {
        return EnumPieceType.CONNECTOR;
    }

    @Override
    public SpellParam.Side remapSide(SpellParam.Side inputSide) {
        if (paramSides.get(out).getOpposite() == inputSide) {
            return paramSides.get(tar);
        } else if (paramSides.get(tar).getOpposite() == inputSide) {
            return paramSides.get(in);
        }
        return SpellParam.Side.OFF;
    }

    @Override
    public Class<?> getEvaluationType() {
        return Void.class;
    }

    @Override
    public Object evaluate() {
        return null;
    }

    @Override
    public Object execute(SpellContext context) {
        return null;
    }
}
