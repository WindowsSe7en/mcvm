package com.mcvm.mcvm.client.render;

import com.mcvm.mcvm.block.PcCaseBlockEntity;
import com.mcvm.mcvm.block.ProjectorBlock;
import com.mcvm.mcvm.block.ProjectorBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;

public class ProjectorBlockEntityRenderer implements BlockEntityRenderer<ProjectorBlockEntity> {
    public ProjectorBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public boolean shouldRenderOffScreen(ProjectorBlockEntity blockEntity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(ProjectorBlockEntity projector, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        PcCaseBlockEntity pc = projector.getLinkedPc();
        if (pc == null) {
            return;
        }
        VmTextureCache.EntryHandle handle = VmTextureCache.getUpdatedTexture(pc.getOrCreateVmId());
        if (handle == null) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);

        Direction facing = projector.getBlockState().getValue(ProjectorBlock.FACING);
        float yRot = switch (facing) {
            case SOUTH -> 0f;
            case WEST -> -90f;
            case NORTH -> 180f;
            case EAST -> 90f;
            default -> 0f;
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot));

        // Project forward along +Z by throwDistance, shifted vertically by yOffset
        poseStack.translate(0.0, projector.getYOffset(), projector.getThrowDistance());

        float halfW = projector.getProjWidth() * 0.5f;
        float halfH = projector.getProjHeight() * 0.5f;

        Matrix4f mat = poseStack.last().pose();
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entitySolid(handle.location()));
        int fullBright = 0xF000F0;

        // Front face (facing back toward the projector / room)
        vc.addVertex(mat, halfW, -halfH, 0).setColor(255, 255, 255, 255).setUv(0, 1).setOverlay(packedOverlay).setLight(fullBright).setNormal(0, 0, -1);
        vc.addVertex(mat, -halfW, -halfH, 0).setColor(255, 255, 255, 255).setUv(1, 1).setOverlay(packedOverlay).setLight(fullBright).setNormal(0, 0, -1);
        vc.addVertex(mat, -halfW, halfH, 0).setColor(255, 255, 255, 255).setUv(1, 0).setOverlay(packedOverlay).setLight(fullBright).setNormal(0, 0, -1);
        vc.addVertex(mat, halfW, halfH, 0).setColor(255, 255, 255, 255).setUv(0, 0).setOverlay(packedOverlay).setLight(fullBright).setNormal(0, 0, -1);

        // Back face (visible from behind too)
        vc.addVertex(mat, -halfW, -halfH, 0.01f).setColor(255, 255, 255, 255).setUv(0, 1).setOverlay(packedOverlay).setLight(fullBright).setNormal(0, 0, 1);
        vc.addVertex(mat, halfW, -halfH, 0.01f).setColor(255, 255, 255, 255).setUv(1, 1).setOverlay(packedOverlay).setLight(fullBright).setNormal(0, 0, 1);
        vc.addVertex(mat, halfW, halfH, 0.01f).setColor(255, 255, 255, 255).setUv(1, 0).setOverlay(packedOverlay).setLight(fullBright).setNormal(0, 0, 1);
        vc.addVertex(mat, -halfW, halfH, 0.01f).setColor(255, 255, 255, 255).setUv(0, 0).setOverlay(packedOverlay).setLight(fullBright).setNormal(0, 0, 1);

        poseStack.popPose();
    }
}
