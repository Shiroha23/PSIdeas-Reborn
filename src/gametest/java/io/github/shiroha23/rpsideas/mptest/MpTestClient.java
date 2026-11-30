package io.github.shiroha23.rpsideas.mptest;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.block.CadCaseBlock;
import io.github.shiroha23.rpsideas.client.CuffLayer;
import io.github.shiroha23.rpsideas.config.RPSConfig;
import io.github.shiroha23.rpsideas.item.RPSTools;
import io.github.shiroha23.rpsideas.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import vazkii.psi.api.capability.PsiCapabilities;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.item.ItemCAD;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static io.github.shiroha23.rpsideas.mptest.MpTestServer.CASE;
import static io.github.shiroha23.rpsideas.mptest.MpTestServer.ORIGIN;

/**
 * Client half of the multiplayer test ({@code scripts/mp-test.sh}): joins the dedicated server
 * started by the script, plays through the mod's features with real inputs (use, sneak-use, using
 * blocks, all sent as normal packets), checks what the client sees and asks the server to check its
 * side. Results go to the log and {@code rpsideas_mp_results.txt}; then the client and server quit.
 */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID, value = Dist.CLIENT)
public final class MpTestClient {

    private static final boolean ENABLED = Boolean.getBoolean("rpsideas.mpTest");
    private static final int PORT = Integer.getInteger("rpsideas.mpPort", 25570);
    private static final int TIMEOUT_TICKS = 20 * 300;
    private static final int SOAK_TICKS = 20 * 60;

    private record Step(int delay, Runnable action) {}

    private static final List<Step> STEPS = new ArrayList<>();
    private static final Map<String, String> REPLIES = new ConcurrentHashMap<>();
    private static final List<String> RESULTS = new ArrayList<>();

    private static int ticks;
    private static int stepIndex;
    private static int wait = 40;
    private static int connectAttempts;
    private static int disconnectedTicks;
    private static boolean finished;

    private MpTestClient() {}

    static {
        if (ENABLED) {
            buildSteps();
        }
    }

    // --- Scenario ---

