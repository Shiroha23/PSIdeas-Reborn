package io.github.shiroha23.rpsideas.datagen;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.spell.ModSpellPieces;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.spell.SpellPieceGroup;
import vazkii.psi.api.cad.CADComponentDefinition;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.cad.EnumCADStat;
import io.github.shiroha23.rpsideas.registry.ModItems;
import net.minecraft.data.worldgen.BootstrapContext;
import net.neoforged.neoforge.registries.DeferredItem;
import java.util.Map;
import java.util.Optional;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

/** Data pack registry entries: Psi spell piece groups. */
public final class ModDatapackProvider extends DatapackBuiltinEntriesProvider {

    private static final RegistrySetBuilder BUILDER = new RegistrySetBuilder()
            .add(PsiAPI.SPELL_PIECE_GROUP_REGISTRY_KEY, context -> {
                for (ModSpellPieces.Group group : ModSpellPieces.groups()) {
                    context.register(ResourceKey.create(PsiAPI.SPELL_PIECE_GROUP_REGISTRY_KEY, RPSIdeas.id(group.name())),
                            new SpellPieceGroup(group.main(), group.pieces()));
                }
            })
            .add(CADComponentLookup.REGISTRY, ModDatapackProvider::cadComponents);

    /** Stats of this mod's CAD components (same values as the original mod). */
    private static void cadComponents(BootstrapContext<CADComponentDefinition> context) {
        component(context, ModItems.WIDE_SOCKET, CADComponentDefinition.socket(Map.of(
                EnumCADStat.BANDWIDTH, 9, EnumCADStat.SOCKETS, 1)));
        component(context, ModItems.VIRTUAL_THREAD_CAD_CORE, CADComponentDefinition.core(Map.of(
                EnumCADStat.COMPLEXITY, 32, EnumCADStat.PROJECTION, 2)));
        component(context, ModItems.HYPERTHREADED_CAD_CORE, CADComponentDefinition.core(Map.of(
                EnumCADStat.COMPLEXITY, 48, EnumCADStat.PROJECTION, 2)));
        component(context, ModItems.OPTIMIZED_CAD_CORE, CADComponentDefinition.core(Map.of(
                EnumCADStat.COMPLEXITY, 16, EnumCADStat.PROJECTION, 12)));
        component(context, ModItems.OVERCLOCKED_CAD_ASSEMBLY, assembly(100, 320, "cad_ivory_psimetal"));
        component(context, ModItems.UNDERCLOCKED_CAD_ASSEMBLY, assembly(95, 320, "cad_ivory_psimetal"));
        component(context, ModItems.OVERVOLTED_CAD_ASSEMBLY, assembly(90, 470, "cad_ebony_psimetal"));
        component(context, ModItems.UNDERVOLTED_CAD_ASSEMBLY, assembly(90, 350, "cad_ebony_psimetal"));
        component(context, ModItems.UNSTABLE_BATTERY, CADComponentDefinition.battery(Map.of(EnumCADStat.OVERFLOW, 800)));
        component(context, ModItems.TWINFLOW_BATTERY, CADComponentDefinition.battery(Map.of(EnumCADStat.OVERFLOW, 500)));
        component(context, ModItems.SHIELDED_BATTERY, CADComponentDefinition.battery(Map.of(EnumCADStat.OVERFLOW, 200)));
        // Colorizers have no fixed colour; Psi asks the item (ICADColorizer#getColor)
    }

    private static CADComponentDefinition assembly(int efficiency, int potency, String model) {
        return CADComponentDefinition.assembly(Map.of(EnumCADStat.EFFICIENCY, efficiency, EnumCADStat.POTENCY, potency),
                Optional.of(PsiAPI.location("item/" + model)));
    }

    private static void component(BootstrapContext<CADComponentDefinition> context, DeferredItem<?> item,
            CADComponentDefinition definition) {
        context.register(ResourceKey.create(CADComponentLookup.REGISTRY, item.getId()), definition);
    }

    public ModDatapackProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, BUILDER, Set.of(RPSIdeas.MOD_ID));
    }

    @Override
    public String getName() {
        return "PSIdeas Reborn data pack registries";
    }
}
