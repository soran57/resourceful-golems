package ua.soran57.resourcefulgolems.golemforge;

import java.util.List;
import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public record ForgeCondition(Kind kind, String arg) {
    public static final int BLOCK_RADIUS = 3;
    public static final int ENTITY_RADIUS = 8;

    public enum Kind {
        BELOW_ZERO, HIGH_UP, NEAR_WATER, NETHER, END,
        DAY, NIGHT, FULL_MOON, RAIN, THUNDER, DARK, SHRIEKING,
        NEAR(true), BIOME(true), ENTITY(true);

        private final boolean takesArgument;

        Kind() { this(false); }
        Kind(boolean takesArgument) { this.takesArgument = takesArgument; }

        public String key() { return this.name().toLowerCase(Locale.ROOT); }
    }

    public static ForgeCondition of(Kind kind) { return new ForgeCondition(kind, ""); }

    public static ForgeCondition parse(String text) {
        int colon = text.indexOf(':');
        String word = colon < 0 ? text : text.substring(0, colon);
        String arg = colon < 0 ? "" : text.substring(colon + 1);
        for (Kind kind : Kind.values()) {
            if (!kind.key().equalsIgnoreCase(word)) continue;
            if (kind.takesArgument == arg.isEmpty()) break;
            if (kind.takesArgument) Identifier.parse(arg.startsWith("#") ? arg.substring(1) : arg);
            return new ForgeCondition(kind, arg);
        }
        throw new IllegalArgumentException("unknown condition '" + text + "'");
    }

    public static List<ForgeCondition> parseAll(List<String> texts) {
        return texts.stream().filter(text -> !text.equalsIgnoreCase("anywhere")).map(ForgeCondition::parse).toList();
    }

    public String text() { return this.arg.isEmpty() ? this.kind.key() : this.kind.key() + ":" + this.arg; }

    public boolean test(Level level, BlockPos pos) {
        return switch (this.kind) {
            case BELOW_ZERO -> pos.getY() < 0;
            case HIGH_UP -> pos.getY() >= 100;
            case NEAR_WATER -> BlockPos.betweenClosedStream(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))
                    .anyMatch(near -> level.getFluidState(near).is(FluidTags.WATER));
            case NETHER -> level.dimension() == Level.NETHER;
            case END -> level.dimension() == Level.END;
            case DAY -> level.isBrightOutside();
            case NIGHT -> level.isDarkOutside();
            case FULL_MOON -> level.isDarkOutside()
                    && level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, pos) == MoonPhase.FULL_MOON;
            case RAIN -> level.isRaining();
            case THUNDER -> level.isThundering();
            case DARK -> level.getMaxLocalRawBrightness(pos.above()) <= 7;
            case SHRIEKING -> BlockPos.betweenClosedStream(pos.offset(-8, -4, -8), pos.offset(8, 4, 8))
                    .anyMatch(near -> level.getBlockState(near).getBlock() instanceof SculkShriekerBlock
                            && level.getBlockState(near).getValue(SculkShriekerBlock.SHRIEKING));
            case NEAR -> BlockPos.betweenClosedStream(pos.offset(-BLOCK_RADIUS, -2, -BLOCK_RADIUS), pos.offset(BLOCK_RADIUS, 2, BLOCK_RADIUS))
                    .anyMatch(near -> isBlock(level.getBlockState(near), this.arg));
            case BIOME -> this.arg.startsWith("#")
                    ? level.getBiome(pos).is(TagKey.create(Registries.BIOME, Identifier.parse(this.arg.substring(1))))
                    : level.getBiome(pos).is(Identifier.parse(this.arg));
            case ENTITY -> !level.getEntities((Entity) null, new AABB(pos).inflate(ENTITY_RADIUS),
                    entity -> entity.isAlive() && BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).equals(Identifier.parse(this.arg))).isEmpty();
        };
    }

    public static boolean isBlock(BlockState state, String name) {
        if (name.startsWith("#")) return state.is(TagKey.create(Registries.BLOCK, Identifier.parse(name.substring(1))));
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(Identifier.parse(name));
    }

    public Component describe() {
        String key = "condition.resourcefulgolems." + this.kind.key();
        return this.kind.takesArgument ? Component.translatable(key, this.argumentName()) : Component.translatable(key);
    }

    public Component hint() { return Component.translatable("hint.resourcefulgolems." + this.kind.key()); }

    private Component argumentName() {
        boolean tag = this.arg.startsWith("#");
        Identifier id = Identifier.parse(tag ? this.arg.substring(1) : this.arg);
        String suffix = id.getNamespace() + "." + id.getPath().replace('/', '.');
        if (tag) {
            String registry = this.kind == Kind.BIOME ? "tag.worldgen.biome." : "tag.block.";
            return Component.translatableWithFallback(registry + suffix, "#" + id.getPath());
        }
        MutableComponent name = switch (this.kind) {
            case NEAR -> BuiltInRegistries.BLOCK.getOptional(id).map(Block::getName).orElseGet(() -> Component.literal(id.toString()));
            case ENTITY -> BuiltInRegistries.ENTITY_TYPE.getOptional(id).map(type -> type.getDescription().copy())
                    .orElseGet(() -> Component.literal(id.toString()));
            default -> Component.translatableWithFallback("biome." + suffix, id.getPath().replace('_', ' '));
        };
        return name;
    }

    public static Component join(List<Component> parts) {
        if (parts.isEmpty()) return Component.translatable("condition.resourcefulgolems.anywhere");
        MutableComponent joined = parts.getFirst().copy();
        for (Component part : parts.subList(1, parts.size())) joined.append(", ").append(part);
        return joined;
    }
}