    private static void buildSteps() {
        step(0, () -> command("setup"));
        step(30, () -> expectReply("setup", "READY"));

        // Server config: the script sets shot_cost = 111 on the server; clients must get it
        step(0, () -> result("config_synced", RPSConfig.SERVER_SPEC.isLoaded() && RPSConfig.SERVER.gaussShotCost.get() == 111,
                "client gauss shot_cost " + (RPSConfig.SERVER_SPEC.isLoaded() ? RPSConfig.SERVER.gaussShotCost.get() : "not loaded")));

        // Cast with the CAD: an ethereal block appears one block east (Psi's entity position is
        // a little above the feet, so it lands one block up)
        BlockPos east = ORIGIN.east().above();
        step(0, () -> select(MpTestServer.SLOT_CAD));
        step(5, MpTestClient::use);
        step(20, () -> {
            expectBlock("cad_cast", east, ModBlocks.CONJURED_ETHEREAL.get());
            int psi = PlayerDataHandler.get(mc().player).getAvailablePsi();
            int total = PlayerDataHandler.get(mc().player).getTotalPsi();
            result("cad_cast_psi_used", psi < total, "client Psi " + psi + "/" + total);
        });

        // Psi regenerates on both sides and ends up the same
        step(200, () -> command("psi"));
        step(10, () -> {
            String server = REPLIES.getOrDefault("psi", "?");
            int client = PlayerDataHandler.get(mc().player).getAvailablePsi();
            result("psi_synced", server.equals(String.valueOf(client)), "server " + server + ", client " + client);
        });

        // Gauss Rifle: one shot costs exactly the configured 111 Psi and fires a pulse
        step(60, () -> {
            select(MpTestServer.SLOT_RIFLE);
            command("psi_before");
        });
        step(5, () -> {
            use();
            command("gauss");
        });
        step(15, () -> expectPass("gauss"));

        // Spell Magazine: sneak-use swaps its bullets with the CAD's
        step(0, () -> select(MpTestServer.SLOT_MAGAZINE));
        step(0, () -> sneak(true));
        step(5, MpTestClient::use);
        step(10, () -> {
            sneak(false);
            ItemStack bullet = PsiCapabilities.socketable(inv(MpTestServer.SLOT_CAD)).getBulletInSocket(0);
            result("magazine_swap_client", MpTestServer.MAGAZINE_BULLET.equals(bullet.getHoverName().getString()),
                    "client CAD socket 0 " + bullet.getHoverName().getString());
            command("cad_bullet");
        });
        step(10, () -> expectPass("cad_bullet"));

        // Keypad: two uses raise the digit from none to 1, synced to the client
        step(0, () -> select(MpTestServer.SLOT_KEYPAD));
        step(5, MpTestClient::use);
        step(5, MpTestClient::use);
        step(10, () -> {
            var custom = PlayerDataHandler.get(mc().player).getCustomData();
            int digit = custom.contains(RPSTools.TAG_KEYPAD) ? custom.getInt(RPSTools.TAG_KEYPAD) : -1;
            result("keypad_digit", digit == 1, "client digit " + digit);
        });

        // CAD case: sneak-use with an empty hand opens it
        step(0, () -> select(MpTestServer.SLOT_EMPTY));
        step(0, () -> sneak(true));
        step(5, () -> useOn(CASE, 0.5));
        step(10, () -> {
            sneak(false);
            boolean open = mc().level.getBlockState(CASE).getValue(CadCaseBlock.OPEN);
            result("case_open_client", open, "client sees open " + open);
            command("case_open");
        });
        step(10, () -> expectPass("case_open"));
        // Use with the CAD on its left half stores the CAD; with an empty hand takes it back
        step(0, () -> select(MpTestServer.SLOT_CAD));
        step(5, () -> useOn(CASE, 0.25));
        step(10, () -> {
            result("case_store_client", inv(MpTestServer.SLOT_CAD).isEmpty(), "hand holds " + inv(MpTestServer.SLOT_CAD));
            command("case_cad true");
        });
        step(10, () -> expectPass("case_cad_true"));
        step(0, () -> useOn(CASE, 0.25));
        step(10, () -> {
            result("case_take_client", inv(MpTestServer.SLOT_CAD).getItem() instanceof ItemCAD,
                    "hand holds " + inv(MpTestServer.SLOT_CAD));
            command("case_cad false");
        });
        step(10, () -> expectPass("case_cad_false"));

        // Psi-Cuffs: a cuffed player's spells fail, the named key frees them
        BlockPos north = ORIGIN.north().above();
        // (the Gauss Rifle's recoil pushed the player back: return to the start, facing north)
        step(0, () -> {
            command("home 180");
            command("cuff");
        });
        step(10, () -> {
            result("cuffed_client", RPSTools.isCuffed(mc().player), "client sees cuffed");
            result("cuffs_drawn", CuffLayer.isCuffed(mc().player.getUUID()), "render layer told about the cuffs");
        });
        step(0, () -> select(MpTestServer.SLOT_CASTER));
        step(60, MpTestClient::use);
        step(20, () -> {
            boolean empty = mc().level.getBlockState(north).isAir();
            result("cuffed_cannot_cast", empty, "block north " + name(mc().level.getBlockState(north).getBlock()));
        });
        step(0, () -> select(MpTestServer.SLOT_KEY));
        step(0, () -> sneak(true));
        step(5, MpTestClient::use);
        step(10, () -> {
            sneak(false);
            result("uncuffed_client", !RPSTools.isCuffed(mc().player), "client sees cuffed " + RPSTools.isCuffed(mc().player));
            result("cuffs_not_drawn", !CuffLayer.isCuffed(mc().player.getUUID()), "render layer told the cuffs are off");
            command("cuffed false");
        });
        step(10, () -> expectPass("cuffed_false"));
        // Inline Caster casts with the CAD once free
        step(0, () -> select(MpTestServer.SLOT_CASTER));
        step(60, MpTestClient::use);
        step(20, () -> expectBlock("inline_caster_cast", north, ModBlocks.CONJURED_ETHEREAL.get()));

        // Soak: a minute of casting and shooting in creative, then the server's tick time
        step(0, () -> command("creative"));
        for (int t = 0; t < SOAK_TICKS; t += 10) {
            int i = t / 10;
            step(10, () -> {
                look(-90 + i * 13, 0);
                select(i % 2 == 0 ? MpTestServer.SLOT_CAD : MpTestServer.SLOT_RIFLE);
                use();
            });
        }
        step(20, () -> {
            result("soak_client_alive", mc().player != null && mc().getConnection() != null, "still connected");
            command("mspt");
        });
        step(10, () -> expectPass("mspt"));

        step(0, MpTestClient::finish);
    }

    // --- Engine ---

