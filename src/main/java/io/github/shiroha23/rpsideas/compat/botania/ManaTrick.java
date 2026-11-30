package io.github.shiroha23.rpsideas.compat.botania;

import net.minecraft.world.item.ItemStack;
import velrondevs.botania.api.mana.ManaItemHandler;
import velrondevs.botania.common.item.ManaBlasterItem;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellRuntimeException;

/**
 * Mana tricks only work from a CAD built with the Blaster CAD Assembly ("Mana Flow"). Elven tricks
 * also need a Lens Clip on that CAD. Each cast draws mana from the caster's inventory, as a Mana
 * Blaster does. Psi no longer has its own "trick enabler" components, so the pieces check this
 * themselves when cast.
 */
final class ManaTrick {

    enum Tier {
        BASE, ALFHEIM
    }

    private ManaTrick() {}

    /** Checks the caster's CAD can run a trick of {@code tier} and takes {@code mana} for it; returns the CAD. */
    static ItemStack drain(SpellContext context, Tier tier, int mana) throws SpellRuntimeException {
        ItemStack cad = PsiAPI.getPlayerCAD(context.caster);
        if (!BotaniaCompat.isBlasterCad(cad) || tier == Tier.ALFHEIM && !ManaBlasterItem.hasClip(cad)) {
            throw new SpellRuntimeException("rpsideas.spellerror.trickdisabled");
        }
        if (!ManaItemHandler.instance().requestManaExact(cad, context.caster, mana, true)) {
            throw new SpellRuntimeException("rpsideas.spellerror.nomana");
        }
        return cad;
    }
}
