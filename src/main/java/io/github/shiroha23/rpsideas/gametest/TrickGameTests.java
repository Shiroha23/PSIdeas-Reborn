package io.github.shiroha23.rpsideas.gametest;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.effect.ModEffects;
import io.github.shiroha23.rpsideas.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import vazkii.psi.api.internal.Vector3;

/**
 * In-game checks for the block and entity tricks and the effects. The template is a 5x4x5 box with a
 * stone floor; in test-relative coordinates the floor is at y = 1 and the air starts at y = 2.
 */
@GameTestHolder(RPSIdeas.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TrickGameTests {

    private static final String TEMPLATE = "floor";

    private TrickGameTests() {}

    /** A survival mock player standing in the middle of the test area. */
    private static Player caster(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 center = helper.absoluteVec(new Vec3(2.5, 2, 2.5));
        player.moveTo(center.x, center.y, center.z);
        return player;
    }

    private static Vector3 abs(GameTestHelper helper, int x, int y, int z) {
        return Vector3.fromBlockPos(helper.absolutePos(new BlockPos(x, y, z)));
    }

    private static void cast(GameTestHelper helper, Player player, String trick, Object... inputs) {
        SpellPieceGameTests.exec(helper, SpellPieceGameTests.setup(player, trick, "", inputs));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void etherealBlockExpires(GameTestHelper helper) {
        Player player = caster(helper);
        BlockPos pos = new BlockPos(1, 3, 1);
        cast(helper, player, "trick_conjure_ethereal_block", abs(helper, 1, 3, 1), 10.0);
        helper.assertBlockPresent(ModBlocks.CONJURED_ETHEREAL.get(), pos);
        helper.runAfterDelay(20, () -> {
            helper.assertBlockNotPresent(ModBlocks.CONJURED_ETHEREAL.get(), pos);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void gravityBlockFalls(GameTestHelper helper) {
        Player player = caster(helper);
        cast(helper, player, "trick_conjure_gravity", abs(helper, 3, 4, 3));
        helper.succeedWhenBlockPresent(ModBlocks.CONJURED_GRAVITY.get(), new BlockPos(3, 2, 3));
    }

    @GameTest(template = TEMPLATE)
    public static void pulsarEmitsRedstone(GameTestHelper helper) {
        Player player = caster(helper);
        cast(helper, player, "trick_pulsar", abs(helper, 1, 2, 3));
        helper.assertBlockPresent(ModBlocks.CONJURED_PULSAR.get(), new BlockPos(1, 2, 3));
        int signal = helper.getLevel().getBestNeighborSignal(helper.absolutePos(new BlockPos(2, 2, 3)));
        helper.assertTrue(signal == 15, "pulsar signal " + signal);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void starCollectsRays(GameTestHelper helper) {
        Player player = caster(helper);
        Vector3 pos = abs(helper, 2, 3, 2);
        cast(helper, player, "trick_conjure_star", new Vector3(1, 0, 0), null, pos);
        cast(helper, player, "trick_conjure_star", new Vector3(0, 1, 0), null, pos);
        var entity = helper.getLevel().getBlockEntity(pos.toBlockPos());
        helper.assertTrue(entity instanceof io.github.shiroha23.rpsideas.block.entity.ConjuredBlockEntity star
                && star.rays().size() == 2, "star should have 2 rays");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void freezeBlocks(GameTestHelper helper) {
        Player player = caster(helper);
        helper.setBlock(1, 2, 1, Blocks.WATER);
        helper.setBlock(3, 2, 1, Blocks.LAVA);
        cast(helper, player, "trick_freeze_block", abs(helper, 1, 2, 1));
        cast(helper, player, "trick_freeze_block", abs(helper, 3, 2, 1));
        cast(helper, player, "trick_freeze_block", abs(helper, 1, 1, 3));
        helper.assertBlockPresent(Blocks.ICE, 1, 2, 1);
        helper.assertBlockPresent(Blocks.OBSIDIAN, 3, 2, 1);
        helper.assertBlockPresent(Blocks.SNOW, 1, 2, 3);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void rotateFurnace(GameTestHelper helper) {
        Player player = caster(helper);
        helper.setBlock(1, 2, 1, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.NORTH));
        cast(helper, player, "trick_rotate_block", abs(helper, 1, 2, 1), new Vector3(1, 0, 0));
        helper.assertBlockProperty(new BlockPos(1, 2, 1), FurnaceBlock.FACING, Direction.EAST);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void affinityMergesIntoBurnout(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 2, 2, 2);
        zombie.addEffect(new MobEffectInstance(ModEffects.BURNOUT, 100, 0));
        zombie.addEffect(new MobEffectInstance(ModEffects.AFFINITY, 50, 0));
        helper.succeedWhen(() -> {
            helper.assertTrue(!zombie.hasEffect(ModEffects.AFFINITY), "affinity still active");
            MobEffectInstance burnout = zombie.getEffect(ModEffects.BURNOUT);
            helper.assertTrue(burnout != null && burnout.getAmplifier() == 1 && burnout.getDuration() > 100,
                    "burnout not merged: " + burnout);
        });
    }

    @GameTest(template = TEMPLATE)
    public static void sootheBlindsMob(GameTestHelper helper) {
        Player player = caster(helper);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 2, 2, 2);
        double before = zombie.getAttributeValue(Attributes.FOLLOW_RANGE);
        SpellPieceGameTests.exec(helper, SpellPieceGameTests.setup(player, "trick_soothe", "", zombie, 100.0));
        helper.assertTrue(zombie.hasEffect(ModEffects.UNSEEING), "no unseeing effect");
        double after = zombie.getAttributeValue(Attributes.FOLLOW_RANGE);
        helper.assertTrue(after < before * 0.2, "follow range " + before + " -> " + after);
        helper.succeed();
    }
}
