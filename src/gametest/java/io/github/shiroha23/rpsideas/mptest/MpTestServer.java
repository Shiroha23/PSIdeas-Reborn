package io.github.shiroha23.rpsideas.mptest;

import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.block.CadCaseBlock;
import io.github.shiroha23.rpsideas.block.entity.CadCaseBlockEntity;
import io.github.shiroha23.rpsideas.entity.GaussPulseEntity;
import io.github.shiroha23.rpsideas.item.RPSTools;
import io.github.shiroha23.rpsideas.registry.ModBlocks;
import io.github.shiroha23.rpsideas.registry.ModItems;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.capability.PsiCapabilities;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.common.core.handler.PlayerData;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.item.ItemCAD;
import vazkii.psi.common.item.base.ModCADComponents;
import vazkii.psi.common.platform.PsiPlayerDataSync;

import java.util.List;

/**
 * Server half of the multiplayer test ({@code scripts/mp-test.sh}). The client sends
 * {@code /rpsmp <action> [args]} and gets back {@code [rpsmp] <action> PASS|FAIL|<value> ...}.
 * Only registered when the {@code rpsideas.mpTest} system property is set.
 */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID)
public final class MpTestServer {

    /** The test arena, high up so terrain never gets in the way. The player stands on ORIGIN. */
    public static final BlockPos ORIGIN = new BlockPos(0, 200, 0);
    /** A CAD case three blocks south of the player, its front facing them. */
    public static final BlockPos CASE = ORIGIN.offset(0, 0, 3);

    public static final int SLOT_CAD = 0;
    public static final int SLOT_RIFLE = 1;
    public static final int SLOT_MAGAZINE = 2;
    public static final int SLOT_KEYPAD = 3;
    public static final int SLOT_KEY = 4;
    public static final int SLOT_CASTER = 5;
    public static final int SLOT_EMPTY = 8;
    public static final String KEY_NAME = "jail";
    public static final String MAGAZINE_BULLET = "from magazine";

    private static int psiBefore;

