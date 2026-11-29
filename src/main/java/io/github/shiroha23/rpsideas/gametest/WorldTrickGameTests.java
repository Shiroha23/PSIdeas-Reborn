package io.github.shiroha23.rpsideas.gametest;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.entity.HailEntity;
import io.github.shiroha23.rpsideas.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.base.ModCADComponents;

import java.util.List;

/** In-game checks for the tricks that spawn entities or pass data between players. */
@GameTestHolder(RPSIdeas.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorldTrickGameTests {

    private static final String TEMPLATE = "floor";

    private WorldTrickGameTests() {}

    private static Player caster(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 center = helper.absoluteVec(new Vec3(2.5, 2, 2.5));
        player.moveTo(center.x, center.y, center.z);
        return player;
    }

    /**
     * A mock player that is also added to the level so entity searches find it. (A mock server player
     * would trigger Psi's login sync, which the fake test connection cannot carry.)
     */
    private static Player placed(GameTestHelper helper) {
        Player player = caster(helper);
        helper.getLevel().addFreshEntity(player);
        return player;
    }

    private static Vector3 abs(GameTestHelper helper, double x, double y, double z) {
        return Vector3.fromVec3d(helper.absoluteVec(new Vec3(x, y, z)));
    }

    private static AABB box(GameTestHelper helper) {
        return new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(8);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void heavyHailFallsAndBursts(GameTestHelper helper) {
        Player player = caster(helper);
        SpellPieceGameTests.exec(helper, SpellPieceGameTests.setup(player, "trick_summon_hail", "",
                abs(helper, 1.5, 3.5, 1.5), 10.0));
        List<HailEntity> hail = helper.getLevel().getEntitiesOfClass(HailEntity.class, box(helper));
        helper.assertTrue(hail.size() == 1, "expected one hailstone, found " + hail.size());
        HailEntity stone = hail.get(0);
        helper.assertTrue(stone.getMass() == 2F, "mass " + stone.getMass());
        // Mass 2 is past the gravity threshold: it falls onto the floor and bursts
        helper.succeedWhen(() -> helper.assertTrue(stone.isRemoved(), "hailstone still alive at y=" + stone.getY()));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void lightHailFloats(GameTestHelper helper) {
        Player player = caster(helper);
        SpellPieceGameTests.exec(helper, SpellPieceGameTests.setup(player, "trick_summon_hail", "",
                abs(helper, 1.5, 3.5, 1.5), 1.0));
        HailEntity stone = helper.getLevel().getEntitiesOfClass(HailEntity.class, box(helper)).get(0);
        double startY = stone.getY();
        // Floats at first; while still it slowly grows bonus mass and only starts falling after ~11 ticks
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(!stone.isRemoved() && Math.abs(stone.getY() - startY) < 0.01,
                    "light hailstone moved from " + startY + " to " + stone.getY());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void conjuredTextExpires(GameTestHelper helper) {
        Player player = caster(helper);
        SpellPieceGameTests.exec(helper, SpellPieceGameTests.setup(player, "trick_conjure_text", "",
                abs(helper, 2.5, 3, 2.5), "hello", 10.0));
        List<Display.TextDisplay> texts = helper.getLevel().getEntitiesOfClass(Display.TextDisplay.class, box(helper));
        helper.assertTrue(texts.size() == 1, "expected one text display, found " + texts.size());
        String saved = texts.get(0).saveWithoutId(new net.minecraft.nbt.CompoundTag()).getString("text");
        helper.assertTrue(saved.contains("hello"), "text " + saved);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(texts.get(0).isRemoved(), "text display should be gone");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void fireworkLaunches(GameTestHelper helper) {
        Player player = caster(helper);
        SpellPieceGameTests.exec(helper, SpellPieceGameTests.setup(player, "trick_firework", "",
                abs(helper, 2.5, 2, 2.5), 20.0));
        int rockets = helper.getLevel().getEntities(EntityType.FIREWORK_ROCKET, box(helper), e -> true).size();
        helper.assertTrue(rockets == 1, "expected one rocket, found " + rockets);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void broadcastReachesOtherPlayer(GameTestHelper helper) {
        Player sender = caster(helper);
        Player receiver = placed(helper);
        Player bystander = placed(helper);
        // Only players holding a CAD receive broadcasts
        receiver.getInventory().setItem(0, ItemCAD.makeCAD(helper.getLevel().registryAccess(),
                new ItemStack(ModCADComponents.cadAssemblyIron.get()), new ItemStack(ModCADComponents.cadCoreBasic.get()),
                new ItemStack(ModCADComponents.cadSocketBasic.get())));
        helper.assertTrue(!PsiAPI.getPlayerCAD(receiver).isEmpty(), "receiver should hold a CAD");
        SpellPieceGameTests.exec(helper, SpellPieceGameTests.setup(sender, "trick_num_broadcast", "",
                3.0, 8.0, Vector3.fromEntity(sender), 42.0));
        Object value = SpellPieceGameTests.exec(helper, SpellPieceGameTests.setup(receiver, "selector_transmission", "", 3.0));
        SpellPieceGameTests.expect(helper, "received signal", 42.0, value);
        helper.assertTrue(!PlayerDataHandler.get(bystander).getCustomData().contains("rpsideas:3"),
                "player without a CAD should not receive");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void transmissionReadsChannel(GameTestHelper helper) {
        Player player = caster(helper);
        PlayerDataHandler.get(player).getCustomData().putDouble("rpsideas:7", 12.5);
        Object value = SpellPieceGameTests.exec(helper, SpellPieceGameTests.setup(player, "selector_transmission", "", 7.0));
        SpellPieceGameTests.expect(helper, "transmission", 12.5, value);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void hailEntityRegistered(GameTestHelper helper) {
        helper.assertTrue(ModEntities.HAIL.get().create(helper.getLevel()) != null, "hail entity type");
        helper.succeed();
    }
}
