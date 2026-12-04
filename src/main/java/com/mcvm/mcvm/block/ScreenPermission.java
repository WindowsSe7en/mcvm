package com.mcvm.mcvm.block;

public enum ScreenPermission {
    OWNER_ONLY("Owner Only"),
    TRUSTED_FRIENDS("Trusted Friends"),
    EVERYONE("Everyone");

    private final String label;

    ScreenPermission(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public ScreenPermission next() {
        ScreenPermission[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
