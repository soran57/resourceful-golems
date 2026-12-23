package ua.soran57.resourcefulgolems.client.codex;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.ResourcefulGolems;
import ua.soran57.resourcefulgolems.machine.Blueprint;
//? if <26.2 {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
*///?}

public final class StructureView extends PictureInPictureRenderer<StructureView.State> {
    public static final int ALL_LAYERS = -1;
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();

    record State(Blueprint blueprint, int layer, float yaw, float pitch, int x0, int y0, int x1, int y1, float scale,
                 @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds) implements PictureInPictureRenderState {
        State(Blueprint blueprint, int layer, float yaw, float pitch, int x, int y, int w, int h, float scale, @Nullable ScreenRectangle scissor) {
            this(blueprint, layer, yaw, pitch, x, y, x + w, y + h, scale, scissor, PictureInPictureRenderState.getBounds(x, y, x + w, y + h, scissor));
        }
    }

    public static void draw(GuiGraphicsExtractor g, Blueprint blueprint, int layer, float yaw, float pitch, int x, int y, int w, int h) {
        Vector2f at = g.pose().transformPosition(new Vector2f(x, y));
        float scale = h * 0.6F / Math.max(Blueprint.WIDTH, blueprint.height());
        g.submitPictureInPictureRenderState(new State(blueprint, layer, yaw, pitch, Math.round(at.x), Math.round(at.y), w, h, scale,
                g.peekScissorStack()));
    }

//? if <26.2 {
    /*private StructureView(MultiBufferSource.BufferSource source) {
        super(source);
    }

*///?}
    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected String getTextureLabel() {
        return "golem codex structure";
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
//? if >=26.2 {
    protected void renderToTexture(State state, PoseStack pose, SubmitNodeCollector collector) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gameRenderer.lighting().setupFor(Lighting.Entry.ITEMS_3D);
//?} else {
    /*protected void renderToTexture(State state, PoseStack pose) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gameRenderer.getLighting().setupFor(Lighting.Entry.ITEMS_3D);
        FeatureRenderDispatcher dispatcher = minecraft.gameRenderer.getFeatureRenderDispatcher();
        SubmitNodeStorage collector = dispatcher.getSubmitNodeStorage();
*///?}
        float radians = (float) (Math.PI / 180.0);
        Quaternionf turn = new Quaternionf().rotateZ((float) Math.PI).rotateX(-state.pitch * radians).rotateY(state.yaw * radians);
//? if >=26.3 {
        pose.rotate(turn);
//?} else {
        /*pose.mulPose(turn);
*///?}

        Blueprint blueprint = state.blueprint;
        BlockModelRenderState model = new BlockModelRenderState();
        for (Blueprint.Cell cell : blueprint.cells()) {
            if (state.layer != ALL_LAYERS && state.layer != cell.y()) continue;
            BlockState block = blueprint.stateAt(cell);
            pose.pushPose();
            float x = cell.x() - Blueprint.WIDTH / 2.0F;
            float y = state.layer == ALL_LAYERS ? cell.y() - blueprint.height() / 2.0F : -0.5F;
            pose.translate(x, y, cell.z() - Blueprint.WIDTH / 2.0F);
            FluidState fluid = block.getFluidState();
            if (!fluid.isEmpty()) {
                TextureAtlasSprite sprite = minecraft.getModelManager().getFluidStateModelSet().get(fluid).stillMaterial().sprite();
                collector.submitCustomGeometry(pose, Sheets.cutoutBlockItemSheet(), (at, buffer) -> cube(at, buffer, sprite));
            } else {
                minecraft.getBlockModelResolver().update(model, block, DISPLAY);
                model.submitMultiLayer(pose, collector, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            }
            pose.popPose();
        }
//? if <26.2 {
        /*dispatcher.renderAllFeatures();
*///?}
    }

    private static void cube(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite) {
        side(pose, buffer, sprite, 0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1, 0, -1, 0);
        side(pose, buffer, sprite, 0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 1, 0, 0, 1, 0);
        side(pose, buffer, sprite, 1, 0, 0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 0, 0, -1);
        side(pose, buffer, sprite, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 0, 0, 1);
        side(pose, buffer, sprite, 0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, -1, 0, 0);
        side(pose, buffer, sprite, 1, 0, 1, 1, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 0);
    }

    private static void side(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4, float nx, float ny, float nz) {
        vertex(pose, buffer, x1, y1, z1, sprite.getU0(), sprite.getV1(), nx, ny, nz);
        vertex(pose, buffer, x2, y2, z2, sprite.getU1(), sprite.getV1(), nx, ny, nz);
        vertex(pose, buffer, x3, y3, z3, sprite.getU1(), sprite.getV0(), nx, ny, nz);
        vertex(pose, buffer, x4, y4, z4, sprite.getU0(), sprite.getV0(), nx, ny, nz);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        buffer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, nx, ny, nz);
    }

    @EventBusSubscriber(modid = ResourcefulGolems.MODID, value = Dist.CLIENT)
    static final class Registration {
        private Registration() {}

        @SubscribeEvent
        static void onRegister(RegisterPictureInPictureRenderersEvent event) {
            event.register(State.class, StructureView::new);
        }
    }
}
