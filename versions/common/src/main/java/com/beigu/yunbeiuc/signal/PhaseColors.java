package com.beigu.yunbeiuc.signal;



public final class PhaseColors {

    public static final int RELEASED = 0xFF2FD899;
    public static final int WARNING = 0xFFFEB300;
    public static final int HELD = 0xFFF03535;
    public static final int UNKNOWN = 0xFFE0E0E0;

    private PhaseColors() {
    }

    public static float red(int argb) {
        return ((argb >> 16) & 0xFF) / 255.0f;
    }

    public static float green(int argb) {
        return ((argb >> 8) & 0xFF) / 255.0f;
    }

    public static float blue(int argb) {
        return (argb & 0xFF) / 255.0f;
    }
}
