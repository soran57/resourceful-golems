package ua.soran57.resourcefulgolems.item;

import java.util.function.Consumer;

import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueOutput;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;

public class GolemCapsuleItem extends Item {
    private static final Logger LOGGER = LogUtils.getLogger();

    public GolemCapsuleItem(Item.Properties properties) {
        super(properties);
    }

    public static boolean hasGolem(ItemStack stack) {
        return stack.has(DataComponents.ENTITY_DATA);
    }

    public static @Nullable GolemType getGolemType(ItemStack stack) {
        TypedEntityData<EntityType<?>> data = stack.get(DataComponents.ENTITY_DATA);
        if (data == null) return null;
        CompoundTag tag = data.copyTagWithoutId();
        if (!tag.contains("golem_type")) return null;
        return GolemType.findById(tag.getStringOr("golem_type", ""));
    }

    public static void clear(ItemStack stack) {
        stack.remove(DataComponents.ENTITY_DATA);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (hasGolem(stack)) return InteractionResult.PASS;
        if (!(target instanceof ResourceGolem) && !(target instanceof CopperGolem)) return InteractionResult.PASS;
        if (target instanceof ResourceGolem rg && !rg.isOwnedByOrUnowned(player)) {
            if (player.level() instanceof ServerLevel) {
                player.sendOverlayMessage(Component.translatable("message.resourcefulgolems.not_owner"));
            }
            return InteractionResult.FAIL;
        }
        if (player.level() instanceof ServerLevel sl) {
            target.stopRiding();
            target.ejectPassengers();
            if (target instanceof Leashable leashable && leashable.isLeashed()) leashable.dropLeash();
            try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(target.problemPath(), LOGGER)) {
                TagValueOutput output = TagValueOutput.createWithContext(reporter, target.registryAccess());
                target.save(output);
                CompoundTag tag = output.buildResult();
                tag.remove("UUID");
                tag.remove("Pos");
                tag.remove("Motion");
                tag.remove("depot_pos");
                tag.remove("Passengers");
                tag.remove("leash");
                tag.remove("wild");
                player.getItemInHand(hand).set(DataComponents.ENTITY_DATA, TypedEntityData.of(target.getType(), tag));
                target.discard();
                sl.playSound(null, player.blockPosition(), SoundEvents.COPPER_DOOR_CLOSE, SoundSource.PLAYERS, 0.9F, 1.3F);
                player.sendOverlayMessage(Component.translatable("message.resourcefulgolems.capsule.captured", target.getDisplayName()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (!hasGolem(stack)) return InteractionResult.PASS;
        Level level = context.getLevel();
        if (level instanceof ServerLevel sl) {
            TypedEntityData<EntityType<?>> data = stack.get(DataComponents.ENTITY_DATA);
            if (data == null) return InteractionResult.FAIL;
            CompoundTag tag = data.copyTagWithoutId();
            Entity entity = EntityType.loadEntityRecursive(data.type(), tag, sl, EntitySpawnReason.LOAD, EntityProcessor.NOP);
            if (entity == null) return InteractionResult.FAIL;
            BlockPos spawnPos = context.getClickedPos().relative(context.getClickedFace());
            entity.snapTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5,
                    context.getPlayer() != null ? context.getPlayer().getYRot() + 180.0F : 0.0F, 0.0F);
            if (entity instanceof ResourceGolem rg && rg.getOwnerUuid() == null && context.getPlayer() != null) {
                rg.setOwnerUuid(context.getPlayer().getUUID());
            }
            if (!sl.addFreshEntity(entity)) return InteractionResult.FAIL;
            sl.playSound(null, spawnPos, SoundEvents.COPPER_DOOR_OPEN, SoundSource.PLAYERS, 0.9F, 1.2F);
            clear(stack);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        TypedEntityData<EntityType<?>> data = stack.get(DataComponents.ENTITY_DATA);
        if (data == null) {
            builder.accept(Component.translatable("tooltip.resourcefulgolems.capsule.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        GolemType type = getGolemType(stack);
        if (type != null) {
            builder.accept(Component.translatable("entity.resourcefulgolems.resource_golem." + type.id()).withStyle(ChatFormatting.AQUA));
            CompoundTag tag = data.copyTagWithoutId();
            int cd = tag.getIntOr("forge_cooldown", 0);
            if (cd > 0) {
                builder.accept(Component.translatable("message.resourcefulgolems.scanner.cooldown", cd / 20).withStyle(ChatFormatting.YELLOW));
            }
            if (tag.getIntOr("grease", 0) > 0) {
                builder.accept(Component.translatable("tooltip.resourcefulgolems.greased").withStyle(ChatFormatting.GOLD));
            }
        } else {
            builder.accept(Component.translatable("tooltip.resourcefulgolems.capsule.copper").withStyle(ChatFormatting.GOLD));
        }
    }
}
