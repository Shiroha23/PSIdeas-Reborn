package io.github.shiroha23.rpsideas.registry;

import io.github.shiroha23.rpsideas.RPSIdeas;
import net.minecraft.core.Direction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** NeoForge capabilities of this mod's blocks. Psi capabilities of items are registered in {@link ModItems}. */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID)
public final class ModCapabilities {

    private ModCapabilities() {}

    @SubscribeEvent
    public static void register(RegisterCapabilitiesEvent event) {
        // CAD cases can be filled and emptied by hoppers from below, like the original
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlocks.CAD_CASE_ENTITY.get(),
                (entity, side) -> side == null || side == Direction.DOWN ? entity.items() : null);
    }
}
