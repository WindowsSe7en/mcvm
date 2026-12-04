package com.mcvm.mcvm.block;

import com.mcvm.mcvm.registry.McvmBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class MonitorBlockEntity extends BlockEntity {
    @Nullable
    private BlockPos linkedPcPos;

    public MonitorBlockEntity(BlockPos pos, BlockState state) {
        this(McvmBlockEntities.MONITOR.get(), pos, state);
    }

    protected MonitorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Nullable
    public BlockPos getLinkedPcPos() {
        return linkedPcPos;
    }

    public void setLinkedPcPos(@Nullable BlockPos linkedPcPos) {
        this.linkedPcPos = linkedPcPos;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Nullable
    public PcCaseBlockEntity getLinkedPc() {
        if (level == null) {
            return null;
        }
        if (linkedPcPos != null && level.getBlockEntity(linkedPcPos) instanceof PcCaseBlockEntity pc) {
            return pc;
        }
        return findNearestPc(8);
    }

    public void autoLinkNearestPcIfUnlinked() {
        if (level == null || level.isClientSide) {
            return;
        }
        if (linkedPcPos != null && level.getBlockEntity(linkedPcPos) instanceof PcCaseBlockEntity) {
            return;
        }
        PcCaseBlockEntity nearest = findNearestPc(8);
        if (nearest != null) {
            setLinkedPcPos(nearest.getBlockPos());
        }
    }

    @Nullable
    private PcCaseBlockEntity findNearestPc(int radius) {
        if (level == null) {
            return null;
        }
        BlockPos bestPos = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos check : BlockPos.betweenClosed(
                worldPosition.offset(-radius, -radius, -radius),
                worldPosition.offset(radius, radius, radius))) {
            if (level.getBlockEntity(check) instanceof PcCaseBlockEntity) {
                double d = check.distSqr(worldPosition);
                if (d < bestDist) {
                    bestDist = d;
                    bestPos = check.immutable();
                }
            }
        }
        return bestPos != null && level.getBlockEntity(bestPos) instanceof PcCaseBlockEntity pc ? pc : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (linkedPcPos != null) {
            tag.putInt("PcX", linkedPcPos.getX());
            tag.putInt("PcY", linkedPcPos.getY());
            tag.putInt("PcZ", linkedPcPos.getZ());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("PcX") && tag.contains("PcY") && tag.contains("PcZ")) {
            linkedPcPos = new BlockPos(tag.getInt("PcX"), tag.getInt("PcY"), tag.getInt("PcZ"));
        } else {
            linkedPcPos = null;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
