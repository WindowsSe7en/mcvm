package com.mcvm.mcvm.vm;

public enum VmBackendType {
    VIRTUALBOX("VirtualBox"),
    VMWARE("VMware");

    private final String displayName;

    VmBackendType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public VmBackendType next() {
        VmBackendType[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
