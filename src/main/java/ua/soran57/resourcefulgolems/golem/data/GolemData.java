package ua.soran57.resourcefulgolems.golem.data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.ResourcefulGolems;
import ua.soran57.resourcefulgolems.golemforge.ForgeCondition;
import ua.soran57.resourcefulgolems.golemforge.ForgeRecipe;

public record GolemData(Map<GolemType, GolemType.Overrides> types, List<ForgeRecipe> recipes) implements CustomPacketPayload {
    public static final Type<GolemData> TYPE = new Type<>(Identifier.fromNamespaceAndPath(ResourcefulGolems.MODID, "golem_data"));

    private static final StreamCodec<RegistryFriendlyByteBuf, Item> ITEM = ByteBufCodecs.registry(Registries.ITEM);
    private static final StreamCodec<RegistryFriendlyByteBuf, Block> BLOCK = ByteBufCodecs.registry(Registries.BLOCK);
    public static final StreamCodec<RegistryFriendlyByteBuf, GolemData> STREAM_CODEC = StreamCodec.of(GolemData::write, GolemData::read);

    private static volatile GolemData current = new GolemData(Map.of(), List.of());

    public GolemData {
        types = Map.copyOf(types);
        recipes = List.copyOf(recipes);
    }

    public static GolemData current() {
        return current;
    }

    static void use(GolemData data) {
        current = data;
    }

    @Override
    public Type<GolemData> type() {
        return TYPE;
    }

    private static void write(RegistryFriendlyByteBuf buf, GolemData data) {
        buf.writeVarInt(data.types.size());
        data.types.forEach((type, stats) -> {
            buf.writeUtf(type.id());
            write(buf, ByteBufCodecs.VAR_INT, stats.smeltInput());
            write(buf, ITEM, stats.smeltItem());
            write(buf, ByteBufCodecs.VAR_INT, stats.smeltCount());
            write(buf, ByteBufCodecs.DOUBLE, stats.workMultiplier());
            write(buf, ByteBufCodecs.BOOL, stats.fireproof());
            write(buf, ByteBufCodecs.BOOL, stats.glows());
            write(buf, BLOCK, stats.sourceBlock());
        });
        buf.writeVarInt(data.recipes.size());
        for (ForgeRecipe recipe : data.recipes) {
            buf.writeUtf(recipe.parentA().id());
            buf.writeUtf(recipe.parentB().id());
            ITEM.encode(buf, recipe.catalyst());
            buf.writeOptional(Optional.ofNullable(recipe.catalystTag()), (b, tag) -> b.writeIdentifier(tag.location()));
            buf.writeUtf(recipe.result().id());
            buf.writeFloat(recipe.chance());
            buf.writeVarInt(recipe.conditions().size());
            for (ForgeCondition condition : recipe.conditions()) buf.writeUtf(condition.text());
        }
    }

    private static GolemData read(RegistryFriendlyByteBuf buf) {
        Map<GolemType, GolemType.Overrides> types = new LinkedHashMap<>();
        for (int i = buf.readVarInt(); i > 0; i--) {
            types.put(GolemType.byId(buf.readUtf()), new GolemType.Overrides(
                    read(buf, ByteBufCodecs.VAR_INT), read(buf, ITEM), read(buf, ByteBufCodecs.VAR_INT), read(buf, ByteBufCodecs.DOUBLE),
                    read(buf, ByteBufCodecs.BOOL), read(buf, ByteBufCodecs.BOOL), read(buf, BLOCK)));
        }
        List<ForgeRecipe> recipes = new ArrayList<>();
        for (int i = buf.readVarInt(); i > 0; i--) {
            recipes.add(new ForgeRecipe(GolemType.byId(buf.readUtf()), GolemType.byId(buf.readUtf()), ITEM.decode(buf),
                    buf.readOptional(b -> TagKey.create(Registries.ITEM, b.readIdentifier())).orElse(null), GolemType.byId(buf.readUtf()), buf.readFloat(), readConditions(buf)));
        }
        return new GolemData(types, recipes);
    }

    private static List<ForgeCondition> readConditions(RegistryFriendlyByteBuf buf) {
        List<ForgeCondition> conditions = new ArrayList<>();
        for (int i = buf.readVarInt(); i > 0; i--) conditions.add(ForgeCondition.parse(buf.readUtf()));
        return conditions;
    }

    private static <T> void write(RegistryFriendlyByteBuf buf, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, @Nullable T value) {
        buf.writeOptional(Optional.ofNullable(value), (b, v) -> codec.encode(buf, v));
    }

    private static <T> @Nullable T read(RegistryFriendlyByteBuf buf, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        return buf.readOptional(b -> codec.decode(buf)).orElse(null);
    }

    @EventBusSubscriber(modid = ResourcefulGolems.MODID)
    static final class Sync {
        private Sync() {}

        @SubscribeEvent
        static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
            event.registrar("2").playToClient(TYPE, STREAM_CODEC, (data, context) -> use(data));
        }

        @SubscribeEvent
        static void onDatapackSync(OnDatapackSyncEvent event) {
            event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, current));
        }
    }
}
