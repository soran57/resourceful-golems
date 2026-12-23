package ua.soran57.resourcefulgolems.golem.data;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

public final class GolemSource {
    private static final int ICONS_PER_TAG = 2;

    private final Identifier id;
    private final @Nullable TagKey<Block> blocks;
    private final @Nullable TagKey<Fluid> fluid;
    private @Nullable Block block;

    private GolemSource(Identifier id, @Nullable TagKey<Block> blocks, @Nullable TagKey<Fluid> fluid) {
        this.id = id;
        this.blocks = blocks;
        this.fluid = fluid;
    }

    static GolemSource parse(String text) {
        if (text.startsWith("#")) {
            Identifier id = Identifier.parse(text.substring(1));
            return new GolemSource(id, TagKey.create(Registries.BLOCK, id), null);
        }
        if (text.startsWith("fluid:")) {
            Identifier id = Identifier.parse(text.substring("fluid:".length()));
            return new GolemSource(id, null, TagKey.create(Registries.FLUID, id));
        }
        return new GolemSource(Identifier.parse(text), null, null);
    }

    private Block block() {
        if (this.block == null) this.block = BuiltInRegistries.BLOCK.getOptional(this.id).orElse(Blocks.AIR);
        return this.block;
    }

    boolean matches(BlockState state) {
        if (this.blocks != null) return state.is(this.blocks);
        if (this.fluid != null) return state.getFluidState().is(this.fluid);
        return this.block() != Blocks.AIR && state.is(this.block());
    }

    List<ItemStack> icons() {
        if (this.fluid != null) {
            if (this.fluid.equals(FluidTags.WATER)) return List.of(new ItemStack(Items.WATER_BUCKET));
            return this.fluid.equals(FluidTags.LAVA) ? List.of(new ItemStack(Items.LAVA_BUCKET)) : List.of();
        }
        List<ItemStack> icons = new ArrayList<>();
        if (this.blocks == null) {
            add(icons, this.block());
        } else {
            for (Holder<Block> holder : BuiltInRegistries.BLOCK.getTagOrEmpty(this.blocks)) {
                add(icons, holder.value());
                if (icons.size() == ICONS_PER_TAG) break;
            }
        }
        return icons;
    }

    private static void add(List<ItemStack> icons, Block block) {
        Item item = block.asItem();
        if (item != Items.AIR) icons.add(new ItemStack(item));
    }
}
