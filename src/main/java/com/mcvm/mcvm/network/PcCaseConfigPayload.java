package com.mcvm.mcvm.network;

import com.mcvm.mcvm.McvmMod;
import com.mcvm.mcvm.block.PcCaseBlockEntity;
import com.mcvm.mcvm.block.ScreenPermission;
import com.mcvm.mcvm.vm.VmBackendType;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PcCaseConfigPayload(
        BlockPos pos,
        String backendName,
        String selectedIso,
        String permissionName,
        String trustedFriends
) implements CustomPacketPayload {
    public static final Type<PcCaseConfigPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(McvmMod.MOD_ID, "pc_case_config"));

    public static final StreamCodec<ByteBuf, PcCaseConfigPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PcCaseConfigPayload::pos,
            ByteBufCodecs.STRING_UTF8, PcCaseConfigPayload::backendName,
            ByteBufCodecs.STRING_UTF8, PcCaseConfigPayload::selectedIso,
            ByteBufCodecs.STRING_UTF8, PcCaseConfigPayload::permissionName,
            ByteBufCodecs.STRING_UTF8, PcCaseConfigPayload::trustedFriends,
            PcCaseConfigPayload::new
    );

    public PcCaseConfigPayload(BlockPos pos, String backendName, String selectedIso) {
        this(pos, backendName, selectedIso, "", "");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PcCaseConfigPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (player.distanceToSqr(payload.pos().getCenter()) > 64.0) {
                return;
            }
            if (player.level().getBlockEntity(payload.pos()) instanceof PcCaseBlockEntity pc) {
                if (!pc.canInteract(player)) {
                    return;
                }
                try {
                    pc.setBackendType(VmBackendType.valueOf(payload.backendName()));
                } catch (IllegalArgumentException ignored) {
                }
                pc.setSelectedIso(payload.selectedIso());
                if (!payload.permissionName().isEmpty()
                        && (pc.getOwnerUuid() == null || player.getUUID().equals(pc.getOwnerUuid()))) {
                    try {
                        pc.setPermission(ScreenPermission.valueOf(payload.permissionName()));
                    } catch (IllegalArgumentException ignored) {
                    }
                    pc.setTrustedFriends(payload.trustedFriends());
                }
            }
        });
    }
}
