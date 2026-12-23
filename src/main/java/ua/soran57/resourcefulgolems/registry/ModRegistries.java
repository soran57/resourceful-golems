package ua.soran57.resourcefulgolems.registry;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import ua.soran57.resourcefulgolems.ResourcefulGolems;
import ua.soran57.resourcefulgolems.depot.DepotTier;
import ua.soran57.resourcefulgolems.depot.DepotUpgrade;
import ua.soran57.resourcefulgolems.depot.DepotUpgradeItem;
import ua.soran57.resourcefulgolems.depot.GolemDepotBlock;
import ua.soran57.resourcefulgolems.depot.GolemDepotBlockEntity;
import ua.soran57.resourcefulgolems.depot.GolemDepotMenu;
import ua.soran57.resourcefulgolems.energy.EnergyCellBlock;
import ua.soran57.resourcefulgolems.energy.EnergyCellBlockEntity;
import ua.soran57.resourcefulgolems.energy.EnergyCellMenu;
import ua.soran57.resourcefulgolems.energy.EnergyConduitBlock;
import ua.soran57.resourcefulgolems.energy.EnergyNetwork;
import ua.soran57.resourcefulgolems.energy.GolemGeneratorBlock;
import ua.soran57.resourcefulgolems.energy.GolemGeneratorBlockEntity;
import ua.soran57.resourcefulgolems.energy.GolemGeneratorMenu;
import ua.soran57.resourcefulgolems.golemforge.AutoForgeBlock;
import ua.soran57.resourcefulgolems.golemforge.AutoForgeBlockEntity;
import ua.soran57.resourcefulgolems.golemforge.AutoForgeMenu;
import ua.soran57.resourcefulgolems.golemforge.GolemForgeBlock;
import ua.soran57.resourcefulgolems.golemforge.GolemForgeBlockEntity;
import ua.soran57.resourcefulgolems.foundry.FoundryCasingBlock;
import ua.soran57.resourcefulgolems.foundry.FoundryControllerBlock;
import ua.soran57.resourcefulgolems.foundry.FoundryControllerBlockEntity;
import ua.soran57.resourcefulgolems.foundry.FoundryMenu;
import ua.soran57.resourcefulgolems.golem.GolemStatueItem;
import ua.soran57.resourcefulgolems.golem.data.GolemTrait;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;
import ua.soran57.resourcefulgolems.guild.GolemGuildBlock;
import ua.soran57.resourcefulgolems.guild.GolemGuildBlockEntity;
import ua.soran57.resourcefulgolems.guild.GolemGuildMenu;
import ua.soran57.resourcefulgolems.item.GolemCapsuleItem;
import ua.soran57.resourcefulgolems.item.GolemCodexItem;
import ua.soran57.resourcefulgolems.item.GolemGreaseItem;
import ua.soran57.resourcefulgolems.item.GolemScannerItem;
import ua.soran57.resourcefulgolems.item.GolemWrenchItem;
import ua.soran57.resourcefulgolems.machine.StructurePartBlock;
import ua.soran57.resourcefulgolems.smelter.GolemSmelterBlock;
import ua.soran57.resourcefulgolems.smelter.GolemSmelterBlockEntity;
import ua.soran57.resourcefulgolems.smelter.GolemSmelterMenu;
import ua.soran57.resourcefulgolems.smelter.SlagProcessorBlock;
import ua.soran57.resourcefulgolems.smelter.SlagProcessorBlockEntity;
import ua.soran57.resourcefulgolems.smelter.SlagProcessorMenu;
import ua.soran57.resourcefulgolems.vault.ShardVaultBlock;
import ua.soran57.resourcefulgolems.vault.ShardVaultBlockEntity;
import ua.soran57.resourcefulgolems.vault.ShardVaultItem;
import ua.soran57.resourcefulgolems.vault.ShardVaultMenu;
import ua.soran57.resourcefulgolems.vault.VaultContents;

