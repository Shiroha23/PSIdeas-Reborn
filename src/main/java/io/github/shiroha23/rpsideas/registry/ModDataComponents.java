package io.github.shiroha23.rpsideas.registry;

import com.mojang.serialization.Codec;
import io.github.shiroha23.rpsideas.item.MagazineItem;
import net.minecraft.core.NonNullList;
import net.minecraft.network.codec.ByteBufCodecs;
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

    /** The socket a Spell Magazine was built with. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MagazineItem.Socket>> MAGAZINE_SOCKET =
            ModRegistries.DATA_COMPONENTS.registerComponentType("magazine_socket", builder -> builder
                    .persistent(MagazineItem.Socket.CODEC).networkSynchronized(MagazineItem.Socket.STREAM_CODEC));
    /** The bullets in a Spell Magazine. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> MAGAZINE_BULLETS =
            items("magazine_bullets");
    /** Selected bullet of a Spell Magazine or Inline Caster. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> MAGAZINE_SELECTED =
            ModRegistries.DATA_COMPONENTS.registerComponentType("magazine_selected", builder -> builder
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Name of the key that opens a pair of Psi-Cuffs. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> CUFF_KEY_NAME =
            ModRegistries.DATA_COMPONENTS.registerComponentType("cuff_key_name", builder -> builder
                    .persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /** Set on tools that have an Integrated Battlecaster built in. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> BATTLECASTER =
            ModRegistries.DATA_COMPONENTS.registerComponentType("battlecaster", builder -> builder
                    .persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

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
