package io.github.shiroha23.rpsideas.compat.botania;

import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import velrondevs.botania.api.mana.BurstProperties;
import velrondevs.botania.api.mana.LensEffectItem;
import velrondevs.botania.common.entity.ManaBurstEntity;
import velrondevs.botania.common.item.ManaBlasterItem;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.cad.ICADColorizer;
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

/**
 * Trick: Form Burst. Fires a mana burst from a position along a ray, like a Mana Blaster, through
 * the lens in the Blaster CAD. Without a coloured lens the burst takes the CAD's colour.
 */
public class PieceTrickFormBurst extends PieceTrick {

    static final int MANA_PER_BURST = 120;

    private SpellParam<Vector3> position;
    private SpellParam<Vector3> ray;

    public PieceTrickFormBurst(Spell spell) {
        super(spell);
    }

    @Override
    public void initParams() {
        addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.BLUE, false, false));
        addParam(ray = new ParamVector(SpellParam.GENERIC_NAME_RAY, SpellParam.GREEN, false, false));
    }

    @Override
    public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
        super.addToMetadata(meta);
        meta.addStat(EnumSpellStat.COST, 400);
        meta.addStat(EnumSpellStat.POTENCY, 150);
    }

    @Override
    public Object execute(SpellContext context) throws SpellRuntimeException {
        Vector3 pos = RPSSpellHelpers.getVector(this, context, position, true);
        Vector3 dir = RPSSpellHelpers.getVector(this, context, ray, false);
        if (dir.isZero()) {
            throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
        }
        ItemStack cad = ManaTrick.drain(context, ManaTrick.Tier.BASE, MANA_PER_BURST);
        ManaBurstEntity burst = formBurst(context, cad, new Vec3(pos.x, pos.y, pos.z), new Vec3(dir.x, dir.y, dir.z).normalize());
        BotaniaCompat.playBlasterSound(context.caster);
        context.caster.level().addFreshEntity(burst);
        return null;
    }

    static ManaBurstEntity formBurst(SpellContext context, ItemStack cad, Vec3 pos, Vec3 dir) {
        BurstProperties props = new BurstProperties(MANA_PER_BURST, 60, 4F, 0F, 5F, ICADColorizer.DEFAULT_SPELL_COLOR);
        ItemStack lens = ManaBlasterItem.getLens(cad);
        boolean lensColored = false;
        if (!lens.isEmpty() && lens.getItem() instanceof LensEffectItem effect) {
            effect.apply(lens, props, context.caster.level());
            lensColored = props.color != ICADColorizer.DEFAULT_SPELL_COLOR;
        }
        if (!lensColored && cad.getItem() instanceof ICAD icad) {
            props.color = icad.getSpellColor(cad);
        }

        ManaBurstEntity burst = new ManaBurstEntity(context.caster);
        burst.setSourceLens(lens);
        // Botania aims a burst with the shooter's yaw + 180 and pitch
        float yaw = (float) Math.toDegrees(-Math.atan2(dir.x, dir.z));
        float pitch = (float) Math.toDegrees(-Math.asin(dir.y));
        burst.setPos(pos);
        burst.setYRot(yaw + 180);
        burst.setXRot(pitch);
        burst.setDeltaMovement(ManaBurstEntity.calculateBurstVelocity(pitch, yaw + 180).scale(props.motionModifier));
        burst.setColor(props.color);
        burst.setMana(props.maxMana);
        burst.setStartingMana(props.maxMana);
        burst.setMinManaLoss(props.ticksBeforeManaLoss);
        burst.setManaLossPerTick(props.manaLossPerTick);
        burst.setGravity(props.gravity);
        return burst;
    }
}
