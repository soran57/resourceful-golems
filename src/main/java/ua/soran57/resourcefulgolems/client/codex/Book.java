package ua.soran57.resourcefulgolems.client.codex;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.Config;
import ua.soran57.resourcefulgolems.network.CodexRecipes;
import ua.soran57.resourcefulgolems.depot.DepotTier;
import ua.soran57.resourcefulgolems.depot.DepotUpgrade;
import ua.soran57.resourcefulgolems.energy.EnergyCellBlockEntity;
import ua.soran57.resourcefulgolems.energy.EnergyNetwork;
import ua.soran57.resourcefulgolems.energy.GolemGeneratorBlockEntity;
import ua.soran57.resourcefulgolems.golemforge.AutoForgeBlockEntity;
import ua.soran57.resourcefulgolems.golemforge.ForgeCondition;
import ua.soran57.resourcefulgolems.golemforge.ForgeRecipe;
import ua.soran57.resourcefulgolems.golemforge.GolemForgeBlock;
import ua.soran57.resourcefulgolems.golemforge.GolemForgeBlockEntity;
import ua.soran57.resourcefulgolems.foundry.FoundryControllerBlockEntity;
import ua.soran57.resourcefulgolems.golem.BlockMutation;
import ua.soran57.resourcefulgolems.golem.ai.GatherSourceGoal;
import ua.soran57.resourcefulgolems.golem.data.GolemTrait;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;
import ua.soran57.resourcefulgolems.guild.GolemGuildBlockEntity;
import ua.soran57.resourcefulgolems.item.GolemGreaseItem;
import ua.soran57.resourcefulgolems.machine.Blueprint;
import ua.soran57.resourcefulgolems.registry.ModRegistries;
import ua.soran57.resourcefulgolems.smelter.GolemSmelterBlockEntity;
import ua.soran57.resourcefulgolems.smelter.ShardSmelting;
import ua.soran57.resourcefulgolems.smelter.SlagProcessorBlockEntity;
import ua.soran57.resourcefulgolems.vault.ShardVaultBlockEntity;

final class Book {
    private static final String KEY = "codex.resourcefulgolems.";
    private static final int INTRO_HEIGHT = Page.HEIGHT - 20;

    record Entry(String id, String chapter, ItemStack icon, Component title, List<Page> pages, String searchText) {}

    record Chapter(String id, ItemStack icon, List<Entry> entries, List<Page> pages) {
        Component title() { return Component.translatable(KEY + "chapter." + this.id); }
    }

    private final CodexScreen screen;
    private final Font font;
    private final ContextMap recipeContext;
    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final Map<String, Chapter> chapters = new LinkedHashMap<>();
    private final Map<Item, String> about = new IdentityHashMap<>();
    private final List<Page> index;

    Book(CodexScreen screen, Font font, Level level) {
        this.screen = screen;
        this.font = font;
        this.recipeContext = SlotDisplayContext.fromLevel(level);
        this.start();
        this.golems();
        this.forging();
        this.machines();
        this.multiblocks();
        this.index = this.index();
    }

    List<Page> indexPages() { return this.index; }
    Collection<Chapter> chapters() { return this.chapters.values(); }
    @Nullable Chapter chapter(String id) { return this.chapters.get(id); }
    @Nullable Entry entry(String id) { return this.entries.get(id); }
    @Nullable String entryAbout(Item item) { return this.about.get(item); }

    List<Page> search(String query) {
        String[] words = query.toLowerCase(Locale.ROOT).trim().split("\\s+");
        List<PageBlock> found = new ArrayList<>();
        for (boolean inTitle : new boolean[] {true, false}) {
            for (Entry entry : this.entries.values()) {
                String title = entry.title.getString().toLowerCase(Locale.ROOT);
                if (containsAll(title, words) == inTitle && containsAll(title + ' ' + entry.searchText, words)) found.add(this.link(entry));
            }
        }
        if (found.isEmpty()) {
            Writer writer = new Writer();
            writer.lines(Component.translatable(KEY + "nothing_found"), PageCanvas.MUTED);
            found.addAll(writer.blocks);
        }
        found.addFirst(Blocks.Title.of(this.font, Component.translatable(KEY + "search_results")));
        return Page.fill(found);
    }

    private static boolean containsAll(String text, String[] words) {
        for (String word : words) {
            if (!text.contains(word)) return false;
        }
        return true;
    }

