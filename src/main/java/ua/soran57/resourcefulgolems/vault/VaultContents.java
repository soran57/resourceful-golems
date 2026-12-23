package ua.soran57.resourcefulgolems.vault;

import java.util.HashMap;
import java.util.Map;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import ua.soran57.resourcefulgolems.golem.data.GolemType;

public record VaultContents(Map<String, Integer> shards) {
    public static final VaultContents EMPTY = new VaultContents(Map.of());
    public static final Codec<VaultContents> CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT).xmap(VaultContents::new, VaultContents::shards);
    public static final StreamCodec<ByteBuf, VaultContents> STREAM_CODEC =
            ByteBufCodecs.<ByteBuf, String, Integer, Map<String, Integer>>map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT)
                    .map(VaultContents::new, VaultContents::shards);

    public VaultContents {
        shards = Map.copyOf(shards);
    }

    static VaultContents of(int[] counts) {
        Map<String, Integer> shards = new HashMap<>();
        for (GolemType type : GolemType.values()) {
            if (counts[type.ordinal()] > 0) shards.put(type.id(), counts[type.ordinal()]);
        }
        return new VaultContents(shards);
    }

    int[] counts() {
        int[] counts = new int[GolemType.values().length];
        for (GolemType type : GolemType.values()) {
            counts[type.ordinal()] = Math.clamp(this.shards.getOrDefault(type.id(), 0), 0, ShardVaultBlockEntity.CAPACITY);
        }
        return counts;
    }

    public boolean isEmpty() { return this.shards.isEmpty(); }
}
