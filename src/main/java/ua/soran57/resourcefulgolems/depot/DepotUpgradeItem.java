package ua.soran57.resourcefulgolems.depot;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

public class DepotUpgradeItem extends Item {
    private final DepotUpgrade upgrade;

    public DepotUpgradeItem(Item.Properties properties, DepotUpgrade upgrade) {
        super(properties);
        this.upgrade = upgrade;
    }

    public DepotUpgrade upgrade() {
        return this.upgrade;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("tooltip.resourcefulgolems.upgrade." + this.upgrade.id()).withStyle(ChatFormatting.GRAY));
        builder.accept(Component.translatable("tooltip.resourcefulgolems.upgrade.howto").withStyle(ChatFormatting.DARK_GRAY));
    }
}