    private Blocks.Link link(Entry entry) {
        return new Blocks.Link(entry.icon, entry.title, 17, () -> this.screen.openEntry(entry.id));
    }

    private List<Page> index() {
        Writer left = new Writer();
        left.title(Component.translatable("item.resourcefulgolems.golem_codex"));
        left.block(new Blocks.Portrait(GolemType.COPPER, false));
        left.gap(4);
        left.text("intro");
        Writer right = new Writer();
        right.title(Component.translatable(KEY + "chapters"));
        for (Chapter chapter : this.chapters.values()) {
            right.block(new Blocks.Link(chapter.icon, chapter.title(), 24, () -> this.screen.openChapter(chapter.id)));
        }
        List<Page> pages = new ArrayList<>();
        pages.add(Page.fill(left.blocks, INTRO_HEIGHT).getFirst());
        pages.addAll(Page.fill(right.blocks));
        return List.copyOf(pages);
    }

    private void chapter(String id, ItemStack icon, @Nullable List<PageBlock> contents, Object... introArgs) {
        List<Entry> own = this.entries.values().stream().filter(entry -> entry.chapter.equals(id)).toList();
        Writer left = new Writer();
        left.title(Component.translatable(KEY + "chapter." + id));
        left.text("chapter." + id + ".text", introArgs);
        List<PageBlock> right = new ArrayList<>();
        if (contents != null) right.addAll(contents);
        else own.forEach(entry -> right.add(this.link(entry)));
        List<Page> pages = new ArrayList<>();
        pages.add(Page.fill(left.blocks, INTRO_HEIGHT).getFirst());
        pages.addAll(Page.fill(right));
        this.chapters.put(id, new Chapter(id, icon, own, List.copyOf(pages)));
    }

    private void start() {
        Writer w = new Writer();
        w.text("parts.1");
        w.recipes(ModRegistries.COPPER_GEAR.get());
        w.text("parts.2");
        w.recipes(ModRegistries.GOLEM_HEART.get());
        this.entry("parts", "start", new ItemStack(ModRegistries.GOLEM_HEART.get()), null, w,
                ModRegistries.COPPER_GEAR.get(), ModRegistries.GOLEM_HEART.get());

        w = new Writer();
        w.text("first_golem.1");
        w.text("first_golem.2");
        w.text("first_golem.3");
        w.text("first_golem.4");
        w.label("starter_golems");
        for (GolemType type : GolemType.available()) {
            if (type.isStarter()) w.itemText(new ItemStack(type.statue()), ForgeCondition.join(type.origin().lines()));
        }
        this.entry("first_golem", "start", new ItemStack(Items.CARVED_PUMPKIN), null, w);

        w = new Writer();
        w.text("depot.1", ResourceGolem.DEPOT_SEARCH_RADIUS, seconds(Config.DEPOT_WORK_TICKS.getAsInt()));
        w.text("depot.2", GatherSourceGoal.SEARCH_RADIUS);
        w.text("depot.3");
        if (Config.LIGHTNING_ROD_SYNERGY.getAsBoolean()) w.text("depot.4");
        w.recipes(ModRegistries.GOLEM_DEPOT.get());
        w.label("better_depots");
        for (DepotTier tier : DepotTier.values()) {
            Item item = depot(tier);
            long shorter = Math.round((1 - tier.workTimeFactor()) * 100);
            w.itemText(new ItemStack(item), shorter > 0
                    ? Component.translatable(KEY + "depot_tier", tier.baseOccupants(), tier.maxUpgrades(), shorter)
                    : Component.translatable(KEY + "depot_tier_first", tier.baseOccupants(), tier.maxUpgrades()));
            if (tier != DepotTier.COPPER) w.recipes(item);
        }
        this.entry("depot", "start", new ItemStack(ModRegistries.GOLEM_DEPOT.get()), null, w,
                depot(DepotTier.COPPER), depot(DepotTier.IRON), depot(DepotTier.GOLD), depot(DepotTier.DIAMOND));

        w = new Writer();
        w.text("shards.1");
        w.processing(GolemType.IRON);
        w.text("shards.2");
        w.items(List.of(new ItemStack(GolemType.IRON.shard(), 9), new ItemStack(GolemType.IRON.shardBlock())));
        this.entry("shards", "start", new ItemStack(GolemType.IRON.shard()), null, w);

        w = new Writer();
        if (Config.GOLEMS_WEAR_OUT.getAsBoolean()) {
            w.text("care.1");
            w.itemText(new ItemStack(ModRegistries.GOLEM_GREASE.get()), Component.translatable(KEY + "care.grease", ResourceGolem.GREASE_TICKS / 1200));
            w.itemText(new ItemStack(DepotUpgrade.LUBRICATOR.item()), Component.translatable(KEY + "care.lubricator"));
        }
        w.itemText(new ItemStack(Items.IRON_INGOT), Component.translatable(KEY + "care.repair"));
        w.itemText(new ItemStack(Items.BLUE_ICE), Component.translatable(KEY + "care.ice"));
        w.itemText(new ItemStack(
//? if >=26.2 {
Items.LIGHTNING_ROD.weathering().unaffected()
//?} else {
/*Items.LIGHTNING_ROD
*///?}
),
                Component.translatable(KEY + "care.lightning", ResourceGolem.SUPERCHARGE_DURATION / 1200));
        w.gap(3);
        w.text("care.2");
        this.entry("care", "start", new ItemStack(Items.IRON_INGOT), null, w);

        w = new Writer();
        w.text("grease.1");
        w.text("grease.2");
        for (GolemTrait trait : GolemTrait.values()) {
            List<ItemStack> shards = GolemType.available().stream().filter(type -> type.additive() == trait).map(type -> new ItemStack(type.shard())).toList();
            if (!shards.isEmpty()) w.itemText(shards.getFirst(), trait.describe());
        }
        w.recipes(ModRegistries.GOLEM_GREASE.get());
        this.entry("grease", "start", new ItemStack(ModRegistries.GOLEM_GREASE.get()), null, w, ModRegistries.GOLEM_GREASE.get());

        this.tool("capsule", ModRegistries.GOLEM_CAPSULE.get());
        this.tool("wrench", ModRegistries.GOLEM_WRENCH.get());
        this.tool("scanner", ModRegistries.GOLEM_SCANNER.get());
        this.chapter("start", new ItemStack(ModRegistries.GOLEM_DEPOT.get()), null);
    }

