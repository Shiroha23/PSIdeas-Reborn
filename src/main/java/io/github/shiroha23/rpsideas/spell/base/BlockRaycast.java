package io.github.shiroha23.rpsideas.spell.base;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.SpellRuntimeException;

/**
 * Block raycasts shared by the raycast operators and macros.
 * <ul>
 * <li>{@link Mode#NORMAL}: same as Psi's raycast (block outlines, ignores fluids).</li>
 * <li>{@link Mode#STRONG}: only blocks with collision, so it passes through grass, flowers and the like.</li>
 * <li>{@link Mode#WEAK}: block outlines, and it also stops at any fluid.</li>
 * </ul>
 */
public final class BlockRaycast {

    public enum Mode {
        NORMAL(ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE),
        STRONG(ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE),
        WEAK(ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY);

        final ClipContext.Block block;
        final ClipContext.Fluid fluid;

        Mode(ClipContext.Block block, ClipContext.Fluid fluid) {
            this.block = block;
            this.fluid = fluid;
        }
    }

    private BlockRaycast() {}

    public static BlockHitResult cast(Entity caster, Vector3 origin, Vector3 ray, double length, Mode mode)
            throws SpellRuntimeException {
        if (ray.isZero()) {
            throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
        }
        Vec3 start = origin.toVec3D();
        Vec3 end = origin.copy().add(ray.copy().normalize().multiply(length)).toVec3D();
        BlockHitResult hit = caster.level().clip(new ClipContext(start, end, mode.block, mode.fluid, caster));
        if (hit.getType() == HitResult.Type.MISS) {
            throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
        }
        return hit;
    }

    /** Raycast from the entity's eyes along its look vector. */
    public static BlockHitResult castFromEyes(Entity caster, double length, Mode mode) throws SpellRuntimeException {
        Vector3 origin = Vector3.fromVec3d(caster.getEyePosition());
        return cast(caster, origin, new Vector3(caster.getLookAngle()), length, mode);
    }

    public static Vector3 blockOf(BlockHitResult hit) {
        return Vector3.fromBlockPos(hit.getBlockPos());
    }

    public static Vector3 sideOf(BlockHitResult hit) {
        return Vector3.fromDirection(hit.getDirection());
    }
}
