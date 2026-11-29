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
import vazkii.psi.api.cad.ICAD;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import java.util.List;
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
        modBus.addListener(RPSIdeasClient::clientSetup);
        // Dev-only harness (gradlew runVisualTest); its classes are left out of the release jar
        if (Boolean.getBoolean("rpsideas.visualTest")) {
            try {
                Class.forName("io.github.shiroha23.rpsideas.client.VisualTestHarness").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                RPSIdeas.LOGGER.error("Visual test harness not available", e);
            }
        }
    }

    /** Vanilla only adds the "cast" and "blocking" model predicates to its own rod and shield. */
    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Item rod : List.of(ModItems.EBONY_ROD.get(), ModItems.IVORY_ROD.get(), ModItems.PSIMETAL_ROD.get())) {
                ItemProperties.register(rod, ResourceLocation.withDefaultNamespace("cast"), (stack, level, entity, seed) -> {
                    if (!(entity instanceof Player player)) {
                        return 0F;
                    }
                    boolean holding = player.getMainHandItem() == stack
                            || player.getOffhandItem() == stack && !(player.getMainHandItem().getItem() instanceof FishingRodItem);
                    return holding && player.fishing != null ? 1F : 0F;
                });
            }
            for (Item shield : List.of(ModItems.EBONY_SHIELD.get(), ModItems.PSIMETAL_SHIELD.get())) {
                ItemProperties.register(shield, ResourceLocation.withDefaultNamespace("blocking"),
                        (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1F : 0F);
            }
        });
    }

    /** Colour of the local player's CAD, used for the Flow overlay on ebony and ivory gear. */
    private static int flowColor() {
        Player player = Minecraft.getInstance().player;
        ItemStack cad = player == null ? ItemStack.EMPTY : PsiAPI.getPlayerCAD(player);
        if (cad.isEmpty() || !(cad.getItem() instanceof ICAD icad)) {
            return ICADColorizer.DEFAULT_SPELL_COLOR;
        }
        return icad.getSpellColor(cad);
    }

    /** Layer 1 of the colorizer models shows the colorizer's colour, like Psi's own colorizers. */
    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> layer == 1 && stack.getItem() instanceof ICADColorizer colorizer
                ? colorizer.getColor(stack) | 0xFF000000 : -1,
                ModItems.LIQUID_COLORIZER.get(), ModItems.CYCLIC_COLORIZER.get(), ModItems.CREATIVE_COLORIZER.get());
        // Layer 1 of the Flow tools is the overlay that glows in the colour of your CAD
        event.register((stack, layer) -> layer == 1 ? flowColor() | 0xFF000000 : -1,
                ModItems.EBONY_PICKAXE.get(), ModItems.EBONY_SHOVEL.get(), ModItems.EBONY_AXE.get(), ModItems.EBONY_SWORD.get(),
                ModItems.EBONY_HOE.get(), ModItems.EBONY_SHEARS.get(), ModItems.EBONY_ROD.get(),
                ModItems.IVORY_PICKAXE.get(), ModItems.IVORY_SHOVEL.get(), ModItems.IVORY_AXE.get(), ModItems.IVORY_SWORD.get(),
                ModItems.IVORY_HOE.get(), ModItems.IVORY_SHEARS.get(), ModItems.IVORY_ROD.get(),
                ModItems.EBONY_HELMET.get(), ModItems.EBONY_CHESTPLATE.get(), ModItems.EBONY_LEGGINGS.get(), ModItems.EBONY_BOOTS.get(),
                ModItems.IVORY_HELMET.get(), ModItems.IVORY_CHESTPLATE.get(), ModItems.IVORY_LEGGINGS.get(), ModItems.IVORY_BOOTS.get());
        event.register((stack, layer) -> layer == 1 ? ModItems.BIOTIC_SENSOR.get().getColor(stack) | 0xFF000000 : -1,
                ModItems.BIOTIC_SENSOR.get());
        // Gauss rifle: the coils glow in your CAD's colour
        event.register((stack, layer) -> layer == 0 ? flowColor() | 0xFF000000 : -1, ModItems.GAUSS_RIFLE.get());
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Hail is drawn with particles only
        event.registerEntityRenderer(ModEntities.HAIL.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.GAUSS_PULSE.get(), NoopRenderer::new);
        event.registerBlockEntityRenderer(io.github.shiroha23.rpsideas.registry.ModBlocks.CAD_CASE_ENTITY.get(), CadCaseRenderer::new);
    }
}
