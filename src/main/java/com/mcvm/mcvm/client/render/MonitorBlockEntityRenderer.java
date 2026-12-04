package com.mcvm.mcvm.client.render;

import com.mcvm.mcvm.block.MonitorBlock;
import com.mcvm.mcvm.block.MonitorBlockEntity;
import com.mcvm.mcvm.block.MonitorSize;
import com.mcvm.mcvm.block.PcCaseBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

public class MonitorBlockEntityRenderer implements BlockEntityRenderer<MonitorBlockEntity> {
    public MonitorBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(MonitorBlockEntity monitor, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        PcCaseBlockEntity pc = monitor.getLinkedPc();
        if (pc == null) {
            return;
        }
        VmTextureCache.EntryHandle handle = VmTextureCache.getUpdatedTexture(pc.getOrCreateVmId());
        if (handle == null) {
            return;
        }

        Level level = monitor.getLevel();
        BlockPos pos = monitor.getBlockPos();
        BlockState state = monitor.getBlockState();
        Direction facing = state.getValue(MonitorBlock.FACING);
        MonitorSize size = state.getBlock() instanceof MonitorBlock mb
                ? mb.getMonitorSize()
                : MonitorSize.STANDARD;

        // Multi-block TV detection for adjacent standard Monitor blocks facing the same direction
        int minX = 0, maxX = 0, minY = 0, maxY = 0;
        if (level != null && size == MonitorSize.STANDARD) {
            Direction rightAxis = facing.getCounterClockWise();
            // Scan left & right (up to 4 blocks)
            while (minX > -3 && isMatchingMonitor(level, pos.relative(rightAxis, minX - 1), facing, pc)) {
                minX--;
            }
            while (maxX < 3 && isMatchingMonitor(level, pos.relative(rightAxis, maxX + 1), facing, pc)) {
                maxX++;
            }
            // Scan down & up (up to 3 blocks)
            while (minY > -2 && isMatchingMonitor(level, pos.offset(0, minY - 1, 0), facing, pc)) {
                minY--;
            }
            while (maxY < 2 && isMatchingMonitor(level, pos.offset(0, maxY + 1, 0), facing, pc)) {
                maxY++;
            }

            // Only the bottom-left block (minX == 0 && minY == 0) renders the combined multi-block screen
            if (minX < 0 || minY < 0) {
                return;
            }
        }

        int spanW = (maxX - minX) + 1;
        int spanH = (maxY - minY) + 1;

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);

        float yRot = switch (facing) {
            case SOUTH -> 0f;
            case WEST -> -90f;
            case NORTH -> 180f;
            case EAST -> 90f;
            default -> 0f;
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot));
        poseStack.translate(0.0, 0.0, size.getFrontZ());

        float leftX;
        float rightX;
        float bottomY;
        float topY;
        if (spanW > 1 || spanH > 1) {
            leftX = -0.45f;
            rightX = (spanW - 1) + 0.45f;
            bottomY = -0.40f;
            topY = (spanH - 1) + 0.40f;
        } else {
            leftX = -size.getHalfWidth();
            rightX = size.getHalfWidth();
            bottomY = size.getBottom();
            topY = size.getTop();
        }

        Matrix4f mat = poseStack.last().pose();
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entitySolid(handle.location()));

        int fullBright = 0xF000F0;
        vc.addVertex(mat, leftX, bottomY, 0).setColor(255, 255, 255, 255).setUv(0, 1).setOverlay(packedOverlay).setLight(fullBright).setNormal(0, 0, 1);
        vc.addVertex(mat, rightX, bottomY, 0).setColor(255, 255, 255, 255).setUv(1, 1).setOverlay(packedOverlay).setLight(fullBright).setNormal(0, 0, 1);
        vc.addVertex(mat, rightX, topY, 0).setColor(255, 255, 255, 255).setUv(1, 0).setOverlay(packedOverlay).setLight(fullBright).setNormal(0, 0, 1);
        vc.addVertex(mat, leftX, topY, 0).setColor(255, 255, 255, 255).setUv(0, 0).setOverlay(packedOverlay).setLight(fullBright).setNormal(0, 0, 1);

        poseStack.popPose();
    }

    private static boolean isMatchingMonitor(Level level, BlockPos pos, Direction facing, PcCaseBlockEntity expectedPc) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof MonitorBlock mb) || mb.getMonitorSize() != MonitorSize.STANDARD) {
            return false;
        }
        if (s.getValue(MonitorBlock.FACING) != facing) {
            return false;
        }
        if (level.getBlockEntity(pos) instanceof MonitorBlockEntity mbe) {
            PcCaseBlockEntity linked = mbe.getLinkedPc();
            return linked != null && linked.getBlockPos().equals(expectedPc.getBlockPos());
        }
        return false;
    }
}
