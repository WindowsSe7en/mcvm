package com.mcvm.mcvm.registry;

import com.mcvm.mcvm.McvmMod;
import com.mcvm.mcvm.menu.PcCaseMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class McvmMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, McvmMod.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<PcCaseMenu>> PC_CASE_MENU =
            MENUS.register("pc_case_menu", () -> IMenuTypeExtension.create(PcCaseMenu::new));

    private McvmMenus() {
    }
}
