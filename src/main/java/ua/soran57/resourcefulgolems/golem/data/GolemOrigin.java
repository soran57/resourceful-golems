package ua.soran57.resourcefulgolems.golem.data;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

public record GolemOrigin(@Nullable String soak, @Nullable String wild, @Nullable String lightning, boolean ruins, @Nullable Identifier trophy) {
    public static final GolemOrigin NONE = new GolemOrigin(null, null, null, false, null);
    public static final String CAVES = "caves";

    static GolemOrigin read(JsonObject json) {
        if (!json.has("obtain")) return NONE;
        JsonObject obtain = GsonHelper.getAsJsonObject(json, "obtain");
        String trophy = GsonHelper.getAsString(obtain, "trophy", "");
        return new GolemOrigin(text(obtain, "soak"), text(obtain, "wild"), text(obtain, "lightning"),
                GsonHelper.getAsBoolean(obtain, "ruins", false), trophy.isEmpty() ? null : Identifier.parse(trophy));
    }

    private static @Nullable String text(JsonObject json, String key) {
        if (!json.has(key)) return null;
        String value = GsonHelper.getAsString(json, key);
        if (!value.equals(CAVES)) Identifier.parse(value.startsWith("#") ? value.substring(1) : value);
        return value;
    }

    public boolean isStarter() { return this.soak != null || this.wild != null || this.lightning != null || this.ruins; }

    public List<Component> lines() {
        List<Component> lines = new ArrayList<>();
        if (this.soak != null) lines.add(Component.translatable("origin.resourcefulgolems.soak", block(this.soak)));
        if (this.lightning != null) lines.add(Component.translatable("origin.resourcefulgolems.lightning", block(this.lightning)));
        if (this.wild != null) {
            lines.add(this.wild.equals(CAVES) ? Component.translatable("origin.resourcefulgolems.caves")
                    : Component.translatable("origin.resourcefulgolems.wild", biome(this.wild)));
        }
        if (this.ruins) lines.add(Component.translatable("origin.resourcefulgolems.ruins"));
        if (this.trophy != null) {
            Component name = BuiltInRegistries.ENTITY_TYPE.getOptional(this.trophy).map(type -> (Component) type.getDescription())
                    .orElseGet(() -> Component.literal(this.trophy.toString()));
            lines.add(Component.translatable("origin.resourcefulgolems.trophy", name));
        }
        return lines;
    }

    private static Component block(String name) {
        if (name.startsWith("#")) return Component.literal(name);
        return BuiltInRegistries.BLOCK.getOptional(Identifier.parse(name)).map(Block::getName).orElseGet(() -> Component.literal(name));
    }

    private static Component biome(String name) {
        boolean tag = name.startsWith("#");
        Identifier id = Identifier.parse(tag ? name.substring(1) : name);
        String key = (tag ? "tag.worldgen.biome." : "biome.") + id.getNamespace() + "." + id.getPath().replace('/', '.');
        return Component.translatableWithFallback(key, id.getPath().replace('_', ' '));
    }
}
