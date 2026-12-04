package com.mcvm.mcvm.network;

import com.mcvm.mcvm.McvmMod;
import com.mcvm.mcvm.client.McvmClientHooks;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ScreenFrameBroadcastPayload(String vmId, byte[] jpegBytes) implements CustomPacketPayload {
    public static final Type<ScreenFrameBroadcastPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(McvmMod.MOD_ID, "screen_frame_broadcast"));

    public static final StreamCodec<ByteBuf, ScreenFrameBroadcastPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ScreenFrameBroadcastPayload::vmId,
            ByteBufCodecs.byteArray(ScreenFrameUploadPayload.MAX_BYTES), ScreenFrameBroadcastPayload::jpegBytes,
            ScreenFrameBroadcastPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ScreenFrameBroadcastPayload payload, IPayloadContext context) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            context.enqueueWork(() -> McvmClientHooks.handleRemoteScreenFrame(payload.vmId(), payload.jpegBytes()));
        }
    }
}