    private void tool(String id, Item item) {
        Writer w = new Writer();
        w.text(id + ".1");
        w.recipes(item);
        this.entry(id, "start", new ItemStack(item), null, w, item);
    }

    private static Item depot(DepotTier tier) {
        return switch (tier) {
            case COPPER -> ModRegistries.GOLEM_DEPOT.get().asItem();
            case IRON -> ModRegistries.IRON_GOLEM_DEPOT.get().asItem();
            case GOLD -> ModRegistries.GOLD_GOLEM_DEPOT.get().asItem();
            case DIAMOND -> ModRegistries.DIAMOND_GOLEM_DEPOT.get().asItem();
        };
    }

    private void golems() {
        for (GolemType type : GolemType.available()) this.golem(type);
        List<PageBlock> byTier = new ArrayList<>();
        for (int tier = 1; tier <= 4; tier++) {
            byTier.add(new Blocks.Label(Component.translatable(KEY + "tier", tier)));
            List<ItemStack> statues = new ArrayList<>();
            for (GolemType type : GolemType.available()) {
                if (type.tier() == tier) statues.add(new ItemStack(type.statue()));
            }
            byTier.addAll(Blocks.Items.of(statues));
            byTier.add(new Blocks.Gap(4));
        }
        this.chapter("golems", new ItemStack(GolemType.DIAMOND.statue()), byTier, GolemType.available().size());
    }

