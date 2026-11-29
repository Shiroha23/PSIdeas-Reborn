package io.github.shiroha23.rpsideas.effect;

import io.github.shiroha23.rpsideas.RPSIdeas;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Merges effects after the entity has ticked its effects (changing the effect map while it is being
 * iterated would throw). Psipulse folds into Psishock, Affinity folds into Burnout: the durations add up
 * and the amplifier rises by the merged effect's level.
 */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID)
public final class EffectEvents {

    private EffectEvents() {}

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living) || living.level().isClientSide()) {
            return;
        }
        merge(living, ModEffects.PSIPULSE, ((PsiChangeEffect) ModEffects.PSIPULSE.get()).mergesInto, 127);
        MergingEffect affinity = (MergingEffect) ModEffects.AFFINITY.get();
        merge(living, ModEffects.AFFINITY, affinity.mergesInto, affinity.maxMergedAmplifier);
    }

    private static void merge(LivingEntity living, Holder<MobEffect> from, Holder<MobEffect> into, int maxAmplifier) {
        MobEffectInstance source = living.getEffect(from);
        MobEffectInstance target = living.getEffect(into);
        if (source == null || target == null) {
            return;
        }
        int amplifier = Math.min(target.getAmplifier() + source.getAmplifier() + 1, maxAmplifier);
        int duration = target.getDuration() + source.getDuration();
        living.removeEffect(from);
        living.removeEffect(into);
        living.addEffect(new MobEffectInstance(into, duration, amplifier, target.isAmbient(), target.isVisible(),
                target.showIcon()));
    }
}
