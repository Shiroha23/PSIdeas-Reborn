package io.github.shiroha23.rpsideas.gametest;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.block.CadCaseBlock;
import io.github.shiroha23.rpsideas.block.entity.CadCaseBlockEntity;
import io.github.shiroha23.rpsideas.item.MagazineItem;
import io.github.shiroha23.rpsideas.item.RPSTools;
import io.github.shiroha23.rpsideas.registry.ModBlocks;
import io.github.shiroha23.rpsideas.registry.ModDataComponents;
import io.github.shiroha23.rpsideas.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.capability.PsiCapabilities;
import vazkii.psi.api.event.PsiEvents;
import vazkii.psi.api.spell.PreSpellCastEvent;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.base.ModCADComponents;

import java.util.List;
import java.util.Optional;

/** In-game checks for the CAD case, magazine, inline caster, keypad and cuffs. */
@GameTestHolder(RPSIdeas.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ToolGameTests {

    private ToolGameTests() {}

    private static ItemStack cad(GameTestHelper helper) {
        return ItemCAD.makeCAD(helper.getLevel().registryAccess(), List.of(
                new ItemStack(ModCADComponents.cadAssemblyIron.get()), new ItemStack(ModCADComponents.cadCoreBasic.get()),
                new ItemStack(ModCADComponents.cadSocketBasic.get())));
    }

    private static ItemStack bullet() {
        return new ItemStack(vazkii.psi.common.item.base.ModItems.spellBullet.get());
    }

    private static Optional<ItemStack> craft(GameTestHelper helper, int width, int height, ItemStack... grid) {
        CraftingInput input = CraftingInput.of(width, height, List.of(grid));
        var level = helper.getLevel();
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess()));
    }

    @GameTest(template = "floor")
    public static void cadCaseStoresAndKeepsContents(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, ModBlocks.CAD_CASES.get(DyeColor.RED).get().defaultBlockState()
                .setValue(CadCaseBlock.FACING, Direction.SOUTH).setValue(CadCaseBlock.OPEN, true));
        CadCaseBlockEntity entity = helper.getBlockEntity(pos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setItemInHand(InteractionHand.MAIN_HAND, bullet());
        helper.assertTrue(!entity.click(CadCaseBlockEntity.SLOT_CAD, player, InteractionHand.MAIN_HAND),
                "a bullet must not go into the CAD slot");
        player.setItemInHand(InteractionHand.MAIN_HAND, cad(helper));
        helper.assertTrue(entity.click(CadCaseBlockEntity.SLOT_CAD, player, InteractionHand.MAIN_HAND), "CAD not accepted");
        helper.assertTrue(player.getMainHandItem().isEmpty() && !entity.get(CadCaseBlockEntity.SLOT_CAD).isEmpty(),
                "CAD should move into the case");

        // Hoppers see it from below only
        var level = helper.getLevel();
        BlockPos abs = helper.absolutePos(pos);
        helper.assertTrue(level.getCapability(Capabilities.ItemHandler.BLOCK, abs, Direction.DOWN) != null, "no handler below");
        helper.assertTrue(level.getCapability(Capabilities.ItemHandler.BLOCK, abs, Direction.UP) == null, "handler on top");

        // Breaking drops the case with the CAD inside
        level.destroyBlock(abs, true);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2));
        helper.assertTrue(drops.size() == 1, "expected one drop, got " + drops.size());
        ItemStack dropped = drops.get(0).getItem();
        ItemContainerContents contents = dropped.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        helper.assertTrue(dropped.is(ModItems.CAD_CASES.get(DyeColor.RED).get())
                && contents.getStackInSlot(0).getItem() instanceof ItemCAD, "drop should keep the CAD: " + dropped);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void magazineFromRecipeAndSwap(GameTestHelper helper) {
        ItemStack metal = new ItemStack(vazkii.psi.common.item.base.ModItems.psimetal.get());
        ItemStack drive = new ItemStack(vazkii.psi.common.item.base.ModItems.spellDrive.get());
        ItemStack socket = new ItemStack(ModCADComponents.cadSocketLarge.get());
        ItemStack magazine = craft(helper, 2, 3, metal, drive, metal, socket, metal, drive).orElse(ItemStack.EMPTY);
        helper.assertTrue(magazine.is(ModItems.MAGAZINE.get()), "expected a magazine, got " + magazine);
        MagazineItem.Socket stats = MagazineItem.socket(magazine);
        helper.assertTrue(stats.sockets() == 8, "large socket should give 8 slots, got " + stats.sockets());

        ISocketable mag = PsiCapabilities.socketable(magazine);
        helper.assertTrue(mag != null && mag.isSocketSlotAvailable(7) && !mag.isSocketSlotAvailable(8), "magazine slots");
        mag.setBulletInSocket(0, bullet());

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack cad = cad(helper);
        player.getInventory().setItem(1, cad);
        player.setItemInHand(InteractionHand.MAIN_HAND, magazine);
        player.setShiftKeyDown(true);
        magazine.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!PsiCapabilities.socketable(cad).getBulletInSocket(0).isEmpty(), "bullet should be in the CAD");
        helper.assertTrue(PsiCapabilities.socketable(magazine).getBulletInSocket(0).isEmpty(), "magazine slot should be empty");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void inlineCasterHasOneSocket(GameTestHelper helper) {
        ISocketable caster = PsiCapabilities.socketable(new ItemStack(ModItems.INLINE_CASTER.get()));
        helper.assertTrue(caster != null && caster.isSocketSlotAvailable(0) && !caster.isSocketSlotAvailable(1),
                "inline caster should have exactly one socket");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void keypadSetsDigit(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack keypad = new ItemStack(ModItems.KEYPAD.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, keypad);
        keypad.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        keypad.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        Object digit = SpellPieceGameTests.exec(helper, SpellPieceGameTests.setup(player, "selector_keypad", ""));
        SpellPieceGameTests.expect(helper, "keypad digit", 1.0, digit);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cuffsBlockCasting(GameTestHelper helper) {
        ItemStack key = new ItemStack(ModItems.PSI_CUFF_KEY.get());
        key.set(DataComponents.CUSTOM_NAME, Component.literal("jail"));
        ItemStack cuffs = craft(helper, 2, 1, new ItemStack(ModItems.PSI_CUFFS.get()), key).orElse(ItemStack.EMPTY);
        helper.assertTrue("jail".equals(cuffs.get(ModDataComponents.CUFF_KEY_NAME.get())), "key not attached: " + cuffs);

        Player guard = helper.makeMockPlayer(GameType.SURVIVAL);
        Player prisoner = helper.makeMockPlayer(GameType.SURVIVAL);
        cuffs.getItem().interactLivingEntity(cuffs, guard, prisoner, InteractionHand.MAIN_HAND);
        helper.assertTrue(RPSTools.isCuffed(prisoner), "prisoner should be cuffed");

        PreSpellCastEvent event = new PreSpellCastEvent(10, 1F, 5, 10, new Spell(), new SpellContext().setPlayer(prisoner),
                prisoner, PlayerDataHandler.get(prisoner), cad(helper), ItemStack.EMPTY);
        helper.assertTrue(PsiEvents.post(event).isCanceled(), "cuffed player should not cast");

        ItemStack wrongKey = new ItemStack(ModItems.PSI_CUFF_KEY.get());
        wrongKey.set(DataComponents.CUSTOM_NAME, Component.literal("other"));
        helper.assertTrue(!RPSTools.CuffKey.tryUnlock(prisoner, wrongKey), "wrong key should not unlock");
        helper.assertTrue(RPSTools.CuffKey.tryUnlock(prisoner, key) && !RPSTools.isCuffed(prisoner), "key should unlock");
        helper.succeed();
    }
}
