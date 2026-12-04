package com.mcvm.mcvm.item;

import com.mcvm.mcvm.block.MonitorBlockEntity;
import com.mcvm.mcvm.block.PcCaseBlockEntity;
import com.mcvm.mcvm.client.McvmClientHooks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.List;

public class RemoteControlItem extends Item {
    public RemoteControlItem(Properties properties) {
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
        BlockPos targetPc = null;
        if (be instanceof PcCaseBlockEntity pc) {
            targetPc = pc.getBlockPos();
        } else if (be instanceof MonitorBlockEntity mon) {
            PcCaseBlockEntity linked = mon.getLinkedPc();
            if (linked != null) {
                targetPc = linked.getBlockPos();
            }
        }

        if (targetPc != null) {
            CompoundTag tag = new CompoundTag();
            tag.putInt("PcX", targetPc.getX());
            tag.putInt("PcY", targetPc.getY());
            tag.putInt("PcZ", targetPc.getZ());
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            player.displayClientMessage(
                    Component.literal("Remote paired to PC at " + targetPc.toShortString()).withStyle(ChatFormatting.GREEN),
                    true
            );
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide && FMLEnvironment.dist == Dist.CLIENT) {
            BlockPos pcPos = getPairedPcPos(stack);
            McvmClientHooks.openRemoteControl(pcPos);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static BlockPos getPairedPcPos(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        CompoundTag tag = data.copyTag();
        if (tag.contains("PcX") && tag.contains("PcY") && tag.contains("PcZ")) {
            return new BlockPos(tag.getInt("PcX"), tag.getInt("PcY"), tag.getInt("PcZ"));
        }
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BlockPos pos = getPairedPcPos(stack);
        if (pos != null) {
            tooltip.add(Component.literal("Paired to PC: " + pos.toShortString()).withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.literal("Shift/Right-click a Monitor or PC to pair").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.literal("Right-click in air to control TV from afar").withStyle(ChatFormatting.DARK_GRAY));
    }
}
