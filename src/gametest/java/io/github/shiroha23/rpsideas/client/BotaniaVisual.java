package io.github.shiroha23.rpsideas.client;

import io.github.shiroha23.rpsideas.compat.botania.BotaniaCompat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import velrondevs.botania.common.item.ManaBlasterItem;
import velrondevs.botania.registry.BotaniaItems;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.base.ModCADComponents;

import java.util.List;

/** Botania items for the visual test; only loaded when Botania is installed. */
final class BotaniaVisual {

    private BotaniaVisual() {}

    /** A Blaster CAD with a Lens Clip and a fire lens. */
    static ItemStack blasterCad(ServerLevel level) {
        ItemStack cad = ItemCAD.makeCAD(level.registryAccess(), List.of(
                new ItemStack(BotaniaCompat.BLASTER_ASSEMBLY.get()), new ItemStack(ModCADComponents.cadCoreBasic.get()),
                new ItemStack(ModCADComponents.cadSocketBasic.get())));
        ManaBlasterItem.setClip(cad, true);
        ManaBlasterItem.setLensAtPos(cad, new ItemStack(BotaniaItems.lensFire), 0);
        return cad;
    }
}
