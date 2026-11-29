package io.github.shiroha23.rpsideas.spell.trick;

import io.github.shiroha23.rpsideas.effect.ModEffects;
import io.github.shiroha23.rpsideas.spell.base.RPSErrors;
import io.github.shiroha23.rpsideas.spell.base.RPSParams;
import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.Tags;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellMetadata;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.StatLabel;
import vazkii.psi.api.spell.param.ParamEntity;
import vazkii.psi.api.spell.param.ParamNumber;
import vazkii.psi.api.spell.piece.PieceTrick;
import vazkii.psi.common.spell.trick.potion.PieceTrickPotionBase;

/** Tricks that act on entities: elytra control, mob manipulation and the flashbang. */
public final class PieceEntityTricks {

    private PieceEntityTricks() {}

    /** Shared check: target must be in range and not a boss. */
    static void checkTarget(SpellContext context, Entity entity) throws SpellRuntimeException {
        if (!context.isInRadius(entity)) {
            throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
        }
        if (entity.getType().is(Tags.EntityTypes.BOSSES)) {
            throw new SpellRuntimeException(SpellRuntimeException.BOSS_IMMUNE);
        }
    }

    /** Starts gliding if the caster wears an elytra and the input is between -1 and 1. */
    public static class OpenElytra extends PieceTrick {

        private SpellParam<Number> num;

        public OpenElytra(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(num = new ParamNumber(SpellParam.GENERIC_NAME_NUMBER, SpellParam.RED, false, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            double value = RPSSpellHelpers.getNumber(this, context, num, 1);
            Player player = context.caster;
            if (Math.abs(value) < 1 && !player.onGround() && !player.isFallFlying()) {
                ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
                if (chest.canElytraFly(player)) {
                    player.startFallFlying();
                }
            }
            return null;
        }
    }

    /** Stops gliding if the input is between -1 and 1. */
    public static class CloseElytra extends PieceTrick {

        private SpellParam<Number> num;

        public CloseElytra(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(num = new ParamNumber(SpellParam.GENERIC_NAME_NUMBER, SpellParam.RED, false, false));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            double value = RPSSpellHelpers.getNumber(this, context, num, 1);
            if (Math.abs(value) < 1) {
                context.caster.stopFallFlying();
            }
            return null;
        }
    }

    /**
     * Soothe: a mob forgets its target for a while (Unseeing effect), or primed TNT gets a longer fuse.
     */
    public static class Soothe extends PieceTrick {

        private SpellParam<Entity> entity;
        private SpellParam<Number> time;

        public Soothe(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.POTENCY, new StatLabel(SpellParam.GENERIC_NAME_TIME, true).mul(2.5));
            setStatLabel(EnumSpellStat.COST, new StatLabel(SpellParam.GENERIC_NAME_TIME, true).mul(6.5));
        }

        @Override
        public void initParams() {
            addParam(entity = new ParamEntity(SpellParam.GENERIC_NAME_TARGET, SpellParam.YELLOW, false, false));
            addParam(time = new ParamNumber(SpellParam.GENERIC_NAME_TIME, SpellParam.BLUE, false, true));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            double ticks = RPSSpellHelpers.ensurePositiveAndNonzero(this, time, 0);
            meta.addStat(EnumSpellStat.POTENCY, (int) multiplySafe(ticks / 20, 50));
            meta.addStat(EnumSpellStat.COST, (int) multiplySafe(ticks / 20, 130));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            int ticks = (int) RPSSpellHelpers.getNumber(this, context, time, 1);
            Entity target = RPSSpellHelpers.ensureEntity(this, context, entity);
            if (!(target instanceof LivingEntity) && !(target instanceof PrimedTnt)) {
                throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            }
            checkTarget(context, target);
            if (target instanceof PrimedTnt tnt) {
                tnt.setFuse(tnt.getFuse() + ticks);
            } else {
                LivingEntity living = (LivingEntity) target;
                living.addEffect(new MobEffectInstance(ModEffects.UNSEEING, ticks), context.caster);
                if (living instanceof Mob mob) {
                    mob.setTarget(null);
                }
            }
            return null;
        }
    }

    /** Riot: a mob attacks the punching bag, or primed TNT explodes right away. */
    public static class Riot extends PieceTrick {

        private SpellParam<Entity> target;
        private SpellParam<Entity> bag;

        public Riot(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.POTENCY, new StatLabel(70));
            setStatLabel(EnumSpellStat.COST, new StatLabel(1200));
        }

        @Override
        public void initParams() {
            addParam(target = new ParamEntity(SpellParam.GENERIC_NAME_TARGET, SpellParam.YELLOW, false, false));
            addParam(bag = new ParamEntity(RPSParams.PUNCHING_BAG, SpellParam.BLUE, false, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            meta.addStat(EnumSpellStat.POTENCY, 70);
            meta.addStat(EnumSpellStat.COST, 1200);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            Entity targetVal = RPSSpellHelpers.ensureEntity(this, context, target);
            LivingEntity bagVal = RPSSpellHelpers.ensureLiving(this, context, bag);
            if (!(targetVal instanceof Mob) && !(targetVal instanceof PrimedTnt)) {
                throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            }
            if (targetVal == bagVal) {
                throw new SpellRuntimeException(RPSErrors.TARGET_SELF);
            }
            checkTarget(context, targetVal);
            checkTarget(context, bagVal);
            if (targetVal instanceof PrimedTnt tnt) {
                tnt.setFuse(0);
            } else {
                ((Mob) targetVal).setTarget(bagVal);
            }
            return null;
        }
    }

    /** Applies the Flashbang effect. Three times the potency of a normal potion trick. */
    public static class Flashbang extends PieceTrickPotionBase {

        public Flashbang(Spell spell) {
            super(spell);
        }

        @Override
        public Holder<MobEffect> getPotion() {
            return ModEffects.FLASH;
        }

        @Override
        public int getPotency(int power, int time) throws SpellCompilationException {
            return (int) multiplySafe(super.getPotency(power, time), 3);
        }
    }
}
