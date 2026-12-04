package com.mcvm.mcvm.network;

import com.mcvm.mcvm.McvmMod;
import com.mcvm.mcvm.registry.McvmDataComponents;
import com.mcvm.mcvm.registry.McvmItems;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record UpdateHeldItemPayload(boolean mainHand, String mode, String strVal, int intVal) implements CustomPacketPayload {
    public static final Type<UpdateHeldItemPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(McvmMod.MOD_ID, "update_held_item"));

    public static final StreamCodec<ByteBuf, UpdateHeldItemPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, UpdateHeldItemPayload::mainHand,
            ByteBufCodecs.STRING_UTF8, UpdateHeldItemPayload::mode,
            ByteBufCodecs.STRING_UTF8, UpdateHeldItemPayload::strVal,
            ByteBufCodecs.VAR_INT, UpdateHeldItemPayload::intVal,
            UpdateHeldItemPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UpdateHeldItemPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            InteractionHand hand = payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            ItemStack stack = player.getItemInHand(hand);

            if ("DISK".equals(payload.mode()) && stack.is(McvmItems.HARD_DRIVE.get())) {
                McvmDataComponents.DiskData existing = stack.get(McvmDataComponents.DISK_DATA.get());
                String diskId = (existing != null && !existing.diskId().isBlank())
                        ? existing.diskId()
                        : "hdd_" + UUID.randomUUID().toString().substring(0, 8);
                int size = Math.max(4, Math.min(512, payload.intVal()));
                String fmt = switch (payload.strVal()) {
                    case "VDI", "VMDK", "AUTO" -> payload.strVal();
                    default -> "AUTO";
                };
                stack.set(McvmDataComponents.DISK_DATA.get(), new McvmDataComponents.DiskData(diskId, size, fmt));
            } else if ("ISO".equals(payload.mode()) && stack.is(McvmItems.ISO_DISC.get())) {
                String name = payload.strVal() != null ? payload.strVal().trim() : "";
                if (!name.contains("..") && !name.contains("/") && !name.contains("\\")) {
                    stack.set(McvmDataComponents.ISO_NAME.get(), name);
                }
            }
        });
    }
}
