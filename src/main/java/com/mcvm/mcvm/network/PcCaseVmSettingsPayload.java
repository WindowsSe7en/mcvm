package com.mcvm.mcvm.network;

import com.mcvm.mcvm.McvmMod;
import com.mcvm.mcvm.block.PcCaseBlockEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PcCaseVmSettingsPayload(
        BlockPos pos,
        boolean audioEnabled,
        String networkMode,
        String importedVmRef,
        String guestOsPreset,
        boolean accel3d,
        String customName
) implements CustomPacketPayload {
    public static final Type<PcCaseVmSettingsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(McvmMod.MOD_ID, "pc_case_vm_settings"));

    public static final StreamCodec<ByteBuf, PcCaseVmSettingsPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public PcCaseVmSettingsPayload decode(ByteBuf buf) {
            BlockPos pos = BlockPos.STREAM_CODEC.decode(buf);
            boolean audio = ByteBufCodecs.BOOL.decode(buf);
            String net = ByteBufCodecs.STRING_UTF8.decode(buf);
            String imp = ByteBufCodecs.STRING_UTF8.decode(buf);
            String os = ByteBufCodecs.STRING_UTF8.decode(buf);
            boolean accel = ByteBufCodecs.BOOL.decode(buf);
            String name = ByteBufCodecs.STRING_UTF8.decode(buf);
            return new PcCaseVmSettingsPayload(pos, audio, net, imp, os, accel, name);
        }

        @Override
        public void encode(ByteBuf buf, PcCaseVmSettingsPayload val) {
            BlockPos.STREAM_CODEC.encode(buf, val.pos());
            ByteBufCodecs.BOOL.encode(buf, val.audioEnabled());
            ByteBufCodecs.STRING_UTF8.encode(buf, val.networkMode());
            ByteBufCodecs.STRING_UTF8.encode(buf, val.importedVmRef());
            ByteBufCodecs.STRING_UTF8.encode(buf, val.guestOsPreset());
            ByteBufCodecs.BOOL.encode(buf, val.accel3d());
            ByteBufCodecs.STRING_UTF8.encode(buf, val.customName());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PcCaseVmSettingsPayload payload, IPayloadContext context) {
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
                pc.setAudioEnabled(payload.audioEnabled());
                pc.setNetworkMode(payload.networkMode());
                String ref = payload.importedVmRef() != null ? payload.importedVmRef().trim() : "";
                if (!ref.contains("..")) {
                    pc.setImportedVmRef(ref);
                }
                pc.setGuestOsPreset(payload.guestOsPreset());
                pc.setAccel3d(payload.accel3d());
                pc.setCustomName(payload.customName());
            }
        });
    }
}
