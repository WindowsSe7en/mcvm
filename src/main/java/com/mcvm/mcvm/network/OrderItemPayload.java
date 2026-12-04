package com.mcvm.mcvm.network;

import com.mcvm.mcvm.McvmMod;
import com.mcvm.mcvm.shop.ShopCatalog;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OrderItemPayload(String entryId, boolean freeMode, int diskSizeGb) implements CustomPacketPayload {
    public static final Type<OrderItemPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(McvmMod.MOD_ID, "order_item"));

    public static final StreamCodec<ByteBuf, OrderItemPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, OrderItemPayload::entryId,
            ByteBufCodecs.BOOL, OrderItemPayload::freeMode,
            ByteBufCodecs.VAR_INT, OrderItemPayload::diskSizeGb,
            OrderItemPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OrderItemPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            ShopCatalog.findById(payload.entryId()).ifPresent(entry -> {
                if (!player.isCreative() && !payload.freeMode()) {
                    if (!consumeItems(player.getInventory(), entry.costItem(), entry.costCount())) {
                        player.displayClientMessage(
                                Component.literal("Not enough " + entry.costItem().getDescription().getString() + "!")
                                        .withStyle(ChatFormatting.RED),
                                true
                        );
                        return;
                    }
                }
                ItemStack ordered = entry.createResultStack(payload.diskSizeGb());
                if (!player.getInventory().add(ordered)) {
                    player.drop(ordered, false);
                }
                player.displayClientMessage(
                        Component.literal("Delivered: " + ordered.getHoverName().getString())
                                .withStyle(ChatFormatting.GREEN),
                        true
                );
            });
        });
    }

    private static boolean consumeItems(Inventory inv, Item item, int amount) {
        int available = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) {
                available += s.getCount();
            }
        }
        if (available < amount) {
            return false;
        }
        int remaining = amount;
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
        return true;
    }
}
