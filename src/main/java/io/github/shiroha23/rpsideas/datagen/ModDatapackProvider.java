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
            });

    public ModDatapackProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, BUILDER, Set.of(RPSIdeas.MOD_ID));
    }

    @Override
    public String getName() {
        return "Random PSIdeas data pack registries";
    }
}
