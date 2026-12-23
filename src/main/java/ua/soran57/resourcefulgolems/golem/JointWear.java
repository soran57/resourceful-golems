package ua.soran57.resourcefulgolems.golem;

import java.util.Locale;

import net.minecraft.network.chat.Component;

public enum JointWear {
    FRESH(1.0),
    WORN(1.1),
    STIFF(1.25),
    SEIZED(1.45);

    private static final JointWear[] VALUES = values();
    private final double shiftFactor;

    JointWear(double shiftFactor) {
        this.shiftFactor = shiftFactor;
    }

    public double shiftFactor() { return this.shiftFactor; }
    public String id() { return this.name().toLowerCase(Locale.ROOT); }
    public JointWear next() { return byOrdinal(this.ordinal() + 1); }
    public Component describe() { return Component.translatable("wear.resourcefulgolems." + this.id()); }

    public static JointWear byOrdinal(int ordinal) { return VALUES[Math.clamp(ordinal, 0, VALUES.length - 1)]; }
}
