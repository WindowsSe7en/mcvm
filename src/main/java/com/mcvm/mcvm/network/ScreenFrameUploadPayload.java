package com.mcvm.mcvm.network;

import com.mcvm.mcvm.McvmMod;
import com.mcvm.mcvm.block.PcCaseBlockEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public record ScreenFrameUploadPayload(BlockPos pcPos, String vmId, byte[] jpegBytes) implements CustomPacketPayload {
    public static final int MAX_BYTES = 256 * 1024; // 256 KB strict cap
    private static final long MIN_INTERVAL_MS = 55L; // ~18 FPS max per player
    private static final Map<UUID, Long> LAST_SENT_MS = new ConcurrentHashMap<>();

    public static final Type<ScreenFrameUploadPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(McvmMod.MOD_ID, "screen_frame_upload"));

    public static final StreamCodec<ByteBuf, ScreenFrameUploadPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ScreenFrameUploadPayload::pcPos,
            ByteBufCodecs.STRING_UTF8, ScreenFrameUploadPayload::vmId,
            ByteBufCodecs.byteArray(MAX_BYTES), ScreenFrameUploadPayload::jpegBytes,
            ScreenFrameUploadPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ScreenFrameUploadPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (payload.jpegBytes() == null || payload.jpegBytes().length == 0 || payload.jpegBytes().length > MAX_BYTES) {
                return;
            }
            long now = System.currentTimeMillis();
            Long prev = LAST_SENT_MS.get(player.getUUID());
            if (prev != null && (now - prev) < MIN_INTERVAL_MS) {
                return;
            }
            LAST_SENT_MS.put(player.getUUID(), now);

            if (!(player.level() instanceof ServerLevel serverLevel)) {
                return;
            }
            if (!serverLevel.isLoaded(payload.pcPos())) {
                return;
            }
            if (serverLevel.getBlockEntity(payload.pcPos()) instanceof PcCaseBlockEntity pc) {
                if (pc.getOwnerUuid() != null && !player.getUUID().equals(pc.getOwnerUuid())) {
                    return;
                }
                PacketDistributor.sendToPlayersTrackingChunk(
                        serverLevel,
                        serverLevel.getChunkAt(payload.pcPos()).getPos(),
                        new ScreenFrameBroadcastPayload(pc.getOrCreateVmId(), payload.jpegBytes())
                );
            }
        });
    }
}
