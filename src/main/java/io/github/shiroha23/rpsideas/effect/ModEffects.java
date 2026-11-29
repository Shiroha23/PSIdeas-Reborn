package io.github.shiroha23.rpsideas.effect;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.registry.ModRegistries;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import vazkii.psi.common.item.base.ModItems;

/** Mob effects and potions. */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID)
public final class ModEffects {

    private static final DeferredRegister<MobEffect> EFFECTS = ModRegistries.MOB_EFFECTS;
    private static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, RPSIdeas.MOD_ID);

    /** Drains Psi every tick. Amplifier makes it stronger. */
    public static final DeferredHolder<MobEffect, MobEffect> PSISHOCK = EFFECTS.register("psishock",
            () -> new PsiChangeEffect(MobEffectCategory.HARMFUL, 0xFF4D12, -30, -15, null));

    /** Restores Psi every tick; merges into an active Psishock to cancel it out over time. */
    public static final DeferredHolder<MobEffect, MobEffect> PSIPULSE = EFFECTS.register("psipulse",
            () -> new PsiChangeEffect(MobEffectCategory.BENEFICIAL, 0x2D7EFF, 20, 10, ModEffects.PSISHOCK));

    /** Mobs lose most of their follow range, so they stop tracking targets. */
    public static final DeferredHolder<MobEffect, MobEffect> UNSEEING = EFFECTS.register("unseeing",
            () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0x91ACD8)
                    .addAttributeModifier(Attributes.FOLLOW_RANGE, RPSIdeas.id("effect.unseeing"), -0.9,
                            AttributeModifier.Operation.ADD_MULTIPLIED_BASE));

    /** Whites out the screen and mutes sound (client side), slows and blinds mobs. */
    public static final DeferredHolder<MobEffect, MobEffect> FLASH = EFFECTS.register("flash",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0xFFFFFF)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, RPSIdeas.id("effect.flash.speed"), -0.15,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.FOLLOW_RANGE, RPSIdeas.id("effect.flash.follow_range"), -0.9,
                            AttributeModifier.Operation.ADD_MULTIPLIED_BASE));

    /** Applied by the overvolted CAD assembly. Max amplifier 3. */
    public static final DeferredHolder<MobEffect, MobEffect> BURNOUT = EFFECTS.register("burnout",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0xE31E24));

    /** Merges into an active Burnout, raising its amplifier. */
    public static final DeferredHolder<MobEffect, MobEffect> AFFINITY = EFFECTS.register("affinity",
            () -> new MergingEffect(MobEffectCategory.BENEFICIAL, 0x1D6D9E, ModEffects.BURNOUT, 3));

    public static final DeferredHolder<Potion, Potion> PSISHOCK_POTION = POTIONS.register("psishock",
            () -> new Potion("rpsideas_psishock", new MobEffectInstance(PSISHOCK, 160)));
    public static final DeferredHolder<Potion, Potion> PSISHOCK_LONG_POTION = POTIONS.register("psishock_long",
            () -> new Potion("rpsideas_psishock", new MobEffectInstance(PSISHOCK, 240)));
    public static final DeferredHolder<Potion, Potion> PSISHOCK_STRONG_POTION = POTIONS.register("psishock_strong",
            () -> new Potion("rpsideas_psishock", new MobEffectInstance(PSISHOCK, 125, 1)));
    public static final DeferredHolder<Potion, Potion> PSIPULSE_POTION = POTIONS.register("psipulse",
            () -> new Potion("rpsideas_psipulse", new MobEffectInstance(PSIPULSE, 400)));
    public static final DeferredHolder<Potion, Potion> PSIPULSE_LONG_POTION = POTIONS.register("psipulse_long",
            () -> new Potion("rpsideas_psipulse", new MobEffectInstance(PSIPULSE, 600)));
    public static final DeferredHolder<Potion, Potion> PSIPULSE_STRONG_POTION = POTIONS.register("psipulse_strong",
            () -> new Potion("rpsideas_psipulse", new MobEffectInstance(PSIPULSE, 250, 1)));

    private ModEffects() {}

    public static void register(net.neoforged.bus.api.IEventBus modBus) {
        POTIONS.register(modBus);
    }

    @SubscribeEvent
    public static void registerBrewing(RegisterBrewingRecipesEvent event) {
        var builder = event.getBuilder();
        // Psi dust + awkward potion -> Intense Focus; fermented spider eye corrupts it into Mental Disruption
        builder.addMix(Potions.AWKWARD, ModItems.psidust.get(), PSIPULSE_POTION);
        builder.addMix(PSIPULSE_POTION, Items.REDSTONE, PSIPULSE_LONG_POTION);
        builder.addMix(PSIPULSE_POTION, Items.GLOWSTONE_DUST, PSIPULSE_STRONG_POTION);
        builder.addMix(PSIPULSE_POTION, Items.FERMENTED_SPIDER_EYE, PSISHOCK_POTION);
        builder.addMix(PSIPULSE_LONG_POTION, Items.FERMENTED_SPIDER_EYE, PSISHOCK_LONG_POTION);
        builder.addMix(PSIPULSE_STRONG_POTION, Items.FERMENTED_SPIDER_EYE, PSISHOCK_STRONG_POTION);
        builder.addMix(PSISHOCK_POTION, Items.REDSTONE, PSISHOCK_LONG_POTION);
        builder.addMix(PSISHOCK_POTION, Items.GLOWSTONE_DUST, PSISHOCK_STRONG_POTION);
    }

    /** An effect with no behaviour of its own. */
    public static class SimpleEffect extends MobEffect {
        public SimpleEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }

    /** True if both holders point at the same registered effect. */
    static boolean is(Holder<MobEffect> a, Holder<MobEffect> b) {
        return a.value() == b.value();
    }
}
