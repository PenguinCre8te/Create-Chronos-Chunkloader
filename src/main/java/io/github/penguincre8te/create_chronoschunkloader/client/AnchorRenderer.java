package io.github.penguincre8te.create_chronoschunkloader.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.penguincre8te.create_chronoschunkloader.CreateChronosChunkloader;
import io.github.penguincre8te.create_chronoschunkloader.anchor.AnchorBlock;
import io.github.penguincre8te.create_chronoschunkloader.anchor.AnchorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/** Renders the exported inner geometry separately from the stationary casing. */
public final class AnchorRenderer implements BlockEntityRenderer<AnchorBlockEntity> {
    public static final ModelResourceLocation ANDESITE_CORE = core("andesite_anchor_core");
    public static final ModelResourceLocation BRASS_CORE = core("brass_anchor_core");

    private static ModelResourceLocation core(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CreateChronosChunkloader.MODID, "block/" + name));
    }

    public AnchorRenderer(BlockEntityRendererProvider.Context context) { }

    @Override
    public void render(AnchorBlockEntity anchor, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        if (anchor.getLevel() == null) return;
        boolean brass = ((AnchorBlock) anchor.getBlockState().getBlock()).isBrass();
        Direction.Axis axis = anchor.getBlockState().getValue(AnchorBlock.AXIS);
        float time = Math.floorMod(anchor.getLevel().getGameTime(), 180) + partialTick;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // Match the rotations used by the blockstate for horizontal shafts.
        if (axis == Direction.Axis.X) pose.mulPose(Axis.YP.rotationDegrees(-90));
        if (axis != Direction.Axis.Y) pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(time * 2));
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft minecraft = Minecraft.getInstance();
        var model = minecraft.getModelManager().getModel(brass ? BRASS_CORE : ANDESITE_CORE);
        minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()),
                anchor.getBlockState(), model, 1, 1, 1, light, overlay);
        pose.popPose();
    }
}
