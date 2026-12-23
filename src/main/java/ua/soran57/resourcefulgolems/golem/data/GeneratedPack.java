package ua.soran57.resourcefulgolems.golem.data;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
//? if >=26.3 {
import net.minecraft.server.packs.AbstractPackMetadataResources;
//?} else {
/*import net.minecraft.server.packs.AbstractPackResources;
*///?}
import net.minecraft.server.packs.PackLocationInfo;
//? if >=26.3 {
import net.minecraft.server.packs.PackMetadataResources;
//?}
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.InclusiveRange;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.ResourcefulGolems;

//? if >=26.3 {
final class GeneratedPack extends AbstractPackMetadataResources implements PackResources {
//?} else {
/*final class GeneratedPack extends AbstractPackResources {
*///?}
    private static final String MODID = ResourcefulGolems.MODID;
    private static final String TEMPLATES = "/resourcefulgolems/textures/";
    private static final float GREY_PER_COLOR = 40.0F;

    private final PackMetadataSection metadata;
    private final Map<Identifier, IoSupplier<InputStream>> files;
    private final PackType type;

    private GeneratedPack(PackLocationInfo location, PackType type, PackMetadataSection metadata, Map<Identifier, IoSupplier<InputStream>> files) {
        super(location);
        this.type = type;
        this.metadata = metadata;
        this.files = files;
    }

    @EventBusSubscriber(modid = MODID)
    static final class Events {
        private Events() {}