    private void golem(GolemType type) {
        Writer w = new Writer();
        w.block(new Blocks.Portrait(type, true));
        w.label("gathers_from");
        w.items(type.sourceIcons());
        w.gap(4);
        for (Component trait : type.traitLines()) w.lines(trait, PageCanvas.INK);
        w.newPage();

        w.label("how_to_get");
        for (Component way : type.origin().lines()) w.lines(way, PageCanvas.INK);
        List<ForgeRecipe> fusions = ForgeRecipe.all().stream().filter(recipe -> recipe.result() == type).toList();
        w.recipes(type.statue(), fusions.isEmpty() && type.origin().lines().isEmpty());
        for (ForgeRecipe recipe : fusions) w.block(new Blocks.Fusion(recipe));
        w.label("shards_become");
        w.processing(type);
        if (Config.ENABLE_BLOCK_MUTATIONS.getAsBoolean()) {
            BlockMutation.forGolem(type).ifPresent(change -> {
                w.label("changes_blocks");
                w.block(new Blocks.Change(new ItemStack(change.input()), new ItemStack(change.output()),
                        Component.literal(percent(change.chance()) + "%")));
            });
        }
        List<ItemStack> children = new ArrayList<>();
        for (ForgeRecipe recipe : ForgeRecipe.all()) {
            if ((recipe.parentA() == type || recipe.parentB() == type) && children.stream().noneMatch(child -> child.is(recipe.result().statue()))) {
                children.add(new ItemStack(recipe.result().statue()));
            }
        }
        if (!children.isEmpty()) {
            w.gap(2);
            w.label("parent_of");
            w.items(children);
        }
        w.searchFor(type.smeltResult().getHoverName());
        this.entry("golem_" + type.id(), "golems", new ItemStack(type.statue()), Component.translatable("golemtype.resourcefulgolems." + type.id()), w,
                type.statue(), type.shard(), type.shardBlock().asItem());
    }

    private void forging() {
        Writer w = new Writer();
        w.text("forge.1", (int) GolemForgeBlock.GOLEM_RANGE);
        int lostFrom = Config.FORGE_CATALYST_LOST_FROM_TIER.getAsInt();
        w.text(lostFrom <= 1 ? "forge.always_consumed" : lostFrom > 4 ? "forge.kept_on_fail" : "forge.lost_from_tier", lostFrom);
        w.text("forge.2", Math.round(Config.FORGE_FAILURE_BONUS.getAsDouble() * 100));
        w.text("forge.3", seconds(Config.FORGE_COOLDOWN_TICKS.getAsInt()));
        w.text("forge.4", number(GolemForgeBlockEntity.BOOST_COST));
        w.recipes(ModRegistries.GOLEM_FORGE.get());
        this.entry("forge", "forging", ModRegistries.GOLEM_FORGE.get(), w);

        w = new Writer();
        w.text("fusions.1");
        for (ForgeRecipe recipe : ForgeRecipe.all()) w.block(new Blocks.Fusion(recipe));
        this.entry("fusions", "forging", new ItemStack(GolemType.GOLD.statue()), null, w);

        w = new Writer();
        w.text("auto_forge.1");
        w.text("auto_forge.2", Math.round(DepotUpgrade.FORGE_CHANCE_BONUS * 100));
        w.power(Config.AUTO_FORGE_FE_PER_TICK.getAsInt(), AutoForgeBlockEntity.CAPACITY);
        w.recipes(ModRegistries.AUTO_FORGE.get());
        this.entry("auto_forge", "forging", ModRegistries.AUTO_FORGE.get(), w);

        if (Config.ENABLE_BLOCK_MUTATIONS.getAsBoolean()) {
            w = new Writer();
            w.text("block_changes.1", percent(Config.BLOCK_MUTATION_CHANCE.getAsDouble()), percent(Config.RARE_BLOCK_MUTATION_CHANCE.getAsDouble()));
            for (BlockMutation change : BlockMutation.all()) {
                w.block(new Blocks.Change(new ItemStack(change.input()), new ItemStack(change.output()), Component.empty(), change.golem()));
            }
            this.entry("block_changes", "forging", new ItemStack(Items.IRON_ORE), null, w);
        }
        this.chapter("forging", new ItemStack(ModRegistries.GOLEM_FORGE.get()), null);
    }

