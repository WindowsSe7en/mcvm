package com.mcvm.mcvm.network;

import com.mcvm.mcvm.McvmMod;
import com.mcvm.mcvm.block.ProjectorBlockEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ProjectorConfigPayload(
        BlockPos pos,
        float width,
        float height,
        float distance,
        float yOffset
) implements CustomPacketPayload {
    public static final Type<ProjectorConfigPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(McvmMod.MOD_ID, "projector_config"));

    public static final StreamCodec<ByteBuf, ProjectorConfigPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ProjectorConfigPayload::pos,
            ByteBufCodecs.FLOAT, ProjectorConfigPayload::width,
            ByteBufCodecs.FLOAT, ProjectorConfigPayload::height,
            ByteBufCodecs.FLOAT, ProjectorConfigPayload::distance,
            ByteBufCodecs.FLOAT, ProjectorConfigPayload::yOffset,
            ProjectorConfigPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ProjectorConfigPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (player.distanceToSqr(payload.pos().getCenter()) > 64.0) {
                return;
            }
            if (player.level().getBlockEntity(payload.pos()) instanceof ProjectorBlockEntity proj) {
                proj.setProjectionSettings(payload.width(), payload.height(), payload.distance(), payload.yOffset());
            }
        });
    }
}
