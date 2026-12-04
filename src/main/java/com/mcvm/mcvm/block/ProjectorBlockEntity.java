package com.mcvm.mcvm.block;

import com.mcvm.mcvm.registry.McvmBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

public class ProjectorBlockEntity extends MonitorBlockEntity {
    private float projWidth = 4.0f;
    private float projHeight = 2.25f;
    private float throwDistance = 3.0f;
    private float yOffset = 0.5f;

    public ProjectorBlockEntity(BlockPos pos, BlockState state) {
        super(McvmBlockEntities.PROJECTOR.get(), pos, state);
    }

    public float getProjWidth() {
        return projWidth;
    }

    public float getProjHeight() {
        return projHeight;
    }

    public float getThrowDistance() {
        return throwDistance;
    }

    public float getYOffset() {
        return yOffset;
    }

    public void setProjectionSettings(float width, float height, float distance, float offset) {
        this.projWidth = Math.max(1.5f, Math.min(12.0f, width));
        this.projHeight = Math.max(1.0f, Math.min(7.0f, height));
        this.throwDistance = Math.max(1.0f, Math.min(10.0f, distance));
        this.yOffset = Math.max(-3.0f, Math.min(4.0f, offset));
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("ProjWidth", projWidth);
        tag.putFloat("ProjHeight", projHeight);
        tag.putFloat("ThrowDistance", throwDistance);
        tag.putFloat("YOffset", yOffset);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("ProjWidth")) {
            projWidth = tag.getFloat("ProjWidth");
        }
        if (tag.contains("ProjHeight")) {
            projHeight = tag.getFloat("ProjHeight");
        }
        if (tag.contains("ThrowDistance")) {
            throwDistance = tag.getFloat("ThrowDistance");
        }
        if (tag.contains("YOffset")) {
            yOffset = tag.getFloat("YOffset");
        }
    }
}
