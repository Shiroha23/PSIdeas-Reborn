package io.github.shiroha23.rpsideas.registry;

import io.github.shiroha23.rpsideas.entity.HailEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModEntities {

    public static final DeferredHolder<EntityType<?>, EntityType<HailEntity>> HAIL = ModRegistries.ENTITIES.register("hail",
            () -> EntityType.Builder.<HailEntity>of(HailEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build("rpsideas:hail"));

    private ModEntities() {}

    /** Called from the mod constructor so the registrations above happen. */
    public static void init() {}
}
