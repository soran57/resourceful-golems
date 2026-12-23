package ua.soran57.resourcefulgolems.client.render;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.item.GolemCapsuleItem;

public record GolemTint() implements ItemTintSource {
    private static final int COPPER = 0xE3826C;
    public static final MapCodec<GolemTint> MAP_CODEC = MapCodec.unit(new GolemTint());

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        GolemType type = GolemCapsuleItem.getGolemType(stack);
        return 0xFF000000 | (type == null ? COPPER : type.color());
    }

    @Override
    public MapCodec<GolemTint> type() { return MAP_CODEC; }
}
