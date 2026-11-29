package io.github.shiroha23.rpsideas.crafting;

import io.github.shiroha23.rpsideas.item.PsiTools;
import io.github.shiroha23.rpsideas.registry.ModItems;
import io.github.shiroha23.rpsideas.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;

import java.util.HashMap;
import java.util.Map;

/**
 * Upgrades a psimetal tool or exosuit piece to its ebony or ivory version, shapeless:
 * the tool + a glowstone dust + an ebony or ivory psimetal ingot. The result keeps the original's
 * bullets, enchantments, damage and name (all its item data).
 */
public class SocketTransferRecipe extends CustomRecipe {

    private static Map<Item, Map<PsiTools.Metal, Item>> table;

    public SocketTransferRecipe(CraftingBookCategory category) {
        super(category);
    }

    private static Map<Item, Map<PsiTools.Metal, Item>> table() {
        if (table == null) {
            Map<Item, Map<PsiTools.Metal, Item>> map = new HashMap<>();
            add(map, vazkii.psi.common.item.base.ModItems.psimetalPickaxe.get(), ModItems.EBONY_PICKAXE.get(), ModItems.IVORY_PICKAXE.get());
            add(map, vazkii.psi.common.item.base.ModItems.psimetalShovel.get(), ModItems.EBONY_SHOVEL.get(), ModItems.IVORY_SHOVEL.get());
            add(map, vazkii.psi.common.item.base.ModItems.psimetalAxe.get(), ModItems.EBONY_AXE.get(), ModItems.IVORY_AXE.get());
            add(map, vazkii.psi.common.item.base.ModItems.psimetalSword.get(), ModItems.EBONY_SWORD.get(), ModItems.IVORY_SWORD.get());
            add(map, ModItems.PSIMETAL_HOE.get(), ModItems.EBONY_HOE.get(), ModItems.IVORY_HOE.get());
            add(map, ModItems.PSIMETAL_SHEARS.get(), ModItems.EBONY_SHEARS.get(), ModItems.IVORY_SHEARS.get());
            add(map, ModItems.PSIMETAL_ROD.get(), ModItems.EBONY_ROD.get(), ModItems.IVORY_ROD.get());
            add(map, ModItems.PSIMETAL_SHIELD.get(), ModItems.EBONY_SHIELD.get(), null);
            add(map, vazkii.psi.common.item.base.ModItems.psimetalExosuitHelmet.get(), ModItems.EBONY_HELMET.get(), ModItems.IVORY_HELMET.get());
            add(map, vazkii.psi.common.item.base.ModItems.psimetalExosuitChestplate.get(), ModItems.EBONY_CHESTPLATE.get(), ModItems.IVORY_CHESTPLATE.get());
            add(map, vazkii.psi.common.item.base.ModItems.psimetalExosuitLeggings.get(), ModItems.EBONY_LEGGINGS.get(), ModItems.IVORY_LEGGINGS.get());
            add(map, vazkii.psi.common.item.base.ModItems.psimetalExosuitBoots.get(), ModItems.EBONY_BOOTS.get(), ModItems.IVORY_BOOTS.get());
            table = map;
        }
        return table;
    }

    private static void add(Map<Item, Map<PsiTools.Metal, Item>> map, Item from, Item ebony, Item ivory) {
        Map<PsiTools.Metal, Item> results = new HashMap<>();
        results.put(PsiTools.Metal.EBONY, ebony);
        if (ivory != null) {
            results.put(PsiTools.Metal.IVORY, ivory);
        }
        map.put(from, results);
    }

    /** The item to make, and the tool to copy from; null when the grid is not this recipe. */
    private static Object[] find(CraftingInput input) {
        ItemStack tool = ItemStack.EMPTY;
        PsiTools.Metal metal = null;
        boolean glowstone = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(Tags.Items.DUSTS_GLOWSTONE) && !glowstone) {
                glowstone = true;
            } else if (stack.is(PsiTools.Metal.EBONY.ingot()) && metal == null) {
                metal = PsiTools.Metal.EBONY;
            } else if (stack.is(PsiTools.Metal.IVORY.ingot()) && metal == null) {
                metal = PsiTools.Metal.IVORY;
            } else if (table().containsKey(stack.getItem()) && tool.isEmpty()) {
                tool = stack;
            } else {
                return null;
            }
        }
        if (!glowstone || metal == null || tool.isEmpty()) {
            return null;
        }
        Item result = table().get(tool.getItem()).get(metal);
        return result == null ? null : new Object[] { result, tool };
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return find(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Object[] found = find(input);
        if (found == null) {
            return ItemStack.EMPTY;
        }
        return ((ItemStack) found[1]).transmuteCopy((Item) found[0], 1);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.SOCKET_TRANSFER.get();
    }
}
