package com.mcvm.mcvm.vm;

public enum VmState {
    STOPPED("Stopped", 0xFF888888),
    STARTING("Starting...", 0xFFFFAA00),
    RUNNING("Running", 0xFF44DD55),
    PAUSED("Paused", 0xFF38BDF8),
    STOPPING("Stopping...", 0xFFFFAA00),
    ERROR("Error", 0xFFFF4444);

    private final String label;
    private final int color;

    VmState(String label, int color) {
        this.label = label;
        this.color = color;
    }

    public String getLabel() {
        return label;
    }

    public int getColor() {
        return color;
    }
}
