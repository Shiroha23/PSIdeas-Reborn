package io.github.shiroha23.rpsideas.registry;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.item.MagazineItem;
import io.github.shiroha23.rpsideas.item.RPSColorizers;
import io.github.shiroha23.rpsideas.item.RPSTools;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.api.cad.IPsiBarDisplay;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.capability.PsiCapabilities;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.item.tool.ToolSocketable;
import vazkii.psi.common.platform.PsiLookups;
import vazkii.psi.common.item.component.ItemCADAssembly;
import vazkii.psi.common.item.component.ItemCADBattery;
import vazkii.psi.common.item.component.ItemCADCore;
import vazkii.psi.common.item.component.ItemCADSocket;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.function.Function;

/**
 * Items. CAD component stats are not set here: like Psi's own components they come from data
 * ({@code data/rpsideas/psi/cad_component}), see the datagen.
 */
public final class ModItems {

    private static final List<DeferredItem<? extends Item>> TAB_ORDER = new ArrayList<>();

    // Sockets and cores
    public static final DeferredItem<ItemCADSocket> WIDE_SOCKET = register("wide_socket", ItemCADSocket::new);
    public static final DeferredItem<ItemCADCore> VIRTUAL_THREAD_CAD_CORE = register("virtual_thread_cad_core", ItemCADCore::new);
    public static final DeferredItem<ItemCADCore> HYPERTHREADED_CAD_CORE = register("hyperthreaded_cad_core", ItemCADCore::new);
    public static final DeferredItem<ItemCADCore> OPTIMIZED_CAD_CORE = register("optimized_cad_core", ItemCADCore::new);

    // Assemblies: the CADs look like Psi's ivory and ebony CADs
    public static final DeferredItem<ItemCADAssembly> OVERCLOCKED_CAD_ASSEMBLY =
            register("overclocked_cad_assembly", p -> new ItemCADAssembly(p, "cad_ivory_psimetal"));
    public static final DeferredItem<ItemCADAssembly> UNDERCLOCKED_CAD_ASSEMBLY =
            register("underclocked_cad_assembly", p -> new ItemCADAssembly(p, "cad_ivory_psimetal"));
    public static final DeferredItem<ItemCADAssembly> OVERVOLTED_CAD_ASSEMBLY =
            register("overvolted_cad_assembly", p -> new ItemCADAssembly(p, "cad_ebony_psimetal"));
    public static final DeferredItem<ItemCADAssembly> UNDERVOLTED_CAD_ASSEMBLY =
            register("undervolted_cad_assembly", p -> new ItemCADAssembly(p, "cad_ebony_psimetal"));

    // Batteries
    public static final DeferredItem<ItemCADBattery> UNSTABLE_BATTERY = register("unstable_battery", ItemCADBattery::new);
    public static final DeferredItem<ItemCADBattery> TWINFLOW_BATTERY = register("twinflow_battery", ItemCADBattery::new);
    public static final DeferredItem<ItemCADBattery> SHIELDED_BATTERY = register("shielded_battery", ItemCADBattery::new);

    // Colorizers
    public static final DeferredItem<RPSColorizers.Liquid> LIQUID_COLORIZER = register("liquid_colorizer", RPSColorizers.Liquid::new);
    public static final DeferredItem<RPSColorizers.Cyclic> CYCLIC_COLORIZER = register("cyclic_colorizer", RPSColorizers.Cyclic::new);
    public static final DeferredItem<RPSColorizers.Creative> CREATIVE_COLORIZER =
            register("creative_colorizer", p -> new RPSColorizers.Creative(p.rarity(Rarity.EPIC)));

    // Tools
    public static final DeferredItem<MagazineItem> MAGAZINE = register("magazine", MagazineItem::new);
    public static final DeferredItem<RPSTools.InlineCaster> INLINE_CASTER = register("inline_caster", RPSTools.InlineCaster::new);
    public static final DeferredItem<RPSTools.Keypad> KEYPAD = register("keypad", RPSTools.Keypad::new);
    public static final DeferredItem<RPSTools.Cuffs> PSI_CUFFS = register("psi_cuffs", RPSTools.Cuffs::new);
    public static final DeferredItem<RPSTools.CuffKey> PSI_CUFF_KEY = register("psi_cuff_key", RPSTools.CuffKey::new);

    // CAD cases (block items keep their contents)
    public static final Map<DyeColor, DeferredItem<BlockItem>> CAD_CASES = ModBlocks.CAD_CASES.entrySet().stream()
            .collect(Collectors.toMap(Map.Entry::getKey,
                    e -> register(e.getValue().getId().getPath(), p -> new BlockItem(e.getValue().get(), p)),
                    (a, b) -> a, () -> new EnumMap<>(DyeColor.class)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = ModRegistries.CREATIVE_TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + RPSIdeas.MOD_ID))
                    .icon(() -> new ItemStack(OPTIMIZED_CAD_CORE.get()))
                    .displayItems((params, output) -> {
                        for (DeferredItem<? extends Item> item : TAB_ORDER) {
                            output.accept(item.get());
                        }
                        output.accept(exampleCyclic());
                        output.accept(MagazineItem.withSocket(MAGAZINE.get(), params.holders(),
                                new ItemStack(ModCADComponents.cadSocketHuge.get())));
                    })
                    .build());

    private ModItems() {}

    public static void init() {
        // Psi capabilities: the inline caster has one bullet socket, the magazine as many as its socket allows
        List<DeferredItem<RPSTools.InlineCaster>> caster = List.of(INLINE_CASTER);
        PsiLookups.registerItem(PsiCapabilities.SOCKETABLE, ISocketable.class, stack -> new ToolSocketable(stack, 1), caster);
        PsiLookups.registerItem(PsiCapabilities.SPELL_ACCEPTOR, ISpellAcceptor.class, stack -> new ToolSocketable(stack, 1), caster);
        PsiLookups.registerItem(PsiCapabilities.PSI_BAR_DISPLAY, IPsiBarDisplay.class, stack -> new ToolSocketable(stack, 1), caster);
        PsiLookups.registerItem(PsiCapabilities.SOCKETABLE, ISocketable.class, MagazineItem.Socketable::new, List.of(MAGAZINE));
    }

    private static <T extends Item> DeferredItem<T> register(String name, Function<Item.Properties, T> factory) {
        DeferredItem<T> item = ModRegistries.ITEMS.register(name, () -> factory.apply(new Item.Properties().stacksTo(1)));
        TAB_ORDER.add(item);
        return item;
    }

    /** A cyclic colorizer going from white to black, for the creative tab. */
    private static ItemStack exampleCyclic() {
        ItemStack stack = new ItemStack(CYCLIC_COLORIZER.get());
        ModDataComponents.set(stack, ModDataComponents.CYCLIC_COLORIZERS,
                new ItemStack(ModCADComponents.cadColorizerWhite.get()), new ItemStack(ModCADComponents.cadColorizerBlack.get()));
        return stack;
    }
}
