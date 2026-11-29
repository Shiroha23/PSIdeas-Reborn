package io.github.shiroha23.rpsideas.spell.base;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellPiece;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.wrapper.EntityListWrapper;

/**
 * Helpers ported from the original mod that have no equivalent in Psi's
 * {@link vazkii.psi.api.spell.SpellHelpers}.
 */
public final class RPSSpellHelpers {

    private RPSSpellHelpers() {}

    /** Value of a number param, or {@code def} when it is not connected. */
    public static double getNumber(SpellPiece piece, SpellContext context, SpellParam<Number> param, double def)
            throws SpellRuntimeException {
        Number value = piece.getParamValue(context, param);
        return value == null ? def : value.doubleValue();
    }

    /** Like {@link #getNumber} but never larger than {@code max}. */
    public static double getBoundedNumber(SpellPiece piece, SpellContext context, SpellParam<Number> param, double max)
            throws SpellRuntimeException {
        return Math.min(getNumber(piece, context, param, max), max);
    }

    public static double evaluateNumber(SpellPiece piece, SpellParam<Number> param, double def)
            throws SpellCompilationException {
        Number value = piece.getParamEvaluation(param);
        return value == null ? def : value.doubleValue();
    }

    public static double ensurePositiveAndNonzero(SpellPiece piece, SpellParam<Number> param, double def)
            throws SpellCompilationException {
        double value = evaluateNumber(piece, param, def);
        if (value <= 0) {
            throw new SpellCompilationException(SpellCompilationException.NON_POSITIVE_VALUE, piece.x, piece.y);
        }
        return value;
    }

    /** A vector param that must be present; optionally range checked. */
    public static Vector3 getVector(SpellPiece piece, SpellContext context, SpellParam<Vector3> param, boolean checkRadius)
            throws SpellRuntimeException {
        Vector3 vec = piece.getParamValue(context, param);
        if (vec == null) {
            throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
        }
        if (checkRadius && !context.isInRadius(vec)) {
            throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
        }
        return vec;
    }

    public static BlockPos getBlockPos(SpellPiece piece, SpellContext context, SpellParam<Vector3> param)
            throws SpellRuntimeException {
        return getVector(piece, context, param, true).toBlockPos();
    }

    /** The param vector, or {@code def} when it is missing or zero. */
    public static Vector3 getDefaultedVector(SpellPiece piece, SpellContext context, SpellParam<Vector3> param,
            @Nullable Vector3 def) throws SpellRuntimeException {
        Vector3 vec = piece.getParamValue(context, param);
        if (vec == null || vec.isZero()) {
            if (def == null || def.isZero()) {
                throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            }
            return def;
        }
        return vec;
    }

    /** Facing of an axial vector param, or {@code def} when the param is not connected. */
    public static Direction getFacing(SpellPiece piece, SpellContext context, SpellParam<Vector3> param, Direction def)
            throws SpellRuntimeException {
        Vector3 face = piece.getParamValue(context, param);
        if (face == null || face.isZero()) {
            return def;
        }
        if (!face.isAxial()) {
            throw new SpellRuntimeException(SpellRuntimeException.NON_AXIAL_VECTOR);
        }
        return Direction.getNearest(face.x, face.y, face.z);
    }

    public static Entity ensureEntity(SpellPiece piece, SpellContext context, SpellParam<Entity> param)
            throws SpellRuntimeException {
        Entity entity = piece.getParamValue(context, param);
        if (entity == null) {
            throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
        }
        return entity;
    }

    public static LivingEntity ensureLiving(SpellPiece piece, SpellContext context, SpellParam<Entity> param)
            throws SpellRuntimeException {
        if (!(ensureEntity(piece, context, param) instanceof LivingEntity living)) {
            throw new SpellRuntimeException(RPSErrors.ENTITY_NOT_LIVING);
        }
        return living;
    }

    public static EntityListWrapper ensureNonEmptyList(SpellPiece piece, SpellContext context,
            SpellParam<EntityListWrapper> param) throws SpellRuntimeException {
        EntityListWrapper list = piece.getParamValue(context, param);
        if (list == null || list.size() == 0) {
            throw new SpellRuntimeException(RPSErrors.NULL_LIST);
        }
        return list;
    }
}
