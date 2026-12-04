package com.mcvm.mcvm.shop;

import com.mcvm.mcvm.registry.McvmDataComponents;
import com.mcvm.mcvm.registry.McvmItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

public final class ShopCatalog {
    public enum Category {
        HARDWARE("PC & Monitor"),
        COMPONENTS("CPU / RAM / GPU"),
        STORAGE("Drives & ISOs");

        private final String label;

        Category(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public record Entry(
            String id,
            Category category,
            Supplier<? extends Item> item,
            int count,
            Item costItem,
            int costCount,
            String description
    ) {
        public ItemStack createResultStack(int customDiskSizeGb) {
            ItemStack stack = new ItemStack(item.get(), count);
            if (item.get() == McvmItems.HARD_DRIVE.get()) {
                int size = Math.max(4, Math.min(512, customDiskSizeGb > 0 ? customDiskSizeGb : 20));
                stack.set(McvmDataComponents.DISK_DATA.get(),
                        new McvmDataComponents.DiskData("hdd_" + UUID.randomUUID().toString().substring(0, 8), size));
            }
            return stack;
        }
    }

    public static final List<Entry> ENTRIES = List.of(
            // Hardware
            new Entry("pc_case", Category.HARDWARE, McvmItems.PC_CASE, 1, Items.IRON_INGOT, 8, "Holds CPU, RAM, GPU, Drive & ISO"),
            new Entry("monitor", Category.HARDWARE, McvmItems.MONITOR, 1, Items.IRON_INGOT, 6, "Thin 1x1 Monitor"),
            new Entry("monitor_wide", Category.HARDWARE, McvmItems.MONITOR_WIDE, 1, Items.GOLD_INGOT, 4, "Thin 2x1 Ultrawide Monitor"),
            new Entry("monitor_tv", Category.HARDWARE, McvmItems.MONITOR_TV, 1, Items.EMERALD, 3, "Thin 3x2 Large Display"),
            new Entry("projector", Category.HARDWARE, McvmItems.PROJECTOR, 1, Items.EMERALD, 4, "Projects a custom-size screen (Shift+RC)"),
            new Entry("linking_cable", Category.HARDWARE, McvmItems.LINKING_CABLE, 1, Items.REDSTONE, 2, "Links a PC Case to a Monitor"),
            new Entry("tv_remote", Category.HARDWARE, McvmItems.TV_REMOTE, 1, Items.REDSTONE, 3, "Control TV/VM from a distance"),

            // Components
            new Entry("cpu_2core", Category.COMPONENTS, McvmItems.CPU_2CORE, 1, Items.IRON_INGOT, 4, "2 CPU Cores"),
            new Entry("cpu_4core", Category.COMPONENTS, McvmItems.CPU_4CORE, 1, Items.GOLD_INGOT, 4, "4 CPU Cores"),
            new Entry("cpu_8core", Category.COMPONENTS, McvmItems.CPU_8CORE, 1, Items.EMERALD, 3, "8 CPU Cores"),
            new Entry("ram_2gb", Category.COMPONENTS, McvmItems.RAM_2GB, 1, Items.IRON_INGOT, 3, "2048 MB RAM"),
            new Entry("ram_4gb", Category.COMPONENTS, McvmItems.RAM_4GB, 1, Items.GOLD_INGOT, 3, "4096 MB RAM"),
            new Entry("ram_8gb", Category.COMPONENTS, McvmItems.RAM_8GB, 1, Items.EMERALD, 2, "8192 MB RAM"),
            new Entry("gpu_standard", Category.COMPONENTS, McvmItems.GPU_STANDARD, 1, Items.GOLD_INGOT, 4, "128 MB VRAM"),

            // Storage & ISOs
            new Entry("hard_drive", Category.STORAGE, McvmItems.HARD_DRIVE, 1, Items.IRON_INGOT, 4, "Persistent Virtual Disk (customizable size)"),
            new Entry("iso_disc", Category.STORAGE, McvmItems.ISO_DISC, 1, Items.REDSTONE, 2, "Bootable ISO media slot")
    );

    public static List<Entry> byCategory(Category category) {
        return ENTRIES.stream().filter(e -> e.category() == category).toList();
    }

    public static Optional<Entry> findById(String id) {
        return ENTRIES.stream().filter(e -> e.id().equals(id)).findFirst();
    }

    private ShopCatalog() {
    }
}
