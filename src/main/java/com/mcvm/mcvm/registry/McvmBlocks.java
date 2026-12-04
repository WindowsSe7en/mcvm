package com.mcvm.mcvm.registry;

import com.mcvm.mcvm.McvmMod;
import com.mcvm.mcvm.block.MonitorBlock;
import com.mcvm.mcvm.block.MonitorSize;
import com.mcvm.mcvm.block.PcCaseBlock;
import com.mcvm.mcvm.block.ProjectorBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class McvmBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(McvmMod.MOD_ID);

    public static final DeferredBlock<Block> PC_CASE = BLOCKS.register("pc_case",
            () -> new PcCaseBlock(BlockBehaviour.Properties.of()
                    .strength(2.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final DeferredBlock<Block> MONITOR = BLOCKS.register("monitor",
            () -> new MonitorBlock(BlockBehaviour.Properties.of()
                    .strength(1.5f)
                    .sound(SoundType.GLASS)
                    .lightLevel(state -> state.getValue(MonitorBlock.LIT) ? 10 : 0)
                    .noOcclusion(), MonitorSize.STANDARD));

    public static final DeferredBlock<Block> MONITOR_WIDE = BLOCKS.register("monitor_wide",
            () -> new MonitorBlock(BlockBehaviour.Properties.of()
                    .strength(1.5f)
                    .sound(SoundType.GLASS)
                    .lightLevel(state -> state.getValue(MonitorBlock.LIT) ? 10 : 0)
                    .noOcclusion(), MonitorSize.WIDE));

    public static final DeferredBlock<Block> MONITOR_TV = BLOCKS.register("monitor_tv",
            () -> new MonitorBlock(BlockBehaviour.Properties.of()
                    .strength(1.5f)
                    .sound(SoundType.GLASS)
                    .lightLevel(state -> state.getValue(MonitorBlock.LIT) ? 12 : 0)
                    .noOcclusion(), MonitorSize.LARGE));

    public static final DeferredBlock<Block> PROJECTOR = BLOCKS.register("projector",
            () -> new ProjectorBlock(BlockBehaviour.Properties.of()
                    .strength(1.8f)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(ProjectorBlock.LIT) ? 12 : 0)
                    .noOcclusion()));

    private McvmBlocks() {
    }
}
