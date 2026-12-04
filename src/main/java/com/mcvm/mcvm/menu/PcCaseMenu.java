package com.mcvm.mcvm.menu;

import com.mcvm.mcvm.block.PcCaseBlockEntity;
import com.mcvm.mcvm.registry.McvmBlocks;
import com.mcvm.mcvm.registry.McvmMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public class PcCaseMenu extends AbstractContainerMenu {
    private final PcCaseBlockEntity blockEntity;
    private final ContainerLevelAccess access;

    // Client constructor
    public PcCaseMenu(int containerId, Inventory playerInv, FriendlyByteBuf extraData) {
        this(containerId, playerInv, getBlockEntity(playerInv, extraData.readBlockPos()));
    }

    // Server constructor
    public PcCaseMenu(int containerId, Inventory playerInv, PcCaseBlockEntity blockEntity) {
        super(McvmMenus.PC_CASE_MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.access = ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos());

        // 5 PC Case part slots arranged cleanly in a vertical column on the left
        for (int i = 0; i < PcCaseBlockEntity.TOTAL_SLOTS; i++) {
            this.addSlot(new SlotItemHandler(blockEntity.getInventory(), i, 26, 20 + i * 22));
        }

        // Player inventory (3 rows of 9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
            }
        }

        // Player hotbar
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 198));
        }
    }

    private static PcCaseBlockEntity getBlockEntity(Inventory playerInv, BlockPos pos) {
        if (playerInv.player.level().getBlockEntity(pos) instanceof PcCaseBlockEntity pc) {
            return pc;
        }
        throw new IllegalStateException("PcCaseBlockEntity missing at " + pos);
    }

    public PcCaseBlockEntity getBlockEntity() {
        return blockEntity;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stackInSlot = slot.getItem();
            result = stackInSlot.copy();
            int pcSlots = PcCaseBlockEntity.TOTAL_SLOTS;
            if (index < pcSlots) {
                if (!this.moveItemStackTo(stackInSlot, pcSlots, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!this.moveItemStackTo(stackInSlot, 0, pcSlots, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (stackInSlot.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, McvmBlocks.PC_CASE.get());
    }
}
