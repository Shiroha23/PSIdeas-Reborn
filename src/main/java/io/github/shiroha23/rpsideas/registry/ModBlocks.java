package io.github.shiroha23.rpsideas.registry;

import io.github.shiroha23.rpsideas.block.CadCaseBlock;
import io.github.shiroha23.rpsideas.block.ConjuredBlock;
import io.github.shiroha23.rpsideas.block.entity.CadCaseBlockEntity;
import net.minecraft.world.item.DyeColor;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;
import io.github.shiroha23.rpsideas.block.entity.ConjuredBlockEntity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

public final class ModBlocks {

    public static final DeferredBlock<ConjuredBlock> CONJURED_ETHEREAL =
            conjured("conjured_ethereal", ConjuredBlock.Kind.ETHEREAL, 0, SoundType.GLASS);
    public static final DeferredBlock<ConjuredBlock> CONJURED_GRAVITY =
            conjured("conjured_gravity", ConjuredBlock.Kind.GRAVITY, 0, SoundType.SAND);
    public static final DeferredBlock<ConjuredBlock> CONJURED_PULSAR =
            conjured("conjured_pulsar", ConjuredBlock.Kind.PULSAR, 0, SoundType.GLASS);
    public static final DeferredBlock<ConjuredBlock> CONJURED_PULSAR_LIGHT =
            conjured("conjured_pulsar_light", ConjuredBlock.Kind.PULSAR_LIGHT, 0, SoundType.GLASS);
    public static final DeferredBlock<ConjuredBlock> CONJURED_STAR =
            conjured("conjured_star", ConjuredBlock.Kind.STAR, 15, SoundType.WOOL);

    public static final List<DeferredBlock<ConjuredBlock>> CONJURED_BLOCKS = List.of(
            CONJURED_ETHEREAL, CONJURED_GRAVITY, CONJURED_PULSAR, CONJURED_PULSAR_LIGHT, CONJURED_STAR);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ConjuredBlockEntity>> CONJURED_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITIES.register("conjured", () -> BlockEntityType.Builder.of(ConjuredBlockEntity::new,
                    CONJURED_BLOCKS.stream().map(DeferredBlock::get).toArray(ConjuredBlock[]::new)).build(null));

    /** One CAD case per dye colour. */
    public static final Map<DyeColor, DeferredBlock<CadCaseBlock>> CAD_CASES = Arrays.stream(DyeColor.values())
            .collect(Collectors.toMap(c -> c, c -> ModRegistries.BLOCKS.register("cad_case_" + c.getSerializedName(),
                    () -> new CadCaseBlock(c, BlockBehaviour.Properties.of()
                            .mapColor(c.getMapColor())
                            .strength(1.5F)
                            .sound(SoundType.METAL)
                            .noOcclusion())),
                    (a, b) -> a, () -> new EnumMap<>(DyeColor.class)));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CadCaseBlockEntity>> CAD_CASE_ENTITY =
            ModRegistries.BLOCK_ENTITIES.register("cad_case", () -> BlockEntityType.Builder.of(CadCaseBlockEntity::new,
                    CAD_CASES.values().stream().map(DeferredBlock::get).toArray(CadCaseBlock[]::new)).build(null));

    private ModBlocks() {}

    /** Called from the mod constructor so the registrations above happen. */
    public static void init() {}

    private static DeferredBlock<ConjuredBlock> conjured(String name, ConjuredBlock.Kind kind, int light, SoundType sound) {
        return ModRegistries.BLOCKS.register(name, () -> new ConjuredBlock(kind, BlockBehaviour.Properties.of()
                .mapColor(MapColor.NONE)
                .strength(0.3F)
                .sound(sound)
                .lightLevel(state -> light)
                .noOcclusion()
                .noLootTable()
                .isViewBlocking((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false)
                .pushReaction(PushReaction.DESTROY)));
    }
}
