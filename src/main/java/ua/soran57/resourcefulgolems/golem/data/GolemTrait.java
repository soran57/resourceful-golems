package ua.soran57.resourcefulgolems.golem.data;

import java.util.Locale;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import org.jspecify.annotations.Nullable;

public enum GolemTrait implements StringRepresentable {
    FIREPROOF,
    GLOWING,
    CONDUCTIVE,
    SWIFT,
    BLINK,
    HOP,
    HOT,
    CHIME,
    COOLS_LAVA,
    SPARK,
    ECHO,
    LUCKY,
    DILIGENT,
    STURDY,
    SELF_REPAIR;

    public static final float LUCKY_CHANCE = 0.15F;
    public static final double DILIGENT_FACTOR = 0.85;
    public static final double STURDY_ARMOR = 6.0;

    private static final GolemTrait[] VALUES = values();
    public static final Codec<GolemTrait> CODEC = StringRepresentable.fromEnum(GolemTrait::values);
    public static final StreamCodec<ByteBuf, GolemTrait> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(i -> VALUES[Math.floorMod(i, VALUES.length)], GolemTrait::ordinal);

    public String id() { return this.name().toLowerCase(Locale.ROOT); }

    @Override
    public String getSerializedName() { return this.id(); }

    public Component describe() { return Component.translatable("trait.resourcefulgolems." + this.id()); }

    public static @Nullable GolemTrait byId(String id) {
        for (GolemTrait trait : VALUES) {
            if (trait.id().equals(id)) return trait;
        }
        return null;
    }
}
