package io.github.shiroha23.rpsideas.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.shiroha23.rpsideas.RPSIdeas;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.cad.ICADColorizer;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Draws Psi-Cuffs on cuffed players' wrists: the cuffs, plus a glow in the colour of the player's
 * CAD. Both are skin overlays on the player model, lit at full brightness like the original.
 */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID, value = Dist.CLIENT)
public class CuffLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final ResourceLocation CUFFS = RPSIdeas.id("textures/entity/cuffs.png");
    private static final ResourceLocation GLOW = RPSIdeas.id("textures/entity/cuffs_light.png");
    private static final Set<UUID> CUFFED = ConcurrentHashMap.newKeySet();

    public CuffLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    public static void setCuffed(UUID player, boolean cuffed) {
        if (cuffed) {
            CUFFED.add(player);
        } else {
            CUFFED.remove(player);
        }
    }

    /** Whether the client has been told that this player wears cuffs. */
    public static boolean isCuffed(UUID player) {
        return CUFFED.contains(player);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        CUFFED.clear();
    }

    static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model model : event.getSkins()) {
            if (event.getSkin(model) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new CuffLayer(renderer));
            }
        }
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!CUFFED.contains(player.getUUID()) || player.isInvisible()) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        model.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityTranslucent(CUFFS)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        model.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityTranslucent(GLOW)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFF000000 | cadColor(player));
    }

    private static int cadColor(AbstractClientPlayer player) {
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        return !cad.isEmpty() && cad.getItem() instanceof ICAD icad ? icad.getSpellColor(cad) : ICADColorizer.DEFAULT_SPELL_COLOR;
    }
}
