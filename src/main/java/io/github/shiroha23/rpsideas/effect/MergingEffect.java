package io.github.shiroha23.rpsideas.effect;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** An effect that folds itself into another effect when both are active (see {@link EffectEvents}). */
public class MergingEffect extends MobEffect {

    final Holder<MobEffect> mergesInto;
    final int maxMergedAmplifier;

    public MergingEffect(MobEffectCategory category, int color, Holder<MobEffect> mergesInto, int maxMergedAmplifier) {
        super(category, color);
        this.mergesInto = mergesInto;
        this.maxMergedAmplifier = maxMergedAmplifier;
    }
}
