package ua.soran57.resourcefulgolems.guild;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import ua.soran57.resourcefulgolems.golem.GolemStatueItem;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.item.GolemCapsuleItem;
import ua.soran57.resourcefulgolems.machine.Blueprint;
import ua.soran57.resourcefulgolems.machine.MultiblockBlock;
import ua.soran57.resourcefulgolems.registry.ModRegistries;
//? if <26.3 {
/*import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;
*///?}

public class GolemGuildBlock extends MultiblockBlock {
    public GolemGuildBlock(BlockBehaviour.Properties properties) {
        super(properties, () -> ModRegistries.GOLEM_GUILD_BE.get());
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof GolemGuildBlockEntity guild && guild.isFormed()) {
            return houseGolem(guild, stack, player);
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    public static InteractionResult houseGolem(GolemGuildBlockEntity guild, ItemStack stack, Player player) {
        GolemType type;
        if (stack.getItem() instanceof GolemStatueItem statue) type = statue.type();
        else if (stack.getItem() instanceof GolemCapsuleItem && GolemCapsuleItem.hasGolem(stack)) type = GolemCapsuleItem.getGolemType(stack);
        else return InteractionResult.TRY_WITH_EMPTY_HAND;

        if (type == null) return InteractionResult.TRY_WITH_EMPTY_HAND;
        ItemStack statue = stack.getItem() instanceof GolemStatueItem ? stack.copyWithCount(1)
                : GolemStatueItem.statueOf(type, stack.get(DataComponents.ENTITY_DATA).copyTagWithoutId());
        if (!guild.addGolem(statue)) {
            player.sendOverlayMessage(Component.translatable("message.resourcefulgolems.guild.full"));
            return InteractionResult.SUCCESS;
        }
        if (stack.getItem() instanceof GolemCapsuleItem) GolemCapsuleItem.clear(stack);
        else stack.consume(1, player);
        player.sendOverlayMessage(Component.translatable("message.resourcefulgolems.guild.added", guild.getGolemCount(), guild.maxGolems()));
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(FORMED) && state.getValue(LIT) && random.nextDouble() < 0.3) {
            Vec3 top = Blueprint.GUILD.smoke(pos, state.getValue(FACING));
            level.addParticle(ParticleTypes.HAPPY_VILLAGER,
                    top.x + (random.nextDouble() - 0.5) * 1.4, top.y, top.z + (random.nextDouble() - 0.5) * 1.4, 0.0, 0.02, 0.0);
        }
    }
//? if <26.3 {

    /*@Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(GolemGuildBlock::new);
    }
*///?}
}