public final class ModRegistries {
    private static final String MODID = ResourcefulGolems.MODID;

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MODID);

    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);

    public static final Supplier<DataComponentType<VaultContents>> VAULT_CONTENTS = COMPONENTS.registerComponentType("vault_contents",
            builder -> builder.persistent(VaultContents.CODEC).networkSynchronized(VaultContents.STREAM_CODEC).cacheEncoding());

    public static final Supplier<DataComponentType<GolemTrait>> GREASE_ADDITIVE = COMPONENTS.registerComponentType("grease_additive",
            builder -> builder.persistent(GolemTrait.CODEC).networkSynchronized(GolemTrait.STREAM_CODEC));

    public static final Supplier<AttachmentType<EnergyNetwork.Index>> ENERGY_NETWORKS = ATTACHMENTS.register("energy_networks",
            () -> AttachmentType.builder(EnergyNetwork.Index::new).build());

    public static final DeferredHolder<EntityType<?>, EntityType<ResourceGolem>> RESOURCE_GOLEM = ENTITIES.registerEntityType(
            "resource_golem", ResourceGolem::new, MobCategory.MISC,
            builder -> builder.sized(0.49F, 0.98F).eyeHeight(0.8125F).clientTrackingRange(10));

    public static final DeferredBlock<GolemDepotBlock> GOLEM_DEPOT = BLOCKS.registerBlock(
            "golem_depot", p -> new GolemDepotBlock(p, DepotTier.COPPER),
            p -> p.mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> GOLEM_DEPOT_ITEM = ITEMS.registerSimpleBlockItem(GOLEM_DEPOT);

    public static final DeferredBlock<GolemDepotBlock> IRON_GOLEM_DEPOT = BLOCKS.registerBlock(
            "iron_golem_depot", p -> new GolemDepotBlock(p, DepotTier.IRON),
            p -> p.mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.IRON).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> IRON_GOLEM_DEPOT_ITEM = ITEMS.registerSimpleBlockItem(IRON_GOLEM_DEPOT);

    public static final DeferredBlock<GolemDepotBlock> GOLD_GOLEM_DEPOT = BLOCKS.registerBlock(
            "gold_golem_depot", p -> new GolemDepotBlock(p, DepotTier.GOLD),
            p -> p.mapColor(MapColor.GOLD).strength(3.5F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> GOLD_GOLEM_DEPOT_ITEM = ITEMS.registerSimpleBlockItem(GOLD_GOLEM_DEPOT);

    public static final DeferredBlock<GolemDepotBlock> DIAMOND_GOLEM_DEPOT = BLOCKS.registerBlock(
            "diamond_golem_depot", p -> new GolemDepotBlock(p, DepotTier.DIAMOND),
            p -> p.mapColor(MapColor.DIAMOND).strength(4.5F, 8.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> DIAMOND_GOLEM_DEPOT_ITEM = ITEMS.registerSimpleBlockItem(DIAMOND_GOLEM_DEPOT);

    public static final DeferredBlock<GolemForgeBlock> GOLEM_FORGE = BLOCKS.registerBlock(
            "golem_forge", GolemForgeBlock::new,
            p -> p.mapColor(MapColor.COLOR_ORANGE).strength(3.5F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> GOLEM_FORGE_ITEM = ITEMS.registerSimpleBlockItem(GOLEM_FORGE);

    public static final DeferredBlock<AutoForgeBlock> AUTO_FORGE = BLOCKS.registerBlock(
            "auto_forge", AutoForgeBlock::new,
            p -> p.mapColor(MapColor.COLOR_ORANGE).strength(4.0F, 8.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(AutoForgeBlock.LIT) ? 7 : 0));
    public static final DeferredItem<BlockItem> AUTO_FORGE_ITEM = ITEMS.registerSimpleBlockItem(AUTO_FORGE);

    public static final DeferredBlock<GolemGeneratorBlock> GOLEM_GENERATOR = BLOCKS.registerBlock(
            "golem_generator", GolemGeneratorBlock::new,
            p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(3.5F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(GolemGeneratorBlock.LIT) ? 13 : 0));
    public static final DeferredItem<BlockItem> GOLEM_GENERATOR_ITEM = ITEMS.registerSimpleBlockItem(GOLEM_GENERATOR);

    public static final DeferredBlock<EnergyConduitBlock> ENERGY_CONDUIT = BLOCKS.registerBlock(
            "energy_conduit", EnergyConduitBlock::new,
            p -> p.mapColor(MapColor.COLOR_ORANGE).strength(1.5F, 3.0F).sound(SoundType.COPPER).noOcclusion());
    public static final DeferredItem<BlockItem> ENERGY_CONDUIT_ITEM = ITEMS.registerSimpleBlockItem(ENERGY_CONDUIT);

    public static final DeferredBlock<EnergyCellBlock> ENERGY_CELL = BLOCKS.registerBlock(
            "energy_cell", EnergyCellBlock::new,
            p -> p.mapColor(MapColor.TERRACOTTA_CYAN).strength(4.0F, 8.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(EnergyCellBlock.CHARGE) * 3));
    public static final DeferredItem<BlockItem> ENERGY_CELL_ITEM = ITEMS.registerSimpleBlockItem(ENERGY_CELL);

    public static final DeferredBlock<GolemSmelterBlock> GOLEM_SMELTER = BLOCKS.registerBlock(
            "golem_smelter", GolemSmelterBlock::new,
            p -> p.mapColor(MapColor.COLOR_ORANGE).strength(3.5F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(GolemSmelterBlock.LIT) ? 12 : 0));
    public static final DeferredItem<BlockItem> GOLEM_SMELTER_ITEM = ITEMS.registerSimpleBlockItem(GOLEM_SMELTER);

    public static final DeferredBlock<SlagProcessorBlock> SLAG_PROCESSOR = BLOCKS.registerBlock(
            "slag_processor", SlagProcessorBlock::new,
            p -> p.mapColor(MapColor.STONE).strength(3.5F, 6.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(SlagProcessorBlock.LIT) ? 7 : 0));
    public static final DeferredItem<BlockItem> SLAG_PROCESSOR_ITEM = ITEMS.registerSimpleBlockItem(SLAG_PROCESSOR);

    public static final DeferredBlock<ShardVaultBlock> SHARD_VAULT = BLOCKS.registerBlock(
            "shard_vault", ShardVaultBlock::new,
            p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(3.5F, 1200.0F).sound(SoundType.COPPER));
    public static final DeferredItem<ShardVaultItem> SHARD_VAULT_ITEM = ITEMS.registerItem(
            "shard_vault", p -> new ShardVaultItem(SHARD_VAULT.get(), p), Item.Properties::useBlockDescriptionPrefix);

    public static final DeferredBlock<FoundryCasingBlock> FOUNDRY_CASING = BLOCKS.registerBlock(
            "foundry_casing", FoundryCasingBlock::new,
            p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(4.0F, 9.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> FOUNDRY_CASING_ITEM = ITEMS.registerSimpleBlockItem(FOUNDRY_CASING);

    public static final DeferredBlock<StructurePartBlock> STRUCTURE_PART = BLOCKS.registerBlock(
            "structure_part", StructurePartBlock::new,
            p -> p.mapColor(MapColor.DEEPSLATE).strength(3.0F, 9.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops()
                    .noOcclusion().noLootTable().isSuffocating((state, level, pos) -> false)
//? if >=26.3 {
                    .isViewBlocking((state, level, pos, box) -> false)
                    .pushReaction(PushReaction.IMMOVEABLE)
//?} else {
                    /*.isViewBlocking((state, level, pos) -> false)
                    .pushReaction(PushReaction.BLOCK)
*///?}
                    .lightLevel(state -> StructurePartBlock.cell(state).isLava() ? 15 : 0));

    public static final DeferredBlock<FoundryControllerBlock> FOUNDRY_CONTROLLER = BLOCKS.registerBlock(
            "foundry_controller", FoundryControllerBlock::new,
            p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(4.0F, 9.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(FoundryControllerBlock.LIT) ? 14 : state.getValue(FoundryControllerBlock.FORMED) ? 8 : 0));
    public static final DeferredItem<BlockItem> FOUNDRY_CONTROLLER_ITEM = ITEMS.registerSimpleBlockItem(FOUNDRY_CONTROLLER);

    public static final DeferredBlock<GolemGuildBlock> GOLEM_GUILD_CONTROLLER = BLOCKS.registerBlock(
            "golem_guild_controller", GolemGuildBlock::new,
            p -> p.mapColor(MapColor.GOLD).strength(4.5F, 10.0F).sound(SoundType.COPPER).requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(GolemGuildBlock.LIT) ? 12 : state.getValue(GolemGuildBlock.FORMED) ? 7 : 0));
    public static final DeferredItem<BlockItem> GOLEM_GUILD_CONTROLLER_ITEM = ITEMS.registerSimpleBlockItem(GOLEM_GUILD_CONTROLLER);

    public static final DeferredBlock<Block> SLAG_BRICKS = BLOCKS.registerSimpleBlock(
            "slag_bricks",
            p -> p.mapColor(MapColor.TERRACOTTA_BROWN).strength(3.0F, 8.0F).sound(SoundType.DEEPSLATE_BRICKS).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> SLAG_BRICKS_ITEM = ITEMS.registerSimpleBlockItem(SLAG_BRICKS);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GolemDepotBlockEntity>> GOLEM_DEPOT_BE = BLOCK_ENTITIES.register(
            "golem_depot", () -> new BlockEntityType<>(GolemDepotBlockEntity::new,
                    GOLEM_DEPOT.get(), IRON_GOLEM_DEPOT.get(), GOLD_GOLEM_DEPOT.get(), DIAMOND_GOLEM_DEPOT.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GolemForgeBlockEntity>> GOLEM_FORGE_BE = BLOCK_ENTITIES.register(
            "golem_forge", () -> new BlockEntityType<>(GolemForgeBlockEntity::new, GOLEM_FORGE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AutoForgeBlockEntity>> AUTO_FORGE_BE = BLOCK_ENTITIES.register(
            "auto_forge", () -> new BlockEntityType<>(AutoForgeBlockEntity::new, AUTO_FORGE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GolemGeneratorBlockEntity>> GOLEM_GENERATOR_BE = BLOCK_ENTITIES.register(
            "golem_generator", () -> new BlockEntityType<>(GolemGeneratorBlockEntity::new, GOLEM_GENERATOR.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergyCellBlockEntity>> ENERGY_CELL_BE = BLOCK_ENTITIES.register(
            "energy_cell", () -> new BlockEntityType<>(EnergyCellBlockEntity::new, ENERGY_CELL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GolemSmelterBlockEntity>> GOLEM_SMELTER_BE = BLOCK_ENTITIES.register(
            "golem_smelter", () -> new BlockEntityType<>(GolemSmelterBlockEntity::new, GOLEM_SMELTER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SlagProcessorBlockEntity>> SLAG_PROCESSOR_BE = BLOCK_ENTITIES.register(
            "slag_processor", () -> new BlockEntityType<>(SlagProcessorBlockEntity::new, SLAG_PROCESSOR.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShardVaultBlockEntity>> SHARD_VAULT_BE = BLOCK_ENTITIES.register(
            "shard_vault", () -> new BlockEntityType<>(ShardVaultBlockEntity::new, SHARD_VAULT.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FoundryControllerBlockEntity>> FOUNDRY_CONTROLLER_BE = BLOCK_ENTITIES.register(
            "foundry_controller", () -> new BlockEntityType<>(FoundryControllerBlockEntity::new, FOUNDRY_CONTROLLER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GolemGuildBlockEntity>> GOLEM_GUILD_BE = BLOCK_ENTITIES.register(
            "golem_guild_controller", () -> new BlockEntityType<>(GolemGuildBlockEntity::new, GOLEM_GUILD_CONTROLLER.get()));

    public static final DeferredHolder<MenuType<?>, MenuType<GolemDepotMenu>> GOLEM_DEPOT_MENU = MENUS.register(
            "golem_depot", () -> new MenuType<>(GolemDepotMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<GolemGeneratorMenu>> GOLEM_GENERATOR_MENU = MENUS.register(
            "golem_generator", () -> new MenuType<>(GolemGeneratorMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<EnergyCellMenu>> ENERGY_CELL_MENU = MENUS.register(
            "energy_cell", () -> new MenuType<>(EnergyCellMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<GolemSmelterMenu>> GOLEM_SMELTER_MENU = MENUS.register(
            "golem_smelter", () -> new MenuType<>(GolemSmelterMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<SlagProcessorMenu>> SLAG_PROCESSOR_MENU = MENUS.register(
            "slag_processor", () -> new MenuType<>(SlagProcessorMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<AutoForgeMenu>> AUTO_FORGE_MENU = MENUS.register(
            "auto_forge", () -> new MenuType<>(AutoForgeMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<ShardVaultMenu>> SHARD_VAULT_MENU = MENUS.register(
            "shard_vault", () -> new MenuType<>(ShardVaultMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<FoundryMenu>> FOUNDRY_MENU = MENUS.register(
            "foundry_controller", () -> new MenuType<>(FoundryMenu::new, FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<MenuType<?>, MenuType<GolemGuildMenu>> GOLEM_GUILD_MENU = MENUS.register(
            "golem_guild_controller", () -> new MenuType<>(GolemGuildMenu::new, FeatureFlags.VANILLA_SET));

    public static final DeferredItem<Item> COPPER_GEAR = ITEMS.registerSimpleItem("copper_gear");
    public static final DeferredItem<Item> GOLEM_HEART = ITEMS.registerSimpleItem("golem_heart");
    public static final DeferredItem<Item> GOLEM_SLAG = ITEMS.registerSimpleItem("golem_slag");
    public static final DeferredItem<GolemScannerItem> GOLEM_SCANNER = ITEMS.registerItem("golem_scanner", GolemScannerItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<GolemCodexItem> GOLEM_CODEX = ITEMS.registerItem("golem_codex", GolemCodexItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<GolemCapsuleItem> GOLEM_CAPSULE = ITEMS.registerItem("golem_capsule", GolemCapsuleItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<GolemWrenchItem> GOLEM_WRENCH = ITEMS.registerItem("golem_wrench", GolemWrenchItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<GolemGreaseItem> GOLEM_GREASE = ITEMS.registerItem("golem_grease", GolemGreaseItem::new);

    public static final Map<DepotUpgrade, DeferredItem<DepotUpgradeItem>> UPGRADES = new EnumMap<>(DepotUpgrade.class);
    public static final Map<GolemType, DeferredItem<GolemStatueItem>> STATUES = new LinkedHashMap<>();
    public static final Map<GolemType, DeferredItem<Item>> SHARDS = new LinkedHashMap<>();
    public static final Map<GolemType, DeferredBlock<Block>> SHARD_BLOCKS = new LinkedHashMap<>();
    public static final Map<GolemType, DeferredItem<BlockItem>> SHARD_BLOCK_ITEMS = new LinkedHashMap<>();

    static {
        for (GolemType type : GolemType.values()) {
            Rarity rarity = switch (type.tier()) {
                case 1, 2 -> Rarity.COMMON;
                case 3 -> Rarity.UNCOMMON;
                default -> Rarity.RARE;
            };
            STATUES.put(type, ITEMS.registerItem(type.id() + "_statue", p -> new GolemStatueItem(p, type), p -> p.stacksTo(16).rarity(rarity)));
            ITEMS.addAlias(Identifier.fromNamespaceAndPath(ResourcefulGolems.MODID, type.id() + "_core"),
                    Identifier.fromNamespaceAndPath(ResourcefulGolems.MODID, type.id() + "_statue"));
            SHARDS.put(type, ITEMS.registerSimpleItem(type.id() + "_shard"));
            DeferredBlock<Block> sb = BLOCKS.registerSimpleBlock(
                    type.id() + "_shard_block",
                    p -> p.mapColor(MapColor.METAL).strength(2.5F, 4.0F).sound(SoundType.AMETHYST).requiresCorrectToolForDrops());
            SHARD_BLOCKS.put(type, sb);
            SHARD_BLOCK_ITEMS.put(type, ITEMS.registerSimpleBlockItem(sb));
        }
        for (DepotUpgrade upgrade : DepotUpgrade.values()) {
            UPGRADES.put(upgrade, ITEMS.registerItem(upgrade.id() + "_upgrade", p -> new DepotUpgradeItem(p, upgrade), p -> p.stacksTo(16)));
        }
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.resourcefulgolems"))
            .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
            .icon(() -> STATUES.get(GolemType.IRON).get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(GOLEM_DEPOT_ITEM.get());
                output.accept(IRON_GOLEM_DEPOT_ITEM.get());
                output.accept(GOLD_GOLEM_DEPOT_ITEM.get());
                output.accept(DIAMOND_GOLEM_DEPOT_ITEM.get());
                output.accept(GOLEM_FORGE_ITEM.get());
                output.accept(AUTO_FORGE_ITEM.get());
                output.accept(GOLEM_GENERATOR_ITEM.get());
                output.accept(ENERGY_CELL_ITEM.get());
                output.accept(ENERGY_CONDUIT_ITEM.get());
                output.accept(GOLEM_SMELTER_ITEM.get());
                output.accept(SLAG_PROCESSOR_ITEM.get());
                output.accept(SHARD_VAULT_ITEM.get());
                output.accept(FOUNDRY_CASING_ITEM.get());
                output.accept(FOUNDRY_CONTROLLER_ITEM.get());
                output.accept(GOLEM_GUILD_CONTROLLER_ITEM.get());
                output.accept(SLAG_BRICKS_ITEM.get());
                output.accept(GOLEM_CAPSULE.get());
                output.accept(GOLEM_WRENCH.get());
                output.accept(GOLEM_SCANNER.get());
                output.accept(GOLEM_CODEX.get());
                output.accept(GOLEM_GREASE.get());
                Arrays.stream(GolemTrait.values()).filter(trait -> Arrays.stream(GolemType.values()).anyMatch(type -> type.additive() == trait && type.isAvailable()))
                        .forEach(trait -> output.accept(GolemGreaseItem.with(trait)));
                output.accept(COPPER_GEAR.get());
                output.accept(GOLEM_HEART.get());
                output.accept(GOLEM_SLAG.get());
                for (DepotUpgrade upgrade : DepotUpgrade.values()) {
                    output.accept(UPGRADES.get(upgrade).get());
                }
                for (GolemType type : GolemType.available()) {
                    output.accept(STATUES.get(type).get());
                }
                for (GolemType type : GolemType.available()) {
                    output.accept(SHARDS.get(type).get());
                }
                for (GolemType type : GolemType.available()) {
                    output.accept(SHARD_BLOCK_ITEMS.get(type).get());
                }
            }).build());

    private ModRegistries() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        TABS.register(modBus);
        ATTACHMENTS.register(modBus);
        COMPONENTS.register(modBus);
    }
}
