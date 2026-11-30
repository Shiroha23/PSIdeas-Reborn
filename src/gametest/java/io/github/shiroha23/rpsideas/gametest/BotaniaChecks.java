package io.github.shiroha23.rpsideas.gametest;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.compat.botania.BotaniaCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import velrondevs.botania.api.BotaniaAPI;
import velrondevs.botania.api.BotaniaCapabilities;
import velrondevs.botania.api.mana.ManaItem;
import velrondevs.botania.common.entity.ManaBurstEntity;
import velrondevs.botania.common.item.ManaBlasterItem;
import velrondevs.botania.common.item.ManaTabletItem;
import velrondevs.botania.registry.BotaniaItems;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.base.ModCADComponents;

import java.util.List;
import java.util.Optional;

/** The Botania checks run by {@link BotaniaGameTests}; only loaded when Botania is installed. */
final class BotaniaChecks {

    private BotaniaChecks() {}

    private static ItemStack blasterCad(GameTestHelper helper) {
        return ItemCAD.makeCAD(helper.getLevel().registryAccess(), List.of(
                new ItemStack(BotaniaCompat.BLASTER_ASSEMBLY.get()), new ItemStack(ModCADComponents.cadCoreBasic.get()),
                new ItemStack(ModCADComponents.cadSocketBasic.get())));
    }

    private static ItemStack fullTablet() {
        ItemStack tablet = new ItemStack(BotaniaItems.manaTablet);
        ManaTabletItem.setMana(tablet, ManaTabletItem.MAX_MANA);
        return tablet;
    }

