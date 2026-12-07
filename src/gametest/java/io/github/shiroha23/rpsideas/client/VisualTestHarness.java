package io.github.shiroha23.rpsideas.client;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.block.CadCaseBlock;
import io.github.shiroha23.rpsideas.block.entity.CadCaseBlockEntity;
import io.github.shiroha23.rpsideas.block.entity.ConjuredBlockEntity;
import io.github.shiroha23.rpsideas.item.RPSTools;
import io.github.shiroha23.rpsideas.registry.ModBlocks;
import io.github.shiroha23.rpsideas.registry.ModItems;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import io.github.shiroha23.rpsideas.compat.Compat;
import net.neoforged.neoforge.common.NeoForge;
import vazkii.patchouli.api.PatchouliAPI;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.base.ModCADComponents;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Dev-only visual check ({@code gradlew runVisualTest}): opens (or creates) the world
 * {@value #WORLD}, builds a small showcase, takes screenshots of it, of the inventory and of the
 * manual pages, then quits. Screenshots go to {@code runs/visual/screenshots/rpsideas_*.png}.
 * Only active when the {@code rpsideas.visualTest} system property is set. Lives in the gametest
 * source set, so it is never shipped in the jar.
 */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class VisualTestHarness {

    private static final String WORLD = "rpsideas_visual_test";
    private static final int TIMEOUT_TICKS = 20 * 180;

    private record Step(int tick, Consumer<Minecraft> action) {}

    private final List<Step> steps = new ArrayList<>();
    private int tick = -1;
    private int globalTicks;
    private boolean worldRequested;
    private String lastScreen = "";
    private BlockPos base = BlockPos.ZERO;

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        if (!Boolean.getBoolean("rpsideas.visualTest")) {
            return;
        }
        RPSIdeas.LOGGER.info("[visual test] enabled");
        VisualTestHarness harness = new VisualTestHarness();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> harness.onTick());
    }

    private VisualTestHarness() {
        int t = 40;
        steps.add(new Step(t, mc -> server(mc, this::buildShowcase)));
        steps.add(new Step(t += 100, mc -> shot(mc, "world_cases")));
        steps.add(new Step(t += 5, mc -> server(mc, (s, p) -> lookFrom(p, 0, 1.6, -3, 0, 4))));
        steps.add(new Step(t += 60, mc -> shot(mc, "world_conjured")));
        steps.add(new Step(t += 5, mc -> server(mc, (s, p) -> p.setGameMode(GameType.SURVIVAL))));
        steps.add(new Step(t += 10, mc -> mc.setScreen(new InventoryScreen(mc.player))));
        steps.add(new Step(t += 20, mc -> shot(mc, "inventory")));
        steps.add(new Step(t += 5, mc -> {
            mc.setScreen(null);
            server(mc, (s, p) -> p.setGameMode(GameType.CREATIVE));
        }));
        // Psi-Cuffs drawn on the player, seen from the front
        steps.add(new Step(t += 5, mc -> server(mc, (s, p) -> {
            setCuffed(p, true);
            p.getInventory().selected = 0;
            p.teleportTo(p.serverLevel(), base.getX() + 4.5, base.getY(), base.getZ() - 1.5, 90, 0);
        })));
        steps.add(new Step(t += 10, mc -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.options.fov().set(40);
        }));
        steps.add(new Step(t += 20, mc -> shot(mc, "cuffs")));
        steps.add(new Step(t += 5, mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.fov().set(70);
            server(mc, (s, p) -> setCuffed(p, false));
        }));
        boolean botania = Compat.botania();
        if (botania) {
            // The Blaster CAD (with a Lens Clip) held in first person
            steps.add(new Step(t += 5, mc -> server(mc, (s, p) -> {
                p.getInventory().setItem(0, BotaniaVisual.blasterCad(p.serverLevel()));
                p.getInventory().selected = 0;
            })));
            steps.add(new Step(t += 20, mc -> shot(mc, "blaster_cad")));
        }
        // psi:basics/tutorial_3 is Psi's own spell piece spotlight, as a reference for ours
        List<String[]> pages = new ArrayList<>(List.of(new String[][] {{"psi:basics/tutorial_3", "2"},
                {"components", "0"}, {"gear", "0"}, {"storage", "0"}, {"radix_numerics", "0"},
                {"radix_numerics", "6"}, {"string_operations", "0"}, {"redstone_conjuration", "3"},
        }));
        if (botania) {
            pages.add(new String[] {"mana_psionics", "0"});
            pages.add(new String[] {"mana_psionics", "1"});
        }
        for (String[] page : pages) {
            ResourceLocation entry = page[0].contains(":") ? ResourceLocation.parse(page[0])
                    : ResourceLocation.fromNamespaceAndPath("psi", "rpsideas/" + page[0]);
            steps.add(new Step(t += 15, mc -> PatchouliAPI.get().openBookEntry(
                    ResourceLocation.fromNamespaceAndPath("psi", "encyclopaedia_psionica"), entry, Integer.parseInt(page[1]))));
            steps.add(new Step(t += 25, mc -> shot(mc, "book_" + entry.getPath().replace('/', '_') + "_" + page[1])));
        }
        steps.add(new Step(t += 10, mc -> mc.setScreen(null)));
        steps.add(new Step(t += 20, mc -> {
            RPSIdeas.LOGGER.info("[visual test] done");
            mc.stop();
        }));
    }

    private void onTick() {
        Minecraft mc = Minecraft.getInstance();
        // Safety net: never leave a dev client hanging around
        if (++globalTicks > TIMEOUT_TICKS) {
            // Fail the Gradle task (mc.stop() would exit with 0 and look like a pass)
            RPSIdeas.LOGGER.error("[visual test] timed out on screen {}", lastScreen);
            Runtime.getRuntime().halt(1);
            return;
        }
        String screen = mc.screen == null ? "none" : mc.screen.getClass().getName();
        if (!screen.equals(lastScreen)) {
            lastScreen = screen;
            RPSIdeas.LOGGER.info("[visual test] screen: {}", screen);
        }
        mc.options.pauseOnLostFocus = false;
        if (mc.getTutorial() != null && mc.options.tutorialStep != TutorialSteps.NONE) {
            mc.getTutorial().setStep(TutorialSteps.NONE);
        }
        if (mc.screen instanceof PauseScreen && mc.player != null) {
            mc.setScreen(null);
        }
        if (mc.screen instanceof AccessibilityOnboardingScreen) {
            mc.options.onboardAccessibility = false;
            mc.options.save();
            mc.setScreen(new TitleScreen());
            return;
        }
        if (mc.screen instanceof TitleScreen && !worldRequested) {
            worldRequested = true;
            openOrCreateWorld(mc);
            return;
        }
        if (mc.screen instanceof BackupConfirmScreen confirm && globalTicks % 20 == 0) {
            for (var child : confirm.children()) {
                if (child instanceof Button button && button.getMessage().getContents() instanceof TranslatableContents tc
                        && tc.getKey().equals("selectWorld.backupJoinSkipButton")) {
                    button.onPress();
                    break;
                }
            }
        }
        if (mc.player == null || mc.getSingleplayerServer() == null) {
            return;
        }
        tick++;
        for (Step step : steps) {
            if (step.tick == tick) {
                try {
                    step.action.accept(mc);
                } catch (Exception e) {
                    RPSIdeas.LOGGER.error("[visual test] step at tick {} failed", tick, e);
                }
            }
        }
    }

    private static void openOrCreateWorld(Minecraft mc) {
        if (mc.getLevelSource().levelExists(WORLD)) {
            RPSIdeas.LOGGER.info("[visual test] opening {}", WORLD);
            mc.createWorldOpenFlows().openWorld(WORLD, () -> mc.setScreen(new TitleScreen()));
        } else {
            RPSIdeas.LOGGER.info("[visual test] creating {}", WORLD);
            LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                    new GameRules(), WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(1234L, false, false),
                    WorldPresets::createNormalWorldDimensions, new TitleScreen());
        }
    }

    private interface ServerAction {
        void run(MinecraftServer server, ServerPlayer player);
    }

    private static void server(Minecraft mc, ServerAction action) {
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> action.run(server, server.getPlayerList().getPlayers().getFirst()));
    }

    /** Puts the player at base + (dx, dy, dz) looking at base + (0, 0.5, lookZ). */
    private void lookFrom(ServerPlayer p, double dx, double dy, double dz, double lookX, double lookZ) {
        Vec3 eye = new Vec3(base.getX() + 0.5 + dx, base.getY() + dy, base.getZ() + 0.5 + dz);
        Vec3 target = new Vec3(base.getX() + 0.5 + lookX, base.getY() + 0.5, base.getZ() + 0.5 + lookZ);
        Vec3 d = target.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) Math.toDegrees(-Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        p.teleportTo(p.serverLevel(), eye.x, eye.y - p.getEyeHeight(), eye.z, yaw, pitch);
    }

    private static void setCuffed(ServerPlayer player, boolean cuffed) {
        var custom = PlayerDataHandler.get(player).getCustomData();
        if (cuffed) {
            custom.putBoolean(RPSTools.TAG_CUFFED, true);
            custom.putString(RPSTools.TAG_CUFF_KEY, "visual test");
        } else {
            custom.remove(RPSTools.TAG_CUFFED);
            custom.remove(RPSTools.TAG_CUFF_KEY);
        }
        RPSTools.syncCuffs(player);
    }

    private static void shot(Minecraft mc, String name) {
        mc.getToasts().clear();
        Screenshot.grab(mc.gameDirectory, "rpsideas_" + name + ".png", mc.getMainRenderTarget(),
                msg -> RPSIdeas.LOGGER.info("[visual test] {}", msg.getString()));
    }

    private void buildShowcase(MinecraftServer server, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        player.setGameMode(GameType.CREATIVE);
        level.setDayTime(6000);
        level.setWeatherParameters(6000, 0, false, false);
        // A fixed spot (spawn x/z, y 150) so every run builds in the same place: the player's saved
        // position moves between runs (the cuffs shot moves them), which used to drift the showcase
        BlockPos spawn = level.getSharedSpawnPos();
        base = new BlockPos(spawn.getX(), 150, spawn.getZ());

        // Clear a room and lay a floor
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-8, 0, -4), base.offset(8, 6, 10))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-8, -1, -4), base.offset(8, -1, 10))) {
            level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
        }

        // Open CAD cases in a few colours, with a CAD and a magazine inside
        DyeColor[] colors = {DyeColor.RED, DyeColor.BLUE, DyeColor.LIME, DyeColor.BLACK};
        for (int i = 0; i < colors.length; i++) {
            BlockPos pos = base.offset(-3 + i * 2, 0, 2);
            level.setBlockAndUpdate(pos, ModBlocks.CAD_CASES.get(colors[i]).get().defaultBlockState()
                    .setValue(CadCaseBlock.FACING, Direction.NORTH).setValue(CadCaseBlock.OPEN, i % 2 == 0));
            if (level.getBlockEntity(pos) instanceof CadCaseBlockEntity entity) {
                entity.items().setStackInSlot(CadCaseBlockEntity.SLOT_CAD, cad(level));
                entity.items().setStackInSlot(CadCaseBlockEntity.SLOT_SOCKETABLE, new ItemStack(ModItems.MAGAZINE.get()));
            }
        }

        // Conjured blocks (drawn with particles)
        level.setBlockAndUpdate(base.offset(-2, 0, 5), ModBlocks.CONJURED_ETHEREAL.get().defaultBlockState());
        level.setBlockAndUpdate(base.offset(-2, 1, 5), ModBlocks.CONJURED_ETHEREAL.get().defaultBlockState());
        level.setBlockAndUpdate(base.offset(0, 0, 5), ModBlocks.CONJURED_PULSAR.get().defaultBlockState());
        level.setBlockAndUpdate(base.offset(2, 0, 5), ModBlocks.CONJURED_PULSAR_LIGHT.get().defaultBlockState());
        BlockPos star = base.offset(0, 2, 6);
        level.setBlockAndUpdate(star, ModBlocks.CONJURED_STAR.get().defaultBlockState());
        if (level.getBlockEntity(star) instanceof ConjuredBlockEntity entity) {
            entity.addRay(new Vec3(3, 1, 0));
            entity.addRay(new Vec3(-2, 2, 1));
            entity.addRay(new Vec3(0, -1, 3));
        }

        // Inventory: a spread of the mod's items
        var inv = player.getInventory();
        inv.clearContent();
        List<ItemStack> items = List.of(
                cad(level), new ItemStack(ModItems.GAUSS_RIFLE.get()), new ItemStack(ModItems.EBONY_PICKAXE.get()),
                new ItemStack(ModItems.IVORY_SWORD.get()), new ItemStack(ModItems.PSIMETAL_SHIELD.get()),
                new ItemStack(ModItems.INLINE_CASTER.get()), new ItemStack(ModItems.MAGAZINE.get()),
                new ItemStack(ModItems.LIQUID_COLORIZER.get()), new ItemStack(ModItems.CREATIVE_COLORIZER.get()),
                new ItemStack(ModItems.OPTIMIZED_CAD_CORE.get()), new ItemStack(ModItems.OVERVOLTED_CAD_ASSEMBLY.get()),
                new ItemStack(ModItems.TWINFLOW_BATTERY.get()), new ItemStack(ModItems.WIDE_SOCKET.get()),
                new ItemStack(ModItems.EBONY_CHESTPLATE.get()), new ItemStack(ModItems.IVORY_HELMET.get()),
                new ItemStack(ModItems.BIOTIC_SENSOR.get()), new ItemStack(ModItems.KEYPAD.get()),
                new ItemStack(ModItems.PSI_CUFFS.get()), new ItemStack(ModItems.CAD_CASES.get(DyeColor.CYAN).get()),
                new ItemStack(ModItems.EBONY_ROD.get()), new ItemStack(ModItems.GAUSS_BULLET.get(), 16));
        for (int i = 0; i < items.size(); i++) {
            inv.setItem(i, items.get(i));
        }

        lookFrom(player, 0, 2.2, -3, 0, 2);
    }

    private static ItemStack cad(ServerLevel level) {
        return ItemCAD.makeCAD(level.registryAccess(), List.of(
                new ItemStack(ModItems.OVERCLOCKED_CAD_ASSEMBLY.get()), new ItemStack(ModCADComponents.cadCoreBasic.get()),
                new ItemStack(ModCADComponents.cadSocketBasic.get()), new ItemStack(ModItems.CYCLIC_COLORIZER.get())));
    }
}
