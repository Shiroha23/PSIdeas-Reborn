package io.github.shiroha23.rpsideas.registry;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.item.FlowGear;
import io.github.shiroha23.rpsideas.item.GaussRifleItem;
import io.github.shiroha23.rpsideas.item.MagazineItem;
import vazkii.psi.common.item.armor.ItemPsimetalArmor;
import io.github.shiroha23.rpsideas.item.PsiTools;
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

    // Psimetal and Flow tools (all hold three spell bullets)
    private static final List<DeferredItem<? extends Item>> SOCKETED_TOOLS = new ArrayList<>();
    public static final DeferredItem<PsiTools.FlowPickaxe> EBONY_PICKAXE = tool("ebony_pickaxe", p -> new PsiTools.FlowPickaxe(PsiTools.Metal.EBONY, p));
    public static final DeferredItem<PsiTools.FlowShovel> EBONY_SHOVEL = tool("ebony_shovel", p -> new PsiTools.FlowShovel(PsiTools.Metal.EBONY, p));
    public static final DeferredItem<PsiTools.FlowAxe> EBONY_AXE = tool("ebony_axe", p -> new PsiTools.FlowAxe(PsiTools.Metal.EBONY, p));
    public static final DeferredItem<PsiTools.FlowSword> EBONY_SWORD = tool("ebony_sword", p -> new PsiTools.FlowSword(PsiTools.Metal.EBONY, p));
    public static final DeferredItem<PsiTools.Hoe> EBONY_HOE = tool("ebony_hoe", p -> new PsiTools.Hoe(PsiTools.Metal.EBONY, p));
    public static final DeferredItem<PsiTools.Shears> EBONY_SHEARS = tool("ebony_shears", p -> new PsiTools.Shears(PsiTools.Metal.EBONY, p));
    public static final DeferredItem<PsiTools.Rod> EBONY_ROD = tool("ebony_rod", p -> new PsiTools.Rod(PsiTools.Metal.EBONY, p));
    public static final DeferredItem<PsiTools.Shield> EBONY_SHIELD = tool("ebony_shield", p -> new PsiTools.Shield(PsiTools.Metal.EBONY, p));
    public static final DeferredItem<PsiTools.FlowPickaxe> IVORY_PICKAXE = tool("ivory_pickaxe", p -> new PsiTools.FlowPickaxe(PsiTools.Metal.IVORY, p));
    public static final DeferredItem<PsiTools.FlowShovel> IVORY_SHOVEL = tool("ivory_shovel", p -> new PsiTools.FlowShovel(PsiTools.Metal.IVORY, p));
    public static final DeferredItem<PsiTools.FlowAxe> IVORY_AXE = tool("ivory_axe", p -> new PsiTools.FlowAxe(PsiTools.Metal.IVORY, p));
    public static final DeferredItem<PsiTools.FlowSword> IVORY_SWORD = tool("ivory_sword", p -> new PsiTools.FlowSword(PsiTools.Metal.IVORY, p));
    public static final DeferredItem<PsiTools.Hoe> IVORY_HOE = tool("ivory_hoe", p -> new PsiTools.Hoe(PsiTools.Metal.IVORY, p));
    public static final DeferredItem<PsiTools.Shears> IVORY_SHEARS = tool("ivory_shears", p -> new PsiTools.Shears(PsiTools.Metal.IVORY, p));
    public static final DeferredItem<PsiTools.Rod> IVORY_ROD = tool("ivory_rod", p -> new PsiTools.Rod(PsiTools.Metal.IVORY, p));
    public static final DeferredItem<PsiTools.Hoe> PSIMETAL_HOE = tool("psimetal_hoe", p -> new PsiTools.Hoe(PsiTools.Metal.PSIMETAL, p));
    public static final DeferredItem<PsiTools.Shears> PSIMETAL_SHEARS = tool("psimetal_shears", p -> new PsiTools.Shears(PsiTools.Metal.PSIMETAL, p));
    public static final DeferredItem<PsiTools.Rod> PSIMETAL_ROD = tool("psimetal_rod", p -> new PsiTools.Rod(PsiTools.Metal.PSIMETAL, p));
    public static final DeferredItem<PsiTools.Shield> PSIMETAL_SHIELD = tool("psimetal_shield", p -> new PsiTools.Shield(PsiTools.Metal.PSIMETAL, p));

    // Exosuits (also hold three bullets), sensor and battlecaster
    private static final List<DeferredItem<? extends Item>> SOCKETED_ARMOR = new ArrayList<>();
    public static final DeferredItem<FlowGear.Helmet> EBONY_HELMET = armor("ebony_helmet", p -> new FlowGear.Helmet(PsiTools.Metal.EBONY, p));
    public static final DeferredItem<FlowGear.Chestplate> EBONY_CHESTPLATE = armor("ebony_chestplate", p -> new FlowGear.Chestplate(PsiTools.Metal.EBONY, p));
    public static final DeferredItem<FlowGear.Leggings> EBONY_LEGGINGS = armor("ebony_leggings", p -> new FlowGear.Leggings(PsiTools.Metal.EBONY, p));
    public static final DeferredItem<FlowGear.Boots> EBONY_BOOTS = armor("ebony_boots", p -> new FlowGear.Boots(PsiTools.Metal.EBONY, p));
    public static final DeferredItem<FlowGear.Helmet> IVORY_HELMET = armor("ivory_helmet", p -> new FlowGear.Helmet(PsiTools.Metal.IVORY, p));
    public static final DeferredItem<FlowGear.Chestplate> IVORY_CHESTPLATE = armor("ivory_chestplate", p -> new FlowGear.Chestplate(PsiTools.Metal.IVORY, p));
    public static final DeferredItem<FlowGear.Leggings> IVORY_LEGGINGS = armor("ivory_leggings", p -> new FlowGear.Leggings(PsiTools.Metal.IVORY, p));
    public static final DeferredItem<FlowGear.Boots> IVORY_BOOTS = armor("ivory_boots", p -> new FlowGear.Boots(PsiTools.Metal.IVORY, p));
    public static final DeferredItem<FlowGear.BioticSensor> BIOTIC_SENSOR = register("biotic_sensor", FlowGear.BioticSensor::new);
    public static final DeferredItem<Item> BATTLECASTER = register("battlecaster", Item::new);
    public static final DeferredItem<GaussRifleItem> GAUSS_RIFLE = register("gauss_rifle", GaussRifleItem::new);
    public static final DeferredItem<Item> GAUSS_BULLET = ModRegistries.ITEMS.register("gauss_bullet", () -> new Item(new Item.Properties()));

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
                        output.accept(GAUSS_BULLET.get());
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
        PsiLookups.registerItem(PsiCapabilities.SOCKETABLE, ISocketable.class, stack -> new ToolSocketable(stack, 3), SOCKETED_TOOLS);
        PsiLookups.registerItem(PsiCapabilities.SPELL_ACCEPTOR, ISpellAcceptor.class, stack -> new ToolSocketable(stack, 3), SOCKETED_TOOLS);
        PsiLookups.registerItem(PsiCapabilities.PSI_BAR_DISPLAY, IPsiBarDisplay.class, stack -> new ToolSocketable(stack, 3), SOCKETED_TOOLS);
        PsiLookups.registerItem(PsiCapabilities.SOCKETABLE, ISocketable.class, stack -> new ItemPsimetalArmor.ArmorSocketable(stack, 3), SOCKETED_ARMOR);
        PsiLookups.registerItem(PsiCapabilities.SPELL_ACCEPTOR, ISpellAcceptor.class, stack -> new ItemPsimetalArmor.ArmorSocketable(stack, 3), SOCKETED_ARMOR);
        PsiLookups.registerItem(PsiCapabilities.PSI_BAR_DISPLAY, IPsiBarDisplay.class, stack -> new ItemPsimetalArmor.ArmorSocketable(stack, 3), SOCKETED_ARMOR);
    }

    private static <T extends Item> DeferredItem<T> tool(String name, Function<Item.Properties, T> factory) {
        DeferredItem<T> item = ModRegistries.ITEMS.register(name, () -> factory.apply(new Item.Properties()));
        TAB_ORDER.add(item);
        SOCKETED_TOOLS.add(item);
        return item;
    }

    private static <T extends Item> DeferredItem<T> armor(String name, Function<Item.Properties, T> factory) {
        DeferredItem<T> item = ModRegistries.ITEMS.register(name, () -> factory.apply(new Item.Properties()));
        TAB_ORDER.add(item);
        SOCKETED_ARMOR.add(item);
        return item;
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
