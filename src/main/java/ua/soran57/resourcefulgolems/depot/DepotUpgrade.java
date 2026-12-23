package ua.soran57.resourcefulgolems.depot;

import net.minecraft.world.item.Item;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public enum DepotUpgrade {
    SPEED("speed", 4),
    YIELD("yield", 4),
    CAPACITY("capacity", 4),
    COOLANT("coolant", 2),
    EFFICIENCY("efficiency", 4),
    LUBRICATOR("lubricator", 1);

    public static final double SPEED_FACTOR = 0.8;
    public static final double EFFICIENCY_FACTOR = 0.8;
    public static final float YIELD_CHANCE = 0.25F;
    public static final double FORGE_CHANCE_BONUS = 0.05;

    private final String id;
    private final int maxCount;

    DepotUpgrade(String id, int maxCount) {
        this.id = id;
        this.maxCount = maxCount;
    }

    public String id() {
        return this.id;
    }

    public int maxCount() {
        return this.maxCount;
    }

    public Item item() {
        return ModRegistries.UPGRADES.get(this).get();
    }

    public static int adjustedFe(int baseFe, int efficiencyCount) {
        if (baseFe <= 0 || efficiencyCount <= 0) return baseFe;
        return Math.max(1, (int) Math.round(baseFe * Math.pow(EFFICIENCY_FACTOR, Math.min(4, efficiencyCount))));
    }
}
