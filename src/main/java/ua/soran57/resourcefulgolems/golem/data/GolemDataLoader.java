package ua.soran57.resourcefulgolems.golem.data;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import org.slf4j.Logger;
import ua.soran57.resourcefulgolems.ResourcefulGolems;
import ua.soran57.resourcefulgolems.golemforge.ForgeCondition;
import ua.soran57.resourcefulgolems.golemforge.ForgeRecipe;

@EventBusSubscriber(modid = ResourcefulGolems.MODID)
public final class GolemDataLoader extends SimplePreparableReloadListener<GolemDataLoader.LoadedData> {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new Gson();
    private static final String TYPES_DIR = "resourcefulgolems/golem_types";
    private static final String RECIPES_DIR = "resourcefulgolems/forge_recipes";

    record LoadedData(Map<Identifier, JsonObject> types, Map<Identifier, JsonObject> recipes) {}

    @SubscribeEvent
    public static void onAddReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(ResourcefulGolems.MODID, "golem_data"), new GolemDataLoader());
    }

    @Override
    protected LoadedData prepare(ResourceManager manager, ProfilerFiller profiler) {
        return new LoadedData(readFolder(manager, TYPES_DIR), readFolder(manager, RECIPES_DIR));
    }

    private static Map<Identifier, JsonObject> readFolder(ResourceManager manager, String folder) {
        Map<Identifier, JsonObject> out = new LinkedHashMap<>();
        Map<Identifier, Resource> resources = manager.listResources(folder, id -> id.getPath().endsWith(".json"));
        for (Map.Entry<Identifier, Resource> entry : resources.entrySet()) {
            try (Reader reader = entry.getValue().openAsReader()) {
                JsonObject json = GSON.fromJson(reader, JsonObject.class);
                if (json != null) {
                    out.put(entry.getKey(), json);
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to parse Resourceful Golems data file {}: {}", entry.getKey(), e.getMessage());
            }
        }
        return out;
    }

    private static volatile LoadedData loaded = new LoadedData(Map.of(), Map.of());

    @Override
    protected void apply(LoadedData data, ResourceManager manager, ProfilerFiller profiler) {
        loaded = data;
    }

    @SubscribeEvent
    public static void onTagsLoaded(TagsUpdatedEvent.ServerDataLoad event) {
        use(loaded);
    }

    private static void use(LoadedData data) {
        Map<GolemType, GolemType.Overrides> types = new LinkedHashMap<>();
        data.types().forEach((file, json) -> {
            try {
                String path = file.getPath();
                String id = GsonHelper.getAsString(json, "id", path.substring(path.lastIndexOf('/') + 1, path.length() - ".json".length()));
                types.put(type(id), new GolemType.Overrides(
                        json.has("smelt_input") ? GsonHelper.getAsInt(json, "smelt_input") : null,
                        json.has("smelt_item") ? item(json, "smelt_item") : null,
                        json.has("smelt_count") ? GsonHelper.getAsInt(json, "smelt_count") : null,
                        json.has("work_multiplier") ? GsonHelper.getAsDouble(json, "work_multiplier") : null,
                        json.has("fireproof") ? GsonHelper.getAsBoolean(json, "fireproof") : null,
                        json.has("glows") ? GsonHelper.getAsBoolean(json, "glows") : null,
                        json.has("source_block") ? block(json, "source_block") : null));
            } catch (RuntimeException e) {
                LOGGER.warn("Skipping invalid golem type file {}: {}", file, e.getMessage());
            }
        });

        for (GolemType type : GolemType.values()) {
            GolemType.Overrides changed = types.getOrDefault(type, GolemType.Overrides.NONE);
            if (type.smeltsTo().isTag() && changed.smeltItem() == null) {
                Item item = type.smeltsTo().resolve();
                if (item != null) types.put(type, changed.withSmeltItem(item));
            }
        }
        GolemData.use(new GolemData(types, GolemData.current().recipes()));

        Map<String, ForgeRecipe> recipes = new LinkedHashMap<>();
        for (GolemType type : GolemType.available()) {
            for (GolemType.Forging forging : type.forging()) {
                GolemType parentA = GolemType.findById(forging.parentA());
                GolemType parentB = GolemType.findById(forging.parentB());
                Item catalyst = forging.catalyst().resolve();
                if (parentA == null || parentB == null) {
                    LOGGER.warn("Golem type {} has a fusion of unknown parents {} and {}", type.id(), forging.parentA(), forging.parentB());
                } else if (catalyst != null && parentA.isAvailable() && parentB.isAvailable()) {
                    ForgeRecipe recipe = new ForgeRecipe(parentA, parentB, catalyst, forging.catalyst().isTag() ? forging.catalyst().tag() : null,
                            type, forging.chance(), forging.conditions());
                    recipes.put(recipe.key(), recipe);
                }
            }
        }
        data.recipes().forEach((file, json) -> {
            try {
                GolemType parentA = type(GsonHelper.getAsString(json, "parent_a"));
                GolemType parentB = type(GsonHelper.getAsString(json, "parent_b"));
                GolemType result = type(GsonHelper.getAsString(json, "result"));
                String key = ForgeRecipe.key(parentA, parentB, result);
                if (GsonHelper.getAsBoolean(json, "disabled", false)) {
                    recipes.remove(key);
                    return;
                }
                recipes.put(key, new ForgeRecipe(parentA, parentB, item(json, "catalyst"), result,
                        Math.clamp(GsonHelper.getAsFloat(json, "chance", 0.25F), 0.0F, 1.0F),
                        conditions(json)));
            } catch (RuntimeException e) {
                LOGGER.warn("Skipping invalid forge recipe {}: {}", file, e.getMessage());
            }
        });

        GolemData.use(new GolemData(types, new ArrayList<>(recipes.values())));
        LOGGER.info("{} of {} golem types have their resource in this modpack, {} forge recipes are active",
                GolemType.available().size(), GolemType.values().length, recipes.size());
    }

    private static List<ForgeCondition> conditions(JsonObject json) {
        List<String> texts = new ArrayList<>();
        if (json.has("conditions")) GsonHelper.getAsJsonArray(json, "conditions").forEach(element -> texts.add(element.getAsString()));
        return ForgeCondition.parseAll(texts);
    }

    private static GolemType type(String id) {
        GolemType type = GolemType.findById(id);
        if (type == null) throw new IllegalArgumentException("unknown golem type '" + id + "'");
        return type;
    }

    private static Item item(JsonObject json, String key) {
        Identifier id = Identifier.parse(GsonHelper.getAsString(json, key));
        return BuiltInRegistries.ITEM.getOptional(id).orElseThrow(() -> new IllegalArgumentException("unknown item '" + id + "'"));
    }

    private static Block block(JsonObject json, String key) {
        Identifier id = Identifier.parse(GsonHelper.getAsString(json, key));
        return BuiltInRegistries.BLOCK.getOptional(id).orElseThrow(() -> new IllegalArgumentException("unknown block '" + id + "'"));
    }
}
