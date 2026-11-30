package io.github.shiroha23.rpsideas;

import io.github.shiroha23.rpsideas.compat.Compat;
import io.github.shiroha23.rpsideas.compat.botania.BotaniaCompat;
import com.mojang.logging.LogUtils;
import io.github.shiroha23.rpsideas.config.FeatureCondition;
import io.github.shiroha23.rpsideas.config.RPSConfig;
import io.github.shiroha23.rpsideas.effect.ModEffects;
import net.neoforged.fml.config.ModConfig;
import io.github.shiroha23.rpsideas.item.ComponentEvents;
import io.github.shiroha23.rpsideas.registry.ModDataComponents;
import io.github.shiroha23.rpsideas.registry.ModItems;
import io.github.shiroha23.rpsideas.registry.ModRecipes;
import io.github.shiroha23.rpsideas.registry.ModBlocks;
import io.github.shiroha23.rpsideas.registry.ModEntities;
import io.github.shiroha23.rpsideas.registry.ModRegistries;
import io.github.shiroha23.rpsideas.spell.ModSpellPieces;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(RPSIdeas.MOD_ID)
public final class RPSIdeas {

    public static final String MOD_ID = "rpsideas";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RPSIdeas(IEventBus modBus, ModContainer container) {
        ModBlocks.init();
        ModEntities.init();
        ModDataComponents.init();
        ModItems.init();
        ModRecipes.init();
        ModEffects.register(modBus);
        ModSpellPieces.init();
        ModRegistries.register(modBus);
        if (Compat.botania()) {
            BotaniaCompat.init(modBus);
        }
        FeatureCondition.CONDITIONS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, RPSConfig.SERVER_SPEC);
        container.registerConfig(ModConfig.Type.STARTUP, RPSConfig.STARTUP_SPEC);
        ComponentEvents.registerPsiListeners();
        io.github.shiroha23.rpsideas.item.FlowGear.registerPsiListeners();
        LOGGER.info("PSIdeas Reborn loading");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
