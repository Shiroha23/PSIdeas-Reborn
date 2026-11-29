package io.github.shiroha23.rpsideas.registry;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

/**
 * Item data components. Stored items use {@link ItemContainerContents}, since a component value must be
 * immutable and comparable (a bare {@link ItemStack} is neither).
 */
public final class ModDataComponents {

    /** The colorizer a Liquid Colorizer mixes its colour with (one item). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> INHERITED_COLORIZER =
            items("inherited_colorizer");
    /** The two colorizers a Cyclic Colorizer slides between. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> CYCLIC_COLORIZERS =
            items("cyclic_colorizers");

    private ModDataComponents() {}

    public static void init() {}

    private static DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> items(String name) {
        return ModRegistries.DATA_COMPONENTS.registerComponentType(name, builder -> builder
                .persistent(ItemContainerContents.CODEC)
                .networkSynchronized(ItemContainerContents.STREAM_CODEC)
                .cacheEncoding());
    }

    /** The item at {@code index} in a stored-items component, or empty. */
    public static ItemStack get(ItemStack holder, DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> type,
            int index) {
        ItemContainerContents contents = holder.get(type.get());
        if (contents == null || index >= contents.getSlots()) {
            return ItemStack.EMPTY;
        }
        return contents.getStackInSlot(index).copy();
    }

    public static void set(ItemStack holder, DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> type,
            ItemStack... stacks) {
        NonNullList<ItemStack> list = NonNullList.create();
        for (ItemStack stack : stacks) {
            list.add(stack.copyWithCount(1));
        }
        holder.set(type.get(), ItemContainerContents.fromItems(List.copyOf(list)));
    }
}
