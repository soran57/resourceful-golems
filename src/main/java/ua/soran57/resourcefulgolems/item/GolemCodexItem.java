package ua.soran57.resourcefulgolems.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import ua.soran57.resourcefulgolems.client.ClientHooks;

public class GolemCodexItem extends Item {
    public GolemCodexItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            ClientHooks.openCodex();
        }
        return InteractionResult.SUCCESS;
    }
}
