package ua.soran57.resourcefulgolems.golem.data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.ResourcefulGolems;
import ua.soran57.resourcefulgolems.golem.GolemAura;
import ua.soran57.resourcefulgolems.golem.Immunity;
import ua.soran57.resourcefulgolems.golemforge.ForgeCondition;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public final class GolemType {
    private static final Map<String, GolemType> BY_ID = GolemFiles.load();
    private static final GolemType[] VALUES = BY_ID.values().toArray(GolemType[]::new);

    public static final GolemType IRON = BY_ID.get("iron");
    public static final GolemType COAL = BY_ID.get("coal");
    public static final GolemType COPPER = BY_ID.get("copper");
    public static final GolemType GOLD = BY_ID.get("gold");
    public static final GolemType DIAMOND = BY_ID.get("diamond");

    private static final int MAX_ICONS = 4;

    public record Overrides(
            @Nullable Integer smeltInput,
            @Nullable Item smeltItem,
            @Nullable Integer smeltCount,
            @Nullable Double workMultiplier,
            @Nullable Boolean fireproof,
            @Nullable Boolean glows,
            @Nullable Block sourceBlock) {
        static final Overrides NONE = new Overrides(null, null, null, null, null, null, null);

        Overrides withSmeltItem(@Nullable Item item) {
            return new Overrides(this.smeltInput, item, this.smeltCount, this.workMultiplier, this.fireproof, this.glows, this.sourceBlock);
        }
    }

    record Forging(String parentA, String parentB, ItemRef catalyst, float chance, List<ForgeCondition> conditions) {}

    public record BlockChange(ItemRef from, ItemRef to, boolean rare) {}

    private final String id;
    private final int ordinal;
    private final boolean fromJar;
    private final boolean handMade;
    private final int tier;
    private final int color;
    private final Map<String, String> names;
    private final int smeltInput;
    private final ItemRef smeltResult;
    private final int smeltCount;
    private final List<GolemSource> sources;
    private final Set<GolemTrait> traits;
    private final List<Immunity> immunities;
    private final @Nullable GolemAura aura;
    private final @Nullable GolemTrait additive;
    private final GolemOrigin origin;
    private final List<Forging> forging;
    private final @Nullable BlockChange blockChange;

    private GolemType(String id, int ordinal, boolean fromJar, JsonObject json) {
        this.id = id;
        this.ordinal = ordinal;
        this.fromJar = fromJar;
        this.handMade = GolemType.class.getResource("/assets/resourcefulgolems/items/" + id + "_shard.json") != null;
        this.tier = Math.clamp(GsonHelper.getAsInt(json, "tier"), 1, 4);
        this.color = Integer.parseInt(GsonHelper.getAsString(json, "color").replace("#", ""), 16);
        this.names = readNames(id, json.get("name"));
        JsonObject smelting = GsonHelper.getAsJsonObject(json, "smelting");
        this.smeltInput = Math.max(1, GsonHelper.getAsInt(smelting, "shards", 1));
        this.smeltResult = ItemRef.parse(GsonHelper.getAsString(smelting, "result"));
        this.smeltCount = Math.max(1, GsonHelper.getAsInt(smelting, "count", 1));
        this.sources = strings(json, "sources").stream().map(GolemSource::parse).toList();
        this.traits = EnumSet.noneOf(GolemTrait.class);
        for (String trait : strings(json, "traits")) this.traits.add(trait(trait));
        this.immunities = strings(json, "immune_to").stream().map(Immunity::parse).toList();
        this.aura = json.has("aura") ? readAura(GsonHelper.getAsJsonObject(json, "aura")) : null;
        this.additive = json.has("additive") ? trait(GsonHelper.getAsString(json, "additive")) : null;
        this.origin = GolemOrigin.read(json);
        this.forging = new ArrayList<>();
        if (json.has("forging")) {
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "forging")) {
                JsonObject recipe = element.getAsJsonObject();
                List<String> parents = strings(recipe, "parents");
                if (parents.size() != 2) throw new IllegalArgumentException("a fusion needs two parents");
                this.forging.add(new Forging(parents.get(0), parents.get(1), ItemRef.parse(GsonHelper.getAsString(recipe, "catalyst")),
                        Math.clamp(GsonHelper.getAsFloat(recipe, "chance", 0.25F), 0.0F, 1.0F),
                        ForgeCondition.parseAll(recipe.has("conditions") ? strings(recipe, "conditions") : List.of())));
            }
        }
        if (json.has("block_change")) {
            JsonObject change = GsonHelper.getAsJsonObject(json, "block_change");
            this.blockChange = new BlockChange(ItemRef.parse(GsonHelper.getAsString(change, "from")), ItemRef.parse(GsonHelper.getAsString(change, "to")),
                    GsonHelper.getAsBoolean(change, "rare", false));
        } else {
            this.blockChange = null;
        }
    }

    static GolemType parse(String id, int ordinal, boolean fromJar, JsonObject json) {
        return new GolemType(id, ordinal, fromJar, json);
    }

    private static List<String> strings(JsonObject json, String key) {
        List<String> found = new ArrayList<>();
        if (json.has(key)) GsonHelper.getAsJsonArray(json, key).forEach(element -> found.add(element.getAsString()));
        return found;
    }

    private static GolemTrait trait(String id) {
        GolemTrait trait = GolemTrait.byId(id);
        if (trait == null) throw new IllegalArgumentException("unknown trait '" + id + "', there are " + Arrays.toString(GolemTrait.values()).toLowerCase(Locale.ROOT));
        return trait;
    }

    private static GolemAura readAura(JsonObject json) {
        return new GolemAura(Identifier.parse(GsonHelper.getAsString(json, "effect")), Math.max(1, GsonHelper.getAsInt(json, "level", 1)),
                Math.clamp(GsonHelper.getAsDouble(json, "radius", 6.0), 1.0, 32.0),
                GolemAura.Target.valueOf(GsonHelper.getAsString(json, "target", "players").toUpperCase(Locale.ROOT)));
    }

    private static Map<String, String> readNames(String id, @Nullable JsonElement json) {
        Map<String, String> names = new LinkedHashMap<>();
        String fromId = Character.toUpperCase(id.charAt(0)) + id.substring(1).replace('_', ' ');
        if (json == null) names.put("en_us", fromId);
        else if (json.isJsonObject()) json.getAsJsonObject().entrySet().forEach(entry -> names.put(entry.getKey(), entry.getValue().getAsString()));
        else names.put("en_us", json.getAsString());
        names.putIfAbsent("en_us", fromId);
        return names;
    }

    public static GolemType[] values() { return VALUES; }

    public static List<GolemType> available() {
        return Arrays.stream(VALUES).filter(GolemType::isAvailable).toList();
    }

    public static GolemType byId(String id) { return BY_ID.getOrDefault(id, IRON); }
    public static @Nullable GolemType findById(String id) { return BY_ID.get(id); }
    public static @Nullable GolemType byOrdinal(int ordinal) { return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : null; }

    public String id() { return this.id; }
    public int ordinal() { return this.ordinal; }
    boolean fromJar() { return this.fromJar; }
    boolean isHandMade() { return this.handMade; }
    public int tier() { return this.tier; }
    public int color() { return this.color; }
    public Map<String, String> names() { return this.names; }
    public ItemRef smeltsTo() { return this.smeltResult; }
    int smeltCount() { return this.smeltCount; }
    public GolemOrigin origin() { return this.origin; }
    public @Nullable GolemTrait additive() { return this.additive; }
    public @Nullable GolemAura aura() { return this.aura; }
    List<Forging> forging() { return this.forging; }
    public @Nullable BlockChange blockChange() { return this.blockChange; }

    public boolean isStarter() { return this.origin.isStarter(); }

    private Overrides overrides() { return GolemData.current().types().getOrDefault(this, Overrides.NONE); }

    private @Nullable Item smeltItem() {
        Item item = this.overrides().smeltItem;
        return item != null || this.smeltResult.isTag() ? item : this.smeltResult.resolve();
    }

    public boolean isAvailable() { return this.smeltItem() != null; }

    public int smeltInput() {
        Integer changed = this.overrides().smeltInput;
        return changed != null && changed > 0 ? changed : this.smeltInput;
    }

    public ItemStack smeltResult() {
        Item item = this.smeltItem();
        Integer changed = this.overrides().smeltCount;
        return item == null ? ItemStack.EMPTY : new ItemStack(item, changed != null && changed > 0 ? changed : this.smeltCount);
    }

    public double workTimeMultiplier() {
        Double changed = this.overrides().workMultiplier;
        if (changed != null && changed > 0) return changed;
        double byTier = switch (this.tier) {
            case 1 -> 1.0;
            case 2 -> 1.25;
            case 3 -> 1.6;
            default -> 2.0;
        };
        return this.has(GolemTrait.DILIGENT) ? byTier * GolemTrait.DILIGENT_FACTOR : byTier;
    }

    public double maxHealth() {
        return switch (this.tier) {
            case 1 -> 20.0;
            case 2 -> 30.0;
            case 3 -> 45.0;
            default -> 65.0;
        };
    }

    public double armor() {
        double byTier = switch (this.tier) {
            case 1 -> 2.0;
            case 2 -> 4.0;
            case 3 -> 8.0;
            default -> 12.0;
        };
        return this.has(GolemTrait.STURDY) ? byTier + GolemTrait.STURDY_ARMOR : byTier;
    }

    public boolean has(GolemTrait trait) {
        Boolean changed = trait == GolemTrait.FIREPROOF ? this.overrides().fireproof : trait == GolemTrait.GLOWING ? this.overrides().glows : null;
        return changed != null ? changed : this.traits.contains(trait);
    }

    public List<Immunity> immunities() { return this.immunities; }

    public List<Component> traitLines() {
        List<Component> lines = new ArrayList<>();
        for (GolemTrait trait : GolemTrait.values()) {
            if (this.has(trait)) lines.add(trait.describe());
        }
        for (Immunity immunity : this.immunities) lines.add(immunity.describe());
        if (this.aura != null) lines.add(this.aura.describe());
        return lines;
    }

    public boolean isSourceBlock(BlockState state) {
        Block added = this.overrides().sourceBlock;
        if (added != null && state.is(added)) return true;
        for (GolemSource source : this.sources) {
            if (source.matches(state)) return true;
        }
        return false;
    }

    public List<ItemStack> sourceIcons() {
        List<ItemStack> icons = new ArrayList<>();
        Block added = this.overrides().sourceBlock;
        if (added != null && added.asItem() != Items.AIR) icons.add(new ItemStack(added));
        for (GolemSource source : this.sources) {
            for (ItemStack icon : source.icons()) {
                if (icons.size() < MAX_ICONS && icons.stream().noneMatch(other -> other.is(icon.getItem()))) icons.add(icon);
            }
        }
        return icons;
    }

    public Component sourceText() {
        if (this.handMade && this.fromJar) return Component.translatable("tooltip.resourcefulgolems.source." + this.id);
        return this.sourceIcons().stream().limit(2).map(ItemStack::getHoverName).reduce((a, b) -> Component.empty().append(a).append(", ").append(b))
                .orElseGet(() -> Component.literal("-"));
    }

    public Item shard() { return ModRegistries.SHARDS.get(this).get(); }
    public Item statue() { return ModRegistries.STATUES.get(this).get(); }
    public Block shardBlock() { return ModRegistries.SHARD_BLOCKS.get(this).get(); }

    public Identifier texture() {
        return Identifier.fromNamespaceAndPath(ResourcefulGolems.MODID, "textures/entity/resource_golem/" + this.id + ".png");
    }

    private static final class ItemLookup {
        static final Map<Item, GolemType> SHARDS = new IdentityHashMap<>();
        static final Map<Item, GolemType> SHARD_BLOCKS = new IdentityHashMap<>();
        static final Map<Item, GolemType> STATUES = new IdentityHashMap<>();

        static {
            for (GolemType type : VALUES) {
                SHARDS.put(type.shard(), type);
                SHARD_BLOCKS.put(type.shardBlock().asItem(), type);
                STATUES.put(type.statue(), type);
            }
        }
    }

    public static @Nullable GolemType byShard(ItemStack stack) { return ItemLookup.SHARDS.get(stack.getItem()); }

    public static @Nullable GolemType byShardBlock(ItemStack stack) { return ItemLookup.SHARD_BLOCKS.get(stack.getItem()); }

    public static @Nullable GolemType byShardOrBlock(ItemStack stack) {
        GolemType single = byShard(stack);
        return single != null ? single : byShardBlock(stack);
    }

    public static @Nullable GolemType byStatue(ItemStack stack) { return ItemLookup.STATUES.get(stack.getItem()); }

    @Override
    public String toString() { return this.id; }
}
