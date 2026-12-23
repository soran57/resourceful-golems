package ua.soran57.resourcefulgolems.golem.data;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;

final class GolemFiles {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FOLDER = "/resourcefulgolems/golems/";
    private static final String README = "README.txt";
    private static final Pattern ID = Pattern.compile("[a-z0-9_]+");
    private static final int MAX_TYPES = 255;

    private GolemFiles() {}

    static Map<String, GolemType> load() {
        Map<String, GolemType> types = new LinkedHashMap<>();
        for (JsonElement entry : (JsonArray) readOwn("index.json")) {
            String id = entry.getAsString();
            types.put(id, GolemType.parse(id, types.size(), true, readOwn(id + ".json").getAsJsonObject()));
        }
        for (Path file : customFiles()) {
            String id = file.getFileName().toString().replace(".json", "");
            try (Reader reader = Files.newBufferedReader(file)) {
                if (!ID.matcher(id).matches()) throw new IllegalArgumentException("the file name may only have a-z, 0-9 and _");
                GolemType old = types.get(id);
                if (old == null && types.size() >= MAX_TYPES) throw new IllegalArgumentException("there are already " + MAX_TYPES + " golem types");
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                types.put(id, GolemType.parse(id, old != null ? old.ordinal() : types.size(), false, json));
            } catch (IOException | RuntimeException e) {
                LOGGER.error("Skipping golem file {}: {}", file, e.getMessage());
            }
        }
        LOGGER.info("Found {} golem types", types.size());
        return types;
    }

    private static JsonElement readOwn(String name) {
        try (InputStream in = GolemFiles.class.getResourceAsStream(FOLDER + name)) {
            if (in == null) throw new IllegalStateException("missing " + FOLDER + name);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("can't read " + FOLDER + name, e);
        }
    }

    private static List<Path> customFiles() {
        Path folder = FMLPaths.CONFIGDIR.get().resolve("resourcefulgolems").resolve("golems");
        try {
            Files.createDirectories(folder);
            try (InputStream readme = GolemFiles.class.getResourceAsStream(FOLDER + README)) {
                if (readme != null && Files.notExists(folder.resolve(README))) Files.copy(readme, folder.resolve(README));
            }
            try (Stream<Path> files = Files.list(folder)) {
                return files.filter(file -> file.getFileName().toString().endsWith(".json")).sorted().toList();
            }
        } catch (IOException e) {
            LOGGER.error("Can't read golem files from {}", folder, e);
            return List.of();
        }
    }
}
