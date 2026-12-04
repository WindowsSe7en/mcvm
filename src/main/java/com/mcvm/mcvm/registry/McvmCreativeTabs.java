package com.mcvm.mcvm.registry;

import com.mcvm.mcvm.McvmMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class McvmCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, McvmMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MCVM_TAB =
            CREATIVE_TABS.register("mcvm_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.mcvm"))
                    .icon(() -> new ItemStack(McvmItems.MONITOR.get()))
                    .displayItems((params, output) -> {
                        output.accept(McvmItems.ORDERING_TABLET.get());
                        output.accept(McvmItems.PC_CASE.get());
                        output.accept(McvmItems.MONITOR.get());
                        output.accept(McvmItems.MONITOR_WIDE.get());
                        output.accept(McvmItems.MONITOR_TV.get());
                        output.accept(McvmItems.PROJECTOR.get());
                        output.accept(McvmItems.LINKING_CABLE.get());
                        output.accept(McvmItems.TV_REMOTE.get());
                        output.accept(McvmItems.CPU_2CORE.get());
                        output.accept(McvmItems.CPU_4CORE.get());
                        output.accept(McvmItems.CPU_8CORE.get());
                        output.accept(McvmItems.RAM_2GB.get());
                        output.accept(McvmItems.RAM_4GB.get());
                        output.accept(McvmItems.RAM_8GB.get());
                        output.accept(McvmItems.GPU_STANDARD.get());
                        output.accept(McvmItems.HARD_DRIVE.get());
                        output.accept(McvmItems.ISO_DISC.get());
                    })
                    .build());

    private McvmCreativeTabs() {
    }
}
