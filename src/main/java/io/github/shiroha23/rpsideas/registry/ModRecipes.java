package io.github.shiroha23.rpsideas.registry;

import io.github.shiroha23.rpsideas.crafting.ColorizerRecipes;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModRecipes {

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<ColorizerRecipes.Liquid>> LIQUID_COLORIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("liquid_colorizer",
                    () -> new SimpleCraftingRecipeSerializer<>(ColorizerRecipes.Liquid::new));
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<ColorizerRecipes.Cyclic>> CYCLIC_COLORIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("cyclic_colorizer",
                    () -> new SimpleCraftingRecipeSerializer<>(ColorizerRecipes.Cyclic::new));

    private ModRecipes() {}

    public static void init() {}
}
