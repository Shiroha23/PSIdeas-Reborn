package io.github.shiroha23.rpsideas.registry;

import io.github.shiroha23.rpsideas.RPSIdeas;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.spell.SpellPieceType;

/**
 * All {@link DeferredRegister}s of the mod. Content classes (ModItems, ModBlocks, ModSpellPieces, ...)
 * add entries to these registers in later phases.
 */
public final class ModRegistries {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RPSIdeas.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RPSIdeas.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, RPSIdeas.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, RPSIdeas.MOD_ID);
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, RPSIdeas.MOD_ID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, RPSIdeas.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, RPSIdeas.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RPSIdeas.MOD_ID);

    /** Psi spell pieces: {@code SPELL_PIECES.register("name", () -> SpellPieceType.ofClass(Piece.class))}. */
    public static final DeferredRegister<SpellPieceType> SPELL_PIECES =
            DeferredRegister.create(PsiAPI.SPELL_PIECE_REGISTRY_TYPE_KEY, RPSIdeas.MOD_ID);

    private ModRegistries() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ENTITIES.register(modBus);
        MOB_EFFECTS.register(modBus);
        DATA_COMPONENTS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        CREATIVE_TABS.register(modBus);
        SPELL_PIECES.register(modBus);
    }
}
