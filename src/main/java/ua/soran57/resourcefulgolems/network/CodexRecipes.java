package ua.soran57.resourcefulgolems.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import ua.soran57.resourcefulgolems.ResourcefulGolems;
import ua.soran57.resourcefulgolems.golem.data.GolemType;

public record CodexRecipes(List<RecipeDisplay> displays) implements CustomPacketPayload {
    public static final Type<CodexRecipes> TYPE = new Type<>(Identifier.fromNamespaceAndPath(ResourcefulGolems.MODID, "codex_recipes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CodexRecipes> STREAM_CODEC = RecipeDisplay.STREAM_CODEC
            .apply(ByteBufCodecs.list()).map(CodexRecipes::new, CodexRecipes::displays);

    private static volatile CodexRecipes received = new CodexRecipes(List.of());

    public static CodexRecipes received() {
        return received;
    }

    @Override
    public Type<CodexRecipes> type() {
        return TYPE;
    }

    public static CodexRecipes collect(MinecraftServer server) {
        ContextMap context = SlotDisplayContext.fromLevel(server.overworld());
        List<RecipeDisplay> found = new ArrayList<>();
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            if (!(holder.value() instanceof CraftingRecipe)) continue;
            for (RecipeDisplay display : holder.value().display()) {
                if (belongsInCodex(display.result().resolveForFirstStack(context))) found.add(display);
            }
        }
        return new CodexRecipes(found);
    }

    private static boolean belongsInCodex(ItemStack result) {
        if (result.isEmpty() || !BuiltInRegistries.ITEM.getKey(result.getItem()).getNamespace().equals(ResourcefulGolems.MODID)) return false;
        for (GolemType type : GolemType.values()) {
            if (result.is(type.shard()) || result.getItem() instanceof BlockItem item && item.getBlock() == type.shardBlock()) return false;
        }
        return true;
    }

    @EventBusSubscriber(modid = ResourcefulGolems.MODID)
    static final class Sync {
        private Sync() {}

        @SubscribeEvent
        static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
            event.registrar("1").playToClient(TYPE, STREAM_CODEC, (recipes, context) -> received = recipes);
        }

        @SubscribeEvent
        static void onDatapackSync(OnDatapackSyncEvent event) {
            CodexRecipes recipes = collect(event.getPlayerList().getServer());
            event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, recipes));
        }
    }
}
