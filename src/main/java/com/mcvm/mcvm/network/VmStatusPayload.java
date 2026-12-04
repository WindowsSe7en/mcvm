package com.mcvm.mcvm.network;

import com.mcvm.mcvm.McvmMod;
import com.mcvm.mcvm.block.MonitorBlock;
import com.mcvm.mcvm.block.MonitorBlockEntity;
import com.mcvm.mcvm.block.PcCaseBlockEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record VmStatusPayload(BlockPos pcPos, boolean lit) implements CustomPacketPayload {
    public static final Type<VmStatusPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(McvmMod.MOD_ID, "vm_status"));

    public static final StreamCodec<ByteBuf, VmStatusPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, VmStatusPayload::pcPos,
            ByteBufCodecs.BOOL, VmStatusPayload::lit,
            VmStatusPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(VmStatusPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            Level level = player.level();
            if (!level.isLoaded(payload.pcPos()) || player.distanceToSqr(payload.pcPos().getCenter()) > 1024.0) {
                return;
            }
            if (!(level.getBlockEntity(payload.pcPos()) instanceof PcCaseBlockEntity pc) || !pc.canInteract(player)) {
                return;
            }
            for (BlockPos check : BlockPos.betweenClosed(
                    payload.pcPos().offset(-8, -8, -8),
                    payload.pcPos().offset(8, 8, 8))) {
                if (level.getBlockEntity(check) instanceof MonitorBlockEntity mon) {
                    PcCaseBlockEntity linked = mon.getLinkedPc();
                    if (linked != null && linked.getBlockPos().equals(payload.pcPos())) {
                        BlockState state = level.getBlockState(check);
                        if (state.hasProperty(MonitorBlock.LIT) && state.getValue(MonitorBlock.LIT) != payload.lit()) {
                            level.setBlock(check, state.setValue(MonitorBlock.LIT, payload.lit()), 3);
                        }
                    }
                }
            }
        });
    }
}
