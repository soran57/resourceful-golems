package ua.soran57.resourcefulgolems.vault;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class ShardVaultItem extends BlockItem {
    public ShardVaultItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        VaultContents contents = stack.getOrDefault(ModRegistries.VAULT_CONTENTS.get(), VaultContents.EMPTY);
        Component line = contents.isEmpty() ? Component.translatable("tooltip.resourcefulgolems.shard_vault")
                : Component.translatable("tooltip.resourcefulgolems.shard_vault.filled",
                        contents.shards().values().stream().mapToInt(Integer::intValue).sum(), contents.shards().size());
        builder.accept(line.copy().withStyle(ChatFormatting.GRAY));
    }
}
