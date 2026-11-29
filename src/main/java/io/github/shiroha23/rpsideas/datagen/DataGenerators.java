package io.github.shiroha23.rpsideas.datagen;

import io.github.shiroha23.rpsideas.RPSIdeas;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@EventBusSubscriber(modid = RPSIdeas.MOD_ID)
public final class DataGenerators {

    private DataGenerators() {}

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();

        // Language files are hand-maintained in src/main/resources/assets/rpsideas/lang.
        generator.addProvider(event.includeServer(), new ModDatapackProvider(output, event.getLookupProvider()));
        // Later phases: models, recipes, loot tables, tags.
    }
}
