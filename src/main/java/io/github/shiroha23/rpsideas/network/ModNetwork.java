package io.github.shiroha23.rpsideas.network;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.client.ClientPayloads;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.UUID;

/** Packets sent from the server to clients. */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID)
public final class ModNetwork {

    private static final String VERSION = "1";

    private ModNetwork() {}

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToClient(Silence.TYPE, Silence.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientPayloads.handleSilence(payload)));
        registrar.playToClient(CuffSync.TYPE, CuffSync.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientPayloads.handleCuffSync(payload)));
        registrar.playToClient(Clairvoyance.TYPE, Clairvoyance.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientPayloads.handleClairvoyance(payload)));
    }

    /**
     * Sounds starting within {@code radius} blocks of {@code pos} play at {@code volume} times their
     * volume until game time {@code expiresAt}.
     */
    public record Silence(BlockPos pos, int radius, float volume, long expiresAt) implements CustomPacketPayload {

        public static final Type<Silence> TYPE = new Type<>(RPSIdeas.id("silence"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Silence> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Silence::pos,
                ByteBufCodecs.VAR_INT, Silence::radius,
                ByteBufCodecs.FLOAT, Silence::volume,
                ByteBufCodecs.VAR_LONG, Silence::expiresAt,
                Silence::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Whether the player {@code player} wears Psi-Cuffs, so clients can draw them. */
    public record CuffSync(UUID player, boolean cuffed) implements CustomPacketPayload {

        public static final Type<CuffSync> TYPE = new Type<>(RPSIdeas.id("cuff_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CuffSync> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, CuffSync::player,
                ByteBufCodecs.BOOL, CuffSync::cuffed,
                CuffSync::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Moves the receiving player's camera by {@code offset} for {@code ticks}. */
    public record Clairvoyance(int ticks, Vec3 offset) implements CustomPacketPayload {

        public static final Type<Clairvoyance> TYPE = new Type<>(RPSIdeas.id("clairvoyance"));
        private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> VEC3 = StreamCodec.composite(
                ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
        public static final StreamCodec<RegistryFriendlyByteBuf, Clairvoyance> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Clairvoyance::ticks,
                VEC3, Clairvoyance::offset,
                Clairvoyance::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
