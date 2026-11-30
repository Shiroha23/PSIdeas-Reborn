package io.github.shiroha23.rpsideas.item;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Keeps clients told which players wear Psi-Cuffs, so they can draw them. */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID)
public final class CuffEvents {

    private CuffEvents() {}

    /** A player comes into view: tell the viewer if they are cuffed. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer
                && RPSTools.isCuffed(target)) {
            PacketDistributor.sendToPlayer(viewer, new ModNetwork.CuffSync(target.getUUID(), true));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (RPSTools.isCuffed(event.getEntity())) {
            RPSTools.syncCuffs(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (RPSTools.isCuffed(event.getEntity())) {
            RPSTools.syncCuffs(event.getEntity());
        }
    }
}
