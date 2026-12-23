package ua.soran57.resourcefulgolems.golem;

import java.util.Locale;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

public record GolemAura(Identifier effect, int level, double radius, Target target) {
    private static final int DURATION = 220;

    public enum Target {
        PLAYERS, GOLEMS, MONSTERS;

        private boolean matches(LivingEntity entity) {
            return switch (this) {
                case PLAYERS -> entity instanceof Player;
                case GOLEMS -> entity instanceof ResourceGolem;
                case MONSTERS -> entity instanceof Enemy;
            };
        }
    }

    void apply(ServerLevel level, ResourceGolem golem) {
        BuiltInRegistries.MOB_EFFECT.get(this.effect).ifPresent(holder -> level.getEntitiesOfClass(LivingEntity.class,
                golem.getBoundingBox().inflate(this.radius), entity -> entity != golem && this.target.matches(entity))
                .forEach(entity -> entity.addEffect(new MobEffectInstance(holder, DURATION, this.level - 1, true, false, true), golem)));
    }

    public Component describe() {
        return Component.translatable("trait.resourcefulgolems.aura." + this.target.name().toLowerCase(Locale.ROOT),
                Component.translatable(this.effect.toLanguageKey("effect")));
    }
}
