package io.github.shiroha23.rpsideas.compat;

import com.mojang.serialization.MapCodec;
import io.github.shiroha23.rpsideas.RPSIdeas;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * Which optional integrations are active. Kept free of other mods' classes so it can always load.
 */
public final class Compat {

    private static Boolean botania;

    private Compat() {}

    /**
     * Whether the Botania integration is on: a mod with id {@code botania} is installed and it is
     * Botania Revived (Java packages {@code velrondevs.botania}). Official Botania builds use other
     * packages, so the integration stays off with them.
     */
    public static boolean botania() {
        if (botania == null) {
            boolean loaded = ModList.get().isLoaded("botania");
            boolean revived = false;
            if (loaded) {
                try {
                    Class.forName("velrondevs.botania.api.BotaniaAPI", false, Compat.class.getClassLoader());
                    revived = true;
                } catch (ClassNotFoundException e) {
                    RPSIdeas.LOGGER.warn("Botania is installed but it is not Botania Revived; the Botania integration is off");
                }
            }
            botania = loaded && revived;
        }
        return botania;
    }

    /** Data condition {@code rpsideas:botania}: true when {@link #botania()} is. */
    public record BotaniaCondition() implements ICondition {

        public static final BotaniaCondition INSTANCE = new BotaniaCondition();
        public static final MapCodec<BotaniaCondition> CODEC = MapCodec.unit(INSTANCE);

        @Override
        public boolean test(IContext context) {
            return botania();
        }

        @Override
        public MapCodec<? extends ICondition> codec() {
            return CODEC;
        }
    }
}
