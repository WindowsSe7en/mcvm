package com.mcvm.mcvm.registry;

import com.mcvm.mcvm.McvmMod;
import com.mcvm.mcvm.item.LinkingCableItem;
import com.mcvm.mcvm.item.OrderingTabletItem;
import com.mcvm.mcvm.item.PcPartItem;
import com.mcvm.mcvm.item.RemoteControlItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class McvmItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(McvmMod.MOD_ID);

    public static final DeferredItem<BlockItem> PC_CASE = ITEMS.registerSimpleBlockItem(McvmBlocks.PC_CASE);
    public static final DeferredItem<BlockItem> MONITOR = ITEMS.registerSimpleBlockItem(McvmBlocks.MONITOR);
    public static final DeferredItem<BlockItem> MONITOR_WIDE = ITEMS.registerSimpleBlockItem(McvmBlocks.MONITOR_WIDE);
    public static final DeferredItem<BlockItem> MONITOR_TV = ITEMS.registerSimpleBlockItem(McvmBlocks.MONITOR_TV);
    public static final DeferredItem<BlockItem> PROJECTOR = ITEMS.registerSimpleBlockItem(McvmBlocks.PROJECTOR);

    public static final DeferredItem<Item> ORDERING_TABLET = ITEMS.register("ordering_tablet",
            () -> new OrderingTabletItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> LINKING_CABLE = ITEMS.register("linking_cable",
            () -> new LinkingCableItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> TV_REMOTE = ITEMS.register("tv_remote",
            () -> new RemoteControlItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> CPU_2CORE = ITEMS.register("cpu_2core",
            () -> new PcPartItem(new Item.Properties().stacksTo(16), PcPartItem.PartType.CPU, 2));
    public static final DeferredItem<Item> CPU_4CORE = ITEMS.register("cpu_4core",
            () -> new PcPartItem(new Item.Properties().stacksTo(16), PcPartItem.PartType.CPU, 4));
    public static final DeferredItem<Item> CPU_8CORE = ITEMS.register("cpu_8core",
            () -> new PcPartItem(new Item.Properties().stacksTo(16), PcPartItem.PartType.CPU, 8));

    public static final DeferredItem<Item> RAM_2GB = ITEMS.register("ram_2gb",
            () -> new PcPartItem(new Item.Properties().stacksTo(16), PcPartItem.PartType.RAM, 2048));
    public static final DeferredItem<Item> RAM_4GB = ITEMS.register("ram_4gb",
            () -> new PcPartItem(new Item.Properties().stacksTo(16), PcPartItem.PartType.RAM, 4096));
    public static final DeferredItem<Item> RAM_8GB = ITEMS.register("ram_8gb",
            () -> new PcPartItem(new Item.Properties().stacksTo(16), PcPartItem.PartType.RAM, 8192));

    public static final DeferredItem<Item> GPU_STANDARD = ITEMS.register("gpu_standard",
            () -> new PcPartItem(new Item.Properties().stacksTo(16), PcPartItem.PartType.GPU, 128));

    public static final DeferredItem<Item> HARD_DRIVE = ITEMS.register("hard_drive",
            () -> new PcPartItem(new Item.Properties().stacksTo(1), PcPartItem.PartType.HARD_DRIVE, 20));

    public static final DeferredItem<Item> ISO_DISC = ITEMS.register("iso_disc",
            () -> new PcPartItem(new Item.Properties().stacksTo(1), PcPartItem.PartType.ISO_DISC, 0));

    private McvmItems() {
    }
}
