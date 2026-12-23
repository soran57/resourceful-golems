package ua.soran57.resourcefulgolems;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue DEPOT_WORK_TICKS = BUILDER
            .comment("Base ticks a golem stays inside its depot to produce one shard (20 ticks = 1 second).")
            .defineInRange("depotWorkTicks", 800, 20, 72000);

    public static final ModConfigSpec.DoubleValue NO_SOURCE_PENALTY = BUILDER
            .comment("How much longer the shift of a golem is that came home without a shard from a source block.")
            .defineInRange("noSourcePenalty", 2.5, 1.0, 20.0);

    public static final ModConfigSpec.DoubleValue GUILD_WORK_TIME_MULTIPLIER = BUILDER
            .comment("How much longer a shift in the Guild Hall is than in a depot. Its golems need no sources and no care.")
            .defineInRange("guildWorkTimeMultiplier", 3.0, 0.1, 100.0);

    public static final ModConfigSpec.IntValue GOLEM_OUTSIDE_TICKS = BUILDER
            .comment("Maximum ticks a golem wanders outside before returning to its depot without a source block.")
            .defineInRange("golemOutsideTicks", 400, 20, 72000);

    public static final ModConfigSpec.IntValue FORGE_COOLDOWN_TICKS = BUILDER
            .comment("How long both golems rest after a Golem Forge attempt, in ticks.")
            .defineInRange("forgeCooldownTicks", 1200, 0, 720000);

    public static final ModConfigSpec.DoubleValue FORGE_CHANCE_MULTIPLIER = BUILDER
            .comment("Multiplies every Golem Forge / Auto-Forge success chance. 1.0 = normal.")
            .defineInRange("forgeChanceMultiplier", 1.0, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue FORGE_FAILURE_BONUS = BUILDER
            .comment("Extra chance after every failed fusion of the same recipe, until it works (0.05 = +5%).")
            .defineInRange("forgeFailureBonus", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.IntValue FORGE_CATALYST_LOST_FROM_TIER = BUILDER
            .comment("From this golem tier on, a failed fusion uses up the catalyst too. 1 = always, 5 = never.")
            .defineInRange("forgeCatalystLostFromTier", 3, 1, 5);

    public static final ModConfigSpec.BooleanValue GOLEMS_WEAR_OUT = BUILDER
            .comment("Whether the joints of golems wear out over time without grease, which makes their shifts longer.")
            .define("golemsWearOut", true);

    public static final ModConfigSpec.BooleanValue GOLEMS_PROTECTED_FROM_MONSTERS = BUILDER
            .comment("If true, resource golems take 75% less damage from hostile mobs so rare golems are hard to lose.")
            .define("golemsProtectedFromMonsters", true);

    public static final ModConfigSpec.BooleanValue ENABLE_BLOCK_MUTATIONS = BUILDER
            .comment("If true, golems carrying a shard back to their depot can mutate suitable blocks beneath them.")
            .define("enableBlockMutations", true);

    public static final ModConfigSpec.DoubleValue BLOCK_MUTATION_CHANCE = BUILDER
            .comment("Chance per block-mutation check while a golem carries a shard home (0.03 = 3%).")
            .defineInRange("blockMutationChance", 0.03, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue RARE_BLOCK_MUTATION_CHANCE = BUILDER
            .comment("The same for diamond, emerald and netherite golems (0.005 = 0.5%).")
            .defineInRange("rareBlockMutationChance", 0.005, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue LIGHTNING_ROD_SYNERGY = BUILDER
            .comment("If true, a Lightning Rod placed directly above a Depot or Guild Hall grants a supercharge boost during thunderstorms (and passive bonus).")
            .define("lightningRodSynergy", true);

    public static final ModConfigSpec.IntValue SOAK_TICKS = BUILDER
            .comment("Ticks a copper golem has to stand among the blocks of a resource to turn into its golem (24000 = one day).")
            .defineInRange("soakTicks", 24000, 100, 720000);

    public static final ModConfigSpec.DoubleValue WILD_GOLEM_CHANCE = BUILDER
            .comment("Chance every 30 seconds per player that a wild golem appears nearby, if there is none yet. 0 = no wild golems.")
            .defineInRange("wildGolemChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue TROPHY_CHANCE = BUILDER
            .comment("Chance that a boss with a golem of its own drops its statue.")
            .defineInRange("trophyChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue HIDE_UNDISCOVERED_CONDITIONS = BUILDER
            .comment("If true, the conditions of a mutation are shown as riddles until the player has come by its golem. Creative players see all.")
            .define("hideUndiscoveredConditions", true);

    public static final ModConfigSpec.IntValue GENERATOR_FE_PER_TICK = BUILDER
            .comment("FE generated per tick by the Copper Generator while burning fuel.")
            .defineInRange("generatorFePerTick", 40, 1, 10000);

    public static final ModConfigSpec.IntValue SMELTER_FE_PER_TICK = BUILDER
            .comment("FE consumed per tick by the Golem Smelter while active.")
            .defineInRange("smelterFePerTick", 20, 0, 10000);

    public static final ModConfigSpec.IntValue SLAG_PROCESSOR_FE_PER_TICK = BUILDER
            .comment("FE consumed per tick by the Slag Processor while active.")
            .defineInRange("slagProcessorFePerTick", 25, 0, 10000);

    public static final ModConfigSpec.IntValue AUTO_FORGE_FE_PER_TICK = BUILDER
            .comment("FE consumed per tick by the Auto Golem Forge while fusing.")
            .defineInRange("autoForgeFePerTick", 40, 0, 10000);

    public static final ModConfigSpec.IntValue FOUNDRY_FE_PER_TICK = BUILDER
            .comment("FE consumed per tick by the formed Golem Foundry while smelting.")
            .defineInRange("foundryFePerTick", 60, 0, 10000);

    public static final ModConfigSpec.IntValue GREAT_FOUNDRY_FE_PER_TICK = BUILDER
            .comment("FE consumed per tick by a foundry built as 5x5x5 while smelting.")
            .defineInRange("greatFoundryFePerTick", 240, 0, 10000);

    public static final ModConfigSpec.IntValue GUILD_FE_PER_GOLEM = BUILDER
            .comment("FE consumed per tick by every working golem of a Golem Guild Hall.")
            .defineInRange("guildFePerGolem", 10, 0, 1000);

    static final ModConfigSpec SPEC = BUILDER.build();
}
