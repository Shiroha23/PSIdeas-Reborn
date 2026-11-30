package io.github.shiroha23.rpsideas.compat.botania;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import velrondevs.botania.api.BotaniaRegistries;
import velrondevs.botania.api.brew.Brew;
import velrondevs.botania.common.item.ManaBlasterItem;
import velrondevs.botania.registry.BotaniaSounds;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.spell.SpellPiece;
import vazkii.psi.api.spell.SpellPieceType;
import vazkii.psi.common.item.component.ItemCADAssembly;
import io.github.shiroha23.rpsideas.effect.ModEffects;

/**
 * Optional integration with Botania, built against Botania Revived (the NeoForge port, whose Java
 * packages are {@code velrondevs.botania}). Only loaded when {@link io.github.shiroha23.rpsideas.compat.Compat#botania()};
 * nothing outside this package refers to Botania classes.
 * <ul>
 * <li>Blaster CAD Assembly: a CAD built with it holds a Mana Blaster lens (and a Lens Clip), and
 * enables the mana tricks.</li>
 * <li>Mana Manipulation pieces: Trick: Form Burst and four drum-like pulses.</li>
 * <li>Two Botania brews made from this mod's effects.</li>
 * </ul>
 * Data that needs Botania (the CAD component stats, the piece group, recipes) carries the
 * {@code rpsideas:botania} condition.
 */
public final class BotaniaCompat {

    public static final String MOD_ID = "botania";

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RPSIdeas.MOD_ID);
    private static final DeferredRegister<SpellPieceType> PIECES =
            DeferredRegister.create(PsiAPI.SPELL_PIECE_REGISTRY_TYPE_KEY, RPSIdeas.MOD_ID);
    private static final DeferredRegister<Brew> BREWS = DeferredRegister.create(BotaniaRegistries.BREWS, RPSIdeas.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, RPSIdeas.MOD_ID);

    public static final DeferredItem<Item> BLASTER_ASSEMBLY = ITEMS.registerItem("cad_assembly_mana_blaster",
            p -> new ItemCADAssembly(p, "cad_blaster"), new Item.Properties().stacksTo(1));

    public static final DeferredHolder<Brew, Brew> PSISHOCK_BREW = BREWS.register("psishock",
            () -> new Brew(0xA0A0FF, 16000, new MobEffectInstance(ModEffects.PSISHOCK, 300)).setNotBloodPendantInfusable());
    public static final DeferredHolder<Brew, Brew> PSIPULSE_BREW = BREWS.register("psipulse",
            () -> new Brew(0xFF5050, 32000, new MobEffectInstance(ModEffects.PSIPULSE, 600))
                    .setNotIncenseInfusable().setNotBloodPendantInfusable());

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<BlasterRecipes.Lens>> LENS_RECIPE =
            SERIALIZERS.register("blaster_lens", () -> new SimpleCraftingRecipeSerializer<>(BlasterRecipes.Lens::new));
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<BlasterRecipes.Clip>> CLIP_RECIPE =
            SERIALIZERS.register("blaster_clip", () -> new SimpleCraftingRecipeSerializer<>(BlasterRecipes.Clip::new));

    public static final String MANA_PSIONICS = "mana_psionics";

    static {
        piece("make_mana_burst", PieceTrickFormBurst.class);
        piece("drum_of_the_wild", PieceTrickDrum.Wild.class);
        piece("drum_of_the_canopy", PieceTrickDrum.Canopy.class);
        piece("horn_of_the_covering", PieceTrickDrum.Covering.class);
        piece("drum_of_the_gathering", PieceTrickDrum.Gathering.class);
    }

    private BotaniaCompat() {}

    private static void piece(String name, Class<? extends SpellPiece> clazz) {
        PIECES.register(name, () -> SpellPieceType.ofClass(clazz));
    }

    public static void init(IEventBus modBus) {
        RPSIdeas.LOGGER.info("Botania found, loading the Botania integration");
        ITEMS.register(modBus);
        PIECES.register(modBus);
        BREWS.register(modBus);
        SERIALIZERS.register(modBus);
        modBus.addListener(BotaniaCompat::addToTab);
        NeoForge.EVENT_BUS.addListener(BotaniaCompat::onRightClick);
        NeoForge.EVENT_BUS.addListener(BotaniaCompat::onTooltip);
    }

    /** Whether {@code cad} is a CAD built with the Blaster CAD Assembly. */
    public static boolean isBlasterCad(ItemStack cad) {
        return !cad.isEmpty() && cad.getItem() instanceof ICAD icad
                && icad.getComponentInSlot(cad, EnumCADComponent.ASSEMBLY).is(BLASTER_ASSEMBLY.get());
    }

    private static void addToTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == ModItems.TAB.getKey()) {
            event.accept(BLASTER_ASSEMBLY.get());
        }
    }

    /** Sneak-use a Blaster CAD with a Lens Clip to cycle its lenses, like a Mana Blaster. */
    private static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!player.isSecondaryUseActive() || !isBlasterCad(stack) || !ManaBlasterItem.hasClip(stack)) {
            return;
        }
        ManaBlasterItem.rotatePos(stack);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), BotaniaSounds.manaBlasterCycle,
                SoundSource.PLAYERS, 0.6F, (1.0F + (player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 0.2F) * 0.7F);
        player.swing(event.getHand());
        event.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(player.level().isClientSide()));
        event.setCanceled(true);
    }

    /** Shows the lens (and Lens Clip) a Blaster CAD holds. */
    private static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!isBlasterCad(stack)) {
            return;
        }
        ItemStack lens = ManaBlasterItem.getLens(stack);
        int line = Math.min(1, event.getToolTip().size());
        event.getToolTip().add(line, Component.translatable("rpsideas.misc.blaster_lens",
                lens.isEmpty() ? Component.translatable("psimisc.none") : lens.getHoverName())
                .withStyle(ChatFormatting.GREEN));
        if (ManaBlasterItem.hasClip(stack)) {
            event.getToolTip().add(line + 1, Component.translatable("rpsideas.misc.blaster_clip").withStyle(ChatFormatting.GREEN));
        }
    }

    static CraftingBookCategory category() {
        return CraftingBookCategory.EQUIPMENT;
    }

    static void playBlasterSound(Player player) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), BotaniaSounds.manaBlaster,
                SoundSource.PLAYERS, 0.6F, 1F);
    }

    static void playDrum(Player player, net.minecraft.core.BlockPos pos) {
        for (int i = 0; i < 10; i++) {
            player.level().playSound(null, pos, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.BLOCKS, 1F, 1F);
        }
    }
}
