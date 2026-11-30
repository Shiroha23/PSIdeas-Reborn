package io.github.shiroha23.rpsideas.compat.botania;

import io.github.shiroha23.rpsideas.RPSIdeas;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import velrondevs.botania.common.item.ManaBlasterItem;
import vazkii.psi.common.item.base.ModItems;

/** Client side of the Botania integration: the Blaster CAD models. */
public final class BotaniaCompatClient {

    private BotaniaCompatClient() {}

    public static void init(IEventBus modBus) {
        // Psi only registers its own CAD models; the Blaster CAD Assembly's cad_component data points at these
        modBus.addListener((ModelEvent.RegisterAdditional event) -> {
            event.register(ModelResourceLocation.standalone(RPSIdeas.id("item/cad_blaster")));
            event.register(ModelResourceLocation.standalone(RPSIdeas.id("item/cad_blaster_clip")));
        });
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() ->
                ItemProperties.register(ModItems.cad.get(), RPSIdeas.id("clip"),
                        (stack, level, entity, seed) -> BotaniaCompat.isBlasterCad(stack) && ManaBlasterItem.hasClip(stack) ? 1F : 0F)));
    }
}
