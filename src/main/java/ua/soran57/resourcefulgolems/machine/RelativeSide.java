package ua.soran57.resourcefulgolems.machine;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

public enum RelativeSide {
    FRONT("front"),
    BACK("back"),
    LEFT("left"),
    RIGHT("right"),
    TOP("top"),
    BOTTOM("bottom");

    public static final RelativeSide[] VALUES = values();

    private final String id;

    RelativeSide(String id) {
        this.id = id;
    }

    public static RelativeSide of(Direction facing, Direction side) {
        if (side == Direction.UP) return TOP;
        if (side == Direction.DOWN) return BOTTOM;
        if (side == facing) return FRONT;
        if (side == facing.getOpposite()) return BACK;
        return side == facing.getClockWise() ? LEFT : RIGHT;
    }

    public Component label() {
        return Component.translatable("gui.resourcefulgolems.side." + this.id);
    }
}
