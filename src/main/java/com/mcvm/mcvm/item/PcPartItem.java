package com.mcvm.mcvm.item;

import com.mcvm.mcvm.client.McvmClientHooks;
import com.mcvm.mcvm.registry.McvmDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.List;

public class PcPartItem extends Item {
    public enum PartType {
        CPU, RAM, GPU, HARD_DRIVE, ISO_DISC
    }

    private final PartType partType;
    private final int value;

    public PcPartItem(Properties properties, PartType partType, int value) {
        super(properties);
        this.partType = partType;
        this.value = value;
    }

    public PartType getPartType() {
        return partType;
    }

    public int getValue() {
        return value;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (partType == PartType.HARD_DRIVE || partType == PartType.ISO_DISC) {
            if (level.isClientSide && FMLEnvironment.dist == Dist.CLIENT) {
                if (partType == PartType.HARD_DRIVE) {
                    McvmClientHooks.openDiskConfig(hand);
                } else {
                    McvmClientHooks.openIsoSelector(hand);
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        switch (partType) {
            case CPU -> tooltip.add(Component.literal(value + " CPU Cores").withStyle(ChatFormatting.AQUA));
            case RAM -> tooltip.add(Component.literal(value + " MB RAM").withStyle(ChatFormatting.GREEN));
            case GPU -> tooltip.add(Component.literal(value + " MB VRAM").withStyle(ChatFormatting.LIGHT_PURPLE));
            case HARD_DRIVE -> {
                McvmDataComponents.DiskData data = stack.get(McvmDataComponents.DISK_DATA.get());
                int size = data != null ? data.sizeGb() : value;
                String fmt = data != null ? data.format() : "AUTO";
                tooltip.add(Component.literal("Capacity: " + size + " GB (" + fmt + ")").withStyle(ChatFormatting.GOLD));
                if (data != null && !data.diskId().isBlank()) {
                    tooltip.add(Component.literal("Disk ID: " + data.diskId()).withStyle(ChatFormatting.DARK_GRAY));
                }
                tooltip.add(Component.literal("Right-click to configure size & format").withStyle(ChatFormatting.GRAY));
            }
            case ISO_DISC -> {
                String iso = stack.get(McvmDataComponents.ISO_NAME.get());
                if (iso != null && !iso.isBlank()) {
                    tooltip.add(Component.literal("ISO: " + iso).withStyle(ChatFormatting.YELLOW));
                } else {
                    tooltip.add(Component.literal("Blank — Right-click to select ISO").withStyle(ChatFormatting.GRAY));
                }
            }
        }
    }
}
