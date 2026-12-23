package ua.soran57.resourcefulgolems.golem;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class GolemStatueItem extends Item {
    private final GolemType type;

    public GolemStatueItem(Item.Properties properties, GolemType type) {
        super(properties);
        this.type = type;
    }

    public GolemType type() {
        return this.type;
    }

    public static ItemStack statueOf(GolemType type, CompoundTag saved) {
        ItemStack statue = new ItemStack(type.statue());
        CompoundTag kept = new CompoundTag();
        float health = saved.getFloatOr("Health", (float) type.maxHealth());
        if (health < type.maxHealth() - 0.5F) kept.putFloat("Health", health);
        if (saved.getIntOr("wear", 0) > 0) kept.putInt("wear", saved.getIntOr("wear", 0));
        if (saved.getIntOr("forge_cooldown", 0) > 0) kept.putInt("forge_cooldown", saved.getIntOr("forge_cooldown", 0));
        if (saved.getIntOr("grease", 0) > 0) {
            kept.putInt("grease", saved.getIntOr("grease", 0));
            String additive = saved.getStringOr("additive", "");
            if (!additive.isEmpty()) kept.putString("additive", additive);
        }
        if (!kept.isEmpty()) statue.set(DataComponents.CUSTOM_DATA, CustomData.of(kept));
        saved.read("CustomName", ComponentSerialization.CODEC).ifPresent(name -> statue.set(DataComponents.CUSTOM_NAME, name));
        return statue;
    }

    private static void restore(ItemStack statue, ResourceGolem golem) {
        CustomData data = statue.get(DataComponents.CUSTOM_DATA);
        if (data != null) golem.restoreState(data.copyTag());
        Component name = statue.get(DataComponents.CUSTOM_NAME);
        if (name != null) golem.setCustomName(name);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        BlockPos clicked = context.getClickedPos();
        BlockPos pos = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty() ? clicked : clicked.relative(context.getClickedFace());
        Player player = context.getPlayer();
        ResourceGolem golem = place(level, pos, this.type, player, player == null ? 0.0F : player.getYRot() + 180.0F);
        if (golem == null) return InteractionResult.FAIL;
        restore(context.getItemInHand(), golem);
        context.getItemInHand().consume(1, player);
        level.playSound(null, pos, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
        return InteractionResult.SUCCESS;
    }

    public static @Nullable ResourceGolem place(ServerLevel level, BlockPos pos, GolemType type, @Nullable Player owner, float yRot) {
        ResourceGolem golem = ModRegistries.RESOURCE_GOLEM.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (golem == null) return null;
        golem.setGolemType(type);
        golem.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yRot, 0.0F);
        golem.setYHeadRot(yRot);
        golem.setYBodyRot(yRot);
        golem.setAsleep(true);
        if (owner != null) golem.setOwnerUuid(owner.getUUID());
        if (!level.noCollision(golem)) return null;
        level.addFreshEntity(golem);
        return golem;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (owner instanceof ServerPlayer player) Discoveries.found(player, this.type);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("tooltip.resourcefulgolems.golem.tier", this.type.tier()).withStyle(ChatFormatting.GRAY));
        builder.accept(Component.translatable("tooltip.resourcefulgolems.golem.stats",
                (int) this.type.maxHealth(), (int) this.type.armor()).withStyle(ChatFormatting.DARK_AQUA));
        builder.accept(Component.translatable("tooltip.resourcefulgolems.golem.source",
                this.type.sourceText()).withStyle(ChatFormatting.DARK_GREEN));
        for (Component trait : this.type.traitLines()) builder.accept(trait.copy().withStyle(ChatFormatting.GOLD));
        builder.accept(Component.translatable("tooltip.resourcefulgolems.statue.howto").withStyle(ChatFormatting.DARK_GRAY));
    }
}
