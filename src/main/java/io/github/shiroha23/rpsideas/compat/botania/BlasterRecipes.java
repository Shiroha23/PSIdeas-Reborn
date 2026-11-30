package io.github.shiroha23.rpsideas.compat.botania;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import velrondevs.botania.api.mana.BasicLensItem;
import velrondevs.botania.api.mana.ControlLensItem;
import velrondevs.botania.common.item.ManaBlasterItem;
import velrondevs.botania.registry.BotaniaItems;

/** Crafting a lens or a Lens Clip into a Blaster CAD, like Botania's Mana Blaster recipes. */
public final class BlasterRecipes {

    private BlasterRecipes() {}

    /** The one Blaster CAD in the grid plus at most one other stack matching {@code other}; else null. */
    private static Found find(CraftingInput input, java.util.function.Predicate<ItemStack> other) {
        int cad = -1;
        int found = -1;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (BotaniaCompat.isBlasterCad(stack)) {
                if (cad >= 0) {
                    return null;
                }
                cad = i;
            } else if (other.test(stack)) {
                if (found >= 0) {
                    return null;
                }
                found = i;
            } else {
                return null;
            }
        }
        return cad < 0 ? null : new Found(cad, found);
    }

    private record Found(int cad, int other) {}

    /**
     * CAD + lens puts the lens in; a CAD that already has a lens, alone, takes it out (the lens is
     * left in the grid). Control lenses are not allowed, as with the Mana Blaster.
     */
    public static class Lens extends CustomRecipe {

        public Lens(CraftingBookCategory category) {
            super(category);
        }

        private static boolean isLens(ItemStack stack) {
            return stack.getItem() instanceof BasicLensItem
                    && !(stack.getItem() instanceof ControlLensItem control && control.isControlLens(stack));
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            Found found = find(input, Lens::isLens);
            return found != null && (found.other >= 0) != !ManaBlasterItem.getLens(input.getItem(found.cad)).isEmpty();
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            Found found = find(input, Lens::isLens);
            if (found == null) {
                return ItemStack.EMPTY;
            }
            ItemStack cad = input.getItem(found.cad).copyWithCount(1);
            ManaBlasterItem.setLens(cad, found.other >= 0 ? input.getItem(found.other).copyWithCount(1) : ItemStack.EMPTY);
            return cad;
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            NonNullList<ItemStack> remaining = super.getRemainingItems(input);
            Found found = find(input, Lens::isLens);
            if (found != null && found.other < 0) {
                remaining.set(found.cad, ManaBlasterItem.getLens(input.getItem(found.cad)).copy());
            }
            return remaining;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 1;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return BotaniaCompat.LENS_RECIPE.get();
        }
    }

    /** CAD + Lens Clip adds the clip, keeping the current lens in the first clip slot. */
    public static class Clip extends CustomRecipe {

        public Clip(CraftingBookCategory category) {
            super(category);
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            Found found = find(input, stack -> stack.is(BotaniaItems.clip));
            return found != null && found.other >= 0 && !ManaBlasterItem.hasClip(input.getItem(found.cad));
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            Found found = find(input, stack -> stack.is(BotaniaItems.clip));
            if (found == null || found.other < 0) {
                return ItemStack.EMPTY;
            }
            ItemStack cad = input.getItem(found.cad).copyWithCount(1);
            ItemStack lens = ManaBlasterItem.getLens(cad);
            ManaBlasterItem.setLens(cad, ItemStack.EMPTY);
            ManaBlasterItem.setClip(cad, true);
            ManaBlasterItem.setLensAtPos(cad, lens, 0);
            return cad;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 2;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return BotaniaCompat.CLIP_RECIPE.get();
        }
    }
}
