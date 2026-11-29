package io.github.shiroha23.rpsideas.client;

import io.github.shiroha23.rpsideas.RPSIdeas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Client side of Trick: Clairvoyance. For a while the camera is a client-only marker that follows the
 * player at a fixed offset, looking where the player looks. The player itself keeps moving normally.
 */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID, value = Dist.CLIENT)
public final class ClairvoyanceClient {

    private static int ticksLeft;
    private static Vec3 offset = Vec3.ZERO;
    private static Marker camera;

    private ClairvoyanceClient() {}

    static void start(int ticks, Vec3 newOffset) {
        ticksLeft = ticks;
        offset = newOffset;
    }

    public static boolean isActive() {
        return ticksLeft > 0;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            ticksLeft = 0;
            camera = null;
            return;
        }
        if (ticksLeft <= 0) {
            stop(mc);
            return;
        }
        ticksLeft--;
        if (camera == null || camera.level() != mc.level) {
            camera = new Marker(EntityType.MARKER, mc.level);
            moveCamera(player, true);
            mc.setCameraEntity(camera);
        } else {
            moveCamera(player, false);
        }
        if (mc.getCameraEntity() != camera) {
            mc.setCameraEntity(camera);
        }
    }

    private static void moveCamera(LocalPlayer player, boolean snap) {
        Vec3 target = player.getEyePosition().add(offset);
        if (snap) {
            camera.setPos(target);
            camera.xo = camera.xOld = target.x;
            camera.yo = camera.yOld = target.y;
            camera.zo = camera.zOld = target.z;
        } else {
            camera.xo = camera.xOld = camera.getX();
            camera.yo = camera.yOld = camera.getY();
            camera.zo = camera.zOld = camera.getZ();
            camera.setPos(target);
        }
        camera.yRotO = camera.getYRot();
        camera.xRotO = camera.getXRot();
        camera.setYRot(player.getYRot());
        camera.setXRot(player.getXRot());
    }

    private static void stop(Minecraft mc) {
        if (camera != null) {
            if (mc.getCameraEntity() == camera && mc.player != null) {
                mc.setCameraEntity(mc.player);
            }
            camera = null;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ticksLeft = 0;
        camera = null;
    }
}
