package ua.soran57.resourcefulgolems.client;

import java.util.List;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.ConfigValue<List<? extends String>> CODEX_BOOKMARKS = BUILDER
            .comment("Pages of the Golem Codex with a bookmark. The book fills this in by itself.")
            .defineListAllowEmpty("codexBookmarks", List.of(), () -> "", value -> value instanceof String);

    public static final ModConfigSpec.BooleanValue CODEX_PAGE_TURNING = BUILDER
            .comment("Whether the pages of the Golem Codex turn with an animation.")
            .define("codexPageTurning", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private ClientConfig() {}
}