        @SubscribeEvent
        static void onAddPacks(AddPackFindersEvent event) {
            PackType type = event.getPackType();
            Component title = Component.literal("Resourceful Golems: golem types");
            PackMetadataSection metadata = new PackMetadataSection(title, new InclusiveRange<>(SharedConstants.getCurrentVersion().packVersion(type)));
            Map<Identifier, IoSupplier<InputStream>> files = type == PackType.CLIENT_RESOURCES ? assets() : data();
            Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
//? if >=26.3 {
                @Override
                public PackMetadataResources openMetadata(PackLocationInfo location) { return new GeneratedPack(location, type, metadata, files); }

                @Override
                public Stream<PackResources> openResources(PackLocationInfo location, Pack.Metadata info) {
                    return Stream.of(new GeneratedPack(location, type, metadata, files));
                }
//?} else {
                /*@Override
                public PackResources openPrimary(PackLocationInfo location) { return new GeneratedPack(location, type, metadata, files); }

                @Override
                public PackResources openFull(PackLocationInfo location, Pack.Metadata info) {
                    return new GeneratedPack(location, type, metadata, files);
                }
*///?}
            };
            Pack pack = Pack.readMetaAndCreate(new PackLocationInfo(MODID + "_types", title, PackSource.BUILT_IN, Optional.empty()), supplier, type,
                    new PackSelectionConfig(true, Pack.Position.BOTTOM, false));
            if (pack != null) event.addRepositorySource(consumer -> consumer.accept(pack.hidden()));
        }
    }

    @Override
    public @Nullable IoSupplier<InputStream> getResource(PackType type, Identifier location) {
        return type == this.type ? this.files.get(location) : null;
    }

    @Override
    public void listResources(PackType type, String namespace, String directory, ResourceOutput output) {
        if (type != this.type) return;
        this.files.forEach((id, file) -> {
            if (id.getNamespace().equals(namespace) && id.getPath().startsWith(directory + "/")) output.accept(id, file);
        });
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        Set<String> namespaces = new LinkedHashSet<>();
        if (type == this.type) this.files.keySet().forEach(id -> namespaces.add(id.getNamespace()));
        return namespaces;
    }

    @Override
    public @Nullable IoSupplier<InputStream> getRootResource(String... path) { return null; }

    @Override
    @SuppressWarnings("unchecked")
    public <T> @Nullable T getMetadataSection(MetadataSectionType<T> section) {
        return section.equals(PackMetadataSection.forPackType(this.type)) ? (T) this.metadata : null;
    }

    @Override
    public void close() {}

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath(MODID, path); }
    private static String name(String path) { return MODID + ":" + path; }

    private static IoSupplier<InputStream> file(JsonElement json) {
        byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
        return () -> new ByteArrayInputStream(bytes);
    }

    private static IoSupplier<InputStream> file(String json) { return file(JsonParser.parseString(json.replace('\'', '"'))); }

    private static List<GolemType> types() { return Stream.of(GolemType.values()).filter(type -> !type.isHandMade()).toList(); }

    private static Map<Identifier, IoSupplier<InputStream>> assets() {
        Map<Identifier, IoSupplier<InputStream>> files = new TreeMap<>();
        Map<String, JsonObject> languages = new LinkedHashMap<>();
        for (GolemType type : GolemType.values()) {
            files.put(id("items/" + type.id() + "_statue.json"), file("{'model':{'type':'minecraft:special','base':'minecraft:item/template_copper_golem_statue',"
                    + "'model':{'type':'minecraft:copper_golem_statue','pose':'sitting','texture':'" + type.texture() + "'},"
                    + "'transformation':{'left_rotation':[0,0,0,1],'right_rotation':[0,0,0,1],'scale':[1,-1,-1],'translation':[0.5,1.5,0.5]}}}"));
            files.put(id("textures/item/" + type.id() + "_shard.png"), () -> picture(type, "shard"));
            files.put(id("textures/block/" + type.id() + "_shard_block.png"), () -> picture(type, "block"));
        }
        files.put(id("items/golem_grease.json"), file(grease()));
        for (GolemType type : types()) {
            String id = type.id();
            String shard = id + "_shard";
            files.put(id("items/" + shard + ".json"), file("{'model':{'type':'minecraft:model','model':'" + name("item/" + shard) + "'}}"));
            files.put(id("models/item/" + shard + ".json"), file("{'parent':'minecraft:item/generated','textures':{'layer0':'" + name("item/" + shard) + "'}}"));
            String block = id + "_shard_block";
            files.put(id("items/" + block + ".json"), file("{'model':{'type':'minecraft:model','model':'" + name("block/" + block) + "'}}"));
            files.put(id("models/block/" + block + ".json"), file("{'parent':'minecraft:block/cube_all','textures':{'all':'" + name("block/" + block) + "'}}"));
            files.put(id("blockstates/" + block + ".json"), file("{'variants':{'':{'model':'" + name("block/" + block) + "'}}}"));

            files.put(id("textures/entity/resource_golem/" + id + ".png"), () -> picture(type, "golem"));

            if (!type.fromJar()) addNames(languages, type);
        }
        languages.forEach((language, names) -> files.put(id("lang/" + language + ".json"), file(names)));
        return files;
    }

    private static void addNames(Map<String, JsonObject> languages, GolemType type) {
        type.names().forEach((language, name) -> addNames(languages.computeIfAbsent(language, l -> new JsonObject()), type.id(), name, false));
        String russian = type.names().getOrDefault("ru_ru", type.names().get("en_us"));
        addNames(languages.computeIfAbsent("ru_ru", l -> new JsonObject()), type.id(), russian, true);
    }

    private static void addNames(JsonObject names, String id, String name, boolean russian) {
        names.addProperty("golemtype." + MODID + "." + id, name);
        names.addProperty("item." + MODID + "." + id + "_statue", russian ? "Спящий голем: " + name : "Sleeping " + name + " Golem");
        names.addProperty("item." + MODID + "." + id + "_shard", russian ? "Осколок: " + name : name + " Shard");
        names.addProperty("block." + MODID + "." + id + "_shard_block", russian ? "Блок осколков: " + name : name + " Shard Block");
        names.addProperty("entity." + MODID + ".resource_golem." + id, russian ? "Ресурсный голем: " + name : name + " Resource Golem");
    }

    private static final int PLAIN_GREASE = 0xF2C65A;

    private static JsonObject grease() {
        JsonArray cases = new JsonArray();
        Set<GolemTrait> mixed = EnumSet.noneOf(GolemTrait.class);
        for (GolemType type : GolemType.values()) {
            if (type.additive() == null || !mixed.add(type.additive())) continue;
            JsonObject when = new JsonObject();
            when.addProperty("when", type.additive().id());
            when.add("model", flask(type.color()));
            cases.add(when);
        }
        JsonObject select = new JsonObject();
        select.addProperty("type", "minecraft:select");
        select.addProperty("property", "minecraft:component");
        select.addProperty("component", name("grease_additive"));
        select.add("cases", cases);
        select.add("fallback", flask(PLAIN_GREASE));
        JsonObject item = new JsonObject();
        item.add("model", select);
        return item;
    }

    private static JsonObject flask(int color) {
        JsonArray tints = new JsonArray();
        for (int tint : new int[] {0xFFFFFF, color}) {
            JsonObject constant = new JsonObject();
            constant.addProperty("type", "minecraft:constant");
            constant.addProperty("value", 0xFF000000 | tint);
            tints.add(constant);
        }
        JsonObject model = new JsonObject();
        model.addProperty("type", "minecraft:model");
        model.addProperty("model", name("item/golem_grease"));
        model.add("tints", tints);
        return model;
    }

    private static Map<Identifier, IoSupplier<InputStream>> data() {
        Map<Identifier, IoSupplier<InputStream>> files = new TreeMap<>();
        JsonArray statues = new JsonArray();
        JsonArray shards = new JsonArray();
        JsonArray blocks = new JsonArray();
        for (GolemType type : types()) {
            String shard = name(type.id() + "_shard");
            String block = name(type.id() + "_shard_block");
            statues.add(name(type.id() + "_statue"));
            shards.add(shard);
            blocks.add(block);
//? if >=26.3 {
            files.put(id("loot_table/blocks/" + type.id() + "_shard_block.json"), file("{'type':'minecraft:block','pools':[{'condition':{'type':'minecraft:survives_explosion'},"
                    + "'entries':[{'type':'minecraft:item','name':'" + block + "'}],'rolls':1}],'random_sequence':'" + name("blocks/" + type.id() + "_shard_block") + "'}"));
//?} else {
            /*files.put(id("loot_table/blocks/" + type.id() + "_shard_block.json"), file("{'type':'minecraft:block','pools':[{'conditions':[{'condition':'minecraft:survives_explosion'}],"
                    + "'entries':[{'type':'minecraft:item','name':'" + block + "'}],'rolls':1}],'random_sequence':'" + name("blocks/" + type.id() + "_shard_block") + "'}"));
*///?}
            recipe(files, type, type.id() + "_shard_block", "{'type':'minecraft:crafting_shaped','category':'misc','pattern':['###','###','###'],'key':{'#':'" + shard
                    + "'},'result':{'id':'" + block + "','count':1}}");
            if (type.smeltInput() == 1 && !type.smeltsTo().isTag()) {
                for (String kind : new String[] {"smelting", "blasting"}) {
                    recipe(files, type, type.id() + "_shard_" + kind, "{'type':'minecraft:" + kind + "','category':'misc','experience':0.1,'cookingtime':"
                            + (kind.equals("smelting") ? 200 : 100) + ",'ingredient':'" + shard + "','result':{'id':'" + type.smeltsTo().id()
                            + "','count':" + type.smeltCount() + "}}");
                }
            }
            recipe(files, type, type.id() + "_shard_from_block", "{'type':'minecraft:crafting_shapeless','category':'misc','ingredients':['" + block
                    + "'],'result':{'id':'" + shard + "','count':9}}");
        }
        for (GolemType type : GolemType.values()) {
            if (type.additive() == null) continue;
            recipe(files, type, "grease_with_" + type.id(), "{'type':'minecraft:crafting_shapeless','category':'misc','ingredients':['" + name("golem_grease") + "','"
                    + name(type.id() + "_shard") + "'],'result':{'id':'" + name("golem_grease") + "','count':1,'components':{'" + name("grease_additive") + "':'"
                    + type.additive().id() + "'}}}");
        }
        if (!shards.isEmpty()) {
            files.put(id("tags/item/statues.json"), tag(statues));
            files.put(id("tags/item/shards.json"), tag(shards));
            files.put(id("tags/item/shard_blocks.json"), tag(blocks));
            files.put(Identifier.withDefaultNamespace("tags/block/mineable/pickaxe.json"), tag(blocks));
        }
        return files;
    }

    private static IoSupplier<InputStream> tag(JsonArray values) {
        JsonObject tag = new JsonObject();
        tag.add("values", values);
        return file(tag);
    }

    private static void recipe(Map<Identifier, IoSupplier<InputStream>> files, GolemType type, String name, String json) {
        JsonObject recipe = JsonParser.parseString(json.replace('\'', '"')).getAsJsonObject();
        if (type.smeltsTo().isTag()) {
            recipe.add("neoforge:conditions", JsonParser.parseString("[{\"type\":\"neoforge:not\",\"value\":{\"type\":\"neoforge:tag_empty\",\"tag\":\""
                    + type.smeltsTo().id() + "\"}}]"));
        }
        files.put(id("recipe/" + name + ".json"), file(recipe));
    }

    private static InputStream picture(GolemType type, String template) throws IOException {
        BufferedImage grey = read(template);
        BufferedImage image = new BufferedImage(grey.getWidth(), grey.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int[] ramp = ramp(template.equals("block") ? muted(type.color()) : type.color());
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = grey.getRGB(x, y);
                if (pixel >>> 24 != 0) image.setRGB(x, y, 0xFF000000 | onRamp(ramp, (pixel & 0xFF) / GREY_PER_COLOR));
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return new ByteArrayInputStream(out.toByteArray());
    }

    private static BufferedImage read(String template) throws IOException {
        try (InputStream in = GeneratedPack.class.getResourceAsStream(TEMPLATES + template + ".png")) {
            if (in == null) throw new IOException("missing picture template " + template);
            BufferedImage image = ImageIO.read(in);
            if (image.getType() != BufferedImage.TYPE_4BYTE_ABGR) throw new IOException("template " + template + " is not RGBA");
            return image;
        }
    }

    private static int muted(int color) {
        int muted = 0;
        for (int shift = 0; shift <= 16; shift += 8) muted |= Math.round((color >> shift & 0xFF) * 0.68F) << shift;
        return muted;
    }

    private static int[] ramp(int color) {
        return new int[] {mix(color, 0x0A0612, 0.78F), mix(color, 0x0A0612, 0.74F), mix(color, 0x0A0612, 0.58F), mix(color, 0x0A0612, 0.42F),
                color, mix(color, 0xFFFFFF, 0.58F), mix(color, 0xFFFFFF, 0.85F)};
    }

    private static int onRamp(int[] ramp, float at) {
        int low = Math.clamp((int) at, 0, ramp.length - 2);
        return mix(ramp[low], ramp[low + 1], Math.clamp(at - low, 0.0F, 1.0F));
    }

    private static int mix(int a, int b, float part) {
        int mixed = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 0xFF;
            mixed |= Math.round(from + ((b >> shift & 0xFF) - from) * part) << shift;
        }
        return mixed;
    }
}
