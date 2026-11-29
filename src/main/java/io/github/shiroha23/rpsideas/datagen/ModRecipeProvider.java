package io.github.shiroha23.rpsideas.datagen;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.crafting.ColorizerRecipes;
import io.github.shiroha23.rpsideas.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.Tags;

import java.util.concurrent.CompletableFuture;

/** Crafting recipes, converted from the original mod's recipe JSON. */
public final class ModRecipeProvider extends RecipeProvider {

    private static final TagKey<Item> PSIMETAL = ItemTags.create(net.minecraft.resources.ResourceLocation.parse("c:ingots/psimetal"));
    private static final TagKey<Item> EBONY = ItemTags.create(net.minecraft.resources.ResourceLocation.parse("c:ingots/ebony_psimetal"));
    private static final TagKey<Item> IVORY = ItemTags.create(net.minecraft.resources.ResourceLocation.parse("c:ingots/ivory_psimetal"));
    private static final TagKey<Item> PSIGEM = ItemTags.create(net.minecraft.resources.ResourceLocation.parse("c:gems/psigem"));

    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    private static ItemLike psidust() {
        return vazkii.psi.common.item.base.ModItems.psidust.get();
    }

    @Override
    protected void buildRecipes(RecipeOutput out) {
        shaped(ModItems.WIDE_SOCKET.get(), " GI", "DI ", "I  ")
                .define('I', Tags.Items.INGOTS_IRON).define('D', psidust()).define('G', Tags.Items.DUSTS_GLOWSTONE)
                .unlockedBy("has_psidust", has(psidust())).save(out);

        shaped(ModItems.VIRTUAL_THREAD_CAD_CORE.get(), " P ", "RGR", " P ")
                .define('R', Tags.Items.DUSTS_REDSTONE).define('P', PSIMETAL).define('G', PSIGEM)
                .unlockedBy("has_psigem", has(PSIGEM)).save(out);
        shaped(ModItems.HYPERTHREADED_CAD_CORE.get(), " R ", "GVG", " R ")
                .define('R', Tags.Items.DUSTS_REDSTONE).define('V', ModItems.VIRTUAL_THREAD_CAD_CORE.get()).define('G', PSIMETAL)
                .unlockedBy("has_core", has(ModItems.VIRTUAL_THREAD_CAD_CORE.get())).save(out);
        shaped(ModItems.OPTIMIZED_CAD_CORE.get(), " G ", "RPR", " G ")
                .define('R', Tags.Items.DUSTS_GLOWSTONE).define('P', PSIMETAL).define('G', PSIGEM)
                .unlockedBy("has_psigem", has(PSIGEM)).save(out);

        assembly(out, ModItems.OVERCLOCKED_CAD_ASSEMBLY.get(), IVORY, Tags.Items.DUSTS_GLOWSTONE);
        assembly(out, ModItems.UNDERCLOCKED_CAD_ASSEMBLY.get(), IVORY, Tags.Items.DUSTS_REDSTONE);
        assembly(out, ModItems.OVERVOLTED_CAD_ASSEMBLY.get(), EBONY, Tags.Items.DUSTS_GLOWSTONE);
        assembly(out, ModItems.UNDERVOLTED_CAD_ASSEMBLY.get(), EBONY, Tags.Items.DUSTS_REDSTONE);

        shaped(ModItems.UNSTABLE_BATTERY.get(), " I ", "EPE", " G ")
                .define('I', Tags.Items.INGOTS_GOLD).define('E', EBONY).define('P', PSIGEM).define('G', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_ebony", has(EBONY)).save(out);
        shaped(ModItems.TWINFLOW_BATTERY.get(), "I I", "PEP", "G G")
                .define('E', IVORY).define('P', PSIGEM).define('I', Tags.Items.INGOTS_IRON).define('G', Tags.Items.INGOTS_GOLD)
                .unlockedBy("has_ivory", has(IVORY)).save(out);
        shaped(ModItems.SHIELDED_BATTERY.get(), "I I", "PEP", "I I")
                .define('E', EBONY).define('P', PSIGEM).define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_ebony", has(EBONY)).save(out);

        shaped(ModItems.LIQUID_COLORIZER.get(), " D ", "GBG", " I ")
                .define('I', Tags.Items.INGOTS_IRON).define('G', Tags.Items.GLASS_BLOCKS)
                .define('B', Items.WATER_BUCKET).define('D', psidust())
                .unlockedBy("has_psidust", has(psidust())).save(out);

        SpecialRecipeBuilder.special(ColorizerRecipes.Liquid::new).save(out, RPSIdeas.id("liquid_colorizer_inherit").toString());
        SpecialRecipeBuilder.special(ColorizerRecipes.Cyclic::new).save(out, RPSIdeas.id("cyclic_colorizer").toString());
    }

    private static ShapedRecipeBuilder shaped(ItemLike result, String... rows) {
        ShapedRecipeBuilder builder = ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, result);
        for (String row : rows) {
            builder.pattern(row);
        }
        return builder;
    }

    private static void assembly(RecipeOutput out, ItemLike result, TagKey<Item> metal, TagKey<Item> dust) {
        shaped(result, "III", "IDD").define('I', metal).define('D', dust).unlockedBy("has_metal", has(metal)).save(out);
    }
}
