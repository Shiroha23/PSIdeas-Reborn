package io.github.shiroha23.rpsideas.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.compat.Compat;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Recipe condition {@code rpsideas:feature}: true when the named STARTUP feature toggle is on. */
public record FeatureCondition(String feature) implements ICondition {

    public static final MapCodec<FeatureCondition> CODEC =
            Codec.STRING.fieldOf("feature").xmap(FeatureCondition::new, FeatureCondition::feature);

    public static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, RPSIdeas.MOD_ID);
    public static final DeferredHolder<MapCodec<? extends ICondition>, MapCodec<FeatureCondition>> TYPE =
            CONDITIONS.register("feature", () -> CODEC);
    public static final DeferredHolder<MapCodec<? extends ICondition>, MapCodec<Compat.BotaniaCondition>> BOTANIA =
            CONDITIONS.register("botania", () -> Compat.BotaniaCondition.CODEC);

    @Override
    public boolean test(IContext context) {
        return RPSConfig.STARTUP.isEnabled(feature);
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
