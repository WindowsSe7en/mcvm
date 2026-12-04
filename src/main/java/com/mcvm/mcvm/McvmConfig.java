package com.mcvm.mcvm;

import com.mcvm.mcvm.vm.VmBackendType;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class McvmConfig {
    public static final ModConfigSpec CLIENT_SPEC;
    public static final ClientConfig CLIENT;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        CLIENT = new ClientConfig(builder);
        CLIENT_SPEC = builder.build();
    }

    public static final class ClientConfig {
        public final ModConfigSpec.BooleanValue oobeCompleted;
        public final ModConfigSpec.EnumValue<VmBackendType> defaultBackend;
        public final ModConfigSpec.ConfigValue<String> virtualBoxPath;
        public final ModConfigSpec.ConfigValue<String> vmwarePath;
        public final ModConfigSpec.IntValue frameRateLimit;
        public final ModConfigSpec.BooleanValue freeOrderingInSurvival;
        public final ModConfigSpec.ConfigValue<String> uiAccentColor;

        ClientConfig(ModConfigSpec.Builder builder) {
            builder.push("setup");
            oobeCompleted = builder
                    .comment("Whether the first-time MCVM Setup Wizard (OOBE) has been completed.")
                    .define("oobeCompleted", false);
            defaultBackend = builder
                    .comment("Default hypervisor backend selected in setup.")
                    .defineEnum("defaultBackend", VmBackendType.VIRTUALBOX);
            builder.pop();

            builder.push("vm_backends");
            virtualBoxPath = builder
                    .comment("Optional path to VBoxManage executable. Leave empty for auto-detection.")
                    .define("virtualBoxPath", "");
            vmwarePath = builder
                    .comment("Optional path to vmrun executable (VMware Workstation/Player). Leave empty for auto-detection.")
                    .define("vmwarePath", "");
            frameRateLimit = builder
                    .comment("Target frame capture rate (FPS) for VM screens. Lower values reduce CPU usage.")
                    .defineInRange("frameRateLimit", 15, 2, 30);
            builder.pop();

            builder.push("gameplay");
            freeOrderingInSurvival = builder
                    .comment("If true, items in the Ordering Tablet cost nothing even in Survival mode.")
                    .define("freeOrderingInSurvival", false);
            uiAccentColor = builder
                    .comment("UI accent color theme: CYAN, EMERALD, VIOLET, AMBER, or ROSE.")
                    .define("uiAccentColor", "CYAN");
            builder.pop();
        }
    }

    private McvmConfig() {
    }
}