    private void machines() {
        Writer w = new Writer();
        w.text("smelter.1", percent(ShardSmelting.SLAG_CHANCE));
        w.power(Config.SMELTER_FE_PER_TICK.getAsInt(), GolemSmelterBlockEntity.CAPACITY);
        w.recipes(ModRegistries.GOLEM_SMELTER.get());
        this.entry("smelter", "machines", ModRegistries.GOLEM_SMELTER.get(), w);

        w = new Writer();
        w.text("slag_processor.1");
        w.text("slag_processor.2");
        w.power(Config.SLAG_PROCESSOR_FE_PER_TICK.getAsInt(), SlagProcessorBlockEntity.CAPACITY);
        w.recipes(ModRegistries.SLAG_PROCESSOR.get());
        w.recipes(ModRegistries.SLAG_BRICKS.get());
        this.entry("slag_processor", "machines", new ItemStack(ModRegistries.SLAG_PROCESSOR.get()), null, w,
                ModRegistries.SLAG_PROCESSOR.get().asItem(),
                ModRegistries.GOLEM_SLAG.get(), ModRegistries.SLAG_BRICKS.get().asItem());

        w = new Writer();
        w.text("generator.1");
        w.lines(Component.translatable(KEY + "power_made", number(Config.GENERATOR_FE_PER_TICK.getAsInt()), number(GolemGeneratorBlockEntity.CAPACITY)), PageCanvas.MUTED);
        w.gap(4);
        w.recipes(ModRegistries.GOLEM_GENERATOR.get());
        this.entry("generator", "machines", ModRegistries.GOLEM_GENERATOR.get(), w);

        w = new Writer();
        w.text("energy_cell.1", number(EnergyCellBlockEntity.CAPACITY));
        w.text("energy_cell.2");
        w.recipes(ModRegistries.ENERGY_CELL.get());
        this.entry("energy_cell", "machines", ModRegistries.ENERGY_CELL.get(), w);

        w = new Writer();
        w.text("conduit.1", EnergyNetwork.MAX_CONDUITS);
        w.recipes(ModRegistries.ENERGY_CONDUIT.get());
        this.entry("conduit", "machines", ModRegistries.ENERGY_CONDUIT.get(), w);

        w = new Writer();
        w.text("vault.1", number(ShardVaultBlockEntity.CAPACITY));
        w.text("vault.2");
        w.recipes(ModRegistries.SHARD_VAULT.get());
        this.entry("vault", "machines", ModRegistries.SHARD_VAULT.get(), w);

        w = new Writer();
        w.text("upgrades.1");
        List<Item> upgradeItems = new ArrayList<>();
        for (DepotUpgrade upgrade : DepotUpgrade.values()) {
            w.itemText(new ItemStack(upgrade.item()), Component.translatable(KEY + "upgrades." + upgrade.id()));
            upgradeItems.add(upgrade.item());
        }
        for (DepotUpgrade upgrade : DepotUpgrade.values()) w.recipes(upgrade.item());
        this.entry("upgrades", "machines", new ItemStack(DepotUpgrade.SPEED.item()), null, w, upgradeItems.toArray(Item[]::new));

        w = new Writer();
        w.text("automation.1");
        w.text("automation.2");
        this.entry("automation", "machines", new ItemStack(Items.HOPPER), null, w);
        this.chapter("machines", new ItemStack(ModRegistries.GOLEM_GENERATOR.get()), null);
    }

    private void multiblocks() {
        Writer w = new Writer();
        w.text("foundry.1", FoundryControllerBlockEntity.OUTPUT_MULTIPLIER);
        w.power(Config.FOUNDRY_FE_PER_TICK.getAsInt(), FoundryControllerBlockEntity.CAPACITY);
        w.structure(Blueprint.FOUNDRY);
        w.recipes(ModRegistries.FOUNDRY_CONTROLLER.get());
        w.recipes(ModRegistries.FOUNDRY_CASING.get());
        this.entry("foundry", "multiblocks", new ItemStack(ModRegistries.FOUNDRY_CONTROLLER.get()), null, w,
                ModRegistries.FOUNDRY_CONTROLLER.get().asItem(), ModRegistries.FOUNDRY_CASING.get().asItem());

        w = new Writer();
        w.text("great_foundry.1", FoundryControllerBlockEntity.GREAT_OUTPUT_MULTIPLIER);
        w.power(Config.GREAT_FOUNDRY_FE_PER_TICK.getAsInt(), FoundryControllerBlockEntity.CAPACITY);
        w.structure(Blueprint.GREAT_FOUNDRY);
        this.entry("great_foundry", "multiblocks", new ItemStack(Items.LAVA_BUCKET), null, w);

        w = new Writer();
        w.text("guild.1", GolemGuildBlockEntity.BASE_GOLEMS, GolemGuildBlockEntity.MAX_GOLEMS);
        w.text("guild.2");
        w.text("guild.3", Config.GUILD_FE_PER_GOLEM.getAsInt());
        w.structure(Blueprint.GUILD);
        w.recipes(ModRegistries.GOLEM_GUILD_CONTROLLER.get());
        this.entry("guild", "multiblocks", new ItemStack(ModRegistries.GOLEM_GUILD_CONTROLLER.get()), null, w,
                ModRegistries.GOLEM_GUILD_CONTROLLER.get().asItem());
        this.chapter("multiblocks", new ItemStack(ModRegistries.FOUNDRY_CONTROLLER.get()), null);
    }

