package ua.soran57.resourcefulgolems.golem.data;

import java.util.Comparator;
import java.util.stream.StreamSupport;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

public record ItemRef(Identifier id, boolean isTag) {
    static ItemRef parse(String text) {
        return text.startsWith("#") ? new ItemRef(Identifier.parse(text.substring(1)), true) : new ItemRef(Identifier.parse(text), false);
    }

    public TagKey<Item> tag() { return TagKey.create(Registries.ITEM, this.id); }

    public @Nullable Item resolve() {
        if (this.isTag) {
            return StreamSupport.stream(BuiltInRegistries.ITEM.getTagOrEmpty(this.tag()).spliterator(), false).map(Holder::value)
                    .min(Comparator.comparing(item -> BuiltInRegistries.ITEM.getKey(item))).orElse(null);
        }
        return BuiltInRegistries.ITEM.getOptional(this.id).filter(item -> item != Items.AIR).orElse(null);
    }

    public @Nullable Block resolveBlock(boolean deepslate) {
        if (!this.isTag) return BuiltInRegistries.BLOCK.getOptional(this.id).orElse(null);
        return StreamSupport.stream(BuiltInRegistries.BLOCK.getTagOrEmpty(TagKey.create(Registries.BLOCK, this.id)).spliterator(), false).map(Holder::value)
                .min(Comparator.<Block, Boolean>comparing(block -> BuiltInRegistries.BLOCK.getKey(block).getPath().contains("deepslate") != deepslate)
                        .thenComparing(block -> BuiltInRegistries.BLOCK.getKey(block).getPath().length())
                        .thenComparing(block -> BuiltInRegistries.BLOCK.getKey(block))).orElse(null);
    }

    public boolean matches(ItemStack stack) {
        return this.isTag ? stack.is(this.tag()) : BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(this.id);
    }

    @Override
    public String toString() { return (this.isTag ? "#" : "") + this.id; }
}
