package ua.soran57.resourcefulgolems.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

public enum RedstoneMode {
    IGNORED("ignored"),
    NEEDS_SIGNAL("needs_signal"),
    STOPS_ON_SIGNAL("stops_on_signal");

    private static final RedstoneMode[] VALUES = values();

    private final String id;

    RedstoneMode(String id) {
        this.id = id;
    }

    public boolean allowsWork(Level level, BlockPos pos) {
        return this == IGNORED || level.hasNeighborSignal(pos) == (this == NEEDS_SIGNAL);
    }

    public RedstoneMode next() {
        return VALUES[(this.ordinal() + 1) % VALUES.length];
    }

    public Component label() {
        return Component.translatable("gui.resourcefulgolems.redstone." + this.id);
    }

    public static RedstoneMode byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : IGNORED;
    }
}
