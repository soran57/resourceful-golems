package ua.soran57.resourcefulgolems.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntitySpawnReason;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public final class GolemView {
    private static final int ENTITY_ID = -57_057;
    private static final long TURN_MILLIS = 9000;

    private @Nullable ResourceGolem golem;

    public void draw(GuiGraphicsExtractor g, GolemType type, int x, int y, int w, int h) {
        this.draw(g, type, x, y, w, h, 34.0F, 180.0F + 360.0F * (Util.getMillis() % TURN_MILLIS) / TURN_MILLIS);
    }

    public void drawStill(GuiGraphicsExtractor g, GolemType type, int x, int y, int w, int h) {
        this.draw(g, type, x, y, w, h, h * 0.64F, 205.0F);
    }

    private void draw(GuiGraphicsExtractor g, GolemType type, int x, int y, int w, int h, float scale, float turn) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        if (this.golem == null || this.golem.level() != minecraft.level) {
            this.golem = ModRegistries.RESOURCE_GOLEM.get().create(minecraft.level, EntitySpawnReason.LOAD);
            if (this.golem == null) return;
            this.golem.setId(ENTITY_ID);
        }
        if (this.golem.getGolemType() != type) this.golem.setGolemType(type);

        EntityRenderer<? super ResourceGolem, ?> renderer = minecraft.getEntityRenderDispatcher().getRenderer(this.golem);
        EntityRenderState state = renderer.createRenderState(this.golem, 1.0F);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = turn;
            living.yRot = 0.0F;
            living.xRot = 0.0F;
        }
        Quaternionf tilt = new Quaternionf().rotateX(0.18F);
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI).mul(tilt);
        float rod = type == GolemType.COPPER ? 0.16F : 0.07F;
        Vector3f middle = new Vector3f(0.0F, state.boundingBoxHeight / 2.0F + rod, 0.0F);
        g.entity(state, scale, middle, rotation, tilt, x, y, x + w, y + h);
    }
}
