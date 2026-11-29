package io.github.shiroha23.rpsideas.gametest;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.entity.GaussPulseEntity;
import io.github.shiroha23.rpsideas.item.FlowGear;
import io.github.shiroha23.rpsideas.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.capability.PsiCapabilities;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.base.ModCADComponents;

import java.util.List;
import java.util.Optional;

/** In-game checks for the Flow gear, battlecaster and Gauss rifle. */
@GameTestHolder(RPSIdeas.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GearGameTests {

    private GearGameTests() {}

    private static Optional<ItemStack> craft(GameTestHelper helper, int width, int height, ItemStack... grid) {
        CraftingInput input = CraftingInput.of(width, height, List.of(grid));
        var level = helper.getLevel();
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess()));
    }

    @GameTest(template = "empty")
    public static void socketTransferKeepsBullets(GameTestHelper helper) {
        ItemStack pick = new ItemStack(vazkii.psi.common.item.base.ModItems.psimetalPickaxe.get());
        PsiCapabilities.socketable(pick).setBulletInSocket(1, new ItemStack(vazkii.psi.common.item.base.ModItems.spellBullet.get()));
        ItemStack ebony = new ItemStack(vazkii.psi.common.item.base.ModItems.ebonyPsimetal.get());
        ItemStack result = craft(helper, 3, 1, pick, new ItemStack(Items.GLOWSTONE_DUST), ebony).orElse(ItemStack.EMPTY);
        helper.assertTrue(result.is(ModItems.EBONY_PICKAXE.get()), "expected an ebony flowpick, got " + result);
        ISocketable socketable = PsiCapabilities.socketable(result);
        helper.assertTrue(socketable != null && !socketable.getBulletInSocket(1).isEmpty(), "bullet was not kept");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gearIsSocketable(GameTestHelper helper) {
        for (var item : List.of(ModItems.IVORY_SWORD, ModItems.EBONY_HOE, ModItems.PSIMETAL_ROD, ModItems.PSIMETAL_SHIELD,
                ModItems.EBONY_CHESTPLATE, ModItems.IVORY_BOOTS)) {
            ISocketable socketable = PsiCapabilities.socketable(new ItemStack(item.get()));
            helper.assertTrue(socketable != null && socketable.isSocketSlotAvailable(2) && !socketable.isSocketSlotAvailable(3),
                    item.getId() + " should have three sockets");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void battlecasterAttaches(GameTestHelper helper) {
        ItemStack hoe = new ItemStack(ModItems.PSIMETAL_HOE.get());
        ItemStack result = craft(helper, 2, 1, hoe, new ItemStack(ModItems.BATTLECASTER.get())).orElse(ItemStack.EMPTY);
        helper.assertTrue(FlowGear.hasBattlecaster(result), "battlecaster not attached: " + result);
        ItemStack sword = new ItemStack(vazkii.psi.common.item.base.ModItems.psimetalSword.get());
        helper.assertTrue(craft(helper, 2, 1, sword, new ItemStack(ModItems.BATTLECASTER.get())).isEmpty(),
                "swords should not take a battlecaster");
        helper.succeed();
    }

    @GameTest(template = "floor", timeoutTicks = 60)
    public static void gaussShotBouncesBullet(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        Vec3 start = helper.absoluteVec(new Vec3(2.5, 3.5, 2.5));
        player.moveTo(start.x, start.y, start.z, 0, 90); // looking straight down at the floor
        player.getInventory().setItem(8, ItemCAD.makeCAD(helper.getLevel().registryAccess(), List.of(
                new ItemStack(ModCADComponents.cadAssemblyIron.get()), new ItemStack(ModCADComponents.cadCoreBasic.get()))));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GAUSS_RIFLE.get()));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.GAUSS_BULLET.get(), 2));
        ModItems.GAUSS_RIFLE.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(8);
        List<GaussPulseEntity> pulses = helper.getLevel().getEntitiesOfClass(GaussPulseEntity.class, area);
        helper.assertTrue(pulses.size() == 1, "expected one pulse, found " + pulses.size());
        // In creative the bullet is not used up, and a creative shot does not drop one either
        helper.assertTrue(player.getOffhandItem().getCount() == 2, "creative should keep the bullet");
        helper.succeedWhen(() -> {
            helper.assertTrue(pulses.get(0).isRemoved(), "pulse still flying");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty(),
                    "creative shot should not drop a bullet");
        });
    }
}
