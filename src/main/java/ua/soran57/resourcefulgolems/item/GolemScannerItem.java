package ua.soran57.resourcefulgolems.item;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import ua.soran57.resourcefulgolems.Config;
import ua.soran57.resourcefulgolems.depot.DepotUpgrade;
import ua.soran57.resourcefulgolems.depot.GolemDepotBlockEntity;
import ua.soran57.resourcefulgolems.energy.EnergyCellBlockEntity;
import ua.soran57.resourcefulgolems.golemforge.ForgeRecipe;
import ua.soran57.resourcefulgolems.golemforge.GolemForgeBlock;
import ua.soran57.resourcefulgolems.golemforge.GolemForgeBlockEntity;
import ua.soran57.resourcefulgolems.golem.Discoveries;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;
import ua.soran57.resourcefulgolems.guild.GolemGuildBlockEntity;
import ua.soran57.resourcefulgolems.machine.MachineBlockEntity;
import ua.soran57.resourcefulgolems.machine.MultiblockBlockEntity;
import ua.soran57.resourcefulgolems.machine.StructurePartBlock;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class GolemScannerItem extends Item {
    private static final String KEY = "message.resourcefulgolems.scanner.";

    public GolemScannerItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof ResourceGolem golem)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) {
            header(sp, golem.getDisplayName());
            line(sp, "tier", golem.getGolemType().tier());
            line(sp, "hp", Math.round(golem.getHealth()), Math.round(golem.getMaxHealth()));
            line(sp, "shard", golem.getGolemType().shard().getName(golem.getGolemType().shard().getDefaultInstance()));
            line(sp, "cooldown", golem.getForgeCooldown() / 20);
            line(sp, "wear", golem.getWear().describe());
            line(sp, "grease", golem.getGreaseTicks() / 1200);
            if (golem.getAdditive() != null) sp.sendSystemMessage(golem.getAdditive().describe().copy().withStyle(ChatFormatting.GOLD));
            if (golem.getSuperchargedTicks() > 0) {
                line(sp, "supercharged", golem.getSuperchargedTicks() / 20);
            }
            BlockPos depot = golem.getDepotPos();
            line(sp, "depot", depot == null ? Component.translatable(KEY + "none") : Component.literal(depot.toShortString()));
            for (Component trait : golem.getGolemType().traitLines()) sp.sendSystemMessage(trait.copy().withStyle(ChatFormatting.GRAY));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(context.getPlayer() instanceof ServerPlayer sp)) {
            return level.getBlockEntity(pos) != null ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        BlockState clicked = level.getBlockState(pos);
        BlockEntity target = clicked.is(ModRegistries.STRUCTURE_PART.get()) ? StructurePartBlock.controller(level, pos, clicked) : null;
        if (target == null) target = level.getBlockEntity(pos);
        if (target instanceof MachineBlockEntity machine) {
            header(sp, machine.getDisplayName());
            int missing = machine instanceof MultiblockBlockEntity controller ? controller.countMissing() : 0;
            if (missing > 0) line(sp, "missing", missing);
            else line(sp, "status", machine.status().label());
            if (machine.energy.getCapacityAsInt() > 0) line(sp, "energy", machine.getEnergyStored(), machine.energy.getCapacityAsInt());
            if (machine instanceof GolemGuildBlockEntity guild) line(sp, "occupants", guild.getGolemCount(), guild.maxGolems());
            if (machine instanceof GolemDepotBlockEntity depot) {
                line(sp, "occupants", depot.getOccupantCount(), depot.maxOccupants());
                for (String occupant : depot.describeOccupants()) {
                    String[] parts = occupant.split(":", 2);
                    sp.sendSystemMessage(Component.literal("  - ").append(Component.translatable("golemtype.resourcefulgolems." + parts[0]))
                            .append(" " + parts[1] + "%").withStyle(ChatFormatting.GRAY));
                }
                line(sp, "upgrades", depot.upgradeCount(DepotUpgrade.SPEED), depot.upgradeCount(DepotUpgrade.YIELD),
                        depot.upgradeCount(DepotUpgrade.CAPACITY), depot.upgradeCount(DepotUpgrade.COOLANT), depot.maxUpgrades());
            }
            return InteractionResult.SUCCESS;
        }
        if (target instanceof EnergyCellBlockEntity cell) {
            header(sp, level.getBlockState(pos).getBlock().getName());
            line(sp, "energy", cell.getEnergyStored(), EnergyCellBlockEntity.CAPACITY);
            return InteractionResult.SUCCESS;
        }
        if (target instanceof GolemForgeBlockEntity forge) {
            header(sp, level.getBlockState(pos).getBlock().getName());
            line(sp, "energy", forge.getEnergyStored(), GolemForgeBlockEntity.CAPACITY);
            List<ResourceGolem> golems = level.getEntitiesOfClass(ResourceGolem.class, new AABB(pos).inflate(GolemForgeBlock.GOLEM_RANGE), LivingEntity::isAlive);
            long rested = golems.stream().filter(g -> g.getForgeCooldown() == 0).count();
            line(sp, "nearby", golems.size(), rested);
            for (ForgeRecipe recipe : ForgeRecipe.all()) {
                boolean hasA = golems.stream().anyMatch(g -> g.getGolemType() == recipe.parentA());
                boolean hasB = golems.stream().anyMatch(g -> g.getGolemType() == recipe.parentB()
                        && (recipe.parentA() != recipe.parentB() || golems.stream().filter(o -> o.getGolemType() == recipe.parentA()).count() > 1));
                if (hasA && hasB) {
                    boolean placeOk = recipe.allows(level, pos);
                    int bonus = (int) Math.round(forge.pity().fails(recipe) * Config.FORGE_FAILURE_BONUS.getAsDouble() * 100);
                    sp.sendSystemMessage(Component.literal("  ")
                            .append(recipe.result().statue().getName(recipe.result().statue().getDefaultInstance()))
                            .append(" <- ").append(recipe.catalyst().getName(recipe.catalyst().getDefaultInstance()))
                            .append(" | ").append(Discoveries.conditions(sp, recipe))
                            .append(bonus > 0 ? Component.literal(" ").append(Component.translatable(KEY + "pity", bonus)) : Component.empty())
                            .withStyle(placeOk ? ChatFormatting.GREEN : ChatFormatting.RED));
                }
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private static void header(ServerPlayer player, Component name) {
        player.sendSystemMessage(Component.literal("== ").append(name).append(" ==").withStyle(ChatFormatting.GOLD));
    }

    private static void line(ServerPlayer player, String key, Object... args) {
        player.sendSystemMessage(Component.translatable(KEY + key, args).withStyle(ChatFormatting.GRAY));
    }
}
