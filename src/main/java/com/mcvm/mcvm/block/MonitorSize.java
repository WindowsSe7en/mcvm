package com.mcvm.mcvm.block;

public enum MonitorSize {
    STANDARD(0.4375f, 0.1875f, -0.3125f, 0.068),
    WIDE(0.875f, 0.6875f, -0.3125f, 0.068),
    LARGE(1.4375f, 1.25f, -0.375f, 0.068);

    private final float halfWidth;
    private final float top;
    private final float bottom;
    private final double frontZ;

    MonitorSize(float halfWidth, float top, float bottom, double frontZ) {
        this.halfWidth = halfWidth;
        this.top = top;
        this.bottom = bottom;
        this.frontZ = frontZ;
    }

    public float getHalfWidth() {
        return halfWidth;
    }

    public float getTop() {
        return top;
    }

    public float getBottom() {
        return bottom;
    }

    public double getFrontZ() {
        return frontZ;
    }
}
