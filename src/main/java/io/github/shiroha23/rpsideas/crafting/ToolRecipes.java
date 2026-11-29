package io.github.shiroha23.rpsideas.crafting;

import io.github.shiroha23.rpsideas.item.MagazineItem;
import io.github.shiroha23.rpsideas.registry.ModDataComponents;
import io.github.shiroha23.rpsideas.registry.ModItems;
import io.github.shiroha23.rpsideas.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.util.Lazy;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.cad.EnumCADComponent;

/** Recipes for the Spell Magazine and the Psi-Cuffs that need item data. */
public final class ToolRecipes {

    private static final TagKey<Item> PSIMETAL = ItemTags.create(ResourceLocation.parse("c:ingots/psimetal"));

    private ToolRecipes() {}

    /**
     * Spell Magazine, shaped (2 wide, 3 high):
     * <pre>
     * MD   M = psimetal ingot
     * MS   D = spell drive
     * MD   S = any CAD socket (decides the magazine's size)
     * </pre>
     */
    public static class Magazine extends CustomRecipe {

        private static final Lazy<Item> SPELL_DRIVE = Lazy.of(() -> vazkii.psi.common.item.base.ModItems.spellDrive.get());

        public Magazine(CraftingBookCategory category) {
            super(category);
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            if (input.width() != 2 || input.height() != 3) {
                return false;
            }
            for (int row = 0; row < 3; row++) {
                if (!input.getItem(0, row).is(PSIMETAL)) {
                    return false;
                }
            }
            return input.getItem(1, 0).is(SPELL_DRIVE.get()) && input.getItem(1, 2).is(SPELL_DRIVE.get())
                    && CADComponentLookup.isComponent(level.registryAccess(), input.getItem(1, 1), EnumCADComponent.SOCKET);
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            return MagazineItem.withSocket(ModItems.MAGAZINE.get(), registries, input.getItem(1, 1));
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width >= 2 && height >= 3;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return ModRecipes.MAGAZINE.get();
        }
    }

    /** Cuffs + a key renamed in an anvil: the cuffs now open with that key. The key is given back. */
    public static class AttachCuffKey extends CustomRecipe {

        public AttachCuffKey(CraftingBookCategory category) {
            super(category);
        }

        private static ItemStack[] find(CraftingInput input) {
            ItemStack cuffs = ItemStack.EMPTY;
            ItemStack key = ItemStack.EMPTY;
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.isEmpty()) {
                    continue;
                }
                if (stack.is(ModItems.PSI_CUFFS.get()) && cuffs.isEmpty()) {
                    cuffs = stack;
                } else if (stack.is(ModItems.PSI_CUFF_KEY.get()) && key.isEmpty() && stack.has(DataComponents.CUSTOM_NAME)) {
                    key = stack;
                } else {
                    return null;
                }
            }
            return cuffs.isEmpty() || key.isEmpty() ? null : new ItemStack[] { cuffs, key };
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            return find(input) != null;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack[] parts = find(input);
            if (parts == null) {
                return ItemStack.EMPTY;
            }
            ItemStack result = parts[0].copyWithCount(1);
            result.set(ModDataComponents.CUFF_KEY_NAME.get(), parts[1].getHoverName().getString());
            return result;
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
            for (int i = 0; i < input.size(); i++) {
                if (input.getItem(i).is(ModItems.PSI_CUFF_KEY.get())) {
                    remaining.set(i, input.getItem(i).copyWithCount(1));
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
            return ModRecipes.ATTACH_CUFF_KEY.get();
        }
    }
}
