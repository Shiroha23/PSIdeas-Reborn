package io.github.shiroha23.rpsideas.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.shiroha23.rpsideas.block.CadCaseBlock;
import io.github.shiroha23.rpsideas.block.entity.CadCaseBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the items lying in an open CAD case. */
public class CadCaseRenderer implements BlockEntityRenderer<CadCaseBlockEntity> {

    private final ItemRenderer itemRenderer;

    public CadCaseRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(CadCaseBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        BlockState state = entity.getBlockState();
        if (!(state.getBlock() instanceof CadCaseBlock) || !state.getValue(CadCaseBlock.OPEN)) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-state.getValue(CadCaseBlock.FACING).toYRot()));
        // Slot 0 on the left half, slot 1 on the right half, lying flat on the padding
        renderSlot(entity.get(CadCaseBlockEntity.SLOT_CAD), pose, buffers, light, overlay, 0.2, entity);
        renderSlot(entity.get(CadCaseBlockEntity.SLOT_SOCKETABLE), pose, buffers, light, overlay, -0.2, entity);
        pose.popPose();
    }

    private void renderSlot(ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, int overlay,
            double offsetX, CadCaseBlockEntity entity) {
        if (stack.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(offsetX, 2.5 / 16.0, 0);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(0.35F, 0.35F, 0.35F);
        itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, entity.getLevel(),
                (int) entity.getBlockPos().asLong());
        pose.popPose();
    }
}
