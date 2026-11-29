package io.github.shiroha23.rpsideas.spell.trick;

import io.github.shiroha23.rpsideas.block.ConjuredBlock;
import io.github.shiroha23.rpsideas.block.entity.ConjuredBlockEntity;
import io.github.shiroha23.rpsideas.registry.ModBlocks;
import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredBlock;
import org.jetbrains.annotations.Nullable;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellMetadata;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.StatLabel;
import vazkii.psi.api.spell.param.ParamNumber;
import vazkii.psi.api.spell.param.ParamVector;
import vazkii.psi.api.spell.piece.PieceTrick;

/** Tricks that conjure this mod's {@link ConjuredBlock}s, one at a time or along a line. */
public final class PieceConjureTricks {

    private PieceConjureTricks() {}

    /**
     * Places {@code block} at {@code pos} if the spot is free and sets its timer and colour.
     * A star placed on an existing star only adds the ray.
     */
    static void conjure(SpellContext context, BlockPos pos, DeferredBlock<ConjuredBlock> block, int time,
            @Nullable Vec3 ray) {
        Level level = context.caster.level();
        if (level.getChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()),
                ChunkStatus.FULL, false) == null || !level.mayInteract(context.caster, pos)) {
            return;
        }
        BlockState existing = level.getBlockState(pos);
        if (!existing.is(block.get())) {
            if (!existing.isAir() && !existing.canBeReplaced()) {
                return;
            }
            if (!level.setBlockAndUpdate(pos, block.get().defaultBlockState())) {
                return;
            }
            if (level.getBlockEntity(pos) instanceof ConjuredBlockEntity entity) {
                entity.setup(time, colorizer(context));
            }
        }
        if (ray != null && level.getBlockEntity(pos) instanceof ConjuredBlockEntity entity) {
            entity.addRay(ray);
        }
    }

    static ItemStack colorizer(SpellContext context) {
        ItemStack cad = PsiAPI.getPlayerCAD(context.caster);
        if (cad.isEmpty() || !(cad.getItem() instanceof ICAD icad)) {
            return ItemStack.EMPTY;
        }
        return icad.getComponentInSlot(cad, EnumCADComponent.DYE);
    }

    /** Conjures one block at a position, with an optional time limit in ticks. */
    public abstract static class Single extends PieceTrick {

        private SpellParam<Vector3> position;
        private SpellParam<Number> time;
        private final DeferredBlock<ConjuredBlock> block;
        private final int potency;
        private final int cost;
        private final int complexity;

        protected Single(Spell spell, DeferredBlock<ConjuredBlock> block, int potency, int cost, int complexity) {
            super(spell);
            this.block = block;
            this.potency = potency;
            this.cost = cost;
            this.complexity = complexity;
            setStatLabel(EnumSpellStat.POTENCY, new StatLabel(potency));
            setStatLabel(EnumSpellStat.COST, new StatLabel(cost));
        }

        @Override
        public void initParams() {
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.BLUE, false, false));
            addParam(time = new ParamNumber(SpellParam.GENERIC_NAME_TIME, SpellParam.RED, true, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            meta.addStat(EnumSpellStat.POTENCY, potency);
            meta.addStat(EnumSpellStat.COST, cost);
            if (complexity > 0) {
                meta.addStat(EnumSpellStat.COMPLEXITY, complexity);
            }
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            BlockPos pos = RPSSpellHelpers.getBlockPos(this, context, position);
            int timeVal = (int) RPSSpellHelpers.getNumber(this, context, time, -1);
            conjure(context, pos, block, timeVal, null);
            return null;
        }
    }

    /** Conjures blocks along a line from a position, up to a maximum count. */
    public abstract static class Sequence extends PieceTrick {

        private SpellParam<Vector3> position;
        private SpellParam<Vector3> target;
        private SpellParam<Number> maxBlocks;
        private SpellParam<Number> time;
        private final DeferredBlock<ConjuredBlock> block;
        private final int potencyPerBlock;
        private final int costPerBlock;

        protected Sequence(Spell spell, DeferredBlock<ConjuredBlock> block, int potencyPerBlock, int costPerBlock) {
            super(spell);
            this.block = block;
            this.potencyPerBlock = potencyPerBlock;
            this.costPerBlock = costPerBlock;
            setStatLabel(EnumSpellStat.POTENCY, new StatLabel(SpellParam.GENERIC_NAME_MAX, true).mul(potencyPerBlock));
            setStatLabel(EnumSpellStat.COST, new StatLabel(SpellParam.GENERIC_NAME_MAX, true).mul(costPerBlock));
        }

        @Override
        public void initParams() {
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.BLUE, false, false));
            addParam(target = new ParamVector(SpellParam.GENERIC_NAME_TARGET, SpellParam.GREEN, false, false));
            addParam(maxBlocks = new ParamNumber(SpellParam.GENERIC_NAME_MAX, SpellParam.RED, false, true));
            addParam(time = new ParamNumber(SpellParam.GENERIC_NAME_TIME, SpellParam.PURPLE, true, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            double max = RPSSpellHelpers.ensurePositiveAndNonzero(this, maxBlocks, 0);
            meta.addStat(EnumSpellStat.POTENCY, (int) multiplySafe(max, potencyPerBlock));
            meta.addStat(EnumSpellStat.COST, (int) multiplySafe(max, costPerBlock));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            Vector3 positionVal = RPSSpellHelpers.getVector(this, context, position, true);
            Vector3 targetVal = RPSSpellHelpers.getVector(this, context, target, false);
            int max = (int) RPSSpellHelpers.getNumber(this, context, maxBlocks, 0);
            int timeVal = (int) RPSSpellHelpers.getNumber(this, context, time, -1);
            int length = Math.min((int) targetVal.mag(), max);
            Vector3 step = targetVal.copy().normalize();
            for (int i = 0; i < length; i++) {
                Vector3 at = positionVal.copy().add(step.copy().multiply(i));
                if (context.isInRadius(at)) {
                    conjure(context, at.toBlockPos(), block, timeVal, null);
                }
            }
            return null;
        }
    }

    public static class Ethereal extends Single {
        public Ethereal(Spell spell) {
            super(spell, ModBlocks.CONJURED_ETHEREAL, 15, 20, 0);
        }
    }

    public static class EtherealSequence extends Sequence {
        public EtherealSequence(Spell spell) {
            super(spell, ModBlocks.CONJURED_ETHEREAL, 15, 20);
        }
    }

    public static class Gravity extends Single {
        public Gravity(Spell spell) {
            super(spell, ModBlocks.CONJURED_GRAVITY, 10, 10, 0);
        }
    }

    public static class GravitySequence extends Sequence {
        public GravitySequence(Spell spell) {
            super(spell, ModBlocks.CONJURED_GRAVITY, 10, 10);
        }
    }

    public static class Pulsar extends Single {
        public Pulsar(Spell spell) {
            super(spell, ModBlocks.CONJURED_PULSAR, 20, 30, 2);
        }
    }

    public static class PulsarSequence extends Sequence {
        public PulsarSequence(Spell spell) {
            super(spell, ModBlocks.CONJURED_PULSAR, 20, 30);
        }
    }

    public static class PulsarLight extends Single {
        public PulsarLight(Spell spell) {
            super(spell, ModBlocks.CONJURED_PULSAR_LIGHT, 60, 210, 2);
        }
    }

    /** A small light that shows a ray of particles; casting again on the same star adds more rays. */
    public static class Star extends PieceTrick {

        private SpellParam<Vector3> ray;
        private SpellParam<Number> time;
        private SpellParam<Vector3> position;

        public Star(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.POTENCY, new StatLabel(50));
            setStatLabel(EnumSpellStat.COST, new StatLabel(200));
        }

        @Override
        public void initParams() {
            addParam(ray = new ParamVector(SpellParam.GENERIC_NAME_RAY, SpellParam.GREEN, false, false));
            addParam(time = new ParamNumber(SpellParam.GENERIC_NAME_TIME, SpellParam.RED, true, true));
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.BLUE, false, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            meta.addStat(EnumSpellStat.POTENCY, 50);
            meta.addStat(EnumSpellStat.COST, 200);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            Vector3 rayVal = RPSSpellHelpers.getVector(this, context, ray, false);
            Vector3 positionVal = RPSSpellHelpers.getVector(this, context, position, true);
            if (!context.isInRadius(positionVal.copy().add(rayVal))) {
                throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
            }
            int timeVal = (int) RPSSpellHelpers.getNumber(this, context, time, -1);
            conjure(context, positionVal.toBlockPos(), ModBlocks.CONJURED_STAR, timeVal, rayVal.toVec3D());
            return null;
        }
    }
}
