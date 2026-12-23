package ua.soran57.resourcefulgolems.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.animal.golem.CopperGolemModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.CopperGolemRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import ua.soran57.resourcefulgolems.golem.data.GolemTrait;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;

public class ResourceGolemRenderer extends MobRenderer<ResourceGolem, CopperGolemRenderState, CopperGolemModel> {
    private static final Identifier EYES = Identifier.withDefaultNamespace("textures/entity/copper_golem/copper_golem_eyes.png");

    private final CopperGolemModel awake;
    private final CopperGolemModel sleeping;

    public ResourceGolemRenderer(EntityRendererProvider.Context context) {
        super(context, new CopperGolemModel(context.bakeLayer(ModelLayers.COPPER_GOLEM)), 0.5F);
        this.addLayer(new LivingEntityEmissiveLayer<>(
                this,
                state -> EYES,
                (state, ageInTicks) -> state instanceof State own ? own.eyes : 1.0F,
                new CopperGolemModel(context.bakeLayer(ModelLayers.COPPER_GOLEM)),
                RenderTypes::eyes, false));
        this.addLayer(new ItemInHandLayer<>(this));
        this.awake = this.model;
        this.sleeping = new SleepingModel(context.bakeLayer(ModelLayers.COPPER_GOLEM_SITTING));
    }

    @Override
    public void submit(CopperGolemRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        this.model = state instanceof State own && own.asleep ? this.sleeping : this.awake;
        super.submit(state, poseStack, collector, camera);
    }

    @Override
    public Identifier getTextureLocation(CopperGolemRenderState state) {
        return (state instanceof State own ? own.type : GolemType.IRON).texture();
    }

    @Override
    protected int getBlockLightLevel(ResourceGolem entity, BlockPos pos) {
        if (entity.isSupercharged() || entity.has(GolemTrait.GLOWING)) {
            return 15;
        }
        return super.getBlockLightLevel(entity, pos);
    }

    @Override
    public CopperGolemRenderState createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ResourceGolem entity, CopperGolemRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        ArmedEntityRenderState.extractArmedEntityRenderState(entity, state, this.itemModelResolver, partialTicks);
        if (state instanceof State own) {
            own.type = entity.getGolemType();
            own.asleep = entity.isAsleep();
            own.eyes = own.asleep ? 0.0F : entity.isResting() ? 0.45F : switch (entity.getWear()) {
                case FRESH -> 1.0F;
                case WORN -> 0.85F;
                case STIFF -> 0.65F;
                case SEIZED -> 0.4F;
            };
        }
        state.idleAnimationState.copyFrom(entity.getIdleAnimationState());
    }

    public static class State extends CopperGolemRenderState {
        public GolemType type = GolemType.IRON;
        public float eyes = 1.0F;
        public boolean asleep;
    }

    private static final class SleepingModel extends CopperGolemModel {
        SleepingModel(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(CopperGolemRenderState state) {
            this.resetPose();
            this.root.y = 24.0F;
        }
    }
}
