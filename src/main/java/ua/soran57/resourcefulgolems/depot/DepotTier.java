package ua.soran57.resourcefulgolems.depot;

public enum DepotTier {
    COPPER("copper", 1, 3, 4, 1.0),
    IRON("iron", 2, 5, 6, 0.8),
    GOLD("gold", 3, 8, 8, 0.625),
    DIAMOND("diamond", 4, 12, 10, 0.5);

    private final String id;
    private final int level;
    private final int baseOccupants;
    private final int maxUpgrades;
    private final double workTimeFactor;

    DepotTier(String id, int level, int baseOccupants, int maxUpgrades, double workTimeFactor) {
        this.id = id;
        this.level = level;
        this.baseOccupants = baseOccupants;
        this.maxUpgrades = maxUpgrades;
        this.workTimeFactor = workTimeFactor;
    }

    public String id() { return this.id; }
    public int level() { return this.level; }
    public int baseOccupants() { return this.baseOccupants; }
    public int maxUpgrades() { return this.maxUpgrades; }
    public double workTimeFactor() { return this.workTimeFactor; }
}