    private void entry(String id, String chapter, Block block, Writer writer) {
        this.entry(id, chapter, new ItemStack(block), null, writer, block.asItem());
    }

    private void entry(String id, String chapter, ItemStack icon, @Nullable Component title, Writer writer, Item... about) {
        Component shownTitle = title != null ? title : Component.translatable(KEY + "entry." + id);
        writer.blocks.addFirst(Blocks.Title.of(this.font, shownTitle));
        StringBuilder search = new StringBuilder(writer.searchText);
        for (Item item : about) {
            search.append(' ').append(new ItemStack(item).getHoverName().getString());
            this.about.putIfAbsent(item, id);
        }
        this.entries.put(id, new Entry(id, chapter, icon, shownTitle, Page.fill(writer.blocks), search.toString().toLowerCase(Locale.ROOT)));
    }

    private static String number(int value) {
        return String.format(Locale.ROOT, "%,d", value).replace(',', ' ');
    }

    private static String percent(double share) {
        double value = share * 100;
        return value == Math.rint(value) ? Integer.toString((int) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    private static String seconds(int ticks) {
        return ticks % 20 == 0 ? Integer.toString(ticks / 20) : String.format(Locale.ROOT, "%.1f", ticks / 20.0);
    }

    private final class Writer {
        final List<PageBlock> blocks = new ArrayList<>();
        final StringBuilder searchText = new StringBuilder();

        void block(PageBlock block) { this.blocks.add(block); }
        void gap(int height) { this.block(new Blocks.Gap(height)); }
        void newPage() { this.block(new Blocks.NewPage()); }
        void title(Component text) { this.block(Blocks.Title.of(Book.this.font, text)); }
        void label(String key) { this.block(new Blocks.Label(Component.translatable(KEY + key))); }
        void items(List<ItemStack> stacks) { this.blocks.addAll(Blocks.Items.of(stacks)); }
        void searchFor(Component words) { this.searchText.append(' ').append(words.getString()); }

        void text(String key, Object... args) {
            Component text = Component.translatable(KEY + key, args);
            this.lines(text, PageCanvas.INK);
            this.gap(4);
            this.searchFor(text);
        }

        void lines(Component text, int color) {
            List<FormattedCharSequence> lines = Book.this.font.split(text, Page.WIDTH);
            for (int i = 0; i < lines.size(); i++) {
                this.block(new Blocks.Line(lines.get(i), color, i < lines.size() - 1 && (i == 0 || i == lines.size() - 2)));
            }
        }

        void itemText(ItemStack icon, Component text) {
            this.block(new Blocks.ItemText(icon, Book.this.font.split(text, Page.WIDTH - Blocks.ItemText.INDENT)));
            this.searchFor(text);
        }

        void power(int perTick, int capacity) {
            this.lines(Component.translatable(KEY + "power_used", number(perTick), number(capacity)), PageCanvas.MUTED);
            this.gap(4);
        }

        void processing(GolemType type) {
            ItemStack shards = new ItemStack(type.shard(), type.smeltInput());
            ItemStack result = type.smeltResult();
            this.block(new Blocks.Change(shards, result, Component.translatable(KEY + "in_smelter")));
            this.block(new Blocks.Change(shards, result.copyWithCount(result.getCount() * FoundryControllerBlockEntity.OUTPUT_MULTIPLIER),
                    Component.translatable(KEY + "in_foundry")));
            this.gap(2);
        }

        void structure(Blueprint blueprint) {
            this.label("you_need");
            this.items(blueprint.materials());
            this.newPage();
            this.block(new Blocks.Structure(blueprint));
            this.newPage();
        }

        void recipes(ItemLike item) { this.recipes(item, true); }

        void recipes(ItemLike item, boolean sayIfNone) {
            boolean found = false;
            for (RecipeDisplay display : CodexRecipes.received().displays()) {
                ItemStack result = display.result().resolveForFirstStack(Book.this.recipeContext);
                if (!result.is(item.asItem()) || GolemGreaseItem.additive(result) != null) continue;
                Blocks.Crafting recipe = Blocks.Crafting.of(display, Book.this.recipeContext);
                this.block(recipe);
                this.gap(4);
                found = true;
            }
            if (!found && sayIfNone) {
                this.lines(Component.translatable(KEY + "no_recipe"), PageCanvas.MUTED);
                this.gap(4);
            }
        }
    }
}
