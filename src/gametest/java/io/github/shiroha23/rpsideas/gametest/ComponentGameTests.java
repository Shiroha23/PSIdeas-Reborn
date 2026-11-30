package io.github.shiroha23.rpsideas.gametest;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.registry.ModDataComponents;
import io.github.shiroha23.rpsideas.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.event.PsiEvents;
import vazkii.psi.api.spell.PreSpellCastEvent;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.base.ModCADComponents;

import java.util.List;
import java.util.Optional;

/** In-game checks for the CAD components and colorizer recipes. */
@GameTestHolder(RPSIdeas.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ComponentGameTests {

    private static final String TEMPLATE = "empty";

    private ComponentGameTests() {}

    private static ItemStack cad(GameTestHelper helper, ItemStack... parts) {
        return ItemCAD.makeCAD(helper.getLevel().registryAccess(), List.of(parts));
    }

    private static int stat(ItemStack cad, EnumCADStat stat) {
        return ((ICAD) cad.getItem()).getStatValue(cad, stat);
    }

    @GameTest(template = TEMPLATE)
    public static void componentStatsComeFromData(GameTestHelper helper) {
        ItemStack cad = cad(helper,
                new ItemStack(ModItems.OVERVOLTED_CAD_ASSEMBLY.get()),
                new ItemStack(ModItems.OPTIMIZED_CAD_CORE.get()),
                new ItemStack(ModItems.WIDE_SOCKET.get()),
                new ItemStack(ModItems.UNSTABLE_BATTERY.get()));
        SpellPieceGameTests.expect(helper, "potency", 470, stat(cad, EnumCADStat.POTENCY));
        SpellPieceGameTests.expect(helper, "efficiency", 90, stat(cad, EnumCADStat.EFFICIENCY));
        SpellPieceGameTests.expect(helper, "projection", 12, stat(cad, EnumCADStat.PROJECTION));
        SpellPieceGameTests.expect(helper, "complexity", 16, stat(cad, EnumCADStat.COMPLEXITY));
        SpellPieceGameTests.expect(helper, "bandwidth", 9, stat(cad, EnumCADStat.BANDWIDTH));
        SpellPieceGameTests.expect(helper, "overflow", 800, stat(cad, EnumCADStat.OVERFLOW));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void undervoltedAddsProjection(GameTestHelper helper) {
        ItemStack cad = cad(helper,
                new ItemStack(ModItems.UNDERVOLTED_CAD_ASSEMBLY.get()),
                new ItemStack(ModItems.OPTIMIZED_CAD_CORE.get()));
        SpellPieceGameTests.expect(helper, "projection", 13, stat(cad, EnumCADStat.PROJECTION));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void creativeColorizerMaxesStats(GameTestHelper helper) {
        ItemStack cad = cad(helper,
                new ItemStack(ModCADComponents.cadAssemblyIron.get()),
                new ItemStack(ModCADComponents.cadCoreBasic.get()),
                new ItemStack(ModItems.CREATIVE_COLORIZER.get()));
        SpellPieceGameTests.expect(helper, "potency", -1, stat(cad, EnumCADStat.POTENCY));
        SpellPieceGameTests.expect(helper, "complexity", -1, stat(cad, EnumCADStat.COMPLEXITY));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void overclockedSlowsCooldown(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack over = cad(helper, new ItemStack(ModItems.OVERCLOCKED_CAD_ASSEMBLY.get()),
                new ItemStack(ModCADComponents.cadCoreBasic.get()));
        ItemStack under = cad(helper, new ItemStack(ModItems.UNDERCLOCKED_CAD_ASSEMBLY.get()),
                new ItemStack(ModCADComponents.cadCoreBasic.get()));
        SpellPieceGameTests.expect(helper, "overclocked cooldown", 12, castCooldown(player, over, 10));
        SpellPieceGameTests.expect(helper, "underclocked cooldown", 15, castCooldown(player, under, 20));
        helper.succeed();
    }

    private static int castCooldown(Player player, ItemStack cad, int cooldown) {
        PreSpellCastEvent event = new PreSpellCastEvent(100, 1F, 5, cooldown, new Spell(),
                new SpellContext().setPlayer(player), player, PlayerDataHandler.get(player), cad, ItemStack.EMPTY);
        return PsiEvents.post(event).getCooldown();
    }

    private static Optional<ItemStack> craft(GameTestHelper helper, int width, int height, ItemStack... grid) {
        CraftingInput input = CraftingInput.of(width, height, List.of(grid));
        var level = helper.getLevel();
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess()));
    }

    @GameTest(template = TEMPLATE)
    public static void liquidColorizerInheritsAndDyes(GameTestHelper helper) {
        ItemStack red = new ItemStack(ModCADComponents.cadColorizerRed.get());
        ItemStack liquid = craft(helper, 2, 1, red, new ItemStack(Items.WATER_BUCKET)).orElse(ItemStack.EMPTY);
        helper.assertTrue(liquid.is(ModItems.LIQUID_COLORIZER.get()), "expected a liquid colorizer, got " + liquid);
        helper.assertTrue(ModDataComponents.get(liquid, ModDataComponents.INHERITED_COLORIZER, 0)
                .is(ModCADComponents.cadColorizerRed.get()), "red colorizer not inherited");
        SpellPieceGameTests.expect(helper, "inherited colour", 0xFF0000, ModItems.LIQUID_COLORIZER.get().getColor(liquid));

        // Vanilla dyeing works because the colorizer is in #minecraft:dyeable
        ItemStack dyed = craft(helper, 2, 1, liquid, new ItemStack(Items.BLUE_DYE)).orElse(ItemStack.EMPTY);
        helper.assertTrue(dyed.has(DataComponents.DYED_COLOR), "dyeing did not work: " + dyed);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void cyclicColorizerRecipe(GameTestHelper helper) {
        ItemStack e = ItemStack.EMPTY;
        ItemStack glass = new ItemStack(Items.GLASS);
        ItemStack dust = new ItemStack(vazkii.psi.common.item.base.ModItems.psidust.get());
        ItemStack white = new ItemStack(ModCADComponents.cadColorizerWhite.get());
        ItemStack black = new ItemStack(ModCADComponents.cadColorizerBlack.get());
        ItemStack result = craft(helper, 3, 3, e, dust, e, glass, white, glass, e, black, e).orElse(ItemStack.EMPTY);
        helper.assertTrue(result.is(ModItems.CYCLIC_COLORIZER.get()), "expected a cyclic colorizer, got " + result);
        helper.assertTrue(ModDataComponents.get(result, ModDataComponents.CYCLIC_COLORIZERS, 0).is(white.getItem())
                && ModDataComponents.get(result, ModDataComponents.CYCLIC_COLORIZERS, 1).is(black.getItem()), "colours not stored");
        helper.succeed();
    }

    /**
     * The Shielded Battery gives back exactly the Psi lost to a hit, never more.
     */
    @GameTest(template = "floor")
    public static void shieldedBatteryRestoresOnlyWhatWasLost(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2, 2.5)));
        helper.getLevel().addFreshEntity(player);
        player.getInventory().setItem(0, cad(helper, new ItemStack(ModCADComponents.cadAssemblyIron.get()),
                new ItemStack(ModCADComponents.cadCoreBasic.get()), new ItemStack(ModItems.SHIELDED_BATTERY.get())));
        var data = PlayerDataHandler.get(player);
        int before = data.getTotalPsi() / 2;
        data.availablePsi = before;
        player.hurt(helper.getLevel().damageSources().generic(), 4F);
        helper.assertTrue(player.getHealth() < player.getMaxHealth(), "the player should have been hurt");
        helper.assertTrue(data.availablePsi == before, "Psi should stay at " + before + ", is " + data.availablePsi);
        player.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void componentRecipesLoaded(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        for (String id : List.of("wide_socket", "optimized_cad_core", "overvolted_cad_assembly", "shielded_battery")) {
            helper.assertTrue(recipes.byKey(RPSIdeas.id(id)).isPresent(), "missing recipe " + id);
        }
        helper.succeed();
    }
}