    private static void step(int delay, Runnable action) {
        STEPS.add(new Step(delay, action));
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!ENABLED || finished) {
            return;
        }
        Minecraft mc = mc();
        mc.options.pauseOnLostFocus = false;
        if (++ticks > TIMEOUT_TICKS) {
            result("timeout", false, "ran out of time at step " + stepIndex + "/" + STEPS.size());
            finish();
            return;
        }
        if (mc.screen instanceof AccessibilityOnboardingScreen) {
            mc.options.onboardAccessibility = false;
            mc.options.save();
            mc.setScreen(new TitleScreen());
            return;
        }
        if (mc.screen instanceof DisconnectedScreen) {
            // Server not up yet, or it kicked us: retry a few times
            if (++disconnectedTicks > 100) {
                disconnectedTicks = 0;
                mc.setScreen(new TitleScreen());
            }
            return;
        }
        if (mc.screen instanceof TitleScreen title && mc.player == null) {
            if (connectAttempts++ >= 10) {
                result("connect", false, "could not join localhost:" + PORT);
                finish();
                return;
            }
            RPSIdeas.LOGGER.info("[mp test] connecting to localhost:{} (attempt {})", PORT, connectAttempts);
            String address = "localhost:" + PORT;
            ConnectScreen.startConnecting(title, mc, ServerAddress.parseString(address),
                    new ServerData("rpsideas mp test", address, ServerData.Type.OTHER), false, null);
            return;
        }
        if (mc.player == null || mc.level == null || mc.getConnection() == null) {
            return;
        }
        if (mc.screen != null) {
            mc.setScreen(null);
        }
        if (--wait > 0) {
            return;
        }
        while (stepIndex < STEPS.size()) {
            Step step = STEPS.get(stepIndex++);
            try {
                step.action.run();
            } catch (Exception e) {
                RPSIdeas.LOGGER.error("[mp test] step {} failed", stepIndex, e);
                result("step_" + stepIndex, false, e.toString());
            }
            if (finished) {
                return;
            }
            if (stepIndex < STEPS.size() && STEPS.get(stepIndex).delay > 0) {
                wait = STEPS.get(stepIndex).delay;
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onChat(ClientChatReceivedEvent event) {
        if (!ENABLED) {
            return;
        }
        String text = event.getMessage().getString();
        if (text.startsWith("[rpsmp] ")) {
            String[] parts = text.substring(8).split(" ", 2);
            REPLIES.put(parts[0], parts.length > 1 ? parts[1] : "");
            RPSIdeas.LOGGER.info("[mp test] server: {}", text);
        }
    }

    // --- Actions and checks ---

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static ItemStack inv(int slot) {
        return mc().player.getInventory().getItem(slot);
    }

    private static void command(String args) {
        mc().player.connection.sendCommand("rpsmp " + args);
    }

    private static void select(int slot) {
        mc().player.getInventory().selected = slot;
    }

    private static void sneak(boolean down) {
        mc().options.keyShift.setDown(down);
    }

    private static void look(float yaw, float pitch) {
        mc().player.setYRot(yaw);
        mc().player.setXRot(pitch);
    }

    private static void use() {
        mc().gameMode.useItem(mc().player, InteractionHand.MAIN_HAND);
    }

    /** Uses the held item on the top of {@code pos}, at {@code x} (0-1) across the block. */
    private static void useOn(BlockPos pos, double x) {
        Vec3 hit = new Vec3(pos.getX() + x, pos.getY() + 0.4, pos.getZ() + 0.5);
        mc().gameMode.useItemOn(mc().player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, Direction.UP, pos, false));
    }

    private static String name(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    private static void expectBlock(String name, BlockPos pos, Block block) {
        Block client = mc().level.getBlockState(pos).getBlock();
        result(name + "_client", client == block, "client sees " + name(client) + " at " + pos.toShortString());
        command("block " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + name(block) + " " + name);
        // The server answers as block_<name>: check it right after the current step
        STEPS.add(stepIndex, new Step(10, () -> expectPass("block_" + name)));
    }

    private static void expectReply(String key, String expected) {
        String reply = REPLIES.get(key);
        result(key, expected.equals(reply), "server replied " + reply);
    }

    private static void expectPass(String key) {
        String reply = REPLIES.get(key);
        result(key + "_server", reply != null && reply.startsWith("PASS"), "server: " + reply);
    }

    private static void result(String name, boolean ok, String detail) {
        String line = (ok ? "PASS " : "FAIL ") + name + " - " + detail;
        RESULTS.add(line);
        RPSIdeas.LOGGER.info("[mp test] {}", line);
    }

    private static void finish() {
        finished = true;
        long failed = RESULTS.stream().filter(line -> line.startsWith("FAIL")).count();
        String summary = "RESULT " + (RESULTS.size() - failed) + "/" + RESULTS.size() + " passed";
        RPSIdeas.LOGGER.info("[mp test] {}", summary);
        List<String> lines = new ArrayList<>(RESULTS);
        lines.add(summary);
        try {
            Files.write(Path.of("rpsideas_mp_results.txt"), lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            RPSIdeas.LOGGER.error("[mp test] could not write results", e);
        }
        if (mc().getConnection() != null) {
            command("stop");
        }
        mc().stop();
    }
}
