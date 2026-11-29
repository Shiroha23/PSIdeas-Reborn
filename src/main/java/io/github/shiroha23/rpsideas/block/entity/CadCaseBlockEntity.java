package io.github.shiroha23.rpsideas.block.entity;

import io.github.shiroha23.rpsideas.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.capability.PsiCapabilities;

/** The two slots of a CAD case. Exposed to hoppers and pipes from below only. */
public class CadCaseBlockEntity extends BlockEntity {

    public static final int SLOT_CAD = 0;
    public static final int SLOT_SOCKETABLE = 1;

    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isAllowed(slot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
    };

    public CadCaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.CAD_CASE_ENTITY.get(), pos, state);
    }

    public static boolean isAllowed(int slot, ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        boolean cad = stack.getItem() instanceof ICAD;
        if (slot == SLOT_CAD) {
            return cad;
        }
        return !cad && (ISocketable.isSocketable(stack) || PsiCapabilities.spellAcceptor(stack) != null);
    }

    public ItemStackHandler items() {
        return items;
    }

    public ItemStack get(int slot) {
        return items.getStackInSlot(slot);
    }

    /** Puts the held item in the slot, or takes the slot's item out. */
    public boolean click(int slot, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        ItemStack inSlot = items.getStackInSlot(slot);
        if (inSlot.isEmpty()) {
            if (held.isEmpty() || !isAllowed(slot, held)) {
                return false;
            }
            if (!player.level().isClientSide()) {
                player.setItemInHand(hand, items.insertItem(slot, held.copy(), false));
            }
            return true;
        }
        if (!player.level().isClientSide()) {
            ItemStack taken = items.extractItem(slot, 1, false);
            if (held.isEmpty()) {
                player.setItemInHand(hand, taken);
            } else {
                ItemHandlerHelper.giveItemToPlayer(player, taken);
            }
        }
        return true;
    }

    // ---- Saving, syncing and keeping contents in the item ----

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) {
            items.deserializeNBT(registries, tag.getCompound("Items"));
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        NonNullList<ItemStack> list = NonNullList.withSize(items.getSlots(), ItemStack.EMPTY);
        input.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(list);
        for (int i = 0; i < list.size(); i++) {
            items.setStackInSlot(i, list.get(i));
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        NonNullList<ItemStack> list = NonNullList.withSize(items.getSlots(), ItemStack.EMPTY);
        for (int i = 0; i < list.size(); i++) {
            list.set(i, items.getStackInSlot(i));
        }
        components.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(list));
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Items");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
