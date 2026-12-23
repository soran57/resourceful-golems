package ua.soran57.resourcefulgolems.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.golem.data.GolemTrait;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class GolemGreaseItem extends Item {
    public GolemGreaseItem(Item.Properties properties) {
        super(properties);
    }

    public static @Nullable GolemTrait additive(ItemStack stack) { return stack.get(ModRegistries.GREASE_ADDITIVE.get()); }

    public static ItemStack with(@Nullable GolemTrait additive) {
        ItemStack stack = new ItemStack(ModRegistries.GOLEM_GREASE.get());
        if (additive != null) stack.set(ModRegistries.GREASE_ADDITIVE.get(), additive);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        GolemTrait additive = additive(stack);
        if (additive != null) builder.accept(additive.describe().copy().withStyle(ChatFormatting.GOLD));
        builder.accept(Component.translatable("tooltip.resourcefulgolems.grease").withStyle(ChatFormatting.GRAY));
        if (additive == null) builder.accept(Component.translatable("tooltip.resourcefulgolems.grease.mix").withStyle(ChatFormatting.DARK_GRAY));
    }
}
