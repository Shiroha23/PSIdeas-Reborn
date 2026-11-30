package io.github.shiroha23.rpsideas.gametest;

import io.github.shiroha23.rpsideas.RPSIdeas;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import io.github.shiroha23.rpsideas.compat.Compat;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.function.Consumer;

/**
 * In-game checks for the Botania integration. They pass straight away when Botania is not
 * installed ({@code -PnoBotania}); the checks themselves are in {@link BotaniaChecks}, so this class
 * loads without Botania.
 */
@GameTestHolder(RPSIdeas.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BotaniaGameTests {

    private BotaniaGameTests() {}

    private static void ifBotania(GameTestHelper helper, Consumer<GameTestHelper> check) {
        if (Compat.botania()) {
            check.accept(helper);
        } else {
            helper.succeed();
        }
    }

    @GameTest(template = "empty")
    public static void botaniaContentRegistered(GameTestHelper helper) {
        ifBotania(helper, BotaniaChecks::contentRegistered);
    }

    @GameTest(template = "empty")
    public static void botaniaBlasterRecipes(GameTestHelper helper) {
        ifBotania(helper, BotaniaChecks::blasterRecipes);
    }

    @GameTest(template = "floor")
    public static void botaniaFormBurst(GameTestHelper helper) {
        ifBotania(helper, BotaniaChecks::formBurst);
    }

    @GameTest(template = "floor")
    public static void botaniaManaTrickNeedsBlaster(GameTestHelper helper) {
        ifBotania(helper, BotaniaChecks::needsBlaster);
    }

    @GameTest(template = "floor")
    public static void botaniaWildPulse(GameTestHelper helper) {
        ifBotania(helper, BotaniaChecks::wildPulse);
    }

    @GameTest(template = "floor")
    public static void botaniaGatheringPulse(GameTestHelper helper) {
        ifBotania(helper, BotaniaChecks::gatheringPulse);
    }
}
