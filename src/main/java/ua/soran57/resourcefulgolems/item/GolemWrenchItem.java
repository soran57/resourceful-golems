package ua.soran57.resourcefulgolems.item;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import ua.soran57.resourcefulgolems.golemforge.GolemForgeBlock;
import ua.soran57.resourcefulgolems.golemforge.GolemForgeBlockEntity;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;
import ua.soran57.resourcefulgolems.machine.MultiblockBlock;
import ua.soran57.resourcefulgolems.machine.StructurePartBlock;

public class GolemWrenchItem extends Item {
    public GolemWrenchItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof ResourceGolem golem) || !player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (!golem.isOwnedByOrUnowned(player)) {
            if (player.level() instanceof ServerLevel) {
                player.sendOverlayMessage(Component.translatable("message.resourcefulgolems.not_owner"));
            }
            return InteractionResult.FAIL;
        }
        if (player.level() instanceof ServerLevel sl) {
            golem.putToSleep(sl);
            player.sendOverlayMessage(Component.translatable("message.resourcefulgolems.wrench.extracted"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        if (level.getBlockEntity(pos) instanceof GolemForgeBlockEntity forge) {
            if (!level.isClientSide()) {
                List<ResourceGolem> nearby = level.getEntitiesOfClass(ResourceGolem.class, new AABB(pos).inflate(GolemForgeBlock.GOLEM_RANGE), LivingEntity::isAlive);
                List<GolemType> types = nearby.stream().map(ResourceGolem::getGolemType).distinct().toList();
                if (types.size() < 2) {
                    forge.setPreferredPair(null, null);
                    player.sendOverlayMessage(Component.translatable("message.resourcefulgolems.wrench.pair_cleared"));
                } else {
                    GolemType curA = forge.getPreferredA();
                    GolemType curB = forge.getPreferredB();
                    int idxA = curA == null ? -1 : types.indexOf(curA);
                    int idxB = curB == null ? -1 : types.indexOf(curB);
                    int nextA = idxA < 0 ? 0 : idxA;
                    int nextB = idxB < 0 ? 1 : idxB + 1;
                    if (nextB >= types.size()) {
                        nextA++;
                        nextB = nextA + 1;
                    }
                    if (nextA >= types.size() - 1) {
                        nextA = 0;
                        nextB = 1;
                    }
                    forge.setPreferredPair(types.get(nextA), types.get(nextB));
                    player.sendOverlayMessage(Component.translatable("message.resourcefulgolems.wrench.pair_set",
                            Component.translatable("golemtype.resourcefulgolems." + types.get(nextA).id()),
                            Component.translatable("golemtype.resourcefulgolems." + types.get(nextB).id())));
                }
                level.playSound(null, pos, SoundEvents.COPPER_DOOR_OPEN, SoundSource.BLOCKS, 0.5F, 1.6F);
            }
            return InteractionResult.SUCCESS;
        }

        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && !(state.getBlock() instanceof StructurePartBlock) && state.getBlock().getDescriptionId().contains("resourcefulgolems")) {
            if (!level.isClientSide()) {
                if (state.getValueOrElse(MultiblockBlock.FORMED, false)) {
                    if (player != null) player.sendOverlayMessage(Component.translatable("message.resourcefulgolems.wrench.formed"));
                    return InteractionResult.SUCCESS;
                }
                level.setBlock(pos, state.rotate(Rotation.CLOCKWISE_90), 3);
                level.playSound(null, pos, SoundEvents.COPPER_DOOR_CLOSE, SoundSource.BLOCKS, 0.5F, 1.5F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("tooltip.resourcefulgolems.wrench.1").withStyle(ChatFormatting.GRAY));
        builder.accept(Component.translatable("tooltip.resourcefulgolems.wrench.2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
