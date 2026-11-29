package io.github.shiroha23.rpsideas.item;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.registry.ModDataComponents;
import io.github.shiroha23.rpsideas.registry.ModRecipes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.event.PsiEvents;
import vazkii.psi.api.exosuit.PsiArmorEvent;
import vazkii.psi.api.spell.PreSpellCastEvent;
import vazkii.psi.common.item.ItemExosuitSensor;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitBoots;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitChestplate;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitHelmet;
import vazkii.psi.common.item.armor.ItemPsimetalExosuitLeggings;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Ebony and ivory exosuits, the Biotic Sensor and the Integrated Battlecaster. */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID)
public final class FlowGear {

    private FlowGear() {}

    static ResourceLocation exosuitTexture(PsiTools.Metal metal) {
        return RPSIdeas.id("textures/model/" + (metal == PsiTools.Metal.EBONY ? "ebony" : "ivory") + "_exosuit.png");
    }

    // ---- Exosuit: Psi's exosuit with ebony / ivory looks and repair metal ----

    public static class Helmet extends ItemPsimetalExosuitHelmet {
        private final PsiTools.Metal metal;

        public Helmet(PsiTools.Metal metal, Properties properties) {
            super(ArmorItem.Type.HELMET, properties.durability(ArmorItem.Type.HELMET.getDurability(18)));
            this.metal = metal;
        }

        @Override
        public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean inner) {
            return exosuitTexture(metal);
        }

        @Override
        public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return repair.is(metal.ingot);
        }
    }

    public static class Chestplate extends ItemPsimetalExosuitChestplate {
        private final PsiTools.Metal metal;

        public Chestplate(PsiTools.Metal metal, Properties properties) {
            super(ArmorItem.Type.CHESTPLATE, properties.durability(ArmorItem.Type.CHESTPLATE.getDurability(18)));
            this.metal = metal;
        }

        @Override
        public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean inner) {
            return exosuitTexture(metal);
        }

        @Override
        public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return repair.is(metal.ingot);
        }
    }

    public static class Leggings extends ItemPsimetalExosuitLeggings {
        private final PsiTools.Metal metal;

        public Leggings(PsiTools.Metal metal, Properties properties) {
            super(ArmorItem.Type.LEGGINGS, properties.durability(ArmorItem.Type.LEGGINGS.getDurability(18)));
            this.metal = metal;
        }

        @Override
        public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean inner) {
            return exosuitTexture(metal);
        }

        @Override
        public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return repair.is(metal.ingot);
        }
    }

    public static class Boots extends ItemPsimetalExosuitBoots {
        private final PsiTools.Metal metal;

        public Boots(PsiTools.Metal metal, Properties properties) {
            super(ArmorItem.Type.BOOTS, properties.durability(ArmorItem.Type.BOOTS.getDurability(18)));
            this.metal = metal;
        }

        @Override
        public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean inner) {
            return exosuitTexture(metal);
        }

        @Override
        public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
            return repair.is(metal.ingot);
        }
    }

    // ---- Biotic Sensor ----

    /** Exosuit helmet sensor: fires once for every living entity that comes within 10 blocks. */
    public static class BioticSensor extends ItemExosuitSensor {
        public static final String EVENT = RPSIdeas.MOD_ID + ".event.nearby_entities";
        private static final double RANGE = 10;

        public BioticSensor(Properties properties) {
            super(properties);
        }

        @Override
        public String getEventType(ItemStack stack) {
            return EVENT;
        }

        @Override
        public int getColor(ItemStack stack) {
            float t = (Mth.sin((System.currentTimeMillis() / 50L) * 0.1F) + 1) / 2;
            int v = (int) (96 * t);
            return (v << 16) | (v << 8) | v;
        }
    }

    /** Entities each player has already been told about, so each one triggers only once while in range. */
    private static final Map<Player, List<LivingEntity>> SEEN = new WeakHashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        List<LivingEntity> seen = SEEN.computeIfAbsent(player, p -> new ArrayList<>());
        List<LivingEntity> nearby = player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(player.blockPosition()).inflate(BioticSensor.RANGE),
                e -> e != player && e.distanceToSqr(player) <= BioticSensor.RANGE * BioticSensor.RANGE);
        for (LivingEntity entity : nearby) {
            if (!seen.contains(entity)) {
                PsiArmorEvent.post(new PsiArmorEvent(player, BioticSensor.EVENT, 0, entity));
            }
        }
        seen.clear();
        seen.addAll(nearby);
    }

    // ---- Integrated Battlecaster ----

    /**
     * Built into a socketable tool (crafted together), the tool casts its spell when you hit a mob with
     * it, and no longer casts on its usual action.
     */
    public static boolean canHaveBattlecaster(ItemStack stack) {
        return !stack.isEmpty() && ISocketable.isSocketable(stack) && stack.isDamageableItem()
                && !(stack.getItem() instanceof SwordItem) && !(stack.getItem() instanceof ArmorItem);
    }

    public static boolean hasBattlecaster(@Nullable ItemStack stack) {
        return stack != null && canHaveBattlecaster(stack) && stack.getOrDefault(ModDataComponents.BATTLECASTER.get(), false);
    }

    public static void registerPsiListeners() {
        PsiEvents.register(PreSpellCastEvent.class, event -> {
            if (event.getContext().attackedEntity == null && hasBattlecaster(event.getContext().tool)) {
                event.setCancellationMessage(null);
                event.setCanceled(true);
            }
        });
    }

    @SubscribeEvent
    public static void onAttack(LivingIncomingDamageEvent event) {
        var source = event.getSource();
        if (event.getAmount() <= 0 || !source.is(DamageTypes.PLAYER_ATTACK)
                || !(source.getEntity() instanceof Player player) || source.getEntity() != source.getDirectEntity()) {
            return;
        }
        ItemStack mainHand = player.getMainHandItem();
        if (hasBattlecaster(mainHand)) {
            LivingEntity target = event.getEntity();
            PsiTools.cast(player, mainHand, ctx -> ctx.attackedEntity = target);
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (hasBattlecaster(event.getItemStack())) {
            event.getToolTip().add(Component.translatable("item.rpsideas.battlecaster.attached").withStyle(ChatFormatting.AQUA));
        }
    }

    /** A socketable tool + Integrated Battlecaster: the tool gains a battlecaster. */
    public static class AttachBattlecaster extends CustomRecipe {

        public AttachBattlecaster(CraftingBookCategory category) {
            super(category);
        }

        private static ItemStack tool(CraftingInput input) {
            ItemStack tool = ItemStack.EMPTY;
            boolean caster = false;
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.isEmpty()) {
                    continue;
                }
                if (stack.is(io.github.shiroha23.rpsideas.registry.ModItems.BATTLECASTER.get()) && !caster) {
                    caster = true;
                } else if (canHaveBattlecaster(stack) && !hasBattlecaster(stack) && tool.isEmpty()) {
                    tool = stack;
                } else {
                    return ItemStack.EMPTY;
                }
            }
            return caster ? tool : ItemStack.EMPTY;
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            return !tool(input).isEmpty();
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack result = tool(input).copyWithCount(1);
            result.set(ModDataComponents.BATTLECASTER.get(), true);
            return result;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 2;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return ModRecipes.ATTACH_BATTLECASTER.get();
        }
    }
}
