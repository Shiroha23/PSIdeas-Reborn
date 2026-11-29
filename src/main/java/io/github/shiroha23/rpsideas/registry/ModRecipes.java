package io.github.shiroha23.rpsideas.registry;

import io.github.shiroha23.rpsideas.crafting.ColorizerRecipes;
import io.github.shiroha23.rpsideas.crafting.ToolRecipes;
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

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<ToolRecipes.Magazine>> MAGAZINE =
            ModRegistries.RECIPE_SERIALIZERS.register("magazine",
                    () -> new SimpleCraftingRecipeSerializer<>(ToolRecipes.Magazine::new));
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<ToolRecipes.AttachCuffKey>> ATTACH_CUFF_KEY =
            ModRegistries.RECIPE_SERIALIZERS.register("attach_cuff_key",
                    () -> new SimpleCraftingRecipeSerializer<>(ToolRecipes.AttachCuffKey::new));

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<io.github.shiroha23.rpsideas.item.FlowGear.AttachBattlecaster>> ATTACH_BATTLECASTER =
            ModRegistries.RECIPE_SERIALIZERS.register("attach_battlecaster",
                    () -> new SimpleCraftingRecipeSerializer<>(io.github.shiroha23.rpsideas.item.FlowGear.AttachBattlecaster::new));

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<io.github.shiroha23.rpsideas.crafting.SocketTransferRecipe>> SOCKET_TRANSFER =
            ModRegistries.RECIPE_SERIALIZERS.register("socket_transfer",
                    () -> new SimpleCraftingRecipeSerializer<>(io.github.shiroha23.rpsideas.crafting.SocketTransferRecipe::new));

    private ModRecipes() {}

    public static void init() {}
}
