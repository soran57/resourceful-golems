package ua.soran57.resourcefulgolems.golemforge;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class PityCounter {
    private final Map<String, Integer> fails = new HashMap<>();

    public int fails(ForgeRecipe recipe) {
        return this.fails.getOrDefault(recipe.key(), 0);
    }

    public void add(ForgeRecipe recipe) {
        this.fails.merge(recipe.key(), 1, Integer::sum);
    }

    public void reset(ForgeRecipe recipe) {
        this.fails.remove(recipe.key());
    }

    public void load(ValueInput input) {
        this.fails.clear();
        ValueInput saved = input.childOrEmpty("pity");
        for (ForgeRecipe recipe : ForgeRecipe.all()) {
            int count = saved.getIntOr(recipe.key(), input.getIntOr("pity_" + recipe.result().id(), 0));
            if (count > 0) this.fails.put(recipe.key(), count);
        }
    }

    public void save(ValueOutput output) {
        if (this.fails.isEmpty()) return;
        ValueOutput saved = output.child("pity");
        this.fails.forEach(saved::putInt);
    }
}
