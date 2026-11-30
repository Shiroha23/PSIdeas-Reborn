package io.github.shiroha23.rpsideas.item;

import io.github.shiroha23.rpsideas.network.ModNetwork;
import io.github.shiroha23.rpsideas.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.network.PacketDistributor;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.capability.PsiCapabilities;
import vazkii.psi.common.core.handler.PlayerData;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.platform.PsiPlayerDataSync;

import java.util.List;

/** Small tools: Inline Caster, Keypad, Psi-Cuffs and the cuff key. */
public final class RPSTools {

    /** Psi custom-data keys. */
    public static final String TAG_KEYPAD = "rpsideas:keypad";
    public static final String TAG_CUFFED = "rpsideas:cuffed";
    public static final String TAG_CUFF_KEY = "rpsideas:cuffKeyName";

    private RPSTools() {}

    static void sync(Player player, PlayerData data) {
        data.save();
        if (player instanceof ServerPlayer serverPlayer) {
            CompoundTag tag = new CompoundTag();
            data.writeToNBT(tag);
            PsiPlayerDataSync.sendFull(serverPlayer, tag);
        }
    }

    /** Tells the player and everyone who can see them whether they wear cuffs (to draw them). */
    public static void syncCuffs(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(serverPlayer,
                    new ModNetwork.CuffSync(serverPlayer.getUUID(), isCuffed(serverPlayer)));
        }
    }

    public static boolean isCuffed(Player player) {
        return PlayerDataHandler.get(player).getCustomData().getBoolean(TAG_CUFFED);
    }

    /**
     * Inline Caster: holds one spell bullet (load it in the CAD assembler) and casts it with your CAD on
     * use, like a pocket spell. Can loopcast.
     */
    public static class InlineCaster extends Item {

        public InlineCaster(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack held = player.getItemInHand(hand);
            ItemStack cad = PsiAPI.getPlayerCAD(player);
            ISocketable socketable = PsiCapabilities.socketable(held);
            if (cad.isEmpty() || socketable == null) {
                return InteractionResultHolder.pass(held);
            }
            ItemStack bullet = socketable.getSelectedBullet();
            if (bullet.isEmpty()) {
                return InteractionResultHolder.pass(held);
            }
            ItemCAD.cast(level, player, PlayerDataHandler.get(player), bullet, cad, 40, 25, 0.5F, ctx -> ctx.castFrom = hand);
            return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item.rpsideas.inline_caster.desc").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("psimisc.spell_selected", ISocketable.getSocketedItemName(stack, "psimisc.none"))
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /**
     * Keypad: use to raise the digit (0-9) read by Selector: Keypad Digit, sneak-use to lower it.
     */
    public static class Keypad extends Item {

        public Keypad(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack held = player.getItemInHand(hand);
            if (!level.isClientSide()) {
                PlayerData data = PlayerDataHandler.get(player);
                int digit = data.getCustomData().contains(TAG_KEYPAD) ? data.getCustomData().getInt(TAG_KEYPAD) : -1;
                digit = Math.floorMod(digit + (player.isSecondaryUseActive() ? -1 : 1), 10);
                data.getCustomData().putInt(TAG_KEYPAD, digit);
                sync(player, data);
                player.displayClientMessage(Component.translatable("item.rpsideas.keypad.digit", digit)
                        .withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item.rpsideas.keypad.desc").withStyle(ChatFormatting.GRAY));
        }
    }

    /**
     * Psi-Cuffs: once a named key is attached (craft them together), use on a player to stop them from
     * casting spells until someone uses the matching key on them.
     */
    public static class Cuffs extends Item {

        public Cuffs(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack held = player.getItemInHand(hand);
            if (player.isSecondaryUseActive() && held.has(ModDataComponents.CUFF_KEY_NAME.get())) {
                held.remove(ModDataComponents.CUFF_KEY_NAME.get());
                return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
            }
            return InteractionResultHolder.pass(held);
        }

        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
            String key = stack.get(ModDataComponents.CUFF_KEY_NAME.get());
            if (!(target instanceof Player targetPlayer) || key == null) {
                return InteractionResult.PASS;
            }
            if (player.level().isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            PlayerData data = PlayerDataHandler.get(targetPlayer);
            if (data.getCustomData().getBoolean(TAG_CUFFED)) {
                return InteractionResult.PASS;
            }
            data.getCustomData().putBoolean(TAG_CUFFED, true);
            data.getCustomData().putString(TAG_CUFF_KEY, key);
            sync(targetPlayer, data);
            syncCuffs(targetPlayer);
            stack.shrink(1);
            return InteractionResult.CONSUME;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            String key = stack.get(ModDataComponents.CUFF_KEY_NAME.get());
            tooltip.add(key == null
                    ? Component.translatable("item.rpsideas.psi_cuffs.no_key").withStyle(ChatFormatting.RED)
                    : Component.translatable("item.rpsideas.psi_cuffs.key", key).withStyle(ChatFormatting.GREEN));
        }
    }

    /** The key: rename it in an anvil, attach it to cuffs, then use it on (or as) the cuffed player to free them. */
    public static class CuffKey extends Item {

        public CuffKey(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack key = player.getItemInHand(hand);
            if (player.isSecondaryUseActive() && !level.isClientSide()) {
                tryUnlock(player, key);
            }
            return InteractionResultHolder.pass(key);
        }

        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
            if (target instanceof Player targetPlayer && !player.level().isClientSide()) {
                return tryUnlock(targetPlayer, stack) ? InteractionResult.CONSUME : InteractionResult.PASS;
            }
            return InteractionResult.PASS;
        }

        static String keyName(ItemStack key) {
            return key.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME) ? key.getHoverName().getString() : null;
        }

        public static boolean tryUnlock(Player cuffed, ItemStack key) {
            String name = keyName(key);
            PlayerData data = PlayerDataHandler.get(cuffed);
            if (name == null || !data.getCustomData().getBoolean(TAG_CUFFED)
                    || !name.equals(data.getCustomData().getString(TAG_CUFF_KEY))) {
                return false;
            }
            data.getCustomData().remove(TAG_CUFFED);
            data.getCustomData().remove(TAG_CUFF_KEY);
            sync(cuffed, data);
            syncCuffs(cuffed);
            return true;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item.rpsideas.psi_cuff_key.desc").withStyle(ChatFormatting.GRAY));
        }
    }
}
