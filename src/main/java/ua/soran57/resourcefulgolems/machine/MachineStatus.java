package ua.soran57.resourcefulgolems.machine;

import net.minecraft.network.chat.Component;

public enum MachineStatus {
    IDLE("idle"),
    WORKING("working"),
    NO_POWER("no_power"),
    OUTPUT_FULL("output_full"),
    PAUSED("paused"),
    WRONG_PLACE("wrong_place"),
    NO_GOLEMS("no_golems"),
    INCOMPLETE("incomplete"),
    NEED_CATALYST("need_catalyst");

    private static final MachineStatus[] VALUES = values();

    private final String id;

    MachineStatus(String id) {
        this.id = id;
    }

    public boolean isProblem() {
        return this == NO_POWER || this == OUTPUT_FULL || this == WRONG_PLACE || this == INCOMPLETE || this == NEED_CATALYST;
    }

    public Component label() {
        return Component.translatable("gui.resourcefulgolems.status." + this.id);
    }

    public static MachineStatus byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : IDLE;
    }
}