    private static Player caster(GameTestHelper helper, ItemStack cad) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        // Psi only lets spells act near the caster
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(0.5, 2, 0.5)));
        player.getInventory().setItem(0, cad);
        player.getInventory().setItem(1, fullTablet());
        return player;
    }

    private static int mana(ItemStack stack) {
        ManaItem item = stack.getCapability(BotaniaCapabilities.MANA_ITEM);
        return item == null ? -1 : item.getMana();
    }

    static void contentRegistered(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        for (String piece : List.of("make_mana_burst", "drum_of_the_wild", "drum_of_the_canopy", "horn_of_the_covering",
                "drum_of_the_gathering")) {
            helper.assertTrue(PsiAPI.SPELL_PIECE_REGISTRY.containsKey(RPSIdeas.id(piece)), "piece " + piece + " missing");
        }
        helper.assertTrue(BotaniaAPI.instance().getBrewRegistry().containsKey(RPSIdeas.id("psishock"))
                && BotaniaAPI.instance().getBrewRegistry().containsKey(RPSIdeas.id("psipulse")), "brews missing");
        helper.assertTrue(CADComponentLookup.definition(registries, new ItemStack(BotaniaCompat.BLASTER_ASSEMBLY.get())).isPresent(),
                "blaster assembly has no cad_component data");
        helper.assertTrue(BotaniaCompat.isBlasterCad(blasterCad(helper)), "CAD should count as a Blaster CAD");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(RPSIdeas.id("brew/psishock")).isPresent(),
                "brew recipe missing");
        helper.succeed();
    }

    private static Optional<RecipeHolder<CraftingRecipe>> recipe(GameTestHelper helper, CraftingInput input) {
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
    }

    static void blasterRecipes(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        ItemStack cad = blasterCad(helper);
        ItemStack lens = new ItemStack(BotaniaItems.lensFire);

        // Lens in
        CraftingInput withLens = CraftingInput.of(2, 1, List.of(cad, lens));
        var lensRecipe = recipe(helper, withLens).orElseThrow(() -> new IllegalStateException("no lens recipe"));
        ItemStack lensed = lensRecipe.value().assemble(withLens, registries);
        helper.assertTrue(ManaBlasterItem.getLens(lensed).is(BotaniaItems.lensFire), "lens not set: " + lensed);

        // Lens out: the CAD alone gives back the lens
        CraftingInput alone = CraftingInput.of(1, 1, List.of(lensed));
        var outRecipe = recipe(helper, alone).orElseThrow(() -> new IllegalStateException("no lens removal recipe"));
        ItemStack bare = outRecipe.value().assemble(alone, registries);
        NonNullList<ItemStack> left = outRecipe.value().getRemainingItems(alone);
        helper.assertTrue(ManaBlasterItem.getLens(bare).isEmpty() && left.get(0).is(BotaniaItems.lensFire),
                "lens should come out: " + bare + " / " + left);

        // Clip, keeping the lens in its first slot
        CraftingInput withClip = CraftingInput.of(2, 1, List.of(lensed, new ItemStack(BotaniaItems.clip)));
        ItemStack clipped = recipe(helper, withClip).orElseThrow(() -> new IllegalStateException("no clip recipe"))
                .value().assemble(withClip, registries);
        helper.assertTrue(ManaBlasterItem.hasClip(clipped) && ManaBlasterItem.getLensAtPos(clipped, 0).is(BotaniaItems.lensFire),
                "clip not attached: " + clipped);

        // A normal CAD takes no lens
        ItemStack plain = ItemCAD.makeCAD(registries, List.of(new ItemStack(ModCADComponents.cadAssemblyIron.get()),
                new ItemStack(ModCADComponents.cadCoreBasic.get())));
        helper.assertTrue(recipe(helper, CraftingInput.of(2, 1, List.of(plain, lens))).isEmpty(), "plain CAD took a lens");
        helper.succeed();
    }

    static void formBurst(GameTestHelper helper) {
        Player player = caster(helper, blasterCad(helper));
        BlockPos at = helper.absolutePos(new BlockPos(2, 3, 2));
        var run = SpellPieceGameTests.setup(player, "make_mana_burst", "",
                new Vector3(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5), new Vector3(1, 0, 0));
        SpellPieceGameTests.exec(helper, run);
        AABB area = new AABB(at).inflate(4);
        List<ManaBurstEntity> bursts = helper.getLevel().getEntitiesOfClass(ManaBurstEntity.class, area);
        helper.assertTrue(bursts.size() == 1, "expected one burst, got " + bursts.size());
        ManaBurstEntity burst = bursts.get(0);
        helper.assertTrue(burst.getDeltaMovement().x > 0.1 && Math.abs(burst.getDeltaMovement().z) < 0.01,
                "burst should fly +x: " + burst.getDeltaMovement());
        int used = ManaTabletItem.MAX_MANA - mana(player.getInventory().getItem(1));
        helper.assertTrue(used == 120, "burst should cost 120 mana, cost " + used);
        burst.discard();
        helper.succeed();
    }

    static void needsBlaster(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(new BlockPos(2, 2, 2));
        Vector3 near = new Vector3(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5);
        ItemStack plain = ItemCAD.makeCAD(helper.getLevel().registryAccess(), List.of(
                new ItemStack(ModCADComponents.cadAssemblyIron.get()), new ItemStack(ModCADComponents.cadCoreBasic.get())));
        expectError(helper, caster(helper, plain), "make_mana_burst", "rpsideas.spellerror.trickdisabled",
                near, new Vector3(1, 0, 0));
        // Blaster CAD but no mana
        Player poor = caster(helper, blasterCad(helper));
        poor.getInventory().setItem(1, ItemStack.EMPTY);
        expectError(helper, poor, "make_mana_burst", "rpsideas.spellerror.nomana", near, new Vector3(1, 0, 0));
        // The Gathering Pulse also needs a Lens Clip
        expectError(helper, caster(helper, blasterCad(helper)), "drum_of_the_gathering", "rpsideas.spellerror.trickdisabled",
                near);
        helper.succeed();
    }

    private static void expectError(GameTestHelper helper, Player player, String piece, String error, Object... inputs) {
        try {
            SpellPieceGameTests.setup(player, piece, "", inputs).execute();
            helper.fail(piece + " should fail with " + error);
        } catch (SpellRuntimeException e) {
            helper.assertTrue(error.equals(e.getMessage()), piece + " failed with " + e.getMessage() + ", expected " + error);
        }
    }

    static void wildPulse(GameTestHelper helper) {
        BlockPos grass = new BlockPos(2, 2, 2);
        helper.setBlock(grass.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(grass, Blocks.SHORT_GRASS);
        Player player = caster(helper, blasterCad(helper));
        BlockPos abs = helper.absolutePos(grass);
        SpellPieceGameTests.exec(helper, SpellPieceGameTests.setup(player, "drum_of_the_wild", "",
                new Vector3(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5)));
        helper.succeedWhen(() -> helper.assertBlockNotPresent(Blocks.SHORT_GRASS, grass));
    }

    static void gatheringPulse(GameTestHelper helper) {
        ItemStack cad = blasterCad(helper);
        ManaBlasterItem.setClip(cad, true);
        Player player = caster(helper, cad);
        Sheep sheep = helper.spawn(EntityType.SHEEP, new BlockPos(2, 2, 2));
        BlockPos abs = helper.absolutePos(new BlockPos(2, 2, 2));
        SpellPieceGameTests.exec(helper, SpellPieceGameTests.setup(player, "drum_of_the_gathering", "",
                new Vector3(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5)));
        helper.assertTrue(sheep.isSheared(), "sheep should be sheared");
        helper.assertTrue(!helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(3),
                e -> e.getItem().is(Items.WHITE_WOOL)).isEmpty(), "wool should drop");
        helper.succeed();
    }
}
