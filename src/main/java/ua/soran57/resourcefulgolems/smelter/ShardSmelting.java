package ua.soran57.resourcefulgolems.smelter;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=26.3 {
import net.minecraft.world.item.component.CookingFuel;
//?}
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
//? if >=26.3 {
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
//?}
import net.minecraft.world.phys.Vec3;
//? if >=26.3 {
import net.neoforged.neoforge.common.loot.NeoForgeLootContextParams;
//?}
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public final class ShardSmelting {
    public static final float SLAG_CHANCE = 0.25F;

    private ShardSmelting() {}

    public static int smeltTicks(GolemType type) {
        return 50 + 15 * type.tier();
    }

    public static ItemStack slag() {
        return new ItemStack(ModRegistries.GOLEM_SLAG.get());
    }

    public static boolean rollSlag(RandomSource random) {
        return random.nextFloat() < SLAG_CHANCE;
    }

    public static boolean isFuel(Level level, ItemStack stack) {
        if (stack.isEmpty()) return false;
        return 
//? if >=26.3 {
                stack.has(DataComponents.COOKING_FUEL)
//?} else {
                /*stack.getBurnTime(null, level.fuelValues()) > 0
*///?}
                || stack.is(GolemType.COAL.shard())
                || stack.is(ModRegistries.GOLEM_SLAG.get());
    }

    public static int burnTime(ServerLevel level, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(GolemType.COAL.shard())) return 400;
        if (stack.is(ModRegistries.GOLEM_SLAG.get())) return 50;
//? if >=26.3 {
        CookingFuel fuel = stack.get(DataComponents.COOKING_FUEL);
        if (fuel == null) return 0;
        if (fuel.burnTime() instanceof ResolvableInt.Constant(int value)) {
            return value;
        }
        var be = level.getBlockEntity(pos);
        var container = be instanceof Container c ? c : new SimpleContainer(0);
        if (be == null) {
            return 200;
        }
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.BLOCK_STATE, level.getBlockState(pos))
                .withParameter(LootContextParams.BLOCK_ENTITY, be)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.CONTAINER, container)
                .withOptionalParameter(NeoForgeLootContextParams.QUERIED_STACK, stack)
                .create(LootContextParamSets.CONTAINER_PROCESS);
        LootContext ctx = new LootContext.Builder(params).create(Optional.empty());
        return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, ctx, 200);
//?} else {
        /*return stack.getBurnTime(null, level.fuelValues());
*///?}
    }

    public static ItemStack rollSlagOutput(RandomSource random) {
        int roll = random.nextInt(100);
        if (roll < 25) return new ItemStack(Items.IRON_NUGGET, 2 + random.nextInt(2));
        if (roll < 48) return new ItemStack(Items.COPPER_NUGGET, 2 + random.nextInt(3));
        if (roll < 64) return new ItemStack(Items.COAL, 1);
        if (roll < 76) return new ItemStack(Items.REDSTONE, 1 + random.nextInt(2));
        if (roll < 86) return new ItemStack(Items.GOLD_NUGGET, 1 + random.nextInt(2));
        if (roll < 93) return new ItemStack(Items.QUARTZ, 1);
        if (roll < 98) return new ItemStack(Items.LAPIS_LAZULI, 2);
        if (roll == 98) return new ItemStack(Items.DIAMOND, 1);
        return new ItemStack(Items.EMERALD, 1);
    }

    public static boolean fits(ItemStack target, ItemStack stack) {
        if (target.isEmpty()) {
            return true;
        }
        return ItemStack.isSameItemSameComponents(target, stack)
                && target.getCount() + stack.getCount() <= target.getMaxStackSize();
    }
}