    private MpTestServer() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        if (!Boolean.getBoolean("rpsideas.mpTest")) {
            return;
        }
        event.getDispatcher().register(Commands.literal("rpsmp")
                .then(Commands.argument("args", StringArgumentType.greedyString()).executes(ctx -> {
                    run(ctx.getSource(), StringArgumentType.getString(ctx, "args").split(" "));
                    return 1;
                })));
    }

    private static void reply(CommandSourceStack source, String action, String result) {
        source.sendSystemMessage(Component.literal("[rpsmp] " + action + " " + result));
    }

    private static void check(CommandSourceStack source, String action, boolean ok, String detail) {
        reply(source, action, (ok ? "PASS " : "FAIL ") + detail);
    }

    private static void run(CommandSourceStack source, String[] args) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        PlayerData data = PlayerDataHandler.get(player);
        String action = args[0];
        try {
            switch (action) {
                case "setup" -> {
                    setup(level, player, data);
                    reply(source, action, "READY");
                }
                case "block" -> {
                    BlockPos pos = new BlockPos(Integer.parseInt(args[1]), Integer.parseInt(args[2]), Integer.parseInt(args[3]));
                    ResourceLocation expected = ResourceLocation.parse(args[4]);
                    ResourceLocation actual = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
                    check(source, action + "_" + args[5], expected.equals(actual), "at " + pos.toShortString() + ": " + actual);
                }
                case "psi" -> reply(source, action, String.valueOf(data.getAvailablePsi()));
                case "find" -> {
                    List<String> found = new java.util.ArrayList<>();
                    for (BlockPos pos : BlockPos.betweenClosed(ORIGIN.offset(-8, -1, -8), ORIGIN.offset(8, 5, 8))) {
                        if (level.getBlockState(pos).is(ModBlocks.CONJURED_ETHEREAL.get())) {
                            found.add(pos.toShortString());
                        }
                    }
                    reply(source, action, "INFO ethereal blocks at " + found + ", psi " + data.getAvailablePsi()
                            + ", regen cooldown " + data.regenCooldown + ", player at " + player.position()
                            + " yaw " + player.getYRot() + " look " + player.getLookAngle());
                }
                case "psi_before" -> psiBefore = data.getAvailablePsi();
                case "gauss" -> {
                    int used = psiBefore - data.getAvailablePsi();
                    int pulses = level.getEntitiesOfClass(GaussPulseEntity.class, new AABB(ORIGIN).inflate(64)).size();
                    check(source, action, used == 111 && pulses > 0, "Psi used " + used + " (configured 111), pulses " + pulses);
                }
                case "cad_bullet" -> {
                    ItemStack bullet = socketable(player.getInventory().getItem(SLOT_CAD)).getBulletInSocket(0);
                    check(source, action, MAGAZINE_BULLET.equals(bullet.getHoverName().getString()),
                            "CAD socket 0 holds " + bullet.getHoverName().getString());
                }
                case "case_open" -> check(source, action, level.getBlockState(CASE).getValue(CadCaseBlock.OPEN),
                        "case open " + level.getBlockState(CASE).getValue(CadCaseBlock.OPEN));
                case "case_cad" -> {
                    boolean expect = Boolean.parseBoolean(args[1]);
                    ItemStack inside = ((CadCaseBlockEntity) level.getBlockEntity(CASE)).get(CadCaseBlockEntity.SLOT_CAD);
                    check(source, action + "_" + expect, (inside.getItem() instanceof ItemCAD) == expect, "case holds " + inside);
                }
                case "cuff" -> {
                    data.getCustomData().putBoolean(RPSTools.TAG_CUFFED, true);
                    data.getCustomData().putString(RPSTools.TAG_CUFF_KEY, KEY_NAME);
                    sync(player, data);
                    RPSTools.syncCuffs(player);
                    reply(source, action, "DONE");
                }
                case "cuffed" -> {
                    boolean expect = Boolean.parseBoolean(args[1]);
                    check(source, action + "_" + expect, RPSTools.isCuffed(player) == expect, "cuffed " + RPSTools.isCuffed(player));
                }
                case "home" -> {
                    player.teleportTo(level, ORIGIN.getX() + 0.5, ORIGIN.getY(), ORIGIN.getZ() + 0.5,
                            Float.parseFloat(args[1]), 0);
                    reply(source, action, "DONE");
                }
                case "creative" -> {
                    player.setGameMode(GameType.CREATIVE);
                    reply(source, action, "DONE");
                }
                case "mspt" -> {
                    double mspt = source.getServer().getAverageTickTimeNanos() / 1_000_000.0;
                    check(source, action, mspt < 50, String.format("average tick %.2f ms", mspt));
                }
                case "stop" -> {
                    reply(source, action, "BYE");
                    source.getServer().halt(false);
                }
                default -> reply(source, action, "FAIL unknown action");
            }
        } catch (Exception e) {
            RPSIdeas.LOGGER.error("[mp test] action {} failed", action, e);
            reply(source, action, "FAIL " + e);
        }
    }

    private static void setup(ServerLevel level, ServerPlayer player, PlayerData data) {
        for (BlockPos pos : BlockPos.betweenClosed(ORIGIN.offset(-8, 0, -8), ORIGIN.offset(8, 5, 8))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        for (BlockPos pos : BlockPos.betweenClosed(ORIGIN.offset(-8, -1, -8), ORIGIN.offset(8, -1, 8))) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(CASE, ModBlocks.CAD_CASES.get(DyeColor.BLUE).get().defaultBlockState()
                .setValue(CadCaseBlock.FACING, Direction.NORTH).setValue(CadCaseBlock.OPEN, false));
        level.setDayTime(6000);

        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(level, ORIGIN.getX() + 0.5, ORIGIN.getY(), ORIGIN.getZ() + 0.5, -90, 0);

        Inventory inv = player.getInventory();
        inv.clearContent();
        ItemStack cad = ItemCAD.makeCAD(level.registryAccess(), List.of(
                new ItemStack(ModCADComponents.cadAssemblyIron.get()), new ItemStack(ModCADComponents.cadCoreBasic.get()),
                new ItemStack(ModCADComponents.cadSocketBasic.get()), new ItemStack(ModCADComponents.cadBatteryBasic.get())));
        ISocketable cadSockets = socketable(cad);
        cadSockets.setBulletInSocket(0, bullet(player, "cad bullet"));
        cadSockets.setSelectedSlot(0);
        inv.setItem(SLOT_CAD, cad);
        inv.setItem(SLOT_RIFLE, new ItemStack(ModItems.GAUSS_RIFLE.get()));

        ItemStack magazine = new ItemStack(ModItems.MAGAZINE.get());
        socketable(magazine).setBulletInSocket(0, bullet(player, MAGAZINE_BULLET));
        inv.setItem(SLOT_MAGAZINE, magazine);
        inv.setItem(SLOT_KEYPAD, new ItemStack(ModItems.KEYPAD.get()));
        ItemStack key = new ItemStack(ModItems.PSI_CUFF_KEY.get());
        key.set(DataComponents.CUSTOM_NAME, Component.literal(KEY_NAME));
        inv.setItem(SLOT_KEY, key);
        ItemStack caster = new ItemStack(ModItems.INLINE_CASTER.get());
        ISocketable casterSockets = socketable(caster);
        casterSockets.setBulletInSocket(0, bullet(player, "caster bullet"));
        casterSockets.setSelectedSlot(0);
        inv.setItem(SLOT_CASTER, caster);
        inv.selected = SLOT_CAD;

        data.availablePsi = data.getTotalPsi();
        data.regenCooldown = 0;
        data.getCustomData().remove(RPSTools.TAG_KEYPAD);
        data.getCustomData().remove(RPSTools.TAG_CUFFED);
        data.getCustomData().remove(RPSTools.TAG_CUFF_KEY);
        sync(player, data);
    }

    private static ItemStack bullet(ServerPlayer player, String name) {
        ItemStack bullet = new ItemStack(vazkii.psi.common.item.base.ModItems.spellBullet.get());
        ISpellAcceptor.acceptor(bullet).setSpell(player, MpTestSpells.etherealAhead());
        bullet.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return bullet;
    }

    private static ISocketable socketable(ItemStack stack) {
        return PsiCapabilities.socketable(stack);
    }

    private static void sync(ServerPlayer player, PlayerData data) {
        data.save();
        CompoundTag tag = new CompoundTag();
        data.writeToNBT(tag);
        PsiPlayerDataSync.sendFull(player, tag);
    }
}
