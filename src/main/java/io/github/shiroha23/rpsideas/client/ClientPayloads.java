package io.github.shiroha23.rpsideas.client;

import io.github.shiroha23.rpsideas.network.ModNetwork;

/**
 * Client handlers for {@link ModNetwork} packets. Kept free of client-only imports so the server can
 * load {@link ModNetwork}; the real work happens in client-only classes.
 */
public final class ClientPayloads {

    private ClientPayloads() {}

    public static void handleSilence(ModNetwork.Silence payload) {
        SilenceClient.add(payload);
    }

    public static void handleCuffSync(ModNetwork.CuffSync payload) {
        CuffLayer.setCuffed(payload.player(), payload.cuffed());
    }

    public static void handleClairvoyance(ModNetwork.Clairvoyance payload) {
        ClairvoyanceClient.start(payload.ticks(), payload.offset());
    }
}
