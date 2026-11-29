package io.github.shiroha23.rpsideas.datagen;

import io.github.shiroha23.rpsideas.RPSIdeas;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@EventBusSubscriber(modid = RPSIdeas.MOD_ID)
public final class DataGenerators {

    private DataGenerators() {}

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();

        // Language files are hand-maintained in src/main/resources/assets/rpsideas/lang.
        var lookup = event.getLookupProvider();
        generator.addProvider(event.includeServer(), new ModDatapackProvider(output, lookup));
        generator.addProvider(event.includeServer(), new ModRecipeProvider(output, lookup));
        var blockTags = generator.addProvider(event.includeServer(), new BlockTagsProvider(output, lookup,
                RPSIdeas.MOD_ID, event.getExistingFileHelper()) {
            @Override
            protected void addTags(net.minecraft.core.HolderLookup.Provider provider) {}
        });
        generator.addProvider(event.includeServer(), new ModItemTagsProvider(output, lookup,
                blockTags.contentsGetter(), event.getExistingFileHelper()));
    }
}
