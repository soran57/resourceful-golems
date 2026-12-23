package ua.soran57.resourcefulgolems.machine;

import net.minecraft.network.chat.Component;

public enum SideMode {
    AUTO("auto"),
    INPUT("input"),
    OUTPUT("output"),
    BOTH("both"),
    CLOSED("closed");

    private static final SideMode[] VALUES = values();

    private final String id;

    SideMode(String id) {
        this.id = id;
    }

    public boolean allowsInput() {
        return this == AUTO || this == INPUT || this == BOTH;
    }

    public boolean allowsOutput() {
        return this == AUTO || this == OUTPUT || this == BOTH;
    }

    public SideMode next(boolean backwards) {
        return VALUES[(this.ordinal() + (backwards ? VALUES.length - 1 : 1)) % VALUES.length];
    }

    public Component label() {
        return Component.translatable("gui.resourcefulgolems.side_mode." + this.id);
    }

    public static SideMode byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : AUTO;
    }
}
