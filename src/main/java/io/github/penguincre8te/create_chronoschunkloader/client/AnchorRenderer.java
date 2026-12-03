package io.github.penguincre8te.create_chronoschunkloader.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.penguincre8te.create_chronoschunkloader.anchor.AnchorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Temporary visual, independent of the actual anchor power and scheduler state. */
public final class AnchorRenderer implements BlockEntityRenderer<AnchorBlockEntity> {
    private final ItemRenderer itemRenderer;
    private final ItemStack star = new ItemStack(Items.NETHER_STAR);

    public AnchorRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(AnchorBlockEntity anchor, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        if (anchor.getLevel() == null) return;
        float time = Math.floorMod(anchor.getLevel().getGameTime(), 180) + partialTick;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(time * 2));
        pose.scale(0.6f, 0.6f, 0.6f);
        itemRenderer.renderStatic(star, ItemDisplayContext.FIXED, light, overlay, pose, buffers, anchor.getLevel(), 0);
        pose.popPose();
    }
}
