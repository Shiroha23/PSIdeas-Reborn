package io.github.shiroha23.rpsideas.client;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.client.resources.sounds.Sound;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Client side of Trick: Silence. Lowers the volume of sounds that start inside a silenced area. */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID, value = Dist.CLIENT)
public final class SilenceClient {

    private static final List<ModNetwork.Silence> AREAS = new ArrayList<>();

    private SilenceClient() {}

    static void add(ModNetwork.Silence area) {
        // A new cast on the same position replaces the old one
        AREAS.removeIf(existing -> existing.pos().equals(area.pos()));
        AREAS.add(area);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        AREAS.clear();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (sound == null || AREAS.isEmpty() || Minecraft.getInstance().level == null) {
            return;
        }
        long now = Minecraft.getInstance().level.getGameTime();
        AREAS.removeIf(area -> area.expiresAt() < now);
        float volume = 1;
        for (ModNetwork.Silence area : AREAS) {
            int r = area.radius();
            if (Math.abs(sound.getX() - (area.pos().getX() + 0.5)) <= r
                    && Math.abs(sound.getY() - (area.pos().getY() + 0.5)) <= r
                    && Math.abs(sound.getZ() - (area.pos().getZ() + 0.5)) <= r) {
                volume = Math.min(volume, area.volume());
            }
        }
        if (volume < 1) {
            event.setSound(volume <= 0 ? null : new Quieter(sound, volume));
        }
    }

    /** A sound played at a fraction of its normal volume. */
    private record Quieter(SoundInstance original, float factor) implements SoundInstance {

        @Override
        public ResourceLocation getLocation() {
            return original.getLocation();
        }

        @Nullable
        @Override
        public WeighedSoundEvents resolve(SoundManager manager) {
            return original.resolve(manager);
        }

        @Override
        public Sound getSound() {
            return original.getSound();
        }

        @Override
        public SoundSource getSource() {
            return original.getSource();
        }

        @Override
        public boolean isLooping() {
            return original.isLooping();
        }

        @Override
        public boolean isRelative() {
            return original.isRelative();
        }

        @Override
        public int getDelay() {
            return original.getDelay();
        }

        @Override
        public float getVolume() {
            return original.getVolume() * factor;
        }

        @Override
        public float getPitch() {
            return original.getPitch();
        }

        @Override
        public double getX() {
            return original.getX();
        }

        @Override
        public double getY() {
            return original.getY();
        }

        @Override
        public double getZ() {
            return original.getZ();
        }

        @Override
        public Attenuation getAttenuation() {
            return original.getAttenuation();
        }
    }
}
