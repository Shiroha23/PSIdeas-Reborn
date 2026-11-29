package io.github.shiroha23.rpsideas.crafting;

import io.github.shiroha23.rpsideas.registry.ModDataComponents;
import io.github.shiroha23.rpsideas.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;
import vazkii.psi.api.cad.ICADColorizer;
import vazkii.psi.common.item.base.ModItems;

/** Recipes that store other colorizers inside the liquid and cyclic colorizers. */
public final class ColorizerRecipes {

    private ColorizerRecipes() {}

    /** A colorizer that can be stored in another one (not our liquid or cyclic colorizers themselves). */
    static boolean isInheritable(ItemStack stack) {
        return stack.getItem() instanceof ICADColorizer
                && !stack.is(io.github.shiroha23.rpsideas.registry.ModItems.LIQUID_COLORIZER.get())
                && !stack.is(io.github.shiroha23.rpsideas.registry.ModItems.CYCLIC_COLORIZER.get());
    }

    /**
     * Any colorizer + water bucket = a Liquid Colorizer that inherits that colorizer's colour.
     * The bucket is kept.
     */
    public static class Liquid extends CustomRecipe {

        public Liquid(CraftingBookCategory category) {
            super(category);
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            return find(input) != null;
        }

        private static ItemStack[] find(CraftingInput input) {
            ItemStack colorizer = ItemStack.EMPTY;
            ItemStack bucket = ItemStack.EMPTY;
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.isEmpty()) {
                    continue;
                }
                if (stack.is(Items.WATER_BUCKET) && bucket.isEmpty()) {
                    bucket = stack;
                } else if (isInheritable(stack) && colorizer.isEmpty()) {
                    colorizer = stack;
                } else {
                    return null;
                }
            }
            return colorizer.isEmpty() || bucket.isEmpty() ? null : new ItemStack[] { colorizer, bucket };
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack[] parts = find(input);
            if (parts == null) {
                return ItemStack.EMPTY;
            }
            ItemStack result = new ItemStack(io.github.shiroha23.rpsideas.registry.ModItems.LIQUID_COLORIZER.get());
            ModDataComponents.set(result, ModDataComponents.INHERITED_COLORIZER, parts[0]);
            return result;
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
            for (int i = 0; i < input.size(); i++) {
                if (input.getItem(i).is(Items.WATER_BUCKET)) {
                    remaining.set(i, new ItemStack(Items.BUCKET));
                }
            }
            return remaining;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 2;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return ModRecipes.LIQUID_COLORIZER.get();
        }
    }

    /**
     * Cyclic Colorizer, shaped:
     * <pre>
     *  P     P = psi dust
     * GCG    G = glass
     *  C     C = colorizers (first, second)
     * </pre>
     */
    public static class Cyclic extends CustomRecipe {

        public Cyclic(CraftingBookCategory category) {
            super(category);
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            if (input.width() != 3 || input.height() != 3) {
                return false;
            }
            return input.getItem(0).isEmpty() && input.getItem(2).isEmpty()
                    && input.getItem(6).isEmpty() && input.getItem(8).isEmpty()
                    && input.getItem(1).is(ModItems.psidust.get())
                    && input.getItem(3).is(Tags.Items.GLASS_BLOCKS) && input.getItem(5).is(Tags.Items.GLASS_BLOCKS)
                    && isInheritable(input.getItem(4)) && isInheritable(input.getItem(7));
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack result = new ItemStack(io.github.shiroha23.rpsideas.registry.ModItems.CYCLIC_COLORIZER.get());
            ModDataComponents.set(result, ModDataComponents.CYCLIC_COLORIZERS, input.getItem(4), input.getItem(7));
            return result;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width >= 3 && height >= 3;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return ModRecipes.CYCLIC_COLORIZER.get();
        }
    }
}
