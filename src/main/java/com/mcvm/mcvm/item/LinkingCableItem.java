package com.mcvm.mcvm.item;

import com.mcvm.mcvm.block.MonitorBlockEntity;
import com.mcvm.mcvm.block.PcCaseBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;

public class LinkingCableItem extends Item {
    public LinkingCableItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        if (level.isClientSide || player == null) {
            return InteractionResult.SUCCESS;
        }

        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof PcCaseBlockEntity) {
            CompoundTag tag = new CompoundTag();
            tag.putInt("PcX", pos.getX());
            tag.putInt("PcY", pos.getY());
            tag.putInt("PcZ", pos.getZ());
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            player.displayClientMessage(
                    Component.literal("Selected PC Case at " + pos.toShortString() + ". Now right-click a Monitor.").withStyle(ChatFormatting.AQUA),
                    true
            );
            return InteractionResult.SUCCESS;
        }

        if (be instanceof MonitorBlockEntity monitor) {
            CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
            if (customData == null || !customData.copyTag().contains("PcX")) {
                player.displayClientMessage(
                        Component.literal("Right-click a PC Case first to select it.").withStyle(ChatFormatting.YELLOW),
                        true
                );
                return InteractionResult.FAIL;
            }
            CompoundTag tag = customData.copyTag();
            BlockPos pcPos = new BlockPos(tag.getInt("PcX"), tag.getInt("PcY"), tag.getInt("PcZ"));
            monitor.setLinkedPcPos(pcPos);
            player.displayClientMessage(
                    Component.literal("Linked Monitor to PC Case at " + pcPos.toShortString()).withStyle(ChatFormatting.GREEN),
                    true
            );
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("1. Right-click a PC Case").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("2. Right-click a Monitor to link them").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("(Monitors also auto-link to nearby PCs)").withStyle(ChatFormatting.DARK_GRAY));
    }
}
