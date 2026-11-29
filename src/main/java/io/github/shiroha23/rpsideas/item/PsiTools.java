package io.github.shiroha23.rpsideas.item;

import io.github.shiroha23.rpsideas.RPSIdeas;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import org.jetbrains.annotations.Nullable;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.capability.PsiCapabilities;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.tool.IPsimetalTool;
import vazkii.psi.common.item.tool.ItemPsimetalAxe;
import vazkii.psi.common.item.tool.ItemPsimetalPickaxe;
import vazkii.psi.common.item.tool.ItemPsimetalShovel;
import vazkii.psi.common.item.tool.ItemPsimetalSword;

import java.util.List;
import java.util.function.Consumer;

/**
 * Psimetal tools added by this mod (hoe, shears, fishing rod, shield) and the ebony / ivory "Flow"
 * versions of the tools. Every one of them holds spell bullets and casts the selected one when used,
 * repairs itself from your Psi while not held, and is repaired with its metal.
 */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID)
public final class PsiTools {

    public enum Metal {
        PSIMETAL("c:ingots/psimetal"),
        EBONY("c:ingots/ebony_psimetal"),
        IVORY("c:ingots/ivory_psimetal");

        final TagKey<Item> ingot;

        Metal(String tag) {
            this.ingot = ItemTags.create(ResourceLocation.parse(tag));
        }

        public TagKey<Item> ingot() {
            return ingot;
        }
    }

    private PsiTools() {}

    /** Casts the tool's selected bullet with the player's CAD. */
    static void cast(Player player, ItemStack tool, Consumer<SpellContext> setup) {
        if (player.level().isClientSide()) {
            return;
        }
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        ISocketable socketable = PsiCapabilities.socketable(tool);
        if (cad.isEmpty() || socketable == null || !IPsimetalTool.isEnabled(tool)) {
            return;
        }
        ItemStack bullet = socketable.getSelectedBullet();
        if (!bullet.isEmpty()) {
            ItemCAD.cast(player.level(), player, PlayerDataHandler.get(player), bullet, cad, 5, 10, 0.05F, ctx -> {
                ctx.tool = tool;
                setup.accept(ctx);
            });
        }
    }

    static void addSpellTooltip(ItemStack stack, List<Component> tooltip) {
        tooltip.add(Component.translatable("psimisc.spell_selected", ISocketable.getSocketedItemName(stack, "psimisc.none"))
                .withStyle(ChatFormatting.GRAY));
    }

    // ---- Flow versions of Psi's tools ----

    public static class FlowPickaxe extends ItemPsimetalPickaxe {
        private final Metal metal;

        public FlowPickaxe(Metal metal, Properties properties) {
            super(properties);
            this.metal = metal;
        }

