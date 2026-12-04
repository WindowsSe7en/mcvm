package com.mcvm.mcvm.registry;

import com.mcvm.mcvm.McvmMod;
import com.mcvm.mcvm.block.MonitorBlockEntity;
import com.mcvm.mcvm.block.PcCaseBlockEntity;
import com.mcvm.mcvm.block.ProjectorBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class McvmBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, McvmMod.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PcCaseBlockEntity>> PC_CASE =
            BLOCK_ENTITIES.register("pc_case", () -> BlockEntityType.Builder
                    .of(PcCaseBlockEntity::new, McvmBlocks.PC_CASE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MonitorBlockEntity>> MONITOR =
            BLOCK_ENTITIES.register("monitor", () -> BlockEntityType.Builder
                    .of(MonitorBlockEntity::new,
                            McvmBlocks.MONITOR.get(),
                            McvmBlocks.MONITOR_WIDE.get(),
                            McvmBlocks.MONITOR_TV.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProjectorBlockEntity>> PROJECTOR =
            BLOCK_ENTITIES.register("projector", () -> BlockEntityType.Builder
                    .of(ProjectorBlockEntity::new, McvmBlocks.PROJECTOR.get())
                    .build(null));

    private McvmBlockEntities() {
    }
}
