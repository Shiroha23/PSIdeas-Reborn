package io.github.shiroha23.rpsideas.datagen;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.config.FeatureCondition;
import io.github.shiroha23.rpsideas.crafting.ColorizerRecipes;
import io.github.shiroha23.rpsideas.crafting.ToolRecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.DyeColor;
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
        // Recipes of features that can be turned off in the STARTUP config
        RecipeOutput cases = out.withConditions(new FeatureCondition("cad_cases"));
        RecipeOutput magazine = out.withConditions(new FeatureCondition("spell_magazine"));
        RecipeOutput caster = out.withConditions(new FeatureCondition("inline_caster"));
        RecipeOutput cuffs = out.withConditions(new FeatureCondition("psi_cuffs"));
        RecipeOutput flow = out.withConditions(new FeatureCondition("flow_gear"));
        RecipeOutput gauss = out.withConditions(new FeatureCondition("gauss_rifle"));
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

        for (var entry : ModItems.CAD_CASES.entrySet()) {
            shaped(entry.getValue().get(), " B ", "GWG", "MMM")
                    .define('B', Items.BLACK_WOOL).define('W', wool(entry.getKey())).define('G', PSIGEM).define('M', PSIMETAL)
                    .group("rpsideas:cad_case").unlockedBy("has_psimetal", has(PSIMETAL)).save(cases);
        }
        shaped(ModItems.INLINE_CASTER.get(), "MMG", "MS ")
                .define('M', PSIMETAL).define('S', ModItems.WIDE_SOCKET.get()).define('G', PSIGEM)
                .unlockedBy("has_socket", has(ModItems.WIDE_SOCKET.get())).save(caster);
        shaped(ModItems.KEYPAD.get(), " R ", "GBG", " E ")
                .define('E', EBONY).define('G', Tags.Items.GLASS_BLOCKS).define('R', Tags.Items.DUSTS_REDSTONE)
                .define('B', Items.STONE_BUTTON).unlockedBy("has_ebony", has(EBONY)).save(out);
        shaped(ModItems.PSI_CUFFS.get(), " E ", "BDB", " E ")
                .define('E', EBONY).define('D', psidust()).define('B', Items.IRON_BARS)
                .unlockedBy("has_ebony", has(EBONY)).save(cuffs);
        shaped(ModItems.PSI_CUFF_KEY.get(), "PPP", "IDI")
                .define('I', IVORY).define('D', psidust()).define('P', Items.PAPER)
                .unlockedBy("has_ivory", has(IVORY)).save(cuffs);
        shaped(ModItems.PSIMETAL_HOE.get(), "DG", " I", " I")
                .define('I', Tags.Items.INGOTS_IRON).define('D', PSIMETAL).define('G', PSIGEM)
                .unlockedBy("has_psimetal", has(PSIMETAL)).save(out);
        shaped(ModItems.PSIMETAL_SHEARS.get(), " G", "D ")
                .define('D', PSIGEM).define('G', PSIMETAL).unlockedBy("has_psimetal", has(PSIMETAL)).save(out);
        shaped(ModItems.PSIMETAL_ROD.get(), "  I", " ID", "I G")
                .define('I', Tags.Items.INGOTS_IRON).define('D', PSIGEM).define('G', PSIMETAL)
                .unlockedBy("has_psimetal", has(PSIMETAL)).save(out);
        shaped(ModItems.PSIMETAL_SHIELD.get(), "P P", "PGP", " P ")
                .define('P', PSIMETAL).define('G', PSIGEM).unlockedBy("has_psimetal", has(PSIMETAL)).save(out);
        shaped(ModItems.BIOTIC_SENSOR.get(), " P ", "PEI", " I ")
                .define('P', PSIMETAL).define('E', Items.ENDER_EYE).define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_psimetal", has(PSIMETAL)).save(out);
        shaped(ModItems.BATTLECASTER.get(), "II ", "PID", " ID")
                .define('P', PSIMETAL).define('D', psidust()).define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_psimetal", has(PSIMETAL)).save(out);
        shaped(ModItems.GAUSS_RIFLE.get(), "C  ", "IIP", "C I")
                .define('I', Tags.Items.INGOTS_IRON).define('C', Tags.Items.INGOTS_COPPER).define('P', psidust())
                .unlockedBy("has_psidust", has(psidust())).save(gauss);
        shaped(ModItems.GAUSS_BULLET.get(), "ICP").define('I', Tags.Items.INGOTS_IRON).define('C', Tags.Items.INGOTS_COPPER).define('P', psidust())
                .unlockedBy("has_psidust", has(psidust())).save(gauss);
        SpecialRecipeBuilder.special(io.github.shiroha23.rpsideas.crafting.SocketTransferRecipe::new)
                .save(flow, RPSIdeas.id("socket_transfer").toString());
        SpecialRecipeBuilder.special(io.github.shiroha23.rpsideas.item.FlowGear.AttachBattlecaster::new)
                .save(out, RPSIdeas.id("attach_battlecaster").toString());
        SpecialRecipeBuilder.special(ToolRecipes.Magazine::new).save(magazine, RPSIdeas.id("magazine").toString());
        SpecialRecipeBuilder.special(ToolRecipes.AttachCuffKey::new).save(cuffs, RPSIdeas.id("attach_cuff_key").toString());
        SpecialRecipeBuilder.special(ColorizerRecipes.Liquid::new).save(out, RPSIdeas.id("liquid_colorizer_inherit").toString());
        SpecialRecipeBuilder.special(ColorizerRecipes.Cyclic::new).save(out, RPSIdeas.id("cyclic_colorizer").toString());
    }

    private static ItemLike wool(DyeColor color) {
        return BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(color.getSerializedName() + "_wool"));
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
