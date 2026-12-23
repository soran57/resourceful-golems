package ua.soran57.resourcefulgolems.golemforge;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.Config;
import ua.soran57.resourcefulgolems.golem.data.GolemData;
import ua.soran57.resourcefulgolems.golem.data.GolemType;

public record ForgeRecipe(GolemType parentA, GolemType parentB, Item catalyst, @Nullable TagKey<Item> catalystTag, GolemType result, float chance,
                          List<ForgeCondition> conditions) {

    public ForgeRecipe(GolemType parentA, GolemType parentB, Item catalyst, GolemType result, float chance, List<ForgeCondition> conditions) {
        this(parentA, parentB, catalyst, null, result, chance, conditions);
    }

    public boolean allows(Level level, BlockPos forge) {
        for (ForgeCondition condition : this.conditions) {
            if (!condition.test(level, forge)) return false;
        }
        return true;
    }

    public Component describeConditions() {
        return ForgeCondition.join(this.conditions.stream().map(ForgeCondition::describe).toList());
    }

    public static List<ForgeRecipe> all() {
        return GolemData.current().recipes();
    }

    public boolean matches(GolemType a, GolemType b, ItemStack catalystStack) {
        boolean parents = (a == this.parentA && b == this.parentB) || (a == this.parentB && b == this.parentA);
        return parents && this.takes(catalystStack);
    }

    public boolean takes(ItemStack stack) {
        return stack.is(this.catalyst) || this.catalystTag != null && stack.is(this.catalystTag);
    }

    public int autoForgeCatalysts() {
        return Math.max(1, this.result.tier() - 1);
    }

    public boolean losesCatalyst() {
        return this.result.tier() >= Config.FORGE_CATALYST_LOST_FROM_TIER.getAsInt();
    }

    public String key() {
        return key(this.parentA, this.parentB, this.result);
    }

    public static String key(GolemType parentA, GolemType parentB, GolemType result) {
        return parentA.id() + "+" + parentB.id() + "->" + result.id();
    }

    public static boolean isCatalyst(ItemStack stack) {
        for (ForgeRecipe recipe : all()) {
            if (recipe.takes(stack)) {
                return true;
            }
        }
        return false;
    }

    public static Optional<ForgeRecipe> find(GolemType a, GolemType b, ItemStack catalystStack) {
        for (ForgeRecipe recipe : all()) {
            if (recipe.matches(a, b, catalystStack)) {
                return Optional.of(recipe);
            }
        }
        return Optional.empty();
    }

    public static Optional<ForgeRecipe> producing(GolemType result) {
        for (ForgeRecipe recipe : all()) {
            if (recipe.result == result) {
                return Optional.of(recipe);
            }
        }
        return Optional.empty();
    }
}
