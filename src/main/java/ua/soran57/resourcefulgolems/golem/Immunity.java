package ua.soran57.resourcefulgolems.golem;

import java.util.Map;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import org.jspecify.annotations.Nullable;

public record Immunity(String id, @Nullable TagKey<DamageType> damage, @Nullable Identifier effect) {
    private static final Map<String, TagKey<DamageType>> GROUPS = Map.of(
            "fall", DamageTypeTags.IS_FALL, "explosion", DamageTypeTags.IS_EXPLOSION, "drowning", DamageTypeTags.IS_DROWNING,
            "freezing", DamageTypeTags.IS_FREEZING, "projectile", DamageTypeTags.IS_PROJECTILE);

    public static Immunity parse(String text) {
        TagKey<DamageType> damage = GROUPS.get(text);
        return new Immunity(text, damage, damage == null ? Identifier.parse(text) : null);
    }

    boolean blocks(DamageSource source) {
        return this.damage != null ? source.is(this.damage) : this.effect != null && source.getMsgId().contains(this.effect.getPath());
    }

    boolean blocks(MobEffectInstance instance) {
        return this.effect != null && instance.getEffect().is(this.effect);
    }

    public Component describe() {
        return Component.translatable("trait.resourcefulgolems.immune",
                this.effect != null ? Component.translatable(this.effect.toLanguageKey("effect")) : Component.translatable("trait.resourcefulgolems.immune." + this.id));
    }
}
