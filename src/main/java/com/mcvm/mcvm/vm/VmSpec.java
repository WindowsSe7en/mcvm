package com.mcvm.mcvm.vm;

import java.nio.file.Path;

public record VmSpec(
        String vmId,
        VmBackendType backendType,
        int ramMb,
        int cpuCores,
        int vramMb,
        int diskSizeGb,
        String diskId,
        Path isoPath,
        boolean audioEnabled,
        String networkMode,
        String importedVmRef,
        String guestOsPreset,
        boolean accel3d
) {
}
