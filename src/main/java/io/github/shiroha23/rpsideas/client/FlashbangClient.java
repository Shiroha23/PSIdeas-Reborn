package io.github.shiroha23.rpsideas.client;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.effect.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Client side of the Flashbang effect: the screen fades to white (stronger with higher amplifier),
 * all sounds and subtitles are muted and the camera is smoothed while the effect lasts.
 */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID, value = Dist.CLIENT)
public final class FlashbangClient {

    private static final int FADE_IN_TICKS = 5;
    private static final int FADE_OUT_TICKS = 20;

    private static float opacity;
    private static float previousOpacity;
    private static float startOpacity;
    private static float targetOpacity;
    private static int ticks;
    private static int lastAmplifier = -1;
    /** The player's own smooth camera setting while we force it on, or null when we are not. */
    private static Boolean savedSmoothCamera;

    private FlashbangClient() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            reset(mc);
            return;
        }
        MobEffectInstance effect = player.getEffect(ModEffects.FLASH);
        int amplifier = effect == null ? -1 : effect.getAmplifier();

        if (amplifier >= 0 && savedSmoothCamera == null) {
            savedSmoothCamera = mc.options.smoothCamera;
            mc.options.smoothCamera = true;
        } else if (amplifier < 0 && savedSmoothCamera != null) {
            mc.options.smoothCamera = savedSmoothCamera;
            savedSmoothCamera = null;
        }

        if (amplifier != lastAmplifier) {
            startOpacity = opacity;
            targetOpacity = amplifier >= 0 ? 0.5F + 0.5F * ((amplifier + 1) / 4F) : 0F;
            ticks = 0;
            lastAmplifier = amplifier;
        }

        previousOpacity = opacity;
        int duration = targetOpacity > startOpacity ? FADE_IN_TICKS : FADE_OUT_TICKS;
        if (ticks < duration) {
            ticks++;
            float t = (float) ticks / duration;
            // Fast in (ease-in quint), gentle out (ease-out cubic)
            float eased = targetOpacity > startOpacity ? t * t * t * t * t : 1 - (1 - t) * (1 - t) * (1 - t);
            opacity = Mth.lerp(eased, startOpacity, targetOpacity);
        } else {
            opacity = targetOpacity;
        }
    }

    private static void reset(Minecraft mc) {
        if (savedSmoothCamera != null) {
            mc.options.smoothCamera = savedSmoothCamera;
            savedSmoothCamera = null;
        }
        opacity = previousOpacity = startOpacity = targetOpacity = 0;
        lastAmplifier = -1;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        float alpha = Math.min(Mth.lerp(event.getPartialTick().getGameTimeDeltaPartialTick(false),
                previousOpacity, opacity), 1F);
        if (alpha <= 0) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int color = ((int) (alpha * 255) << 24) | 0xFFFFFF;
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), color);
    }

    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if (opacity > 0 && event.getName().equals(VanillaGuiLayers.SUBTITLE_OVERLAY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.hasEffect(ModEffects.FLASH)) {
            event.setSound(null);
        }
    }
}