        @Override
        public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return repair.is(metal.ingot);
        }
    }

    public static class FlowAxe extends ItemPsimetalAxe {
        private final Metal metal;

        public FlowAxe(Metal metal, Properties properties) {
            super(properties);
            this.metal = metal;
        }

        @Override
        public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return repair.is(metal.ingot);
        }
    }

    public static class FlowShovel extends ItemPsimetalShovel {
        private final Metal metal;

        public FlowShovel(Metal metal, Properties properties) {
            super(properties);
            this.metal = metal;
        }

        @Override
        public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return repair.is(metal.ingot);
        }
    }

    public static class FlowSword extends ItemPsimetalSword {
        private final Metal metal;

        public FlowSword(Metal metal, Properties properties) {
            super(properties);
            this.metal = metal;
        }

        @Override
        public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return repair.is(metal.ingot);
        }
    }

    // ---- New tools ----

    /** Tills like a hoe and casts with the tilled block as the broken position. */
    public static class Hoe extends HoeItem implements IPsimetalTool {
        private final Metal metal;

        public Hoe(Metal metal, Properties properties) {
            super(PsiAPI.PSIMETAL_TOOL_MATERIAL, properties
                    .attributes(HoeItem.createAttributes(PsiAPI.PSIMETAL_TOOL_MATERIAL, -3F, 0F)));
            this.metal = metal;
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            InteractionResult result = super.useOn(context);
            if (result.consumesAction() && context.getPlayer() != null) {
                BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(),
                        context.getClickedPos(), false);
                cast(context.getPlayer(), context.getItemInHand(), ctx -> ctx.positionBroken = hit);
            }
            return result;
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
            IPsimetalTool.regen(stack, entity);
        }

        @Override
        public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return repair.is(metal.ingot);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            addSpellTooltip(stack, tooltip);
        }
    }

    /** Shears that cast when they shear a mob or break a block. */
    public static class Shears extends ShearsItem implements IPsimetalTool {
        private final Metal metal;

        public Shears(Metal metal, Properties properties) {
            super(properties.durability(900).component(net.minecraft.core.component.DataComponents.TOOL, ShearsItem.createToolProperties()));
            this.metal = metal;
        }

        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
            InteractionResult result = super.interactLivingEntity(stack, player, target, hand);
            if (result.consumesAction()) {
                cast(player, stack, ctx -> ctx.attackedEntity = target);
            }
            return result;
        }

        @Override
        public boolean mineBlock(ItemStack stack, Level level, net.minecraft.world.level.block.state.BlockState state,
                net.minecraft.core.BlockPos pos, LivingEntity miner) {
            boolean result = super.mineBlock(stack, level, state, pos, miner);
            if (result && miner instanceof Player player) {
                double reach = player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE);
                BlockHitResult hit = IPsimetalTool.raytraceFromEntity(level, player, ClipContext.Fluid.NONE, reach);
                cast(player, stack, ctx -> ctx.positionBroken = hit);
            }
            return result;
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
            IPsimetalTool.regen(stack, entity);
        }

        @Override
        public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return repair.is(metal.ingot);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            addSpellTooltip(stack, tooltip);
        }
    }

    /** A fishing rod that casts on a catch (at the bobber) and when it reels in a hooked mob. */
    public static class Rod extends FishingRodItem implements IPsimetalTool {
        private final Metal metal;

        public Rod(Metal metal, Properties properties) {
            super(properties.durability(900));
            this.metal = metal;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player.fishing != null && player.fishing.getHookedIn() instanceof LivingEntity hooked) {
                cast(player, stack, ctx -> ctx.attackedEntity = hooked);
            }
            return super.use(level, player, hand);
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
            IPsimetalTool.regen(stack, entity);
        }

        @Override
        public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return repair.is(metal.ingot);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            addSpellTooltip(stack, tooltip);
        }
    }

    @SubscribeEvent
    public static void onItemFished(ItemFishedEvent event) {
        Player player = event.getEntity();
        ItemStack rod = player.getMainHandItem().getItem() instanceof Rod ? player.getMainHandItem() : player.getOffhandItem();
        if (rod.getItem() instanceof Rod) {
            Vec3 pos = event.getHookEntity().position();
            cast(player, rod, ctx -> ctx.positionBroken = new BlockHitResult(pos, Direction.UP,
                    event.getHookEntity().blockPosition(), false));
        }
    }

    /** A shield that casts when it blocks an attack, with the attacker as the attacking entity. */
    public static class Shield extends ShieldItem implements IPsimetalTool {
        private final Metal metal;

        public Shield(Metal metal, Properties properties) {
            super(properties.durability(900));
            this.metal = metal;
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
            IPsimetalTool.regen(stack, entity);
        }

        @Override
        public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return repair.is(metal.ingot);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            addSpellTooltip(stack, tooltip);
        }
    }

    @SubscribeEvent
    public static void onShieldBlock(LivingShieldBlockEvent event) {
        if (!event.getBlocked() || !(event.getEntity() instanceof Player player)) {
            return;
        }
        ItemStack shield = player.getUseItem();
        if (!(shield.getItem() instanceof Shield)) {
            return;
        }
        @Nullable Entity attacker = event.getDamageSource().getEntity();
        @Nullable Entity direct = event.getDamageSource().getDirectEntity();
        if (attacker == null && direct == null) {
            return;
        }
        LivingEntity living = direct instanceof LivingEntity l ? l : attacker instanceof LivingEntity l2 ? l2 : null;
        cast(player, shield, ctx -> ctx.attackingEntity = living);
    }
}
