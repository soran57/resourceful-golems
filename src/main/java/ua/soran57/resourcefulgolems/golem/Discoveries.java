package ua.soran57.resourcefulgolems.golem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.Config;
import ua.soran57.resourcefulgolems.ResourcefulGolems;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.golemforge.ForgeCondition;
import ua.soran57.resourcefulgolems.golemforge.ForgeRecipe;

public final class Discoveries {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ResourcefulGolems.MODID);

    private static final DeferredHolder<AttachmentType<?>, AttachmentType<Set<String>>> FOUND = ATTACHMENTS.register("discovered",
            () -> AttachmentType.<Set<String>>builder(() -> new HashSet<>())
                    .serialize(Codec.STRING.listOf().<Set<String>>xmap(HashSet::new, List::copyOf).fieldOf("golems"))
                    .copyOnDeath()
                    .sync((holder, to) -> holder == to, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())
                            .<Set<String>>map(HashSet::new, ArrayList::new).cast())
                    .build());

    private Discoveries() {}

    public static void found(Player player, GolemType type) {
        Set<String> found = player.getData(FOUND);
        if (found.contains(type.id())) return;
        Set<String> more = new HashSet<>(found);
        more.add(type.id());
        player.setData(FOUND, more);
    }

    public static boolean knows(@Nullable Player player, ForgeRecipe recipe) {
        if (!Config.HIDE_UNDISCOVERED_CONDITIONS.getAsBoolean() || player == null || player.isCreative()) return true;
        return player.getData(FOUND).contains(recipe.result().id());
    }

    public static Component conditions(@Nullable Player player, ForgeRecipe recipe) {
        if (knows(player, recipe)) return recipe.describeConditions();
        return ForgeCondition.join(recipe.conditions().stream().map(ForgeCondition::hint).toList());
    }

    public static List<Component> conditionLines(@Nullable Player player, ForgeRecipe recipe) {
        boolean known = knows(player, recipe);
        List<Component> lines = recipe.conditions().stream().map(known ? ForgeCondition::describe : ForgeCondition::hint).toList();
        return lines.isEmpty() ? List.of(Component.translatable("condition.resourcefulgolems.anywhere")) : lines;
    }
}
