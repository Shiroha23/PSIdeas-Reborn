package io.github.shiroha23.rpsideas.compat.botania;

import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.IShearable;
import velrondevs.botania.common.item.HornItem;
import velrondevs.botania.registry.BotaniaItems;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellMetadata;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.param.ParamVector;
import vazkii.psi.api.spell.piece.PieceTrick;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/** Pulses that act like Botania's drums and horn at a position. */
public abstract class PieceTrickDrum extends PieceTrick {

    private SpellParam<Vector3> position;

    protected PieceTrickDrum(Spell spell) {
        super(spell);
    }

    @Override
    public void initParams() {
        addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.BLUE, false, false));
    }

    @Override
    public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
        super.addToMetadata(meta);
        meta.addStat(EnumSpellStat.COST, 400);
        meta.addStat(EnumSpellStat.POTENCY, 125);
    }

    protected ManaTrick.Tier tier() {
        return ManaTrick.Tier.BASE;
    }

    protected int mana() {
        return 120;
    }

    @Override
    public Object execute(SpellContext context) throws SpellRuntimeException {
        BlockPos pos = RPSSpellHelpers.getBlockPos(this, context, position);
        ManaTrick.drain(context, tier(), mana());
        BotaniaCompat.playDrum(context.caster, pos);
        pulse(context, pos);
        return null;
    }

    protected abstract void pulse(SpellContext context, BlockPos pos);

    /** Breaks what the given Botania horn breaks around {@code pos}. */
    private abstract static class Horn extends PieceTrickDrum {

        private final Supplier<Item> horn;

        Horn(Spell spell, Supplier<Item> horn) {
            super(spell);
            this.horn = horn;
        }

        @Override
        protected void pulse(SpellContext context, BlockPos pos) {
            HornItem.breakGrass(context.caster.level(), new ItemStack(horn.get()), pos, context.caster);
        }
    }

    /** Trick: Wild Pulse, like the Horn of the Wild: breaks grass and flowers. */
    public static class Wild extends Horn {
        public Wild(Spell spell) {
            super(spell, () -> BotaniaItems.grassHorn);
        }
    }

    /** Trick: Canopy Pulse, like the Horn of the Canopy: breaks leaves. */
    public static class Canopy extends Horn {
        public Canopy(Spell spell) {
            super(spell, () -> BotaniaItems.leavesHorn);
        }
    }

    /** Trick: Covering Pulse, like the Horn of the Covering: clears snow. */
    public static class Covering extends Horn {
        public Covering(Spell spell) {
            super(spell, () -> BotaniaItems.snowHorn);
        }
    }

    /**
     * Trick: Gathering Pulse, like the Drum of the Gathering: shears up to five shearable mobs and
     * milks cows standing on empty buckets, within 10 blocks. Needs an elven Blaster CAD (with a Lens Clip).
     */
    public static class Gathering extends PieceTrickDrum {

        static final int RANGE = 10;

        public Gathering(Spell spell) {
            super(spell);
        }

        @Override
        protected ManaTrick.Tier tier() {
            return ManaTrick.Tier.ALFHEIM;
        }

        @Override
        protected int mana() {
            return 500;
        }

        @Override
        protected void pulse(SpellContext context, BlockPos pos) {
            Level level = context.caster.level();
            RandomSource random = level.getRandom();
            List<Mob> shearable = new ArrayList<>();
            for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(RANGE))) {
                if (mob instanceof IShearable sheep && sheep.isShearable(context.caster, ItemStack.EMPTY, level, mob.blockPosition())) {
                    shearable.add(mob);
                } else if (mob instanceof Cow cow) {
                    for (ItemEntity bucket : level.getEntitiesOfClass(ItemEntity.class, cow.getBoundingBox(),
                            e -> e.getItem().is(Items.BUCKET))) {
                        for (int i = bucket.getItem().getCount(); i > 0; i--) {
                            nudge(cow.spawnAtLocation(new ItemStack(Items.MILK_BUCKET), 1F), random);
                        }
                        bucket.discard();
                    }
                }
            }
            Collections.shuffle(shearable);
            for (Mob mob : shearable.subList(0, Math.min(5, shearable.size()))) {
                for (ItemStack drop : ((IShearable) mob).onSheared(context.caster, ItemStack.EMPTY, level, mob.blockPosition())) {
                    nudge(mob.spawnAtLocation(drop, 1F), random);
                }
                level.playSound(null, mob, net.minecraft.sounds.SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1F, 1F);
            }
        }

        private static void nudge(ItemEntity item, RandomSource random) {
            if (item != null) {
                item.setDeltaMovement(item.getDeltaMovement().add((random.nextFloat() - random.nextFloat()) * 0.1F,
                        random.nextFloat() * 0.05F, (random.nextFloat() - random.nextFloat()) * 0.1F));
            }
        }
    }
}
