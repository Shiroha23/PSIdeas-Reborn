package io.github.shiroha23.rpsideas.client;

import io.github.shiroha23.rpsideas.RPSIdeas;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import io.github.shiroha23.rpsideas.registry.ModItems;
import vazkii.psi.api.cad.ICADColorizer;
import net.neoforged.neoforge.registries.DeferredRegister;
import io.github.shiroha23.rpsideas.registry.ModEntities;
import net.minecraft.client.renderer.entity.NoopRenderer;
import vazkii.psi.api.ClientPsiAPI;
import vazkii.psi.api.PsiAPI;

@Mod(value = RPSIdeas.MOD_ID, dist = Dist.CLIENT)
public final class RPSIdeasClient {

    /** Spell pieces whose programmer texture is not {@code rpsideas:spell/<name>}. */
    private static final DeferredRegister<Material> SPELL_PIECE_MATERIALS =
            DeferredRegister.create(ClientPsiAPI.SPELL_PIECE_MATERIAL, RPSIdeas.MOD_ID);

    static {
        // Drawn like Psi's own connector, as in the original mod
        SPELL_PIECE_MATERIALS.register("in_out_connector",
                () -> new Material(InventoryMenu.BLOCK_ATLAS, PsiAPI.location("spell/connector")));
    }

    public RPSIdeasClient(IEventBus modBus) {
        SPELL_PIECE_MATERIALS.register(modBus);
        modBus.addListener(RPSIdeasClient::registerRenderers);
        modBus.addListener(RPSIdeasClient::registerItemColors);
    }

    /** Layer 1 of the colorizer models shows the colorizer's colour, like Psi's own colorizers. */
    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> layer == 1 && stack.getItem() instanceof ICADColorizer colorizer
                ? colorizer.getColor(stack) | 0xFF000000 : -1,
                ModItems.LIQUID_COLORIZER.get(), ModItems.CYCLIC_COLORIZER.get(), ModItems.CREATIVE_COLORIZER.get());
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Hail is drawn with particles only
        event.registerEntityRenderer(ModEntities.HAIL.get(), NoopRenderer::new);
        event.registerBlockEntityRenderer(io.github.shiroha23.rpsideas.registry.ModBlocks.CAD_CASE_ENTITY.get(), CadCaseRenderer::new);
    }
}
