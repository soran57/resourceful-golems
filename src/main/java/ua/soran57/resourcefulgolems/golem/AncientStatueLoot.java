package ua.soran57.resourcefulgolems.golem;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import ua.soran57.resourcefulgolems.ResourcefulGolems;
import ua.soran57.resourcefulgolems.golem.data.GolemType;

public class AncientStatueLoot extends LootModifier {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ResourcefulGolems.MODID);

    public static final MapCodec<AncientStatueLoot> CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance)
            .and(Codec.floatRange(0.0F, 1.0F).fieldOf("chance").forGetter((AncientStatueLoot loot) -> loot.chance))
            .apply(instance, AncientStatueLoot::new));

    static {
        SERIALIZERS.register("ancient_statue", () -> CODEC);
    }

    private final float chance;

//? if >=26.3 {
    private AncientStatueLoot(Optional<Holder<LootItemCondition>> condition, int priority, float chance) {
        super(condition, priority);
//?} else if >=26.1 {
    /*private AncientStatueLoot(LootItemCondition[] conditions, int priority, float chance) {
        super(conditions, priority);
*///?} else {
    /*private AncientStatueLoot(LootItemCondition[] conditions, float chance) {
        super(conditions);
*///?}
        this.chance = chance;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Identifier table = context.getQueriedLootTableId();
        if (!table.getPath().startsWith("archaeology/") || context.getRandom().nextFloat() >= this.chance) return loot;
        List<GolemType> ancient = GolemType.available().stream().filter(type -> type.origin().ruins()).toList();
        if (ancient.isEmpty()) return loot;
        ObjectArrayList<ItemStack> statue = new ObjectArrayList<>();
        statue.add(new ItemStack(ancient.get(context.getRandom().nextInt(ancient.size())).statue()));
        return statue;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
